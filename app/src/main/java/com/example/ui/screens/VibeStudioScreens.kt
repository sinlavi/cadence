package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Surface
import androidx.compose.material.Switch
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.util.TextNormalizer
import com.example.data.db.TrackEntity
import com.example.player.QueueFlowOrganizer
import com.example.player.QuickVibePreset
import com.example.player.ScoredVibeTrack
import com.example.player.VibeAnalyzer
import com.example.player.WhiteNoiseEngine
import com.example.ui.components.ArtworkKind
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceButtonDefaults
import com.example.ui.components.CadenceFilterChip
import com.example.ui.components.CadenceLibraryPickerScreen
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.TrackArtwork
import com.example.ui.components.cleanUiTag
import com.example.ui.components.suggestDefaultPlaylistName
import com.example.ui.icons.AppIcons
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.MainViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VibeDetailScreen(
    presetId: String,
    viewModel: MainViewModel,
    currentTrackId: Long?,
    onBack: () -> Unit,
    onTrackMore: (TrackEntity) -> Unit,
    onOpenVibeRadio: (Long) -> Unit,
    onOpenVibeBuilder: () -> Unit,
    onAddToPlaylist: (List<Long>) -> Unit = {},
    onBatchTagEdit: (List<Long>) -> Unit = {},
    onOpenArtist: ((String) -> Unit)? = null,
    onOpenAlbum: ((String, String) -> Unit)? = null
) {
    BackHandler(onBack = onBack)

    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()

    val preset = remember(presetId) {
        QuickVibePreset.entries.firstOrNull { it.id == presetId } ?: QuickVibePreset.HARMONIC_MATCH
    }

    val playable = remember(allTracks) {
        allTracks.filter { !WhiteNoiseEngine.isWhiteNoiseTrack(it) }
    }

    var customSeedId by rememberSaveable(preset.id) { mutableStateOf<Long?>(null) }
    var showSeedPicker by remember { mutableStateOf(false) }
    var djFlowEnabled by rememberSaveable(preset.id) { mutableStateOf(false) }
    var rouletteNonce by rememberSaveable(preset.id) { mutableIntStateOf(0) }
    var showSaveDialog by remember { mutableStateOf(false) }

    val resolvedSeedTrack = remember(preset, playable, customSeedId, currentTrackId, playback.currentTrack) {
        if (preset != QuickVibePreset.HARMONIC_MATCH) {
            null
        } else {
            val wantedId = customSeedId ?: currentTrackId ?: playback.currentTrack?.id
            playable.firstOrNull { it.id == wantedId }
                ?: playable.maxByOrNull { t ->
                    val p = VibeAnalyzer.analyze(t)
                    (if (p.keyInfo != null) 4 else 0) +
                        (if (p.hasTaggedBpm) 3 else 0) +
                        (if (t.isFavorite) 2 else 0) +
                        t.playCount.coerceAtMost(5)
                }
        }
    }

    val scoredItems = remember(preset, playable, resolvedSeedTrack, rouletteNonce, djFlowEnabled) {
        QueueFlowOrganizer.scoreQuickVibeCandidates(
            preset = preset,
            tracks = playable,
            seedTrack = resolvedSeedTrack,
            limit = 80,
            applyDjFlow = djFlowEnabled
        )
    }
    val displayedTracks = remember(scoredItems) { scoredItems.map { it.track } }
    val statusBadgeByTrackId = remember(scoredItems) {
        scoredItems.associate { item ->
            val badge = buildString {
                item.profile.keyInfo?.let { append(it.camelotCode) }
                if (item.profile.effectiveBpm > 0) {
                    if (isNotEmpty()) append(" • ")
                    append("${item.profile.effectiveBpm}")
                }
            }
            item.track.id to badge.takeIf { it.isNotEmpty() }
        }
    }
    val avgBpm = remember(scoredItems) {
        val bpms = scoredItems.map { it.profile.effectiveBpm }.filter { it > 0 }
        if (bpms.isEmpty()) 0 else bpms.average().roundToInt()
    }
    val topKeys = remember(scoredItems) {
        scoredItems.mapNotNull { it.profile.keyInfo?.camelotCode }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(3)
            .map { it.key }
    }
    val cleanSeedTitle = resolvedSeedTrack?.let { cleanUiTag(it.title) }
    val heroBadgeText = remember(preset, cleanSeedTitle, avgBpm, topKeys) {
        when {
            preset == QuickVibePreset.HARMONIC_MATCH && !cleanSeedTitle.isNullOrBlank() ->
                "SEED: $cleanSeedTitle"
            avgBpm > 0 && topKeys.isNotEmpty() ->
                "~$avgBpm BPM • ${topKeys.first()}"
            avgBpm > 0 -> "~$avgBpm AVG BPM"
            else -> "VIBE MIX"
        }
    }

    if (showSeedPicker) {
        VibeSingleTrackPickerModal(
            title = "Select Harmonic Seed Track",
            tracks = playable,
            onSelect = { track ->
                customSeedId = track.id
                showSeedPicker = false
            },
            onDismiss = { showSeedPicker = false }
        )
    }

    if (showSaveDialog) {
        val suggested = remember(playlists, preset.label) {
            suggestDefaultPlaylistName(
                existingNames = playlists.map { it.name },
                baseName = preset.label
            )
        }
        SaveVibePlaylistDialog(
            initialName = suggested,
            trackCount = displayedTracks.size,
            onSave = { name ->
                viewModel.saveCustomTrackPlaylist(
                    name = name,
                    description = "${preset.label}: ${preset.subtitle}",
                    tracks = displayedTracks
                )
                showSaveDialog = false
            },
            onDismiss = { showSaveDialog = false }
        )
    }

    val radioSeedId = resolvedSeedTrack?.id ?: displayedTracks.firstOrNull()?.id ?: -1L
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("vibe_detail_screen")
    ) {
        TrackCollectionDetailScreen(
            title = preset.label,
            subtitle = "${displayedTracks.size} tracks",
            descriptionText = preset.subtitle,
            heroBadgeText = heroBadgeText,
            heroIcon = quickVibeIcon(preset),
            tracks = displayedTracks,
            currentTrackId = currentTrackId,
            onBack = onBack,
            onPlayAll = { idx, shuf ->
                viewModel.playCustomTrackList(
                    tracks = displayedTracks,
                    startIndex = idx,
                    shuffle = shuf,
                    statusMessage = if (shuf) {
                        "Shuffling ${preset.label} (${displayedTracks.size} tracks)"
                    } else {
                        "Playing ${preset.label} (${displayedTracks.size} tracks)"
                    }
                )
            },
            onPlayNext = { chosen -> viewModel.queueNextCustomTracks(chosen, preset.label) },
            onQueueTracks = { chosen -> viewModel.appendCustomTracksToQueue(chosen, preset.label) },
            onAddToPlaylist = onAddToPlaylist,
            onBatchTagEdit = onBatchTagEdit,
            onShareTracks = { chosen -> viewModel.shareTracks(chosen) },
            onShareTracklist = { listTitle, listTracks -> viewModel.shareTracklistAsText(listTitle, listTracks) },
            onToggleFavorite = { tr -> viewModel.toggleFavorite(tr) },
            onTrackMore = onTrackMore,
            onOpenArtist = onOpenArtist,
            onOpenAlbum = onOpenAlbum,
            onSaveAsPlaylist = { showSaveDialog = true },
            viewModel = viewModel,
            topBarExtraActions = {
                if (preset == QuickVibePreset.ROULETTE) {
                    IconButton(
                        onClick = { rouletteNonce++ },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("vibe_detail_reshuffle")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reshuffle Roulette")
                    }
                }
            },
            trackStatusBadgeProvider = { tr -> statusBadgeByTrackId[tr.id] },
            heroExtraContent = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CadenceFilterChip(
                        selected = djFlowEnabled,
                        onClick = { djFlowEnabled = !djFlowEnabled },
                        label = "Harmonic DJ Flow",
                        leadingIcon = AppIcons.Tune,
                        modifier = Modifier.testTag("vibe_detail_dj_flow")
                    )
                    if (preset == QuickVibePreset.HARMONIC_MATCH) {
                        CadenceFilterChip(
                            selected = resolvedSeedTrack != null,
                            onClick = { showSeedPicker = true },
                            label = cleanSeedTitle?.let { "Seed: ${it.take(16)}" } ?: "Choose Seed",
                            leadingIcon = AppIcons.Key,
                            modifier = Modifier.testTag("vibe_detail_change_seed_btn")
                        )
                    }
                    if (radioSeedId > 0L) {
                        CadenceFilterChip(
                            selected = false,
                            onClick = { onOpenVibeRadio(radioSeedId) },
                            label = "Vibe Radio",
                            leadingIcon = AppIcons.Radio,
                            modifier = Modifier.testTag("vibe_detail_open_radio")
                        )
                    }
                    CadenceFilterChip(
                        selected = false,
                        onClick = onOpenVibeBuilder,
                        label = "Harmony Search",
                        leadingIcon = AppIcons.AutoAwesome,
                        modifier = Modifier.testTag("vibe_detail_open_builder")
                    )
                }
            }
        )
    }
}

@Composable
private fun ScoredVibeTrackRow(
    index: Int,
    item: ScoredVibeTrack,
    isPlayingCurrent: Boolean,
    transitionLabel: String? = null,
    transitionSmooth: Boolean = false,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    hPad: androidx.compose.ui.unit.Dp
) {
    val ext = LocalCadenceTheme.current
    Column(modifier = Modifier.fillMaxWidth()) {
        if (!transitionLabel.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (transitionSmooth) ext.primaryContainer.copy(alpha = 0.35f) else ext.tonalSurface.copy(alpha = 0.5f))
                    .padding(horizontal = hPad, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = AppIcons.Tune,
                    contentDescription = null,
                    tint = if (transitionSmooth) MaterialTheme.colors.primary else ext.subtleText,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = transitionLabel,
                    style = MaterialTheme.typography.caption.tabular(),
                    color = if (transitionSmooth) MaterialTheme.colors.primary else ext.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isPlayingCurrent) ext.primaryContainer.copy(alpha = 0.28f) else MaterialTheme.colors.surface)
                .clickable(onClick = onClick)
                .padding(start = hPad, end = CadenceSpacing.xs, top = CadenceSpacing.sm, bottom = CadenceSpacing.sm)
                .testTag("vibe_track_row_${item.track.id}"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${index + 1}",
                style = MaterialTheme.typography.caption.tabular(),
                color = if (isPlayingCurrent) MaterialTheme.colors.primary else ext.subtleText,
                modifier = Modifier.width(24.dp)
            )
            TrackArtwork(
                artworkUri = item.track.artworkUri,
                contentUri = item.track.contentUri,
                contentDescription = item.track.title,
                placeholderKind = ArtworkKind.TRACK,
                modifier = Modifier.size(44.dp)
            )
            Spacer(Modifier.width(CadenceSpacing.sm))
            Column(modifier = Modifier.weight(1f).widthIn(min = 0.dp)) {
                Text(
                    text = cleanUiTag(item.track.title),
                    style = MaterialTheme.typography.subtitle1,
                    fontWeight = if (isPlayingCurrent) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isPlayingCurrent) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${cleanUiTag(item.track.artist)} • ${item.reason}",
                    style = MaterialTheme.typography.caption.tabular(),
                    color = ext.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val metaBadge = buildString {
                item.profile.keyInfo?.let { append(it.camelotCode) }
                if (item.profile.effectiveBpm > 0) {
                    if (isNotEmpty()) append(" • ")
                    append("${item.profile.effectiveBpm}")
                }
            }
            if (metaBadge.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = ext.tonalSurface,
                    modifier = Modifier.padding(start = 6.dp)
                ) {
                    Text(
                        text = metaBadge,
                        style = MaterialTheme.typography.caption.tabular(),
                        color = MaterialTheme.colors.primary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("vibe_track_more_${item.track.id}")
            ) {
                Icon(Icons.Default.MoreVert, contentDescription = "More options")
            }
        }
        Divider(color = ext.dividerColor, thickness = 0.6.dp)
    }
}

@Composable
private fun VibeSingleTrackPickerModal(
    title: String,
    tracks: List<TrackEntity>,
    onSelect: (TrackEntity) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CadenceLibraryPickerScreen(
            title = title,
            allTracks = tracks,
            multiSelect = false,
            onSelectSingle = onSelect,
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun SaveVibePlaylistDialog(
    initialName: String,
    trackCount: Int,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save as Playlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                Text(
                    text = "Save these $trackCount curated tracks into a regular playlist.",
                    style = MaterialTheme.typography.body2
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("save_vibe_playlist_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("save_vibe_playlist_confirm_btn")
            ) {
                SingleLineButtonLabel("SAVE")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                SingleLineButtonLabel("CANCEL")
            }
        }
    )
}

private fun quickVibeIcon(preset: QuickVibePreset) = when (preset) {
    QuickVibePreset.HARMONIC_MATCH -> AppIcons.Tune
    QuickVibePreset.LATE_NIGHT -> AppIcons.NightsStay
    QuickVibePreset.HIGH_ENERGY -> AppIcons.Bolt
    QuickVibePreset.FEEL_GOOD -> AppIcons.Celebration
    QuickVibePreset.DEEP_FOCUS -> AppIcons.Spa
    QuickVibePreset.HI_RES_AUDIOPHILE -> AppIcons.HighQuality
    QuickVibePreset.HIDDEN_GEMS -> AppIcons.AutoAwesome
    QuickVibePreset.ROULETTE -> AppIcons.Shuffle
}
