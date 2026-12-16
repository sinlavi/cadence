package com.example.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.example.core.model.RepeatModeOption
import com.example.core.model.SortField
import com.example.data.db.QueueDao
import com.example.data.db.TrackDao
import com.example.data.db.TrackEntity
import com.example.data.db.isDemoTrack
import com.example.data.preferences.SettingsRepository
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class PlaybackUiState(
    val currentTrack: TrackEntity? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val playWhenReady: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val playbackSpeed: Float = 1.0f,
    val playbackPitch: Float = 1.0f,
    val currentMediaIndex: Int = 0,
    val queueSize: Int = 0,
    val abLoopStartMs: Long? = null,
    val abLoopEndMs: Long? = null
)

data class PlaybackProgressState(
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
)

class PlayerConnection(
    private val context: Context,
    private val trackDao: TrackDao,
    private val queueDao: QueueDao,
    private val settingsRepository: SettingsRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val queueDbMutex = Mutex()
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var pendingExternalUri: Pair<Uri, String>? = null
    private var progressJob: Job? = null
    private var lastManualSeekAtMs: Long = 0L
    private var cachedSuspiciousKey: Triple<Long, Long, Long>? = null
    private var cachedSuspiciousValue: Boolean = false
    @Volatile
    private var uiForegroundActive: Boolean = true
    private var pendingControllerAction: ((MediaController) -> Unit)? = null

    private fun isTrackDurationSuspicious(rawDur: Long, track: TrackEntity?): Boolean {
        if (rawDur <= 0L || track == null || track.fileSizeBytes <= 0L) return false
        val key = Triple(track.id, rawDur, track.fileSizeBytes)
        if (cachedSuspiciousKey == key) return cachedSuspiciousValue
        val res = com.example.data.scanner.LibraryScanner.isDurationSuspicious(
            rawDur, track.fileSizeBytes, track.format, track.bitrateKbps
        )
        cachedSuspiciousKey = key
        cachedSuspiciousValue = res
        return res
    }

    private val _uiState = MutableStateFlow(PlaybackUiState())
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    private val _progressState = MutableStateFlow(PlaybackProgressState())
    val progressState: StateFlow<PlaybackProgressState> = _progressState.asStateFlow()

    private val _demoModeNotice = MutableStateFlow<String?>(null)
    val demoModeNotice: StateFlow<String?> = _demoModeNotice.asStateFlow()

    private var demoQueueTracks: List<TrackEntity> = emptyList()

    fun dismissDemoModeNotice() {
        _demoModeNotice.value = null
    }

    fun clearDemoPlaybackStateIfActive() {
        if (demoQueueTracks.isEmpty() && _uiState.value.currentTrack?.isDemoTrack() != true) return
        demoQueueTracks = emptyList()
        _uiState.value = _uiState.value.copy(
            currentTrack = null,
            isPlaying = false,
            isBuffering = false,
            playWhenReady = false,
            currentMediaIndex = 0,
            queueSize = 0,
            abLoopStartMs = null,
            abLoopEndMs = null
        )
        _progressState.value = PlaybackProgressState()
    }

    fun setUiForegroundActive(active: Boolean) {
        if (uiForegroundActive == active) return
        uiForegroundActive = active
        if (!active) {
            progressJob?.cancel()
            progressJob = null
        } else {
            val mc = controller
            if (mc != null) {
                syncStateFromController(mc)
            } else {
                connect()
            }
        }
    }

    fun connect() {
        if (controller != null || controllerFuture != null) return
        val sessionToken = SessionToken(context, ComponentName(context, CadenceMediaService::class.java))
        val future = MediaController.Builder(context, sessionToken)
            .setListener(object : MediaController.Listener {
                override fun onDisconnected(controller: MediaController) {
                    if (this@PlayerConnection.controller === controller) {
                        this@PlayerConnection.controller = null
                    }
                    controllerFuture = null
                    progressJob?.cancel()
                    progressJob = null
                    if (uiForegroundActive) {
                        scope.launch {
                            delay(250L)
                            connect()
                        }
                    }
                }
            })
            .buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching {
                val mc = future.get()
                controllerFuture = null
                controller = mc
                attachListener(mc)
                syncStateFromController(mc)
                pendingExternalUri?.let { (uri, title) ->
                    pendingExternalUri = null
                    playExternalUri(uri, title)
                }
                pendingControllerAction?.let { action ->
                    pendingControllerAction = null
                    action(mc)
                }
            }.onFailure {
                controllerFuture = null
            }
        }, MoreExecutors.directExecutor())
    }

    private fun withConnectedController(action: (MediaController) -> Unit) {
        val mc = controller
        if (mc != null) {
            action(mc)
        } else {
            pendingControllerAction = action
            connect()
        }
    }

    private fun attachListener(mc: MediaController) {
        mc.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                syncStateFromController(mc)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                _uiState.value = _uiState.value.copy(abLoopStartMs = null, abLoopEndMs = null)
                syncStateFromController(mc)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                syncStateFromController(mc)
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                syncStateFromController(mc)
            }

            override fun onIsLoadingChanged(isLoading: Boolean) {
                syncStateFromController(mc)
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                syncStateFromController(mc)
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                syncStateFromController(mc)
            }

            override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
                syncStateFromController(mc)
            }
        })
    }

    private fun syncStateFromController(mc: MediaController) {
        val currentId = mc.currentMediaItem?.mediaId?.toLongOrNull()
        val repeat = when (mc.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
            else -> RepeatModeOption.OFF
        }
        val playing = mc.isPlaying
        val buffering = mc.playbackState == Player.STATE_BUFFERING && mc.playWhenReady && !playing
        val nextUiState = _uiState.value.copy(
            isPlaying = playing,
            isBuffering = buffering,
            playWhenReady = mc.playWhenReady,
            shuffleEnabled = mc.shuffleModeEnabled,
            repeatMode = repeat,
            playbackSpeed = mc.playbackParameters.speed,
            playbackPitch = mc.playbackParameters.pitch,
            currentMediaIndex = mc.currentMediaItemIndex,
            queueSize = mc.mediaItemCount
        )
        if (nextUiState != _uiState.value) {
            _uiState.value = nextUiState
        }
        val rawDur = mc.duration
        val curTrack = _uiState.value.currentTrack
        val dbDur = curTrack?.durationMs?.coerceAtLeast(0L) ?: 0L
        val rawSuspicious = isTrackDurationSuspicious(rawDur, curTrack)
        val resolvedDur = when {
            rawDur > 0L && rawDur != androidx.media3.common.C.TIME_UNSET && !rawSuspicious -> rawDur
            dbDur > 0L -> dbDur
            rawDur > 0L && rawDur != androidx.media3.common.C.TIME_UNSET -> rawDur
            else -> 0L
        }
        val recentlySeeked = (System.currentTimeMillis() - lastManualSeekAtMs) < 450L
        val nextProgress = PlaybackProgressState(
            positionMs = if (recentlySeeked) _progressState.value.positionMs else mc.currentPosition.coerceAtLeast(0L),
            durationMs = resolvedDur
        )
        if (nextProgress != _progressState.value) {
            _progressState.value = nextProgress
        }
        val currentUri = mc.currentMediaItem?.localConfiguration?.uri?.toString()
        if (currentId != null && currentId > 0L && currentId != curTrack?.id) {
            scope.launch(Dispatchers.IO) {
                val track = trackDao.getTrackById(currentId)
                _uiState.value = _uiState.value.copy(currentTrack = track)
            }
        } else if (currentId != null && currentId <= 0L) {
            val transient = currentUri?.let { transientTracksByUri[it] } ?: curTrack
            if (transient != null) {
                val updated = if (resolvedDur > 0L && transient.durationMs <= 0L) {
                    transient.copy(durationMs = resolvedDur)
                } else {
                    transient
                }
                _uiState.value = _uiState.value.copy(currentTrack = updated)
            }
        } else if (currentId == null) {
            _uiState.value = _uiState.value.copy(currentTrack = null)
        } else if (curTrack != null && resolvedDur > 0L && !rawSuspicious && kotlin.math.abs(curTrack.durationMs - resolvedDur) > 3000L) {
            _uiState.value = _uiState.value.copy(currentTrack = curTrack.copy(durationMs = resolvedDur))
        }
        if (playing && uiForegroundActive) {
            if (progressJob?.isActive != true) {
                startProgressLoop()
            }
        } else {
            progressJob?.cancel()
            progressJob = null
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (uiForegroundActive) {
                val mc = controller
                if (mc == null || !mc.isPlaying) {
                    progressJob = null
                    break
                }
                val recentlySeeked = (System.currentTimeMillis() - lastManualSeekAtMs) < 450L
                val pos = if (recentlySeeked) _progressState.value.positionMs else mc.currentPosition.coerceAtLeast(0L)
                val rawDur = mc.duration
                val curTrack = _uiState.value.currentTrack
                val dbDur = curTrack?.durationMs?.coerceAtLeast(0L) ?: 0L
                val rawSuspicious = isTrackDurationSuspicious(rawDur, curTrack)
                val dur = when {
                    rawDur > 0L && rawDur != androidx.media3.common.C.TIME_UNSET && !rawSuspicious -> rawDur
                    dbDur > 0L -> dbDur
                    rawDur > 0L && rawDur != androidx.media3.common.C.TIME_UNSET -> rawDur
                    else -> 0L
                }
                val cur = _progressState.value
                if (cur.positionMs != pos || cur.durationMs != dur) {
                    _progressState.value = PlaybackProgressState(pos, dur)
                }
                val a = _uiState.value.abLoopStartMs
                val b = _uiState.value.abLoopEndMs
                val hasAbLoop = a != null && b != null && b > a
                if (hasAbLoop && !recentlySeeked && pos >= b!!) {
                    lastManualSeekAtMs = System.currentTimeMillis()
                    mc.seekTo(a!!)
                }
                delay(if (hasAbLoop) 150L else 300L)
            }
        }
    }

    private var transientTracksByUri: Map<String, TrackEntity> = emptyMap()

    fun playTracks(
        tracks: List<TrackEntity>,
        startIndex: Int = 0,
        shuffle: Boolean = false,
        startPositionMs: Long? = null,
        repeatModeOverride: RepeatModeOption? = null
    ) {
        if (tracks.isEmpty()) return
        val idx = startIndex.coerceIn(0, tracks.lastIndex)
        if (tracks[idx].isDemoTrack()) {
            val orderedDemo = if (shuffle && tracks.size > 1) {
                val chosen = tracks[idx]
                listOf(chosen) + (tracks.take(idx) + tracks.drop(idx + 1)).shuffled()
            } else {
                tracks
            }
            val effectiveIdx = if (shuffle && tracks.size > 1) 0 else idx
            val target = orderedDemo[effectiveIdx]
            demoQueueTracks = orderedDemo
            controller?.let { mc ->
                mc.stop()
                mc.clearMediaItems()
            }
            _uiState.value = _uiState.value.copy(
                currentTrack = target,
                isPlaying = false,
                isBuffering = false,
                playWhenReady = false,
                shuffleEnabled = shuffle,
                currentMediaIndex = effectiveIdx,
                queueSize = orderedDemo.size,
                abLoopStartMs = null,
                abLoopEndMs = null
            )
            _progressState.value = PlaybackProgressState(positionMs = 0L, durationMs = target.durationMs.coerceAtLeast(0L))
            _demoModeNotice.value = "Demo mode: \"${target.title}\" is metadata-only (no local audio file)."
            val validIds = orderedDemo.map { it.id }.filter { it > 0L }
            scope.launch(Dispatchers.IO) {
                if (validIds.isNotEmpty()) {
                    queueDao.replaceQueue(validIds)
                }
                settingsRepository.updateSettings { it.copy(shuffleEnabled = shuffle) }
            }
            return
        }
        demoQueueTracks = emptyList()
        val effectiveStartPosMs = startPositionMs ?: if (tracks[idx].id <= 0L && tracks[idx].lastResumePosMs > 0L) {
            tracks[idx].lastResumePosMs
        } else {
            0L
        }
        withConnectedController { mc ->
            transientTracksByUri = tracks.filter { it.id <= 0L }.associateBy { it.contentUri }
            if (tracks[idx].id <= 0L) {
                _uiState.value = _uiState.value.copy(currentTrack = tracks[idx])
            }
            mc.shuffleModeEnabled = shuffle
            val effectiveRepeatOverride = repeatModeOverride ?: if (
                tracks.size == 1 && WhiteNoiseEngine.isWhiteNoiseTrack(tracks[idx])
            ) {
                RepeatModeOption.ONE
            } else {
                null
            }
            if (effectiveRepeatOverride != null) {
                mc.repeatMode = when (effectiveRepeatOverride) {
                    RepeatModeOption.OFF -> Player.REPEAT_MODE_OFF
                    RepeatModeOption.ALL -> Player.REPEAT_MODE_ALL
                    RepeatModeOption.ONE -> Player.REPEAT_MODE_ONE
                }
            }
            mc.setMediaItems(tracks.map { it.toMediaItem() }, idx, effectiveStartPosMs)
            mc.prepare()
            mc.play()
            val validIds = tracks.map { it.id }.filter { it > 0L }
            scope.launch(Dispatchers.IO) {
                if (validIds.isNotEmpty()) {
                    queueDao.replaceQueue(validIds)
                }
                settingsRepository.updateSettings { cur ->
                    cur.copy(
                        shuffleEnabled = shuffle,
                        repeatMode = effectiveRepeatOverride ?: cur.repeatMode
                    )
                }
            }
            syncStateFromController(mc)
        }
    }

    fun shuffleByAlbum(tracks: List<TrackEntity>) {
        if (tracks.isEmpty()) return
        val ordered = tracks
            .groupBy { it.album.lowercase() to it.albumArtist.ifBlank { it.artist }.lowercase() }
            .values
            .shuffled()
            .flatMap { albumTracks ->
                albumTracks.sortedWith(
                    compareBy<TrackEntity> { it.discNumber.coerceAtLeast(1) }
                        .thenBy { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
                        .thenBy { it.title.lowercase() }
                )
            }
        playTracks(ordered, 0, shuffle = false)
    }

    fun playExternalUri(uri: Uri, fallbackTitle: String = "External Audio") {
        val mc = controller
        if (mc == null) {
            pendingExternalUri = uri to fallbackTitle
            connect()
            return
        }
        scope.launch(Dispatchers.IO) {
            val matched = trackDao.getTrackByUri(uri.toString())
            if (matched != null) {
                scope.launch(Dispatchers.Main.immediate) {
                    playTracks(listOf(matched), 0)
                }
            } else {
                val transient = extractExternalTrackMetadata(uri, fallbackTitle)
                val item = MediaItem.Builder()
                    .setMediaId("-1")
                    .setUri(uri)
                    .setMediaMetadata(
                        androidx.media3.common.MediaMetadata.Builder()
                            .setTitle(transient.title)
                            .setArtist(transient.artist)
                            .setAlbumTitle(transient.album)
                            .setIsPlayable(true)
                            .build()
                    )
                    .build()
                scope.launch(Dispatchers.Main.immediate) {
                    _uiState.value = _uiState.value.copy(currentTrack = transient)
                    mc.setMediaItem(item)
                    mc.prepare()
                    mc.play()
                    syncStateFromController(mc)
                }
            }
        }
    }

    fun extractExternalTrackMetadata(uri: Uri, fallbackTitle: String = "External Audio"): TrackEntity {
        var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: fallbackTitle
        if (uri.scheme == "content") {
            runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            cursor.getString(idx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                        }
                    }
                }
            }
        }
        val cleanFallback = displayName.substringBeforeLast('.').ifBlank { fallbackTitle }
        val ext = displayName.substringAfterLast('.', "").uppercase()
        var title = cleanFallback
        var artist = "External Audio"
        var album = "File Explorer"
        var durationMs = 0L
        var bitrateKbps = 0
        var sampleRateHz = 0
        var hasEmbeddedArt = false
        val mmr = android.media.MediaMetadataRetriever()
        try {
            if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                mmr.setDataSource(uri.path)
            } else {
                mmr.setDataSource(context, uri)
            }
            mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }?.let { title = it.trim() }
            mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() }?.let { artist = it.trim() }
            mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.takeIf { it.isNotBlank() }?.let { album = it.trim() }
            durationMs = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
            bitrateKbps = ((mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_BITRATE)
                ?.toLongOrNull() ?: 0L) / 1000L).toInt()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                sampleRateHz = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
                    ?.toIntOrNull() ?: 0
            }
            hasEmbeddedArt = mmr.embeddedPicture != null
        } catch (_: Throwable) {
        } finally {
            runCatching { mmr.release() }
        }
        return TrackEntity(
            id = -1L,
            contentUri = uri.toString(),
            fileName = displayName,
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            format = ext,
            bitrateKbps = bitrateKbps,
            sampleRateHz = sampleRateHz,
            hasEmbeddedArtwork = hasEmbeddedArt
        )
    }

    fun playTrackFromQueueIndex(index: Int) {
        if (demoQueueTracks.isNotEmpty()) {
            if (index in demoQueueTracks.indices) {
                val target = demoQueueTracks[index]
                _uiState.value = _uiState.value.copy(
                    currentTrack = target,
                    isPlaying = false,
                    currentMediaIndex = index,
                    queueSize = demoQueueTracks.size
                )
                _progressState.value = PlaybackProgressState(0L, target.durationMs.coerceAtLeast(0L))
                _demoModeNotice.value = "Demo mode: \"${target.title}\" is metadata-only (no local audio file)."
            }
            return
        }
        val mc = controller ?: return
        if (index in 0 until mc.mediaItemCount) {
            mc.seekTo(index, 0L)
            mc.prepare()
            mc.play()
        }
    }

    fun togglePlayPause() {
        val current = _uiState.value.currentTrack
        if (demoQueueTracks.isNotEmpty() || current?.isDemoTrack() == true) {
            val title = current?.title ?: "This track"
            _demoModeNotice.value = "Demo mode: \"$title\" has no local audio file to play."
            return
        }
        withConnectedController { mc ->
            if (mc.isPlaying) {
                mc.pause()
            } else if (mc.playWhenReady && mc.playbackState == Player.STATE_BUFFERING) {
                mc.sendCustomCommand(
                    SessionCommand(CadenceMediaService.CMD_CANCEL_AI_BUFFERING, Bundle.EMPTY),
                    Bundle.EMPTY
                )
                mc.pause()
            } else {
                if (mc.playbackState == Player.STATE_IDLE) mc.prepare()
                mc.play()
            }
        }
    }

    fun cancelAiBufferingAndPause() {
        withConnectedController { mc ->
            mc.sendCustomCommand(
                SessionCommand(CadenceMediaService.CMD_CANCEL_AI_BUFFERING, Bundle.EMPTY),
                Bundle.EMPTY
            )
            if (mc.isPlaying || mc.playWhenReady) {
                mc.pause()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        if (demoQueueTracks.isNotEmpty() || _uiState.value.currentTrack?.isDemoTrack() == true) {
            val maxDur = _progressState.value.durationMs.takeIf { it > 0L } ?: Long.MAX_VALUE
            val clamped = positionMs.coerceIn(0L, maxDur)
            lastManualSeekAtMs = System.currentTimeMillis()
            _progressState.value = _progressState.value.copy(positionMs = clamped)
            return
        }
        withConnectedController { mc ->
            if (mc.playbackState == Player.STATE_IDLE && mc.mediaItemCount > 0) {
                mc.prepare()
            }
            val rawDur = mc.duration
            val curTrack = _uiState.value.currentTrack
            val rawSuspicious = isTrackDurationSuspicious(rawDur, curTrack)
            val maxDur = when {
                rawDur > 0L && rawDur != androidx.media3.common.C.TIME_UNSET && !rawSuspicious -> rawDur
                _progressState.value.durationMs > 0L -> _progressState.value.durationMs
                else -> Long.MAX_VALUE
            }
            val clamped = positionMs.coerceIn(0L, maxDur)
            lastManualSeekAtMs = System.currentTimeMillis()
            mc.seekTo(clamped)
            if (mc.playbackState == Player.STATE_ENDED) {
                mc.prepare()
            }
            mc.sendCustomCommand(
                SessionCommand(CadenceMediaService.CMD_NOTIFY_SEEK_TARGET, Bundle.EMPTY),
                Bundle().apply { putLong("positionMs", clamped) }
            )
            _progressState.value = _progressState.value.copy(positionMs = clamped)
        }
    }

    fun seekBy(deltaMs: Long) {
        if (WhiteNoiseEngine.isWhiteNoiseTrack(_uiState.value.currentTrack)) return
        val mc = controller ?: return
        val rawDur = mc.duration
        val maxDur = if (rawDur > 0L && rawDur != androidx.media3.common.C.TIME_UNSET) {
            rawDur
        } else {
            _progressState.value.durationMs.coerceAtLeast(0L)
        }
        val target = (mc.currentPosition + deltaMs).let {
            if (maxDur > 0L) it.coerceIn(0L, maxDur) else it.coerceAtLeast(0L)
        }
        seekTo(target)
    }

    fun auditionTrackRange(track: TrackEntity, startMs: Long, endMs: Long) {
        val mc = controller ?: return
        val safeStart = startMs.coerceAtLeast(0L)
        val safeEnd = endMs.coerceAtLeast(safeStart + 500L)
        if (_uiState.value.currentTrack?.contentUri != track.contentUri) {
            if (track.id <= 0L) {
                transientTracksByUri = transientTracksByUri + (track.contentUri to track)
                _uiState.value = _uiState.value.copy(currentTrack = track)
                mc.shuffleModeEnabled = false
                mc.setMediaItem(track.toMediaItem())
                mc.prepare()
                mc.play()
            } else {
                playTracks(listOf(track), 0, shuffle = false)
            }
        }
        lastManualSeekAtMs = System.currentTimeMillis()
        mc.seekTo(safeStart)
        if (!mc.isPlaying) {
            if (mc.playbackState == Player.STATE_IDLE) mc.prepare()
            mc.play()
        }
        _uiState.value = _uiState.value.copy(abLoopStartMs = safeStart, abLoopEndMs = safeEnd)
        _progressState.value = _progressState.value.copy(positionMs = safeStart)
    }

    fun setAbLoopRange(startMs: Long, endMs: Long) {
        if (WhiteNoiseEngine.isWhiteNoiseTrack(_uiState.value.currentTrack)) return
        val safeStart = startMs.coerceAtLeast(0L)
        val safeEnd = endMs.coerceAtLeast(safeStart + 500L)
        val mc = controller
        if (mc != null) {
            lastManualSeekAtMs = System.currentTimeMillis()
            mc.seekTo(safeStart)
            if (!mc.isPlaying) {
                if (mc.playbackState == Player.STATE_IDLE) mc.prepare()
                mc.play()
            }
        }
        _uiState.value = _uiState.value.copy(abLoopStartMs = safeStart, abLoopEndMs = safeEnd)
        _progressState.value = _progressState.value.copy(positionMs = safeStart)
    }

    fun updateAbLoopRange(startMs: Long, endMs: Long) {
        val cur = _uiState.value
        if (cur.abLoopStartMs == null && cur.abLoopEndMs == null) return
        val safeStart = startMs.coerceAtLeast(0L)
        val safeEnd = endMs.coerceAtLeast(safeStart + 500L)
        _uiState.value = cur.copy(abLoopStartMs = safeStart, abLoopEndMs = safeEnd)
    }

    fun next() {
        if (demoQueueTracks.isNotEmpty()) {
            val nextIdx = _uiState.value.currentMediaIndex + 1
            if (nextIdx in demoQueueTracks.indices) {
                playTrackFromQueueIndex(nextIdx)
            }
            return
        }
        withConnectedController { mc ->
            if (mc.hasNextMediaItem()) {
                mc.seekToNextMediaItem()
                mc.prepare()
                mc.play()
            }
        }
    }

    fun previous() {
        if (demoQueueTracks.isNotEmpty()) {
            val prevIdx = _uiState.value.currentMediaIndex - 1
            if (prevIdx in demoQueueTracks.indices) {
                playTrackFromQueueIndex(prevIdx)
            }
            return
        }
        withConnectedController { mc ->
            if (mc.currentPosition > 3500L) {
                mc.seekTo(0L)
            } else if (mc.hasPreviousMediaItem()) {
                mc.seekToPreviousMediaItem()
                mc.prepare()
                mc.play()
            } else {
                mc.seekTo(0L)
            }
        }
    }

    fun toggleShuffle() {
        if (WhiteNoiseEngine.isWhiteNoiseTrack(_uiState.value.currentTrack)) return
        val mc = controller ?: return
        val next = !mc.shuffleModeEnabled
        mc.shuffleModeEnabled = next
        scope.launch(Dispatchers.IO) { settingsRepository.updateSettings { it.copy(shuffleEnabled = next) } }
    }

    fun cycleRepeatMode() {
        if (WhiteNoiseEngine.isWhiteNoiseTrack(_uiState.value.currentTrack)) return
        val nextOption = when (_uiState.value.repeatMode) {
            RepeatModeOption.OFF -> RepeatModeOption.ALL
            RepeatModeOption.ALL -> RepeatModeOption.ONE
            RepeatModeOption.ONE -> RepeatModeOption.OFF
        }
        setRepeatMode(nextOption)
    }

    fun setRepeatMode(mode: RepeatModeOption) {
        if (WhiteNoiseEngine.isWhiteNoiseTrack(_uiState.value.currentTrack) && mode != RepeatModeOption.ONE) return
        val mc = controller ?: return
        mc.repeatMode = when (mode) {
            RepeatModeOption.OFF -> Player.REPEAT_MODE_OFF
            RepeatModeOption.ALL -> Player.REPEAT_MODE_ALL
            RepeatModeOption.ONE -> Player.REPEAT_MODE_ONE
        }
        _uiState.value = _uiState.value.copy(repeatMode = mode)
        scope.launch(Dispatchers.IO) { settingsRepository.updateSettings { it.copy(repeatMode = mode) } }
    }

    fun setPlaybackSpeedAndPitch(speed: Float, pitch: Float, persist: Boolean = true) {
        val s = speed.coerceIn(0.5f, 2.5f)
        val p = pitch.coerceIn(0.5f, 2.0f)
        val snapshot = settingsRepository.cachedSnapshot
        val effectivePitch = if (snapshot != null) {
            KaraokeAudioProcessor.effectivePlaybackPitch(p, snapshot)
        } else p
        controller?.playbackParameters = PlaybackParameters(s, effectivePitch)
        if (_uiState.value.playbackSpeed != s || _uiState.value.playbackPitch != p) {
            _uiState.value = _uiState.value.copy(playbackSpeed = s, playbackPitch = p)
        }
        if (persist) {
            scope.launch(Dispatchers.IO) { settingsRepository.updateSettings { it.copy(playbackSpeed = s, playbackPitch = p) } }
        }
    }

    fun setAbLoopPoint(isStart: Boolean) {
        if (WhiteNoiseEngine.isWhiteNoiseTrack(_uiState.value.currentTrack)) return
        val pos = _progressState.value.positionMs
        val cur = _uiState.value
        _uiState.value = if (isStart) {
            cur.copy(abLoopStartMs = pos, abLoopEndMs = cur.abLoopEndMs?.takeIf { it > pos })
        } else {
            val start = cur.abLoopStartMs ?: 0L
            if (pos > start) cur.copy(abLoopStartMs = start, abLoopEndMs = pos) else cur
        }
    }

    fun clearAbLoop() {
        _uiState.value = _uiState.value.copy(abLoopStartMs = null, abLoopEndMs = null)
    }

    fun nudgeAbLoop(isStart: Boolean, deltaMs: Long) {
        val cur = _uiState.value
        val dur = _progressState.value.durationMs.coerceAtLeast(1L)
        if (isStart) {
            val start = cur.abLoopStartMs ?: return
            val maxStart = (cur.abLoopEndMs ?: dur) - 500L
            val next = (start + deltaMs).coerceIn(0L, maxStart.coerceAtLeast(0L))
            _uiState.value = cur.copy(abLoopStartMs = next)
        } else {
            val end = cur.abLoopEndMs ?: return
            val minEnd = (cur.abLoopStartMs ?: 0L) + 500L
            val next = (end + deltaMs).coerceIn(minEnd, dur)
            _uiState.value = cur.copy(abLoopEndMs = next)
        }
    }

    fun applyPerTrackSpeed(trackId: Long, speed: Float?) {
        val mc = controller ?: return
        val normalized = speed?.coerceIn(0.5f, 2.5f)
        scope.launch(Dispatchers.IO) {
            trackDao.updatePerTrackSpeed(trackId, normalized)
            val refreshed = trackDao.getTrackById(trackId)
            val s = settingsRepository.currentSettings()
            val effectiveSpeed = normalized ?: s.playbackSpeed
            val pitch = KaraokeAudioProcessor.effectivePlaybackPitch(s.playbackPitch, s)
            scope.launch(Dispatchers.Main.immediate) {
                if (_uiState.value.currentTrack?.id == trackId) {
                    _uiState.value = _uiState.value.copy(currentTrack = refreshed)
                    mc.playbackParameters = PlaybackParameters(effectiveSpeed, pitch)
                }
            }
        }
    }

    fun addPlayNext(tracks: List<TrackEntity>) {
        if (tracks.isEmpty()) return
        val mc = controller ?: return
        scope.launch(Dispatchers.IO) {
            val settings = settingsRepository.currentSettings()
            queueDbMutex.withLock {
                val existingIds = queueDao.getQueueTrackIdsOnce().toMutableList()
                val existingSet = existingIds.toHashSet()
                val filtered = if (settings.preventQueueDuplicates) {
                    tracks.filter { it.id !in existingSet }
                } else tracks
                if (filtered.isEmpty()) return@withLock
                val mediaItems = filtered.map { it.toMediaItem() }
                var appliedEmptyQueue = false
                withContext(Dispatchers.Main.immediate) {
                    if (mc.mediaItemCount == 0) {
                        appliedEmptyQueue = true
                        playTracks(filtered, 0)
                    } else {
                        val insertAt = (mc.currentMediaItemIndex + 1).coerceAtMost(mc.mediaItemCount)
                        mc.addMediaItems(insertAt, mediaItems)
                        existingIds.addAll(insertAt.coerceAtMost(existingIds.size), filtered.map { it.id })
                        syncStateFromController(mc)
                    }
                }
                if (!appliedEmptyQueue) {
                    queueDao.replaceQueue(existingIds)
                }
            }
        }
    }

    fun addToEnd(tracks: List<TrackEntity>) {
        if (tracks.isEmpty()) return
        val mc = controller ?: return
        scope.launch(Dispatchers.IO) {
            val settings = settingsRepository.currentSettings()
            queueDbMutex.withLock {
                val existingIds = queueDao.getQueueTrackIdsOnce().toMutableList()
                val existingSet = existingIds.toHashSet()
                val filtered = if (settings.preventQueueDuplicates) {
                    tracks.filter { it.id !in existingSet }
                } else tracks
                if (filtered.isEmpty()) return@withLock
                val mediaItems = filtered.map { it.toMediaItem() }
                var appliedEmptyQueue = false
                withContext(Dispatchers.Main.immediate) {
                    if (mc.mediaItemCount == 0) {
                        appliedEmptyQueue = true
                        playTracks(filtered, 0)
                    } else {
                        mc.addMediaItems(mediaItems)
                        existingIds.addAll(filtered.map { it.id })
                        syncStateFromController(mc)
                    }
                }
                if (!appliedEmptyQueue) {
                    queueDao.replaceQueue(existingIds)
                }
            }
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        if (demoQueueTracks.isNotEmpty()) {
            if (fromIndex == toIndex || fromIndex !in demoQueueTracks.indices || toIndex !in demoQueueTracks.indices) return
            val mutable = demoQueueTracks.toMutableList()
            val moved = mutable.removeAt(fromIndex)
            mutable.add(toIndex, moved)
            demoQueueTracks = mutable
            val curIdx = _uiState.value.currentMediaIndex
            val nextIdx = when {
                curIdx == fromIndex -> toIndex
                fromIndex < toIndex && curIdx in (fromIndex + 1)..toIndex -> curIdx - 1
                fromIndex > toIndex && curIdx in toIndex until fromIndex -> curIdx + 1
                else -> curIdx
            }.coerceIn(0, mutable.lastIndex)
            _uiState.value = _uiState.value.copy(
                currentMediaIndex = nextIdx,
                currentTrack = mutable.getOrNull(nextIdx),
                queueSize = mutable.size
            )
            val validIds = mutable.map { it.id }.filter { it > 0L }
            scope.launch(Dispatchers.IO) {
                queueDbMutex.withLock {
                    if (validIds.isNotEmpty()) {
                        queueDao.replaceQueue(validIds)
                    }
                }
            }
            return
        }
        val mc = controller
        if (mc == null) {
            scope.launch(Dispatchers.IO) {
                queueDbMutex.withLock {
                    val ids = queueDao.getQueueTrackIdsOnce().toMutableList()
                    if (fromIndex == toIndex || fromIndex !in ids.indices || toIndex !in ids.indices) {
                        return@withLock
                    }
                    val moved = ids.removeAt(fromIndex)
                    ids.add(toIndex, moved)
                    queueDao.replaceQueue(ids)
                    val curIdx = _uiState.value.currentMediaIndex
                    val nextIdx = when {
                        curIdx == fromIndex -> toIndex
                        fromIndex < toIndex && curIdx in (fromIndex + 1)..toIndex -> curIdx - 1
                        fromIndex > toIndex && curIdx in toIndex until fromIndex -> curIdx + 1
                        else -> curIdx
                    }.coerceIn(0, ids.lastIndex)
                    _uiState.value = _uiState.value.copy(
                        currentMediaIndex = nextIdx,
                        queueSize = ids.size
                    )
                }
            }
            return
        }
        if (fromIndex == toIndex || fromIndex !in 0 until mc.mediaItemCount || toIndex !in 0 until mc.mediaItemCount) return
        mc.moveMediaItem(fromIndex, toIndex)
        val updatedIds = (0 until mc.mediaItemCount).mapNotNull { i ->
            mc.getMediaItemAt(i).mediaId.toLongOrNull()
        }
        syncStateFromController(mc)
        scope.launch(Dispatchers.IO) {
            queueDbMutex.withLock {
                if (updatedIds.isNotEmpty()) {
                    queueDao.replaceQueue(updatedIds)
                }
            }
        }
    }

    fun removeQueueItem(index: Int): Boolean {
        val mc = controller ?: return false
        if (index !in 0 until mc.mediaItemCount) return false
        mc.removeMediaItem(index)
        scope.launch(Dispatchers.IO) {
            val ids = queueDao.getQueueTrackIdsOnce().toMutableList()
            if (index in ids.indices) {
                ids.removeAt(index)
                queueDao.replaceQueue(ids)
            }
        }
        syncStateFromController(mc)
        return true
    }

    fun removeTracksByIds(trackIds: Set<Long>) {
        if (trackIds.isEmpty()) return
        val mc = controller
        if (mc != null && mc.mediaItemCount > 0) {
            for (idx in (mc.mediaItemCount - 1) downTo 0) {
                val itemId = mc.getMediaItemAt(idx).mediaId.toLongOrNull()
                if (itemId != null && itemId in trackIds) {
                    mc.removeMediaItem(idx)
                }
            }
            if (mc.mediaItemCount == 0) {
                mc.stop()
            }
            syncStateFromController(mc)
        }
        scope.launch(Dispatchers.IO) {
            queueDbMutex.withLock {
                val ids = queueDao.getQueueTrackIdsOnce()
                val filtered = ids.filterNot { it in trackIds }
                if (filtered.size != ids.size) {
                    if (filtered.isEmpty()) {
                        queueDao.clearQueue()
                    } else {
                        queueDao.replaceQueue(filtered)
                    }
                }
            }
        }
    }

    fun clearQueue(): Boolean {
        val hadDemo = demoQueueTracks.isNotEmpty() || _uiState.value.currentTrack?.isDemoTrack() == true
        clearDemoPlaybackStateIfActive()
        val mc = controller
        if (mc != null) {
            mc.stop()
            mc.clearMediaItems()
            syncStateFromController(mc)
        }
        scope.launch(Dispatchers.IO) {
            queueDao.clearQueue()
        }
        return hadDemo || mc != null
    }

    fun clearUpNext(): Boolean {
        val mc = controller ?: return false
        val curIdx = mc.currentMediaItemIndex
        val count = mc.mediaItemCount
        if (curIdx < 0 || curIdx >= count - 1) return false
        mc.removeMediaItems(curIdx + 1, count)
        scope.launch(Dispatchers.IO) {
            val ids = queueDao.getQueueTrackIdsOnce()
            if (curIdx + 1 < ids.size) {
                queueDao.replaceQueue(ids.take(curIdx + 1))
            }
        }
        syncStateFromController(mc)
        return true
    }

    fun shuffleUpcoming() {
        val mc = controller ?: return
        val curIdx = mc.currentMediaItemIndex
        if (mc.mediaItemCount <= curIdx + 2) return
        scope.launch(Dispatchers.IO) {
            queueDbMutex.withLock {
                val ids = queueDao.getQueueTrackIdsOnce()
                if (ids.size <= curIdx + 2) return@withLock
                val tracksMap = trackDao.getTracksByIds(ids).associateBy { it.id }
                val currentItemId = ids.getOrNull(curIdx)
                val before = ids.take(curIdx + 1)
                val upcomingShuffled = ids.drop(curIdx + 1).shuffled()
                val nextIds = before + upcomingShuffled
                val mediaItems = nextIds.mapNotNull { tracksMap[it]?.toMediaItem() }
                if (mediaItems.isEmpty()) return@withLock
                val newIdx = if (currentItemId != null) nextIds.indexOf(currentItemId).coerceAtLeast(0) else 0
                withContext(Dispatchers.Main.immediate) {
                    val currentPos = mc.currentPosition.coerceAtLeast(0L)
                    val wasPlaying = mc.isPlaying
                    mc.setMediaItems(mediaItems, newIdx, currentPos)
                    mc.prepare()
                    if (wasPlaying) mc.play()
                    syncStateFromController(mc)
                }
                queueDao.replaceQueue(nextIds)
            }
        }
    }

    fun applyMagicDjFlow(): Boolean {
        val mc = controller ?: return false
        val curIdx = mc.currentMediaItemIndex
        if (mc.mediaItemCount <= curIdx + 2) return false
        scope.launch(Dispatchers.IO) {
            queueDbMutex.withLock {
                val ids = queueDao.getQueueTrackIdsOnce()
                if (ids.size <= curIdx + 2) return@withLock
                val tracksMap = trackDao.getTracksByIds(ids).associateBy { it.id }
                val orderedTracks = ids.mapNotNull { tracksMap[it] }
                if (orderedTracks.size <= curIdx + 2) return@withLock
                val organized = QueueFlowOrganizer.organizeMagicDjFlow(orderedTracks, curIdx)
                val nextIds = organized.map { it.id }
                if (nextIds == ids) return@withLock
                val currentItemId = ids.getOrNull(curIdx)
                val mediaItems = organized.map { it.toMediaItem() }
                val newIdx = if (currentItemId != null) nextIds.indexOf(currentItemId).coerceAtLeast(0) else 0
                withContext(Dispatchers.Main.immediate) {
                    val currentPos = mc.currentPosition.coerceAtLeast(0L)
                    val wasPlaying = mc.isPlaying
                    mc.setMediaItems(mediaItems, newIdx, currentPos)
                    mc.prepare()
                    if (wasPlaying) mc.play()
                    syncStateFromController(mc)
                }
                queueDao.replaceQueue(nextIds)
            }
        }
        return true
    }

    fun reverseQueue() {
        val mc = controller ?: return
        if (mc.mediaItemCount < 2) return
        scope.launch(Dispatchers.IO) {
            queueDbMutex.withLock {
                val ids = queueDao.getQueueTrackIdsOnce()
                if (ids.size < 2) return@withLock
                val tracksMap = trackDao.getTracksByIds(ids).associateBy { it.id }
                val reversed = ids.reversed()
                val items = reversed.mapNotNull { tracksMap[it]?.toMediaItem() }
                if (items.isEmpty()) return@withLock
                withContext(Dispatchers.Main.immediate) {
                    val curIdx = mc.currentMediaItemIndex
                    val currentItemId = ids.getOrNull(curIdx)
                    val newIdx = if (currentItemId != null) reversed.indexOf(currentItemId).coerceAtLeast(0) else 0
                    val pos = mc.currentPosition.coerceAtLeast(0L)
                    val wasPlaying = mc.isPlaying
                    mc.setMediaItems(items, newIdx, pos)
                    mc.prepare()
                    if (wasPlaying) mc.play()
                    syncStateFromController(mc)
                }
                queueDao.replaceQueue(reversed)
            }
        }
    }

    fun deduplicateQueue(): Int {
        val mc = controller ?: return 0
        val currentIdx = mc.currentMediaItemIndex
        val seen = linkedSetOf<Long>()
        val removeIndices = mutableListOf<Int>()
        for (i in 0 until mc.mediaItemCount) {
            val id = mc.getMediaItemAt(i).mediaId.toLongOrNull() ?: continue
            if (!seen.add(id) && i != currentIdx) {
                removeIndices.add(i)
            }
        }
        if (removeIndices.isEmpty()) return 0
        removeIndices.asReversed().forEach { idx -> mc.removeMediaItem(idx) }
        scope.launch(Dispatchers.IO) {
            val remaining = (0 until mc.mediaItemCount).mapNotNull {
                mc.getMediaItemAt(it).mediaId.toLongOrNull()
            }
            queueDao.replaceQueue(remaining)
        }
        syncStateFromController(mc)
        return removeIndices.size
    }

    fun sortQueue(field: SortField, ascending: Boolean = true) {
        val mc = controller ?: return
        if (mc.mediaItemCount < 2) return
        scope.launch(Dispatchers.IO) {
            queueDbMutex.withLock {
                val ids = queueDao.getQueueTrackIdsOnce()
                if (ids.size < 2) return@withLock
                val tracksMap = trackDao.getTracksByIds(ids).associateBy { it.id }
                val ordered = ids.mapNotNull { tracksMap[it] }
                val sorted = when (field) {
                    SortField.TITLE -> ordered.sortedBy { it.title.lowercase() }
                    SortField.ARTIST -> ordered.sortedBy { it.artist.lowercase() }
                    SortField.ALBUM -> ordered.sortedBy { it.album.lowercase() }
                    SortField.DURATION -> ordered.sortedBy { it.durationMs }
                    SortField.DATE_ADDED -> ordered.sortedBy { it.dateAddedSec }
                    else -> ordered.sortedBy { it.title.lowercase() }
                }.let { if (ascending) it else it.reversed() }
                val sortedIds = sorted.map { it.id }
                val mediaItems = sorted.map { it.toMediaItem() }
                withContext(Dispatchers.Main.immediate) {
                    val currentItemId = ids.getOrNull(mc.currentMediaItemIndex)
                    val newIdx = if (currentItemId != null) sortedIds.indexOf(currentItemId).coerceAtLeast(0) else 0
                    val pos = mc.currentPosition.coerceAtLeast(0L)
                    val wasPlaying = mc.isPlaying
                    mc.setMediaItems(mediaItems, newIdx, pos)
                    mc.prepare()
                    if (wasPlaying) mc.play()
                    syncStateFromController(mc)
                }
                queueDao.replaceQueue(sortedIds)
            }
        }
    }

    fun notifyServiceSettingsChanged() {
        controller?.sendCustomCommand(SessionCommand(CadenceMediaService.CMD_REFRESH_SETTINGS, Bundle.EMPTY), Bundle.EMPTY)
    }

    fun applyKaraokeAiStem(trackId: Long, stemPath: String?) {
        val args = Bundle().apply {
            putLong("trackId", trackId)
            putString("stemPath", stemPath.orEmpty())
        }
        controller?.sendCustomCommand(SessionCommand(CadenceMediaService.CMD_APPLY_AI_STEM, Bundle.EMPTY), args)
    }

    fun updateTransientFavorite(trackId: Long, isFavorite: Boolean) {
        if (trackId > 0L) return
        transientTracksByUri = transientTracksByUri.mapValues { (_, tr) ->
            if (tr.id == trackId) tr.copy(isFavorite = isFavorite) else tr
        }
        val cur = _uiState.value.currentTrack
        if (cur != null && cur.id == trackId) {
            _uiState.value = _uiState.value.copy(currentTrack = cur.copy(isFavorite = isFavorite))
        }
    }

    fun refreshCurrentTrackFromDb(syncMediaMetadata: Boolean = false) {
        val id = _uiState.value.currentTrack?.id ?: return
        scope.launch(Dispatchers.IO) {
            val refreshed = trackDao.getTrackById(id)
            _uiState.value = _uiState.value.copy(currentTrack = refreshed)
            if (syncMediaMetadata) {
                scope.launch(Dispatchers.Main.immediate) {
                    controller?.sendCustomCommand(
                        SessionCommand(CadenceMediaService.CMD_SYNC_CURRENT_METADATA, Bundle.EMPTY),
                        Bundle.EMPTY
                    )
                }
            }
        }
    }
}
