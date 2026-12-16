package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.AlertDialog
import androidx.compose.material.BottomNavigation
import androidx.compose.material.BottomNavigationItem
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Checkbox
import androidx.compose.material.CircularProgressIndicator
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
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Tab
import androidx.compose.material.TabRow
import androidx.compose.material.TabRowDefaults
import androidx.compose.material.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.zIndex
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.core.model.DoubleTapCoverAction
import com.example.core.model.RatingSystemMode
import com.example.core.model.RepeatModeOption
import com.example.core.model.SortField
import com.example.core.util.StorageAccessHelper
import com.example.core.util.TextNormalizer
import com.example.data.db.ArtistSummary
import com.example.data.db.TrackEntity
import com.example.data.lyrics.LrcParser
import com.example.data.tagger.TagWriteOutcome
import com.example.player.PlaybackProgressState
import com.example.player.SleepTimerMode
import com.example.player.SleepTimerState
import com.example.player.WhiteNoiseEngine
import com.example.ui.components.ArtistRowItem
import com.example.ui.components.BatchActionBarOverlayConfig
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceAnimatedTabIndicator
import com.example.ui.components.CadenceContextualHintBanner
import com.example.ui.components.CadenceInlineSearchBar
import com.example.ui.components.CodecInfoDialog
import com.example.ui.components.CollectionBatchActionBar
import com.example.ui.components.DragReorderHandle
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FullWidthAudioVisualizer
import com.example.ui.components.KaraokeCountdownCue
import com.example.ui.components.KaraokeSweepText
import com.example.ui.components.LocalBatchActionTools
import com.example.ui.components.LocalFocusZoomOverlayHost
import com.example.ui.components.LocalGesturePrefs
import com.example.ui.components.PlayerBottomNavBar
import com.example.ui.components.RowSwipeAction
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.SwipeableRowContainer
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackListItem
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import com.example.ui.components.cadenceDoubleTapHeaderToTop
import com.example.ui.components.cadenceHoldToInspect
import com.example.ui.components.cadenceHorizontalTabSwipe
import com.example.ui.components.cadencePressScale
import com.example.ui.components.cadenceQuickDoubleTap
import com.example.ui.components.cadenceSliderDoubleTapReset
import com.example.ui.components.cadenceSpringBackFocusZoom
import com.example.ui.components.cleanUiTag
import com.example.ui.components.dragReorderItem
import com.example.ui.components.rememberDragReorderListState
import com.example.ui.components.rememberCoverArtController
import com.example.ui.icons.AppIcons
import com.example.ui.theme.AdaptivePerformanceMonitor
import com.example.ui.theme.ArtworkPaletteColors
import com.example.ui.theme.COVER_THEME_DARK_MODE_L
import com.example.ui.theme.COVER_THEME_LIGHT_MODE_L
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalRatingSystemMode
import com.example.ui.theme.cadenceButtonElevation
import com.example.ui.theme.cadenceFabElevation
import com.example.ui.theme.calibrateCoverThemeColor
import com.example.ui.theme.contrastOnColor
import com.example.ui.theme.isVocalRemoverSupportedDevice
import com.example.ui.theme.tabular
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.db.BookmarkEntity
import com.example.ui.components.ArtworkKind
import com.example.ui.components.CadenceStringTabStrip
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.theme.CadenceMotion
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun NowPlayingScreen(
    viewModel: MainViewModel,
    artworkPalette: ArtworkPaletteColors?,
    onBack: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenLyrics: (Long) -> Unit,
    onFetchLyricsOnline: (Long) -> Unit = onOpenLyrics,
    onOpenEqualizer: () -> Unit,
    onOpenKaraokeSettings: () -> Unit = onOpenEqualizer,
    onOpenTagEditor: (Long) -> Unit,
    onFetchTagsOnline: (Long) -> Unit = onOpenTagEditor,
    onOpenAlbum: (String, String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onAddToPlaylist: (Long) -> Unit,
    onPlaySimilarRadio: ((TrackEntity) -> Unit)? = null,
    onOpenHarmonySearch: ((TrackEntity) -> Unit)? = null,
    onOpenTrimmer: (TrackEntity) -> Unit = {},
    onOpenMerger: (TrackEntity) -> Unit = {},
    onRenameTrack: (TrackEntity) -> Unit = {},
    onDeleteTrack: (TrackEntity) -> Unit = {},
    onOpenGestureSettings: () -> Unit = {},
    onOpenPlaybackSpeed: () -> Unit = {},
    onOpenSleepTimer: () -> Unit = {},
    externalExpandProgress: Animatable<Float, AnimationVector1D>? = null,
    overlayContainerHeightPx: Float = 0f,
    onRequestCollapse: ((Boolean) -> Unit)? = null,
    onRequestCollapseWithVelocity: ((Boolean, Float) -> Unit)? = null
) {
    val context = LocalContext.current
    val hostView = LocalView.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val ext = LocalCadenceTheme.current
    val ratingMode = LocalRatingSystemMode.current

    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val eqState by viewModel.eqState.collectAsStateWithLifecycle()
    val zoomHostState = LocalFocusZoomOverlayHost.current
    val sleepState by (viewModel.container.sleepTimerController?.state
        ?: remember { kotlinx.coroutines.flow.MutableStateFlow(SleepTimerState()) }).collectAsStateWithLifecycle()

    val track = playback.currentTrack

    DisposableEffect(settings.keepScreenOnPlayer, playback.isPlaying) {
        hostView.keepScreenOn = settings.keepScreenOnPlayer && playback.isPlaying
        onDispose {
            hostView.keepScreenOn = false
        }
    }

    var showBookmarksDialog by remember { mutableStateOf(false) }
    var showCodecDialog by remember { mutableStateOf(false) }
    var showDeviceManagerDialog by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showAbLoopBar by remember { mutableStateOf(false) }
    val isFetchingKaraokeLyrics by viewModel.isFetchingKaraokeLyrics.collectAsStateWithLifecycle()
    val vocalStemStatus by viewModel.vocalStemPlaybackStatus.collectAsStateWithLifecycle()
    val devOverridesVersion by AdaptivePerformanceMonitor.developerOverridesVersion.collectAsStateWithLifecycle()
    val vocalRemoverSupported = remember(context, devOverridesVersion) { isVocalRemoverSupportedDevice(context) }
    val isKaraokeBuffering = playback.isBuffering || (vocalRemoverSupported && settings.karaokeEnabled &&
        vocalStemStatus.isBufferingForSegment &&
        vocalStemStatus.trackId == track?.id)
    val isKaraokeSpectralFallback = vocalRemoverSupported && settings.karaokeEnabled &&
        vocalStemStatus.isUsingSpectralFallback &&
        vocalStemStatus.trackId == track?.id &&
        !isKaraokeBuffering

    val audioManager = remember(context) {
        context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    var outputDevices by remember {
        mutableStateOf<List<OutputAudioDeviceUi>>(emptyList())
    }
    LaunchedEffect(audioManager) {
        outputDevices = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            queryOutputAudioDevices(audioManager)
        }
    }
    DisposableEffect(audioManager, scope) {
        if (audioManager != null) {
            val cb = object : AudioDeviceCallback() {
                override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        val refreshed = queryOutputAudioDevices(audioManager)
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                            outputDevices = refreshed
                        }
                    }
                }

                override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        val refreshed = queryOutputAudioDevices(audioManager)
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                            outputDevices = refreshed
                        }
                    }
                }
            }
            audioManager.registerAudioDeviceCallback(cb, null)
            onDispose { audioManager.unregisterAudioDeviceCallback(cb) }
        } else {
            onDispose { }
        }
    }
    val activeOutputDevice = remember(outputDevices) {
        resolvePrimaryOutputDevice(outputDevices)
    }

    val overlayPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (Settings.canDrawOverlays(context)) {
            viewModel.setLyricsOverlayEnabled(true)
            viewModel.showMessage("Floating lyrics overlay enabled.")
        }
    }

    fun toggleFloatingLyricsOverlay() {
        if (Settings.canDrawOverlays(context)) {
            val next = !settings.lyricsOverlayEnabled
            viewModel.setLyricsOverlayEnabled(next)
            viewModel.showMessage(if (next) "Floating lyrics overlay active." else "Floating lyrics overlay hidden.")
        } else {
            overlayPermLauncher.launch(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
            )
        }
    }

    fun triggerSaveCover(t: TrackEntity) {
        scope.launch {
            viewModel.saveCoverArtToGallery(t.artworkUri, t.contentUri, t.album.ifBlank { t.title })
                .onSuccess { viewModel.showMessage(it) }
                .onFailure { err ->
                    viewModel.showMessage(err.localizedMessage ?: "No cover art to save.")
                }
        }
    }

    val hasTrackArtwork = track != null && (!track.artworkUri.isNullOrBlank() || track.hasEmbeddedArtwork)
    val (coverController, coverMenuSlot) = rememberCoverArtController(
        title = track?.album?.ifBlank { track.title } ?: "Cover Art",
        subtitle = if (track != null) "${track.artist} • ${track.format}" else "",
        artworkUri = track?.artworkUri,
        contentUri = track?.contentUri,
        hasArtwork = hasTrackArtwork,
        onSaveCover = { onNeedRuntimePerm ->
            val current = track ?: return@rememberCoverArtController
            val storageStatus = StorageAccessHelper.detectFast(context)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && !storageStatus.hasDirectFileWrite) {
                onNeedRuntimePerm { triggerSaveCover(current) }
            } else {
                triggerSaveCover(current)
            }
        },
        onShareCover = {
            val current = track ?: return@rememberCoverArtController
            viewModel.shareCoverArt(current.artworkUri, current.contentUri, current.album.ifBlank { current.title })
        },
        onApplyCoverBytes = { bytes, mime, onNeedPendingIntent, onNeedRuntimePerm, onNeedFolderAccess ->
            val current = track ?: return@rememberCoverArtController
            fun attemptApply() {
                scope.launch {
                    when (val outcome = viewModel.changeTrackCoverArtWithBytes(current, bytes, mime)) {
                        is TagWriteOutcome.Success -> viewModel.showMessage("Cover art updated.")
                        is TagWriteOutcome.NeedsUserPermission -> {
                            onNeedPendingIntent(outcome.pendingIntent) { attemptApply() }
                        }
                        is TagWriteOutcome.NeedsRuntimeStoragePermission -> {
                            onNeedRuntimePerm { attemptApply() }
                        }
                        is TagWriteOutcome.NeedsFolderWriteAccess -> {
                            onNeedFolderAccess(outcome.folderHint, outcome.reason) { attemptApply() }
                        }
                        is TagWriteOutcome.Failure -> viewModel.showMessage(outcome.reason)
                    }
                }
            }
            attemptApply()
        },
        onPrepareCoverBytes = { uri -> viewModel.prepareCoverBytes(uri) },
        onUseCoverColorsAsTheme = if (hasTrackArtwork) {
            {
                val current = track ?: return@rememberCoverArtController
                viewModel.applyCoverArtworkAsTheme(current.artworkUri, current.contentUri, current.album.ifBlank { current.title })
            }
        } else null,
        onOpenGestureSettings = onOpenGestureSettings,
        onMessage = { msg -> viewModel.showMessage(msg) }
    )

    val animEnabled = !(ext.isLiteSpeed || ext.config.reducedMotion)
    val rawAccentColor = if (settings.themeConfig.useArtworkColors && artworkPalette != null) {
        calibrateCoverThemeColor(
            color = artworkPalette.vibrant,
            effectiveDark = ext.isDark,
            targetLightness = if (ext.isDark) COVER_THEME_DARK_MODE_L else COVER_THEME_LIGHT_MODE_L
        )
    } else {
        MaterialTheme.colors.primary
    }
    val accentColor by animateColorAsState(
        targetValue = rawAccentColor,
        animationSpec = if (animEnabled) tween(260, easing = FastOutSlowInEasing) else snap(),
        label = "np_accent_color"
    )

    if (showBookmarksDialog && track != null) {
        TrackMarksDialog(
            track = track,
            viewModel = viewModel,
            onSeek = { viewModel.container.playerConnection.seekTo(it) },
            onDismiss = { showBookmarksDialog = false }
        )
    }

    if (showCodecDialog && track != null) {
        CodecInfoDialog(track = track, onDismiss = { showCodecDialog = false })
    }

    if (showDeviceManagerDialog) {
        AudioOutputDeviceManagerDialog(
            audioManager = audioManager,
            devices = outputDevices,
            activeDevice = activeOutputDevice,
            accentColor = accentColor,
            onRefreshDevices = {
                scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                    val refreshed = queryOutputAudioDevices(audioManager)
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        outputDevices = refreshed
                    }
                }
            },
            onMessage = { viewModel.showMessage(it) },
            onDismiss = { showDeviceManagerDialog = false }
        )
    }

    val density = LocalDensity.current
    val dismissThresholdPx = remember(density) { with(density) { 140.dp.toPx() } }
    val dismissTargetPx = remember(density) { with(density) { 820.dp.toPx() } }
    val dismissOffsetY = remember { Animatable(0f) }
    var isClosingPlayer by remember { mutableStateOf(false) }
    val useExternalOverlay = externalExpandProgress != null && overlayContainerHeightPx > 1f

    LaunchedEffect(externalExpandProgress, useExternalOverlay) {
        if (!useExternalOverlay || externalExpandProgress == null) return@LaunchedEffect
        snapshotFlow { externalExpandProgress.value }
            .collect { value ->
                if (value >= 0.99f) {
                    isClosingPlayer = false
                }
            }
    }

    fun currentDragDownPx(): Float = if (useExternalOverlay && externalExpandProgress != null) {
        ((1f - externalExpandProgress.value) * overlayContainerHeightPx).coerceAtLeast(0f)
    } else {
        dismissOffsetY.value
    }

    fun snapPullDownBy(deltaY: Float) {
        if (useExternalOverlay && externalExpandProgress != null) {
            val nextFrac = (externalExpandProgress.value - deltaY / overlayContainerHeightPx).coerceIn(0f, 1f)
            scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                externalExpandProgress.snapTo(nextFrac)
            }
        } else {
            scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                dismissOffsetY.snapTo((dismissOffsetY.value + deltaY).coerceAtLeast(0f))
            }
        }
    }

    fun recoverPullDown(velocityY: Float = 0f) {
        val spec = spring<Float>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 750f
        )
        if (useExternalOverlay && externalExpandProgress != null) {
            val velFrac = (-velocityY / overlayContainerHeightPx.coerceAtLeast(1f)).coerceIn(-6f, 6f)
            scope.launch { externalExpandProgress.animateTo(1f, spec, initialVelocity = velFrac) }
        } else {
            scope.launch { dismissOffsetY.animateTo(0f, spec, initialVelocity = velocityY) }
        }
    }

    fun finishPlayerDismiss(animate: Boolean, velocityPx: Float = 0f) {
        if (useExternalOverlay) {
            isClosingPlayer = true
            when {
                onRequestCollapseWithVelocity != null -> onRequestCollapseWithVelocity.invoke(animate, velocityPx)
                onRequestCollapse != null -> onRequestCollapse.invoke(animate)
                else -> onBack()
            }
            return
        }
        if (isClosingPlayer) return
        isClosingPlayer = true
        if (!animate || ext.isLiteSpeed || ext.config.reducedMotion) {
            onBack()
            return
        }
        scope.launch {
            dismissOffsetY.animateTo(
                targetValue = dismissTargetPx,
                animationSpec = tween(durationMillis = 200)
            )
            onBack()
        }
    }

    var showInlineLyrics by remember(track?.id) {
        mutableStateOf(track != null && settings.karaokeEnabled && settings.karaokeAutoOpenLyrics)
    }
    var prevKaraokeState by remember { mutableStateOf(settings.karaokeEnabled) }
    LaunchedEffect(track?.id, settings.karaokeEnabled, settings.karaokeAutoOpenLyrics) {
        if (track != null && !prevKaraokeState && settings.karaokeEnabled && settings.karaokeAutoOpenLyrics) {
            showInlineLyrics = true
        }
        prevKaraokeState = settings.karaokeEnabled
    }

    val allowDismissSwipe = settings.swipeNowPlayingToClose && !showInlineLyrics

    val nestedDismissConn = remember(allowDismissSwipe, dismissThresholdPx, useExternalOverlay, overlayContainerHeightPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!allowDismissSwipe) return Offset.Zero
                val pulledDown = currentDragDownPx()
                if (available.y < 0f && pulledDown > 0f && !isClosingPlayer) {
                    val consumedY = available.y.coerceAtLeast(-pulledDown)
                    snapPullDownBy(consumedY)
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (allowDismissSwipe &&
                    !isClosingPlayer &&
                    source == NestedScrollSource.UserInput &&
                    available.y > 0f &&
                    consumed.y == 0f
                ) {
                    snapPullDownBy(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!allowDismissSwipe || isClosingPlayer) return Velocity.Zero
                val currentY = currentDragDownPx()
                if (currentY > dismissThresholdPx || (currentY > 24f && available.y > 700f)) {
                    finishPlayerDismiss(animate = true, velocityPx = available.y)
                    return available
                }
                if (currentY > 0f) {
                    recoverPullDown(available.y)
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (allowDismissSwipe && currentDragDownPx() > 0f && !isClosingPlayer) {
                    recoverPullDown(available.y)
                }
                return Velocity.Zero
            }
        }
    }

    val rootSwipeMod = if (allowDismissSwipe) {
        Modifier
            .nestedScroll(nestedDismissConn)
            .pointerInput(dismissThresholdPx, useExternalOverlay, overlayContainerHeightPx) {
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)
                    var totalDx = 0f
                    var totalDy = 0f
                    var verticalLocked = false
                    var aborted = false
                    var finishedCleanly = false

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                finishedCleanly = true
                                if (verticalLocked && !isClosingPlayer) {
                                    val vel = velocityTracker.calculateVelocity()
                                    val currentY = currentDragDownPx()
                                    if (currentY > dismissThresholdPx || (currentY > 24f && vel.y > 650f)) {
                                        finishPlayerDismiss(animate = true, velocityPx = vel.y)
                                    } else if (currentY > 0f) {
                                        recoverPullDown(vel.y)
                                    }
                                }
                                break
                            }
                            val delta = change.positionChange()
                            totalDx += delta.x
                            totalDy += delta.y
                            velocityTracker.addPosition(change.uptimeMillis, change.position)

                            if (!verticalLocked && !aborted) {
                                if (event.changes.count { it.pressed } >= 2 || zoomHostState?.activeEntry != null) {
                                    aborted = true
                                } else if (abs(totalDx) > touchSlop && abs(totalDx) > abs(totalDy)) {
                                    aborted = true
                                } else if (totalDy > touchSlop && abs(totalDy) >= abs(totalDx)) {
                                    verticalLocked = true
                                    change.consume()
                                    if (!isClosingPlayer) {
                                        snapPullDownBy(totalDy)
                                    }
                                }
                            } else if (verticalLocked) {
                                change.consume()
                                if (!isClosingPlayer && (delta.y > 0f || currentDragDownPx() > 0f)) {
                                    snapPullDownBy(delta.y)
                                }
                            }
                        }
                    } finally {
                        if (!finishedCleanly && verticalLocked && !isClosingPlayer && currentDragDownPx() > 0f) {
                            recoverPullDown()
                        }
                    }
                }
            }
    } else Modifier

    Surface(
        color = MaterialTheme.colors.background,
        elevation = if (useExternalOverlay && !ext.isLiteSpeed) 12.dp else 0.dp,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                if (useExternalOverlay && externalExpandProgress != null) {
                    translationY = ((1f - externalExpandProgress.value) * overlayContainerHeightPx).coerceAtLeast(0f)
                } else {
                    translationY = dismissOffsetY.value
                    alpha = (1f - (dismissOffsetY.value / (dismissTargetPx * 1.15f))).coerceIn(0.68f, 1f)
                }
            }
            .then(rootSwipeMod)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("now_playing_screen")
    ) {
        if (track == null) {
            Column(modifier = Modifier.fillMaxSize()) {
                CadenceAdaptiveTopBar(
                    elevation = 0.dp,
                    navigationIcon = {
                        IconButton(onClick = { finishPlayerDismiss(animate = true) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Close Player")
                        }
                    },
                    title = { Text("Now Playing", style = MaterialTheme.typography.h6) }
                )
                EmptyStateView(
                    title = "Nothing Playing",
                    subtitle = "Select a track from Home or Library to start playback."
                )
            }
            return@Surface
        }

        val trackBookmarks by remember(track.id) {
            viewModel.observeBookmarks(track.id)
        }.collectAsStateWithLifecycle(initialValue = emptyList())

        val trackLyrics by remember(track.id) {
            viewModel.container.database.lyricsDao().observeLyricsForTrack(track.id)
        }.collectAsStateWithLifecycle(initialValue = null)
        val parsedInlineLyrics = remember(trackLyrics) {
            LrcParser.resolvePreferredParsed(trackLyrics?.syncedLrc, trackLyrics?.plainLyrics).second
        }
        val inlineLyricsLines = parsedInlineLyrics.lines
        var inlineSelectionMode by remember(track.id) { mutableStateOf(false) }
        var selectedInlineIndices by remember(track.id) { mutableStateOf<Set<Int>>(emptySet()) }
        var showInlineCardShareDialog by remember(track.id) { mutableStateOf(false) }
        var showInlineMoreMenu by remember(track.id) { mutableStateOf(false) }

        LaunchedEffect(showInlineLyrics) {
            if (!showInlineLyrics) {
                showInlineMoreMenu = false
                inlineSelectionMode = false
                selectedInlineIndices = emptySet()
            }
        }

        BackHandler(enabled = showInlineLyrics && inlineSelectionMode) {
            inlineSelectionMode = false
            selectedInlineIndices = emptySet()
        }

        val cleanShareTitle = cleanUiTag(track.title)
        val cleanShareArtist = cleanUiTag(track.artist)

        fun toggleInlineLine(idx: Int) {
            if (idx in selectedInlineIndices) {
                val next = selectedInlineIndices - idx
                selectedInlineIndices = next
                if (next.isEmpty()) inlineSelectionMode = false
            } else if (selectedInlineIndices.size >= 6) {
                viewModel.showMessage("Select up to 6 lines for a lyric card.")
            } else {
                inlineSelectionMode = true
                selectedInlineIndices = selectedInlineIndices + idx
            }
        }

        fun resolveInlineText(fallbackAll: Boolean = true): String {
            val picked = selectedInlineIndices.sorted().mapNotNull { inlineLyricsLines.getOrNull(it)?.text?.trim() }.filter { it.isNotEmpty() }
            return when {
                picked.isNotEmpty() -> picked.joinToString("\n")
                fallbackAll -> inlineLyricsLines.map { it.text.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
                else -> ""
            }
        }

        fun shareInlineLyricsText(customBody: String? = null) {
            val textBody = customBody ?: resolveInlineText(fallbackAll = true)
            if (textBody.isBlank()) {
                viewModel.showMessage("No lyrics text available to share.")
            } else {
                val payload = "$textBody\n\n— $cleanShareTitle by $cleanShareArtist"
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "${track.title} — ${track.artist}")
                    putExtra(Intent.EXTRA_TEXT, payload)
                }
                runCatching { context.startActivity(Intent.createChooser(intent, "Share Lyrics")) }
                    .onFailure { viewModel.showMessage("No app available to share lyrics.") }
            }
        }

        fun copyInlineLyricsText(customBody: String? = null) {
            val textBody = customBody ?: resolveInlineText(fallbackAll = true)
            if (textBody.isBlank()) {
                viewModel.showMessage("No lyrics text available to copy.")
            } else {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("${track.title} Lyrics", textBody))
                viewModel.showMessage("Copied lyrics to clipboard.")
            }
        }

        if (showInlineCardShareDialog) {
            val quoteLines = remember(selectedInlineIndices, inlineLyricsLines) {
                val picked = selectedInlineIndices.sorted().mapNotNull { inlineLyricsLines.getOrNull(it)?.text?.trim() }.filter { it.isNotEmpty() }
                if (picked.isNotEmpty()) picked else inlineLyricsLines.map { it.text.trim() }.filter { it.isNotEmpty() }.take(4)
            }
            LyricCardShareDialog(
                track = track,
                quoteLines = quoteLines,
                artworkPalette = artworkPalette,
                onShareText = { shareInlineLyricsText() },
                onCardShared = {
                    inlineSelectionMode = false
                    selectedInlineIndices = emptySet()
                },
                onDismiss = { showInlineCardShareDialog = false },
                onShowMessage = { msg -> viewModel.showMessage(msg) }
            )
        }

        val trackPosLabel = if (playback.queueSize > 0) {
            "${playback.currentMediaIndex + 1} / ${playback.queueSize}"
        } else ""
        val isWhiteNoiseLoop = remember(track) { WhiteNoiseEngine.isWhiteNoiseTrack(track) }
        val canSkipTrack = !(isWhiteNoiseLoop && playback.queueSize <= 1)
        val showAmbientBackdrop = !ext.isLiteSpeed && settings.themeConfig.useArtworkColors && artworkPalette != null

        var lastCoverSwipeDir by remember { mutableIntStateOf(0) }
        var swipePendingSourceTrackId by remember { mutableStateOf<Long?>(null) }
        var swipeTriggerSerial by remember { mutableIntStateOf(0) }

        LaunchedEffect(showInlineLyrics) {
            lastCoverSwipeDir = 0
            swipePendingSourceTrackId = null
        }

        LaunchedEffect(track.id) {
            val seenSerial = swipeTriggerSerial
            if (lastCoverSwipeDir != 0) {
                swipePendingSourceTrackId = null
                delay(340L)
                if (swipeTriggerSerial == seenSerial) {
                    lastCoverSwipeDir = 0
                }
            } else {
                swipePendingSourceTrackId = null
            }
        }

        LaunchedEffect(swipePendingSourceTrackId, swipeTriggerSerial) {
            val pendingId = swipePendingSourceTrackId ?: return@LaunchedEffect
            val seenSerial = swipeTriggerSerial
            delay(260L)
            if (track.id == pendingId && swipeTriggerSerial == seenSerial) {
                swipePendingSourceTrackId = null
                lastCoverSwipeDir = 0
            }
        }

        @Composable
        fun SquareCoverBlock(artSize: Dp, fullWidthForLyrics: Boolean = false) {
            val gesturePrefs = LocalGesturePrefs.current
            val blockDensity = LocalDensity.current
            val artSizePx = remember(blockDensity, artSize) {
                with(blockDensity) { artSize.toPx() }.coerceAtLeast(1f)
            }
            val skipThresholdPx = remember(blockDensity, artSizePx) {
                (artSizePx * 0.24f).coerceIn(
                    with(blockDensity) { 56.dp.toPx() },
                    with(blockDensity) { 112.dp.toPx() }
                )
            }
            val flingVelocityThresholdPx = remember(blockDensity) {
                with(blockDensity) { 520.dp.toPx() }
            }
            val flingMinDragPx = remember(blockDensity) {
                with(blockDensity) { 20.dp.toPx() }
            }
            val coverMaxPanPx = with(blockDensity) { 280.dp.toPx() }
            val reduceInlineMotion = settings.themeConfig.reducedMotion
            val artworkMotionTier = com.example.ui.theme.AdaptivePerformanceMonitor.resolveMotionTier(
                isLiteSpeed = ext.isLiteSpeed,
                reducedMotion = settings.themeConfig.reducedMotion
            )
            val coverDecodePx = with(blockDensity) { artSize.roundToPx().coerceAtLeast(1080) }
            val slotContainerModifier = if (fullWidthForLyrics) Modifier.fillMaxSize() else Modifier.size(artSize)
            AnimatedContent(
                targetState = showInlineLyrics,
                transitionSpec = {
                    if (reduceInlineMotion) {
                        EnterTransition.None
                            .togetherWith(ExitTransition.None)
                            .using(SizeTransform(clip = false) { _, _ -> snap() })
                    } else {
                        fadeIn(tween(150, easing = FastOutSlowInEasing))
                            .togetherWith(fadeOut(tween(130, easing = FastOutSlowInEasing)))
                            .using(SizeTransform(clip = false) { _, _ -> snap() })
                    }
                },
                contentAlignment = Alignment.Center,
                modifier = slotContainerModifier,
                label = "np_cover_lyrics_toggle"
            ) { showingInlineLyrics ->
            if (!showingInlineLyrics) {
                Box(
                    modifier = if (fullWidthForLyrics) Modifier.fillMaxSize() else Modifier.size(artSize),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier.size(artSize),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                        targetState = track,
                        contentKey = { "${it.id}_${it.artworkUri.orEmpty()}_${it.hasEmbeddedArtwork}_${it.dateModifiedSec}" },
                        transitionSpec = {
                            val dir = lastCoverSwipeDir
                            when {
                                reduceInlineMotion -> {
                                    (EnterTransition.None togetherWith ExitTransition.None)
                                        .using(SizeTransform(clip = false) { _, _ -> snap() })
                                }
                                dir > 0 -> {
                                    (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { (it * 0.95f).roundToInt() } +
                                        fadeIn(tween(190, easing = FastOutSlowInEasing)))
                                        .togetherWith(
                                            slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { -(it * 0.65f).roundToInt() } +
                                                fadeOut(tween(160, easing = FastOutSlowInEasing))
                                        )
                                        .using(SizeTransform(clip = false) { _, _ -> snap() })
                                }
                                dir < 0 -> {
                                    (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { -(it * 0.95f).roundToInt() } +
                                        fadeIn(tween(190, easing = FastOutSlowInEasing)))
                                        .togetherWith(
                                            slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { (it * 0.65f).roundToInt() } +
                                                fadeOut(tween(160, easing = FastOutSlowInEasing))
                                        )
                                        .using(SizeTransform(clip = false) { _, _ -> snap() })
                                }
                                artworkMotionTier != com.example.ui.theme.MotionTier.FULL -> {
                                    (EnterTransition.None togetherWith ExitTransition.None)
                                        .using(SizeTransform(clip = false) { _, _ -> snap() })
                                }
                                else -> {
                                    (com.example.ui.theme.CadenceMotion.artworkCrossfadeIn(artworkMotionTier)
                                        .togetherWith(com.example.ui.theme.CadenceMotion.artworkCrossfadeOut(artworkMotionTier)))
                                        .using(SizeTransform(clip = false) { _, _ -> snap() })
                                }
                            }
                        },
                        contentAlignment = Alignment.Center,
                        label = "np_artwork_transition",
                        modifier = Modifier.fillMaxSize()
                    ) { displayedTrack ->
                        val cardDragOffset = remember { Animatable(0f) }
                        val cardSwipeScope = rememberCoroutineScope()
                        var cardSpringJob by remember { mutableStateOf<Job?>(null) }
                        val currentDisplayedTrack by rememberUpdatedState(displayedTrack)

                        LaunchedEffect(swipePendingSourceTrackId, swipeTriggerSerial, displayedTrack.id) {
                            if (swipePendingSourceTrackId == null && cardDragOffset.value != 0f) {
                                cardSpringJob?.cancel()
                                if (reduceInlineMotion) {
                                    cardDragOffset.snapTo(0f)
                                } else {
                                    cardSpringJob = cardSwipeScope.launch {
                                        cardDragOffset.animateTo(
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

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ext.surfaceHigh,
                            elevation = if (ext.isLiteSpeed) 0.dp else 4.dp,
                            modifier = Modifier
                                .size(artSize)
                                .graphicsLayer {
                                    val dx = cardDragOffset.value
                                    val norm = (dx / artSizePx).coerceIn(-1.2f, 1.2f)
                                    translationX = dx
                                    rotationZ = norm * 5.5f
                                    val s = 1f - (abs(norm) * 0.06f)
                                    scaleX = s
                                    scaleY = s
                                    alpha = (1f - (abs(norm) * 0.75f)).coerceIn(0f, 1f)
                                }
                                .cadenceSpringBackFocusZoom(
                                    enabled = gesturePrefs.pinchCoverFocusZoom,
                                    hapticEnabled = gesturePrefs.hapticFeedback,
                                    maxScale = 3.6f,
                                    maxPanPx = coverMaxPanPx,
                                    allowInLiteSpeed = true
                                )
                                .pointerInput(displayedTrack.id, settings.doubleTapCoverAction, settings.seekIntervalSec, gesturePrefs.playerCoverEdgeDoubleTapSeek, isWhiteNoiseLoop) {
                                    detectTapGestures(
                                        onTap = { showInlineLyrics = true },
                                        onDoubleTap = { tapOffset ->
                                            if (gesturePrefs.hapticFeedback) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            val w = size.width.toFloat().coerceAtLeast(1f)
                                            val seekMs = settings.seekIntervalSec.coerceAtLeast(5) * 1000L
                                            if (!isWhiteNoiseLoop && gesturePrefs.playerCoverEdgeDoubleTapSeek && tapOffset.x < w * 0.25f) {
                                                viewModel.container.playerConnection.seekBy(-seekMs)
                                            } else if (!isWhiteNoiseLoop && gesturePrefs.playerCoverEdgeDoubleTapSeek && tapOffset.x > w * 0.75f) {
                                                viewModel.container.playerConnection.seekBy(seekMs)
                                            } else {
                                                when (settings.doubleTapCoverAction) {
                                                    DoubleTapCoverAction.PLAY_PAUSE -> viewModel.toggleVocalRemoverPlayPause()
                                                    DoubleTapCoverAction.FAVORITE -> viewModel.toggleFavorite(currentDisplayedTrack)
                                                    DoubleTapCoverAction.TOGGLE_DISC -> coverController.openLightbox()
                                                    DoubleTapCoverAction.NONE -> Unit
                                                }
                                            }
                                        },
                                        onLongPress = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            coverController.openContextMenu()
                                        }
                                    )
                                }
                                .pointerInput(settings.swipeArtworkToSkip, canSkipTrack, reduceInlineMotion, artSizePx, skipThresholdPx, showInlineLyrics) {
                                    if (!settings.swipeArtworkToSkip || !canSkipTrack || showInlineLyrics) return@pointerInput
                                    val touchSlop = viewConfiguration.touchSlop
                                    val maxDragPx = artSizePx * 1.05f
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val velocityTracker = VelocityTracker()
                                        velocityTracker.addPosition(down.uptimeMillis, down.position)
                                        var totalDx = 0f
                                        var totalDy = 0f
                                        var horizontalLocked = false
                                        var aborted = false
                                        var finishedCleanly = false

                                        fun springBackCard(initialVelocity: Float = 0f) {
                                            cardSpringJob?.cancel()
                                            cardSpringJob = cardSwipeScope.launch {
                                                if (reduceInlineMotion) {
                                                    cardDragOffset.snapTo(0f)
                                                } else {
                                                    cardDragOffset.animateTo(
                                                        targetValue = 0f,
                                                        animationSpec = spring(
                                                            dampingRatio = 0.78f,
                                                            stiffness = Spring.StiffnessMediumLow
                                                        ),
                                                        initialVelocity = initialVelocity
                                                    )
                                                }
                                            }
                                        }

                                        try {
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                if (!change.pressed) {
                                                    finishedCleanly = true
                                                    if (horizontalLocked) {
                                                        val velX = velocityTracker.calculateVelocity().x
                                                        val finalDx = totalDx
                                                        val triggeredByDistance = abs(finalDx) >= skipThresholdPx
                                                        val triggeredByFling = abs(velX) >= flingVelocityThresholdPx &&
                                                            abs(finalDx) >= flingMinDragPx &&
                                                            sign(velX) == sign(finalDx)
                                                        if (triggeredByDistance || triggeredByFling) {
                                                            val dir = if (finalDx < 0f) 1 else -1
                                                            lastCoverSwipeDir = dir
                                                            swipePendingSourceTrackId = currentDisplayedTrack.id
                                                            swipeTriggerSerial++
                                                            if (gesturePrefs.hapticFeedback) {
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            }
                                                            cardSpringJob?.cancel()
                                                            if (!reduceInlineMotion) {
                                                                val exitTarget = -dir * (artSizePx * 1.15f)
                                                                cardSpringJob = cardSwipeScope.launch {
                                                                    cardDragOffset.animateTo(
                                                                        targetValue = exitTarget,
                                                                        animationSpec = tween(
                                                                            durationMillis = 155,
                                                                            easing = FastOutSlowInEasing
                                                                        ),
                                                                        initialVelocity = velX.coerceIn(-4500f, 4500f)
                                                                    )
                                                                }
                                                            } else {
                                                                cardSwipeScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                                                    cardDragOffset.snapTo(0f)
                                                                }
                                                            }
                                                            if (dir > 0) viewModel.container.playerConnection.next()
                                                            else viewModel.container.playerConnection.previous()
                                                        } else {
                                                            springBackCard(velX)
                                                        }
                                                    }
                                                    break
                                                }

                                                if (event.changes.count { it.pressed } >= 2 || zoomHostState?.activeEntry != null) {
                                                    aborted = true
                                                    if (horizontalLocked) {
                                                        springBackCard()
                                                    }
                                                    break
                                                }

                                                if (!horizontalLocked && change.isConsumed) {
                                                    aborted = true
                                                    break
                                                }

                                                val delta = change.positionChange()
                                                totalDx += delta.x
                                                totalDy += delta.y
                                                velocityTracker.addPosition(change.uptimeMillis, change.position)

                                                if (!horizontalLocked && !aborted) {
                                                    if (abs(totalDy) > touchSlop && abs(totalDy) >= abs(totalDx)) {
                                                        aborted = true
                                                    } else if (abs(totalDx) > touchSlop && abs(totalDx) > abs(totalDy) * 1.15f) {
                                                        horizontalLocked = true
                                                        cardSpringJob?.cancel()
                                                        change.consume()
                                                        if (!reduceInlineMotion) {
                                                            val clamped = totalDx.coerceIn(-maxDragPx, maxDragPx)
                                                            cardSwipeScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                                                cardDragOffset.snapTo(clamped)
                                                            }
                                                        }
                                                    }
                                                } else if (horizontalLocked) {
                                                    change.consume()
                                                    if (!reduceInlineMotion) {
                                                        val clamped = totalDx.coerceIn(-maxDragPx, maxDragPx)
                                                        cardSwipeScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                                            cardDragOffset.snapTo(clamped)
                                                        }
                                                    }
                                                }

                                                if (aborted) break
                                            }
                                        } finally {
                                            if (!finishedCleanly && horizontalLocked && cardDragOffset.value != 0f) {
                                                springBackCard()
                                            }
                                        }
                                    }
                                }
                                .then(
                                    if (displayedTrack.id == track.id) Modifier.testTag("np_cover_art") else Modifier
                                )
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                TrackArtwork(
                                    artworkUri = displayedTrack.artworkUri,
                                    contentUri = displayedTrack.contentUri,
                                    contentDescription = "${displayedTrack.title} artwork",
                                    cornerRadius = 8.dp,
                                    isCircular = false,
                                    highRes = true,
                                    maxDecodeSizePx = coverDecodePx,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (displayedTrack.id == track.id) {
                                    coverMenuSlot()
                                }
                            }
                        }
                    }
                }
                }
            } else {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                        .testTag("np_inline_lyrics_overlay")
                ) {
                    val contentSidePad = if (fullWidthForLyrics) CadenceSpacing.md else 0.dp
                    Column(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (inlineLyricsLines.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(
                                        horizontal = maxOf(contentSidePad, CadenceSpacing.lg),
                                        vertical = CadenceSpacing.md
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = if (settings.karaokeEnabled) "No lyrics loaded for Karaoke yet." else "No lyrics found for this track yet.",
                                        style = MaterialTheme.typography.body2,
                                        color = ext.subtleText,
                                        textAlign = TextAlign.Center
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { viewModel.fetchLyricsForTrackSmart(track) },
                                            enabled = !isFetchingKaraokeLyrics,
                                            colors = ButtonDefaults.buttonColors(backgroundColor = accentColor),
                                            elevation = ButtonDefaults.elevation(0.dp, 2.dp),
                                            modifier = Modifier.testTag("np_inline_fetch_lyrics_btn")
                                        ) {
                                            SingleLineButtonLabel(
                                                if (isFetchingKaraokeLyrics) "FETCHING..." else "FETCH LYRICS",
                                                color = contrastOnColor(accentColor)
                                            )
                                        }
                                        OutlinedButton(onClick = { onOpenLyrics(track.id) }) {
                                            SingleLineButtonLabel("EDIT LYRICS")
                                        }
                                    }
                                }
                            }
                        } else {
                            InlineLyricsLazyList(
                                trackId = track.id,
                                lines = inlineLyricsLines,
                                isSynced = parsedInlineLyrics.isSynced,
                                karaokeEnabled = settings.karaokeEnabled,
                                showInlineLyrics = showInlineLyrics,
                                inlineSelectionMode = inlineSelectionMode,
                                selectedInlineIndices = selectedInlineIndices,
                                accentColor = accentColor,
                                horizontalContentPadding = contentSidePad,
                                progressFlow = viewModel.playbackProgress,
                                onToggleLine = { toggleInlineLine(it) },
                                onSeekTo = { ms -> viewModel.container.playerConnection.seekTo(ms) },
                                onCopyLine = { txt -> copyInlineLyricsText(txt) },
                                onShareLine = { txt -> shareInlineLyricsText(txt) },
                                onOpenLyrics = { onOpenLyrics(track.id) },
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                        }
                    }
                    coverMenuSlot()
                }
            }
            }
        }

        @Composable
        fun MetadataAndControlsSection(
            compactVertical: Boolean,
            horizontalContentPadding: Dp = 0.dp
        ) {
            val clipboardManager = LocalClipboardManager.current
            val metaGesturePrefs = LocalGesturePrefs.current
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                // Strictly LEFT-ALIGNED title, artist, album + right-side quick actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalContentPadding),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.Start
                    ) {
                        val copyText = "${cleanUiTag(track.title)} - ${cleanUiTag(track.artist)}"
                        Text(
                            text = cleanUiTag(track.title),
                            style = MaterialTheme.typography.h6.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Start,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = if (metaGesturePrefs.playerMetadataGestures) {
                                Modifier.combinedClickable(
                                    onClick = {},
                                    onLongClick = {
                                        if (metaGesturePrefs.hapticFeedback) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        clipboardManager.setText(AnnotatedString(copyText))
                                        viewModel.showMessage("Copied \"$copyText\"")
                                    }
                                )
                            } else Modifier
                        )
                        Spacer(Modifier.height(4.dp))
                        val parsedArtists = remember(track.artist, settings.splitArtistNamesEnabled) {
                            if (settings.splitArtistNamesEnabled) {
                                TextNormalizer.splitArtistNames(track.artist).ifEmpty { listOf(track.artist) }
                            } else {
                                listOf(track.artist)
                            }
                        }
                        val visibleArtists = remember(parsedArtists) { parsedArtists.take(3) }
                        val hiddenArtists = remember(parsedArtists) { parsedArtists.drop(3) }
                        var showHiddenArtistsDialog by remember(track.id) { mutableStateOf(false) }
                        if (showHiddenArtistsDialog && hiddenArtists.isNotEmpty()) {
                            val allArtists by viewModel.artists.collectAsStateWithLifecycle()
                            AlertDialog(
                                onDismissRequest = { showHiddenArtistsDialog = false },
                                title = { Text("More Artists (${hiddenArtists.size})", style = MaterialTheme.typography.h6) },
                                text = {
                                    CompositionLocalProvider(LocalFocusZoomOverlayHost provides null) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 360.dp)
                                                .verticalScroll(rememberScrollState())
                                        ) {
                                            hiddenArtists.forEachIndexed { idx, hiddenArtist ->
                                                val normalizedTarget = TextNormalizer.normalizeForSearch(hiddenArtist)
                                                val artistSummary = remember(hiddenArtist, allArtists, track.id) {
                                                    allArtists.firstOrNull {
                                                        it.artist.equals(hiddenArtist, ignoreCase = true) ||
                                                            (normalizedTarget.isNotBlank() && TextNormalizer.normalizeForSearch(it.artist) == normalizedTarget)
                                                    } ?: ArtistSummary(
                                                        artist = hiddenArtist,
                                                        trackCount = 1,
                                                        albumCount = 0,
                                                        artworkUri = track.artworkUri,
                                                        fallbackContentUri = track.contentUri
                                                    )
                                                }
                                                ArtistRowItem(
                                                    artist = artistSummary,
                                                    onClick = {
                                                        showHiddenArtistsDialog = false
                                                        onOpenArtist(artistSummary.artist)
                                                    },
                                                    onLongClick = {},
                                                    onMoreClick = {},
                                                    showDivider = idx < hiddenArtists.lastIndex,
                                                    showMoreButton = false,
                                                    horizontalPadding = 0.dp,
                                                    backgroundColor = Color.Transparent
                                                )
                                            }
                                        }
                                    }
                                },
                                confirmButton = {
                                    TextButton(onClick = { showHiddenArtistsDialog = false }) {
                                        Text("Close")
                                    }
                                }
                            )
                        }
                        if (visibleArtists.size <= 1 && hiddenArtists.isEmpty()) {
                            val single = visibleArtists.firstOrNull() ?: track.artist
                            Text(
                                text = cleanUiTag(single),
                                style = MaterialTheme.typography.subtitle1,
                                color = accentColor,
                                textAlign = TextAlign.Start,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable { onOpenArtist(single) }
                            )
                        } else {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start
                            ) {
                                visibleArtists.forEachIndexed { idx, singleArtist ->
                                    Text(
                                        text = cleanUiTag(singleArtist),
                                        style = MaterialTheme.typography.subtitle1,
                                        color = accentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.clickable { onOpenArtist(singleArtist) }
                                    )
                                    if (idx < visibleArtists.lastIndex || hiddenArtists.isNotEmpty()) {
                                        Text(
                                            text = ", ",
                                            style = MaterialTheme.typography.subtitle1,
                                            color = ext.subtleText
                                        )
                                    }
                                }
                                if (hiddenArtists.isNotEmpty()) {
                                    Text(
                                        text = "...",
                                        style = MaterialTheme.typography.subtitle1.copy(fontWeight = FontWeight.Bold),
                                        color = accentColor,
                                        modifier = Modifier
                                            .clickable { showHiddenArtistsDialog = true }
                                            .padding(horizontal = 4.dp)
                                            .testTag("np_more_artists_btn")
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        val cleanAlbum = cleanUiTag(track.album)
                        Text(
                            text = if (track.year > 0) "$cleanAlbum (${track.year})" else cleanAlbum,
                            style = MaterialTheme.typography.body2,
                            color = ext.subtleText,
                            textAlign = TextAlign.Start,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable {
                                onOpenAlbum(track.album, track.albumArtist.ifBlank { track.artist })
                            }
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                onPlaySimilarRadio?.invoke(track) ?: viewModel.playSimilarRadio(track)
                            },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("np_similar_radio")
                        ) {
                            Icon(
                                AppIcons.Radio,
                                contentDescription = "Go to Radio",
                                tint = ext.subtleText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        val npAnimEnabled = !(ext.isLiteSpeed || ext.config.reducedMotion)
                        if (ratingMode == RatingSystemMode.HEARTS) {
                            val favScale = if (npAnimEnabled) {
                                animateFloatAsState(
                                    targetValue = if (track.isFavorite) 1.14f else 1f,
                                    animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
                                    label = "np_fav_scale"
                                ).value
                            } else 1f
                            val favTint = if (npAnimEnabled) {
                                animateColorAsState(
                                    targetValue = if (track.isFavorite) MaterialTheme.colors.secondary else ext.subtleText,
                                    animationSpec = tween(180),
                                    label = "np_fav_tint"
                                ).value
                            } else {
                                if (track.isFavorite) MaterialTheme.colors.secondary else ext.subtleText
                            }
                            IconButton(
                                onClick = { viewModel.toggleFavorite(track) },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("np_favorite")
                            ) {
                                Icon(
                                    imageVector = if (track.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = if (track.isFavorite) "Remove favorite" else "Favorite",
                                    tint = favTint,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .then(
                                            if (npAnimEnabled) {
                                                Modifier.graphicsLayer {
                                                    scaleX = favScale
                                                    scaleY = favScale
                                                }
                                            } else Modifier
                                        )
                                )
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    val next = if (track.rating >= 5) 0 else track.rating + 1
                                    viewModel.setTrackRating(track.id, next)
                                },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("np_favorite")
                            ) {
                                Icon(
                                    imageVector = if (track.rating > 0) Icons.Default.Star else AppIcons.StarBorder,
                                    contentDescription = "Rating ${track.rating} stars",
                                    tint = if (track.rating > 0) accentColor else ext.subtleText,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(if (compactVertical) 4.dp else 6.dp))

                // Left-aligned technical codec & active EQ indicator + clean lyrics toggle pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalContentPadding),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val codecSummary = buildString {
                        append(track.format.uppercase().ifBlank { "AUDIO" })
                        if (track.bitrateKbps > 0) append(" • ${track.bitrateKbps}k")
                        if (track.sampleRateHz > 0) append(" • ${track.sampleRateHz / 1000}kHz")
                    }
                    Text(
                        text = codecSummary,
                        style = MaterialTheme.typography.overline.tabular(),
                        color = ext.subtleText,
                        modifier = Modifier.clickable { showCodecDialog = true }
                    )
                    if (eqState.enabled) {
                        Text(
                            text = "EQ: ${eqState.selectedPresetName}",
                            style = MaterialTheme.typography.overline,
                            color = accentColor,
                            modifier = Modifier.clickable { onOpenEqualizer() }
                        )
                    }
                    if (playback.playbackSpeed != 1f) {
                        Text(
                            text = "${String.format("%.2fx", playback.playbackSpeed)}",
                            style = MaterialTheme.typography.overline.tabular(),
                            color = accentColor,
                            modifier = Modifier.clickable { onOpenPlaybackSpeed() }
                        )
                    }
                    if (vocalRemoverSupported && settings.karaokeEnabled) {
                        val keySuffix = if (settings.karaokePitchSemitones != 0) {
                            " ${if (settings.karaokePitchSemitones > 0) "+" else ""}${settings.karaokePitchSemitones}st"
                        } else ""
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clickable { onOpenKaraokeSettings() }
                                .testTag("np_karaoke_badge")
                        ) {
                            if (isKaraokeBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .testTag("np_karaoke_loading_badge"),
                                    color = accentColor,
                                    strokeWidth = 1.5.dp
                                )
                            }
                            Text(
                                text = when {
                                    isKaraokeBuffering -> {
                                        val pctSuffix = vocalStemStatus.statusMessage
                                            .takeIf { vocalStemStatus.isBufferingForSegment && vocalStemStatus.trackId == track.id }
                                            ?.let { Regex("\\(\\d+%\\)").find(it)?.value }
                                            ?.let { " $it" }
                                            ?: ""
                                        "KARAOKE • LOADING$pctSuffix"
                                    }
                                    isKaraokeSpectralFallback -> "KARAOKE • SPECTRAL$keySuffix"
                                    else -> "KARAOKE$keySuffix"
                                },
                                style = MaterialTheme.typography.overline.tabular(),
                                color = accentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    val outLabel = activeOutputDevice?.shortLabel ?: "Speaker"
                    val isBt = activeOutputDevice?.isBluetooth == true
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (isBt) ext.primaryContainer else ext.tonalSurface,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .clickable { showDeviceManagerDialog = true }
                            .testTag("np_output_pill")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = activeOutputDevice?.icon ?: AppIcons.Speaker,
                                contentDescription = "Audio Output Device",
                                tint = if (isBt) MaterialTheme.colors.primary else ext.subtleText,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = outLabel,
                                style = MaterialTheme.typography.overline,
                                color = if (isBt) MaterialTheme.colors.primary else ext.subtleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                var continuousScrubPosMs by remember(track.id) { mutableStateOf<Long?>(null) }
                var continuousScrubDir by remember(track.id) { mutableIntStateOf(0) }
                var continuousScrubRateX by remember(track.id) { mutableIntStateOf(0) }

                Spacer(Modifier.height(if (compactVertical) 2.dp else 4.dp))

                // Isolated high-frequency progress slider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalContentPadding)
                ) {
                    NowPlayingSeekSection(
                        viewModel = viewModel,
                        accent = accentColor,
                        isWhiteNoiseLoop = isWhiteNoiseLoop,
                        isPlaying = playback.isPlaying,
                        hasBookmarks = trackBookmarks.isNotEmpty(),
                        bookmarks = trackBookmarks,
                        externalScrubPosMs = continuousScrubPosMs,
                        externalScrubDir = continuousScrubDir,
                        externalScrubRateX = continuousScrubRateX,
                        onOpenBookmarks = { showBookmarksDialog = true },
                        onQuickAddBookmark = { posMs ->
                            viewModel.addBookmark(track.id, "Mark ${trackBookmarks.size + 1}", posMs)
                        }
                    )
                }

                // Full-width real-time spectrum visualizer centered vertically on Play/Pause FAB center
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    FullWidthAudioVisualizer(
                        spectrumBandsFlow = viewModel.spectrumBands,
                        isPlaying = playback.isPlaying,
                        accentColor = accentColor,
                        reducedMotion = settings.themeConfig.reducedMotion,
                        liteMode = ext.isLiteSpeed,
                        height = if (compactVertical) 80.dp else 94.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalContentPadding),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                    val controlMotionTier = com.example.ui.theme.AdaptivePerformanceMonitor.resolveMotionTier(
                        isLiteSpeed = ext.isLiteSpeed,
                        reducedMotion = settings.themeConfig.reducedMotion
                    )
                    val controlsAnimEnabled = controlMotionTier == com.example.ui.theme.MotionTier.FULL
                    val disabledControlTint = ext.subtleText.copy(alpha = 0.35f)
                    val shuffleTint = if (isWhiteNoiseLoop) {
                        disabledControlTint
                    } else if (controlsAnimEnabled) {
                        animateColorAsState(
                            targetValue = if (playback.shuffleEnabled) accentColor else ext.subtleText,
                            animationSpec = com.example.ui.theme.CadenceMotion.microSpec(controlMotionTier),
                            label = "np_shuffle_tint"
                        ).value
                    } else {
                        if (playback.shuffleEnabled) accentColor else ext.subtleText
                    }
                    val repeatTint = if (isWhiteNoiseLoop) {
                        disabledControlTint
                    } else if (controlsAnimEnabled) {
                        animateColorAsState(
                            targetValue = if (playback.repeatMode != RepeatModeOption.OFF) accentColor else ext.subtleText,
                            animationSpec = com.example.ui.theme.CadenceMotion.microSpec(controlMotionTier),
                            label = "np_repeat_tint"
                        ).value
                    } else {
                        if (playback.repeatMode != RepeatModeOption.OFF) accentColor else ext.subtleText
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .combinedClickable(
                                enabled = !isWhiteNoiseLoop,
                                onClick = { viewModel.container.playerConnection.toggleShuffle() },
                                onLongClick = {
                                    if (!isWhiteNoiseLoop && metaGesturePrefs.playerMetadataGestures) {
                                        if (metaGesturePrefs.hapticFeedback) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onOpenQueue()
                                    }
                                }
                            )
                            .padding(10.dp)
                            .testTag("np_shuffle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            AppIcons.Shuffle,
                            contentDescription = "Shuffle",
                            tint = shuffleTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    HoldScrubTransportButton(
                        icon = AppIcons.SkipPrevious,
                        contentDescription = "Previous (Hold to rewind quickly)",
                        enabled = canSkipTrack,
                        isWhiteNoiseLoop = isWhiteNoiseLoop,
                        direction = -1,
                        trackId = track.id,
                        accent = accentColor,
                        enabledTint = MaterialTheme.colors.onBackground,
                        disabledTint = disabledControlTint,
                        progressFlow = viewModel.playbackProgress,
                        hapticEnabled = metaGesturePrefs.hapticFeedback,
                        onTapSkip = { viewModel.container.playerConnection.previous() },
                        onSeekTo = { targetMs -> viewModel.container.playerConnection.seekTo(targetMs) },
                        onScrubUpdate = { posMs, dir, rateX ->
                            continuousScrubPosMs = posMs
                            continuousScrubDir = dir
                            continuousScrubRateX = rateX
                        },
                        onScrubEnd = { finalMs ->
                            if (finalMs != null) {
                                viewModel.container.playerConnection.seekTo(finalMs)
                            }
                            continuousScrubPosMs = null
                            continuousScrubDir = 0
                            continuousScrubRateX = 0
                        },
                        modifier = Modifier.testTag("np_prev")
                    )
                    val fabAnimEnabled = !(ext.isLiteSpeed || ext.config.reducedMotion)
                    val fabScale = if (fabAnimEnabled) {
                        animateFloatAsState(
                            targetValue = if (playback.isPlaying || isKaraokeBuffering) 1.04f else 1f,
                            animationSpec = com.example.ui.theme.CadenceMotion.interactiveSpring(),
                            label = "np_play_fab_scale"
                        ).value
                    } else 1f
                    FloatingActionButton(
                        onClick = { viewModel.toggleVocalRemoverPlayPause() },
                        shape = CircleShape,
                        backgroundColor = accentColor,
                        contentColor = contrastOnColor(accentColor),
                        elevation = cadenceFabElevation(defaultElevation = 4.dp, pressedElevation = 6.dp),
                        modifier = Modifier
                            .size(if (compactVertical) 58.dp else 64.dp)
                            .then(
                                if (fabAnimEnabled) {
                                    Modifier.graphicsLayer {
                                        scaleX = fabScale
                                        scaleY = fabScale
                                    }
                                } else Modifier
                            )
                            .testTag("np_play_pause")
                    ) {
                        if (isKaraokeBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .size(26.dp)
                                    .testTag("np_play_buffering_spinner"),
                                color = contrastOnColor(accentColor),
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Icon(
                                imageVector = if (playback.isPlaying) AppIcons.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (playback.isPlaying) "Pause" else "Play",
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    HoldScrubTransportButton(
                        icon = AppIcons.SkipNext,
                        contentDescription = "Next (Hold to fast-forward quickly)",
                        enabled = canSkipTrack,
                        isWhiteNoiseLoop = isWhiteNoiseLoop,
                        direction = 1,
                        trackId = track.id,
                        accent = accentColor,
                        enabledTint = MaterialTheme.colors.onBackground,
                        disabledTint = disabledControlTint,
                        progressFlow = viewModel.playbackProgress,
                        hapticEnabled = metaGesturePrefs.hapticFeedback,
                        onTapSkip = { viewModel.container.playerConnection.next() },
                        onSeekTo = { targetMs -> viewModel.container.playerConnection.seekTo(targetMs) },
                        onScrubUpdate = { posMs, dir, rateX ->
                            continuousScrubPosMs = posMs
                            continuousScrubDir = dir
                            continuousScrubRateX = rateX
                        },
                        onScrubEnd = { finalMs ->
                            if (finalMs != null) {
                                viewModel.container.playerConnection.seekTo(finalMs)
                            }
                            continuousScrubPosMs = null
                            continuousScrubDir = 0
                            continuousScrubRateX = 0
                        },
                        modifier = Modifier.testTag("np_next")
                    )
                    IconButton(
                        onClick = { viewModel.container.playerConnection.cycleRepeatMode() },
                        enabled = !isWhiteNoiseLoop,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .cadencePressScale(enabled = !isWhiteNoiseLoop)
                            .cadenceHoldToInspect(
                                enabled = !isWhiteNoiseLoop && metaGesturePrefs.playerMetadataGestures && playback.repeatMode != RepeatModeOption.OFF,
                                hapticEnabled = metaGesturePrefs.hapticFeedback
                            ) {
                                viewModel.container.playerConnection.setRepeatMode(RepeatModeOption.OFF)
                                viewModel.showMessage("Repeat turned off")
                            }
                            .testTag("np_repeat")
                    ) {
                        Icon(
                            imageVector = if (playback.repeatMode == RepeatModeOption.ONE) AppIcons.RepeatOne else AppIcons.Repeat,
                            contentDescription = "Repeat mode",
                            tint = repeatTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    }
                }

                // Clean Material 2 secondary actions row
                val abActive = playback.abLoopStartMs != null && playback.abLoopEndMs != null
                val effectiveSeekBackSec = settings.seekIntervalSec
                val effectiveSeekForwardSec = settings.seekIntervalSec
                val disabledSecondaryColor = ext.subtleText.copy(alpha = 0.35f)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalContentPadding),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { viewModel.container.playerConnection.seekBy(-effectiveSeekBackSec * 1000L) },
                        enabled = !isWhiteNoiseLoop,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = ext.subtleText,
                            disabledContentColor = disabledSecondaryColor
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .cadencePressScale(enabled = !isWhiteNoiseLoop)
                            .testTag("np_seek_back_btn")
                    ) {
                        Icon(AppIcons.Replay10, contentDescription = "Seek back $effectiveSeekBackSec seconds", modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        SingleLineButtonLabel("-${effectiveSeekBackSec}s", style = MaterialTheme.typography.caption)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(MaterialTheme.shapes.small)
                            .combinedClickable(
                                onClick = { onOpenPlaybackSpeed() },
                                onLongClick = {
                                    if (metaGesturePrefs.playerMetadataGestures) {
                                        if (metaGesturePrefs.hapticFeedback) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.container.playerConnection.setPlaybackSpeedAndPitch(1.0f, 1.0f)
                                        viewModel.showMessage("Playback speed reset to 1.00x")
                                    }
                                }
                            )
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        val speedTint = if (playback.playbackSpeed != 1f) accentColor else ext.subtleText
                        Icon(AppIcons.Speed, contentDescription = "Playback Speed", tint = speedTint, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        SingleLineButtonLabel(String.format("%.2fx", playback.playbackSpeed), style = MaterialTheme.typography.caption, color = speedTint)
                    }
                    TextButton(
                        onClick = { showAbLoopBar = !showAbLoopBar },
                        enabled = !isWhiteNoiseLoop,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = if (abActive) accentColor else ext.subtleText,
                            disabledContentColor = disabledSecondaryColor
                        ),
                        modifier = Modifier.weight(1f).testTag("np_ab_loop_btn")
                    ) {
                        SingleLineButtonLabel(if (abActive) "A-B ON" else "A-B", style = MaterialTheme.typography.caption)
                    }
                    TextButton(
                        onClick = { onOpenSleepTimer() },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = if (sleepState.mode != SleepTimerMode.OFF) accentColor else ext.subtleText
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(AppIcons.Timer, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        SingleLineButtonLabel(
                            text = if (sleepState.mode != SleepTimerMode.OFF) {
                                if (sleepState.remainingMs > 0L) TextNormalizer.formatDuration(sleepState.remainingMs)
                                else "${sleepState.remainingTracks}t"
                            } else "Timer",
                            style = MaterialTheme.typography.caption
                        )
                    }
                    TextButton(
                        onClick = { viewModel.container.playerConnection.seekBy(effectiveSeekForwardSec * 1000L) },
                        enabled = !isWhiteNoiseLoop,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = ext.subtleText,
                            disabledContentColor = disabledSecondaryColor
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .cadencePressScale(enabled = !isWhiteNoiseLoop)
                            .testTag("np_seek_forward_btn")
                    ) {
                        Icon(AppIcons.Forward10, contentDescription = "Seek forward $effectiveSeekForwardSec seconds", modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        SingleLineButtonLabel("+${effectiveSeekForwardSec}s", style = MaterialTheme.typography.caption)
                    }
                }

                if (!isWhiteNoiseLoop && (showAbLoopBar || playback.abLoopStartMs != null)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalContentPadding, vertical = 6.dp)
                    ) {
                        Divider(color = ext.dividerColor)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.container.playerConnection.setAbLoopPoint(true) },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                SingleLineButtonLabel(
                                    text = playback.abLoopStartMs?.let { "A ${TextNormalizer.formatDuration(it)}" } ?: "Set A",
                                    style = MaterialTheme.typography.caption
                                )
                            }
                            if (playback.abLoopStartMs != null) {
                                TextButton(
                                    onClick = { viewModel.container.playerConnection.nudgeAbLoop(true, -500L) },
                                    contentPadding = PaddingValues(horizontal = 4.dp)
                                ) { SingleLineButtonLabel("-0.5", style = MaterialTheme.typography.overline) }
                            }
                            OutlinedButton(
                                onClick = { viewModel.container.playerConnection.setAbLoopPoint(false) },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                SingleLineButtonLabel(
                                    text = playback.abLoopEndMs?.let { "B ${TextNormalizer.formatDuration(it)}" } ?: "Set B",
                                    style = MaterialTheme.typography.caption
                                )
                            }
                            if (playback.abLoopEndMs != null) {
                                TextButton(
                                    onClick = { viewModel.container.playerConnection.nudgeAbLoop(false, 500L) },
                                    contentPadding = PaddingValues(horizontal = 4.dp)
                                ) { SingleLineButtonLabel("+0.5", style = MaterialTheme.typography.overline) }
                            }
                            IconButton(
                                onClick = {
                                    viewModel.container.playerConnection.clearAbLoop()
                                    showAbLoopBar = false
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Clear A-B Loop", modifier = Modifier.size(16.dp))
                            }
                        }
                        Divider(color = ext.dividerColor)
                    }
                }

                Spacer(Modifier.height(if (compactVertical) 4.dp else 6.dp))
            }
        }

        val bgSurface = MaterialTheme.colors.background
        val ambientBrush = remember(showAmbientBackdrop, artworkPalette, ext.isDark, bgSurface) {
            if (showAmbientBackdrop && artworkPalette != null) {
                val calibratedAmbient = calibrateCoverThemeColor(
                    color = artworkPalette.dominant,
                    effectiveDark = ext.isDark,
                    satMultiplier = 0.9f,
                    targetLightness = if (ext.isDark) 0.34f else 0.72f
                )
                Brush.verticalGradient(
                    colors = listOf(
                        calibratedAmbient.copy(alpha = if (ext.isDark) 0.28f else 0.16f),
                        bgSurface.copy(alpha = 0.94f),
                        bgSurface
                    )
                )
            } else null
        }
        val ambientMod = if (ambientBrush != null) Modifier.background(ambientBrush) else Modifier

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(ambientMod)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                CadenceAdaptiveTopBar(
                    backgroundColor = if (showInlineLyrics) ext.primaryContainer else Color.Transparent,
                    contentColor = if (showInlineLyrics) ext.onPrimaryContainer else MaterialTheme.colors.onBackground,
                    elevation = if (showInlineLyrics && !ext.isLiteSpeed) 4.dp else 0.dp,
                    minTitleWidthDp = if (showInlineLyrics) 44.dp else 100.dp,
                    navigationIcon = {
                        IconButton(
                            onClick = { finishPlayerDismiss(animate = true) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Collapse Player",
                                tint = if (showInlineLyrics) ext.onPrimaryContainer else MaterialTheme.colors.onBackground
                            )
                        }
                    },
                    title = {
                        if (showInlineLyrics && inlineSelectionMode) {
                            Text(
                                text = "${selectedInlineIndices.size}/6 selected",
                                style = MaterialTheme.typography.subtitle1.tabular(),
                                fontWeight = FontWeight.SemiBold,
                                color = ext.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.Start) {
                                Text(
                                    text = if (trackPosLabel.isNotBlank()) "PLAYING • $trackPosLabel" else "NOW PLAYING",
                                    style = MaterialTheme.typography.overline.tabular(),
                                    color = if (showInlineLyrics) ext.onPrimaryContainer.copy(alpha = 0.78f) else ext.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = cleanUiTag(track.album.ifBlank { track.artist }),
                                    style = MaterialTheme.typography.subtitle2,
                                    color = if (showInlineLyrics) ext.onPrimaryContainer else MaterialTheme.colors.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.clickable {
                                        onOpenAlbum(track.album, track.albumArtist.ifBlank { track.artist })
                                    }
                                )
                            }
                        }
                    },
                    actions = {
                        if (showInlineLyrics) {
                            if (inlineSelectionMode) {
                                TextButton(
                                    onClick = { showInlineCardShareDialog = true },
                                    enabled = selectedInlineIndices.isNotEmpty(),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("np_inline_selection_card_btn")
                                ) {
                                    SingleLineButtonLabel("CARD", color = ext.onPrimaryContainer)
                                }
                                TextButton(
                                    onClick = {
                                        selectedInlineIndices = emptySet()
                                        inlineSelectionMode = false
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("np_inline_selection_clear_btn")
                                ) {
                                    SingleLineButtonLabel("CLEAR", color = ext.onPrimaryContainer)
                                }
                            }
                            IconButton(
                                onClick = {
                                    viewModel.setKaraokeEnabled(
                                        enabled = !settings.karaokeEnabled,
                                        autoFetchLyricsIfMissing = true
                                    )
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("np_inline_karaoke_btn")
                            ) {
                                Icon(
                                    imageVector = AppIcons.Mic,
                                    contentDescription = if (settings.karaokeEnabled) "Disable Karaoke" else "Enable Karaoke",
                                    tint = if (settings.karaokeEnabled) MaterialTheme.colors.primary else ext.onPrimaryContainer,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            IconButton(
                                onClick = { onOpenLyrics(track.id) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("np_inline_lyrics_edit")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit lyrics",
                                    tint = ext.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = { onOpenLyrics(track.id) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("np_inline_lyrics_fullscreen")
                            ) {
                                Icon(
                                    imageVector = AppIcons.Fullscreen,
                                    contentDescription = "Fullscreen lyrics",
                                    tint = ext.onPrimaryContainer,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Box {
                                IconButton(
                                    onClick = { showInlineMoreMenu = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("np_inline_lyrics_more")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "More lyrics actions",
                                        tint = ext.onPrimaryContainer,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = showInlineMoreMenu,
                                    onDismissRequest = { showInlineMoreMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        onClick = {
                                            showInlineMoreMenu = false
                                            viewModel.fetchLyricsForTrackSmart(track)
                                        },
                                        enabled = !isFetchingKaraokeLyrics,
                                        modifier = Modifier.testTag("np_inline_menu_fetch_lyrics")
                                    ) {
                                        Icon(AppIcons.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Text(if (isFetchingKaraokeLyrics) "Fetching Lyrics..." else "Fetch Online Lyrics")
                                    }
                                    if (vocalRemoverSupported) {
                                        DropdownMenuItem(
                                            onClick = {
                                                showInlineMoreMenu = false
                                                onOpenKaraokeSettings()
                                            }
                                        ) {
                                            Icon(AppIcons.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(10.dp))
                                            Text("Vocal Remover & Karaoke…")
                                        }
                                    }
                                    if (inlineLyricsLines.isNotEmpty()) {
                                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                        DropdownMenuItem(
                                            onClick = {
                                                showInlineMoreMenu = false
                                                inlineSelectionMode = true
                                            }
                                        ) {
                                            Icon(AppIcons.SelectAll, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(10.dp))
                                            Text("Select Lines for Lyric Card")
                                        }
                                        DropdownMenuItem(
                                            onClick = {
                                                showInlineMoreMenu = false
                                                showInlineCardShareDialog = true
                                            }
                                        ) {
                                            Icon(AppIcons.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(10.dp))
                                            Text("Share Lyric Card")
                                        }
                                        DropdownMenuItem(
                                            onClick = {
                                                showInlineMoreMenu = false
                                                copyInlineLyricsText()
                                            }
                                        ) {
                                            Icon(AppIcons.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(10.dp))
                                            Text("Copy Lyrics")
                                        }
                                        DropdownMenuItem(
                                            onClick = {
                                                showInlineMoreMenu = false
                                                shareInlineLyricsText()
                                            }
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(10.dp))
                                            Text("Share Lyrics as Text")
                                        }
                                    }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    DropdownMenuItem(
                                        onClick = {
                                            showInlineMoreMenu = false
                                            onOpenLyrics(track.id)
                                        }
                                    ) {
                                        Icon(AppIcons.Lyrics, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Text("Open Lyrics Studio")
                                    }
                                }
                            }
                            IconButton(
                                onClick = {
                                    if (inlineSelectionMode) {
                                        inlineSelectionMode = false
                                        selectedInlineIndices = emptySet()
                                    } else {
                                        showInlineLyrics = false
                                    }
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("np_inline_lyrics_close")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = if (inlineSelectionMode) "Exit Line Selection" else "Close Lyrics View",
                                    tint = ext.onPrimaryContainer,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        } else {
                            IconButton(
                                onClick = { showDeviceManagerDialog = true },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("np_device_manager_btn")
                            ) {
                                Icon(
                                    imageVector = activeOutputDevice?.icon ?: AppIcons.Bluetooth,
                                    contentDescription = "Bluetooth & Output Devices",
                                    tint = if (activeOutputDevice?.isBluetooth == true) accentColor else ext.subtleText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = { toggleFloatingLyricsOverlay() },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("np_overlay_toggle")
                            ) {
                                Icon(
                                    AppIcons.PictureInPictureAlt,
                                    contentDescription = "Floating Lyrics Overlay",
                                    tint = if (settings.lyricsOverlayEnabled) accentColor else ext.subtleText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Box {
                                IconButton(
                                    onClick = { showOverflowMenu = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("np_overflow_menu_btn")
                                ) {
                                    Icon(Icons.Default.MoreVert, contentDescription = "More player options")
                                }
                                if (showOverflowMenu) {
                                    DropdownMenu(expanded = true, onDismissRequest = { showOverflowMenu = false }) {
                                        DropdownMenuItem(
                                            onClick = {
                                                showOverflowMenu = false
                                                onOpenKaraokeSettings()
                                            },
                                            enabled = vocalRemoverSupported,
                                            modifier = Modifier.testTag("np_menu_karaoke")
                                        ) {
                                            Text(
                                                if (vocalRemoverSupported) "Vocal Remover & Karaoke…"
                                                else "Vocal Remover (Low-end device)"
                                            )
                                        }
                                        DropdownMenuItem(onClick = {
                                            showOverflowMenu = false
                                            showDeviceManagerDialog = true
                                        }) { Text("Bluetooth & Audio Output Manager") }
                                        DropdownMenuItem(
                                            onClick = {
                                                showOverflowMenu = false
                                                showBookmarksDialog = true
                                            },
                                            enabled = !isWhiteNoiseLoop
                                        ) {
                                            Text(
                                                if (trackBookmarks.isNotEmpty()) "Track Marks (${trackBookmarks.size})"
                                                else "Track Marks"
                                            )
                                        }
                                        if (hasTrackArtwork) {
                                            DropdownMenuItem(onClick = {
                                                showOverflowMenu = false
                                                viewModel.applyCoverArtworkAsTheme(
                                                    artworkUri = track.artworkUri,
                                                    contentUri = track.contentUri,
                                                    label = track.album.ifBlank { track.title }
                                                )
                                            }) { Text("Set Cover Colors as Theme") }
                                        }
                                        DropdownMenuItem(onClick = {
                                            showOverflowMenu = false
                                            onOpenGestureSettings()
                                        }) { Text("Player & Cover Gestures…") }
                                        DropdownMenuItem(onClick = {
                                            showOverflowMenu = false
                                            onPlaySimilarRadio?.invoke(track) ?: viewModel.playSimilarRadio(track)
                                        }) { Text("Go to Radio") }
                                        DropdownMenuItem(
                                            onClick = {
                                                showOverflowMenu = false
                                                onOpenHarmonySearch?.invoke(track) ?: viewModel.initSmartSearchForHarmonyBuilder(track.id)
                                            },
                                            enabled = !isWhiteNoiseLoop,
                                            modifier = Modifier.testTag("np_menu_harmony_search")
                                        ) { Text("Harmony Search") }
                                        DropdownMenuItem(onClick = {
                                            showOverflowMenu = false
                                            onAddToPlaylist(track.id)
                                        }) { Text("Add to Playlist") }
                                        DropdownMenuItem(
                                            onClick = {
                                                showOverflowMenu = false
                                                onFetchTagsOnline(track.id)
                                            },
                                            modifier = Modifier.testTag("np_menu_fetch_tags_online")
                                        ) { Text("Fetch Tags Online") }
                                        DropdownMenuItem(onClick = {
                                            showOverflowMenu = false
                                            onOpenTrimmer(track)
                                        }) { Text("Trim Audio") }
                                        DropdownMenuItem(onClick = {
                                            showOverflowMenu = false
                                            onOpenMerger(track)
                                        }) { Text("Merge Audio") }
                                        DropdownMenuItem(onClick = {
                                            showOverflowMenu = false
                                            showCodecDialog = true
                                        }) { Text("Audio Codec Details") }
                                        DropdownMenuItem(onClick = {
                                            showOverflowMenu = false
                                            coverController.openLightbox()
                                        }) { Text("View Full Cover Art") }
                                        DropdownMenuItem(
                                            onClick = {
                                                showOverflowMenu = false
                                                onRenameTrack(track)
                                            },
                                            enabled = !isWhiteNoiseLoop,
                                            modifier = Modifier.testTag("np_menu_rename_file")
                                        ) { Text("Rename Audio File") }
                                        DropdownMenuItem(
                                            onClick = {
                                                showOverflowMenu = false
                                                onDeleteTrack(track)
                                            },
                                            enabled = !isWhiteNoiseLoop,
                                            modifier = Modifier.testTag("np_menu_delete_file")
                                        ) { Text("Delete File from Device", color = MaterialTheme.colors.error) }
                                    }
                                }
                            }
                        }
                    }
                )
                if (showInlineLyrics) {
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val isWide = maxWidth >= 640.dp && maxWidth > maxHeight
                    val isTightHeight = maxHeight < 580.dp

                    if (isWide) {
                        val artSize = min(maxWidth * 0.42f, maxHeight - CadenceSpacing.lg).coerceAtLeast(160.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    horizontal = CadenceSpacing.lg,
                                    vertical = CadenceSpacing.md
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xl)
                        ) {
                            SquareCoverBlock(artSize)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                MetadataAndControlsSection(compactVertical = true)
                            }
                        }
                    } else {
                        val maxArtW = (maxWidth - (CadenceSpacing.lg * 2)).coerceAtLeast(150.dp)
                        val availableHeight = maxHeight
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                        ) {
                            SubcomposeLayout(modifier = Modifier.fillMaxWidth()) { constraints ->
                                val width = constraints.maxWidth
                                val viewportHeightPx = availableHeight.roundToPx()
                                val itemConstraints = constraints.copy(
                                    minWidth = width,
                                    maxWidth = width,
                                    minHeight = 0,
                                    maxHeight = Constraints.Infinity
                                )
                                val controlsPlaceables = subcompose("controls") {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        MetadataAndControlsSection(
                                            compactVertical = isTightHeight,
                                            horizontalContentPadding = CadenceSpacing.lg
                                        )
                                    }
                                }.map { it.measure(itemConstraints) }
                                val controlsHeightPx = controlsPlaceables.maxOfOrNull { it.height } ?: 0

                                val remainingHeightPx = (viewportHeightPx - controlsHeightPx).coerceAtLeast(0)
                                val remainingHeightDp = remainingHeightPx.toDp()
                                val verticalPad = (remainingHeightDp * 0.055f).coerceIn(8.dp, 24.dp)
                                val minArtSize = 150.dp
                                val dynamicArtSize = min(maxArtW, remainingHeightDp - verticalPad * 2)
                                    .coerceAtLeast(minArtSize)
                                val minSlotHeightPx = (dynamicArtSize + verticalPad * 2).roundToPx()
                                val coverSlotHeightPx = remainingHeightPx.coerceAtLeast(minSlotHeightPx)

                                val coverPlaceables = subcompose("cover") {
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        SquareCoverBlock(dynamicArtSize, fullWidthForLyrics = true)
                                    }
                                }.map {
                                    it.measure(
                                        itemConstraints.copy(
                                            minHeight = coverSlotHeightPx,
                                            maxHeight = coverSlotHeightPx
                                        )
                                    )
                                }

                                val totalHeight = coverSlotHeightPx + controlsHeightPx
                                layout(width, totalHeight) {
                                    coverPlaceables.forEach { it.placeRelative(0, 0) }
                                    controlsPlaceables.forEach { it.placeRelative(0, coverSlotHeightPx) }
                                }
                            }
                        }
                    }
                }
            PlayerBottomNavBar(
                activeTab = null,
                accentColor = accentColor,
                lyricsActiveOverride = showInlineLyrics,
                eqActiveOverride = eqState.enabled,
                onOpenQueue = onOpenQueue,
                onOpenLyrics = { onOpenLyrics(track.id) },
                onOpenEqualizer = onOpenEqualizer,
                onOpenTagEditor = { onOpenTagEditor(track.id) },
                onShare = { viewModel.shareTracks(listOf(track)) }
            )
        }
    }
    }
}

@Composable
private fun HoldScrubTransportButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    isWhiteNoiseLoop: Boolean,
    direction: Int,
    trackId: Long,
    accent: Color,
    enabledTint: Color,
    disabledTint: Color,
    progressFlow: kotlinx.coroutines.flow.StateFlow<PlaybackProgressState>,
    hapticEnabled: Boolean,
    onTapSkip: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onScrubUpdate: (posMs: Long, direction: Int, rateX: Int) -> Unit,
    onScrubEnd: (finalMs: Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val haptic = LocalHapticFeedback.current
    val latestEnabled by rememberUpdatedState(enabled)
    val latestWhiteNoise by rememberUpdatedState(isWhiteNoiseLoop)
    val latestHaptic by rememberUpdatedState(hapticEnabled)
    val latestOnTapSkip by rememberUpdatedState(onTapSkip)
    val latestOnSeekTo by rememberUpdatedState(onSeekTo)
    val latestOnScrubUpdate by rememberUpdatedState(onScrubUpdate)
    val latestOnScrubEnd by rememberUpdatedState(onScrubEnd)

    var isScrubbingActive by remember(trackId) { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isScrubbingActive) 1.12f else 1f,
        animationSpec = if (ext.isLiteSpeed || ext.config.reducedMotion) snap() else CadenceMotion.interactiveSpring(),
        label = "transport_hold_scale"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(
                if (isScrubbingActive) accent.copy(alpha = 0.16f) else Color.Transparent
            )
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
                onClick {
                    if (latestEnabled) {
                        latestOnTapSkip()
                        true
                    } else {
                        false
                    }
                }
            }
            .pointerInput(trackId, enabled, isWhiteNoiseLoop) {
                if (!enabled) return@pointerInput
                val slop = viewConfiguration.touchSlop * 1.6f
                val holdTimeoutMs = viewConfiguration.longPressTimeoutMillis.coerceIn(260L, 420L)
                coroutineScope {
                    val gestureScope = this
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val downPos = down.position
                        var tappedBeforeTimeout = false
                        var canceledBeforeTimeout = false

                        val preHoldCompleted = this@awaitEachGesture.withTimeoutOrNull(holdTimeoutMs) {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                if (change == null) {
                                    canceledBeforeTimeout = true
                                    return@withTimeoutOrNull true
                                }
                                if (change.changedToUpIgnoreConsumed()) {
                                    change.consume()
                                    tappedBeforeTimeout = true
                                    return@withTimeoutOrNull true
                                }
                                if ((change.position - downPos).getDistance() > slop) {
                                    canceledBeforeTimeout = true
                                    return@withTimeoutOrNull true
                                }
                            }
                            false
                        }

                        if (preHoldCompleted != null) {
                            if (tappedBeforeTimeout && !canceledBeforeTimeout && latestEnabled) {
                                latestOnTapSkip()
                            }
                            return@awaitEachGesture
                        }

                        if (latestWhiteNoise || !latestEnabled) {
                            return@awaitEachGesture
                        }

                        if (latestHaptic) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        isScrubbingActive = true
                        var lastScrubbedMs = progressFlow.value.positionMs.coerceAtLeast(0L)
                        val scrubJob = gestureScope.launch {
                            val startMs = SystemClock.elapsedRealtime()
                            val snapshotDur = progressFlow.value.durationMs.coerceAtLeast(1L)
                            var curPosMs = lastScrubbedMs.coerceIn(0L, snapshotDur)
                            var tickIndex = 0
                            while (true) {
                                val elapsedHold = maxOf(
                                    SystemClock.elapsedRealtime() - startMs,
                                    tickIndex * 50L
                                )
                                val rateX = when {
                                    elapsedHold < 900L -> 12
                                    elapsedHold < 2200L -> 24
                                    else -> 45
                                }
                                val dur = progressFlow.value.durationMs.coerceAtLeast(snapshotDur)
                                val rawStep = (50L * rateX)
                                val maxStepForShortTrack = (dur / 22L).coerceAtLeast(250L)
                                val stepMs = rawStep.coerceAtMost(maxStepForShortTrack)
                                curPosMs = (curPosMs + direction * stepMs).coerceIn(0L, dur)
                                lastScrubbedMs = curPosMs
                                latestOnScrubUpdate(curPosMs, direction, rateX)
                                if (tickIndex % 2 == 0) {
                                    latestOnSeekTo(curPosMs)
                                }
                                tickIndex++
                                delay(50L)
                            }
                        }

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val active = event.changes.any { it.pressed }
                                if (!active) {
                                    event.changes.forEach { it.consume() }
                                    break
                                }
                            }
                        } finally {
                            scrubJob.cancel()
                            isScrubbingActive = false
                            latestOnScrubEnd(lastScrubbedMs)
                        }
                    }
                }
            }
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = when {
                !enabled -> disabledTint
                isScrubbingActive -> accent
                else -> enabledTint
            },
            modifier = Modifier.size(32.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NowPlayingSeekSection(
    viewModel: MainViewModel,
    accent: Color,
    isWhiteNoiseLoop: Boolean = false,
    isPlaying: Boolean = false,
    hasBookmarks: Boolean = false,
    bookmarks: List<BookmarkEntity> = emptyList(),
    externalScrubPosMs: Long? = null,
    externalScrubDir: Int = 0,
    externalScrubRateX: Int = 0,
    onOpenBookmarks: (() -> Unit)? = null,
    onQuickAddBookmark: ((Long) -> Unit)? = null
) {
    val ext = LocalCadenceTheme.current

    val progress by viewModel.playbackProgress.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val duration = progress.durationMs.coerceAtLeast(1L)
    val displayPosMs = when {
        isDragging -> (dragFraction * duration).toLong()
        externalScrubPosMs != null -> externalScrubPosMs.coerceIn(0L, duration)
        else -> progress.positionMs
    }
    val sliderPos = if (isDragging) dragFraction else (displayPosMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    val nearestBookmark = if (bookmarks.isEmpty()) {
        null
    } else {
        remember(bookmarks, displayPosMs) {
            bookmarks.minByOrNull { kotlin.math.abs(it.positionMs - displayPosMs) }
                ?.takeIf { kotlin.math.abs(it.positionMs - displayPosMs) <= 2_500L }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Slider(
                value = sliderPos,
                onValueChange = {
                    isDragging = true
                    dragFraction = it
                },
                onValueChangeFinished = {
                    viewModel.container.playerConnection.seekTo((dragFraction * duration).toLong())
                    isDragging = false
                },
                colors = SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent,
                    inactiveTrackColor = ext.dividerColor
                ),
                modifier = Modifier.fillMaxWidth().testTag("np_seekbar")
            )
            if (bookmarks.isNotEmpty() && duration > 0L) {
                val inactiveTickColor = MaterialTheme.colors.onSurface.copy(alpha = 0.85f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp)
                        .height(22.dp)
                        .align(Alignment.Center)
                ) {
                    val trackWidth = size.width
                    val centerY = size.height / 2f
                    bookmarks.forEach { bm ->
                        val frac = (bm.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                        val x = trackWidth * frac
                        val isNear = nearestBookmark?.id == bm.id
                        val tickColor = if (isNear) accent else inactiveTickColor
                        val tickHeight = if (isNear) 12.dp.toPx() else 8.dp.toPx()
                        drawRoundRect(
                            color = tickColor,
                            topLeft = Offset(x - 1.4.dp.toPx(), centerY - tickHeight / 2f),
                            size = Size(2.8.dp.toPx(), tickHeight),
                            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                        )
                        drawCircle(
                            color = accent,
                            radius = if (isNear) 3.6.dp.toPx() else 2.5.dp.toPx(),
                            center = Offset(x, centerY - tickHeight / 2f - 2.dp.toPx())
                        )
                    }
                }
            }
        }
        val gesturePrefs = LocalGesturePrefs.current
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .padding(horizontal = 4.dp)
                .testTag("np_seek_time_row")
        ) {
            Text(
                text = TextNormalizer.formatDuration(displayPosMs),
                style = MaterialTheme.typography.overline.tabular(),
                color = if (externalScrubDir != 0) accent else ext.subtleText,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .cadenceQuickDoubleTap(
                        enabled = gesturePrefs.playerCoverEdgeDoubleTapSeek,
                        hapticEnabled = gesturePrefs.hapticFeedback
                    ) {
                        viewModel.container.playerConnection.seekBy(-10_000L)
                    }
                    .padding(horizontal = 4.dp)
            )
            if (externalScrubDir != 0 && externalScrubRateX > 0) {
                Surface(
                    color = ext.primaryContainer,
                    shape = RoundedCornerShape(CadenceRadius.pill),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .height(22.dp)
                        .widthIn(min = 68.dp)
                        .testTag("np_scrub_speed_badge")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Text(
                            text = if (externalScrubDir < 0) "<< ${externalScrubRateX}x" else "${externalScrubRateX}x >>",
                            style = MaterialTheme.typography.overline.tabular(),
                            color = accent,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            } else if (onOpenBookmarks != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .height(22.dp)
                        .clip(CircleShape)
                        .combinedClickable(
                            onClick = onOpenBookmarks,
                            onLongClick = {
                                if (gesturePrefs.hapticFeedback) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                onQuickAddBookmark?.invoke(displayPosMs)
                            }
                        )
                        .padding(horizontal = 8.dp)
                        .testTag("np_bookmark_btn")
                ) {
                    Icon(
                        imageVector = if (hasBookmarks) AppIcons.Bookmark else AppIcons.BookmarkBorder,
                        contentDescription = if (hasBookmarks) "Manage Track Marks" else "Add or Manage Track Marks",
                        tint = if (hasBookmarks) accent else ext.subtleText,
                        modifier = Modifier.size(14.dp)
                    )
                    if (nearestBookmark != null) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = nearestBookmark.label,
                            style = MaterialTheme.typography.overline,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (bookmarks.isNotEmpty()) {
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "${bookmarks.size}",
                            style = MaterialTheme.typography.overline.tabular(),
                            color = accent
                        )
                    }
                }
            }
            Text(
                text = "-${TextNormalizer.formatDuration((duration - displayPosMs).coerceAtLeast(0L))}",
                style = MaterialTheme.typography.overline.tabular(),
                color = if (externalScrubDir != 0) accent else ext.subtleText,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .cadenceQuickDoubleTap(
                        enabled = gesturePrefs.playerCoverEdgeDoubleTapSeek,
                        hapticEnabled = gesturePrefs.hapticFeedback
                    ) {
                        viewModel.container.playerConnection.seekBy(10_000L)
                    }
                    .padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun PlayerToolButton(
    icon: ImageVector,
    label: String,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .cadencePressScale()
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp)
            .testTag(tag)
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = MaterialTheme.colors.onSurface,
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.overline,
            color = ext.subtleText,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TrackMarksDialog(
    track: TrackEntity,
    viewModel: MainViewModel,
    onSeek: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        BackHandler(onBack = onDismiss)
        Surface(
            color = MaterialTheme.colors.background,
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .testTag("track_marks_dialog")
        ) {
            MarksManagerContent(
                track = track,
                viewModel = viewModel,
                embeddedMode = false,
                onSeekCurrentTrack = { pos ->
                    onSeek(pos)
                    onDismiss()
                },
                onPlayTrackAtPosition = { target, pos ->
                    viewModel.playTrackAtPosition(target, pos)
                    onDismiss()
                },
                onClose = onDismiss
            )
        }
    }
}

@Composable
fun BookmarksScreen(
    viewModel: MainViewModel,
    showBackButton: Boolean = false,
    onBack: () -> Unit = {}
) {
    val ext = LocalCadenceTheme.current
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()

    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .let { if (showBackButton) it.statusBarsPadding() else it }
            .testTag("bookmarks_screen")
    ) {
        if (showBackButton) {
            CadenceAdaptiveTopBar(
                title = {
                    Text(
                        text = "Bookmarks",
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
        MarksManagerContent(
            track = playback.currentTrack,
            viewModel = viewModel,
            embeddedMode = true,
            onSeekCurrentTrack = { posMs ->
                viewModel.container.playerConnection.seekTo(posMs)
            },
            onPlayTrackAtPosition = { target, posMs ->
                viewModel.playTrackAtPosition(target, posMs)
            }
        )
    }
}

@Composable
fun MarksManagerContent(
    track: TrackEntity?,
    viewModel: MainViewModel,
    embeddedMode: Boolean,
    onSeekCurrentTrack: (Long) -> Unit,
    onPlayTrackAtPosition: (TrackEntity, Long) -> Unit,
    onClose: (() -> Unit)? = null
) {
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val focusManager = LocalFocusManager.current
    val trackIdForObserve = track?.id ?: -1L
    val trackBookmarks by remember(trackIdForObserve) {
        if (trackIdForObserve > 0L) viewModel.observeBookmarks(trackIdForObserve)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val allBookmarks by remember {
        viewModel.observeAllBookmarks()
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val tracksById = remember(allTracks) { allTracks.associateBy { it.id } }
    val progress by viewModel.playbackProgress.collectAsStateWithLifecycle()

    var selectedTab by remember(embeddedMode, trackIdForObserve > 0L) {
        mutableIntStateOf(if (embeddedMode) 1 else 0)
    }
    if (track == null && selectedTab == 0) {
        selectedTab = 1
    }
    var searchQuery by remember { mutableStateOf("") }
    var newMarkLabel by remember { mutableStateOf("") }
    var editingBookmark by remember { mutableStateOf<BookmarkEntity?>(null) }
    var editLabelText by remember { mutableStateOf("") }

    val activeMarks = if (selectedTab == 0 && track != null) trackBookmarks else allBookmarks
    val normalizedQuery = remember(searchQuery) { TextNormalizer.normalizeForSearch(searchQuery.trim()) }
    val filteredMarks = remember(activeMarks, normalizedQuery, selectedTab, tracksById, track) {
        if (normalizedQuery.isBlank()) {
            activeMarks
        } else {
            activeMarks.filter { bm ->
                val owner = if (track != null && bm.trackId == track.id) track else tracksById[bm.trackId]
                val hay = buildString {
                    append(bm.label)
                    append(' ')
                    append(TextNormalizer.formatDuration(bm.positionMs))
                    if (owner != null) {
                        append(' ')
                        append(owner.title)
                        append(' ')
                        append(owner.artist)
                        append(' ')
                        append(owner.album)
                    }
                }
                TextNormalizer.normalizeForSearch(hay).contains(normalizedQuery)
            }
        }
    }

    fun saveCurrentPositionMark() {
        val activeTrack = track ?: return
        if (activeTrack.id <= 0L) {
            viewModel.showMessage("Save or pick a library track before adding marks.")
            return
        }
        val finalLabel = newMarkLabel.trim().ifBlank { "Mark ${trackBookmarks.size + 1}" }
        viewModel.addBookmark(activeTrack.id, finalLabel, progress.positionMs)
        newMarkLabel = ""
        focusManager.clearFocus()
    }

    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val vPad = ext.config.density.rowVerticalPaddingDp.dp
    val artSize = if (isCompact) 44.dp else 48.dp
    val artGap = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val indentDp = hPad + artSize + artGap
    val dividerColor = ext.dividerColor

    Column(modifier = Modifier.fillMaxSize()) {
        if (!embeddedMode && track != null) {
            Surface(
                color = ext.elevatedSurface,
                elevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                    CadenceAdaptiveTopBar(
                        backgroundColor = Color.Transparent,
                        elevation = 0.dp,
                        navigationIcon = {
                            if (onClose != null) {
                                IconButton(
                                    onClick = {
                                        focusManager.clearFocus()
                                        onClose()
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("marks_close_btn")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Close Track Marks")
                                }
                            }
                        },
                        title = {
                            Column {
                                Text(
                                    text = "Track Marks",
                                    style = MaterialTheme.typography.h6,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${cleanUiTag(track.title)} • ${cleanUiTag(track.artist)}",
                                    style = MaterialTheme.typography.caption,
                                    color = ext.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { saveCurrentPositionMark() },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("marks_top_quick_add_btn")
                            ) {
                                Icon(
                                    imageVector = AppIcons.BookmarkAdd,
                                    contentDescription = "Mark Current Position",
                                    tint = MaterialTheme.colors.primary
                                )
                            }
                        }
                    )
                    CadenceStringTabStrip(
                        tabs = listOf(
                            "This Track (${trackBookmarks.size})",
                            "All Marks (${allBookmarks.size})"
                        ),
                        selectedIndex = selectedTab,
                        onSelectTab = { idx ->
                            selectedTab = idx
                            focusManager.clearFocus()
                        },
                        tabTags = listOf("marks_tab_current", "marks_tab_all"),
                        backgroundColor = Color.Transparent
                    )
                }
            }
        }

        // Inline search bar matching PlaylistTrackPicker
        CadenceInlineSearchBar(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = if (selectedTab == 0) {
                "Search marks on this track..."
            } else {
                "Search all marks, songs, or artists..."
            },
            resultCount = if (searchQuery.isNotBlank()) filteredMarks.size else null,
            inputTestTag = "marks_search_input"
        )

        if (embeddedMode && track != null && track.id > 0L) {
            CadenceStringTabStrip(
                tabs = listOf(
                    "Current Track (${trackBookmarks.size})",
                    "All Marks (${allBookmarks.size})"
                ),
                selectedIndex = selectedTab,
                onSelectTab = { idx ->
                    selectedTab = idx
                    focusManager.clearFocus()
                },
                tabTags = listOf("marks_tab_current", "marks_tab_all")
            )
        }

        // Flat inline quick-mark creation bar at current playback position
        if (track != null && track.id > 0L) {
            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = ext.primaryContainer
                    ) {
                        Text(
                            text = TextNormalizer.formatDuration(progress.positionMs),
                            style = MaterialTheme.typography.caption.tabular(),
                            fontWeight = FontWeight.SemiBold,
                            color = ext.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.width(CadenceSpacing.sm))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (newMarkLabel.isEmpty()) {
                            Text(
                                text = "Add mark label for \"${cleanUiTag(track.title)}\"",
                                style = MaterialTheme.typography.body2,
                                color = ext.subtleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = newMarkLabel,
                            onValueChange = { newMarkLabel = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.body2.copy(color = MaterialTheme.colors.onSurface),
                            cursorBrush = SolidColor(MaterialTheme.colors.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { saveCurrentPositionMark() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("marks_new_label_input")
                        )
                    }
                    Spacer(Modifier.width(CadenceSpacing.xs))
                    TextButton(
                        onClick = { saveCurrentPositionMark() },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("marks_add_btn")
                    ) {
                        SingleLineButtonLabel("MARK")
                    }
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
        }

        // Track-picker-style summary strip
        Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedTab == 0) {
                        "${filteredMarks.size} mark(s) on this track"
                    } else {
                        "${filteredMarks.size} saved mark(s) across library"
                    },
                    style = MaterialTheme.typography.caption.tabular(),
                    color = ext.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(CadenceSpacing.sm))
                Text(
                    text = "Tap mark to jump",
                    style = MaterialTheme.typography.overline,
                    color = MaterialTheme.colors.primary,
                    maxLines = 1
                )
            }
        }
        Divider(color = ext.dividerColor, thickness = 0.6.dp)

        // Full-width TrackListItem-style list
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (filteredMarks.isEmpty()) {
                EmptyStateView(
                    title = if (searchQuery.isNotBlank()) "No Matching Marks" else "No Saved Marks",
                    subtitle = if (searchQuery.isNotBlank()) {
                        "No marks match \"$searchQuery\"."
                    } else {
                        "Tap MARK above or hold the player mark icon to save a timestamp."
                    },
                    icon = if (searchQuery.isNotBlank()) Icons.Default.Search else AppIcons.BookmarkBorder
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = CadenceSpacing.xl)
                ) {
                    itemsIndexed(
                        items = filteredMarks,
                        key = { _, bm -> "${selectedTab}_${bm.id}" }
                    ) { index, bm ->
                        val isCurrentTrack = track != null && bm.trackId == track.id
                        val ownerTrack = if (isCurrentTrack) track else tracksById[bm.trackId]
                        val rowBg = if (selectedTab == 1 && isCurrentTrack) {
                            ext.primaryContainer.copy(alpha = 0.20f)
                        } else {
                            MaterialTheme.colors.surface
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clipToBounds()
                                .background(rowBg)
                                .clickable {
                                    focusManager.clearFocus()
                                    if (isCurrentTrack) {
                                        onSeekCurrentTrack(bm.positionMs)
                                    } else if (ownerTrack != null) {
                                        onPlayTrackAtPosition(ownerTrack, bm.positionMs)
                                    } else {
                                        viewModel.showMessage("Original track is no longer in library.")
                                    }
                                }
                                .drawBehind {
                                    if (index < filteredMarks.lastIndex) {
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
                                .padding(start = hPad, end = CadenceSpacing.xs, top = vPad, bottom = vPad)
                                .testTag("mark_row_${bm.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrackArtwork(
                                artworkUri = ownerTrack?.artworkUri,
                                contentUri = ownerTrack?.contentUri,
                                contentDescription = bm.label,
                                placeholderKind = ArtworkKind.TRACK,
                                modifier = Modifier.size(artSize)
                            )
                            Spacer(Modifier.width(artGap))
                            Column(modifier = Modifier.weight(1f).widthIn(min = 0.dp)) {
                                Text(
                                    text = bm.label,
                                    style = MaterialTheme.typography.subtitle1,
                                    fontWeight = if (selectedTab == 1 && isCurrentTrack) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selectedTab == 1 && isCurrentTrack) {
                                        MaterialTheme.colors.primary
                                    } else {
                                        MaterialTheme.colors.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(3.dp))
                                val subText = if (ownerTrack != null) {
                                    "${cleanUiTag(ownerTrack.title)} • ${cleanUiTag(ownerTrack.artist)}"
                                } else {
                                    "Saved track mark"
                                }
                                Text(
                                    text = subText,
                                    style = MaterialTheme.typography.body2,
                                    color = ext.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(CadenceSpacing.sm))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (isCurrentTrack) ext.primaryContainer else ext.tonalSurface,
                                border = BorderStroke(0.5.dp, ext.subtleBorder)
                            ) {
                                Text(
                                    text = TextNormalizer.formatDuration(bm.positionMs),
                                    style = MaterialTheme.typography.overline.tabular(),
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isCurrentTrack) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    editingBookmark = bm
                                    editLabelText = bm.label
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Rename mark",
                                    tint = ext.subtleText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { viewModel.deleteBookmark(bm.id) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete mark",
                                    tint = ext.subtleText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val pendingEdit = editingBookmark
    if (pendingEdit != null) {
        AlertDialog(
            onDismissRequest = { editingBookmark = null },
            title = { Text("Rename Mark", style = MaterialTheme.typography.h6) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Position: ${TextNormalizer.formatDuration(pendingEdit.positionMs)}",
                        style = MaterialTheme.typography.caption.tabular(),
                        color = ext.subtleText
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editLabelText,
                        onValueChange = { editLabelText = it },
                        label = { Text("Mark Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { editingBookmark = null }) {
                    SingleLineButtonLabel("CANCEL")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.renameBookmark(pendingEdit.id, editLabelText)
                        editingBookmark = null
                    },
                    enabled = editLabelText.isNotBlank()
                ) {
                    SingleLineButtonLabel("SAVE")
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QueueScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onAddTracksToPlaylist: (List<Long>) -> Unit,
    onOpenTagEditor: (List<Long>) -> Unit,
    onTrackMore: (TrackEntity) -> Unit,
    onOpenTrimmer: (Long, String) -> Unit = { _, _ -> },
    onOpenMerger: (Long, String) -> Unit = { _, _ -> },
    onOpenArtist: ((String) -> Unit)? = null,
    onOpenAlbum: ((String, String) -> Unit)? = null,
    onRenameTrack: (TrackEntity) -> Unit = {},
    onDeleteTrack: (TrackEntity) -> Unit = {}
) {
    val queue by viewModel.queueItems.collectAsStateWithLifecycle()
    val history by viewModel.queueHistory.collectAsStateWithLifecycle()
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val trackById = remember(allTracks) { allTracks.associateBy { it.id } }
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showQueueToolsMenu by remember { mutableStateOf(false) }
    var playlistName by remember { mutableStateOf("Saved Queue") }
    var selectedQueueIndices by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var showQueueSearch by remember { mutableStateOf(false) }
    var queueSearchQuery by remember { mutableStateOf("") }
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val scope = rememberCoroutineScope()
    val queueListState = rememberLazyListState()
    val historyListState = rememberLazyListState()
    val remainingDurationMs = remember(queue, playback.currentMediaIndex) {
        val start = playback.currentMediaIndex.coerceAtLeast(0)
        if (start in queue.indices) {
            queue.subList(start, queue.size).sumOf { it.durationMs }
        } else {
            queue.sumOf { it.durationMs }
        }
    }
    val duplicateQueueCount = remember(queue) {
        (queue.size - queue.distinctBy { it.trackId }.size).coerceAtLeast(0)
    }
    val canDragReorder = queueSearchQuery.isBlank() && queue.size > 1
    var orderedQueueRows by remember { mutableStateOf(buildIndexedQueueRows(queue)) }
    var dragStartIdx by remember { mutableIntStateOf(-1) }
    var dragCurrentIdx by remember { mutableIntStateOf(-1) }
    var pendingCommitTrackIds by remember { mutableStateOf<List<Long>?>(null) }
    val indexedSourceQueue = remember(queue) { buildIndexedQueueRows(queue) }
    val queueReorderState = rememberDragReorderListState(
        listState = queueListState,
        itemKeys = { orderedQueueRows.map { it.uid } },
        onMove = { from, to ->
            if (from in orderedQueueRows.indices && to in orderedQueueRows.indices && from != to) {
                if (dragStartIdx < 0) dragStartIdx = from
                dragCurrentIdx = to
                val mutable = orderedQueueRows.toMutableList()
                val moved = mutable.removeAt(from)
                mutable.add(to, moved)
                orderedQueueRows = mutable
            }
        },
        onDragEnd = {
            val start = dragStartIdx
            val end = dragCurrentIdx
            dragStartIdx = -1
            dragCurrentIdx = -1
            if (start >= 0 && end >= 0 && start != end) {
                if (selectedQueueIndices.isNotEmpty()) {
                    selectedQueueIndices = selectedQueueIndices.map { sel ->
                        when {
                            sel == start -> end
                            start < end && sel in (start + 1)..end -> sel - 1
                            start > end && sel in end until start -> sel + 1
                            else -> sel
                        }
                    }.toSet()
                }
                pendingCommitTrackIds = orderedQueueRows.map { it.item.trackId }
                viewModel.container.playerConnection.moveQueueItem(start, end)
            }
        }
    )
    LaunchedEffect(pendingCommitTrackIds) {
        if (pendingCommitTrackIds != null) {
            delay(1000L)
            pendingCommitTrackIds = null
        }
    }
    LaunchedEffect(queue, queueReorderState.draggingKey) {
        if (queueReorderState.draggingKey == null) {
            val expectedIds = pendingCommitTrackIds
            if (expectedIds == null || queue.map { it.trackId } == expectedIds) {
                pendingCommitTrackIds = null
                orderedQueueRows = buildIndexedQueueRows(queue)
            }
        }
    }

    val displayedQueueEntries = remember(orderedQueueRows, indexedSourceQueue, queueSearchQuery, canDragReorder) {
        val q = queueSearchQuery.trim()
        if (q.isBlank()) {
            val base = if (canDragReorder) orderedQueueRows else indexedSourceQueue
            base.mapIndexed { idx, row -> idx to row }
        } else {
            indexedSourceQueue.mapIndexed { idx, row -> idx to row }.filter { (_, row) ->
                val item = row.item
                item.title.contains(q, ignoreCase = true) ||
                    item.artist.contains(q, ignoreCase = true) ||
                    item.album.contains(q, ignoreCase = true)
            }
        }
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

    BackHandler(enabled = selectedQueueIndices.isNotEmpty()) {
        selectedQueueIndices = emptySet()
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Queue as Playlist", style = MaterialTheme.typography.h6) },
            text = {
                OutlinedTextField(
                    value = playlistName,
                    onValueChange = { playlistName = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveQueueAsPlaylist(playlistName)
                        showSaveDialog = false
                    },
                    elevation = cadenceButtonElevation()
                ) { SingleLineButtonLabel("SAVE") }
            },
            dismissButton = { TextButton(onClick = { showSaveDialog = false }) { SingleLineButtonLabel("CANCEL") } }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Active Queue?", style = MaterialTheme.typography.h6) },
            text = { Text("Stop playback and remove all ${queue.size} track(s) from the current queue?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.safeClearQueue()
                        selectedQueueIndices = emptySet()
                        showClearConfirm = false
                    },
                    elevation = cadenceButtonElevation()
                ) { SingleLineButtonLabel("CLEAR") }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { SingleLineButtonLabel("CANCEL") } }
        )
    }

    val queueBatchTools = LocalBatchActionTools.current
    val chosenQueueTracks = remember(selectedQueueIndices, queue, trackById) {
        selectedQueueIndices.sorted().mapNotNull { idx ->
            val q = queue.getOrNull(idx) ?: return@mapNotNull null
            trackById[q.trackId]
        }
    }
    val queueBatchConfig = if (selectedQueueIndices.isEmpty() || selectedTab != 0) null else BatchActionBarOverlayConfig(
            key = "queue_screen",
            selectedCount = selectedQueueIndices.size,
            onCancel = { selectedQueueIndices = emptySet() },
            onSelectAll = { selectedQueueIndices = queue.indices.toSet() },
            onInvertSelection = {
                selectedQueueIndices = queue.indices.filter { it !in selectedQueueIndices }.toSet()
            },
            onPlayNext = {
                if (chosenQueueTracks.isNotEmpty()) {
                    viewModel.container.playerConnection.addPlayNext(chosenQueueTracks)
                    viewModel.showMessage("Queued ${chosenQueueTracks.size} track(s) next.")
                }
                selectedQueueIndices = emptySet()
            },
            onAddToQueue = {
                if (chosenQueueTracks.isNotEmpty()) {
                    viewModel.container.playerConnection.addToEnd(chosenQueueTracks)
                }
                selectedQueueIndices = emptySet()
            },
            onAddToPlaylist = {
                val ids = chosenQueueTracks.map { it.id }.distinct()
                if (ids.isNotEmpty()) onAddTracksToPlaylist(ids)
                selectedQueueIndices = emptySet()
            },
            onToggleFavorite = queueBatchTools?.let { tools ->
                {
                    if (chosenQueueTracks.isNotEmpty()) tools.onToggleFavoriteBatch(chosenQueueTracks)
                    selectedQueueIndices = emptySet()
                }
            },
            onBatchTagEdit = {
                val ids = chosenQueueTracks.map { it.id }.distinct()
                if (ids.isNotEmpty()) onOpenTagEditor(ids)
                selectedQueueIndices = emptySet()
            },
            onTrimSelected = if (queueBatchTools != null && chosenQueueTracks.size == 1) {
                {
                    val id = chosenQueueTracks.first().id
                    selectedQueueIndices = emptySet()
                    queueBatchTools.onOpenTrimmer(id)
                }
            } else null,
            onMergeSelected = if (queueBatchTools != null && chosenQueueTracks.size >= 2) {
                {
                    val ids = chosenQueueTracks.map { it.id }.distinct()
                    selectedQueueIndices = emptySet()
                    queueBatchTools.onOpenMerger(ids)
                }
            } else null,
            onExportM3u = queueBatchTools?.let { tools ->
                {
                    if (chosenQueueTracks.isNotEmpty()) tools.onExportM3u8("cadence_queue.m3u8", chosenQueueTracks)
                    selectedQueueIndices = emptySet()
                }
            },
            onShareTracklistText = queueBatchTools?.let { tools ->
                {
                    if (chosenQueueTracks.isNotEmpty()) tools.onShareTracklistText(chosenQueueTracks)
                    selectedQueueIndices = emptySet()
                }
            },
            onShare = {
                if (chosenQueueTracks.isNotEmpty()) viewModel.shareTracks(chosenQueueTracks)
                selectedQueueIndices = emptySet()
            },
            onRemove = {
                selectedQueueIndices.sortedDescending().forEach { idx ->
                    viewModel.safeRemoveQueueItem(idx)
                }
                selectedQueueIndices = emptySet()
            },
            removeLabel = "Remove from Queue",
            showSelectAll = true
        )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .cadenceHorizontalTabSwipe(
                enabled = gesturePrefs.swipeLibraryTabs && selectedQueueIndices.isEmpty(),
                canSwipe = { queueReorderState.draggingKey == null },
                hapticEnabled = gesturePrefs.hapticFeedback,
                onSwipeNext = { if (selectedTab == 0) selectedTab = 1 },
                onSwipePrevious = { if (selectedTab == 1) selectedTab = 0 }
            )
            .testTag("queue_screen")
    ) {
        if (queueBatchConfig != null) {
            CollectionBatchActionBar(queueBatchConfig)
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
        } else {
            CadenceAdaptiveTopBar(
                elevation = 0.dp,
                modifier = Modifier.cadenceDoubleTapHeaderToTop(
                    enabled = gesturePrefs.doubleTapHeaderScrollTop,
                    hapticEnabled = gesturePrefs.hapticFeedback
                ) {
                    scope.launch {
                        if (selectedTab == 0 && queue.isNotEmpty()) {
                            queueListState.scrollToItem(playback.currentMediaIndex.coerceIn(0, queue.lastIndex))
                        } else if (selectedTab == 1 && history.isNotEmpty()) {
                            historyListState.scrollToItem(0)
                        }
                    }
                },
                title = { Text("Queue (${queue.size})", style = MaterialTheme.typography.h6.tabular(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (selectedTab == 0 && queue.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                showQueueSearch = !showQueueSearch
                                if (!showQueueSearch) queueSearchQuery = ""
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = "Filter Queue",
                                tint = if (showQueueSearch) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface
                            )
                        }
                    }
                    if (selectedTab == 0 && queue.isNotEmpty() && playback.currentMediaIndex in queue.indices) {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    queueListState.scrollToItem(playback.currentMediaIndex)
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(AppIcons.MyLocation, contentDescription = "Locate Current Track")
                        }
                    }
                    IconButton(
                        onClick = { viewModel.applyMagicDjFlowToQueue() },
                        enabled = queue.size > 2,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("queue_magic_dj_btn")
                    ) {
                        Icon(AppIcons.AutoAwesome, contentDescription = "Magic DJ Flow")
                    }
                    IconButton(
                        onClick = {
                            viewModel.container.playerConnection.shuffleUpcoming()
                            viewModel.showMessage("Shuffled upcoming tracks.")
                        },
                        enabled = queue.size > 1,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(AppIcons.Shuffle, contentDescription = "Shuffle Up Next")
                    }
                    IconButton(
                        onClick = { showSaveDialog = true },
                        enabled = queue.isNotEmpty(),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(AppIcons.PlaylistAdd, contentDescription = "Save Queue as Playlist")
                    }
                    Box {
                        IconButton(
                            onClick = { showQueueToolsMenu = true },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Queue tools")
                        }
                        DropdownMenu(expanded = showQueueToolsMenu, onDismissRequest = { showQueueToolsMenu = false }) {
                            DropdownMenuItem(
                                enabled = queue.size > 2,
                                onClick = {
                                    showQueueToolsMenu = false
                                    viewModel.applyMagicDjFlowToQueue()
                                }
                            ) { Text("Magic DJ Flow (Smart Mix Order)") }
                            DropdownMenuItem(
                                enabled = queue.size > 1,
                                onClick = {
                                    showQueueToolsMenu = false
                                    viewModel.container.playerConnection.shuffleUpcoming()
                                    viewModel.showMessage("Shuffled Up Next.")
                                }
                            ) { Text("Shuffle Up Next") }
                            DropdownMenuItem(
                                enabled = queue.size > 1,
                                onClick = {
                                    showQueueToolsMenu = false
                                    viewModel.container.playerConnection.reverseQueue()
                                    viewModel.showMessage("Reversed queue order.")
                                }
                            ) { Text("Reverse Queue Order") }
                            DropdownMenuItem(
                                enabled = queue.size > 1,
                                onClick = {
                                    showQueueToolsMenu = false
                                    val removed = viewModel.container.playerConnection.deduplicateQueue()
                                    viewModel.showMessage(if (removed > 0) "Removed $removed duplicate(s)." else "No duplicates in queue.")
                                }
                            ) { Text("Remove Queue Duplicates") }
                            DropdownMenuItem(
                                enabled = queue.size > 1,
                                onClick = {
                                    showQueueToolsMenu = false
                                    viewModel.container.playerConnection.sortQueue(SortField.TITLE, true)
                                    viewModel.showMessage("Sorted queue by Title.")
                                }
                            ) { Text("Sort Queue by Title") }
                            DropdownMenuItem(
                                enabled = queue.size > 1,
                                onClick = {
                                    showQueueToolsMenu = false
                                    viewModel.container.playerConnection.sortQueue(SortField.ARTIST, true)
                                    viewModel.showMessage("Sorted queue by Artist.")
                                }
                            ) { Text("Sort Queue by Artist") }
                            DropdownMenuItem(
                                enabled = queue.size > 1,
                                onClick = {
                                    showQueueToolsMenu = false
                                    viewModel.container.playerConnection.sortQueue(SortField.DURATION, true)
                                    viewModel.showMessage("Sorted queue by Duration.")
                                }
                            ) { Text("Sort Queue by Duration") }
                            DropdownMenuItem(onClick = {
                                showQueueToolsMenu = false
                                m3uImportLauncher.launch(arrayOf("audio/x-mpegurl", "audio/mpegurl", "application/vnd.apple.mpegurl", "*/*"))
                            }) { Text("Import .M3U / .M3U8 Playlist") }
                            if (queue.size > 1) {
                                DropdownMenuItem(onClick = {
                                    showQueueToolsMenu = false
                                    if (viewModel.safeClearUpNext()) {
                                        viewModel.showMessage("Cleared upcoming tracks.")
                                    }
                                }) { Text("Clear Up Next (Keep Playing)") }
                            }
                            if (queue.isNotEmpty()) {
                                DropdownMenuItem(onClick = {
                                    showQueueToolsMenu = false
                                    showClearConfirm = true
                                }) { Text("Clear Active Queue", color = MaterialTheme.colors.error) }
                            }
                        }
                    }
                }
            )
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
        }

        val queueHintPad = if (LocalIsCompactWidth.current) CadenceSpacing.md else CadenceSpacing.lg
        if (duplicateQueueCount > 0 && !settings.hasDismissedQueueDupHint) {
            CadenceContextualHintBanner(
                title = "$duplicateQueueCount Duplicate Track(s) in Queue",
                message = "Remove repeated entries from Up Next without interrupting current playback.",
                icon = AppIcons.ContentCopy,
                actionLabel = "CLEAN QUEUE",
                onAction = {
                    val removed = viewModel.container.playerConnection.deduplicateQueue()
                    viewModel.showMessage(if (removed > 0) "Removed $removed duplicate(s)." else "No duplicates in queue.")
                },
                onDismiss = {
                    viewModel.updateSettings { it.copy(hasDismissedQueueDupHint = true) }
                },
                horizontalPadding = queueHintPad,
                bannerTag = "queue_dup_hint_banner",
                actionTag = "queue_dup_hint_action_btn",
                dismissTag = "queue_dup_hint_dismiss_btn"
            )
        }

        val instantTabAnim = ext.config.reducedMotion || ext.isLiteSpeed
        val queueTab0Color by animateColorAsState(
            targetValue = if (selectedTab == 0) MaterialTheme.colors.primary else ext.subtleText,
            animationSpec = if (instantTabAnim) snap() else tween(140),
            label = "q_tab0"
        )
        val queueTab1Color by animateColorAsState(
            targetValue = if (selectedTab == 1) MaterialTheme.colors.primary else ext.subtleText,
            animationSpec = if (instantTabAnim) snap() else tween(140),
            label = "q_tab1"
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
                onClick = { selectedTab = 0 },
                text = {
                    val durTxt = if (remainingDurationMs > 0L) " • ${TextNormalizer.formatDuration(remainingDurationMs)}" else ""
                    SingleLineButtonLabel("Up Next (${queue.size}$durTxt)", color = queueTab0Color)
                }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1; selectedQueueIndices = emptySet() },
                text = { SingleLineButtonLabel("History (${history.size})", color = queueTab1Color) }
            )
        }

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
            label = "queue_tab_content",
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { activeQueueTab ->
        Column(modifier = Modifier.fillMaxSize()) {
        if (activeQueueTab == 0) {
            if (showQueueSearch && queue.isNotEmpty()) {
                CadenceInlineSearchBar(
                    query = queueSearchQuery,
                    onQueryChange = { queueSearchQuery = it },
                    placeholder = "Filter tracks in queue...",
                    resultCount = displayedQueueEntries.size
                )
            }
            if (duplicateQueueCount > 0) {
                Surface(
                    color = ext.primaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = CadenceSpacing.md, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$duplicateQueueCount duplicate track(s) in queue",
                            style = MaterialTheme.typography.caption,
                            color = ext.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                val removed = viewModel.container.playerConnection.deduplicateQueue()
                                viewModel.showMessage("Removed $removed duplicate(s) from queue.")
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            SingleLineButtonLabel("DEDUPLICATE", color = MaterialTheme.colors.primary)
                        }
                    }
                }
            }
            if (queue.isEmpty()) {
                EmptyStateView("Queue Is Empty", "Play songs or albums to build an active queue.")
            } else if (displayedQueueEntries.isEmpty()) {
                EmptyStateView("No Queue Matches", "Clear the queue filter to view all ${queue.size} queued tracks.")
            } else {
                val nextTarget = (playback.currentMediaIndex + 1).coerceIn(0, (queue.size - 1).coerceAtLeast(0))
                LazyColumn(state = queueListState, modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(displayedQueueEntries, key = { _, pair -> pair.second.uid }, contentType = { _, _ -> "track" }) { rowPos, (idx, row) ->
                        val item = row.item
                        val itemKey = row.uid
                        val isCurrent = idx == playback.currentMediaIndex
                        val isSelected = idx in selectedQueueIndices
                        val selectionMode = selectedQueueIndices.isNotEmpty()
                        var itemMenuOpen by remember { mutableStateOf(false) }
                        val resolvedTrack = trackById[item.trackId]
                        val rowTrack = remember(resolvedTrack, item) {
                            resolvedTrack ?: TrackEntity(
                                id = item.trackId,
                                contentUri = item.contentUri,
                                title = item.title,
                                artist = item.artist,
                                album = item.album,
                                durationMs = item.durationMs,
                                artworkUri = item.artworkUri
                            )
                        }
                        val swipeRightQueue = remember(idx, nextTarget, item.title, ext.onPrimaryContainer, ext.primaryContainer) {
                            if (idx != nextTarget) {
                                RowSwipeAction(
                                    label = "Play Next",
                                    icon = AppIcons.PlaylistPlay,
                                    tintColor = ext.onPrimaryContainer,
                                    backgroundColor = ext.primaryContainer,
                                    onTrigger = {
                                        viewModel.container.playerConnection.moveQueueItem(idx, nextTarget)
                                        viewModel.showMessage("Moved \"${item.title}\" to Play Next.")
                                    }
                                )
                            } else null
                        }
                        val onErrorColor = MaterialTheme.colors.onError
                        val errorColor = MaterialTheme.colors.error
                        val swipeLeftQueue = remember(idx, item.title, onErrorColor, errorColor) {
                            RowSwipeAction(
                                label = "Remove",
                                icon = Icons.Default.Delete,
                                tintColor = onErrorColor,
                                backgroundColor = errorColor,
                                onTrigger = {
                                    if (viewModel.safeRemoveQueueItem(idx)) {
                                        viewModel.showMessage("Removed \"${item.title}\" from queue.")
                                    }
                                }
                            )
                        }
                        val queueMenu: @Composable () -> Unit = {
                            DropdownMenu(expanded = itemMenuOpen, onDismissRequest = { itemMenuOpen = false }) {
                                val queueActionTrack = resolvedTrack
                                    ?: playback.currentTrack?.takeIf { it.id == item.trackId }
                                DropdownMenuItem(onClick = {
                                    itemMenuOpen = false
                                    viewModel.container.playerConnection.playTrackFromQueueIndex(idx)
                                }) { Text("Play Now") }
                                if (idx > 0) {
                                    DropdownMenuItem(onClick = {
                                        itemMenuOpen = false
                                        viewModel.container.playerConnection.moveQueueItem(idx, 0)
                                    }) { Text("Move to Top") }
                                }
                                if (idx != nextTarget) {
                                    DropdownMenuItem(onClick = {
                                        itemMenuOpen = false
                                        viewModel.container.playerConnection.moveQueueItem(idx, nextTarget)
                                    }) { Text("Move to Play Next") }
                                }
                                DropdownMenuItem(onClick = {
                                    itemMenuOpen = false
                                    onAddTracksToPlaylist(listOf(item.trackId))
                                }) { Text("Add to Playlist") }
                                DropdownMenuItem(onClick = {
                                    itemMenuOpen = false
                                    onOpenTagEditor(listOf(item.trackId))
                                }) { Text("Edit Tags") }
                                DropdownMenuItem(onClick = {
                                    itemMenuOpen = false
                                    onOpenTrimmer(item.trackId, item.contentUri)
                                }) { Text("Trim Audio") }
                                DropdownMenuItem(onClick = {
                                    itemMenuOpen = false
                                    onOpenMerger(item.trackId, item.contentUri)
                                }) { Text("Merge Audio") }
                                if (queueActionTrack != null) {
                                    DropdownMenuItem(onClick = {
                                        itemMenuOpen = false
                                        onTrackMore(queueActionTrack)
                                    }) { Text("More Track Actions...") }
                                }
                                val fileActionTrack = queueActionTrack ?: if (item.contentUri.isNotBlank()) rowTrack else null
                                if (fileActionTrack != null && !WhiteNoiseEngine.isWhiteNoiseTrack(fileActionTrack)) {
                                    DropdownMenuItem(
                                        onClick = {
                                            itemMenuOpen = false
                                            onRenameTrack(fileActionTrack)
                                        },
                                        modifier = Modifier.testTag("queue_menu_rename_${rowPos}")
                                    ) { Text("Rename Audio File") }
                                    DropdownMenuItem(
                                        onClick = {
                                            itemMenuOpen = false
                                            onDeleteTrack(fileActionTrack)
                                        },
                                        modifier = Modifier.testTag("queue_menu_delete_${rowPos}")
                                    ) { Text("Delete File from Device", color = MaterialTheme.colors.error) }
                                }
                                DropdownMenuItem(onClick = {
                                    itemMenuOpen = false
                                    viewModel.safeRemoveQueueItem(idx)
                                }) { Text("Remove from Queue", color = MaterialTheme.colors.error) }
                            }
                        }

                        TrackListItem(
                            track = rowTrack,
                            isPlayingCurrent = isCurrent,
                            isSelected = isSelected,
                            selectionMode = selectionMode,
                            leadingReorderHandle = if (canDragReorder) {
                                {
                                    DragReorderHandle(
                                        reorderState = queueReorderState,
                                        itemKey = itemKey,
                                        contentDescription = "Drag to reorder ${item.title}",
                                        modifier = Modifier.testTag("queue_drag_handle_${rowPos}")
                                    )
                                }
                            } else null,
                            swipeEnabledOverride = if (canDragReorder) false else (gesturePrefs.quickSwipeQueueActions && !selectionMode),
                            swipeRightActionOverride = swipeRightQueue,
                            swipeLeftActionOverride = swipeLeftQueue,
                            onClick = {
                                if (selectionMode) {
                                    selectedQueueIndices = if (isSelected) selectedQueueIndices - idx else selectedQueueIndices + idx
                                } else {
                                    viewModel.container.playerConnection.playTrackFromQueueIndex(idx)
                                }
                            },
                            onLongClick = {
                                selectedQueueIndices = if (isSelected) selectedQueueIndices - idx else selectedQueueIndices + idx
                            },
                            onMoreClick = { itemMenuOpen = true },
                            moreMenuContent = queueMenu,
                            moreTestTag = "queue_more_${rowPos}",
                            moreContentDescription = "Queue item actions",
                            modifier = if (canDragReorder) Modifier.dragReorderItem(queueReorderState, itemKey) else Modifier
                        )
                    }
                }
            }
        } else {
            if (history.isEmpty()) {
                EmptyStateView("No Queue History", "Tracks played during this or past sessions appear here.")
            } else {
                LazyColumn(state = historyListState, modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(history, key = { idx, t -> "qh_${idx}_${t.id}" }, contentType = { _, _ -> "track" }) { idx, track ->
                        TrackListItem(
                            track = track,
                            isPlayingCurrent = playback.currentTrack?.id == track.id,
                            onClick = { viewModel.container.playerConnection.playTracks(history, idx) },
                            onLongClick = { onTrackMore(track) },
                            onMoreClick = { onTrackMore(track) },
                            onToggleFavorite = { viewModel.toggleFavorite(track) },
                            onSwipePlayNext = {
                                viewModel.container.playerConnection.addPlayNext(listOf(track))
                                viewModel.showMessage("Queued \"${track.title}\" next.")
                            },
                            onSwipeAddToQueue = {
                                viewModel.container.playerConnection.addToEnd(listOf(track))
                                viewModel.showMessage("Added \"${track.title}\" to queue.")
                            }
                        )
                    }
                }
            }
        }
        }
        }
    }
}

internal data class OutputAudioDeviceUi(
    val id: Int,
    val name: String,
    val shortLabel: String,
    val typeLabel: String,
    val isBluetooth: Boolean,
    val priority: Int,
    val sampleRateLabel: String,
    val icon: ImageVector
)

private data class DeviceTypeMeta(
    val label: String,
    val priority: Int,
    val isBluetooth: Boolean,
    val icon: ImageVector
)

private fun queryOutputAudioDevices(audioManager: AudioManager?): List<OutputAudioDeviceUi> {
    if (audioManager == null) return emptyList()
    val rawDevices = runCatching {
        audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
    }.getOrDefault(emptyList())

    return rawDevices
        .filter { dev ->
            dev.type != AudioDeviceInfo.TYPE_TELEPHONY &&
                dev.type != AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
        }
        .map { dev ->
            val product = dev.productName?.toString()?.trim().orEmpty()
            val meta = when (dev.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> DeviceTypeMeta("Bluetooth Audio (A2DP)", 100, true, AppIcons.Bluetooth)
                AudioDeviceInfo.TYPE_BLE_HEADSET -> DeviceTypeMeta("Bluetooth LE Headset", 102, true, AppIcons.Bluetooth)
                AudioDeviceInfo.TYPE_BLE_SPEAKER -> DeviceTypeMeta("Bluetooth LE Speaker", 101, true, AppIcons.Bluetooth)
                AudioDeviceInfo.TYPE_BLE_BROADCAST -> DeviceTypeMeta("Bluetooth LE Broadcast", 98, true, AppIcons.Bluetooth)
                AudioDeviceInfo.TYPE_HEARING_AID -> DeviceTypeMeta("Bluetooth Hearing Aid", 99, true, AppIcons.Hearing)
                AudioDeviceInfo.TYPE_USB_HEADSET -> DeviceTypeMeta("USB Audio Headset", 90, false, AppIcons.Usb)
                AudioDeviceInfo.TYPE_USB_DEVICE -> DeviceTypeMeta("USB DAC / Audio Device", 88, false, AppIcons.Usb)
                AudioDeviceInfo.TYPE_WIRED_HEADSET -> DeviceTypeMeta("Wired Headset", 85, false, AppIcons.Headphones)
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> DeviceTypeMeta("Wired Headphones", 84, false, AppIcons.Headphones)
                AudioDeviceInfo.TYPE_HDMI, AudioDeviceInfo.TYPE_HDMI_ARC -> DeviceTypeMeta("HDMI Output", 70, false, AppIcons.Speaker)
                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> DeviceTypeMeta("Phone Speaker", 20, false, AppIcons.Speaker)
                else -> DeviceTypeMeta("Audio Output", 10, false, AppIcons.Speaker)
            }
            val displayName = when {
                product.isNotBlank() && !product.equals(Build.MODEL, ignoreCase = true) -> product
                dev.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Phone Speaker"
                else -> meta.label
            }
            val shortLabel = when {
                meta.isBluetooth -> displayName.take(16)
                dev.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Speaker"
                else -> displayName.take(16)
            }
            val maxRate = dev.sampleRates.maxOrNull() ?: 0
            val rateLabel = if (maxRate > 0) "${maxRate / 1000} kHz" else "Auto"
            OutputAudioDeviceUi(
                id = dev.id,
                name = displayName,
                shortLabel = shortLabel,
                typeLabel = meta.label,
                isBluetooth = meta.isBluetooth,
                priority = meta.priority,
                sampleRateLabel = rateLabel,
                icon = meta.icon
            )
        }
        .distinctBy { "${it.typeLabel}_${it.name}" }
        .sortedByDescending { it.priority }
}

private fun resolvePrimaryOutputDevice(devices: List<OutputAudioDeviceUi>): OutputAudioDeviceUi? {
    return devices.maxByOrNull { it.priority }
}

@Composable
private fun AudioOutputDeviceManagerDialog(
    audioManager: AudioManager?,
    devices: List<OutputAudioDeviceUi>,
    activeDevice: OutputAudioDeviceUi?,
    accentColor: Color,
    onRefreshDevices: () -> Unit,
    onMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalCadenceTheme.current
    val maxVol = remember(audioManager) {
        (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
    }
    var mediaVol by remember(audioManager) {
        mutableIntStateOf(audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 8)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = activeDevice?.icon ?: AppIcons.Bluetooth,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Audio Output & Bluetooth",
                    style = MaterialTheme.typography.h6,
                    modifier = Modifier.weight(1f)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("audio_device_manager_dialog"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = ext.tonalSurface,
                    elevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "ACTIVE AUDIO ROUTE",
                            style = MaterialTheme.typography.overline,
                            color = accentColor
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = activeDevice?.name ?: "Default Device Audio",
                            style = MaterialTheme.typography.subtitle1,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = activeDevice?.let { "${it.typeLabel} • ${it.sampleRateLabel}" }
                                ?: "System default output route",
                            style = MaterialTheme.typography.caption,
                            color = ext.subtleText
                        )
                    }
                }

                // Live Media Volume Control
                val volGesturePrefs = LocalGesturePrefs.current
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .cadenceSliderDoubleTapReset(
                            enabled = volGesturePrefs.doubleTapSliderReset,
                            hapticEnabled = volGesturePrefs.hapticFeedback
                        ) {
                            val resetVol = ((maxVol * 7) / 10).coerceIn(1, maxVol)
                            mediaVol = resetVol
                            audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, resetVol, 0)
                        }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                AppIcons.VolumeUp,
                                contentDescription = null,
                                tint = ext.subtleText,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Media Volume", style = MaterialTheme.typography.subtitle2)
                        }
                        Text(
                            text = "${((mediaVol * 100f) / maxVol).toInt()}%",
                            style = MaterialTheme.typography.caption.tabular(),
                            color = accentColor
                        )
                    }
                    Slider(
                        value = mediaVol.toFloat(),
                        onValueChange = { v ->
                            val next = v.toInt().coerceIn(0, maxVol)
                            mediaVol = next
                            audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0)
                        },
                        valueRange = 0f..maxVol.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = accentColor,
                            activeTrackColor = accentColor,
                            inactiveTrackColor = ext.dividerColor
                        )
                    )
                }

                Divider(color = ext.dividerColor)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "CONNECTED OUTPUTS (${devices.size})",
                        style = MaterialTheme.typography.overline,
                        color = MaterialTheme.colors.primary
                    )
                    TextButton(
                        onClick = onRefreshDevices,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        SingleLineButtonLabel("REFRESH", style = MaterialTheme.typography.overline)
                    }
                }

                if (devices.isEmpty()) {
                    Text(
                        "No external output devices detected.",
                        style = MaterialTheme.typography.body2,
                        color = ext.subtleText
                    )
                } else {
                    devices.forEach { dev ->
                        val isActive = dev.id == activeDevice?.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .background(if (isActive) ext.primaryContainer.copy(alpha = 0.45f) else Color.Transparent)
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = dev.icon,
                                contentDescription = null,
                                tint = if (isActive) accentColor else ext.subtleText,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dev.name,
                                    style = MaterialTheme.typography.body2,
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${dev.typeLabel} • ${dev.sampleRateLabel}",
                                    style = MaterialTheme.typography.caption,
                                    color = ext.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isActive) {
                                Text(
                                    text = "ACTIVE",
                                    style = MaterialTheme.typography.overline,
                                    color = accentColor
                                )
                            }
                        }
                    }
                }

                Divider(color = ext.dividerColor)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val opened = runCatching {
                                val panelIntent = Intent("com.android.settings.panel.action.MEDIA_OUTPUT").apply {
                                    putExtra("com.android.settings.panel.extra.PACKAGE_NAME", context.packageName)
                                }
                                context.startActivity(panelIntent)
                            }.isSuccess || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && runCatching {
                                context.startActivity(Intent(Settings.Panel.ACTION_VOLUME))
                            }.isSuccess)
                            if (!opened) {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS))
                                }.onFailure {
                                    onMessage("System output switcher unavailable on this device.")
                                }
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        SingleLineButtonLabel("Switch Output", style = MaterialTheme.typography.caption)
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                            }.onFailure {
                                onMessage("Unable to open Bluetooth settings.")
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(AppIcons.Bluetooth, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        SingleLineButtonLabel("Bluetooth", style = MaterialTheme.typography.caption)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                elevation = cadenceButtonElevation()
            ) { SingleLineButtonLabel("DONE") }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InlineLyricsLazyList(
    trackId: Long,
    lines: List<com.example.core.model.LrcLine>,
    isSynced: Boolean,
    karaokeEnabled: Boolean,
    showInlineLyrics: Boolean,
    inlineSelectionMode: Boolean,
    selectedInlineIndices: Set<Int>,
    accentColor: Color,
    horizontalContentPadding: Dp = 0.dp,
    progressFlow: StateFlow<PlaybackProgressState>,
    onToggleLine: (Int) -> Unit,
    onSeekTo: (Long) -> Unit,
    onCopyLine: (String) -> Unit,
    onShareLine: (String) -> Unit,
    onOpenLyrics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val haptic = LocalHapticFeedback.current
    val lyricsListState = rememberLazyListState()
    var contextMenuLineIdx by remember(trackId) { mutableStateOf<Int?>(null) }
    val lyricsProgress by progressFlow.collectAsStateWithLifecycle()
    val activeLineIdx = remember(lines, lyricsProgress.positionMs, isSynced) {
        if (isSynced) LrcParser.findActiveLineIndex(lines, lyricsProgress.positionMs) else -1
    }
    val nextTimedLine = remember(lines, activeLineIdx, isSynced) {
        if (!isSynced) null
        else lines.drop((activeLineIdx + 1).coerceAtLeast(0)).firstOrNull { it.timeMs != null }
    }
    val countdown = remember(lines, activeLineIdx, lyricsProgress.positionMs, karaokeEnabled, isSynced) {
        if (karaokeEnabled && isSynced) {
            com.example.data.lyrics.LyricsSyncEngine.computeSmartVocalCountdown(
                lines = lines,
                activeLineIndex = activeLineIdx,
                positionMs = lyricsProgress.positionMs
            )
        } else null
    }

    LaunchedEffect(activeLineIdx, showInlineLyrics, inlineSelectionMode) {
        if (showInlineLyrics && !inlineSelectionMode && activeLineIdx in lines.indices) {
            val viewportHeight = lyricsListState.layoutInfo.viewportSize.height
            if (ext.isLiteSpeed || ext.config.reducedMotion) {
                if (viewportHeight > 0) {
                    lyricsListState.scrollToItem(
                        index = activeLineIdx,
                        scrollOffset = -(viewportHeight * 0.34f).roundToInt()
                    )
                } else {
                    lyricsListState.scrollToItem((activeLineIdx - 2).coerceAtLeast(0))
                }
            } else {
                if (viewportHeight > 0) {
                    lyricsListState.animateScrollToItem(
                        index = activeLineIdx,
                        scrollOffset = -(viewportHeight * 0.34f).roundToInt()
                    )
                } else {
                    lyricsListState.animateScrollToItem((activeLineIdx - 2).coerceAtLeast(0))
                }
            }
        }
    }

    Column(modifier = modifier) {
        if (countdown != null) {
            KaraokeCountdownCue(
                countdown = countdown,
                accentColor = accentColor,
                modifier = Modifier.padding(
                    start = horizontalContentPadding,
                    end = horizontalContentPadding,
                    top = 6.dp,
                    bottom = 4.dp
                )
            )
        }
        LazyColumn(
            state = lyricsListState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.04f to Color.Black,
                            0.93f to Color.Black,
                            1f to Color.Transparent
                        ),
                        blendMode = BlendMode.DstIn
                    )
                },
            contentPadding = PaddingValues(
                start = horizontalContentPadding,
                end = horizontalContentPadding,
                top = CadenceSpacing.md,
                bottom = CadenceSpacing.xl
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(
                items = lines,
                key = { idx, line -> "${line.id}_$idx" },
                contentType = { _, _ -> "inline_lyric_line" }
            ) { idx, line ->
                val isActive = idx == activeLineIdx
                val isLineSelected = idx in selectedInlineIndices
                val distance = if (isSynced && activeLineIdx >= 0) abs(idx - activeLineIdx) else 1
                val rowBg = when {
                    isLineSelected -> ext.primaryContainer.copy(alpha = 0.55f)
                    isActive && karaokeEnabled -> accentColor.copy(alpha = 0.16f)
                    isActive -> accentColor.copy(alpha = 0.11f)
                    else -> Color.Transparent
                }
                val lineTextColor = when {
                    isLineSelected -> ext.onPrimaryContainer
                    isActive -> accentColor
                    else -> MaterialTheme.colors.onBackground
                }
                val lineFocusAlpha = when {
                    isLineSelected || isActive || !isSynced -> 1f
                    distance == 1 -> 0.78f
                    distance == 2 -> 0.58f
                    else -> 0.42f
                }
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { alpha = lineFocusAlpha }
                            .clip(RoundedCornerShape(10.dp))
                            .background(rowBg)
                            .combinedClickable(
                                onClick = {
                                    if (inlineSelectionMode) {
                                        onToggleLine(idx)
                                    } else if (line.timeMs != null) {
                                        onSeekTo(line.timeMs)
                                    } else {
                                        onToggleLine(idx)
                                    }
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    contextMenuLineIdx = idx
                                }
                            )
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isSynced && isActive && !inlineSelectionMode) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(22.dp)
                                    .clip(CircleShape)
                                    .background(accentColor)
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        if (isActive && karaokeEnabled && isSynced && !isLineSelected && line.text.isNotBlank()) {
                            KaraokeSweepText(
                                line = line,
                                nextLineTimeMs = nextTimedLine?.timeMs,
                                trackDurationMs = lyricsProgress.durationMs,
                                positionMs = lyricsProgress.positionMs,
                                activeColor = accentColor,
                                inactiveColor = MaterialTheme.colors.onBackground.copy(alpha = 0.48f),
                                style = MaterialTheme.typography.h6,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Text(
                                text = line.text.ifBlank { "• • •" },
                                style = if (isActive) {
                                    MaterialTheme.typography.h6.copy(fontWeight = FontWeight.Bold)
                                } else {
                                    MaterialTheme.typography.subtitle1
                                },
                                color = lineTextColor,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (isLineSelected) {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Selected line",
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                DropdownMenu(
                    expanded = contextMenuLineIdx == idx,
                    onDismissRequest = { contextMenuLineIdx = null }
                ) {
                    DropdownMenuItem(onClick = {
                        contextMenuLineIdx = null
                        onToggleLine(idx)
                    }) {
                        Text(if (isLineSelected) "Deselect Line" else "Select for Lyric Card")
                    }
                    if (line.text.isNotBlank()) {
                        DropdownMenuItem(onClick = {
                            contextMenuLineIdx = null
                            onCopyLine(line.text)
                        }) {
                            Text("Copy Line")
                        }
                        DropdownMenuItem(onClick = {
                            contextMenuLineIdx = null
                            onShareLine(line.text)
                        }) {
                            Text("Share Line")
                        }
                    }
                    if (line.timeMs != null) {
                        DropdownMenuItem(onClick = {
                            contextMenuLineIdx = null
                            onSeekTo(line.timeMs)
                        }) {
                            Text("Jump to Line")
                        }
                    }
                    DropdownMenuItem(onClick = {
                        contextMenuLineIdx = null
                        onOpenLyrics()
                    }) {
                        Text("Open Lyrics Studio")
                    }
                }
            }
        }
    }
    }
}

internal data class IndexedQueueRow(
    val uid: String,
    val item: com.example.data.db.QueueTrackJoined
)

internal fun buildIndexedQueueRows(queue: List<com.example.data.db.QueueTrackJoined>): List<IndexedQueueRow> {
    if (queue.isEmpty()) return emptyList()
    val seen = HashMap<Long, Int>(queue.size)
    return ArrayList<IndexedQueueRow>(queue.size).apply {
        for (i in 0 until queue.size) {
            val q = queue[i]
            val occ = seen[q.trackId] ?: 0
            seen[q.trackId] = occ + 1
            val uid = "q_${q.trackId}_$occ"
            add(IndexedQueueRow(uid = uid, item = q))
        }
    }
}



