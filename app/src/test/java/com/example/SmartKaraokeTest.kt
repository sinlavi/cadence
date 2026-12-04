package com.example

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.test.core.app.ApplicationProvider
import androidx.compose.ui.test.assertIsNotEnabled
import com.example.core.model.KaraokeAiModelSpec
import com.example.core.model.KaraokeAiModels
import com.example.core.model.KaraokePreset
import com.example.core.model.KaraokeUnloadedSegmentMode
import com.example.core.model.KaraokeVocalMethod
import com.example.core.model.LrcLine
import com.example.core.model.LrcWord
import com.example.core.model.ThemeConfig
import com.example.data.db.TrackEntity
import com.example.data.lyrics.LyricsSyncEngine
import com.example.data.preferences.AppSettingsSnapshot
import com.example.player.DownloadedModelInfo
import com.example.player.InstrumentalExportEvent
import com.example.player.KaraokeAudioProcessor
import com.example.player.KaraokeModelManager
import com.example.player.LiveNeuralStemSession
import com.example.player.MdxNetStft
import com.example.player.MixedRadixFft
import com.example.player.ModelDownloadStatus
import com.example.player.NeuralSeparationState
import com.example.player.PlaybackProgressState
import com.example.player.ResolvedMdxModelConfig
import com.example.ui.components.CreatePlaylistDialog
import com.example.ui.components.KaraokeControlsDialog
import com.example.ui.components.KaraokeQuickStrip
import com.example.ui.components.PersistentMiniPlayer
import com.example.ui.components.PlaylistTrackPickerScreen
import com.example.ui.components.SmartKaraokeControlsBody
import com.example.ui.navigation.CadenceRoute
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.LyricCardShareDialog
import com.example.ui.screens.ToolsHubScreen
import com.example.ui.screens.VocalRemoverFileExtractorTab
import com.example.ui.screens.VocalRemoverPlayerCard
import com.example.ui.screens.VocalRemoverScreen
import com.example.ui.theme.CadenceTheme
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import okhttp3.OkHttpClient
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SmartKaraokeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun generateStereoSinePcm16(
        freqHz: Double,
        sampleRate: Int = 44_100,
        numFrames: Int = 4_410,
        amplitude: Float = 0.5f,
        invertRight: Boolean = false
    ): ByteBuffer {
        val buf = ByteBuffer.allocateDirect(numFrames * 4).order(ByteOrder.nativeOrder())
        for (i in 0 until numFrames) {
            val sample = (sin(2.0 * PI * freqHz * i / sampleRate) * amplitude).toFloat()
            val sL = (sample * 32767f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            val sR = ((if (invertRight) -sample else sample) * 32767f)
                .toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            buf.putShort(sL)
            buf.putShort(sR)
        }
        buf.flip()
        return buf
    }

    private fun generateMonoSinePcm16(
        freqHz: Double,
        sampleRate: Int = 44_100,
        numFrames: Int = 4_410,
        amplitude: Float = 0.5f
    ): ByteBuffer {
        val buf = ByteBuffer.allocateDirect(numFrames * 2).order(ByteOrder.nativeOrder())
        for (i in 0 until numFrames) {
            val sample = (sin(2.0 * PI * freqHz * i / sampleRate) * amplitude).toFloat()
            val s = (sample * 32767f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            buf.putShort(s)
        }
        buf.flip()
        return buf
    }

    private fun generateStereoSinePcm24(
        freqHz: Double,
        sampleRate: Int = 44_100,
        numFrames: Int = 4_410,
        amplitude: Float = 0.5f
    ): ByteBuffer {
        val buf = ByteBuffer.allocateDirect(numFrames * 6).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until numFrames) {
            val sample = (sin(2.0 * PI * freqHz * i / sampleRate) * amplitude).toFloat()
            val raw = (sample * 8388607f).toInt().coerceIn(-8388608, 8388607)
            repeat(2) {
                buf.put((raw and 0xFF).toByte())
                buf.put(((raw shr 8) and 0xFF).toByte())
                buf.put(((raw shr 16) and 0xFF).toByte())
            }
        }
        buf.flip()
        return buf
    }

    private fun generateStereoSinePcm32(
        freqHz: Double,
        sampleRate: Int = 44_100,
        numFrames: Int = 4_410,
        amplitude: Float = 0.5f
    ): ByteBuffer {
        val buf = ByteBuffer.allocateDirect(numFrames * 8).order(ByteOrder.nativeOrder())
        for (i in 0 until numFrames) {
            val sample = sin(2.0 * PI * freqHz * i / sampleRate) * amplitude
            val raw = (sample * 2147483647.0).toLong().coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()
            buf.putInt(raw)
            buf.putInt(raw)
        }
        buf.flip()
        return buf
    }

    private fun generateStereoSinePcmFloat(
        freqHz: Double,
        sampleRate: Int = 44_100,
        numFrames: Int = 2_048,
        amplitude: Float = 0.45f,
        invertRight: Boolean = false
    ): ByteBuffer {
        val buf = ByteBuffer.allocateDirect(numFrames * 8).order(ByteOrder.nativeOrder())
        for (i in 0 until numFrames) {
            val sample = (sin(2.0 * PI * freqHz * i / sampleRate) * amplitude).toFloat()
            buf.putFloat(sample)
            buf.putFloat(if (invertRight) -sample else sample)
        }
        buf.flip()
        return buf
    }

    private fun rmsPcm16(buf: ByteBuffer, skipFrames: Int = 0): Double {
        val dup = buf.duplicate().order(ByteOrder.nativeOrder())
        var sumSq = 0.0
        var count = 0
        var frame = 0
        while (dup.remaining() >= 4) {
            val l = dup.short.toDouble() / 32768.0
            val r = dup.short.toDouble() / 32768.0
            if (frame >= skipFrames) {
                sumSq += (l * l + r * r) * 0.5
                count++
            }
            frame++
        }
        return if (count == 0) 0.0 else sqrt(sumSq / count)
    }

    private fun rmsMonoPcm16(buf: ByteBuffer, skipFrames: Int = 0): Double {
        val dup = buf.duplicate().order(ByteOrder.nativeOrder())
        var sumSq = 0.0
        var count = 0
        var frame = 0
        while (dup.remaining() >= 2) {
            val s = dup.short.toDouble() / 32768.0
            if (frame >= skipFrames) {
                sumSq += s * s
                count++
            }
            frame++
        }
        return if (count == 0) 0.0 else sqrt(sumSq / count)
    }

    private fun rmsPcm24(buf: ByteBuffer, skipFrames: Int = 0): Double {
        val dup = buf.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        var sumSq = 0.0
        var count = 0
        var frame = 0
        while (dup.remaining() >= 6) {
            val readSample = {
                val b0 = dup.get().toInt() and 0xFF
                val b1 = dup.get().toInt() and 0xFF
                val b2 = dup.get().toInt()
                ((b2 shl 16) or (b1 shl 8) or b0).toDouble() / 8388608.0
            }
            val l = readSample()
            val r = readSample()
            if (frame >= skipFrames) {
                sumSq += (l * l + r * r) * 0.5
                count++
            }
            frame++
        }
        return if (count == 0) 0.0 else sqrt(sumSq / count)
    }

    private fun rmsPcm32(buf: ByteBuffer, skipFrames: Int = 0): Double {
        val dup = buf.duplicate().order(ByteOrder.nativeOrder())
        var sumSq = 0.0
        var count = 0
        var frame = 0
        while (dup.remaining() >= 8) {
            val l = dup.int.toDouble() / 2147483648.0
            val r = dup.int.toDouble() / 2147483648.0
            if (frame >= skipFrames) {
                sumSq += (l * l + r * r) * 0.5
                count++
            }
            frame++
        }
        return if (count == 0) 0.0 else sqrt(sumSq / count)
    }

    @Test
    fun `karaoke vocal method is single-mode AI_MODEL and legacy json falls back safely`() {
        assertEquals(listOf(KaraokeVocalMethod.AI_MODEL), KaraokeVocalMethod.entries)
        val decodedSpectral = Json.decodeFromString<KaraokeVocalMethod>("\"SPECTRAL_AI\"")
        val decodedDsp = Json.decodeFromString<KaraokeVocalMethod>("\"SMART_DSP\"")
        val decodedUnknown = Json.decodeFromString<KaraokeVocalMethod>("\"LEGACY_MODE\"")
        assertEquals(KaraokeVocalMethod.AI_MODEL, decodedSpectral)
        assertEquals(KaraokeVocalMethod.AI_MODEL, decodedDsp)
        assertEquals(KaraokeVocalMethod.AI_MODEL, decodedUnknown)
        assertEquals("\"AI_MODEL\"", Json.encodeToString(KaraokeVocalMethod.AI_MODEL))
    }

    @Test
    fun `karaoke processor pass-through preserves bit-exact PCM16, PCM24, PCM32, Mono, and Float when disabled`() {
        val processor16 = KaraokeAudioProcessor()
        processor16.setConfig(karaokeEnabled = false, reduction = 0.92f)
        processor16.configure(AudioProcessor.AudioFormat(44_100, 2, C.ENCODING_PCM_16BIT))
        processor16.flush()

        val input16 = generateStereoSinePcm16(freqHz = 1000.0, numFrames = 1024)
        val expected16 = input16.duplicate().order(ByteOrder.nativeOrder())
        processor16.queueInput(input16)
        val out16 = processor16.getOutput().order(ByteOrder.nativeOrder())
        assertEquals(expected16.remaining(), out16.remaining())
        while (expected16.hasRemaining()) {
            assertEquals(expected16.short, out16.short)
        }

        val proc24Off = KaraokeAudioProcessor()
        proc24Off.setConfig(karaokeEnabled = false, reduction = 0.92f)
        proc24Off.configure(AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_24BIT))
        proc24Off.flush()
        val in24Off = generateStereoSinePcm24(freqHz = 1000.0, sampleRate = 48_000, numFrames = 1_024)
        val exp24Off = in24Off.duplicate()
        proc24Off.queueInput(in24Off)
        val out24Off = proc24Off.getOutput()
        assertEquals(exp24Off.remaining(), out24Off.remaining())
        while (exp24Off.hasRemaining()) {
            assertEquals(exp24Off.get(), out24Off.get())
        }

        val proc32Off = KaraokeAudioProcessor()
        proc32Off.setConfig(karaokeEnabled = false, reduction = 0.92f)
        proc32Off.configure(AudioProcessor.AudioFormat(44_100, 2, C.ENCODING_PCM_32BIT))
        proc32Off.flush()
        val in32Off = generateStereoSinePcm32(freqHz = 1000.0, numFrames = 1_024)
        val exp32Off = in32Off.duplicate().order(ByteOrder.nativeOrder())
        proc32Off.queueInput(in32Off)
        val out32Off = proc32Off.getOutput().order(ByteOrder.nativeOrder())
        assertEquals(exp32Off.remaining(), out32Off.remaining())
        while (exp32Off.hasRemaining()) {
            assertEquals(exp32Off.int, out32Off.int)
        }

        val monoOff = KaraokeAudioProcessor()
        monoOff.setConfig(karaokeEnabled = false, reduction = 0.92f)
        monoOff.configure(AudioProcessor.AudioFormat(44_100, 1, C.ENCODING_PCM_16BIT))
        monoOff.flush()
        val inMonoOff = generateMonoSinePcm16(freqHz = 1000.0, numFrames = 1_024)
        val expMonoOff = inMonoOff.duplicate().order(ByteOrder.nativeOrder())
        monoOff.queueInput(inMonoOff)
        val outMonoOff = monoOff.getOutput().order(ByteOrder.nativeOrder())
        assertEquals(expMonoOff.remaining(), outMonoOff.remaining())
        while (expMonoOff.hasRemaining()) {
            assertEquals(expMonoOff.short, outMonoOff.short)
        }

        val processorF = KaraokeAudioProcessor()
        processorF.setConfig(karaokeEnabled = false, reduction = 0.92f)
        processorF.configure(AudioProcessor.AudioFormat(44_100, 2, C.ENCODING_PCM_FLOAT))
        processorF.flush()

        val inputF = generateStereoSinePcmFloat(freqHz = 1000.0, numFrames = 512)
        val expectedF = inputF.duplicate().order(ByteOrder.nativeOrder())
        processorF.queueInput(inputF)
        val outF = processorF.getOutput().order(ByteOrder.nativeOrder())
        assertEquals(expectedF.remaining(), outF.remaining())
        while (expectedF.hasRemaining()) {
            assertEquals(expectedF.float, outF.float, 0.0001f)
        }
    }

    @Test
    fun `karaoke processor ai stem mixing works across 24-bit, 32-bit, and mono pcm formats`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val mixFile = File.createTempFile("ai_fmt_mix", ".pcm", context.cacheDir)
        val instFile = File.createTempFile("ai_fmt_inst", ".pcm", context.cacheDir)
        try {
            val sr = 44_100
            val frames = 4_096
            val session = LiveNeuralStemSession(
                trackId = 55L,
                modelId = "UVR_MDXNET_1_9703",
                sampleRate = sr,
                chunkStepFrames = frames,
                estimatedFrames = frames.toLong(),
                mixPcmFile = mixFile,
                instPcmFile = instFile,
                deleteFilesOnRelease = true,
                precompletedAllChunks = false
            )
            val loudBytes = ByteArray(frames * 4).also { arr ->
                val bb = ByteBuffer.wrap(arr).order(ByteOrder.LITTLE_ENDIAN)
                repeat(frames) {
                    bb.putShort(16384)
                    bb.putShort(16384)
                }
            }
            val zeroBytes = ByteArray(frames * 4)
            session.writeMixBytes(0L, loudBytes, loudBytes.size)
            session.writeInstBytes(0L, zeroBytes, zeroBytes.size)
            session.markChunkReady(0)
            session.updateDecodedFrames(frames.toLong(), completed = true)
            session.markAllSeparated()

            // 24-bit AI stem silence
            val proc24 = KaraokeAudioProcessor()
            proc24.setConfig(karaokeEnabled = true, reduction = 1.0f)
            proc24.setLiveStemSession(session)
            proc24.configure(AudioProcessor.AudioFormat(sr, 2, C.ENCODING_PCM_24BIT))
            proc24.flush()
            proc24.onBeforeHandleBuffer(0L, frames * 6)
            proc24.queueInput(generateStereoSinePcm24(freqHz = 1000.0, sampleRate = sr, numFrames = frames))
            val out24Rms = rmsPcm24(proc24.getOutput(), skipFrames = 2_048)
            assertTrue("Expected 24-bit AI inst tail RMS ($out24Rms) < 0.02", out24Rms < 0.02)

            // 32-bit AI stem silence
            val proc32 = KaraokeAudioProcessor()
            proc32.setConfig(karaokeEnabled = true, reduction = 1.0f)
            proc32.setLiveStemSession(session)
            proc32.configure(AudioProcessor.AudioFormat(sr, 2, C.ENCODING_PCM_32BIT))
            proc32.flush()
            proc32.onBeforeHandleBuffer(0L, frames * 8)
            proc32.queueInput(generateStereoSinePcm32(freqHz = 1000.0, sampleRate = sr, numFrames = frames))
            val out32Rms = rmsPcm32(proc32.getOutput(), skipFrames = 2_048)
            assertTrue("Expected 32-bit AI inst tail RMS ($out32Rms) < 0.02", out32Rms < 0.02)

            // Mono PCM16 AI stem silence
            val procMono = KaraokeAudioProcessor()
            procMono.setConfig(karaokeEnabled = true, reduction = 1.0f)
            procMono.setLiveStemSession(session)
            procMono.configure(AudioProcessor.AudioFormat(sr, 1, C.ENCODING_PCM_16BIT))
            procMono.flush()
            procMono.onBeforeHandleBuffer(0L, frames * 2)
            procMono.queueInput(generateMonoSinePcm16(freqHz = 1000.0, sampleRate = sr, numFrames = frames))
            val outMonoRms = rmsMonoPcm16(procMono.getOutput(), skipFrames = 2_048)
            assertTrue("Expected Mono AI inst tail RMS ($outMonoRms) < 0.02", outMonoRms < 0.02)

            session.release()
        } finally {
            mixFile.delete()
            instFile.delete()
        }
    }

    @Test
    fun `karaoke processor outputs silence and triggers buffering callback when waiting or session absent`() {
        val reportedFrame = AtomicLong(-1L)
        val proc = KaraokeAudioProcessor()
        proc.setOnUnreadyFrameEncountered { frame -> reportedFrame.set(frame) }
        proc.setConfig(
            karaokeEnabled = true,
            reduction = 0.92f,
            bassLock = true,
            method = KaraokeVocalMethod.AI_MODEL,
            unloadedMode = KaraokeUnloadedSegmentMode.WAIT_LOADING
        )
        proc.setWaitingForAiStem(true)
        proc.configure(AudioProcessor.AudioFormat(44_100, 2, C.ENCODING_PCM_16BIT))
        proc.flush()

        val input = generateStereoSinePcm16(freqHz = 1000.0, sampleRate = 44_100, numFrames = 2_048, amplitude = 0.6f)
        val inRms = rmsPcm16(input)
        assertTrue(inRms > 0.35)

        proc.onBeforeHandleBuffer(500_000L, 2_048 * 4)
        proc.queueInput(input)
        val out = proc.getOutput()
        val outRms = rmsPcm16(out)
        assertEquals("Expected clean silence when waiting for AI stem without leakage", 0.0, outRms, 0.00001)
        assertTrue("Expected unready callback to report playhead frame >= 22050", reportedFrame.get() >= 22_050L)
    }

    @Test
    fun `live neural stem session respects dst limit, stops page cache at unready chunk, and emits seekSignal`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val mixFile = File.createTempFile("session_bounds_mix", ".pcm", context.cacheDir)
        val instFile = File.createTempFile("session_bounds_inst", ".pcm", context.cacheDir)
        try {
            val sr = 44_100
            val stepFrames = 4_096
            val session = LiveNeuralStemSession(
                trackId = 101L,
                modelId = "UVR_MDXNET_1_9703",
                sampleRate = sr,
                chunkStepFrames = stepFrames,
                estimatedFrames = (stepFrames * 3).toLong(),
                mixPcmFile = mixFile,
                instPcmFile = instFile,
                deleteFilesOnRelease = true,
                precompletedAllChunks = false
            )
            val data = ByteArray(stepFrames * 4) { 0x2A }
            session.writeMixBytes(0L, data, data.size)
            session.writeInstBytes(0L, data, data.size)
            session.markChunkReady(0)
            session.updateDecodedFrames((stepFrames * 3).toLong(), completed = false)

            // Verify maxContiguousReadyEndFrame stops cleanly at chunk 0 boundary since chunk 1 is pending
            assertEquals(stepFrames.toLong(), session.maxContiguousReadyEndFrame(0L))
            assertEquals(0L, session.maxContiguousReadyEndFrame(stepFrames.toLong()))

            // Verify readInstBytes respects dst.limit() smaller than dst.capacity() (no BufferOverflowException)
            val oversizedBuf = ByteBuffer.allocate(2048).order(ByteOrder.LITTLE_ENDIAN)
            oversizedBuf.limit(512)
            val bytesRead = session.readInstBytes(0L, oversizedBuf)
            assertEquals(512, bytesRead)
            assertEquals(0, oversizedBuf.position())
            assertEquals(512, oversizedBuf.limit())

            // Verify updatePreferredPlayhead triggers seekSignal
            val waiter = async { session.seekSignal.first() }
            kotlinx.coroutines.yield()
            session.updatePreferredPlayhead(stepFrames.toLong() * 2L)
            waiter.await()
            assertEquals(stepFrames.toLong() * 2L, session.preferredPlayheadFrame)

            session.release()
        } finally {
            mixFile.delete()
            instFile.delete()
        }
    }

    @Test
    fun `effectivePlaybackPitch applies semitone transpose only when karaoke enabled`() {
        val enabledSettings = AppSettingsSnapshot(karaokeEnabled = true, karaokePitchSemitones = 2)
        val expectedPlusTwo = 2.0.pow(2.0 / 12.0).toFloat()
        assertEquals(expectedPlusTwo, KaraokeAudioProcessor.effectivePlaybackPitch(1.0f, enabledSettings), 0.0005f)

        val disabledSettings = AppSettingsSnapshot(karaokeEnabled = false, karaokePitchSemitones = 2)
        assertEquals(1.0f, KaraokeAudioProcessor.effectivePlaybackPitch(1.0f, disabledSettings), 0.0001f)

        val downSettings = AppSettingsSnapshot(karaokeEnabled = true, karaokePitchSemitones = -3)
        val expectedMinusThree = 2.0.pow(-3.0 / 12.0).toFloat()
        assertEquals(expectedMinusThree, KaraokeAudioProcessor.effectivePlaybackPitch(1.0f, downSettings), 0.0005f)
    }

    @Test
    fun `computeSmartVocalCountdown triggers during intro and long instrumental gaps only`() {
        val lines = listOf(
            LrcLine("1", 10_000L, "Opening line"),
            LrcLine("2", 13_000L, "Quick second line"),
            LrcLine("3", 25_000L, "Chorus after solo"),
            LrcLine("4", 27_000L, "♪"),
            LrcLine("5", 32_000L, "Bridge vocals")
        )

        // Too early before intro (outside 4s window)
        assertNull(LyricsSyncEngine.computeSmartVocalCountdown(lines, activeLineIndex = -1, positionMs = 4_500L))

        // Inside 4s intro countdown window -> 3s remaining at 7200ms
        val introCue = LyricsSyncEngine.computeSmartVocalCountdown(lines, activeLineIndex = -1, positionMs = 7_200L)
        assertNotNull(introCue)
        assertTrue(introCue!!.isIntro)
        assertEquals(3, introCue.secondsRemaining)
        assertEquals("Opening line", introCue.nextLinePreview)

        // Normal verse transition (10s -> 13s gap = 3s < 7.5s) -> no countdown
        assertNull(LyricsSyncEngine.computeSmartVocalCountdown(lines, activeLineIndex = 0, positionMs = 11_800L))

        // Long instrumental solo (13s -> 25s = 12s gap, elapsed 9.5s >= 3.8s, remaining 2.5s -> 3s)
        val soloCue = LyricsSyncEngine.computeSmartVocalCountdown(lines, activeLineIndex = 1, positionMs = 22_500L)
        assertNotNull(soloCue)
        assertEquals(false, soloCue!!.isIntro)
        assertEquals(3, soloCue.secondsRemaining)
        assertEquals("Chorus after solo", soloCue.nextLinePreview)

        // Instrumental marker "♪" (27s -> 32s = 5s >= 3.5s) at 30_200ms -> 2s remaining
        val markerCue = LyricsSyncEngine.computeSmartVocalCountdown(lines, activeLineIndex = 3, positionMs = 30_200L)
        assertNotNull(markerCue)
        assertEquals(2, markerCue!!.secondsRemaining)
        assertEquals("Bridge vocals", markerCue.nextLinePreview)
    }

    @Test
    fun `computeSmartWordSweep tracks enhanced LRC words and proportional standard lines`() {
        // Enhanced LRC with word timestamps
        val enhancedLine = LrcLine(
            id = "e1",
            timeMs = 10_000L,
            text = "Sing with me",
            words = listOf(
                LrcWord(10_000L, "Sing "),
                LrcWord(11_000L, "with "),
                LrcWord(12_000L, "me")
            )
        )
        val midEnhanced = LyricsSyncEngine.computeSmartWordSweep(
            line = enhancedLine,
            nextLineTimeMs = 14_000L,
            trackDurationMs = 60_000L,
            positionMs = 11_500L
        )
        assertEquals(3, midEnhanced.size)
        assertEquals(1f, midEnhanced[0].fillFraction, 0.001f)
        assertEquals(0.5f, midEnhanced[1].fillFraction, 0.01f)
        assertTrue(midEnhanced[1].isCurrent)
        assertEquals(0f, midEnhanced[2].fillFraction, 0.001f)

        // Standard line-synced LRC (no word timestamps)
        val plainLine = LrcLine(
            id = "p1",
            timeMs = 20_000L,
            text = "Hello world today"
        )
        val startTokens = LyricsSyncEngine.computeSmartWordSweep(
            line = plainLine,
            nextLineTimeMs = 23_000L,
            trackDurationMs = 60_000L,
            positionMs = 20_000L
        )
        assertTrue(startTokens.all { it.fillFraction == 0f })

        val midTokens = LyricsSyncEngine.computeSmartWordSweep(
            line = plainLine,
            nextLineTimeMs = 23_000L,
            trackDurationMs = 60_000L,
            positionMs = 21_200L
        )
        assertTrue(midTokens.first().fillFraction > 0.5f)
        assertTrue(midTokens.last().fillFraction < 1f)

        val endTokens = LyricsSyncEngine.computeSmartWordSweep(
            line = plainLine,
            nextLineTimeMs = 23_000L,
            trackDurationMs = 60_000L,
            positionMs = 23_000L
        )
        assertTrue(endTokens.all { it.fillFraction >= 0.99f })
    }

    @Test
    fun `karaoke controls dialog toggles master switch, presets, key stepper, and buffering banner`() {
        var toggledEnabled: Boolean? = null
        var selectedPreset: KaraokePreset? = null
        var changedPitch: Int? = null

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                KaraokeControlsDialog(
                    settings = AppSettingsSnapshot(
                        karaokeEnabled = true,
                        karaokePreset = KaraokePreset.INSTRUMENTAL,
                        karaokeVocalReduction = 0.92f,
                        karaokePitchSemitones = 0
                    ),
                    accentColor = Color(0xFF2563EB),
                    hasSyncedLyrics = true,
                    isFetchingLyrics = false,
                    isBufferingForSegment = true,
                    bufferingStatusMessage = "Buffering AI vocal stem at seek position…",
                    onToggleEnabled = { toggledEnabled = it },
                    onSelectPreset = { selectedPreset = it },
                    onChangeVocalReduction = {},
                    onChangePitchSemitones = { changedPitch = it },
                    onToggleAutoOpenLyrics = {},
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("karaoke_controls_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("karaoke_ai_buffering_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("karaoke_master_switch").assertIsOn().performClick()
        assertEquals(false, toggledEnabled)

        composeRule.onNodeWithTag("karaoke_preset_GUIDE_VOCAL").performScrollTo().performClick()
        assertEquals(KaraokePreset.GUIDE_VOCAL, selectedPreset)

        composeRule.onNodeWithTag("karaoke_pitch_up").performScrollTo().performClick()
        assertEquals(1, changedPitch)

        composeRule.onNodeWithTag("karaoke_pitch_down").performScrollTo().performClick()
        assertEquals(-1, changedPitch)
    }

    @Test
    fun `smart karaoke controls body handles EQ embedded layout and actions`() {
        var toggledEnabled: Boolean? = null
        var selectedPreset: KaraokePreset? = null
        var changedPitch: Int? = null
        var fetchClicked = false

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                    SmartKaraokeControlsBody(
                        settings = AppSettingsSnapshot(
                            karaokeEnabled = true,
                            karaokePreset = KaraokePreset.INSTRUMENTAL,
                            karaokeVocalReduction = 0.92f,
                            karaokePitchSemitones = 1
                        ),
                        accentColor = Color(0xFF2563EB),
                        horizontalPadding = 16.dp,
                        hasSyncedLyrics = false,
                        isFetchingLyrics = false,
                        onToggleEnabled = { toggledEnabled = it },
                        onSelectPreset = { selectedPreset = it },
                        onChangeVocalReduction = {},
                        onChangePitchSemitones = { changedPitch = it },
                        onToggleAutoOpenLyrics = {},
                        onFetchOnlineLyrics = { fetchClicked = true }
                    )
                }
            }
        }

        composeRule.onNodeWithText("Vocal Remover & Karaoke").assertIsDisplayed()
        composeRule.onNodeWithTag("karaoke_master_switch").assertIsOn().performClick()
        assertEquals(false, toggledEnabled)

        composeRule.onNodeWithTag("karaoke_preset_ACCOMPANIMENT").performScrollTo().performClick()
        assertEquals(KaraokePreset.ACCOMPANIMENT, selectedPreset)

        composeRule.onNodeWithTag("karaoke_pitch_up").performScrollTo().performClick()
        assertEquals(2, changedPitch)

        composeRule.onNodeWithTag("karaoke_fetch_lyrics_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(fetchClicked)
    }

    @Test
    fun `lyric card share dialog renders fullscreen with theme chips and actions`() {
        var shareTextCalled = false
        var dismissed = false
        val sampleTrack = TrackEntity(
            id = 42L,
            mediaStoreId = 42L,
            contentUri = "content://media/external/audio/media/42",
            filePath = "/storage/emulated/0/Music/midnight.mp3",
            folderName = "Music",
            title = "Midnight Echoes",
            artist = "Cadence Collective",
            album = "Neon Horizon",
            albumId = 7L,
            durationMs = 210_000L,
            fileSizeBytes = 5_000_000L,
            format = "MP3",
            dateAddedSec = 1_700_000_000L,
            dateModifiedSec = 1_700_000_000L
        )

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                LyricCardShareDialog(
                    track = sampleTrack,
                    quoteLines = listOf("Hold the rhythm steady", "Till the morning light"),
                    artworkPalette = null,
                    onShareText = { shareTextCalled = true },
                    onDismiss = { dismissed = true },
                    onShowMessage = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lyric_card_share_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Share Lyric Card").assertIsDisplayed()
        composeRule.onNodeWithText("Hold the rhythm steady\nTill the morning light").assertIsDisplayed()
        composeRule.onNodeWithText("SHARE IMAGE").assertIsDisplayed()

        composeRule.onNodeWithText("AS TEXT").performClick()
        assertTrue(dismissed)
        assertTrue(shareTextCalled)
    }

    @Test
    fun `karaoke quick strip handles toggle, key stepper, and tune button`() {
        var toggledEnabled: Boolean? = null
        var changedPitch: Int? = null
        var tuneOpened = false

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                KaraokeQuickStrip(
                    settings = AppSettingsSnapshot(
                        karaokeEnabled = false,
                        karaokePitchSemitones = 1
                    ),
                    accentColor = Color(0xFF2563EB),
                    onToggleEnabled = { toggledEnabled = it },
                    onSelectPreset = {},
                    onChangePitchSemitones = { changedPitch = it },
                    onOpenFullControls = { tuneOpened = true }
                )
            }
        }

        composeRule.onNodeWithTag("karaoke_quick_strip").assertIsDisplayed()
        composeRule.onNodeWithText("Key +1").assertIsDisplayed()

        composeRule.onNodeWithTag("karaoke_quick_switch").assertIsOff().performClick()
        assertEquals(true, toggledEnabled)

        composeRule.onNodeWithTag("karaoke_quick_key_up").performClick()
        assertEquals(2, changedPitch)

        composeRule.onNodeWithTag("karaoke_quick_key_down").performClick()
        assertEquals(0, changedPitch)

        composeRule.onNodeWithTag("karaoke_quick_tune_btn").performClick()
        assertTrue(tuneOpened)
    }

    @Test
    fun `mixed radix fft and mdx stft round-trip reconstructs stereo audio accurately`() {
        val nFft = 6144
        val hop = 1024
        val dimF = 2048
        val dimT = 32
        val totalLen = (dimT - 1) * hop + nFft

        val left = FloatArray(totalLen) { i ->
            (0.45 * sin(2.0 * PI * 440.0 * i / 44_100.0)).toFloat()
        }
        val right = FloatArray(totalLen) { i ->
            (0.40 * sin(2.0 * PI * 880.0 * i / 44_100.0)).toFloat()
        }

        val stft = MdxNetStft(nFft = nFft, hopLength = hop, dimF = dimF, dimT = dimT)
        val tensor = stft.stftStereoChunk(left, right, startOffset = 0)
        assertEquals(4 * dimF * dimT, tensor.size)

        val outLeft = FloatArray(totalLen)
        val outRight = FloatArray(totalLen)
        stft.istftStereoChunk(tensor, outLeft, outRight)

        // Compare steady-state interior frames away from tapered window ends
        var sumSqErr = 0.0
        var count = 0
        for (i in nFft until (totalLen - nFft)) {
            val eL = (left[i] - outLeft[i]).toDouble()
            val eR = (right[i] - outRight[i]).toDouble()
            sumSqErr += (eL * eL + eR * eR) * 0.5
            count++
        }
        val rmse = sqrt(sumSqErr / count.coerceAtLeast(1))
        assertTrue("Expected STFT->iSTFT interior RMSE ($rmse) < 0.002", rmse < 0.002)

        // Also verify standalone forward/inverse MixedRadixFft exactness on nFft=6144 (2^11 * 3)
        val fft = MixedRadixFft(nFft)
        val re = FloatArray(nFft) { i -> sin(2.0 * PI * 7.0 * i / nFft).toFloat() }
        val orig = re.copyOf()
        val im = FloatArray(nFft)
        fft.forward(re, im)
        fft.inverse(re, im)
        var maxErr = 0f
        for (i in 0 until nFft) {
            maxErr = maxOf(maxErr, kotlin.math.abs(orig[i] - re[i]))
        }
        assertTrue("Expected 6144-pt FFT roundtrip maxErr ($maxErr) < 0.0005f", maxErr < 0.0005f)
    }

    @Test
    fun `karaoke model manager parses uvr json metadata and computes deterministic md5`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val manager = KaraokeModelManager(context) { OkHttpClient() }
        val spec = KaraokeAiModels.byId("UVR_MDXNET_INST_HQ_3")
        val fallback = manager.getResolvedConfig(spec)

        val sampleJson = Json.parseToJsonElement(
            """
            {
              "compensate": 1.075,
              "mdx_dim_f_set": 3072,
              "mdx_dim_t_set": 8,
              "mdx_n_fft_scale_set": 6144,
              "primary_stem": "Instrumental"
            }
            """.trimIndent()
        ).jsonObject

        val parsed = manager.parseUvrEntry(spec, sampleJson, "abc123md5", fallback)
        assertEquals(6144, parsed.nFft)
        assertEquals(3072, parsed.dimF)
        assertEquals(256, parsed.dimT)
        assertEquals(1.075f, parsed.compensate, 0.0001f)
        assertEquals(false, parsed.primaryStemIsVocals)
        assertEquals("abc123md5", parsed.uvrHash)

        val tmpFile = File.createTempFile("uvr_hash_test", ".onnx", context.cacheDir)
        try {
            tmpFile.writeBytes("ONNX_TEST_BINARY_PAYLOAD".encodeToByteArray())
            val md5a = KaraokeModelManager.computeUvrLast10MbMd5(tmpFile)
            val md5b = KaraokeModelManager.computeUvrLast10MbMd5(tmpFile)
            assertEquals(32, md5a.length)
            assertEquals(md5a, md5b)
        } finally {
            tmpFile.delete()
        }
    }

    @Test
    fun `smart karaoke controls body renders single-mode ai models, download, and separation states`() {
        var downloadedSpec: KaraokeAiModelSpec? = null
        var deletedModelId: String? = null
        var separateClicked = false
        val fastSpec = KaraokeAiModels.byId("UVR_MDXNET_1_9703")

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                    SmartKaraokeControlsBody(
                        settings = AppSettingsSnapshot(
                            karaokeEnabled = true,
                            karaokeMethod = KaraokeVocalMethod.AI_MODEL,
                            karaokeAiModelId = fastSpec.id
                        ),
                        accentColor = Color(0xFF2563EB),
                        horizontalPadding = 16.dp,
                        hasSyncedLyrics = true,
                        isFetchingLyrics = false,
                        onToggleEnabled = {},
                        onSelectPreset = {},
                        onChangeVocalReduction = {},
                        onChangePitchSemitones = {},
                        onToggleAutoOpenLyrics = {},
                        downloadedModels = mapOf(
                            fastSpec.id to DownloadedModelInfo(
                                modelId = fastSpec.id,
                                fileSizeBytes = 28L * 1024L * 1024L,
                                config = ResolvedMdxModelConfig(
                                    modelId = fastSpec.id,
                                    nFft = 6144,
                                    hopLength = 1024,
                                    dimF = 2048,
                                    dimT = 256,
                                    compensate = 1.035f,
                                    primaryStemIsVocals = true
                                )
                            )
                        ),
                        modelDownloadStatus = ModelDownloadStatus.Idle,
                        neuralSeparationState = NeuralSeparationState.Idle,
                        stemCacheBytes = 10L * 1024L * 1024L,
                        currentTrackTitle = "Midnight City",
                        isCurrentTrackAiStemReady = false,
                        onSelectAiModel = {},
                        onDownloadAiModel = { downloadedSpec = it },
                        onDeleteAiModel = { deletedModelId = it },
                        onSeparateCurrentTrack = { separateClicked = true },
                        onClearStemCache = {}
                    )
                }
            }
        }

        // Old method switcher and bass lock controls are removed in single-mode AI
        composeRule.onNodeWithTag("karaoke_method_SMART_DSP").assertDoesNotExist()
        composeRule.onNodeWithTag("karaoke_method_SPECTRAL_AI").assertDoesNotExist()
        composeRule.onNodeWithTag("karaoke_bass_lock_switch").assertDoesNotExist()

        composeRule.onNodeWithTag("karaoke_ai_separate_btn").performScrollTo().performClick()
        assertTrue(separateClicked)

        composeRule.onNodeWithTag("karaoke_model_download_UVR_MDXNET_KARA_2").performScrollTo().performClick()
        assertEquals("UVR_MDXNET_KARA_2", downloadedSpec?.id)

        composeRule.onNodeWithTag("karaoke_model_delete_UVR_MDXNET_1_9703").performScrollTo().performClick()
        assertEquals("UVR_MDXNET_1_9703", deletedModelId)

        composeRule.onNodeWithTag("karaoke_stem_cache_clear_btn").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `live neural stem session plays silence on unready seek chunk and removes vocals once ai chunk completes`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val mixFile = File.createTempFile("live_mix_test", ".pcm", context.cacheDir)
        val instFile = File.createTempFile("live_inst_test", ".pcm", context.cacheDir)
        try {
            val sr = 44_100
            val stepFrames = 4_096
            val totalFrames = stepFrames * 3
            val session = LiveNeuralStemSession(
                trackId = 99L,
                modelId = "UVR_MDXNET_1_9703",
                sampleRate = sr,
                chunkStepFrames = stepFrames,
                estimatedFrames = totalFrames.toLong(),
                mixPcmFile = mixFile,
                instPcmFile = instFile,
                deleteFilesOnRelease = true,
                precompletedAllChunks = false
            )

            // Write chunk 0 (frames 0 until stepFrames): mix = +16384 (0.5f), inst = 0 (pure instrumental silence)
            val zeroBytes = ByteArray(stepFrames * 4)
            val loudBytes = ByteArray(stepFrames * 4).also { arr ->
                val bb = ByteBuffer.wrap(arr).order(ByteOrder.LITTLE_ENDIAN)
                repeat(stepFrames) {
                    bb.putShort(16384)
                    bb.putShort(16384)
                }
            }
            session.writeMixBytes(0L, loudBytes, loudBytes.size)
            session.writeInstBytes(0L, zeroBytes, zeroBytes.size)
            session.markChunkReady(0)
            // Chunk 1 has mix decoded but chunk 1 is NOT yet separated by ONNX
            session.writeMixBytes(stepFrames.toLong(), loudBytes, loudBytes.size)
            session.updateDecodedFrames((stepFrames * 2).toLong(), completed = false)

            val unreadyFrameCallback = AtomicLong(-1L)
            val proc = KaraokeAudioProcessor()
            proc.setOnUnreadyFrameEncountered { unreadyFrameCallback.set(it) }
            proc.setConfig(
                karaokeEnabled = true,
                reduction = 1.0f,
                bassLock = true,
                method = KaraokeVocalMethod.AI_MODEL,
                unloadedMode = KaraokeUnloadedSegmentMode.WAIT_LOADING
            )
            proc.setLiveStemSession(session)
            proc.configure(AudioProcessor.AudioFormat(sr, 2, C.ENCODING_PCM_16BIT))
            proc.flush()

            // Process chunk 0 (AI ready, inst == 0 -> after 1536-frame crossfade output drops to near 0)
            proc.onBeforeHandleBuffer(0L, stepFrames * 4)
            val inChunk0 = generateStereoSinePcm16(freqHz = 440.0, sampleRate = sr, numFrames = stepFrames, amplitude = 0.5f)
            proc.queueInput(inChunk0)
            val outChunk0 = proc.getOutput()
            val tailRmsChunk0 = rmsPcm16(outChunk0, skipFrames = 2_048)
            assertTrue(
                "Expected separated AI chunk 0 tail RMS ($tailRmsChunk0) near silence (< 0.02)",
                tailRmsChunk0 < 0.02
            )

            // Reduce vocalRemoval slider to 0% -> live blends back to original mix (0.5f constant)
            proc.setConfig(
                karaokeEnabled = true,
                reduction = 0.0f,
                bassLock = true,
                method = KaraokeVocalMethod.AI_MODEL,
                unloadedMode = KaraokeUnloadedSegmentMode.WAIT_LOADING
            )
            proc.onSinkFlush()
            proc.onBeforeHandleBuffer(0L, stepFrames * 4)
            proc.queueInput(generateStereoSinePcm16(freqHz = 440.0, sampleRate = sr, numFrames = stepFrames, amplitude = 0.5f))
            val mixBlendOut = proc.getOutput()
            val mixBlendRms = rmsPcm16(mixBlendOut, skipFrames = 2_048)
            assertTrue(
                "Expected 0% slider blend to restore mix RMS ($mixBlendRms > 0.35)",
                mixBlendRms > 0.35
            )

            // Seeking into pending chunk 1 updates preferredPlayheadFrame, invokes unready callback, and outputs clean silence (NO vocal leak!)
            val chunk1PtsUs = (stepFrames.toLong() * 1_000_000L) / sr.toLong()
            proc.setConfig(
                karaokeEnabled = true,
                reduction = 1.0f,
                bassLock = true,
                method = KaraokeVocalMethod.AI_MODEL,
                unloadedMode = KaraokeUnloadedSegmentMode.WAIT_LOADING
            )
            proc.onSinkFlush()
            proc.onBeforeHandleBuffer(chunk1PtsUs, stepFrames * 4)
            val pannedSide = generateStereoSinePcm16(
                freqHz = 1000.0,
                sampleRate = sr,
                numFrames = stepFrames,
                amplitude = 0.45f,
                invertRight = true
            )
            proc.queueInput(pannedSide)
            val pendingOutRms = rmsPcm16(proc.getOutput())
            assertEquals(
                "Expected unready chunk 1 to output silence while buffering instead of leaking vocals",
                0.0,
                pendingOutRms,
                0.0001
            )
            assertTrue(
                "Expected preferredPlayheadFrame >= stepFrames (${session.preferredPlayheadFrame})",
                session.preferredPlayheadFrame >= stepFrames.toLong()
            )
            assertTrue(
                "Expected onUnreadyFrameEncountered callback >= stepFrames (${unreadyFrameCallback.get()})",
                unreadyFrameCallback.get() >= stepFrames.toLong()
            )

            // Now complete AI separation on chunk 1 with reduction = 0.0 (to verify mix reads)
            session.writeInstBytes(stepFrames.toLong(), zeroBytes, zeroBytes.size)
            session.markChunkReady(1)

            // Mix playback returns cleanly once chunk 1 is marked ready
            proc.setConfig(karaokeEnabled = true, reduction = 0.0f)
            proc.onSinkFlush()
            proc.onBeforeHandleBuffer(chunk1PtsUs, stepFrames * 4)
            proc.queueInput(generateStereoSinePcm16(freqHz = 440.0, sampleRate = sr, numFrames = stepFrames, amplitude = 0.5f))
            val resumedMixRms = rmsPcm16(proc.getOutput(), skipFrames = 2_048)
            assertTrue(
                "Expected chunk 1 to play smoothly once AI separation completes ($resumedMixRms > 0.35)",
                resumedMixRms > 0.35
            )

            session.release()
        } finally {
            mixFile.delete()
            instFile.delete()
        }
    }

    @Test
    fun `tools hub exposes vocal remover tool row and invokes navigation callback`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)
        var openedVocalRemover = false

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                ToolsHubScreen(
                    viewModel = vm,
                    onBack = {},
                    onOpenDeduplicator = {},
                    onOpenTagFixer = {},
                    onOpenLyricFetcher = {},
                    onOpenVocalRemover = { openedVocalRemover = true },
                    onOpenTrimmer = {},
                    onOpenMerger = {}
                )
            }
        }
        composeRule.onNodeWithTag("tools_hub_vocal_remover").performScrollTo().assertIsDisplayed().performClick()
        assertTrue(openedVocalRemover)
    }

    @Test
    fun `equalizer screen links karaoke section to vocal remover tool page`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)
        var openedVocalRemover = false

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                EqualizerScreen(
                    viewModel = vm,
                    onOpenVocalRemover = { openedVocalRemover = true },
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithTag("eq_open_vocal_remover_btn").performScrollTo().assertIsDisplayed().performClick()
        assertTrue(openedVocalRemover)
    }

    @Test
    fun `vocal remover player card renders live separation progress, buffering state, and track picker`() {
        var playClicked = false
        var pickTrackClicked = false

        val sampleTrack = TrackEntity(
            id = 77L,
            mediaStoreId = 77L,
            contentUri = "content://media/external/audio/media/77",
            filePath = "/storage/emulated/0/Music/vocal_test.mp3",
            folderName = "Music",
            title = "Midnight Echoes",
            artist = "Cadence Collective",
            album = "Neon Horizon",
            albumId = 7L,
            durationMs = 180_000L,
            fileSizeBytes = 4_200_000L,
            format = "MP3",
            dateAddedSec = 1_700_000_000L,
            dateModifiedSec = 1_700_000_000L
        )

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                VocalRemoverPlayerCard(
                    track = sampleTrack,
                    isPlaying = false,
                    positionMs = 45_000L,
                    durationMs = 180_000L,
                    settings = AppSettingsSnapshot(
                        karaokeEnabled = true,
                        karaokeMethod = KaraokeVocalMethod.AI_MODEL
                    ),
                    neuralSeparationState = NeuralSeparationState.Processing(
                        trackId = 77L,
                        trackTitle = "Midnight Echoes",
                        modelId = "UVR_MDXNET_1_9703",
                        stage = "Separating chunk 4/12…",
                        progress = 0.33f,
                        readyChunks = 4,
                        totalChunks = 12,
                        isPlayableRealtime = true
                    ),
                    isAiStemReady = false,
                    accentColor = Color(0xFF2563EB),
                    horizontalPadding = 16.dp,
                    onTogglePlayPause = { playClicked = true },
                    onSeekToMs = {},
                    onPickTrack = { pickTrackClicked = true },
                    isBufferingForSegment = true,
                    bufferingMessage = "Loading AI vocal stem at seek position…"
                )
            }
        }
        composeRule.onNodeWithTag("vocal_remover_player_card").assertIsDisplayed()
        composeRule.onNodeWithText("Loading AI vocal stem at seek position…").assertIsDisplayed()
        composeRule.onNodeWithTag("vocal_remover_buffering_indicator").assertIsDisplayed()
        composeRule.onNodeWithTag("vocal_remover_loading_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("vocal_remover_play_pause_btn").performClick()
        composeRule.onNodeWithTag("vocal_remover_pick_track_btn").performClick()
        assertTrue(playClicked)
        assertTrue(pickTrackClicked)
    }

    @Test
    fun `karaoke processor uses spectral fallback on unready ai segments and crossfades to ai when chunk completes`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val mixFile = File.createTempFile("spectral_fallback_mix", ".pcm", context.cacheDir)
        val instFile = File.createTempFile("spectral_fallback_inst", ".pcm", context.cacheDir)
        try {
            val sr = 44_100
            val stepFrames = 8_192
            val session = LiveNeuralStemSession(
                trackId = 202L,
                modelId = "UVR_MDXNET_1_9703",
                sampleRate = sr,
                chunkStepFrames = stepFrames,
                estimatedFrames = (stepFrames * 2).toLong(),
                mixPcmFile = mixFile,
                instPcmFile = instFile,
                deleteFilesOnRelease = true,
                precompletedAllChunks = false
            )
            // Chunk 0 is NOT ready yet, only chunk 1 will be marked ready later
            session.updateDecodedFrames(stepFrames.toLong(), completed = false)

            val unreadyCallback = AtomicLong(-1L)
            val proc = KaraokeAudioProcessor()
            proc.setOnUnreadyFrameEncountered { unreadyCallback.set(it) }
            proc.setConfig(
                karaokeEnabled = true,
                reduction = 1.0f,
                bassLock = true,
                method = KaraokeVocalMethod.AI_MODEL,
                unloadedMode = KaraokeUnloadedSegmentMode.SPECTRAL_FALLBACK
            )
            proc.setLiveStemSession(session)
            proc.configure(AudioProcessor.AudioFormat(sr, 2, C.ENCODING_PCM_16BIT))
            proc.flush()

            // Center 1 kHz vocal on unready chunk 0 -> Spectral AI attenuates center vocals
            val centerVocal = generateStereoSinePcm16(freqHz = 1000.0, sampleRate = sr, numFrames = stepFrames, amplitude = 0.5f)
            val inVocalRms = rmsPcm16(centerVocal, skipFrames = 2_048)
            proc.onBeforeHandleBuffer(0L, stepFrames * 4)
            proc.queueInput(centerVocal)
            val outSpectralVocalRms = rmsPcm16(proc.getOutput(), skipFrames = 2_048)
            assertTrue(
                "Expected Spectral fallback to attenuate center 1kHz vocal ($outSpectralVocalRms < ${inVocalRms * 0.45})",
                outSpectralVocalRms < inVocalRms * 0.45
            )
            assertTrue("Expected unready callback to fire for Spectral fallback tracking", unreadyCallback.get() >= 0L)

            // Bass 80Hz on unready chunk 0 -> Spectral AI bass lock preserves low frequencies
            proc.onSinkFlush()
            proc.onBeforeHandleBuffer(0L, stepFrames * 4)
            val bassIn = generateStereoSinePcm16(freqHz = 80.0, sampleRate = sr, numFrames = stepFrames, amplitude = 0.5f)
            val bassInRms = rmsPcm16(bassIn, skipFrames = 2_048)
            proc.queueInput(bassIn)
            val bassOutRms = rmsPcm16(proc.getOutput(), skipFrames = 2_048)
            assertTrue(
                "Expected Spectral fallback bass lock to preserve 80Hz bass ($bassOutRms > ${bassInRms * 0.70})",
                bassOutRms > bassInRms * 0.70
            )

            // Side-panned stereo instrument 1 kHz -> preserved cleanly by Spectral fallback
            proc.onSinkFlush()
            proc.onBeforeHandleBuffer(0L, stepFrames * 4)
            val sideIn = generateStereoSinePcm16(freqHz = 1000.0, sampleRate = sr, numFrames = stepFrames, amplitude = 0.5f, invertRight = true)
            val sideInRms = rmsPcm16(sideIn, skipFrames = 2_048)
            proc.queueInput(sideIn)
            val sideOutRms = rmsPcm16(proc.getOutput(), skipFrames = 2_048)
            assertTrue(
                "Expected Spectral fallback to preserve wide stereo side ($sideOutRms > ${sideInRms * 0.75})",
                sideOutRms > sideInRms * 0.75
            )

            // Mark chunk 0 AI stem ready with zeroed instrumental -> crossfades cleanly from Spectral to AI silence
            val loudMix = ByteArray(stepFrames * 4).also { arr ->
                val bb = ByteBuffer.wrap(arr).order(ByteOrder.LITTLE_ENDIAN)
                repeat(stepFrames) { bb.putShort(12000); bb.putShort(12000) }
            }
            val silentInst = ByteArray(stepFrames * 4)
            session.writeMixBytes(0L, loudMix, loudMix.size)
            session.writeInstBytes(0L, silentInst, silentInst.size)
            session.markChunkReady(0)

            proc.onBeforeHandleBuffer(0L, stepFrames * 4)
            proc.queueInput(generateStereoSinePcm16(freqHz = 80.0, sampleRate = sr, numFrames = stepFrames, amplitude = 0.5f))
            val aiCrossfadedRms = rmsPcm16(proc.getOutput(), skipFrames = 3_072)
            assertTrue(
                "Expected AI stem to crossfade cleanly after chunk becomes ready ($aiCrossfadedRms < 0.03)",
                aiCrossfadedRms < 0.03
            )

            session.release()
        } finally {
            mixFile.delete()
            instFile.delete()
        }
    }

    @Test
    fun `live neural stem session restores resumable partial chunks and snapshots completed indices`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val mixFile = File.createTempFile("resume_mix", ".pcm", context.cacheDir)
        val instFile = File.createTempFile("resume_inst", ".pcm", context.cacheDir)
        try {
            val sr = 44_100
            val stepFrames = 4_096
            val session = LiveNeuralStemSession(
                trackId = 303L,
                modelId = "UVR_MDXNET_1_9703",
                sampleRate = sr,
                chunkStepFrames = stepFrames,
                estimatedFrames = (stepFrames * 4).toLong(),
                mixPcmFile = mixFile,
                instPcmFile = instFile,
                deleteFilesOnRelease = false,
                precompletedAllChunks = false,
                initialDecodedFrames = (stepFrames * 4).toLong(),
                initialDecodeCompleted = true,
                initialReadyChunks = listOf(0, 2)
            )

            assertTrue(session.isChunkReady(0))
            assertFalse(session.isChunkReady(1))
            assertTrue(session.isChunkReady(2))
            assertTrue(session.decodeCompleted)
            assertEquals(listOf(0, 2), session.snapshotReadyChunks())

            session.markChunkReady(1)
            assertEquals(listOf(0, 1, 2), session.snapshotReadyChunks())

            // Releasing with deleteFilesOnRelease = false preserves partial PCM cache on disk
            session.release()
            assertTrue(mixFile.exists())
            assertTrue(instFile.exists())
        } finally {
            mixFile.delete()
            instFile.delete()
        }
    }

    @Test
    fun `smart karaoke controls body exposes unloaded mode, auto app-directory export, spectral banner, resume label`() {
        var selectedUnloadedMode: KaraokeUnloadedSegmentMode? = null
        var exportClicked = false

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                    SmartKaraokeControlsBody(
                        settings = AppSettingsSnapshot(
                            karaokeEnabled = true,
                            karaokeUnloadedSegmentMode = KaraokeUnloadedSegmentMode.SPECTRAL_FALLBACK
                        ),
                        accentColor = Color(0xFF2563EB),
                        horizontalPadding = 16.dp,
                        hasSyncedLyrics = true,
                        isFetchingLyrics = false,
                        currentTrackTitle = "Neon Lights",
                        isCurrentTrackAiStemReady = false,
                        isUsingSpectralFallback = true,
                        isFeatureSupported = true,
                        isPartialCacheAvailable = true,
                        downloadedModels = mapOf(
                            "UVR_MDXNET_1_9703" to DownloadedModelInfo(
                                modelId = "UVR_MDXNET_1_9703",
                                fileSizeBytes = 28L * 1024L * 1024L,
                                config = ResolvedMdxModelConfig("UVR_MDXNET_1_9703", 6144, 1024, 2048, 256, 1.035f, true)
                            )
                        ),
                        onToggleEnabled = {},
                        onSelectPreset = {},
                        onChangeVocalReduction = {},
                        onChangePitchSemitones = {},
                        onToggleAutoOpenLyrics = {},
                        onSeparateCurrentTrack = {},
                        onSelectUnloadedSegmentMode = { selectedUnloadedMode = it },
                        onExportCurrentInstrumental = { exportClicked = true }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("karaoke_spectral_fallback_banner").assertIsDisplayed()
        composeRule.onNodeWithText("Resume").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("karaoke_unloaded_WAIT_LOADING").performScrollTo().performClick()
        assertEquals(KaraokeUnloadedSegmentMode.WAIT_LOADING, selectedUnloadedMode)

        composeRule.onNodeWithTag("karaoke_export_folder_btn").assertDoesNotExist()
        composeRule.onNodeWithText("Saves to Music/Cadence • Keeps original tags + (Instrumental)")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Separate First").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("karaoke_export_now_btn").performScrollTo().assertIsNotEnabled()
        assertFalse(exportClicked)
    }

    @Test
    fun `smart karaoke controls body shows unsupported banner and disables controls on weak devices`() {
        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                    SmartKaraokeControlsBody(
                        settings = AppSettingsSnapshot(karaokeEnabled = false),
                        accentColor = Color(0xFF2563EB),
                        horizontalPadding = 16.dp,
                        hasSyncedLyrics = true,
                        isFetchingLyrics = false,
                        isFeatureSupported = false,
                        currentTrackTitle = "Weak Device Song",
                        onToggleEnabled = {},
                        onSelectPreset = {},
                        onChangeVocalReduction = {},
                        onChangePitchSemitones = {},
                        onToggleAutoOpenLyrics = {},
                        onSeparateCurrentTrack = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("karaoke_unsupported_device_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("karaoke_master_switch").assertIsNotEnabled()
        composeRule.onNodeWithTag("karaoke_ai_separate_btn").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun `vocal remover file extractor tab saves directly to Music Cadence and triggers extract and play actions`() {
        val sampleTrack = TrackEntity(
            id = 42L,
            contentUri = "content://media/external/audio/media/42",
            title = "Midnight Echo",
            artist = "Cadence Duo",
            album = "Night",
            durationMs = 195_000L,
            format = "FLAC"
        )
        var extractedTrack: TrackEntity? = null
        var playedUri: String? = null

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                VocalRemoverFileExtractorTab(
                    targetTrack = sampleTrack,
                    fileCacheId = 42L,
                    settings = AppSettingsSnapshot(karaokeAiModelId = "UVR_MDXNET_1_9703"),
                    isFeatureSupported = true,
                    activeModelDownloaded = true,
                    isAiStemReady = false,
                    isPartialCacheAvailable = false,
                    downloadedModels = mapOf(
                        "UVR_MDXNET_1_9703" to DownloadedModelInfo(
                            modelId = "UVR_MDXNET_1_9703",
                            fileSizeBytes = 28L * 1024L * 1024L,
                            config = ResolvedMdxModelConfig("UVR_MDXNET_1_9703", 6144, 1024, 2048, 256, 1.035f, true)
                        )
                    ),
                    modelDownloadStatus = ModelDownloadStatus.Idle,
                    neuralSeparationState = NeuralSeparationState.Idle,
                    stemCacheBytes = 0L,
                    latestExport = InstrumentalExportEvent(
                        trackId = 42L,
                        trackTitle = "Midnight Echo",
                        fileName = "Midnight Echo (Instrumental).m4a",
                        success = true,
                        message = "Saved",
                        displayLocation = "Music/Cadence/Midnight Echo (Instrumental).m4a",
                        savedContentUri = "content://media/external/audio/media/999"
                    ),
                    modelsExpanded = false,
                    accentColor = Color(0xFF2563EB),
                    horizontalPadding = 16.dp,
                    onPickLibrarySong = {},
                    onBrowseAudioFile = {},
                    onToggleModelsExpanded = {},
                    onSeparateAndSave = { extractedTrack = it },
                    onCancelSeparation = {},
                    onPreviewLive = {},
                    onPlaySaved = { playedUri = it },
                    onDismissSaved = {},
                    onSelectAiModel = {},
                    onDownloadAiModel = {},
                    onCancelModelDownload = {},
                    onDeleteAiModel = {},
                    onClearStemCache = {}
                )
            }
        }

        composeRule.onNodeWithTag("vocal_remover_file_extractor_tab").assertIsDisplayed()
        composeRule.onNodeWithTag("vocal_remover_file_pick_library_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("vocal_remover_file_browse_btn").assertIsDisplayed()
        composeRule.onNodeWithText("Saves automatically to Music/Cadence").assertIsDisplayed()
        composeRule.onNodeWithTag("karaoke_export_folder_btn").assertDoesNotExist()

        composeRule.onNodeWithTag("vocal_remover_extract_save_btn").performClick()
        assertEquals(42L, extractedTrack?.id)

        composeRule.onNodeWithTag("vocal_remover_saved_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("vocal_remover_play_saved_btn").performScrollTo().performClick()
        assertEquals("content://media/external/audio/media/999", playedUri)
    }

    @Test
    fun `vocal remover player card supports A B vocal free toggle and quick save`() {
        val sampleTrack = TrackEntity(
            id = 7L,
            contentUri = "content://media/external/audio/media/7",
            title = "Neon Horizon",
            artist = "Synthwave",
            album = "Pulse",
            durationMs = 180_000L
        )
        var toggledEnabled: Boolean? = null
        var quickSaved = false

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                VocalRemoverPlayerCard(
                    track = sampleTrack,
                    isPlaying = true,
                    positionMs = 45_000L,
                    durationMs = 180_000L,
                    settings = AppSettingsSnapshot(karaokeEnabled = true),
                    neuralSeparationState = NeuralSeparationState.Idle,
                    isAiStemReady = true,
                    accentColor = Color(0xFF2563EB),
                    horizontalPadding = 16.dp,
                    onTogglePlayPause = {},
                    onSeekToMs = {},
                    onPickTrack = {},
                    onToggleVocalFree = { toggledEnabled = it },
                    onSaveInstrumental = { quickSaved = true }
                )
            }
        }

        composeRule.onNodeWithTag("vocal_remover_ab_toggle_btn").performClick()
        assertEquals(false, toggledEnabled)

        composeRule.onNodeWithTag("vocal_remover_quick_save_btn").performClick()
        assertTrue(quickSaved)
    }

    @Test
    fun `create playlist dialog validates duplicate names without vibe templates or track tabs`() {
        var createdName: String? = null
        var createdDesc: String? = null
        var dismissed = false

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                CreatePlaylistDialog(
                    existingPlaylistNames = setOf("Favorites"),
                    onCreate = { name, desc ->
                        createdName = name
                        createdDesc = desc
                    },
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("create_playlist_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("create_playlist_tab_tracks").assertDoesNotExist()
        // Default name "New Playlist" is pre-filled and immediately creatable
        composeRule.onNodeWithTag("confirm_create_playlist_btn").assertIsEnabled()

        // Clearing name disables creation until a name or default is supplied
        composeRule.onNodeWithTag("new_playlist_name_input").performTextClearance()
        composeRule.onNodeWithTag("confirm_create_playlist_btn").assertIsNotEnabled()

        // Duplicate name blocks creation
        composeRule.onNodeWithTag("new_playlist_name_input").performTextInput("Favorites")
        composeRule.onNodeWithTag("confirm_create_playlist_btn").assertIsNotEnabled()

        // Clear and enter a valid playlist name + description
        composeRule.onNodeWithTag("new_playlist_name_input").performTextClearance()
        composeRule.onNodeWithTag("new_playlist_name_input").performTextInput("  Night Drive  ")
        composeRule.onNodeWithTag("new_playlist_desc_input").performTextInput("Late city cruise")
        composeRule.onNodeWithTag("confirm_create_playlist_btn").assertIsEnabled()

        // Create playlist
        composeRule.onNodeWithTag("confirm_create_playlist_btn").performClick()
        composeRule.waitForIdle()

        assertEquals("Night Drive", createdName)
        assertEquals("Late city cruise", createdDesc)
        assertTrue(dismissed)
    }

    @Test
    fun `create playlist dialog increments default name to New Playlist 2 when New Playlist already exists`() {
        var createdName: String? = null

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                CreatePlaylistDialog(
                    existingPlaylistNames = setOf("new playlist", "Favorites"),
                    onCreate = { name, _ -> createdName = name },
                    onDismiss = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_create_playlist_btn").assertIsEnabled()
        composeRule.onNodeWithTag("confirm_create_playlist_btn").performClick()
        composeRule.waitForIdle()

        assertEquals("New Playlist 2", createdName)
    }

    @Test
    fun `persistent mini player shows loading spinner in place of play pause when buffering`() {
        val sampleTrack = TrackEntity(
            id = 55L,
            contentUri = "content://media/external/audio/media/55",
            title = "Stream Echo",
            artist = "Cadence",
            album = "Live",
            durationMs = 200_000L
        )
        val progressFlow = MutableStateFlow(PlaybackProgressState(positionMs = 45_000L, durationMs = 200_000L))
        var toggleClicks = 0

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                PersistentMiniPlayer(
                    track = sampleTrack,
                    isPlaying = false,
                    isBuffering = true,
                    progressFlow = progressFlow,
                    onOpenNowPlaying = {},
                    onTogglePlayPause = { toggleClicks++ },
                    onNext = {}
                )
            }
        }

        composeRule.onNodeWithTag("mini_play_pause").assertIsDisplayed()
        composeRule.onNodeWithTag("mini_play_buffering_spinner").assertIsDisplayed()
        composeRule.onNodeWithTag("mini_play_pause").performClick()
        assertEquals(1, toggleClicks)
    }

    @Test
    fun `vocal remover defaults to pause and loading mode`() {
        val defaults = AppSettingsSnapshot()
        assertEquals(KaraokeUnloadedSegmentMode.WAIT_LOADING, defaults.karaokeUnloadedSegmentMode)

        val processor = KaraokeAudioProcessor()
        assertEquals(KaraokeUnloadedSegmentMode.WAIT_LOADING, processor.unloadedBehavior)
    }

    @Test
    fun `vocal remover screen in file mode hides live playback ui and tab switcher`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)

        assertFalse(CadenceRoute.ToolVocalRemover().liveMode)

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                VocalRemoverScreen(
                    viewModel = vm,
                    liveMode = false,
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("vocal_remover_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("vocal_remover_file_extractor_tab").assertIsDisplayed()
        composeRule.onNodeWithTag("vocal_remover_tab_live").assertDoesNotExist()
        composeRule.onNodeWithTag("vocal_remover_tab_file").assertDoesNotExist()
        composeRule.onNodeWithTag("vocal_remover_player_card").assertDoesNotExist()
        composeRule.onNodeWithTag("vocal_remover_master_switch").assertDoesNotExist()
    }

    @Test
    fun `vocal remover screen in live mode hides file extractor ui and tab switcher`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)

        assertTrue(CadenceRoute.ToolVocalRemover(liveMode = true).liveMode)

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                VocalRemoverScreen(
                    viewModel = vm,
                    liveMode = true,
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("vocal_remover_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("vocal_remover_master_switch").assertIsDisplayed()
        composeRule.onNodeWithTag("vocal_remover_player_card").assertIsDisplayed()
        composeRule.onNodeWithTag("vocal_remover_tab_live").assertDoesNotExist()
        composeRule.onNodeWithTag("vocal_remover_tab_file").assertDoesNotExist()
        composeRule.onNodeWithTag("vocal_remover_file_extractor_tab").assertDoesNotExist()
    }

    @Test
    fun `post create playlist track picker allows picking tracks and skipping`() {
        val tracks = listOf(
            TrackEntity(id = 10L, contentUri = "content://audio/10", title = "Starlight", artist = "Muse", album = "BH&R", durationMs = 240_000L),
            TrackEntity(id = 20L, contentUri = "content://audio/20", title = "Daydream", artist = "Tame", album = "LP", durationMs = 190_000L)
        )
        var confirmedIds: List<Long>? = null
        var skippedCount = 0

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                PlaylistTrackPickerScreen(
                    playlistName = "Night Drive",
                    allTracks = tracks,
                    onConfirm = { ids -> confirmedIds = ids },
                    onSkip = { skippedCount++ }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("playlist_track_picker_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("playlist_track_picker_add_btn").assertIsNotEnabled()
        composeRule.onNodeWithTag("playlist_track_picker_skip_btn").assertIsEnabled()

        // Search and pick a track
        composeRule.onNodeWithTag("playlist_track_picker_search").performTextInput("Star")
        composeRule.onNodeWithText("Starlight").performClick()
        composeRule.onNodeWithTag("playlist_track_picker_add_btn").assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(10L), confirmedIds)

        // Skip button triggers onSkip
        composeRule.onNodeWithTag("playlist_track_picker_skip_btn").performClick()
        assertEquals(1, skippedCount)
    }

    @Test
    fun `library track picker supports browsing albums tab, drilling down, and selecting album tracks`() {
        val tracks = listOf(
            TrackEntity(id = 10L, contentUri = "content://audio/10", title = "Starlight", artist = "Muse", album = "BH&R", albumId = 101L, durationMs = 240_000L),
            TrackEntity(id = 20L, contentUri = "content://audio/20", title = "Daydream", artist = "Tame", album = "Innerspeaker", albumId = 102L, durationMs = 190_000L)
        )
        var confirmedIds: List<Long>? = null

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                PlaylistTrackPickerScreen(
                    playlistName = "Album Picks",
                    allTracks = tracks,
                    onConfirm = { ids -> confirmedIds = ids },
                    onSkip = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("library_picker_tab_1").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("BH&R").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("library_picker_drill_select_all_btn").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("playlist_track_picker_add_btn").assertIsEnabled().performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(10L), confirmedIds)
    }
}
