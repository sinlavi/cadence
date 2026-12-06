package com.example.player

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.core.util.TextNormalizer
import com.example.data.db.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

@Serializable
enum class WhiteNoiseLayerId(
    val title: String,
    val subtitle: String,
    val category: String
) {
    WHITE("White Noise", "Full-spectrum bright static mask", "Spectrum"),
    PINK("Pink Noise", "Balanced 1/f natural octave warmth", "Spectrum"),
    BROWN("Brown Noise", "Deep low-rumble bass blanket", "Spectrum"),
    RAIN("Soft Rain", "Gentle droplet patter + steady downpour", "Nature"),
    OCEAN("Ocean Surf", "Slow rolling coastal tide swells", "Nature"),
    BREEZE("Night Breeze", "Filtered canopy wind whisper", "Nature"),
    FAN("Cabin Fan", "Steady aerodynamic box-fan hum", "Mechanical"),
    DRONE("Warm Sub Drone", "Deep 108Hz harmonic sleep pad", "Harmonic")
}

@Serializable
data class WhiteNoiseConfig(
    val presetName: String = "Deep Sleep",
    val layers: Map<WhiteNoiseLayerId, Float> = mapOf(
        WhiteNoiseLayerId.BROWN to 0.70f,
        WhiteNoiseLayerId.PINK to 0.35f,
        WhiteNoiseLayerId.RAIN to 0.25f
    ),
    val warmthCutoff: Float = 0.62f, // 0f = very warm/dark, 1f = full bright spectrum
    val modulationDepth: Float = 0.18f, // slow breathing swell depth
    val masterGain: Float = 0.85f,
    val loopDurationSec: Int = 24
)

@Serializable
data class WhiteNoisePreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val config: WhiteNoiseConfig,
    val isCustom: Boolean = false
)

object WhiteNoiseEngine {
    const val PREVIEW_TRACK_ID = -9001L
    const val SAMPLE_RATE = 44100
    const val CHANNELS = 2

    val BuiltInPresets: List<WhiteNoisePreset> = listOf(
        WhiteNoisePreset(
            id = "deep_sleep",
            name = "Deep Sleep",
            subtitle = "Rich brown rumble + gentle pink cushion",
            config = WhiteNoiseConfig(
                presetName = "Deep Sleep",
                layers = mapOf(
                    WhiteNoiseLayerId.BROWN to 0.78f,
                    WhiteNoiseLayerId.PINK to 0.32f,
                    WhiteNoiseLayerId.DRONE to 0.18f
                ),
                warmthCutoff = 0.42f,
                modulationDepth = 0.15f,
                masterGain = 0.85f
            )
        ),
        WhiteNoisePreset(
            id = "rainy_night",
            name = "Rainy Night",
            subtitle = "Steady rain patter + warm distant thunder floor",
            config = WhiteNoiseConfig(
                presetName = "Rainy Night",
                layers = mapOf(
                    WhiteNoiseLayerId.RAIN to 0.80f,
                    WhiteNoiseLayerId.BROWN to 0.36f,
                    WhiteNoiseLayerId.BREEZE to 0.24f
                ),
                warmthCutoff = 0.68f,
                modulationDepth = 0.22f,
                masterGain = 0.86f
            )
        ),
        WhiteNoisePreset(
            id = "ocean_drift",
            name = "Ocean Drift",
            subtitle = "Slow coastal surf swells + evening air",
            config = WhiteNoiseConfig(
                presetName = "Ocean Drift",
                layers = mapOf(
                    WhiteNoiseLayerId.OCEAN to 0.82f,
                    WhiteNoiseLayerId.PINK to 0.28f,
                    WhiteNoiseLayerId.BREEZE to 0.22f
                ),
                warmthCutoff = 0.56f,
                modulationDepth = 0.32f,
                masterGain = 0.86f
            )
        ),
        WhiteNoisePreset(
            id = "cabin_fan",
            name = "Cabin Fan",
            subtitle = "Steady low-hum fan + smooth brown airflow",
            config = WhiteNoiseConfig(
                presetName = "Cabin Fan",
                layers = mapOf(
                    WhiteNoiseLayerId.FAN to 0.82f,
                    WhiteNoiseLayerId.BROWN to 0.44f
                ),
                warmthCutoff = 0.48f,
                modulationDepth = 0.06f,
                masterGain = 0.85f
            )
        ),
        WhiteNoisePreset(
            id = "focus_pink",
            name = "Focus Shield",
            subtitle = "Crisp pink + subtle white speech masking",
            config = WhiteNoiseConfig(
                presetName = "Focus Shield",
                layers = mapOf(
                    WhiteNoiseLayerId.PINK to 0.68f,
                    WhiteNoiseLayerId.WHITE to 0.30f
                ),
                warmthCutoff = 0.78f,
                modulationDepth = 0.05f,
                masterGain = 0.80f
            )
        ),
        WhiteNoisePreset(
            id = "pure_white",
            name = "Pure White",
            subtitle = "Classic clean acoustic noise floor",
            config = WhiteNoiseConfig(
                presetName = "Pure White",
                layers = mapOf(
                    WhiteNoiseLayerId.WHITE to 0.75f
                ),
                warmthCutoff = 0.88f,
                modulationDepth = 0.0f,
                masterGain = 0.75f
            )
        )
    )

    fun hasActiveSound(config: WhiteNoiseConfig): Boolean =
        config.masterGain > 0.01f && config.layers.values.any { it > 0.01f }

    fun isWhiteNoiseTrack(track: TrackEntity?): Boolean {
        if (track == null) return false
        return track.id == PREVIEW_TRACK_ID ||
            track.customTags.contains("white_noise", ignoreCase = true) ||
            track.customTags.contains("cadence_loop", ignoreCase = true) ||
            track.folderName.equals("Cadence Loops", ignoreCase = true) ||
            track.folderPath.endsWith("/Cadence Loops", ignoreCase = true) ||
            (track.artist.equals("Cadence Ambient", ignoreCase = true) &&
                (track.album.equals("White Noise Studio", ignoreCase = true) ||
                    track.album.equals("Cadence Loops", ignoreCase = true))) ||
            track.genre.equals("Ambient Loop", ignoreCase = true)
    }

    /**
     * Synthesizes a seamless loopable WAV preview in app cache and returns a transient TrackEntity
     * ready to be played through Cadence's Media3 pipeline with RepeatModeOption.ONE.
     */
    suspend fun renderPreviewTrack(
        context: Context,
        config: WhiteNoiseConfig
    ): TrackEntity = withContext(Dispatchers.Default) {
        val dir = File(context.cacheDir, "white_noise").apply { mkdirs() }
        // Clean previous preview files so cache stays tiny
        dir.listFiles()?.filter { it.name.startsWith("preview_") }?.forEach { runCatching { it.delete() } }
        val file = File(dir, "preview_${System.currentTimeMillis()}.wav")
        val durationSec = config.loopDurationSec.coerceIn(12, 45)
        BufferedOutputStream(FileOutputStream(file), 32 * 1024).use { out ->
            writeSeamlessWavToStream(out, config, durationSec)
        }
        val durationMs = durationSec * 1000L
        val title = config.presetName.ifBlank { "White Noise Mix" }
        TrackEntity(
            id = PREVIEW_TRACK_ID,
            contentUri = Uri.fromFile(file).toString(),
            filePath = file.absolutePath,
            fileName = file.name,
            folderPath = dir.absolutePath,
            folderName = "White Noise",
            title = "$title (Loop)",
            artist = "Cadence Ambient",
            album = "White Noise Studio",
            genre = "Ambient Loop",
            durationMs = durationMs,
            fileSizeBytes = file.length(),
            dateAddedSec = System.currentTimeMillis() / 1000L,
            dateModifiedSec = System.currentTimeMillis() / 1000L,
            format = "WAV",
            codec = "PCM",
            bitrateKbps = 1411,
            sampleRateHz = SAMPLE_RATE,
            bitDepth = 16,
            channels = CHANNELS,
            hasEmbeddedArtwork = false,
            isAvailable = true
        )
    }

    /**
     * Saves a longer seamless loop WAV into Music/Cadence Loops via MediaStore (or legacy file + scanner)
     * and returns a TrackEntity ready for immediate insertion into Room so it appears in the Library.
     */
    suspend fun saveLoopTrackToLibrary(
        context: Context,
        config: WhiteNoiseConfig,
        customTitle: String
    ): Result<TrackEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanTitle = customTitle.trim().ifBlank {
                config.presetName.ifBlank { "White Noise Loop" }
            }
            val safeFileStem = cleanTitle.replace(Regex("[^a-zA-Z0-9._ -]"), "_").trim().ifBlank { "white_noise_loop" }
            val fileName = "${safeFileStem}_${System.currentTimeMillis() % 100000}.wav"
            val durationSec = 45
            val durationMs = durationSec * 1000L
            val nowSec = System.currentTimeMillis() / 1000L

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val relPath = "${Environment.DIRECTORY_MUSIC}/Cadence Loops"
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Audio.Media.MIME_TYPE, "audio/wav")
                    put(MediaStore.Audio.Media.TITLE, cleanTitle)
                    put(MediaStore.Audio.Media.ARTIST, "Cadence Ambient")
                    put(MediaStore.Audio.Media.ALBUM, "Cadence Loops")
                    put(MediaStore.Audio.Media.IS_MUSIC, 1)
                    put(MediaStore.Audio.Media.DURATION, durationMs)
                    put(MediaStore.Audio.Media.RELATIVE_PATH, relPath)
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val itemUri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create MediaStore entry for loop track")
                try {
                    resolver.openOutputStream(itemUri)?.use { rawOut ->
                        BufferedOutputStream(rawOut, 32 * 1024).use { buffered ->
                            writeSeamlessWavToStream(buffered, config, durationSec)
                        }
                    } ?: error("Failed to open output stream for loop track")

                    val updateValues = ContentValues().apply {
                        put(MediaStore.Audio.Media.IS_PENDING, 0)
                    }
                    resolver.update(itemUri, updateValues, null, null)
                } catch (e: Throwable) {
                    runCatching { resolver.delete(itemUri, null, null) }
                    throw e
                }

                var sizeBytes = 0L
                var mediaStoreId: Long? = null
                resolver.query(
                    itemUri,
                    arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.SIZE),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        mediaStoreId = cursor.getLong(0)
                        sizeBytes = cursor.getLong(1)
                    }
                }
                if (sizeBytes <= 0L) {
                    sizeBytes = 44L + durationSec.toLong() * SAMPLE_RATE * CHANNELS * 2L
                }

                val norm = TextNormalizer.normalizeForSearch("$cleanTitle Cadence Ambient Cadence Loops Ambient Loop")
                TrackEntity(
                    mediaStoreId = mediaStoreId,
                    contentUri = itemUri.toString(),
                    filePath = "$relPath/$fileName",
                    fileName = fileName,
                    folderPath = relPath,
                    folderName = "Cadence Loops",
                    title = cleanTitle,
                    artist = "Cadence Ambient",
                    album = "Cadence Loops",
                    albumArtist = "Cadence Ambient",
                    genre = "Ambient Loop",
                    customTags = "loop,white_noise,ambient",
                    durationMs = durationMs,
                    fileSizeBytes = sizeBytes,
                    dateAddedSec = nowSec,
                    dateModifiedSec = nowSec,
                    format = "WAV",
                    codec = "PCM",
                    bitrateKbps = 1411,
                    sampleRateHz = SAMPLE_RATE,
                    bitDepth = 16,
                    channels = CHANNELS,
                    normalizedSearch = norm,
                    isAvailable = true,
                    lastScannedAt = System.currentTimeMillis()
                )
            } else {
                @Suppress("DEPRECATION")
                val musicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
                val targetDir = File(musicDir, "Cadence Loops").apply { mkdirs() }
                val targetFile = File(targetDir, fileName)
                BufferedOutputStream(FileOutputStream(targetFile), 32 * 1024).use { out ->
                    writeSeamlessWavToStream(out, config, durationSec)
                }
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(targetFile.absolutePath),
                    arrayOf("audio/wav"),
                    null
                )
                val uri = Uri.fromFile(targetFile).toString()
                val norm = TextNormalizer.normalizeForSearch("$cleanTitle Cadence Ambient Cadence Loops Ambient Loop")
                TrackEntity(
                    contentUri = uri,
                    filePath = targetFile.absolutePath,
                    fileName = fileName,
                    folderPath = targetDir.absolutePath,
                    folderName = "Cadence Loops",
                    title = cleanTitle,
                    artist = "Cadence Ambient",
                    album = "Cadence Loops",
                    albumArtist = "Cadence Ambient",
                    genre = "Ambient Loop",
                    customTags = "loop,white_noise,ambient",
                    durationMs = durationMs,
                    fileSizeBytes = targetFile.length(),
                    dateAddedSec = nowSec,
                    dateModifiedSec = nowSec,
                    format = "WAV",
                    codec = "PCM",
                    bitrateKbps = 1411,
                    sampleRateHz = SAMPLE_RATE,
                    bitDepth = 16,
                    channels = CHANNELS,
                    normalizedSearch = norm,
                    isAvailable = true,
                    lastScannedAt = System.currentTimeMillis()
                )
            }
        }
    }

    private fun writeSeamlessWavToStream(
        out: OutputStream,
        config: WhiteNoiseConfig,
        durationSec: Int
    ) {
        val totalFrames = durationSec * SAMPLE_RATE
        val crossfadeFrames = (SAMPLE_RATE * 1.5f).toInt().coerceAtMost(totalFrames / 4)
        val genFrames = totalFrames + crossfadeFrames

        val left = FloatArray(genFrames)
        val right = FloatArray(genFrames)
        val rngL = Random(1337L + config.presetName.hashCode())
        val rngR = Random(7331L + config.layers.hashCode())

        val wWhite = (config.layers[WhiteNoiseLayerId.WHITE] ?: 0f).coerceIn(0f, 1f)
        val wPink = (config.layers[WhiteNoiseLayerId.PINK] ?: 0f).coerceIn(0f, 1f)
        val wBrown = (config.layers[WhiteNoiseLayerId.BROWN] ?: 0f).coerceIn(0f, 1f)
        val wRain = (config.layers[WhiteNoiseLayerId.RAIN] ?: 0f).coerceIn(0f, 1f)
        val wOcean = (config.layers[WhiteNoiseLayerId.OCEAN] ?: 0f).coerceIn(0f, 1f)
        val wBreeze = (config.layers[WhiteNoiseLayerId.BREEZE] ?: 0f).coerceIn(0f, 1f)
        val wFan = (config.layers[WhiteNoiseLayerId.FAN] ?: 0f).coerceIn(0f, 1f)
        val wDrone = (config.layers[WhiteNoiseLayerId.DRONE] ?: 0f).coerceIn(0f, 1f)

        // Paul Kellet pink filter state per channel
        var p0L = 0.0; var p1L = 0.0; var p2L = 0.0; var p3L = 0.0; var p4L = 0.0; var p5L = 0.0; var p6L = 0.0
        var p0R = 0.0; var p1R = 0.0; var p2R = 0.0; var p3R = 0.0; var p4R = 0.0; var p5R = 0.0; var p6R = 0.0

        // Brown integrator state
        var brL = 0.0
        var brR = 0.0

        // Breeze & Rain bandpass/smooth states
        var breezeLpL = 0.0; var breezeLp2L = 0.0
        var breezeLpR = 0.0; var breezeLp2R = 0.0
        var rainDropEnvL = 0.0
        var rainDropEnvR = 0.0

        // Fan phase
        val fanBaseFreq = 64.0
        val fanHarmFreq = 128.0
        val droneFreqL = 108.0
        val droneFreqR = 110.5 // gentle 2.5Hz binaural warmth

        // Loop-periodic modulation frequencies (integer cycles per durationSec!)
        val oceanCycles = (durationSec / 6).coerceAtLeast(2).toDouble()
        val oceanAngular = 2.0 * PI * oceanCycles / totalFrames.toDouble()
        val breezeCycles = (durationSec / 8).coerceAtLeast(2).toDouble()
        val breezeAngular = 2.0 * PI * breezeCycles / totalFrames.toDouble()
        val modCycles = (durationSec / 6).coerceAtLeast(2).toDouble()
        val modAngular = 2.0 * PI * modCycles / totalFrames.toDouble()

        // Global warmth low-pass coefficient
        val cutoffAlpha = (0.04 + 0.88 * config.warmthCutoff.coerceIn(0f, 1f)).coerceIn(0.04, 0.96)
        var masterLpL = 0.0
        var masterLpR = 0.0

        val masterScale = (config.masterGain.coerceIn(0f, 1.2f) * 0.52).toFloat()

        for (i in 0 until genFrames) {
            val uL = rngL.nextDouble() * 2.0 - 1.0
            val uR = rngR.nextDouble() * 2.0 - 1.0

            // Pink
            p0L = 0.99886 * p0L + uL * 0.0555179
            p1L = 0.99332 * p1L + uL * 0.0750759
            p2L = 0.96900 * p2L + uL * 0.1538520
            p3L = 0.86650 * p3L + uL * 0.3104856
            p4L = 0.55000 * p4L + uL * 0.5329522
            p5L = -0.7616 * p5L - uL * 0.0168980
            val pinkL = (p0L + p1L + p2L + p3L + p4L + p5L + p6L + uL * 0.5362) * 0.11
            p6L = uL * 0.115926

            p0R = 0.99886 * p0R + uR * 0.0555179
            p1R = 0.99332 * p1R + uR * 0.0750759
            p2R = 0.96900 * p2R + uR * 0.1538520
            p3R = 0.86650 * p3R + uR * 0.3104856
            p4R = 0.55000 * p4R + uR * 0.5329522
            p5R = -0.7616 * p5R - uR * 0.0168980
            val pinkR = (p0R + p1R + p2R + p3R + p4R + p5R + p6R + uR * 0.5362) * 0.11
            p6R = uR * 0.115926

            // Brown
            brL = (brL + 0.024 * uL) * 0.992
            brR = (brR + 0.024 * uR) * 0.992
            val brownL = brL * 2.9
            val brownR = brR * 2.9

            // Rain: crisp pink+white bed + subtle random droplet micro-transients
            if (rngL.nextInt(950) == 0) rainDropEnvL = 0.45 + rngL.nextDouble() * 0.55
            if (rngR.nextInt(950) == 0) rainDropEnvR = 0.45 + rngR.nextDouble() * 0.55
            rainDropEnvL *= 0.993
            rainDropEnvR *= 0.993
            val rainL = (pinkL * 0.72 + uL * 0.18) + (uL * rainDropEnvL * 0.42)
            val rainR = (pinkR * 0.72 + uR * 0.18) + (uR * rainDropEnvR * 0.42)

            // Ocean surf: periodic wave envelope modulating pink+brown surf wash
            val waveMod = 0.35 + 0.65 * (0.5 - 0.5 * cos(i * oceanAngular))
            val oceanL = (pinkL * 0.65 + brownL * 0.55) * waveMod
            val oceanR = (pinkR * 0.65 + brownR * 0.55) * waveMod

            // Breeze: double smoothed pink noise with slow periodic gust
            val gust = 0.52 + 0.48 * sin(i * breezeAngular)
            breezeLpL += 0.09 * (pinkL - breezeLpL)
            breezeLp2L += 0.09 * (breezeLpL - breezeLp2L)
            breezeLpR += 0.09 * (pinkR - breezeLpR)
            breezeLp2R += 0.09 * (breezeLpR - breezeLp2R)
            val breezeL = breezeLp2L * 1.65 * gust
            val breezeR = breezeLp2R * 1.65 * gust

            // Fan: smoothed air rush + harmonic motor hum
            val t = i.toDouble() / SAMPLE_RATE.toDouble()
            val fanMotor = 0.14 * sin(2.0 * PI * fanBaseFreq * t) + 0.07 * sin(2.0 * PI * fanHarmFreq * t)
            val fanL = brownL * 0.60 + pinkL * 0.25 + fanMotor
            val fanR = brownR * 0.60 + pinkR * 0.25 + fanMotor

            // Harmonic sub drone
            val droneL = (0.35 * sin(2.0 * PI * droneFreqL * t) + 0.14 * sin(2.0 * PI * droneFreqL * 1.5 * t))
            val droneR = (0.35 * sin(2.0 * PI * droneFreqR * t) + 0.14 * sin(2.0 * PI * droneFreqR * 1.5 * t))

            var mixL = uL * 0.42 * wWhite +
                pinkL * wPink +
                brownL * wBrown +
                rainL * wRain +
                oceanL * wOcean +
                breezeL * wBreeze +
                fanL * wFan +
                droneL * wDrone

            var mixR = uR * 0.42 * wWhite +
                pinkR * wPink +
                brownR * wBrown +
                rainR * wRain +
                oceanR * wOcean +
                breezeR * wBreeze +
                fanR * wFan +
                droneR * wDrone

            // Global warmth low-pass filter
            masterLpL += cutoffAlpha * (mixL - masterLpL)
            masterLpR += cutoffAlpha * (mixR - masterLpR)
            mixL = masterLpL
            mixR = masterLpR

            // Optional slow breathing modulation
            if (config.modulationDepth > 0.005f) {
                val depth = config.modulationDepth.coerceIn(0f, 0.7f).toDouble()
                val modGain = (1.0 - depth * 0.5) + (depth * 0.5) * cos(i * modAngular)
                mixL *= modGain
                mixR *= modGain
            }

            left[i] = (mixL * masterScale).toFloat()
            right[i] = (mixR * masterScale).toFloat()
        }

        // Seamless equal-power loop crossfade: blend tail [totalFrames..genFrames) into head [0..crossfadeFrames)
        for (k in 0 until crossfadeFrames) {
            val alpha = k.toFloat() / crossfadeFrames.toFloat()
            val fadeIn = sqrt(alpha)
            val fadeOut = sqrt(1f - alpha)
            left[k] = left[k] * fadeIn + left[totalFrames + k] * fadeOut
            right[k] = right[k] * fadeIn + right[totalFrames + k] * fadeOut
        }

        // Write 44-byte WAV header + 16-bit PCM interleaved frames
        val dataBytes = totalFrames.toLong() * CHANNELS * 2L
        writeWavHeader(out, dataBytes, SAMPLE_RATE, CHANNELS, 16)

        val buf = ByteArray(8192)
        var bIdx = 0
        for (i in 0 until totalFrames) {
            val lSample = (left[i].coerceIn(-0.98f, 0.98f) * 32767f).toInt().toShort()
            val rSample = (right[i].coerceIn(-0.98f, 0.98f) * 32767f).toInt().toShort()
            buf[bIdx++] = (lSample.toInt() and 0xFF).toByte()
            buf[bIdx++] = ((lSample.toInt() shr 8) and 0xFF).toByte()
            buf[bIdx++] = (rSample.toInt() and 0xFF).toByte()
            buf[bIdx++] = ((rSample.toInt() shr 8) and 0xFF).toByte()
            if (bIdx >= buf.size) {
                out.write(buf, 0, bIdx)
                bIdx = 0
            }
        }
        if (bIdx > 0) {
            out.write(buf, 0, bIdx)
        }
        out.flush()
    }

    private fun writeWavHeader(
        out: OutputStream,
        totalAudioLen: Long,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ) {
        val totalDataLen = totalAudioLen + 36L
        val byteRate = sampleRate.toLong() * channels * bitsPerSample / 8L
        val blockAlign = (channels * bitsPerSample / 8).toShort()
        val header = ByteArray(44)
        // RIFF
        header[0] = 'R'.code.toByte(); header[1] = 'I'.code.toByte(); header[2] = 'F'.code.toByte(); header[3] = 'F'.code.toByte()
        writeIntLE(header, 4, totalDataLen.toInt())
        header[8] = 'W'.code.toByte(); header[9] = 'A'.code.toByte(); header[10] = 'V'.code.toByte(); header[11] = 'E'.code.toByte()
        // fmt
        header[12] = 'f'.code.toByte(); header[13] = 'm'.code.toByte(); header[14] = 't'.code.toByte(); header[15] = ' '.code.toByte()
        writeIntLE(header, 16, 16)
        writeShortLE(header, 20, 1) // PCM
        writeShortLE(header, 22, channels.toShort())
        writeIntLE(header, 24, sampleRate)
        writeIntLE(header, 28, byteRate.toInt())
        writeShortLE(header, 32, blockAlign)
        writeShortLE(header, 34, bitsPerSample.toShort())
        // data
        header[36] = 'd'.code.toByte(); header[37] = 'a'.code.toByte(); header[38] = 't'.code.toByte(); header[39] = 'a'.code.toByte()
        writeIntLE(header, 40, totalAudioLen.toInt())
        out.write(header, 0, 44)
    }

    private fun writeIntLE(dst: ByteArray, offset: Int, v: Int) {
        dst[offset] = (v and 0xFF).toByte()
        dst[offset + 1] = ((v shr 8) and 0xFF).toByte()
        dst[offset + 2] = ((v shr 16) and 0xFF).toByte()
        dst[offset + 3] = ((v shr 24) and 0xFF).toByte()
    }

    private fun writeShortLE(dst: ByteArray, offset: Int, v: Short) {
        dst[offset] = (v.toInt() and 0xFF).toByte()
        dst[offset + 1] = ((v.toInt() shr 8) and 0xFF).toByte()
    }
}
