package com.example.data.stream

import com.example.core.model.PodcastChapter
import com.example.data.db.PodcastEntity
import com.example.data.db.PodcastEpisodeEntity
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

data class ParsedPodcastFeed(
    val podcast: PodcastEntity,
    val episodes: List<PodcastEpisodeEntity>
)

object RssFeedParser {
    private val URL_SCHEME_REGEX = Regex("^(https?|icy|rtsp|mms)://.+", RegexOption.IGNORE_CASE)
    private val DOMAIN_LIKE_REGEX = Regex("^[a-z0-9.-]+\\.[a-z]{2,}(/.*|\\?.*)?$", RegexOption.IGNORE_CASE)
    private val HTML_BR_REGEX = Regex("<(br|/p|/div|/li)\\s*/?>", RegexOption.IGNORE_CASE)
    private val HTML_TAG_REGEX = Regex("<[^>]+>")
    private val MULTI_NEWLINE_REGEX = Regex("\\n{3,}")
    private val MULTI_SPACE_REGEX = Regex("[ \\t]{2,}")
    private val CHAPTER_LINE_REGEX = Regex(
        """^(?:\[|\()?(\d{1,2}:\d{2}(?::\d{2})?(?:\.\d+)?)(?:\]|\))?\s*[-–—:|•]?\s*(.{2,120})$""",
        RegexOption.MULTILINE
    )
    private val chapterJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    fun looksLikeUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.contains(' ')) return false
        return URL_SCHEME_REGEX.matches(trimmed) || DOMAIN_LIKE_REGEX.matches(trimmed)
    }

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return if (URL_SCHEME_REGEX.matches(trimmed)) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    fun looksLikePlaylistContent(url: String, contentType: String?, bodyPreview: String): Boolean {
        val lowerUrl = url.lowercase().substringBefore('?')
        val lowerType = contentType?.lowercase().orEmpty()
        if (lowerUrl.endsWith(".m3u") || lowerUrl.endsWith(".m3u8") || lowerUrl.endsWith(".pls")) return true
        if ("mpegurl" in lowerType || "scpls" in lowerType) return true
        val head = bodyPreview.trimStart().take(256).lowercase()
        return head.startsWith("#extm3u") || head.startsWith("[playlist]")
    }

    fun looksLikeXmlFeedContent(url: String, contentType: String?, bodyPreview: String): Boolean {
        val lowerUrl = url.lowercase().substringBefore('?')
        val lowerType = contentType?.lowercase().orEmpty()
        if (lowerType.contains("rss") || lowerType.contains("atom")) return true
        val head = bodyPreview.trimStart().take(512).lowercase()
        if (head.contains("<rss") || head.contains("<feed") || head.contains("<channel")) return true
        if ((lowerUrl.endsWith(".rss") || lowerUrl.endsWith(".xml") || lowerType.contains("xml")) && head.startsWith("<")) {
            return true
        }
        return false
    }

    fun parsePlaylistStreamUrls(content: String, baseUrl: String = ""): List<String> {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return emptyList()
        val lines = trimmed.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val result = mutableListOf<String>()

        if (trimmed.contains("[playlist]", ignoreCase = true) || lines.any { it.startsWith("File", ignoreCase = true) && it.contains('=') }) {
            for (line in lines) {
                if (line.startsWith("File", ignoreCase = true)) {
                    val eqIdx = line.indexOf('=')
                    if (eqIdx > 0 && eqIdx < line.lastIndex) {
                        val candidate = line.substring(eqIdx + 1).trim()
                        if (candidate.startsWith("http", ignoreCase = true) || candidate.startsWith("icy", ignoreCase = true)) {
                            result += candidate
                        }
                    }
                }
            }
        }

        if (result.isEmpty()) {
            for (line in lines) {
                if (line.startsWith("#")) continue
                if (line.startsWith("http://", ignoreCase = true) ||
                    line.startsWith("https://", ignoreCase = true) ||
                    line.startsWith("icy://", ignoreCase = true)
                ) {
                    result += line
                } else if (baseUrl.isNotBlank() && !line.contains("://")) {
                    val resolved = resolveRelativeUrl(baseUrl, line)
                    if (resolved != null) result += resolved
                }
            }
        }
        return result.distinct()
    }

    private fun resolveRelativeUrl(baseUrl: String, relative: String): String? {
        return runCatching {
            java.net.URI(baseUrl).resolve(relative).toString()
        }.getOrNull()
    }

    fun parsePodcastFeed(feedUrl: String, xmlContent: String): ParsedPodcastFeed? {
        val cleanXml = xmlContent.trimStart('\uFEFF', ' ', '\t', '\r', '\n')
        if (!cleanXml.contains("<rss", ignoreCase = true) &&
            !cleanXml.contains("<feed", ignoreCase = true) &&
            !cleanXml.contains("<channel", ignoreCase = true)
        ) {
            return null
        }

        val factory = XmlPullParserFactory.newInstance().apply {
            isNamespaceAware = false
        }
        val parser = factory.newPullParser()
        parser.setInput(StringReader(cleanXml))

        var channelTitle = ""
        var channelAuthor = ""
        var channelDescription = ""
        var channelArtwork: String? = null
        var channelWebsite: String? = null
        var channelCategory = ""
        var channelLanguage = ""
        var isAtom = false

        var inItem = false
        var inChannelImage = false
        var epTitle = ""
        var epDescription = ""
        var epAudioUrl = ""
        var epMimeType = ""
        var epLength = 0L
        var epGuid = ""
        var epPubDate = 0L
        var epDuration = 0L
        var epArtwork: String? = null
        val epChapters = mutableListOf<PodcastChapter>()

        val episodes = mutableListOf<PodcastEpisodeEntity>()
        val tagStack = ArrayDeque<String>()

        fun resetEpisode() {
            epTitle = ""
            epDescription = ""
            epAudioUrl = ""
            epMimeType = ""
            epLength = 0L
            epGuid = ""
            epPubDate = 0L
            epDuration = 0L
            epArtwork = null
            epChapters.clear()
        }

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val rawName = parser.name.orEmpty().lowercase(Locale.US)
                    tagStack.addLast(rawName)
                    if (rawName == "feed") {
                        isAtom = true
                    }
                    if (rawName == "item" || rawName == "entry") {
                        inItem = true
                        resetEpisode()
                    } else if (!inItem && rawName == "image") {
                        inChannelImage = true
                    }

                    when {
                        !inItem && (rawName == "itunes:image" || rawName == "media:thumbnail") -> {
                            val href = parser.getAttributeValue(null, "href")
                                ?: parser.getAttributeValue(null, "url")
                            if (!href.isNullOrBlank() && channelArtwork.isNullOrBlank()) {
                                channelArtwork = href.trim()
                            }
                        }
                        !inItem && rawName == "itunes:category" && channelCategory.isBlank() -> {
                            parser.getAttributeValue(null, "text")?.takeIf { it.isNotBlank() }?.let {
                                channelCategory = it.trim()
                            }
                        }
                        !inItem && isAtom && rawName == "link" -> {
                            val rel = parser.getAttributeValue(null, "rel").orEmpty()
                            val href = parser.getAttributeValue(null, "href").orEmpty()
                            if (href.isNotBlank() && (rel.isBlank() || rel.equals("alternate", true)) && channelWebsite.isNullOrBlank()) {
                                channelWebsite = href.trim()
                            }
                        }
                        inItem && rawName == "enclosure" -> {
                            val url = parser.getAttributeValue(null, "url").orEmpty().trim()
                            val type = parser.getAttributeValue(null, "type").orEmpty().trim()
                            val len = parser.getAttributeValue(null, "length")?.toLongOrNull() ?: 0L
                            if (url.isNotBlank() && (epAudioUrl.isBlank() || type.startsWith("audio", true))) {
                                epAudioUrl = url
                                epMimeType = type
                                epLength = len.coerceAtLeast(0L)
                            }
                        }
                        inItem && rawName == "media:content" -> {
                            val url = parser.getAttributeValue(null, "url").orEmpty().trim()
                            val type = parser.getAttributeValue(null, "type").orEmpty().trim()
                            val medium = parser.getAttributeValue(null, "medium").orEmpty().trim()
                            val fileSize = parser.getAttributeValue(null, "fileSize")?.toLongOrNull() ?: 0L
                            val durationAttr = parser.getAttributeValue(null, "duration")
                            if (url.isNotBlank() && epAudioUrl.isBlank() &&
                                (type.startsWith("audio", true) || medium.equals("audio", true) || type.isBlank())
                            ) {
                                epAudioUrl = url
                                epMimeType = type
                                epLength = fileSize.coerceAtLeast(0L)
                            }
                            if (epDuration <= 0L && !durationAttr.isNullOrBlank()) {
                                epDuration = parseDurationToMs(durationAttr)
                            }
                        }
                        inItem && rawName == "link" -> {
                            val rel = parser.getAttributeValue(null, "rel").orEmpty()
                            val href = parser.getAttributeValue(null, "href").orEmpty().trim()
                            val type = parser.getAttributeValue(null, "type").orEmpty().trim()
                            if (rel.equals("enclosure", true) && href.isNotBlank() && epAudioUrl.isBlank()) {
                                epAudioUrl = href
                                epMimeType = type
                                epLength = parser.getAttributeValue(null, "length")?.toLongOrNull() ?: 0L
                            }
                        }
                        inItem && (rawName == "itunes:image" || rawName == "media:thumbnail") -> {
                            val href = parser.getAttributeValue(null, "href")
                                ?: parser.getAttributeValue(null, "url")
                            if (!href.isNullOrBlank() && epArtwork.isNullOrBlank()) {
                                epArtwork = href.trim()
                            }
                        }
                        inItem && (rawName == "psc:chapter" || rawName == "chapter") -> {
                            val startAttr = parser.getAttributeValue(null, "start").orEmpty()
                            val titleAttr = parser.getAttributeValue(null, "title").orEmpty().trim()
                            val hrefAttr = parser.getAttributeValue(null, "href")?.trim()?.takeIf { it.isNotBlank() }
                            if (startAttr.isNotBlank() && titleAttr.isNotBlank()) {
                                val startMs = parseDurationToMs(startAttr)
                                epChapters += PodcastChapter(
                                    startMs = startMs,
                                    title = cleanHtml(titleAttr),
                                    url = hrefAttr
                                )
                            }
                        }
                    }

                    val textVal = runCatching {
                        if (rawName in TEXT_LEAF_TAGS) safeNextText(parser) else null
                    }.getOrNull()

                    if (!textVal.isNullOrBlank()) {
                        val cleanVal = textVal.trim()
                        if (!inItem) {
                            when (rawName) {
                                "title" -> if (!inChannelImage && channelTitle.isBlank()) channelTitle = cleanHtml(cleanVal)
                                "itunes:author", "managingeditor", "dc:creator" -> if (channelAuthor.isBlank()) channelAuthor = cleanHtml(cleanVal)
                                "name" -> if (isAtom && "author" in tagStack && channelAuthor.isBlank()) channelAuthor = cleanHtml(cleanVal)
                                "description", "itunes:summary", "subtitle" -> {
                                    if (!inChannelImage && cleanVal.length > channelDescription.length) {
                                        channelDescription = cleanHtml(cleanVal)
                                    }
                                }
                                "link" -> if (!isAtom && !inChannelImage && channelWebsite.isNullOrBlank()) channelWebsite = cleanVal
                                "url" -> if (inChannelImage && channelArtwork.isNullOrBlank()) channelArtwork = cleanVal
                                "language" -> if (channelLanguage.isBlank()) channelLanguage = cleanVal
                                "category" -> if (channelCategory.isBlank()) channelCategory = cleanHtml(cleanVal)
                            }
                        } else {
                            when (rawName) {
                                "title" -> if (epTitle.isBlank()) epTitle = cleanHtml(cleanVal)
                                "description", "itunes:summary", "summary", "content:encoded", "content" -> {
                                    val cleaned = cleanHtml(cleanVal)
                                    if (cleaned.length > epDescription.length) epDescription = cleaned
                                }
                                "guid", "id" -> if (epGuid.isBlank()) epGuid = cleanVal
                                "pubdate", "published", "updated" -> if (epPubDate == 0L) epPubDate = parseDateToMs(cleanVal)
                                "itunes:duration" -> if (epDuration == 0L) epDuration = parseDurationToMs(cleanVal)
                            }
                        }
                        // safeNextText already advances past END_TAG
                        tagStack.removeLastOrNull()
                        if (rawName == "image") inChannelImage = false
                    }
                }

                XmlPullParser.END_TAG -> {
                    val rawName = parser.name.orEmpty().lowercase(Locale.US)
                    tagStack.removeLastOrNull()
                    if (rawName == "image") {
                        inChannelImage = false
                    } else if ((rawName == "item" || rawName == "entry") && inItem) {
                        inItem = false
                        if (epAudioUrl.isNotBlank()) {
                            val stableId = epGuid.ifBlank { epAudioUrl }
                            val key = "${feedUrl}::${abs(stableId.hashCode())}_${stableId.takeLast(32)}"
                            val resolvedChapters = extractChaptersFromText(epDescription, epChapters)
                            episodes += PodcastEpisodeEntity(
                                episodeKey = key,
                                feedUrl = feedUrl,
                                title = epTitle.ifBlank { "Untitled Episode" },
                                description = epDescription,
                                audioUrl = epAudioUrl,
                                artworkUrl = epArtwork ?: channelArtwork,
                                publishedAtMs = epPubDate,
                                durationMs = epDuration,
                                fileSizeBytes = epLength,
                                mimeType = epMimeType,
                                chaptersJson = encodeChapters(resolvedChapters)
                            )
                        }
                    }
                }
            }
            eventType = parser.next()
        }

        if (channelTitle.isBlank() && episodes.isEmpty()) return null
        val resolvedTitle = channelTitle.ifBlank { feedUrl.substringAfter("://").substringBefore('/') }
        val podcast = PodcastEntity(
            feedUrl = feedUrl,
            title = resolvedTitle,
            author = channelAuthor.ifBlank { "Podcast" },
            description = channelDescription,
            artworkUrl = channelArtwork,
            websiteUrl = channelWebsite,
            category = channelCategory,
            language = channelLanguage,
            lastRefreshedAtMs = System.currentTimeMillis()
        )
        return ParsedPodcastFeed(
            podcast = podcast,
            episodes = episodes.sortedByDescending { it.publishedAtMs }
        )
    }

    private fun safeNextText(parser: XmlPullParser): String {
        val sb = StringBuilder()
        var depth = 1
        while (depth > 0) {
            when (parser.next()) {
                XmlPullParser.TEXT, XmlPullParser.CDSECT -> sb.append(parser.text.orEmpty())
                XmlPullParser.ENTITY_REF -> sb.append(parser.text.orEmpty())
                XmlPullParser.START_TAG -> depth++
                XmlPullParser.END_TAG -> depth--
                XmlPullParser.END_DOCUMENT -> break
            }
        }
        return sb.toString()
    }

    fun parseDurationToMs(raw: String): Long {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return 0L
        val colonParts = trimmed.split(':')
        return when (colonParts.size) {
            1 -> ((trimmed.toDoubleOrNull() ?: 0.0) * 1000.0).toLong().coerceAtLeast(0L)
            2 -> {
                val mins = colonParts[0].toLongOrNull() ?: 0L
                val secs = colonParts[1].toDoubleOrNull() ?: 0.0
                ((mins * 60.0 + secs) * 1000.0).toLong().coerceAtLeast(0L)
            }
            3 -> {
                val hrs = colonParts[0].toLongOrNull() ?: 0L
                val mins = colonParts[1].toLongOrNull() ?: 0L
                val secs = colonParts[2].toDoubleOrNull() ?: 0.0
                (((hrs * 3600L + mins * 60L) + secs) * 1000.0).toLong().coerceAtLeast(0L)
            }
            else -> 0L
        }
    }

    fun parseDateToMs(raw: String): Long {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return 0L
        val patterns = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, d MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss z",
            "EEE, d MMM yyyy HH:mm:ss z",
            "dd MMM yyyy HH:mm:ss Z",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd"
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                    isLenient = true
                }.parse(trimmed)?.time
            }.getOrNull()
            if (parsed != null && parsed > 0L) return parsed
        }
        return 0L
    }

    fun cleanHtml(raw: String): String {
        if (raw.isBlank()) return ""
        val withBreaks = raw
            .replace(HTML_BR_REGEX, "\n")
            .replace("<p>", "", ignoreCase = true)
            .replace("<li>", "• ", ignoreCase = true)
        val noTags = withBreaks.replace(HTML_TAG_REGEX, "")
        val decoded = noTags
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
            .replace("&mdash;", "—")
            .replace("&ndash;", "–")
            .replace("&hellip;", "…")
        return decoded
            .replace("\r\n", "\n")
            .replace(MULTI_SPACE_REGEX, " ")
            .replace(MULTI_NEWLINE_REGEX, "\n\n")
            .trim()
    }

    fun extractChaptersFromText(
        description: String,
        existingChapters: List<PodcastChapter> = emptyList()
    ): List<PodcastChapter> {
        if (existingChapters.isNotEmpty()) {
            return existingChapters.sortedBy { it.startMs }.distinctBy { it.startMs to it.title }
        }
        if (description.isBlank()) return emptyList()
        val found = mutableListOf<PodcastChapter>()
        CHAPTER_LINE_REGEX.findAll(description).forEach { match ->
            val timeRaw = match.groupValues[1]
            val titleRaw = match.groupValues[2].trim().trimEnd('-', '–', '—', ':').trim()
            if (titleRaw.length >= 2 && !titleRaw.startsWith("http", ignoreCase = true)) {
                val startMs = parseDurationToMs(timeRaw)
                found += PodcastChapter(startMs = startMs, title = titleRaw)
            }
        }
        return if (found.size >= 2) {
            found.sortedBy { it.startMs }.distinctBy { it.startMs to it.title }
        } else {
            emptyList()
        }
    }

    fun encodeChapters(chapters: List<PodcastChapter>): String {
        if (chapters.isEmpty()) return ""
        return runCatching { chapterJson.encodeToString(chapters) }.getOrDefault("")
    }

    fun decodeChapters(chaptersJson: String, descriptionFallback: String = ""): List<PodcastChapter> {
        if (chaptersJson.isNotBlank()) {
            val parsed = runCatching { chapterJson.decodeFromString<List<PodcastChapter>>(chaptersJson) }.getOrNull()
            if (!parsed.isNullOrEmpty()) return parsed.sortedBy { it.startMs }
        }
        return extractChaptersFromText(descriptionFallback)
    }

    private val TEXT_LEAF_TAGS = setOf(
        "title",
        "description",
        "itunes:summary",
        "itunes:author",
        "itunes:duration",
        "managingeditor",
        "dc:creator",
        "name",
        "subtitle",
        "summary",
        "content",
        "content:encoded",
        "link",
        "url",
        "language",
        "category",
        "guid",
        "id",
        "pubdate",
        "published",
        "updated"
    )

    data class OpmlFeedEntry(
        val title: String,
        val xmlUrl: String,
        val htmlUrl: String? = null
    )

    fun parseOpmlFeedUrls(opmlXml: String): List<OpmlFeedEntry> {
        if (opmlXml.isBlank()) return emptyList()
        val entries = mutableListOf<OpmlFeedEntry>()
        val seenUrls = hashSetOf<String>()
        runCatching {
            val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
            val parser = factory.newPullParser().apply {
                setInput(StringReader(opmlXml.trim().trimStart('\uFEFF')))
            }
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG && parser.name.equals("outline", ignoreCase = true)) {
                    var xmlUrlRaw = ""
                    var titleRaw = ""
                    var textRaw = ""
                    var htmlUrlRaw: String? = null
                    for (i in 0 until parser.attributeCount) {
                        val attrName = parser.getAttributeName(i).orEmpty()
                        val attrVal = parser.getAttributeValue(i).orEmpty().trim()
                        when {
                            attrName.equals("xmlUrl", ignoreCase = true) -> xmlUrlRaw = attrVal
                            attrName.equals("title", ignoreCase = true) -> titleRaw = attrVal
                            attrName.equals("text", ignoreCase = true) -> textRaw = attrVal
                            attrName.equals("htmlUrl", ignoreCase = true) -> if (attrVal.isNotBlank()) htmlUrlRaw = attrVal
                        }
                    }
                    val normalizedXml = normalizeUrl(xmlUrlRaw)
                    if (normalizedXml.isNotBlank() && seenUrls.add(normalizedXml)) {
                        val title = titleRaw.ifBlank { textRaw }
                            .replace("\r\n", " ")
                            .replace('\n', ' ')
                            .trim()
                            .ifBlank { normalizedXml.substringAfter("://").substringBefore('/') }
                        entries += OpmlFeedEntry(
                            title = title,
                            xmlUrl = normalizedXml,
                            htmlUrl = htmlUrlRaw?.let(::normalizeUrl)?.takeIf { it.isNotBlank() }
                        )
                    }
                }
                eventType = parser.next()
            }
        }
        return entries
    }

    fun generateOpmlXml(podcasts: List<PodcastEntity>): String {
        val dateStr = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", Locale.US).format(java.util.Date())
        return buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine("""<opml version="2.0">""")
            appendLine("""  <head>""")
            appendLine("""    <title>Cadence Podcast Subscriptions</title>""")
            appendLine("""    <dateCreated>${escapeXml(dateStr)}</dateCreated>""")
            appendLine("""  </head>""")
            appendLine("""  <body>""")
            appendLine("""    <outline text="Podcasts">""")
            podcasts.distinctBy { normalizeUrl(it.feedUrl) }.forEach { pod ->
                val feed = normalizeUrl(pod.feedUrl)
                if (feed.isNotBlank()) {
                    val label = escapeXml(pod.title.ifBlank { feed })
                    val htmlAttr = pod.websiteUrl?.takeIf { it.isNotBlank() }
                        ?.let { """ htmlUrl="${escapeXml(it)}"""" }
                        .orEmpty()
                    appendLine("""      <outline type="rss" text="$label" title="$label" xmlUrl="${escapeXml(feed)}"$htmlAttr/>""")
                }
            }
            appendLine("""    </outline>""")
            appendLine("""  </body>""")
            append("""</opml>""")
        }
    }

    private fun escapeXml(raw: String): String = buildString(raw.length) {
        raw.forEach { ch ->
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(ch)
            }
        }
    }
}
