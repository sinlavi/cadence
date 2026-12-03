package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.OutlinedTextField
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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.minimumInteractiveComponentSize
import com.example.ui.icons.AppIcons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.CollectionSortOption
import com.example.core.model.HomeShortcutItem
import com.example.core.model.PlayShuffleFabAction
import com.example.core.model.PlayShuffleFabPage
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
import com.example.data.db.PlaylistWithCount
import com.example.data.db.SmartPlaylistEntity
import com.example.data.db.TrackEntity
import com.example.data.smart.SmartPlaylistEvaluator
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceAnimatedTabIndicator
import com.example.ui.components.CadenceButtonDefaults
import com.example.ui.components.CadenceFilterChip
import com.example.ui.components.CadenceInlineSearchBar
import com.example.ui.components.CollectionBatchActionBar
import com.example.ui.components.CollectionListRow
import com.example.ui.components.ConfigureFullScreenEdgeToEdgeDialogWindow
import com.example.ui.components.CreatePlaylistDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LocalGesturePrefs
import com.example.ui.components.PlayShuffleEditableFab
import com.example.ui.components.rememberFullScreenDialogSystemInsets
import com.example.ui.components.PlaylistCardGridItem
import com.example.ui.components.PlaylistCollageArtwork
import com.example.ui.components.RowSwipeAction
import com.example.ui.components.ScreenFooterShortcutsSection
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.SwipeableRowContainer
import com.example.ui.components.TrackArtwork
import com.example.ui.components.cadenceDoubleTapHeaderToTop
import com.example.ui.components.cadenceHoldToInspect
import com.example.ui.components.cadencePressScale
import com.example.ui.components.cadenceSliderDoubleTapReset
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

@Composable
fun PlaylistsLibraryPane(
    viewModel: MainViewModel,
    externalQuery: String? = null,
    hasOverlaySearchFab: Boolean = false,
    onPlayFabVisibleChange: (Boolean) -> Unit = {},
    onOpenPlaylist: (Long) -> Unit,
    onOpenSmartPlaylist: (Long) -> Unit,
    onPlaylistMore: (PlaylistWithCount) -> Unit,
    onSmartPlaylistMore: (SmartPlaylistEntity) -> Unit,
    onOpenShortcut: ((HomeShortcutItem) -> Unit)? = null
) {
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val playlistCoverMap by viewModel.playlistCoverMap.collectAsStateWithLifecycle()
    val smartPlaylists by viewModel.smartPlaylists.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var internalSearch by rememberSaveable(selectedTab) { mutableStateOf("") }
    val activeQuery = externalQuery ?: internalSearch

    val sortOption = settings.playlistsSortOption
    val playlistsGridMode = settings.playlistsGridMode
    var sortMenuOpen by remember { mutableStateOf(false) }

    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var showMergeDialog by remember { mutableStateOf(false) }
    var showDeleteBatchConfirm by remember { mutableStateOf(false) }
    var creatingSmartPlaylist by remember { mutableStateOf(false) }
    var selectedPlaylistIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    val indexedPlaylists = remember(playlists) {
        playlists.map { it to TextNormalizer.normalizeForSearch("${it.name} ${it.description}") }
    }
    val indexedSmartPlaylists = remember(smartPlaylists) {
        smartPlaylists.map { it to TextNormalizer.normalizeForSearch("${it.name} ${it.description}") }
    }
    val normSearch = remember(activeQuery) { TextNormalizer.normalizeForSearch(activeQuery.trim()) }
    val filteredPlaylists = remember(indexedPlaylists, normSearch, sortOption) {
        val base = if (normSearch.isBlank()) playlists else indexedPlaylists.filter { it.second.contains(normSearch) }.map { it.first }
        when (sortOption) {
            CollectionSortOption.NAME_ASC -> base.sortedBy { it.name.lowercase() }
            CollectionSortOption.NAME_DESC -> base.sortedByDescending { it.name.lowercase() }
            CollectionSortOption.TRACK_COUNT_DESC -> base.sortedWith(compareByDescending<PlaylistWithCount> { it.trackCount }.thenBy { it.name.lowercase() })
            CollectionSortOption.DURATION_DESC -> base.sortedWith(compareByDescending<PlaylistWithCount> { it.totalDurationMs }.thenBy { it.name.lowercase() })
            CollectionSortOption.YEAR_DESC -> base.sortedWith(compareByDescending<PlaylistWithCount> { it.updatedAt }.thenBy { it.name.lowercase() })
        }
    }
    val filteredSmartPlaylists = remember(indexedSmartPlaylists, normSearch, sortOption) {
        val base = if (normSearch.isBlank()) smartPlaylists else indexedSmartPlaylists.filter { it.second.contains(normSearch) }.map { it.first }
        when (sortOption) {
            CollectionSortOption.NAME_DESC -> base.sortedByDescending { it.name.lowercase() }
            CollectionSortOption.YEAR_DESC -> base.sortedWith(compareByDescending<SmartPlaylistEntity> { it.createdAt }.thenBy { it.name.lowercase() })
            else -> base.sortedBy { it.name.lowercase() }
        }
    }

    BackHandler(enabled = selectedPlaylistIds.isNotEmpty()) {
        selectedPlaylistIds = emptySet()
    }

    val m3uImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val baseName = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')?.ifBlank { "Imported M3U" }
                    ?: "Imported M3U"
                viewModel.container.backupManager.importM3uPlaylist(baseName, uri)
                    .onSuccess { (matched, missing) ->
                        viewModel.showMessage("Imported \"$baseName\": $matched matched, $missing missing.")
                    }
                    .onFailure {
                        viewModel.showMessage("M3U import failed: ${it.localizedMessage}")
                    }
            }
        }
    }

    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val queueItems by viewModel.queueItems.collectAsStateWithLifecycle()
    val queueTracks = remember(queueItems, allTracks) {
        val byId = allTracks.associateBy { it.id }
        queueItems.mapNotNull { byId[it.trackId] }
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            allTracks = allTracks,
            queueTracks = queueTracks,
            existingPlaylistNames = playlists.map { it.name }.toSet(),
            onCreate = { name, desc, initialIds ->
                viewModel.createPlaylist(
                    name = name,
                    description = desc,
                    initialTrackIds = initialIds,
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

    if (showMergeDialog && playlists.size >= 2) {
        var sourceId by remember { mutableStateOf(playlists[0].id) }
        var targetId by remember { mutableStateOf(playlists[1].id) }
        AlertDialog(
            onDismissRequest = { showMergeDialog = false },
            title = { Text("Merge Playlists") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("Source (copy tracks from):", style = MaterialTheme.typography.subtitle2)
                    playlists.forEach { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { sourceId = pl.id }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (sourceId == pl.id) "● ${pl.name}" else "○ ${pl.name}",
                                color = if (sourceId == pl.id) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface
                            )
                        }
                    }
                    Divider(modifier = Modifier.padding(vertical = 8.dp), color = ext.dividerColor)
                    Text("Target (append into):", style = MaterialTheme.typography.subtitle2)
                    playlists.forEach { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { targetId = pl.id }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (targetId == pl.id) "● ${pl.name}" else "○ ${pl.name}",
                                color = if (targetId == pl.id) MaterialTheme.colors.secondary else MaterialTheme.colors.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.mergePlaylists(sourceId, targetId)
                        showMergeDialog = false
                    },
                    enabled = sourceId != targetId
                ) { SingleLineButtonLabel("MERGE") }
            },
            dismissButton = {
                TextButton(onClick = { showMergeDialog = false }) { SingleLineButtonLabel("CANCEL") }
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("playlists_screen")
    ) {
        if (selectedPlaylistIds.isNotEmpty()) {
            CollectionBatchActionBar(
                selectedCount = selectedPlaylistIds.size,
                onCancel = { selectedPlaylistIds = emptySet() },
                onSelectAll = { selectedPlaylistIds = filteredPlaylists.map { it.id }.toSet() },
                onPlayNext = {
                    scope.launch {
                        val tracks = withContext(Dispatchers.IO) {
                            selectedPlaylistIds.flatMap { id ->
                                viewModel.container.database.playlistDao().getPlaylistTracksOnce(id)
                            }.distinctBy { it.id }
                        }
                        if (tracks.isNotEmpty()) {
                            viewModel.container.playerConnection.addPlayNext(tracks)
                            viewModel.showMessage("Queued ${tracks.size} track(s) next.")
                        }
                        selectedPlaylistIds = emptySet()
                    }
                },
                onAddToQueue = {
                    scope.launch {
                        val tracks = withContext(Dispatchers.IO) {
                            selectedPlaylistIds.flatMap { id ->
                                viewModel.container.database.playlistDao().getPlaylistTracksOnce(id)
                            }.distinctBy { it.id }
                        }
                        if (tracks.isNotEmpty()) {
                            viewModel.container.playerConnection.addToEnd(tracks)
                            viewModel.showMessage("Added ${tracks.size} track(s) to queue.")
                        }
                        selectedPlaylistIds = emptySet()
                    }
                },
                onDelete = { showDeleteBatchConfirm = true }
            )
        }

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

        val showPlaylistsFab = selectedPlaylistIds.isEmpty() &&
            settings.playlistPlayFabAction != PlayShuffleFabAction.HIDDEN &&
            ((selectedTab == 0 && filteredPlaylists.isNotEmpty()) || (selectedTab == 1 && filteredSmartPlaylists.isNotEmpty()))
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
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(155, easing = FastOutSlowInEasing)) { w -> dir * (w / 6) } +
                        fadeIn(tween(140, easing = FastOutSlowInEasing)))
                        .togetherWith(
                            slideOutHorizontally(tween(140, easing = FastOutSlowInEasing)) { w -> -dir * (w / 8) } +
                                fadeOut(tween(120, easing = FastOutSlowInEasing))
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
                    .background(ext.elevatedSurface)
                    .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
            ) {
                Button(
                    onClick = { showCreatePlaylistDialog = true },
                    contentPadding = CadenceButtonDefaults.CompactContentPadding,
                    modifier = Modifier.weight(1f).heightIn(min = CadenceButtonDefaults.MinVisualHeight).testTag("create_playlist_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    SingleLineButtonLabel("NEW PLAYLIST")
                }
                OutlinedButton(
                    onClick = {
                        m3uImportLauncher.launch(arrayOf("audio/x-mpegurl", "application/vnd.apple.mpegurl", "text/plain", "*/*"))
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                    modifier = Modifier.weight(1f).heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                ) {
                    Icon(AppIcons.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    SingleLineButtonLabel(if (isCompact) "IMPORT" else "IMPORT M3U")
                }
                if (playlists.size >= 2) {
                    OutlinedButton(
                        onClick = {
                            if (selectedPlaylistIds.size == 2) {
                                val pair = selectedPlaylistIds.toList()
                                viewModel.mergePlaylists(pair[0], pair[1])
                                selectedPlaylistIds = emptySet()
                            } else {
                                showMergeDialog = true
                            }
                        },
                        contentPadding = CadenceButtonDefaults.CompactContentPadding,
                        modifier = Modifier.heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                    ) {
                        Icon(AppIcons.MergeType, contentDescription = "Merge Playlists", modifier = Modifier.size(18.dp))
                    }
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
                    text = "${filteredPlaylists.size} playlists",
                    style = MaterialTheme.typography.caption.tabular(),
                    color = ext.subtleText,
                    modifier = Modifier.weight(1f)
                )
                Box {
                    IconButton(onClick = { sortMenuOpen = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(AppIcons.Sort, contentDescription = "Sort Playlists")
                    }
                    DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                        CollectionSortOption.entries.forEach { opt ->
                            val label = if (opt == CollectionSortOption.YEAR_DESC) "Recently Updated" else opt.label
                            DropdownMenuItem(onClick = {
                                sortMenuOpen = false
                                viewModel.updateSettings { it.copy(playlistsSortOption = opt) }
                            }) {
                                Text(
                                    text = label,
                                    fontWeight = if (sortOption == opt) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (sortOption == opt) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface
                                )
                            }
                        }
                    }
                }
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

            if (filteredPlaylists.isEmpty()) {
                EmptyStateView(
                    title = if (activeQuery.isNotBlank()) "No Matching Playlists" else "No Playlists Yet",
                    subtitle = if (activeQuery.isNotBlank()) "Try another search keyword." else "Create a custom playlist or import an existing .m3u / .m3u8 file.",
                    actionLabel = if (activeQuery.isNotBlank()) null else "Create Playlist",
                    onAction = if (activeQuery.isNotBlank()) null else { { showCreatePlaylistDialog = true } },
                    icon = AppIcons.PlaylistPlay,
                    scrollable = true,
                    minHeight = 220.dp,
                    modifier = Modifier.weight(1f).fillMaxWidth()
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
                            modifier = Modifier.testTag("playlist_card_${pl.id}")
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
                            onSwipePlayNext = {
                                scope.launch {
                                    val tracks = withContext(Dispatchers.IO) {
                                        viewModel.container.database.playlistDao().getPlaylistTracksOnce(pl.id)
                                    }
                                    if (tracks.isNotEmpty()) {
                                        viewModel.container.playerConnection.addPlayNext(tracks)
                                        viewModel.showMessage("Queued \"${pl.name}\" next.")
                                    }
                                }
                            },
                            onSwipeAddToQueue = {
                                scope.launch {
                                    val tracks = withContext(Dispatchers.IO) {
                                        viewModel.container.database.playlistDao().getPlaylistTracksOnce(pl.id)
                                    }
                                    if (tracks.isNotEmpty()) {
                                        viewModel.container.playerConnection.addToEnd(tracks)
                                        viewModel.showMessage("Added \"${pl.name}\" to queue.")
                                    }
                                }
                            },
                            modifier = Modifier.testTag("playlist_card_${pl.id}")
                        )
                    }
                    if (onOpenShortcut != null) {
                        item(key = "pl_list_shortcuts") {
                            ScreenFooterShortcutsSection(viewModel = viewModel, onOpenShortcut = onOpenShortcut, horizontalPadding = hPad)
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
                Box {
                    IconButton(onClick = { sortMenuOpen = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(AppIcons.Sort, contentDescription = "Sort Smart Rules")
                    }
                    DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                        listOf(
                            CollectionSortOption.NAME_ASC to "Name (A–Z)",
                            CollectionSortOption.NAME_DESC to "Name (Z–A)",
                            CollectionSortOption.YEAR_DESC to "Recently Updated"
                        ).forEach { (opt, label) ->
                            DropdownMenuItem(onClick = {
                                sortMenuOpen = false
                                viewModel.updateSettings { it.copy(playlistsSortOption = opt) }
                            }) {
                                Text(
                                    text = label,
                                    fontWeight = if (sortOption == opt) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (sortOption == opt) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface
                                )
                            }
                        }
                    }
                }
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
            if (filteredSmartPlaylists.isEmpty()) {
                EmptyStateView(
                    title = "No Smart Rules Match",
                    subtitle = "Clear your filter or create a new rule group.",
                    icon = AppIcons.AutoAwesome,
                    scrollable = true,
                    minHeight = 220.dp,
                    modifier = Modifier.weight(1f).fillMaxWidth()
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
                            modifier = Modifier.testTag("smart_playlist_card_${sp.id}")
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
                            modifier = Modifier.testTag("smart_playlist_card_${sp.id}")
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
        if (showPlaylistsFab) {
            PlayShuffleEditableFab(
                page = PlayShuffleFabPage.PLAYLIST,
                action = settings.playlistPlayFabAction,
                onExecuteAction = { act ->
                    scope.launch {
                        val tracks = withContext(Dispatchers.IO) {
                            if (selectedTab == 0) {
                                filteredPlaylists.flatMap { pl ->
                                    viewModel.container.database.playlistDao().getPlaylistTracksOnce(pl.id)
                                }.distinctBy { it.id }
                            } else {
                                filteredSmartPlaylists.flatMap { sp ->
                                    viewModel.observeSmartPlaylistTracks(sp.id).first()
                                }.distinctBy { it.id }
                            }
                        }
                        viewModel.executePlayShuffleFabAction(
                            action = act,
                            tracks = tracks,
                            emptyMessage = "No tracks in playlists yet."
                        )
                    }
                },
                onChangeDefaultAction = { act ->
                    viewModel.updatePlayShuffleFabAction(PlayShuffleFabPage.PLAYLIST, act)
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            )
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
    onOpenShortcut: ((HomeShortcutItem) -> Unit)? = null
) {
    PlaylistsLibraryPane(
        viewModel = viewModel,
        externalQuery = null,
        onOpenPlaylist = onOpenPlaylist,
        onOpenSmartPlaylist = onOpenSmartPlaylist,
        onPlaylistMore = onPlaylistMore,
        onSmartPlaylistMore = onSmartPlaylistMore,
        onOpenShortcut = onOpenShortcut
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

    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var description by remember(initial) { mutableStateOf(initial?.description ?: "") }
    var definition by remember(initial) { mutableStateOf(defaultDefinition) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showPreviewTracks by remember { mutableStateOf(false) }

    val hasUnsavedChanges = remember(name, description, definition, initial, defaultDefinition) {
        name != (initial?.name ?: "") ||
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
            viewModel.container.database.trackDao()
                .queryTracksRaw(SmartPlaylistEvaluator.buildSmartPlaylistQuery(definition))
        }
    }

    val ruleSummaryText = remember(definition.rootGroup) {
        summarizeRuleGroup(definition.rootGroup)
    }

    fun buildEntity(asNew: Boolean): SmartPlaylistEntity {
        val baseName = name.trim().ifBlank { "Smart Mix" }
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
        val (statusTopInset, bottomInset) = rememberFullScreenDialogSystemInsets()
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
                .padding(top = statusTopInset)
                .testTag("smart_rule_editor_screen")
        ) {
            SmartRuleEditorContent(
                title = if (initial == null) "New Smart Playlist" else "Edit Smart Rules",
                navigationIconVector = Icons.Default.Close,
                navigationContentDescription = "Close Smart Rule Editor",
                onNavigateBack = { attemptDismiss() },
                onResetRules = {
                    name = initial?.name ?: ""
                    description = initial?.description ?: ""
                    definition = defaultDefinition
                },
                definition = definition,
                onDefinitionChange = { definition = it },
                matchedTracks = matchedTracks,
                ruleSummaryText = ruleSummaryText,
                showPreviewTracks = showPreviewTracks,
                onTogglePreviewTracks = { showPreviewTracks = !showPreviewTracks },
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
                                bottom = if (bottomInset > 0.dp) bottomInset + CadenceSpacing.sm else CadenceSpacing.md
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
                onRemoveGroup = null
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
    onRemoveGroup: (() -> Unit)?
) {
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val bg = if (depth == 0) MaterialTheme.colors.surface else ext.tonalSurface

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

            group.conditions.forEachIndexed { idx, cond ->
                ConditionRowEditor(
                    condition = cond,
                    onUpdate = { updated ->
                        val next = group.conditions.toMutableList()
                        next[idx] = updated
                        onChange(group.copy(conditions = next))
                    },
                    onDelete = {
                        val next = group.conditions.toMutableList()
                        next.removeAt(idx)
                        onChange(group.copy(conditions = next))
                    }
                )
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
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
                    }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ConditionRowEditor(
    condition: SmartCondition,
    onUpdate: (SmartCondition) -> Unit,
    onDelete: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    var fieldMenu by remember { mutableStateOf(false) }
    var opMenu by remember { mutableStateOf(false) }

    val allowedOps = remember(condition.field) {
        when (condition.field.kind) {
            SmartFieldKind.TEXT -> listOf(
                SmartOperator.CONTAINS, SmartOperator.NOT_CONTAINS,
                SmartOperator.EQUALS, SmartOperator.NOT_EQUALS,
                SmartOperator.STARTS_WITH, SmartOperator.ENDS_WITH,
                SmartOperator.IS_EMPTY, SmartOperator.IS_NOT_EMPTY
            )
            SmartFieldKind.NUMBER -> listOf(
                SmartOperator.GREATER_THAN, SmartOperator.GREATER_EQUAL,
                SmartOperator.LESS_THAN, SmartOperator.LESS_EQUAL,
                SmartOperator.EQUALS, SmartOperator.NOT_EQUALS,
                SmartOperator.BETWEEN, SmartOperator.IS_EMPTY, SmartOperator.IS_NOT_EMPTY
            )
            SmartFieldKind.BOOL, SmartFieldKind.PRESENCE_BOOL -> listOf(
                SmartOperator.IS_TRUE, SmartOperator.IS_FALSE
            )
        }
    }

    val needsValue = condition.field.kind in setOf(SmartFieldKind.TEXT, SmartFieldKind.NUMBER) &&
        condition.operator !in setOf(SmartOperator.IS_EMPTY, SmartOperator.IS_NOT_EMPTY)

    SwipeableRowContainer(
        enabled = gesturePrefs.swipeTrackRowActions,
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
                                val defaultOp = when (sf.kind) {
                                    SmartFieldKind.TEXT -> SmartOperator.CONTAINS
                                    SmartFieldKind.NUMBER -> SmartOperator.GREATER_THAN
                                    SmartFieldKind.BOOL, SmartFieldKind.PRESENCE_BOOL -> SmartOperator.IS_TRUE
                                }
                                onUpdate(condition.copy(field = sf, operator = defaultOp, value = "", secondValue = ""))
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
                    SingleLineButtonLabel(condition.operator.label, style = MaterialTheme.typography.caption, modifier = Modifier.weight(1f))
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                DropdownMenu(expanded = opMenu, onDismissRequest = { opMenu = false }) {
                    allowedOps.forEach { op ->
                        DropdownMenuItem(
                            onClick = {
                                onUpdate(condition.copy(operator = op))
                                opMenu = false
                            }
                        ) {
                            Text(op.label)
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
            when (condition.field) {
                SmartField.RATING -> {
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
                        if (condition.operator == SmartOperator.BETWEEN) {
                            Spacer(Modifier.width(8.dp))
                            OutlinedTextField(
                                value = condition.secondValue,
                                onValueChange = { onUpdate(condition.copy(secondValue = it.filter { c -> c.isDigit() })) },
                                label = { Text("Max") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.width(72.dp)
                            )
                        }
                    }
                }
                SmartField.USER_TAGS -> {
                    Column(modifier = Modifier.padding(top = 4.dp)) {
                        OutlinedTextField(
                            value = condition.value,
                            onValueChange = { onUpdate(condition.copy(value = it)) },
                            label = { Text("Tag name") },
                            placeholder = { Text("e.g. Workout") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            listOf("Workout", "Chill", "Focus", "Drive", "Late Night", "Study", "Live").forEach { tag ->
                                CadenceFilterChip(
                                    selected = condition.value.equals(tag, ignoreCase = true),
                                    onClick = { onUpdate(condition.copy(value = tag)) },
                                    label = tag
                                )
                            }
                        }
                    }
                }
                else -> {
                    val kb = if (condition.field.kind == SmartFieldKind.NUMBER) KeyboardType.Number else KeyboardType.Text
                    val hintText = when (condition.field) {
                        SmartField.FILE_SIZE_MB -> "e.g. 20 (MB)"
                        SmartField.SAMPLE_RATE -> "e.g. 96000 (Hz)"
                        SmartField.BIT_DEPTH -> "e.g. 24 (bit)"
                        SmartField.TRACK_NUMBER, SmartField.DISC_NUMBER -> "e.g. 1"
                        SmartField.YEAR -> "e.g. 2020"
                        SmartField.BITRATE -> "e.g. 320 (kbps)"
                        SmartField.DURATION_SEC -> "e.g. 180 (sec)"
                        else -> null
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                        OutlinedTextField(
                            value = condition.value,
                            onValueChange = { onUpdate(condition.copy(value = it)) },
                            label = { Text(if (condition.operator == SmartOperator.BETWEEN) "Min" else "Value") },
                            placeholder = hintText?.let { { Text(it) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = kb),
                            modifier = Modifier.weight(1f)
                        )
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
            c.operator == SmartOperator.BETWEEN -> " ${c.value}–${c.secondValue}"
            else -> " \"${c.value}\""
        }
        "$prefix${c.field.label} ${c.operator.label}$valPart"
    }
    val childTexts = group.childGroups.map { "(${summarizeRuleGroup(it)})" }
    return (condTexts + childTexts).filter { it.isNotBlank() }.joinToString(joiner)
}
