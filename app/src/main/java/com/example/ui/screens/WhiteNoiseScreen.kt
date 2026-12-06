package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Divider
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Switch
import androidx.compose.material.SwitchDefaults
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.util.TextNormalizer
import com.example.data.db.isCadenceLoopTrack
import com.example.player.WhiteNoiseCategory
import com.example.player.WhiteNoiseChannel
import com.example.player.WhiteNoiseEngine
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceFilterChip
import com.example.ui.components.CadenceStringTabStrip
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.TrackListItem
import com.example.ui.components.cadenceSliderDoubleTapReset
import com.example.ui.icons.AppIcons
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.MainViewModel
import kotlin.math.roundToInt

private fun formatTimerShort(totalSec: Long): String {
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%d:%02d".format(mins, secs)
}

private fun iconForChannel(channel: WhiteNoiseChannel): ImageVector = when (channel.category) {
    WhiteNoiseCategory.COLORS -> AppIcons.GraphicEq
    WhiteNoiseCategory.NATURE -> when (channel.id) {
        "thunder" -> AppIcons.Bolt
        "ocean" -> AppIcons.Public
        else -> AppIcons.CloudDownload
    }
    WhiteNoiseCategory.COZY -> when (channel.id) {
        "fire" -> AppIcons.Celebration
        "fan" -> AppIcons.Sync
        else -> AppIcons.History
    }
    WhiteNoiseCategory.FOCUS -> AppIcons.Hearing
}

@Composable
fun WhiteNoiseScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg

    val engine = viewModel.container.whiteNoiseEngine
    val state by engine.state.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val savedLoopTracks = remember(allTracks) {
        allTracks.filter { it.isCadenceLoopTrack() }.sortedByDescending { it.dateAddedSec }
    }

    var selectedFilterTab by remember { mutableIntStateOf(0) }
    val filterLabels = listOf("All", "Active", "Colors", "Nature", "Cozy", "Focus")

    var showSaveLoopDialog by remember { mutableStateOf(false) }
    var saveTitleInput by remember { mutableStateOf("") }
    var saveDurationSec by remember { mutableIntStateOf(30) }
    var playSavedLoopAfter by remember { mutableStateOf(true) }
    var isSavingLoop by remember { mutableStateOf(false) }

    val displayedChannels = remember(state.channels, selectedFilterTab) {
        when (selectedFilterTab) {
            1 -> state.channels.filter { it.enabled }
            2 -> state.channels.filter { it.category == WhiteNoiseCategory.COLORS }
            3 -> state.channels.filter { it.category == WhiteNoiseCategory.NATURE }
            4 -> state.channels.filter { it.category == WhiteNoiseCategory.COZY }
            5 -> state.channels.filter { it.category == WhiteNoiseCategory.FOCUS }
            else -> state.channels
        }
    }

    fun togglePlaybackSmart() {
        engine.togglePlayPause()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .testTag("white_noise_screen")
    ) {
        CadenceAdaptiveTopBar(
            backgroundColor = ext.elevatedSurface,
            elevation = 0.dp,
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("white_noise_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            title = {
                Column {
                    Text(
                        text = "White Noise",
                        style = MaterialTheme.typography.h6,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = buildString {
                        append("${state.activeChannelCount} active channel(s)")
                        if (state.remainingTimerSeconds > 0L) {
                            append(" • Timer ${formatTimerShort(state.remainingTimerSeconds)}")
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.caption.tabular(),
                        color = ext.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            actions = {
                IconButton(
                    onClick = { engine.resetToDefaultMix() },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("white_noise_reset_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reset Mix")
                }
                IconButton(
                    onClick = { engine.clearAllChannels() },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("white_noise_clear_btn")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Clear All Channels")
                }
            }
        )
        Divider(color = ext.dividerColor, thickness = 0.6.dp)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(bottom = CadenceSpacing.xxl)
        ) {
            // Full-width Master Studio Transport + Live Waveform Band (no Card boxes)
            item(key = "master_transport_band") {
                Surface(
                    color = ext.elevatedSurface,
                    elevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad, vertical = CadenceSpacing.md)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = engine.buildMixTitle(state),
                                style = MaterialTheme.typography.subtitle1,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (!state.mixWithMusic) ext.primaryContainer else ext.tonalSurface
                            ) {
                                Text(
                                    text = if (!state.mixWithMusic) "TRACK LOOP" else "LIVE MIX",
                                    style = MaterialTheme.typography.overline,
                                    fontWeight = FontWeight.Bold,
                                    color = if (!state.mixWithMusic) ext.onPrimaryContainer else ext.subtleText,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(CadenceSpacing.sm))

                        val primary = MaterialTheme.colors.primary
                        val barMuted = ext.dividerColor
                        // Live full-width stereo energy bar visualizer (matching Trimmer visual weight)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                        ) {
                            val count = state.waveformBars.size.coerceAtLeast(1)
                            val gapPx = 3.dp.toPx()
                            val barW = ((size.width - gapPx * (count - 1)) / count).coerceAtLeast(2f)
                            state.waveformBars.forEachIndexed { idx, level ->
                                val clamped = level.coerceIn(0.08f, 1f)
                                val barH = size.height * clamped
                                val x = idx * (barW + gapPx)
                                val y = (size.height - barH) * 0.5f
                                val barColor = if (state.isPlaying) {
                                    primary.copy(alpha = (0.45f + clamped * 0.55f).coerceIn(0.35f, 1f))
                                } else {
                                    barMuted
                                }
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(x, y),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
                                )
                            }
                        }

                        Spacer(Modifier.height(CadenceSpacing.sm))

                        // Built-in Trimmer-style Play/Pause + Save Loop Transport Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { togglePlaybackSmart() },
                                enabled = !state.isRenderingTrack,
                                shape = MaterialTheme.shapes.small,
                                elevation = ButtonDefaults.elevation(0.dp, 0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    backgroundColor = if (state.isPlaying) ext.primaryContainer else MaterialTheme.colors.primary,
                                    contentColor = if (state.isPlaying) ext.onPrimaryContainer else MaterialTheme.colors.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("white_noise_play_btn")
                            ) {
                                if (state.isRenderingTrack) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colors.onPrimary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (state.isPlaying) AppIcons.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (state.isPlaying) "Pause Soundscape" else "Play Soundscape",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                SingleLineButtonLabel(
                                    when {
                                        state.isRenderingTrack -> "PREPARING TRACK…"
                                        state.isPlaying && !state.mixWithMusic -> "PAUSE TRACK"
                                        state.isPlaying -> "STOP MIX"
                                        !state.mixWithMusic -> "PLAY AS TRACK"
                                        else -> "PLAY MIX"
                                    }
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    saveTitleInput = engine.buildMixTitle(state)
                                    showSaveLoopDialog = true
                                },
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("white_noise_save_btn"),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Icon(AppIcons.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                SingleLineButtonLabel("SAVE LOOP")
                            }
                            if (state.isPlaying || state.activeTrackLoopUri != null) {
                                IconButton(
                                    onClick = { engine.stop() },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("white_noise_stop_btn")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Stop soundscape", tint = ext.subtleText)
                                }
                            }
                        }

                        if (!state.statusNotice.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = state.statusNotice.orEmpty(),
                                style = MaterialTheme.typography.caption,
                                color = MaterialTheme.colors.error
                            )
                        }

                        Spacer(Modifier.height(CadenceSpacing.sm))

                        // Master Output, Tone Warmth & Stereo Width compact full-width sliders
                        MasterControlSliderRow(
                            label = "Master",
                            valueText = "${(state.masterVolume * 100f).roundToInt()}%",
                            value = state.masterVolume,
                            defaultValue = 0.72f,
                            onValueChange = { engine.setMasterVolume(it) },
                            testTag = "white_noise_master_slider"
                        )
                        MasterControlSliderRow(
                            label = "Warmth",
                            valueText = "${(state.toneWarmth * 100f).roundToInt()}%",
                            value = state.toneWarmth,
                            defaultValue = 0.55f,
                            onValueChange = { engine.setToneWarmth(it) },
                            testTag = "white_noise_tone_slider"
                        )
                        MasterControlSliderRow(
                            label = "Stereo",
                            valueText = "${(state.stereoWidth * 100f).roundToInt()}%",
                            value = state.stereoWidth,
                            defaultValue = 0.75f,
                            onValueChange = { engine.setStereoWidth(it) },
                            testTag = "white_noise_width_slider"
                        )

                        Spacer(Modifier.height(CadenceSpacing.xs))

                        // Playback Mode Switch: Loop Track (MiniPlayer) vs Mix Beneath Music
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { engine.setMixWithMusic(!state.mixWithMusic) }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AppIcons.Layers,
                                contentDescription = null,
                                tint = ext.subtleText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(CadenceSpacing.sm))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Mix beneath music playback",
                                    style = MaterialTheme.typography.body2,
                                    color = MaterialTheme.colors.onSurface
                                )
                                Text(
                                    text = if (state.mixWithMusic) {
                                        "Live synth layer running under your songs"
                                    } else {
                                        "Plays as a loop track with MiniPlayer & lockscreen controls"
                                    },
                                    style = MaterialTheme.typography.caption,
                                    color = ext.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Switch(
                                checked = state.mixWithMusic,
                                onCheckedChange = { engine.setMixWithMusic(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colors.primary)
                            )
                        }
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
            }

            // Sleep Timer Strip (Full-Width)
            item(key = "sleep_timer_strip") {
                Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = CadenceSpacing.sm)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AppIcons.Timer,
                                contentDescription = null,
                                tint = if (state.sleepTimerMinutes != null) MaterialTheme.colors.primary else ext.subtleText,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Sleep Fade Timer",
                                style = MaterialTheme.typography.caption,
                                fontWeight = FontWeight.SemiBold,
                                color = ext.subtleText
                            )
                            Spacer(Modifier.weight(1f))
                            if (state.remainingTimerSeconds > 0L) {
                                Text(
                                    text = formatTimerShort(state.remainingTimerSeconds),
                                    style = MaterialTheme.typography.caption.tabular(),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colors.primary
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        val timerOptions = listOf<Int?>(null, 15, 30, 45, 60, 90)
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = hPad),
                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                        ) {
                            items(timerOptions, key = { it ?: -1 }) { mins ->
                                val selected = state.sleepTimerMinutes == mins
                                CadenceFilterChip(
                                    label = if (mins == null) "Off" else "${mins}m",
                                    selected = selected,
                                    onClick = { engine.setSleepTimer(mins) },
                                    modifier = Modifier.testTag("white_noise_timer_${mins ?: "off"}")
                                )
                            }
                        }
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
            }

            // Presets Strip (Full-Width)
            item(key = "presets_strip") {
                Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = CadenceSpacing.sm)
                    ) {
                        Text(
                            text = "Curated Scenes",
                            style = MaterialTheme.typography.caption,
                            fontWeight = FontWeight.SemiBold,
                            color = ext.subtleText,
                            modifier = Modifier.padding(horizontal = hPad)
                        )
                        Spacer(Modifier.height(6.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = hPad),
                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                        ) {
                            items(WhiteNoiseEngine.builtInPresets, key = { it.id }) { preset ->
                                CadenceFilterChip(
                                    label = preset.name,
                                    selected = state.activePresetId == preset.id,
                                    onClick = { engine.applyPreset(preset, autoStart = true) },
                                    modifier = Modifier.testTag("white_noise_preset_${preset.id}")
                                )
                            }
                        }
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
            }

            // Category Filter Tabs
            item(key = "category_tabs") {
                CadenceStringTabStrip(
                    tabs = filterLabels,
                    selectedIndex = selectedFilterTab,
                    onSelectTab = { selectedFilterTab = it },
                    tabTags = filterLabels.map { "white_noise_tab_${it.lowercase()}" }
                )
            }

            if (displayedChannels.isEmpty()) {
                item(key = "empty_channels") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = CadenceSpacing.xxl)
                    ) {
                        EmptyStateView(
                            title = "No Active Channels",
                            subtitle = "Switch to All or tap a curated scene above to enable channels.",
                            icon = AppIcons.GraphicEq
                        )
                    }
                }
            } else {
                val dividerColor = ext.dividerColor
                val indentDp = hPad + 40.dp + CadenceSpacing.md
                itemsIndexed(
                    items = displayedChannels,
                    key = { _, ch -> ch.id }
                ) { index, channel ->
                    val rowBg = if (channel.enabled) {
                        ext.primaryContainer.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colors.surface
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(rowBg)
                            .clickable { engine.toggleChannel(channel.id) }
                            .drawBehind {
                                if (index < displayedChannels.lastIndex) {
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
                            .padding(horizontal = hPad, vertical = 10.dp)
                            .testTag("white_noise_channel_${channel.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Circular Channel Power Indicator (flush, non-card)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (channel.enabled) MaterialTheme.colors.primary.copy(alpha = 0.16f)
                                    else ext.tonalSurface
                                )
                        ) {
                            Icon(
                                imageVector = iconForChannel(channel),
                                contentDescription = channel.title,
                                tint = if (channel.enabled) MaterialTheme.colors.primary else ext.subtleText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(CadenceSpacing.md))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(min = 0.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = channel.title,
                                    style = MaterialTheme.typography.subtitle1,
                                    fontWeight = if (channel.enabled) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (channel.enabled) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (channel.enabled) "${(channel.volume * 100f).roundToInt()}%" else "OFF",
                                    style = MaterialTheme.typography.caption.tabular(),
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (channel.enabled) MaterialTheme.colors.primary else ext.subtleText
                                )
                            }
                            Text(
                                text = channel.subtitle,
                                style = MaterialTheme.typography.caption,
                                color = ext.subtleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Slider(
                                value = if (channel.enabled) channel.volume else 0f,
                                onValueChange = { engine.setChannelVolume(channel.id, it) },
                                colors = SliderDefaults.colors(
                                    thumbColor = if (channel.enabled) MaterialTheme.colors.primary else ext.subtleText,
                                    activeTrackColor = MaterialTheme.colors.primary,
                                    inactiveTrackColor = ext.dividerColor
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(30.dp)
                                    .cadenceSliderDoubleTapReset {
                                        engine.setChannelVolume(channel.id, 0.55f)
                                    }
                                    .testTag("white_noise_slider_${channel.id}")
                            )
                        }
                    }
                }
            }

            if (savedLoopTracks.isNotEmpty()) {
                item(key = "saved_loops_header") {
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Surface(color = ext.elevatedSurface, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AppIcons.RepeatOne,
                                contentDescription = null,
                                tint = MaterialTheme.colors.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Saved Library Loop Tracks (${savedLoopTracks.size})",
                                style = MaterialTheme.typography.caption,
                                fontWeight = FontWeight.SemiBold,
                                color = ext.subtleText
                            )
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }
                items(savedLoopTracks, key = { "saved_loop_${it.id}" }) { loopTrack ->
                    val isPlayingThisLoop = playback.currentTrack?.contentUri == loopTrack.contentUri && playback.isPlaying
                    var loopMenuOpen by remember(loopTrack.id) { mutableStateOf(false) }
                    Box(modifier = Modifier.fillMaxWidth()) {
                        TrackListItem(
                            track = loopTrack,
                            isPlayingCurrent = isPlayingThisLoop,
                            subtitleOverride = "${TextNormalizer.formatDuration(loopTrack.durationMs)} • Saved Loop Track",
                            statusBadge = "LOOP",
                            onClick = {
                                engine.stop()
                                viewModel.container.playerConnection.playSoundscapeLoopTrack(loopTrack, enableRepeatOne = true)
                            },
                            onMoreClick = { loopMenuOpen = true }
                        )
                        DropdownMenu(
                            expanded = loopMenuOpen,
                            onDismissRequest = { loopMenuOpen = false }
                        ) {
                            DropdownMenuItem(
                                onClick = {
                                    loopMenuOpen = false
                                    engine.stop()
                                    viewModel.container.playerConnection.playSoundscapeLoopTrack(loopTrack, enableRepeatOne = true)
                                }
                            ) {
                                Text("Play Loop")
                            }
                            DropdownMenuItem(
                                onClick = {
                                    loopMenuOpen = false
                                    viewModel.container.playerConnection.addPlayNext(listOf(loopTrack))
                                }
                            ) {
                                Text("Play Next")
                            }
                            DropdownMenuItem(
                                onClick = {
                                    loopMenuOpen = false
                                    viewModel.deleteTrack(loopTrack)
                                }
                            ) {
                                Text("Delete Loop Track", color = MaterialTheme.colors.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveLoopDialog) {
        AlertDialog(
            onDismissRequest = { if (!isSavingLoop) showSaveLoopDialog = false },
            title = { Text("Save Soundscape Loop Track") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                    Text(
                        text = "Renders a seamless stereo loop into your Cadence Library (Ambient Loops).",
                        style = MaterialTheme.typography.caption,
                        color = ext.subtleText
                    )
                    OutlinedTextField(
                        value = saveTitleInput,
                        onValueChange = { saveTitleInput = it },
                        label = { Text("Loop track title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("white_noise_save_title_input")
                    )
                    Text(
                        text = "Loop length",
                        style = MaterialTheme.typography.caption,
                        fontWeight = FontWeight.SemiBold,
                        color = ext.subtleText
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                    ) {
                        listOf(15, 30, 60, 120).forEach { sec ->
                            CadenceFilterChip(
                                label = if (sec >= 60) "${sec / 60}m" else "${sec}s",
                                selected = saveDurationSec == sec,
                                onClick = { saveDurationSec = sec }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { playSavedLoopAfter = !playSavedLoopAfter },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Play in MiniPlayer after saving",
                            style = MaterialTheme.typography.body2,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = playSavedLoopAfter,
                            onCheckedChange = { playSavedLoopAfter = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colors.primary)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSavingLoop,
                    shape = MaterialTheme.shapes.small,
                    onClick = {
                        isSavingLoop = true
                        viewModel.saveWhiteNoiseMixToLibrary(
                            title = saveTitleInput,
                            durationSec = saveDurationSec,
                            playAfterSave = playSavedLoopAfter
                        ) {
                            isSavingLoop = false
                            showSaveLoopDialog = false
                        }
                    },
                    modifier = Modifier.testTag("white_noise_save_confirm_btn")
                ) {
                    if (isSavingLoop) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colors.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    SingleLineButtonLabel(if (isSavingLoop) "SAVING…" else "SAVE TRACK")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isSavingLoop,
                    onClick = { showSaveLoopDialog = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun MasterControlSliderRow(
    label: String,
    valueText: String,
    value: Float,
    defaultValue: Float,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    val ext = LocalCadenceTheme.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.caption,
            color = ext.subtleText,
            modifier = Modifier.width(54.dp),
            maxLines = 1
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colors.primary,
                activeTrackColor = MaterialTheme.colors.primary,
                inactiveTrackColor = ext.dividerColor
            ),
            modifier = Modifier
                .weight(1f)
                .height(30.dp)
                .cadenceSliderDoubleTapReset { onValueChange(defaultValue) }
                .testTag(testTag)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = valueText,
            style = MaterialTheme.typography.caption.tabular(),
            color = MaterialTheme.colors.onSurface,
            modifier = Modifier.width(38.dp),
            maxLines = 1
        )
    }
}
