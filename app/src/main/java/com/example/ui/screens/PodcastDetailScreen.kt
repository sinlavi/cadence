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
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.db.PodcastEpisodeEntity
import com.example.data.db.StreamDownloadStatus
import com.example.data.stream.StreamRepository
import com.example.ui.components.ArtworkKind
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceButtonDefaults
import com.example.ui.components.CadenceFilterChip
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

@Composable
fun PodcastDetailScreen(
    feedUrl: String,
    viewModel: MainViewModel,
    onBack: () -> Unit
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

    LaunchedEffect(feedUrl) {
        streamController.openPodcastAndRefresh(feedUrl)
    }

    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg

    // 0=All, 1=Unplayed, 2=In Progress, 3=Liked, 4=Offline, 5=Scheduled
    var filterIdx by remember { mutableIntStateOf(0) }
    var newestFirst by remember { mutableStateOf(true) }
    var expandDescription by remember { mutableStateOf(false) }
    var readerEpisode by remember { mutableStateOf<PodcastEpisodeEntity?>(null) }
    var scheduleDialogEpisode by remember { mutableStateOf<PodcastEpisodeEntity?>(null) }
    var showPodcastSettingsDialog by remember { mutableStateOf(false) }
    var overflowOpen by remember { mutableStateOf(false) }
    var confirmRemoveDialog by remember { mutableStateOf(false) }

    val filteredEpisodes = remember(allEpisodes, filterIdx, newestFirst) {
        val base = when (filterIdx) {
            1 -> allEpisodes.filter { !it.isPlayed }
            2 -> allEpisodes.filter { it.resumePositionMs > 2_000L && !it.isPlayed }
            3 -> allEpisodes.filter { it.isLiked }
            4 -> allEpisodes.filter { it.downloadStatus == StreamDownloadStatus.DOWNLOADED.name }
            5 -> allEpisodes.filter { it.autoDownloadQueued }
            else -> allEpisodes
        }
        if (newestFirst) base else base.reversed()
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
                            Text(if (podcast?.isSubscribed == true) "Unsubscribe" else "Subscribe")
                        }
                        if (allEpisodes.isNotEmpty()) {
                            DropdownMenuItem(onClick = {
                                overflowOpen = false
                                val latest = allEpisodes.firstOrNull()?.publishedAtMs ?: System.currentTimeMillis()
                                streamController.markOlderEpisodesPlayed(feedUrl, latest)
                            }) {
                                Text("Mark Older Episodes Played")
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
                            Text(
                                text = "${allEpisodes.size} episodes" +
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                            SingleLineButtonLabel("Play Latest")
                        }
                        val isSub = podcast?.isSubscribed == true
                        OutlinedButton(
                            onClick = { streamController.togglePodcastSubscription(feedUrl, isSub, showTitle) },
                            contentPadding = CadenceButtonDefaults.CompactContentPadding,
                            modifier = Modifier.testTag("podcast_subscribe_btn")
                        ) {
                            Icon(
                                imageVector = if (isSub) AppIcons.Bookmark else AppIcons.BookmarkAdd,
                                contentDescription = if (isSub) "Unsubscribe" else "Subscribe",
                                tint = if (isSub) MaterialTheme.colors.primary else ext.subtleText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel(if (isSub) "Following" else "Follow")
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
                    CadenceFilterChip(selected = filterIdx == 1, onClick = { filterIdx = 1 }, label = "Unplayed")
                    CadenceFilterChip(selected = filterIdx == 2, onClick = { filterIdx = 2 }, label = "In Progress")
                    CadenceFilterChip(selected = filterIdx == 3, onClick = { filterIdx = 3 }, label = "Liked")
                    CadenceFilterChip(selected = filterIdx == 4, onClick = { filterIdx = 4 }, label = "Offline")
                    CadenceFilterChip(selected = filterIdx == 5, onClick = { filterIdx = 5 }, label = "Scheduled")
                    TextButton(
                        onClick = { newestFirst = !newestFirst },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        SingleLineButtonLabel(if (newestFirst) "Newest" else "Oldest")
                    }
                }
            }

            if (filteredEpisodes.isEmpty()) {
                item(key = "episodes_empty") {
                    EmptyStateView(
                        title = if (allEpisodes.isEmpty()) "No Episodes Loaded" else "No Matching Episodes",
                        subtitle = if (allEpisodes.isEmpty()) "Tap Refresh to fetch episodes from this RSS feed." else "Try switching the episode filter.",
                        actionLabel = if (allEpisodes.isEmpty()) "Refresh Feed" else "Show All",
                        onAction = {
                            if (allEpisodes.isEmpty()) streamController.refreshPodcast(feedUrl) else filterIdx = 0
                        },
                        icon = AppIcons.Podcasts
                    )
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
                        onShowNotes = { readerEpisode = ep }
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
        PodcastSettingsDialog(
            podcast = podcast!!,
            onSave = { autoDl, customSpd, introSec, outroSec ->
                streamController.updatePodcastSettings(feedUrl, autoDl, customSpd, introSec, outroSec)
            },
            onMarkOlderPlayed = {
                val latest = allEpisodes.firstOrNull()?.publishedAtMs ?: System.currentTimeMillis()
                streamController.markOlderEpisodesPlayed(feedUrl, latest)
            },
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
