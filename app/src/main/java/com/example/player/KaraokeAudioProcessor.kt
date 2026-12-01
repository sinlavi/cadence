package com.example.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.core.model.KaraokeUnloadedSegmentMode
import com.example.core.model.KaraokeVocalMethod
import com.example.data.preferences.AppSettingsSnapshot
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Neural AI Vocal Remover audio processor with user-selectable unready-segment fallback.
 *
 * - Streams separated pure-instrumental stems from [LiveNeuralStemSession] synchronized to exact
 *   playback timestamps, blending 0%..100% vocal removal in real time.
 * - When a seek position or segment has not yet been separated by the AI model:
 *   - [KaraokeUnloadedSegmentMode.SPECTRAL_FALLBACK]: seamlessly runs the real-time Mid/Side
 *     [SpectralWienerEngine] STFT filter (with bass lock & temporal smoothing) and crossfades
 *     smoothly into the AI stem as soon as the chunk completes.
 *   - [KaraokeUnloadedSegmentMode.WAIT_LOADING]: cleanly outputs silence (zero vocal leakage) and
 *     notifies [onUnreadyFrameEncountered] so [CadenceMediaService] enters a loading state until
 *     the target AI chunk is ready.
 */
@OptIn(UnstableApi::class)
class KaraokeAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var enabled: Boolean = false
        private set

    @Volatile
    var vocalReduction: Float = 0.92f
        private set

    @Volatile
    var preserveBass: Boolean = true
        private set

    @Volatile
    var vocalMethod: KaraokeVocalMethod = KaraokeVocalMethod.AI_MODEL
        private set

    @Volatile
    var unloadedBehavior: KaraokeUnloadedSegmentMode = KaraokeUnloadedSegmentMode.SPECTRAL_FALLBACK
        private set

    @Volatile
    private var waitingForAiStem: Boolean = false

    @Volatile
    private var attachedSession: LiveNeuralStemSession? = null
    private var readerSession: LiveNeuralStemSession? = null
    private var reader: SessionPcmReader? = null
    private val sessionLock = Any()

    // Exact sample-position tracking fed from ForwardingAudioSink + MediaCodecAudioRenderer
    @Volatile
    private var currentSamplePosition: Long = 0L

    @Volatile
    private var nextExpectedMediaPtsUs: Long = C.TIME_UNSET

    @Volatile
    private var configuredSampleRate: Int = 44_100

    private var aiFadeAlpha: Float = 0f
    private var lastAiL: Float = 0f
    private var lastAiR: Float = 0f

    @Volatile
    private var onUnreadyFrameEncountered: ((Long) -> Unit)? = null

    @Volatile
    private var lastUnreadyNotifyNs: Long = 0L

    // Real-time Spectral Wiener STFT fallback engine (audio thread only)
    private val spectralEngine = SpectralWienerEngine()
    private val spectralOut2 = FloatArray(2)

    // Reusable temp arrays for SessionPcmReader (audio thread only)
    private val aiSample4 = FloatArray(4)
    private val aiTmpNext4 = FloatArray(4)

    fun setOnUnreadyFrameEncountered(listener: ((Long) -> Unit)?) {
        onUnreadyFrameEncountered = listener
    }

    fun setWaitingForAiStem(waiting: Boolean) {
        waitingForAiStem = waiting
    }

    fun setConfig(
        karaokeEnabled: Boolean,
        reduction: Float = 0.92f,
        bassLock: Boolean = true
    ) {
        setConfig(
            karaokeEnabled = karaokeEnabled,
            reduction = reduction,
            bassLock = bassLock,
            method = KaraokeVocalMethod.AI_MODEL,
            unloadedMode = unloadedBehavior
        )
    }

    fun setConfig(
        karaokeEnabled: Boolean,
        reduction: Float,
        bassLock: Boolean,
        @Suppress("UNUSED_PARAMETER") method: KaraokeVocalMethod,
        unloadedMode: KaraokeUnloadedSegmentMode = unloadedBehavior
    ) {
        enabled = karaokeEnabled
        vocalReduction = reduction.coerceIn(0f, 1f)
        preserveBass = bassLock
        vocalMethod = KaraokeVocalMethod.AI_MODEL
        unloadedBehavior = unloadedMode
    }

    fun setLiveStemSession(session: LiveNeuralStemSession?) {
        val prev: LiveNeuralStemSession?
        synchronized(sessionLock) {
            prev = attachedSession
            if (prev === session) return
            session?.retain()
            attachedSession = session
        }
        prev?.release()
    }

    fun onSinkConfigure(sampleRate: Int) {
        if (sampleRate > 0) {
            configuredSampleRate = sampleRate
        }
        nextExpectedMediaPtsUs = C.TIME_UNSET
        currentSamplePosition = 0L
        aiFadeAlpha = 0f
        lastAiL = 0f
        lastAiR = 0f
        lastUnreadyNotifyNs = 0L
        spectralEngine.reset()
        reader?.invalidatePageCache()
    }

    fun onSinkFlush() {
        nextExpectedMediaPtsUs = C.TIME_UNSET
        currentSamplePosition = 0L
        aiFadeAlpha = 0f
        lastAiL = 0f
        lastAiR = 0f
        lastUnreadyNotifyNs = 0L
        spectralEngine.reset()
        reader?.invalidatePageCache()
    }

    /**
     * Called right before [DefaultAudioSink.handleBuffer] with 0-based track [mediaPresentationTimeUs].
     * Detects initial playback start and seeks cleanly with zero thread races.
     */
    fun onBeforeHandleBuffer(mediaPresentationTimeUs: Long, remainingBytes: Int) {
        val fmt = inputAudioFormat
        val sr = if (fmt.sampleRate > 0) fmt.sampleRate else configuredSampleRate
        if (sr <= 0) return
        val bytesPerFrame = frameBytesFor(fmt).coerceAtLeast(1)
        val bufferFrames = (remainingBytes / bytesPerFrame).coerceAtLeast(0)

        if (mediaPresentationTimeUs != C.TIME_UNSET && mediaPresentationTimeUs >= 0L) {
            val expected = nextExpectedMediaPtsUs
            if (expected == C.TIME_UNSET || abs(mediaPresentationTimeUs - expected) > 35_000L) {
                currentSamplePosition = (mediaPresentationTimeUs * sr.toLong()) / 1_000_000L
                aiFadeAlpha = 0f
                lastAiL = 0f
                lastAiR = 0f
                spectralEngine.reset()
                reader?.invalidatePageCache()
            }
            nextExpectedMediaPtsUs = mediaPresentationTimeUs + (bufferFrames.toLong() * 1_000_000L) / sr.toLong()
        }
    }

    private fun frameBytesFor(fmt: AudioProcessor.AudioFormat): Int {
        val bps = when (fmt.encoding) {
            C.ENCODING_PCM_16BIT -> 2
            C.ENCODING_PCM_24BIT -> 3
            C.ENCODING_PCM_32BIT, C.ENCODING_PCM_FLOAT -> 4
            else -> 2
        }
        return bps * fmt.channelCount.coerceAtLeast(1)
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.channelCount !in 1..2) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        val supported = when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT,
            C.ENCODING_PCM_24BIT,
            C.ENCODING_PCM_32BIT,
            C.ENCODING_PCM_FLOAT -> true
            else -> false
        }
        if (!supported) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        if (inputAudioFormat.sampleRate > 0) {
            configuredSampleRate = inputAudioFormat.sampleRate
        }
        return inputAudioFormat
    }

    override fun onFlush() {
        aiFadeAlpha = 0f
        lastAiL = 0f
        lastAiR = 0f
        lastUnreadyNotifyNs = 0L
        spectralEngine.reset()
        reader?.invalidatePageCache()
    }

    override fun onReset() {
        aiFadeAlpha = 0f
        lastAiL = 0f
        lastAiR = 0f
        currentSamplePosition = 0L
        nextExpectedMediaPtsUs = C.TIME_UNSET
        lastUnreadyNotifyNs = 0L
        spectralEngine.reset()
        setLiveStemSession(null)
        readerSession = null
        reader = null
    }

    private fun ensureAudioThreadReader(session: LiveNeuralStemSession?): SessionPcmReader? {
        if (session == null || session.isClosed() || session.isFailed) {
            readerSession = null
            reader = null
            return null
        }
        if (session !== readerSession || reader == null) {
            readerSession = session
            reader = session.createReader()
        }
        return reader
    }

    private fun notifyUnreadyThrottled(framePos: Long) {
        val now = System.nanoTime()
        if (now - lastUnreadyNotifyNs >= 60_000_000L) {
            lastUnreadyNotifyNs = now
            onUnreadyFrameEncountered?.invoke(framePos)
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val isOn = enabled
        val reduction = vocalReduction.coerceIn(0f, 1f)
        val bassLock = preserveBass
        val fallbackMode = unloadedBehavior
        val fmt = inputAudioFormat
        val channels = fmt.channelCount.coerceAtLeast(1)
        val inputSampleRate = fmt.sampleRate.coerceAtLeast(8_000)
        val frameBytes = frameBytesFor(fmt).coerceAtLeast(1)

        val out = replaceOutputBuffer(remaining)
        out.order(inputBuffer.order())

        if (!isOn || reduction <= 0.01f) {
            out.put(inputBuffer)
            out.flip()
            currentSamplePosition += (remaining / frameBytes)
            aiFadeAlpha = 0f
            lastAiL = 0f
            lastAiR = 0f
            spectralEngine.reset()
            return
        }

        val liveSession = attachedSession
        val activeReader = ensureAudioThreadReader(liveSession)
        val isWaiting = waitingForAiStem

        if (activeReader == null || liveSession == null) {
            if (isWaiting && fallbackMode == KaraokeUnloadedSegmentMode.WAIT_LOADING) {
                val unreadyAt = currentSamplePosition
                writeSilenceAndDrain(inputBuffer, out, remaining)
                currentSamplePosition += (remaining / frameBytes)
                aiFadeAlpha = 0f
                lastAiL = 0f
                lastAiR = 0f
                spectralEngine.reset()
                notifyUnreadyThrottled(unreadyAt)
                return
            } else if (!isWaiting && fallbackMode == KaraokeUnloadedSegmentMode.WAIT_LOADING) {
                // No AI model downloaded or separation inactive in WAIT_LOADING mode: safe passthrough
                out.put(inputBuffer)
                out.flip()
                currentSamplePosition += (remaining / frameBytes)
                aiFadeAlpha = 0f
                return
            }
            // Otherwise: SPECTRAL_FALLBACK active while AI session loads or no model downloaded
            val startAt = currentSamplePosition
            var samplePos = startAt
            val stepPair = FloatArray(2)
            fun processSpectralOnly(left: Float, right: Float) {
                spectralEngine.stepStereo(
                    left = left,
                    right = right,
                    reduction = reduction,
                    preserveBass = bassLock,
                    sampleRate = inputSampleRate,
                    outStereo = spectralOut2
                )
                stepPair[0] = softLimit(spectralOut2[0])
                stepPair[1] = softLimit(spectralOut2[1])
                samplePos++
            }
            transcodeBuffer(inputBuffer, out, fmt.encoding, channels, stepPair, ::processSpectralOnly)
            currentSamplePosition = samplePos
            aiFadeAlpha = 0f
            lastAiL = 0f
            lastAiR = 0f
            out.flip()
            if (isWaiting) {
                notifyUnreadyThrottled(startAt)
            }
            return
        }

        val srRatio = liveSession.sampleRate.toDouble() / inputSampleRate.toDouble()
        var samplePos = currentSamplePosition
        var alpha = aiFadeAlpha
        var heldAiL = lastAiL
        var heldAiR = lastAiR
        val alphaUpStep = 1f / AI_FADE_IN_FRAMES.toFloat()
        val alphaDownStep = 1f / AI_FADE_OUT_FRAMES.toFloat()
        var encounteredUnready = false
        var firstUnreadyFrame = samplePos

        val stepPair = FloatArray(2)
        fun processFrameWithAiOrFallback(left: Float, right: Float) {
            val stemPos = samplePos.toDouble() * srRatio
            val ready = if (srRatio == 1.0) {
                activeReader.readExactFrame(samplePos, aiSample4)
            } else {
                activeReader.readInterpolated(stemPos, aiSample4, aiTmpNext4)
            }

            if (ready) {
                alpha = (alpha + alphaUpStep).coerceAtMost(1f)
                val instL = aiSample4[0]
                val instR = aiSample4[1]
                val mixL = if (!aiSample4[2].isNaN()) aiSample4[2] else left
                val mixR = if (!aiSample4[3].isNaN()) aiSample4[3] else right
                val aiL = mixL + (instL - mixL) * reduction
                val aiR = mixR + (instR - mixR) * reduction
                heldAiL = aiL
                heldAiR = aiR

                if (alpha < 0.999f && fallbackMode == KaraokeUnloadedSegmentMode.SPECTRAL_FALLBACK) {
                    spectralEngine.stepStereo(left, right, reduction, bassLock, inputSampleRate, spectralOut2)
                    val invA = 1f - alpha
                    stepPair[0] = softLimit(spectralOut2[0] * invA + aiL * alpha)
                    stepPair[1] = softLimit(spectralOut2[1] * invA + aiR * alpha)
                } else {
                    spectralEngine.recordPassthroughInput(left, right)
                    stepPair[0] = softLimit(aiL * alpha)
                    stepPair[1] = softLimit(aiR * alpha)
                }
            } else {
                val pastTrackEnd = liveSession.decodeCompleted && stemPos >= liveSession.totalFrames.toDouble()
                if (!pastTrackEnd && !encounteredUnready) {
                    encounteredUnready = true
                    firstUnreadyFrame = samplePos
                }
                if (pastTrackEnd) {
                    alpha = 0f
                    heldAiL = 0f
                    heldAiR = 0f
                    spectralEngine.recordPassthroughInput(left, right)
                    stepPair[0] = 0f
                    stepPair[1] = 0f
                } else if (fallbackMode == KaraokeUnloadedSegmentMode.SPECTRAL_FALLBACK) {
                    spectralEngine.primeIfNeeded(reduction, bassLock, inputSampleRate)
                    spectralEngine.stepStereo(left, right, reduction, bassLock, inputSampleRate, spectralOut2)
                    if (alpha > 0f) {
                        alpha = (alpha - alphaDownStep).coerceAtLeast(0f)
                        heldAiL *= 0.96f
                        heldAiR *= 0.96f
                        val invA = 1f - alpha
                        stepPair[0] = softLimit(spectralOut2[0] * invA + heldAiL * alpha)
                        stepPair[1] = softLimit(spectralOut2[1] * invA + heldAiR * alpha)
                    } else {
                        stepPair[0] = softLimit(spectralOut2[0])
                        stepPair[1] = softLimit(spectralOut2[1])
                    }
                } else {
                    alpha = 0f
                    heldAiL = 0f
                    heldAiR = 0f
                    stepPair[0] = 0f
                    stepPair[1] = 0f
                }
            }
            samplePos++
        }

        transcodeBuffer(inputBuffer, out, fmt.encoding, channels, stepPair, ::processFrameWithAiOrFallback)

        currentSamplePosition = samplePos
        aiFadeAlpha = alpha
        lastAiL = heldAiL
        lastAiR = heldAiR
        out.flip()

        if (encounteredUnready) {
            notifyUnreadyThrottled(firstUnreadyFrame)
        }
    }

    private inline fun transcodeBuffer(
        inputBuffer: ByteBuffer,
        out: ByteBuffer,
        encoding: Int,
        channels: Int,
        stepPair: FloatArray,
        processFrame: (Float, Float) -> Unit
    ) {
        when (encoding) {
            C.ENCODING_PCM_16BIT -> {
                if (channels == 2) {
                    while (inputBuffer.remaining() >= 4) {
                        val left = inputBuffer.short.toFloat() * INV_SHORT_MAX
                        val right = inputBuffer.short.toFloat() * INV_SHORT_MAX
                        processFrame(left, right)
                        out.putShort((stepPair[0] * 32767f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort())
                        out.putShort((stepPair[1] * 32767f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort())
                    }
                } else {
                    while (inputBuffer.remaining() >= 2) {
                        val s = inputBuffer.short.toFloat() * INV_SHORT_MAX
                        processFrame(s, s)
                        val mono = 0.5f * (stepPair[0] + stepPair[1])
                        out.putShort((mono * 32767f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort())
                    }
                }
            }
            C.ENCODING_PCM_24BIT -> {
                if (channels == 2) {
                    while (inputBuffer.remaining() >= 6) {
                        val left = readPcm24Normalized(inputBuffer)
                        val right = readPcm24Normalized(inputBuffer)
                        processFrame(left, right)
                        writePcm24Normalized(out, stepPair[0])
                        writePcm24Normalized(out, stepPair[1])
                    }
                } else {
                    while (inputBuffer.remaining() >= 3) {
                        val s = readPcm24Normalized(inputBuffer)
                        processFrame(s, s)
                        writePcm24Normalized(out, 0.5f * (stepPair[0] + stepPair[1]))
                    }
                }
            }
            C.ENCODING_PCM_32BIT -> {
                if (channels == 2) {
                    while (inputBuffer.remaining() >= 8) {
                        val left = (inputBuffer.int.toDouble() * INV_INT32_MAX).toFloat()
                        val right = (inputBuffer.int.toDouble() * INV_INT32_MAX).toFloat()
                        processFrame(left, right)
                        out.putInt((stepPair[0].toDouble() * INT32_SCALE).toLong().coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt())
                        out.putInt((stepPair[1].toDouble() * INT32_SCALE).toLong().coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt())
                    }
                } else {
                    while (inputBuffer.remaining() >= 4) {
                        val s = (inputBuffer.int.toDouble() * INV_INT32_MAX).toFloat()
                        processFrame(s, s)
                        val mono = 0.5 * (stepPair[0].toDouble() + stepPair[1].toDouble())
                        out.putInt((mono * INT32_SCALE).toLong().coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt())
                    }
                }
            }
            C.ENCODING_PCM_FLOAT -> {
                if (channels == 2) {
                    while (inputBuffer.remaining() >= 8) {
                        val left = inputBuffer.float
                        val right = inputBuffer.float
                        processFrame(left, right)
                        out.putFloat(stepPair[0])
                        out.putFloat(stepPair[1])
                    }
                } else {
                    while (inputBuffer.remaining() >= 4) {
                        val s = inputBuffer.float
                        processFrame(s, s)
                        out.putFloat(0.5f * (stepPair[0] + stepPair[1]))
                    }
                }
            }
        }
        while (inputBuffer.hasRemaining() && out.hasRemaining()) {
            out.put(inputBuffer.get())
        }
    }

    private fun writeSilenceAndDrain(inputBuffer: ByteBuffer, out: ByteBuffer, byteCount: Int) {
        inputBuffer.position(inputBuffer.limit())
        var left = byteCount
        while (left >= 8) {
            out.putLong(0L)
            left -= 8
        }
        while (left > 0) {
            out.put(0.toByte())
            left--
        }
        out.flip()
    }

    companion object {
        private const val INV_SHORT_MAX = 1f / 32768f
        private const val INV_INT24_MAX = 1f / 8388608f
        private const val INT24_MAX_POS = 8388607
        private const val INT24_MIN_NEG = -8388608
        private const val INV_INT32_MAX = 1.0 / 2147483648.0
        private const val INT32_SCALE = 2147483647.0
        private const val AI_FADE_IN_FRAMES = 256
        private const val AI_FADE_OUT_FRAMES = 128

        private fun readPcm24Normalized(buf: ByteBuffer): Float {
            val b0 = buf.get().toInt() and 0xFF
            val b1 = buf.get().toInt() and 0xFF
            val b2 = buf.get().toInt()
            val raw = (b2 shl 16) or (b1 shl 8) or b0
            return raw.toFloat() * INV_INT24_MAX
        }

        private fun writePcm24Normalized(buf: ByteBuffer, value: Float) {
            val scaled = (value * INT24_MAX_POS.toFloat()).toInt().coerceIn(INT24_MIN_NEG, INT24_MAX_POS)
            buf.put((scaled and 0xFF).toByte())
            buf.put(((scaled shr 8) and 0xFF).toByte())
            buf.put(((scaled shr 16) and 0xFF).toByte())
        }

        private fun softLimit(x: Float): Float {
            val ax = abs(x)
            if (ax <= 0.90f) return x
            val excess = ax - 0.90f
            val compressed = 0.90f + 0.10f * (excess / (excess + 0.10f))
            return if (x >= 0f) compressed.coerceAtMost(1f) else (-compressed).coerceAtLeast(-1f)
        }

        fun effectivePlaybackPitch(basePitch: Float, settings: AppSettingsSnapshot): Float {
            val base = basePitch.coerceIn(0.5f, 2.0f)
            if (!settings.karaokeEnabled || settings.karaokePitchSemitones == 0) return base
            val semitones = settings.karaokePitchSemitones.coerceIn(-6, 6)
            val transposeFactor = 2.0.pow(semitones / 12.0).toFloat()
            return (base * transposeFactor).coerceIn(0.5f, 2.0f)
        }

        fun formatSemitonesLabel(semitones: Int): String = when {
            semitones > 0 -> "+$semitones st"
            semitones < 0 -> "$semitones st"
            else -> "Original Key"
        }
    }
}

/**
 * Zero-allocation real-time Mid/Side STFT Wiener vocal suppression engine using [MixedRadixFft].
 *
 * Uses conjugate-symmetry packing so both Mid and Side channels execute in a single 1024-pt FFT,
 * preserving sub-bass (< 140 Hz) and full stereo ambience while cleanly attenuating center-panned vocals.
 */
internal class SpectralWienerEngine {
    private val fft = MixedRadixFft(FFT_SIZE)
    private val window = FloatArray(FFT_SIZE) { i ->
        sqrt(0.5 * (1.0 - cos(2.0 * PI * i.toDouble() / FFT_SIZE.toDouble()))).toFloat()
    }
    private val inMidRing = FloatArray(RING_SIZE)
    private val inSideRing = FloatArray(RING_SIZE)
    private val outLeftRing = FloatArray(RING_SIZE)
    private val outRightRing = FloatArray(RING_SIZE)

    private val fftRe = FloatArray(FFT_SIZE)
    private val fftIm = FloatArray(FFT_SIZE)
    private val prevMask = FloatArray(HALF_FFT + 1) { 1f }

    private var writePos = 0
    private var hopCounter = 0
    private var hasActiveOla = false

    fun reset() {
        inMidRing.fill(0f)
        inSideRing.fill(0f)
        outLeftRing.fill(0f)
        outRightRing.fill(0f)
        prevMask.fill(1f)
        writePos = 0
        hopCounter = 0
        hasActiveOla = false
    }

    fun recordPassthroughInput(left: Float, right: Float) {
        val mid = 0.5f * (left + right)
        val side = 0.5f * (left - right)
        inMidRing[writePos] = mid
        inSideRing[writePos] = side
        outLeftRing[writePos] = 0f
        outRightRing[writePos] = 0f
        writePos = (writePos + 1) and RING_MASK
        hopCounter = (hopCounter + 1) and HOP_MASK
        hasActiveOla = false
    }

    fun primeIfNeeded(reduction: Float, preserveBass: Boolean, sampleRate: Int) {
        if (hasActiveOla) return
        outLeftRing.fill(0f)
        outRightRing.fill(0f)
        prevMask.fill(1f)
        val lastHopEnd = (writePos - hopCounter) and RING_MASK
        val offsets = intArrayOf(-3 * HOP_SIZE, -2 * HOP_SIZE, -HOP_SIZE, 0)
        for (offset in offsets) {
            val endPos = (lastHopEnd + offset) and RING_MASK
            runHopAt(endPos, reduction, preserveBass, sampleRate)
        }
        hasActiveOla = true
    }

    fun stepStereo(
        left: Float,
        right: Float,
        reduction: Float,
        preserveBass: Boolean,
        sampleRate: Int,
        outStereo: FloatArray
    ) {
        val mid = 0.5f * (left + right)
        val side = 0.5f * (left - right)
        inMidRing[writePos] = mid
        inSideRing[writePos] = side

        val readPos = (writePos - FFT_SIZE) and RING_MASK
        val outL = outLeftRing[readPos]
        val outR = outRightRing[readPos]
        outLeftRing[readPos] = 0f
        outRightRing[readPos] = 0f

        writePos = (writePos + 1) and RING_MASK
        hopCounter++
        if (hopCounter >= HOP_SIZE) {
            hopCounter = 0
            runHopAt(writePos, reduction, preserveBass, sampleRate)
            hasActiveOla = true
        }

        outStereo[0] = outL
        outStereo[1] = outR
    }

    private fun runHopAt(windowEndPos: Int, reduction: Float, preserveBass: Boolean, sampleRate: Int) {
        val start = (windowEndPos - FFT_SIZE) and RING_MASK
        for (n in 0 until FFT_SIZE) {
            val idx = (start + n) and RING_MASK
            val w = window[n]
            fftRe[n] = inMidRing[idx] * w
            fftIm[n] = inSideRing[idx] * w
        }

        fft.forward(fftRe, fftIm)

        val freqPerBin = sampleRate.toFloat() / FFT_SIZE.toFloat()

        for (k in 1 until HALF_FFT) {
            val nk = FFT_SIZE - k
            val rk = fftRe[k]
            val ik = fftIm[k]
            val rnk = fftRe[nk]
            val ink = fftIm[nk]

            var mRe = 0.5f * (rk + rnk)
            var mIm = 0.5f * (ik - ink)
            val sRe = 0.5f * (ik + ink)
            val sIm = 0.5f * (rnk - rk)

            val freq = k * freqPerBin
            val bandWeight = when {
                preserveBass && freq < 140f -> 0f
                preserveBass && freq < 260f -> (freq - 140f) / 120f
                freq <= 6_500f -> 1f
                freq <= 11_000f -> 1f - 0.55f * ((freq - 6_500f) / 4_500f)
                else -> 0.45f
            }

            val midPow = mRe * mRe + mIm * mIm + 1e-12f
            val sidePow = sRe * sRe + sIm * sIm + 1e-12f
            val excessCenter = ((midPow - sidePow) / (midPow + sidePow)).coerceIn(0f, 1f)
            val centerMask = excessCenter.pow(1.25f)
            val rawGain = (1f - reduction * bandWeight * centerMask).coerceIn(0.02f, 1f)
            val smoothGain = prevMask[k] * 0.55f + rawGain * 0.45f
            prevMask[k] = smoothGain

            mRe *= smoothGain
            mIm *= smoothGain

            fftRe[k] = mRe - sIm
            fftIm[k] = mIm + sRe
            fftRe[nk] = mRe + sIm
            fftIm[nk] = -mIm + sRe
        }

        fft.inverse(fftRe, fftIm)

        for (n in 0 until FFT_SIZE) {
            val idx = (start + n) and RING_MASK
            val synthScale = window[n] * OLA_NORM
            val mOut = fftRe[n]
            val sOut = fftIm[n]
            outLeftRing[idx] += (mOut + sOut) * synthScale
            outRightRing[idx] += (mOut - sOut) * synthScale
        }
    }

    companion object {
        private const val FFT_SIZE = 1024
        private const val HALF_FFT = FFT_SIZE / 2
        private const val HOP_SIZE = 256
        private const val RING_SIZE = FFT_SIZE * 2
        private const val RING_MASK = RING_SIZE - 1
        private const val HOP_MASK = HOP_SIZE - 1
        // 4x sqrt-Hann overlap gain: sum(win^2) = 2.0 -> 0.5f normalizes exactly to unity
        private const val OLA_NORM = 0.5f
    }
}
