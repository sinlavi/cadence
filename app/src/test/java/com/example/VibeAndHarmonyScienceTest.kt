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

    @Test
    fun audioVibeAnalyzer_calibrates432HzDetunedAndBassAnchoredRelativeKeys() {
        val sampleRate = 11_025
        val totalSamples = sampleRate * 8
        val tuningRatio432 = 432.0 / 440.0

        // C major detuned to A4=432Hz with strong C2 (65.41Hz) bass root
        val cMajor432 = FloatArray(totalSamples) { i ->
            val t = i.toDouble() / sampleRate
            val bass = 0.85 * sin(2.0 * PI * (65.41 * tuningRatio432) * t)
            val chord = sin(2.0 * PI * (261.63 * tuningRatio432) * t) +
                0.78 * sin(2.0 * PI * (329.63 * tuningRatio432) * t) +
                0.72 * sin(2.0 * PI * (392.00 * tuningRatio432) * t)
            ((bass + chord) * 0.22).toFloat().coerceIn(-1f, 1f)
        }
        val cRes = AudioVibeAnalyzer.estimateBpmAndKeyFromMonoPcm(cMajor432, sampleRate)
        assertEquals("C", cRes.musicalKey)

        // A minor with A1/A2 bass root (110Hz) and C-E-A voices
        val aMinorBass = FloatArray(totalSamples) { i ->
            val t = i.toDouble() / sampleRate
            val bass = 0.90 * sin(2.0 * PI * 110.0 * t)
            val chord = sin(2.0 * PI * 220.0 * t) +
                0.76 * sin(2.0 * PI * 261.63 * t) +
                0.72 * sin(2.0 * PI * 329.63 * t)
            ((bass + chord) * 0.22).toFloat().coerceIn(-1f, 1f)
        }
        val aRes = AudioVibeAnalyzer.estimateBpmAndKeyFromMonoPcm(aMinorBass, sampleRate)
        assertEquals("Am", aRes.musicalKey)
    }

    @Test
    fun harmonyMatching_preventsSameAlbumFloodingAndSurfacesCrossAlbumTwins() {
        val seed = TrackEntity(
            id = 300L,
            contentUri = "content://300",
            title = "Album Opening",
            artist = "Anchor Band",
            album = "Shared LP",
            genre = "Synthpop",
            year = 2021,
            bpm = 120,
            musicalKey = "8A"
        )
        // 5 sibling tracks from the exact same LP (unscanned / slightly different energy or incompatible keys)
        val albumSiblings = (1..5).map { idx ->
            TrackEntity(
                id = 300L + idx,
                contentUri = "content://${300 + idx}",
                title = "LP Track $idx",
                artist = "Anchor Band",
                album = "Shared LP",
                genre = "Synthpop",
                year = 2021,
                bpm = if (idx <= 2) 120 else 0,
                musicalKey = if (idx == 1) "8A" else "" // Only idx 1 is scanned/same key; others unscanned
            )
        }
        // 4 true cross-album harmonic twins from completely different artists, genres & years
        val crossAlbumTwins = listOf(
            TrackEntity(id = 401L, contentUri = "content://401", title = "Night Twin 1", artist = "Artist X", album = "LP X", genre = "Nu-Disco", year = 2016, bpm = 122, musicalKey = "9A"),
            TrackEntity(id = 402L, contentUri = "content://402", title = "Night Twin 2", artist = "Artist Y", album = "LP Y", genre = "Electro", year = 2018, bpm = 118, musicalKey = "8B"),
            TrackEntity(id = 403L, contentUri = "content://403", title = "Night Twin 3", artist = "Artist Z", album = "LP Z", genre = "Synthwave", year = 2023, bpm = 120, musicalKey = "8A"),
            TrackEntity(id = 404L, contentUri = "content://404", title = "Night Twin 4", artist = "Artist W", album = "LP W", genre = "Indie Dance", year = 2015, bpm = 121, musicalKey = "7A")
        )
        val library = listOf(seed) + albumSiblings + crossAlbumTwins

        // 1. SmartPlaylistEvaluator HARMONIC_SEED rejects unscanned same-album tracks when seed has key/BPM
        val smartDef = SmartPlaylistDefinition(
            rootGroup = SmartRuleGroup(
                id = "r",
                combinator = SmartCombinator.ALL,
                conditions = listOf(
                    SmartCondition(id = "c", field = SmartField.HARMONIC_SEED, operator = SmartOperator.EQUALS, value = "300")
                )
            )
        )
        val smartIds = SmartPlaylistEvaluator.evaluateInMemory(library, smartDef).map { it.id }.toSet()
        assertFalse("Unscanned same-album sibling 303 must not leak into strict HARMONIC_SEED", 303L in smartIds)
        assertTrue(401L in smartIds && 402L in smartIds && 403L in smartIds && 404L in smartIds)

        // 2. HARMONIC_MATCH top 5 prioritizes cross-album twins over same-album flooding
        val harmonicMix = QueueFlowOrganizer.scoreQuickVibeCandidates(
            preset = QuickVibePreset.HARMONIC_MATCH,
            tracks = library,
            seedTrack = seed,
            limit = 5
        )
        val top5Ids = harmonicMix.map { it.track.id }.toSet()
        val sameAlbumOthersInTop5 = harmonicMix.drop(1).count { it.track.album == "Shared LP" }
        assertTrue("Expected cross-album matches to dominate top 5 (sameAlbumOthers=$sameAlbumOthersInTop5)", sameAlbumOthersInTop5 <= 1)
        assertTrue(403L in top5Ids && 401L in top5Ids)

        // 3. rankForHarmonicSeed keeps cross-album twins ahead of unscanned album siblings
        val rankedIds = QueueFlowOrganizer.rankForHarmonicSeed(library, seed, applyDjFlow = false).map { it.id }
        val posTwin = rankedIds.indexOf(403L)
        val posUnscannedSibling = rankedIds.indexOf(303L)
        assertTrue("Expected cross-album scanned twin ($posTwin) ahead of unscanned album sibling ($posUnscannedSibling)", posTwin < posUnscannedSibling)
    }

    @Test
    fun homeVibeShelves_omitSparseOrUnqualifiedShelvesWhenMinTracksNotMet() {
        val electronicTracks = (1L..6L).map { id ->
            track(
                id = id,
                title = "Club Pulse $id",
                artist = "DJ $id",
                genre = "House",
                year = 2024,
                bpm = 124,
                musicalKey = "8A"
            ).copy(format = "MP3", bitrateKbps = 192, playCount = 12)
        }
        val singleThrowbackAcoustic = track(
            id = 50L,
            title = "Old Acoustic Memory",
            artist = "Folk Singer",
            genre = "Acoustic",
            year = 1998,
            bpm = 82,
            musicalKey = "5A"
        ).copy(format = "FLAC", bitDepth = 24, sampleRateHz = 96_000, playCount = 1)

        val shelves = QueueFlowOrganizer.scoreAllHomeVibeShelves(
            tracks = electronicTracks + singleThrowbackAcoustic,
            limit = 15,
            minTracks = 4
        )
        assertTrue(QuickVibePreset.CLUB_GROOVE in shelves)
        assertFalse(QuickVibePreset.HI_RES_AUDIOPHILE in shelves)
        assertFalse(QuickVibePreset.THROWBACK_CLASSICS in shelves)
        assertFalse(QuickVibePreset.ACOUSTIC_UNPLUGGED in shelves)
    }

    @Test
    fun harmonySearch_builderMatchesMoodTwinsAcrossDifferentKeysAndTempos() {
        val seed = track(
            id = 600L,
            title = "Midnight Rain",
            artist = "Artist 1",
            genre = "R&B",
            year = 2021,
            bpm = 86,
            musicalKey = "5A" // Cm
        )
        val moodTwinDiffKeyHalfTime = track(
            id = 601L,
            title = "Velvet Tears",
            artist = "Artist 2",
            genre = "Soul",
            year = 2022,
            bpm = 172, // double-time feel, Cm -> Dm (7A)
            musicalKey = "7A"
        )
        val moodTwinCloseBpmDiffKey = track(
            id = 602L,
            title = "Lonely Dusk",
            artist = "Artist 3",
            genre = "Neo Soul",
            year = 2020,
            bpm = 96,
            musicalKey = "1A" // Abm (non-adjacent key but shared nocturnal melancholic mood)
        )
        val clash = track(
            id = 603L,
            title = "Festival Banger",
            artist = "Artist 4",
            genre = "Hardstyle",
            year = 2023,
            bpm = 150,
            musicalKey = "8B"
        )
        val library = listOf(seed, moodTwinDiffKeyHalfTime, moodTwinCloseBpmDiffKey, clash)

        val baseRules = listOf(
            SmartCondition(id = "harmony_seed", field = SmartField.HARMONIC_SEED, operator = SmartOperator.EQUALS, value = ""),
            SmartCondition(id = "harmony_vibe", field = SmartField.PRIMARY_VIBE, operator = SmartOperator.IS_ANY_OF, value = ""),
            SmartCondition(id = "harmony_key", field = SmartField.CAMELOT_KEY, operator = SmartOperator.IS_ANY_OF, value = ""),
            SmartCondition(id = "harmony_bpm", field = SmartField.EFFECTIVE_BPM, operator = SmartOperator.BETWEEN, value = "0", secondValue = "220"),
            SmartCondition(id = "harmony_energy", field = SmartField.VIBE_ENERGY, operator = SmartOperator.BETWEEN, value = "0", secondValue = "100")
        )
        val def = SmartPlaylistDefinition(
            rootGroup = SmartRuleGroup(
                id = "root",
                combinator = SmartCombinator.ALL,
                conditions = QueueFlowOrganizer.applyHarmonicBuilderSeedToConditions(baseRules, seed)
            )
        )
        val matchedIds = SmartPlaylistEvaluator.evaluateInMemory(library, def).map { it.id }.toSet()
        assertTrue(600L in matchedIds)
        assertTrue("Expected mood twin 601 in Harmony Search results", 601L in matchedIds)
        assertTrue("Expected mood twin 602 in Harmony Search results", 602L in matchedIds)
        assertFalse("Expected high-energy clash 603 excluded", 603L in matchedIds)
    }

    @Test
    fun defaultThemeConfig_isMonochromeEditorialFollowingSystemTheme() {
        val defaults = com.example.core.model.ThemeConfig()
        assertEquals("monochrome_ink", defaults.presetId)
        assertEquals(com.example.core.model.ThemeBaseMode.SYSTEM, defaults.baseMode)
        assertEquals(com.example.core.model.ThemeTonalStyle.MONOCHROME, defaults.tonalStyle)

        val preset = com.example.ui.theme.CuratedThemePresets.first { it.id == "monochrome_ink" }
        assertEquals(com.example.core.model.ThemeBaseMode.SYSTEM, preset.baseMode)
        assertEquals(com.example.core.model.ThemeTonalStyle.MONOCHROME, preset.tonalStyle)
    }
}
