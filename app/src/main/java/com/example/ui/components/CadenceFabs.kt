package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.Divider
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.model.HomeCreateFabAction
import com.example.core.model.PlayShuffleFabAction
import com.example.core.model.PlayShuffleFabPage
import com.example.core.model.SearchFabAction
import com.example.ui.icons.AppIcons
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme

val LocalOpenFabSettings = staticCompositionLocalOf<(() -> Unit)?> { null }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CadenceEditableFab(
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    iconSize: Dp = 24.dp,
    containerColor: Color = MaterialTheme.colors.primary,
    contentColor: Color = MaterialTheme.colors.onPrimary,
    contextMenuContent: @Composable (dismissMenu: () -> Unit) -> Unit
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val haptic = LocalHapticFeedback.current
    var menuExpanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            shape = CircleShape,
            color = containerColor,
            contentColor = contentColor,
            elevation = if (ext.isLiteSpeed) 0.dp else if (size < 52.dp) 4.dp else 6.dp,
            modifier = Modifier
                .size(size)
                .minimumInteractiveComponentSize()
                .cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
                .clip(CircleShape)
                .combinedClickable(
                    onClick = onClick,
                    onClickLabel = contentDescription,
                    onLongClickLabel = "Edit button action",
                    onLongClick = {
                        if (gesturePrefs.hapticFeedback) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        menuExpanded = true
                    }
                )
                .testTag(testTag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = contentColor,
                    modifier = Modifier.size(iconSize)
                )
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false }
        ) {
            contextMenuContent { menuExpanded = false }
        }
    }
}

@Composable
private fun FabContextMenuHeader(title: String) {
    val ext = LocalCadenceTheme.current
    Text(
        text = title,
        style = MaterialTheme.typography.overline,
        color = ext.subtleText,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(horizontal = CadenceSpacing.md, vertical = 4.dp)
    )
}

@Composable
private fun FabDefaultOptionRow(
    label: String,
    isSelected: Boolean,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    DropdownMenuItem(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colors.primary,
                    modifier = Modifier.size(16.dp)
                )
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = LocalCadenceTheme.current.subtleText,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Spacer(Modifier.size(16.dp))
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = label,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isSelected) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface
            )
        }
    }
}

@Composable
fun PlayShuffleEditableFab(
    page: PlayShuffleFabPage,
    action: PlayShuffleFabAction,
    onExecuteAction: (PlayShuffleFabAction) -> Unit,
    onChangeDefaultAction: (PlayShuffleFabAction) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    useSecondaryStyle: Boolean = false
) {
    if (action == PlayShuffleFabAction.HIDDEN) return

    val ext = LocalCadenceTheme.current
    val openFabSettings = LocalOpenFabSettings.current
    val icon = when (action) {
        PlayShuffleFabAction.PLAY -> Icons.Default.PlayArrow
        PlayShuffleFabAction.SHUFFLE -> AppIcons.Shuffle
        PlayShuffleFabAction.PLAY_NEXT -> AppIcons.SkipNext
        PlayShuffleFabAction.ADD_TO_QUEUE -> AppIcons.QueueMusic
        PlayShuffleFabAction.HIDDEN -> Icons.Default.PlayArrow
    }
    val containerColor = if (useSecondaryStyle) ext.primaryContainer else MaterialTheme.colors.primary
    val contentColor = if (useSecondaryStyle) ext.onPrimaryContainer else MaterialTheme.colors.onPrimary

    CadenceEditableFab(
        icon = icon,
        contentDescription = "${action.label} (${page.label})",
        testTag = "play_shuffle_fab_${page.name.lowercase()}",
        onClick = { onExecuteAction(action) },
        modifier = modifier,
        size = size,
        iconSize = if (size < 52.dp) 22.dp else 24.dp,
        containerColor = containerColor,
        contentColor = contentColor
    ) { dismiss ->
        FabContextMenuHeader("Run Now")
        DropdownMenuItem(onClick = { dismiss(); onExecuteAction(PlayShuffleFabAction.PLAY) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(10.dp))
                Text("Play in Order Now")
            }
        }
        DropdownMenuItem(onClick = { dismiss(); onExecuteAction(PlayShuffleFabAction.SHUFFLE) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(AppIcons.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(10.dp))
                Text("Shuffle Now")
            }
        }
        DropdownMenuItem(onClick = { dismiss(); onExecuteAction(PlayShuffleFabAction.PLAY_NEXT) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(AppIcons.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(10.dp))
                Text("Play Next")
            }
        }
        DropdownMenuItem(onClick = { dismiss(); onExecuteAction(PlayShuffleFabAction.ADD_TO_QUEUE) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(AppIcons.QueueMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(10.dp))
                Text("Add to Queue")
            }
        }

        Divider(color = ext.dividerColor)
        FabContextMenuHeader("${page.label} Tap Action")
        PlayShuffleFabAction.entries.forEach { candidate ->
            val label = if (candidate == PlayShuffleFabAction.HIDDEN) {
                "Hide FAB on ${page.label}"
            } else {
                candidate.label
            }
            FabDefaultOptionRow(
                label = label,
                isSelected = candidate == action,
                onClick = {
                    dismiss()
                    onChangeDefaultAction(candidate)
                }
            )
        }

        if (openFabSettings != null) {
            Divider(color = ext.dividerColor)
            DropdownMenuItem(onClick = { dismiss(); openFabSettings() }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Edit FABs in Settings…", color = MaterialTheme.colors.primary, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
fun HomeCreateEditableFab(
    action: HomeCreateFabAction,
    onCreatePlaylist: () -> Unit,
    onCreateSmartPlaylist: () -> Unit,
    onChangeDefaultAction: (HomeCreateFabAction) -> Unit,
    modifier: Modifier = Modifier
) {
    if (action == HomeCreateFabAction.HIDDEN) return

    val ext = LocalCadenceTheme.current
    val openFabSettings = LocalOpenFabSettings.current
    val icon = when (action) {
        HomeCreateFabAction.CREATE_PLAYLIST -> Icons.Default.Add
        HomeCreateFabAction.CREATE_SMART_PLAYLIST -> AppIcons.AutoFixHigh
        HomeCreateFabAction.HIDDEN -> Icons.Default.Add
    }

    CadenceEditableFab(
        icon = icon,
        contentDescription = action.label,
        testTag = "home_create_playlist_fab",
        onClick = {
            when (action) {
                HomeCreateFabAction.CREATE_PLAYLIST -> onCreatePlaylist()
                HomeCreateFabAction.CREATE_SMART_PLAYLIST -> onCreateSmartPlaylist()
                HomeCreateFabAction.HIDDEN -> Unit
            }
        },
        modifier = modifier
    ) { dismiss ->
        FabContextMenuHeader("Create Now")
        DropdownMenuItem(onClick = { dismiss(); onCreatePlaylist() }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(AppIcons.PlaylistAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(10.dp))
                Text("Open Playlist Creator")
            }
        }
        DropdownMenuItem(onClick = { dismiss(); onCreateSmartPlaylist() }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(AppIcons.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(10.dp))
                Text("Create Smart Playlist")
            }
        }

        Divider(color = ext.dividerColor)
        FabContextMenuHeader("Home + Button Action")
        HomeCreateFabAction.entries.forEach { candidate ->
            val label = if (candidate == HomeCreateFabAction.HIDDEN) "Hide + Button" else candidate.label
            FabDefaultOptionRow(
                label = label,
                isSelected = candidate == action,
                onClick = {
                    dismiss()
                    onChangeDefaultAction(candidate)
                }
            )
        }

        if (openFabSettings != null) {
            Divider(color = ext.dividerColor)
            DropdownMenuItem(onClick = { dismiss(); openFabSettings() }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Edit FABs in Settings…", color = MaterialTheme.colors.primary, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
fun SearchFilterEditableFab(
    action: SearchFabAction,
    hasQuery: Boolean,
    onOpenSmartSearch: () -> Unit,
    onShuffleAction: () -> Unit,
    onClearQuery: () -> Unit,
    onChangeDefaultAction: (SearchFabAction) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    useSecondaryStyle: Boolean = false
) {
    if (action == SearchFabAction.HIDDEN) return

    val ext = LocalCadenceTheme.current
    val openFabSettings = LocalOpenFabSettings.current
    val icon = when (action) {
        SearchFabAction.SMART_SEARCH -> Icons.Default.Search
        SearchFabAction.SHUFFLE_MATCHES -> AppIcons.Shuffle
        SearchFabAction.CLEAR_SEARCH -> Icons.Default.Close
        SearchFabAction.HIDDEN -> Icons.Default.Search
    }
    val containerColor = if (useSecondaryStyle) ext.primaryContainer else MaterialTheme.colors.primary
    val contentColor = if (useSecondaryStyle) ext.onPrimaryContainer else MaterialTheme.colors.onPrimary

    CadenceEditableFab(
        icon = icon,
        contentDescription = action.label,
        testTag = "search_smart_filter_fab",
        onClick = {
            when (action) {
                SearchFabAction.SMART_SEARCH -> onOpenSmartSearch()
                SearchFabAction.SHUFFLE_MATCHES -> onShuffleAction()
                SearchFabAction.CLEAR_SEARCH -> onClearQuery()
                SearchFabAction.HIDDEN -> Unit
            }
        },
        modifier = modifier,
        size = size,
        iconSize = if (size < 52.dp) 20.dp else 24.dp,
        containerColor = containerColor,
        contentColor = contentColor
    ) { dismiss ->
        FabContextMenuHeader("Search Actions")
        DropdownMenuItem(onClick = { dismiss(); onOpenSmartSearch() }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(AppIcons.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(10.dp))
                Text("Open Smart Search Filter")
            }
        }
        DropdownMenuItem(onClick = { dismiss(); onShuffleAction() }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(AppIcons.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(10.dp))
                Text("Shuffle Matches / Library")
            }
        }
        if (hasQuery) {
            DropdownMenuItem(onClick = { dismiss(); onClearQuery() }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Clear Search Query")
                }
            }
        }

        Divider(color = ext.dividerColor)
        FabContextMenuHeader("Search FAB Action")
        SearchFabAction.entries.forEach { candidate ->
            val label = if (candidate == SearchFabAction.HIDDEN) "Hide Search FAB" else candidate.label
            FabDefaultOptionRow(
                label = label,
                isSelected = candidate == action,
                onClick = {
                    dismiss()
                    onChangeDefaultAction(candidate)
                }
            )
        }

        if (openFabSettings != null) {
            Divider(color = ext.dividerColor)
            DropdownMenuItem(onClick = { dismiss(); openFabSettings() }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Edit FABs in Settings…", color = MaterialTheme.colors.primary, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

/**
 * Compact 44dp circular mini FAB (with 48dp accessible touch target) for toggling Select All / Deselect All.
 */
@Composable
fun SelectAllMiniFab(
    allSelected: Boolean,
    onToggleSelectAll: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    contentDescription: String = if (allSelected) "Deselect All" else "Select All"
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val haptic = LocalHapticFeedback.current
    val containerColor = if (allSelected) MaterialTheme.colors.primary else ext.primaryContainer
    val contentColor = if (allSelected) MaterialTheme.colors.onPrimary else ext.onPrimaryContainer

    Surface(
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        elevation = if (ext.isLiteSpeed) 0.dp else 4.dp,
        modifier = modifier
            .size(44.dp)
            .minimumInteractiveComponentSize()
            .cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
            .clip(CircleShape)
            .clickable(
                onClickLabel = contentDescription,
                onClick = {
                    if (gesturePrefs.hapticFeedback) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onToggleSelectAll()
                }
            )
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = AppIcons.SelectAll,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Full-size 56dp main FAB for toggling Select All / Clear Selection in library pickers.
 */
@Composable
fun SelectAllMainFab(
    isClearMode: Boolean,
    onToggleSelectAllOrClear: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    contentDescription: String = if (isClearMode) "Deselect All" else "Select All"
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val haptic = LocalHapticFeedback.current
    val containerColor = if (isClearMode) ext.primaryContainer else MaterialTheme.colors.primary
    val contentColor = if (isClearMode) MaterialTheme.colors.primary else MaterialTheme.colors.onPrimary
    val label = contentDescription

    Surface(
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = if (isClearMode) BorderStroke(1.dp, MaterialTheme.colors.primary) else null,
        elevation = if (ext.isLiteSpeed) 0.dp else 6.dp,
        modifier = modifier
            .size(56.dp)
            .minimumInteractiveComponentSize()
            .cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
            .clip(CircleShape)
            .clickable(
                onClickLabel = label,
                onClick = {
                    if (gesturePrefs.hapticFeedback) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onToggleSelectAllOrClear()
                }
            )
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (isClearMode) Icons.Default.Close else AppIcons.SelectAll,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

/**
 * Compact 44dp mini FAB (with 48dp accessible touch target) for launching or adjusting Smart Search filters.
 */
@Composable
fun SmartSearchMiniFab(
    isActive: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    contentDescription: String = if (isActive) "Edit Smart Search Filter" else "Smart Search"
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val haptic = LocalHapticFeedback.current
    val containerColor = if (isActive) MaterialTheme.colors.primary else ext.primaryContainer
    val contentColor = if (isActive) MaterialTheme.colors.onPrimary else ext.onPrimaryContainer

    Surface(
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        elevation = if (ext.isLiteSpeed) 0.dp else 4.dp,
        modifier = modifier
            .size(44.dp)
            .minimumInteractiveComponentSize()
            .cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
            .clip(CircleShape)
            .clickable(
                onClickLabel = contentDescription,
                onClick = {
                    if (gesturePrefs.hapticFeedback) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onClick()
                }
            )
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Full-size 56dp main FAB for launching or adjusting Smart Search inside library pickers.
 */
@Composable
fun SmartSearchMainFab(
    isActive: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    contentDescription: String = if (isActive) "Edit Smart Search Filter" else "Smart Search"
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val haptic = LocalHapticFeedback.current
    val containerColor = MaterialTheme.colors.primary
    val contentColor = MaterialTheme.colors.onPrimary

    Surface(
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = if (isActive) BorderStroke(2.dp, ext.onPrimaryContainer.copy(alpha = 0.35f)) else null,
        elevation = if (ext.isLiteSpeed) 0.dp else 6.dp,
        modifier = modifier
            .size(56.dp)
            .minimumInteractiveComponentSize()
            .cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
            .clip(CircleShape)
            .clickable(
                onClickLabel = contentDescription,
                onClick = {
                    if (gesturePrefs.hapticFeedback) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onClick()
                }
            )
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}


