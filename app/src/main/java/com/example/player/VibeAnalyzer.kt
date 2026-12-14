package com.example.player

import com.example.data.db.TrackEntity
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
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
        private val MULTI_SPACE_REGEX = Regex("\\s+")

        // Two-generation cache to avoid stop-the-world clear() thrashing on common key tokens
        private val KEY_PARSE_CACHE_MAX = 512
        @Volatile
        private var keyParseCacheCurr = ConcurrentHashMap<String, MusicalKeyInfo>(128)
        @Volatile
        private var keyParseCachePrev = ConcurrentHashMap<String, MusicalKeyInfo>(128)
        private val INVALID_KEY_SENTINEL = MusicalKeyInfo(-1, false, 0, 'X', "")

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
            if (raw.isNullOrEmpty()) return null
            val useCache = raw.length <= 24
            if (useCache) {
                val cached = keyParseCacheCurr[raw] ?: keyParseCachePrev[raw]
                if (cached != null) {
                    return if (cached === INVALID_KEY_SENTINEL) null else cached
                }
            }

            val parsed = parseUncached(raw)
            if (useCache) {
                if (keyParseCacheCurr.size >= KEY_PARSE_CACHE_MAX) {
                    keyParseCachePrev = keyParseCacheCurr
                    keyParseCacheCurr = ConcurrentHashMap(128)
                }
                keyParseCacheCurr[raw] = parsed ?: INVALID_KEY_SENTINEL
            }
            return parsed
        }

        private fun parseUncached(raw: String): MusicalKeyInfo? {
            var cleaned = raw.trim()
            if (cleaned.isEmpty()) return null
            if (cleaned.indexOf('♯') >= 0) cleaned = cleaned.replace("♯", "#")
            if (cleaned.indexOf('♭') >= 0) cleaned = cleaned.replace("♭", "b")
            if (cleaned.indexOf('-') >= 0) cleaned = cleaned.replace("-", " ")
            if (cleaned.indexOf('_') >= 0) cleaned = cleaned.replace("_", " ")
            if (cleaned.indexOf(' ') >= 0) cleaned = MULTI_SPACE_REGEX.replace(cleaned, " ").trim()
            if (cleaned.isEmpty()) return null

            // Fast path for standard Camelot codes ("8A", "11B", "8a")
            if (cleaned.length in 2..3) {
                val last = cleaned[cleaned.lastIndex].uppercaseChar()
                if (last == 'A' || last == 'B') {
                    val numPart = cleaned.substring(0, cleaned.lastIndex).toIntOrNull()
                    if (numPart != null && numPart in 1..12) {
                        val isMinor = last == 'A'
                        val table = if (isMinor) MINOR_CAMELOT_NUM else MAJOR_CAMELOT_NUM
                        val pc = table.indexOf(numPart)
                        if (pc >= 0) return fromPitchAndMode(pc, isMinor)
                    }
                }
            }

            // 1. Camelot Wheel ("8A", "11B", "08A", "8 A")
            CAMELOT_REGEX.matchEntire(cleaned)?.let { match ->
                val num = match.groupValues[1].toIntOrNull() ?: return null
                val letter = match.groupValues[2][0].uppercaseChar()
                val isMinor = letter == 'A'
                val table = if (isMinor) MINOR_CAMELOT_NUM else MAJOR_CAMELOT_NUM
                val pc = table.indexOf(num)
                if (pc >= 0) return fromPitchAndMode(pc, isMinor)
            }

            // 2. Open Key notation ("1m".."12m" minor, "1d".."12d" major — shifted by 7 from Camelot)
            OPEN_KEY_REGEX.matchEntire(cleaned)?.let { match ->
                val openNum = match.groupValues[1].toIntOrNull() ?: return null
                val modeChar = match.groupValues[2][0].lowercaseChar()
                val isMinor = modeChar == 'm'
                val camelotNum = ((openNum - 1 + 7) % 12) + 1
                val table = if (isMinor) MINOR_CAMELOT_NUM else MAJOR_CAMELOT_NUM
                val pc = table.indexOf(camelotNum)
                if (pc >= 0) return fromPitchAndMode(pc, isMinor)
            }

            // 3. Standard musical key ("Am", "F# minor", "Bb major", "C", "G#m")
            val m = STANDARD_KEY_REGEX.matchEntire(cleaned) ?: return null
            val noteBase = m.groupValues[1][0].uppercaseChar()
            val accidental = m.groupValues[2].lowercase(Locale.ROOT)
            val modeToken = m.groupValues[3].lowercase(Locale.ROOT)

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
         * Circle-of-Fifths / Camelot Wheel harmonic compatibility in [-18.0 .. +32.0].
         * Returns 0.0 when either key is missing.
         */
        fun harmonicCompatibility(a: MusicalKeyInfo?, b: MusicalKeyInfo?): Double {
            if (a == null || b == null) return 0.0
            val numDist = circularDistance12(a.camelotNumber, b.camelotNumber)
            val sameMode = a.camelotLetter == b.camelotLetter
            return when {
                numDist == 0 && sameMode -> 32.0             // Same tonal center
                numDist == 0 && !sameMode -> 28.0            // Relative major/minor (Am <-> C)
                numDist == 1 && sameMode -> 25.0             // Perfect 5th / 4th step (8A <-> 7A/9A)
                numDist == 1 && !sameMode -> 16.0            // Smooth diagonal modal shift (8A <-> 7B/9B)
                numDist == 2 && sameMode -> 14.0             // Whole-step energy lift (+2 Camelot)
                a.pitchClass == b.pitchClass && !sameMode -> 12.0 // Parallel major/minor (Am <-> A)
                numDist == 2 && !sameMode -> 2.0
                numDist == 3 -> if (sameMode) -6.0 else -9.0 // Minor 3rd jump (noticeable shift)
                numDist == 4 -> -12.0                        // Major 3rd clash
                else -> -18.0                                // Tritone / Semitone tonal clash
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
    val energy: Float,          // 0f..1f (Russell Arousal axis)
    val valence: Float,         // 0f..1f (Russell Valence axis: dark/sad -> bright/euphoric)
    val groove: Float,          // 0f..1f (rhythmic pulse regularity & danceability)
    val acousticness: Float,    // 0f..1f (organic/acoustic vs synthetic/electronic)
    val nocturnal: Float,       // 0f..1f (intimate late-night atmosphere)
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
 * Psychoacoustic & music-theory vibe similarity engine:
 * - Russell's Circumplex Affective Space (Valence × Arousal) + 5D acoustic/groove/nocturnal vector
 * - Continuous log-octave BPM physics with controlled 2:1 / 1:2 half-double-time equivalence
 * - Circle-of-Fifths / Camelot wheel harmonic distance & Circle brightness warmth
 * - Word-boundary genre & multilingual affective token parsing
 * - Weighted Gaussian RBF + affective cosine alignment + cross-factor clash damping
 * - Zero-allocation scanning with rotating two-generation memoization cache
 */
object VibeAnalyzer {

    private const val LN2 = 0.6931471805599453

    private data class GenrePrior(
        val family: String,
        val macroGroup: Int, // 0=electronic/club, 1=rock/metal, 2=urban/groove, 3=pop/indie, 4=acoustic/jazz/score, 5=ambient/chill
        val keywords: Array<String>,
        val energy: Float,
        val valence: Float,
        val groove: Float,
        val acousticness: Float,
        val nocturnal: Float,
        val expectedBpm: Int
    )

    private val GENRE_PRIORS: Array<GenrePrior> = arrayOf(
        GenrePrior(
            family = "drum_and_bass",
            macroGroup = 0,
            keywords = arrayOf("drum & bass", "drum and bass", "dnb", "jungle", "neurofunk", "liquid funk"),
            energy = 0.90f, valence = 0.56f, groove = 0.78f, acousticness = 0.08f, nocturnal = 0.42f, expectedBpm = 172
        ),
        GenrePrior(
            family = "hard_electronic",
            macroGroup = 0,
            keywords = arrayOf("hardstyle", "hardcore", "gabber", "psytrance", "techno", "trance", "dubstep", "riddim", "edm", "big room", "electro house"),
            energy = 0.92f, valence = 0.50f, groove = 0.80f, acousticness = 0.05f, nocturnal = 0.48f, expectedBpm = 136
        ),
        GenrePrior(
            family = "house_disco",
            macroGroup = 0,
            keywords = arrayOf("deep house", "tech house", "afro house", "tropical house", "house", "nu-disco", "disco", "funk", "french house"),
            energy = 0.76f, valence = 0.78f, groove = 0.92f, acousticness = 0.14f, nocturnal = 0.36f, expectedBpm = 122
        ),
        GenrePrior(
            family = "synthwave_dark",
            macroGroup = 0,
            keywords = arrayOf("synthwave", "retrowave", "darkwave", "coldwave", "vaporwave", "chillwave", "outrun"),
            energy = 0.62f, valence = 0.44f, groove = 0.68f, acousticness = 0.12f, nocturnal = 0.86f, expectedBpm = 108
        ),
        GenrePrior(
            family = "electronic",
            macroGroup = 0,
            keywords = arrayOf("electronic", "electropop", "synthpop", "synth-pop", "idm", "uk garage", "garage", "breakbeat", "future bass", "الکترونیک", "تکنو"),
            energy = 0.72f, valence = 0.58f, groove = 0.76f, acousticness = 0.14f, nocturnal = 0.52f, expectedBpm = 124
        ),
        GenrePrior(
            family = "metal_punk",
            macroGroup = 1,
            keywords = arrayOf("metalcore", "death metal", "black metal", "heavy metal", "thrash", "metal", "punk", "pop punk", "post-hardcore", "متال"),
            energy = 0.94f, valence = 0.28f, groove = 0.46f, acousticness = 0.10f, nocturnal = 0.34f, expectedBpm = 148
        ),
        GenrePrior(
            family = "rock",
            macroGroup = 1,
            keywords = arrayOf("hard rock", "alt rock", "alternative rock", "indie rock", "classic rock", "grunge", "rock", "britpop", "ska", "راک"),
            energy = 0.76f, valence = 0.55f, groove = 0.58f, acousticness = 0.32f, nocturnal = 0.28f, expectedBpm = 122
        ),
        GenrePrior(
            family = "shoegaze_post",
            macroGroup = 5,
            keywords = arrayOf("shoegaze", "dream pop", "post-rock", "post rock", "ethereal", "slowcore", "trip-hop", "trip hop"),
            energy = 0.40f, valence = 0.30f, groove = 0.42f, acousticness = 0.44f, nocturnal = 0.84f, expectedBpm = 88
        ),
        GenrePrior(
            family = "hiphop_groove",
            macroGroup = 2,
            keywords = arrayOf("hip hop", "hip-hop", "rap", "trap", "boom bap", "drill", "grime", "afrobeats", "afrobeat", "reggaeton", "dancehall", "latin", "رپ", "هیپ هاپ"),
            energy = 0.72f, valence = 0.56f, groove = 0.86f, acousticness = 0.18f, nocturnal = 0.48f, expectedBpm = 98
        ),
        GenrePrior(
            family = "rnb_soul",
            macroGroup = 2,
            keywords = arrayOf("neo-soul", "neo soul", "r&b", "rnb", "soul", "motown", "slow jam", "quiet storm"),
            energy = 0.44f, valence = 0.48f, groove = 0.70f, acousticness = 0.46f, nocturnal = 0.78f, expectedBpm = 86
        ),
        GenrePrior(
            family = "pop",
            macroGroup = 3,
            keywords = arrayOf("dance pop", "dance-pop", "k-pop", "j-pop", "pop", "teen pop", "indie pop", "پاپ"),
            energy = 0.68f, valence = 0.76f, groove = 0.78f, acousticness = 0.26f, nocturnal = 0.28f, expectedBpm = 116
        ),
        GenrePrior(
            family = "jazz_blues",
            macroGroup = 4,
            keywords = arrayOf("bossa nova", "smooth jazz", "jazz", "blues", "swing", "bebop", "lounge", "جاز", "بلوز"),
            energy = 0.38f, valence = 0.52f, groove = 0.62f, acousticness = 0.82f, nocturnal = 0.76f, expectedBpm = 92
        ),
        GenrePrior(
            family = "acoustic_folk",
            macroGroup = 4,
            keywords = arrayOf("acoustic", "folk", "singer-songwriter", "singer songwriter", "americana", "country", "bluegrass", "unplugged", "سنتی", "فولک"),
            energy = 0.34f, valence = 0.52f, groove = 0.44f, acousticness = 0.90f, nocturnal = 0.56f, expectedBpm = 90
        ),
        GenrePrior(
            family = "ambient_lofi",
            macroGroup = 5,
            keywords = arrayOf("lo-fi", "lofi", "ambient", "downtempo", "chillout", "chillstep", "sleep", "meditation", "new age", "drone", "chill", "آرام"),
            energy = 0.20f, valence = 0.40f, groove = 0.36f, acousticness = 0.64f, nocturnal = 0.94f, expectedBpm = 78
        ),
        GenrePrior(
            family = "classical_score",
            macroGroup = 4,
            keywords = arrayOf("classical", "piano", "orchestral", "chamber", "soundtrack", "score", "cinematic", "symphony", "instrumental", "baroque", "کلاسیک", "بیکلام"),
            energy = 0.28f, valence = 0.44f, groove = 0.22f, acousticness = 0.94f, nocturnal = 0.64f, expectedBpm = 82
        ),
        GenrePrior(
            family = "indie_alt",
            macroGroup = 3,
            keywords = arrayOf("indie", "alternative", "alt"),
            energy = 0.54f, valence = 0.50f, groove = 0.58f, acousticness = 0.48f, nocturnal = 0.50f, expectedBpm = 108
        )
    )

    private val MACRO_GROUP_BY_FAMILY: Map<String, Int> = GENRE_PRIORS.associate { it.family to it.macroGroup }

    private val SLOW_TOKENS = arrayOf(
        "slowed", "reverb", "acoustic", "unplugged", "ballad", "lullaby",
        "midnight", "night", "nocturne", "sleep", "rain", "soft", "chill",
        "ambient", "downtempo", "piano", "whisper", "moon", "late",
        "dreamy", "velvet", "drift", "dusk", "haze",
        "آرام", "ملایم", "شب", "شبانه", "باران", "لالایی", "سکوت", "مه"
    )
    private val ENERGY_TOKENS = arrayOf(
        "remix", "club", "workout", "gym", "pump", "sped up", "nightcore",
        "rave", "anthem", "party", "festival", "hype", "turbo", "overdrive",
        "drop", "banger", "fast", "hard", "adrenaline", "rush", "drive",
        "انرژی", "باشگاه", "تند", "هیجان"
    )
    private val FOCUS_TOKENS = arrayOf(
        "instrumental", "study", "focus", "meditation", "score", "ost",
        "soundtrack", "prelude", "etude", "sonata", "nocturne", "lofi", "lo-fi",
        "بیکلام", "تمرکز"
    )
    private val FEEL_GOOD_TOKENS = arrayOf(
        "summer", "sun", "shine", "groove", "funk", "disco", "dance",
        "happy", "joy", "golden", "smile", "feel good", "celebrate",
        "euphoria", "sunny", "radiant", "breeze",
        "شاد", "خورشید", "سرزنده", "آفتابی", "امید"
    )
    private val MOODY_TOKENS = arrayOf(
        "sad", "cry", "broken", "alone", "lonely", "dark", "shadow",
        "melancholy", "tears", "ghost", "blue", "winter", "fade", "grief",
        "nostalgia", "nostalgic", "longing", "solitude", "heartbreak", "memories",
        "غمگین", "تنها", "تنهایی", "سرد", "اشک", "تاریک", "دلتنگ", "دلتنگی", "خاطره", "حسرت", "پاییز"
    )

    private val BPM_NUMBER_REGEX = Regex("(\\d+(?:[.,]\\d+)?)")

    // Rotating two-generation cache for analyzed TrackVibeProfile
    private class VibeCacheKey(
        val id: Long,
        val bpm: Int,
        val year: Int,
        val durationMs: Long,
        val rgBits: Int,
        val genre: String,
        val key: String,
        val title: String,
        val grouping: String,
        val subtitle: String,
        val comment: String,
        val album: String
    ) {
        private val preHash: Int = run {
            var h = (id xor (id ushr 32)).toInt()
            h = 31 * h + bpm
            h = 31 * h + year
            h = 31 * h + (durationMs xor (durationMs ushr 32)).toInt()
            h = 31 * h + rgBits
            h = 31 * h + genre.hashCode()
            h = 31 * h + key.hashCode()
            h = 31 * h + title.hashCode()
            h = 31 * h + grouping.hashCode()
            h = 31 * h + subtitle.hashCode()
            h = 31 * h + comment.hashCode()
            h = 31 * h + album.hashCode()
            h
        }

        override fun hashCode(): Int = preHash

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is VibeCacheKey) return false
            return id == other.id &&
                bpm == other.bpm &&
                year == other.year &&
                durationMs == other.durationMs &&
                rgBits == other.rgBits &&
                genre == other.genre &&
                key == other.key &&
                title == other.title &&
                grouping == other.grouping &&
                subtitle == other.subtitle &&
                comment == other.comment &&
                album == other.album
        }
    }

    private const val VIBE_CACHE_MAX = 8192
    @Volatile
    private var vibeCacheCurr = ConcurrentHashMap<VibeCacheKey, TrackVibeProfile>(1024)
    @Volatile
    private var vibeCachePrev = ConcurrentHashMap<VibeCacheKey, TrackVibeProfile>(1024)

    fun clearCache() {
        vibeCacheCurr.clear()
        vibeCachePrev.clear()
    }

    fun parseBpmValue(raw: String?): Int {
        if (raw.isNullOrBlank()) return 0
        val match = BPM_NUMBER_REGEX.find(raw) ?: return 0
        val num = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return 0
        val rounded = num.roundToInt()
        return if (rounded in 35..260) rounded else 0
    }

    /**
     * Continuous log-octave tempo compatibility in [-20.0 .. +30.0].
     * Uses perceptual Gaussian decay over fractional tempo ratio plus
     * tightly-gated 2:1 / 1:2 half-double-time equivalence (~+22 peak).
     */
    fun tempoCompatibility(bpmA: Int, bpmB: Int): Double {
        if (bpmA <= 0 || bpmB <= 0) return 0.0
        if (bpmA == bpmB) return 30.0

        val ratio = bpmA.toDouble() / bpmB.toDouble()
        val directOct = abs(ln(ratio) / LN2)
        val halfDoubleOct = min(
            abs(ln(ratio * 0.5) / LN2),
            abs(ln(ratio * 2.0) / LN2)
        )

        // Direct beat-match zone: smooth Gaussian centered at 0 octaves, zero-crossing ~0.24 octaves (~18% BPM)
        val directScore = if (directOct <= 0.24) {
            34.0 * exp(-(directOct * directOct) / (2.0 * 0.135 * 0.135)) - 4.0
        } else {
            val excess = directOct - 0.24
            -(20.0 * (1.0 - exp(-(excess * excess) / (2.0 * 0.22 * 0.22)))).coerceIn(0.0, 20.0)
        }

        // Half-time / double-time feel lock (must be within ~7.5% of 2:1 or 1:2 to avoid false locks like 70 vs 128)
        val combined = if (halfDoubleOct <= 0.075) {
            val harmonicScore = 22.0 * exp(-(halfDoubleOct * halfDoubleOct) / (2.0 * 0.038 * 0.038))
            max(directScore, harmonicScore)
        } else {
            directScore
        }

        return combined.coerceIn(-20.0, 30.0)
    }

    private fun isTokenBoundaryChar(c: Char): Boolean = !c.isLetterOrDigit()

    private fun containsWholePhrase(haystackLower: String, needleLower: String): Boolean {
        val hLen = haystackLower.length
        val nLen = needleLower.length
        if (nLen == 0 || hLen < nLen) return false
        var idx = haystackLower.indexOf(needleLower, 0)
        while (idx >= 0) {
            val leftOk = idx == 0 || isTokenBoundaryChar(haystackLower[idx - 1])
            val end = idx + nLen
            val rightOk = end == hLen || isTokenBoundaryChar(haystackLower[end])
            if (leftOk && rightOk) return true
            idx = haystackLower.indexOf(needleLower, idx + 1)
        }
        return false
    }

    private fun containsAnyPhrase(haystackLower: String, phrases: Array<String>): Boolean {
        if (haystackLower.isEmpty()) return false
        for (i in phrases.indices) {
            if (containsWholePhrase(haystackLower, phrases[i])) return true
        }
        return false
    }

    private fun countPhraseHits(
        tokens: Array<String>,
        s1: String,
        s2: String,
        s3: String,
        s4: String,
        s5: String,
        s6: String
    ): Int {
        var count = 0
        for (i in tokens.indices) {
            val kw = tokens[i]
            if (containsWholePhrase(s1, kw) ||
                containsWholePhrase(s2, kw) ||
                containsWholePhrase(s3, kw) ||
                containsWholePhrase(s4, kw) ||
                containsWholePhrase(s5, kw) ||
                containsWholePhrase(s6, kw)
            ) {
                count++
            }
        }
        return count
    }

    private fun fastLowerTrim(raw: String): String {
        val len = raw.length
        if (len == 0) return ""
        var s = 0
        var e = len
        while (s < e && raw[s] <= ' ') s++
        while (e > s && raw[e - 1] <= ' ') e--
        if (s >= e) return ""
        var needsLower = false
        for (i in s until e) {
            val ch = raw[i]
            if (ch in 'A'..'Z' || ch.code >= 128) {
                needsLower = true
                break
            }
        }
        if (!needsLower) {
            return if (s == 0 && e == len) raw else raw.substring(s, e)
        }
        return (if (s == 0 && e == len) raw else raw.substring(s, e)).lowercase(Locale.ROOT)
    }

    fun clearCaches() {
        vibeCacheCurr.clear()
        vibeCachePrev.clear()
    }

    fun analyze(track: TrackEntity): TrackVibeProfile {
        val rgBits = track.replayGainTrackDb?.let { java.lang.Float.floatToIntBits(it) } ?: Int.MIN_VALUE
        val cacheKey = VibeCacheKey(
            id = track.id,
            bpm = track.bpm,
            year = track.year,
            durationMs = track.durationMs,
            rgBits = rgBits,
            genre = track.genre,
            key = track.musicalKey,
            title = track.title,
            grouping = track.grouping,
            subtitle = track.subtitle,
            comment = track.comment,
            album = track.album
        )
        vibeCacheCurr[cacheKey]?.let { return it }
        vibeCachePrev[cacheKey]?.let { return it }

        val computed = analyzeUncached(track)
        if (vibeCacheCurr.size >= VIBE_CACHE_MAX) {
            vibeCachePrev = vibeCacheCurr
            vibeCacheCurr = ConcurrentHashMap(2048)
        }
        vibeCacheCurr[cacheKey] = computed
        return computed
    }

    private fun analyzeUncached(track: TrackEntity): TrackVibeProfile {
        val genreRaw = fastLowerTrim(track.genre)
        val groupingRaw = fastLowerTrim(track.grouping)
        val subtitleRaw = fastLowerTrim(track.subtitle)
        val commentRaw = fastLowerTrim(track.comment)
        val titleRaw = fastLowerTrim(track.title)
        val albumRaw = fastLowerTrim(track.album)

        var matchCount = 0
        var sumEnergy = 0f
        var sumValence = 0f
        var sumGroove = 0f
        var sumAcoustic = 0f
        var sumNocturnal = 0f
        var firstFamily = ""
        var firstExpectedBpm = 0

        var matchedPrimary = false
        if (genreRaw.isNotEmpty() || groupingRaw.isNotEmpty()) {
            for (i in GENRE_PRIORS.indices) {
                val p = GENRE_PRIORS[i]
                if (containsAnyPhrase(genreRaw, p.keywords) || containsAnyPhrase(groupingRaw, p.keywords)) {
                    if (matchCount == 0) {
                        firstFamily = p.family
                        firstExpectedBpm = p.expectedBpm
                    }
                    sumEnergy += p.energy
                    sumValence += p.valence
                    sumGroove += p.groove
                    sumAcoustic += p.acousticness
                    sumNocturnal += p.nocturnal
                    matchCount++
                    matchedPrimary = true
                }
            }
        }
        if (matchCount == 0 && (subtitleRaw.isNotEmpty() || commentRaw.isNotEmpty() || titleRaw.isNotEmpty())) {
            for (i in GENRE_PRIORS.indices) {
                val p = GENRE_PRIORS[i]
                if (containsAnyPhrase(subtitleRaw, p.keywords) ||
                    containsAnyPhrase(commentRaw, p.keywords) ||
                    containsAnyPhrase(titleRaw, p.keywords)
                ) {
                    if (matchCount == 0) {
                        firstFamily = p.family
                        firstExpectedBpm = p.expectedBpm
                    }
                    sumEnergy += p.energy
                    sumValence += p.valence
                    sumGroove += p.groove
                    sumAcoustic += p.acousticness
                    sumNocturnal += p.nocturnal
                    matchCount++
                }
            }
        }

        var energy = if (matchCount > 0) sumEnergy / matchCount else 0.50f
        var valence = if (matchCount > 0) sumValence / matchCount else 0.50f
        var groove = if (matchCount > 0) sumGroove / matchCount else 0.52f
        var acousticness = if (matchCount > 0) sumAcoustic / matchCount else 0.35f
        var nocturnal = if (matchCount > 0) sumNocturnal / matchCount else 0.45f

        // 1. Word-boundary contextual cues
        val slowHits = countPhraseHits(SLOW_TOKENS, genreRaw, groupingRaw, subtitleRaw, commentRaw, titleRaw, albumRaw)
        val energyHits = countPhraseHits(ENERGY_TOKENS, genreRaw, groupingRaw, subtitleRaw, commentRaw, titleRaw, albumRaw)
        val focusHits = countPhraseHits(FOCUS_TOKENS, genreRaw, groupingRaw, subtitleRaw, commentRaw, titleRaw, albumRaw)
        val feelGoodHits = countPhraseHits(FEEL_GOOD_TOKENS, genreRaw, groupingRaw, subtitleRaw, commentRaw, titleRaw, albumRaw)
        val moodyHits = countPhraseHits(MOODY_TOKENS, genreRaw, groupingRaw, subtitleRaw, commentRaw, titleRaw, albumRaw)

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

        // 2. BPM signal (nonlinear arousal curve + dance-tempo groove sweet spot)
        val taggedBpm = if (track.bpm in 35..260) track.bpm else 0
        val cueAdjustedInferredBpm = when {
            taggedBpm > 0 -> taggedBpm
            firstExpectedBpm > 0 -> (firstExpectedBpm - slowHits * 8 + energyHits * 10).coerceIn(58, 185)
            slowHits > energyHits -> 80
            energyHits > slowHits -> 128
            else -> 0
        }
        // Real-world beat trackers frequently output double-time (140-190 BPM) on downtempo, R&B/Soul,
        // jazz, or acoustic ballads. Use perceptual half-time feltBpm for arousal & mood classification
        // when the genre's natural pocket or track cues point to slow/mid-tempo groove.
        val feltBpm = when {
            taggedBpm >= 136 &&
                energyHits == 0 &&
                firstFamily != "drum_and_bass" &&
                firstFamily != "hard_electronic" &&
                firstFamily != "metal_punk" &&
                ((firstExpectedBpm in 55..104 && abs(taggedBpm / 2 - firstExpectedBpm) <= 22) ||
                    (slowHits > 0 && taggedBpm / 2 in 58..98)) -> (taggedBpm + 1) / 2
            else -> cueAdjustedInferredBpm
        }
        if (feltBpm > 0) {
            val bpm = feltBpm
            // Smooth sigmoidal arousal curve centered around 108 BPM
            val bpmZ = (bpm - 108.0) / 24.0
            val bpmEnergyNorm = (1.0 / (1.0 + exp(-bpmZ))).toFloat()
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

        // 3. Musical Key, Mode & Circle-of-Fifths Tonal Brightness
        val keyInfo = MusicalKeyInfo.parse(track.musicalKey)
        if (keyInfo != null) {
            if (keyInfo.isMinor) {
                valence -= 0.20f
                nocturnal += 0.16f
            } else {
                valence += 0.18f
                energy += 0.04f
                groove += 0.05f
            }
            // Circle-of-Fifths tonal color: flat minor keys (2A..5A) feel warmer/deeper;
            // sharp major keys (9B..12B) feel brighter/more open
            if (keyInfo.camelotNumber in 1..5 && keyInfo.isMinor) {
                nocturnal += 0.06f
                valence -= 0.04f
            } else if (keyInfo.camelotNumber in 9..12 && !keyInfo.isMinor) {
                valence += 0.05f
            }
        }

        // 4. ReplayGain loudness & dynamic crest signal
        val rg = track.replayGainTrackDb
        if (rg != null && rg.isFinite()) {
            if (rg <= -7.5f) {
                energy += 0.09f
                acousticness -= 0.08f
            } else if (rg >= -2.0f) {
                acousticness += 0.08f
                energy -= 0.05f
            }
        }

        // 5. Duration structure hint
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

        // Score each VibeCategory directly without allocating list of Pairs
        val chillAff = (nocturnal * 0.42f) + ((1f - energy) * 0.34f) + (acousticness * 0.14f) +
            (if (keyInfo?.isMinor == true) 0.10f else 0f)
        val highEnergyAff = (energy * 0.54f) + (groove * 0.24f) + ((1f - acousticness) * 0.12f) +
            (if (feltBpm >= 118) 0.10f else 0f)
        val feelGoodAff = (valence * 0.40f) + (groove * 0.32f) + (energy * 0.16f) +
            (if (keyInfo != null && !keyInfo.isMinor) 0.12f else 0f)
        val focusAff = (acousticness * 0.40f) + ((1f - abs(energy - 0.34f)) * 0.26f) +
            (if (focusHits > 0 || firstFamily == "ambient_lofi" || firstFamily == "classical_score") 0.24f else 0f) +
            (if (feltBpm in 64..112) 0.10f else 0f)
        val moodyAff = ((1f - valence) * 0.44f) + (nocturnal * 0.28f) +
            (if (keyInfo?.isMinor == true) 0.18f else 0f) +
            (if (moodyHits > 0 || firstFamily == "rnb_soul" || firstFamily == "shoegaze_post" || firstFamily == "jazz_blues") 0.10f else 0f)

        var primary = VibeCategory.NOCTURNAL_CHILL
        var bestAff = chillAff
        if (highEnergyAff > bestAff) {
            bestAff = highEnergyAff
            primary = VibeCategory.HIGH_ENERGY
        }
        if (feelGoodAff > bestAff) {
            bestAff = feelGoodAff
            primary = VibeCategory.FEEL_GOOD
        }
        if (focusAff > bestAff) {
            bestAff = focusAff
            primary = VibeCategory.DEEP_FOCUS
        }
        if (moodyAff > bestAff) {
            primary = VibeCategory.MELANCHOLIC_SOUL
        }

        var conf = 0.25f
        if (taggedBpm > 0) conf += 0.30f
        if (keyInfo != null) conf += 0.25f
        if (matchedPrimary) conf += 0.20f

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
            genreFamily = firstFamily,
            confidence = conf.coerceIn(0f, 1f)
        )
    }

    fun vibeVectorDistance(a: TrackVibeProfile, b: TrackVibeProfile): Float {
        val dE = (a.energy - b.energy) * 1.12f
        val dV = (a.valence - b.valence) * 1.15f
        val dG = (a.groove - b.groove) * 0.95f
        val dA = (a.acousticness - b.acousticness) * 1.05f
        val dN = (a.nocturnal - b.nocturnal) * 0.95f
        val maxWeightedNorm = 2.34606f // sqrt(1.12^2 + 1.15^2 + 0.95^2 + 1.05^2 + 0.95^2)
        val dist = sqrt(dE * dE + dV * dV + dG * dG + dA * dA + dN * dN) / maxWeightedNorm
        return dist.coerceIn(0f, 1f)
    }

    /**
     * Normalized 0f..1f psychoacoustic cohesion combining Gaussian RBF vibe similarity,
     * Valence-Arousal directional alignment, harmonic key lock, and log-tempo coherence.
     */
    fun cohesionScore(a: TrackVibeProfile, b: TrackVibeProfile): Float {
        val dist = vibeVectorDistance(a, b).toDouble()
        val rbf = exp(-(dist * dist) / (2.0 * 0.22 * 0.22))
        val keyNorm = if (a.keyInfo != null && b.keyInfo != null) {
            ((MusicalKeyInfo.harmonicCompatibility(a.keyInfo, b.keyInfo) + 18.0) / 50.0).coerceIn(0.0, 1.0)
        } else {
            0.52
        }
        val tempoNorm = if (a.effectiveBpm > 0 && b.effectiveBpm > 0) {
            ((tempoCompatibility(a.effectiveBpm, b.effectiveBpm) + 20.0) / 50.0).coerceIn(0.0, 1.0)
        } else {
            0.50
        }
        return (rbf * 0.52 + keyNorm * 0.26 + tempoNorm * 0.22).toFloat().coerceIn(0f, 1f)
    }

    /**
     * Pure affective/mood coordinates derived strictly from emotional text cues and loudness/duration,
     * intentionally ignoring genre, musical key/Camelot, and BPM.
     */
    data class MoodFeelVector(
        val calm: Float,
        val lift: Float,
        val melancholy: Float,
        val focus: Float,
        val intensity: Float
    )

    private fun countMoodPhraseHits(
        tokens: Array<String>,
        s1: String,
        s2: String,
        s3: String,
        s4: String,
        s5: String
    ): Int {
        var count = 0
        for (i in tokens.indices) {
            val kw = tokens[i]
            if (containsWholePhrase(s1, kw) ||
                containsWholePhrase(s2, kw) ||
                containsWholePhrase(s3, kw) ||
                containsWholePhrase(s4, kw) ||
                containsWholePhrase(s5, kw)
            ) {
                count++
            }
        }
        return count
    }

    fun analyzeMoodFeelOnly(track: TrackEntity): MoodFeelVector {
        val title = fastLowerTrim(track.title)
        val grouping = fastLowerTrim(track.grouping)
        val subtitle = fastLowerTrim(track.subtitle)
        val comment = fastLowerTrim(track.comment)
        val album = fastLowerTrim(track.album)

        val slowHits = countMoodPhraseHits(SLOW_TOKENS, title, grouping, subtitle, comment, album)
        val energyHits = countMoodPhraseHits(ENERGY_TOKENS, title, grouping, subtitle, comment, album)
        val focusHits = countMoodPhraseHits(FOCUS_TOKENS, title, grouping, subtitle, comment, album)
        val feelGoodHits = countMoodPhraseHits(FEEL_GOOD_TOKENS, title, grouping, subtitle, comment, album)
        val moodyHits = countMoodPhraseHits(MOODY_TOKENS, title, grouping, subtitle, comment, album)

        var calm = 0.45f
        var lift = 0.45f
        var melancholy = 0.30f
        var focus = 0.35f
        var intensity = 0.45f

        if (slowHits > 0) {
            val boost = min(0.45f, slowHits * 0.20f)
            calm += boost
            intensity -= min(0.32f, slowHits * 0.14f)
            melancholy += min(0.18f, slowHits * 0.07f)
        }
        if (energyHits > 0) {
            val boost = min(0.48f, energyHits * 0.22f)
            intensity += boost
            calm -= min(0.35f, energyHits * 0.16f)
            lift += min(0.18f, energyHits * 0.08f)
        }
        if (focusHits > 0) {
            val boost = min(0.50f, focusHits * 0.24f)
            focus += boost
            calm += min(0.20f, focusHits * 0.10f)
        }
        if (feelGoodHits > 0) {
            val boost = min(0.48f, feelGoodHits * 0.22f)
            lift += boost
            melancholy -= min(0.24f, feelGoodHits * 0.12f)
            intensity += min(0.12f, feelGoodHits * 0.05f)
        }
        if (moodyHits > 0) {
            val boost = min(0.58f, moodyHits * 0.26f)
            melancholy += boost
            lift -= min(0.32f, moodyHits * 0.16f)
            calm += min(0.14f, moodyHits * 0.06f)
        }

        val rg = track.replayGainTrackDb
        if (rg != null && rg.isFinite()) {
            when {
                rg <= -7.5f -> {
                    intensity += 0.18f
                    calm -= 0.10f
                }
                rg >= -2.0f -> {
                    calm += 0.18f
                    intensity -= 0.14f
                }
            }
        }

        if (track.durationMs >= 270_000L) {
            calm += 0.08f
            focus += 0.06f
        } else if (track.durationMs in 1L..135_000L) {
            intensity += 0.06f
        }

        return MoodFeelVector(
            calm = calm.coerceIn(0f, 1f),
            lift = lift.coerceIn(0f, 1f),
            melancholy = melancholy.coerceIn(0f, 1f),
            focus = focus.coerceIn(0f, 1f),
            intensity = intensity.coerceIn(0f, 1f)
        )
    }

    fun moodProximity01(seed: TrackEntity, candidate: TrackEntity): Float {
        val a = analyzeMoodFeelOnly(seed)
        val b = analyzeMoodFeelOnly(candidate)
        val dc = (a.calm - b.calm) * 1.10f
        val dl = (a.lift - b.lift) * 1.25f
        val dm = (a.melancholy - b.melancholy) * 1.30f
        val df = (a.focus - b.focus) * 0.90f
        val di = (a.intensity - b.intensity) * 1.15f
        val maxWeighted = 2.56759f // sqrt(1.10^2 + 1.25^2 + 1.30^2 + 0.90^2 + 1.15^2)
        val dist = (sqrt(dc * dc + dl * dl + dm * dm + df * df + di * di) / maxWeighted).coerceIn(0f, 1f)
        val rbf = exp(-(dist * dist) / (2.0 * 0.28 * 0.28)).toFloat()
        return ((rbf * 0.65f) + ((1f - dist) * 0.35f)).coerceIn(0f, 1f)
    }

    /**
     * Holistic musical similarity combining:
     * 1. Gaussian RBF 5D Psychoacoustic Vector proximity (heavy focus on Valence, Arousal & Acoustic texture)
     * 2. Russell's Circumplex Affective quadrant directional alignment
     * 3. Camelot Circle-of-Fifths harmonic compatibility
     * 4. Continuous log-octave BPM / half-double time lock
     * 5. Timbral / genre-family coherence & dynamic ReplayGain proximity
     * 6. Cross-factor damping so mood/key/tempo clashes cannot be masked by artist/favorite tags
     */
    fun similarityScore(
        seed: TrackEntity,
        candidate: TrackEntity,
        seedProfile: TrackVibeProfile = analyze(seed),
        candProfile: TrackVibeProfile = analyze(candidate),
        seedArtists: Set<String> = emptySet(),
        candArtists: Set<String> = emptySet()
    ): Double {
        // 1. Gaussian RBF 5D vibe proximity (0..40) + discrete mood category alignment
        val dist = vibeVectorDistance(seedProfile, candProfile).toDouble()
        val rbfSim = exp(-(dist * dist) / (2.0 * 0.23 * 0.23))
        var score = rbfSim * 40.0 - (dist * 8.0)
        if (seedProfile.primaryVibe == candProfile.primaryVibe) {
            score += 6.0
        }

        // 2. Russell's Circumplex Affective direction alignment (-10..+12)
        val sE = seedProfile.energy - 0.50
        val sV = seedProfile.valence - 0.50
        val sN = seedProfile.nocturnal - 0.48
        val cE = candProfile.energy - 0.50
        val cV = candProfile.valence - 0.50
        val cN = candProfile.nocturnal - 0.48
        val sMag = sqrt(sE * sE + sV * sV + sN * sN)
        val cMag = sqrt(cE * cE + cV * cV + cN * cN)
        if (sMag > 0.08 && cMag > 0.08) {
            val cosSim = ((sE * cE + sV * cV + sN * cN) / (sMag * cMag)).coerceIn(-1.0, 1.0)
            score += if (cosSim >= 0.0) cosSim * 10.0 else cosSim * 14.0
        }

        // 3. Camelot Circle-of-Fifths Harmonic lock (-18.9..+33.6)
        val keyScore = MusicalKeyInfo.harmonicCompatibility(seedProfile.keyInfo, candProfile.keyInfo)
        score += when {
            seedProfile.keyInfo != null && candProfile.keyInfo != null -> keyScore * 1.05
            seedProfile.keyInfo != null && candProfile.keyInfo == null -> -3.5
            else -> -1.5
        }

        // 4. Continuous log-octave Tempo lock (-20.4..+30.6)
        val tempoScore = tempoCompatibility(seedProfile.effectiveBpm, candProfile.effectiveBpm)
        val tempoWeight = when {
            seedProfile.hasTaggedBpm && candProfile.hasTaggedBpm -> 1.02
            seedProfile.hasTaggedBpm || candProfile.hasTaggedBpm -> 0.58
            else -> 0.34
        }
        score += tempoScore * tempoWeight
        if (seedProfile.hasTaggedBpm && !candProfile.hasTaggedBpm) {
            score -= 2.5
        }

        // 5. Timbral ReplayGain loudness closeness when tagged
        val sRg = seed.replayGainTrackDb
        val cRg = candidate.replayGainTrackDb
        if (sRg != null && cRg != null && sRg.isFinite() && cRg.isFinite()) {
            val dRg = abs(sRg - cRg)
            if (dRg <= 2.5f) score += 2.5 else if (dRg >= 6.5f) score -= 4.5
        }

        // 6. Cross-factor clash damping: strong mood/key/tempo clashes cap non-sonic metadata boosts
        val clashFactor = when {
            dist > 0.45 || keyScore <= -12.0 || tempoScore <= -12.0 -> 0.20
            dist > 0.32 || keyScore <= -6.0 || tempoScore <= -6.0 -> 0.50
            else -> 1.0
        }

        // 7. Genre family & macro-group affinity / penalty (moderate so genre never overwhelms harmony)
        val sGenre = fastLowerTrim(seed.genre)
        val cGenre = fastLowerTrim(candidate.genre)
        var genreBonus = 0.0
        when {
            sGenre.isNotEmpty() && sGenre == cGenre -> genreBonus = 9.0
            sGenre.isNotEmpty() && cGenre.isNotEmpty() && (sGenre.contains(cGenre) || cGenre.contains(sGenre)) -> genreBonus = 6.0
            seedProfile.genreFamily.isNotEmpty() && seedProfile.genreFamily == candProfile.genreFamily -> genreBonus = 6.0
            seedProfile.genreFamily.isNotEmpty() && candProfile.genreFamily.isNotEmpty() -> {
                val mA = MACRO_GROUP_BY_FAMILY[seedProfile.genreFamily]
                val mB = MACRO_GROUP_BY_FAMILY[candProfile.genreFamily]
                if (mA != null && mB != null && mA == mB) genreBonus = 3.0
                else if (mA != null && mB != null) genreBonus = -6.0
            }
        }
        score += if (genreBonus > 0) genreBonus * clashFactor else genreBonus

        // 8. Artist, Era & Same-Album redundancy control
        if (seedArtists.isNotEmpty() && candArtists.any { it in seedArtists }) {
            score += 3.5 * clashFactor
        }
        val sAlbum = fastLowerTrim(seed.album)
        val cAlbum = fastLowerTrim(candidate.album)
        if (sAlbum.isNotEmpty() && sAlbum == cAlbum && sAlbum != "unknown album") {
            // Damp tracks from the same album so cross-album harmonic discoveries surface naturally
            score -= 11.5
        }
        if (seed.year > 1900 && candidate.year > 1900) {
            val yDiff = abs(seed.year - candidate.year)
            if (yDiff <= 5) score += 2.5 * clashFactor else if (yDiff <= 12) score += 1.2 * clashFactor
        }

        // 9. Listener preference signal (tiny tie-breaker)
        if (candidate.isFavorite) score += 1.5 * clashFactor
        if (candidate.rating >= 4) score += 1.5 * clashFactor
        if (candidate.skipCount > candidate.playCount + 1) score -= 8.0

        return score
    }
}
