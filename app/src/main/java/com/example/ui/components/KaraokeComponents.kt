package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Switch
import androidx.compose.material.SwitchDefaults
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.model.KaraokeAiModelSpec
import com.example.core.model.KaraokeAiModels
import com.example.core.model.KaraokePreset
import com.example.core.model.KaraokeUnloadedSegmentMode
import com.example.core.model.KaraokeVocalMethod
import com.example.core.model.LrcLine
import com.example.data.lyrics.KaraokeCountdown
import com.example.data.lyrics.LyricsSyncEngine
import com.example.data.preferences.AppSettingsSnapshot
import com.example.player.DownloadedModelInfo
import com.example.player.KaraokeAudioProcessor
import com.example.player.ModelDownloadStatus
import com.example.player.NeuralSeparationState
import com.example.ui.icons.AppIcons
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.contrastOnColor
import com.example.ui.theme.tabular
import kotlin.math.roundToInt

/**
 * Progressive word-by-word karaoke sweep lyric line.
 * Uses exact `<mm:ss.xx>` LRC word timestamps when available, or smart pacing across the active line.
 */
@Composable
fun KaraokeSweepText(
    line: LrcLine,
    nextLineTimeMs: Long?,
    trackDurationMs: Long,
    positionMs: Long,
    activeColor: Color,
    inactiveColor: Color,
    style: TextStyle,
    textAlign: TextAlign = TextAlign.Start,
    modifier: Modifier = Modifier
) {
    val tokens = remember(line.id, line.text, line.words, nextLineTimeMs, trackDurationMs, positionMs) {
        LyricsSyncEngine.computeSmartWordSweep(
            line = line,
            nextLineTimeMs = nextLineTimeMs,
            trackDurationMs = trackDurationMs,
            positionMs = positionMs
        )
    }

    if (tokens.isEmpty()) {
        Text(
            text = line.text.ifBlank { "♪" },
            style = style.copy(fontWeight = FontWeight.Bold),
            color = activeColor,
            textAlign = textAlign,
            modifier = modifier
        )
        return
    }

    val annotated = buildAnnotatedString {
        tokens.forEach { tok ->
            val fraction = tok.fillFraction.coerceIn(0f, 1f)
            val blended = lerp(inactiveColor, activeColor, fraction)
            val weight = when {
                tok.isCurrent || fraction >= 0.55f -> FontWeight.Bold
                else -> FontWeight.SemiBold
            }
            withStyle(
                SpanStyle(
                    color = blended,
                    fontWeight = weight
                )
            ) {
                append(tok.text)
            }
        }
    }

    Text(
        text = annotated,
        style = style,
        textAlign = textAlign,
        modifier = modifier
    )
}

@Composable
fun KaraokeCountdownCue(
    countdown: KaraokeCountdown?,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(visible = countdown != null, modifier = modifier) {
        countdown?.let { cue ->
            val ext = LocalCadenceTheme.current
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = accentColor.copy(alpha = 0.16f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("karaoke_countdown_cue")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Mic,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(15.dp)
                    )
                    val reduceMotion = ext.isLiteSpeed || ext.config.reducedMotion
                    AnimatedContent(
                        targetState = cue.secondsRemaining,
                        transitionSpec = {
                            if (reduceMotion) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else {
                                (fadeIn(tween(150)) + slideInVertically { it / 3 })
                                    .togetherWith(fadeOut(tween(120)) + slideOutVertically { -it / 3 })
                            }
                        },
                        label = "karaoke_countdown_tick"
                    ) { secs ->
                        Text(
                            text = if (cue.isIntro) "Vocals in $secs" else "Back in $secs",
                            style = MaterialTheme.typography.caption.tabular().copy(fontWeight = FontWeight.Bold),
                            color = accentColor,
                            maxLines = 1
                        )
                    }
                    if (cue.nextLinePreview.isNotBlank()) {
                        Text(
                            text = "• ${cue.nextLinePreview}",
                            style = MaterialTheme.typography.caption,
                            color = ext.subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun KaraokeQuickStrip(
    settings: AppSettingsSnapshot,
    accentColor: Color,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (KaraokePreset) -> Unit,
    onChangePitchSemitones: (Int) -> Unit,
    onOpenFullControls: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("karaoke_quick_strip")
    ) {
        Divider(color = ext.dividerColor, thickness = 0.6.dp)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = AppIcons.Mic,
                contentDescription = null,
                tint = if (settings.karaokeEnabled) accentColor else ext.subtleText,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (settings.karaokeEnabled) {
                    "Karaoke AI ${(settings.karaokeVocalReduction * 100f).roundToInt()}%"
                } else {
                    "Karaoke Off"
                },
                style = MaterialTheme.typography.caption.tabular().copy(fontWeight = FontWeight.SemiBold),
                color = if (settings.karaokeEnabled) accentColor else ext.subtleText,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                OutlinedButton(
                    onClick = { onChangePitchSemitones(settings.karaokePitchSemitones - 1) },
                    enabled = settings.karaokePitchSemitones > -6,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier
                        .heightIn(min = 34.dp)
                        .testTag("karaoke_quick_key_down")
                ) {
                    SingleLineButtonLabel("-", style = MaterialTheme.typography.caption.tabular())
                }
                Text(
                    text = if (settings.karaokePitchSemitones == 0) "Key 0" else "Key ${if (settings.karaokePitchSemitones > 0) "+" else ""}${settings.karaokePitchSemitones}",
                    style = MaterialTheme.typography.overline.tabular(),
                    color = if (settings.karaokePitchSemitones != 0) accentColor else ext.subtleText,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onChangePitchSemitones(0) }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
                OutlinedButton(
                    onClick = { onChangePitchSemitones(settings.karaokePitchSemitones + 1) },
                    enabled = settings.karaokePitchSemitones < 6,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier
                        .heightIn(min = 34.dp)
                        .testTag("karaoke_quick_key_up")
                ) {
                    SingleLineButtonLabel("+", style = MaterialTheme.typography.caption.tabular())
                }
            }
            TextButton(
                onClick = onOpenFullControls,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.testTag("karaoke_quick_tune_btn")
            ) {
                SingleLineButtonLabel("TUNE", style = MaterialTheme.typography.overline, color = accentColor)
            }
            Switch(
                checked = settings.karaokeEnabled,
                onCheckedChange = onToggleEnabled,
                colors = SwitchDefaults.colors(checkedThumbColor = accentColor),
                modifier = Modifier.testTag("karaoke_quick_switch")
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                KaraokePreset.INSTRUMENTAL to "Instrumental",
                KaraokePreset.GUIDE_VOCAL to "Guide",
                KaraokePreset.ACCOMPANIMENT to "Backing"
            ).forEach { (preset, shortName) ->
                val selected = settings.karaokeEnabled && settings.karaokePreset == preset
                CadenceFilterChip(
                    selected = selected,
                    onClick = { onSelectPreset(preset) },
                    label = shortName,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartKaraokeControlsBody(
    settings: AppSettingsSnapshot,
    accentColor: Color,
    horizontalPadding: Dp,
    hasSyncedLyrics: Boolean,
    isFetchingLyrics: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (KaraokePreset) -> Unit,
    onChangeVocalReduction: (Float) -> Unit,
    onChangePitchSemitones: (Int) -> Unit,
    onToggleAutoOpenLyrics: (Boolean) -> Unit,
    onShiftLyricsOffsetMs: ((Long) -> Unit)? = null,
    onFetchOnlineLyrics: (() -> Unit)? = null,
    downloadedModels: Map<String, DownloadedModelInfo> = emptyMap(),
    modelDownloadStatus: ModelDownloadStatus = ModelDownloadStatus.Idle,
    neuralSeparationState: NeuralSeparationState = NeuralSeparationState.Idle,
    stemCacheBytes: Long = 0L,
    currentTrackTitle: String? = null,
    isCurrentTrackAiStemReady: Boolean = false,
    isBufferingForSegment: Boolean = false,
    isUsingSpectralFallback: Boolean = false,
    isFeatureSupported: Boolean = true,
    isPartialCacheAvailable: Boolean = false,
    bufferingStatusMessage: String = "",
    onSelectAiModel: ((String) -> Unit)? = null,
    onDownloadAiModel: ((KaraokeAiModelSpec) -> Unit)? = null,
    onCancelModelDownload: (() -> Unit)? = null,
    onDeleteAiModel: ((String) -> Unit)? = null,
    onSeparateCurrentTrack: (() -> Unit)? = null,
    onCancelSeparation: (() -> Unit)? = null,
    onClearStemCache: (() -> Unit)? = null,
    onSelectUnloadedSegmentMode: ((KaraokeUnloadedSegmentMode) -> Unit)? = null,
    onExportCurrentInstrumental: (() -> Unit)? = null,
    showMasterSwitch: Boolean = true,
    showModelsSection: Boolean = true,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    var reductionDraft by remember(settings.karaokeVocalReduction) {
        mutableFloatStateOf(settings.karaokeVocalReduction)
    }

    Surface(color = MaterialTheme.colors.surface, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (!isFeatureSupported) {
                Surface(
                    color = MaterialTheme.colors.error.copy(alpha = 0.12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("karaoke_unsupported_device_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPadding, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colors.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Vocal Remover is disabled on low-end devices",
                                style = MaterialTheme.typography.subtitle2,
                                color = MaterialTheme.colors.error
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "AI neural stem separation requires Android 10+ and more than 3.5 GB RAM.",
                                style = MaterialTheme.typography.caption,
                                color = ext.subtleText
                            )
                        }
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
            }

            if (showMasterSwitch) {
                // Master toggle row matching main UI SettingSwitchRow layout
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable(enabled = isFeatureSupported) { onToggleEnabled(!settings.karaokeEnabled) }
                        .padding(horizontal = horizontalPadding, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = AppIcons.Mic,
                        contentDescription = null,
                        tint = if (isFeatureSupported) accentColor else ext.subtleText.copy(alpha = 0.5f),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(CadenceSpacing.md))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Vocal Remover & Karaoke",
                            style = MaterialTheme.typography.subtitle1,
                            color = if (isFeatureSupported) MaterialTheme.colors.onSurface else ext.subtleText
                        )
                        Spacer(Modifier.height(2.dp))
                        val activeModelName = KaraokeAiModels.byId(settings.karaokeAiModelId).displayName
                        Text(
                            text = when {
                                !isFeatureSupported -> "Unavailable on this device"
                                settings.karaokeEnabled -> "Neural AI • $activeModelName • ${(reductionDraft * 100f).roundToInt()}% cut • ${KaraokeAudioProcessor.formatSemitonesLabel(settings.karaokePitchSemitones)}"
                                else -> "Offline Neural MDX-Net vocal removal • Separates any position you seek to"
                            },
                            style = MaterialTheme.typography.body2,
                            color = ext.subtleText
                        )
                    }
                    Spacer(Modifier.width(CadenceSpacing.sm))
                    Switch(
                        checked = isFeatureSupported && settings.karaokeEnabled,
                        onCheckedChange = onToggleEnabled,
                        enabled = isFeatureSupported,
                        colors = SwitchDefaults.colors(checkedThumbColor = accentColor),
                        modifier = Modifier.testTag("karaoke_master_switch")
                    )
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
            }

            if (isBufferingForSegment) {
                Surface(
                    color = accentColor.copy(alpha = 0.12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("karaoke_ai_buffering_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPadding, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            color = accentColor,
                            strokeWidth = 2.2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = bufferingStatusMessage.ifBlank { "Loading AI vocal stem at current position…" },
                            style = MaterialTheme.typography.caption.tabular(),
                            color = accentColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
            } else if (isUsingSpectralFallback && settings.karaokeEnabled && isFeatureSupported) {
                Surface(
                    color = accentColor.copy(alpha = 0.10f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("karaoke_spectral_fallback_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPadding, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.AutoAwesome,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Real-time Spectral AI active for unloaded segment • Switching to Neural AI as chunks finish",
                            style = MaterialTheme.typography.caption,
                            color = accentColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
            }

            // AI Neural Model Manager + Active Track Separation
            run {
                val selectedModelInstalled = downloadedModels.containsKey(settings.karaokeAiModelId)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (neuralSeparationState) {
                        is NeuralSeparationState.Processing -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.AutoAwesome,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = neuralSeparationState.trackTitle,
                                        style = MaterialTheme.typography.subtitle2,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = neuralSeparationState.stage,
                                        style = MaterialTheme.typography.caption.tabular(),
                                        color = accentColor
                                    )
                                    if (neuralSeparationState.isPlayableRealtime) {
                                        val chunkSummary = if (neuralSeparationState.totalChunks > 0) {
                                            "Playable in real time • ${neuralSeparationState.readyChunks}/${neuralSeparationState.totalChunks} chunks • Seek anywhere"
                                        } else {
                                            "Playable in real time while separating • Seek anywhere"
                                        }
                                        Text(
                                            text = chunkSummary,
                                            style = MaterialTheme.typography.caption.tabular(),
                                            color = ext.subtleText,
                                            modifier = Modifier.testTag("karaoke_ai_realtime_hint")
                                        )
                                    }
                                }
                                if (onCancelSeparation != null) {
                                    OutlinedButton(
                                        onClick = onCancelSeparation,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("karaoke_ai_cancel_btn")
                                    ) {
                                        SingleLineButtonLabel("Pause", style = MaterialTheme.typography.caption)
                                    }
                                }
                            }
                            LinearProgressIndicator(
                                progress = neuralSeparationState.progress.coerceIn(0f, 1f),
                                color = accentColor,
                                backgroundColor = accentColor.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .testTag("karaoke_ai_progress")
                            )
                        }
                        else -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (isCurrentTrackAiStemReady && isFeatureSupported) accentColor else ext.subtleText,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when {
                                            isCurrentTrackAiStemReady -> "AI Instrumental Active"
                                            isPartialCacheAvailable -> "Partial Separation Saved"
                                            else -> "Separate Vocals With AI"
                                        },
                                        style = MaterialTheme.typography.subtitle1
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    val errState = neuralSeparationState as? NeuralSeparationState.Error
                                    Text(
                                        text = when {
                                            !isFeatureSupported -> "Disabled on low-end devices"
                                            errState != null -> errState.message
                                            currentTrackTitle.isNullOrBlank() -> "Play any library track to extract an AI instrumental"
                                            !selectedModelInstalled -> "Download a free AI model below to separate \"$currentTrackTitle\""
                                            isCurrentTrackAiStemReady -> "Cached AI stem active for \"$currentTrackTitle\""
                                            isPartialCacheAvailable -> "Resume cached progress for \"$currentTrackTitle\" where you left off"
                                            else -> "Isolate vocals from \"$currentTrackTitle\" using ${KaraokeAiModels.byId(settings.karaokeAiModelId).displayName}"
                                        },
                                        style = MaterialTheme.typography.body2,
                                        color = if (errState != null && isFeatureSupported) MaterialTheme.colors.error else ext.subtleText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (onSeparateCurrentTrack != null) {
                                    Button(
                                        onClick = onSeparateCurrentTrack,
                                        enabled = isFeatureSupported && !currentTrackTitle.isNullOrBlank() && selectedModelInstalled,
                                        colors = ButtonDefaults.buttonColors(
                                            backgroundColor = accentColor,
                                            contentColor = contrastOnColor(accentColor)
                                        ),
                                        elevation = ButtonDefaults.elevation(0.dp, if (ext.isLiteSpeed) 0.dp else 2.dp),
                                        modifier = Modifier.testTag("karaoke_ai_separate_btn")
                                    ) {
                                        SingleLineButtonLabel(
                                            text = when {
                                                isCurrentTrackAiStemReady -> "Ready ✓"
                                                isPartialCacheAvailable -> "Resume"
                                                else -> "Separate"
                                            },
                                            style = MaterialTheme.typography.caption
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)

                if (showModelsSection) {
                    KaraokeAiModelsSection(
                        selectedModelId = settings.karaokeAiModelId,
                        accentColor = accentColor,
                        horizontalPadding = horizontalPadding,
                        downloadedModels = downloadedModels,
                        modelDownloadStatus = modelDownloadStatus,
                        stemCacheBytes = stemCacheBytes,
                        isFeatureSupported = isFeatureSupported,
                        onSelectAiModel = onSelectAiModel,
                        onDownloadAiModel = onDownloadAiModel,
                        onCancelModelDownload = onCancelModelDownload,
                        onDeleteAiModel = onDeleteAiModel,
                        onClearStemCache = onClearStemCache
                    )
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }
            }

            // Unloaded AI Segment Behavior selector (Spectral fallback vs Wait Loading)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
            ) {
                Text(
                    text = "When AI Segment Isn't Loaded",
                    style = MaterialTheme.typography.subtitle2
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                ) {
                    KaraokeUnloadedSegmentMode.entries.forEach { mode ->
                        val selected = settings.karaokeUnloadedSegmentMode == mode
                        CadenceFilterChip(
                            selected = selected,
                            onClick = { if (isFeatureSupported) onSelectUnloadedSegmentMode?.invoke(mode) },
                            label = mode.label,
                            modifier = Modifier.testTag("karaoke_unloaded_${mode.name}")
                        )
                    }
                }
                Text(
                    text = settings.karaokeUnloadedSegmentMode.description,
                    style = MaterialTheme.typography.caption,
                    color = ext.subtleText
                )
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)

            if (onExportCurrentInstrumental != null) {
                // Save Completed Instrumentals directly to Music/Cadence (preserves tags + " (Instrumental)" suffix)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Folder,
                        contentDescription = null,
                        tint = if (isCurrentTrackAiStemReady) accentColor else ext.subtleText,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Save Clean Instrumental",
                            style = MaterialTheme.typography.subtitle2
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Saves to Music/Cadence • Keeps original tags + (Instrumental)",
                            style = MaterialTheme.typography.caption,
                            color = ext.subtleText
                        )
                    }
                    Button(
                        onClick = onExportCurrentInstrumental,
                        enabled = isFeatureSupported && isCurrentTrackAiStemReady,
                        colors = ButtonDefaults.buttonColors(
                            backgroundColor = accentColor,
                            contentColor = contrastOnColor(accentColor)
                        ),
                        elevation = ButtonDefaults.elevation(0.dp, if (ext.isLiteSpeed) 0.dp else 2.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("karaoke_export_now_btn")
                    ) {
                        SingleLineButtonLabel(
                            text = if (isCurrentTrackAiStemReady) "Save File" else "Separate First",
                            style = MaterialTheme.typography.caption
                        )
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
            }

            // Vocal Separation Preset chips
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
            ) {
                Text(
                    text = "Vocal Separation Mode",
                    style = MaterialTheme.typography.subtitle2
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                ) {
                    listOf(
                        KaraokePreset.INSTRUMENTAL,
                        KaraokePreset.GUIDE_VOCAL,
                        KaraokePreset.ACCOMPANIMENT
                    ).forEach { preset ->
                        val selected = settings.karaokeEnabled && settings.karaokePreset == preset
                        CadenceFilterChip(
                            selected = selected,
                            onClick = { if (isFeatureSupported) onSelectPreset(preset) },
                            label = preset.label,
                            modifier = Modifier.testTag("karaoke_preset_${preset.name}")
                        )
                    }
                }
                Text(
                    text = settings.karaokePreset.description,
                    style = MaterialTheme.typography.caption,
                    color = ext.subtleText
                )
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)

            // Vocal Removal Strength slider
            val pct = (reductionDraft * 100f).roundToInt()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = 10.dp)
                    .cadenceSliderDoubleTapReset(
                        enabled = gesturePrefs.doubleTapSliderReset,
                        hapticEnabled = gesturePrefs.hapticFeedback
                    ) {
                        reductionDraft = 0.92f
                        onChangeVocalReduction(0.92f)
                    }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Vocal Removal Strength: $pct%",
                        style = MaterialTheme.typography.caption.tabular(),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (pct >= 85) "Strong" else if (pct >= 55) "Balanced" else "Light",
                        style = MaterialTheme.typography.caption.tabular(),
                        fontFamily = JetBrainsMonoFamily,
                        color = accentColor
                    )
                }
                Slider(
                    value = reductionDraft,
                    onValueChange = { if (isFeatureSupported) reductionDraft = it },
                    onValueChangeFinished = { if (isFeatureSupported) onChangeVocalReduction(reductionDraft) },
                    enabled = isFeatureSupported,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor
                    ),
                    modifier = Modifier.testTag("karaoke_vocal_slider")
                )
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)

            // Key Transpose (-6 .. +6 semitones)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Vocal Key Transpose",
                        style = MaterialTheme.typography.subtitle1
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Shift song key cleanly without changing tempo",
                        style = MaterialTheme.typography.body2,
                        color = ext.subtleText
                    )
                }
                Spacer(Modifier.width(CadenceSpacing.sm))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OutlinedButton(
                        onClick = { onChangePitchSemitones(settings.karaokePitchSemitones - 1) },
                        enabled = isFeatureSupported && settings.karaokePitchSemitones > -6,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("karaoke_pitch_down")
                    ) {
                        SingleLineButtonLabel("-1", style = MaterialTheme.typography.button.tabular())
                    }
                    Text(
                        text = KaraokeAudioProcessor.formatSemitonesLabel(settings.karaokePitchSemitones),
                        style = MaterialTheme.typography.caption.tabular().copy(fontWeight = FontWeight.Bold),
                        color = if (settings.karaokePitchSemitones != 0) accentColor else MaterialTheme.colors.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .clickable(enabled = isFeatureSupported) { onChangePitchSemitones(0) }
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                            .testTag("karaoke_pitch_value")
                    )
                    OutlinedButton(
                        onClick = { onChangePitchSemitones(settings.karaokePitchSemitones + 1) },
                        enabled = isFeatureSupported && settings.karaokePitchSemitones < 6,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("karaoke_pitch_up")
                    ) {
                        SingleLineButtonLabel("+1", style = MaterialTheme.typography.button.tabular())
                    }
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)

            // Auto-Open Lyrics toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { onToggleAutoOpenLyrics(!settings.karaokeAutoOpenLyrics) }
                    .padding(horizontal = horizontalPadding, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto-Open Synced Lyrics", style = MaterialTheme.typography.subtitle1)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Switch Now Playing artwork to word-sweep lyrics when Karaoke turns on",
                        style = MaterialTheme.typography.body2,
                        color = ext.subtleText
                    )
                }
                Spacer(Modifier.width(CadenceSpacing.sm))
                Switch(
                    checked = settings.karaokeAutoOpenLyrics,
                    onCheckedChange = onToggleAutoOpenLyrics,
                    colors = SwitchDefaults.colors(checkedThumbColor = accentColor),
                    modifier = Modifier.testTag("karaoke_auto_lyrics_switch")
                )
            }

            if (onShiftLyricsOffsetMs != null && hasSyncedLyrics) {
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Lyric Timing Nudge",
                        style = MaterialTheme.typography.subtitle1,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { onShiftLyricsOffsetMs(-100L) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        SingleLineButtonLabel("-0.1s", style = MaterialTheme.typography.caption.tabular())
                    }
                    OutlinedButton(
                        onClick = { onShiftLyricsOffsetMs(100L) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        SingleLineButtonLabel("+0.1s", style = MaterialTheme.typography.caption.tabular())
                    }
                }
            }

            if (onFetchOnlineLyrics != null && !hasSyncedLyrics) {
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Synced Lyrics Missing", style = MaterialTheme.typography.subtitle1)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Fetch timed karaoke lyrics online for this track",
                            style = MaterialTheme.typography.body2,
                            color = ext.subtleText
                        )
                    }
                    Button(
                        onClick = onFetchOnlineLyrics,
                        enabled = !isFetchingLyrics,
                        colors = ButtonDefaults.buttonColors(backgroundColor = accentColor),
                        elevation = ButtonDefaults.elevation(0.dp, if (ext.isLiteSpeed) 0.dp else 2.dp),
                        modifier = Modifier.testTag("karaoke_fetch_lyrics_btn")
                    ) {
                        if (isFetchingLyrics) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            SingleLineButtonLabel("Fetch Lyrics", style = MaterialTheme.typography.caption)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KaraokeAiModelsSection(
    selectedModelId: String,
    accentColor: Color,
    horizontalPadding: Dp,
    downloadedModels: Map<String, DownloadedModelInfo>,
    modelDownloadStatus: ModelDownloadStatus,
    stemCacheBytes: Long,
    isFeatureSupported: Boolean,
    onSelectAiModel: ((String) -> Unit)? = null,
    onDownloadAiModel: ((KaraokeAiModelSpec) -> Unit)? = null,
    onCancelModelDownload: (() -> Unit)? = null,
    onDeleteAiModel: ((String) -> Unit)? = null,
    onClearStemCache: (() -> Unit)? = null,
    showHeader: Boolean = true
) {
    val ext = LocalCadenceTheme.current
    if (showHeader) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = horizontalPadding, end = horizontalPadding, top = 12.dp, bottom = 4.dp)
        ) {
            Text(
                text = "Free Downloadable AI Models",
                style = MaterialTheme.typography.subtitle2
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Open-source UVR MDX-Net neural models • Downloaded once, runs 100% offline",
                style = MaterialTheme.typography.caption,
                color = ext.subtleText
            )
        }
    }

    KaraokeAiModels.ALL.forEachIndexed { index, spec ->
        val isDownloaded = downloadedModels.containsKey(spec.id)
        val isSelected = selectedModelId == spec.id
        val downloadingThis = (modelDownloadStatus as? ModelDownloadStatus.Downloading)?.takeIf { it.modelId == spec.id }
        val errorForThis = (modelDownloadStatus as? ModelDownloadStatus.Error)?.takeIf { it.modelId == spec.id }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = isFeatureSupported && isDownloaded && onSelectAiModel != null) {
                    onSelectAiModel?.invoke(spec.id)
                }
                .padding(horizontal = horizontalPadding, vertical = 10.dp)
                .testTag("karaoke_model_row_${spec.id}")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (isSelected && isDownloaded) Icons.Default.Check else AppIcons.CloudDownload,
                    contentDescription = null,
                    tint = if (isSelected && isDownloaded) accentColor else ext.subtleText,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = spec.displayName,
                            style = MaterialTheme.typography.subtitle2,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (spec.recommendedForOlderDevices) {
                            Surface(
                                color = accentColor.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "FAST",
                                    style = MaterialTheme.typography.overline,
                                    color = accentColor,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        if (isDownloaded) {
                            Surface(
                                color = ext.elevatedSurface,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = if (isSelected) "ACTIVE" else "INSTALLED",
                                    style = MaterialTheme.typography.overline,
                                    color = if (isSelected) accentColor else ext.subtleText,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = spec.subtitle,
                        style = MaterialTheme.typography.caption,
                        color = ext.subtleText
                    )
                    if (downloadingThis != null) {
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = downloadingThis.progress,
                            color = accentColor,
                            backgroundColor = accentColor.copy(alpha = 0.16f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .testTag("karaoke_model_download_progress")
                        )
                        Spacer(Modifier.height(2.dp))
                        val readMb = downloadingThis.bytesRead / (1024f * 1024f)
                        val totMb = (downloadingThis.totalBytes / (1024f * 1024f)).coerceAtLeast(1f)
                        Text(
                            text = "${downloadingThis.statusLabel} ${String.format("%.1f", readMb)} / ${String.format("%.0f", totMb)} MB",
                            style = MaterialTheme.typography.caption.tabular(),
                            color = accentColor
                        )
                    } else if (errorForThis != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = errorForThis.message,
                            style = MaterialTheme.typography.caption,
                            color = MaterialTheme.colors.error
                        )
                    }
                }
                if (downloadingThis != null) {
                    if (onCancelModelDownload != null) {
                        OutlinedButton(
                            onClick = onCancelModelDownload,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("karaoke_model_cancel_btn")
                        ) {
                            SingleLineButtonLabel("Cancel", style = MaterialTheme.typography.caption)
                        }
                    }
                } else if (isDownloaded) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (!isSelected && onSelectAiModel != null) {
                            TextButton(
                                onClick = { onSelectAiModel(spec.id) },
                                enabled = isFeatureSupported,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                SingleLineButtonLabel("Use", style = MaterialTheme.typography.caption, color = accentColor)
                            }
                        }
                        if (onDeleteAiModel != null) {
                            IconButton(
                                onClick = { onDeleteAiModel(spec.id) },
                                enabled = isFeatureSupported,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("karaoke_model_delete_${spec.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete ${spec.displayName}",
                                    tint = MaterialTheme.colors.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                } else if (onDownloadAiModel != null) {
                    Button(
                        onClick = { onDownloadAiModel(spec) },
                        enabled = isFeatureSupported && modelDownloadStatus !is ModelDownloadStatus.Downloading,
                        colors = ButtonDefaults.buttonColors(
                            backgroundColor = accentColor,
                            contentColor = contrastOnColor(accentColor)
                        ),
                        elevation = ButtonDefaults.elevation(0.dp, if (ext.isLiteSpeed) 0.dp else 2.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("karaoke_model_download_${spec.id}")
                    ) {
                        SingleLineButtonLabel("Download", style = MaterialTheme.typography.caption)
                    }
                }
            }
        }
        if (index < KaraokeAiModels.ALL.lastIndex) {
            Divider(
                color = ext.dividerColor,
                thickness = 0.6.dp,
                modifier = Modifier.padding(start = horizontalPadding + 30.dp)
            )
        }
    }

    if (stemCacheBytes > 0L && onClearStemCache != null) {
        Divider(
            color = ext.dividerColor,
            thickness = 0.6.dp,
            modifier = Modifier.padding(start = horizontalPadding + 30.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = AppIcons.Storage,
                contentDescription = null,
                tint = ext.subtleText,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Cached AI instrumentals: ${String.format("%.1f MB", stemCacheBytes / (1024.0 * 1024.0))}",
                style = MaterialTheme.typography.caption.tabular(),
                color = ext.subtleText,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onClearStemCache,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.testTag("karaoke_stem_cache_clear_btn")
            ) {
                SingleLineButtonLabel("Clear Cache", style = MaterialTheme.typography.caption)
            }
        }
    }
}

@Composable
fun KaraokeControlsDialog(
    settings: AppSettingsSnapshot,
    accentColor: Color,
    hasSyncedLyrics: Boolean,
    isFetchingLyrics: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (KaraokePreset) -> Unit,
    onChangeVocalReduction: (Float) -> Unit,
    onChangePitchSemitones: (Int) -> Unit,
    onToggleAutoOpenLyrics: (Boolean) -> Unit,
    onShiftLyricsOffsetMs: ((Long) -> Unit)? = null,
    onFetchOnlineLyrics: (() -> Unit)? = null,
    downloadedModels: Map<String, DownloadedModelInfo> = emptyMap(),
    modelDownloadStatus: ModelDownloadStatus = ModelDownloadStatus.Idle,
    neuralSeparationState: NeuralSeparationState = NeuralSeparationState.Idle,
    stemCacheBytes: Long = 0L,
    currentTrackTitle: String? = null,
    isCurrentTrackAiStemReady: Boolean = false,
    isBufferingForSegment: Boolean = false,
    isUsingSpectralFallback: Boolean = false,
    isFeatureSupported: Boolean = true,
    isPartialCacheAvailable: Boolean = false,
    bufferingStatusMessage: String = "",
    onSelectAiModel: ((String) -> Unit)? = null,
    onDownloadAiModel: ((KaraokeAiModelSpec) -> Unit)? = null,
    onCancelModelDownload: (() -> Unit)? = null,
    onDeleteAiModel: ((String) -> Unit)? = null,
    onSeparateCurrentTrack: (() -> Unit)? = null,
    onCancelSeparation: (() -> Unit)? = null,
    onClearStemCache: (() -> Unit)? = null,
    onSelectUnloadedSegmentMode: ((KaraokeUnloadedSegmentMode) -> Unit)? = null,
    onExportCurrentInstrumental: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            color = MaterialTheme.colors.background,
            elevation = 0.dp,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("karaoke_controls_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                CadenceAdaptiveTopBar(
                    elevation = 0.dp,
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("karaoke_dialog_close")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close Smart Karaoke")
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = "Smart Karaoke",
                                style = MaterialTheme.typography.h6,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (settings.karaokeEnabled) {
                                    "Neural AI • ${KaraokeAudioProcessor.formatSemitonesLabel(settings.karaokePitchSemitones)}"
                                } else {
                                    "Offline Neural MDX-Net AI vocal isolator"
                                },
                                style = MaterialTheme.typography.caption,
                                color = ext.subtleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                )
                Divider(color = ext.dividerColor, thickness = 0.6.dp)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    SmartKaraokeControlsBody(
                        settings = settings,
                        accentColor = accentColor,
                        horizontalPadding = hPad,
                        hasSyncedLyrics = hasSyncedLyrics,
                        isFetchingLyrics = isFetchingLyrics,
                        onToggleEnabled = onToggleEnabled,
                        onSelectPreset = onSelectPreset,
                        onChangeVocalReduction = onChangeVocalReduction,
                        onChangePitchSemitones = onChangePitchSemitones,
                        onToggleAutoOpenLyrics = onToggleAutoOpenLyrics,
                        onShiftLyricsOffsetMs = onShiftLyricsOffsetMs,
                        onFetchOnlineLyrics = onFetchOnlineLyrics,
                        downloadedModels = downloadedModels,
                        modelDownloadStatus = modelDownloadStatus,
                        neuralSeparationState = neuralSeparationState,
                        stemCacheBytes = stemCacheBytes,
                        currentTrackTitle = currentTrackTitle,
                        isCurrentTrackAiStemReady = isCurrentTrackAiStemReady,
                        isBufferingForSegment = isBufferingForSegment,
                        isUsingSpectralFallback = isUsingSpectralFallback,
                        isFeatureSupported = isFeatureSupported,
                        isPartialCacheAvailable = isPartialCacheAvailable,
                        bufferingStatusMessage = bufferingStatusMessage,
                        onSelectAiModel = onSelectAiModel,
                        onDownloadAiModel = onDownloadAiModel,
                        onCancelModelDownload = onCancelModelDownload,
                        onDeleteAiModel = onDeleteAiModel,
                        onSeparateCurrentTrack = onSeparateCurrentTrack,
                        onCancelSeparation = onCancelSeparation,
                        onClearStemCache = onClearStemCache,
                        onSelectUnloadedSegmentMode = onSelectUnloadedSegmentMode,
                        onExportCurrentInstrumental = onExportCurrentInstrumental
                    )
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }
            }
        }
    }
}
