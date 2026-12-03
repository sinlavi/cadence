package com.example.ui.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.Checkbox
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.model.SearchFabAction
import com.example.core.model.SmartCombinator
import com.example.core.model.SmartCondition
import com.example.core.model.SmartField
import com.example.core.model.SmartPlaylistDefinition
import com.example.core.model.SmartRuleGroup
import com.example.core.model.SmartOperator
import com.example.core.model.SmartSortSpec
import com.example.core.model.SortDirection
import com.example.core.model.SortField
import com.example.core.util.TextNormalizer
import com.example.data.db.TrackEntity
import com.example.data.smart.SmartPlaylistEvaluator
import com.example.ui.icons.AppIcons
import com.example.ui.screens.SmartRuleEditorContent
import com.example.ui.screens.summarizeRuleGroup
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.cadenceButtonElevation
import com.example.ui.theme.tabular
import java.util.UUID

private fun defaultPickerSmartFilterDef(): SmartPlaylistDefinition = SmartPlaylistDefinition(
    rootGroup = SmartRuleGroup(
        id = "picker_root",
        combinator = SmartCombinator.ALL,
        conditions = listOf(
            SmartCondition(
                id = "picker_cond_1",
                field = SmartField.TITLE,
                operator = SmartOperator.CONTAINS,
                value = ""
            )
        )
    ),
    sorts = listOf(SmartSortSpec(SortField.PLAY_COUNT, SortDirection.DESC)),
    maxResults = 300
)

@Composable
fun PlaylistTrackPickerScreen(
    playlistName: String,
    allTracks: List<TrackEntity> = emptyList(),
    queueTracks: List<TrackEntity> = emptyList(),
    initialSelectedTrackIds: List<Long> = emptyList(),
    searchFabAction: SearchFabAction = SearchFabAction.SMART_SEARCH,
    onChangeSearchFabAction: (SearchFabAction) -> Unit = {},
    onConfirm: (List<Long>) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colors.background,
        elevation = 0.dp,
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        PlaylistTrackPickerContent(
            playlistName = playlistName,
            allTracks = allTracks,
            queueTracks = queueTracks,
            initialSelectedTrackIds = initialSelectedTrackIds,
            searchFabAction = searchFabAction,
            onChangeSearchFabAction = onChangeSearchFabAction,
            onConfirm = onConfirm,
            onSkip = onSkip,
            bottomBarExtraPadding = 0.dp
        )
    }
}

@Composable
fun PlaylistTrackPickerDialog(
    playlistName: String,
    allTracks: List<TrackEntity> = emptyList(),
    queueTracks: List<TrackEntity> = emptyList(),
    initialSelectedTrackIds: List<Long> = emptyList(),
    searchFabAction: SearchFabAction = SearchFabAction.SMART_SEARCH,
    onChangeSearchFabAction: (SearchFabAction) -> Unit = {},
    onConfirm: (List<Long>) -> Unit,
    onSkip: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    Dialog(
        onDismissRequest = onSkip,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = false
        )
    ) {
        ConfigureFullScreenEdgeToEdgeDialogWindow(isDarkTheme = ext.isDark)
        val (statusTopInset, bottomInset) = rememberFullScreenDialogSystemInsets()
        Surface(
            color = MaterialTheme.colors.background,
            elevation = 0.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusTopInset)
        ) {
            PlaylistTrackPickerContent(
                playlistName = playlistName,
                allTracks = allTracks,
                queueTracks = queueTracks,
                initialSelectedTrackIds = initialSelectedTrackIds,
                searchFabAction = searchFabAction,
                onChangeSearchFabAction = onChangeSearchFabAction,
                onConfirm = onConfirm,
                onSkip = onSkip,
                bottomBarExtraPadding = bottomInset
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaylistTrackPickerContent(
    playlistName: String,
    allTracks: List<TrackEntity>,
    queueTracks: List<TrackEntity>,
    initialSelectedTrackIds: List<Long>,
    searchFabAction: SearchFabAction,
    onChangeSearchFabAction: (SearchFabAction) -> Unit,
    onConfirm: (List<Long>) -> Unit,
    onSkip: () -> Unit,
    bottomBarExtraPadding: Dp
) {
    val ext = LocalCadenceTheme.current
    val accent = MaterialTheme.colors.primary
    val focusManager = LocalFocusManager.current

    var trackQuery by rememberSaveable(playlistName) { mutableStateOf("") }
    var trackFilterMode by rememberSaveable(playlistName) { mutableIntStateOf(0) } // 0=All, 1=Selected, 2=Favorites, 3=Queue, 4=Smart Results
    var selectedTrackIds by rememberSaveable(
        playlistName,
        initialSelectedTrackIds,
        stateSaver = listSaver(
            save = { ArrayList(it) },
            restore = { it.toList() }
        )
    ) { mutableStateOf(initialSelectedTrackIds.distinct()) }

    var showSmartFilterEditor by rememberSaveable(playlistName) { mutableStateOf(false) }
    var activeSmartFilterJson by rememberSaveable(playlistName) { mutableStateOf<String?>(null) }
    var draftSmartFilterJson by rememberSaveable(playlistName) {
        mutableStateOf(SmartPlaylistEvaluator.encodeDefinition(defaultPickerSmartFilterDef()))
    }
    var shuffleDisplaySeed by rememberSaveable(playlistName) { mutableIntStateOf(0) }

    val activeSmartFilterDef = remember(activeSmartFilterJson) {
        activeSmartFilterJson?.let { SmartPlaylistEvaluator.parseDefinition(it) }
    }
    val draftSmartFilterDef = remember(draftSmartFilterJson) {
        SmartPlaylistEvaluator.parseDefinition(draftSmartFilterJson)
    }

    val smartMatchedTracks = remember(allTracks, activeSmartFilterDef) {
        val def = activeSmartFilterDef ?: return@remember emptyList()
        SmartPlaylistEvaluator.evaluateInMemory(allTracks, def)
    }
    val draftSmartMatchedTracks = remember(allTracks, draftSmartFilterDef) {
        SmartPlaylistEvaluator.evaluateInMemory(allTracks, draftSmartFilterDef)
    }
    val activeSmartSummary = remember(activeSmartFilterDef) {
        activeSmartFilterDef?.let { summarizeRuleGroup(it.rootGroup) }.orEmpty()
    }
    val draftSmartSummary = remember(draftSmartFilterDef) {
        summarizeRuleGroup(draftSmartFilterDef.rootGroup)
    }

    val tracksById = remember(allTracks) { allTracks.associateBy { it.id } }
    val selectedIdSet = remember(selectedTrackIds) { selectedTrackIds.toSet() }
    val selectedTracks = remember(tracksById, selectedTrackIds) {
        selectedTrackIds.mapNotNull { tracksById[it] }
    }
    val favoriteTracks = remember(allTracks) { allTracks.filter { it.isFavorite } }

    val effectiveFilterMode = if (trackFilterMode == 4 && activeSmartFilterDef == null) 0 else trackFilterMode
    val baseTrackPool = remember(
        allTracks,
        selectedTracks,
        favoriteTracks,
        queueTracks,
        smartMatchedTracks,
        effectiveFilterMode
    ) {
        when (effectiveFilterMode) {
            1 -> selectedTracks
            2 -> favoriteTracks
            3 -> queueTracks
            4 -> smartMatchedTracks
            else -> allTracks
        }
    }
    val filteredTracks = remember(baseTrackPool, trackQuery, shuffleDisplaySeed) {
        val q = TextNormalizer.normalizeForSearch(trackQuery.trim())
        val matched = if (q.isBlank()) baseTrackPool else baseTrackPool.filter { tr ->
            TextNormalizer.normalizeForSearch("${tr.title} ${tr.artist} ${tr.album} ${tr.genre}").contains(q)
        }
        if (shuffleDisplaySeed > 0) matched.shuffled(kotlin.random.Random(shuffleDisplaySeed)) else matched
    }

    val hasPreselected = initialSelectedTrackIds.isNotEmpty()
    val canConfirm = selectedTrackIds.isNotEmpty() || (hasPreselected && selectedTrackIds != initialSelectedTrackIds.distinct())
    val confirmLabel = when {
        selectedTrackIds.isEmpty() && hasPreselected -> "CLEAR TRACKS"
        selectedTrackIds.isEmpty() -> "ADD TRACKS"
        hasPreselected -> "SAVE (${selectedTrackIds.size})"
        else -> "ADD (${selectedTrackIds.size})"
    }

    fun toggleTrackSelection(trackId: Long) {
        selectedTrackIds = if (trackId in selectedIdSet) {
            selectedTrackIds - trackId
        } else {
            selectedTrackIds + trackId
        }
    }

    fun applySmartFilterAndShowResults() {
        focusManager.clearFocus()
        activeSmartFilterJson = draftSmartFilterJson
        trackFilterMode = 4
        shuffleDisplaySeed = 0
        showSmartFilterEditor = false
    }

    fun submitSelection() {
        if (canConfirm) {
            focusManager.clearFocus()
            onConfirm(selectedTrackIds)
        }
    }

    BackHandler {
        if (showSmartFilterEditor) {
            showSmartFilterEditor = false
        } else {
            onSkip()
        }
    }

    if (showSmartFilterEditor) {
        var showPreviewTracks by remember { mutableStateOf(true) }
        SmartRuleEditorContent(
            title = "Smart Track Search",
            navigationIconVector = Icons.AutoMirrored.Filled.ArrowBack,
            navigationContentDescription = "Back to Track Picker",
            onNavigateBack = { showSmartFilterEditor = false },
            onResetRules = {
                draftSmartFilterJson = SmartPlaylistEvaluator.encodeDefinition(defaultPickerSmartFilterDef())
            },
            definition = draftSmartFilterDef,
            onDefinitionChange = { updated ->
                draftSmartFilterJson = SmartPlaylistEvaluator.encodeDefinition(updated)
            },
            matchedTracks = draftSmartMatchedTracks,
            ruleSummaryText = draftSmartSummary,
            showPreviewTracks = showPreviewTracks,
            onTogglePreviewTracks = { showPreviewTracks = !showPreviewTracks },
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colors.background)
                .testTag("picker_smart_search_editor"),
            onPreviewTrackClick = { tr, _ ->
                toggleTrackSelection(tr.id)
            },
            onViewAllMatches = ::applySmartFilterAndShowResults,
            defaultMaxSliderValue = 300,
            metadataHeaderSlot = {
                Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.sm),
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
                                    draftSmartFilterJson = SmartPlaylistEvaluator.encodeDefinition(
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
                                selected = draftSmartFilterDef.rootGroup.conditions.firstOrNull()?.field == SmartField.FAVORITE,
                                onClick = { applyPreset(SmartField.FAVORITE, SmartOperator.IS_TRUE, "", SortField.PLAY_COUNT) },
                                label = "Favorites"
                            )
                            CadenceFilterChip(
                                selected = draftSmartFilterDef.rootGroup.conditions.firstOrNull()?.field == SmartField.PLAY_COUNT &&
                                    draftSmartFilterDef.rootGroup.conditions.firstOrNull()?.value == "5",
                                onClick = { applyPreset(SmartField.PLAY_COUNT, SmartOperator.GREATER_THAN, "5", SortField.PLAY_COUNT) },
                                label = "Most Played"
                            )
                            CadenceFilterChip(
                                selected = draftSmartFilterDef.rootGroup.conditions.firstOrNull()?.field == SmartField.PLAY_COUNT &&
                                    draftSmartFilterDef.rootGroup.conditions.firstOrNull()?.value == "0",
                                onClick = { applyPreset(SmartField.PLAY_COUNT, SmartOperator.EQUALS, "0", SortField.DATE_ADDED) },
                                label = "Unplayed"
                            )
                            CadenceFilterChip(
                                selected = draftSmartFilterDef.rootGroup.conditions.firstOrNull()?.field == SmartField.BITRATE,
                                onClick = { applyPreset(SmartField.BITRATE, SmartOperator.GREATER_THAN, "255", SortField.BITRATE) },
                                label = "High Quality"
                            )
                        }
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
                                start = CadenceSpacing.lg,
                                end = CadenceSpacing.lg,
                                top = CadenceSpacing.sm,
                                bottom = if (bottomBarExtraPadding > 0.dp) bottomBarExtraPadding + CadenceSpacing.sm else CadenceSpacing.md
                            ),
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                    ) {
                        OutlinedButton(
                            onClick = { showSmartFilterEditor = false },
                            shape = RoundedCornerShape(CadenceRadius.sm),
                            border = BorderStroke(1.dp, ext.subtleBorder),
                            contentPadding = CadenceButtonDefaults.StandardContentPadding,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                        ) {
                            SingleLineButtonLabel("CANCEL")
                        }
                        Button(
                            onClick = ::applySmartFilterAndShowResults,
                            enabled = allTracks.isNotEmpty(),
                            shape = RoundedCornerShape(CadenceRadius.sm),
                            elevation = cadenceButtonElevation(),
                            contentPadding = CadenceButtonDefaults.StandardContentPadding,
                            modifier = Modifier
                                .weight(1.5f)
                                .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                .testTag("picker_smart_search_apply_btn")
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel("SHOW RESULTS (${draftSmartMatchedTracks.size})")
                        }
                    }
                }
            }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("playlist_track_picker_screen")
    ) {
        CadenceAdaptiveTopBar(
            elevation = 0.dp,
            title = {
                Column {
                    Text(
                        text = "Pick Tracks",
                        style = MaterialTheme.typography.h6,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "To \"$playlistName\" • ${selectedTrackIds.size} selected",
                        style = MaterialTheme.typography.caption.tabular(),
                        color = ext.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            navigationIcon = {
                IconButton(
                    onClick = onSkip,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("playlist_track_picker_close_btn")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Skip Track Picker")
                }
            },
            actions = {
                TextButton(
                    onClick = {
                        focusManager.clearFocus()
                        onSkip()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("playlist_track_picker_top_skip_btn")
                ) {
                    SingleLineButtonLabel("SKIP", color = ext.subtleText)
                }
            }
        )

        CadenceInlineSearchBar(
            query = trackQuery,
            onQueryChange = { trackQuery = it },
            placeholder = "Search songs, artists, albums...",
            resultCount = if (trackQuery.isNotBlank() || effectiveFilterMode == 4) filteredTracks.size else null,
            inputTestTag = "playlist_track_picker_search"
        )

        Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CadenceFilterChip(
                    selected = effectiveFilterMode == 0,
                    onClick = { trackFilterMode = 0 },
                    label = "All (${allTracks.size})"
                )
                if (activeSmartFilterDef != null) {
                    CadenceFilterChip(
                        selected = effectiveFilterMode == 4,
                        onClick = { trackFilterMode = 4 },
                        label = "Search Results (${smartMatchedTracks.size})"
                    )
                }
                CadenceFilterChip(
                    selected = effectiveFilterMode == 1,
                    onClick = { trackFilterMode = 1 },
                    label = "Selected (${selectedTrackIds.size})"
                )
                if (favoriteTracks.isNotEmpty()) {
                    CadenceFilterChip(
                        selected = effectiveFilterMode == 2,
                        onClick = { trackFilterMode = 2 },
                        label = "Favorites (${favoriteTracks.size})"
                    )
                }
                if (queueTracks.isNotEmpty()) {
                    CadenceFilterChip(
                        selected = effectiveFilterMode == 3,
                        onClick = { trackFilterMode = 3 },
                        label = "Queue (${queueTracks.size})"
                    )
                }
                Spacer(Modifier.width(4.dp))
                if (filteredTracks.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            selectedTrackIds = (selectedTrackIds + filteredTracks.map { it.id }).distinct()
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("playlist_track_picker_select_all_btn")
                    ) {
                        SingleLineButtonLabel("SELECT ALL")
                    }
                }
                if (selectedTrackIds.isNotEmpty()) {
                    TextButton(
                        onClick = { selectedTrackIds = emptyList() },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        SingleLineButtonLabel("CLEAR", color = MaterialTheme.colors.error)
                    }
                }
            }
        }

        if (activeSmartFilterDef != null && effectiveFilterMode == 4) {
            Surface(
                color = ext.primaryContainer.copy(alpha = 0.28f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("playlist_track_picker_smart_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CadenceSpacing.lg, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                ) {
                    Icon(
                        imageVector = AppIcons.Tune,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (activeSmartSummary.isNotBlank()) activeSmartSummary else "Smart filter active",
                        style = MaterialTheme.typography.caption,
                        color = MaterialTheme.colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            draftSmartFilterJson = activeSmartFilterJson ?: draftSmartFilterJson
                            showSmartFilterEditor = true
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        SingleLineButtonLabel("EDIT", style = MaterialTheme.typography.caption)
                    }
                    TextButton(
                        onClick = {
                            activeSmartFilterJson = null
                            trackFilterMode = 0
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        SingleLineButtonLabel("RESET", color = MaterialTheme.colors.error, style = MaterialTheme.typography.caption)
                    }
                }
            }
        }
        Divider(color = ext.dividerColor, thickness = 0.6.dp)

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (filteredTracks.isEmpty()) {
                EmptyStateView(
                    title = when {
                        trackQuery.isNotBlank() -> "No Songs Found"
                        effectiveFilterMode == 4 -> "No Smart Filter Matches"
                        effectiveFilterMode == 1 -> "No Tracks Selected"
                        else -> "Library Is Empty"
                    },
                    subtitle = when {
                        trackQuery.isNotBlank() -> "No songs match \"$trackQuery\". Try clearing the search or tapping the Search button for rule filters."
                        effectiveFilterMode == 4 -> "Adjust your smart search filter fields to match more songs."
                        effectiveFilterMode == 1 -> "Tap any song in All or Search Results to add it to \"$playlistName\"."
                        else -> "Scan your audio library first or tap Skip to leave this playlist empty for now."
                    },
                    icon = Icons.Default.Search
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(filteredTracks, key = { "post_pl_pick_${it.id}" }) { track ->
                        val isChecked = track.id in selectedIdSet
                        Surface(
                            color = if (isChecked) ext.primaryContainer.copy(alpha = 0.25f) else MaterialTheme.colors.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clickable { toggleTrackSelection(track.id) }
                                        .padding(horizontal = CadenceSpacing.lg, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TrackArtwork(
                                        artworkUri = track.artworkUri,
                                        contentUri = track.contentUri,
                                        contentDescription = track.title,
                                        cornerRadius = CadenceRadius.xs,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Spacer(Modifier.width(CadenceSpacing.md))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cleanUiTag(track.title),
                                            style = MaterialTheme.typography.subtitle2,
                                            fontWeight = if (isChecked) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (isChecked) accent else MaterialTheme.colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val albumPart = cleanUiTag(track.album).takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                                        Text(
                                            text = "${cleanUiTag(track.artist)}$albumPart • ${TextNormalizer.formatDuration(track.durationMs)}",
                                            style = MaterialTheme.typography.caption.tabular(),
                                            color = ext.subtleText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(CadenceSpacing.sm))
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { checked ->
                                            selectedTrackIds = if (checked) {
                                                if (track.id in selectedIdSet) selectedTrackIds else selectedTrackIds + track.id
                                            } else {
                                                selectedTrackIds - track.id
                                            }
                                        }
                                    )
                                }
                                Divider(
                                    color = ext.dividerColor,
                                    thickness = 0.6.dp,
                                    modifier = Modifier.padding(start = 74.dp)
                                )
                            }
                        }
                    }
                }
            }

            SearchFilterEditableFab(
                action = if (searchFabAction == SearchFabAction.HIDDEN) SearchFabAction.SMART_SEARCH else searchFabAction,
                hasQuery = trackQuery.isNotBlank() || activeSmartFilterDef != null,
                onOpenSmartSearch = {
                    focusManager.clearFocus()
                    if (activeSmartFilterJson != null) {
                        draftSmartFilterJson = activeSmartFilterJson!!
                    }
                    showSmartFilterEditor = true
                },
                onShuffleAction = {
                    shuffleDisplaySeed = if (shuffleDisplaySeed == 0) 1 else shuffleDisplaySeed + 1
                },
                onClearQuery = {
                    if (trackQuery.isNotBlank() || activeSmartFilterJson != null) {
                        trackQuery = ""
                        activeSmartFilterJson = null
                        trackFilterMode = 0
                        shuffleDisplaySeed = 0
                    } else {
                        showSmartFilterEditor = true
                    }
                },
                onChangeDefaultAction = onChangeSearchFabAction,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            )
        }

        Divider(color = ext.dividerColor, thickness = 0.6.dp)
        Surface(color = ext.elevatedSurface, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = CadenceSpacing.lg,
                        end = CadenceSpacing.lg,
                        top = CadenceSpacing.sm,
                        bottom = if (bottomBarExtraPadding > 0.dp) bottomBarExtraPadding + CadenceSpacing.sm else CadenceSpacing.md
                    ),
                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
            ) {
                OutlinedButton(
                    onClick = {
                        focusManager.clearFocus()
                        onSkip()
                    },
                    shape = RoundedCornerShape(CadenceRadius.sm),
                    border = BorderStroke(1.dp, ext.subtleBorder),
                    contentPadding = CadenceButtonDefaults.StandardContentPadding,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                        .testTag("playlist_track_picker_skip_btn")
                ) {
                    SingleLineButtonLabel("SKIP")
                }
                Button(
                    onClick = ::submitSelection,
                    enabled = canConfirm,
                    shape = RoundedCornerShape(CadenceRadius.sm),
                    elevation = cadenceButtonElevation(),
                    contentPadding = CadenceButtonDefaults.StandardContentPadding,
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                        .testTag("playlist_track_picker_add_btn")
                ) {
                    Icon(
                        imageVector = if (hasPreselected) Icons.Default.Check else Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    SingleLineButtonLabel(confirmLabel)
                }
            }
        }
    }
}
