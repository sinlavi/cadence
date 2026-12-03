package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.Divider
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.util.TextNormalizer
import com.example.data.db.PodcastEntity
import com.example.data.db.PodcastEpisodeEntity
import com.example.data.db.RadioStationEntity
import com.example.data.db.StreamDownloadStatus
import com.example.data.stream.DiscoveredPodcast
import com.example.data.stream.ITUNES_PODCAST_GENRES
import com.example.data.stream.StreamRepository
import com.example.ui.components.ArtworkKind
import com.example.ui.components.CadenceFilterChip
import com.example.ui.components.CadenceInlineSearchBar
import com.example.ui.components.CadenceStringTabStrip
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LocalGesturePrefs
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.TrackArtwork
import com.example.ui.components.cadenceHorizontalTabSwipe
import com.example.ui.components.cadencePressScale
import com.example.ui.icons.AppIcons
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.cadenceButtonElevation
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.StreamUrlActionMode
import kotlinx.coroutines.launch

private val STREAM_SUBTABS = listOf("All", "Podcasts", "Radio", "Offline")
private val RADIO_SORT_OPTIONS = listOf(
    "clickcount" to "Popular",
    "votes" to "Top Voted",
    "bitrate" to "Highest Bitrate"
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StreamScreen(
    viewModel: MainViewModel,
    onOpenPodcastDetail: (feedUrl: String) -> Unit,
    onOpenSettings: () -> Unit = {},
    initialTab: Int = 0
) {
    val streamController = viewModel.streamController
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val searchFocusRequester = remember { FocusRequester() }
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, STREAM_SUBTABS.lastIndex)) }
    var requestFocusTick by remember { mutableIntStateOf(0) }

    val listStates = remember { List(STREAM_SUBTABS.size) { LazyListState() } }
    val activeListState = listStates[selectedTab.coerceIn(listStates.indices)]

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val query by streamController.query.collectAsStateWithLifecycle()
    val isUrlInput by streamController.isUrlInput.collectAsStateWithLifecycle()
    val isSearchingOnline by streamController.isSearchingOnline.collectAsStateWithLifecycle()
    val isResolvingUrl by streamController.isResolvingUrl.collectAsStateWithLifecycle()
    val isRefreshingPodcasts by streamController.isRefreshingPodcasts.collectAsStateWithLifecycle()
    val isLoadingDiscover by streamController.isLoadingDiscover.collectAsStateWithLifecycle()
    val streamError by streamController.streamError.collectAsStateWithLifecycle()

    val subscribedPodcasts by streamController.subscribedPodcasts.collectAsStateWithLifecycle()
    val recentEpisodes by streamController.recentEpisodes.collectAsStateWithLifecycle()
    val likedEpisodes by streamController.likedEpisodes.collectAsStateWithLifecycle()
    val queuedAutoDownloads by streamController.queuedAutoDownloads.collectAsStateWithLifecycle()
    val downloadedEpisodes by streamController.downloadedEpisodes.collectAsStateWithLifecycle()
    val savedRadioStations by streamController.savedRadioStations.collectAsStateWithLifecycle()
    val streamHistory by streamController.streamHistory.collectAsStateWithLifecycle()
    val downloadedStreams by streamController.downloadedStreams.collectAsStateWithLifecycle()
    val downloadProgress by streamController.downloadProgress.collectAsStateWithLifecycle()
    val policyStatus by streamController.backgroundPolicyStatus.collectAsStateWithLifecycle()

    val discoverPodcasts by streamController.discoverPodcasts.collectAsStateWithLifecycle()
    val podcastSearchResults by streamController.podcastSearchResults.collectAsStateWithLifecycle()
    val selectedPodcastGenreId by streamController.selectedPodcastGenreId.collectAsStateWithLifecycle()

    val radioCategories by streamController.radioCategories.collectAsStateWithLifecycle()
    val discoverRadioStations by streamController.discoverRadioStations.collectAsStateWithLifecycle()
    val radioSearchResults by streamController.radioSearchResults.collectAsStateWithLifecycle()
    val selectedRadioTag by streamController.selectedRadioTag.collectAsStateWithLifecycle()
    val selectedRadioOrder by streamController.selectedRadioOrder.collectAsStateWithLifecycle()
    val pendingPodcastNavigation by streamController.pendingPodcastNavigation.collectAsStateWithLifecycle()

    val playback by viewModel.playbackState.collectAsStateWithLifecycle()

    var showAddRadioDialog by remember { mutableStateOf(false) }
    var showSubscribeRssDialog by remember { mutableStateOf(false) }
    var readerEpisode by remember { mutableStateOf<PodcastEpisodeEntity?>(null) }
    var scheduleDialogEpisode by remember { mutableStateOf<PodcastEpisodeEntity?>(null) }
    var confirmClearOfflineDialog by remember { mutableStateOf(false) }
    var fabMenuOpen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        streamController.ensureDiscoveryLoaded()
    }

    LaunchedEffect(pendingPodcastNavigation) {
        val targetFeed = pendingPodcastNavigation ?: return@LaunchedEffect
        streamController.consumePendingPodcastNavigation()
        onOpenPodcastDetail(targetFeed)
    }

    LaunchedEffect(requestFocusTick) {
        if (requestFocusTick > 0) {
            runCatching { activeListState.scrollToItem(0) }
            runCatching { searchFocusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    val subscribedFeedSet = remember(subscribedPodcasts) {
        subscribedPodcasts.map { it.feedUrl }.toHashSet()
    }
    val favoriteStationKeys = remember(savedRadioStations) {
        savedRadioStations.filter { it.isFavorite }.map { it.stationKey }.toHashSet()
    }
    val podcastTitleByFeed = remember(subscribedPodcasts) {
        subscribedPodcasts.associate { it.feedUrl to it.title }
    }
    val likedEpisodeKeys = remember(likedEpisodes) {
        likedEpisodes.map { it.episodeKey }.toHashSet()
    }
    val resolvedRecentEpisodes = remember(recentEpisodes, likedEpisodeKeys) {
        recentEpisodes.map { ep ->
            if (ep.episodeKey in likedEpisodeKeys && !ep.isLiked) ep.copy(isLiked = true) else ep
        }
    }

    fun pasteFromClipboardAndFocus(autoRun: Boolean = false) {
        val clip = clipboard.getText()?.text?.trim().orEmpty()
        if (clip.isBlank()) {
            viewModel.showMessage("Clipboard is empty.")
            requestFocusTick++
        } else {
            streamController.updateQuery(clip)
            if (autoRun) {
                streamController.handleUrl(clip, StreamUrlActionMode.AUTO)
            } else {
                requestFocusTick++
            }
        }
    }

    fun scrollToTop() {
        scope.launch {
            if (ext.isLiteSpeed || ext.config.reducedMotion) activeListState.scrollToItem(0)
            else activeListState.animateScrollToItem(0)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .testTag("stream_screen")
    ) {
        // Search & Direct URL Bar (no chips row underneath per spec)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                CadenceInlineSearchBar(
                    query = query,
                    onQueryChange = { streamController.updateQuery(it) },
                    placeholder = stringResource(R.string.stream_search_placeholder),
                    onClose = if (query.isNotEmpty()) {
                        { streamController.updateQuery("") }
                    } else null,
                    onSubmit = { streamController.submitSearchOrUrl() },
                    inputTestTag = "stream_search_url_input",
                    externalFocusRequester = searchFocusRequester
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("stream_open_settings_btn")
            ) {
                Icon(AppIcons.Tune, contentDescription = "Stream & Podcast Settings", tint = ext.subtleText)
            }
        }

        if (!streamError.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colors.error.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = streamError.orEmpty(),
                    style = MaterialTheme.typography.caption,
                    color = MaterialTheme.colors.error,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = hPad, vertical = 6.dp)
                )
            }
        }

        CadenceStringTabStrip(
            tabs = STREAM_SUBTABS,
            selectedIndex = selectedTab,
            onSelectTab = { selectedTab = it },
            fullWidth = true,
            tagPrefix = "stream_tab_"
        )

        if (isSearchingOnline || isRefreshingPodcasts || isLoadingDiscover || isResolvingUrl) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp))
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .cadenceHorizontalTabSwipe(
                    enabled = gesturePrefs.swipeLibraryTabs,
                    hapticEnabled = gesturePrefs.hapticFeedback,
                    onSwipeNext = {
                        if (selectedTab < STREAM_SUBTABS.lastIndex) selectedTab++
                    },
                    onSwipePrevious = {
                        if (selectedTab > 0) selectedTab--
                    }
                )
        ) {
            val currentTrackId = playback.currentTrack?.id
            val qTrim = query.trim()
            val showSearchResults = qTrim.isNotBlank() && !isUrlInput

            LazyColumn(
                state = activeListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 96.dp)
            ) {
                when (selectedTab) {
                    0 -> { // ALL TAB (Editorial Home-style Stream Hub)
                        item(key = "all_policy_banner") {
                            StreamBatteryPolicyBanner(
                                policy = policyStatus,
                                queuedCount = queuedAutoDownloads.size,
                                onRunQueueNow = { streamController.triggerScheduledDownloadSweep(ignoreConstraints = true) },
                                onOpenSettings = onOpenSettings,
                                hPad = hPad
                            )
                        }

                        if (showSearchResults) {
                            val localStreams = streamHistory.filter {
                                it.title.contains(qTrim, ignoreCase = true) ||
                                    it.streamUrl.contains(qTrim, ignoreCase = true)
                            }
                            if (podcastSearchResults.isNotEmpty()) {
                                item(key = "all_sr_pod_hdr") {
                                    StreamSectionHeader("Podcasts (${podcastSearchResults.size})", hPad, onDoubleTapToTop = ::scrollToTop)
                                }
                                items(podcastSearchResults.take(8), key = { "all_sr_pod_${it.feedUrl}" }) { item ->
                                    PodcastShowRow(
                                        title = item.title,
                                        subtitle = "${item.author} • ${item.genre}",
                                        artworkUrl = item.artworkUrl,
                                        isSubscribed = item.feedUrl in subscribedFeedSet,
                                        onClick = {
                                            streamController.openPodcastAndRefresh(item.feedUrl, item.artworkUrl)
                                            onOpenPodcastDetail(item.feedUrl)
                                        },
                                        onToggleSubscribe = { streamController.subscribeDiscoveredPodcast(item) }
                                    )
                                }
                            }
                            if (radioSearchResults.isNotEmpty()) {
                                item(key = "all_sr_rad_hdr") {
                                    StreamSectionHeader("Live Radio (${radioSearchResults.size})", hPad, onDoubleTapToTop = ::scrollToTop)
                                }
                                items(radioSearchResults.take(8), key = { "all_sr_rad_${it.stationKey}" }) { station ->
                                    val tid = StreamRepository.transientTrackIdForKey(station.stationKey)
                                    RadioStationRow(
                                        station = station,
                                        isPlayingCurrent = currentTrackId == tid,
                                        isFavorite = station.stationKey in favoriteStationKeys,
                                        onPlay = { streamController.playRadioStation(station) },
                                        onToggleFavorite = { streamController.toggleRadioFavorite(station) }
                                    )
                                }
                            }
                            if (localStreams.isNotEmpty()) {
                                item(key = "all_sr_hist_hdr") {
                                    StreamSectionHeader("Stream URLs (${localStreams.size})", hPad, onDoubleTapToTop = ::scrollToTop)
                                }
                                items(localStreams, key = { "all_sr_hist_${it.streamUrl}" }) { item ->
                                    val tid = StreamRepository.transientTrackIdForKey(item.streamUrl)
                                    StreamHistoryRow(
                                        item = item,
                                        isPlayingCurrent = currentTrackId == tid,
                                        downloadProgress = downloadProgress[item.streamUrl],
                                        onPlay = { streamController.playStreamHistoryItem(item) },
                                        onDownload = { streamController.downloadStreamUrl(item.streamUrl, item.title) },
                                        onCancelDownload = { streamController.cancelDownload(item.streamUrl) },
                                        onDeleteDownload = { streamController.deleteStreamDownload(item) },
                                        onTogglePin = { streamController.toggleStreamPinned(item) },
                                        onDelete = { streamController.deleteStreamHistoryItem(item) }
                                    )
                                }
                            }
                            if (!isSearchingOnline && podcastSearchResults.isEmpty() && radioSearchResults.isEmpty() && localStreams.isEmpty()) {
                                item(key = "all_sr_empty") {
                                    EmptyStateView(
                                        title = "No Stream Matches for \"$qTrim\"",
                                        subtitle = "Try another show or radio station name, or enter a direct stream / RSS URL.",
                                        actionLabel = "Clear Search",
                                        onAction = { streamController.updateQuery("") },
                                        icon = Icons.Default.Search
                                    )
                                }
                            }
                        } else {
                            // 1. Subscribed Shows Carousel (Home-style horizontal artwork cards)
                            if (subscribedPodcasts.isNotEmpty()) {
                                item(key = "all_sub_shelf") {
                                    Column(modifier = Modifier.fillMaxWidth().padding(bottom = CadenceSpacing.sm)) {
                                        StreamSectionHeader(
                                            title = "Your Shows (${subscribedPodcasts.size})",
                                            hPad = hPad,
                                            trailingActionLabel = "See All",
                                            onTrailingAction = { selectedTab = 1 },
                                            onDoubleTapToTop = ::scrollToTop
                                        )
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = hPad),
                                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                        ) {
                                            items(subscribedPodcasts, key = { "all_sub_card_${it.feedUrl}" }) { pod ->
                                                StreamPodcastShelfCard(
                                                    podcast = pod,
                                                    onClick = { onOpenPodcastDetail(pod.feedUrl) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 2. Favorite Radio Stations Carousel
                            val favStations = savedRadioStations.filter { it.isFavorite }
                            if (favStations.isNotEmpty()) {
                                item(key = "all_fav_rad_shelf") {
                                    Column(modifier = Modifier.fillMaxWidth().padding(bottom = CadenceSpacing.sm)) {
                                        StreamSectionHeader(
                                            title = "Favorite Stations",
                                            hPad = hPad,
                                            trailingActionLabel = "Radio Tab",
                                            onTrailingAction = { selectedTab = 2 },
                                            onDoubleTapToTop = ::scrollToTop
                                        )
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = hPad),
                                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                        ) {
                                            items(favStations, key = { "all_rad_card_${it.stationKey}" }) { station ->
                                                val tid = StreamRepository.transientTrackIdForKey(station.stationKey)
                                                StreamRadioShelfCard(
                                                    station = station,
                                                    isPlaying = currentTrackId == tid,
                                                    onPlay = { streamController.playRadioStation(station) },
                                                    onToggleFavorite = { streamController.toggleRadioFavorite(station) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 3. Recent Episodes (Resume / Play / Like / Reader)
                            if (resolvedRecentEpisodes.isNotEmpty()) {
                                item(key = "all_recent_ep_hdr") {
                                    StreamSectionHeader(
                                        title = "Recent Episodes",
                                        hPad = hPad,
                                        trailingActionLabel = "Episodes",
                                        onTrailingAction = { selectedTab = 1 },
                                        onDoubleTapToTop = ::scrollToTop
                                    )
                                }
                                items(resolvedRecentEpisodes.take(6), key = { "all_rec_ep_${it.episodeKey}" }) { ep ->
                                    val tid = StreamRepository.transientTrackIdForKey(ep.episodeKey)
                                    val showTitle = podcastTitleByFeed[ep.feedUrl].orEmpty()
                                    PodcastEpisodeRow(
                                        episode = ep,
                                        podcastTitle = showTitle,
                                        isPlayingCurrent = currentTrackId == tid,
                                        downloadProgress = downloadProgress[ep.episodeKey],
                                        onPlay = { streamController.playEpisode(ep, null, resolvedRecentEpisodes) },
                                        onQueueNext = { streamController.queueEpisodeNext(ep) },
                                        onDownload = { streamController.downloadEpisode(ep, showTitle) },
                                        onCancelDownload = { streamController.cancelDownload(ep.episodeKey) },
                                        onDeleteDownload = { streamController.deleteEpisodeDownload(ep) },
                                        onTogglePlayed = { streamController.toggleEpisodePlayed(ep) },
                                        onToggleFavorite = { streamController.toggleEpisodeLiked(ep) },
                                        onScheduleDownload = { scheduleDialogEpisode = ep },
                                        onCancelSchedule = { streamController.cancelScheduledAutoDownload(ep) },
                                        onShowNotes = { readerEpisode = ep }
                                    )
                                }
                            }

                            // 4. Recent Direct Stream URLs
                            if (streamHistory.isNotEmpty()) {
                                item(key = "all_hist_hdr") {
                                    StreamSectionHeader("Recent & Pinned URLs", hPad, onDoubleTapToTop = ::scrollToTop)
                                }
                                items(streamHistory.take(4), key = { "all_hist_${it.streamUrl}" }) { item ->
                                    val tid = StreamRepository.transientTrackIdForKey(item.streamUrl)
                                    StreamHistoryRow(
                                        item = item,
                                        isPlayingCurrent = currentTrackId == tid,
                                        downloadProgress = downloadProgress[item.streamUrl],
                                        onPlay = { streamController.playStreamHistoryItem(item) },
                                        onDownload = { streamController.downloadStreamUrl(item.streamUrl, item.title) },
                                        onCancelDownload = { streamController.cancelDownload(item.streamUrl) },
                                        onDeleteDownload = { streamController.deleteStreamDownload(item) },
                                        onTogglePin = { streamController.toggleStreamPinned(item) },
                                        onDelete = { streamController.deleteStreamHistoryItem(item) }
                                    )
                                }
                            }

                            // 5. iTunes Top Podcasts Discovery Shelf with Genre Selector
                            item(key = "all_disc_pod_hdr") {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    StreamSectionHeader(
                                        title = "Top Podcasts (iTunes Charts)",
                                        hPad = hPad,
                                        trailingActionLabel = "All Shows",
                                        onTrailingAction = { selectedTab = 1 },
                                        onDoubleTapToTop = ::scrollToTop
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = hPad, vertical = CadenceSpacing.xs),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(ITUNES_PODCAST_GENRES, key = { "all_g_${it.genreId ?: -1}" }) { genre ->
                                            CadenceFilterChip(
                                                selected = selectedPodcastGenreId == genre.genreId,
                                                onClick = { streamController.selectPodcastGenre(genre.genreId) },
                                                label = genre.label
                                            )
                                        }
                                    }
                                    if (discoverPodcasts.isNotEmpty()) {
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = hPad, vertical = CadenceSpacing.sm),
                                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                        ) {
                                            items(discoverPodcasts.take(12), key = { "all_disc_pod_card_${it.feedUrl}" }) { pod ->
                                                StreamDiscoverPodcastCard(
                                                    item = pod,
                                                    isSubscribed = pod.feedUrl in subscribedFeedSet,
                                                    onClick = {
                                                        streamController.openPodcastAndRefresh(pod.feedUrl, pod.artworkUrl)
                                                        onOpenPodcastDetail(pod.feedUrl)
                                                    },
                                                    onToggleSubscribe = { streamController.subscribeDiscoveredPodcast(pod) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 6. Radio Browser Popular Live Stations + Quick Actions
                            if (discoverRadioStations.isNotEmpty()) {
                                item(key = "all_disc_rad_hdr") {
                                    StreamSectionHeader(
                                        title = "Live Radio Directory",
                                        hPad = hPad,
                                        trailingActionLabel = "Browse Radio",
                                        onTrailingAction = { selectedTab = 2 },
                                        onDoubleTapToTop = ::scrollToTop
                                    )
                                }
                                items(discoverRadioStations.take(6), key = { "all_disc_rad_${it.stationKey}" }) { station ->
                                    val tid = StreamRepository.transientTrackIdForKey(station.stationKey)
                                    RadioStationRow(
                                        station = station,
                                        isPlayingCurrent = currentTrackId == tid,
                                        isFavorite = station.stationKey in favoriteStationKeys,
                                        onPlay = { streamController.playRadioStation(station) },
                                        onToggleFavorite = { streamController.toggleRadioFavorite(station) }
                                    )
                                }
                            }

                            if (streamHistory.isEmpty() && subscribedPodcasts.isEmpty() && discoverPodcasts.isEmpty() && discoverRadioStations.isEmpty() && !isLoadingDiscover) {
                                item(key = "all_empty") {
                                    EmptyStateView(
                                        title = "Stream Audio, Podcasts & Radio",
                                        subtitle = "Tap + below to enter an audio URL or RSS feed, or retry loading iTunes Podcasts and Radio Browser.",
                                        actionLabel = "Retry Online Directory",
                                        onAction = { streamController.refreshDiscovery() },
                                        icon = AppIcons.Podcasts
                                    )
                                }
                            }
                        }
                    }

                    1 -> { // PODCASTS TAB
                        val showsToShow = if (showSearchResults) podcastSearchResults else discoverPodcasts
                        if (subscribedPodcasts.isNotEmpty() && !showSearchResults) {
                            item(key = "pod_sub_hdr") {
                                StreamSectionHeader(
                                    title = "Subscriptions (${subscribedPodcasts.size})",
                                    hPad = hPad,
                                    trailingActionLabel = if (isRefreshingPodcasts) "Refreshing…" else "Refresh All",
                                    onTrailingAction = { streamController.refreshAllSubscribedPodcasts() },
                                    onDoubleTapToTop = ::scrollToTop
                                )
                            }
                            items(subscribedPodcasts, key = { "pod_sub_${it.feedUrl}" }) { pod ->
                                PodcastShowRow(
                                    title = pod.title,
                                    subtitle = buildString {
                                        append(pod.author.ifBlank { pod.category.ifBlank { "Subscribed" } })
                                        if (pod.autoDownload) append(" • Auto-Download")
                                    },
                                    artworkUrl = pod.artworkUrl,
                                    isSubscribed = true,
                                    onClick = { onOpenPodcastDetail(pod.feedUrl) },
                                    onToggleSubscribe = {
                                        streamController.togglePodcastSubscription(pod.feedUrl, true, pod.title)
                                    }
                                )
                            }
                        }

                        if (resolvedRecentEpisodes.isNotEmpty() && !showSearchResults) {
                            item(key = "pod_ep_hdr") {
                                StreamSectionHeader(
                                    title = "Latest Episodes",
                                    hPad = hPad,
                                    trailingActionLabel = if (queuedAutoDownloads.isNotEmpty()) "Sync Schedule (${queuedAutoDownloads.size})" else "Settings",
                                    onTrailingAction = {
                                        if (queuedAutoDownloads.isNotEmpty()) {
                                            streamController.triggerScheduledDownloadSweep(ignoreConstraints = false)
                                        } else {
                                            onOpenSettings()
                                        }
                                    },
                                    onDoubleTapToTop = ::scrollToTop
                                )
                            }
                            items(resolvedRecentEpisodes.take(25), key = { "pod_ep_${it.episodeKey}" }) { ep ->
                                val tid = StreamRepository.transientTrackIdForKey(ep.episodeKey)
                                val showTitle = podcastTitleByFeed[ep.feedUrl].orEmpty()
                                PodcastEpisodeRow(
                                    episode = ep,
                                    podcastTitle = showTitle,
                                    isPlayingCurrent = currentTrackId == tid,
                                    downloadProgress = downloadProgress[ep.episodeKey],
                                    onPlay = { streamController.playEpisode(ep, null, resolvedRecentEpisodes) },
                                    onQueueNext = { streamController.queueEpisodeNext(ep) },
                                    onDownload = { streamController.downloadEpisode(ep, showTitle) },
                                    onCancelDownload = { streamController.cancelDownload(ep.episodeKey) },
                                    onDeleteDownload = { streamController.deleteEpisodeDownload(ep) },
                                    onTogglePlayed = { streamController.toggleEpisodePlayed(ep) },
                                    onToggleFavorite = { streamController.toggleEpisodeLiked(ep) },
                                    onScheduleDownload = { scheduleDialogEpisode = ep },
                                    onCancelSchedule = { streamController.cancelScheduledAutoDownload(ep) },
                                    onShowNotes = { readerEpisode = ep }
                                )
                            }
                        }

                        item(key = "pod_disc_hdr") {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                StreamSectionHeader(
                                    title = if (showSearchResults) "iTunes Search (${showsToShow.size})" else "Discover Podcasts",
                                    hPad = hPad,
                                    trailingActionLabel = "Add RSS",
                                    onTrailingAction = { showSubscribeRssDialog = true },
                                    onDoubleTapToTop = ::scrollToTop
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = hPad, vertical = CadenceSpacing.xs),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(ITUNES_PODCAST_GENRES, key = { "pod_g_${it.genreId ?: -1}" }) { genre ->
                                        CadenceFilterChip(
                                            selected = selectedPodcastGenreId == genre.genreId,
                                            onClick = { streamController.selectPodcastGenre(genre.genreId) },
                                            label = genre.label,
                                            modifier = Modifier.testTag("podcast_genre_${genre.genreId ?: "all"}")
                                        )
                                    }
                                }
                            }
                        }

                        if (showsToShow.isEmpty() && !isSearchingOnline && !isLoadingDiscover) {
                            item(key = "pod_disc_empty") {
                                EmptyStateView(
                                    title = if (showSearchResults) "No Podcasts Found" else "Could Not Load Directory",
                                    subtitle = "Search another show name or tap Add RSS to subscribe directly via feed URL.",
                                    actionLabel = "Add Podcast RSS URL",
                                    onAction = { showSubscribeRssDialog = true },
                                    icon = AppIcons.RssFeed
                                )
                            }
                        } else {
                            items(showsToShow, key = { "pod_disc_${it.feedUrl}" }) { item ->
                                PodcastShowRow(
                                    title = item.title,
                                    subtitle = "${item.author} • ${item.genre}",
                                    artworkUrl = item.artworkUrl,
                                    isSubscribed = item.feedUrl in subscribedFeedSet,
                                    onClick = {
                                        streamController.openPodcastAndRefresh(item.feedUrl, item.artworkUrl)
                                        onOpenPodcastDetail(item.feedUrl)
                                    },
                                    onToggleSubscribe = { streamController.subscribeDiscoveredPodcast(item) }
                                )
                            }
                        }
                    }

                    2 -> { // RADIO TAB (Dynamic Radio Browser categories + Sort order)
                        item(key = "radio_genre_chips") {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CadenceFilterChip(
                                        selected = selectedRadioTag == "Top" && !showSearchResults,
                                        onClick = { streamController.selectRadioTag("Top") },
                                        label = "Top",
                                        modifier = Modifier.testTag("radio_tag_top")
                                    )
                                    radioCategories.forEach { cat ->
                                        CadenceFilterChip(
                                            selected = selectedRadioTag.equals(cat.name, ignoreCase = true) && !showSearchResults,
                                            onClick = { streamController.selectRadioTag(cat.name) },
                                            label = cat.name,
                                            modifier = Modifier.testTag("radio_tag_${cat.name.lowercase()}")
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = hPad)
                                        .padding(bottom = CadenceSpacing.xs),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Sort:", style = MaterialTheme.typography.caption, color = ext.subtleText)
                                    RADIO_SORT_OPTIONS.forEach { (orderKey, label) ->
                                        CadenceFilterChip(
                                            selected = selectedRadioOrder == orderKey,
                                            onClick = { streamController.selectRadioOrder(orderKey) },
                                            label = label
                                        )
                                    }
                                }
                            }
                        }

                        if (!showSearchResults && savedRadioStations.isNotEmpty()) {
                            item(key = "rad_saved_hdr") {
                                StreamSectionHeader(
                                    title = "Saved & Favorite Stations (${savedRadioStations.size})",
                                    hPad = hPad,
                                    trailingActionLabel = "Add Custom",
                                    onTrailingAction = { showAddRadioDialog = true },
                                    onDoubleTapToTop = ::scrollToTop
                                )
                            }
                            items(savedRadioStations, key = { "rad_saved_${it.stationKey}" }) { station ->
                                val tid = StreamRepository.transientTrackIdForKey(station.stationKey)
                                RadioStationRow(
                                    station = station,
                                    isPlayingCurrent = currentTrackId == tid,
                                    isFavorite = station.isFavorite,
                                    onPlay = { streamController.playRadioStation(station) },
                                    onToggleFavorite = { streamController.toggleRadioFavorite(station) },
                                    onDelete = if (station.isCustom) {
                                        { streamController.deleteRadioStation(station) }
                                    } else null
                                )
                            }
                        }

                        val directoryStations = if (showSearchResults) radioSearchResults else discoverRadioStations
                        item(key = "rad_dir_hdr") {
                            StreamSectionHeader(
                                title = if (showSearchResults) "Radio Results (${directoryStations.size})" else "$selectedRadioTag Stations",
                                hPad = hPad,
                                trailingActionLabel = "Add URL",
                                onTrailingAction = { showAddRadioDialog = true },
                                onDoubleTapToTop = ::scrollToTop
                            )
                        }
                        if (directoryStations.isEmpty() && !isSearchingOnline && !isLoadingDiscover) {
                            item(key = "rad_empty") {
                                EmptyStateView(
                                    title = "No Live Stations Loaded",
                                    subtitle = "Retry Radio Browser directory or add a custom Icecast/Shoutcast/M3U stream URL.",
                                    actionLabel = "Add Custom Radio",
                                    onAction = { showAddRadioDialog = true },
                                    icon = AppIcons.Radio
                                )
                            }
                        } else {
                            items(directoryStations, key = { "rad_dir_${it.stationKey}" }) { station ->
                                val tid = StreamRepository.transientTrackIdForKey(station.stationKey)
                                RadioStationRow(
                                    station = station,
                                    isPlayingCurrent = currentTrackId == tid,
                                    isFavorite = station.stationKey in favoriteStationKeys,
                                    onPlay = { streamController.playRadioStation(station) },
                                    onToggleFavorite = { streamController.toggleRadioFavorite(station) }
                                )
                            }
                        }
                    }

                    3 -> { // OFFLINE & SCHEDULE TAB
                        val activeDownloads = downloadProgress.values.filter { it.status == StreamDownloadStatus.DOWNLOADING }
                        val totalBytes = streamController.totalOfflineBytes(downloadedEpisodes, downloadedStreams)

                        item(key = "offline_policy_banner") {
                            StreamBatteryPolicyBanner(
                                policy = policyStatus,
                                queuedCount = queuedAutoDownloads.size,
                                onRunQueueNow = { streamController.triggerScheduledDownloadSweep(ignoreConstraints = true) },
                                onOpenSettings = onOpenSettings,
                                hPad = hPad
                            )
                        }

                        item(key = "offline_summary") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colors.surface)
                                    .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AppIcons.CloudDone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colors.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(CadenceSpacing.md))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${downloadedEpisodes.size + downloadedStreams.size} Offline File(s)",
                                        style = MaterialTheme.typography.subtitle1,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Storage used: ${TextNormalizer.formatFileSize(totalBytes)} • ${if (settings.podcastDownloadWifiOnly) "Wi-Fi only" else "Wi-Fi & Cellular"}",
                                        style = MaterialTheme.typography.caption.tabular(),
                                        color = ext.subtleText
                                    )
                                }
                                if (downloadedEpisodes.isNotEmpty() || downloadedStreams.isNotEmpty()) {
                                    TextButton(
                                        onClick = { confirmClearOfflineDialog = true },
                                        modifier = Modifier.testTag("offline_clear_all_btn")
                                    ) {
                                        SingleLineButtonLabel("Clear All", color = MaterialTheme.colors.error)
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        }

                        if (queuedAutoDownloads.isNotEmpty()) {
                            item(key = "offline_sched_hdr") {
                                StreamSectionHeader(
                                    title = "Scheduled Auto-Downloads (${queuedAutoDownloads.size})",
                                    hPad = hPad,
                                    trailingActionLabel = "Run Queue",
                                    onTrailingAction = { streamController.triggerScheduledDownloadSweep(ignoreConstraints = false) },
                                    onDoubleTapToTop = ::scrollToTop
                                )
                            }
                            items(queuedAutoDownloads, key = { "sched_ep_${it.episodeKey}" }) { ep ->
                                val showTitle = podcastTitleByFeed[ep.feedUrl].orEmpty()
                                PodcastEpisodeRow(
                                    episode = ep,
                                    podcastTitle = showTitle,
                                    isPlayingCurrent = currentTrackId == StreamRepository.transientTrackIdForKey(ep.episodeKey),
                                    downloadProgress = downloadProgress[ep.episodeKey],
                                    onPlay = { streamController.playEpisode(ep, null, queuedAutoDownloads) },
                                    onQueueNext = { streamController.queueEpisodeNext(ep) },
                                    onDownload = { streamController.downloadEpisode(ep, showTitle) },
                                    onCancelDownload = { streamController.cancelDownload(ep.episodeKey) },
                                    onDeleteDownload = { streamController.deleteEpisodeDownload(ep) },
                                    onTogglePlayed = { streamController.toggleEpisodePlayed(ep) },
                                    onToggleFavorite = { streamController.toggleEpisodeLiked(ep) },
                                    onScheduleDownload = { scheduleDialogEpisode = ep },
                                    onCancelSchedule = { streamController.cancelScheduledAutoDownload(ep) },
                                    onShowNotes = { readerEpisode = ep }
                                )
                            }
                        }

                        if (activeDownloads.isNotEmpty()) {
                            item(key = "offline_active_hdr") {
                                StreamSectionHeader("Downloading (${activeDownloads.size})", hPad, onDoubleTapToTop = ::scrollToTop)
                            }
                            items(activeDownloads, key = { "dl_act_${it.itemKey}" }) { prog ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colors.surface)
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(prog.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.subtitle2)
                                        Spacer(Modifier.height(4.dp))
                                        if (prog.fraction >= 0f) {
                                            LinearProgressIndicator(progress = prog.fraction, modifier = Modifier.fillMaxWidth().height(3.dp))
                                        } else {
                                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(3.dp))
                                        }
                                        val bytesLabel = if (prog.totalBytes > 0L) {
                                            "${TextNormalizer.formatFileSize(prog.bytesDownloaded)} / ${TextNormalizer.formatFileSize(prog.totalBytes)}"
                                        } else {
                                            TextNormalizer.formatFileSize(prog.bytesDownloaded)
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(bytesLabel, style = MaterialTheme.typography.caption.tabular(), color = ext.subtleText)
                                    }
                                    IconButton(onClick = { streamController.cancelDownload(prog.itemKey) }) {
                                        Icon(Icons.Default.Close, contentDescription = "Cancel download", tint = MaterialTheme.colors.error)
                                    }
                                }
                                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            }
                        }

                        if (downloadedEpisodes.isNotEmpty()) {
                            item(key = "offline_ep_hdr") {
                                StreamSectionHeader("Downloaded Episodes (${downloadedEpisodes.size})", hPad, onDoubleTapToTop = ::scrollToTop)
                            }
                            items(downloadedEpisodes, key = { "off_ep_${it.episodeKey}" }) { ep ->
                                val tid = StreamRepository.transientTrackIdForKey(ep.episodeKey)
                                val showTitle = podcastTitleByFeed[ep.feedUrl].orEmpty()
                                PodcastEpisodeRow(
                                    episode = ep,
                                    podcastTitle = showTitle,
                                    isPlayingCurrent = currentTrackId == tid,
                                    downloadProgress = downloadProgress[ep.episodeKey],
                                    onPlay = { streamController.playEpisode(ep, null, downloadedEpisodes) },
                                    onQueueNext = { streamController.queueEpisodeNext(ep) },
                                    onDownload = { streamController.downloadEpisode(ep, showTitle) },
                                    onCancelDownload = { streamController.cancelDownload(ep.episodeKey) },
                                    onDeleteDownload = { streamController.deleteEpisodeDownload(ep) },
                                    onTogglePlayed = { streamController.toggleEpisodePlayed(ep) },
                                    onToggleFavorite = { streamController.toggleEpisodeLiked(ep) },
                                    onShowNotes = { readerEpisode = ep }
                                )
                            }
                        }

                        if (downloadedStreams.isNotEmpty()) {
                            item(key = "offline_st_hdr") {
                                StreamSectionHeader("Downloaded Audio URLs (${downloadedStreams.size})", hPad, onDoubleTapToTop = ::scrollToTop)
                            }
                            items(downloadedStreams, key = { "off_st_${it.streamUrl}" }) { item ->
                                val tid = StreamRepository.transientTrackIdForKey(item.streamUrl)
                                StreamHistoryRow(
                                    item = item,
                                    isPlayingCurrent = currentTrackId == tid,
                                    downloadProgress = downloadProgress[item.streamUrl],
                                    onPlay = { streamController.playStreamHistoryItem(item) },
                                    onDownload = { streamController.downloadStreamUrl(item.streamUrl, item.title) },
                                    onCancelDownload = { streamController.cancelDownload(item.streamUrl) },
                                    onDeleteDownload = { streamController.deleteStreamDownload(item) },
                                    onTogglePin = { streamController.toggleStreamPinned(item) },
                                    onDelete = { streamController.deleteStreamHistoryItem(item) }
                                )
                            }
                        }

                        if (activeDownloads.isEmpty() && downloadedEpisodes.isEmpty() && downloadedStreams.isEmpty() && queuedAutoDownloads.isEmpty()) {
                            item(key = "offline_empty") {
                                EmptyStateView(
                                    title = "No Offline Downloads Yet",
                                    subtitle = "Download or schedule podcast episodes, or paste an audio URL above to listen offline.",
                                    actionLabel = "Paste & Focus URL",
                                    onAction = { requestFocusTick++ },
                                    icon = AppIcons.FileDownload
                                )
                            }
                        }
                    }
                }
            }

            // Bottom FAB: One tap scrolls to top & opens focused search/URL entry bar; long press shows full-screen add actions.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colors.primary,
                    contentColor = MaterialTheme.colors.onPrimary,
                    elevation = if (ext.isLiteSpeed) 0.dp else 6.dp,
                    modifier = Modifier
                        .size(56.dp)
                        .minimumInteractiveComponentSize()
                        .cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
                        .clip(CircleShape)
                        .combinedClickable(
                            onClick = { requestFocusTick++ },
                            onClickLabel = stringResource(R.string.stream_add_url),
                            onLongClickLabel = "URL quick actions",
                            onLongClick = {
                                if (gesturePrefs.hapticFeedback) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                fabMenuOpen = true
                            }
                        )
                        .testTag("stream_add_url_fab")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.stream_add_url),
                            tint = MaterialTheme.colors.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                DropdownMenu(expanded = fabMenuOpen, onDismissRequest = { fabMenuOpen = false }) {
                    DropdownMenuItem(onClick = { fabMenuOpen = false; requestFocusTick++ }) {
                        Text("Focus URL & Search Bar")
                    }
                    DropdownMenuItem(onClick = { fabMenuOpen = false; pasteFromClipboardAndFocus(autoRun = true) }) {
                        Text("Paste & Open Clipboard URL")
                    }
                    DropdownMenuItem(onClick = { fabMenuOpen = false; showSubscribeRssDialog = true }) {
                        Text("Subscribe Podcast RSS Feed…")
                    }
                    DropdownMenuItem(onClick = { fabMenuOpen = false; showAddRadioDialog = true }) {
                        Text("Add Custom Radio Station…")
                    }
                    DropdownMenuItem(onClick = { fabMenuOpen = false; onOpenSettings() }) {
                        Text("Stream & Podcast Settings…")
                    }
                }
            }
        }
    }

    if (showAddRadioDialog) {
        AddCustomRadioDialog(
            initialUrl = if (isUrlInput) query else "",
            onConfirm = { name, url, genre, playNow ->
                streamController.addCustomRadioStation(name, url, genre, playNow = playNow)
            },
            onDismiss = { showAddRadioDialog = false }
        )
    }

    if (showSubscribeRssDialog) {
        SubscribeRssUrlDialog(
            initialUrl = if (isUrlInput) query else "",
            onConfirm = { feedUrl, autoDownload ->
                streamController.subscribeRssFeed(feedUrl, enableAutoDownload = autoDownload)
            },
            onDismiss = { showSubscribeRssDialog = false }
        )
    }

    readerEpisode?.let { ep ->
        val showTitle = podcastTitleByFeed[ep.feedUrl].orEmpty()
        val liveEp = resolvedRecentEpisodes.firstOrNull { it.episodeKey == ep.episodeKey } ?: ep
        PodcastEpisodeReaderDialog(
            episode = liveEp,
            podcastTitle = showTitle,
            isPlayingCurrent = playback.currentTrack?.id == StreamRepository.transientTrackIdForKey(ep.episodeKey),
            onPlay = { streamController.playEpisode(liveEp, null, resolvedRecentEpisodes) },
            onPlayAtMs = { pos -> streamController.playOrSeekEpisodeAt(liveEp, pos, null, resolvedRecentEpisodes) },
            onToggleFavorite = { streamController.toggleEpisodeLiked(liveEp) },
            onDownload = { streamController.downloadEpisode(liveEp, showTitle) },
            onScheduleDownload = {
                readerEpisode = null
                scheduleDialogEpisode = liveEp
            },
            onQueueNext = { streamController.queueEpisodeNext(liveEp) },
            onDismiss = { readerEpisode = null }
        )
    }

    scheduleDialogEpisode?.let { ep ->
        ScheduleDownloadDialog(
            episode = ep,
            wifiOnly = settings.podcastDownloadWifiOnly,
            batterySaverPaused = policyStatus.isBatterySaverPaused,
            scheduleLabel = settings.podcastAutoDownloadScheduleMode.label,
            onQueueAutoDownload = { streamController.scheduleEpisodeAutoDownload(ep) },
            onDownloadNow = { streamController.downloadEpisode(ep, podcastTitleByFeed[ep.feedUrl].orEmpty()) },
            onDismiss = { scheduleDialogEpisode = null }
        )
    }

    if (confirmClearOfflineDialog) {
        AlertDialog(
            onDismissRequest = { confirmClearOfflineDialog = false },
            title = { Text("Clear Offline Downloads?") },
            text = { Text("Deletes all downloaded podcast episodes and saved offline audio streams from storage.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClearOfflineDialog = false
                        streamController.clearAllOfflineDownloads()
                    },
                    elevation = cadenceButtonElevation()
                ) {
                    SingleLineButtonLabel("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearOfflineDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
internal fun StreamPodcastShelfCard(
    podcast: PodcastEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    Column(
        modifier = modifier
            .width(126.dp)
            .clip(RoundedCornerShape(CadenceRadius.md))
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        TrackArtwork(
            artworkUri = podcast.artworkUrl,
            contentUri = null,
            contentDescription = podcast.title,
            placeholderKind = ArtworkKind.ALBUM,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(CadenceRadius.md))
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = podcast.title,
            style = MaterialTheme.typography.body2,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = podcast.author.ifBlank { podcast.category.ifBlank { "Podcast" } },
            style = MaterialTheme.typography.caption,
            color = ext.subtleText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StreamDiscoverPodcastCard(
    item: DiscoveredPodcast,
    isSubscribed: Boolean,
    onClick: () -> Unit,
    onToggleSubscribe: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    Column(
        modifier = Modifier
            .width(128.dp)
            .clip(RoundedCornerShape(CadenceRadius.md))
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Box {
            TrackArtwork(
                artworkUri = item.artworkUrl,
                contentUri = null,
                contentDescription = item.title,
                placeholderKind = ArtworkKind.ALBUM,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(CadenceRadius.md))
            )
            Surface(
                shape = CircleShape,
                color = if (isSubscribed) MaterialTheme.colors.primary else MaterialTheme.colors.surface.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(30.dp)
                    .clickable(onClick = onToggleSubscribe)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isSubscribed) AppIcons.Bookmark else AppIcons.BookmarkAdd,
                        contentDescription = if (isSubscribed) "Unsubscribe" else "Subscribe",
                        tint = if (isSubscribed) MaterialTheme.colors.onPrimary else MaterialTheme.colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.body2,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = item.author.ifBlank { item.genre },
            style = MaterialTheme.typography.caption,
            color = ext.subtleText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun StreamRadioShelfCard(
    station: RadioStationEntity,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    Column(
        modifier = modifier
            .width(126.dp)
            .clip(RoundedCornerShape(CadenceRadius.md))
            .clickable(onClick = onPlay)
            .padding(4.dp)
    ) {
        Box {
            if (!station.artworkUrl.isNullOrBlank()) {
                TrackArtwork(
                    artworkUri = station.artworkUrl,
                    contentUri = null,
                    contentDescription = station.name,
                    placeholderKind = ArtworkKind.ARTIST,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(CadenceRadius.md))
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(CadenceRadius.md),
                    color = ext.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(AppIcons.Radio, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(36.dp))
                    }
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colors.primary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(30.dp)
                    .clickable(onClick = onPlay)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) AppIcons.GraphicEq else Icons.Default.PlayArrow,
                        contentDescription = "Play ${station.name}",
                        tint = MaterialTheme.colors.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = station.name,
            style = MaterialTheme.typography.body2,
            fontWeight = FontWeight.SemiBold,
            color = if (isPlaying) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = station.genre.ifBlank { station.country.ifBlank { "Live Radio" } },
            style = MaterialTheme.typography.caption,
            color = ext.subtleText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
