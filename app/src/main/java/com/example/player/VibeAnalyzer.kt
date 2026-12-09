package com.example.player

import com.example.data.db.TrackEntity
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Normalized representation of a musical key with Circle-of-Fifths / Camelot wheel coordinates.
 */
data class MusicalKeyInfo(
    val pitchClass: Int,      // 0 = C, 1 = C#/Db, ..., 11 = B
    val isMinor: Boolean,
    val camelotNumber: Int,   // 1..12
    val camelotLetter: Char,  // 'A' for minor, 'B' for major
    val standardLabel: String
) {
    val camelotCode: String
        get() = "$camelotNumber$camelotLetter"

    val displayBadge: String
        get() = "$standardLabel ($camelotCode)"

    companion object {
        private val MAJOR_LABELS = arrayOf(
            "C", "Db", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B"
        )
        private val MINOR_LABELS = arrayOf(
            "Cm", "C#m", "Dm", "Ebm", "Em", "Fm", "F#m", "Gm", "G#m", "Am", "Bbm", "Bm"
        )

        // Pitch class (0..11) -> Camelot number (1..12) for Major ('B') and Minor ('A')
        private val MAJOR_CAMELOT_NUM = intArrayOf(8, 3, 10, 5, 12, 7, 2, 9, 4, 11, 6, 1)
        private val MINOR_CAMELOT_NUM = intArrayOf(5, 12, 7, 2, 9, 4, 11, 6, 1, 8, 3, 10)

        private val CAMELOT_REGEX = Regex("^0?([1-9]|1[0-2])\\s*([ab])$", RegexOption.IGNORE_CASE)
        private val OPEN_KEY_REGEX = Regex("^0?([1-9]|1[0-2])\\s*([md])$", RegexOption.IGNORE_CASE)
        private val STANDARD_KEY_REGEX = Regex(
            "^([a-g])\\s*(#|♯|b|♭|sharp|flat)?\\s*(major|maj|dur|minor|min|moll|m)?$",
            RegexOption.IGNORE_CASE
        )

        fun fromPitchAndMode(pitchClass: Int, isMinor: Boolean): MusicalKeyInfo {
            val pc = ((pitchClass % 12) + 12) % 12
            val camelotNum = if (isMinor) MINOR_CAMELOT_NUM[pc] else MAJOR_CAMELOT_NUM[pc]
            val letter = if (isMinor) 'A' else 'B'
            val label = if (isMinor) MINOR_LABELS[pc] else MAJOR_LABELS[pc]
            return MusicalKeyInfo(
                pitchClass = pc,
                isMinor = isMinor,
                camelotNumber = camelotNum,
                camelotLetter = letter,
                standardLabel = label
            )
        }

        fun parse(raw: String?): MusicalKeyInfo? {
            if (raw.isNullOrBlank()) return null
            val cleaned = raw.trim()
                .replace("♯", "#")
                .replace("♭", "b")
                .replace("-", " ")
                .replace("_", " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (cleaned.isEmpty()) return null

            // 1. Camelot Wheel ("8A", "11B", "08A")
            CAMELOT_REGEX.matchEntire(cleaned)?.let { match ->
                val num = match.groupValues[1].toIntOrNull() ?: return null
                val letter = match.groupValues[2].uppercase()[0]
                val isMinor = letter == 'A'
                val table = if (isMinor) MINOR_CAMELOT_NUM else MAJOR_CAMELOT_NUM
                val pc = table.indexOf(num)
                if (pc >= 0) return fromPitchAndMode(pc, isMinor)
            }

            // 2. Open Key notation ("1m".."12m" minor, "1d".."12d" major — shifted by 7 from Camelot)
            OPEN_KEY_REGEX.matchEntire(cleaned)?.let { match ->
                val openNum = match.groupValues[1].toIntOrNull() ?: return null
                val modeChar = match.groupValues[2].lowercase()[0]
                val isMinor = modeChar == 'm'
                // OpenKey 1d == C major == Camelot 8B; OpenKey 1m == Am == Camelot 8A
                val camelotNum = ((openNum - 1 + 7) % 12) + 1
                val table = if (isMinor) MINOR_CAMELOT_NUM else MAJOR_CAMELOT_NUM
                val pc = table.indexOf(camelotNum)
                if (pc >= 0) return fromPitchAndMode(pc, isMinor)
            }

            // 3. Standard musical key ("Am", "F# minor", "Bb major", "C", "G#m")
            val m = STANDARD_KEY_REGEX.matchEntire(cleaned) ?: return null
            val noteBase = m.groupValues[1].uppercase()[0]
            val accidental = m.groupValues[2].lowercase()
            val modeToken = m.groupValues[3].lowercase()

            val basePc = when (noteBase) {
                'C' -> 0
                'D' -> 2
                'E' -> 4
                'F' -> 5
                'G' -> 7
                'A' -> 9
                'B' -> 11
                else -> return null
            }
            val accOffset = when (accidental) {
                "#", "sharp" -> 1
                "b", "flat" -> -1
                else -> 0
            }
            val isMinor = when (modeToken) {
                "m", "min", "minor", "moll" -> true
                "", "maj", "major", "dur" -> false
                else -> false
            }
            return fromPitchAndMode(basePc + accOffset, isMinor)
        }

        /**
         * Harmonic compatibility score on the Camelot Wheel in [-14.0 .. +32.0].
         * Returns 0.0 when either key is missing so tracks without key tags aren't penalized.
         */
        fun harmonicCompatibility(a: MusicalKeyInfo?, b: MusicalKeyInfo?): Double {
            if (a == null || b == null) return 0.0
            val numDist = circularDistance12(a.camelotNumber, b.camelotNumber)
            val sameMode = a.camelotLetter == b.camelotLetter
            return when {
                numDist == 0 && sameMode -> 32.0             // Same key (e.g. 8A -> 8A)
                numDist == 0 && !sameMode -> 28.0            // Relative major/minor (e.g. Am <-> C)
                numDist == 1 && sameMode -> 25.0             // Dominant / Subdominant Fifths step (8A <-> 7A/9A)
                numDist == 1 && !sameMode -> 16.0            // Smooth diagonal modal shift (8A <-> 7B/9B)
                numDist == 2 && sameMode -> 14.0             // Energy boost (+2 Camelot / whole-step lift)
                a.pitchClass == b.pitchClass && !sameMode -> 12.0 // Parallel major/minor modulation (Am <-> A)
                numDist == 2 && !sameMode -> 4.0
                numDist == 3 || numDist == 4 -> -4.0
                else -> -14.0                                // Tritone / clashing tonal centers
            }
        }

        private fun circularDistance12(a: Int, b: Int): Int {
            val d = abs(a - b)
            return min(d, 12 - d)
        }
    }
}

enum class VibeCategory(
    val label: String,
    val shortLabel: String,
    val description: String
) {
    NOCTURNAL_CHILL(
        label = "Late Night Chill",
        shortLabel = "Late Night",
        description = "Downtempo pulse, warm minor tones & midnight atmosphere"
    ),
    HIGH_ENERGY(
        label = "High Energy",
        shortLabel = "High Energy",
        description = "Driving BPM, punchy dynamics & kinetic lift"
    ),
    FEEL_GOOD(
        label = "Feel Good Groove",
        shortLabel = "Feel Good",
        description = "Bright major tonality, rhythmic bounce & upbeat warmth"
    ),
    DEEP_FOCUS(
        label = "Deep Focus",
        shortLabel = "Deep Focus",
        description = "Steady cadence, acoustic or instrumental clarity"
    ),
    MELANCHOLIC_SOUL(
        label = "Moody & Deep",
        shortLabel = "Moody",
        description = "Expressive minor scales, soulful depth & emotional resonance"
    )
}

data class TrackVibeProfile(
    val primaryVibe: VibeCategory,
    val energy: Float,          // 0f..1f
    val valence: Float,         // 0f..1f (mood brightness)
    val groove: Float,          // 0f..1f (rhythmic danceability)
    val acousticness: Float,    // 0f..1f
    val nocturnal: Float,       // 0f..1f
    val effectiveBpm: Int,      // tagged BPM or genre/token inferred estimate
    val hasTaggedBpm: Boolean,
    val keyInfo: MusicalKeyInfo?,
    val genreFamily: String,
    val confidence: Float       // 0f..1f
) {
    fun compactSummary(): String = buildString {
        append(primaryVibe.shortLabel)
        if (effectiveBpm > 0) {
            append(" • ")
            append(if (hasTaggedBpm) "$effectiveBpm BPM" else "~$effectiveBpm BPM")
        }
        keyInfo?.let {
            append(" • ")
            append(it.standardLabel)
        }
    }
}

/**
 * Music-theory & multi-signal vibe engine fusing BPM/tempo (with half/double-time awareness),
 * musical key & major/minor mode (Camelot wheel), genre taxonomy, mood/grouping/mix tags,
 * ReplayGain loudness dynamics, and playback engagement.
 */
object VibeAnalyzer {

    private data class GenrePrior(
        val family: String,
        val keywords: List<String>,
        val energy: Float,
        val valence: Float,
        val groove: Float,
        val acousticness: Float,
        val nocturnal: Float,
        val expectedBpm: Int
    )

    private val GENRE_PRIORS: List<GenrePrior> = listOf(
        GenrePrior(
            family = "drum_and_bass",
            keywords = listOf("drum & bass", "drum and bass", "dnb", "jungle", "neurofunk", "liquid funk"),
            energy = 0.90f, valence = 0.56f, groove = 0.78f, acousticness = 0.08f, nocturnal = 0.42f, expectedBpm = 172
        ),
        GenrePrior(
            family = "hard_electronic",
            keywords = listOf("hardstyle", "hardcore", "gabber", "psytrance", "techno", "trance", "dubstep", "riddim", "edm", "big room", "electro house"),
            energy = 0.92f, valence = 0.52f, groove = 0.80f, acousticness = 0.05f, nocturnal = 0.48f, expectedBpm = 136
        ),
        GenrePrior(
            family = "house_disco",
            keywords = listOf("deep house", "tech house", "afro house", "tropical house", "house", "nu-disco", "disco", "funk", "french house"),
            energy = 0.76f, valence = 0.78f, groove = 0.92f, acousticness = 0.14f, nocturnal = 0.36f, expectedBpm = 122
        ),
        GenrePrior(
            family = "synthwave_dark",
            keywords = listOf("synthwave", "retrowave", "darkwave", "coldwave", "vaporwave", "chillwave", "outrun"),
            energy = 0.62f, valence = 0.44f, groove = 0.68f, acousticness = 0.12f, nocturnal = 0.86f, expectedBpm = 108
        ),
        GenrePrior(
            family = "electronic",
            keywords = listOf("electronic", "electropop", "synthpop", "synth-pop", "idm", "uk garage", "garage", "breakbeat", "future bass"),
            energy = 0.72f, valence = 0.58f, groove = 0.76f, acousticness = 0.14f, nocturnal = 0.52f, expectedBpm = 124
        ),
        GenrePrior(
            family = "metal_punk",
            keywords = listOf("metalcore", "death metal", "black metal", "heavy metal", "thrash", "metal", "punk", "pop punk", "post-hardcore", "hardcore"),
            energy = 0.94f, valence = 0.34f, groove = 0.46f, acousticness = 0.12f, nocturnal = 0.34f, expectedBpm = 148
        ),
        GenrePrior(
            family = "rock",
            keywords = listOf("hard rock", "alt rock", "alternative rock", "indie rock", "classic rock", "grunge", "rock", "britpop", "ska"),
            energy = 0.76f, valence = 0.55f, groove = 0.58f, acousticness = 0.32f, nocturnal = 0.28f, expectedBpm = 122
        ),
        GenrePrior(
            family = "shoegaze_post",
            keywords = listOf("shoegaze", "dream pop", "post-rock", "post rock", "ethereal", "slowcore", "trip-hop", "trip hop"),
            energy = 0.40f, valence = 0.32f, groove = 0.42f, acousticness = 0.44f, nocturnal = 0.84f, expectedBpm = 88
        ),
        GenrePrior(
            family = "hiphop_groove",
            keywords = listOf("hip hop", "hip-hop", "rap", "trap", "boom bap", "drill", "grime", "afrobeats", "afrobeat", "reggaeton", "dancehall", "latin"),
            energy = 0.72f, valence = 0.58f, groove = 0.86f, acousticness = 0.18f, nocturnal = 0.48f, expectedBpm = 98
        ),
        GenrePrior(
            family = "rnb_soul",
            keywords = listOf("neo-soul", "neo soul", "r&b", "rnb", "soul", "motown", "slow jam", "quiet storm"),
            energy = 0.44f, valence = 0.50f, groove = 0.70f, acousticness = 0.46f, nocturnal = 0.78f, expectedBpm = 86
        ),
        GenrePrior(
            family = "pop",
            keywords = listOf("dance pop", "dance-pop", "k-pop", "j-pop", "pop", "teen pop", "indie pop"),
            energy = 0.68f, valence = 0.76f, groove = 0.78f, acousticness = 0.26f, nocturnal = 0.28f, expectedBpm = 116
        ),
        GenrePrior(
            family = "jazz_blues",
            keywords = listOf("bossa nova", "smooth jazz", "jazz", "blues", "swing", "bebop", "lounge"),
            energy = 0.38f, valence = 0.52f, groove = 0.62f, acousticness = 0.80f, nocturnal = 0.76f, expectedBpm = 92
        ),
        GenrePrior(
            family = "acoustic_folk",
            keywords = listOf("acoustic", "folk", "singer-songwriter", "singer songwriter", "americana", "country", "bluegrass", "unplugged"),
            energy = 0.34f, valence = 0.52f, groove = 0.44f, acousticness = 0.90f, nocturnal = 0.56f, expectedBpm = 90
        ),
        GenrePrior(
            family = "ambient_lofi",
            keywords = listOf("lo-fi", "lofi", "ambient", "downtempo", "chillout", "chillstep", "sleep", "meditation", "new age", "drone", "chill"),
            energy = 0.20f, valence = 0.42f, groove = 0.36f, acousticness = 0.62f, nocturnal = 0.94f, expectedBpm = 78
        ),
        GenrePrior(
            family = "classical_score",
            keywords = listOf("classical", "piano", "orchestral", "chamber", "soundtrack", "score", "cinematic", "symphony", "instrumental", "baroque"),
            energy = 0.28f, valence = 0.44f, groove = 0.22f, acousticness = 0.92f, nocturnal = 0.64f, expectedBpm = 82
        ),
        GenrePrior(
            family = "indie_alt",
            keywords = listOf("indie", "alternative", "alt"),
            energy = 0.54f, valence = 0.50f, groove = 0.58f, acousticness = 0.48f, nocturnal = 0.50f, expectedBpm = 108
        )
    )

    private val SLOW_TOKENS = listOf(
        "slowed", "reverb", "acoustic", "unplugged", "ballad", "lullaby",
        "midnight", "night", "nocturne", "sleep", "rain", "soft", "chill",
        "ambient", "downtempo", "piano", "whisper", "moon", "late"
    )
    private val ENERGY_TOKENS = listOf(
        "remix", "club", "workout", "gym", "pump", "sped up", "nightcore",
        "rave", "anthem", "party", "festival", "hype", "turbo", "overdrive",
        "drop", "banger", "fast", "hard"
    )
    private val FOCUS_TOKENS = listOf(
        "instrumental", "study", "focus", "meditation", "score", "ost",
        "soundtrack", "prelude", "etude", "sonata", "nocturne", "lofi", "lo-fi"
    )
    private val FEEL_GOOD_TOKENS = listOf(
        "summer", "sun", "shine", "groove", "funk", "disco", "dance",
        "happy", "joy", "golden", "smile", "feel good", "celebrate"
    )
    private val MOODY_TOKENS = listOf(
        "sad", "cry", "broken", "alone", "lonely", "dark", "shadow",
        "melancholy", "tears", "ghost", "blue", "winter", "fade", "grief"
    )

    private val BPM_NUMBER_REGEX = Regex("(\\d+(?:[.,]\\d+)?)")

    fun parseBpmValue(raw: String?): Int {
        if (raw.isNullOrBlank()) return 0
        val match = BPM_NUMBER_REGEX.find(raw) ?: return 0
        val num = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return 0
        val rounded = num.roundToInt()
        return if (rounded in 35..260) rounded else 0
    }

    /**
     * Evaluates tempo transitions in [-16.0 .. +30.0], including half-time / double-time matching
     * (e.g. 72 BPM trap vs 144 BPM dubstep/electronic feels rhythmically locked).
     */
    fun tempoCompatibility(bpmA: Int, bpmB: Int): Double {
        if (bpmA <= 0 || bpmB <= 0) return 0.0
        val diff = abs(bpmA - bpmB)
        if (diff <= 4) return 30.0
        if (diff <= 10) return 22.0
        if (diff <= 18) return 12.0

        val halfDiff1 = abs(bpmA - bpmB * 2)
        val halfDiff2 = abs(bpmA * 2 - bpmB)
        val minHarmonicDiff = min(halfDiff1, halfDiff2)
        if (minHarmonicDiff <= 6) return 20.0
        if (minHarmonicDiff <= 8) return 8.0

        return when {
            diff <= 28 -> 0.0
            diff <= 42 -> -8.0
            else -> -16.0
        }
    }

    fun analyze(track: TrackEntity): TrackVibeProfile {
        val genreRaw = track.genre.trim().lowercase()
        val groupingRaw = track.grouping.trim().lowercase()
        val subtitleRaw = track.subtitle.trim().lowercase()
        val commentRaw = track.comment.trim().lowercase()
        val titleRaw = track.title.trim().lowercase()
        val albumRaw = track.album.trim().lowercase()
        val combinedMeta = "$genreRaw $groupingRaw $subtitleRaw $commentRaw"
        val combinedAll = "$combinedMeta $titleRaw $albumRaw"

        val matchedGenres = GENRE_PRIORS.filter { prior ->
            prior.keywords.any { kw -> genreRaw.contains(kw) || groupingRaw.contains(kw) }
        }
        val fallbackMetaGenres = if (matchedGenres.isEmpty()) {
            GENRE_PRIORS.filter { prior ->
                prior.keywords.any { kw -> subtitleRaw.contains(kw) || commentRaw.contains(kw) || titleRaw.contains(kw) }
            }
        } else {
            emptyList()
        }
        val activePriors = matchedGenres.ifEmpty { fallbackMetaGenres }

        var energy = if (activePriors.isNotEmpty()) activePriors.map { it.energy }.average().toFloat() else 0.50f
        var valence = if (activePriors.isNotEmpty()) activePriors.map { it.valence }.average().toFloat() else 0.50f
        var groove = if (activePriors.isNotEmpty()) activePriors.map { it.groove }.average().toFloat() else 0.52f
        var acousticness = if (activePriors.isNotEmpty()) activePriors.map { it.acousticness }.average().toFloat() else 0.35f
        var nocturnal = if (activePriors.isNotEmpty()) activePriors.map { it.nocturnal }.average().toFloat() else 0.45f
        val genreFamily = activePriors.firstOrNull()?.family ?: ""

        // 1. Contextual metadata cues (subtitle / grouping / comment / title)
        val slowHits = SLOW_TOKENS.count { combinedAll.contains(it) }
        val energyHits = ENERGY_TOKENS.count { combinedAll.contains(it) }
        val focusHits = FOCUS_TOKENS.count { combinedAll.contains(it) }
        val feelGoodHits = FEEL_GOOD_TOKENS.count { combinedAll.contains(it) }
        val moodyHits = MOODY_TOKENS.count { combinedAll.contains(it) }

        if (slowHits > 0) {
            val w = min(0.24f, slowHits * 0.10f)
            energy -= w
            nocturnal += w * 1.1f
            acousticness += w * 0.5f
        }
        if (energyHits > 0) {
            val w = min(0.26f, energyHits * 0.11f)
            energy += w
            groove += w * 0.7f
            nocturnal -= w * 0.5f
        }
        if (focusHits > 0) {
            val w = min(0.24f, focusHits * 0.11f)
            acousticness += w * 0.75f
            nocturnal += w * 0.35f
            energy -= w * 0.35f
        }
        if (feelGoodHits > 0) {
            val w = min(0.24f, feelGoodHits * 0.10f)
            valence += w
            groove += w * 0.65f
            energy += w * 0.35f
        }
        if (moodyHits > 0) {
            val w = min(0.24f, moodyHits * 0.10f)
            valence -= w
            nocturnal += w * 0.6f
        }

        // 2. BPM signal (tagged BPM takes precedence; otherwise infer smoothly from genre + cues)
        val taggedBpm = track.bpm.takeIf { it in 35..260 } ?: 0
        val genreBpm = activePriors.firstOrNull()?.expectedBpm ?: 0
        val cueAdjustedInferredBpm = when {
            taggedBpm > 0 -> taggedBpm
            genreBpm > 0 -> (genreBpm - slowHits * 8 + energyHits * 10).coerceIn(58, 185)
            slowHits > energyHits -> 80
            energyHits > slowHits -> 128
            else -> 0
        }
        if (cueAdjustedInferredBpm > 0) {
            val bpm = cueAdjustedInferredBpm
            val bpmEnergyNorm = ((bpm - 62f) / 96f).coerceIn(0f, 1f)
            val bpmWeight = if (taggedBpm > 0) 0.44f else 0.24f
            energy = energy * (1f - bpmWeight) + bpmEnergyNorm * bpmWeight

            if (bpm in 96..132) {
                groove += if (taggedBpm > 0) 0.16f else 0.08f
            } else if (bpm < 78) {
                groove -= 0.08f
                nocturnal += 0.14f
            }
            if (bpm <= 95) nocturnal += if (taggedBpm > 0) 0.14f else 0.07f
            if (bpm >= 126) nocturnal -= 0.10f
        }

        // 3. Musical Key & Mode signal (Minor vs Major & Camelot warmth)
        val keyInfo = MusicalKeyInfo.parse(track.musicalKey)
        if (keyInfo != null) {
            if (keyInfo.isMinor) {
                valence -= 0.18f
                nocturnal += 0.16f
            } else {
                valence += 0.18f
                energy += 0.04f
                groove += 0.05f
            }
            // Flat / sharp dark-warm keys on Camelot wheel (1A..6A, 1B..5B) feel slightly deeper
            if (keyInfo.camelotNumber in 1..5 && keyInfo.isMinor) {
                nocturnal += 0.06f
            }
        }

        // 4. ReplayGain loudness & dynamic range signal
        val rg = track.replayGainTrackDb
        if (rg != null && rg.isFinite()) {
            // Very loud compressed masters have negative ReplayGain (-8..-13 dB); dynamic acoustic often near 0 or positive
            if (rg <= -7.5f) {
                energy += 0.09f
                acousticness -= 0.08f
            } else if (rg >= -2.0f) {
                acousticness += 0.08f
                energy -= 0.05f
            }
        }

        // 5. Duration & engagement refinement
        if (track.durationMs >= 270_000L) {
            nocturnal += 0.06f
        } else if (track.durationMs in 60_000L..195_000L && energy >= 0.55f) {
            energy += 0.05f
            groove += 0.04f
        }

        energy = energy.coerceIn(0f, 1f)
        valence = valence.coerceIn(0f, 1f)
        groove = groove.coerceIn(0f, 1f)
        acousticness = acousticness.coerceIn(0f, 1f)
        nocturnal = nocturnal.coerceIn(0f, 1f)

        // Score each VibeCategory directly from the fused 5D profile + tags
        val chillAffinity = (nocturnal * 0.42f) + ((1f - energy) * 0.34f) + (acousticness * 0.14f) +
            (if (keyInfo?.isMinor == true) 0.10f else 0f)
        val highEnergyAffinity = (energy * 0.54f) + (groove * 0.24f) + ((1f - acousticness) * 0.12f) +
            (if (cueAdjustedInferredBpm >= 118) 0.10f else 0f)
        val feelGoodAffinity = (valence * 0.40f) + (groove * 0.32f) + (energy * 0.16f) +
            (if (keyInfo != null && !keyInfo.isMinor) 0.12f else 0f)
        val focusAffinity = (acousticness * 0.40f) + ((1f - abs(energy - 0.34f)) * 0.26f) +
            (if (focusHits > 0 || genreFamily in setOf("ambient_lofi", "classical_score")) 0.24f else 0f) +
            (if (cueAdjustedInferredBpm in 64..112) 0.10f else 0f)
        val moodyAffinity = ((1f - valence) * 0.44f) + (nocturnal * 0.28f) +
            (if (keyInfo?.isMinor == true) 0.18f else 0f) +
            (if (moodyHits > 0 || genreFamily in setOf("rnb_soul", "shoegaze_post", "jazz_blues")) 0.10f else 0f)

        val candidates = listOf(
            VibeCategory.NOCTURNAL_CHILL to chillAffinity,
            VibeCategory.HIGH_ENERGY to highEnergyAffinity,
            VibeCategory.FEEL_GOOD to feelGoodAffinity,
            VibeCategory.DEEP_FOCUS to focusAffinity,
            VibeCategory.MELANCHOLIC_SOUL to moodyAffinity
        )
        val primary = candidates.maxByOrNull { it.second }?.first ?: VibeCategory.NOCTURNAL_CHILL

        var conf = 0.25f
        if (taggedBpm > 0) conf += 0.30f
        if (keyInfo != null) conf += 0.25f
        if (matchedGenres.isNotEmpty()) conf += 0.20f

        return TrackVibeProfile(
            primaryVibe = primary,
            energy = energy,
            valence = valence,
            groove = groove,
            acousticness = acousticness,
            nocturnal = nocturnal,
            effectiveBpm = cueAdjustedInferredBpm,
            hasTaggedBpm = taggedBpm > 0,
            keyInfo = keyInfo,
            genreFamily = genreFamily,
            confidence = conf.coerceIn(0f, 1f)
        )
    }

    fun vibeVectorDistance(a: TrackVibeProfile, b: TrackVibeProfile): Float {
        val dEnergy = a.energy - b.energy
        val dValence = a.valence - b.valence
        val dGroove = a.groove - b.groove
        val dAcoustic = a.acousticness - b.acousticness
        val dNocturnal = a.nocturnal - b.nocturnal
        // Normalized 0f..1f Euclidean distance across 5 dimensions (max sqrt(5) ≈ 2.236)
        val dist = sqrt(
            dEnergy * dEnergy +
                dValence * dValence +
                dGroove * dGroove +
                dAcoustic * dAcoustic +
                dNocturnal * dNocturnal
        ) / 2.236068f
        return dist.coerceIn(0f, 1f)
    }

    /**
     * Computes holistic musical similarity between [seed] and [candidate] using
     * 5D Vibe vector proximity, Camelot harmonic key compatibility, BPM/half-time lock,
     * genre family affinity, era closeness, and artist relationship.
     */
    fun similarityScore(
        seed: TrackEntity,
        candidate: TrackEntity,
        seedProfile: TrackVibeProfile = analyze(seed),
        candProfile: TrackVibeProfile = analyze(candidate),
        seedArtists: Set<String> = emptySet(),
        candArtists: Set<String> = emptySet()
    ): Double {
        var score = 0.0

        // 1. 5D Vibe Vector proximity (0..36)
        val dist = vibeVectorDistance(seedProfile, candProfile)
        score += (1.0 - dist) * 36.0
        if (seedProfile.primaryVibe == candProfile.primaryVibe) score += 8.0

        // 2. Camelot Key harmonic lock (-14..+32 -> scaled to -10..+26)
        val keyScore = MusicalKeyInfo.harmonicCompatibility(seedProfile.keyInfo, candProfile.keyInfo)
        score += keyScore * 0.82

        // 3. Tempo / Half-Double time lock (-16..+30 -> scaled to -12..+24)
        val tempoScore = tempoCompatibility(seedProfile.effectiveBpm, candProfile.effectiveBpm)
        val tempoWeight = if (seedProfile.hasTaggedBpm && candProfile.hasTaggedBpm) 0.85 else 0.45
        score += tempoScore * tempoWeight

        // 4. Genre & Subgenre affinity
        val sGenre = seed.genre.trim().lowercase()
        val cGenre = candidate.genre.trim().lowercase()
        when {
            sGenre.isNotEmpty() && sGenre == cGenre -> score += 24.0
            sGenre.isNotEmpty() && cGenre.isNotEmpty() && (sGenre.contains(cGenre) || cGenre.contains(sGenre)) -> score += 16.0
            seedProfile.genreFamily.isNotEmpty() && seedProfile.genreFamily == candProfile.genreFamily -> score += 14.0
        }

        // 5. Artist & Era affinity
        if (seedArtists.isNotEmpty() && candArtists.any { it in seedArtists }) {
            score += 14.0
        }
        if (seed.year > 1900 && candidate.year > 1900) {
            val yDiff = abs(seed.year - candidate.year)
            if (yDiff <= 4) score += 10.0 else if (yDiff <= 10) score += 5.0
        }

        // 6. Subtle quality / affinity boost
        if (candidate.isFavorite) score += 3.0
        if (candidate.rating >= 4) score += 3.0
        if (candidate.skipCount > candidate.playCount + 1) score -= 8.0

        return score
    }
}
