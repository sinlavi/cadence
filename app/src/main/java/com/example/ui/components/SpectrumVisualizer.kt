package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.player.AudioSpectrumSnapshot
import com.example.ui.icons.AppIcons
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.MainViewModel
import kotlin.math.max

enum class SpectrumDisplayMode(val label: String) {
    BARS("Bars"),
    WAVE("Wave")
}

@Composable
fun LiveAudioSpectrumCard(
    viewModel: MainViewModel,
    isPlaying: Boolean,
    horizontalPadding: Dp,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val snapshot by viewModel.audioSpectrum.collectAsStateWithLifecycle()
    var displayMode by remember { mutableStateOf(SpectrumDisplayMode.BARS) }

    DisposableEffect(viewModel) {
        viewModel.registerSpectrumObserver()
        onDispose { viewModel.unregisterSpectrumObserver() }
    }

    val primaryColor = MaterialTheme.colors.primary
    val secondaryColor = MaterialTheme.colors.secondary
    val trackBgColor = ext.tonalSurface

    Surface(
        color = MaterialTheme.colors.surface,
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_spectrum_visualizer")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding, vertical = CadenceSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = AppIcons.GraphicEq,
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "LIVE SPECTRUM • 55Hz–14kHz",
                    style = MaterialTheme.typography.overline,
                    color = primaryColor,
                    modifier = Modifier.weight(1f)
                )
                SpectrumModePill(
                    label = SpectrumDisplayMode.BARS.label,
                    selected = displayMode == SpectrumDisplayMode.BARS,
                    onClick = { displayMode = SpectrumDisplayMode.BARS },
                    modifier = Modifier.testTag("spectrum_mode_bars_chip")
                )
                Spacer(Modifier.width(4.dp))
                SpectrumModePill(
                    label = SpectrumDisplayMode.WAVE.label,
                    selected = displayMode == SpectrumDisplayMode.WAVE,
                    onClick = { displayMode = SpectrumDisplayMode.WAVE },
                    modifier = Modifier.testTag("spectrum_mode_wave_chip")
                )
            }

            SpectrumCanvas(
                snapshot = snapshot,
                isPlaying = isPlaying,
                displayMode = displayMode,
                primaryColor = primaryColor,
                secondaryColor = secondaryColor,
                trackBgColor = trackBgColor,
                isLiteSpeed = ext.isLiteSpeed,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .clip(RoundedCornerShape(CadenceRadius.sm))
                    .background(trackBgColor.copy(alpha = 0.55f))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )

            // Compact stereo L/R level meters
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StereoLevelMeter(
                    channel = "L",
                    level = if (isPlaying) snapshot.leftLevel else 0f,
                    primaryColor = primaryColor,
                    trackBgColor = trackBgColor,
                    modifier = Modifier.weight(1f)
                )
                StereoLevelMeter(
                    channel = "R",
                    level = if (isPlaying) snapshot.rightLevel else 0f,
                    primaryColor = secondaryColor,
                    trackBgColor = trackBgColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun CompactLiveSpectrumStrip(
    viewModel: MainViewModel,
    isPlaying: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val snapshot by viewModel.audioSpectrum.collectAsStateWithLifecycle()

    DisposableEffect(viewModel) {
        viewModel.registerSpectrumObserver()
        onDispose { viewModel.unregisterSpectrumObserver() }
    }

    Surface(
        color = ext.tonalSurface.copy(alpha = 0.6f),
        shape = RoundedCornerShape(CadenceRadius.sm),
        border = BorderStroke(0.5.dp, ext.subtleBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("np_live_spectrum_strip")
    ) {
        SpectrumCanvas(
            snapshot = snapshot,
            isPlaying = isPlaying,
            displayMode = SpectrumDisplayMode.BARS,
            primaryColor = accentColor,
            secondaryColor = MaterialTheme.colors.secondary,
            trackBgColor = ext.dividerColor,
            isLiteSpeed = ext.isLiteSpeed,
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .padding(horizontal = 8.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun SpectrumModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (selected) ext.primaryContainer else ext.tonalSurface,
        border = BorderStroke(0.6.dp, if (selected) MaterialTheme.colors.primary else ext.subtleBorder),
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.overline,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) ext.onPrimaryContainer else ext.subtleText,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun StereoLevelMeter(
    channel: String,
    level: Float,
    primaryColor: Color,
    trackBgColor: Color,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val clamped = level.coerceIn(0f, 1f)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = channel,
            fontFamily = JetBrainsMonoFamily,
            style = MaterialTheme.typography.overline.tabular(),
            color = ext.subtleText
        )
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
        ) {
            drawRect(color = trackBgColor)
            val fillW = size.width * clamped
            if (fillW > 0f) {
                drawRoundRect(
                    color = primaryColor,
                    topLeft = Offset.Zero,
                    size = Size(fillW, size.height),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
            }
        }
        Text(
            text = "${(clamped * 100).toInt()}%",
            fontFamily = JetBrainsMonoFamily,
            style = MaterialTheme.typography.overline.tabular(),
            color = ext.subtleText
        )
    }
}

@Composable
private fun SpectrumCanvas(
    snapshot: AudioSpectrumSnapshot,
    isPlaying: Boolean,
    displayMode: SpectrumDisplayMode,
    primaryColor: Color,
    secondaryColor: Color,
    trackBgColor: Color,
    isLiteSpeed: Boolean,
    modifier: Modifier = Modifier
) {
    val bands = snapshot.bands
    val bandCount = bands.size.coerceAtLeast(1)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        if (displayMode == SpectrumDisplayMode.BARS) {
            val gap = (w * 0.012f).coerceIn(2f, 5f)
            val barWidth = ((w - gap * (bandCount - 1)) / bandCount).coerceAtLeast(2f)
            val corner = CornerRadius(minOf(barWidth * 0.45f, 6f))
            val brush = if (isLiteSpeed) {
                null
            } else {
                Brush.verticalGradient(listOf(secondaryColor, primaryColor))
            }

            for (i in 0 until bandCount) {
                val mag = if (isPlaying) bands[i].coerceIn(0f, 1f) else 0f
                val minIdleH = max(3f, h * 0.07f)
                val barH = max(minIdleH, h * mag)
                val x = i * (barWidth + gap)
                val y = h - barH
                drawRoundRect(
                    color = trackBgColor.copy(alpha = 0.25f),
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, h),
                    cornerRadius = corner
                )
                if (brush != null) {
                    drawRoundRect(
                        brush = brush,
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barH),
                        cornerRadius = corner
                    )
                } else {
                    drawRoundRect(
                        color = primaryColor.copy(alpha = if (isPlaying) 0.9f else 0.35f),
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barH),
                        cornerRadius = corner
                    )
                }
            }
        } else {
            val stepX = if (bandCount > 1) w / (bandCount - 1).toFloat() else w
            val wavePath = Path()
            val fillPath = Path()
            val baselineY = h * 0.92f
            fillPath.moveTo(0f, baselineY)

            for (i in 0 until bandCount) {
                val mag = if (isPlaying) bands[i].coerceIn(0f, 1f) else 0.03f
                val x = i * stepX
                val y = (baselineY - mag * (h * 0.84f)).coerceIn(2f, baselineY)
                if (i == 0) {
                    wavePath.moveTo(x, y)
                    fillPath.lineTo(x, y)
                } else {
                    val prevMag = if (isPlaying) bands[i - 1].coerceIn(0f, 1f) else 0.03f
                    val prevX = (i - 1) * stepX
                    val prevY = (baselineY - prevMag * (h * 0.84f)).coerceIn(2f, baselineY)
                    val midX = (prevX + x) * 0.5f
                    wavePath.cubicTo(midX, prevY, midX, y, x, y)
                    fillPath.cubicTo(midX, prevY, midX, y, x, y)
                }
            }
            fillPath.lineTo(w, baselineY)
            fillPath.close()

            drawPath(
                path = fillPath,
                color = primaryColor.copy(alpha = if (isPlaying) 0.22f else 0.08f)
            )
            drawPath(
                path = wavePath,
                color = if (isPlaying) primaryColor else primaryColor.copy(alpha = 0.45f),
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}
