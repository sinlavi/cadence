package com.example.player

import com.example.core.model.SmartCondition
import com.example.core.model.SmartField
import com.example.core.model.SmartOperator
import com.example.data.db.TrackEntity
import java.util.IdentityHashMap
import java.util.Locale
import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

enum class QuickVibePreset(
    val id: String,
    val label: String,
    val subtitle: String
) {
    HARMONIC_MATCH("harmonic_match", "Harmonic Mix", "Key, BPM & vibe matched"),
    LATE_NIGHT("late_night", "Late Night Chill", "Downtempo, minor keys & mellow cuts"),
    HIGH_ENERGY("high_energy", "High Energy", "Driving beats & upbeat anthems"),
    FEEL_GOOD("feel_good", "Feel Good Groove", "Bright major keys & rhythmic bounce"),
    MOODY_SOUL("moody_soul", "Moody & Deep", "Expressive minor scales & soulful resonance"),
    CLUB_GROOVE("club_groove", "Club & Dancefloor", "Rhythmic groove & driving dance tempo"),
    DEEP_FOCUS("deep_focus", "Deep Focus", "Steady ambient & instrumental flow"),
    ACOUSTIC_UNPLUGGED("acoustic_unplugged", "Acoustic & Unplugged", "Warm organic vocals, strings & folk"),
    MORNING_WARMUP("morning_warmup", "Morning Warmup", "Bright mid-tempo uplift to start the day"),
    THROWBACK_CLASSICS("throwback_classics", "Era Throwbacks", "Timeless classics & nostalgic favorites"),
    HI_RES_AUDIOPHILE("audiophile", "Audiophile Showcase", "Lossless & highest-bitrate masters"),
    HIDDEN_GEMS("hidden_gems", "Hidden Gems", "Unplayed & deep-cut discoveries"),
    ROULETTE("roulette", "Surprise Roulette", "Fresh artist-balanced library mix")
}

object QueueFlowOrganizer {

    private val LOSSLESS_FORMATS = setOf("FLAC", "ALAC", "WAV", "AIFF", "APE", "DSD")

    val HARMONIC_FILTER_FIELDS: Set<SmartField> = setOf(
        SmartField.PRIMARY_VIBE,
        SmartField.CAMELOT_KEY,
        SmartField.EFFECTIVE_BPM,
        SmartField.VIBE_ENERGY,
        SmartField.VIBE_VALENCE,
        SmartField.VIBE_GROOVE,
        SmartField.VIBE_ACOUSTICNESS,
        SmartField.VIBE_NOCTURNAL
    )

    private val ALL_CAMELOT_CODES: List<MusicalKeyInfo> by lazy {
        (1..12).flatMap { n -> listOf("${n}A", "${n}B") }
            .mapNotNull { MusicalKeyInfo.parse(it) }
    }

    fun compatibleCamelotCodes(
        anchorCamelotCode: String,
        includeNeighbors: Boolean = true,
        minCompat: Double = 14.0
    ): String {
        val anchor = MusicalKeyInfo.parse(anchorCamelotCode) ?: return anchorCamelotCode
        if (!includeNeighbors) return anchor.camelotCode
        val compatible = ALL_CAMELOT_CODES
            .filter { info -> MusicalKeyInfo.harmonicCompatibility(anchor, info) >= minCompat }
            .sortedByDescending { info -> MusicalKeyInfo.harmonicCompatibility(anchor, info) }
        val ordered = (listOf(anchor) + compatible.filter { it.camelotCode != anchor.camelotCode })
            .distinctBy { it.camelotCode }
        return ordered.joinToString(", ") { it.camelotCode }
    }

    fun moodNeighborhoodLabels(profile: TrackVibeProfile): String {
        val labels = LinkedHashSet<String>(3)
        labels.add(profile.primaryVibe.shortLabel)
        when (profile.primaryVibe) {
            VibeCategory.NOCTURNAL_CHILL -> {
                if (profile.valence <= 0.58f) labels.add(VibeCategory.MELANCHOLIC_SOUL.shortLabel)
                if (profile.acousticness >= 0.40f || profile.energy <= 0.56f) {
                    labels.add(VibeCategory.DEEP_FOCUS.shortLabel)
                }
            }
            VibeCategory.MELANCHOLIC_SOUL -> {
                if (profile.nocturnal >= 0.44f || profile.energy <= 0.62f) {
                    labels.add(VibeCategory.NOCTURNAL_CHILL.shortLabel)
                }
                if (profile.acousticness >= 0.42f || profile.energy <= 0.52f) {
                    labels.add(VibeCategory.DEEP_FOCUS.shortLabel)
                }
            }
            VibeCategory.DEEP_FOCUS -> {
                if (profile.nocturnal >= 0.44f) labels.add(VibeCategory.NOCTURNAL_CHILL.shortLabel)
                if (profile.valence <= 0.54f) labels.add(VibeCategory.MELANCHOLIC_SOUL.shortLabel)
            }
            VibeCategory.FEEL_GOOD -> {
                if (profile.energy >= 0.54f) labels.add(VibeCategory.HIGH_ENERGY.shortLabel)
            }
            VibeCategory.HIGH_ENERGY -> {
                if (profile.valence >= 0.48f) labels.add(VibeCategory.FEEL_GOOD.shortLabel)
            }
        }
        return labels.joinToString(", ")
    }

    fun resetHarmonicFilterCondition(cond: SmartCondition): SmartCondition {
        if (cond.field !in HARMONIC_FILTER_FIELDS) return cond
        return when (cond.field) {
            SmartField.PRIMARY_VIBE -> cond.copy(value = "", secondValue = "")
            SmartField.CAMELOT_KEY -> cond.copy(value = "", secondValue = "")
            SmartField.EFFECTIVE_BPM -> {
                if (cond.operator == SmartOperator.BETWEEN) cond.copy(value = "0", secondValue = "220")
                else cond.copy(value = "", secondValue = "")
            }
            SmartField.VIBE_ENERGY,
            SmartField.VIBE_VALENCE,
            SmartField.VIBE_GROOVE,
            SmartField.VIBE_ACOUSTICNESS,
            SmartField.VIBE_NOCTURNAL -> {
                if (cond.operator == SmartOperator.BETWEEN) cond.copy(value = "0", secondValue = "100")
                else cond.copy(value = "", secondValue = "")
            }
            else -> cond
        }
    }

    fun applyHarmonicSeedToCondition(cond: SmartCondition, seedProfile: TrackVibeProfile): SmartCondition {
        if (cond.field !in HARMONIC_FILTER_FIELDS) return cond
        return when (cond.field) {
            SmartField.PRIMARY_VIBE -> {
                val multiOp = cond.operator in setOf(SmartOperator.IS_ANY_OF, SmartOperator.IS_NONE_OF)
                val vibeToken = if (multiOp) moodNeighborhoodLabels(seedProfile) else seedProfile.primaryVibe.shortLabel
                cond.copy(value = vibeToken, secondValue = "")
            }
            SmartField.CAMELOT_KEY -> {
                val keyCode = seedProfile.keyInfo?.camelotCode
                if (keyCode == null) {
                    cond.copy(value = "", secondValue = "")
                } else {
                    val multiOp = cond.operator in setOf(SmartOperator.IS_ANY_OF, SmartOperator.IS_NONE_OF)
                    cond.copy(
                        value = compatibleCamelotCodes(keyCode, includeNeighbors = multiOp),
                        secondValue = ""
                    )
                }
            }
            SmartField.EFFECTIVE_BPM -> {
                val bpm = seedProfile.effectiveBpm
                if (bpm <= 0) {
                    if (cond.operator == SmartOperator.BETWEEN) cond.copy(value = "0", secondValue = "220")
                    else cond.copy(value = "", secondValue = "")
                } else {
                    val delta = max(8, (bpm * 0.10f).roundToInt())
                    val minBpm = (bpm - delta).coerceIn(0, 220)
                    val maxBpm = (bpm + delta).coerceIn(0, 220)
                    when (cond.operator) {
                        SmartOperator.BETWEEN -> cond.copy(value = minBpm.toString(), secondValue = maxBpm.toString())
                        SmartOperator.GREATER_THAN, SmartOperator.GREATER_EQUAL ->
                            cond.copy(value = minBpm.toString(), secondValue = "")
                        SmartOperator.LESS_THAN, SmartOperator.LESS_EQUAL ->
                            cond.copy(value = maxBpm.toString(), secondValue = "")
                        else -> cond.copy(value = bpm.toString(), secondValue = "")
                    }
                }
            }
            SmartField.VIBE_ENERGY,
            SmartField.VIBE_VALENCE,
            SmartField.VIBE_GROOVE,
            SmartField.VIBE_ACOUSTICNESS,
            SmartField.VIBE_NOCTURNAL -> {
                val rawScore = when (cond.field) {
                    SmartField.VIBE_ENERGY -> seedProfile.energy
                    SmartField.VIBE_VALENCE -> seedProfile.valence
                    SmartField.VIBE_GROOVE -> seedProfile.groove
                    SmartField.VIBE_ACOUSTICNESS -> seedProfile.acousticness
                    SmartField.VIBE_NOCTURNAL -> seedProfile.nocturnal
                    else -> 0.5f
                }
                val pct = (rawScore * 100f).roundToInt().coerceIn(0, 100)
                val lo = (pct - 20).coerceIn(0, 100)
                val hi = (pct + 20).coerceIn(0, 100)
                when (cond.operator) {
                    SmartOperator.BETWEEN -> cond.copy(value = lo.toString(), secondValue = hi.toString())
                    SmartOperator.GREATER_THAN, SmartOperator.GREATER_EQUAL ->
                        cond.copy(value = lo.toString(), secondValue = "")
                    SmartOperator.LESS_THAN, SmartOperator.LESS_EQUAL ->
                        cond.copy(value = hi.toString(), secondValue = "")
                    else -> cond.copy(value = pct.toString(), secondValue = "")
                }
            }
            else -> cond
        }
    }

    fun applyHarmonicSeedToConditions(
        conditions: List<SmartCondition>,
        seedTrack: TrackEntity?
    ): List<SmartCondition> {
        if (seedTrack == null) {
            return conditions.map { cond ->
                if (cond.field == SmartField.HARMONIC_SEED) cond.copy(value = "")
                else resetHarmonicFilterCondition(cond)
            }
        }
        val profile = VibeAnalyzer.analyze(seedTrack)
        val seedIdStr = seedTrack.id.toString()
        return conditions.map { cond ->
            when (cond.field) {
                SmartField.HARMONIC_SEED -> cond.copy(value = seedIdStr)
                in HARMONIC_FILTER_FIELDS -> applyHarmonicSeedToCondition(cond, profile)
                else -> cond
            }
        }
    }

    /**
     * Configures interactive Harmony Search rules from [seedTrack] without imposing rigid linear BPM
     * or single-key AND walls so genuine cross-key / half-time mood twins surface alongside harmonic key matches.
     */
    fun applyHarmonicBuilderSeedToConditions(
        conditions: List<SmartCondition>,
        seedTrack: TrackEntity?
    ): List<SmartCondition> {
        if (seedTrack == null) {
            return conditions.map { cond ->
                if (cond.field == SmartField.HARMONIC_SEED) cond.copy(value = "")
                else resetHarmonicFilterCondition(cond)
            }
        }
        val profile = VibeAnalyzer.analyze(seedTrack)
        val seedIdStr = seedTrack.id.toString()
        return conditions.map { cond ->
            when (cond.field) {
                SmartField.HARMONIC_SEED -> cond.copy(value = seedIdStr)
                SmartField.PRIMARY_VIBE -> {
                    val multiOp = cond.operator in setOf(SmartOperator.IS_ANY_OF, SmartOperator.IS_NONE_OF)
                    val vibeToken = if (multiOp) moodNeighborhoodLabels(profile) else profile.primaryVibe.shortLabel
                    cond.copy(value = vibeToken, secondValue = "")
                }
                SmartField.CAMELOT_KEY -> cond.copy(value = "", secondValue = "")
                SmartField.EFFECTIVE_BPM -> {
                    if (cond.operator == SmartOperator.BETWEEN) cond.copy(value = "0", secondValue = "220")
                    else cond.copy(value = "", secondValue = "")
                }
                SmartField.VIBE_ENERGY -> {
                    val pct = (profile.energy * 100f).roundToInt().coerceIn(0, 100)
                    val lo = (pct - 28).coerceIn(0, 100)
                    val hi = (pct + 28).coerceIn(0, 100)
                    when (cond.operator) {
                        SmartOperator.BETWEEN -> cond.copy(value = lo.toString(), secondValue = hi.toString())
                        SmartOperator.GREATER_THAN, SmartOperator.GREATER_EQUAL -> cond.copy(value = lo.toString(), secondValue = "")
                        SmartOperator.LESS_THAN, SmartOperator.LESS_EQUAL -> cond.copy(value = hi.toString(), secondValue = "")
                        else -> cond.copy(value = "", secondValue = "")
                    }
                }
                SmartField.VIBE_VALENCE,
                SmartField.VIBE_GROOVE,
                SmartField.VIBE_ACOUSTICNESS,
                SmartField.VIBE_NOCTURNAL -> resetHarmonicFilterCondition(cond)
                else -> cond
            }
        }
    }

    private fun fastLowerTrim(s: String): String {
        val len = s.length
        if (len == 0) return ""
        var st = 0
        var en = len
        while (st < en && s[st] <= ' ') st++
        while (en > st && s[en - 1] <= ' ') en--
        if (st >= en) return ""
        return (if (st == 0 && en == len) s else s.substring(st, en)).lowercase(Locale.ROOT)
    }

    /**
     * Reorders upcoming tracks after [currentIndex] so back-to-back same-artist streaks are broken
     * whenever other artists exist, while preserving smooth Circle-of-Fifths key modulation,
     * log-BPM continuity, and affective/timbral cohesion.
     * Tracks at indices `0..currentIndex` remain untouched so active playback never jumps.
     */
    fun organizeMagicDjFlow(
        tracks: List<TrackEntity>,
        currentIndex: Int,
        seedAnchor: TrackEntity? = null
    ): List<TrackEntity> {
        if (tracks.size <= 2) return tracks
        val safeCurrentIdx = currentIndex.coerceIn(-1, tracks.lastIndex)
        if (safeCurrentIdx >= tracks.lastIndex - 1) return tracks

        val pinned = if (safeCurrentIdx >= 0) tracks.take(safeCurrentIdx + 1) else emptyList()
        val remaining = if (safeCurrentIdx >= 0) tracks.drop(safeCurrentIdx + 1).toMutableList() else tracks.toMutableList()
        if (remaining.size <= 1) return tracks

        val n = tracks.size
        val profileById = HashMap<Long, TrackVibeProfile>(n)
        val profileByIdentity = IdentityHashMap<TrackEntity, TrackVibeProfile>(n)
        val artistByIdentity = IdentityHashMap<TrackEntity, String>(n)
        val albumByIdentity = IdentityHashMap<TrackEntity, String>(n)
        val genreByIdentity = IdentityHashMap<TrackEntity, String>(n)

        for (t in tracks) {
            val p = VibeAnalyzer.analyze(t)
            if (t.id != 0L) profileById[t.id] = p
            profileByIdentity[t] = p
            artistByIdentity[t] = primaryArtistKey(t)
            albumByIdentity[t] = fastLowerTrim(t.album)
            genreByIdentity[t] = fastLowerTrim(t.genre)
        }
        val anchorProfile = seedAnchor?.let { VibeAnalyzer.analyze(it) }
        val anchorArtists = seedAnchor?.let {
            val a = primaryArtistKey(it)
            if (a.isEmpty()) emptySet() else setOf(a)
        } ?: emptySet()
        val anchorSimByIdentity = if (seedAnchor != null && anchorProfile != null) {
            IdentityHashMap<TrackEntity, Double>(remaining.size).apply {
                for (i in 0 until remaining.size) {
                    val t = remaining[i]
                    val a = artistByIdentity[t].orEmpty()
                    val aSet = if (a.isEmpty()) emptySet() else setOf(a)
                    val p = profileByIdentity[t] ?: VibeAnalyzer.analyze(t)
                    put(
                        t,
                        VibeAnalyzer.similarityScore(
                            seed = seedAnchor,
                            candidate = t,
                            seedProfile = anchorProfile,
                            candProfile = p,
                            seedArtists = anchorArtists,
                            candArtists = aSet
                        )
                    )
                }
            }
        } else null

        fun profileOf(t: TrackEntity): TrackVibeProfile =
            profileByIdentity[t] ?: profileById[t.id] ?: VibeAnalyzer.analyze(t)

        val artistCounts = HashMap<String, Int>(min(n, 256))
        for (i in 0 until remaining.size) {
            val key = artistByIdentity[remaining[i]].orEmpty()
            if (key.isNotEmpty()) artistCounts[key] = (artistCounts[key] ?: 0) + 1
        }

        val result = ArrayList<TrackEntity>(n)
        result.addAll(pinned)

        var prev1: TrackEntity? = pinned.lastOrNull()
        var prev2: TrackEntity? = if (pinned.size >= 2) pinned[pinned.size - 2] else null

        while (remaining.isNotEmpty()) {
            val prevArtist1 = prev1?.let { artistByIdentity[it] }.orEmpty()
            val prevArtist2 = prev2?.let { artistByIdentity[it] }.orEmpty()
            val prevAlbum1 = prev1?.let { albumByIdentity[it] }.orEmpty()
            val prevAlbum2 = prev2?.let { albumByIdentity[it] }.orEmpty()
            val prevGenre1 = prev1?.let { genreByIdentity[it] }.orEmpty()
            val prevProfile1 = prev1?.let { profileOf(it) }

            var bestIdx = 0
            var bestScore = Double.NEGATIVE_INFINITY

            for (i in 0 until remaining.size) {
                val cand = remaining[i]
                var score = 0.0

                val candArtist = artistByIdentity[cand].orEmpty()
                val candAlbum = albumByIdentity[cand].orEmpty()
                val candGenre = genreByIdentity[cand].orEmpty()
                val candProfile = profileOf(cand)
                val sameArtistCount = if (candArtist.isNotEmpty()) (artistCounts[candArtist] ?: 0) else 0

                if (prevArtist1.isNotEmpty() && candArtist == prevArtist1) {
                    score -= 125.0
                } else {
                    if (prevArtist2.isNotEmpty() && candArtist == prevArtist2) {
                        score -= 14.0
                    }
                    // Gentle clumping avoidance capped at 3x so artist repetition never overrides sonic cohesion
                    if (sameArtistCount > 1) {
                        score += min(sameArtistCount - 1, 3) * 8.0
                    }
                }

                if (prevAlbum1.isNotEmpty() && candAlbum == prevAlbum1 && prevAlbum1 != "unknown album") {
                    score -= 22.0
                } else if (prevAlbum2.isNotEmpty() && candAlbum == prevAlbum2 && prevAlbum2 != "unknown album") {
                    score -= 6.0
                }

                if (prevProfile1 != null) {
                    // 1. Harmonic Camelot key transitions (stronger deterrence on tritone clashes)
                    val keyCompat = MusicalKeyInfo.harmonicCompatibility(prevProfile1.keyInfo, candProfile.keyInfo)
                    score += keyCompat * 1.15

                    // 2. Continuous log-octave BPM transition
                    val tempoScore = VibeAnalyzer.tempoCompatibility(prevProfile1.effectiveBpm, candProfile.effectiveBpm)
                    val tempoWeight = when {
                        prevProfile1.hasTaggedBpm && candProfile.hasTaggedBpm -> 1.04
                        prevProfile1.hasTaggedBpm || candProfile.hasTaggedBpm -> 0.65
                        else -> 0.42
                    }
                    score += tempoScore * tempoWeight

                    // 3. Psychoacoustic cohesion & anti-whiplash emotional continuity
                    val stepCohesion = VibeAnalyzer.cohesionScore(prevProfile1, candProfile)
                    score += stepCohesion * 34.0

                    val dEnergy = abs(prevProfile1.energy - candProfile.energy)
                    val dValence = abs(prevProfile1.valence - candProfile.valence)
                    val dAcoustic = abs(prevProfile1.acousticness - candProfile.acousticness)
                    if (dEnergy > 0.28f) score -= (dEnergy - 0.28f) * 28.0
                    if (dValence > 0.30f) score -= (dValence - 0.30f) * 24.0
                    if (dAcoustic > 0.35f) score -= (dAcoustic - 0.35f) * 20.0
                    if (prevProfile1.primaryVibe == candProfile.primaryVibe) {
                        score += 5.0
                    }
                }

                // Anchor tether prevents gradual "random walk" drift away from the original seed
                if (anchorSimByIdentity != null) {
                    score += (anchorSimByIdentity[cand] ?: 0.0) * 0.28
                }

                if (prevGenre1.isNotEmpty() && candGenre.isNotEmpty()) {
                    if (candGenre == prevGenre1) {
                        score += 7.0
                    } else if (candGenre.contains(prevGenre1) || prevGenre1.contains(candGenre)) {
                        score += 4.5
                    } else if (prevProfile1 != null && prevProfile1.genreFamily.isNotEmpty() &&
                        prevProfile1.genreFamily == candProfile.genreFamily
                    ) {
                        score += 4.0
                    }
                }

                if (prev1 != null && prev1.year > 1900 && cand.year > 1900) {
                    val yearDiff = abs(prev1.year - cand.year)
                    if (yearDiff <= 5) {
                        score += 2.5
                    } else if (yearDiff <= 12) {
                        score += 1.0
                    }
                }

                if (cand.isFavorite || cand.rating >= 4) score += 2.0
                if (cand.format.equals("FLAC", ignoreCase = true) || cand.format.equals("ALAC", ignoreCase = true) || cand.format.equals("WAV", ignoreCase = true)) {
                    score += 1.5
                }

                if (score > bestScore) {
                    bestScore = score
                    bestIdx = i
                }
            }

            val chosen = remaining.removeAt(bestIdx)
            val chosenArtist = artistByIdentity[chosen].orEmpty()
            if (chosenArtist.isNotEmpty()) {
                val left = (artistCounts[chosenArtist] ?: 1) - 1
                if (left <= 0) artistCounts.remove(chosenArtist) else artistCounts[chosenArtist] = left
            }
            result.add(chosen)
            prev2 = prev1
            prev1 = chosen
        }

        return result
    }

    private val SEED_RECENCY_WEIGHTS = doubleArrayOf(1.0, 0.50, 0.30, 0.18, 0.12)

    fun resolveRecentHeardSeeds(
        tracks: List<TrackEntity>,
        currentTrack: TrackEntity? = null,
        recentTrackIds: List<Long> = emptyList(),
        maxSeeds: Int = 5
    ): List<TrackEntity> {
        if (tracks.isEmpty() || maxSeeds <= 0) return emptyList()
        val playableById = HashMap<Long, TrackEntity>(tracks.size)
        for (t in tracks) {
            if (!WhiteNoiseEngine.isWhiteNoiseTrack(t)) {
                playableById[t.id] = t
            }
        }
        if (playableById.isEmpty()) return emptyList()

        val result = ArrayList<TrackEntity>(maxSeeds)
        val seenIds = HashSet<Long>(maxSeeds * 2)
        fun addIfEligible(t: TrackEntity?) {
            if (t == null || result.size >= maxSeeds) return
            if (WhiteNoiseEngine.isWhiteNoiseTrack(t)) return
            val resolved = playableById[t.id] ?: return
            if (seenIds.add(resolved.id)) {
                result.add(resolved)
            }
        }

        addIfEligible(currentTrack)
        for (id in recentTrackIds) {
            if (result.size >= maxSeeds) break
            addIfEligible(playableById[id])
        }
        if (result.size < maxSeeds) {
            playableById.values
                .asSequence()
                .filter { it.lastPlayedAt > 0L && it.id !in seenIds }
                .sortedByDescending { it.lastPlayedAt }
                .take(maxSeeds - result.size)
                .forEach { addIfEligible(it) }
        }
        return result
    }

    private fun prepareSeedContext(
        tracks: List<TrackEntity>,
        seedTrack: TrackEntity?,
        recentSeeds: List<TrackEntity>
    ): List<Triple<TrackEntity, TrackVibeProfile, Set<String>>> {
        val combined = ArrayList<TrackEntity>(5)
        val seenIds = HashSet<Long>(8)
        if (seedTrack != null && !WhiteNoiseEngine.isWhiteNoiseTrack(seedTrack)) {
            if (seenIds.add(seedTrack.id)) combined.add(seedTrack)
        }
        for (t in recentSeeds) {
            if (combined.size >= 5) break
            if (!WhiteNoiseEngine.isWhiteNoiseTrack(t) && seenIds.add(t.id)) {
                combined.add(t)
            }
        }
        val resolved = if (combined.isNotEmpty()) combined else resolveRecentHeardSeeds(tracks)
        if (resolved.isEmpty()) return emptyList()

        val primaryProfile = VibeAnalyzer.analyze(resolved[0])
        val out = ArrayList<Triple<TrackEntity, TrackVibeProfile, Set<String>>>(resolved.size)
        for (idx in resolved.indices) {
            val s = resolved[idx]
            val sp = if (idx == 0) primaryProfile else VibeAnalyzer.analyze(s)
            // Coherence gate: exclude older recent seeds that starkly contradict the active seed track
            if (idx > 0 && VibeAnalyzer.cohesionScore(primaryProfile, sp) < 0.42f) {
                continue
            }
            val sa = primaryArtistKey(s).let { if (it.isEmpty()) emptySet() else setOf(it) }
            out.add(Triple(s, sp, sa))
        }
        return out
    }

    fun recentSeedsAffinity(
        candidate: TrackEntity,
        candidateProfile: TrackVibeProfile,
        seedContext: List<Triple<TrackEntity, TrackVibeProfile, Set<String>>>
    ): Double {
        if (seedContext.isEmpty()) return 0.0
        val candArtist = primaryArtistKey(candidate)
        val candArtists = if (candArtist.isEmpty()) emptySet() else setOf(candArtist)
        var weightedSum = 0.0
        var totalWeight = 0.0
        for (idx in 0 until seedContext.size) {
            val (seed, seedProfile, seedArtists) = seedContext[idx]
            val w = SEED_RECENCY_WEIGHTS.getOrElse(idx) { 0.12 }
            val sim = if (seed.id == candidate.id) {
                100.0
            } else {
                VibeAnalyzer.similarityScore(
                    seed = seed,
                    candidate = candidate,
                    seedProfile = seedProfile,
                    candProfile = candidateProfile,
                    seedArtists = seedArtists,
                    candArtists = candArtists
                )
            }
            weightedSum += sim * w
            totalWeight += w
        }
        return if (totalWeight > 0.0) weightedSum / totalWeight else 0.0
    }

    fun sortByRecentHeardSeeds(
        tracks: List<TrackEntity>,
        recentSeeds: List<TrackEntity>
    ): List<TrackEntity> {
        if (tracks.size <= 1) return tracks
        val seedContext = prepareSeedContext(tracks, seedTrack = null, recentSeeds = recentSeeds)
        if (seedContext.isEmpty()) return tracks
        return tracks
            .map { t ->
                val p = VibeAnalyzer.analyze(t)
                t to recentSeedsAffinity(t, p, seedContext)
            }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    private data class DiversityCandidate<T>(
        val item: T,
        val baseScore: Double,
        val albumKey: String,
        val artistKey: String
    )

    private fun normalizeAlbumKey(track: TrackEntity): String {
        val k = fastLowerTrim(track.album)
        return if (k == "unknown album") "" else k
    }

    private fun harmonicEvidenceScore(seed: TrackVibeProfile, cand: TrackVibeProfile): Double {
        var bonus = 0.0
        if (seed.keyInfo != null && cand.keyInfo != null) {
            val compat = MusicalKeyInfo.harmonicCompatibility(seed.keyInfo, cand.keyInfo)
            if (compat >= 16.0) bonus += 6.0
        } else if (seed.keyInfo != null && cand.keyInfo == null && !cand.hasTaggedBpm) {
            bonus -= 6.0
        }
        if (seed.hasTaggedBpm && cand.hasTaggedBpm) {
            bonus += 3.5
        }
        return bonus
    }

    /**
     * Progressive album & artist saturation reranking so one album or artist cannot flood
     * harmonic recommendations when equally harmonious tracks exist across the library.
     */
    private fun <T> selectDiverseTopCandidates(
        candidates: List<DiversityCandidate<T>>,
        limit: Int,
        seedAlbumKey: String = "",
        albumRepeatPenalty: Double = 14.0,
        seedAlbumPenalty: Double = 12.0,
        artistRepeatPenalty: Double = 7.0
    ): List<T> {
        val cap = limit.coerceAtLeast(0)
        if (cap == 0 || candidates.isEmpty()) return emptyList()
        val poolLimit = min(candidates.size, max(cap * 5, 220))
        val pool = candidates.sortedByDescending { it.baseScore }.take(poolLimit).toMutableList()
        val picked = ArrayList<T>(min(cap, pool.size))
        val albumCounts = HashMap<String, Int>(min(cap, 64))
        val artistCounts = HashMap<String, Int>(min(cap, 64))

        while (picked.size < cap && pool.isNotEmpty()) {
            var bestIdx = 0
            var bestAdj = Double.NEGATIVE_INFINITY
            for (i in 0 until pool.size) {
                val c = pool[i]
                var adj = c.baseScore
                if (c.albumKey.isNotEmpty()) {
                    if (seedAlbumKey.isNotEmpty() && c.albumKey == seedAlbumKey) {
                        adj -= seedAlbumPenalty
                    }
                    val aCount = albumCounts[c.albumKey] ?: 0
                    if (aCount > 0) adj -= aCount * albumRepeatPenalty
                }
                if (c.artistKey.isNotEmpty()) {
                    val artCount = artistCounts[c.artistKey] ?: 0
                    if (artCount > 0) adj -= artCount * artistRepeatPenalty
                }
                if (adj > bestAdj) {
                    bestAdj = adj
                    bestIdx = i
                }
            }
            val lastIdx = pool.lastIndex
            val chosen = pool[bestIdx]
            if (bestIdx != lastIdx) {
                pool[bestIdx] = pool[lastIdx]
            }
            pool.removeAt(lastIdx)
            if (chosen.albumKey.isNotEmpty()) {
                albumCounts[chosen.albumKey] = (albumCounts[chosen.albumKey] ?: 0) + 1
            }
            if (chosen.artistKey.isNotEmpty()) {
                artistCounts[chosen.artistKey] = (artistCounts[chosen.artistKey] ?: 0) + 1
            }
            picked.add(chosen.item)
        }
        return picked
    }

    /**
     * Sorts Harmony Search results by holistic harmonic & psychoacoustic similarity to [seedTrack]
     * with cross-album diversity saturation so same-album tracks don't crowd out library gems,
     * then smooths DJ transition flow while tethering to the seed.
     */
    fun rankForHarmonicSeed(
        tracks: List<TrackEntity>,
        seedTrack: TrackEntity,
        applyDjFlow: Boolean = true
    ): List<TrackEntity> {
        if (tracks.size <= 1) return tracks
        val seedProfile = VibeAnalyzer.analyze(seedTrack)
        val seedArtists = normalizeArtistKeys(seedTrack, splitEnabled = true)
        val seedAlbumKey = normalizeAlbumKey(seedTrack)
        val hasSeedInList = tracks.any { it.id == seedTrack.id }

        val candPool = tracks
            .asSequence()
            .filter { it.id != seedTrack.id }
            .map { cand ->
                val cp = VibeAnalyzer.analyze(cand)
                val ca = normalizeArtistKeys(cand, splitEnabled = true)
                val rawSim = VibeAnalyzer.similarityScore(
                    seed = seedTrack,
                    candidate = cand,
                    seedProfile = seedProfile,
                    candProfile = cp,
                    seedArtists = seedArtists,
                    candArtists = ca
                ) + harmonicEvidenceScore(seedProfile, cp)
                DiversityCandidate(
                    item = cand,
                    baseScore = rawSim,
                    albumKey = normalizeAlbumKey(cand),
                    artistKey = ca.firstOrNull().orEmpty()
                )
            }
            .toList()

        val rankedOthers = selectDiverseTopCandidates(
            candidates = candPool,
            limit = candPool.size,
            seedAlbumKey = seedAlbumKey
        )

        val combined = if (hasSeedInList) listOf(seedTrack) + rankedOthers else rankedOthers
        return if (applyDjFlow && combined.size > 2) {
            organizeMagicDjFlow(combined, currentIndex = 0, seedAnchor = seedTrack)
        } else {
            combined
        }
    }

    private fun gaussTarget(value: Double, center: Double, sigma: Double): Double {
        val d = value - center
        return exp(-(d * d) / (2.0 * sigma * sigma))
    }

    private fun computePresetScoreOnly(
        preset: QuickVibePreset,
        t: TrackEntity,
        p: TrackVibeProfile,
        seedAffinity: Double,
        anchorProfile: TrackVibeProfile?
    ): Double {
        return when (preset) {
            QuickVibePreset.HARMONIC_MATCH -> seedAffinity
            QuickVibePreset.LATE_NIGHT -> {
                var score = (p.nocturnal * 48.0) +
                    (gaussTarget(p.energy.toDouble(), 0.26, 0.22) * 32.0) +
                    (gaussTarget(p.valence.toDouble(), 0.38, 0.24) * 16.0) +
                    (p.acousticness * 10.0)
                if (p.primaryVibe == VibeCategory.NOCTURNAL_CHILL || p.primaryVibe == VibeCategory.MELANCHOLIC_SOUL) {
                    score += 14.0
                }
                if (p.keyInfo?.isMinor == true) score += 14.0
                if (p.effectiveBpm > 0) {
                    score += when {
                        p.effectiveBpm in 45..102 -> if (p.hasTaggedBpm) 22.0 else 11.0
                        p.effectiveBpm > 130 -> -26.0
                        else -> -4.0
                    }
                }
                if (t.durationMs >= 210_000L) score += 4.0
                if (t.isFavorite) score += 4.0
                if (anchorProfile == null || VibeAnalyzer.cohesionScore(anchorProfile, p) >= 0.55f) {
                    score += seedAffinity * 0.22
                }
                score
            }
            QuickVibePreset.HIGH_ENERGY -> {
                var score = (p.energy * 58.0) +
                    (p.groove * 26.0) +
                    ((1f - p.acousticness) * 12.0) +
                    ((1f - p.nocturnal) * 10.0)
                if (p.primaryVibe == VibeCategory.HIGH_ENERGY) score += 16.0
                if (p.effectiveBpm >= 118) {
                    score += if (p.hasTaggedBpm) 24.0 else 12.0
                } else if (p.effectiveBpm in 1..86 && p.energy < 0.65f) {
                    score -= 24.0
                }
                if (t.playCount > 0 && t.skipCount == 0) score += 4.0
                if (anchorProfile == null || VibeAnalyzer.cohesionScore(anchorProfile, p) >= 0.55f) {
                    score += seedAffinity * 0.22
                }
                score
            }
            QuickVibePreset.FEEL_GOOD -> {
                var score = (p.valence * 54.0) +
                    (p.groove * 30.0) +
                    (gaussTarget(p.energy.toDouble(), 0.68, 0.24) * 18.0)
                if (p.primaryVibe == VibeCategory.FEEL_GOOD) score += 16.0
                if (p.keyInfo != null && !p.keyInfo.isMinor) score += 16.0
                else if (p.keyInfo?.isMinor == true && p.valence < 0.50f) score -= 12.0
                if (p.effectiveBpm in 96..132) {
                    score += if (p.hasTaggedBpm) 16.0 else 8.0
                }
                if (t.isFavorite || t.rating >= 4) score += 4.0
                if (anchorProfile == null || VibeAnalyzer.cohesionScore(anchorProfile, p) >= 0.55f) {
                    score += seedAffinity * 0.22
                }
                score
            }
            QuickVibePreset.MOODY_SOUL -> {
                var score = ((1f - p.valence) * 50.0) +
                    (p.nocturnal * 28.0) +
                    (gaussTarget(p.energy.toDouble(), 0.42, 0.24) * 16.0)
                if (p.primaryVibe == VibeCategory.MELANCHOLIC_SOUL) score += 20.0
                if (p.keyInfo?.isMinor == true) score += 18.0
                if (p.genreFamily == "rnb_soul" || p.genreFamily == "shoegaze_post" ||
                    p.genreFamily == "indie_alt" || p.genreFamily == "jazz_blues"
                ) score += 12.0
                if (t.isFavorite || t.rating >= 4) score += 4.0
                if (anchorProfile == null || VibeAnalyzer.cohesionScore(anchorProfile, p) >= 0.55f) {
                    score += seedAffinity * 0.22
                }
                score
            }
            QuickVibePreset.CLUB_GROOVE -> {
                var score = (p.groove * 58.0) + (p.energy * 30.0) + ((1f - p.acousticness) * 14.0)
                if (p.effectiveBpm in 114..136) score += if (p.hasTaggedBpm) 24.0 else 12.0
                if (p.genreFamily == "house_disco" || p.genreFamily == "electronic" ||
                    p.genreFamily == "hard_electronic" || p.genreFamily == "hiphop_groove" || p.genreFamily == "pop"
                ) {
                    score += 16.0
                }
                if (anchorProfile == null || VibeAnalyzer.cohesionScore(anchorProfile, p) >= 0.55f) {
                    score += seedAffinity * 0.22
                }
                score
            }
            QuickVibePreset.DEEP_FOCUS -> {
                val steadyEnergyScore = gaussTarget(p.energy.toDouble(), 0.34, 0.20)
                var score = (p.acousticness * 46.0) + (steadyEnergyScore * 32.0) + (p.nocturnal * 14.0)
                if (p.primaryVibe == VibeCategory.DEEP_FOCUS) score += 18.0
                if (p.genreFamily == "ambient_lofi" || p.genreFamily == "classical_score" ||
                    p.genreFamily == "acoustic_folk" || p.genreFamily == "jazz_blues"
                ) score += 16.0
                if (p.effectiveBpm in 64..112) score += 12.0
                if (p.energy > 0.78f) score -= 28.0
                if (anchorProfile == null || VibeAnalyzer.cohesionScore(anchorProfile, p) >= 0.55f) {
                    score += seedAffinity * 0.20
                }
                score
            }
            QuickVibePreset.ACOUSTIC_UNPLUGGED -> {
                var score = (p.acousticness * 72.0) + ((1f - p.energy) * 14.0) + (p.valence * 10.0)
                if (p.genreFamily == "acoustic_folk" || p.genreFamily == "jazz_blues" ||
                    p.genreFamily == "classical_score" || p.genreFamily == "rnb_soul"
                ) {
                    score += 20.0
                }
                if (p.effectiveBpm in 62..116) score += 8.0
                if (anchorProfile == null || VibeAnalyzer.cohesionScore(anchorProfile, p) >= 0.55f) {
                    score += seedAffinity * 0.20
                }
                score
            }
            QuickVibePreset.MORNING_WARMUP -> {
                val midEnergy = gaussTarget(p.energy.toDouble(), 0.62, 0.20)
                var score = (p.valence * 44.0) + (midEnergy * 34.0) + (p.groove * 22.0)
                if (p.keyInfo != null && !p.keyInfo.isMinor) score += 14.0
                if (p.effectiveBpm in 94..126) score += 14.0
                if (anchorProfile == null || VibeAnalyzer.cohesionScore(anchorProfile, p) >= 0.55f) {
                    score += seedAffinity * 0.20
                }
                score
            }
            QuickVibePreset.THROWBACK_CLASSICS -> {
                var score = when {
                    t.year in 1950..1999 -> 64.0
                    t.year in 2000..2012 -> 46.0
                    t.year in 2013..2018 -> 22.0
                    else -> 4.0
                }
                if (t.isFavorite || t.rating >= 4) score += 14.0
                score + (t.playCount.coerceAtMost(15) * 1.5) + seedAffinity * 0.28
            }
            QuickVibePreset.HI_RES_AUDIOPHILE -> {
                var score = 0.0
                if (t.format.equals("FLAC", ignoreCase = true) ||
                    t.format.equals("ALAC", ignoreCase = true) ||
                    t.format.equals("WAV", ignoreCase = true) ||
                    t.format.equals("AIFF", ignoreCase = true) ||
                    t.format.equals("APE", ignoreCase = true) ||
                    t.format.equals("DSD", ignoreCase = true)
                ) score += 60.0
                if (t.bitDepth >= 24) score += 25.0
                if (t.sampleRateHz >= 48_000) score += 15.0
                score + (t.bitrateKbps / 320.0).coerceIn(0.0, 4.0) * 8.0 + seedAffinity * 0.25
            }
            QuickVibePreset.HIDDEN_GEMS -> {
                val base = (100.0 - t.playCount.coerceAtMost(20) * 4.0 - t.skipCount * 3.0 + t.rating * 5.0)
                    .coerceAtLeast(10.0)
                base + seedAffinity * 0.28
            }
            QuickVibePreset.ROULETTE -> seedAffinity * 0.30
        }
    }

    private fun computePresetRawScoreAndReason(
        preset: QuickVibePreset,
        t: TrackEntity,
        p: TrackVibeProfile,
        seedAffinity: Double,
        anchorProfile: TrackVibeProfile?
    ): Pair<Double, String> {
        return when (preset) {
            QuickVibePreset.HARMONIC_MATCH -> {
                val anchor = anchorProfile ?: p
                val trans = describeTransition(anchor, p)
                val reason = buildString {
                    append(trans.label.ifBlank { p.primaryVibe.shortLabel })
                    val pct = (VibeAnalyzer.cohesionScore(anchor, p) * 100f).roundToInt()
                    append(" • $pct% match")
                }
                seedAffinity to reason
            }

            QuickVibePreset.LATE_NIGHT -> {
                val vibeFit = (p.nocturnal * 48.0) +
                    (gaussTarget(p.energy.toDouble(), 0.26, 0.22) * 32.0) +
                    (gaussTarget(p.valence.toDouble(), 0.38, 0.24) * 16.0) +
                    (p.acousticness * 10.0)
                var score = vibeFit
                if (p.primaryVibe == VibeCategory.NOCTURNAL_CHILL || p.primaryVibe == VibeCategory.MELANCHOLIC_SOUL) {
                    score += 14.0
                }
                if (p.keyInfo?.isMinor == true) score += 14.0
                if (p.effectiveBpm > 0) {
                    score += when {
                        p.effectiveBpm in 45..102 -> if (p.hasTaggedBpm) 22.0 else 11.0
                        p.effectiveBpm > 130 -> -26.0
                        else -> -4.0
                    }
                }
                if (t.durationMs >= 210_000L) score += 4.0
                if (t.isFavorite) score += 4.0
                // Gently blend coherent seed context without overriding night mood
                if (anchorProfile == null || VibeAnalyzer.cohesionScore(anchorProfile, p) >= 0.55f) {
                    score += seedAffinity * 0.22
                }
                val reason = buildString {
                    append("Night ${(p.nocturnal * 100).toInt()}%")
                    if (p.keyInfo?.isMinor == true) append(" • ${p.keyInfo.standardLabel}")
                    if (p.effectiveBpm > 0) append(" • ${p.effectiveBpm} BPM")
                }
                score to reason
            }

            QuickVibePreset.HIGH_ENERGY -> {
                var score = (p.energy * 58.0) +
                    (p.groove * 26.0) +
                    ((1f - p.acousticness) * 12.0) +
                    ((1f - p.nocturnal) * 10.0)
                if (p.primaryVibe == VibeCategory.HIGH_ENERGY) score += 16.0
                if (p.effectiveBpm >= 118) {
                    score += if (p.hasTaggedBpm) 24.0 else 12.0
                } else if (p.effectiveBpm in 1..86 && p.energy < 0.65f) {
                    score -= 24.0
                }
                if (t.playCount > 0 && t.skipCount == 0) score += 4.0
                if (anchorProfile == null || VibeAnalyzer.cohesionScore(anchorProfile, p) >= 0.55f) {
                    score += seedAffinity * 0.22
                }
                val reason = buildString {
                    append("Energy ${(p.energy * 100).toInt()}%")
                    append(" • Groove ${(p.groove * 100).toInt()}%")
                    if (p.effectiveBpm > 0) append(" • ${p.effectiveBpm} BPM")
                }
                score to reason
            }

            QuickVibePreset.FEEL_GOOD -> {
                var score = (p.valence * 54.0) +
                    (p.groove * 30.0) +
                    (gaussTarget(p.energy.toDouble(), 0.68, 0.24) * 18.0)
                if (p.primaryVibe == VibeCategory.FEEL_GOOD) score += 16.0
                if (p.keyInfo != null && !p.keyInfo.isMinor) score += 16.0
                else if (p.keyInfo?.isMinor == true && p.valence < 0.50f) score -= 12.0
                if (p.effectiveBpm in 96..132) {
                    score += if (p.hasTaggedBpm) 16.0 else 8.0
                }
                if (t.isFavorite || t.rating >= 4) score += 4.0
                if (anchorProfile == null || VibeAnalyzer.cohesionScore(anchorProfile, p) >= 0.55f) {
                    score += seedAffinity * 0.22
                }
                val reason = buildString {
                    append("Mood ${(p.valence * 100).toInt()}%")
                    append(" • Groove ${(p.groove * 100).toInt()}%")
                    p.keyInfo?.let { append(" • ${it.standardLabel}") }
                }
                score to reason
            }

            QuickVibePreset.MOODY_SOUL -> {
                var score = ((1f - p.valence) * 50.0) +
                    (p.nocturnal * 28.0) +
                    (gaussTarget(p.energy.toDouble(), 0.42, 0.24) * 16.0)
                if (p.primaryVibe == VibeCategory.MELANCHOLIC_SOUL) score += 20.0
                if (p.keyInfo?.isMinor == true) score += 18.0
                if (p.genreFamily in setOf("rnb_soul", "shoegaze_post", "indie_alt", "jazz_blues")) score += 12.0
                if (t.isFavorite || t.rating >= 4) score += 4.0
                if (anchorProfile == null || VibeAnalyzer.cohesionScore(anchorProfile, p) >= 0.55f) {
                    score += seedAffinity * 0.22
                }
                val reason = buildString {
                    append(p.primaryVibe.shortLabel)
                    p.keyInfo?.let { append(" • ${it.standardLabel}") }
                    if (p.effectiveBpm > 0) append(" • ${p.effectiveBpm} BPM")
                }
                score to reason
            }

            QuickVibePreset.CLUB_GROOVE -> {
                var score = (p.groove * 58.0) + (p.energy * 30.0) + ((1f - p.acousticness) * 14.0)
                if (p.effectiveBpm in 114..136) score += if (p.hasTaggedBpm) 24.0 else 12.0
                if (p.genreFamily in setOf("house_disco", "electronic", "hard_electronic", "hiphop_groove", "pop")) {
                    score += 16.0
                }
                if (anchorProfile == null || VibeAnalyzer.cohesionScore(anchorProfile, p) >= 0.55f) {
                    score += seedAffinity * 0.22
                }
                val reason = buildString {
                    append("Groove ${(p.groove * 100).toInt()}%")
                    if (p.effectiveBpm > 0) append(" • ${p.effectiveBpm} BPM")
                    p.keyInfo?.let { append(" • ${it.camelotCode}") }
                }
                score to reason
            }

            QuickVibePreset.DEEP_FOCUS -> {
                val steadyEnergyScore = gaussTarget(p.energy.toDouble(), 0.34, 0.20)
                var score = (p.acousticness * 46.0) + (steadyEnergyScore * 32.0) + (p.nocturnal * 14.0)
                if (p.primaryVibe == VibeCategory.DEEP_FOCUS) score += 18.0
                if (p.genreFamily in setOf("ambient_lofi", "classical_score", "acoustic_folk", "jazz_blues")) score += 16.0
                if (p.effectiveBpm in 64..112) score += 12.0
                if (p.energy > 0.78f) score -= 28.0
                if (anchorProfile == null || VibeAnalyzer.cohesionScore(anchorProfile, p) >= 0.55f) {
                    score += seedAffinity * 0.20
                }
                val reason = buildString {
                    append("Acoustic ${(p.acousticness * 100).toInt()}%")
                    if (p.effectiveBpm > 0) append(" • ${p.effectiveBpm} BPM")
                }
                score to reason
            }

            QuickVibePreset.ACOUSTIC_UNPLUGGED -> {
                var score = (p.acousticness * 72.0) + ((1f - p.energy) * 14.0) + (p.valence * 10.0)
                if (p.genreFamily in setOf("acoustic_folk", "jazz_blues", "classical_score", "rnb_soul")) {
                    score += 20.0
                }
                if (p.effectiveBpm in 62..116) score += 8.0
                if (anchorProfile == null || VibeAnalyzer.cohesionScore(anchorProfile, p) >= 0.55f) {
                    score += seedAffinity * 0.20
                }
                val reason = buildString {
                    append("Acoustic ${(p.acousticness * 100).toInt()}%")
                    p.keyInfo?.let { append(" • ${it.standardLabel}") }
                    if (p.effectiveBpm > 0) append(" • ${p.effectiveBpm} BPM")
                }
                score to reason
            }

            QuickVibePreset.MORNING_WARMUP -> {
                val midEnergy = gaussTarget(p.energy.toDouble(), 0.62, 0.20)
                var score = (p.valence * 44.0) + (midEnergy * 34.0) + (p.groove * 22.0)
                if (p.keyInfo != null && !p.keyInfo.isMinor) score += 14.0
                if (p.effectiveBpm in 94..126) score += 14.0
                if (anchorProfile == null || VibeAnalyzer.cohesionScore(anchorProfile, p) >= 0.55f) {
                    score += seedAffinity * 0.20
                }
                val reason = buildString {
                    append("Mood ${(p.valence * 100).toInt()}%")
                    if (p.effectiveBpm > 0) append(" • ${p.effectiveBpm} BPM")
                    p.keyInfo?.let { append(" • ${it.standardLabel}") }
                }
                score to reason
            }

            QuickVibePreset.THROWBACK_CLASSICS -> {
                var score = when {
                    t.year in 1950..1999 -> 64.0
                    t.year in 2000..2012 -> 46.0
                    t.year in 2013..2018 -> 22.0
                    else -> 4.0
                }
                if (t.isFavorite || t.rating >= 4) score += 14.0
                score += (t.playCount.coerceAtMost(15) * 1.5)
                score += seedAffinity * 0.28
                val reason = buildString {
                    if (t.year > 1900) append("${t.year} • ")
                    append(p.primaryVibe.shortLabel)
                }
                score to reason
            }

            QuickVibePreset.HI_RES_AUDIOPHILE -> {
                var score = 0.0
                if (t.format.uppercase() in LOSSLESS_FORMATS) score += 60.0
                if (t.bitDepth >= 24) score += 25.0
                if (t.sampleRateHz >= 48_000) score += 15.0
                score += (t.bitrateKbps / 320.0).coerceIn(0.0, 4.0) * 8.0
                score += seedAffinity * 0.25
                val reason = buildList {
                    if (t.format.isNotBlank()) add(t.format.uppercase())
                    if (t.bitDepth > 0) add("${t.bitDepth}-bit")
                    if (t.sampleRateHz > 0) add("${t.sampleRateHz / 1000}kHz")
                }.joinToString(" • ").ifBlank { p.primaryVibe.shortLabel }
                score to reason
            }

            QuickVibePreset.HIDDEN_GEMS -> {
                val base = (100.0 - t.playCount.coerceAtMost(20) * 4.0 - t.skipCount * 3.0 + t.rating * 5.0)
                    .coerceAtLeast(10.0)
                val score = base + seedAffinity * 0.28
                val reason = "${t.playCount} plays • ${p.primaryVibe.shortLabel}"
                score to reason
            }

            QuickVibePreset.ROULETTE -> {
                val score = seedAffinity * 0.30
                score to p.compactSummary()
            }
        }
    }

    fun buildQuickVibeQueue(
        preset: QuickVibePreset,
        tracks: List<TrackEntity>,
        seedTrack: TrackEntity? = null,
        limit: Int = 35,
        random: Random = Random.Default,
        recentSeeds: List<TrackEntity> = emptyList()
    ): List<TrackEntity> {
        if (tracks.isEmpty()) return emptyList()
        val targetCount = limit.coerceAtLeast(1)
        val poolCount = (targetCount + (targetCount / 3)).coerceAtLeast(targetCount)
        val seedContext = prepareSeedContext(tracks, seedTrack, recentSeeds)

        val candidates: List<TrackEntity> = when (preset) {
            QuickVibePreset.HARMONIC_MATCH -> {
                val effectiveContext = if (seedContext.isNotEmpty()) {
                    seedContext
                } else {
                    val fallback = tracks.maxByOrNull { t ->
                        val p = VibeAnalyzer.analyze(t)
                        (if (p.keyInfo != null) 4 else 0) +
                            (if (p.hasTaggedBpm) 3 else 0) +
                            (if (t.isFavorite) 2 else 0) +
                            t.playCount.coerceAtMost(5)
                    } ?: tracks.first()
                    val fp = VibeAnalyzer.analyze(fallback)
                    val fa = primaryArtistKey(fallback).let { if (it.isEmpty()) emptySet() else setOf(it) }
                    listOf(Triple(fallback, fp, fa))
                }
                val anchor = effectiveContext.first().first
                val anchorProfile = effectiveContext.first().second
                val anchorAlbum = normalizeAlbumKey(anchor)
                val candPool = tracks
                    .asSequence()
                    .filter { it.id != anchor.id || tracks.size == 1 }
                    .map { cand ->
                        val candProfile = VibeAnalyzer.analyze(cand)
                        val s = recentSeedsAffinity(cand, candProfile, effectiveContext) +
                            harmonicEvidenceScore(anchorProfile, candProfile) +
                            random.nextDouble(0.0, 0.8)
                        DiversityCandidate(
                            item = cand,
                            baseScore = s,
                            albumKey = normalizeAlbumKey(cand),
                            artistKey = primaryArtistKey(cand)
                        )
                    }
                    .toList()
                val ranked = selectDiverseTopCandidates(
                    candidates = candPool,
                    limit = (targetCount - 1).coerceAtLeast(0),
                    seedAlbumKey = anchorAlbum
                )
                if (anchor in tracks) listOf(anchor) + ranked else ranked
            }

            QuickVibePreset.HIDDEN_GEMS -> {
                val lowPlayPool = tracks
                    .sortedWith(
                        compareBy<TrackEntity> { it.playCount }
                            .thenBy { it.skipCount }
                            .thenByDescending { it.rating }
                    )
                    .take(poolCount)
                if (seedContext.isNotEmpty()) {
                    lowPlayPool
                        .map { t ->
                            val p = VibeAnalyzer.analyze(t)
                            val score = (100.0 - t.playCount.coerceAtMost(20) * 4.0 + t.rating * 5.0) +
                                recentSeedsAffinity(t, p, seedContext) * 0.28 +
                                random.nextDouble(0.0, 2.0)
                            t to score
                        }
                        .sortedByDescending { it.second }
                        .map { it.first }
                } else {
                    lowPlayPool.shuffled(random)
                }
            }

            QuickVibePreset.ROULETTE -> {
                if (seedContext.isNotEmpty()) {
                    tracks.map { t ->
                        val p = VibeAnalyzer.analyze(t)
                        t to (recentSeedsAffinity(t, p, seedContext) * 0.30 + random.nextDouble(0.0, 42.0))
                    }.sortedByDescending { it.second }.map { it.first }
                } else {
                    tracks.shuffled(random)
                }
            }

            else -> {
                val anchorProfile = seedContext.firstOrNull()?.second
                tracks.map { t ->
                    val p = VibeAnalyzer.analyze(t)
                    val aff = if (seedContext.isEmpty()) 0.0 else recentSeedsAffinity(t, p, seedContext)
                    val base = computePresetRawScoreAndReason(preset, t, p, aff, anchorProfile).first
                    t to (base + random.nextDouble(0.0, 1.25))
                }.sortedByDescending { it.second }.take(targetCount).map { it.first }
            }
        }

        val capped = candidates.take(targetCount)
        val anchorForFlow = if (preset == QuickVibePreset.HARMONIC_MATCH) {
            capped.firstOrNull() ?: seedTrack
        } else null
        return if (capped.size > 2) organizeMagicDjFlow(capped, currentIndex = 0, seedAnchor = anchorForFlow) else capped
    }

    internal fun primaryArtistKey(track: TrackEntity): String {
        val src = track.artist.ifBlank { track.albumArtist }
        val len = src.length
        if (len == 0) return ""
        var start = 0
        while (start < len && src[start] <= ' ') start++
        if (start == len) return ""
        var end = len
        while (end > start && src[end - 1] <= ' ') end--
        if (end - start == 14 && src.regionMatches(start, "unknown artist", 0, 14, ignoreCase = true)) {
            return ""
        }

        var cut = end
        var i = start
        while (i < cut) {
            val ch = src[i]
            if (ch == ',' || ch == '&' || ch == ';') {
                cut = i
                break
            }
            if (ch == 'f' || ch == 'F') {
                if (i + 5 <= cut && src.regionMatches(i, "feat.", 0, 5, ignoreCase = true)) {
                    cut = i; break
                }
                if (i + 3 <= cut && src.regionMatches(i, "ft.", 0, 3, ignoreCase = true)) {
                    cut = i; break
                }
                if (i + 9 <= cut && src.regionMatches(i, "featuring", 0, 9, ignoreCase = true)) {
                    cut = i; break
                }
            }
            if (ch == ' ' && i + 2 < cut && (src[i + 1] == 'x' || src[i + 1] == 'X') && src[i + 2] == ' ') {
                cut = i
                break
            }
            i++
        }
        while (cut > start && src[cut - 1] <= ' ') cut--
        if (start >= cut) return ""
        return src.substring(start, cut).lowercase(Locale.ROOT)
    }

    private fun fitsHomeVibeShelf(
        preset: QuickVibePreset,
        t: TrackEntity,
        p: TrackVibeProfile
    ): Boolean = when (preset) {
        QuickVibePreset.HARMONIC_MATCH -> true
        QuickVibePreset.LATE_NIGHT -> p.nocturnal >= 0.48f && p.energy <= 0.66f
        QuickVibePreset.HIGH_ENERGY -> p.energy >= 0.56f && (p.effectiveBpm == 0 || p.effectiveBpm >= 100)
        QuickVibePreset.FEEL_GOOD -> p.valence >= 0.48f && p.groove >= 0.46f
        QuickVibePreset.MOODY_SOUL -> p.valence <= 0.56f &&
            (p.primaryVibe == VibeCategory.MELANCHOLIC_SOUL || p.keyInfo?.isMinor == true || p.nocturnal >= 0.48f)
        QuickVibePreset.CLUB_GROOVE -> p.groove >= 0.55f && p.energy >= 0.50f
        QuickVibePreset.DEEP_FOCUS -> p.energy <= 0.62f && (
            p.acousticness >= 0.36f ||
                p.primaryVibe == VibeCategory.DEEP_FOCUS ||
                p.genreFamily in setOf("ambient_lofi", "classical_score", "acoustic_folk", "jazz_blues")
            )
        QuickVibePreset.ACOUSTIC_UNPLUGGED -> p.acousticness >= 0.44f ||
            p.genreFamily in setOf("acoustic_folk", "jazz_blues", "classical_score", "rnb_soul")
        QuickVibePreset.MORNING_WARMUP -> p.valence >= 0.46f && p.energy in 0.38f..0.84f
        QuickVibePreset.THROWBACK_CLASSICS -> t.year in 1920..2017
        QuickVibePreset.HI_RES_AUDIOPHILE -> {
            val fmt = t.format.uppercase(Locale.ROOT)
            fmt in LOSSLESS_FORMATS || t.bitDepth >= 24 || t.sampleRateHz >= 48_000 || t.bitrateKbps >= 320
        }
        QuickVibePreset.HIDDEN_GEMS -> t.playCount <= 5
        QuickVibePreset.ROULETTE -> true
    }

    /**
     * Computes all 12 home vibe shelves in a single pass over [tracks], analyzing
     * each track's Vibe profile & recent-seed affinity only once instead of 12x.
     * Omits any shelf whose genuinely fitting track count is below [minTracks].
     */
    fun scoreAllHomeVibeShelves(
        tracks: List<TrackEntity>,
        seedTrack: TrackEntity? = null,
        recentSeeds: List<TrackEntity> = emptyList(),
        limit: Int = 15,
        minTracks: Int = 1
    ): Map<QuickVibePreset, List<TrackEntity>> {
        if (tracks.isEmpty()) return emptyMap()
        val minRequired = minTracks.coerceAtLeast(1)
        val cap = limit.coerceAtLeast(minRequired)
        val seedContext = prepareSeedContext(tracks, seedTrack, recentSeeds)
        val anchorProfile = seedContext.firstOrNull()?.second

        val n = tracks.size
        val profiles = ArrayList<TrackVibeProfile>(n)
        val affinities = DoubleArray(n)
        for (i in 0 until n) {
            val t = tracks[i]
            val p = VibeAnalyzer.analyze(t)
            profiles.add(p)
            affinities[i] = if (seedContext.isEmpty()) 0.0 else recentSeedsAffinity(t, p, seedContext)
        }

        val presets = QuickVibePreset.entries.filter { it != QuickVibePreset.HARMONIC_MATCH }
        val result = LinkedHashMap<QuickVibePreset, List<TrackEntity>>(presets.size)

        for (preset in presets) {
            val picked = if (preset == QuickVibePreset.ROULETTE) {
                if (n < minRequired) {
                    emptyList()
                } else {
                    val baseList = if (seedContext.isNotEmpty()) {
                        val indices = (0 until n).sortedByDescending { idx ->
                            affinities[idx] * 0.30 + ((tracks[idx].id * 2654435761L and 0xFFFFL) / 65535.0) * 35.0
                        }.take(cap)
                        indices.map { tracks[it] }
                    } else {
                        tracks.shuffled().take(cap)
                    }
                    if (baseList.size > 2) organizeMagicDjFlow(baseList, currentIndex = 0) else baseList
                }
            } else {
                // Bounded top-K insertion over genuinely fitting tracks keeps shelf scoring O(N * log K)
                val topIdx = ArrayList<Int>(cap + 1)
                val topScores = DoubleArray(cap)
                for (i in 0 until n) {
                    val t = tracks[i]
                    val p = profiles[i]
                    if (!fitsHomeVibeShelf(preset, t, p)) continue
                    val s = computePresetScoreOnly(preset, t, p, affinities[i], anchorProfile)
                    val sz = topIdx.size
                    if (sz == cap && s <= topScores[cap - 1]) continue
                    var pos = sz
                    while (pos > 0 && topScores[pos - 1] < s) pos--
                    val moveEnd = min(sz, cap - 1)
                    for (k in moveEnd downTo pos + 1) {
                        topScores[k] = topScores[k - 1]
                    }
                    if (pos < cap) topScores[pos] = s
                    if (sz < cap) {
                        topIdx.add(pos, i)
                    } else {
                        topIdx.add(pos, i)
                        topIdx.removeAt(cap)
                    }
                }
                if (topIdx.size < minRequired) {
                    emptyList()
                } else {
                    val topTracks = topIdx.map { tracks[it] }
                    if (topTracks.size > 2) organizeMagicDjFlow(topTracks, currentIndex = 0) else topTracks
                }
            }
            if (picked.size >= minRequired) {
                result[preset] = picked
            }
        }
        return result
    }

    fun scoreQuickVibeCandidates(
        preset: QuickVibePreset,
        tracks: List<TrackEntity>,
        seedTrack: TrackEntity? = null,
        limit: Int = 80,
        applyDjFlow: Boolean = true,
        recentSeeds: List<TrackEntity> = emptyList()
    ): List<ScoredVibeTrack> {
        if (tracks.isEmpty()) return emptyList()
        val cap = limit.coerceAtLeast(1)
        val seedContext = prepareSeedContext(tracks, seedTrack, recentSeeds)

        val rawScored: List<ScoredVibeTrack> = when (preset) {
            QuickVibePreset.HARMONIC_MATCH -> {
                val effectiveContext = if (seedContext.isNotEmpty()) {
                    seedContext
                } else {
                    val fallback = tracks.maxByOrNull { t ->
                        val p = VibeAnalyzer.analyze(t)
                        (if (p.keyInfo != null) 4 else 0) +
                            (if (p.hasTaggedBpm) 3 else 0) +
                            (if (t.isFavorite) 2 else 0) +
                            t.playCount.coerceAtMost(5)
                    } ?: tracks.first()
                    val fp = VibeAnalyzer.analyze(fallback)
                    val fa = primaryArtistKey(fallback).let { if (it.isEmpty()) emptySet() else setOf(it) }
                    listOf(Triple(fallback, fp, fa))
                }
                val anchor = effectiveContext.first().first
                val anchorProfile = effectiveContext.first().second
                val anchorAlbum = normalizeAlbumKey(anchor)
                val anchorItem = ScoredVibeTrack(
                    track = anchor,
                    profile = anchorProfile,
                    score = 100.0,
                    reason = buildString {
                        append("Seed Anchor")
                        anchorProfile.keyInfo?.let { append(" • ${it.camelotCode}") }
                        if (anchorProfile.effectiveBpm > 0) append(" • ${anchorProfile.effectiveBpm} BPM")
                    }
                )
                val candPool = tracks
                    .asSequence()
                    .filter { it.id != anchor.id }
                    .map { cand ->
                        val candProfile = VibeAnalyzer.analyze(cand)
                        val rawSim = recentSeedsAffinity(cand, candProfile, effectiveContext) +
                            harmonicEvidenceScore(anchorProfile, candProfile)
                        val trans = describeTransition(anchorProfile, candProfile)
                        val cohPct = (VibeAnalyzer.cohesionScore(anchorProfile, candProfile) * 100f).roundToInt()
                        val reason = listOfNotNull(
                            trans.label.takeIf { it.isNotBlank() },
                            "$cohPct% match",
                            candProfile.primaryVibe.shortLabel
                        ).joinToString(" • ")
                        val svt = ScoredVibeTrack(cand, candProfile, rawSim, reason)
                        DiversityCandidate(
                            item = svt,
                            baseScore = rawSim,
                            albumKey = normalizeAlbumKey(cand),
                            artistKey = primaryArtistKey(cand)
                        )
                    }
                    .toList()
                val others = selectDiverseTopCandidates(
                    candidates = candPool,
                    limit = (cap - 1).coerceAtLeast(0),
                    seedAlbumKey = anchorAlbum
                )
                if (anchor in tracks) listOf(anchorItem) + others else others
            }

            QuickVibePreset.ROULETTE -> {
                val seeded = if (seedContext.isNotEmpty()) {
                    tracks.map { t ->
                        val p = VibeAnalyzer.analyze(t)
                        t to (recentSeedsAffinity(t, p, seedContext) * 0.30 + Random.nextDouble(0.0, 42.0))
                    }.sortedByDescending { it.second }.take(cap).map { it.first }
                } else {
                    tracks.shuffled().take(cap)
                }
                val organized = if (applyDjFlow && seeded.size > 2) organizeMagicDjFlow(seeded, currentIndex = 0) else seeded
                return organized.map { t ->
                    val p = VibeAnalyzer.analyze(t)
                    ScoredVibeTrack(t, p, 80.0, p.compactSummary())
                }
            }

            else -> {
                val anchorProfile = seedContext.firstOrNull()?.second
                tracks.map { t ->
                    val p = VibeAnalyzer.analyze(t)
                    val aff = if (seedContext.isEmpty()) 0.0 else recentSeedsAffinity(t, p, seedContext)
                    val (s, reason) = computePresetRawScoreAndReason(preset, t, p, aff, anchorProfile)
                    ScoredVibeTrack(t, p, s, reason)
                }.sortedByDescending { it.score }.take(cap)
            }
        }

        if (!applyDjFlow || rawScored.size <= 2) return rawScored
        val infoById = rawScored.associateBy { it.track.id }
        val anchorForFlow = if (preset == QuickVibePreset.HARMONIC_MATCH) rawScored.firstOrNull()?.track else null
        val reordered = organizeMagicDjFlow(rawScored.map { it.track }, currentIndex = 0, seedAnchor = anchorForFlow)
        return reordered.map { t ->
            infoById[t.id] ?: ScoredVibeTrack(t, VibeAnalyzer.analyze(t), 50.0, "")
        }
    }

    fun buildVibeRadioTracks(
        seed: TrackEntity,
        tracks: List<TrackEntity>,
        config: VibeRadioConfig = VibeRadioConfig(),
        splitArtistsEnabled: Boolean = true
    ): List<ScoredVibeTrack> {
        if (tracks.isEmpty()) return emptyList()
        val seedProfile = VibeAnalyzer.analyze(seed)
        val seedArtists = normalizeArtistKeys(seed, splitArtistsEnabled)
        val cap = config.maxTracks.coerceIn(5, 100)

        val scoredCandidatesPool = tracks
            .asSequence()
            .filter { it.id != seed.id && !WhiteNoiseEngine.isWhiteNoiseTrack(it) }
            .mapNotNull { cand ->
                val candProfile = VibeAnalyzer.analyze(cand)
                val keyCompat = MusicalKeyInfo.harmonicCompatibility(seedProfile.keyInfo, candProfile.keyInfo)
                if (config.lockHarmonicKey && seedProfile.keyInfo != null && candProfile.keyInfo != null && keyCompat < 12.0) {
                    return@mapNotNull null
                }
                if (config.lockTempo && seedProfile.effectiveBpm > 0 && candProfile.effectiveBpm > 0) {
                    val directDiff = abs(seedProfile.effectiveBpm - candProfile.effectiveBpm).toDouble() / seedProfile.effectiveBpm
                    val halfDiff = abs(seedProfile.effectiveBpm - candProfile.effectiveBpm * 2).toDouble() / seedProfile.effectiveBpm
                    val dblDiff = abs(seedProfile.effectiveBpm * 2 - candProfile.effectiveBpm).toDouble() / (seedProfile.effectiveBpm * 2)
                    val tol = (config.tempoTolerancePct / 100.0).coerceIn(0.03, 0.35)
                    val passes = directDiff <= tol || (config.allowHalfDoubleBpm && (halfDiff <= tol || dblDiff <= tol))
                    if (!passes) return@mapNotNull null
                }

                val candArtists = normalizeArtistKeys(cand, splitArtistsEnabled)
                val cohesion = VibeAnalyzer.cohesionScore(seedProfile, candProfile).toDouble()
                val tempoCompat = VibeAnalyzer.tempoCompatibility(seedProfile.effectiveBpm, candProfile.effectiveBpm) *
                    if (seedProfile.hasTaggedBpm && candProfile.hasTaggedBpm) 0.90 else 0.45

                val baseSim = VibeAnalyzer.similarityScore(
                    seed = seed,
                    candidate = cand,
                    seedProfile = seedProfile,
                    candProfile = candProfile,
                    seedArtists = seedArtists,
                    candArtists = candArtists
                )

                var finalScore = when (config.blendMode) {
                    VibeRadioBlendMode.STRICT_VIBE -> {
                        (cohesion * 72.0) + (keyCompat * 0.95) + tempoCompat + (baseSim * 0.45)
                    }
                    VibeRadioBlendMode.BALANCED_RADIO -> {
                        baseSim + (cohesion * 42.0) + (keyCompat * 0.35)
                    }
                    VibeRadioBlendMode.DISCOVERY_DRIFT -> {
                        val sameArtistPenalty = if (seedArtists.any { it in candArtists }) -22.0 else 10.0
                        (cohesion * 58.0) + (keyCompat * 0.55) + (baseSim * 0.55) + sameArtistPenalty
                    }
                }

                if (!config.preferGenreAffinity) {
                    val sGenre = fastLowerTrim(seed.genre)
                    val cGenre = fastLowerTrim(cand.genre)
                    if (sGenre.isNotEmpty() && sGenre == cGenre) finalScore -= 12.0
                }
                if (!config.preferEraAffinity && seed.year > 1900 && cand.year > 1900 && abs(seed.year - cand.year) <= 4) {
                    finalScore -= 6.0
                }

                val trans = describeTransition(seedProfile, candProfile)
                val matchPct = (cohesion * 100.0).roundToInt()
                val reason = buildString {
                    append(candProfile.primaryVibe.shortLabel)
                    append(" • $matchPct% cohesion")
                    if (trans.label.isNotBlank()) {
                        append(" • ")
                        append(trans.label)
                    } else if (candProfile.effectiveBpm > 0) {
                        append(" • ${candProfile.effectiveBpm} BPM")
                    }
                }
                val svt = ScoredVibeTrack(cand, candProfile, finalScore, reason)
                DiversityCandidate(
                    item = svt,
                    baseScore = finalScore,
                    albumKey = normalizeAlbumKey(cand),
                    artistKey = candArtists.firstOrNull().orEmpty()
                )
            }
            .toList()

        val scoredCandidates = selectDiverseTopCandidates(
            candidates = scoredCandidatesPool,
            limit = (cap - 1).coerceAtLeast(0),
            seedAlbumKey = normalizeAlbumKey(seed),
            albumRepeatPenalty = 13.0,
            seedAlbumPenalty = 14.0,
            artistRepeatPenalty = if (config.blendMode == VibeRadioBlendMode.DISCOVERY_DRIFT) 14.0 else 7.0
        )

        val seedEntry = ScoredVibeTrack(
            track = seed,
            profile = seedProfile,
            score = 120.0,
            reason = "Radio Seed • ${seedProfile.compactSummary()}"
        )

        if (!config.avoidSameArtistBackToBack || scoredCandidates.size <= 1) {
            return listOf(seedEntry) + scoredCandidates
        }
        val infoMap = (listOf(seedEntry) + scoredCandidates).associateBy { it.track.id }
        val flowed = organizeMagicDjFlow(
            tracks = listOf(seed) + scoredCandidates.map { it.track },
            currentIndex = 0,
            seedAnchor = seed
        )
        return flowed.map { t ->
            infoMap[t.id] ?: ScoredVibeTrack(t, VibeAnalyzer.analyze(t), 50.0, "")
        }
    }

    fun buildVibeHarmonyPlaylist(
        tracks: List<TrackEntity>,
        config: VibePlaylistBuilderConfig = VibePlaylistBuilderConfig()
    ): List<ScoredVibeTrack> {
        if (tracks.isEmpty()) return emptyList()
        val targetKeyInfo = config.targetCamelotCode?.let { MusicalKeyInfo.parse(it) }
        val genreNeedle = fastLowerTrim(config.genreFilter)
        val cap = config.maxTracks.coerceIn(5, 200)

        val matchedPool = tracks
            .asSequence()
            .filter { !WhiteNoiseEngine.isWhiteNoiseTrack(it) }
            .mapNotNull { t ->
                val p = VibeAnalyzer.analyze(t)
                if (config.vibeCategory != null && p.primaryVibe != config.vibeCategory) return@mapNotNull null

                val ePct = (p.energy * 100f).toInt()
                val vPct = (p.valence * 100f).toInt()
                val gPct = (p.groove * 100f).toInt()
                val aPct = (p.acousticness * 100f).toInt()
                if (ePct !in config.minEnergyPct..config.maxEnergyPct) return@mapNotNull null
                if (vPct !in config.minValencePct..config.maxValencePct) return@mapNotNull null
                if (gPct < config.minGroovePct) return@mapNotNull null
                if (aPct > config.maxAcousticPct) return@mapNotNull null

                if (genreNeedle.isNotBlank()) {
                    val gText = fastLowerTrim(t.genre)
                    if (!gText.contains(genreNeedle) && !p.genreFamily.contains(genreNeedle)) {
                        return@mapNotNull null
                    }
                }

                val loBpm = config.minBpm
                val hiBpm = config.maxBpm
                if (loBpm != null || hiBpm != null) {
                    val bpm = p.effectiveBpm
                    if (bpm <= 0) return@mapNotNull null
                    val minTarget = loBpm ?: 30
                    val maxTarget = hiBpm ?: 240
                    val inDirect = bpm in minTarget..maxTarget
                    val inHalf = config.allowHalfDoubleBpm && (bpm * 2) in minTarget..maxTarget
                    val inDouble = config.allowHalfDoubleBpm && (bpm / 2) in minTarget..maxTarget
                    if (!inDirect && !inHalf && !inDouble) return@mapNotNull null
                }

                var keyBonus = 0.0
                if (targetKeyInfo != null) {
                    val k = p.keyInfo ?: return@mapNotNull null
                    val compat = MusicalKeyInfo.harmonicCompatibility(targetKeyInfo, k)
                    if (config.includeCompatibleKeys) {
                        if (compat < 16.0) return@mapNotNull null
                    } else {
                        if (k.camelotCode != targetKeyInfo.camelotCode) return@mapNotNull null
                    }
                    keyBonus = compat
                }

                val midEnergy = (config.minEnergyPct + config.maxEnergyPct) / 200.0
                val midValence = (config.minValencePct + config.maxValencePct) / 200.0
                val centerProximity = (gaussTarget(p.energy.toDouble(), midEnergy, 0.25) +
                    gaussTarget(p.valence.toDouble(), midValence, 0.25)) * 22.0
                val favoriteBoost = if (t.isFavorite) 4.0 else 0.0
                val taggedBoost = (if (p.hasTaggedBpm) 5.0 else 0.0) + (if (p.keyInfo != null) 5.0 else 0.0)
                val totalScore = centerProximity + keyBonus + favoriteBoost + taggedBoost

                val reason = buildString {
                    append(p.primaryVibe.shortLabel)
                    p.keyInfo?.let { append(" • ${it.camelotCode}") }
                    if (p.effectiveBpm > 0) append(" • ${p.effectiveBpm} BPM")
                    append(" • E${ePct}%")
                }
                val svt = ScoredVibeTrack(t, p, totalScore, reason)
                DiversityCandidate(
                    item = svt,
                    baseScore = totalScore,
                    albumKey = normalizeAlbumKey(t),
                    artistKey = primaryArtistKey(t)
                )
            }
            .toList()

        val matched = selectDiverseTopCandidates(
            candidates = matchedPool,
            limit = cap,
            albumRepeatPenalty = 10.0,
            artistRepeatPenalty = 5.5
        )

        if (matched.size <= 1) return matched

        return when (config.ordering) {
            VibeFlowOrdering.HARMONIC_DJ_FLOW -> {
                val infoMap = matched.associateBy { it.track.id }
                organizeMagicDjFlow(matched.map { it.track }, currentIndex = 0).map { t ->
                    infoMap[t.id] ?: ScoredVibeTrack(t, VibeAnalyzer.analyze(t), 50.0, "")
                }
            }
            VibeFlowOrdering.ENERGY_BUILD -> matched.sortedWith(
                compareBy<ScoredVibeTrack> { it.profile.energy }.thenBy { it.profile.effectiveBpm }
            )
            VibeFlowOrdering.CHILL_DOWN -> matched.sortedWith(
                compareByDescending<ScoredVibeTrack> { it.profile.energy }.thenBy { it.profile.nocturnal }
            )
            VibeFlowOrdering.BPM_RAMP -> matched.sortedWith(
                compareBy<ScoredVibeTrack> { it.profile.effectiveBpm }.thenBy { it.profile.energy }
            )
        }
    }

    fun describeTransition(from: TrackVibeProfile, to: TrackVibeProfile): VibeTransitionInfo {
        val parts = ArrayList<String>(2)
        val k1 = from.keyInfo
        val k2 = to.keyInfo
        var harmonicScore = 0.0
        if (k1 != null && k2 != null) {
            harmonicScore = MusicalKeyInfo.harmonicCompatibility(k1, k2)
            val note = when {
                k1.camelotCode == k2.camelotCode -> "Same Key"
                k1.camelotNumber == k2.camelotNumber -> "Relative Maj/Min"
                harmonicScore >= 24.0 -> "Fifth Step"
                harmonicScore >= 12.0 -> "Harmonic Shift"
                else -> "Key Jump"
            }
            parts.add("${k1.camelotCode}→${k2.camelotCode} ($note)")
        }
        val b1 = from.effectiveBpm
        val b2 = to.effectiveBpm
        if (b1 > 0 && b2 > 0) {
            val delta = b2 - b1
            val directRatio = abs(delta).toDouble() / b1
            when {
                abs(delta) <= 2 -> parts.add("${b2} BPM")
                directRatio <= 0.10 -> parts.add(if (delta > 0) "+$delta BPM" else "$delta BPM")
                abs(b1 - b2 * 2).toDouble() / b1 <= 0.08 -> parts.add("Half-Time ${b2} BPM")
                abs(b1 * 2 - b2).toDouble() / (b1 * 2) <= 0.08 -> parts.add("Double-Time ${b2} BPM")
                else -> parts.add("${b1}→${b2} BPM")
            }
        }
        val coh = VibeAnalyzer.cohesionScore(from, to)
        val isSmooth = (harmonicScore >= 12.0 && coh >= 0.48f) ||
            (b1 > 0 && b2 > 0 && VibeAnalyzer.tempoCompatibility(b1, b2) >= 12.0 && coh >= 0.48f) ||
            coh >= 0.64f
        return VibeTransitionInfo(
            label = parts.joinToString(" • "),
            harmonicScore = harmonicScore,
            isSmooth = isSmooth
        )
    }

    private fun normalizeArtistKeys(track: TrackEntity, splitEnabled: Boolean): Set<String> {
        val rawArtists = buildList {
            if (splitEnabled) {
                addAll(com.example.core.util.TextNormalizer.splitArtistNamesIfEnabled(track.artist, true))
                addAll(com.example.core.util.TextNormalizer.splitArtistNamesIfEnabled(track.albumArtist, true))
            } else {
                add(track.artist)
                add(track.albumArtist)
            }
        }
        return rawArtists
            .map { com.example.core.util.TextNormalizer.normalizeForSearch(it) }
            .filter { it.isNotBlank() && it != "unknown artist" }
            .toSet()
    }
}

data class ScoredVibeTrack(
    val track: TrackEntity,
    val profile: TrackVibeProfile,
    val score: Double,
    val reason: String
)

@Serializable
enum class VibeRadioBlendMode(val label: String, val subtitle: String) {
    STRICT_VIBE("Exact Vibe Lock", "Tight 5D vibe, harmonic key & tempo match"),
    BALANCED_RADIO("Vibe + Similarity Radio", "Blends genre, artist & era radio with Vibe"),
    DISCOVERY_DRIFT("Discovery Drift", "Expands to new artists while keeping smooth flow")
}

@Serializable
data class VibeRadioConfig(
    val blendMode: VibeRadioBlendMode = VibeRadioBlendMode.BALANCED_RADIO,
    val lockHarmonicKey: Boolean = false,
    val lockTempo: Boolean = false,
    val allowHalfDoubleBpm: Boolean = true,
    val tempoTolerancePct: Int = 12,
    val preferGenreAffinity: Boolean = true,
    val preferEraAffinity: Boolean = true,
    val avoidSameArtistBackToBack: Boolean = true,
    val maxTracks: Int = 30
)

enum class VibeFlowOrdering(val label: String) {
    HARMONIC_DJ_FLOW("Harmonic DJ Flow"),
    ENERGY_BUILD("Energy Build-Up"),
    CHILL_DOWN("Sunset Chill-Down"),
    BPM_RAMP("Tempo Ramp")
}

data class VibePlaylistBuilderConfig(
    val vibeCategory: VibeCategory? = null,
    val minEnergyPct: Int = 0,
    val maxEnergyPct: Int = 100,
    val minValencePct: Int = 0,
    val maxValencePct: Int = 100,
    val minGroovePct: Int = 0,
    val maxAcousticPct: Int = 100,
    val minBpm: Int? = null,
    val maxBpm: Int? = null,
    val allowHalfDoubleBpm: Boolean = true,
    val targetCamelotCode: String? = null,
    val includeCompatibleKeys: Boolean = true,
    val genreFilter: String = "",
    val ordering: VibeFlowOrdering = VibeFlowOrdering.HARMONIC_DJ_FLOW,
    val maxTracks: Int = 40
)

data class VibeTransitionInfo(
    val label: String,
    val harmonicScore: Double,
    val isSmooth: Boolean
)
