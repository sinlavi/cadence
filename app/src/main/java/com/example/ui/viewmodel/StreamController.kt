package com.example.ui.viewmodel

import android.app.Application
import com.example.data.db.PodcastEntity
import com.example.data.db.PodcastEpisodeEntity
import com.example.data.db.RadioStationEntity
import com.example.data.db.STREAM_FEED_TAG_PREFIX
import com.example.data.db.STREAM_KEY_TAG_PREFIX
import com.example.data.db.STREAM_KIND_TAG_PREFIX
import com.example.data.db.StreamDownloadStatus
import com.example.data.db.StreamHistoryEntity
import com.example.data.db.StreamMediaKind
import com.example.data.db.TrackEntity
import com.example.data.preferences.AppSettingsSnapshot
import com.example.data.stream.DiscoveredPodcast
import com.example.data.stream.ITUNES_PODCAST_GENRES
import com.example.data.stream.RadioCategoryTag
import com.example.data.stream.RssFeedParser
import com.example.data.stream.StreamBackgroundPolicyStatus
import com.example.data.stream.StreamBackgroundScheduler
import com.example.data.stream.StreamDownloadProgress
import com.example.data.stream.StreamRepository
import com.example.data.stream.UrlResolveOutcome
import com.example.player.PlaybackProgressState
import com.example.player.PlaybackUiState
import com.example.player.PlayerConnection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class StreamUrlActionMode {
    AUTO,
    PLAY_AUDIO,
    ADD_PODCAST,
    SAVE_RADIO,
    DOWNLOAD_OFFLINE
}

class StreamController(
    private val application: Application,
    private val scope: CoroutineScope,
    val repository: StreamRepository,
    private val scheduler: StreamBackgroundScheduler,
    private val settingsFlow: StateFlow<AppSettingsSnapshot>,
    private val playerConnection: PlayerConnection,
    private val showMessage: (String) -> Unit
) {
    val subscribedPodcasts: StateFlow<List<PodcastEntity>> = repository.observeSubscribedPodcasts()
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentEpisodes: StateFlow<List<PodcastEpisodeEntity>> = repository.observeRecentSubscribedEpisodes(100)
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val likedEpisodes: StateFlow<List<PodcastEpisodeEntity>> = repository.observeLikedEpisodes()
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val queuedAutoDownloads: StateFlow<List<PodcastEpisodeEntity>> = repository.observeQueuedAutoDownloadEpisodes()
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadedEpisodes: StateFlow<List<PodcastEpisodeEntity>> = repository.observeDownloadedEpisodes()
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedRadioStations: StateFlow<List<RadioStationEntity>> = repository.observeSavedRadioStations()
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val streamHistory: StateFlow<List<StreamHistoryEntity>> = repository.observeStreamHistory(80)
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadedStreams: StateFlow<List<StreamHistoryEntity>> = repository.observeDownloadedStreams()
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadProgress: StateFlow<Map<String, StreamDownloadProgress>> = repository.downloadProgress

    private val _backgroundPolicyStatus = MutableStateFlow(scheduler.evaluatePolicy(settingsFlow.value))
    val backgroundPolicyStatus: StateFlow<StreamBackgroundPolicyStatus> = _backgroundPolicyStatus.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _isUrlInput = MutableStateFlow(false)
    val isUrlInput: StateFlow<Boolean> = _isUrlInput.asStateFlow()

    private val _isSearchingOnline = MutableStateFlow(false)
    val isSearchingOnline: StateFlow<Boolean> = _isSearchingOnline.asStateFlow()

    private val _isResolvingUrl = MutableStateFlow(false)
    val isResolvingUrl: StateFlow<Boolean> = _isResolvingUrl.asStateFlow()

    private val _isRefreshingPodcasts = MutableStateFlow(false)
    val isRefreshingPodcasts: StateFlow<Boolean> = _isRefreshingPodcasts.asStateFlow()

    private val _isLoadingDiscover = MutableStateFlow(false)
    val isLoadingDiscover: StateFlow<Boolean> = _isLoadingDiscover.asStateFlow()

    private val _streamError = MutableStateFlow<String?>(null)
    val streamError: StateFlow<String?> = _streamError.asStateFlow()

    private val _discoverPodcasts = MutableStateFlow<List<DiscoveredPodcast>>(emptyList())
    val discoverPodcasts: StateFlow<List<DiscoveredPodcast>> = _discoverPodcasts.asStateFlow()

    private val _podcastSearchResults = MutableStateFlow<List<DiscoveredPodcast>>(emptyList())
    val podcastSearchResults: StateFlow<List<DiscoveredPodcast>> = _podcastSearchResults.asStateFlow()

    private val _selectedPodcastGenreId = MutableStateFlow<Int?>(null)
    val selectedPodcastGenreId: StateFlow<Int?> = _selectedPodcastGenreId.asStateFlow()

    private val _discoverRadioStations = MutableStateFlow<List<RadioStationEntity>>(emptyList())
    val discoverRadioStations: StateFlow<List<RadioStationEntity>> = _discoverRadioStations.asStateFlow()

    private val _radioSearchResults = MutableStateFlow<List<RadioStationEntity>>(emptyList())
    val radioSearchResults: StateFlow<List<RadioStationEntity>> = _radioSearchResults.asStateFlow()

    private val _radioCategories = MutableStateFlow<List<RadioCategoryTag>>(DEFAULT_RADIO_TAGS)
    val radioCategories: StateFlow<List<RadioCategoryTag>> = _radioCategories.asStateFlow()

    private val _selectedRadioTag = MutableStateFlow("Top")
    val selectedRadioTag: StateFlow<String> = _selectedRadioTag.asStateFlow()

    private val _selectedRadioOrder = MutableStateFlow("clickcount")
    val selectedRadioOrder: StateFlow<String> = _selectedRadioOrder.asStateFlow()

    private val _pendingPodcastNavigation = MutableStateFlow<String?>(null)
    val pendingPodcastNavigation: StateFlow<String?> = _pendingPodcastNavigation.asStateFlow()

    private var searchDebounceJob: Job? = null
    private var discoveryInitialized = false
    private var lastCheckpointEpisodeKey: String? = null
    private var lastCheckpointPosMs: Long = 0L
    private var lastCheckpointSavedAtMs: Long = 0L

    init {
        observePodcastEpisodeCheckpointing()
        scope.launch {
            settingsFlow.collect { snapshot ->
                _backgroundPolicyStatus.value = scheduler.evaluatePolicy(snapshot)
            }
        }
    }

    fun refreshPolicyStatus() {
        _backgroundPolicyStatus.value = scheduler.evaluatePolicy(settingsFlow.value)
    }

    private fun observePodcastEpisodeCheckpointing() {
        var lastEpisodeKey: String? = null
        var lastKnownPosMs = 0L
        var lastKnownDurMs = 0L
        var cachedSkipFeed: String? = null
        var cachedSkipOutroSec = 0
        var outroSkippedEpisodeKey: String? = null

        scope.launch {
            playerConnection.uiState
                .distinctUntilChanged { a, b ->
                    a.currentTrack?.id == b.currentTrack?.id && a.isPlaying == b.isPlaying
                }
                .collect { ui: PlaybackUiState ->
                    val track = ui.currentTrack
                    val kind = track?.customTags?.let { StreamRepository.extractStreamTag(it, STREAM_KIND_TAG_PREFIX) }
                    val epKey = if (kind == StreamMediaKind.PODCAST_EPISODE.name) {
                        track.customTags.let { StreamRepository.extractStreamTag(it, STREAM_KEY_TAG_PREFIX) }
                    } else null
                    val epFeed = if (kind == StreamMediaKind.PODCAST_EPISODE.name) {
                        track.customTags.let { StreamRepository.extractStreamTag(it, STREAM_FEED_TAG_PREFIX) }
                    } else null

                    if (epFeed != null && epFeed != cachedSkipFeed) {
                        cachedSkipFeed = epFeed
                        cachedSkipOutroSec = withContext(Dispatchers.IO) {
                            repository.getPodcast(epFeed)?.skipOutroSec ?: 0
                        }
                    } else if (epFeed == null) {
                        cachedSkipFeed = null
                        cachedSkipOutroSec = 0
                    }

                    val settings = settingsFlow.value
                    if (lastEpisodeKey != null && lastEpisodeKey != epKey && lastKnownPosMs > 1_500L) {
                        val prevKey = lastEpisodeKey!!
                        val prevPos = lastKnownPosMs
                        val prevDur = lastKnownDurMs
                        outroSkippedEpisodeKey = null
                        scope.launch(Dispatchers.IO) {
                            val marked = repository.updateEpisodeProgress(
                                prevKey,
                                prevPos,
                                prevDur,
                                settings.podcastMarkPlayedAtPercent
                            )
                            if (marked && epFeed != null) {
                                repository.cleanupDownloadsAfterPlayback(
                                    epFeed,
                                    settings.podcastMaxDownloadedPerShow,
                                    settings.podcastDeleteAfterPlayed
                                )
                            }
                        }
                    }
                    if (!ui.isPlaying && epKey != null && lastKnownPosMs > 1_500L) {
                        val curPos = playerConnection.progressState.value.positionMs.takeIf { it > 0L } ?: lastKnownPosMs
                        val curDur = playerConnection.progressState.value.durationMs.takeIf { it > 0L } ?: lastKnownDurMs
                        scope.launch(Dispatchers.IO) {
                            val marked = repository.updateEpisodeProgress(
                                epKey,
                                curPos,
                                curDur,
                                settings.podcastMarkPlayedAtPercent
                            )
                            if (marked && epFeed != null) {
                                repository.cleanupDownloadsAfterPlayback(
                                    epFeed,
                                    settings.podcastMaxDownloadedPerShow,
                                    settings.podcastDeleteAfterPlayed
                                )
                            }
                        }
                    }
                    lastEpisodeKey = epKey
                }
        }

        scope.launch {
            playerConnection.progressState.collect { prog: PlaybackProgressState ->
                val track = playerConnection.uiState.value.currentTrack ?: return@collect
                val kind = StreamRepository.extractStreamTag(track.customTags, STREAM_KIND_TAG_PREFIX)
                if (kind != StreamMediaKind.PODCAST_EPISODE.name) return@collect
                val epKey = StreamRepository.extractStreamTag(track.customTags, STREAM_KEY_TAG_PREFIX) ?: return@collect
                val epFeed = StreamRepository.extractStreamTag(track.customTags, STREAM_FEED_TAG_PREFIX)

                lastKnownPosMs = prog.positionMs
                lastKnownDurMs = prog.durationMs

                val isPlayingNow = playerConnection.uiState.value.isPlaying
                val outroThresholdMs = cachedSkipOutroSec * 1000L
                if (isPlayingNow &&
                    cachedSkipOutroSec > 0 &&
                    outroSkippedEpisodeKey != epKey &&
                    prog.durationMs > outroThresholdMs + 15_000L &&
                    prog.positionMs >= prog.durationMs - outroThresholdMs
                ) {
                    outroSkippedEpisodeKey = epKey
                    val settings = settingsFlow.value
                    scope.launch(Dispatchers.IO) {
                        val marked = repository.updateEpisodeProgress(
                            epKey,
                            prog.durationMs,
                            prog.durationMs,
                            settings.podcastMarkPlayedAtPercent
                        )
                        if (marked && epFeed != null) {
                            repository.cleanupDownloadsAfterPlayback(
                                epFeed,
                                settings.podcastMaxDownloadedPerShow,
                                settings.podcastDeleteAfterPlayed
                            )
                        }
                    }
                    val queueSize = playerConnection.uiState.value.queueSize
                    val curIdx = playerConnection.uiState.value.currentMediaIndex
                    if (curIdx >= 0 && curIdx + 1 < queueSize) {
                        playerConnection.next()
                        showMessage("Skipped outro (${cachedSkipOutroSec}s) -> Next episode")
                    } else {
                        playerConnection.seekTo(prog.durationMs)
                        showMessage("Skipped outro (${cachedSkipOutroSec}s)")
                    }
                    return@collect
                }

                val now = System.currentTimeMillis()
                val movedEnough = epKey != lastCheckpointEpisodeKey || kotlin.math.abs(prog.positionMs - lastCheckpointPosMs) >= 4_500L
                val timeElapsed = now - lastCheckpointSavedAtMs >= 5_000L
                if (isPlayingNow && movedEnough && timeElapsed && prog.positionMs > 1_500L) {
                    lastCheckpointEpisodeKey = epKey
                    lastCheckpointPosMs = prog.positionMs
                    lastCheckpointSavedAtMs = now
                    val settings = settingsFlow.value
                    val marked = repository.updateEpisodeProgress(
                        epKey,
                        prog.positionMs,
                        prog.durationMs,
                        settings.podcastMarkPlayedAtPercent
                    )
                    if (marked && epFeed != null) {
                        repository.cleanupDownloadsAfterPlayback(
                            epFeed,
                            settings.podcastMaxDownloadedPerShow,
                            settings.podcastDeleteAfterPlayed
                        )
                    }
                }
            }
        }
    }

    fun observePodcast(feedUrl: String): Flow<PodcastEntity?> = repository.observePodcast(feedUrl)

    fun observeEpisodes(feedUrl: String): Flow<List<PodcastEpisodeEntity>> = repository.observeEpisodesForPodcast(feedUrl)

    fun ensureDiscoveryLoaded() {
        refreshPolicyStatus()
        if (discoveryInitialized) return
        discoveryInitialized = true
        refreshDiscovery()
    }

    fun refreshDiscovery() {
        scope.launch {
            _isLoadingDiscover.value = true
            _streamError.value = null
            refreshPolicyStatus()
            val podJob = launch {
                repository.fetchItunesTopPodcasts(genreId = _selectedPodcastGenreId.value, limit = 24)
                    .onSuccess { _discoverPodcasts.value = it }
            }
            val tagsJob = launch {
                repository.fetchRadioBrowserTags(limit = 22)
                    .onSuccess { fetched ->
                        if (fetched.isNotEmpty()) {
                            _radioCategories.value = fetched
                        }
                    }
            }
            val radioTag = if (_selectedRadioTag.value.equals("Top", ignoreCase = true)) "" else _selectedRadioTag.value
            val radioJob = launch {
                repository.fetchRadioBrowserStations(
                    tag = radioTag,
                    order = _selectedRadioOrder.value,
                    limit = 30
                )
                    .onSuccess { _discoverRadioStations.value = it }
                    .onFailure {
                        if (_discoverPodcasts.value.isEmpty() && _discoverRadioStations.value.isEmpty()) {
                            _streamError.value = it.localizedMessage ?: "Unable to reach online directories."
                        }
                    }
            }
            podJob.join()
            tagsJob.join()
            radioJob.join()
            _isLoadingDiscover.value = false
        }
    }

    fun selectPodcastGenre(genreId: Int?) {
        if (_selectedPodcastGenreId.value == genreId && _discoverPodcasts.value.isNotEmpty()) return
        _selectedPodcastGenreId.value = genreId
        val genreLabel = ITUNES_PODCAST_GENRES.firstOrNull { it.genreId == genreId }?.label ?: "Podcasts"
        scope.launch {
            _isLoadingDiscover.value = true
            repository.fetchItunesTopPodcasts(genreId = genreId, limit = 24)
                .onSuccess { _discoverPodcasts.value = it }
                .onFailure { _streamError.value = it.localizedMessage ?: "Failed to load $genreLabel charts." }
            _isLoadingDiscover.value = false
        }
    }

    fun selectRadioTag(tag: String) {
        if (_selectedRadioTag.value == tag && _discoverRadioStations.value.isNotEmpty()) return
        _selectedRadioTag.value = tag
        scope.launch {
            _isLoadingDiscover.value = true
            val apiTag = if (tag.equals("Top", ignoreCase = true)) "" else tag
            repository.fetchRadioBrowserStations(
                tag = apiTag,
                order = _selectedRadioOrder.value,
                limit = 30
            )
                .onSuccess { _discoverRadioStations.value = it }
                .onFailure { _streamError.value = it.localizedMessage ?: "Failed to load $tag radio stations." }
            _isLoadingDiscover.value = false
        }
    }

    fun selectRadioOrder(order: String) {
        if (_selectedRadioOrder.value == order) return
        _selectedRadioOrder.value = order
        scope.launch {
            _isLoadingDiscover.value = true
            val apiTag = if (_selectedRadioTag.value.equals("Top", ignoreCase = true)) "" else _selectedRadioTag.value
            val currentQuery = _query.value.trim().takeIf { it.length >= 2 && !_isUrlInput.value }.orEmpty()
            repository.fetchRadioBrowserStations(
                query = currentQuery,
                tag = apiTag,
                order = order,
                limit = 30
            ).onSuccess { stations ->
                if (currentQuery.isNotBlank()) _radioSearchResults.value = stations
                else _discoverRadioStations.value = stations
            }
            _isLoadingDiscover.value = false
        }
    }

    fun updateQuery(raw: String) {
        _query.value = raw
        val isUrl = RssFeedParser.looksLikeUrl(raw)
        _isUrlInput.value = isUrl
        _streamError.value = null

        searchDebounceJob?.cancel()
        val trimmed = raw.trim()
        if (trimmed.isBlank()) {
            _podcastSearchResults.value = emptyList()
            _radioSearchResults.value = emptyList()
            _isSearchingOnline.value = false
            return
        }
        if (isUrl || trimmed.length < 2) {
            _isSearchingOnline.value = false
            return
        }
        searchDebounceJob = scope.launch {
            delay(420L)
            executeOnlineSearch(trimmed)
        }
    }

    fun submitSearchOrUrl() {
        val trimmed = _query.value.trim()
        if (trimmed.isBlank()) return
        if (RssFeedParser.looksLikeUrl(trimmed)) {
            handleUrl(trimmed, StreamUrlActionMode.AUTO)
        } else {
            searchDebounceJob?.cancel()
            scope.launch {
                executeOnlineSearch(trimmed)
            }
        }
    }

    private suspend fun executeOnlineSearch(term: String) {
        _isSearchingOnline.value = true
        _streamError.value = null
        val podResult = repository.searchItunesPodcasts(
            query = term,
            genreId = _selectedPodcastGenreId.value,
            limit = 24
        )
        val radioTag = if (_selectedRadioTag.value.equals("Top", ignoreCase = true)) "" else _selectedRadioTag.value
        val radioResult = repository.fetchRadioBrowserStations(
            query = term,
            tag = radioTag,
            order = _selectedRadioOrder.value,
            limit = 26
        )
        podResult.onSuccess { _podcastSearchResults.value = it }
        radioResult.onSuccess { _radioSearchResults.value = it }
        if (podResult.isFailure && radioResult.isFailure) {
            _streamError.value = podResult.exceptionOrNull()?.localizedMessage
                ?: radioResult.exceptionOrNull()?.localizedMessage
                ?: "Search failed."
        }
        _isSearchingOnline.value = false
    }

    fun subscribeRssFeed(rawUrl: String, enableAutoDownload: Boolean = false) {
        val normalized = RssFeedParser.normalizeUrl(rawUrl)
        if (normalized.isBlank()) {
            showMessage("Please enter a valid podcast RSS feed URL.")
            return
        }
        scope.launch {
            _isResolvingUrl.value = true
            _streamError.value = null
            repository.fetchAndSavePodcastFeed(normalized, subscribe = true)
                .onSuccess { parsed ->
                    if (enableAutoDownload) {
                        repository.updatePodcastPrefs(
                            feedUrl = parsed.podcast.feedUrl,
                            autoDownload = true,
                            customSpeed = parsed.podcast.customSpeed,
                            skipIntroSec = parsed.podcast.skipIntroSec,
                            skipOutroSec = parsed.podcast.skipOutroSec
                        )
                    }
                    _pendingPodcastNavigation.value = parsed.podcast.feedUrl
                    showMessage("Subscribed to \"${parsed.podcast.title}\" (${parsed.episodes.size} episodes).")
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "Failed to parse podcast RSS feed."
                    _streamError.value = msg
                    showMessage(msg)
                }
            _isResolvingUrl.value = false
        }
    }

    fun handleUrl(rawInput: String, mode: StreamUrlActionMode = StreamUrlActionMode.AUTO) {
        val normalized = RssFeedParser.normalizeUrl(rawInput)
        if (normalized.isBlank()) {
            showMessage("Please enter a valid stream or podcast feed URL.")
            return
        }
        scope.launch {
            _isResolvingUrl.value = true
            _streamError.value = null
            when (mode) {
                StreamUrlActionMode.ADD_PODCAST -> {
                    repository.fetchAndSavePodcastFeed(normalized, subscribe = true)
                        .onSuccess { parsed ->
                            _pendingPodcastNavigation.value = parsed.podcast.feedUrl
                            showMessage("Subscribed to \"${parsed.podcast.title}\" (${parsed.episodes.size} episodes).")
                        }
                        .onFailure { err ->
                            val msg = err.localizedMessage ?: "Failed to parse podcast RSS feed."
                            _streamError.value = msg
                            showMessage(msg)
                        }
                }
                StreamUrlActionMode.SAVE_RADIO -> {
                    val station = repository.saveCustomRadioStation(
                        name = StreamRepository.deriveTitleFromUrl(normalized),
                        streamUrl = normalized,
                        genre = "Custom Radio"
                    )
                    playRadioStation(station)
                    showMessage("Saved \"${station.name}\" to Radio.")
                }
                StreamUrlActionMode.DOWNLOAD_OFFLINE -> {
                    val outcome = repository.inspectUrl(normalized)
                    if (outcome is UrlResolveOutcome.PodcastFeed) {
                        repository.fetchAndSavePodcastFeed(normalized, subscribe = true)
                            .onSuccess { parsed ->
                                val latest = parsed.episodes.firstOrNull()
                                if (latest != null) {
                                    repository.startEpisodeDownload(latest, parsed.podcast.title)
                                    _pendingPodcastNavigation.value = parsed.podcast.feedUrl
                                    showMessage("Subscribed & downloading latest episode of \"${parsed.podcast.title}\".")
                                } else {
                                    showMessage("Subscribed to \"${parsed.podcast.title}\", no episodes found to download.")
                                }
                            }
                            .onFailure { showMessage(it.localizedMessage ?: "Failed to load feed.") }
                    } else {
                        val urlToPull = (outcome as? UrlResolveOutcome.AudioStream)?.resolvedUrl ?: normalized
                        val title = (outcome as? UrlResolveOutcome.AudioStream)?.suggestedTitle
                            ?: StreamRepository.deriveTitleFromUrl(normalized)
                        repository.startStreamUrlDownload(urlToPull, title)
                        showMessage("Downloading \"$title\" for offline playback…")
                    }
                }
                StreamUrlActionMode.PLAY_AUDIO -> {
                    val resolved = when (val outcome = repository.inspectUrl(normalized)) {
                        is UrlResolveOutcome.AudioStream -> outcome.resolvedUrl to outcome.suggestedTitle
                        is UrlResolveOutcome.PodcastFeed -> {
                            val firstEp = outcome.parsed.episodes.firstOrNull()
                            if (firstEp != null) {
                                repository.fetchAndSavePodcastFeed(normalized, subscribe = false)
                                val track = repository.episodeToTrackEntity(firstEp, outcome.parsed.podcast)
                                playerConnection.playTracks(listOf(track), 0)
                                showMessage("Playing latest episode: \"${firstEp.title}\"")
                                _isResolvingUrl.value = false
                                return@launch
                            } else {
                                normalized to StreamRepository.deriveTitleFromUrl(normalized)
                            }
                        }
                        is UrlResolveOutcome.Error -> normalized to StreamRepository.deriveTitleFromUrl(normalized)
                    }
                    playDirectAudioUrl(resolved.first, resolved.second)
                }
                StreamUrlActionMode.AUTO -> {
                    when (val outcome = repository.inspectUrl(normalized)) {
                        is UrlResolveOutcome.PodcastFeed -> {
                            repository.fetchAndSavePodcastFeed(outcome.parsed.podcast.feedUrl, subscribe = true)
                                .onSuccess { parsed ->
                                    _pendingPodcastNavigation.value = parsed.podcast.feedUrl
                                    showMessage("Loaded podcast \"${parsed.podcast.title}\" (${parsed.episodes.size} episodes).")
                                }
                                .onFailure { err ->
                                    val msg = err.localizedMessage ?: "Failed to save podcast feed."
                                    _streamError.value = msg
                                    showMessage(msg)
                                }
                        }
                        is UrlResolveOutcome.AudioStream -> {
                            playDirectAudioUrl(
                                streamUrl = outcome.resolvedUrl,
                                title = outcome.suggestedTitle,
                                subtitle = if (outcome.isRadioPlaylist) "Live Radio Playlist" else "Direct Stream URL",
                                kind = if (outcome.isRadioPlaylist) StreamMediaKind.RADIO else StreamMediaKind.AUDIO
                            )
                        }
                        is UrlResolveOutcome.Error -> {
                            _streamError.value = outcome.message
                            showMessage(outcome.message)
                        }
                    }
                }
            }
            _isResolvingUrl.value = false
        }
    }

    private suspend fun playDirectAudioUrl(
        streamUrl: String,
        title: String,
        subtitle: String = "Direct Stream URL",
        kind: StreamMediaKind = StreamMediaKind.AUDIO
    ) {
        repository.recordStreamHistory(
            streamUrl = streamUrl,
            title = title,
            subtitle = subtitle,
            kind = kind
        )
        val entry = StreamHistoryEntity(
            streamUrl = streamUrl,
            title = title,
            subtitle = subtitle,
            kind = kind.name
        )
        val track = repository.streamHistoryToTrackEntity(entry)
        playerConnection.playTracks(listOf(track), 0)
        showMessage("Streaming \"$title\"")
    }

    fun consumePendingPodcastNavigation() {
        _pendingPodcastNavigation.value = null
    }

    fun openPodcastAndRefresh(
        feedUrl: String,
        fallbackArtworkUrl: String? = null,
        subscribeIfMissing: Boolean = false
    ) {
        scope.launch {
            val existing = repository.getPodcast(feedUrl)
            if (existing == null || System.currentTimeMillis() - existing.lastRefreshedAtMs > 15 * 60_000L) {
                repository.fetchAndSavePodcastFeed(
                    feedUrl = feedUrl,
                    subscribe = existing?.isSubscribed ?: subscribeIfMissing,
                    fallbackArtworkUrl = fallbackArtworkUrl
                ).onFailure {
                    if (existing == null) {
                        showMessage(it.localizedMessage ?: "Could not load podcast feed.")
                    }
                }
            }
        }
    }

    fun subscribeDiscoveredPodcast(item: DiscoveredPodcast) {
        scope.launch {
            _isResolvingUrl.value = true
            val existing = repository.getPodcast(item.feedUrl)
            if (existing?.isSubscribed == true) {
                repository.setPodcastSubscribed(item.feedUrl, false)
                showMessage("Unsubscribed from \"${item.title}\".")
            } else {
                repository.fetchAndSavePodcastFeed(
                    feedUrl = item.feedUrl,
                    subscribe = true,
                    fallbackArtworkUrl = item.artworkUrl
                ).onSuccess {
                    showMessage("Subscribed to \"${item.title}\".")
                }.onFailure {
                    showMessage(it.localizedMessage ?: "Failed to subscribe to podcast.")
                }
            }
            _isResolvingUrl.value = false
        }
    }

    fun togglePodcastSubscription(feedUrl: String, currentlySubscribed: Boolean, fallbackTitle: String = "Podcast") {
        scope.launch {
            if (currentlySubscribed) {
                repository.setPodcastSubscribed(feedUrl, false)
                showMessage("Unsubscribed from \"$fallbackTitle\".")
            } else {
                repository.setPodcastSubscribed(feedUrl, true)
                showMessage("Subscribed to \"$fallbackTitle\".")
            }
        }
    }

    fun updatePodcastSettings(
        feedUrl: String,
        autoDownload: Boolean,
        customSpeed: Float,
        skipIntroSec: Int,
        skipOutroSec: Int
    ) {
        scope.launch {
            repository.updatePodcastPrefs(feedUrl, autoDownload, customSpeed, skipIntroSec, skipOutroSec)
            showMessage("Updated podcast playback & download preferences.")
        }
    }

    fun removePodcastAndDownloads(feedUrl: String, title: String) {
        scope.launch {
            repository.unsubscribeAndRemovePodcast(feedUrl)
            showMessage("Removed \"$title\".")
        }
    }

    fun refreshPodcast(feedUrl: String) {
        scope.launch {
            _isRefreshingPodcasts.value = true
            repository.fetchAndSavePodcastFeed(feedUrl)
                .onSuccess { parsed ->
                    showMessage("Updated \"${parsed.podcast.title}\" (${parsed.episodes.size} episodes).")
                }
                .onFailure {
                    showMessage(it.localizedMessage ?: "Refresh failed.")
                }
            _isRefreshingPodcasts.value = false
        }
    }

    fun refreshAllSubscribedPodcasts() {
        scope.launch {
            val policy = scheduler.evaluatePolicy(settingsFlow.value)
            if (policy.isBatterySaverPaused) {
                showMessage("${policy.pauseReason} — manual refresh running…")
            }
            _isRefreshingPodcasts.value = true
            val count = repository.refreshAllSubscribedPodcasts()
            _isRefreshingPodcasts.value = false
            showMessage(
                if (count > 0) "Refreshed $count podcast feed(s)."
                else "No subscribed feeds updated."
            )
        }
    }

    fun playEpisode(
        episode: PodcastEpisodeEntity,
        podcast: PodcastEntity? = null,
        episodeList: List<PodcastEpisodeEntity> = listOf(episode),
        overrideStartPositionMs: Long? = null
    ) {
        scope.launch {
            val settings = settingsFlow.value
            val resolvedPodcast = podcast ?: withContext(Dispatchers.IO) { repository.getPodcast(episode.feedUrl) }
            val ordered = if (!settings.podcastAutoPlayNext) {
                listOf(episode)
            } else if (episodeList.any { it.episodeKey == episode.episodeKey }) {
                episodeList
            } else {
                listOf(episode) + episodeList
            }
            val tracks = ordered.map { repository.episodeToTrackEntity(it, resolvedPodcast) }
            val startIdx = ordered.indexOfFirst { it.episodeKey == episode.episodeKey }.coerceAtLeast(0)
            repository.recordStreamHistory(
                streamUrl = episode.audioUrl,
                title = episode.title,
                subtitle = resolvedPodcast?.title ?: "Podcast Episode",
                kind = StreamMediaKind.PODCAST_EPISODE,
                artworkUrl = episode.artworkUrl ?: resolvedPodcast?.artworkUrl,
                feedUrl = episode.feedUrl,
                episodeKey = episode.episodeKey
            )
            val skipIntroMs = (resolvedPodcast?.skipIntroSec ?: 0) * 1000L
            val initialPos = overrideStartPositionMs ?: if (episode.resumePositionMs > 2_000L) {
                episode.resumePositionMs
            } else {
                skipIntroMs
            }
            playerConnection.playTracks(tracks, startIdx, shuffle = false, startPositionMs = initialPos)
            val targetSpeed = resolvedPodcast?.customSpeed?.takeIf { it > 0.25f }
                ?: settings.podcastDefaultSpeed.takeIf { it != 1.0f }
            if (targetSpeed != null) {
                playerConnection.setPlaybackSpeedAndPitch(
                    speed = targetSpeed.coerceIn(0.5f, 3.0f),
                    pitch = playerConnection.uiState.value.playbackPitch,
                    persist = false
                )
            }
        }
    }

    fun playOrSeekEpisodeAt(
        episode: PodcastEpisodeEntity,
        positionMs: Long,
        podcast: PodcastEntity? = null,
        episodeList: List<PodcastEpisodeEntity> = listOf(episode)
    ) {
        val targetTid = StreamRepository.transientTrackIdForKey(episode.episodeKey)
        if (playerConnection.uiState.value.currentTrack?.id == targetTid) {
            playerConnection.seekTo(positionMs.coerceAtLeast(0L))
        } else {
            playEpisode(episode, podcast, episodeList, overrideStartPositionMs = positionMs.coerceAtLeast(0L))
        }
    }

    fun queueEpisodeNext(episode: PodcastEpisodeEntity, podcast: PodcastEntity? = null) {
        scope.launch {
            val resolvedPodcast = podcast ?: withContext(Dispatchers.IO) { repository.getPodcast(episode.feedUrl) }
            val track = repository.episodeToTrackEntity(episode, resolvedPodcast)
            playerConnection.addPlayNext(listOf(track))
            showMessage("Queued \"${episode.title}\" next.")
        }
    }

    fun toggleEpisodeLiked(episode: PodcastEpisodeEntity) {
        scope.launch {
            val next = repository.toggleEpisodeLiked(episode.episodeKey)
            val transientId = StreamRepository.transientTrackIdForKey(episode.episodeKey)
            playerConnection.updateTransientFavorite(transientId, next)
            showMessage(
                if (next) "Liked \"${episode.title}\" — added to Library Favorites."
                else "Removed \"${episode.title}\" from Library Favorites."
            )
        }
    }

    fun scheduleEpisodeAutoDownload(episode: PodcastEpisodeEntity, scheduledAtMs: Long = 0L) {
        scope.launch {
            repository.queueEpisodeAutoDownload(episode.episodeKey, scheduledAtMs)
            scheduler.syncSchedule(settingsFlow.value)
            val policy = scheduler.evaluatePolicy(settingsFlow.value)
            _backgroundPolicyStatus.value = policy
            val modeNote = when {
                policy.isBatterySaverPaused -> "Paused while Battery Saver is active"
                settingsFlow.value.podcastDownloadWifiOnly && !policy.isWifiConnected -> "Queued for Wi-Fi availability"
                scheduledAtMs > System.currentTimeMillis() -> "Scheduled for auto-download"
                else -> "Queued for auto-download"
            }
            showMessage("$modeNote: \"${episode.title}\".")
        }
    }

    fun cancelScheduledAutoDownload(episode: PodcastEpisodeEntity) {
        scope.launch {
            repository.cancelEpisodeAutoDownload(episode.episodeKey)
            showMessage("Removed \"${episode.title}\" from auto-download schedule.")
        }
    }

    fun triggerScheduledDownloadSweep(ignoreConstraints: Boolean = false) {
        scope.launch {
            val policy = scheduler.evaluatePolicy(settingsFlow.value)
            _backgroundPolicyStatus.value = policy
            if (!ignoreConstraints && !policy.canRunAutoDownload) {
                showMessage(policy.pauseReason ?: "Auto-download waiting for network/power conditions.")
                return@launch
            }
            val count = scheduler.runScheduledSweep(settingsFlow.value, ignoreConstraints = ignoreConstraints)
            showMessage(
                if (count > 0) "Started $count scheduled episode download(s)."
                else "No pending scheduled downloads due right now."
            )
        }
    }

    fun downloadEpisode(episode: PodcastEpisodeEntity, podcastTitle: String = "") {
        repository.startEpisodeDownload(episode, podcastTitle)
        showMessage("Downloading \"${episode.title}\"…")
    }

    fun cancelDownload(itemKey: String) {
        repository.cancelDownload(itemKey)
        showMessage("Download cancelled.")
    }

    fun deleteEpisodeDownload(episode: PodcastEpisodeEntity) {
        scope.launch {
            repository.deleteEpisodeDownload(episode.episodeKey)
            showMessage("Deleted offline file for \"${episode.title}\".")
        }
    }

    fun toggleEpisodePlayed(episode: PodcastEpisodeEntity) {
        scope.launch {
            repository.setEpisodePlayed(episode.episodeKey, !episode.isPlayed)
        }
    }

    fun markOlderEpisodesPlayed(feedUrl: String, beforePublishedAtMs: Long) {
        scope.launch {
            repository.markOlderEpisodesPlayed(feedUrl, beforePublishedAtMs)
            showMessage("Marked older episodes as played.")
        }
    }

    fun setAllEpisodesPlayed(feedUrl: String, played: Boolean) {
        scope.launch {
            repository.setAllEpisodesPlayed(feedUrl, played)
            showMessage(if (played) "Marked all episodes as played." else "Marked all episodes as unplayed.")
        }
    }

    fun downloadUnplayedEpisodes(feedUrl: String, limit: Int = 5) {
        scope.launch {
            val started = repository.downloadUnplayedEpisodes(feedUrl, limit)
            showMessage(
                if (started > 0) "Downloading $started unplayed episode(s)…"
                else "All unplayed episodes are already downloaded or downloading."
            )
        }
    }

    fun queueUnplayedForAutoDownload(feedUrl: String) {
        scope.launch {
            repository.queueUnplayedEpisodesAutoDownload(feedUrl)
            scheduler.syncSchedule(settingsFlow.value)
            _backgroundPolicyStatus.value = scheduler.evaluatePolicy(settingsFlow.value)
            showMessage("Queued unplayed episodes for scheduled auto-download.")
        }
    }

    fun deleteDownloadsForPodcast(feedUrl: String, showTitle: String) {
        scope.launch {
            val cleared = repository.deleteAllDownloadsForPodcast(feedUrl)
            showMessage(
                if (cleared > 0) "Cleared $cleared offline episode(s) for \"$showTitle\"."
                else "No offline files stored for \"$showTitle\"."
            )
        }
    }

    fun playShowLatest(feedUrl: String, shuffle: Boolean = false, fallbackArtworkUrl: String? = null) {
        scope.launch {
            var podcast = repository.getPodcast(feedUrl)
            var episodes = repository.getEpisodesForPodcastOnce(feedUrl)
            if (episodes.isEmpty()) {
                repository.fetchAndSavePodcastFeed(feedUrl, subscribe = podcast?.isSubscribed == true, fallbackArtworkUrl = fallbackArtworkUrl)
                    .onSuccess { parsed ->
                        podcast = parsed.podcast
                        episodes = parsed.episodes
                    }
            }
            if (episodes.isEmpty()) {
                showMessage("No playable episodes loaded for this show yet.")
                return@launch
            }
            val ordered = if (shuffle) episodes.filter { !it.isPlayed }.ifEmpty { episodes }.shuffled() else episodes
            val target = if (shuffle) ordered.first() else (ordered.firstOrNull { !it.isPlayed } ?: ordered.first())
            playEpisode(target, podcast, ordered)
        }
    }

    suspend fun resolveEpisodeForTrack(track: TrackEntity): Pair<PodcastEpisodeEntity, PodcastEntity?>? {
        val kind = StreamRepository.extractStreamTag(track.customTags, STREAM_KIND_TAG_PREFIX)
        if (kind != StreamMediaKind.PODCAST_EPISODE.name) return null
        val epKey = StreamRepository.extractStreamTag(track.customTags, STREAM_KEY_TAG_PREFIX) ?: return null
        val ep = repository.getEpisode(epKey) ?: return null
        val podcast = repository.getPodcast(ep.feedUrl)
        return ep to podcast
    }

    suspend fun resolveRadioForTrack(track: TrackEntity): RadioStationEntity? {
        val kind = StreamRepository.extractStreamTag(track.customTags, STREAM_KIND_TAG_PREFIX)
        if (kind != StreamMediaKind.RADIO.name) return null
        val key = StreamRepository.extractStreamTag(track.customTags, STREAM_KEY_TAG_PREFIX) ?: return null
        return repository.getRadioStation(key)
            ?: discoverRadioStations.value.firstOrNull { it.stationKey == key }
            ?: radioSearchResults.value.firstOrNull { it.stationKey == key }
            ?: RadioStationEntity(
                stationKey = key,
                name = track.title,
                streamUrl = track.contentUri,
                resolvedStreamUrl = track.contentUri,
                genre = track.genre,
                codec = track.codec,
                bitrateKbps = track.bitrateKbps,
                artworkUrl = track.artworkUri,
                isFavorite = track.isFavorite
            )
    }

    suspend fun resolveStreamHistoryForTrack(track: TrackEntity): StreamHistoryEntity? {
        val kind = StreamRepository.extractStreamTag(track.customTags, STREAM_KIND_TAG_PREFIX)
        val key = StreamRepository.extractStreamTag(track.customTags, STREAM_KEY_TAG_PREFIX) ?: return null
        if (kind == StreamMediaKind.AUDIO.name) {
            return repository.getStreamHistory(key)
                ?: StreamHistoryEntity(
                    streamUrl = key,
                    title = track.title,
                    subtitle = track.artist,
                    kind = StreamMediaKind.AUDIO.name,
                    artworkUrl = track.artworkUri
                )
        }
        return null
    }

    fun playRadioStation(station: RadioStationEntity) {
        scope.launch {
            val updated = repository.markRadioPlayed(station)
            val track = repository.radioToTrackEntity(updated)
            playerConnection.playTracks(listOf(track), 0)
        }
    }

    fun toggleRadioFavorite(station: RadioStationEntity) {
        scope.launch {
            val next = repository.toggleRadioFavorite(station)
            val transientId = StreamRepository.transientTrackIdForKey(station.stationKey)
            playerConnection.updateTransientFavorite(transientId, next)
            showMessage(if (next) "Saved \"${station.name}\" to favorite stations." else "Removed \"${station.name}\" from favorites.")
        }
    }

    fun toggleFavoriteFromTransientTrack(track: TrackEntity): Boolean {
        val kind = StreamRepository.extractStreamTag(track.customTags, STREAM_KIND_TAG_PREFIX)
        val itemKey = StreamRepository.extractStreamTag(track.customTags, STREAM_KEY_TAG_PREFIX) ?: return false
        return when (kind) {
            StreamMediaKind.RADIO.name -> {
                scope.launch {
                    val existing = savedRadioStations.value.firstOrNull { it.stationKey == itemKey }
                        ?: discoverRadioStations.value.firstOrNull { it.stationKey == itemKey }
                        ?: radioSearchResults.value.firstOrNull { it.stationKey == itemKey }
                        ?: RadioStationEntity(
                            stationKey = itemKey,
                            name = track.title,
                            streamUrl = track.contentUri,
                            resolvedStreamUrl = track.contentUri,
                            genre = track.genre,
                            codec = track.codec,
                            bitrateKbps = track.bitrateKbps,
                            artworkUrl = track.artworkUri,
                            isFavorite = track.isFavorite
                        )
                    val next = repository.toggleRadioFavorite(existing)
                    playerConnection.updateTransientFavorite(track.id, next)
                }
                true
            }
            StreamMediaKind.PODCAST_EPISODE.name -> {
                scope.launch {
                    val next = repository.toggleEpisodeLiked(itemKey)
                    playerConnection.updateTransientFavorite(track.id, next)
                }
                true
            }
            else -> false
        }
    }

    fun addCustomRadioStation(name: String, streamUrl: String, genre: String, playNow: Boolean = true) {
        val cleanUrl = RssFeedParser.normalizeUrl(streamUrl)
        if (cleanUrl.isBlank()) {
            showMessage("Enter a valid radio stream URL.")
            return
        }
        scope.launch {
            val station = repository.saveCustomRadioStation(name, cleanUrl, genre)
            showMessage("Added radio station \"${station.name}\".")
            if (playNow) {
                playRadioStation(station)
            }
        }
    }

    fun deleteRadioStation(station: RadioStationEntity) {
        scope.launch {
            repository.deleteRadioStation(station.stationKey)
            showMessage("Removed \"${station.name}\".")
        }
    }

    fun playStreamHistoryItem(item: StreamHistoryEntity) {
        scope.launch {
            if (item.kind == StreamMediaKind.PODCAST_EPISODE.name && !item.episodeKey.isNullOrBlank()) {
                val ep = downloadedEpisodes.value.firstOrNull { it.episodeKey == item.episodeKey }
                    ?: recentEpisodes.value.firstOrNull { it.episodeKey == item.episodeKey }
                    ?: likedEpisodes.value.firstOrNull { it.episodeKey == item.episodeKey }
                if (ep != null) {
                    playEpisode(ep)
                    return@launch
                }
            }
            val offlineFile = item.localFilePath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
            val track = repository.streamHistoryToTrackEntity(item)
            if (offlineFile == null) {
                repository.recordStreamHistory(
                    streamUrl = item.streamUrl,
                    title = item.title,
                    subtitle = item.subtitle,
                    kind = runCatching { StreamMediaKind.valueOf(item.kind) }.getOrDefault(StreamMediaKind.AUDIO),
                    artworkUrl = item.artworkUrl,
                    feedUrl = item.feedUrl,
                    episodeKey = item.episodeKey
                )
            }
            playerConnection.playTracks(listOf(track), 0)
        }
    }

    fun downloadStreamUrl(streamUrl: String, title: String? = null) {
        val normalized = RssFeedParser.normalizeUrl(streamUrl)
        if (normalized.isBlank()) return
        repository.startStreamUrlDownload(normalized, title)
        showMessage("Downloading \"${title ?: StreamRepository.deriveTitleFromUrl(normalized)}\"…")
    }

    fun deleteStreamDownload(item: StreamHistoryEntity) {
        scope.launch {
            repository.deleteStreamDownload(item.streamUrl)
            showMessage("Removed offline copy of \"${item.title}\".")
        }
    }

    fun deleteStreamHistoryItem(item: StreamHistoryEntity) {
        scope.launch {
            repository.deleteStreamHistory(item.streamUrl)
            showMessage("Removed \"${item.title}\" from stream history.")
        }
    }

    fun toggleStreamPinned(item: StreamHistoryEntity) {
        scope.launch {
            repository.toggleStreamPinned(item.streamUrl)
        }
    }

    fun clearAllOfflineDownloads() {
        scope.launch {
            repository.clearAllOfflineDownloads()
            showMessage("Cleared all downloaded podcasts and offline streams.")
        }
    }

    fun totalOfflineBytes(
        episodes: List<PodcastEpisodeEntity>,
        streams: List<StreamHistoryEntity>
    ): Long {
        val epBytes = episodes.sumOf { ep ->
            ep.localFilePath?.let { p -> File(p).takeIf { it.exists() }?.length() } ?: ep.downloadedBytes
        }
        val stBytes = streams.sumOf { st ->
            st.localFilePath?.let { p -> File(p).takeIf { it.exists() }?.length() } ?: st.downloadedBytes
        }
        return epBytes + stBytes
    }

    fun buildSubscribedOpmlXml(): String = RssFeedParser.generateOpmlXml(subscribedPodcasts.value)

    fun importOpmlXml(opmlXml: String) {
        if (opmlXml.isBlank()) {
            showMessage("Selected OPML file is empty.")
            return
        }
        scope.launch {
            _isRefreshingPodcasts.value = true
            val summary = repository.importOpmlFeeds(opmlXml)
            _isRefreshingPodcasts.value = false
            val msg = when {
                summary.totalFound == 0 -> "No podcast RSS feeds found in OPML."
                summary.importedCount == 0 && summary.alreadySubscribedCount > 0 ->
                    "All ${summary.alreadySubscribedCount} show(s) from OPML are already followed."
                summary.failedCount > 0 ->
                    "Added ${summary.importedCount} show(s) (${summary.failedCount} need refresh when online)."
                else ->
                    "Imported ${summary.importedCount} podcast subscription(s) from OPML."
            }
            showMessage(msg)
        }
    }

    fun playEpisodeList(
        episodes: List<PodcastEpisodeEntity>,
        shuffle: Boolean = false,
        podcastsByFeed: Map<String, PodcastEntity> = emptyMap()
    ) {
        if (episodes.isEmpty()) {
            showMessage("No episodes available to play.")
            return
        }
        val ordered = if (shuffle) episodes.shuffled() else episodes
        val first = ordered.first()
        val tracks = ordered.map { ep -> repository.episodeToTrackEntity(ep, podcastsByFeed[ep.feedUrl]) }
        val startPos = if (first.resumePositionMs > 2_000L) first.resumePositionMs else 0L
        playerConnection.playTracks(tracks, 0, shuffle = false, startPositionMs = startPos)
    }

    fun queueEpisodesNext(
        episodes: List<PodcastEpisodeEntity>,
        podcastsByFeed: Map<String, PodcastEntity> = emptyMap()
    ) {
        if (episodes.isEmpty()) return
        val tracks = episodes.map { ep -> repository.episodeToTrackEntity(ep, podcastsByFeed[ep.feedUrl]) }
        playerConnection.addPlayNext(tracks)
        showMessage("Queued ${tracks.size} episode(s) next.")
    }

    companion object {
        private val DEFAULT_RADIO_TAGS = listOf(
            RadioCategoryTag("Pop", 1200),
            RadioCategoryTag("Rock", 980),
            RadioCategoryTag("Jazz", 740),
            RadioCategoryTag("Lo-Fi", 610),
            RadioCategoryTag("Electronic", 590),
            RadioCategoryTag("Classical", 520),
            RadioCategoryTag("News", 480),
            RadioCategoryTag("Talk", 410),
            RadioCategoryTag("Chillout", 380),
            RadioCategoryTag("Ambient", 310),
            RadioCategoryTag("Persian", 240)
        )
    }
}
