package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Divider
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.player.WhiteNoiseEngine
import com.example.player.WhiteNoiseLayerId
import com.example.player.WhiteNoisePreset
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.LocalGesturePrefs
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.cadenceDoubleTapHeaderToTop
import com.example.ui.components.cadencePressScale
import com.example.ui.components.cadenceQuickDoubleTap
import com.example.ui.components.cadenceSliderDoubleTapReset
import com.example.ui.icons.AppIcons
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.cadenceButtonElevation
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.MainViewModel
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WhiteNoiseScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val config by viewModel.whiteNoiseConfig.collectAsStateWithLifecycle()
    val selectedPresetId by viewModel.selectedWhiteNoisePresetId.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isWhiteNoiseGenerating.collectAsStateWithLifecycle()
    val isDirty by viewModel.isWhiteNoiseDirty.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()

    val isWhiteNoiseActiveTrack = playback.currentTrack?.id == WhiteNoiseEngine.PREVIEW_TRACK_ID
    val isPlayingWhiteNoise = isWhiteNoiseActiveTrack && playback.isPlaying
    val hasSound = WhiteNoiseEngine.hasActiveSound(config)
    val activeLayersCount = config.layers.values.count { it > 0.01f }
    val customPresets = settings.savedWhiteNoisePresets

    var showSavePresetDialog by rememberSaveable { mutableStateOf(false) }
    var presetNameDraft by rememberSaveable { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<WhiteNoisePreset?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var duplicateTarget by remember { mutableStateOf<WhiteNoisePreset?>(null) }
    var duplicateDraft by remember { mutableStateOf("") }

    var showSaveLoopDialog by rememberSaveable { mutableStateOf(false) }
    var saveLoopTitleInput by rememberSaveable { mutableStateOf(config.presetName) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .testTag("white_noise_screen")
    ) {
        CadenceAdaptiveTopBar(
            elevation = 0.dp,
            modifier = Modifier.cadenceDoubleTapHeaderToTop(
                enabled = gesturePrefs.doubleTapHeaderScrollTop,
                hapticEnabled = gesturePrefs.hapticFeedback
            ) { scope.launch { scrollState.scrollTo(0) } },
            title = {
                Text(
                    text = "White Noise",
                    style = MaterialTheme.typography.h6,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("white_noise_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(
                    onClick = {
                        presetNameDraft = if (config.presetName.isBlank() || config.presetName == "Custom Mix") {
                            "Custom Mix ${customPresets.size + 1}"
                        } else {
                            "${config.presetName} Mix"
                        }
                        showSavePresetDialog = true
                    },
                    enabled = hasSound,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("white_noise_save_preset_button")
                ) {
                    Icon(
                        imageVector = AppIcons.Save,
                        contentDescription = "Save soundscape preset",
                        tint = if (hasSound) MaterialTheme.colors.onSurface else ext.subtleText
                    )
                }
                IconButton(
                    onClick = { viewModel.playOrToggleWhiteNoise(forceRender = isDirty) },
                    enabled = hasSound && !isGenerating,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("white_noise_top_play_button")
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colors.primary
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlayingWhiteNoise) AppIcons.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlayingWhiteNoise) "Pause white noise" else "Play white noise",
                            tint = if (isPlayingWhiteNoise) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface
                        )
                    }
                }
            }
        )
        Divider(color = ext.dividerColor, thickness = 0.6.dp)

        if (isGenerating) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = CadenceSpacing.xxl)
        ) {
            // Equalizer-style Full-Width Ambient Status Strip
            Surface(color = ext.elevatedSurface, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AppIcons.GraphicEq,
                            contentDescription = null,
                            tint = if (isPlayingWhiteNoise) MaterialTheme.colors.primary else ext.subtleText
                        )
                        Spacer(Modifier.width(CadenceSpacing.sm))
                        Text(
                            text = config.presetName.ifBlank { "Custom Soundscape" },
                            style = MaterialTheme.typography.subtitle1,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "$activeLayersCount active",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.caption.tabular(),
                            color = if (activeLayersCount > 0) MaterialTheme.colors.primary else ext.subtleText
                        )
                    }
                    Spacer(Modifier.height(CadenceSpacing.xs))
                    Text(
                        text = if (isPlayingWhiteNoise) {
                            if (isDirty) "Mix modified • Tap Play or Apply to refresh looping stream."
                            else "Playing via Mini Player in seamless loop • Tap slider labels to toggle layers."
                        } else {
                            "Ambient Synth Engine Ready • Plays in Mini Player or saves as a reusable preset & library loop."
                        },
                        style = MaterialTheme.typography.caption.tabular(),
                        color = ext.subtleText
                    )
                    if (isDirty && isWhiteNoiseActiveTrack) {
                        Spacer(Modifier.height(CadenceSpacing.sm))
                        OutlinedButton(
                            onClick = { viewModel.playOrToggleWhiteNoise(forceRender = true) },
                            enabled = hasSound && !isGenerating,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colors.primary),
                            modifier = Modifier.fillMaxWidth().testTag("white_noise_apply_live_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel("Apply Changes to Playing Loop")
                        }
                    }
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)

            // Theme-Style Presets Card Grid Section
            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(top = CadenceSpacing.md, bottom = CadenceSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FullWidthSectionHeader(
                            "Presets & Custom Mixes",
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                presetNameDraft = if (config.presetName.isBlank() || config.presetName == "Custom Mix") {
                                    "Custom Mix ${customPresets.size + 1}"
                                } else {
                                    "${config.presetName} Mix"
                                }
                                showSavePresetDialog = true
                            },
                            enabled = hasSound,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .cadencePressScale()
                                .testTag("white_noise_save_preset_cta")
                        ) {
                            SingleLineButtonLabel("SAVE CURRENT", style = MaterialTheme.typography.overline)
                        }
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = hPad),
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                        modifier = Modifier.testTag("white_noise_presets_row")
                    ) {
                        // User-created custom presets first (mirroring UnifiedThemesSection)
                        items(customPresets, key = { "custom_${it.id}" }) { preset ->
                            val selected = selectedPresetId == preset.id ||
                                (selectedPresetId == null &&
                                    config.presetName.equals(preset.name, ignoreCase = true) &&
                                    config.layers == preset.config.layers)
                            var menuOpen by remember(preset.id) { mutableStateOf(false) }

                            Box {
                                WhiteNoisePresetCard(
                                    preset = preset,
                                    selected = selected,
                                    isCustom = true,
                                    onClick = { viewModel.applyWhiteNoisePreset(preset) },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        menuOpen = true
                                    },
                                    onMoreClick = { menuOpen = true },
                                    modifier = Modifier.testTag("white_noise_custom_preset_${preset.id}")
                                )
                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = { menuOpen = false }
                                ) {
                                    DropdownMenuItem(onClick = {
                                        menuOpen = false
                                        viewModel.applyWhiteNoisePreset(preset)
                                    }) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Text("Apply Preset")
                                    }
                                    DropdownMenuItem(onClick = {
                                        menuOpen = false
                                        renameDraft = preset.name
                                        renameTarget = preset
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Text("Rename Preset")
                                    }
                                    DropdownMenuItem(
                                        enabled = hasSound,
                                        onClick = {
                                            menuOpen = false
                                            viewModel.overwriteCustomWhiteNoisePreset(preset.id)
                                        }
                                    ) {
                                        Icon(AppIcons.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Text("Update with Current Mix")
                                    }
                                    DropdownMenuItem(onClick = {
                                        menuOpen = false
                                        duplicateDraft = "${preset.name} Copy"
                                        duplicateTarget = preset
                                    }) {
                                        Icon(AppIcons.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Text("Duplicate Preset")
                                    }
                                    Divider(color = ext.dividerColor)
                                    DropdownMenuItem(onClick = {
                                        menuOpen = false
                                        viewModel.deleteCustomWhiteNoisePreset(preset.id)
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colors.error, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Text("Delete Preset", color = MaterialTheme.colors.error)
                                    }
                                }
                            }
                        }

                        // Built-in curated presets after custom presets
                        items(WhiteNoiseEngine.BuiltInPresets, key = { "builtin_${it.id}" }) { preset ->
                            val selected = selectedPresetId == preset.id ||
                                (selectedPresetId == null && config.presetName.equals(preset.name, ignoreCase = true) && config.layers == preset.config.layers)
                            var menuOpen by remember(preset.id) { mutableStateOf(false) }

                            Box {
                                WhiteNoisePresetCard(
                                    preset = preset,
                                    selected = selected,
                                    isCustom = false,
                                    onClick = { viewModel.applyWhiteNoisePreset(preset) },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        menuOpen = true
                                    },
                                    onMoreClick = { menuOpen = true },
                                    modifier = Modifier.testTag("white_noise_preset_${preset.id}")
                                )
                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = { menuOpen = false }
                                ) {
                                    DropdownMenuItem(onClick = {
                                        menuOpen = false
                                        viewModel.applyWhiteNoisePreset(preset)
                                    }) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Text("Apply Preset")
                                    }
                                    DropdownMenuItem(onClick = {
                                        menuOpen = false
                                        duplicateDraft = "${preset.name} Custom"
                                        duplicateTarget = preset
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
            Divider(color = ext.dividerColor, thickness = 0.6.dp)

            // Equalizer-Style Compact Sound Layer Mixer Section
            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FullWidthSectionHeader(
                            "Sound Layers • ${config.presetName.ifBlank { "Custom Mix" }}",
                            modifier = Modifier
                                .weight(1f)
                                .cadenceQuickDoubleTap(
                                    enabled = gesturePrefs.doubleTapSliderReset && activeLayersCount > 0,
                                    hapticEnabled = gesturePrefs.hapticFeedback
                                ) {
                                    viewModel.updateWhiteNoiseConfig { it.copy(presetName = "Custom Mix", layers = emptyMap()) }
                                    viewModel.showMessage("Sound layers cleared")
                                }
                        )
                        if (activeLayersCount > 0) {
                            TextButton(
                                onClick = {
                                    viewModel.updateWhiteNoiseConfig {
                                        it.copy(presetName = "Custom Mix", layers = emptyMap())
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .cadencePressScale()
                                    .testTag("white_noise_clear_layers")
                            ) {
                                SingleLineButtonLabel("ZERO ALL", style = MaterialTheme.typography.overline)
                            }
                        }
                    }
                    Spacer(Modifier.height(CadenceSpacing.xs))

                    WhiteNoiseLayerId.entries.forEach { layer ->
                        val level = (config.layers[layer] ?: 0f).coerceIn(0f, 1f)
                        val pct = (level * 100f).roundToInt()
                        val isActive = level > 0.01f
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .cadenceSliderDoubleTapReset(
                                    enabled = gesturePrefs.doubleTapSliderReset && isActive,
                                    hapticEnabled = gesturePrefs.hapticFeedback
                                ) {
                                    viewModel.updateWhiteNoiseConfig { cur ->
                                        val updated = cur.layers.toMutableMap().apply { remove(layer) }
                                        cur.copy(presetName = "Custom Mix", layers = updated)
                                    }
                                }
                                .testTag("white_noise_layer_${layer.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .width(116.dp)
                                    .clip(RoundedCornerShape(CadenceRadius.xs))
                                    .clickable {
                                        val nextLevel = if (isActive) 0f else 0.55f
                                        viewModel.updateWhiteNoiseConfig { cur ->
                                            val updated = cur.layers.toMutableMap()
                                            if (nextLevel <= 0f) updated.remove(layer) else updated[layer] = nextLevel
                                            cur.copy(presetName = "Custom Mix", layers = updated)
                                        }
                                    }
                                    .padding(vertical = 8.dp, horizontal = 2.dp)
                            ) {
                                Icon(
                                    imageVector = whiteNoiseLayerIcon(layer),
                                    contentDescription = layer.title,
                                    tint = if (isActive) MaterialTheme.colors.primary else ext.subtleText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = shortLayerLabel(layer),
                                    style = MaterialTheme.typography.caption,
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isActive) MaterialTheme.colors.onSurface else ext.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Slider(
                                value = level,
                                onValueChange = { next ->
                                    viewModel.updateWhiteNoiseConfig { cur ->
                                        val updated = cur.layers.toMutableMap()
                                        if (next <= 0.01f) updated.remove(layer) else updated[layer] = next
                                        cur.copy(presetName = "Custom Mix", layers = updated)
                                    }
                                },
                                valueRange = 0f..1f,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$pct%",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.caption.tabular(),
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isActive) MaterialTheme.colors.primary else ext.subtleText,
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                modifier = Modifier.width(44.dp)
                            )
                        }
                    }
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)

            // Equalizer-Style Sound Enhancements & Library Loop Export Section
            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    FullWidthSectionHeader(
                        "Acoustic Shaping & Library Loop",
                        modifier = Modifier.padding(
                            start = hPad,
                            end = hPad,
                            top = CadenceSpacing.md,
                            bottom = CadenceSpacing.xs
                        )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad, vertical = CadenceSpacing.xs)
                            .cadenceSliderDoubleTapReset(
                                enabled = gesturePrefs.doubleTapSliderReset,
                                hapticEnabled = gesturePrefs.hapticFeedback
                            ) {
                                viewModel.updateWhiteNoiseConfig { it.copy(warmthCutoff = 0.62f) }
                            }
                    ) {
                        Text(
                            text = "Tone Warmth (Low-Pass): ${(config.warmthCutoff * 100f).roundToInt()}% bright",
                            style = MaterialTheme.typography.caption.tabular()
                        )
                        Slider(
                            value = config.warmthCutoff,
                            onValueChange = { v -> viewModel.updateWhiteNoiseConfig { it.copy(warmthCutoff = v) } },
                            valueRange = 0.1f..1f
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad, vertical = CadenceSpacing.xs)
                            .cadenceSliderDoubleTapReset(
                                enabled = gesturePrefs.doubleTapSliderReset,
                                hapticEnabled = gesturePrefs.hapticFeedback
                            ) {
                                viewModel.updateWhiteNoiseConfig { it.copy(modulationDepth = 0.18f) }
                            }
                    ) {
                        Text(
                            text = "Breathing Wave Swell: ${(config.modulationDepth * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.caption.tabular()
                        )
                        Slider(
                            value = config.modulationDepth,
                            onValueChange = { v -> viewModel.updateWhiteNoiseConfig { it.copy(modulationDepth = v) } },
                            valueRange = 0f..0.65f
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad, vertical = CadenceSpacing.xs)
                            .cadenceSliderDoubleTapReset(
                                enabled = gesturePrefs.doubleTapSliderReset,
                                hapticEnabled = gesturePrefs.hapticFeedback
                            ) {
                                viewModel.updateWhiteNoiseConfig { it.copy(masterGain = 0.85f) }
                            }
                    ) {
                        Text(
                            text = "Master Output Level: ${(config.masterGain * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.caption.tabular()
                        )
                        Slider(
                            value = config.masterGain,
                            onValueChange = { v -> viewModel.updateWhiteNoiseConfig { it.copy(masterGain = v) } },
                            valueRange = 0.2f..1.1f
                        )
                    }

                    Spacer(Modifier.height(CadenceSpacing.sm))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                    ) {
                        OutlinedButton(
                            onClick = {
                                presetNameDraft = if (config.presetName.isBlank() || config.presetName == "Custom Mix") {
                                    "Custom Mix ${customPresets.size + 1}"
                                } else {
                                    "${config.presetName} Mix"
                                }
                                showSavePresetDialog = true
                            },
                            enabled = hasSound && !isGenerating,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colors.primary),
                            modifier = Modifier
                                .weight(1f)
                                .cadencePressScale()
                                .testTag("white_noise_save_preset_bottom_btn")
                        ) {
                            Icon(AppIcons.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel("Save Preset")
                        }
                        Button(
                            onClick = {
                                saveLoopTitleInput = config.presetName.ifBlank { "White Noise Loop" }
                                showSaveLoopDialog = true
                            },
                            enabled = hasSound && !isGenerating,
                            elevation = cadenceButtonElevation(),
                            colors = ButtonDefaults.buttonColors(
                                backgroundColor = MaterialTheme.colors.primary,
                                contentColor = MaterialTheme.colors.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1.25f)
                                .cadencePressScale()
                                .testTag("white_noise_save_loop_cta")
                        ) {
                            Icon(AppIcons.AllInclusive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel("Save Library Loop")
                        }
                    }
                    Spacer(Modifier.height(CadenceSpacing.xs))
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
        }
    }

    if (showSavePresetDialog) {
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            title = { Text("Save Soundscape Preset", style = MaterialTheme.typography.h6) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Saves all current layer sliders and acoustic shaping as a reusable preset card in Presets & Custom Mixes.",
                        style = MaterialTheme.typography.caption,
                        color = ext.subtleText
                    )
                    OutlinedTextField(
                        value = presetNameDraft,
                        onValueChange = { presetNameDraft = it },
                        label = { Text("Preset Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("white_noise_preset_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = presetNameDraft.trim().isNotBlank(),
                    elevation = cadenceButtonElevation(),
                    onClick = {
                        viewModel.saveCustomWhiteNoisePreset(presetNameDraft.trim())
                        showSavePresetDialog = false
                    }
                ) { SingleLineButtonLabel("SAVE PRESET") }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) { SingleLineButtonLabel("CANCEL") }
            }
        )
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Preset", style = MaterialTheme.typography.h6) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    label = { Text("Preset name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = renameDraft.trim().isNotBlank(),
                    elevation = cadenceButtonElevation(),
                    onClick = {
                        viewModel.renameCustomWhiteNoisePreset(target.id, renameDraft.trim())
                        renameTarget = null
                    }
                ) { SingleLineButtonLabel("RENAME") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { SingleLineButtonLabel("CANCEL") }
            }
        )
    }

    duplicateTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { duplicateTarget = null },
            title = { Text("Save Preset Copy", style = MaterialTheme.typography.h6) },
            text = {
                OutlinedTextField(
                    value = duplicateDraft,
                    onValueChange = { duplicateDraft = it },
                    label = { Text("New preset name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = duplicateDraft.trim().isNotBlank(),
                    elevation = cadenceButtonElevation(),
                    onClick = {
                        viewModel.saveCustomWhiteNoisePreset(duplicateDraft.trim(), target.config)
                        duplicateTarget = null
                    }
                ) { SingleLineButtonLabel("SAVE COPY") }
            },
            dismissButton = {
                TextButton(onClick = { duplicateTarget = null }) { SingleLineButtonLabel("CANCEL") }
            }
        )
    }

    if (showSaveLoopDialog) {
        AlertDialog(
            onDismissRequest = { showSaveLoopDialog = false },
            title = { Text("Save White Noise Loop Track", style = MaterialTheme.typography.h6) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Renders a seamless 45-second WAV loop into Music/Cadence Loops and adds it directly to your Library under \"Cadence Loops\".",
                        style = MaterialTheme.typography.caption,
                        color = ext.subtleText
                    )
                    OutlinedTextField(
                        value = saveLoopTitleInput,
                        onValueChange = { saveLoopTitleInput = it },
                        label = { Text("Track Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("white_noise_save_title_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = saveLoopTitleInput.trim().isNotBlank(),
                    elevation = cadenceButtonElevation(),
                    onClick = {
                        val titleToSave = saveLoopTitleInput.trim().ifBlank { "White Noise Loop" }
                        showSaveLoopDialog = false
                        viewModel.saveWhiteNoiseLoopTrack(titleToSave)
                    }
                ) {
                    SingleLineButtonLabel("SAVE TRACK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveLoopDialog = false }) {
                    SingleLineButtonLabel("CANCEL")
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WhiteNoisePresetCard(
    preset: WhiteNoisePreset,
    selected: Boolean,
    isCustom: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val topLayers = remember(preset) {
        preset.config.layers.entries
            .filter { it.value > 0.01f }
            .sortedByDescending { it.value }
            .take(3)
    }
    Surface(
        shape = RoundedCornerShape(CadenceRadius.sm),
        color = if (selected) ext.primaryContainer else ext.elevatedSurface,
        border = BorderStroke(
            if (selected) 1.5.dp else 0.7.dp,
            if (selected) MaterialTheme.colors.primary else ext.subtleBorder
        ),
        elevation = 0.dp,
        modifier = modifier
            .width(164.dp)
            .clip(RoundedCornerShape(CadenceRadius.sm))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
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
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                topLayers.forEachIndexed { idx, (layerId, _) ->
                    val swatchColor = layerAccentColor(
                        layer = layerId,
                        primary = MaterialTheme.colors.primary,
                        secondary = MaterialTheme.colors.secondary,
                        index = idx
                    )
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(0.6.dp, ext.subtleBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = whiteNoiseLayerIcon(layerId),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
                if (topLayers.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(ext.subtleText.copy(alpha = 0.3f))
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = onMoreClick,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Preset actions for ${preset.name}",
                        tint = ext.subtleText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(Modifier.height(CadenceSpacing.xs))
            Text(
                text = preset.name,
                style = MaterialTheme.typography.subtitle2,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) ext.onPrimaryContainer else MaterialTheme.colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 6.dp)
            )
            Text(
                text = if (isCustom) "Custom • ${preset.subtitle}" else preset.subtitle,
                style = MaterialTheme.typography.caption,
                color = if (selected) ext.onPrimaryContainer.copy(alpha = 0.8f) else ext.subtleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 6.dp)
            )
        }
    }
}

private fun shortLayerLabel(layer: WhiteNoiseLayerId): String = when (layer) {
    WhiteNoiseLayerId.WHITE -> "White Noise"
    WhiteNoiseLayerId.PINK -> "Pink Noise"
    WhiteNoiseLayerId.BROWN -> "Brown Noise"
    WhiteNoiseLayerId.RAIN -> "Soft Rain"
    WhiteNoiseLayerId.OCEAN -> "Ocean Surf"
    WhiteNoiseLayerId.BREEZE -> "Night Breeze"
    WhiteNoiseLayerId.FAN -> "Cabin Fan"
    WhiteNoiseLayerId.DRONE -> "Sub Drone"
}

private fun layerAccentColor(
    layer: WhiteNoiseLayerId,
    primary: Color,
    secondary: Color,
    index: Int
): Color = when (index) {
    0 -> primary
    1 -> secondary
    else -> when (layer) {
        WhiteNoiseLayerId.BROWN, WhiteNoiseLayerId.DRONE -> Color(0xFF8D6E63)
        WhiteNoiseLayerId.RAIN, WhiteNoiseLayerId.OCEAN -> Color(0xFF0288D1)
        WhiteNoiseLayerId.BREEZE -> Color(0xFF26A69A)
        WhiteNoiseLayerId.FAN -> Color(0xFF5C6BC0)
        WhiteNoiseLayerId.PINK -> Color(0xFFEC407A)
        WhiteNoiseLayerId.WHITE -> Color(0xFF78909C)
    }
}

private fun whiteNoiseLayerIcon(layer: WhiteNoiseLayerId): ImageVector = when (layer) {
    WhiteNoiseLayerId.WHITE -> AppIcons.GraphicEq
    WhiteNoiseLayerId.PINK -> AppIcons.Waves
    WhiteNoiseLayerId.BROWN -> AppIcons.Spa
    WhiteNoiseLayerId.RAIN -> AppIcons.WaterDrop
    WhiteNoiseLayerId.OCEAN -> AppIcons.Waves
    WhiteNoiseLayerId.BREEZE -> AppIcons.Air
    WhiteNoiseLayerId.FAN -> AppIcons.Radio
    WhiteNoiseLayerId.DRONE -> AppIcons.NightsStay
}
