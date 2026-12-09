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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin fixed-size radix-2 FFT analyzer that converts mono PCM frames into
 * perceptually balanced logarithmic frequency bands in [0f, 1f].
 */
class SpectrumFftAnalyzer(
    val bandCount: Int = BAND_COUNT,
    val fftSize: Int = FFT_SIZE,
    val hopSize: Int = HOP_SIZE
) {
    init {
        require(fftSize > 0 && (fftSize and (fftSize - 1)) == 0) {
            "fftSize must be a positive power of two"
        }
        require(bandCount > 0) { "bandCount must be positive" }
        require(hopSize > 0) { "hopSize must be positive" }
    }

    private val hannWindow = FloatArray(fftSize) { i ->
        (0.5f * (1f - cos((2.0 * PI * i) / (fftSize - 1)))).toFloat()
    }
    private val bitReverse = IntArray(fftSize).also { table ->
        val bits = Integer.numberOfTrailingZeros(fftSize)
        for (i in 0 until fftSize) {
            table[i] = Integer.reverse(i) ushr (32 - bits)
        }
    }
    private val cosTable = FloatArray(fftSize / 2) { i ->
        cos(-2.0 * PI * i / fftSize).toFloat()
    }
    private val sinTable = FloatArray(fftSize / 2) { i ->
        sin(-2.0 * PI * i / fftSize).toFloat()
    }

    private val ring = FloatArray(fftSize)
    private var ringCursor = 0
    private var samplesFilled = 0
    private var samplesSinceHop = 0

    private val real = FloatArray(fftSize)
    private val imag = FloatArray(fftSize)
    private val magnitudes = FloatArray(fftSize / 2)
    private val smoothedBands = FloatArray(bandCount)

    private var configuredSampleRateHz = 44100
    private var bandStartBin = IntArray(bandCount)
    private var bandEndBin = IntArray(bandCount)
    private var bandTiltGain = FloatArray(bandCount)

    init {
        rebuildBandMapping(44100)
    }

    fun configureSampleRate(sampleRateHz: Int) {
        val safeRate = sampleRateHz.coerceIn(8000, 384000)
        if (safeRate != configuredSampleRateHz) {
            configuredSampleRateHz = safeRate
            rebuildBandMapping(safeRate)
        }
    }

    private fun rebuildBandMapping(sampleRateHz: Int) {
        val maxBin = (fftSize / 2) - 1
        val minFreq = 42.0
        val maxFreq = min(sampleRateHz * 0.44, 16500.0).coerceAtLeast(minFreq * 4.0)
        val hzPerBin = sampleRateHz.toDouble() / fftSize.toDouble()
        val ratio = maxFreq / minFreq

        for (b in 0 until bandCount) {
            val f0 = minFreq * ratio.pow(b.toDouble() / bandCount.toDouble())
            val f1 = minFreq * ratio.pow((b + 1).toDouble() / bandCount.toDouble())
            val start = (f0 / hzPerBin).roundToInt().coerceIn(1, maxBin)
            val end = (f1 / hzPerBin).roundToInt().coerceIn(start, maxBin)
            bandStartBin[b] = start
            bandEndBin[b] = end

            // Slight upward tilt across higher octaves because musical energy decays ~6 dB/oct
            val t = b.toFloat() / (bandCount - 1).coerceAtLeast(1).toFloat()
            bandTiltGain[b] = 0.85f + 0.55f * t
        }
    }

    /**
     * Pushes a single mono sample normalized roughly in [-1f, 1f].
     * Returns a newly copied band array whenever a new hop frame completes, or null otherwise.
     */
    fun pushSample(sample: Float): FloatArray? {
        ring[ringCursor] = sample.coerceIn(-1.5f, 1.5f)
        ringCursor = (ringCursor + 1) and (fftSize - 1)
        if (samplesFilled < fftSize) samplesFilled++
        samplesSinceHop++
        if (samplesSinceHop < hopSize || samplesFilled < fftSize / 2) {
            return null
        }
        samplesSinceHop = 0
        computeFftBands()
        return smoothedBands.copyOf()
    }

    fun pushSamples(samples: FloatArray, offset: Int = 0, length: Int = samples.size): FloatArray? {
        var latest: FloatArray? = null
        val end = (offset + length).coerceAtMost(samples.size)
        for (i in offset until end) {
            val res = pushSample(samples[i])
            if (res != null) latest = res
        }
        return latest
    }

    fun currentBands(): FloatArray = smoothedBands.copyOf()

    fun reset() {
        ring.fill(0f)
        real.fill(0f)
        imag.fill(0f)
        magnitudes.fill(0f)
        smoothedBands.fill(0f)
        ringCursor = 0
        samplesFilled = 0
        samplesSinceHop = 0
    }

    private fun computeFftBands() {
        // Copy ring into bit-reversed order with Hann window applied
        for (i in 0 until fftSize) {
            val sampleIdx = (ringCursor + i) and (fftSize - 1)
            val windowed = ring[sampleIdx] * hannWindow[i]
            val rev = bitReverse[i]
            real[rev] = windowed
            imag[rev] = 0f
        }

        // Iterative in-place radix-2 Cooley-Tukey FFT
        var halfSize = 1
        while (halfSize < fftSize) {
            val step = halfSize shl 1
            val tableStep = fftSize / step
            var i = 0
            while (i < fftSize) {
                var k = 0
                var tableIdx = 0
                while (k < halfSize) {
                    val wr = cosTable[tableIdx]
                    val wi = sinTable[tableIdx]
                    val oddIdx = i + k + halfSize
                    val evenIdx = i + k
                    val tr = wr * real[oddIdx] - wi * imag[oddIdx]
                    val ti = wr * imag[oddIdx] + wi * real[oddIdx]
                    real[oddIdx] = real[evenIdx] - tr
                    imag[oddIdx] = imag[evenIdx] - ti
                    real[evenIdx] += tr
                    imag[evenIdx] += ti
                    k++
                    tableIdx += tableStep
                }
                i += step
            }
            halfSize = step
        }

        // Convert complex bins to normalized magnitude
        val invNorm = 2.0f / fftSize.toFloat()
        val half = fftSize / 2
        for (bin in 1 until half) {
            val re = real[bin]
            val im = imag[bin]
            magnitudes[bin] = sqrt(re * re + im * im) * invNorm
        }

        // Map bins into logarithmic frequency bands with dB normalization + smooth attack/decay
        val minDb = -60f
        val maxDb = -10f
        val dbSpan = maxDb - minDb
        for (b in 0 until bandCount) {
            val start = bandStartBin[b]
            val end = bandEndBin[b]
            var peak = 0f
            var energySum = 0f
            var count = 0
            for (bin in start..end) {
                val m = magnitudes[bin]
                if (m > peak) peak = m
                energySum += m * m
                count++
            }
            val rms = if (count > 0) sqrt(energySum / count.toFloat()) else 0f
            val combinedMag = ((peak * 0.72f + rms * 0.28f) * bandTiltGain[b]).coerceAtLeast(1e-6f)
            val db = 20f * log10(combinedMag)
            val linear = ((db - minDb) / dbSpan).coerceIn(0f, 1f)
            val shaped = linear.pow(0.68f)

            val prev = smoothedBands[b]
            smoothedBands[b] = if (shaped >= prev) {
                prev + (shaped - prev) * 0.78f
            } else {
                prev + (shaped - prev) * 0.34f
            }
        }
    }

    companion object {
        const val BAND_COUNT = 64
        const val FFT_SIZE = 1024
        const val HOP_SIZE = 768
    }
}

/**
 * Bit-exact pass-through Media3 [AudioProcessor] that extracts real-time PCM
 * spectrum energy for the full-page player visualizer without microphone permissions.
 */
@OptIn(UnstableApi::class)
class RealtimeSpectrumAudioProcessor(
    private val isCaptureActive: () -> Boolean = { true }
) : BaseAudioProcessor() {

    private val analyzerLock = Any()
    private val analyzer = SpectrumFftAnalyzer()

    private val _spectrumBands = MutableStateFlow(FloatArray(SpectrumFftAnalyzer.BAND_COUNT))
    val spectrumBands: StateFlow<FloatArray> = _spectrumBands.asStateFlow()

    @Volatile
    private var hasNonZeroEmission = false

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.channelCount < 1) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT, C.ENCODING_PCM_FLOAT -> {
                synchronized(analyzerLock) {
                    analyzer.configureSampleRate(inputAudioFormat.sampleRate)
                }
                inputAudioFormat
            }
            else -> AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        if (isCaptureActive()) {
            val tap = inputBuffer.asReadOnlyBuffer().order(inputBuffer.order())
            analyzeBuffer(tap, inputAudioFormat.encoding, inputAudioFormat.channelCount)
        } else if (hasNonZeroEmission) {
            clearSpectrum()
        }

        val out = replaceOutputBuffer(remaining)
        out.put(inputBuffer)
        out.flip()
    }

    override fun onFlush() {
        clearSpectrum()
    }

    override fun onReset() {
        clearSpectrum()
    }

    fun clearSpectrum() {
        synchronized(analyzerLock) {
            analyzer.reset()
        }
        if (hasNonZeroEmission) {
            hasNonZeroEmission = false
            _spectrumBands.value = FloatArray(SpectrumFftAnalyzer.BAND_COUNT)
        }
    }

    private fun analyzeBuffer(buffer: ByteBuffer, encoding: Int, channelCount: Int) {
        val channels = channelCount.coerceAtLeast(1)
        var latestBands: FloatArray? = null

        synchronized(analyzerLock) {
            when (encoding) {
                C.ENCODING_PCM_16BIT -> {
                    val frameBytes = channels * 2
                    val invShortMax = 1f / 32768f
                    while (buffer.remaining() >= frameBytes) {
                        var sum = 0f
                        for (c in 0 until channels) {
                            sum += buffer.short.toFloat() * invShortMax
                        }
                        val sampleResult = analyzer.pushSample(sum / channels.toFloat())
                        if (sampleResult != null) latestBands = sampleResult
                    }
                }
                C.ENCODING_PCM_FLOAT -> {
                    val frameBytes = channels * 4
                    while (buffer.remaining() >= frameBytes) {
                        var sum = 0f
                        for (c in 0 until channels) {
                            sum += buffer.float.coerceIn(-1.5f, 1.5f)
                        }
                        val sampleResult = analyzer.pushSample(sum / channels.toFloat())
                        if (sampleResult != null) latestBands = sampleResult
                    }
                }
            }
        }

        val updated = latestBands
        if (updated != null) {
            var anyActive = false
            for (v in updated) {
                if (v > 0.004f) {
                    anyActive = true
                    break
                }
            }
            if (anyActive) {
                hasNonZeroEmission = true
                _spectrumBands.value = updated
            } else if (hasNonZeroEmission) {
                hasNonZeroEmission = false
                _spectrumBands.value = FloatArray(SpectrumFftAnalyzer.BAND_COUNT)
            }
        }
    }
}
