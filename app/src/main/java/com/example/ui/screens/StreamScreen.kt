package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.Divider
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.util.TextNormalizer
import com.example.data.db.PodcastEntity
import com.example.data.db.PodcastEpisodeEntity
import com.example.data.db.STREAM_KIND_TAG_PREFIX
import com.example.data.db.StreamDownloadStatus
import com.example.data.db.TrackEntity
import com.example.data.stream.ITUNES_PODCAST_GENRES
import com.example.data.stream.StreamRepository
import com.example.player.SleepTimerState
import com.example.ui.components.ArtworkKind
import com.example.ui.components.CadenceButtonDefaults
import com.example.ui.components.CadenceCollectionCard
import com.example.ui.components.CadenceFilterChip
import com.example.ui.components.CadenceInlineSearchBar
import com.example.ui.components.CadenceStringTabStrip
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LocalGesturePrefs
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.cadenceDoubleTapHeaderToTop
import com.example.ui.components.cadenceHorizontalTabSwipe
import com.example.ui.components.cadencePressScale
import com.example.ui.icons.AppIcons
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.cadenceButtonElevation
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.StreamUrlActionMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val STREAM_SUBTABS = listOf("All", "Podcasts", "Radio", "Offline")
private val RADIO_SORT_OPTIONS = listOf(
    "clickcount" to "Popular",
    "votes" to "Top Voted",
    "bitrate" to "Highest Bitrate"
)

private data class StreamShowContextTarget(
    val feedUrl: String,
    val title: String,
    val subtitle: String,
    val artworkUrl: String?,
    val isSubscribed: Boolean,
    val unreadCount: Int,
    val podcast: PodcastEntity? = null
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun StreamScreen(
    viewModel: MainViewModel,
    onOpenPodcastDetail: (feedUrl: String) -> Unit,
    onOpenSettings: () -> Unit = {},
    onTrackMore: (TrackEntity) -> Unit = {},
    onOpenSleepTimer: () -> Unit = {},
    onOpenNowPlaying: () -> Unit = {},
    initialTab: Int = 0
) {
    val streamController = viewModel.streamController
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val searchFocusRequester = remember { FocusRequester() }
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, STREAM_SUBTABS.lastIndex)) }
    var requestFocusTick by remember { mutableIntStateOf(0) }
    var podcastsCardMode by rememberSaveable { mutableStateOf(false) }
    var radioCardMode by rememberSaveable { mutableStateOf(false) }
    var offlineCardMode by rememberSaveable { mutableStateOf(false) }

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
    val progress by viewModel.playbackProgress.collectAsStateWithLifecycle()
    val sleepTimerState by (viewModel.container.sleepTimerController?.state
        ?: remember { MutableStateFlow(SleepTimerState()) })
        .collectAsStateWithLifecycle()

    var showAddRadioDialog by remember { mutableStateOf(false) }
    var showSubscribeRssDialog by remember { mutableStateOf(false) }
    var showRadioSortDialog by remember { mutableStateOf(false) }
    var showCategoryBrowserDialog by remember { mutableStateOf(false) }
    var showOpmlDialog by remember { mutableStateOf(false) }
    var readerEpisode by remember { mutableStateOf<PodcastEpisodeEntity?>(null) }
    var scheduleDialogEpisode by remember { mutableStateOf<PodcastEpisodeEntity?>(null) }
    var confirmClearOfflineDialog by remember { mutableStateOf(false) }
    var contextShowTarget by remember { mutableStateOf<StreamShowContextTarget?>(null) }
    var showSettingsPodcast by remember { mutableStateOf<PodcastEntity?>(null) }
    var fabMenuOpen by remember { mutableStateOf(false) }

    val importOpmlLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val xml = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                    }.getOrDefault("")
                }
                if (xml.isBlank()) {
                    viewModel.showMessage("Could not read selected OPML file.")
                } else {
                    streamController.importOpmlXml(xml)
                }
            }
        }
    }

    val exportOpmlLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/x-opml")) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val xml = streamController.buildSubscribedOpmlXml()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(xml.toByteArray(Charsets.UTF_8))
                        } != null
                    }.getOrDefault(false)
                }
                viewModel.showMessage(if (ok) "Exported podcast OPML subscriptions." else "Failed to write OPML file.")
            }
        }
    }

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
    val podcastByFeed = remember(subscribedPodcasts) {
        subscribedPodcasts.associateBy { it.feedUrl }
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
    val unplayedCountByFeed = remember(resolvedRecentEpisodes) {
        resolvedRecentEpisodes.groupBy { it.feedUrl }.mapValues { (_, list) -> list.count { !it.isPlayed } }
    }
    val newEpisodes = remember(resolvedRecentEpisodes) {
        resolvedRecentEpisodes.filter { !it.isPlayed }
    }
    val inProgressEpisodes = remember(resolvedRecentEpisodes) {
        resolvedRecentEpisodes.filter { it.resumePositionMs > 2_000L && !it.isPlayed }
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

    fun episodeMoreAction(ep: PodcastEpisodeEntity) {
        val pod = podcastByFeed[ep.feedUrl]
        onTrackMore(StreamRepository.episodeToTransientTrack(ep, pod, podcastTitleByFeed[ep.feedUrl].orEmpty()))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .testTag("stream_screen")
    ) {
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
                    0 -> { // ALL TAB (Editorial Home-style Stream Hub reusing shared components)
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
                                    val podSub = "${item.author} • ${item.genre}"
                                    val unread = unplayedCountByFeed[item.feedUrl] ?: 0
                                    PodcastShowRow(
                                        title = item.title,
                                        subtitle = podSub,
                                        artworkUrl = item.artworkUrl,
                                        isSubscribed = item.feedUrl in subscribedFeedSet,
                                        unreadCount = unread,
                                        onClick = {
                                            streamController.openPodcastAndRefresh(item.feedUrl, item.artworkUrl)
                                            onOpenPodcastDetail(item.feedUrl)
                                        },
                                        onToggleSubscribe = { streamController.subscribeDiscoveredPodcast(item) },
                                        onMoreClick = {
                                            contextShowTarget = StreamShowContextTarget(
                                                feedUrl = item.feedUrl,
                                                title = item.title,
                                                subtitle = podSub,
                                                artworkUrl = item.artworkUrl,
                                                isSubscribed = item.feedUrl in subscribedFeedSet,
                                                unreadCount = unread,
                                                podcast = podcastByFeed[item.feedUrl]
                                            )
                                        }
                                    )
                                }
                            }
                            if (radioSearchResults.isNotEmpty()) {
                                item(key = "all_sr_rad_hdr") {
                                    StreamSectionHeader("Live Radio (${radioSearchResults.size})", hPad, onDoubleTapToTop = ::scrollToTop)
                                }
                                items(radioSearchResults.take(8), key = { "all_sr_rad_${it.stationKey}" }) { station ->
                                    val tid = StreamRepository.transientTrackIdForKey(station.stationKey)
                                    val isFav = station.stationKey in favoriteStationKeys
                                    RadioStationRow(
                                        station = station,
                                        isPlayingCurrent = currentTrackId == tid,
                                        isFavorite = isFav,
                                        onPlay = { streamController.playRadioStation(station) },
                                        onToggleFavorite = { streamController.toggleRadioFavorite(station) },
                                        onMoreClick = { onTrackMore(StreamRepository.radioToTransientTrack(station.copy(isFavorite = isFav))) }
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
                                        onDelete = { streamController.deleteStreamHistoryItem(item) },
                                        onMoreClick = { onTrackMore(StreamRepository.streamHistoryToTransientTrack(item)) }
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
                            val favStations = savedRadioStations.filter { it.isFavorite }
                            val activeTrack = playback.currentTrack
                            val isActiveStream = activeTrack != null &&
                                StreamRepository.extractStreamTag(activeTrack.customTags, STREAM_KIND_TAG_PREFIX) != null
                            val heroHeadlinePool = if (newEpisodes.isNotEmpty()) newEpisodes else resolvedRecentEpisodes

                            // 1. Editorial Hero Header (matches HomeScreen header)
                            item(key = "all_vitrin_hero") {
                                StreamVitrinHeroHeader(
                                    followedShowsCount = subscribedPodcasts.size,
                                    newEpisodesCount = newEpisodes.size,
                                    favoriteRadioCount = favStations.size,
                                    offlineCount = downloadedEpisodes.size + downloadedStreams.size,
                                    isStreamPlaying = playback.isPlaying && isActiveStream,
                                    sleepTimerState = sleepTimerState,
                                    hPad = hPad,
                                    onPlayNewEpisodes = {
                                        when {
                                            heroHeadlinePool.isNotEmpty() ->
                                                streamController.playEpisodeList(heroHeadlinePool, podcastsByFeed = podcastByFeed)
                                            favStations.isNotEmpty() ->
                                                streamController.playRadioStation(favStations.first())
                                            downloadedEpisodes.isNotEmpty() ->
                                                streamController.playEpisodeList(downloadedEpisodes, podcastsByFeed = podcastByFeed)
                                            else -> showSubscribeRssDialog = true
                                        }
                                    },
                                    onOpenAddFeedOrRadio = { showSubscribeRssDialog = true },
                                    onOpenSleepTimer = onOpenSleepTimer,
                                    onOpenOpmlMenu = { showOpmlDialog = true },
                                    onDoubleTapToTop = ::scrollToTop
                                )
                            }

                            // 2. Full-Width Frameless Spotlight Row (active stream or top resume/new episode)
                            val spotlightEp = inProgressEpisodes.firstOrNull() ?: heroHeadlinePool.firstOrNull()
                            val spotlightRadio = if (spotlightEp == null) favStations.firstOrNull() ?: discoverRadioStations.firstOrNull() else null
                            if (isActiveStream && activeTrack != null) {
                                item(key = "all_vitrin_spotlight") {
                                    val progFrac = if (progress.durationMs > 0L) {
                                        (progress.positionMs.toFloat() / progress.durationMs.toFloat()).coerceIn(0f, 1f)
                                    } else null
                                    val (fmt, sub) = TrackEntitySpotlightMeta(activeTrack)
                                    StreamVitrinSpotlightRow(
                                        overline = (if (playback.isPlaying) "Now Streaming" else "Paused") + " • $fmt",
                                        title = TextNormalizer.stripUrlsForDisplay(activeTrack.title, true),
                                        subtitle = sub,
                                        artworkUri = activeTrack.artworkUri,
                                        isPlayingCurrent = playback.isPlaying,
                                        progressFraction = progFrac,
                                        hPad = hPad,
                                        onOpen = onOpenNowPlaying,
                                        onTogglePlay = { viewModel.container.playerConnection.togglePlayPause() },
                                        onMoreClick = { onTrackMore(activeTrack) }
                                    )
                                }
                            } else if (spotlightEp != null) {
                                item(key = "all_vitrin_spotlight") {
                                    val showTitle = podcastTitleByFeed[spotlightEp.feedUrl].orEmpty().ifBlank { "Podcast Episode" }
                                    val durText = if (spotlightEp.durationMs > 0L) TextNormalizer.formatDuration(spotlightEp.durationMs) else ""
                                    val progFrac = if (spotlightEp.durationMs > 0L && spotlightEp.resumePositionMs > 2_000L) {
                                        (spotlightEp.resumePositionMs.toFloat() / spotlightEp.durationMs.toFloat()).coerceIn(0f, 1f)
                                    } else null
                                    StreamVitrinSpotlightRow(
                                        overline = if (progFrac != null) "Resume Episode" else "Up Next Episode",
                                        title = spotlightEp.title,
                                        subtitle = listOf(showTitle, durText).filter { it.isNotBlank() }.joinToString(" • "),
                                        artworkUri = spotlightEp.artworkUrl ?: podcastByFeed[spotlightEp.feedUrl]?.artworkUrl,
                                        isPlayingCurrent = false,
                                        progressFraction = progFrac,
                                        hPad = hPad,
                                        onOpen = { readerEpisode = spotlightEp },
                                        onTogglePlay = {
                                            streamController.playEpisode(spotlightEp, podcastByFeed[spotlightEp.feedUrl], heroHeadlinePool)
                                        },
                                        onMoreClick = { episodeMoreAction(spotlightEp) }
                                    )
                                }
                            } else if (spotlightRadio != null) {
                                item(key = "all_vitrin_spotlight") {
                                    val isFav = spotlightRadio.stationKey in favoriteStationKeys
                                    StreamVitrinSpotlightRow(
                                        overline = "Featured Live Radio",
                                        title = spotlightRadio.name,
                                        subtitle = listOf(spotlightRadio.genre, spotlightRadio.country).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "Internet Radio" },
                                        artworkUri = spotlightRadio.artworkUrl,
                                        isPlayingCurrent = false,
                                        progressFraction = null,
                                        hPad = hPad,
                                        onOpen = { streamController.playRadioStation(spotlightRadio) },
                                        onTogglePlay = { streamController.playRadioStation(spotlightRadio) },
                                        onMoreClick = { onTrackMore(StreamRepository.radioToTransientTrack(spotlightRadio.copy(isFavorite = isFav))) }
                                    )
                                }
                            }

                            // 3. 2x2 Quick Action Tiles (New Episodes, Liked, Offline Ready, Auto-DL Queue)
                            item(key = "all_vitrin_quick_grid") {
                                StreamVitrinQuickGrid(
                                    newEpisodesCount = newEpisodes.size,
                                    likedEpisodesCount = likedEpisodes.size,
                                    offlineFilesCount = downloadedEpisodes.size + downloadedStreams.size,
                                    scheduledCount = queuedAutoDownloads.size,
                                    hPad = hPad,
                                    onOpenNewEpisodes = {
                                        if (heroHeadlinePool.isNotEmpty()) {
                                            selectedTab = 1
                                        } else {
                                            showCategoryBrowserDialog = true
                                        }
                                    },
                                    onPlayLikedEpisodes = {
                                        if (likedEpisodes.isNotEmpty()) {
                                            streamController.playEpisodeList(likedEpisodes, podcastsByFeed = podcastByFeed)
                                        } else {
                                            viewModel.showMessage("Like any podcast episode to build your Favorites queue.")
                                        }
                                    },
                                    onOpenOfflineTab = { selectedTab = 3 },
                                    onRunOrViewSchedule = {
                                        if (queuedAutoDownloads.isNotEmpty()) {
                                            selectedTab = 3
                                        } else {
                                            onOpenSettings()
                                        }
                                    }
                                )
                            }

                            // 4. Subscribed Shows Carousel (using CadenceCollectionCard)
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
                                                val unread = unplayedCountByFeed[pod.feedUrl] ?: 0
                                                val subText = pod.author.ifBlank { pod.category.ifBlank { "Podcast" } }
                                                val triggerShowCtx = {
                                                    contextShowTarget = StreamShowContextTarget(
                                                        feedUrl = pod.feedUrl,
                                                        title = pod.title,
                                                        subtitle = subText,
                                                        artworkUrl = pod.artworkUrl,
                                                        isSubscribed = pod.isSubscribed,
                                                        unreadCount = unread,
                                                        podcast = pod
                                                    )
                                                }
                                                CadenceCollectionCard(
                                                    title = pod.title,
                                                    subtitle = subText,
                                                    artworkUri = pod.artworkUrl,
                                                    placeholderKind = ArtworkKind.ALBUM,
                                                    badgeText = if (unread > 0) "$unread new" else null,
                                                    onClick = { onOpenPodcastDetail(pod.feedUrl) },
                                                    onLongClick = triggerShowCtx,
                                                    onMoreClick = triggerShowCtx,
                                                    modifier = Modifier.width(136.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 5. Favorite Radio Stations Carousel (using TrackCardGridItem via RadioStationRow)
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
                                                RadioStationRow(
                                                    station = station,
                                                    isPlayingCurrent = currentTrackId == tid,
                                                    isFavorite = true,
                                                    onPlay = { streamController.playRadioStation(station) },
                                                    onToggleFavorite = { streamController.toggleRadioFavorite(station) },
                                                    cardMode = true,
                                                    onMoreClick = { onTrackMore(StreamRepository.radioToTransientTrack(station)) },
                                                    modifier = Modifier.width(136.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 6. Continue Listening (In-Progress Episodes)
                            if (inProgressEpisodes.isNotEmpty()) {
                                item(key = "all_continue_hdr") {
                                    StreamSectionHeader(
                                        title = "Continue Listening (${inProgressEpisodes.size})",
                                        hPad = hPad,
                                        trailingActionLabel = "Play All",
                                        onTrailingAction = { streamController.playEpisodeList(inProgressEpisodes, podcastsByFeed = podcastByFeed) },
                                        onDoubleTapToTop = ::scrollToTop
                                    )
                                }
                                items(inProgressEpisodes.take(4), key = { "all_cont_${it.episodeKey}" }) { ep ->
                                    val tid = StreamRepository.transientTrackIdForKey(ep.episodeKey)
                                    val showTitle = podcastTitleByFeed[ep.feedUrl].orEmpty()
                                    PodcastEpisodeRow(
                                        episode = ep,
                                        podcastTitle = showTitle,
                                        isPlayingCurrent = currentTrackId == tid,
                                        downloadProgress = downloadProgress[ep.episodeKey],
                                        onPlay = { streamController.playEpisode(ep, podcastByFeed[ep.feedUrl], inProgressEpisodes) },
                                        onQueueNext = { streamController.queueEpisodeNext(ep) },
                                        onDownload = { streamController.downloadEpisode(ep, showTitle) },
                                        onCancelDownload = { streamController.cancelDownload(ep.episodeKey) },
                                        onDeleteDownload = { streamController.deleteEpisodeDownload(ep) },
                                        onTogglePlayed = { streamController.toggleEpisodePlayed(ep) },
                                        onToggleFavorite = { streamController.toggleEpisodeLiked(ep) },
                                        onScheduleDownload = { scheduleDialogEpisode = ep },
                                        onCancelSchedule = { streamController.cancelScheduledAutoDownload(ep) },
                                        onShowNotes = { readerEpisode = ep },
                                        onMoreClick = { episodeMoreAction(ep) }
                                    )
                                }
                            }

                            // 7. New Episodes (Unplayed) or Recent Episodes
                            if (heroHeadlinePool.isNotEmpty()) {
                                item(key = "all_recent_ep_hdr") {
                                    StreamSectionHeader(
                                        title = if (newEpisodes.isNotEmpty()) "New Episodes (${newEpisodes.size})" else "Recent Episodes",
                                        hPad = hPad,
                                        trailingActionLabel = "Play All",
                                        onTrailingAction = { streamController.playEpisodeList(heroHeadlinePool, podcastsByFeed = podcastByFeed) },
                                        onDoubleTapToTop = ::scrollToTop
                                    )
                                }
                                items(heroHeadlinePool.take(6), key = { "all_rec_ep_${it.episodeKey}" }) { ep ->
                                    val tid = StreamRepository.transientTrackIdForKey(ep.episodeKey)
                                    val showTitle = podcastTitleByFeed[ep.feedUrl].orEmpty()
                                    PodcastEpisodeRow(
                                        episode = ep,
                                        podcastTitle = showTitle,
                                        isPlayingCurrent = currentTrackId == tid,
                                        downloadProgress = downloadProgress[ep.episodeKey],
                                        onPlay = { streamController.playEpisode(ep, podcastByFeed[ep.feedUrl], heroHeadlinePool) },
                                        onQueueNext = { streamController.queueEpisodeNext(ep) },
                                        onDownload = { streamController.downloadEpisode(ep, showTitle) },
                                        onCancelDownload = { streamController.cancelDownload(ep.episodeKey) },
                                        onDeleteDownload = { streamController.deleteEpisodeDownload(ep) },
                                        onTogglePlayed = { streamController.toggleEpisodePlayed(ep) },
                                        onToggleFavorite = { streamController.toggleEpisodeLiked(ep) },
                                        onScheduleDownload = { scheduleDialogEpisode = ep },
                                        onCancelSchedule = { streamController.cancelScheduledAutoDownload(ep) },
                                        onShowNotes = { readerEpisode = ep },
                                        onMoreClick = { episodeMoreAction(ep) }
                                    )
                                }
                            }

                            // 8. Rich Visual Podcast Category Showcase + iTunes Top Podcasts Chart
                            item(key = "all_disc_pod_hdr") {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    PodcastCategoryShowcaseShelf(
                                        selectedGenreId = selectedPodcastGenreId,
                                        hPad = hPad,
                                        onSelectGenre = { genreId -> streamController.selectPodcastGenre(genreId) },
                                        onOpenAllCategories = { showCategoryBrowserDialog = true },
                                        onDoubleTapToTop = ::scrollToTop
                                    )
                                    val selectedGenreLabel = ITUNES_PODCAST_GENRES
                                        .firstOrNull { it.genreId == selectedPodcastGenreId }
                                        ?.label ?: "Top Podcasts"
                                    StreamSectionHeader(
                                        title = if (selectedPodcastGenreId == null) "Top Podcast Charts" else "$selectedGenreLabel Charts",
                                        hPad = hPad,
                                        trailingActionLabel = "Podcasts Tab",
                                        onTrailingAction = { selectedTab = 1 },
                                        onDoubleTapToTop = ::scrollToTop
                                    )
                                    if (discoverPodcasts.isNotEmpty()) {
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = hPad, vertical = CadenceSpacing.sm),
                                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                        ) {
                                            itemsIndexed(discoverPodcasts.take(15), key = { _, p -> "all_disc_pod_card_${p.feedUrl}" }) { rankIdx, pod ->
                                                val isSub = pod.feedUrl in subscribedFeedSet
                                                val subText = pod.author.ifBlank { pod.genre }
                                                val triggerCtx = {
                                                    contextShowTarget = StreamShowContextTarget(
                                                        feedUrl = pod.feedUrl,
                                                        title = pod.title,
                                                        subtitle = subText,
                                                        artworkUrl = pod.artworkUrl,
                                                        isSubscribed = isSub,
                                                        unreadCount = unplayedCountByFeed[pod.feedUrl] ?: 0,
                                                        podcast = podcastByFeed[pod.feedUrl]
                                                    )
                                                }
                                                val chartBadge = if (isSub) "Following" else "#${rankIdx + 1}"
                                                CadenceCollectionCard(
                                                    title = pod.title,
                                                    subtitle = subText,
                                                    artworkUri = pod.artworkUrl,
                                                    placeholderKind = ArtworkKind.ALBUM,
                                                    badgeText = chartBadge,
                                                    isHighlighted = isSub,
                                                    onClick = {
                                                        streamController.openPodcastAndRefresh(pod.feedUrl, pod.artworkUrl)
                                                        onOpenPodcastDetail(pod.feedUrl)
                                                    },
                                                    onLongClick = triggerCtx,
                                                    onMoreClick = triggerCtx,
                                                    modifier = Modifier.width(136.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 9. Radio Browser Popular Live Stations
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
                                    val isFav = station.stationKey in favoriteStationKeys
                                    RadioStationRow(
                                        station = station,
                                        isPlayingCurrent = currentTrackId == tid,
                                        isFavorite = isFav,
                                        onPlay = { streamController.playRadioStation(station) },
                                        onToggleFavorite = { streamController.toggleRadioFavorite(station) },
                                        onMoreClick = { onTrackMore(StreamRepository.radioToTransientTrack(station.copy(isFavorite = isFav))) }
                                    )
                                }
                            }

                            // 10. Recent Direct Stream URLs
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
                                        onDelete = { streamController.deleteStreamHistoryItem(item) },
                                        onMoreClick = { onTrackMore(StreamRepository.streamHistoryToTransientTrack(item)) }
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
                        item(key = "pod_toolbar") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .cadenceDoubleTapHeaderToTop(
                                        enabled = gesturePrefs.doubleTapHeaderScrollTop,
                                        hapticFeedback = gesturePrefs.hapticFeedback,
                                        onDoubleTapToTop = ::scrollToTop
                                    )
                                    .padding(start = hPad, end = CadenceSpacing.xs, top = CadenceSpacing.xs, bottom = CadenceSpacing.xs),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${subscribedPodcasts.size} followed • ${newEpisodes.size} new ep.",
                                    style = MaterialTheme.typography.caption.tabular(),
                                    color = ext.subtleText,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { streamController.refreshAllSubscribedPodcasts() },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("podcasts_refresh_btn")
                                ) {
                                    Icon(AppIcons.Sync, contentDescription = "Refresh All Podcasts")
                                }
                                IconButton(
                                    onClick = { podcastsCardMode = !podcastsCardMode },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("podcasts_view_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (podcastsCardMode) AppIcons.ViewList else AppIcons.GridView,
                                        contentDescription = if (podcastsCardMode) "Switch to List View" else "Switch to Card View"
                                    )
                                }
                            }
                            Divider(color = ext.dividerColor)
                        }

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
                            if (podcastsCardMode) {
                                items(subscribedPodcasts.chunked(2), key = { row -> "pod_sub_row_${row.first().feedUrl}" }) { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = hPad, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        row.forEach { pod ->
                                            val unread = unplayedCountByFeed[pod.feedUrl] ?: 0
                                            val subText = buildString {
                                                append(pod.author.ifBlank { pod.category.ifBlank { "Subscribed" } })
                                                if (pod.autoDownload) append(" • Auto-DL")
                                            }
                                            PodcastShowRow(
                                                title = pod.title,
                                                subtitle = subText,
                                                artworkUrl = pod.artworkUrl,
                                                isSubscribed = true,
                                                unreadCount = unread,
                                                cardMode = true,
                                                onClick = { onOpenPodcastDetail(pod.feedUrl) },
                                                onToggleSubscribe = { streamController.togglePodcastSubscription(pod.feedUrl, true, pod.title) },
                                                onMoreClick = {
                                                    contextShowTarget = StreamShowContextTarget(
                                                        feedUrl = pod.feedUrl,
                                                        title = pod.title,
                                                        subtitle = subText,
                                                        artworkUrl = pod.artworkUrl,
                                                        isSubscribed = true,
                                                        unreadCount = unread,
                                                        podcast = pod
                                                    )
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (row.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            } else {
                                items(subscribedPodcasts, key = { "pod_sub_${it.feedUrl}" }) { pod ->
                                    val unread = unplayedCountByFeed[pod.feedUrl] ?: 0
                                    val subText = buildString {
                                        append(pod.author.ifBlank { pod.category.ifBlank { "Subscribed" } })
                                        if (pod.autoDownload) append(" • Auto-Download")
                                    }
                                    PodcastShowRow(
                                        title = pod.title,
                                        subtitle = subText,
                                        artworkUrl = pod.artworkUrl,
                                        isSubscribed = true,
                                        unreadCount = unread,
                                        onClick = { onOpenPodcastDetail(pod.feedUrl) },
                                        onToggleSubscribe = { streamController.togglePodcastSubscription(pod.feedUrl, true, pod.title) },
                                        onMoreClick = {
                                            contextShowTarget = StreamShowContextTarget(
                                                feedUrl = pod.feedUrl,
                                                title = pod.title,
                                                subtitle = subText,
                                                artworkUrl = pod.artworkUrl,
                                                isSubscribed = true,
                                                unreadCount = unread,
                                                podcast = pod
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        val podTabEpisodes = if (newEpisodes.isNotEmpty()) newEpisodes else resolvedRecentEpisodes
                        if (podTabEpisodes.isNotEmpty() && !showSearchResults) {
                            item(key = "pod_ep_hdr") {
                                StreamSectionHeader(
                                    title = if (newEpisodes.isNotEmpty()) "New Episodes (${newEpisodes.size})" else "Latest Episodes",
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
                            if (podcastsCardMode) {
                                items(podTabEpisodes.take(24).chunked(2), key = { row -> "pod_ep_row_${row.first().episodeKey}" }) { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = hPad, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        row.forEach { ep ->
                                            val tid = StreamRepository.transientTrackIdForKey(ep.episodeKey)
                                            val showTitle = podcastTitleByFeed[ep.feedUrl].orEmpty()
                                            PodcastEpisodeRow(
                                                episode = ep,
                                                podcastTitle = showTitle,
                                                isPlayingCurrent = currentTrackId == tid,
                                                downloadProgress = downloadProgress[ep.episodeKey],
                                                onPlay = { streamController.playEpisode(ep, podcastByFeed[ep.feedUrl], podTabEpisodes) },
                                                onQueueNext = { streamController.queueEpisodeNext(ep) },
                                                onDownload = { streamController.downloadEpisode(ep, showTitle) },
                                                onCancelDownload = { streamController.cancelDownload(ep.episodeKey) },
                                                onDeleteDownload = { streamController.deleteEpisodeDownload(ep) },
                                                onTogglePlayed = { streamController.toggleEpisodePlayed(ep) },
                                                onToggleFavorite = { streamController.toggleEpisodeLiked(ep) },
                                                onScheduleDownload = { scheduleDialogEpisode = ep },
                                                onCancelSchedule = { streamController.cancelScheduledAutoDownload(ep) },
                                                onShowNotes = { readerEpisode = ep },
                                                cardMode = true,
                                                onMoreClick = { episodeMoreAction(ep) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (row.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            } else {
                                items(podTabEpisodes.take(25), key = { "pod_ep_${it.episodeKey}" }) { ep ->
                                    val tid = StreamRepository.transientTrackIdForKey(ep.episodeKey)
                                    val showTitle = podcastTitleByFeed[ep.feedUrl].orEmpty()
                                    PodcastEpisodeRow(
                                        episode = ep,
                                        podcastTitle = showTitle,
                                        isPlayingCurrent = currentTrackId == tid,
                                        downloadProgress = downloadProgress[ep.episodeKey],
                                        onPlay = { streamController.playEpisode(ep, podcastByFeed[ep.feedUrl], podTabEpisodes) },
                                        onQueueNext = { streamController.queueEpisodeNext(ep) },
                                        onDownload = { streamController.downloadEpisode(ep, showTitle) },
                                        onCancelDownload = { streamController.cancelDownload(ep.episodeKey) },
                                        onDeleteDownload = { streamController.deleteEpisodeDownload(ep) },
                                        onTogglePlayed = { streamController.toggleEpisodePlayed(ep) },
                                        onToggleFavorite = { streamController.toggleEpisodeLiked(ep) },
                                        onScheduleDownload = { scheduleDialogEpisode = ep },
                                        onCancelSchedule = { streamController.cancelScheduledAutoDownload(ep) },
                                        onShowNotes = { readerEpisode = ep },
                                        onMoreClick = { episodeMoreAction(ep) }
                                    )
                                }
                            }
                        }

                        item(key = "pod_disc_hdr") {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (!showSearchResults) {
                                    PodcastCategoryShowcaseShelf(
                                        selectedGenreId = selectedPodcastGenreId,
                                        hPad = hPad,
                                        onSelectGenre = { streamController.selectPodcastGenre(it) },
                                        onOpenAllCategories = { showCategoryBrowserDialog = true },
                                        onDoubleTapToTop = ::scrollToTop
                                    )
                                }
                                val genreLabel = ITUNES_PODCAST_GENRES.firstOrNull { it.genreId == selectedPodcastGenreId }?.label ?: "Podcasts"
                                StreamSectionHeader(
                                    title = if (showSearchResults) "iTunes Search (${showsToShow.size})" else if (selectedPodcastGenreId == null) "Discover Podcasts" else "$genreLabel Chart",
                                    hPad = hPad,
                                    trailingActionLabel = "Add RSS",
                                    onTrailingAction = { showSubscribeRssDialog = true },
                                    onDoubleTapToTop = ::scrollToTop
                                )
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
                        } else if (podcastsCardMode) {
                            items(showsToShow.chunked(2), key = { row -> "pod_disc_row_${row.first().feedUrl}" }) { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = hPad, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    row.forEach { item ->
                                        val isSub = item.feedUrl in subscribedFeedSet
                                        val unread = unplayedCountByFeed[item.feedUrl] ?: 0
                                        val subText = "${item.author} • ${item.genre}"
                                        PodcastShowRow(
                                            title = item.title,
                                            subtitle = subText,
                                            artworkUrl = item.artworkUrl,
                                            isSubscribed = isSub,
                                            unreadCount = unread,
                                            cardMode = true,
                                            onClick = {
                                                streamController.openPodcastAndRefresh(item.feedUrl, item.artworkUrl)
                                                onOpenPodcastDetail(item.feedUrl)
                                            },
                                            onToggleSubscribe = { streamController.subscribeDiscoveredPodcast(item) },
                                            onMoreClick = {
                                                contextShowTarget = StreamShowContextTarget(
                                                    feedUrl = item.feedUrl,
                                                    title = item.title,
                                                    subtitle = subText,
                                                    artworkUrl = item.artworkUrl,
                                                    isSubscribed = isSub,
                                                    unreadCount = unread,
                                                    podcast = podcastByFeed[item.feedUrl]
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (row.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        } else {
                            items(showsToShow, key = { "pod_disc_${it.feedUrl}" }) { item ->
                                val isSub = item.feedUrl in subscribedFeedSet
                                val unread = unplayedCountByFeed[item.feedUrl] ?: 0
                                val subText = "${item.author} • ${item.genre}"
                                PodcastShowRow(
                                    title = item.title,
                                    subtitle = subText,
                                    artworkUrl = item.artworkUrl,
                                    isSubscribed = isSub,
                                    unreadCount = unread,
                                    onClick = {
                                        streamController.openPodcastAndRefresh(item.feedUrl, item.artworkUrl)
                                        onOpenPodcastDetail(item.feedUrl)
                                    },
                                    onToggleSubscribe = { streamController.subscribeDiscoveredPodcast(item) },
                                    onMoreClick = {
                                        contextShowTarget = StreamShowContextTarget(
                                            feedUrl = item.feedUrl,
                                            title = item.title,
                                            subtitle = subText,
                                            artworkUrl = item.artworkUrl,
                                            isSubscribed = isSub,
                                            unreadCount = unread,
                                            podcast = podcastByFeed[item.feedUrl]
                                        )
                                    }
                                )
                            }
                        }
                    }

                    2 -> { // RADIO TAB (Clean Library Songs-tab style toolbar + List/Card mode + Context Menus)
                        val directoryStations = if (showSearchResults) radioSearchResults else discoverRadioStations
                        val totalRadioCount = directoryStations.size + if (!showSearchResults) savedRadioStations.size else 0

                        item(key = "radio_toolbar") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .cadenceDoubleTapHeaderToTop(
                                        enabled = gesturePrefs.doubleTapHeaderScrollTop,
                                        hapticFeedback = gesturePrefs.hapticFeedback,
                                        onDoubleTapToTop = ::scrollToTop
                                    )
                                    .padding(start = hPad, end = CadenceSpacing.xs, top = CadenceSpacing.xs, bottom = CadenceSpacing.xs),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$totalRadioCount stations",
                                    style = MaterialTheme.typography.caption.tabular(),
                                    color = ext.subtleText,
                                    modifier = Modifier.weight(1f)
                                )
                                if (selectedRadioTag != "Top" || selectedRadioOrder != "clickcount") {
                                    Surface(color = ext.primaryContainer, shape = MaterialTheme.shapes.small) {
                                        Text(
                                            text = if (selectedRadioTag != "Top") selectedRadioTag else "Sorted",
                                            style = MaterialTheme.typography.overline,
                                            color = ext.onPrimaryContainer,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(6.dp))
                                }
                                IconButton(
                                    onClick = { showRadioSortDialog = true },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("radio_sort_button")
                                ) {
                                    Icon(AppIcons.Sort, contentDescription = "Sort and Filter Stations")
                                }
                                IconButton(
                                    onClick = { radioCardMode = !radioCardMode },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("radio_view_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (radioCardMode) AppIcons.ViewList else AppIcons.GridView,
                                        contentDescription = if (radioCardMode) "Switch to List View" else "Switch to Grid View"
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val pool = directoryStations.ifEmpty { savedRadioStations }
                                        if (pool.isNotEmpty()) {
                                            streamController.playRadioStation(pool.random())
                                        }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("radio_shuffle_button")
                                ) {
                                    Icon(AppIcons.Shuffle, contentDescription = "Play Random Station")
                                }
                            }
                            Divider(color = ext.dividerColor)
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
                            if (radioCardMode) {
                                items(savedRadioStations.chunked(2), key = { row -> "rad_saved_row_${row.first().stationKey}" }) { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = hPad, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        row.forEach { station ->
                                            val tid = StreamRepository.transientTrackIdForKey(station.stationKey)
                                            RadioStationRow(
                                                station = station,
                                                isPlayingCurrent = currentTrackId == tid,
                                                isFavorite = station.isFavorite,
                                                onPlay = { streamController.playRadioStation(station) },
                                                onToggleFavorite = { streamController.toggleRadioFavorite(station) },
                                                onDelete = if (station.isCustom) {
                                                    { streamController.deleteRadioStation(station) }
                                                } else null,
                                                cardMode = true,
                                                onMoreClick = { onTrackMore(StreamRepository.radioToTransientTrack(station)) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (row.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            } else {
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
                                        } else null,
                                        onMoreClick = { onTrackMore(StreamRepository.radioToTransientTrack(station)) }
                                    )
                                }
                            }
                        }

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
                        } else if (radioCardMode) {
                            items(directoryStations.chunked(2), key = { row -> "rad_dir_row_${row.first().stationKey}" }) { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = hPad, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    row.forEach { station ->
                                        val tid = StreamRepository.transientTrackIdForKey(station.stationKey)
                                        val isFav = station.stationKey in favoriteStationKeys
                                        RadioStationRow(
                                            station = station,
                                            isPlayingCurrent = currentTrackId == tid,
                                            isFavorite = isFav,
                                            onPlay = { streamController.playRadioStation(station) },
                                            onToggleFavorite = { streamController.toggleRadioFavorite(station) },
                                            cardMode = true,
                                            onMoreClick = { onTrackMore(StreamRepository.radioToTransientTrack(station.copy(isFavorite = isFav))) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (row.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        } else {
                            items(directoryStations, key = { "rad_dir_${it.stationKey}" }) { station ->
                                val tid = StreamRepository.transientTrackIdForKey(station.stationKey)
                                val isFav = station.stationKey in favoriteStationKeys
                                RadioStationRow(
                                    station = station,
                                    isPlayingCurrent = currentTrackId == tid,
                                    isFavorite = isFav,
                                    onPlay = { streamController.playRadioStation(station) },
                                    onToggleFavorite = { streamController.toggleRadioFavorite(station) },
                                    onMoreClick = { onTrackMore(StreamRepository.radioToTransientTrack(station.copy(isFavorite = isFav))) }
                                )
                            }
                        }
                    }

                    3 -> { // OFFLINE & SCHEDULE TAB (with Search Filtering, List/Card Mode & Batch Play)
                        val activeDownloads = downloadProgress.values.filter { it.status == StreamDownloadStatus.DOWNLOADING }
                        val offlineFilter = if (showSearchResults) qTrim else ""
                        val visibleQueued = if (offlineFilter.isBlank()) queuedAutoDownloads else {
                            queuedAutoDownloads.filter {
                                it.title.contains(offlineFilter, ignoreCase = true) ||
                                    podcastTitleByFeed[it.feedUrl].orEmpty().contains(offlineFilter, ignoreCase = true)
                            }
                        }
                        val visibleOfflineEps = if (offlineFilter.isBlank()) downloadedEpisodes else {
                            downloadedEpisodes.filter {
                                it.title.contains(offlineFilter, ignoreCase = true) ||
                                    podcastTitleByFeed[it.feedUrl].orEmpty().contains(offlineFilter, ignoreCase = true)
                            }
                        }
                        val visibleOfflineStreams = if (offlineFilter.isBlank()) downloadedStreams else {
                            downloadedStreams.filter {
                                it.title.contains(offlineFilter, ignoreCase = true) ||
                                    it.subtitle.contains(offlineFilter, ignoreCase = true)
                            }
                        }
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
                                    .cadenceDoubleTapHeaderToTop(
                                        enabled = gesturePrefs.doubleTapHeaderScrollTop,
                                        hapticFeedback = gesturePrefs.hapticFeedback,
                                        onDoubleTapToTop = ::scrollToTop
                                    )
                                    .padding(start = hPad, end = CadenceSpacing.xs, top = CadenceSpacing.sm, bottom = CadenceSpacing.sm),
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
                                        text = "Storage: ${TextNormalizer.formatFileSize(totalBytes)} • ${if (settings.podcastDownloadWifiOnly) "Wi-Fi only" else "Wi-Fi & Cellular"}",
                                        style = MaterialTheme.typography.caption.tabular(),
                                        color = ext.subtleText
                                    )
                                }
                                IconButton(
                                    onClick = { offlineCardMode = !offlineCardMode },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("offline_view_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (offlineCardMode) AppIcons.ViewList else AppIcons.GridView,
                                        contentDescription = if (offlineCardMode) "Switch to List View" else "Switch to Card View"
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

                        if (visibleQueued.isNotEmpty()) {
                            item(key = "offline_sched_hdr") {
                                StreamSectionHeader(
                                    title = "Scheduled Auto-Downloads (${visibleQueued.size})",
                                    hPad = hPad,
                                    trailingActionLabel = "Run Queue",
                                    onTrailingAction = { streamController.triggerScheduledDownloadSweep(ignoreConstraints = false) },
                                    onDoubleTapToTop = ::scrollToTop
                                )
                            }
                            items(visibleQueued, key = { "sched_ep_${it.episodeKey}" }) { ep ->
                                val showTitle = podcastTitleByFeed[ep.feedUrl].orEmpty()
                                PodcastEpisodeRow(
                                    episode = ep,
                                    podcastTitle = showTitle,
                                    isPlayingCurrent = currentTrackId == StreamRepository.transientTrackIdForKey(ep.episodeKey),
                                    downloadProgress = downloadProgress[ep.episodeKey],
                                    onPlay = { streamController.playEpisode(ep, podcastByFeed[ep.feedUrl], visibleQueued) },
                                    onQueueNext = { streamController.queueEpisodeNext(ep) },
                                    onDownload = { streamController.downloadEpisode(ep, showTitle) },
                                    onCancelDownload = { streamController.cancelDownload(ep.episodeKey) },
                                    onDeleteDownload = { streamController.deleteEpisodeDownload(ep) },
                                    onTogglePlayed = { streamController.toggleEpisodePlayed(ep) },
                                    onToggleFavorite = { streamController.toggleEpisodeLiked(ep) },
                                    onScheduleDownload = { scheduleDialogEpisode = ep },
                                    onCancelSchedule = { streamController.cancelScheduledAutoDownload(ep) },
                                    onShowNotes = { readerEpisode = ep },
                                    onMoreClick = { episodeMoreAction(ep) }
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

                        if (visibleOfflineEps.isNotEmpty()) {
                            item(key = "offline_ep_hdr") {
                                StreamSectionHeader(
                                    title = "Downloaded Episodes (${visibleOfflineEps.size})",
                                    hPad = hPad,
                                    trailingActionLabel = "Play All",
                                    onTrailingAction = { streamController.playEpisodeList(visibleOfflineEps, podcastsByFeed = podcastByFeed) },
                                    onDoubleTapToTop = ::scrollToTop
                                )
                            }
                            if (offlineCardMode) {
                                items(visibleOfflineEps.chunked(2), key = { row -> "off_ep_row_${row.first().episodeKey}" }) { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = hPad, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        row.forEach { ep ->
                                            val tid = StreamRepository.transientTrackIdForKey(ep.episodeKey)
                                            val showTitle = podcastTitleByFeed[ep.feedUrl].orEmpty()
                                            PodcastEpisodeRow(
                                                episode = ep,
                                                podcastTitle = showTitle,
                                                isPlayingCurrent = currentTrackId == tid,
                                                downloadProgress = downloadProgress[ep.episodeKey],
                                                onPlay = { streamController.playEpisode(ep, podcastByFeed[ep.feedUrl], visibleOfflineEps) },
                                                onQueueNext = { streamController.queueEpisodeNext(ep) },
                                                onDownload = { streamController.downloadEpisode(ep, showTitle) },
                                                onCancelDownload = { streamController.cancelDownload(ep.episodeKey) },
                                                onDeleteDownload = { streamController.deleteEpisodeDownload(ep) },
                                                onTogglePlayed = { streamController.toggleEpisodePlayed(ep) },
                                                onToggleFavorite = { streamController.toggleEpisodeLiked(ep) },
                                                onShowNotes = { readerEpisode = ep },
                                                cardMode = true,
                                                onMoreClick = { episodeMoreAction(ep) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (row.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            } else {
                                items(visibleOfflineEps, key = { "off_ep_${it.episodeKey}" }) { ep ->
                                    val tid = StreamRepository.transientTrackIdForKey(ep.episodeKey)
                                    val showTitle = podcastTitleByFeed[ep.feedUrl].orEmpty()
                                    PodcastEpisodeRow(
                                        episode = ep,
                                        podcastTitle = showTitle,
                                        isPlayingCurrent = currentTrackId == tid,
                                        downloadProgress = downloadProgress[ep.episodeKey],
                                        onPlay = { streamController.playEpisode(ep, podcastByFeed[ep.feedUrl], visibleOfflineEps) },
                                        onQueueNext = { streamController.queueEpisodeNext(ep) },
                                        onDownload = { streamController.downloadEpisode(ep, showTitle) },
                                        onCancelDownload = { streamController.cancelDownload(ep.episodeKey) },
                                        onDeleteDownload = { streamController.deleteEpisodeDownload(ep) },
                                        onTogglePlayed = { streamController.toggleEpisodePlayed(ep) },
                                        onToggleFavorite = { streamController.toggleEpisodeLiked(ep) },
                                        onShowNotes = { readerEpisode = ep },
                                        onMoreClick = { episodeMoreAction(ep) }
                                    )
                                }
                            }
                        }

                        if (visibleOfflineStreams.isNotEmpty()) {
                            item(key = "offline_st_hdr") {
                                StreamSectionHeader("Downloaded Audio URLs (${visibleOfflineStreams.size})", hPad, onDoubleTapToTop = ::scrollToTop)
                            }
                            items(visibleOfflineStreams, key = { "off_st_${it.streamUrl}" }) { item ->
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
                                    onDelete = { streamController.deleteStreamHistoryItem(item) },
                                    onMoreClick = { onTrackMore(StreamRepository.streamHistoryToTransientTrack(item)) }
                                )
                            }
                        }

                        if (activeDownloads.isEmpty() && visibleOfflineEps.isEmpty() && visibleOfflineStreams.isEmpty() && visibleQueued.isEmpty()) {
                            item(key = "offline_empty") {
                                EmptyStateView(
                                    title = if (offlineFilter.isNotBlank()) "No Offline Matches for \"$offlineFilter\"" else "No Offline Downloads Yet",
                                    subtitle = if (offlineFilter.isNotBlank()) "Try clearing the filter above to see all offline items." else "Download or schedule podcast episodes, or paste an audio URL above to listen offline.",
                                    actionLabel = if (offlineFilter.isNotBlank()) "Clear Filter" else "Paste & Focus URL",
                                    onAction = {
                                        if (offlineFilter.isNotBlank()) streamController.updateQuery("") else requestFocusTick++
                                    },
                                    icon = AppIcons.FileDownload
                                )
                            }
                        }
                    }
                }
            }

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
                    DropdownMenuItem(onClick = { fabMenuOpen = false; showOpmlDialog = true }) {
                        Text("Import / Export OPML…")
                    }
                    DropdownMenuItem(onClick = { fabMenuOpen = false; onOpenSleepTimer() }) {
                        Text("Sleep Timer…")
                    }
                    DropdownMenuItem(onClick = { fabMenuOpen = false; onOpenSettings() }) {
                        Text("Stream & Podcast Settings…")
                    }
                }
            }
        }
    }

    if (showRadioSortDialog) {
        AlertDialog(
            onDismissRequest = { showRadioSortDialog = false },
            title = { Text("Sort & Filter Radio") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Sort Order", style = MaterialTheme.typography.subtitle2, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RADIO_SORT_OPTIONS.forEach { (orderKey, label) ->
                            CadenceFilterChip(
                                selected = selectedRadioOrder == orderKey,
                                onClick = {
                                    streamController.selectRadioOrder(orderKey)
                                    showRadioSortDialog = false
                                },
                                label = label
                            )
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Text("Radio Category", style = MaterialTheme.typography.subtitle2, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CadenceFilterChip(
                            selected = selectedRadioTag == "Top",
                            onClick = {
                                streamController.selectRadioTag("Top")
                                showRadioSortDialog = false
                            },
                            label = "Top",
                            modifier = Modifier.testTag("radio_tag_top")
                        )
                        radioCategories.forEach { cat ->
                            CadenceFilterChip(
                                selected = selectedRadioTag.equals(cat.name, ignoreCase = true),
                                onClick = {
                                    streamController.selectRadioTag(cat.name)
                                    showRadioSortDialog = false
                                },
                                label = cat.name,
                                modifier = Modifier.testTag("radio_tag_${cat.name.lowercase()}")
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRadioSortDialog = false }) { Text("Done") }
            }
        )
    }

    contextShowTarget?.let { target ->
        val pod = target.podcast ?: podcastByFeed[target.feedUrl]
        PodcastShowContextMenuDialog(
            title = target.title,
            subtitle = target.subtitle,
            artworkUrl = target.artworkUrl,
            feedUrl = target.feedUrl,
            isSubscribed = pod?.isSubscribed ?: target.isSubscribed,
            unreadCount = target.unreadCount,
            onOpenShow = {
                streamController.openPodcastAndRefresh(target.feedUrl, target.artworkUrl)
                onOpenPodcastDetail(target.feedUrl)
            },
            onPlayLatest = { streamController.playShowLatest(target.feedUrl, shuffle = false, fallbackArtworkUrl = target.artworkUrl) },
            onShuffleUnplayed = { streamController.playShowLatest(target.feedUrl, shuffle = true, fallbackArtworkUrl = target.artworkUrl) },
            onToggleSubscribe = {
                if (pod == null && !target.isSubscribed) {
                    streamController.subscribeDiscoveredPodcast(
                        com.example.data.stream.DiscoveredPodcast(
                            collectionId = 0L,
                            title = target.title,
                            author = target.subtitle,
                            feedUrl = target.feedUrl,
                            artworkUrl = target.artworkUrl,
                            genre = "",
                            episodeCount = 0
                        )
                    )
                } else {
                    streamController.togglePodcastSubscription(
                        feedUrl = target.feedUrl,
                        currentlySubscribed = pod?.isSubscribed ?: target.isSubscribed,
                        fallbackTitle = target.title
                    )
                }
            },
            onSyncFeed = { streamController.refreshPodcast(target.feedUrl) },
            onOpenShowSettings = pod?.let { p -> { showSettingsPodcast = p } },
            onDownloadUnplayed = { streamController.downloadUnplayedEpisodes(target.feedUrl) },
            onQueueUnplayedSchedule = { streamController.queueUnplayedForAutoDownload(target.feedUrl) },
            onMarkAllPlayed = { streamController.setAllEpisodesPlayed(target.feedUrl, true) },
            onMarkAllUnplayed = { streamController.setAllEpisodesPlayed(target.feedUrl, false) },
            onCopyFeedUrl = {
                clipboard.setText(AnnotatedString(target.feedUrl))
                viewModel.showMessage("Copied RSS feed URL.")
            },
            onDeleteShowDownloads = if (pod != null) {
                { streamController.deleteDownloadsForPodcast(target.feedUrl, target.title) }
            } else null,
            onRemovePodcast = if (pod != null) {
                { streamController.removePodcastAndDownloads(target.feedUrl, target.title) }
            } else null,
            onDismiss = { contextShowTarget = null }
        )
    }

    showSettingsPodcast?.let { pod ->
        val showEps = resolvedRecentEpisodes.filter { it.feedUrl == pod.feedUrl }
        val dlCount = downloadedEpisodes.count { it.feedUrl == pod.feedUrl }
        PodcastSettingsDialog(
            podcast = pod,
            totalEpisodesCount = showEps.size,
            unplayedEpisodesCount = showEps.count { !it.isPlayed },
            downloadedEpisodesCount = dlCount,
            policySummary = policyStatus.pauseReason ?: if (settings.podcastDownloadWifiOnly) "Wi-Fi only • ${settings.podcastAutoDownloadScheduleMode.label}" else settings.podcastAutoDownloadScheduleMode.label,
            onSave = { autoDl, customSpd, introSec, outroSec ->
                streamController.updatePodcastSettings(pod.feedUrl, autoDl, customSpd, introSec, outroSec)
            },
            onMarkOlderPlayed = {
                val latest = showEps.firstOrNull()?.publishedAtMs ?: System.currentTimeMillis()
                streamController.markOlderEpisodesPlayed(pod.feedUrl, latest)
            },
            onMarkAllPlayed = { streamController.setAllEpisodesPlayed(pod.feedUrl, true) },
            onMarkAllUnplayed = { streamController.setAllEpisodesPlayed(pod.feedUrl, false) },
            onSyncFeed = { streamController.refreshPodcast(pod.feedUrl) },
            onDownloadUnplayed = { streamController.downloadUnplayedEpisodes(pod.feedUrl) },
            onQueueUnplayedSchedule = { streamController.queueUnplayedForAutoDownload(pod.feedUrl) },
            onDeleteShowDownloads = { streamController.deleteDownloadsForPodcast(pod.feedUrl, pod.title) },
            onRemovePodcast = { streamController.removePodcastAndDownloads(pod.feedUrl, pod.title) },
            onCopyFeedUrl = { viewModel.showMessage("Copied RSS feed URL.") },
            onDismiss = { showSettingsPodcast = null }
        )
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
            onPlay = { streamController.playEpisode(liveEp, podcastByFeed[ep.feedUrl], resolvedRecentEpisodes) },
            onPlayAtMs = { pos -> streamController.playOrSeekEpisodeAt(liveEp, pos, podcastByFeed[ep.feedUrl], resolvedRecentEpisodes) },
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

    if (showCategoryBrowserDialog) {
        PodcastCategoryBrowserDialog(
            selectedGenreId = selectedPodcastGenreId,
            subscribedCount = subscribedPodcasts.size,
            onSelectGenre = { genreId ->
                streamController.selectPodcastGenre(genreId)
                selectedTab = 1
            },
            onImportOpml = {
                importOpmlLauncher.launch(arrayOf("text/xml", "application/xml", "text/x-opml", "*/*"))
            },
            onExportOpml = {
                exportOpmlLauncher.launch("cadence-podcasts.opml")
            },
            onDismiss = { showCategoryBrowserDialog = false }
        )
    }

    if (showOpmlDialog) {
        AlertDialog(
            onDismissRequest = { showOpmlDialog = false },
            title = { Text("OPML Backup & Restore") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Import podcast feeds from an OPML file or clipboard, or export your ${subscribedPodcasts.size} subscribed show(s).",
                        style = MaterialTheme.typography.body2,
                        color = ext.subtleText
                    )
                    Button(
                        onClick = {
                            showOpmlDialog = false
                            importOpmlLauncher.launch(arrayOf("text/xml", "application/xml", "text/x-opml", "*/*"))
                        },
                        elevation = cadenceButtonElevation(),
                        modifier = Modifier.fillMaxWidth().testTag("opml_import_file_btn")
                    ) {
                        Icon(AppIcons.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        SingleLineButtonLabel("Import OPML File")
                    }
                    OutlinedButton(
                        onClick = {
                            showOpmlDialog = false
                            val clip = clipboard.getText()?.text.orEmpty()
                            streamController.importOpmlXml(clip)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("opml_import_clipboard_btn")
                    ) {
                        SingleLineButtonLabel("Import OPML from Clipboard")
                    }
                    OutlinedButton(
                        onClick = {
                            showOpmlDialog = false
                            exportOpmlLauncher.launch("cadence-podcasts.opml")
                        },
                        enabled = subscribedPodcasts.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().testTag("opml_export_file_btn")
                    ) {
                        Icon(AppIcons.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        SingleLineButtonLabel("Export OPML File")
                    }
                    TextButton(
                        onClick = {
                            showOpmlDialog = false
                            val xml = streamController.buildSubscribedOpmlXml()
                            clipboard.setText(AnnotatedString(xml))
                            viewModel.showMessage("Copied OPML XML for ${subscribedPodcasts.size} show(s).")
                        },
                        enabled = subscribedPodcasts.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SingleLineButtonLabel("Copy OPML to Clipboard")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showOpmlDialog = false }) { Text("Close") }
            }
        )
    }
}
