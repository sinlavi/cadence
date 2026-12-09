package com.example.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

data class AudioSpectrumSnapshot(
    val bands: List<Float> = DEFAULT_ZERO_BANDS,
    val leftLevel: Float = 0f,
    val rightLevel: Float = 0f,
    val peakHold: Float = 0f,
    val isActive: Boolean = false
) {
    companion object {
        const val BAND_COUNT = 20
        val DEFAULT_ZERO_BANDS: List<Float> = List(BAND_COUNT) { 0f }
    }
}

class AudioSpectrumController {
    private val _state = MutableStateFlow(AudioSpectrumSnapshot())
    val state: StateFlow<AudioSpectrumSnapshot> = _state.asStateFlow()

    private val observerCount = AtomicInteger(0)

    @Volatile
    private var lastEmitNs: Long = 0L

    fun registerObserver() {
        observerCount.incrementAndGet()
    }

    fun unregisterObserver() {
        val next = observerCount.decrementAndGet()
        if (next <= 0) {
            observerCount.set(0)
            reset()
        }
    }

    fun shouldAnalyze(): Boolean = observerCount.get() > 0

    internal fun canEmitFrameNow(nowNs: Long, minIntervalNs: Long = 34_000_000L): Boolean {
        return (nowNs - lastEmitNs) >= minIntervalNs
    }

    internal fun publish(
        bands: FloatArray,
        leftLevel: Float,
        rightLevel: Float,
        peakHold: Float,
        nowNs: Long
    ) {
        lastEmitNs = nowNs
        _state.value = AudioSpectrumSnapshot(
            bands = bands.toList(),
            leftLevel = leftLevel.coerceIn(0f, 1f),
            rightLevel = rightLevel.coerceIn(0f, 1f),
            peakHold = peakHold.coerceIn(0f, 1f),
            isActive = true
        )
    }

    fun reset() {
        if (_state.value.isActive || _state.value.peakHold > 0f) {
            _state.value = AudioSpectrumSnapshot()
        }
    }
}

/**
 * Pure-Kotlin passthrough AudioProcessor that captures post-DSP PCM into [AudioSpectrumController]
 * without requiring RECORD_AUDIO permission and with zero per-buffer allocations when unmounted.
 */
@OptIn(UnstableApi::class)
class RealtimeSpectrumAudioProcessor(
    private val controller: AudioSpectrumController
) : BaseAudioProcessor() {

    private val sampleWindow = FloatArray(WINDOW_SIZE)
    private val rawBands = FloatArray(AudioSpectrumSnapshot.BAND_COUNT)
    private val smoothedBands = FloatArray(AudioSpectrumSnapshot.BAND_COUNT)
    private var smoothedLeft = 0f
    private var smoothedRight = 0f
    private var peakHold = 0f

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        val channels = inputAudioFormat.channelCount
        if (channels !in 1..2 || inputAudioFormat.sampleRate <= 0) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT, C.ENCODING_PCM_FLOAT -> inputAudioFormat
            else -> AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun onFlush() {
        smoothedBands.fill(0f)
        smoothedLeft = 0f
        smoothedRight = 0f
        peakHold = 0f
        controller.reset()
    }

    override fun onReset() {
        smoothedBands.fill(0f)
        smoothedLeft = 0f
        smoothedRight = 0f
        peakHold = 0f
        controller.reset()
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val out = replaceOutputBuffer(remaining)
        val nowNs = System.nanoTime()
        if (controller.shouldAnalyze() && controller.canEmitFrameNow(nowNs)) {
            analyzeBuffer(inputBuffer, nowNs)
        }
        out.put(inputBuffer)
        out.flip()
    }

    private fun analyzeBuffer(inputBuffer: ByteBuffer, nowNs: Long) {
        val channels = inputAudioFormat.channelCount.coerceIn(1, 2)
        val encoding = inputAudioFormat.encoding
        val bytesPerSample = if (encoding == C.ENCODING_PCM_FLOAT) 4 else 2
        val frameBytes = bytesPerSample * channels
        val totalFrames = inputBuffer.remaining() / frameBytes
        if (totalFrames < 16) return

        val basePos = inputBuffer.position()
        val stride = max(1, totalFrames / WINDOW_SIZE)
        var captured = 0
        var leftSumSq = 0.0
        var rightSumSq = 0.0
        var frameIdx = 0

        while (frameIdx < totalFrames && captured < WINDOW_SIZE) {
            val offset = basePos + frameIdx * frameBytes
            val left: Float
            val right: Float
            if (encoding == C.ENCODING_PCM_FLOAT) {
                left = inputBuffer.getFloat(offset).coerceIn(-1f, 1f)
                right = if (channels == 2) inputBuffer.getFloat(offset + 4).coerceIn(-1f, 1f) else left
            } else {
                left = inputBuffer.getShort(offset).toFloat() / 32768f
                right = if (channels == 2) inputBuffer.getShort(offset + 2).toFloat() / 32768f else left
            }
            val mono = 0.5f * (left + right)
            sampleWindow[captured++] = mono
            leftSumSq += (left * left).toDouble()
            rightSumSq += (right * right).toDouble()
            frameIdx += stride
        }

        if (captured < 16) return

        val effectiveRate = (inputAudioFormat.sampleRate / stride).coerceAtLeast(2000)
        computeSpectrumFromSamples(
            samples = sampleWindow,
            sampleCount = captured,
            sampleRate = effectiveRate,
            bandCount = AudioSpectrumSnapshot.BAND_COUNT,
            outBands = rawBands
        )

        val rmsL = sqrt((leftSumSq / captured).toFloat()).let { min(1f, it * 1.85f) }
        val rmsR = sqrt((rightSumSq / captured).toFloat()).let { min(1f, it * 1.85f) }
        smoothedLeft = smoothValue(smoothedLeft, rmsL, attack = 0.65f, decay = 0.78f)
        smoothedRight = smoothValue(smoothedRight, rmsR, attack = 0.65f, decay = 0.78f)

        var framePeak = max(smoothedLeft, smoothedRight)
        for (i in rawBands.indices) {
            val target = rawBands[i]
            val next = smoothValue(smoothedBands[i], target, attack = 0.62f, decay = 0.72f)
            smoothedBands[i] = next
            if (next > framePeak) framePeak = next
        }
        peakHold = if (framePeak >= peakHold) framePeak else (peakHold * 0.94f).coerceAtLeast(framePeak)

        controller.publish(
            bands = smoothedBands,
            leftLevel = smoothedLeft,
            rightLevel = smoothedRight,
            peakHold = peakHold,
            nowNs = nowNs
        )
    }

    private fun smoothValue(prev: Float, target: Float, attack: Float, decay: Float): Float {
        val next = if (target >= prev) {
            prev + (target - prev) * attack
        } else {
            prev * decay + target * (1f - decay)
        }
        return if (next.isFinite()) next.coerceIn(0f, 1f) else 0f
    }

    companion object {
        private const val WINDOW_SIZE = 256

        /**
         * Pure-Kotlin log-spaced Goertzel magnitude analyzer for [samples].
         * Writes normalized `[0f, 1f]` band magnitudes into [outBands].
         */
        fun computeSpectrumFromSamples(
            samples: FloatArray,
            sampleCount: Int = samples.size,
            sampleRate: Int = 44100,
            bandCount: Int = AudioSpectrumSnapshot.BAND_COUNT,
            outBands: FloatArray = FloatArray(bandCount)
        ): FloatArray {
            val count = min(sampleCount, samples.size)
            val bands = min(bandCount, outBands.size)
            if (count <= 0 || sampleRate <= 0 || bands <= 0) {
                outBands.fill(0f)
                return outBands
            }

            val minFreq = 55.0
            val maxFreq = min(14000.0, sampleRate * 0.44).coerceAtLeast(minFreq + 100.0)
            val logRatio = ln(maxFreq / minFreq)
            val invN = 1.0 / count.toDouble()

            for (b in 0 until bands) {
                val frac = if (bands == 1) 0.5 else b.toDouble() / (bands - 1).toDouble()
                val freq = minFreq * kotlin.math.exp(logRatio * frac)
                val omega = 2.0 * PI * freq / sampleRate.toDouble()
                val coeff = 2.0 * cos(omega)

                var q0: Double
                var q1 = 0.0
                var q2 = 0.0
                for (i in 0 until count) {
                    // Hann window suppresses spectral leakage across adjacent bands
                    val hann = 0.5 * (1.0 - cos(2.0 * PI * i / (count - 1).coerceAtLeast(1)))
                    val x = samples[i].toDouble() * hann
                    q0 = coeff * q1 - q2 + x
                    q2 = q1
                    q1 = q0
                }
                val power = max(0.0, q1 * q1 + q2 * q2 - q1 * q2 * coeff)
                val mag = sqrt(power) * (2.0 * invN)
                // Slight high-frequency perceptual tilt so treble doesn't look dead on pop/rock masters
                val tilt = 1.0 + frac * 1.35
                val compressed = ((mag * tilt) * 4.2).pow(0.58)
                outBands[b] = if (compressed.isFinite()) compressed.toFloat().coerceIn(0f, 1f) else 0f
            }
            return outBands
        }
    }
}
