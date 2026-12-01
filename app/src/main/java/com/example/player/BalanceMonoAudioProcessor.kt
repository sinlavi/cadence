package com.example.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.abs

/**
 * Pure-Kotlin real-time stereo L/R balance & mono downmix processor for Media3.
 * Supports 16-bit PCM and 32-bit float stereo streams.
 */
@OptIn(UnstableApi::class)
class BalanceMonoAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var balance: Float = 0f
        private set

    @Volatile
    var monoEnabled: Boolean = false
        private set

    fun setConfig(stereoBalance: Float, mono: Boolean) {
        balance = stereoBalance.coerceIn(-1f, 1f)
        monoEnabled = mono
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.channelCount != 2) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT, C.ENCODING_PCM_FLOAT -> inputAudioFormat
            else -> AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val bal = balance
        val mono = monoEnabled
        val out = replaceOutputBuffer(remaining)

        if (!mono && abs(bal) < 0.01f) {
            out.put(inputBuffer)
            out.flip()
            return
        }

        val leftGain = computeLeftGain(bal)
        val rightGain = computeRightGain(bal)

        when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT -> {
                while (inputBuffer.remaining() >= 4) {
                    val left = inputBuffer.short.toInt()
                    val right = inputBuffer.short.toInt()
                    val lOut: Int
                    val rOut: Int
                    if (mono) {
                        val avg = (left + right) * 0.5f
                        lOut = (avg * leftGain).toInt()
                        rOut = (avg * rightGain).toInt()
                    } else {
                        lOut = (left * leftGain).toInt()
                        rOut = (right * rightGain).toInt()
                    }
                    out.putShort(lOut.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort())
                    out.putShort(rOut.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort())
                }
            }
            C.ENCODING_PCM_FLOAT -> {
                while (inputBuffer.remaining() >= 8) {
                    val left = inputBuffer.float
                    val right = inputBuffer.float
                    if (mono) {
                        val avg = (left + right) * 0.5f
                        out.putFloat((avg * leftGain).coerceIn(-1f, 1f))
                        out.putFloat((avg * rightGain).coerceIn(-1f, 1f))
                    } else {
                        out.putFloat((left * leftGain).coerceIn(-1f, 1f))
                        out.putFloat((right * rightGain).coerceIn(-1f, 1f))
                    }
                }
            }
        }
        out.flip()
    }

    companion object {
        fun computeLeftGain(balance: Float): Float {
            val b = balance.coerceIn(-1f, 1f)
            return if (b > 0f) (1f - b).coerceIn(0f, 1f) else 1f
        }

        fun computeRightGain(balance: Float): Float {
            val b = balance.coerceIn(-1f, 1f)
            return if (b < 0f) (1f + b).coerceIn(0f, 1f) else 1f
        }
    }
}
