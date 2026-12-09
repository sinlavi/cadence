package com.example

import android.content.ComponentCallbacks2
import com.example.core.model.SmartCombinator
import com.example.core.model.SmartCondition
import com.example.core.model.SmartField
import com.example.core.model.SmartOperator
import com.example.core.model.SmartPlaylistDefinition
import com.example.core.model.SmartRuleGroup
import com.example.core.util.TextNormalizer
import com.example.data.db.ArtistSummary
import com.example.data.db.LyricsSearchTuple
import com.example.data.db.TrackEntity
import com.example.data.lyrics.LrcParser
import com.example.data.lyrics.LyricsSyncEngine
import com.example.data.smart.SmartPlaylistEvaluator
import com.example.player.AudioVibeAnalyzer
import com.example.player.QueueFlowOrganizer
import com.example.player.VibeAnalyzer
import com.example.player.VibeRadioConfig
import com.example.ui.theme.AdaptivePerformanceMonitor
import com.example.ui.viewmodel.buildLyricsSearchIndexCore
import com.example.ui.viewmodel.computePrimaryArtistStats
import com.example.ui.viewmodel.detectDuplicateTrackGroups
import com.example.ui.viewmodel.searchTracksWithLyricsCore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class PerformanceBenchmarkTest {

    private fun buildSyntheticTracks(count: Int): List<TrackEntity> {
        val formats = arrayOf("MP3", "FLAC", "M4A", "OPUS", "WAV")
        return List(count) { i ->
            val artistBase = when (i % 6) {
                0 -> "Daft Punk feat. Pharrell Williams"
                1 -> "محسن چاوشی & فرزاد فرزین"
                2 -> "Beyoncé"
                3 -> "Radiohead"
                4 -> "Ólafur Arnalds"
                else -> "Artist ${i % 120}"
            }
            val titlePromo = if (i % 10 == 0) "Midnight Track $i [musicblog.ir]" else "Midnight Track $i"
            TrackEntity(
                id = i + 1L,
                contentUri = "content://media/external/audio/media/${i + 1}",
                title = titlePromo,
                artist = artistBase,
                album = "Album ${i % 250}",
                albumArtist = artistBase,
                genre = "Electronic",
                durationMs = 180_000L + (i % 40) * 1000L,
                fileSizeBytes = 4_000_000L + (i % 400) * 10_000L,
                format = formats[i % formats.size],
                bitrateKbps = 320,
                playCount = i % 35,
                totalListenMs = (i % 35) * 180_000L,
                year = 2010 + (i % 16),
                dateAddedSec = 1_700_000_000L + i * 60L,
                lastPlayedAt = if (i % 4 == 0) 1_700_100_000_000L + i * 1000L else 0L,
                lastResumePosMs = if (i % 20 == 0) 45_000L else 0L,
                rating = i % 6,
                isFavorite = (i % 7 == 0),
                skipCount = i % 5,
                hasLyrics = (i % 3 != 0),
                hasEmbeddedArtwork = (i % 2 == 0),
                artworkUri = if (i % 3 == 0) "art://track/$i" else null,
                normalizedSearch = TextNormalizer.buildTrackSearchIndex(
                    title = titlePromo,
                    artist = artistBase,
                    album = "Album ${i % 250}",
                    albumArtist = artistBase,
                    genre = "Electronic",
                    composer = if (i % 5 == 0) "Composer ${i % 40}" else "",
                    folderName = "Folder ${i % 30}"
                )
            )
        }
    }

    @Test
    fun benchmark_coreHotPaths() {
        val tracks = buildSyntheticTracks(3_000)
        val artistSummaries = (0 until 120).map {
            ArtistSummary("Artist $it", 25, 3, "art://$it", null)
        } + listOf(
            ArtistSummary("Daft Punk", 500, 10, null, null),
            ArtistSummary("Beyoncé", 500, 8, null, null),
            ArtistSummary("محسن چاوشی", 500, 6, null, null)
        )

        // Warmup JVM JIT lightly
        repeat(200) {
            TextNormalizer.normalizeForSearch(tracks[it % tracks.size].title)
            TextNormalizer.stripUrlsForDisplay(tracks[it % tracks.size].title, enabled = true)
            TextNormalizer.formatDuration(tracks[it % tracks.size].durationMs)
        }

        val tNormStart = System.nanoTime()
        var normAcc = 0
        repeat(10_000) { idx ->
            normAcc += TextNormalizer.normalizeForSearch(tracks[idx % tracks.size].title).length
            normAcc += TextNormalizer.normalizeForSearch(tracks[idx % tracks.size].artist).length
        }
        val normMs = (System.nanoTime() - tNormStart) / 1_000_000.0

        val tStripStart = System.nanoTime()
        var stripAcc = 0
        repeat(10_000) { idx ->
            stripAcc += TextNormalizer.stripUrlsForDisplay(tracks[idx % tracks.size].title, enabled = true).length
            stripAcc += TextNormalizer.stripUrlsForDisplay(tracks[idx % tracks.size].artist, enabled = true).length
        }
        val stripMs = (System.nanoTime() - tStripStart) / 1_000_000.0

        val tDurStart = System.nanoTime()
        var durAcc = 0
        repeat(20_000) { idx ->
            durAcc += TextNormalizer.formatDuration(tracks[idx % tracks.size].durationMs).length
        }
        val durMs = (System.nanoTime() - tDurStart) / 1_000_000.0

        // LrcParser + LyricsSyncEngine
        val sampleLrc = buildString {
            appendLine("[ti:Perf Test Song]")
            appendLine("[ar:Cadence]")
            for (line in 0 until 120) {
                val m = (line * 2) / 60
                val s = (line * 2) % 60
                appendLine(String.format(java.util.Locale.US, "[%02d:%02d.00]Lyric line number %d with some words", m, s, line))
            }
        }
        repeat(50) { LrcParser.parse(sampleLrc) }

        val tLrcStart = System.nanoTime()
        var parsedSample = LrcParser.parse(sampleLrc)
        repeat(400) {
            parsedSample = LrcParser.parse(sampleLrc)
        }
        val lrcParseMs = (System.nanoTime() - tLrcStart) / 1_000_000.0

        val tSyncStart = System.nanoTime()
        var syncAcc = 0
        repeat(10_000) { tick ->
            val pos = (tick * 25L) % 240_000L
            syncAcc += LyricsSyncEngine.computeActiveState(parsedSample.lines, pos, 240_000L).activeLineIndex
        }
        val lrcSyncMs = (System.nanoTime() - tSyncStart) / 1_000_000.0

        // computePrimaryArtistStats
        val tStatsStart = System.nanoTime()
        val statsOut = computePrimaryArtistStats(tracks, artistSummaries, splitArtistNames = true)
        val statsMs = (System.nanoTime() - tStatsStart) / 1_000_000.0

        // SmartPlaylistEvaluator SQL compile
        val def = SmartPlaylistDefinition(
            rootGroup = SmartRuleGroup(
                id = "root",
                combinator = SmartCombinator.ALL,
                conditions = listOf(
                    SmartCondition("1", SmartField.PLAY_COUNT, SmartOperator.GREATER_THAN, "5"),
                    SmartCondition("2", SmartField.ARTIST, SmartOperator.CONTAINS, "Daft")
                )
            )
        )
        val tSmartStart = System.nanoTime()
        var smartAcc = 0
        repeat(5_000) {
            smartAcc += SmartPlaylistEvaluator.buildSmartPlaylistQuery(def, 1_700_000_000_000L).sql.length
        }
        val smartMs = (System.nanoTime() - tSmartStart) / 1_000_000.0

        // Measure optimized O(N) detectDuplicateTrackGroups on the 3,000-track dataset
        repeat(2) { detectDuplicateTrackGroups(tracks, strictExactOnly = false) }
        val tDupOptStart = System.nanoTime()
        val dupGroups = detectDuplicateTrackGroups(tracks, strictExactOnly = false)
        val dupOptimizedMs = (System.nanoTime() - tDupOptStart) / 1_000_000.0

        println(
            "[BENCHMARK] norm=${"%.2f".format(normMs)}ms strip=${"%.2f".format(stripMs)}ms " +
                "dur=${"%.2f".format(durMs)}ms lrcParse=${"%.2f".format(lrcParseMs)}ms " +
                "lrcSync=${"%.2f".format(lrcSyncMs)}ms artistStats=${"%.2f".format(statsMs)}ms " +
                "smartQuery=${"%.2f".format(smartMs)}ms dupOptimized=${"%.2f".format(dupOptimizedMs)}ms " +
                "(guards=$normAcc,$stripAcc,$durAcc,$syncAcc,${statsOut.size},$smartAcc,${dupGroups.size})"
        )
        assertTrue(normAcc > 0 && stripAcc > 0 && durAcc > 0 && statsOut.isNotEmpty() && smartAcc > 0 && dupGroups.isNotEmpty())
    }

    @Test
    fun benchmark_4000TrackLibrary() {
        val tracks = buildSyntheticTracks(4_000)
        val daily = List(14) { idx ->
            com.example.data.db.DailyListeningSummary("2026-12-${(idx + 1).toString().padStart(2, '0')}", 1_200_000L, 18)
        }
        val genres = listOf(com.example.data.db.GenreSummary("Electronic", 4_000, 800_000_000L))
        val folders = (0 until 30).map { com.example.data.db.FolderSummary("/music/folder_$it", "Folder $it", 130, 25_000_000L) }
        val years = (2010..2025).map { com.example.data.db.YearSummary(it, 250) }

        val smartDef = SmartPlaylistDefinition(
            rootGroup = SmartRuleGroup(
                id = "root4k",
                combinator = SmartCombinator.ALL,
                conditions = listOf(
                    SmartCondition("1", SmartField.PLAY_COUNT, SmartOperator.GREATER_THAN, "5"),
                    SmartCondition("2", SmartField.ARTIST, SmartOperator.CONTAINS, "Daft"),
                    SmartCondition("3", SmartField.IS_LOSSLESS, SmartOperator.IS_TRUE, "")
                )
            )
        )

        val sampleLrc = buildString {
            for (line in 0 until 120) {
                val m = (line * 2) / 60
                val s = (line * 2) % 60
                appendLine(String.format(java.util.Locale.US, "[%02d:%02d.00]Midnight echoes flowing smoothly number %d", m, s, line))
            }
        }
        val parsedLines = LrcParser.parse(sampleLrc).lines

        val lyricsTuples = tracks.mapNotNull { t ->
            if (!t.hasLyrics) null
            else LyricsSearchTuple(
                trackId = t.id,
                plainLyrics = if (t.id % 2L == 0L) "Golden horizon drifting in the quiet rain ${t.id}" else "",
                syncedLrc = if (t.id % 2L != 0L) "[00:12.34]Starlight fading across the skyline ${t.id}" else ""
            )
        }
        val tracksByIdWarm = tracks.associateBy { it.id }

        // JIT warmup
        repeat(2) {
            val a = com.example.ui.viewmodel.groupTracksToAlbumSummariesCore(tracks)
            val r = com.example.ui.viewmodel.aggregateArtistsCore(tracks) { t -> t.artist }
            com.example.ui.viewmodel.computeHomeShelvesCore(tracks, a, com.example.core.model.RatingSystemMode.HEARTS)
            com.example.ui.viewmodel.computePersonalizedMixesCore(tracks, com.example.core.model.RatingSystemMode.HEARTS)
            com.example.ui.viewmodel.computeInsightsSummaryCore(tracks, r, a, daily)
            com.example.ui.viewmodel.computeAllSmartViewsCore(tracks)
            SmartPlaylistEvaluator.evaluateInMemory(tracks, smartDef)
            val warmIdx = com.example.ui.viewmodel.computeAutocompleteSuggestionsIndexedCore(
                SmartField.TITLE, tracks, r, a, r, emptyList(), genres, folders, years
            )
            TextNormalizer.rankIndexedSuggestions(warmIdx, "midnight track 12", limit = 3)
            val warmLyr = buildLyricsSearchIndexCore(lyricsTuples)
            val warmQ = TextNormalizer.normalizeForSearch("starlight skyline")
            searchTracksWithLyricsCore(
                sqlCandidates = emptyList(),
                allTracks = tracks,
                lyricsIndex = warmLyr,
                normFull = warmQ,
                tokens = TextNormalizer.splitSearchTokens(warmQ),
                tracksById = tracksByIdWarm
            )
            LyricsSyncEngine.computeSmartWordSweep(parsedLines[10], parsedLines[11].timeMs, 240_000L, 20_850L)
        }

        // Measure albums grouping (4,000 tracks)
        var t0 = System.nanoTime()
        val albumSummaries = com.example.ui.viewmodel.groupTracksToAlbumSummariesCore(tracks)
        val albumsMs = (System.nanoTime() - t0) / 1_000_000.0

        // Measure artists aggregation (4,000 tracks)
        t0 = System.nanoTime()
        val artistSummaries = com.example.ui.viewmodel.aggregateArtistsCore(tracks) { it.artist }
        val artistsMs = (System.nanoTime() - t0) / 1_000_000.0

        // Measure Home Shelves (4,000 tracks)
        t0 = System.nanoTime()
        val shelves = com.example.ui.viewmodel.computeHomeShelvesCore(
            tracks, albumSummaries, com.example.core.model.RatingSystemMode.STARS
        )
        val homeShelvesMs = (System.nanoTime() - t0) / 1_000_000.0

        // Measure Personalized Mixes (4,000 tracks)
        t0 = System.nanoTime()
        val mixes = com.example.ui.viewmodel.computePersonalizedMixesCore(
            tracks, com.example.core.model.RatingSystemMode.STARS
        )
        val mixesMs = (System.nanoTime() - t0) / 1_000_000.0

        // Measure Insights Summary (4,000 tracks)
        t0 = System.nanoTime()
        val insights = com.example.ui.viewmodel.computeInsightsSummaryCore(tracks, artistSummaries, albumSummaries, daily)
        val insightsMs = (System.nanoTime() - t0) / 1_000_000.0

        // Measure All 15 Smart Views (4,000 tracks)
        t0 = System.nanoTime()
        val smartViews = com.example.ui.viewmodel.computeAllSmartViewsCore(tracks)
        val smartViewsMs = (System.nanoTime() - t0) / 1_000_000.0

        // Measure SmartPlaylistEvaluator.evaluateInMemory x 10 (4,000 tracks)
        t0 = System.nanoTime()
        var smartEvalCount = 0
        repeat(10) {
            smartEvalCount += SmartPlaylistEvaluator.evaluateInMemory(tracks, smartDef).size
        }
        val smartEvalMs = (System.nanoTime() - t0) / 1_000_000.0

        // Measure Indexed Autocomplete build + 20 ranked keystroke queries (top 3 nearest)
        t0 = System.nanoTime()
        val indexedSuggestions = com.example.ui.viewmodel.computeAutocompleteSuggestionsIndexedCore(
            SmartField.TITLE, tracks, artistSummaries, albumSummaries, artistSummaries, emptyList(), genres, folders, years
        )
        var acHits = 0
        repeat(20) {
            acHits += TextNormalizer.rankIndexedSuggestions(indexedSuggestions, "midnight track 12", limit = 3).size
        }
        val autocompleteMs = (System.nanoTime() - t0) / 1_000_000.0

        // Measure Lyrics search index build (~2,666 LRC/plain lyrics entries)
        t0 = System.nanoTime()
        val lyricsIndex4k = buildLyricsSearchIndexCore(lyricsTuples)
        val lyricsIndexMs = (System.nanoTime() - t0) / 1_000_000.0

        // Measure Library Search + Lyrics Matching x 20 queries (4,000 tracks)
        val sqlCandidatesForDaft = tracks.filter { it.normalizedSearch.contains("midnight") && it.normalizedSearch.contains("daft") }
        t0 = System.nanoTime()
        var searchHits = 0
        repeat(20) { qIdx ->
            val rawQ = when (qIdx % 3) {
                0 -> "daft midnight"
                1 -> "starlight skyline"
                else -> "golden quiet rain"
            }
            val qNorm = TextNormalizer.normalizeForSearch(rawQ)
            val qTokens = TextNormalizer.splitSearchTokens(qNorm)
            searchHits += searchTracksWithLyricsCore(
                sqlCandidates = if (qIdx % 3 == 0) sqlCandidatesForDaft else emptyList(),
                allTracks = tracks,
                lyricsIndex = lyricsIndex4k,
                normFull = qNorm,
                tokens = qTokens,
                tracksById = tracksByIdWarm
            ).size
        }
        val searchFilterMs = (System.nanoTime() - t0) / 1_000_000.0

        // Measure Duplicate Detection (4,000 tracks)
        t0 = System.nanoTime()
        val dupGroups4k = detectDuplicateTrackGroups(tracks, strictExactOnly = false)
        val dup4kMs = (System.nanoTime() - t0) / 1_000_000.0

        // Measure Karaoke Word Sweep 5,000 frame ticks
        t0 = System.nanoTime()
        var sweepTokensAcc = 0
        repeat(5_000) { tick ->
            val line = parsedLines[tick % (parsedLines.size - 1)]
            val nextT = parsedLines[(tick % (parsedLines.size - 1)) + 1].timeMs
            sweepTokensAcc += LyricsSyncEngine.computeSmartWordSweep(line, nextT, 240_000L, (line.timeMs ?: 0L) + 400L).size
        }
        val wordSweepMs = (System.nanoTime() - t0) / 1_000_000.0

        val totalPipelineMs = albumsMs + artistsMs + homeShelvesMs + mixesMs + insightsMs + smartViewsMs + smartEvalMs + autocompleteMs + lyricsIndexMs + searchFilterMs + dup4kMs + wordSweepMs
        println(
            "[BENCHMARK_4000] total=${"%.2f".format(totalPipelineMs)}ms | " +
                "albums=${"%.2f".format(albumsMs)}ms | " +
                "artists=${"%.2f".format(artistsMs)}ms | " +
                "homeShelves=${"%.2f".format(homeShelvesMs)}ms | " +
                "mixes=${"%.2f".format(mixesMs)}ms | " +
                "insights=${"%.2f".format(insightsMs)}ms | " +
                "smartViews15=${"%.2f".format(smartViewsMs)}ms | " +
                "smartEval10x=${"%.2f".format(smartEvalMs)}ms | " +
                "autocomplete20x=${"%.2f".format(autocompleteMs)}ms | " +
                "lyricsIdx=${"%.2f".format(lyricsIndexMs)}ms | " +
                "searchWithLyrics20x=${"%.2f".format(searchFilterMs)}ms | " +
                "dup4k=${"%.2f".format(dup4kMs)}ms | " +
                "wordSweep5k=${"%.2f".format(wordSweepMs)}ms " +
                "(guards=${albumSummaries.size},${artistSummaries.size},${shelves.mostPlayed.size},${mixes.size},${insights.totalTrackCount},${smartViews.size},$smartEvalCount,$acHits,$searchHits,${dupGroups4k.size},$sweepTokensAcc)"
        )
        assertTrue(albumSummaries.isNotEmpty() && artistSummaries.isNotEmpty() && smartViews.isNotEmpty() && smartEvalCount > 0 && acHits > 0 && searchHits > 0)
    }

    @Test
    fun lyricsSearch_matchesSyncedAndPlainLyricsAndRanksMetadataFirst() {
        val tracks = listOf(
            TrackEntity(
                id = 1L,
                contentUri = "content://1",
                title = "Other Song",
                artist = "Alpha",
                album = "First",
                normalizedSearch = TextNormalizer.buildTrackSearchIndex("Other Song", "Alpha", "First", "Alpha", "", "", "")
            ),
            TrackEntity(
                id = 2L,
                contentUri = "content://2",
                title = "Ocean Breeze",
                artist = "Beta",
                album = "Second",
                normalizedSearch = TextNormalizer.buildTrackSearchIndex("Ocean Breeze", "Beta", "Second", "Beta", "", "", "")
            ),
            TrackEntity(
                id = 3L,
                contentUri = "content://3",
                title = "Persian Poem",
                artist = "Chavoshi",
                album = "Third",
                normalizedSearch = TextNormalizer.buildTrackSearchIndex("Persian Poem", "Chavoshi", "Third", "Chavoshi", "", "", "")
            )
        )
        val lyricsIndex = buildLyricsSearchIndexCore(
            listOf(
                LyricsSearchTuple(1L, plainLyrics = "", syncedLrc = "[00:10.00]Walking by the ocean breeze at dawn"),
                LyricsSearchTuple(3L, plainLyrics = "باران و بوی كَيْوان\u200C", syncedLrc = "")
            )
        )

        val qOcean = TextNormalizer.normalizeForSearch("ocean breeze")
        val oceanMatches = searchTracksWithLyricsCore(
            sqlCandidates = listOf(tracks[1]),
            allTracks = tracks,
            lyricsIndex = lyricsIndex,
            normFull = qOcean,
            tokens = TextNormalizer.splitSearchTokens(qOcean)
        )
        assertEquals(listOf(2L, 1L), oceanMatches.map { it.id })

        // Cross-field multi-token query (artist in metadata + word in lyrics)
        val qCross = TextNormalizer.normalizeForSearch("chavoshi کیوان")
        val crossMatches = searchTracksWithLyricsCore(
            sqlCandidates = emptyList(),
            allTracks = tracks,
            lyricsIndex = lyricsIndex,
            normFull = qCross,
            tokens = TextNormalizer.splitSearchTokens(qCross)
        )
        assertEquals(listOf(3L), crossMatches.map { it.id })
    }

    @Test
    fun textNormalizer_fastPathAndCache_preservesBehavior() {
        TextNormalizer.clearCaches()
        assertEquals("daft punk", TextNormalizer.normalizeForSearch("daft punk"))
        assertEquals("daft punk!!", TextNormalizer.normalizeForSearch("  Daft   Punk!!  "))
        assertEquals("beyonce", TextNormalizer.normalizeForSearch("Beyoncé"))
        assertEquals("olafur arnalds", TextNormalizer.normalizeForSearch("Ólafur Arnalds"))
        assertEquals("کیوان ساکت", TextNormalizer.normalizeForSearch("كَيْوان\u200C ساکت"))
        assertEquals("Midnight Track", TextNormalizer.stripUrlsForDisplay("Midnight Track [musicblog.ir]", enabled = true))
        assertEquals("Midnight Track", TextNormalizer.stripUrlsForDisplay("Midnight Track", enabled = true))
        assertEquals("03:05", TextNormalizer.formatDuration(185_000L))
        assertEquals("1:01:05", TextNormalizer.formatDuration(3_665_000L))
        TextNormalizer.clearCaches()
        assertEquals("beyonce", TextNormalizer.normalizeForSearch("Beyoncé"))
    }

    @Test
    fun detectDuplicateTrackGroups_matchesExactAndFuzzyDuplicates() {
        val t1 = TrackEntity(
            id = 1L,
            contentUri = "content://1",
            title = "Song A",
            artist = "Artist 1",
            durationMs = 200_000L,
            fileSizeBytes = 5_000_000L,
            format = "MP3",
            bitrateKbps = 320
        )
        val t2 = TrackEntity(
            id = 2L,
            contentUri = "content://2",
            title = "Song A (Copy)",
            artist = "Artist 1",
            durationMs = 200_600L,
            fileSizeBytes = 5_000_000L,
            format = "FLAC",
            bitrateKbps = 900
        )
        val t3 = TrackEntity(
            id = 3L,
            contentUri = "content://3",
            title = "  Sóng B  ",
            artist = "Artist 2",
            durationMs = 150_000L,
            fileSizeBytes = 3_100_000L,
            format = "MP3",
            bitrateKbps = 192
        )
        val t4 = TrackEntity(
            id = 4L,
            contentUri = "content://4",
            title = "song b",
            artist = "artist 2",
            durationMs = 150_800L,
            fileSizeBytes = 8_200_000L,
            format = "FLAC",
            bitrateKbps = 1000
        )
        val groups = detectDuplicateTrackGroups(listOf(t1, t2, t3, t4), strictExactOnly = false)
        assertEquals(2, groups.size)
        val exactGroup = groups.first { it.groupKey.startsWith("exact:") }
        assertEquals(2L, exactGroup.recommendedKeepId)
        val fuzzyGroup = groups.first { it.groupKey.startsWith("tag:") }
        assertEquals(4L, fuzzyGroup.recommendedKeepId)
    }

    @Suppress("DEPRECATION")
    @Test
    fun adaptivePerformanceMonitor_throttlesOnSustainedJankAndRecovers() {
        AdaptivePerformanceMonitor.resetForTest()
        assertFalse(AdaptivePerformanceMonitor.isRuntimeThrottled.value)

        repeat(7) {
            AdaptivePerformanceMonitor.reportFrameDurationNs(40_000_000L)
        }
        assertFalse(AdaptivePerformanceMonitor.isRuntimeThrottled.value)

        AdaptivePerformanceMonitor.reportFrameDurationNs(40_000_000L)
        assertTrue(AdaptivePerformanceMonitor.isRuntimeThrottled.value)

        repeat(180) {
            AdaptivePerformanceMonitor.reportFrameDurationNs(10_000_000L)
        }
        assertFalse(AdaptivePerformanceMonitor.isRuntimeThrottled.value)

        AdaptivePerformanceMonitor.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW)
        assertTrue(AdaptivePerformanceMonitor.isRuntimeThrottled.value)
        AdaptivePerformanceMonitor.resetForTest()
    }

    @Test
    fun benchmark_vibeAndHarmony() {
        val genres = arrayOf("Deep House", "Lo-Fi", "Synthwave", "Indie Pop", "Jazz", "Techno", "Classical", "Ambient")
        val keys = arrayOf("Am", "C", "Em", "G", "Dm", "F", "8A", "9B", "7A", "10B")
        val base = buildSyntheticTracks(4_000)
        val tracks = List(4_000) { i ->
            base[i].copy(
                genre = genres[i % genres.size],
                bpm = if (i % 5 == 0) 0 else 72 + (i % 68),
                musicalKey = if (i % 4 == 0) "" else keys[i % keys.size]
            )
        }
        val seed = tracks[0]
        val recent = listOf(tracks[0], tracks[8], tracks[16])

        // Warmup JIT
        repeat(100) { VibeAnalyzer.analyze(tracks[it]) }
        QueueFlowOrganizer.scoreAllHomeVibeShelves(tracks.take(300), seedTrack = seed, recentSeeds = recent, limit = 15)
        QueueFlowOrganizer.buildVibeRadioTracks(seed, tracks.take(300), VibeRadioConfig(maxTracks = 40))

        VibeAnalyzer.clearCaches()
        var t0 = System.nanoTime()
        var vibeSum = 0.0
        for (i in 0 until tracks.size) {
            vibeSum += VibeAnalyzer.analyze(tracks[i]).energy
        }
        val cold4kMs = (System.nanoTime() - t0) / 1_000_000.0

        t0 = System.nanoTime()
        for (i in 0 until tracks.size) {
            vibeSum += VibeAnalyzer.analyze(tracks[i]).valence
        }
        val warm4kMs = (System.nanoTime() - t0) / 1_000_000.0

        t0 = System.nanoTime()
        val shelves = QueueFlowOrganizer.scoreAllHomeVibeShelves(tracks, seedTrack = seed, recentSeeds = recent, limit = 15)
        val shelves12Ms = (System.nanoTime() - t0) / 1_000_000.0

        t0 = System.nanoTime()
        val radio = QueueFlowOrganizer.buildVibeRadioTracks(seed, tracks, VibeRadioConfig(maxTracks = 40))
        val radioMs = (System.nanoTime() - t0) / 1_000_000.0

        val flowInput = tracks.take(100)
        t0 = System.nanoTime()
        val flowed = QueueFlowOrganizer.organizeMagicDjFlow(flowInput, currentIndex = 0, seedAnchor = seed)
        val djFlow100Ms = (System.nanoTime() - t0) / 1_000_000.0

        // Audio FFT signal analysis (10s @ 22.05kHz mono, 120 BPM C-major)
        val sampleRate = 22_050
        val totalSamples = sampleRate * 10
        val beatInterval = sampleRate / 2
        val pcm = FloatArray(totalSamples) { i ->
            val t = i.toDouble() / sampleRate
            val inBeat = i % beatInterval
            val env = if (inBeat < (sampleRate * 0.18).toInt()) {
                1.0 - (inBeat / (sampleRate * 0.18))
            } else 0.12
            val triad = sin(2.0 * PI * 261.63 * t) + 0.75 * sin(2.0 * PI * 329.63 * t) + 0.7 * sin(2.0 * PI * 392.00 * t)
            (triad * 0.25 * env).toFloat().coerceIn(-1f, 1f)
        }
        repeat(2) { AudioVibeAnalyzer.estimateBpmAndKeyFromMonoPcm(pcm, sampleRate) }
        t0 = System.nanoTime()
        val audioSig = AudioVibeAnalyzer.estimateBpmAndKeyFromMonoPcm(pcm, sampleRate)
        val audioFftMs = (System.nanoTime() - t0) / 1_000_000.0

        println(
            "[BENCHMARK_VIBE] analyze4kCold=${"%.2f".format(cold4kMs)}ms | " +
                "analyze4kWarm=${"%.2f".format(warm4kMs)}ms | " +
                "all12HomeShelves4k=${"%.2f".format(shelves12Ms)}ms | " +
                "vibeRadio4k=${"%.2f".format(radioMs)}ms | " +
                "djFlow100=${"%.2f".format(djFlow100Ms)}ms | " +
                "audioFft10s=${"%.2f".format(audioFftMs)}ms " +
                "(guards=shelves:${shelves.size},radio:${radio.size},flow:${flowed.size},bpm:${audioSig.bpm},key:${audioSig.musicalKey},sum:${"%.1f".format(vibeSum)})"
        )
        assertTrue(shelves.isNotEmpty() && radio.isNotEmpty() && flowed.size == 100 && audioSig.bpm in 116..124)
    }
}

