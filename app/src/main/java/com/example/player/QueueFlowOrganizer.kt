package com.example.player

import com.example.data.db.TrackEntity
import java.util.IdentityHashMap
import kotlin.math.abs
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
    DEEP_FOCUS("deep_focus", "Deep Focus", "Steady ambient & instrumental flow"),
    HI_RES_AUDIOPHILE("audiophile", "Audiophile Showcase", "Lossless & highest-bitrate masters"),
    HIDDEN_GEMS("hidden_gems", "Hidden Gems", "Unplayed & deep-cut discoveries"),
    ROULETTE("roulette", "Surprise Roulette", "Fresh artist-balanced library mix")
}

object QueueFlowOrganizer {

    private val LOSSLESS_FORMATS = setOf("FLAC", "ALAC", "WAV", "AIFF", "APE", "DSD")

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

    fun buildQuickVibeQueue(
        preset: QuickVibePreset,
        tracks: List<TrackEntity>,
        seedTrack: TrackEntity? = null,
        limit: Int = 35,
        random: Random = Random.Default
    ): List<TrackEntity> {
        if (tracks.isEmpty()) return emptyList()
        val targetCount = limit.coerceAtLeast(1)
        val poolCount = (targetCount + (targetCount / 3)).coerceAtLeast(targetCount)

        val candidates: List<TrackEntity> = when (preset) {
            QuickVibePreset.HARMONIC_MATCH -> {
                val anchor = seedTrack
                    ?: tracks.maxByOrNull { t ->
                        val p = VibeAnalyzer.analyze(t)
                        (if (p.keyInfo != null) 4 else 0) +
                            (if (p.hasTaggedBpm) 3 else 0) +
                            (if (t.isFavorite) 2 else 0) +
                            t.playCount.coerceAtMost(5)
                    }
                    ?: tracks.first()
                val anchorProfile = VibeAnalyzer.analyze(anchor)
                val anchorArtists = primaryArtistKey(anchor).let { if (it.isEmpty()) emptySet() else setOf(it) }
                val ranked = tracks
                    .filter { it.id != anchor.id || tracks.size == 1 }
                    .map { cand ->
                        val candProfile = VibeAnalyzer.analyze(cand)
                        val candArtists = primaryArtistKey(cand).let { if (it.isEmpty()) emptySet() else setOf(it) }
                        val s = VibeAnalyzer.similarityScore(
                            seed = anchor,
                            candidate = cand,
                            seedProfile = anchorProfile,
                            candProfile = candProfile,
                            seedArtists = anchorArtists,
                            candArtists = candArtists
                        ) + random.nextDouble(0.0, 2.5)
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
                        // Allow half-time 70-84 BPM heavy bass genres (trap/dubstep) if energy is already high
                        if (p.energy < 0.65f) score -= 20.0
                    }
                    if (t.playCount > 0 && t.skipCount == 0) score += 6.0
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
                    score += random.nextDouble(0.0, 3.5)
                    t to score
                }
                scored.sortedByDescending { it.second }.take(targetCount).map { it.first }
            }

            QuickVibePreset.HI_RES_AUDIOPHILE -> {
                val scored = tracks.map { t ->
                    var score = 0.0
                    if (t.format.uppercase() in LOSSLESS_FORMATS) score += 60.0
                    if (t.bitDepth >= 24) score += 25.0
                    if (t.sampleRateHz >= 48_000) score += 15.0
                    score += (t.bitrateKbps / 320.0).coerceIn(0.0, 4.0) * 8.0
                    score += random.nextDouble(0.0, 4.0)
                    t to score
                }
                scored.sortedByDescending { it.second }.take(targetCount).map { it.first }
            }

            QuickVibePreset.HIDDEN_GEMS -> {
                tracks
                    .sortedWith(
                        compareBy<TrackEntity> { it.playCount }
                            .thenBy { it.skipCount }
                            .thenByDescending { it.rating }
                    )
                    .take(poolCount)
                    .shuffled(random)
            }

            QuickVibePreset.ROULETTE -> {
                tracks.shuffled(random)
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
}
