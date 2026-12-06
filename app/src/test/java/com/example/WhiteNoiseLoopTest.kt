package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.CADENCE_LOOP_TAG
import com.example.data.db.TrackEntity
import com.example.data.db.isCadenceLoopTrack
import com.example.player.WhiteNoiseEngine
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WhiteNoiseLoopTest {

    @Test
    fun `renderMixToWavFile writes valid 16-bit 44kHz stereo PCM WAV with non-zero audio`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = WhiteNoiseEngine(context)
        val outFile = File(context.cacheDir, "test_loop_${System.currentTimeMillis()}.wav")
        try {
            val durationSec = 2
            val res = engine.renderMixToWavFile(outFile, durationSec = durationSec)
            assertTrue("Expected WAV render to succeed", res.isSuccess)
            assertTrue("Expected WAV output file to exist", outFile.exists())

            val expectedDataBytes = durationSec * WhiteNoiseEngine.SAMPLE_RATE * 4
            assertEquals(44 + expectedDataBytes, outFile.length().toInt())

            val bytes = outFile.readBytes()
            val riff = String(bytes, 0, 4, Charsets.US_ASCII)
            val wave = String(bytes, 8, 4, Charsets.US_ASCII)
            val fmt = String(bytes, 12, 4, Charsets.US_ASCII)
            val data = String(bytes, 36, 4, Charsets.US_ASCII)
            assertEquals("RIFF", riff)
            assertEquals("WAVE", wave)
            assertEquals("fmt ", fmt)
            assertEquals("data", data)

            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            assertEquals(1.toShort(), bb.getShort(20)) // PCM format
            assertEquals(2.toShort(), bb.getShort(22)) // Stereo channels
            assertEquals(WhiteNoiseEngine.SAMPLE_RATE, bb.getInt(24))
            assertEquals(16.toShort(), bb.getShort(34)) // 16-bit depth
            assertEquals(expectedDataBytes, bb.getInt(40))

            var sumSquares = 0.0
            val sampleCount = expectedDataBytes / 2
            var i = 44
            while (i + 1 < bytes.size) {
                val sample = bb.getShort(i).toInt()
                sumSquares += sample.toDouble() * sample.toDouble()
                i += 2
            }
            val rms = kotlin.math.sqrt(sumSquares / sampleCount.toDouble())
            assertTrue("Expected non-silent rendered white noise loop (rms=$rms)", rms > 10.0)
        } finally {
            outFile.delete()
        }
    }

    @Test
    fun `buildMixTitle uses active preset name or top enabled channels`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = WhiteNoiseEngine(context)

        // Default state has preset "rainy_study" ("Rainy Study")
        assertEquals("Rainy Study", engine.buildMixTitle())

        // Toggling a channel clears preset and formats channel blend title
        engine.clearAllChannels()
        assertEquals("Custom Soundscape", engine.buildMixTitle())

        engine.setChannelVolume("pink", 0.7f)
        assertEquals("Pink Noise", engine.buildMixTitle())

        engine.setChannelVolume("ocean", 0.85f)
        assertEquals("Ocean Surf & Pink Noise", engine.buildMixTitle())
    }

    @Test
    fun `isCadenceLoopTrack matches CADENCE_LOOP custom tag case-insensitively`() {
        val loopTrack = TrackEntity(
            contentUri = "file:///data/user/0/com.example/files/soundscapes/rain.wav",
            title = "Rainy Study",
            customTags = "ambient, $CADENCE_LOOP_TAG"
        )
        val lowercaseLoop = loopTrack.copy(customTags = "cadence_loop")
        val regularTrack = loopTrack.copy(customTags = "workout, rock")

        assertTrue(loopTrack.isCadenceLoopTrack())
        assertTrue(lowercaseLoop.isCadenceLoopTrack())
        assertFalse(regularTrack.isCadenceLoopTrack())
    }
}
