package com.example.player

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Divider
import androidx.compose.material.FloatingActionButton
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.CadenceApplication
import com.example.MainActivity
import com.example.core.model.RatingSystemMode
import com.example.core.model.RepeatModeOption
import com.example.core.util.TextNormalizer
import com.example.data.preferences.AppSettingsSnapshot
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.FocusZoomOverlayHost
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.TrackArtwork
import com.example.ui.components.cadencePressScale
import com.example.ui.components.cadenceQuickSwipeHorizontal
import com.example.ui.components.cadenceSpringBackFocusZoom
import com.example.ui.components.cleanUiTag
import com.example.ui.components.loadTrackArtworkBitmap
import com.example.ui.icons.AppIcons
import com.example.ui.theme.AdaptivePerformanceMonitor
import com.example.ui.theme.ArtworkPaletteColors
import com.example.ui.theme.COVER_THEME_DARK_MODE_L
import com.example.ui.theme.COVER_THEME_LIGHT_MODE_L
import com.example.ui.theme.CadenceMotion
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.CadenceTheme
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalRatingSystemMode
import com.example.ui.theme.MotionTier
import com.example.ui.theme.cadenceFabElevation
import com.example.ui.theme.calibrateCoverThemeColor
import com.example.ui.theme.contrastOnColor
import com.example.ui.theme.extractArtworkPalette
import com.example.ui.theme.tabular
import com.example.widget.CadenceWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LockScreenPlayerActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(false)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }

        val container = (application as CadenceApplication).container
        container.playerConnection.connect()

        setContent {
            val settings by container.settingsRepository.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettingsSnapshot())
            val playback by container.playerConnection.uiState.collectAsStateWithLifecycle()
            val lyricsState by container.lyricsSyncEngine.state.collectAsStateWithLifecycle()
            val scope = rememberCoroutineScope()
            val context = LocalContext.current

            var artworkPalette by remember { mutableStateOf<ArtworkPaletteColors?>(null) }
            val globalArtRev by com.example.ui.components.ArtworkRevisionRegistry.globalRevision.collectAsStateWithLifecycle()
            LaunchedEffect(playback.currentTrack?.id, playback.currentTrack?.artworkUri, playback.currentTrack?.dateModifiedSec, globalArtRev) {
                val track = playback.currentTrack
                artworkPalette = if (track != null) {
                    withContext(Dispatchers.IO) {
                        loadTrackArtworkBitmap(context, track.artworkUri, track.contentUri, maxDimPx = 180)?.let { bmp ->
                            val pal = extractArtworkPalette(bmp)
                            bmp.recycle()
                            pal
                        }
                    }
                } else {
                    null
                }
            }

            CadenceTheme(
                themeConfig = settings.themeConfig,
                artworkPalette = artworkPalette,
                ratingSystemMode = settings.ratingSystemMode,
                performanceMode = settings.performanceMode
            ) {
                LockScreenPlayerContent(
                    settings = settings,
                    playback = playback,
                    progressFlow = container.playerConnection.progressState,
                    activeLyricLine = if (lyricsState.trackId == playback.currentTrack?.id) lyricsState.activeLine?.text else null,
                    nextLyricLine = if (lyricsState.trackId == playback.currentTrack?.id) lyricsState.nextLine?.text else null,
                    palette = artworkPalette,
                    onTogglePlayPause = { container.playerConnection.togglePlayPause() },
                    onNext = { container.playerConnection.next() },
                    onPrevious = { container.playerConnection.previous() },
                    onSeekTo = { container.playerConnection.seekTo(it) },
                    onSeekBy = { delta -> container.playerConnection.seekBy(delta) },
                    onToggleShuffle = { container.playerConnection.toggleShuffle() },
                    onCycleRepeat = { container.playerConnection.cycleRepeatMode() },
                    onToggleFavorite = {
                        val tr = playback.currentTrack ?: return@LockScreenPlayerContent
                        val nextFav = !tr.isFavorite
                        scope.launch(Dispatchers.IO) {
                            container.database.trackDao().setFavorite(tr.id, nextFav)
                            container.playerConnection.refreshCurrentTrackFromDb(syncMediaMetadata = true)
                            CadenceWidgetUpdater.updateFavoriteState(context, tr.id, nextFav)
                        }
                    },
                    onCycleRating = {
                        val tr = playback.currentTrack ?: return@LockScreenPlayerContent
                        val nextRating = if (tr.rating >= 5) 0 else tr.rating + 1
                        scope.launch(Dispatchers.IO) {
                            container.database.trackDao().setRating(tr.id, nextRating)
                            container.playerConnection.refreshCurrentTrackFromDb(syncMediaMetadata = true)
                        }
                    },
                    onUnlockAndOpenApp = { dest ->
                        val km = getSystemService(KeyguardManager::class.java)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && km?.isKeyguardLocked == true) {
                            km.requestDismissKeyguard(
                                this@LockScreenPlayerActivity,
                                object : KeyguardManager.KeyguardDismissCallback() {
                                    override fun onDismissSucceeded() {
                                        openMainApp(dest)
                                    }

                                    override fun onDismissCancelled() = Unit
                                }
                            )
                        } else {
                            openMainApp(dest)
                        }
                    },
                    onDismiss = { dismissWithoutFade() }
                )
            }
        }
    }

    private fun openMainApp(destination: String) {
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(CadenceWidgetUpdater.EXTRA_WIDGET_DESTINATION, destination)
            }
        )
        disableTransition(isOpen = true)
        finish()
        disableTransition(isOpen = false)
    }

    private fun dismissWithoutFade() {
        finish()
        disableTransition(isOpen = false)
    }

    private fun disableTransition(isOpen: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(
                if (isOpen) OVERRIDE_TRANSITION_OPEN else OVERRIDE_TRANSITION_CLOSE,
                0,
                0
            )
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }
}

@Composable
private fun LockScreenPlayerContent(
    settings: AppSettingsSnapshot,
    playback: PlaybackUiState,
    progressFlow: StateFlow<PlaybackProgressState>,
    activeLyricLine: String?,
    nextLyricLine: String?,
    palette: ArtworkPaletteColors?,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCycleRating: () -> Unit,
    onUnlockAndOpenApp: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val ratingMode = LocalRatingSystemMode.current
    val track = playback.currentTrack

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var clockTickMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    DisposableEffect(context, lifecycleOwner) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) {
                clockTickMs = System.currentTimeMillis()
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                clockTickMs = System.currentTimeMillis()
            }
        }
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_TIME_TICK))
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    val timeText = remember(clockTickMs) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(clockTickMs))
    }
    val dateText = remember(clockTickMs) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(clockTickMs))
    }

    val animEnabled = !(ext.isLiteSpeed || ext.config.reducedMotion)
    val rawAccentColor = if (settings.themeConfig.useArtworkColors && palette != null) {
        calibrateCoverThemeColor(
            color = palette.vibrant,
            effectiveDark = ext.isDark,
            targetLightness = if (ext.isDark) COVER_THEME_DARK_MODE_L else COVER_THEME_LIGHT_MODE_L
        )
    } else {
        MaterialTheme.colors.primary
    }
    val accentColor by animateColorAsState(
        targetValue = rawAccentColor,
        animationSpec = if (animEnabled) tween(260, easing = FastOutSlowInEasing) else snap(),
        label = "lock_accent_color"
    )

    val showAmbientBackdrop = !ext.isLiteSpeed && settings.themeConfig.useArtworkColors && palette != null
    val bgSurface = MaterialTheme.colors.background
    val ambientBrush = remember(showAmbientBackdrop, palette, ext.isDark, bgSurface) {
        if (showAmbientBackdrop && palette != null) {
            val calibratedAmbient = calibrateCoverThemeColor(
                color = palette.dominant,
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

    val trackPosLabel = if (playback.queueSize > 0) {
        "${playback.currentMediaIndex + 1} / ${playback.queueSize}"
    } else ""

    var verticalSwipeAccum by remember { mutableFloatStateOf(0f) }

    FocusZoomOverlayHost(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colors.background,
            elevation = 0.dp,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { verticalSwipeAccum = 0f },
                        onVerticalDrag = { _, dragAmount -> verticalSwipeAccum += dragAmount },
                        onDragEnd = {
                            if (verticalSwipeAccum < -140f || verticalSwipeAccum > 160f) {
                                onDismiss()
                            }
                            verticalSwipeAccum = 0f
                        },
                        onDragCancel = { verticalSwipeAccum = 0f }
                    )
                }
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("lock_screen_player")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(ambientMod)
            ) {
                CadenceAdaptiveTopBar(
                    backgroundColor = Color.Transparent,
                    contentColor = MaterialTheme.colors.onBackground,
                    elevation = 0.dp,
                    minTitleWidthDp = 120.dp,
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("lock_screen_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Close Lock Screen Player"
                            )
                        }
                    },
                    title = {
                        Column(horizontalAlignment = Alignment.Start) {
                            val headerMeta = buildString {
                                append(timeText)
                                append(" • ")
                                append(dateText)
                                if (trackPosLabel.isNotBlank()) {
                                    append(" • ")
                                    append(trackPosLabel)
                                }
                            }
                            Text(
                                text = headerMeta,
                                style = MaterialTheme.typography.overline.tabular(),
                                color = ext.subtleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = cleanUiTag(track?.album?.ifBlank { track.artist } ?: "Cadence Player"),
                                style = MaterialTheme.typography.subtitle2,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable { onUnlockAndOpenApp("now_playing") }
                            )
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = { onUnlockAndOpenApp("now_playing") },
                            colors = ButtonDefaults.textButtonColors(contentColor = accentColor),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("lock_screen_open_app_btn")
                        ) {
                            Icon(AppIcons.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            SingleLineButtonLabel("OPEN", style = MaterialTheme.typography.caption, color = accentColor)
                        }
                    }
                )

                @Composable
                fun LockScreenCoverBlock(artSize: Dp) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ext.surfaceHigh,
                        elevation = if (ext.isLiteSpeed) 0.dp else 4.dp,
                        modifier = Modifier
                            .size(artSize)
                            .cadenceSpringBackFocusZoom(enabled = true, maxScale = 3.2f, allowInLiteSpeed = true)
                            .pointerInput(track?.id) {
                                detectTapGestures(
                                    onDoubleTap = { onTogglePlayPause() }
                                )
                            }
                            .cadenceQuickSwipeHorizontal(
                                enabled = true,
                                onSwipeLeft = onNext,
                                onSwipeRight = onPrevious
                            )
                    ) {
                        val motionTier = AdaptivePerformanceMonitor.resolveMotionTier(
                            isLiteSpeed = ext.isLiteSpeed,
                            reducedMotion = settings.themeConfig.reducedMotion
                        )
                        val coverDecodePx = with(LocalDensity.current) { artSize.roundToPx().coerceAtLeast(1080) }
                        if (motionTier != MotionTier.FULL || track == null) {
                            TrackArtwork(
                                artworkUri = track?.artworkUri,
                                contentUri = track?.contentUri,
                                contentDescription = track?.title ?: "No Track",
                                cornerRadius = 8.dp,
                                highRes = true,
                                maxDecodeSizePx = coverDecodePx,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AnimatedContent(
                                targetState = track,
                                contentKey = { "${it.id}_${it.artworkUri.orEmpty()}_${it.hasEmbeddedArtwork}_${it.dateModifiedSec}" },
                                transitionSpec = {
                                    CadenceMotion.artworkCrossfadeIn(motionTier)
                                        .togetherWith(CadenceMotion.artworkCrossfadeOut(motionTier))
                                },
                                label = "lock_artwork_transition",
                                modifier = Modifier.fillMaxSize()
                            ) { displayedTrack ->
                                TrackArtwork(
                                    artworkUri = displayedTrack.artworkUri,
                                    contentUri = displayedTrack.contentUri,
                                    contentDescription = displayedTrack.title,
                                    cornerRadius = 8.dp,
                                    highRes = true,
                                    maxDecodeSizePx = coverDecodePx,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                @Composable
                fun LockScreenControlsPanel(compactVertical: Boolean) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Track metadata + favorite/rating button aligned identically to NowPlayingScreen
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (track != null) cleanUiTag(track.title) else "No Track Active",
                                    style = MaterialTheme.typography.h5,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colors.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (track != null) cleanUiTag(track.artist) else "Open Cadence to start playing",
                                    style = MaterialTheme.typography.subtitle1,
                                    color = accentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (track != null && track.album.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    val cleanAlbum = cleanUiTag(track.album)
                                    Text(
                                        text = if (track.year > 0) "$cleanAlbum (${track.year})" else cleanAlbum,
                                        style = MaterialTheme.typography.body2,
                                        color = ext.subtleText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (track != null) {
                                if (ratingMode == RatingSystemMode.HEARTS) {
                                    IconButton(
                                        onClick = onToggleFavorite,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = if (track.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = if (track.isFavorite) "Remove favorite" else "Favorite",
                                            tint = if (track.isFavorite) MaterialTheme.colors.secondary else ext.subtleText,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                } else {
                                    IconButton(
                                        onClick = onCycleRating,
                                        modifier = Modifier.minimumInteractiveComponentSize()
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

                        // Technical codec strip (mirrors NowPlayingScreen)
                        if (track != null) {
                            val codecSummary = buildString {
                                append(track.format.uppercase().ifBlank { "AUDIO" })
                                if (track.bitrateKbps > 0) append(" • ${track.bitrateKbps}k")
                                if (track.sampleRateHz > 0) append(" • ${track.sampleRateHz / 1000}kHz")
                            }
                            Text(
                                text = codecSummary,
                                style = MaterialTheme.typography.overline.tabular(),
                                color = ext.subtleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Live synced lyric line preview if available
                        if (!activeLyricLine.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = ext.tonalSurface.copy(alpha = 0.72f),
                                elevation = 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onUnlockAndOpenApp("lyrics") }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = CadenceSpacing.sm, vertical = 6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            AppIcons.Lyrics,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = activeLyricLine,
                                            style = MaterialTheme.typography.body2,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (!nextLyricLine.isNullOrBlank()) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = nextLyricLine,
                                            style = MaterialTheme.typography.caption,
                                            color = ext.subtleText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(start = 20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(if (compactVertical) 8.dp else 12.dp))

                        LockScreenSeekSection(
                            progressFlow = progressFlow,
                            fallbackDurationMs = track?.durationMs ?: 0L,
                            accent = accentColor,
                            onSeekTo = onSeekTo
                        )

                        Spacer(Modifier.height(if (compactVertical) 8.dp else 14.dp))

                        // Transport row (identical spacing and sizing to NowPlayingScreen)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onToggleShuffle,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    AppIcons.Shuffle,
                                    contentDescription = "Shuffle",
                                    tint = if (playback.shuffleEnabled) accentColor else ext.subtleText,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            IconButton(
                                onClick = onPrevious,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    AppIcons.SkipPrevious,
                                    contentDescription = "Previous",
                                    tint = MaterialTheme.colors.onBackground,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            val fabScale = if (animEnabled) {
                                animateFloatAsState(
                                    targetValue = if (playback.isPlaying || playback.isBuffering) 1.04f else 1f,
                                    animationSpec = CadenceMotion.interactiveSpring(),
                                    label = "lock_play_fab_scale"
                                ).value
                            } else 1f
                            FloatingActionButton(
                                onClick = onTogglePlayPause,
                                shape = CircleShape,
                                backgroundColor = accentColor,
                                contentColor = contrastOnColor(accentColor),
                                elevation = cadenceFabElevation(defaultElevation = 4.dp, pressedElevation = 6.dp),
                                modifier = Modifier
                                    .size(if (compactVertical) 58.dp else 64.dp)
                                    .then(
                                        if (animEnabled) {
                                            Modifier.graphicsLayer {
                                                scaleX = fabScale
                                                scaleY = fabScale
                                            }
                                        } else Modifier
                                    )
                                    .testTag("lock_screen_play_pause_btn")
                            ) {
                                if (playback.isBuffering) {
                                    CircularProgressIndicator(
                                        color = contrastOnColor(accentColor),
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .testTag("lock_screen_play_buffering_spinner")
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (playback.isPlaying) AppIcons.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (playback.isPlaying) "Pause" else "Play",
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = onNext,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    AppIcons.SkipNext,
                                    contentDescription = "Next",
                                    tint = MaterialTheme.colors.onBackground,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            IconButton(
                                onClick = onCycleRepeat,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (playback.repeatMode == RepeatModeOption.ONE) AppIcons.RepeatOne else AppIcons.Repeat,
                                    contentDescription = "Repeat mode",
                                    tint = if (playback.repeatMode != RepeatModeOption.OFF) accentColor else ext.subtleText,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(if (compactVertical) 6.dp else 10.dp))

                        // Clean secondary action row matching NowPlayingScreen
                        val seekSec = settings.seekIntervalSec
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { onSeekBy(-(seekSec * 1000L)) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                colors = ButtonDefaults.textButtonColors(contentColor = ext.subtleText),
                                modifier = Modifier
                                    .weight(1f)
                                    .cadencePressScale()
                            ) {
                                Icon(AppIcons.Replay10, contentDescription = "Seek back ${seekSec}s", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                SingleLineButtonLabel("-${seekSec}s", style = MaterialTheme.typography.caption)
                            }
                            TextButton(
                                onClick = { onUnlockAndOpenApp("lyrics") },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                colors = ButtonDefaults.textButtonColors(contentColor = ext.subtleText),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(AppIcons.Lyrics, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                SingleLineButtonLabel("Lyrics", style = MaterialTheme.typography.caption)
                            }
                            TextButton(
                                onClick = onDismiss,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                colors = ButtonDefaults.textButtonColors(contentColor = ext.subtleText),
                                modifier = Modifier.weight(1f)
                            ) {
                                SingleLineButtonLabel("Dismiss", style = MaterialTheme.typography.caption)
                            }
                            TextButton(
                                onClick = { onSeekBy(seekSec * 1000L) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                colors = ButtonDefaults.textButtonColors(contentColor = ext.subtleText),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(AppIcons.Forward10, contentDescription = "Seek forward ${seekSec}s", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                SingleLineButtonLabel("+${seekSec}s", style = MaterialTheme.typography.caption)
                            }
                        }
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val isWide = maxWidth >= 640.dp && maxWidth > maxHeight
                    val isTightHeight = maxHeight < 560.dp

                    if (isWide) {
                        val artSize = min(maxWidth * 0.42f, maxHeight - CadenceSpacing.lg).coerceAtLeast(160.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xl)
                        ) {
                            LockScreenCoverBlock(artSize)
                            Box(modifier = Modifier.weight(1f)) {
                                LockScreenControlsPanel(compactVertical = true)
                            }
                        }
                    } else {
                        val maxArtW = maxWidth - (CadenceSpacing.lg * 2)
                        val maxArtH = maxHeight * if (isTightHeight) 0.38f else 0.44f
                        val artSize = min(maxArtW, maxArtH).coerceAtLeast(148.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.sm),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                LockScreenCoverBlock(artSize)
                            }
                            LockScreenControlsPanel(compactVertical = isTightHeight)
                            Spacer(Modifier.height(CadenceSpacing.xs))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LockScreenSeekSection(
    progressFlow: StateFlow<PlaybackProgressState>,
    fallbackDurationMs: Long,
    accent: Color,
    onSeekTo: (Long) -> Unit
) {
    val ext = LocalCadenceTheme.current
    val progress by progressFlow.collectAsStateWithLifecycle()
    val totalMs = (progress.durationMs.takeIf { it > 0 } ?: fallbackDurationMs).coerceAtLeast(1L)
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    val liveFraction = if (isScrubbing) scrubFraction else (progress.positionMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    val displayPosMs = if (isScrubbing) (scrubFraction * totalMs).toLong() else progress.positionMs

    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = liveFraction,
            onValueChange = {
                isScrubbing = true
                scrubFraction = it
            },
            onValueChangeFinished = {
                isScrubbing = false
                onSeekTo((scrubFraction * totalMs).toLong())
            },
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = ext.dividerColor
            )
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = TextNormalizer.formatDuration(displayPosMs),
                style = MaterialTheme.typography.overline.tabular(),
                color = ext.subtleText,
                maxLines = 1
            )
            Text(
                text = "-${TextNormalizer.formatDuration((totalMs - displayPosMs).coerceAtLeast(0L))}",
                style = MaterialTheme.typography.overline.tabular(),
                color = ext.subtleText,
                maxLines = 1
            )
        }
    }
}
