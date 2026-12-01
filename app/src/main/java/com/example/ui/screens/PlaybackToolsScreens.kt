package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Divider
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.util.TextNormalizer
import com.example.player.SleepTimerMode
import com.example.player.SleepTimerState
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceStringTabStrip
import com.example.ui.components.LocalGesturePrefs
import com.example.ui.components.SettingsActionRow
import com.example.ui.components.SettingsSwitchRow
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.cadenceDoubleTapHeaderToTop
import com.example.ui.components.cadenceSliderDoubleTapReset
import com.example.ui.components.cleanUiTag
import com.example.ui.icons.AppIcons
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt

@Composable
fun PlaybackSpeedScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val track = playback.currentTrack

    val currentSpeed = (track?.perTrackSpeed ?: playback.playbackSpeed).takeIf { it > 0f } ?: settings.playbackSpeed
    val currentPitch = playback.playbackPitch.takeIf { it > 0f } ?: settings.playbackPitch

    var speed by remember(currentSpeed) { mutableFloatStateOf(currentSpeed.coerceIn(0.5f, 2.0f)) }
    var pitch by remember(currentPitch) { mutableFloatStateOf(currentPitch.coerceIn(0.6f, 1.5f)) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Speed, 1 = Pitch

    val speedPresets = remember {
        listOf(
            0.50f to "Half Speed",
            0.75f to "Relaxed",
            0.90f to "Slightly Slower",
            1.00f to "Normal (Default)",
            1.15f to "Brisk",
            1.25f to "Fast",
            1.50f to "1.5x Speed",
            1.75f to "1.75x Speed",
            2.00f to "Double Speed"
        )
    }
    val pitchPresets = remember {
        listOf(
            0.60f to "Deep",
            0.75f to "Lower",
            0.90f to "Warm",
            1.00f to "Original Key (Default)",
            1.10f to "Bright",
            1.25f to "Higher",
            1.50f to "High"
        )
    }

    fun applyGlobal(newSpeed: Float, newPitch: Float) {
        val s = ((newSpeed * 20f).roundToInt() / 20f).coerceIn(0.5f, 2.0f)
        val p = ((newPitch * 20f).roundToInt() / 20f).coerceIn(0.6f, 1.5f)
        speed = s
        pitch = p
        viewModel.container.playerConnection.setPlaybackSpeedAndPitch(s, p)
    }

    val instantTransitions = ext.isLiteSpeed || ext.config.reducedMotion

    Surface(
        color = MaterialTheme.colors.background,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("playback_speed_screen")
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
                        text = "Speed & Pitch",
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
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (abs(speed - 1.0f) > 0.015f || abs(pitch - 1.0f) > 0.015f) {
                        TextButton(
                            onClick = {
                                applyGlobal(1.0f, 1.0f)
                                if (track?.perTrackSpeed != null) {
                                    viewModel.applyPerTrackSpeed(track.id, null)
                                }
                                viewModel.showMessage("Speed and pitch reset to 1.00x.")
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("speed_reset_top_btn")
                        ) {
                            SingleLineButtonLabel("RESET 1.0x", color = MaterialTheme.colors.primary)
                        }
                    }
                }
            )
            Divider(color = ext.dividerColor, thickness = 0.6.dp)

            CadenceStringTabStrip(
                tabs = listOf(
                    "Speed • ${String.format("%.2fx", speed)}",
                    "Pitch • ${String.format("%.2fx", pitch)}"
                ),
                selectedIndex = selectedTab,
                onSelectTab = { selectedTab = it },
                tabTags = listOf("speed_tab_btn", "pitch_tab_btn"),
                tagPrefix = "speed_tab_",
                fullWidth = true
            )

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    if (instantTransitions) {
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
                label = "playback_speed_tab_content",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { activeTab ->
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = CadenceSpacing.xxl)
                ) {
                    if (track?.perTrackSpeed != null) {
                        item(key = "track_override_banner") {
                            Surface(
                                color = ext.primaryContainer.copy(alpha = 0.25f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                                ) {
                                    Icon(
                                        imageVector = AppIcons.MusicNote,
                                        contentDescription = null,
                                        tint = MaterialTheme.colors.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(CadenceSpacing.sm))
                                    Text(
                                        text = "Track override active (${String.format("%.2fx", track.perTrackSpeed)}) for ${cleanUiTag(track.title)}",
                                        style = MaterialTheme.typography.caption.tabular(),
                                        color = MaterialTheme.colors.primary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Spacer(Modifier.height(CadenceSpacing.sm))
                        }
                    }

                    if (activeTab == 0) {
                        item(key = "speed_slider_band") {
                            val speedPct = ((speed - 1.0f) * 100f).roundToInt()
                            val speedDeltaText = when {
                                speedPct == 0 -> "Normal"
                                speedPct > 0 -> "+$speedPct%"
                                else -> "$speedPct%"
                            }
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.md)
                                        .cadenceSliderDoubleTapReset(
                                            enabled = gesturePrefs.doubleTapSliderReset,
                                            hapticEnabled = gesturePrefs.hapticFeedback
                                        ) {
                                            applyGlobal(1.0f, pitch)
                                        }
                                ) {
                                    FullWidthSectionHeader("Playback Speed")
                                    Spacer(Modifier.height(CadenceSpacing.xs))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = String.format("%.2fx", speed),
                                                style = MaterialTheme.typography.h5.tabular(),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colors.primary
                                            )
                                            Text(
                                                text = "$speedDeltaText • Global playback tempo",
                                                style = MaterialTheme.typography.caption,
                                                color = ext.subtleText
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)) {
                                            OutlinedButton(
                                                onClick = { applyGlobal((speed - 0.05f).coerceAtLeast(0.5f), pitch) },
                                                enabled = speed > 0.505f,
                                                shape = RoundedCornerShape(CadenceRadius.sm),
                                                border = BorderStroke(0.8.dp, ext.subtleBorder),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) { SingleLineButtonLabel("-0.05x", style = MaterialTheme.typography.caption) }
                                            OutlinedButton(
                                                onClick = { applyGlobal((speed + 0.05f).coerceAtMost(2.0f), pitch) },
                                                enabled = speed < 1.995f,
                                                shape = RoundedCornerShape(CadenceRadius.sm),
                                                border = BorderStroke(0.8.dp, ext.subtleBorder),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) { SingleLineButtonLabel("+0.05x", style = MaterialTheme.typography.caption) }
                                        }
                                    }
                                    Spacer(Modifier.height(CadenceSpacing.xs))
                                    Slider(
                                        value = speed,
                                        onValueChange = { raw ->
                                            val stepped = ((raw * 20f).roundToInt() / 20f).coerceIn(0.5f, 2.0f)
                                            speed = stepped
                                            viewModel.container.playerConnection.setPlaybackSpeedAndPitch(stepped, pitch, persist = false)
                                        },
                                        onValueChangeFinished = {
                                            viewModel.container.playerConnection.setPlaybackSpeedAndPitch(speed, pitch, persist = true)
                                        },
                                        valueRange = 0.5f..2.0f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = MaterialTheme.colors.primary,
                                            activeTrackColor = MaterialTheme.colors.primary,
                                            inactiveTrackColor = ext.tonalSurface
                                        ),
                                        modifier = Modifier.fillMaxWidth().testTag("speed_slider")
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("0.50x", style = MaterialTheme.typography.overline.tabular(), color = ext.subtleText)
                                        Text("1.00x", style = MaterialTheme.typography.overline.tabular(), color = ext.subtleText)
                                        Text("2.00x", style = MaterialTheme.typography.overline.tabular(), color = ext.subtleText)
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Spacer(Modifier.height(CadenceSpacing.sm))
                        }

                        item(key = "speed_presets_band") {
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    FullWidthSectionHeader(
                                        "Speed Presets",
                                        Modifier.padding(start = hPad, end = hPad, top = CadenceSpacing.md, bottom = CadenceSpacing.xs)
                                    )
                                    speedPresets.forEachIndexed { idx, (presetValue, presetLabel) ->
                                        val isSelected = abs(speed - presetValue) < 0.015f
                                        if (idx > 0) {
                                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = hPad))
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .clickable {
                                                    applyGlobal(presetValue, pitch)
                                                }
                                                .padding(horizontal = hPad, vertical = 14.dp)
                                                .testTag("speed_preset_${presetValue}")
                                        ) {
                                            Text(
                                                text = String.format("%.2fx", presetValue),
                                                style = MaterialTheme.typography.subtitle1.tabular(),
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isSelected) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface,
                                                modifier = Modifier.width(68.dp)
                                            )
                                            Text(
                                                text = presetLabel,
                                                style = MaterialTheme.typography.body2,
                                                color = if (isSelected) MaterialTheme.colors.primary else ext.subtleText,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colors.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Spacer(Modifier.height(CadenceSpacing.sm))
                        }
                    } else {
                        item(key = "pitch_slider_band") {
                            val semitones = 12.0 * (ln(pitch.toDouble().coerceAtLeast(0.01)) / ln(2.0))
                            val pitchDeltaText = if (abs(semitones) < 0.08) {
                                "Original Key"
                            } else {
                                String.format("%+.1f st", semitones)
                            }
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.md)
                                        .cadenceSliderDoubleTapReset(
                                            enabled = gesturePrefs.doubleTapSliderReset,
                                            hapticEnabled = gesturePrefs.hapticFeedback
                                        ) {
                                            applyGlobal(speed, 1.0f)
                                        }
                                ) {
                                    FullWidthSectionHeader("Playback Pitch")
                                    Spacer(Modifier.height(CadenceSpacing.xs))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = String.format("%.2fx", pitch),
                                                style = MaterialTheme.typography.h5.tabular(),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colors.primary
                                            )
                                            Text(
                                                text = "$pitchDeltaText • Frequency shift",
                                                style = MaterialTheme.typography.caption,
                                                color = ext.subtleText
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)) {
                                            OutlinedButton(
                                                onClick = { applyGlobal(speed, (pitch - 0.05f).coerceAtLeast(0.6f)) },
                                                enabled = pitch > 0.605f,
                                                shape = RoundedCornerShape(CadenceRadius.sm),
                                                border = BorderStroke(0.8.dp, ext.subtleBorder),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) { SingleLineButtonLabel("-0.05x", style = MaterialTheme.typography.caption) }
                                            OutlinedButton(
                                                onClick = { applyGlobal(speed, (pitch + 0.05f).coerceAtMost(1.5f)) },
                                                enabled = pitch < 1.495f,
                                                shape = RoundedCornerShape(CadenceRadius.sm),
                                                border = BorderStroke(0.8.dp, ext.subtleBorder),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) { SingleLineButtonLabel("+0.05x", style = MaterialTheme.typography.caption) }
                                        }
                                    }
                                    Spacer(Modifier.height(CadenceSpacing.xs))
                                    Slider(
                                        value = pitch,
                                        onValueChange = { raw ->
                                            val stepped = ((raw * 20f).roundToInt() / 20f).coerceIn(0.6f, 1.5f)
                                            pitch = stepped
                                            viewModel.container.playerConnection.setPlaybackSpeedAndPitch(speed, stepped, persist = false)
                                        },
                                        onValueChangeFinished = {
                                            viewModel.container.playerConnection.setPlaybackSpeedAndPitch(speed, pitch, persist = true)
                                        },
                                        valueRange = 0.6f..1.5f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = MaterialTheme.colors.primary,
                                            activeTrackColor = MaterialTheme.colors.primary,
                                            inactiveTrackColor = ext.tonalSurface
                                        ),
                                        modifier = Modifier.fillMaxWidth().testTag("pitch_slider")
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("0.60x", style = MaterialTheme.typography.overline.tabular(), color = ext.subtleText)
                                        Text("1.00x", style = MaterialTheme.typography.overline.tabular(), color = ext.subtleText)
                                        Text("1.50x", style = MaterialTheme.typography.overline.tabular(), color = ext.subtleText)
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Spacer(Modifier.height(CadenceSpacing.sm))
                        }

                        item(key = "pitch_presets_band") {
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    FullWidthSectionHeader(
                                        "Pitch Presets",
                                        Modifier.padding(start = hPad, end = hPad, top = CadenceSpacing.md, bottom = CadenceSpacing.xs)
                                    )
                                    pitchPresets.forEachIndexed { idx, (presetValue, presetLabel) ->
                                        val isSelected = abs(pitch - presetValue) < 0.015f
                                        val st = 12.0 * (ln(presetValue.toDouble()) / ln(2.0))
                                        val stLabel = if (abs(st) < 0.08) "0 st" else String.format("%+.1f st", st)
                                        if (idx > 0) {
                                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = hPad))
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .clickable {
                                                    applyGlobal(speed, presetValue)
                                                }
                                                .padding(horizontal = hPad, vertical = 14.dp)
                                                .testTag("pitch_preset_${presetValue}")
                                        ) {
                                            Text(
                                                text = String.format("%.2fx", presetValue),
                                                style = MaterialTheme.typography.subtitle1.tabular(),
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isSelected) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface,
                                                modifier = Modifier.width(68.dp)
                                            )
                                            Text(
                                                text = "$presetLabel ($stLabel)",
                                                style = MaterialTheme.typography.body2,
                                                color = if (isSelected) MaterialTheme.colors.primary else ext.subtleText,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colors.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Spacer(Modifier.height(CadenceSpacing.sm))
                        }
                    }

                    item(key = "speed_actions_band") {
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                FullWidthSectionHeader(
                                    "Track & Reset Actions",
                                    Modifier.padding(start = hPad, end = hPad, top = CadenceSpacing.md, bottom = CadenceSpacing.xs)
                                )
                                if (track != null) {
                                    SettingsActionRow(
                                        title = "Apply Speed to Current Track Only",
                                        subtitle = "Save ${String.format("%.2fx", speed)} specifically for \"${cleanUiTag(track.title)}\"",
                                        icon = AppIcons.MusicNote,
                                        onClick = {
                                            viewModel.applyPerTrackSpeed(track.id, speed)
                                            viewModel.showMessage("Saved ${String.format("%.2fx", speed)} for this track.")
                                        },
                                        modifier = Modifier.testTag("speed_per_track_btn")
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    if (track.perTrackSpeed != null) {
                                        SettingsActionRow(
                                            title = "Clear Track Speed Override",
                                            subtitle = "Return \"${cleanUiTag(track.title)}\" to global playback speed",
                                            icon = Icons.Default.Close,
                                            onClick = {
                                                viewModel.applyPerTrackSpeed(track.id, null)
                                                viewModel.showMessage("Cleared per-track speed override.")
                                            },
                                            modifier = Modifier.testTag("speed_clear_override_btn")
                                        )
                                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    }
                                }
                                SettingsActionRow(
                                    title = "Reset Speed & Pitch to 1.00x",
                                    subtitle = "Restore standard 1.00x tempo and original key",
                                    icon = Icons.Default.Refresh,
                                    onClick = {
                                        applyGlobal(1.0f, 1.0f)
                                        if (track?.perTrackSpeed != null) {
                                            viewModel.applyPerTrackSpeed(track.id, null)
                                        }
                                        viewModel.showMessage("Playback speed and pitch reset to 1.00x.")
                                    },
                                    modifier = Modifier.testTag("speed_reset_all_row")
                                )
                            }
                        }
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    }
                }
            }
        }
    }
}

@Composable
fun SleepTimerScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val sleepState by (viewModel.container.sleepTimerController?.state
        ?: remember { kotlinx.coroutines.flow.MutableStateFlow(SleepTimerState()) }).collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Duration, 1 = Track Count
    var minutes by rememberSaveable { mutableFloatStateOf(20f) }
    var trackCount by rememberSaveable { mutableIntStateOf(3) }
    var fadeOut by remember(sleepState.fadeOutEnabled) { mutableStateOf(sleepState.fadeOutEnabled) }

    val minutePresets = remember {
        listOf(
            10 to "Quick break",
            15 to "Short session",
            30 to "Half hour",
            45 to "Three quarters of an hour",
            60 to "One full hour",
            90 to "Extended listening"
        )
    }
    val trackPresets = remember {
        listOf(
            1 to "Stop after 1 track",
            2 to "Play next 2 tracks",
            3 to "Short queue",
            5 to "Mini set",
            10 to "Album side",
            15 to "Long mix"
        )
    }

    val instantTransitions = ext.isLiteSpeed || ext.config.reducedMotion

    Surface(
        color = MaterialTheme.colors.background,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("sleep_timer_screen")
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
                        text = "Sleep Timer",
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
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (sleepState.mode != SleepTimerMode.OFF) {
                        TextButton(
                            onClick = {
                                viewModel.container.sleepTimerController?.cancel()
                                viewModel.showMessage("Sleep timer cancelled.")
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("sleep_cancel_top_btn")
                        ) {
                            SingleLineButtonLabel("CANCEL", color = MaterialTheme.colors.primary)
                        }
                    }
                }
            )
            Divider(color = ext.dividerColor, thickness = 0.6.dp)

            CadenceStringTabStrip(
                tabs = listOf("Duration (min)", "Track Count"),
                selectedIndex = selectedTab,
                onSelectTab = { selectedTab = it },
                tabTags = listOf("sleep_tab_minutes", "sleep_tab_tracks"),
                tagPrefix = "sleep_tab_",
                fullWidth = true
            )

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    if (instantTransitions) {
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
                label = "sleep_timer_tab_content",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { activeTab ->
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = CadenceSpacing.xxl)
                ) {
                    if (sleepState.mode != SleepTimerMode.OFF) {
                        item(key = "active_sleep_band") {
                            val statusText = when (sleepState.mode) {
                                SleepTimerMode.END_OF_TRACK -> "Stopping after current track"
                                SleepTimerMode.AFTER_TRACK_COUNT -> "Stopping after ${sleepState.remainingTracks} track(s)"
                                else -> "Remaining: ${TextNormalizer.formatDuration(sleepState.remainingMs)}"
                            }
                            Surface(
                                color = ext.primaryContainer.copy(alpha = 0.25f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = hPad, vertical = CadenceSpacing.md)
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Timer,
                                            contentDescription = null,
                                            tint = MaterialTheme.colors.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(Modifier.width(CadenceSpacing.md))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "ACTIVE TIMER",
                                                style = MaterialTheme.typography.overline,
                                                color = MaterialTheme.colors.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = statusText,
                                                style = MaterialTheme.typography.subtitle1.tabular(),
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colors.onSurface
                                            )
                                        }
                                    }
                                    if (sleepState.mode == SleepTimerMode.DURATION_MINUTES || sleepState.mode == SleepTimerMode.EXACT_TIME) {
                                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                        SettingsActionRow(
                                            title = "Extend by +5 Minutes",
                                            icon = AppIcons.Timer,
                                            onClick = {
                                                viewModel.container.sleepTimerController?.extendMinutes(5)
                                                viewModel.showMessage("Extended sleep timer by 5 minutes.")
                                            }
                                        )
                                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                        SettingsActionRow(
                                            title = "Extend by +15 Minutes",
                                            icon = AppIcons.Timer,
                                            onClick = {
                                                viewModel.container.sleepTimerController?.extendMinutes(15)
                                                viewModel.showMessage("Extended sleep timer by 15 minutes.")
                                            }
                                        )
                                    }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    SettingsActionRow(
                                        title = "Cancel Active Sleep Timer",
                                        icon = Icons.Default.Close,
                                        iconTint = MaterialTheme.colors.error,
                                        onClick = {
                                            viewModel.container.sleepTimerController?.cancel()
                                            viewModel.showMessage("Sleep timer cancelled.")
                                        },
                                        modifier = Modifier.testTag("sleep_cancel_active_row")
                                    )
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Spacer(Modifier.height(CadenceSpacing.sm))
                        }
                    }

                    if (activeTab == 0) {
                        item(key = "sleep_duration_custom_band") {
                            val mInt = minutes.roundToInt().coerceIn(5, 120)
                            val hrs = mInt / 60
                            val remM = mInt % 60
                            val secondaryLabel = if (hrs > 0) "${hrs}h ${remM}m • Auto-pause" else "Auto-pause"
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.md)
                                        .cadenceSliderDoubleTapReset(
                                            enabled = gesturePrefs.doubleTapSliderReset,
                                            hapticEnabled = gesturePrefs.hapticFeedback
                                        ) { minutes = 30f }
                                ) {
                                    FullWidthSectionHeader("Custom Duration")
                                    Spacer(Modifier.height(CadenceSpacing.xs))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "$mInt min",
                                                style = MaterialTheme.typography.h5.tabular(),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colors.primary
                                            )
                                            Text(
                                                text = secondaryLabel,
                                                style = MaterialTheme.typography.caption,
                                                color = ext.subtleText
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)) {
                                            OutlinedButton(
                                                onClick = { minutes = (mInt - 5).coerceAtLeast(5).toFloat() },
                                                enabled = mInt > 5,
                                                shape = RoundedCornerShape(CadenceRadius.sm),
                                                border = BorderStroke(0.8.dp, ext.subtleBorder),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) { SingleLineButtonLabel("-5m", style = MaterialTheme.typography.caption) }
                                            OutlinedButton(
                                                onClick = { minutes = (mInt + 5).coerceAtMost(120).toFloat() },
                                                enabled = mInt < 120,
                                                shape = RoundedCornerShape(CadenceRadius.sm),
                                                border = BorderStroke(0.8.dp, ext.subtleBorder),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) { SingleLineButtonLabel("+5m", style = MaterialTheme.typography.caption) }
                                        }
                                    }
                                    Spacer(Modifier.height(CadenceSpacing.xs))
                                    Slider(
                                        value = mInt.toFloat(),
                                        onValueChange = { minutes = it.roundToInt().coerceIn(5, 120).toFloat() },
                                        valueRange = 5f..120f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = MaterialTheme.colors.primary,
                                            activeTrackColor = MaterialTheme.colors.primary,
                                            inactiveTrackColor = ext.tonalSurface
                                        ),
                                        modifier = Modifier.fillMaxWidth().testTag("sleep_minutes_slider")
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("5m", style = MaterialTheme.typography.overline.tabular(), color = ext.subtleText)
                                        Text("60m", style = MaterialTheme.typography.overline.tabular(), color = ext.subtleText)
                                        Text("120m", style = MaterialTheme.typography.overline.tabular(), color = ext.subtleText)
                                    }
                                    Spacer(Modifier.height(CadenceSpacing.sm))
                                    Button(
                                        onClick = {
                                            viewModel.container.sleepTimerController?.startMinutes(mInt, fadeOut)
                                            viewModel.showMessage("Sleep timer set for $mInt minutes.")
                                        },
                                        shape = RoundedCornerShape(CadenceRadius.sm),
                                        elevation = if (ext.isLiteSpeed) ButtonDefaults.elevation(0.dp, 0.dp) else ButtonDefaults.elevation(0.dp, 2.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("sleep_start_minutes_btn")
                                    ) {
                                        SingleLineButtonLabel("START $mInt MIN TIMER")
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Spacer(Modifier.height(CadenceSpacing.sm))
                        }

                        item(key = "sleep_duration_presets_band") {
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    FullWidthSectionHeader(
                                        "Quick Duration Presets",
                                        Modifier.padding(start = hPad, end = hPad, top = CadenceSpacing.md, bottom = CadenceSpacing.xs)
                                    )
                                    minutePresets.forEachIndexed { idx, (presetMin, presetDesc) ->
                                        val isCurrent = minutes.roundToInt() == presetMin
                                        if (idx > 0) {
                                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = hPad))
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .clickable {
                                                    minutes = presetMin.toFloat()
                                                    viewModel.container.sleepTimerController?.startMinutes(presetMin, fadeOut)
                                                    viewModel.showMessage("Sleep timer set for $presetMin minutes.")
                                                }
                                                .padding(horizontal = hPad, vertical = 14.dp)
                                                .testTag("sleep_preset_${presetMin}m")
                                        ) {
                                            Text(
                                                text = "$presetMin min",
                                                style = MaterialTheme.typography.subtitle1.tabular(),
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isCurrent) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface,
                                                modifier = Modifier.width(82.dp)
                                            )
                                            Text(
                                                text = presetDesc,
                                                style = MaterialTheme.typography.body2,
                                                color = ext.subtleText,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (isCurrent) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colors.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Spacer(Modifier.height(CadenceSpacing.sm))
                        }
                    } else {
                        item(key = "sleep_tracks_custom_band") {
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.md)
                                        .cadenceSliderDoubleTapReset(
                                            enabled = gesturePrefs.doubleTapSliderReset,
                                            hapticEnabled = gesturePrefs.hapticFeedback
                                        ) { trackCount = 3 }
                                ) {
                                    FullWidthSectionHeader("Custom Track Count")
                                    Spacer(Modifier.height(CadenceSpacing.xs))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "$trackCount ${if (trackCount == 1) "Track" else "Tracks"}",
                                                style = MaterialTheme.typography.h5.tabular(),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colors.primary
                                            )
                                            Text(
                                                text = "Queue countdown",
                                                style = MaterialTheme.typography.caption,
                                                color = ext.subtleText
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)) {
                                            OutlinedButton(
                                                onClick = { if (trackCount > 1) trackCount-- },
                                                enabled = trackCount > 1,
                                                shape = RoundedCornerShape(CadenceRadius.sm),
                                                border = BorderStroke(0.8.dp, ext.subtleBorder),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) { SingleLineButtonLabel("-1", style = MaterialTheme.typography.caption) }
                                            OutlinedButton(
                                                onClick = { if (trackCount < 25) trackCount++ },
                                                enabled = trackCount < 25,
                                                shape = RoundedCornerShape(CadenceRadius.sm),
                                                border = BorderStroke(0.8.dp, ext.subtleBorder),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) { SingleLineButtonLabel("+1", style = MaterialTheme.typography.caption) }
                                        }
                                    }
                                    Spacer(Modifier.height(CadenceSpacing.xs))
                                    Slider(
                                        value = trackCount.toFloat(),
                                        onValueChange = { trackCount = it.roundToInt().coerceIn(1, 25) },
                                        valueRange = 1f..25f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = MaterialTheme.colors.primary,
                                            activeTrackColor = MaterialTheme.colors.primary,
                                            inactiveTrackColor = ext.tonalSurface
                                        ),
                                        modifier = Modifier.fillMaxWidth().testTag("sleep_tracks_slider")
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("1", style = MaterialTheme.typography.overline.tabular(), color = ext.subtleText)
                                        Text("12", style = MaterialTheme.typography.overline.tabular(), color = ext.subtleText)
                                        Text("25", style = MaterialTheme.typography.overline.tabular(), color = ext.subtleText)
                                    }
                                    Spacer(Modifier.height(CadenceSpacing.sm))
                                    Button(
                                        onClick = {
                                            viewModel.container.sleepTimerController?.startAfterTrackCount(trackCount, fadeOut)
                                            viewModel.showMessage("Stopping playback after $trackCount track(s).")
                                        },
                                        shape = RoundedCornerShape(CadenceRadius.sm),
                                        elevation = if (ext.isLiteSpeed) ButtonDefaults.elevation(0.dp, 0.dp) else ButtonDefaults.elevation(0.dp, 2.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("sleep_start_tracks_btn")
                                    ) {
                                        SingleLineButtonLabel("STOP AFTER $trackCount TRACK${if (trackCount == 1) "" else "S"}")
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Spacer(Modifier.height(CadenceSpacing.sm))
                        }

                        item(key = "sleep_tracks_presets_band") {
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    FullWidthSectionHeader(
                                        "Quick Track Presets",
                                        Modifier.padding(start = hPad, end = hPad, top = CadenceSpacing.md, bottom = CadenceSpacing.xs)
                                    )
                                    trackPresets.forEachIndexed { idx, (presetTracks, presetDesc) ->
                                        val isCurrent = trackCount == presetTracks
                                        if (idx > 0) {
                                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = hPad))
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .clickable {
                                                    trackCount = presetTracks
                                                    viewModel.container.sleepTimerController?.startAfterTrackCount(presetTracks, fadeOut)
                                                    viewModel.showMessage("Stopping playback after $presetTracks track(s).")
                                                }
                                                .padding(horizontal = hPad, vertical = 14.dp)
                                                .testTag("sleep_preset_${presetTracks}t")
                                        ) {
                                            Text(
                                                text = "$presetTracks ${if (presetTracks == 1) "track" else "tracks"}",
                                                style = MaterialTheme.typography.subtitle1.tabular(),
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isCurrent) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface,
                                                modifier = Modifier.width(92.dp)
                                            )
                                            Text(
                                                text = presetDesc,
                                                style = MaterialTheme.typography.body2,
                                                color = ext.subtleText,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (isCurrent) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colors.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Spacer(Modifier.height(CadenceSpacing.sm))
                        }
                    }

                    item(key = "sleep_options_band") {
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                FullWidthSectionHeader(
                                    "End & Fade Options",
                                    Modifier.padding(start = hPad, end = hPad, top = CadenceSpacing.md, bottom = CadenceSpacing.xs)
                                )
                                SettingsActionRow(
                                    title = "Stop After Current Track",
                                    subtitle = if (sleepState.mode == SleepTimerMode.END_OF_TRACK) {
                                        "Active • Playback pauses when current track finishes"
                                    } else {
                                        "Finish playing the current track, then pause"
                                    },
                                    icon = AppIcons.MusicNote,
                                    onClick = {
                                        viewModel.container.sleepTimerController?.startStopAfterCurrentTrack(fadeOut)
                                        viewModel.showMessage("Playback will stop after current track.")
                                    },
                                    modifier = Modifier.testTag("sleep_stop_current_btn")
                                )
                                Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                SettingsSwitchRow(
                                    title = "Gradually Fade Out Volume",
                                    subtitle = "Smoothly lower playback volume during the final 15 seconds",
                                    checked = fadeOut,
                                    horizontalPadding = hPad,
                                    icon = AppIcons.VolumeUp,
                                    onCheckedChange = { fadeOut = it }
                                )
                            }
                        }
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    }
                }
            }
        }
    }
}
