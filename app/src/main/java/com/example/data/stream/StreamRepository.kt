package com.example.data.stream

import android.content.Context
import android.net.Uri
import com.example.data.db.PodcastEntity
import com.example.data.db.PodcastEpisodeEntity
import com.example.data.db.RadioStationEntity
import com.example.data.db.STREAM_FEED_TAG_PREFIX
import com.example.data.db.STREAM_KEY_TAG_PREFIX
import com.example.data.db.STREAM_KIND_TAG_PREFIX
import com.example.data.db.StreamDao
import com.example.data.db.StreamDownloadStatus
import com.example.data.db.StreamHistoryEntity
import com.example.data.db.StreamMediaKind
import com.example.data.db.TrackEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.abs

data class DiscoveredPodcast(
    val collectionId: Long,
    val title: String,
    val author: String,
    val feedUrl: String,
    val artworkUrl: String?,
    val genre: String,
    val episodeCount: Int
)

data class ItunesGenreOption(
    val genreId: Int?,
    val label: String
)

data class RadioCategoryTag(
    val name: String,
    val stationCount: Int
)

data class OpmlImportSummary(
    val totalFound: Int,
    val importedCount: Int,
    val alreadySubscribedCount: Int,
    val failedCount: Int
)

val ITUNES_PODCAST_GENRES = listOf(
    ItunesGenreOption(null, "All Charts"),
    ItunesGenreOption(1318, "Technology"),
    ItunesGenreOption(1489, "News"),
    ItunesGenreOption(1324, "Society & Culture"),
    ItunesGenreOption(1303, "Comedy"),
    ItunesGenreOption(1533, "Science"),
    ItunesGenreOption(1321, "Business"),
    ItunesGenreOption(1310, "Music"),
    ItunesGenreOption(1545, "Sports"),
    ItunesGenreOption(1512, "Health"),
    ItunesGenreOption(1488, "True Crime"),
    ItunesGenreOption(1301, "Arts"),
    ItunesGenreOption(1304, "Education")
)

data class StreamDownloadProgress(
    val itemKey: String,
    val title: String,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val status: StreamDownloadStatus,
    val errorMessage: String? = null
) {
    val fraction: Float
        get() = if (totalBytes > 0L) (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else -1f
}

sealed interface UrlResolveOutcome {
    data class PodcastFeed(val parsed: ParsedPodcastFeed) : UrlResolveOutcome
    data class AudioStream(val streamUrl: String, val resolvedUrl: String, val suggestedTitle: String, val isRadioPlaylist: Boolean) : UrlResolveOutcome
    data class Error(val message: String) : UrlResolveOutcome
}

class StreamRepository(
    private val context: Context,
    private val streamDao: StreamDao,
    private val okHttpClientProvider: () -> OkHttpClient
) {
    private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeDownloadJobs = java.util.concurrent.ConcurrentHashMap<String, Job>()

    private val _downloadProgress = MutableStateFlow<Map<String, StreamDownloadProgress>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, StreamDownloadProgress>> = _downloadProgress.asStateFlow()

    private val downloadsRootDir: File by lazy {
        File(context.filesDir, "stream_downloads").apply { mkdirs() }
    }
    private val episodeDownloadsDir: File by lazy {
        File(downloadsRootDir, "episodes").apply { mkdirs() }
    }
    private val audioDownloadsDir: File by lazy {
        File(downloadsRootDir, "audio").apply { mkdirs() }
    }

    fun observeSubscribedPodcasts(): Flow<List<PodcastEntity>> = streamDao.observeSubscribedPodcasts()
    fun observePodcast(feedUrl: String): Flow<PodcastEntity?> = streamDao.observePodcast(feedUrl)
    fun observeEpisodesForPodcast(feedUrl: String): Flow<List<PodcastEpisodeEntity>> = streamDao.observeEpisodesForPodcast(feedUrl)
    fun observeRecentSubscribedEpisodes(limit: Int = 80): Flow<List<PodcastEpisodeEntity>> = streamDao.observeRecentSubscribedEpisodes(limit)
    fun observeDownloadedEpisodes(): Flow<List<PodcastEpisodeEntity>> = streamDao.observeDownloadedEpisodes()
    fun observeLikedEpisodes(): Flow<List<PodcastEpisodeEntity>> = streamDao.observeLikedEpisodes()
    fun observeQueuedAutoDownloadEpisodes(): Flow<List<PodcastEpisodeEntity>> = streamDao.observeQueuedAutoDownloadEpisodes()
    fun observeSavedRadioStations(): Flow<List<RadioStationEntity>> = streamDao.observeSavedRadioStations()
    fun observeStreamHistory(limit: Int = 80): Flow<List<StreamHistoryEntity>> = streamDao.observeStreamHistory(limit)
    fun observeDownloadedStreams(): Flow<List<StreamHistoryEntity>> = streamDao.observeDownloadedStreams()

    suspend fun getPodcast(feedUrl: String): PodcastEntity? = withContext(Dispatchers.IO) {
        streamDao.getPodcast(feedUrl)
    }

    suspend fun getEpisode(episodeKey: String): PodcastEpisodeEntity? = withContext(Dispatchers.IO) {
        streamDao.getEpisode(episodeKey)
    }

    suspend fun getEpisodesForPodcastOnce(feedUrl: String): List<PodcastEpisodeEntity> = withContext(Dispatchers.IO) {
        streamDao.getEpisodesForPodcastOnce(feedUrl)
    }

    suspend fun getRadioStation(stationKey: String): RadioStationEntity? = withContext(Dispatchers.IO) {
        streamDao.getRadioStation(stationKey)
    }

    suspend fun getStreamHistory(streamUrl: String): StreamHistoryEntity? = withContext(Dispatchers.IO) {
        streamDao.getStreamHistory(streamUrl)
    }

    suspend fun searchItunesPodcasts(
        query: String,
        genreId: Int? = null,
        limit: Int = 25
    ): Result<List<DiscoveredPodcast>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanQuery = query.trim()
            if (cleanQuery.isBlank() && genreId == null) {
                return@runCatching fetchItunesTopPodcasts(limit = limit).getOrThrow()
            }
            val effectiveTerm = cleanQuery.ifBlank {
                ITUNES_PODCAST_GENRES.firstOrNull { it.genreId == genreId }?.label ?: "podcast"
            }
            val encoded = URLEncoder.encode(effectiveTerm, "UTF-8")
            val genreParam = genreId?.let { "&genreId=$it" }.orEmpty()
            val url = "https://itunes.apple.com/search?media=podcast&entity=podcast&term=$encoded$genreParam&limit=$limit"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()
            val bodyStr = okHttpClientProvider().newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Podcast search returned HTTP ${resp.code}")
                resp.body?.string().orEmpty()
            }
            parseItunesSearchJson(bodyStr)
        }
    }

    suspend fun fetchItunesTopPodcasts(
        genreId: Int? = null,
        limit: Int = 25
    ): Result<List<DiscoveredPodcast>> = withContext(Dispatchers.IO) {
        runCatching {
            val client = okHttpClientProvider()
            val genreSegment = genreId?.let { "/genre=$it" }.orEmpty()
            val chartUrl = "https://itunes.apple.com/us/rss/toppodcasts/limit=$limit$genreSegment/json"
            val chartReq = Request.Builder()
                .url(chartUrl)
                .header("User-Agent", USER_AGENT)
                .build()
            val chartRaw = client.newCall(chartReq).execute().use { resp ->
                if (!resp.isSuccessful) error("iTunes top charts returned HTTP ${resp.code}")
                resp.body?.string().orEmpty()
            }
            val entries = JSONObject(chartRaw)
                .optJSONObject("feed")
                ?.optJSONArray("entry")
                ?: JSONArray()
            val ids = mutableListOf<String>()
            for (i in 0 until entries.length()) {
                val entry = entries.optJSONObject(i) ?: continue
                val id = entry.optJSONObject("id")?.optJSONObject("attributes")?.optString("im:id").orEmpty().trim()
                if (id.isNotBlank()) ids += id
            }
            if (ids.isEmpty()) {
                val fallbackTerm = ITUNES_PODCAST_GENRES.firstOrNull { it.genreId == genreId }?.label ?: "podcast"
                return@runCatching searchItunesPodcasts(fallbackTerm, genreId, limit).getOrThrow()
            }
            val lookupUrl = "https://itunes.apple.com/lookup?id=${ids.take(limit).joinToString(",")}&entity=podcast"
            val lookupReq = Request.Builder()
                .url(lookupUrl)
                .header("User-Agent", USER_AGENT)
                .build()
            val lookupRaw = client.newCall(lookupReq).execute().use { resp ->
                if (!resp.isSuccessful) error("iTunes lookup returned HTTP ${resp.code}")
                resp.body?.string().orEmpty()
            }
            parseItunesSearchJson(lookupRaw)
        }
    }

    suspend fun fetchRadioBrowserTags(limit: Int = 24): Result<List<RadioCategoryTag>> = withContext(Dispatchers.IO) {
        var lastError: Throwable? = null
        for (host in RADIO_BROWSER_HOSTS) {
            val attempt = runCatching {
                val url = "$host/json/tags?hidebroken=true&order=stationcount&reverse=true&limit=${limit.coerceIn(5, 60)}"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", USER_AGENT)
                    .build()
                val raw = okHttpClientProvider().newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("Radio tags HTTP ${resp.code}")
                    resp.body?.string().orEmpty()
                }
                parseRadioBrowserTagsJson(raw)
            }
            if (attempt.isSuccess) return@withContext attempt
            lastError = attempt.exceptionOrNull()
        }
        Result.failure(lastError ?: IllegalStateException("Unable to load radio categories"))
    }

    suspend fun fetchRadioBrowserStations(
        query: String = "",
        tag: String = "",
        order: String = "clickcount",
        limit: Int = 30
    ): Result<List<RadioStationEntity>> = withContext(Dispatchers.IO) {
        val safeOrder = order.takeIf { it in setOf("clickcount", "votes", "bitrate", "random") } ?: "clickcount"
        var lastError: Throwable? = null
        for (host in RADIO_BROWSER_HOSTS) {
            val attempt = runCatching {
                val encQuery = if (query.isNotBlank()) URLEncoder.encode(query.trim(), "UTF-8") else ""
                val encTag = if (tag.isNotBlank()) URLEncoder.encode(tag.trim().lowercase(Locale.US), "UTF-8") else ""
                val url = when {
                    query.isNotBlank() && tag.isNotBlank() ->
                        "$host/json/stations/search?name=$encQuery&tag=$encTag&hidebroken=true&order=$safeOrder&reverse=true&limit=$limit"
                    query.isNotBlank() ->
                        "$host/json/stations/search?name=$encQuery&hidebroken=true&order=$safeOrder&reverse=true&limit=$limit"
                    tag.isNotBlank() ->
                        "$host/json/stations/bytag/$encTag?hidebroken=true&order=$safeOrder&reverse=true&limit=$limit"
                    safeOrder == "votes" ->
                        "$host/json/stations/topvote/$limit?hidebroken=true"
                    else ->
                        "$host/json/stations/topclick/$limit?hidebroken=true"
                }
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", USER_AGENT)
                    .build()
                val raw = okHttpClientProvider().newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("Radio directory HTTP ${resp.code}")
                    resp.body?.string().orEmpty()
                }
                parseRadioBrowserArray(JSONArray(raw))
            }
            if (attempt.isSuccess) return@withContext attempt
            lastError = attempt.exceptionOrNull()
        }
        Result.failure(lastError ?: IllegalStateException("Unable to reach radio directory"))
    }

    suspend fun inspectUrl(rawInput: String): UrlResolveOutcome = withContext(Dispatchers.IO) {
        val normalized = RssFeedParser.normalizeUrl(rawInput)
        if (normalized.isBlank()) {
            return@withContext UrlResolveOutcome.Error("Enter a valid stream or podcast feed URL.")
        }
        val lower = normalized.lowercase(Locale.US).substringBefore('?')
        val audioExtensions = setOf(".mp3", ".m4a", ".aac", ".ogg", ".opus", ".flac", ".wav", ".weba")
        if (audioExtensions.any { lower.endsWith(it) }) {
            return@withContext UrlResolveOutcome.AudioStream(
                streamUrl = normalized,
                resolvedUrl = normalized,
                suggestedTitle = deriveTitleFromUrl(normalized),
                isRadioPlaylist = false
            )
        }

        val client = okHttpClientProvider()
        val res = runCatching {
            val req = Request.Builder()
                .url(normalized)
                .header("User-Agent", USER_AGENT)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@use UrlResolveOutcome.Error("Server returned HTTP ${resp.code}")
                }
                val finalUrl = resp.request.url.toString()
                val contentType = resp.header("Content-Type")
                val lowerType = contentType?.lowercase(Locale.US).orEmpty()
                if (lowerType.startsWith("audio/") || lowerType == "application/ogg") {
                    return@use UrlResolveOutcome.AudioStream(
                        streamUrl = normalized,
                        resolvedUrl = finalUrl,
                        suggestedTitle = deriveTitleFromUrl(finalUrl),
                        isRadioPlaylist = false
                    )
                }

                // Read up to 2MB for RSS/Atom or playlist detection without pulling endless live streams
                val source = resp.body?.source()
                val peekText = if (source != null) {
                    val peekBuffer = okio.Buffer()
                    var totalRead = 0L
                    val maxXmlBytes = 2L * 1024L * 1024L
                    // First peek 4KB to check if it's binary audio stream (Shoutcast/Icecast often uses application/octet-stream)
                    val initial = source.peek()
                    val headBytes = ByteArray(1024)
                    val headLen = initial.read(headBytes)
                    val headStr = if (headLen > 0) String(headBytes, 0, headLen, Charsets.UTF_8) else ""
                    if (RssFeedParser.looksLikePlaylistContent(finalUrl, contentType, headStr)) {
                        val fullPlaylist = source.readUtf8()
                        val urls = RssFeedParser.parsePlaylistStreamUrls(fullPlaylist, finalUrl)
                        val firstStream = urls.firstOrNull()
                        return@use if (firstStream != null) {
                            UrlResolveOutcome.AudioStream(
                                streamUrl = normalized,
                                resolvedUrl = firstStream,
                                suggestedTitle = deriveTitleFromUrl(normalized),
                                isRadioPlaylist = true
                            )
                        } else {
                            UrlResolveOutcome.Error("Playlist had no playable audio stream URL.")
                        }
                    }
                    if (!RssFeedParser.looksLikeXmlFeedContent(finalUrl, contentType, headStr)) {
                        // Treat unknown non-HTML binary streams as direct audio URL
                        if (headStr.trimStart().startsWith("<!doctype html", ignoreCase = true) ||
                            headStr.trimStart().startsWith("<html", ignoreCase = true)
                        ) {
                            return@use UrlResolveOutcome.Error("URL points to a web page rather than an audio stream or RSS feed.")
                        }
                        return@use UrlResolveOutcome.AudioStream(
                            streamUrl = normalized,
                            resolvedUrl = finalUrl,
                            suggestedTitle = deriveTitleFromUrl(finalUrl),
                            isRadioPlaylist = false
                        )
                    }

                    val chunk = ByteArray(16 * 1024)
                    while (totalRead < maxXmlBytes) {
                        val read = source.read(chunk)
                        if (read <= 0) break
                        peekBuffer.write(chunk, 0, read)
                        totalRead += read
                    }
                    peekBuffer.readUtf8()
                } else ""

                val parsed = RssFeedParser.parsePodcastFeed(finalUrl, peekText)
                if (parsed != null) {
                    UrlResolveOutcome.PodcastFeed(parsed)
                } else {
                    UrlResolveOutcome.Error("Could not recognize a podcast RSS feed or playable stream at this URL.")
                }
            }
        }.getOrElse { err ->
            // Many Icecast/SHOUTcast servers fail regular HTTP body peek or use ICY protocol; fallback to ExoPlayer direct stream
            if (lower.endsWith(".rss") || lower.endsWith(".xml")) {
                UrlResolveOutcome.Error(err.localizedMessage ?: "Failed to load feed URL.")
            } else {
                UrlResolveOutcome.AudioStream(
                    streamUrl = normalized,
                    resolvedUrl = normalized,
                    suggestedTitle = deriveTitleFromUrl(normalized),
                    isRadioPlaylist = false
                )
            }
        }
        res
    }

    suspend fun fetchAndSavePodcastFeed(
        feedUrl: String,
        subscribe: Boolean? = null,
        fallbackArtworkUrl: String? = null
    ): Result<ParsedPodcastFeed> = withContext(Dispatchers.IO) {
        runCatching {
            val normalized = RssFeedParser.normalizeUrl(feedUrl)
            val req = Request.Builder()
                .url(normalized)
                .header("User-Agent", USER_AGENT)
                .build()
            val body = okHttpClientProvider().newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("RSS feed returned HTTP ${resp.code}")
                resp.body?.string().orEmpty()
            }
            val parsed = RssFeedParser.parsePodcastFeed(normalized, body)
                ?: error("Invalid or empty RSS/Atom podcast feed.")

            val existingShow = streamDao.getPodcast(normalized)
            val finalSubscribed = subscribe ?: existingShow?.isSubscribed ?: false
            val finalPodcast = parsed.podcast.copy(
                artworkUrl = parsed.podcast.artworkUrl ?: fallbackArtworkUrl ?: existingShow?.artworkUrl,
                isSubscribed = finalSubscribed,
                subscribedAtMs = existingShow?.subscribedAtMs ?: System.currentTimeMillis(),
                lastRefreshedAtMs = System.currentTimeMillis(),
                autoDownload = existingShow?.autoDownload ?: false,
                customSpeed = existingShow?.customSpeed ?: 0f,
                skipIntroSec = existingShow?.skipIntroSec ?: 0,
                skipOutroSec = existingShow?.skipOutroSec ?: 0
            )
            streamDao.upsertPodcast(finalPodcast)

            val existingEpisodes = streamDao.getEpisodesForPodcastOnce(normalized).associateBy { it.episodeKey }
            val mergedEpisodes = parsed.episodes.map { ep ->
                val prev = existingEpisodes[ep.episodeKey]
                val resolvedArt = ep.artworkUrl ?: finalPodcast.artworkUrl
                if (prev != null) {
                    ep.copy(
                        artworkUrl = resolvedArt,
                        resumePositionMs = prev.resumePositionMs,
                        isPlayed = prev.isPlayed,
                        downloadStatus = prev.downloadStatus,
                        localFilePath = prev.localFilePath,
                        downloadedBytes = prev.downloadedBytes,
                        downloadedAtMs = prev.downloadedAtMs,
                        isLiked = prev.isLiked,
                        likedAtMs = prev.likedAtMs,
                        chaptersJson = ep.chaptersJson.ifBlank { prev.chaptersJson },
                        autoDownloadQueued = prev.autoDownloadQueued,
                        scheduledDownloadAtMs = prev.scheduledDownloadAtMs
                    )
                } else {
                    ep.copy(artworkUrl = resolvedArt)
                }
            }
            if (mergedEpisodes.isNotEmpty()) {
                streamDao.upsertEpisodes(mergedEpisodes)
            }
            ParsedPodcastFeed(finalPodcast, mergedEpisodes)
        }
    }

    suspend fun refreshAllSubscribedPodcasts(): Int = withContext(Dispatchers.IO) {
        val shows = streamDao.getSubscribedPodcastsOnce()
        if (shows.isEmpty()) return@withContext 0
        var updated = 0
        coroutineScope {
            shows.chunked(4).forEach { chunk ->
                val results = chunk.map { show ->
                    async {
                        fetchAndSavePodcastFeed(show.feedUrl, subscribe = true, fallbackArtworkUrl = show.artworkUrl).isSuccess
                    }
                }.awaitAll()
                updated += results.count { it }
            }
        }
        updated
    }

    suspend fun importOpmlFeeds(opmlXml: String): OpmlImportSummary = withContext(Dispatchers.IO) {
        val entries = RssFeedParser.parseOpmlFeedUrls(opmlXml)
        if (entries.isEmpty()) {
            return@withContext OpmlImportSummary(0, 0, 0, 0)
        }
        val existingFeeds = streamDao.getSubscribedPodcastsOnce()
            .map { RssFeedParser.normalizeUrl(it.feedUrl) }
            .toHashSet()
        val alreadyCount = entries.count { it.xmlUrl in existingFeeds }
        val toImport = entries.filter { it.xmlUrl !in existingFeeds }
        var imported = 0
        var failed = 0
        coroutineScope {
            toImport.chunked(4).forEach { chunk ->
                val outcomes = chunk.map { entry ->
                    async {
                        val res = fetchAndSavePodcastFeed(entry.xmlUrl, subscribe = true)
                        if (res.isFailure) {
                            // Still save lightweight subscription entry if feed was temporarily unreachable
                            val fallbackShow = PodcastEntity(
                                feedUrl = entry.xmlUrl,
                                title = entry.title,
                                author = "Podcast",
                                websiteUrl = entry.htmlUrl,
                                isSubscribed = true,
                                subscribedAtMs = System.currentTimeMillis()
                            )
                            streamDao.upsertPodcast(fallbackShow)
                            false
                        } else {
                            true
                        }
                    }
                }.awaitAll()
                imported += outcomes.size
                failed += outcomes.count { !it }
            }
        }
        OpmlImportSummary(
            totalFound = entries.size,
            importedCount = imported,
            alreadySubscribedCount = alreadyCount,
            failedCount = failed
        )
    }

    suspend fun setPodcastSubscribed(feedUrl: String, subscribed: Boolean) = withContext(Dispatchers.IO) {
        streamDao.setPodcastSubscribed(feedUrl, subscribed)
    }

    suspend fun updatePodcastPrefs(
        feedUrl: String,
        autoDownload: Boolean,
        customSpeed: Float,
        skipIntroSec: Int,
        skipOutroSec: Int
    ) = withContext(Dispatchers.IO) {
        streamDao.updatePodcastPrefs(
            feedUrl = feedUrl,
            autoDownload = autoDownload,
            customSpeed = customSpeed.coerceIn(0f, 3.0f),
            skipIntroSec = skipIntroSec.coerceIn(0, 300),
            skipOutroSec = skipOutroSec.coerceIn(0, 300)
        )
    }

    suspend fun unsubscribeAndRemovePodcast(feedUrl: String) = withContext(Dispatchers.IO) {
        val episodes = streamDao.getEpisodesForPodcastOnce(feedUrl)
        episodes.forEach { ep ->
            cancelDownload(ep.episodeKey)
            ep.localFilePath?.let { path -> runCatching { File(path).delete() } }
        }
        streamDao.deletePodcast(feedUrl)
    }

    suspend fun updateEpisodeProgress(
        episodeKey: String,
        positionMs: Long,
        durationMs: Long,
        markPlayedThresholdPct: Int = 94
    ): Boolean = withContext(Dispatchers.IO) {
        val existing = streamDao.getEpisode(episodeKey) ?: return@withContext false
        val effectiveDur = durationMs.takeIf { it > 0L } ?: existing.durationMs
        val pctFraction = (markPlayedThresholdPct.coerceIn(80, 100) / 100.0)
        val nearEnd = effectiveDur > 30_000L && positionMs >= (effectiveDur * pctFraction).toLong().coerceAtMost(effectiveDur - 12_000L)
        val nextPlayed = existing.isPlayed || nearEnd
        val clampedPos = if (nearEnd) 0L else positionMs.coerceAtLeast(0L)
        streamDao.updateEpisodeProgress(episodeKey, clampedPos, nextPlayed)
        nearEnd && !existing.isPlayed
    }

    suspend fun setEpisodePlayed(episodeKey: String, played: Boolean) = withContext(Dispatchers.IO) {
        streamDao.setEpisodePlayed(episodeKey, played)
    }

    suspend fun markOlderEpisodesPlayed(feedUrl: String, beforePublishedAtMs: Long) = withContext(Dispatchers.IO) {
        streamDao.markOlderEpisodesPlayed(feedUrl, beforePublishedAtMs)
    }

    suspend fun setAllEpisodesPlayed(feedUrl: String, played: Boolean) = withContext(Dispatchers.IO) {
        streamDao.setAllEpisodesPlayed(feedUrl, played)
    }

    suspend fun queueUnplayedEpisodesAutoDownload(feedUrl: String, scheduledAtMs: Long = System.currentTimeMillis()) = withContext(Dispatchers.IO) {
        streamDao.queueUnplayedEpisodesAutoDownload(feedUrl, scheduledAtMs)
    }

    suspend fun downloadUnplayedEpisodes(feedUrl: String, limit: Int = 5): Int = withContext(Dispatchers.IO) {
        val podcast = streamDao.getPodcast(feedUrl)
        val candidates = streamDao.getNewAutoDownloadCandidates(feedUrl, limit.coerceIn(1, 20))
        candidates.forEach { ep ->
            startEpisodeDownload(ep, podcast?.title.orEmpty())
        }
        candidates.size
    }

    suspend fun deleteAllDownloadsForPodcast(feedUrl: String): Int = withContext(Dispatchers.IO) {
        val episodes = streamDao.getEpisodesForPodcastOnce(feedUrl)
        var cleared = 0
        episodes.forEach { ep ->
            cancelDownload(ep.episodeKey)
            val hadFile = !ep.localFilePath.isNullOrBlank() || ep.downloadStatus != StreamDownloadStatus.NONE.name
            ep.localFilePath?.let { path -> runCatching { File(path).delete() } }
            if (hadFile) {
                streamDao.updateEpisodeDownloadState(ep.episodeKey, StreamDownloadStatus.NONE.name, null, 0L, 0L)
                cleared++
            }
        }
        cleared
    }

    suspend fun toggleEpisodeLiked(episodeKey: String): Boolean = withContext(Dispatchers.IO) {
        val existing = streamDao.getEpisode(episodeKey) ?: return@withContext false
        val next = !existing.isLiked
        streamDao.setEpisodeLiked(episodeKey, next, if (next) System.currentTimeMillis() else 0L)
        next
    }

    suspend fun setEpisodeLiked(episodeKey: String, liked: Boolean) = withContext(Dispatchers.IO) {
        streamDao.setEpisodeLiked(episodeKey, liked, if (liked) System.currentTimeMillis() else 0L)
    }

    suspend fun queueEpisodeAutoDownload(episodeKey: String, scheduledAtMs: Long) = withContext(Dispatchers.IO) {
        val existing = streamDao.getEpisode(episodeKey) ?: return@withContext
        if (existing.downloadStatus == StreamDownloadStatus.DOWNLOADED.name) return@withContext
        streamDao.setEpisodeAutoDownloadQueued(episodeKey, true, scheduledAtMs)
    }

    suspend fun cancelEpisodeAutoDownload(episodeKey: String) = withContext(Dispatchers.IO) {
        streamDao.setEpisodeAutoDownloadQueued(episodeKey, false, 0L)
    }

    suspend fun getQueuedAutoDownloadEpisodesOnce(): List<PodcastEpisodeEntity> = withContext(Dispatchers.IO) {
        streamDao.getQueuedAutoDownloadEpisodesOnce()
    }

    suspend fun getNewAutoDownloadCandidates(feedUrl: String, limit: Int): List<PodcastEpisodeEntity> = withContext(Dispatchers.IO) {
        streamDao.getNewAutoDownloadCandidates(feedUrl, limit)
    }

    suspend fun getSubscribedPodcastsOnce(): List<PodcastEntity> = withContext(Dispatchers.IO) {
        streamDao.getSubscribedPodcastsOnce()
    }

    suspend fun cleanupDownloadsAfterPlayback(
        feedUrl: String,
        maxDownloadedPerShow: Int,
        deleteAfterPlayed: Boolean
    ) = withContext(Dispatchers.IO) {
        val episodes = streamDao.getEpisodesForPodcastOnce(feedUrl)
        val downloaded = episodes
            .filter { it.downloadStatus == StreamDownloadStatus.DOWNLOADED.name && !it.localFilePath.isNullOrBlank() }
            .sortedByDescending { it.downloadedAtMs }
        if (deleteAfterPlayed) {
            downloaded.filter { it.isPlayed && !it.isLiked }.forEach { ep ->
                deleteEpisodeDownload(ep.episodeKey)
            }
        }
        if (maxDownloadedPerShow > 0) {
            val remaining = streamDao.getEpisodesForPodcastOnce(feedUrl)
                .filter { it.downloadStatus == StreamDownloadStatus.DOWNLOADED.name && !it.localFilePath.isNullOrBlank() }
                .sortedByDescending { it.downloadedAtMs }
            if (remaining.size > maxDownloadedPerShow) {
                remaining.drop(maxDownloadedPerShow).filter { !it.isLiked }.forEach { ep ->
                    deleteEpisodeDownload(ep.episodeKey)
                }
            }
        }
    }

    suspend fun saveCustomRadioStation(
        name: String,
        streamUrl: String,
        genre: String = "Custom Radio"
    ): RadioStationEntity = withContext(Dispatchers.IO) {
        val normalized = RssFeedParser.normalizeUrl(streamUrl)
        val resolved = resolvePlaylistIfNeeded(normalized)
        val existing = streamDao.getRadioStationByUrl(normalized)
        val station = RadioStationEntity(
            stationKey = existing?.stationKey ?: "custom_${abs(normalized.hashCode())}",
            name = name.trim().ifBlank { deriveTitleFromUrl(normalized) },
            streamUrl = normalized,
            resolvedStreamUrl = resolved,
            genre = genre.trim().ifBlank { "Custom Radio" },
            isFavorite = true,
            isCustom = true,
            lastPlayedAtMs = System.currentTimeMillis(),
            addedAtMs = existing?.addedAtMs ?: System.currentTimeMillis()
        )
        streamDao.upsertRadioStation(station)
        station
    }

    suspend fun toggleRadioFavorite(station: RadioStationEntity): Boolean = withContext(Dispatchers.IO) {
        val existing = streamDao.getRadioStation(station.stationKey)
        if (existing == null) {
            val saved = station.copy(isFavorite = true, addedAtMs = System.currentTimeMillis())
            streamDao.upsertRadioStation(saved)
            true
        } else {
            val next = !existing.isFavorite
            if (!next && !existing.isCustom && existing.lastPlayedAtMs <= 0L) {
                streamDao.deleteRadioStation(existing.stationKey)
            } else {
                streamDao.setRadioFavorite(existing.stationKey, next)
            }
            next
        }
    }

    suspend fun markRadioPlayed(station: RadioStationEntity): RadioStationEntity = withContext(Dispatchers.IO) {
        val resolved = station.resolvedStreamUrl ?: resolvePlaylistIfNeeded(station.streamUrl)
        val existing = streamDao.getRadioStation(station.stationKey)
        val now = System.currentTimeMillis()
        val updated = (existing ?: station).copy(
            resolvedStreamUrl = resolved,
            lastPlayedAtMs = now
        )
        streamDao.upsertRadioStation(updated)
        recordStreamHistory(
            streamUrl = updated.streamUrl,
            title = updated.name,
            subtitle = updated.genre.ifBlank { updated.country.ifBlank { "Live Radio" } },
            kind = StreamMediaKind.RADIO,
            artworkUrl = updated.artworkUrl
        )
        updated
    }

    suspend fun deleteRadioStation(stationKey: String) = withContext(Dispatchers.IO) {
        streamDao.deleteRadioStation(stationKey)
    }

    suspend fun recordStreamHistory(
        streamUrl: String,
        title: String,
        subtitle: String = "Stream URL",
        kind: StreamMediaKind = StreamMediaKind.AUDIO,
        artworkUrl: String? = null,
        feedUrl: String? = null,
        episodeKey: String? = null
    ) = withContext(Dispatchers.IO) {
        val existing = streamDao.getStreamHistory(streamUrl)
        val updated = if (existing != null) {
            existing.copy(
                title = title.ifBlank { existing.title },
                subtitle = subtitle.ifBlank { existing.subtitle },
                kind = kind.name,
                artworkUrl = artworkUrl ?: existing.artworkUrl,
                feedUrl = feedUrl ?: existing.feedUrl,
                episodeKey = episodeKey ?: existing.episodeKey,
                lastPlayedAtMs = System.currentTimeMillis()
            )
        } else {
            StreamHistoryEntity(
                streamUrl = streamUrl,
                title = title.ifBlank { deriveTitleFromUrl(streamUrl) },
                subtitle = subtitle,
                kind = kind.name,
                artworkUrl = artworkUrl,
                feedUrl = feedUrl,
                episodeKey = episodeKey,
                lastPlayedAtMs = System.currentTimeMillis()
            )
        }
        streamDao.upsertStreamHistory(updated)
    }

    suspend fun deleteStreamHistory(streamUrl: String) = withContext(Dispatchers.IO) {
        cancelDownload(streamUrl)
        val existing = streamDao.getStreamHistory(streamUrl)
        existing?.localFilePath?.let { path -> runCatching { File(path).delete() } }
        streamDao.deleteStreamHistory(streamUrl)
    }

    suspend fun toggleStreamPinned(streamUrl: String) = withContext(Dispatchers.IO) {
        val existing = streamDao.getStreamHistory(streamUrl) ?: return@withContext
        streamDao.setStreamPinned(streamUrl, !existing.isPinned)
    }

    fun startEpisodeDownload(episode: PodcastEpisodeEntity, podcastTitle: String = "") {
        val key = episode.episodeKey
        if (activeDownloadJobs[key]?.isActive == true) return
        val job = downloadScope.launch {
            streamDao.updateEpisodeDownloadState(
                episodeKey = key,
                status = StreamDownloadStatus.DOWNLOADING.name,
                localFilePath = episode.localFilePath,
                downloadedBytes = 0L,
                downloadedAtMs = 0L
            )
            _downloadProgress.update {
                it + (key to StreamDownloadProgress(key, episode.title, 0L, episode.fileSizeBytes, StreamDownloadStatus.DOWNLOADING))
            }
            val ext = inferAudioExtension(episode.audioUrl, episode.mimeType)
            val safeName = "ep_${abs(key.hashCode())}_${System.currentTimeMillis()}.$ext"
            val destFile = File(episodeDownloadsDir, safeName)
            val tmpFile = File(episodeDownloadsDir, "$safeName.part")
            val result = downloadUrlToFile(
                itemKey = key,
                title = episode.title,
                url = episode.audioUrl,
                destFile = destFile,
                tmpFile = tmpFile,
                fallbackTotal = episode.fileSizeBytes
            )
            result.onSuccess { sizeBytes ->
                streamDao.updateEpisodeDownloadState(
                    episodeKey = key,
                    status = StreamDownloadStatus.DOWNLOADED.name,
                    localFilePath = destFile.absolutePath,
                    downloadedBytes = sizeBytes,
                    downloadedAtMs = System.currentTimeMillis()
                )
                streamDao.setEpisodeAutoDownloadQueued(key, false, 0L)
                _downloadProgress.update { it - key }
            }.onFailure { err ->
                runCatching { tmpFile.delete() }
                runCatching { destFile.delete() }
                val isCancelled = err is kotlinx.coroutines.CancellationException
                streamDao.updateEpisodeDownloadState(
                    episodeKey = key,
                    status = if (isCancelled) StreamDownloadStatus.NONE.name else StreamDownloadStatus.FAILED.name,
                    localFilePath = null,
                    downloadedBytes = 0L,
                    downloadedAtMs = 0L
                )
                if (isCancelled) {
                    _downloadProgress.update { it - key }
                } else {
                    _downloadProgress.update {
                        it + (key to StreamDownloadProgress(
                            itemKey = key,
                            title = episode.title,
                            bytesDownloaded = 0L,
                            totalBytes = episode.fileSizeBytes,
                            status = StreamDownloadStatus.FAILED,
                            errorMessage = err.localizedMessage ?: "Download failed"
                        ))
                    }
                }
            }
            activeDownloadJobs.remove(key)
        }
        activeDownloadJobs[key] = job
    }

    fun startStreamUrlDownload(rawUrl: String, title: String? = null) {
        val normalized = RssFeedParser.normalizeUrl(rawUrl)
        if (normalized.isBlank() || activeDownloadJobs[normalized]?.isActive == true) return
        val displayTitle = title?.takeIf { it.isNotBlank() } ?: deriveTitleFromUrl(normalized)
        val job = downloadScope.launch {
            val existing = streamDao.getStreamHistory(normalized)
            val base = existing ?: StreamHistoryEntity(
                streamUrl = normalized,
                title = displayTitle,
                subtitle = "Offline Stream",
                kind = StreamMediaKind.AUDIO.name
            )
            streamDao.upsertStreamHistory(base.copy(downloadStatus = StreamDownloadStatus.DOWNLOADING.name))
            _downloadProgress.update {
                it + (normalized to StreamDownloadProgress(normalized, displayTitle, 0L, 0L, StreamDownloadStatus.DOWNLOADING))
            }
            val resolvedUrl = resolvePlaylistIfNeeded(normalized)
            val ext = inferAudioExtension(resolvedUrl, null)
            val safeName = "url_${abs(normalized.hashCode())}_${System.currentTimeMillis()}.$ext"
            val destFile = File(audioDownloadsDir, safeName)
            val tmpFile = File(audioDownloadsDir, "$safeName.part")
            val result = downloadUrlToFile(
                itemKey = normalized,
                title = displayTitle,
                url = resolvedUrl,
                destFile = destFile,
                tmpFile = tmpFile,
                fallbackTotal = 0L
            )
            result.onSuccess { sizeBytes ->
                streamDao.updateStreamDownloadState(
                    streamUrl = normalized,
                    status = StreamDownloadStatus.DOWNLOADED.name,
                    localFilePath = destFile.absolutePath,
                    downloadedBytes = sizeBytes,
                    totalBytes = sizeBytes
                )
                _downloadProgress.update { it - normalized }
            }.onFailure { err ->
                runCatching { tmpFile.delete() }
                runCatching { destFile.delete() }
                val isCancelled = err is kotlinx.coroutines.CancellationException
                streamDao.updateStreamDownloadState(
                    streamUrl = normalized,
                    status = if (isCancelled) StreamDownloadStatus.NONE.name else StreamDownloadStatus.FAILED.name,
                    localFilePath = null,
                    downloadedBytes = 0L,
                    totalBytes = 0L
                )
                if (isCancelled) {
                    _downloadProgress.update { it - normalized }
                } else {
                    _downloadProgress.update {
                        it + (normalized to StreamDownloadProgress(
                            itemKey = normalized,
                            title = displayTitle,
                            bytesDownloaded = 0L,
                            totalBytes = 0L,
                            status = StreamDownloadStatus.FAILED,
                            errorMessage = err.localizedMessage ?: "Download failed"
                        ))
                    }
                }
            }
            activeDownloadJobs.remove(normalized)
        }
        activeDownloadJobs[normalized] = job
    }

    fun cancelDownload(itemKey: String) {
        activeDownloadJobs.remove(itemKey)?.cancel()
        _downloadProgress.update { it - itemKey }
    }

    suspend fun deleteEpisodeDownload(episodeKey: String) = withContext(Dispatchers.IO) {
        cancelDownload(episodeKey)
        val ep = streamDao.getEpisode(episodeKey) ?: return@withContext
        ep.localFilePath?.let { path -> runCatching { File(path).delete() } }
        streamDao.updateEpisodeDownloadState(
            episodeKey = episodeKey,
            status = StreamDownloadStatus.NONE.name,
            localFilePath = null,
            downloadedBytes = 0L,
            downloadedAtMs = 0L
        )
    }

    suspend fun deleteStreamDownload(streamUrl: String) = withContext(Dispatchers.IO) {
        cancelDownload(streamUrl)
        val entry = streamDao.getStreamHistory(streamUrl) ?: return@withContext
        entry.localFilePath?.let { path -> runCatching { File(path).delete() } }
        streamDao.updateStreamDownloadState(
            streamUrl = streamUrl,
            status = StreamDownloadStatus.NONE.name,
            localFilePath = null,
            downloadedBytes = 0L,
            totalBytes = 0L
        )
    }

    suspend fun clearAllOfflineDownloads() = withContext(Dispatchers.IO) {
        activeDownloadJobs.values.forEach { it.cancel() }
        activeDownloadJobs.clear()
        _downloadProgress.value = emptyMap()
        streamDao.getDownloadedEpisodesOnce().forEach { ep ->
            ep.localFilePath?.let { path -> runCatching { File(path).delete() } }
            streamDao.updateEpisodeDownloadState(ep.episodeKey, StreamDownloadStatus.NONE.name, null, 0L, 0L)
        }
        streamDao.getDownloadedStreamsOnce().forEach { s ->
            s.localFilePath?.let { path -> runCatching { File(path).delete() } }
            streamDao.updateStreamDownloadState(s.streamUrl, StreamDownloadStatus.NONE.name, null, 0L, 0L)
        }
        downloadsRootDir.walkBottomUp().forEach { file ->
            if (file.isFile) runCatching { file.delete() }
        }
    }

    private suspend fun downloadUrlToFile(
        itemKey: String,
        title: String,
        url: String,
        destFile: File,
        tmpFile: File,
        fallbackTotal: Long
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()
            okHttpClientProvider().newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Download failed (HTTP ${resp.code})")
                val body = resp.body ?: error("Empty response body")
                val total = body.contentLength().takeIf { it > 0L } ?: fallbackTotal
                var downloaded = 0L
                var lastEmitAt = 0L
                body.byteStream().use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            kotlinx.coroutines.currentCoroutineContext()[Job]?.let { job ->
                                if (!job.isActive) throw kotlinx.coroutines.CancellationException("Download cancelled")
                            }
                            val read = input.read(buf)
                            if (read < 0) break
                            output.write(buf, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmitAt >= 180L) {
                                lastEmitAt = now
                                _downloadProgress.update {
                                    it + (itemKey to StreamDownloadProgress(itemKey, title, downloaded, total, StreamDownloadStatus.DOWNLOADING))
                                }
                            }
                        }
                        output.flush()
                    }
                }
                if (destFile.exists()) destFile.delete()
                if (!tmpFile.renameTo(destFile)) {
                    tmpFile.copyTo(destFile, overwrite = true)
                    tmpFile.delete()
                }
                downloaded
            }
        }
    }

    private suspend fun resolvePlaylistIfNeeded(url: String): String = withContext(Dispatchers.IO) {
        val lower = url.lowercase(Locale.US).substringBefore('?')
        if (!lower.endsWith(".m3u") && !lower.endsWith(".m3u8") && !lower.endsWith(".pls")) {
            return@withContext url
        }
        runCatching {
            val req = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
            okHttpClientProvider().newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use url
                val text = resp.body?.string().orEmpty()
                RssFeedParser.parsePlaylistStreamUrls(text, resp.request.url.toString()).firstOrNull() ?: url
            }
        }.getOrDefault(url)
    }

    fun episodeToTrackEntity(episode: PodcastEpisodeEntity, podcast: PodcastEntity? = null): TrackEntity =
        episodeToTransientTrack(episode, podcast)

    fun radioToTrackEntity(station: RadioStationEntity): TrackEntity =
        radioToTransientTrack(station)

    fun streamHistoryToTrackEntity(item: StreamHistoryEntity): TrackEntity =
        streamHistoryToTransientTrack(item)

    companion object {
        private const val USER_AGENT = "CadenceAudioPlayer/1.0 (Android; Media3)"

        private val RADIO_BROWSER_HOSTS = listOf(
            "https://de1.api.radio-browser.info",
            "https://fi1.api.radio-browser.info",
            "https://nl1.api.radio-browser.info"
        )

        fun episodeToTransientTrack(
            episode: PodcastEpisodeEntity,
            podcast: PodcastEntity? = null,
            podcastTitleFallback: String = ""
        ): TrackEntity {
            val offlineFile = episode.localFilePath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
            val effectiveUri = if (offlineFile != null) Uri.fromFile(offlineFile).toString() else episode.audioUrl
            val ext = inferAudioExtension(effectiveUri, episode.mimeType).uppercase(Locale.US)
            val tags = buildString {
                append(STREAM_KIND_TAG_PREFIX).append(StreamMediaKind.PODCAST_EPISODE.name)
                append("|").append(STREAM_KEY_TAG_PREFIX).append(episode.episodeKey)
                append("|").append(STREAM_FEED_TAG_PREFIX).append(episode.feedUrl)
            }
            val showArtist = podcast?.title?.takeIf { it.isNotBlank() }
                ?: podcastTitleFallback.takeIf { it.isNotBlank() }
                ?: podcast?.author?.ifBlank { "Podcast" }
                ?: "Podcast"
            return TrackEntity(
                id = transientTrackIdForKey(episode.episodeKey),
                contentUri = effectiveUri,
                filePath = offlineFile?.absolutePath.orEmpty(),
                fileName = episode.title,
                title = episode.title,
                artist = showArtist,
                album = podcast?.author?.takeIf { it.isNotBlank() } ?: if (offlineFile != null) "Offline Podcast" else "Podcast Stream",
                genre = podcast?.category?.ifBlank { "Podcast" } ?: "Podcast",
                durationMs = episode.durationMs,
                fileSizeBytes = offlineFile?.length() ?: episode.fileSizeBytes,
                format = if (offlineFile != null) "$ext (Offline)" else ext.ifBlank { "PODCAST" },
                codec = ext.ifBlank { "STREAM" },
                artworkUri = episode.artworkUrl ?: podcast?.artworkUrl,
                lastResumePosMs = episode.resumePositionMs,
                isFavorite = episode.isLiked,
                customTags = tags
            )
        }

        fun radioToTransientTrack(station: RadioStationEntity): TrackEntity {
            val playUrl = station.resolvedStreamUrl?.takeIf { it.isNotBlank() } ?: station.streamUrl
            val metaParts = listOf(
                station.country,
                station.genre,
                station.codec,
                if (station.bitrateKbps > 0) "${station.bitrateKbps} kbps" else ""
            ).filter { it.isNotBlank() }
            val tags = "${STREAM_KIND_TAG_PREFIX}${StreamMediaKind.RADIO.name}|${STREAM_KEY_TAG_PREFIX}${station.stationKey}"
            return TrackEntity(
                id = transientTrackIdForKey(station.stationKey),
                contentUri = playUrl,
                fileName = station.name,
                title = station.name,
                artist = metaParts.joinToString(" • ").ifBlank { "Internet Radio" },
                album = "Live Radio",
                genre = station.genre.ifBlank { "Radio" },
                durationMs = 0L,
                format = station.codec.ifBlank { "LIVE" },
                codec = station.codec.ifBlank { "STREAM" },
                bitrateKbps = station.bitrateKbps,
                artworkUri = station.artworkUrl,
                isFavorite = station.isFavorite,
                customTags = tags
            )
        }

        fun streamHistoryToTransientTrack(item: StreamHistoryEntity): TrackEntity {
            val offlineFile = item.localFilePath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
            val uri = if (offlineFile != null) Uri.fromFile(offlineFile).toString() else item.streamUrl
            val ext = inferAudioExtension(uri, null).uppercase(Locale.US)
            val tags = "${STREAM_KIND_TAG_PREFIX}${item.kind}|${STREAM_KEY_TAG_PREFIX}${item.streamUrl}"
            return TrackEntity(
                id = transientTrackIdForKey(item.streamUrl),
                contentUri = uri,
                filePath = offlineFile?.absolutePath.orEmpty(),
                fileName = item.title,
                title = item.title,
                artist = item.subtitle.ifBlank { if (offlineFile != null) "Offline Stream" else "Web Stream" },
                album = if (offlineFile != null) "Offline Downloads" else "Stream URL",
                durationMs = 0L,
                fileSizeBytes = offlineFile?.length() ?: item.totalBytes,
                format = if (offlineFile != null) "$ext (Offline)" else ext.ifBlank { "STREAM" },
                codec = ext.ifBlank { "STREAM" },
                artworkUri = item.artworkUrl,
                customTags = tags
            )
        }

        fun parseItunesSearchJson(bodyStr: String): List<DiscoveredPodcast> {
            val json = JSONObject(bodyStr)
            val arr = json.optJSONArray("results") ?: JSONArray()
            val items = mutableListOf<DiscoveredPodcast>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val feedUrl = obj.optString("feedUrl").trim()
                if (feedUrl.isBlank()) continue
                val art = obj.optString("artworkUrl600").ifBlank {
                    obj.optString("artworkUrl100").ifBlank { obj.optString("artworkUrl60") }
                }.takeIf { it.isNotBlank() }
                items += DiscoveredPodcast(
                    collectionId = obj.optLong("collectionId", i.toLong()),
                    title = obj.optString("collectionName").ifBlank { obj.optString("trackName") }.ifBlank { "Podcast" },
                    author = obj.optString("artistName").ifBlank { "Podcast" },
                    feedUrl = feedUrl,
                    artworkUrl = art,
                    genre = obj.optString("primaryGenreName").ifBlank { "Podcast" },
                    episodeCount = obj.optInt("trackCount", 0)
                )
            }
            return items
        }

        fun parseRadioBrowserTagsJson(raw: String): List<RadioCategoryTag> {
            val arr = JSONArray(raw)
            val tags = mutableListOf<RadioCategoryTag>()
            val seen = hashSetOf<String>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim()
                val count = obj.optInt("stationcount", 0)
                if (name.length < 2 || count < 10) continue
                val norm = name.lowercase(Locale.US)
                if (seen.add(norm)) {
                    tags += RadioCategoryTag(
                        name = name.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() },
                        stationCount = count
                    )
                }
            }
            return tags
        }

        fun parseRadioBrowserArray(arr: JSONArray): List<RadioStationEntity> {
            val list = mutableListOf<RadioStationEntity>()
            val seenUrls = hashSetOf<String>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val resolved = obj.optString("url_resolved").trim().ifBlank { obj.optString("url").trim() }
                if (resolved.isBlank() || !seenUrls.add(resolved)) continue
                val uuid = obj.optString("stationuuid").trim().ifBlank { "radio_${abs(resolved.hashCode())}" }
                val tags = obj.optString("tags")
                    .split(',')
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .take(3)
                    .joinToString(", ")
                list += RadioStationEntity(
                    stationKey = uuid,
                    name = obj.optString("name").trim().ifBlank { "Live Radio" },
                    streamUrl = resolved,
                    resolvedStreamUrl = resolved,
                    genre = tags,
                    country = obj.optString("countrycode").ifBlank { obj.optString("country") }.trim(),
                    language = obj.optString("language").trim(),
                    codec = obj.optString("codec").trim().uppercase(Locale.US),
                    bitrateKbps = obj.optInt("bitrate", 0).coerceAtLeast(0),
                    artworkUrl = obj.optString("favicon").trim().takeIf { it.startsWith("http", ignoreCase = true) },
                    homepageUrl = obj.optString("homepage").trim().takeIf { it.startsWith("http", ignoreCase = true) },
                    isFavorite = false,
                    isCustom = false
                )
            }
            return list
        }

        fun transientTrackIdForKey(key: String): Long {
            val h = abs(key.hashCode().toLong())
            return -10_000L - (h % 900_000_000L)
        }

        fun extractStreamTag(customTags: String, prefix: String): String? {
            return customTags.split('|')
                .firstOrNull { it.startsWith(prefix) }
                ?.removePrefix(prefix)
                ?.takeIf { it.isNotBlank() }
        }

        fun deriveTitleFromUrl(url: String): String {
            val clean = url.substringBefore('?').substringBefore('#').trimEnd('/')
            val last = clean.substringAfterLast('/').substringBeforeLast('.')
            return last
                .replace('-', ' ')
                .replace('_', ' ')
                .trim()
                .ifBlank { url.removePrefix("https://").removePrefix("http://").substringBefore('/') }
                .ifBlank { "Audio Stream" }
        }

        fun inferAudioExtension(url: String, mimeType: String?): String {
            val pathExt = url.substringBefore('?').substringAfterLast('.', "").lowercase(Locale.US)
            if (pathExt in setOf("mp3", "m4a", "aac", "ogg", "opus", "flac", "wav", "mp4")) {
                return if (pathExt == "mp4") "m4a" else pathExt
            }
            val lowerMime = mimeType?.lowercase(Locale.US).orEmpty()
            return when {
                "mpeg" in lowerMime || "mp3" in lowerMime -> "mp3"
                "mp4" in lowerMime || "aac" in lowerMime || "m4a" in lowerMime -> "m4a"
                "opus" in lowerMime -> "opus"
                "ogg" in lowerMime -> "ogg"
                "flac" in lowerMime -> "flac"
                "wav" in lowerMime -> "wav"
                else -> "mp3"
            }
        }
    }
}
