package com.example.data.lyrics

import com.example.core.model.LrcLine
import com.example.core.model.LrcWord
import com.example.core.model.ParsedLrc
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

object LrcParser {
    private val lineTimestampRegex = Regex("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?]")
    private val wordTimestampRegex = Regex("<(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?>([^<]*)")
    private val idSeq = AtomicLong(0L)

    internal fun nextLineId(): String = "lrc_${idSeq.incrementAndGet()}"

    private fun formatLineId(prefixChars: CharArray, lineIdx: Int): String {
        val pLen = prefixChars.size
        var digits = 1
        var tmp = lineIdx
        while (tmp >= 10) {
            tmp /= 10
            digits++
        }
        val buf = CharArray(pLen + digits)
        prefixChars.copyInto(buf)
        var b = lineIdx
        var pos = buf.size - 1
        for (i in 0 until digits) {
            buf[pos--] = ('0'.code + (b % 10)).toChar()
            b /= 10
        }
        return String(buf)
    }

    fun parse(rawText: String?): ParsedLrc {
        if (rawText.isNullOrBlank()) return ParsedLrc()
        val normalizedInput = if (rawText.startsWith('\uFEFF')) rawText.substring(1) else rawText
        var title: String? = null
        var artist: String? = null
        var album: String? = null
        var offsetMs = 0L

        val fileSeq = idSeq.incrementAndGet()
        val idPrefixChars = "lrc_${fileSeq}_".toCharArray()
        var lineSeq = 0
        val len = normalizedInput.length
        val hasCr = normalizedInput.indexOf('\r') >= 0
        val parsedLines = ArrayList<LrcLine>((len / 28).coerceIn(16, 512))
        var anySynced = false
        var hasUnsyncedLine = false
        var alreadySorted = true
        var lastSyncedTimeMs = -1L

        var lineStart = 0
        while (lineStart <= len) {
            val lineEnd: Int
            val nextLineStart: Int
            if (!hasCr) {
                val nlIdx = normalizedInput.indexOf('\n', lineStart)
                if (nlIdx >= 0) {
                    lineEnd = nlIdx
                    nextLineStart = nlIdx + 1
                } else {
                    lineEnd = len
                    nextLineStart = len + 1
                }
            } else {
                var endScan = lineStart
                while (endScan < len) {
                    val c = normalizedInput[endScan]
                    if (c == '\n' || c == '\r') break
                    endScan++
                }
                lineEnd = endScan
                nextLineStart = if (endScan < len && normalizedInput[endScan] == '\r' &&
                    endScan + 1 < len && normalizedInput[endScan + 1] == '\n'
                ) {
                    endScan + 2
                } else {
                    endScan + 1
                }
            }

            var tStart = lineStart
            var tEnd = lineEnd
            while (tStart < tEnd && normalizedInput[tStart] <= ' ') tStart++
            while (tEnd > tStart && normalizedInput[tEnd - 1] <= ' ') tEnd--
            lineStart = nextLineStart

            val tLen = tEnd - tStart
            if (tLen <= 0) {
                if (parsedLines.isNotEmpty()) {
                    hasUnsyncedLine = true
                    parsedLines.add(LrcLine(id = formatLineId(idPrefixChars, lineSeq++), timeMs = null, text = ""))
                }
                if (lineEnd == len) break
                continue
            }

            // Fast metadata tag check without regex or substring allocation
            if (tLen >= 5 && normalizedInput[tStart] == '[' && normalizedInput[tEnd - 1] == ']') {
                val colonIdx = normalizedInput.indexOf(':', tStart + 1)
                if (colonIdx in (tStart + 1) until tEnd) {
                    if (colonIdx == tStart + 3) {
                        if (normalizedInput.regionMatches(tStart + 1, "ti", 0, 2, ignoreCase = true)) {
                            title = trimSubstring(normalizedInput, tStart + 4, tEnd - 1)
                            if (lineEnd == len) break
                            continue
                        } else if (normalizedInput.regionMatches(tStart + 1, "ar", 0, 2, ignoreCase = true)) {
                            artist = trimSubstring(normalizedInput, tStart + 4, tEnd - 1)
                            if (lineEnd == len) break
                            continue
                        } else if (normalizedInput.regionMatches(tStart + 1, "al", 0, 2, ignoreCase = true)) {
                            album = trimSubstring(normalizedInput, tStart + 4, tEnd - 1)
                            if (lineEnd == len) break
                            continue
                        }
                    } else if (colonIdx == tStart + 7 && normalizedInput.regionMatches(tStart + 1, "offset", 0, 6, ignoreCase = true)) {
                        offsetMs = trimSubstring(normalizedInput, tStart + 8, tEnd - 1).toLongOrNull() ?: 0L
                        if (lineEnd == len) break
                        continue
                    }
                }
            }

            // Fast path: standard leading [mm:ss.xx] or chained [mm:ss.xx][mm:ss.yy] without mid-line timestamps
            if (normalizedInput[tStart] == '[') {
                var pos = tStart
                var fastTimesCount = 0
                var fastT0 = 0L
                var fastT1 = 0L
                var fastExtra: ArrayList<Long>? = null
                while (pos < tEnd && normalizedInput[pos] == '[') {
                    val bracketEnd = normalizedInput.indexOf(']', pos + 1)
                    if (bracketEnd < 0 || bracketEnd >= tEnd) break
                    val parsedMs = tryParseStandardTimestamp(normalizedInput, pos + 1, bracketEnd)
                    if (parsedMs < 0L) break
                    val ms = (parsedMs + offsetMs).coerceAtLeast(0L)
                    when (fastTimesCount) {
                        0 -> fastT0 = ms
                        1 -> fastT1 = ms
                        else -> {
                            val list = fastExtra ?: ArrayList<Long>(4).also {
                                it.add(fastT0)
                                it.add(fastT1)
                                fastExtra = it
                            }
                            list.add(ms)
                        }
                    }
                    fastTimesCount++
                    pos = bracketEnd + 1
                }
                val nextBracket = if (pos < tEnd) normalizedInput.indexOf('[', pos) else -1
                if (fastTimesCount > 0 && (nextBracket < 0 || nextBracket >= tEnd)) {
                    anySynced = true
                    val contentPart = if (pos >= tEnd) "" else trimSubstring(normalizedInput, pos, tEnd)
                    val words = if (contentPart.indexOf('<') >= 0) parseEnhancedWords(contentPart, offsetMs) else emptyList()
                    val cleanText = if (words.isNotEmpty()) words.joinToString("") { it.text }.trim() else contentPart
                    if (fastTimesCount == 1) {
                        if (fastT0 < lastSyncedTimeMs) alreadySorted = false
                        lastSyncedTimeMs = fastT0
                        parsedLines.add(
                            LrcLine(
                                id = formatLineId(idPrefixChars, lineSeq++),
                                timeMs = fastT0,
                                text = cleanText,
                                words = words
                            )
                        )
                    } else if (fastTimesCount == 2) {
                        if (fastT0 < lastSyncedTimeMs) alreadySorted = false
                        lastSyncedTimeMs = fastT0
                        parsedLines.add(LrcLine(id = formatLineId(idPrefixChars, lineSeq++), timeMs = fastT0, text = cleanText, words = words))
                        if (fastT1 < lastSyncedTimeMs) alreadySorted = false
                        lastSyncedTimeMs = fastT1
                        parsedLines.add(LrcLine(id = formatLineId(idPrefixChars, lineSeq++), timeMs = fastT1, text = cleanText, words = words))
                    } else {
                        val list = fastExtra!!
                        for (i in 0 until list.size) {
                            val ms = list[i]
                            if (ms < lastSyncedTimeMs) alreadySorted = false
                            lastSyncedTimeMs = ms
                            parsedLines.add(LrcLine(id = formatLineId(idPrefixChars, lineSeq++), timeMs = ms, text = cleanText, words = words))
                        }
                    }
                    if (lineEnd == len) break
                    continue
                }
            }

            val trimmed = if (tStart == 0 && tEnd == len) normalizedInput else normalizedInput.substring(tStart, tEnd)
            val firstBracket = trimmed.indexOf('[')
            var match = if (firstBracket >= 0) lineTimestampRegex.find(trimmed, startIndex = firstBracket) else null
            if (match == null) {
                hasUnsyncedLine = true
                parsedLines.add(
                    LrcLine(
                        id = formatLineId(idPrefixChars, lineSeq++),
                        timeMs = null,
                        text = trimmed
                    )
                )
            } else {
                anySynced = true
                var timesCount = 0
                var time0 = 0L
                var time1 = 0L
                var extraTimes: ArrayList<Long>? = null

                var contiguousPrefixEnd = 0
                var allContiguousFromStart = true
                var contentBuilder: StringBuilder? = null
                var cursor = 0

                while (match != null) {
                    val g1 = match.groups[1]!!.range
                    val g2 = match.groups[2]!!.range
                    val g3 = match.groups[3]?.range
                    val rawMs = parseTimestampRangeToMs(trimmed, g1, g2, g3)
                    val ms = (rawMs + offsetMs).coerceAtLeast(0L)
                    when (timesCount) {
                        0 -> time0 = ms
                        1 -> time1 = ms
                        else -> {
                            val list = extraTimes ?: ArrayList<Long>(4).also {
                                it.add(time0)
                                it.add(time1)
                                extraTimes = it
                            }
                            list.add(ms)
                        }
                    }
                    timesCount++

                    val mStart = match.range.first
                    val mEnd = match.range.last + 1
                    if (allContiguousFromStart && mStart == contiguousPrefixEnd) {
                        contiguousPrefixEnd = mEnd
                    } else {
                        if (allContiguousFromStart) {
                            allContiguousFromStart = false
                            contentBuilder = StringBuilder(tLen)
                            cursor = contiguousPrefixEnd
                        }
                        contentBuilder!!.append(trimmed, cursor, mStart)
                    }
                    cursor = mEnd
                    match = match.next()
                }

                val contentPart = if (allContiguousFromStart) {
                    trimSubstring(trimmed, contiguousPrefixEnd, tLen)
                } else {
                    contentBuilder!!.append(trimmed, cursor, tLen)
                    contentBuilder.toString().trim()
                }

                val words = if (contentPart.indexOf('<') >= 0) parseEnhancedWords(contentPart, offsetMs) else emptyList()
                val cleanText = if (words.isNotEmpty()) {
                    words.joinToString("") { it.text }.trim()
                } else {
                    contentPart
                }

                if (timesCount == 1) {
                    if (time0 < lastSyncedTimeMs) alreadySorted = false
                    lastSyncedTimeMs = time0
                    parsedLines.add(
                        LrcLine(
                            id = formatLineId(idPrefixChars, lineSeq++),
                            timeMs = time0,
                            text = cleanText,
                            words = words
                        )
                    )
                } else if (timesCount == 2) {
                    if (time0 < lastSyncedTimeMs) alreadySorted = false
                    lastSyncedTimeMs = time0
                    parsedLines.add(
                        LrcLine(
                            id = formatLineId(idPrefixChars, lineSeq++),
                            timeMs = time0,
                            text = cleanText,
                            words = words
                        )
                    )
                    if (time1 < lastSyncedTimeMs) alreadySorted = false
                    lastSyncedTimeMs = time1
                    parsedLines.add(
                        LrcLine(
                            id = formatLineId(idPrefixChars, lineSeq++),
                            timeMs = time1,
                            text = cleanText,
                            words = words
                        )
                    )
                } else {
                    val list = extraTimes!!
                    for (i in 0 until list.size) {
                        val ms = list[i]
                        if (ms < lastSyncedTimeMs) alreadySorted = false
                        lastSyncedTimeMs = ms
                        parsedLines.add(
                            LrcLine(
                                id = formatLineId(idPrefixChars, lineSeq++),
                                timeMs = ms,
                                text = cleanText,
                                words = words
                            )
                        )
                    }
                }
            }
            if (lineEnd == len) break
        }

        val finalLines = if (anySynced) {
            if (!hasUnsyncedLine && alreadySorted) {
                parsedLines
            } else {
                parsedLines.filter { it.timeMs != null }.sortedBy { it.timeMs ?: Long.MAX_VALUE }
            }
        } else {
            parsedLines
        }

        return ParsedLrc(
            title = title,
            artist = artist,
            album = album,
            offsetMs = offsetMs,
            lines = finalLines,
            isSynced = anySynced && finalLines.isNotEmpty()
        )
    }

    /**
     * Resolves display lyrics when both synced LRC and plain lyrics are present.
     * Whenever valid timestamped lyrics exist, returns strictly the synced LRC and its
     * timed lines, ignoring separate plain/unsynced text.
     */
    fun resolvePreferredParsed(syncedLrc: String?, plainLyrics: String?): Pair<String, ParsedLrc> {
        val syncedRaw = syncedLrc?.trim().orEmpty()
        if (syncedRaw.isNotEmpty()) {
            val parsedSynced = parse(syncedRaw)
            if (parsedSynced.isSynced) {
                return syncedRaw to parsedSynced
            }
        }
        val plainRaw = plainLyrics?.trim().orEmpty()
        if (plainRaw.isNotEmpty()) {
            val parsedPlain = parse(plainRaw)
            return plainRaw to parsedPlain
        }
        if (syncedRaw.isNotEmpty()) {
            return syncedRaw to parse(syncedRaw)
        }
        return "" to ParsedLrc()
    }

    private fun tryParseStandardTimestamp(s: String, start: Int, end: Int): Long {
        if (end - start < 4) return -1L
        var i = start
        // Parse 1..3 minute digits
        var mins = 0L
        var minDigits = 0
        while (i < end && minDigits < 3) {
            val d = s[i] - '0'
            if (d !in 0..9) break
            mins = mins * 10L + d
            minDigits++
            i++
        }
        if (minDigits == 0 || i >= end || s[i] != ':') return -1L
        i++
        // Parse exact 2 second digits
        if (i + 2 > end) return -1L
        val s1 = s[i] - '0'
        val s2 = s[i + 1] - '0'
        if (s1 !in 0..9 || s2 !in 0..9) return -1L
        val secs = s1 * 10L + s2
        i += 2
        if (i == end) {
            return (mins * 60_000L) + (secs * 1_000L)
        }
        val sep = s[i]
        if (sep != '.' && sep != ':') return -1L
        i++
        val fracLen = end - i
        if (fracLen !in 1..3) return -1L
        var frac = 0L
        for (j in i until end) {
            val d = s[j] - '0'
            if (d !in 0..9) return -1L
            frac = frac * 10L + d
        }
        val fracMs = when (fracLen) {
            1 -> frac * 100L
            2 -> frac * 10L
            else -> frac
        }
        return (mins * 60_000L) + (secs * 1_000L) + fracMs
    }

    private fun trimSubstring(s: String, start: Int, end: Int): String {
        var a = start
        var b = end
        while (a < b && s[a] <= ' ') a++
        while (b > a && s[b - 1] <= ' ') b--
        return if (a >= b) "" else s.substring(a, b)
    }

    private fun parseDigits(s: String, start: Int, endInclusive: Int): Long {
        var acc = 0L
        for (i in start..endInclusive) {
            val d = s[i] - '0'
            if (d in 0..9) {
                acc = acc * 10L + d
            }
        }
        return acc
    }

    private fun parseTimestampRangeToMs(
        s: String,
        minRange: IntRange,
        secRange: IntRange,
        fracRange: IntRange?
    ): Long {
        val mins = parseDigits(s, minRange.first, minRange.last)
        val secs = parseDigits(s, secRange.first, secRange.last)
        val fracMs = if (fracRange == null || fracRange.isEmpty()) {
            0L
        } else {
            val fLen = fracRange.last - fracRange.first + 1
            when (fLen) {
                1 -> parseDigits(s, fracRange.first, fracRange.last) * 100L
                2 -> parseDigits(s, fracRange.first, fracRange.last) * 10L
                else -> parseDigits(s, fracRange.first, fracRange.first + 2)
            }
        }
        return (mins * 60_000L) + (secs * 1_000L) + fracMs
    }

    private fun parseEnhancedWords(content: String, offsetMs: Long): List<LrcWord> {
        if (!content.contains('<')) return emptyList()
        var m = wordTimestampRegex.find(content) ?: return emptyList()
        val list = ArrayList<LrcWord>(8)
        while (true) {
            val ms = parseTimestampRangeToMs(
                content,
                m.groups[1]!!.range,
                m.groups[2]!!.range,
                m.groups[3]?.range
            ) + offsetMs
            list.add(LrcWord(timeMs = ms.coerceAtLeast(0L), text = m.groupValues[4]))
            m = m.next() ?: break
        }
        return list
    }

    fun formatTimestamp(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val mins = safe / 60_000L
        val secs = (safe % 60_000L) / 1_000L
        val centis = (safe % 1_000L) / 10L
        return buildString(10) {
            append('[')
            if (mins < 10L) append('0')
            append(mins).append(':')
            if (secs < 10L) append('0')
            append(secs).append('.')
            if (centis < 10L) append('0')
            append(centis).append(']')
        }
    }

    fun serialize(lines: List<LrcLine>, title: String? = null, artist: String? = null, album: String? = null): String {
        val sb = StringBuilder()
        if (!title.isNullOrBlank()) sb.appendLine("[ti:$title]")
        if (!artist.isNullOrBlank()) sb.appendLine("[ar:$artist]")
        if (!album.isNullOrBlank()) sb.appendLine("[al:$album]")
        val hasAnyTime = lines.any { it.timeMs != null }
        val ordered = if (hasAnyTime) lines.sortedWith(compareBy(nullsLast()) { it.timeMs }) else lines
        for (line in ordered) {
            if (line.timeMs != null) {
                sb.appendLine("${formatTimestamp(line.timeMs)}${line.text}")
            } else {
                sb.appendLine(line.text)
            }
        }
        return sb.toString().trimEnd()
    }

    fun findActiveLineIndex(lines: List<LrcLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var low = 0
        var high = lines.lastIndex
        var result = -1
        while (low <= high) {
            val mid = (low + high) ushr 1
            val t = lines[mid].timeMs
            if (t == null) {
                high = mid - 1
            } else if (t <= positionMs) {
                result = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return result
    }

    fun shiftAllTimestamps(lines: List<LrcLine>, deltaMs: Long): List<LrcLine> {
        return lines.map { line ->
            if (line.timeMs != null) {
                line.copy(timeMs = (line.timeMs + deltaMs).coerceAtLeast(0L))
            } else {
                line
            }
        }
    }

    fun fromPlainLines(plainText: String): List<LrcLine> {
        val result = ArrayList<LrcLine>()
        val len = plainText.length
        var lineStart = 0
        while (lineStart <= len) {
            var lineEnd = lineStart
            while (lineEnd < len) {
                val c = plainText[lineEnd]
                if (c == '\n' || c == '\r') break
                lineEnd++
            }
            result.add(LrcLine(id = nextLineId(), timeMs = null, text = plainText.substring(lineStart, lineEnd)))
            if (lineEnd >= len) break
            lineStart = if (plainText[lineEnd] == '\r' && lineEnd + 1 < len && plainText[lineEnd + 1] == '\n') {
                lineEnd + 2
            } else {
                lineEnd + 1
            }
        }
        return result
    }
}
