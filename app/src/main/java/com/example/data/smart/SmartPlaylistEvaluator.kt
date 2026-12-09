package com.example.data.smart

import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import com.example.core.model.LibraryFilter
import com.example.core.model.SmartCombinator
import com.example.core.model.SmartCondition
import com.example.core.model.SmartField
import com.example.core.model.SmartFieldKind
import com.example.core.model.SmartOperator
import com.example.core.model.SmartPlaylistDefinition
import com.example.core.model.SmartRuleGroup
import com.example.core.model.SmartSortSpec
import com.example.core.model.SortDirection
import com.example.core.model.SortField
import com.example.core.util.TextNormalizer
import com.example.data.db.SmartPlaylistEntity
import com.example.data.db.TrackEntity
import com.example.player.MusicalKeyInfo
import com.example.player.TrackVibeProfile
import com.example.player.VibeAnalyzer
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.IdentityHashMap
import java.util.UUID
import kotlin.math.roundToInt

object SmartPlaylistEvaluator {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun parseDefinition(definitionJson: String): SmartPlaylistDefinition {
        return runCatching { json.decodeFromString<SmartPlaylistDefinition>(definitionJson) }
            .getOrDefault(SmartPlaylistDefinition())
    }

    fun encodeDefinition(def: SmartPlaylistDefinition): String = json.encodeToString(def)

    fun buildSmartPlaylistQuery(definition: SmartPlaylistDefinition, nowMs: Long = System.currentTimeMillis()): SupportSQLiteQuery {
        val args = ArrayList<Any>(8)
        val sb = StringBuilder(224)
        sb.append("SELECT * FROM tracks WHERE isAvailable = 1")
        val beforeWhere = sb.length
        sb.append(" AND (")
        val wroteAny = appendCompiledGroup(definition.rootGroup, sb, args, nowMs)
        if (!wroteAny) {
            sb.setLength(beforeWhere)
        } else {
            sb.append(')')
        }
        sb.append(" ORDER BY ")
        appendOrderByClause(definition.sorts, sb)
        sb.append(" LIMIT ").append(definition.maxResults.coerceIn(1, 10_000))
        return SimpleSQLiteQuery(sb.toString(), args.toTypedArray())
    }

    private val COMPUTED_VIBE_FIELDS = setOf(
        SmartField.HARMONIC_SEED,
        SmartField.PRIMARY_VIBE,
        SmartField.CAMELOT_KEY,
        SmartField.EFFECTIVE_BPM,
        SmartField.VIBE_ENERGY,
        SmartField.VIBE_VALENCE,
        SmartField.VIBE_GROOVE,
        SmartField.VIBE_ACOUSTICNESS,
        SmartField.VIBE_NOCTURNAL
    )

    fun requiresInMemoryEvaluation(definition: SmartPlaylistDefinition): Boolean =
        groupRequiresInMemoryEvaluation(definition.rootGroup)

    private fun groupRequiresInMemoryEvaluation(group: SmartRuleGroup): Boolean {
        if (group.conditions.any { it.field in COMPUTED_VIBE_FIELDS }) return true
        return group.childGroups.any { groupRequiresInMemoryEvaluation(it) }
    }

    private val LOSSLESS_FORMATS_SET = hashSetOf(
        "FLAC", "ALAC", "WAV", "AIFF", "APE", "WV", "DSD", "DSF", "DFF"
    )

    private class CompiledCondition(
        val cond: SmartCondition,
        val needle: String,
        val normNeedle: String,
        val normTokens: List<String>,
        val tokenList: List<String>,
        val n1: Double,
        val n2: Double,
        val lowBound: Double,
        val highBound: Double
    )

    private class CompiledRuleGroup(
        val combinator: SmartCombinator,
        val conditions: List<CompiledCondition>,
        val childGroups: List<CompiledRuleGroup>
    )

    private fun compileInMemoryGroup(group: SmartRuleGroup): CompiledRuleGroup {
        val compiledConds = if (group.conditions.isEmpty()) {
            emptyList()
        } else {
            ArrayList<CompiledCondition>(group.conditions.size).apply {
                for (cond in group.conditions) {
                    val needle = cond.value.trim()
                    val isText = cond.field.kind == SmartFieldKind.TEXT
                    val needsNorm = isText && (cond.operator == SmartOperator.CONTAINS || cond.operator == SmartOperator.NOT_CONTAINS)
                    val normNeedle = if (needsNorm && needle.isNotEmpty()) TextNormalizer.normalizeForSearch(needle) else ""
                    val normTokens = if (normNeedle.isNotEmpty()) TextNormalizer.splitSearchTokens(normNeedle) else emptyList()
                    val tokenList = if (isText && (cond.operator == SmartOperator.IS_ANY_OF || cond.operator == SmartOperator.IS_NONE_OF)) {
                        parseTokenList(cond.value)
                    } else {
                        emptyList()
                    }
                    val n1 = if (cond.field.kind == SmartFieldKind.NUMBER) cond.value.toDoubleOrNull() ?: 0.0 else 0.0
                    val n2 = if (cond.field.kind == SmartFieldKind.NUMBER) cond.secondValue.toDoubleOrNull() ?: n1 else 0.0
                    add(
                        CompiledCondition(
                            cond = cond,
                            needle = needle,
                            normNeedle = normNeedle,
                            normTokens = normTokens,
                            tokenList = tokenList,
                            n1 = n1,
                            n2 = n2,
                            lowBound = minOf(n1, n2),
                            highBound = maxOf(n1, n2)
                        )
                    )
                }
            }
        }
        val compiledChildren = if (group.childGroups.isEmpty()) {
            emptyList()
        } else {
            group.childGroups.map { compileInMemoryGroup(it) }
        }
        return CompiledRuleGroup(group.combinator, compiledConds, compiledChildren)
    }

    fun evaluateInMemory(
        tracks: List<TrackEntity>,
        definition: SmartPlaylistDefinition,
        nowMs: Long = System.currentTimeMillis()
    ): List<TrackEntity> {
        if (tracks.isEmpty()) return emptyList()
        val compiledRoot = compileInMemoryGroup(definition.rootGroup)
        val inMemoryNeeded = requiresInMemoryEvaluation(definition)
        val vibeCache: IdentityHashMap<TrackEntity, TrackVibeProfile>? =
            if (inMemoryNeeded) IdentityHashMap(minOf(tracks.size, 512)) else null
        val trackById: Map<Long, TrackEntity>? =
            if (inMemoryNeeded) tracks.associateBy { it.id } else null
        val nowSec = nowMs / 1000L
        val filtered = ArrayList<TrackEntity>(minOf(tracks.size, 256))
        for (i in 0 until tracks.size) {
            val track = tracks[i]
            if (track.isAvailable && matchesCompiledGroup(track, compiledRoot, nowMs, nowSec, vibeCache, trackById)) {
                filtered.add(track)
            }
        }
        val limit = definition.maxResults.coerceIn(1, 10_000)
        if (filtered.isEmpty()) return emptyList()
        return sortInMemory(filtered, definition.sorts, limit)
    }

    private fun resolveVibeProfile(
        track: TrackEntity,
        vibeCache: IdentityHashMap<TrackEntity, TrackVibeProfile>?
    ): TrackVibeProfile {
        if (vibeCache == null) return VibeAnalyzer.analyze(track)
        return vibeCache.getOrPut(track) { VibeAnalyzer.analyze(track) }
    }

    private fun matchesCompiledGroup(
        track: TrackEntity,
        group: CompiledRuleGroup,
        nowMs: Long,
        nowSec: Long,
        vibeCache: IdentityHashMap<TrackEntity, TrackVibeProfile>?,
        trackById: Map<Long, TrackEntity>?
    ): Boolean {
        val condCount = group.conditions.size
        val childCount = group.childGroups.size
        if (condCount == 0 && childCount == 0) return true
        if (group.combinator == SmartCombinator.ALL) {
            for (i in 0 until condCount) {
                val cc = group.conditions[i]
                val matched = matchesCompiledCondition(track, cc, nowMs, nowSec, vibeCache, trackById)
                val effective = if (cc.cond.exclude) !matched else matched
                if (!effective) return false
            }
            for (i in 0 until childCount) {
                if (!matchesCompiledGroup(track, group.childGroups[i], nowMs, nowSec, vibeCache, trackById)) return false
            }
            return true
        } else {
            for (i in 0 until condCount) {
                val cc = group.conditions[i]
                val matched = matchesCompiledCondition(track, cc, nowMs, nowSec, vibeCache, trackById)
                val effective = if (cc.cond.exclude) !matched else matched
                if (effective) return true
            }
            for (i in 0 until childCount) {
                if (matchesCompiledGroup(track, group.childGroups[i], nowMs, nowSec, vibeCache, trackById)) return true
            }
            return false
        }
    }

    private fun parseTokenList(value: String): List<String> {
        if (value.isEmpty()) return emptyList()
        if (value.indexOf(',') < 0 && value.indexOf(';') < 0) {
            val t = value.trim()
            return if (t.isEmpty()) emptyList() else listOf(t)
        }
        val out = ArrayList<String>(4)
        val seen = HashSet<String>(8)
        val len = value.length
        var start = 0
        while (start <= len) {
            var end = start
            while (end < len && value[end] != ',' && value[end] != ';') end++
            var s = start
            var e = end
            while (s < e && value[s] <= ' ') s++
            while (e > s && value[e - 1] <= ' ') e--
            if (s < e) {
                val tok = value.substring(s, e)
                if (seen.add(tok.lowercase(java.util.Locale.ROOT))) {
                    out.add(tok)
                }
            }
            if (end == len) break
            start = end + 1
        }
        return out
    }

    private fun isLosslessOrHiRes(track: TrackEntity): Boolean {
        if (track.bitDepth >= 24 || track.sampleRateHz >= 48_000) return true
        val raw = track.format
        if (raw.isEmpty()) return false
        val trimmed = raw.trim()
        return when (trimmed.length) {
            2 -> trimmed.equals("WV", ignoreCase = true)
            3 -> trimmed.equals("WAV", ignoreCase = true) ||
                trimmed.equals("APE", ignoreCase = true) ||
                trimmed.equals("DSD", ignoreCase = true) ||
                trimmed.equals("DSF", ignoreCase = true) ||
                trimmed.equals("DFF", ignoreCase = true)
            4 -> trimmed.equals("FLAC", ignoreCase = true) ||
                trimmed.equals("ALAC", ignoreCase = true) ||
                trimmed.equals("AIFF", ignoreCase = true)
            else -> trimmed.uppercase() in LOSSLESS_FORMATS_SET
        }
    }

    private fun isPureAscii(s: String): Boolean {
        for (i in 0 until s.length) {
            if (s[i].code >= 128) return false
        }
        return true
    }

    private fun isAsciiSingleToken(s: String): Boolean {
        for (i in 0 until s.length) {
            val c = s[i]
            if (c.code >= 128 || c == ' ') return false
        }
        return true
    }

    private fun matchesCompiledCondition(
        track: TrackEntity,
        cc: CompiledCondition,
        nowMs: Long,
        nowSec: Long,
        vibeCache: IdentityHashMap<TrackEntity, TrackVibeProfile>?,
        trackById: Map<Long, TrackEntity>?
    ): Boolean {
        val cond = cc.cond
        return when (cond.field.kind) {
            SmartFieldKind.PRESENCE_BOOL -> {
                val present = when (cond.field) {
                    SmartField.LYRICS -> track.hasLyrics
                    SmartField.ARTWORK -> track.hasEmbeddedArtwork || !track.artworkUri.isNullOrBlank()
                    SmartField.HAS_REPLAY_GAIN -> track.replayGainTrackDb != null || track.replayGainAlbumDb != null
                    SmartField.HAS_CUSTOM_SPEED -> {
                        val spd = track.perTrackSpeed
                        spd != null && kotlin.math.abs(spd - 1.0f) > 0.01f
                    }
                    else -> false
                }
                when (cond.operator) {
                    SmartOperator.IS_TRUE, SmartOperator.IS_NOT_EMPTY -> present
                    SmartOperator.IS_FALSE, SmartOperator.IS_EMPTY -> !present
                    else -> present
                }
            }
            SmartFieldKind.BOOL -> {
                val flag = when (cond.field) {
                    SmartField.FAVORITE -> track.isFavorite
                    SmartField.IS_COMPILATION -> track.isCompilation
                    SmartField.IS_LOSSLESS -> isLosslessOrHiRes(track)
                    SmartField.IN_PROGRESS -> track.lastResumePosMs > 0L
                    else -> false
                }
                when (cond.operator) {
                    SmartOperator.IS_TRUE -> flag
                    SmartOperator.IS_FALSE -> !flag
                    else -> flag
                }
            }
            SmartFieldKind.TEXT -> {
                if (cond.field == SmartField.HARMONIC_SEED) {
                    if (cond.operator == SmartOperator.IS_EMPTY) return cc.needle.isBlank()
                    if (cond.operator == SmartOperator.IS_NOT_EMPTY) return cc.needle.isNotBlank()
                    if (cc.needle.isBlank()) return true
                    val seedId = cc.needle.toLongOrNull() ?: return true
                    val seedTrack = trackById?.get(seedId) ?: return false
                    if (track.id == seedTrack.id) return true
                    val seedProfile = resolveVibeProfile(seedTrack, vibeCache)
                    val candProfile = resolveVibeProfile(track, vibeCache)
                    val keyCompat = MusicalKeyInfo.harmonicCompatibility(seedProfile.keyInfo, candProfile.keyInfo)
                    val bpmCompat = VibeAnalyzer.tempoCompatibility(seedProfile.effectiveBpm, candProfile.effectiveBpm)
                    val vibeDist = VibeAnalyzer.vibeVectorDistance(seedProfile, candProfile)
                    val cohesion = VibeAnalyzer.cohesionScore(seedProfile, candProfile)
                    val sameAlbum = seedTrack.album.isNotBlank() &&
                        track.album.isNotBlank() &&
                        !seedTrack.album.equals("Unknown Album", ignoreCase = true) &&
                        seedTrack.album.equals(track.album, ignoreCase = true)
                    val sameAlbumUnverified = sameAlbum &&
                        candProfile.keyInfo == null &&
                        !candProfile.hasTaggedBpm
                    if (sameAlbumUnverified && (seedProfile.keyInfo != null || seedProfile.hasTaggedBpm)) {
                        return false
                    }

                    val dEnergy = kotlin.math.abs(seedProfile.energy - candProfile.energy)
                    val dValence = kotlin.math.abs(seedProfile.valence - candProfile.valence)
                    val dNocturnal = kotlin.math.abs(seedProfile.nocturnal - candProfile.nocturnal)
                    val dAcoustic = kotlin.math.abs(seedProfile.acousticness - candProfile.acousticness)

                    return if (cond.operator == SmartOperator.IS_ANY_OF) {
                        val keyOk = when {
                            seedProfile.keyInfo == null -> true
                            candProfile.keyInfo != null -> keyCompat >= 12.0
                            sameAlbum -> false
                            else -> cohesion >= 0.58f
                        }
                        val bpmOk = seedProfile.effectiveBpm <= 0 || candProfile.effectiveBpm <= 0 || bpmCompat >= 6.0
                        val vibeOk = cohesion >= 0.54f && (seedProfile.primaryVibe == candProfile.primaryVibe || vibeDist <= 0.35f)
                        val harmonicPath = keyOk && bpmOk && vibeOk

                        val noTempoExplosion = !seedProfile.hasTaggedBpm || !candProfile.hasTaggedBpm || bpmCompat >= -8.0
                        val moodTwinPath = !sameAlbumUnverified &&
                            vibeDist <= 0.27f &&
                            dEnergy <= 0.25f &&
                            dValence <= 0.28f &&
                            dNocturnal <= 0.32f &&
                            noTempoExplosion

                        harmonicPath || moodTwinPath
                    } else {
                        val keyOk = when {
                            seedProfile.keyInfo == null -> true
                            candProfile.keyInfo != null -> keyCompat >= 16.0
                            sameAlbum -> false
                            else -> candProfile.hasTaggedBpm && bpmCompat >= 16.0 && cohesion >= 0.70f
                        }
                        val bpmOk = when {
                            seedProfile.effectiveBpm <= 0 -> true
                            candProfile.hasTaggedBpm -> bpmCompat >= 12.0
                            seedProfile.hasTaggedBpm && sameAlbum -> false
                            candProfile.effectiveBpm > 0 -> bpmCompat >= 14.0 && cohesion >= 0.64f
                            else -> cohesion >= 0.70f
                        }
                        val vibeOk = cohesion >= 0.60f && (seedProfile.primaryVibe == candProfile.primaryVibe || vibeDist <= 0.30f)
                        val harmonicPath = keyOk && bpmOk && vibeOk

                        // Psychoacoustic Feel Twin path: surfaces tracks with virtually identical emotional feel
                        // even when their tonal key isn't strictly adjacent or tempo sits slightly outside DJ beatmatch range.
                        val noTempoClash = !seedProfile.hasTaggedBpm || !candProfile.hasTaggedBpm || bpmCompat >= -8.0
                        val noExtremeTritoneGap = seedProfile.keyInfo == null ||
                            candProfile.keyInfo == null ||
                            keyCompat > -14.0 ||
                            vibeDist <= 0.14f
                        val moodTwinPath = !sameAlbumUnverified &&
                            vibeDist <= 0.22f &&
                            dEnergy <= 0.22f &&
                            dValence <= 0.24f &&
                            dNocturnal <= 0.28f &&
                            dAcoustic <= 0.34f &&
                            noTempoClash &&
                            noExtremeTritoneGap

                        harmonicPath || moodTwinPath
                    }
                }
                if (cond.field == SmartField.PRIMARY_VIBE) {
                    val profile = resolveVibeProfile(track, vibeCache)
                    val needle = cc.needle
                    val candidates = listOf(
                        profile.primaryVibe.shortLabel,
                        profile.primaryVibe.label,
                        profile.primaryVibe.name
                    )
                    return when (cond.operator) {
                        SmartOperator.CONTAINS -> needle.isEmpty() || candidates.any { it.contains(needle, ignoreCase = true) }
                        SmartOperator.NOT_CONTAINS -> needle.isNotEmpty() && candidates.none { it.contains(needle, ignoreCase = true) }
                        SmartOperator.EQUALS -> candidates.any { it.equals(needle, ignoreCase = true) }
                        SmartOperator.NOT_EQUALS -> candidates.none { it.equals(needle, ignoreCase = true) }
                        SmartOperator.STARTS_WITH -> candidates.any { it.startsWith(needle, ignoreCase = true) }
                        SmartOperator.ENDS_WITH -> candidates.any { it.endsWith(needle, ignoreCase = true) }
                        SmartOperator.IS_ANY_OF -> {
                            val tokens = cc.tokenList
                            tokens.isEmpty() || tokens.any { tok -> candidates.any { it.equals(tok, ignoreCase = true) } }
                        }
                        SmartOperator.IS_NONE_OF -> {
                            val tokens = cc.tokenList
                            tokens.isEmpty() || tokens.none { tok -> candidates.any { it.equals(tok, ignoreCase = true) } }
                        }
                        SmartOperator.IS_EMPTY -> false
                        SmartOperator.IS_NOT_EMPTY -> true
                        else -> candidates.any { it.contains(needle, ignoreCase = true) }
                    }
                }
                if (cond.field == SmartField.CAMELOT_KEY) {
                    val keyInfo = resolveVibeProfile(track, vibeCache).keyInfo
                    val hay = keyInfo?.camelotCode.orEmpty()
                    val needle = cc.needle
                    val normalizedNeedle = MusicalKeyInfo.parse(needle)?.camelotCode ?: needle.uppercase()
                    return when (cond.operator) {
                        SmartOperator.CONTAINS -> needle.isEmpty() || hay.contains(normalizedNeedle, ignoreCase = true) ||
                            (keyInfo?.standardLabel?.contains(needle, ignoreCase = true) == true)
                        SmartOperator.NOT_CONTAINS -> needle.isNotEmpty() && !hay.contains(normalizedNeedle, ignoreCase = true)
                        SmartOperator.EQUALS -> hay.isNotEmpty() && hay.equals(normalizedNeedle, ignoreCase = true)
                        SmartOperator.NOT_EQUALS -> !hay.equals(normalizedNeedle, ignoreCase = true)
                        SmartOperator.STARTS_WITH -> hay.startsWith(normalizedNeedle, ignoreCase = true)
                        SmartOperator.ENDS_WITH -> hay.endsWith(normalizedNeedle, ignoreCase = true)
                        SmartOperator.IS_ANY_OF -> {
                            val tokens = cc.tokenList
                            tokens.isEmpty() || tokens.any { tok ->
                                val normTok = MusicalKeyInfo.parse(tok)?.camelotCode ?: tok.uppercase()
                                hay.equals(normTok, ignoreCase = true)
                            }
                        }
                        SmartOperator.IS_NONE_OF -> {
                            val tokens = cc.tokenList
                            tokens.isEmpty() || tokens.none { tok ->
                                val normTok = MusicalKeyInfo.parse(tok)?.camelotCode ?: tok.uppercase()
                                hay.equals(normTok, ignoreCase = true)
                            }
                        }
                        SmartOperator.IS_EMPTY -> hay.isEmpty()
                        SmartOperator.IS_NOT_EMPTY -> hay.isNotEmpty()
                        else -> hay.contains(normalizedNeedle, ignoreCase = true)
                    }
                }
                val raw = when (cond.field) {
                    SmartField.TITLE -> track.title
                    SmartField.ARTIST -> track.artist
                    SmartField.ALBUM -> track.album
                    SmartField.ALBUM_ARTIST -> track.albumArtist
                    SmartField.GENRE -> track.genre
                    SmartField.COMPOSER -> track.composer
                    SmartField.CONDUCTOR -> track.conductor
                    SmartField.GROUPING -> track.grouping
                    SmartField.SUBTITLE -> track.subtitle
                    SmartField.LANGUAGE -> track.language
                    SmartField.MUSICAL_KEY -> track.musicalKey
                    SmartField.COMMENT -> track.comment
                    SmartField.RECORD_LABEL -> track.recordLabel
                    SmartField.PUBLISHER -> track.publisher
                    SmartField.ISRC -> track.isrc
                    SmartField.COPYRIGHT -> track.copyright
                    SmartField.ENCODER -> track.encoder
                    SmartField.CUSTOM_TAGS -> track.customTags
                    SmartField.FILE_NAME -> track.fileName
                    SmartField.FOLDER_NAME -> track.folderName
                    SmartField.FOLDER_PATH -> track.folderPath
                    SmartField.FORMAT -> track.format
                    SmartField.CODEC -> track.codec
                    else -> ""
                }
                val needle = cc.needle
                val hay = raw.trim()
                when (cond.operator) {
                    SmartOperator.CONTAINS -> {
                        if (needle.isEmpty()) true
                        else if (hay.contains(needle, ignoreCase = true)) true
                        else if (isAsciiSingleToken(cc.normNeedle) && isPureAscii(hay)) false
                        else {
                            val normHay = TextNormalizer.normalizeForSearch(hay)
                            TextNormalizer.matchesAllSearchTokens(normHay, cc.normNeedle, cc.normTokens)
                        }
                    }
                    SmartOperator.NOT_CONTAINS -> {
                        if (needle.isEmpty()) false
                        else if (hay.contains(needle, ignoreCase = true)) false
                        else if (isAsciiSingleToken(cc.normNeedle) && isPureAscii(hay)) true
                        else {
                            val normHay = TextNormalizer.normalizeForSearch(hay)
                            !TextNormalizer.matchesAllSearchTokens(normHay, cc.normNeedle, cc.normTokens)
                        }
                    }
                    SmartOperator.EQUALS -> hay.equals(needle, ignoreCase = true)
                    SmartOperator.NOT_EQUALS -> !hay.equals(needle, ignoreCase = true)
                    SmartOperator.STARTS_WITH -> hay.startsWith(needle, ignoreCase = true)
                    SmartOperator.ENDS_WITH -> hay.endsWith(needle, ignoreCase = true)
                    SmartOperator.IS_ANY_OF -> {
                        val tokens = cc.tokenList
                        tokens.isEmpty() || tokens.any { hay.equals(it, ignoreCase = true) }
                    }
                    SmartOperator.IS_NONE_OF -> {
                        val tokens = cc.tokenList
                        tokens.isEmpty() || tokens.none { hay.equals(it, ignoreCase = true) }
                    }
                    SmartOperator.IS_EMPTY -> hay.isEmpty()
                    SmartOperator.IS_NOT_EMPTY -> hay.isNotEmpty()
                    else -> hay.contains(needle, ignoreCase = true)
                }
            }
            SmartFieldKind.NUMBER -> {
                val value = numericFieldValue(track, cond.field, nowMs, nowSec, vibeCache)
                val n1 = cc.n1
                when (cond.operator) {
                    SmartOperator.EQUALS -> value == n1
                    SmartOperator.NOT_EQUALS -> value != n1
                    SmartOperator.GREATER_THAN -> value > n1
                    SmartOperator.GREATER_EQUAL -> value >= n1
                    SmartOperator.LESS_THAN -> {
                        if (cond.field == SmartField.LAST_PLAYED_DAYS_AGO) track.lastPlayedAt > 0L && value < n1
                        else value < n1
                    }
                    SmartOperator.LESS_EQUAL -> {
                        if (cond.field == SmartField.LAST_PLAYED_DAYS_AGO) track.lastPlayedAt > 0L && value <= n1
                        else value <= n1
                    }
                    SmartOperator.BETWEEN -> value in cc.lowBound..cc.highBound
                    SmartOperator.IS_EMPTY -> value == 0.0
                    SmartOperator.IS_NOT_EMPTY -> value > 0.0
                    else -> value >= n1
                }
            }
        }
    }

    private fun numericFieldValue(
        track: TrackEntity,
        field: SmartField,
        nowMs: Long,
        nowSec: Long = nowMs / 1000L,
        vibeCache: IdentityHashMap<TrackEntity, TrackVibeProfile>? = null
    ): Double {
        return when (field) {
            SmartField.PLAY_COUNT -> track.playCount.toDouble()
            SmartField.SKIP_COUNT -> track.skipCount.toDouble()
            SmartField.COMPLETION_PCT -> {
                val attempts = track.playCount + track.skipCount
                if (track.durationMs <= 0L || attempts == 0) 0.0
                else minOf(100.0, (track.totalListenMs * 100.0) / (track.durationMs * attempts))
            }
            SmartField.TOTAL_LISTEN_MIN -> track.totalListenMs / 60_000.0
            SmartField.RATING -> track.rating.toDouble()
            SmartField.DURATION_SEC -> track.durationMs / 1000.0
            SmartField.FILE_SIZE_MB -> track.fileSizeBytes / 1_048_576.0
            SmartField.TRACK_NUMBER -> track.trackNumber.toDouble()
            SmartField.DISC_NUMBER -> track.discNumber.toDouble()
            SmartField.YEAR -> track.year.toDouble()
            SmartField.BPM -> track.bpm.toDouble()
            SmartField.BITRATE -> track.bitrateKbps.toDouble()
            SmartField.SAMPLE_RATE -> track.sampleRateHz.toDouble()
            SmartField.BIT_DEPTH -> track.bitDepth.toDouble()
            SmartField.CHANNELS -> track.channels.toDouble()
            SmartField.DATE_ADDED_DAYS_AGO -> (nowSec - track.dateAddedSec) / 86_400.0
            SmartField.DATE_MODIFIED_DAYS_AGO -> (nowSec - track.dateModifiedSec) / 86_400.0
            SmartField.LAST_PLAYED_DAYS_AGO -> {
                if (track.lastPlayedAt == 0L) 999_999.0
                else (nowMs - track.lastPlayedAt) / 86_400_000.0
            }
            SmartField.EFFECTIVE_BPM -> resolveVibeProfile(track, vibeCache).effectiveBpm.toDouble()
            SmartField.VIBE_ENERGY -> (resolveVibeProfile(track, vibeCache).energy * 100f).roundToInt().toDouble()
            SmartField.VIBE_VALENCE -> (resolveVibeProfile(track, vibeCache).valence * 100f).roundToInt().toDouble()
            SmartField.VIBE_GROOVE -> (resolveVibeProfile(track, vibeCache).groove * 100f).roundToInt().toDouble()
            SmartField.VIBE_ACOUSTICNESS -> (resolveVibeProfile(track, vibeCache).acousticness * 100f).roundToInt().toDouble()
            SmartField.VIBE_NOCTURNAL -> (resolveVibeProfile(track, vibeCache).nocturnal * 100f).roundToInt().toDouble()
            else -> 0.0
        }
    }

    private fun sortInMemory(
        tracks: MutableList<TrackEntity>,
        sorts: List<SmartSortSpec>,
        limit: Int
    ): List<TrackEntity> {
        val effective = sorts.ifEmpty { listOf(SmartSortSpec(SortField.TITLE, SortDirection.ASC)) }
        val comparator = Comparator<TrackEntity> { a, b ->
            for (i in 0 until effective.size) {
                val spec = effective[i]
                val cmp = when (spec.field) {
                    SortField.TITLE -> String.CASE_INSENSITIVE_ORDER.compare(a.title, b.title)
                    SortField.ARTIST -> String.CASE_INSENSITIVE_ORDER.compare(a.artist, b.artist)
                    SortField.ALBUM -> String.CASE_INSENSITIVE_ORDER.compare(a.album, b.album)
                    SortField.ALBUM_ARTIST -> String.CASE_INSENSITIVE_ORDER.compare(
                        a.albumArtist.ifBlank { a.artist },
                        b.albumArtist.ifBlank { b.artist }
                    )
                    SortField.DURATION -> a.durationMs.compareTo(b.durationMs)
                    SortField.FILE_SIZE -> a.fileSizeBytes.compareTo(b.fileSizeBytes)
                    SortField.DATE_ADDED -> a.dateAddedSec.compareTo(b.dateAddedSec)
                    SortField.DATE_MODIFIED -> a.dateModifiedSec.compareTo(b.dateModifiedSec)
                    SortField.TRACK_NUMBER -> {
                        val discCmp = a.discNumber.compareTo(b.discNumber)
                        if (discCmp != 0) discCmp else a.trackNumber.compareTo(b.trackNumber)
                    }
                    SortField.DISC_NUMBER -> a.discNumber.compareTo(b.discNumber)
                    SortField.YEAR -> a.year.compareTo(b.year)
                    SortField.GENRE -> String.CASE_INSENSITIVE_ORDER.compare(a.genre, b.genre)
                    SortField.PLAY_COUNT -> a.playCount.compareTo(b.playCount)
                    SortField.LAST_PLAYED -> a.lastPlayedAt.compareTo(b.lastPlayedAt)
                    SortField.RATING -> a.rating.compareTo(b.rating)
                    SortField.BPM -> a.bpm.compareTo(b.bpm)
                    SortField.BITRATE -> a.bitrateKbps.compareTo(b.bitrateKbps)
                    SortField.SAMPLE_RATE -> a.sampleRateHz.compareTo(b.sampleRateHz)
                    SortField.SKIP_COUNT -> a.skipCount.compareTo(b.skipCount)
                }
                if (cmp != 0) {
                    return@Comparator if (spec.direction == SortDirection.ASC) cmp else -cmp
                }
            }
            0
        }
        tracks.sortWith(comparator)
        return if (tracks.size > limit) tracks.subList(0, limit).toList() else tracks
    }

    fun buildLibraryQuery(
        sortField: SortField,
        sortDirection: SortDirection,
        filter: LibraryFilter,
        extraWhere: String = "",
        extraArgs: List<Any> = emptyList()
    ): SupportSQLiteQuery {
        val clauses = mutableListOf("isAvailable = 1")
        val args = mutableListOf<Any>()

        if (extraWhere.isNotBlank()) {
            clauses.add("($extraWhere)")
            args.addAll(extraArgs)
        }
        filter.minDurationSec?.let {
            clauses.add("durationMs >= ?")
            args.add(it * 1000L)
        }
        filter.maxDurationSec?.let {
            clauses.add("durationMs <= ?")
            args.add(it * 1000L)
        }
        filter.artist?.takeIf { it.isNotBlank() }?.let {
            clauses.add("artist = ?")
            args.add(it)
        }
        filter.album?.takeIf { it.isNotBlank() }?.let {
            clauses.add("album = ?")
            args.add(it)
        }
        filter.genre?.takeIf { it.isNotBlank() }?.let {
            clauses.add("genre = ?")
            args.add(it)
        }
        filter.year?.let {
            clauses.add("year = ?")
            args.add(it)
        }
        filter.minRating?.let {
            clauses.add("rating >= ?")
            args.add(it)
        }
        filter.folderPath?.takeIf { it.isNotBlank() }?.let {
            clauses.add("folderPath = ?")
            args.add(it)
        }
        filter.hasLyrics?.let { has ->
            clauses.add(if (has) "hasLyrics = 1" else "hasLyrics = 0")
        }
        filter.hasArtwork?.let { has ->
            clauses.add(if (has) "(hasEmbeddedArtwork = 1 OR artworkUri IS NOT NULL)" else "(hasEmbeddedArtwork = 0 AND artworkUri IS NULL)")
        }
        if (filter.formats.isNotEmpty()) {
            val placeholders = filter.formats.joinToString(",") { "?" }
            clauses.add("UPPER(format) IN ($placeholders)")
            args.addAll(filter.formats.map { it.uppercase() })
        }

        val orderBy = buildOrderByClause(listOf(SmartSortSpec(sortField, sortDirection)))
        val sql = "SELECT * FROM tracks WHERE ${clauses.joinToString(" AND ")} ORDER BY $orderBy"
        return SimpleSQLiteQuery(sql, args.toTypedArray())
    }

    private fun appendCompiledGroup(
        group: SmartRuleGroup,
        sb: StringBuilder,
        args: MutableList<Any>,
        nowMs: Long
    ): Boolean {
        val joiner = if (group.combinator == SmartCombinator.ALL) " AND " else " OR "
        var count = 0
        for (i in 0 until group.conditions.size) {
            val cond = group.conditions[i]
            val startPos = sb.length
            if (count > 0) sb.append(joiner)
            if (cond.exclude) sb.append("NOT (") else sb.append('(')
            val beforeCond = sb.length
            appendCompiledCondition(cond, sb, args, nowMs)
            if (sb.length == beforeCond) {
                sb.setLength(startPos)
            } else {
                sb.append(')')
                count++
            }
        }
        for (i in 0 until group.childGroups.size) {
            val child = group.childGroups[i]
            val startPos = sb.length
            if (count > 0) sb.append(joiner)
            sb.append('(')
            if (!appendCompiledGroup(child, sb, args, nowMs)) {
                sb.setLength(startPos)
            } else {
                sb.append(')')
                count++
            }
        }
        return count > 0
    }

    private fun appendCompiledCondition(
        cond: SmartCondition,
        sb: StringBuilder,
        args: MutableList<Any>,
        nowMs: Long
    ) {
        val col = fieldToSqlExpr(cond.field, nowMs)
        when (cond.field.kind) {
            SmartFieldKind.PRESENCE_BOOL -> when (cond.operator) {
                SmartOperator.IS_TRUE, SmartOperator.IS_NOT_EMPTY -> sb.append(col).append(" = 1")
                SmartOperator.IS_FALSE, SmartOperator.IS_EMPTY -> sb.append(col).append(" = 0")
                else -> sb.append(col).append(" = 1")
            }
            SmartFieldKind.BOOL -> when (cond.operator) {
                SmartOperator.IS_TRUE -> sb.append(col).append(" = 1")
                SmartOperator.IS_FALSE -> sb.append(col).append(" = 0")
                else -> sb.append(col).append(" = 1")
            }
            SmartFieldKind.TEXT -> when (cond.operator) {
                SmartOperator.CONTAINS -> {
                    args.add(cond.value)
                    sb.append(col).append(" LIKE '%' || ? || '%' COLLATE NOCASE")
                }
                SmartOperator.NOT_CONTAINS -> {
                    args.add(cond.value)
                    sb.append(col).append(" NOT LIKE '%' || ? || '%' COLLATE NOCASE")
                }
                SmartOperator.EQUALS -> {
                    args.add(cond.value)
                    sb.append(col).append(" = ? COLLATE NOCASE")
                }
                SmartOperator.NOT_EQUALS -> {
                    args.add(cond.value)
                    sb.append(col).append(" != ? COLLATE NOCASE")
                }
                SmartOperator.STARTS_WITH -> {
                    args.add(cond.value)
                    sb.append(col).append(" LIKE ? || '%' COLLATE NOCASE")
                }
                SmartOperator.ENDS_WITH -> {
                    args.add(cond.value)
                    sb.append(col).append(" LIKE '%' || ? COLLATE NOCASE")
                }
                SmartOperator.IS_ANY_OF, SmartOperator.IS_NONE_OF -> {
                    val tokens = parseTokenList(cond.value)
                    if (tokens.isEmpty()) {
                        sb.append("1 = 1")
                    } else {
                        sb.append("LOWER(TRIM(").append(col)
                        sb.append(if (cond.operator == SmartOperator.IS_ANY_OF) ")) IN (" else ")) NOT IN (")
                        for (tIdx in 0 until tokens.size) {
                            if (tIdx > 0) sb.append(',')
                            sb.append('?')
                            args.add(tokens[tIdx].lowercase())
                        }
                        sb.append(')')
                    }
                }
                SmartOperator.IS_EMPTY -> sb.append('(').append(col).append(" IS NULL OR TRIM(").append(col).append(") = '')")
                SmartOperator.IS_NOT_EMPTY -> sb.append('(').append(col).append(" IS NOT NULL AND TRIM(").append(col).append(") != '')")
                else -> {
                    args.add(cond.value)
                    sb.append(col).append(" LIKE '%' || ? || '%' COLLATE NOCASE")
                }
            }
            SmartFieldKind.NUMBER -> {
                val n1 = cond.value.toDoubleOrNull() ?: 0.0
                val n2 = cond.secondValue.toDoubleOrNull() ?: n1
                when (cond.operator) {
                    SmartOperator.EQUALS -> {
                        args.add(n1)
                        sb.append(col).append(" = ?")
                    }
                    SmartOperator.NOT_EQUALS -> {
                        args.add(n1)
                        sb.append(col).append(" != ?")
                    }
                    SmartOperator.GREATER_THAN -> {
                        args.add(n1)
                        sb.append(col).append(" > ?")
                    }
                    SmartOperator.GREATER_EQUAL -> {
                        args.add(n1)
                        sb.append(col).append(" >= ?")
                    }
                    SmartOperator.LESS_THAN -> {
                        args.add(n1)
                        if (cond.field == SmartField.LAST_PLAYED_DAYS_AGO) {
                            sb.append("(lastPlayedAt > 0 AND ").append(col).append(" < ?)")
                        } else {
                            sb.append(col).append(" < ?")
                        }
                    }
                    SmartOperator.LESS_EQUAL -> {
                        args.add(n1)
                        if (cond.field == SmartField.LAST_PLAYED_DAYS_AGO) {
                            sb.append("(lastPlayedAt > 0 AND ").append(col).append(" <= ?)")
                        } else {
                            sb.append(col).append(" <= ?")
                        }
                    }
                    SmartOperator.BETWEEN -> {
                        args.add(minOf(n1, n2))
                        args.add(maxOf(n1, n2))
                        sb.append(col).append(" BETWEEN ? AND ?")
                    }
                    SmartOperator.IS_EMPTY -> sb.append('(').append(col).append(" = 0)")
                    SmartOperator.IS_NOT_EMPTY -> sb.append('(').append(col).append(" > 0)")
                    else -> {
                        args.add(n1)
                        sb.append(col).append(" >= ?")
                    }
                }
            }
        }
    }

    private fun compileGroup(group: SmartRuleGroup, args: MutableList<Any>, nowMs: Long): String {
        val parts = mutableListOf<String>()
        for (cond in group.conditions) {
            val sql = compileCondition(cond, args, nowMs)
            if (sql.isNotBlank()) {
                parts.add(if (cond.exclude) "NOT ($sql)" else "($sql)")
            }
        }
        for (child in group.childGroups) {
            val childSql = compileGroup(child, args, nowMs)
            if (childSql.isNotBlank()) {
                parts.add("($childSql)")
            }
        }
        if (parts.isEmpty()) return ""
        val joiner = if (group.combinator == SmartCombinator.ALL) " AND " else " OR "
        return parts.joinToString(joiner)
    }

    private fun compileCondition(cond: SmartCondition, args: MutableList<Any>, nowMs: Long): String {
        val col = fieldToSqlExpr(cond.field, nowMs)
        return when (cond.field.kind) {
            SmartFieldKind.PRESENCE_BOOL -> when (cond.operator) {
                SmartOperator.IS_TRUE, SmartOperator.IS_NOT_EMPTY -> "$col = 1"
                SmartOperator.IS_FALSE, SmartOperator.IS_EMPTY -> "$col = 0"
                else -> "$col = 1"
            }
            SmartFieldKind.BOOL -> when (cond.operator) {
                SmartOperator.IS_TRUE -> "$col = 1"
                SmartOperator.IS_FALSE -> "$col = 0"
                else -> "$col = 1"
            }
            SmartFieldKind.TEXT -> when (cond.operator) {
                SmartOperator.CONTAINS -> {
                    args.add(cond.value)
                    "$col LIKE '%' || ? || '%' COLLATE NOCASE"
                }
                SmartOperator.NOT_CONTAINS -> {
                    args.add(cond.value)
                    "$col NOT LIKE '%' || ? || '%' COLLATE NOCASE"
                }
                SmartOperator.EQUALS -> {
                    args.add(cond.value)
                    "$col = ? COLLATE NOCASE"
                }
                SmartOperator.NOT_EQUALS -> {
                    args.add(cond.value)
                    "$col != ? COLLATE NOCASE"
                }
                SmartOperator.STARTS_WITH -> {
                    args.add(cond.value)
                    "$col LIKE ? || '%' COLLATE NOCASE"
                }
                SmartOperator.ENDS_WITH -> {
                    args.add(cond.value)
                    "$col LIKE '%' || ? COLLATE NOCASE"
                }
                SmartOperator.IS_ANY_OF -> {
                    val tokens = parseTokenList(cond.value)
                    if (tokens.isEmpty()) {
                        "1 = 1"
                    } else {
                        val placeholders = tokens.joinToString(",") { "?" }
                        args.addAll(tokens.map { it.lowercase() })
                        "LOWER(TRIM($col)) IN ($placeholders)"
                    }
                }
                SmartOperator.IS_NONE_OF -> {
                    val tokens = parseTokenList(cond.value)
                    if (tokens.isEmpty()) {
                        "1 = 1"
                    } else {
                        val placeholders = tokens.joinToString(",") { "?" }
                        args.addAll(tokens.map { it.lowercase() })
                        "LOWER(TRIM($col)) NOT IN ($placeholders)"
                    }
                }
                SmartOperator.IS_EMPTY -> "($col IS NULL OR TRIM($col) = '')"
                SmartOperator.IS_NOT_EMPTY -> "($col IS NOT NULL AND TRIM($col) != '')"
                else -> {
                    args.add(cond.value)
                    "$col LIKE '%' || ? || '%' COLLATE NOCASE"
                }
            }
            SmartFieldKind.NUMBER -> {
                val n1 = cond.value.toDoubleOrNull() ?: 0.0
                val n2 = cond.secondValue.toDoubleOrNull() ?: n1
                when (cond.operator) {
                    SmartOperator.EQUALS -> {
                        args.add(n1)
                        "$col = ?"
                    }
                    SmartOperator.NOT_EQUALS -> {
                        args.add(n1)
                        "$col != ?"
                    }
                    SmartOperator.GREATER_THAN -> {
                        args.add(n1)
                        "$col > ?"
                    }
                    SmartOperator.GREATER_EQUAL -> {
                        args.add(n1)
                        "$col >= ?"
                    }
                    SmartOperator.LESS_THAN -> {
                        args.add(n1)
                        if (cond.field == SmartField.LAST_PLAYED_DAYS_AGO) {
                            "(lastPlayedAt > 0 AND $col < ?)"
                        } else {
                            "$col < ?"
                        }
                    }
                    SmartOperator.LESS_EQUAL -> {
                        args.add(n1)
                        if (cond.field == SmartField.LAST_PLAYED_DAYS_AGO) {
                            "(lastPlayedAt > 0 AND $col <= ?)"
                        } else {
                            "$col <= ?"
                        }
                    }
                    SmartOperator.BETWEEN -> {
                        val low = minOf(n1, n2)
                        val high = maxOf(n1, n2)
                        args.add(low)
                        args.add(high)
                        "$col BETWEEN ? AND ?"
                    }
                    SmartOperator.IS_EMPTY -> "($col = 0)"
                    SmartOperator.IS_NOT_EMPTY -> "($col > 0)"
                    else -> {
                        args.add(n1)
                        "$col >= ?"
                    }
                }
            }
        }
    }

    private fun fieldToSqlExpr(field: SmartField, nowMs: Long): String {
        val nowSec = nowMs / 1000L
        return when (field) {
            SmartField.TITLE -> "title"
            SmartField.ARTIST -> "artist"
            SmartField.ALBUM -> "album"
            SmartField.ALBUM_ARTIST -> "albumArtist"
            SmartField.GENRE -> "genre"
            SmartField.COMPOSER -> "composer"
            SmartField.CONDUCTOR -> "conductor"
            SmartField.GROUPING -> "grouping"
            SmartField.SUBTITLE -> "subtitle"
            SmartField.LANGUAGE -> "language"
            SmartField.MUSICAL_KEY -> "musicalKey"
            SmartField.COMMENT -> "comment"
            SmartField.RECORD_LABEL -> "recordLabel"
            SmartField.PUBLISHER -> "publisher"
            SmartField.ISRC -> "isrc"
            SmartField.COPYRIGHT -> "copyright"
            SmartField.ENCODER -> "encoder"
            SmartField.CUSTOM_TAGS -> "customTags"
            SmartField.FILE_NAME -> "fileName"
            SmartField.FOLDER_NAME -> "folderName"
            SmartField.FOLDER_PATH -> "folderPath"
            SmartField.FORMAT -> "format"
            SmartField.CODEC -> "codec"
            SmartField.LYRICS -> "hasLyrics"
            SmartField.ARTWORK -> "(CASE WHEN hasEmbeddedArtwork = 1 OR artworkUri IS NOT NULL THEN 1 ELSE 0 END)"
            SmartField.HAS_REPLAY_GAIN -> "(CASE WHEN replayGainTrackDb IS NOT NULL OR replayGainAlbumDb IS NOT NULL THEN 1 ELSE 0 END)"
            SmartField.HAS_CUSTOM_SPEED -> "(CASE WHEN perTrackSpeed IS NOT NULL AND ABS(perTrackSpeed - 1.0) > 0.01 THEN 1 ELSE 0 END)"
            SmartField.FAVORITE -> "isFavorite"
            SmartField.IS_COMPILATION -> "isCompilation"
            SmartField.IS_LOSSLESS -> "(CASE WHEN UPPER(TRIM(format)) IN ('FLAC', 'ALAC', 'WAV', 'AIFF', 'APE', 'WV', 'DSD', 'DSF', 'DFF') OR bitDepth >= 24 OR sampleRateHz >= 48000 THEN 1 ELSE 0 END)"
            SmartField.IN_PROGRESS -> "(CASE WHEN lastResumePosMs > 0 THEN 1 ELSE 0 END)"
            SmartField.PLAY_COUNT -> "playCount"
            SmartField.SKIP_COUNT -> "skipCount"
            SmartField.COMPLETION_PCT -> "(CASE WHEN durationMs <= 0 OR (playCount + skipCount) = 0 THEN 0.0 ELSE MIN(100.0, (totalListenMs * 100.0) / (durationMs * (playCount + skipCount))) END)"
            SmartField.TOTAL_LISTEN_MIN -> "(totalListenMs / 60000.0)"
            SmartField.RATING -> "rating"
            SmartField.DURATION_SEC -> "(durationMs / 1000.0)"
            SmartField.FILE_SIZE_MB -> "(fileSizeBytes / 1048576.0)"
            SmartField.TRACK_NUMBER -> "trackNumber"
            SmartField.DISC_NUMBER -> "discNumber"
            SmartField.YEAR -> "year"
            SmartField.BPM -> "bpm"
            SmartField.BITRATE -> "bitrateKbps"
            SmartField.SAMPLE_RATE -> "sampleRateHz"
            SmartField.BIT_DEPTH -> "bitDepth"
            SmartField.CHANNELS -> "channels"
            SmartField.DATE_ADDED_DAYS_AGO -> "(($nowSec - dateAddedSec) / 86400.0)"
            SmartField.DATE_MODIFIED_DAYS_AGO -> "(($nowSec - dateModifiedSec) / 86400.0)"
            SmartField.LAST_PLAYED_DAYS_AGO -> "(CASE WHEN lastPlayedAt = 0 THEN 999999.0 ELSE (($nowMs - lastPlayedAt) / 86400000.0) END)"
            SmartField.HARMONIC_SEED -> "id"
            SmartField.PRIMARY_VIBE -> "grouping"
            SmartField.CAMELOT_KEY -> "musicalKey"
            SmartField.EFFECTIVE_BPM -> "bpm"
            SmartField.VIBE_ENERGY,
            SmartField.VIBE_VALENCE,
            SmartField.VIBE_GROOVE,
            SmartField.VIBE_ACOUSTICNESS,
            SmartField.VIBE_NOCTURNAL -> "0"
        }
    }

    private fun appendOrderByClause(sorts: List<SmartSortSpec>, sb: StringBuilder) {
        if (sorts.isEmpty()) {
            sb.append("title COLLATE NOCASE ASC")
            return
        }
        for (i in 0 until sorts.size) {
            if (i > 0) sb.append(", ")
            val spec = sorts[i]
            val col = when (spec.field) {
                SortField.TITLE -> "title COLLATE NOCASE"
                SortField.ARTIST -> "artist COLLATE NOCASE"
                SortField.ALBUM -> "album COLLATE NOCASE"
                SortField.ALBUM_ARTIST -> "COALESCE(NULLIF(albumArtist, ''), artist) COLLATE NOCASE"
                SortField.DURATION -> "durationMs"
                SortField.FILE_SIZE -> "fileSizeBytes"
                SortField.DATE_ADDED -> "dateAddedSec"
                SortField.DATE_MODIFIED -> "dateModifiedSec"
                SortField.TRACK_NUMBER -> "discNumber ASC, trackNumber"
                SortField.DISC_NUMBER -> "discNumber"
                SortField.YEAR -> "year"
                SortField.GENRE -> "genre COLLATE NOCASE"
                SortField.PLAY_COUNT -> "playCount"
                SortField.LAST_PLAYED -> "lastPlayedAt"
                SortField.RATING -> "rating"
                SortField.BPM -> "bpm"
                SortField.BITRATE -> "bitrateKbps"
                SortField.SAMPLE_RATE -> "sampleRateHz"
                SortField.SKIP_COUNT -> "skipCount"
            }
            sb.append(col).append(if (spec.direction == SortDirection.ASC) " ASC" else " DESC")
        }
    }

    private fun buildOrderByClause(sorts: List<SmartSortSpec>): String {
        if (sorts.isEmpty()) return "title COLLATE NOCASE ASC"
        val sb = StringBuilder(48)
        appendOrderByClause(sorts, sb)
        return sb.toString()
    }

    fun defaultBuiltInSmartPlaylists(): List<SmartPlaylistEntity> {
        val presets = listOf(
            Triple(
                "Heavy Rotation (20+ Plays)",
                "Tracks played more than 20 times",
                SmartPlaylistDefinition(
                    rootGroup = SmartRuleGroup(
                        id = "g1",
                        conditions = listOf(
                            SmartCondition(UUID.randomUUID().toString(), SmartField.PLAY_COUNT, SmartOperator.GREATER_THAN, "20")
                        )
                    ),
                    sorts = listOf(SmartSortSpec(SortField.PLAY_COUNT, SortDirection.DESC)),
                    maxResults = 100
                )
            ),
            Triple(
                "Unheard Gems (Never Played)",
                "Tracks in your library you haven't played yet",
                SmartPlaylistDefinition(
                    rootGroup = SmartRuleGroup(
                        id = "g2",
                        conditions = listOf(
                            SmartCondition(UUID.randomUUID().toString(), SmartField.PLAY_COUNT, SmartOperator.EQUALS, "0")
                        )
                    ),
                    sorts = listOf(SmartSortSpec(SortField.DATE_ADDED, SortDirection.DESC)),
                    maxResults = 150
                )
            ),
            Triple(
                "Added Last 30 Days",
                "Fresh arrivals from the past month",
                SmartPlaylistDefinition(
                    rootGroup = SmartRuleGroup(
                        id = "g3",
                        conditions = listOf(
                            SmartCondition(UUID.randomUUID().toString(), SmartField.DATE_ADDED_DAYS_AGO, SmartOperator.LESS_THAN, "30")
                        )
                    ),
                    sorts = listOf(SmartSortSpec(SortField.DATE_ADDED, SortDirection.DESC)),
                    maxResults = 200
                )
            ),
            Triple(
                "Lossless FLAC Collection",
                "High-resolution FLAC and ALAC tracks",
                SmartPlaylistDefinition(
                    rootGroup = SmartRuleGroup(
                        id = "g4",
                        combinator = SmartCombinator.ANY,
                        conditions = listOf(
                            SmartCondition(UUID.randomUUID().toString(), SmartField.FORMAT, SmartOperator.EQUALS, "FLAC"),
                            SmartCondition(UUID.randomUUID().toString(), SmartField.FORMAT, SmartOperator.EQUALS, "ALAC")
                        )
                    ),
                    sorts = listOf(SmartSortSpec(SortField.ARTIST, SortDirection.ASC), SmartSortSpec(SortField.ALBUM, SortDirection.ASC)),
                    maxResults = 500
                )
            ),
            Triple(
                "Top Rated (4+ Stars)",
                "Your highest-rated favorites",
                SmartPlaylistDefinition(
                    rootGroup = SmartRuleGroup(
                        id = "g5",
                        conditions = listOf(
                            SmartCondition(UUID.randomUUID().toString(), SmartField.RATING, SmartOperator.GREATER_THAN, "3")
                        )
                    ),
                    sorts = listOf(SmartSortSpec(SortField.RATING, SortDirection.DESC), SmartSortSpec(SortField.PLAY_COUNT, SortDirection.DESC)),
                    maxResults = 150
                )
            ),
            Triple(
                "Needs Lyrics or Artwork",
                "Tracks missing embedded/cached cover art or lyrics",
                SmartPlaylistDefinition(
                    rootGroup = SmartRuleGroup(
                        id = "g6",
                        combinator = SmartCombinator.ANY,
                        conditions = listOf(
                            SmartCondition(UUID.randomUUID().toString(), SmartField.LYRICS, SmartOperator.IS_FALSE),
                            SmartCondition(UUID.randomUUID().toString(), SmartField.ARTWORK, SmartOperator.IS_FALSE)
                        )
                    ),
                    sorts = listOf(SmartSortSpec(SortField.TITLE, SortDirection.ASC)),
                    maxResults = 300
                )
            ),
            Triple(
                "High Completion Favorites (85%+)",
                "Tracks listened to >= 85% completion AND loved or 4+ stars",
                SmartPlaylistDefinition(
                    rootGroup = SmartRuleGroup(
                        id = "g7",
                        combinator = SmartCombinator.ALL,
                        conditions = listOf(
                            SmartCondition(UUID.randomUUID().toString(), SmartField.COMPLETION_PCT, SmartOperator.GREATER_THAN, "85")
                        ),
                        childGroups = listOf(
                            SmartRuleGroup(
                                id = "g7_nested",
                                combinator = SmartCombinator.ANY,
                                conditions = listOf(
                                    SmartCondition(UUID.randomUUID().toString(), SmartField.FAVORITE, SmartOperator.IS_TRUE),
                                    SmartCondition(UUID.randomUUID().toString(), SmartField.RATING, SmartOperator.GREATER_THAN, "3")
                                )
                            )
                        )
                    ),
                    sorts = listOf(SmartSortSpec(SortField.PLAY_COUNT, SortDirection.DESC)),
                    maxResults = 150
                )
            )
        )
        return presets.map { (name, desc, def) ->
            SmartPlaylistEntity(
                name = name,
                description = desc,
                definitionJson = encodeDefinition(def),
                isBuiltIn = true
            )
        }
    }
}
