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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.ScrollableTabRow
import androidx.compose.material.Surface
import androidx.compose.material.Switch
import androidx.compose.material.Tab
import androidx.compose.material.TabRowDefaults
import androidx.compose.material.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.util.TextNormalizer
import com.example.data.db.TrackEntity
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceAnimatedTabIndicator
import com.example.ui.components.CadenceButtonDefaults
import com.example.ui.components.CadenceFilterChip
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SettingsActionRow
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.TrackArtwork
import com.example.ui.components.cadencePressScale
import com.example.ui.components.cleanUiTag
import com.example.ui.components.rememberStorageWritePermissionHelper
import com.example.ui.theme.AdaptivePerformanceMonitor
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
    onOpenSmartSearch: () -> Unit = {},
    onOpenGestureSettings: (() -> Unit)? = null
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
                            title = "Repair Inaccurate Durations",
                            subtitle = "Re-measure MP3/VBR/AAC track lengths where MediaStore reported incorrect times",
                            icon = Icons.Default.Refresh,
                            onClick = { viewModel.repairSuspiciousDurations() },
                            modifier = Modifier.cadencePressScale().testTag("tools_hub_repair_durations")
                        )
                        if (onOpenGestureSettings != null) {
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsActionRow(
                                title = "UI & Player Gestures",
                                subtitle = "Configure double-tap cover, mini bar swipes, pull-to-close & shake-to-skip",
                                icon = AppIcons.Swipe,
                                onClick = onOpenGestureSettings,
                                modifier = Modifier.cadencePressScale().testTag("tools_hub_gestures")
                            )
                        }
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
    BackHandler(onBack = onBack)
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
    BackHandler(onBack = onBack)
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
    BackHandler(onBack = onBack)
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
private fun AutoTagFixerTab(
    viewModel: MainViewModel,
    networkAllowed: Boolean,
    autoTagOnScan: Boolean,
    hPad: androidx.compose.ui.unit.Dp,
    onToggleAutoTagOnScan: (Boolean) -> Unit,
    onEnableOnlineLookups: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.autoTagFixerState.collectAsStateWithLifecycle()
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val ext = LocalCadenceTheme.current
    var onlyMissingMetadata by rememberSaveable { mutableStateOf(true) }
    var overwriteExisting by rememberSaveable { mutableStateOf(false) }
    var embedCoverArt by rememberSaveable { mutableStateOf(true) }
    var selectedBatchTrackIds by rememberSaveable { mutableStateOf(emptyList<Long>()) }
    var showTrackPickerDialog by rememberSaveable { mutableStateOf(false) }
    val selectedBatchSet = remember(selectedBatchTrackIds) { selectedBatchTrackIds.toSet() }

    val writePermissionHelper = rememberStorageWritePermissionHelper { msg ->
        viewModel.showMessage(msg)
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

    if (showTrackPickerDialog) {
        TagFixerTrackPickerDialog(
            allTracks = allTracks,
            initialSelectedIds = selectedBatchSet,
            hPad = hPad,
            onConfirmSelection = { chosenIds ->
                selectedBatchTrackIds = chosenIds.toList()
                showTrackPickerDialog = false
            },
            onDismiss = { showTrackPickerDialog = false }
        )
    }

    val selectedCount = state.proposals.count { it.selected }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("tag_fixer_tab"),
        contentPadding = PaddingValues(bottom = CadenceSpacing.xxl)
    ) {
        item {
            Surface(color = ext.elevatedSurface, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Auto Tag Fixer & Online Fetcher",
                            style = MaterialTheme.typography.subtitle1,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(CadenceSpacing.sm))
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
                        "Clean noisy filenames/tags offline (removes [Official Video], underscores, parses Artist - Title & track #) or fetch missing tags & high-res artwork online.",
                        style = MaterialTheme.typography.caption,
                        color = ext.subtleText
                    )
                    Surface(
                        color = ext.tonalSurface,
                        shape = RoundedCornerShape(CadenceRadius.sm),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleAutoTagOnScan(!autoTagOnScan) }
                            .testTag("tag_fixer_auto_scan_toggle")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = CadenceSpacing.md, vertical = CadenceSpacing.sm),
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
                                        "Automatically cleans filenames and matches missing metadata when new songs are scanned"
                                    } else {
                                        "Cleans filenames offline when new songs are scanned (enable online lookups for remote tags)"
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
                    }

                    // Batch Track Selection Row for Online Fetching
                    Surface(
                        color = ext.tonalSurface,
                        shape = RoundedCornerShape(CadenceRadius.sm),
                        border = BorderStroke(0.8.dp, if (selectedBatchSet.isNotEmpty()) MaterialTheme.colors.primary.copy(alpha = 0.55f) else ext.subtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = CadenceSpacing.md, vertical = CadenceSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (selectedBatchSet.isEmpty()) "Online Target: Auto Batch" else "Selected Batch: ${selectedBatchSet.size} track(s)",
                                    style = MaterialTheme.typography.body2,
                                    fontWeight = FontWeight.Medium,
                                    color = if (selectedBatchSet.isNotEmpty()) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface
                                )
                                Text(
                                    if (selectedBatchSet.isEmpty()) {
                                        if (onlyMissingMetadata) "Targets up to 40 tracks missing metadata or artwork"
                                        else "Targets up to 40 tracks in library"
                                    } else {
                                        "Fetch online tags specifically for your selected tracks"
                                    },
                                    style = MaterialTheme.typography.caption,
                                    color = ext.subtleText
                                )
                            }
                            if (selectedBatchSet.isNotEmpty()) {
                                TextButton(
                                    onClick = { selectedBatchTrackIds = emptyList() },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("tag_fixer_clear_selection_btn")
                                ) {
                                    SingleLineButtonLabel("CLEAR", color = MaterialTheme.colors.error)
                                }
                            }
                            OutlinedButton(
                                onClick = { showTrackPickerDialog = true },
                                enabled = !state.isRunning,
                                shape = MaterialTheme.shapes.small,
                                contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                modifier = Modifier
                                    .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                    .testTag("tag_fixer_select_tracks_btn")
                            ) {
                                SingleLineButtonLabel(
                                    if (selectedBatchSet.isEmpty()) "SELECT SONGS" else "EDIT (${selectedBatchSet.size})"
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onlyMissingMetadata = !onlyMissingMetadata },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = onlyMissingMetadata, onCheckedChange = { onlyMissingMetadata = it })
                        Text(
                            if (selectedBatchSet.isNotEmpty()) "Only auto-target missing metadata when batch cleared" else "Only target tracks missing metadata/art",
                            style = MaterialTheme.typography.body2
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { embedCoverArt = !embedCoverArt },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = embedCoverArt, onCheckedChange = { embedCoverArt = it })
                        Text("Download & embed cover art on apply", style = MaterialTheme.typography.body2)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { overwriteExisting = !overwriteExisting },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = overwriteExisting, onCheckedChange = { overwriteExisting = it })
                        Text("Allow overwriting existing online fields", style = MaterialTheme.typography.body2)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                        OutlinedButton(
                            onClick = { viewModel.scanOfflineTagFixes() },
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
                                viewModel.runOnlineAutoTagFetcher(
                                    onlyMissingMetadata = onlyMissingMetadata,
                                    overwriteExisting = overwriteExisting,
                                    selectedTrackIds = selectedBatchSet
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
            Divider(color = ext.dividerColor)
        }

        if (state.proposals.isEmpty() && !state.isRunning) {
            item {
                EmptyStateView(
                    title = "No Pending Tag Fixes",
                    subtitle = "Run Offline Fix Scan to inspect filenames & capitalization, or Fetch Online to match missing metadata & covers.",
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
    hPad: androidx.compose.ui.unit.Dp,
    onToggleAutoLyricsOnScan: (Boolean) -> Unit,
    onEnableOnlineLookups: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.batchLyricFetchState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val ext = LocalCadenceTheme.current
    var onlyMissingLyrics by rememberSaveable { mutableStateOf(true) }
    var preferSynced by rememberSaveable { mutableStateOf(true) }
    val writePermissionHelper = rememberStorageWritePermissionHelper { msg ->
        viewModel.showMessage(msg)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("lyric_fetcher_tab"),
        contentPadding = PaddingValues(bottom = CadenceSpacing.xxl)
    ) {
        item {
            Surface(color = ext.elevatedSurface, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Batch Auto Lyric Fetcher",
                            style = MaterialTheme.typography.subtitle1,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(CadenceSpacing.sm))
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(ext.tonalSurface)
                                .border(0.8.dp, ext.subtleBorder, CircleShape)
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
                        "Automatically searches enabled lyric providers (LRCLIB & configured keys) across your library and saves synchronized .LRC or plain lyrics using your preferred storage mode ($storageModeLabel).",
                        style = MaterialTheme.typography.caption,
                        color = ext.subtleText
                    )
                    Surface(
                        color = ext.tonalSurface,
                        shape = RoundedCornerShape(CadenceRadius.sm),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleAutoLyricsOnScan(!autoLyricsOnScan) }
                            .testTag("lyric_fetcher_auto_scan_toggle")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = CadenceSpacing.md, vertical = CadenceSpacing.sm),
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
                                        "Automatically searches & saves missing lyrics when new audio files are scanned"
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
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onlyMissingLyrics = !onlyMissingLyrics },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = onlyMissingLyrics, onCheckedChange = { onlyMissingLyrics = it })
                        Text("Only tracks missing lyrics", style = MaterialTheme.typography.body2)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { preferSynced = !preferSynced },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = preferSynced, onCheckedChange = { preferSynced = it })
                        Text("Prefer time-synced LRC lyrics", style = MaterialTheme.typography.body2)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                        Button(
                            onClick = {
                                val needsExternalWrite =
                                    android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q &&
                                        settings.lyricsStorageMode != com.example.core.model.LyricsStorageMode.APP_DATABASE
                                if (needsExternalWrite) {
                                    writePermissionHelper.requestRuntimeStoragePermission {
                                        viewModel.startBatchLyricFetch(
                                            onlyMissingLyrics = onlyMissingLyrics,
                                            preferSynced = preferSynced
                                        )
                                    }
                                } else {
                                    viewModel.startBatchLyricFetch(
                                        onlyMissingLyrics = onlyMissingLyrics,
                                        preferSynced = preferSynced
                                    )
                                }
                            },
                            enabled = !state.isRunning && networkAllowed,
                            shape = MaterialTheme.shapes.small,
                            elevation = cadenceButtonElevation(),
                            modifier = Modifier.weight(1f).testTag("lyric_fetcher_start_btn")
                        ) {
                            Icon(AppIcons.Lyrics, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel(if (state.isRunning) "FETCHING..." else "FETCH LYRICS")
                        }
                        if (state.isRunning) {
                            OutlinedButton(
                                onClick = { viewModel.cancelBatchLyricFetch() },
                                shape = MaterialTheme.shapes.small,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colors.error)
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
            Divider(color = ext.dividerColor)
        }

        item {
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
                    subtitle = "Tap Fetch Lyrics above to automatically populate synchronized LRC files across your library.",
                    icon = AppIcons.Lyrics
                )
            }
        }
    }
}

@Composable
private fun TagFixerTrackPickerDialog(
    allTracks: List<TrackEntity>,
    initialSelectedIds: Set<Long>,
    hPad: Dp,
    onConfirmSelection: (Set<Long>) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    var query by remember { mutableStateOf("") }
    var onlyMissingFilter by remember { mutableStateOf(false) }
    var draftSelected by remember(initialSelectedIds) { mutableStateOf(initialSelectedIds) }

    val filteredTracks = remember(allTracks, query, onlyMissingFilter) {
        val q = query.trim().lowercase()
        allTracks.filter { t ->
            val matchesFilter = if (onlyMissingFilter) {
                t.artist.equals("Unknown Artist", true) ||
                    t.album.equals("Unknown Album", true) ||
                    t.genre.isBlank() ||
                    t.year == 0 ||
                    (!t.hasEmbeddedArtwork && t.artworkUri == null)
            } else true
            val matchesQuery = q.isEmpty() ||
                t.title.lowercase().contains(q) ||
                t.artist.lowercase().contains(q) ||
                t.album.lowercase().contains(q) ||
                t.fileName.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colors.background,
            modifier = Modifier
                .fillMaxSize()
                .testTag("tag_fixer_track_picker_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                CadenceAdaptiveTopBar(
                    title = {
                        Text(
                            text = "Select Tracks (${draftSelected.size})",
                            style = MaterialTheme.typography.h6,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                val shownIds = filteredTracks.map { it.id }.toSet()
                                val allShownSelected = shownIds.isNotEmpty() && shownIds.all { it in draftSelected }
                                draftSelected = if (allShownSelected) {
                                    draftSelected - shownIds
                                } else {
                                    draftSelected + shownIds
                                }
                            }
                        ) {
                            val shownIds = filteredTracks.map { it.id }
                            val allShownSelected = shownIds.isNotEmpty() && shownIds.all { it in draftSelected }
                            SingleLineButtonLabel(if (allShownSelected) "DESELECT" else "SELECT ALL")
                        }
                    }
                )
                Divider(color = ext.dividerColor)

                Surface(color = ext.elevatedSurface, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Search title, artist, album, or filename", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().height(56.dp).testTag("tag_fixer_picker_search")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CadenceFilterChip(
                                selected = !onlyMissingFilter,
                                onClick = { onlyMissingFilter = false },
                                label = "All (${allTracks.size})"
                            )
                            CadenceFilterChip(
                                selected = onlyMissingFilter,
                                onClick = { onlyMissingFilter = true },
                                label = "Missing Info / Art"
                            )
                            Spacer(Modifier.weight(1f))
                            if (draftSelected.isNotEmpty()) {
                                TextButton(onClick = { draftSelected = emptySet() }) {
                                    SingleLineButtonLabel("CLEAR", color = MaterialTheme.colors.error)
                                }
                            }
                        }
                    }
                }
                Divider(color = ext.dividerColor)

                if (filteredTracks.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        EmptyStateView(
                            title = "No Matching Tracks",
                            subtitle = "Adjust your search query or filter.",
                            icon = Icons.Default.Search
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = CadenceSpacing.md)
                    ) {
                        items(filteredTracks, key = { it.id }, contentType = { "picker_track" }) { track ->
                            val isSelected = track.id in draftSelected
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        draftSelected = if (isSelected) draftSelected - track.id else draftSelected + track.id
                                    }
                                    .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { checked ->
                                        draftSelected = if (checked) draftSelected + track.id else draftSelected - track.id
                                    },
                                    modifier = Modifier.testTag("tag_fixer_pick_track_${track.id}")
                                )
                                Spacer(Modifier.width(CadenceSpacing.xs))
                                TrackArtwork(
                                    artworkUri = track.artworkUri,
                                    contentUri = track.contentUri,
                                    contentDescription = track.title,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(CadenceRadius.xs))
                                )
                                Spacer(Modifier.width(CadenceSpacing.sm))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cleanUiTag(track.title),
                                        style = MaterialTheme.typography.body2,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val missingArt = !track.hasEmbeddedArtwork && track.artworkUri == null
                                    val sub = buildString {
                                        append(cleanUiTag(track.artist))
                                        if (track.album.isNotBlank() && !track.album.equals("Unknown Album", true)) {
                                            append(" • ${cleanUiTag(track.album)}")
                                        }
                                        if (missingArt) append(" • No Cover")
                                    }
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.caption,
                                        color = ext.subtleText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Divider(color = ext.dividerColor.copy(alpha = 0.6f))
                        }
                    }
                }

                Divider(color = ext.dividerColor)
                Surface(color = ext.elevatedSurface, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = MaterialTheme.shapes.small,
                            contentPadding = CadenceButtonDefaults.StandardContentPadding,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                        ) {
                            SingleLineButtonLabel("CANCEL")
                        }
                        Button(
                            onClick = { onConfirmSelection(draftSelected) },
                            shape = MaterialTheme.shapes.small,
                            contentPadding = CadenceButtonDefaults.StandardContentPadding,
                            elevation = cadenceButtonElevation(),
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                .testTag("tag_fixer_picker_done_btn")
                        ) {
                            SingleLineButtonLabel("USE SELECTED (${draftSelected.size})")
                        }
                    }
                }
            }
        }
    }
}
