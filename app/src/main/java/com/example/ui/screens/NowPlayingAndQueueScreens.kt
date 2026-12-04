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
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.Layout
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
import com.example.core.model.EditableTrackTags
import com.example.core.model.MetadataCandidate
import com.example.core.model.RatingSystemMode
import com.example.core.model.RepeatModeOption
import com.example.core.model.SortField
import com.example.core.util.StorageAccessHelper
import com.example.core.util.TextNormalizer
import com.example.data.db.ArtistSummary
import com.example.data.db.STREAM_KIND_TAG_PREFIX
import com.example.data.db.StreamMediaKind
import com.example.data.db.TrackEntity
import com.example.data.lyrics.LrcParser
import com.example.data.lyrics.LyricsLookupResult
import com.example.data.metadata.MetadataLookupResult
import com.example.data.stream.StreamRepository
import com.example.data.tagger.TagWriteOutcome
import com.example.player.PlaybackProgressState
import com.example.player.SleepTimerMode
import com.example.player.SleepTimerState
import com.example.ui.components.ArtistRowItem
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceAnimatedTabIndicator
import com.example.ui.components.CadenceInlineSearchBar
import com.example.ui.components.CodecInfoDialog
import com.example.ui.components.CollectionBatchActionBar
import com.example.ui.components.DragReorderHandle
import com.example.ui.components.EmptyStateView
import com.example.ui.components.KaraokeCountdownCue
import com.example.ui.components.KaraokeSweepText
import com.example.ui.components.LocalFocusZoomOverlayHost
import com.example.ui.components.LocalGesturePrefs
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
import com.example.ui.components.rememberStorageWritePermissionHelper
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
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun NowPlayingScreen(
    viewModel: MainViewModel,
    artworkPalette: ArtworkPaletteColors?,
    onBack: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenLyrics: (Long) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenKaraokeSettings: () -> Unit = onOpenEqualizer,
    onOpenTagEditor: (Long) -> Unit,
    onOpenAlbum: (String, String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onAddToPlaylist: (Long) -> Unit,
    onManageUserTags: (TrackEntity) -> Unit,
    onPlaySimilarRadio: ((TrackEntity) -> Unit)? = null,
    onOpenTrimmer: (TrackEntity) -> Unit = {},
    onOpenMerger: (TrackEntity) -> Unit = {},
    onOpenGestureSettings: () -> Unit = {},
    onOpenPlaybackSpeed: () -> Unit = {},
    onOpenSleepTimer: () -> Unit = {},
    onOpenPodcastEpisodeReader: ((TrackEntity) -> Unit)? = null,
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
    var showOnlineTagMatcherDialog by remember { mutableStateOf(false) }
    var npMatcherQuery by remember { mutableStateOf("") }
    var npIsLookingUp by remember { mutableStateOf(false) }
    var npIsSavingTags by remember { mutableStateOf(false) }
    var npLookupCandidates by remember { mutableStateOf<List<MetadataCandidate>>(emptyList()) }
    var npLookupNotices by remember { mutableStateOf<List<String>>(emptyList()) }
    var npCurrentEditableTags by remember { mutableStateOf(EditableTrackTags()) }
    val npWritePermissionHelper = rememberStorageWritePermissionHelper { msg ->
        npIsSavingTags = false
        viewModel.showMessage(msg)
    }

    fun runNowPlayingOnlineLookup(targetTrack: TrackEntity, overrideQuery: String? = null) {
        val effectiveQuery = overrideQuery ?: listOf(targetTrack.artist, targetTrack.title)
            .filter { it.isNotBlank() && !it.equals("Unknown Artist", true) }
            .joinToString(" ")
            .ifBlank { targetTrack.fileName }
        npMatcherQuery = effectiveQuery
        showOnlineTagMatcherDialog = true
        val curSettings = viewModel.settings.value
        if (!curSettings.networkLookupsEnabled) {
            npLookupCandidates = emptyList()
            npLookupNotices = listOf("Online metadata lookups are disabled in Privacy settings.")
            npIsLookingUp = false
            return
        }
        npIsLookingUp = true
        scope.launch {
            npCurrentEditableTags = viewModel.container.tagEditorEngine.readTagsFromTrack(targetTrack)?.tags
                ?: EditableTrackTags(
                    title = targetTrack.title,
                    artist = targetTrack.artist,
                    album = targetTrack.album,
                    albumArtist = targetTrack.albumArtist,
                    genre = targetTrack.genre,
                    year = targetTrack.year.takeIf { it > 0 }?.toString().orEmpty()
                )
            when (val res = viewModel.container.metadataRepository.searchMetadata(targetTrack, curSettings, overrideQuery)) {
                is MetadataLookupResult.Success -> {
                    npLookupCandidates = res.candidates
                    npLookupNotices = res.providerNotices
                }
                is MetadataLookupResult.OfflineOrDisabled -> {
                    npLookupCandidates = emptyList()
                    npLookupNotices = listOf(res.message)
                }
            }
            npIsLookingUp = false
        }
    }

    var npMatcherAlertMessage by remember { mutableStateOf<String?>(null) }

    fun saveNowPlayingMatchedTags(
        targetTrack: TrackEntity,
        chosen: MetadataCandidate,
        downloadArtwork: Boolean
    ) {
        if (npIsSavingTags) return
        npIsSavingTags = true
        npMatcherAlertMessage = null
        scope.launch {
            try {
                val baseTags = viewModel.container.tagEditorEngine.readTagsFromTrack(targetTrack)?.tags
                    ?: EditableTrackTags(
                        title = targetTrack.title,
                        artist = targetTrack.artist,
                        album = targetTrack.album,
                        albumArtist = targetTrack.albumArtist,
                        genre = targetTrack.genre,
                        year = targetTrack.year.takeIf { it > 0 }?.toString().orEmpty(),
                        trackNumber = targetTrack.trackNumber.takeIf { it > 0 }?.toString().orEmpty(),
                        totalTracks = targetTrack.totalTracks.takeIf { it > 0 }?.toString().orEmpty(),
                        discNumber = targetTrack.discNumber.takeIf { it > 0 }?.toString().orEmpty(),
                        recordLabel = targetTrack.recordLabel,
                        isrc = targetTrack.isrc,
                        rating = targetTrack.rating,
                        customTags = targetTrack.customTags
                    )
                val mergedTags = baseTags.copy(
                    title = chosen.title.ifBlank { baseTags.title },
                    artist = chosen.artist.ifBlank { baseTags.artist },
                    album = chosen.album ?: baseTags.album,
                    albumArtist = chosen.albumArtist ?: baseTags.albumArtist,
                    genre = chosen.genre ?: baseTags.genre,
                    year = chosen.year?.toString() ?: baseTags.year,
                    releaseDate = chosen.releaseDate ?: baseTags.releaseDate,
                    trackNumber = chosen.trackNumber?.toString() ?: baseTags.trackNumber,
                    totalTracks = chosen.totalTracks?.toString() ?: baseTags.totalTracks,
                    discNumber = chosen.discNumber?.toString() ?: baseTags.discNumber,
                    recordLabel = chosen.recordLabel ?: baseTags.recordLabel,
                    isrc = chosen.isrc ?: baseTags.isrc
                )
                val preparedArt = if (downloadArtwork && chosen.artworkUrl != null) {
                    viewModel.container.metadataRepository.downloadFullResArtworkBytes(chosen.artworkUrl)
                        ?.let { com.example.ui.components.prepareArtworkBytesForEmbed(it) }
                } else null
                val artDownloadFailed = downloadArtwork && chosen.artworkUrl != null && preparedArt == null
                when (val outcome = viewModel.container.tagEditorEngine.writeSingleTrackTags(
                    track = targetTrack,
                    newTags = mergedTags,
                    newArtworkBytes = preparedArt?.first,
                    newArtworkMime = preparedArt?.second ?: "image/jpeg",
                    removeArtwork = false
                )) {
                    is TagWriteOutcome.Success -> {
                        viewModel.container.playerConnection.refreshCurrentTrackFromDb(syncMediaMetadata = true)
                        showOnlineTagMatcherDialog = false
                        val msg = if (artDownloadFailed) {
                            "Saved tags from ${chosen.provider.displayName}, but cover art could not be downloaded."
                        } else {
                            "Saved metadata from ${chosen.provider.displayName}."
                        }
                        viewModel.showMessage(msg)
                    }
                    is TagWriteOutcome.NeedsUserPermission -> {
                        npWritePermissionHelper.requestPendingIntent(outcome.pendingIntent) {
                            saveNowPlayingMatchedTags(targetTrack, chosen, downloadArtwork)
                        }
                    }
                    is TagWriteOutcome.NeedsRuntimeStoragePermission -> {
                        npWritePermissionHelper.requestRuntimeStoragePermission {
                            saveNowPlayingMatchedTags(targetTrack, chosen, downloadArtwork)
                        }
                    }
                    is TagWriteOutcome.NeedsFolderWriteAccess -> {
                        npWritePermissionHelper.requestFolderWriteAccess(outcome.folderHint, outcome.reason) {
                            saveNowPlayingMatchedTags(targetTrack, chosen, downloadArtwork)
                        }
                    }
                    is TagWriteOutcome.Failure -> {
                        npMatcherAlertMessage = outcome.reason
                    }
                }
            } finally {
                npIsSavingTags = false
            }
        }
    }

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
        BookmarksDialog(
            trackId = track.id,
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

    if (showOnlineTagMatcherDialog && track != null) {
        OnlineMetadataMatcherDialog(
            trackTitle = track.title,
            trackArtist = track.artist,
            trackAlbum = track.album,
            currentArtworkUri = track.artworkUri,
            currentContentUri = track.contentUri,
            currentTags = npCurrentEditableTags,
            isBatch = false,
            query = npMatcherQuery,
            onQueryChange = { npMatcherQuery = it },
            candidates = npLookupCandidates,
            notices = npLookupNotices,
            isLookingUp = npIsLookingUp,
            isApplying = npIsSavingTags,
            networkAllowed = settings.networkLookupsEnabled,
            defaultSaveDirectly = true,
            showSaveDirectlyOption = false,
            alertMessage = npMatcherAlertMessage,
            onClearAlertMessage = { npMatcherAlertMessage = null },
            onEnableOnlineLookups = {
                viewModel.updateSettings { it.copy(networkLookupsEnabled = true) }
                runNowPlayingOnlineLookup(track, npMatcherQuery)
            },
            onSearch = { q -> runNowPlayingOnlineLookup(track, q) },
            onConfirmMatch = { chosen, downloadArt, _ ->
                saveNowPlayingMatchedTags(track, chosen, downloadArt)
            },
            onDismiss = {
                if (!npIsSavingTags) {
                    npMatcherAlertMessage = null
                    showOnlineTagMatcherDialog = false
                }
            }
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

    val nestedDismissConn = remember(settings.swipeNowPlayingToClose, dismissThresholdPx, useExternalOverlay, overlayContainerHeightPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val pulledDown = currentDragDownPx()
                if (settings.swipeNowPlayingToClose && available.y < 0f && pulledDown > 0f && !isClosingPlayer) {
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
                if (settings.swipeNowPlayingToClose &&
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
                if (!settings.swipeNowPlayingToClose || isClosingPlayer) return Velocity.Zero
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
                if (currentDragDownPx() > 0f && !isClosingPlayer) {
                    recoverPullDown(available.y)
                }
                return Velocity.Zero
            }
        }
    }

    val rootSwipeMod = if (settings.swipeNowPlayingToClose) {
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

        val trackPosLabel = if (playback.queueSize > 0) {
            "${playback.currentMediaIndex + 1} / ${playback.queueSize}"
        } else ""
        val showAmbientBackdrop = !ext.isLiteSpeed && settings.themeConfig.useArtworkColors && artworkPalette != null

        var showInlineLyrics by remember(track.id) {
            mutableStateOf(settings.karaokeEnabled && settings.karaokeAutoOpenLyrics)
        }
        var prevKaraokeState by remember { mutableStateOf(settings.karaokeEnabled) }
        LaunchedEffect(settings.karaokeEnabled, settings.karaokeAutoOpenLyrics) {
            if (!prevKaraokeState && settings.karaokeEnabled && settings.karaokeAutoOpenLyrics) {
                showInlineLyrics = true
            }
            prevKaraokeState = settings.karaokeEnabled
        }

        @Composable
        fun SquareCoverBlock(artSize: Dp, fullWidthForLyrics: Boolean = false) {
            var swipeX by remember(track.id) { mutableFloatStateOf(0f) }

            val gesturePrefs = LocalGesturePrefs.current
            val coverMaxPanPx = with(LocalDensity.current) { 280.dp.toPx() }
            if (!showInlineLyrics) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ext.surfaceHigh,
                    elevation = if (ext.isLiteSpeed) 0.dp else 4.dp,
                    modifier = Modifier
                        .size(artSize)
                        .cadenceSpringBackFocusZoom(
                            enabled = gesturePrefs.pinchCoverFocusZoom,
                            hapticEnabled = gesturePrefs.hapticFeedback,
                            maxScale = 3.6f,
                            maxPanPx = coverMaxPanPx,
                            allowInLiteSpeed = true
                        )
                        .pointerInput(track.id, settings.doubleTapCoverAction, settings.seekIntervalSec, gesturePrefs.playerCoverEdgeDoubleTapSeek) {
                            detectTapGestures(
                                onTap = { showInlineLyrics = true },
                                onDoubleTap = { tapOffset ->
                                    if (gesturePrefs.hapticFeedback) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val seekMs = settings.seekIntervalSec.coerceAtLeast(5) * 1000L
                                    if (gesturePrefs.playerCoverEdgeDoubleTapSeek && tapOffset.x < w * 0.25f) {
                                        viewModel.container.playerConnection.seekBy(-seekMs)
                                    } else if (gesturePrefs.playerCoverEdgeDoubleTapSeek && tapOffset.x > w * 0.75f) {
                                        viewModel.container.playerConnection.seekBy(seekMs)
                                    } else {
                                        when (settings.doubleTapCoverAction) {
                                            DoubleTapCoverAction.PLAY_PAUSE -> viewModel.toggleVocalRemoverPlayPause()
                                            DoubleTapCoverAction.FAVORITE -> viewModel.toggleFavorite(track)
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
                        .pointerInput(track.id, settings.swipeArtworkToSkip) {
                            if (settings.swipeArtworkToSkip) {
                                detectHorizontalDragGestures(
                                    onDragStart = { swipeX = 0f },
                                    onHorizontalDrag = { _, delta -> swipeX += delta },
                                    onDragEnd = {
                                        if (abs(swipeX) > 90f) {
                                            if (swipeX < 0f) viewModel.container.playerConnection.next()
                                            else viewModel.container.playerConnection.previous()
                                        }
                                        swipeX = 0f
                                    },
                                    onDragCancel = { swipeX = 0f }
                                )
                            }
                        }
                        .testTag("np_cover_art")
                ) {
                    val artworkMotionTier = com.example.ui.theme.AdaptivePerformanceMonitor.resolveMotionTier(
                        isLiteSpeed = ext.isLiteSpeed,
                        reducedMotion = settings.themeConfig.reducedMotion
                    )
                    val coverDecodePx = with(LocalDensity.current) { artSize.roundToPx().coerceAtLeast(1080) }
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (artworkMotionTier != com.example.ui.theme.MotionTier.FULL) {
                            TrackArtwork(
                                artworkUri = track.artworkUri,
                                contentUri = track.contentUri,
                                contentDescription = "${track.title} artwork",
                                cornerRadius = 8.dp,
                                isCircular = false,
                                highRes = true,
                                maxDecodeSizePx = coverDecodePx,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AnimatedContent(
                                targetState = track,
                                contentKey = { "${it.id}_${it.artworkUri.orEmpty()}_${it.hasEmbeddedArtwork}_${it.dateModifiedSec}" },
                                transitionSpec = {
                                    com.example.ui.theme.CadenceMotion.artworkCrossfadeIn(artworkMotionTier)
                                        .togetherWith(com.example.ui.theme.CadenceMotion.artworkCrossfadeOut(artworkMotionTier))
                                },
                                label = "np_artwork_transition",
                                modifier = Modifier.fillMaxSize()
                            ) { displayedTrack ->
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
                            }
                        }
                        coverMenuSlot()
                    }
                }
            } else {
                val trackLyrics by remember(track.id) {
                    viewModel.container.database.lyricsDao().observeLyricsForTrack(track.id)
                }.collectAsStateWithLifecycle(initialValue = null)
                val parsedInlineLyrics = remember(trackLyrics) {
                    val raw = trackLyrics?.syncedLrc?.takeIf { it.isNotBlank() } ?: trackLyrics?.plainLyrics.orEmpty()
                    LrcParser.parse(raw)
                }
                val lines = parsedInlineLyrics.lines
                var inlineSelectionMode by remember(track.id) { mutableStateOf(false) }
                var selectedInlineIndices by remember(track.id) { mutableStateOf<Set<Int>>(emptySet()) }
                var showInlineCardShareDialog by remember(track.id) { mutableStateOf(false) }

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
                    val picked = selectedInlineIndices.sorted().mapNotNull { lines.getOrNull(it)?.text?.trim() }.filter { it.isNotEmpty() }
                    return when {
                        picked.isNotEmpty() -> picked.joinToString("\n")
                        fallbackAll -> lines.map { it.text.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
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
                        context.startActivity(Intent.createChooser(intent, "Share Lyrics"))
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
                    val quoteLines = remember(selectedInlineIndices, lines) {
                        val picked = selectedInlineIndices.sorted().mapNotNull { lines.getOrNull(it)?.text?.trim() }.filter { it.isNotEmpty() }
                        if (picked.isNotEmpty()) picked else lines.map { it.text.trim() }.filter { it.isNotEmpty() }.take(4)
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

                val lyricsBoxModifier = if (fullWidthForLyrics) {
                    Modifier.fillMaxWidth().height(artSize)
                } else {
                    Modifier.width(artSize).height(artSize)
                }
                Box(
                    modifier = lyricsBoxModifier
                        .pointerInput(track.id, settings.swipeArtworkToSkip) {
                            if (settings.swipeArtworkToSkip) {
                                detectHorizontalDragGestures(
                                    onDragStart = { swipeX = 0f },
                                    onHorizontalDrag = { _, delta -> swipeX += delta },
                                    onDragEnd = {
                                        if (abs(swipeX) > 90f) {
                                            if (swipeX < 0f) viewModel.container.playerConnection.next()
                                            else viewModel.container.playerConnection.previous()
                                        }
                                        swipeX = 0f
                                    },
                                    onDragCancel = { swipeX = 0f }
                                )
                            }
                        }
                        .testTag("np_inline_lyrics_overlay")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                horizontal = if (fullWidthForLyrics) CadenceSpacing.lg else CadenceSpacing.xs,
                                vertical = CadenceSpacing.xs
                            )
                    ) {
                        var inlineLyricsMenuOpen by remember { mutableStateOf(false) }
                        var fetchingInlineLyrics by remember { mutableStateOf(false) }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                AppIcons.Lyrics,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            if (inlineSelectionMode) {
                                Text(
                                    text = "${selectedInlineIndices.size}/6 SELECTED",
                                    style = MaterialTheme.typography.overline.tabular(),
                                    color = accentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = { showInlineCardShareDialog = true },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    SingleLineButtonLabel("CARD", style = MaterialTheme.typography.overline, color = accentColor)
                                }
                                TextButton(
                                    onClick = {
                                        inlineSelectionMode = false
                                        selectedInlineIndices = emptySet()
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    SingleLineButtonLabel("CLEAR", style = MaterialTheme.typography.overline)
                                }
                            } else {
                                Text(
                                    text = when {
                                        settings.karaokeEnabled -> "KARAOKE LYRICS"
                                        parsedInlineLyrics.isSynced -> "SYNCED LYRICS"
                                        else -> "LYRICS"
                                    },
                                    style = MaterialTheme.typography.overline,
                                    color = if (settings.karaokeEnabled) accentColor else ext.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        val next = !settings.karaokeEnabled
                                        viewModel.setKaraokeEnabled(next, autoFetchLyricsIfMissing = next)
                                    },
                                    enabled = vocalRemoverSupported,
                                    modifier = Modifier.size(34.dp).testTag("np_inline_karaoke_btn")
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Mic,
                                        contentDescription = if (settings.karaokeEnabled) "Disable Karaoke" else "Enable Karaoke",
                                        tint = when {
                                            !vocalRemoverSupported -> ext.subtleText.copy(alpha = 0.35f)
                                            settings.karaokeEnabled -> accentColor
                                            else -> ext.subtleText
                                        },
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                TextButton(
                                    onClick = { onOpenLyrics(track.id) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.testTag("np_inline_lyrics_edit")
                                ) {
                                    SingleLineButtonLabel("EDIT", style = MaterialTheme.typography.overline, color = accentColor)
                                }
                            }
                            Box {
                                IconButton(
                                    onClick = { inlineLyricsMenuOpen = true },
                                    modifier = Modifier.size(36.dp).testTag("np_inline_lyrics_more")
                                ) {
                                    Icon(
                                        Icons.Default.MoreVert,
                                        contentDescription = "More Lyrics Actions",
                                        tint = MaterialTheme.colors.onBackground,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = inlineLyricsMenuOpen,
                                    onDismissRequest = { inlineLyricsMenuOpen = false }
                                ) {
                                    DropdownMenuItem(
                                        enabled = !fetchingInlineLyrics,
                                        onClick = {
                                            inlineLyricsMenuOpen = false
                                            fetchingInlineLyrics = true
                                            scope.launch {
                                                val res = viewModel.container.lyricsRepository.searchProviders(track, settings, null)
                                                fetchingInlineLyrics = false
                                                when (res) {
                                                    is LyricsLookupResult.Success -> {
                                                        val best = res.candidates.firstOrNull()
                                                        if (best != null) {
                                                            viewModel.container.lyricsSyncEngine.applyCandidateWithOutcome(
                                                                track,
                                                                best,
                                                                settings.lyricsStorageMode,
                                                                settings
                                                            )
                                                            viewModel.showMessage("Loaded lyrics from ${best.provider.displayName}.")
                                                        } else {
                                                            viewModel.showMessage("No matching lyrics found online.")
                                                        }
                                                    }
                                                    is LyricsLookupResult.OfflineOrDisabled -> viewModel.showMessage(res.message)
                                                    is LyricsLookupResult.Error -> viewModel.showMessage(res.message)
                                                }
                                            }
                                        }
                                    ) {
                                        Text(if (fetchingInlineLyrics) "Fetching..." else "Fetch Online Lyrics")
                                    }
                                    DropdownMenuItem(onClick = {
                                        inlineLyricsMenuOpen = false
                                        inlineSelectionMode = !inlineSelectionMode
                                        if (!inlineSelectionMode) selectedInlineIndices = emptySet()
                                    }) {
                                        Text(if (inlineSelectionMode) "Exit Line Selection" else "Select Lines for Lyric Card")
                                    }
                                    DropdownMenuItem(onClick = {
                                        inlineLyricsMenuOpen = false
                                        copyInlineLyricsText()
                                    }) {
                                        Text("Copy Lyrics")
                                    }
                                    DropdownMenuItem(onClick = {
                                        inlineLyricsMenuOpen = false
                                        showInlineCardShareDialog = true
                                    }) {
                                        Text("Share Lyric Card")
                                    }
                                    DropdownMenuItem(onClick = {
                                        inlineLyricsMenuOpen = false
                                        onOpenLyrics(track.id)
                                    }) {
                                        Text("Open Lyrics Studio")
                                    }
                                }
                            }
                            IconButton(
                                onClick = {
                                    inlineSelectionMode = false
                                    selectedInlineIndices = emptySet()
                                    showInlineLyrics = false
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Show Cover Art",
                                    tint = MaterialTheme.colors.onBackground,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Divider(color = ext.dividerColor.copy(alpha = 0.5f), thickness = 0.6.dp)
                        if (lines.isEmpty()) {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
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
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                lines = lines,
                                isSynced = parsedInlineLyrics.isSynced,
                                karaokeEnabled = settings.karaokeEnabled,
                                showInlineLyrics = showInlineLyrics,
                                inlineSelectionMode = inlineSelectionMode,
                                selectedInlineIndices = selectedInlineIndices,
                                accentColor = accentColor,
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

        @Composable
        fun MetadataAndControlsSection(compactVertical: Boolean) {
            val clipboardManager = LocalClipboardManager.current
            val metaGesturePrefs = LocalGesturePrefs.current
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                // Strictly LEFT-ALIGNED title, artist, album + right-side quick actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                        Spacer(Modifier.height(6.dp))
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
                        Spacer(Modifier.height(5.dp))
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
                                contentDescription = "Play Similar Radio",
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

                Spacer(Modifier.height(8.dp))

                // Left-aligned technical codec & active EQ indicator + clean lyrics toggle pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                    if (StreamRepository.extractStreamTag(track.customTags, STREAM_KIND_TAG_PREFIX) == StreamMediaKind.PODCAST_EPISODE.name &&
                        onOpenPodcastEpisodeReader != null
                    ) {
                        Text(
                            text = "SHOW NOTES",
                            style = MaterialTheme.typography.overline,
                            color = accentColor,
                            modifier = Modifier
                                .clickable { onOpenPodcastEpisodeReader(track) }
                                .testTag("np_podcast_reader_badge")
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

                Spacer(Modifier.height(if (compactVertical) 8.dp else 12.dp))

                // Isolated high-frequency progress slider
                NowPlayingSeekSection(viewModel = viewModel, accent = accentColor)

                Spacer(Modifier.height(if (compactVertical) 8.dp else 14.dp))

                // Transport buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val controlMotionTier = com.example.ui.theme.AdaptivePerformanceMonitor.resolveMotionTier(
                        isLiteSpeed = ext.isLiteSpeed,
                        reducedMotion = settings.themeConfig.reducedMotion
                    )
                    val controlsAnimEnabled = controlMotionTier == com.example.ui.theme.MotionTier.FULL
                    val shuffleTint = if (controlsAnimEnabled) {
                        animateColorAsState(
                            targetValue = if (playback.shuffleEnabled) accentColor else ext.subtleText,
                            animationSpec = com.example.ui.theme.CadenceMotion.microSpec(controlMotionTier),
                            label = "np_shuffle_tint"
                        ).value
                    } else {
                        if (playback.shuffleEnabled) accentColor else ext.subtleText
                    }
                    val repeatTint = if (controlsAnimEnabled) {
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
                                onClick = { viewModel.container.playerConnection.toggleShuffle() },
                                onLongClick = {
                                    if (metaGesturePrefs.playerMetadataGestures) {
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
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .combinedClickable(
                                onClick = { viewModel.container.playerConnection.previous() },
                                onLongClick = {
                                    if (metaGesturePrefs.playerMetadataGestures) {
                                        if (metaGesturePrefs.hapticFeedback) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.container.playerConnection.seekBy(-settings.seekIntervalSec * 1000L)
                                    }
                                }
                            )
                            .padding(8.dp)
                            .testTag("np_prev"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(AppIcons.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(32.dp))
                    }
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
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .combinedClickable(
                                onClick = { viewModel.container.playerConnection.next() },
                                onLongClick = {
                                    if (metaGesturePrefs.playerMetadataGestures) {
                                        if (metaGesturePrefs.hapticFeedback) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.container.playerConnection.seekBy(settings.seekIntervalSec * 1000L)
                                    }
                                }
                            )
                            .padding(8.dp)
                            .testTag("np_next"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(AppIcons.SkipNext, contentDescription = "Next", modifier = Modifier.size(32.dp))
                    }
                    IconButton(
                        onClick = { viewModel.container.playerConnection.cycleRepeatMode() },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .cadencePressScale()
                            .cadenceHoldToInspect(
                                enabled = metaGesturePrefs.playerMetadataGestures && playback.repeatMode != RepeatModeOption.OFF,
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

                // Clean Material 2 secondary actions row
                Spacer(Modifier.height(if (compactVertical) 6.dp else 10.dp))
                val abActive = playback.abLoopStartMs != null && playback.abLoopEndMs != null
                val isPodcastEpisodeTrack = track != null &&
                    StreamRepository.extractStreamTag(track.customTags, STREAM_KIND_TAG_PREFIX) == StreamMediaKind.PODCAST_EPISODE.name
                val effectiveSeekBackSec = if (isPodcastEpisodeTrack) settings.podcastSeekBackSec else settings.seekIntervalSec
                val effectiveSeekForwardSec = if (isPodcastEpisodeTrack) settings.podcastSeekForwardSec else settings.seekIntervalSec
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { viewModel.container.playerConnection.seekBy(-effectiveSeekBackSec * 1000L) },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = ext.subtleText),
                        modifier = Modifier
                            .weight(1f)
                            .cadencePressScale()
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
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = if (abActive) accentColor else ext.subtleText
                        ),
                        modifier = Modifier.weight(1f)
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
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = ext.subtleText),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("np_seek_forward_btn")
                    ) {
                        Icon(AppIcons.Forward10, contentDescription = "Seek forward $effectiveSeekForwardSec seconds", modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        SingleLineButtonLabel("+${effectiveSeekForwardSec}s", style = MaterialTheme.typography.caption)
                    }
                }

                if (showAbLoopBar || playback.abLoopStartMs != null) {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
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

                Spacer(Modifier.height(if (compactVertical) 8.dp else 14.dp))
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
                    backgroundColor = Color.Transparent,
                    contentColor = MaterialTheme.colors.onBackground,
                    elevation = 0.dp,
                    minTitleWidthDp = 100.dp,
                    navigationIcon = {
                        IconButton(onClick = { finishPlayerDismiss(animate = true) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Collapse Player")
                        }
                    },
                    title = {
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(
                                text = if (trackPosLabel.isNotBlank()) "PLAYING • $trackPosLabel" else "NOW PLAYING",
                                style = MaterialTheme.typography.overline.tabular(),
                                color = ext.subtleText,
                                maxLines = 1
                            )
                            Text(
                                text = cleanUiTag(track.album.ifBlank { track.artist }),
                                style = MaterialTheme.typography.subtitle2,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable {
                                    onOpenAlbum(track.album, track.albumArtist.ifBlank { track.artist })
                                }
                            )
                        }
                    },
                    actions = {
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
                                val isPodcastEpisodeTrack = StreamRepository.extractStreamTag(track.customTags, STREAM_KIND_TAG_PREFIX) == StreamMediaKind.PODCAST_EPISODE.name
                                val isTransientStreamTrack = track.id <= -10_000L
                                DropdownMenu(expanded = true, onDismissRequest = { showOverflowMenu = false }) {
                                    if (isPodcastEpisodeTrack && onOpenPodcastEpisodeReader != null) {
                                        DropdownMenuItem(
                                            onClick = {
                                                showOverflowMenu = false
                                                onOpenPodcastEpisodeReader(track)
                                            },
                                            modifier = Modifier.testTag("np_menu_episode_reader")
                                        ) {
                                            Text("Episode Reader & Chapters…")
                                        }
                                    }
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
                                    DropdownMenuItem(onClick = {
                                        showOverflowMenu = false
                                        showBookmarksDialog = true
                                    }) {
                                        Text(
                                            if (trackBookmarks.isNotEmpty()) "Track Bookmarks (${trackBookmarks.size})"
                                            else "Track Bookmarks"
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
                                    if (!isTransientStreamTrack) {
                                        DropdownMenuItem(onClick = {
                                            showOverflowMenu = false
                                            onPlaySimilarRadio?.invoke(track) ?: viewModel.playSimilarRadio(track)
                                        }) { Text("Play Similar Radio") }
                                        DropdownMenuItem(onClick = {
                                            showOverflowMenu = false
                                            onAddToPlaylist(track.id)
                                        }) { Text("Add to Playlist") }
                                        DropdownMenuItem(
                                            onClick = {
                                                showOverflowMenu = false
                                                runNowPlayingOnlineLookup(track)
                                            },
                                            modifier = Modifier.testTag("np_menu_fetch_tags_online")
                                        ) { Text("Fetch Tags Online") }
                                    }
                                    DropdownMenuItem(onClick = {
                                        showOverflowMenu = false
                                        onManageUserTags(track)
                                    }) { Text("Manage User Tags") }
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
                                }
                            }
                        }
                    }
                )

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
                                .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.md),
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
                        val maxArtW = maxWidth - (CadenceSpacing.lg * 2)
                        val maxArtH = maxHeight * if (isTightHeight) 0.40f else 0.45f
                        val artSize = min(maxArtW, maxArtH).coerceAtLeast(150.dp)
                        val minCoverVerticalPadding = ((maxHeight - 420.dp) * 0.075f).coerceIn(10.dp, 36.dp)
                        val availableHeight = maxHeight
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                        ) {
                            Layout(
                                modifier = Modifier.fillMaxWidth(),
                                content = {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = minCoverVerticalPadding),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        SquareCoverBlock(artSize, fullWidthForLyrics = true)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = CadenceSpacing.lg)
                                    ) {
                                        MetadataAndControlsSection(compactVertical = isTightHeight)
                                    }
                                }
                            ) { measurables, constraints ->
                                val width = constraints.maxWidth
                                val viewportHeightPx = availableHeight.roundToPx()
                                val itemConstraints = constraints.copy(
                                    minWidth = width,
                                    maxWidth = width,
                                    minHeight = 0,
                                    maxHeight = Constraints.Infinity
                                )
                                val coverPlaceable = measurables[0].measure(itemConstraints)
                                val controlsPlaceable = measurables[1].measure(itemConstraints)

                                val coverSectionHeight = maxOf(
                                    coverPlaceable.height,
                                    viewportHeightPx - controlsPlaceable.height
                                )
                                val totalHeight = coverSectionHeight + controlsPlaceable.height

                                layout(width, totalHeight) {
                                    val coverY = ((coverSectionHeight - coverPlaceable.height) / 2).coerceAtLeast(0)
                                    coverPlaceable.placeRelative(0, coverY)
                                    controlsPlaceable.placeRelative(0, coverSectionHeight)
                                }
                            }
                        }
                    }
                }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
            BottomNavigation(
                backgroundColor = MaterialTheme.colors.surface,
                contentColor = MaterialTheme.colors.onSurface,
                elevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
            ) {
                BottomNavigationItem(
                    selected = false,
                    onClick = onOpenQueue,
                    icon = { Icon(AppIcons.QueueMusic, contentDescription = "Queue", modifier = Modifier.size(20.dp)) },
                    label = {
                        Text(
                            text = "Queue",
                            style = MaterialTheme.typography.overline,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    selectedContentColor = accentColor,
                    unselectedContentColor = ext.subtleText,
                    modifier = Modifier.testTag("np_queue_btn")
                )
                BottomNavigationItem(
                    selected = showInlineLyrics,
                    onClick = { onOpenLyrics(track.id) },
                    icon = { Icon(AppIcons.Lyrics, contentDescription = "Lyrics", modifier = Modifier.size(20.dp)) },
                    label = {
                        Text(
                            text = "Lyrics",
                            style = MaterialTheme.typography.overline,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    selectedContentColor = accentColor,
                    unselectedContentColor = ext.subtleText,
                    modifier = Modifier.testTag("np_lyrics_btn")
                )
                BottomNavigationItem(
                    selected = eqState.enabled,
                    onClick = onOpenEqualizer,
                    icon = { Icon(AppIcons.Equalizer, contentDescription = "Equalizer", modifier = Modifier.size(20.dp)) },
                    label = {
                        Text(
                            text = "EQ",
                            style = MaterialTheme.typography.overline,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    selectedContentColor = accentColor,
                    unselectedContentColor = ext.subtleText,
                    modifier = Modifier.testTag("np_eq_btn")
                )
                BottomNavigationItem(
                    selected = false,
                    onClick = { onOpenTagEditor(track.id) },
                    icon = { Icon(AppIcons.Label, contentDescription = "Track Details & Tags", modifier = Modifier.size(20.dp)) },
                    label = {
                        Text(
                            text = "Tags",
                            style = MaterialTheme.typography.overline,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    selectedContentColor = accentColor,
                    unselectedContentColor = ext.subtleText,
                    modifier = Modifier.testTag("np_tags_btn")
                )
                BottomNavigationItem(
                    selected = false,
                    onClick = { viewModel.shareTracks(listOf(track)) },
                    icon = { Icon(Icons.Default.Share, contentDescription = "Share Track", modifier = Modifier.size(20.dp)) },
                    label = {
                        Text(
                            text = "Share",
                            style = MaterialTheme.typography.overline,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    selectedContentColor = accentColor,
                    unselectedContentColor = ext.subtleText,
                    modifier = Modifier.testTag("np_share_btn")
                )
            }
        }
    }
    }
}

@Composable
internal fun NowPlayingSeekSection(
    viewModel: MainViewModel,
    accent: Color
) {
    val progress by viewModel.playbackProgress.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val ext = LocalCadenceTheme.current
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val activeTrack = playback.currentTrack
    val isLiveStream = progress.durationMs <= 0L &&
        activeTrack != null &&
        activeTrack.id <= -10_000L &&
        (activeTrack.durationMs <= 0L ||
            StreamRepository.extractStreamTag(activeTrack.customTags, STREAM_KIND_TAG_PREFIX) == StreamMediaKind.RADIO.name)

    val duration = progress.durationMs.coerceAtLeast(1L)
    val sliderPos = when {
        isLiveStream -> 1f
        isDragging -> dragFraction
        else -> (progress.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    }
    val displayPosMs = if (isDragging && !isLiveStream) (dragFraction * duration).toLong() else progress.positionMs

    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = sliderPos,
            enabled = !isLiveStream,
            onValueChange = {
                if (!isLiveStream) {
                    isDragging = true
                    dragFraction = it
                }
            },
            onValueChangeFinished = {
                if (!isLiveStream) {
                    viewModel.container.playerConnection.seekTo((dragFraction * duration).toLong())
                }
                isDragging = false
            },
            colors = SliderDefaults.colors(
                thumbColor = accent,
                disabledThumbColor = accent,
                activeTrackColor = accent,
                disabledActiveTrackColor = accent.copy(alpha = 0.72f),
                inactiveTrackColor = ext.dividerColor,
                disabledInactiveTrackColor = ext.dividerColor
            ),
            modifier = Modifier.testTag("np_seekbar")
        )
        val gesturePrefs = LocalGesturePrefs.current
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = TextNormalizer.formatDuration(displayPosMs),
                style = MaterialTheme.typography.overline.tabular(),
                color = ext.subtleText,
                maxLines = 1,
                modifier = Modifier
                    .cadenceQuickDoubleTap(
                        enabled = gesturePrefs.playerCoverEdgeDoubleTapSeek && !isLiveStream,
                        hapticEnabled = gesturePrefs.hapticFeedback
                    ) {
                        viewModel.container.playerConnection.seekBy(-10_000L)
                    }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
            if (isLiveStream) {
                Surface(
                    shape = RoundedCornerShape(CadenceRadius.sm),
                    color = accent.copy(alpha = 0.14f),
                    modifier = Modifier.testTag("np_live_badge")
                ) {
                    Text(
                        text = stringResource(R.string.stream_live_badge),
                        style = MaterialTheme.typography.overline,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            } else {
                Text(
                    text = "-${TextNormalizer.formatDuration((duration - displayPosMs).coerceAtLeast(0L))}",
                    style = MaterialTheme.typography.overline.tabular(),
                    color = ext.subtleText,
                    maxLines = 1,
                    modifier = Modifier
                        .cadenceQuickDoubleTap(
                            enabled = gesturePrefs.playerCoverEdgeDoubleTapSeek,
                            hapticEnabled = gesturePrefs.hapticFeedback
                        ) {
                            viewModel.container.playerConnection.seekBy(10_000L)
                        }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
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
private fun BookmarksDialog(
    trackId: Long,
    viewModel: MainViewModel,
    onSeek: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val bookmarks by viewModel.observeBookmarks(trackId).collectAsStateWithLifecycle(initialValue = emptyList())
    val progress by viewModel.playbackProgress.collectAsStateWithLifecycle()
    var label by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Track Bookmarks", style = MaterialTheme.typography.h6) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)
                ) {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Label (e.g. Solo)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            viewModel.addBookmark(trackId, label, progress.positionMs)
                            label = ""
                        },
                        elevation = cadenceButtonElevation(),
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .fillMaxHeight()
                    ) { SingleLineButtonLabel("Add") }
                }
                Spacer(Modifier.height(10.dp))
                if (bookmarks.isEmpty()) {
                    Text("No bookmarks saved for this track yet.", style = MaterialTheme.typography.caption)
                } else {
                    bookmarks.forEach { bm ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSeek(bm.positionMs); onDismiss() }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(TextNormalizer.formatDuration(bm.positionMs), fontFamily = JetBrainsMonoFamily, color = MaterialTheme.colors.primary)
                            Spacer(Modifier.width(12.dp))
                            Text(bm.label, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            IconButton(onClick = { viewModel.deleteBookmark(bm.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete bookmark")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { SingleLineButtonLabel("CLOSE") } }
    )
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
    onOpenAlbum: ((String, String) -> Unit)? = null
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
    val canDragReorder = queueSearchQuery.isBlank() && selectedQueueIndices.isEmpty() && queue.size > 1
    var localQueue by remember { mutableStateOf(queue) }
    val queueReorderState = rememberDragReorderListState(
        listState = queueListState,
        itemKeys = { localQueue.map { "qi_${it.queueEntryId}" } },
        onMove = { from, to ->
            if (from in localQueue.indices && to in localQueue.indices && from != to) {
                val mutable = localQueue.toMutableList()
                val moved = mutable.removeAt(from)
                mutable.add(to, moved)
                localQueue = mutable
                viewModel.container.playerConnection.moveQueueItem(from, to)
            }
        }
    )
    LaunchedEffect(queue, queueReorderState.draggingKey) {
        if (queueReorderState.draggingKey == null) {
            localQueue = queue
        }
    }

    val displayedQueueEntries = remember(localQueue, queue, queueSearchQuery, canDragReorder) {
        val q = queueSearchQuery.trim()
        if (q.isBlank()) {
            val base = if (canDragReorder) localQueue else queue
            base.mapIndexed { idx, item -> idx to item }
        } else {
            queue.mapIndexed { idx, item -> idx to item }.filter { (_, item) ->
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .cadenceHorizontalTabSwipe(
                enabled = gesturePrefs.swipeLibraryTabs && selectedQueueIndices.isEmpty(),
                hapticEnabled = gesturePrefs.hapticFeedback,
                onSwipeNext = { if (selectedTab == 0) selectedTab = 1 },
                onSwipePrevious = { if (selectedTab == 1) selectedTab = 0 }
            )
            .testTag("queue_screen")
    ) {
        if (selectedQueueIndices.isNotEmpty() && selectedTab == 0) {
            CollectionBatchActionBar(
                selectedCount = selectedQueueIndices.size,
                onCancel = { selectedQueueIndices = emptySet() },
                onSelectAll = { selectedQueueIndices = queue.indices.toSet() },
                onPlayNext = {
                    val chosen = selectedQueueIndices.sorted().mapNotNull { idx ->
                        val q = queue.getOrNull(idx) ?: return@mapNotNull null
                        trackById[q.trackId]
                    }
                    if (chosen.isNotEmpty()) {
                        viewModel.container.playerConnection.addPlayNext(chosen)
                        viewModel.showMessage("Queued ${chosen.size} track(s) next.")
                    }
                    selectedQueueIndices = emptySet()
                },
                onAddToQueue = {
                    val chosen = selectedQueueIndices.sorted().mapNotNull { idx ->
                        val q = queue.getOrNull(idx) ?: return@mapNotNull null
                        trackById[q.trackId]
                    }
                    if (chosen.isNotEmpty()) {
                        viewModel.container.playerConnection.addToEnd(chosen)
                    }
                    selectedQueueIndices = emptySet()
                },
                onAddToPlaylist = {
                    val ids = selectedQueueIndices.sorted().mapNotNull { queue.getOrNull(it)?.trackId }.distinct()
                    if (ids.isNotEmpty()) onAddTracksToPlaylist(ids)
                    selectedQueueIndices = emptySet()
                },
                onBatchTagEdit = {
                    val ids = selectedQueueIndices.sorted().mapNotNull { queue.getOrNull(it)?.trackId }.distinct()
                    if (ids.isNotEmpty()) onOpenTagEditor(ids)
                    selectedQueueIndices = emptySet()
                },
                onRemove = {
                    selectedQueueIndices.sortedDescending().forEach { idx ->
                        viewModel.safeRemoveQueueItem(idx)
                    }
                    selectedQueueIndices = emptySet()
                },
                removeLabel = "Remove from Queue"
            )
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
                        onClick = {
                            viewModel.container.playerConnection.shuffleUpcoming()
                            viewModel.showMessage("Shuffled upcoming tracks.")
                        },
                        enabled = queue.size > 1
                    ) {
                        Icon(AppIcons.Shuffle, contentDescription = "Shuffle Up Next")
                    }
                    IconButton(onClick = { showSaveDialog = true }, enabled = queue.isNotEmpty()) {
                        Icon(AppIcons.PlaylistAdd, contentDescription = "Save Queue as Playlist")
                    }
                    Box {
                        IconButton(onClick = { showQueueToolsMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Queue tools")
                        }
                        DropdownMenu(expanded = showQueueToolsMenu, onDismissRequest = { showQueueToolsMenu = false }) {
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
            backgroundColor = MaterialTheme.colors.surface,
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
                LazyColumn(state = queueListState, modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(displayedQueueEntries, key = { _, pair -> "qi_${pair.second.queueEntryId}" }, contentType = { _, _ -> "queue_item" }) { rowPos, (idx, item) ->
                        val itemKey = "qi_${item.queueEntryId}"
                        val isCurrent = idx == playback.currentMediaIndex
                        val isSelected = idx in selectedQueueIndices
                        val selectionMode = selectedQueueIndices.isNotEmpty()
                        var itemMenuOpen by remember { mutableStateOf(false) }
                        val resolvedTrack = trackById[item.trackId]

                        val nextTarget = (playback.currentMediaIndex + 1).coerceIn(0, (queue.size - 1).coerceAtLeast(0))
                        SwipeableRowContainer(
                            enabled = gesturePrefs.quickSwipeQueueActions && !selectionMode && queueReorderState.draggingKey == null,
                            hapticEnabled = gesturePrefs.hapticFeedback,
                            swipeRightAction = if (idx != nextTarget) {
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
                            } else null,
                            swipeLeftAction = RowSwipeAction(
                                label = "Remove",
                                icon = Icons.Default.Delete,
                                tintColor = MaterialTheme.colors.onError,
                                backgroundColor = MaterialTheme.colors.error,
                                onTrigger = {
                                    if (viewModel.safeRemoveQueueItem(idx)) {
                                        viewModel.showMessage("Removed \"${item.title}\" from queue.")
                                    }
                                }
                            )
                        ) {
                        Column(
                            modifier = if (canDragReorder) {
                                Modifier.dragReorderItem(queueReorderState, itemKey)
                            } else {
                                Modifier
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colors.primary.copy(alpha = 0.14f)
                                            isCurrent -> MaterialTheme.colors.primary.copy(alpha = 0.08f)
                                            else -> MaterialTheme.colors.surface
                                        }
                                    )
                                    .combinedClickable(
                                        onClick = {
                                            if (selectionMode) {
                                                selectedQueueIndices = if (isSelected) selectedQueueIndices - idx else selectedQueueIndices + idx
                                            } else {
                                                viewModel.container.playerConnection.playTrackFromQueueIndex(idx)
                                            }
                                        },
                                        onLongClick = {
                                            selectedQueueIndices = if (isSelected) selectedQueueIndices - idx else selectedQueueIndices + idx
                                        }
                                    )
                                    .padding(start = CadenceSpacing.md, end = CadenceSpacing.xs, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (selectionMode) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = {
                                            selectedQueueIndices = if (isSelected) selectedQueueIndices - idx else selectedQueueIndices + idx
                                        },
                                        modifier = Modifier.padding(end = CadenceSpacing.xs)
                                    )
                                } else if (isCurrent) {
                                    Icon(
                                        AppIcons.GraphicEq,
                                        contentDescription = "Now Playing",
                                        tint = MaterialTheme.colors.primary,
                                        modifier = Modifier.width(26.dp).size(18.dp)
                                    )
                                } else {
                                    Text(
                                        "${idx + 1}",
                                        style = MaterialTheme.typography.overline.tabular(),
                                        color = ext.subtleText,
                                        modifier = Modifier.width(26.dp)
                                    )
                                }
                                TrackArtwork(
                                    artworkUri = item.artworkUri,
                                    contentUri = item.contentUri,
                                    contentDescription = item.title,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .cadenceSpringBackFocusZoom(
                                            enabled = gesturePrefs.pinchCoverFocusZoom,
                                            hapticEnabled = gesturePrefs.hapticFeedback,
                                            maxScale = 3.8f,
                                            maxPanPx = 260f
                                        )
                                )
                                Spacer(Modifier.width(CadenceSpacing.md))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        item.title,
                                        style = MaterialTheme.typography.subtitle2,
                                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = if (isCurrent) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface
                                    )
                                    Text(
                                        "${item.artist} • ${TextNormalizer.formatDuration(item.durationMs)}",
                                        style = MaterialTheme.typography.caption.tabular(),
                                        color = ext.subtleText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (canDragReorder) {
                                    DragReorderHandle(
                                        reorderState = queueReorderState,
                                        itemKey = itemKey,
                                        contentDescription = "Drag to reorder ${item.title}",
                                        modifier = Modifier.testTag("queue_drag_handle_${rowPos}")
                                    )
                                }
                                Box {
                                    IconButton(
                                        onClick = { itemMenuOpen = true },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Default.MoreVert, contentDescription = "Queue item actions", tint = ext.subtleText)
                                    }
                                     DropdownMenu(expanded = itemMenuOpen, onDismissRequest = { itemMenuOpen = false }) {
                                        val isTransientStreamItem = item.trackId <= -10_000L
                                        val queueActionTrack = resolvedTrack
                                            ?: playback.currentTrack?.takeIf { it.id == item.trackId }
                                            ?: if (isTransientStreamItem) {
                                                TrackEntity(
                                                    id = item.trackId,
                                                    contentUri = item.contentUri,
                                                    title = item.title,
                                                    artist = item.artist,
                                                    album = item.album,
                                                    durationMs = item.durationMs,
                                                    artworkUri = item.artworkUri,
                                                    codec = item.codec,
                                                    bitrateKbps = item.bitrateKbps,
                                                    sampleRateHz = item.sampleRateHz,
                                                    isFavorite = item.isFavorite
                                                )
                                            } else null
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
                                        if (!isTransientStreamItem) {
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
                                        }
                                        if (queueActionTrack != null) {
                                            DropdownMenuItem(onClick = {
                                                itemMenuOpen = false
                                                onTrackMore(queueActionTrack)
                                            }) { Text("More Track Actions...") }
                                        }
                                        DropdownMenuItem(onClick = {
                                            itemMenuOpen = false
                                            viewModel.safeRemoveQueueItem(idx)
                                        }) { Text("Remove from Queue", color = MaterialTheme.colors.error) }
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 74.dp))
                        }
                        }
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
            if (ext.isLiteSpeed || ext.config.reducedMotion) {
                lyricsListState.scrollToItem((activeLineIdx - 2).coerceAtLeast(0))
            } else {
                lyricsListState.animateScrollToItem((activeLineIdx - 2).coerceAtLeast(0))
            }
        }
    }

    Column(modifier = modifier) {
        if (countdown != null) {
            KaraokeCountdownCue(
                countdown = countdown,
                accentColor = accentColor,
                modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
            )
        }
        LazyColumn(
            state = lyricsListState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(vertical = CadenceSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(
                items = lines,
                key = { idx, line -> "${line.id}_$idx" },
                contentType = { _, _ -> "inline_lyric_line" }
            ) { idx, line ->
                val isActive = idx == activeLineIdx
                val isLineSelected = idx in selectedInlineIndices
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when {
                                    isLineSelected -> ext.primaryContainer.copy(alpha = 0.55f)
                                    isActive && karaokeEnabled -> accentColor.copy(alpha = 0.12f)
                                    else -> Color.Transparent
                                }
                            )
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
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isActive && karaokeEnabled && isSynced && !isLineSelected && line.text.isNotBlank()) {
                            KaraokeSweepText(
                                line = line,
                                nextLineTimeMs = nextTimedLine?.timeMs,
                                trackDurationMs = lyricsProgress.durationMs,
                                positionMs = lyricsProgress.positionMs,
                                activeColor = accentColor,
                                inactiveColor = MaterialTheme.colors.onBackground.copy(alpha = 0.45f),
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
                                color = when {
                                    isLineSelected -> ext.onPrimaryContainer
                                    isActive -> accentColor
                                    isSynced -> MaterialTheme.colors.onBackground.copy(alpha = 0.55f)
                                    else -> MaterialTheme.colors.onBackground.copy(alpha = 0.90f)
                                },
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



