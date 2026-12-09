package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.player.SpectrumFftAnalyzer
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs

/**
 * Full-width symmetrical audio spectrum visualizer designed to sit centered vertically
 * on the full-page player's Play/Pause button axis.
 *
 * Reads smoothed FFT bands inside the Compose draw phase so 60fps animation causes
 * zero recompositions, and pauses its frame clock automatically once decayed to rest.
 */
@Composable
fun FullWidthAudioVisualizer(
    spectrumBandsFlow: StateFlow<FloatArray>,
    isPlaying: Boolean,
    accentColor: Color,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 112.dp,
    liteMode: Boolean = false
) {
    val bandCount = SpectrumFftAnalyzer.BAND_COUNT
    val displayedBands = remember(bandCount) { FloatArray(bandCount) }
    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isPlaying, reducedMotion, liteMode, spectrumBandsFlow) {
        if (reducedMotion) {
            displayedBands.fill(0f)
            frameTick++
            return@LaunchedEffect
        }

        var lastNanos = 0L
        var accumulatedDt = 0f
        while (true) {
            val frameNanos = withFrameNanos { it }
            val rawDt = if (lastNanos == 0L) 0.016f else ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
            lastNanos = frameNanos
            accumulatedDt += rawDt
            if (liteMode && isPlaying && accumulatedDt < 0.026f) {
                continue
            }
            val dtSec = accumulatedDt.coerceIn(0.004f, 0.08f)
            accumulatedDt = 0f

            val target = if (isPlaying) spectrumBandsFlow.value else null
            val attackRate = (1f - kotlin.math.exp(-28f * dtSec)).coerceIn(0.18f, 0.94f)
            val releaseRate = (1f - kotlin.math.exp(-10f * dtSec)).coerceIn(0.06f, 0.68f)

            var maxEnergy = 0f
            for (i in 0 until bandCount) {
                val desired = if (target != null && i < target.size) target[i] else 0f
                val prev = displayedBands[i]
                val rate = if (desired >= prev) attackRate else releaseRate
                val next = prev + (desired - prev) * rate
                displayedBands[i] = if (next < 0.002f && desired == 0f) 0f else next
                if (displayedBands[i] > maxEnergy) maxEnergy = displayedBands[i]
            }

            frameTick++

            // Stop scheduling frame callbacks once paused and fully settled at baseline
            if (!isPlaying && maxEnergy <= 0.001f) {
                break
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .testTag("np_full_width_visualizer")
    ) {
        // Subscribe purely in DrawScope so animations skip composition & layout phases
        @Suppress("UNUSED_EXPRESSION")
        frameTick

        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val centerY = h * 0.5f

        val visualBarCount = 80
        val slotW = w / visualBarCount.toFloat()
        val barW = (slotW * 0.60f).coerceIn(1.6.dp.toPx(), 3.2.dp.toPx())
        val cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
        val minHalfH = 2.dp.toPx()
        val maxHalfH = (h * 0.49f).coerceAtLeast(minHalfH)

        for (i in 0 until visualBarCount) {
            val bandPos = if (visualBarCount > 1 && bandCount > 1) {
                i.toFloat() * (bandCount - 1).toFloat() / (visualBarCount - 1).toFloat()
            } else {
                0f
            }
            val lowIdx = bandPos.toInt().coerceIn(0, bandCount - 1)
            val highIdx = (lowIdx + 1).coerceIn(0, bandCount - 1)
            val frac = bandPos - lowIdx.toFloat()
            val interpolated = displayedBands[lowIdx] * (1f - frac) + displayedBands[highIdx] * frac

            val rawLevel = interpolated.coerceIn(0f, 1f)
            val visualLevel = (kotlin.math.sqrt(rawLevel) * 0.38f + rawLevel * 0.62f).coerceIn(0f, 1f)
            val normX = (i + 0.5f) / visualBarCount.toFloat()
            val edgeDist = abs(normX - 0.5f) * 2f
            val edgeAttenuation = (1f - (edgeDist * edgeDist * 0.16f)).coerceIn(0.80f, 1f)

            val halfBarH = minHalfH + (maxHalfH - minHalfH) * visualLevel * edgeAttenuation
            val barAlpha = if (rawLevel > 0.004f) {
                (0.28f + 0.58f * visualLevel) * edgeAttenuation
            } else {
                0.14f * edgeAttenuation
            }

            val barLeft = i * slotW + (slotW - barW) * 0.5f
            val barTop = centerY - halfBarH
            val barHeight = halfBarH * 2f

            drawRoundRect(
                color = accentColor.copy(alpha = barAlpha),
                topLeft = Offset(barLeft, barTop),
                size = Size(barW, barHeight),
                cornerRadius = cornerRadius
            )
        }
    }
}
