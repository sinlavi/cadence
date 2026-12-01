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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Divider
import androidx.compose.material.FloatingActionButton
import androidx.compose.material.FloatingActionButtonDefaults
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.minimumInteractiveComponentSize
import com.example.ui.icons.AppIcons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.CadenceApplication
import com.example.MainActivity
import com.example.core.model.RepeatModeOption
import com.example.core.model.ThemeBaseMode
import com.example.core.util.TextNormalizer
import com.example.data.preferences.AppSettingsSnapshot
import com.example.ui.components.FocusZoomOverlayHost
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.TrackArtwork
import com.example.ui.components.cadencePressScale
import com.example.ui.components.cadenceQuickDoubleTap
import com.example.ui.components.cadenceQuickSwipeHorizontal
import com.example.ui.components.cadenceSpringBackFocusZoom
import com.example.ui.components.loadTrackArtworkBitmap
import com.example.ui.theme.ArtworkPaletteColors
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.CadenceTheme
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.cadenceButtonElevation
import com.example.ui.theme.cadenceFabElevation
import com.example.ui.theme.cadenceSurfaceElevation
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
                themeConfig = settings.themeConfig.copy(baseMode = ThemeBaseMode.DARK),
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
    onUnlockAndOpenApp: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalCadenceTheme.current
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

    val backdropBrush = remember(palette) {
        val top = palette?.dominant?.copy(alpha = 0.55f) ?: Color(0xFF1B2B3C)
        val mid = Color(0xFF101822)
        val bottom = Color(0xFF0A0F16)
        Brush.verticalGradient(listOf(top, mid, bottom))
    }

    var verticalSwipeAccum by remember { mutableFloatStateOf(0f) }

    FocusZoomOverlayHost(modifier = Modifier.fillMaxSize()) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backdropBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { verticalSwipeAccum = 0f },
                    onVerticalDrag = { _, dragAmount -> verticalSwipeAccum += dragAmount },
                    onDragEnd = {
                        if (verticalSwipeAccum < -140f) {
                            onDismiss()
                        }
                        verticalSwipeAccum = 0f
                    },
                    onDragCancel = { verticalSwipeAccum = 0f }
                )
            }
            .testTag("lock_screen_player")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.md),
            contentAlignment = Alignment.Center
        ) {
            val isLandscapeSplit = maxWidth > maxHeight && maxWidth >= 560.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header: Live lock clock + dismiss
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.h4.tabular(),
                            fontWeight = FontWeight.Light,
                            color = MaterialTheme.colors.onBackground
                        )
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.caption,
                            color = ext.subtleText
                        )
                    }
                    Text(
                        text = "CADENCE LOCK",
                        style = MaterialTheme.typography.overline,
                        color = MaterialTheme.colors.primary,
                        modifier = Modifier.padding(end = CadenceSpacing.xs)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("lock_screen_close_btn")
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close Lock Screen Player",
                            tint = MaterialTheme.colors.onBackground
                        )
                    }
                }

                if (isLandscapeSplit) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xl)
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            elevation = cadenceSurfaceElevation(4.dp),
                            color = ext.surfaceHigh,
                            modifier = Modifier
                                .weight(0.42f)
                                .aspectRatio(1f)
                                .cadenceSpringBackFocusZoom(enabled = true)
                                .cadenceQuickDoubleTap(enabled = true) { onTogglePlayPause() }
                                .cadenceQuickSwipeHorizontal(
                                    enabled = true,
                                    onSwipeLeft = onNext,
                                    onSwipeRight = onPrevious
                                )
                        ) {
                            TrackArtwork(
                                artworkUri = track?.artworkUri,
                                contentUri = track?.contentUri,
                                contentDescription = track?.title ?: "No Track",
                                highRes = true,
                                cornerRadius = 8.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column(
                            modifier = Modifier.weight(0.58f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            LockScreenTrackHeader(track = track, activeLyricLine = activeLyricLine, nextLyricLine = nextLyricLine, onLyricsTap = { onUnlockAndOpenApp("lyrics") })
                            Spacer(Modifier.height(CadenceSpacing.md))
                            LockScreenTransportControls(
                                track = track,
                                playback = playback,
                                progressFlow = progressFlow,
                                seekIntervalSec = settings.seekIntervalSec,
                                onSeekTo = onSeekTo,
                                onToggleShuffle = onToggleShuffle,
                                onPrevious = onPrevious,
                                onSeekBy = onSeekBy,
                                onTogglePlayPause = onTogglePlayPause,
                                onNext = onNext,
                                onCycleRepeat = onCycleRepeat,
                                onToggleFavorite = onToggleFavorite
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            elevation = cadenceSurfaceElevation(4.dp),
                            color = ext.surfaceHigh,
                            modifier = Modifier
                                .fillMaxWidth(0.76f)
                                .widthIn(max = 310.dp)
                                .aspectRatio(1f)
                                .cadenceSpringBackFocusZoom(enabled = true)
                                .cadenceQuickDoubleTap(enabled = true) { onTogglePlayPause() }
                                .cadenceQuickSwipeHorizontal(
                                    enabled = true,
                                    onSwipeLeft = onNext,
                                    onSwipeRight = onPrevious
                                )
                        ) {
                            TrackArtwork(
                                artworkUri = track?.artworkUri,
                                contentUri = track?.contentUri,
                                contentDescription = track?.title ?: "No Track",
                                highRes = true,
                                cornerRadius = 8.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        LockScreenTrackHeader(
                            track = track,
                            activeLyricLine = activeLyricLine,
                            nextLyricLine = nextLyricLine,
                            centered = true,
                            onLyricsTap = { onUnlockAndOpenApp("lyrics") }
                        )

                        LockScreenTransportControls(
                            track = track,
                            playback = playback,
                            progressFlow = progressFlow,
                            seekIntervalSec = settings.seekIntervalSec,
                            onSeekTo = onSeekTo,
                            onToggleShuffle = onToggleShuffle,
                            onPrevious = onPrevious,
                            onSeekBy = onSeekBy,
                            onTogglePlayPause = onTogglePlayPause,
                            onNext = onNext,
                            onCycleRepeat = onCycleRepeat,
                            onToggleFavorite = onToggleFavorite
                        )
                    }
                }

                // Material 2 footer actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = CadenceSpacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        colors = ButtonDefaults.textButtonColors(contentColor = ext.subtleText),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        SingleLineButtonLabel("DISMISS", style = MaterialTheme.typography.button)
                    }
                    Button(
                        onClick = { onUnlockAndOpenApp("now_playing") },
                        shape = MaterialTheme.shapes.small,
                        elevation = cadenceButtonElevation(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).testTag("lock_screen_open_app_btn")
                    ) {
                        Icon(AppIcons.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        SingleLineButtonLabel("OPEN APP", style = MaterialTheme.typography.button)
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun LockScreenTrackHeader(
    track: com.example.data.db.TrackEntity?,
    activeLyricLine: String?,
    nextLyricLine: String?,
    centered: Boolean = false,
    onLyricsTap: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val align = if (centered) TextAlign.Center else TextAlign.Start
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    ) {
        Text(
            text = track?.title ?: "No Track Active",
            style = MaterialTheme.typography.h6,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colors.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = align
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = track?.artist ?: "Open Cadence to start playing",
            style = MaterialTheme.typography.subtitle1,
            color = MaterialTheme.colors.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = align
        )
        if (track != null && track.album.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = track.album,
                style = MaterialTheme.typography.body2,
                color = ext.subtleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = align
            )
        }
        if (!activeLyricLine.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Divider(color = ext.dividerColor)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onLyricsTap)
                    .padding(vertical = 8.dp),
                horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(AppIcons.MusicNote, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = activeLyricLine,
                        style = MaterialTheme.typography.body2,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colors.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = align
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
                        textAlign = align
                    )
                }
            }
            Divider(color = ext.dividerColor)
        }
    }
}

@Composable
private fun LockScreenSeekSection(
    progressFlow: StateFlow<PlaybackProgressState>,
    fallbackDurationMs: Long,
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
                thumbColor = MaterialTheme.colors.primary,
                activeTrackColor = MaterialTheme.colors.primary,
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
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.caption.tabular(),
                color = ext.subtleText
            )
            Text(
                text = TextNormalizer.formatDuration(totalMs),
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.caption.tabular(),
                color = ext.subtleText
            )
        }
    }
}

@Composable
private fun LockScreenTransportControls(
    track: com.example.data.db.TrackEntity?,
    playback: PlaybackUiState,
    progressFlow: StateFlow<PlaybackProgressState>,
    seekIntervalSec: Int,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    Column(modifier = Modifier.fillMaxWidth()) {
        LockScreenSeekSection(
            progressFlow = progressFlow,
            fallbackDurationMs = track?.durationMs ?: 0L,
            onSeekTo = onSeekTo
        )
        Spacer(Modifier.height(CadenceSpacing.sm))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggleShuffle, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(
                    AppIcons.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (playback.shuffleEnabled) MaterialTheme.colors.primary else ext.subtleText
                )
            }
            IconButton(onClick = onPrevious, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(AppIcons.SkipPrevious, contentDescription = "Previous", tint = MaterialTheme.colors.onBackground, modifier = Modifier.size(30.dp))
            }
            FloatingActionButton(
                onClick = onTogglePlayPause,
                shape = CircleShape,
                backgroundColor = MaterialTheme.colors.primary,
                contentColor = MaterialTheme.colors.onPrimary,
                elevation = cadenceFabElevation(defaultElevation = 2.dp, pressedElevation = 4.dp),
                modifier = Modifier.size(62.dp).cadencePressScale().testTag("lock_screen_play_pause_btn")
            ) {
                if (playback.isBuffering) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colors.onPrimary,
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
            IconButton(onClick = onNext, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(AppIcons.SkipNext, contentDescription = "Next", tint = MaterialTheme.colors.onBackground, modifier = Modifier.size(30.dp))
            }
            IconButton(onClick = onCycleRepeat, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(
                    imageVector = if (playback.repeatMode == RepeatModeOption.ONE) AppIcons.RepeatOne else AppIcons.Repeat,
                    contentDescription = "Repeat mode",
                    tint = if (playback.repeatMode != RepeatModeOption.OFF) MaterialTheme.colors.primary else ext.subtleText
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onSeekBy(-(seekIntervalSec * 1000L)) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(AppIcons.Replay10, contentDescription = "Seek back ${seekIntervalSec}s", tint = ext.subtleText)
            }
            IconButton(onClick = onToggleFavorite, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(
                    imageVector = if (track?.isFavorite == true) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Toggle Favorite",
                    tint = if (track?.isFavorite == true) MaterialTheme.colors.primary else ext.subtleText
                )
            }
            Text(
                text = if (playback.queueSize > 0) "${playback.currentMediaIndex + 1} / ${playback.queueSize}" else "--",
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.caption.tabular(),
                color = ext.subtleText,
                fontSize = 11.sp
            )
            IconButton(onClick = { onSeekBy(seekIntervalSec * 1000L) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(AppIcons.Forward10, contentDescription = "Seek forward ${seekIntervalSec}s", tint = ext.subtleText)
            }
        }
    }
}
