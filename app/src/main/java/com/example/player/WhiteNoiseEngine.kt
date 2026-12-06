package com.example.player

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

enum class WhiteNoiseCategory(val label: String) {
    COLORS("Colors"),
    NATURE("Nature"),
    COZY("Cozy"),
    FOCUS("Focus")
}

@Immutable
data class WhiteNoiseChannel(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: WhiteNoiseCategory,
    val enabled: Boolean = false,
    val volume: Float = 0.55f
)

@Immutable
data class WhiteNoisePreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val channelVolumes: Map<String, Float>,
    val toneWarmth: Float = 0.55f,
    val stereoWidth: Float = 0.75f
)

@Immutable
data class WhiteNoiseUiState(
    val isPlaying: Boolean = false,
    val masterVolume: Float = 0.72f,
    val toneWarmth: Float = 0.55f,
    val stereoWidth: Float = 0.75f,
    val mixWithMusic: Boolean = false,
    val isRenderingTrack: Boolean = false,
    val activeTrackLoopUri: String? = null,
    val loopDurationSec: Int = 20,
    val sleepTimerMinutes: Int? = null,
    val remainingTimerSeconds: Long = 0L,
    val activePresetId: String? = "rainy_study",
    val channels: List<WhiteNoiseChannel> = WhiteNoiseEngine.defaultChannels(),
    val waveformBars: List<Float> = List(24) { 0.08f },
    val statusNotice: String? = null
) {
    val activeChannelCount: Int get() = channels.count { it.enabled && it.volume > 0.01f }
    val isPlayingAsTrack: Boolean get() = !mixWithMusic
}

class WhiteNoiseEngine(
    private val context: Context,
    private val playerConnectionProvider: (() -> PlayerConnection)? = null
) {
    companion object {
        const val SAMPLE_RATE = 44100
        private const val BUFFER_FRAMES = 1024

        fun defaultChannels(): List<WhiteNoiseChannel> = listOf(
            WhiteNoiseChannel("white", "White Noise", "Crisp full-spectrum acoustic masking", WhiteNoiseCategory.COLORS, enabled = false, volume = 0.45f),
            WhiteNoiseChannel("pink", "Pink Noise", "Natural balanced -3 dB/oct warmth", WhiteNoiseCategory.COLORS, enabled = false, volume = 0.62f),
            WhiteNoiseChannel("brown", "Brownian Noise", "Deep soothing low-frequency blanket", WhiteNoiseCategory.COLORS, enabled = false, volume = 0.64f),
            WhiteNoiseChannel("violet", "Violet Air", "Crisp high-shelf air hiss relief", WhiteNoiseCategory.COLORS, enabled = false, volume = 0.36f),
            WhiteNoiseChannel("rain", "Steady Rain", "Soft rooftop rainfall & micro-drops", WhiteNoiseCategory.NATURE, enabled = true, volume = 0.68f),
            WhiteNoiseChannel("thunder", "Distant Thunder", "Rolling storm swells & soft rumbles", WhiteNoiseCategory.NATURE, enabled = false, volume = 0.45f),
            WhiteNoiseChannel("ocean", "Ocean Surf", "Slow rhythmic tidal wave crests", WhiteNoiseCategory.NATURE, enabled = false, volume = 0.58f),
            WhiteNoiseChannel("wind", "Pine Forest Wind", "Breathing canopy air resonance", WhiteNoiseCategory.NATURE, enabled = false, volume = 0.48f),
            WhiteNoiseChannel("fire", "Fireplace Crackle", "Warm hearth glow & timber pops", WhiteNoiseCategory.COZY, enabled = true, volume = 0.42f),
            WhiteNoiseChannel("fan", "Studio Box Fan", "Smooth steady airflow motor hum", WhiteNoiseCategory.COZY, enabled = false, volume = 0.52f),
            WhiteNoiseChannel("crickets", "Night Crickets", "Gentle summer dusk chorus", WhiteNoiseCategory.COZY, enabled = false, volume = 0.38f),
            WhiteNoiseChannel("focus_40hz", "40Hz Gamma Pad", "Warm harmonic drone for deep work", WhiteNoiseCategory.FOCUS, enabled = false, volume = 0.40f)
        )

        val builtInPresets: List<WhiteNoisePreset> = listOf(
            WhiteNoisePreset(
                id = "rainy_study",
                name = "Rainy Study",
                subtitle = "Steady rainfall + warm hearth",
                channelVolumes = mapOf("rain" to 0.68f, "fire" to 0.42f, "thunder" to 0.22f),
                toneWarmth = 0.56f,
                stereoWidth = 0.78f
            ),
            WhiteNoisePreset(
                id = "deep_sleep",
                name = "Deep Sleep",
                subtitle = "Brown blanket + quiet rain",
                channelVolumes = mapOf("brown" to 0.70f, "rain" to 0.34f, "fan" to 0.20f),
                toneWarmth = 0.34f,
                stereoWidth = 0.65f
            ),
            WhiteNoisePreset(
                id = "laser_focus",
                name = "Focus 40Hz",
                subtitle = "Pink masking + gamma harmonic pad",
                channelVolumes = mapOf("pink" to 0.58f, "focus_40hz" to 0.44f),
                toneWarmth = 0.52f,
                stereoWidth = 0.70f
            ),
            WhiteNoisePreset(
                id = "stormy_cabin",
                name = "Stormy Cabin",
                subtitle = "Heavy storm + fireplace",
                channelVolumes = mapOf("rain" to 0.66f, "thunder" to 0.56f, "wind" to 0.42f, "fire" to 0.38f),
                toneWarmth = 0.48f,
                stereoWidth = 0.88f
            ),
            WhiteNoisePreset(
                id = "midnight_porch",
                name = "Midnight Porch",
                subtitle = "Surf + forest breeze + crickets",
                channelVolumes = mapOf("ocean" to 0.56f, "wind" to 0.34f, "crickets" to 0.34f),
                toneWarmth = 0.50f,
                stereoWidth = 0.85f
            )
        )
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow(WhiteNoiseUiState())
    val state: StateFlow<WhiteNoiseUiState> = _state.asStateFlow()

    @Volatile
    private var engineRunning = false
    private var audioJob: Job? = null
    private var timerJob: Job? = null
    private var trackRenderJob: Job? = null
    private var trackDebounceJob: Job? = null
    private var trackWaveJob: Job? = null
    private var observerStarted = false
    private var lastRenderedSignature: String? = null

    @Volatile
    private var timerFadeGain = 1.0f

    private fun ensureTrackObserverStarted() {
        if (observerStarted) return
        val provider = playerConnectionProvider ?: return
        observerStarted = true
        scope.launch {
            val pc = runCatching { provider() }.getOrNull() ?: return@launch
            pc.uiState.collect { playerUi ->
                val activeUri = _state.value.activeTrackLoopUri ?: return@collect
                val curTrack = playerUi.currentTrack
                if (curTrack == null || curTrack.contentUri != activeUri) {
                    if (!engineRunning) {
                        trackWaveJob?.cancel()
                        trackWaveJob = null
                        _state.update {
                            it.copy(
                                activeTrackLoopUri = null,
                                isPlaying = false,
                                waveformBars = List(24) { 0.08f }
                            )
                        }
                    }
                } else if (!_state.value.mixWithMusic && !engineRunning) {
                    val nowPlaying = playerUi.isPlaying
                    if (_state.value.isPlaying != nowPlaying || _state.value.isRenderingTrack) {
                        _state.update { it.copy(isPlaying = nowPlaying) }
                        if (nowPlaying) {
                            startTrackVisualizerLoop()
                        } else {
                            trackWaveJob?.cancel()
                            trackWaveJob = null
                            _state.update { it.copy(waveformBars = List(24) { 0.08f }) }
                        }
                    }
                }
            }
        }
    }

    private fun mixSignature(snap: WhiteNoiseUiState): String = buildString {
        append(snap.masterVolume).append('|')
        append(snap.toneWarmth).append('|')
        append(snap.stereoWidth).append('|')
        append(snap.loopDurationSec).append('|')
        snap.channels.forEach {
            if (it.enabled) append(it.id).append(':').append((it.volume * 100).toInt()).append(';')
        }
    }

    fun buildMixTitle(snapshot: WhiteNoiseUiState = _state.value): String {
        val preset = snapshot.activePresetId?.let { id -> builtInPresets.firstOrNull { it.id == id } }
        if (preset != null) return preset.name
        val active = snapshot.channels
            .filter { it.enabled && it.volume > 0.02f }
            .sortedByDescending { it.volume }
            .take(2)
            .map { it.title }
        return when {
            active.isEmpty() -> "Custom Soundscape"
            active.size == 1 -> active.first()
            else -> "${active[0]} & ${active[1]}"
        }
    }

    fun setMasterVolume(volume: Float) {
        _state.update { it.copy(masterVolume = volume.coerceIn(0f, 1f)) }
        scheduleTrackRefreshIfPlaying()
    }

    fun setToneWarmth(warmth: Float) {
        _state.update { it.copy(toneWarmth = warmth.coerceIn(0f, 1f)) }
        scheduleTrackRefreshIfPlaying()
    }

    fun setStereoWidth(width: Float) {
        _state.update { it.copy(stereoWidth = width.coerceIn(0f, 1f)) }
        scheduleTrackRefreshIfPlaying()
    }

    fun setMixWithMusic(mix: Boolean) {
        val prev = _state.value.mixWithMusic
        if (prev == mix) return
        val wasPlaying = _state.value.isPlaying
        _state.update { it.copy(mixWithMusic = mix, statusNotice = null) }
        if (wasPlaying) {
            if (mix) {
                // Switch from ExoPlayer Track mode to AudioTrack background layer
                pauseTrackLoopIfActive()
                startLiveAudioTrackLayer()
            } else {
                // Switch from AudioTrack layer to ExoPlayer Track mode (with MiniPlayer)
                stopLiveAudioTrackOnly()
                startAsTrackLoop(forceRerender = true)
            }
        }
    }

    fun toggleChannel(channelId: String) {
        _state.update { cur ->
            val updated = cur.channels.map { ch ->
                if (ch.id == channelId) ch.copy(enabled = !ch.enabled) else ch
            }
            cur.copy(channels = updated, activePresetId = null)
        }
        if (_state.value.isPlaying && _state.value.activeChannelCount == 0) {
            stop()
        } else {
            scheduleTrackRefreshIfPlaying()
        }
    }

    fun setChannelVolume(channelId: String, volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _state.update { cur ->
            val updated = cur.channels.map { ch ->
                if (ch.id == channelId) {
                    ch.copy(volume = clamped, enabled = if (clamped > 0.02f) true else ch.enabled)
                } else {
                    ch
                }
            }
            cur.copy(channels = updated, activePresetId = null)
        }
        scheduleTrackRefreshIfPlaying()
    }

    fun applyPreset(preset: WhiteNoisePreset, autoStart: Boolean = true) {
        _state.update { cur ->
            val updated = cur.channels.map { ch ->
                val targetVol = preset.channelVolumes[ch.id]
                if (targetVol != null) {
                    ch.copy(enabled = true, volume = targetVol.coerceIn(0f, 1f))
                } else {
                    ch.copy(enabled = false)
                }
            }
            cur.copy(
                channels = updated,
                toneWarmth = preset.toneWarmth,
                stereoWidth = preset.stereoWidth,
                activePresetId = preset.id,
                statusNotice = null
            )
        }
        if (autoStart) {
            if (_state.value.mixWithMusic) {
                if (!_state.value.isPlaying) startLiveAudioTrackLayer()
            } else {
                startAsTrackLoop(forceRerender = true)
            }
        } else {
            scheduleTrackRefreshIfPlaying()
        }
    }

    fun resetToDefaultMix() {
        val wasPlaying = _state.value.isPlaying
        applyPreset(builtInPresets.first(), autoStart = wasPlaying)
        _state.update {
            it.copy(
                masterVolume = 0.72f,
                toneWarmth = builtInPresets.first().toneWarmth,
                stereoWidth = builtInPresets.first().stereoWidth
            )
        }
    }

    fun clearAllChannels() {
        stop()
        _state.update { cur ->
            cur.copy(
                channels = cur.channels.map { it.copy(enabled = false) },
                activePresetId = null
            )
        }
    }

    fun setSleepTimer(minutes: Int?) {
        timerJob?.cancel()
        timerFadeGain = 1.0f
        if (minutes == null || minutes <= 0) {
            _state.update { it.copy(sleepTimerMinutes = null, remainingTimerSeconds = 0L) }
            return
        }
        val totalSec = minutes * 60L
        _state.update { it.copy(sleepTimerMinutes = minutes, remainingTimerSeconds = totalSec) }
        timerJob = scope.launch {
            var remaining = totalSec
            while (isActive && remaining > 0L) {
                delay(1000L)
                if (!_state.value.isPlaying) continue
                remaining--
                timerFadeGain = if (remaining <= 15L) {
                    val t = remaining.toFloat() / 15f
                    (0.5f * (1f - cos(PI.toFloat() * t))).coerceIn(0f, 1f)
                } else {
                    1.0f
                }
                _state.update { it.copy(remainingTimerSeconds = remaining) }
            }
            if (isActive && remaining <= 0L) {
                stop()
                timerFadeGain = 1.0f
                _state.update { it.copy(sleepTimerMinutes = null, remainingTimerSeconds = 0L) }
            }
        }
    }

    fun togglePlayPause() {
        ensureTrackObserverStarted()
        val snap = _state.value
        val provider = playerConnectionProvider
        if (!snap.mixWithMusic && provider != null) {
            val pc = runCatching { provider.invoke() }.getOrNull()
            val curUri = pc?.uiState?.value?.currentTrack?.contentUri
            val sameLoopLoaded = snap.activeTrackLoopUri != null &&
                curUri == snap.activeTrackLoopUri &&
                lastRenderedSignature == mixSignature(snap)
            if (sameLoopLoaded && pc != null) {
                pc.togglePlayPause()
                return
            }
            if (snap.isPlaying) {
                pauseTrackLoopIfActive()
            } else {
                startAsTrackLoop(forceRerender = true)
            }
        } else {
            if (snap.isPlaying) {
                stop()
            } else {
                start()
            }
        }
    }

    fun start() {
        ensureTrackObserverStarted()
        if (_state.value.activeChannelCount == 0) {
            _state.update { cur ->
                cur.copy(channels = cur.channels.map {
                    if (it.id == "rain") it.copy(enabled = true) else it
                })
            }
        }
        if (!_state.value.mixWithMusic && playerConnectionProvider != null) {
            startAsTrackLoop(forceRerender = true)
        } else {
            startLiveAudioTrackLayer()
        }
    }

    fun stop() {
        trackDebounceJob?.cancel()
        trackRenderJob?.cancel()
        stopLiveAudioTrackOnly()
        pauseTrackLoopIfActive()
        trackWaveJob?.cancel()
        trackWaveJob = null
        timerFadeGain = 1.0f
        _state.update {
            it.copy(
                isPlaying = false,
                isRenderingTrack = false,
                waveformBars = List(24) { 0.08f }
            )
        }
    }

    private fun stopLiveAudioTrackOnly() {
        engineRunning = false
        audioJob?.cancel()
        audioJob = null
    }

    private fun pauseTrackLoopIfActive() {
        val pc = playerConnectionProvider?.let { runCatching { it() }.getOrNull() } ?: return
        val activeUri = _state.value.activeTrackLoopUri
        val cur = pc.uiState.value.currentTrack
        if (activeUri != null && cur?.contentUri == activeUri && pc.uiState.value.isPlaying) {
            pc.togglePlayPause()
        }
    }

    private fun scheduleTrackRefreshIfPlaying() {
        val snap = _state.value
        if (snap.mixWithMusic || !snap.isPlaying || playerConnectionProvider == null) return
        if (snap.activeChannelCount == 0) return
        trackDebounceJob?.cancel()
        trackDebounceJob = scope.launch {
            delay(750L)
            if (_state.value.isPlaying && !_state.value.mixWithMusic) {
                startAsTrackLoop(forceRerender = false)
            }
        }
    }

    private fun startAsTrackLoop(forceRerender: Boolean) {
        ensureTrackObserverStarted()
        val pc = playerConnectionProvider?.let { runCatching { it() }.getOrNull() } ?: run {
            startLiveAudioTrackLayer()
            return
        }
        if (_state.value.activeChannelCount == 0) {
            _state.update { cur ->
                cur.copy(channels = cur.channels.map {
                    if (it.id == "rain") it.copy(enabled = true) else it
                })
            }
        }
        val snap = _state.value
        val sig = mixSignature(snap)
        val curUri = pc.uiState.value.currentTrack?.contentUri
        if (!forceRerender &&
            snap.activeTrackLoopUri != null &&
            curUri == snap.activeTrackLoopUri &&
            lastRenderedSignature == sig
        ) {
            if (!pc.uiState.value.isPlaying) {
                pc.togglePlayPause()
            }
            return
        }

        stopLiveAudioTrackOnly()
        trackRenderJob?.cancel()
        trackRenderJob = scope.launch(Dispatchers.IO) {
            _state.update { it.copy(isRenderingTrack = true, statusNotice = null) }
            val liveDir = java.io.File(context.cacheDir, "white_noise_live").apply { mkdirs() }
            liveDir.listFiles()?.forEach { old ->
                if (old.isFile && android.net.Uri.fromFile(old).toString() != _state.value.activeTrackLoopUri) {
                    runCatching { old.delete() }
                }
            }
            val durationSec = snap.loopDurationSec.coerceIn(10, 60)
            val outFile = java.io.File(liveDir, "soundscape_loop_${System.currentTimeMillis()}.wav")
            val res = renderMixToWavFile(outFile, durationSec = durationSec, snapshot = snap)
            if (!isActive) return@launch
            res.onSuccess { wavFile ->
                val uriStr = android.net.Uri.fromFile(wavFile).toString()
                val title = buildMixTitle(snap)
                val track = com.example.data.db.TrackEntity(
                    id = -100L,
                    contentUri = uriStr,
                    filePath = wavFile.absolutePath,
                    fileName = wavFile.name,
                    folderPath = wavFile.parentFile?.absolutePath.orEmpty(),
                    folderName = "Soundscapes",
                    title = title,
                    artist = "Cadence Soundscapes",
                    album = "Ambient Loop",
                    genre = "White Noise",
                    durationMs = durationSec * 1000L,
                    fileSizeBytes = wavFile.length(),
                    format = "WAV",
                    codec = "PCM 16-bit",
                    bitrateKbps = 1411,
                    sampleRateHz = SAMPLE_RATE,
                    bitDepth = 16,
                    channels = 2,
                    customTags = com.example.data.db.CADENCE_LOOP_TAG,
                    isAvailable = true
                )
                lastRenderedSignature = sig
                _state.update {
                    it.copy(
                        isRenderingTrack = false,
                        activeTrackLoopUri = uriStr,
                        isPlaying = true,
                        statusNotice = null
                    )
                }
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    pc.playSoundscapeLoopTrack(track, enableRepeatOne = true)
                }
                startTrackVisualizerLoop()
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isRenderingTrack = false,
                        isPlaying = false,
                        statusNotice = err.localizedMessage ?: "Failed to prepare soundscape track."
                    )
                }
            }
        }
    }

    private fun startTrackVisualizerLoop() {
        if (trackWaveJob?.isActive == true) return
        trackWaveJob = scope.launch {
            var phase = 0f
            while (isActive && _state.value.isPlaying && !_state.value.mixWithMusic && !engineRunning) {
                val snap = _state.value
                val energy = (snap.channels.filter { it.enabled }.sumOf { it.volume.toDouble() }.toFloat() * 0.45f)
                    .coerceIn(0.15f, 1.0f) * snap.masterVolume.coerceIn(0.2f, 1f)
                phase += 0.28f
                val bars = List(24) { idx ->
                    val wave = 0.5f + 0.5f * sin(phase + idx * 0.55f)
                    val wobble = 0.5f + 0.5f * cos(phase * 0.7f - idx * 0.35f)
                    (0.10f + energy * (0.45f * wave + 0.35f * wobble)).coerceIn(0.08f, 1.0f)
                }
                _state.update { cur ->
                    if (cur.isPlaying && !cur.mixWithMusic && !engineRunning) cur.copy(waveformBars = bars) else cur
                }
                delay(75L)
            }
        }
    }

    private fun startLiveAudioTrackLayer() {
        if (engineRunning) return
        trackWaveJob?.cancel()
        trackWaveJob = null
        timerFadeGain = 1.0f
        engineRunning = true
        _state.update { it.copy(isPlaying = true, isRenderingTrack = false, statusNotice = null) }
        audioJob?.cancel()
        audioJob = scope.launch(Dispatchers.IO) {
            runAudioLoop()
        }
    }

    suspend fun renderMixToWavFile(
        outputFile: java.io.File,
        durationSec: Int = 30,
        snapshot: WhiteNoiseUiState = _state.value
    ): Result<java.io.File> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        runCatching {
            val safeDuration = durationSec.coerceIn(2, 600)
            val effectiveSnap = if (snapshot.activeChannelCount == 0) {
                snapshot.copy(channels = snapshot.channels.map {
                    if (it.id == "rain") it.copy(enabled = true) else it
                })
            } else {
                snapshot
            }

            outputFile.parentFile?.mkdirs()
            val totalFrames = safeDuration * SAMPLE_RATE
            val crossfadeFrames = minOf((SAMPLE_RATE * 1.5).toInt(), totalFrames / 4).coerceAtLeast(1)
            val dataBytes = totalFrames.toLong() * 4L

            val synth = StereoSoundscapeSynth(SAMPLE_RATE)
            val warmupFrames = SAMPLE_RATE / 4
            val tmpL = FloatArray(BUFFER_FRAMES)
            val tmpR = FloatArray(BUFFER_FRAMES)

            // Warm up filter & gain smoothers to steady state before recording loop audio
            var remainingWarmup = warmupFrames
            while (remainingWarmup > 0) {
                val n = minOf(BUFFER_FRAMES, remainingWarmup)
                synth.renderBlock(effectiveSnap, 1.0f, tmpL, tmpR, n)
                remainingWarmup -= n
            }

            // Capture seamless pre-roll overlap for loop boundary crossfade
            val overlapL = FloatArray(crossfadeFrames)
            val overlapR = FloatArray(crossfadeFrames)
            var overlapPos = 0
            while (overlapPos < crossfadeFrames) {
                val n = minOf(BUFFER_FRAMES, crossfadeFrames - overlapPos)
                synth.renderBlock(effectiveSnap, 1.0f, tmpL, tmpR, n)
                System.arraycopy(tmpL, 0, overlapL, overlapPos, n)
                System.arraycopy(tmpR, 0, overlapR, overlapPos, n)
                overlapPos += n
            }

            java.io.BufferedOutputStream(java.io.FileOutputStream(outputFile), 64 * 1024).use { out ->
                val header = ByteArray(44)
                fun writeAscii(offset: Int, s: String) {
                    for (i in s.indices) header[offset + i] = s[i].code.toByte()
                }
                fun writeIntLE(offset: Int, v: Int) {
                    header[offset] = (v and 0xFF).toByte()
                    header[offset + 1] = ((v ushr 8) and 0xFF).toByte()
                    header[offset + 2] = ((v ushr 16) and 0xFF).toByte()
                    header[offset + 3] = ((v ushr 24) and 0xFF).toByte()
                }
                fun writeShortLE(offset: Int, v: Int) {
                    header[offset] = (v and 0xFF).toByte()
                    header[offset + 1] = ((v ushr 8) and 0xFF).toByte()
                }

                writeAscii(0, "RIFF")
                writeIntLE(4, (36L + dataBytes).toInt())
                writeAscii(8, "WAVE")
                writeAscii(12, "fmt ")
                writeIntLE(16, 16)
                writeShortLE(20, 1) // PCM
                writeShortLE(22, 2) // Stereo
                writeIntLE(24, SAMPLE_RATE)
                writeIntLE(28, SAMPLE_RATE * 4)
                writeShortLE(32, 4)
                writeShortLE(34, 16)
                writeAscii(36, "data")
                writeIntLE(40, dataBytes.toInt())
                out.write(header)

                val byteBuf = ByteArray(BUFFER_FRAMES * 4)
                val crossStart = totalFrames - crossfadeFrames
                var writtenFrames = 0
                while (writtenFrames < totalFrames) {
                    val n = minOf(BUFFER_FRAMES, totalFrames - writtenFrames)
                    synth.renderBlock(effectiveSnap, 1.0f, tmpL, tmpR, n)
                    var bIdx = 0
                    for (i in 0 until n) {
                        val absFrame = writtenFrames + i
                        var fL = tmpL[i]
                        var fR = tmpR[i]
                        if (absFrame >= crossStart) {
                            val k = absFrame - crossStart
                            val t = (k.toFloat() / crossfadeFrames.toFloat()).coerceIn(0f, 1f)
                            val fadeOut = cos(t * (PI.toFloat() * 0.5f))
                            val fadeIn = sin(t * (PI.toFloat() * 0.5f))
                            fL = fL * fadeOut + overlapL[k] * fadeIn
                            fR = fR * fadeOut + overlapR[k] * fadeIn
                        }
                        val sL = (fL * 32767f).toInt().coerceIn(-32767, 32767)
                        val sR = (fR * 32767f).toInt().coerceIn(-32767, 32767)
                        byteBuf[bIdx++] = (sL and 0xFF).toByte()
                        byteBuf[bIdx++] = ((sL ushr 8) and 0xFF).toByte()
                        byteBuf[bIdx++] = (sR and 0xFF).toByte()
                        byteBuf[bIdx++] = ((sR ushr 8) and 0xFF).toByte()
                    }
                    out.write(byteBuf, 0, n * 4)
                    writtenFrames += n
                }
                out.flush()
            }
            outputFile
        }
    }

    private fun runAudioLoop() {
        val minBuf = runCatching {
            AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            )
        }.getOrDefault(BUFFER_FRAMES * 4)
        val bufferBytes = maxOf(minBuf, BUFFER_FRAMES * 4 * 2)

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(bufferBytes)
                .build()
        }.getOrNull()

        if (track == null || track.state != AudioTrack.STATE_INITIALIZED) {
            runCatching { track?.release() }
            engineRunning = false
            _state.update {
                it.copy(
                    isPlaying = false,
                    statusNotice = "Audio output unavailable on this device."
                )
            }
            return
        }

        val synth = StereoSoundscapeSynth(SAMPLE_RATE)
        val pcmBuffer = ShortArray(BUFFER_FRAMES * 2)
        val leftBlock = FloatArray(BUFFER_FRAMES)
        val rightBlock = FloatArray(BUFFER_FRAMES)
        var frameCounter = 0

        try {
            track.play()
            while (engineRunning && scope.isActive) {
                val snap = _state.value
                synth.renderBlock(
                    snap = snap,
                    timerFade = timerFadeGain,
                    outL = leftBlock,
                    outR = rightBlock,
                    frames = BUFFER_FRAMES
                )

                var idx = 0
                for (i in 0 until BUFFER_FRAMES) {
                    val sL = (leftBlock[i] * 32767f).toInt().coerceIn(-32767, 32767).toShort()
                    val sR = (rightBlock[i] * 32767f).toInt().coerceIn(-32767, 32767).toShort()
                    pcmBuffer[idx++] = sL
                    pcmBuffer[idx++] = sR
                }
                val written = track.write(pcmBuffer, 0, pcmBuffer.size, AudioTrack.WRITE_BLOCKING)
                if (written < 0) break

                frameCounter++
                if (frameCounter % 3 == 0) {
                    val bars = List(24) { band ->
                        val start = (band * BUFFER_FRAMES) / 24
                        val end = ((band + 1) * BUFFER_FRAMES) / 24
                        var sum = 0f
                        for (j in start until end) {
                            sum += kotlin.math.abs(leftBlock[j]) + kotlin.math.abs(rightBlock[j])
                        }
                        val avg = sum / ((end - start).coerceAtLeast(1) * 2f)
                        (0.08f + avg * 2.4f).coerceIn(0.08f, 1.0f)
                    }
                    _state.update { cur ->
                        if (cur.isPlaying) cur.copy(waveformBars = bars) else cur
                    }
                }
            }
        } catch (_: Throwable) {
        } finally {
            runCatching { track.pause() }
            runCatching { track.flush() }
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }
}

private class StereoSoundscapeSynth(
    private val sampleRate: Int
) {
    // Fast xorshift PRNG (2 independent streams L/R for decorrelated natural stereo)
    private var seedL = 0x5DEECE66DL.toInt()
    private var seedR = 0x12345678

    private fun nextWhiteL(): Float {
        var x = seedL
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        seedL = x
        return (x and 0xFFFFFF) / 8388608f - 1f
    }

    private fun nextWhiteR(): Float {
        var x = seedR
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        seedR = x
        return (x and 0xFFFFFF) / 8388608f - 1f
    }

    // Paul Kellet pink filter state (L & R)
    private var pb0L = 0f; private var pb1L = 0f; private var pb2L = 0f; private var pb3L = 0f; private var pb4L = 0f; private var pb5L = 0f; private var pb6L = 0f
    private var pb0R = 0f; private var pb1R = 0f; private var pb2R = 0f; private var pb3R = 0f; private var pb4R = 0f; private var pb5R = 0f; private var pb6R = 0f

    // Brown integrator state
    private var brownL = 0f; private var brownR = 0f

    // Violet differentiator prev
    private var prevWhiteL = 0f; private var prevWhiteR = 0f

    // Rain droplet resonator
    private var rainDropEnv = 0f; private var rainDropPhase = 0f; private var rainDropFreq = 1800f
    private var rainDropPan = 0.5f

    // Thunder state
    private var thunderEnv = 0f; private var thunderLpL = 0f; private var thunderLpR = 0f

    // Ocean surf LFO
    private var surfPhase = 0.0

    // Wind bandpass / resonant sweep
    private var windPhase = 0.0; private var windLpL = 0f; private var windLpR = 0f

    // Fire crackle
    private var fireEnv = 0f; private var firePopLp = 0f; private var fireRumble = 0f

    // Fan hum
    private var fanPhase = 0.0

    // Crickets
    private var cricketCycle = 0.0; private var cricketOsc1 = 0.0; private var cricketOsc2 = 0.0

    // 40Hz gamma harmonic pad
    private var dronePhase1 = 0.0; private var dronePhase2 = 0.0; private var gammaModPhase = 0.0

    // Smoothed master tone LP & fade envelope
    private var toneLpL = 0f; private var toneLpR = 0f
    private var smoothMaster = 0f
    private val smoothedGains = HashMap<String, Float>()

    fun renderBlock(
        snap: WhiteNoiseUiState,
        timerFade: Float,
        outL: FloatArray,
        outR: FloatArray,
        frames: Int
    ) {
        val targetMaster = (snap.masterVolume * timerFade).coerceIn(0f, 1f)
        val width = snap.stereoWidth.coerceIn(0f, 1f)
        val toneAlpha = (0.04f + snap.toneWarmth * snap.toneWarmth * 0.90f).coerceIn(0.04f, 0.96f)

        var gWhite = smoothedGains["white"] ?: 0f
        var gPink = smoothedGains["pink"] ?: 0f
        var gBrown = smoothedGains["brown"] ?: 0f
        var gViolet = smoothedGains["violet"] ?: 0f
        var gRain = smoothedGains["rain"] ?: 0f
        var gThunder = smoothedGains["thunder"] ?: 0f
        var gOcean = smoothedGains["ocean"] ?: 0f
        var gWind = smoothedGains["wind"] ?: 0f
        var gFire = smoothedGains["fire"] ?: 0f
        var gFan = smoothedGains["fan"] ?: 0f
        var gCrickets = smoothedGains["crickets"] ?: 0f
        var gFocus = smoothedGains["focus_40hz"] ?: 0f

        var tWhite = 0f; var tPink = 0f; var tBrown = 0f; var tViolet = 0f
        var tRain = 0f; var tThunder = 0f; var tOcean = 0f; var tWind = 0f
        var tFire = 0f; var tFan = 0f; var tCrickets = 0f; var tFocus = 0f

        for (ch in snap.channels) {
            val v = if (ch.enabled) ch.volume else 0f
            when (ch.id) {
                "white" -> tWhite = v
                "pink" -> tPink = v
                "brown" -> tBrown = v
                "violet" -> tViolet = v
                "rain" -> tRain = v
                "thunder" -> tThunder = v
                "ocean" -> tOcean = v
                "wind" -> tWind = v
                "fire" -> tFire = v
                "fan" -> tFan = v
                "crickets" -> tCrickets = v
                "focus_40hz" -> tFocus = v
            }
        }

        val gainSmooth = 0.0025f
        val srF = sampleRate.toFloat()

        for (i in 0 until frames) {
            smoothMaster += (targetMaster - smoothMaster) * gainSmooth
            gWhite += (tWhite - gWhite) * gainSmooth
            gPink += (tPink - gPink) * gainSmooth
            gBrown += (tBrown - gBrown) * gainSmooth
            gViolet += (tViolet - gViolet) * gainSmooth
            gRain += (tRain - gRain) * gainSmooth
            gThunder += (tThunder - gThunder) * gainSmooth
            gOcean += (tOcean - gOcean) * gainSmooth
            gWind += (tWind - gWind) * gainSmooth
            gFire += (tFire - gFire) * gainSmooth
            gFan += (tFan - gFan) * gainSmooth
            gCrickets += (tCrickets - gCrickets) * gainSmooth
            gFocus += (tFocus - gFocus) * gainSmooth

            val wL = nextWhiteL()
            val wR = nextWhiteR()

            // Pink noise (Paul Kellet)
            pb0L = 0.99886f * pb0L + wL * 0.0555179f
            pb1L = 0.99332f * pb1L + wL * 0.0750759f
            pb2L = 0.96900f * pb2L + wL * 0.1538520f
            pb3L = 0.86650f * pb3L + wL * 0.3104856f
            pb4L = 0.55000f * pb4L + wL * 0.5329522f
            pb5L = -0.7616f * pb5L - wL * 0.0168980f
            val pinkL = (pb0L + pb1L + pb2L + pb3L + pb4L + pb5L + pb6L + wL * 0.5362f) * 0.11f
            pb6L = wL * 0.115926f

            pb0R = 0.99886f * pb0R + wR * 0.0555179f
            pb1R = 0.99332f * pb1R + wR * 0.0750759f
            pb2R = 0.96900f * pb2R + wR * 0.1538520f
            pb3R = 0.86650f * pb3R + wR * 0.3104856f
            pb4R = 0.55000f * pb4R + wR * 0.5329522f
            pb5R = -0.7616f * pb5R - wR * 0.0168980f
            val pinkR = (pb0R + pb1R + pb2R + pb3R + pb4R + pb5R + pb6R + wR * 0.5362f) * 0.11f
            pb6R = wR * 0.115926f

            // Brown noise
            brownL = (brownL + wL * 0.025f) * 0.992f
            brownR = (brownR + wR * 0.025f) * 0.992f
            val brOutL = brownL * 1.45f
            val brOutR = brownR * 1.45f

            // Violet noise
            val violetL = (wL - prevWhiteL) * 0.30f
            val violetR = (wR - prevWhiteR) * 0.30f
            prevWhiteL = wL
            prevWhiteR = wR

            var mixL = wL * 0.25f * gWhite + pinkL * gPink + brOutL * gBrown + violetL * gViolet
            var mixR = wR * 0.25f * gWhite + pinkR * gPink + brOutR * gBrown + violetR * gViolet

            // Rain: layered pink + occasional soft droplets
            if (gRain > 0.001f) {
                if (rainDropEnv < 0.01f && ((seedL ushr 4) and 0x3FF) == 0) {
                    rainDropEnv = 0.18f + ((seedR and 0xFF) / 255f) * 0.22f
                    rainDropFreq = 1100f + ((seedL and 0x7FF) / 2048f) * 1800f
                    rainDropPan = 0.15f + ((seedR ushr 8) and 0xFF) / 255f * 0.7f
                }
                rainDropPhase += 2.0f * PI.toFloat() * rainDropFreq / srF
                if (rainDropPhase > 2f * PI.toFloat()) rainDropPhase -= 2f * PI.toFloat()
                val dropSig = sin(rainDropPhase) * rainDropEnv
                rainDropEnv *= 0.9965f
                val rainBodyL = pinkL * 0.95f + wL * 0.08f + dropSig * (1f - rainDropPan)
                val rainBodyR = pinkR * 0.95f + wR * 0.08f + dropSig * rainDropPan
                mixL += rainBodyL * gRain
                mixR += rainBodyR * gRain
            }

            // Distant thunder: sporadic long rumble swells
            if (gThunder > 0.001f) {
                if (thunderEnv < 0.02f && ((seedL ushr 2) and 0x1FFFF) == 0) {
                    thunderEnv = 0.75f + ((seedR and 0xFF) / 255f) * 0.25f
                }
                thunderLpL += (wL * 1.4f - thunderLpL) * 0.014f
                thunderLpR += (wR * 1.4f - thunderLpR) * 0.014f
                mixL += thunderLpL * thunderEnv * 1.6f * gThunder
                mixR += thunderLpR * thunderEnv * 1.6f * gThunder
                thunderEnv *= 0.99993f
            }

            // Ocean surf: 0.11 Hz wave swell
            if (gOcean > 0.001f) {
                surfPhase += 2.0 * PI * 0.11 / sampleRate
                if (surfPhase > 2.0 * PI) surfPhase -= 2.0 * PI
                val crest = (0.30f + 0.70f * (0.5f + 0.5f * sin(surfPhase).toFloat()))
                val waveL = (pinkL * 0.65f + brOutL * 0.55f) * crest
                val waveR = (pinkR * 0.65f + brOutR * 0.55f) * crest
                mixL += waveL * gOcean
                mixR += waveR * gOcean
            }

            // Forest wind: gentle slow resonant sweep
            if (gWind > 0.001f) {
                windPhase += 2.0 * PI * 0.17 / sampleRate
                if (windPhase > 2.0 * PI) windPhase -= 2.0 * PI
                val alpha = 0.025f + 0.045f * (0.5f + 0.5f * sin(windPhase).toFloat())
                windLpL += (pinkL - windLpL) * alpha
                windLpR += (pinkR - windLpR) * alpha
                mixL += windLpL * 1.4f * gWind
                mixR += windLpR * 1.4f * gWind
            }

            // Fireplace crackle
            if (gFire > 0.001f) {
                fireRumble += (wL * 0.9f - fireRumble) * 0.018f
                if (fireEnv < 0.02f && ((seedR ushr 3) and 0x7FF) == 0) {
                    fireEnv = 0.35f + ((seedL and 0xFF) / 255f) * 0.45f
                }
                val pop = (wL - firePopLp) * fireEnv * 0.65f
                firePopLp += (wL - firePopLp) * 0.35f
                fireEnv *= 0.988f
                mixL += (fireRumble * 0.7f + pop) * gFire
                mixR += (fireRumble * 0.7f + pop * 0.85f) * gFire
            }

            // Studio Box Fan: 62Hz subtle motor + smooth pink air
            if (gFan > 0.001f) {
                fanPhase += 2.0 * PI * 62.0 / sampleRate
                if (fanPhase > 2.0 * PI) fanPhase -= 2.0 * PI
                val motor = sin(fanPhase).toFloat() * 0.08f
                mixL += (brOutL * 0.55f + pinkL * 0.45f + motor) * gFan
                mixR += (brOutR * 0.55f + pinkR * 0.45f + motor) * gFan
            }

            // Night Crickets: soft chirps
            if (gCrickets > 0.001f) {
                cricketCycle += 1.0 / sampleRate
                if (cricketCycle > 1.8) cricketCycle -= 1.8
                val burstMask = if (cricketCycle < 0.38) {
                    val sub = (cricketCycle * 18.0) % 1.0
                    if (sub < 0.55) 1.0f else 0.0f
                } else 0.0f
                cricketOsc1 += 2.0 * PI * 4120.0 / sampleRate
                cricketOsc2 += 2.0 * PI * 4310.0 / sampleRate
                if (cricketOsc1 > 2.0 * PI) cricketOsc1 -= 2.0 * PI
                if (cricketOsc2 > 2.0 * PI) cricketOsc2 -= 2.0 * PI
                val chirp = (sin(cricketOsc1).toFloat() * 0.5f + sin(cricketOsc2).toFloat() * 0.5f) * burstMask * 0.14f
                mixL += chirp * 0.85f * gCrickets
                mixR += chirp * 1.10f * gCrickets
            }

            // 40Hz Gamma Focus Pad
            if (gFocus > 0.001f) {
                dronePhase1 += 2.0 * PI * 120.0 / sampleRate
                dronePhase2 += 2.0 * PI * 160.0 / sampleRate
                gammaModPhase += 2.0 * PI * 40.0 / sampleRate
                if (dronePhase1 > 2.0 * PI) dronePhase1 -= 2.0 * PI
                if (dronePhase2 > 2.0 * PI) dronePhase2 -= 2.0 * PI
                if (gammaModPhase > 2.0 * PI) gammaModPhase -= 2.0 * PI
                val pulse = 0.78f + 0.22f * sin(gammaModPhase).toFloat()
                val padL = (sin(dronePhase1).toFloat() * 0.55f + sin(dronePhase2).toFloat() * 0.35f) * 0.22f * pulse
                val padR = (sin(dronePhase1 + 0.12).toFloat() * 0.55f + sin(dronePhase2).toFloat() * 0.35f) * 0.22f * pulse
                mixL += padL * gFocus
                mixR += padR * gFocus
            }

            // Mid/Side Stereo Width shaping
            val mid = (mixL + mixR) * 0.5f
            val side = (mixL - mixR) * 0.5f * width
            val shapedL = mid + side
            val shapedR = mid - side

            // Master Warmth Low-Pass + soft limiter
            toneLpL += (shapedL - toneLpL) * toneAlpha
            toneLpR += (shapedR - toneLpR) * toneAlpha

            outL[i] = tanh(toneLpL * smoothMaster * 0.92f)
            outR[i] = tanh(toneLpR * smoothMaster * 0.92f)
        }

        smoothedGains["white"] = gWhite
        smoothedGains["pink"] = gPink
        smoothedGains["brown"] = gBrown
        smoothedGains["violet"] = gViolet
        smoothedGains["rain"] = gRain
        smoothedGains["thunder"] = gThunder
        smoothedGains["ocean"] = gOcean
        smoothedGains["wind"] = gWind
        smoothedGains["fire"] = gFire
        smoothedGains["fan"] = gFan
        smoothedGains["crickets"] = gCrickets
        smoothedGains["focus_40hz"] = gFocus
    }
}
