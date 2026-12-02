package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Checkbox
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Slider
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sign
import com.example.core.util.TextNormalizer
import com.example.data.db.TrackEntity
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.DragReorderHandle
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LocalGesturePrefs
import com.example.ui.components.PlaylistCollageArtwork
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.TrackArtwork
import com.example.ui.components.cadencePressScale
import com.example.ui.components.cadenceSliderDoubleTapReset
import com.example.ui.components.cleanUiTag
import com.example.ui.components.dragReorderItem
import com.example.ui.components.rememberDragReorderListState
import com.example.ui.icons.AppIcons
import com.example.player.PlaybackProgressState
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.cadenceButtonElevation
import com.example.ui.theme.cadenceSurfaceElevation
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.MainViewModel
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private fun formatPreciseClipTime(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val base = TextNormalizer.formatDuration(safe)
    val tenths = ((safe % 1000L) / 100L).toInt()
    return "$base.$tenths"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioTrimmerScreen(
    initialTrackId: Long = -1L,
    initialExternalUri: String = "",
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    BackHandler {
        viewModel.container.playerConnection.clearAbLoop()
        onBack()
    }
    DisposableEffect(Unit) {
        onDispose {
            viewModel.container.playerConnection.clearAbLoop()
        }
    }

    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()

    var selectedTrackId by rememberSaveable(initialTrackId, initialExternalUri) {
        mutableStateOf(initialTrackId.takeIf { it > 0L })
    }
    var externalTrack by remember(initialExternalUri) {
        mutableStateOf<TrackEntity?>(null)
    }
    LaunchedEffect(initialExternalUri, allTracks) {
        if (initialExternalUri.isNotBlank()) {
            val resolved = viewModel.resolveExternalTracks(listOf(Uri.parse(initialExternalUri)))
            externalTrack = resolved.firstOrNull()
        } else {
            externalTrack = null
        }
    }
    val selectedTrack = remember(selectedTrackId, externalTrack, allTracks, playback.currentTrack) {
        when {
            selectedTrackId != null -> allTracks.firstOrNull { it.id == selectedTrackId }
            externalTrack != null -> externalTrack
            else -> playback.currentTrack ?: allTracks.firstOrNull()
        }
    }
    val totalMs = (selectedTrack?.durationMs ?: 30_000L).coerceAtLeast(2_000L)
    var startMs by remember(selectedTrack?.contentUri, selectedTrack?.id, totalMs) { mutableFloatStateOf(0f) }
    var endMs by remember(selectedTrack?.contentUri, selectedTrack?.id, totalMs) {
        mutableFloatStateOf(totalMs.coerceAtMost(30_000L).coerceAtLeast(1_000L).toFloat())
    }
    var activeTuneTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Start, 1 = End
    var showTrackPicker by remember { mutableStateOf(false) }
    var pickerQuery by remember { mutableStateOf("") }
    var isExporting by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("") }

    val extension = if (selectedTrack?.format.equals("MP3", ignoreCase = true)) "mp3" else "m4a"
    val mimeType = if (extension == "mp3") "audio/mpeg" else "audio/mp4"
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(mimeType)
    ) { destUri ->
        val tr = selectedTrack ?: return@rememberLauncherForActivityResult
        if (destUri == null) return@rememberLauncherForActivityResult
        isExporting = true
        statusMessage = "Exporting trimmed clip..."
        viewModel.trimTrackSnippet(
            track = tr,
            destUri = destUri,
            startMs = startMs.toLong(),
            endMs = endMs.toLong()
        ) { _, msg ->
            isExporting = false
            statusMessage = msg
        }
    }

    if (showTrackPicker) {
        val filtered = remember(allTracks, pickerQuery) {
            val q = TextNormalizer.normalizeForSearch(pickerQuery.trim())
            if (q.isBlank()) allTracks else allTracks.filter {
                TextNormalizer.normalizeForSearch("${it.title} ${it.artist} ${it.album}").contains(q)
            }
        }
        AlertDialog(
            onDismissRequest = { showTrackPicker = false },
            title = { Text("Choose Track to Trim", style = MaterialTheme.typography.h6) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = pickerQuery,
                        onValueChange = { pickerQuery = it },
                        placeholder = { Text("Search songs...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().height(56.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.height(300.dp)) {
                        items(filtered, key = { "trim_pick_${it.id}" }, contentType = { "track_pick" }) { tr ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.container.playerConnection.clearAbLoop()
                                        selectedTrackId = tr.id
                                        showTrackPicker = false
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TrackArtwork(tr.artworkUri, tr.contentUri, tr.title, Modifier.size(40.dp), cornerRadius = 8.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cleanUiTag(tr.title), style = MaterialTheme.typography.body2, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${cleanUiTag(tr.artist)} • ${TextNormalizer.formatDuration(tr.durationMs)}",
                                        style = MaterialTheme.typography.caption.tabular(),
                                        color = ext.subtleText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Divider(color = ext.dividerColor)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTrackPicker = false }) { SingleLineButtonLabel("CLOSE") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .testTag("audio_trimmer_screen")
    ) {
        CadenceAdaptiveTopBar(
            title = {
                Text(
                    text = "Audio Trimmer",
                    style = MaterialTheme.typography.h6,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = {
                        viewModel.container.playerConnection.clearAbLoop()
                        onBack()
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )
        Divider(color = ext.dividerColor)

        if (selectedTrack == null) {
            EmptyStateView(
                title = "No Audio Tracks",
                subtitle = "Scan your library first to trim clips or ringtones.",
                icon = AppIcons.ContentCut
            )
        } else {
            val clipDurationMs = (endMs - startMs).toLong().coerceAtLeast(0L)
            val isPlayingThisTrack = playback.currentTrack?.contentUri == selectedTrack.contentUri
            val isAuditionLoopActive = isPlayingThisTrack && playback.isPlaying && playback.abLoopStartMs != null
            val barHeights = remember(selectedTrack.contentUri) {
                val baseHash = selectedTrack.contentUri.hashCode()
                List(56) { idx ->
                    val seed = abs(baseHash * 31 + idx * 17)
                    0.20f + 0.75f * abs(sin(seed * 0.37f))
                }
            }

            fun toggleSelectionPreview() {
                val pc = viewModel.container.playerConnection
                if (isAuditionLoopActive) {
                    pc.togglePlayPause()
                } else {
                    pc.auditionTrackRange(
                        track = selectedTrack,
                        startMs = startMs.toLong(),
                        endMs = endMs.toLong()
                    )
                }
            }

            val gesturePrefs = LocalGesturePrefs.current
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                // 1. Track Selector Band
                Surface(
                    color = ext.elevatedSurface,
                    elevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .cadencePressScale()
                        .clickable { showTrackPicker = true }
                        .testTag("trimmer_pick_track")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TrackArtwork(
                            artworkUri = selectedTrack.artworkUri,
                            contentUri = selectedTrack.contentUri,
                            contentDescription = selectedTrack.title,
                            cornerRadius = 8.dp,
                            modifier = Modifier.size(50.dp)
                        )
                        Spacer(Modifier.width(CadenceSpacing.md))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cleanUiTag(selectedTrack.title),
                                style = MaterialTheme.typography.subtitle1,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${cleanUiTag(selectedTrack.artist)} • ${TextNormalizer.formatDuration(selectedTrack.durationMs)} • ${selectedTrack.format}",
                                style = MaterialTheme.typography.caption.tabular(),
                                color = ext.subtleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { showTrackPicker = true },
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            SingleLineButtonLabel("CHANGE")
                        }
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)

                // 2. Interactive Waveform & Live Preview Band
                Surface(
                    color = MaterialTheme.colors.surface,
                    elevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "WAVEFORM & PREVIEW",
                                style = MaterialTheme.typography.overline,
                                color = MaterialTheme.colors.primary,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(CadenceRadius.xs),
                                color = ext.primaryContainer,
                                elevation = 0.dp
                            ) {
                                Text(
                                    text = "${formatPreciseClipTime(startMs.toLong())} – ${formatPreciseClipTime(endMs.toLong())} (${TextNormalizer.formatDuration(clipDurationMs)})",
                                    style = MaterialTheme.typography.caption.tabular(),
                                    fontWeight = FontWeight.SemiBold,
                                    color = ext.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        val activeColor = MaterialTheme.colors.primary
                        val mutedColor = ext.subtleText.copy(alpha = 0.28f)
                        val selectionFill = MaterialTheme.colors.primary.copy(alpha = 0.12f)
                        val handleColor = MaterialTheme.colors.secondary
                        val playheadColor = MaterialTheme.colors.onSurface
                        var draggingStartHandle by remember { mutableStateOf(true) }

                        Surface(
                            shape = RoundedCornerShape(CadenceRadius.sm),
                            color = ext.tonalSurface,
                            border = BorderStroke(0.5.dp, ext.subtleBorder),
                            elevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(92.dp)
                                        .padding(horizontal = 6.dp, vertical = 8.dp)
                                        .pointerInput(selectedTrack.contentUri, totalMs) {
                                            detectTapGestures { offset ->
                                                val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                val tapMs = frac * totalMs
                                                if (abs(tapMs - startMs) <= abs(tapMs - endMs)) {
                                                    startMs = tapMs.coerceAtMost(endMs - 1_000f)
                                                } else {
                                                    endMs = tapMs.coerceAtLeast(startMs + 1_000f)
                                                }
                                            }
                                        }
                                        .pointerInput(selectedTrack.contentUri, totalMs) {
                                            detectHorizontalDragGestures(
                                                onDragStart = { offset ->
                                                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                    val tapMs = frac * totalMs
                                                    draggingStartHandle = abs(tapMs - startMs) <= abs(tapMs - endMs)
                                                },
                                                onHorizontalDrag = { change, dragAmount ->
                                                    change.consume()
                                                    val deltaMs = (dragAmount / size.width.coerceAtLeast(1)) * totalMs
                                                    if (draggingStartHandle) {
                                                        startMs = (startMs + deltaMs).coerceIn(0f, endMs - 1_000f)
                                                    } else {
                                                        endMs = (endMs + deltaMs).coerceIn(startMs + 1_000f, totalMs.toFloat())
                                                    }
                                                }
                                            )
                                        }
                                ) {
                                    val startFrac = (startMs / totalMs).coerceIn(0f, 1f)
                                    val endFrac = (endMs / totalMs).coerceIn(0f, 1f)
                                    val sX = startFrac * size.width
                                    val eX = endFrac * size.width

                                    // Highlighted selection region behind bars
                                    drawRoundRect(
                                        color = selectionFill,
                                        topLeft = Offset(sX, 0f),
                                        size = Size((eX - sX).coerceAtLeast(4f), size.height),
                                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                    )

                                    val barCount = barHeights.size
                                    val slotW = size.width / barCount
                                    val barW = (slotW * 0.60f).coerceAtLeast(2f)
                                    for (i in 0 until barCount) {
                                        val f = i.toFloat() / (barCount - 1).coerceAtLeast(1)
                                        val inRange = f in startFrac..endFrac
                                        val h = size.height * 0.86f * barHeights[i]
                                        val top = (size.height - h) / 2f
                                        drawRoundRect(
                                            color = if (inRange) activeColor else mutedColor,
                                            topLeft = Offset(i * slotW + (slotW - barW) / 2f, top),
                                            size = Size(barW, h),
                                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                        )
                                    }

                                    // Start & End marker lines with handle caps
                                    drawLine(handleColor, Offset(sX, 0f), Offset(sX, size.height), strokeWidth = 3.dp.toPx())
                                    drawCircle(handleColor, radius = 5.dp.toPx(), center = Offset(sX, 5.dp.toPx()))
                                    drawLine(handleColor, Offset(eX, 0f), Offset(eX, size.height), strokeWidth = 3.dp.toPx())
                                    drawCircle(handleColor, radius = 5.dp.toPx(), center = Offset(eX, size.height - 5.dp.toPx()))
                                }

                                if (isPlayingThisTrack) {
                                    TrimmerPlayheadOverlay(
                                        progressFlow = viewModel.playbackProgress,
                                        playheadColor = playheadColor,
                                        modifier = Modifier
                                            .matchParentSize()
                                            .padding(horizontal = 6.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("0:00", style = MaterialTheme.typography.overline.tabular(), color = ext.subtleText)
                            TrimmerPlayheadLabel(
                                isPlayingThisTrack = isPlayingThisTrack,
                                isAuditionLoopActive = isAuditionLoopActive,
                                progressFlow = viewModel.playbackProgress
                            )
                            Text(TextNormalizer.formatDuration(totalMs), style = MaterialTheme.typography.overline.tabular(), color = ext.subtleText)
                        }

                        // Built-in Clip Preview Transport Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { toggleSelectionPreview() },
                                shape = MaterialTheme.shapes.small,
                                elevation = ButtonDefaults.elevation(0.dp, 0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    backgroundColor = if (isAuditionLoopActive) ext.primaryContainer else MaterialTheme.colors.primary,
                                    contentColor = if (isAuditionLoopActive) ext.onPrimaryContainer else MaterialTheme.colors.onPrimary
                                ),
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (isAuditionLoopActive) AppIcons.Pause else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                SingleLineButtonLabel(if (isAuditionLoopActive) "PAUSE PREVIEW" else "PLAY SELECTION")
                            }
                            OutlinedButton(
                                onClick = {
                                    val endPreviewStart = (endMs.toLong() - 3_000L).coerceAtLeast(startMs.toLong())
                                    viewModel.container.playerConnection.auditionTrackRange(
                                        track = selectedTrack,
                                        startMs = endPreviewStart,
                                        endMs = endMs.toLong()
                                    )
                                },
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                SingleLineButtonLabel("TEST END")
                            }
                            if (playback.abLoopStartMs != null) {
                                IconButton(
                                    onClick = {
                                        viewModel.container.playerConnection.clearAbLoop()
                                        if (playback.isPlaying) {
                                            viewModel.container.playerConnection.togglePlayPause()
                                        }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Stop loop preview", tint = ext.subtleText)
                                }
                            }
                        }

                        // Quick Length Presets
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                10_000L to "10s",
                                15_000L to "15s",
                                30_000L to "30s",
                                60_000L to "60s",
                                totalMs to "Full"
                            ).forEach { (lenMs, label) ->
                                val targetEnd = (startMs + lenMs).coerceAtMost(totalMs.toFloat())
                                val isCurrent = abs((endMs - startMs) - (targetEnd - startMs)) < 500f &&
                                    (label != "Full" || (startMs < 500f && endMs > totalMs - 500f))
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = if (isCurrent) ext.primaryContainer else ext.tonalSurface,
                                    border = null,
                                    elevation = 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable {
                                            if (label == "Full") {
                                                startMs = 0f
                                                endMs = totalMs.toFloat()
                                            } else {
                                                endMs = (startMs + lenMs).coerceIn(startMs + 1_000f, totalMs.toFloat())
                                            }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.caption.tabular(),
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isCurrent) ext.onPrimaryContainer else MaterialTheme.colors.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Divider(color = ext.dividerColor, thickness = 0.6.dp)

                // 3. Unified Start & End Fine-Tuning Band
                Surface(
                    color = MaterialTheme.colors.surface,
                    elevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                0 to "Start • ${formatPreciseClipTime(startMs.toLong())}",
                                1 to "End • ${formatPreciseClipTime(endMs.toLong())}"
                            ).forEach { (tabIdx, tabLabel) ->
                                val selected = activeTuneTab == tabIdx
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = if (selected) ext.primaryContainer else ext.tonalSurface,
                                    border = null,
                                    elevation = 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable { activeTuneTab = tabIdx }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = tabLabel,
                                            style = MaterialTheme.typography.caption.tabular(),
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) ext.onPrimaryContainer else MaterialTheme.colors.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        val isStartTab = activeTuneTab == 0
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isStartTab) "Start Position" else "End Position",
                                style = MaterialTheme.typography.subtitle2,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            if (isPlayingThisTrack) {
                                TextButton(
                                    onClick = {
                                        val pos = viewModel.playbackProgress.value.positionMs.toFloat()
                                        if (isStartTab) {
                                            startMs = pos.coerceIn(0f, endMs - 1_000f)
                                        } else {
                                            endMs = pos.coerceIn(startMs + 1_000f, totalMs.toFloat())
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    SingleLineButtonLabel("SET TO PLAYHEAD", style = MaterialTheme.typography.overline)
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .cadenceSliderDoubleTapReset(
                                    enabled = gesturePrefs.doubleTapSliderReset,
                                    hapticEnabled = gesturePrefs.hapticFeedback
                                ) {
                                    if (isStartTab) startMs = 0f else endMs = totalMs.toFloat()
                                }
                        ) {
                            if (isStartTab) {
                                Slider(
                                    value = startMs,
                                    onValueChange = { startMs = it.coerceAtMost(endMs - 1_000f) },
                                    valueRange = 0f..(totalMs - 1_000L).coerceAtLeast(1_000L).toFloat()
                                )
                            } else {
                                Slider(
                                    value = endMs,
                                    onValueChange = { endMs = it.coerceAtLeast(startMs + 1_000f) },
                                    valueRange = 1_000f..totalMs.toFloat()
                                )
                            }
                        }

                        val deltas = listOf(
                            -5_000f to "-5s",
                            -1_000f to "-1s",
                            -250f to "-0.25s",
                            250f to "+0.25s",
                            1_000f to "+1s",
                            5_000f to "+5s"
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            deltas.chunked(3).forEach { rowItems ->
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    rowItems.forEach { (delta, label) ->
                                        OutlinedButton(
                                            onClick = {
                                                if (isStartTab) {
                                                    startMs = (startMs + delta).coerceIn(0f, endMs - 1_000f)
                                                } else {
                                                    endMs = (endMs + delta).coerceIn(startMs + 1_000f, totalMs.toFloat())
                                                }
                                            },
                                            shape = MaterialTheme.shapes.small,
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                                        ) {
                                            SingleLineButtonLabel(label, style = MaterialTheme.typography.caption)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (isExporting) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                if (statusMessage.isNotBlank()) {
                    val alertScope = rememberCoroutineScope()
                    val density = LocalDensity.current
                    val dismissPx = remember(density) { with(density) { 72.dp.toPx() } }
                    var alertWidthPx by remember(statusMessage) { mutableFloatStateOf(0f) }
                    val alertOffsetX = remember(statusMessage) { Animatable(0f) }
                    val alertDragState = rememberDraggableState { delta ->
                        alertScope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                            alertOffsetX.snapTo(alertOffsetX.value + delta)
                        }
                    }
                    val alertAlpha = if (alertWidthPx > 1f) {
                        (1f - (abs(alertOffsetX.value) / (alertWidthPx * 0.72f))).coerceIn(0f, 1f)
                    } else 1f
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Surface(
                        color = ext.primaryContainer.copy(alpha = 0.35f),
                        elevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { alertWidthPx = it.width.toFloat() }
                            .draggable(
                                state = alertDragState,
                                orientation = Orientation.Horizontal,
                                onDragStopped = { velocity ->
                                    val threshold = if (alertWidthPx > 1f) minOf(dismissPx, alertWidthPx * 0.22f) else dismissPx
                                    if (abs(alertOffsetX.value) >= threshold || abs(velocity) >= 360f) {
                                        val dir = if (abs(velocity) >= 140f) sign(velocity) else sign(alertOffsetX.value).takeIf { it != 0f } ?: 1f
                                        val target = dir * (alertWidthPx.coerceAtLeast(dismissPx * 3f) + 64f)
                                        alertScope.launch {
                                            alertOffsetX.animateTo(target, tween(150, easing = FastOutSlowInEasing))
                                            statusMessage = ""
                                        }
                                    } else {
                                        alertScope.launch {
                                            alertOffsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium))
                                        }
                                    }
                                }
                            )
                            .graphicsLayer {
                                translationX = alertOffsetX.value
                                alpha = alertAlpha
                            }
                            .testTag("trimmer_status_alert_bar")
                    ) {
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.caption,
                            color = MaterialTheme.colors.primary,
                            modifier = Modifier.padding(horizontal = hPad, vertical = 10.dp)
                        )
                    }
                }
            }

            // Sticky Bottom Action Bar
            Divider(color = ext.dividerColor)
            Surface(
                color = ext.elevatedSurface,
                elevation = if (ext.isLiteSpeed) 0.dp else 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                ) {
                    OutlinedButton(
                        onClick = { toggleSelectionPreview() },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("trimmer_preview_btn")
                    ) {
                        Icon(
                            imageVector = if (isAuditionLoopActive) AppIcons.Pause else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        SingleLineButtonLabel(if (isAuditionLoopActive) "PAUSE LOOP" else "PREVIEW LOOP")
                    }
                    Button(
                        enabled = clipDurationMs >= 1_000L && !isExporting,
                        onClick = {
                            val clean = TextNormalizer.sanitizeFilename(selectedTrack.title).ifBlank { "clip" }
                            exportLauncher.launch("${clean}_clip.$extension")
                        },
                        shape = MaterialTheme.shapes.small,
                        elevation = cadenceButtonElevation(),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("trimmer_export_btn")
                    ) {
                        Icon(AppIcons.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        SingleLineButtonLabel("EXPORT .${extension.uppercase()}")
                    }
                }
            }
        }
    }
}

private data class MergerQueueItem(val uid: String, val track: TrackEntity)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioMergerScreen(
    initialTrackIds: List<Long> = emptyList(),
    initialExternalUris: List<String> = emptyList(),
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val scope = rememberCoroutineScope()

    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val playlistCoverMap by viewModel.playlistCoverMap.collectAsStateWithLifecycle()
    val queueItems by viewModel.queueItems.collectAsStateWithLifecycle()
    val mergeState by viewModel.mergeState.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()

    val queueTracks = remember(queueItems, allTracks) {
        val byId = allTracks.associateBy { it.id }
        queueItems.mapNotNull { byId[it.trackId] }
    }

    var uidSeq by remember { mutableIntStateOf(0) }
    var mergeQueue by remember { mutableStateOf<List<MergerQueueItem>>(emptyList()) }
    val resolvedSeedKey = remember(initialTrackIds, initialExternalUris) {
        "${initialTrackIds.joinToString(",")}||${initialExternalUris.joinToString("|")}"
    }
    var seededKey by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(resolvedSeedKey, allTracks) {
        if (seededKey == resolvedSeedKey) return@LaunchedEffect
        val seededTracks = mutableListOf<TrackEntity>()
        if (initialTrackIds.isNotEmpty() && allTracks.isNotEmpty()) {
            val byId = allTracks.associateBy { it.id }
            seededTracks += initialTrackIds.mapNotNull { byId[it] }
        }
        if (initialExternalUris.isNotEmpty()) {
            val parsed = initialExternalUris.mapNotNull { raw ->
                raw.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
            }
            if (parsed.isNotEmpty()) {
                seededTracks += viewModel.resolveExternalTracks(parsed)
            }
        }
        if (seededTracks.isNotEmpty()) {
            var seq = uidSeq
            mergeQueue = seededTracks.map { tr ->
                seq += 1
                MergerQueueItem(uid = "merge_${seq}_${tr.contentUri.hashCode()}", track = tr)
            }
            uidSeq = seq
            seededKey = resolvedSeedKey
        }
    }

    var showTrackPicker by remember { mutableStateOf(false) }
    var trackPickerQuery by remember { mutableStateOf("") }
    var checkedTrackIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showAlbumPicker by remember { mutableStateOf(false) }
    var albumPickerQuery by remember { mutableStateOf("") }
    var showPlaylistPicker by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val reorderState = rememberDragReorderListState(
        listState = listState,
        itemKeys = { mergeQueue.map { it.uid } },
        onMove = { from, to ->
            if (from in mergeQueue.indices && to in mergeQueue.indices && from != to) {
                val mutable = mergeQueue.toMutableList()
                val item = mutable.removeAt(from)
                mutable.add(to, item)
                mergeQueue = mutable
            }
        }
    )

    fun appendTracks(tracks: List<TrackEntity>, replace: Boolean = false) {
        if (tracks.isEmpty()) return
        var seq = uidSeq
        val added = tracks.map { tr ->
            seq += 1
            MergerQueueItem(uid = "merge_${seq}_${tr.id}", track = tr)
        }
        uidSeq = seq
        mergeQueue = if (replace) added else mergeQueue + added
    }

    val allMp3 = remember(mergeQueue) {
        mergeQueue.isNotEmpty() && mergeQueue.all { it.track.format.equals("MP3", ignoreCase = true) }
    }
    val allUniformAac = remember(mergeQueue) {
        if (mergeQueue.size < 2) false
        else {
            val first = mergeQueue.first().track
            mergeQueue.all {
                it.track.format.uppercase() in setOf("M4A", "AAC", "MP4") &&
                    it.track.sampleRateHz == first.sampleRateHz &&
                    it.track.channels == first.channels
            }
        }
    }
    val mergeExtension = if (allMp3) "mp3" else "m4a"
    val mergeMimeType = if (allMp3) "audio/mpeg" else "audio/mp4"
    val mergeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(mergeMimeType)
    ) { destUri ->
        if (destUri == null || mergeQueue.size < 2) return@rememberLauncherForActivityResult
        val tracksToMerge = mergeQueue.map { it.track }
        val outputLabel = mergeQueue.firstOrNull()?.track?.album?.takeIf { it.isNotBlank() } ?: "Merged Mix"
        viewModel.startManagedMerge(
            tracks = tracksToMerge,
            destUri = destUri,
            outputLabel = outputLabel
        )
    }

    val mergeTrackUrisSet = remember(mergeQueue) { mergeQueue.map { it.track.contentUri }.toSet() }
    val activePreviewTrack = playback.currentTrack?.takeIf { it.contentUri in mergeTrackUrisSet }
    val isPreviewPlaying = activePreviewTrack != null && playback.isPlaying

    fun previewMergeSequence(startIndex: Int = 0) {
        if (mergeQueue.isEmpty()) return
        val tracks = mergeQueue.map { it.track }
        val idx = startIndex.coerceIn(0, tracks.lastIndex)
        viewModel.container.playerConnection.clearAbLoop()
        viewModel.container.playerConnection.playTracks(tracks, idx, shuffle = false)
    }

    if (showTrackPicker) {
        val filtered = remember(allTracks, trackPickerQuery) {
            val q = TextNormalizer.normalizeForSearch(trackPickerQuery.trim())
            if (q.isBlank()) allTracks else allTracks.filter {
                TextNormalizer.normalizeForSearch("${it.title} ${it.artist} ${it.album}").contains(q)
            }
        }
        AlertDialog(
            onDismissRequest = { showTrackPicker = false },
            title = { Text("Add Tracks to Merge", style = MaterialTheme.typography.h6) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = trackPickerQuery,
                        onValueChange = { trackPickerQuery = it },
                        placeholder = { Text("Search songs...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().height(56.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.height(300.dp)) {
                        items(filtered, key = { "mp_${it.id}" }, contentType = { "track_pick" }) { tr ->
                            val checked = tr.id in checkedTrackIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        checkedTrackIds = if (checked) checkedTrackIds - tr.id else checkedTrackIds + tr.id
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        checkedTrackIds = if (checked) checkedTrackIds - tr.id else checkedTrackIds + tr.id
                                    }
                                )
                                TrackArtwork(tr.artworkUri, tr.contentUri, tr.title, Modifier.size(36.dp), cornerRadius = 8.dp)
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cleanUiTag(tr.title), style = MaterialTheme.typography.body2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${cleanUiTag(tr.artist)} • ${TextNormalizer.formatDuration(tr.durationMs)}",
                                        style = MaterialTheme.typography.caption.tabular(),
                                        color = ext.subtleText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        appendTracks(allTracks.filter { it.id in checkedTrackIds })
                        checkedTrackIds = emptySet()
                        showTrackPicker = false
                    },
                    enabled = checkedTrackIds.isNotEmpty(),
                    elevation = cadenceButtonElevation()
                ) { SingleLineButtonLabel("ADD (${checkedTrackIds.size})") }
            },
            dismissButton = {
                TextButton(onClick = {
                    checkedTrackIds = emptySet()
                    showTrackPicker = false
                }) { SingleLineButtonLabel("CANCEL") }
            }
        )
    }

    if (showAlbumPicker) {
        val filteredAlbums = remember(albums, albumPickerQuery) {
            val q = TextNormalizer.normalizeForSearch(albumPickerQuery.trim())
            if (q.isBlank()) albums else albums.filter {
                TextNormalizer.normalizeForSearch("${it.album} ${it.albumArtist}").contains(q)
            }
        }
        AlertDialog(
            onDismissRequest = { showAlbumPicker = false },
            title = { Text("Load Album to Merge", style = MaterialTheme.typography.h6) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = albumPickerQuery,
                        onValueChange = { albumPickerQuery = it },
                        placeholder = { Text("Search albums...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().height(56.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.height(300.dp)) {
                        items(filteredAlbums, key = { "ap_${it.album}_${it.albumArtist}" }, contentType = { "album_pick" }) { alb ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        scope.launch {
                                            val albumTracks = viewModel.getTracksForAlbum(alb.album, alb.albumArtist)
                                            appendTracks(albumTracks, replace = true)
                                            showAlbumPicker = false
                                        }
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TrackArtwork(
                                    artworkUri = alb.artworkUri,
                                    contentUri = alb.fallbackContentUri,
                                    contentDescription = alb.album,
                                    cornerRadius = 8.dp,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cleanUiTag(alb.album), style = MaterialTheme.typography.body2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${cleanUiTag(alb.albumArtist)} • ${alb.trackCount} tracks",
                                        style = MaterialTheme.typography.caption.tabular(),
                                        color = ext.subtleText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Divider(color = ext.dividerColor)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAlbumPicker = false }) { SingleLineButtonLabel("CLOSE") }
            }
        )
    }

    if (showPlaylistPicker) {
        AlertDialog(
            onDismissRequest = { showPlaylistPicker = false },
            title = { Text("Load Playlist to Merge", style = MaterialTheme.typography.h6) },
            text = {
                LazyColumn(modifier = Modifier.height(300.dp)) {
                    items(playlists, key = { "pl_m_${it.id}" }, contentType = { "playlist_pick" }) { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch {
                                        val plTracks = viewModel.container.database.playlistDao().getPlaylistTracksOnce(pl.id)
                                        appendTracks(plTracks, replace = true)
                                        showPlaylistPicker = false
                                    }
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlaylistCollageArtwork(
                                items = playlistCoverMap[pl.id].orEmpty(),
                                playlistName = pl.name,
                                cornerRadius = 8.dp,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cleanUiTag(pl.name), style = MaterialTheme.typography.body2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${pl.trackCount} tracks", style = MaterialTheme.typography.caption.tabular(), color = ext.subtleText)
                            }
                        }
                        Divider(color = ext.dividerColor)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPlaylistPicker = false }) { SingleLineButtonLabel("CLOSE") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .testTag("audio_merger_screen")
    ) {
        CadenceAdaptiveTopBar(
            title = {
                Text(
                    text = "Audio Merger",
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

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = CadenceSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            item(key = "merger_sources_card") {
                val combinedMs = remember(mergeQueue) { mergeQueue.sumOf { it.track.durationMs } }
                Surface(
                    color = ext.elevatedSurface,
                    elevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SOURCE TRACKS",
                                style = MaterialTheme.typography.overline,
                                color = MaterialTheme.colors.primary,
                                modifier = Modifier.weight(1f)
                            )
                            if (mergeQueue.isNotEmpty()) {
                                TextButton(
                                    onClick = { mergeQueue = emptyList() },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    SingleLineButtonLabel("CLEAR ALL", color = MaterialTheme.colors.error, style = MaterialTheme.typography.caption)
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                        ) {
                            OutlinedButton(
                                onClick = { showTrackPicker = true },
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.testTag("merger_add_tracks_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                SingleLineButtonLabel("ADD TRACKS")
                            }
                            OutlinedButton(
                                onClick = { showAlbumPicker = true },
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.testTag("merger_load_album_btn")
                            ) {
                                Icon(AppIcons.Album, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                SingleLineButtonLabel("LOAD ALBUM")
                            }
                            if (playlists.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { showPlaylistPicker = true },
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Icon(AppIcons.PlaylistPlay, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    SingleLineButtonLabel("PLAYLIST")
                                }
                            }
                            if (queueTracks.size >= 2) {
                                OutlinedButton(
                                    onClick = { appendTracks(queueTracks, replace = false) },
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Icon(AppIcons.QueueMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    SingleLineButtonLabel("ADD QUEUE")
                                }
                            }
                        }

                        if (mergeQueue.isNotEmpty()) {
                            val compatText = when {
                                allMp3 -> "Lossless direct MP3 frame join (.MP3)"
                                allUniformAac -> "Lossless AAC/M4A stream mux (.M4A)"
                                mergeQueue.size >= 2 -> "Mixed formats/rates — harmonized to 44.1kHz stereo .M4A"
                                else -> "Add 1 more track to merge"
                            }
                            Surface(
                                color = ext.primaryContainer.copy(alpha = 0.45f),
                                elevation = 0.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(CadenceSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "${mergeQueue.size} tracks • ${TextNormalizer.formatDuration(combinedMs)} • .${mergeExtension.uppercase()}",
                                                style = MaterialTheme.typography.subtitle2.tabular(),
                                                fontWeight = FontWeight.SemiBold,
                                                color = ext.onPrimaryContainer
                                            )
                                            Text(
                                                compatText,
                                                style = MaterialTheme.typography.caption,
                                                color = ext.onPrimaryContainer.copy(alpha = 0.85f)
                                            )
                                        }
                                    }

                                    // Preview Sequence Controls
                                    if (activePreviewTrack != null) {
                                        MergerPreviewProgressSection(
                                            trackTitle = cleanUiTag(activePreviewTrack.title),
                                            progressFlow = viewModel.playbackProgress
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Button(
                                            onClick = {
                                                if (activePreviewTrack != null) {
                                                    viewModel.container.playerConnection.togglePlayPause()
                                                } else {
                                                    previewMergeSequence(0)
                                                }
                                            },
                                            shape = MaterialTheme.shapes.small,
                                            elevation = ButtonDefaults.elevation(0.dp, 0.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .testTag("merger_preview_btn")
                                        ) {
                                            Icon(
                                                imageVector = if (isPreviewPlaying) AppIcons.Pause else Icons.Default.PlayArrow,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            SingleLineButtonLabel(
                                                when {
                                                    isPreviewPlaying -> "PAUSE PREVIEW"
                                                    activePreviewTrack != null -> "RESUME PREVIEW"
                                                    else -> "PREVIEW SEQUENCE"
                                                }
                                            )
                                        }
                                        if (mergeQueue.size >= 2) {
                                            OutlinedButton(
                                                onClick = {
                                                    val pc = viewModel.container.playerConnection
                                                    if (activePreviewTrack == null) {
                                                        previewMergeSequence(0)
                                                    }
                                                    val curDur = (activePreviewTrack?.durationMs
                                                        ?: mergeQueue.first().track.durationMs)
                                                    val jumpPos = (curDur - 4_000L).coerceAtLeast(0L)
                                                    pc.seekTo(jumpPos)
                                                },
                                                shape = MaterialTheme.shapes.small,
                                                modifier = Modifier.minimumInteractiveComponentSize(),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                            ) {
                                                SingleLineButtonLabel("TEST SEAM")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (mergeQueue.isEmpty()) {
                item(key = "merger_empty") {
                    EmptyStateView(
                        title = "Merge Queue Empty",
                        subtitle = "Add tracks, load a full album, or import a playlist above. Drag rows by their handle to set track order.",
                        icon = AppIcons.MergeType
                    )
                }
            } else {
                item(key = "merger_divider_top") {
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }
                item(key = "merger_order_hint") {
                    Text(
                        text = "TRACK ORDER (${mergeQueue.size}) • DRAG HANDLE TO REORDER",
                        style = MaterialTheme.typography.overline,
                        color = ext.subtleText,
                        modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                    )
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }
                itemsIndexed(mergeQueue, key = { _, it -> it.uid }, contentType = { _, _ -> "merge_track" }) { idx, item ->
                    val isTrackActive = playback.currentTrack?.contentUri == item.track.contentUri
                    val isTrackPlaying = isTrackActive && playback.isPlaying
                    Surface(
                        color = if (isTrackActive) ext.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colors.surface,
                        elevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .dragReorderItem(reorderState, item.uid)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = hPad, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                            DragReorderHandle(
                                reorderState = reorderState,
                                itemKey = item.uid,
                                contentDescription = "Drag to reorder ${item.track.title}",
                                modifier = Modifier.testTag("merger_drag_${idx}")
                            )
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.caption.tabular(),
                                fontWeight = FontWeight.SemiBold,
                                color = if (isTrackActive) MaterialTheme.colors.primary else ext.subtleText,
                                modifier = Modifier.width(22.dp)
                            )
                            TrackArtwork(
                                artworkUri = item.track.artworkUri,
                                contentUri = item.track.contentUri,
                                contentDescription = item.track.title,
                                cornerRadius = 8.dp,
                                modifier = Modifier.size(42.dp)
                            )
                            Spacer(Modifier.width(CadenceSpacing.sm))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cleanUiTag(item.track.title),
                                    style = MaterialTheme.typography.subtitle2,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isTrackActive) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${cleanUiTag(item.track.artist)} • ${TextNormalizer.formatDuration(item.track.durationMs)} • ${item.track.format}",
                                    style = MaterialTheme.typography.caption.tabular(),
                                    color = ext.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (isTrackActive) MaterialTheme.colors.primary else ext.tonalSurface,
                                elevation = 0.dp,
                                modifier = Modifier.size(36.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        if (isTrackActive) {
                                            viewModel.container.playerConnection.togglePlayPause()
                                        } else {
                                            previewMergeSequence(idx)
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Icon(
                                        imageVector = if (isTrackPlaying) AppIcons.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (isTrackPlaying) "Pause preview" else "Preview ${item.track.title}",
                                        tint = if (isTrackActive) MaterialTheme.colors.onPrimary else MaterialTheme.colors.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { mergeQueue = mergeQueue.filterNot { it.uid == item.uid } },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Remove ${item.track.title}", tint = ext.subtleText, modifier = Modifier.size(18.dp))
                            }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                        }
                    }
                }
            }
        }

        // Sticky Bottom Merge Export & Status Bar
        Divider(color = ext.dividerColor)
        Surface(
            color = ext.elevatedSurface,
            elevation = cadenceSurfaceElevation(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
            ) {
                if (mergeState.isMerging) {
                    val prog = if (mergeState.totalCount > 0) mergeState.doneCount.toFloat() / mergeState.totalCount.toFloat() else 0f
                    LinearProgressIndicator(progress = prog.coerceIn(0f, 1f), modifier = Modifier.fillMaxWidth())
                    Text(
                        "${mergeState.statusText.ifBlank { "Merging..." }} (${mergeState.doneCount.coerceAtMost(mergeState.totalCount)} / ${mergeState.totalCount})",
                        style = MaterialTheme.typography.caption.tabular(),
                        color = MaterialTheme.colors.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.cancelManagedMerge() },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("merger_cancel_btn")
                        ) {
                            SingleLineButtonLabel("CANCEL", color = MaterialTheme.colors.error)
                        }
                        OutlinedButton(
                            onClick = { viewModel.sendMergeToBackground() },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("merger_background_btn")
                        ) {
                            SingleLineButtonLabel("DO IN BACKGROUND")
                        }
                    }
                } else if (mergeState.isFinished && mergeState.statusText.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            mergeState.statusText,
                            style = MaterialTheme.typography.caption,
                            color = if (mergeState.isSuccess) MaterialTheme.colors.primary else MaterialTheme.colors.error,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.dismissMergeState() }) {
                            SingleLineButtonLabel("DISMISS")
                        }
                    }
                }

                Button(
                    onClick = {
                        val firstAlbum = mergeQueue.firstOrNull()?.track?.album?.takeIf { it.isNotBlank() }
                        val base = TextNormalizer.sanitizeFilename(firstAlbum ?: "cadence_mix").ifBlank { "cadence_mix" }
                        mergeLauncher.launch("${base}_merged.$mergeExtension")
                    },
                    enabled = mergeQueue.size >= 2 && !mergeState.isMerging,
                    shape = MaterialTheme.shapes.small,
                    elevation = cadenceButtonElevation(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("merger_export_btn")
                ) {
                    Icon(AppIcons.MergeType, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    SingleLineButtonLabel(
                        if (mergeQueue.size >= 2) "MERGE ${mergeQueue.size} TRACKS (.${mergeExtension.uppercase()})"
                        else "ADD AT LEAST 2 TRACKS TO MERGE"
                    )
                }
            }
        }
    }
}

@Composable
private fun TrimmerPlayheadOverlay(
    progressFlow: StateFlow<PlaybackProgressState>,
    playheadColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val progress by progressFlow.collectAsStateWithLifecycle()
    Canvas(modifier = modifier) {
        if (progress.durationMs > 0L) {
            val pX = (progress.positionMs.toFloat() / progress.durationMs.toFloat()).coerceIn(0f, 1f) * size.width
            drawLine(playheadColor, Offset(pX, 2.dp.toPx()), Offset(pX, size.height - 2.dp.toPx()), strokeWidth = 2.dp.toPx())
            drawCircle(playheadColor, radius = 3.5.dp.toPx(), center = Offset(pX, size.height / 2f))
        }
    }
}

@Composable
private fun TrimmerPlayheadLabel(
    isPlayingThisTrack: Boolean,
    isAuditionLoopActive: Boolean,
    progressFlow: StateFlow<PlaybackProgressState>
) {
    val ext = LocalCadenceTheme.current
    val labelText = if (isPlayingThisTrack) {
        val progress by progressFlow.collectAsStateWithLifecycle()
        "Playhead ${formatPreciseClipTime(progress.positionMs)}"
    } else {
        "Drag handles to adjust cut"
    }
    Text(
        text = labelText,
        style = MaterialTheme.typography.overline.tabular(),
        color = if (isAuditionLoopActive) MaterialTheme.colors.primary else ext.subtleText
    )
}

@Composable
private fun MergerPreviewProgressSection(
    trackTitle: String,
    progressFlow: StateFlow<PlaybackProgressState>
) {
    val ext = LocalCadenceTheme.current
    val progress by progressFlow.collectAsStateWithLifecycle()
    val frac = if (progress.durationMs > 0L) {
        (progress.positionMs.toFloat() / progress.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Previewing: $trackTitle",
                style = MaterialTheme.typography.caption,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colors.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${TextNormalizer.formatDuration(progress.positionMs)} / ${TextNormalizer.formatDuration(progress.durationMs)}",
                style = MaterialTheme.typography.caption.tabular(),
                color = ext.onPrimaryContainer
            )
        }
        LinearProgressIndicator(
            progress = frac,
            color = MaterialTheme.colors.primary,
            backgroundColor = ext.tonalSurface,
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
        )
    }
}

