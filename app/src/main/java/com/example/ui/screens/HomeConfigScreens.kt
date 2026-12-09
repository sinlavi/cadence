package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Surface
import androidx.compose.material.Switch
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.model.HomeLayoutMode
import com.example.core.model.HomeSectionKey
import com.example.core.model.HomeShortcutItem
import com.example.core.model.HomeShortcutKind
import com.example.core.model.HomeShortcutSorter
import com.example.core.model.NavBarLayoutPreset
import com.example.core.model.NavBarLayoutPresets
import com.example.core.model.NavDestinationKey
import com.example.core.util.TextNormalizer
import com.example.data.db.AlbumSummary
import com.example.data.db.ArtistSummary
import com.example.data.db.PlaylistCoverTuple
import com.example.ui.components.ArtistAvatar
import com.example.ui.components.ArtistRowItem
import com.example.ui.components.ArtworkKind
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceButtonDefaults
import com.example.ui.components.CadenceFilterChip
import com.example.ui.components.CadenceInlineSearchBar
import com.example.ui.components.CadenceStringTabStrip
import com.example.ui.components.CollectionListRow
import com.example.ui.components.ConfigureFullScreenEdgeToEdgeDialogWindow
import com.example.ui.components.DragReorderHandle
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FastScrollLazyListOverlay
import com.example.ui.components.LocalDisplayTextPrefs
import com.example.ui.components.PlaylistCollageArtwork
import com.example.ui.components.SelectAllMiniFab
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.SmartSearchMainFab
import com.example.ui.components.TrackArtwork
import com.example.ui.components.cadencePressScale
import com.example.ui.components.cleanDisplayTag
import com.example.ui.components.cleanUiTag
import com.example.ui.components.dragReorderItem
import com.example.ui.components.rememberDragReorderListState
import com.example.ui.components.rememberFullScreenDialogInsetsData
import com.example.ui.icons.AppIcons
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
fun HomeLayoutEditorScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sectionOrder = remember(settings.homeSectionOrder) {
        (settings.homeSectionOrder + HomeSectionKey.entries.filter { it !in settings.homeSectionOrder }).distinct()
    }
    val listState = rememberLazyListState()
    val reorderState = rememberDragReorderListState(
        listState = listState,
        itemKeys = { sectionOrder.map { "home_sec_${it.name}" } },
        onMove = { from, to -> viewModel.reorderHomeSections(from, to) }
    )

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .testTag("home_layout_editor_screen")
    ) {
        CadenceAdaptiveTopBar(
            title = { Text("Customize Home Layout", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                TextButton(
                    onClick = { viewModel.resetHomeLayoutDefaults() },
                    modifier = Modifier.testTag("reset_home_layout_button")
                ) {
                    SingleLineButtonLabel("Reset")
                }
            }
        )
        Divider(color = ext.dividerColor)

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = CadenceSpacing.xxl)
        ) {
            item(key = "layout_modes_header") {
                FullWidthSectionHeader(
                    title = "Visual Layout Style",
                    modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                )
            }

            item(key = "layout_modes_grid") {
                HomeLayoutVisualSelectorGrid(
                    selectedMode = settings.homeLayoutMode,
                    onSelectMode = { viewModel.updateHomeLayoutMode(it) },
                    cardTestTagPrefix = "home_layout_card_",
                    columns = if (isCompact) 2 else 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad)
                )
                Spacer(Modifier.height(CadenceSpacing.md))
                Divider(color = ext.dividerColor)
            }

            item(key = "home_mixes_toggle") {
                Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable {
                                viewModel.updateSettings { it.copy(homeShowGeneratedMixes = !settings.homeShowGeneratedMixes) }
                            }
                            .padding(horizontal = hPad, vertical = 12.dp)
                            .testTag("home_layout_toggle_mixes"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Made For You Mixes Shelf", style = MaterialTheme.typography.subtitle1)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "Auto-generated playlists based on your listening stats & tags",
                                style = MaterialTheme.typography.body2,
                                color = ext.subtleText
                            )
                        }
                        Spacer(Modifier.width(CadenceSpacing.sm))
                        Switch(
                            checked = settings.homeShowGeneratedMixes,
                            onCheckedChange = { show ->
                                viewModel.updateSettings { it.copy(homeShowGeneratedMixes = show) }
                            }
                        )
                    }
                }
                Divider(color = ext.dividerColor)
            }

            item(key = "sections_order_header") {
                FullWidthSectionHeader(
                    title = "Drag Sections to Reorder or Toggle",
                    modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                )
            }

            items(sectionOrder, key = { "home_sec_${it.name}" }) { sec ->
                val isVisible = sec !in settings.hiddenHomeSections
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .dragReorderItem(reorderState, "home_sec_${sec.name}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colors.surface)
                            .padding(start = CadenceSpacing.xs, end = hPad, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DragReorderHandle(
                            reorderState = reorderState,
                            itemKey = "home_sec_${sec.name}",
                            contentDescription = "Drag to reorder ${sec.label}"
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sec.label,
                                style = MaterialTheme.typography.subtitle1,
                                color = if (isVisible) MaterialTheme.colors.onSurface else ext.subtleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isVisible) "Visible on Home" else "Hidden",
                                style = MaterialTheme.typography.caption,
                                color = ext.subtleText
                            )
                        }
                        Switch(
                            checked = isVisible,
                            onCheckedChange = { show -> viewModel.toggleHomeSectionVisibility(sec, show) },
                            modifier = Modifier.testTag("home_sec_switch_${sec.name.lowercase()}")
                        )
                    }
                    Divider(color = ext.dividerColor)
                }
            }
        }
    }
}

@Composable
internal fun HomeLayoutVisualSelectorGrid(
    selectedMode: HomeLayoutMode,
    onSelectMode: (HomeLayoutMode) -> Unit,
    cardTestTagPrefix: String = "home_layout_card_",
    columns: Int = 2,
    modifier: Modifier = Modifier
) {
    val safeColumns = columns.coerceAtLeast(1)
    val rows = remember(safeColumns) { HomeLayoutMode.entries.chunked(safeColumns) }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
    ) {
        rows.forEach { rowModes ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
            ) {
                rowModes.forEach { mode ->
                    HomeLayoutPreviewCard(
                        mode = mode,
                        selected = selectedMode == mode,
                        onClick = { onSelectMode(mode) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("${cardTestTagPrefix}${mode.name.lowercase()}")
                    )
                }
                repeat(safeColumns - rowModes.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
internal fun HomeLayoutPreviewCard(
    mode: HomeLayoutMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val primary = MaterialTheme.colors.primary
    Surface(
        shape = RoundedCornerShape(CadenceRadius.md),
        color = if (selected) ext.primaryContainer.copy(alpha = 0.25f) else MaterialTheme.colors.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 0.7.dp,
            color = if (selected) primary else ext.dividerColor
        ),
        modifier = modifier
            .cadencePressScale()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(CadenceSpacing.sm)) {
            Surface(
                shape = RoundedCornerShape(CadenceRadius.sm),
                color = ext.tonalSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
            ) {
                Column(
                    modifier = Modifier.padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    when (mode) {
                        HomeLayoutMode.EDITORIAL -> {
                            Box(Modifier.fillMaxWidth().height(12.dp).background(primary.copy(alpha = 0.35f), RoundedCornerShape(3.dp)))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                repeat(4) {
                                    Box(Modifier.weight(1f).height(8.dp).background(ext.subtleText.copy(alpha = 0.22f), RoundedCornerShape(2.dp)))
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                repeat(3) {
                                    Box(Modifier.weight(1f).height(20.dp).background(ext.subtleText.copy(alpha = 0.28f), RoundedCornerShape(3.dp)))
                                }
                            }
                        }
                        HomeLayoutMode.DASHBOARD -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                repeat(2) {
                                    Box(Modifier.weight(1f).height(16.dp).background(primary.copy(alpha = 0.3f), RoundedCornerShape(3.dp)))
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                repeat(2) {
                                    Box(Modifier.weight(1f).height(16.dp).background(ext.subtleText.copy(alpha = 0.24f), RoundedCornerShape(3.dp)))
                                }
                            }
                            Box(Modifier.fillMaxWidth().height(10.dp).background(ext.subtleText.copy(alpha = 0.18f), RoundedCornerShape(3.dp)))
                        }
                        HomeLayoutMode.SHOWCASE -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(26.dp).background(primary.copy(alpha = 0.4f), RoundedCornerShape(4.dp)))
                                Box(Modifier.size(26.dp).background(primary.copy(alpha = 0.25f), RoundedCornerShape(4.dp)))
                                Box(Modifier.size(26.dp).background(ext.subtleText.copy(alpha = 0.25f), RoundedCornerShape(4.dp)))
                            }
                            Box(Modifier.fillMaxWidth().height(18.dp).background(ext.subtleText.copy(alpha = 0.22f), RoundedCornerShape(3.dp)))
                        }
                        HomeLayoutMode.MINIMAL -> {
                            Box(Modifier.fillMaxWidth().height(18.dp).background(primary.copy(alpha = 0.32f), RoundedCornerShape(3.dp)))
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.weight(1f).height(22.dp).background(ext.subtleText.copy(alpha = 0.22f), RoundedCornerShape(3.dp)))
                                Box(Modifier.weight(1f).height(22.dp).background(ext.subtleText.copy(alpha = 0.22f), RoundedCornerShape(3.dp)))
                            }
                        }
                        HomeLayoutMode.COMPACT_FEED -> {
                            repeat(4) { idx ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(Modifier.size(8.dp).background(if (idx == 0) primary else ext.subtleText.copy(alpha = 0.35f), RoundedCornerShape(2.dp)))
                                    Box(Modifier.fillMaxWidth().height(6.dp).background(ext.subtleText.copy(alpha = 0.22f), RoundedCornerShape(2.dp)))
                                }
                            }
                        }
                        HomeLayoutMode.CURATED_STACK -> {
                            Box(Modifier.fillMaxWidth().height(10.dp).background(primary.copy(alpha = 0.28f), RoundedCornerShape(3.dp)))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                repeat(3) {
                                    Box(Modifier.weight(1f).height(18.dp).background(primary.copy(alpha = 0.35f), RoundedCornerShape(3.dp)))
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                repeat(4) {
                                    Box(Modifier.size(14.dp).background(ext.subtleText.copy(alpha = 0.3f), CircleShape))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.subtitle2,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (selected) {
                    Icon(Icons.Default.Check, contentDescription = "Selected", tint = primary, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                text = mode.description,
                style = MaterialTheme.typography.caption,
                color = ext.subtleText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun NavBarLayoutVisualSelectorGrid(
    navOrder: List<NavDestinationKey>,
    hiddenNavItems: Set<NavDestinationKey>,
    iconForKey: (NavDestinationKey) -> ImageVector,
    onSelectPreset: (NavBarLayoutPreset) -> Unit,
    cardTestTagPrefix: String = "nav_layout_card_",
    columns: Int = 2,
    modifier: Modifier = Modifier
) {
    val safeColumns = columns.coerceAtLeast(1)
    val rows = remember(safeColumns) { NavBarLayoutPresets.ALL.chunked(safeColumns) }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
    ) {
        rows.forEach { rowPresets ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
            ) {
                rowPresets.forEach { preset ->
                    NavBarLayoutPreviewCard(
                        preset = preset,
                        selected = preset.matches(navOrder, hiddenNavItems),
                        iconForKey = iconForKey,
                        onClick = { onSelectPreset(preset) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("${cardTestTagPrefix}${preset.id}")
                    )
                }
                repeat(safeColumns - rowPresets.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
internal fun NavBarLayoutPreviewCard(
    preset: NavBarLayoutPreset,
    selected: Boolean,
    iconForKey: (NavDestinationKey) -> ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val primary = MaterialTheme.colors.primary
    Surface(
        shape = RoundedCornerShape(CadenceRadius.md),
        color = if (selected) ext.primaryContainer.copy(alpha = 0.25f) else MaterialTheme.colors.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 0.7.dp,
            color = if (selected) primary else ext.dividerColor
        ),
        modifier = modifier
            .cadencePressScale()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(CadenceSpacing.sm)) {
            Surface(
                shape = RoundedCornerShape(CadenceRadius.sm),
                color = ext.tonalSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            Modifier
                                .fillMaxWidth(0.55f)
                                .height(6.dp)
                                .background(primary.copy(alpha = 0.28f), RoundedCornerShape(2.dp))
                        )
                        Box(
                            Modifier
                                .fillMaxWidth(0.82f)
                                .height(6.dp)
                                .background(ext.subtleText.copy(alpha = 0.2f), RoundedCornerShape(2.dp))
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colors.surface,
                        elevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            preset.visibleTabs.forEachIndexed { idx, tabKey ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(12.dp)
                                            .height(1.5.dp)
                                            .background(if (idx == 0) primary else Color.Transparent)
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Icon(
                                        imageVector = iconForKey(tabKey),
                                        contentDescription = null,
                                        tint = if (idx == 0) primary else ext.subtleText,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = preset.label,
                    style = MaterialTheme.typography.subtitle2,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (preset.badge != null) {
                    Surface(
                        shape = RoundedCornerShape(CadenceRadius.pill),
                        color = primary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = preset.badge,
                            style = MaterialTheme.typography.overline,
                            color = primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                if (selected) {
                    Icon(Icons.Default.Check, contentDescription = "Selected", tint = primary, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                text = preset.description,
                style = MaterialTheme.typography.caption,
                color = ext.subtleText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TabBarEditorScreen(
    viewModel: MainViewModel,
    iconForKey: (NavDestinationKey) -> ImageVector,
    onBack: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val configurable = remember(settings.navOrder) {
        (settings.navOrder + NavDestinationKey.entries.filter { it !in settings.navOrder }).distinct()
    }
    val visibleTabs = remember(configurable, settings.hiddenNavItems) {
        configurable.filter { it !in settings.hiddenNavItems }
    }
    val phonePreviewTabs = remember(visibleTabs) {
        visibleTabs.take(5).ifEmpty { listOf(NavDestinationKey.HOME, NavDestinationKey.PLAYLISTS) }
    }
    val listState = rememberLazyListState()
    val reorderState = rememberDragReorderListState(
        listState = listState,
        itemKeys = { configurable.map { "nav_tab_${it.name}" } },
        onMove = { from, to -> viewModel.reorderNavTabs(from, to) }
    )

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .testTag("tab_bar_editor_screen")
    ) {
        CadenceAdaptiveTopBar(
            title = { Text("Customize Bottom Tab Bar", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                TextButton(
                    onClick = { viewModel.resetDefaultNavTabs() },
                    modifier = Modifier.testTag("tab_editor_reset_button")
                ) {
                    SingleLineButtonLabel("Reset")
                }
            }
        )
        Divider(color = ext.dividerColor)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ext.tonalSurface)
                .padding(horizontal = hPad, vertical = CadenceSpacing.sm)
        ) {
            Text(
                text = "LIVE PHONE BAR PREVIEW (${phonePreviewTabs.size}/5 SLOTS • ${visibleTabs.size} TOTAL ENABLED)",
                style = MaterialTheme.typography.overline.tabular(),
                color = MaterialTheme.colors.primary
            )
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(CadenceRadius.sm),
                color = MaterialTheme.colors.surface,
                elevation = if (ext.isLiteSpeed) 0.dp else 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp, top = 0.dp, start = 4.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    phonePreviewTabs.forEachIndexed { idx, key ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(2.dp)
                                    .background(if (idx == 0) MaterialTheme.colors.primary else Color.Transparent)
                            )
                            Spacer(Modifier.height(6.dp))
                            Icon(
                                imageVector = iconForKey(key),
                                contentDescription = key.label,
                                tint = if (idx == 0) MaterialTheme.colors.primary else ext.subtleText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            SingleLineButtonLabel(
                                text = key.label,
                                style = MaterialTheme.typography.caption,
                                color = if (idx == 0) MaterialTheme.colors.primary else ext.subtleText
                            )
                        }
                    }
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = hPad, vertical = CadenceSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
        ) {
            items(NavBarLayoutPresets.ALL, key = { it.id }) { preset ->
                val isActive = preset.matches(settings.navOrder, settings.hiddenNavItems)
                CadenceFilterChip(
                    selected = isActive,
                    onClick = { viewModel.applyNavTabPreset(preset.fullOrder, preset.hidden) },
                    label = if (preset.badge != null) "${preset.label} (${preset.badge})" else preset.label
                )
            }
        }
        Divider(color = ext.dividerColor)
        Text(
            text = "Drag the handle on any row to reorder. First 5 visible tabs appear in the phone bottom bar; all visible tabs appear in the tablet rail.",
            style = MaterialTheme.typography.caption,
            color = ext.subtleText,
            modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.xs)
        )

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = CadenceSpacing.xxl)
        ) {
            items(configurable, key = { "nav_tab_${it.name}" }) { key ->
                val isVisible = key !in settings.hiddenNavItems
                val barSlot = if (isVisible) visibleTabs.indexOf(key) + 1 else -1
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .dragReorderItem(reorderState, "nav_tab_${key.name}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colors.surface)
                            .padding(start = CadenceSpacing.xs, end = hPad, top = 4.dp, bottom = 4.dp)
                            .testTag("tab_editor_row_${key.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DragReorderHandle(
                            reorderState = reorderState,
                            itemKey = "nav_tab_${key.name}",
                            contentDescription = "Drag to reorder ${key.label}"
                        )
                        Icon(
                            imageVector = iconForKey(key),
                            contentDescription = null,
                            tint = if (isVisible) MaterialTheme.colors.primary else ext.subtleText,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(CadenceSpacing.sm))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = key.label,
                                style = MaterialTheme.typography.subtitle2,
                                color = if (isVisible) MaterialTheme.colors.onSurface else ext.subtleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    barSlot in 1..5 -> "Bottom Bar Slot #$barSlot"
                                    isVisible -> "Tablet Navigation Rail Only"
                                    else -> "Hidden"
                                },
                                style = MaterialTheme.typography.caption,
                                color = ext.subtleText
                            )
                        }
                        Switch(
                            checked = isVisible,
                            enabled = !isVisible || visibleTabs.size > 2,
                            onCheckedChange = { show -> viewModel.toggleNavTabVisibility(key, show) },
                            modifier = Modifier.testTag("tab_editor_switch_${key.name.lowercase()}")
                        )
                    }
                    Divider(color = ext.dividerColor)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShortcutsSettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val smartPlaylists by viewModel.smartPlaylists.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val genres by viewModel.genres.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val years by viewModel.years.collectAsStateWithLifecycle()
    val mixes by viewModel.personalizedMixes.collectAsStateWithLifecycle()
    val playlistCoverMap by viewModel.playlistCoverMap.collectAsStateWithLifecycle()
    val mixCoverMap by viewModel.mixCoverMap.collectAsStateWithLifecycle()

    val albumsByKey = remember(albums) {
        buildMap<String, AlbumSummary> {
            albums.forEach { alb ->
                put("${alb.album}||${alb.albumArtist}", alb)
                put("${alb.album}::${alb.albumArtist}", alb)
                putIfAbsent(alb.album.lowercase(), alb)
            }
        }
    }
    val artistsByKey = remember(artists) {
        artists.associateBy { it.artist.lowercase() }
    }

    val mergedShortcuts = remember(settings.homeShortcuts) {
        HomeShortcutSorter.mergeWithDefaults(settings.homeShortcuts)
    }
    val activeShortcuts = remember(mergedShortcuts) {
        HomeShortcutSorter.sortActiveShortcuts(mergedShortcuts)
    }
    val removedShortcuts = remember(mergedShortcuts) {
        mergedShortcuts.filter { it.isRemoved }
    }
    val activeShortcutIdSet = remember(activeShortcuts) {
        activeShortcuts.map { it.id }.toSet()
    }

    var filterQuery by remember { mutableStateOf("") }
    val normalizedFilter = remember(filterQuery) { TextNormalizer.normalizeForSearch(filterQuery.trim()) }
    val displayedActive = remember(activeShortcuts, normalizedFilter) {
        if (normalizedFilter.isBlank()) activeShortcuts
        else activeShortcuts.filter {
            TextNormalizer.normalizeForSearch("${it.title} ${it.kind.name}").contains(normalizedFilter)
        }
    }
    val displayedRemoved = remember(removedShortcuts, normalizedFilter) {
        if (normalizedFilter.isBlank()) removedShortcuts
        else removedShortcuts.filter {
            TextNormalizer.normalizeForSearch("${it.title} ${it.kind.name}").contains(normalizedFilter)
        }
    }

    var showAddPicker by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    if (showAddPicker) {
        ShortcutPickerDialog(
            activeShortcutIds = activeShortcutIdSet,
            playlists = playlists,
            smartPlaylists = smartPlaylists,
            albums = albums,
            artists = artists,
            genres = genres,
            folders = folders,
            years = years,
            mixes = mixes,
            playlistCoverMap = playlistCoverMap,
            mixCoverMap = mixCoverMap,
            onConfirmAdd = { selected ->
                viewModel.addCustomHomeShortcuts(selected)
                showAddPicker = false
            },
            onDismiss = { showAddPicker = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .testTag("shortcuts_settings_screen")
    ) {
        CadenceAdaptiveTopBar(
            title = { Text("Manage Home Shortcuts", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                if (removedShortcuts.isNotEmpty()) {
                    TextButton(onClick = { viewModel.restoreDefaultHomeShortcuts() }) {
                        SingleLineButtonLabel("Restore All")
                    }
                }
            }
        )
        Divider(color = ext.dividerColor)

        CadenceInlineSearchBar(
            query = filterQuery,
            onQueryChange = { filterQuery = it },
            placeholder = "Search your shortcuts..."
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = CadenceSpacing.xxl)
        ) {
            item(key = "add_shortcut_action") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { showAddPicker = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_home_shortcut_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        SingleLineButtonLabel("ADD SHORTCUTS")
                    }
                }
                Divider(color = ext.dividerColor)
            }

            item(key = "active_header") {
                FullWidthSectionHeader(
                    title = "Active Shortcuts (${displayedActive.size})",
                    modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                )
            }

            if (displayedActive.isEmpty()) {
                item(key = "active_empty") {
                    EmptyStateView(
                        title = if (normalizedFilter.isNotBlank()) "No Matching Shortcuts" else "No Active Shortcuts",
                        subtitle = if (normalizedFilter.isNotBlank()) "No active shortcuts match \"$filterQuery\"." else "Tap ADD SHORTCUTS above to pin playlists, albums, mixes, or tools.",
                        icon = AppIcons.Bookmark
                    )
                }
            } else {
                items(displayedActive, key = { "act_${it.id}" }) { item ->
                    val canRemove = !HomeShortcutSorter.isProtectedShortcut(item)
                    val albumMatch = if (item.kind == HomeShortcutKind.ALBUM) {
                        albumsByKey[item.targetKey] ?: albumsByKey[item.targetKey.substringBefore("||").lowercase()]
                    } else null
                    val artistMatch = if (item.kind == HomeShortcutKind.ARTIST) {
                        artistsByKey[item.targetKey.lowercase()]
                    } else null
                    Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = hPad, end = CadenceSpacing.xs, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ShortcutLeadingVisual(
                                item = item,
                                albumSummary = albumMatch,
                                artistSummary = artistMatch,
                                playlistCoverMap = playlistCoverMap,
                                mixCoverMap = mixCoverMap,
                                size = 40.dp
                            )
                            Spacer(Modifier.width(CadenceSpacing.md))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cleanUiTag(item.title),
                                    style = MaterialTheme.typography.subtitle1,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(item.kind.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() })
                                        if (item.isPinned) append(" • Pinned")
                                        if (item.useCount > 0) append(" • Used ${item.useCount}×")
                                    },
                                    style = MaterialTheme.typography.caption,
                                    color = ext.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { viewModel.togglePinHomeShortcut(item) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (item.isPinned) AppIcons.PushPin else AppIcons.Bookmark,
                                    contentDescription = if (item.isPinned) "Unpin" else "Pin to front",
                                    tint = if (item.isPinned) MaterialTheme.colors.primary else ext.subtleText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (canRemove) {
                                IconButton(
                                    onClick = { viewModel.removeHomeShortcut(item) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove ${item.title}",
                                        tint = ext.subtleText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                    Divider(color = ext.dividerColor, modifier = Modifier.padding(start = hPad + 52.dp))
                }
            }

            if (displayedRemoved.isNotEmpty()) {
                item(key = "removed_header") {
                    FullWidthSectionHeader(
                        title = "Removed Defaults (${displayedRemoved.size})",
                        modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                    )
                }
                items(displayedRemoved, key = { "rem_${it.id}" }) { item ->
                    val albumMatch = if (item.kind == HomeShortcutKind.ALBUM) {
                        albumsByKey[item.targetKey] ?: albumsByKey[item.targetKey.substringBefore("||").lowercase()]
                    } else null
                    val artistMatch = if (item.kind == HomeShortcutKind.ARTIST) {
                        artistsByKey[item.targetKey.lowercase()]
                    } else null
                    Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ShortcutLeadingVisual(
                                item = item,
                                albumSummary = albumMatch,
                                artistSummary = artistMatch,
                                playlistCoverMap = playlistCoverMap,
                                mixCoverMap = mixCoverMap,
                                size = 36.dp
                            )
                            Spacer(Modifier.width(CadenceSpacing.md))
                            Text(
                                text = cleanUiTag(item.title),
                                style = MaterialTheme.typography.body1,
                                color = ext.subtleText,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            OutlinedButton(
                                onClick = {
                                    viewModel.updateSettings { cur ->
                                        val next = cur.homeShortcuts.map {
                                            if (it.id == item.id) it.copy(isRemoved = false) else it
                                        }
                                        cur.copy(homeShortcuts = next)
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                SingleLineButtonLabel("Restore")
                            }
                        }
                    }
                    Divider(color = ext.dividerColor, modifier = Modifier.padding(start = hPad + 48.dp))
                }
            }
        }
    }
}

private enum class ShortcutPickerTab(val label: String, val kind: HomeShortcutKind?) {
    SELECTED("Selected", null),
    PLAYLISTS("Playlists", HomeShortcutKind.PLAYLIST),
    ALBUMS("Albums", HomeShortcutKind.ALBUM),
    ARTISTS("Artists", HomeShortcutKind.ARTIST),
    MIXES("Mixes", HomeShortcutKind.MIX),
    SMART_LISTS("Smart Lists", HomeShortcutKind.SMART_PLAYLIST),
    GENRES("Genres", HomeShortcutKind.GENRE),
    FOLDERS("Folders", HomeShortcutKind.FOLDER),
    YEARS("Years", HomeShortcutKind.YEAR),
    TOOLS("Tools", HomeShortcutKind.TOOL),
    ACTIONS("Actions", HomeShortcutKind.ACTION)
}

@Composable
private fun ShortcutLeadingVisual(
    item: HomeShortcutItem,
    albumSummary: AlbumSummary?,
    artistSummary: ArtistSummary?,
    playlistCoverMap: Map<Long, List<PlaylistCoverTuple>>,
    mixCoverMap: Map<String, List<PlaylistCoverTuple>>,
    size: Dp
) {
    val ext = LocalCadenceTheme.current
    val displayTitle = cleanUiTag(item.title)
    when (item.kind) {
        HomeShortcutKind.ARTIST -> {
            ArtistAvatar(
                artistName = item.targetKey,
                artworkUri = artistSummary?.artworkUri,
                fallbackContentUri = artistSummary?.fallbackContentUri,
                size = size
            )
        }
        HomeShortcutKind.ALBUM -> {
            TrackArtwork(
                artworkUri = albumSummary?.artworkUri,
                contentUri = albumSummary?.fallbackContentUri,
                contentDescription = null,
                cornerRadius = 8.dp,
                placeholderKind = ArtworkKind.ALBUM,
                placeholderSeed = displayTitle,
                modifier = Modifier.size(size)
            )
        }
        HomeShortcutKind.PLAYLIST -> {
            val plId = item.targetKey.toLongOrNull() ?: -1L
            PlaylistCollageArtwork(
                items = playlistCoverMap[plId].orEmpty(),
                playlistName = displayTitle,
                cornerRadius = 8.dp,
                modifier = Modifier.size(size)
            )
        }
        HomeShortcutKind.MIX -> {
            PlaylistCollageArtwork(
                items = mixCoverMap[item.targetKey].orEmpty(),
                playlistName = displayTitle,
                cornerRadius = 8.dp,
                modifier = Modifier.size(size)
            )
        }
        else -> {
            val icon = when (item.kind) {
                HomeShortcutKind.LAST_TRACK -> AppIcons.MusicNote
                HomeShortcutKind.LAST_PAGE -> AppIcons.History
                HomeShortcutKind.SMART_PLAYLIST -> AppIcons.AutoAwesome
                HomeShortcutKind.FOLDER -> AppIcons.Folder
                HomeShortcutKind.GENRE -> AppIcons.Category
                HomeShortcutKind.YEAR -> AppIcons.CalendarToday
                HomeShortcutKind.TOOL -> when (item.targetKey) {
                    "harmony", "vibe_builder" -> AppIcons.Tune
                    "trimmer" -> AppIcons.ContentCut
                    "merger" -> AppIcons.MergeType
                    "eq" -> AppIcons.Equalizer
                    "insights" -> AppIcons.BarChart
                    "tag_fixer" -> Icons.Default.Edit
                    "lyric_fetcher" -> AppIcons.Lyrics
                    "dedup" -> AppIcons.ContentCopy
                    else -> AppIcons.Build
                }
                HomeShortcutKind.ACTION -> when (item.targetKey) {
                    "shuffle_albums" -> AppIcons.Album
                    "lossless" -> AppIcons.HighQuality
                    "unplayed" -> AppIcons.Bolt
                    "shuffle_favorites" -> Icons.Default.Favorite
                    "smart_lists" -> AppIcons.AutoAwesome
                    else -> AppIcons.Shuffle
                }
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colors.primary.copy(alpha = if (ext.isDark) 0.18f else 0.12f),
                elevation = 0.dp,
                modifier = Modifier.size(size)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colors.primary,
                        modifier = Modifier.size(size * 0.52f)
                    )
                }
            }
        }
    }
}

@Composable
internal fun ShortcutPickerDialog(
    activeShortcutIds: Set<String>,
    playlists: List<com.example.data.db.PlaylistWithCount>,
    smartPlaylists: List<com.example.data.db.SmartPlaylistEntity>,
    albums: List<AlbumSummary>,
    artists: List<ArtistSummary>,
    genres: List<com.example.data.db.GenreSummary>,
    folders: List<com.example.data.db.FolderSummary>,
    years: List<com.example.data.db.YearSummary>,
    mixes: List<com.example.core.model.GeneratedSmartMix>,
    playlistCoverMap: Map<Long, List<PlaylistCoverTuple>>,
    mixCoverMap: Map<String, List<PlaylistCoverTuple>>,
    onConfirmAdd: (List<HomeShortcutItem>) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val focusManager = LocalFocusManager.current
    val stripUrls = LocalDisplayTextPrefs.current.stripUrlsFromTags
    val context = LocalContext.current
    val devOverridesVersion by AdaptivePerformanceMonitor.developerOverridesVersion.collectAsStateWithLifecycle()
    val vocalRemoverSupported = remember(context, devOverridesVersion) { isVocalRemoverSupportedDevice(context) }

    val tabs = ShortcutPickerTab.entries
    var selectedTabIdx by remember { mutableIntStateOf(ShortcutPickerTab.PLAYLISTS.ordinal) }
    val activeTab = tabs[selectedTabIdx.coerceIn(0, tabs.lastIndex)]
    var query by remember { mutableStateOf("") }
    var searchAllCategories by remember { mutableStateOf(false) }
    var focusSearchTrigger by remember { mutableIntStateOf(0) }
    val searchFocusRequester = remember { FocusRequester() }
    val normalizedQuery = remember(query) { TextNormalizer.normalizeForSearch(query.trim()) }
    var pendingSelections by remember { mutableStateOf<Map<String, HomeShortcutItem>>(emptyMap()) }
    val listState = rememberLazyListState()

    LaunchedEffect(focusSearchTrigger) {
        if (focusSearchTrigger > 0) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(activeTab, searchAllCategories) {
        listState.scrollToItem(0)
    }

    data class ShortcutCandidate(
        val item: HomeShortcutItem,
        val subtitle: String,
        val tabLabel: String,
        val searchKey: String,
        val alreadyOnHome: Boolean,
        val albumSummary: AlbumSummary? = null,
        val artistSummary: ArtistSummary? = null
    )

    val allCandidates = remember(
        playlists,
        albums,
        artists,
        mixes,
        smartPlaylists,
        genres,
        folders,
        years,
        stripUrls,
        vocalRemoverSupported,
        activeShortcutIds
    ) {
        fun buildCandidate(
            tabLabel: String,
            kind: HomeShortcutKind,
            title: String,
            targetKey: String,
            subtitle: String,
            extraMeta: String = "",
            albumSummary: AlbumSummary? = null,
            artistSummary: ArtistSummary? = null
        ): ShortcutCandidate {
            val id = HomeShortcutSorter.shortcutId(kind, targetKey)
            return ShortcutCandidate(
                item = HomeShortcutItem(
                    id = id,
                    kind = kind,
                    title = title,
                    targetKey = targetKey,
                    extraMeta = extraMeta,
                    isUserAdded = true
                ),
                subtitle = subtitle,
                tabLabel = tabLabel,
                searchKey = TextNormalizer.normalizeForSearch("$title $subtitle $tabLabel"),
                alreadyOnHome = id in activeShortcutIds,
                albumSummary = albumSummary,
                artistSummary = artistSummary
            )
        }

        val byTab = linkedMapOf<ShortcutPickerTab, List<ShortcutCandidate>>()
        byTab[ShortcutPickerTab.PLAYLISTS] = playlists.map { pl ->
            buildCandidate(
                tabLabel = "Playlist",
                kind = HomeShortcutKind.PLAYLIST,
                title = pl.name,
                targetKey = pl.id.toString(),
                subtitle = "${pl.trackCount} tracks • ${TextNormalizer.formatDuration(pl.totalDurationMs)}"
            )
        }
        byTab[ShortcutPickerTab.ALBUMS] = albums.map { alb ->
            buildCandidate(
                tabLabel = "Album",
                kind = HomeShortcutKind.ALBUM,
                title = cleanDisplayTag(alb.album, stripUrls),
                targetKey = "${alb.album}||${alb.albumArtist}",
                subtitle = buildString {
                    append(cleanDisplayTag(alb.albumArtist, stripUrls))
                    append(" • ${alb.trackCount} tracks")
                    if (alb.year > 0) append(" • ${alb.year}")
                },
                extraMeta = cleanDisplayTag(alb.albumArtist, stripUrls),
                albumSummary = alb
            )
        }
        byTab[ShortcutPickerTab.ARTISTS] = artists.map { art ->
            buildCandidate(
                tabLabel = "Artist",
                kind = HomeShortcutKind.ARTIST,
                title = cleanDisplayTag(art.artist, stripUrls),
                targetKey = art.artist,
                subtitle = "${art.albumCount} albums • ${art.trackCount} tracks",
                artistSummary = art
            )
        }
        byTab[ShortcutPickerTab.MIXES] = mixes.map { mix ->
            buildCandidate(
                tabLabel = "Mix",
                kind = HomeShortcutKind.MIX,
                title = mix.title,
                targetKey = mix.id,
                subtitle = "${mix.trackIds.size} tracks • ${mix.subtitle}",
                extraMeta = mix.badge
            )
        }
        byTab[ShortcutPickerTab.SMART_LISTS] = smartPlaylists.map { sp ->
            buildCandidate(
                tabLabel = "Smart List",
                kind = HomeShortcutKind.SMART_PLAYLIST,
                title = sp.name,
                targetKey = sp.id.toString(),
                subtitle = sp.description.ifBlank { "Dynamic rule-based playlist" }
            )
        }
        byTab[ShortcutPickerTab.GENRES] = genres.map { g ->
            buildCandidate(
                tabLabel = "Genre",
                kind = HomeShortcutKind.GENRE,
                title = cleanDisplayTag(g.genre, stripUrls),
                targetKey = g.genre,
                subtitle = "${g.trackCount} tracks • ${TextNormalizer.formatDuration(g.totalDurationMs)}"
            )
        }
        byTab[ShortcutPickerTab.FOLDERS] = folders.map { f ->
            buildCandidate(
                tabLabel = "Folder",
                kind = HomeShortcutKind.FOLDER,
                title = f.folderName,
                targetKey = f.folderPath,
                subtitle = "${f.trackCount} tracks • ${f.folderPath}"
            )
        }
        byTab[ShortcutPickerTab.YEARS] = years.map { y ->
            buildCandidate(
                tabLabel = "Year",
                kind = HomeShortcutKind.YEAR,
                title = y.year.toString(),
                targetKey = y.year.toString(),
                subtitle = "${y.trackCount} tracks"
            )
        }
        byTab[ShortcutPickerTab.TOOLS] = buildList {
            add(buildCandidate("Tool", HomeShortcutKind.TOOL, "Harmony", "harmony", "Vibe mood, Camelot key & BPM builder"))
            if (vocalRemoverSupported) {
                add(buildCandidate("Tool", HomeShortcutKind.TOOL, "Vocal Remover", "vocal_remover", "Real-time AI & spectral vocal removal"))
            }
            add(buildCandidate("Tool", HomeShortcutKind.TOOL, "Audio Trimmer", "trimmer", "Cut lossless clips & ringtones"))
            add(buildCandidate("Tool", HomeShortcutKind.TOOL, "Audio Merger", "merger", "Join multiple audio tracks"))
            add(buildCandidate("Tool", HomeShortcutKind.TOOL, "Equalizer", "eq", "10-band EQ & bass boost"))
            add(buildCandidate("Tool", HomeShortcutKind.TOOL, "Stats & Insights", "insights", "Listening habits & trends"))
            add(buildCandidate("Tool", HomeShortcutKind.TOOL, "Tag Fixer", "tag_fixer", "Batch match & repair metadata"))
            add(buildCandidate("Tool", HomeShortcutKind.TOOL, "Lyric Fetcher", "lyric_fetcher", "Fetch synced .lrc & plain lyrics"))
            add(buildCandidate("Tool", HomeShortcutKind.TOOL, "Duplicate Finder", "dedup", "Scan & review duplicate tracks"))
            add(buildCandidate("Tool", HomeShortcutKind.TOOL, "Library Tools", "tools_hub", "All audio & metadata utilities"))
        }
        byTab[ShortcutPickerTab.ACTIONS] = listOf(
            buildCandidate("Action", HomeShortcutKind.ACTION, "Shuffle Albums", "shuffle_albums", "Shuffle through full albums"),
            buildCandidate("Action", HomeShortcutKind.ACTION, "Hi-Res / Lossless", "lossless", "Play FLAC, ALAC & hi-res tracks"),
            buildCandidate("Action", HomeShortcutKind.ACTION, "Unplayed", "unplayed", "Discover unheard tracks"),
            buildCandidate("Action", HomeShortcutKind.ACTION, "Shuffle Favorites", "shuffle_favorites", "Shuffle your liked songs"),
            buildCandidate("Action", HomeShortcutKind.ACTION, "Smart Lists", "smart_lists", "Open dynamic smart views")
        )
        byTab
    }

    val allFlatCandidates = remember(allCandidates) {
        allCandidates.values.flatten()
    }
    val candidateById = remember(allFlatCandidates) {
        allFlatCandidates.associateBy { it.item.id }
    }

    val baseCandidatesForView = remember(activeTab, searchAllCategories, allCandidates, allFlatCandidates, pendingSelections, candidateById) {
        when {
            searchAllCategories -> allFlatCandidates
            activeTab == ShortcutPickerTab.SELECTED -> pendingSelections.keys.mapNotNull { candidateById[it] }
            else -> allCandidates[activeTab].orEmpty()
        }
    }

    val filteredCandidates = remember(baseCandidatesForView, normalizedQuery) {
        if (normalizedQuery.isBlank()) {
            baseCandidatesForView
        } else {
            baseCandidatesForView.filter { cand -> cand.searchKey.contains(normalizedQuery) }
        }
    }

    fun toggleCandidate(candidate: ShortcutCandidate) {
        val id = candidate.item.id
        pendingSelections = if (id in pendingSelections) {
            pendingSelections - id
        } else {
            pendingSelections + (id to candidate.item)
        }
    }

    val tabLabels = remember(pendingSelections.size) {
        tabs.map { tab ->
            if (tab == ShortcutPickerTab.SELECTED && pendingSelections.isNotEmpty()) {
                "Selected (${pendingSelections.size})"
            } else {
                tab.label
            }
        }
    }
    val tabTags = remember {
        tabs.mapIndexed { idx, tab ->
            if (tab == ShortcutPickerTab.SELECTED) "shortcut_picker_tab_selected"
            else "shortcut_picker_tab_$idx"
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        ConfigureFullScreenEdgeToEdgeDialogWindow(isDarkTheme = ext.isDark)
        val insets = rememberFullScreenDialogInsetsData()
        BackHandler(onBack = onDismiss)

        Surface(
            color = MaterialTheme.colors.background,
            modifier = Modifier
                .fillMaxSize()
                .testTag("shortcut_picker_screen")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = insets.imeAboveNav)
            ) {
                Surface(
                    color = ext.elevatedSurface,
                    elevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(top = insets.statusTop)) {
                        CadenceAdaptiveTopBar(
                            backgroundColor = Color.Transparent,
                            elevation = 0.dp,
                            title = {
                                Column {
                                    Text(
                                        text = "Add Home Shortcuts",
                                        style = MaterialTheme.typography.h6,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (pendingSelections.isNotEmpty()) {
                                            "${pendingSelections.size} shortcut(s) selected"
                                        } else {
                                            "Pick playlists, albums, artists, mixes & tools"
                                        },
                                        style = MaterialTheme.typography.caption.tabular(),
                                        color = ext.subtleText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = {
                                        focusManager.clearFocus()
                                        onDismiss()
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("shortcut_picker_close_btn")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Close Shortcut Picker")
                                }
                            }
                        )

                        CadenceStringTabStrip(
                            tabs = tabLabels,
                            selectedIndex = selectedTabIdx,
                            onSelectTab = { idx ->
                                selectedTabIdx = idx
                                searchAllCategories = false
                                focusManager.clearFocus()
                            },
                            tabTags = tabTags,
                            backgroundColor = Color.Transparent
                        )
                    }
                }

                CadenceInlineSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = if (searchAllCategories) {
                        "Search playlists, albums, artists, tools..."
                    } else if (activeTab == ShortcutPickerTab.SELECTED) {
                        "Search selected shortcuts..."
                    } else {
                        "Search ${activeTab.label.lowercase()}..."
                    },
                    resultCount = if (query.isNotBlank()) filteredCandidates.size else null,
                    inputTestTag = "shortcut_picker_search",
                    externalFocusRequester = searchFocusRequester
                )

                if (searchAllCategories) {
                    Surface(color = ext.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = CadenceSpacing.lg, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AppIcons.AutoAwesome,
                                contentDescription = null,
                                tint = ext.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "All Categories (${filteredCandidates.size} items)",
                                style = MaterialTheme.typography.caption.tabular(),
                                color = ext.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { searchAllCategories = false },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("shortcut_picker_clear_search_all_btn")
                            ) {
                                SingleLineButtonLabel("TAB ONLY", color = ext.onPrimaryContainer)
                            }
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }

                val candidateIds = remember(filteredCandidates) { filteredCandidates.map { it.item.id } }
                val selectedInViewCount = candidateIds.count { it in pendingSelections }
                val allInViewSelected = candidateIds.isNotEmpty() && selectedInViewCount == candidateIds.size

                Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val scopeLabel = if (searchAllCategories) "all categories" else activeTab.label.lowercase()
                        Text(
                            text = if (selectedInViewCount > 0) {
                                "$selectedInViewCount of ${candidateIds.size} selected in $scopeLabel"
                            } else {
                                "${candidateIds.size} items in $scopeLabel"
                            },
                            style = MaterialTheme.typography.caption.tabular(),
                            color = ext.subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (filteredCandidates.isEmpty()) {
                        EmptyStateView(
                            title = if (activeTab == ShortcutPickerTab.SELECTED && !searchAllCategories && normalizedQuery.isBlank()) {
                                "No Shortcuts Selected"
                            } else if (searchAllCategories) {
                                "No Shortcuts Found"
                            } else {
                                "No ${activeTab.label} Found"
                            },
                            subtitle = when {
                                normalizedQuery.isNotBlank() -> "No items match \"$query\"."
                                activeTab == ShortcutPickerTab.SELECTED && !searchAllCategories ->
                                    "Pick playlists, albums, artists, mixes & tools from other tabs or search."
                                else -> "Nothing available in this category yet."
                            },
                            icon = AppIcons.Bookmark
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("shortcut_picker_list"),
                                contentPadding = PaddingValues(bottom = 148.dp)
                            ) {
                                items(filteredCandidates, key = { it.item.id }) { cand ->
                                    val isChecked = cand.item.id in pendingSelections
                                    val trailingLabel = when {
                                        cand.alreadyOnHome && isChecked -> "Update"
                                        cand.alreadyOnHome -> "On Home"
                                        else -> null
                                    }
                                    val showCategoryTag = searchAllCategories || activeTab == ShortcutPickerTab.SELECTED
                                    val resolvedSubtitle = if (showCategoryTag) {
                                        "${cand.tabLabel} • ${cand.subtitle}"
                                    } else {
                                        cand.subtitle
                                    }
                                    if (cand.artistSummary != null) {
                                        ArtistRowItem(
                                            artist = cand.artistSummary,
                                            isSelected = isChecked,
                                            selectionMode = true,
                                            showMoreButton = false,
                                            onToggleSelection = { toggleCandidate(cand) },
                                            onClick = { toggleCandidate(cand) },
                                            onLongClick = { toggleCandidate(cand) },
                                            onMoreClick = {},
                                            trailingExtraContent = if (trailingLabel != null || showCategoryTag) {
                                                {
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = if (trailingLabel != null) ext.primaryContainer else ext.surfaceHigh,
                                                        modifier = Modifier.padding(start = 6.dp)
                                                    ) {
                                                        Text(
                                                            text = trailingLabel ?: cand.tabLabel,
                                                            style = MaterialTheme.typography.overline,
                                                            color = if (trailingLabel != null) ext.onPrimaryContainer else ext.subtleText,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            } else null
                                        )
                                    } else {
                                        CollectionListRow(
                                            title = cand.item.title,
                                            subtitle = resolvedSubtitle,
                                            trailingMeta = trailingLabel,
                                            customLeading = {
                                                ShortcutLeadingVisual(
                                                    item = cand.item,
                                                    albumSummary = cand.albumSummary,
                                                    artistSummary = null,
                                                    playlistCoverMap = playlistCoverMap,
                                                    mixCoverMap = mixCoverMap,
                                                    size = 44.dp
                                                )
                                            },
                                            isSelected = isChecked,
                                            selectionMode = true,
                                            showMoreButton = false,
                                            onToggleSelection = { toggleCandidate(cand) },
                                            onClick = { toggleCandidate(cand) },
                                            onLongClick = { toggleCandidate(cand) }
                                        )
                                    }
                                }
                            }
                            FastScrollLazyListOverlay(
                                listState = listState,
                                itemCount = filteredCandidates.size,
                                labelForIndex = { idx ->
                                    filteredCandidates.getOrNull(idx)?.item?.title?.firstOrNull()?.uppercaseChar()?.toString() ?: "#"
                                }
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp)
                    ) {
                        if (filteredCandidates.isNotEmpty() || pendingSelections.isNotEmpty()) {
                            SelectAllMiniFab(
                                allSelected = allInViewSelected,
                                contentDescription = if (allInViewSelected) "Deselect All in View" else "Select All in View",
                                onToggleSelectAll = {
                                    pendingSelections = if (allInViewSelected) {
                                        pendingSelections - candidateIds.toSet()
                                    } else {
                                        pendingSelections + filteredCandidates.associate { it.item.id to it.item }
                                    }
                                },
                                testTag = "shortcut_picker_select_all_fab"
                            )
                        }
                        SmartSearchMainFab(
                            isActive = searchAllCategories,
                            onClick = {
                                if (!searchAllCategories) {
                                    searchAllCategories = true
                                    focusSearchTrigger++
                                } else if (query.isBlank()) {
                                    searchAllCategories = false
                                } else {
                                    focusSearchTrigger++
                                }
                            },
                            contentDescription = if (searchAllCategories) "Search All Categories Active" else "Search All Categories",
                            testTag = "shortcut_picker_search_fab"
                        )
                    }
                }

                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                Surface(color = ext.elevatedSurface, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = CadenceSpacing.lg,
                                end = CadenceSpacing.lg,
                                top = CadenceSpacing.md,
                                bottom = if (insets.navBottom > 0.dp) insets.navBottom + CadenceSpacing.sm else CadenceSpacing.md
                            ),
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                    ) {
                        OutlinedButton(
                            onClick = {
                                focusManager.clearFocus()
                                onDismiss()
                            },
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
                            onClick = {
                                focusManager.clearFocus()
                                onConfirmAdd(pendingSelections.values.toList())
                            },
                            enabled = pendingSelections.isNotEmpty(),
                            shape = RoundedCornerShape(CadenceRadius.sm),
                            elevation = cadenceButtonElevation(),
                            contentPadding = CadenceButtonDefaults.StandardContentPadding,
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                .testTag("shortcut_picker_confirm_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel(
                                if (pendingSelections.isEmpty()) "ADD SHORTCUTS"
                                else "ADD (${pendingSelections.size})"
                            )
                        }
                    }
                }
            }
        }
    }
}
