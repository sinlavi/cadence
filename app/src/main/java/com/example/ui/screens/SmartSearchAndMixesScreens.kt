package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.ui.components.ArtworkKind
import com.example.core.model.GeneratedSmartMix
import com.example.core.model.PlayShuffleFabAction
import com.example.core.model.PlayShuffleFabPage
import com.example.core.model.SmartCondition
import com.example.core.model.SmartField
import com.example.core.model.SmartOperator
import com.example.core.model.SmartPlaylistDefinition
import com.example.core.model.SmartSortSpec
import com.example.core.model.SortDirection
import com.example.core.model.SortField
import com.example.core.util.TextNormalizer
import com.example.data.db.TrackEntity
import com.example.player.MusicalKeyInfo
import com.example.player.QueueFlowOrganizer
import com.example.player.VibeAnalyzer
import com.example.player.VibeCategory
import com.example.player.WhiteNoiseEngine
import com.example.ui.components.BatchActionBarOverlayConfig
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceButtonDefaults
import com.example.ui.components.CadenceFilterChip
import com.example.ui.components.CadenceInlineSearchBar
import com.example.ui.components.CollectionBatchActionBar
import com.example.ui.components.CollectionListRow
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LocalBatchActionTools
import com.example.ui.components.LocalGesturePrefs
import com.example.ui.components.PlayShuffleEditableFab
import com.example.ui.components.PlaylistCardGridItem
import com.example.ui.components.PlaylistCollageArtwork
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.TrackArtwork
import com.example.ui.components.cadenceDoubleTapHeaderToTop
import com.example.ui.components.cadencePressScale
import com.example.ui.components.cadenceSpringBackFocusZoom
import com.example.ui.components.cleanUiTag
import com.example.ui.components.suggestDefaultPlaylistName
import com.example.ui.icons.AppIcons
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.cadenceButtonElevation
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.MainViewModel

@Composable
fun AllMixesScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenMix: (GeneratedSmartMix) -> Unit
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val allMixes by viewModel.allHistoricalMixes.collectAsStateWithLifecycle()
    val liveMixes by viewModel.personalizedMixes.collectAsStateWithLifecycle()
    val mixCoverMap by viewModel.mixCoverMap.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val liveIds = remember(liveMixes) { liveMixes.map { it.id }.toSet() }
    val mixesGridMode = settings.playlistsGridMode
    var filterQuery by rememberSaveable { mutableStateOf("") }
    val normFilter = remember(filterQuery) { TextNormalizer.normalizeForSearch(filterQuery.trim()) }
    val filteredMixes = remember(allMixes, normFilter) {
        if (normFilter.isBlank()) {
            allMixes
        } else {
            allMixes.filter { mix ->
                TextNormalizer.normalizeForSearch("${mix.title} ${mix.subtitle} ${mix.badge}").contains(normFilter)
            }
        }
    }
    val showMixesFab = filteredMixes.isNotEmpty() && settings.mixesPlayFabAction != PlayShuffleFabAction.HIDDEN

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .testTag("all_mixes_screen")
    ) {
        CadenceAdaptiveTopBar(
            elevation = 0.dp,
            modifier = Modifier.cadenceDoubleTapHeaderToTop(
                enabled = gesturePrefs.doubleTapHeaderScrollTop && filteredMixes.isNotEmpty(),
                hapticEnabled = gesturePrefs.hapticFeedback
            ) {
                scope.launch {
                    if (mixesGridMode) gridState.scrollToItem(0) else listState.scrollToItem(0)
                }
            },
            title = { Text("All Mixes (${allMixes.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )
        Divider(color = ext.dividerColor, thickness = 0.6.dp)

        CadenceInlineSearchBar(
            query = filterQuery,
            onQueryChange = { filterQuery = it },
            placeholder = "Filter mixes..."
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = hPad, end = CadenceSpacing.xs, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${filteredMixes.size} mixes",
                style = MaterialTheme.typography.caption.tabular(),
                color = ext.subtleText,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = { viewModel.updateSettings { it.copy(playlistsGridMode = !it.playlistsGridMode) } },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("all_mixes_view_toggle")
            ) {
                Icon(
                    imageVector = if (mixesGridMode) AppIcons.ViewList else AppIcons.GridView,
                    contentDescription = if (mixesGridMode) "Switch to List View" else "Switch to Grid View"
                )
            }
        }
        Divider(color = ext.dividerColor, thickness = 0.6.dp)

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (filteredMixes.isEmpty()) {
                EmptyStateView(
                    title = if (normFilter.isNotBlank()) "No Matching Mixes" else "No Mixes Generated Yet",
                    subtitle = if (normFilter.isNotBlank()) {
                        "Try another search keyword."
                    } else {
                        "Scan your library or listen to tracks to unlock personalized smart mixes."
                    },
                    icon = AppIcons.AutoAwesome
                )
            } else if (mixesGridMode) {
                val gridCols = if (settings.gridColumnCount > 0) {
                    GridCells.Fixed(settings.gridColumnCount)
                } else {
                    GridCells.Adaptive(minSize = if (isCompact) 136.dp else 156.dp)
                }
                LazyVerticalGrid(
                    state = gridState,
                    columns = gridCols,
                    contentPadding = PaddingValues(
                        start = hPad,
                        top = hPad,
                        end = hPad,
                        bottom = if (showMixesFab) 96.dp else hPad
                    ),
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) CadenceSpacing.sm else CadenceSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(if (isCompact) CadenceSpacing.sm else CadenceSpacing.md),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredMixes, key = { "all_mix_g_${it.id}" }, contentType = { "mix_grid" }) { mix ->
                        val coverItems = mixCoverMap[mix.id].orEmpty()
                        val isArchive = mix.id !in liveIds
                        var menuOpen by remember { mutableStateOf(false) }

                        Box {
                            PlaylistCardGridItem(
                                title = mix.title,
                                subtitle = mix.subtitle,
                                badgeText = if (isArchive) "${mix.badge} • PAST" else mix.badge,
                                coverItems = coverItems,
                                fallbackIcon = AppIcons.AutoAwesome,
                                onClick = { onOpenMix(mix) },
                                onLongClick = { menuOpen = true },
                                onMoreClick = { menuOpen = true },
                                modifier = Modifier.testTag("all_mix_card_${mix.id}")
                            )
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(onClick = { menuOpen = false; viewModel.playGeneratedMix(mix) }) {
                                    Text("Play Mix")
                                }
                                DropdownMenuItem(onClick = { menuOpen = false; viewModel.playNextGeneratedMix(mix) }) {
                                    Text("Play Next")
                                }
                                DropdownMenuItem(onClick = { menuOpen = false; viewModel.queueGeneratedMix(mix) }) {
                                    Text("Add to Queue")
                                }
                                DropdownMenuItem(onClick = { menuOpen = false; viewModel.saveGeneratedMixAsPlaylist(mix) }) {
                                    Text("Save as Playlist")
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = if (showMixesFab) 96.dp else CadenceSpacing.xl)
                ) {
                    items(filteredMixes, key = { "all_mix_r_${it.id}" }, contentType = { "mix_row" }) { mix ->
                        val coverItems = mixCoverMap[mix.id].orEmpty()
                        val isArchive = mix.id !in liveIds
                        var menuOpen by remember { mutableStateOf(false) }

                        Box {
                            CollectionListRow(
                                title = mix.title,
                                subtitle = "${mix.trackIds.size} tracks • ${mix.subtitle}",
                                trailingMeta = if (isArchive) "${mix.badge} • PAST" else mix.badge,
                                customLeading = {
                                    PlaylistCollageArtwork(
                                        items = coverItems,
                                        playlistName = mix.title,
                                        modifier = Modifier.size(if (isCompact) 44.dp else 48.dp),
                                        cornerRadius = 8.dp
                                    )
                                },
                                onClick = { onOpenMix(mix) },
                                onLongClick = { menuOpen = true },
                                onMoreClick = { menuOpen = true },
                                onSwipePlayNext = { viewModel.playNextGeneratedMix(mix) },
                                onSwipeAddToQueue = { viewModel.queueGeneratedMix(mix) },
                                modifier = Modifier.testTag("all_mix_card_${mix.id}")
                            )
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(onClick = { menuOpen = false; viewModel.playGeneratedMix(mix) }) {
                                    Text("Play Mix")
                                }
                                DropdownMenuItem(onClick = { menuOpen = false; viewModel.playNextGeneratedMix(mix) }) {
                                    Text("Play Next")
                                }
                                DropdownMenuItem(onClick = { menuOpen = false; viewModel.queueGeneratedMix(mix) }) {
                                    Text("Add to Queue")
                                }
                                DropdownMenuItem(onClick = { menuOpen = false; viewModel.saveGeneratedMixAsPlaylist(mix) }) {
                                    Text("Save as Playlist")
                                }
                            }
                        }
                    }
                }
            }

            if (showMixesFab) {
                PlayShuffleEditableFab(
                    page = PlayShuffleFabPage.MIXES,
                    action = settings.mixesPlayFabAction,
                    onExecuteAction = { act ->
                        val byId = allTracks.associateBy { it.id }
                        val orderedTracks = filteredMixes
                            .flatMap { mix -> mix.trackIds.mapNotNull { byId[it] } }
                            .distinctBy { it.id }
                        viewModel.executePlayShuffleFabAction(
                            action = act,
                            tracks = orderedTracks,
                            emptyMessage = "No tracks available in mixes."
                        )
                    },
                    onChangeDefaultAction = { act ->
                        viewModel.updatePlayShuffleFabAction(PlayShuffleFabPage.MIXES, act)
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                )
            }
        }
    }
}

private enum class HarmonyBpmRange(
    val id: String,
    val label: String,
    val op: SmartOperator,
    val v1: String,
    val v2: String = ""
) {
    ANY("any", "Any BPM", SmartOperator.GREATER_EQUAL, "0"),
    SLOW("slow", "65–95", SmartOperator.BETWEEN, "65", "95"),
    MID("mid", "95–120", SmartOperator.BETWEEN, "95", "120"),
    UPBEAT("upbeat", "120–145", SmartOperator.BETWEEN, "120", "145"),
    FAST("fast", "145+", SmartOperator.GREATER_EQUAL, "145")
}

private enum class HarmonyEnergyRange(
    val id: String,
    val label: String,
    val op: SmartOperator,
    val v1: String,
    val v2: String = ""
) {
    ANY("any", "Any Energy", SmartOperator.GREATER_EQUAL, "0"),
    CHILL("chill", "Chill <45%", SmartOperator.LESS_THAN, "45"),
    BALANCED("balanced", "Balanced 45–75%", SmartOperator.BETWEEN, "45", "75"),
    PEAK("peak", "High 75%+", SmartOperator.GREATER_EQUAL, "75")
}

private fun upsertHarmonyCondition(
    def: SmartPlaylistDefinition,
    field: SmartField,
    operator: SmartOperator,
    value: String,
    secondValue: String = ""
): SmartPlaylistDefinition {
    val existing = def.rootGroup.conditions
    val idx = existing.indexOfFirst { it.field == field && !it.exclude }
    val updatedCond = if (idx >= 0) {
        existing[idx].copy(operator = operator, value = value, secondValue = secondValue)
    } else {
        SmartCondition(
            id = "harmony_${field.name.lowercase()}",
            field = field,
            operator = operator,
            value = value,
            secondValue = secondValue
        )
    }
    val nextConds = if (idx >= 0) {
        existing.toMutableList().apply { set(idx, updatedCond) }
    } else {
        existing + updatedCond
    }
    return def.copy(rootGroup = def.rootGroup.copy(conditions = nextConds))
}

private fun camelotSelectionValue(targetCode: String, includeNeighbors: Boolean): String {
    val targetInfo = MusicalKeyInfo.parse(targetCode) ?: return targetCode
    if (!includeNeighbors) return targetInfo.camelotCode
    val compatCodes = (1..12).flatMap { num -> listOf("${num}A", "${num}B") }
        .filter { code ->
            val info = MusicalKeyInfo.parse(code) ?: return@filter false
            MusicalKeyInfo.harmonicCompatibility(targetInfo, info) >= 25.0
        }
    return compatCodes.ifEmpty { listOf(targetInfo.camelotCode) }.joinToString(", ")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartSearchScreen(
    viewModel: MainViewModel,
    currentTrackId: Long?,
    onBack: () -> Unit,
    onTrackMore: (TrackEntity) -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenArtist: (String) -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenAlbum: (String, String) -> Unit,
    onAddToPlaylist: (List<Long>) -> Unit = {},
    autoFocusEmptyField: Boolean = false,
    harmonyMode: Boolean = false
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val scope = rememberCoroutineScope()
    val resultsListState = rememberLazyListState()
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg

    val def by viewModel.smartSearchDef.collectAsStateWithLifecycle()
    val results by viewModel.smartSearchResults.collectAsStateWithLifecycle()
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()

    var showSortOptions by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showSaveMixDialog by remember { mutableStateOf(false) }
    var playlistNameInput by rememberSaveable(harmonyMode) {
        mutableStateOf(if (harmonyMode) "Harmonic Vibe Mix" else "Smart Search Results")
    }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showHarmonyStudio by rememberSaveable(harmonyMode) { mutableStateOf(harmonyMode) }
    var djFlowEnabled by rememberSaveable(harmonyMode) { mutableStateOf(harmonyMode) }
    var includeHarmonicNeighbors by rememberSaveable(harmonyMode) { mutableStateOf(true) }

    val displayedResults = remember(results, djFlowEnabled) {
        if (djFlowEnabled && results.size > 2) {
            QueueFlowOrganizer.organizeMagicDjFlow(results, currentIndex = 0)
        } else {
            results
        }
    }

    val statusBadgeByTrackId = remember(displayedResults, showHarmonyStudio) {
        if (!showHarmonyStudio) emptyMap()
        else displayedResults.associate { tr ->
            val profile = VibeAnalyzer.analyze(tr)
            val badge = buildString {
                profile.keyInfo?.let { append(it.camelotCode) }
                if (profile.effectiveBpm > 0) {
                    if (isNotEmpty()) append(" • ")
                    append("${profile.effectiveBpm}")
                }
            }
            tr.id to badge.takeIf { it.isNotEmpty() }
        }
    }

    val availableKeys = remember(allTracks, showHarmonyStudio) {
        if (!showHarmonyStudio) emptyList()
        else {
            val counts = mutableMapOf<String, Int>()
            allTracks.forEach { t ->
                if (!WhiteNoiseEngine.isWhiteNoiseTrack(t)) {
                    MusicalKeyInfo.parse(t.musicalKey)?.camelotCode?.let { code ->
                        counts[code] = (counts[code] ?: 0) + 1
                    }
                }
            }
            val ordered = counts.entries.sortedByDescending { it.value }.map { it.key }
            if (ordered.isNotEmpty()) ordered
            else (1..12).flatMap { listOf("${it}A", "${it}B") }
        }
    }

    BackHandler {
        if (selectedIds.isNotEmpty()) {
            selectedIds = emptySet()
        } else {
            onBack()
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save as Smart Playlist") },
            text = {
                OutlinedTextField(
                    value = playlistNameInput,
                    onValueChange = { playlistNameInput = it },
                    label = { Text("Smart Playlist Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveSmartSearchAsPlaylist(playlistNameInput)
                        showSaveDialog = false
                    }
                ) { SingleLineButtonLabel("SAVE") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { SingleLineButtonLabel("CANCEL") }
            }
        )
    }

    if (showSaveMixDialog) {
        val suggested = remember(playlists, harmonyMode) {
            suggestDefaultPlaylistName(
                existingNames = playlists.map { it.name },
                baseName = if (harmonyMode) "Harmonic Vibe Mix" else "Smart Search Mix"
            )
        }
        var mixName by remember(suggested) { mutableStateOf(suggested) }
        AlertDialog(
            onDismissRequest = { showSaveMixDialog = false },
            title = { Text("Save Mix Playlist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                    Text(
                        text = "Save these ${displayedResults.size} ordered tracks into a regular playlist.",
                        style = MaterialTheme.typography.body2
                    )
                    OutlinedTextField(
                        value = mixName,
                        onValueChange = { mixName = it },
                        label = { Text("Playlist Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("smart_harmony_save_mix_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = mixName.isNotBlank() && displayedResults.isNotEmpty(),
                    onClick = {
                        viewModel.saveCustomTrackPlaylist(
                            name = mixName,
                            description = if (djFlowEnabled) "Harmonic DJ Flow mix from Smart Search" else "Created from Smart Search",
                            tracks = displayedResults
                        )
                        showSaveMixDialog = false
                    },
                    modifier = Modifier.testTag("smart_harmony_save_mix_confirm")
                ) { SingleLineButtonLabel("SAVE") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveMixDialog = false }) { SingleLineButtonLabel("CANCEL") }
            }
        )
    }

    val smartBatchTools = LocalBatchActionTools.current
    val smartChosen = remember(displayedResults, selectedIds) { displayedResults.filter { it.id in selectedIds } }
    val smartBatchConfig = if (selectedIds.isEmpty()) null else BatchActionBarOverlayConfig(
        key = "smart_search_screen",
        selectedCount = selectedIds.size,
        onCancel = { selectedIds = emptySet() },
        onSelectAll = { selectedIds = displayedResults.map { it.id }.toSet() },
        onInvertSelection = {
            selectedIds = displayedResults.filter { it.id !in selectedIds }.map { it.id }.toSet()
        },
        onPlayNow = {
            if (smartChosen.isNotEmpty()) viewModel.container.playerConnection.playTracks(smartChosen, 0)
            selectedIds = emptySet()
        },
        onPlayNext = {
            if (smartChosen.isNotEmpty()) {
                viewModel.container.playerConnection.addPlayNext(smartChosen)
                viewModel.showMessage("Queued ${smartChosen.size} track(s) next.")
            }
            selectedIds = emptySet()
        },
        onAddToQueue = {
            if (smartChosen.isNotEmpty()) {
                viewModel.container.playerConnection.addToEnd(smartChosen)
                viewModel.showMessage("Added ${smartChosen.size} track(s) to queue.")
            }
            selectedIds = emptySet()
        },
        onAddToPlaylist = {
            onAddToPlaylist(selectedIds.toList())
            selectedIds = emptySet()
        },
        onToggleFavorite = smartBatchTools?.let { tools ->
            {
                if (smartChosen.isNotEmpty()) tools.onToggleFavoriteBatch(smartChosen)
                selectedIds = emptySet()
            }
        },
        onTrimSelected = if (smartBatchTools != null && selectedIds.size == 1) {
            {
                val id = selectedIds.first()
                selectedIds = emptySet()
                smartBatchTools.onOpenTrimmer(id)
            }
        } else null,
        onMergeSelected = if (smartBatchTools != null && smartChosen.size >= 2) {
            {
                val ids = smartChosen.map { it.id }
                selectedIds = emptySet()
                smartBatchTools.onOpenMerger(ids)
            }
        } else null,
        onExportM3u = smartBatchTools?.let { tools ->
            {
                if (smartChosen.isNotEmpty()) tools.onExportM3u8("cadence_smart_search.m3u8", smartChosen)
                selectedIds = emptySet()
            }
        },
        onShareTracklistText = smartBatchTools?.let { tools ->
            {
                if (smartChosen.isNotEmpty()) tools.onShareTracklistText(smartChosen)
                selectedIds = emptySet()
            }
        },
        onShare = {
            if (smartChosen.isNotEmpty()) viewModel.shareTracks(smartChosen)
            selectedIds = emptySet()
        },
        onDelete = if (smartBatchTools != null && smartChosen.isNotEmpty()) {
            {
                smartBatchTools.onRequestDeleteTracks(smartChosen) {
                    selectedIds = emptySet()
                }
            }
        } else null,
        showSelectAll = true
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("smart_search_screen")
    ) {
        if (smartBatchConfig != null) {
            CollectionBatchActionBar(smartBatchConfig)
        } else {
            CadenceAdaptiveTopBar(
                elevation = 0.dp,
                modifier = Modifier.cadenceDoubleTapHeaderToTop(
                    enabled = gesturePrefs.doubleTapHeaderScrollTop && displayedResults.isNotEmpty(),
                    hapticEnabled = gesturePrefs.hapticFeedback
                ) {
                    scope.launch { resultsListState.scrollToItem(0) }
                },
                title = {
                    Text(
                        text = if (showHarmonyStudio) "Smart Search & Harmony" else "Smart Rule Search",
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
                            val next = !showHarmonyStudio
                            showHarmonyStudio = next
                            if (next && def.rootGroup.conditions.none {
                                it.field == SmartField.PRIMARY_VIBE ||
                                    it.field == SmartField.CAMELOT_KEY ||
                                    it.field == SmartField.EFFECTIVE_BPM ||
                                    it.field == SmartField.VIBE_ENERGY
                            }) {
                                viewModel.initSmartSearchForHarmonyBuilder()
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("smart_search_harmony_toggle")
                    ) {
                        Icon(
                            imageVector = AppIcons.Tune,
                            contentDescription = if (showHarmonyStudio) "Hide Harmony Builder" else "Show Harmony Builder",
                            tint = if (showHarmonyStudio) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface
                        )
                    }
                    IconButton(
                        onClick = {
                            if (showHarmonyStudio) {
                                viewModel.initSmartSearchForHarmonyBuilder()
                            } else {
                                viewModel.updateSmartSearchDefinition(viewModel.defaultSmartSearchDefinition())
                            }
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset Rules")
                    }
                    IconButton(
                        onClick = { showSaveDialog = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("smart_search_save_playlist")
                    ) {
                        Icon(AppIcons.Save, contentDescription = "Save as Smart Playlist")
                    }
                }
            )
        }
        Divider(color = ext.dividerColor, thickness = 0.6.dp)

        val showSmartSearchSelectAllFab = displayedResults.isNotEmpty() || selectedIds.isNotEmpty()
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = resultsListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = if (showSmartSearchSelectAllFab) 80.dp else CadenceSpacing.xxl)
            ) {
                if (showHarmonyStudio) {
                    item(key = "smart_search_harmony_studio", contentType = "harmony_studio") {
                        HarmonyBuilderStudioPanel(
                            definition = def,
                            availableKeys = availableKeys,
                            includeHarmonicNeighbors = includeHarmonicNeighbors,
                            djFlowEnabled = djFlowEnabled,
                            matchedCount = displayedResults.size,
                            onDefinitionChange = { viewModel.updateSmartSearchDefinition(it) },
                            onToggleHarmonicNeighbors = { nextCompat ->
                                includeHarmonicNeighbors = nextCompat
                                val currentKeyTokens = def.rootGroup.conditions
                                    .firstOrNull { it.field == SmartField.CAMELOT_KEY && !it.exclude }
                                    ?.value
                                    ?.split(",", ";")
                                    ?.map { it.trim() }
                                    ?.filter { it.isNotBlank() }
                                    .orEmpty()
                                val primaryCode = currentKeyTokens.firstOrNull()
                                if (!primaryCode.isNullOrBlank()) {
                                    viewModel.updateSmartSearchDefinition(
                                        upsertHarmonyCondition(
                                            def = def,
                                            field = SmartField.CAMELOT_KEY,
                                            operator = SmartOperator.IS_ANY_OF,
                                            value = camelotSelectionValue(primaryCode, nextCompat)
                                        )
                                    )
                                }
                            },
                            onToggleDjFlow = { djFlowEnabled = !djFlowEnabled },
                            onPlayMix = {
                                if (displayedResults.isNotEmpty()) {
                                    viewModel.playCustomTrackList(
                                        tracks = displayedResults,
                                        startIndex = 0,
                                        shuffle = false,
                                        statusMessage = "Playing curated mix (${displayedResults.size} tracks)"
                                    )
                                }
                            },
                            onSaveRegularPlaylist = { showSaveMixDialog = true },
                            hPad = hPad
                        )
                    }
                }

                item(key = "smart_search_quick_filters", contentType = "quick_filters") {
                    SmartSearchQuickFilterStrip(
                        definition = def,
                        onDefinitionChange = { viewModel.updateSmartSearchDefinition(it) }
                    )
                }

                item(key = "smart_search_rules", contentType = "rules") {
                    RuleGroupEditorCard(
                        group = def.rootGroup,
                        depth = 0,
                        onChange = { updatedRoot ->
                            viewModel.updateSmartSearchDefinition(def.copy(rootGroup = updatedRoot))
                        },
                        onRemoveGroup = null,
                        suggestionsProvider = { field -> viewModel.libraryAutocompleteSuggestions(field) },
                        indexedSuggestionsProvider = { field -> viewModel.libraryIndexedAutocompleteSuggestions(field) },
                        autoFocusEmptyField = autoFocusEmptyField && !harmonyMode
                    )
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }

                item(key = "smart_search_sort_row", contentType = "sort_row") {
                    val primarySort = def.sorts.firstOrNull() ?: SmartSortSpec()
                    var sortMenuOpen by remember { mutableStateOf(false) }
                    Surface(color = ext.elevatedSurface, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showSortOptions = !showSortOptions }
                                    .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Sort: ${primarySort.field.label} (${if (primarySort.direction == SortDirection.DESC) "Desc" else "Asc"}) • Max ${def.maxResults}",
                                    style = MaterialTheme.typography.caption.tabular(),
                                    color = ext.subtleText,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = if (showSortOptions) AppIcons.ExpandLess else AppIcons.ExpandMore,
                                    contentDescription = "Toggle Sort & Limit",
                                    tint = MaterialTheme.colors.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (showSortOptions) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = hPad, end = hPad, bottom = CadenceSpacing.sm)
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        OutlinedButton(
                                            onClick = { sortMenuOpen = true },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            SingleLineButtonLabel(
                                                text = "Sort: ${primarySort.field.label}",
                                                style = MaterialTheme.typography.caption,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                                            SortField.entries.forEach { sf ->
                                                DropdownMenuItem(
                                                    onClick = {
                                                        viewModel.updateSmartSearchDefinition(
                                                            def.copy(sorts = listOf(primarySort.copy(field = sf)))
                                                        )
                                                        sortMenuOpen = false
                                                    }
                                                ) {
                                                    Text(sf.label)
                                                }
                                            }
                                        }
                                    }
                                    CadenceFilterChip(
                                        selected = primarySort.direction == SortDirection.DESC,
                                        onClick = {
                                            val nextDir = if (primarySort.direction == SortDirection.DESC) SortDirection.ASC else SortDirection.DESC
                                            viewModel.updateSmartSearchDefinition(
                                                def.copy(sorts = listOf(primarySort.copy(direction = nextDir)))
                                            )
                                        },
                                        label = if (primarySort.direction == SortDirection.DESC) "Desc" else "Asc"
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(start = hPad, end = hPad, bottom = CadenceSpacing.sm)
                                ) {
                                    listOf(50, 100, 150, 250, 500, 1000).forEach { limitVal ->
                                        CadenceFilterChip(
                                            selected = def.maxResults == limitVal,
                                            onClick = { viewModel.updateSmartSearchDefinition(def.copy(maxResults = limitVal)) },
                                            label = "Max $limitVal"
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }

                // Inline track results using the exact same Search tracks UI
                searchTracksResultItems(
                    tracks = displayedResults,
                    currentTrackId = currentTrackId,
                    hPad = hPad,
                    keyPrefix = "smart_search",
                    selectedIds = selectedIds,
                    emptyTitle = "No Matching Tracks",
                    emptySubtitle = "Adjust your rules, Harmony presets, or filters above to match songs.",
                    emptyActionLabel = "Reset Rules",
                    onEmptyAction = {
                        if (showHarmonyStudio) {
                            viewModel.initSmartSearchForHarmonyBuilder()
                        } else {
                            viewModel.updateSmartSearchDefinition(viewModel.defaultSmartSearchDefinition())
                        }
                    },
                    onScrollToTop = {
                        scope.launch {
                            if (ext.isLiteSpeed || ext.config.reducedMotion) resultsListState.scrollToItem(0)
                            else resultsListState.animateScrollToItem(0)
                        }
                    },
                    onPlaySongs = { list, idx ->
                        viewModel.container.playerConnection.playTracks(list, idx)
                    },
                    onTrackClickOverride = if (selectedIds.isNotEmpty()) {
                        { tr, _ ->
                            selectedIds = if (tr.id in selectedIds) selectedIds - tr.id else selectedIds + tr.id
                        }
                    } else null,
                    onTrackLongClick = { tr ->
                        selectedIds = if (tr.id in selectedIds) selectedIds - tr.id else selectedIds + tr.id
                    },
                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                    onSwipePlayNext = { tr ->
                        viewModel.container.playerConnection.addPlayNext(listOf(tr))
                        viewModel.showMessage("Playing next: ${TextNormalizer.stripUrlsForDisplay(tr.title, true)}")
                    },
                    onSwipeAddToQueue = { tr ->
                        viewModel.container.playerConnection.addToEnd(listOf(tr))
                        viewModel.showMessage("Added to queue: ${TextNormalizer.stripUrlsForDisplay(tr.title, true)}")
                    },
                    onTrackMore = onTrackMore,
                    trackStatusBadgeProvider = if (showHarmonyStudio) {
                        { tr -> statusBadgeByTrackId[tr.id] }
                    } else null
                )
            }

            com.example.ui.components.FastScrollLazyListOverlay(
                listState = resultsListState,
                itemCount = displayedResults.size,
                labelForIndex = { idx ->
                    displayedResults.getOrNull(idx)?.title?.firstOrNull()?.uppercaseChar()?.toString() ?: "#"
                }
            )

            if (showSmartSearchSelectAllFab) {
                val resultIds = displayedResults.map { it.id }
                val allSelected = resultIds.isNotEmpty() && resultIds.all { it in selectedIds }
                com.example.ui.components.SelectAllMiniFab(
                    allSelected = allSelected,
                    onToggleSelectAll = {
                        selectedIds = when {
                            resultIds.isEmpty() || allSelected -> emptySet()
                            else -> resultIds.toSet()
                        }
                    },
                    testTag = "smart_search_select_all_fab",
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HarmonyBuilderStudioPanel(
    definition: SmartPlaylistDefinition,
    availableKeys: List<String>,
    includeHarmonicNeighbors: Boolean,
    djFlowEnabled: Boolean,
    matchedCount: Int,
    onDefinitionChange: (SmartPlaylistDefinition) -> Unit,
    onToggleHarmonicNeighbors: (Boolean) -> Unit,
    onToggleDjFlow: () -> Unit,
    onPlayMix: () -> Unit,
    onSaveRegularPlaylist: () -> Unit,
    hPad: androidx.compose.ui.unit.Dp
) {
    val ext = LocalCadenceTheme.current
    val vibeCond = definition.rootGroup.conditions.firstOrNull { it.field == SmartField.PRIMARY_VIBE && !it.exclude }
    val selectedVibeTokens = remember(vibeCond?.value) {
        vibeCond?.value?.split(",", ";")?.map { it.trim() }?.filter { it.isNotBlank() }?.toSet().orEmpty()
    }
    val keyCond = definition.rootGroup.conditions.firstOrNull { it.field == SmartField.CAMELOT_KEY && !it.exclude }
    val selectedKeyTokens = remember(keyCond?.value) {
        keyCond?.value?.split(",", ";")?.map { it.trim().uppercase() }?.filter { it.isNotBlank() }.orEmpty()
    }
    val activeAnchorKey = selectedKeyTokens.firstOrNull()
    val bpmCond = definition.rootGroup.conditions.firstOrNull { it.field == SmartField.EFFECTIVE_BPM && !it.exclude }
    val energyCond = definition.rootGroup.conditions.firstOrNull { it.field == SmartField.VIBE_ENERGY && !it.exclude }

    Surface(
        color = ext.elevatedSurface,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("smart_search_harmony_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = hPad, vertical = CadenceSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "HARMONY & VIBE BUILDER",
                    style = MaterialTheme.typography.overline,
                    color = MaterialTheme.colors.primary
                )
                Text(
                    text = "$matchedCount matched",
                    style = MaterialTheme.typography.caption.tabular(),
                    color = ext.subtleText
                )
            }

            // 1. Vibe Mood
            Text(
                text = "Vibe Mood",
                style = MaterialTheme.typography.caption,
                color = ext.subtleText
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                modifier = Modifier.fillMaxWidth()
            ) {
                item(key = "hb_vibe_all") {
                    CadenceFilterChip(
                        selected = selectedVibeTokens.isEmpty(),
                        onClick = {
                            onDefinitionChange(
                                upsertHarmonyCondition(
                                    def = definition,
                                    field = SmartField.PRIMARY_VIBE,
                                    operator = SmartOperator.IS_ANY_OF,
                                    value = ""
                                )
                            )
                        },
                        label = "All Vibes",
                        modifier = Modifier.testTag("harmony_vibe_all")
                    )
                }
                items(VibeCategory.entries, key = { it.name }) { cat ->
                    val isSelected = cat.shortLabel in selectedVibeTokens || cat.label in selectedVibeTokens || cat.name in selectedVibeTokens
                    CadenceFilterChip(
                        selected = isSelected,
                        onClick = {
                            val nextValue = if (isSelected) "" else cat.shortLabel
                            onDefinitionChange(
                                upsertHarmonyCondition(
                                    def = definition,
                                    field = SmartField.PRIMARY_VIBE,
                                    operator = SmartOperator.IS_ANY_OF,
                                    value = nextValue
                                )
                            )
                        },
                        label = cat.shortLabel,
                        modifier = Modifier.testTag("harmony_vibe_${cat.name.lowercase()}")
                    )
                }
            }

            // 2. Camelot Key
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Harmonic Key (Camelot)",
                    style = MaterialTheme.typography.caption,
                    color = ext.subtleText
                )
                CadenceFilterChip(
                    selected = includeHarmonicNeighbors,
                    onClick = { onToggleHarmonicNeighbors(!includeHarmonicNeighbors) },
                    label = "±Harmonic",
                    leadingIcon = AppIcons.Key,
                    modifier = Modifier.testTag("harmony_compat_toggle")
                )
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                modifier = Modifier.fillMaxWidth()
            ) {
                item(key = "hb_key_any") {
                    CadenceFilterChip(
                        selected = activeAnchorKey == null,
                        onClick = {
                            onDefinitionChange(
                                upsertHarmonyCondition(
                                    def = definition,
                                    field = SmartField.CAMELOT_KEY,
                                    operator = SmartOperator.IS_ANY_OF,
                                    value = ""
                                )
                            )
                        },
                        label = "Any Key",
                        modifier = Modifier.testTag("harmony_key_any")
                    )
                }
                items(availableKeys, key = { it }) { code ->
                    val isSelected = activeAnchorKey.equals(code, ignoreCase = true)
                    val keyLabel = remember(code) { MusicalKeyInfo.parse(code)?.displayBadge ?: code }
                    CadenceFilterChip(
                        selected = isSelected,
                        onClick = {
                            val nextVal = if (isSelected) "" else camelotSelectionValue(code, includeHarmonicNeighbors)
                            onDefinitionChange(
                                upsertHarmonyCondition(
                                    def = definition,
                                    field = SmartField.CAMELOT_KEY,
                                    operator = SmartOperator.IS_ANY_OF,
                                    value = nextVal
                                )
                            )
                        },
                        label = keyLabel,
                        modifier = Modifier.testTag("harmony_key_$code")
                    )
                }
            }

            // 3. BPM Quick Ranges
            Text(
                text = "Tempo (BPM)",
                style = MaterialTheme.typography.caption,
                color = ext.subtleText
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(HarmonyBpmRange.entries, key = { it.name }) { rng ->
                    val selected = bpmCond != null &&
                        bpmCond.operator == rng.op &&
                        bpmCond.value.trim() == rng.v1 &&
                        bpmCond.secondValue.trim() == rng.v2
                    CadenceFilterChip(
                        selected = selected,
                        onClick = {
                            onDefinitionChange(
                                upsertHarmonyCondition(
                                    def = definition,
                                    field = SmartField.EFFECTIVE_BPM,
                                    operator = rng.op,
                                    value = rng.v1,
                                    secondValue = rng.v2
                                )
                            )
                        },
                        label = rng.label,
                        modifier = Modifier.testTag("harmony_bpm_${rng.id}")
                    )
                }
            }

            // 4. Energy Quick Ranges
            Text(
                text = "Energy",
                style = MaterialTheme.typography.caption,
                color = ext.subtleText
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(HarmonyEnergyRange.entries, key = { it.name }) { rng ->
                    val selected = energyCond != null &&
                        energyCond.operator == rng.op &&
                        energyCond.value.trim() == rng.v1 &&
                        energyCond.secondValue.trim() == rng.v2
                    CadenceFilterChip(
                        selected = selected,
                        onClick = {
                            onDefinitionChange(
                                upsertHarmonyCondition(
                                    def = definition,
                                    field = SmartField.VIBE_ENERGY,
                                    operator = rng.op,
                                    value = rng.v1,
                                    secondValue = rng.v2
                                )
                            )
                        },
                        label = rng.label,
                        modifier = Modifier.testTag("harmony_energy_${rng.id}")
                    )
                }
            }

            // 5. Flow & Mix Actions
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                modifier = Modifier.fillMaxWidth()
            ) {
                CadenceFilterChip(
                    selected = djFlowEnabled,
                    onClick = onToggleDjFlow,
                    label = "Harmonic DJ Flow",
                    leadingIcon = AppIcons.Tune,
                    modifier = Modifier.testTag("harmony_dj_flow_toggle")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
            ) {
                Button(
                    onClick = onPlayMix,
                    enabled = matchedCount > 0,
                    contentPadding = CadenceButtonDefaults.StandardContentPadding,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                        .testTag("harmony_play_mix_btn")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    SingleLineButtonLabel("PLAY MIX ($matchedCount)")
                }
                OutlinedButton(
                    onClick = onSaveRegularPlaylist,
                    enabled = matchedCount > 0,
                    contentPadding = CadenceButtonDefaults.StandardContentPadding,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                        .testTag("harmony_save_playlist_btn")
                ) {
                    Icon(AppIcons.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    SingleLineButtonLabel("SAVE PLAYLIST")
                }
            }
        }
    }
    Divider(color = ext.dividerColor, thickness = 0.6.dp)
}

