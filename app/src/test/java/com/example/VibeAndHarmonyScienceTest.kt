package com.example

import com.example.core.model.SmartCombinator
import com.example.core.model.SmartCondition
import com.example.core.model.SmartField
import com.example.core.model.SmartOperator
import com.example.core.model.SmartPlaylistDefinition
import com.example.core.model.SmartRuleGroup
import com.example.data.db.TrackEntity
import com.example.data.smart.SmartPlaylistEvaluator
import com.example.player.AudioVibeAnalyzer
import com.example.player.MusicalKeyInfo
import com.example.player.QueueFlowOrganizer
import com.example.player.QuickVibePreset
import com.example.player.VibeAnalyzer
import com.example.player.VibeRadioBlendMode
import com.example.player.VibeRadioConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class VibeAndHarmonyScienceTest {

    private fun track(
        id: Long,
        title: String = "Track $id",
        artist: String = "Artist $id",
        genre: String = "",
        year: Int = 2022,
        bpm: Int = 0,
        musicalKey: String = "",
        favorite: Boolean = false,
        rating: Int = 0
    ): TrackEntity = TrackEntity(
        id = id,
        contentUri = "content://media/external/audio/media/$id",
        title = title,
        artist = artist,
        album = "Album $id",
        genre = genre,
        year = year,
        bpm = bpm,
        musicalKey = musicalKey,
        durationMs = 210_000L,
        isFavorite = favorite,
        rating = rating
    )

    @Test
    fun audioVibeAnalyzer_fftChromagram_detectsCMajorAndAMinorAt120Bpm() {
        val sampleRate = 22_050
        val totalSamples = sampleRate * 10
        val beatInterval = sampleRate / 2 // 120 BPM

        // 1. C major triad (C4, E4, G4)
        val cMajorPcm = FloatArray(totalSamples) { i ->
            val t = i.toDouble() / sampleRate
            val inBeat = i % beatInterval
            val env = if (inBeat < (sampleRate * 0.18).toInt()) 1.0 - (inBeat / (sampleRate * 0.18)) else 0.12
            val triad = sin(2.0 * PI * 261.63 * t) + 0.75 * sin(2.0 * PI * 329.63 * t) + 0.70 * sin(2.0 * PI * 392.00 * t)
            (triad * 0.25 * env).toFloat().coerceIn(-1f, 1f)
        }
        val cRes = AudioVibeAnalyzer.estimateBpmAndKeyFromMonoPcm(cMajorPcm, sampleRate)
        assertTrue("Expected ~120 BPM, got ${cRes.bpm}", cRes.bpm in 116..124)
        assertEquals("C", cRes.musicalKey)
        assertEquals("8B", cRes.keyInfo?.camelotCode)

        // 2. A minor triad (A3=220Hz, C4=261.63Hz, E4=329.63Hz)
        val aMinorPcm = FloatArray(totalSamples) { i ->
            val t = i.toDouble() / sampleRate
            val inBeat = i % beatInterval
            val env = if (inBeat < (sampleRate * 0.18).toInt()) 1.0 - (inBeat / (sampleRate * 0.18)) else 0.12
            val triad = sin(2.0 * PI * 220.00 * t) + 0.78 * sin(2.0 * PI * 261.63 * t) + 0.72 * sin(2.0 * PI * 329.63 * t)
            (triad * 0.25 * env).toFloat().coerceIn(-1f, 1f)
        }
        val aRes = AudioVibeAnalyzer.estimateBpmAndKeyFromMonoPcm(aMinorPcm, sampleRate)
        assertEquals("Am", aRes.musicalKey)
        assertEquals("8A", aRes.keyInfo?.camelotCode)
    }

    @Test
    fun camelotAndTempoCompatibility_preserveTheoreticalHierarchy() {
        val k8a = MusicalKeyInfo.parse("Am")!!
        val k8b = MusicalKeyInfo.parse("C")!!
        val k9a = MusicalKeyInfo.parse("Em")!!
        val k9b = MusicalKeyInfo.parse("G")!!
        val k2a = MusicalKeyInfo.parse("Ebm")!! // Tritone clash vs Am

        val same = MusicalKeyInfo.harmonicCompatibility(k8a, k8a)
        val rel = MusicalKeyInfo.harmonicCompatibility(k8a, k8b)
        val fifth = MusicalKeyInfo.harmonicCompatibility(k8a, k9a)
        val diag = MusicalKeyInfo.harmonicCompatibility(k8a, k9b)
        val tritone = MusicalKeyInfo.harmonicCompatibility(k8a, k2a)

        assertTrue(same > rel && rel > fifth && fifth >= 25.0)
        assertTrue(diag >= 16.0 && tritone < 0.0)

        assertTrue(VibeAnalyzer.tempoCompatibility(72, 144) > 15.0)
        assertTrue(VibeAnalyzer.tempoCompatibility(70, 128) < 0.0)
    }

    @Test
    fun vibeSimilarity_favorsMoodCohesionOverSameArtistAndAvoidsSubstringBleed() {
        // Word boundaries: "Ambassador" != "sad", "Popcorn" != "pop", "Train" != "rain"
        val amb = track(1L, title = "The Ambassador Train", artist = "Popcorn Orchestra")
        val ambP = VibeAnalyzer.analyze(amb)
        assertTrue("Expected neutral valence without 'sad' substring false hit, got ${ambP.valence}", ambP.valence >= 0.45f)

        val seed = track(10L, title = "Golden Sunlight", artist = "Shared Artist", genre = "Pop", bpm = 118, musicalKey = "C")
        val clashSameArtist = track(
            11L,
            title = "Midnight Sadness",
            artist = "Shared Artist",
            genre = "Dark Ambient",
            bpm = 62,
            musicalKey = "Cm",
            favorite = true,
            rating = 5
        )
        val cohesiveOther = track(
            12L,
            title = "Happy Summer Glow",
            artist = "Another Artist",
            genre = "Indie Pop",
            bpm = 120,
            musicalKey = "G"
        )

        val simClash = VibeAnalyzer.similarityScore(seed, clashSameArtist)
        val simGood = VibeAnalyzer.similarityScore(seed, cohesiveOther)
        assertTrue("Expected cohesive track ($simGood) >> same-artist mood clash ($simClash)", simGood > simClash + 15.0)

        val cohGood = VibeAnalyzer.cohesionScore(VibeAnalyzer.analyze(seed), VibeAnalyzer.analyze(cohesiveOther))
        val cohClash = VibeAnalyzer.cohesionScore(VibeAnalyzer.analyze(seed), VibeAnalyzer.analyze(clashSameArtist))
        assertTrue("Expected high cohesion ($cohGood) vs low ($cohClash)", cohGood > 0.70f && cohClash < 0.45f)

        // Persian affective keywords check
        val persianChill = track(13L, title = "شب باران و تنهایی آرام", artist = "سنتی", genre = "سنتی")
        val persianChillP = VibeAnalyzer.analyze(persianChill)
        assertTrue("Expected nocturnal >= 0.65 for Persian night/rain cues", persianChillP.nocturnal >= 0.65f)
    }

    @Test
    fun queueFlow_harmonicSeed_smartSearch_and_vibeRadioWorkCohesively() {
        val seed = track(101L, title = "Seed Groove", artist = "A", genre = "Deep House", bpm = 122, musicalKey = "8A")
        val partner = track(102L, title = "Velvet Pulse", artist = "B", genre = "Deep House", bpm = 124, musicalKey = "9A")
        val partner2 = track(103L, title = "Solar House", artist = "C", genre = "House", bpm = 120, musicalKey = "8B")
        val clash = track(104L, title = "Death Cry", artist = "D", genre = "Death Metal", bpm = 176, musicalKey = "2A")
        val library = listOf(clash, partner2, partner, seed)

        // 1. SmartPlaylistEvaluator HARMONIC_SEED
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
        val matched = SmartPlaylistEvaluator.evaluateInMemory(library, def).map { it.id }.toSet()
        assertTrue(101L in matched && 102L in matched && 103L in matched)
        assertFalse(104L in matched)

        // 2. rankForHarmonicSeed puts seed first, cohesive next, clash last
        val ranked = QueueFlowOrganizer.rankForHarmonicSeed(library, seed, applyDjFlow = true)
        assertEquals(101L, ranked.first().id)
        assertEquals(104L, ranked.last().id)

        // 3. organizeMagicDjFlow pins 0..currentIndex and avoids back-to-back artist streaks
        val pinned = track(201L, artist = "Solo Artist")
        val nextSame = track(202L, artist = "Solo Artist")
        val altArtist = track(203L, artist = "Different Artist")
        val altArtist2 = track(204L, artist = "Third Artist")
        val flowed = QueueFlowOrganizer.organizeMagicDjFlow(
            listOf(seed, pinned, nextSame, altArtist, altArtist2),
            currentIndex = 1
        )
        assertEquals(listOf(101L, 201L), flowed.take(2).map { it.id })
        assertTrue("Expected Solo Artist not repeated at index 2", flowed[2].artist != "Solo Artist")

        // 4. Vibe Radio strictly excludes clashing BPM/Key
        val radio = QueueFlowOrganizer.buildVibeRadioTracks(
            seed = seed,
            tracks = library,
            config = VibeRadioConfig(
                blendMode = VibeRadioBlendMode.STRICT_VIBE,
                lockHarmonicKey = true,
                lockTempo = true,
                tempoTolerancePct = 10
            )
        )
        assertEquals(101L, radio.first().track.id)
        assertFalse(radio.any { it.track.id == 104L })

        // 5. All home shelves return cohesive picks
        val shelves = QueueFlowOrganizer.scoreAllHomeVibeShelves(library, seedTrack = seed, limit = 4)
        assertTrue(shelves.containsKey(QuickVibePreset.CLUB_GROOVE))
    }
}
