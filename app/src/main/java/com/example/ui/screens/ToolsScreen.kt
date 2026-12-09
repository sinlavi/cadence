package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Checkbox
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.ScrollableTabRow
import androidx.compose.material.Surface
import androidx.compose.material.Switch
import androidx.compose.material.Tab
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.minimumInteractiveComponentSize
import com.example.ui.icons.AppIcons
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.model.EditableTrackTags
import com.example.core.model.LyricsCandidate
import com.example.core.model.MetadataCandidate
import com.example.core.util.TextNormalizer
import com.example.data.db.PlaylistCoverTuple
import com.example.data.db.TrackEntity
import com.example.data.lyrics.LrcParser
import com.example.data.lyrics.LyricsLookupResult
import com.example.data.metadata.MetadataLookupResult
import com.example.data.tagger.TagWriteOutcome
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceAnimatedTabIndicator
import com.example.ui.components.CadenceButtonDefaults
import com.example.ui.components.CadenceLibraryPickerScreen
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PlaylistCollageArtwork
import com.example.ui.components.SettingsActionRow
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.TrackArtwork
import com.example.ui.components.cadencePressScale
import com.example.ui.components.prepareArtworkBytesForEmbed
import com.example.ui.components.rememberStorageWritePermissionHelper
import com.example.ui.theme.AdaptivePerformanceMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.cadenceButtonElevation
import com.example.ui.theme.isVocalRemoverSupportedDevice
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.MainViewModel

@Composable
fun ToolsHubScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit = {},
    showBackButton: Boolean = true,
    onOpenDeduplicator: () -> Unit,
    onOpenTagFixer: () -> Unit,
    onOpenLyricFetcher: () -> Unit,
    onOpenVocalRemover: () -> Unit = {},
    onOpenTrimmer: () -> Unit,
    onOpenMerger: () -> Unit,
    onOpenWhiteNoise: () -> Unit = {},
    onOpenVibeRadio: () -> Unit = {},
    onOpenVibePlaylistBuilder: () -> Unit = {},
    onOpenSmartSearch: () -> Unit = {},
    onOpenEqualizer: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onOpenGestureSettings: (() -> Unit)? = null
) {
    val ext = LocalCadenceTheme.current
    val context = LocalContext.current
    val devOverridesVersion by AdaptivePerformanceMonitor.developerOverridesVersion.collectAsStateWithLifecycle()
    val vocalRemoverSupported = remember(context, devOverridesVersion) { isVocalRemoverSupportedDevice(context) }
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val stats by viewModel.libraryStats.collectAsStateWithLifecycle()
    val mergeState by viewModel.mergeState.collectAsStateWithLifecycle()

    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .let { if (showBackButton) it.statusBarsPadding() else it }
            .testTag("tools_hub_screen")
    ) {
        if (showBackButton) {
            CadenceAdaptiveTopBar(
                title = {
                    Text(
                        text = "Tools",
                        style = MaterialTheme.typography.h6,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
            Divider(color = ext.dividerColor)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = CadenceSpacing.xxl)
        ) {
            item(key = "tools_hub_intro") {
                Surface(
                    color = ext.elevatedSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "LIBRARY & AUDIO UTILITIES",
                            style = MaterialTheme.typography.overline,
                            color = MaterialTheme.colors.primary
                        )
                        Text(
                            text = "Real-time AI vocal remover, smart search rules, metadata cleanup, duplicate scanner, lyric fetcher, audio trimmer, and track merger.",
                            style = MaterialTheme.typography.body2,
                            color = ext.subtleText
                        )
                        stats?.let { st ->
                            Text(
                                text = "${st.totalTracks} tracks • ${st.tracksWithLyrics} with lyrics • ${st.tracksWithArtwork} with cover art",
                                style = MaterialTheme.typography.caption.tabular(),
                                color = MaterialTheme.colors.primary
                            )
                        }
                    }
                }
                Divider(color = ext.dividerColor)
            }

            if (mergeState.isMerging) {
                item(key = "tools_hub_active_merge") {
                    Surface(
                        color = ext.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.openMergeProgressDialog()
                                onOpenMerger()
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Background Merge Running: ${mergeState.outputLabel}",
                                style = MaterialTheme.typography.subtitle2,
                                color = ext.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                            val prog = if (mergeState.totalCount > 0) mergeState.doneCount.toFloat() / mergeState.totalCount.toFloat() else 0f
                            LinearProgressIndicator(progress = prog.coerceIn(0f, 1f), modifier = Modifier.fillMaxWidth())
                            Text(
                                text = mergeState.statusText,
                                style = MaterialTheme.typography.caption.tabular(),
                                color = ext.onPrimaryContainer
                            )
                        }
                    }
                    Divider(color = ext.dividerColor)
                }
            }

            item(key = "tools_list") {
                Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        SettingsActionRow(
                            title = "Vocal Remover",
                            subtitle = if (vocalRemoverSupported) {
                                "Offline Neural AI vocal removal, downloadable MDX-Net models & key transpose"
                            } else {
                                "Disabled on low-end devices (requires Android 10+ & > 3.5 GB RAM)"
                            },
                            icon = AppIcons.Mic,
                            onClick = onOpenVocalRemover,
                            enabled = vocalRemoverSupported,
                            modifier = Modifier.cadencePressScale(enabled = vocalRemoverSupported).testTag("tools_hub_vocal_remover")
                        )
                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                        SettingsActionRow(
                            title = "Vibe & Similarity Radio",
                            subtitle = "Blend seed-based similarity radio with 5D Vibe mood, Camelot key & BPM locks",
                            icon = AppIcons.Radio,
                            onClick = onOpenVibeRadio,
                            modifier = Modifier.cadencePressScale().testTag("tools_hub_vibe_radio")
                        )
                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                        SettingsActionRow(
                            title = "Vibe & Harmony Playlist Builder",
                            subtitle = "Craft playlists by energy, mood, BPM, Camelot harmonic keys & DJ transition flow",
                            icon = AppIcons.Tune,
                            onClick = onOpenVibePlaylistBuilder,
                            modifier = Modifier.cadencePressScale().testTag("tools_hub_vibe_builder")
                        )
                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                        SettingsActionRow(
                            title = "Smart Rule Search",
                            subtitle = "Filter your library dynamically with multi-condition metadata & audio rules",
                            icon = Icons.Default.Search,
                            onClick = onOpenSmartSearch,
                            modifier = Modifier.cadencePressScale().testTag("tools_hub_smart_search")
                        )
                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                        SettingsActionRow(
                            title = "Audio Trimmer",
                            subtitle = "Cut ringtones & lossless clips with interactive waveform & millisecond nudge controls",
                            icon = AppIcons.ContentCut,
                            onClick = onOpenTrimmer,
                            modifier = Modifier.cadencePressScale().testTag("tools_hub_trimmer")
                        )
                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                        SettingsActionRow(
                            title = "Audio Merger",
                            subtitle = "Join multiple songs, playlists, or full albums into a single continuous track",
                            icon = AppIcons.MergeType,
                            onClick = onOpenMerger,
                            modifier = Modifier.cadencePressScale().testTag("tools_hub_merger")
                        )
                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                        SettingsActionRow(
                            title = "White Noise & Ambient Mixer",
                            subtitle = "Multi-layer rain, surf, fan & noise generator that plays and saves as loop tracks",
                            icon = AppIcons.Waves,
                            onClick = onOpenWhiteNoise,
                            modifier = Modifier.cadencePressScale().testTag("tools_hub_white_noise")
                        )
                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                        SettingsActionRow(
                            title = "Track Deduplicator",
                            subtitle = "Detect exact or re-encoded duplicate audio files and keep the highest quality copy",
                            icon = AppIcons.ContentCopy,
                            onClick = onOpenDeduplicator,
                            modifier = Modifier.cadencePressScale().testTag("tools_hub_dedup")
                        )
                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                        SettingsActionRow(
                            title = "Auto Tag Fixer & Fetcher",
                            subtitle = "Clean noisy filenames offline or match missing tags & covers from online databases",
                            icon = AppIcons.AutoFixHigh,
                            onClick = onOpenTagFixer,
                            modifier = Modifier.cadencePressScale().testTag("tools_hub_tag_fixer")
                        )
                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                        SettingsActionRow(
                            title = "Batch Lyric Fetcher",
                            subtitle = "Download and save time-synced LRC or plain lyrics across your whole library",
                            icon = AppIcons.Lyrics,
                            onClick = onOpenLyricFetcher,
                            modifier = Modifier.cadencePressScale().testTag("tools_hub_lyric_fetcher")
                        )
                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                        SettingsActionRow(
                            title = "Equalizer & Audio DSP",
                            subtitle = "Multi-band EQ, bass boost, virtualizer, stereo balance & playback effects",
                            icon = AppIcons.Equalizer,
                            onClick = onOpenEqualizer,
                            modifier = Modifier.cadencePressScale().testTag("tools_hub_equalizer")
                        )
                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                        SettingsActionRow(
                            title = "App Settings & Preferences",
                            subtitle = "Themes, library folders, bottom tab bar editor, gestures & backup",
                            icon = Icons.Default.Settings,
                            onClick = onOpenSettings,
                            modifier = Modifier.cadencePressScale().testTag("tools_hub_settings")
                        )
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
            }
        }
    }
}

@Composable
fun DeduplicatorScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .testTag("deduplicator_screen")
    ) {
        CadenceAdaptiveTopBar(
            title = {
                Text("Track Deduplicator", style = MaterialTheme.typography.h6, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )
        Divider(color = ext.dividerColor)
        DeduplicatorTab(viewModel = viewModel, hPad = hPad)
    }
}

@Composable
fun TagFixerScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenSettings: (String) -> Unit = {}
) {
    var showTrackPicker by rememberSaveable { mutableStateOf(false) }
    var selectedBatchTrackIds by rememberSaveable { mutableStateOf(emptyList<Long>()) }

    BackHandler(enabled = !showTrackPicker, onBack = onBack)

    if (showTrackPicker) {
        ToolsTagFixerLibraryPicker(
            viewModel = viewModel,
            initialSelectedTrackIds = selectedBatchTrackIds,
            onConfirm = { pickedIds ->
                selectedBatchTrackIds = pickedIds
                showTrackPicker = false
            },
            onDismiss = { showTrackPicker = false }
        )
        return
    }

    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .testTag("tag_fixer_screen")
    ) {
        CadenceAdaptiveTopBar(
            title = {
                Text("Auto Tag Fixer", style = MaterialTheme.typography.h6, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )
        Divider(color = ext.dividerColor)
        AutoTagFixerTab(
            viewModel = viewModel,
            networkAllowed = settings.networkLookupsEnabled,
            autoTagOnScan = settings.autoFetchTagsForNewTracks,
            hPad = hPad,
            selectedBatchTrackIds = selectedBatchTrackIds,
            onClearBatchSelection = { selectedBatchTrackIds = emptyList() },
            onOpenBatchPicker = { showTrackPicker = true },
            onToggleAutoTagOnScan = { enabled ->
                viewModel.updateSettings { it.copy(autoFetchTagsForNewTracks = enabled) }
            },
            onEnableOnlineLookups = {
                viewModel.updateSettings { it.copy(networkLookupsEnabled = true) }
            },
            onOpenSettings = { onOpenSettings("LIBRARY") }
        )
    }
}

@Composable
fun LyricFetcherScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenSettings: (String) -> Unit = {}
) {
    var showTrackPicker by rememberSaveable { mutableStateOf(false) }
    var selectedBatchTrackIds by rememberSaveable { mutableStateOf(emptyList<Long>()) }

    BackHandler(enabled = !showTrackPicker, onBack = onBack)

    if (showTrackPicker) {
        ToolsLyricFetcherLibraryPicker(
            viewModel = viewModel,
            initialSelectedTrackIds = selectedBatchTrackIds,
            onConfirm = { pickedIds ->
                selectedBatchTrackIds = pickedIds
                showTrackPicker = false
            },
            onDismiss = { showTrackPicker = false }
        )
        return
    }

    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .testTag("lyric_fetcher_screen")
    ) {
        CadenceAdaptiveTopBar(
            title = {
                Text("Batch Lyric Fetcher", style = MaterialTheme.typography.h6, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )
        Divider(color = ext.dividerColor)
        AutoLyricFetcherTab(
            viewModel = viewModel,
            networkAllowed = settings.networkLookupsEnabled,
            autoLyricsOnScan = settings.autoFetchLyricsForNewTracks,
            storageModeLabel = settings.lyricsStorageMode.label,
            hPad = hPad,
            selectedBatchTrackIds = selectedBatchTrackIds,
            onClearBatchSelection = { selectedBatchTrackIds = emptyList() },
            onOpenBatchPicker = { showTrackPicker = true },
            onToggleAutoLyricsOnScan = { enabled ->
                viewModel.updateSettings { it.copy(autoFetchLyricsForNewTracks = enabled) }
            },
            onEnableOnlineLookups = {
                viewModel.updateSettings { it.copy(networkLookupsEnabled = true) }
            },
            onOpenSettings = { onOpenSettings("LYRICS_PROVIDERS") }
        )
    }
}

@Composable
fun ToolsScreen(
    initialTab: Int = 0,
    initialMergeTrackIds: List<Long> = emptyList(),
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenSettings: (String) -> Unit = {}
) {
    var activePickerTab by rememberSaveable { mutableStateOf<Int?>(null) }
    var tagSelectedBatchIds by rememberSaveable { mutableStateOf(emptyList<Long>()) }
    var lyricSelectedBatchIds by rememberSaveable { mutableStateOf(emptyList<Long>()) }

    BackHandler(enabled = activePickerTab == null, onBack = onBack)
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable(initialTab, initialMergeTrackIds) {
        mutableIntStateOf(initialTab.coerceIn(0, 4))
    }
    val tabTitles = listOf("Deduplicator", "Tag Fixer", "Lyric Fetcher", "Trimmer", "Merger")

    if (selectedTab == 3 && initialMergeTrackIds.isEmpty()) {
        AudioTrimmerScreen(viewModel = viewModel, onBack = onBack)
        return
    }
    if (selectedTab == 4 || (selectedTab == 3 && initialMergeTrackIds.isNotEmpty())) {
        AudioMergerScreen(initialTrackIds = initialMergeTrackIds, viewModel = viewModel, onBack = onBack)
        return
    }

    when (activePickerTab) {
        1 -> {
            ToolsTagFixerLibraryPicker(
                viewModel = viewModel,
                initialSelectedTrackIds = tagSelectedBatchIds,
                onConfirm = { pickedIds ->
                    tagSelectedBatchIds = pickedIds
                    activePickerTab = null
                },
                onDismiss = { activePickerTab = null }
            )
            return
        }
        2 -> {
            ToolsLyricFetcherLibraryPicker(
                viewModel = viewModel,
                initialSelectedTrackIds = lyricSelectedBatchIds,
                onConfirm = { pickedIds ->
                    lyricSelectedBatchIds = pickedIds
                    activePickerTab = null
                },
                onDismiss = { activePickerTab = null }
            )
            return
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .testTag("tools_screen")
    ) {
        CadenceAdaptiveTopBar(
            title = {
                Text(
                    text = "Library Tools",
                    style = MaterialTheme.typography.h6,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("tools_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        val instantTabAnim = ext.config.reducedMotion || ext.isLiteSpeed
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            backgroundColor = ext.elevatedSurface,
            contentColor = MaterialTheme.colors.primary,
            edgePadding = CadenceSpacing.xs,
            indicator = { tabPositions ->
                CadenceAnimatedTabIndicator(
                    tabPositions = tabPositions,
                    selectedTabIndex = selectedTab,
                    height = 2.5.dp,
                    color = MaterialTheme.colors.primary
                )
            }
        ) {
            tabTitles.forEachIndexed { idx, label ->
                val tabColor by animateColorAsState(
                    targetValue = if (selectedTab == idx) MaterialTheme.colors.primary else ext.subtleText,
                    animationSpec = if (instantTabAnim) snap() else tween(140),
                    label = "tools_tab_color_$idx"
                )
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    modifier = Modifier.testTag("tools_tab_$idx"),
                    text = {
                        SingleLineButtonLabel(
                            text = label,
                            color = tabColor
                        )
                    }
                )
            }
        }
        Divider(color = ext.dividerColor)

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                if (instantTabAnim) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(155, easing = FastOutSlowInEasing)) { w -> dir * (w / 6) } +
                        fadeIn(tween(140, easing = FastOutSlowInEasing)))
                        .togetherWith(
                            slideOutHorizontally(tween(140, easing = FastOutSlowInEasing)) { w -> -dir * (w / 8) } +
                                fadeOut(tween(120, easing = FastOutSlowInEasing))
                        )
                }
            },
            label = "tools_tab_content",
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { activeToolsTab ->
            when (activeToolsTab) {
                0 -> DeduplicatorTab(viewModel = viewModel, hPad = hPad)
                1 -> AutoTagFixerTab(
                    viewModel = viewModel,
                    networkAllowed = settings.networkLookupsEnabled,
                    autoTagOnScan = settings.autoFetchTagsForNewTracks,
                    hPad = hPad,
                    selectedBatchTrackIds = tagSelectedBatchIds,
                    onClearBatchSelection = { tagSelectedBatchIds = emptyList() },
                    onOpenBatchPicker = { activePickerTab = 1 },
                    onToggleAutoTagOnScan = { enabled ->
                        viewModel.updateSettings { it.copy(autoFetchTagsForNewTracks = enabled) }
                    },
                    onEnableOnlineLookups = {
                        viewModel.updateSettings { it.copy(networkLookupsEnabled = true) }
                    },
                    onOpenSettings = { onOpenSettings("LIBRARY") }
                )
                else -> AutoLyricFetcherTab(
                    viewModel = viewModel,
                    networkAllowed = settings.networkLookupsEnabled,
                    autoLyricsOnScan = settings.autoFetchLyricsForNewTracks,
                    storageModeLabel = settings.lyricsStorageMode.label,
                    hPad = hPad,
                    selectedBatchTrackIds = lyricSelectedBatchIds,
                    onClearBatchSelection = { lyricSelectedBatchIds = emptyList() },
                    onOpenBatchPicker = { activePickerTab = 2 },
                    onToggleAutoLyricsOnScan = { enabled ->
                        viewModel.updateSettings { it.copy(autoFetchLyricsForNewTracks = enabled) }
                    },
                    onEnableOnlineLookups = {
                        viewModel.updateSettings { it.copy(networkLookupsEnabled = true) }
                    },
                    onOpenSettings = { onOpenSettings("LYRICS_PROVIDERS") }
                )
            }
        }
    }
}

@Composable
private fun DeduplicatorTab(
    viewModel: MainViewModel,
    hPad: androidx.compose.ui.unit.Dp
) {
    val state by viewModel.deduplicatorState.collectAsStateWithLifecycle()
    val ext = LocalCadenceTheme.current
    var strictExactOnly by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteTracks by remember { mutableStateOf<List<TrackEntity>>(emptyList()) }
    var confirmBulkDelete by remember { mutableStateOf(false) }

    val deletePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && pendingDeleteTracks.isNotEmpty()) {
            viewModel.finalizeDeletedTracks(pendingDeleteTracks)
        }
        pendingDeleteTracks = emptyList()
    }

    fun executeDelete(targets: List<TrackEntity>) {
        if (targets.isEmpty()) return
        viewModel.deleteDuplicateTracks(targets) { intentSender, remainingTracks ->
            pendingDeleteTracks = remainingTracks
            deletePermissionLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
        }
    }

    if (confirmBulkDelete) {
        val nonBest = state.groups.flatMap { grp -> grp.tracks.filter { it.id != grp.recommendedKeepId } }
        AlertDialog(
            onDismissRequest = { confirmBulkDelete = false },
            title = { Text("Delete Duplicate Files?", style = MaterialTheme.typography.h6) },
            text = {
                Text(
                    "Remove ${nonBest.size} lower-quality duplicate file(s) and keep the best copy of each track? " +
                        "Recovers ~${TextNormalizer.formatFileSize(state.potentialSavingsBytes)}."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmBulkDelete = false
                        executeDelete(nonBest)
                    },
                    elevation = cadenceButtonElevation()
                ) { SingleLineButtonLabel("DELETE DUPLICATES") }
            },
            dismissButton = {
                TextButton(onClick = { confirmBulkDelete = false }) { SingleLineButtonLabel("CANCEL") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("deduplicator_tab"),
        contentPadding = PaddingValues(bottom = CadenceSpacing.xxl)
    ) {
        item {
            Surface(color = ext.elevatedSurface, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                ) {
                    Text(
                        "Track Deduplicator",
                        style = MaterialTheme.typography.subtitle1,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Detects duplicate audio files by exact byte/duration signatures or matching metadata, automatically recommending the highest-bitrate/lossless copy to keep.",
                        style = MaterialTheme.typography.caption,
                        color = ext.subtleText
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { strictExactOnly = !strictExactOnly }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Strict Exact File & Duration Match", style = MaterialTheme.typography.body2)
                            Text("Disable to also catch re-encoded MP3/FLAC copies with identical title & artist", style = MaterialTheme.typography.caption, color = ext.subtleText)
                        }
                        Switch(checked = strictExactOnly, onCheckedChange = { strictExactOnly = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                        Button(
                            onClick = { viewModel.scanDuplicates(strictExactOnly = strictExactOnly) },
                            enabled = !state.isScanning,
                            shape = MaterialTheme.shapes.small,
                            elevation = cadenceButtonElevation(),
                            modifier = Modifier.weight(1f).cadencePressScale(enabled = !state.isScanning).testTag("dedup_scan_btn")
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel(if (state.isScanning) "SCANNING..." else "SCAN LIBRARY")
                        }
                        if (state.groups.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { confirmBulkDelete = true },
                                enabled = !state.isScanning,
                                shape = MaterialTheme.shapes.small,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colors.error),
                                modifier = Modifier.weight(1f).cadencePressScale(enabled = !state.isScanning).testTag("dedup_clean_all_btn")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colors.error, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                SingleLineButtonLabel("CLEAN ALL", color = MaterialTheme.colors.error)
                            }
                        }
                    }
                    if (state.isScanning) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    if (state.hasScanned && !state.isScanning) {
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ext.primaryContainer.copy(alpha = 0.35f))
                                .padding(horizontal = CadenceSpacing.md, vertical = CadenceSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(AppIcons.ContentCopy, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(CadenceSpacing.sm))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(state.statusText, style = MaterialTheme.typography.subtitle2)
                                if (state.potentialSavingsBytes > 0L) {
                                    Text(
                                        "Recoverable storage: ${TextNormalizer.formatFileSize(state.potentialSavingsBytes)}",
                                        style = MaterialTheme.typography.caption.tabular(),
                                        color = MaterialTheme.colors.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Divider(color = ext.dividerColor)
        }

        if (state.hasScanned && state.groups.isEmpty() && !state.isScanning) {
            item {
                EmptyStateView(
                    title = "No Duplicates Found",
                    subtitle = "Your library looks clean under the current matching mode.",
                    icon = Icons.Default.CheckCircle
                )
            }
        } else if (!state.hasScanned && !state.isScanning) {
            item {
                EmptyStateView(
                    title = "Ready to Scan",
                    subtitle = "Tap Scan Library above to analyze your indexed audio files for duplicates.",
                    icon = AppIcons.ContentCopy
                )
            }
        } else {
            items(state.groups, key = { it.groupKey }, contentType = { "dup_group" }) { group ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = hPad, end = CadenceSpacing.xs, top = CadenceSpacing.sm, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${group.tracks.first().title} • ${group.tracks.size} copies",
                                style = MaterialTheme.typography.subtitle2,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(group.matchReason, style = MaterialTheme.typography.caption, color = ext.subtleText)
                        }
                        TextButton(
                            onClick = {
                                val nonBest = group.tracks.filter { it.id != group.recommendedKeepId }
                                executeDelete(nonBest)
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            SingleLineButtonLabel("KEEP BEST", color = MaterialTheme.colors.error)
                        }
                    }
                    group.tracks.forEachIndexed { idx, tr ->
                        val isKeep = tr.id == group.recommendedKeepId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isKeep) ext.primaryContainer.copy(alpha = 0.28f) else androidx.compose.ui.graphics.Color.Transparent)
                                .padding(horizontal = hPad, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrackArtwork(tr.artworkUri, tr.contentUri, tr.title, Modifier.size(40.dp))
                            Spacer(Modifier.width(CadenceSpacing.md))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        tr.fileName,
                                        style = MaterialTheme.typography.body2,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isKeep) {
                                        Spacer(Modifier.width(6.dp))
                                        Surface(
                                            color = MaterialTheme.colors.primary,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                "BEST",
                                                style = MaterialTheme.typography.overline,
                                                color = MaterialTheme.colors.onPrimary,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                val br = if (tr.bitrateKbps > 0) "${tr.bitrateKbps} kbps • " else ""
                                Text(
                                    "${tr.format} • $br${TextNormalizer.formatFileSize(tr.fileSizeBytes)} • ${tr.folderName}",
                                    style = MaterialTheme.typography.caption.tabular(),
                                    color = ext.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { viewModel.container.playerConnection.playTracks(listOf(tr), 0) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Preview", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { executeDelete(listOf(tr)) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete File", tint = MaterialTheme.colors.error, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (idx < group.tracks.lastIndex) {
                            Divider(color = ext.dividerColor.copy(alpha = 0.55f), modifier = Modifier.padding(start = hPad))
                        }
                    }
                    Divider(color = ext.dividerColor)
                }
            }
        }
    }
}

@Composable
private fun ToolBatchTargetSelectorBand(
    allTracks: List<TrackEntity>,
    selectedTrackIds: Set<Long>,
    emptyIcon: androidx.compose.ui.graphics.vector.ImageVector,
    emptyTitle: String,
    emptySubtitle: String,
    selectedSubtitle: String,
    hPad: Dp,
    enabled: Boolean,
    selectorTestTag: String,
    clearTestTag: String,
    onOpenPicker: () -> Unit,
    onClearSelection: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val tracksById = remember(allTracks) { allTracks.associateBy { it.id } }
    val selectedTracks = remember(selectedTrackIds, tracksById) {
        selectedTrackIds.mapNotNull { tracksById[it] }
    }
    Surface(
        color = ext.elevatedSurface,
        elevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .cadencePressScale(enabled = enabled)
            .clickable(enabled = enabled, onClick = onOpenPicker)
            .testTag(selectorTestTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectedTracks.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ext.tonalSurface,
                    border = BorderStroke(0.6.dp, ext.subtleBorder),
                    elevation = 0.dp,
                    modifier = Modifier.size(50.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = emptyIcon,
                            contentDescription = null,
                            tint = ext.subtleText,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            } else {
                val coverTuples = remember(selectedTracks) {
                    selectedTracks.take(4).map {
                        PlaylistCoverTuple(
                            playlistId = 0L,
                            artworkUri = it.artworkUri,
                            contentUri = it.contentUri,
                            title = it.title
                        )
                    }
                }
                PlaylistCollageArtwork(
                    items = coverTuples,
                    playlistName = emptyTitle,
                    cornerRadius = 8.dp,
                    modifier = Modifier.size(50.dp)
                )
            }
            Spacer(Modifier.width(CadenceSpacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (selectedTrackIds.isEmpty()) emptyTitle else "${selectedTrackIds.size} track(s) selected",
                    style = MaterialTheme.typography.subtitle1,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selectedTrackIds.isNotEmpty()) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (selectedTrackIds.isEmpty()) emptySubtitle else selectedSubtitle,
                    style = MaterialTheme.typography.caption,
                    color = ext.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selectedTrackIds.isNotEmpty()) {
                Spacer(Modifier.width(4.dp))
                TextButton(
                    onClick = onClearSelection,
                    enabled = enabled,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag(clearTestTag)
                ) {
                    SingleLineButtonLabel("CLEAR", color = MaterialTheme.colors.error)
                }
            }
            Spacer(Modifier.width(4.dp))
            OutlinedButton(
                onClick = onOpenPicker,
                enabled = enabled,
                shape = MaterialTheme.shapes.small,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                SingleLineButtonLabel(if (selectedTrackIds.isEmpty()) "SELECT" else "EDIT")
            }
        }
    }
}

@Composable
private fun AutoTagFixerTab(
    viewModel: MainViewModel,
    networkAllowed: Boolean,
    autoTagOnScan: Boolean,
    hPad: Dp,
    selectedBatchTrackIds: List<Long>,
    onClearBatchSelection: () -> Unit,
    onOpenBatchPicker: () -> Unit,
    onToggleAutoTagOnScan: (Boolean) -> Unit,
    onEnableOnlineLookups: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.autoTagFixerState.collectAsStateWithLifecycle()
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val ext = LocalCadenceTheme.current
    var onlyMissingMetadata by rememberSaveable { mutableStateOf(true) }
    var overwriteExisting by rememberSaveable { mutableStateOf(false) }
    var embedCoverArt by rememberSaveable { mutableStateOf(true) }
    val selectedBatchSet = remember(selectedBatchTrackIds) { selectedBatchTrackIds.toSet() }

    val writePermissionHelper = rememberStorageWritePermissionHelper { msg ->
        viewModel.showMessage(msg)
    }

    var singleOnlineTarget by remember { mutableStateOf<TrackEntity?>(null) }
    var singleCurrentTags by remember { mutableStateOf(EditableTrackTags()) }
    var singleQuery by remember { mutableStateOf("") }
    var singleCandidates by remember { mutableStateOf<List<MetadataCandidate>>(emptyList()) }
    var singleNotices by remember { mutableStateOf<List<String>>(emptyList()) }
    var singleIsLookingUp by remember { mutableStateOf(false) }
    var singleIsApplying by remember { mutableStateOf(false) }
    var singleAlertMessage by remember { mutableStateOf<String?>(null) }

    fun runSingleOnlineSearch(target: TrackEntity, overrideQuery: String? = null, forceNetworkEnabled: Boolean = false) {
        val rawSettings = viewModel.settings.value
        val currentSettings = if (forceNetworkEnabled) rawSettings.copy(networkLookupsEnabled = true) else rawSettings
        val resolvedQuery = overrideQuery ?: singleQuery.ifBlank {
            listOf(target.artist, target.title)
                .filter { it.isNotBlank() && !it.equals("Unknown Artist", true) }
                .joinToString(" ")
                .ifBlank { target.fileName.substringBeforeLast('.') }
        }
        singleQuery = resolvedQuery
        if (!currentSettings.networkLookupsEnabled) {
            singleCandidates = emptyList()
            singleNotices = listOf("Online metadata lookups are disabled in Privacy settings.")
            singleIsLookingUp = false
            return
        }
        singleIsLookingUp = true
        scope.launch {
            val res = viewModel.container.metadataRepository.searchMetadata(target, currentSettings, resolvedQuery)
            singleIsLookingUp = false
            when (res) {
                is MetadataLookupResult.Success -> {
                    singleCandidates = res.candidates
                    singleNotices = res.providerNotices
                }
                is MetadataLookupResult.OfflineOrDisabled -> {
                    singleCandidates = emptyList()
                    singleNotices = listOf(res.message)
                }
            }
        }
    }

    fun openSingleOnlineMatcher(target: TrackEntity) {
        singleOnlineTarget = target
        singleCurrentTags = EditableTrackTags(
            title = target.title,
            artist = target.artist,
            album = target.album,
            albumArtist = target.albumArtist,
            trackNumber = target.trackNumber.takeIf { it > 0 }?.toString().orEmpty(),
            totalTracks = target.totalTracks.takeIf { it > 0 }?.toString().orEmpty(),
            discNumber = target.discNumber.takeIf { it > 0 }?.toString().orEmpty(),
            totalDiscs = target.totalDiscs.takeIf { it > 0 }?.toString().orEmpty(),
            year = target.year.takeIf { it > 0 }?.toString().orEmpty(),
            releaseDate = target.releaseDate,
            genre = target.genre,
            composer = target.composer,
            conductor = target.conductor,
            isrc = target.isrc,
            recordLabel = target.recordLabel,
            rating = target.rating
        )
        singleQuery = listOf(target.artist, target.title)
            .filter { it.isNotBlank() && !it.equals("Unknown Artist", true) }
            .joinToString(" ")
            .ifBlank { target.fileName.substringBeforeLast('.') }
        singleCandidates = emptyList()
        singleNotices = emptyList()
        singleAlertMessage = null
        scope.launch {
            val readTags = withContext(Dispatchers.IO) {
                viewModel.container.tagEditorEngine.readTagsFromTrack(target)?.tags
            }
            if (readTags != null && singleOnlineTarget?.id == target.id) {
                singleCurrentTags = readTags
            }
        }
        runSingleOnlineSearch(target, singleQuery)
    }

    fun saveSingleOnlineMatch(target: TrackEntity, chosen: MetadataCandidate, downloadArtwork: Boolean) {
        if (singleIsApplying) return
        singleIsApplying = true
        singleAlertMessage = null
        scope.launch {
            try {
                val baseTags = withContext(Dispatchers.IO) {
                    viewModel.container.tagEditorEngine.readTagsFromTrack(target)?.tags ?: singleCurrentTags
                }
                val mergedTags = mergeMetadataCandidateIntoTags(baseTags, chosen, batch = false)
                val preparedArt = if (downloadArtwork && chosen.artworkUrl != null) {
                    viewModel.container.metadataRepository.downloadFullResArtworkBytes(chosen.artworkUrl)
                        ?.let { prepareArtworkBytesForEmbed(it) }
                } else null
                val artDownloadFailed = downloadArtwork && chosen.artworkUrl != null && preparedArt == null
                when (val outcome = viewModel.container.tagEditorEngine.writeSingleTrackTags(
                    track = target,
                    newTags = mergedTags,
                    newArtworkBytes = preparedArt?.first,
                    newArtworkMime = preparedArt?.second ?: "image/jpeg",
                    removeArtwork = false
                )) {
                    is TagWriteOutcome.Success -> {
                        viewModel.container.playerConnection.refreshCurrentTrackFromDb(syncMediaMetadata = true)
                        val msg = if (artDownloadFailed) {
                            "Saved tags from ${chosen.provider.displayName}, but cover art download failed."
                        } else {
                            "Saved metadata from ${chosen.provider.displayName} for \"${target.title}\"."
                        }
                        viewModel.markSingleTagFixApplied(target.id, msg)
                        viewModel.showMessage(msg)
                        singleOnlineTarget = null
                    }
                    is TagWriteOutcome.NeedsRuntimeStoragePermission -> {
                        writePermissionHelper.requestRuntimeStoragePermission {
                            saveSingleOnlineMatch(target, chosen, downloadArtwork)
                        }
                    }
                    is TagWriteOutcome.NeedsFolderWriteAccess -> {
                        writePermissionHelper.requestFolderWriteAccess(outcome.folderHint, outcome.reason) {
                            saveSingleOnlineMatch(target, chosen, downloadArtwork)
                        }
                    }
                    is TagWriteOutcome.NeedsUserPermission -> {
                        writePermissionHelper.requestPendingIntent(outcome.pendingIntent) {
                            saveSingleOnlineMatch(target, chosen, downloadArtwork)
                        }
                    }
                    is TagWriteOutcome.Failure -> {
                        singleAlertMessage = outcome.reason
                    }
                }
            } finally {
                singleIsApplying = false
            }
        }
    }

    val activeSingleTarget = singleOnlineTarget
    if (activeSingleTarget != null) {
        OnlineMetadataMatcherDialog(
            trackTitle = activeSingleTarget.title,
            trackArtist = activeSingleTarget.artist,
            trackAlbum = activeSingleTarget.album,
            currentArtworkUri = activeSingleTarget.artworkUri,
            currentContentUri = activeSingleTarget.contentUri,
            currentTags = singleCurrentTags,
            isBatch = false,
            query = singleQuery,
            onQueryChange = { singleQuery = it },
            candidates = singleCandidates,
            notices = singleNotices,
            isLookingUp = singleIsLookingUp,
            isApplying = singleIsApplying,
            networkAllowed = settings.networkLookupsEnabled,
            defaultSaveDirectly = true,
            showSaveDirectlyOption = false,
            alertMessage = singleAlertMessage,
            onClearAlertMessage = { singleAlertMessage = null },
            onEnableOnlineLookups = {
                viewModel.updateSettings { it.copy(networkLookupsEnabled = true) }
                runSingleOnlineSearch(activeSingleTarget, singleQuery.ifBlank { null }, forceNetworkEnabled = true)
            },
            onSearch = { q -> runSingleOnlineSearch(activeSingleTarget, q) },
            onConfirmMatch = { chosen, downloadArt, _ ->
                saveSingleOnlineMatch(activeSingleTarget, chosen, downloadArt)
            },
            onDismiss = {
                if (!singleIsApplying) {
                    singleAlertMessage = null
                    singleOnlineTarget = null
                }
            }
        )
    }

    fun applyFixesWithPermissionRetry() {
        viewModel.applySelectedTagFixes(
            embedCoverArt = embedCoverArt,
            onNeedsRuntimePermission = {
                writePermissionHelper.requestRuntimeStoragePermission {
                    applyFixesWithPermissionRetry()
                }
            },
            onNeedsFolderAccess = { hint, reason ->
                writePermissionHelper.requestFolderWriteAccess(hint, reason) {
                    applyFixesWithPermissionRetry()
                }
            },
            onNeedsPermission = { pi ->
                writePermissionHelper.requestPendingIntent(pi) {
                    applyFixesWithPermissionRetry()
                }
            }
        )
    }

    val selectedCount = state.proposals.count { it.selected }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("tag_fixer_tab"),
        contentPadding = PaddingValues(bottom = CadenceSpacing.xxl)
    ) {
        item(key = "tag_fixer_header") {
            Surface(color = ext.elevatedSurface, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "METADATA & COVER ART",
                                style = MaterialTheme.typography.overline,
                                color = MaterialTheme.colors.primary
                            )
                            Text(
                                text = "Auto Tag Fixer & Online Fetcher",
                                style = MaterialTheme.typography.subtitle1,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(48.dp)
                                .cadencePressScale()
                                .testTag("tag_fixer_open_settings_inline_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Tagging Settings",
                                tint = MaterialTheme.colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        text = "Clean noisy filenames/tags offline or fetch missing tags & high-res artwork online.",
                        style = MaterialTheme.typography.caption,
                        color = ext.subtleText
                    )
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
        }

        item(key = "tag_fixer_target_selector") {
            ToolBatchTargetSelectorBand(
                allTracks = allTracks,
                selectedTrackIds = selectedBatchSet,
                emptyIcon = AppIcons.AutoFixHigh,
                emptyTitle = if (onlyMissingMetadata) "Auto Target: Missing Info & Art" else "Auto Target: Library Batch (40)",
                emptySubtitle = "Tap to browse Songs, Albums, Artists & Playlists",
                selectedSubtitle = "Offline scan & online fetch will target selected tracks",
                hPad = hPad,
                enabled = !state.isRunning,
                selectorTestTag = "tag_fixer_select_tracks_btn",
                clearTestTag = "tag_fixer_clear_selection_btn",
                onOpenPicker = onOpenBatchPicker,
                onClearSelection = onClearBatchSelection
            )
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (networkAllowed) {
                                if (allTracks.size == 1) {
                                    openSingleOnlineMatcher(allTracks.single())
                                } else {
                                    viewModel.runOnlineAutoTagFetcher(
                                        onlyMissingMetadata = false,
                                        overwriteExisting = overwriteExisting,
                                        selectedTrackIds = emptySet(),
                                        maxTracks = Int.MAX_VALUE,
                                        onSingleTrackTarget = { single -> openSingleOnlineMatcher(single) }
                                    )
                                }
                            } else {
                                viewModel.scanOfflineTagFixes(selectedTrackIds = emptySet())
                            }
                        },
                        enabled = !state.isRunning && allTracks.isNotEmpty(),
                        shape = MaterialTheme.shapes.small,
                        contentPadding = CadenceButtonDefaults.CompactContentPadding,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                            .testTag("tag_fixer_fix_all_btn")
                    ) {
                        Icon(
                            imageVector = if (networkAllowed) AppIcons.CloudDownload else AppIcons.AutoFixHigh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        SingleLineButtonLabel(
                            if (allTracks.isNotEmpty()) "FIX ALL TRACKS (${allTracks.size})" else "FIX ALL TRACKS"
                        )
                    }
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
        }

        item(key = "tag_fixer_options_actions") {
            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleAutoTagOnScan(!autoTagOnScan) }
                            .padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                            .testTag("tag_fixer_auto_scan_toggle"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Auto-Tag on New Files Scan",
                                style = MaterialTheme.typography.body2,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                if (networkAllowed) {
                                    "Clean filenames and match missing tags when new songs arrive"
                                } else {
                                    "Clean filenames offline when new songs arrive"
                                },
                                style = MaterialTheme.typography.caption,
                                color = ext.subtleText
                            )
                        }
                        Switch(
                            checked = autoTagOnScan,
                            onCheckedChange = onToggleAutoTagOnScan
                        )
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onlyMissingMetadata = !onlyMissingMetadata }
                            .padding(horizontal = hPad - 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = onlyMissingMetadata, onCheckedChange = { onlyMissingMetadata = it })
                        Text(
                            if (selectedBatchSet.isNotEmpty()) {
                                "Only auto-target missing info when target cleared"
                            } else {
                                "Only target tracks missing metadata or art"
                            },
                            style = MaterialTheme.typography.body2
                        )
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { embedCoverArt = !embedCoverArt }
                            .padding(horizontal = hPad - 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = embedCoverArt, onCheckedChange = { embedCoverArt = it })
                        Text("Download & embed cover art on apply", style = MaterialTheme.typography.body2)
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { overwriteExisting = !overwriteExisting }
                            .padding(horizontal = hPad - 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = overwriteExisting, onCheckedChange = { overwriteExisting = it })
                        Text("Allow overwriting existing online fields", style = MaterialTheme.typography.body2)
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                    ) {

                    Row(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                        OutlinedButton(
                            onClick = { viewModel.scanOfflineTagFixes(selectedTrackIds = selectedBatchSet) },
                            enabled = !state.isRunning,
                            shape = MaterialTheme.shapes.small,
                            contentPadding = CadenceButtonDefaults.CompactContentPadding,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                .testTag("tag_fixer_offline_btn")
                        ) {
                            Icon(AppIcons.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            SingleLineButtonLabel("OFFLINE FIX SCAN")
                        }
                        Button(
                            onClick = {
                                if (selectedBatchSet.size == 1) {
                                    val single = allTracks.firstOrNull { it.id == selectedBatchSet.single() }
                                    if (single != null) {
                                        openSingleOnlineMatcher(single)
                                        return@Button
                                    }
                                }
                                viewModel.runOnlineAutoTagFetcher(
                                    onlyMissingMetadata = onlyMissingMetadata,
                                    overwriteExisting = overwriteExisting,
                                    selectedTrackIds = selectedBatchSet,
                                    onSingleTrackTarget = { single -> openSingleOnlineMatcher(single) }
                                )
                            },
                            enabled = !state.isRunning && networkAllowed,
                            shape = MaterialTheme.shapes.small,
                            contentPadding = CadenceButtonDefaults.CompactContentPadding,
                            elevation = cadenceButtonElevation(),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                .testTag("tag_fixer_online_btn")
                        ) {
                            Icon(AppIcons.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            SingleLineButtonLabel(
                                if (selectedBatchSet.isNotEmpty()) "FETCH SELECTED (${selectedBatchSet.size})" else "FETCH ONLINE"
                            )
                        }
                    }

                    if (!networkAllowed) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Online lookups are disabled.",
                                style = MaterialTheme.typography.caption,
                                color = MaterialTheme.colors.error,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onEnableOnlineLookups) {
                                SingleLineButtonLabel("ENABLE ONLINE")
                            }
                        }
                    }

                    if (state.isRunning) {
                        val prog = if (state.total > 0) state.processed.toFloat() / state.total.toFloat() else 0f
                        LinearProgressIndicator(progress = prog.coerceIn(0f, 1f), modifier = Modifier.fillMaxWidth())
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${state.statusText} (${state.processed}/${state.total})",
                                style = MaterialTheme.typography.caption.tabular(),
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { viewModel.cancelAutoTagFixer() }) {
                                SingleLineButtonLabel("CANCEL", color = MaterialTheme.colors.error)
                            }
                        }
                    } else if (state.statusText.isNotBlank()) {
                        Text(state.statusText, style = MaterialTheme.typography.caption, color = MaterialTheme.colors.primary)
                    }

                    if (state.proposals.isNotEmpty() && !state.isRunning) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = {
                                viewModel.setAllTagFixProposalsSelected(selectedCount < state.proposals.size)
                            }) {
                                SingleLineButtonLabel(if (selectedCount < state.proposals.size) "SELECT ALL" else "CLEAR ALL")
                            }
                            Spacer(Modifier.weight(1f))
                            Button(
                                onClick = { applyFixesWithPermissionRetry() },
                                enabled = selectedCount > 0,
                                shape = MaterialTheme.shapes.small,
                                contentPadding = CadenceButtonDefaults.StandardContentPadding,
                                elevation = cadenceButtonElevation(),
                                modifier = Modifier
                                    .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                    .testTag("tag_fixer_apply_btn")
                            ) {
                                SingleLineButtonLabel("APPLY ($selectedCount)")
                            }
                        }
                    }
                    }
                }
            }
            Divider(color = ext.dividerColor)
        }

        if (state.proposals.isEmpty() && !state.isRunning) {
            item {
                EmptyStateView(
                    title = "No Pending Tag Fixes",
                    subtitle = "Choose target tracks or run Offline Fix Scan / Fetch Online above.",
                    icon = AppIcons.AutoFixHigh
                )
            }
        } else {
            items(state.proposals, key = { it.track.id }, contentType = { "tag_proposal" }) { prop ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.toggleTagFixProposalSelection(prop.track.id) }
                        .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = prop.selected,
                        onCheckedChange = { viewModel.toggleTagFixProposalSelection(prop.track.id) }
                    )
                    Spacer(Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${prop.proposedTags.title} — ${prop.proposedTags.artist}",
                            style = MaterialTheme.typography.subtitle2,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "From ${prop.sourceLabel} • ${(prop.confidence * 100).toInt()}% • ${prop.changesSummary.joinToString(", ")}",
                            style = MaterialTheme.typography.caption,
                            color = MaterialTheme.colors.primary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "File: ${prop.track.fileName}",
                            style = MaterialTheme.typography.overline,
                            color = ext.subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Divider(color = ext.dividerColor)
            }
        }
    }
}

@Composable
private fun AutoLyricFetcherTab(
    viewModel: MainViewModel,
    networkAllowed: Boolean,
    autoLyricsOnScan: Boolean,
    storageModeLabel: String,
    hPad: Dp,
    selectedBatchTrackIds: List<Long>,
    onClearBatchSelection: () -> Unit,
    onOpenBatchPicker: () -> Unit,
    onToggleAutoLyricsOnScan: (Boolean) -> Unit,
    onEnableOnlineLookups: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.batchLyricFetchState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val ext = LocalCadenceTheme.current
    var onlyMissingLyrics by rememberSaveable { mutableStateOf(true) }
    var preferSynced by rememberSaveable { mutableStateOf(true) }
    val selectedBatchSet = remember(selectedBatchTrackIds) { selectedBatchTrackIds.toSet() }
    val writePermissionHelper = rememberStorageWritePermissionHelper { msg ->
        viewModel.showMessage(msg)
    }

    var singleLyricTarget by remember { mutableStateOf<TrackEntity?>(null) }
    var singleLyricQuery by remember { mutableStateOf("") }
    var singleLyricCandidates by remember { mutableStateOf<List<LyricsCandidate>>(emptyList()) }
    var singleLyricWarnings by remember { mutableStateOf<List<String>>(emptyList()) }
    var singleIsSearchingLyrics by remember { mutableStateOf(false) }
    var singleIsApplyingLyrics by remember { mutableStateOf(false) }
    var singleLyricAlert by remember { mutableStateOf<String?>(null) }

    fun runSingleLyricsSearch(target: TrackEntity, overrideQuery: String? = null, forceNetworkEnabled: Boolean = false) {
        val rawSettings = viewModel.settings.value
        val currentSettings = if (forceNetworkEnabled) rawSettings.copy(networkLookupsEnabled = true) else rawSettings
        val resolvedQuery = overrideQuery ?: singleLyricQuery.ifBlank {
            listOf(target.artist, target.title)
                .filter { it.isNotBlank() && !it.equals("Unknown Artist", true) }
                .joinToString(" ")
                .ifBlank { target.fileName.substringBeforeLast('.') }
        }
        singleLyricQuery = resolvedQuery
        if (!currentSettings.networkLookupsEnabled) {
            singleLyricCandidates = emptyList()
            singleLyricWarnings = listOf("Online lyrics lookups are disabled in Privacy settings.")
            singleIsSearchingLyrics = false
            return
        }
        singleIsSearchingLyrics = true
        scope.launch {
            val res = viewModel.container.lyricsRepository.searchProviders(target, currentSettings, resolvedQuery)
            singleIsSearchingLyrics = false
            when (res) {
                is LyricsLookupResult.Success -> {
                    singleLyricCandidates = res.candidates
                    singleLyricWarnings = res.warnings
                }
                is LyricsLookupResult.OfflineOrDisabled -> {
                    singleLyricCandidates = emptyList()
                    singleLyricWarnings = listOf(res.message)
                }
                is LyricsLookupResult.Error -> {
                    singleLyricWarnings = listOf(res.message)
                }
            }
        }
    }

    fun openSingleLyricsMatcher(target: TrackEntity) {
        singleLyricTarget = target
        singleLyricQuery = listOf(target.artist, target.title)
            .filter { it.isNotBlank() && !it.equals("Unknown Artist", true) }
            .joinToString(" ")
            .ifBlank { target.fileName.substringBeforeLast('.') }
        singleLyricCandidates = emptyList()
        singleLyricWarnings = emptyList()
        singleLyricAlert = null
        runSingleLyricsSearch(target, singleLyricQuery)
    }

    fun saveSingleMatchedLyrics(target: TrackEntity, cand: LyricsCandidate) {
        if (singleIsApplyingLyrics) return
        singleIsApplyingLyrics = true
        singleLyricAlert = null
        scope.launch {
            try {
                val chosenRaw = cand.syncedLyrics?.takeIf { it.isNotBlank() } ?: cand.plainLyrics.orEmpty()
                val parsed = LrcParser.parse(chosenRaw)
                val plain = cand.plainLyrics ?: parsed.lines.joinToString("\n") { it.text }
                val outcome = viewModel.container.lyricsSyncEngine.saveForTrackWithOutcome(
                    track = target,
                    linesToSave = parsed.lines,
                    plainText = plain,
                    storageMode = viewModel.settings.value.lyricsStorageMode,
                    userEdited = false,
                    source = cand.provider.name
                )
                when (outcome) {
                    is TagWriteOutcome.Success -> {
                        if (viewModel.playbackState.value.currentTrack?.id == target.id) {
                            viewModel.container.lyricsSyncEngine.loadForTrack(target)
                        }
                        val isSynced = !cand.syncedLyrics.isNullOrBlank()
                        viewModel.markSingleLyricApplied(target.title, isSynced = isSynced)
                        viewModel.showMessage("Saved lyrics from ${cand.provider.displayName} for \"${target.title}\".")
                        singleLyricTarget = null
                    }
                    is TagWriteOutcome.NeedsRuntimeStoragePermission -> {
                        writePermissionHelper.requestRuntimeStoragePermission {
                            saveSingleMatchedLyrics(target, cand)
                        }
                    }
                    is TagWriteOutcome.NeedsFolderWriteAccess -> {
                        writePermissionHelper.requestFolderWriteAccess(outcome.folderHint, outcome.reason) {
                            saveSingleMatchedLyrics(target, cand)
                        }
                    }
                    is TagWriteOutcome.NeedsUserPermission -> {
                        writePermissionHelper.requestPendingIntent(outcome.pendingIntent) {
                            saveSingleMatchedLyrics(target, cand)
                        }
                    }
                    is TagWriteOutcome.Failure -> {
                        singleLyricAlert = outcome.reason
                    }
                }
            } finally {
                singleIsApplyingLyrics = false
            }
        }
    }

    val activeSingleLyricTarget = singleLyricTarget
    if (activeSingleLyricTarget != null) {
        OnlineLyricsSearchDialog(
            trackTitle = activeSingleLyricTarget.title,
            trackArtist = activeSingleLyricTarget.artist,
            trackAlbum = activeSingleLyricTarget.album,
            trackDurationMs = activeSingleLyricTarget.durationMs,
            currentArtworkUri = activeSingleLyricTarget.artworkUri,
            currentContentUri = activeSingleLyricTarget.contentUri,
            query = singleLyricQuery,
            onQueryChange = { singleLyricQuery = it },
            candidates = singleLyricCandidates,
            warnings = singleLyricWarnings,
            isSearching = singleIsSearchingLyrics,
            isApplying = singleIsApplyingLyrics,
            networkAllowed = settings.networkLookupsEnabled,
            alertMessage = singleLyricAlert,
            onClearAlertMessage = { singleLyricAlert = null },
            onEnableOnlineLookups = {
                viewModel.updateSettings { it.copy(networkLookupsEnabled = true) }
                runSingleLyricsSearch(activeSingleLyricTarget, singleLyricQuery.ifBlank { null }, forceNetworkEnabled = true)
            },
            onSearch = { q -> runSingleLyricsSearch(activeSingleLyricTarget, q) },
            onConfirmCandidate = { cand -> saveSingleMatchedLyrics(activeSingleLyricTarget, cand) },
            onDismiss = {
                if (!singleIsApplyingLyrics) {
                    singleLyricAlert = null
                    singleLyricTarget = null
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("lyric_fetcher_tab"),
        contentPadding = PaddingValues(bottom = CadenceSpacing.xxl)
    ) {
        item(key = "lyric_fetcher_header") {
            Surface(color = ext.elevatedSurface, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SYNCED & PLAIN LYRICS",
                                style = MaterialTheme.typography.overline,
                                color = MaterialTheme.colors.primary
                            )
                            Text(
                                text = "Batch Auto Lyric Fetcher",
                                style = MaterialTheme.typography.subtitle1,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(48.dp)
                                .cadencePressScale()
                                .testTag("lyric_fetcher_open_settings_inline_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Lyrics Settings",
                                tint = MaterialTheme.colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        text = "Search enabled lyric providers and save .LRC or plain lyrics using storage mode ($storageModeLabel).",
                        style = MaterialTheme.typography.caption,
                        color = ext.subtleText
                    )
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
        }

        item(key = "lyric_fetcher_target_selector") {
            ToolBatchTargetSelectorBand(
                allTracks = allTracks,
                selectedTrackIds = selectedBatchSet,
                emptyIcon = AppIcons.Lyrics,
                emptyTitle = if (onlyMissingLyrics) "Auto Target: Missing Lyrics" else "Auto Target: Library Batch (50)",
                emptySubtitle = "Tap to browse Songs, Albums, Artists & Playlists",
                selectedSubtitle = "Batch lyric fetch will target selected tracks",
                hPad = hPad,
                enabled = !state.isRunning,
                selectorTestTag = "lyric_fetcher_select_tracks_btn",
                clearTestTag = "lyric_fetcher_clear_selection_btn",
                onOpenPicker = onOpenBatchPicker,
                onClearSelection = onClearBatchSelection
            )
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                ) {
                    OutlinedButton(
                        onClick = {
                            fun launchAllLyricsFetch() {
                                if (allTracks.size == 1) {
                                    openSingleLyricsMatcher(allTracks.single())
                                } else {
                                    viewModel.startBatchLyricFetch(
                                        onlyMissingLyrics = false,
                                        preferSynced = preferSynced,
                                        selectedTrackIds = emptySet(),
                                        maxTracks = Int.MAX_VALUE,
                                        onSingleTrackTarget = { single -> openSingleLyricsMatcher(single) }
                                    )
                                }
                            }
                            val needsExternalWrite =
                                android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q &&
                                    settings.lyricsStorageMode != com.example.core.model.LyricsStorageMode.APP_DATABASE
                            if (needsExternalWrite) {
                                writePermissionHelper.requestRuntimeStoragePermission {
                                    launchAllLyricsFetch()
                                }
                            } else {
                                launchAllLyricsFetch()
                            }
                        },
                        enabled = !state.isRunning && networkAllowed && allTracks.isNotEmpty(),
                        shape = MaterialTheme.shapes.small,
                        contentPadding = CadenceButtonDefaults.CompactContentPadding,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                            .testTag("lyric_fetcher_fix_all_btn")
                    ) {
                        Icon(AppIcons.Lyrics, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        SingleLineButtonLabel(
                            if (allTracks.isNotEmpty()) "FIX ALL TRACKS (${allTracks.size})" else "FIX ALL TRACKS"
                        )
                    }
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
        }

        item(key = "lyric_fetcher_options_actions") {
            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleAutoLyricsOnScan(!autoLyricsOnScan) }
                            .padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                            .testTag("lyric_fetcher_auto_scan_toggle"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Auto-Fetch Lyrics on New Files Scan",
                                style = MaterialTheme.typography.body2,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                if (networkAllowed) {
                                    "Search and save missing lyrics automatically for new songs"
                                } else {
                                    "Requires online lookups enabled to fetch lyrics on scan"
                                },
                                style = MaterialTheme.typography.caption,
                                color = ext.subtleText
                            )
                        }
                        Switch(
                            checked = autoLyricsOnScan,
                            onCheckedChange = onToggleAutoLyricsOnScan
                        )
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onlyMissingLyrics = !onlyMissingLyrics }
                            .padding(horizontal = hPad - 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = onlyMissingLyrics, onCheckedChange = { onlyMissingLyrics = it })
                        Text(
                            if (selectedBatchSet.isNotEmpty()) {
                                "Only tracks missing lyrics when target cleared"
                            } else {
                                "Only tracks missing lyrics"
                            },
                            style = MaterialTheme.typography.body2
                        )
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { preferSynced = !preferSynced }
                            .padding(horizontal = hPad - 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = preferSynced, onCheckedChange = { preferSynced = it })
                        Text("Prefer time-synced LRC lyrics", style = MaterialTheme.typography.body2)
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                    ) {

                    Row(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                        Button(
                            onClick = {
                                fun launchSelectedOrMissingLyricsFetch() {
                                    if (selectedBatchSet.size == 1) {
                                        val single = allTracks.firstOrNull { it.id == selectedBatchSet.single() }
                                        if (single != null) {
                                            openSingleLyricsMatcher(single)
                                            return
                                        }
                                    }
                                    viewModel.startBatchLyricFetch(
                                        onlyMissingLyrics = onlyMissingLyrics,
                                        preferSynced = preferSynced,
                                        selectedTrackIds = selectedBatchSet,
                                        onSingleTrackTarget = { single -> openSingleLyricsMatcher(single) }
                                    )
                                }
                                val needsExternalWrite =
                                    android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q &&
                                        settings.lyricsStorageMode != com.example.core.model.LyricsStorageMode.APP_DATABASE
                                if (needsExternalWrite) {
                                    writePermissionHelper.requestRuntimeStoragePermission {
                                        launchSelectedOrMissingLyricsFetch()
                                    }
                                } else {
                                    launchSelectedOrMissingLyricsFetch()
                                }
                            },
                            enabled = !state.isRunning && networkAllowed,
                            shape = MaterialTheme.shapes.small,
                            contentPadding = CadenceButtonDefaults.CompactContentPadding,
                            elevation = cadenceButtonElevation(),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                .testTag("lyric_fetcher_start_btn")
                        ) {
                            Icon(AppIcons.Lyrics, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel(
                                when {
                                    state.isRunning -> "FETCHING..."
                                    selectedBatchSet.isNotEmpty() -> "FETCH SELECTED (${selectedBatchSet.size})"
                                    else -> "FETCH LYRICS"
                                }
                            )
                        }
                        if (state.isRunning) {
                            OutlinedButton(
                                onClick = { viewModel.cancelBatchLyricFetch() },
                                shape = MaterialTheme.shapes.small,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colors.error),
                                modifier = Modifier.heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                            ) {
                                SingleLineButtonLabel("STOP", color = MaterialTheme.colors.error)
                            }
                        }
                    }

                    if (!networkAllowed) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Online lookups are disabled.",
                                style = MaterialTheme.typography.caption,
                                color = MaterialTheme.colors.error,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onEnableOnlineLookups) {
                                SingleLineButtonLabel("ENABLE ONLINE")
                            }
                        }
                    }
                    }
                }
            }
            Divider(color = ext.dividerColor)
        }

        item(key = "lyric_fetcher_status") {
            if (state.isRunning || state.summaryText.isNotBlank()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (state.isRunning) {
                        val prog = if (state.total > 0) state.processed.toFloat() / state.total.toFloat() else 0f
                        LinearProgressIndicator(progress = prog.coerceIn(0f, 1f), modifier = Modifier.fillMaxWidth())
                        Text(
                            "Fetching ${state.processed + 1}/${state.total}: ${state.currentTrackTitle}",
                            style = MaterialTheme.typography.body2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                        )
                    }
                    Surface(
                        color = ext.elevatedSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (state.summaryText.isNotBlank()) {
                                Text(state.summaryText, style = MaterialTheme.typography.subtitle2, color = MaterialTheme.colors.primary)
                            }
                            Text(
                                "Synced LRC saved: ${state.syncedFound}  •  Plain saved: ${state.plainFound}",
                                style = MaterialTheme.typography.caption.tabular()
                            )
                            Text(
                                "Skipped: ${state.skipped}  •  Failed: ${state.failed}",
                                style = MaterialTheme.typography.caption.tabular(),
                                color = ext.subtleText
                            )
                        }
                    }
                    Divider(color = ext.dividerColor)
                }
            } else {
                EmptyStateView(
                    title = "Fetch Missing Library Lyrics",
                    subtitle = "Choose target tracks or tap Fetch Lyrics above to populate synchronized .LRC files.",
                    icon = AppIcons.Lyrics
                )
            }
        }
    }
}

@Composable
private fun ToolsTagFixerLibraryPicker(
    viewModel: MainViewModel,
    initialSelectedTrackIds: List<Long>,
    onConfirm: (List<Long>) -> Unit,
    onDismiss: () -> Unit
) {
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val playlistCoverMap by viewModel.playlistCoverMap.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    CadenceLibraryPickerScreen(
        title = "Select Tracks for Tag Fixer",
        subtitle = "Browse Songs, Albums, Artists & Playlists",
        allTracks = allTracks,
        playlists = playlists,
        playlistCoverMap = playlistCoverMap,
        onLoadPlaylistTracks = { plId ->
            viewModel.container.database.playlistDao().getPlaylistTracksOnce(plId)
        },
        isScanning = scanState.isScanning,
        onPullToScan = { viewModel.pullToScanLibrary() },
        multiSelect = true,
        initialSelectedTrackIds = initialSelectedTrackIds,
        allowEmptyConfirm = true,
        customFilterLabel = "Missing Info / Art",
        customFilterPredicate = { t ->
            t.artist.equals("Unknown Artist", true) ||
                t.album.equals("Unknown Album", true) ||
                t.genre.isBlank() ||
                t.year == 0 ||
                (!t.hasEmbeddedArtwork && t.artworkUri == null)
        },
        onConfirmMulti = onConfirm,
        onDismiss = onDismiss
    )
}

@Composable
private fun ToolsLyricFetcherLibraryPicker(
    viewModel: MainViewModel,
    initialSelectedTrackIds: List<Long>,
    onConfirm: (List<Long>) -> Unit,
    onDismiss: () -> Unit
) {
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val playlistCoverMap by viewModel.playlistCoverMap.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    CadenceLibraryPickerScreen(
        title = "Select Tracks for Lyrics",
        subtitle = "Browse Songs, Albums, Artists & Playlists",
        allTracks = allTracks,
        playlists = playlists,
        playlistCoverMap = playlistCoverMap,
        onLoadPlaylistTracks = { plId ->
            viewModel.container.database.playlistDao().getPlaylistTracksOnce(plId)
        },
        isScanning = scanState.isScanning,
        onPullToScan = { viewModel.pullToScanLibrary() },
        multiSelect = true,
        initialSelectedTrackIds = initialSelectedTrackIds,
        allowEmptyConfirm = true,
        customFilterLabel = "Missing Lyrics",
        customFilterPredicate = { !it.hasLyrics },
        defaultCustomFilterActive = true,
        onConfirmMulti = onConfirm,
        onDismiss = onDismiss
    )
}
