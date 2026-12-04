package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.db.PodcastEpisodeEntity
import com.example.data.db.StreamDownloadStatus
import com.example.data.db.TrackEntity
import com.example.data.stream.StreamRepository
import com.example.ui.components.ArtworkKind
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceButtonDefaults
import com.example.ui.components.CadenceFilterChip
import com.example.ui.components.CadenceInlineSearchBar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.TrackArtwork
import com.example.ui.icons.AppIcons
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.cadenceButtonElevation
import com.example.ui.viewmodel.MainViewModel

private enum class PodcastEpisodeSort(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    SHORTEST("Shortest"),
    LONGEST("Longest")
}

@Composable
fun PodcastDetailScreen(
    feedUrl: String,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onTrackMore: (TrackEntity) -> Unit = {},
    onOpenSleepTimer: () -> Unit = {}
) {
    BackHandler(onBack = onBack)

    val streamController = viewModel.streamController
    val podcastFlow = remember(feedUrl) { streamController.observePodcast(feedUrl) }
    val episodesFlow = remember(feedUrl) { streamController.observeEpisodes(feedUrl) }
    val podcast by podcastFlow.collectAsStateWithLifecycle(initialValue = null)
    val allEpisodes by episodesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val downloadProgress by streamController.downloadProgress.collectAsStateWithLifecycle()
    val isRefreshing by streamController.isRefreshingPodcasts.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val policyStatus by streamController.backgroundPolicyStatus.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(feedUrl) {
        streamController.openPodcastAndRefresh(feedUrl)
    }

    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg

    // 0=All, 1=Unplayed, 2=In Progress, 3=Liked, 4=Offline, 5=Scheduled
    var filterIdx by rememberSaveable { mutableIntStateOf(0) }
    var episodeSortIdx by rememberSaveable { mutableIntStateOf(0) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var episodeQuery by rememberSaveable { mutableStateOf("") }
    var episodesCardMode by rememberSaveable { mutableStateOf(false) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var expandDescription by remember { mutableStateOf(false) }
    var readerEpisode by remember { mutableStateOf<PodcastEpisodeEntity?>(null) }
    var scheduleDialogEpisode by remember { mutableStateOf<PodcastEpisodeEntity?>(null) }
    var showPodcastSettingsDialog by remember { mutableStateOf(false) }
    var overflowOpen by remember { mutableStateOf(false) }
    var confirmRemoveDialog by remember { mutableStateOf(false) }

    val activeSort = PodcastEpisodeSort.entries.getOrElse(episodeSortIdx) { PodcastEpisodeSort.NEWEST }
    val unplayedCount = remember(allEpisodes) { allEpisodes.count { !it.isPlayed } }
    val downloadedCount = remember(allEpisodes) {
        allEpisodes.count { it.downloadStatus == StreamDownloadStatus.DOWNLOADED.name }
    }

    val filteredEpisodes = remember(allEpisodes, filterIdx, activeSort, episodeQuery) {
        val statusFiltered = when (filterIdx) {
            1 -> allEpisodes.filter { !it.isPlayed }
            2 -> allEpisodes.filter { it.resumePositionMs > 2_000L && !it.isPlayed }
            3 -> allEpisodes.filter { it.isLiked }
            4 -> allEpisodes.filter { it.downloadStatus == StreamDownloadStatus.DOWNLOADED.name }
            5 -> allEpisodes.filter { it.autoDownloadQueued }
            else -> allEpisodes
        }
        val q = episodeQuery.trim()
        val queried = if (q.isBlank()) statusFiltered else {
            statusFiltered.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.description.contains(q, ignoreCase = true)
            }
        }
        when (activeSort) {
            PodcastEpisodeSort.NEWEST -> queried.sortedByDescending { it.publishedAtMs }
            PodcastEpisodeSort.OLDEST -> queried.sortedBy { it.publishedAtMs }
            PodcastEpisodeSort.SHORTEST -> queried.sortedBy { if (it.durationMs > 0L) it.durationMs else Long.MAX_VALUE }
            PodcastEpisodeSort.LONGEST -> queried.sortedByDescending { it.durationMs }
        }
    }

    val showTitle = podcast?.title?.ifBlank { "Podcast" } ?: "Loading Podcast…"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .testTag("podcast_detail_screen")
    ) {
        CadenceAdaptiveTopBar(
            title = {
                Text(
                    text = showTitle,
                    style = MaterialTheme.typography.h6,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(
                    onClick = {
                        searchOpen = !searchOpen
                        if (!searchOpen) episodeQuery = ""
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("podcast_search_toggle_btn")
                ) {
                    Icon(Icons.Default.Search, contentDescription = "Search Episodes")
                }
                IconButton(
                    onClick = { streamController.refreshPodcast(feedUrl) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("podcast_refresh_btn")
                ) {
                    Icon(AppIcons.Sync, contentDescription = "Refresh Podcast Feed")
                }
                if (podcast != null) {
                    IconButton(
                        onClick = { showPodcastSettingsDialog = true },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("podcast_settings_btn")
                    ) {
                        Icon(AppIcons.Tune, contentDescription = "Show Settings & Auto-Download")
                    }
                }
                Box {
                    IconButton(onClick = { overflowOpen = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Podcast options")
                    }
                    DropdownMenu(expanded = overflowOpen, onDismissRequest = { overflowOpen = false }) {
                        DropdownMenuItem(onClick = {
                            overflowOpen = false
                            val cur = podcast?.isSubscribed == true
                            streamController.togglePodcastSubscription(feedUrl, cur, showTitle)
                        }) {
                            Text(if (podcast?.isSubscribed == true) "Unfollow Podcast" else "Follow Podcast")
                        }
                        if (allEpisodes.isNotEmpty()) {
                            DropdownMenuItem(onClick = {
                                overflowOpen = false
                                val unplayed = allEpisodes.filter { !it.isPlayed }.ifEmpty { allEpisodes }
                                val map = podcast?.let { mapOf(it.feedUrl to it) }.orEmpty()
                                streamController.queueEpisodesNext(unplayed.take(20), podcastsByFeed = map)
                            }) {
                                Text("Queue Unplayed Next")
                            }
                            DropdownMenuItem(onClick = {
                                overflowOpen = false
                                streamController.downloadUnplayedEpisodes(feedUrl, limit = 3)
                            }) {
                                Text("Download Latest Unplayed")
                            }
                            DropdownMenuItem(onClick = {
                                overflowOpen = false
                                val latest = allEpisodes.firstOrNull()?.publishedAtMs ?: System.currentTimeMillis()
                                streamController.markOlderEpisodesPlayed(feedUrl, latest)
                            }) {
                                Text("Mark Older Episodes Played")
                            }
                            DropdownMenuItem(onClick = {
                                overflowOpen = false
                                streamController.setAllEpisodesPlayed(feedUrl, played = true)
                            }) {
                                Text("Mark All Played")
                            }
                        }
                        DropdownMenuItem(onClick = {
                            overflowOpen = false
                            onOpenSleepTimer()
                        }) {
                            Text("Sleep Timer…")
                        }
                        DropdownMenuItem(onClick = {
                            overflowOpen = false
                            clipboard.setText(AnnotatedString(feedUrl))
                            viewModel.showMessage("Copied RSS feed URL.")
                        }) {
                            Text("Copy RSS Feed URL")
                        }
                        if (downloadedCount > 0) {
                            DropdownMenuItem(onClick = {
                                overflowOpen = false
                                streamController.deleteDownloadsForPodcast(feedUrl, showTitle)
                            }) {
                                Text("Clear Show Offline Files ($downloadedCount)")
                            }
                        }
                        DropdownMenuItem(onClick = {
                            overflowOpen = false
                            confirmRemoveDialog = true
                        }) {
                            Text("Remove Podcast & Downloads", color = MaterialTheme.colors.error)
                        }
                    }
                }
            }
        )
        Divider(color = ext.dividerColor, thickness = 0.6.dp)
        if (searchOpen) {
            CadenceInlineSearchBar(
                query = episodeQuery,
                onQueryChange = { episodeQuery = it },
                placeholder = "Filter episodes by title or notes…",
                resultCount = if (episodeQuery.isNotBlank()) filteredEpisodes.size else null,
                onClose = {
                    episodeQuery = ""
                    searchOpen = false
                },
                autoFocus = true,
                inputTestTag = "podcast_episode_search_input"
            )
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
        }
        if (isRefreshing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp))
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            item(key = "podcast_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colors.surface)
                        .padding(horizontal = hPad, vertical = CadenceSpacing.lg)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TrackArtwork(
                            artworkUri = podcast?.artworkUrl,
                            contentUri = null,
                            contentDescription = showTitle,
                            placeholderKind = ArtworkKind.ALBUM,
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(CadenceRadius.md))
                        )
                        Spacer(Modifier.width(CadenceSpacing.md))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = showTitle,
                                style = MaterialTheme.typography.h6,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val authorText = podcast?.author?.takeIf { it.isNotBlank() }
                            if (authorText != null) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = authorText,
                                    style = MaterialTheme.typography.body2,
                                    color = MaterialTheme.colors.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            val speedLabel = podcast?.customSpeed?.takeIf { it > 0.25f }?.let { " • ${String.format("%.2gx", it)}" }.orEmpty()
                            val autoLabel = if (podcast?.autoDownload == true) " • Auto-DL" else ""
                            val newLabel = if (unplayedCount > 0) " • $unplayedCount new" else ""
                            Text(
                                text = "${allEpisodes.size} episodes$newLabel" +
                                    (podcast?.category?.takeIf { it.isNotBlank() }?.let { " • $it" } ?: "") +
                                    speedLabel + autoLabel,
                                style = MaterialTheme.typography.caption,
                                color = ext.subtleText
                            )
                        }
                    }

                    val desc = podcast?.description.orEmpty()
                    if (desc.isNotBlank()) {
                        Spacer(Modifier.height(CadenceSpacing.md))
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.body2,
                            color = ext.subtleText,
                            maxLines = if (expandDescription) 16 else 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable { expandDescription = !expandDescription }
                        )
                    }

                    Spacer(Modifier.height(CadenceSpacing.md))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                val firstPlayable = allEpisodes.firstOrNull { !it.isPlayed } ?: allEpisodes.firstOrNull()
                                if (firstPlayable != null) {
                                    streamController.playEpisode(firstPlayable, podcast, allEpisodes)
                                }
                            },
                            enabled = allEpisodes.isNotEmpty(),
                            elevation = cadenceButtonElevation(),
                            contentPadding = CadenceButtonDefaults.CompactContentPadding,
                            modifier = Modifier.weight(1f).testTag("podcast_play_latest_btn")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel(if (unplayedCount > 0) "Play Latest" else "Replay")
                        }
                        val isSub = podcast?.isSubscribed == true
                        OutlinedButton(
                            onClick = { streamController.togglePodcastSubscription(feedUrl, isSub, showTitle) },
                            contentPadding = CadenceButtonDefaults.CompactContentPadding,
                            modifier = Modifier.testTag("podcast_subscribe_btn")
                        ) {
                            Icon(
                                imageVector = if (isSub) AppIcons.Bookmark else AppIcons.BookmarkAdd,
                                contentDescription = if (isSub) "Unfollow" else "Follow",
                                tint = if (isSub) MaterialTheme.colors.primary else ext.subtleText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel(if (isSub) "Following" else "Follow")
                        }
                        IconButton(
                            onClick = { streamController.playShowLatest(feedUrl, shuffle = true, fallbackArtworkUrl = podcast?.artworkUrl) },
                            enabled = allEpisodes.isNotEmpty(),
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("podcast_shuffle_btn")
                        ) {
                            Icon(AppIcons.Shuffle, contentDescription = "Shuffle Episodes")
                        }
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
            }

            item(key = "episode_filter_strip") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CadenceFilterChip(selected = filterIdx == 0, onClick = { filterIdx = 0 }, label = "All (${allEpisodes.size})")
                    CadenceFilterChip(selected = filterIdx == 1, onClick = { filterIdx = 1 }, label = if (unplayedCount > 0) "New ($unplayedCount)" else "Unplayed")
                    CadenceFilterChip(selected = filterIdx == 2, onClick = { filterIdx = 2 }, label = "In Progress")
                    CadenceFilterChip(selected = filterIdx == 3, onClick = { filterIdx = 3 }, label = "Liked")
                    CadenceFilterChip(selected = filterIdx == 4, onClick = { filterIdx = 4 }, label = "Offline")
                    CadenceFilterChip(selected = filterIdx == 5, onClick = { filterIdx = 5 }, label = "Scheduled")
                    Box {
                        TextButton(
                            onClick = { sortMenuOpen = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("podcast_episodes_sort_btn")
                        ) {
                            Icon(AppIcons.Sort, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            SingleLineButtonLabel(activeSort.label)
                        }
                        DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                            PodcastEpisodeSort.entries.forEachIndexed { idx, opt ->
                                DropdownMenuItem(onClick = {
                                    episodeSortIdx = idx
                                    sortMenuOpen = false
                                }) {
                                    Text(
                                        text = opt.label,
                                        fontWeight = if (episodeSortIdx == idx) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (episodeSortIdx == idx) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface
                                    )
                                }
                            }
                        }
                    }
                    IconButton(
                        onClick = { episodesCardMode = !episodesCardMode },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("podcast_episodes_view_toggle")
                    ) {
                        Icon(
                            imageVector = if (episodesCardMode) AppIcons.ViewList else AppIcons.GridView,
                            contentDescription = if (episodesCardMode) "Switch to List View" else "Switch to Card View"
                        )
                    }
                }
            }

            if (filteredEpisodes.isEmpty()) {
                item(key = "episodes_empty") {
                    EmptyStateView(
                        title = if (allEpisodes.isEmpty()) "No Episodes Loaded" else "No Matching Episodes",
                        subtitle = if (allEpisodes.isEmpty()) "Tap Refresh to fetch episodes from this RSS feed." else "Try switching the episode filter or search query.",
                        actionLabel = if (allEpisodes.isEmpty()) "Refresh Feed" else "Show All",
                        onAction = {
                            if (allEpisodes.isEmpty()) streamController.refreshPodcast(feedUrl)
                            else {
                                filterIdx = 0
                                episodeQuery = ""
                            }
                        },
                        icon = AppIcons.Podcasts
                    )
                }
            } else if (episodesCardMode) {
                items(filteredEpisodes.chunked(2), key = { row -> "pod_ep_row_${row.first().episodeKey}" }) { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = hPad, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        row.forEach { ep ->
                            val trackId = StreamRepository.transientTrackIdForKey(ep.episodeKey)
                            PodcastEpisodeRow(
                                episode = ep,
                                podcastTitle = "",
                                isPlayingCurrent = playback.currentTrack?.id == trackId,
                                downloadProgress = downloadProgress[ep.episodeKey],
                                onPlay = { streamController.playEpisode(ep, podcast, filteredEpisodes) },
                                onQueueNext = { streamController.queueEpisodeNext(ep, podcast) },
                                onDownload = { streamController.downloadEpisode(ep, showTitle) },
                                onCancelDownload = { streamController.cancelDownload(ep.episodeKey) },
                                onDeleteDownload = { streamController.deleteEpisodeDownload(ep) },
                                onTogglePlayed = { streamController.toggleEpisodePlayed(ep) },
                                onToggleFavorite = { streamController.toggleEpisodeLiked(ep) },
                                onScheduleDownload = { scheduleDialogEpisode = ep },
                                onCancelSchedule = { streamController.cancelScheduledAutoDownload(ep) },
                                onShowNotes = { readerEpisode = ep },
                                cardMode = true,
                                onMoreClick = {
                                    onTrackMore(StreamRepository.episodeToTransientTrack(ep, podcast, showTitle))
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                items(filteredEpisodes, key = { it.episodeKey }) { ep ->
                    val trackId = StreamRepository.transientTrackIdForKey(ep.episodeKey)
                    PodcastEpisodeRow(
                        episode = ep,
                        podcastTitle = "",
                        isPlayingCurrent = playback.currentTrack?.id == trackId,
                        downloadProgress = downloadProgress[ep.episodeKey],
                        onPlay = { streamController.playEpisode(ep, podcast, filteredEpisodes) },
                        onQueueNext = { streamController.queueEpisodeNext(ep, podcast) },
                        onDownload = { streamController.downloadEpisode(ep, showTitle) },
                        onCancelDownload = { streamController.cancelDownload(ep.episodeKey) },
                        onDeleteDownload = { streamController.deleteEpisodeDownload(ep) },
                        onTogglePlayed = { streamController.toggleEpisodePlayed(ep) },
                        onToggleFavorite = { streamController.toggleEpisodeLiked(ep) },
                        onScheduleDownload = { scheduleDialogEpisode = ep },
                        onCancelSchedule = { streamController.cancelScheduledAutoDownload(ep) },
                        onShowNotes = { readerEpisode = ep },
                        onMoreClick = {
                            onTrackMore(StreamRepository.episodeToTransientTrack(ep, podcast, showTitle))
                        }
                    )
                }
            }
        }
    }

    readerEpisode?.let { ep ->
        val liveEp = allEpisodes.firstOrNull { it.episodeKey == ep.episodeKey } ?: ep
        PodcastEpisodeReaderDialog(
            episode = liveEp,
            podcastTitle = showTitle,
            isPlayingCurrent = playback.currentTrack?.id == StreamRepository.transientTrackIdForKey(ep.episodeKey),
            onPlay = { streamController.playEpisode(liveEp, podcast, filteredEpisodes) },
            onPlayAtMs = { pos -> streamController.playOrSeekEpisodeAt(liveEp, pos, podcast, filteredEpisodes) },
            onToggleFavorite = { streamController.toggleEpisodeLiked(liveEp) },
            onDownload = { streamController.downloadEpisode(liveEp, showTitle) },
            onScheduleDownload = {
                readerEpisode = null
                scheduleDialogEpisode = liveEp
            },
            onQueueNext = { streamController.queueEpisodeNext(liveEp, podcast) },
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
            onDownloadNow = { streamController.downloadEpisode(ep, showTitle) },
            onDismiss = { scheduleDialogEpisode = null }
        )
    }

    if (showPodcastSettingsDialog && podcast != null) {
        val show = podcast!!
        val policyText = buildString {
            append(if (settings.podcastDownloadWifiOnly) "Wi-Fi only" else "Wi-Fi or Mobile")
            append(" • ${settings.podcastAutoDownloadScheduleMode.label}")
            if (policyStatus.isBatterySaverPaused) append(" • Battery Saver active")
        }
        PodcastSettingsDialog(
            podcast = show,
            totalEpisodesCount = allEpisodes.size,
            unplayedEpisodesCount = unplayedCount,
            downloadedEpisodesCount = downloadedCount,
            policySummary = policyText,
            onSave = { autoDl, customSpd, introSec, outroSec ->
                streamController.updatePodcastSettings(feedUrl, autoDl, customSpd, introSec, outroSec)
            },
            onMarkOlderPlayed = {
                val latest = allEpisodes.firstOrNull()?.publishedAtMs ?: System.currentTimeMillis()
                streamController.markOlderEpisodesPlayed(feedUrl, latest)
            },
            onMarkAllPlayed = {
                streamController.setAllEpisodesPlayed(feedUrl, played = true)
            },
            onMarkAllUnplayed = {
                streamController.setAllEpisodesPlayed(feedUrl, played = false)
            },
            onSyncFeed = { streamController.refreshPodcast(feedUrl) },
            onDownloadUnplayed = { streamController.downloadUnplayedEpisodes(feedUrl, limit = 3) },
            onQueueUnplayedSchedule = { streamController.queueUnplayedForAutoDownload(feedUrl) },
            onDeleteShowDownloads = { streamController.deleteDownloadsForPodcast(feedUrl, showTitle) },
            onRemovePodcast = {
                streamController.removePodcastAndDownloads(feedUrl, showTitle)
                onBack()
            },
            onCopyFeedUrl = { viewModel.showMessage("Copied RSS feed URL.") },
            onDismiss = { showPodcastSettingsDialog = false }
        )
    }

    if (confirmRemoveDialog) {
        AlertDialog(
            onDismissRequest = { confirmRemoveDialog = false },
            title = { Text("Remove Podcast?") },
            text = { Text("This removes \"$showTitle\" and deletes all of its offline episode downloads.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmRemoveDialog = false
                        streamController.removePodcastAndDownloads(feedUrl, showTitle)
                        onBack()
                    }
                ) { SingleLineButtonLabel("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemoveDialog = false }) { Text("Cancel") }
            }
        )
    }
}
