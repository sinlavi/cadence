package com.example.player

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Divider
import androidx.compose.material.FloatingActionButton
import androidx.compose.material.FloatingActionButtonDefaults
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.CadenceApplication
import com.example.MainActivity
import com.example.core.model.RepeatModeOption
import com.example.core.util.TextNormalizer
import com.example.data.db.BookmarkEntity
import com.example.data.preferences.AppSettingsSnapshot
import com.example.ui.components.ArtworkKind
import com.example.ui.components.FocusZoomOverlayHost
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.TrackArtwork
import com.example.ui.components.cadencePressScale
import com.example.ui.components.cadenceQuickSwipeVertical
import com.example.ui.components.cadenceSpringBackFocusZoom
import com.example.ui.components.cleanUiTag
import com.example.ui.components.loadTrackArtworkBitmap
import com.example.ui.icons.AppIcons
import com.example.ui.theme.ArtworkPaletteColors
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.CadenceTheme
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.cadenceButtonElevation
import com.example.ui.theme.cadenceFabElevation
import com.example.ui.theme.cadenceSurfaceElevation
import com.example.ui.theme.extractArtworkPalette
import com.example.ui.theme.tabular
import com.example.widget.CadenceWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Translucent popup mini-player activity launched when opening audio files
 * from file explorers, messaging apps, or external browsers.
 */
class PopupPlayerActivity : ComponentActivity() {

    private var activeUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val incomingUri = extractAudioUri(intent)
        if (incomingUri == null) {
            finish()
            return
        }
        activeUri = incomingUri

        val container = (application as CadenceApplication).container
        container.playerConnection.connect()

        val cached = container.settingsRepository.cachedSnapshot
        if (cached != null && !cached.openExternalAudioInPopup) {
            forwardToFullApp(incomingUri)
            return
        }

        setContent {
            val settings by container.settingsRepository.settingsFlow.collectAsStateWithLifecycle(
                initialValue = cached ?: AppSettingsSnapshot()
            )
            val playback by container.playerConnection.uiState.collectAsStateWithLifecycle()
            val context = LocalContext.current

            LaunchedEffect(activeUri) {
                val targetUri = activeUri ?: return@LaunchedEffect
                val latest = container.settingsRepository.settingsFlow.first()
                if (!latest.openExternalAudioInPopup) {
                    forwardToFullApp(targetUri)
                    return@LaunchedEffect
                }
                container.playerConnection.playExternalUri(targetUri)
            }

            var artworkPalette by remember { mutableStateOf<ArtworkPaletteColors?>(null) }
            val currentTrack = playback.currentTrack
            val globalArtRev by com.example.ui.components.ArtworkRevisionRegistry.globalRevision.collectAsStateWithLifecycle()
            LaunchedEffect(currentTrack?.contentUri, currentTrack?.artworkUri, currentTrack?.dateModifiedSec, globalArtRev, settings.themeConfig.useArtworkColors) {
                if (currentTrack != null && settings.themeConfig.useArtworkColors) {
                    artworkPalette = withContext(Dispatchers.IO) {
                        loadTrackArtworkBitmap(context, currentTrack.artworkUri, currentTrack.contentUri, maxDimPx = 128)?.let { bmp ->
                            extractArtworkPalette(bmp).also { bmp.recycle() }
                        }
                    }
                } else {
                    artworkPalette = null
                }
            }

            val trackId = currentTrack?.id ?: -1L
            val trackBookmarks by remember(trackId) {
                if (trackId > 0L) container.database.historyAndStatsDao().observeBookmarks(trackId)
                else kotlinx.coroutines.flow.flowOf(emptyList())
            }.collectAsStateWithLifecycle(initialValue = emptyList())

            CadenceTheme(
                themeConfig = settings.themeConfig,
                artworkPalette = artworkPalette,
                ratingSystemMode = settings.ratingSystemMode,
                performanceMode = settings.performanceMode
            ) {
                PopupPlayerContent(
                    track = currentTrack,
                    bookmarks = trackBookmarks,
                    externalUri = activeUri,
                    isPlaying = playback.isPlaying,
                    isBuffering = playback.isBuffering,
                    repeatMode = playback.repeatMode,
                    progressFlow = container.playerConnection.progressState,
                    fallbackDurationMs = currentTrack?.durationMs ?: 0L,
                    onTogglePlayPause = { container.playerConnection.togglePlayPause() },
                    onSeekTo = { container.playerConnection.seekTo(it) },
                    onSeekRelative = { deltaMs ->
                        val cur = container.playerConnection.progressState.value.positionMs
                        container.playerConnection.seekTo((cur + deltaMs).coerceAtLeast(0L))
                    },
                    onCycleRepeat = { container.playerConnection.cycleRepeatMode() },
                    onOpenFullPlayer = {
                        val openIntent = Intent(this@PopupPlayerActivity, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                            putExtra(CadenceWidgetUpdater.EXTRA_WIDGET_DESTINATION, "now_playing")
                        }
                        startActivity(openIntent)
                        finish()
                    },
                    onStopAndClose = {
                        if (playback.isPlaying || playback.isBuffering) {
                            container.playerConnection.togglePlayPause()
                        }
                        finish()
                    },
                    onDismiss = { finish() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val uri = extractAudioUri(intent) ?: return
        activeUri = uri
    }

    private fun extractAudioUri(intent: Intent?): Uri? {
        if (intent == null) return null
        return intent.data ?: runCatching {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
        }.getOrNull()
    }

    private fun forwardToFullApp(uri: Uri) {
        val fullIntent = Intent(this, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = uri
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(fullIntent)
        finish()
    }
}

@Composable
private fun PopupPlayerContent(
    track: com.example.data.db.TrackEntity?,
    bookmarks: List<BookmarkEntity> = emptyList(),
    externalUri: Uri?,
    isPlaying: Boolean,
    isBuffering: Boolean = false,
    repeatMode: RepeatModeOption,
    progressFlow: StateFlow<PlaybackProgressState>,
    fallbackDurationMs: Long,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekRelative: (Long) -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenFullPlayer: () -> Unit,
    onStopAndClose: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val scope = rememberCoroutineScope()

    val fallbackTitle = remember(externalUri) {
        externalUri?.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')?.ifBlank { "External Audio" }
            ?: "External Audio"
    }
    val displayTitle = cleanUiTag(track?.title?.ifBlank { fallbackTitle } ?: fallbackTitle)
    val displayArtist = cleanUiTag(track?.artist?.ifBlank { "External Audio" } ?: "External Audio")
    val metaSpecs = remember(track) {
        buildList {
            track?.format?.takeIf { it.isNotBlank() }?.let { add(it.uppercase()) }
            track?.bitrateKbps?.takeIf { it > 0 }?.let { add("${it} kbps") }
            track?.sampleRateHz?.takeIf { it > 0 }?.let {
                val khz = if (it % 1000 == 0) "${it / 1000} kHz" else "${it / 1000f} kHz"
                add(khz)
            }
        }.joinToString(" • ")
    }

    FocusZoomOverlayHost(modifier = Modifier.fillMaxSize()) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.xl),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colors.surface,
            border = BorderStroke(0.8.dp, ext.subtleBorder),
            elevation = cadenceSurfaceElevation(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp)
                .cadenceQuickSwipeVertical(
                    enabled = true,
                    onSwipeUp = onOpenFullPlayer,
                    onSwipeDown = onDismiss
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("popup_player_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.md)
            ) {
                // Header row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ext.primaryContainer,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = AppIcons.MusicNote,
                                contentDescription = null,
                                tint = ext.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Quick Popup Player",
                            style = MaterialTheme.typography.subtitle2,
                            fontWeight = FontWeight.Bold
                        )
                        if (metaSpecs.isNotBlank()) {
                            Text(
                                text = metaSpecs,
                                style = MaterialTheme.typography.caption.tabular(),
                                color = ext.subtleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onStopAndClose,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("popup_player_close_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close popup player", tint = ext.subtleText)
                    }
                }

                Spacer(Modifier.height(CadenceSpacing.md))

                // Artwork + Track details
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TrackArtwork(
                        artworkUri = track?.artworkUri,
                        contentUri = track?.contentUri ?: externalUri?.toString(),
                        contentDescription = displayTitle,
                        highRes = true,
                        cornerRadius = 14.dp,
                        placeholderKind = ArtworkKind.TRACK,
                        modifier = Modifier
                            .size(84.dp)
                            .cadenceSpringBackFocusZoom(enabled = true)
                    )
                    Spacer(Modifier.width(CadenceSpacing.md))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.subtitle1,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = displayArtist,
                            style = MaterialTheme.typography.body2,
                            color = MaterialTheme.colors.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val albumText = cleanUiTag(track?.album.orEmpty())
                        if (albumText.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = albumText,
                                style = MaterialTheme.typography.caption,
                                color = ext.subtleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(Modifier.height(CadenceSpacing.md))

                PopupSeekSection(
                    progressFlow = progressFlow,
                    fallbackDurationMs = fallbackDurationMs,
                    bookmarks = bookmarks,
                    onSeekTo = onSeekTo
                )

                Spacer(Modifier.height(CadenceSpacing.sm))

                // Playback controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onCycleRepeat,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        val icon = if (repeatMode == RepeatModeOption.ONE) AppIcons.RepeatOne else AppIcons.Repeat
                        val tint = if (repeatMode == RepeatModeOption.OFF) ext.subtleText else MaterialTheme.colors.primary
                        Icon(icon, contentDescription = "Toggle repeat", tint = tint)
                    }
                    IconButton(
                        onClick = { onSeekRelative(-10_000L) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(AppIcons.Replay10, contentDescription = "Rewind 10 seconds")
                    }
                    FloatingActionButton(
                        onClick = onTogglePlayPause,
                        backgroundColor = MaterialTheme.colors.primary,
                        contentColor = MaterialTheme.colors.onPrimary,
                        elevation = cadenceFabElevation(defaultElevation = 4.dp, pressedElevation = 4.dp),
                        modifier = Modifier
                            .size(56.dp)
                            .cadencePressScale()
                            .testTag("popup_player_play_pause")
                    ) {
                        if (isBuffering) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colors.onPrimary,
                                strokeWidth = 2.4.dp,
                                modifier = Modifier
                                    .size(24.dp)
                                    .testTag("popup_player_play_buffering_spinner")
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) AppIcons.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { onSeekRelative(10_000L) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(AppIcons.Forward10, contentDescription = "Forward 10 seconds")
                    }
                    IconButton(
                        onClick = {
                            scope.launch { onDismiss() }
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            AppIcons.PictureInPictureAlt,
                            contentDescription = "Keep playing in background",
                            tint = ext.subtleText
                        )
                    }
                }

                Spacer(Modifier.height(CadenceSpacing.md))
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                Spacer(Modifier.height(CadenceSpacing.sm))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                ) {
                    OutlinedButton(
                        onClick = onStopAndClose,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).cadencePressScale()
                    ) {
                        SingleLineButtonLabel("STOP & CLOSE")
                    }
                    Button(
                        onClick = onOpenFullPlayer,
                        elevation = cadenceButtonElevation(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .cadencePressScale()
                            .testTag("popup_player_open_full")
                    ) {
                        SingleLineButtonLabel("FULL PLAYER")
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun PopupSeekSection(
    progressFlow: StateFlow<PlaybackProgressState>,
    fallbackDurationMs: Long,
    bookmarks: List<BookmarkEntity> = emptyList(),
    onSeekTo: (Long) -> Unit
) {
    val ext = LocalCadenceTheme.current
    val progress by progressFlow.collectAsStateWithLifecycle()
    val durationMs = progress.durationMs.coerceAtLeast(fallbackDurationMs)
    val safeDuration = durationMs.coerceAtLeast(1L)
    var sliderDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val liveFraction = if (durationMs > 0L) (progress.positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f) else 0f
    val shownFraction = if (sliderDragging) dragFraction else liveFraction
    val shownPositionMs = if (sliderDragging) (dragFraction * safeDuration).toLong() else progress.positionMs
    val markerColor = ext.tertiary

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Slider(
                value = shownFraction,
                onValueChange = {
                    sliderDragging = true
                    dragFraction = it
                },
                onValueChangeFinished = {
                    if (durationMs > 0L) {
                        onSeekTo((dragFraction * safeDuration).toLong())
                    }
                    sliderDragging = false
                },
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colors.primary,
                    activeTrackColor = MaterialTheme.colors.primary,
                    inactiveTrackColor = ext.tonalSurface
                ),
                modifier = Modifier.fillMaxWidth()
            )
            if (bookmarks.isNotEmpty() && durationMs > 0L) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val thumbPadPx = 10.dp.toPx()
                    val trackWidth = (size.width - thumbPadPx * 2f).coerceAtLeast(1f)
                    val centerY = size.height * 0.5f
                    val halfTick = 5.dp.toPx()
                    val strokeW = 2.2.dp.toPx()
                    bookmarks.forEach { bm ->
                        val frac = (bm.positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                        val x = thumbPadPx + frac * trackWidth
                        drawLine(
                            color = markerColor,
                            start = Offset(x, centerY - halfTick),
                            end = Offset(x, centerY + halfTick),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = TextNormalizer.formatDuration(shownPositionMs),
                style = MaterialTheme.typography.caption.tabular(),
                color = ext.subtleText
            )
            Text(
                text = TextNormalizer.formatDuration(durationMs),
                style = MaterialTheme.typography.caption.tabular(),
                color = ext.subtleText
            )
        }
    }
}
