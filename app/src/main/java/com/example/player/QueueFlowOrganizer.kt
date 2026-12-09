package com.example.player

import com.example.core.model.SmartCondition
import com.example.core.model.SmartField
import com.example.core.model.SmartOperator
import com.example.data.db.TrackEntity
import java.util.IdentityHashMap
import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.max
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

    fun compatibleCamelotCodes(anchorCamelotCode: String, includeNeighbors: Boolean = true): String {
        val anchor = MusicalKeyInfo.parse(anchorCamelotCode) ?: return anchorCamelotCode
        if (!includeNeighbors) return anchor.camelotCode
        val allCodes = (1..12).flatMap { n -> listOf("${n}A", "${n}B") }
        val compatible = allCodes.mapNotNull { MusicalKeyInfo.parse(it) }
            .filter { info -> MusicalKeyInfo.harmonicCompatibility(anchor, info) >= 25.0 }
            .sortedByDescending { info -> MusicalKeyInfo.harmonicCompatibility(anchor, info) }
        val ordered = (listOf(anchor) + compatible.filter { it.camelotCode != anchor.camelotCode })
            .distinctBy { it.camelotCode }
        return ordered.joinToString(", ") { it.camelotCode }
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
                val vibeToken = seedProfile.primaryVibe.shortLabel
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
     * Reorders upcoming tracks after [currentIndex] so back-to-back same-artist streaks are broken
     * whenever other artists exist, while harmonizing Camelot musical keys, half/double-time BPM,
     * 5D vibe smoothness, genre transitions, and release era.
     * Tracks at indices `0..currentIndex` remain untouched so active playback never jumps.
     */
    fun organizeMagicDjFlow(
        tracks: List<TrackEntity>,
        currentIndex: Int
    ): List<TrackEntity> {
        if (tracks.size <= 2) return tracks
        val safeCurrentIdx = currentIndex.coerceIn(-1, tracks.lastIndex)
        if (safeCurrentIdx >= tracks.lastIndex - 1) return tracks

        val pinned = if (safeCurrentIdx >= 0) tracks.take(safeCurrentIdx + 1) else emptyList()
        val remaining = if (safeCurrentIdx >= 0) tracks.drop(safeCurrentIdx + 1).toMutableList() else tracks.toMutableList()
        if (remaining.size <= 1) return tracks

        // Precompute Vibe profiles once for O(1) lookup inside the greedy transition loop
        val profileById = HashMap<Long, TrackVibeProfile>(tracks.size)
        val profileByIdentity = IdentityHashMap<TrackEntity, TrackVibeProfile>(tracks.size)
        for (t in tracks) {
            val p = VibeAnalyzer.analyze(t)
            if (t.id != 0L) profileById[t.id] = p
            profileByIdentity[t] = p
        }
        fun profileOf(t: TrackEntity): TrackVibeProfile =
            profileByIdentity[t] ?: profileById[t.id] ?: VibeAnalyzer.analyze(t)

        val artistCounts = HashMap<String, Int>()
        remaining.forEach { t ->
            val key = primaryArtistKey(t)
            if (key.isNotEmpty()) artistCounts[key] = (artistCounts[key] ?: 0) + 1
        }

        val result = ArrayList<TrackEntity>(tracks.size)
        result.addAll(pinned)

        var prev1: TrackEntity? = pinned.lastOrNull()
        var prev2: TrackEntity? = if (pinned.size >= 2) pinned[pinned.size - 2] else null

        while (remaining.isNotEmpty()) {
            val prevArtist1 = prev1?.let { primaryArtistKey(it) }.orEmpty()
            val prevArtist2 = prev2?.let { primaryArtistKey(it) }.orEmpty()
            val prevAlbum1 = prev1?.album?.trim()?.lowercase().orEmpty()
            val prevGenre1 = prev1?.genre?.trim()?.lowercase().orEmpty()
            val prevProfile1 = prev1?.let { profileOf(it) }

            var bestIdx = 0
            var bestScore = Double.NEGATIVE_INFINITY

            for (i in remaining.indices) {
                val cand = remaining[i]
                var score = 0.0

                val candArtist = primaryArtistKey(cand)
                val candAlbum = cand.album.trim().lowercase()
                val candGenre = cand.genre.trim().lowercase()
                val candProfile = profileOf(cand)
                val sameArtistCount = if (candArtist.isNotEmpty()) (artistCounts[candArtist] ?: 0) else 0

                if (prevArtist1.isNotEmpty() && candArtist == prevArtist1) {
                    score -= 110.0
                } else {
                    if (prevArtist2.isNotEmpty() && candArtist == prevArtist2) {
                        score -= 14.0
                    }
                    // Schedule artists with multiple remaining tracks earlier to avoid tail clumping
                    if (sameArtistCount > 1) {
                        score += (sameArtistCount - 1) * 28.0
                    }
                }

                if (prevAlbum1.isNotEmpty() && candAlbum == prevAlbum1) {
                    score -= 18.0
                }

                if (prevProfile1 != null) {
                    // Harmonic Camelot key transitions (same key, relative maj/min, +/-1 fifth step)
                    score += MusicalKeyInfo.harmonicCompatibility(prevProfile1.keyInfo, candProfile.keyInfo)

                    // Tempo compatibility including half-time / double-time transitions
                    val tempoScore = VibeAnalyzer.tempoCompatibility(prevProfile1.effectiveBpm, candProfile.effectiveBpm)
                    val tempoWeight = if (prevProfile1.hasTaggedBpm && candProfile.hasTaggedBpm) 1.0 else 0.45
                    score += tempoScore * tempoWeight

                    // Smooth 5D Vibe vector transition (prevents jarring energy/mood whiplash)
                    val vibeDist = VibeAnalyzer.vibeVectorDistance(prevProfile1, candProfile)
                    score += (1.0 - vibeDist) * 22.0
                    if (prevProfile1.primaryVibe == candProfile.primaryVibe) {
                        score += 6.0
                    }
                }

                if (prevGenre1.isNotEmpty() && candGenre.isNotEmpty()) {
                    if (candGenre == prevGenre1) {
                        score += 22.0
                    } else if (candGenre.contains(prevGenre1) || prevGenre1.contains(candGenre)) {
                        score += 14.0
                    } else if (prevProfile1 != null && prevProfile1.genreFamily.isNotEmpty() &&
                        prevProfile1.genreFamily == candProfile.genreFamily
                    ) {
                        score += 10.0
                    }
                }

                if (prev1 != null && prev1.year > 1900 && cand.year > 1900) {
                    val yearDiff = abs(prev1.year - cand.year)
                    if (yearDiff <= 5) {
                        score += 12.0
                    } else if (yearDiff <= 12) {
                        score += 5.0
                    }
                }

                if (cand.isFavorite || cand.rating >= 4) score += 4.0
                if (cand.format.uppercase() in LOSSLESS_FORMATS) score += 2.0

                if (score > bestScore) {
                    bestScore = score
                    bestIdx = i
                }
            }

            val chosen = remaining.removeAt(bestIdx)
            val chosenArtist = primaryArtistKey(chosen)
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

    private val SEED_RECENCY_WEIGHTS = doubleArrayOf(1.0, 0.72, 0.52, 0.38, 0.28)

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
        val combined = buildList {
            if (seedTrack != null && !WhiteNoiseEngine.isWhiteNoiseTrack(seedTrack)) add(seedTrack)
            recentSeeds.forEach { t ->
                if (!WhiteNoiseEngine.isWhiteNoiseTrack(t)) add(t)
            }
        }.distinctBy { it.id }.take(5)
        val resolved = combined.ifEmpty { resolveRecentHeardSeeds(tracks) }
        return resolved.map { s ->
            val sp = VibeAnalyzer.analyze(s)
            val sa = primaryArtistKey(s).let { if (it.isEmpty()) emptySet() else setOf(it) }
            Triple(s, sp, sa)
        }
    }

    fun recentSeedsAffinity(
        candidate: TrackEntity,
        candidateProfile: TrackVibeProfile,
        seedContext: List<Triple<TrackEntity, TrackVibeProfile, Set<String>>>
    ): Double {
        if (seedContext.isEmpty()) return 0.0
        val candArtists = primaryArtistKey(candidate).let { if (it.isEmpty()) emptySet() else setOf(it) }
        var weightedSum = 0.0
        var totalWeight = 0.0
        for (idx in seedContext.indices) {
            val (seed, seedProfile, seedArtists) = seedContext[idx]
            val w = SEED_RECENCY_WEIGHTS.getOrElse(idx) { 0.2 }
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
                val ranked = tracks
                    .filter { it.id != anchor.id || tracks.size == 1 }
                    .map { cand ->
                        val candProfile = VibeAnalyzer.analyze(cand)
                        val s = recentSeedsAffinity(cand, candProfile, effectiveContext) +
                            random.nextDouble(0.0, 2.5)
                        cand to s
                    }
                    .sortedByDescending { it.second }
                    .take((targetCount - 1).coerceAtLeast(0))
                    .map { it.first }
                if (anchor in tracks) listOf(anchor) + ranked else ranked
            }

            QuickVibePreset.LATE_NIGHT -> {
                val scored = tracks.map { t ->
                    val p = VibeAnalyzer.analyze(t)
                    var score = (p.nocturnal * 64.0) +
                        ((1f - p.energy) * 32.0) +
                        (p.acousticness * 14.0)
                    if (p.primaryVibe == VibeCategory.NOCTURNAL_CHILL || p.primaryVibe == VibeCategory.MELANCHOLIC_SOUL) {
                        score += 18.0
                    }
                    if (p.keyInfo?.isMinor == true) score += 16.0
                    if (p.effectiveBpm in 45..106) {
                        score += if (p.hasTaggedBpm) 24.0 else 12.0
                    } else if (p.effectiveBpm > 132) {
                        score -= 22.0
                    }
                    if (t.durationMs >= 210_000L) score += 5.0
                    if (t.isFavorite) score += 6.0
                    score += recentSeedsAffinity(t, p, seedContext) * 0.45
                    score += random.nextDouble(0.0, 3.5)
                    t to score
                }
                scored.sortedByDescending { it.second }.take(targetCount).map { it.first }
            }

            QuickVibePreset.HIGH_ENERGY -> {
                val scored = tracks.map { t ->
                    val p = VibeAnalyzer.analyze(t)
                    var score = (p.energy * 68.0) +
                        (p.groove * 24.0) +
                        ((1f - p.acousticness) * 10.0)
                    if (p.primaryVibe == VibeCategory.HIGH_ENERGY) score += 20.0
                    if (p.effectiveBpm >= 118) {
                        score += if (p.hasTaggedBpm) 28.0 else 14.0
                    } else if (p.effectiveBpm in 1..84) {
                        if (p.energy < 0.65f) score -= 20.0
                    }
                    if (t.playCount > 0 && t.skipCount == 0) score += 6.0
                    score += recentSeedsAffinity(t, p, seedContext) * 0.45
                    score += random.nextDouble(0.0, 3.5)
                    t to score
                }
                scored.sortedByDescending { it.second }.take(targetCount).map { it.first }
            }

            QuickVibePreset.FEEL_GOOD -> {
                val scored = tracks.map { t ->
                    val p = VibeAnalyzer.analyze(t)
                    var score = (p.valence * 58.0) +
                        (p.groove * 34.0) +
                        (p.energy * 12.0)
                    if (p.primaryVibe == VibeCategory.FEEL_GOOD) score += 20.0
                    if (p.keyInfo != null && !p.keyInfo.isMinor) score += 18.0
                    if (p.effectiveBpm in 96..132) {
                        score += if (p.hasTaggedBpm) 18.0 else 9.0
                    }
                    if (t.isFavorite || t.rating >= 4) score += 6.0
                    score += recentSeedsAffinity(t, p, seedContext) * 0.45
                    score += random.nextDouble(0.0, 3.5)
                    t to score
                }
                scored.sortedByDescending { it.second }.take(targetCount).map { it.first }
            }

            QuickVibePreset.MOODY_SOUL -> {
                val scored = tracks.map { t ->
                    val p = VibeAnalyzer.analyze(t)
                    var score = ((1f - p.valence) * 52.0) +
                        (p.nocturnal * 28.0) +
                        (p.acousticness * 14.0)
                    if (p.primaryVibe == VibeCategory.MELANCHOLIC_SOUL) score += 24.0
                    if (p.keyInfo?.isMinor == true) score += 20.0
                    if (p.genreFamily in setOf("rnb_soul", "shoegaze_post", "indie_alt", "jazz_blues")) score += 14.0
                    if (t.isFavorite || t.rating >= 4) score += 6.0
                    score += recentSeedsAffinity(t, p, seedContext) * 0.45
                    score += random.nextDouble(0.0, 3.5)
                    t to score
                }
                scored.sortedByDescending { it.second }.take(targetCount).map { it.first }
            }

            QuickVibePreset.CLUB_GROOVE -> {
                val scored = tracks.map { t ->
                    val p = VibeAnalyzer.analyze(t)
                    var score = (p.groove * 64.0) + (p.energy * 32.0) + ((1f - p.acousticness) * 12.0)
                    if (p.effectiveBpm in 114..136) score += if (p.hasTaggedBpm) 24.0 else 12.0
                    if (p.genreFamily in setOf("house_disco", "electronic", "hard_electronic", "hiphop_groove", "pop")) {
                        score += 18.0
                    }
                    score += recentSeedsAffinity(t, p, seedContext) * 0.45
                    score += random.nextDouble(0.0, 3.5)
                    t to score
                }
                scored.sortedByDescending { it.second }.take(targetCount).map { it.first }
            }

            QuickVibePreset.DEEP_FOCUS -> {
                val scored = tracks.map { t ->
                    val p = VibeAnalyzer.analyze(t)
                    val steadyEnergyScore = (1.0 - abs(p.energy - 0.34f).toDouble()).coerceIn(0.0, 1.0)
                    var score = (p.acousticness * 48.0) +
                        (steadyEnergyScore * 30.0) +
                        (p.nocturnal * 14.0)
                    if (p.primaryVibe == VibeCategory.DEEP_FOCUS) score += 22.0
                    if (p.genreFamily in setOf("ambient_lofi", "classical_score", "acoustic_folk", "jazz_blues")) {
                        score += 18.0
                    }
                    if (p.effectiveBpm in 64..112) score += 14.0
                    if (p.energy > 0.80f) score -= 24.0
                    score += recentSeedsAffinity(t, p, seedContext) * 0.45
                    score += random.nextDouble(0.0, 3.5)
                    t to score
                }
                scored.sortedByDescending { it.second }.take(targetCount).map { it.first }
            }

            QuickVibePreset.ACOUSTIC_UNPLUGGED -> {
                val scored = tracks.map { t ->
                    val p = VibeAnalyzer.analyze(t)
                    var score = (p.acousticness * 72.0) + ((1f - p.energy) * 14.0) + (p.valence * 12.0)
                    if (p.genreFamily in setOf("acoustic_folk", "jazz_blues", "classical_score", "rnb_soul")) {
                        score += 22.0
                    }
                    if (p.effectiveBpm in 62..116) score += 10.0
                    score += recentSeedsAffinity(t, p, seedContext) * 0.45
                    score += random.nextDouble(0.0, 3.5)
                    t to score
                }
                scored.sortedByDescending { it.second }.take(targetCount).map { it.first }
            }

            QuickVibePreset.MORNING_WARMUP -> {
                val scored = tracks.map { t ->
                    val p = VibeAnalyzer.analyze(t)
                    val midEnergy = (1.0 - abs(p.energy - 0.62f).toDouble()).coerceIn(0.0, 1.0)
                    var score = (p.valence * 46.0) + (midEnergy * 34.0) + (p.groove * 22.0)
                    if (p.keyInfo != null && !p.keyInfo.isMinor) score += 14.0
                    if (p.effectiveBpm in 94..126) score += 16.0
                    score += recentSeedsAffinity(t, p, seedContext) * 0.45
                    score += random.nextDouble(0.0, 3.5)
                    t to score
                }
                scored.sortedByDescending { it.second }.take(targetCount).map { it.first }
            }

            QuickVibePreset.THROWBACK_CLASSICS -> {
                val scored = tracks.map { t ->
                    val p = VibeAnalyzer.analyze(t)
                    var score = when {
                        t.year in 1950..1999 -> 64.0
                        t.year in 2000..2012 -> 46.0
                        t.year in 2013..2018 -> 22.0
                        else -> 4.0
                    }
                    if (t.isFavorite || t.rating >= 4) score += 14.0
                    score += (t.playCount.coerceAtMost(15) * 1.5)
                    score += recentSeedsAffinity(t, p, seedContext) * 0.40
                    score += random.nextDouble(0.0, 3.5)
                    t to score
                }
                scored.sortedByDescending { it.second }.take(targetCount).map { it.first }
            }

            QuickVibePreset.HI_RES_AUDIOPHILE -> {
                val scored = tracks.map { t ->
                    val p = VibeAnalyzer.analyze(t)
                    var score = 0.0
                    if (t.format.uppercase() in LOSSLESS_FORMATS) score += 60.0
                    if (t.bitDepth >= 24) score += 25.0
                    if (t.sampleRateHz >= 48_000) score += 15.0
                    score += (t.bitrateKbps / 320.0).coerceIn(0.0, 4.0) * 8.0
                    score += recentSeedsAffinity(t, p, seedContext) * 0.35
                    score += random.nextDouble(0.0, 4.0)
                    t to score
                }
                scored.sortedByDescending { it.second }.take(targetCount).map { it.first }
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
                                recentSeedsAffinity(t, p, seedContext) * 0.40 +
                                random.nextDouble(0.0, 3.0)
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
                        t to (recentSeedsAffinity(t, p, seedContext) * 0.35 + random.nextDouble(0.0, 45.0))
                    }.sortedByDescending { it.second }.map { it.first }
                } else {
                    tracks.shuffled(random)
                }
            }
        }

        val capped = candidates.take(targetCount)
        return if (capped.size > 2) organizeMagicDjFlow(capped, currentIndex = 0) else capped
    }

    internal fun primaryArtistKey(track: TrackEntity): String {
        val raw = track.artist.ifBlank { track.albumArtist }.trim().lowercase()
        if (raw.isBlank() || raw == "unknown artist") return ""
        return raw.split(",", "&", "feat.", "ft.", "featuring", " x ", ";")
            .firstOrNull()
            ?.trim()
            .orEmpty()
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
                val anchorItem = ScoredVibeTrack(
                    track = anchor,
                    profile = anchorProfile,
                    score = 100.0,
                    reason = buildString {
                        append("Recent Seed")
                        anchorProfile.keyInfo?.let { append(" • ${it.camelotCode}") }
                        if (anchorProfile.effectiveBpm > 0) append(" • ${anchorProfile.effectiveBpm} BPM")
                    }
                )
                val others = tracks
                    .filter { it.id != anchor.id }
                    .map { cand ->
                        val candProfile = VibeAnalyzer.analyze(cand)
                        val rawSim = recentSeedsAffinity(cand, candProfile, effectiveContext)
                        val trans = describeTransition(anchorProfile, candProfile)
                        val reason = listOfNotNull(
                            trans.label.takeIf { it.isNotBlank() },
                            candProfile.primaryVibe.shortLabel
                        ).joinToString(" • ")
                        ScoredVibeTrack(cand, candProfile, rawSim, reason)
                    }
                    .sortedByDescending { it.score }
                    .take((cap - 1).coerceAtLeast(0))
                if (anchor in tracks) listOf(anchorItem) + others else others
            }

            QuickVibePreset.LATE_NIGHT -> tracks.map { t ->
                val p = VibeAnalyzer.analyze(t)
                var score = (p.nocturnal * 64.0) + ((1f - p.energy) * 32.0) + (p.acousticness * 14.0)
                if (p.primaryVibe == VibeCategory.NOCTURNAL_CHILL || p.primaryVibe == VibeCategory.MELANCHOLIC_SOUL) score += 18.0
                if (p.keyInfo?.isMinor == true) score += 16.0
                if (p.effectiveBpm in 45..106) score += if (p.hasTaggedBpm) 24.0 else 12.0
                else if (p.effectiveBpm > 132) score -= 22.0
                if (t.durationMs >= 210_000L) score += 5.0
                if (t.isFavorite) score += 6.0
                score += recentSeedsAffinity(t, p, seedContext) * 0.45
                val reason = buildString {
                    append("Night ${(p.nocturnal * 100).toInt()}%")
                    if (p.keyInfo?.isMinor == true) append(" • ${p.keyInfo.standardLabel}")
                    if (p.effectiveBpm > 0) append(" • ${p.effectiveBpm} BPM")
                }
                ScoredVibeTrack(t, p, score, reason)
            }.sortedByDescending { it.score }.take(cap)

            QuickVibePreset.HIGH_ENERGY -> tracks.map { t ->
                val p = VibeAnalyzer.analyze(t)
                var score = (p.energy * 68.0) + (p.groove * 24.0) + ((1f - p.acousticness) * 10.0)
                if (p.primaryVibe == VibeCategory.HIGH_ENERGY) score += 20.0
                if (p.effectiveBpm >= 118) score += if (p.hasTaggedBpm) 28.0 else 14.0
                else if (p.effectiveBpm in 1..84 && p.energy < 0.65f) score -= 20.0
                if (t.playCount > 0 && t.skipCount == 0) score += 6.0
                score += recentSeedsAffinity(t, p, seedContext) * 0.45
                val reason = buildString {
                    append("Energy ${(p.energy * 100).toInt()}%")
                    append(" • Groove ${(p.groove * 100).toInt()}%")
                    if (p.effectiveBpm > 0) append(" • ${p.effectiveBpm} BPM")
                }
                ScoredVibeTrack(t, p, score, reason)
            }.sortedByDescending { it.score }.take(cap)

            QuickVibePreset.FEEL_GOOD -> tracks.map { t ->
                val p = VibeAnalyzer.analyze(t)
                var score = (p.valence * 58.0) + (p.groove * 34.0) + (p.energy * 12.0)
                if (p.primaryVibe == VibeCategory.FEEL_GOOD) score += 20.0
                if (p.keyInfo != null && !p.keyInfo.isMinor) score += 18.0
                if (p.effectiveBpm in 96..132) score += if (p.hasTaggedBpm) 18.0 else 9.0
                if (t.isFavorite || t.rating >= 4) score += 6.0
                score += recentSeedsAffinity(t, p, seedContext) * 0.45
                val reason = buildString {
                    append("Mood ${(p.valence * 100).toInt()}%")
                    append(" • Groove ${(p.groove * 100).toInt()}%")
                    p.keyInfo?.let { append(" • ${it.standardLabel}") }
                }
                ScoredVibeTrack(t, p, score, reason)
            }.sortedByDescending { it.score }.take(cap)

            QuickVibePreset.MOODY_SOUL -> tracks.map { t ->
                val p = VibeAnalyzer.analyze(t)
                var score = ((1f - p.valence) * 52.0) + (p.nocturnal * 28.0) + (p.acousticness * 14.0)
                if (p.primaryVibe == VibeCategory.MELANCHOLIC_SOUL) score += 24.0
                if (p.keyInfo?.isMinor == true) score += 20.0
                if (p.genreFamily in setOf("rnb_soul", "shoegaze_post", "indie_alt", "jazz_blues")) score += 14.0
                if (t.isFavorite || t.rating >= 4) score += 6.0
                score += recentSeedsAffinity(t, p, seedContext) * 0.45
                val reason = buildString {
                    append(p.primaryVibe.shortLabel)
                    p.keyInfo?.let { append(" • ${it.standardLabel}") }
                    if (p.effectiveBpm > 0) append(" • ${p.effectiveBpm} BPM")
                }
                ScoredVibeTrack(t, p, score, reason)
            }.sortedByDescending { it.score }.take(cap)

            QuickVibePreset.CLUB_GROOVE -> tracks.map { t ->
                val p = VibeAnalyzer.analyze(t)
                var score = (p.groove * 64.0) + (p.energy * 32.0) + ((1f - p.acousticness) * 12.0)
                if (p.effectiveBpm in 114..136) score += if (p.hasTaggedBpm) 24.0 else 12.0
                if (p.genreFamily in setOf("house_disco", "electronic", "hard_electronic", "hiphop_groove", "pop")) {
                    score += 18.0
                }
                score += recentSeedsAffinity(t, p, seedContext) * 0.45
                val reason = buildString {
                    append("Groove ${(p.groove * 100).toInt()}%")
                    if (p.effectiveBpm > 0) append(" • ${p.effectiveBpm} BPM")
                    p.keyInfo?.let { append(" • ${it.camelotCode}") }
                }
                ScoredVibeTrack(t, p, score, reason)
            }.sortedByDescending { it.score }.take(cap)

            QuickVibePreset.DEEP_FOCUS -> tracks.map { t ->
                val p = VibeAnalyzer.analyze(t)
                val steadyEnergyScore = (1.0 - abs(p.energy - 0.34f).toDouble()).coerceIn(0.0, 1.0)
                var score = (p.acousticness * 48.0) + (steadyEnergyScore * 30.0) + (p.nocturnal * 14.0)
                if (p.primaryVibe == VibeCategory.DEEP_FOCUS) score += 22.0
                if (p.genreFamily in setOf("ambient_lofi", "classical_score", "acoustic_folk", "jazz_blues")) score += 18.0
                if (p.effectiveBpm in 64..112) score += 14.0
                if (p.energy > 0.80f) score -= 24.0
                score += recentSeedsAffinity(t, p, seedContext) * 0.45
                val reason = buildString {
                    append("Acoustic ${(p.acousticness * 100).toInt()}%")
                    if (p.effectiveBpm > 0) append(" • ${p.effectiveBpm} BPM")
                }
                ScoredVibeTrack(t, p, score, reason)
            }.sortedByDescending { it.score }.take(cap)

            QuickVibePreset.ACOUSTIC_UNPLUGGED -> tracks.map { t ->
                val p = VibeAnalyzer.analyze(t)
                var score = (p.acousticness * 72.0) + ((1f - p.energy) * 14.0) + (p.valence * 12.0)
                if (p.genreFamily in setOf("acoustic_folk", "jazz_blues", "classical_score", "rnb_soul")) {
                    score += 22.0
                }
                if (p.effectiveBpm in 62..116) score += 10.0
                score += recentSeedsAffinity(t, p, seedContext) * 0.45
                val reason = buildString {
                    append("Acoustic ${(p.acousticness * 100).toInt()}%")
                    p.keyInfo?.let { append(" • ${it.standardLabel}") }
                    if (p.effectiveBpm > 0) append(" • ${p.effectiveBpm} BPM")
                }
                ScoredVibeTrack(t, p, score, reason)
            }.sortedByDescending { it.score }.take(cap)

            QuickVibePreset.MORNING_WARMUP -> tracks.map { t ->
                val p = VibeAnalyzer.analyze(t)
                val midEnergy = (1.0 - abs(p.energy - 0.62f).toDouble()).coerceIn(0.0, 1.0)
                var score = (p.valence * 46.0) + (midEnergy * 34.0) + (p.groove * 22.0)
                if (p.keyInfo != null && !p.keyInfo.isMinor) score += 14.0
                if (p.effectiveBpm in 94..126) score += 16.0
                score += recentSeedsAffinity(t, p, seedContext) * 0.45
                val reason = buildString {
                    append("Mood ${(p.valence * 100).toInt()}%")
                    if (p.effectiveBpm > 0) append(" • ${p.effectiveBpm} BPM")
                    p.keyInfo?.let { append(" • ${it.standardLabel}") }
                }
                ScoredVibeTrack(t, p, score, reason)
            }.sortedByDescending { it.score }.take(cap)

            QuickVibePreset.THROWBACK_CLASSICS -> tracks.map { t ->
                val p = VibeAnalyzer.analyze(t)
                var score = when {
                    t.year in 1950..1999 -> 64.0
                    t.year in 2000..2012 -> 46.0
                    t.year in 2013..2018 -> 22.0
                    else -> 4.0
                }
                if (t.isFavorite || t.rating >= 4) score += 14.0
                score += (t.playCount.coerceAtMost(15) * 1.5)
                score += recentSeedsAffinity(t, p, seedContext) * 0.40
                val reason = buildString {
                    if (t.year > 1900) append("${t.year} • ")
                    append(p.primaryVibe.shortLabel)
                }
                ScoredVibeTrack(t, p, score, reason)
            }.sortedByDescending { it.score }.take(cap)

            QuickVibePreset.HI_RES_AUDIOPHILE -> tracks.map { t ->
                val p = VibeAnalyzer.analyze(t)
                var score = 0.0
                if (t.format.uppercase() in LOSSLESS_FORMATS) score += 60.0
                if (t.bitDepth >= 24) score += 25.0
                if (t.sampleRateHz >= 48_000) score += 15.0
                score += (t.bitrateKbps / 320.0).coerceIn(0.0, 4.0) * 8.0
                score += recentSeedsAffinity(t, p, seedContext) * 0.35
                val reason = buildList {
                    if (t.format.isNotBlank()) add(t.format.uppercase())
                    if (t.bitDepth > 0) add("${t.bitDepth}-bit")
                    if (t.sampleRateHz > 0) add("${t.sampleRateHz / 1000}kHz")
                }.joinToString(" • ").ifBlank { p.primaryVibe.shortLabel }
                ScoredVibeTrack(t, p, score, reason)
            }.sortedByDescending { it.score }.take(cap)

            QuickVibePreset.HIDDEN_GEMS -> tracks
                .map { t ->
                    val p = VibeAnalyzer.analyze(t)
                    val base = (100.0 - t.playCount.coerceAtMost(20) * 4.0 - t.skipCount * 3.0 + t.rating * 5.0)
                        .coerceAtLeast(10.0)
                    val score = base + recentSeedsAffinity(t, p, seedContext) * 0.40
                    val reason = "${t.playCount} plays • ${p.primaryVibe.shortLabel}"
                    ScoredVibeTrack(t, p, score, reason)
                }
                .sortedByDescending { it.score }
                .take(cap)

            QuickVibePreset.ROULETTE -> {
                val seeded = if (seedContext.isNotEmpty()) {
                    tracks.map { t ->
                        val p = VibeAnalyzer.analyze(t)
                        t to (recentSeedsAffinity(t, p, seedContext) * 0.35 + Random.nextDouble(0.0, 45.0))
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
        }

        if (!applyDjFlow || rawScored.size <= 2) return rawScored
        val infoById = rawScored.associateBy { it.track.id }
        val reordered = organizeMagicDjFlow(rawScored.map { it.track }, currentIndex = 0)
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

        val scoredCandidates = tracks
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
                val vibeDist = VibeAnalyzer.vibeVectorDistance(seedProfile, candProfile)
                val vibeSimilarity = (1.0 - vibeDist) * 44.0 +
                    if (seedProfile.primaryVibe == candProfile.primaryVibe) 12.0 else 0.0
                val tempoCompat = VibeAnalyzer.tempoCompatibility(seedProfile.effectiveBpm, candProfile.effectiveBpm) *
                    if (seedProfile.hasTaggedBpm && candProfile.hasTaggedBpm) 0.9 else 0.45

                val baseSim = VibeAnalyzer.similarityScore(
                    seed = seed,
                    candidate = cand,
                    seedProfile = seedProfile,
                    candProfile = candProfile,
                    seedArtists = seedArtists,
                    candArtists = candArtists
                )

                var finalScore = when (config.blendMode) {
                    VibeRadioBlendMode.STRICT_VIBE -> (vibeSimilarity * 1.35) + (keyCompat * 0.95) + tempoCompat + (baseSim * 0.35)
                    VibeRadioBlendMode.BALANCED_RADIO -> baseSim + (vibeSimilarity * 0.45) + (keyCompat * 0.35)
                    VibeRadioBlendMode.DISCOVERY_DRIFT -> {
                        val sameArtistPenalty = if (seedArtists.any { it in candArtists }) -18.0 else 10.0
                        (vibeSimilarity * 0.85) + (keyCompat * 0.5) + (baseSim * 0.55) + sameArtistPenalty
                    }
                }

                if (!config.preferGenreAffinity) {
                    val sGenre = seed.genre.trim().lowercase()
                    val cGenre = cand.genre.trim().lowercase()
                    if (sGenre.isNotEmpty() && sGenre == cGenre) finalScore -= 12.0
                }
                if (!config.preferEraAffinity && seed.year > 1900 && cand.year > 1900 && abs(seed.year - cand.year) <= 4) {
                    finalScore -= 6.0
                }

                val trans = describeTransition(seedProfile, candProfile)
                val reason = buildString {
                    append(candProfile.primaryVibe.shortLabel)
                    if (trans.label.isNotBlank()) {
                        append(" • ")
                        append(trans.label)
                    } else if (candProfile.effectiveBpm > 0) {
                        append(" • ${candProfile.effectiveBpm} BPM")
                    }
                }
                ScoredVibeTrack(cand, candProfile, finalScore, reason)
            }
            .sortedByDescending { it.score }
            .take((cap - 1).coerceAtLeast(0))
            .toList()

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
            currentIndex = 0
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
        val genreNeedle = config.genreFilter.trim().lowercase()
        val cap = config.maxTracks.coerceIn(5, 200)

        val matched = tracks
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
                    val gText = t.genre.trim().lowercase()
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

                val midEnergy = (config.minEnergyPct + config.maxEnergyPct) / 200f
                val midValence = (config.minValencePct + config.maxValencePct) / 200f
                val centerProximity = (2.0 - abs(p.energy - midEnergy) - abs(p.valence - midValence)) * 20.0
                val favoriteBoost = if (t.isFavorite) 6.0 else 0.0
                val taggedBoost = (if (p.hasTaggedBpm) 5.0 else 0.0) + (if (p.keyInfo != null) 5.0 else 0.0)
                val totalScore = centerProximity + keyBonus + favoriteBoost + taggedBoost

                val reason = buildString {
                    append(p.primaryVibe.shortLabel)
                    p.keyInfo?.let { append(" • ${it.camelotCode}") }
                    if (p.effectiveBpm > 0) append(" • ${p.effectiveBpm} BPM")
                    append(" • E${ePct}%")
                }
                ScoredVibeTrack(t, p, totalScore, reason)
            }
            .sortedByDescending { it.score }
            .take(cap)
            .toList()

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
        val parts = mutableListOf<String>()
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
        val isSmooth = harmonicScore >= 12.0 || (b1 > 0 && b2 > 0 && VibeAnalyzer.tempoCompatibility(b1, b2) >= 12.0)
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
