package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.example.core.model.HomeShortcutItem
import com.example.core.model.HomeShortcutKind
import com.example.core.model.HomeShortcutSorter
import com.example.core.model.SmartCombinator
import com.example.core.model.SmartCondition
import com.example.core.model.SmartField
import com.example.core.model.SmartOperator
import com.example.core.model.SmartPlaylistDefinition
import com.example.core.model.SmartRuleGroup
import com.example.data.db.QueueTrackJoined
import com.example.data.db.TrackEntity
import com.example.data.preferences.AppSettingsSnapshot
import com.example.data.smart.SmartPlaylistEvaluator
import com.example.player.AudioVibeAnalyzer
import com.example.player.MusicalKeyInfo
import com.example.player.QueueFlowOrganizer
import com.example.player.SpectrumFftAnalyzer
import com.example.player.VibeAnalyzer
import com.example.player.VibeCategory
import com.example.player.VibeRadioConfig
import com.example.player.VolumeZeroAutoPausePolicy
import com.example.ui.screens.LyricCardStyle
import com.example.ui.screens.buildIndexedQueueRows
import com.example.ui.screens.resolveLyricCardPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.PI
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QueueAndSpectrumFeatureTest {

    private fun testTrack(
        id: Long,
        title: String = "Track $id",
        artist: String = "Artist $id",
        album: String = "Album $id",
        genre: String = "Indie",
        year: Int = 2022,
        bpm: Int = 110,
        musicalKey: String = "",
        grouping: String = "",
        format: String = "FLAC",
        bitrateKbps: Int = 950,
        sampleRateHz: Int = 48000,
        bitDepth: Int = 24,
        playCount: Int = 2,
        isFavorite: Boolean = false
    ) = TrackEntity(
        id = id,
        contentUri = "content://media/external/audio/media/$id",
        title = title,
        artist = artist,
        album = album,
        genre = genre,
        grouping = grouping,
        musicalKey = musicalKey,
        year = year,
        bpm = bpm,
        format = format,
        bitrateKbps = bitrateKbps,
        sampleRateHz = sampleRateHz,
        bitDepth = bitDepth,
        playCount = playCount,
        isFavorite = isFavorite
    )

    @Test
    fun magicDjFlow_keepsCurrentAndPastPinned_andBreaksArtistStreaks() {
        val seed = listOf(
            testTrack(1L, artist = "Alpha", genre = "Synthwave", bpm = 120),
            testTrack(2L, artist = "Beta", genre = "Synthwave", bpm = 122),
            testTrack(3L, artist = "Beta", genre = "Synthwave", bpm = 121),
            testTrack(4L, artist = "Beta", genre = "Jazz", bpm = 92),
            testTrack(5L, artist = "Gamma", genre = "Synthwave", bpm = 123),
            testTrack(6L, artist = "Delta", genre = "Synthwave", bpm = 124)
        )

        val organized = QueueFlowOrganizer.organizeMagicDjFlow(seed, currentIndex = 1)

        // Tracks 0..1 must remain completely untouched
        assertEquals(listOf(1L, 2L), organized.take(2).map { it.id })
        // Full multiset must be preserved
        assertEquals(seed.map { it.id }.sorted(), organized.map { it.id }.sorted())
        // Should separate Beta (#2) from immediately playing Beta (#3/#4) next
        assertFalse(
            "Next track after #2 (Beta) should not be Beta when other artists exist",
            organized[2].artist == "Beta"
        )
        // And there should be no adjacent identical-artist pairs in the whole sequence
        for (i in 0 until organized.lastIndex) {
            assertFalse(
                "Adjacent same artist at $i -> ${i + 1}: ${organized[i].artist}",
                organized[i].artist == organized[i + 1].artist
            )
        }
    }

    @Test
    fun buildIndexedQueueRows_handlesDuplicateTrackIdsAndStableKeysAcrossReorder() {
        fun qItem(entryId: Long, pos: Int, trackId: Long) = QueueTrackJoined(
            queueEntryId = entryId,
            position = pos,
            trackId = trackId,
            title = "Track $trackId",
            artist = "Artist $trackId",
            album = "Album $trackId",
            durationMs = 180_000L,
            contentUri = "content://media/$trackId",
            artworkUri = null,
            codec = "FLAC",
            bitrateKbps = 900,
            sampleRateHz = 48000,
            isFavorite = false
        )
        val base = listOf(
            qItem(1L, 0, 10L),
            qItem(2L, 1, 20L),
            qItem(3L, 2, 10L)
        )
        val rows = buildIndexedQueueRows(base)
        assertEquals(listOf("q_10_0", "q_20_0", "q_10_1"), rows.map { it.uid })
        assertEquals(rows.size, rows.map { it.uid }.distinct().size)

        // Simulating a DB rewrite where queueEntryId changes while trackId sequence stays consistent
        val reordered = listOf(
            qItem(99L, 0, 20L),
            qItem(100L, 1, 10L),
            qItem(101L, 2, 10L)
        )
        val reorderedRows = buildIndexedQueueRows(reordered)
        assertEquals(listOf("q_20_0", "q_10_0", "q_10_1"), reorderedRows.map { it.uid })
    }

    @Test
    fun newLyricCardStyles_maintainAccessibleContrast() {
        val styles = listOf(LyricCardStyle.MIDNIGHT, LyricCardStyle.SUNSET)
        styles.forEach { style ->
            val p = resolveLyricCardPalette(
                style = style,
                themePrimary = Color(0xFF4F46E5),
                artworkPalette = null
            )
            val topContrast = ColorUtils.calculateContrast(p.ink.toArgb(), p.topBg.toArgb())
            val bottomContrast = ColorUtils.calculateContrast(p.ink.toArgb(), p.bottomBg.toArgb())
            assertTrue("${style.name} topBg contrast $topContrast too low", topContrast >= 4.5)
            assertTrue("${style.name} bottomBg contrast $bottomContrast too low", bottomContrast >= 4.5)
        }
    }

    @Test
    fun musicalKeyParserAndHarmonicCompatibility_handlesCamelotOpenKeyAndCircleOfFifths() {
        val am = MusicalKeyInfo.parse("Am")!!
        val camelotAm = MusicalKeyInfo.parse("8A")!!
        val openAm = MusicalKeyInfo.parse("1m")!!
        val cMajor = MusicalKeyInfo.parse("C major")!!
        val em = MusicalKeyInfo.parse("E minor")!! // 9A (+1 fifth)
        val ebm = MusicalKeyInfo.parse("Ebm")!!     // 2A (tritone away from 8A)

        assertEquals("8A", am.camelotCode)
        assertEquals(am.pitchClass, camelotAm.pitchClass)
        assertEquals(am.isMinor, camelotAm.isMinor)
        assertEquals(am.camelotCode, openAm.camelotCode)
        assertEquals("8B", cMajor.camelotCode)
        assertEquals("9A", em.camelotCode)

        val same = MusicalKeyInfo.harmonicCompatibility(am, camelotAm)
        val relative = MusicalKeyInfo.harmonicCompatibility(am, cMajor)
        val fifth = MusicalKeyInfo.harmonicCompatibility(am, em)
        val clash = MusicalKeyInfo.harmonicCompatibility(am, ebm)

        assertTrue("Expected same key ($same) > relative ($relative)", same > relative)
        assertTrue("Expected relative major/minor ($relative) > fifth ($fifth)", relative > fifth)
        assertTrue("Expected fifth step ($fifth) > tritone clash ($clash)", fifth > clash)
        assertTrue(clash < 0.0)
    }

    @Test
    fun vibeAnalyzer_usesBpmMusicalKeyGenreAndHalfTimeEquivalence() {
        assertEquals(125, VibeAnalyzer.parseBpmValue("124.6 BPM"))
        assertTrue(VibeAnalyzer.tempoCompatibility(72, 144) > 15.0)
        assertTrue(VibeAnalyzer.tempoCompatibility(70, 128) < 0.0)

        val lateNight = VibeAnalyzer.analyze(
            testTrack(10L, title = "Midnight Rain", genre = "Lo-Fi", bpm = 78, musicalKey = "Am")
        )
        assertEquals(VibeCategory.NOCTURNAL_CHILL, lateNight.primaryVibe)
        assertTrue(lateNight.nocturnal > 0.7f)

        val highEnergy = VibeAnalyzer.analyze(
            testTrack(11L, title = "Club Anthem (Remix)", genre = "Techno", bpm = 136, musicalKey = "F#m")
        )
        assertEquals(VibeCategory.HIGH_ENERGY, highEnergy.primaryVibe)
        assertTrue(highEnergy.energy > 0.7f)

        val feelGood = VibeAnalyzer.analyze(
            testTrack(12L, title = "Golden Summer", genre = "Nu-Disco", bpm = 118, musicalKey = "C major")
        )
        assertEquals(VibeCategory.FEEL_GOOD, feelGood.primaryVibe)
        assertTrue(feelGood.valence > 0.65f)
    }

    @Test
    fun harmonicDjCompatibility_prioritizesCamelotAndTempoCompatibleTracks() {
        val seed = testTrack(1L, title = "Seed Track", artist = "S", genre = "House", bpm = 122, musicalKey = "8A")
        val compat = testTrack(2L, title = "Harmonic Partner", artist = "H", genre = "House", bpm = 124, musicalKey = "9A")
        val relative = testTrack(3L, title = "Relative Maj", artist = "R", genre = "Deep House", bpm = 120, musicalKey = "8B")
        val clash = testTrack(4L, title = "Clashing Metal", artist = "M", genre = "Death Metal", bpm = 178, musicalKey = "2A")

        val codes = QueueFlowOrganizer.compatibleCamelotCodes("8A").split(",").map { it.trim() }.toSet()
        assertTrue("8A" in codes && "9A" in codes && "8B" in codes)
        assertFalse("2A" in codes)

        val ranked = QueueFlowOrganizer.rankForHarmonicSeed(listOf(clash, relative, seed, compat), seed, applyDjFlow = false)
        assertEquals(1L, ranked.first().id)
        assertEquals(4L, ranked.last().id)
    }

    @Test
    fun audioVibeAnalyzer_estimatesBpmAndMusicalKeyFromSyntheticPcm() {
        val sampleRate = 11025
        val durationSec = 10
        val totalSamples = sampleRate * durationSec
        val samples = FloatArray(totalSamples)

        // Generate 120 BPM kick transients (2 beats/sec) over a C-major triad (C4 + E4 + G4)
        val beatIntervalSamples = sampleRate / 2 // 120 BPM = 0.5s
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate.toDouble()
            val posInBeat = i % beatIntervalSamples
            val kickEnv = if (posInBeat < 900) {
                kotlin.math.exp(-posInBeat / 180.0)
            } else {
                0.0
            }
            val kick = kickEnv * sin(2.0 * PI * 75.0 * t) * 0.70
            val chord = (
                sin(2.0 * PI * 261.63 * t) + // C4
                    sin(2.0 * PI * 329.63 * t) + // E4
                    sin(2.0 * PI * 392.00 * t)   // G4
                ) * 0.14
            samples[i] = (kick + chord).toFloat().coerceIn(-1f, 1f)
        }

        val analysis = AudioVibeAnalyzer.estimateBpmAndKeyFromMonoPcm(samples, sampleRate)
        assertTrue("Expected ~120 BPM, got ${analysis.bpm}", analysis.bpm in 116..124)
        assertEquals("C", analysis.musicalKey)
        assertEquals("8B", analysis.keyInfo?.camelotCode)
    }


    @Test
    fun artistMoodRadio_picksSeedArtistAndOrdersByMoodProximityRegardlessOfStyleOrHarmony() {
        val seed = testTrack(1L, title = "Midnight Tears", artist = "Luna", genre = "R&B", year = 2023, bpm = 86, musicalKey = "5A")
        val lunaSadTwin = testTrack(2L, title = "Lonely Rain Shadow", artist = "Luna", genre = "Metal", year = 2020, bpm = 174, musicalKey = "11B")
        val lunaGuestCollab = testTrack(3L, title = "Happy Party Sunlight", artist = "Kai feat. Luna", genre = "Pop", year = 2022, bpm = 86, musicalKey = "5A")
        val otherArtistSameGenreHarmony = testTrack(4L, title = "Crying Alone", artist = "Other Band", genre = "R&B", year = 2023, bpm = 86, musicalKey = "5A")

        val withCollabs = QueueFlowOrganizer.buildVibeRadioTracks(
            seed = seed,
            tracks = listOf(seed, lunaGuestCollab, otherArtistSameGenreHarmony, lunaSadTwin),
            config = VibeRadioConfig(includeCollaborators = true, maxTracks = 10)
        )
        assertEquals(listOf(1L, 2L, 3L), withCollabs.map { it.track.id })

        val primaryOnly = QueueFlowOrganizer.buildVibeRadioTracks(
            seed = seed,
            tracks = listOf(seed, lunaGuestCollab, otherArtistSameGenreHarmony, lunaSadTwin),
            config = VibeRadioConfig(includeCollaborators = false, maxTracks = 10)
        )
        assertEquals(listOf(1L, 2L), primaryOnly.map { it.track.id })
    }

    @Test
    fun describeTransition_reflectsCamelotAndTempoCompatibility() {
        val t1 = testTrack(1L, title = "Warmup", artist = "A", genre = "House", bpm = 118, musicalKey = "8A")
        val t3 = testTrack(3L, title = "Relative", artist = "C", genre = "House", bpm = 122, musicalKey = "8B")
        val trans = QueueFlowOrganizer.describeTransition(
            VibeAnalyzer.analyze(t1),
            VibeAnalyzer.analyze(t3)
        )
        assertTrue(trans.isSmooth)
        assertTrue(trans.label.contains("8A"))
    }

    @Test
    fun spectrumFftAnalyzer_separatesLowAndHighFrequencies_andResetsToZero() {
        val sampleRate = 44100
        val analyzer = SpectrumFftAnalyzer()
        analyzer.configureSampleRate(sampleRate)

        val bassBuffer = FloatArray(SpectrumFftAnalyzer.FFT_SIZE * 2) { i ->
            (sin(2.0 * PI * 110.0 * i / sampleRate) * 0.8).toFloat()
        }
        val bassBands = analyzer.pushSamples(bassBuffer)!!
        val lowBandPeak = bassBands.take(10).maxOrNull() ?: 0f
        val highBandAvg = bassBands.takeLast(10).average().toFloat()
        assertTrue("Expected low frequency bands ($lowBandPeak) to dominate high bands ($highBandAvg) for 110Hz sine", lowBandPeak > highBandAvg + 0.2f)

        analyzer.reset()
        assertTrue("Reset spectrum bands must all be zero", analyzer.currentBands().all { it == 0f })

        val trebleBuffer = FloatArray(SpectrumFftAnalyzer.FFT_SIZE * 2) { i ->
            (sin(2.0 * PI * 6000.0 * i / sampleRate) * 0.8).toFloat()
        }
        val trebleBands = analyzer.pushSamples(trebleBuffer)!!
        val trebleLowAvg = trebleBands.take(8).average().toFloat()
        val trebleHighPeak = trebleBands.takeLast(12).maxOrNull() ?: 0f
        assertTrue("Expected high bands ($trebleHighPeak) > low bands ($trebleLowAvg) for 6kHz sine", trebleHighPeak > trebleLowAvg + 0.2f)
    }

    @Test
    fun harmonyHomeShortcut_isIncludedInDefaults_andNonRemovable() {
        val defaults = HomeShortcutSorter.builtInDefaults()
        val harmony = defaults.firstOrNull { it.kind == HomeShortcutKind.TOOL && it.targetKey == "harmony" }
        assertTrue("Harmony shortcut must exist in builtInDefaults", harmony != null)
        assertTrue("Harmony shortcut must be protected", HomeShortcutSorter.isProtectedShortcut(harmony!!))

        val corruptedPersisted = listOf(
            harmony.copy(isRemoved = true, useCount = 3),
            HomeShortcutItem(
                id = HomeShortcutSorter.shortcutId(HomeShortcutKind.TOOL, "eq"),
                kind = HomeShortcutKind.TOOL,
                title = "Equalizer",
                targetKey = "eq",
                isRemoved = true
            )
        )
        val merged = HomeShortcutSorter.mergeWithDefaults(corruptedPersisted)
        val mergedHarmony = merged.first { it.id == harmony.id }
        assertFalse("Protected Harmony shortcut must force isRemoved = false after merge", mergedHarmony.isRemoved)

        val active = HomeShortcutSorter.sortActiveShortcuts(merged)
        assertTrue("Active shortcuts must always contain Harmony", active.any { it.id == harmony.id })
        assertFalse("Regular removed EQ shortcut must stay hidden", active.any { it.targetKey == "eq" })
        assertTrue("hasRemovedDefaults must ignore protected items and still detect normal removed defaults", HomeShortcutSorter.hasRemovedDefaults(merged))

        val freshSorted = HomeShortcutSorter.sortActiveShortcuts(defaults)
        val recentPos = freshSorted.indexOfFirst { it.kind == HomeShortcutKind.LAST_PAGE }
        val trackPos = freshSorted.indexOfFirst { it.kind == HomeShortcutKind.LAST_TRACK }
        val harmonyPos = freshSorted.indexOfFirst { it.id == harmony.id }
        assertEquals("Recent Page must be index 0", 0, recentPos)
        assertEquals("Current Track must be index 1", 1, trackPos)
        assertEquals("Harmony must be index 2", 2, harmonyPos)
    }

    @Test
    fun smartSearchHarmonicSeed_matchesCompatibleKeyBpmAndVibe() {
        val seed = testTrack(101L, title = "Seed Groove", artist = "A", genre = "House", bpm = 122, musicalKey = "8A")
        val partner = testTrack(102L, title = "Next Door", artist = "B", genre = "Deep House", bpm = 124, musicalKey = "9A")
        val mismatch = testTrack(103L, title = "Heavy Metal Clash", artist = "C", genre = "Death Metal", bpm = 176, musicalKey = "2A")
        val library = listOf(seed, partner, mismatch)

        val def = SmartPlaylistDefinition(
            rootGroup = SmartRuleGroup(
                id = "seed_root",
                combinator = SmartCombinator.ALL,
                conditions = listOf(
                    SmartCondition(
                        id = "seed_cond",
                        field = SmartField.HARMONIC_SEED,
                        operator = SmartOperator.EQUALS,
                        value = "101"
                    )
                )
            )
        )
        assertTrue(SmartPlaylistEvaluator.requiresInMemoryEvaluation(def))
        val matched = SmartPlaylistEvaluator.evaluateInMemory(library, def)
        val ids = matched.map { it.id }.toSet()
        assertTrue(101L in ids)
        assertTrue(102L in ids)
        assertFalse(103L in ids)
    }

    @Test
    fun appSettingsSnapshot_roundTripsVibeRadioAndVolumeZeroConfig() {
        val json = kotlinx.serialization.json.Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
        val original = AppSettingsSnapshot(
            pauseOnVolumeZero = false,
            vibeRadioConfig = VibeRadioConfig(
                includeCollaborators = false,
                maxTracks = 45
            )
        )
        val encoded = json.encodeToString(AppSettingsSnapshot.serializer(), original)
        val decoded = json.decodeFromString(AppSettingsSnapshot.serializer(), encoded)
        assertEquals(original.vibeRadioConfig, decoded.vibeRadioConfig)
        assertEquals(original.pauseOnVolumeZero, decoded.pauseOnVolumeZero)
        assertTrue("pauseOnVolumeZero should default to true", AppSettingsSnapshot().pauseOnVolumeZero)
    }

    @Test
    fun volumeZeroAutoPausePolicy_pausesOnlyOnDropToZeroOrMuteWhileActive() {
        assertTrue(
            VolumeZeroAutoPausePolicy.shouldPauseOnVolumeDrop(
                enabled = true,
                isPlayingOrBuffering = true,
                prevVolume = 5,
                prevMuted = false,
                newVolume = 0,
                newMuted = false
            )
        )
        assertTrue(
            VolumeZeroAutoPausePolicy.shouldPauseOnVolumeDrop(
                enabled = true,
                isPlayingOrBuffering = true,
                prevVolume = 5,
                prevMuted = false,
                newVolume = 5,
                newMuted = true
            )
        )
        assertFalse(
            VolumeZeroAutoPausePolicy.shouldPauseOnVolumeDrop(
                enabled = false,
                isPlayingOrBuffering = true,
                prevVolume = 5,
                prevMuted = false,
                newVolume = 0,
                newMuted = false
            )
        )
        assertFalse(
            VolumeZeroAutoPausePolicy.shouldPauseOnVolumeDrop(
                enabled = true,
                isPlayingOrBuffering = false,
                prevVolume = 5,
                prevMuted = false,
                newVolume = 0,
                newMuted = false
            )
        )
        assertFalse(
            VolumeZeroAutoPausePolicy.shouldPauseOnVolumeDrop(
                enabled = true,
                isPlayingOrBuffering = true,
                prevVolume = 0,
                prevMuted = true,
                newVolume = 0,
                newMuted = true
            )
        )
    }

    @Test
    fun recentHeardSeeds_autoSeedsHarmonicMixRanking() {
        val recentPrimary = testTrack(10L, title = "Recent Night", artist = "A1", genre = "Deep House", bpm = 122, musicalKey = "8A")
            .copy(lastPlayedAt = 5000L)
        val recentSecondary = testTrack(11L, title = "Recent Two", artist = "A2", genre = "House", bpm = 124, musicalKey = "9A")
            .copy(lastPlayedAt = 4000L)
        val compat = testTrack(12L, title = "Harmonic Match", artist = "A3", genre = "Deep House", bpm = 121, musicalKey = "8B")
        val clash = testTrack(13L, title = "Clashing Noise", artist = "A4", genre = "Death Metal", bpm = 178, musicalKey = "2A")
        val library = listOf(clash, compat, recentSecondary, recentPrimary)

        val seeds = QueueFlowOrganizer.resolveRecentHeardSeeds(
            tracks = library,
            currentTrack = null,
            recentTrackIds = listOf(10L, 11L)
        )
        assertEquals(listOf(10L, 11L), seeds.map { it.id })

        val ranked = QueueFlowOrganizer.rankForHarmonicSeed(library, seeds.first(), applyDjFlow = false)
        assertEquals(10L, ranked.first().id)
        assertTrue(ranked.indexOfFirst { it.id == 12L } < ranked.indexOfFirst { it.id == 13L })

        val sortedByHistory = QueueFlowOrganizer.sortByRecentHeardSeeds(listOf(clash, compat), seeds)
        assertEquals(12L, sortedByHistory.first().id)
    }

    @Test
    fun applyHarmonicSeedToConditions_populatesAndResetsAllHarmonicFilters() {
        val seed = testTrack(50L, title = "Seed Anthem", artist = "Luna", genre = "Techno", bpm = 128, musicalKey = "8A")
        val initial = listOf(
            SmartCondition(id = "c_seed", field = SmartField.HARMONIC_SEED, operator = SmartOperator.EQUALS, value = "50"),
            SmartCondition(id = "c_artist", field = SmartField.ARTIST, operator = SmartOperator.CONTAINS, value = "Luna"),
            SmartCondition(id = "c_key", field = SmartField.CAMELOT_KEY, operator = SmartOperator.EQUALS, value = ""),
            SmartCondition(id = "c_bpm", field = SmartField.BPM, operator = SmartOperator.BETWEEN, value = "")
        )

        val populated = QueueFlowOrganizer.applyHarmonicSeedToConditions(initial, seed)
        val byId = populated.associateBy { it.id }

        assertEquals("Luna", byId["c_artist"]?.value)
        assertEquals(SmartOperator.EQUALS, byId["c_key"]?.operator)
        assertEquals("8A", byId["c_key"]?.value)
        assertEquals("118", byId["c_bpm"]?.value)
        assertEquals("138", byId["c_bpm"]?.secondValue)

        val cleared = QueueFlowOrganizer.applyHarmonicSeedToConditions(populated, null)
        val clearedById = cleared.associateBy { it.id }
        assertEquals("Luna", clearedById["c_artist"]?.value)
        assertEquals("", clearedById["c_key"]?.value)
        assertEquals("0", clearedById["c_bpm"]?.value)
        assertEquals("220", clearedById["c_bpm"]?.secondValue)
    }

    @Test
    fun scientificVibe_prioritizesEmotionalCohesionOverSharedArtistAndAvoidsSubstringFalsePositives() {
        val ambTrack = testTrack(201L, title = "The Ambassador Train", artist = "Popcorn Orchestra", genre = "")
        val ambProfile = VibeAnalyzer.analyze(ambTrack)
        assertTrue("Expected neutral valence without false 'sad' penalty, got ${ambProfile.valence}", ambProfile.valence >= 0.45f)

        val upbeatSeed = testTrack(202L, title = "Golden Sunlight", artist = "Shared Artist", genre = "Pop", bpm = 118, musicalKey = "C")
        val sameArtistClash = testTrack(203L, title = "Midnight Sadness", artist = "Shared Artist", genre = "Dark Ambient", bpm = 62, musicalKey = "Cm")
            .copy(isFavorite = true, rating = 5)
        val cohesiveMatch = testTrack(204L, title = "Happy Summer Glow", artist = "Other Artist", genre = "Indie Pop", bpm = 120, musicalKey = "G")

        val simClash = VibeAnalyzer.similarityScore(upbeatSeed, sameArtistClash)
        val simCohesive = VibeAnalyzer.similarityScore(upbeatSeed, cohesiveMatch)
        assertTrue(
            "Expected genuinely cohesive song ($simCohesive) to outrank same-artist mood clash ($simClash)",
            simCohesive > simClash + 15.0
        )

        val cohGood = VibeAnalyzer.cohesionScore(VibeAnalyzer.analyze(upbeatSeed), VibeAnalyzer.analyze(cohesiveMatch))
        val cohBad = VibeAnalyzer.cohesionScore(VibeAnalyzer.analyze(upbeatSeed), VibeAnalyzer.analyze(sameArtistClash))
        assertTrue("Expected higher cohesion ($cohGood) vs clash ($cohBad)", cohGood > 0.70f && cohBad < 0.45f)

        val ranked = QueueFlowOrganizer.rankForHarmonicSeed(listOf(sameArtistClash, cohesiveMatch, upbeatSeed), upbeatSeed)
        assertEquals(202L, ranked[0].id)
        assertEquals(204L, ranked[1].id)
    }
}

