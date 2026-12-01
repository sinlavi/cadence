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
import com.example.data.db.TrackEntity
import com.example.data.lyrics.LrcParser
import com.example.data.lyrics.LyricsSyncEngine
import com.example.data.smart.SmartPlaylistEvaluator
import com.example.ui.theme.AdaptivePerformanceMonitor
import com.example.ui.viewmodel.computePrimaryArtistStats
import com.example.ui.viewmodel.detectDuplicateTrackGroups
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PerformanceBenchmarkTest {

    private fun buildSyntheticTracks(count: Int): List<TrackEntity> {
        val formats = arrayOf("MP3", "FLAC", "M4A", "OPUS")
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
                year = 2010 + (i % 16)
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
}
