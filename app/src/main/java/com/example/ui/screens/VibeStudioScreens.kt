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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.Divider
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.RangeSlider
import androidx.compose.material.Slider
import androidx.compose.material.Surface
import androidx.compose.material.Switch
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.util.TextNormalizer
import com.example.data.db.TrackEntity
import com.example.player.MusicalKeyInfo
import com.example.player.QueueFlowOrganizer
import com.example.player.QuickVibePreset
import com.example.player.ScoredVibeTrack
import com.example.player.VibeAnalyzer
import com.example.player.VibeCategory
import com.example.player.VibeFlowOrdering
import com.example.player.VibePlaylistBuilderConfig
import com.example.player.VibeRadioBlendMode
import com.example.player.VibeRadioConfig
import com.example.player.VibeTransitionInfo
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
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.MainViewModel
import kotlin.math.roundToInt

private enum class VibeDetailSortMode(val label: String) {
    BEST_MATCH("Best Match"),
    DJ_FLOW("Harmonic DJ Flow"),
    BPM("Tempo (BPM)"),
    ENERGY("Energy")
}

private enum class BpmQuickRange(
    val label: String,
    val minBpm: Int?,
    val maxBpm: Int?
) {
    ANY("Any BPM", null, null),
    SLOW("65–95", 65, 95),
    MID("95–120", 95, 120),
    UPBEAT("120–145", 120, 145),
    FAST("145+", 145, null)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VibeDetailScreen(
    presetId: String,
    viewModel: MainViewModel,
    currentTrackId: Long?,
    onBack: () -> Unit,
    onTrackMore: (TrackEntity) -> Unit,
    onOpenVibeRadio: (Long) -> Unit,
    onOpenVibeBuilder: () -> Unit
) {
    BackHandler(onBack = onBack)

    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg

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
    var sortMode by rememberSaveable(preset.id) { mutableStateOf(VibeDetailSortMode.BEST_MATCH) }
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

    val baseScored = remember(preset, playable, resolvedSeedTrack, rouletteNonce) {
        QueueFlowOrganizer.scoreQuickVibeCandidates(
            preset = preset,
            tracks = playable,
            seedTrack = resolvedSeedTrack,
            limit = 80,
            applyDjFlow = false
        )
    }

    val displayedItems = remember(baseScored, sortMode) {
        when (sortMode) {
            VibeDetailSortMode.BEST_MATCH -> baseScored
            VibeDetailSortMode.DJ_FLOW -> {
                if (baseScored.size <= 2) baseScored
                else {
                    val byId = baseScored.associateBy { it.track.id }
                    QueueFlowOrganizer.organizeMagicDjFlow(baseScored.map { it.track }, currentIndex = 0)
                        .map { t -> byId[t.id] ?: ScoredVibeTrack(t, VibeAnalyzer.analyze(t), 50.0, "") }
                }
            }
            VibeDetailSortMode.BPM -> baseScored.sortedWith(
                compareByDescending<ScoredVibeTrack> { it.profile.effectiveBpm > 0 }
                    .thenBy { it.profile.effectiveBpm }
                    .thenByDescending { it.score }
            )
            VibeDetailSortMode.ENERGY -> baseScored.sortedByDescending { it.profile.energy }
        }
    }

    val displayedTracks = remember(displayedItems) { displayedItems.map { it.track } }
    val totalDurationMs = remember(displayedTracks) { displayedTracks.sumOf { it.durationMs.coerceAtLeast(0L) } }
    val avgBpm = remember(displayedItems) {
        val bpms = displayedItems.map { it.profile.effectiveBpm }.filter { it > 0 }
        if (bpms.isEmpty()) 0 else bpms.average().roundToInt()
    }
    val topKeys = remember(displayedItems) {
        displayedItems.mapNotNull { it.profile.keyInfo?.camelotCode }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(3)
            .map { it.key }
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .testTag("vibe_detail_screen")
    ) {
        CadenceAdaptiveTopBar(
            title = {
                Text(
                    text = preset.label,
                    style = MaterialTheme.typography.h6,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("vibe_detail_back")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                if (preset == QuickVibePreset.ROULETTE) {
                    IconButton(
                        onClick = { rouletteNonce++ },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("vibe_detail_reshuffle")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reshuffle Roulette")
                    }
                }
                IconButton(
                    onClick = onOpenVibeBuilder,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("vibe_detail_open_builder")
                ) {
                    Icon(AppIcons.Tune, contentDescription = "Open Vibe & Harmony Builder")
                }
            }
        )
        Divider(color = ext.dividerColor)

        if (displayedItems.isEmpty()) {
            EmptyStateView(
                title = "No Tracks Found",
                subtitle = "Scan your music folder or analyze track BPM & Key tags to unlock ${preset.label}.",
                icon = AppIcons.AutoAwesome,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = CadenceSpacing.xxl)
            ) {
                item(key = "vibe_hero") {
                    Surface(
                        color = ext.elevatedSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(CadenceRadius.sm),
                                    color = ext.primaryContainer
                                ) {
                                    Icon(
                                        imageVector = quickVibeIcon(preset),
                                        contentDescription = null,
                                        tint = MaterialTheme.colors.primary,
                                        modifier = Modifier.padding(10.dp).size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.subtitle,
                                        style = MaterialTheme.typography.body2,
                                        color = MaterialTheme.colors.onSurface
                                    )
                                    val statsParts = buildList {
                                        add("${displayedTracks.size} tracks")
                                        add(TextNormalizer.formatDuration(totalDurationMs))
                                        if (avgBpm > 0) add("~$avgBpm avg BPM")
                                        if (topKeys.isNotEmpty()) add("Keys: ${topKeys.joinToString(", ")}")
                                    }
                                    Text(
                                        text = statsParts.joinToString(" • "),
                                        style = MaterialTheme.typography.caption.tabular(),
                                        color = ext.subtleText
                                    )
                                }
                            }

                            if (preset == QuickVibePreset.HARMONIC_MATCH && resolvedSeedTrack != null) {
                                val seedProfile = remember(resolvedSeedTrack) { VibeAnalyzer.analyze(resolvedSeedTrack) }
                                Surface(
                                    shape = RoundedCornerShape(CadenceRadius.sm),
                                    color = MaterialTheme.colors.surface,
                                    border = BorderStroke(0.6.dp, ext.subtleBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(CadenceSpacing.sm),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                    ) {
                                        TrackArtwork(
                                            artworkUri = resolvedSeedTrack.artworkUri,
                                            contentUri = resolvedSeedTrack.contentUri,
                                            contentDescription = resolvedSeedTrack.title,
                                            placeholderKind = ArtworkKind.TRACK,
                                            modifier = Modifier.size(40.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Harmonic Anchor: ${cleanUiTag(resolvedSeedTrack.title)}",
                                                style = MaterialTheme.typography.subtitle2,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = seedProfile.compactSummary(),
                                                style = MaterialTheme.typography.caption.tabular(),
                                                color = MaterialTheme.colors.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { showSeedPicker = true },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag("vibe_detail_change_seed_btn")
                                        ) {
                                            SingleLineButtonLabel("SEED")
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                            ) {
                                Button(
                                    onClick = {
                                        viewModel.playCustomTrackList(
                                            tracks = displayedTracks,
                                            startIndex = 0,
                                            shuffle = false,
                                            statusMessage = "Playing ${preset.label} (${displayedTracks.size} tracks)"
                                        )
                                    },
                                    contentPadding = CadenceButtonDefaults.StandardContentPadding,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                        .testTag("vibe_detail_play_all")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    SingleLineButtonLabel("PLAY ALL")
                                }
                                OutlinedButton(
                                    onClick = {
                                        viewModel.playCustomTrackList(
                                            tracks = displayedTracks,
                                            startIndex = 0,
                                            shuffle = true,
                                            statusMessage = "Shuffling ${preset.label} (${displayedTracks.size} tracks)"
                                        )
                                    },
                                    contentPadding = CadenceButtonDefaults.StandardContentPadding,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                        .testTag("vibe_detail_shuffle")
                                ) {
                                    Icon(AppIcons.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    SingleLineButtonLabel("SHUFFLE")
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                            ) {
                                CadenceFilterChip(
                                    selected = false,
                                    onClick = { viewModel.queueNextCustomTracks(displayedTracks, preset.label) },
                                    label = "Play Next",
                                    leadingIcon = AppIcons.QueueMusic,
                                    modifier = Modifier.testTag("vibe_detail_play_next")
                                )
                                CadenceFilterChip(
                                    selected = false,
                                    onClick = { viewModel.appendCustomTracksToQueue(displayedTracks, preset.label) },
                                    label = "Queue",
                                    leadingIcon = AppIcons.PlaylistAdd,
                                    modifier = Modifier.testTag("vibe_detail_add_queue")
                                )
                                CadenceFilterChip(
                                    selected = false,
                                    onClick = { showSaveDialog = true },
                                    label = "Save Playlist",
                                    leadingIcon = AppIcons.Save,
                                    modifier = Modifier.testTag("vibe_detail_save_playlist")
                                )
                                val radioSeedId = resolvedSeedTrack?.id ?: displayedTracks.firstOrNull()?.id ?: -1L
                                if (radioSeedId > 0L) {
                                    CadenceFilterChip(
                                        selected = false,
                                        onClick = { onOpenVibeRadio(radioSeedId) },
                                        label = "Vibe Radio",
                                        leadingIcon = AppIcons.Radio,
                                        modifier = Modifier.testTag("vibe_detail_open_radio")
                                    )
                                }
                            }
                        }
                    }
                    Divider(color = ext.dividerColor)
                }

                item(key = "vibe_sort_strip") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = hPad, vertical = CadenceSpacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(VibeDetailSortMode.entries, key = { it.name }) { mode ->
                            CadenceFilterChip(
                                selected = sortMode == mode,
                                onClick = { sortMode = mode },
                                label = mode.label,
                                leadingIcon = if (mode == VibeDetailSortMode.DJ_FLOW) AppIcons.Tune else null,
                                modifier = Modifier.testTag("vibe_detail_sort_${mode.name.lowercase()}")
                            )
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }

                itemsIndexed(
                    items = displayedItems,
                    key = { _, item -> "vd_${item.track.id}" }
                ) { index, item ->
                    val transition = if (index > 0) {
                        QueueFlowOrganizer.describeTransition(displayedItems[index - 1].profile, item.profile)
                    } else null
                    ScoredVibeTrackRow(
                        index = index,
                        item = item,
                        isPlayingCurrent = playback.currentTrack?.id == item.track.id,
                        transitionLabel = if (sortMode == VibeDetailSortMode.DJ_FLOW) transition?.label?.takeIf { it.isNotBlank() } else null,
                        onClick = {
                            viewModel.playCustomTrackList(
                                tracks = displayedTracks,
                                startIndex = index,
                                shuffle = false
                            )
                        },
                        onMoreClick = { onTrackMore(item.track) },
                        hPad = hPad
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VibeRadioScreen(
    initialSeedTrackId: Long = -1L,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onTrackMore: (TrackEntity) -> Unit
) {
    BackHandler(onBack = onBack)

    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg

    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()

    val playable = remember(allTracks) {
        allTracks.filter { !WhiteNoiseEngine.isWhiteNoiseTrack(it) }
    }

    var selectedSeedId by rememberSaveable(initialSeedTrackId) {
        mutableStateOf(initialSeedTrackId.takeIf { it > 0L })
    }
    var showSeedPicker by remember { mutableStateOf(false) }
    var controlsExpanded by rememberSaveable { mutableStateOf(true) }
    var showSaveDialog by remember { mutableStateOf(false) }

    var blendMode by rememberSaveable { mutableStateOf(VibeRadioBlendMode.BALANCED_RADIO) }
    var lockHarmonicKey by rememberSaveable { mutableStateOf(false) }
    var lockTempo by rememberSaveable { mutableStateOf(false) }
    var allowHalfDoubleBpm by rememberSaveable { mutableStateOf(true) }
    var tempoTolerancePct by rememberSaveable { mutableIntStateOf(12) }
    var preferGenreAffinity by rememberSaveable { mutableStateOf(true) }
    var preferEraAffinity by rememberSaveable { mutableStateOf(true) }
    var avoidSameArtistBackToBack by rememberSaveable { mutableStateOf(true) }
    var maxTracks by rememberSaveable { mutableIntStateOf(30) }

    val seedTrack = remember(playable, selectedSeedId, playback.currentTrack) {
        playable.firstOrNull { it.id == selectedSeedId }
            ?: playback.currentTrack?.takeIf { !WhiteNoiseEngine.isWhiteNoiseTrack(it) }
            ?: playable.maxByOrNull { t ->
                val p = VibeAnalyzer.analyze(t)
                (if (p.keyInfo != null) 4 else 0) +
                    (if (p.hasTaggedBpm) 3 else 0) +
                    (if (t.isFavorite) 2 else 0) +
                    t.playCount.coerceAtMost(5)
            }
    }

    val config = remember(
        blendMode,
        lockHarmonicKey,
        lockTempo,
        allowHalfDoubleBpm,
        tempoTolerancePct,
        preferGenreAffinity,
        preferEraAffinity,
        avoidSameArtistBackToBack,
        maxTracks
    ) {
        VibeRadioConfig(
            blendMode = blendMode,
            lockHarmonicKey = lockHarmonicKey,
            lockTempo = lockTempo,
            allowHalfDoubleBpm = allowHalfDoubleBpm,
            tempoTolerancePct = tempoTolerancePct,
            preferGenreAffinity = preferGenreAffinity,
            preferEraAffinity = preferEraAffinity,
            avoidSameArtistBackToBack = avoidSameArtistBackToBack,
            maxTracks = maxTracks
        )
    }

    val stationItems = remember(seedTrack, playable, config, settings.splitArtistNamesEnabled) {
        val seed = seedTrack ?: return@remember emptyList()
        QueueFlowOrganizer.buildVibeRadioTracks(
            seed = seed,
            tracks = playable,
            config = config,
            splitArtistsEnabled = settings.splitArtistNamesEnabled
        )
    }
    val stationTracks = remember(stationItems) { stationItems.map { it.track } }
    val seedProfile = remember(seedTrack) { seedTrack?.let { VibeAnalyzer.analyze(it) } }

    if (showSeedPicker) {
        VibeSingleTrackPickerModal(
            title = "Select Vibe Radio Seed",
            tracks = playable,
            onSelect = { track ->
                selectedSeedId = track.id
                showSeedPicker = false
            },
            onDismiss = { showSeedPicker = false }
        )
    }

    if (showSaveDialog && seedTrack != null) {
        val cleanSeedTitle = cleanUiTag(seedTrack.title)
        val suggested = remember(playlists, cleanSeedTitle) {
            suggestDefaultPlaylistName(
                existingNames = playlists.map { it.name },
                baseName = "$cleanSeedTitle Radio"
            )
        }
        SaveVibePlaylistDialog(
            initialName = suggested,
            trackCount = stationTracks.size,
            onSave = { name ->
                viewModel.saveCustomTrackPlaylist(
                    name = name,
                    description = "${blendMode.label} seeded from $cleanSeedTitle",
                    tracks = stationTracks
                )
                showSaveDialog = false
            },
            onDismiss = { showSaveDialog = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .testTag("vibe_radio_screen")
    ) {
        CadenceAdaptiveTopBar(
            title = {
                Text(
                    text = "Vibe & Similarity Radio",
                    style = MaterialTheme.typography.h6,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("vibe_radio_back")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(
                    onClick = { controlsExpanded = !controlsExpanded },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("vibe_radio_toggle_controls")
                ) {
                    Icon(
                        imageVector = AppIcons.Tune,
                        contentDescription = if (controlsExpanded) "Collapse Radio Controls" else "Expand Radio Controls"
                    )
                }
            }
        )
        Divider(color = ext.dividerColor)

        if (seedTrack == null) {
            EmptyStateView(
                title = "No Tracks Available",
                subtitle = "Scan local music files to launch Vibe & Similarity Radio.",
                icon = AppIcons.Radio,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = CadenceSpacing.xxl)
            ) {
                item(key = "radio_seed_card") {
                    Surface(
                        color = ext.elevatedSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                            ) {
                                TrackArtwork(
                                    artworkUri = seedTrack.artworkUri,
                                    contentUri = seedTrack.contentUri,
                                    contentDescription = seedTrack.title,
                                    placeholderKind = ArtworkKind.TRACK,
                                    modifier = Modifier.size(52.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "RADIO SEED",
                                        style = MaterialTheme.typography.overline,
                                        color = MaterialTheme.colors.primary
                                    )
                                    Text(
                                        text = cleanUiTag(seedTrack.title),
                                        style = MaterialTheme.typography.subtitle1,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = listOfNotNull(
                                            cleanUiTag(seedTrack.artist).takeIf { it.isNotBlank() },
                                            seedProfile?.compactSummary()
                                        ).joinToString(" • "),
                                        style = MaterialTheme.typography.caption.tabular(),
                                        color = ext.subtleText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                            ) {
                                OutlinedButton(
                                    onClick = { showSeedPicker = true },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("vibe_radio_pick_seed")
                                ) {
                                    SingleLineButtonLabel("CHOOSE SEED")
                                }
                                val nowPlayingTrack = playback.currentTrack?.takeIf { !WhiteNoiseEngine.isWhiteNoiseTrack(it) }
                                if (nowPlayingTrack != null && nowPlayingTrack.id != seedTrack.id) {
                                    OutlinedButton(
                                        onClick = { selectedSeedId = nowPlayingTrack.id },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("vibe_radio_use_playing")
                                    ) {
                                        SingleLineButtonLabel("USE NOW PLAYING")
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                            ) {
                                Button(
                                    onClick = {
                                        viewModel.playCustomTrackList(
                                            tracks = stationTracks,
                                            startIndex = 0,
                                            shuffle = false,
                                            statusMessage = "Started ${blendMode.label} (${stationTracks.size} tracks)"
                                        )
                                    },
                                    enabled = stationTracks.isNotEmpty(),
                                    contentPadding = CadenceButtonDefaults.StandardContentPadding,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                        .testTag("vibe_radio_start_btn")
                                ) {
                                    Icon(AppIcons.Radio, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    SingleLineButtonLabel("START RADIO (${stationTracks.size})")
                                }
                                OutlinedButton(
                                    onClick = { showSaveDialog = true },
                                    enabled = stationTracks.isNotEmpty(),
                                    contentPadding = CadenceButtonDefaults.StandardContentPadding,
                                    modifier = Modifier
                                        .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                        .testTag("vibe_radio_save_btn")
                                ) {
                                    Icon(AppIcons.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    SingleLineButtonLabel("SAVE")
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)) {
                                CadenceFilterChip(
                                    selected = false,
                                    onClick = { viewModel.queueNextCustomTracks(stationTracks, "radio tracks") },
                                    label = "Play Next",
                                    leadingIcon = AppIcons.QueueMusic,
                                    modifier = Modifier.testTag("vibe_radio_play_next")
                                )
                                CadenceFilterChip(
                                    selected = false,
                                    onClick = { viewModel.appendCustomTracksToQueue(stationTracks, "radio tracks") },
                                    label = "Add to Queue",
                                    leadingIcon = AppIcons.PlaylistAdd,
                                    modifier = Modifier.testTag("vibe_radio_add_queue")
                                )
                            }
                        }
                    }
                    Divider(color = ext.dividerColor)
                }

                item(key = "radio_controls") {
                    AnimatedVisibility(visible = controlsExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colors.surface)
                                .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                        ) {
                            Text(
                                text = "BLEND MODE",
                                style = MaterialTheme.typography.overline,
                                color = MaterialTheme.colors.primary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                            ) {
                                VibeRadioBlendMode.entries.forEach { mode ->
                                    CadenceFilterChip(
                                        selected = blendMode == mode,
                                        onClick = { blendMode = mode },
                                        label = mode.label,
                                        modifier = Modifier.testTag("vibe_radio_blend_${mode.name.lowercase()}")
                                    )
                                }
                            }
                            Text(
                                text = blendMode.subtitle,
                                style = MaterialTheme.typography.caption,
                                color = ext.subtleText
                            )

                            Divider(color = ext.dividerColor, thickness = 0.6.dp)

                            ToggleRow(
                                title = "Harmonic Key Lock (Camelot)",
                                subtitle = seedProfile?.keyInfo?.let {
                                    "Only match keys harmonically compatible with ${it.displayBadge}"
                                } ?: "Match harmonically compatible musical keys when tagged",
                                checked = lockHarmonicKey,
                                onCheckedChange = { lockHarmonicKey = it },
                                testTag = "vibe_radio_lock_key"
                            )

                            ToggleRow(
                                title = "Tempo Lock (BPM)",
                                subtitle = seedProfile?.effectiveBpm?.takeIf { it > 0 }?.let {
                                    "Stay within ±$tempoTolerancePct% of $it BPM"
                                } ?: "Restrict station tempo variance",
                                checked = lockTempo,
                                onCheckedChange = { lockTempo = it },
                                testTag = "vibe_radio_lock_bpm"
                            )

                            AnimatedVisibility(visible = lockTempo) {
                                Column(verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                                        verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                                    ) {
                                        listOf(6, 12, 20).forEach { tol ->
                                            CadenceFilterChip(
                                                selected = tempoTolerancePct == tol,
                                                onClick = { tempoTolerancePct = tol },
                                                label = "±$tol% BPM",
                                                modifier = Modifier.testTag("vibe_radio_tol_$tol")
                                            )
                                        }
                                        CadenceFilterChip(
                                            selected = allowHalfDoubleBpm,
                                            onClick = { allowHalfDoubleBpm = !allowHalfDoubleBpm },
                                            label = "Half / Double-Time",
                                            modifier = Modifier.testTag("vibe_radio_half_double")
                                        )
                                    }
                                }
                            }

                            Divider(color = ext.dividerColor, thickness = 0.6.dp)

                            Text(
                                text = "AFFINITY & FLOW",
                                style = MaterialTheme.typography.overline,
                                color = MaterialTheme.colors.primary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                            ) {
                                CadenceFilterChip(
                                    selected = preferGenreAffinity,
                                    onClick = { preferGenreAffinity = !preferGenreAffinity },
                                    label = "Genre Affinity",
                                    modifier = Modifier.testTag("vibe_radio_genre_affinity")
                                )
                                CadenceFilterChip(
                                    selected = preferEraAffinity,
                                    onClick = { preferEraAffinity = !preferEraAffinity },
                                    label = "Era Affinity",
                                    modifier = Modifier.testTag("vibe_radio_era_affinity")
                                )
                                CadenceFilterChip(
                                    selected = avoidSameArtistBackToBack,
                                    onClick = { avoidSameArtistBackToBack = !avoidSameArtistBackToBack },
                                    label = "DJ Artist Spacing",
                                    modifier = Modifier.testTag("vibe_radio_artist_spacing")
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                            ) {
                                Text(
                                    text = "Station Size:",
                                    style = MaterialTheme.typography.caption,
                                    color = ext.subtleText
                                )
                                listOf(15, 25, 40, 60).forEach { count ->
                                    CadenceFilterChip(
                                        selected = maxTracks == count,
                                        onClick = { maxTracks = count },
                                        label = "$count",
                                        modifier = Modifier.testTag("vibe_radio_size_$count")
                                    )
                                }
                            }
                        }
                    }
                    Divider(color = ext.dividerColor)
                }

                item(key = "radio_station_header") {
                    val totalDur = stationTracks.sumOf { it.durationMs.coerceAtLeast(0L) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LIVE STATION PREVIEW",
                            style = MaterialTheme.typography.overline,
                            color = MaterialTheme.colors.primary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${stationItems.size} tracks • ${TextNormalizer.formatDuration(totalDur)}",
                            style = MaterialTheme.typography.caption.tabular(),
                            color = ext.subtleText
                        )
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }

                if (stationItems.size <= 1 && (lockHarmonicKey || lockTempo)) {
                    item(key = "radio_strict_empty") {
                        EmptyStateView(
                            title = "Filters Too Narrow",
                            subtitle = "Try disabling Harmonic Key Lock or widening the BPM tolerance to include more similar tracks.",
                            icon = AppIcons.FilterList,
                            minHeight = 160.dp,
                            modifier = Modifier.fillMaxWidth().padding(CadenceSpacing.md)
                        )
                    }
                }

                itemsIndexed(
                    items = stationItems,
                    key = { _, item -> "vr_${item.track.id}" }
                ) { idx, item ->
                    val transition = if (idx > 0) {
                        QueueFlowOrganizer.describeTransition(stationItems[idx - 1].profile, item.profile)
                    } else null
                    ScoredVibeTrackRow(
                        index = idx,
                        item = item,
                        isPlayingCurrent = playback.currentTrack?.id == item.track.id,
                        transitionLabel = transition?.label?.takeIf { it.isNotBlank() },
                        onClick = {
                            viewModel.playCustomTrackList(
                                tracks = stationTracks,
                                startIndex = idx,
                                shuffle = false
                            )
                        },
                        onMoreClick = { onTrackMore(item.track) },
                        hPad = hPad
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterialApi::class)
@Composable
fun VibePlaylistBuilderScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onTrackMore: (TrackEntity) -> Unit
) {
    BackHandler(onBack = onBack)

    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg

    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()

    val playable = remember(allTracks) {
        allTracks.filter { !WhiteNoiseEngine.isWhiteNoiseTrack(it) }
    }

    var selectedVibe by rememberSaveable { mutableStateOf<VibeCategory?>(null) }
    var minEnergyPct by rememberSaveable { mutableIntStateOf(0) }
    var maxEnergyPct by rememberSaveable { mutableIntStateOf(100) }
    var minValencePct by rememberSaveable { mutableIntStateOf(0) }
    var maxValencePct by rememberSaveable { mutableIntStateOf(100) }
    var minGroovePct by rememberSaveable { mutableIntStateOf(0) }
    var maxAcousticPct by rememberSaveable { mutableIntStateOf(100) }
    var minBpmText by rememberSaveable { mutableStateOf("") }
    var maxBpmText by rememberSaveable { mutableStateOf("") }
    var allowHalfDoubleBpm by rememberSaveable { mutableStateOf(true) }
    var targetCamelot by rememberSaveable { mutableStateOf<String?>(null) }
    var includeCompatibleKeys by rememberSaveable { mutableStateOf(true) }
    var genreFilter by rememberSaveable { mutableStateOf("") }
    var ordering by rememberSaveable { mutableStateOf(VibeFlowOrdering.HARMONIC_DJ_FLOW) }
    var maxTracks by rememberSaveable { mutableIntStateOf(40) }
    var controlsExpanded by rememberSaveable { mutableStateOf(true) }
    var showSaveDialog by remember { mutableStateOf(false) }

    val availableKeys = remember(playable) {
        val counts = mutableMapOf<String, Int>()
        playable.forEach { t ->
            MusicalKeyInfo.parse(t.musicalKey)?.camelotCode?.let { code ->
                counts[code] = (counts[code] ?: 0) + 1
            }
        }
        val ordered = counts.entries
            .sortedByDescending { it.value }
            .map { it.key }
        if (ordered.isNotEmpty()) ordered
        else (1..12).flatMap { listOf("${it}A", "${it}B") }
    }

    val minBpmVal = remember(minBpmText) { minBpmText.trim().toIntOrNull()?.coerceIn(30, 260) }
    val maxBpmVal = remember(maxBpmText) { maxBpmText.trim().toIntOrNull()?.coerceIn(30, 260) }

    val builderConfig = remember(
        selectedVibe,
        minEnergyPct,
        maxEnergyPct,
        minValencePct,
        maxValencePct,
        minGroovePct,
        maxAcousticPct,
        minBpmVal,
        maxBpmVal,
        allowHalfDoubleBpm,
        targetCamelot,
        includeCompatibleKeys,
        genreFilter,
        ordering,
        maxTracks
    ) {
        val safeMinE = minEnergyPct.coerceAtMost(maxEnergyPct)
        val safeMaxE = maxEnergyPct.coerceAtLeast(safeMinE)
        val safeMinV = minValencePct.coerceAtMost(maxValencePct)
        val safeMaxV = maxValencePct.coerceAtLeast(safeMinV)
        VibePlaylistBuilderConfig(
            vibeCategory = selectedVibe,
            minEnergyPct = safeMinE,
            maxEnergyPct = safeMaxE,
            minValencePct = safeMinV,
            maxValencePct = safeMaxV,
            minGroovePct = minGroovePct,
            maxAcousticPct = maxAcousticPct,
            minBpm = minBpmVal,
            maxBpm = maxBpmVal,
            allowHalfDoubleBpm = allowHalfDoubleBpm,
            targetCamelotCode = targetCamelot,
            includeCompatibleKeys = includeCompatibleKeys,
            genreFilter = genreFilter,
            ordering = ordering,
            maxTracks = maxTracks
        )
    }

    val builtItems = remember(playable, builderConfig) {
        QueueFlowOrganizer.buildVibeHarmonyPlaylist(playable, builderConfig)
    }
    val builtTracks = remember(builtItems) { builtItems.map { it.track } }
    val smoothTransitionsCount = remember(builtItems) {
        if (builtItems.size <= 1) 0
        else (1 until builtItems.size).count { i ->
            QueueFlowOrganizer.describeTransition(builtItems[i - 1].profile, builtItems[i].profile).isSmooth
        }
    }

    fun suggestedMixTitle(): String {
        val parts = buildList {
            selectedVibe?.shortLabel?.let { add(it) }
            targetCamelot?.let { add(it) }
            if (minBpmVal != null && maxBpmVal != null) add("${minBpmVal}-${maxBpmVal} BPM")
            else if (minBpmVal != null) add("${minBpmVal}+ BPM")
        }
        val base = if (parts.isEmpty()) "Harmonic Vibe Mix" else parts.joinToString(" • ") + " Mix"
        return suggestDefaultPlaylistName(playlists.map { it.name }, base)
    }

    if (showSaveDialog) {
        SaveVibePlaylistDialog(
            initialName = suggestedMixTitle(),
            trackCount = builtTracks.size,
            onSave = { name ->
                val desc = buildList {
                    selectedVibe?.label?.let { add(it) }
                    targetCamelot?.let { code ->
                        add(if (includeCompatibleKeys) "Key $code ±Harmonic" else "Key $code")
                    }
                    if (minBpmVal != null || maxBpmVal != null) {
                        add("${minBpmVal ?: 40}-${maxBpmVal ?: 220} BPM")
                    }
                    add(ordering.label)
                }.joinToString(" • ")
                viewModel.saveCustomTrackPlaylist(
                    name = name,
                    description = desc,
                    tracks = builtTracks
                )
                showSaveDialog = false
            },
            onDismiss = { showSaveDialog = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .testTag("vibe_builder_screen")
    ) {
        CadenceAdaptiveTopBar(
            title = {
                Text(
                    text = "Vibe & Harmony Builder",
                    style = MaterialTheme.typography.h6,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("vibe_builder_back")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(
                    onClick = {
                        selectedVibe = null
                        minEnergyPct = 0
                        maxEnergyPct = 100
                        minValencePct = 0
                        maxValencePct = 100
                        minGroovePct = 0
                        maxAcousticPct = 100
                        minBpmText = ""
                        maxBpmText = ""
                        targetCamelot = null
                        genreFilter = ""
                        ordering = VibeFlowOrdering.HARMONIC_DJ_FLOW
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("vibe_builder_reset")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reset Builder Filters")
                }
                IconButton(
                    onClick = { controlsExpanded = !controlsExpanded },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("vibe_builder_toggle_controls")
                ) {
                    Icon(
                        imageVector = AppIcons.Tune,
                        contentDescription = if (controlsExpanded) "Hide Builder Controls" else "Show Builder Controls"
                    )
                }
            }
        )
        Divider(color = ext.dividerColor)

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = CadenceSpacing.md)
        ) {
            item(key = "builder_controls") {
                AnimatedVisibility(visible = controlsExpanded) {
                    Surface(
                        color = MaterialTheme.colors.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                        ) {
                            Text(
                                text = "1. VIBE MOOD",
                                style = MaterialTheme.typography.overline,
                                color = MaterialTheme.colors.primary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                            ) {
                                CadenceFilterChip(
                                    selected = selectedVibe == null,
                                    onClick = { selectedVibe = null },
                                    label = "All Vibes",
                                    modifier = Modifier.testTag("vibe_builder_vibe_all")
                                )
                                VibeCategory.entries.forEach { cat ->
                                    CadenceFilterChip(
                                        selected = selectedVibe == cat,
                                        onClick = { selectedVibe = if (selectedVibe == cat) null else cat },
                                        label = cat.shortLabel,
                                        modifier = Modifier.testTag("vibe_builder_vibe_${cat.name.lowercase()}")
                                    )
                                }
                            }

                            Divider(color = ext.dividerColor, thickness = 0.6.dp)

                            Text(
                                text = "2. SONIC PROFILE",
                                style = MaterialTheme.typography.overline,
                                color = MaterialTheme.colors.primary
                            )
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Energy Range", style = MaterialTheme.typography.caption, color = ext.subtleText)
                                    Text("$minEnergyPct% – $maxEnergyPct%", style = MaterialTheme.typography.caption.tabular(), color = MaterialTheme.colors.primary)
                                }
                                RangeSlider(
                                    value = minEnergyPct.toFloat()..maxEnergyPct.toFloat(),
                                    onValueChange = { r ->
                                        minEnergyPct = r.start.roundToInt().coerceIn(0, 100)
                                        maxEnergyPct = r.endInclusive.roundToInt().coerceIn(minEnergyPct, 100)
                                    },
                                    valueRange = 0f..100f
                                )
                            }
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Mood Brightness (Valence)", style = MaterialTheme.typography.caption, color = ext.subtleText)
                                    Text("$minValencePct% – $maxValencePct%", style = MaterialTheme.typography.caption.tabular(), color = MaterialTheme.colors.primary)
                                }
                                RangeSlider(
                                    value = minValencePct.toFloat()..maxValencePct.toFloat(),
                                    onValueChange = { r ->
                                        minValencePct = r.start.roundToInt().coerceIn(0, 100)
                                        maxValencePct = r.endInclusive.roundToInt().coerceIn(minValencePct, 100)
                                    },
                                    valueRange = 0f..100f
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.md)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Min Groove", style = MaterialTheme.typography.caption, color = ext.subtleText)
                                        Text("$minGroovePct%", style = MaterialTheme.typography.caption.tabular(), color = MaterialTheme.colors.primary)
                                    }
                                    Slider(
                                        value = minGroovePct.toFloat(),
                                        onValueChange = { minGroovePct = it.roundToInt().coerceIn(0, 100) },
                                        valueRange = 0f..100f
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Max Acoustic", style = MaterialTheme.typography.caption, color = ext.subtleText)
                                        Text("$maxAcousticPct%", style = MaterialTheme.typography.caption.tabular(), color = MaterialTheme.colors.primary)
                                    }
                                    Slider(
                                        value = maxAcousticPct.toFloat(),
                                        onValueChange = { maxAcousticPct = it.roundToInt().coerceIn(0, 100) },
                                        valueRange = 0f..100f
                                    )
                                }
                            }

                            Divider(color = ext.dividerColor, thickness = 0.6.dp)

                            Text(
                                text = "3. TEMPO & HARMONIC KEY",
                                style = MaterialTheme.typography.overline,
                                color = MaterialTheme.colors.primary
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(BpmQuickRange.entries, key = { it.name }) { rng ->
                                    val selected = minBpmVal == rng.minBpm && maxBpmVal == rng.maxBpm
                                    CadenceFilterChip(
                                        selected = selected,
                                        onClick = {
                                            minBpmText = rng.minBpm?.toString().orEmpty()
                                            maxBpmText = rng.maxBpm?.toString().orEmpty()
                                        },
                                        label = rng.label,
                                        modifier = Modifier.testTag("vibe_builder_bpm_${rng.name.lowercase()}")
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = minBpmText,
                                    onValueChange = { v -> minBpmText = v.filter { it.isDigit() }.take(3) },
                                    label = { Text("Min BPM") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f).testTag("vibe_builder_min_bpm")
                                )
                                OutlinedTextField(
                                    value = maxBpmText,
                                    onValueChange = { v -> maxBpmText = v.filter { it.isDigit() }.take(3) },
                                    label = { Text("Max BPM") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f).testTag("vibe_builder_max_bpm")
                                )
                                CadenceFilterChip(
                                    selected = allowHalfDoubleBpm,
                                    onClick = { allowHalfDoubleBpm = !allowHalfDoubleBpm },
                                    label = "½× / 2×",
                                    modifier = Modifier.testTag("vibe_builder_half_double")
                                )
                            }

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                item(key = "key_any") {
                                    CadenceFilterChip(
                                        selected = targetCamelot == null,
                                        onClick = { targetCamelot = null },
                                        label = "Any Key",
                                        leadingIcon = AppIcons.Key,
                                        modifier = Modifier.testTag("vibe_builder_key_any")
                                    )
                                }
                                items(availableKeys, key = { it }) { code ->
                                    val keyLabel = remember(code) {
                                        MusicalKeyInfo.parse(code)?.displayBadge ?: code
                                    }
                                    CadenceFilterChip(
                                        selected = targetCamelot == code,
                                        onClick = { targetCamelot = if (targetCamelot == code) null else code },
                                        label = keyLabel,
                                        modifier = Modifier.testTag("vibe_builder_key_$code")
                                    )
                                }
                            }

                            if (targetCamelot != null) {
                                ToggleRow(
                                    title = "Include Harmonic Neighbors (±1 & Relative Maj/Min)",
                                    subtitle = "Blend tracks on the Camelot wheel adjacent to $targetCamelot",
                                    checked = includeCompatibleKeys,
                                    onCheckedChange = { includeCompatibleKeys = it },
                                    testTag = "vibe_builder_compat_keys"
                                )
                            }

                            OutlinedTextField(
                                value = genreFilter,
                                onValueChange = { genreFilter = it },
                                label = { Text("Genre Keyword (optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("vibe_builder_genre")
                            )

                            Divider(color = ext.dividerColor, thickness = 0.6.dp)

                            Text(
                                text = "4. FLOW ORDER & SIZE",
                                style = MaterialTheme.typography.overline,
                                color = MaterialTheme.colors.primary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                            ) {
                                VibeFlowOrdering.entries.forEach { order ->
                                    CadenceFilterChip(
                                        selected = ordering == order,
                                        onClick = { ordering = order },
                                        label = order.label,
                                        modifier = Modifier.testTag("vibe_builder_order_${order.name.lowercase()}")
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                            ) {
                                Text("Max Tracks:", style = MaterialTheme.typography.caption, color = ext.subtleText)
                                listOf(20, 40, 60, 100).forEach { count ->
                                    CadenceFilterChip(
                                        selected = maxTracks == count,
                                        onClick = { maxTracks = count },
                                        label = "$count",
                                        modifier = Modifier.testTag("vibe_builder_cap_$count")
                                    )
                                }
                            }
                        }
                    }
                }
                Divider(color = ext.dividerColor)
            }

            item(key = "builder_preview_header") {
                val totalDur = builtTracks.sumOf { it.durationMs.coerceAtLeast(0L) }
                val totalTransitions = (builtItems.size - 1).coerceAtLeast(0)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ext.elevatedSurface)
                        .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CURATED MIX PREVIEW",
                            style = MaterialTheme.typography.overline,
                            color = MaterialTheme.colors.primary
                        )
                        val flowText = if (totalTransitions > 0) {
                            " • $smoothTransitionsCount/$totalTransitions smooth harmonic transitions"
                        } else ""
                        Text(
                            text = "${builtItems.size} tracks • ${TextNormalizer.formatDuration(totalDur)}$flowText",
                            style = MaterialTheme.typography.caption.tabular(),
                            color = ext.subtleText
                        )
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
            }

            if (builtItems.isEmpty()) {
                item(key = "builder_empty") {
                    EmptyStateView(
                        title = "No Tracks Match These Constraints",
                        subtitle = "Widen the Energy/BPM slider, clear the genre keyword, or allow Harmonic Neighbor keys.",
                        icon = AppIcons.Tune,
                        minHeight = 180.dp,
                        modifier = Modifier.fillMaxWidth().padding(CadenceSpacing.md)
                    )
                }
            } else {
                itemsIndexed(
                    items = builtItems,
                    key = { _, item -> "vb_${item.track.id}" }
                ) { index, item ->
                    val transition: VibeTransitionInfo? = if (index > 0) {
                        QueueFlowOrganizer.describeTransition(builtItems[index - 1].profile, item.profile)
                    } else null
                    ScoredVibeTrackRow(
                        index = index,
                        item = item,
                        isPlayingCurrent = playback.currentTrack?.id == item.track.id,
                        transitionLabel = transition?.label?.takeIf { it.isNotBlank() },
                        transitionSmooth = transition?.isSmooth == true,
                        onClick = {
                            viewModel.playCustomTrackList(
                                tracks = builtTracks,
                                startIndex = index,
                                shuffle = false
                            )
                        },
                        onMoreClick = { onTrackMore(item.track) },
                        hPad = hPad
                    )
                }
            }
        }

        Divider(color = ext.dividerColor)
        Surface(
            color = ext.elevatedSurface,
            modifier = Modifier.fillMaxWidth().navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { showSaveDialog = true },
                    enabled = builtTracks.isNotEmpty(),
                    contentPadding = CadenceButtonDefaults.StandardContentPadding,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                        .testTag("vibe_builder_save_btn")
                ) {
                    Icon(AppIcons.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    SingleLineButtonLabel("SAVE (${builtTracks.size})")
                }
                OutlinedButton(
                    onClick = {
                        viewModel.playCustomTrackList(
                            tracks = builtTracks,
                            startIndex = 0,
                            shuffle = false,
                            statusMessage = "Playing curated mix (${builtTracks.size} tracks)"
                        )
                    },
                    enabled = builtTracks.isNotEmpty(),
                    contentPadding = CadenceButtonDefaults.StandardContentPadding,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                        .testTag("vibe_builder_play_btn")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    SingleLineButtonLabel("PLAY MIX")
                }
                IconButton(
                    onClick = { viewModel.appendCustomTracksToQueue(builtTracks, "curated tracks") },
                    enabled = builtTracks.isNotEmpty(),
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("vibe_builder_queue_btn")
                ) {
                    Icon(AppIcons.PlaylistAdd, contentDescription = "Add curated mix to queue")
                }
            }
        }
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
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val ext = LocalCadenceTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = CadenceSpacing.sm)) {
            Text(
                text = title,
                style = MaterialTheme.typography.body2,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colors.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.caption,
                color = ext.subtleText
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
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
