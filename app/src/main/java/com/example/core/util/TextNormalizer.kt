package com.example.core.util

import java.text.Normalizer
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

object TextNormalizer {

    private val unsafeFilenameRegex = Regex("[\\\\/:*?\"<>|\\u0000-\\u001F]")
    private val whitespaceSplitRegex = Regex("\\s+")

    private const val MAX_CACHE_ENTRIES = 2048
    private val searchNormCache = java.util.Collections.synchronizedMap(
        object : LinkedHashMap<String, String>(512, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean {
                return size > MAX_CACHE_ENTRIES
            }
        }
    )
    private val displayStripCache = java.util.Collections.synchronizedMap(
        object : LinkedHashMap<String, String>(512, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean {
                return size > MAX_CACHE_ENTRIES
            }
        }
    )
    private val splitArtistCache = java.util.Collections.synchronizedMap(
        object : LinkedHashMap<String, List<String>>(512, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<String>>?): Boolean {
                return size > MAX_CACHE_ENTRIES
            }
        }
    )

    fun clearCaches() {
        searchNormCache.clear()
        displayStripCache.clear()
        splitArtistCache.clear()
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
            searchNormCache[input]?.let { return it }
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
            searchNormCache[input] = result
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

    fun formatDuration(ms: Long): String {
        val totalSec = ms.coerceAtLeast(0L) / 1000L
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        val sb = StringBuilder(8)
        if (hours > 0L) {
            sb.append(hours).append(':')
        }
        if (mins < 10L) sb.append('0')
        sb.append(mins).append(':')
        if (secs < 10L) sb.append('0')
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

    fun splitArtistNamesIfEnabled(raw: String?, splitEnabled: Boolean): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        if (!splitEnabled) {
            val trimmed = raw.trim()
            return if (trimmed.isNotEmpty()) listOf(trimmed) else emptyList()
        }
        val useCache = raw.length <= 160
        if (useCache) {
            splitArtistCache[raw]?.let { return it }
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
            if (useCache) splitArtistCache[raw] = out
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
            splitArtistCache[raw] = result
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

    /**
     * Strips URLs and common promotional domain watermarks for clean UI rendering
     * without mutating underlying audio file tags on disk.
     */
    fun stripUrlsForDisplay(raw: String?, enabled: Boolean = true): String {
        if (raw.isNullOrEmpty()) return ""
        val len = raw.length
        var start = 0
        while (start < len && raw[start].isWhitespace()) start++
        if (start == len) return ""
        var end = len - 1
        while (end > start && raw[end].isWhitespace()) end--
        val trimmed = if (start == 0 && end == len - 1) raw else raw.substring(start, end + 1)
        if (!enabled) return trimmed

        var hasTrigger = trimmed[0] == '-' || trimmed[0] == '_' ||
            trimmed[trimmed.lastIndex] == '-' || trimmed[trimmed.lastIndex] == '_'
        if (!hasTrigger) {
            var prevSpace = false
            for (i in trimmed.indices) {
                val c = trimmed[i]
                if (c == '.' || c == ':' || c == '|' || c == '•' || c == '\t' || c == '\n' || c == '\r') {
                    hasTrigger = true
                    break
                }
                if (c == ' ') {
                    if (prevSpace) {
                        hasTrigger = true
                        break
                    }
                    prevSpace = true
                } else {
                    prevSpace = false
                }
            }
        }
        if (!hasTrigger) return trimmed

        if (trimmed.length <= 160) {
            displayStripCache[trimmed]?.let { return it }
        }

        var s = bracketedUrlRegex.replace(trimmed, " ")
        s = schemeOrWwwUrlRegex.replace(s, " ")
        s = trailingSiteRegex.replace(s, " ")
        s = inlineDomainRegex.replace(s, " ")
        s = trailingBarOrDotRegex.replace(s, "")
        s = leadingBarOrDotRegex.replace(s, "")
        s = multiSpaceCollapseRegex.replace(s, " ").trim().trim('-', '_', '|', '•', ' ')
        val out = s.ifBlank { trimmed }
        if (trimmed.length <= 160) {
            displayStripCache[trimmed] = out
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
