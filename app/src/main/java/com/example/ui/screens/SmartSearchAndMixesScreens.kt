package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import com.example.core.model.SmartCombinator
import com.example.core.model.SmartCondition
import com.example.core.model.SmartField
import com.example.core.model.SmartOperator
import com.example.core.model.SmartPlaylistDefinition
import com.example.core.model.SmartRuleGroup
import com.example.core.model.SmartSortSpec
import com.example.core.model.SortDirection
import com.example.core.model.SortField
import com.example.core.util.TextNormalizer
import com.example.data.db.TrackEntity
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceFilterChip
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LocalGesturePrefs
import com.example.ui.components.PlayShuffleEditableFab
import com.example.ui.components.PlaylistCollageArtwork
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.TrackArtwork
import com.example.ui.components.cadenceDoubleTapHeaderToTop
import com.example.ui.components.cadencePressScale
import com.example.ui.components.cadenceSpringBackFocusZoom
import com.example.ui.components.cleanUiTag
import com.example.ui.icons.AppIcons
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.cadenceButtonElevation
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.MainViewModel
import java.util.UUID

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AllMixesScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenMix: (GeneratedSmartMix) -> Unit
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val allMixes by viewModel.allHistoricalMixes.collectAsStateWithLifecycle()
    val liveMixes by viewModel.personalizedMixes.collectAsStateWithLifecycle()
    val mixCoverMap by viewModel.mixCoverMap.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val liveIds = remember(liveMixes) { liveMixes.map { it.id }.toSet() }
    val showMixesFab = allMixes.isNotEmpty() && settings.mixesPlayFabAction != PlayShuffleFabAction.HIDDEN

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
                enabled = gesturePrefs.doubleTapHeaderScrollTop && allMixes.isNotEmpty(),
                hapticEnabled = gesturePrefs.hapticFeedback
            ) {
                scope.launch { gridState.scrollToItem(0) }
            },
            title = { Text("All Mixes (${allMixes.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )
        Divider(color = ext.dividerColor, thickness = 0.6.dp)

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        if (allMixes.isEmpty()) {
            EmptyStateView(
                title = "No Mixes Generated Yet",
                subtitle = "Scan your library or listen to tracks to unlock personalized smart mixes.",
                icon = AppIcons.AutoAwesome
            )
        } else {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Adaptive(minSize = 152.dp),
                contentPadding = PaddingValues(
                    start = hPad,
                    top = CadenceSpacing.md,
                    end = hPad,
                    bottom = if (showMixesFab) 96.dp else CadenceSpacing.md
                ),
                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.md),
                verticalArrangement = Arrangement.spacedBy(CadenceSpacing.md),
                modifier = Modifier.fillMaxSize()
            ) {
                items(allMixes, key = { "all_mix_${it.id}" }, contentType = { "mix_card" }) { mix ->
                    val coverItems = mixCoverMap[mix.id].orEmpty()
                    val isArchive = mix.id !in liveIds
                    var menuOpen by remember { mutableStateOf(false) }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .cadencePressScale()
                            .combinedClickable(
                                onClick = { onOpenMix(mix) },
                                onLongClick = { menuOpen = true }
                            )
                            .testTag("all_mix_card_${mix.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(152.dp)
                                .cadenceSpringBackFocusZoom(
                                    enabled = gesturePrefs.pinchCoverFocusZoom,
                                    hapticEnabled = gesturePrefs.hapticFeedback
                                )
                        ) {
                            if (coverItems.isNotEmpty()) {
                                PlaylistCollageArtwork(
                                    items = coverItems,
                                    playlistName = mix.title,
                                    cornerRadius = 8.dp,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                TrackArtwork(
                                    artworkUri = mix.artworkUri,
                                    contentUri = mix.fallbackContentUri,
                                    contentDescription = mix.title,
                                    cornerRadius = 8.dp,
                                    placeholderKind = ArtworkKind.MIX,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = Color.Black.copy(alpha = 0.68f),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = if (isArchive) "${mix.badge} • PAST" else mix.badge,
                                    style = MaterialTheme.typography.overline,
                                    color = Color.White,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colors.primary,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                                    .size(34.dp)
                                    .cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
                                    .clickable { viewModel.playGeneratedMix(mix) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Play ${mix.title}",
                                        tint = MaterialTheme.colors.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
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
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mix.title,
                                    style = MaterialTheme.typography.subtitle2,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = mix.subtitle,
                                    style = MaterialTheme.typography.caption,
                                    color = ext.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { viewModel.saveGeneratedMixAsPlaylist(mix) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.PlaylistAdd,
                                    contentDescription = "Save ${mix.title} as playlist",
                                    tint = MaterialTheme.colors.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { menuOpen = true },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "More options",
                                    tint = ext.subtleText,
                                    modifier = Modifier.size(18.dp)
                                )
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
                    val orderedTracks = allMixes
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartSearchScreen(
    viewModel: MainViewModel,
    currentTrackId: Long?,
    onBack: () -> Unit,
    onTrackMore: (TrackEntity) -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenArtist: (String) -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenAlbum: (String, String) -> Unit,
    onAddToPlaylist: (List<Long>) -> Unit = {}
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val scope = rememberCoroutineScope()
    val resultsListState = rememberLazyListState()
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg

    val def by viewModel.smartSearchDef.collectAsStateWithLifecycle()
    val results by viewModel.smartSearchResults.collectAsStateWithLifecycle()
    var showSortOptions by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var playlistNameInput by remember { mutableStateOf("Smart Search Results") }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("smart_search_screen")
    ) {
        if (selectedIds.isNotEmpty()) {
            com.example.ui.components.CollectionBatchActionBar(
                selectedCount = selectedIds.size,
                onCancel = { selectedIds = emptySet() },
                onSelectAll = { selectedIds = results.map { it.id }.toSet() },
                onPlayNext = {
                    val chosen = results.filter { it.id in selectedIds }
                    if (chosen.isNotEmpty()) {
                        viewModel.container.playerConnection.addPlayNext(chosen)
                        viewModel.showMessage("Queued ${chosen.size} track(s) next.")
                    }
                    selectedIds = emptySet()
                },
                onAddToQueue = {
                    val chosen = results.filter { it.id in selectedIds }
                    if (chosen.isNotEmpty()) {
                        viewModel.container.playerConnection.addToEnd(chosen)
                        viewModel.showMessage("Added ${chosen.size} track(s) to queue.")
                    }
                    selectedIds = emptySet()
                },
                onAddToPlaylist = {
                    onAddToPlaylist(selectedIds.toList())
                    selectedIds = emptySet()
                }
            )
        } else {
            CadenceAdaptiveTopBar(
                elevation = 0.dp,
                modifier = Modifier.cadenceDoubleTapHeaderToTop(
                    enabled = gesturePrefs.doubleTapHeaderScrollTop && results.isNotEmpty(),
                    hapticEnabled = gesturePrefs.hapticFeedback
                ) {
                    scope.launch { resultsListState.scrollToItem(0) }
                },
                title = {
                    Text(
                        text = "Smart Rule Search",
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
                            viewModel.updateSmartSearchDefinition(viewModel.defaultSmartSearchDefinition())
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

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = resultsListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = CadenceSpacing.xxl)
            ) {
                item(key = "smart_search_presets", contentType = "presets") {
                    Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                        ) {
                            Text(
                                text = "QUICK RULE PRESETS",
                                style = MaterialTheme.typography.overline,
                                color = MaterialTheme.colors.primary
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val applyPreset: (SmartField, SmartOperator, String, SortField) -> Unit =
                                    { f, op, value, sf ->
                                        viewModel.updateSmartSearchDefinition(
                                            SmartPlaylistDefinition(
                                                rootGroup = SmartRuleGroup(
                                                    id = UUID.randomUUID().toString(),
                                                    combinator = SmartCombinator.ALL,
                                                    conditions = listOf(
                                                        SmartCondition(
                                                            id = UUID.randomUUID().toString(),
                                                            field = f,
                                                            operator = op,
                                                            value = value
                                                        )
                                                    )
                                                ),
                                                sorts = listOf(SmartSortSpec(sf, SortDirection.DESC)),
                                                maxResults = 300
                                            )
                                        )
                                    }
                                CadenceFilterChip(
                                    selected = def.rootGroup.conditions.firstOrNull()?.field == SmartField.FAVORITE,
                                    onClick = {
                                        applyPreset(SmartField.FAVORITE, SmartOperator.IS_TRUE, "", SortField.PLAY_COUNT)
                                    },
                                    label = "Favorites"
                                )
                                CadenceFilterChip(
                                    selected = def.rootGroup.conditions.firstOrNull()?.field == SmartField.PLAY_COUNT &&
                                        def.rootGroup.conditions.firstOrNull()?.value == "5",
                                    onClick = {
                                        applyPreset(SmartField.PLAY_COUNT, SmartOperator.GREATER_THAN, "5", SortField.PLAY_COUNT)
                                    },
                                    label = "Most Played"
                                )
                                CadenceFilterChip(
                                    selected = def.rootGroup.conditions.firstOrNull()?.field == SmartField.PLAY_COUNT &&
                                        def.rootGroup.conditions.firstOrNull()?.value == "0",
                                    onClick = {
                                        applyPreset(SmartField.PLAY_COUNT, SmartOperator.EQUALS, "0", SortField.DATE_ADDED)
                                    },
                                    label = "Unplayed"
                                )
                                CadenceFilterChip(
                                    selected = def.rootGroup.conditions.firstOrNull()?.field == SmartField.BITRATE,
                                    onClick = {
                                        applyPreset(SmartField.BITRATE, SmartOperator.GREATER_THAN, "255", SortField.BITRATE)
                                    },
                                    label = "High Quality"
                                )
                            }
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }

                item(key = "smart_search_rules", contentType = "rules") {
                    RuleGroupEditorCard(
                        group = def.rootGroup,
                        depth = 0,
                        onChange = { updatedRoot ->
                            viewModel.updateSmartSearchDefinition(def.copy(rootGroup = updatedRoot))
                        },
                        onRemoveGroup = null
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
                            }
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }

                // Inline track results using the exact same Search tracks UI
                searchTracksResultItems(
                    tracks = results,
                    currentTrackId = currentTrackId,
                    hPad = hPad,
                    keyPrefix = "smart_search",
                    selectedIds = selectedIds,
                    emptyTitle = "No Matching Tracks",
                    emptySubtitle = "Adjust your rules or search text above to match songs.",
                    emptyActionLabel = "Reset Rules",
                    onEmptyAction = {
                        viewModel.updateSmartSearchDefinition(viewModel.defaultSmartSearchDefinition())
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
                    onTrackMore = onTrackMore
                )
            }

            com.example.ui.components.FastScrollLazyListOverlay(
                listState = resultsListState,
                itemCount = results.size,
                labelForIndex = { idx ->
                    results.getOrNull(idx)?.title?.firstOrNull()?.uppercaseChar()?.toString() ?: "#"
                }
            )
        }
    }
}
