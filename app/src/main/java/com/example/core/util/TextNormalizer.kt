package com.example.core.util

import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.min

object TextNormalizer {

    private val unsafeFilenameRegex = Regex("[\\\\/:*?\"<>|\\u0000-\\u001F]")
    private val whitespaceSplitRegex = Regex("\\s+")

    enum class AutocompleteMatchKind(val label: String?) {
        EXACT("Exact"),
        STARTS_WITH("Starts with"),
        WORD_PREFIX("Match"),
        CONTAINS(null),
        FUZZY("Close"),
        POPULAR("Popular")
    }

    data class IndexedSuggestion(
        val value: String,
        val normalized: String,
        val frequency: Int = 1
    )

    data class ScoredAutocompleteMatch(
        val value: String,
        val matchKind: AutocompleteMatchKind
    )

    private const val MAX_CACHE_ENTRIES = 8192
    @Volatile private var searchNormCacheCurr = ConcurrentHashMap<String, String>(1024)
    @Volatile private var searchNormCachePrev = ConcurrentHashMap<String, String>(512)
    @Volatile private var displayStripCacheCurr = ConcurrentHashMap<String, String>(1024)
    @Volatile private var displayStripCachePrev = ConcurrentHashMap<String, String>(512)
    @Volatile private var splitArtistCacheCurr = ConcurrentHashMap<String, List<String>>(512)
    @Volatile private var splitArtistCachePrev = ConcurrentHashMap<String, List<String>>(256)

    fun clearCaches() {
        searchNormCacheCurr.clear()
        searchNormCachePrev.clear()
        displayStripCacheCurr.clear()
        displayStripCachePrev.clear()
        splitArtistCacheCurr.clear()
        splitArtistCachePrev.clear()
    }

    /**
     * Normalizes Latin, Persian/Farsi, and Arabic text for reliable search & matching
     * without mutating original display tags.
     */
    fun normalizeForSearch(input: String?): String {
        if (input.isNullOrEmpty()) return ""
        val len = input.length
        var start = 0
        while (start < len && input[start].isWhitespace()) start++
        if (start == len) return ""
        var end = len - 1
        while (end > start && input[end].isWhitespace()) end--

        var isAscii = true
        var needsTransform = start > 0 || end < len - 1
        var prevSpace = false
        for (i in start..end) {
            val ch = input[i]
            if (ch.code >= 128) {
                isAscii = false
                break
            }
            if (ch in 'A'..'Z') {
                needsTransform = true
                prevSpace = false
            } else if (ch == ' ' || ch == '\t' || ch == '\n' || ch == '\r') {
                if (ch != ' ' || prevSpace) {
                    needsTransform = true
                }
                prevSpace = true
            } else {
                prevSpace = false
            }
        }
        if (isAscii) {
            if (!needsTransform) return input
            val out = CharArray(end - start + 1)
            var outIdx = 0
            var inSpace = false
            for (i in start..end) {
                val ch = input[i]
                if (ch == ' ' || ch == '\t' || ch == '\n' || ch == '\r') {
                    if (!inSpace) {
                        out[outIdx++] = ' '
                        inSpace = true
                    }
                } else {
                    inSpace = false
                    out[outIdx++] = if (ch in 'A'..'Z') (ch.code + 32).toChar() else ch
                }
            }
            return String(out, 0, outIdx)
        }

        if (len <= 160) {
            (searchNormCacheCurr[input] ?: searchNormCachePrev[input])?.let { return it }
        }

        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFKD)
        val result = buildString(decomposed.length) {
            var pendingSpace = false
            for (i in decomposed.indices) {
                val ch = decomposed[i]
                if ((ch in '\u0300'..'\u036F') || (ch in '\u064B'..'\u065F') || ch == '\u0670') {
                    continue
                }
                if (ch == '\u200C' || ch == '\u200D' || ch.isWhitespace()) {
                    if (isNotEmpty()) pendingSpace = true
                    continue
                }
                if (pendingSpace) {
                    append(' ')
                    pendingSpace = false
                }
                when (ch) {
                    'ي', 'ى', 'ئ' -> append('ی')
                    'ك' -> append('ک')
                    'ة', 'ۀ' -> append('ه')
                    'أ', 'إ', 'آ' -> append('ا')
                    'ؤ' -> append('و')
                    '۰', '٠' -> append('0')
                    '۱', '١' -> append('1')
                    '۲', '٢' -> append('2')
                    '۳', '٣' -> append('3')
                    '۴', '٤' -> append('4')
                    '۵', '٥' -> append('5')
                    '۶', '٦' -> append('6')
                    '۷', '٧' -> append('7')
                    '۸', '٨' -> append('8')
                    '۹', '٩' -> append('9')
                    else -> append(ch.lowercaseChar())
                }
            }
        }
        if (len <= 160) {
            if (searchNormCacheCurr.size >= MAX_CACHE_ENTRIES) {
                searchNormCachePrev = searchNormCacheCurr
                searchNormCacheCurr = ConcurrentHashMap(1024)
            }
            searchNormCacheCurr[input] = result
        }
        return result
    }

    fun buildTrackSearchIndex(
        title: String,
        artist: String,
        album: String,
        albumArtist: String,
        genre: String,
        composer: String,
        folderName: String
    ): String {
        val sb = StringBuilder(128)
        fun appendPart(raw: String) {
            val norm = normalizeForSearch(raw)
            if (norm.isNotEmpty()) {
                if (sb.isNotEmpty()) sb.append(" | ")
                sb.append(norm)
            }
        }
        appendPart(title)
        appendPart(artist)
        appendPart(album)
        appendPart(albumArtist)
        appendPart(genre)
        appendPart(composer)
        appendPart(folderName)
        return sb.toString()
    }

    fun stripLrcTagsAndNormalize(plainLyrics: String, syncedLrc: String): String {
        val plain = plainLyrics.trim()
        if (plain.isNotEmpty()) {
            return normalizeForSearch(plain)
        }
        val synced = syncedLrc.trim()
        if (synced.isEmpty()) return ""
        val sb = StringBuilder(synced.length)
        var i = 0
        val len = synced.length
        while (i < len) {
            val ch = synced[i]
            if (ch == '[') {
                val close = synced.indexOf(']', i + 1)
                if (close > i) {
                    i = close + 1
                    sb.append(' ')
                    continue
                }
            } else if (ch == '<') {
                val close = synced.indexOf('>', i + 1)
                if (close > i) {
                    i = close + 1
                    sb.append(' ')
                    continue
                }
            }
            sb.append(ch)
            i++
        }
        return normalizeForSearch(sb.toString())
    }

    fun similarity(a: String, b: String): Float {
        val na = normalizeForSearch(a)
        val nb = normalizeForSearch(b)
        if (na.isEmpty() && nb.isEmpty()) return 1f
        if (na.isEmpty() || nb.isEmpty()) return 0f
        if (na == nb) return 1f
        val maxLen = max(na.length, nb.length)
        val dist = levenshtein(na, nb)
        return (1f - dist.toFloat() / maxLen.toFloat()).coerceIn(0f, 1f)
    }

    private fun levenshtein(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        var prev = IntArray(n + 1) { it }
        var curr = IntArray(n + 1)
        for (i in 1..m) {
            curr[0] = i
            for (j in 1..n) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(
                    min(curr[j - 1] + 1, prev[j] + 1),
                    prev[j - 1] + cost
                )
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[n]
    }

    fun sanitizeFilename(name: String): String {
        val cleaned = unsafeFilenameRegex.replace(name, "_").trim().trim('.')
        return cleaned.ifBlank { "Untitled" }
    }

    fun toTitleCase(input: String): String {
        if (input.isBlank()) return ""
        return input.trim()
            .split(whitespaceSplitRegex)
            .joinToString(" ") { word ->
                word.lowercase(Locale.getDefault()).replaceFirstChar {
                    if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
                }
            }
    }

    fun splitSearchTokens(normalizedQuery: String): List<String> {
        if (normalizedQuery.isEmpty()) return emptyList()
        if (normalizedQuery.indexOf(' ') < 0) return listOf(normalizedQuery)
        val tokens = ArrayList<String>(4)
        var i = 0
        val len = normalizedQuery.length
        while (i < len) {
            while (i < len && normalizedQuery[i] == ' ') i++
            if (i >= len) break
            var end = i + 1
            while (end < len && normalizedQuery[end] != ' ') end++
            tokens.add(normalizedQuery.substring(i, end))
            i = end
        }
        return tokens
    }

    fun matchesAllSearchTokens(
        normalizedHaystack: String,
        normalizedQuery: String,
        preSplitTokens: List<String>? = null
    ): Boolean {
        if (normalizedQuery.isEmpty()) return true
        if (normalizedQuery.indexOf(' ') < 0) {
            return normalizedHaystack.contains(normalizedQuery)
        }
        if (normalizedHaystack.contains(normalizedQuery)) return true
        val tokens = preSplitTokens ?: splitSearchTokens(normalizedQuery)
        for (i in 0 until tokens.size) {
            if (!normalizedHaystack.contains(tokens[i])) return false
        }
        return tokens.isNotEmpty()
    }

    fun matchesAllSearchTokens(
        normalizedHaystack: String,
        tokens: List<String>
    ): Boolean {
        if (tokens.isEmpty()) return true
        for (i in 0 until tokens.size) {
            if (!normalizedHaystack.contains(tokens[i])) return false
        }
        return true
    }

    /**
     * Scores a normalized search candidate for relevance ordering (Higher = better match, -1 = no match).
     */
    fun scoreSearchCandidate(
        normalizedHaystack: String,
        normalizedQuery: String,
        tokens: List<String> = splitSearchTokens(normalizedQuery)
    ): Int {
        if (normalizedQuery.isEmpty()) return 1
        if (normalizedHaystack == normalizedQuery) return 10_000
        if (normalizedHaystack.startsWith(normalizedQuery)) return 8_000
        if (hasWordPrefixMatch(normalizedHaystack, normalizedQuery)) return 6_500
        if (normalizedHaystack.contains(normalizedQuery)) return 4_800
        if (tokens.size > 1) {
            var allMatched = true
            var prefixHits = 0
            for (i in 0 until tokens.size) {
                val tok = tokens[i]
                if (!normalizedHaystack.contains(tok)) {
                    allMatched = false
                    break
                }
                if (hasWordPrefixMatch(normalizedHaystack, tok)) prefixHits++
            }
            if (allMatched) return 3_200 + (prefixHits * 250)
        }
        return -1
    }

    fun hasWordPrefixMatch(normalizedHaystack: String, normalizedToken: String): Boolean {
        if (normalizedToken.isEmpty() || normalizedHaystack.isEmpty()) return false
        if (normalizedHaystack.startsWith(normalizedToken)) return true
        val tLen = normalizedToken.length
        val hLen = normalizedHaystack.length
        if (tLen >= hLen) return false
        var idx = normalizedHaystack.indexOf(normalizedToken, startIndex = 1)
        while (idx > 0) {
            val prev = normalizedHaystack[idx - 1]
            if (prev == ' ' || prev == '|' || prev == '-' || prev == '_' || prev == '/' || prev == '(' || prev == '[') {
                return true
            }
            idx = normalizedHaystack.indexOf(normalizedToken, startIndex = idx + 1)
        }
        return false
    }

    fun isSubsequenceMatch(query: String, candidate: String): Boolean {
        val qLen = query.length
        val cLen = candidate.length
        if (qLen == 0) return true
        if (qLen > cLen) return false
        var qi = 0
        var ci = 0
        while (qi < qLen && ci < cLen) {
            if (query[qi] == candidate[ci]) {
                qi++
            }
            ci++
        }
        return qi == qLen
    }

    fun rankIndexedSuggestions(
        entries: List<IndexedSuggestion>,
        rawQuery: String,
        limit: Int = 10,
        excludeExactMatch: Boolean = true
    ): List<ScoredAutocompleteMatch> {
        if (entries.isEmpty() || limit <= 0) return emptyList()
        val normQ = normalizeForSearch(rawQuery)
        if (normQ.isEmpty()) {
            val count = min(limit, entries.size)
            val out = ArrayList<ScoredAutocompleteMatch>(count)
            for (i in 0 until count) {
                out.add(ScoredAutocompleteMatch(entries[i].value, AutocompleteMatchKind.POPULAR))
            }
            return out
        }

        val tokens = splitSearchTokens(normQ)
        val allowFuzzy = normQ.length >= 3 && tokens.size == 1

        class RankedCandidate(
            val value: String,
            val kind: AutocompleteMatchKind,
            val score: Int
        )

        val top = ArrayList<RankedCandidate>(limit + 1)
        val fuzzyBackups = if (allowFuzzy) ArrayList<RankedCandidate>(limit) else null

        fun insertTop(cand: RankedCandidate) {
            if (top.size == limit && cand.score <= top[top.lastIndex].score) return
            var pos = top.size
            while (pos > 0 && top[pos - 1].score < cand.score) {
                pos--
            }
            if (top.size < limit) {
                top.add(pos, cand)
            } else {
                top.add(pos, cand)
                top.removeAt(top.lastIndex)
            }
        }

        var minScoreBound = 0
        for (i in 0 until entries.size) {
            val entry = entries[i]
            val normCand = entry.normalized
            if (excludeExactMatch && normCand == normQ) continue

            val freqBonus = min(entry.frequency, 400) * 2
            val lenPenalty = min(entry.value.length, 60)

            var kind: AutocompleteMatchKind? = null
            var baseScore = 0
            val topFull = top.size == limit

            if (normCand == normQ) {
                kind = AutocompleteMatchKind.EXACT
                baseScore = 10_000_000
            } else if (normCand.startsWith(normQ)) {
                kind = AutocompleteMatchKind.STARTS_WITH
                baseScore = 8_000_000
            } else if (!topFull || minScoreBound <= 6_000_800) {
                // Single pass indexOf finds both CONTAINS and WORD_PREFIX without scanning twice
                if (tokens.size == 1) {
                    val qLen = normQ.length
                    val nLen = normCand.length
                    var idx = if (qLen <= nLen) normCand.indexOf(normQ) else -1
                    if (idx >= 0) {
                        var isWordPrefix = idx == 0
                        while (idx >= 0 && !isWordPrefix) {
                            if (idx > 0) {
                                val prev = normCand[idx - 1]
                                if (prev == ' ' || prev == '|' || prev == '-' || prev == '_' || prev == '/' || prev == '(' || prev == '[') {
                                    isWordPrefix = true
                                    break
                                }
                            }
                            idx = normCand.indexOf(normQ, startIndex = idx + 1)
                        }
                        if (isWordPrefix) {
                            kind = AutocompleteMatchKind.WORD_PREFIX
                            baseScore = 6_000_000
                        } else if (!topFull || minScoreBound <= 4_000_800) {
                            kind = AutocompleteMatchKind.CONTAINS
                            baseScore = 4_000_000
                        }
                    } else if (!topFull && fuzzyBackups != null && fuzzyBackups.size < limit && isSubsequenceMatch(normQ, normCand)) {
                        fuzzyBackups.add(
                            RankedCandidate(
                                value = entry.value,
                                kind = AutocompleteMatchKind.FUZZY,
                                score = 1_000_000 + freqBonus - lenPenalty
                            )
                        )
                    }
                } else {
                    if (hasWordPrefixMatch(normCand, normQ)) {
                        kind = AutocompleteMatchKind.WORD_PREFIX
                        baseScore = 6_000_000
                    } else if ((!topFull || minScoreBound <= 3_500_800) && matchesAllSearchTokens(normCand, normQ, tokens)) {
                        kind = AutocompleteMatchKind.CONTAINS
                        baseScore = 3_500_000
                    }
                }
            }

            if (kind != null) {
                val candScore = baseScore + freqBonus - lenPenalty
                if (!topFull || candScore > minScoreBound) {
                    insertTop(
                        RankedCandidate(
                            value = entry.value,
                            kind = kind,
                            score = candScore
                        )
                    )
                    if (top.size == limit) {
                        minScoreBound = top[limit - 1].score
                    }
                }
            }
        }

        val out = ArrayList<ScoredAutocompleteMatch>(limit)
        for (i in 0 until top.size) {
            val item = top[i]
            out.add(ScoredAutocompleteMatch(item.value, item.kind))
        }
        if (out.size < limit && fuzzyBackups != null && fuzzyBackups.isNotEmpty()) {
            fuzzyBackups.sortByDescending { it.score }
            val remaining = limit - out.size
            for (i in 0 until min(remaining, fuzzyBackups.size)) {
                val f = fuzzyBackups[i]
                out.add(ScoredAutocompleteMatch(f.value, f.kind))
            }
        }
        return out
    }

    fun formatDuration(ms: Long): String {
        val totalSec = if (ms <= 0L) 0L else ms / 1000L
        val hours = totalSec / 3600L
        val mins = ((totalSec % 3600L) / 60L).toInt()
        val secs = (totalSec % 60L).toInt()
        if (hours == 0L && mins < 100) {
            val buf = CharArray(5)
            buf[0] = ('0'.code + mins / 10).toChar()
            buf[1] = ('0'.code + mins % 10).toChar()
            buf[2] = ':'
            buf[3] = ('0'.code + secs / 10).toChar()
            buf[4] = ('0'.code + secs % 10).toChar()
            return String(buf)
        }
        val sb = StringBuilder(9)
        if (hours > 0L) {
            sb.append(hours).append(':')
        }
        if (mins < 10) sb.append('0')
        sb.append(mins).append(':')
        if (secs < 10) sb.append('0')
        sb.append(secs)
        return sb.toString()
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
        val gb = mb / 1024.0
        return String.format(Locale.US, "%.2f GB", gb)
    }

    private val wrappedFeatureRegex = Regex(
        """[\(\[]\s*(?:(?:feat|ft)\.\s*|(?:feat|ft|featuring|with)\s+)([^)\]]*)[\)\]]""",
        RegexOption.IGNORE_CASE
    )
    private val artistSeparatorRegex = Regex(
        """(?i)(?:\u0000|[,،;؛&]|\s+/\s+|\s+×\s+|\s+x\s+|\s+(?:(?:feat|ft|vs)\.\s*|(?:feat|ft|vs|featuring|with)\s+))"""
    )

    private fun cleanArtistToken(rawToken: String): String {
        var token = rawToken.trim().trim(',', '،', ';', '؛', '&', ' ', '\t')
        while (token.isNotEmpty()) {
            val openParen = token.count { it == '(' }
            val closeParen = token.count { it == ')' }
            val openBracket = token.count { it == '[' }
            val closeBracket = token.count { it == ']' }
            token = when {
                token.endsWith(')') && closeParen > openParen -> token.dropLast(1).trim()
                token.startsWith('(') && openParen > closeParen -> token.drop(1).trim()
                token.endsWith(']') && closeBracket > openBracket -> token.dropLast(1).trim()
                token.startsWith('[') && openBracket > closeBracket -> token.drop(1).trim()
                else -> break
            }
        }
        return token.trim(',', '،', ';', '؛', '&', ' ', '\t')
    }

    /**
     * Splits combined artist strings (e.g. "Artist A, Artist B & Artist C", "A feat. B")
     * into distinct trimmed display names while deduplicating normalized variants.
     */
    fun splitArtistNames(raw: String?): List<String> =
        splitArtistNamesIfEnabled(raw, splitEnabled = true)

    private fun hasPotentialArtistSplitSyntax(s: String): Boolean {
        val len = s.length
        for (i in 0 until len) {
            val c = s[i]
            if (c == ',' || c == '،' || c == ';' || c == '؛' || c == '&' || c == '/' ||
                c == '×' || c == '(' || c == '[' || c == '\u0000'
            ) {
                return true
            }
            if (c == ' ' && i + 2 < len) {
                val n1 = s[i + 1]
                if (n1 == 'x' || n1 == 'X' || n1 == 'f' || n1 == 'F' || n1 == 'v' || n1 == 'V' || n1 == 'w' || n1 == 'W') {
                    return true
                }
            }
        }
        return false
    }

    fun splitArtistNamesIfEnabled(raw: String?, splitEnabled: Boolean): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        if (!splitEnabled || !hasPotentialArtistSplitSyntax(raw)) {
            val trimmed = raw.trim()
            return if (trimmed.isNotEmpty()) listOf(trimmed) else emptyList()
        }
        val useCache = raw.length <= 160
        if (useCache) {
            (splitArtistCacheCurr[raw] ?: splitArtistCachePrev[raw])?.let { return it }
        }
        val unwrapped = wrappedFeatureRegex.replace(raw) { match ->
            ", ${match.groupValues[1]} "
        }
        val tokens = artistSeparatorRegex.split(unwrapped)
            .map { cleanArtistToken(it) }
            .filter { it.isNotEmpty() }

        if (tokens.isEmpty()) {
            val fallback = raw.trim()
            val out = if (fallback.isNotEmpty()) listOf(fallback) else emptyList()
            if (useCache) {
                if (splitArtistCacheCurr.size >= MAX_CACHE_ENTRIES) {
                    splitArtistCachePrev = splitArtistCacheCurr
                    splitArtistCacheCurr = ConcurrentHashMap(512)
                }
                splitArtistCacheCurr[raw] = out
            }
            return out
        }

        val seenKeys = HashSet<String>(tokens.size)
        val deduped = ArrayList<String>(tokens.size)
        for (token in tokens) {
            val key = normalizeForSearch(token).ifEmpty { token.lowercase(Locale.ROOT) }
            if (seenKeys.add(key)) {
                deduped.add(token)
            }
        }
        val nonUnknown = deduped.filterNot { it.equals("Unknown Artist", ignoreCase = true) }
        val result = if (nonUnknown.isNotEmpty()) nonUnknown else deduped
        if (useCache) {
            if (splitArtistCacheCurr.size >= MAX_CACHE_ENTRIES) {
                splitArtistCachePrev = splitArtistCacheCurr
                splitArtistCacheCurr = ConcurrentHashMap(512)
            }
            splitArtistCacheCurr[raw] = result
        }
        return result
    }

    /**
     * Extracts only the first/main artist name for listening insights and statistics attribution.
     * For tracks with separated artists (e.g. "Darius & Faramaz", "Darius feat. Faramaz"),
     * only the primary artist ("Darius") is returned so secondary artists do not receive stats.
     */
    fun extractPrimaryArtist(raw: String?, splitEnabled: Boolean = true): String {
        val parts = splitArtistNamesIfEnabled(raw, splitEnabled)
        val primary = parts.firstOrNull { it.isNotBlank() && !it.equals("Unknown Artist", ignoreCase = true) }
        if (!primary.isNullOrBlank()) return primary
        val rawTrimmed = raw?.trim().orEmpty()
        return if (rawTrimmed.isNotEmpty() && !rawTrimmed.equals("Unknown Artist", ignoreCase = true)) {
            rawTrimmed
        } else {
            "Unknown Artist"
        }
    }

    fun artistMatches(rawArtist: String?, targetArtist: String, splitEnabled: Boolean = true): Boolean {
        val targetNorm = normalizeForSearch(targetArtist)
        if (targetNorm.isEmpty() || rawArtist.isNullOrBlank()) return false
        if (normalizeForSearch(rawArtist) == targetNorm) return true
        if (!splitEnabled) return false
        return splitArtistNames(rawArtist).any { normalizeForSearch(it) == targetNorm }
    }

    fun trackMatchesArtist(
        artist: String,
        albumArtist: String,
        targetArtist: String,
        isAlbumArtist: Boolean,
        splitEnabled: Boolean = true
    ): Boolean {
        return if (isAlbumArtist) {
            artistMatches(albumArtist.ifBlank { artist }, targetArtist, splitEnabled)
        } else {
            artistMatches(artist, targetArtist, splitEnabled) ||
                (albumArtist.isNotBlank() && artistMatches(albumArtist, targetArtist, splitEnabled))
        }
    }

    private val bracketedUrlRegex = Regex(
        """[\(\[]\s*(?:https?://|www\.|t\.me/|@)?[a-z0-9\-_.]{2,}\.(?:com|net|org|ir|fm|co|io|tv|me|info|biz|cc|music|xyz)(?:/[^)\]]*)?\s*[\)\]]""",
        RegexOption.IGNORE_CASE
    )
    private val schemeOrWwwUrlRegex = Regex(
        """(?:https?://\S+|www\.\S+|t\.me/\S+|telegram\.me/\S+)""",
        RegexOption.IGNORE_CASE
    )
    private val trailingSiteRegex = Regex(
        """(?:\s*[-|•~]\s*|\s+)(?:@?[a-z0-9\-_.]{2,}\.(?:com|net|org|ir|fm|co|io|tv|me|info|biz|cc|music|xyz)(?:/\S*)?)\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val inlineDomainRegex = Regex(
        """\b(?:[a-z0-9\-_]{2,}\.)+(?:com|net|org|ir|fm|io|tv|me|info|biz|xyz)(?:/\S*)?\b""",
        RegexOption.IGNORE_CASE
    )
    private val trackPrefixFallbackRegex = Regex("""^\s*\d{1,3}\s*[._\-)]\s*(.+)$""")
    private val noiseSuffixFallbackRegex = Regex(
        """\s*[\(\[]\s*(?:official\s*(?:video|audio|lyric\s*video|hd|mv)|lyrics?|320\s*kbps|128\s*kbps|flac|hq|mp3|explicit|remaster(?:ed)?)\s*[\)\]]""",
        RegexOption.IGNORE_CASE
    )
    private val multiSpaceCollapseRegex = Regex("""\s{2,}""")
    private val trailingBarOrDotRegex = Regex("""\s*[|•]\s*$""")
    private val leadingBarOrDotRegex = Regex("""^\s*[|•-]\s*""")

    private val COMMON_URL_TLDS = arrayOf(
        ".com", ".net", ".org", ".ir", ".fm", ".co", ".io", ".tv", ".me",
        ".info", ".biz", ".cc", ".music", ".xyz"
    )

    private fun containsPotentialUrlOrDomain(s: String): Boolean {
        val len = s.length
        var dotIdx = s.indexOf('.')
        while (dotIdx >= 0 && dotIdx + 1 < len) {
            val next = s[dotIdx + 1]
            if (next in 'a'..'z' || next in 'A'..'Z') {
                for (i in COMMON_URL_TLDS.indices) {
                    val tld = COMMON_URL_TLDS[i]
                    if (dotIdx + tld.length <= len && s.regionMatches(dotIdx, tld, 0, tld.length, ignoreCase = true)) {
                        return true
                    }
                }
                if (dotIdx >= 3 && s.regionMatches(dotIdx - 3, "www.", 0, 4, ignoreCase = true)) {
                    return true
                }
                if (dotIdx >= 1 && dotIdx + 4 <= len && s.regionMatches(dotIdx - 1, "t.me/", 0, 5, ignoreCase = true)) {
                    return true
                }
            }
            dotIdx = s.indexOf('.', dotIdx + 1)
        }
        return s.contains("http", ignoreCase = true) ||
            s.contains("telegram.me/", ignoreCase = true)
    }

    /**
     * Strips URLs and common promotional domain watermarks for clean UI rendering
     * without mutating underlying audio file tags on disk.
     */
    fun stripUrlsForDisplay(raw: String?, enabled: Boolean = true): String {
        if (raw.isNullOrEmpty()) return ""
        if (!enabled) return raw.trim()
        if (raw.length <= 160) {
            (displayStripCacheCurr[raw] ?: displayStripCachePrev[raw])?.let { return it }
        }
        val len = raw.length
        var start = 0
        while (start < len && raw[start] <= ' ') start++
        if (start == len) return ""
        var end = len - 1
        while (end > start && raw[end] <= ' ') end--
        val trimmed = if (start == 0 && end == len - 1) raw else raw.substring(start, end + 1)

        var hasEdgeNoise = trimmed[0] == '-' || trimmed[0] == '_' || trimmed[0] == '|' || trimmed[0] == '•' ||
            trimmed[trimmed.lastIndex] == '-' || trimmed[trimmed.lastIndex] == '_' ||
            trimmed[trimmed.lastIndex] == '|' || trimmed[trimmed.lastIndex] == '•'
        var hasMultiSpace = false
        var hasDotOrScheme = false
        var prevSpace = false
        for (i in 0 until trimmed.length) {
            val c = trimmed[i]
            if (c == '.' || c == ':') {
                hasDotOrScheme = true
            } else if (c == '\t' || c == '\n' || c == '\r') {
                hasEdgeNoise = true
            } else if (c == ' ') {
                if (prevSpace) hasMultiSpace = true
                prevSpace = true
                continue
            }
            prevSpace = false
        }
        if (!hasDotOrScheme && !hasEdgeNoise && !hasMultiSpace) {
            if (raw.length <= 160) {
                if (displayStripCacheCurr.size >= MAX_CACHE_ENTRIES) {
                    displayStripCachePrev = displayStripCacheCurr
                    displayStripCacheCurr = ConcurrentHashMap(1024)
                }
                displayStripCacheCurr[raw] = trimmed
            }
            return trimmed
        }

        val hasUrlLike = if (hasDotOrScheme) containsPotentialUrlOrDomain(trimmed) else false
        var s = trimmed
        if (hasUrlLike) {
            s = bracketedUrlRegex.replace(s, " ")
            s = schemeOrWwwUrlRegex.replace(s, " ")
            s = trailingSiteRegex.replace(s, " ")
            s = inlineDomainRegex.replace(s, " ")
        } else if (!hasEdgeNoise && !hasMultiSpace) {
            if (raw.length <= 160) {
                if (displayStripCacheCurr.size >= MAX_CACHE_ENTRIES) {
                    displayStripCachePrev = displayStripCacheCurr
                    displayStripCacheCurr = ConcurrentHashMap(1024)
                }
                displayStripCacheCurr[raw] = trimmed
            }
            return trimmed
        }
        if (s.indexOf('|') >= 0 || s.indexOf('•') >= 0) {
            s = trailingBarOrDotRegex.replace(s, "")
            s = leadingBarOrDotRegex.replace(s, "")
        }
        s = multiSpaceCollapseRegex.replace(s, " ").trim().trim('-', '_', '|', '•', ' ')
        val out = s.ifBlank { trimmed }
        if (raw.length <= 160) {
            if (displayStripCacheCurr.size >= MAX_CACHE_ENTRIES) {
                displayStripCachePrev = displayStripCacheCurr
                displayStripCacheCurr = ConcurrentHashMap(1024)
            }
            displayStripCacheCurr[raw] = out
        }
        return out
    }

    fun cleanFilenameFallbackTitle(rawFileNameNoExt: String): String {
        val trimmed = rawFileNameNoExt.trim()
        if (trimmed.isEmpty()) return "Untitled"
        var s = trimmed.replace('_', ' ')
        val prefixMatch = trackPrefixFallbackRegex.matchEntire(s)
        if (prefixMatch != null) {
            val rest = prefixMatch.groupValues[1].trim()
            if (rest.isNotEmpty()) s = rest
        }
        s = noiseSuffixFallbackRegex.replace(s, " ")
        s = stripUrlsForDisplay(s, enabled = true)
        s = multiSpaceCollapseRegex.replace(s, " ").trim().trim('-', ' ')
        return s.ifBlank { trimmed }
    }

    fun fallbackLyricsKey(title: String, artist: String): String {
        return "${normalizeForSearch(artist)}::${normalizeForSearch(title)}"
    }
}
