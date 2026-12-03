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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.HomeLayoutMode
import com.example.core.model.HomeSectionKey
import com.example.core.model.HomeShortcutItem
import com.example.core.model.HomeShortcutKind
import com.example.core.model.HomeShortcutSorter
import com.example.core.model.NavBarLayoutPreset
import com.example.core.model.NavBarLayoutPresets
import com.example.core.model.NavDestinationKey
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceFilterChip
import com.example.ui.components.DragReorderHandle
import com.example.ui.components.LocalDisplayTextPrefs
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.cadencePressScale
import com.example.ui.components.cleanDisplayTag
import com.example.ui.components.cleanUiTag
import com.example.ui.components.dragReorderItem
import com.example.ui.components.rememberDragReorderListState
import com.example.ui.icons.AppIcons
import com.example.ui.theme.AdaptivePerformanceMonitor
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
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

    val mergedShortcuts = remember(settings.homeShortcuts) {
        HomeShortcutSorter.mergeWithDefaults(settings.homeShortcuts)
    }
    val activeShortcuts = remember(mergedShortcuts) {
        HomeShortcutSorter.sortActiveShortcuts(mergedShortcuts)
    }
    val removedShortcuts = remember(mergedShortcuts) {
        mergedShortcuts.filter { it.isRemoved }
    }

    var showAddDialog by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    if (showAddDialog) {
        var selectedKind by remember { mutableStateOf(HomeShortcutKind.PLAYLIST) }
        val selectableKinds = remember {
            listOf(
                HomeShortcutKind.PLAYLIST,
                HomeShortcutKind.ALBUM,
                HomeShortcutKind.ARTIST,
                HomeShortcutKind.SMART_PLAYLIST,
                HomeShortcutKind.GENRE,
                HomeShortcutKind.FOLDER,
                HomeShortcutKind.TOOL
            )
        }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Home Shortcut", style = MaterialTheme.typography.h6) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        selectableKinds.forEach { k ->
                            val label = when (k) {
                                HomeShortcutKind.PLAYLIST -> "Playlist"
                                HomeShortcutKind.ALBUM -> "Album"
                                HomeShortcutKind.ARTIST -> "Artist"
                                HomeShortcutKind.SMART_PLAYLIST -> "Smart List"
                                HomeShortcutKind.GENRE -> "Genre"
                                HomeShortcutKind.FOLDER -> "Folder"
                                HomeShortcutKind.TOOL -> "Tool"
                                else -> k.name
                            }
                            CadenceFilterChip(
                                selected = selectedKind == k,
                                onClick = { selectedKind = k },
                                label = label
                            )
                        }
                    }
                    Spacer(Modifier.height(CadenceSpacing.sm))
                    Divider(color = ext.dividerColor)
                    val stripUrls = LocalDisplayTextPrefs.current.stripUrlsFromTags
                    val shortcutContext = LocalContext.current
                    val devOverridesVersion by AdaptivePerformanceMonitor.developerOverridesVersion.collectAsStateWithLifecycle()
                    val vocalRemoverSupported = remember(shortcutContext, devOverridesVersion) { isVocalRemoverSupportedDevice(shortcutContext) }
                    val entries: List<Triple<String, String, String>> = remember(
                        selectedKind,
                        playlists,
                        albums,
                        artists,
                        smartPlaylists,
                        genres,
                        folders,
                        stripUrls,
                        vocalRemoverSupported
                    ) {
                        when (selectedKind) {
                            HomeShortcutKind.PLAYLIST -> playlists.map { Triple(it.name, it.id.toString(), "${it.trackCount} tracks") }
                            HomeShortcutKind.ALBUM -> albums.take(60).map { Triple(cleanDisplayTag(it.album, stripUrls), "${it.album}||${it.albumArtist}", cleanDisplayTag(it.albumArtist, stripUrls)) }
                            HomeShortcutKind.ARTIST -> artists.take(60).map { Triple(cleanDisplayTag(it.artist, stripUrls), it.artist, "${it.trackCount} tracks") }
                            HomeShortcutKind.SMART_PLAYLIST -> smartPlaylists.map { Triple(it.name, it.id.toString(), "Smart playlist") }
                            HomeShortcutKind.GENRE -> genres.take(60).map { Triple(cleanDisplayTag(it.genre, stripUrls), it.genre, "${it.trackCount} tracks") }
                            HomeShortcutKind.FOLDER -> folders.take(60).map { Triple(it.folderName, it.folderPath, "${it.trackCount} tracks") }
                            HomeShortcutKind.TOOL -> buildList {
                                if (vocalRemoverSupported) {
                                    add(Triple("Vocal Remover", "vocal_remover", "Real-time AI & spectral vocal removal"))
                                }
                                add(Triple("Audio Trimmer", "trimmer", "Cut lossless clips & ringtones"))
                                add(Triple("Audio Merger", "merger", "Join multiple audio tracks"))
                                add(Triple("Equalizer", "eq", "10-band EQ & bass boost"))
                                add(Triple("Stats & Insights", "insights", "Listening habits & trends"))
                                add(Triple("Library Tools", "tools_hub", "Deduplicator, tag & lyric tools"))
                            }
                            else -> emptyList()
                        }
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                    ) {
                        if (entries.isEmpty()) {
                            item {
                                Text(
                                    "No items found for this category yet.",
                                    style = MaterialTheme.typography.caption,
                                    color = ext.subtleText,
                                    modifier = Modifier.padding(vertical = CadenceSpacing.md)
                                )
                            }
                        } else {
                            items(entries, key = { "${selectedKind.name}_${it.second}" }) { (title, key, meta) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.addCustomHomeShortcut(selectedKind, title, key, meta)
                                            showAddDialog = false
                                        }
                                        .padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(title, style = MaterialTheme.typography.subtitle2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (meta.isNotBlank()) {
                                            Text(meta, style = MaterialTheme.typography.caption, color = ext.subtleText, maxLines = 1)
                                        }
                                    }
                                    Icon(Icons.Default.Add, contentDescription = "Add", tint = MaterialTheme.colors.primary, modifier = Modifier.size(18.dp))
                                }
                                Divider(color = ext.dividerColor)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddDialog = false }) { SingleLineButtonLabel("CLOSE") }
            }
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
                        onClick = { showAddDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_home_shortcut_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        SingleLineButtonLabel("ADD SHORTCUT")
                    }
                }
                Divider(color = ext.dividerColor)
            }

            item(key = "active_header") {
                FullWidthSectionHeader(
                    title = "Active Shortcuts (${activeShortcuts.size})",
                    modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                )
            }

            items(activeShortcuts, key = { "act_${it.id}" }) { item ->
                val canRemove = item.kind != HomeShortcutKind.LAST_TRACK && item.kind != HomeShortcutKind.LAST_PAGE
                Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = hPad, end = CadenceSpacing.xs, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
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
                                color = ext.subtleText
                            )
                        }
                        IconButton(
                            onClick = { viewModel.togglePinHomeShortcut(item) },
                            modifier = Modifier.size(36.dp)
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
                                modifier = Modifier.size(36.dp)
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
                Divider(color = ext.dividerColor, modifier = Modifier.padding(start = hPad))
            }

            if (removedShortcuts.isNotEmpty()) {
                item(key = "removed_header") {
                    FullWidthSectionHeader(
                        title = "Removed Defaults (${removedShortcuts.size})",
                        modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                    )
                }
                items(removedShortcuts, key = { "rem_${it.id}" }) { item ->
                    Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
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
                    Divider(color = ext.dividerColor)
                }
            }
        }
    }
}
