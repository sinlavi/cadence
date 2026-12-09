package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.Divider
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.FloatingActionButton
import androidx.compose.material.FloatingActionButtonDefaults
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.RangeSlider
import androidx.compose.material.Slider
import androidx.compose.material.Surface
import androidx.compose.material.Switch
import androidx.compose.material.Tab
import androidx.compose.material.TabRow
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.minimumInteractiveComponentSize
import com.example.ui.icons.AppIcons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.clip
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.yield
import com.example.core.model.CollectionSortOption
import com.example.core.model.HomeShortcutItem
import com.example.core.model.SmartCombinator
import com.example.core.model.SmartCondition
import com.example.core.model.SmartField
import com.example.core.model.SmartFieldKind
import com.example.core.model.SmartOperator
import com.example.core.model.SmartPlaylistDefinition
import com.example.core.model.SmartRuleGroup
import com.example.core.model.SmartSortSpec
import com.example.core.model.SortDirection
import com.example.core.model.SortField
import com.example.core.util.TextNormalizer
import com.example.data.db.PlaylistCoverTuple
import com.example.data.db.PlaylistWithCount
import com.example.data.db.SmartPlaylistEntity
import com.example.data.db.TrackEntity
import com.example.data.smart.SmartPlaylistEvaluator
import com.example.player.MusicalKeyInfo
import com.example.player.QueueFlowOrganizer
import com.example.player.VibeAnalyzer
import com.example.player.VibeCategory
import com.example.player.WhiteNoiseEngine
import com.example.ui.components.BatchActionBarOverlayConfig
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceAnimatedTabIndicator
import com.example.ui.components.CadenceAutocompleteDropdown
import com.example.ui.components.CadenceButtonDefaults
import com.example.ui.components.CadenceFilterChip
import com.example.ui.components.CadenceInlineSearchBar
import com.example.ui.components.CadenceLibraryPickerScreen
import com.example.ui.components.CadencePullRefreshBox
import com.example.ui.components.CollectionListRow
import com.example.ui.components.ConfigureFullScreenEdgeToEdgeDialogWindow
import com.example.ui.components.CreatePlaylistDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LocalBatchActionTools
import com.example.ui.components.LocalGesturePrefs
import com.example.ui.components.rememberFullScreenDialogInsetsData
import com.example.ui.components.PlaylistCardGridItem
import com.example.ui.components.PlaylistCollageArtwork
import com.example.ui.components.RegisterBatchActionBarOverlay
import com.example.ui.components.RowSwipeAction
import com.example.ui.components.ScreenFooterShortcutsSection
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.SwipeableRowContainer
import com.example.ui.components.TrackArtwork
import com.example.ui.components.applyAutocompleteSelection
import com.example.ui.components.cadenceAnimateGridItem
import com.example.ui.components.cadenceAnimateItem
import com.example.ui.components.cadenceDoubleTapHeaderToTop
import com.example.ui.components.cadenceHoldToInspect
import com.example.ui.components.cadencePressScale
import com.example.ui.components.cadenceSliderDoubleTapReset
import com.example.ui.components.cleanUiTag
import com.example.ui.components.rememberRankedAutocompleteMatches
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.roundToInt

@Composable
fun PlaylistsLibraryPane(
    viewModel: MainViewModel,
    externalQuery: String? = null,
    isActive: Boolean = true,
    hasOverlaySearchFab: Boolean = false,
    onPlayFabVisibleChange: (Boolean) -> Unit = {},
    onSelectionActiveChange: (Boolean) -> Unit = {},
    onOpenPlaylist: (Long) -> Unit,
    onOpenSmartPlaylist: (Long) -> Unit,
    onPlaylistMore: (PlaylistWithCount) -> Unit,
    onSmartPlaylistMore: (SmartPlaylistEntity) -> Unit,
    onOpenShortcut: ((HomeShortcutItem) -> Unit)? = null,
    onOpenVibePlaylistBuilder: (() -> Unit)? = null
) {
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val playlistCoverMap by viewModel.playlistCoverMap.collectAsStateWithLifecycle()
    val smartPlaylists by viewModel.smartPlaylists.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isLibraryRefreshing.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var internalSearch by rememberSaveable(selectedTab) { mutableStateOf("") }
    val activeQuery = externalQuery ?: internalSearch

    val (sortOption, sortDirection) = settings.effectivePlaylistsSort()
    val playlistsGridMode = settings.playlistsGridMode

    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var showDeleteBatchConfirm by remember { mutableStateOf(false) }
    var creatingSmartPlaylist by remember { mutableStateOf(false) }
    var selectedPlaylistIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    LaunchedEffect(isActive) {
        if (!isActive && selectedPlaylistIds.isNotEmpty()) {
            selectedPlaylistIds = emptySet()
        }
    }

    LaunchedEffect(isActive, selectedPlaylistIds.isNotEmpty()) {
        onSelectionActiveChange(isActive && selectedPlaylistIds.isNotEmpty())
    }

    val indexedPlaylists = remember(playlists) {
        playlists.map { it to TextNormalizer.normalizeForSearch("${it.name} ${it.description}") }
    }
    val indexedSmartPlaylists = remember(smartPlaylists) {
        smartPlaylists.map { it to TextNormalizer.normalizeForSearch("${it.name} ${it.description}") }
    }
    val searchTokens = remember(activeQuery) {
        TextNormalizer.splitSearchTokens(TextNormalizer.normalizeForSearch(activeQuery))
    }
    val filteredPlaylists = remember(indexedPlaylists, searchTokens, sortOption, sortDirection) {
        val base = if (searchTokens.isEmpty()) playlists else indexedPlaylists.mapNotNull { (pl, hay) ->
            if (TextNormalizer.matchesAllSearchTokens(hay, searchTokens)) pl else null
        }
        val cmp: Comparator<PlaylistWithCount> = when (sortOption.canonical()) {
            CollectionSortOption.TRACK_COUNT_DESC -> compareBy<PlaylistWithCount> { it.trackCount }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            CollectionSortOption.DURATION_DESC -> compareBy<PlaylistWithCount> { it.totalDurationMs }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            CollectionSortOption.YEAR_DESC -> compareBy<PlaylistWithCount> { it.updatedAt }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            else -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
        }
        val finalCmp = if (sortDirection == SortDirection.DESC) cmp.reversed() else cmp
        base.sortedWith(finalCmp)
    }
    val filteredSmartPlaylists = remember(indexedSmartPlaylists, searchTokens, sortOption, sortDirection) {
        val base = if (searchTokens.isEmpty()) smartPlaylists else indexedSmartPlaylists.mapNotNull { (sp, hay) ->
            if (TextNormalizer.matchesAllSearchTokens(hay, searchTokens)) sp else null
        }
        val cmp: Comparator<SmartPlaylistEntity> = when (sortOption.canonical()) {
            CollectionSortOption.YEAR_DESC -> compareBy<SmartPlaylistEntity> { it.createdAt }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            else -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
        }
        val finalCmp = if (sortDirection == SortDirection.DESC) cmp.reversed() else cmp
        base.sortedWith(finalCmp)
    }

    BackHandler(enabled = isActive && selectedPlaylistIds.isNotEmpty()) {
        selectedPlaylistIds = emptySet()
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            existingPlaylistNames = playlists.map { it.name }.toSet(),
            onCreate = { name, desc ->
                viewModel.createPlaylist(
                    name = name,
                    description = desc,
                    openTrackPickerAfter = true
                )
                showCreatePlaylistDialog = false
            },
            onDismiss = { showCreatePlaylistDialog = false }
        )
    }

    if (showDeleteBatchConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteBatchConfirm = false },
            title = { Text("Delete ${selectedPlaylistIds.size} Playlist(s)?") },
            text = { Text("Remove selected playlists? Audio files on your device will not be affected.") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deletePlaylists(selectedPlaylistIds)
                    selectedPlaylistIds = emptySet()
                    showDeleteBatchConfirm = false
                }) { SingleLineButtonLabel("DELETE") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteBatchConfirm = false }) { SingleLineButtonLabel("CANCEL") }
            }
        )
    }



    if (creatingSmartPlaylist) {
        SmartRuleEditorScreen(
            initial = null,
            viewModel = viewModel,
            onSave = { entity ->
                viewModel.saveSmartPlaylist(entity)
                creatingSmartPlaylist = false
            },
            onDismiss = { creatingSmartPlaylist = false }
        )
    }

    val batchTools = LocalBatchActionTools.current
    suspend fun resolveSelectedPlaylistTracks(): List<TrackEntity> = withContext(Dispatchers.IO) {
        selectedPlaylistIds.flatMap { id ->
            viewModel.container.database.playlistDao().getPlaylistTracksOnce(id)
        }.distinctBy { it.id }
    }

    RegisterBatchActionBarOverlay(
        ownerKey = "playlists_pane",
        config = if (!isActive || selectedPlaylistIds.isEmpty()) null else BatchActionBarOverlayConfig(
            key = "playlists_pane",
            selectedCount = selectedPlaylistIds.size,
            onCancel = { selectedPlaylistIds = emptySet() },
            onSelectAll = { selectedPlaylistIds = filteredPlaylists.map { it.id }.toSet() },
            onInvertSelection = {
                selectedPlaylistIds = filteredPlaylists.filter { it.id !in selectedPlaylistIds }.map { it.id }.toSet()
            },
            onPlayNow = {
                scope.launch {
                    val tracks = resolveSelectedPlaylistTracks()
                    if (tracks.isNotEmpty()) viewModel.container.playerConnection.playTracks(tracks, 0)
                    selectedPlaylistIds = emptySet()
                }
            },
            onPlayNext = {
                scope.launch {
                    val tracks = resolveSelectedPlaylistTracks()
                    if (tracks.isNotEmpty()) {
                        viewModel.container.playerConnection.addPlayNext(tracks)
                        viewModel.showMessage("Queued ${tracks.size} track(s) next.")
                    }
                    selectedPlaylistIds = emptySet()
                }
            },
            onAddToQueue = {
                scope.launch {
                    val tracks = resolveSelectedPlaylistTracks()
                    if (tracks.isNotEmpty()) {
                        viewModel.container.playerConnection.addToEnd(tracks)
                        viewModel.showMessage("Added ${tracks.size} track(s) to queue.")
                    }
                    selectedPlaylistIds = emptySet()
                }
            },
            onToggleFavorite = batchTools?.let { tools ->
                {
                    scope.launch {
                        val tracks = resolveSelectedPlaylistTracks()
                        if (tracks.isNotEmpty()) tools.onToggleFavoriteBatch(tracks)
                        selectedPlaylistIds = emptySet()
                    }
                }
            },
            onMergeSelected = batchTools?.let { tools ->
                {
                    scope.launch {
                        val tracks = resolveSelectedPlaylistTracks()
                        selectedPlaylistIds = emptySet()
                        when {
                            tracks.size >= 2 -> tools.onOpenMerger(tracks.map { it.id })
                            tracks.size == 1 -> tools.onOpenTrimmer(tracks.first().id)
                            else -> viewModel.showMessage("Select playlists with at least 2 tracks to merge.")
                        }
                    }
                }
            },
            onExportM3u = batchTools?.let { tools ->
                {
                    scope.launch {
                        val tracks = resolveSelectedPlaylistTracks()
                        if (tracks.isNotEmpty()) tools.onExportM3u8("cadence_playlists.m3u8", tracks)
                        selectedPlaylistIds = emptySet()
                    }
                }
            },
            onShareTracklistText = batchTools?.let { tools ->
                {
                    scope.launch {
                        val tracks = resolveSelectedPlaylistTracks()
                        if (tracks.isNotEmpty()) tools.onShareTracklistText(tracks)
                        selectedPlaylistIds = emptySet()
                    }
                }
            },
            onShare = {
                scope.launch {
                    val tracks = resolveSelectedPlaylistTracks()
                    if (tracks.isNotEmpty()) viewModel.shareTracks(tracks)
                    selectedPlaylistIds = emptySet()
                }
            },
            onDelete = { showDeleteBatchConfirm = true },
            showSelectAll = true
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("playlists_screen")
    ) {

        if (externalQuery == null) {
            CadenceInlineSearchBar(
                query = internalSearch,
                onQueryChange = { internalSearch = it },
                placeholder = if (selectedTab == 0) "Filter playlists..." else "Filter smart rule sets..."
            )
        }

        val instantTabs = ext.config.reducedMotion || ext.isLiteSpeed
        val myTabColor by animateColorAsState(
            targetValue = if (selectedTab == 0) MaterialTheme.colors.primary else ext.subtleText,
            animationSpec = if (instantTabs) snap() else tween(140),
            label = "pl_tab_0"
        )
        val smartTabColor by animateColorAsState(
            targetValue = if (selectedTab == 1) MaterialTheme.colors.primary else ext.subtleText,
            animationSpec = if (instantTabs) snap() else tween(140),
            label = "pl_tab_1"
        )

        TabRow(
            selectedTabIndex = selectedTab,
            backgroundColor = ext.elevatedSurface,
            contentColor = MaterialTheme.colors.primary,
            indicator = { tabPositions ->
                CadenceAnimatedTabIndicator(
                    tabPositions = tabPositions,
                    selectedTabIndex = selectedTab,
                    height = 2.5.dp,
                    color = MaterialTheme.colors.primary
                )
            }
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0; selectedPlaylistIds = emptySet() },
                text = { SingleLineButtonLabel("My Playlists (${playlists.size})", style = MaterialTheme.typography.button, color = myTabColor) },
                modifier = Modifier.testTag("tab_standard_playlists")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1; selectedPlaylistIds = emptySet() },
                text = { SingleLineButtonLabel("Smart Rules (${smartPlaylists.size})", style = MaterialTheme.typography.button, color = smartTabColor) },
                modifier = Modifier.testTag("tab_smart_playlists")
            )
        }

        val showPlaylistsFab = true
        LaunchedEffect(showPlaylistsFab) {
            onPlayFabVisibleChange(showPlaylistsFab)
        }
        val listBottomPad = when {
            showPlaylistsFab && hasOverlaySearchFab -> 152.dp
            showPlaylistsFab || hasOverlaySearchFab -> 96.dp
            else -> CadenceSpacing.xl
        }
        val gridBottomPad = when {
            showPlaylistsFab && hasOverlaySearchFab -> 152.dp
            showPlaylistsFab || hasOverlaySearchFab -> 96.dp
            else -> hPad
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        val animEnabled = !(ext.config.reducedMotion || ext.isLiteSpeed)
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                if (!animEnabled) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    fadeIn(tween(com.example.ui.theme.CadenceMotion.TAB_CONTENT_IN_MS, easing = FastOutSlowInEasing))
                        .togetherWith(
                            fadeOut(tween(com.example.ui.theme.CadenceMotion.TAB_CONTENT_OUT_MS, easing = FastOutSlowInEasing))
                        )
                }
            },
            label = "playlists_tab_content",
            modifier = Modifier.fillMaxSize()
        ) { activeTab ->
        Column(modifier = Modifier.fillMaxSize()) {
        if (activeTab == 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = hPad, end = CadenceSpacing.xs, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${filteredPlaylists.size} playlists",
                    style = MaterialTheme.typography.caption.tabular(),
                    color = ext.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (onOpenVibePlaylistBuilder != null) {
                    CadenceFilterChip(
                        selected = false,
                        onClick = onOpenVibePlaylistBuilder,
                        label = "Vibe & Harmony",
                        leadingIcon = AppIcons.Tune,
                        modifier = Modifier
                            .padding(end = CadenceSpacing.xs)
                            .testTag("playlists_vibe_builder_btn")
                    )
                }
                CollectionSortButton(
                    selected = sortOption,
                    direction = sortDirection,
                    options = listOf(
                        CollectionSortOption.NAME_ASC,
                        CollectionSortOption.TRACK_COUNT_DESC,
                        CollectionSortOption.DURATION_DESC,
                        CollectionSortOption.YEAR_DESC
                    ),
                    contentDescription = "Sort Playlists",
                    labelOverride = { if (it == CollectionSortOption.YEAR_DESC) "Recently Updated" else it.criterionLabel },
                    onSelectOption = { opt ->
                        viewModel.updateSettings {
                            it.copy(
                                playlistsSortOption = opt.canonical(),
                                playlistsSortDirection = opt.defaultDirection()
                            )
                        }
                    },
                    onSelectDirection = { dir ->
                        viewModel.updateSettings { it.copy(playlistsSortDirection = dir) }
                    }
                )
                IconButton(
                    onClick = { viewModel.updateSettings { it.copy(playlistsGridMode = !it.playlistsGridMode) } },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("playlists_view_toggle")
                ) {
                    Icon(
                        imageVector = if (playlistsGridMode) AppIcons.ViewList else AppIcons.GridView,
                        contentDescription = if (playlistsGridMode) "Switch to List View" else "Switch to Grid View"
                    )
                }
            }
            Divider(color = ext.dividerColor)

            CadencePullRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { viewModel.pullToScanLibrary() },
                indicatorTag = "playlists_pull_refresh",
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                if (filteredPlaylists.isEmpty()) {
                    EmptyStateView(
                        title = if (activeQuery.isNotBlank()) "No Matching Playlists" else "No Playlists Yet",
                        subtitle = if (activeQuery.isNotBlank()) "Try another search keyword." else "Create a custom playlist or import an existing .m3u / .m3u8 file.",
                        actionLabel = if (activeQuery.isNotBlank()) null else "Create Playlist",
                        onAction = if (activeQuery.isNotBlank()) null else { { showCreatePlaylistDialog = true } },
                        icon = AppIcons.PlaylistPlay,
                        scrollable = true,
                        minHeight = 220.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (playlistsGridMode) {
                    val gridCols = if (settings.gridColumnCount > 0) {
                        GridCells.Fixed(settings.gridColumnCount)
                    } else {
                        GridCells.Adaptive(minSize = if (isCompact) 136.dp else 156.dp)
                    }
                    LazyVerticalGrid(
                        columns = gridCols,
                        contentPadding = PaddingValues(
                            start = hPad,
                            top = hPad,
                            end = hPad,
                            bottom = gridBottomPad
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (isCompact) CadenceSpacing.sm else CadenceSpacing.md),
                        horizontalArrangement = Arrangement.spacedBy(if (isCompact) CadenceSpacing.sm else CadenceSpacing.md),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredPlaylists, key = { "plg_${it.id}" }, contentType = { "playlist_grid" }) { pl ->
                            val isSelected = pl.id in selectedPlaylistIds
                            val coverItems = playlistCoverMap[pl.id].orEmpty()
                            PlaylistCardGridItem(
                                title = pl.name,
                                subtitle = "${pl.trackCount} tracks • ${TextNormalizer.formatDuration(pl.totalDurationMs)}",
                                coverItems = coverItems,
                                fallbackIcon = AppIcons.PlaylistPlay,
                                isSelected = isSelected,
                                selectionMode = selectedPlaylistIds.isNotEmpty(),
                                onClick = {
                                    if (selectedPlaylistIds.isNotEmpty()) {
                                        selectedPlaylistIds = if (isSelected) selectedPlaylistIds - pl.id else selectedPlaylistIds + pl.id
                                    } else {
                                        onOpenPlaylist(pl.id)
                                    }
                                },
                                onLongClick = {
                                    selectedPlaylistIds = if (isSelected) selectedPlaylistIds - pl.id else selectedPlaylistIds + pl.id
                                },
                                onMoreClick = { onPlaylistMore(pl) },
                                modifier = cadenceAnimateGridItem(!(ext.isLiteSpeed || ext.config.reducedMotion))
                                    .testTag("playlist_card_${pl.id}")
                            )
                        }
                        if (onOpenShortcut != null) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "pl_grid_shortcuts") {
                                ScreenFooterShortcutsSection(viewModel = viewModel, onOpenShortcut = onOpenShortcut, horizontalPadding = 0.dp)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = listBottomPad)
                    ) {
                        items(filteredPlaylists, key = { "pl_${it.id}" }, contentType = { "playlist_row" }) { pl ->
                            val isSelected = pl.id in selectedPlaylistIds
                            val coverItems = playlistCoverMap[pl.id].orEmpty()
                            CollectionListRow(
                                title = pl.name,
                                subtitle = "${pl.trackCount} tracks • ${TextNormalizer.formatDuration(pl.totalDurationMs)}",
                                customLeading = {
                                    PlaylistCollageArtwork(
                                        items = coverItems,
                                        playlistName = pl.name,
                                        modifier = Modifier.size(if (isCompact) 44.dp else 48.dp),
                                        cornerRadius = 8.dp
                                    )
                                },
                                isSelected = isSelected,
                                selectionMode = selectedPlaylistIds.isNotEmpty(),
                                onClick = {
                                    if (selectedPlaylistIds.isNotEmpty()) {
                                        selectedPlaylistIds = if (isSelected) selectedPlaylistIds - pl.id else selectedPlaylistIds + pl.id
                                    } else {
                                        onOpenPlaylist(pl.id)
                                    }
                                },
                                onLongClick = {
                                    selectedPlaylistIds = if (isSelected) selectedPlaylistIds - pl.id else selectedPlaylistIds + pl.id
                                },
                                onMoreClick = { onPlaylistMore(pl) },
                                modifier = cadenceAnimateItem(!(ext.isLiteSpeed || ext.config.reducedMotion))
                                    .testTag("playlist_card_${pl.id}")
                            )
                        }
                        if (onOpenShortcut != null) {
                            item(key = "pl_list_shortcuts") {
                                ScreenFooterShortcutsSection(viewModel = viewModel, onOpenShortcut = onOpenShortcut, horizontalPadding = hPad)
                            }
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ext.elevatedSurface)
                    .padding(horizontal = hPad, vertical = CadenceSpacing.sm)
            ) {
                Button(
                    onClick = { creatingSmartPlaylist = true },
                    contentPadding = CadenceButtonDefaults.CompactContentPadding,
                    modifier = Modifier.fillMaxWidth().heightIn(min = CadenceButtonDefaults.MinVisualHeight).testTag("create_smart_playlist_button")
                ) {
                    Icon(AppIcons.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    SingleLineButtonLabel(if (isCompact) "NEW SMART RULES" else "CREATE SMART PLAYLIST")
                }
            }
            Divider(color = ext.dividerColor)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = hPad, end = CadenceSpacing.xs, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${filteredSmartPlaylists.size} smart rule sets",
                    style = MaterialTheme.typography.caption.tabular(),
                    color = ext.subtleText,
                    modifier = Modifier.weight(1f)
                )
                CollectionSortButton(
                    selected = sortOption,
                    direction = sortDirection,
                    options = listOf(CollectionSortOption.NAME_ASC, CollectionSortOption.YEAR_DESC),
                    contentDescription = "Sort Smart Rules",
                    labelOverride = { if (it == CollectionSortOption.YEAR_DESC) "Recently Updated" else it.criterionLabel },
                    onSelectOption = { opt ->
                        viewModel.updateSettings {
                            it.copy(
                                playlistsSortOption = opt.canonical(),
                                playlistsSortDirection = opt.defaultDirection()
                            )
                        }
                    },
                    onSelectDirection = { dir ->
                        viewModel.updateSettings { it.copy(playlistsSortDirection = dir) }
                    }
                )
                IconButton(
                    onClick = { viewModel.updateSettings { it.copy(playlistsGridMode = !it.playlistsGridMode) } },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("smart_playlists_view_toggle")
                ) {
                    Icon(
                        imageVector = if (playlistsGridMode) AppIcons.ViewList else AppIcons.GridView,
                        contentDescription = if (playlistsGridMode) "Switch to List View" else "Switch to Grid View"
                    )
                }
            }
            Divider(color = ext.dividerColor)
            CadencePullRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { viewModel.pullToScanLibrary() },
                indicatorTag = "smart_playlists_pull_refresh",
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                if (filteredSmartPlaylists.isEmpty()) {
                    EmptyStateView(
                        title = "No Smart Rules Match",
                        subtitle = "Clear your filter or create a new rule group.",
                        icon = AppIcons.AutoAwesome,
                        scrollable = true,
                        minHeight = 220.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (playlistsGridMode) {
                    val gridCols = if (settings.gridColumnCount > 0) {
                        GridCells.Fixed(settings.gridColumnCount)
                    } else {
                        GridCells.Adaptive(minSize = if (isCompact) 136.dp else 156.dp)
                    }
                    LazyVerticalGrid(
                        columns = gridCols,
                        contentPadding = PaddingValues(
                            start = hPad,
                            top = hPad,
                            end = hPad,
                            bottom = gridBottomPad
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (isCompact) CadenceSpacing.sm else CadenceSpacing.md),
                        horizontalArrangement = Arrangement.spacedBy(if (isCompact) CadenceSpacing.sm else CadenceSpacing.md),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredSmartPlaylists, key = { "spg_${it.id}" }, contentType = { "smart_grid" }) { sp ->
                            PlaylistCardGridItem(
                                title = sp.name,
                                subtitle = sp.description.ifBlank { "Dynamic smart rule set" },
                                badgeText = if (sp.isBuiltIn) "Preset" else null,
                                fallbackIcon = AppIcons.AutoAwesome,
                                onClick = { onOpenSmartPlaylist(sp.id) },
                                onLongClick = { onSmartPlaylistMore(sp) },
                                onMoreClick = { onSmartPlaylistMore(sp) },
                                modifier = cadenceAnimateGridItem(!(ext.isLiteSpeed || ext.config.reducedMotion))
                                    .testTag("smart_playlist_card_${sp.id}")
                            )
                        }
                        if (onOpenShortcut != null) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "sp_grid_shortcuts") {
                                ScreenFooterShortcutsSection(viewModel = viewModel, onOpenShortcut = onOpenShortcut, horizontalPadding = 0.dp)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = listBottomPad)
                    ) {
                        items(filteredSmartPlaylists, key = { "sp_${it.id}" }, contentType = { "smart_row" }) { sp ->
                            CollectionListRow(
                                title = sp.name,
                                subtitle = sp.description.ifBlank { "Dynamic smart rule set" },
                                trailingMeta = if (sp.isBuiltIn) "Preset" else null,
                                leadingIcon = AppIcons.AutoAwesome,
                                onClick = { onOpenSmartPlaylist(sp.id) },
                                onLongClick = { onSmartPlaylistMore(sp) },
                                onMoreClick = { onSmartPlaylistMore(sp) },
                                modifier = cadenceAnimateItem(!(ext.isLiteSpeed || ext.config.reducedMotion))
                                    .testTag("smart_playlist_card_${sp.id}")
                            )
                        }
                        if (onOpenShortcut != null) {
                            item(key = "sp_list_shortcuts") {
                                ScreenFooterShortcutsSection(viewModel = viewModel, onOpenShortcut = onOpenShortcut, horizontalPadding = hPad)
                            }
                        }
                    }
                }
            }
        }
        }
        }
        if (showPlaylistsFab) {
            FloatingActionButton(
                onClick = {
                    if (selectedTab == 0) {
                        showCreatePlaylistDialog = true
                    } else {
                        creatingSmartPlaylist = true
                    }
                },
                backgroundColor = MaterialTheme.colors.primary,
                contentColor = MaterialTheme.colors.onPrimary,
                elevation = if (ext.isLiteSpeed) {
                    FloatingActionButtonDefaults.elevation(0.dp, 0.dp)
                } else {
                    FloatingActionButtonDefaults.elevation(4.dp, 6.dp)
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("create_playlist_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = if (selectedTab == 0) "Create Playlist" else "Create Smart Playlist"
                )
            }
        }
        }
    }
}

@Composable
fun PlaylistsScreen(
    viewModel: MainViewModel,
    onOpenPlaylist: (Long) -> Unit,
    onOpenSmartPlaylist: (Long) -> Unit,
    onPlaylistMore: (PlaylistWithCount) -> Unit,
    onSmartPlaylistMore: (SmartPlaylistEntity) -> Unit,
    onOpenShortcut: ((HomeShortcutItem) -> Unit)? = null,
    onOpenVibePlaylistBuilder: (() -> Unit)? = null
) {
    PlaylistsLibraryPane(
        viewModel = viewModel,
        externalQuery = null,
        onOpenPlaylist = onOpenPlaylist,
        onOpenSmartPlaylist = onOpenSmartPlaylist,
        onPlaylistMore = onPlaylistMore,
        onSmartPlaylistMore = onSmartPlaylistMore,
        onOpenShortcut = onOpenShortcut,
        onOpenVibePlaylistBuilder = onOpenVibePlaylistBuilder
    )
}

@Composable
fun SmartRuleEditorScreen(
    initial: SmartPlaylistEntity?,
    viewModel: MainViewModel,
    onSave: (SmartPlaylistEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg

    val defaultDefinition = remember(initial) {
        if (initial != null) {
            SmartPlaylistEvaluator.parseDefinition(initial.definitionJson)
        } else {
            SmartPlaylistDefinition(
                rootGroup = SmartRuleGroup(
                    id = UUID.randomUUID().toString(),
                    combinator = SmartCombinator.ALL,
                    conditions = listOf(
                        SmartCondition(
                            id = UUID.randomUUID().toString(),
                            field = SmartField.PLAY_COUNT,
                            operator = SmartOperator.GREATER_THAN,
                            value = "5"
                        )
                    )
                )
            )
        }
    }

    val defaultSmartName = remember(initial) {
        if (initial != null) {
            initial.name
        } else {
            com.example.ui.components.suggestDefaultPlaylistName(
                existingNames = viewModel.smartPlaylists.value.map { it.name },
                baseName = "Smart Mix"
            )
        }
    }

    val allTracksState by viewModel.allTracks.collectAsStateWithLifecycle()
    val playlistsState by viewModel.playlists.collectAsStateWithLifecycle()
    val playlistCoverMapState by viewModel.playlistCoverMap.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

    var name by remember(initial) { mutableStateOf(defaultSmartName) }
    var description by remember(initial) { mutableStateOf(initial?.description ?: "") }
    var definition by remember(initial) { mutableStateOf(defaultDefinition) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showPreviewTracks by remember { mutableStateOf(false) }

    val hasUnsavedChanges = remember(name, description, definition, initial, defaultDefinition, defaultSmartName) {
        name != defaultSmartName ||
            description != (initial?.description ?: "") ||
            definition != defaultDefinition
    }

    fun attemptDismiss() {
        if (hasUnsavedChanges) {
            showDiscardDialog = true
        } else {
            onDismiss()
        }
    }

    var matchedTracks by remember { mutableStateOf<List<TrackEntity>>(emptyList()) }
    LaunchedEffect(definition) {
        matchedTracks = withContext(Dispatchers.IO) {
            if (SmartPlaylistEvaluator.requiresInMemoryEvaluation(definition)) {
                SmartPlaylistEvaluator.evaluateInMemory(viewModel.allTracks.value, definition)
            } else {
                viewModel.container.database.trackDao()
                    .queryTracksRaw(SmartPlaylistEvaluator.buildSmartPlaylistQuery(definition))
            }
        }
    }

    val ruleSummaryText = remember(definition.rootGroup) {
        summarizeRuleGroup(definition.rootGroup)
    }

    fun buildEntity(asNew: Boolean): SmartPlaylistEntity {
        val baseName = name.trim().ifBlank { defaultSmartName }
        val finalName = if (asNew && initial != null && baseName == initial.name) "$baseName (Copy)" else baseName
        return SmartPlaylistEntity(
            id = if (asNew) 0L else (initial?.id ?: 0L),
            name = finalName,
            description = description.trim(),
            definitionJson = SmartPlaylistEvaluator.encodeDefinition(definition),
            isBuiltIn = if (asNew) false else (initial?.isBuiltIn ?: false),
            createdAt = if (asNew) System.currentTimeMillis() else (initial?.createdAt ?: System.currentTimeMillis())
        )
    }

    Dialog(
        onDismissRequest = { attemptDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = false
        )
    ) {
        ConfigureFullScreenEdgeToEdgeDialogWindow(isDarkTheme = ext.isDark)
        val insets = rememberFullScreenDialogInsetsData()
        BackHandler { attemptDismiss() }

        if (showDiscardDialog) {
            AlertDialog(
                onDismissRequest = { showDiscardDialog = false },
                title = { Text("Discard Unsaved Rules?") },
                text = { Text("You have modified this smart playlist's rules or details.") },
                confirmButton = {
                    Button(onClick = {
                        showDiscardDialog = false
                        onDismiss()
                    }) { SingleLineButtonLabel("DISCARD") }
                },
                dismissButton = {
                    TextButton(onClick = { showDiscardDialog = false }) { SingleLineButtonLabel("KEEP EDITING") }
                }
            )
        }

        Surface(
            color = MaterialTheme.colors.background,
            modifier = Modifier
                .fillMaxSize()
                .testTag("smart_rule_editor_screen")
        ) {
            SmartRuleEditorContent(
                modifier = Modifier.padding(top = insets.statusTop, bottom = insets.imeAboveNav),
                title = if (initial == null) "New Smart Playlist" else "Edit Smart Rules",
                navigationIconVector = Icons.Default.Close,
                navigationContentDescription = "Close Smart Rule Editor",
                onNavigateBack = { attemptDismiss() },
                onResetRules = {
                    name = defaultSmartName
                    description = initial?.description ?: ""
                    definition = defaultDefinition
                },
                definition = definition,
                onDefinitionChange = { definition = it },
                matchedTracks = matchedTracks,
                ruleSummaryText = ruleSummaryText,
                showPreviewTracks = showPreviewTracks,
                onTogglePreviewTracks = { showPreviewTracks = !showPreviewTracks },
                suggestionsProvider = { field -> viewModel.libraryAutocompleteSuggestions(field) },
                indexedSuggestionsProvider = { field -> viewModel.libraryIndexedAutocompleteSuggestions(field) },
                allTracks = allTracksState,
                currentTrackId = playbackState.currentTrack?.id,
                playlists = playlistsState,
                playlistCoverMap = playlistCoverMapState,
                onLoadPlaylistTracks = { plId -> viewModel.getTracksForPlaylist(plId) },
                metadataHeaderSlot = {
                    Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                        ) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("Smart Playlist Name") },
                                placeholder = { Text("e.g. Forgotten Rock Favorites") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("smart_name_input")
                            )

                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = { Text("Description (optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                },
                bottomBarSlot = {
                    Surface(color = ext.elevatedSurface, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = hPad,
                                end = hPad,
                                top = CadenceSpacing.sm,
                                bottom = if (insets.navBottom > 0.dp) insets.navBottom + CadenceSpacing.sm else CadenceSpacing.md
                            ),
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                    ) {
                        if (initial != null) {
                            OutlinedButton(
                                onClick = { onSave(buildEntity(asNew = true)) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f).heightIn(min = CadenceButtonDefaults.MinVisualHeight).cadencePressScale(enabled = LocalGesturePrefs.current.cardQuickGestures)
                            ) {
                                SingleLineButtonLabel("SAVE AS NEW")
                            }
                        } else {
                            OutlinedButton(
                                onClick = { attemptDismiss() },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f).heightIn(min = CadenceButtonDefaults.MinVisualHeight).cadencePressScale(enabled = LocalGesturePrefs.current.cardQuickGestures)
                            ) {
                                SingleLineButtonLabel("CANCEL")
                            }
                        }
                        Button(
                            onClick = { onSave(buildEntity(asNew = false)) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                .cadencePressScale(enabled = LocalGesturePrefs.current.cardQuickGestures)
                                .testTag("save_smart_rules_button")
                        ) {
                            Icon(AppIcons.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel("SAVE RULES")
                        }
                    }
                    }
                }
            )
        }
    }
}

@Composable
internal fun SmartRuleEditorContent(
    title: String,
    navigationIconVector: androidx.compose.ui.graphics.vector.ImageVector,
    navigationContentDescription: String,
    onNavigateBack: () -> Unit,
    onResetRules: () -> Unit,
    definition: SmartPlaylistDefinition,
    onDefinitionChange: (SmartPlaylistDefinition) -> Unit,
    matchedTracks: List<TrackEntity>,
    ruleSummaryText: String,
    showPreviewTracks: Boolean,
    onTogglePreviewTracks: () -> Unit,
    modifier: Modifier = Modifier,
    topBarExtraActions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
    onPreviewTrackClick: ((TrackEntity, Int) -> Unit)? = null,
    onViewAllMatches: (() -> Unit)? = null,
    defaultMaxSliderValue: Int = 50,
    suggestionsProvider: ((SmartField) -> List<String>)? = null,
    indexedSuggestionsProvider: ((SmartField) -> List<TextNormalizer.IndexedSuggestion>)? = null,
    autoFocusEmptyField: Boolean = false,
    allTracks: List<TrackEntity> = emptyList(),
    currentTrackId: Long? = null,
    playlists: List<PlaylistWithCount> = emptyList(),
    playlistCoverMap: Map<Long, List<PlaylistCoverTuple>> = emptyMap(),
    onLoadPlaylistTracks: (suspend (Long) -> List<TrackEntity>)? = null,
    metadataHeaderSlot: (@Composable () -> Unit)? = null,
    bottomBarSlot: @Composable () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    Column(modifier = modifier.fillMaxSize()) {
        CadenceAdaptiveTopBar(
            elevation = 0.dp,
            modifier = Modifier.cadenceDoubleTapHeaderToTop(
                enabled = gesturePrefs.doubleTapHeaderScrollTop,
                hapticEnabled = gesturePrefs.hapticFeedback
            ) { scope.launch { scrollState.scrollTo(0) } },
            title = {
                Text(
                    title,
                    style = MaterialTheme.typography.h6,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                IconButton(onClick = onNavigateBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(navigationIconVector, contentDescription = navigationContentDescription)
                }
            },
            actions = {
                IconButton(
                    onClick = onResetRules,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reset Rules")
                }
                topBarExtraActions()
            }
        )
        Divider(color = ext.dividerColor, thickness = 0.6.dp)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            Surface(
                color = ext.elevatedSurface,
                elevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad, vertical = CadenceSpacing.md)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onTogglePreviewTracks),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ext.primaryContainer,
                            elevation = 0.dp,
                            modifier = Modifier.cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
                        ) {
                            Text(
                                text = "${matchedTracks.size} matches",
                                style = MaterialTheme.typography.overline.tabular(),
                                color = ext.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Live Rule Preview",
                                style = MaterialTheme.typography.subtitle2,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (ruleSummaryText.isNotBlank()) {
                                Text(
                                    text = ruleSummaryText,
                                    style = MaterialTheme.typography.caption,
                                    color = ext.subtleText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            imageVector = if (showPreviewTracks) AppIcons.ExpandLess else AppIcons.ExpandMore,
                            contentDescription = "Toggle preview tracks",
                            tint = MaterialTheme.colors.primary
                        )
                    }
                    if (showPreviewTracks) {
                        Spacer(Modifier.height(CadenceSpacing.sm))
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        if (matchedTracks.isEmpty()) {
                            Text(
                                "No tracks in your library match these criteria yet.",
                                style = MaterialTheme.typography.caption,
                                color = ext.subtleText,
                                modifier = Modifier.padding(top = CadenceSpacing.sm)
                            )
                        } else {
                            matchedTracks.take(8).forEachIndexed { idx, track ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (onPreviewTrackClick != null) {
                                                Modifier.clickable { onPreviewTrackClick(track, idx) }
                                            } else Modifier
                                        )
                                        .padding(vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TrackArtwork(track.artworkUri, track.contentUri, track.title, Modifier.size(32.dp))
                                    Spacer(Modifier.width(CadenceSpacing.sm))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(track.title, style = MaterialTheme.typography.body2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(track.artist, style = MaterialTheme.typography.caption, color = ext.subtleText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text(
                                        TextNormalizer.formatDuration(track.durationMs),
                                        style = MaterialTheme.typography.caption.tabular(),
                                        color = ext.subtleText
                                    )
                                }
                            }
                            if (matchedTracks.size > 8 || onViewAllMatches != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    if (matchedTracks.size > 8) {
                                        Text(
                                            "+ ${matchedTracks.size - 8} more matches",
                                            style = MaterialTheme.typography.caption.tabular(),
                                            color = MaterialTheme.colors.primary
                                        )
                                    } else {
                                        Spacer(Modifier.width(1.dp))
                                    }
                                    if (onViewAllMatches != null && matchedTracks.isNotEmpty()) {
                                        TextButton(
                                            onClick = onViewAllMatches,
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            SingleLineButtonLabel("VIEW ALL (${matchedTracks.size})", color = MaterialTheme.colors.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)

            metadataHeaderSlot?.invoke()

            Text(
                "CONDITION GROUPS",
                style = MaterialTheme.typography.overline,
                color = MaterialTheme.colors.primary,
                modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.sm)
            )

            RuleGroupEditorCard(
                group = definition.rootGroup,
                depth = 0,
                onChange = { updatedRoot -> onDefinitionChange(definition.copy(rootGroup = updatedRoot)) },
                onRemoveGroup = null,
                suggestionsProvider = suggestionsProvider,
                indexedSuggestionsProvider = indexedSuggestionsProvider,
                autoFocusEmptyField = autoFocusEmptyField,
                allTracks = allTracks,
                currentTrackId = currentTrackId,
                playlists = playlists,
                playlistCoverMap = playlistCoverMap,
                onLoadPlaylistTracks = onLoadPlaylistTracks
            )

            Divider(color = ext.dividerColor, thickness = 0.6.dp)
            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                ) {
                    Text(
                        "SORTING & RESULT LIMIT",
                        style = MaterialTheme.typography.overline,
                        color = MaterialTheme.colors.primary
                    )
                    val primarySort = definition.sorts.firstOrNull() ?: SmartSortSpec()
                    var sortMenuOpen by remember { mutableStateOf(false) }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { sortMenuOpen = true },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                    .cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
                            ) {
                                SingleLineButtonLabel(
                                    text = "Sort: ${primarySort.field.label}",
                                    style = MaterialTheme.typography.caption,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                                SortField.entries.forEach { sf ->
                                    DropdownMenuItem(
                                        onClick = {
                                            onDefinitionChange(definition.copy(sorts = listOf(primarySort.copy(field = sf))))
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
                                onDefinitionChange(definition.copy(sorts = listOf(primarySort.copy(direction = nextDir))))
                            },
                            label = if (primarySort.direction == SortDirection.DESC) "Desc" else "Asc",
                            modifier = Modifier.cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
                        )
                    }

                    var maxSlider by remember(definition.maxResults) {
                        mutableFloatStateOf(definition.maxResults.coerceIn(10, 500).toFloat())
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .cadenceSliderDoubleTapReset(
                                enabled = gesturePrefs.doubleTapSliderReset,
                                hapticEnabled = gesturePrefs.hapticFeedback
                            ) {
                                maxSlider = defaultMaxSliderValue.toFloat()
                                onDefinitionChange(definition.copy(maxResults = defaultMaxSliderValue))
                            }
                    ) {
                        Text("Maximum Tracks: ${maxSlider.toInt()}", style = MaterialTheme.typography.caption.tabular(), color = ext.subtleText)
                        Slider(
                            value = maxSlider,
                            onValueChange = { maxSlider = it },
                            onValueChangeFinished = { onDefinitionChange(definition.copy(maxResults = maxSlider.toInt())) },
                            valueRange = 10f..500f
                        )
                    }
                }
            }
        }

        Divider(color = ext.dividerColor)
        bottomBarSlot()
    }
}

@Composable
internal fun RuleGroupEditorCard(
    group: SmartRuleGroup,
    depth: Int,
    onChange: (SmartRuleGroup) -> Unit,
    onRemoveGroup: (() -> Unit)?,
    suggestionsProvider: ((SmartField) -> List<String>)? = null,
    indexedSuggestionsProvider: ((SmartField) -> List<TextNormalizer.IndexedSuggestion>)? = null,
    autoFocusEmptyField: Boolean = false,
    allTracks: List<TrackEntity> = emptyList(),
    currentTrackId: Long? = null,
    playlists: List<PlaylistWithCount> = emptyList(),
    playlistCoverMap: Map<Long, List<PlaylistCoverTuple>> = emptyMap(),
    onLoadPlaylistTracks: (suspend (Long) -> List<TrackEntity>)? = null
) {
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val bg = if (depth == 0) MaterialTheme.colors.surface else ext.tonalSurface

    val firstEmptyConditionIdx = remember(group.conditions, autoFocusEmptyField) {
        if (!autoFocusEmptyField) -1
        else group.conditions.indexOfFirst { cond ->
            cond.value.isBlank() &&
                cond.field.kind in setOf(SmartFieldKind.TEXT, SmartFieldKind.NUMBER) &&
                cond.operator !in setOf(SmartOperator.IS_EMPTY, SmartOperator.IS_NOT_EMPTY) &&
                cond.field != SmartField.RATING
        }
    }

    Surface(
        color = bg,
        elevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = hPad, vertical = CadenceSpacing.sm)
            ) {
                CadenceFilterChip(
                    selected = group.combinator == SmartCombinator.ALL,
                    onClick = { onChange(group.copy(combinator = SmartCombinator.ALL)) },
                    label = "Match ALL"
                )
                CadenceFilterChip(
                    selected = group.combinator == SmartCombinator.ANY,
                    onClick = { onChange(group.copy(combinator = SmartCombinator.ANY)) },
                    label = "Match ANY"
                )
                Spacer(Modifier.weight(1f))
                if (onRemoveGroup != null) {
                    IconButton(onClick = onRemoveGroup, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Delete, contentDescription = "Remove Group", tint = MaterialTheme.colors.error, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)

            val indexedConditions = group.conditions.withIndex().toList()
            val nonHarmonyIndexed = indexedConditions.filter { it.value.field !in QueueFlowOrganizer.HARMONIC_FILTER_FIELDS }
            val harmonyIndexed = indexedConditions.filter { it.value.field in QueueFlowOrganizer.HARMONIC_FILTER_FIELDS }
            val seedValue = group.conditions.firstOrNull { it.field == SmartField.HARMONIC_SEED }?.value?.trim().orEmpty()
            var harmonyAccordionExpanded by rememberSaveable(group.id) { mutableStateOf(seedValue.isBlank()) }
            LaunchedEffect(seedValue) {
                harmonyAccordionExpanded = seedValue.isBlank()
            }

            fun updateConditionAt(origIdx: Int, updated: SmartCondition) {
                val old = group.conditions.getOrNull(origIdx)
                val next = group.conditions.toMutableList()
                val activeSeedTrack = (if (updated.field == SmartField.HARMONIC_SEED) {
                    updated.value.trim().toLongOrNull()
                } else {
                    next.firstOrNull { it.field == SmartField.HARMONIC_SEED }?.value?.trim()?.toLongOrNull()
                })?.let { seedId -> allTracks.firstOrNull { it.id == seedId } }

                val finalUpdated = if (
                    old != null &&
                    old.field != updated.field &&
                    updated.field in QueueFlowOrganizer.HARMONIC_FILTER_FIELDS &&
                    activeSeedTrack != null
                ) {
                    QueueFlowOrganizer.applyHarmonicSeedToCondition(updated, VibeAnalyzer.analyze(activeSeedTrack))
                } else {
                    updated
                }
                next[origIdx] = finalUpdated

                val finalConditions = if (updated.field == SmartField.HARMONIC_SEED) {
                    QueueFlowOrganizer.applyHarmonicBuilderSeedToConditions(next, activeSeedTrack)
                } else {
                    next
                }
                onChange(group.copy(conditions = finalConditions))
            }

            nonHarmonyIndexed.forEach { (origIdx, cond) ->
                val suggestions = remember(cond.field, suggestionsProvider) {
                    suggestionsProvider?.invoke(cond.field).orEmpty()
                }
                val indexedSuggestions = remember(cond.field, indexedSuggestionsProvider) {
                    indexedSuggestionsProvider?.invoke(cond.field).orEmpty()
                }
                ConditionRowEditor(
                    condition = cond,
                    suggestions = suggestions,
                    indexedSuggestions = indexedSuggestions,
                    autoFocusOnMount = autoFocusEmptyField && origIdx == firstEmptyConditionIdx,
                    allTracks = allTracks,
                    currentTrackId = currentTrackId,
                    playlists = playlists,
                    playlistCoverMap = playlistCoverMap,
                    onLoadPlaylistTracks = onLoadPlaylistTracks,
                    onUpdate = { updated -> updateConditionAt(origIdx, updated) },
                    onDelete = {
                        val next = group.conditions.toMutableList()
                        next.removeAt(origIdx)
                        onChange(group.copy(conditions = next))
                    }
                )
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
            }

            if (harmonyIndexed.isNotEmpty()) {
                Surface(
                    color = ext.tonalSurface.copy(alpha = 0.55f),
                    elevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("harmony_filters_accordion")
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { harmonyAccordionExpanded = !harmonyAccordionExpanded }
                                .padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                                .testTag("harmony_filters_accordion_header")
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Harmony & Vibe Filters (${harmonyIndexed.size})",
                                    style = MaterialTheme.typography.subtitle2,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (seedValue.isNotBlank()) {
                                        if (harmonyAccordionExpanded) "Auto-filled from seed • tap to collapse"
                                        else "Auto-filled from seed • tap to customize"
                                    } else {
                                        "Mood, Camelot key, BPM & vibe sliders"
                                    },
                                    style = MaterialTheme.typography.caption,
                                    color = ext.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(CadenceSpacing.sm))
                            Icon(
                                imageVector = if (harmonyAccordionExpanded) AppIcons.ExpandLess else AppIcons.ExpandMore,
                                contentDescription = if (harmonyAccordionExpanded) "Collapse harmony filters" else "Expand harmony filters",
                                tint = MaterialTheme.colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        AnimatedVisibility(
                            visible = harmonyAccordionExpanded,
                            enter = fadeIn(tween(150)) + expandVertically(tween(180)),
                            exit = fadeOut(tween(120)) + shrinkVertically(tween(180))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(bg)
                                    .testTag("harmony_filters_accordion_content")
                            ) {
                                harmonyIndexed.forEach { (origIdx, cond) ->
                                    val suggestions = remember(cond.field, suggestionsProvider) {
                                        suggestionsProvider?.invoke(cond.field).orEmpty()
                                    }
                                    val indexedSuggestions = remember(cond.field, indexedSuggestionsProvider) {
                                        indexedSuggestionsProvider?.invoke(cond.field).orEmpty()
                                    }
                                    ConditionRowEditor(
                                        condition = cond,
                                        suggestions = suggestions,
                                        indexedSuggestions = indexedSuggestions,
                                        autoFocusOnMount = autoFocusEmptyField && origIdx == firstEmptyConditionIdx,
                                        allTracks = allTracks,
                                        currentTrackId = currentTrackId,
                                        playlists = playlists,
                                        playlistCoverMap = playlistCoverMap,
                                        onLoadPlaylistTracks = onLoadPlaylistTracks,
                                        onUpdate = { updated -> updateConditionAt(origIdx, updated) },
                                        onDelete = {
                                            val next = group.conditions.toMutableList()
                                            next.removeAt(origIdx)
                                            onChange(group.copy(conditions = next))
                                        }
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                }
                            }
                        }
                    }
                }
            }

            group.childGroups.forEachIndexed { gIdx, child ->
                RuleGroupEditorCard(
                    group = child,
                    depth = depth + 1,
                    onChange = { updatedChild ->
                        val nextGroups = group.childGroups.toMutableList()
                        nextGroups[gIdx] = updatedChild
                        onChange(group.copy(childGroups = nextGroups))
                    },
                    onRemoveGroup = {
                        val nextGroups = group.childGroups.toMutableList()
                        nextGroups.removeAt(gIdx)
                        onChange(group.copy(childGroups = nextGroups))
                    },
                    suggestionsProvider = suggestionsProvider,
                    indexedSuggestionsProvider = indexedSuggestionsProvider,
                    autoFocusEmptyField = autoFocusEmptyField && firstEmptyConditionIdx < 0 && gIdx == 0,
                    allTracks = allTracks,
                    currentTrackId = currentTrackId,
                    playlists = playlists,
                    playlistCoverMap = playlistCoverMap,
                    onLoadPlaylistTracks = onLoadPlaylistTracks
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = hPad, vertical = CadenceSpacing.sm)
            ) {
                OutlinedButton(
                    onClick = {
                        val nextCond = SmartCondition(
                            id = UUID.randomUUID().toString(),
                            field = SmartField.GENRE,
                            operator = SmartOperator.CONTAINS,
                            value = ""
                        )
                        onChange(group.copy(conditions = group.conditions + nextCond))
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    SingleLineButtonLabel("Rule", style = MaterialTheme.typography.button)
                }
                if (depth < 2) {
                    OutlinedButton(
                        onClick = {
                            val sub = SmartRuleGroup(
                                id = UUID.randomUUID().toString(),
                                combinator = if (group.combinator == SmartCombinator.ALL) SmartCombinator.ANY else SmartCombinator.ALL,
                                conditions = listOf(
                                    SmartCondition(
                                        id = UUID.randomUUID().toString(),
                                        field = SmartField.ARTIST,
                                        operator = SmartOperator.CONTAINS,
                                        value = ""
                                    )
                                )
                            )
                            onChange(group.copy(childGroups = group.childGroups + sub))
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        SingleLineButtonLabel("Subgroup", style = MaterialTheme.typography.button)
                    }
                }
            }
        }
    }
}

private data class NumericRangeSpec(
    val min: Float,
    val max: Float,
    val step: Int = 1,
    val unit: String = ""
)

private fun numericRangeSpecFor(field: SmartField): NumericRangeSpec? = when (field) {
    SmartField.BPM, SmartField.EFFECTIVE_BPM -> NumericRangeSpec(0f, 220f, 1, "BPM")
    SmartField.VIBE_ENERGY,
    SmartField.VIBE_VALENCE,
    SmartField.VIBE_GROOVE,
    SmartField.VIBE_ACOUSTICNESS,
    SmartField.VIBE_NOCTURNAL,
    SmartField.COMPLETION_PCT -> NumericRangeSpec(0f, 100f, 1, "%")
    SmartField.YEAR -> NumericRangeSpec(1950f, 2027f, 1, "")
    SmartField.DURATION_SEC -> NumericRangeSpec(0f, 900f, 5, "s")
    SmartField.BITRATE -> NumericRangeSpec(32f, 1411f, 16, "kbps")
    SmartField.PLAY_COUNT, SmartField.SKIP_COUNT -> NumericRangeSpec(0f, 100f, 1, "plays")
    SmartField.TOTAL_LISTEN_MIN -> NumericRangeSpec(0f, 300f, 1, "min")
    SmartField.DATE_ADDED_DAYS_AGO,
    SmartField.DATE_MODIFIED_DAYS_AGO,
    SmartField.LAST_PLAYED_DAYS_AGO -> NumericRangeSpec(0f, 365f, 1, "days")
    SmartField.FILE_SIZE_MB -> NumericRangeSpec(0f, 200f, 1, "MB")
    SmartField.TRACK_NUMBER, SmartField.DISC_NUMBER -> NumericRangeSpec(1f, 30f, 1, "")
    SmartField.BIT_DEPTH -> NumericRangeSpec(8f, 32f, 4, "bit")
    SmartField.CHANNELS -> NumericRangeSpec(1f, 8f, 1, "ch")
    SmartField.SAMPLE_RATE -> NumericRangeSpec(8000f, 192000f, 4000, "Hz")
    else -> null
}

private fun snapNumericValue(raw: Float, spec: NumericRangeSpec): Int {
    val clamped = raw.coerceIn(spec.min, spec.max)
    val base = spec.min.roundToInt()
    val step = spec.step.coerceAtLeast(1)
    val steps = ((clamped - spec.min) / step).roundToInt()
    return (base + steps * step).coerceIn(spec.min.roundToInt(), spec.max.roundToInt())
}

private fun defaultFieldConditionState(sf: SmartField): Triple<SmartOperator, String, String> = when (sf) {
    SmartField.HARMONIC_SEED -> Triple(SmartOperator.EQUALS, "", "")
    SmartField.PRIMARY_VIBE,
    SmartField.CAMELOT_KEY,
    SmartField.MUSICAL_KEY -> Triple(SmartOperator.IS_ANY_OF, "", "")
    SmartField.BPM, SmartField.EFFECTIVE_BPM -> Triple(SmartOperator.BETWEEN, "0", "220")
    SmartField.VIBE_ENERGY,
    SmartField.VIBE_VALENCE,
    SmartField.VIBE_GROOVE,
    SmartField.VIBE_ACOUSTICNESS,
    SmartField.VIBE_NOCTURNAL,
    SmartField.COMPLETION_PCT -> Triple(SmartOperator.BETWEEN, "0", "100")
    SmartField.YEAR -> Triple(SmartOperator.BETWEEN, "1970", "2026")
    SmartField.DURATION_SEC -> Triple(SmartOperator.BETWEEN, "0", "600")
    else -> when (sf.kind) {
        SmartFieldKind.TEXT -> Triple(SmartOperator.CONTAINS, "", "")
        SmartFieldKind.NUMBER -> Triple(SmartOperator.GREATER_THAN, "", "")
        SmartFieldKind.BOOL, SmartFieldKind.PRESENCE_BOOL -> Triple(SmartOperator.IS_TRUE, "", "")
    }
}

private fun keySelectionValue(
    anchorCamelotCode: String,
    includeNeighbors: Boolean,
    isCamelotField: Boolean
): String {
    val anchor = MusicalKeyInfo.parse(anchorCamelotCode) ?: return anchorCamelotCode
    if (!includeNeighbors) {
        return if (isCamelotField) anchor.camelotCode else anchor.standardLabel
    }
    val allCodes = (1..12).flatMap { n -> listOf("${n}A", "${n}B") }
    val compatible = allCodes.mapNotNull { MusicalKeyInfo.parse(it) }
        .filter { info -> MusicalKeyInfo.harmonicCompatibility(anchor, info) >= 25.0 }
        .sortedByDescending { info -> MusicalKeyInfo.harmonicCompatibility(anchor, info) }
    val ordered = (listOf(anchor) + compatible.filter { it.camelotCode != anchor.camelotCode })
        .distinctBy { it.camelotCode }
    return ordered.joinToString(", ") { info ->
        if (isCamelotField) info.camelotCode else info.standardLabel
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterialApi::class)
@Composable
internal fun ConditionRowEditor(
    condition: SmartCondition,
    suggestions: List<String> = emptyList(),
    indexedSuggestions: List<TextNormalizer.IndexedSuggestion> = emptyList(),
    autoFocusOnMount: Boolean = false,
    allTracks: List<TrackEntity> = emptyList(),
    currentTrackId: Long? = null,
    playlists: List<PlaylistWithCount> = emptyList(),
    playlistCoverMap: Map<Long, List<PlaylistCoverTuple>> = emptyMap(),
    onLoadPlaylistTracks: (suspend (Long) -> List<TrackEntity>)? = null,
    onUpdate: (SmartCondition) -> Unit,
    onDelete: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val density = LocalDensity.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    var fieldMenu by remember { mutableStateOf(false) }
    var opMenu by remember { mutableStateOf(false) }
    val valueFocusRequester = remember { FocusRequester() }
    var valueFocused by remember { mutableStateOf(false) }
    var dismissedSuggestionForValue by remember { mutableStateOf<String?>(null) }
    var valueFieldWidthPx by remember { mutableIntStateOf(0) }
    var didAutoFocus by remember(condition.id) { mutableStateOf(false) }
    var showSeedPicker by rememberSaveable(condition.id) { mutableStateOf(false) }
    var includeHarmonicNeighbors by rememberSaveable(condition.id) { mutableStateOf(true) }
    var useManualNumericInput by rememberSaveable(condition.id, condition.field.name) { mutableStateOf(false) }

    val rangeSpec = remember(condition.field) { numericRangeSpecFor(condition.field) }

    val allowedOps = remember(condition.field) {
        when {
            condition.field == SmartField.HARMONIC_SEED -> listOf(
                SmartOperator.EQUALS,
                SmartOperator.IS_ANY_OF,
                SmartOperator.IS_EMPTY,
                SmartOperator.IS_NOT_EMPTY
            )
            condition.field.kind == SmartFieldKind.TEXT -> listOf(
                SmartOperator.CONTAINS, SmartOperator.NOT_CONTAINS,
                SmartOperator.EQUALS, SmartOperator.NOT_EQUALS,
                SmartOperator.STARTS_WITH, SmartOperator.ENDS_WITH,
                SmartOperator.IS_ANY_OF, SmartOperator.IS_NONE_OF,
                SmartOperator.IS_EMPTY, SmartOperator.IS_NOT_EMPTY
            )
            condition.field.kind == SmartFieldKind.NUMBER -> listOf(
                SmartOperator.BETWEEN,
                SmartOperator.GREATER_THAN, SmartOperator.GREATER_EQUAL,
                SmartOperator.LESS_THAN, SmartOperator.LESS_EQUAL,
                SmartOperator.EQUALS, SmartOperator.NOT_EQUALS,
                SmartOperator.IS_EMPTY, SmartOperator.IS_NOT_EMPTY
            )
            else -> listOf(
                SmartOperator.IS_TRUE, SmartOperator.IS_FALSE
            )
        }
    }

    fun operatorDisplayLabel(op: SmartOperator): String = when {
        condition.field == SmartField.HARMONIC_SEED && op == SmartOperator.EQUALS -> "matches close"
        condition.field == SmartField.HARMONIC_SEED && op == SmartOperator.IS_ANY_OF -> "matches broad"
        else -> op.label
    }

    val needsValue = condition.field.kind in setOf(SmartFieldKind.TEXT, SmartFieldKind.NUMBER) &&
        condition.operator !in setOf(SmartOperator.IS_EMPTY, SmartOperator.IS_NOT_EMPTY)

    LaunchedEffect(autoFocusOnMount, condition.id) {
        val usesCustomSelector = condition.field in setOf(
            SmartField.RATING,
            SmartField.HARMONIC_SEED,
            SmartField.PRIMARY_VIBE,
            SmartField.CAMELOT_KEY,
            SmartField.MUSICAL_KEY
        ) || (rangeSpec != null && !useManualNumericInput)
        if (autoFocusOnMount && !didAutoFocus && needsValue && condition.value.isBlank() && !usesCustomSelector) {
            didAutoFocus = true
            yield()
            runCatching { valueFocusRequester.requestFocus() }
        }
    }

    val isMultiCommaOp = condition.operator in setOf(SmartOperator.IS_ANY_OF, SmartOperator.IS_NONE_OF)
    val rankedSuggestions = rememberRankedAutocompleteMatches(
        rawQuery = condition.value,
        indexedSuggestions = indexedSuggestions,
        plainSuggestions = suggestions,
        limit = 3,
        multiTokenComma = isMultiCommaOp
    )
    val showSuggestionsMenu = valueFocused &&
        rankedSuggestions.isNotEmpty() &&
        dismissedSuggestionForValue != condition.value
    val valueFieldWidthDp = with(density) { valueFieldWidthPx.toDp() }

    if (showSeedPicker) {
        val playableSeeds = remember(allTracks) {
            allTracks.filter { !WhiteNoiseEngine.isWhiteNoiseTrack(it) }
        }
        val selectedSeedId = condition.value.trim().toLongOrNull()
        Dialog(
            onDismissRequest = { showSeedPicker = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            ConfigureFullScreenEdgeToEdgeDialogWindow(isDarkTheme = ext.isDark)
            CadenceLibraryPickerScreen(
                title = "Choose Harmonic Seed Track",
                subtitle = "Match Camelot key, tempo & 5D vibe against a track",
                allTracks = playableSeeds,
                playlists = playlists,
                playlistCoverMap = playlistCoverMap,
                onLoadPlaylistTracks = onLoadPlaylistTracks,
                multiSelect = false,
                initialSelectedTrackIds = listOfNotNull(selectedSeedId),
                screenTestTag = "harmony_seed_picker_screen",
                onSelectSingle = { chosen ->
                    onUpdate(condition.copy(value = chosen.id.toString()))
                    showSeedPicker = false
                },
                onDismiss = { showSeedPicker = false }
            )
        }
    }

    val hasHorizontalInteractiveControl = needsValue && (
        (!useManualNumericInput && (
            (condition.field == SmartField.RATING && condition.operator == SmartOperator.BETWEEN) ||
                rangeSpec != null
            )) ||
            condition.field in setOf(
                SmartField.PRIMARY_VIBE,
                SmartField.CAMELOT_KEY,
                SmartField.MUSICAL_KEY
            )
        )

    SwipeableRowContainer(
        enabled = gesturePrefs.swipeTrackRowActions && !hasHorizontalInteractiveControl,
        hapticEnabled = gesturePrefs.hapticFeedback,
        swipeLeftAction = RowSwipeAction(
            label = "Remove",
            icon = Icons.Default.Delete,
            tintColor = MaterialTheme.colors.onError,
            backgroundColor = MaterialTheme.colors.error,
            onTrigger = onDelete
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            color = ext.elevatedSurface,
            elevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = hPad, vertical = CadenceSpacing.sm)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { fieldMenu = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SingleLineButtonLabel(condition.field.label, style = MaterialTheme.typography.caption, modifier = Modifier.weight(1f))
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        DropdownMenu(expanded = fieldMenu, onDismissRequest = { fieldMenu = false }) {
                            SmartField.entries.forEach { sf ->
                                DropdownMenuItem(
                                    onClick = {
                                        val (defaultOp, defVal, defSecond) = defaultFieldConditionState(sf)
                                        onUpdate(condition.copy(field = sf, operator = defaultOp, value = defVal, secondValue = defSecond))
                                        fieldMenu = false
                                    }
                                ) {
                                    Text(sf.label)
                                }
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { opMenu = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SingleLineButtonLabel(operatorDisplayLabel(condition.operator), style = MaterialTheme.typography.caption, modifier = Modifier.weight(1f))
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        DropdownMenu(expanded = opMenu, onDismissRequest = { opMenu = false }) {
                            allowedOps.forEach { op ->
                                DropdownMenuItem(
                                    onClick = {
                                        var nextVal = condition.value
                                        var nextSecond = condition.secondValue
                                        if (op == SmartOperator.BETWEEN && rangeSpec != null) {
                                            if (nextVal.toFloatOrNull() == null) nextVal = rangeSpec.min.roundToInt().toString()
                                            if (nextSecond.toFloatOrNull() == null) nextSecond = rangeSpec.max.roundToInt().toString()
                                        }
                                        onUpdate(condition.copy(operator = op, value = nextVal, secondValue = nextSecond))
                                        opMenu = false
                                    }
                                ) {
                                    Text(operatorDisplayLabel(op))
                                }
                            }
                        }
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Rule", modifier = Modifier.size(18.dp))
                    }
                }

                if (condition.field.kind == SmartFieldKind.BOOL || condition.field.kind == SmartFieldKind.PRESENCE_BOOL) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                        CadenceFilterChip(
                            selected = condition.operator == SmartOperator.IS_TRUE,
                            onClick = { onUpdate(condition.copy(operator = SmartOperator.IS_TRUE)) },
                            label = "Yes"
                        )
                        CadenceFilterChip(
                            selected = condition.operator == SmartOperator.IS_FALSE,
                            onClick = { onUpdate(condition.copy(operator = SmartOperator.IS_FALSE)) },
                            label = "No"
                        )
                    }
                } else if (needsValue) {
                    when {
                        condition.field == SmartField.HARMONIC_SEED -> {
                            val seedId = condition.value.trim().toLongOrNull()
                            val seedTrack = remember(seedId, allTracks) {
                                if (seedId != null) allTracks.firstOrNull { it.id == seedId } else null
                            }
                            val seedProfile = remember(seedTrack) {
                                seedTrack?.let { VibeAnalyzer.analyze(it) }
                            }
                            val nowPlayingTrack = remember(currentTrackId, allTracks) {
                                if (currentTrackId != null) {
                                    allTracks.firstOrNull { it.id == currentTrackId && !WhiteNoiseEngine.isWhiteNoiseTrack(it) }
                                } else null
                            }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showSeedPicker = true }
                                        .padding(vertical = 6.dp)
                                        .testTag("smart_seed_track_card_${condition.id}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (seedTrack != null) {
                                        TrackArtwork(
                                            artworkUri = seedTrack.artworkUri,
                                            contentUri = seedTrack.contentUri,
                                            contentDescription = seedTrack.title,
                                            cornerRadius = 8.dp,
                                            modifier = Modifier.size(44.dp)
                                        )
                                    } else {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(ext.tonalSurface)
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.MusicNote,
                                                contentDescription = null,
                                                tint = MaterialTheme.colors.primary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (seedTrack != null) cleanUiTag(seedTrack.title) else "Select Seed Track",
                                            style = MaterialTheme.typography.subtitle2,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val subText = if (seedTrack != null && seedProfile != null) {
                                            buildString {
                                                append(cleanUiTag(seedTrack.artist))
                                                if (seedProfile.effectiveBpm > 0) append(" • ${seedProfile.effectiveBpm} BPM")
                                                seedProfile.keyInfo?.let { append(" • ${it.camelotCode}") }
                                            }
                                        } else {
                                            "Tap to match key, tempo & vibe from a song"
                                        }
                                        Text(
                                            text = subText,
                                            style = MaterialTheme.typography.caption.tabular(),
                                            color = ext.subtleText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    TextButton(
                                        onClick = { showSeedPicker = true },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        SingleLineButtonLabel(
                                            text = if (seedTrack == null) "CHOOSE" else "CHANGE",
                                            color = MaterialTheme.colors.primary
                                        )
                                    }
                                }
                                if (nowPlayingTrack != null || seedTrack != null) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (nowPlayingTrack != null) {
                                            CadenceFilterChip(
                                                selected = seedTrack?.id == nowPlayingTrack.id,
                                                onClick = { onUpdate(condition.copy(value = nowPlayingTrack.id.toString())) },
                                                label = "Use Playing",
                                                leadingIcon = AppIcons.MusicNote,
                                                modifier = Modifier.testTag("smart_seed_use_playing_${condition.id}")
                                            )
                                        }
                                        if (seedTrack != null) {
                                            CadenceFilterChip(
                                                selected = false,
                                                onClick = { onUpdate(condition.copy(value = "")) },
                                                label = "Clear",
                                                leadingIcon = Icons.Default.Close,
                                                modifier = Modifier.testTag("smart_seed_clear_${condition.id}")
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        condition.field == SmartField.PRIMARY_VIBE -> {
                            val selectedTokens = remember(condition.value) {
                                condition.value.split(",", ";").map { it.trim() }.filter { it.isNotBlank() }
                            }
                            val allowMulti = condition.operator in setOf(SmartOperator.IS_ANY_OF, SmartOperator.IS_NONE_OF)
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                            ) {
                                item(key = "vibe_all") {
                                    CadenceFilterChip(
                                        selected = selectedTokens.isEmpty(),
                                        onClick = { onUpdate(condition.copy(value = "")) },
                                        label = "All Vibes",
                                        modifier = Modifier.testTag("smart_vibe_all_${condition.id}")
                                    )
                                }
                                items(VibeCategory.entries, key = { it.name }) { cat ->
                                    val isSelected = selectedTokens.any { tok ->
                                        tok.equals(cat.shortLabel, ignoreCase = true) ||
                                            tok.equals(cat.label, ignoreCase = true) ||
                                            tok.equals(cat.name, ignoreCase = true)
                                    }
                                    CadenceFilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            val nextVal = if (allowMulti) {
                                                val updated = if (isSelected) {
                                                    selectedTokens.filterNot { tok ->
                                                        tok.equals(cat.shortLabel, ignoreCase = true) ||
                                                            tok.equals(cat.label, ignoreCase = true) ||
                                                            tok.equals(cat.name, ignoreCase = true)
                                                    }
                                                } else {
                                                    selectedTokens + cat.shortLabel
                                                }
                                                updated.distinct().joinToString(", ")
                                            } else {
                                                if (isSelected) "" else cat.shortLabel
                                            }
                                            onUpdate(condition.copy(value = nextVal))
                                        },
                                        label = cat.shortLabel,
                                        modifier = Modifier.testTag("smart_vibe_${cat.name.lowercase()}_${condition.id}")
                                    )
                                }
                            }
                        }

                        condition.field == SmartField.CAMELOT_KEY || condition.field == SmartField.MUSICAL_KEY -> {
                            val isCamelotField = condition.field == SmartField.CAMELOT_KEY
                            val isMultiKeyOp = condition.operator in setOf(SmartOperator.IS_ANY_OF, SmartOperator.IS_NONE_OF)
                            val parsedAnchorCodes = remember(condition.value) {
                                condition.value.split(",", ";")
                                    .mapNotNull { MusicalKeyInfo.parse(it.trim())?.camelotCode }
                                    .distinct()
                            }
                            val anchorCode = parsedAnchorCodes.firstOrNull()
                            val orderedKeys = remember(allTracks) {
                                val counts = mutableMapOf<String, Int>()
                                allTracks.forEach { t ->
                                    if (!WhiteNoiseEngine.isWhiteNoiseTrack(t)) {
                                        MusicalKeyInfo.parse(t.musicalKey)?.camelotCode?.let { code ->
                                            counts[code] = (counts[code] ?: 0) + 1
                                        }
                                    }
                                }
                                val all24 = (1..12).flatMap { n -> listOf("${n}A", "${n}B") }
                                all24.sortedWith(
                                    compareByDescending<String> { counts[it] ?: 0 }
                                        .thenBy { it.dropLast(1).toIntOrNull() ?: 99 }
                                        .thenBy { it.last() }
                                ).mapNotNull { MusicalKeyInfo.parse(it) }
                            }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                            ) {
                                if (isMultiKeyOp) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (anchorCode != null) {
                                                val activeCodes = parsedAnchorCodes.joinToString(", ")
                                                "Selected: $activeCodes"
                                            } else {
                                                "Tap a key on the Camelot wheel"
                                            },
                                            style = MaterialTheme.typography.caption,
                                            color = ext.subtleText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        CadenceFilterChip(
                                            selected = includeHarmonicNeighbors,
                                            onClick = {
                                                val nextCompat = !includeHarmonicNeighbors
                                                includeHarmonicNeighbors = nextCompat
                                                if (anchorCode != null) {
                                                    onUpdate(
                                                        condition.copy(
                                                            value = keySelectionValue(anchorCode, nextCompat, isCamelotField)
                                                        )
                                                    )
                                                }
                                            },
                                            label = "±Harmonic",
                                            leadingIcon = AppIcons.Key,
                                            modifier = Modifier.testTag("smart_key_harmonic_toggle_${condition.id}")
                                        )
                                    }
                                }
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    item(key = "key_any") {
                                        CadenceFilterChip(
                                            selected = anchorCode == null,
                                            onClick = { onUpdate(condition.copy(value = "")) },
                                            label = "Any Key",
                                            modifier = Modifier.testTag("smart_key_any_${condition.id}")
                                        )
                                    }
                                    items(orderedKeys, key = { it.camelotCode }) { info ->
                                        val isAnchor = anchorCode.equals(info.camelotCode, ignoreCase = true)
                                        val isIncludedCompat = !isAnchor && isMultiKeyOp &&
                                            parsedAnchorCodes.any { it.equals(info.camelotCode, ignoreCase = true) }
                                        val chipLabel = if (isCamelotField) {
                                            "${info.camelotCode} • ${info.standardLabel}"
                                        } else {
                                            "${info.standardLabel} • ${info.camelotCode}"
                                        }
                                        CadenceFilterChip(
                                            selected = isAnchor || isIncludedCompat,
                                            onClick = {
                                                val nextVal = if (isAnchor) {
                                                    ""
                                                } else {
                                                    keySelectionValue(
                                                        anchorCamelotCode = info.camelotCode,
                                                        includeNeighbors = isMultiKeyOp && includeHarmonicNeighbors,
                                                        isCamelotField = isCamelotField
                                                    )
                                                }
                                                onUpdate(condition.copy(value = nextVal))
                                            },
                                            label = chipLabel,
                                            modifier = Modifier.testTag("smart_key_${info.camelotCode}_${condition.id}")
                                        )
                                    }
                                }
                            }
                        }

                        condition.field == SmartField.RATING && condition.operator != SmartOperator.BETWEEN -> {
                            val curStar = condition.value.toIntOrNull() ?: 0
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                                Text("Stars:", style = MaterialTheme.typography.caption, color = ext.subtleText)
                                Spacer(Modifier.width(6.dp))
                                for (s in 1..5) {
                                    IconButton(onClick = { onUpdate(condition.copy(value = s.toString())) }, modifier = Modifier.size(34.dp)) {
                                        Icon(
                                            imageVector = if (s <= curStar) Icons.Default.Star else AppIcons.StarBorder,
                                            contentDescription = "$s stars",
                                            tint = if (s <= curStar) MaterialTheme.colors.primary else ext.subtleText,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        condition.field == SmartField.RATING && condition.operator == SmartOperator.BETWEEN -> {
                            val minStar = (condition.value.toFloatOrNull() ?: 1f).coerceIn(1f, 5f)
                            val maxStar = (condition.secondValue.toFloatOrNull() ?: 5f).coerceIn(minStar, 5f)
                            var starRange by remember(condition.id, minStar, maxStar) { mutableStateOf(minStar..maxStar) }
                            Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Rating Range", style = MaterialTheme.typography.caption, color = ext.subtleText)
                                    Surface(
                                        color = ext.primaryContainer,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = "${starRange.start.roundToInt()}★ – ${starRange.endInclusive.roundToInt()}★",
                                            style = MaterialTheme.typography.caption.tabular(),
                                            color = ext.onPrimaryContainer,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                RangeSlider(
                                    value = starRange,
                                    onValueChange = { next ->
                                        val lo = next.start.roundToInt().coerceIn(1, 5).toFloat()
                                        val hi = next.endInclusive.roundToInt().coerceIn(lo.toInt(), 5).toFloat()
                                        starRange = lo..hi
                                    },
                                    onValueChangeFinished = {
                                        onUpdate(
                                            condition.copy(
                                                value = starRange.start.roundToInt().toString(),
                                                secondValue = starRange.endInclusive.roundToInt().toString()
                                            )
                                        )
                                    },
                                    valueRange = 1f..5f,
                                    steps = 3,
                                    modifier = Modifier.fillMaxWidth().testTag("smart_range_slider_${condition.id}")
                                )
                            }
                        }

                        rangeSpec != null && !useManualNumericInput -> {
                            val unitSuffix = if (rangeSpec.unit.isNotBlank()) " ${rangeSpec.unit}" else ""
                            if (condition.operator == SmartOperator.BETWEEN) {
                                val parsedMin = (condition.value.toFloatOrNull() ?: rangeSpec.min).coerceIn(rangeSpec.min, rangeSpec.max)
                                val parsedMax = (condition.secondValue.toFloatOrNull() ?: rangeSpec.max).coerceIn(parsedMin, rangeSpec.max)
                                var sliderRange by remember(condition.id, condition.field, condition.operator, parsedMin, parsedMax) {
                                    mutableStateOf(parsedMin..parsedMax)
                                }
                                val displayLo = snapNumericValue(sliderRange.start, rangeSpec)
                                val displayHi = snapNumericValue(sliderRange.endInclusive, rangeSpec).coerceAtLeast(displayLo)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                        .cadenceSliderDoubleTapReset(
                                            enabled = gesturePrefs.doubleTapSliderReset,
                                            hapticEnabled = gesturePrefs.hapticFeedback
                                        ) {
                                            sliderRange = rangeSpec.min..rangeSpec.max
                                            onUpdate(
                                                condition.copy(
                                                    value = rangeSpec.min.roundToInt().toString(),
                                                    secondValue = rangeSpec.max.roundToInt().toString()
                                                )
                                            )
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Drag range handles",
                                            style = MaterialTheme.typography.caption,
                                            color = ext.subtleText
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                color = ext.primaryContainer,
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier.clickable { useManualNumericInput = true }
                                            ) {
                                                Text(
                                                    text = "$displayLo – $displayHi$unitSuffix",
                                                    style = MaterialTheme.typography.caption.tabular(),
                                                    color = ext.onPrimaryContainer,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                    RangeSlider(
                                        value = sliderRange,
                                        onValueChange = { next ->
                                            val lo = snapNumericValue(next.start, rangeSpec).toFloat()
                                            val hi = snapNumericValue(next.endInclusive, rangeSpec).toFloat().coerceAtLeast(lo)
                                            sliderRange = lo..hi
                                        },
                                        onValueChangeFinished = {
                                            val lo = snapNumericValue(sliderRange.start, rangeSpec)
                                            val hi = snapNumericValue(sliderRange.endInclusive, rangeSpec).coerceAtLeast(lo)
                                            onUpdate(condition.copy(value = lo.toString(), secondValue = hi.toString()))
                                        },
                                        valueRange = rangeSpec.min..rangeSpec.max,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("smart_range_slider_${condition.id}")
                                    )
                                }
                            } else {
                                val fallbackVal = (rangeSpec.min + rangeSpec.max) / 2f
                                val parsedVal = (condition.value.toFloatOrNull() ?: fallbackVal).coerceIn(rangeSpec.min, rangeSpec.max)
                                var singleSlider by remember(condition.id, condition.field, condition.operator, parsedVal) {
                                    mutableFloatStateOf(parsedVal)
                                }
                                val displayVal = snapNumericValue(singleSlider, rangeSpec)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Drag to set ${condition.field.label}",
                                            style = MaterialTheme.typography.caption,
                                            color = ext.subtleText
                                        )
                                        Surface(
                                            color = ext.primaryContainer,
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier.clickable { useManualNumericInput = true }
                                        ) {
                                            Text(
                                                text = "$displayVal$unitSuffix",
                                                style = MaterialTheme.typography.caption.tabular(),
                                                color = ext.onPrimaryContainer,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Slider(
                                        value = singleSlider,
                                        onValueChange = { singleSlider = it },
                                        onValueChangeFinished = {
                                            val snapped = snapNumericValue(singleSlider, rangeSpec)
                                            singleSlider = snapped.toFloat()
                                            onUpdate(condition.copy(value = snapped.toString()))
                                        },
                                        valueRange = rangeSpec.min..rangeSpec.max,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("smart_slider_${condition.id}")
                                    )
                                }
                            }
                        }

                        else -> {
                            val kb = when {
                                condition.field.kind != SmartFieldKind.NUMBER -> KeyboardType.Text
                                condition.field in setOf(
                                    SmartField.DURATION_SEC,
                                    SmartField.FILE_SIZE_MB,
                                    SmartField.COMPLETION_PCT,
                                    SmartField.TOTAL_LISTEN_MIN,
                                    SmartField.DATE_ADDED_DAYS_AGO,
                                    SmartField.DATE_MODIFIED_DAYS_AGO,
                                    SmartField.LAST_PLAYED_DAYS_AGO
                                ) -> KeyboardType.Decimal
                                else -> KeyboardType.Number
                            }
                            val hintText = if (condition.operator in setOf(SmartOperator.IS_ANY_OF, SmartOperator.IS_NONE_OF)) {
                                when (condition.field) {
                                    SmartField.FORMAT, SmartField.CODEC -> "e.g. FLAC, WAV, ALAC"
                                    SmartField.GENRE -> "e.g. Rock, Jazz, Electronic"
                                    SmartField.LANGUAGE -> "e.g. English, Japanese"
                                    else -> "Comma-separated values (a, b, c)"
                                }
                            } else {
                                when (condition.field) {
                                    SmartField.FILE_SIZE_MB -> "e.g. 20 (MB)"
                                    SmartField.SAMPLE_RATE -> "e.g. 96000 (Hz)"
                                    SmartField.BIT_DEPTH -> "e.g. 24 (bit)"
                                    SmartField.CHANNELS -> "e.g. 2 (stereo)"
                                    SmartField.TRACK_NUMBER, SmartField.DISC_NUMBER -> "e.g. 1"
                                    SmartField.YEAR -> "e.g. 2020"
                                    SmartField.BPM, SmartField.EFFECTIVE_BPM -> "e.g. 120 (BPM)"
                                    SmartField.VIBE_ENERGY,
                                    SmartField.VIBE_VALENCE,
                                    SmartField.VIBE_GROOVE,
                                    SmartField.VIBE_ACOUSTICNESS,
                                    SmartField.VIBE_NOCTURNAL -> "e.g. 70 (0-100%)"
                                    SmartField.BITRATE -> "e.g. 320 (kbps)"
                                    SmartField.DURATION_SEC -> "e.g. 180 (sec)"
                                    SmartField.TOTAL_LISTEN_MIN -> "e.g. 30 (min)"
                                    SmartField.DATE_ADDED_DAYS_AGO,
                                    SmartField.DATE_MODIFIED_DAYS_AGO,
                                    SmartField.LAST_PLAYED_DAYS_AGO -> "e.g. 30 (days)"
                                    SmartField.LANGUAGE -> "e.g. English"
                                    SmartField.ISRC -> "e.g. USRC1..."
                                    SmartField.CUSTOM_TAGS -> "e.g. Workout, Late Night"
                                    SmartField.FILE_NAME -> "e.g. remix.flac"
                                    SmartField.FOLDER_NAME -> "e.g. Hi-Res"
                                    SmartField.CODEC -> "e.g. flac, aac, opus"
                                    else -> null
                                }
                            }
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .onGloballyPositioned { coords ->
                                                if (coords.size.width > 0 && coords.size.width != valueFieldWidthPx) {
                                                    valueFieldWidthPx = coords.size.width
                                                }
                                            }
                                    ) {
                                        OutlinedTextField(
                                            value = condition.value,
                                            onValueChange = {
                                                dismissedSuggestionForValue = null
                                                onUpdate(condition.copy(value = it))
                                            },
                                            label = { Text(if (condition.operator == SmartOperator.BETWEEN) "Min" else "Value") },
                                            placeholder = hintText?.let { { Text(it) } },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = kb),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .focusRequester(valueFocusRequester)
                                                .onFocusChanged { fs ->
                                                    valueFocused = fs.isFocused
                                                    if (!fs.isFocused) dismissedSuggestionForValue = null
                                                }
                                                .testTag("smart_condition_value_${condition.id}")
                                        )
                                        CadenceAutocompleteDropdown(
                                            expanded = showSuggestionsMenu,
                                            matches = rankedSuggestions,
                                            anchorWidthDp = valueFieldWidthDp,
                                            onSelect = { suggestion ->
                                                val nextValue = applyAutocompleteSelection(
                                                    currentValue = condition.value,
                                                    selectedValue = suggestion,
                                                    multiTokenComma = isMultiCommaOp
                                                )
                                                dismissedSuggestionForValue = nextValue
                                                onUpdate(condition.copy(value = nextValue))
                                            },
                                            onDismiss = { dismissedSuggestionForValue = condition.value },
                                            testTagPrefix = "smart_autocomplete_${condition.id}"
                                        )
                                    }
                                    if (condition.operator == SmartOperator.BETWEEN) {
                                        OutlinedTextField(
                                            value = condition.secondValue,
                                            onValueChange = { onUpdate(condition.copy(secondValue = it)) },
                                            label = { Text("Max") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = kb),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                if (rangeSpec != null) {
                                    TextButton(
                                        onClick = { useManualNumericInput = false },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                    ) {
                                        SingleLineButtonLabel("USE SLIDER", color = MaterialTheme.colors.primary)
                                    }
                                }
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = condition.exclude,
                        onCheckedChange = { onUpdate(condition.copy(exclude = it)) }
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Exclude match (NOT)", style = MaterialTheme.typography.caption, color = ext.subtleText)
                }
            }
        }
    }
}

internal fun summarizeRuleGroup(group: SmartRuleGroup): String {
    val joiner = if (group.combinator == SmartCombinator.ALL) " AND " else " OR "
    val condTexts = group.conditions.map { c ->
        val prefix = if (c.exclude) "NOT " else ""
        val valPart = when {
            c.field.kind in setOf(SmartFieldKind.BOOL, SmartFieldKind.PRESENCE_BOOL) -> ""
            c.operator in setOf(SmartOperator.IS_EMPTY, SmartOperator.IS_NOT_EMPTY) -> ""
            c.field == SmartField.HARMONIC_SEED -> if (c.value.isBlank()) " Any" else " #${c.value}"
            c.operator == SmartOperator.BETWEEN -> " ${c.value}–${c.secondValue}"
            else -> " \"${c.value}\""
        }
        "$prefix${c.field.label} ${c.operator.label}$valPart"
    }
    val childTexts = group.childGroups.map { "(${summarizeRuleGroup(it)})" }
    return (condTexts + childTexts).filter { it.isNotBlank() }.joinToString(joiner)
}

private data class SmartQuickFilterPreset(
    val id: String,
    val label: String,
    val field: SmartField,
    val operator: SmartOperator,
    val value: String = ""
)

private val SMART_QUICK_FILTER_PRESETS = listOf(
    SmartQuickFilterPreset("fav", "Favorites", SmartField.FAVORITE, SmartOperator.IS_TRUE),
    SmartQuickFilterPreset("top_rated", "4★+ Rated", SmartField.RATING, SmartOperator.GREATER_EQUAL, "4"),
    SmartQuickFilterPreset("vibe_late_night", "Late Night Vibe", SmartField.PRIMARY_VIBE, SmartOperator.EQUALS, "Late Night"),
    SmartQuickFilterPreset("vibe_high_energy", "High Energy Vibe", SmartField.PRIMARY_VIBE, SmartOperator.EQUALS, "High Energy"),
    SmartQuickFilterPreset("vibe_feel_good", "Feel Good Vibe", SmartField.PRIMARY_VIBE, SmartOperator.EQUALS, "Feel Good"),
    SmartQuickFilterPreset("vibe_deep_focus", "Deep Focus Vibe", SmartField.PRIMARY_VIBE, SmartOperator.EQUALS, "Deep Focus"),
    SmartQuickFilterPreset("vibe_moody", "Moody Vibe", SmartField.PRIMARY_VIBE, SmartOperator.EQUALS, "Moody"),
    SmartQuickFilterPreset("vibe_groove_70", "Groove 70%+", SmartField.VIBE_GROOVE, SmartOperator.GREATER_EQUAL, "70"),
    SmartQuickFilterPreset("upbeat_120bpm", "120+ BPM", SmartField.EFFECTIVE_BPM, SmartOperator.GREATER_EQUAL, "120"),
    SmartQuickFilterPreset("lossless", "Lossless / Hi-Res", SmartField.IS_LOSSLESS, SmartOperator.IS_TRUE),
    SmartQuickFilterPreset("has_lyrics", "Has Lyrics", SmartField.LYRICS, SmartOperator.IS_TRUE),
    SmartQuickFilterPreset("no_lyrics", "No Lyrics", SmartField.LYRICS, SmartOperator.IS_FALSE),
    SmartQuickFilterPreset("no_art", "No Artwork", SmartField.ARTWORK, SmartOperator.IS_FALSE),
    SmartQuickFilterPreset("unheard", "Unheard", SmartField.PLAY_COUNT, SmartOperator.EQUALS, "0"),
    SmartQuickFilterPreset("recent_30d", "Added < 30d", SmartField.DATE_ADDED_DAYS_AGO, SmartOperator.LESS_EQUAL, "30"),
    SmartQuickFilterPreset("in_progress", "In Progress", SmartField.IN_PROGRESS, SmartOperator.IS_TRUE),
    SmartQuickFilterPreset("hi_bitrate", "320+ kbps", SmartField.BITRATE, SmartOperator.GREATER_EQUAL, "320"),
    SmartQuickFilterPreset("long_5m", "Long 5m+", SmartField.DURATION_SEC, SmartOperator.GREATER_EQUAL, "300"),
    SmartQuickFilterPreset("replaygain", "ReplayGain", SmartField.HAS_REPLAY_GAIN, SmartOperator.IS_TRUE),
    SmartQuickFilterPreset("custom_tags", "Has Custom Tags", SmartField.CUSTOM_TAGS, SmartOperator.IS_NOT_EMPTY)
)

@Composable
internal fun SmartSearchQuickFilterStrip(
    definition: SmartPlaylistDefinition,
    onDefinitionChange: (SmartPlaylistDefinition) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg

    Surface(color = MaterialTheme.colors.surface, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "QUICK FILTERS",
                style = MaterialTheme.typography.overline,
                color = MaterialTheme.colors.primary,
                modifier = Modifier.padding(start = hPad, end = hPad, top = CadenceSpacing.sm, bottom = 4.dp)
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = hPad, end = hPad, bottom = CadenceSpacing.sm)
            ) {
                SMART_QUICK_FILTER_PRESETS.forEach { preset ->
                    val isActive = definition.rootGroup.conditions.any { cond ->
                        !cond.exclude &&
                            cond.field == preset.field &&
                            cond.operator == preset.operator &&
                            cond.value == preset.value &&
                            cond.secondValue.isBlank()
                    }
                    CadenceFilterChip(
                        selected = isActive,
                        onClick = {
                            val currentConds = definition.rootGroup.conditions
                            val nextConds = if (isActive) {
                                currentConds.filterNot { cond ->
                                    !cond.exclude &&
                                        cond.field == preset.field &&
                                        cond.operator == preset.operator &&
                                        cond.value == preset.value &&
                                        cond.secondValue.isBlank()
                                }
                            } else {
                                val newCondition = SmartCondition(
                                    id = UUID.randomUUID().toString(),
                                    field = preset.field,
                                    operator = preset.operator,
                                    value = preset.value
                                )
                                val singleBlankPlaceholder = currentConds.size == 1 &&
                                    currentConds.first().let { c ->
                                        !c.exclude &&
                                            c.value.isBlank() &&
                                            c.secondValue.isBlank() &&
                                            c.field.kind in setOf(SmartFieldKind.TEXT, SmartFieldKind.NUMBER) &&
                                            c.operator !in setOf(SmartOperator.IS_EMPTY, SmartOperator.IS_NOT_EMPTY)
                                    }
                                if (singleBlankPlaceholder) {
                                    listOf(newCondition)
                                } else {
                                    currentConds + newCondition
                                }
                            }
                            onDefinitionChange(
                                definition.copy(rootGroup = definition.rootGroup.copy(conditions = nextConds))
                            )
                        },
                        label = preset.label,
                        modifier = Modifier.testTag("smart_quick_filter_${preset.id}")
                    )
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
        }
    }
}

