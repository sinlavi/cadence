package com.example.player

import android.app.KeyguardManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.DeviceInfo
import androidx.media3.common.FlagSet
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Metadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import android.os.Handler
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.ForwardingAudioSink
import androidx.media3.exoplayer.audio.MediaCodecAudioRenderer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.session.CommandButton
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.CadenceApplication
import com.example.MainActivity
import com.example.R
import com.example.core.model.KaraokeUnloadedSegmentMode
import com.example.core.model.KaraokeVocalMethod
import com.example.core.model.RepeatModeOption
import com.example.ui.theme.isVocalRemoverSupportedDevice
import com.example.data.preferences.AppSettingsSnapshot
import androidx.core.content.ContextCompat
import com.example.data.db.PlaybackHistoryEntity
import com.example.data.db.QueueHistoryEntity
import com.example.data.db.TrackEntity
import com.example.data.db.isDemoTrack
import com.example.widget.CadenceWidgetUpdater
import java.io.File
import kotlin.math.roundToInt
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.pow

@OptIn(UnstableApi::class)
class CadenceMediaService : MediaLibraryService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var player: ExoPlayer
    private var sessionPlayer: SessionPlayerWrapper? = null
    private var secondaryCrossfadePlayer: ExoPlayer? = null
    private var mediaLibrarySession: MediaLibrarySession? = null
    private val karaokeAudioProcessor = KaraokeAudioProcessor()
    private val balanceMonoAudioProcessor = BalanceMonoAudioProcessor()

    private val app get() = application as CadenceApplication
    private val container get() = app.container

    private var latestSettings: AppSettingsSnapshot = AppSettingsSnapshot()
    private var lastAppliedKaraokeKey: String? = null
    private var activeAiStemTrackId: Long = -1L
    private var activeAiStemPath: String? = null
    private var currentTrackId: Long = -1L
    private var currentTrackStartedAtMs: Long = 0L
    private var lastTrackDurationMs: Long = 0L
    private var currentReplayGainFactor: Float = 1.0f
    private var currentPerTrackVolume: Float = 1.0f
    private var sleepTimerVolumeFactor: Float = 1.0f
    private var crossfadeFactor: Float = 1.0f
    private var crossfadeJob: Job? = null
    private var widgetTickerJob: Job? = null
    private var positionCheckpointJob: Job? = null
    private var pausedWaitingForAiStem: Boolean = false
    private var waitingForAiTrackId: Long = -1L
    private var pendingInternalAiPauses: Int = 0
    private var aiBufferingMonitorJob: Job? = null
    private var syncAiStemJob: Job? = null
    private var syncAiStemKey: Pair<Long, String>? = null
    @Volatile
    private var lastUnreadyAudioFrame: Long = -1L
    @Volatile
    private var lastUnreadyAudioFrameAtMs: Long = 0L
    @Volatile
    private var isScreenInteractive: Boolean = true
    private var currentTrackIsFavorite: Boolean = false
    private var currentTrackArtworkUri: String? = null
    private var currentTrackContentUri: String? = null
    private var currentTrackFormatBadge: String = ""
    private var noisyReceiverRegistered = false
    private var widgetSyncReceiverRegistered = false
    private var screenStateReceiverRegistered = false
    private var volumeReceiverRegistered = false
    private var volumeObserverRegistered = false
    private var audioManager: AudioManager? = null
    private var lastObservedMusicVolume: Int = -1
    private var lastObservedMusicMuted: Boolean = false
    private var notificationProvider: CadenceMediaNotificationProvider? = null

    private fun isAiBufferingActive(): Boolean =
        pausedWaitingForAiStem && waitingForAiTrackId == currentTrackId && currentTrackId > 0L

    private inner class SessionPlayerWrapper(
        private val wrappedPlayer: ExoPlayer
    ) : ForwardingPlayer(wrappedPlayer) {

        private val sessionListeners = java.util.concurrent.CopyOnWriteArraySet<Player.Listener>()
        private var lastNotifiedPlaybackState: Int = playbackState
        private var lastNotifiedPlayWhenReady: Boolean = playWhenReady
        private var lastNotifiedIsPlaying: Boolean = isPlaying
        private var lastNotifiedIsLoading: Boolean = isLoading

        init {
            wrappedPlayer.addListener(object : Player.Listener {
                override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                    sessionListeners.forEach { it.onTimelineChanged(timeline, reason) }
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    sessionListeners.forEach { it.onMediaItemTransition(mediaItem, reason) }
                }

                override fun onTracksChanged(tracks: Tracks) {
                    sessionListeners.forEach { it.onTracksChanged(tracks) }
                }

                override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                    sessionListeners.forEach { it.onMediaMetadataChanged(mediaMetadata) }
                }

                override fun onPlaylistMetadataChanged(mediaMetadata: MediaMetadata) {
                    sessionListeners.forEach { it.onPlaylistMetadataChanged(mediaMetadata) }
                }

                override fun onIsLoadingChanged(isLoading: Boolean) {
                    val effective = this@SessionPlayerWrapper.isLoading
                    if (effective != lastNotifiedIsLoading) {
                        lastNotifiedIsLoading = effective
                        sessionListeners.forEach { it.onIsLoadingChanged(effective) }
                    }
                }

                override fun onAvailableCommandsChanged(availableCommands: Player.Commands) {
                    sessionListeners.forEach { it.onAvailableCommandsChanged(availableCommands) }
                }

                override fun onTrackSelectionParametersChanged(parameters: TrackSelectionParameters) {
                    sessionListeners.forEach { it.onTrackSelectionParametersChanged(parameters) }
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    val effective = this@SessionPlayerWrapper.playbackState
                    if (effective != lastNotifiedPlaybackState) {
                        lastNotifiedPlaybackState = effective
                        sessionListeners.forEach { it.onPlaybackStateChanged(effective) }
                    }
                }

                override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                    val effective = this@SessionPlayerWrapper.playWhenReady
                    if (effective != lastNotifiedPlayWhenReady) {
                        lastNotifiedPlayWhenReady = effective
                        sessionListeners.forEach { it.onPlayWhenReadyChanged(effective, reason) }
                    }
                }

                override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) {
                    sessionListeners.forEach { it.onPlaybackSuppressionReasonChanged(playbackSuppressionReason) }
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    val effective = this@SessionPlayerWrapper.isPlaying
                    if (effective != lastNotifiedIsPlaying) {
                        lastNotifiedIsPlaying = effective
                        sessionListeners.forEach { it.onIsPlayingChanged(effective) }
                    }
                }

                override fun onRepeatModeChanged(repeatMode: Int) {
                    sessionListeners.forEach { it.onRepeatModeChanged(repeatMode) }
                }

                override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                    sessionListeners.forEach { it.onShuffleModeEnabledChanged(shuffleModeEnabled) }
                }

                override fun onPlayerError(error: PlaybackException) {
                    sessionListeners.forEach { it.onPlayerError(error) }
                }

                override fun onPlayerErrorChanged(error: PlaybackException?) {
                    sessionListeners.forEach { it.onPlayerErrorChanged(error) }
                }

                override fun onPositionDiscontinuity(
                    oldPosition: Player.PositionInfo,
                    newPosition: Player.PositionInfo,
                    reason: Int
                ) {
                    sessionListeners.forEach { it.onPositionDiscontinuity(oldPosition, newPosition, reason) }
                }

                override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
                    sessionListeners.forEach { it.onPlaybackParametersChanged(playbackParameters) }
                }

                override fun onSeekBackIncrementChanged(seekBackIncrementMs: Long) {
                    sessionListeners.forEach { it.onSeekBackIncrementChanged(seekBackIncrementMs) }
                }

                override fun onSeekForwardIncrementChanged(seekForwardIncrementMs: Long) {
                    sessionListeners.forEach { it.onSeekForwardIncrementChanged(seekForwardIncrementMs) }
                }

                override fun onMaxSeekToPreviousPositionChanged(maxSeekToPreviousPositionMs: Long) {
                    sessionListeners.forEach { it.onMaxSeekToPreviousPositionChanged(maxSeekToPreviousPositionMs) }
                }

                override fun onAudioSessionIdChanged(audioSessionId: Int) {
                    sessionListeners.forEach { it.onAudioSessionIdChanged(audioSessionId) }
                }

                override fun onAudioAttributesChanged(audioAttributes: AudioAttributes) {
                    sessionListeners.forEach { it.onAudioAttributesChanged(audioAttributes) }
                }

                override fun onVolumeChanged(volume: Float) {
                    sessionListeners.forEach { it.onVolumeChanged(volume) }
                }

                override fun onSkipSilenceEnabledChanged(skipSilenceEnabled: Boolean) {
                    sessionListeners.forEach { it.onSkipSilenceEnabledChanged(skipSilenceEnabled) }
                }

                override fun onDeviceInfoChanged(deviceInfo: DeviceInfo) {
                    sessionListeners.forEach { it.onDeviceInfoChanged(deviceInfo) }
                }

                override fun onDeviceVolumeChanged(volume: Int, muted: Boolean) {
                    sessionListeners.forEach { it.onDeviceVolumeChanged(volume, muted) }
                }

                override fun onVideoSizeChanged(videoSize: VideoSize) {
                    sessionListeners.forEach { it.onVideoSizeChanged(videoSize) }
                }

                override fun onSurfaceSizeChanged(width: Int, height: Int) {
                    sessionListeners.forEach { it.onSurfaceSizeChanged(width, height) }
                }

                override fun onRenderedFirstFrame() {
                    sessionListeners.forEach { it.onRenderedFirstFrame() }
                }

                override fun onCues(cueGroup: CueGroup) {
                    sessionListeners.forEach { it.onCues(cueGroup) }
                }

                override fun onMetadata(metadata: Metadata) {
                    sessionListeners.forEach { it.onMetadata(metadata) }
                }

                override fun onEvents(player: Player, events: Player.Events) {
                    sessionListeners.forEach { it.onEvents(this@SessionPlayerWrapper, events) }
                }
            })
        }

        override fun addListener(listener: Player.Listener) {
            sessionListeners.add(listener)
        }

        override fun removeListener(listener: Player.Listener) {
            sessionListeners.remove(listener)
        }

        override fun getPlaybackState(): Int =
            if (isAiBufferingActive()) Player.STATE_BUFFERING else super.getPlaybackState()

        override fun getPlayWhenReady(): Boolean =
            if (isAiBufferingActive()) true else super.getPlayWhenReady()

        override fun isPlaying(): Boolean =
            if (isAiBufferingActive()) false else super.isPlaying()

        override fun isLoading(): Boolean =
            if (isAiBufferingActive()) true else super.isLoading()

        override fun play() {
            if (isAiBufferingActive()) {
                evaluateAiStemPlaybackGate()
                return
            }
            super.play()
        }

        override fun pause() {
            if (isAiBufferingActive()) {
                clearAiBufferingState()
                super.pause()
                notifyBufferingStateChanged()
                pushWidgetSnapshot()
                return
            }
            super.pause()
        }

        override fun setPlayWhenReady(playWhenReady: Boolean) {
            if (!playWhenReady && isAiBufferingActive()) {
                clearAiBufferingState()
                super.setPlayWhenReady(false)
                notifyBufferingStateChanged()
                pushWidgetSnapshot()
                return
            }
            if (playWhenReady && isAiBufferingActive()) {
                evaluateAiStemPlaybackGate()
                return
            }
            super.setPlayWhenReady(playWhenReady)
        }

        override fun stop() {
            clearAiBufferingState()
            super.stop()
            notifyBufferingStateChanged()
        }

        fun notifyBufferingStateChanged(
            playWhenReadyReason: Int = Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST
        ) {
            val curState = playbackState
            val curPwr = playWhenReady
            val curPlaying = isPlaying
            val curLoading = isLoading
            val changedFlags = mutableListOf<Int>()
            if (curState != lastNotifiedPlaybackState) {
                lastNotifiedPlaybackState = curState
                changedFlags += Player.EVENT_PLAYBACK_STATE_CHANGED
                sessionListeners.forEach { it.onPlaybackStateChanged(curState) }
            }
            if (curPwr != lastNotifiedPlayWhenReady) {
                lastNotifiedPlayWhenReady = curPwr
                changedFlags += Player.EVENT_PLAY_WHEN_READY_CHANGED
                sessionListeners.forEach { it.onPlayWhenReadyChanged(curPwr, playWhenReadyReason) }
            }
            if (curPlaying != lastNotifiedIsPlaying) {
                lastNotifiedIsPlaying = curPlaying
                changedFlags += Player.EVENT_IS_PLAYING_CHANGED
                sessionListeners.forEach { it.onIsPlayingChanged(curPlaying) }
            }
            if (curLoading != lastNotifiedIsLoading) {
                lastNotifiedIsLoading = curLoading
                changedFlags += Player.EVENT_IS_LOADING_CHANGED
                sessionListeners.forEach { it.onIsLoadingChanged(curLoading) }
            }
            if (changedFlags.isNotEmpty()) {
                val flags = FlagSet.Builder().apply {
                    changedFlags.forEach { add(it) }
                }.build()
                val events = Player.Events(flags)
                sessionListeners.forEach { it.onEvents(this, events) }
            }
        }
    }

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            when (action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenInteractive = false
                    widgetTickerJob?.cancel()
                }
                Intent.ACTION_SCREEN_ON -> {
                    isScreenInteractive = true
                    if (::player.isInitialized && (player.isPlaying || isAiBufferingActive())) {
                        pushWidgetSnapshot()
                        if (player.isPlaying) {
                            startWidgetTickerLoop()
                        }
                    }
                    if (latestSettings.lockScreenPlayerEnabled && ::player.isInitialized && (player.isPlaying || isAiBufferingActive())) {
                        val canLaunchFromBg = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
                            Settings.canDrawOverlays(this@CadenceMediaService) ||
                            app.isAppInForeground
                        if (canLaunchFromBg) {
                            val km = getSystemService(KeyguardManager::class.java)
                            if (km?.isKeyguardLocked == true) {
                                runCatching {
                                    startActivity(
                                        Intent(this@CadenceMediaService, LockScreenPlayerActivity::class.java).apply {
                                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                                Intent.FLAG_ACTIVITY_NO_USER_ACTION
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private val becomingNoisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                serviceScope.launch {
                    val settings = container.settingsRepository.currentSettings()
                    if (settings.pauseOnHeadsetDisconnect && ::player.isInitialized && (player.isPlaying || isAiBufferingActive())) {
                        clearAiBufferingState()
                        player.pause()
                        sessionPlayer?.notifyBufferingStateChanged(Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY)
                        pushWidgetSnapshot()
                    }
                }
            }
        }
    }

    private val volumeChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == VOLUME_CHANGED_ACTION) {
                val streamType = intent.getIntExtra(EXTRA_VOLUME_STREAM_TYPE, AudioManager.STREAM_MUSIC)
                if (streamType == AudioManager.STREAM_MUSIC) {
                    handleMediaVolumeChanged()
                }
            }
        }
    }

    private val volumeContentObserver = object : android.database.ContentObserver(
        android.os.Handler(android.os.Looper.getMainLooper())
    ) {
        override fun onChange(selfChange: Boolean) {
            super.onChange(selfChange)
            handleMediaVolumeChanged()
        }
    }

    private fun readCurrentMusicVolumeAndMute(): Pair<Int, Boolean> {
        val am = audioManager ?: return 1 to false
        val vol = runCatching { am.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(1)
        val muted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching { am.isStreamMute(AudioManager.STREAM_MUSIC) }.getOrDefault(vol <= 0)
        } else {
            vol <= 0
        }
        return vol to muted
    }

    private fun syncObservedMusicVolume() {
        val (vol, muted) = readCurrentMusicVolumeAndMute()
        lastObservedMusicVolume = vol
        lastObservedMusicMuted = muted
    }

    private fun handleMediaVolumeChanged() {
        val (newVol, newMuted) = readCurrentMusicVolumeAndMute()
        val prevVol = lastObservedMusicVolume
        val prevMuted = lastObservedMusicMuted
        lastObservedMusicVolume = newVol
        lastObservedMusicMuted = newMuted

        if (!::player.isInitialized) return
        val isActive = player.isPlaying || isAiBufferingActive()
        if (!VolumeZeroAutoPausePolicy.shouldPauseOnVolumeDrop(
                enabled = latestSettings.pauseOnVolumeZero,
                isPlayingOrBuffering = isActive,
                prevVolume = prevVol,
                prevMuted = prevMuted,
                newVolume = newVol,
                newMuted = newMuted
            )
        ) {
            return
        }
        clearAiBufferingState()
        player.pause()
        sessionPlayer?.notifyBufferingStateChanged()
        pushWidgetSnapshot()
    }

    private val widgetSyncReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != CadenceWidgetUpdater.ACTION_SERVICE_WIDGET_SYNC) return
            val cmd = intent.getStringExtra(CadenceWidgetUpdater.EXTRA_COMMAND) ?: return
            serviceScope.launch {
                val settings = container.settingsRepository.currentSettings()
                when (cmd) {
                    CadenceWidgetUpdater.ACTION_TOGGLE_SHUFFLE -> {
                        if (::player.isInitialized) {
                            player.shuffleModeEnabled = settings.shuffleEnabled
                            pushWidgetSnapshot()
                        }
                    }
                    CadenceWidgetUpdater.ACTION_CYCLE_REPEAT -> {
                        if (::player.isInitialized) {
                            player.repeatMode = when (settings.repeatMode) {
                                RepeatModeOption.OFF -> Player.REPEAT_MODE_OFF
                                RepeatModeOption.ALL -> Player.REPEAT_MODE_ALL
                                RepeatModeOption.ONE -> Player.REPEAT_MODE_ONE
                            }
                            pushWidgetSnapshot()
                        }
                    }
                    CadenceWidgetUpdater.ACTION_TOGGLE_FAVORITE -> {
                        container.playerConnection.refreshCurrentTrackFromDb()
                        val tid = currentTrackId
                        if (tid > 0L) {
                            val track = withContext(Dispatchers.IO) {
                                container.database.trackDao().getTrackById(tid)
                            }
                            currentTrackIsFavorite = track?.isFavorite ?: currentTrackIsFavorite
                            applyNotificationCustomization()
                            pushWidgetSnapshot()
                        }
                    }
                    CadenceWidgetUpdater.ACTION_SEEK_BACK -> {
                        if (::player.isInitialized) {
                            val delta = settings.seekIntervalSec.coerceAtLeast(1) * 1000L
                            player.seekTo((player.currentPosition - delta).coerceAtLeast(0L))
                            pushWidgetSnapshot()
                        }
                    }
                    CadenceWidgetUpdater.ACTION_SEEK_FORWARD -> {
                        if (::player.isInitialized) {
                            val delta = settings.seekIntervalSec.coerceAtLeast(1) * 1000L
                            val dur = player.duration.coerceAtLeast(0L)
                            val target = if (dur > 0L) (player.currentPosition + delta).coerceAtMost(dur) else player.currentPosition + delta
                            player.seekTo(target)
                            pushWidgetSnapshot()
                        }
                    }
                    CadenceWidgetUpdater.ACTION_SHUFFLE_PLAY_ALL -> {
                        val all = withContext(Dispatchers.IO) {
                            container.database.trackDao().getAllAvailableTracks().filter { !it.isDemoTrack() }
                        }.shuffled()
                        if (all.isNotEmpty()) {
                            player.shuffleModeEnabled = true
                            player.setMediaItems(all.map { t ->
                                MediaItem.Builder()
                                    .setMediaId(t.id.toString())
                                    .setUri(t.contentUri)
                                    .setMediaMetadata(
                                        MediaMetadata.Builder()
                                            .setTitle(t.title)
                                            .setArtist(t.artist)
                                            .setAlbumTitle(t.album)
                                            .setIsPlayable(true)
                                            .build()
                                    )
                                    .build()
                            }, 0, 0L)
                            player.prepare()
                            player.play()
                            onTrackActivated(all.first().id, updateHistory = false)
                            pushWidgetSnapshot()
                        }
                    }
                    CadenceWidgetUpdater.ACTION_PLAY_QUEUE_INDEX -> {
                        val idx = intent.getIntExtra(CadenceWidgetUpdater.EXTRA_QUEUE_INDEX, -1)
                        if (::player.isInitialized && idx in 0 until player.mediaItemCount) {
                            player.seekToDefaultPosition(idx)
                            player.prepare()
                            player.play()
                            pushWidgetSnapshot()
                        }
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val provider = CadenceMediaNotificationProvider(this)
        notificationProvider = provider
        setMediaNotificationProvider(provider)

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        var activeAudioOffsetUsProvider: () -> Long = { 0L }

        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                val baseSink = DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(
                        arrayOf(
                            karaokeAudioProcessor,
                            balanceMonoAudioProcessor,
                            container.realtimeSpectrumAudioProcessor
                        )
                    )
                    .build()
                return object : ForwardingAudioSink(baseSink) {
                    override fun configure(
                        inputFormat: androidx.media3.common.Format,
                        specifiedBufferSize: Int,
                        outputChannels: IntArray?
                    ) {
                        karaokeAudioProcessor.onSinkConfigure(inputFormat.sampleRate)
                        super.configure(inputFormat, specifiedBufferSize, outputChannels)
                    }

                    override fun flush() {
                        karaokeAudioProcessor.onSinkFlush()
                        container.realtimeSpectrumAudioProcessor.clearSpectrum()
                        super.flush()
                    }

                    override fun handleBuffer(
                        buffer: java.nio.ByteBuffer,
                        presentationTimeUs: Long,
                        encodedAccessUnitCount: Int
                    ): Boolean {
                        val streamOffsetUs = activeAudioOffsetUsProvider()
                        val mediaPtsUs = if (streamOffsetUs != C.TIME_UNSET && presentationTimeUs >= streamOffsetUs) {
                            presentationTimeUs - streamOffsetUs
                        } else {
                            presentationTimeUs
                        }
                        karaokeAudioProcessor.onBeforeHandleBuffer(mediaPtsUs, buffer.remaining())
                        return super.handleBuffer(buffer, presentationTimeUs, encodedAccessUnitCount)
                    }
                }
            }

            override fun buildAudioRenderers(
                context: Context,
                extensionRendererMode: Int,
                mediaCodecSelector: MediaCodecSelector,
                enableDecoderFallback: Boolean,
                audioSink: AudioSink,
                eventHandler: Handler,
                eventListener: AudioRendererEventListener,
                out: ArrayList<Renderer>
            ) {
                val renderer = object : MediaCodecAudioRenderer(
                    context,
                    codecAdapterFactory,
                    mediaCodecSelector,
                    enableDecoderFallback,
                    eventHandler,
                    eventListener,
                    audioSink
                ) {
                    fun streamOffsetUs(): Long = getOutputStreamOffsetUs()
                }
                activeAudioOffsetUsProvider = { renderer.streamOffsetUs() }
                out.add(renderer)
            }
        }

        val extractorsFactory = androidx.media3.extractor.DefaultExtractorsFactory()
            .setMp3ExtractorFlags(
                androidx.media3.extractor.mp3.Mp3Extractor.FLAG_ENABLE_CONSTANT_BITRATE_SEEKING or
                    androidx.media3.extractor.mp3.Mp3Extractor.FLAG_ENABLE_CONSTANT_BITRATE_SEEKING_ALWAYS
            )
            .setConstantBitrateSeekingEnabled(true)
            .setConstantBitrateSeekingAlwaysEnabled(true)

        val isLiteDevice = com.example.ui.theme.AdaptivePerformanceMonitor.shouldCapLowModePerformance(this)
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                if (isLiteDevice) 4_000 else 8_000,
                if (isLiteDevice) 12_000 else 24_000,
                if (isLiteDevice) 500 else 750,
                if (isLiteDevice) 1_000 else 1_500
            )
            .setTargetBufferBytes(if (isLiteDevice) 4 * 1024 * 1024 else 8 * 1024 * 1024)
            .setPrioritizeTimeOverSizeThresholds(false)
            .build()

        player = ExoPlayer.Builder(this, renderersFactory)
            .setLoadControl(loadControl)
            .setMediaSourceFactory(androidx.media3.exoplayer.source.DefaultMediaSourceFactory(this, extractorsFactory))
            .setAudioAttributes(audioAttrs, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        container.sleepTimerController = SleepTimerController(
            scope = serviceScope,
            onVolumeMultiplierChanged = { factor ->
                sleepTimerVolumeFactor = factor
                applyEffectiveVolume()
            },
            onTimerExpired = {
                if (::player.isInitialized && (player.isPlaying || isAiBufferingActive())) {
                    clearAiBufferingState()
                    player.pause()
                    sessionPlayer?.notifyBufferingStateChanged()
                    pushWidgetSnapshot()
                }
            }
        )

        karaokeAudioProcessor.setOnUnreadyFrameEncountered { unreadyFrame ->
            lastUnreadyAudioFrame = unreadyFrame
            lastUnreadyAudioFrameAtMs = System.currentTimeMillis()
            val live = container.neuralVocalSeparator.activeLiveSession.value
            if (live != null && !live.isClosed() && !live.isFailed && live.trackId == currentTrackId) {
                live.updatePreferredPlayhead(unreadyFrame)
            }
            serviceScope.launch(Dispatchers.Main) {
                evaluateAiStemPlaybackGate(fromUnreadyCallback = true, callbackFrame = unreadyFrame)
            }
        }

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                attachAudioEffects(audioSessionId)
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (playWhenReady) {
                    if (latestSettings.karaokeEnabled && currentTrackId > 0L) {
                        evaluateAiStemPlaybackGate()
                    }
                } else if (pendingInternalAiPauses > 0) {
                    pendingInternalAiPauses--
                } else if (reason != Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) {
                    clearAiBufferingState()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    attachAudioEffects(player.audioSessionId)
                    val realDur = player.duration
                    val tid = currentTrackId
                    if (tid > 0L) {
                        serviceScope.launch(Dispatchers.IO) {
                            val track = container.database.trackDao().getTrackById(tid)
                            if (track != null) {
                                val playerSuspicious = realDur <= 0L || realDur == C.TIME_UNSET ||
                                    com.example.data.scanner.LibraryScanner.isDurationSuspicious(
                                        realDur, track.fileSizeBytes, track.format, track.bitrateKbps
                                    )
                                if (!playerSuspicious && realDur in 500L..86_400_000L &&
                                    (track.durationMs <= 0L || kotlin.math.abs(track.durationMs - realDur) > 3000L)
                                ) {
                                    lastTrackDurationMs = realDur
                                    container.database.trackDao().updateTrackDuration(tid, realDur)
                                    container.playerConnection.refreshCurrentTrackFromDb()
                                } else if (playerSuspicious && track.format.equals("MP3", ignoreCase = true)) {
                                    val streamExact = runCatching {
                                        val uri = Uri.parse(track.contentUri)
                                        contentResolver.openInputStream(uri)?.use { inp ->
                                            com.example.data.scanner.LibraryScanner.parseMp3ExactDurationFromStream(
                                                java.io.BufferedInputStream(inp, 64 * 1024)
                                            )
                                        }
                                    }.getOrNull()
                                    val fixedMs = streamExact?.first ?: 0L
                                    if (fixedMs > 0L && kotlin.math.abs(track.durationMs - fixedMs) > 3000L) {
                                        lastTrackDurationMs = fixedMs
                                        container.database.trackDao().updateTrackDuration(tid, fixedMs)
                                        container.playerConnection.refreshCurrentTrackFromDb()
                                    }
                                }
                            }
                        }
                    } else if (realDur > 0L && realDur != C.TIME_UNSET) {
                        lastTrackDurationMs = realDur
                    }
                    if (latestSettings.karaokeEnabled && currentTrackId > 0L) {
                        evaluateAiStemPlaybackGate()
                    }
                }
                if (playbackState == Player.STATE_ENDED) {
                    clearAiBufferingState()
                    recordTrackFinish(skipped = false)
                    container.sleepTimerController?.onTrackTransitionCompleted()
                }
                pushWidgetSnapshot()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    syncObservedMusicVolume()
                    startWidgetTickerLoop()
                    startPositionCheckpointLoop()
                } else {
                    persistCurrentPosition()
                    widgetTickerJob?.cancel()
                    positionCheckpointJob?.cancel()
                    container.realtimeSpectrumAudioProcessor.clearSpectrum()
                }
                pushWidgetSnapshot()
            }

            override fun onDeviceVolumeChanged(volume: Int, muted: Boolean) {
                handleMediaVolumeChanged()
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                    persistCurrentPosition()
                    if (currentTrackId > 0L) {
                        lastUnreadyAudioFrame = -1L
                        lastUnreadyAudioFrameAtMs = 0L
                        val seekPosMs = newPosition.positionMs.coerceAtLeast(0L)
                        container.neuralVocalSeparator.notifySeekPosition(currentTrackId, seekPosMs)
                        if (latestSettings.karaokeEnabled) {
                            evaluateAiStemPlaybackGate()
                        }
                    }
                }
                pushWidgetSnapshot()
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                pushWidgetSnapshot()
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                pushWidgetSnapshot()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val wasBufferingToPlay = pausedWaitingForAiStem
                clearAiBufferingState()
                if (currentTrackId > 0 && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    recordTrackFinish(skipped = false)
                    val stopped = container.sleepTimerController?.onTrackTransitionCompleted() == true
                    if (stopped) return
                } else if (currentTrackId > 0 && reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK) {
                    val elapsed = (System.currentTimeMillis() - currentTrackStartedAtMs)
                    val wasShort = elapsed < (lastTrackDurationMs * 0.45f) && lastTrackDurationMs > 15_000L
                    recordTrackFinish(skipped = wasShort)
                }
                val newId = mediaItem?.mediaId?.toLongOrNull() ?: -1L
                onTrackActivated(newId)
                if (wasBufferingToPlay && reason != Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && newId > 0L) {
                    player.play()
                }
                sessionPlayer?.notifyBufferingStateChanged()
                pushWidgetSnapshot()
            }

            override fun onPlayerError(error: PlaybackException) {
                clearAiBufferingState()
                sessionPlayer?.notifyBufferingStateChanged()
                if (activeAiStemTrackId == currentTrackId && currentTrackId > 0L) {
                    val tid = currentTrackId
                    activeAiStemTrackId = -1L
                    activeAiStemPath = null
                    serviceScope.launch(Dispatchers.IO) {
                        val orig = container.database.trackDao().getTrackById(tid)
                        if (orig != null) {
                            withContext(Dispatchers.Main) {
                                swapCurrentMediaItemUri(tid, Uri.parse(orig.contentUri), isAiStem = false, stemPath = null)
                            }
                        }
                    }
                    return
                }
                if (currentTrackContentUri?.startsWith(com.example.data.db.DEMO_URI_PREFIX) == true) {
                    player.stop()
                    return
                }
                container.playbackDiagnostics.recordError(
                    trackId = currentTrackId,
                    message = "Codec/playback error: ${error.errorCodeName} — ${error.localizedMessage ?: "Unsupported or missing file"}"
                )
                if (player.hasNextMediaItem()) {
                    player.seekToNextMediaItem()
                    player.prepare()
                    player.play()
                }
            }
        })

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val wrappedSessionPlayer = SessionPlayerWrapper(player).also { sessionPlayer = it }
        mediaLibrarySession = MediaLibrarySession.Builder(this, wrappedSessionPlayer, CadenceLibraryCallback())
            .setSessionActivity(sessionActivity)
            .build()

        val noisyFilter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(becomingNoisyReceiver, noisyFilter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(becomingNoisyReceiver, noisyFilter)
        }
        noisyReceiverRegistered = true

        val widgetSyncFilter = IntentFilter(CadenceWidgetUpdater.ACTION_SERVICE_WIDGET_SYNC)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(widgetSyncReceiver, widgetSyncFilter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(widgetSyncReceiver, widgetSyncFilter)
        }
        widgetSyncReceiverRegistered = true

        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        isScreenInteractive = pm?.isInteractive ?: true
        syncScreenStateReceiver()

        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        syncObservedMusicVolume()
        val volumeFilter = IntentFilter(VOLUME_CHANGED_ACTION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(volumeChangeReceiver, volumeFilter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(volumeChangeReceiver, volumeFilter)
        }
        volumeReceiverRegistered = true
        runCatching {
            contentResolver.registerContentObserver(
                Settings.System.CONTENT_URI,
                true,
                volumeContentObserver
            )
            volumeObserverRegistered = true
        }

        observeSettingsAndRestoreQueue()
        observeLiveNeuralStemSession()
    }

    private fun observeLiveNeuralStemSession() {
        serviceScope.launch {
            container.neuralVocalSeparator.activeLiveSession.collect { session ->
                val settings = latestSettings
                if (session != null &&
                    session.trackId == currentTrackId &&
                    settings.karaokeEnabled
                ) {
                    karaokeAudioProcessor.setLiveStemSession(session)
                    if (::player.isInitialized) {
                        val posMs = player.currentPosition.coerceAtLeast(0L)
                        session.updatePreferredPlayhead((posMs * session.sampleRate.toLong()) / 1000L)
                    }
                    evaluateAiStemPlaybackGate()
                } else if (session == null) {
                    karaokeAudioProcessor.setLiveStemSession(null)
                    if (settings.karaokeEnabled && ::player.isInitialized && currentTrackId > 0L) {
                        evaluateAiStemPlaybackGate()
                    }
                }
            }
        }
        serviceScope.launch {
            container.neuralVocalSeparator.state.collect { sepState ->
                if (!::player.isInitialized || currentTrackId <= 0L) return@collect
                val curStatus = container.neuralVocalSeparator.playbackStatus.value
                if ((sepState is NeuralSeparationState.Error && sepState.trackId == currentTrackId) ||
                    (sepState is NeuralSeparationState.Processing && sepState.trackId == currentTrackId &&
                        (pausedWaitingForAiStem || curStatus.isUsingSpectralFallback)) ||
                    (sepState is NeuralSeparationState.Ready && sepState.trackId == currentTrackId)
                ) {
                    evaluateAiStemPlaybackGate()
                }
            }
        }
    }

    private fun syncScreenStateReceiver() {
        if (!screenStateReceiverRegistered) {
            val screenFilter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(screenStateReceiver, screenFilter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                registerReceiver(screenStateReceiver, screenFilter)
            }
            screenStateReceiverRegistered = true
        }
    }

    private fun pushWidgetSnapshot() {
        if (!::player.isInitialized) return
        if (!CadenceWidgetUpdater.hasActiveWidgets(this)) return
        val effectivePlayer: Player = sessionPlayer ?: player
        val count = player.mediaItemCount
        val activeIndex = player.currentMediaItemIndex
        val start = (activeIndex + 1).coerceAtLeast(0)
        val end = minOf(count, start + 3)
        val upNext = if (start < end) {
            (start until end).map { idx ->
                val item = player.getMediaItemAt(idx)
                val title = item.mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() } ?: "Track ${idx + 1}"
                val artist = item.mediaMetadata.artist?.toString().orEmpty()
                title to artist
            }
        } else {
            emptyList()
        }
        val fullQueueRows = if (count > 0) {
            (0 until count).map { idx ->
                val item = player.getMediaItemAt(idx)
                val title = item.mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() } ?: "Track ${idx + 1}"
                val artist = item.mediaMetadata.artist?.toString().orEmpty()
                val tid = item.mediaMetadata.extras?.getLong("trackId", -1L) ?: -1L
                val durMs = item.mediaMetadata.extras?.getLong("durationMs", 0L) ?: 0L
                val durLabel = if (durMs > 0L) com.example.core.util.TextNormalizer.formatDuration(durMs) else ""
                com.example.widget.WidgetQueueRow(
                    index = idx,
                    trackId = tid,
                    title = title,
                    artist = artist,
                    durationText = durLabel,
                    isCurrent = idx == activeIndex
                )
            }
        } else {
            emptyList()
        }
        CadenceWidgetUpdater.updateFromPlayer(
            context = this,
            player = effectivePlayer,
            trackId = currentTrackId,
            artworkUri = currentTrackArtworkUri,
            contentUri = currentTrackContentUri,
            isFavorite = currentTrackIsFavorite,
            formatBadge = currentTrackFormatBadge,
            upNextQueue = upNext,
            queueItems = fullQueueRows
        )
    }

    private fun startWidgetTickerLoop() {
        widgetTickerJob?.cancel()
        if (!isScreenInteractive || !CadenceWidgetUpdater.hasActiveWidgets(this)) return
        widgetTickerJob = serviceScope.launch {
            while (::player.isInitialized && player.isPlaying && isScreenInteractive) {
                val throttled = com.example.ui.theme.AdaptivePerformanceMonitor.isEffectiveLiteSpeed(
                    this@CadenceMediaService,
                    latestSettings.performanceMode
                )
                delay(if (throttled) 10_000L else 5_000L)
                if (!isScreenInteractive || !CadenceWidgetUpdater.hasActiveWidgets(this@CadenceMediaService)) break
                if (::player.isInitialized && player.isPlaying) {
                    CadenceWidgetUpdater.updateProgressFromPlayer(this@CadenceMediaService, sessionPlayer ?: player)
                }
            }
        }
    }

    @Volatile
    private var lastCheckpointedTrackId: Long = -1L
    @Volatile
    private var lastCheckpointedPosMs: Long = Long.MIN_VALUE

    private fun startPositionCheckpointLoop() {
        positionCheckpointJob?.cancel()
        positionCheckpointJob = serviceScope.launch {
            while (::player.isInitialized && player.isPlaying) {
                delay(15_000L)
                if (::player.isInitialized && player.isPlaying) {
                    persistCurrentPosition(syncToTracksTable = false)
                }
            }
        }
    }

    private fun observeSettingsAndRestoreQueue() {
        serviceScope.launch {
            var firstEmission = true
            var lastOverlayEnabled: Boolean? = null
            var lastNotifKey: String? = null
            container.settingsRepository.settingsFlow
                .distinctUntilChanged()
                .collect { settings ->
                    latestSettings = settings
                    if (firstEmission) {
                        firstEmission = false
                        applyKaraokeConfig(settings, flushIfChanged = false)
                        balanceMonoAudioProcessor.setConfig(settings.stereoBalance, settings.monoAudioEnabled)
                        player.repeatMode = when (settings.repeatMode) {
                            RepeatModeOption.OFF -> Player.REPEAT_MODE_OFF
                            RepeatModeOption.ALL -> Player.REPEAT_MODE_ALL
                            RepeatModeOption.ONE -> Player.REPEAT_MODE_ONE
                        }
                        player.shuffleModeEnabled = settings.shuffleEnabled
                        player.skipSilenceEnabled = settings.skipSilence
                        val initPitch = KaraokeAudioProcessor.effectivePlaybackPitch(settings.playbackPitch, settings)
                        player.playbackParameters = PlaybackParameters(settings.playbackSpeed, initPitch)

                        // Restore persisted queue on startup (skip metadata-only demo items)
                        val queueIds = container.database.queueDao().getQueueTrackIdsOnce()
                        if (queueIds.isNotEmpty() && !settings.developerDemoModeEnabled) {
                            val tracksById = container.database.trackDao().getTracksByIds(queueIds).associateBy { it.id }
                            val ordered = queueIds.mapNotNull { tracksById[it] }.filter { !it.isDemoTrack() }
                            if (ordered.isNotEmpty()) {
                                val (savedTrackId, savedPosMs) = container.settingsRepository.getLastPlaybackPosition()
                                val targetTrackId = if (savedTrackId > 0L) savedTrackId else settings.lastPlayedTrackId
                                val targetPosMs = if (savedTrackId > 0L) savedPosMs else settings.lastPlayedPositionMs
                                val items = ordered.map { it.toMediaItem() }
                                val startIdx = ordered.indexOfFirst { it.id == targetTrackId }.coerceAtLeast(0)
                                val startPos = if (settings.resumeTrackPosition) targetPosMs.coerceAtLeast(0L) else 0L
                                player.setMediaItems(items, startIdx, startPos)
                                player.prepare()
                                ordered.getOrNull(startIdx)?.let { onTrackActivated(it.id, updateHistory = false) }
                            }
                        }
                    } else {
                        val effectivePitch = KaraokeAudioProcessor.effectivePlaybackPitch(settings.playbackPitch, settings)
                        val curParams = player.playbackParameters
                        if (kotlin.math.abs(curParams.speed - settings.playbackSpeed) > 0.005f ||
                            kotlin.math.abs(curParams.pitch - effectivePitch) > 0.005f
                        ) {
                            player.playbackParameters = PlaybackParameters(curParams.speed, effectivePitch)
                        }
                        applyKaraokeConfig(settings, flushIfChanged = true)
                        balanceMonoAudioProcessor.setConfig(settings.stereoBalance, settings.monoAudioEnabled)
                    }
                    val notifKey = "${settings.notificationShowPrevious}:${settings.notificationShowNext}:${settings.notificationShowFavorite}:${settings.notificationShowSeekBack}:${settings.notificationShowSeekForward}:${settings.seekIntervalSec}"
                    if (notifKey != lastNotifKey) {
                        lastNotifKey = notifKey
                        applyNotificationCustomization()
                    }
                    if (lastOverlayEnabled != settings.lyricsOverlayEnabled) {
                        lastOverlayEnabled = settings.lyricsOverlayEnabled
                        syncLyricsOverlayService(settings)
                    }
                    recomputeReplayGainAndVolume(settings)
                }
        }
    }

    private fun applyKaraokeConfig(settings: AppSettingsSnapshot, flushIfChanged: Boolean) {
        val supported = isVocalRemoverSupportedDevice(this)
        val effectiveEnabled = supported && settings.karaokeEnabled
        val newKey = "$effectiveEnabled:${settings.karaokeAiModelId}:${settings.karaokeUnloadedSegmentMode}"
        val prevKey = lastAppliedKaraokeKey
        karaokeAudioProcessor.setConfig(
            karaokeEnabled = effectiveEnabled,
            reduction = settings.karaokeVocalReduction,
            bassLock = settings.karaokePreserveBass,
            method = KaraokeVocalMethod.AI_MODEL,
            unloadedMode = settings.karaokeUnloadedSegmentMode
        )
        lastAppliedKaraokeKey = newKey
        if (flushIfChanged && prevKey != null && prevKey != newKey && ::player.isInitialized) {
            val prevParts = prevKey.split(':')
            val modelOrEnableChanged = prevParts.getOrNull(0) != effectiveEnabled.toString() ||
                prevParts.getOrNull(1) != settings.karaokeAiModelId
            if (player.playbackState == Player.STATE_READY && player.mediaItemCount > 0 && modelOrEnableChanged) {
                player.seekTo(player.currentPosition)
            }
            if (modelOrEnableChanged) {
                syncAiStemForCurrentTrack(settings)
            }
            evaluateAiStemPlaybackGate()
        }
    }

    private fun clearAiBufferingState() {
        pausedWaitingForAiStem = false
        waitingForAiTrackId = -1L
        aiBufferingMonitorJob?.cancel()
        aiBufferingMonitorJob = null
        container.neuralVocalSeparator.clearPlaybackStatus()
        sessionPlayer?.notifyBufferingStateChanged()
    }

    private fun isPositionReadyInSession(
        session: LiveNeuralStemSession?,
        positionMs: Long,
        fromUnreadyCallback: Boolean = false,
        callbackFrame: Long = -1L
    ): Boolean {
        if (session == null || session.isClosed() || session.isFailed) return false
        if (session.isFullySeparated) return true
        val posFrame = (positionMs.coerceAtLeast(0L) * session.sampleRate.toLong()) / 1000L
        if (session.decodeCompleted && session.totalFrames > 0L && posFrame >= session.totalFrames) {
            return true
        }
        if (!session.isFrameReady(posFrame)) return false
        if (fromUnreadyCallback && callbackFrame >= 0L && !session.isFrameReady(callbackFrame)) {
            val eofAtCb = session.decodeCompleted && session.totalFrames > 0L && callbackFrame >= session.totalFrames
            if (!eofAtCb) return false
        }
        val recentUnready = lastUnreadyAudioFrame
        if (recentUnready >= posFrame &&
            (recentUnready - posFrame) <= (session.sampleRate.toLong() * 2L) &&
            !session.isFrameReady(recentUnready)
        ) {
            val eofAtRecent = session.decodeCompleted && session.totalFrames > 0L && recentUnready >= session.totalFrames
            if (!eofAtRecent) return false
        }
        return true
    }

    private fun ensureAiBufferingMonitorRunning(trackId: Long, modelId: String) {
        if (aiBufferingMonitorJob?.isActive == true && waitingForAiTrackId == trackId) return
        aiBufferingMonitorJob?.cancel()
        aiBufferingMonitorJob = serviceScope.launch {
            while (pausedWaitingForAiStem && waitingForAiTrackId == trackId && currentTrackId == trackId) {
                val live = container.neuralVocalSeparator.getLiveSessionForTrack(trackId, modelId)
                if (live != null) {
                    withTimeoutOrNull(120L) {
                        live.chunkReadySignal.first()
                    }
                } else {
                    delay(80L)
                }
                if (!pausedWaitingForAiStem || waitingForAiTrackId != trackId || currentTrackId != trackId) break
                evaluateAiStemPlaybackGate()
            }
        }
    }

    private fun evaluateAiStemPlaybackGate(
        fromUnreadyCallback: Boolean = false,
        callbackFrame: Long = -1L
    ) {
        if (!::player.isInitialized || currentTrackId <= 0L) {
            karaokeAudioProcessor.setWaitingForAiStem(false)
            clearAiBufferingState()
            return
        }
        val settings = latestSettings
        val tid = currentTrackId
        if (!settings.karaokeEnabled || !isVocalRemoverSupportedDevice(this)) {
            val wasWaiting = pausedWaitingForAiStem
            clearAiBufferingState()
            karaokeAudioProcessor.setWaitingForAiStem(false)
            if (wasWaiting && (player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_BUFFERING)) {
                player.play()
            }
            sessionPlayer?.notifyBufferingStateChanged()
            if (wasWaiting) pushWidgetSnapshot()
            return
        }

        val unloadedMode = settings.karaokeUnloadedSegmentMode
        val modelDownloaded = container.karaokeModelManager.isModelDownloaded(settings.karaokeAiModelId)
        if (!modelDownloaded) {
            val wasWaiting = pausedWaitingForAiStem
            clearAiBufferingState()
            karaokeAudioProcessor.setWaitingForAiStem(false)
            if (wasWaiting && (player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_BUFFERING)) {
                player.play()
            }
            val useSpectral = unloadedMode == KaraokeUnloadedSegmentMode.SPECTRAL_FALLBACK
            container.neuralVocalSeparator.updatePlaybackStatus(
                VocalStemPlaybackStatus(
                    trackId = tid,
                    isBufferingForSegment = false,
                    isUsingSpectralFallback = useSpectral,
                    isModelMissing = true,
                    statusMessage = if (useSpectral) {
                        "Spectral AI active • Download an AI model for full separation"
                    } else {
                        "Download an AI model to separate vocals"
                    }
                )
            )
            sessionPlayer?.notifyBufferingStateChanged()
            if (wasWaiting) pushWidgetSnapshot()
            return
        }

        val sepState = container.neuralVocalSeparator.state.value
        if (sepState is NeuralSeparationState.Error && sepState.trackId == tid) {
            val wasWaiting = pausedWaitingForAiStem
            clearAiBufferingState()
            karaokeAudioProcessor.setWaitingForAiStem(false)
            if (wasWaiting && (player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_BUFFERING)) {
                player.play()
            }
            container.neuralVocalSeparator.updatePlaybackStatus(
                VocalStemPlaybackStatus(
                    trackId = tid,
                    isBufferingForSegment = false,
                    isUsingSpectralFallback = unloadedMode == KaraokeUnloadedSegmentMode.SPECTRAL_FALLBACK,
                    isModelMissing = false,
                    statusMessage = sepState.message
                )
            )
            sessionPlayer?.notifyBufferingStateChanged()
            if (wasWaiting) pushWidgetSnapshot()
            return
        }

        val posMs = player.currentPosition.coerceAtLeast(0L)
        val liveSession = container.neuralVocalSeparator.getLiveSessionForTrack(tid, settings.karaokeAiModelId)
        val ready = isPositionReadyInSession(liveSession, posMs, fromUnreadyCallback, callbackFrame)

        if (ready && liveSession != null) {
            karaokeAudioProcessor.setLiveStemSession(liveSession)
            karaokeAudioProcessor.setWaitingForAiStem(false)
            container.neuralVocalSeparator.clearPlaybackStatus()
            if (pausedWaitingForAiStem && waitingForAiTrackId == tid) {
                pausedWaitingForAiStem = false
                waitingForAiTrackId = -1L
                aiBufferingMonitorJob?.cancel()
                aiBufferingMonitorJob = null
                lastUnreadyAudioFrame = -1L
                lastUnreadyAudioFrameAtMs = 0L
                if (player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_BUFFERING) {
                    player.seekTo(posMs)
                    player.play()
                } else if (player.playbackState == Player.STATE_IDLE && player.mediaItemCount > 0) {
                    player.prepare()
                    player.play()
                }
                sessionPlayer?.notifyBufferingStateChanged()
                pushWidgetSnapshot()
            }
            return
        }

        // Segment at current position is NOT yet separated by AI model
        karaokeAudioProcessor.setWaitingForAiStem(true)
        container.neuralVocalSeparator.notifySeekPosition(tid, posMs)
        syncAiStemForCurrentTrack(settings)

        if (unloadedMode == KaraokeUnloadedSegmentMode.SPECTRAL_FALLBACK) {
            // User chose real-time Spectral AI fallback while the AI chunk loads in the background
            val wasWaiting = pausedWaitingForAiStem
            pausedWaitingForAiStem = false
            waitingForAiTrackId = -1L
            aiBufferingMonitorJob?.cancel()
            aiBufferingMonitorJob = null
            if (wasWaiting && (player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_BUFFERING)) {
                player.play()
            }
            sessionPlayer?.notifyBufferingStateChanged()
            if (wasWaiting) pushWidgetSnapshot()
            val pctText = if (sepState is NeuralSeparationState.Processing && sepState.trackId == tid) {
                " (${(sepState.progress * 100f).roundToInt().coerceIn(0, 99)}%)"
            } else ""
            container.neuralVocalSeparator.updatePlaybackStatus(
                VocalStemPlaybackStatus(
                    trackId = tid,
                    isBufferingForSegment = false,
                    isUsingSpectralFallback = true,
                    isModelMissing = false,
                    bufferingPositionMs = posMs,
                    statusMessage = "Spectral AI active • AI loading segment$pctText…"
                )
            )
            return
        }

        // WAIT_LOADING mode: output clean silence in processor, hold playback in STATE_BUFFERING until chunk finishes
        if (player.playWhenReady || (pausedWaitingForAiStem && waitingForAiTrackId == tid)) {
            pausedWaitingForAiStem = true
            waitingForAiTrackId = tid
            if (player.playWhenReady) {
                pendingInternalAiPauses++
                player.pause()
            }
            val msg = if (sepState is NeuralSeparationState.Processing && sepState.trackId == tid) {
                val pct = (sepState.progress * 100f).roundToInt().coerceIn(0, 99)
                "Loading AI vocal stem… ($pct%)"
            } else {
                "Separating vocals at current position…"
            }
            container.neuralVocalSeparator.updatePlaybackStatus(
                VocalStemPlaybackStatus(
                    trackId = tid,
                    isBufferingForSegment = true,
                    isUsingSpectralFallback = false,
                    isModelMissing = false,
                    bufferingPositionMs = posMs,
                    statusMessage = msg
                )
            )
            sessionPlayer?.notifyBufferingStateChanged()
            ensureAiBufferingMonitorRunning(tid, settings.karaokeAiModelId)
            pushWidgetSnapshot()
        }
    }

    private fun syncAiStemForCurrentTrack(settings: AppSettingsSnapshot) {
        val tid = currentTrackId
        if (tid <= 0L || !::player.isInitialized) return
        if (!settings.karaokeEnabled || !isVocalRemoverSupportedDevice(this)) {
            syncAiStemJob?.cancel()
            syncAiStemKey = null
            karaokeAudioProcessor.setWaitingForAiStem(false)
            karaokeAudioProcessor.setLiveStemSession(null)
            container.neuralVocalSeparator.cancelSeparation()
            clearAiBufferingState()
            if (activeAiStemTrackId == tid) {
                restoreOriginalTrackUri(tid)
            }
            return
        }

        val live = container.neuralVocalSeparator.getLiveSessionForTrack(tid, settings.karaokeAiModelId)
        if (live != null) {
            karaokeAudioProcessor.setLiveStemSession(live)
            val posMs = player.currentPosition.coerceAtLeast(0L)
            live.updatePreferredPlayhead((posMs * live.sampleRate.toLong()) / 1000L)
            return
        }

        val requestKey = tid to settings.karaokeAiModelId
        if (syncAiStemJob?.isActive == true && syncAiStemKey == requestKey) return
        syncAiStemJob?.cancel()
        syncAiStemKey = requestKey
        syncAiStemJob = serviceScope.launch {
            val stem = withContext(Dispatchers.IO) {
                container.karaokeModelManager.findCachedStemFile(tid, settings.karaokeAiModelId)
            }
            if (tid != currentTrackId || !latestSettings.karaokeEnabled) return@launch
            if (stem != null) {
                val opened = container.neuralVocalSeparator.openCachedStemSession(tid, settings.karaokeAiModelId, stem)
                if (tid != currentTrackId || !latestSettings.karaokeEnabled) return@launch
                if (opened != null) {
                    karaokeAudioProcessor.setLiveStemSession(opened)
                    evaluateAiStemPlaybackGate()
                    return@launch
                } else {
                    withContext(Dispatchers.IO) { runCatching { stem.delete() } }
                }
            }

            karaokeAudioProcessor.setLiveStemSession(null)
            if (container.karaokeModelManager.isModelDownloaded(settings.karaokeAiModelId)) {
                val track = withContext(Dispatchers.IO) {
                    container.database.trackDao().getTrackById(tid)
                } ?: return@launch
                if (tid != currentTrackId || !latestSettings.karaokeEnabled) return@launch
                val posMs = player.currentPosition.coerceAtLeast(0L)
                container.neuralVocalSeparator.notifySeekPosition(tid, posMs)
                container.neuralVocalSeparator.startSeparation(
                    trackId = track.id,
                    trackTitle = track.title,
                    contentUri = Uri.parse(track.contentUri),
                    modelId = settings.karaokeAiModelId,
                    vocalReduction = settings.karaokeVocalReduction,
                    estimatedDurationMs = track.durationMs
                )
            } else {
                karaokeAudioProcessor.setWaitingForAiStem(false)
                evaluateAiStemPlaybackGate()
            }
        }
    }

    private fun restoreOriginalTrackUri(trackId: Long) {
        serviceScope.launch(Dispatchers.IO) {
            val track = container.database.trackDao().getTrackById(trackId) ?: return@launch
            withContext(Dispatchers.Main) {
                swapCurrentMediaItemUri(trackId, Uri.parse(track.contentUri), isAiStem = false, stemPath = null)
            }
        }
    }

    private fun swapCurrentMediaItemUri(
        trackId: Long,
        targetUri: Uri,
        isAiStem: Boolean,
        stemPath: String?
    ) {
        if (!::player.isInitialized || currentTrackId != trackId) return
        val curIdx = player.currentMediaItemIndex
        if (curIdx !in 0 until player.mediaItemCount) return
        val currentItem = player.getMediaItemAt(curIdx)
        if (currentItem.mediaId != trackId.toString()) return
        val existingUri = currentItem.localConfiguration?.uri
        if (existingUri == targetUri) {
            activeAiStemTrackId = if (isAiStem) trackId else -1L
            activeAiStemPath = if (isAiStem) stemPath else null
            return
        }
        val savedPos = player.currentPosition.coerceAtLeast(0L)
        val wasPlaying = player.playWhenReady
        val updatedItem = currentItem.buildUpon().setUri(targetUri).build()
        activeAiStemTrackId = if (isAiStem) trackId else -1L
        activeAiStemPath = if (isAiStem) stemPath else null
        player.replaceMediaItem(curIdx, updatedItem)
        player.seekTo(curIdx, savedPos)
        player.prepare()
        player.playWhenReady = wasPlaying
    }

    private fun syncLyricsOverlayService(settings: AppSettingsSnapshot) {
        val intent = Intent(this, LyricsOverlayService::class.java)
        if (settings.lyricsOverlayEnabled && Settings.canDrawOverlays(this)) {
            val canStartSafely = app.isAppInForeground || (::player.isInitialized && player.isPlaying)
            if (canStartSafely) {
                runCatching { startService(intent) }
            }
        } else {
            runCatching { stopService(intent) }
        }
    }

    private var currentTrackReplayGainDb: Float? = null

    private fun recomputeReplayGainAndVolume(settings: AppSettingsSnapshot) {
        val rgDb = currentTrackReplayGainDb
        currentReplayGainFactor = if (settings.replayGainEnabled && (rgDb != null || settings.replayGainPreampDb != 0f)) {
            val totalDb = (rgDb ?: 0f) + settings.replayGainPreampDb
            (10.0.pow((totalDb / 20.0).toDouble())).toFloat().coerceIn(0.25f, 1.5f)
        } else {
            1.0f
        }
        applyEffectiveVolume()
    }

    private fun buildNotificationPlayerCommands(settings: AppSettingsSnapshot): Player.Commands {
        val builder = MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS.buildUpon()
        if (!settings.notificationShowPrevious) {
            builder.remove(Player.COMMAND_SEEK_TO_PREVIOUS)
            builder.remove(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
        }
        if (!settings.notificationShowNext) {
            builder.remove(Player.COMMAND_SEEK_TO_NEXT)
            builder.remove(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
        }
        return builder.build()
    }

    private fun buildNotificationCustomButtons(settings: AppSettingsSnapshot): List<CommandButton> {
        val list = mutableListOf<CommandButton>()
        if (settings.notificationShowSeekBack) {
            list += CommandButton.Builder(CommandButton.ICON_SKIP_BACK)
                .setDisplayName("Rewind ${settings.seekIntervalSec}s")
                .setCustomIconResId(R.drawable.ic_notif_replay_10)
                .setSessionCommand(SessionCommand(CMD_NOTIF_SEEK_BACK, Bundle.EMPTY))
                .build()
        }
        if (settings.notificationShowFavorite) {
            val favIcon = if (currentTrackIsFavorite) {
                CommandButton.ICON_HEART_FILLED
            } else {
                CommandButton.ICON_HEART_UNFILLED
            }
            list += CommandButton.Builder(favIcon)
                .setDisplayName(if (currentTrackIsFavorite) "Unlike" else "Like")
                .setSessionCommand(SessionCommand(CMD_NOTIF_TOGGLE_FAVORITE, Bundle.EMPTY))
                .build()
        }
        if (settings.notificationShowSeekForward) {
            list += CommandButton.Builder(CommandButton.ICON_SKIP_FORWARD)
                .setDisplayName("Forward ${settings.seekIntervalSec}s")
                .setCustomIconResId(R.drawable.ic_notif_forward_10)
                .setSessionCommand(SessionCommand(CMD_NOTIF_SEEK_FORWARD, Bundle.EMPTY))
                .build()
        }
        list += CommandButton.Builder(CommandButton.ICON_UNDEFINED)
            .setDisplayName(getString(R.string.action_close))
            .setCustomIconResId(R.drawable.ic_notif_close)
            .setSessionCommand(SessionCommand(CMD_NOTIF_CLOSE, Bundle.EMPTY))
            .build()
        return list
    }

    private fun applyNotificationCustomization() {
        val session = mediaLibrarySession ?: return
        val settings = latestSettings
        val customButtons = buildNotificationCustomButtons(settings)
        val notifPlayerCommands = buildNotificationPlayerCommands(settings)
        val notifSessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS.buildUpon()
            .add(SessionCommand(CMD_REFRESH_SETTINGS, Bundle.EMPTY))
            .add(SessionCommand(CMD_NOTIF_TOGGLE_FAVORITE, Bundle.EMPTY))
            .add(SessionCommand(CMD_NOTIF_SEEK_BACK, Bundle.EMPTY))
            .add(SessionCommand(CMD_NOTIF_SEEK_FORWARD, Bundle.EMPTY))
            .add(SessionCommand(CMD_SYNC_CURRENT_METADATA, Bundle.EMPTY))
            .add(SessionCommand(CMD_NOTIF_CLOSE, Bundle.EMPTY))
            .build()

        session.connectedControllers.forEach { ctrl ->
            if (session.isMediaNotificationController(ctrl)) {
                session.setAvailableCommands(ctrl, notifSessionCommands, notifPlayerCommands)
                session.setCustomLayout(ctrl, customButtons)
            }
        }
    }

    private fun attachAudioEffects(sessionId: Int) {
        if (sessionId <= 0) return
        serviceScope.launch {
            val s = container.settingsRepository.currentSettings()
            container.audioEffectsController.attachToSession(
                audioSessionId = sessionId,
                enabled = s.equalizerEnabled,
                savedBandsCsv = s.equalizerBandsCsv,
                bassStrength = s.bassBoostStrength,
                virtStrength = s.virtualizerStrength,
                loudnessMb = s.loudnessGainMb,
                presetName = s.equalizerSelectedPreset
            )
        }
    }

    private fun onTrackActivated(trackId: Long, updateHistory: Boolean = true) {
        if (currentTrackId != trackId) {
            syncAiStemJob?.cancel()
            clearAiBufferingState()
            lastUnreadyAudioFrame = -1L
            lastUnreadyAudioFrameAtMs = 0L
            karaokeAudioProcessor.setLiveStemSession(null)
            val holdSilenceForAi = isVocalRemoverSupportedDevice(this) &&
                latestSettings.karaokeEnabled &&
                latestSettings.karaokeUnloadedSegmentMode == KaraokeUnloadedSegmentMode.WAIT_LOADING &&
                container.karaokeModelManager.isModelDownloaded(latestSettings.karaokeAiModelId)
            karaokeAudioProcessor.setWaitingForAiStem(holdSilenceForAi)
            container.neuralVocalSeparator.releaseActiveLiveSessionIfDifferent(trackId)
        }
        currentTrackId = trackId
        currentTrackStartedAtMs = System.currentTimeMillis()
        if (trackId <= 0L) {
            karaokeAudioProcessor.setWaitingForAiStem(false)
            val currentItem = if (::player.isInitialized) player.currentMediaItem else null
            val extras = currentItem?.mediaMetadata?.extras
            lastTrackDurationMs = 0L
            currentTrackIsFavorite = extras?.getBoolean("isFavorite", false) ?: false
            currentTrackArtworkUri = currentItem?.mediaMetadata?.artworkUri?.toString()
            currentTrackContentUri = currentItem?.localConfiguration?.uri?.toString()
            val codec = extras?.getString("codec").orEmpty().ifBlank { "AUDIO" }
            val br = extras?.getInt("bitrateKbps", 0) ?: 0
            currentTrackFormatBadge = if (br > 0) "$codec • ${br}k" else codec
            currentReplayGainFactor = 1.0f
            currentPerTrackVolume = 1.0f
            val settings = latestSettings
            val effectivePitch = KaraokeAudioProcessor.effectivePlaybackPitch(settings.playbackPitch, settings)
            if (::player.isInitialized) {
                player.playbackParameters = PlaybackParameters(settings.playbackSpeed, effectivePitch)
            }
            applyEffectiveVolume()
            applyNotificationCustomization()
            pushWidgetSnapshot()
            return
        }
        serviceScope.launch(Dispatchers.IO) {
            val track = container.database.trackDao().getTrackById(trackId) ?: return@launch
            lastTrackDurationMs = track.durationMs
            currentTrackIsFavorite = track.isFavorite
            currentTrackArtworkUri = track.artworkUri
            currentTrackContentUri = track.contentUri
            currentTrackFormatBadge = buildString {
                append(track.format)
                if (track.bitrateKbps > 0) append(" • ${track.bitrateKbps}k")
            }
            val settings = container.settingsRepository.currentSettings()
            val rgDb = track.replayGainTrackDb ?: track.replayGainAlbumDb
            currentTrackReplayGainDb = rgDb
            currentReplayGainFactor = if (settings.replayGainEnabled && (rgDb != null || settings.replayGainPreampDb != 0f)) {
                val totalDb = (rgDb ?: 0f) + settings.replayGainPreampDb
                (10.0.pow((totalDb / 20.0).toDouble())).toFloat().coerceIn(0.25f, 1.5f)
            } else {
                1.0f
            }
            currentPerTrackVolume = track.perTrackVolumeGain.coerceIn(0.2f, 1.5f)
            if (updateHistory) {
                container.database.queueDao().insertQueueHistory(QueueHistoryEntity(trackId = trackId))
            }
            val targetSpeed = track.perTrackSpeed ?: settings.playbackSpeed
            val savedPlaybackPos = if (updateHistory && settings.longTrackAutoResumeMin > 0) {
                container.settingsRepository.getLastPlaybackPosition()
            } else {
                -1L to 0L
            }
            serviceScope.launch(Dispatchers.Main) {
                val effectivePitch = KaraokeAudioProcessor.effectivePlaybackPitch(settings.playbackPitch, settings)
                player.playbackParameters = PlaybackParameters(targetSpeed, effectivePitch)
                if (updateHistory && settings.longTrackAutoResumeMin > 0) {
                    val thresholdMs = settings.longTrackAutoResumeMin * 60_000L
                    val datastoreResume = if (savedPlaybackPos.first == track.id) savedPlaybackPos.second else 0L
                    val effectiveResumeMs = maxOf(track.lastResumePosMs, datastoreResume)
                    if (track.durationMs >= thresholdMs &&
                        effectiveResumeMs in 5_000L until (track.durationMs - 10_000L).coerceAtLeast(5_000L) &&
                        player.currentPosition < 3_000L
                    ) {
                        player.seekTo(effectiveResumeMs)
                    }
                }
                applyEffectiveVolume()
                val effectiveCrossfade = settings.crossfadeSeconds
                triggerFadeInIfEnabled(settings.fadeOnPauseResume || effectiveCrossfade > 0f, effectiveCrossfade)
                applyNotificationCustomization()
                pushWidgetSnapshot()
                syncAiStemForCurrentTrack(settings)
                evaluateAiStemPlaybackGate()
            }
        }
    }

    private fun triggerFadeInIfEnabled(enabled: Boolean, crossfadeSec: Float = 0f) {
        if (!enabled) {
            crossfadeFactor = 1f
            applyEffectiveVolume()
            return
        }
        crossfadeJob?.cancel()
        val totalDurationMs = if (crossfadeSec > 0.2f) (crossfadeSec * 450L).toLong().coerceIn(360L, 4500L) else 360L
        val steps = if (totalDurationMs > 1000L) 16 else 8
        val stepDelay = (totalDurationMs / steps).coerceAtLeast(30L)
        crossfadeJob = serviceScope.launch {
            crossfadeFactor = 0.15f
            applyEffectiveVolume()
            for (i in 1..steps) {
                delay(stepDelay)
                crossfadeFactor = 0.15f + (0.85f * (i.toFloat() / steps))
                applyEffectiveVolume()
            }
        }
    }

    private fun applyEffectiveVolume() {
        if (!::player.isInitialized) return
        val combined = (currentReplayGainFactor * currentPerTrackVolume * sleepTimerVolumeFactor * crossfadeFactor)
            .coerceIn(0f, 1f)
        player.volume = combined
    }

    private fun persistCurrentPosition(syncToTracksTable: Boolean = true) {
        val id = currentTrackId
        if (id <= 0L || !::player.isInitialized) return
        val pos = player.currentPosition.coerceAtLeast(0L)
        if (!syncToTracksTable && id == lastCheckpointedTrackId && kotlin.math.abs(pos - lastCheckpointedPosMs) < 3_000L) {
            return
        }
        lastCheckpointedTrackId = id
        lastCheckpointedPosMs = pos
        val shouldPersistResumeToRoom = syncToTracksTable &&
            latestSettings.longTrackAutoResumeMin > 0 &&
            lastTrackDurationMs >= latestSettings.longTrackAutoResumeMin * 60_000L
        serviceScope.launch(Dispatchers.IO) {
            container.settingsRepository.savePlaybackPosition(id, pos)
            if (shouldPersistResumeToRoom) {
                container.database.trackDao().updateResumePosition(id, pos)
            }
        }
    }

    private fun recordTrackFinish(skipped: Boolean) {
        val trackId = currentTrackId
        if (trackId <= 0L || currentTrackStartedAtMs <= 0L) return
        val listenedMs = (System.currentTimeMillis() - currentTrackStartedAtMs).coerceAtLeast(0L)
        if (listenedMs < 2000L) return
        serviceScope.launch(Dispatchers.IO) {
            val settings = container.settingsRepository.currentSettings()
            if (!settings.listeningStatsEnabled) return@launch
            val dayBucket = DAY_BUCKET_FORMAT.get()?.format(Date())
                ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            if (skipped) {
                container.database.trackDao().recordSkip(trackId, listenedMs)
            } else {
                container.database.trackDao().recordPlayCompletion(trackId, System.currentTimeMillis(), listenedMs)
            }
            container.database.historyAndStatsDao().insertHistory(
                PlaybackHistoryEntity(
                    trackId = trackId,
                    startedAt = currentTrackStartedAtMs,
                    listenedMs = listenedMs,
                    completed = !skipped,
                    skipped = skipped,
                    dayBucket = dayBucket
                )
            )
        }
    }

    private fun persistCurrentPositionSync() {
        val id = currentTrackId
        if (id <= 0L || !::player.isInitialized) return
        val pos = player.currentPosition.coerceAtLeast(0L)
        val shouldPersistResumeToRoom = latestSettings.longTrackAutoResumeMin > 0 &&
            lastTrackDurationMs >= latestSettings.longTrackAutoResumeMin * 60_000L
        runBlocking(Dispatchers.IO) {
            withTimeoutOrNull(400L) {
                container.settingsRepository.savePlaybackPosition(id, pos)
                if (shouldPersistResumeToRoom) {
                    container.database.trackDao().updateResumePosition(id, pos)
                }
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaLibrarySession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        persistCurrentPositionSync()
        if (!::player.isInitialized || (!player.playWhenReady && !isAiBufferingActive()) || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        persistCurrentPosition()
        widgetTickerJob?.cancel()
        positionCheckpointJob?.cancel()
        crossfadeJob?.cancel()
        aiBufferingMonitorJob?.cancel()
        syncAiStemJob?.cancel()
        clearAiBufferingState()
        container.sleepTimerController?.cancel()
        container.audioEffectsController.release()
        container.realtimeSpectrumAudioProcessor.clearSpectrum()
        karaokeAudioProcessor.setOnUnreadyFrameEncountered(null)
        karaokeAudioProcessor.setLiveStemSession(null)
        if (noisyReceiverRegistered) {
            runCatching { unregisterReceiver(becomingNoisyReceiver) }
        }
        if (widgetSyncReceiverRegistered) {
            runCatching { unregisterReceiver(widgetSyncReceiver) }
        }
        if (screenStateReceiverRegistered) {
            runCatching { unregisterReceiver(screenStateReceiver) }
        }
        if (volumeReceiverRegistered) {
            runCatching { unregisterReceiver(volumeChangeReceiver) }
        }
        if (volumeObserverRegistered) {
            runCatching { contentResolver.unregisterContentObserver(volumeContentObserver) }
        }
        mediaLibrarySession?.run {
            player.release()
            release()
            mediaLibrarySession = null
        }
        notificationProvider?.release()
        notificationProvider = null
        secondaryCrossfadePlayer?.release()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == CadenceWidgetUpdater.ACTION_SHUFFLE_PLAY_ALL) {
            serviceScope.launch {
                val all = withContext(Dispatchers.IO) {
                    container.database.trackDao().getAllAvailableTracks().filter { !it.isDemoTrack() }
                }.shuffled()
                if (all.isNotEmpty() && ::player.isInitialized) {
                    player.shuffleModeEnabled = true
                    player.setMediaItems(all.map { it.toMediaItem() }, 0, 0L)
                    player.prepare()
                    player.play()
                    onTrackActivated(all.first().id, updateHistory = false)
                    pushWidgetSnapshot()
                }
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private inner class CadenceLibraryCallback : MediaLibrarySession.Callback {

        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS.buildUpon()
                .add(SessionCommand(CMD_REFRESH_SETTINGS, Bundle.EMPTY))
                .add(SessionCommand(CMD_NOTIF_TOGGLE_FAVORITE, Bundle.EMPTY))
                .add(SessionCommand(CMD_NOTIF_SEEK_BACK, Bundle.EMPTY))
                .add(SessionCommand(CMD_NOTIF_SEEK_FORWARD, Bundle.EMPTY))
                .add(SessionCommand(CMD_SYNC_CURRENT_METADATA, Bundle.EMPTY))
                .add(SessionCommand(CMD_APPLY_AI_STEM, Bundle.EMPTY))
                .add(SessionCommand(CMD_CANCEL_AI_BUFFERING, Bundle.EMPTY))
                .add(SessionCommand(CMD_NOTIFY_SEEK_TARGET, Bundle.EMPTY))
                .add(SessionCommand(CMD_NOTIF_CLOSE, Bundle.EMPTY))
                .build()
            val isNotif = session.isMediaNotificationController(controller)
            val playerCommands = if (isNotif) {
                buildNotificationPlayerCommands(latestSettings)
            } else {
                MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS
            }
            val builder = MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .setAvailablePlayerCommands(playerCommands)
            if (isNotif) {
                builder.setCustomLayout(buildNotificationCustomButtons(latestSettings))
            }
            return builder.build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            when (customCommand.customAction) {
                CMD_REFRESH_SETTINGS -> {
                    serviceScope.launch {
                        val s = container.settingsRepository.currentSettings()
                        latestSettings = s
                        applyKaraokeConfig(s, flushIfChanged = true)
                        balanceMonoAudioProcessor.setConfig(s.stereoBalance, s.monoAudioEnabled)
                        player.skipSilenceEnabled = s.skipSilence
                        val curSpeed = player.playbackParameters.speed.takeIf { it > 0f } ?: s.playbackSpeed
                        val effectivePitch = KaraokeAudioProcessor.effectivePlaybackPitch(s.playbackPitch, s)
                        player.playbackParameters = PlaybackParameters(curSpeed, effectivePitch)
                        recomputeReplayGainAndVolume(s)
                        syncLyricsOverlayService(s)
                        applyNotificationCustomization()
                    }
                }
                CMD_NOTIF_TOGGLE_FAVORITE -> {
                    val tid = currentTrackId
                    if (tid > 0L) {
                        serviceScope.launch {
                            val next = !currentTrackIsFavorite
                            withContext(Dispatchers.IO) {
                                container.database.trackDao().setFavorite(tid, next)
                            }
                            currentTrackIsFavorite = next
                            applyNotificationCustomization()
                            container.playerConnection.refreshCurrentTrackFromDb()
                            CadenceWidgetUpdater.updateFavoriteState(this@CadenceMediaService, tid, next)
                            pushWidgetSnapshot()
                        }
                    }
                }
                CMD_NOTIF_SEEK_BACK -> {
                    if (::player.isInitialized) {
                        val delta = latestSettings.seekIntervalSec.coerceAtLeast(1) * 1000L
                        player.seekTo((player.currentPosition - delta).coerceAtLeast(0L))
                    }
                }
                CMD_NOTIF_SEEK_FORWARD -> {
                    if (::player.isInitialized) {
                        val delta = latestSettings.seekIntervalSec.coerceAtLeast(1) * 1000L
                        val dur = player.duration.coerceAtLeast(0L)
                        val target = if (dur > 0L) (player.currentPosition + delta).coerceAtMost(dur) else player.currentPosition + delta
                        player.seekTo(target)
                    }
                }
                CMD_SYNC_CURRENT_METADATA -> {
                    val tid = currentTrackId
                    if (tid > 0L) {
                        serviceScope.launch {
                            val updated = withContext(Dispatchers.IO) {
                                container.database.trackDao().getTrackById(tid)
                            }
                            if (updated != null) {
                                currentTrackIsFavorite = updated.isFavorite
                                currentTrackArtworkUri = updated.artworkUri
                                currentTrackContentUri = updated.contentUri
                                currentPerTrackVolume = updated.perTrackVolumeGain.coerceIn(0.2f, 1.5f)
                                applyEffectiveVolume()
                                currentTrackFormatBadge = buildString {
                                    append(updated.format)
                                    if (updated.bitrateKbps > 0) append(" • ${updated.bitrateKbps}k")
                                }
                                if (::player.isInitialized) {
                                    val curIdx = player.currentMediaItemIndex
                                    if (curIdx in 0 until player.mediaItemCount &&
                                        player.getMediaItemAt(curIdx).mediaId == tid.toString()
                                    ) {
                                        val activeStemUri = activeAiStemPath
                                            ?.takeIf { activeAiStemTrackId == tid && File(it).exists() }
                                            ?.let { Uri.fromFile(File(it)) }
                                        player.replaceMediaItem(curIdx, updated.toMediaItem(activeStemUri))
                                    }
                                }
                                applyNotificationCustomization()
                                pushWidgetSnapshot()
                            }
                        }
                    }
                }
                CMD_APPLY_AI_STEM -> {
                    val tid = args.getLong("trackId", -1L)
                    val stemPath = args.getString("stemPath").orEmpty()
                    if (tid > 0L && tid == currentTrackId) {
                        serviceScope.launch {
                            val live = container.neuralVocalSeparator.getLiveSessionForTrack(tid, latestSettings.karaokeAiModelId)
                            if (live != null) {
                                karaokeAudioProcessor.setLiveStemSession(live)
                                evaluateAiStemPlaybackGate()
                            } else if (stemPath.isNotBlank() && File(stemPath).exists()) {
                                val opened = container.neuralVocalSeparator.openCachedStemSession(
                                    trackId = tid,
                                    modelId = latestSettings.karaokeAiModelId,
                                    stemFile = File(stemPath)
                                )
                                if (tid == currentTrackId) {
                                    karaokeAudioProcessor.setLiveStemSession(opened)
                                    evaluateAiStemPlaybackGate()
                                }
                            } else {
                                karaokeAudioProcessor.setLiveStemSession(null)
                                evaluateAiStemPlaybackGate()
                            }
                        }
                    }
                }
                CMD_CANCEL_AI_BUFFERING -> {
                    clearAiBufferingState()
                    if (::player.isInitialized && player.playWhenReady) {
                        player.pause()
                    }
                    sessionPlayer?.notifyBufferingStateChanged()
                    pushWidgetSnapshot()
                }
                CMD_NOTIFY_SEEK_TARGET -> {
                    val posMs = args.getLong("positionMs", -1L)
                    val tid = currentTrackId
                    if (tid > 0L && posMs >= 0L) {
                        lastUnreadyAudioFrame = -1L
                        lastUnreadyAudioFrameAtMs = 0L
                        container.neuralVocalSeparator.notifySeekPosition(tid, posMs)
                        if (latestSettings.karaokeEnabled) {
                            evaluateAiStemPlaybackGate()
                        }
                    }
                }
                CMD_NOTIF_CLOSE -> {
                    crossfadeJob?.cancel()
                    clearAiBufferingState()
                    if (::player.isInitialized) {
                        if (player.isPlaying) {
                            player.pause()
                        }
                        player.playWhenReady = false
                        persistCurrentPosition()
                        sessionPlayer?.notifyBufferingStateChanged()
                        pushWidgetSnapshot()
                    }
                    @Suppress("DEPRECATION")
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    androidx.core.app.NotificationManagerCompat.from(this@CadenceMediaService)
                        .cancel(CadenceMediaNotificationProvider.NOTIFICATION_ID)
                    stopSelf()
                }
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }

        // System Media Browser Root
        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val root = MediaItem.Builder()
                .setMediaId(ROOT_ID)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle("Octave Library")
                        .setIsBrowsable(true)
                        .setIsPlayable(false)
                        .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                        .build()
                ).build()
            return Futures.immediateFuture(LibraryResult.ofItem(root, params))
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            val future = com.google.common.util.concurrent.SettableFuture.create<LibraryResult<ImmutableList<MediaItem>>>()
            serviceScope.launch(Dispatchers.IO) {
                val items: List<MediaItem> = when (parentId) {
                    ROOT_ID -> listOf(
                        browsableFolder(NODE_SONGS, "Songs"),
                        browsableFolder(NODE_RECENT, "Recently Played"),
                        browsableFolder(NODE_FAVORITES, "Favorites"),
                        browsableFolder(NODE_PLAYLISTS, "Playlists")
                    )
                    NODE_SONGS -> container.database.trackDao().getAllAvailableTracks().take(200).map { it.toMediaItem() }
                    NODE_RECENT -> container.database.trackDao().getAllAvailableTracks()
                        .filter { it.lastPlayedAt > 0 }
                        .sortedByDescending { it.lastPlayedAt }
                        .take(50)
                        .map { it.toMediaItem() }
                    NODE_FAVORITES -> container.database.trackDao().getAllAvailableTracks()
                        .filter { it.isFavorite }
                        .map { it.toMediaItem() }
                    NODE_PLAYLISTS -> container.database.playlistDao().getAllPlaylistsOnce().map { pl ->
                        browsableFolder("playlist:${pl.id}", pl.name)
                    }
                    else -> if (parentId.startsWith("playlist:")) {
                        val id = parentId.removePrefix("playlist:").toLongOrNull() ?: 0L
                        container.database.playlistDao().getPlaylistTracksOnce(id).map { it.toMediaItem() }
                    } else emptyList()
                }
                future.set(LibraryResult.ofItemList(ImmutableList.copyOf(items), params))
            }
            return future
        }

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>
        ): ListenableFuture<MutableList<MediaItem>> {
            val resolved = mediaItems.map { item ->
                if (item.localConfiguration != null) item
                else {
                    item.buildUpon().setUri(item.requestMetadata.mediaUri).build()
                }
            }.toMutableList()
            return Futures.immediateFuture(resolved)
        }

        override fun onPlaybackResumption(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val future = com.google.common.util.concurrent.SettableFuture.create<MediaSession.MediaItemsWithStartPosition>()
            serviceScope.launch(Dispatchers.IO) {
                val result = runCatching {
                    val settings = container.settingsRepository.currentSettings()
                    val queueIds = container.database.queueDao().getQueueTrackIdsOnce()
                    if (queueIds.isNotEmpty() && !settings.developerDemoModeEnabled) {
                        val tracksById = container.database.trackDao().getTracksByIds(queueIds).associateBy { it.id }
                        val ordered = queueIds.mapNotNull { tracksById[it] }.filter { !it.isDemoTrack() }
                        if (ordered.isNotEmpty()) {
                            val (savedTrackId, savedPosMs) = container.settingsRepository.getLastPlaybackPosition()
                            val targetTrackId = if (savedTrackId > 0L) savedTrackId else settings.lastPlayedTrackId
                            val targetPosMs = if (savedTrackId > 0L) savedPosMs else settings.lastPlayedPositionMs
                            val startIdx = ordered.indexOfFirst { it.id == targetTrackId }.coerceAtLeast(0)
                            val startPos = if (settings.resumeTrackPosition) targetPosMs.coerceAtLeast(0L) else 0L
                            MediaSession.MediaItemsWithStartPosition(
                                ordered.map { it.toMediaItem() },
                                startIdx,
                                startPos
                            )
                        } else {
                            MediaSession.MediaItemsWithStartPosition(emptyList(), 0, 0L)
                        }
                    } else if (settings.developerDemoModeEnabled) {
                        MediaSession.MediaItemsWithStartPosition(emptyList(), 0, 0L)
                    } else {
                        val fallback = container.database.trackDao().getAllAvailableTracks()
                            .filter { !it.isDemoTrack() }
                            .take(50)
                        MediaSession.MediaItemsWithStartPosition(
                            fallback.map { it.toMediaItem() },
                            0,
                            0L
                        )
                    }
                }.getOrElse {
                    MediaSession.MediaItemsWithStartPosition(emptyList(), 0, 0L)
                }
                future.set(result)
            }
            return future
        }
    }

    private fun browsableFolder(id: String, title: String): MediaItem {
        return MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                    .build()
            ).build()
    }

    companion object {
        private val DAY_BUCKET_FORMAT = object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        }
        const val ROOT_ID = "cadence_root"
        const val NODE_SONGS = "cadence_songs"
        const val NODE_RECENT = "cadence_recent"
        const val NODE_FAVORITES = "cadence_favorites"
        const val NODE_PLAYLISTS = "cadence_playlists"
        const val CMD_REFRESH_SETTINGS = "com.example.CMD_REFRESH_SETTINGS"
        const val CMD_NOTIF_TOGGLE_FAVORITE = "com.example.CMD_NOTIF_TOGGLE_FAVORITE"
        const val CMD_NOTIF_SEEK_BACK = "com.example.CMD_NOTIF_SEEK_BACK"
        const val CMD_NOTIF_SEEK_FORWARD = "com.example.CMD_NOTIF_SEEK_FORWARD"
        const val CMD_SYNC_CURRENT_METADATA = "com.example.CMD_SYNC_CURRENT_METADATA"
        const val CMD_APPLY_AI_STEM = "com.example.CMD_APPLY_AI_STEM"
        const val CMD_CANCEL_AI_BUFFERING = "com.example.CMD_CANCEL_AI_BUFFERING"
        const val CMD_NOTIFY_SEEK_TARGET = "com.example.CMD_NOTIFY_SEEK_TARGET"
        const val CMD_NOTIF_CLOSE = "com.example.CMD_NOTIF_CLOSE"
        const val VOLUME_CHANGED_ACTION = "android.media.VOLUME_CHANGED_ACTION"
        const val EXTRA_VOLUME_STREAM_TYPE = "android.media.EXTRA_VOLUME_STREAM_TYPE"
    }
}

internal object VolumeZeroAutoPausePolicy {
    fun shouldPauseOnVolumeDrop(
        enabled: Boolean,
        isPlayingOrBuffering: Boolean,
        prevVolume: Int,
        prevMuted: Boolean,
        newVolume: Int,
        newMuted: Boolean
    ): Boolean {
        if (!enabled || !isPlayingOrBuffering) return false
        return (newVolume <= 0 && prevVolume > 0) || (newMuted && !prevMuted)
    }
}

fun TrackEntity.toMediaItem(overrideUri: Uri? = null): MediaItem {
    val extras = Bundle().apply {
        putLong("trackId", id)
        putLong("durationMs", durationMs)
        putString("codec", codec)
        putInt("bitrateKbps", bitrateKbps)
        putBoolean("isFavorite", isFavorite)
    }
    return MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(overrideUri ?: Uri.parse(contentUri))
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setAlbumArtist(albumArtist.ifBlank { artist })
                .setGenre(genre)
                .setTrackNumber(trackNumber.takeIf { it > 0 })
                .setDiscNumber(discNumber.takeIf { it > 0 })
                .setArtworkUri(artworkUri?.let { Uri.parse(it) })
                .setIsBrowsable(false)
                .setIsPlayable(true)
                .setExtras(extras)
                .build()
        )
        .build()
}
