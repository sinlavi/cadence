package com.example.ui.screens

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Slider
import androidx.compose.material.Surface
import androidx.compose.material.Switch
import androidx.compose.material.SwitchDefaults
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.core.model.AppFontFamily
import com.example.core.model.ArtistArtworkStyle
import com.example.core.util.BackgroundReliabilityHelper
import com.example.core.util.DefaultPlayerHelper
import com.example.core.util.DefaultPlayerPlan
import com.example.core.model.ArtworkThemeIntensity
import com.example.core.model.CardAppearance
import com.example.core.model.DoubleTapCoverAction
import com.example.core.model.HomeCreateFabAction
import com.example.core.model.HomeLayoutMode
import com.example.core.model.LyricsBackgroundMode
import com.example.core.model.LyricsStorageMode
import com.example.core.model.MiniPlayerStyle
import com.example.core.model.NowPlayingStyle
import com.example.core.model.PerformanceMode
import com.example.core.model.PlayShuffleFabAction
import com.example.core.model.PlayShuffleFabPage
import com.example.core.model.PodcastDownloadScheduleMode
import com.example.core.model.RatingSystemMode
import com.example.core.model.SearchFabAction
import com.example.core.model.ThemeBaseMode
import com.example.core.model.ThemeConfig
import com.example.core.model.ThemeTonalStyle
import com.example.core.model.UiDensity
import com.example.core.util.AudioFormatSupport
import com.example.core.util.StorageAccessHelper
import com.example.core.util.TextNormalizer
import com.example.data.db.CustomThemeEntity
import com.example.data.db.EqualizerPresetEntity
import com.example.data.preferences.AppSettingsSnapshot
import com.example.player.LockScreenPlayerActivity
import com.example.player.SleepTimerMode
import com.example.player.SleepTimerState
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceBrandLogo
import com.example.ui.components.CadenceButtonDefaults
import com.example.ui.components.CadenceFilterChip
import com.example.ui.components.CadenceInlineSearchBar
import com.example.ui.components.LocalGesturePrefs
import com.example.ui.components.SettingsActionRow
import com.example.ui.components.SettingsDropdownRow
import com.example.ui.components.SettingsOptionItem
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.UnifiedThemesSection
import com.example.ui.components.cadenceDoubleTapHeaderToTop
import com.example.ui.components.cadenceHoldToInspect
import com.example.ui.components.cadencePressScale
import com.example.ui.components.cadenceQuickDoubleTap
import com.example.ui.components.cadenceSliderDoubleTapReset
import com.example.ui.icons.AppIcons
import com.example.ui.theme.AdaptivePerformanceMonitor
import com.example.ui.theme.ArtworkPaletteColors
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.CuratedThemePresets
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.ThemeSwatchColors
import com.example.ui.theme.cadenceButtonElevation
import com.example.ui.theme.isVocalRemoverSupportedDevice
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun FullWidthSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.overline,
        color = MaterialTheme.colors.primary,
        modifier = modifier
    )
}

@Composable
fun EqualizerScreen(
    viewModel: MainViewModel,
    scrollToKaraoke: Boolean = false,
    onOpenVocalRemover: () -> Unit = {},
    onBack: () -> Unit
) {
    val eqState by viewModel.eqState.collectAsStateWithLifecycle()
    val customPresets by viewModel.customEqPresets.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val ext = LocalCadenceTheme.current
    val eqContext = LocalContext.current
    val devOverridesVersion by AdaptivePerformanceMonitor.developerOverridesVersion.collectAsStateWithLifecycle()
    val vocalRemoverSupported = remember(eqContext, devOverridesVersion) { isVocalRemoverSupportedDevice(eqContext) }
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val eqCtrl = viewModel.container.audioEffectsController
    val eqScrollState = rememberScrollState()
    val eqGesturePrefs = LocalGesturePrefs.current
    var karaokeSectionTopY by remember { mutableIntStateOf(0) }
    var didAutoScrollToKaraoke by remember(scrollToKaraoke) { mutableStateOf(false) }

    LaunchedEffect(scrollToKaraoke, karaokeSectionTopY) {
        if (scrollToKaraoke && !didAutoScrollToKaraoke && karaokeSectionTopY > 0) {
            didAutoScrollToKaraoke = true
            eqScrollState.scrollTo(karaokeSectionTopY)
        }
    }

    var showSavePresetDialog by remember { mutableStateOf(false) }

    fun persistEqToSettings() {
        val cur = eqCtrl.state.value
        scope.launch {
            viewModel.container.settingsRepository.updateSettings {
                it.copy(
                    equalizerEnabled = cur.enabled,
                    equalizerSelectedPreset = cur.selectedPresetName,
                    equalizerBandsCsv = eqCtrl.bandsCsv(),
                    bassBoostStrength = cur.bassBoostStrength,
                    virtualizerStrength = cur.virtualizerStrength,
                    loudnessGainMb = cur.loudnessGainMb
                )
            }
        }
    }

    if (showSavePresetDialog) {
        val suggestedPreset = remember(eqState.selectedPresetName, customPresets) {
            val base = eqState.selectedPresetName.trim().ifBlank { "Warm Bass" }
            val candidate = if (base.endsWith("Custom", ignoreCase = true)) base else "$base Custom"
            val existing = customPresets.map { it.name.lowercase() }.toSet()
            if (candidate.lowercase() !in existing) candidate else "$candidate ${customPresets.size + 2}"
        }
        var presetName by remember(showSavePresetDialog) { mutableStateOf(suggestedPreset) }
        Dialog(
            onDismissRequest = { showSavePresetDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Surface(
                color = MaterialTheme.colors.background,
                elevation = 0.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    CadenceAdaptiveTopBar(
                        elevation = 0.dp,
                        navigationIcon = {
                            IconButton(
                                onClick = { showSavePresetDialog = false },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close")
                            }
                        },
                        title = { Text("Save Equalizer Preset", style = MaterialTheme.typography.h6) }
                    )
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = hPad, vertical = CadenceSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(CadenceSpacing.md)
                    ) {
                        OutlinedTextField(
                            value = presetName,
                            onValueChange = { presetName = it },
                            label = { Text("Preset Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (presetName.isBlank()) {
                            Text(
                                "Enter a preset name to save.",
                                style = MaterialTheme.typography.caption,
                                color = MaterialTheme.colors.error
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Button(
                            elevation = if (ext.isLiteSpeed) ButtonDefaults.elevation(0.dp, 0.dp) else ButtonDefaults.elevation(0.dp, 2.dp),
                            onClick = {
                                scope.launch(Dispatchers.IO) {
                                    viewModel.container.database.customizationAndCacheDao().upsertEqPreset(
                                        EqualizerPresetEntity(
                                            name = presetName.trim(),
                                            bandLevelsCsv = eqCtrl.bandsCsv(),
                                            bassBoostStrength = eqState.bassBoostStrength,
                                            virtualizerStrength = eqState.virtualizerStrength,
                                            loudnessGainMb = eqState.loudnessGainMb,
                                            isBuiltIn = false
                                        )
                                    )
                                }
                                viewModel.showMessage("Saved EQ preset \"${presetName.trim()}\".")
                                showSavePresetDialog = false
                            },
                            enabled = presetName.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) { SingleLineButtonLabel("SAVE PRESET") }
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("equalizer_screen")
    ) {
        CadenceAdaptiveTopBar(
            elevation = 0.dp,
            modifier = Modifier.cadenceDoubleTapHeaderToTop(
                enabled = eqGesturePrefs.doubleTapHeaderScrollTop,
                hapticEnabled = eqGesturePrefs.hapticFeedback
            ) { scope.launch { eqScrollState.scrollTo(0) } },
            title = { Text("Equalizer & Audio DSP", style = MaterialTheme.typography.h6, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(onClick = { showSavePresetDialog = true }, enabled = eqState.bands.isNotEmpty(), modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(AppIcons.Save, contentDescription = "Save EQ Preset")
                }
                Switch(
                    checked = eqState.enabled,
                    onCheckedChange = {
                        eqCtrl.setEnabled(it)
                        persistEqToSettings()
                    },
                    modifier = Modifier.padding(end = CadenceSpacing.sm).testTag("eq_master_switch")
                )
            }
        )
        Divider(color = ext.dividerColor, thickness = 0.6.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(eqScrollState)
        ) {
            // Full-Width Hardware Audio Session Strip
            Surface(color = ext.elevatedSurface, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(AppIcons.Equalizer, contentDescription = null, tint = MaterialTheme.colors.primary)
                        Spacer(Modifier.width(CadenceSpacing.sm))
                        Text(eqState.deviceDriverName, style = MaterialTheme.typography.subtitle1, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(CadenceSpacing.xs))
                    Text(
                        text = if (eqState.audioSessionId > 0) {
                            "Session #${eqState.audioSessionId} • EQ: ${if (eqState.eqSupported) "Active" else "N/A"} • Bass: ${if (eqState.bassBoostSupported) "OK" else "N/A"} • Virt: ${if (eqState.virtualizerSupported) "OK" else "N/A"}"
                        } else {
                            "Start playing a track to bind the live Android AudioEffect session."
                        },
                        style = MaterialTheme.typography.caption.tabular(),
                        color = ext.subtleText
                    )
                }
            }
            Divider(color = ext.dividerColor)

            val gesturePrefs = LocalGesturePrefs.current
            Column {
                FullWidthSectionHeader(
                    "Equalizer Presets",
                    Modifier.padding(start = hPad, end = hPad, top = CadenceSpacing.md, bottom = CadenceSpacing.xs)
                )
                Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = hPad, vertical = CadenceSpacing.sm),
                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                        ) {
                            items(eqCtrl.builtInPresets, key = { it.name }) { preset ->
                                CadenceFilterChip(
                                    selected = eqState.selectedPresetName == preset.name,
                                    onClick = {
                                        eqCtrl.applyBuiltInPreset(preset)
                                        persistEqToSettings()
                                    },
                                    label = preset.name,
                                    modifier = Modifier.cadencePressScale()
                                )
                            }
                        }
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        val builtInSelected = eqCtrl.builtInPresets.firstOrNull { it.name == eqState.selectedPresetName }
                        SettingsDropdownRow(
                            title = "Built-In Preset",
                            subtitle = "Factory frequency curves",
                            selectedLabel = builtInSelected?.name ?: "Select Preset…",
                            options = eqCtrl.builtInPresets.map { preset ->
                                SettingsOptionItem(preset.name, preset.name)
                            },
                            selectedValue = eqState.selectedPresetName,
                            onSelect = { chosenName ->
                                eqCtrl.builtInPresets.firstOrNull { it.name == chosenName }?.let { preset ->
                                    eqCtrl.applyBuiltInPreset(preset)
                                    persistEqToSettings()
                                }
                            },
                            icon = AppIcons.Equalizer
                        )
                        if (customPresets.isNotEmpty()) {
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            val activeCustom = customPresets.firstOrNull { it.name == eqState.selectedPresetName }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    SettingsDropdownRow(
                                        title = "Saved Custom Preset",
                                        subtitle = "${customPresets.size} saved user curve(s)",
                                        selectedLabel = activeCustom?.name ?: "Select Saved…",
                                        options = customPresets.map { preset ->
                                            SettingsOptionItem(preset.id, preset.name)
                                        },
                                        selectedValue = activeCustom?.id ?: -1L,
                                        onSelect = { chosenId ->
                                            customPresets.firstOrNull { it.id == chosenId }?.let { preset ->
                                                val levels = preset.bandLevelsCsv.split(",").mapNotNull { it.trim().toIntOrNull() }
                                                eqCtrl.applyCustomLevels(
                                                    preset.name,
                                                    levels,
                                                    preset.bassBoostStrength,
                                                    preset.virtualizerStrength,
                                                    preset.loudnessGainMb
                                                )
                                                persistEqToSettings()
                                            }
                                        },
                                        icon = AppIcons.Save
                                    )
                                }
                                if (activeCustom != null) {
                                    IconButton(
                                        onClick = {
                                            scope.launch(Dispatchers.IO) {
                                                viewModel.container.database.customizationAndCacheDao().deleteCustomEqPreset(activeCustom.id)
                                            }
                                            viewModel.showMessage("Deleted EQ preset \"${activeCustom.name}\".")
                                        },
                                        modifier = Modifier.padding(end = 6.dp).minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete Selected Preset",
                                            tint = MaterialTheme.colors.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)

            // Full-Width Frequency Bands Section
            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FullWidthSectionHeader(
                            "Frequency Bands • ${eqState.selectedPresetName}",
                            modifier = Modifier
                                .weight(1f)
                                .cadenceQuickDoubleTap(
                                    enabled = gesturePrefs.doubleTapSliderReset && eqState.bands.isNotEmpty() && eqState.enabled,
                                    hapticEnabled = gesturePrefs.hapticFeedback
                                ) {
                                    eqState.bands.forEach { b -> eqCtrl.setBandLevel(b.index, 0) }
                                    persistEqToSettings()
                                    viewModel.showMessage("Equalizer bands flattened")
                                }
                        )
                        if (eqState.bands.isNotEmpty() && eqState.enabled) {
                            TextButton(
                                onClick = {
                                    eqState.bands.forEach { b -> eqCtrl.setBandLevel(b.index, 0) }
                                    persistEqToSettings()
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.cadencePressScale()
                            ) {
                                SingleLineButtonLabel("FLAT", style = MaterialTheme.typography.overline)
                            }
                        }
                    }
                    Spacer(Modifier.height(CadenceSpacing.xs))
                    if (eqState.bands.isEmpty()) {
                        Text(
                            text = "No equalizer bands attached yet. Play any local track and toggle EQ on to initialize hardware bands.",
                            style = MaterialTheme.typography.body2,
                            color = ext.subtleText
                        )
                    } else {
                        eqState.bands.forEach { band ->
                            val freqText = if (band.centerFreqHz >= 1000) {
                                "${String.format("%.1f", band.centerFreqHz / 1000f)}k"
                            } else {
                                "${band.centerFreqHz}Hz"
                            }
                            val dbText = String.format("%+.1fdB", band.levelMb / 100f)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .cadenceSliderDoubleTapReset(
                                        enabled = gesturePrefs.doubleTapSliderReset && eqState.enabled && eqState.eqSupported,
                                        hapticEnabled = gesturePrefs.hapticFeedback
                                    ) {
                                        eqCtrl.setBandLevel(band.index, 0)
                                        persistEqToSettings()
                                    }
                            ) {
                                Text(freqText, fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.caption.tabular(), maxLines = 1, modifier = Modifier.width(52.dp))
                                Slider(
                                    value = band.levelMb.toFloat(),
                                    onValueChange = { eqCtrl.setBandLevel(band.index, it.toInt()) },
                                    onValueChangeFinished = { persistEqToSettings() },
                                    valueRange = eqState.minBandLevelMb.toFloat()..eqState.maxBandLevelMb.toFloat(),
                                    enabled = eqState.enabled && eqState.eqSupported,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(dbText, fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.caption.tabular(), maxLines = 1, modifier = Modifier.width(56.dp))
                            }
                        }
                    }
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)

            // Full-Width Sound Enhancements Section
            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    FullWidthSectionHeader(
                        "Sound Enhancements",
                        modifier = Modifier.padding(start = hPad, end = hPad, top = CadenceSpacing.md, bottom = CadenceSpacing.xs)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad, vertical = CadenceSpacing.xs)
                            .cadenceSliderDoubleTapReset(
                                enabled = gesturePrefs.doubleTapSliderReset && eqState.enabled && eqState.bassBoostSupported,
                                hapticEnabled = gesturePrefs.hapticFeedback
                            ) {
                                eqCtrl.setBassBoost(0)
                                persistEqToSettings()
                            }
                    ) {
                        Text("Bass Boost: ${eqState.bassBoostStrength / 10}%", style = MaterialTheme.typography.caption.tabular())
                        Slider(
                            value = eqState.bassBoostStrength.toFloat(),
                            onValueChange = { eqCtrl.setBassBoost(it.toInt()) },
                            onValueChangeFinished = { persistEqToSettings() },
                            valueRange = 0f..1000f,
                            enabled = eqState.enabled && eqState.bassBoostSupported
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad, vertical = CadenceSpacing.xs)
                            .cadenceSliderDoubleTapReset(
                                enabled = gesturePrefs.doubleTapSliderReset && eqState.enabled && eqState.virtualizerSupported,
                                hapticEnabled = gesturePrefs.hapticFeedback
                            ) {
                                eqCtrl.setVirtualizer(0)
                                persistEqToSettings()
                            }
                    ) {
                        Text("Virtualizer: ${eqState.virtualizerStrength / 10}%", style = MaterialTheme.typography.caption.tabular())
                        Slider(
                            value = eqState.virtualizerStrength.toFloat(),
                            onValueChange = { eqCtrl.setVirtualizer(it.toInt()) },
                            onValueChangeFinished = { persistEqToSettings() },
                            valueRange = 0f..1000f,
                            enabled = eqState.enabled && eqState.virtualizerSupported
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad, vertical = CadenceSpacing.xs)
                            .cadenceSliderDoubleTapReset(
                                enabled = gesturePrefs.doubleTapSliderReset && eqState.enabled && eqState.loudnessSupported,
                                hapticEnabled = gesturePrefs.hapticFeedback
                            ) {
                                eqCtrl.setLoudnessGain(0)
                                persistEqToSettings()
                            }
                    ) {
                        Text("Loudness Enhancer: +${String.format("%.1f", eqState.loudnessGainMb / 100f)} dB", style = MaterialTheme.typography.caption.tabular())
                        Slider(
                            value = eqState.loudnessGainMb.toFloat(),
                            onValueChange = { eqCtrl.setLoudnessGain(it.toInt()) },
                            onValueChangeFinished = { persistEqToSettings() },
                            valueRange = 0f..1500f,
                            enabled = eqState.enabled && eqState.loudnessSupported
                        )
                    }

                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    SettingSwitchRow(
                        title = "ReplayGain Volume Normalization",
                        subtitle = "Uses track/album ReplayGain tags when present",
                        checked = settings.replayGainEnabled,
                        horizontalPadding = hPad,
                        icon = AppIcons.VolumeUp
                    ) { enabled ->
                        scope.launch {
                            viewModel.container.settingsRepository.updateSettings { it.copy(replayGainEnabled = enabled) }
                            viewModel.container.playerConnection.notifyServiceSettingsChanged()
                        }
                    }

                    var preampDraft by remember(settings.replayGainPreampDb) {
                        mutableFloatStateOf(settings.replayGainPreampDb)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad, vertical = CadenceSpacing.xs)
                            .cadenceSliderDoubleTapReset(
                                enabled = gesturePrefs.doubleTapSliderReset && settings.replayGainEnabled,
                                hapticEnabled = gesturePrefs.hapticFeedback
                            ) {
                                preampDraft = 0f
                                scope.launch {
                                    viewModel.container.settingsRepository.updateSettings { it.copy(replayGainPreampDb = 0f) }
                                    viewModel.container.playerConnection.notifyServiceSettingsChanged()
                                }
                            }
                    ) {
                        Text(
                            "ReplayGain Preamp: ${String.format("%+.1f dB", preampDraft)}",
                            style = MaterialTheme.typography.caption.tabular()
                        )
                        Slider(
                            value = preampDraft,
                            onValueChange = { dbVal -> preampDraft = dbVal },
                            onValueChangeFinished = {
                                val committed = preampDraft
                                scope.launch {
                                    viewModel.container.settingsRepository.updateSettings { it.copy(replayGainPreampDb = committed) }
                                    viewModel.container.playerConnection.notifyServiceSettingsChanged()
                                }
                            },
                            valueRange = -6f..6f,
                            enabled = settings.replayGainEnabled
                        )
                    }

                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    FullWidthSectionHeader(
                        "Channel Balance & Mono Output",
                        modifier = Modifier.padding(start = hPad, end = hPad, top = CadenceSpacing.md, bottom = CadenceSpacing.xs)
                    )
                    SettingSwitchRow(
                        title = "Mono Audio Downmix",
                        subtitle = "Sums left and right channels cleanly for single-ear listening",
                        checked = settings.monoAudioEnabled,
                        horizontalPadding = hPad,
                        icon = AppIcons.Hearing
                    ) { enabled ->
                        scope.launch {
                            viewModel.container.settingsRepository.updateSettings { it.copy(monoAudioEnabled = enabled) }
                            viewModel.container.playerConnection.notifyServiceSettingsChanged()
                        }
                    }

                    var balanceDraft by remember(settings.stereoBalance) {
                        mutableFloatStateOf(settings.stereoBalance)
                    }
                    val balPct = (balanceDraft * 100f).roundToInt()
                    val balLabel = when {
                        balPct == 0 -> "Centered (L/R 50/50)"
                        balPct < 0 -> "Left +${-balPct}%"
                        else -> "Right +${balPct}%"
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad, vertical = CadenceSpacing.xs)
                            .cadenceSliderDoubleTapReset(
                                enabled = gesturePrefs.doubleTapSliderReset && !settings.monoAudioEnabled,
                                hapticEnabled = gesturePrefs.hapticFeedback
                            ) {
                                balanceDraft = 0f
                                scope.launch {
                                    viewModel.container.settingsRepository.updateSettings { it.copy(stereoBalance = 0f) }
                                    viewModel.container.playerConnection.notifyServiceSettingsChanged()
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Stereo L/R Balance: $balLabel",
                                style = MaterialTheme.typography.caption.tabular(),
                                modifier = Modifier.weight(1f)
                            )
                            if (balPct != 0) {
                                TextButton(
                                    onClick = {
                                        balanceDraft = 0f
                                        scope.launch {
                                            viewModel.container.settingsRepository.updateSettings { it.copy(stereoBalance = 0f) }
                                            viewModel.container.playerConnection.notifyServiceSettingsChanged()
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) { SingleLineButtonLabel("CENTER") }
                            }
                        }
                        Slider(
                            value = balanceDraft,
                            onValueChange = { bal ->
                                balanceDraft = if (kotlin.math.abs(bal) < 0.04f) 0f else bal
                            },
                            onValueChangeFinished = {
                                val committed = balanceDraft
                                scope.launch {
                                    viewModel.container.settingsRepository.updateSettings { it.copy(stereoBalance = committed) }
                                    viewModel.container.playerConnection.notifyServiceSettingsChanged()
                                }
                            },
                            valueRange = -1.0f..1.0f,
                            enabled = !settings.monoAudioEnabled
                        )
                    }

                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    FullWidthSectionHeader(
                        "Vocal Remover & Karaoke",
                        modifier = Modifier
                            .onGloballyPositioned { coords ->
                                val y = coords.positionInParent().y.toInt()
                                if (y > 0) karaokeSectionTopY = y
                            }
                            .padding(start = hPad, end = hPad, top = CadenceSpacing.md, bottom = CadenceSpacing.xs)
                    )
                    val neuralSepState by viewModel.neuralSeparationState.collectAsStateWithLifecycle()
                    val vocalStemStatus by viewModel.vocalStemPlaybackStatus.collectAsStateWithLifecycle()
                    val activeSep = neuralSepState as? com.example.player.NeuralSeparationState.Processing
                    val vocalRemoverSummary = when {
                        !vocalRemoverSupported -> "Disabled on low-end devices (requires Android 10+ & > 3.5 GB RAM)"
                        !settings.karaokeEnabled -> "Off • Tap to configure live Neural AI vocal removal during playback"
                        vocalStemStatus.isBufferingForSegment -> "Loading AI vocal stem at current position…"
                        vocalStemStatus.isUsingSpectralFallback -> "Spectral AI active while Neural chunks load • ${(settings.karaokeVocalReduction * 100f).toInt()}% cut"
                        activeSep != null -> "Separating AI stem (${activeSep.readyChunks}/${activeSep.totalChunks}) • ${(settings.karaokeVocalReduction * 100f).toInt()}% cut"
                        else -> "Neural AI • ${(settings.karaokeVocalReduction * 100f).toInt()}% cut • ${com.example.player.KaraokeAudioProcessor.formatSemitonesLabel(settings.karaokePitchSemitones)}"
                    }
                    Surface(
                        color = MaterialTheme.colors.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("eq_karaoke_section")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable(enabled = vocalRemoverSupported) { onOpenVocalRemover() }
                                    .padding(horizontal = hPad, vertical = 12.dp)
                                    .testTag("eq_open_vocal_remover_btn"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AppIcons.Mic,
                                    contentDescription = null,
                                    tint = if (vocalRemoverSupported) MaterialTheme.colors.primary else ext.subtleText.copy(alpha = 0.45f),
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(CadenceSpacing.md))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Open Vocal Remover Tool",
                                        style = MaterialTheme.typography.subtitle1,
                                        color = if (vocalRemoverSupported) MaterialTheme.colors.onSurface else ext.subtleText.copy(alpha = 0.6f)
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = vocalRemoverSummary,
                                        style = MaterialTheme.typography.body2,
                                        color = ext.subtleText
                                    )
                                }
                                Spacer(Modifier.width(CadenceSpacing.sm))
                                Switch(
                                    checked = vocalRemoverSupported && settings.karaokeEnabled,
                                    onCheckedChange = { enabled ->
                                        viewModel.setKaraokeEnabled(enabled, autoFetchLyricsIfMissing = false)
                                    },
                                    enabled = vocalRemoverSupported,
                                    colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colors.primary),
                                    modifier = Modifier.testTag("eq_karaoke_switch")
                                )
                                Spacer(Modifier.width(CadenceSpacing.xs))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Open Vocal Remover",
                                    tint = ext.subtleText.copy(alpha = if (vocalRemoverSupported) 1f else 0.4f)
                                )
                            }
                        }
                    }
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
        }
    }
}

internal fun suggestThemeName(cfg: ThemeConfig, existing: List<CustomThemeEntity>): String {
    val arr = FloatArray(3)
    android.graphics.Color.colorToHSV(cfg.primaryHex.toInt(), arr)
    val hue = arr[0]
    val sat = arr[1]
    val hueWord = when {
        sat < 0.14f -> "Slate"
        hue < 18f || hue >= 342f -> "Crimson"
        hue < 42f -> "Amber"
        hue < 68f -> "Gold"
        hue < 155f -> "Emerald"
        hue < 192f -> "Teal"
        hue < 235f -> "Azure"
        hue < 268f -> "Indigo"
        hue < 305f -> "Violet"
        else -> "Rose"
    }
    val modePrefix = when (cfg.baseMode) {
        ThemeBaseMode.AMOLED_BLACK -> "AMOLED"
        ThemeBaseMode.DARK -> "Midnight"
        ThemeBaseMode.LIGHT -> "Daylight"
        ThemeBaseMode.SYSTEM -> "Adaptive"
    }
    val styleWord = when (cfg.tonalStyle) {
        ThemeTonalStyle.EXPRESSIVE -> "Expressive"
        ThemeTonalStyle.VIBRANT -> "Vibrant"
        ThemeTonalStyle.MONOCHROME -> "Mono"
        ThemeTonalStyle.CLASSIC_SLATE -> "Classic"
        ThemeTonalStyle.TONAL_SPOT -> ""
    }
    val base = listOf(modePrefix, hueWord, styleWord)
        .filter { it.isNotBlank() }
        .joinToString(" ")
        .trim()
        .ifBlank { "Cadence Studio" }

    val existingLower = existing.map { it.name.trim().lowercase() }.toSet()
    if (base.lowercase() !in existingLower) return base
    var suffix = 2
    while ("$base #$suffix".lowercase() in existingLower) {
        suffix++
    }
    return "$base #$suffix"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeGeneratorScreen(
    viewModel: MainViewModel,
    artworkPalette: ArtworkPaletteColors?,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val customThemes by viewModel.customThemes.collectAsStateWithLifecycle()
    val cfg = settings.themeConfig
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val json = remember { Json { ignoreUnknownKeys = true; encodeDefaults = true } }

    val clipboardManager = LocalClipboardManager.current

    var editingTarget by remember { mutableIntStateOf(0) } // 0=Primary, 1=Secondary, 2=Background, 3=Surface
    var showSaveDialog by remember { mutableStateOf(false) }
    var showHexDialog by remember { mutableStateOf(false) }
    var hexInput by remember { mutableStateOf("") }
    var hexInputError by remember { mutableStateOf(false) }

    val activeHex = when (editingTarget) {
        0 -> cfg.primaryHex
        1 -> cfg.secondaryHex
        2 -> cfg.customBackgroundHex ?: MaterialTheme.colors.background.toArgb().toLong() and 0xFFFFFFFFL
        else -> cfg.customSurfaceHex ?: MaterialTheme.colors.surface.toArgb().toLong() and 0xFFFFFFFFL
    }
    var previewPickedHex by remember(activeHex, editingTarget) { mutableStateOf<Long?>(null) }
    val displayedHex = previewPickedHex ?: activeHex
    val activeHexFormatted = remember(displayedHex) {
        String.format("#%06X", displayedHex.toInt() and 0xFFFFFF)
    }

    val hsv = remember(activeHex, editingTarget) {
        val arr = FloatArray(3)
        android.graphics.Color.colorToHSV(activeHex.toInt(), arr)
        arr
    }
    var hue by remember(activeHex, editingTarget) { mutableFloatStateOf(hsv[0]) }
    var sat by remember(activeHex, editingTarget) { mutableFloatStateOf(hsv[1]) }
    var valBright by remember(activeHex, editingTarget) { mutableFloatStateOf(hsv[2]) }

    fun applyPickedHex(argbLong: Long) {
        viewModel.updateThemeConfig { c ->
            when (editingTarget) {
                0 -> c.copy(presetId = "custom", primaryHex = argbLong)
                1 -> c.copy(presetId = "custom", secondaryHex = argbLong)
                2 -> c.copy(presetId = "custom", customBackgroundHex = argbLong)
                else -> c.copy(presetId = "custom", customSurfaceHex = argbLong)
            }
        }
    }

    if (showHexDialog) {
        AlertDialog(
            onDismissRequest = { showHexDialog = false },
            title = { Text("Enter Custom Hex Color", style = MaterialTheme.typography.h6) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)) {
                    Text(
                        text = "Provide a 6-digit hex code for ${listOf("Primary", "Secondary", "Background", "Surface")[editingTarget]}.",
                        style = MaterialTheme.typography.caption,
                        color = ext.subtleText
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = {
                            hexInput = it.uppercase().take(7)
                            hexInputError = false
                        },
                        label = { Text("Hex (e.g. #4F46E5)") },
                        singleLine = true,
                        isError = hexInputError,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (hexInputError) {
                        Text(
                            text = "Invalid hex format. Use #RRGGBB or RRGGBB.",
                            style = MaterialTheme.typography.caption,
                            color = MaterialTheme.colors.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    elevation = if (ext.isLiteSpeed) ButtonDefaults.elevation(0.dp, 0.dp) else ButtonDefaults.elevation(0.dp, 2.dp),
                    onClick = {
                        val cleaned = hexInput.trim().removePrefix("#")
                        val parsedRgb = cleaned.toLongOrNull(16)
                        if (cleaned.length == 6 && parsedRgb != null) {
                            applyPickedHex(0xFF000000L or parsedRgb)
                            showHexDialog = false
                        } else {
                            hexInputError = true
                        }
                    }
                ) { SingleLineButtonLabel("APPLY") }
            },
            dismissButton = {
                TextButton(onClick = { showHexDialog = false }) { SingleLineButtonLabel("CANCEL") }
            }
        )
    }

    if (showSaveDialog) {
        val suggestedName = remember(cfg, customThemes) { suggestThemeName(cfg, customThemes) }
        var themeName by remember(showSaveDialog) { mutableStateOf(suggestedName) }
        var showNameError by remember(showSaveDialog) { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Custom Theme", style = MaterialTheme.typography.h6) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                    OutlinedTextField(
                        value = themeName,
                        onValueChange = {
                            themeName = it
                            if (showNameError && it.isNotBlank()) showNameError = false
                        },
                        label = { Text("Theme Name") },
                        placeholder = { Text(suggestedName) },
                        isError = showNameError,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_theme_name_input")
                    )
                    if (showNameError) {
                        Text(
                            text = "Please enter a theme name before saving.",
                            style = MaterialTheme.typography.caption,
                            color = MaterialTheme.colors.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    elevation = if (ext.isLiteSpeed) ButtonDefaults.elevation(0.dp, 0.dp) else ButtonDefaults.elevation(0.dp, 2.dp),
                    onClick = {
                        val trimmed = themeName.trim()
                        if (trimmed.isBlank()) {
                            showNameError = true
                        } else {
                            viewModel.saveCustomTheme(trimmed, cfg)
                            showSaveDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_save_theme_button")
                ) { SingleLineButtonLabel("SAVE") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { SingleLineButtonLabel("CANCEL") }
            }
        )
    }

    val baseModeLabel = when (cfg.baseMode) {
        ThemeBaseMode.SYSTEM -> "System Default"
        ThemeBaseMode.LIGHT -> "Light"
        ThemeBaseMode.DARK -> "Dark"
        ThemeBaseMode.AMOLED_BLACK -> "AMOLED Black"
    }
    val rowHPad = CadenceSpacing.lg
    val themeStudioListState = rememberLazyListState()
    val themeStudioGesturePrefs = LocalGesturePrefs.current
    val themeStudioScope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .testTag("theme_generator_screen")
    ) {
        CadenceAdaptiveTopBar(
            elevation = 0.dp,
            modifier = Modifier.cadenceDoubleTapHeaderToTop(
                enabled = themeStudioGesturePrefs.doubleTapHeaderScrollTop,
                hapticEnabled = themeStudioGesturePrefs.hapticFeedback
            ) { themeStudioScope.launch { themeStudioListState.scrollToItem(0) } },
            title = {
                Text(
                    text = "Theme Studio",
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
                IconButton(
                    onClick = { showSaveDialog = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("theme_studio_save_btn")
                ) {
                    Icon(AppIcons.Save, contentDescription = "Save Theme")
                }
            }
        )
        Divider(color = ext.dividerColor, thickness = 0.6.dp)

        LazyColumn(
            state = themeStudioListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = CadenceSpacing.xxl)
        ) {
            // Band 1: Live Studio Theme Summary + Save Action (matches Settings header bands)
            item {
                Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = rowHPad, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colors.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(AppIcons.Palette, contentDescription = null, tint = MaterialTheme.colors.onPrimary)
                            }
                            Spacer(Modifier.width(CadenceSpacing.md))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Live Studio Theme",
                                    style = MaterialTheme.typography.subtitle1,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$baseModeLabel • ${cfg.tonalStyle.label} • ${cfg.fontFamily.label} • ${cfg.artworkCornerRadiusDp}dp",
                                    style = MaterialTheme.typography.body2.tabular(),
                                    color = ext.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(CadenceSpacing.sm))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(
                                    MaterialTheme.colors.primary,
                                    MaterialTheme.colors.secondary,
                                    ext.primaryContainer,
                                    ext.tertiary
                                ).forEach { swatch ->
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(0.8.dp, ext.subtleBorder, CircleShape)
                                    )
                                }
                            }
                        }
                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                        SettingsActionRow(
                            title = "Save Current Theme Preset…",
                            subtitle = "Save colors, tonal engine, typography & layout as a custom theme",
                            icon = AppIcons.Save,
                            onClick = { showSaveDialog = true }
                        )
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                Spacer(Modifier.height(CadenceSpacing.sm))
            }

            // Band 2: Appearance & Tonal Engine
            item {
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        FullWidthSectionHeader(
                            "Appearance & Tonal Engine",
                            Modifier.padding(horizontal = rowHPad, vertical = CadenceSpacing.sm)
                        )
                        SettingsDropdownRow(
                            title = "Base Appearance Mode",
                            subtitle = "Light, Dark, System, or true AMOLED black",
                            selectedLabel = baseModeLabel,
                            options = ThemeBaseMode.entries.map { mode ->
                                val lbl = when (mode) {
                                    ThemeBaseMode.SYSTEM -> "System Default"
                                    ThemeBaseMode.LIGHT -> "Light"
                                    ThemeBaseMode.DARK -> "Dark"
                                    ThemeBaseMode.AMOLED_BLACK -> "AMOLED Black"
                                }
                                SettingsOptionItem(mode, lbl)
                            },
                            selectedValue = cfg.baseMode,
                            onSelect = { mode ->
                                viewModel.updateThemeConfig {
                                    it.copy(baseMode = mode, customBackgroundHex = null, customSurfaceHex = null)
                                }
                            },
                            icon = AppIcons.DarkMode
                        )
                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                        SettingsDropdownRow(
                            title = "Material You Tonal Engine",
                            subtitle = cfg.tonalStyle.description,
                            selectedLabel = cfg.tonalStyle.label,
                            options = ThemeTonalStyle.entries.map { style ->
                                SettingsOptionItem(style, style.label, style.description)
                            },
                            selectedValue = cfg.tonalStyle,
                            onSelect = { style ->
                                viewModel.updateThemeConfig { it.copy(tonalStyle = style) }
                            },
                            icon = AppIcons.Palette
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingSwitchRow(
                                title = "Dynamic Wallpaper Colors (Android 12+)",
                                subtitle = "Pulls Material You accent seeds directly from device wallpaper",
                                checked = cfg.useDynamicSystemColors,
                                horizontalPadding = rowHPad,
                                icon = AppIcons.AutoAwesome
                            ) { enabled ->
                                viewModel.updateThemeConfig { it.copy(useDynamicSystemColors = enabled) }
                            }
                        }
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                Spacer(Modifier.height(CadenceSpacing.sm))
            }

            // Band 3: My Themes & Curated Presets
            item {
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(bottom = CadenceSpacing.md)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = rowHPad, end = CadenceSpacing.xs, top = CadenceSpacing.xs, bottom = CadenceSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FullWidthSectionHeader("My Themes & Curated Presets", Modifier.weight(1f))
                            TextButton(
                                onClick = { showSaveDialog = true },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(AppIcons.Save, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                SingleLineButtonLabel("SAVE CURRENT")
                            }
                        }
                        UnifiedThemesSection(
                            currentConfig = cfg,
                            customThemes = customThemes,
                            horizontalPadding = rowHPad,
                            title = "",
                            onSelectPreset = { preset ->
                                viewModel.updateThemeConfig {
                                    it.copy(
                                        presetId = preset.id,
                                        baseMode = preset.baseMode,
                                        primaryHex = preset.primaryHex,
                                        secondaryHex = preset.secondaryHex,
                                        tonalStyle = preset.tonalStyle,
                                        customBackgroundHex = preset.backgroundHex,
                                        customSurfaceHex = preset.surfaceHex
                                    )
                                }
                            },
                            onSelectCustomTheme = { parsed, themeName ->
                                viewModel.updateThemeConfig { parsed }
                                viewModel.showMessage("Applied \"$themeName\".")
                            },
                            onDeleteCustomTheme = { id -> viewModel.deleteCustomTheme(id) },
                            onRenameCustomTheme = { entity, newName ->
                                viewModel.renameCustomTheme(entity, newName)
                            },
                            onOverwriteCustomTheme = { entity ->
                                viewModel.overwriteCustomTheme(entity, cfg)
                            },
                            onDuplicateTheme = { copyCfg, newName ->
                                viewModel.saveCustomTheme(newName, copyCfg)
                            }
                        )
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                Spacer(Modifier.height(CadenceSpacing.sm))
            }

            // Band 4: Custom Palette Studio (Full-width Settings Surface band)
            item {
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                    val roleNames = listOf("Primary", "Secondary", "Background", "Surface")
                    val roleHexes = listOf(
                        cfg.primaryHex,
                        cfg.secondaryHex,
                        cfg.customBackgroundHex ?: (MaterialTheme.colors.background.toArgb().toLong() and 0xFFFFFFFFL),
                        cfg.customSurfaceHex ?: (MaterialTheme.colors.surface.toArgb().toLong() and 0xFFFFFFFFL)
                    )
                    val roleIsCustom = listOf(true, true, cfg.customBackgroundHex != null, cfg.customSurfaceHex != null)

                    Column(
                        modifier = Modifier.padding(bottom = CadenceSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = rowHPad, end = CadenceSpacing.xs, top = CadenceSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FullWidthSectionHeader("Custom Palette Studio", Modifier.weight(1f))
                            if (cfg.customBackgroundHex != null || cfg.customSurfaceHex != null) {
                                TextButton(
                                    onClick = { viewModel.updateThemeConfig { it.copy(customBackgroundHex = null, customSurfaceHex = null) } },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) { SingleLineButtonLabel("RESET BG") }
                            }
                        }

                        // 2x2 Color Role Selector Tiles
                        Column(
                            modifier = Modifier.padding(horizontal = rowHPad),
                            verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                        ) {
                            listOf(0 to 1, 2 to 3).forEach { (leftIdx, rightIdx) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                                ) {
                                    listOf(leftIdx, rightIdx).forEach { idx ->
                                        val isActive = editingTarget == idx
                                        val slotColor = Color(roleHexes[idx])
                                        val slotHexText = if (roleIsCustom[idx]) {
                                            String.format("#%06X", roleHexes[idx].toInt() and 0xFFFFFF)
                                        } else {
                                            "Auto"
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(CadenceRadius.sm),
                                            color = if (isActive) ext.primaryContainer.copy(alpha = 0.45f) else ext.tonalSurface,
                                            border = BorderStroke(
                                                width = if (isActive) 1.5.dp else 0.7.dp,
                                                color = if (isActive) MaterialTheme.colors.primary else ext.subtleBorder
                                            ),
                                            elevation = 0.dp,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 52.dp)
                                                .cadencePressScale(enabled = LocalGesturePrefs.current.cardQuickGestures)
                                                .clickable { editingTarget = idx }
                                                .testTag("theme_color_slot_${roleNames[idx].lowercase()}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .background(slotColor)
                                                        .border(1.dp, ext.subtleBorder, CircleShape)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = roleNames[idx],
                                                        style = MaterialTheme.typography.caption,
                                                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                                        color = if (isActive) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = slotHexText,
                                                        fontFamily = JetBrainsMonoFamily,
                                                        style = MaterialTheme.typography.overline.tabular(),
                                                        color = ext.subtleText,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Divider(color = ext.dividerColor, thickness = 0.6.dp)

                        // Active Role Inspector & Quick Hex Tools
                        Column(
                            modifier = Modifier.padding(horizontal = rowHPad),
                            verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(displayedHex))
                                        .border(1.5.dp, MaterialTheme.colors.onSurface.copy(alpha = 0.3f), CircleShape)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${roleNames[editingTarget]} • $activeHexFormatted",
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.subtitle2.tabular(),
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "H ${hue.toInt()}° • S ${(sat * 100).toInt()}% • V ${(valBright * 100).toInt()}%",
                                        style = MaterialTheme.typography.caption.tabular(),
                                        color = ext.subtleText,
                                        maxLines = 1
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        hexInput = activeHexFormatted
                                        hexInputError = false
                                        showHexDialog = true
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Hex", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(activeHexFormatted))
                                        viewModel.showMessage("Copied $activeHexFormatted")
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(AppIcons.ContentCopy, contentDescription = "Copy Hex", modifier = Modifier.size(18.dp))
                                }
                            }

                            // 2D Saturation / Value Picker
                            val pureHueColor = remember(hue) { Color.hsv(hue.coerceIn(0f, 360f), 1f, 1f) }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(164.dp)
                                    .clip(RoundedCornerShape(CadenceRadius.sm))
                                    .border(0.8.dp, ext.subtleBorder, RoundedCornerShape(CadenceRadius.sm))
                                    .pointerInput(hue, editingTarget) {
                                        detectTapGestures { offset ->
                                            val w = size.width.toFloat().coerceAtLeast(1f)
                                            val h = size.height.toFloat().coerceAtLeast(1f)
                                            val nextSat = (offset.x / w).coerceIn(0f, 1f)
                                            val nextVal = (1f - offset.y / h).coerceIn(0.04f, 1f)
                                            sat = nextSat
                                            valBright = nextVal
                                            val cInt = android.graphics.Color.HSVToColor(floatArrayOf(hue, nextSat, nextVal))
                                            applyPickedHex(cInt.toLong() and 0xFFFFFFFFL)
                                        }
                                    }
                                    .pointerInput(hue, editingTarget) {
                                        detectDragGestures(
                                            onDrag = { change, _ ->
                                                change.consume()
                                                val w = size.width.toFloat().coerceAtLeast(1f)
                                                val h = size.height.toFloat().coerceAtLeast(1f)
                                                val nextSat = (change.position.x / w).coerceIn(0f, 1f)
                                                val nextVal = (1f - change.position.y / h).coerceIn(0.04f, 1f)
                                                sat = nextSat
                                                valBright = nextVal
                                                val cInt = android.graphics.Color.HSVToColor(floatArrayOf(hue, nextSat, nextVal))
                                                previewPickedHex = cInt.toLong() and 0xFFFFFFFFL
                                            },
                                            onDragEnd = {
                                                val committed = previewPickedHex
                                                    ?: (android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, valBright)).toLong() and 0xFFFFFFFFL)
                                                previewPickedHex = null
                                                applyPickedHex(committed)
                                            },
                                            onDragCancel = {
                                                previewPickedHex = null
                                            }
                                        )
                                    }
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawRect(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(Color.White, pureHueColor)
                                        )
                                    )
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, Color.Black)
                                        )
                                    )
                                    val cx = (sat.coerceIn(0f, 1f)) * size.width
                                    val cy = (1f - valBright.coerceIn(0f, 1f)) * size.height
                                    drawCircle(
                                        color = Color.Black.copy(alpha = 0.55f),
                                        radius = 10.dp.toPx(),
                                        center = Offset(cx, cy),
                                        style = Stroke(width = 2.dp.toPx())
                                    )
                                    drawCircle(
                                        color = Color.White,
                                        radius = 8.dp.toPx(),
                                        center = Offset(cx, cy),
                                        style = Stroke(width = 2.2.dp.toPx())
                                    )
                                }
                            }

                            // Rainbow Hue Spectrum Bar
                            val hueSpectrum = remember {
                                listOf(
                                    Color.hsv(0f, 1f, 1f),
                                    Color.hsv(60f, 1f, 1f),
                                    Color.hsv(120f, 1f, 1f),
                                    Color.hsv(180f, 1f, 1f),
                                    Color.hsv(240f, 1f, 1f),
                                    Color.hsv(300f, 1f, 1f),
                                    Color.hsv(360f, 1f, 1f)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(CadenceRadius.sm))
                                    .border(0.8.dp, ext.subtleBorder, RoundedCornerShape(CadenceRadius.sm))
                                    .pointerInput(sat, valBright, editingTarget) {
                                        detectTapGestures { offset ->
                                            val w = size.width.toFloat().coerceAtLeast(1f)
                                            val nextHue = ((offset.x / w) * 360f).coerceIn(0f, 360f)
                                            hue = nextHue
                                            previewPickedHex = null
                                            val cInt = android.graphics.Color.HSVToColor(floatArrayOf(nextHue, sat, valBright))
                                            applyPickedHex(cInt.toLong() and 0xFFFFFFFFL)
                                        }
                                    }
                                    .pointerInput(sat, valBright, editingTarget) {
                                        detectDragGestures(
                                            onDrag = { change, _ ->
                                                change.consume()
                                                val w = size.width.toFloat().coerceAtLeast(1f)
                                                val nextHue = ((change.position.x / w) * 360f).coerceIn(0f, 360f)
                                                hue = nextHue
                                                val cInt = android.graphics.Color.HSVToColor(floatArrayOf(nextHue, sat, valBright))
                                                previewPickedHex = cInt.toLong() and 0xFFFFFFFFL
                                            },
                                            onDragEnd = {
                                                val committed = previewPickedHex
                                                    ?: (android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, valBright)).toLong() and 0xFFFFFFFFL)
                                                previewPickedHex = null
                                                applyPickedHex(committed)
                                            },
                                            onDragCancel = {
                                                previewPickedHex = null
                                            }
                                        )
                                    }
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawRect(brush = Brush.horizontalGradient(colors = hueSpectrum))
                                    val hx = (hue.coerceIn(0f, 360f) / 360f) * size.width
                                    drawCircle(
                                        color = Color.Black.copy(alpha = 0.55f),
                                        radius = 9.dp.toPx(),
                                        center = Offset(hx, size.height / 2f),
                                        style = Stroke(width = 2.dp.toPx())
                                    )
                                    drawCircle(
                                        color = Color.White,
                                        radius = 7.dp.toPx(),
                                        center = Offset(hx, size.height / 2f),
                                        style = Stroke(width = 2.dp.toPx())
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val raw = clipboardManager.getText()?.text?.trim().orEmpty().removePrefix("#")
                                        val parsedRgb = raw.toLongOrNull(16)
                                        if (raw.length == 6 && parsedRgb != null) {
                                            applyPickedHex(0xFF000000L or parsedRgb)
                                            viewModel.showMessage("Applied #${raw.uppercase()}")
                                        } else {
                                            viewModel.showMessage("Copy a 6-digit hex code (e.g. #4F46E5) first.")
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .cadencePressScale()
                                ) {
                                    SingleLineButtonLabel("PASTE HEX")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val arr = FloatArray(3)
                                        android.graphics.Color.colorToHSV(cfg.primaryHex.toInt(), arr)
                                        arr[0] = (arr[0] + 150f) % 360f
                                        arr[1] = (arr[1] * 0.85f).coerceIn(0.30f, 0.92f)
                                        arr[2] = arr[2].coerceIn(0.45f, 0.95f)
                                        val harmInt = android.graphics.Color.HSVToColor(arr)
                                        viewModel.updateThemeConfig {
                                            it.copy(presetId = "custom", secondaryHex = harmInt.toLong() and 0xFFFFFFFFL)
                                        }
                                        viewModel.showMessage("Harmonized secondary accent from primary.")
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .cadencePressScale()
                                        .cadenceHoldToInspect {
                                            val arr = FloatArray(3)
                                            android.graphics.Color.colorToHSV(cfg.primaryHex.toInt(), arr)
                                            arr[0] = (arr[0] + 90f) % 360f
                                            arr[1] = 0.72f
                                            arr[2] = 0.88f
                                            val altInt = android.graphics.Color.HSVToColor(arr)
                                            viewModel.updateThemeConfig {
                                                it.copy(presetId = "custom", secondaryHex = altInt.toLong() and 0xFFFFFFFFL)
                                            }
                                            viewModel.showMessage("Applied split-complementary accent")
                                        }
                                ) {
                                    Icon(AppIcons.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    SingleLineButtonLabel("HARMONIZE")
                                }
                            }
                        }

                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        Text(
                            text = "Quick Swatches",
                            style = MaterialTheme.typography.caption,
                            color = ext.subtleText,
                            modifier = Modifier.padding(horizontal = rowHPad)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = rowHPad),
                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                        ) {
                            items(ThemeSwatchColors) { swatch ->
                                val swatchHex = swatch.toArgb().toLong() and 0xFFFFFFFFL
                                val isSelected = swatchHex == activeHex
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(
                                            width = if (isSelected) 2.dp else 0.7.dp,
                                            color = if (isSelected) MaterialTheme.colors.onSurface else ext.subtleBorder,
                                            shape = CircleShape
                                        )
                                        .clickable { applyPickedHex(swatchHex) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                Spacer(Modifier.height(CadenceSpacing.sm))
            }

            // Band 5: Artwork-Adaptive Mode
            item {
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        FullWidthSectionHeader(
                            "Artwork-Adaptive Mode",
                            Modifier.padding(horizontal = rowHPad, vertical = CadenceSpacing.sm)
                        )
                        SettingSwitchRow(
                            title = "Extract Palette from Album Art",
                            subtitle = "Adapts Now Playing and Lyrics reader accents",
                            checked = cfg.useArtworkColors,
                            horizontalPadding = rowHPad,
                            icon = AppIcons.AutoAwesome
                        ) { checked -> viewModel.updateThemeConfig { it.copy(useArtworkColors = checked) } }
                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                        SettingSwitchRow(
                            title = "Apply Artwork Colors App-Wide",
                            subtitle = "Overrides accent across all tabs while playing",
                            checked = cfg.artworkThemeAppWide && cfg.useArtworkColors,
                            horizontalPadding = rowHPad,
                            icon = AppIcons.Palette
                        ) { checked ->
                            if (cfg.useArtworkColors) {
                                viewModel.updateThemeConfig { it.copy(artworkThemeAppWide = checked) }
                            } else {
                                viewModel.showMessage("Enable 'Extract Palette from Album Art' first.")
                            }
                        }
                        if (cfg.useArtworkColors) {
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            SettingsDropdownRow(
                                title = "Cover Palette Intensity",
                                subtitle = "Strength of extracted cover tinting",
                                selectedLabel = cfg.artworkThemeIntensity.label,
                                options = ArtworkThemeIntensity.entries.map { level ->
                                    SettingsOptionItem(level, level.label)
                                },
                                selectedValue = cfg.artworkThemeIntensity,
                                onSelect = { level ->
                                    viewModel.updateThemeConfig { it.copy(artworkThemeIntensity = level) }
                                },
                                icon = AppIcons.Tune
                            )
                        }
                        if (artworkPalette != null) {
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = rowHPad, vertical = CadenceSpacing.sm),
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Active cover swatches:", style = MaterialTheme.typography.caption, color = ext.subtleText)
                                Box(Modifier.size(18.dp).clip(CircleShape).background(artworkPalette.vibrant))
                                Box(Modifier.size(18.dp).clip(CircleShape).background(artworkPalette.dominant))
                                Box(Modifier.size(18.dp).clip(CircleShape).background(artworkPalette.muted))
                                Spacer(Modifier.weight(1f))
                                OutlinedButton(
                                    onClick = {
                                        viewModel.pinArtworkPaletteAsCustomTheme(
                                            vibrantHex = artworkPalette.vibrant.toArgb().toLong() and 0xFFFFFFFFL,
                                            mutedHex = artworkPalette.muted.toArgb().toLong() and 0xFFFFFFFFL
                                        )
                                    },
                                    shape = RoundedCornerShape(CadenceRadius.sm),
                                    border = BorderStroke(1.dp, MaterialTheme.colors.primary.copy(alpha = 0.55f)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(AppIcons.PushPin, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    SingleLineButtonLabel("PIN PALETTE", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.primary)
                                }
                            }
                        }
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                Spacer(Modifier.height(CadenceSpacing.sm))
            }

            // Band 6: Layout, Density & Styles
            item {
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        FullWidthSectionHeader(
                            "Layout, Density & Styles",
                            Modifier.padding(horizontal = rowHPad, vertical = CadenceSpacing.sm)
                        )
                        SettingsDropdownRow(
                            title = "Font Family",
                            selectedLabel = cfg.fontFamily.label,
                            options = AppFontFamily.entries.map { SettingsOptionItem(it, it.label) },
                            selectedValue = cfg.fontFamily,
                            onSelect = { fontOpt -> viewModel.updateThemeConfig { it.copy(fontFamily = fontOpt) } },
                            icon = AppIcons.FormatSize
                        )
                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                        SettingsDropdownRow(
                            title = "Container Style",
                            selectedLabel = cfg.cardAppearance.label,
                            options = CardAppearance.entries.map { SettingsOptionItem(it, it.label) },
                            selectedValue = cfg.cardAppearance,
                            onSelect = { ca -> viewModel.updateThemeConfig { it.copy(cardAppearance = ca) } },
                            icon = AppIcons.Layers
                        )
                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                        SettingsDropdownRow(
                            title = "List Density",
                            selectedLabel = cfg.density.label,
                            options = UiDensity.entries.map { SettingsOptionItem(it, it.label) },
                            selectedValue = cfg.density,
                            onSelect = { d -> viewModel.updateThemeConfig { it.copy(density = d) } },
                            icon = AppIcons.DensityMedium
                        )
                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                        SettingsDropdownRow(
                            title = "Now Playing Layout",
                            selectedLabel = cfg.nowPlayingStyle.label,
                            options = NowPlayingStyle.entries.map { SettingsOptionItem(it, it.label) },
                            selectedValue = cfg.nowPlayingStyle,
                            onSelect = { s -> viewModel.updateThemeConfig { it.copy(nowPlayingStyle = s) } },
                            icon = Icons.Default.PlayArrow
                        )
                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                        SettingsDropdownRow(
                            title = "Mini Player Style",
                            selectedLabel = cfg.miniPlayerStyle.label,
                            options = MiniPlayerStyle.entries.map { SettingsOptionItem(it, it.label) },
                            selectedValue = cfg.miniPlayerStyle,
                            onSelect = { m -> viewModel.updateThemeConfig { it.copy(miniPlayerStyle = m) } },
                            icon = AppIcons.Tune
                        )
                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                        val themeGesturePrefs = LocalGesturePrefs.current
                        var cornerDraft by remember(cfg.artworkCornerRadiusDp) { mutableFloatStateOf(cfg.artworkCornerRadiusDp.toFloat()) }
                        var fontScaleDraft by remember(cfg.fontScale) { mutableFloatStateOf(cfg.fontScale) }
                        Column(modifier = Modifier.padding(horizontal = rowHPad, vertical = CadenceSpacing.sm)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .cadenceSliderDoubleTapReset(
                                        enabled = themeGesturePrefs.doubleTapSliderReset,
                                        hapticEnabled = themeGesturePrefs.hapticFeedback
                                    ) {
                                        cornerDraft = 12f
                                        viewModel.updateThemeConfig { it.copy(artworkCornerRadiusDp = 12) }
                                    }
                            ) {
                                Text("Artwork Corner Radius: ${cornerDraft.toInt()} dp", style = MaterialTheme.typography.caption.tabular())
                                Slider(
                                    value = cornerDraft,
                                    onValueChange = { v -> cornerDraft = v },
                                    onValueChangeFinished = {
                                        val committed = cornerDraft.toInt()
                                        viewModel.updateThemeConfig { it.copy(artworkCornerRadiusDp = committed) }
                                    },
                                    valueRange = 0f..24f
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .cadenceSliderDoubleTapReset(
                                        enabled = themeGesturePrefs.doubleTapSliderReset,
                                        hapticEnabled = themeGesturePrefs.hapticFeedback
                                    ) {
                                        fontScaleDraft = 1.0f
                                        viewModel.updateThemeConfig { it.copy(fontScale = 1.0f) }
                                    }
                            ) {
                                Text("Font Scale: ${String.format("%.2fx", fontScaleDraft)}", style = MaterialTheme.typography.caption.tabular())
                                Slider(
                                    value = fontScaleDraft,
                                    onValueChange = { v -> fontScaleDraft = v },
                                    onValueChangeFinished = {
                                        val committed = fontScaleDraft
                                        viewModel.updateThemeConfig { it.copy(fontScale = committed) }
                                    },
                                    valueRange = 0.85f..1.25f
                                )
                            }
                        }
                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                        SettingSwitchRow(
                            title = "Reduced Motion Mode",
                            subtitle = "Minimizes heavy animations on older hardware",
                            checked = cfg.reducedMotion,
                            horizontalPadding = rowHPad,
                            icon = AppIcons.Bolt
                        ) { r -> viewModel.updateThemeConfig { it.copy(reducedMotion = r) } }
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
            }
        }
    }
}

private enum class SettingsCategory(
    val title: String,
    val subtitle: String,
    val keywords: String,
    val icon: ImageVector
) {
    APPEARANCE("Appearance & Material You", "Theme Studio, tonal style, font, FAB buttons & LiteSpeed", "font typography theme color material you dark light amoled tab bar icons rating litespeed fab floating action button play shuffle search playlist", AppIcons.Palette),
    PLAYBACK("Playback, Gestures & Audio", "Speed, pitch, sleep timer, crossfade, gestures & balance", "crossfade speed pitch sleep timer replaygain preamp skip swipe screen on live lyrics notification lock screen seek shake balance mono", Icons.Default.PlayArrow),
    FLOATING_LYRICS("Floating Lyrics Overlay", "System-wide synchronized lyrics popup over all apps", "floating overlay window popup system lyrics lock touch opacity size", AppIcons.PictureInPictureAlt),
    AUDIO_EQ("Equalizer & Audio DSP", "Hardware Equalizer, Bass Boost, ReplayGain & Balance", "equalizer eq bass boost virtualizer loudness mono stereo balance", AppIcons.Equalizer),
    AUDIO_TOOLS("Tools", "Smart Search, Audio Trimmer, Merger, Deduplicator, Tag Fixer & Lyrics", "tools audio trimmer merger cut join deduplicator duplicate tag fixer batch lyrics duration repair smart search", AppIcons.Build),
    LIBRARY("Library & Scanner", "Audio permissions, exclusions, tags, track numbers & formats", "scanner folder permission exclusion track numbers nomedia hidden formats duration tags urls lrc", AppIcons.FolderOpen),
    STREAM_PODCASTS("Stream, Podcasts & Radio", "Battery Saver, scheduled Wi-Fi downloads, speed & RSS sync", "stream podcast radio battery saver schedule download wifi time sync speed skip intro silence buffer cellular home shelves", AppIcons.Podcasts),
    LYRICS_PROVIDERS("Lyrics & Online Providers", "LRCLIB, iTunes US, provider priority & API keys", "lyrics lrc lrclib itunes deezer musicbrainz discogs acoustid musixmatch api", AppIcons.Key),
    BACKUP_STORAGE("Backup, Restore & Export", "Full ZIP backup, restore & library CSV export", "backup restore zip csv export import", AppIcons.Backup),
    PRIVACY_DIAGNOSTICS("Insights, Cache & Diagnostics", "Listening charts, decoder inspector & error logs", "stats statistics insights cache history decoder logs", AppIcons.TableChart),
    DEVELOPER_TOOLS("Developer Tools", "Demo mode, low-mode overrides, diagnostics & caches", "developer tools demo mode itunes random mock metadata test library low mode litespeed override unlock vocal remover graphics artwork throttle cache simulate", AppIcons.Tune),
    ABOUT("About & Reset", "App logo, version, architecture & factory reset", "about version reset defaults", Icons.Default.Info)
}

private enum class SettingsSubPage(val title: String) {
    LIBRARY_TABS_ORDER("Library Top Tabs Order"),
    FAB_ACTIONS("Floating Action Buttons"),
    NOTIFICATION_CONTROLS("Notification & Lockscreen"),
    INDEXED_FORMATS("Indexed Audio Formats"),
    PROVIDER_KEYS_ORDER("Provider Priority & Keys"),
    DECODER_INSPECTOR("Audio Decoder & Error Logs")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    initialCategory: String = "",
    onBack: () -> Unit,
    onOpenThemeGenerator: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenTools: (Int) -> Unit = {},
    onOpenInsights: () -> Unit = {},
    onOpenSetupWizard: () -> Unit = {},
    onOpenHomeLayoutEditor: () -> Unit = {},
    onOpenTabBarEditor: () -> Unit = {},
    onOpenShortcutsSettings: () -> Unit = {},
    onOpenMiniPlayerSettings: () -> Unit = {},
    onOpenGestureSettings: () -> Unit = {},
    onOpenPlaybackSpeed: () -> Unit = {},
    onOpenSleepTimer: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val sleepState by (viewModel.container.sleepTimerController?.state
        ?: remember { kotlinx.coroutines.flow.MutableStateFlow(SleepTimerState()) }).collectAsStateWithLifecycle()
    val scanFolders by viewModel.scanFolders.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val stats by viewModel.libraryStats.collectAsStateWithLifecycle()
    val dailyStats by viewModel.dailyStats.collectAsStateWithLifecycle()
    val playbackErrors by viewModel.playbackErrors.collectAsStateWithLifecycle()
    val demoModeState by viewModel.demoModeUiState.collectAsStateWithLifecycle()
    val policyStatus by viewModel.streamController.backgroundPolicyStatus.collectAsStateWithLifecycle()
    val queuedAutoDownloads by viewModel.streamController.queuedAutoDownloads.collectAsStateWithLifecycle()
    val downloadedEpisodes by viewModel.streamController.downloadedEpisodes.collectAsStateWithLifecycle()
    val downloadedStreams by viewModel.streamController.downloadedStreams.collectAsStateWithLifecycle()
    val isRefreshingPodcasts by viewModel.streamController.isRefreshingPodcasts.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg

    var activeCategory by remember(initialCategory) {
        mutableStateOf(
            if (initialCategory.equals("FABS", ignoreCase = true)) {
                SettingsCategory.APPEARANCE
            } else {
                SettingsCategory.entries.firstOrNull { it.name.equals(initialCategory, ignoreCase = true) }
            }
        )
    }
    var activeSubPage by remember(initialCategory) {
        mutableStateOf(
            if (initialCategory.equals("FABS", ignoreCase = true)) SettingsSubPage.FAB_ACTIONS else null
        )
    }
    LaunchedEffect(initialCategory) {
        if (initialCategory.equals("FABS", ignoreCase = true)) {
            activeCategory = SettingsCategory.APPEARANCE
            activeSubPage = SettingsSubPage.FAB_ACTIONS
        } else if (initialCategory.isNotBlank()) {
            val matched = SettingsCategory.entries.firstOrNull { it.name.equals(initialCategory, ignoreCase = true) }
            if (matched != null) {
                activeCategory = matched
                activeSubPage = null
            }
        }
    }
    var settingsSearchQuery by remember { mutableStateOf("") }
    var storageRefreshTick by remember { mutableIntStateOf(0) }
    var defaultPlayerRefreshTick by remember { mutableIntStateOf(0) }
    val codecSupport = remember { AudioFormatSupport.probeDeviceAudioCodecs() }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showDailyScheduleTimeDialog by remember { mutableStateOf(false) }
    var showClearOfflineConfirm by remember { mutableStateOf(false) }
    val rootListState = rememberLazyListState()
    val detailListState = rememberLazyListState()

    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (Settings.canDrawOverlays(context)) {
            viewModel.setLyricsOverlayEnabled(true)
            viewModel.showMessage("Floating lyrics permission granted.")
        }
    }

    val defaultPlayerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        defaultPlayerRefreshTick++
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                storageRefreshTick++
                defaultPlayerRefreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var isWideScreen by remember { mutableStateOf(false) }

    BackHandler(enabled = activeSubPage != null || (!isWideScreen && activeCategory != null)) {
        when {
            activeSubPage != null -> activeSubPage = null
            !isWideScreen && activeCategory != null -> activeCategory = null
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        storageRefreshTick++
        if (results.values.any { it }) {
            viewModel.showMessage("Device audio access granted. Scanning library...")
            viewModel.triggerLibraryScan()
        } else {
            viewModel.showMessage("Audio access was denied. Grant permission in App Info to scan music.")
        }
    }

    val openFolderTreeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.addUserSafFolder(uri)
            storageRefreshTick++
        }
    }

    val backupExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) viewModel.exportZipBackup(uri)
    }

    val backupImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importZipBackup(uri)
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) viewModel.exportLibraryCsv(uri)
    }

    val opmlImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val xml = kotlinx.coroutines.withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                    }.getOrDefault("")
                }
                if (xml.isBlank()) {
                    viewModel.showMessage("Could not read selected OPML file.")
                } else {
                    viewModel.streamController.importOpmlXml(xml)
                }
            }
        }
    }

    val opmlExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/x-opml")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val xml = viewModel.streamController.buildSubscribedOpmlXml()
                val ok = kotlinx.coroutines.withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(xml.toByteArray(Charsets.UTF_8))
                        } != null
                    }.getOrDefault(false)
                }
                viewModel.showMessage(if (ok) "Exported podcast OPML subscriptions." else "Failed to write OPML file.")
            }
        }
    }

    fun update(block: (AppSettingsSnapshot) -> AppSettingsSnapshot) {
        scope.launch {
            viewModel.container.settingsRepository.updateSettings(block)
            val updated = viewModel.container.settingsRepository.currentSettings()
            viewModel.container.streamBackgroundScheduler.syncSchedule(updated)
            viewModel.streamController.refreshPolicyStatus()
            viewModel.container.playerConnection.notifyServiceSettingsChanged()
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset All Settings?", style = MaterialTheme.typography.h6) },
            text = { Text("Restores theme, playback, scanner, and provider preferences to defaults.") },
            confirmButton = {
                Button(
                    elevation = if (ext.isLiteSpeed) ButtonDefaults.elevation(0.dp, 0.dp) else ButtonDefaults.elevation(0.dp, 2.dp),
                    onClick = {
                        viewModel.resetAllSettingsCleanly()
                        showResetConfirm = false
                    }
                ) { SingleLineButtonLabel("RESET") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { SingleLineButtonLabel("CANCEL") }
            }
        )
    }

    if (showDailyScheduleTimeDialog) {
        var draftHour by remember(settings.podcastAutoDownloadHour) { mutableIntStateOf(settings.podcastAutoDownloadHour.coerceIn(0, 23)) }
        var draftMinute by remember(settings.podcastAutoDownloadMinute) { mutableIntStateOf(settings.podcastAutoDownloadMinute.coerceIn(0, 59)) }
        AlertDialog(
            onDismissRequest = { showDailyScheduleTimeDialog = false },
            title = { Text("Daily Auto-Download Time", style = MaterialTheme.typography.h6) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(CadenceSpacing.md)) {
                    Text(
                        "Scheduled episodes and new feed releases will download automatically after this time when Wi-Fi & Battery Saver conditions allow.",
                        style = MaterialTheme.typography.caption,
                        color = ext.subtleText
                    )
                    Surface(
                        shape = RoundedCornerShape(CadenceRadius.md),
                        color = ext.elevatedSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(CadenceSpacing.md),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                IconButton(onClick = { draftHour = (draftHour + 1) % 24 }) {
                                    Icon(AppIcons.ArrowUpward, contentDescription = "Increase hour")
                                }
                                Text(
                                    text = String.format(Locale.US, "%02d", draftHour),
                                    style = MaterialTheme.typography.h5.tabular(),
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(onClick = { draftHour = (draftHour + 23) % 24 }) {
                                    Icon(AppIcons.ArrowDownward, contentDescription = "Decrease hour")
                                }
                            }
                            Text(":", style = MaterialTheme.typography.h4, fontWeight = FontWeight.Bold)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                IconButton(onClick = { draftMinute = (draftMinute + 15) % 60 }) {
                                    Icon(AppIcons.ArrowUpward, contentDescription = "Increase minute")
                                }
                                Text(
                                    text = String.format(Locale.US, "%02d", draftMinute),
                                    style = MaterialTheme.typography.h5.tabular(),
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(onClick = { draftMinute = (draftMinute + 45) % 60 }) {
                                    Icon(AppIcons.ArrowDownward, contentDescription = "Decrease minute")
                                }
                            }
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(2 to 0, 6 to 0, 8 to 30, 22 to 0).forEach { (h, m) ->
                            val label = String.format(Locale.US, "%02d:%02d", h, m)
                            CadenceFilterChip(
                                selected = draftHour == h && draftMinute == m,
                                onClick = { draftHour = h; draftMinute = m },
                                label = label
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    elevation = cadenceButtonElevation(),
                    onClick = {
                        update {
                            it.copy(
                                podcastAutoDownloadScheduleMode = PodcastDownloadScheduleMode.DAILY_TIME,
                                podcastAutoDownloadHour = draftHour,
                                podcastAutoDownloadMinute = draftMinute
                            )
                        }
                        showDailyScheduleTimeDialog = false
                    }
                ) { SingleLineButtonLabel("SAVE TIME") }
            },
            dismissButton = {
                TextButton(onClick = { showDailyScheduleTimeDialog = false }) { SingleLineButtonLabel("CANCEL") }
            }
        )
    }

    if (showClearOfflineConfirm) {
        AlertDialog(
            onDismissRequest = { showClearOfflineConfirm = false },
            title = { Text("Clear Offline Downloads?", style = MaterialTheme.typography.h6) },
            text = { Text("Deletes all downloaded podcast episodes and saved stream audio files from device storage.") },
            confirmButton = {
                Button(
                    elevation = cadenceButtonElevation(),
                    onClick = {
                        viewModel.streamController.clearAllOfflineDownloads()
                        showClearOfflineConfirm = false
                    }
                ) { SingleLineButtonLabel("DELETE ALL") }
            },
            dismissButton = {
                TextButton(onClick = { showClearOfflineConfirm = false }) { SingleLineButtonLabel("CANCEL") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .testTag("settings_screen")
    ) {
        CadenceAdaptiveTopBar(
            elevation = 0.dp,
            modifier = Modifier.cadenceDoubleTapHeaderToTop(
                enabled = gesturePrefs.doubleTapHeaderScrollTop,
                hapticEnabled = gesturePrefs.hapticFeedback
            ) {
                scope.launch {
                    if (activeCategory == null) rootListState.scrollToItem(0)
                    else detailListState.scrollToItem(0)
                }
            },
            title = {
                Text(
                    text = if (isWideScreen) {
                        activeSubPage?.title ?: "Settings"
                    } else {
                        activeSubPage?.title ?: activeCategory?.title ?: "Settings"
                    },
                    style = MaterialTheme.typography.h6,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = {
                        when {
                            activeSubPage != null -> activeSubPage = null
                            !isWideScreen && activeCategory != null -> activeCategory = null
                            else -> onBack()
                        }
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )
        Divider(color = ext.dividerColor, thickness = 0.6.dp)

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val twoPane = maxWidth >= 720.dp
            if (isWideScreen != twoPane) {
                isWideScreen = twoPane
            }
            val selectedCategoryForPane = activeCategory ?: if (twoPane) SettingsCategory.APPEARANCE else null

            val renderCategoryList: @Composable (Modifier) -> Unit = { paneModifier ->
                val trimmedQ = settingsSearchQuery.trim().lowercase()
                val filteredCats = remember(trimmedQ) {
                    if (trimmedQ.isBlank()) SettingsCategory.entries
                    else SettingsCategory.entries.filter {
                        it.title.lowercase().contains(trimmedQ) ||
                            it.subtitle.lowercase().contains(trimmedQ) ||
                            it.keywords.contains(trimmedQ)
                    }
                }

                Column(modifier = paneModifier) {
                    CadenceInlineSearchBar(
                        query = settingsSearchQuery,
                        onQueryChange = { settingsSearchQuery = it },
                        placeholder = "Search settings (Material You, LiteSpeed, EQ, overlay...)"
                    )
                    LazyColumn(
                        state = rootListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = CadenceSpacing.xxl)
                    ) {
                        items(filteredCats, key = { it.name }) { cat ->
                            val statusSummary = when (cat) {
                                SettingsCategory.APPEARANCE -> "${settings.themeConfig.tonalStyle.label} • ${settings.themeConfig.fontFamily.label}"
                                SettingsCategory.PLAYBACK -> buildString {
                                    append("Speed ${String.format("%.2fx", playbackState.playbackSpeed)} • Crossfade ${settings.crossfadeSeconds.toInt()}s")
                                    if (sleepState.mode != SleepTimerMode.OFF) {
                                        append(" • Timer active")
                                    }
                                }
                                SettingsCategory.FLOATING_LYRICS -> if (settings.lyricsOverlayEnabled && Settings.canDrawOverlays(context)) "Active over all apps" else "Disabled"
                                SettingsCategory.AUDIO_EQ -> if (settings.equalizerEnabled) "Active (${settings.equalizerSelectedPreset})" else "Bypassed"
                                SettingsCategory.AUDIO_TOOLS -> "${stats?.totalTracks ?: 0} tracks • Trimmer, Merger, Tag & Lyric tools"
                                SettingsCategory.LIBRARY -> {
                                    val folderCount = scanFolders.count { !it.isExcluded }
                                    if (settings.scanOnlyUserFolders) {
                                        "${stats?.totalTracks ?: 0} tracks • $folderCount selected folder(s)"
                                    } else {
                                        "${stats?.totalTracks ?: 0} tracks • All device audio"
                                    }
                                }
                                SettingsCategory.STREAM_PODCASTS -> buildString {
                                    append(if (settings.streamBatterySaverEnabled) "Battery Saver On (${settings.streamBatterySaverThresholdPct}%)" else "Battery Saver Off")
                                    append(" • ")
                                    append(settings.podcastAutoDownloadScheduleMode.label)
                                    if (settings.podcastDownloadWifiOnly) append(" • Wi-Fi Only")
                                }
                                SettingsCategory.LYRICS_PROVIDERS -> if (settings.networkLookupsEnabled) "Online allowed • ${settings.lyricsStorageMode.label}" else "Strictly Offline"
                                SettingsCategory.BACKUP_STORAGE -> "ZIP archive & CSV metadata export"
                                SettingsCategory.PRIVACY_DIAGNOSTICS -> "${playbackErrors.size} playback diagnostic(s)"
                                SettingsCategory.DEVELOPER_TOOLS -> {
                                    val overrideCount = listOf(
                                        settings.developerUnlockAllLowModeFeatures,
                                        settings.developerForceEnableVocalRemover,
                                        settings.developerForceFullGraphics,
                                        settings.developerForceHighResArtwork,
                                        settings.developerRemoveLowModeLimits,
                                        settings.developerSimulateLowEndDevice
                                    ).count { it }
                                    buildString {
                                        if (settings.developerDemoModeEnabled) {
                                            val demoCount = demoModeState.demoTrackCount.takeIf { it > 0 } ?: (stats?.totalTracks ?: 0)
                                            append("Demo Mode ($demoCount)")
                                        } else {
                                            append("Demo Mode off")
                                        }
                                        if (overrideCount > 0) {
                                            append(" • $overrideCount override(s)")
                                        }
                                    }
                                }
                                SettingsCategory.ABOUT -> "Cadence v${BuildConfig.VERSION_NAME}"
                            }
                            val isSelectedInRail = twoPane && selectedCategoryForPane == cat

                            Surface(
                                color = if (isSelectedInRail) ext.primaryContainer.copy(alpha = 0.28f) else Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
                            ) {
                                SettingsActionRow(
                                    title = cat.title,
                                    subtitle = "${cat.subtitle} — $statusSummary",
                                    icon = cat.icon,
                                    iconTint = MaterialTheme.colors.primary,
                                    onClick = {
                                        when (cat) {
                                            SettingsCategory.AUDIO_EQ -> onOpenEqualizer()
                                            SettingsCategory.AUDIO_TOOLS -> onOpenTools(-1)
                                            else -> {
                                                activeSubPage = null
                                                activeCategory = cat
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("settings_cat_${cat.name.lowercase()}")
                                )
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                        }
                    }
                }
            }

            val renderDetailPane: @Composable (SettingsCategory, Modifier) -> Unit = { detailCategory, paneModifier ->
                Column(modifier = paneModifier) {
                    if (twoPane) {
                        Surface(color = ext.elevatedSurface, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (activeSubPage != null) {
                                    IconButton(
                                        onClick = { activeSubPage = null },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to ${detailCategory.title}")
                                    }
                                    Spacer(Modifier.width(CadenceSpacing.xs))
                                } else {
                                    Icon(
                                        imageVector = detailCategory.icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colors.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(CadenceSpacing.sm))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activeSubPage?.title ?: detailCategory.title,
                                        style = MaterialTheme.typography.subtitle1,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (activeSubPage == null) {
                                        Text(
                                            text = detailCategory.subtitle,
                                            style = MaterialTheme.typography.caption,
                                            color = ext.subtleText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    }
                    if (activeSubPage != null) {
                        LazyColumn(
                            state = detailListState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = CadenceSpacing.xxl)
                        ) {
                            when (activeSubPage) {
                    SettingsSubPage.LIBRARY_TABS_ORDER -> item {
                        Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = CadenceSpacing.md)) {
                                Text(
                                    "Customize or hide top tabs shown in Library and Home (at least 1 tab stays visible). You can also long-press any top tab.",
                                    style = MaterialTheme.typography.caption,
                                    color = ext.subtleText,
                                    modifier = Modifier.padding(horizontal = hPad)
                                )
                                Spacer(Modifier.height(CadenceSpacing.sm))
                                val libTabs = settings.libraryTabOrder
                                val visibleLibCount = libTabs.count { it !in settings.hiddenLibraryTabs }
                                libTabs.forEachIndexed { idx, tabKey ->
                                    val isVisible = tabKey !in settings.hiddenLibraryTabs
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = hPad, vertical = 4.dp)
                                    ) {
                                        Text(tabKey.label, style = MaterialTheme.typography.body2, modifier = Modifier.weight(1f))
                                        IconButton(
                                            onClick = { viewModel.moveLibraryTab(tabKey, -1, visibleOnly = false) },
                                            enabled = idx > 0
                                        ) { Icon(AppIcons.ArrowUpward, contentDescription = "Move Up", modifier = Modifier.size(18.dp)) }
                                        IconButton(
                                            onClick = { viewModel.moveLibraryTab(tabKey, 1, visibleOnly = false) },
                                            enabled = idx < libTabs.lastIndex
                                        ) { Icon(AppIcons.ArrowDownward, contentDescription = "Move Down", modifier = Modifier.size(18.dp)) }
                                        Switch(
                                            checked = isVisible,
                                            enabled = !isVisible || visibleLibCount > 1,
                                            onCheckedChange = { show -> viewModel.toggleLibraryTabVisibility(tabKey, show) },
                                            modifier = Modifier.testTag("setting_lib_tab_${tabKey.name.lowercase()}")
                                        )
                                    }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                }
                                Spacer(Modifier.height(CadenceSpacing.md))
                                OutlinedButton(
                                    onClick = { viewModel.resetDefaultLibraryTabs() },
                                    shape = RoundedCornerShape(CadenceRadius.sm),
                                    border = BorderStroke(0.8.dp, ext.subtleBorder),
                                    contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = hPad).heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                ) {
                                    SingleLineButtonLabel("RESET DEFAULT LIBRARY TABS")
                                }
                            }
                        }
                    }

                    SettingsSubPage.FAB_ACTIONS -> item {
                        Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "Customize what each Floating Action Button does on tap, or long-press any FAB directly to edit it from its context menu.",
                                    style = MaterialTheme.typography.caption,
                                    color = ext.subtleText,
                                    modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md)
                                )
                                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                FullWidthSectionHeader(
                                    "Home & Search FABs",
                                    Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                                )
                                SettingsDropdownRow(
                                    title = "Home + Button",
                                    subtitle = settings.homeCreateFabAction.description,
                                    selectedLabel = settings.homeCreateFabAction.label,
                                    options = HomeCreateFabAction.entries.map {
                                        SettingsOptionItem(it, it.label, it.description)
                                    },
                                    selectedValue = settings.homeCreateFabAction,
                                    onSelect = { act -> viewModel.updateHomeCreateFabAction(act) },
                                    icon = Icons.Default.Add,
                                    modifier = Modifier.testTag("setting_fab_home_create")
                                )
                                Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                SettingsDropdownRow(
                                    title = "Search Filter FAB",
                                    subtitle = settings.searchSmartFabAction.description,
                                    selectedLabel = settings.searchSmartFabAction.label,
                                    options = SearchFabAction.entries.map {
                                        SettingsOptionItem(it, it.label, it.description)
                                    },
                                    selectedValue = settings.searchSmartFabAction,
                                    onSelect = { act -> viewModel.updateSearchFabAction(act) },
                                    icon = Icons.Default.Search,
                                    modifier = Modifier.testTag("setting_fab_search_filter")
                                )

                                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                FullWidthSectionHeader(
                                    "Play / Shuffle FABs by Page",
                                    Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                                )
                                PlayShuffleFabPage.entries.forEachIndexed { idx, page ->
                                    val current = settings.playShuffleFabActionFor(page)
                                    val pageSubtitle = buildString {
                                        append(current.description)
                                        append(" • Default: ")
                                        append(page.defaultAction.label)
                                    }
                                    SettingsDropdownRow(
                                        title = "${page.label} Page FAB",
                                        subtitle = pageSubtitle,
                                        selectedLabel = current.label,
                                        options = PlayShuffleFabAction.entries.map {
                                            SettingsOptionItem(it, it.label, it.description)
                                        },
                                        selectedValue = current,
                                        onSelect = { act -> viewModel.updatePlayShuffleFabAction(page, act) },
                                        icon = when (current) {
                                            PlayShuffleFabAction.PLAY -> Icons.Default.PlayArrow
                                            PlayShuffleFabAction.SHUFFLE -> AppIcons.Shuffle
                                            PlayShuffleFabAction.PLAY_NEXT -> AppIcons.SkipNext
                                            PlayShuffleFabAction.ADD_TO_QUEUE -> AppIcons.QueueMusic
                                            PlayShuffleFabAction.HIDDEN -> AppIcons.VisibilityOff
                                        },
                                        modifier = Modifier.testTag("setting_fab_${page.name.lowercase()}")
                                    )
                                    if (idx < PlayShuffleFabPage.entries.lastIndex) {
                                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    }
                                }

                                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                OutlinedButton(
                                    onClick = { viewModel.resetFabActionsToDefault() },
                                    shape = RoundedCornerShape(CadenceRadius.sm),
                                    border = BorderStroke(0.8.dp, ext.subtleBorder),
                                    contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.md)
                                        .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                        .testTag("reset_fab_defaults_button")
                                ) {
                                    SingleLineButtonLabel("RESET FAB DEFAULTS")
                                }
                            }
                        }
                    }

                    SettingsSubPage.NOTIFICATION_CONTROLS -> item {
                        Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "Customize media notification buttons on Android shade and lockscreen.",
                                    style = MaterialTheme.typography.caption,
                                    color = ext.subtleText,
                                    modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md)
                                )
                                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                SettingSwitchRow("Previous Track", "Allow skipping back from notification", settings.notificationShowPrevious, horizontalPadding = hPad, icon = AppIcons.SkipPrevious) { v ->
                                    update { it.copy(notificationShowPrevious = v) }
                                }
                                Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                SettingSwitchRow("Next Track", "Allow skipping forward from notification", settings.notificationShowNext, horizontalPadding = hPad, icon = AppIcons.SkipNext) { v ->
                                    update { it.copy(notificationShowNext = v) }
                                }
                                Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                SettingSwitchRow("Favorite / Heart Toggle", "Toggle track favorite directly from lockscreen", settings.notificationShowFavorite, horizontalPadding = hPad, icon = Icons.Default.Favorite) { v ->
                                    update { it.copy(notificationShowFavorite = v) }
                                }
                                Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                SettingSwitchRow("Seek Back (${settings.seekIntervalSec}s)", "Custom rewind command button", settings.notificationShowSeekBack, horizontalPadding = hPad, icon = AppIcons.Replay10) { v ->
                                    update { it.copy(notificationShowSeekBack = v) }
                                }
                                Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                SettingSwitchRow("Seek Forward (${settings.seekIntervalSec}s)", "Custom fast-forward command button", settings.notificationShowSeekForward, horizontalPadding = hPad, icon = AppIcons.Forward10) { v ->
                                    update { it.copy(notificationShowSeekForward = v) }
                                }
                                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                SettingSwitchRow(
                                    title = "Full Lock Screen Player",
                                    subtitle = "Display Cadence cover art, synced lyrics, and controls over device lock screen while playing",
                                    checked = settings.lockScreenPlayerEnabled,
                                    horizontalPadding = hPad,
                                    icon = AppIcons.Lock
                                ) { v -> update { it.copy(lockScreenPlayerEnabled = v) } }
                                OutlinedButton(
                                    onClick = {
                                        context.startActivity(Intent(context, LockScreenPlayerActivity::class.java))
                                    },
                                    shape = RoundedCornerShape(CadenceRadius.sm),
                                    border = BorderStroke(0.8.dp, ext.subtleBorder),
                                    contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.md)
                                        .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                        .testTag("preview_lock_screen_player_button")
                                ) {
                                    SingleLineButtonLabel("PREVIEW LOCK SCREEN PLAYER")
                                }
                            }
                        }
                    }

                    SettingsSubPage.INDEXED_FORMATS -> item {
                        Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "Choose which audio container/codec extensions Cadence indexes during storage scans.",
                                    style = MaterialTheme.typography.caption,
                                    color = ext.subtleText,
                                    modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md)
                                )
                                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                listOf("MP3", "FLAC", "M4A", "AAC", "OGG", "OPUS", "WAV", "ALAC", "AIFF", "WMA", "APE").forEach { fmt ->
                                    val enabled = fmt in settings.enabledFormats
                                    SettingSwitchRow(
                                        title = fmt,
                                        subtitle = if (enabled) "Included in library scan" else "Ignored during scan",
                                        checked = enabled,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.AudioFile
                                    ) { check ->
                                        val next = if (!check && settings.enabledFormats.size > 1) settings.enabledFormats - fmt else settings.enabledFormats + fmt
                                        update { it.copy(enabledFormats = next) }
                                    }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                }
                            }
                        }
                    }

                    SettingsSubPage.PROVIDER_KEYS_ORDER -> item {
                        Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                            ) {
                                FullWidthSectionHeader("Metadata Provider Priority")
                                settings.metadataProviderPriority.forEachIndexed { idx, pid ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${idx + 1}. ${pid.displayName}", style = MaterialTheme.typography.body2)
                                            Text(
                                                text = if (pid.requiresKey) "Optional user key" else "No API key needed",
                                                style = MaterialTheme.typography.caption,
                                                color = if (pid.requiresKey) ext.subtleText else MaterialTheme.colors.primary
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                if (idx > 0) {
                                                    val list = settings.metadataProviderPriority.toMutableList()
                                                    val m = list.removeAt(idx); list.add(idx - 1, m)
                                                    update { it.copy(metadataProviderPriority = list) }
                                                }
                                            },
                                            enabled = idx > 0
                                        ) { Icon(AppIcons.ArrowUpward, contentDescription = "Move Up", modifier = Modifier.size(18.dp)) }
                                        IconButton(
                                            onClick = {
                                                if (idx < settings.metadataProviderPriority.lastIndex) {
                                                    val list = settings.metadataProviderPriority.toMutableList()
                                                    val m = list.removeAt(idx); list.add(idx + 1, m)
                                                    update { it.copy(metadataProviderPriority = list) }
                                                }
                                            },
                                            enabled = idx < settings.metadataProviderPriority.lastIndex
                                        ) { Icon(AppIcons.ArrowDownward, contentDescription = "Move Down", modifier = Modifier.size(18.dp)) }
                                    }
                                    Divider(color = ext.dividerColor)
                                }

                                Spacer(Modifier.height(CadenceSpacing.xs))
                                FullWidthSectionHeader("Optional Provider API Keys")
                                Text(
                                    "US iTunes Search, LRCLIB, MusicBrainz, Cover Art Archive, and Deezer work with zero API keys. Enter keys below only if you want optional Discogs, AcoustID, or Musixmatch lookups.",
                                    style = MaterialTheme.typography.caption,
                                    color = ext.subtleText
                                )
                                var discogsTok by remember(settings.discogsTokenOverride) { mutableStateOf(settings.discogsTokenOverride) }
                                var acoustKey by remember(settings.acoustIdKeyOverride) { mutableStateOf(settings.acoustIdKeyOverride) }
                                var mxmKey by remember(settings.musixmatchKeyOverride) { mutableStateOf(settings.musixmatchKeyOverride) }

                                OutlinedTextField(
                                    value = discogsTok,
                                    onValueChange = { discogsTok = it },
                                    label = { Text("Discogs Personal Token (Optional)") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = acoustKey,
                                    onValueChange = { acoustKey = it },
                                    label = { Text("AcoustID API Key (Optional)") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = mxmKey,
                                    onValueChange = { mxmKey = it },
                                    label = { Text("Musixmatch API Key (Optional)") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = {
                                            discogsTok = ""
                                            acoustKey = ""
                                            mxmKey = ""
                                            update {
                                                it.copy(
                                                    appleMusicTokenOverride = "",
                                                    discogsTokenOverride = "",
                                                    acoustIdKeyOverride = "",
                                                    musixmatchKeyOverride = ""
                                                )
                                            }
                                            viewModel.showMessage("Cleared optional API keys.")
                                        },
                                        shape = RoundedCornerShape(CadenceRadius.sm),
                                        border = BorderStroke(0.8.dp, ext.subtleBorder),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                    ) { SingleLineButtonLabel("CLEAR KEYS") }
                                    Button(
                                        onClick = {
                                            update {
                                                it.copy(
                                                    appleMusicTokenOverride = "",
                                                    discogsTokenOverride = discogsTok.trim(),
                                                    acoustIdKeyOverride = acoustKey.trim(),
                                                    musixmatchKeyOverride = mxmKey.trim()
                                                )
                                            }
                                            viewModel.showMessage("Saved optional API keys locally.")
                                        },
                                        shape = RoundedCornerShape(CadenceRadius.sm),
                                        elevation = if (ext.isLiteSpeed) ButtonDefaults.elevation(0.dp, 0.dp) else ButtonDefaults.elevation(0.dp, 2.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                    ) { SingleLineButtonLabel("SAVE KEYS") }
                                }
                            }
                        }
                    }

                    SettingsSubPage.DECODER_INSPECTOR -> item {
                        Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                            ) {
                                FullWidthSectionHeader("Device Audio Decoder Inspector")
                                codecSupport.forEach { info ->
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                                        Text(info.format, style = MaterialTheme.typography.subtitle2, modifier = Modifier.width(86.dp))
                                        Text(
                                            text = if (info.isSupportedByDevice) "Hardware/OS Decoder OK" else "Media3 / Limited",
                                            style = MaterialTheme.typography.caption,
                                            color = if (info.isSupportedByDevice) MaterialTheme.colors.primary else ext.subtleText,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Divider(color = ext.dividerColor)
                                }
                                if (playbackErrors.isNotEmpty()) {
                                    Spacer(Modifier.height(CadenceSpacing.sm))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("Recent Playback Diagnostics (${playbackErrors.size})", style = MaterialTheme.typography.subtitle2, color = MaterialTheme.colors.error, modifier = Modifier.weight(1f))
                                        TextButton(
                                            onClick = { viewModel.container.playbackDiagnostics.clearAll() },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) { SingleLineButtonLabel("CLEAR") }
                                    }
                                    playbackErrors.take(10).forEach { err ->
                                        Text("• ${err.message}", style = MaterialTheme.typography.caption)
                                    }
                                }
                            }
                        }
                    }

                            null -> Unit
                        }
                    }
                } else {
                    LazyColumn(
                        state = detailListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("settings_detail_list"),
                        contentPadding = PaddingValues(bottom = CadenceSpacing.xxl)
                    ) {
                        when (detailCategory) {
                    SettingsCategory.APPEARANCE -> {
                        item {
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column {
                                    SettingsActionRow(
                                        title = "Open Theme Studio",
                                        subtitle = "Full HSV color picker, AMOLED Black, curated themes & custom presets",
                                        trailingText = settings.themeConfig.presetId.uppercase(),
                                        icon = AppIcons.Palette,
                                        onClick = onOpenThemeGenerator,
                                        modifier = Modifier.testTag("open_theme_studio_button")
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    SettingsDropdownRow(
                                        title = "Base Theme Mode",
                                        subtitle = "System dark/light or true black AMOLED",
                                        selectedLabel = when (settings.themeConfig.baseMode) {
                                            ThemeBaseMode.SYSTEM -> "System"
                                            ThemeBaseMode.LIGHT -> "Light"
                                            ThemeBaseMode.DARK -> "Dark"
                                            ThemeBaseMode.AMOLED_BLACK -> "AMOLED Black"
                                        },
                                        options = listOf(
                                            SettingsOptionItem(ThemeBaseMode.SYSTEM, "System", "Matches Android dark mode"),
                                            SettingsOptionItem(ThemeBaseMode.LIGHT, "Light", "Clean bright Material surfaces"),
                                            SettingsOptionItem(ThemeBaseMode.DARK, "Dark", "Deep slate dark palette"),
                                            SettingsOptionItem(ThemeBaseMode.AMOLED_BLACK, "AMOLED Black", "Pure #000000 OLED savings")
                                        ),
                                        selectedValue = settings.themeConfig.baseMode,
                                        onSelect = { m ->
                                            viewModel.updateThemeConfig { it.copy(baseMode = m, customBackgroundHex = null, customSurfaceHex = null) }
                                        },
                                        icon = AppIcons.DarkMode
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    SettingsDropdownRow(
                                        title = "Material You Tonal Style",
                                        subtitle = settings.themeConfig.tonalStyle.description,
                                        selectedLabel = settings.themeConfig.tonalStyle.label,
                                        options = ThemeTonalStyle.entries.map {
                                            SettingsOptionItem(it, it.label, it.description)
                                        },
                                        selectedValue = settings.themeConfig.tonalStyle,
                                        onSelect = { style -> viewModel.updateThemeConfig { it.copy(tonalStyle = style) } },
                                        icon = AppIcons.AutoAwesome
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    SettingsDropdownRow(
                                        title = "App Font Family",
                                        subtitle = settings.themeConfig.fontFamily.description,
                                        selectedLabel = settings.themeConfig.fontFamily.label,
                                        options = AppFontFamily.entries.map {
                                            SettingsOptionItem(it, it.label, it.description)
                                        },
                                        selectedValue = settings.themeConfig.fontFamily,
                                        onSelect = { font -> viewModel.updateThemeConfig { it.copy(fontFamily = font) } },
                                        icon = AppIcons.TextFields,
                                        modifier = Modifier.testTag("setting_font_dropdown")
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    SettingsDropdownRow(
                                        title = "Track Scoring System",
                                        subtitle = settings.ratingSystemMode.description,
                                        selectedLabel = settings.ratingSystemMode.label,
                                        options = RatingSystemMode.entries.map {
                                            SettingsOptionItem(it, it.label, it.description)
                                        },
                                        selectedValue = settings.ratingSystemMode,
                                        onSelect = { mode -> update { it.copy(ratingSystemMode = mode) } },
                                        icon = if (settings.ratingSystemMode == RatingSystemMode.HEARTS) Icons.Default.Favorite else Icons.Default.Star
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    SettingsDropdownRow(
                                        title = "Performance Mode",
                                        subtitle = if (ext.isLiteSpeed) "LiteSpeed active (0dp elevation, instant transitions)" else settings.performanceMode.description,
                                        selectedLabel = settings.performanceMode.label,
                                        options = PerformanceMode.entries.map {
                                            SettingsOptionItem(it, it.label, it.description)
                                        },
                                        selectedValue = settings.performanceMode,
                                        onSelect = { mode -> update { it.copy(performanceMode = mode) } },
                                        icon = AppIcons.Speed
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    SettingsDropdownRow(
                                        title = "List Density",
                                        subtitle = "Row padding & compact density across library",
                                        selectedLabel = settings.themeConfig.density.label,
                                        options = UiDensity.entries.map { SettingsOptionItem(it, it.label) },
                                        selectedValue = settings.themeConfig.density,
                                        onSelect = { d -> viewModel.updateThemeConfig { it.copy(density = d) } },
                                        icon = AppIcons.DensityMedium
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    SettingsDropdownRow(
                                        title = "Container Card Style",
                                        subtitle = "Surface elevation & border finish",
                                        selectedLabel = settings.themeConfig.cardAppearance.label,
                                        options = CardAppearance.entries.map { SettingsOptionItem(it, it.label) },
                                        selectedValue = settings.themeConfig.cardAppearance,
                                        onSelect = { ca -> viewModel.updateThemeConfig { it.copy(cardAppearance = ca) } },
                                        icon = AppIcons.Layers
                                    )
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Spacer(Modifier.height(CadenceSpacing.sm))
                        }

                        item {
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column {
                                    FullWidthSectionHeader(
                                        "Navigation, Tabs & Home Layout",
                                        Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                                    )
                                    SettingsActionRow(
                                        title = "Home Page Layout & Visual Editor",
                                        subtitle = "${settings.homeLayoutMode.label} • Reorder & toggle Home sections",
                                        icon = AppIcons.GridView,
                                        onClick = onOpenHomeLayoutEditor,
                                        modifier = Modifier.testTag("settings_open_home_layout_editor")
                                    )
                                    Divider(color = ext.dividerColor, modifier = Modifier.padding(start = hPad))
                                    SettingsDropdownRow(
                                        title = "Default Artist Artwork",
                                        subtitle = settings.artistArtworkStyle.description,
                                        selectedLabel = settings.artistArtworkStyle.label,
                                        options = ArtistArtworkStyle.entries.map { SettingsOptionItem(it, it.label) },
                                        selectedValue = settings.artistArtworkStyle,
                                        onSelect = { style -> update { it.copy(artistArtworkStyle = style) } },
                                        icon = AppIcons.Person
                                    )
                                    Divider(color = ext.dividerColor, modifier = Modifier.padding(start = hPad))
                                    SettingsDropdownRow(
                                        title = "Library Grid Columns",
                                        subtitle = "Choose auto-adaptive or fixed column count for album & artist grids",
                                        selectedLabel = if (settings.gridColumnCount <= 0) "Auto Adaptive" else "${settings.gridColumnCount} Columns",
                                        options = listOf(0, 2, 3, 4).map { c ->
                                            SettingsOptionItem(c, if (c == 0) "Auto Adaptive" else "$c Columns")
                                        },
                                        selectedValue = settings.gridColumnCount,
                                        onSelect = { cols -> update { it.copy(gridColumnCount = cols) } },
                                        icon = AppIcons.GridView
                                    )
                                    Divider(color = ext.dividerColor, modifier = Modifier.padding(start = 52.dp))
                                    SettingsActionRow(
                                        title = "Manage Home Shortcuts",
                                        subtitle = "Add, pin, or restore bookmarks shown on Home",
                                        icon = AppIcons.Bookmark,
                                        onClick = onOpenShortcutsSettings,
                                        modifier = Modifier.testTag("settings_open_shortcuts")
                                    )
                                    Divider(color = ext.dividerColor, modifier = Modifier.padding(start = 52.dp))
                                    SettingsActionRow(
                                        title = "Mini Player Controls",
                                        subtitle = "Full-screen style, artwork, favorite, skip & queue controls",
                                        icon = AppIcons.Tune,
                                        onClick = onOpenMiniPlayerSettings,
                                        modifier = Modifier.testTag("settings_open_mini_player")
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingsActionRow(
                                        title = "Bottom & Rail Navigation Tabs",
                                        subtitle = "${settings.navOrder.count { it !in settings.hiddenNavItems }} visible tabs • Drag-and-drop editor",
                                        icon = AppIcons.Reorder,
                                        onClick = onOpenTabBarEditor,
                                        modifier = Modifier.testTag("settings_open_tab_editor")
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingsActionRow(
                                        title = "Library & Home Top Tabs Order",
                                        subtitle = "${settings.libraryTabOrder.count { it !in settings.hiddenLibraryTabs }} active tabs",
                                        icon = AppIcons.Reorder,
                                        onClick = { activeSubPage = SettingsSubPage.LIBRARY_TABS_ORDER },
                                        modifier = Modifier.testTag("open_library_tabs_subpage")
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingsActionRow(
                                        title = "Floating Action Buttons (FABs)",
                                        subtitle = "Edit Home +, Search filter & Play/Shuffle FAB actions per page",
                                        icon = AppIcons.TouchApp,
                                        onClick = { activeSubPage = SettingsSubPage.FAB_ACTIONS },
                                        modifier = Modifier.testTag("open_fab_actions_subpage")
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    SettingSwitchRow(
                                        title = "Auto-Generated Smart Mixes",
                                        subtitle = "Show personalized artist/genre/tag mixes on Home",
                                        checked = settings.homeShowGeneratedMixes,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.AutoAwesome
                                    ) { v -> update { it.copy(homeShowGeneratedMixes = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingsActionRow(
                                        title = "All UI & Player Gestures…",
                                        subtitle = "Configure mini player, full player, cover double-tap, list swipes & shake gestures",
                                        icon = AppIcons.Swipe,
                                        onClick = onOpenGestureSettings,
                                        modifier = Modifier.testTag("settings_appearance_gestures")
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow(
                                        title = "Swipe Mini Player Up to Open",
                                        subtitle = "Swipe upward on mini bar to open full Now Playing",
                                        checked = settings.swipeMiniPlayerToOpenNowPlaying,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.ExpandLess
                                    ) { v -> update { it.copy(swipeMiniPlayerToOpenNowPlaying = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow(
                                        title = "Swipe Full Player Down to Close",
                                        subtitle = "Pull down on full player to dismiss",
                                        checked = settings.swipeNowPlayingToClose,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.ExpandMore
                                    ) { v -> update { it.copy(swipeNowPlayingToClose = v) } }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        }
                    }

                    SettingsCategory.PLAYBACK -> {
                        item {
                            val sampleAudioUri = remember(viewModel.allTracks.value.size) {
                                viewModel.allTracks.value.firstOrNull()?.contentUri?.let { Uri.parse(it) }
                            }
                            val defaultPlayerResolution = remember(context, defaultPlayerRefreshTick, sampleAudioUri) {
                                DefaultPlayerHelper.inspectDefaultMusicPlayer(context, sampleAudioUri)
                            }
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column {
                                    val activeSpeed = playbackState.playbackSpeed
                                    val activePitch = playbackState.playbackPitch
                                    val sleepTrailing = when (sleepState.mode) {
                                        SleepTimerMode.OFF -> "Off"
                                        SleepTimerMode.DURATION_MINUTES,
                                        SleepTimerMode.EXACT_TIME -> TextNormalizer.formatDuration(sleepState.remainingMs)
                                        SleepTimerMode.END_OF_TRACK -> "After track"
                                        SleepTimerMode.AFTER_TRACK_COUNT -> "${sleepState.remainingTracks} tracks"
                                    }
                                    SettingsActionRow(
                                        title = "Playback Speed & Pitch",
                                        subtitle = "Adjust global playback tempo, pitch & presets",
                                        trailingText = "${String.format("%.2fx", activeSpeed)} • ${String.format("%.2fx", activePitch)}",
                                        icon = AppIcons.Speed,
                                        onClick = onOpenPlaybackSpeed,
                                        modifier = Modifier.testTag("settings_open_playback_speed")
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    SettingsActionRow(
                                        title = "Sleep Timer",
                                        subtitle = if (sleepState.mode == SleepTimerMode.OFF) {
                                            "Auto-pause playback after duration or track count"
                                        } else {
                                            "Active timer • Tap to adjust or cancel"
                                        },
                                        trailingText = sleepTrailing,
                                        icon = AppIcons.Timer,
                                        onClick = onOpenSleepTimer,
                                        modifier = Modifier.testTag("settings_open_sleep_timer")
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    SettingsDropdownRow(
                                        title = "Quick Seek Interval",
                                        subtitle = "Jump duration for -/+ buttons and notification controls",
                                        selectedLabel = "${settings.seekIntervalSec}s",
                                        options = listOf(5, 10, 15, 30).map { SettingsOptionItem(it, "$it seconds") },
                                        selectedValue = settings.seekIntervalSec,
                                        onSelect = { sec -> update { it.copy(seekIntervalSec = sec) } },
                                        icon = Icons.Default.PlayArrow
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    SettingsDropdownRow(
                                        title = "Crossfade Transition",
                                        subtitle = "Smooth overlap fade between consecutive tracks",
                                        selectedLabel = if (settings.crossfadeSeconds <= 0.1f) "Off" else "${settings.crossfadeSeconds.toInt()}s",
                                        options = listOf(0, 2, 4, 6, 8, 10, 12).map { sec ->
                                            SettingsOptionItem(sec.toFloat(), if (sec == 0) "Off (Gapless)" else "$sec seconds")
                                        },
                                        selectedValue = settings.crossfadeSeconds.toInt().toFloat(),
                                        onSelect = { sec -> update { it.copy(crossfadeSeconds = sec) } },
                                        icon = AppIcons.Tune
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    SettingsDropdownRow(
                                        title = "Double-Tap Cover Art Action",
                                        subtitle = "Action when double-tapping square cover in Now Playing",
                                        selectedLabel = settings.doubleTapCoverAction.label,
                                        options = DoubleTapCoverAction.entries.map { SettingsOptionItem(it, it.label) },
                                        selectedValue = settings.doubleTapCoverAction,
                                        onSelect = { act -> update { it.copy(doubleTapCoverAction = act) } },
                                        icon = AppIcons.TouchApp
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    SettingsDropdownRow(
                                        title = "Long-Track Auto-Resume Threshold",
                                        subtitle = "Save exact timestamp for tracks/podcasts longer than this",
                                        selectedLabel = "${settings.longTrackAutoResumeMin} min",
                                        options = listOf(3, 5, 10, 15, 30, 60).map { m -> SettingsOptionItem(m, "$m minutes") },
                                        selectedValue = settings.longTrackAutoResumeMin,
                                        onSelect = { m -> update { it.copy(longTrackAutoResumeMin = m) } },
                                        icon = AppIcons.Timer
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    SettingsActionRow(
                                        title = "Notification & Lockscreen Player",
                                        subtitle = "Customize media buttons and full lockscreen overlay",
                                        icon = Icons.Default.Notifications,
                                        onClick = { activeSubPage = SettingsSubPage.NOTIFICATION_CONTROLS }
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    val defaultSubtitle = when (val plan = defaultPlayerResolution.plan) {
                                        DefaultPlayerPlan.AlreadyDefault ->
                                            "Current: Cadence (Active Default)"
                                        DefaultPlayerPlan.RequestMusicRole ->
                                            "Current: ${defaultPlayerResolution.statusLabel} • Tap to assign Music role"
                                        is DefaultPlayerPlan.ClearOtherAppDefaults ->
                                            "Current: ${plan.appLabel} • Clear its defaults to choose Cadence"
                                        is DefaultPlayerPlan.PromptAudioChooser ->
                                            "Current: ${defaultPlayerResolution.statusLabel} • Tap & pick Cadence -> Always"
                                        DefaultPlayerPlan.OpenDefaultAppsSettings ->
                                            "Current: ${defaultPlayerResolution.statusLabel} • Open Android Default Apps"
                                    }
                                    SettingsActionRow(
                                        title = "Set as Default Music Player",
                                        subtitle = defaultSubtitle,
                                        icon = AppIcons.MusicNote,
                                        onClick = {
                                            when (val plan = defaultPlayerResolution.plan) {
                                                DefaultPlayerPlan.AlreadyDefault -> {
                                                    viewModel.showMessage("Cadence is already your default music player.")
                                                }
                                                DefaultPlayerPlan.RequestMusicRole -> {
                                                    val roleIntent = DefaultPlayerHelper.createMusicRoleIntent(context)
                                                    if (roleIntent != null) {
                                                        runCatching { defaultPlayerLauncher.launch(roleIntent) }
                                                            .onFailure {
                                                                runCatching { context.startActivity(DefaultPlayerHelper.buildDefaultAppsSettingsIntent()) }
                                                                    .onFailure { runCatching { context.startActivity(DefaultPlayerHelper.buildAppDetailsIntent(context.packageName)) } }
                                                            }
                                                    } else {
                                                        runCatching { context.startActivity(DefaultPlayerHelper.buildDefaultAppsSettingsIntent()) }
                                                            .onFailure { runCatching { context.startActivity(DefaultPlayerHelper.buildAppDetailsIntent(context.packageName)) } }
                                                    }
                                                }
                                                is DefaultPlayerPlan.ClearOtherAppDefaults -> {
                                                    runCatching {
                                                        defaultPlayerLauncher.launch(DefaultPlayerHelper.buildAppDetailsIntent(plan.packageName))
                                                        viewModel.showMessage("Tap 'Open by default' -> 'Clear defaults' for ${plan.appLabel}, then tap Set as Default again.")
                                                    }.onFailure {
                                                        runCatching { context.startActivity(DefaultPlayerHelper.buildDefaultAppsSettingsIntent()) }
                                                    }
                                                }
                                                is DefaultPlayerPlan.PromptAudioChooser -> {
                                                    runCatching {
                                                        defaultPlayerLauncher.launch(DefaultPlayerHelper.buildAudioViewIntent(plan.sampleAudioUri))
                                                        viewModel.showMessage("Select Cadence and tap 'Always' to set it as default.")
                                                    }.onFailure {
                                                        runCatching { context.startActivity(DefaultPlayerHelper.buildAppDetailsIntent(context.packageName)) }
                                                    }
                                                }
                                                DefaultPlayerPlan.OpenDefaultAppsSettings -> {
                                                    runCatching {
                                                        defaultPlayerLauncher.launch(DefaultPlayerHelper.buildDefaultAppsSettingsIntent())
                                                        viewModel.showMessage("Select Cadence under Music app, or scan a song first to pick Always.")
                                                    }.onFailure {
                                                        runCatching { context.startActivity(DefaultPlayerHelper.buildAppDetailsIntent(context.packageName)) }
                                                    }
                                                }
                                            }
                                        },
                                        modifier = Modifier.testTag("settings_default_music_player")
                                    )
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Spacer(Modifier.height(CadenceSpacing.sm))
                        }

                        item {
                            val batteryStatus = remember(context, defaultPlayerRefreshTick) {
                                BackgroundReliabilityHelper.inspect(context)
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "BACKGROUND & BATTERY RELIABILITY",
                                            style = MaterialTheme.typography.overline,
                                            color = MaterialTheme.colors.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Surface(
                                            color = if (batteryStatus.needsAttention) {
                                                ext.errorContainer
                                            } else {
                                                ext.primaryContainer
                                            },
                                            shape = RoundedCornerShape(CadenceRadius.pill)
                                        ) {
                                            Text(
                                                text = batteryStatus.summaryLabel,
                                                style = MaterialTheme.typography.overline,
                                                color = if (batteryStatus.needsAttention) {
                                                    ext.onErrorContainer
                                                } else {
                                                    ext.onPrimaryContainer
                                                },
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = batteryStatus.oemGuidance,
                                        style = MaterialTheme.typography.caption,
                                        color = ext.subtleText
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                    ) {
                                        Button(
                                            onClick = {
                                                if (!BackgroundReliabilityHelper.openBatteryOptimizationSettingsSafely(context)) {
                                                    viewModel.showMessage("Open Android Settings -> Apps -> Cadence -> Battery -> Unrestricted.")
                                                }
                                            },
                                            elevation = ButtonDefaults.elevation(0.dp, 0.dp),
                                            shape = RoundedCornerShape(CadenceRadius.sm),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("settings_battery_optimization_btn")
                                        ) {
                                            SingleLineButtonLabel("BATTERY SETTINGS")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(
                                                        BackgroundReliabilityHelper.buildAppDetailsSettingsIntent(context.packageName)
                                                    )
                                                }
                                            },
                                            shape = RoundedCornerShape(CadenceRadius.sm),
                                            border = BorderStroke(0.8.dp, ext.subtleBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("settings_app_battery_info_btn")
                                        ) {
                                            SingleLineButtonLabel("APP INFO")
                                        }
                                    }
                                    if (!batteryStatus.notificationsEnabled) {
                                        OutlinedButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(
                                                        BackgroundReliabilityHelper.buildNotificationSettingsIntent(context.packageName)
                                                    )
                                                }
                                            },
                                            shape = RoundedCornerShape(CadenceRadius.sm),
                                            border = BorderStroke(0.8.dp, ext.subtleBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            SingleLineButtonLabel("ENABLE PLAYBACK NOTIFICATIONS")
                                        }
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Spacer(Modifier.height(CadenceSpacing.sm))
                        }

                        item {
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    FullWidthSectionHeader(
                                        "Audio Engine & Normalization",
                                        modifier = Modifier.padding(start = hPad, end = hPad, top = CadenceSpacing.md, bottom = CadenceSpacing.xs)
                                    )
                                    SettingSwitchRow("Fade on Pause / Resume", "Smooth volume ramp during transitions", settings.fadeOnPauseResume, horizontalPadding = hPad, icon = AppIcons.VolumeUp) { v -> update { it.copy(fadeOnPauseResume = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Gapless Playback", "Continuous playback without track gaps", settings.gaplessPlayback, horizontalPadding = hPad, icon = AppIcons.Repeat) { v -> update { it.copy(gaplessPlayback = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Skip Silence", "Trim extended silence inside audio streams", settings.skipSilence, horizontalPadding = hPad, icon = AppIcons.SkipNext) { v -> update { it.copy(skipSilence = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("ReplayGain Normalization", "Balance loudness across tracks using tags", settings.replayGainEnabled, horizontalPadding = hPad, icon = AppIcons.VolumeUp) { v -> update { it.copy(replayGainEnabled = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Resume Track Position", "Remember playback timestamp on restart", settings.resumeTrackPosition, horizontalPadding = hPad, icon = AppIcons.History) { v -> update { it.copy(resumeTrackPosition = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow(
                                        "Open External Files in Popup Player",
                                        "Launch compact floating player when opening audio from file managers",
                                        settings.openExternalAudioInPopup,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.PictureInPictureAlt
                                    ) { v -> update { it.copy(openExternalAudioInPopup = v) } }
                                    if (settings.replayGainEnabled) {
                                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                        var preampDraft by remember(settings.replayGainPreampDb) {
                                            mutableFloatStateOf(settings.replayGainPreampDb)
                                        }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                                                .cadenceSliderDoubleTapReset(
                                                    enabled = gesturePrefs.doubleTapSliderReset,
                                                    hapticEnabled = gesturePrefs.hapticFeedback
                                                ) {
                                                    preampDraft = 0f
                                                    update { it.copy(replayGainPreampDb = 0f) }
                                                }
                                        ) {
                                            Text(
                                                "ReplayGain Preamp: ${String.format("%+.1f dB", preampDraft)}",
                                                style = MaterialTheme.typography.caption.tabular()
                                            )
                                            Slider(
                                                value = preampDraft,
                                                onValueChange = { v -> preampDraft = v },
                                                onValueChangeFinished = {
                                                    val committed = preampDraft
                                                    update { it.copy(replayGainPreampDb = committed) }
                                                },
                                                valueRange = -6f..6f
                                            )
                                        }
                                    }

                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    FullWidthSectionHeader(
                                        "Channel Balance & Mono Audio",
                                        modifier = Modifier.padding(start = hPad, end = hPad, top = CadenceSpacing.md, bottom = CadenceSpacing.xs)
                                    )
                                    SettingSwitchRow(
                                        title = "Mono Audio Downmix",
                                        subtitle = "Combines stereo left/right into identical mono output",
                                        checked = settings.monoAudioEnabled,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.Hearing
                                    ) { v -> update { it.copy(monoAudioEnabled = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    var balanceDraft by remember(settings.stereoBalance) {
                                        mutableFloatStateOf(settings.stereoBalance)
                                    }
                                    val balPct = (balanceDraft * 100f).roundToInt()
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                                            .cadenceSliderDoubleTapReset(
                                                enabled = gesturePrefs.doubleTapSliderReset && !settings.monoAudioEnabled,
                                                hapticEnabled = gesturePrefs.hapticFeedback
                                            ) {
                                                balanceDraft = 0f
                                                update { it.copy(stereoBalance = 0f) }
                                            }
                                    ) {
                                        Text(
                                            text = "Stereo L/R Balance: ${if (balPct == 0) "Center" else if (balPct < 0) "L +${-balPct}%" else "R +${balPct}%"}",
                                            style = MaterialTheme.typography.caption.tabular()
                                        )
                                        Slider(
                                            value = balanceDraft,
                                            onValueChange = { bal ->
                                                balanceDraft = if (kotlin.math.abs(bal) < 0.04f) 0f else bal
                                            },
                                            onValueChangeFinished = {
                                                val committed = balanceDraft
                                                update { it.copy(stereoBalance = committed) }
                                            },
                                            valueRange = -1.0f..1.0f,
                                            enabled = !settings.monoAudioEnabled
                                        )
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Spacer(Modifier.height(CadenceSpacing.sm))
                        }

                        item {
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    FullWidthSectionHeader(
                                        "Gestures, Shake-to-Skip & Queue",
                                        modifier = Modifier.padding(start = hPad, end = hPad, top = CadenceSpacing.md, bottom = CadenceSpacing.xs)
                                    )
                                    SettingsActionRow(
                                        title = "Configure All UI & Player Gestures…",
                                        subtitle = "Full-screen editor for swipe, double-tap, list & shake gestures",
                                        icon = AppIcons.Swipe,
                                        onClick = onOpenGestureSettings,
                                        modifier = Modifier.testTag("settings_playback_gestures")
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Swipe Artwork to Skip", "Horizontal swipe on cover art skips next/previous", settings.swipeArtworkToSkip, horizontalPadding = hPad, icon = AppIcons.Swipe) { v ->
                                        update { it.copy(swipeArtworkToSkip = v) }
                                    }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Swipe Mini Player Horizontal", "Swipe mini bar left/right to skip tracks", settings.miniPlayerSwipeHorizontalToSkip, horizontalPadding = hPad, icon = AppIcons.Swipe) { v ->
                                        update { it.copy(miniPlayerSwipeHorizontalToSkip = v) }
                                    }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Keep Screen On in Player", "Prevent screen timeout while viewing Now Playing", settings.keepScreenOnPlayer, horizontalPadding = hPad, icon = AppIcons.BrightnessMedium) { v ->
                                        update { it.copy(keepScreenOnPlayer = v) }
                                    }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Live Synced Lyrics Strip", "Show expandable live LRC lyrics panel in Now Playing", settings.showLiveLyricsInPlayer, horizontalPadding = hPad, icon = AppIcons.Lyrics) { v ->
                                        update { it.copy(showLiveLyricsInPlayer = v) }
                                    }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Shake Phone to Skip Next", "Accelerometer shake skips to next queued track", settings.shakeToSkipEnabled, horizontalPadding = hPad, icon = AppIcons.Vibration) { v ->
                                        update { it.copy(shakeToSkipEnabled = v) }
                                    }
                                    if (settings.shakeToSkipEnabled) {
                                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                        var shakeDraft by remember(settings.shakeToSkipThreshold) {
                                            mutableFloatStateOf(settings.shakeToSkipThreshold)
                                        }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                                                .cadenceSliderDoubleTapReset(
                                                    enabled = gesturePrefs.doubleTapSliderReset,
                                                    hapticEnabled = gesturePrefs.hapticFeedback
                                                ) {
                                                    shakeDraft = 14.5f
                                                    update { it.copy(shakeToSkipThreshold = 14.5f) }
                                                }
                                        ) {
                                            Text(
                                                "Shake Sensitivity Threshold: ${String.format("%.1f m/s²", shakeDraft)}",
                                                style = MaterialTheme.typography.caption.tabular()
                                            )
                                            Slider(
                                                value = shakeDraft,
                                                onValueChange = { v -> shakeDraft = v },
                                                onValueChangeFinished = {
                                                    val committed = shakeDraft
                                                    update { it.copy(shakeToSkipThreshold = committed) }
                                                },
                                                valueRange = 9.5f..24.0f
                                            )
                                        }
                                    }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Auto-Remove Played from Queue", "Clean queue as tracks finish", settings.autoRemovePlayedFromQueue, horizontalPadding = hPad, icon = AppIcons.QueueMusic) { v -> update { it.copy(autoRemovePlayedFromQueue = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Prevent Queue Duplicates", "Skip items already present in queue", settings.preventQueueDuplicates, horizontalPadding = hPad, icon = AppIcons.Rule) { v -> update { it.copy(preventQueueDuplicates = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Pause on Headset Disconnect", "Automatically pause when unplugging audio", settings.pauseOnHeadsetDisconnect, horizontalPadding = hPad, icon = AppIcons.Headphones) { v -> update { it.copy(pauseOnHeadsetDisconnect = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Duck Audio Focus", "Lower volume during navigation/notifications", settings.duckOnAudioFocusLoss, horizontalPadding = hPad, icon = AppIcons.VolumeUp) { v -> update { it.copy(duckOnAudioFocusLoss = v) } }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        }
                    }

                    SettingsCategory.FLOATING_LYRICS -> {
                        item {
                            val hasOverlayPerm = Settings.canDrawOverlays(context)
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    FullWidthSectionHeader(
                                        "System-Wide Overlay Permission",
                                        modifier = Modifier.padding(start = hPad, end = hPad, top = CadenceSpacing.md, bottom = CadenceSpacing.xs)
                                    )
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (hasOverlayPerm) ext.primaryContainer.copy(alpha = 0.35f) else Color.Transparent)
                                            .padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                                    ) {
                                        Text(
                                            text = if (hasOverlayPerm) "Display Over Other Apps: Granted" else "Display Over Other Apps: Permission Needed",
                                            style = MaterialTheme.typography.subtitle1,
                                            color = if (hasOverlayPerm) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Allows Cadence to float draggable synced lyrics, seekbar, and playback controls anywhere on Android.",
                                            style = MaterialTheme.typography.body2,
                                            color = ext.subtleText
                                        )
                                        if (!hasOverlayPerm) {
                                            Spacer(Modifier.height(CadenceSpacing.sm))
                                            Button(
                                                onClick = {
                                                    overlayPermissionLauncher.launch(
                                                        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                                                    )
                                                },
                                                elevation = if (ext.isLiteSpeed) ButtonDefaults.elevation(0.dp, 0.dp) else ButtonDefaults.elevation(0.dp, 2.dp),
                                                modifier = Modifier.fillMaxWidth().testTag("grant_overlay_permission_button")
                                            ) {
                                                SingleLineButtonLabel("GRANT OVERLAY PERMISSION")
                                            }
                                        }
                                    }

                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    FullWidthSectionHeader(
                                        "Floating Lyrics Controls",
                                        modifier = Modifier.padding(start = hPad, end = hPad, top = CadenceSpacing.md, bottom = CadenceSpacing.xs)
                                    )
                                    SettingSwitchRow(
                                        title = "Enable Floating System Lyrics",
                                        subtitle = "Shows synced lyrics floating window over all apps",
                                        checked = settings.lyricsOverlayEnabled && hasOverlayPerm,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.PictureInPictureAlt
                                    ) { enabled ->
                                        if (enabled && !hasOverlayPerm) {
                                            overlayPermissionLauncher.launch(
                                                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                                            )
                                        } else {
                                            viewModel.setLyricsOverlayEnabled(enabled)
                                        }
                                    }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow(
                                        title = "Auto-Hide When Paused",
                                        subtitle = "Only display the floating window while audio is actively playing",
                                        checked = settings.lyricsOverlayOnlyWhenPlaying,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.Pause
                                    ) { v -> update { it.copy(lyricsOverlayOnlyWhenPlaying = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow(
                                        title = "Show Playback & Sync Controls",
                                        subtitle = "Include live progress slider, Prev/Play/Next, and -0.5s/+0.5s sync buttons",
                                        checked = settings.lyricsOverlayShowControls,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.Tune
                                    ) { v -> update { it.copy(lyricsOverlayShowControls = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow(
                                        title = "Show Upcoming Lyric Line",
                                        subtitle = "Preview next line below the active lyric in compact mode",
                                        checked = settings.lyricsOverlayShowNextLine,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.Lyrics
                                    ) { v -> update { it.copy(lyricsOverlayShowNextLine = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow(
                                        title = "Click-Through Lock Mode",
                                        subtitle = "Let touches pass through lyrics to underlying apps (shows corner Unlock pill)",
                                        checked = settings.lyricsOverlayLocked,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.Lock
                                    ) { v -> update { it.copy(lyricsOverlayLocked = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))

                                    var overlayFontDraft by remember(settings.lyricsOverlayFontSizeSp) {
                                        mutableFloatStateOf(settings.lyricsOverlayFontSizeSp)
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                                            .cadenceSliderDoubleTapReset(
                                                enabled = gesturePrefs.doubleTapSliderReset,
                                                hapticEnabled = gesturePrefs.hapticFeedback
                                            ) {
                                                overlayFontDraft = 16f
                                                update { it.copy(lyricsOverlayFontSizeSp = 16f) }
                                            }
                                    ) {
                                        Text(
                                            "Overlay Font Size: ${overlayFontDraft.toInt()} sp",
                                            style = MaterialTheme.typography.caption.tabular()
                                        )
                                        Slider(
                                            value = overlayFontDraft,
                                            onValueChange = { v -> overlayFontDraft = v },
                                            onValueChangeFinished = {
                                                val committed = overlayFontDraft
                                                update { it.copy(lyricsOverlayFontSizeSp = committed) }
                                            },
                                            valueRange = 11f..26f
                                        )
                                    }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    var overlayOpacityDraft by remember(settings.lyricsOverlayOpacity) {
                                        mutableFloatStateOf(settings.lyricsOverlayOpacity)
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                                            .cadenceSliderDoubleTapReset(
                                                enabled = gesturePrefs.doubleTapSliderReset,
                                                hapticEnabled = gesturePrefs.hapticFeedback
                                            ) {
                                                overlayOpacityDraft = 0.86f
                                                update { it.copy(lyricsOverlayOpacity = 0.86f) }
                                            }
                                    ) {
                                        Text(
                                            "Background Opacity: ${(overlayOpacityDraft * 100).toInt()}%",
                                            style = MaterialTheme.typography.caption.tabular()
                                        )
                                        Slider(
                                            value = overlayOpacityDraft,
                                            onValueChange = { v -> overlayOpacityDraft = v },
                                            onValueChangeFinished = {
                                                val committed = overlayOpacityDraft
                                                update { it.copy(lyricsOverlayOpacity = committed) }
                                            },
                                            valueRange = 0.35f..1.0f
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = { viewModel.resetLyricsOverlayPosition() },
                                        shape = RoundedCornerShape(CadenceRadius.sm),
                                        border = BorderStroke(0.8.dp, ext.subtleBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = hPad, vertical = CadenceSpacing.md)
                                    ) {
                                        SingleLineButtonLabel("RESET OVERLAY POSITION")
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        }
                    }

                    SettingsCategory.LIBRARY -> {
                        item {
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                        verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                    ) {
                                        FullWidthSectionHeader("Device Audio Access & Scanner")
                                        val storageStatus = remember(storageRefreshTick, scanState.isScanning) {
                                            StorageAccessHelper.detect(context)
                                        }
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = AppIcons.VerifiedUser,
                                                    contentDescription = null,
                                                    tint = if (storageStatus.hasMediaReadPermission) MaterialTheme.colors.primary else ext.subtleText,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(Modifier.width(CadenceSpacing.sm))
                                                Text(
                                                    text = storageStatus.summaryLabel,
                                                    style = MaterialTheme.typography.subtitle1,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            Text(
                                                text = buildString {
                                                    append("Read: ")
                                                    append(if (storageStatus.hasMediaReadPermission) "Granted" else "Permission Needed")
                                                    append(" • Write: ")
                                                    append(if (storageStatus.hasDirectFileWrite) "Direct File Write OK" else "Automatic OS MediaStore Write")
                                                },
                                                style = MaterialTheme.typography.body2,
                                                color = if (storageStatus.hasMediaReadPermission) ext.subtleText else MaterialTheme.colors.error
                                            )
                                            if (!storageStatus.hasMediaReadPermission) {
                                                Button(
                                                    onClick = { audioPermissionLauncher.launch(storageStatus.requiredReadPermissions) },
                                                    contentPadding = CadenceButtonDefaults.StandardContentPadding,
                                                    elevation = if (ext.isLiteSpeed) ButtonDefaults.elevation(0.dp, 0.dp) else ButtonDefaults.elevation(0.dp, 2.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                                ) {
                                                    SingleLineButtonLabel("GRANT AUDIO PERMISSIONS")
                                                }
                                            }
                                        }
                                        if (scanState.isScanning) {
                                            LinearProgressIndicator(
                                                color = MaterialTheme.colors.primary,
                                                backgroundColor = ext.tonalSurface,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        if (scanState.statusText.isNotBlank()) {
                                            Text(
                                                text = scanState.statusText,
                                                style = MaterialTheme.typography.caption,
                                                color = if (scanState.isScanning) MaterialTheme.colors.primary else ext.subtleText,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                                            Button(
                                                onClick = { viewModel.triggerLibraryScan(false) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                            ) {
                                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                SingleLineButtonLabel("SCAN NOW")
                                            }
                                            OutlinedButton(
                                                onClick = { viewModel.triggerLibraryScan(true) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                            ) {
                                                SingleLineButtonLabel("RE-READ TAGS")
                                            }
                                        }

                                        Divider(color = ext.dividerColor, modifier = Modifier.padding(vertical = CadenceSpacing.xs))
                                        FullWidthSectionHeader("Music Storage Locations")
                                        Button(
                                            onClick = { openFolderTreeLauncher.launch(null) },
                                            contentPadding = CadenceButtonDefaults.StandardContentPadding,
                                            elevation = if (ext.isLiteSpeed) ButtonDefaults.elevation(0.dp, 0.dp) else ButtonDefaults.elevation(0.dp, 2.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                                .testTag("settings_add_music_folder")
                                        ) {
                                            Icon(AppIcons.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(CadenceSpacing.sm))
                                            SingleLineButtonLabel("+ ADD MUSIC FOLDER")
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                                            OutlinedButton(
                                                onClick = {
                                                    val musicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
                                                    viewModel.addUserPathFolder(musicDir.absolutePath, "Music")
                                                    storageRefreshTick++
                                                },
                                                contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                            ) {
                                                Icon(AppIcons.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                SingleLineButtonLabel("Music")
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    val dlDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                                                    viewModel.addUserPathFolder(dlDir.absolutePath, "Downloads")
                                                    storageRefreshTick++
                                                },
                                                contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                            ) {
                                                Icon(AppIcons.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                SingleLineButtonLabel("Downloads")
                                            }
                                        }

                                        if (scanFolders.isNotEmpty()) {
                                            Spacer(Modifier.height(CadenceSpacing.xs))
                                            FullWidthSectionHeader("Folder Rules & Exclusions")
                                            scanFolders.forEach { sf ->
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(sf.displayName, style = MaterialTheme.typography.body2)
                                                        val permTag = if (sf.isTreeUri) {
                                                            " • ${StorageAccessHelper.getSafPermissionLabel(context, sf.uriOrPath)}"
                                                        } else ""
                                                        val subtitleText = "${if (sf.isExcluded) "EXCLUDED" else "INCLUDED"}$permTag • ${sf.uriOrPath}"
                                                        Text(
                                                            text = subtitleText,
                                                            style = MaterialTheme.typography.caption,
                                                            color = if (sf.isExcluded) MaterialTheme.colors.error else ext.subtleText,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    if (sf.isExcluded && !sf.isTreeUri) {
                                                        TextButton(
                                                            onClick = { viewModel.includeFolder(sf.uriOrPath, sf.displayName) },
                                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                            modifier = Modifier.minimumInteractiveComponentSize()
                                                        ) {
                                                            SingleLineButtonLabel("RE-INCLUDE", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.primary)
                                                        }
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            viewModel.removeScanFolder(sf.id)
                                                            storageRefreshTick++
                                                        },
                                                        modifier = Modifier.minimumInteractiveComponentSize()
                                                    ) {
                                                        Icon(Icons.Default.Delete, contentDescription = "Remove Folder Rule")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    SettingSwitchRow(
                                        title = "Scan Only Selected Folders",
                                        subtitle = "Scan only folders you added above instead of entire device storage",
                                        checked = settings.scanOnlyUserFolders,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.FolderOpen
                                    ) { v -> update { it.copy(scanOnlyUserFolders = v) } }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Spacer(Modifier.height(CadenceSpacing.sm))
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    FullWidthSectionHeader(
                                        "Tag Display & Scanner Behavior",
                                        modifier = Modifier.padding(start = hPad, end = hPad, top = CadenceSpacing.md, bottom = CadenceSpacing.xs)
                                    )
                                    SettingSwitchRow("Auto-Scan on Launch", "Check for new/updated audio files on startup", settings.autoScanOnLaunch, horizontalPadding = hPad, icon = AppIcons.Sync) { v -> update { it.copy(autoScanOnLaunch = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow(
                                        title = "Auto-Fetch Missing Tags for New Tracks",
                                        subtitle = "Enrich missing artist, album, year & genre tags for newly scanned files (requires Online Lookups)",
                                        checked = settings.autoFetchTagsForNewTracks,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.AutoFixHigh,
                                        modifier = Modifier.testTag("setting_auto_fetch_tags_new")
                                    ) { v -> update { it.copy(autoFetchTagsForNewTracks = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow(
                                        title = "Auto-Fetch Missing Lyrics if Available",
                                        subtitle = "Fetch synced or plain lyrics for newly scanned tracks when Online Lookups are enabled",
                                        checked = settings.autoFetchLyricsForNewTracks,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.Lyrics,
                                        modifier = Modifier.testTag("setting_auto_fetch_lyrics_new")
                                    ) { v -> update { it.copy(autoFetchLyricsForNewTracks = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Show Track Numbers in Albums", "Display disc/track index numbers inside album lists", settings.showTrackNumbersInAlbums, horizontalPadding = hPad, icon = AppIcons.FilterList) { v -> update { it.copy(showTrackNumbersInAlbums = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Split Collaborating Artist Names", "Split feat., &, and comma-separated artists into separate links", settings.splitArtistNamesEnabled, horizontalPadding = hPad, icon = AppIcons.Person) { v -> update { it.copy(splitArtistNamesEnabled = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Hide Website URLs from Tags", "Strip URLs and promotional domain links from titles, albums & artists", settings.stripUrlsFromTagsInUi, horizontalPadding = hPad, icon = AppIcons.DriveFileRenameOutline) { v -> update { it.copy(stripUrlsFromTagsInUi = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Prefer Embedded File Tags", "Read ID3/Vorbis/MP4 file tags ahead of Android MediaStore", settings.preferEmbeddedTagsOverMediaStore, horizontalPadding = hPad, icon = AppIcons.Album) { v -> update { it.copy(preferEmbeddedTagsOverMediaStore = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Scan Sidecar .lrc Lyric Files", "Load matching .lrc files stored alongside audio tracks", settings.scanSidecarLrcFiles, horizontalPadding = hPad, icon = AppIcons.Lyrics) { v -> update { it.copy(scanSidecarLrcFiles = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Scan External Folder Artwork", "Detect cover.jpg / folder.jpg images in album folders", settings.scanExternalFolderArt, horizontalPadding = hPad, icon = AppIcons.Image) { v -> update { it.copy(scanExternalFolderArt = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Clean Filenames as Fallback Title", "Strip track numbers & underscores when title tags are empty", settings.cleanFilenamesAsFallbackTitle, horizontalPadding = hPad, icon = AppIcons.TextFields) { v -> update { it.copy(cleanFilenamesAsFallbackTitle = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Group Albums by Album Artist", "Keep compilation & featuring tracks grouped under Album Artist", settings.groupByAlbumArtist, horizontalPadding = hPad, icon = AppIcons.Album) { v -> update { it.copy(groupByAlbumArtist = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Merge Case-Variant Albums", "Combine duplicate album entries that differ only in capitalization", settings.mergeDuplicateAlbumsIgnoreCase, horizontalPadding = hPad, icon = AppIcons.MergeType) { v -> update { it.copy(mergeDuplicateAlbumsIgnoreCase = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Ignore Voice Notes & WhatsApp Audio", "Skip voice memos and chat recordings during music scans", settings.ignoreWhatsAppAndVoiceNotes, horizontalPadding = hPad, icon = AppIcons.Hearing) { v -> update { it.copy(ignoreWhatsAppAndVoiceNotes = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Include Hidden Folders", "Index dot-prefixed directories", settings.includeHiddenFolders, horizontalPadding = hPad, icon = AppIcons.Visibility) { v -> update { it.copy(includeHiddenFolders = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Respect .nomedia Files", "Skip folders containing .nomedia", settings.respectNomedia, horizontalPadding = hPad, icon = AppIcons.VisibilityOff) { v -> update { it.copy(respectNomedia = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))

                                    var minDurDraft by remember(settings.minTrackDurationSec) {
                                        mutableFloatStateOf(settings.minTrackDurationSec.toFloat())
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                                            .cadenceSliderDoubleTapReset(
                                                enabled = gesturePrefs.doubleTapSliderReset,
                                                hapticEnabled = gesturePrefs.hapticFeedback
                                            ) {
                                                minDurDraft = 3f
                                                update { it.copy(minTrackDurationSec = 3) }
                                            }
                                    ) {
                                        Text("Minimum Track Duration: ${minDurDraft.toInt()} sec", style = MaterialTheme.typography.caption.tabular())
                                        Slider(
                                            value = minDurDraft,
                                            onValueChange = { v -> minDurDraft = v },
                                            onValueChangeFinished = {
                                                val committed = minDurDraft.toInt()
                                                update { it.copy(minTrackDurationSec = committed) }
                                            },
                                            valueRange = 0f..60f
                                        )
                                    }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    var minSizeDraft by remember(settings.minTrackSizeKb) {
                                        mutableFloatStateOf(settings.minTrackSizeKb.toFloat())
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                                            .cadenceSliderDoubleTapReset(
                                                enabled = gesturePrefs.doubleTapSliderReset,
                                                hapticEnabled = gesturePrefs.hapticFeedback
                                            ) {
                                                minSizeDraft = 32f
                                                update { it.copy(minTrackSizeKb = 32) }
                                            }
                                    ) {
                                        Text("Minimum Track File Size: ${minSizeDraft.toInt()} KB", style = MaterialTheme.typography.caption.tabular())
                                        Slider(
                                            value = minSizeDraft,
                                            onValueChange = { v -> minSizeDraft = v },
                                            onValueChangeFinished = {
                                                val committed = minSizeDraft.toInt()
                                                update { it.copy(minTrackSizeKb = committed) }
                                            },
                                            valueRange = 0f..512f
                                        )
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Spacer(Modifier.height(CadenceSpacing.sm))
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column {
                                    SettingsActionRow(
                                        title = "Repair Inaccurate Track Durations",
                                        subtitle = "Re-measure MP3/VBR/AAC files with incorrect or zero durations",
                                        icon = Icons.Default.Refresh,
                                        onClick = { viewModel.repairSuspiciousDurations() },
                                        modifier = Modifier.testTag("settings_repair_durations")
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingsActionRow(
                                        title = "Indexed Audio Formats",
                                        subtitle = "Select which file extensions to scan",
                                        trailingText = "${settings.enabledFormats.size}/11",
                                        icon = AppIcons.Storage,
                                        onClick = { activeSubPage = SettingsSubPage.INDEXED_FORMATS }
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingsActionRow(
                                        title = "Open First-Time Setup Wizard",
                                        subtitle = "Walk through storage folders, theme, and playback defaults",
                                        icon = AppIcons.Tune,
                                        onClick = onOpenSetupWizard,
                                        modifier = Modifier.testTag("settings_open_setup_wizard")
                                    )
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        }
                    }

                    SettingsCategory.LYRICS_PROVIDERS -> {
                        item {
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    SettingsDropdownRow(
                                        title = "Default Lyrics Backdrop",
                                        subtitle = "Visual theme used inside Lyrics Studio",
                                        selectedLabel = settings.lyricsBackgroundMode?.label ?: "Follow App Theme",
                                        options = listOf(SettingsOptionItem<LyricsBackgroundMode?>(null, "Follow App Theme")) +
                                            LyricsBackgroundMode.entries.map { SettingsOptionItem(it, it.label) },
                                        selectedValue = settings.lyricsBackgroundMode,
                                        onSelect = { mode -> update { it.copy(lyricsBackgroundMode = mode) } },
                                        icon = AppIcons.Lyrics
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingsDropdownRow(
                                        title = "Default Lyrics Save Mode",
                                        subtitle = "Where newly fetched or edited lyrics are written",
                                        selectedLabel = settings.lyricsStorageMode.label,
                                        options = LyricsStorageMode.entries.map { SettingsOptionItem(it, it.label) },
                                        selectedValue = settings.lyricsStorageMode,
                                        onSelect = { mode -> update { it.copy(lyricsStorageMode = mode) } },
                                        icon = AppIcons.Save
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingsActionRow(
                                        title = "Provider Priority & Optional API Keys",
                                        subtitle = "Reorder iTunes / Deezer / MusicBrainz or configure Discogs, AcoustID, Musixmatch",
                                        icon = AppIcons.Key,
                                        onClick = { activeSubPage = SettingsSubPage.PROVIDER_KEYS_ORDER }
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    SettingSwitchRow("Enable Optional Online Lookups", "App stays 100% offline unless you allow metadata/lyrics fetches", settings.networkLookupsEnabled, horizontalPadding = hPad, icon = AppIcons.CloudDownload) { v -> update { it.copy(networkLookupsEnabled = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Auto-Lookup Lyrics", "Fetch lyrics automatically when opening Lyrics Studio", settings.lyricsAutoLookup, horizontalPadding = hPad, icon = Icons.Default.Search) { v -> update { it.copy(lyricsAutoLookup = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Auto-Save Fetched Lyrics", "Cache retrieved lyrics locally for offline reading", settings.lyricsAutoSave, horizontalPadding = hPad, icon = AppIcons.SaveAlt) { v -> update { it.copy(lyricsAutoSave = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow(
                                        title = "Auto-Fetch Lyrics for New Tracks",
                                        subtitle = "Automatically fetch & save lyrics for newly scanned tracks (requires Online Lookups)",
                                        checked = settings.autoFetchLyricsForNewTracks,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.Lyrics,
                                        modifier = Modifier.testTag("setting_auto_fetch_lyrics_new")
                                    ) { v -> update { it.copy(autoFetchLyricsForNewTracks = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Auto-Scroll Synced Lyrics", "Follow playback position automatically", settings.lyricsAutoScroll, horizontalPadding = hPad, icon = AppIcons.Sync) { v -> update { it.copy(lyricsAutoScroll = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow("Show Mini Player in Lyrics Viewer", "Keep mini playback bar pinned below synchronized lyrics", settings.lyricsShowMiniPlayer, horizontalPadding = hPad, icon = AppIcons.PictureInPictureAlt) { v -> update { it.copy(lyricsShowMiniPlayer = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    var matchThresholdDraft by remember(settings.autoMatchConfidenceThreshold) {
                                        mutableFloatStateOf(settings.autoMatchConfidenceThreshold)
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                                            .cadenceSliderDoubleTapReset(
                                                enabled = gesturePrefs.doubleTapSliderReset,
                                                hapticEnabled = gesturePrefs.hapticFeedback
                                            ) {
                                                matchThresholdDraft = 0.72f
                                                update { it.copy(autoMatchConfidenceThreshold = 0.72f) }
                                            }
                                    ) {
                                        Text("Auto-Match Confidence Threshold: ${(matchThresholdDraft * 100).toInt()}%", style = MaterialTheme.typography.caption.tabular())
                                        Slider(
                                            value = matchThresholdDraft,
                                            onValueChange = { v -> matchThresholdDraft = v },
                                            onValueChangeFinished = {
                                                val committed = matchThresholdDraft
                                                update { it.copy(autoMatchConfidenceThreshold = committed) }
                                            },
                                            valueRange = 0.50f..0.95f
                                        )
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        }
                    }

                    SettingsCategory.BACKUP_STORAGE -> {
                        item {
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column {
                                    Text(
                                        "Export playlists, smart rules, custom themes, EQ presets, bookmarks, and preferences into a portable ZIP archive.",
                                        style = MaterialTheme.typography.caption,
                                        color = ext.subtleText,
                                        modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md)
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    SettingsActionRow(
                                        title = "Export Full Backup (.ZIP)",
                                        subtitle = "Playlists, smart rules, custom themes, EQ presets & preferences",
                                        icon = AppIcons.Backup,
                                        onClick = { backupExportLauncher.launch("cadence_backup.zip") }
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingsActionRow(
                                        title = "Restore Backup (.ZIP)",
                                        subtitle = "Import previously saved Cadence archive",
                                        icon = AppIcons.Restore,
                                        onClick = { backupImportLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingsActionRow(
                                        title = "Export Library Metadata (.CSV)",
                                        subtitle = "Spreadsheet-ready list of tracks, tags, bitrate & play counts",
                                        icon = AppIcons.TableChart,
                                        onClick = { csvExportLauncher.launch("cadence_library.csv") }
                                    )
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        }
                    }

                    SettingsCategory.PRIVACY_DIAGNOSTICS -> {
                        item {
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    SettingsActionRow(
                                        title = "Open Full Listening Insights & Charts",
                                        subtitle = "7-day activity chart, top artists, genre distribution & library health",
                                        icon = AppIcons.BarChart,
                                        onClick = onOpenInsights,
                                        modifier = Modifier.testTag("settings_open_insights")
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingsActionRow(
                                        title = "Device Audio Decoder & Error Logs",
                                        subtitle = "${codecSupport.count { it.isSupportedByDevice }} OS decoders OK • ${playbackErrors.size} error(s)",
                                        icon = AppIcons.Hearing,
                                        onClick = { activeSubPage = SettingsSubPage.DECODER_INSPECTOR }
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    SettingSwitchRow(
                                        "Collect Local Listening Stats",
                                        "Track play counts, skips, and daily listening durations locally",
                                        settings.listeningStatsEnabled,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.BarChart
                                    ) { v -> update { it.copy(listeningStatsEnabled = v) } }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    Column(
                                        modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                        verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                    ) {
                                        stats?.let { st ->
                                            Text(
                                                "Tracks: ${st.totalTracks} • Listen Time: ${TextNormalizer.formatDuration(st.totalListenMs)} • Lyrics: ${st.tracksWithLyrics} • Artwork: ${st.tracksWithArtwork}",
                                                style = MaterialTheme.typography.caption.tabular(),
                                                color = ext.subtleText
                                            )
                                        }
                                        if (dailyStats.isNotEmpty()) {
                                            Text("Recent Daily Listening", style = MaterialTheme.typography.subtitle2)
                                            dailyStats.take(5).forEach { day ->
                                                Row {
                                                    Text(day.dayBucket, fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.caption.tabular(), modifier = Modifier.width(98.dp))
                                                    Text("${TextNormalizer.formatDuration(day.totalMs)} (${day.playEvents} plays)", style = MaterialTheme.typography.caption.tabular())
                                                }
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                                            OutlinedButton(
                                                onClick = { viewModel.resetStatistics() },
                                                shape = RoundedCornerShape(CadenceRadius.sm),
                                                border = BorderStroke(0.8.dp, ext.subtleBorder),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                modifier = Modifier.weight(1f).heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                            ) {
                                                SingleLineButtonLabel("RESET STATS")
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    scope.launch(Dispatchers.IO) {
                                                        viewModel.container.database.customizationAndCacheDao().clearMetadataCache()
                                                        viewModel.clearSearchHistory()
                                                    }
                                                    viewModel.showMessage("Cleared metadata cache & search history.")
                                                },
                                                shape = RoundedCornerShape(CadenceRadius.sm),
                                                border = BorderStroke(0.8.dp, ext.subtleBorder),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                modifier = Modifier.weight(1f).heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                            ) { SingleLineButtonLabel("CLEAR CACHE") }
                                        }
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        }
                    }

                    SettingsCategory.DEVELOPER_TOOLS -> {
                        item {
                            val activeDemoCount = demoModeState.demoTrackCount.takeIf { it > 0 }
                                ?: if (settings.developerDemoModeEnabled) (stats?.totalTracks ?: 0) else 0
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    FullWidthSectionHeader(
                                        "Developer Demo Mode",
                                        Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                                    )
                                    if (demoModeState.isLoading) {
                                        LinearProgressIndicator(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("dev_demo_loading_indicator")
                                        )
                                    }
                                    if (demoModeState.statusText.isNotBlank() || !demoModeState.errorText.isNullOrBlank()) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = hPad, vertical = CadenceSpacing.xs),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            if (demoModeState.statusText.isNotBlank()) {
                                                Text(
                                                    text = demoModeState.statusText,
                                                    style = MaterialTheme.typography.caption,
                                                    color = ext.subtleText,
                                                    modifier = Modifier.testTag("dev_demo_status_text")
                                                )
                                            }
                                            demoModeState.errorText?.takeIf { it.isNotBlank() }?.let { errMsg ->
                                                Text(
                                                    text = errMsg,
                                                    style = MaterialTheme.typography.caption,
                                                    color = MaterialTheme.colors.error,
                                                    modifier = Modifier.testTag("dev_demo_error_text")
                                                )
                                            }
                                        }
                                    }
                                    SettingSwitchRow(
                                        title = "Demo Mode (iTunes Random Library)",
                                        subtitle = if (settings.developerDemoModeEnabled && stats != null) {
                                            "Active • $activeDemoCount tracks, ${stats!!.totalAlbums} albums, ${stats!!.totalArtists} artists"
                                        } else {
                                            "Populate library with random iTunes metadata without local audio files"
                                        },
                                        checked = settings.developerDemoModeEnabled,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.CloudDownload,
                                        modifier = Modifier.testTag("dev_demo_mode_switch")
                                    ) { enabled ->
                                        if (!demoModeState.isLoading) {
                                            viewModel.setDeveloperDemoMode(enabled)
                                        }
                                    }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingsActionRow(
                                        title = if (settings.developerDemoModeEnabled) {
                                            "Generate New Random iTunes Library"
                                        } else {
                                            "Load Random iTunes Demo Library"
                                        },
                                        subtitle = "Fetch fresh random tracks, albums, artists & artwork from iTunes API",
                                        trailingText = if (settings.developerDemoModeEnabled && activeDemoCount > 0) "$activeDemoCount" else null,
                                        icon = Icons.Default.Refresh,
                                        showChevron = false,
                                        enabled = !demoModeState.isLoading,
                                        onClick = { viewModel.refreshDemoLibraryFromItunes() },
                                        modifier = Modifier.testTag("dev_refresh_demo_library_btn")
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingsActionRow(
                                        title = "Clear Demo Library & Restore Local",
                                        subtitle = "Remove demo metadata items and restore your local indexed library",
                                        icon = Icons.Default.Delete,
                                        iconTint = MaterialTheme.colors.error,
                                        showChevron = false,
                                        enabled = !demoModeState.isLoading && (settings.developerDemoModeEnabled || activeDemoCount > 0),
                                        onClick = { viewModel.clearDemoLibraryAndRestoreLocal() },
                                        modifier = Modifier.testTag("dev_clear_demo_library_btn")
                                    )
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Spacer(Modifier.height(CadenceSpacing.sm))
                        }

                        item {
                            val masterUnlocked = settings.developerUnlockAllLowModeFeatures
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    FullWidthSectionHeader(
                                        "Low-Mode Feature Overrides",
                                        Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                                    )
                                    SettingSwitchRow(
                                        title = "Unlock All Low-Mode Features",
                                        subtitle = "Bypass all low-RAM, legacy Android, Battery Saver & frame-throttle restrictions",
                                        checked = settings.developerUnlockAllLowModeFeatures,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.LockOpen,
                                        modifier = Modifier.testTag("dev_unlock_all_low_mode_switch")
                                    ) { v ->
                                        viewModel.updateDeveloperOverrideSettings {
                                            it.copy(developerUnlockAllLowModeFeatures = v)
                                        }
                                    }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow(
                                        title = "Force Enable Vocal Remover & Karaoke",
                                        subtitle = buildString {
                                            append("Allow AI stem separation & live vocal removal even on low-end devices")
                                            if (masterUnlocked && !settings.developerForceEnableVocalRemover) {
                                                append(" (Unlocked by Unlock All)")
                                            }
                                        },
                                        checked = settings.developerForceEnableVocalRemover,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.Mic,
                                        modifier = Modifier.testTag("dev_force_vocal_remover_switch")
                                    ) { v ->
                                        viewModel.updateDeveloperOverrideSettings {
                                            it.copy(developerForceEnableVocalRemover = v)
                                        }
                                    }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow(
                                        title = "Force Full Graphics & Animations",
                                        subtitle = buildString {
                                            append("Enable shadows, ambient backdrop, palette extraction & full motion tier")
                                            if (masterUnlocked && !settings.developerForceFullGraphics) {
                                                append(" (Unlocked by Unlock All)")
                                            }
                                        },
                                        checked = settings.developerForceFullGraphics,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.AutoAwesome,
                                        modifier = Modifier.testTag("dev_force_full_graphics_switch")
                                    ) { v ->
                                        viewModel.updateDeveloperOverrideSettings {
                                            it.copy(developerForceFullGraphics = v)
                                        }
                                    }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow(
                                        title = "Force High-Res Artwork Decoding",
                                        subtitle = buildString {
                                            append("Use full-resolution 1440px cover decoding & higher extraction concurrency")
                                            if (masterUnlocked && !settings.developerForceHighResArtwork) {
                                                append(" (Unlocked by Unlock All)")
                                            }
                                        },
                                        checked = settings.developerForceHighResArtwork,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.HighQuality,
                                        modifier = Modifier.testTag("dev_force_highres_art_switch")
                                    ) { v ->
                                        viewModel.updateDeveloperOverrideSettings {
                                            it.copy(developerForceHighResArtwork = v)
                                        }
                                    }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow(
                                        title = "Remove Low-Mode Batch & Engine Caps",
                                        subtitle = buildString {
                                            append("Unlock full ExoPlayer buffer budgets, ONNX threads & tag enrichment caps")
                                            if (masterUnlocked && !settings.developerRemoveLowModeLimits) {
                                                append(" (Unlocked by Unlock All)")
                                            }
                                        },
                                        checked = settings.developerRemoveLowModeLimits,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.Bolt,
                                        modifier = Modifier.testTag("dev_remove_low_mode_limits_switch")
                                    ) { v ->
                                        viewModel.updateDeveloperOverrideSettings {
                                            it.copy(developerRemoveLowModeLimits = v)
                                        }
                                    }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingSwitchRow(
                                        title = "Simulate Low-End Device (QA)",
                                        subtitle = "Emulate low-RAM / LiteSpeed hardware gating for testing overrides",
                                        checked = settings.developerSimulateLowEndDevice,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.PhoneAndroid,
                                        modifier = Modifier.testTag("dev_simulate_low_end_switch")
                                    ) { v ->
                                        viewModel.updateDeveloperOverrideSettings {
                                            it.copy(developerSimulateLowEndDevice = v)
                                        }
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Spacer(Modifier.height(CadenceSpacing.sm))
                        }

                        item {
                            val isRuntimeThrottled by AdaptivePerformanceMonitor.isRuntimeThrottled.collectAsStateWithLifecycle()
                            val isPowerSave by AdaptivePerformanceMonitor.isPowerSaveMode.collectAsStateWithLifecycle()
                            val devOverridesVersion by AdaptivePerformanceMonitor.developerOverridesVersion.collectAsStateWithLifecycle()
                            val isHardwareLite = remember(context) {
                                com.example.ui.theme.computeIsLiteSpeedDevice(context)
                            }
                            val vocalSupportedNow = remember(context, devOverridesVersion) {
                                isVocalRemoverSupportedDevice(context)
                            }
                            val effectiveLiteNow = remember(
                                settings.performanceMode,
                                isRuntimeThrottled,
                                isPowerSave,
                                devOverridesVersion
                            ) {
                                AdaptivePerformanceMonitor.isEffectiveLiteSpeed(context, settings.performanceMode)
                            }
                            val motionTierNow = remember(
                                effectiveLiteNow,
                                settings.themeConfig.reducedMotion,
                                isPowerSave,
                                devOverridesVersion
                            ) {
                                AdaptivePerformanceMonitor.resolveMotionTier(
                                    isLiteSpeed = effectiveLiteNow,
                                    reducedMotion = settings.themeConfig.reducedMotion,
                                    powerSaveMode = isPowerSave
                                )
                            }

                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    FullWidthSectionHeader(
                                        "Runtime Diagnostics & Developer Actions",
                                        Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                                    )
                                    SettingsActionRow(
                                        title = "Runtime Capability Snapshot",
                                        subtitle = "SDK ${Build.VERSION.SDK_INT} • HW Lite: $isHardwareLite • Vocal Remover: ${if (vocalSupportedNow) "Unlocked" else "Locked"} • Motion: ${motionTierNow.name} • Throttle: $isRuntimeThrottled • Battery Saver: $isPowerSave",
                                        trailingText = if (effectiveLiteNow) "LITE" else "FULL",
                                        icon = AppIcons.Speed,
                                        showChevron = false,
                                        onClick = {
                                            viewModel.showMessage(
                                                "Runtime: Motion=${motionTierNow.name}, Vocal=${if (vocalSupportedNow) "Unlocked" else "Locked"}, Lite=$effectiveLiteNow"
                                            )
                                        },
                                        modifier = Modifier.testTag("dev_runtime_snapshot_row")
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingsActionRow(
                                        title = "Reset Runtime Frame Throttle",
                                        subtitle = if (isRuntimeThrottled) {
                                            "Throttle active from slow frames or trim-memory — tap to clear"
                                        } else {
                                            "No runtime frame-drop throttle active"
                                        },
                                        trailingText = if (isRuntimeThrottled) "ACTIVE" else "OK",
                                        icon = AppIcons.Bolt,
                                        showChevron = false,
                                        onClick = { viewModel.resetDeveloperRuntimeThrottle() },
                                        modifier = Modifier.testTag("dev_reset_throttle_btn")
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingsActionRow(
                                        title = "Clear Artwork, Metadata & Search Caches",
                                        subtitle = "Evict image memory caches, embedded-art cache & recent search history",
                                        icon = AppIcons.Storage,
                                        showChevron = false,
                                        onClick = { viewModel.clearDeveloperArtworkAndSearchCaches() },
                                        modifier = Modifier.testTag("dev_clear_caches_btn")
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingsActionRow(
                                        title = "Clear Playback Diagnostic Logs",
                                        subtitle = "${playbackErrors.size} recorded decoder or playback diagnostic(s)",
                                        trailingText = "${playbackErrors.size}",
                                        icon = AppIcons.Hearing,
                                        showChevron = false,
                                        enabled = playbackErrors.isNotEmpty(),
                                        onClick = { viewModel.clearPlaybackDiagnosticsLog() },
                                        modifier = Modifier.testTag("dev_clear_diagnostics_btn")
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingsActionRow(
                                        title = "Launch First-Time Setup Wizard",
                                        subtitle = "Preview onboarding folders, theme & playback setup",
                                        icon = AppIcons.Tune,
                                        onClick = onOpenSetupWizard,
                                        modifier = Modifier.testTag("dev_launch_setup_wizard_btn")
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
                                    SettingsActionRow(
                                        title = "Reset All Developer Overrides",
                                        subtitle = "Restore default hardware low-mode gating & QA flags",
                                        icon = AppIcons.Restore,
                                        iconTint = MaterialTheme.colors.error,
                                        showChevron = false,
                                        onClick = { viewModel.resetDeveloperOverridesToDefault() },
                                        modifier = Modifier.testTag("dev_reset_overrides_btn")
                                    )
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        }
                    }

                    SettingsCategory.STREAM_PODCASTS -> {
                        item {
                            LaunchedEffect(Unit) {
                                viewModel.streamController.refreshPolicyStatus()
                            }
                            val offlineBytes = remember(downloadedEpisodes, downloadedStreams) {
                                viewModel.streamController.totalOfflineBytes(downloadedEpisodes, downloadedStreams)
                            }
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.fillMaxWidth().padding(vertical = CadenceSpacing.sm)) {
                                    FullWidthSectionHeader(
                                        "Battery Saver & Power Policy",
                                        Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(CadenceRadius.md),
                                        color = if (policyStatus.isBatterySaverPaused) {
                                            MaterialTheme.colors.error.copy(alpha = 0.08f)
                                        } else {
                                            ext.elevatedSurface
                                        },
                                        border = BorderStroke(
                                            0.8.dp,
                                            if (policyStatus.isBatterySaverPaused) {
                                                MaterialTheme.colors.error.copy(alpha = 0.30f)
                                            } else {
                                                ext.subtleBorder
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = hPad, vertical = CadenceSpacing.xs)
                                            .testTag("stream_settings_policy_card")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(CadenceSpacing.md),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (policyStatus.isBatterySaverPaused) AppIcons.BatterySaver else AppIcons.VerifiedUser,
                                                    contentDescription = null,
                                                    tint = if (policyStatus.isBatterySaverPaused) MaterialTheme.colors.error else MaterialTheme.colors.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = if (policyStatus.isBatterySaverPaused) {
                                                        "Background Sync & Downloads Paused"
                                                    } else {
                                                        "Background Policy Ready"
                                                    },
                                                    style = MaterialTheme.typography.subtitle2,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            Text(
                                                text = buildString {
                                                    append("Battery: ${policyStatus.batteryPct}%")
                                                    if (policyStatus.isCharging) append(" (Charging)")
                                                    if (policyStatus.isOsPowerSave) append(" • OS Power Saver ON")
                                                    append(if (policyStatus.isWifiConnected) " • Wi-Fi Connected" else " • Metered / Offline")
                                                },
                                                style = MaterialTheme.typography.caption.tabular(),
                                                color = ext.subtleText
                                            )
                                            if (!policyStatus.pauseReason.isNullOrBlank()) {
                                                Text(
                                                    text = policyStatus.pauseReason!!,
                                                    style = MaterialTheme.typography.caption,
                                                    color = MaterialTheme.colors.error
                                                )
                                            } else if (policyStatus.nextScheduledRunMs > 0L) {
                                                val nextStr = remember(policyStatus.nextScheduledRunMs) {
                                                    SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(policyStatus.nextScheduledRunMs))
                                                }
                                                Text(
                                                    text = "Next scheduled download check: $nextStr",
                                                    style = MaterialTheme.typography.caption.tabular(),
                                                    color = MaterialTheme.colors.primary
                                                )
                                            }
                                        }
                                    }

                                    SettingSwitchRow(
                                        title = "Battery Saver (Stream & Podcasts)",
                                        subtitle = "Disables background RSS sync and automatic episode downloads when battery is low or OS Battery Saver is active",
                                        checked = settings.streamBatterySaverEnabled,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.BatterySaver,
                                        modifier = Modifier.testTag("setting_stream_battery_saver")
                                    ) { enabled -> update { it.copy(streamBatterySaverEnabled = enabled) } }

                                    if (settings.streamBatterySaverEnabled) {
                                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = hPad, vertical = CadenceSpacing.xs)) {
                                            Text("Low Battery Pause Threshold (unplugged)", style = MaterialTheme.typography.caption, color = ext.subtleText)
                                            Spacer(Modifier.height(6.dp))
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                listOf(15, 20, 30, 40).forEach { pct ->
                                                    CadenceFilterChip(
                                                        selected = settings.streamBatterySaverThresholdPct == pct,
                                                        onClick = { update { it.copy(streamBatterySaverThresholdPct = pct) } },
                                                        label = "$pct%",
                                                        modifier = Modifier.testTag("setting_battery_threshold_$pct")
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    SettingSwitchRow(
                                        title = "Warn Before Cellular Data Usage",
                                        subtitle = "Displays a policy warning if streaming/auto-downloading over metered cellular connections",
                                        checked = settings.streamWarnCellularData,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.Public
                                    ) { warn -> update { it.copy(streamWarnCellularData = warn) } }

                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(vertical = CadenceSpacing.xs))
                                    FullWidthSectionHeader(
                                        "Scheduled & Wi-Fi Auto-Download",
                                        Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                                    )

                                    SettingSwitchRow(
                                        title = "Auto-Download New Episodes",
                                        subtitle = "Automatically queue newly discovered episodes from subscribed shows",
                                        checked = settings.podcastAutoDownloadNewEpisodes,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.CloudDownload,
                                        modifier = Modifier.testTag("setting_auto_download_episodes")
                                    ) { auto -> update { it.copy(podcastAutoDownloadNewEpisodes = auto) } }

                                    SettingsDropdownRow(
                                        title = "Auto-Download Schedule",
                                        subtitle = settings.podcastAutoDownloadScheduleMode.description,
                                        selectedLabel = settings.podcastAutoDownloadScheduleMode.label,
                                        options = PodcastDownloadScheduleMode.entries.map {
                                            SettingsOptionItem(it, it.label, it.description)
                                        },
                                        selectedValue = settings.podcastAutoDownloadScheduleMode,
                                        onSelect = { mode -> update { it.copy(podcastAutoDownloadScheduleMode = mode) } },
                                        icon = AppIcons.Schedule,
                                        modifier = Modifier.testTag("setting_download_schedule_mode")
                                    )

                                    if (settings.podcastAutoDownloadScheduleMode == PodcastDownloadScheduleMode.DAILY_TIME) {
                                        val timeLabel = String.format(Locale.US, "%02d:%02d", settings.podcastAutoDownloadHour, settings.podcastAutoDownloadMinute)
                                        SettingsActionRow(
                                            title = "Daily Scheduled Time",
                                            subtitle = "Runs once daily after $timeLabel",
                                            icon = AppIcons.Timer,
                                            trailingText = timeLabel,
                                            onClick = { showDailyScheduleTimeDialog = true },
                                            modifier = Modifier.testTag("setting_download_daily_time")
                                        )
                                    }

                                    SettingSwitchRow(
                                        title = "Download Over Wi-Fi Only",
                                        subtitle = "Wait for an unmetered Wi-Fi network before running scheduled episode downloads",
                                        checked = settings.podcastDownloadWifiOnly,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.Wifi,
                                        modifier = Modifier.testTag("setting_download_wifi_only")
                                    ) { wifiOnly -> update { it.copy(podcastDownloadWifiOnly = wifiOnly) } }

                                    SettingSwitchRow(
                                        title = "Only Download While Charging",
                                        subtitle = "Defer background podcast downloads until the charger is connected",
                                        checked = settings.podcastDownloadOnlyWhenCharging,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.Bolt,
                                        modifier = Modifier.testTag("setting_download_charging_only")
                                    ) { charging -> update { it.copy(podcastDownloadOnlyWhenCharging = charging) } }

                                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = hPad, vertical = CadenceSpacing.xs)) {
                                        Text("Keep Max Offline Episodes per Show", style = MaterialTheme.typography.caption, color = ext.subtleText)
                                        Spacer(Modifier.height(6.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf(3 to "3 eps", 5 to "5 eps", 10 to "10 eps", 0 to "Unlimited").forEach { (limit, label) ->
                                                CadenceFilterChip(
                                                    selected = settings.podcastMaxDownloadedPerShow == limit,
                                                    onClick = { update { it.copy(podcastMaxDownloadedPerShow = limit) } },
                                                    label = label
                                                )
                                            }
                                        }
                                    }

                                    SettingSwitchRow(
                                        title = "Delete Offline File After Played",
                                        subtitle = "Automatically remove downloaded episode audio once playback finishes",
                                        checked = settings.podcastDeleteAfterPlayed,
                                        horizontalPadding = hPad,
                                        icon = Icons.Default.Delete
                                    ) { del -> update { it.copy(podcastDeleteAfterPlayed = del) } }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                    ) {
                                        Button(
                                            onClick = { viewModel.streamController.triggerScheduledDownloadSweep(ignoreConstraints = false) },
                                            elevation = cadenceButtonElevation(),
                                            modifier = Modifier.weight(1f).testTag("setting_run_scheduled_downloads_btn")
                                        ) {
                                            SingleLineButtonLabel("RUN QUEUE (${queuedAutoDownloads.size})")
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.streamController.refreshAllSubscribedPodcasts() },
                                            enabled = !isRefreshingPodcasts,
                                            modifier = Modifier.weight(1f).testTag("setting_sync_feeds_now_btn")
                                        ) {
                                            SingleLineButtonLabel(if (isRefreshingPodcasts) "SYNCING..." else "SYNC FEEDS")
                                        }
                                    }

                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(vertical = CadenceSpacing.xs))
                                    FullWidthSectionHeader(
                                        "Background RSS Feed Sync",
                                        Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                                    )

                                    SettingSwitchRow(
                                        title = "Background Podcast Sync",
                                        subtitle = "Periodically checks subscribed RSS feeds for new episodes (respects Battery Saver)",
                                        checked = settings.podcastBackgroundSyncEnabled,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.Sync,
                                        modifier = Modifier.testTag("setting_podcast_bg_sync")
                                    ) { bgSync -> update { it.copy(podcastBackgroundSyncEnabled = bgSync) } }

                                    if (settings.podcastBackgroundSyncEnabled) {
                                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = hPad, vertical = CadenceSpacing.xs)) {
                                            Text("Feed Refresh Interval", style = MaterialTheme.typography.caption, color = ext.subtleText)
                                            Spacer(Modifier.height(6.dp))
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                listOf(2, 6, 12, 24).forEach { hrs ->
                                                    CadenceFilterChip(
                                                        selected = settings.podcastSyncIntervalHours == hrs,
                                                        onClick = { update { it.copy(podcastSyncIntervalHours = hrs) } },
                                                        label = "Every ${hrs}h"
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(vertical = CadenceSpacing.xs))
                                    FullWidthSectionHeader(
                                        "Podcast Player & Live Radio Defaults",
                                        Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                                    )

                                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = hPad, vertical = CadenceSpacing.xs)) {
                                        Text("Default Podcast Speed", style = MaterialTheme.typography.caption, color = ext.subtleText)
                                        Spacer(Modifier.height(6.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf(0.85f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f).forEach { spd ->
                                                CadenceFilterChip(
                                                    selected = kotlin.math.abs(settings.podcastDefaultSpeed - spd) < 0.02f,
                                                    onClick = { update { it.copy(podcastDefaultSpeed = spd) } },
                                                    label = "${spd}x"
                                                )
                                            }
                                        }
                                    }

                                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = hPad, vertical = CadenceSpacing.xs)) {
                                        Text("Podcast Skip Back / Skip Forward", style = MaterialTheme.typography.caption, color = ext.subtleText)
                                        Spacer(Modifier.height(6.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf(10 to 15, 15 to 30, 30 to 45).forEach { (back, fwd) ->
                                                CadenceFilterChip(
                                                    selected = settings.podcastSeekBackSec == back && settings.podcastSeekForwardSec == fwd,
                                                    onClick = { update { it.copy(podcastSeekBackSec = back, podcastSeekForwardSec = fwd) } },
                                                    label = "-${back}s / +${fwd}s"
                                                )
                                            }
                                        }
                                    }

                                    SettingSwitchRow(
                                        title = "Auto-Play Next Episode",
                                        subtitle = "Continue to the next episode in the show queue when finished",
                                        checked = settings.podcastAutoPlayNext,
                                        horizontalPadding = hPad,
                                        icon = Icons.Default.PlayArrow
                                    ) { nextEp -> update { it.copy(podcastAutoPlayNext = nextEp) } }

                                    SettingSwitchRow(
                                        title = "Skip Silence in Spoken Audio",
                                        subtitle = "Trim long pauses automatically when podcast playback starts",
                                        checked = settings.podcastSkipSilence,
                                        horizontalPadding = hPad,
                                        icon = AppIcons.Speed
                                    ) { skip -> update { it.copy(podcastSkipSilence = skip) } }

                                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = hPad, vertical = CadenceSpacing.xs)) {
                                        Text("Mark Episode Played Threshold", style = MaterialTheme.typography.caption, color = ext.subtleText)
                                        Spacer(Modifier.height(6.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf(85, 90, 95, 100).forEach { pct ->
                                                CadenceFilterChip(
                                                    selected = settings.podcastMarkPlayedAtPercent == pct,
                                                    onClick = { update { it.copy(podcastMarkPlayedAtPercent = pct) } },
                                                    label = "$pct%"
                                                )
                                            }
                                        }
                                    }

                                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = hPad, vertical = CadenceSpacing.xs)) {
                                        Text("Live Radio Buffer Preset", style = MaterialTheme.typography.caption, color = ext.subtleText)
                                        Spacer(Modifier.height(6.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf(750 to "Fast (750ms)", 1500 to "Balanced (1.5s)", 3000 to "Stable (3.0s)").forEach { (ms, label) ->
                                                CadenceFilterChip(
                                                    selected = settings.radioBufferPresetMs == ms,
                                                    onClick = { update { it.copy(radioBufferPresetMs = ms) } },
                                                    label = label
                                                )
                                            }
                                        }
                                    }

                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(vertical = CadenceSpacing.xs))
                                    FullWidthSectionHeader(
                                        "Home Shelves & Offline Storage",
                                        Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                                    )

                                    SettingSwitchRow(
                                        title = "Show Stream Shelves on Home",
                                        subtitle = "Display Followed Podcasts, Favorite Radios, Liked Episodes & Offline downloads on Home",
                                        checked = settings.homeShowStreamShelves,
                                        horizontalPadding = hPad,
                                        icon = Icons.Default.Favorite,
                                        modifier = Modifier.testTag("setting_home_stream_shelves")
                                    ) { show -> update { it.copy(homeShowStreamShelves = show) } }

                                    SettingsActionRow(
                                        title = "Offline Stream & Podcast Storage",
                                        subtitle = "${downloadedEpisodes.size} episode(s) & ${downloadedStreams.size} stream(s) • ${TextNormalizer.formatFileSize(offlineBytes)}",
                                        icon = AppIcons.Storage,
                                        trailingText = if (downloadedEpisodes.isNotEmpty() || downloadedStreams.isNotEmpty()) "Clear" else "Empty",
                                        onClick = {
                                            if (downloadedEpisodes.isNotEmpty() || downloadedStreams.isNotEmpty()) {
                                                showClearOfflineConfirm = true
                                            }
                                        }
                                    )

                                    SettingsActionRow(
                                        title = "Import Podcast Subscriptions (OPML)",
                                        subtitle = "Import RSS podcast feeds from any OPML / XML backup file",
                                        icon = AppIcons.FileOpen,
                                        trailingText = "Import",
                                        onClick = {
                                            opmlImportLauncher.launch(arrayOf("text/xml", "application/xml", "text/x-opml", "*/*"))
                                        },
                                        modifier = Modifier.testTag("setting_import_opml_row")
                                    )

                                    SettingsActionRow(
                                        title = "Export Podcast Subscriptions (OPML)",
                                        subtitle = "Save your followed podcast feeds as an OPML 2.0 file",
                                        icon = AppIcons.SaveAlt,
                                        trailingText = "Export",
                                        onClick = {
                                            opmlExportLauncher.launch("cadence-podcasts.opml")
                                        },
                                        modifier = Modifier.testTag("setting_export_opml_row")
                                    )
                                }
                            }
                        }
                    }

                    SettingsCategory.ABOUT -> {
                        item {
                            Surface(color = ext.elevatedSurface, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.lg),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CadenceBrandLogo(
                                        size = 64.dp,
                                        shape = CircleShape,
                                        backgroundColor = MaterialTheme.colors.primary,
                                        contentColor = MaterialTheme.colors.onPrimary,
                                        elevation = if (ext.isLiteSpeed) 0.dp else 2.dp
                                    )
                                    Spacer(Modifier.width(CadenceSpacing.md))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Cadence Local Music Player", style = MaterialTheme.typography.h6)
                                        Text(
                                            "Version ${BuildConfig.VERSION_NAME} • API ${Build.VERSION.SDK_INT}",
                                            style = MaterialTheme.typography.caption.tabular(),
                                            color = MaterialTheme.colors.primary
                                        )
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor)
                            Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.md)
                                ) {
                                    Text(
                                        "Offline-first Material Design audio player powered by Android Media3/ExoPlayer, Room, TagLib/JAudioTagger, and real-time LRC synchronization.",
                                        style = MaterialTheme.typography.body2,
                                        color = ext.subtleText
                                    )
                                    OutlinedButton(
                                        onClick = { showResetConfirm = true },
                                        shape = RoundedCornerShape(CadenceRadius.sm),
                                        border = BorderStroke(0.8.dp, ext.subtleBorder),
                                        contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                        modifier = Modifier.fillMaxWidth().heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                    ) {
                                        SingleLineButtonLabel("RESET SETTINGS TO DEFAULTS", color = MaterialTheme.colors.error)
                                    }
                                }
                            }
                        }
                    }

                    else -> Unit
                        }
                    }
                }
                }
            }

            if (twoPane) {
                Row(modifier = Modifier.fillMaxSize()) {
                    renderCategoryList(Modifier.width(304.dp).fillMaxHeight())
                    Box(
                        modifier = Modifier
                            .width(0.8.dp)
                            .fillMaxHeight()
                            .background(ext.dividerColor)
                    )
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        renderDetailPane(selectedCategoryForPane ?: SettingsCategory.APPEARANCE, Modifier.fillMaxSize())
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    val currentCat = activeCategory
                    if (currentCat == null) {
                        renderCategoryList(Modifier.fillMaxSize())
                    } else {
                        renderDetailPane(currentCat, Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    horizontalPadding: androidx.compose.ui.unit.Dp = 0.dp,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    onCheckedChange: (Boolean) -> Unit
) {
    val ext = LocalCadenceTheme.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = horizontalPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colors.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(CadenceSpacing.md))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.subtitle1)
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.body2, color = ext.subtleText)
            }
        }
        Spacer(Modifier.width(CadenceSpacing.sm))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
