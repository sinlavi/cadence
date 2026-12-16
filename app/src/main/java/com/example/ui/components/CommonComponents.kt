package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.ViewGroup
import android.view.WindowManager
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import kotlin.math.abs
import kotlin.math.sign
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.AlertDialog
import androidx.compose.material.BottomNavigation
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Card
import androidx.compose.material.Checkbox
import androidx.compose.material.ChipDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Divider
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.FilterChip
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.LocalMinimumInteractiveComponentEnforcement
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Snackbar
import androidx.compose.material.SnackbarHost
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Surface
import androidx.compose.material.Switch
import androidx.compose.material.TabPosition
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import com.example.player.MusicalKeyInfo
import com.example.ui.icons.AppIcons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.foundation.Canvas
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.PopupProperties
import com.example.core.model.CardAppearance
import com.example.core.model.CollectionSortOption
import com.example.core.model.DoubleTapCoverAction
import com.example.core.model.HomeShortcutItem
import com.example.core.model.HomeShortcutKind
import com.example.core.model.HomeShortcutSorter
import com.example.core.model.LibraryTabKey
import com.example.core.model.MiniPlayerStyle
import com.example.core.model.NavDestinationKey
import com.example.core.model.RatingSystemMode
import com.example.core.model.SortDirection
import com.example.core.model.SortField
import com.example.core.model.ThemeBaseMode
import com.example.core.model.ThemeConfig
import com.example.core.util.TextNormalizer
import com.example.ui.theme.CuratedThemePreset
import com.example.ui.theme.CuratedThemePresets
import com.example.ui.theme.resolvePresetPreviewPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import com.example.data.db.AlbumSummary
import com.example.data.db.ArtistSummary
import com.example.data.db.CustomThemeEntity
import com.example.data.db.FolderSummary
import com.example.data.db.GenreSummary
import com.example.data.db.PlaylistCoverTuple
import com.example.data.db.PlaylistWithCount
import com.example.data.db.SmartPlaylistEntity
import com.example.data.db.TrackEntity
import com.example.data.db.YearSummary
import com.example.data.preferences.AppSettingsSnapshot
import com.example.data.preferences.ScreenSortPreference
import com.example.player.PlaybackProgressState
import com.example.player.SleepTimerMode
import com.example.player.SleepTimerState
import com.example.player.WhiteNoiseEngine
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Placeable
import coil.compose.AsyncImage
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.LocalRatingSystemMode
import com.example.ui.theme.cadenceButtonElevation
import com.example.ui.theme.cadenceSurfaceElevation
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.ArtistArtworkSearchState
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private val HI_RES_ROW_FORMATS = setOf("FLAC", "ALAC", "WAV", "AIFF", "DSD")
private val LOSSLESS_ROW_FORMATS = setOf("FLAC", "ALAC", "WAV", "AIFF", "APE", "DSD")

data class DisplayTextPrefs(
    val stripUrlsFromTags: Boolean = true,
    val splitArtistNames: Boolean = true
)

val LocalDisplayTextPrefs = staticCompositionLocalOf { DisplayTextPrefs() }

@Composable
fun cleanUiTag(raw: String): String {
    val prefs = LocalDisplayTextPrefs.current
    return remember(raw, prefs.stripUrlsFromTags) {
        TextNormalizer.stripUrlsForDisplay(raw, prefs.stripUrlsFromTags)
    }
}

fun cleanDisplayTag(raw: String, stripUrls: Boolean): String =
    TextNormalizer.stripUrlsForDisplay(raw, stripUrls)

sealed interface CollectionSheetTarget {
    data class Album(val album: AlbumSummary) : CollectionSheetTarget
    data class Artist(val artist: ArtistSummary, val isAlbumArtist: Boolean = false) : CollectionSheetTarget
    data class Genre(val genre: GenreSummary) : CollectionSheetTarget
    data class Year(val year: YearSummary) : CollectionSheetTarget
    data class Folder(val folder: FolderSummary) : CollectionSheetTarget
    data class Playlist(val playlist: PlaylistWithCount) : CollectionSheetTarget
    data class SmartPlaylist(val smartPlaylist: SmartPlaylistEntity) : CollectionSheetTarget
}

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun CadenceFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val ext = LocalCadenceTheme.current
    val animateMotion = !(ext.isLiteSpeed || ext.config.reducedMotion)
    val targetBg = if (selected) ext.primaryContainer else ext.tonalSurface
    val targetFg = if (selected) MaterialTheme.colors.primary else ext.subtleText
    val chipBg = if (animateMotion) {
        animateColorAsState(
            targetValue = targetBg,
            animationSpec = tween(160, easing = com.example.ui.theme.CadenceMotion.DecelCurve),
            label = "chip_bg"
        ).value
    } else targetBg
    val chipFg = if (animateMotion) {
        animateColorAsState(
            targetValue = targetFg,
            animationSpec = tween(160, easing = com.example.ui.theme.CadenceMotion.DecelCurve),
            label = "chip_fg"
        ).value
    } else targetFg
    val chipScale = if (animateMotion) {
        animateFloatAsState(
            targetValue = if (selected) 1.02f else 1f,
            animationSpec = com.example.ui.theme.CadenceMotion.crispSpring(),
            label = "chip_scale"
        ).value
    } else 1f
    CompositionLocalProvider(LocalMinimumInteractiveComponentEnforcement provides false) {
        FilterChip(
            selected = selected,
            onClick = onClick,
            border = null,
            colors = ChipDefaults.filterChipColors(
                backgroundColor = chipBg,
                contentColor = chipFg,
                selectedBackgroundColor = chipBg,
                selectedContentColor = chipFg
            ),
            leadingIcon = if (leadingIcon != null) {
                {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else null,
            modifier = modifier.then(
                if (animateMotion) {
                    Modifier.graphicsLayer {
                        scaleX = chipScale
                        scaleY = chipScale
                    }
                } else Modifier
            )
        ) {
            SingleLineButtonLabel(
                text = label,
                style = MaterialTheme.typography.caption.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                )
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterialApi::class)
@Composable
fun TrackListItem(
    track: TrackEntity,
    isPlayingCurrent: Boolean,
    isSelected: Boolean = false,
    selectionMode: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onMoreClick: () -> Unit,
    onToggleFavorite: (() -> Unit)? = null,
    onArtistClick: ((String) -> Unit)? = null,
    onAlbumClick: ((String, String) -> Unit)? = null,
    leadingNumber: String? = null,
    hideArtistInSubtitle: Boolean = false,
    hideAlbumInSubtitle: Boolean = false,
    showDivider: Boolean = true,
    onSwipePlayNext: (() -> Unit)? = null,
    onSwipeAddToQueue: (() -> Unit)? = null,
    subtitleOverride: String? = null,
    statusBadge: String? = null,
    progressFraction: Float? = null,
    isIndeterminateProgress: Boolean = false,
    dimContent: Boolean = false,
    placeholderKind: ArtworkKind = ArtworkKind.TRACK,
    trailingExtraContent: (@Composable RowScope.() -> Unit)? = null,
    showMoreButton: Boolean = true,
    swipeEnabledOverride: Boolean? = null,
    swipeRightActionOverride: RowSwipeAction? = null,
    swipeLeftActionOverride: RowSwipeAction? = null,
    moreMenuContent: (@Composable () -> Unit)? = null,
    moreTestTag: String? = null,
    moreContentDescription: String = "Track actions",
    leadingReorderHandle: (@Composable () -> Unit)? = null,
    trailingReorderHandle: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val ratingMode = LocalRatingSystemMode.current
    val isCompact = LocalIsCompactWidth.current
    val vPad = ext.config.density.rowVerticalPaddingDp.dp
    val hStartPad = when {
        leadingReorderHandle != null -> 0.dp
        selectionMode && isCompact -> CadenceSpacing.sm
        isCompact -> CadenceSpacing.md
        else -> CadenceSpacing.lg
    }
    val hEndPad = if (showMoreButton) CadenceSpacing.xs else CadenceSpacing.md
    val artSize = if (isCompact) 44.dp else 48.dp
    val leadingWidth = if (leadingNumber != null) 28.dp else artSize
    val artGap = when {
        selectionMode && isCompact -> CadenceSpacing.sm
        isCompact -> CadenceSpacing.md
        else -> CadenceSpacing.lg
    }
    val bgColor = when {
        isSelected -> ext.primaryContainer.copy(alpha = 0.55f)
        isPlayingCurrent -> ext.primaryContainer.copy(alpha = 0.25f)
        else -> Color.Transparent
    }
    val dividerColor = ext.dividerColor
    val handleIndent = if (leadingReorderHandle != null) 48.dp else 0.dp
    val indentDp = hStartPad + handleIndent + (if (selectionMode) 30.dp else 0.dp) + leadingWidth + artGap

    val defaultTrackSwipeEnabled = gesturePrefs.swipeTrackRowActions && !selectionMode &&
        (onSwipePlayNext != null || onSwipeAddToQueue != null || onToggleFavorite != null)
    val trackSwipeEnabled = swipeEnabledOverride ?: defaultTrackSwipeEnabled
    val primaryColor = MaterialTheme.colors.primary
    val secondaryColor = MaterialTheme.colors.secondary
    val defaultSwipeRight = remember(trackSwipeEnabled, onSwipePlayNext, primaryColor, ext.primaryContainer) {
        if (trackSwipeEnabled && onSwipePlayNext != null) {
            RowSwipeAction(
                label = "Play Next",
                icon = AppIcons.QueueMusic,
                tintColor = primaryColor,
                backgroundColor = ext.primaryContainer,
                onTrigger = onSwipePlayNext
            )
        } else null
    }
    val defaultSwipeLeft = remember(trackSwipeEnabled, onSwipeAddToQueue, onToggleFavorite, track.isFavorite, secondaryColor, ext.secondaryContainer) {
        when {
            trackSwipeEnabled && onSwipeAddToQueue != null -> RowSwipeAction(
                label = "Add to Queue",
                icon = AppIcons.PlaylistAdd,
                tintColor = secondaryColor,
                backgroundColor = ext.secondaryContainer,
                onTrigger = onSwipeAddToQueue
            )
            trackSwipeEnabled && onToggleFavorite != null -> RowSwipeAction(
                label = if (track.isFavorite) "Unfavorite" else "Favorite",
                icon = if (track.isFavorite) Icons.Default.FavoriteBorder else Icons.Default.Favorite,
                tintColor = secondaryColor,
                backgroundColor = ext.secondaryContainer,
                onTrigger = onToggleFavorite
            )
            else -> null
        }
    }
    val swipeRight = swipeRightActionOverride ?: defaultSwipeRight
    val swipeLeft = swipeLeftActionOverride ?: defaultSwipeLeft

    SwipeableRowContainer(
        enabled = trackSwipeEnabled && (swipeRight != null || swipeLeft != null),
        hapticEnabled = gesturePrefs.hapticFeedback,
        swipeRightAction = swipeRight,
        swipeLeftAction = swipeLeft,
        modifier = modifier
    ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = maxOf(48.dp, artSize + vPad * 2))
            .background(bgColor)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .drawBehind {
                if (showDivider) {
                    val strokePx = 0.6.dp.toPx()
                    val y = size.height - strokePx / 2f
                    drawLine(
                        color = dividerColor,
                        start = Offset(indentDp.toPx(), y),
                        end = Offset(size.width, y),
                        strokeWidth = strokePx
                    )
                }
            }
            .padding(start = hStartPad, end = hEndPad)
            .testTag("track_row_${track.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingReorderHandle != null) {
            leadingReorderHandle()
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(top = vPad, bottom = vPad),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectionMode) {
                CompositionLocalProvider(LocalMinimumInteractiveComponentEnforcement provides false) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { onClick() },
                        modifier = Modifier
                            .padding(end = CadenceSpacing.sm)
                            .size(22.dp)
                    )
                }
            }
            if (leadingNumber != null) {
                Box(
                    modifier = Modifier
                        .width(leadingWidth)
                        .heightIn(min = artSize),
                    contentAlignment = Alignment.Center
                ) {
                    if (isPlayingCurrent) {
                        MiniEqualizerBars(
                            isAnimating = true,
                            color = MaterialTheme.colors.primary
                        )
                    } else {
                        Text(
                            text = leadingNumber,
                            style = MaterialTheme.typography.caption.tabular(),
                            color = ext.subtleText,
                            maxLines = 1
                        )
                    }
                }
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.cadenceSpringBackFocusZoom(
                        enabled = gesturePrefs.pinchCoverFocusZoom,
                        hapticEnabled = gesturePrefs.hapticFeedback
                    )
                ) {
                    TrackArtwork(
                        artworkUri = track.artworkUri,
                        contentUri = track.contentUri,
                        contentDescription = track.title,
                        placeholderKind = placeholderKind,
                        modifier = Modifier.size(artSize)
                    )
                    if (isPlayingCurrent) {
                        Box(
                            modifier = Modifier
                                .size(artSize)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center
                        ) {
                            MiniEqualizerBars(isAnimating = true, color = Color.White)
                        }
                    }
                }
            }
            Spacer(Modifier.width(artGap))
            val stripUrls = LocalDisplayTextPrefs.current.stripUrlsFromTags
            val displayTitle = cleanUiTag(track.title)
            val displayArtist = cleanUiTag(track.artist)
            val displayAlbum = cleanUiTag(track.album)
            Column(modifier = Modifier.weight(1f).widthIn(min = 0.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.subtitle1,
                        fontWeight = if (isPlayingCurrent) FontWeight.SemiBold else FontWeight.Medium,
                        color = when {
                            isPlayingCurrent -> MaterialTheme.colors.primary
                            dimContent -> ext.subtleText
                            else -> MaterialTheme.colors.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Spacer(Modifier.height(3.dp))
                val subText = remember(subtitleOverride, displayArtist, displayAlbum, hideArtistInSubtitle, hideAlbumInSubtitle, stripUrls) {
                    if (!subtitleOverride.isNullOrBlank()) {
                        subtitleOverride
                    } else {
                        val a = if (hideArtistInSubtitle) "" else displayArtist
                        val b = if (hideAlbumInSubtitle) "" else displayAlbum
                        when {
                            a.isNotBlank() && b.isNotBlank() -> "$a • $b"
                            a.isNotBlank() -> a
                            else -> b
                        }
                    }
                }
                if (subText.isNotBlank()) {
                    Text(
                        text = subText,
                        style = MaterialTheme.typography.body2,
                        color = ext.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isIndeterminateProgress) {
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        color = MaterialTheme.colors.primary,
                        backgroundColor = ext.dividerColor,
                        modifier = Modifier.fillMaxWidth().height(2.5.dp)
                    )
                } else if (progressFraction != null) {
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = progressFraction.coerceIn(0f, 1f),
                        color = MaterialTheme.colors.primary,
                        backgroundColor = ext.dividerColor,
                        modifier = Modifier.fillMaxWidth().height(2.5.dp)
                    )
                }
            }
            Spacer(Modifier.width(CadenceSpacing.sm))
            if (!statusBadge.isNullOrBlank()) {
                val isLive = statusBadge.equals("LIVE", ignoreCase = true)
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = if (isLive && isPlayingCurrent) MaterialTheme.colors.primary else ext.tonalSurface,
                    border = if (isLive && isPlayingCurrent) null else BorderStroke(0.5.dp, ext.subtleBorder)
                ) {
                    Text(
                        text = statusBadge,
                        style = MaterialTheme.typography.overline,
                        fontWeight = if (isLive) FontWeight.Bold else FontWeight.Medium,
                        color = if (isLive && isPlayingCurrent) MaterialTheme.colors.onPrimary else MaterialTheme.colors.primary,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
            val qualityBadge = remember(track.format, track.bitDepth, track.sampleRateHz) {
                val fmt = track.format.uppercase()
                when {
                    track.bitDepth >= 24 || track.sampleRateHz >= 88200 -> if (fmt in HI_RES_ROW_FORMATS) "$fmt 24b" else "HI-RES"
                    fmt in LOSSLESS_ROW_FORMATS -> fmt
                    else -> null
                }
            }
            if (qualityBadge != null) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = ext.tonalSurface,
                    border = BorderStroke(0.5.dp, ext.subtleBorder)
                ) {
                    Text(
                        text = qualityBadge,
                        style = MaterialTheme.typography.overline,
                        color = MaterialTheme.colors.primary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
            if (trailingExtraContent != null) {
                trailingExtraContent()
            }
            if (ratingMode == RatingSystemMode.HEARTS && track.isFavorite) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Favorite",
                    tint = MaterialTheme.colors.secondary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
            } else if (ratingMode == RatingSystemMode.STARS && track.rating > 0) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = ext.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "${track.rating} stars",
                            tint = ext.onPrimaryContainer,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = "${track.rating}",
                            style = MaterialTheme.typography.overline.tabular(),
                            color = ext.onPrimaryContainer
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = remember(track.durationMs) { TextNormalizer.formatDuration(track.durationMs) },
                style = MaterialTheme.typography.caption.tabular(),
                color = ext.subtleText,
                maxLines = 1,
                softWrap = false
            )
            if (trailingReorderHandle != null) {
                Spacer(Modifier.width(6.dp))
                trailingReorderHandle()
            }
            if (showMoreButton) {
                Box {
                    IconButton(
                        onClick = onMoreClick,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag(moreTestTag ?: "track_more_${track.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = moreContentDescription,
                            tint = ext.subtleText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    moreMenuContent?.invoke()
                }
            }
        }
    }
    }
}

@Composable
fun InlineArtistAlbumMeta(
    artist: String,
    album: String,
    albumArtist: String,
    clickableLinks: Boolean = true,
    onArtistClick: ((String) -> Unit)? = null,
    onAlbumClick: ((String, String) -> Unit)? = null,
    textStyle: TextStyle = MaterialTheme.typography.body2,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val displayArtist = cleanUiTag(artist)
    val displayAlbum = cleanUiTag(album)
    val showArtist = displayArtist.isNotBlank()
    val showAlbum = displayAlbum.isNotBlank()
    if (!showArtist && !showAlbum) return

    if (showArtist && !showAlbum) {
        Text(
            text = displayArtist,
            style = textStyle,
            color = if (clickableLinks && onArtistClick != null) MaterialTheme.colors.primary else ext.subtleText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier.then(
                if (clickableLinks && onArtistClick != null) {
                    Modifier.clickable { onArtistClick(artist) }
                } else Modifier
            )
        )
        return
    }
    if (!showArtist && showAlbum) {
        Text(
            text = displayAlbum,
            style = textStyle,
            color = if (clickableLinks && onAlbumClick != null) MaterialTheme.colors.primary else ext.subtleText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier.then(
                if (clickableLinks && onAlbumClick != null) {
                    Modifier.clickable { onAlbumClick(album, albumArtist) }
                } else Modifier
            )
        )
        return
    }

    Layout(
        modifier = modifier,
        content = {
            Text(
                text = displayArtist,
                style = textStyle,
                color = ext.subtleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (clickableLinks && onArtistClick != null) {
                    Modifier.clickable { onArtistClick(artist) }
                } else Modifier
            )
            Text(
                text = " • ",
                style = textStyle,
                color = ext.subtleText,
                maxLines = 1
            )
            Text(
                text = displayAlbum,
                style = textStyle,
                color = ext.subtleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (clickableLinks && onAlbumClick != null) {
                    Modifier.clickable { onAlbumClick(album, albumArtist) }
                } else Modifier
            )
        }
    ) { measurables, constraints ->
        val maxW = constraints.maxWidth
        val loose = constraints.copy(minWidth = 0)
        val sepPlaceable = measurables[1].measure(loose)
        val avail = (maxW - sepPlaceable.width).coerceAtLeast(0)

        val artistNatural = measurables[0].maxIntrinsicWidth(constraints.maxHeight)
        val albumNatural = measurables[2].maxIntrinsicWidth(constraints.maxHeight)

        val (artistMax, albumMax) = if (artistNatural + albumNatural <= avail) {
            artistNatural to albumNatural
        } else {
            val half = avail / 2
            when {
                artistNatural <= half -> artistNatural to (avail - artistNatural)
                albumNatural <= half -> (avail - albumNatural) to albumNatural
                else -> half to (avail - half)
            }
        }

        val artistPlaceable = measurables[0].measure(Constraints(maxWidth = artistMax.coerceAtLeast(0), maxHeight = constraints.maxHeight))
        val albumPlaceable = measurables[2].measure(Constraints(maxWidth = albumMax.coerceAtLeast(0), maxHeight = constraints.maxHeight))

        val totalWidth = (artistPlaceable.width + sepPlaceable.width + albumPlaceable.width).coerceAtMost(maxW)
        val totalHeight = maxOf(artistPlaceable.height, sepPlaceable.height, albumPlaceable.height)
        layout(totalWidth, totalHeight) {
            var x = 0
            artistPlaceable.placeRelative(x, (totalHeight - artistPlaceable.height) / 2)
            x += artistPlaceable.width
            sepPlaceable.placeRelative(x, (totalHeight - sepPlaceable.height) / 2)
            x += sepPlaceable.width
            albumPlaceable.placeRelative(x, (totalHeight - albumPlaceable.height) / 2)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterialApi::class)
@Composable
fun ArtistRowItem(
    artist: ArtistSummary,
    isSelected: Boolean = false,
    selectionMode: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onMoreClick: () -> Unit,
    showDivider: Boolean = true,
    onSwipePlayNext: (() -> Unit)? = null,
    onSwipeAddToQueue: (() -> Unit)? = null,
    showMoreButton: Boolean = true,
    horizontalPadding: Dp = CadenceSpacing.lg,
    backgroundColor: Color? = null,
    onToggleSelection: (() -> Unit)? = null,
    checkboxTestTag: String? = null,
    trailingExtraContent: (@Composable RowScope.() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val isCompact = LocalIsCompactWidth.current
    val vPad = ext.config.density.rowVerticalPaddingDp.dp
    val hStartPad = if (selectionMode && isCompact) minOf(horizontalPadding, CadenceSpacing.sm) else horizontalPadding
    val hEndPad = if (showMoreButton) CadenceSpacing.xs else CadenceSpacing.md
    val artSize = if (isCompact) 44.dp else 48.dp
    val artGap = if (selectionMode && isCompact) CadenceSpacing.sm else if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val bgColor = backgroundColor ?: if (isSelected) ext.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colors.surface
    val dividerColor = ext.dividerColor
    val indentDp = if (selectionMode) hStartPad + artSize + artGap + 30.dp else hStartPad + artSize + artGap

    val collectionSwipeEnabled = gesturePrefs.swipeCollectionRowActions && !selectionMode &&
        (onSwipePlayNext != null || onSwipeAddToQueue != null)
    val primaryColor = MaterialTheme.colors.primary
    val secondaryColor = MaterialTheme.colors.secondary
    val swipeRight = remember(collectionSwipeEnabled, onSwipePlayNext, primaryColor, ext.primaryContainer) {
        if (collectionSwipeEnabled && onSwipePlayNext != null) {
            RowSwipeAction(
                label = "Play Next",
                icon = AppIcons.QueueMusic,
                tintColor = primaryColor,
                backgroundColor = ext.primaryContainer,
                onTrigger = onSwipePlayNext
            )
        } else null
    }
    val swipeLeft = remember(collectionSwipeEnabled, onSwipeAddToQueue, secondaryColor, ext.secondaryContainer) {
        if (collectionSwipeEnabled && onSwipeAddToQueue != null) {
            RowSwipeAction(
                label = "Add Queue",
                icon = AppIcons.PlaylistAdd,
                tintColor = secondaryColor,
                backgroundColor = ext.secondaryContainer,
                onTrigger = onSwipeAddToQueue
            )
        } else null
    }

    SwipeableRowContainer(
        enabled = collectionSwipeEnabled,
        hapticEnabled = gesturePrefs.hapticFeedback,
        swipeRightAction = swipeRight,
        swipeLeftAction = swipeLeft,
        modifier = modifier
    ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clipToBounds()
            .background(bgColor)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .drawBehind {
                if (showDivider) {
                    val strokePx = 0.6.dp.toPx()
                    val y = size.height - strokePx / 2f
                    drawLine(
                        color = dividerColor,
                        start = Offset(indentDp.toPx(), y),
                        end = Offset(size.width, y),
                        strokeWidth = strokePx
                    )
                }
            }
            .padding(start = hStartPad, end = hEndPad, top = vPad, bottom = vPad),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectionMode) {
            CompositionLocalProvider(LocalMinimumInteractiveComponentEnforcement provides false) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { (onToggleSelection ?: onClick)() },
                    modifier = Modifier
                        .padding(end = CadenceSpacing.sm)
                        .size(22.dp)
                        .then(if (checkboxTestTag != null) Modifier.testTag(checkboxTestTag) else Modifier)
                )
            }
        }
        Box(
            modifier = Modifier.cadenceSpringBackFocusZoom(
                enabled = gesturePrefs.pinchCoverFocusZoom,
                hapticEnabled = gesturePrefs.hapticFeedback
            )
        ) {
            ArtistAvatar(
                artistName = artist.artist,
                artworkUri = artist.artworkUri,
                fallbackContentUri = artist.fallbackContentUri,
                size = artSize
            )
        }
        Spacer(Modifier.width(artGap))
        val artistStatsText = remember(artist.albumCount, artist.trackCount) {
            "${artist.albumCount} albums • ${artist.trackCount} tracks"
        }
        Column(modifier = Modifier.weight(1f).widthIn(min = 0.dp)) {
            Text(
                text = cleanUiTag(artist.artist),
                style = MaterialTheme.typography.subtitle1,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = artistStatsText,
                style = MaterialTheme.typography.body2,
                color = ext.subtleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingExtraContent != null) {
            Spacer(Modifier.width(CadenceSpacing.sm))
            trailingExtraContent.invoke(this)
        }
        if (showMoreButton) {
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "Artist actions for ${artist.artist}",
                    tint = ext.subtleText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ArtistCardGridItem(
    artist: ArtistSummary,
    isSelected: Boolean = false,
    selectionActive: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleCheck: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) ext.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colors.surface,
        border = BorderStroke(0.6.dp, if (isSelected) MaterialTheme.colors.primary else ext.subtleBorder),
        elevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .padding(8.dp)
                    .cadenceSpringBackFocusZoom(
                        enabled = gesturePrefs.pinchCoverFocusZoom,
                        hapticEnabled = gesturePrefs.hapticFeedback
                    ),
                contentAlignment = Alignment.Center
            ) {
                val avatarSize = maxWidth.coerceAtLeast(48.dp)
                ArtistAvatar(
                    artistName = artist.artist,
                    artworkUri = artist.artworkUri,
                    fallbackContentUri = artist.fallbackContentUri,
                    size = avatarSize
                )
                if (selectionActive) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { onToggleCheck() },
                        modifier = Modifier.align(Alignment.TopStart)
                    )
                }
            }
            Divider(color = ext.subtleBorder, thickness = 0.7.dp)
            Row(
                modifier = Modifier
                    .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val cardStatsText = remember(artist.albumCount, artist.trackCount) {
                    "${artist.albumCount} albums • ${artist.trackCount} tracks"
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = cleanUiTag(artist.artist),
                        style = MaterialTheme.typography.subtitle2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = cardStatsText,
                        style = MaterialTheme.typography.caption.tabular(),
                        color = ext.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onMoreClick,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("artist_card_more_${artist.artist}")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Artist actions",
                        tint = ext.subtleText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterialApi::class)
@Composable
fun CollectionListRow(
    title: String,
    subtitle: String,
    trailingMeta: String? = null,
    artworkUri: String? = null,
    fallbackContentUri: String? = null,
    placeholderKind: ArtworkKind = ArtworkKind.TRACK,
    leadingIcon: ImageVector? = null,
    customLeading: (@Composable () -> Unit)? = null,
    badgeText: String? = null,
    isSelected: Boolean = false,
    selectionMode: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onMoreClick: () -> Unit = {},
    showDivider: Boolean = true,
    onSwipePlayNext: (() -> Unit)? = null,
    onSwipeAddToQueue: (() -> Unit)? = null,
    showMoreButton: Boolean = true,
    onToggleSelection: (() -> Unit)? = null,
    checkboxTestTag: String? = null,
    trailingExtraContent: (@Composable RowScope.() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val isCompact = LocalIsCompactWidth.current
    val vPad = ext.config.density.rowVerticalPaddingDp.dp
    val hStartPad = if (isCompact && selectionMode) CadenceSpacing.sm else CadenceSpacing.lg
    val hEndPad = if (showMoreButton) CadenceSpacing.xs else CadenceSpacing.md
    val bgColor = if (isSelected) ext.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colors.surface
    val dividerColor = ext.dividerColor
    val hasArtworkLeading = customLeading != null || artworkUri != null || fallbackContentUri != null
    val indentDp = when {
        hasArtworkLeading -> if (selectionMode) 96.dp else 76.dp
        leadingIcon != null -> if (selectionMode) 80.dp else 56.dp
        else -> 16.dp
    }

    val collectionSwipeEnabled = gesturePrefs.swipeCollectionRowActions && !selectionMode &&
        (onSwipePlayNext != null || onSwipeAddToQueue != null)
    val primaryColor = MaterialTheme.colors.primary
    val secondaryColor = MaterialTheme.colors.secondary
    val swipeRight = remember(collectionSwipeEnabled, onSwipePlayNext, primaryColor, ext.primaryContainer) {
        if (collectionSwipeEnabled && onSwipePlayNext != null) {
            RowSwipeAction(
                label = "Play Next",
                icon = AppIcons.QueueMusic,
                tintColor = primaryColor,
                backgroundColor = ext.primaryContainer,
                onTrigger = onSwipePlayNext
            )
        } else null
    }
    val swipeLeft = remember(collectionSwipeEnabled, onSwipeAddToQueue, secondaryColor, ext.secondaryContainer) {
        if (collectionSwipeEnabled && onSwipeAddToQueue != null) {
            RowSwipeAction(
                label = "Add Queue",
                icon = AppIcons.PlaylistAdd,
                tintColor = secondaryColor,
                backgroundColor = ext.secondaryContainer,
                onTrigger = onSwipeAddToQueue
            )
        } else null
    }

    SwipeableRowContainer(
        enabled = collectionSwipeEnabled,
        hapticEnabled = gesturePrefs.hapticFeedback,
        swipeRightAction = swipeRight,
        swipeLeftAction = swipeLeft,
        modifier = modifier
    ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clipToBounds()
            .background(bgColor)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .drawBehind {
                if (showDivider) {
                    val strokePx = 0.6.dp.toPx()
                    val y = size.height - strokePx / 2f
                    drawLine(
                        color = dividerColor,
                        start = Offset(indentDp.toPx(), y),
                        end = Offset(size.width, y),
                        strokeWidth = strokePx
                    )
                }
            }
            .padding(start = hStartPad, end = hEndPad, top = vPad, bottom = vPad),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectionMode) {
            CompositionLocalProvider(LocalMinimumInteractiveComponentEnforcement provides false) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { (onToggleSelection ?: onClick)() },
                    modifier = Modifier
                        .padding(end = CadenceSpacing.sm)
                        .size(22.dp)
                        .then(if (checkboxTestTag != null) Modifier.testTag(checkboxTestTag) else Modifier)
                )
            }
        }
        when {
            customLeading != null -> {
                customLeading()
                Spacer(Modifier.width(if (isCompact) CadenceSpacing.sm else CadenceSpacing.lg))
            }
            artworkUri != null || fallbackContentUri != null -> {
                Box(
                    modifier = Modifier.cadenceSpringBackFocusZoom(
                        enabled = gesturePrefs.pinchCoverFocusZoom,
                        hapticEnabled = gesturePrefs.hapticFeedback
                    )
                ) {
                    TrackArtwork(
                        artworkUri = artworkUri,
                        contentUri = fallbackContentUri,
                        contentDescription = title,
                        isCircular = placeholderKind == ArtworkKind.ARTIST,
                        cornerRadius = if (placeholderKind == ArtworkKind.ARTIST) 0.dp else 8.dp,
                        placeholderKind = placeholderKind,
                        placeholderSeed = title,
                        modifier = Modifier.size(if (isCompact) 44.dp else 48.dp)
                    )
                }
                Spacer(Modifier.width(if (isCompact) CadenceSpacing.sm else CadenceSpacing.lg))
            }
            leadingIcon != null -> {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colors.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(if (isCompact) CadenceSpacing.sm else CadenceSpacing.lg))
            }
        }
        val displayTitle = cleanUiTag(title)
        val displaySubtitle = cleanUiTag(subtitle)
        Column(modifier = Modifier.weight(1f).widthIn(min = 0.dp)) {
            Text(
                text = displayTitle,
                style = MaterialTheme.typography.subtitle1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (displaySubtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = displaySubtitle,
                    style = MaterialTheme.typography.body2,
                    color = ext.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        val rightMeta = when {
            !badgeText.isNullOrBlank() && !trailingMeta.isNullOrBlank() -> "$badgeText • $trailingMeta"
            !badgeText.isNullOrBlank() -> badgeText
            else -> trailingMeta
        }
        if (!rightMeta.isNullOrBlank()) {
            Spacer(Modifier.width(CadenceSpacing.sm))
            Text(
                text = rightMeta,
                style = MaterialTheme.typography.caption.tabular(),
                color = ext.subtleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = if (isCompact) 96.dp else 132.dp)
            )
        }
        if (trailingExtraContent != null) {
            Spacer(Modifier.width(CadenceSpacing.xs))
            trailingExtraContent()
        }
        if (showMoreButton) {
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "More actions for $title",
                    tint = ext.subtleText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
    }
}

data class BatchActionToolsHandler(
    val onOpenTrimmer: (Long) -> Unit,
    val onOpenMerger: (List<Long>) -> Unit,
    val onToggleFavoriteBatch: (List<TrackEntity>) -> Unit,
    val onExportM3u8: (String, List<TrackEntity>) -> Unit,
    val onShareTracklistText: (List<TrackEntity>) -> Unit,
    val onRequestDeleteTracks: (List<TrackEntity>, onAfterDelete: () -> Unit) -> Unit
)

val LocalBatchActionTools = staticCompositionLocalOf<BatchActionToolsHandler?> { null }

data class BatchActionBarOverlayConfig(
    val key: String,
    val selectedCount: Int,
    val onCancel: () -> Unit,
    val onSelectAll: () -> Unit,
    val onInvertSelection: (() -> Unit)? = null,
    val onPlayNow: (() -> Unit)? = null,
    val onPlayNext: () -> Unit,
    val onAddToQueue: () -> Unit,
    val onAddToPlaylist: (() -> Unit)? = null,
    val onToggleFavorite: (() -> Unit)? = null,
    val onBatchTagEdit: (() -> Unit)? = null,
    val onTrimSelected: (() -> Unit)? = null,
    val onMergeSelected: (() -> Unit)? = null,
    val onExportM3u: (() -> Unit)? = null,
    val onShareTracklistText: (() -> Unit)? = null,
    val onShare: (() -> Unit)? = null,
    val onRemove: (() -> Unit)? = null,
    val removeLabel: String = "Remove",
    val onDelete: (() -> Unit)? = null,
    val showSelectAll: Boolean = true
)

val LocalBatchActionBarSetter = staticCompositionLocalOf<((String, BatchActionBarOverlayConfig?) -> Unit)?> { null }

@Composable
fun RegisterBatchActionBarOverlay(ownerKey: String, config: BatchActionBarOverlayConfig?) {
    val setter = LocalBatchActionBarSetter.current
    if (setter != null) {
        LaunchedEffect(ownerKey, config) {
            setter(ownerKey, config)
        }
        DisposableEffect(ownerKey) {
            onDispose {
                setter(ownerKey, null)
            }
        }
    }
}

@Composable
fun CollectionBatchActionBar(
    selectedCount: Int,
    onCancel: () -> Unit,
    onSelectAll: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onInvertSelection: (() -> Unit)? = null,
    onPlayNow: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    onToggleFavorite: (() -> Unit)? = null,
    onBatchTagEdit: (() -> Unit)? = null,
    onTrimSelected: (() -> Unit)? = null,
    onMergeSelected: (() -> Unit)? = null,
    onExportM3u: (() -> Unit)? = null,
    onShareTracklistText: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    removeLabel: String = "Remove",
    onDelete: (() -> Unit)? = null,
    showSelectAll: Boolean = true,
    includeStatusBarPadding: Boolean = false
) {
    val ext = LocalCadenceTheme.current
    var overflowOpen by remember { mutableStateOf(false) }

    Surface(
        color = ext.primaryContainer,
        contentColor = ext.onPrimaryContainer,
        elevation = if (ext.isLiteSpeed) 0.dp else 4.dp,
        modifier = Modifier.fillMaxWidth().testTag("collection_batch_action_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (includeStatusBarPadding) {
                Spacer(Modifier.statusBarsPadding())
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
            IconButton(
                onClick = onCancel,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("batch_cancel_btn")
            ) {
                Icon(Icons.Default.Close, contentDescription = "Exit Selection", tint = ext.onPrimaryContainer)
            }
            Text(
                text = "$selectedCount selected",
                style = MaterialTheme.typography.subtitle1.tabular(),
                fontWeight = FontWeight.SemiBold,
                color = ext.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (showSelectAll) {
                IconButton(
                    onClick = onSelectAll,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("batch_select_all_btn")
                ) {
                    Icon(AppIcons.SelectAll, contentDescription = "Select All", tint = ext.onPrimaryContainer)
                }
            }
            IconButton(
                onClick = onAddToQueue,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("batch_add_to_queue_btn")
            ) {
                Icon(AppIcons.QueueMusic, contentDescription = "Add to Queue", tint = ext.onPrimaryContainer)
            }
            if (onAddToPlaylist != null) {
                IconButton(
                    onClick = onAddToPlaylist,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("batch_add_to_playlist_btn")
                ) {
                    Icon(AppIcons.PlaylistAdd, contentDescription = "Add to Playlist", tint = ext.onPrimaryContainer)
                }
            }
            if (onRemove != null) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("batch_remove_btn")
                ) {
                    Icon(AppIcons.PlaylistRemove, contentDescription = removeLabel, tint = ext.onPrimaryContainer)
                }
            }
            Box {
                IconButton(
                    onClick = { overflowOpen = true },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("batch_more_btn")
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More batch actions", tint = ext.onPrimaryContainer)
                }
                DropdownMenu(
                    expanded = overflowOpen,
                    onDismissRequest = { overflowOpen = false },
                    modifier = Modifier.testTag("batch_more_menu")
                ) {
                    if (onPlayNow != null) {
                        DropdownMenuItem(onClick = { overflowOpen = false; onPlayNow() }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Play Selected Now")
                        }
                    }
                    DropdownMenuItem(onClick = { overflowOpen = false; onPlayNext() }) {
                        Icon(AppIcons.PlaylistPlay, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Play Next")
                    }
                    DropdownMenuItem(onClick = { overflowOpen = false; onAddToQueue() }) {
                        Icon(AppIcons.QueueMusic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Add to End of Queue")
                    }
                    if (onAddToPlaylist != null) {
                        DropdownMenuItem(onClick = { overflowOpen = false; onAddToPlaylist() }) {
                            Icon(AppIcons.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Add to Playlist")
                        }
                    }
                    if (onToggleFavorite != null) {
                        DropdownMenuItem(onClick = { overflowOpen = false; onToggleFavorite() }) {
                            Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Toggle Favorites")
                        }
                    }
                    if (onBatchTagEdit != null || onTrimSelected != null || onMergeSelected != null) {
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    }
                    if (onBatchTagEdit != null) {
                        DropdownMenuItem(onClick = { overflowOpen = false; onBatchTagEdit() }) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Batch Edit Tags")
                        }
                    }
                    if (onTrimSelected != null) {
                        DropdownMenuItem(onClick = { overflowOpen = false; onTrimSelected() }) {
                            Icon(AppIcons.ContentCut, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Trim Audio Clip")
                        }
                    }
                    if (onMergeSelected != null) {
                        DropdownMenuItem(onClick = { overflowOpen = false; onMergeSelected() }) {
                            Icon(AppIcons.MergeType, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Merge Selected Tracks")
                        }
                    }
                    if (onExportM3u != null || onShareTracklistText != null || onShare != null) {
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    }
                    if (onExportM3u != null) {
                        DropdownMenuItem(onClick = { overflowOpen = false; onExportM3u() }) {
                            Icon(AppIcons.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Export M3U8 Playlist")
                        }
                    }
                    if (onShareTracklistText != null) {
                        DropdownMenuItem(onClick = { overflowOpen = false; onShareTracklistText() }) {
                            Icon(AppIcons.TextFields, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Share Tracklist as Text")
                        }
                    }
                    if (onShare != null) {
                        DropdownMenuItem(onClick = { overflowOpen = false; onShare() }) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Share Audio Files")
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    DropdownMenuItem(onClick = { overflowOpen = false; onSelectAll() }) {
                        Icon(AppIcons.SelectAll, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Select All")
                    }
                    if (onInvertSelection != null) {
                        DropdownMenuItem(onClick = { overflowOpen = false; onInvertSelection() }) {
                            Icon(AppIcons.InvertSelection, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Invert Selection")
                        }
                    }
                    DropdownMenuItem(onClick = { overflowOpen = false; onCancel() }) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Clear Selection")
                    }
                    if (onRemove != null) {
                        DropdownMenuItem(onClick = { overflowOpen = false; onRemove() }) {
                            Icon(AppIcons.PlaylistRemove, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(removeLabel)
                        }
                    }
                    if (onDelete != null) {
                        DropdownMenuItem(onClick = { overflowOpen = false; onDelete() }) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colors.error, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Delete from Device", color = MaterialTheme.colors.error)
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
fun CollectionBatchActionBar(
    config: BatchActionBarOverlayConfig,
    includeStatusBarPadding: Boolean = false
) {
    CollectionBatchActionBar(
        selectedCount = config.selectedCount,
        onCancel = config.onCancel,
        onSelectAll = config.onSelectAll,
        onPlayNext = config.onPlayNext,
        onAddToQueue = config.onAddToQueue,
        onInvertSelection = config.onInvertSelection,
        onPlayNow = config.onPlayNow,
        onAddToPlaylist = config.onAddToPlaylist,
        onToggleFavorite = config.onToggleFavorite,
        onBatchTagEdit = config.onBatchTagEdit,
        onTrimSelected = config.onTrimSelected,
        onMergeSelected = config.onMergeSelected,
        onExportM3u = config.onExportM3u,
        onShareTracklistText = config.onShareTracklistText,
        onShare = config.onShare,
        onRemove = config.onRemove,
        removeLabel = config.removeLabel,
        onDelete = config.onDelete,
        showSelectAll = config.showSelectAll,
        includeStatusBarPadding = includeStatusBarPadding
    )
}

@Composable
private fun MiniPlayerProgressBar(
    progressFlow: StateFlow<PlaybackProgressState>,
    dividerColor: Color
) {
    val progress by progressFlow.collectAsStateWithLifecycle()
    val frac = if (progress.durationMs > 0L) {
        (progress.positionMs.toFloat() / progress.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    LinearProgressIndicator(
        progress = frac,
        modifier = Modifier
            .fillMaxWidth()
            .height(2.5.dp),
        color = MaterialTheme.colors.primary,
        backgroundColor = dividerColor
    )
}

object CadenceButtonDefaults {
    val MinVisualHeight = 38.dp
    val StandardContentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
    val CompactContentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
}

@Composable
fun SingleLineButtonLabel(
    text: String,
    style: TextStyle = MaterialTheme.typography.button,
    color: Color = Color.Unspecified,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = style,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
fun CadenceInlineSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    resultCount: Int? = null,
    onFocusOpenSearch: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    autoFocus: Boolean = false,
    onSubmit: () -> Unit = {},
    inputTestTag: String = "inline_search_bar",
    externalFocusRequester: FocusRequester? = null,
    onFocusChanged: ((Boolean) -> Unit)? = null,
    trailingContent: (@Composable RowScope.() -> Unit)? = null
) {
    val ext = LocalCadenceTheme.current
    val focusManager = LocalFocusManager.current
    val internalFocusRequester = remember { FocusRequester() }
    val focusRequester = externalFocusRequester ?: internalFocusRequester
    var isFocused by remember { mutableStateOf(false) }

    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            focusRequester.requestFocus()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onFocusOpenSearch != null) {
                    Modifier.clickable {
                        focusManager.clearFocus()
                        onFocusOpenSearch()
                    }
                } else Modifier
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = CadenceSpacing.lg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search",
                tint = if (isFocused || query.isNotEmpty()) MaterialTheme.colors.primary else ext.subtleText,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(CadenceSpacing.md))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.body1,
                        color = ext.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (onFocusOpenSearch != null) {
                    Text(
                        text = query,
                        style = MaterialTheme.typography.body1,
                        color = MaterialTheme.colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(inputTestTag)
                    )
                } else {
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.body1.copy(color = MaterialTheme.colors.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colors.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            focusManager.clearFocus()
                            onSubmit()
                        }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .onFocusChanged { state ->
                                isFocused = state.isFocused
                                onFocusChanged?.invoke(state.isFocused)
                            }
                            .testTag(inputTestTag)
                    )
                }
            }
            if (resultCount != null && query.isNotEmpty()) {
                Spacer(Modifier.width(CadenceSpacing.xs))
                Text(
                    text = "$resultCount",
                    style = MaterialTheme.typography.caption.tabular(),
                    color = MaterialTheme.colors.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (onFocusOpenSearch == null && (onClose != null || query.isNotEmpty())) {
                IconButton(
                    onClick = {
                        onQueryChange("")
                        if (onClose != null) {
                            focusManager.clearFocus()
                            onClose()
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(if (onClose != null) "inline_search_close_btn" else "inline_search_clear_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = if (onClose != null) "Close search" else "Clear search",
                        tint = ext.subtleText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (trailingContent != null) {
                Spacer(Modifier.width(CadenceSpacing.xs))
                trailingContent()
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Divider(
                color = if (isFocused) MaterialTheme.colors.primary else ext.dividerColor,
                thickness = if (isFocused) 1.5.dp else 0.75.dp
            )
        }
    }
}

data class HostSystemBarInsets(
    val statusBarTop: Dp = 0.dp,
    val navBarBottom: Dp = 0.dp,
    val imeBottom: Dp = 0.dp,
    val windowTopPx: Int = 0,
    val windowBottomPx: Int = 0,
    val statusBarTopPx: Int = 0,
    val navBarBottomPx: Int = 0,
    val imeBottomPx: Int = 0
)

val LocalHostSystemBarInsets = staticCompositionLocalOf<HostSystemBarInsets?> { null }

class HostSystemBarInsetsState {
    var current: HostSystemBarInsets? by mutableStateOf(null)
}

val LocalHostSystemBarInsetsState = staticCompositionLocalOf<HostSystemBarInsetsState?> { null }

@Composable
fun HostSystemBarInsetsObserver(state: HostSystemBarInsetsState) {
    val insetDensity = LocalDensity.current
    val hostRootView = LocalView.current.rootView
    val hostStatusBarTopPx = maxOf(
        WindowInsets.statusBars.getTop(insetDensity),
        WindowInsets.displayCutout.getTop(insetDensity)
    )
    val hostNavBarBottomPx = WindowInsets.navigationBars.getBottom(insetDensity)
    val hostImeBottomPx = WindowInsets.ime.getBottom(insetDensity)
    val hostStatusBarTop = with(insetDensity) { hostStatusBarTopPx.toDp() }
    val hostNavBarBottom = with(insetDensity) { hostNavBarBottomPx.toDp() }
    val hostImeBottom = with(insetDensity) { hostImeBottomPx.toDp() }
    val hostLoc = remember { IntArray(2) }
    if (hostRootView.isAttachedToWindow && hostRootView.height > 0) {
        hostRootView.getLocationOnScreen(hostLoc)
    } else {
        hostLoc[0] = 0
        hostLoc[1] = 0
    }
    val next = HostSystemBarInsets(
        statusBarTop = hostStatusBarTop,
        navBarBottom = hostNavBarBottom,
        imeBottom = hostImeBottom,
        windowTopPx = hostLoc[1],
        windowBottomPx = hostLoc[1] + hostRootView.height,
        statusBarTopPx = hostStatusBarTopPx,
        navBarBottomPx = hostNavBarBottomPx,
        imeBottomPx = hostImeBottomPx
    )
    if (state.current != next) {
        state.current = next
    }
}

internal data class FullScreenDialogInsets(
    val statusTop: Dp,
    val navBottom: Dp,
    val imeBottom: Dp,
    val bottomWithIme: Dp
) {
    val imeAboveNav: Dp get() = (imeBottom - navBottom).coerceAtLeast(0.dp)
}

@Composable
internal fun ConfigureFullScreenEdgeToEdgeDialogWindow(isDarkTheme: Boolean) {
    val dialogView = LocalView.current
    DisposableEffect(dialogView, isDarkTheme) {
        val win = (dialogView.parent as? DialogWindowProvider)?.window
        if (win != null) {
            runCatching {
                WindowCompat.setDecorFitsSystemWindows(win, false)
                win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                win.setBackgroundDrawableResource(android.R.color.transparent)
                win.addFlags(
                    WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                )
                @Suppress("DEPRECATION")
                win.clearFlags(
                    WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS or
                        WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION or
                        WindowManager.LayoutParams.FLAG_DIM_BEHIND
                )
                @Suppress("DEPRECATION")
                win.statusBarColor = android.graphics.Color.TRANSPARENT
                @Suppress("DEPRECATION")
                win.navigationBarColor = android.graphics.Color.TRANSPARENT
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    win.isNavigationBarContrastEnforced = false
                }
                WindowCompat.getInsetsController(win, win.decorView)?.let { ctrl ->
                    ctrl.isAppearanceLightStatusBars = !isDarkTheme
                    ctrl.isAppearanceLightNavigationBars = !isDarkTheme
                }
                @Suppress("DEPRECATION")
                win.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                ViewCompat.requestApplyInsets(win.decorView)
            }
        }
        onDispose {}
    }
}

@Composable
internal fun rememberFullScreenDialogInsetsData(): FullScreenDialogInsets {
    val density = LocalDensity.current
    val hostInsets = LocalHostSystemBarInsetsState.current?.current ?: LocalHostSystemBarInsets.current
    val dialogView = LocalView.current
    val decorView = remember(dialogView) {
        (dialogView.parent as? DialogWindowProvider)?.window?.decorView ?: dialogView.rootView
    }
    var dialogVerticalBounds by remember(decorView) {
        mutableStateOf<Pair<Int, Int>?>(null)
    }

    DisposableEffect(decorView) {
        fun updateBounds() {
            if (decorView.height > 0 && decorView.isAttachedToWindow) {
                val loc = IntArray(2)
                decorView.getLocationOnScreen(loc)
                val next = loc[1] to (loc[1] + decorView.height)
                if (dialogVerticalBounds != next) {
                    dialogVerticalBounds = next
                }
            }
        }
        updateBounds()
        val listener = android.view.View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            updateBounds()
        }
        decorView.addOnLayoutChangeListener(listener)
        onDispose { decorView.removeOnLayoutChangeListener(listener) }
    }

    val localStatusTopPx = WindowInsets.statusBars.getTop(density)
    val localNavBottomPx = WindowInsets.navigationBars.getBottom(density)
    val localImeBottomPx = WindowInsets.ime.getBottom(density)

    val bounds = dialogVerticalBounds
    val statusTopPx = if (hostInsets != null && bounds != null && hostInsets.windowBottomPx > hostInsets.windowTopPx) {
        ((hostInsets.windowTopPx + hostInsets.statusBarTopPx) - bounds.first).coerceAtLeast(localStatusTopPx)
    } else {
        maxOf(localStatusTopPx, hostInsets?.statusBarTopPx ?: 0)
    }

    val navBottomPx = if (hostInsets != null && bounds != null && hostInsets.windowBottomPx > hostInsets.windowTopPx) {
        val navOcclusionPx = maxOf(hostInsets.navBarBottomPx, localNavBottomPx)
        val safeHostNavBottomPx = hostInsets.windowBottomPx - navOcclusionPx
        maxOf(localNavBottomPx, (bounds.second - safeHostNavBottomPx).coerceAtLeast(0))
    } else {
        maxOf(localNavBottomPx, hostInsets?.navBarBottomPx ?: 0)
    }

    val imeBottomPx = when {
        localImeBottomPx > 0 -> localImeBottomPx
        hostInsets != null && bounds != null && hostInsets.windowBottomPx > hostInsets.windowTopPx && hostInsets.imeBottomPx > 0 -> {
            val safeHostImeBottomPx = hostInsets.windowBottomPx - hostInsets.imeBottomPx
            (bounds.second - safeHostImeBottomPx).coerceAtLeast(0)
        }
        else -> 0
    }

    val bottomWithImePx = maxOf(navBottomPx, imeBottomPx)
    return with(density) {
        FullScreenDialogInsets(
            statusTop = statusTopPx.toDp(),
            navBottom = navBottomPx.toDp(),
            imeBottom = imeBottomPx.toDp(),
            bottomWithIme = bottomWithImePx.toDp()
        )
    }
}

@Composable
internal fun rememberFullScreenDialogSystemInsets(): Pair<Dp, Dp> {
    val insets = rememberFullScreenDialogInsetsData()
    return insets.statusTop to insets.bottomWithIme
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PersistentMiniPlayer(
    track: TrackEntity,
    isPlaying: Boolean,
    isBuffering: Boolean = false,
    progressFlow: StateFlow<PlaybackProgressState>,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: (() -> Unit)? = null,
    onSwipeUp: (() -> Unit)? = null,
    onSwipeUpDragStart: (() -> Unit)? = null,
    onSwipeUpDragDelta: ((Float) -> Unit)? = null,
    onSwipeUpDragEnd: ((Float) -> Unit)? = null,
    onSwipeUpDragEndWithVelocity: ((Float, Float) -> Unit)? = null,
    onSwipeUpDragCancel: (() -> Unit)? = null,
    onSwipeDown: (() -> Unit)? = null,
    onDoubleTapArtwork: (() -> Unit)? = null,
    swipeHorizontalToSkip: Boolean = true,
    onOpenGestureSettings: (() -> Unit)? = null,
    onOpenMiniPlayerSettings: (() -> Unit)? = null,
    onToggleFavorite: (() -> Unit)? = null,
    onSetRating: ((Int) -> Unit)? = null,
    onOpenQueue: (() -> Unit)? = null,
    showArtwork: Boolean = true,
    showFavorite: Boolean = true,
    showPrevious: Boolean = false,
    showPlayPause: Boolean = true,
    showNext: Boolean = true,
    showQueue: Boolean = false,
    canSkip: Boolean = true,
    sleepTimerState: SleepTimerState? = null,
    bufferingLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val style = ext.config.miniPlayerStyle
    val ratingMode = LocalRatingSystemMode.current
    val isCompact = LocalIsCompactWidth.current
    val animationsEnabled = !(ext.isLiteSpeed || ext.config.reducedMotion)
    val swipeAnimationsEnabled = !ext.config.reducedMotion

    val horizontalThresholdPx = with(density) { 76.dp.toPx() }
    val horizontalMaxDragPx = with(density) { 116.dp.toPx() }
    val downMaxDragPx = with(density) { 28.dp.toPx() }
    val swipeOffsetX = remember { Animatable(0f) }
    val swipeOffsetY = remember { Animatable(0f) }
    var lastSwipeDir by remember { mutableIntStateOf(1) }
    var starMenuOpen by remember { mutableStateOf(false) }
    var miniMenuOpen by remember { mutableStateOf(false) }

    val curOnNext by rememberUpdatedState(onNext)
    val curOnPrevious by rememberUpdatedState(onPrevious)
    val curOnSwipeUp by rememberUpdatedState(onSwipeUp)
    val curOnSwipeUpStart by rememberUpdatedState(onSwipeUpDragStart)
    val curOnSwipeUpDelta by rememberUpdatedState(onSwipeUpDragDelta)
    val curOnSwipeUpEnd by rememberUpdatedState(onSwipeUpDragEnd)
    val curOnSwipeUpEndVel by rememberUpdatedState(onSwipeUpDragEndWithVelocity)
    val curOnSwipeUpCancel by rememberUpdatedState(onSwipeUpDragCancel)
    val swipeDownQueueAction = onSwipeDown ?: onOpenQueue
    val curSwipeDownAction by rememberUpdatedState(swipeDownQueueAction)

    val containerModifier = when (style) {
        MiniPlayerStyle.ELEVATED_CARD -> modifier
            .fillMaxWidth()
            .padding(horizontal = CadenceSpacing.md, vertical = CadenceSpacing.xs)
        else -> modifier.fillMaxWidth()
    }

    val shape = when (style) {
        MiniPlayerStyle.ELEVATED_CARD -> RoundedCornerShape(CadenceRadius.md)
        else -> RoundedCornerShape(0.dp)
    }

    val miniBgColor = if (style == MiniPlayerStyle.ELEVATED_CARD) ext.surfaceHigh else ext.tonalSurface
    val effectiveSwipeHorizontalToSkip = swipeHorizontalToSkip && canSkip
    val swipeUpEnabled = onSwipeUp != null || onSwipeUpDragDelta != null
    val swipeDownEnabled = gesturePrefs.miniPlayerSwipeDownQueue && swipeDownQueueAction != null

    val openMiniMenu: () -> Unit = {
        if (gesturePrefs.hapticFeedback) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        miniMenuOpen = true
    }

    Box(
        modifier = containerModifier,
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .then(if (isCompact) Modifier.fillMaxWidth() else Modifier.widthIn(max = 820.dp).fillMaxWidth())
                .pointerInput(
                    swipeUpEnabled,
                    swipeDownEnabled,
                    effectiveSwipeHorizontalToSkip,
                    gesturePrefs.hapticFeedback,
                    swipeAnimationsEnabled,
                    horizontalThresholdPx,
                    horizontalMaxDragPx,
                    downMaxDragPx
                ) {
                    val touchSlop = viewConfiguration.touchSlop
                    val verticalLockSlop = touchSlop * 2.4f
                    awaitEachGesture {
                        val down = awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial
                        )
                        val velocityTracker = VelocityTracker()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)
                        var totalDx = 0f
                        var totalDy = 0f
                        var activeDragX = 0f
                        var activeDragY = 0f
                        var horizontalLocked = false
                        var verticalLocked = false
                        var verticalIsUp = false
                        var crossedHThreshold = false
                        var crossedDownThreshold = false
                        var finishedCleanly = false

                        try {
                            while (true) {
                                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    finishedCleanly = true
                                    if (horizontalLocked || verticalLocked) {
                                        change.consume()
                                    }
                                    val vel = velocityTracker.calculateVelocity()
                                    when {
                                        verticalLocked -> {
                                            if (verticalIsUp && curOnSwipeUpDelta != null) {
                                                if (gesturePrefs.hapticFeedback) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                if (curOnSwipeUpEndVel != null) {
                                                    curOnSwipeUpEndVel?.invoke(totalDy, vel.y)
                                                } else {
                                                    curOnSwipeUpEnd?.invoke(totalDy)
                                                }
                                            } else if (verticalIsUp && curOnSwipeUp != null && (totalDy < -52f || vel.y < -600f)) {
                                                if (gesturePrefs.hapticFeedback) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                }
                                                curOnSwipeUp?.invoke()
                                            } else if (!verticalIsUp && swipeDownEnabled) {
                                                if (totalDy > 52f || vel.y > 600f) {
                                                    if (gesturePrefs.hapticFeedback) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    }
                                                    curSwipeDownAction?.invoke()
                                                }
                                                scope.launch {
                                                    if (!swipeAnimationsEnabled) {
                                                        swipeOffsetY.snapTo(0f)
                                                    } else {
                                                        swipeOffsetY.animateTo(
                                                            targetValue = 0f,
                                                            animationSpec = spring(
                                                                dampingRatio = 0.78f,
                                                                stiffness = Spring.StiffnessMediumLow
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        horizontalLocked -> {
                                            val finalOffset = activeDragX
                                            val triggeredNext = finalOffset <= -horizontalThresholdPx || (vel.x < -750f && finalOffset < -24f)
                                            val triggeredPrev = (finalOffset >= horizontalThresholdPx || (vel.x > 750f && finalOffset > 24f)) && curOnPrevious != null
                                            if (triggeredNext) {
                                                lastSwipeDir = 1
                                                curOnNext()
                                            } else if (triggeredPrev) {
                                                lastSwipeDir = -1
                                                curOnPrevious?.invoke()
                                            }
                                            scope.launch {
                                                if (!swipeAnimationsEnabled) {
                                                    swipeOffsetX.snapTo(0f)
                                                } else {
                                                    swipeOffsetX.animateTo(
                                                        targetValue = 0f,
                                                        animationSpec = spring(
                                                            dampingRatio = 0.78f,
                                                            stiffness = Spring.StiffnessMediumLow
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    break
                                }

                                val delta = change.positionChangeIgnoreConsumed()
                                totalDx += delta.x
                                totalDy += delta.y
                                velocityTracker.addPosition(change.uptimeMillis, change.position)

                                if (!horizontalLocked && !verticalLocked) {
                                    if (event.changes.count { it.pressed } >= 2) {
                                        continue
                                    }
                                    val wantsHorizontal = effectiveSwipeHorizontalToSkip &&
                                        abs(totalDx) > touchSlop &&
                                        abs(totalDx) > abs(totalDy) * 1.1f &&
                                        (totalDx < 0f || curOnPrevious != null)
                                    val wantsVerticalUp = swipeUpEnabled &&
                                        totalDy < -verticalLockSlop &&
                                        abs(totalDy) > abs(totalDx) * 1.65f
                                    val wantsVerticalDown = swipeDownEnabled &&
                                        totalDy > verticalLockSlop &&
                                        abs(totalDy) > abs(totalDx) * 1.65f

                                    when {
                                        wantsHorizontal -> {
                                            horizontalLocked = true
                                            change.consume()
                                            val minX = -horizontalMaxDragPx
                                            val maxX = if (curOnPrevious != null) horizontalMaxDragPx else 0f
                                            activeDragX = totalDx.coerceIn(minX, maxX)
                                            scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                                                if (swipeAnimationsEnabled) {
                                                    swipeOffsetX.snapTo(activeDragX)
                                                }
                                            }
                                        }
                                        wantsVerticalUp -> {
                                            verticalLocked = true
                                            verticalIsUp = true
                                            change.consume()
                                            if (curOnSwipeUpDelta != null) {
                                                curOnSwipeUpStart?.invoke()
                                                curOnSwipeUpDelta?.invoke(totalDy)
                                            }
                                        }
                                        wantsVerticalDown -> {
                                            verticalLocked = true
                                            verticalIsUp = false
                                            change.consume()
                                            activeDragY = (totalDy * 0.42f).coerceIn(0f, downMaxDragPx)
                                            if (swipeAnimationsEnabled) {
                                                scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                                                    swipeOffsetY.snapTo(activeDragY)
                                                }
                                            }
                                        }
                                    }
                                } else if (verticalLocked) {
                                    change.consume()
                                    if (verticalIsUp && curOnSwipeUpDelta != null) {
                                        curOnSwipeUpDelta?.invoke(delta.y)
                                    } else if (!verticalIsUp && swipeDownEnabled) {
                                        activeDragY = (activeDragY + delta.y * 0.42f).coerceIn(0f, downMaxDragPx)
                                        val nowCrossedDown = totalDy > 52f
                                        if (nowCrossedDown && !crossedDownThreshold) {
                                            crossedDownThreshold = true
                                            if (gesturePrefs.hapticFeedback) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        } else if (!nowCrossedDown) {
                                            crossedDownThreshold = false
                                        }
                                        if (swipeAnimationsEnabled) {
                                            val snapTargetY = activeDragY
                                            scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                                                swipeOffsetY.snapTo(snapTargetY)
                                            }
                                        }
                                    }
                                } else if (horizontalLocked) {
                                    change.consume()
                                    val minX = -horizontalMaxDragPx
                                    val maxX = if (curOnPrevious != null) horizontalMaxDragPx else 0f
                                    activeDragX = (activeDragX + delta.x).coerceIn(minX, maxX)
                                    val nowCrossed = abs(activeDragX) >= horizontalThresholdPx
                                    if (nowCrossed && !crossedHThreshold) {
                                        crossedHThreshold = true
                                        if (gesturePrefs.hapticFeedback) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                    } else if (!nowCrossed) {
                                        crossedHThreshold = false
                                    }
                                    if (swipeAnimationsEnabled) {
                                        val snapTarget = activeDragX
                                        scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                                            swipeOffsetX.snapTo(snapTarget)
                                        }
                                    }
                                }
                            }
                        } finally {
                            if (!finishedCleanly) {
                                if (verticalLocked && verticalIsUp && curOnSwipeUpDelta != null) {
                                    curOnSwipeUpCancel?.invoke()
                                }
                                if (verticalLocked && !verticalIsUp && (activeDragY != 0f || swipeOffsetY.value != 0f)) {
                                    scope.launch {
                                        if (!swipeAnimationsEnabled) {
                                            swipeOffsetY.snapTo(0f)
                                        } else {
                                            swipeOffsetY.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(
                                                    dampingRatio = 0.78f,
                                                    stiffness = Spring.StiffnessMediumLow
                                                )
                                            )
                                        }
                                    }
                                }
                                if (horizontalLocked && (activeDragX != 0f || swipeOffsetX.value != 0f)) {
                                    scope.launch {
                                        if (!swipeAnimationsEnabled) {
                                            swipeOffsetX.snapTo(0f)
                                        } else {
                                            swipeOffsetX.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(
                                                    dampingRatio = 0.78f,
                                                    stiffness = Spring.StiffnessMediumLow
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                .testTag("mini_player_bar"),
            shape = shape,
            color = miniBgColor,
            elevation = if (ext.isLiteSpeed) 0.dp else if (style == MiniPlayerStyle.ELEVATED_CARD) 6.dp else 4.dp,
            border = if (style == MiniPlayerStyle.ELEVATED_CARD) BorderStroke(1.dp, ext.subtleBorder) else BorderStroke(0.5.dp, ext.dividerColor)
        ) {
            val isWhiteNoiseLoop = remember(track) { WhiteNoiseEngine.isWhiteNoiseTrack(track) }
            Column {
                if (!isWhiteNoiseLoop) {
                    MiniPlayerProgressBar(
                        progressFlow = progressFlow,
                        dividerColor = ext.dividerColor
                    )
                } else if (style != MiniPlayerStyle.ELEVATED_CARD) {
                    Divider(color = ext.dividerColor, thickness = 0.5.dp)
                }
                val showSwipeReveal by remember(swipeAnimationsEnabled) {
                    derivedStateOf { swipeAnimationsEnabled && abs(swipeOffsetX.value) > 4f }
                }
                val showDownSwipeReveal by remember(swipeAnimationsEnabled, swipeDownEnabled) {
                    derivedStateOf { swipeAnimationsEnabled && swipeDownEnabled && swipeOffsetY.value > 4f }
                }
                val isMiniSwiping by remember(swipeAnimationsEnabled) {
                    derivedStateOf { swipeAnimationsEnabled && (swipeOffsetX.value != 0f || swipeOffsetY.value != 0f) }
                }
                Box(modifier = Modifier.fillMaxWidth().then(if (isMiniSwiping) Modifier.clipToBounds() else Modifier)) {
                    if (showDownSwipeReveal) {
                        val dragY = swipeOffsetY.value
                        val downProgress = (dragY / downMaxDragPx).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(ext.primaryContainer.copy(alpha = 0.22f + 0.58f * downProgress))
                                .padding(top = 4.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                                modifier = Modifier.graphicsLayer {
                                    val s = 0.90f + 0.12f * downProgress
                                    scaleX = s
                                    scaleY = s
                                    alpha = 0.45f + 0.55f * downProgress
                                }
                            ) {
                                Icon(
                                    imageVector = AppIcons.QueueMusic,
                                    contentDescription = "Queue",
                                    tint = MaterialTheme.colors.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Queue",
                                    style = MaterialTheme.typography.caption,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colors.primary
                                )
                            }
                        }
                    }
                    if (showSwipeReveal) {
                        val dragX = swipeOffsetX.value
                        val isRightSwipe = dragX > 0f
                        val progress = (abs(dragX) / horizontalThresholdPx).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(ext.primaryContainer.copy(alpha = 0.25f + 0.65f * progress))
                                .padding(horizontal = CadenceSpacing.lg),
                            contentAlignment = if (isRightSwipe) Alignment.CenterStart else Alignment.CenterEnd
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                                modifier = Modifier.graphicsLayer {
                                    val s = 0.88f + 0.16f * progress
                                    scaleX = s
                                    scaleY = s
                                    alpha = 0.45f + 0.55f * progress
                                }
                            ) {
                                if (isRightSwipe) {
                                    Icon(
                                        imageVector = AppIcons.SkipPrevious,
                                        contentDescription = "Previous",
                                        tint = MaterialTheme.colors.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Previous",
                                        style = MaterialTheme.typography.caption,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colors.primary
                                    )
                                } else {
                                    Text(
                                        text = "Next",
                                        style = MaterialTheme.typography.caption,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colors.primary
                                    )
                                    Icon(
                                        imageVector = AppIcons.SkipNext,
                                        contentDescription = "Next",
                                        tint = MaterialTheme.colors.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isMiniSwiping) {
                                    Modifier.graphicsLayer {
                                        translationX = swipeOffsetX.value
                                        translationY = swipeOffsetY.value
                                    }
                                } else Modifier
                            )
                            .background(miniBgColor)
                            .combinedClickable(
                                onClick = onOpenNowPlaying,
                                onLongClickLabel = "Mini player options",
                                onLongClick = openMiniMenu
                            )
                            .padding(
                                start = CadenceSpacing.lg,
                                end = CadenceSpacing.xs,
                                top = if (style == MiniPlayerStyle.MINIMAL) 6.dp else 8.dp,
                                bottom = if (style == MiniPlayerStyle.MINIMAL) 6.dp else 8.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val trackContent: @Composable (Modifier) -> Unit = { rowMod ->
                            Row(
                                modifier = rowMod,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (showArtwork && style != MiniPlayerStyle.MINIMAL) {
                                    val artDoubleTapAction = onDoubleTapArtwork ?: onTogglePlayPause
                                    Box(
                                        modifier = Modifier
                                            .cadenceSpringBackFocusZoom(
                                                enabled = gesturePrefs.pinchCoverFocusZoom,
                                                hapticEnabled = gesturePrefs.hapticFeedback
                                            )
                                            .combinedClickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = onOpenNowPlaying,
                                                onLongClick = openMiniMenu,
                                                onDoubleClick = if (gesturePrefs.miniPlayerDoubleTapPlayPause) {
                                                    {
                                                        if (gesturePrefs.hapticFeedback) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        }
                                                        artDoubleTapAction()
                                                    }
                                                } else null
                                            )
                                    ) {
                                        TrackArtwork(
                                            artworkUri = track.artworkUri,
                                            contentUri = track.contentUri,
                                            contentDescription = track.title,
                                            cornerRadius = 8.dp,
                                            modifier = Modifier.size(if (isCompact) 42.dp else 44.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(CadenceSpacing.md))
                                }
                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = cleanUiTag(track.title),
                                            style = MaterialTheme.typography.subtitle2,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (sleepTimerState != null && sleepTimerState.mode != SleepTimerMode.OFF) {
                                            Spacer(Modifier.width(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = ext.primaryContainer
                                            ) {
                                                Text(
                                                    text = if (sleepTimerState.remainingMs > 0L) {
                                                        TextNormalizer.formatDuration(sleepTimerState.remainingMs)
                                                    } else {
                                                        "${sleepTimerState.remainingTracks} trk"
                                                    },
                                                    style = MaterialTheme.typography.overline.tabular(),
                                                    color = ext.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    val showLoadingSubtitle = isBuffering && !bufferingLabel.isNullOrBlank()
                                    val miniSubtitle = when {
                                        showLoadingSubtitle -> bufferingLabel
                                        isWhiteNoiseLoop -> "Ambient Loop • Seamless Endless"
                                        else -> cleanUiTag(track.artist)
                                    }
                                    Text(
                                        text = miniSubtitle,
                                        style = MaterialTheme.typography.caption,
                                        color = if (showLoadingSubtitle) MaterialTheme.colors.primary else ext.subtleText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (!animationsEnabled || !swipeAnimationsEnabled) {
                            trackContent(Modifier.weight(1f))
                        } else {
                            AnimatedContent(
                                targetState = track.id,
                                transitionSpec = {
                                    (fadeIn(animationSpec = tween(170, easing = com.example.ui.theme.CadenceMotion.DecelCurve)) +
                                        slideInHorizontally(animationSpec = tween(170, easing = com.example.ui.theme.CadenceMotion.DecelCurve)) {
                                            lastSwipeDir * (it / 8)
                                        })
                                        .togetherWith(
                                            fadeOut(animationSpec = tween(120, easing = com.example.ui.theme.CadenceMotion.StandardCurve)) +
                                                slideOutHorizontally(animationSpec = tween(120, easing = com.example.ui.theme.CadenceMotion.StandardCurve)) {
                                                    -lastSwipeDir * (it / 8)
                                                }
                                        )
                                },
                                label = "mini_track_transition",
                                modifier = Modifier.weight(1f)
                            ) { _ ->
                                trackContent(Modifier.fillMaxWidth())
                            }
                        }

                        if (showFavorite && (onToggleFavorite != null || onSetRating != null)) {
                            if (ratingMode == RatingSystemMode.HEARTS && onToggleFavorite != null) {
                                val targetFavTint = if (track.isFavorite) MaterialTheme.colors.secondary else ext.subtleText
                                val favTint = if (animationsEnabled) {
                                    animateColorAsState(
                                        targetValue = targetFavTint,
                                        animationSpec = tween(180),
                                        label = "mini_fav_tint"
                                    ).value
                                } else {
                                    targetFavTint
                                }
                                val favScale = if (animationsEnabled) {
                                    animateFloatAsState(
                                        targetValue = if (track.isFavorite) 1.12f else 1f,
                                        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
                                        label = "mini_fav_scale"
                                    ).value
                                } else {
                                    1f
                                }
                                IconButton(
                                    onClick = onToggleFavorite,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("mini_favorite")
                                ) {
                                    Icon(
                                        imageVector = if (track.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = if (track.isFavorite) "Remove favorite" else "Favorite",
                                        tint = favTint,
                                        modifier = Modifier
                                            .size(19.dp)
                                            .graphicsLayer {
                                                scaleX = favScale
                                                scaleY = favScale
                                            }
                                    )
                                }
                            } else if (ratingMode == RatingSystemMode.STARS && onSetRating != null) {
                                Box {
                                    IconButton(
                                        onClick = { starMenuOpen = true },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("mini_rating")
                                    ) {
                                        Icon(
                                            imageVector = if (track.rating > 0) Icons.Default.Star else AppIcons.StarBorder,
                                            contentDescription = "Track rating ${track.rating}",
                                            tint = if (track.rating > 0) MaterialTheme.colors.primary else ext.subtleText,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    DropdownMenu(expanded = starMenuOpen, onDismissRequest = { starMenuOpen = false }) {
                                        (0..5).forEach { stars ->
                                            DropdownMenuItem(
                                                onClick = {
                                                    starMenuOpen = false
                                                    onSetRating(stars)
                                                }
                                            ) {
                                                Text(if (stars == 0) "Clear Rating" else "$stars Stars")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (showPrevious && onPrevious != null) {
                            IconButton(
                                onClick = {
                                    lastSwipeDir = -1
                                    onPrevious()
                                },
                                enabled = canSkip,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("mini_previous")
                            ) {
                                Icon(
                                    imageVector = AppIcons.SkipPrevious,
                                    contentDescription = "Previous Track",
                                    tint = if (canSkip) MaterialTheme.colors.onSurface else ext.subtleText.copy(alpha = 0.35f),
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        if (showPlayPause) {
                            val isActiveOrBuffering = isPlaying || isBuffering
                            val targetPlayBg = if (isActiveOrBuffering) MaterialTheme.colors.primary else ext.surfaceHigh
                            val playBg = if (animationsEnabled) {
                                animateColorAsState(
                                    targetValue = targetPlayBg,
                                    animationSpec = tween(180),
                                    label = "mini_play_bg"
                                ).value
                            } else {
                                targetPlayBg
                            }
                            Surface(
                                shape = CircleShape,
                                color = playBg,
                                elevation = if (isActiveOrBuffering && !ext.isLiteSpeed) 2.dp else 0.dp,
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .size(48.dp)
                            ) {
                                IconButton(
                                    onClick = onTogglePlayPause,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("mini_play_pause")
                                ) {
                                    if (isBuffering) {
                                        CircularProgressIndicator(
                                            color = MaterialTheme.colors.onPrimary,
                                            strokeWidth = 2.2.dp,
                                            modifier = Modifier
                                                .size(20.dp)
                                                .testTag("mini_play_buffering_spinner")
                                        )
                                    } else if (animationsEnabled) {
                                        AnimatedContent(
                                            targetState = isPlaying,
                                            transitionSpec = {
                                                (fadeIn(tween(140)) + scaleIn(initialScale = 0.80f, animationSpec = tween(140)))
                                                    .togetherWith(fadeOut(tween(110)) + scaleOut(targetScale = 0.80f, animationSpec = tween(110)))
                                            },
                                            label = "mini_play_icon"
                                        ) { playing ->
                                            Icon(
                                                imageVector = if (playing) AppIcons.Pause else Icons.Default.PlayArrow,
                                                contentDescription = "Play or Pause",
                                                tint = if (playing) MaterialTheme.colors.onPrimary else MaterialTheme.colors.onSurface,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (isPlaying) AppIcons.Pause else Icons.Default.PlayArrow,
                                            contentDescription = "Play or Pause",
                                            tint = if (isPlaying) MaterialTheme.colors.onPrimary else MaterialTheme.colors.onSurface,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (showNext) {
                            IconButton(
                                onClick = {
                                    lastSwipeDir = 1
                                    onNext()
                                },
                                enabled = canSkip,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("mini_next")
                            ) {
                                Icon(
                                    imageVector = AppIcons.SkipNext,
                                    contentDescription = "Next Track",
                                    tint = if (canSkip) MaterialTheme.colors.onSurface else ext.subtleText.copy(alpha = 0.35f),
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        if (showQueue && onOpenQueue != null) {
                            IconButton(
                                onClick = onOpenQueue,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("mini_queue")
                            ) {
                                Icon(
                                    imageVector = AppIcons.QueueMusic,
                                    contentDescription = "Open Queue",
                                    tint = ext.subtleText,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        DropdownMenu(
            expanded = miniMenuOpen,
            onDismissRequest = { miniMenuOpen = false },
            modifier = Modifier.testTag("mini_player_context_menu")
        ) {
            DropdownMenuItem(onClick = { miniMenuOpen = false; onOpenNowPlaying() }) {
                Icon(AppIcons.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("Open Now Playing")
            }
            if (onOpenQueue != null) {
                DropdownMenuItem(onClick = { miniMenuOpen = false; onOpenQueue() }) {
                    Icon(AppIcons.QueueMusic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Open Play Queue")
                }
            }
            DropdownMenuItem(onClick = { miniMenuOpen = false; onTogglePlayPause() }) {
                Icon(if (isPlaying || isBuffering) AppIcons.Pause else Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(if (isBuffering) "Cancel Loading" else if (isPlaying) "Pause" else "Play")
            }
            if (onOpenMiniPlayerSettings != null || onOpenGestureSettings != null) {
                Divider(color = ext.dividerColor)
            }
            if (onOpenMiniPlayerSettings != null) {
                DropdownMenuItem(onClick = { miniMenuOpen = false; onOpenMiniPlayerSettings() }) {
                    Icon(Icons.Default.Settings, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Mini Player Settings…", color = MaterialTheme.colors.primary, fontWeight = FontWeight.SemiBold)
                }
            }
            if (onOpenGestureSettings != null) {
                DropdownMenuItem(onClick = { miniMenuOpen = false; onOpenGestureSettings() }) {
                    Icon(AppIcons.Swipe, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("All UI & Player Gestures…", color = MaterialTheme.colors.primary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun MiniPlayerSettingsScreen(
    settings: AppSettingsSnapshot,
    onUpdateSettings: ((AppSettingsSnapshot) -> AppSettingsSnapshot) -> Unit,
    onUpdateThemeConfig: ((ThemeConfig) -> ThemeConfig) -> Unit,
    onOpenGestureSettings: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    BackHandler(onBack = onBack)
    Surface(
        color = MaterialTheme.colors.background,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("mini_player_settings_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CadenceAdaptiveTopBar(
                elevation = 0.dp,
                modifier = Modifier.cadenceDoubleTapHeaderToTop(
                    enabled = gesturePrefs.doubleTapHeaderScrollTop,
                    hapticEnabled = gesturePrefs.hapticFeedback
                ) { scope.launch { listState.scrollToItem(0) } },
                title = {
                    Text(
                        text = "Mini Player Settings",
                        style = MaterialTheme.typography.h6,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close Mini Player Settings")
                    }
                },
                actions = {
                    TextButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("mini_player_settings_done")
                    ) {
                        SingleLineButtonLabel("DONE", color = MaterialTheme.colors.primary)
                    }
                }
            )
            Divider(color = ext.dividerColor, thickness = 0.6.dp)

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = CadenceSpacing.xxl)
            ) {
                item(key = "mini_style_band") {
                    Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            FullWidthDialogSectionHeader("Style & Layout")
                            SettingsDropdownRow(
                                title = "Mini Player Style",
                                subtitle = "Compact bar finish and visual style",
                                selectedLabel = settings.themeConfig.miniPlayerStyle.label,
                                options = MiniPlayerStyle.entries.map { SettingsOptionItem(it, it.label) },
                                selectedValue = settings.themeConfig.miniPlayerStyle,
                                onSelect = { style -> onUpdateThemeConfig { it.copy(miniPlayerStyle = style) } },
                                icon = AppIcons.Tune
                            )
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Spacer(Modifier.height(CadenceSpacing.sm))
                }

                item(key = "mini_controls_band") {
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            FullWidthDialogSectionHeader("Visible Controls")
                            SettingsSwitchRow(
                                title = "Show Album Artwork",
                                subtitle = "Display square cover thumbnail",
                                checked = settings.miniPlayerShowArtwork,
                                icon = AppIcons.Image,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(miniPlayerShowArtwork = v) } }
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Favorite / Star Button",
                                subtitle = "Quick-score current track from mini bar",
                                checked = settings.miniPlayerShowFavorite,
                                icon = Icons.Default.Favorite,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(miniPlayerShowFavorite = v) } }
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Previous Track Button",
                                subtitle = "Show skip-previous icon",
                                checked = settings.miniPlayerShowPrevious,
                                icon = AppIcons.SkipPrevious,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(miniPlayerShowPrevious = v) } }
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Play / Pause Button",
                                subtitle = "Primary playback toggle icon",
                                checked = settings.miniPlayerShowPlayPause,
                                icon = Icons.Default.PlayArrow,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(miniPlayerShowPlayPause = v) } }
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Next Track Button",
                                subtitle = "Show skip-next icon",
                                checked = settings.miniPlayerShowNext,
                                icon = AppIcons.SkipNext,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(miniPlayerShowNext = v) } }
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Queue Shortcut Button",
                                subtitle = "Open active playback queue directly",
                                checked = settings.miniPlayerShowQueue,
                                icon = AppIcons.QueueMusic,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(miniPlayerShowQueue = v) } }
                            )
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Spacer(Modifier.height(CadenceSpacing.sm))
                }

                item(key = "mini_gestures_band") {
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            FullWidthDialogSectionHeader("Mini Player Gestures")
                            SettingsSwitchRow(
                                title = "Swipe Mini Player Up to Open",
                                subtitle = "Pull up from mini bar to reveal full player",
                                checked = settings.swipeMiniPlayerToOpenNowPlaying,
                                icon = AppIcons.ExpandLess,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(swipeMiniPlayerToOpenNowPlaying = v) } }
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Swipe Left / Right to Skip",
                                subtitle = "Swipe horizontally on mini bar to switch tracks",
                                checked = settings.miniPlayerSwipeHorizontalToSkip,
                                icon = AppIcons.Swipe,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(miniPlayerSwipeHorizontalToSkip = v) } }
                            )
                            if (onOpenGestureSettings != null) {
                                Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                SettingsActionRow(
                                    title = "All UI & Player Gestures…",
                                    subtitle = "Open full-screen gesture customization editor",
                                    icon = AppIcons.Swipe,
                                    onClick = onOpenGestureSettings
                                )
                            }
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }
            }
        }
    }
}

@Composable
fun CadenceCard(
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val bgColor = if (isSelected) ext.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colors.surface
    val cardMod = if (onClick != null) modifier.clickable(onClick = onClick) else modifier

    Surface(
        modifier = cardMod,
        color = bgColor,
        contentColor = MaterialTheme.colors.onSurface,
        elevation = 0.dp
    ) {
        content()
    }
}

@Composable
fun CadenceBrandLogo(
    size: Dp,
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = CircleShape,
    backgroundColor: Color = MaterialTheme.colors.primary,
    contentColor: Color = MaterialTheme.colors.onPrimary,
    elevation: Dp = 0.dp
) {
    Surface(
        shape = shape,
        color = backgroundColor,
        contentColor = contentColor,
        elevation = elevation,
        modifier = modifier.size(size)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = AppIcons.MusicNote,
                contentDescription = "Octave Logo",
                tint = contentColor,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}

@Composable
fun CadenceSectionHeader(
    title: String,
    hPad: Dp = CadenceSpacing.lg,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = hPad, end = CadenceSpacing.xs, top = CadenceSpacing.sm, bottom = CadenceSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.subtitle1,
            color = MaterialTheme.colors.onBackground,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (actionText != null && onAction != null) {
            TextButton(
                onClick = onAction,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                SingleLineButtonLabel(
                    text = actionText,
                    style = MaterialTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CadenceAlbumCard(
    album: AlbumSummary,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    selectionActive: Boolean = false,
    showArtistInSubtitle: Boolean = false,
    showYearInSubtitle: Boolean = true,
    onToggleCheck: (() -> Unit)? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onMoreClick: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val displayAlbum = cleanUiTag(album.album)
    val displayAlbumArtist = cleanUiTag(album.albumArtist)
    val subtitleText = remember(displayAlbumArtist, showArtistInSubtitle, showYearInSubtitle, album.year, album.trackCount) {
        buildString {
            if (showArtistInSubtitle && displayAlbumArtist.isNotBlank()) {
                append(displayAlbumArtist)
                append(" • ")
            } else if (showYearInSubtitle && album.year > 0) {
                append(album.year)
                append(" • ")
            }
            append("${album.trackCount} tracks")
            if (showArtistInSubtitle && showYearInSubtitle && album.year > 0) {
                append(" • ${album.year}")
            }
        }
    }
    val gesturePrefs = LocalGesturePrefs.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) ext.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colors.surface,
        border = BorderStroke(0.6.dp, if (isSelected) MaterialTheme.colors.primary else ext.subtleBorder),
        elevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .cadenceSpringBackFocusZoom(
                        enabled = gesturePrefs.pinchCoverFocusZoom,
                        hapticEnabled = gesturePrefs.hapticFeedback
                    )
            ) {
                TrackArtwork(
                    artworkUri = album.artworkUri,
                    contentUri = album.fallbackContentUri,
                    contentDescription = displayAlbum,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 0.dp
                )
                if (selectionActive && onToggleCheck != null) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { onToggleCheck() },
                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(displayAlbum, style = MaterialTheme.typography.subtitle2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = if (showArtistInSubtitle || showYearInSubtitle) subtitleText else displayAlbumArtist,
                        style = MaterialTheme.typography.caption.tabular(),
                        color = ext.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onMoreClick,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("album_card_more_${album.album}")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Album actions",
                        tint = ext.subtleText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    icon: ImageVector = AppIcons.MusicNote,
    scrollable: Boolean = false,
    minHeight: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val contentBlock: @Composable (Modifier) -> Unit = { colMod ->
        Column(
            modifier = colMod,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = ext.tonalSurface,
                elevation = if (ext.isLiteSpeed) 0.dp else 1.dp,
                border = BorderStroke(0.5.dp, ext.dividerColor)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colors.primary,
                    modifier = Modifier.padding(16.dp).size(32.dp)
                )
            }
            Spacer(Modifier.height(CadenceSpacing.md))
            Text(title, style = MaterialTheme.typography.h6, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.body2,
                color = ext.subtleText,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(CadenceSpacing.lg))
                Button(
                    onClick = onAction,
                    elevation = cadenceButtonElevation(),
                    contentPadding = CadenceButtonDefaults.StandardContentPadding,
                    modifier = Modifier.heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                ) {
                    SingleLineButtonLabel(actionLabel)
                }
            }
        }
    }

    if (scrollable) {
        BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
            val effectiveMinHeight = maxOf(minHeight, maxHeight)
            contentBlock(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = effectiveMinHeight)
                    .padding(horizontal = CadenceSpacing.xl, vertical = CadenceSpacing.lg)
            )
        }
    } else {
        contentBlock(
            modifier
                .fillMaxWidth()
                .then(if (minHeight > 0.dp) Modifier.heightIn(min = minHeight) else Modifier)
                .padding(CadenceSpacing.xxl)
        )
    }
}

@Composable
fun TrackActionsSheet(
    track: TrackEntity,
    onDismiss: () -> Unit,
    onPlayNow: (() -> Unit)? = null,
    onPlayNext: () -> Unit,
    onAddToEnd: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    onToggleFavorite: (() -> Unit)? = null,
    onSetRating: ((Int) -> Unit)? = null,
    onGoToAlbum: () -> Unit,
    onGoToArtist: () -> Unit,
    onOpenTagEditor: () -> Unit,
    onOpenLyrics: () -> Unit,
    onPlaySimilarRadio: (() -> Unit)? = null,
    onOpenHarmonySearch: (() -> Unit)? = null,
    onTrimAudio: (() -> Unit)? = null,
    onMergeAudio: (() -> Unit)? = null,
    onRenameFile: (() -> Unit)? = null,
    onShowFileInfo: () -> Unit,
    onShare: () -> Unit,
    onExcludeFolder: () -> Unit,
    onDelete: () -> Unit,
    onUseCoverColorsAsTheme: (() -> Unit)? = null
) {
    val ext = LocalCadenceTheme.current
    val ratingMode = LocalRatingSystemMode.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(vertical = CadenceSpacing.md)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrackArtwork(
                artworkUri = track.artworkUri,
                contentUri = track.contentUri,
                contentDescription = track.title,
                modifier = Modifier.size(48.dp)
            )
            Spacer(Modifier.width(CadenceSpacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(cleanUiTag(track.title), style = MaterialTheme.typography.subtitle1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${cleanUiTag(track.artist)} • ${cleanUiTag(track.album)}",
                    style = MaterialTheme.typography.caption,
                    color = ext.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Divider(color = ext.dividerColor, modifier = Modifier.padding(vertical = CadenceSpacing.xs))
        if (onPlayNow != null) {
            SheetActionRow(Icons.Default.PlayArrow, "Play Now") { onPlayNow(); onDismiss() }
        }
        SheetActionRow(AppIcons.PlaylistPlay, "Play Next") { onPlayNext(); onDismiss() }
        SheetActionRow(AppIcons.QueueMusic, "Add to Queue") { onAddToEnd(); onDismiss() }
        if (onPlaySimilarRadio != null) {
            SheetActionRow(AppIcons.Radio, "Go to Radio") { onPlaySimilarRadio(); onDismiss() }
        }
        if (onOpenHarmonySearch != null) {
            SheetActionRow(AppIcons.GraphicEq, "Harmony Search") { onOpenHarmonySearch(); onDismiss() }
        }
        SheetActionRow(AppIcons.PlaylistAdd, "Add to Playlist") { onAddToPlaylist(); onDismiss() }
        if (onRemoveFromPlaylist != null) {
            SheetActionRow(AppIcons.PlaylistRemove, "Remove from Playlist") { onRemoveFromPlaylist(); onDismiss() }
        }
        if (onToggleFavorite != null && ratingMode == RatingSystemMode.HEARTS) {
            SheetActionRow(
                icon = if (track.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                label = if (track.isFavorite) "Remove from Favorites" else "Add to Favorites",
                tint = if (track.isFavorite) MaterialTheme.colors.secondary else MaterialTheme.colors.onSurface
            ) {
                onToggleFavorite()
                onDismiss()
            }
        } else if (ratingMode == RatingSystemMode.STARS && onSetRating != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CadenceSpacing.lg, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(CadenceSpacing.lg))
                Text("Rate Track", style = MaterialTheme.typography.body1, modifier = Modifier.weight(1f))
                for (star in 1..5) {
                    IconButton(
                        onClick = {
                            val next = if (track.rating == star) 0 else star
                            onSetRating(next)
                            onDismiss()
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("sheet_rate_star_$star")
                    ) {
                        Icon(
                            imageVector = if (star <= track.rating) Icons.Default.Star else AppIcons.StarBorder,
                            contentDescription = "Rate $star stars",
                            tint = if (star <= track.rating) MaterialTheme.colors.primary else ext.subtleText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        Divider(color = ext.dividerColor, modifier = Modifier.padding(vertical = CadenceSpacing.xs))
        SheetActionRow(AppIcons.Album, "Go to Album") { onGoToAlbum(); onDismiss() }
        SheetActionRow(AppIcons.Person, "Go to Artist") { onGoToArtist(); onDismiss() }
        SheetActionRow(AppIcons.Lyrics, "Lyrics & Sync Studio") { onOpenLyrics(); onDismiss() }
        SheetActionRow(Icons.Default.Edit, "Edit Tags & Artwork") { onOpenTagEditor(); onDismiss() }
        if (onUseCoverColorsAsTheme != null && (!track.artworkUri.isNullOrBlank() || track.hasEmbeddedArtwork)) {
            SheetActionRow(AppIcons.Palette, "Set Cover Colors as Theme") { onUseCoverColorsAsTheme(); onDismiss() }
        }
        if (onTrimAudio != null) {
            SheetActionRow(AppIcons.ContentCut, "Trim Audio") { onTrimAudio(); onDismiss() }
        }
        if (onMergeAudio != null) {
            SheetActionRow(AppIcons.MergeType, "Merge Audio") { onMergeAudio(); onDismiss() }
        }
        if (onRenameFile != null) {
            SheetActionRow(AppIcons.DriveFileRenameOutline, "Rename Audio File") { onRenameFile(); onDismiss() }
        }
        Divider(color = ext.dividerColor, modifier = Modifier.padding(vertical = CadenceSpacing.xs))
        SheetActionRow(Icons.Default.Info, "File & Codec Details") { onShowFileInfo(); onDismiss() }
        SheetActionRow(Icons.Default.Share, "Share Audio File") { onShare(); onDismiss() }
        if (track.folderPath.isNotBlank()) {
            SheetActionRow(AppIcons.FolderOff, "Exclude Folder") { onExcludeFolder(); onDismiss() }
        }
        SheetActionRow(Icons.Default.Delete, "Delete File from Device", tint = MaterialTheme.colors.error) {
            onDelete()
            onDismiss()
        }
    }
}

@Composable
fun CollectionActionsSheet(
    target: CollectionSheetTarget,
    playlistCoverItems: List<PlaylistCoverTuple> = emptyList(),
    onDismiss: () -> Unit,
    onPlayTarget: (CollectionSheetTarget, Boolean) -> Unit,
    onPlayNextTarget: (CollectionSheetTarget) -> Unit,
    onAddToQueueTarget: (CollectionSheetTarget) -> Unit,
    onAddToPlaylistTarget: (CollectionSheetTarget) -> Unit,
    onBatchEditTagsTarget: (CollectionSheetTarget) -> Unit,
    onOpenTarget: (CollectionSheetTarget) -> Unit,
    onRenamePlaylist: (PlaylistWithCount) -> Unit,
    onDuplicatePlaylist: (PlaylistWithCount) -> Unit,
    onExportPlaylist: (PlaylistWithCount) -> Unit,
    onDeletePlaylist: (PlaylistWithCount) -> Unit,
    onEditSmartPlaylist: (SmartPlaylistEntity) -> Unit,
    onDuplicateSmartPlaylist: (SmartPlaylistEntity) -> Unit,
    onDeleteSmartPlaylist: (SmartPlaylistEntity) -> Unit,
    onRescanLibrary: () -> Unit,
    onExcludeFolder: (FolderSummary) -> Unit,
    onMergeAlbumDirect: ((CollectionSheetTarget.Album) -> Unit)? = null,
    onOpenAlbumInMerger: ((CollectionSheetTarget.Album) -> Unit)? = null,
    onEditArtistArtwork: ((CollectionSheetTarget.Artist) -> Unit)? = null,
    isBookmarked: Boolean = false,
    onToggleBookmark: (() -> Unit)? = null,
    onUseCoverColorsAsTheme: ((CollectionSheetTarget) -> Unit)? = null
) {
    val ext = LocalCadenceTheme.current
    val (rawTitle, rawSubtitle, icon) = when (target) {
        is CollectionSheetTarget.Album -> Triple(target.album.album, "${target.album.albumArtist} • ${target.album.trackCount} tracks", AppIcons.Album)
        is CollectionSheetTarget.Artist -> Triple(target.artist.artist, "${target.artist.albumCount} albums • ${target.artist.trackCount} tracks", AppIcons.Person)
        is CollectionSheetTarget.Genre -> Triple(target.genre.genre, "${target.genre.trackCount} tracks • ${TextNormalizer.formatDuration(target.genre.totalDurationMs)}", AppIcons.MusicNote)
        is CollectionSheetTarget.Year -> Triple(target.year.year.toString(), "${target.year.trackCount} tracks", AppIcons.MusicNote)
        is CollectionSheetTarget.Folder -> Triple(target.folder.folderName, "${target.folder.trackCount} tracks • ${target.folder.folderPath}", AppIcons.Folder)
        is CollectionSheetTarget.Playlist -> Triple(target.playlist.name, "${target.playlist.trackCount} tracks • ${TextNormalizer.formatDuration(target.playlist.totalDurationMs)}", AppIcons.PlaylistPlay)
        is CollectionSheetTarget.SmartPlaylist -> Triple(target.smartPlaylist.name, target.smartPlaylist.description.ifBlank { "Dynamic smart rules" }, AppIcons.AutoAwesome)
    }
    val title = cleanUiTag(rawTitle)
    val subtitle = cleanUiTag(rawSubtitle)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(vertical = CadenceSpacing.md)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (target) {
                is CollectionSheetTarget.Album -> TrackArtwork(target.album.artworkUri, target.album.fallbackContentUri, title, Modifier.size(48.dp), cornerRadius = 8.dp)
                is CollectionSheetTarget.Artist -> ArtistAvatar(target.artist.artist, target.artist.artworkUri, target.artist.fallbackContentUri, size = 48.dp)
                is CollectionSheetTarget.Playlist -> PlaylistCollageArtwork(playlistCoverItems, title, Modifier.size(48.dp), cornerRadius = 8.dp)
                else -> Icon(
                    icon,
                    contentDescription = null,
                    tint = ext.subtleText,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.width(CadenceSpacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.subtitle1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.caption, color = ext.subtleText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Divider(color = ext.dividerColor, modifier = Modifier.padding(vertical = CadenceSpacing.xs))

        SheetActionRow(Icons.Default.PlayArrow, "Play") { onPlayTarget(target, false); onDismiss() }
        SheetActionRow(AppIcons.Shuffle, "Shuffle") { onPlayTarget(target, true); onDismiss() }
        SheetActionRow(AppIcons.PlaylistPlay, "Play Next") { onPlayNextTarget(target); onDismiss() }
        SheetActionRow(AppIcons.QueueMusic, "Add to Queue") { onAddToQueueTarget(target); onDismiss() }
        if (target !is CollectionSheetTarget.Playlist) {
            SheetActionRow(AppIcons.PlaylistAdd, "Add to Playlist") { onAddToPlaylistTarget(target); onDismiss() }
        }
        SheetActionRow(AppIcons.FolderOpen, "Open") { onOpenTarget(target); onDismiss() }
        if (onToggleBookmark != null) {
            SheetActionRow(
                icon = if (isBookmarked) AppIcons.Bookmark else AppIcons.BookmarkAdd,
                label = if (isBookmarked) "Remove from Home Shortcuts" else "Add to Home Shortcuts",
                tint = if (isBookmarked) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface
            ) {
                onToggleBookmark()
                onDismiss()
            }
        }
        if (onUseCoverColorsAsTheme != null && (target is CollectionSheetTarget.Album || target is CollectionSheetTarget.Artist || target is CollectionSheetTarget.Playlist)) {
            SheetActionRow(AppIcons.Palette, "Set Cover Colors as Theme") {
                onUseCoverColorsAsTheme(target)
                onDismiss()
            }
        }

        when (target) {
            is CollectionSheetTarget.Album -> {
                Divider(color = ext.dividerColor, modifier = Modifier.padding(vertical = CadenceSpacing.xs))
                if (onMergeAlbumDirect != null) {
                    SheetActionRow(AppIcons.MergeType, "Merge Album into One Track") { onMergeAlbumDirect(target); onDismiss() }
                }
                if (onOpenAlbumInMerger != null) {
                    SheetActionRow(AppIcons.MergeType, "Open in Audio Merger") { onOpenAlbumInMerger(target); onDismiss() }
                }
                SheetActionRow(Icons.Default.Edit, "Batch Edit Track Tags") { onBatchEditTagsTarget(target); onDismiss() }
            }
            is CollectionSheetTarget.Artist -> {
                Divider(color = ext.dividerColor, modifier = Modifier.padding(vertical = CadenceSpacing.xs))
                if (onEditArtistArtwork != null) {
                    SheetActionRow(AppIcons.PhotoLibrary, "Set Artist Artwork") { onEditArtistArtwork(target); onDismiss() }
                }
                SheetActionRow(Icons.Default.Edit, "Batch Edit Track Tags") { onBatchEditTagsTarget(target); onDismiss() }
            }
            is CollectionSheetTarget.Playlist -> {
                Divider(color = ext.dividerColor, modifier = Modifier.padding(vertical = CadenceSpacing.xs))
                SheetActionRow(Icons.Default.Edit, "Rename Playlist") { onRenamePlaylist(target.playlist); onDismiss() }
                SheetActionRow(AppIcons.ContentCopy, "Duplicate Playlist") { onDuplicatePlaylist(target.playlist); onDismiss() }
                SheetActionRow(AppIcons.FileDownload, "Export .M3U8") { onExportPlaylist(target.playlist); onDismiss() }
                SheetActionRow(Icons.Default.Delete, "Delete Playlist", tint = MaterialTheme.colors.error) {
                    onDeletePlaylist(target.playlist); onDismiss()
                }
            }
            is CollectionSheetTarget.SmartPlaylist -> {
                Divider(color = ext.dividerColor, modifier = Modifier.padding(vertical = CadenceSpacing.xs))
                SheetActionRow(Icons.Default.Edit, "Edit Smart Rules") { onEditSmartPlaylist(target.smartPlaylist); onDismiss() }
                SheetActionRow(AppIcons.ContentCopy, "Duplicate Rules") { onDuplicateSmartPlaylist(target.smartPlaylist); onDismiss() }
                if (!target.smartPlaylist.isBuiltIn) {
                    SheetActionRow(Icons.Default.Delete, "Delete Smart Playlist", tint = MaterialTheme.colors.error) {
                        onDeleteSmartPlaylist(target.smartPlaylist); onDismiss()
                    }
                }
            }
            is CollectionSheetTarget.Folder -> {
                Divider(color = ext.dividerColor, modifier = Modifier.padding(vertical = CadenceSpacing.xs))
                SheetActionRow(Icons.Default.Edit, "Batch Edit Track Tags") { onBatchEditTagsTarget(target); onDismiss() }
                SheetActionRow(Icons.Default.Refresh, "Rescan Library") { onRescanLibrary(); onDismiss() }
                SheetActionRow(AppIcons.FolderOff, "Exclude Folder from Library", tint = MaterialTheme.colors.error) {
                    onExcludeFolder(target.folder); onDismiss()
                }
            }
            else -> {
                Divider(color = ext.dividerColor, modifier = Modifier.padding(vertical = CadenceSpacing.xs))
                SheetActionRow(Icons.Default.Edit, "Batch Edit Track Tags") { onBatchEditTagsTarget(target); onDismiss() }
            }
        }
    }
}

@Composable
fun SheetActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colors.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = CadenceSpacing.lg, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(CadenceSpacing.lg))
        Text(label, style = MaterialTheme.typography.body1, color = tint)
    }
}

@Composable
fun CodecInfoDialog(
    track: TrackEntity,
    onDismiss: () -> Unit,
    onUpdatePerTrackVolumeGain: ((Float) -> Unit)? = null,
    monoAudioEnabled: Boolean = false,
    onToggleMonoAudio: ((Boolean) -> Unit)? = null,
    stereoBalance: Float = 0f,
    onChangeStereoBalance: ((Float) -> Unit)? = null
) {
    val ext = LocalCadenceTheme.current
    var gainDraft by remember(track.id, track.perTrackVolumeGain) {
        mutableFloatStateOf(track.perTrackVolumeGain.coerceIn(0.2f, 1.5f))
    }
    var balanceDraft by remember(stereoBalance) {
        mutableFloatStateOf(stereoBalance.coerceIn(-1f, 1f))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Audio File Details") },
        text = {
            val gesturePrefs = LocalGesturePrefs.current
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                InfoRow("Title", cleanUiTag(track.title))
                InfoRow("Artist", cleanUiTag(track.artist))
                InfoRow("Album", cleanUiTag(track.album))
                InfoRow("Format / Codec", "${track.format} (${track.codec})")
                InfoRow("Bitrate", if (track.bitrateKbps > 0) "${track.bitrateKbps} kbps" else "Variable / Unknown")
                InfoRow("Sample Rate", if (track.sampleRateHz > 0) "${track.sampleRateHz} Hz" else "Unknown")
                InfoRow("Bit Depth", if (track.bitDepth > 0) "${track.bitDepth}-bit" else "Standard / Lossy")
                InfoRow("Channels", "${track.channels}")
                InfoRow("Duration", TextNormalizer.formatDuration(track.durationMs))
                InfoRow("File Size", TextNormalizer.formatFileSize(track.fileSizeBytes))
                InfoRow("ReplayGain", track.replayGainTrackDb?.let { "$it dB" } ?: "Not present")
                InfoRow("Plays / Skips", "${track.playCount} plays • ${track.skipCount} skips")
                InfoRow("Location", track.filePath.ifBlank { track.contentUri })

                val keyInfo = remember(track.id, track.musicalKey) {
                    MusicalKeyInfo.parse(track.musicalKey)
                }
                val validBpm = track.bpm.takeIf { it in 35..260 } ?: 0
                if (validBpm > 0 || keyInfo != null) {
                    Divider(modifier = Modifier.padding(vertical = CadenceSpacing.sm), color = ext.dividerColor)
                    Text(
                        "Musical Harmony & Tempo",
                        style = MaterialTheme.typography.subtitle2,
                        modifier = Modifier.testTag("codec_dialog_vibe_header")
                    )
                    InfoRow(
                        "Tempo / Key",
                        buildString {
                            append(if (validBpm > 0) "$validBpm BPM" else "BPM unknown")
                            keyInfo?.let { k ->
                                append(" • ")
                                append(k.displayBadge)
                            }
                        }
                    )
                }

                if (onUpdatePerTrackVolumeGain != null || onToggleMonoAudio != null || onChangeStereoBalance != null) {
                    Divider(modifier = Modifier.padding(vertical = CadenceSpacing.sm), color = ext.dividerColor)
                    Text("Track Gain & Output Controls", style = MaterialTheme.typography.subtitle2)
                }
                if (onUpdatePerTrackVolumeGain != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Track Volume: ${(gainDraft * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.caption.tabular(),
                            modifier = Modifier.weight(1f)
                        )
                        if (abs(gainDraft - 1.0f) > 0.02f) {
                            TextButton(
                                onClick = {
                                    gainDraft = 1.0f
                                    onUpdatePerTrackVolumeGain(1.0f)
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                SingleLineButtonLabel("RESET 100%", style = MaterialTheme.typography.overline)
                            }
                        }
                    }
                    Slider(
                        value = gainDraft,
                        onValueChange = { gainDraft = it },
                        onValueChangeFinished = { onUpdatePerTrackVolumeGain(gainDraft) },
                        valueRange = 0.2f..1.5f,
                        modifier = Modifier.cadenceSliderDoubleTapReset(
                            enabled = gesturePrefs.doubleTapSliderReset,
                            hapticEnabled = gesturePrefs.hapticFeedback
                        ) {
                            gainDraft = 1.0f
                            onUpdatePerTrackVolumeGain(1.0f)
                        }
                    )
                }
                if (onToggleMonoAudio != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleMonoAudio(!monoAudioEnabled) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Mono Audio Output", style = MaterialTheme.typography.body2, modifier = Modifier.weight(1f))
                        Switch(checked = monoAudioEnabled, onCheckedChange = onToggleMonoAudio)
                    }
                }
                if (onChangeStereoBalance != null) {
                    val balLabel = when {
                        balanceDraft < -0.05f -> "L ${((-balanceDraft) * 100).roundToInt()}%"
                        balanceDraft > 0.05f -> "R ${(balanceDraft * 100).roundToInt()}%"
                        else -> "Center"
                    }
                    Text(
                        text = "Stereo Balance: $balLabel",
                        style = MaterialTheme.typography.caption.tabular(),
                        color = ext.subtleText,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Slider(
                        value = balanceDraft,
                        onValueChange = { balanceDraft = it },
                        onValueChangeFinished = { onChangeStereoBalance(balanceDraft) },
                        valueRange = -1f..1f,
                        modifier = Modifier.cadenceSliderDoubleTapReset(
                            enabled = gesturePrefs.doubleTapSliderReset,
                            hapticEnabled = gesturePrefs.hapticFeedback
                        ) {
                            balanceDraft = 0f
                            onChangeStereoBalance(0f)
                        }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { SingleLineButtonLabel("CLOSE") }
        }
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    val ext = LocalCadenceTheme.current
    Column(modifier = Modifier.padding(vertical = CadenceSpacing.xs)) {
        Text(label, style = MaterialTheme.typography.overline, color = ext.subtleText)
        Text(value, style = MaterialTheme.typography.body2)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SortAndFilterDialog(
    current: ScreenSortPreference,
    onApply: (ScreenSortPreference) -> Unit,
    onDismiss: () -> Unit
) {
    var field by remember { mutableStateOf(current.field) }
    var direction by remember { mutableStateOf(current.direction) }
    var filter by remember { mutableStateOf(current.filter) }
    var minDurText by remember { mutableStateOf(current.filter.minDurationSec?.toString().orEmpty()) }
    var maxDurText by remember { mutableStateOf(current.filter.maxDurationSec?.toString().orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sort & Filter Library") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text("Direction", style = MaterialTheme.typography.subtitle2)
                Row(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm), modifier = Modifier.padding(vertical = 6.dp)) {
                    CadenceFilterChip(
                        selected = direction == SortDirection.ASC,
                        onClick = { direction = SortDirection.ASC },
                        label = "Ascending"
                    )
                    CadenceFilterChip(
                        selected = direction == SortDirection.DESC,
                        onClick = { direction = SortDirection.DESC },
                        label = "Descending"
                    )
                }

                Text("Sort By", style = MaterialTheme.typography.subtitle2, modifier = Modifier.padding(top = 8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SortField.entries.forEach { sf ->
                        CadenceFilterChip(
                            selected = field == sf,
                            onClick = { field = sf },
                            label = sf.label
                        )
                    }
                }

                Divider(modifier = Modifier.padding(vertical = 10.dp), color = LocalCadenceTheme.current.dividerColor)
                Text("Quick Filters", style = MaterialTheme.typography.subtitle2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                    CadenceFilterChip(
                        selected = filter.hasLyrics == true,
                        onClick = {
                            filter = filter.copy(hasLyrics = if (filter.hasLyrics == true) null else true)
                        },
                        label = "Has Lyrics"
                    )
                    CadenceFilterChip(
                        selected = filter.hasArtwork == true,
                        onClick = {
                            filter = filter.copy(hasArtwork = if (filter.hasArtwork == true) null else true)
                        },
                        label = "Has Art"
                    )
                    CadenceFilterChip(
                        selected = filter.minRating == 4,
                        onClick = {
                            filter = filter.copy(minRating = if (filter.minRating == 4) null else 4)
                        },
                        label = "Min 4★"
                    )
                }

                Text("Formats", style = MaterialTheme.typography.caption, modifier = Modifier.padding(top = 6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("MP3", "FLAC", "M4A", "OGG", "OPUS", "WAV", "ALAC").forEach { fmt ->
                        val selected = fmt in filter.formats
                        CadenceFilterChip(
                            selected = selected,
                            onClick = {
                                val next = if (selected) filter.formats - fmt else filter.formats + fmt
                                filter = filter.copy(formats = next)
                            },
                            label = fmt
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    OutlinedTextField(
                        value = minDurText,
                        onValueChange = { minDurText = it.filter { c -> c.isDigit() } },
                        label = { Text("Min sec") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxDurText,
                        onValueChange = { maxDurText = it.filter { c -> c.isDigit() } },
                        label = { Text("Max sec") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val updatedFilter = filter.copy(
                    minDurationSec = minDurText.toIntOrNull(),
                    maxDurationSec = maxDurText.toIntOrNull()
                )
                onApply(ScreenSortPreference(field, direction, updatedFilter))
                onDismiss()
            }) { SingleLineButtonLabel("APPLY") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = {
                    onApply(ScreenSortPreference())
                    onDismiss()
                }) { SingleLineButtonLabel("RESET") }
                TextButton(onClick = onDismiss) { SingleLineButtonLabel("CANCEL") }
            }
        }
    )
}

fun suggestDefaultPlaylistName(
    existingNames: Collection<String>,
    baseName: String = "New Playlist"
): String {
    val cleanBase = baseName.trim().ifBlank { "New Playlist" }
    val normalized = existingNames.map { it.trim().lowercase() }.toSet()
    if (cleanBase.lowercase() !in normalized) return cleanBase
    var index = 2
    while (true) {
        val candidate = "$cleanBase $index"
        if (candidate.lowercase() !in normalized) return candidate
        index++
    }
}

@Composable
fun CreatePlaylistDialog(
    existingPlaylistNames: Set<String> = emptySet(),
    nameInputTestTag: String = "new_playlist_name_input",
    descInputTestTag: String = "new_playlist_desc_input",
    confirmButtonTestTag: String = "confirm_create_playlist_btn",
    onCreate: (name: String, description: String) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val accent = MaterialTheme.colors.primary
    val focusManager = LocalFocusManager.current
    val defaultPlaylistName = remember(existingPlaylistNames) {
        suggestDefaultPlaylistName(existingPlaylistNames)
    }

    var name by rememberSaveable { mutableStateOf(defaultPlaylistName) }
    var description by rememberSaveable { mutableStateOf("") }

    val normalizedExisting = remember(existingPlaylistNames) {
        existingPlaylistNames.map { it.trim().lowercase() }.toSet()
    }
    val cleanName = name.trim()
    val duplicateExists = cleanName.isNotEmpty() && cleanName.lowercase() in normalizedExisting
    val canCreate = cleanName.isNotEmpty() && !duplicateExists

    fun submitCreate() {
        if (canCreate) {
            focusManager.clearFocus()
            onCreate(cleanName, description.trim())
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = false
        )
    ) {
        ConfigureFullScreenEdgeToEdgeDialogWindow(isDarkTheme = ext.isDark)
        val insets = rememberFullScreenDialogInsetsData()
        BackHandler(onBack = onDismiss)
        Surface(
            color = MaterialTheme.colors.background,
            elevation = 0.dp,
            modifier = Modifier
                .fillMaxSize()
                .testTag("create_playlist_screen")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = insets.statusTop, bottom = insets.imeAboveNav)
            ) {
                CadenceAdaptiveTopBar(
                    elevation = 0.dp,
                    title = {
                        Column {
                            Text(
                                text = "New Playlist",
                                style = MaterialTheme.typography.h6,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Enter a name, then pick songs from your library",
                                style = MaterialTheme.typography.caption,
                                color = ext.subtleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("create_playlist_close_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close Playlist Creator")
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = ::submitCreate,
                            enabled = canCreate,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("top_create_playlist_btn")
                        ) {
                            SingleLineButtonLabel(
                                text = "CREATE",
                                color = if (canCreate) accent else ext.subtleText
                            )
                        }
                    }
                )
                Divider(color = ext.dividerColor, thickness = 0.6.dp)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = CadenceSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.md)
                ) {
                    Surface(color = ext.elevatedSurface, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.md)
                        ) {
                            PlaylistCollageArtwork(
                                items = emptyList(),
                                playlistName = cleanName.ifBlank { defaultPlaylistName },
                                cornerRadius = CadenceRadius.sm,
                                modifier = Modifier.size(60.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cleanName.ifBlank { defaultPlaylistName },
                                    style = MaterialTheme.typography.subtitle1,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (cleanName.isBlank()) ext.subtleText else MaterialTheme.colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = description.trim().ifBlank { "Cover updates automatically once songs are added" },
                                    style = MaterialTheme.typography.caption,
                                    color = ext.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CadenceSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(CadenceSpacing.md)
                    ) {
                    Column(verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { if (it.length <= 80) name = it },
                            label = { Text("Playlist Name") },
                            placeholder = { Text(defaultPlaylistName) },
                            singleLine = true,
                            isError = duplicateExists,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            trailingIcon = {
                                if (name.isNotEmpty()) {
                                    IconButton(onClick = { name = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear name", modifier = Modifier.size(18.dp))
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(nameInputTestTag)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when {
                                    duplicateExists -> "A playlist named \"$cleanName\" already exists."
                                    cleanName.isEmpty() -> "Enter a playlist name or use \"$defaultPlaylistName\""
                                    else -> "Ready to create — edit name or tap Create"
                                },
                                style = MaterialTheme.typography.caption,
                                color = if (duplicateExists) MaterialTheme.colors.error else ext.subtleText,
                                modifier = Modifier.weight(1f)
                            )
                            if (cleanName.isEmpty()) {
                                TextButton(
                                    onClick = { name = defaultPlaylistName },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.testTag("use_default_playlist_name_btn")
                                ) {
                                    SingleLineButtonLabel("USE DEFAULT")
                                }
                            } else {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${cleanName.length}/80",
                                    style = MaterialTheme.typography.caption.tabular(),
                                    color = ext.subtleText
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)) {
                        OutlinedTextField(
                            value = description,
                            onValueChange = { if (it.length <= 140) description = it },
                            label = { Text("Description (optional)") },
                            placeholder = { Text("Notes for this playlist") },
                            minLines = 2,
                            maxLines = 3,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                            trailingIcon = {
                                if (description.isNotEmpty()) {
                                    IconButton(onClick = { description = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear description", modifier = Modifier.size(18.dp))
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(descInputTestTag)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                text = "${description.length}/140",
                                style = MaterialTheme.typography.caption.tabular(),
                                color = ext.subtleText
                            )
                        }
                    }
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
                                top = CadenceSpacing.sm,
                                bottom = if (insets.navBottom > 0.dp) insets.navBottom + CadenceSpacing.sm else CadenceSpacing.md
                            ),
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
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
                            onClick = ::submitCreate,
                            enabled = canCreate,
                            shape = RoundedCornerShape(CadenceRadius.sm),
                            elevation = cadenceButtonElevation(),
                            contentPadding = CadenceButtonDefaults.StandardContentPadding,
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                .testTag(confirmButtonTestTag)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel("CREATE PLAYLIST")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddToPlaylistDialog(
    playlists: List<PlaylistWithCount>,
    playlistCoverMap: Map<Long, List<PlaylistCoverTuple>> = emptyMap(),
    onSelectPlaylist: (Long) -> Unit,
    onCreateNew: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val focusManager = LocalFocusManager.current
    val defaultNewName = remember(playlists) {
        suggestDefaultPlaylistName(playlists.map { it.name })
    }
    var newName by rememberSaveable { mutableStateOf(defaultNewName) }
    val normalizedExisting = remember(playlists) { playlists.map { it.name.trim().lowercase() }.toSet() }
    val cleanNewName = newName.trim()
    val duplicateExists = cleanNewName.isNotEmpty() && cleanNewName.lowercase() in normalizedExisting
    val canCreateNew = cleanNewName.isNotEmpty() && !duplicateExists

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
            elevation = 0.dp,
            modifier = Modifier
                .fillMaxSize()
                .testTag("add_to_playlist_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = insets.statusTop, bottom = insets.bottomWithIme)
            ) {
                CadenceAdaptiveTopBar(
                    elevation = 0.dp,
                    title = {
                        Text("Add to Playlist", style = MaterialTheme.typography.h6)
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                )
                Divider(color = ext.dividerColor, thickness = 0.6.dp)

                Surface(color = ext.elevatedSurface, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                    ) {
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { if (it.length <= 80) newName = it },
                            label = { Text("Create new playlist") },
                            placeholder = { Text(defaultNewName) },
                            isError = duplicateExists,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (canCreateNew) {
                                        focusManager.clearFocus()
                                        onCreateNew(cleanNewName)
                                        onDismiss()
                                    }
                                }
                            ),
                            trailingIcon = {
                                if (newName.isNotEmpty()) {
                                    IconButton(onClick = { newName = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_to_playlist_new_name_input")
                        )
                        if (duplicateExists) {
                            Text(
                                text = "A playlist named \"$cleanNewName\" already exists.",
                                style = MaterialTheme.typography.caption,
                                color = MaterialTheme.colors.error
                            )
                        }
                        Button(
                            onClick = {
                                if (canCreateNew) {
                                    focusManager.clearFocus()
                                    onCreateNew(cleanNewName)
                                    onDismiss()
                                }
                            },
                            enabled = canCreateNew,
                            shape = RoundedCornerShape(CadenceRadius.sm),
                            contentPadding = CadenceButtonDefaults.StandardContentPadding,
                            elevation = cadenceButtonElevation(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                .testTag("add_to_playlist_create_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel("CREATE & ADD TRACKS")
                        }
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)

                if (playlists.isNotEmpty()) {
                    Text(
                        text = "EXISTING PLAYLISTS (${playlists.size})",
                        style = MaterialTheme.typography.overline,
                        color = MaterialTheme.colors.primary,
                        modifier = Modifier.padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.sm)
                    )
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = CadenceSpacing.xl)
                    ) {
                        items(playlists, key = { "add_pl_${it.id}" }) { pl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        onSelectPlaylist(pl.id)
                                        onDismiss()
                                    }
                                    .padding(horizontal = CadenceSpacing.lg, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PlaylistCollageArtwork(
                                    items = playlistCoverMap[pl.id].orEmpty(),
                                    playlistName = pl.name,
                                    modifier = Modifier.size(44.dp),
                                    cornerRadius = CadenceRadius.xs
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pl.name, style = MaterialTheme.typography.subtitle1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${pl.trackCount} tracks • ${TextNormalizer.formatDuration(pl.totalDurationMs)}",
                                        style = MaterialTheme.typography.caption.tabular(),
                                        color = ext.subtleText
                                    )
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = ext.subtleText, modifier = Modifier.size(18.dp))
                            }
                            Divider(
                                color = ext.dividerColor,
                                thickness = 0.6.dp,
                                modifier = Modifier.padding(start = 72.dp)
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(CadenceSpacing.xl),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No existing playlists yet. Create one above!",
                            style = MaterialTheme.typography.body2,
                            color = ext.subtleText,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CadenceCircularDial(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    valueText: String,
    subtitleText: String,
    modifier: Modifier = Modifier,
    secondaryText: String? = null,
    minLabel: String = "",
    maxLabel: String = "",
    step: Float = 0f,
    defaultValue: Float? = null,
    tickCount: Int = 24,
    accentColor: Color = MaterialTheme.colors.primary,
    dialSize: Dp = 188.dp,
    hapticEnabled: Boolean = true,
    onStepDecrement: (() -> Unit)? = null,
    onStepIncrement: (() -> Unit)? = null,
    testTag: String = "circular_dial"
) {
    val ext = LocalCadenceTheme.current
    val haptic = LocalHapticFeedback.current
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val defaultFraction = defaultValue?.let { ((it - valueRange.start) / span).coerceIn(0f, 1f) }

    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentValue by rememberUpdatedState(value)

    fun quantize(rawFrac: Float): Float {
        val raw = valueRange.start + rawFrac.coerceIn(0f, 1f) * span
        val stepped = if (step > 0f) {
            val stepsFromMin = ((raw - valueRange.start) / step).roundToInt()
            valueRange.start + stepsFromMin * step
        } else raw
        return stepped.coerceIn(valueRange.start, valueRange.endInclusive)
    }

    val trackBgColor = ext.dividerColor.copy(alpha = if (ext.isDark) 0.55f else 0.7f)
    val innerDiscColor = ext.elevatedSurface
    val tickInactiveColor = ext.subtleText.copy(alpha = 0.35f)
    val thumbCoreColor = MaterialTheme.colors.surface

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(dialSize)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(valueRange, step, hapticEnabled) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val minDim = minOf(size.width, size.height).toFloat()
                            val strokePx = 14.dp.toPx()
                            val ringRadius = (minDim / 2f) - strokePx * 1.15f
                            val dx0 = down.position.x - cx
                            val dy0 = down.position.y - cy
                            val dist0 = sqrt(dx0 * dx0 + dy0 * dy0)

                            // Accept ring touches (generous band around the circular arc)
                            if (dist0 < ringRadius * 0.38f || dist0 > minDim * 0.58f) {
                                return@awaitEachGesture
                            }

                            down.consume()

                            fun relAngleFrom(pos: Offset): Float {
                                val dx = pos.x - cx
                                val dy = pos.y - cy
                                val deg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
                                return ((deg - 135f) % 360f + 360f) % 360f
                            }

                            var lastRel = relAngleFrom(down.position).let { r ->
                                if (r > 270f) if (r < 315f) 270f else 0f else r
                            }
                            var lastEmitted = quantize(lastRel / 270f)
                            if (abs(lastEmitted - currentValue) > 0.0001f) {
                                currentOnValueChange(lastEmitted)
                                if (hapticEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                if (change.positionChange() != Offset.Zero) {
                                    change.consume()
                                    val rawRel = relAngleFrom(change.position)
                                    val clamped = when {
                                        rawRel > 270f -> if (lastRel > 135f) 270f else 0f
                                        lastRel > 220f && rawRel < 45f -> 270f
                                        lastRel < 50f && rawRel > 225f -> 0f
                                        else -> rawRel
                                    }
                                    lastRel = clamped
                                    val nextVal = quantize(clamped / 270f)
                                    if (abs(nextVal - lastEmitted) > 0.0001f) {
                                        lastEmitted = nextVal
                                        currentOnValueChange(nextVal)
                                        if (hapticEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                }
                            }
                        }
                    }
            ) {
                val strokePx = 14.dp.toPx()
                val pad = strokePx * 1.15f
                val radius = (size.minDimension / 2f) - pad
                val center = Offset(size.width / 2f, size.height / 2f)
                val arcTopLeft = Offset(center.x - radius, center.y - radius)
                val arcSize = Size(radius * 2f, radius * 2f)

                // Subtle inner radial disc
                drawCircle(
                    color = innerDiscColor,
                    radius = (radius - strokePx * 0.72f).coerceAtLeast(1f),
                    center = center
                )

                // Radial ticks inside the arc
                val tickOuterR = radius - strokePx * 0.85f
                val tickInnerMajorR = tickOuterR - 7.dp.toPx()
                val tickInnerMinorR = tickOuterR - 4.dp.toPx()
                for (i in 0..tickCount) {
                    val tFrac = i.toFloat() / tickCount.toFloat()
                    val tDeg = 135f + tFrac * 270f
                    val tRad = tDeg * (PI / 180.0)
                    val cosA = cos(tRad).toFloat()
                    val sinA = sin(tRad).toFloat()
                    val isMajor = i % 4 == 0
                    val innerR = if (isMajor) tickInnerMajorR else tickInnerMinorR
                    val isLit = tFrac <= fraction + 0.005f
                    drawLine(
                        color = if (isLit) accentColor.copy(alpha = if (isMajor) 0.9f else 0.55f) else tickInactiveColor,
                        start = Offset(center.x + cosA * innerR, center.y + sinA * innerR),
                        end = Offset(center.x + cosA * tickOuterR, center.y + sinA * tickOuterR),
                        strokeWidth = if (isMajor) 2.dp.toPx() else 1.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Background arc track
                drawArc(
                    color = trackBgColor,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // Default notch marker (e.g. 1.0x or 30m)
                if (defaultFraction != null) {
                    val dDeg = 135f + defaultFraction * 270f
                    val dRad = dDeg * (PI / 180.0)
                    val cosD = cos(dRad).toFloat()
                    val sinD = sin(dRad).toFloat()
                    drawCircle(
                        color = ext.subtleText.copy(alpha = 0.7f),
                        radius = 2.5.dp.toPx(),
                        center = Offset(center.x + cosD * radius, center.y + sinD * radius)
                    )
                }

                // Active arc progress
                val activeSweep = (fraction * 270f).coerceAtLeast(0.5f)
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to accentColor.copy(alpha = 0.78f),
                        0.5f to accentColor,
                        1.0f to accentColor
                    ),
                    startAngle = 135f,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // Thumb knob
                val thumbDeg = 135f + fraction * 270f
                val thumbRad = thumbDeg * (PI / 180.0)
                val thumbCenter = Offset(
                    x = center.x + radius * cos(thumbRad).toFloat(),
                    y = center.y + radius * sin(thumbRad).toFloat()
                )
                if (!ext.isLiteSpeed) {
                    drawCircle(
                        color = accentColor.copy(alpha = 0.24f),
                        radius = 15.dp.toPx(),
                        center = thumbCenter
                    )
                }
                drawCircle(
                    color = accentColor,
                    radius = 10.dp.toPx(),
                    center = thumbCenter
                )
                drawCircle(
                    color = thumbCoreColor,
                    radius = 4.5.dp.toPx(),
                    center = thumbCenter
                )
            }

            // Center value readout (tap or double-tap to reset to default if provided)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(horizontal = 28.dp)
                    .then(
                        if (defaultValue != null) {
                            Modifier.combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                                onDoubleClick = {
                                    if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onValueChange(defaultValue)
                                }
                            )
                        } else Modifier
                    )
            ) {
                Text(
                    text = subtitleText.uppercase(),
                    style = MaterialTheme.typography.overline,
                    color = ext.subtleText,
                    maxLines = 1
                )
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.h5.tabular(),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colors.onSurface,
                    maxLines = 1
                )
                if (!secondaryText.isNullOrBlank()) {
                    Text(
                        text = secondaryText,
                        style = MaterialTheme.typography.caption.tabular(),
                        color = accentColor,
                        maxLines = 1
                    )
                }
            }

            // Bottom notch min/max & -/+ fine step controls
            if (onStepDecrement != null || onStepIncrement != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 0.dp)
                ) {
                    if (onStepDecrement != null) {
                        Surface(
                            shape = CircleShape,
                            color = ext.elevatedSurface,
                            border = BorderStroke(1.dp, ext.dividerColor),
                            modifier = Modifier
                                .size(40.dp)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(onClick = onStepDecrement)
                                .testTag("${testTag}_dec")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "−",
                                    style = MaterialTheme.typography.subtitle1,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    if (onStepIncrement != null) {
                        Surface(
                            shape = CircleShape,
                            color = ext.elevatedSurface,
                            border = BorderStroke(1.dp, ext.dividerColor),
                            modifier = Modifier
                                .size(40.dp)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(onClick = onStepIncrement)
                                .testTag("${testTag}_inc")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "+",
                                    style = MaterialTheme.typography.subtitle1,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else if (minLabel.isNotBlank() || maxLabel.isNotBlank()) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .width(dialSize * 0.62f)
                        .padding(bottom = 6.dp)
                ) {
                    Text(minLabel, style = MaterialTheme.typography.overline.tabular(), color = ext.subtleText)
                    Text(maxLabel, style = MaterialTheme.typography.overline.tabular(), color = ext.subtleText)
                }
            }
        }
    }
}

@Composable
fun FastScrollLazyListOverlay(
    listState: LazyListState,
    itemCount: Int,
    labelForIndex: (Int) -> String,
    modifier: Modifier = Modifier
) {
    if (itemCount < 20) return
    val scope = rememberCoroutineScope()
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var scrollJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var lastScrolledIndex by remember { mutableIntStateOf(-1) }

    val listFraction by remember(listState, itemCount) {
        derivedStateOf {
            if (itemCount <= 1) 0f
            else (listState.firstVisibleItemIndex.toFloat() / (itemCount - 1).coerceAtLeast(1)).coerceIn(0f, 1f)
        }
    }
    val activeFraction = if (isDragging) dragFraction else listFraction
    val showThumb = isDragging || listState.isScrollInProgress
    val currentIndex = ((activeFraction * (itemCount - 1)).roundToInt()).coerceIn(0, itemCount - 1)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = androidx.compose.ui.platform.LocalDensity.current
        val maxHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val thumbHeightPx = with(density) { 44.dp.toPx() }
        val bubbleOffsetX = -with(density) { 38.dp.roundToPx() }
        val thumbOffsetX = -with(density) { 4.dp.roundToPx() }
        val usablePx = (maxHeightPx - thumbHeightPx).coerceAtLeast(1f)
        val thumbY = (activeFraction * usablePx).roundToInt()

        if (isDragging) {
            val bubbleLabel = labelForIndex(currentIndex)
            if (bubbleLabel.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colors.primary,
                    elevation = cadenceSurfaceElevation(4.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset { IntOffset(bubbleOffsetX, thumbY) }
                ) {
                    Text(
                        text = bubbleLabel,
                        style = MaterialTheme.typography.subtitle1,
                        color = MaterialTheme.colors.onPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(24.dp)
                .pointerInput(itemCount) {
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            val f = (offset.y / maxHeightPx).coerceIn(0f, 1f)
                            dragFraction = f
                            val idx = (f * (itemCount - 1)).roundToInt().coerceIn(0, itemCount - 1)
                            lastScrolledIndex = idx
                            scrollJob?.cancel()
                            scrollJob = scope.launch { listState.scrollToItem(idx) }
                        },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            val f = (change.position.y / maxHeightPx).coerceIn(0f, 1f)
                            dragFraction = f
                            val idx = (f * (itemCount - 1)).roundToInt().coerceIn(0, itemCount - 1)
                            if (idx != lastScrolledIndex) {
                                lastScrolledIndex = idx
                                scrollJob?.cancel()
                                scrollJob = scope.launch { listState.scrollToItem(idx) }
                            }
                        },
                        onDragEnd = {
                            isDragging = false
                            lastScrolledIndex = -1
                        },
                        onDragCancel = {
                            isDragging = false
                            lastScrolledIndex = -1
                        }
                    )
                }
        ) {
            if (showThumb) {
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = if (isDragging) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface.copy(alpha = 0.35f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset { IntOffset(thumbOffsetX, thumbY) }
                        .width(6.dp)
                        .height(44.dp)
                ) {}
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RowScope.CadenceBottomTabItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    canMoveLeft: Boolean,
    canMoveRight: Boolean,
    canHide: Boolean,
    onClick: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onHideTab: () -> Unit,
    onOpenTabEditor: () -> Unit,
    onResetTabs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val haptic = LocalHapticFeedback.current
    var menuExpanded by remember { mutableStateOf(false) }

    val itemTint = if (selected) MaterialTheme.colors.primary else ext.subtleText

    Box(
        modifier = modifier
            .weight(1f)
            .height(58.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClickLabel = "Edit navigation tabs",
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    menuExpanded = true
                },
                role = Role.Tab
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = itemTint,
                modifier = Modifier.size(23.dp)
            )
            Spacer(Modifier.height(2.dp))
            SingleLineButtonLabel(
                text = label,
                style = MaterialTheme.typography.caption.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = itemTint
            )
        }

        if (menuExpanded) {
            DropdownMenu(
                expanded = true,
                onDismissRequest = { menuExpanded = false }
            ) {
            DropdownMenuItem(
                enabled = false,
                onClick = {}
            ) {
                Text(
                    text = "TAB: ${label.uppercase()}",
                    style = MaterialTheme.typography.overline,
                    color = MaterialTheme.colors.primary
                )
            }
            Divider(color = ext.dividerColor)
            DropdownMenuItem(
                enabled = canMoveLeft,
                onClick = {
                    menuExpanded = false
                    onMoveLeft()
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("Move Tab Left", style = MaterialTheme.typography.body2)
            }
            DropdownMenuItem(
                enabled = canMoveRight,
                onClick = {
                    menuExpanded = false
                    onMoveRight()
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("Move Tab Right", style = MaterialTheme.typography.body2)
            }
            DropdownMenuItem(
                enabled = canHide,
                onClick = {
                    menuExpanded = false
                    onHideTab()
                }
            ) {
                Icon(AppIcons.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("Hide \"$label\"", style = MaterialTheme.typography.body2)
            }
            Divider(color = ext.dividerColor)
            DropdownMenuItem(
                onClick = {
                    menuExpanded = false
                    onOpenTabEditor()
                }
            ) {
                Icon(AppIcons.Tune, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("Customize All Tabs…", style = MaterialTheme.typography.body2, color = MaterialTheme.colors.primary, fontWeight = FontWeight.SemiBold)
            }
            DropdownMenuItem(
                onClick = {
                    menuExpanded = false
                    onResetTabs()
                }
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("Reset Default Tabs", style = MaterialTheme.typography.body2)
            }
            }
        }
    }
}

@Composable
fun TabBarEditorDialog(
    navOrder: List<NavDestinationKey>,
    hiddenNavItems: Set<NavDestinationKey>,
    iconForKey: (NavDestinationKey) -> ImageVector,
    onMoveUp: (NavDestinationKey) -> Unit,
    onMoveDown: (NavDestinationKey) -> Unit,
    onToggleVisibility: (NavDestinationKey, Boolean) -> Unit,
    onApplyPreset: (List<NavDestinationKey>, Set<NavDestinationKey>) -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val configurable = navOrder
    val visibleTabs = remember(configurable, hiddenNavItems) {
        configurable.filter { it !in hiddenNavItems }
    }
    val phonePreviewTabs = remember(visibleTabs) {
        visibleTabs.take(5).ifEmpty { listOf(NavDestinationKey.HOME, NavDestinationKey.PLAYLISTS) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.xl)
                .testTag("tab_bar_editor_dialog"),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colors.surface,
            elevation = if (ext.isLiteSpeed) 0.dp else 8.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = CadenceSpacing.lg, end = CadenceSpacing.xs, top = CadenceSpacing.md, bottom = CadenceSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(AppIcons.Tune, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(CadenceSpacing.sm))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Customize Bottom Tab Bar", style = MaterialTheme.typography.h6)
                        Text(
                            "Long-press any bottom tab anytime to reorder, hide, or swap tabs.",
                            style = MaterialTheme.typography.caption,
                            color = ext.subtleText
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
                Divider(color = ext.dividerColor)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ext.tonalSurface)
                        .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.sm)
                ) {
                    Text(
                        text = "LIVE PHONE BAR PREVIEW (${phonePreviewTabs.size}/5 SLOTS)",
                        style = MaterialTheme.typography.overline.tabular(),
                        color = MaterialTheme.colors.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(CadenceRadius.sm),
                        color = MaterialTheme.colors.surface,
                        elevation = cadenceSurfaceElevation(1.dp),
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
                                        modifier = Modifier.size(16.dp)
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
                    contentPadding = PaddingValues(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                ) {
                    items(com.example.core.model.NavBarLayoutPresets.ALL, key = { it.id }) { preset ->
                        val isActive = preset.matches(configurable, hiddenNavItems)
                        CadenceFilterChip(
                            selected = isActive,
                            onClick = { onApplyPreset(preset.fullOrder, preset.hidden) },
                            label = if (preset.badge != null) "${preset.label} (${preset.badge})" else preset.label
                        )
                    }
                }
                Divider(color = ext.dividerColor)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                ) {
                    items(configurable, key = { it.name }) { key ->
                        val idx = configurable.indexOf(key)
                        val isVisible = key !in hiddenNavItems
                        val barSlot = if (isVisible) visibleTabs.indexOf(key) + 1 else -1
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = CadenceSpacing.lg, end = CadenceSpacing.sm, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = iconForKey(key),
                                contentDescription = null,
                                tint = if (isVisible) MaterialTheme.colors.primary else ext.subtleText,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(CadenceSpacing.md))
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
                                        !isVisible -> "Hidden from bar"
                                        barSlot in 1..5 -> "Bottom Bar Slot #$barSlot"
                                        else -> "Shown on tablet rail only (bar capped at 5)"
                                    },
                                    style = MaterialTheme.typography.caption.tabular(),
                                    color = if (barSlot in 1..5) MaterialTheme.colors.primary else ext.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onMoveUp(key) },
                                enabled = idx > 0,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(AppIcons.ArrowUpward, contentDescription = "Move ${key.label} up", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onMoveDown(key) },
                                enabled = idx < configurable.lastIndex,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(AppIcons.ArrowDownward, contentDescription = "Move ${key.label} down", modifier = Modifier.size(18.dp))
                            }
                            Switch(
                                checked = isVisible,
                                enabled = !isVisible || visibleTabs.size > 2,
                                onCheckedChange = { show -> onToggleVisibility(key, show) }
                            )
                        }
                        Divider(color = ext.dividerColor, modifier = Modifier.padding(start = 48.dp))
                    }
                }

                Divider(color = ext.dividerColor)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.sm),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onResetDefaults,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        SingleLineButtonLabel("RESET DEFAULT")
                    }
                    Button(
                        onClick = onDismiss,
                        elevation = cadenceButtonElevation(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        SingleLineButtonLabel("DONE")
                    }
                }
            }
        }
    }
}

@Composable
fun LibraryTabBarEditorDialog(
    tabOrder: List<LibraryTabKey>,
    hiddenTabs: Set<LibraryTabKey>,
    onMoveUp: (LibraryTabKey) -> Unit,
    onMoveDown: (LibraryTabKey) -> Unit,
    onToggleVisibility: (LibraryTabKey, Boolean) -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val visibleTabs = remember(tabOrder, hiddenTabs) {
        tabOrder.filter { it !in hiddenTabs }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = onDismiss)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.xl)
                .testTag("library_tab_bar_editor_dialog"),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colors.surface,
            elevation = if (ext.isLiteSpeed) 0.dp else 8.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = CadenceSpacing.lg, end = CadenceSpacing.xs, top = CadenceSpacing.md, bottom = CadenceSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(AppIcons.Tune, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(CadenceSpacing.sm))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Customize Library Top Tabs", style = MaterialTheme.typography.h6)
                        Text(
                            "Long-press any top tab in Library anytime to hide or reorder tabs.",
                            style = MaterialTheme.typography.caption,
                            color = ext.subtleText
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
                Divider(color = ext.dividerColor)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ext.tonalSurface)
                        .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.sm)
                ) {
                    Text(
                        text = "VISIBLE LIBRARY STRIP (${visibleTabs.size}/${tabOrder.size})",
                        style = MaterialTheme.typography.overline.tabular(),
                        color = MaterialTheme.colors.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)) {
                        items(visibleTabs, key = { "lib_prev_${it.name}" }) { tab ->
                            CadenceFilterChip(
                                selected = tab == visibleTabs.firstOrNull(),
                                onClick = {},
                                label = tab.label
                            )
                        }
                    }
                }
                Divider(color = ext.dividerColor)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                ) {
                    items(tabOrder, key = { "lib_edit_${it.name}" }) { tab ->
                        val idx = tabOrder.indexOf(tab)
                        val isVisible = tab !in hiddenTabs
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = CadenceSpacing.lg, end = CadenceSpacing.sm, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.subtitle2,
                                    color = if (isVisible) MaterialTheme.colors.onSurface else ext.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isVisible) "Shown in Library top bar" else "Hidden",
                                    style = MaterialTheme.typography.caption,
                                    color = if (isVisible) MaterialTheme.colors.primary else ext.subtleText
                                )
                            }
                            IconButton(
                                onClick = { onMoveUp(tab) },
                                enabled = idx > 0,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(AppIcons.ArrowUpward, contentDescription = "Move ${tab.label} up", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onMoveDown(tab) },
                                enabled = idx < tabOrder.lastIndex,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(AppIcons.ArrowDownward, contentDescription = "Move ${tab.label} down", modifier = Modifier.size(18.dp))
                            }
                            Switch(
                                checked = isVisible,
                                enabled = !isVisible || visibleTabs.size > 1,
                                onCheckedChange = { show -> onToggleVisibility(tab, show) }
                            )
                        }
                        Divider(color = ext.dividerColor, modifier = Modifier.padding(start = CadenceSpacing.lg))
                    }
                }

                Divider(color = ext.dividerColor)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.sm),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onResetDefaults,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        SingleLineButtonLabel("RESET DEFAULT")
                    }
                    Button(
                        onClick = onDismiss,
                        elevation = cadenceButtonElevation(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        SingleLineButtonLabel("DONE")
                    }
                }
            }
        }
    }
}

@Composable
fun CoverArtContextMenu(
    expanded: Boolean,
    hasArtwork: Boolean,
    onDismiss: () -> Unit,
    onViewCover: () -> Unit,
    onSaveCover: () -> Unit,
    onShareCover: () -> Unit,
    onChangeCover: () -> Unit,
    onUseCoverColorsAsTheme: (() -> Unit)? = null,
    onOpenGestureSettings: (() -> Unit)? = null
) {
    val ext = LocalCadenceTheme.current
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("cover_art_context_menu")
    ) {
        DropdownMenuItem(enabled = false, onClick = {}) {
            Text(
                text = "COVER ART",
                style = MaterialTheme.typography.overline,
                color = MaterialTheme.colors.primary
            )
        }
        Divider(color = ext.dividerColor)
        DropdownMenuItem(
            onClick = {
                onDismiss()
                onViewCover()
            },
            modifier = Modifier.testTag("cover_menu_view")
        ) {
            Icon(AppIcons.ZoomIn, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text("View Cover Art", style = MaterialTheme.typography.body2)
        }
        DropdownMenuItem(
            enabled = hasArtwork,
            onClick = {
                onDismiss()
                onSaveCover()
            },
            modifier = Modifier.testTag("cover_menu_save")
        ) {
            Icon(AppIcons.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text("Save Cover Art", style = MaterialTheme.typography.body2)
        }
        DropdownMenuItem(
            enabled = hasArtwork,
            onClick = {
                onDismiss()
                onShareCover()
            },
            modifier = Modifier.testTag("cover_menu_share")
        ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text("Share Cover Art", style = MaterialTheme.typography.body2)
        }
        if (onUseCoverColorsAsTheme != null) {
            DropdownMenuItem(
                enabled = hasArtwork,
                onClick = {
                    onDismiss()
                    onUseCoverColorsAsTheme()
                },
                modifier = Modifier.testTag("cover_menu_use_as_theme")
            ) {
                Icon(AppIcons.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("Set Cover Colors as Theme", style = MaterialTheme.typography.body2)
            }
        }
        if (onOpenGestureSettings != null) {
            DropdownMenuItem(
                onClick = {
                    onDismiss()
                    onOpenGestureSettings()
                },
                modifier = Modifier.testTag("cover_menu_gestures")
            ) {
                Icon(AppIcons.Swipe, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("Cover Art Gestures…", style = MaterialTheme.typography.body2)
            }
        }
        Divider(color = ext.dividerColor)
        DropdownMenuItem(
            onClick = {
                onDismiss()
                onChangeCover()
            },
            modifier = Modifier.testTag("cover_menu_change")
        ) {
            Icon(AppIcons.PhotoLibrary, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text("Change Cover Art…", style = MaterialTheme.typography.body2, color = MaterialTheme.colors.primary, fontWeight = FontWeight.SemiBold)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArtworkLightboxDialog(
    title: String,
    subtitle: String,
    artworkUri: String?,
    contentUri: String?,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onChange: () -> Unit,
    onDismiss: () -> Unit,
    onUseCoverColorsAsTheme: (() -> Unit)? = null
) {
    val gesturePrefs = LocalGesturePrefs.current
    val lightboxMaxPanPx = with(LocalDensity.current) { 280.dp.toPx() }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = onDismiss)
        FocusZoomOverlayHost(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = Color(0xEE0C1117),
            contentColor = Color.White,
            modifier = Modifier
                .fillMaxSize()
                .testTag("artwork_lightbox_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(CadenceSpacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.h6,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.caption,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Close, contentDescription = "Close Artwork Viewer", tint = Color.White)
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = { onDismiss() })
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(CadenceRadius.md),
                        elevation = cadenceSurfaceElevation(12.dp),
                        color = Color(0xFF17212B),
                        modifier = Modifier
                            .fillMaxWidth(0.94f)
                            .widthIn(max = 460.dp)
                            .aspectRatio(1f)
                            .cadenceSpringBackFocusZoom(
                                enabled = gesturePrefs.pinchCoverFocusZoom,
                                hapticEnabled = gesturePrefs.hapticFeedback,
                                maxScale = 3.6f,
                                maxPanPx = lightboxMaxPanPx,
                                allowInLiteSpeed = true
                            )
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onTap = {
                                        // Consume tap inside cover art so only tapping outside closes the viewer.
                                    }
                                )
                            }
                    ) {
                        TrackArtwork(
                            artworkUri = artworkUri,
                            contentUri = contentUri,
                            contentDescription = title,
                            highRes = true,
                            maxDecodeSizePx = 1440,
                            cornerRadius = CadenceRadius.md,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                ) {
                    OutlinedButton(
                        onClick = onSave,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(backgroundColor = Color.Transparent, contentColor = Color.White)
                    ) {
                        Icon(AppIcons.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        SingleLineButtonLabel("SAVE", color = Color.White)
                    }
                    OutlinedButton(
                        onClick = onShare,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(backgroundColor = Color.Transparent, contentColor = Color.White)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        SingleLineButtonLabel("SHARE", color = Color.White)
                    }
                    if (onUseCoverColorsAsTheme != null) {
                        OutlinedButton(
                            onClick = onUseCoverColorsAsTheme,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            colors = ButtonDefaults.outlinedButtonColors(backgroundColor = Color.Transparent, contentColor = Color.White)
                        ) {
                            Icon(AppIcons.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel("THEME", color = Color.White)
                        }
                    }
                    Button(
                        onClick = onChange,
                        elevation = cadenceButtonElevation()
                    ) {
                        Icon(AppIcons.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        SingleLineButtonLabel("CHANGE")
                    }
                }
            }
        }
        }
    }
}

@Composable
fun CadenceAnimatedTabIndicator(
    tabPositions: List<TabPosition>,
    selectedTabIndex: Int,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colors.primary,
    height: Dp = 2.5.dp
) {
    if (tabPositions.isEmpty()) return
    val ext = LocalCadenceTheme.current
    val safeIndex = selectedTabIndex.coerceIn(0, tabPositions.lastIndex)
    val targetPos = tabPositions[safeIndex]
    val instant = ext.config.reducedMotion || ext.isLiteSpeed
    val indicatorWidth = if (instant) {
        targetPos.width
    } else {
        animateDpAsState(
            targetValue = targetPos.width,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 700f
            ),
            label = "tab_ind_width"
        ).value
    }
    val indicatorOffset = if (instant) {
        targetPos.left
    } else {
        animateDpAsState(
            targetValue = targetPos.left,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 700f
            ),
            label = "tab_ind_offset"
        ).value
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentSize(Alignment.BottomStart)
            .offset { IntOffset(indicatorOffset.roundToPx(), 0) }
            .width(indicatorWidth)
            .height(height)
            .background(color)
    )
}

@Immutable
data class TopStripExtraTab(
    val id: String,
    val label: String,
    val onClick: () -> Unit,
    val onLongClick: (() -> Unit)? = null
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CadenceTopTabStrip(
    tabs: List<LibraryTabKey>,
    selectedTab: LibraryTabKey?,
    onSelectTab: (LibraryTabKey) -> Unit,
    onMoveLeft: ((LibraryTabKey) -> Unit)? = null,
    onMoveRight: ((LibraryTabKey) -> Unit)? = null,
    onHideTab: ((LibraryTabKey) -> Unit)? = null,
    onOpenTabEditor: (() -> Unit)? = null,
    onResetTabs: (() -> Unit)? = null,
    showSelectionIndicator: Boolean = true,
    pagerState: PagerState? = null,
    tagPrefix: String = "lib_tab_",
    extraTabs: List<TopStripExtraTab> = emptyList(),
    extraTabsInsertIndex: Int = tabs.size,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scrollState = rememberScrollState()
    val tabBounds = remember { mutableStateMapOf<LibraryTabKey, Pair<Int, Int>>() }
    var viewportWidth by remember { mutableIntStateOf(0) }
    var contextTab by remember { mutableStateOf<LibraryTabKey?>(null) }
    val instantMotion = ext.config.reducedMotion || ext.isLiteSpeed

    LaunchedEffect(selectedTab, tabs, viewportWidth) {
        val target = selectedTab ?: return@LaunchedEffect
        val bounds = tabBounds[target] ?: return@LaunchedEffect
        if (viewportWidth > 0) {
            val (leftPx, widthPx) = bounds
            val desiredScroll = (leftPx - (viewportWidth - widthPx) / 2)
                .coerceIn(0, scrollState.maxValue)
            if (instantMotion) {
                scrollState.scrollTo(desiredScroll)
            } else {
                scrollState.animateScrollTo(desiredScroll, tween(170, easing = FastOutSlowInEasing))
            }
        }
    }

    val selectedBounds = selectedTab?.let { tabBounds[it] }
    val pagerIndicatorPair = if (pagerState != null && showSelectionIndicator && tabs.isNotEmpty() && !instantMotion) {
        val frac = pagerState.currentPageOffsetFraction
        if (abs(frac) > 0.002f) {
            val page = pagerState.currentPage.coerceIn(0, tabs.lastIndex)
            val nextIdx = (page + if (frac >= 0f) 1 else -1).coerceIn(0, tabs.lastIndex)
            val t = abs(frac).coerceIn(0f, 1f)
            val curB = tabBounds[tabs[page]]
            val nxtB = tabBounds[tabs[nextIdx]]
            if (curB != null && nxtB != null) {
                val l = curB.first + (nxtB.first - curB.first) * t
                val w = curB.second + (nxtB.second - curB.second) * t
                l to w
            } else {
                selectedBounds?.let { it.first.toFloat() to it.second.toFloat() }
            }
        } else {
            null
        }
    } else {
        null
    }

    val targetLeftDp = with(density) { (selectedBounds?.first ?: 0).toDp() }
    val targetWidthDp = with(density) { (selectedBounds?.second ?: 0).toDp() }
    val animLeftDp = if (instantMotion) {
        targetLeftDp
    } else {
        animateDpAsState(
            targetValue = targetLeftDp,
            animationSpec = tween(170, easing = FastOutSlowInEasing),
            label = "top_tab_left"
        ).value
    }
    val animWidthDp = if (instantMotion) {
        targetWidthDp
    } else {
        animateDpAsState(
            targetValue = targetWidthDp,
            animationSpec = tween(170, easing = FastOutSlowInEasing),
            label = "top_tab_width"
        ).value
    }
    val indicatorLeftDp = if (pagerIndicatorPair != null) {
        with(density) { pagerIndicatorPair.first.toDp() }
    } else {
        animLeftDp
    }
    val indicatorWidthDp = if (pagerIndicatorPair != null) {
        with(density) { pagerIndicatorPair.second.toDp() }
    } else {
        animWidthDp
    }

    @Composable
    fun RenderLibraryTabCell(idx: Int, tab: LibraryTabKey) {
        val isSelected = showSelectionIndicator && selectedTab == tab
        val hasContextMenu = onMoveLeft != null || onMoveRight != null || onHideTab != null || onOpenTabEditor != null
        val targetTabColor = if (isSelected) MaterialTheme.colors.primary else ext.subtleText
        val tabColor = if (instantMotion) {
            targetTabColor
        } else {
            animateColorAsState(
                targetValue = targetTabColor,
                animationSpec = tween(140, easing = FastOutSlowInEasing),
                label = "top_tab_color_${tab.name}"
            ).value
        }
        Box(
            modifier = Modifier
                .onGloballyPositioned { coords ->
                    val nextBounds = coords.positionInParent().x.roundToInt() to coords.size.width
                    if (tabBounds[tab] != nextBounds) {
                        tabBounds[tab] = nextBounds
                    }
                }
        ) {
            Column(
                modifier = Modifier
                    .width(IntrinsicSize.Max)
                    .combinedClickable(
                        onClick = { onSelectTab(tab) },
                        onLongClick = if (hasContextMenu) {
                            {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                contextTab = tab
                            }
                        } else null,
                        role = Role.Tab
                    )
                    .testTag("${tagPrefix}${tab.name.lowercase()}"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    SingleLineButtonLabel(
                        text = tab.label,
                        style = MaterialTheme.typography.button.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = tabColor
                    )
                }
                Spacer(Modifier.height(2.5.dp))
            }

            if (hasContextMenu && contextTab == tab) {
                DropdownMenu(
                    expanded = true,
                    onDismissRequest = { contextTab = null },
                    modifier = Modifier.testTag("lib_tab_context_menu")
                ) {
                    DropdownMenuItem(enabled = false, onClick = {}) {
                        Text(
                            "TAB: ${tab.label.uppercase()}",
                            style = MaterialTheme.typography.overline,
                            color = MaterialTheme.colors.primary
                        )
                    }
                    Divider(color = ext.dividerColor)
                    if (onMoveLeft != null) {
                        DropdownMenuItem(
                            enabled = idx > 0,
                            onClick = {
                                contextTab = null
                                onMoveLeft(tab)
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Move Left")
                        }
                    }
                    if (onMoveRight != null) {
                        DropdownMenuItem(
                            enabled = idx < tabs.lastIndex,
                            onClick = {
                                contextTab = null
                                onMoveRight(tab)
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Move Right")
                        }
                    }
                    if (onHideTab != null) {
                        DropdownMenuItem(
                            enabled = tabs.size > 1,
                            onClick = {
                                contextTab = null
                                onHideTab(tab)
                            }
                        ) {
                            Icon(AppIcons.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Hide \"${tab.label}\"")
                        }
                    }
                    if (onOpenTabEditor != null || onResetTabs != null) {
                        Divider(color = ext.dividerColor)
                    }
                    if (onOpenTabEditor != null) {
                        DropdownMenuItem(
                            onClick = {
                                contextTab = null
                                onOpenTabEditor()
                            }
                        ) {
                            Icon(AppIcons.Tune, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Customize All Tabs…", color = MaterialTheme.colors.primary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (onResetTabs != null) {
                        DropdownMenuItem(
                            onClick = {
                                contextTab = null
                                onResetTabs()
                            }
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Reset Default Tabs")
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun RenderExtraTabCell(extra: TopStripExtraTab) {
        Column(
            modifier = Modifier
                .width(IntrinsicSize.Max)
                .combinedClickable(
                    onClick = extra.onClick,
                    onLongClick = extra.onLongClick?.let { longAction ->
                        {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            longAction()
                        }
                    },
                    role = Role.Tab
                )
                .testTag("${tagPrefix}${extra.id}"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                SingleLineButtonLabel(
                    text = extra.label,
                    style = MaterialTheme.typography.button.copy(fontWeight = FontWeight.Medium),
                    color = ext.subtleText
                )
            }
            Spacer(Modifier.height(2.5.dp))
        }
    }

    val safeInsertIndex = extraTabsInsertIndex.coerceIn(0, tabs.size)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ext.elevatedSurface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { viewportWidth = it.size.width }
                .horizontalScroll(scrollState)
                .padding(horizontal = 4.dp)
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                for (idx in 0 until safeInsertIndex) {
                    RenderLibraryTabCell(idx = idx, tab = tabs[idx])
                }
                extraTabs.forEach { extra ->
                    RenderExtraTabCell(extra = extra)
                }
                for (idx in safeInsertIndex until tabs.size) {
                    RenderLibraryTabCell(idx = idx, tab = tabs[idx])
                }
            }
            if (showSelectionIndicator && indicatorWidthDp > 0.dp) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset { IntOffset(indicatorLeftDp.roundToPx(), 0) }
                        .width(indicatorWidthDp)
                        .height(2.5.dp)
                        .background(MaterialTheme.colors.primary)
                )
            }
        }
        Divider(color = ext.dividerColor)
    }
}

@Composable
fun CadenceStringTabStrip(
    tabs: List<String>,
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    tabTags: List<String>? = null,
    tagPrefix: String = "tab_",
    fullWidth: Boolean = false,
    backgroundColor: Color = LocalCadenceTheme.current.elevatedSurface,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val density = LocalDensity.current
    val scrollState = rememberScrollState()
    val tabBounds = remember { mutableStateMapOf<Int, Pair<Int, Int>>() }
    var viewportWidth by remember { mutableIntStateOf(0) }
    val instantMotion = ext.config.reducedMotion || ext.isLiteSpeed
    val tabColorSpec = if (instantMotion) snap<Color>() else com.example.ui.theme.CadenceMotion.tabTween()

    if (fullWidth) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(backgroundColor)
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val count = tabs.size.coerceAtLeast(1)
                val slotWidth = maxWidth / count
                val targetLeft = slotWidth * selectedIndex.coerceIn(0, count - 1)
                val indicatorLeft = if (instantMotion) {
                    targetLeft
                } else {
                    animateDpAsState(
                        targetValue = targetLeft,
                        animationSpec = com.example.ui.theme.CadenceMotion.tabTween(),
                        label = "str_fw_tab_left"
                    ).value
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom
                ) {
                    tabs.forEachIndexed { idx, label ->
                        val isSelected = selectedIndex == idx
                        val targetTabColor = if (isSelected) MaterialTheme.colors.primary else ext.subtleText
                        val tabColor = if (instantMotion) {
                            targetTabColor
                        } else {
                            animateColorAsState(
                                targetValue = targetTabColor,
                                animationSpec = tabColorSpec,
                                label = "str_fw_tab_color_$idx"
                            ).value
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(
                                    role = Role.Tab,
                                    onClick = { onSelectTab(idx) }
                                )
                                .testTag(tabTags?.getOrNull(idx) ?: "${tagPrefix}$idx"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                SingleLineButtonLabel(
                                    text = label,
                                    style = MaterialTheme.typography.button.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = tabColor
                                )
                            }
                            Spacer(Modifier.height(2.5.dp))
                        }
                    }
                }
                if (tabs.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset { IntOffset(indicatorLeft.roundToPx(), 0) }
                            .width(slotWidth)
                            .height(2.5.dp)
                            .background(MaterialTheme.colors.primary)
                    )
                }
            }
            Divider(color = ext.dividerColor)
        }
        return
    }

    LaunchedEffect(selectedIndex, tabs, viewportWidth) {
        val bounds = tabBounds[selectedIndex] ?: return@LaunchedEffect
        if (viewportWidth > 0) {
            val (leftPx, widthPx) = bounds
            val desiredScroll = (leftPx - (viewportWidth - widthPx) / 2)
                .coerceIn(0, scrollState.maxValue)
            if (instantMotion) {
                scrollState.scrollTo(desiredScroll)
            } else {
                scrollState.animateScrollTo(desiredScroll, com.example.ui.theme.CadenceMotion.tabTween())
            }
        }
    }

    val selectedBounds = tabBounds[selectedIndex]
    val targetLeftDp = with(density) { (selectedBounds?.first ?: 0).toDp() }
    val targetWidthDp = with(density) { (selectedBounds?.second ?: 0).toDp() }
    val animLeftDp = if (instantMotion) {
        targetLeftDp
    } else {
        animateDpAsState(
            targetValue = targetLeftDp,
            animationSpec = com.example.ui.theme.CadenceMotion.tabTween(),
            label = "str_tab_left"
        ).value
    }
    val animWidthDp = if (instantMotion) {
        targetWidthDp
    } else {
        animateDpAsState(
            targetValue = targetWidthDp,
            animationSpec = com.example.ui.theme.CadenceMotion.tabTween(),
            label = "str_tab_width"
        ).value
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(backgroundColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { viewportWidth = it.size.width }
                .horizontalScroll(scrollState)
                .padding(horizontal = 4.dp)
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                tabs.forEachIndexed { idx, label ->
                    val isSelected = selectedIndex == idx
                    val targetTabColor = if (isSelected) MaterialTheme.colors.primary else ext.subtleText
                    val tabColor = if (instantMotion) {
                        targetTabColor
                    } else {
                        animateColorAsState(
                            targetValue = targetTabColor,
                            animationSpec = tabColorSpec,
                            label = "str_tab_color_$idx"
                        ).value
                    }
                    Box(
                        modifier = Modifier.onGloballyPositioned { coords ->
                            val nextBounds = coords.positionInParent().x.roundToInt() to coords.size.width
                            if (tabBounds[idx] != nextBounds) {
                                tabBounds[idx] = nextBounds
                            }
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .width(IntrinsicSize.Max)
                                .clickable(
                                    role = Role.Tab,
                                    onClick = { onSelectTab(idx) }
                                )
                                .testTag(tabTags?.getOrNull(idx) ?: "${tagPrefix}$idx"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                SingleLineButtonLabel(
                                    text = label,
                                    style = MaterialTheme.typography.button.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = tabColor
                                )
                            }
                            Spacer(Modifier.height(2.5.dp))
                        }
                    }
                }
            }
            if (animWidthDp > 0.dp) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset { IntOffset(animLeftDp.roundToPx(), 0) }
                        .width(animWidthDp)
                        .height(2.5.dp)
                        .background(MaterialTheme.colors.primary)
                )
            }
        }
        Divider(color = ext.dividerColor)
    }
}

data class SettingsOptionItem<T>(
    val value: T,
    val label: String,
    val description: String = ""
)

@Composable
fun <T> SettingsDropdownRow(
    title: String,
    subtitle: String? = null,
    selectedLabel: String,
    options: List<SettingsOptionItem<T>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    icon: ImageVector? = null,
    @Suppress("UNUSED_PARAMETER") useDialogPicker: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable { menuExpanded = true }
            .padding(horizontal = CadenceSpacing.lg, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colors.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(CadenceSpacing.lg))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.subtitle1)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.body2, color = ext.subtleText)
            }
        }
        Spacer(Modifier.width(CadenceSpacing.sm))
        Box {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.body2.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colors.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Choose $title",
                    tint = ext.subtleText,
                    modifier = Modifier.size(22.dp)
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                modifier = Modifier.heightIn(max = 360.dp)
            ) {
                options.forEach { option ->
                    val isSelected = option.value == selectedValue
                    DropdownMenuItem(
                        onClick = {
                            menuExpanded = false
                            onSelect(option.value)
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.body1,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface
                                )
                                if (option.description.isNotBlank()) {
                                    Text(option.description, style = MaterialTheme.typography.caption, color = ext.subtleText)
                                }
                            }
                            if (isSelected) {
                                Spacer(Modifier.width(10.dp))
                                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsActionRow(
    title: String,
    subtitle: String? = null,
    trailingText: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colors.primary,
    showChevron: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = CadenceSpacing.lg, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) iconTint else ext.subtleText.copy(alpha = 0.5f),
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(CadenceSpacing.lg))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.subtitle1,
                color = if (enabled) Color.Unspecified else ext.subtleText.copy(alpha = 0.65f)
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.body2,
                    color = if (enabled) ext.subtleText else ext.subtleText.copy(alpha = 0.55f)
                )
            }
        }
        if (!trailingText.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = trailingText,
                style = MaterialTheme.typography.body2.tabular(),
                color = if (enabled) ext.subtleText else ext.subtleText.copy(alpha = 0.55f)
            )
        }
        if (showChevron) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = if (enabled) ext.subtleText else ext.subtleText.copy(alpha = 0.45f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun SettingsSwitchRow(
    title: String,
    subtitle: String = "",
    checked: Boolean,
    horizontalPadding: Dp = CadenceSpacing.lg,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colors.primary,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onCheckedChange: (Boolean) -> Unit
) {
    val ext = LocalCadenceTheme.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = horizontalPadding, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) iconTint else ext.subtleText,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(CadenceSpacing.lg))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.subtitle1,
                color = if (enabled) MaterialTheme.colors.onSurface else ext.subtleText
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.body2, color = ext.subtleText)
            }
        }
        Spacer(Modifier.width(CadenceSpacing.sm))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}

@Composable
private fun FullWidthDialogSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.overline,
        color = MaterialTheme.colors.primary,
        modifier = modifier.padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.sm)
    )
}

@Composable
fun RenameTrackFileDialog(
    track: TrackEntity,
    onRename: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val currentFileName = remember(track.id) {
        track.fileName.ifBlank {
            track.filePath.substringAfterLast('/').ifBlank { "${TextNormalizer.sanitizeFilename(track.title)}.${track.format.lowercase().ifBlank { "mp3" }}" }
        }
    }
    var draftName by remember(track.id) { mutableStateOf(currentFileName) }
    val valid = draftName.trim().isNotBlank() && draftName.trim() != currentFileName

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename Audio File") },
        text = {
            Column {
                Text(
                    text = "Current: $currentFileName",
                    style = MaterialTheme.typography.caption,
                    color = LocalCadenceTheme.current.subtleText
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    label = { Text("New file name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("rename_file_input")
                )
            }
        },
        confirmButton = {
            Button(
                enabled = valid,
                elevation = cadenceButtonElevation(),
                onClick = {
                    onRename(draftName.trim())
                    onDismiss()
                },
                modifier = Modifier.testTag("confirm_rename_file_button")
            ) { SingleLineButtonLabel("RENAME") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { SingleLineButtonLabel("CANCEL") }
        }
    )
}

class StorageWritePermissionHelper(
    val requestRuntimeStoragePermission: (onGranted: () -> Unit) -> Unit,
    val requestPendingIntent: (PendingIntent, onGranted: () -> Unit) -> Unit,
    val requestFolderWriteAccess: (folderHint: String, reason: String, onGranted: () -> Unit) -> Unit = { _, _, _ -> }
)

private data class PendingFolderWritePrompt(
    val folderHint: String,
    val reason: String,
    val onGranted: () -> Unit
)

@Composable
fun rememberStorageWritePermissionHelper(
    onDeniedMessage: (String) -> Unit
): StorageWritePermissionHelper {
    val context = LocalContext.current
    var pendingRetry by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showAppSettingsDialog by remember { mutableStateOf(false) }
    var pendingFolderPrompt by remember { mutableStateOf<PendingFolderWritePrompt?>(null) }

    val openDocumentTreeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        val retry = pendingRetry
        pendingRetry = null
        if (treeUri != null) {
            val (_, writeOk) = com.example.core.util.StorageAccessHelper.takePersistableSafPermission(context, treeUri)
            if (writeOk) {
                retry?.invoke()
            } else {
                onDeniedMessage("Selected folder did not grant write access. Choose your Music folder or SD card root.")
            }
        } else {
            onDeniedMessage("Folder access selection cancelled.")
        }
    }

    val runtimePermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val writeGranted = grants[Manifest.permission.WRITE_EXTERNAL_STORAGE] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        val retry = pendingRetry
        pendingRetry = null
        if (writeGranted) {
            retry?.invoke()
        } else {
            pendingRetry = retry
            showAppSettingsDialog = true
        }
    }

    val intentSenderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val retry = pendingRetry
        pendingRetry = null
        if (result.resultCode == Activity.RESULT_OK) {
            retry?.invoke()
        } else {
            onDeniedMessage("System write permission cancelled.")
        }
    }

    pendingFolderPrompt?.let { prompt ->
        AlertDialog(
            onDismissRequest = { pendingFolderPrompt = null },
            title = { Text("Folder Write Access Needed", style = MaterialTheme.typography.h6) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)) {
                    Text(prompt.reason, style = MaterialTheme.typography.body2)
                    if (prompt.folderHint.isNotBlank()) {
                        Text(
                            "Folder: ${prompt.folderHint}",
                            style = MaterialTheme.typography.caption,
                            color = MaterialTheme.colors.primary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    shape = MaterialTheme.shapes.small,
                    elevation = cadenceButtonElevation(),
                    onClick = {
                        pendingRetry = prompt.onGranted
                        pendingFolderPrompt = null
                        openDocumentTreeLauncher.launch(null)
                    }
                ) {
                    SingleLineButtonLabel("CHOOSE FOLDER")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingFolderPrompt = null }) {
                    SingleLineButtonLabel("CANCEL")
                }
            }
        )
    }

    if (showAppSettingsDialog) {
        AlertDialog(
            onDismissRequest = {
                pendingRetry = null
                showAppSettingsDialog = false
            },
            title = { Text("Storage Write Permission", style = MaterialTheme.typography.h6) },
            text = {
                Text(
                    "Allow Storage permission in Android App Settings, or choose your music folder directly to let Octave write tags, lyrics, artwork, or rename files.",
                    style = MaterialTheme.typography.body2
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)) {
                    OutlinedButton(
                        shape = MaterialTheme.shapes.small,
                        onClick = {
                            showAppSettingsDialog = false
                            openDocumentTreeLauncher.launch(null)
                        }
                    ) {
                        SingleLineButtonLabel("CHOOSE FOLDER")
                    }
                    Button(
                        shape = MaterialTheme.shapes.small,
                        elevation = cadenceButtonElevation(),
                        onClick = {
                            pendingRetry = null
                            showAppSettingsDialog = false
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", context.packageName, null)
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    ) {
                        SingleLineButtonLabel("OPEN SETTINGS")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingRetry = null
                    showAppSettingsDialog = false
                }) {
                    SingleLineButtonLabel("CANCEL")
                }
            }
        )
    }

    return remember(runtimePermLauncher, intentSenderLauncher, openDocumentTreeLauncher) {
        StorageWritePermissionHelper(
            requestRuntimeStoragePermission = { onGranted ->
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED) {
                    onGranted()
                } else {
                    pendingRetry = onGranted
                    runtimePermLauncher.launch(
                        arrayOf(
                            Manifest.permission.WRITE_EXTERNAL_STORAGE,
                            Manifest.permission.READ_EXTERNAL_STORAGE
                        )
                    )
                }
            },
            requestPendingIntent = { pi, onGranted ->
                pendingRetry = onGranted
                intentSenderLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
            },
            requestFolderWriteAccess = { folderHint, reason, onGranted ->
                pendingFolderPrompt = PendingFolderWritePrompt(
                    folderHint = folderHint,
                    reason = reason,
                    onGranted = onGranted
                )
            }
        )
    }
}

class CoverArtController(
    val openContextMenu: () -> Unit,
    val openLightbox: () -> Unit,
    val launchChangeCoverPicker: () -> Unit
)

@Composable
fun rememberCoverArtController(
    title: String,
    subtitle: String,
    artworkUri: String?,
    contentUri: String?,
    hasArtwork: Boolean,
    onSaveCover: (onNeedRuntimePerm: (() -> Unit) -> Unit) -> Unit,
    onShareCover: () -> Unit,
    onApplyCoverBytes: (
        bytes: ByteArray,
        mime: String,
        onNeedPendingIntent: (PendingIntent, () -> Unit) -> Unit,
        onNeedRuntimePerm: (() -> Unit) -> Unit,
        onNeedFolderAccess: (String, String, () -> Unit) -> Unit
    ) -> Unit,
    onPrepareCoverBytes: suspend (Uri) -> Pair<ByteArray, String>?,
    onMessage: (String) -> Unit,
    onUseCoverColorsAsTheme: (() -> Unit)? = null,
    onOpenGestureSettings: (() -> Unit)? = null
): Pair<CoverArtController, @Composable () -> Unit> {
    val scope = rememberCoroutineScope()
    val permHelper = rememberStorageWritePermissionHelper(onDeniedMessage = onMessage)
    var menuExpanded by remember { mutableStateOf(false) }
    var showLightbox by remember { mutableStateOf(false) }

    val latestSave by rememberUpdatedState(onSaveCover)
    val latestShare by rememberUpdatedState(onShareCover)
    val latestApply by rememberUpdatedState(onApplyCoverBytes)
    val latestPrepare by rememberUpdatedState(onPrepareCoverBytes)
    val latestMsg by rememberUpdatedState(onMessage)

    fun applyPrepared(bytes: ByteArray, mime: String) {
        latestApply(
            bytes,
            mime,
            { pi, retry -> permHelper.requestPendingIntent(pi, retry) },
            { retry -> permHelper.requestRuntimeStoragePermission(retry) },
            { hint, reason, retry -> permHelper.requestFolderWriteAccess(hint, reason, retry) }
        )
    }

    val pickCoverLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val prepared = latestPrepare(uri)
                if (prepared == null) {
                    latestMsg("Could not decode chosen image.")
                    return@launch
                }
                applyPrepared(prepared.first, prepared.second)
            }
        }
    }

    val controller = remember(pickCoverLauncher) {
        CoverArtController(
            openContextMenu = { menuExpanded = true },
            openLightbox = { showLightbox = true },
            launchChangeCoverPicker = {
                pickCoverLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        )
    }

    if (showLightbox) {
        ArtworkLightboxDialog(
            title = title,
            subtitle = subtitle,
            artworkUri = artworkUri,
            contentUri = contentUri,
            onSave = {
                latestSave { retry -> permHelper.requestRuntimeStoragePermission(retry) }
            },
            onShare = { latestShare() },
            onChange = {
                showLightbox = false
                controller.launchChangeCoverPicker()
            },
            onDismiss = { showLightbox = false },
            onUseCoverColorsAsTheme = if (hasArtwork && onUseCoverColorsAsTheme != null) {
                { onUseCoverColorsAsTheme() }
            } else null
        )
    }

    val menuSlot: @Composable () -> Unit = {
        CoverArtContextMenu(
            expanded = menuExpanded,
            hasArtwork = hasArtwork,
            onDismiss = { menuExpanded = false },
            onViewCover = { showLightbox = true },
            onSaveCover = {
                latestSave { retry -> permHelper.requestRuntimeStoragePermission(retry) }
            },
            onShareCover = { latestShare() },
            onChangeCover = { controller.launchChangeCoverPicker() },
            onUseCoverColorsAsTheme = onUseCoverColorsAsTheme,
            onOpenGestureSettings = onOpenGestureSettings
        )
    }

    return controller to menuSlot
}

/**
 * Shared theme preset card used in both Theme Studio and First-Time Setup so corner radius
 * and card finish match identically across onboarding and theme customization.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CuratedThemePresetCard(
    preset: CuratedThemePreset,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val presetPalette = remember(preset, systemDark) {
        resolvePresetPreviewPalette(
            context = context,
            preset = preset,
            systemDarkOverride = systemDark
        )
    }
    val cardBg = if (selected) presetPalette.primaryContainer else presetPalette.tonalSurface
    val cardIsDark = cardBg.luminance() < 0.42f
    val cardOnSurface = if (cardIsDark) Color(0xFFF5F7FA) else Color(0xFF1A1F26)
    val cardSubtleText = if (cardIsDark) Color(0xFFB5BDCF) else Color(0xFF555E70)
    val modeLabel = when (preset.baseMode) {
        ThemeBaseMode.SYSTEM -> "Auto"
        ThemeBaseMode.LIGHT -> "Light"
        ThemeBaseMode.DARK -> "Dark"
        ThemeBaseMode.AMOLED_BLACK -> "AMOLED"
    }

    Surface(
        shape = RoundedCornerShape(CadenceRadius.sm),
        color = cardBg,
        border = BorderStroke(
            if (selected) 1.5.dp else 0.8.dp,
            if (selected) presetPalette.primary else presetPalette.dividerColor
        ),
        elevation = 0.dp,
        modifier = modifier
            .width(156.dp)
            .clip(RoundedCornerShape(CadenceRadius.sm))
            .combinedClickable(
                onClick = onClick,
                onLongClick = if (onLongClick != null) {
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                } else null
            )
            .testTag("curated_theme_card_${preset.id}")
    ) {
        Column(modifier = Modifier.padding(start = CadenceSpacing.md, end = 6.dp, top = CadenceSpacing.sm, bottom = CadenceSpacing.md)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(presetPalette.primary)
                        .border(0.6.dp, presetPalette.dividerColor, CircleShape)
                )
                Box(
                    Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(presetPalette.secondary)
                        .border(0.6.dp, presetPalette.dividerColor, CircleShape)
                )
                Box(
                    Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(presetPalette.tertiary)
                        .border(0.6.dp, presetPalette.dividerColor, CircleShape)
                )
                Spacer(Modifier.weight(1f))
                if (onMoreClick != null) {
                    IconButton(
                        onClick = onMoreClick,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Theme actions for ${preset.name}",
                            tint = cardSubtleText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(CadenceSpacing.xs))
            Text(
                text = preset.name,
                style = MaterialTheme.typography.subtitle2,
                color = cardOnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 6.dp)
            )
            Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.caption,
                color = cardSubtleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 6.dp)
            )
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(CadenceRadius.pill),
                color = if (selected) presetPalette.primary.copy(alpha = 0.22f) else presetPalette.surfaceHigh,
                elevation = 0.dp,
                modifier = Modifier.padding(end = 6.dp)
            ) {
                Text(
                    text = "${preset.tonalStyle.label} • $modeLabel",
                    style = MaterialTheme.typography.overline,
                    color = if (selected) cardOnSurface else presetPalette.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}

class DragReorderListState(
    val listState: LazyListState,
    private val itemKeysProvider: () -> List<Any>,
    private val onMove: (fromIndex: Int, toIndex: Int) -> Unit,
    private val onDragEnd: () -> Unit
) {
    var draggingKey by mutableStateOf<Any?>(null)
        private set
    var dragOffsetY by mutableFloatStateOf(0f)
        private set
    private var lastSwapLayoutInfo: androidx.compose.foundation.lazy.LazyListLayoutInfo? = null
    private var lastActiveDataIdx: Int = -1

    fun startDrag(key: Any) {
        draggingKey = key
        dragOffsetY = 0f
        lastSwapLayoutInfo = null
        val keys = itemKeysProvider()
        lastActiveDataIdx = keys.indexOf(key)
    }

    fun onDragBy(deltaY: Float) {
        val activeKey = draggingKey ?: return
        dragOffsetY += deltaY
        val layoutInfo = listState.layoutInfo
        // Wait for Compose to complete layout after the previous swap so stale item offsets
        // never cause immediate back-and-forth oscillation.
        if (layoutInfo === lastSwapLayoutInfo) return

        val keys = itemKeysProvider()
        val currentDataIdx = if (lastActiveDataIdx in keys.indices && keys[lastActiveDataIdx] == activeKey) {
            lastActiveDataIdx
        } else {
            keys.indexOf(activeKey).also { lastActiveDataIdx = it }
        }
        if (currentDataIdx !in keys.indices) return

        val visible = layoutInfo.visibleItemsInfo
        var visIdx = -1
        for (i in visible.indices) {
            if (visible[i].key == activeKey) {
                visIdx = i
                break
            }
        }
        if (visIdx < 0) return
        val currentInfo = visible[visIdx]

        val draggedCenter = currentInfo.offset + dragOffsetY + currentInfo.size / 2f
        if (dragOffsetY > 0f && currentDataIdx < keys.lastIndex) {
            val nextKey = keys[currentDataIdx + 1]
            val candidateNext = visible.getOrNull(visIdx + 1)
            val nextInfo = if (candidateNext != null && candidateNext.key == nextKey) {
                candidateNext
            } else {
                visible.firstOrNull { it.key == nextKey }
            }
            if (nextInfo != null &&
                nextInfo.index == currentInfo.index + 1 &&
                nextInfo.offset > currentInfo.offset &&
                draggedCenter > nextInfo.offset + nextInfo.size / 2f
            ) {
                val spacing = (nextInfo.offset - (currentInfo.offset + currentInfo.size)).coerceAtLeast(0)
                val firstVisibleIdx = listState.firstVisibleItemIndex
                val firstVisibleOffset = listState.firstVisibleItemScrollOffset
                lastSwapLayoutInfo = layoutInfo
                lastActiveDataIdx = currentDataIdx + 1
                onMove(currentDataIdx, currentDataIdx + 1)
                if (currentInfo.index == firstVisibleIdx || nextInfo.index == firstVisibleIdx) {
                    listState.requestScrollToItem(firstVisibleIdx, firstVisibleOffset)
                }
                dragOffsetY -= (nextInfo.size + spacing).toFloat()
            }
        } else if (dragOffsetY < 0f && currentDataIdx > 0) {
            val prevKey = keys[currentDataIdx - 1]
            val candidatePrev = visible.getOrNull(visIdx - 1)
            val prevInfo = if (candidatePrev != null && candidatePrev.key == prevKey) {
                candidatePrev
            } else {
                visible.firstOrNull { it.key == prevKey }
            }
            if (prevInfo != null &&
                prevInfo.index == currentInfo.index - 1 &&
                prevInfo.offset < currentInfo.offset &&
                draggedCenter < prevInfo.offset + prevInfo.size / 2f
            ) {
                val firstVisibleIdx = listState.firstVisibleItemIndex
                val firstVisibleOffset = listState.firstVisibleItemScrollOffset
                lastSwapLayoutInfo = layoutInfo
                lastActiveDataIdx = currentDataIdx - 1
                onMove(currentDataIdx, currentDataIdx - 1)
                if (currentInfo.index == firstVisibleIdx || prevInfo.index == firstVisibleIdx) {
                    listState.requestScrollToItem(firstVisibleIdx, firstVisibleOffset)
                }
                dragOffsetY -= (prevInfo.offset - currentInfo.offset).toFloat()
            }
        }
    }

    fun endDrag() {
        val hadDrag = draggingKey != null
        draggingKey = null
        dragOffsetY = 0f
        lastSwapLayoutInfo = null
        lastActiveDataIdx = -1
        if (hadDrag) {
            onDragEnd()
        }
    }
}

@Composable
fun rememberDragReorderListState(
    listState: LazyListState,
    itemKeys: () -> List<Any>,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit,
    onDragEnd: () -> Unit = {}
): DragReorderListState {
    val density = LocalDensity.current
    val edgeThresholdPx = remember(density) { with(density) { 56.dp.toPx() } }
    val minScrollStepPx = remember(density) { with(density) { 2.5.dp.toPx() } }
    val maxScrollStepPx = remember(density) { with(density) { 10.dp.toPx() } }
    val latestKeys = androidx.compose.runtime.rememberUpdatedState(itemKeys)
    val latestOnMove = androidx.compose.runtime.rememberUpdatedState(onMove)
    val latestOnDragEnd = androidx.compose.runtime.rememberUpdatedState(onDragEnd)
    val reorderState = remember(listState) {
        DragReorderListState(
            listState = listState,
            itemKeysProvider = { latestKeys.value.invoke() },
            onMove = { from, to -> latestOnMove.value.invoke(from, to) },
            onDragEnd = { latestOnDragEnd.value.invoke() }
        )
    }

    // Re-evaluate pending swaps once LazyColumn finishes measuring/laying out after a swap
    LaunchedEffect(reorderState.draggingKey) {
        if (reorderState.draggingKey == null) return@LaunchedEffect
        androidx.compose.runtime.snapshotFlow { listState.layoutInfo }
            .collect {
                if (reorderState.draggingKey != null) {
                    reorderState.onDragBy(0f)
                }
            }
    }

    // Frame-paced proportional edge auto-scroll when dragging near top or bottom of viewport
    LaunchedEffect(reorderState.draggingKey) {
        val activeKey = reorderState.draggingKey ?: return@LaunchedEffect
        while (isActive && reorderState.draggingKey == activeKey) {
            val scrollAmount = androidx.compose.runtime.withFrameNanos {
                val layoutInfo = listState.layoutInfo
                val info = layoutInfo.visibleItemsInfo.firstOrNull { it.key == activeKey }
                if (info != null) {
                    val startOffset = layoutInfo.viewportStartOffset.toFloat()
                    val endOffset = layoutInfo.viewportEndOffset.toFloat()
                    val topEdge = info.offset + reorderState.dragOffsetY
                    val bottomEdge = topEdge + info.size
                    val topZone = startOffset + edgeThresholdPx
                    val bottomZone = endOffset - edgeThresholdPx
                    when {
                        topEdge < topZone && listState.canScrollBackward -> {
                            val ratio = ((topZone - topEdge) / edgeThresholdPx).coerceIn(0f, 1f)
                            -(minScrollStepPx + (maxScrollStepPx - minScrollStepPx) * ratio)
                        }
                        bottomEdge > bottomZone && listState.canScrollForward -> {
                            val ratio = ((bottomEdge - bottomZone) / edgeThresholdPx).coerceIn(0f, 1f)
                            minScrollStepPx + (maxScrollStepPx - minScrollStepPx) * ratio
                        }
                        else -> 0f
                    }
                } else {
                    0f
                }
            }
            if (scrollAmount != 0f && reorderState.draggingKey == activeKey) {
                val consumed = listState.scrollBy(scrollAmount)
                if (consumed != 0f && reorderState.draggingKey == activeKey) {
                    reorderState.onDragBy(consumed)
                }
            }
        }
    }

    return reorderState
}

@Composable
fun Modifier.dragReorderItem(
    reorderState: DragReorderListState,
    key: Any
): Modifier {
    val isDragging by remember(reorderState, key) {
        derivedStateOf { reorderState.draggingKey == key }
    }
    val highlightColor = LocalCadenceTheme.current.primaryContainer.copy(alpha = 0.35f)
    return this
        .zIndex(if (isDragging) 1f else 0f)
        .graphicsLayer {
            val active = reorderState.draggingKey == key
            translationY = if (active) reorderState.dragOffsetY else 0f
        }
        .drawBehind {
            if (isDragging) {
                drawRect(highlightColor)
            }
        }
}

@Composable
fun DragReorderHandle(
    reorderState: DragReorderListState,
    itemKey: Any,
    contentDescription: String = "Drag to reorder",
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val haptic = LocalHapticFeedback.current
    val isDragging by remember(reorderState, itemKey) {
        derivedStateOf { reorderState.draggingKey == itemKey }
    }
    var handleCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    Box(
        modifier = modifier
            .size(48.dp)
            .semantics(mergeDescendants = true) {}
            .onGloballyPositioned { handleCoords = it }
            .pointerInput(itemKey, reorderState) {
                fun resolveRootY(localPos: Offset): Float? {
                    val coords = handleCoords?.takeIf { it.isAttached } ?: return null
                    return coords.localToRoot(localPos).y
                }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    reorderState.startDrag(itemKey)
                    var lastRootY = resolveRootY(down.position)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                                ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()
                            val currentRootY = resolveRootY(change.position)
                            if (currentRootY != null) {
                                val prevRootY = lastRootY
                                lastRootY = currentRootY
                                if (prevRootY != null) {
                                    val deltaY = currentRootY - prevRootY
                                    if (deltaY != 0f) {
                                        reorderState.onDragBy(deltaY)
                                    }
                                }
                            }
                        }
                    } finally {
                        reorderState.endDrag()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = AppIcons.DragHandle,
            contentDescription = contentDescription,
            tint = if (isDragging) MaterialTheme.colors.primary else ext.subtleText,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Adaptive Material 2 TopAppBar that automatically hides the title when navigation + action icons
 * leave insufficient horizontal room (preventing cramped 2-letter vertical title wrapping).
 */
@Composable
fun CadenceAdaptiveTopBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    backgroundColor: Color = LocalCadenceTheme.current.elevatedSurface,
    contentColor: Color = MaterialTheme.colors.onSurface,
    elevation: Dp = 0.dp,
    minTitleWidthDp: Dp = 116.dp
) {
    Surface(
        color = backgroundColor,
        contentColor = contentColor,
        elevation = elevation,
        modifier = modifier.fillMaxWidth()
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material.LocalContentColor provides contentColor
        ) {
            Layout(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 4.dp),
                content = {
                    if (navigationIcon != null) {
                        Box(contentAlignment = Alignment.Center) { navigationIcon() }
                    } else {
                        Spacer(Modifier.width(12.dp))
                    }
                    Box(contentAlignment = Alignment.CenterStart) { title() }
                    Row(verticalAlignment = Alignment.CenterVertically, content = actions)
                }
            ) { measurables, constraints ->
                val heightPx = constraints.maxHeight.coerceAtLeast(1)
                val loose = Constraints(
                    minWidth = 0,
                    maxWidth = constraints.maxWidth,
                    minHeight = 0,
                    maxHeight = heightPx
                )
                val navPlaceable = measurables[0].measure(loose)
                val actionsPlaceable = measurables[2].measure(loose)
                val horizontalGapPx = 12.dp.roundToPx()
                val minTitlePx = minTitleWidthDp.roundToPx()
                val remaining = (constraints.maxWidth - navPlaceable.width - actionsPlaceable.width - horizontalGapPx)
                    .coerceAtLeast(0)
                val titlePlaceable: Placeable? = if (remaining >= minTitlePx) {
                    measurables[1].measure(
                        Constraints(
                            minWidth = 0,
                            maxWidth = remaining,
                            minHeight = 0,
                            maxHeight = heightPx
                        )
                    )
                } else {
                    null
                }
                layout(constraints.maxWidth, heightPx) {
                    navPlaceable.placeRelative(0, (heightPx - navPlaceable.height) / 2)
                    titlePlaceable?.placeRelative(
                        x = navPlaceable.width + 4.dp.roundToPx(),
                        y = (heightPx - titlePlaceable.height) / 2
                    )
                    actionsPlaceable.placeRelative(
                        x = (constraints.maxWidth - actionsPlaceable.width).coerceAtLeast(0),
                        y = (heightPx - actionsPlaceable.height) / 2
                    )
                }
            }
        }
    }
}

@Composable
fun ArtistArtworkSearchDialog(
    artistName: String,
    searchState: ArtistArtworkSearchState,
    hasCustomOverride: Boolean,
    onSearch: (String) -> Unit,
    onSelectUrl: (String) -> Unit,
    onPickLocalImage: (Uri) -> Unit,
    onResetDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    var query by remember(artistName) { mutableStateOf(artistName) }
    val pickPhotoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickLocalImage(uri)
            onDismiss()
        }
    }

    LaunchedEffect(artistName) {
        if (artistName.isNotBlank() && searchState.artistName != artistName && !searchState.isSearching) {
            onSearch(artistName)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = onDismiss)
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colors.surface,
            elevation = if (ext.isLiteSpeed) 0.dp else 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.xl)
                .testTag("artist_artwork_search_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(CadenceSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(AppIcons.PhotoLibrary, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Artist Artwork • ${cleanUiTag(artistName)}",
                        style = MaterialTheme.typography.h6,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Artist query") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onSearch(query) },
                        enabled = query.isNotBlank() && !searchState.isSearching,
                        shape = MaterialTheme.shapes.small,
                        elevation = cadenceButtonElevation(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .fillMaxHeight()
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Search", modifier = Modifier.size(18.dp))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                ) {
                    OutlinedButton(
                        onClick = {
                            pickPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(AppIcons.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        SingleLineButtonLabel("CHOOSE PHOTO")
                    }
                    if (hasCustomOverride) {
                        TextButton(
                            onClick = {
                                onResetDefault()
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            SingleLineButtonLabel("RESET DEFAULT", color = MaterialTheme.colors.error)
                        }
                    }
                }
                if (searchState.isSearching) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                if (searchState.statusText.isNotBlank()) {
                    Text(
                        text = searchState.statusText,
                        style = MaterialTheme.typography.caption,
                        color = ext.subtleText
                    )
                }
                val validCandidates = remember(searchState.candidates) {
                    searchState.candidates.filter { !it.artworkUrl.isNullOrBlank() }
                }
                if (validCandidates.isNotEmpty()) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp, max = 320.dp)
                    ) {
                        items(validCandidates, key = { "${it.provider.name}_${it.externalId}_${it.artworkUrl}" }) { cand ->
                            val url = cand.artworkUrl.orEmpty()
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ext.tonalSurface)
                                    .clickable {
                                        onSelectUrl(url)
                                        onDismiss()
                                    }
                                    .padding(6.dp)
                            ) {
                                AsyncImage(
                                    model = url,
                                    contentDescription = cand.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = cand.title,
                                    style = MaterialTheme.typography.caption,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = cand.provider.displayName,
                                    style = MaterialTheme.typography.overline,
                                    color = ext.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackCardGridItem(
    track: TrackEntity,
    isPlayingCurrent: Boolean,
    isSelected: Boolean = false,
    selectionMode: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onMoreClick: () -> Unit,
    subtitleOverride: String? = null,
    statusBadge: String? = null,
    progressFraction: Float? = null,
    isIndeterminateProgress: Boolean = false,
    dimContent: Boolean = false,
    placeholderKind: ArtworkKind = ArtworkKind.TRACK,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val ratingMode = LocalRatingSystemMode.current
    val displayTitle = cleanUiTag(track.title)
    val displayArtist = cleanUiTag(track.artist)
    val gesturePrefs = LocalGesturePrefs.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = when {
            isSelected -> ext.primaryContainer.copy(alpha = 0.55f)
            isPlayingCurrent -> ext.primaryContainer.copy(alpha = 0.28f)
            else -> MaterialTheme.colors.surface
        },
        border = BorderStroke(
            0.6.dp,
            when {
                isSelected || isPlayingCurrent -> MaterialTheme.colors.primary
                else -> ext.subtleBorder
            }
        ),
        elevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
            .testTag("track_card_${track.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .cadenceSpringBackFocusZoom(
                        enabled = gesturePrefs.pinchCoverFocusZoom,
                        hapticEnabled = gesturePrefs.hapticFeedback
                    )
            ) {
                TrackArtwork(
                    artworkUri = track.artworkUri,
                    contentUri = track.contentUri,
                    contentDescription = displayTitle,
                    placeholderKind = placeholderKind,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 0.dp
                )
                if (selectionMode) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { onClick() },
                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                    )
                }
                if (!statusBadge.isNullOrBlank()) {
                    val isLive = statusBadge.equals("LIVE", ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isLive && isPlayingCurrent) MaterialTheme.colors.primary else MaterialTheme.colors.surface.copy(alpha = 0.90f),
                        elevation = 0.dp,
                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                    ) {
                        Text(
                            text = statusBadge,
                            style = MaterialTheme.typography.overline,
                            fontWeight = FontWeight.Bold,
                            color = if (isLive && isPlayingCurrent) MaterialTheme.colors.onPrimary else MaterialTheme.colors.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (isPlayingCurrent) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colors.primary,
                        elevation = 0.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                            MiniEqualizerBars(isAnimating = true, color = MaterialTheme.colors.onPrimary)
                        }
                    }
                }
                if (isIndeterminateProgress) {
                    LinearProgressIndicator(
                        color = MaterialTheme.colors.primary,
                        backgroundColor = ext.dividerColor,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                } else if (progressFraction != null) {
                    LinearProgressIndicator(
                        progress = progressFraction.coerceIn(0f, 1f),
                        color = MaterialTheme.colors.primary,
                        backgroundColor = ext.dividerColor,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.subtitle2,
                        color = when {
                            isPlayingCurrent -> MaterialTheme.colors.primary
                            dimContent -> ext.subtleText
                            else -> MaterialTheme.colors.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val durLabel = remember(track.durationMs) { TextNormalizer.formatDuration(track.durationMs) }
                    val subtitleLine = remember(subtitleOverride, displayArtist, durLabel) {
                        when {
                            !subtitleOverride.isNullOrBlank() -> subtitleOverride
                            displayArtist.isNotBlank() -> "$displayArtist • $durLabel"
                            else -> durLabel
                        }
                    }
                    Text(
                        text = subtitleLine,
                        style = MaterialTheme.typography.caption.tabular(),
                        color = ext.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!selectionMode) {
                    if (ratingMode == RatingSystemMode.HEARTS && track.isFavorite) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = "Favorite",
                            tint = MaterialTheme.colors.secondary,
                            modifier = Modifier.size(13.dp)
                        )
                    } else if (ratingMode == RatingSystemMode.STARS && track.rating > 0) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "${track.rating} stars",
                            tint = MaterialTheme.colors.primary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onMoreClick,
                    modifier = Modifier
                        .size(30.dp)
                        .testTag("track_card_more_${track.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Track actions",
                        tint = ext.subtleText,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CadenceCollectionCard(
    title: String,
    subtitle: String,
    artworkUri: String?,
    placeholderKind: ArtworkKind = ArtworkKind.ALBUM,
    badgeText: String? = null,
    isHighlighted: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isHighlighted) ext.primaryContainer.copy(alpha = 0.28f) else MaterialTheme.colors.surface,
        border = BorderStroke(0.6.dp, if (isHighlighted) MaterialTheme.colors.primary else ext.subtleBorder),
        elevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .cadenceSpringBackFocusZoom(
                        enabled = gesturePrefs.pinchCoverFocusZoom,
                        hapticEnabled = gesturePrefs.hapticFeedback
                    )
            ) {
                TrackArtwork(
                    artworkUri = artworkUri,
                    contentUri = null,
                    contentDescription = title,
                    placeholderKind = placeholderKind,
                    placeholderSeed = title,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 0.dp
                )
                if (!badgeText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colors.primary,
                        elevation = 0.dp,
                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.overline.tabular(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colors.onPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = cleanUiTag(title),
                        style = MaterialTheme.typography.subtitle2,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isHighlighted) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = cleanUiTag(subtitle),
                        style = MaterialTheme.typography.caption,
                        color = ext.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onMoreClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "More actions for $title",
                        tint = ext.subtleText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlaylistShortcutCardRow(
    title: String,
    subtitle: String,
    trailingMeta: String? = null,
    leadingIcon: ImageVector? = null,
    customLeading: (@Composable () -> Unit)? = null,
    isSelected: Boolean = false,
    selectionMode: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onMoreClick: () -> Unit,
    onSwipePlayNext: (() -> Unit)? = null,
    onSwipeAddToQueue: (() -> Unit)? = null,
    showDivider: Boolean = true,
    horizontalMargin: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val isCompact = LocalIsCompactWidth.current
    val vPad = ext.config.density.rowVerticalPaddingDp.dp
    val hStartPad = CadenceSpacing.lg
    val displayTitle = cleanUiTag(title)
    val displaySubtitle = cleanUiTag(subtitle)
    val bgColor = if (isSelected) ext.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colors.surface
    val dividerColor = ext.dividerColor
    val hasLeading = customLeading != null || leadingIcon != null
    val indentDp = when {
        hasLeading -> if (selectionMode) 112.dp else 76.dp
        else -> 16.dp
    }

    val collectionSwipeEnabled = gesturePrefs.swipeCollectionRowActions && !selectionMode &&
        (onSwipePlayNext != null || onSwipeAddToQueue != null)
    val primaryColor = MaterialTheme.colors.primary
    val secondaryColor = MaterialTheme.colors.secondary
    val swipeRight = remember(collectionSwipeEnabled, onSwipePlayNext, primaryColor, ext.primaryContainer) {
        if (collectionSwipeEnabled && onSwipePlayNext != null) {
            RowSwipeAction(
                label = "Play Next",
                icon = AppIcons.QueueMusic,
                tintColor = primaryColor,
                backgroundColor = ext.primaryContainer,
                onTrigger = onSwipePlayNext
            )
        } else null
    }
    val swipeLeft = remember(collectionSwipeEnabled, onSwipeAddToQueue, secondaryColor, ext.secondaryContainer) {
        if (collectionSwipeEnabled && onSwipeAddToQueue != null) {
            RowSwipeAction(
                label = "Add Queue",
                icon = AppIcons.PlaylistAdd,
                tintColor = secondaryColor,
                backgroundColor = ext.secondaryContainer,
                onTrigger = onSwipeAddToQueue
            )
        } else null
    }

    SwipeableRowContainer(
        enabled = collectionSwipeEnabled,
        hapticEnabled = gesturePrefs.hapticFeedback,
        swipeRightAction = swipeRight,
        swipeLeftAction = swipeLeft,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalMargin)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgColor)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .drawBehind {
                    if (showDivider) {
                        val strokePx = 0.6.dp.toPx()
                        val y = size.height - strokePx / 2f
                        drawLine(
                            color = dividerColor,
                            start = Offset(indentDp.toPx(), y),
                            end = Offset(size.width, y),
                            strokeWidth = strokePx
                        )
                    }
                }
                .padding(start = hStartPad, end = CadenceSpacing.xs, top = vPad, bottom = vPad),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectionMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onClick() },
                    modifier = Modifier.padding(end = CadenceSpacing.xs)
                )
            }
            when {
                customLeading != null -> {
                    customLeading()
                    Spacer(Modifier.width(if (isCompact) CadenceSpacing.md else CadenceSpacing.lg))
                }
                leadingIcon != null -> {
                    Box(
                        modifier = Modifier
                            .size(if (isCompact) 44.dp else 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ext.primaryContainer.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colors.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(if (isCompact) CadenceSpacing.md else CadenceSpacing.lg))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.subtitle1,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (displaySubtitle.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = displaySubtitle,
                        style = MaterialTheme.typography.body2,
                        color = ext.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!trailingMeta.isNullOrBlank()) {
                Spacer(Modifier.width(CadenceSpacing.sm))
                Text(
                    text = trailingMeta,
                    style = MaterialTheme.typography.caption.tabular(),
                    color = ext.subtleText
                )
            }
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "More actions for $displayTitle",
                    tint = ext.subtleText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlaylistCardGridItem(
    title: String,
    subtitle: String,
    badgeText: String? = null,
    coverItems: List<PlaylistCoverTuple> = emptyList(),
    fallbackIcon: ImageVector? = null,
    isSelected: Boolean = false,
    selectionMode: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val displayTitle = cleanUiTag(title)
    val displaySubtitle = cleanUiTag(subtitle)
    val gesturePrefs = LocalGesturePrefs.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) ext.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colors.surface,
        border = BorderStroke(0.6.dp, if (isSelected) MaterialTheme.colors.primary else ext.subtleBorder),
        elevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .cadenceSpringBackFocusZoom(
                        enabled = gesturePrefs.pinchCoverFocusZoom,
                        hapticEnabled = gesturePrefs.hapticFeedback
                    )
            ) {
                if (fallbackIcon != null && coverItems.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(0.dp),
                        color = ext.primaryContainer.copy(alpha = 0.48f),
                        elevation = 0.dp,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = fallbackIcon,
                                contentDescription = displayTitle,
                                tint = MaterialTheme.colors.primary,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                } else {
                    PlaylistCollageArtwork(
                        items = coverItems,
                        playlistName = displayTitle,
                        cornerRadius = 0.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (selectionMode) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { onClick() },
                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                    )
                }
                if (!badgeText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ext.elevatedSurface.copy(alpha = 0.9f),
                        border = BorderStroke(0.5.dp, ext.subtleBorder),
                        elevation = 0.dp,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.overline,
                            color = MaterialTheme.colors.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(displayTitle, style = MaterialTheme.typography.subtitle2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = displaySubtitle,
                        style = MaterialTheme.typography.caption.tabular(),
                        color = ext.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onMoreClick,
                    modifier = Modifier
                        .size(30.dp)
                        .testTag("playlist_card_more_$displayTitle")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Playlist actions",
                        tint = ext.subtleText,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun GestureSettingsScreen(
    settings: AppSettingsSnapshot,
    onUpdateSettings: ((AppSettingsSnapshot) -> AppSettingsSnapshot) -> Unit,
    onBack: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    BackHandler(onBack = onBack)
    Surface(
        color = MaterialTheme.colors.background,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("gesture_editor_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CadenceAdaptiveTopBar(
                elevation = 0.dp,
                modifier = Modifier.cadenceDoubleTapHeaderToTop(
                    enabled = gesturePrefs.doubleTapHeaderScrollTop,
                    hapticEnabled = gesturePrefs.hapticFeedback
                ) { scope.launch { listState.scrollToItem(0) } },
                title = {
                    Text(
                        text = "Gesture Controls",
                        style = MaterialTheme.typography.h6,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close Gesture Editor")
                    }
                },
                actions = {
                    TextButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("gesture_editor_done")
                    ) {
                        SingleLineButtonLabel("DONE", color = MaterialTheme.colors.primary)
                    }
                }
            )
            Divider(color = ext.dividerColor, thickness = 0.6.dp)

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = CadenceSpacing.xxl)
            ) {
                item(key = "gesture_intro_band") {
                    Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Customize playback, list swipes, tab paging, lyrics zoom, slider resets, and motion haptics across Octave.",
                            style = MaterialTheme.typography.body2,
                            color = ext.subtleText,
                            modifier = Modifier.padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.md)
                        )
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Spacer(Modifier.height(CadenceSpacing.sm))
                }

                item(key = "gesture_now_playing_band") {
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            FullWidthDialogSectionHeader("Now Playing & Cover Art")
                            SettingsDropdownRow(
                                title = "Double-Tap Cover Art",
                                subtitle = "Action triggered when double-tapping center of full player artwork",
                                selectedLabel = settings.doubleTapCoverAction.label,
                                options = DoubleTapCoverAction.entries.map { SettingsOptionItem(it, it.label) },
                                selectedValue = settings.doubleTapCoverAction,
                                onSelect = { action -> onUpdateSettings { it.copy(doubleTapCoverAction = action) } },
                                icon = AppIcons.TouchApp
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Double-Tap Cover Edges to Seek",
                                subtitle = "Double-tap left or right third of album art to seek backward or forward",
                                checked = settings.playerCoverEdgeDoubleTapSeekEnabled,
                                icon = AppIcons.TouchApp,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(playerCoverEdgeDoubleTapSeekEnabled = v) } }
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Swipe Cover Art Left / Right",
                                subtitle = "Skip to next or previous track on full player artwork",
                                checked = settings.swipeArtworkToSkip,
                                icon = AppIcons.Swipe,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(swipeArtworkToSkip = v) } }
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Swipe Full Player Down to Close",
                                subtitle = "Pull down smoothly from Now Playing to collapse over the app",
                                checked = settings.swipeNowPlayingToClose,
                                icon = Icons.Default.KeyboardArrowDown,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(swipeNowPlayingToClose = v) } }
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Pinch Cover Art to Focus Zoom",
                                subtitle = "Pinch any cover artwork (inline or full viewer) to zoom and smoothly spring back on release",
                                checked = settings.pinchCoverFocusZoomEnabled,
                                icon = AppIcons.TouchApp,
                                modifier = Modifier.testTag("gesture_toggle_pinch_cover_zoom"),
                                onCheckedChange = { v -> onUpdateSettings { it.copy(pinchCoverFocusZoomEnabled = v) } }
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Title Copy, Remaining Time & Quick Controls",
                                subtitle = "Long-press title to copy, tap remaining time for total duration, long-press speed/skip/shuffle",
                                checked = settings.playerMetadataGesturesEnabled,
                                icon = AppIcons.ContentCopy,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(playerMetadataGesturesEnabled = v) } }
                            )
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Spacer(Modifier.height(CadenceSpacing.sm))
                }

                item(key = "gesture_mini_player_band") {
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            FullWidthDialogSectionHeader("Mini Player & Press Gestures")
                            SettingsSwitchRow(
                                title = "Swipe Mini Player Up to Open",
                                subtitle = "Drag upward from the bottom mini player to expand Now Playing",
                                checked = settings.swipeMiniPlayerToOpenNowPlaying,
                                icon = AppIcons.ExpandLess,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(swipeMiniPlayerToOpenNowPlaying = v) } }
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Swipe Mini Player Left / Right",
                                subtitle = "Swipe horizontally on the mini player bar to skip tracks",
                                checked = settings.miniPlayerSwipeHorizontalToSkip,
                                icon = AppIcons.Swipe,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(miniPlayerSwipeHorizontalToSkip = v) } }
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Double-Tap Mini Artwork to Play / Pause",
                                subtitle = "Double-tap the mini player album art thumbnail without delaying normal taps",
                                checked = settings.miniPlayerDoubleTapPlayPauseEnabled,
                                icon = AppIcons.TouchApp,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(miniPlayerDoubleTapPlayPauseEnabled = v) } }
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Mini Player Quick Track-Bar Gestures",
                                subtitle = "Double-tap song info on the mini bar to toggle favorite",
                                checked = settings.miniBarAdvancedGesturesEnabled,
                                icon = Icons.Default.Favorite,
                                modifier = Modifier.testTag("gesture_toggle_mini_advanced"),
                                onCheckedChange = { v -> onUpdateSettings { it.copy(miniBarAdvancedGesturesEnabled = v) } }
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Swipe Mini Player Down for Queue",
                                subtitle = "Pull downward on the bottom mini player to jump straight to the active queue",
                                checked = settings.miniPlayerSwipeDownQueueEnabled,
                                icon = AppIcons.QueueMusic,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(miniPlayerSwipeDownQueueEnabled = v) } }
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Card & Button Press Motion Feedback",
                                subtitle = "Subtle tactile spring scale when pressing cards, chips, and tiles",
                                checked = settings.cardQuickGesturesEnabled,
                                icon = AppIcons.TouchApp,
                                modifier = Modifier.testTag("gesture_toggle_card_press"),
                                onCheckedChange = { v -> onUpdateSettings { it.copy(cardQuickGesturesEnabled = v) } }
                            )
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Spacer(Modifier.height(CadenceSpacing.sm))
                }

                item(key = "gesture_lists_navigation_band") {
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            FullWidthDialogSectionHeader("Library, Queues, Grids & Tools")
                            SettingsSwitchRow(
                                title = "Swipe Track Rows (Play Next / Favorite)",
                                subtitle = "Swipe right on tracks for Play Next, swipe left to toggle Favorite",
                                checked = settings.swipeTrackRowActionsEnabled,
                                icon = AppIcons.QueueMusic,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(swipeTrackRowActionsEnabled = v) } }
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Swipe Queue Rows (Move Next / Remove)",
                                subtitle = "Swipe right on queued tracks to move next; swipe left to remove",
                                checked = settings.quickSwipeQueueActionsEnabled,
                                icon = AppIcons.PlaylistPlay,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(quickSwipeQueueActionsEnabled = v) } }
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Swipe Collection & Playlist Rows",
                                subtitle = "Swipe right on albums, artists, or playlists for Play Next; left to enqueue",
                                checked = settings.swipeCollectionRowActionsEnabled,
                                icon = AppIcons.PlaylistAdd,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(swipeCollectionRowActionsEnabled = v) } }
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Pinch Grids to Adjust Columns",
                                subtitle = "Pinch in or out on Song, Album, and Artist grids to change column density",
                                checked = settings.pinchGridColumnsEnabled,
                                icon = AppIcons.GridView,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(pinchGridColumnsEnabled = v) } }
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Swipe Between Library, Queue & Lyrics Tabs",
                                subtitle = "Horizontal paging across tabs in Library, Queue/History, and Lyrics Studio",
                                checked = settings.swipeLibraryTabsEnabled,
                                icon = AppIcons.Swipe,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(swipeLibraryTabsEnabled = v) } }
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Double-Tap Headers to Scroll Top",
                                subtitle = "Double-tap screen headers across Home, Library, Search, Queue, and Tools to jump to top",
                                checked = settings.doubleTapHeaderScrollTopEnabled,
                                icon = AppIcons.ExpandLess,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(doubleTapHeaderScrollTopEnabled = v) } }
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Double-Tap Sliders to Reset",
                                subtitle = "Reset EQ bands, playback speed, balance, timer, and trim markers by double-tapping",
                                checked = settings.doubleTapSliderResetEnabled,
                                icon = Icons.Default.Refresh,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(doubleTapSliderResetEnabled = v) } }
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Pinch Lyrics to Resize Text",
                                subtitle = "Pinch zoom inside the synced lyrics viewer to adjust font size",
                                checked = settings.pinchLyricsToZoomEnabled,
                                icon = AppIcons.Lyrics,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(pinchLyricsToZoomEnabled = v) } }
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Story Recap Edge-Tap Navigation",
                                subtitle = "Tap left or right edges in Month & Year in Music stories to jump pages",
                                checked = settings.storyEdgeTapNavEnabled,
                                icon = AppIcons.TouchApp,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(storyEdgeTapNavEnabled = v) } }
                            )
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Spacer(Modifier.height(CadenceSpacing.sm))
                }

                item(key = "gesture_device_motion_band") {
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            FullWidthDialogSectionHeader("Device Motion & Haptics")
                            SettingsSwitchRow(
                                title = "Gesture Haptic Feedback",
                                subtitle = "Subtle tactile confirmation when swipe thresholds and double-taps trigger",
                                checked = settings.hapticFeedbackEnabled,
                                icon = AppIcons.Vibration,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(hapticFeedbackEnabled = v) } }
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsSwitchRow(
                                title = "Shake Phone to Skip Track",
                                subtitle = "Quick wrist shake advances to the next track",
                                checked = settings.shakeToSkipEnabled,
                                icon = AppIcons.Vibration,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(shakeToSkipEnabled = v) } }
                            )
                            if (settings.shakeToSkipEnabled) {
                                Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.sm)
                                        .cadenceSliderDoubleTapReset(
                                            enabled = settings.doubleTapSliderResetEnabled,
                                            hapticEnabled = settings.hapticFeedbackEnabled
                                        ) { onUpdateSettings { it.copy(shakeToSkipThreshold = 14.5f) } }
                                ) {
                                    Text(
                                        text = "Shake Sensitivity Threshold: ${String.format("%.1f m/s²", settings.shakeToSkipThreshold)}",
                                        style = MaterialTheme.typography.caption.tabular(),
                                        color = ext.subtleText
                                    )
                                    Slider(
                                        value = settings.shakeToSkipThreshold,
                                        onValueChange = { s -> onUpdateSettings { it.copy(shakeToSkipThreshold = s) } },
                                        valueRange = 9.5f..24.0f
                                    )
                                }
                            }
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UnifiedThemesSection(
    currentConfig: ThemeConfig,
    customThemes: List<CustomThemeEntity>,
    horizontalPadding: Dp = CadenceSpacing.lg,
    title: String = "Themes",
    onSelectPreset: (CuratedThemePreset) -> Unit,
    onSelectCustomTheme: (ThemeConfig, String) -> Unit,
    onDeleteCustomTheme: ((Long) -> Unit)? = null,
    onRenameCustomTheme: ((CustomThemeEntity, String) -> Unit)? = null,
    onOverwriteCustomTheme: ((CustomThemeEntity) -> Unit)? = null,
    onDuplicateTheme: ((ThemeConfig, String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val haptic = LocalHapticFeedback.current
    val json = remember { Json { ignoreUnknownKeys = true; encodeDefaults = true } }
    val decodedCustomThemes = remember(customThemes) {
        customThemes.mapNotNull { entity ->
            runCatching { json.decodeFromString<ThemeConfig>(entity.configJson) }.getOrNull()?.let { cfg ->
                entity to cfg
            }
        }
    }

    var renameTarget by remember { mutableStateOf<CustomThemeEntity?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var duplicateTarget by remember { mutableStateOf<Pair<ThemeConfig, String>?>(null) }
    var duplicateDraft by remember { mutableStateOf("") }

    renameTarget?.let { entity ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Theme", style = MaterialTheme.typography.h6) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    label = { Text("Theme name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = renameDraft.trim().isNotBlank(),
                    elevation = cadenceButtonElevation(),
                    onClick = {
                        onRenameCustomTheme?.invoke(entity, renameDraft.trim())
                        renameTarget = null
                    }
                ) { SingleLineButtonLabel("RENAME") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { SingleLineButtonLabel("CANCEL") }
            }
        )
    }

    duplicateTarget?.let { (cfgToSave, _) ->
        AlertDialog(
            onDismissRequest = { duplicateTarget = null },
            title = { Text("Save Theme Copy", style = MaterialTheme.typography.h6) },
            text = {
                OutlinedTextField(
                    value = duplicateDraft,
                    onValueChange = { duplicateDraft = it },
                    label = { Text("New custom theme name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = duplicateDraft.trim().isNotBlank(),
                    elevation = cadenceButtonElevation(),
                    onClick = {
                        onDuplicateTheme?.invoke(cfgToSave, duplicateDraft.trim())
                        duplicateTarget = null
                    }
                ) { SingleLineButtonLabel("SAVE COPY") }
            },
            dismissButton = {
                TextButton(onClick = { duplicateTarget = null }) { SingleLineButtonLabel("CANCEL") }
            }
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (title.isNotBlank()) {
            Text(
                text = title,
                style = MaterialTheme.typography.subtitle2,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = horizontalPadding)
            )
            Spacer(Modifier.height(CadenceSpacing.xs))
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
            modifier = Modifier.testTag("unified_themes_row")
        ) {
            // User-created custom themes first
            items(decodedCustomThemes, key = { (entity, _) -> "custom_${entity.id}" }) { (entity, parsedCfg) ->
                val selected = currentConfig.primaryHex == parsedCfg.primaryHex &&
                    currentConfig.secondaryHex == parsedCfg.secondaryHex &&
                    currentConfig.baseMode == parsedCfg.baseMode &&
                    currentConfig.tonalStyle == parsedCfg.tonalStyle &&
                    currentConfig.customBackgroundHex == parsedCfg.customBackgroundHex &&
                    currentConfig.customSurfaceHex == parsedCfg.customSurfaceHex &&
                    currentConfig.presetId == parsedCfg.presetId
                var menuOpen by remember(entity.id) { mutableStateOf(false) }

                Box {
                    Surface(
                        shape = RoundedCornerShape(CadenceRadius.sm),
                        color = if (selected) ext.primaryContainer else ext.elevatedSurface,
                        border = BorderStroke(
                            if (selected) 1.5.dp else 0.7.dp,
                            if (selected) MaterialTheme.colors.primary else ext.subtleBorder
                        ),
                        elevation = 0.dp,
                        modifier = Modifier
                            .width(152.dp)
                            .clip(RoundedCornerShape(CadenceRadius.sm))
                            .combinedClickable(
                                onClick = { onSelectCustomTheme(parsedCfg, entity.name) },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    menuOpen = true
                                }
                            )
                            .testTag("custom_theme_card_${entity.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(
                                start = CadenceSpacing.md,
                                end = 6.dp,
                                top = CadenceSpacing.sm,
                                bottom = CadenceSpacing.md
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(Modifier.size(18.dp).clip(CircleShape).background(Color(parsedCfg.primaryHex)).border(0.6.dp, ext.subtleBorder, CircleShape))
                                Box(Modifier.size(18.dp).clip(CircleShape).background(Color(parsedCfg.secondaryHex)).border(0.6.dp, ext.subtleBorder, CircleShape))
                                Spacer(Modifier.weight(1f))
                                IconButton(
                                    onClick = { menuOpen = true },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "Theme actions for ${entity.name}",
                                        tint = ext.subtleText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(CadenceSpacing.xs))
                            Text(
                                text = entity.name,
                                style = MaterialTheme.typography.subtitle2,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            Text(
                                text = "Custom • ${parsedCfg.tonalStyle.label}",
                                style = MaterialTheme.typography.caption,
                                color = ext.subtleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false }
                    ) {
                        DropdownMenuItem(onClick = {
                            menuOpen = false
                            onSelectCustomTheme(parsedCfg, entity.name)
                        }) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Apply Theme")
                        }
                        if (onRenameCustomTheme != null) {
                            DropdownMenuItem(onClick = {
                                menuOpen = false
                                renameDraft = entity.name
                                renameTarget = entity
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text("Rename Theme")
                            }
                        }
                        if (onOverwriteCustomTheme != null) {
                            DropdownMenuItem(onClick = {
                                menuOpen = false
                                onOverwriteCustomTheme(entity)
                            }) {
                                Icon(AppIcons.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text("Update with Current Colors")
                            }
                        }
                        if (onDuplicateTheme != null) {
                            DropdownMenuItem(onClick = {
                                menuOpen = false
                                duplicateDraft = "${entity.name} Copy"
                                duplicateTarget = parsedCfg to entity.name
                            }) {
                                Icon(AppIcons.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text("Duplicate Theme")
                            }
                        }
                        if (onDeleteCustomTheme != null) {
                            Divider(color = ext.dividerColor)
                            DropdownMenuItem(onClick = {
                                menuOpen = false
                                onDeleteCustomTheme(entity.id)
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colors.error, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text("Delete Theme", color = MaterialTheme.colors.error)
                            }
                        }
                    }
                }
            }

            // Built-in curated presets after user-created themes
            items(CuratedThemePresets, key = { "preset_${it.id}" }) { preset ->
                val selected = currentConfig.presetId == preset.id
                var menuOpen by remember(preset.id) { mutableStateOf(false) }
                val presetAsConfig = remember(preset, currentConfig) {
                    currentConfig.copy(
                        presetId = "custom_${preset.id}",
                        baseMode = preset.baseMode,
                        primaryHex = preset.primaryHex,
                        secondaryHex = preset.secondaryHex,
                        tonalStyle = preset.tonalStyle,
                        customBackgroundHex = preset.backgroundHex,
                        customSurfaceHex = preset.surfaceHex,
                        useDynamicSystemColors = false
                    )
                }

                Box {
                    CuratedThemePresetCard(
                        preset = preset,
                        selected = selected,
                        onClick = { onSelectPreset(preset) },
                        onLongClick = { menuOpen = true },
                        onMoreClick = { menuOpen = true }
                    )
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false }
                    ) {
                        DropdownMenuItem(onClick = {
                            menuOpen = false
                            onSelectPreset(preset)
                        }) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Apply Preset")
                        }
                        DropdownMenuItem(onClick = {
                            menuOpen = false
                            onSelectCustomTheme(presetAsConfig, preset.name)
                        }) {
                            Icon(AppIcons.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Load Colors into Editor")
                        }
                        if (onDuplicateTheme != null) {
                            DropdownMenuItem(onClick = {
                                menuOpen = false
                                duplicateDraft = "${preset.name} Custom"
                                duplicateTarget = presetAsConfig to preset.name
                            }) {
                                Icon(AppIcons.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text("Save a Custom Copy…")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChromeBookmarkShortcutChip(
    item: HomeShortcutItem,
    lastTrack: TrackEntity?,
    artistSummary: ArtistSummary?,
    albumSummary: AlbumSummary?,
    playlistCoverMap: Map<Long, List<PlaylistCoverTuple>>,
    mixCoverMap: Map<String, List<PlaylistCoverTuple>>,
    canRemove: Boolean,
    hasRemovedDefaults: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onRemove: () -> Unit,
    onRestoreDefaults: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val haptic = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    val displayTitle = cleanUiTag(item.title)
    val subtitleText = when (item.kind) {
        HomeShortcutKind.LAST_TRACK -> if (lastTrack != null) cleanUiTag(lastTrack.artist) else "Current track"
        HomeShortcutKind.LAST_PAGE -> "Recent page"
        HomeShortcutKind.ARTIST -> "Artist"
        HomeShortcutKind.ALBUM -> "Album"
        HomeShortcutKind.PLAYLIST -> "Playlist"
        HomeShortcutKind.MIX -> "Made for you"
        HomeShortcutKind.SMART_PLAYLIST -> "Smart list"
        HomeShortcutKind.FOLDER -> "Folder"
        HomeShortcutKind.GENRE -> "Genre"
        HomeShortcutKind.YEAR -> "Release year"
        HomeShortcutKind.TOOL -> when (item.targetKey) {
            "harmony", "vibe_builder" -> "Harmonic search"
            "trimmer" -> "Cut snippets"
            "merger" -> "Join tracks"
            "eq" -> "Audio DSP"
            "insights" -> "Listening stats"
            "white_noise" -> "Ambient loop"
            "smart_search" -> "Rule builder"
            "bookmarks" -> "Saved marks"
            else -> "Audio tool"
        }
        HomeShortcutKind.ACTION -> when (item.targetKey) {
            "shuffle_albums" -> "Play albums"
            "lossless" -> "Hi-Res audio"
            "unplayed" -> "Fresh tracks"
            "shuffle_favorites" -> "Play liked"
            "smart_lists" -> "Dynamic views"
            else -> "Quick action"
        }
    }

    Box {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colors.surface,
            border = BorderStroke(0.6.dp, ext.subtleBorder),
            elevation = 0.dp,
            modifier = Modifier
                .widthIn(min = 138.dp, max = 216.dp)
                .minimumInteractiveComponentSize()
                .combinedClickable(
                    onClick = onClick,
                    onLongClickLabel = "Shortcut options",
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuOpen = true
                    }
                )
                .testTag("home_bookmark_${item.id}")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (item.kind) {
                    HomeShortcutKind.LAST_TRACK -> {
                        if (lastTrack != null) {
                            TrackArtwork(
                                artworkUri = lastTrack.artworkUri,
                                contentUri = lastTrack.contentUri,
                                contentDescription = null,
                                cornerRadius = 6.dp,
                                modifier = Modifier.size(26.dp)
                            )
                        } else {
                            Icon(AppIcons.MusicNote, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                    HomeShortcutKind.LAST_PAGE -> {
                        Icon(AppIcons.History, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(18.dp))
                    }
                    HomeShortcutKind.ARTIST -> {
                        ArtistAvatar(
                            artistName = item.targetKey,
                            artworkUri = artistSummary?.artworkUri,
                            fallbackContentUri = artistSummary?.fallbackContentUri,
                            size = 26.dp
                        )
                    }
                    HomeShortcutKind.ALBUM -> {
                        TrackArtwork(
                            artworkUri = albumSummary?.artworkUri,
                            contentUri = albumSummary?.fallbackContentUri,
                            contentDescription = null,
                            cornerRadius = 6.dp,
                            placeholderKind = ArtworkKind.ALBUM,
                            placeholderSeed = item.title,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    HomeShortcutKind.PLAYLIST -> {
                        val plId = item.targetKey.toLongOrNull() ?: -1L
                        PlaylistCollageArtwork(
                            items = playlistCoverMap[plId].orEmpty(),
                            playlistName = displayTitle,
                            cornerRadius = 6.dp,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    HomeShortcutKind.MIX -> {
                        PlaylistCollageArtwork(
                            items = mixCoverMap[item.targetKey].orEmpty(),
                            playlistName = displayTitle,
                            cornerRadius = 6.dp,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    HomeShortcutKind.SMART_PLAYLIST -> {
                        Icon(AppIcons.AutoAwesome, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(18.dp))
                    }
                    HomeShortcutKind.FOLDER -> {
                        Icon(AppIcons.Folder, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(18.dp))
                    }
                    HomeShortcutKind.GENRE -> {
                        Icon(AppIcons.Category, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(18.dp))
                    }
                    HomeShortcutKind.YEAR -> {
                        Icon(AppIcons.CalendarToday, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(18.dp))
                    }
                    HomeShortcutKind.TOOL -> {
                        val icon = when (item.targetKey) {
                            "harmony", "vibe_builder" -> AppIcons.Tune
                            "trimmer" -> AppIcons.ContentCut
                            "merger" -> AppIcons.MergeType
                            "eq" -> AppIcons.Equalizer
                            "insights" -> AppIcons.BarChart
                            "white_noise" -> AppIcons.GraphicEq
                            "smart_search" -> AppIcons.AutoAwesome
                            "bookmarks" -> AppIcons.Bookmark
                            else -> AppIcons.Build
                        }
                        Icon(icon, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(18.dp))
                    }
                    HomeShortcutKind.ACTION -> {
                        val icon = when (item.targetKey) {
                            "shuffle_albums" -> AppIcons.Shuffle
                            "lossless" -> AppIcons.HighQuality
                            "unplayed" -> AppIcons.AutoAwesome
                            "shuffle_favorites" -> Icons.Default.Favorite
                            "smart_lists" -> AppIcons.AutoAwesome
                            else -> Icons.Default.PlayArrow
                        }
                        Icon(icon, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.subtitle2,
                            fontWeight = if (item.isPinned) FontWeight.SemiBold else FontWeight.Medium,
                            color = MaterialTheme.colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (item.isPinned) {
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = AppIcons.PushPin,
                                contentDescription = "Pinned",
                                tint = MaterialTheme.colors.primary,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.caption,
                        color = ext.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false }
        ) {
            DropdownMenuItem(onClick = { menuOpen = false; onTogglePin() }) {
                Text(if (item.isPinned) "Unpin Shortcut" else "Pin to Front")
            }
            if (canRemove) {
                DropdownMenuItem(onClick = { menuOpen = false; onRemove() }) {
                    Text("Remove from Shortcuts")
                }
            }
            if (hasRemovedDefaults) {
                DropdownMenuItem(onClick = { menuOpen = false; onRestoreDefaults() }) {
                    Text("Restore Hidden Defaults")
                }
            }
        }
    }
}

@Composable
fun ScreenFooterShortcutsSection(
    viewModel: MainViewModel,
    onOpenShortcut: (HomeShortcutItem) -> Unit,
    horizontalPadding: Dp = CadenceSpacing.md,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val shelves by viewModel.homeShelves.collectAsStateWithLifecycle()
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val playlistCoverMap by viewModel.playlistCoverMap.collectAsStateWithLifecycle()
    val mixCoverMap by viewModel.mixCoverMap.collectAsStateWithLifecycle()

    val recentPlayed = shelves.recentPlayed
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val lastTrack = remember(playback.currentTrack, settings.lastPlayedTrackId, allTracks, shelves.continueTracks, recentPlayed) {
        playback.currentTrack
            ?: allTracks.firstOrNull { it.id == settings.lastPlayedTrackId }
            ?: shelves.continueTracks.firstOrNull()
            ?: recentPlayed.firstOrNull()
    }
    val stripUrls = LocalDisplayTextPrefs.current.stripUrlsFromTags
    val shortcutItems = remember(
        settings.homeShortcuts,
        lastTrack?.id,
        lastTrack?.title,
        settings.lastVisitedPageKey,
        settings.lastVisitedPageLabel,
        stripUrls
    ) {
        val lastTrackLabel = lastTrack?.title?.let { TextNormalizer.stripUrlsForDisplay(it, stripUrls) }?.takeIf { it.isNotBlank() } ?: "Current Track"
        val lastPageLabel = settings.lastVisitedPageLabel.takeIf {
            settings.lastVisitedPageKey.isNotBlank() && it.isNotBlank()
        } ?: "Recent Page"
        val dynamic = listOf(
            HomeShortcutItem(
                id = HomeShortcutSorter.shortcutId(HomeShortcutKind.LAST_PAGE, "last_page"),
                kind = HomeShortcutKind.LAST_PAGE,
                title = lastPageLabel,
                targetKey = "last_page",
                extraMeta = settings.lastVisitedPageKey
            ),
            HomeShortcutItem(
                id = HomeShortcutSorter.shortcutId(HomeShortcutKind.LAST_TRACK, "last_track"),
                kind = HomeShortcutKind.LAST_TRACK,
                title = lastTrackLabel,
                targetKey = "last_track",
                extraMeta = lastTrack?.id?.toString().orEmpty()
            )
        )
        val merged = HomeShortcutSorter.mergeWithDefaults(settings.homeShortcuts, dynamic).map { item ->
            if (item.kind == HomeShortcutKind.LAST_TRACK || item.kind == HomeShortcutKind.LAST_PAGE) {
                item.copy(isRemoved = false)
            } else {
                item
            }
        }
        HomeShortcutSorter.sortActiveShortcuts(merged)
    }
    if (shortcutItems.isEmpty()) return

    val artistByKey = remember(artists) { artists.associateBy { it.artist.lowercase() } }
    val albumByKey = remember(albums) { albums.associateBy { "${it.album.lowercase()}||${it.albumArtist.lowercase()}" } }
    val hasRemovedDefaults = remember(settings.homeShortcuts) {
        HomeShortcutSorter.hasRemovedDefaults(settings.homeShortcuts)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = CadenceSpacing.md, bottom = CadenceSpacing.xl)
            .testTag("footer_shortcuts_section")
    ) {
        Divider(color = ext.dividerColor, thickness = 0.6.dp)
        Spacer(Modifier.height(CadenceSpacing.md))
        Text(
            text = "Shortcuts",
            style = MaterialTheme.typography.subtitle2,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colors.onSurface,
            modifier = Modifier.padding(horizontal = horizontalPadding)
        )
        Spacer(Modifier.height(CadenceSpacing.xs))
        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
        ) {
            items(shortcutItems, key = { "footer_sc_${it.id}" }) { item ->
                val isProtected = HomeShortcutSorter.isProtectedShortcut(item)
                ChromeBookmarkShortcutChip(
                    item = item,
                    lastTrack = if (item.kind == HomeShortcutKind.LAST_TRACK) lastTrack else null,
                    artistSummary = if (item.kind == HomeShortcutKind.ARTIST) artistByKey[item.targetKey.lowercase()] else null,
                    albumSummary = if (item.kind == HomeShortcutKind.ALBUM) {
                        val normKey = item.targetKey.replace("::", "||").lowercase()
                        albumByKey[normKey] ?: albums.firstOrNull { it.album.equals(item.targetKey, ignoreCase = true) }
                    } else null,
                    playlistCoverMap = playlistCoverMap,
                    mixCoverMap = mixCoverMap,
                    canRemove = !isProtected,
                    hasRemovedDefaults = hasRemovedDefaults,
                    onClick = { onOpenShortcut(item) },
                    onTogglePin = { viewModel.togglePinHomeShortcut(item) },
                    onRemove = { viewModel.removeHomeShortcut(item) },
                    onRestoreDefaults = { viewModel.restoreDefaultHomeShortcuts() }
                )
            }
        }
    }
}

fun navIconForDestination(key: NavDestinationKey): ImageVector {
    return when (key) {
        NavDestinationKey.HOME -> Icons.Default.Home
        NavDestinationKey.ARTISTS -> AppIcons.Person
        NavDestinationKey.ALBUMS -> AppIcons.Album
        NavDestinationKey.FILES -> AppIcons.Folder
        NavDestinationKey.PLAYLISTS -> AppIcons.QueueMusic
        NavDestinationKey.SONGS -> AppIcons.MusicNote
        NavDestinationKey.GENRES -> AppIcons.Category
        NavDestinationKey.YEARS -> AppIcons.CalendarToday
        NavDestinationKey.COMPOSERS -> AppIcons.Person
        NavDestinationKey.SMART_VIEWS -> AppIcons.AutoAwesome
        NavDestinationKey.BOOKMARKS -> AppIcons.Bookmark
        NavDestinationKey.TOOLS -> AppIcons.Build
        NavDestinationKey.LIBRARY -> AppIcons.LibraryMusic
        NavDestinationKey.SEARCH -> Icons.Default.Search
        NavDestinationKey.SETTINGS -> Icons.Default.Settings
    }
}

@Composable
fun CadenceSwipeDismissSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val dismissPx = remember(density) { with(density) { 72.dp.toPx() } }

    SnackbarHost(
        hostState = hostState,
        modifier = modifier.testTag("cadence_snackbar_host")
    ) { data ->
        var widthPx by remember(data) { mutableFloatStateOf(0f) }
        val offsetX = remember(data) { Animatable(0f) }
        var isDismissing by remember(data) { mutableStateOf(false) }

        val draggableState = rememberDraggableState { delta ->
            if (!isDismissing) {
                scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                    offsetX.snapTo(offsetX.value + delta)
                }
            }
        }

        val currentData by rememberUpdatedState(data)
        val alphaVal = if (widthPx > 1f) {
            (1f - (abs(offsetX.value) / (widthPx * 0.72f))).coerceIn(0f, 1f)
        } else {
            1f
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { widthPx = it.width.toFloat() }
                .draggable(
                    state = draggableState,
                    orientation = Orientation.Horizontal,
                    enabled = !isDismissing,
                    onDragStopped = { velocity ->
                        if (isDismissing) return@draggable
                        val threshold = if (widthPx > 1f) minOf(dismissPx, widthPx * 0.22f) else dismissPx
                        val shouldDismiss = abs(offsetX.value) >= threshold || abs(velocity) >= 360f
                        if (shouldDismiss) {
                            isDismissing = true
                            val dir = when {
                                abs(velocity) >= 140f -> sign(velocity)
                                abs(offsetX.value) > 1f -> sign(offsetX.value)
                                else -> 1f
                            }
                            val targetX = dir * (widthPx.coerceAtLeast(dismissPx * 3f) + 64f)
                            scope.launch {
                                if (ext.config.reducedMotion || ext.isLiteSpeed) {
                                    offsetX.snapTo(targetX)
                                } else {
                                    offsetX.animateTo(
                                        targetValue = targetX,
                                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
                                    )
                                }
                                currentData.dismiss()
                            }
                        } else {
                            scope.launch {
                                if (ext.config.reducedMotion || ext.isLiteSpeed) {
                                    offsetX.snapTo(0f)
                                } else {
                                    offsetX.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    )
                                }
                            }
                        }
                    }
                )
                .graphicsLayer {
                    translationX = offsetX.value
                    alpha = alphaVal
                }
                .testTag("cadence_snackbar_swipe_container")
        ) {
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(CadenceRadius.sm),
                modifier = Modifier.testTag("cadence_snackbar")
            )
        }
    }
}

@Composable
fun rememberAvailableStorageBytes(): Long {
    return remember {
        runCatching {
            android.os.StatFs(android.os.Environment.getDataDirectory().path).availableBytes
        }.getOrDefault(-1L)
    }
}

@Composable
fun CadenceContextualHintBanner(
    title: String,
    message: String,
    icon: ImageVector,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    horizontalPadding: Dp = CadenceSpacing.md,
    bannerTag: String = "contextual_hint_banner",
    actionTag: String = "contextual_hint_action_btn",
    dismissTag: String = "contextual_hint_dismiss_btn",
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            color = ext.primaryContainer.copy(alpha = 0.35f),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(bannerTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = CadenceSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colors.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(CadenceSpacing.sm))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.subtitle2,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.caption,
                        color = ext.subtleText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!actionLabel.isNullOrBlank() && onAction != null) {
                    TextButton(
                        onClick = onAction,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag(actionTag)
                    ) {
                        SingleLineButtonLabel(actionLabel)
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag(dismissTag)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss hint",
                        tint = ext.subtleText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Divider(color = ext.dividerColor, thickness = 0.6.dp)
    }
}

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun CadencePullRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    indicatorTag: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val ext = LocalCadenceTheme.current
    val pullRefreshState = rememberPullRefreshState(
        refreshing = isRefreshing,
        onRefresh = onRefresh
    )
    Box(
        modifier = modifier.pullRefresh(pullRefreshState, enabled = enabled)
    ) {
        content()
        PullRefreshIndicator(
            refreshing = isRefreshing,
            state = pullRefreshState,
            backgroundColor = ext.elevatedSurface,
            contentColor = MaterialTheme.colors.primary,
            scale = true,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(8f)
                .let { if (indicatorTag != null) it.testTag(indicatorTag) else it }
        )
    }
}

@Composable
fun rememberRankedAutocompleteMatches(
    rawQuery: String,
    indexedSuggestions: List<TextNormalizer.IndexedSuggestion>,
    plainSuggestions: List<String> = emptyList(),
    limit: Int = 3,
    multiTokenComma: Boolean = false
): List<TextNormalizer.ScoredAutocompleteMatch> {
    val effectiveIndexed = remember(indexedSuggestions, plainSuggestions) {
        if (indexedSuggestions.isNotEmpty() || plainSuggestions.isEmpty()) {
            indexedSuggestions
        } else {
            plainSuggestions.mapNotNull { raw ->
                val trimmed = raw.trim()
                if (trimmed.isEmpty()) null
                else TextNormalizer.IndexedSuggestion(
                    value = trimmed,
                    normalized = TextNormalizer.normalizeForSearch(trimmed),
                    frequency = 1
                )
            }
        }
    }
    val effectiveQuery = remember(rawQuery, multiTokenComma) {
        if (!multiTokenComma) {
            rawQuery
        } else {
            val lastSep = maxOf(rawQuery.lastIndexOf(','), rawQuery.lastIndexOf(';'))
            if (lastSep >= 0) rawQuery.substring(lastSep + 1) else rawQuery
        }
    }
    return remember(effectiveQuery, effectiveIndexed, limit) {
        TextNormalizer.rankIndexedSuggestions(
            entries = effectiveIndexed,
            rawQuery = effectiveQuery,
            limit = limit,
            excludeExactMatch = true
        )
    }
}

fun applyAutocompleteSelection(
    currentValue: String,
    selectedValue: String,
    multiTokenComma: Boolean
): String {
    if (!multiTokenComma) return selectedValue
    val lastSep = maxOf(currentValue.lastIndexOf(','), currentValue.lastIndexOf(';'))
    if (lastSep < 0) return selectedValue
    val prefix = currentValue.substring(0, lastSep + 1).trimEnd()
    return "$prefix $selectedValue"
}

@Composable
fun CadenceAutocompleteDropdown(
    expanded: Boolean,
    matches: List<TextNormalizer.ScoredAutocompleteMatch>,
    anchorWidthDp: Dp,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    testTagPrefix: String = "autocomplete",
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val visibleMatches = remember(matches) { matches.take(3) }
    DropdownMenu(
        expanded = expanded && visibleMatches.isNotEmpty(),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = false),
        modifier = modifier
            .widthIn(min = anchorWidthDp.coerceAtLeast(200.dp), max = anchorWidthDp.coerceAtLeast(340.dp))
            .heightIn(max = 180.dp)
            .background(ext.elevatedSurface)
            .testTag("${testTagPrefix}_dropdown")
    ) {
        visibleMatches.forEachIndexed { index, match ->
            DropdownMenuItem(
                onClick = { onSelect(match.value) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_item_$index")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = when (match.matchKind) {
                            TextNormalizer.AutocompleteMatchKind.EXACT,
                            TextNormalizer.AutocompleteMatchKind.STARTS_WITH -> AppIcons.AutoAwesome
                            TextNormalizer.AutocompleteMatchKind.POPULAR -> AppIcons.TrendingUp
                            else -> Icons.Default.Search
                        },
                        contentDescription = null,
                        tint = if (index == 0) MaterialTheme.colors.primary else ext.subtleText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = match.value,
                        style = MaterialTheme.typography.body2,
                        fontWeight = if (index == 0) FontWeight.Medium else FontWeight.Normal,
                        color = MaterialTheme.colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    val badge = match.matchKind.label
                    if (badge != null) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (index == 0) {
                                MaterialTheme.colors.primary.copy(alpha = 0.14f)
                            } else {
                                ext.tonalSurface
                            },
                            elevation = 0.dp
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.overline,
                                color = if (index == 0) MaterialTheme.colors.primary else ext.subtleText,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
            if (index < visibleMatches.lastIndex) {
                Divider(color = ext.dividerColor.copy(alpha = 0.5f), thickness = 0.5.dp)
            }
        }
    }
}

enum class PlayerNavTab {
    QUEUE,
    LYRICS,
    EQ,
    TAGS
}

@Composable
fun PlayerBottomNavBar(
    activeTab: PlayerNavTab? = null,
    accentColor: Color = MaterialTheme.colors.primary,
    lyricsActiveOverride: Boolean = false,
    eqActiveOverride: Boolean = false,
    onOpenQueue: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenTagEditor: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    Column(modifier = modifier.fillMaxWidth()) {
        Divider(color = ext.dividerColor, thickness = 0.6.dp)
        BottomNavigation(
            backgroundColor = MaterialTheme.colors.surface,
            contentColor = MaterialTheme.colors.onSurface,
            elevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .testTag("player_bottom_nav")
        ) {
            PlayerBottomNavItem(
                selected = activeTab == PlayerNavTab.QUEUE,
                icon = AppIcons.QueueMusic,
                label = "Queue",
                contentDescription = "Queue",
                selectedColor = accentColor,
                unselectedColor = ext.subtleText,
                onClick = onOpenQueue,
                modifier = Modifier.testTag("np_queue_btn")
            )
            PlayerBottomNavItem(
                selected = activeTab == PlayerNavTab.LYRICS || lyricsActiveOverride,
                icon = AppIcons.Lyrics,
                label = "Lyrics",
                contentDescription = "Lyrics",
                selectedColor = accentColor,
                unselectedColor = ext.subtleText,
                onClick = onOpenLyrics,
                modifier = Modifier.testTag("np_lyrics_btn")
            )
            PlayerBottomNavItem(
                selected = activeTab == PlayerNavTab.EQ || eqActiveOverride,
                icon = AppIcons.Equalizer,
                label = "EQ",
                contentDescription = "Equalizer",
                selectedColor = accentColor,
                unselectedColor = ext.subtleText,
                onClick = onOpenEqualizer,
                modifier = Modifier.testTag("np_eq_btn")
            )
            PlayerBottomNavItem(
                selected = activeTab == PlayerNavTab.TAGS,
                icon = AppIcons.Label,
                label = "Tags",
                contentDescription = "Track Details & Tags",
                selectedColor = accentColor,
                unselectedColor = ext.subtleText,
                onClick = onOpenTagEditor,
                modifier = Modifier.testTag("np_tags_btn")
            )
            PlayerBottomNavItem(
                selected = false,
                icon = Icons.Default.Share,
                label = "Share",
                contentDescription = "Share Track",
                selectedColor = accentColor,
                unselectedColor = ext.subtleText,
                onClick = onShare,
                modifier = Modifier.testTag("np_share_btn")
            )
        }
    }
}

@Composable
private fun RowScope.PlayerBottomNavItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    contentDescription: String,
    selectedColor: Color,
    unselectedColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val itemTint = if (selected) selectedColor else unselectedColor
    Box(
        modifier = modifier
            .weight(1f)
            .height(58.dp)
            .clickable(role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = itemTint,
                modifier = Modifier.size(23.dp)
            )
            Spacer(Modifier.height(2.dp))
            SingleLineButtonLabel(
                text = label,
                style = MaterialTheme.typography.caption.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = itemTint
            )
        }
    }
}

fun LazyItemScope.cadenceAnimateItem(enabled: Boolean): Modifier = Modifier

fun LazyGridItemScope.cadenceAnimateGridItem(enabled: Boolean): Modifier = Modifier



