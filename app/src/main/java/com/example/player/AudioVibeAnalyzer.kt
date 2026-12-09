package com.example.player

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import com.example.data.db.TrackEntity
import com.example.data.db.isDemoTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class AudioSignalAnalysis(
    val bpm: Int,
    val musicalKey: String,
    val keyInfo: MusicalKeyInfo?,
    val confidence: Float,
    val energy: Float = -1f,
    val brightness: Float = -1f,
    val acousticness: Float = -1f,
    val bpmConfidence: Float = 0f,
    val keyConfidence: Float = 0f
)

/**
 * Pure-Kotlin + MediaCodec offline DSP analyzer using:
 * - 4096-pt Radix-2 FFT high-resolution dual-band chromagram (42-220Hz bass roots + 150-2400Hz harmonics)
 * - 60-bin (20-cent) sub-semitone circular A4 tuning estimator (handles 432Hz / detuned masters)
 * - Blended Krumhansl-Schmuckler, Temperley, and Shaath key profiles with bass-root & triad confirmation
 * - Dual-band Onset Flux + Harmonic Comb BPM estimator
 * - Spectral texture descriptors (energy, brightness, crest factor)
 */
object AudioVibeAnalyzer {

    private const val TARGET_RATE = 11025
    private const val MAX_ANALYZE_SECONDS = 18
    private const val PRIMARY_BPM_SECONDS = 12
    private const val MAX_MONO_SAMPLES = TARGET_RATE * MAX_ANALYZE_SECONDS
    private const val KEY_FFT_SIZE = 4096
    private const val KEY_FFT_HALF = KEY_FFT_SIZE / 2

    // Blended Krumhansl-Schmuckler & Temperley key-finding profiles (C = index 0)
    private val MAJOR_PROFILE = doubleArrayOf(
        0.65 * 6.35 + 0.35 * 5.0,
        0.65 * 2.23 + 0.35 * 2.0,
        0.65 * 3.48 + 0.35 * 3.5,
        0.65 * 2.33 + 0.35 * 2.0,
        0.65 * 4.38 + 0.35 * 4.5,
        0.65 * 4.09 + 0.35 * 4.0,
        0.65 * 2.52 + 0.35 * 2.0,
        0.65 * 5.19 + 0.35 * 4.5,
        0.65 * 2.39 + 0.35 * 2.0,
        0.65 * 3.66 + 0.35 * 3.5,
        0.65 * 2.29 + 0.35 * 1.5,
        0.65 * 2.88 + 0.35 * 4.0
    )
    private val MINOR_PROFILE = doubleArrayOf(
        0.65 * 6.33 + 0.35 * 5.0,
        0.65 * 2.68 + 0.35 * 2.0,
        0.65 * 3.52 + 0.35 * 3.5,
        0.65 * 5.38 + 0.35 * 4.5,
        0.65 * 2.60 + 0.35 * 2.0,
        0.65 * 3.53 + 0.35 * 4.0,
        0.65 * 2.54 + 0.35 * 2.0,
        0.65 * 4.75 + 0.35 * 4.5,
        0.65 * 3.98 + 0.35 * 3.5,
        0.65 * 2.69 + 0.35 * 2.0,
        0.65 * 3.34 + 0.35 * 1.5,
        0.65 * 3.17 + 0.35 * 4.0
    )

    // Modern pop/electronic Shaath-style triad-weighted profiles (sharpens Major vs Relative Minor)
    private val SHAATH_MAJOR = doubleArrayOf(
        6.6, 2.0, 3.5, 2.2, 4.8, 4.0, 2.4, 5.2, 2.3, 3.7, 2.2, 3.3
    )
    private val SHAATH_MINOR = doubleArrayOf(
        6.5, 2.4, 3.5, 5.2, 2.3, 3.8, 2.4, 4.9, 3.8, 2.5, 3.7, 3.1
    )

    // Precomputed FFT lookup tables for KEY_FFT_SIZE = 4096
    private val HANN_WINDOW = DoubleArray(KEY_FFT_SIZE) { i ->
        0.5 * (1.0 - cos(2.0 * PI * i / (KEY_FFT_SIZE - 1)))
    }
    private val BIT_REVERSAL = IntArray(KEY_FFT_SIZE).also { rev ->
        var bits = 0
        while ((1 shl bits) < KEY_FFT_SIZE) bits++
        for (i in 0 until KEY_FFT_SIZE) {
            var r = 0
            var v = i
            for (b in 0 until bits) {
                r = (r shl 1) or (v and 1)
                v = v ushr 1
            }
            rev[i] = r
        }
    }
    private val TWIDDLE_COS: Array<DoubleArray>
    private val TWIDDLE_SIN: Array<DoubleArray>

    init {
        val stages = 12 // log2(4096)
        TWIDDLE_COS = Array(stages) { stage ->
            val halfLen = 1 shl stage
            val angleStep = -PI / halfLen
            DoubleArray(halfLen) { j -> cos(angleStep * j) }
        }
        TWIDDLE_SIN = Array(stages) { stage ->
            val halfLen = 1 shl stage
            val angleStep = -PI / halfLen
            DoubleArray(halfLen) { j -> sin(angleStep * j) }
        }
    }

    private data class DecodedAudioWindow(
        val samples: FloatArray,
        val sampleRate: Int,
        val bpmSampleLimit: Int
    )

    suspend fun analyzeTrackAudio(
        context: Context,
        track: TrackEntity
    ): AudioSignalAnalysis? = withContext(Dispatchers.IO) {
        if (track.isDemoTrack() || WhiteNoiseEngine.isWhiteNoiseTrack(track)) return@withContext null
        val uri = runCatching { Uri.parse(track.contentUri) }.getOrNull() ?: return@withContext null
        val decoded = decodeExcerptToMono11k(context, uri, track.filePath, track.durationMs)
            ?: return@withContext null
        if (decoded.samples.size < decoded.sampleRate * 3) return@withContext null
        val analysis = analyzeMonoPcmInternal(
            samples = decoded.samples,
            sampleRate = decoded.sampleRate,
            bpmSampleLimit = decoded.bpmSampleLimit
        )
        if (analysis.bpm <= 0 && analysis.musicalKey.isBlank()) null else analysis
    }

    private fun decodeExcerptToMono11k(
        context: Context,
        uri: Uri,
        filePath: String,
        durationMs: Long
    ): DecodedAudioWindow? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            val attached = runCatching {
                if (filePath.isNotBlank() && java.io.File(filePath).canRead()) {
                    extractor.setDataSource(filePath)
                } else {
                    extractor.setDataSource(context, uri, null)
                }
                true
            }.getOrDefault(false)
            if (!attached) return null

            var audioTrackIdx = -1
            var inputFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIdx = i
                    inputFormat = fmt
                    break
                }
            }
            if (audioTrackIdx < 0 || inputFormat == null) return null

            extractor.selectTrack(audioTrackIdx)
            val mime = inputFormat.getString(MediaFormat.KEY_MIME).orEmpty()
            val fmtDurationUs = if (inputFormat.containsKey(MediaFormat.KEY_DURATION)) {
                inputFormat.getLong(MediaFormat.KEY_DURATION)
            } else {
                durationMs.coerceAtLeast(0L) * 1000L
            }
            val useDualSegment = fmtDurationUs > 65_000_000L
            if (fmtDurationUs > 28_000_000L) {
                val startFrac = if (useDualSegment) 0.25 else 0.30
                val seekUs = (fmtDurationUs * startFrac).toLong()
                runCatching { extractor.seekTo(seekUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC) }
            }

            val dec = MediaCodec.createDecoderByType(mime)
            codec = dec
            dec.configure(inputFormat, null, null, 0)
            dec.start()

            var srcRate = inputFormat.getIntegerOrDefault(MediaFormat.KEY_SAMPLE_RATE, 44100)
            var srcChannels = inputFormat.getIntegerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, 2).coerceIn(1, 8)
            var srcEncoding = AudioFormat.ENCODING_PCM_16BIT

            val buffer = FloatArray(MAX_MONO_SAMPLES)
            var outCount = 0
            var stride = max(1, (srcRate.toDouble() / TARGET_RATE.toDouble()).roundToInt())
            var frameCounter = 0

            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var emptySpin = 0
            var secondSegmentSeeked = false
            var bpmEndSample = MAX_MONO_SAMPLES

            fun firstSegmentTargetSamples(): Int {
                if (!useDualSegment) return MAX_MONO_SAMPLES
                val effective = (srcRate / stride).coerceAtLeast(4000)
                return min(MAX_MONO_SAMPLES - effective * 4, effective * PRIMARY_BPM_SECONDS)
            }

            while (!outputDone && outCount < MAX_MONO_SAMPLES && emptySpin < 160) {
                if (useDualSegment && !secondSegmentSeeked && outCount >= firstSegmentTargetSamples()) {
                    secondSegmentSeeked = true
                    bpmEndSample = outCount
                    val seekOk = runCatching {
                        extractor.seekTo((fmtDurationUs * 0.58).toLong(), MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                        dec.flush()
                        true
                    }.getOrDefault(false)
                    if (!seekOk) {
                        // Continue decoding seamlessly if seek/flush isn't supported cleanly by the codec
                        bpmEndSample = MAX_MONO_SAMPLES
                    } else {
                        inputDone = false
                        emptySpin = 0
                    }
                }

                if (!inputDone) {
                    val inIdx = dec.dequeueInputBuffer(8_000L)
                    if (inIdx >= 0) {
                        val inBuf = dec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val readSize = extractor.readSampleData(inBuf, 0)
                            if (readSize < 0) {
                                dec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val pts = extractor.sampleTime
                                dec.queueInputBuffer(inIdx, 0, readSize, pts, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = dec.dequeueOutputBuffer(info, 8_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = dec.outputFormat
                        srcRate = outFmt.getIntegerOrDefault(MediaFormat.KEY_SAMPLE_RATE, srcRate)
                        srcChannels = outFmt.getIntegerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, srcChannels).coerceIn(1, 8)
                        srcEncoding = outFmt.getIntegerOrDefault(MediaFormat.KEY_PCM_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
                        stride = max(1, (srcRate.toDouble() / TARGET_RATE.toDouble()).roundToInt())
                    }
                    outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> emptySpin++
                    outIdx >= 0 -> {
                        emptySpin = 0
                        val outBuf = dec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0 && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            outBuf.order(ByteOrder.LITTLE_ENDIAN)

                            val isFloat = srcEncoding == AudioFormat.ENCODING_PCM_FLOAT
                            val bytesPerSample = if (isFloat) 4 else 2
                            val frameBytes = bytesPerSample * srcChannels
                            val frames = info.size / frameBytes
                            val chAvgCount = min(2, srcChannels)

                            var f = 0
                            while (f < frames && outCount < MAX_MONO_SAMPLES) {
                                if (frameCounter % stride == 0) {
                                    val base = info.offset + f * frameBytes
                                    var sum = 0f
                                    for (c in 0 until chAvgCount) {
                                        sum += if (isFloat) {
                                            outBuf.getFloat(base + c * 4).coerceIn(-1f, 1f)
                                        } else {
                                            outBuf.getShort(base + c * 2).toFloat() / 32768f
                                        }
                                    }
                                    buffer[outCount++] = sum / chAvgCount.toFloat()
                                }
                                frameCounter++
                                f++
                            }
                        }
                        dec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }

            if (outCount <= 0) return null
            val effectiveRate = (srcRate / stride).coerceAtLeast(4000)
            val effectiveBpmLimit = if (secondSegmentSeeked && bpmEndSample in (effectiveRate * 4)..outCount) {
                bpmEndSample
            } else {
                outCount
            }
            DecodedAudioWindow(
                samples = buffer.copyOf(outCount),
                sampleRate = effectiveRate,
                bpmSampleLimit = effectiveBpmLimit
            )
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun MediaFormat.getIntegerOrDefault(key: String, default: Int): Int =
        if (containsKey(key)) getInteger(key) else default

    private data class SpectralKeyAndTexture(
        val keyInfo: MusicalKeyInfo?,
        val keyConfidence: Float,
        val brightness: Float,
        val acousticness: Float,
        val rmsEnergy: Float
    )

    /**
     * Pure-Kotlin BPM + 4096-pt Dual-Band FFT Chromagram + Tuning Calibration Musical Key + Texture estimator.
     * Exposed for deterministic JVM unit testing on synthetic waveforms.
     */
    fun estimateBpmAndKeyFromMonoPcm(
        samples: FloatArray,
        sampleRate: Int = TARGET_RATE
    ): AudioSignalAnalysis = analyzeMonoPcmInternal(samples, sampleRate, samples.size)

    private fun analyzeMonoPcmInternal(
        samples: FloatArray,
        sampleRate: Int,
        bpmSampleLimit: Int
    ): AudioSignalAnalysis {
        if (samples.size < sampleRate * 2 || sampleRate <= 0) {
            return AudioSignalAnalysis(0, "", null, 0f)
        }

        val bpmLen = bpmSampleLimit.coerceIn(0, samples.size)
        val bpmInput = if (bpmLen == samples.size) samples else samples.copyOf(bpmLen)
        val (bpm, bpmConf, onsetDensity) = estimateBpm(bpmInput, sampleRate)
        val spectral = estimateSpectralKeyAndTexture(samples, sampleRate)
        val combinedConf = ((bpmConf * 0.50f) + (spectral.keyConfidence * 0.50f)).coerceIn(0f, 1f)
        val fusedEnergy = ((spectral.rmsEnergy * 0.65f) + (onsetDensity * 0.35f)).coerceIn(0f, 1f)

        return AudioSignalAnalysis(
            bpm = bpm,
            musicalKey = spectral.keyInfo?.standardLabel.orEmpty(),
            keyInfo = spectral.keyInfo,
            confidence = combinedConf,
            energy = fusedEnergy,
            brightness = spectral.brightness,
            acousticness = spectral.acousticness,
            bpmConfidence = bpmConf,
            keyConfidence = spectral.keyConfidence
        )
    }

    private data class BpmEstimateResult(
        val bpm: Int,
        val clarity: Float,
        val onsetDrive: Float
    )

    private fun estimateBpm(samples: FloatArray, sampleRate: Int): BpmEstimateResult {
        val frameSize = 256
        val hop = 128
        if (samples.size < frameSize + hop * 8) return BpmEstimateResult(0, 0f, 0f)

        val numFrames = (samples.size - frameSize) / hop
        if (numFrames < 32) return BpmEstimateResult(0, 0f, 0f)

        // 1. Dual-band onset strength: Sub-bass kick (<180 Hz) + Mid percussive band (180..2800 Hz)
        val bassAlpha = (2.0 * PI * 180.0 / sampleRate).toFloat().coerceIn(0.01f, 0.45f)
        val midAlpha = (2.0 * PI * 2800.0 / sampleRate).toFloat().coerceIn(0.05f, 0.75f)
        val rawFlux = FloatArray(numFrames)
        var prevBassE = 0f
        var prevMidE = 0f
        var prevFullE = 0f
        var lpBass = 0f
        var lpMid = 0f

        for (f in 0 until numFrames) {
            val start = f * hop
            var fullSum = 0f
            var bassSum = 0f
            var midSum = 0f
            for (i in 0 until frameSize) {
                val x = samples[start + i]
                lpBass += bassAlpha * (x - lpBass)
                lpMid += midAlpha * (x - lpMid)
                val bandMid = lpMid - lpBass
                fullSum += x * x
                bassSum += lpBass * lpBass
                midSum += bandMid * bandMid
            }
            val fullE = sqrt(fullSum / frameSize)
            val bassE = sqrt(bassSum / frameSize)
            val midE = sqrt(midSum / frameSize)
            val bassDiff = max(0f, bassE - prevBassE)
            val midDiff = max(0f, midE - prevMidE)
            val fullDiff = max(0f, fullE - prevFullE)
            rawFlux[f] = bassDiff * 1.45f + midDiff * 0.75f + fullDiff * 0.40f
            prevBassE = bassE
            prevMidE = midE
            prevFullE = fullE
        }

        // 2. Adaptive local mean subtraction via O(N) prefix sums
        val env = FloatArray(numFrames)
        val prefix = FloatArray(numFrames + 1)
        for (i in 0 until numFrames) {
            prefix[i + 1] = prefix[i] + rawFlux[i]
        }
        val winHalf = 10
        var maxEnv = 0f
        var activeOnsets = 0
        for (i in 0 until numFrames) {
            val lo = max(0, i - winHalf)
            val hi = min(numFrames - 1, i + winHalf)
            val localMean = (prefix[hi + 1] - prefix[lo]) / (hi - lo + 1).toFloat()
            val v = max(0f, rawFlux[i] - localMean * 0.90f)
            env[i] = v
            if (v > maxEnv) maxEnv = v
            if (v > 0.012f) activeOnsets++
        }
        val onsetDrive = (activeOnsets.toFloat() / numFrames.toFloat() * 3.2f).coerceIn(0f, 1f)
        if (maxEnv <= 1e-5f) return BpmEstimateResult(0, 0f, onsetDrive)

        // 3. Normalized autocorrelation across BPM lags [56 .. 192] + harmonic comb
        val frameRate = sampleRate.toDouble() / hop.toDouble()
        val minLag = max(4, (frameRate * 60.0 / 192.0).roundToInt())
        val maxLag = min(numFrames / 2, (frameRate * 60.0 / 56.0).roundToInt())
        if (maxLag <= minLag + 2) return BpmEstimateResult(0, 0f, onsetDrive)

        var totalEnergy = 0.0
        for (i in 0 until numFrames) {
            val v = env[i].toDouble()
            totalEnergy += v * v
        }
        if (totalEnergy <= 1e-9) return BpmEstimateResult(0, 0f, onsetDrive)

        val maxEvalLag = min(maxLag * 2 + 1, numFrames / 2)
        val acf = DoubleArray(maxEvalLag + 1)
        for (lag in min(4, minLag / 2)..maxEvalLag) {
            var num = 0.0
            var dA = 0.0
            var dB = 0.0
            val count = numFrames - lag
            var i = 0
            while (i < count) {
                val a = env[i].toDouble()
                val b = env[i + lag].toDouble()
                num += a * b
                dA += a * a
                dB += b * b
                i++
            }
            val denom = sqrt(dA * dB)
            acf[lag] = if (denom > 1e-9) num / denom else 0.0
        }

        // 4. Harmonic comb + Gaussian perceptual tempo prior (~118 BPM)
        var bestLag = minLag
        var bestScore = Double.NEGATIVE_INFINITY
        var totalPeakSum = 0.0
        var countLags = 0

        for (lag in minLag..maxLag) {
            val candidateBpm = (frameRate * 60.0) / lag.toDouble()
            val logDist = ln(candidateBpm / 118.0) / ln(2.0)
            val tempoPrior = exp(-(logDist * logDist) / (2.0 * 0.56 * 0.56))

            val doubleLag = lag * 2
            val halfLag = lag / 2
            val comb = acf[lag] +
                (if (doubleLag <= maxEvalLag) 0.45 * acf[doubleLag] else 0.0) +
                (if (halfLag >= 4 && halfLag <= maxEvalLag) 0.30 * acf[halfLag] else 0.0)

            val weighted = comb * (0.65 + 0.35 * tempoPrior)
            totalPeakSum += max(0.0, weighted)
            countLags++
            if (weighted > bestScore) {
                bestScore = weighted
                bestLag = lag
            }
        }

        if (bestScore <= 0.12) return BpmEstimateResult(0, 0f, onsetDrive)

        val refinedLag = if (bestLag in (minLag + 1) until maxLag) {
            val yL = acf[bestLag - 1]
            val yC = acf[bestLag]
            val yR = acf[bestLag + 1]
            val denom = 2.0 * (2.0 * yC - yL - yR)
            val delta = if (abs(denom) > 1e-9) ((yL - yR) / denom).coerceIn(-0.5, 0.5) else 0.0
            bestLag.toDouble() + delta
        } else {
            bestLag.toDouble()
        }

        val estBpm = ((frameRate * 60.0) / refinedLag).roundToInt().coerceIn(58, 188)
        val avgScore = if (countLags > 0) totalPeakSum / countLags else 0.0
        val clarity = ((bestScore - avgScore) / max(0.25, bestScore)).toFloat().coerceIn(0f, 1f)
        return BpmEstimateResult(estBpm, clarity, onsetDrive)
    }

    private fun fft4096InPlace(real: DoubleArray, imag: DoubleArray) {
        for (i in 0 until KEY_FFT_SIZE) {
            val j = BIT_REVERSAL[i]
            if (i < j) {
                val tr = real[i]
                real[i] = real[j]
                real[j] = tr
                val ti = imag[i]
                imag[i] = imag[j]
                imag[j] = ti
            }
        }

        var stage = 0
        var size = 2
        while (size <= KEY_FFT_SIZE) {
            val half = size ushr 1
            val wCos = TWIDDLE_COS[stage]
            val wSin = TWIDDLE_SIN[stage]
            var i = 0
            while (i < KEY_FFT_SIZE) {
                var j = 0
                while (j < half) {
                    val evenIdx = i + j
                    val oddIdx = evenIdx + half
                    val wr = wCos[j]
                    val wi = wSin[j]
                    val rOdd = real[oddIdx]
                    val iOdd = imag[oddIdx]
                    val tRe = wr * rOdd - wi * iOdd
                    val tIm = wr * iOdd + wi * rOdd
                    val rEven = real[evenIdx]
                    val iEven = imag[evenIdx]
                    real[evenIdx] = rEven + tRe
                    imag[evenIdx] = iEven + tIm
                    real[oddIdx] = rEven - tRe
                    imag[oddIdx] = iEven - tIm
                    j++
                }
                i += size
            }
            stage++
            size = size shl 1
        }
    }

    private fun estimateSpectralKeyAndTexture(
        samples: FloatArray,
        sampleRate: Int
    ): SpectralKeyAndTexture {
        if (samples.size < KEY_FFT_SIZE) {
            return SpectralKeyAndTexture(null, 0f, 0.5f, 0.5f, 0.5f)
        }

        val maxWindows = 24
        val step = max(KEY_FFT_SIZE / 2, (samples.size - KEY_FFT_SIZE) / maxWindows)

        // 60-bin (5 bins per semitone = 20-cent resolution) sub-semitone chromagrams
        val bassChroma60 = DoubleArray(60)
        val midChroma60 = DoubleArray(60)
        var tuningCosSum = 0.0
        var tuningSinSum = 0.0

        val binHz = sampleRate.toDouble() / KEY_FFT_SIZE.toDouble()
        val minBin = max(2, (42.0 / binHz).roundToInt())
        val bassCutoffHz = 220.0
        val midFloorHz = 145.0
        val maxChromaBin = min(KEY_FFT_HALF - 2, (2400.0 / binHz).roundToInt())
        val maxTextureBin = min(KEY_FFT_HALF - 1, ((sampleRate * 0.46) / binHz).roundToInt())

        // Precompute 60-bin mapping & octave weighting per FFT bin
        val binPos60Lower = IntArray(maxChromaBin + 1)
        val binPos60Upper = IntArray(maxChromaBin + 1)
        val binFrac60 = DoubleArray(maxChromaBin + 1)
        val binTaper = DoubleArray(maxChromaBin + 1)
        for (b in minBin..maxChromaBin) {
            val freq = b * binHz
            val midiExact = 69.0 + 12.0 * log2(freq / 440.0)
            val pos60Exact = ((midiExact * 5.0) % 60.0 + 60.0) % 60.0
            val pLo = floor(pos60Exact).toInt() % 60
            binPos60Lower[b] = pLo
            binPos60Upper[b] = (pLo + 1) % 60
            binFrac60[b] = (pos60Exact - floor(pos60Exact)).coerceIn(0.0, 1.0)
            binTaper[b] = if (freq > 1100.0) 0.70 else 1.0
        }

        val real = DoubleArray(KEY_FFT_SIZE)
        val imag = DoubleArray(KEY_FFT_SIZE)
        val mag = DoubleArray(maxTextureBin + 1)

        var pos = 0
        var windowsDone = 0
        var centroidWeightedSum = 0.0
        var centroidMagSum = 0.0
        var flatnessSum = 0.0
        var rmsAccum = 0.0
        var peakAccum = 0.0
        val normScale = 1.0 / (KEY_FFT_SIZE * 0.25)

        while (pos + KEY_FFT_SIZE <= samples.size && windowsDone < maxWindows) {
            var winSqSum = 0.0
            var winPeak = 0.0
            for (i in 0 until KEY_FFT_SIZE) {
                val raw = samples[pos + i].toDouble()
                val absVal = abs(raw)
                if (absVal > winPeak) winPeak = absVal
                winSqSum += raw * raw
                real[i] = raw * HANN_WINDOW[i]
                imag[i] = 0.0
            }
            val winRms = sqrt(winSqSum / KEY_FFT_SIZE)
            rmsAccum += winRms
            if (winRms > 1e-4) {
                peakAccum += min(12.0, winPeak / winRms)
            }

            fft4096InPlace(real, imag)

            var arithMag = 0.0
            var logMagSum = 0.0
            var specCount = 0
            for (b in minBin..maxTextureBin) {
                val re = real[b]
                val im = imag[b]
                val m = sqrt(re * re + im * im)
                mag[b] = m
                val freq = b * binHz
                centroidWeightedSum += freq * m
                centroidMagSum += m
                if (b <= maxChromaBin) {
                    val safeM = max(m, 1e-6)
                    arithMag += safeM
                    logMagSum += ln(safeM)
                    specCount++
                }
            }

            if (specCount > 4 && arithMag > 1e-7) {
                val geom = exp(logMagSum / specCount)
                val arith = arithMag / specCount
                flatnessSum += (geom / arith).coerceIn(0.0, 1.0)
            }

            for (b in minBin..maxChromaBin) {
                val lo = max(minBin, b - 6)
                val hi = min(maxChromaBin, b + 6)
                var localSum = 0.0
                for (k in lo..hi) localSum += mag[k]
                val localMean = localSum / (hi - lo + 1)
                val mCenter = mag[b]
                val mLeft = mag[b - 1]
                val mRight = mag[b + 1]
                val freq = b * binHz

                if (mCenter > mLeft && mCenter >= mRight && mCenter > localMean * 1.15) {
                    val denom = mLeft - 2.0 * mCenter + mRight
                    val delta = if (abs(denom) > 1e-9) ((0.5 * (mLeft - mRight)) / denom).coerceIn(-0.5, 0.5) else 0.0
                    val peakFreq = (b + delta) * binHz
                    if (peakFreq in 42.0..2400.0) {
                        val midiExact = 69.0 + 12.0 * log2(peakFreq / 440.0)
                        val nearestSemi = (midiExact).roundToInt()
                        val semiErr = midiExact - nearestSemi
                        val taper = if (peakFreq > 1100.0) 0.70 else 1.0
                        val peakAmp = ln(1.0 + (mCenter - localMean * 0.60).coerceAtLeast(0.0) * normScale * 6.5) * taper * 3.0

                        // Circular tuning offset histogram on crisp tonal mid peaks (110..1500Hz)
                        if (peakFreq in 110.0..1500.0) {
                            val theta = 2.0 * PI * semiErr
                            tuningCosSum += peakAmp * cos(theta)
                            tuningSinSum += peakAmp * sin(theta)
                        }

                        val pos60 = ((midiExact * 5.0) % 60.0 + 60.0) % 60.0
                        val p0 = floor(pos60).toInt() % 60
                        val p1 = (p0 + 1) % 60
                        val f1 = (pos60 - floor(pos60)).coerceIn(0.0, 1.0)
                        val f0 = 1.0 - f1

                        if (peakFreq <= bassCutoffHz) {
                            val bassW = if (peakFreq < 165.0) 1.15 else 0.75
                            bassChroma60[p0] += peakAmp * bassW * f0
                            bassChroma60[p1] += peakAmp * bassW * f1
                        }
                        if (peakFreq >= midFloorHz) {
                            midChroma60[p0] += peakAmp * f0
                            midChroma60[p1] += peakAmp * f1
                        }
                    }
                } else {
                    val whitened = max(0.0, mCenter - localMean * 0.85) * normScale
                    if (whitened > 1e-5) {
                        val compressed = ln(1.0 + whitened * 4.0) * 0.22 * binTaper[b]
                        val f1 = binFrac60[b]
                        val f0 = 1.0 - f1
                        val p0 = binPos60Lower[b]
                        val p1 = binPos60Upper[b]
                        if (freq <= bassCutoffHz) {
                            bassChroma60[p0] += compressed * f0
                            bassChroma60[p1] += compressed * f1
                        }
                        if (freq >= midFloorHz) {
                            midChroma60[p0] += compressed * f0
                            midChroma60[p1] += compressed * f1
                        }
                    }
                }
            }

            pos += step
            windowsDone++
        }

        if (windowsDone == 0) {
            return SpectralKeyAndTexture(null, 0f, 0.5f, 0.5f, 0.5f)
        }

        val avgRms = rmsAccum / windowsDone
        val avgCrest = peakAccum / windowsDone
        val avgFlatness = flatnessSum / windowsDone
        val centroidHz = if (centroidMagSum > 1e-9) centroidWeightedSum / centroidMagSum else 1200.0
        val brightness = ((centroidHz - 350.0) / 2600.0).toFloat().coerceIn(0f, 1f)
        val crestNorm = ((avgCrest - 2.2) / 5.0).coerceIn(0.0, 1.0)
        val tonalFactor = (1.0 - avgFlatness * 1.4).coerceIn(0.0, 1.0)
        val acousticEst = (crestNorm * 0.55 + tonalFactor * 0.25 + (1.0 - brightness) * 0.20).toFloat().coerceIn(0f, 1f)
        val rmsEnergy = (avgRms * 2.4).toFloat().coerceIn(0f, 1f)

        // Collapse 60-bin tuning-calibrated chromagrams into 12 A440-aligned semitones
        val tuningMag = sqrt(tuningCosSum * tuningCosSum + tuningSinSum * tuningSinSum)
        val tuningErrSemitones = if (tuningMag > 0.2) {
            (atan2(tuningSinSum, tuningCosSum) / (2.0 * PI)).coerceIn(-0.45, 0.45)
        } else {
            0.0
        }

        val bassChroma = DoubleArray(12)
        val midChroma = DoubleArray(12)
        for (k in 0 until 60) {
            val bVal = bassChroma60[k]
            val mVal = midChroma60[k]
            if (bVal <= 0.0 && mVal <= 0.0) continue
            val calSemi = (((k.toDouble() / 5.0) - tuningErrSemitones) % 12.0 + 12.0) % 12.0
            val pc0 = floor(calSemi).toInt() % 12
            val pc1 = (pc0 + 1) % 12
            val w1 = (calSemi - floor(calSemi)).coerceIn(0.0, 1.0)
            val w0 = 1.0 - w1
            bassChroma[pc0] += bVal * w0
            bassChroma[pc1] += bVal * w1
            midChroma[pc0] += mVal * w0
            midChroma[pc1] += mVal * w1
        }

        val midSum = midChroma.sum()
        val bassSum = bassChroma.sum()
        if (midSum + bassSum <= 1e-6) {
            return SpectralKeyAndTexture(null, 0f, brightness, acousticEst, rmsEnergy)
        }

        val midNorm = DoubleArray(12) { if (midSum > 1e-6) midChroma[it] / midSum else 0.0 }
        val bassNorm = DoubleArray(12) { if (bassSum > 1e-6) bassChroma[it] / bassSum else 0.0 }
        val fusedChroma = DoubleArray(12) { i ->
            when {
                midSum > 1e-6 && bassSum > 1e-6 -> midNorm[i] * 0.72 + bassNorm[i] * 0.28
                midSum > 1e-6 -> midNorm[i]
                else -> bassNorm[i]
            }
        }

        var bestPc = 0
        var bestMinor = false
        var bestCorr = Double.NEGATIVE_INFINITY
        var secondCorr = Double.NEGATIVE_INFINITY

        for (pc in 0 until 12) {
            val relMinorPc = (pc + 9) % 12
            val relMajorPc = (pc + 3) % 12
            val maj3Energy = fusedChroma[(pc + 4) % 12]
            val min3Energy = fusedChroma[relMajorPc]

            // 1. Major candidate
            val ksMaj = pearsonRotated(fusedChroma, MAJOR_PROFILE, pc)
            val shMaj = pearsonRotated(fusedChroma, SHAATH_MAJOR, pc)
            val bassMaj = if (bassSum > 1e-6) ((bassNorm[pc] - bassNorm[relMinorPc]) * 0.22).coerceIn(-0.08, 0.08) else 0.0
            val thirdMaj = ((maj3Energy - min3Energy) * 0.35).coerceIn(-0.06, 0.06)
            val majorScore = ksMaj * 0.68 + shMaj * 0.32 + bassMaj + thirdMaj
            if (majorScore > bestCorr) {
                secondCorr = bestCorr
                bestCorr = majorScore
                bestPc = pc
                bestMinor = false
            } else if (majorScore > secondCorr) {
                secondCorr = majorScore
            }

            // 2. Minor candidate
            val ksMin = pearsonRotated(fusedChroma, MINOR_PROFILE, pc)
            val shMin = pearsonRotated(fusedChroma, SHAATH_MINOR, pc)
            val bassMin = if (bassSum > 1e-6) ((bassNorm[pc] - bassNorm[relMajorPc]) * 0.22).coerceIn(-0.08, 0.08) else 0.0
            val thirdMin = ((min3Energy - maj3Energy) * 0.35).coerceIn(-0.06, 0.06)
            val minorScore = ksMin * 0.68 + shMin * 0.32 + bassMin + thirdMin
            if (minorScore > bestCorr) {
                secondCorr = bestCorr
                bestCorr = minorScore
                bestPc = pc
                bestMinor = true
            } else if (minorScore > secondCorr) {
                secondCorr = minorScore
            }
        }

        if (bestCorr < 0.24) {
            return SpectralKeyAndTexture(null, 0f, brightness, acousticEst, rmsEnergy)
        }
        val margin = ((bestCorr - max(0.0, secondCorr)) * 3.0 + bestCorr * 0.4).toFloat().coerceIn(0f, 1f)
        return SpectralKeyAndTexture(
            keyInfo = MusicalKeyInfo.fromPitchAndMode(bestPc, bestMinor),
            keyConfidence = margin,
            brightness = brightness,
            acousticness = acousticEst,
            rmsEnergy = rmsEnergy
        )
    }

    private fun pearsonRotated(chroma: DoubleArray, profile: DoubleArray, tonicPc: Int): Double {
        var meanC = 0.0
        var meanP = 0.0
        for (i in 0 until 12) {
            meanC += chroma[(tonicPc + i) % 12]
            meanP += profile[i]
        }
        meanC /= 12.0
        meanP /= 12.0

        var num = 0.0
        var denC = 0.0
        var denP = 0.0
        for (i in 0 until 12) {
            val dc = chroma[(tonicPc + i) % 12] - meanC
            val dp = profile[i] - meanP
            num += dc * dp
            denC += dc * dc
            denP += dp * dp
        }
        val denom = sqrt(denC * denP)
        return if (denom > 1e-9) num / denom else 0.0
    }
}
