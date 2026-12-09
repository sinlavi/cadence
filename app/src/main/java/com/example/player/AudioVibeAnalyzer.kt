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
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class AudioSignalAnalysis(
    val bpm: Int,
    val musicalKey: String,
    val keyInfo: MusicalKeyInfo?,
    val confidence: Float
)

/**
 * Pure-Kotlin + MediaCodec offline DSP analyzer for estimating tempo (BPM) and musical key
 * (Krumhansl-Schmuckler chromagram correlation) from a ~18s mid-track PCM window.
 */
object AudioVibeAnalyzer {

    private const val TARGET_RATE = 11025
    private const val MAX_ANALYZE_SECONDS = 18
    private const val MAX_MONO_SAMPLES = TARGET_RATE * MAX_ANALYZE_SECONDS

    // Krumhansl-Schmuckler key-finding profiles (C = index 0)
    private val MAJOR_PROFILE = doubleArrayOf(
        6.35, 2.23, 3.48, 2.33, 4.38, 4.09, 2.52, 5.19, 2.39, 3.66, 2.29, 2.88
    )
    private val MINOR_PROFILE = doubleArrayOf(
        6.33, 2.68, 3.52, 5.38, 2.60, 3.53, 2.54, 4.75, 3.98, 2.69, 3.34, 3.17
    )

    suspend fun analyzeTrackAudio(
        context: Context,
        track: TrackEntity
    ): AudioSignalAnalysis? = withContext(Dispatchers.IO) {
        if (track.isDemoTrack() || WhiteNoiseEngine.isWhiteNoiseTrack(track)) return@withContext null
        val uri = runCatching { Uri.parse(track.contentUri) }.getOrNull() ?: return@withContext null
        val decoded = decodeExcerptToMono11k(context, uri, track.filePath, track.durationMs)
            ?: return@withContext null
        val (samples, sampleRate) = decoded
        if (samples.size < sampleRate * 3) return@withContext null
        val analysis = estimateBpmAndKeyFromMonoPcm(samples, sampleRate)
        if (analysis.bpm <= 0 && analysis.musicalKey.isBlank()) null else analysis
    }

    private fun decodeExcerptToMono11k(
        context: Context,
        uri: Uri,
        filePath: String,
        durationMs: Long
    ): Pair<FloatArray, Int>? {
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
            // Jump past quiet intros (~28% into the track, capped for short files)
            if (fmtDurationUs > 28_000_000L) {
                val seekUs = (fmtDurationUs * 0.28).toLong()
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

            while (!outputDone && outCount < MAX_MONO_SAMPLES && emptySpin < 160) {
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
                    outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        emptySpin++
                    }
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
            buffer.copyOf(outCount) to effectiveRate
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

    /**
     * Pure-Kotlin BPM + Krumhansl-Schmuckler Musical Key estimator over mono PCM [samples].
     * Exposed internally for deterministic JVM unit testing on synthetic waveforms.
     */
    fun estimateBpmAndKeyFromMonoPcm(
        samples: FloatArray,
        sampleRate: Int = TARGET_RATE
    ): AudioSignalAnalysis {
        if (samples.size < sampleRate * 2 || sampleRate <= 0) {
            return AudioSignalAnalysis(0, "", null, 0f)
        }

        val (bpm, bpmConf) = estimateBpm(samples, sampleRate)
        val (keyInfo, keyConf) = estimateMusicalKey(samples, sampleRate)
        val combinedConf = ((bpmConf * 0.55f) + (keyConf * 0.45f)).coerceIn(0f, 1f)

        return AudioSignalAnalysis(
            bpm = bpm,
            musicalKey = keyInfo?.standardLabel.orEmpty(),
            keyInfo = keyInfo,
            confidence = combinedConf
        )
    }

    private fun estimateBpm(samples: FloatArray, sampleRate: Int): Pair<Int, Float> {
        val frameSize = 256
        val hop = 128
        if (samples.size < frameSize + hop * 8) return 0 to 0f

        val numFrames = (samples.size - frameSize) / hop
        if (numFrames < 32) return 0 to 0f

        // 1. Sub-bass emphasis IIR + full-band energy onset flux
        val bassAlpha = (2.0 * PI * 180.0 / sampleRate).toFloat().coerceIn(0.01f, 0.45f)
        val rawFlux = FloatArray(numFrames)
        var prevFullEnergy = 0f
        var prevBassEnergy = 0f
        var lpState = 0f

        for (f in 0 until numFrames) {
            val start = f * hop
            var fullSum = 0f
            var bassSum = 0f
            for (i in 0 until frameSize) {
                val x = samples[start + i]
                lpState += bassAlpha * (x - lpState)
                fullSum += x * x
                bassSum += lpState * lpState
            }
            val fullE = sqrt(fullSum / frameSize)
            val bassE = sqrt(bassSum / frameSize)
            val fullDiff = max(0f, fullE - prevFullEnergy)
            val bassDiff = max(0f, bassE - prevBassEnergy)
            rawFlux[f] = bassDiff * 1.45f + fullDiff * 0.65f
            prevFullEnergy = fullE
            prevBassEnergy = bassE
        }

        // 2. Adaptive moving mean subtraction so steady sustain doesn't smear peaks
        val env = FloatArray(numFrames)
        val winHalf = 10
        var maxEnv = 0f
        for (i in 0 until numFrames) {
            val lo = max(0, i - winHalf)
            val hi = min(numFrames - 1, i + winHalf)
            var sum = 0f
            for (j in lo..hi) sum += rawFlux[j]
            val localMean = sum / (hi - lo + 1)
            val v = max(0f, rawFlux[i] - localMean * 0.92f)
            env[i] = v
            if (v > maxEnv) maxEnv = v
        }
        if (maxEnv <= 1e-5f) return 0 to 0f

        // 3. Normalized autocorrelation across BPM lags [58 .. 188]
        val frameRate = sampleRate.toDouble() / hop.toDouble()
        val minLag = max(4, (frameRate * 60.0 / 192.0).roundToInt())
        val maxLag = min(numFrames / 2, (frameRate * 60.0 / 56.0).roundToInt())
        if (maxLag <= minLag + 2) return 0 to 0f

        val acf = DoubleArray(maxLag * 2 + 2)
        for (lag in 1 until min(acf.size, numFrames / 2)) {
            var num = 0.0
            var denomA = 0.0
            var denomB = 0.0
            val count = numFrames - lag
            for (i in 0 until count) {
                val a = env[i].toDouble()
                val b = env[i + lag].toDouble()
                num += a * b
                denomA += a * a
                denomB += b * b
            }
            val denom = sqrt(denomA * denomB)
            acf[lag] = if (denom > 1e-9) num / denom else 0.0
        }

        // 4. Harmonic comb scoring + gentle perceptual tempo prior around ~118 BPM
        var bestLag = minLag
        var bestScore = Double.NEGATIVE_INFINITY
        var totalPeakSum = 0.0
        var countLags = 0

        for (lag in minLag..maxLag) {
            val candidateBpm = (frameRate * 60.0) / lag.toDouble()
            // Gaussian tempo preference centered at 118 BPM (sigma = 46 BPM) to prevent octave errors
            val logDist = ln(candidateBpm / 118.0) / ln(2.0)
            val tempoPrior = exp(-(logDist * logDist) / (2.0 * 0.56 * 0.56))

            val doubleLag = lag * 2
            val halfLag = lag / 2
            val comb = acf[lag] +
                (if (doubleLag < acf.size) 0.45 * acf[doubleLag] else 0.0) +
                (if (halfLag >= 4) 0.30 * acf[halfLag] else 0.0)

            val weighted = comb * (0.65 + 0.35 * tempoPrior)
            totalPeakSum += max(0.0, weighted)
            countLags++
            if (weighted > bestScore) {
                bestScore = weighted
                bestLag = lag
            }
        }

        if (bestScore <= 0.12) return 0 to 0f

        // Parabolic sub-frame lag interpolation for cleaner integer BPM rounding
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
        return estBpm to clarity
    }

    private fun estimateMusicalKey(samples: FloatArray, sampleRate: Int): Pair<MusicalKeyInfo?, Float> {
        val windowSize = 1024
        if (samples.size < windowSize) return null to 0f

        val maxWindows = 64
        val step = max(windowSize / 2, (samples.size - windowSize) / maxWindows)
        val chroma = DoubleArray(12)

        // Evaluate 36 note frequencies across C3..B5 (midi 48..83)
        val minMidi = 48
        val maxMidi = 83
        val coeffs = DoubleArray(maxMidi - minMidi + 1)
        val validPitch = BooleanArray(maxMidi - minMidi + 1)
        val nyquistLimit = sampleRate * 0.45

        for (idx in coeffs.indices) {
            val midi = minMidi + idx
            val freq = 440.0 * 2.0.pow((midi - 69) / 12.0)
            if (freq in 65.0..nyquistLimit) {
                val omega = 2.0 * PI * freq / sampleRate.toDouble()
                coeffs[idx] = 2.0 * cos(omega)
                validPitch[idx] = true
            }
        }

        // Precompute Hann window
        val hann = DoubleArray(windowSize) { i ->
            0.5 * (1.0 - cos(2.0 * PI * i / (windowSize - 1)))
        }

        var pos = 0
        var windowsDone = 0
        while (pos + windowSize <= samples.size && windowsDone < maxWindows) {
            for (idx in coeffs.indices) {
                if (!validPitch[idx]) continue
                val coeff = coeffs[idx]
                var q0: Double
                var q1 = 0.0
                var q2 = 0.0
                for (i in 0 until windowSize) {
                    val x = samples[pos + i].toDouble() * hann[i]
                    q0 = coeff * q1 - q2 + x
                    q2 = q1
                    q1 = q0
                }
                val power = max(0.0, q1 * q1 + q2 * q2 - q1 * q2 * coeff)
                val pitchClass = (minMidi + idx) % 12
                chroma[pitchClass] += sqrt(power)
            }
            pos += step
            windowsDone++
        }

        val chromaSum = chroma.sum()
        if (chromaSum <= 1e-6) return null to 0f

        var bestPc = 0
        var bestMinor = false
        var bestCorr = Double.NEGATIVE_INFINITY
        var secondCorr = Double.NEGATIVE_INFINITY

        for (pc in 0 until 12) {
            val majorCorr = pearsonRotated(chroma, MAJOR_PROFILE, pc)
            if (majorCorr > bestCorr) {
                secondCorr = bestCorr
                bestCorr = majorCorr
                bestPc = pc
                bestMinor = false
            } else if (majorCorr > secondCorr) {
                secondCorr = majorCorr
            }

            val minorCorr = pearsonRotated(chroma, MINOR_PROFILE, pc)
            if (minorCorr > bestCorr) {
                secondCorr = bestCorr
                bestCorr = minorCorr
                bestPc = pc
                bestMinor = true
            } else if (minorCorr > secondCorr) {
                secondCorr = minorCorr
            }
        }

        if (bestCorr < 0.25) return null to 0f
        val margin = ((bestCorr - max(0.0, secondCorr)) * 3.0 + bestCorr * 0.4).toFloat().coerceIn(0f, 1f)
        return MusicalKeyInfo.fromPitchAndMode(bestPc, bestMinor) to margin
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
