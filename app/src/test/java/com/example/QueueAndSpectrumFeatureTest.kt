package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.example.data.db.TrackEntity
import com.example.player.AudioVibeAnalyzer
import com.example.player.MusicalKeyInfo
import com.example.player.QueueFlowOrganizer
import com.example.player.QuickVibePreset
import com.example.player.VibeAnalyzer
import com.example.player.VibeCategory
import com.example.player.VibeFlowOrdering
import com.example.player.VibePlaylistBuilderConfig
import com.example.player.VibeRadioBlendMode
import com.example.player.VibeRadioConfig
import com.example.ui.screens.LyricCardStyle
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
import kotlin.random.Random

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
    fun quickVibePresets_selectAppropriateTracks() {
        val library = listOf(
            testTrack(1L, title = "Late Midnight Piano", artist = "A", genre = "Ambient", bpm = 78, format = "MP3", bitrateKbps = 192, bitDepth = 16, playCount = 5),
            testTrack(2L, title = "EDM Blast", artist = "B", genre = "Electronic", bpm = 136, format = "MP3", bitrateKbps = 128, bitDepth = 16, playCount = 12),
            testTrack(3L, title = "Studio Master", artist = "C", genre = "Rock", bpm = 116, format = "FLAC", bitrateKbps = 1411, sampleRateHz = 96000, bitDepth = 24, playCount = 9),
            testTrack(4L, title = "Deep Unheard Gem", artist = "D", genre = "Folk", bpm = 95, format = "FLAC", bitrateKbps = 900, bitDepth = 16, playCount = 0)
        )

        val audiophile = QueueFlowOrganizer.buildQuickVibeQueue(QuickVibePreset.HI_RES_AUDIOPHILE, library, limit = 2, random = Random(42))
        assertEquals(2, audiophile.size)
        assertTrue(audiophile.all { it.format == "FLAC" })

        val hidden = QueueFlowOrganizer.buildQuickVibeQueue(QuickVibePreset.HIDDEN_GEMS, library, limit = 2, random = Random(42))
        assertTrue(hidden.any { it.id == 4L })

        val chill = QueueFlowOrganizer.buildQuickVibeQueue(QuickVibePreset.LATE_NIGHT, library, limit = 2, random = Random(42))
        assertTrue(chill.any { it.id == 1L })

        val roulette = QueueFlowOrganizer.buildQuickVibeQueue(QuickVibePreset.ROULETTE, library, limit = 3, random = Random(7))
        assertEquals(3, roulette.size)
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
    fun harmonicMatchPreset_prioritizesCamelotAndTempoCompatibleTracks() {
        val seed = testTrack(1L, title = "Seed Track", artist = "S", genre = "House", bpm = 122, musicalKey = "8A")
        val compat = testTrack(2L, title = "Harmonic Partner", artist = "H", genre = "House", bpm = 124, musicalKey = "9A")
        val relative = testTrack(3L, title = "Relative Maj", artist = "R", genre = "Deep House", bpm = 120, musicalKey = "8B")
        val clash = testTrack(4L, title = "Clashing Metal", artist = "M", genre = "Death Metal", bpm = 178, musicalKey = "2A")

        val mix = QueueFlowOrganizer.buildQuickVibeQueue(
            preset = QuickVibePreset.HARMONIC_MATCH,
            tracks = listOf(seed, compat, relative, clash),
            seedTrack = seed,
            limit = 3,
            random = Random(11)
        )
        assertEquals(3, mix.size)
        assertEquals(1L, mix.first().id)
        val ids = mix.map { it.id }.toSet()
        assertTrue(2L in ids && 3L in ids)
        assertFalse(4L in ids)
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
    fun vibeDetailScoring_returnsScoredTracksAndReasons() {
        val late = testTrack(1L, title = "Midnight Rain", artist = "Luna", genre = "Lo-Fi", bpm = 76, musicalKey = "Am")
        val pump = testTrack(2L, title = "Club Rave", artist = "Volt", genre = "Techno", bpm = 138, musicalKey = "F#m")
        val scored = QueueFlowOrganizer.scoreQuickVibeCandidates(
            preset = QuickVibePreset.LATE_NIGHT,
            tracks = listOf(pump, late),
            limit = 10
        )
        assertEquals(2, scored.size)
        assertEquals(1L, scored.first().track.id)
        assertTrue(scored.first().reason.isNotBlank())
    }

    @Test
    fun vibeRadio_blendsSimilarityAndHarmonicTempoLocks() {
        val seed = testTrack(1L, title = "House Seed", artist = "DJ A", genre = "Deep House", year = 2023, bpm = 122, musicalKey = "8A")
        val compatHouse = testTrack(2L, title = "Sibling Cut", artist = "DJ B", genre = "Deep House", year = 2022, bpm = 124, musicalKey = "9A")
        val halfTime = testTrack(3L, title = "Half Time Dub", artist = "DJ C", genre = "House", year = 2021, bpm = 61, musicalKey = "8B")
        val wrongKeyFast = testTrack(4L, title = "Hardcore", artist = "DJ D", genre = "Gabber", year = 2020, bpm = 175, musicalKey = "2A")

        val strictStation = QueueFlowOrganizer.buildVibeRadioTracks(
            seed = seed,
            tracks = listOf(seed, compatHouse, halfTime, wrongKeyFast),
            config = VibeRadioConfig(
                blendMode = VibeRadioBlendMode.STRICT_VIBE,
                lockHarmonicKey = true,
                lockTempo = true,
                allowHalfDoubleBpm = true,
                tempoTolerancePct = 10,
                maxTracks = 10
            )
        )
        assertEquals(1L, strictStation.first().track.id)
        val ids = strictStation.map { it.track.id }.toSet()
        assertTrue(2L in ids)
        assertTrue(3L in ids)
        assertFalse(4L in ids)
    }

    @Test
    fun vibeHarmonyBuilder_filtersKeyBpmAndOrdersFlow() {
        val t1 = testTrack(1L, title = "Warmup", artist = "A", genre = "House", bpm = 118, musicalKey = "8A")
        val t2 = testTrack(2L, title = "Peak", artist = "B", genre = "Techno", bpm = 132, musicalKey = "9A")
        val t3 = testTrack(3L, title = "Relative", artist = "C", genre = "House", bpm = 122, musicalKey = "8B")
        val mismatch = testTrack(4L, title = "Ballad", artist = "D", genre = "Acoustic", bpm = 72, musicalKey = "2A")

        val built = QueueFlowOrganizer.buildVibeHarmonyPlaylist(
            tracks = listOf(t1, t2, t3, mismatch),
            config = VibePlaylistBuilderConfig(
                minBpm = 115,
                maxBpm = 136,
                targetCamelotCode = "8A",
                includeCompatibleKeys = true,
                ordering = VibeFlowOrdering.ENERGY_BUILD,
                maxTracks = 20
            )
        )
        val ids = built.map { it.track.id }.toSet()
        assertEquals(setOf(1L, 2L, 3L), ids)
        val trans = QueueFlowOrganizer.describeTransition(
            VibeAnalyzer.analyze(t1),
            VibeAnalyzer.analyze(t3)
        )
        assertTrue(trans.isSmooth)
        assertTrue(trans.label.contains("8A"))
    }
}

