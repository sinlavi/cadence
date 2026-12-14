package com.example.player

import com.example.core.model.SmartCondition
import com.example.core.model.SmartField
import com.example.core.model.SmartOperator
import com.example.data.db.TrackEntity
import java.util.IdentityHashMap
import java.util.Locale
import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object QueueFlowOrganizer {

    private val LOSSLESS_FORMATS = setOf("FLAC", "ALAC", "WAV", "AIFF", "APE", "DSD")

    val HARMONIC_FILTER_FIELDS: Set<SmartField> = setOf(
        SmartField.CAMELOT_KEY,
        SmartField.MUSICAL_KEY,
        SmartField.BPM,
        SmartField.EFFECTIVE_BPM
    )

    private val ALL_CAMELOT_CODES: List<MusicalKeyInfo> by lazy {
        (1..12).flatMap { n -> listOf("${n}A", "${n}B") }
            .mapNotNull { MusicalKeyInfo.parse(it) }
    }

    fun compatibleCamelotCodes(
        anchorCamelotCode: String,
        includeNeighbors: Boolean = true,
        minCompat: Double = 12.0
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

    fun resetHarmonicFilterCondition(cond: SmartCondition): SmartCondition {
        if (cond.field !in HARMONIC_FILTER_FIELDS) return cond
        return when (cond.field) {
            SmartField.CAMELOT_KEY, SmartField.MUSICAL_KEY -> cond.copy(value = "", secondValue = "")
            SmartField.BPM, SmartField.EFFECTIVE_BPM -> {
                if (cond.operator == SmartOperator.BETWEEN) cond.copy(value = "0", secondValue = "220")
                else cond.copy(value = "", secondValue = "")
            }
            else -> cond
        }
    }

    fun applyHarmonicSeedToCondition(cond: SmartCondition, seedTrack: TrackEntity): SmartCondition {
        if (cond.field !in HARMONIC_FILTER_FIELDS) return cond
        return when (cond.field) {
            SmartField.CAMELOT_KEY -> {
                val keyCode = MusicalKeyInfo.parse(seedTrack.musicalKey)?.camelotCode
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
            SmartField.MUSICAL_KEY -> {
                val keyInfo = MusicalKeyInfo.parse(seedTrack.musicalKey)
                if (keyInfo == null) {
                    cond.copy(value = "", secondValue = "")
                } else {
                    val multiOp = cond.operator in setOf(SmartOperator.IS_ANY_OF, SmartOperator.IS_NONE_OF)
                    val labels = if (multiOp) {
                        compatibleCamelotCodes(keyInfo.camelotCode, includeNeighbors = true)
                            .split(",")
                            .mapNotNull { MusicalKeyInfo.parse(it.trim())?.standardLabel }
                            .distinct()
                            .joinToString(", ")
                    } else {
                        keyInfo.standardLabel
                    }
                    cond.copy(value = labels, secondValue = "")
                }
            }
            SmartField.BPM, SmartField.EFFECTIVE_BPM -> {
                val bpm = seedTrack.bpm.takeIf { it in 35..260 } ?: 0
                if (bpm <= 0) {
                    if (cond.operator == SmartOperator.BETWEEN) cond.copy(value = "0", secondValue = "220")
                    else cond.copy(value = "", secondValue = "")
                } else {
                    val delta = max(6, (bpm * 0.08f).roundToInt())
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
        val seedIdStr = seedTrack.id.toString()
        return conditions.map { cond ->
            when (cond.field) {
                SmartField.HARMONIC_SEED -> cond.copy(value = seedIdStr)
                in HARMONIC_FILTER_FIELDS -> applyHarmonicSeedToCondition(cond, seedTrack)
                else -> cond
            }
        }
    }

    /**
     * Configures interactive Harmony Search strictly around [seedTrack]'s Camelot wheel key and BPM
     * without adding Vibe or genre filters, leaving manual key/BPM filters open until the user narrows them.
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
        val seedIdStr = seedTrack.id.toString()
        return conditions.map { cond ->
            when (cond.field) {
                SmartField.HARMONIC_SEED -> cond.copy(value = seedIdStr)
                SmartField.CAMELOT_KEY, SmartField.MUSICAL_KEY -> cond.copy(value = "", secondValue = "")
                SmartField.BPM, SmartField.EFFECTIVE_BPM -> {
                    if (cond.operator == SmartOperator.BETWEEN) cond.copy(value = "0", secondValue = "220")
                    else cond.copy(value = "", secondValue = "")
                }
                else -> resetHarmonicFilterCondition(cond)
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
                    if (sameArtistCount > 1 && sameArtistCount * 2 >= remaining.size) {
                        score += 95.0
                    } else if (sameArtistCount > 1) {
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
     * Conventional harmonic mixing score based purely on Camelot Wheel compatibility and BPM
     * (including 2:1 / 1:2 half/double-time). Uses zero vibe, mood, or genre signals.
     */
    fun camelotBpmCompatibilityScore(seed: TrackEntity, cand: TrackEntity): Double {
        val seedKey = MusicalKeyInfo.parse(seed.musicalKey)
        val candKey = MusicalKeyInfo.parse(cand.musicalKey)
        val seedBpm = seed.bpm.takeIf { it in 35..260 } ?: 0
        val candBpm = cand.bpm.takeIf { it in 35..260 } ?: 0

        var score = 0.0
        score += when {
            seedKey != null && candKey != null -> MusicalKeyInfo.harmonicCompatibility(seedKey, candKey) * 1.4
            seedKey != null && candKey == null -> -14.0
            candKey != null -> 2.0
            else -> 0.0
        }
        score += when {
            seedBpm > 0 && candBpm > 0 -> VibeAnalyzer.tempoCompatibility(seedBpm, candBpm) * 1.3
            seedBpm > 0 && candBpm == 0 -> -12.0
            candBpm > 0 -> 2.0
            else -> 0.0
        }

        val sAlbum = normalizeAlbumKey(seed)
        val cAlbum = normalizeAlbumKey(cand)
        if (sAlbum.isNotEmpty() && sAlbum == cAlbum) {
            score -= 4.0
        }
        return score
    }

    /**
     * Smooths DJ transition order purely by Camelot Wheel modulation + log-BPM continuity
     * (plus light back-to-back artist spacing), completely independent of vibe or genre.
     */
    fun organizeHarmonicCamelotBpmFlow(
        tracks: List<TrackEntity>,
        currentIndex: Int = 0,
        seedAnchor: TrackEntity? = null
    ): List<TrackEntity> {
        if (tracks.size <= 2) return tracks
        val safeCurrentIdx = currentIndex.coerceIn(-1, tracks.lastIndex)
        if (safeCurrentIdx >= tracks.lastIndex - 1) return tracks

        val pinned = if (safeCurrentIdx >= 0) tracks.take(safeCurrentIdx + 1) else emptyList()
        val remaining = if (safeCurrentIdx >= 0) tracks.drop(safeCurrentIdx + 1).toMutableList() else tracks.toMutableList()
        if (remaining.size <= 1) return tracks

        val keyByIdentity = IdentityHashMap<TrackEntity, MusicalKeyInfo?>(tracks.size)
        val bpmByIdentity = IdentityHashMap<TrackEntity, Int>(tracks.size)
        val artistByIdentity = IdentityHashMap<TrackEntity, String>(tracks.size)
        for (t in tracks) {
            keyByIdentity[t] = MusicalKeyInfo.parse(t.musicalKey)
            bpmByIdentity[t] = t.bpm.takeIf { it in 35..260 } ?: 0
            artistByIdentity[t] = primaryArtistKey(t)
        }
        val anchorKey = seedAnchor?.let { MusicalKeyInfo.parse(it.musicalKey) }
        val anchorBpm = seedAnchor?.bpm?.takeIf { it in 35..260 } ?: 0

        val result = ArrayList<TrackEntity>(tracks.size)
        result.addAll(pinned)
        var prev1: TrackEntity? = pinned.lastOrNull()

        while (remaining.isNotEmpty()) {
            val prevKey = prev1?.let { keyByIdentity[it] }
            val prevBpm = prev1?.let { bpmByIdentity[it] } ?: 0
            val prevArtist = prev1?.let { artistByIdentity[it] }.orEmpty()

            var bestIdx = 0
            var bestScore = Double.NEGATIVE_INFINITY
            for (i in 0 until remaining.size) {
                val cand = remaining[i]
                val candKey = keyByIdentity[cand]
                val candBpm = bpmByIdentity[cand] ?: 0
                val candArtist = artistByIdentity[cand].orEmpty()

                var score = 0.0
                if (prev1 != null) {
                    if (prevKey != null && candKey != null) {
                        score += MusicalKeyInfo.harmonicCompatibility(prevKey, candKey) * 1.4
                    } else if (prevKey != null && candKey == null) {
                        score -= 10.0
                    }
                    if (prevBpm > 0 && candBpm > 0) {
                        score += VibeAnalyzer.tempoCompatibility(prevBpm, candBpm) * 1.3
                    } else if (prevBpm > 0 && candBpm == 0) {
                        score -= 8.0
                    }
                }
                if (seedAnchor != null) {
                    if (anchorKey != null && candKey != null) {
                        score += MusicalKeyInfo.harmonicCompatibility(anchorKey, candKey) * 0.45
                    }
                    if (anchorBpm > 0 && candBpm > 0) {
                        score += VibeAnalyzer.tempoCompatibility(anchorBpm, candBpm) * 0.40
                    }
                }
                if (prevArtist.isNotEmpty() && candArtist == prevArtist) {
                    score -= 22.0
                }
                if (score > bestScore) {
                    bestScore = score
                    bestIdx = i
                }
            }
            val chosen = remaining.removeAt(bestIdx)
            result.add(chosen)
            prev1 = chosen
        }
        return result
    }

    /**
     * Sorts Harmony Search results strictly by Camelot Wheel key compatibility and BPM
     * (including 2:1 / 1:2 half/double-time) with light album diversity tie-breaking.
     */
    fun rankForHarmonicSeed(
        tracks: List<TrackEntity>,
        seedTrack: TrackEntity,
        applyDjFlow: Boolean = true
    ): List<TrackEntity> {
        if (tracks.size <= 1) return tracks
        val seedAlbumKey = normalizeAlbumKey(seedTrack)
        val hasSeedInList = tracks.any { it.id == seedTrack.id }

        val candPool = tracks
            .asSequence()
            .filter { it.id != seedTrack.id }
            .map { cand ->
                val rawSim = camelotBpmCompatibilityScore(seedTrack, cand)
                DiversityCandidate(
                    item = cand,
                    baseScore = rawSim,
                    albumKey = normalizeAlbumKey(cand),
                    artistKey = primaryArtistKey(cand)
                )
            }
            .toList()

        val rankedOthers = selectDiverseTopCandidates(
            candidates = candPool,
            limit = candPool.size,
            seedAlbumKey = seedAlbumKey,
            albumRepeatPenalty = 6.0,
            seedAlbumPenalty = 6.0,
            artistRepeatPenalty = 4.0
        )

        val combined = if (hasSeedInList) listOf(seedTrack) + rankedOthers else rankedOthers
        return if (applyDjFlow && combined.size > 2) {
            organizeHarmonicCamelotBpmFlow(combined, currentIndex = 0, seedAnchor = seedTrack)
        } else {
            combined
        }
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

    private fun relatedArtistKeys(track: TrackEntity, includeCollaborators: Boolean): Set<String> {
        val raw = if (includeCollaborators) {
            val parts = com.example.core.util.TextNormalizer.splitArtistNamesIfEnabled(track.artist, true) +
                com.example.core.util.TextNormalizer.splitArtistNamesIfEnabled(track.albumArtist, true)
            parts
        } else {
            val primary = primaryArtistKey(track)
            if (primary.isNotEmpty()) listOf(primary) else listOf(track.artist)
        }
        return raw
            .map { com.example.core.util.TextNormalizer.normalizeForSearch(it) }
            .filter { it.isNotBlank() && it != "unknown artist" && it != "various artists" && it != "va" }
            .toSet()
    }

    private fun isTokenSubArtistMatch(seedKey: String, candArtistNorm: String): Boolean {
        if (seedKey.isEmpty() || candArtistNorm.isEmpty()) return false
        if (seedKey == candArtistNorm) return true
        val idx = candArtistNorm.indexOf(seedKey)
        if (idx < 0) return false
        val leftOk = idx == 0 || !candArtistNorm[idx - 1].isLetterOrDigit()
        val end = idx + seedKey.length
        val rightOk = end == candArtistNorm.length || !candArtistNorm[end].isLetterOrDigit()
        return leftOk && rightOk
    }

    /**
     * Radio: ignores genre, style, Camelot key, and BPM entirely.
     * Selects other tracks related to the seed track's artist(s) and orders them strictly
     * by descending emotional mood proximity ([VibeAnalyzer.moodProximity01]) to [seed].
     */
    fun buildVibeRadioTracks(
        seed: TrackEntity,
        tracks: List<TrackEntity>,
        config: VibeRadioConfig = VibeRadioConfig(),
        @Suppress("UNUSED_PARAMETER") splitArtistsEnabled: Boolean = true
    ): List<ScoredVibeTrack> {
        if (tracks.isEmpty()) return emptyList()
        val seedProfile = VibeAnalyzer.analyze(seed)
        val seedArtistSet = relatedArtistKeys(seed, includeCollaborators = config.includeCollaborators)
        val cap = config.maxTracks.coerceIn(5, 100)

        val candidates = if (seedArtistSet.isEmpty()) {
            emptyList()
        } else {
            tracks
                .asSequence()
                .filter { it.id != seed.id && !WhiteNoiseEngine.isWhiteNoiseTrack(it) }
                .mapNotNull { cand ->
                    val candArtists = relatedArtistKeys(cand, includeCollaborators = config.includeCollaborators)
                    val candNormFull = com.example.core.util.TextNormalizer.normalizeForSearch(cand.artist)
                    val matchesArtist = candArtists.any { it in seedArtistSet } ||
                        (config.includeCollaborators && seedArtistSet.any { sk -> isTokenSubArtistMatch(sk, candNormFull) })
                    if (!matchesArtist) return@mapNotNull null

                    val moodSim = VibeAnalyzer.moodProximity01(seed, cand)
                    val pct = (moodSim * 100f).roundToInt()
                    val candProfile = VibeAnalyzer.analyze(cand)
                    ScoredVibeTrack(
                        track = cand,
                        profile = candProfile,
                        score = moodSim * 100.0,
                        reason = "$pct% mood match • ${cand.artist}"
                    )
                }
                .sortedWith(
                    compareByDescending<ScoredVibeTrack> { it.score }
                        .thenByDescending { it.track.isFavorite }
                        .thenByDescending { it.track.rating }
                        .thenByDescending { it.track.playCount }
                        .thenBy { it.track.title.lowercase(Locale.ROOT) }
                )
                .take((cap - 1).coerceAtLeast(0))
                .toList()
        }

        val seedEntry = ScoredVibeTrack(
            track = seed,
            profile = seedProfile,
            score = 100.0,
            reason = "Radio Seed • ${seed.artist}"
        )
        return listOf(seedEntry) + candidates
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
data class VibeRadioConfig(
    val includeCollaborators: Boolean = true,
    val maxTracks: Int = 30
)

data class VibeTransitionInfo(
    val label: String,
    val harmonicScore: Double,
    val isSmooth: Boolean
)
