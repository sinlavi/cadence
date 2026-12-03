package com.example.player

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import com.example.core.model.KaraokeAiModels
import com.example.data.db.TrackDao
import com.example.data.db.TrackEntity
import com.example.data.preferences.SettingsRepository
import com.example.data.tagger.TagEditorEngine
import com.example.ui.theme.AdaptivePerformanceMonitor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.Collections
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.coroutineContext
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

sealed interface NeuralSeparationState {
    data object Idle : NeuralSeparationState
    data class Processing(
        val trackId: Long,
        val trackTitle: String,
        val modelId: String,
        val stage: String,
        val progress: Float,
        val readyChunks: Int = 0,
        val totalChunks: Int = 0,
        val isPlayableRealtime: Boolean = true
    ) : NeuralSeparationState
    data class Ready(
        val trackId: Long,
        val modelId: String,
        val reductionBucket: Int,
        val stemFile: File
    ) : NeuralSeparationState
    data class Error(
        val trackId: Long,
        val message: String
    ) : NeuralSeparationState
}

data class VocalStemPlaybackStatus(
    val trackId: Long = -1L,
    val isBufferingForSegment: Boolean = false,
    val isUsingSpectralFallback: Boolean = false,
    val isModelMissing: Boolean = false,
    val bufferingPositionMs: Long = 0L,
    val statusMessage: String = ""
)

data class InstrumentalExportEvent(
    val trackId: Long,
    val trackTitle: String,
    val fileName: String,
    val success: Boolean,
    val message: String,
    val displayLocation: String = "",
    val savedContentUri: String = ""
)

@Serializable
private data class PartialStemState(
    val trackId: Long,
    val modelId: String,
    val contentUri: String,
    val durationMs: Long,
    val sampleRate: Int,
    val chunkStepFrames: Int,
    val nFft: Int,
    val dimF: Int,
    val dimT: Int,
    val overlapMargin: Int,
    val decodedFrames: Long,
    val totalFrames: Long,
    val decodeCompleted: Boolean,
    val readyChunks: List<Int>,
    val updatedAtMs: Long
)

/**
 * Real-time streaming AI vocal separation engine using ONNX Runtime + UVR MDX-Net models.
 *
 * Key architecture:
 * - Concurrent decoder <-> playhead-prioritized ONNX chunk pipeline: chunk 0 begins inference
 *   within ~50 ms without waiting for full-song decode, and seeking immediately prioritizes
 *   the playhead's chunk so users can listen and seek in real time during separation.
 * - Resumable disk-backed partial stem cache: already-separated chunks are preserved across
 *   cancellations/pauses/track switches so separation resumes from where it left off.
 * - Auto-exports finished instrumentals with original tags + cover art + " (Instrumental)"
 *   into Cadence's Music/Cadence directory when requested by file-extraction workflows.
 */
class NeuralVocalSeparator(
    private val context: Context,
    private val modelManager: KaraokeModelManager,
    private val settingsRepository: SettingsRepository? = null,
    private val trackDao: TrackDao? = null,
    private val tagEditorEngine: TagEditorEngine? = null
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val stateJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _state = MutableStateFlow<NeuralSeparationState>(NeuralSeparationState.Idle)
    val state: StateFlow<NeuralSeparationState> = _state.asStateFlow()

    private val _activeLiveSession = MutableStateFlow<LiveNeuralStemSession?>(null)
    val activeLiveSession: StateFlow<LiveNeuralStemSession?> = _activeLiveSession.asStateFlow()

    private val _playbackStatus = MutableStateFlow(VocalStemPlaybackStatus())
    val playbackStatus: StateFlow<VocalStemPlaybackStatus> = _playbackStatus.asStateFlow()

    private val _exportEvents = MutableSharedFlow<InstrumentalExportEvent>(
        replay = 0,
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val exportEvents: SharedFlow<InstrumentalExportEvent> = _exportEvents.asSharedFlow()

    private val sessionLock = Any()
    private val jobLock = Any()
    private val ortMutex = Mutex()
    private var cachedOrtKey: String? = null
    private var cachedOrtSession: OrtSession? = null

    private val sessionIdGen = AtomicLong(1L)

    @Volatile
    private var activeJob: Job? = null

    @Volatile
    private var cacheDecodeJob: Job? = null

    @Volatile
    private var activeRequestKey: Pair<Long, String>? = null

    @Volatile
    private var activeToken: Long = 0L

    @Volatile
    private var pendingSeekTarget: Pair<Long, Long>? = null

    fun hasPartialCache(trackId: Long, modelId: String): Boolean {
        if (trackId <= 0L) return false
        val dir = modelManager.partialStemDir(trackId, modelId)
        val meta = File(dir, PARTIAL_STATE_FILE)
        val inst = File(dir, PARTIAL_INST_FILE)
        return meta.exists() && inst.exists() && inst.length() > 0L
    }

    fun updatePlaybackStatus(status: VocalStemPlaybackStatus) {
        if (_playbackStatus.value != status) {
            _playbackStatus.value = status
        }
    }

    fun clearPlaybackStatus() {
        updatePlaybackStatus(VocalStemPlaybackStatus())
    }

    fun notifySeekPosition(trackId: Long, positionMs: Long) {
        if (trackId <= 0L) return
        val clampedMs = positionMs.coerceAtLeast(0L)
        pendingSeekTarget = trackId to clampedMs
        val session = _activeLiveSession.value
        if (session != null && !session.isClosed() && !session.isFailed && session.trackId == trackId) {
            val targetFrame = (clampedMs * session.sampleRate.toLong()) / 1000L
            session.updatePreferredPlayhead(targetFrame)
        }
    }

    fun getLiveSessionForTrack(trackId: Long, modelId: String): LiveNeuralStemSession? {
        val s = _activeLiveSession.value ?: return null
        if (s.isClosed() || s.isFailed) return null
        return if (s.trackId == trackId && s.modelId == modelId) s else null
    }

    private fun publishLiveSession(next: LiveNeuralStemSession?) {
        val prev: LiveNeuralStemSession?
        synchronized(sessionLock) {
            prev = _activeLiveSession.value
            if (prev === next) return
            next?.retain()
            _activeLiveSession.value = next
        }
        prev?.release()
    }

    fun releaseActiveLiveSessionIfDifferent(trackId: Long, modelId: String? = null) {
        val prev: LiveNeuralStemSession?
        synchronized(sessionLock) {
            val cur = _activeLiveSession.value ?: return
            val matches = cur.trackId == trackId && (modelId == null || cur.modelId == modelId)
            if (matches) return
            prev = cur
            _activeLiveSession.value = null
        }
        prev?.release()
    }

    fun closeCurrentLiveSession() {
        val prev: LiveNeuralStemSession?
        synchronized(sessionLock) {
            prev = _activeLiveSession.value
            _activeLiveSession.value = null
        }
        prev?.release()
    }

    fun startSeparation(
        trackId: Long,
        trackTitle: String,
        contentUri: Uri,
        modelId: String,
        @Suppress("UNUSED_PARAMETER") vocalReduction: Float,
        estimatedDurationMs: Long = 0L,
        autoExportToAppDirectory: Boolean = false,
        sourceTrack: TrackEntity? = null,
        onReady: (File) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        if (!com.example.ui.theme.isVocalRemoverSupportedDevice(context)) {
            val msg = "Vocal Remover is disabled on low-end devices."
            _state.value = NeuralSeparationState.Error(trackId, msg)
            onError(msg)
            return
        }
        val requestKey = trackId to modelId
        synchronized(jobLock) {
            if (activeRequestKey == requestKey && activeJob?.isActive == true) {
                return
            }
            val existingSession = getLiveSessionForTrack(trackId, modelId)
            val cachedFile = modelManager.findCachedStemFile(trackId, modelId, KaraokeModelManager.PURE_STEM_BUCKET)
            if (existingSession != null && existingSession.isFullySeparated && cachedFile != null) {
                if (autoExportToAppDirectory) {
                    scope.launch(Dispatchers.IO) {
                        val tr = sourceTrack ?: trackDao?.getTrackById(trackId)
                        if (tr != null) {
                            emitExportToAppDirectory(tr, cachedFile, trackId)
                        }
                    }
                }
                _state.value = NeuralSeparationState.Ready(
                    trackId = trackId,
                    modelId = modelId,
                    reductionBucket = KaraokeModelManager.PURE_STEM_BUCKET,
                    stemFile = cachedFile
                )
                onReady(cachedFile)
                return
            }

            activeJob?.cancel()
            cacheDecodeJob?.cancel()
            activeRequestKey = requestKey
            val myToken = sessionIdGen.getAndIncrement()
            activeToken = myToken

            activeJob = scope.launch(Dispatchers.IO) {
                var liveSession: LiveNeuralStemSession? = null
                var completedCleanly = false
                var partialDirRef: File? = null
                var partialMetaSaveFn: ((LiveNeuralStemSession) -> Unit)? = null
                try {
                    val cached = modelManager.findCachedStemFile(trackId, modelId, KaraokeModelManager.PURE_STEM_BUCKET)
                    if (cached != null) {
                        val opened = openCachedStemSession(trackId, modelId, cached)
                        if (opened != null) {
                            completedCleanly = true
                            if (autoExportToAppDirectory) {
                                val tr = sourceTrack ?: trackDao?.getTrackById(trackId)
                                if (tr != null) {
                                    emitExportToAppDirectory(tr, cached, trackId)
                                }
                            }
                            _state.value = NeuralSeparationState.Ready(
                                trackId = trackId,
                                modelId = modelId,
                                reductionBucket = KaraokeModelManager.PURE_STEM_BUCKET,
                                stemFile = cached
                            )
                            withContext(Dispatchers.Main) { onReady(cached) }
                            return@launch
                        } else {
                            // Corrupted or truncated cached file: clean it up and fall back to fresh AI separation
                            runCatching { cached.delete() }
                        }
                    }

                    val modelFile = modelManager.getDownloadedModelFile(modelId)
                    if (modelFile == null) {
                        val msg = "Selected AI model is not downloaded yet."
                        _state.value = NeuralSeparationState.Error(trackId, msg)
                        withContext(Dispatchers.Main) { onError(msg) }
                        return@launch
                    }

                    val spec = KaraokeAiModels.byId(modelId)
                    val baseConfig = modelManager.getResolvedConfig(spec)
                    val isLite = AdaptivePerformanceMonitor.shouldCapLowModePerformance(context)
                    val cpuCount = Runtime.getRuntime().availableProcessors().coerceAtLeast(2)
                    val threads = if (isLite) minOf(4, cpuCount) else minOf(6, cpuCount)

                    _state.value = NeuralSeparationState.Processing(
                        trackId = trackId,
                        trackTitle = trackTitle,
                        modelId = modelId,
                        stage = "Preparing AI vocal engine…",
                        progress = 0.02f,
                        readyChunks = 0,
                        totalChunks = 0,
                        isPlayableRealtime = true
                    )

                    val partialDir = modelManager.partialStemDir(trackId, modelId).apply { mkdirs() }
                    partialDirRef = partialDir
                    val mixPcmFile = File(partialDir, PARTIAL_MIX_FILE)
                    val instPcmFile = File(partialDir, PARTIAL_INST_FILE)
                    val stateFile = File(partialDir, PARTIAL_STATE_FILE)

                    ortMutex.withLock {
                        val session = getOrCreateOrtSession(modelId, modelFile, threads)
                        coroutineContext.ensureActive()

                        val inputName = session.inputNames.firstOrNull()
                            ?: error("ONNX model exposes no input tensor")
                        val inputTensorInfo = session.inputInfo[inputName]?.info as? TensorInfo
                        val tensorShape = inputTensorInfo?.shape
                        val resolvedDimF = tensorShape?.getOrNull(2)?.toInt()?.takeIf { it in 512..8192 }
                            ?: baseConfig.dimF
                        val resolvedDimT = tensorShape?.getOrNull(3)?.toInt()?.takeIf { it in 64..1024 }
                            ?: baseConfig.dimT
                        val effectiveNFft = maxOf(baseConfig.nFft, (resolvedDimF - 1) * 2)

                        val stft = MdxNetStft(
                            nFft = effectiveNFft,
                            hopLength = baseConfig.hopLength,
                            dimF = resolvedDimF,
                            dimT = resolvedDimT
                        )

                        val hop = stft.hopLength
                        val rawChunkSamples = (resolvedDimT - 1) * hop
                        val overlapMargin = minOf(hop * 4, rawChunkSamples / 8)
                        val stepSamples = (rawChunkSamples - 2 * overlapMargin).coerceAtLeast(hop * 32)
                        val defaultEstFrames = ((estimatedDurationMs.coerceAtLeast(180_000L) * TARGET_SAMPLE_RATE) / 1000L)

                        val savedPartial = readPartialStateIfCompatible(
                            stateFile = stateFile,
                            mixPcmFile = mixPcmFile,
                            instPcmFile = instPcmFile,
                            trackId = trackId,
                            modelId = modelId,
                            sampleRate = TARGET_SAMPLE_RATE,
                            stepSamples = stepSamples,
                            nFft = effectiveNFft,
                            dimF = resolvedDimF,
                            dimT = resolvedDimT
                        )

                        val resumedDecodedFrames: Long
                        val resumedDecodeCompleted: Boolean
                        val resumedReadyChunks: List<Int>
                        val estimatedFrames: Long

                        if (savedPartial != null) {
                            val mixFramesOnDisk = mixPcmFile.length() / 4L
                            val safeDecoded = minOf(savedPartial.decodedFrames, mixFramesOnDisk).coerceAtLeast(0L)
                            resumedDecodedFrames = safeDecoded
                            resumedDecodeCompleted = savedPartial.decodeCompleted &&
                                savedPartial.totalFrames > 0L &&
                                mixFramesOnDisk >= savedPartial.totalFrames
                            val instFramesOnDisk = instPcmFile.length() / 4L
                            resumedReadyChunks = savedPartial.readyChunks.filter { c ->
                                if (c < 0) return@filter false
                                val cStart = c.toLong() * stepSamples.toLong()
                                if (cStart >= safeDecoded) return@filter false
                                val minWrittenEnd = minOf(cStart + stepSamples.toLong(), safeDecoded)
                                instFramesOnDisk >= minWrittenEnd
                            }.distinct()
                            estimatedFrames = maxOf(defaultEstFrames, savedPartial.totalFrames, safeDecoded)
                        } else {
                            mixPcmFile.createNewFile()
                            instPcmFile.createNewFile()
                            // Ensure stale mismatched partial files start clean
                            RandomAccessFileCompatTruncate(mixPcmFile)
                            RandomAccessFileCompatTruncate(instPcmFile)
                            runCatching { stateFile.delete() }
                            resumedDecodedFrames = 0L
                            resumedDecodeCompleted = false
                            resumedReadyChunks = emptyList()
                            estimatedFrames = defaultEstFrames
                        }

                        modelManager.cleanupStaleTempFiles()

                        val saveFn: (LiveNeuralStemSession) -> Unit = { sess ->
                            savePartialStateAtomic(
                                stateFile = stateFile,
                                state = PartialStemState(
                                    trackId = trackId,
                                    modelId = modelId,
                                    contentUri = contentUri.toString(),
                                    durationMs = estimatedDurationMs,
                                    sampleRate = TARGET_SAMPLE_RATE,
                                    chunkStepFrames = stepSamples,
                                    nFft = effectiveNFft,
                                    dimF = resolvedDimF,
                                    dimT = resolvedDimT,
                                    overlapMargin = overlapMargin,
                                    decodedFrames = sess.decodedFrames,
                                    totalFrames = sess.totalFrames,
                                    decodeCompleted = sess.decodeCompleted,
                                    readyChunks = sess.snapshotReadyChunks(),
                                    updatedAtMs = System.currentTimeMillis()
                                )
                            )
                            modelManager.refreshStemCacheBytes()
                        }
                        partialMetaSaveFn = saveFn

                        val created = LiveNeuralStemSession(
                            trackId = trackId,
                            modelId = modelId,
                            sampleRate = TARGET_SAMPLE_RATE,
                            chunkStepFrames = stepSamples,
                            estimatedFrames = estimatedFrames,
                            mixPcmFile = mixPcmFile,
                            instPcmFile = instPcmFile,
                            mixDataOffsetBytes = 0L,
                            instDataOffsetBytes = 0L,
                            deleteFilesOnRelease = false,
                            precompletedAllChunks = false,
                            initialDecodedFrames = resumedDecodedFrames,
                            initialDecodeCompleted = resumedDecodeCompleted,
                            initialReadyChunks = resumedReadyChunks,
                            deleteEmptyParentDirOnRelease = true
                        )
                        pendingSeekTarget?.let { (seekTrackId, seekPosMs) ->
                            if (seekTrackId == trackId) {
                                created.updatePreferredPlayhead((seekPosMs * created.sampleRate.toLong()) / 1000L)
                            }
                        }
                        liveSession = created
                        publishLiveSession(created)

                        runStreamingMdxSeparation(
                            env = OrtEnvironment.getEnvironment(),
                            onnxSession = session,
                            inputName = inputName,
                            stft = stft,
                            overlapMargin = overlapMargin,
                            stepSamples = stepSamples,
                            compensate = baseConfig.compensate,
                            primaryStemIsVocals = baseConfig.primaryStemIsVocals,
                            contentUri = contentUri,
                            liveSession = created,
                            trackId = trackId,
                            trackTitle = trackTitle,
                            modelId = modelId,
                            skipDecode = resumedDecodeCompleted,
                            initialDoneChunks = resumedReadyChunks.size,
                            onCheckpoint = { sess -> saveFn(sess) }
                        )
                    }

                    val finishedSession = liveSession ?: error("Separation session lost")
                    finishedSession.markAllSeparated()

                    _state.value = NeuralSeparationState.Processing(
                        trackId = trackId,
                        trackTitle = trackTitle,
                        modelId = modelId,
                        stage = "AI complete • Saving cache…",
                        progress = 0.96f,
                        readyChunks = finishedSession.totalChunkCount(),
                        totalChunks = finishedSession.totalChunkCount(),
                        isPlayableRealtime = true
                    )

                    val totalFrames = finishedSession.totalFrames
                    val m4aDest = modelManager.targetPureStemFile(trackId, modelId, "m4a")
                    val wavDest = modelManager.targetPureStemFile(trackId, modelId, "wav")
                    val tmpM4a = File(modelManager.stemsDir, "${m4aDest.name}.tmp")
                    val finalFile = runCatching {
                        encodeSessionInstToM4a(finishedSession, totalFrames, tmpM4a)
                        if (m4aDest.exists()) m4aDest.delete()
                        if (!tmpM4a.renameTo(m4aDest)) {
                            tmpM4a.copyTo(m4aDest, overwrite = true)
                            tmpM4a.delete()
                        }
                        m4aDest
                    }.getOrElse {
                        tmpM4a.delete()
                        coroutineContext.ensureActive()
                        writeSessionInstToWav(finishedSession, totalFrames, wavDest)
                        wavDest
                    }

                    // Mark completed BEFORE cleanup/export; remove state.json & mix.pcm immediately and allow
                    // inst.pcm + partialDir to auto-delete once finishedSession releases on track switch.
                    completedCleanly = true
                    runCatching { stateFile.delete() }
                    runCatching { mixPcmFile.delete() }
                    finishedSession.deleteFilesOnRelease = true

                    modelManager.pruneStemCacheIfNeeded(protectedDir = partialDir)

                    // Auto-export instrumental copy directly to Music/Cadence when extracting from a file
                    if (autoExportToAppDirectory && tagEditorEngine != null) {
                        val track = sourceTrack ?: trackDao?.getTrackById(trackId)
                        if (track != null) {
                            emitExportToAppDirectory(track, finalFile, trackId)
                        }
                    }

                    _state.value = NeuralSeparationState.Ready(
                        trackId = trackId,
                        modelId = modelId,
                        reductionBucket = KaraokeModelManager.PURE_STEM_BUCKET,
                        stemFile = finalFile
                    )
                    withContext(Dispatchers.Main) { onReady(finalFile) }
                } catch (ce: CancellationException) {
                    liveSession?.markFailed()
                    if (_activeLiveSession.value === liveSession) {
                        closeCurrentLiveSession()
                    }
                    if (activeToken == myToken) {
                        _state.value = NeuralSeparationState.Idle
                    }
                    throw ce
                } catch (t: Throwable) {
                    liveSession?.markFailed()
                    if (_activeLiveSession.value === liveSession) {
                        closeCurrentLiveSession()
                    }
                    val msg = t.localizedMessage ?: "AI vocal separation failed."
                    if (activeToken == myToken) {
                        _state.value = NeuralSeparationState.Error(trackId, msg)
                    }
                    withContext(Dispatchers.Main) { onError(msg) }
                } finally {
                    withContext(NonCancellable + Dispatchers.IO) {
                        val sess = liveSession
                        if (!completedCleanly && sess != null) {
                            runCatching { partialMetaSaveFn?.invoke(sess) }
                        }
                        sess?.release()
                        if (completedCleanly && partialDirRef != null && partialDirRef.listFiles().isNullOrEmpty()) {
                            runCatching { partialDirRef.delete() }
                        }
                        modelManager.refreshStemCacheBytes()
                        synchronized(jobLock) {
                            if (activeToken == myToken && activeRequestKey == requestKey) {
                                activeRequestKey = null
                            }
                        }
                    }
                }
            }
        }
    }

    private suspend fun emitExportToAppDirectory(
        track: TrackEntity,
        stemFile: File,
        eventTrackId: Long = track.id
    ): Result<TagEditorEngine.ExportedInstrumentalResult> {
        val engine = tagEditorEngine
            ?: return Result.failure(IllegalStateException("Tag editor engine is not available."))
        val res = engine.exportInstrumentalToAppDirectory(track, stemFile)
        res.onSuccess { exported ->
            _exportEvents.tryEmit(
                InstrumentalExportEvent(
                    trackId = eventTrackId,
                    trackTitle = track.title,
                    fileName = exported.fileName,
                    success = true,
                    message = "Saved \"${exported.fileName}\" to ${exported.displayLocation}",
                    displayLocation = exported.displayLocation,
                    savedContentUri = exported.contentUri
                )
            )
        }.onFailure { err ->
            _exportEvents.tryEmit(
                InstrumentalExportEvent(
                    trackId = eventTrackId,
                    trackTitle = track.title,
                    fileName = "",
                    success = false,
                    message = err.localizedMessage ?: "Could not save instrumental file."
                )
            )
        }
        return res
    }

    suspend fun exportCachedStemToAppDirectory(
        track: TrackEntity,
        modelId: String,
        cacheTrackId: Long = track.id
    ): Result<TagEditorEngine.ExportedInstrumentalResult> = withContext(Dispatchers.IO) {
        val stemFile = modelManager.findCachedStemFile(cacheTrackId, modelId, KaraokeModelManager.PURE_STEM_BUCKET)
            ?: return@withContext Result.failure(IllegalStateException("Finish AI vocal removal on this track first."))
        emitExportToAppDirectory(track, stemFile, cacheTrackId)
    }

    suspend fun exportCachedStemToUserFolder(
        track: TrackEntity,
        modelId: String,
        treeUriStr: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val stemFile = modelManager.findCachedStemFile(track.id, modelId, KaraokeModelManager.PURE_STEM_BUCKET)
            ?: return@withContext Result.failure(IllegalStateException("Finish AI vocal removal on this track first."))
        val engine = tagEditorEngine
            ?: return@withContext Result.failure(IllegalStateException("Tag editor engine is not available."))
        val res = engine.exportInstrumentalWithPreservedTags(track, stemFile, treeUriStr)
        res.onSuccess { savedName ->
            _exportEvents.tryEmit(
                InstrumentalExportEvent(
                    trackId = track.id,
                    trackTitle = track.title,
                    fileName = savedName,
                    success = true,
                    message = "Saved \"$savedName\" with original tags & cover."
                )
            )
        }.onFailure { err ->
            _exportEvents.tryEmit(
                InstrumentalExportEvent(
                    trackId = track.id,
                    trackTitle = track.title,
                    fileName = "",
                    success = false,
                    message = err.localizedMessage ?: "Could not save instrumental file."
                )
            )
        }
        res
    }

    private fun readPartialStateIfCompatible(
        stateFile: File,
        mixPcmFile: File,
        instPcmFile: File,
        trackId: Long,
        modelId: String,
        sampleRate: Int,
        stepSamples: Int,
        nFft: Int,
        dimF: Int,
        dimT: Int
    ): PartialStemState? {
        if (!stateFile.exists() || !mixPcmFile.exists() || !instPcmFile.exists()) return null
        val parsed = runCatching {
            stateJson.decodeFromString<PartialStemState>(stateFile.readText())
        }.getOrNull() ?: return null
        if (parsed.trackId != trackId || parsed.modelId != modelId) return null
        if (parsed.sampleRate != sampleRate ||
            parsed.chunkStepFrames != stepSamples ||
            parsed.nFft != nFft ||
            parsed.dimF != dimF ||
            parsed.dimT != dimT
        ) {
            return null
        }
        if (parsed.decodedFrames <= 0L || mixPcmFile.length() < 4L) return null
        return parsed
    }

    private fun savePartialStateAtomic(stateFile: File, state: PartialStemState) {
        val tmp = File(stateFile.parentFile, "${stateFile.name}.tmp")
        tmp.parentFile?.mkdirs()
        tmp.writeText(stateJson.encodeToString(state))
        if (stateFile.exists()) stateFile.delete()
        if (!tmp.renameTo(stateFile)) {
            tmp.copyTo(stateFile, overwrite = true)
            tmp.delete()
        }
    }

    private fun RandomAccessFileCompatTruncate(file: File) {
        runCatching {
            java.io.RandomAccessFile(file, "rw").use { it.setLength(0L) }
        }
    }

    /**
     * Opens a previously cached `.wav` (instant 0 ms open) or `.m4a` stem file as a streaming
     * [LiveNeuralStemSession] so [KaraokeAudioProcessor] plays it seamlessly.
     * Safe to invoke from any dispatcher; all disk/codec work executes on [Dispatchers.IO].
     */
    suspend fun openCachedStemSession(
        trackId: Long,
        modelId: String,
        stemFile: File
    ): LiveNeuralStemSession? = withContext(Dispatchers.IO) {
        if (!stemFile.exists() || stemFile.length() < 4096L) return@withContext null
        getLiveSessionForTrack(trackId, modelId)?.let { return@withContext it }

        if (stemFile.extension.equals("wav", ignoreCase = true)) {
            return@withContext runCatching {
                val (dataOffset, totalFrames) = SessionPcmReader.parseWavDataRange(stemFile)
                if (totalFrames <= 0L) return@runCatching null
                val wavSession = LiveNeuralStemSession(
                    trackId = trackId,
                    modelId = modelId,
                    sampleRate = TARGET_SAMPLE_RATE,
                    chunkStepFrames = 65_536,
                    estimatedFrames = totalFrames,
                    mixPcmFile = null,
                    instPcmFile = stemFile,
                    mixDataOffsetBytes = 0L,
                    instDataOffsetBytes = dataOffset,
                    deleteFilesOnRelease = false,
                    precompletedAllChunks = true
                )
                pendingSeekTarget?.let { (seekTrackId, seekPosMs) ->
                    if (seekTrackId == trackId) {
                        wavSession.updatePreferredPlayhead((seekPosMs * wavSession.sampleRate.toLong()) / 1000L)
                    }
                }
                publishLiveSession(wavSession)
                wavSession.release()
                wavSession
            }.getOrNull()
        }

        // Fast streaming decode for cached .m4a into temporary PCM session
        runCatching {
            cacheDecodeJob?.cancel()
            val sid = sessionIdGen.getAndIncrement()
            val instPcmFile = File(modelManager.stemsDir, "tmp_live_cached_${trackId}_${sid}.pcm")
            instPcmFile.parentFile?.mkdirs()
            instPcmFile.createNewFile()

            val cachedSession = LiveNeuralStemSession(
                trackId = trackId,
                modelId = modelId,
                sampleRate = TARGET_SAMPLE_RATE,
                chunkStepFrames = 32_768,
                estimatedFrames = TARGET_SAMPLE_RATE * 300L,
                mixPcmFile = null,
                instPcmFile = instPcmFile,
                mixDataOffsetBytes = 0L,
                instDataOffsetBytes = 0L,
                deleteFilesOnRelease = true,
                precompletedAllChunks = false
            )
            pendingSeekTarget?.let { (seekTrackId, seekPosMs) ->
                if (seekTrackId == trackId) {
                    cachedSession.updatePreferredPlayhead((seekPosMs * cachedSession.sampleRate.toLong()) / 1000L)
                }
            }
            publishLiveSession(cachedSession)
            val held = cachedSession.retain()

            cacheDecodeJob = scope.launch(Dispatchers.IO) {
                try {
                    var lastChunkMarked = -1
                    val totalFrames = decodeUriToSession(
                        contentUri = Uri.fromFile(stemFile),
                        session = cachedSession,
                        writeAsInst = true,
                        onFramesDecoded = { framesNow ->
                            val readyFull = (framesNow / cachedSession.chunkStepFrames).toInt() - 1
                            while (lastChunkMarked < readyFull) {
                                lastChunkMarked++
                                cachedSession.markChunkReady(lastChunkMarked)
                            }
                        }
                    )
                    if (totalFrames <= 0L) {
                        error("Cached stem produced 0 frames")
                    }
                    val finalChunks = ((totalFrames + cachedSession.chunkStepFrames - 1L) / cachedSession.chunkStepFrames).toInt()
                    for (c in 0 until finalChunks) {
                        cachedSession.markChunkReady(c)
                    }
                    cachedSession.markAllSeparated()
                } catch (ce: CancellationException) {
                    cachedSession.markFailed()
                    throw ce
                } catch (_: Throwable) {
                    cachedSession.markFailed()
                    runCatching { stemFile.delete() }
                } finally {
                    if (held) cachedSession.release()
                }
            }
            cachedSession.release()
            cachedSession
        }.getOrNull()
    }

    fun cancelSeparation() {
        synchronized(jobLock) {
            activeRequestKey = null
            activeJob?.cancel()
            activeJob = null
            cacheDecodeJob?.cancel()
            cacheDecodeJob = null
        }
        closeCurrentLiveSession()
        clearPlaybackStatus()
        _state.value = NeuralSeparationState.Idle
    }

    fun resetState() {
        if (_state.value !is NeuralSeparationState.Processing) {
            _state.value = NeuralSeparationState.Idle
        }
    }

    private fun getOrCreateOrtSession(modelId: String, modelFile: File, threads: Int): OrtSession {
        val key = "$modelId:${modelFile.length()}:${modelFile.lastModified()}:$threads"
        synchronized(sessionLock) {
            if (cachedOrtKey == key && cachedOrtSession != null) {
                return cachedOrtSession!!
            }
            runCatching { cachedOrtSession?.close() }
            cachedOrtSession = null
            cachedOrtKey = null
        }

        val env = OrtEnvironment.getEnvironment()
        val session = createOptimizedOrtSession(env, modelFile, threads)
        synchronized(sessionLock) {
            cachedOrtKey = key
            cachedOrtSession = session
        }
        return session
    }

    private fun isEmulatorOrX86(): Boolean {
        val abis = Build.SUPPORTED_ABIS.orEmpty()
        if (abis.any { it.contains("x86", ignoreCase = true) }) return true
        val fp = Build.FINGERPRINT.orEmpty()
        val model = Build.MODEL.orEmpty()
        val product = Build.PRODUCT.orEmpty()
        return fp.startsWith("generic") ||
            fp.contains("emulator", ignoreCase = true) ||
            model.contains("Emulator", ignoreCase = true) ||
            model.contains("Android SDK built for", ignoreCase = true) ||
            product.contains("sdk_gphone", ignoreCase = true) ||
            product.contains("emulator", ignoreCase = true)
    }

    private fun createOptimizedOrtSession(env: OrtEnvironment, modelFile: File, threads: Int): OrtSession {
        val buildWithProviders = { useXnnpack: Boolean ->
            val opts = OrtSession.SessionOptions().apply {
                setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
                setExecutionMode(OrtSession.SessionOptions.ExecutionMode.SEQUENTIAL)
                setCPUArenaAllocator(true)
                setMemoryPatternOptimization(true)
                setIntraOpNumThreads(threads)
                setInterOpNumThreads(1)
                if (useXnnpack) {
                    runCatching {
                        addConfigEntry("session.intra_op.allow_spinning", "0")
                        addXnnpack(mapOf("intra_op_num_threads" to threads.toString()))
                    }
                }
            }
            opts.use { env.createSession(modelFile.absolutePath, it) }
        }
        val allowXnnpack = !isEmulatorOrX86()
        return if (allowXnnpack) {
            runCatching { buildWithProviders(true) }.getOrElse { buildWithProviders(false) }
        } else {
            buildWithProviders(false)
        }
    }

    private suspend fun runStreamingMdxSeparation(
        env: OrtEnvironment,
        onnxSession: OrtSession,
        inputName: String,
        stft: MdxNetStft,
        overlapMargin: Int,
        stepSamples: Int,
        compensate: Float,
        primaryStemIsVocals: Boolean,
        contentUri: Uri,
        liveSession: LiveNeuralStemSession,
        trackId: Long,
        trackTitle: String,
        modelId: String,
        skipDecode: Boolean = false,
        initialDoneChunks: Int = 0,
        onCheckpoint: ((LiveNeuralStemSession) -> Unit)? = null
    ) = coroutineScope {
        val decoderJob = if (!skipDecode) {
            launch(Dispatchers.IO) {
                decodeUriToSession(
                    contentUri = contentUri,
                    session = liveSession,
                    writeAsInst = false,
                    onFramesDecoded = {}
                )
            }
        } else {
            null
        }

        try {
            val hop = stft.hopLength
            val nFft = stft.nFft
            val halfFft = nFft / 2
            val dimF = stft.dimF
            val dimT = stft.dimT

            val rawChunkSamples = (dimT - 1) * hop
            val inputWindowLen = rawChunkSamples + nFft
            val readOffset = overlapMargin + halfFft

            val inLeft = FloatArray(inputWindowLen)
            val inRight = FloatArray(inputWindowLen)
            val predLeft = FloatArray(inputWindowLen)
            val predRight = FloatArray(inputWindowLen)

            val tensorElems = 4 * dimF * dimT
            val stftTensorArr = FloatArray(tensorElems)
            val outTensorArr = FloatArray(tensorElems)
            val directInputBuf: FloatBuffer = ByteBuffer
                .allocateDirect(tensorElems * 4)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()
            val inputShape = longArrayOf(1L, 4L, dimF.toLong(), dimT.toLong())

            val readChunkBytes = ByteArray(inputWindowLen * 4)
            val readWrapBuf = ByteBuffer.wrap(readChunkBytes).order(ByteOrder.LITTLE_ENDIAN)
            val outByteBuf = ByteBuffer.allocate(stepSamples * 4).order(ByteOrder.LITTLE_ENDIAN)

            var doneChunks = initialDoneChunks
            var chunksSinceCheckpoint = 0

            if (doneChunks > 0) {
                val totalEst = maxOf(
                    liveSession.totalChunkCount(),
                    ((liveSession.totalFrames + stepSamples - 1L) / stepSamples).toInt(),
                    doneChunks
                )
                val frac = (doneChunks.toFloat() / totalEst.coerceAtLeast(1).toFloat()).coerceIn(0.03f, 0.95f)
                val pct = (frac * 100f).roundToInt().coerceIn(0, 99)
                _state.value = NeuralSeparationState.Processing(
                    trackId = trackId,
                    trackTitle = trackTitle,
                    modelId = modelId,
                    stage = "Resuming from $pct% • Playable now",
                    progress = frac,
                    readyChunks = doneChunks,
                    totalChunks = totalEst,
                    isPlayableRealtime = true
                )
            }

            while (true) {
                coroutineContext.ensureActive()

                val decodeDone = liveSession.decodeCompleted
                val availableFrames = liveSession.decodedFrames
                val knownTotalFrames = if (decodeDone) liveSession.totalFrames else availableFrames
                if (decodeDone && availableFrames <= 0L) {
                    error("Track produced no decodable audio frames.")
                }

                val maxKnownChunk = if (knownTotalFrames > 0L) {
                    ((knownTotalFrames + stepSamples - 1L) / stepSamples).toInt()
                } else 0

                val nextChunk = selectNextPendingChunk(
                    session = liveSession,
                    stepSamples = stepSamples,
                    totalKnownChunks = maxKnownChunk,
                    availableFrames = availableFrames,
                    decodeDone = decodeDone,
                    lookaheadFrames = (inputWindowLen - readOffset).toLong()
                )

                if (nextChunk < 0) {
                    if (decodeDone && liveSession.readyChunkCount() >= maxKnownChunk) {
                        break
                    }
                    withTimeoutOrNull(12L) { liveSession.seekSignal.first() }
                    continue
                }

                if (!liveSession.tryClaimChunk(nextChunk)) {
                    continue
                }

                try {
                    val startFrame = nextChunk.toLong() * stepSamples.toLong()
                    val latestTotal = if (liveSession.decodeCompleted) liveSession.totalFrames else liveSession.decodedFrames
                    val emitCount = minOf(stepSamples.toLong(), (latestTotal - startFrame).coerceAtLeast(0L)).toInt()
                    if (emitCount <= 0) {
                        liveSession.releaseClaim(nextChunk)
                        if (liveSession.decodeCompleted && startFrame >= liveSession.totalFrames) break
                        delay(10L)
                        continue
                    }

                    val desiredReadStart = startFrame - overlapMargin - halfFft
                    val validStartInBuf = if (desiredReadStart < 0L) (-desiredReadStart).toInt() else 0
                    val fileReadFrame = desiredReadStart.coerceAtLeast(0L)
                    val maxFramesAvail = (latestTotal - fileReadFrame).coerceAtLeast(0L).toInt()
                    val framesToRead = minOf(inputWindowLen - validStartInBuf, maxFramesAvail)

                    inLeft.fill(0f)
                    inRight.fill(0f)
                    if (framesToRead > 0) {
                        readWrapBuf.clear()
                        readWrapBuf.limit(framesToRead * 4)
                        val bytesRead = liveSession.readMixBytes(fileReadFrame, readWrapBuf)
                        if (bytesRead >= 4) {
                            var idx = validStartInBuf
                            while (readWrapBuf.remaining() >= 4 && idx < inputWindowLen) {
                                inLeft[idx] = readWrapBuf.short.toFloat() * INV_SHORT_MAX
                                inRight[idx] = readWrapBuf.short.toFloat() * INV_SHORT_MAX
                                idx++
                            }
                        }
                    }

                    // Fast silence bypass: skip heavy ONNX inference on silent intros/outros
                    var energySq = 0f
                    var sampled = 0
                    var sIdx = readOffset
                    val sEnd = minOf(readOffset + emitCount, inputWindowLen)
                    while (sIdx < sEnd) {
                        val l = inLeft[sIdx]
                        val r = inRight[sIdx]
                        energySq += l * l + r * r
                        sampled += 2
                        sIdx += 16
                    }
                    val chunkRms = if (sampled > 0) sqrt(energySq / sampled) else 0f

                    outByteBuf.clear()
                    if (chunkRms < 1.2e-4f) {
                        for (i in 0 until emitCount) {
                            val bufIdx = readOffset + i
                            outByteBuf.putShort(floatToPcm16(inLeft[bufIdx]))
                            outByteBuf.putShort(floatToPcm16(inRight[bufIdx]))
                        }
                    } else {
                        stft.stftStereoChunkInto(inLeft, inRight, startOffset = 0, outTensor = stftTensorArr)
                        directInputBuf.clear()
                        directInputBuf.put(stftTensorArr)
                        directInputBuf.flip()

                        OnnxTensor.createTensor(env, directInputBuf, inputShape).use { inTensor ->
                            onnxSession.run(Collections.singletonMap(inputName, inTensor)).use { result ->
                                val outTensor = result.get(0) as? OnnxTensor
                                    ?: error("ONNX output is not an OnnxTensor")
                                val fb = outTensor.floatBuffer
                                    ?: error("ONNX output floatBuffer is null")
                                val count = minOf(fb.remaining(), outTensorArr.size)
                                fb.get(outTensorArr, 0, count)
                            }
                        }

                        stft.istftStereoChunk(outTensorArr, predLeft, predRight)

                        for (i in 0 until emitCount) {
                            val bufIdx = readOffset + i
                            val mixL = inLeft[bufIdx]
                            val mixR = inRight[bufIdx]
                            val pL = predLeft[bufIdx] * compensate
                            val pR = predRight[bufIdx] * compensate
                            val instL = if (primaryStemIsVocals) mixL - pL else pL
                            val instR = if (primaryStemIsVocals) mixR - pR else pR
                            outByteBuf.putShort(floatToPcm16(softClip(instL)))
                            outByteBuf.putShort(floatToPcm16(softClip(instR)))
                        }
                    }

                    liveSession.writeInstBytes(startFrame, outByteBuf.array(), emitCount * 4)
                    liveSession.markChunkReady(nextChunk)
                    doneChunks++
                    chunksSinceCheckpoint++
                    if (chunksSinceCheckpoint >= 4) {
                        chunksSinceCheckpoint = 0
                        onCheckpoint?.invoke(liveSession)
                    }

                    val totalEstimated = maxOf(
                        liveSession.totalChunkCount(),
                        ((liveSession.totalFrames + stepSamples - 1L) / stepSamples).toInt(),
                        doneChunks
                    )
                    val frac = (doneChunks.toFloat() / totalEstimated.coerceAtLeast(1).toFloat()).coerceIn(0.03f, 0.95f)
                    val pct = (frac * 100f).roundToInt().coerceIn(0, 99)
                    _state.value = NeuralSeparationState.Processing(
                        trackId = trackId,
                        trackTitle = trackTitle,
                        modelId = modelId,
                        stage = "Playable now • AI separating ($pct%)",
                        progress = frac,
                        readyChunks = doneChunks,
                        totalChunks = totalEstimated,
                        isPlayableRealtime = true
                    )
                } catch (ce: CancellationException) {
                    liveSession.releaseClaim(nextChunk)
                    throw ce
                }
            }
        } finally {
            if (decoderJob?.isActive == true) decoderJob.cancel()
        }
    }

    private fun selectNextPendingChunk(
        session: LiveNeuralStemSession,
        stepSamples: Int,
        totalKnownChunks: Int,
        availableFrames: Long,
        decodeDone: Boolean,
        lookaheadFrames: Long
    ): Int {
        if (totalKnownChunks <= 0) return -1
        val rawPlayheadChunk = ((session.preferredPlayheadFrame.coerceAtLeast(0L)) / stepSamples.toLong())
            .toInt()
            .coerceAtLeast(0)

        fun isDecodable(chunkIdx: Int): Boolean {
            if (decodeDone) return true
            val neededEnd = (chunkIdx.toLong() + 1L) * stepSamples.toLong() + lookaheadFrames
            return availableFrames >= neededEnd
        }

        // If user seeked ahead of what's currently decoded, wait briefly for the fast MediaCodec
        // decoder to reach the seek target instead of burning ONNX inference on earlier chunks.
        if (!decodeDone && !session.isChunkReady(rawPlayheadChunk) && !isDecodable(rawPlayheadChunk)) {
            return -1
        }

        val playheadChunk = rawPlayheadChunk.coerceIn(0, totalKnownChunks - 1)

        // Priority 1: From current playhead forward (separates user's exact seek/listen position first)
        for (c in playheadChunk until totalKnownChunks) {
            if (!session.isChunkReady(c) && isDecodable(c)) return c
        }
        // Priority 2: Backfill any skipped earlier chunks before playhead
        for (c in 0 until playheadChunk) {
            if (!session.isChunkReady(c) && isDecodable(c)) return c
        }
        return -1
    }

    private suspend fun decodeUriToSession(
        contentUri: Uri,
        session: LiveNeuralStemSession,
        writeAsInst: Boolean,
        onFramesDecoded: (Long) -> Unit
    ): Long {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            if (contentUri.scheme.equals("file", ignoreCase = true) && !contentUri.path.isNullOrBlank()) {
                extractor.setDataSource(contentUri.path!!)
            } else {
                extractor.setDataSource(context, contentUri, null)
            }
            var trackIndex = -1
            var inputFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    trackIndex = i
                    inputFormat = fmt
                    break
                }
            }
            require(trackIndex >= 0 && inputFormat != null) { "No audio stream in track." }
            extractor.selectTrack(trackIndex)

            val mime = inputFormat.getString(MediaFormat.KEY_MIME).orEmpty()
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(inputFormat, null, null, 0)
            codec.start()

            var srcSampleRate = if (inputFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else TARGET_SAMPLE_RATE
            var srcChannels = if (inputFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else 2
            var srcEncoding = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                inputFormat.containsKey(MediaFormat.KEY_PCM_ENCODING)
            ) {
                inputFormat.getInteger(MediaFormat.KEY_PCM_ENCODING)
            } else AudioFormat.ENCODING_PCM_16BIT

            var inputDone = false
            var outputDone = false
            val info = MediaCodec.BufferInfo()
            var totalOutputFrames = 0L
            var resamplePhase = 0.0
            var prevL = 0f
            var prevR = 0f
            var hasPrev = false

            val outBuf = ByteBuffer.allocate(128 * 1024).order(ByteOrder.LITTLE_ENDIAN)
            var frameL = FloatArray(4096)
            var frameR = FloatArray(4096)

            fun flushOutBuf() {
                val bytes = outBuf.position()
                if (bytes <= 0) return
                val frames = bytes / 4
                val frameOffset = totalOutputFrames
                if (writeAsInst) {
                    session.writeInstBytes(frameOffset, outBuf.array(), bytes)
                } else {
                    session.writeMixBytes(frameOffset, outBuf.array(), bytes)
                }
                totalOutputFrames += frames
                session.updateDecodedFrames(totalOutputFrames, completed = false)
                onFramesDecoded(totalOutputFrames)
                outBuf.clear()
            }

            while (!outputDone) {
                coroutineContext.ensureActive()

                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(4_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            inBuf.clear()
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val pts = extractor.sampleTime.coerceAtLeast(0L)
                                codec.queueInputBuffer(inIdx, 0, sampleSize, pts, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                var drainTimeoutUs = 4_000L
                while (!outputDone) {
                    val outIdx = codec.dequeueOutputBuffer(info, drainTimeoutUs)
                    drainTimeoutUs = 0L
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val fmt = codec.outputFormat
                            if (fmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                                srcSampleRate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceIn(8_000, 384_000)
                            }
                            if (fmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                                srcChannels = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 8)
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                                fmt.containsKey(MediaFormat.KEY_PCM_ENCODING)
                            ) {
                                srcEncoding = fmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                            }
                        }
                        outIdx >= 0 -> {
                            val buf = codec.getOutputBuffer(outIdx)
                            val isCodecConfig = (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                            if (buf != null && info.size > 0 && !isCodecConfig && info.presentationTimeUs >= -500L) {
                                val safeOffset = info.offset.coerceIn(0, buf.capacity())
                                val safeLimit = (safeOffset + info.size).coerceIn(safeOffset, buf.capacity())
                                val safeSize = safeLimit - safeOffset
                                buf.position(safeOffset)
                                buf.limit(safeLimit)
                                buf.order(ByteOrder.LITTLE_ENDIAN)

                                val safeRate = srcSampleRate.coerceIn(8_000, 384_000)
                                val safeCh = srcChannels.coerceIn(1, 8)
                                val bytesPerSample = bytesPerSampleForEncoding(srcEncoding)
                                val frameBytes = bytesPerSample * safeCh
                                val srcFrames = safeSize / frameBytes.coerceAtLeast(1)

                                if (safeRate == TARGET_SAMPLE_RATE &&
                                    safeCh == 2 &&
                                    srcEncoding == AudioFormat.ENCODING_PCM_16BIT &&
                                    srcFrames > 0
                                ) {
                                    flushOutBuf()
                                    var remaining = srcFrames * 4
                                    while (remaining > 0) {
                                        val take = minOf(remaining, outBuf.capacity())
                                        buf.get(outBuf.array(), 0, take)
                                        val takeFrames = take / 4
                                        if (writeAsInst) {
                                            session.writeInstBytes(totalOutputFrames, outBuf.array(), take)
                                        } else {
                                            session.writeMixBytes(totalOutputFrames, outBuf.array(), take)
                                        }
                                        totalOutputFrames += takeFrames
                                        remaining -= take
                                    }
                                    session.updateDecodedFrames(totalOutputFrames, completed = false)
                                    onFramesDecoded(totalOutputFrames)
                                } else if (srcFrames > 0) {
                                    if (frameL.size < srcFrames) {
                                        frameL = FloatArray(srcFrames)
                                        frameR = FloatArray(srcFrames)
                                    }
                                    for (f in 0 until srcFrames) {
                                        val s0 = readNormalizedSample(buf, srcEncoding)
                                        val s1 = if (safeCh >= 2) readNormalizedSample(buf, srcEncoding) else s0
                                        for (extra in 2 until safeCh) {
                                            readNormalizedSample(buf, srcEncoding)
                                        }
                                        frameL[f] = s0
                                        frameR[f] = s1
                                    }

                                    if (!hasPrev) {
                                        prevL = frameL[0]
                                        prevR = frameR[0]
                                        hasPrev = true
                                    }
                                    val ratio = safeRate.toDouble() / TARGET_SAMPLE_RATE.toDouble()
                                    while (resamplePhase < srcFrames.toDouble()) {
                                        val i0 = resamplePhase.toInt()
                                        val frac = (resamplePhase - i0).toFloat()
                                        val l0 = if (i0 == 0) prevL else frameL[i0 - 1]
                                        val r0 = if (i0 == 0) prevR else frameR[i0 - 1]
                                        val l1 = frameL[i0]
                                        val r1 = frameR[i0]
                                        val outL = l0 + (l1 - l0) * frac
                                        val outR = r0 + (r1 - r0) * frac
                                        if (outBuf.remaining() < 4) {
                                            flushOutBuf()
                                        }
                                        outBuf.putShort(floatToPcm16(outL))
                                        outBuf.putShort(floatToPcm16(outR))
                                        resamplePhase += ratio
                                    }
                                    resamplePhase -= srcFrames.toDouble()
                                    prevL = frameL[srcFrames - 1]
                                    prevR = frameR[srcFrames - 1]
                                }
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                outputDone = true
                            }
                        }
                        else -> break
                    }
                }
            }
            flushOutBuf()
            session.updateDecodedFrames(totalOutputFrames, completed = true)
            return totalOutputFrames
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun bytesPerSampleForEncoding(encoding: Int): Int = when (encoding) {
        AudioFormat.ENCODING_PCM_8BIT -> 1
        AudioFormat.ENCODING_PCM_FLOAT -> 4
        AudioFormat.ENCODING_PCM_24BIT_PACKED -> 3
        AudioFormat.ENCODING_PCM_32BIT -> 4
        else -> 2
    }

    private fun readNormalizedSample(buf: ByteBuffer, encoding: Int): Float {
        return when (encoding) {
            AudioFormat.ENCODING_PCM_FLOAT -> buf.float.coerceIn(-1f, 1f)
            AudioFormat.ENCODING_PCM_8BIT -> (((buf.get().toInt() and 0xFF) - 128) / 128f)
            AudioFormat.ENCODING_PCM_24BIT_PACKED -> {
                val b0 = buf.get().toInt() and 0xFF
                val b1 = buf.get().toInt() and 0xFF
                val b2 = buf.get().toInt()
                ((b2 shl 16) or (b1 shl 8) or b0).toFloat() / 8388608f
            }
            AudioFormat.ENCODING_PCM_32BIT -> (buf.int.toDouble() / 2147483648.0).toFloat()
            else -> buf.short.toFloat() * INV_SHORT_MAX
        }
    }

    private suspend fun encodeSessionInstToM4a(
        session: LiveNeuralStemSession,
        totalFrames: Long,
        destFile: File
    ) {
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, TARGET_SAMPLE_RATE, 2).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 256_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 32 * 1024)
        }
        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        try {
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()
            muxer = MediaMuxer(destFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1

            val info = MediaCodec.BufferInfo()
            val readBuf = ByteBuffer.allocate(16 * 1024)
            var framesFed = 0L
            var inputDone = false
            var outputDone = false

            while (!outputDone) {
                coroutineContext.ensureActive()
                if (!inputDone) {
                    val inIdx = encoder.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = encoder.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            inBuf.clear()
                            val remFrames = (totalFrames - framesFed).coerceAtLeast(0L)
                            val maxFrames = minOf(remFrames, (inBuf.remaining() / 4).toLong(), (readBuf.capacity() / 4).toLong()).toInt()
                            if (maxFrames <= 0) {
                                val eosPtsUs = (framesFed * 1_000_000L) / TARGET_SAMPLE_RATE
                                encoder.queueInputBuffer(inIdx, 0, 0, eosPtsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                readBuf.clear()
                                readBuf.limit(maxFrames * 4)
                                val readBytes = session.readInstBytes(framesFed, readBuf)
                                if (readBytes <= 0) {
                                    val eosPtsUs = (framesFed * 1_000_000L) / TARGET_SAMPLE_RATE
                                    encoder.queueInputBuffer(inIdx, 0, 0, eosPtsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                    inputDone = true
                                } else {
                                    inBuf.put(readBuf)
                                    val ptsUs = (framesFed * 1_000_000L) / TARGET_SAMPLE_RATE
                                    framesFed += (readBytes / 4)
                                    encoder.queueInputBuffer(inIdx, 0, readBytes, ptsUs, 0)
                                }
                            }
                        }
                    }
                }

                val outIdx = encoder.dequeueOutputBuffer(info, 10_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        trackIndex = muxer.addTrack(encoder.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                    outIdx >= 0 -> {
                        val outBuf = encoder.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0 &&
                            (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 &&
                            muxerStarted && trackIndex >= 0
                        ) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            muxer.writeSampleData(trackIndex, outBuf, info)
                        }
                        encoder.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }
            require(destFile.exists() && destFile.length() > 4_096L) { "AAC mux output invalid" }
        } finally {
            runCatching { if (muxerStarted) muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
        }
    }

    private suspend fun writeSessionInstToWav(
        session: LiveNeuralStemSession,
        totalFrames: Long,
        destFile: File
    ) {
        val clampedFrames = totalFrames.coerceAtMost((Int.MAX_VALUE.toLong() - 44L) / 4L)
        val dataBytes = clampedFrames * 4L
        DataOutputStream(BufferedOutputStream(FileOutputStream(destFile), 64 * 1024)).use { dos ->
            dos.writeBytes("RIFF")
            dos.writeInt(Integer.reverseBytes((dataBytes + 36L).toInt()))
            dos.writeBytes("WAVE")
            dos.writeBytes("fmt ")
            dos.writeInt(Integer.reverseBytes(16))
            dos.writeShort(java.lang.Short.reverseBytes(1.toShort()).toInt())
            dos.writeShort(java.lang.Short.reverseBytes(2.toShort()).toInt())
            dos.writeInt(Integer.reverseBytes(TARGET_SAMPLE_RATE))
            dos.writeInt(Integer.reverseBytes(TARGET_SAMPLE_RATE * 4))
            dos.writeShort(java.lang.Short.reverseBytes(4.toShort()).toInt())
            dos.writeShort(java.lang.Short.reverseBytes(16.toShort()).toInt())
            dos.writeBytes("data")
            dos.writeInt(Integer.reverseBytes(dataBytes.toInt()))

            val readBuf = ByteBuffer.allocate(64 * 1024)
            var framePos = 0L
            while (framePos < clampedFrames) {
                coroutineContext.ensureActive()
                val takeFrames = minOf((readBuf.capacity() / 4).toLong(), clampedFrames - framePos).toInt()
                readBuf.clear()
                readBuf.limit(takeFrames * 4)
                val r = session.readInstBytes(framePos, readBuf)
                if (r <= 0) break
                dos.write(readBuf.array(), 0, r)
                framePos += (r / 4)
            }
            dos.flush()
        }
    }

    companion object {
        const val TARGET_SAMPLE_RATE = 44_100
        private const val INV_SHORT_MAX = 1f / 32768f
        private const val PARTIAL_MIX_FILE = "mix.pcm"
        private const val PARTIAL_INST_FILE = "inst.pcm"
        private const val PARTIAL_STATE_FILE = "state.json"

        private fun softClip(x: Float): Float {
            val ax = abs(x)
            if (ax <= 0.92f) return x
            val excess = ax - 0.92f
            val comp = 0.92f + 0.08f * (excess / (excess + 0.08f))
            return if (x >= 0f) comp.coerceAtMost(1f) else (-comp).coerceAtLeast(-1f)
        }

        private fun floatToPcm16(x: Float): Short {
            return (x * 32767f).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }
}
