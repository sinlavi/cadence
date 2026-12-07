package com.example

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.TrackEntity
import com.example.player.WhiteNoiseConfig
import com.example.player.WhiteNoiseEngine
import com.example.player.WhiteNoiseLayerId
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
    fun `renderPreviewTrack writes valid 16-bit 44kHz stereo PCM WAV with non-zero audio`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val durationSec = 12
        val config = WhiteNoiseConfig(
            presetName = "Test Rain",
            layers = mapOf(WhiteNoiseLayerId.PINK to 0.7f, WhiteNoiseLayerId.RAIN to 0.4f),
            loopDurationSec = durationSec
        )
        val previewTrack = WhiteNoiseEngine.renderPreviewTrack(context, config)
        val outFile = File(Uri.parse(previewTrack.contentUri).path!!)
        try {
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
    fun `hasActiveSound checks master gain and active layers`() {
        assertTrue(
            WhiteNoiseEngine.hasActiveSound(
                WhiteNoiseConfig(layers = mapOf(WhiteNoiseLayerId.BROWN to 0.5f), masterGain = 0.8f)
            )
        )
        assertFalse(
            WhiteNoiseEngine.hasActiveSound(
                WhiteNoiseConfig(layers = emptyMap(), masterGain = 0.8f)
            )
        )
        assertFalse(
            WhiteNoiseEngine.hasActiveSound(
                WhiteNoiseConfig(layers = mapOf(WhiteNoiseLayerId.BROWN to 0.5f), masterGain = 0.0f)
            )
        )
    }

    @Test
    fun `isWhiteNoiseTrack matches cadence_loop custom tag case-insensitively`() {
        val loopTrack = TrackEntity(
            contentUri = "file:///data/user/0/com.example/files/soundscapes/rain.wav",
            title = "Rainy Study",
            customTags = "ambient, CADENCE_LOOP"
        )
        val lowercaseLoop = loopTrack.copy(customTags = "cadence_loop")
        val regularTrack = loopTrack.copy(customTags = "workout, rock")

        assertTrue(WhiteNoiseEngine.isWhiteNoiseTrack(loopTrack))
        assertTrue(WhiteNoiseEngine.isWhiteNoiseTrack(lowercaseLoop))
        assertFalse(WhiteNoiseEngine.isWhiteNoiseTrack(regularTrack))
    }
}
