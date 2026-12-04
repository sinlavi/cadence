package com.example.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Divider
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Switch
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.model.PodcastChapter
import com.example.core.util.TextNormalizer
import com.example.data.db.PodcastEntity
import com.example.data.db.PodcastEpisodeEntity
import com.example.data.db.RadioStationEntity
import com.example.data.db.StreamDownloadStatus
import com.example.data.db.StreamHistoryEntity
import com.example.data.stream.RssFeedParser
import com.example.data.stream.StreamBackgroundPolicyStatus
import com.example.data.stream.StreamDownloadProgress
import com.example.data.stream.StreamRepository
import com.example.ui.components.ArtworkKind
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceButtonDefaults
import com.example.ui.components.CadenceCollectionCard
import com.example.ui.components.CadenceFilterChip
import com.example.ui.components.CadenceStringTabStrip
import com.example.ui.components.CollectionListRow
import com.example.ui.components.LocalGesturePrefs
import com.example.ui.components.SheetActionRow
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackCardGridItem
import com.example.ui.components.TrackListItem
import com.example.ui.components.cadenceDoubleTapHeaderToTop
import com.example.ui.icons.AppIcons
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.cadenceButtonElevation
import com.example.ui.theme.tabular
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val EPISODE_DATE_FORMAT = SimpleDateFormat("MMM d, yyyy", Locale.US)

private val QUICK_RADIO_GENRE_TAGS = listOf(
    "Live Radio", "Lo-Fi", "Jazz", "Electronic", "Pop", "Rock", "Classical", "News", "Talk", "Persian", "Ambient"
)

internal fun formatEpisodeDate(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    return runCatching { EPISODE_DATE_FORMAT.format(Date(epochMs)) }.getOrDefault("")
}

@Composable
internal fun StreamSectionHeader(
    title: String,
    hPad: Dp,
    trailingActionLabel: String? = null,
    onTrailingAction: (() -> Unit)? = null,
    onDoubleTapToTop: () -> Unit = {}
) {
    val gesturePrefs = LocalGesturePrefs.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .cadenceDoubleTapHeaderToTop(
                enabled = gesturePrefs.doubleTapHeaderScrollTop,
                hapticFeedback = gesturePrefs.hapticFeedback,
                onDoubleTapToTop = onDoubleTapToTop
            )
            .padding(start = hPad, end = CadenceSpacing.sm, top = CadenceSpacing.sm, bottom = CadenceSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.subtitle2.tabular(),
            color = MaterialTheme.colors.primary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailingActionLabel != null && onTrailingAction != null) {
            TextButton(
                onClick = onTrailingAction,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                SingleLineButtonLabel(trailingActionLabel)
            }
        }
    }
}

@Composable
internal fun StreamBatteryPolicyBanner(
    policy: StreamBackgroundPolicyStatus,
    queuedCount: Int,
    onRunQueueNow: () -> Unit,
    onOpenSettings: () -> Unit,
    hPad: Dp
) {
    val ext = LocalCadenceTheme.current
    if (!policy.isBatterySaverPaused && queuedCount == 0) return

    val bannerBg = if (policy.isBatterySaverPaused) {
        MaterialTheme.colors.error.copy(alpha = 0.08f)
    } else {
        ext.primaryContainer.copy(alpha = 0.45f)
    }
    val borderColor = if (policy.isBatterySaverPaused) {
        MaterialTheme.colors.error.copy(alpha = 0.28f)
    } else {
        MaterialTheme.colors.primary.copy(alpha = 0.25f)
    }

    Surface(
        shape = RoundedCornerShape(CadenceRadius.md),
        color = bannerBg,
        border = BorderStroke(0.8.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = hPad, vertical = CadenceSpacing.xs)
            .testTag("stream_policy_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CadenceSpacing.md, vertical = CadenceSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = when {
                    policy.isBatterySaverPaused -> AppIcons.BatterySaver
                    !policy.isWifiConnected -> AppIcons.Wifi
                    else -> AppIcons.Schedule
                },
                contentDescription = null,
                tint = if (policy.isBatterySaverPaused) MaterialTheme.colors.error else MaterialTheme.colors.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(CadenceSpacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        policy.isBatterySaverPaused -> "Battery Saver Active (${policy.batteryPct}%)"
                        queuedCount > 0 && !policy.isWifiConnected -> "$queuedCount Episode(s) Waiting for Wi-Fi"
                        queuedCount > 0 -> "$queuedCount Scheduled Episode Download(s)"
                        else -> "Background Policy Active"
                    },
                    style = MaterialTheme.typography.subtitle2,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val desc = policy.pauseReason ?: if (policy.nextScheduledRunMs > 0L) {
                    "Next check: ${SimpleDateFormat("h:mm a", Locale.US).format(Date(policy.nextScheduledRunMs))}"
                } else {
                    "Automatic downloads run according to your Wi-Fi and schedule settings."
                }
                Text(
                    text = desc,
                    style = MaterialTheme.typography.caption,
                    color = ext.subtleText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (queuedCount > 0) {
                TextButton(
                    onClick = onRunQueueNow,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("stream_policy_run_now_btn")
                ) {
                    SingleLineButtonLabel(if (policy.isBatterySaverPaused) "Force" else "Run Now")
                }
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("stream_policy_settings_btn")
            ) {
                Icon(AppIcons.Tune, contentDescription = "Stream & Battery Settings", tint = MaterialTheme.colors.primary)
            }
        }
    }
}

@Composable
internal fun PodcastShowRow(
    title: String,
    subtitle: String,
    artworkUrl: String?,
    isSubscribed: Boolean,
    unreadCount: Int = 0,
    cardMode: Boolean = false,
    onClick: () -> Unit,
    onToggleSubscribe: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val badge = when {
        unreadCount > 0 -> "$unreadCount new"
        isSubscribed -> "Following"
        else -> null
    }
    if (cardMode) {
        CadenceCollectionCard(
            title = title,
            subtitle = subtitle,
            artworkUri = artworkUrl,
            placeholderKind = ArtworkKind.ALBUM,
            badgeText = badge,
            isHighlighted = isSubscribed,
            onClick = onClick,
            onLongClick = { (onLongClick ?: onMoreClick)?.invoke() ?: onToggleSubscribe() },
            onMoreClick = { onMoreClick?.invoke() ?: onToggleSubscribe() },
            modifier = modifier
        )
    } else {
        CollectionListRow(
            title = title,
            subtitle = subtitle,
            trailingMeta = badge,
            artworkUri = artworkUrl,
            placeholderKind = ArtworkKind.ALBUM,
            onClick = onClick,
            onLongClick = { (onLongClick ?: onMoreClick)?.invoke() ?: onToggleSubscribe() },
            onMoreClick = { onMoreClick?.invoke() ?: onToggleSubscribe() },
            modifier = modifier
        )
    }
}

@Composable
internal fun PodcastEpisodeRow(
    episode: PodcastEpisodeEntity,
    podcastTitle: String,
    isPlayingCurrent: Boolean,
    downloadProgress: StreamDownloadProgress?,
    onPlay: () -> Unit,
    onQueueNext: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onDeleteDownload: () -> Unit,
    onTogglePlayed: () -> Unit,
    onToggleFavorite: () -> Unit = {},
    onScheduleDownload: (() -> Unit)? = null,
    onCancelSchedule: (() -> Unit)? = null,
    onShowNotes: () -> Unit,
    cardMode: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    var fallbackMenuOpen by remember { mutableStateOf(false) }

    val offlineFileExists = remember(episode.localFilePath, episode.downloadStatus) {
        episode.downloadStatus == StreamDownloadStatus.DOWNLOADED.name &&
            !episode.localFilePath.isNullOrBlank() &&
            File(episode.localFilePath).exists()
    }
    val isDownloading = downloadProgress?.status == StreamDownloadStatus.DOWNLOADING ||
        episode.downloadStatus == StreamDownloadStatus.DOWNLOADING.name
    val chapterCount = remember(episode.chaptersJson, episode.description) {
        RssFeedParser.decodeChapters(episode.chaptersJson, episode.description).size
    }

    val episodeTrack = remember(episode, podcastTitle, offlineFileExists) {
        StreamRepository.episodeToTransientTrack(episode, podcastTitleFallback = podcastTitle)
    }

    val metaParts = buildList {
        if (podcastTitle.isNotBlank()) add(podcastTitle)
        formatEpisodeDate(episode.publishedAtMs).takeIf { it.isNotBlank() }?.let { add(it) }
        if (episode.durationMs > 0L) add(TextNormalizer.formatDuration(episode.durationMs))
        if (chapterCount > 0) add("$chapterCount ch.")
    }
    val subtitleLine = metaParts.joinToString(" • ").ifBlank { "Podcast Episode" }

    val badgeText = when {
        offlineFileExists -> "OFFLINE"
        episode.autoDownloadQueued -> "SCHED."
        episode.isPlayed -> "PLAYED"
        episode.resumePositionMs <= 2_000L -> "NEW"
        else -> null
    }

    val progressFrac: Float? = when {
        isDownloading && (downloadProgress?.fraction ?: -1f) >= 0f -> downloadProgress?.fraction
        !isDownloading && episode.resumePositionMs > 2_000L && episode.durationMs > 0L && !episode.isPlayed ->
            (episode.resumePositionMs.toFloat() / episode.durationMs.toFloat()).coerceIn(0.02f, 1f)
        else -> null
    }
    val isIndeterminate = isDownloading && (downloadProgress?.fraction ?: -1f) < 0f

    val triggerMore: () -> Unit = {
        if (onMoreClick != null) {
            onMoreClick()
        } else {
            fallbackMenuOpen = true
        }
    }

    Box(modifier = modifier) {
        if (cardMode) {
            TrackCardGridItem(
                track = episodeTrack,
                isPlayingCurrent = isPlayingCurrent,
                onClick = onPlay,
                onLongClick = { (onLongClick ?: triggerMore)() },
                onMoreClick = triggerMore,
                subtitleOverride = subtitleLine,
                statusBadge = badgeText,
                progressFraction = progressFrac,
                isIndeterminateProgress = isIndeterminate,
                dimContent = episode.isPlayed,
                placeholderKind = ArtworkKind.TRACK
            )
        } else {
            TrackListItem(
                track = episodeTrack,
                isPlayingCurrent = isPlayingCurrent,
                onClick = onPlay,
                onLongClick = { (onLongClick ?: triggerMore)() },
                onMoreClick = triggerMore,
                onToggleFavorite = onToggleFavorite,
                onSwipePlayNext = onQueueNext,
                subtitleOverride = subtitleLine,
                statusBadge = badgeText,
                progressFraction = progressFrac,
                isIndeterminateProgress = isIndeterminate,
                dimContent = episode.isPlayed,
                placeholderKind = ArtworkKind.TRACK,
                trailingExtraContent = {
                    if (isDownloading) {
                        IconButton(
                            onClick = onCancelDownload,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Cancel download", tint = MaterialTheme.colors.error, modifier = Modifier.size(19.dp))
                        }
                    } else if (offlineFileExists) {
                        IconButton(
                            onClick = onDeleteDownload,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(AppIcons.CloudDone, contentDescription = "Downloaded offline", tint = MaterialTheme.colors.primary, modifier = Modifier.size(19.dp))
                        }
                    } else if (episode.autoDownloadQueued && onCancelSchedule != null) {
                        IconButton(
                            onClick = onCancelSchedule,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(AppIcons.Schedule, contentDescription = "Scheduled download", tint = MaterialTheme.colors.primary, modifier = Modifier.size(19.dp))
                        }
                    } else {
                        IconButton(
                            onClick = onDownload,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(AppIcons.FileDownload, contentDescription = "Download episode", tint = ext.subtleText, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            )
        }

        if (onMoreClick == null && fallbackMenuOpen) {
            DropdownMenu(expanded = true, onDismissRequest = { fallbackMenuOpen = false }) {
                DropdownMenuItem(onClick = { fallbackMenuOpen = false; onPlay() }) {
                    Text(if (episode.resumePositionMs > 2_000L) "Resume Playback" else "Play Episode")
                }
                DropdownMenuItem(onClick = { fallbackMenuOpen = false; onShowNotes() }) {
                    Text("Open Episode Reader")
                }
                DropdownMenuItem(onClick = { fallbackMenuOpen = false; onQueueNext() }) {
                    Text("Play Next")
                }
                DropdownMenuItem(onClick = { fallbackMenuOpen = false; onToggleFavorite() }) {
                    Text(if (episode.isLiked) "Remove Like (Library)" else "Like & Add to Library")
                }
                if (!offlineFileExists && !isDownloading) {
                    DropdownMenuItem(onClick = { fallbackMenuOpen = false; onDownload() }) {
                        Text("Download Now")
                    }
                    if (!episode.autoDownloadQueued && onScheduleDownload != null) {
                        DropdownMenuItem(onClick = { fallbackMenuOpen = false; onScheduleDownload() }) {
                            Text("Schedule Auto-Download…")
                        }
                    } else if (episode.autoDownloadQueued && onCancelSchedule != null) {
                        DropdownMenuItem(onClick = { fallbackMenuOpen = false; onCancelSchedule() }) {
                            Text("Cancel Scheduled Download")
                        }
                    }
                } else if (offlineFileExists) {
                    DropdownMenuItem(onClick = { fallbackMenuOpen = false; onDeleteDownload() }) {
                        Text("Delete Offline File")
                    }
                }
                DropdownMenuItem(onClick = { fallbackMenuOpen = false; onTogglePlayed() }) {
                    Text(if (episode.isPlayed) "Mark as Unplayed" else "Mark as Played")
                }
            }
        }
    }
}

@Composable
internal fun RadioStationRow(
    station: RadioStationEntity,
    isPlayingCurrent: Boolean,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: (() -> Unit)? = null,
    cardMode: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val clipboard = LocalClipboardManager.current
    var fallbackMenuOpen by remember { mutableStateOf(false) }

    val stationWithFav = remember(station, isFavorite) {
        if (station.isFavorite == isFavorite) station else station.copy(isFavorite = isFavorite)
    }
    val stationTrack = remember(stationWithFav) {
        StreamRepository.radioToTransientTrack(stationWithFav)
    }
    val meta = listOf(
        station.country,
        station.genre,
        station.codec,
        if (station.bitrateKbps > 0) "${station.bitrateKbps}k" else ""
    ).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { station.streamUrl }

    val triggerMore: () -> Unit = {
        if (onMoreClick != null) {
            onMoreClick()
        } else {
            fallbackMenuOpen = true
        }
    }

    Box(modifier = modifier) {
        if (cardMode) {
            TrackCardGridItem(
                track = stationTrack,
                isPlayingCurrent = isPlayingCurrent,
                onClick = onPlay,
                onLongClick = { (onLongClick ?: triggerMore)() },
                onMoreClick = triggerMore,
                subtitleOverride = meta,
                statusBadge = if (isPlayingCurrent) "LIVE" else "RADIO",
                placeholderKind = ArtworkKind.ARTIST
            )
        } else {
            TrackListItem(
                track = stationTrack,
                isPlayingCurrent = isPlayingCurrent,
                onClick = onPlay,
                onLongClick = { (onLongClick ?: triggerMore)() },
                onMoreClick = triggerMore,
                onToggleFavorite = onToggleFavorite,
                subtitleOverride = meta,
                statusBadge = if (isPlayingCurrent) "LIVE" else null,
                placeholderKind = ArtworkKind.ARTIST,
                trailingExtraContent = {
                    if (onDelete != null) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove station", tint = ext.subtleText, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            )
        }

        if (onMoreClick == null && fallbackMenuOpen) {
            DropdownMenu(expanded = true, onDismissRequest = { fallbackMenuOpen = false }) {
                DropdownMenuItem(onClick = { fallbackMenuOpen = false; onPlay() }) {
                    Text("Tune Live")
                }
                DropdownMenuItem(onClick = { fallbackMenuOpen = false; onToggleFavorite() }) {
                    Text(if (isFavorite) "Remove Favorite Station" else "Favorite Station")
                }
                DropdownMenuItem(onClick = {
                    fallbackMenuOpen = false
                    clipboard.setText(AnnotatedString(station.streamUrl))
                }) {
                    Text("Copy Stream URL")
                }
                if (onDelete != null) {
                    DropdownMenuItem(onClick = { fallbackMenuOpen = false; onDelete() }) {
                        Text("Remove Custom Station", color = MaterialTheme.colors.error)
                    }
                }
            }
        }
    }
}

@Composable
internal fun StreamHistoryRow(
    item: StreamHistoryEntity,
    isPlayingCurrent: Boolean,
    downloadProgress: StreamDownloadProgress?,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onDeleteDownload: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    cardMode: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    var fallbackMenuOpen by remember { mutableStateOf(false) }

    val offlineFileExists = remember(item.localFilePath, item.downloadStatus) {
        item.downloadStatus == StreamDownloadStatus.DOWNLOADED.name &&
            !item.localFilePath.isNullOrBlank() &&
            File(item.localFilePath).exists()
    }
    val isDownloading = downloadProgress?.status == StreamDownloadStatus.DOWNLOADING ||
        item.downloadStatus == StreamDownloadStatus.DOWNLOADING.name

    val streamTrack = remember(item, offlineFileExists) {
        StreamRepository.streamHistoryToTransientTrack(item)
    }
    val sizeLabel = if (offlineFileExists && item.downloadedBytes > 0L) {
        "Offline • ${TextNormalizer.formatFileSize(item.downloadedBytes)}"
    } else {
        item.streamUrl
    }
    val subtitleLine = "${item.subtitle} • $sizeLabel"
    val badgeText = when {
        offlineFileExists -> "OFFLINE"
        item.isPinned -> "PINNED"
        else -> null
    }
    val progressFrac = if (isDownloading && (downloadProgress?.fraction ?: -1f) >= 0f) downloadProgress?.fraction else null
    val isIndeterminate = isDownloading && (downloadProgress?.fraction ?: -1f) < 0f

    val triggerMore: () -> Unit = {
        if (onMoreClick != null) {
            onMoreClick()
        } else {
            fallbackMenuOpen = true
        }
    }

    Box(modifier = modifier) {
        if (cardMode) {
            TrackCardGridItem(
                track = streamTrack,
                isPlayingCurrent = isPlayingCurrent,
                onClick = onPlay,
                onLongClick = { (onLongClick ?: triggerMore)() },
                onMoreClick = triggerMore,
                subtitleOverride = subtitleLine,
                statusBadge = badgeText,
                progressFraction = progressFrac,
                isIndeterminateProgress = isIndeterminate,
                placeholderKind = ArtworkKind.TRACK
            )
        } else {
            TrackListItem(
                track = streamTrack,
                isPlayingCurrent = isPlayingCurrent,
                onClick = onPlay,
                onLongClick = { (onLongClick ?: triggerMore)() },
                onMoreClick = triggerMore,
                subtitleOverride = subtitleLine,
                statusBadge = badgeText,
                progressFraction = progressFrac,
                isIndeterminateProgress = isIndeterminate,
                placeholderKind = ArtworkKind.TRACK,
                trailingExtraContent = {
                    if (isDownloading) {
                        IconButton(onClick = onCancelDownload, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.Close, contentDescription = "Cancel download", tint = MaterialTheme.colors.error, modifier = Modifier.size(19.dp))
                        }
                    } else if (!offlineFileExists) {
                        IconButton(onClick = onDownload, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(AppIcons.FileDownload, contentDescription = "Download stream offline", tint = ext.subtleText, modifier = Modifier.size(19.dp))
                        }
                    } else {
                        IconButton(onClick = onDeleteDownload, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(AppIcons.CloudDone, contentDescription = "Remove offline download", tint = MaterialTheme.colors.primary, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            )
        }

        if (onMoreClick == null && fallbackMenuOpen) {
            DropdownMenu(expanded = true, onDismissRequest = { fallbackMenuOpen = false }) {
                DropdownMenuItem(onClick = { fallbackMenuOpen = false; onPlay() }) {
                    Text("Play")
                }
                DropdownMenuItem(onClick = { fallbackMenuOpen = false; onTogglePin() }) {
                    Text(if (item.isPinned) "Unpin" else "Pin to Top")
                }
                if (!offlineFileExists && !isDownloading) {
                    DropdownMenuItem(onClick = { fallbackMenuOpen = false; onDownload() }) {
                        Text("Download Offline")
                    }
                } else if (offlineFileExists) {
                    DropdownMenuItem(onClick = { fallbackMenuOpen = false; onDeleteDownload() }) {
                        Text("Delete Offline File")
                    }
                }
                DropdownMenuItem(onClick = { fallbackMenuOpen = false; onDelete() }) {
                    Text("Remove from History", color = MaterialTheme.colors.error)
                }
            }
        }
    }
}

@Composable
internal fun PodcastShowContextMenuDialog(
    title: String,
    subtitle: String,
    artworkUrl: String?,
    feedUrl: String,
    isSubscribed: Boolean,
    unreadCount: Int = 0,
    onOpenShow: () -> Unit,
    onPlayLatest: () -> Unit,
    onShuffleUnplayed: () -> Unit,
    onToggleSubscribe: () -> Unit,
    onSyncFeed: (() -> Unit)? = null,
    onOpenShowSettings: (() -> Unit)? = null,
    onDownloadUnplayed: (() -> Unit)? = null,
    onQueueUnplayedSchedule: (() -> Unit)? = null,
    onMarkAllPlayed: (() -> Unit)? = null,
    onMarkAllUnplayed: (() -> Unit)? = null,
    onCopyFeedUrl: () -> Unit,
    onDeleteShowDownloads: (() -> Unit)? = null,
    onRemovePodcast: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colors.onSurface.copy(alpha = 0.45f))
                .clickable(onClick = onDismiss)
                .navigationBarsPadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                color = MaterialTheme.colors.surface,
                contentColor = MaterialTheme.colors.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .testTag("podcast_show_context_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = CadenceSpacing.md)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TrackArtwork(
                            artworkUri = artworkUrl,
                            contentUri = null,
                            contentDescription = title,
                            placeholderKind = ArtworkKind.ALBUM,
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.width(CadenceSpacing.md))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.subtitle1, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = buildString {
                                    append(subtitle)
                                    if (unreadCount > 0) append(" • $unreadCount new")
                                },
                                style = MaterialTheme.typography.caption,
                                color = ext.subtleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                    Divider(color = ext.dividerColor, modifier = Modifier.padding(vertical = CadenceSpacing.xs))

                    SheetActionRow(AppIcons.Podcasts, "Open Podcast Show") { onOpenShow(); onDismiss() }
                    SheetActionRow(Icons.Default.PlayArrow, "Play Latest Unplayed") { onPlayLatest(); onDismiss() }
                    SheetActionRow(AppIcons.Shuffle, "Shuffle Episodes") { onShuffleUnplayed(); onDismiss() }
                    SheetActionRow(
                        icon = if (isSubscribed) AppIcons.Bookmark else AppIcons.BookmarkAdd,
                        label = if (isSubscribed) "Unfollow Podcast" else "Follow Podcast",
                        tint = if (isSubscribed) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface
                    ) { onToggleSubscribe(); onDismiss() }
                    if (onSyncFeed != null) {
                        SheetActionRow(AppIcons.Sync, "Refresh / Sync RSS Feed") { onSyncFeed(); onDismiss() }
                    }
                    if (onOpenShowSettings != null) {
                        SheetActionRow(AppIcons.Tune, "Show Settings & Speed…") { onOpenShowSettings(); onDismiss() }
                    }
                    if (onDownloadUnplayed != null) {
                        SheetActionRow(AppIcons.FileDownload, "Download Latest Unplayed") { onDownloadUnplayed(); onDismiss() }
                    }
                    if (onQueueUnplayedSchedule != null) {
                        SheetActionRow(AppIcons.Schedule, "Queue Unplayed for Auto-Download") { onQueueUnplayedSchedule(); onDismiss() }
                    }
                    if (onMarkAllPlayed != null) {
                        SheetActionRow(Icons.Default.Check, "Mark All Episodes Played") { onMarkAllPlayed(); onDismiss() }
                    }
                    if (onMarkAllUnplayed != null) {
                        SheetActionRow(AppIcons.Restore, "Mark All Episodes Unplayed") { onMarkAllUnplayed(); onDismiss() }
                    }
                    SheetActionRow(AppIcons.ContentCopy, "Copy RSS Feed URL") { onCopyFeedUrl(); onDismiss() }
                    if (onDeleteShowDownloads != null) {
                        SheetActionRow(AppIcons.FolderOff, "Clear Offline Files for Show") { onDeleteShowDownloads(); onDismiss() }
                    }
                    if (onRemovePodcast != null) {
                        Divider(color = ext.dividerColor, modifier = Modifier.padding(vertical = CadenceSpacing.xs))
                        SheetActionRow(Icons.Default.Delete, "Remove Podcast & Downloads", tint = MaterialTheme.colors.error) {
                            onRemovePodcast()
                            onDismiss()
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AddCustomRadioDialog(
    initialUrl: String = "",
    onConfirm: (name: String, url: String, genre: String, playNow: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val clipboard = LocalClipboardManager.current
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf(initialUrl) }
    var genre by remember { mutableStateOf("Live Radio") }
    var playNow by remember { mutableStateOf(true) }
    val validUrl = remember(url) { RssFeedParser.looksLikeUrl(url) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            color = MaterialTheme.colors.background,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                CadenceAdaptiveTopBar(
                    title = { Text("Add Radio Station", style = MaterialTheme.typography.h6) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = { onConfirm(name, url, genre, playNow); onDismiss() },
                            enabled = url.isNotBlank(),
                            modifier = Modifier.testTag("add_radio_confirm_btn")
                        ) {
                            SingleLineButtonLabel(if (playNow) "SAVE & PLAY" else "SAVE")
                        }
                    }
                )
                Divider(color = ext.dividerColor, thickness = 0.6.dp)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.md)
                ) {
                    Surface(
                        shape = RoundedCornerShape(CadenceRadius.md),
                        color = ext.elevatedSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(CadenceSpacing.md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = ext.primaryContainer,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(AppIcons.Radio, contentDescription = null, tint = MaterialTheme.colors.primary)
                                }
                            }
                            Spacer(Modifier.width(CadenceSpacing.md))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Live Radio Stream", style = MaterialTheme.typography.subtitle1, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Supports Icecast, Shoutcast, MP3/AAC streams, .M3U, .M3U8, and .PLS playlists.",
                                    style = MaterialTheme.typography.caption,
                                    color = ext.subtleText
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("Stream / M3U / PLS URL") },
                        placeholder = { Text("https://stream.example.com/radio.mp3") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    clipboard.getText()?.text?.trim()?.takeIf { it.isNotBlank() }?.let { url = it }
                                }
                            ) {
                                Icon(AppIcons.ContentCopy, contentDescription = "Paste from clipboard")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("add_radio_url_input")
                    )

                    if (url.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = if (validUrl) Icons.Default.Check else AppIcons.Link,
                                contentDescription = null,
                                tint = if (validUrl) MaterialTheme.colors.primary else ext.subtleText,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (validUrl) "Valid stream URL format" else "Enter a complete URL (e.g. https://...)",
                                style = MaterialTheme.typography.caption,
                                color = if (validUrl) MaterialTheme.colors.primary else ext.subtleText
                            )
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Station Name (optional)") },
                        placeholder = { Text("e.g. Night Jazz FM") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("add_radio_name_input")
                    )

                    OutlinedTextField(
                        value = genre,
                        onValueChange = { genre = it },
                        label = { Text("Category / Genre") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Quick Categories", style = MaterialTheme.typography.caption, color = ext.subtleText)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QUICK_RADIO_GENRE_TAGS.forEach { tag ->
                            CadenceFilterChip(
                                selected = genre.equals(tag, ignoreCase = true),
                                onClick = { genre = tag },
                                label = tag
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(CadenceRadius.md),
                        color = MaterialTheme.colors.surface,
                        border = BorderStroke(0.8.dp, ext.dividerColor),
                        modifier = Modifier.fillMaxWidth().clickable { playNow = !playNow }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = CadenceSpacing.md, vertical = CadenceSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Tune in immediately", style = MaterialTheme.typography.subtitle2)
                                Text("Start live playback right after saving this station", style = MaterialTheme.typography.caption, color = ext.subtleText)
                            }
                            Switch(checked = playNow, onCheckedChange = { playNow = it })
                        }
                    }
                }

                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colors.surface)
                        .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        SingleLineButtonLabel("Cancel")
                    }
                    Button(
                        onClick = { onConfirm(name, url, genre, playNow); onDismiss() },
                        enabled = url.isNotBlank(),
                        elevation = cadenceButtonElevation(),
                        modifier = Modifier.weight(1.4f)
                    ) {
                        SingleLineButtonLabel(if (playNow) "Save & Play" else "Save Station")
                    }
                }
            }
        }
    }
}

@Composable
internal fun SubscribeRssUrlDialog(
    initialUrl: String = "",
    onConfirm: (feedUrl: String, autoDownload: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val clipboard = LocalClipboardManager.current
    var url by remember { mutableStateOf(initialUrl) }
    var autoDownload by remember { mutableStateOf(false) }
    val validUrl = remember(url) { RssFeedParser.looksLikeUrl(url) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            color = MaterialTheme.colors.background,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                CadenceAdaptiveTopBar(
                    title = { Text("Subscribe Podcast RSS", style = MaterialTheme.typography.h6) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = { onConfirm(url, autoDownload); onDismiss() },
                            enabled = url.isNotBlank(),
                            modifier = Modifier.testTag("add_rss_confirm_btn")
                        ) {
                            SingleLineButtonLabel("SUBSCRIBE")
                        }
                    }
                )
                Divider(color = ext.dividerColor, thickness = 0.6.dp)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.md)
                ) {
                    Surface(
                        shape = RoundedCornerShape(CadenceRadius.md),
                        color = ext.elevatedSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(CadenceSpacing.md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = ext.primaryContainer,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(AppIcons.RssFeed, contentDescription = null, tint = MaterialTheme.colors.primary)
                                }
                            }
                            Spacer(Modifier.width(CadenceSpacing.md))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Add Any Podcast Feed", style = MaterialTheme.typography.subtitle1, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Paste an RSS or Atom feed URL to fetch episodes, show notes, chapter timestamps, and offline downloads.",
                                    style = MaterialTheme.typography.caption,
                                    color = ext.subtleText
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("Podcast RSS / Atom Feed URL") },
                        placeholder = { Text("https://feeds.example.com/podcast.xml") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (url.isNotBlank()) {
                                onConfirm(url, autoDownload)
                                onDismiss()
                            }
                        }),
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    clipboard.getText()?.text?.trim()?.takeIf { it.isNotBlank() }?.let { url = it }
                                }
                            ) {
                                Icon(AppIcons.ContentCopy, contentDescription = "Paste RSS URL")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("add_rss_url_input")
                    )

                    if (url.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = if (validUrl) Icons.Default.Check else AppIcons.Link,
                                contentDescription = null,
                                tint = if (validUrl) MaterialTheme.colors.primary else ext.subtleText,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (validUrl) "Ready to fetch and parse RSS feed" else "Enter a valid feed URL (https://...)",
                                style = MaterialTheme.typography.caption,
                                color = if (validUrl) MaterialTheme.colors.primary else ext.subtleText
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(CadenceRadius.md),
                        color = MaterialTheme.colors.surface,
                        border = BorderStroke(0.8.dp, ext.dividerColor),
                        modifier = Modifier.fillMaxWidth().clickable { autoDownload = !autoDownload }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = CadenceSpacing.md, vertical = CadenceSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Auto-Download New Episodes", style = MaterialTheme.typography.subtitle2)
                                Text("Queue future episodes for scheduled Wi-Fi download (respects Battery Saver)", style = MaterialTheme.typography.caption, color = ext.subtleText)
                            }
                            Switch(checked = autoDownload, onCheckedChange = { autoDownload = it })
                        }
                    }
                }

                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colors.surface)
                        .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        SingleLineButtonLabel("Cancel")
                    }
                    Button(
                        onClick = { onConfirm(url, autoDownload); onDismiss() },
                        enabled = url.isNotBlank(),
                        elevation = cadenceButtonElevation(),
                        modifier = Modifier.weight(1.4f)
                    ) {
                        SingleLineButtonLabel("Subscribe Feed")
                    }
                }
            }
        }
    }
}

@Composable
internal fun PodcastEpisodeReaderDialog(
    episode: PodcastEpisodeEntity,
    podcastTitle: String,
    isPlayingCurrent: Boolean,
    onPlay: () -> Unit,
    onPlayAtMs: (Long) -> Unit,
    onToggleFavorite: () -> Unit,
    onDownload: () -> Unit,
    onScheduleDownload: () -> Unit,
    onQueueNext: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val chapters = remember(episode.chaptersJson, episode.description) {
        RssFeedParser.decodeChapters(episode.chaptersJson, episode.description)
    }
    var selectedTab by remember { mutableIntStateOf(0) }
    val readerTabs = remember(chapters.size) {
        listOf("Show Notes", "Chapters (${chapters.size})")
    }
    val offlineReady = remember(episode.localFilePath, episode.downloadStatus) {
        episode.downloadStatus == StreamDownloadStatus.DOWNLOADED.name &&
            !episode.localFilePath.isNullOrBlank() &&
            File(episode.localFilePath).exists()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            color = MaterialTheme.colors.background,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("podcast_episode_reader_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                CadenceAdaptiveTopBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(AppIcons.MenuBook, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(20.dp))
                            Text("Episode Reader", style = MaterialTheme.typography.h6)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.Close, contentDescription = "Close Reader")
                        }
                    },
                    actions = {
                        Button(
                            onClick = { onPlay(); onDismiss() },
                            elevation = cadenceButtonElevation(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            SingleLineButtonLabel(if (episode.resumePositionMs > 2_000L) "Resume" else "Play")
                        }
                    }
                )
                Divider(color = ext.dividerColor, thickness = 0.6.dp)

                // Episode Hero Block
                Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.md)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TrackArtwork(
                                artworkUri = episode.artworkUrl,
                                contentUri = null,
                                contentDescription = episode.title,
                                placeholderKind = ArtworkKind.ALBUM,
                                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(CadenceRadius.sm))
                            )
                            Spacer(Modifier.width(CadenceSpacing.md))
                            Column(modifier = Modifier.weight(1f)) {
                                if (podcastTitle.isNotBlank()) {
                                    Text(
                                        text = podcastTitle,
                                        style = MaterialTheme.typography.caption,
                                        color = MaterialTheme.colors.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = episode.title,
                                    style = MaterialTheme.typography.subtitle1,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val meta = buildList {
                                    formatEpisodeDate(episode.publishedAtMs).takeIf { it.isNotBlank() }?.let { add(it) }
                                    if (episode.durationMs > 0L) add(TextNormalizer.formatDuration(episode.durationMs))
                                    if (offlineReady) add("Offline")
                                    else if (episode.autoDownloadQueued) add("Scheduled")
                                }.joinToString(" • ")
                                if (meta.isNotBlank()) {
                                    Text(meta, style = MaterialTheme.typography.caption.tabular(), color = ext.subtleText)
                                }
                            }
                        }

                        Spacer(Modifier.height(CadenceSpacing.sm))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CadenceFilterChip(
                                selected = episode.isLiked,
                                onClick = onToggleFavorite,
                                label = if (episode.isLiked) "Liked" else "Like",
                                leadingIcon = if (episode.isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder
                            )
                            CadenceFilterChip(
                                selected = offlineReady,
                                onClick = { if (!offlineReady) onDownload() },
                                label = if (offlineReady) "Offline Ready" else "Download",
                                leadingIcon = if (offlineReady) AppIcons.CloudDone else AppIcons.FileDownload
                            )
                            CadenceFilterChip(
                                selected = episode.autoDownloadQueued,
                                onClick = onScheduleDownload,
                                label = if (episode.autoDownloadQueued) "Scheduled" else "Schedule",
                                leadingIcon = AppIcons.Schedule
                            )
                            CadenceFilterChip(
                                selected = false,
                                onClick = onQueueNext,
                                label = "Next",
                                leadingIcon = AppIcons.PlaylistPlay
                            )
                        }
                    }
                }

                CadenceStringTabStrip(
                    tabs = readerTabs,
                    selectedIndex = selectedTab,
                    onSelectTab = { selectedTab = it },
                    fullWidth = true,
                    tagPrefix = "reader_tab_"
                )

                if (selectedTab == 0) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(CadenceSpacing.md)
                    ) {
                        Text(
                            text = episode.description.ifBlank { "No show notes or episode description provided by this feed." },
                            style = MaterialTheme.typography.body1,
                            color = MaterialTheme.colors.onSurface
                        )
                        if (isPlayingCurrent) {
                            Surface(
                                shape = RoundedCornerShape(CadenceRadius.sm),
                                color = ext.primaryContainer.copy(alpha = 0.45f)
                            ) {
                                Text(
                                    text = "Currently playing — tap Chapters tab to jump directly to sections.",
                                    style = MaterialTheme.typography.caption,
                                    color = MaterialTheme.colors.primary,
                                    modifier = Modifier.padding(CadenceSpacing.sm)
                                )
                            }
                        }
                    }
                } else {
                    if (chapters.isEmpty()) {
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(CadenceSpacing.xl),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(AppIcons.Timer, contentDescription = null, tint = ext.subtleText, modifier = Modifier.size(36.dp))
                                Text("No Chapters or Timestamps", style = MaterialTheme.typography.subtitle1, fontWeight = FontWeight.Medium)
                                Text(
                                    "Episodes with Podlove chapters or inline HH:MM:SS timestamps show clickable jump points here.",
                                    style = MaterialTheme.typography.caption,
                                    color = ext.subtleText
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = CadenceSpacing.sm)
                        ) {
                            items(chapters, key = { "${it.startMs}_${it.title}" }) { ch: PodcastChapter ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onPlayAtMs(ch.startMs)
                                            onDismiss()
                                        }
                                        .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.md),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(CadenceRadius.sm),
                                        color = ext.primaryContainer
                                    ) {
                                        Text(
                                            text = TextNormalizer.formatDuration(ch.startMs),
                                            style = MaterialTheme.typography.caption.tabular(),
                                            color = MaterialTheme.colors.primary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(CadenceSpacing.md))
                                    Text(
                                        text = ch.title,
                                        style = MaterialTheme.typography.body2,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(Icons.Default.PlayArrow, contentDescription = "Jump to chapter", tint = MaterialTheme.colors.primary)
                                }
                                Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = CadenceSpacing.lg))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PodcastSettingsDialog(
    podcast: PodcastEntity,
    totalEpisodesCount: Int = 0,
    unplayedEpisodesCount: Int = 0,
    downloadedEpisodesCount: Int = 0,
    policySummary: String = "",
    onSave: (autoDownload: Boolean, customSpeed: Float, skipIntroSec: Int, skipOutroSec: Int) -> Unit,
    onMarkOlderPlayed: () -> Unit,
    onMarkAllPlayed: (() -> Unit)? = null,
    onMarkAllUnplayed: (() -> Unit)? = null,
    onSyncFeed: (() -> Unit)? = null,
    onDownloadUnplayed: (() -> Unit)? = null,
    onQueueUnplayedSchedule: (() -> Unit)? = null,
    onDeleteShowDownloads: (() -> Unit)? = null,
    onRemovePodcast: (() -> Unit)? = null,
    onCopyFeedUrl: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val clipboard = LocalClipboardManager.current
    var autoDownload by remember(podcast.feedUrl) { mutableStateOf(podcast.autoDownload) }
    var customSpeed by remember(podcast.feedUrl) { mutableFloatStateOf(podcast.customSpeed) }
    var skipIntroSec by remember(podcast.feedUrl) { mutableIntStateOf(podcast.skipIntroSec.coerceIn(0, 180)) }
    var skipOutroSec by remember(podcast.feedUrl) { mutableIntStateOf(podcast.skipOutroSec.coerceIn(0, 180)) }
    var confirmRemove by remember { mutableStateOf(false) }

    val speedChoices = listOf(0f to "Global", 0.85f to "0.85x", 1.0f to "1.0x", 1.25f to "1.25x", 1.5f to "1.5x", 1.75f to "1.75x", 2.0f to "2.0x")
    val skipChoices = listOf(0, 10, 15, 30, 45, 60)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            color = MaterialTheme.colors.background,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("podcast_settings_fullscreen_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                CadenceAdaptiveTopBar(
                    title = {
                        Column {
                            Text("Show Settings", style = MaterialTheme.typography.h6)
                            Text(podcast.title, style = MaterialTheme.typography.caption, color = ext.subtleText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.Close, contentDescription = "Close Show Settings")
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                onSave(autoDownload, customSpeed, skipIntroSec, skipOutroSec)
                                onDismiss()
                            },
                            modifier = Modifier.testTag("show_settings_save_top_btn")
                        ) {
                            SingleLineButtonLabel("SAVE")
                        }
                    }
                )
                Divider(color = ext.dividerColor, thickness = 0.6.dp)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.md)
                ) {
                    // Show Identity & RSS Feed Card
                    Surface(
                        shape = RoundedCornerShape(CadenceRadius.md),
                        color = ext.elevatedSurface,
                        border = BorderStroke(0.6.dp, ext.subtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(CadenceSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TrackArtwork(
                                    artworkUri = podcast.artworkUrl,
                                    contentUri = null,
                                    contentDescription = podcast.title,
                                    placeholderKind = ArtworkKind.ALBUM,
                                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(CadenceRadius.sm))
                                )
                                Spacer(Modifier.width(CadenceSpacing.md))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(podcast.title, style = MaterialTheme.typography.subtitle1, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    val metaSub = listOfNotNull(
                                        podcast.author.takeIf { it.isNotBlank() },
                                        podcast.category.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ")
                                    if (metaSub.isNotBlank()) {
                                        Text(metaSub, style = MaterialTheme.typography.caption, color = MaterialTheme.colors.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (totalEpisodesCount > 0) {
                                        Text(
                                            text = "$totalEpisodesCount episodes • $unplayedEpisodesCount unplayed • $downloadedEpisodesCount offline",
                                            style = MaterialTheme.typography.caption.tabular(),
                                            color = ext.subtleText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(CadenceRadius.sm))
                                    .background(MaterialTheme.colors.surface)
                                    .clickable {
                                        clipboard.setText(AnnotatedString(podcast.feedUrl))
                                        onCopyFeedUrl?.invoke()
                                    }
                                    .padding(horizontal = CadenceSpacing.sm, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(AppIcons.RssFeed, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(podcast.feedUrl, style = MaterialTheme.typography.caption, color = ext.subtleText, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Icon(AppIcons.ContentCopy, contentDescription = "Copy RSS Feed URL", tint = MaterialTheme.colors.primary, modifier = Modifier.size(16.dp))
                            }
                            if (onSyncFeed != null) {
                                OutlinedButton(
                                    onClick = onSyncFeed,
                                    contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                    modifier = Modifier.fillMaxWidth().testTag("show_settings_sync_btn")
                                ) {
                                    Icon(AppIcons.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    SingleLineButtonLabel("Refresh / Sync Feed Now")
                                }
                            }
                        }
                    }

                    // Auto-Download & Scheduling Section
                    Surface(
                        shape = RoundedCornerShape(CadenceRadius.md),
                        color = MaterialTheme.colors.surface,
                        border = BorderStroke(0.6.dp, ext.subtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(CadenceSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { autoDownload = !autoDownload },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Auto-Download New Episodes", style = MaterialTheme.typography.subtitle2, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = policySummary.ifBlank { "Queues new episodes on Wi-Fi and respects Battery Saver" },
                                        style = MaterialTheme.typography.caption,
                                        color = ext.subtleText
                                    )
                                }
                                Switch(
                                    checked = autoDownload,
                                    onCheckedChange = { autoDownload = it },
                                    modifier = Modifier.testTag("show_settings_autodl_switch")
                                )
                            }
                            if (onDownloadUnplayed != null || onQueueUnplayedSchedule != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (onDownloadUnplayed != null) {
                                        OutlinedButton(
                                            onClick = onDownloadUnplayed,
                                            contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(AppIcons.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            SingleLineButtonLabel("Download Unplayed")
                                        }
                                    }
                                    if (onQueueUnplayedSchedule != null) {
                                        OutlinedButton(
                                            onClick = onQueueUnplayedSchedule,
                                            contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(AppIcons.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            SingleLineButtonLabel("Queue Schedule")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Show Playback Speed Section
                    Surface(
                        shape = RoundedCornerShape(CadenceRadius.md),
                        color = MaterialTheme.colors.surface,
                        border = BorderStroke(0.6.dp, ext.subtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(CadenceSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    customSpeed = if (customSpeed <= 0f) 1.25f else 0f
                                },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Use Global Default Speed", style = MaterialTheme.typography.subtitle2, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = if (customSpeed <= 0f) "Inheriting global podcast speed setting" else "Show speed locked to ${String.format(Locale.US, "%.2fx", customSpeed)}",
                                        style = MaterialTheme.typography.caption,
                                        color = ext.subtleText
                                    )
                                }
                                Switch(
                                    checked = customSpeed <= 0f,
                                    onCheckedChange = { useGlobal ->
                                        customSpeed = if (useGlobal) 0f else 1.25f
                                    }
                                )
                            }
                            if (customSpeed > 0f) {
                                Slider(
                                    value = customSpeed.coerceIn(0.5f, 3.0f),
                                    onValueChange = { raw ->
                                        customSpeed = (raw * 20f).roundToInt() / 20f
                                    },
                                    valueRange = 0.5f..3.0f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colors.primary,
                                        activeTrackColor = MaterialTheme.colors.primary
                                    )
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                speedChoices.forEach { (spd, label) ->
                                    CadenceFilterChip(
                                        selected = kotlin.math.abs(customSpeed - spd) < 0.02f,
                                        onClick = { customSpeed = spd },
                                        label = label
                                    )
                                }
                            }
                        }
                    }

                    // Trim Intro & Outro Section
                    Surface(
                        shape = RoundedCornerShape(CadenceRadius.md),
                        color = MaterialTheme.colors.surface,
                        border = BorderStroke(0.6.dp, ext.subtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(CadenceSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("Skip Intro", style = MaterialTheme.typography.subtitle2, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                TextButton(onClick = { skipIntroSec = (skipIntroSec - 5).coerceAtLeast(0) }) { Text("-5s") }
                                Text(if (skipIntroSec == 0) "Off" else "${skipIntroSec}s", style = MaterialTheme.typography.subtitle2.tabular(), color = MaterialTheme.colors.primary)
                                TextButton(onClick = { skipIntroSec = (skipIntroSec + 5).coerceAtMost(180) }) { Text("+5s") }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                skipChoices.forEach { sec ->
                                    CadenceFilterChip(
                                        selected = skipIntroSec == sec,
                                        onClick = { skipIntroSec = sec },
                                        label = if (sec == 0) "Off" else "${sec}s"
                                    )
                                }
                            }

                            Divider(color = ext.dividerColor, thickness = 0.6.dp)

                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("Skip Outro", style = MaterialTheme.typography.subtitle2, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                TextButton(onClick = { skipOutroSec = (skipOutroSec - 5).coerceAtLeast(0) }) { Text("-5s") }
                                Text(if (skipOutroSec == 0) "Off" else "${skipOutroSec}s", style = MaterialTheme.typography.subtitle2.tabular(), color = MaterialTheme.colors.primary)
                                TextButton(onClick = { skipOutroSec = (skipOutroSec + 5).coerceAtMost(180) }) { Text("+5s") }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                skipChoices.forEach { sec ->
                                    CadenceFilterChip(
                                        selected = skipOutroSec == sec,
                                        onClick = { skipOutroSec = sec },
                                        label = if (sec == 0) "Off" else "${sec}s"
                                    )
                                }
                            }
                        }
                    }

                    // Show Library & Cleanup Actions
                    Surface(
                        shape = RoundedCornerShape(CadenceRadius.md),
                        color = MaterialTheme.colors.surface,
                        border = BorderStroke(0.6.dp, ext.subtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(CadenceSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                        ) {
                            Text("Show Episode & Storage Actions", style = MaterialTheme.typography.subtitle2, fontWeight = FontWeight.SemiBold)
                            OutlinedButton(
                                onClick = { onMarkOlderPlayed(); onDismiss() },
                                contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                SingleLineButtonLabel("Mark Older Episodes as Played")
                            }
                            if (onMarkAllPlayed != null || onMarkAllUnplayed != null) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (onMarkAllPlayed != null) {
                                        OutlinedButton(
                                            onClick = onMarkAllPlayed,
                                            contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            SingleLineButtonLabel("Mark All Played")
                                        }
                                    }
                                    if (onMarkAllUnplayed != null) {
                                        OutlinedButton(
                                            onClick = onMarkAllUnplayed,
                                            contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            SingleLineButtonLabel("Mark All Unplayed")
                                        }
                                    }
                                }
                            }
                            if (onDeleteShowDownloads != null) {
                                OutlinedButton(
                                    onClick = onDeleteShowDownloads,
                                    contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    SingleLineButtonLabel("Clear Offline Episode Files ($downloadedEpisodesCount)")
                                }
                            }
                            if (onRemovePodcast != null) {
                                OutlinedButton(
                                    onClick = { confirmRemove = true },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colors.error),
                                    contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    SingleLineButtonLabel("Remove Podcast & Offline Files", color = MaterialTheme.colors.error)
                                }
                            }
                        }
                    }
                }

                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colors.surface)
                        .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        SingleLineButtonLabel("Cancel")
                    }
                    Button(
                        onClick = {
                            onSave(autoDownload, customSpeed, skipIntroSec, skipOutroSec)
                            onDismiss()
                        },
                        elevation = cadenceButtonElevation(),
                        modifier = Modifier.weight(1.4f).testTag("show_settings_save_btn")
                    ) {
                        SingleLineButtonLabel("Save Show Settings")
                    }
                }
            }
        }
    }

    if (confirmRemove && onRemovePodcast != null) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { Text("Remove Podcast?") },
            text = { Text("Unsubscribe from \"${podcast.title}\" and delete all of its downloaded offline files?") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmRemove = false
                        onRemovePodcast()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(backgroundColor = MaterialTheme.colors.error, contentColor = MaterialTheme.colors.onError)
                ) { SingleLineButtonLabel("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemove = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
internal fun ScheduleDownloadDialog(
    episode: PodcastEpisodeEntity,
    wifiOnly: Boolean,
    batterySaverPaused: Boolean,
    scheduleLabel: String,
    onQueueAutoDownload: () -> Unit,
    onDownloadNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Schedule Episode Download") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = episode.title,
                    style = MaterialTheme.typography.subtitle2,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append("Schedule: $scheduleLabel")
                        if (wifiOnly) append(" • Wi-Fi only")
                        if (batterySaverPaused) append(" • Battery Saver currently pauses background downloads")
                    },
                    style = MaterialTheme.typography.caption,
                    color = ext.subtleText
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onQueueAutoDownload(); onDismiss() },
                elevation = cadenceButtonElevation()
            ) {
                SingleLineButtonLabel("Queue Schedule")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                TextButton(onClick = { onDownloadNow(); onDismiss() }) { Text("Download Now") }
            }
        }
    )
}
