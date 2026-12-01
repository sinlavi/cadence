package com.example.player

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicIntegerArray
import java.util.concurrent.atomic.AtomicLong

/**
 * Thread-safe disk-backed streaming PCM session shared between [NeuralVocalSeparator]
 * (decoder + playhead-prioritized ONNX workers) and [KaraokeAudioProcessor] (real-time audio sink).
 *
 * Stores 44.1 kHz stereo 16-bit LE PCM via positional [FileChannel] I/O so concurrent readers
 * and writers never race on file seek offsets and memory overhead stays under ~2 MB.
 */
class LiveNeuralStemSession(
    val trackId: Long,
    val modelId: String,
    val sampleRate: Int,
    val chunkStepFrames: Int,
    estimatedFrames: Long,
    val mixPcmFile: File?,
    val instPcmFile: File,
    val mixDataOffsetBytes: Long = 0L,
    val instDataOffsetBytes: Long = 0L,
    @Volatile
    var deleteFilesOnRelease: Boolean = true,
    precompletedAllChunks: Boolean = false,
    initialDecodedFrames: Long = 0L,
    initialDecodeCompleted: Boolean = false,
    initialReadyChunks: Collection<Int> = emptyList(),
    private val deleteEmptyParentDirOnRelease: Boolean = false
) {
    private val mixRaf: RandomAccessFile? = mixPcmFile?.let {
        if (it.exists()) RandomAccessFile(it, "rw") else null
    }
    private val mixChannel: FileChannel? = mixRaf?.channel

    private val instRaf: RandomAccessFile = RandomAccessFile(
        instPcmFile,
        if (precompletedAllChunks) "r" else "rw"
    )
    private val instChannel: FileChannel = instRaf.channel

    private val refCount = AtomicInteger(1)
    private val closed = AtomicBoolean(false)

    private val _chunkReadySignal = MutableSharedFlow<Unit>(
        replay = 0,
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val chunkReadySignal: SharedFlow<Unit> = _chunkReadySignal.asSharedFlow()

    private val _seekSignal = MutableSharedFlow<Unit>(
        replay = 0,
        extraBufferCapacity = 4,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val seekSignal: SharedFlow<Unit> = _seekSignal.asSharedFlow()

    val hasMixTrack: Boolean
        get() = mixChannel != null && !closed.get()

    @Volatile
    var isFullySeparated: Boolean = precompletedAllChunks
        private set

    @Volatile
    var isFailed: Boolean = false
        private set

    @Volatile
    var decodeCompleted: Boolean = precompletedAllChunks || initialDecodeCompleted
        private set

    private val _decodedFrames = AtomicLong(
        if (precompletedAllChunks) estimatedFrames.coerceAtLeast(0L)
        else initialDecodedFrames.coerceAtLeast(0L)
    )
    val decodedFrames: Long
        get() = _decodedFrames.get()

    private val _totalFrames = AtomicLong(
        maxOf(
            estimatedFrames.coerceAtLeast(0L),
            initialDecodedFrames.coerceAtLeast(0L)
        )
    )
    val totalFrames: Long
        get() = _totalFrames.get()

    /**
     * Updated by [KaraokeAudioProcessor], [CadenceMediaService], and seek events so the
     * ONNX inference worker immediately prioritizes chunks at and ahead of the playhead.
     */
    @Volatile
    var preferredPlayheadFrame: Long = 0L

    private val maxInitialReady = initialReadyChunks.maxOrNull() ?: 0
    private val initialChunkCap = maxOf(
        ((maxOf(estimatedFrames, initialDecodedFrames).coerceAtLeast(44_100L * 60L) / chunkStepFrames.coerceAtLeast(1)).toInt() + 64)
            .coerceIn(64, 16_384),
        maxInitialReady + 64
    )

    @Volatile
    private var chunkStates = AtomicIntegerArray(initialChunkCap).also { arr ->
        if (precompletedAllChunks) {
            for (i in 0 until arr.length()) arr.set(i, CHUNK_READY)
        } else {
            for (idx in initialReadyChunks) {
                if (idx in 0 until arr.length()) arr.set(idx, CHUNK_READY)
            }
        }
    }

    private val chunkGrowLock = Any()

    fun updatePreferredPlayhead(frame: Long) {
        val clamped = frame.coerceAtLeast(0L)
        if (preferredPlayheadFrame != clamped) {
            preferredPlayheadFrame = clamped
            _seekSignal.tryEmit(Unit)
        }
    }

    fun retain(): Boolean {
        while (true) {
            val cur = refCount.get()
            if (cur <= 0 || closed.get()) return false
            if (refCount.compareAndSet(cur, cur + 1)) return true
        }
    }

    fun release() {
        val next = refCount.decrementAndGet()
        if (next <= 0 && closed.compareAndSet(false, true)) {
            runCatching { mixChannel?.close() }
            runCatching { mixRaf?.close() }
            runCatching { instChannel.close() }
            runCatching { instRaf.close() }
            if (deleteFilesOnRelease) {
                runCatching { mixPcmFile?.delete() }
                runCatching { instPcmFile.delete() }
                if (deleteEmptyParentDirOnRelease) {
                    runCatching {
                        val parent = instPcmFile.parentFile
                        if (parent != null && parent.isDirectory && parent.listFiles().isNullOrEmpty()) {
                            parent.delete()
                        }
                    }
                }
            }
            _chunkReadySignal.tryEmit(Unit)
        }
    }

    fun isClosed(): Boolean = closed.get()

    fun updateDecodedFrames(frames: Long, completed: Boolean = false) {
        val safeFrames = frames.coerceAtLeast(0L)
        if (completed) {
            _decodedFrames.set(safeFrames)
            _totalFrames.set(safeFrames)
            decodeCompleted = true
            _chunkReadySignal.tryEmit(Unit)
        } else {
            _decodedFrames.updateAndGet { cur -> maxOf(cur, safeFrames) }
            if (safeFrames > _totalFrames.get()) {
                _totalFrames.set(safeFrames)
            }
        }
    }

    fun markAllSeparated() {
        isFullySeparated = true
        _chunkReadySignal.tryEmit(Unit)
    }

    fun markFailed() {
        isFailed = true
        _chunkReadySignal.tryEmit(Unit)
    }

    fun totalChunkCount(): Int {
        val frames = if (decodeCompleted) _totalFrames.get() else _decodedFrames.get()
        if (frames <= 0L) return 0
        return ((frames + chunkStepFrames - 1L) / chunkStepFrames).toInt()
    }

    fun readyChunkCount(): Int {
        val total = totalChunkCount()
        if (isFullySeparated) return total
        val arr = chunkStates
        val limit = minOf(total, arr.length())
        var count = 0
        for (i in 0 until limit) {
            if (arr.get(i) == CHUNK_READY) count++
        }
        return count
    }

    fun snapshotReadyChunks(): List<Int> {
        val arr = chunkStates
        val totalKnown = totalChunkCount()
        val limit = if (totalKnown > 0) minOf(totalKnown, arr.length()) else arr.length()
        val out = ArrayList<Int>()
        for (i in 0 until limit) {
            if (arr.get(i) == CHUNK_READY) out.add(i)
        }
        return out
    }

    private fun ensureCapacity(chunkIndex: Int): AtomicIntegerArray {
        val cur = chunkStates
        if (chunkIndex < cur.length()) return cur
        synchronized(chunkGrowLock) {
            val latest = chunkStates
            if (chunkIndex < latest.length()) return latest
            val newCap = maxOf(chunkIndex + 64, latest.length() * 2)
            val next = AtomicIntegerArray(newCap)
            for (i in 0 until latest.length()) {
                next.set(i, latest.get(i))
            }
            chunkStates = next
            return next
        }
    }

    fun isChunkReady(chunkIndex: Int): Boolean {
        if (chunkIndex < 0) return false
        if (isFullySeparated) return true
        val arr = chunkStates
        return chunkIndex < arr.length() && arr.get(chunkIndex) == CHUNK_READY
    }

    fun tryClaimChunk(chunkIndex: Int): Boolean {
        if (chunkIndex < 0 || closed.get() || isFailed) return false
        val arr = ensureCapacity(chunkIndex)
        return arr.compareAndSet(chunkIndex, CHUNK_PENDING, CHUNK_PROCESSING)
    }

    fun releaseClaim(chunkIndex: Int) {
        val arr = chunkStates
        if (chunkIndex in 0 until arr.length()) {
            arr.compareAndSet(chunkIndex, CHUNK_PROCESSING, CHUNK_PENDING)
        }
    }

    fun markChunkReady(chunkIndex: Int) {
        if (chunkIndex < 0) return
        val arr = ensureCapacity(chunkIndex)
        arr.set(chunkIndex, CHUNK_READY)
        _chunkReadySignal.tryEmit(Unit)
    }

    fun isFrameReady(frameIndex: Long): Boolean {
        if (closed.get() || isFailed || frameIndex < 0L) return false
        val limit = if (decodeCompleted) _totalFrames.get() else _decodedFrames.get()
        if (frameIndex >= limit) return false
        if (isFullySeparated) return true
        val chunkIdx = (frameIndex / chunkStepFrames).toInt()
        return isChunkReady(chunkIdx)
    }

    /**
     * Returns the upper exclusive frame bound of contiguous [CHUNK_READY] frames starting at [frameIndex].
     * Prevents [SessionPcmReader] page caching from spanning across an unready chunk boundary.
     */
    fun maxContiguousReadyEndFrame(frameIndex: Long): Long {
        if (closed.get() || isFailed || frameIndex < 0L) return 0L
        val limit = if (decodeCompleted) _totalFrames.get() else _decodedFrames.get()
        if (frameIndex >= limit) return limit
        if (isFullySeparated) return limit
        val startChunk = (frameIndex / chunkStepFrames).toInt()
        if (!isChunkReady(startChunk)) return 0L
        var c = startChunk + 1
        val maxLookaheadChunk = startChunk + 4
        while (c <= maxLookaheadChunk && isChunkReady(c)) {
            c++
        }
        return minOf(c.toLong() * chunkStepFrames.toLong(), limit)
    }

    fun writeMixBytes(frameOffset: Long, data: ByteArray, byteCount: Int): Boolean {
        if (closed.get() || byteCount <= 0) return false
        val ch = mixChannel ?: return false
        return writeFully(ch, mixDataOffsetBytes + frameOffset * BYTES_PER_FRAME, data, byteCount)
    }

    fun writeInstBytes(frameOffset: Long, data: ByteArray, byteCount: Int): Boolean {
        if (closed.get() || byteCount <= 0) return false
        return writeFully(instChannel, instDataOffsetBytes + frameOffset * BYTES_PER_FRAME, data, byteCount)
    }

    /**
     * Reads up to `dst.remaining()` bytes starting at [frameOffset] into [dst], then flips [dst].
     * Callers are expected to prepare `dst.position()` and `dst.limit()` before invoking.
     */
    fun readMixBytes(frameOffset: Long, dst: ByteBuffer): Int {
        if (closed.get()) return -1
        val ch = mixChannel ?: return -1
        return readFully(ch, mixDataOffsetBytes + frameOffset * BYTES_PER_FRAME, dst)
    }

    /**
     * Reads up to `dst.remaining()` bytes starting at [frameOffset] into [dst], then flips [dst].
     * Callers are expected to prepare `dst.position()` and `dst.limit()` before invoking.
     */
    fun readInstBytes(frameOffset: Long, dst: ByteBuffer): Int {
        if (closed.get()) return -1
        return readFully(instChannel, instDataOffsetBytes + frameOffset * BYTES_PER_FRAME, dst)
    }

    private fun writeFully(channel: FileChannel, filePos: Long, data: ByteArray, byteCount: Int): Boolean {
        return runCatching {
            val safeCount = byteCount.coerceIn(0, data.size)
            if (safeCount <= 0) return true
            val buf = ByteBuffer.wrap(data, 0, safeCount)
            var offset = filePos
            while (buf.hasRemaining()) {
                val written = channel.write(buf, offset)
                if (written <= 0) break
                offset += written
            }
            true
        }.getOrDefault(false)
    }

    private fun readFully(channel: FileChannel, filePos: Long, dst: ByteBuffer): Int {
        return runCatching {
            var offset = filePos
            var total = 0
            while (dst.hasRemaining()) {
                val r = channel.read(dst, offset)
                if (r <= 0) break
                offset += r
                total += r
            }
            dst.flip()
            total
        }.getOrDefault(-1)
    }

    fun createReader(): SessionPcmReader = SessionPcmReader(this)

    companion object {
        const val CHUNK_PENDING = 0
        const val CHUNK_PROCESSING = 1
        const val CHUNK_READY = 2
        const val BYTES_PER_FRAME = 4L
    }
}

/**
 * Single-threaded buffered reader with a 64 KB page cache per stream for zero-allocation
 * real-time lookups inside [KaraokeAudioProcessor].
 */
class SessionPcmReader(private val session: LiveNeuralStemSession) {
    private val instRawBuf = ByteBuffer.allocate(PAGE_BYTES).order(ByteOrder.LITTLE_ENDIAN)
    private var instStartFrame = -1L
    private var instEndFrame = -1L

    private val mixRawBuf = ByteBuffer.allocate(PAGE_BYTES).order(ByteOrder.LITTLE_ENDIAN)
    private var mixStartFrame = -1L
    private var mixEndFrame = -1L

    private val hasMix = session.hasMixTrack
    private var lastPlayheadUpdateFrame = Long.MIN_VALUE

    /**
     * Reads [instL, instR, mixL, mixR] for exact [frameIndex] in `session.sampleRate`.
     * Returns `true` if `inst` (and `mix` if `hasMix`) is ready and populated in [out4],
     * or `false` if this frame is not yet separated / out of range.
     */
    fun readExactFrame(frameIndex: Long, out4: FloatArray): Boolean {
        if (kotlin.math.abs(frameIndex - lastPlayheadUpdateFrame) >= 256L) {
            lastPlayheadUpdateFrame = frameIndex
            session.updatePreferredPlayhead(frameIndex)
        }
        if (!session.isFrameReady(frameIndex)) return false

        if (frameIndex < instStartFrame || frameIndex >= instEndFrame) {
            val chunkIdx = (frameIndex / session.chunkStepFrames.coerceAtLeast(1)).toInt()
            val minFetch = if (chunkIdx > 0 && !session.isChunkReady(chunkIdx - 1)) {
                chunkIdx.toLong() * session.chunkStepFrames.toLong()
            } else {
                0L
            }
            val fetchStart = maxOf(minFetch, (frameIndex - 128L).coerceAtLeast(0L))
            val readyEndBound = session.maxContiguousReadyEndFrame(frameIndex)
            val maxFramesToRead = (readyEndBound - fetchStart).coerceIn(1L, PAGE_FRAMES.toLong()).toInt()
            instRawBuf.clear()
            instRawBuf.limit(maxFramesToRead * 4)
            val bytesRead = session.readInstBytes(fetchStart, instRawBuf)
            if (bytesRead < 4) return false
            instStartFrame = fetchStart
            instEndFrame = minOf(fetchStart + (bytesRead / 4), readyEndBound)
        }
        val instRel = (frameIndex - instStartFrame).toInt()
        if (instRel < 0 || instStartFrame + instRel >= instEndFrame) return false
        val instBytePos = instRel * 4
        out4[0] = instRawBuf.getShort(instBytePos).toFloat() * INV_SHORT
        out4[1] = instRawBuf.getShort(instBytePos + 2).toFloat() * INV_SHORT

        if (hasMix) {
            if (frameIndex < mixStartFrame || frameIndex >= mixEndFrame) {
                val fetchStart = (frameIndex - 128L).coerceAtLeast(0L)
                val mixLimit = if (session.decodeCompleted) session.totalFrames else session.decodedFrames
                val maxFramesToRead = (mixLimit - fetchStart).coerceIn(0L, PAGE_FRAMES.toLong()).toInt()
                if (maxFramesToRead > 0) {
                    mixRawBuf.clear()
                    mixRawBuf.limit(maxFramesToRead * 4)
                    val bytesRead = session.readMixBytes(fetchStart, mixRawBuf)
                    if (bytesRead >= 4) {
                        mixStartFrame = fetchStart
                        mixEndFrame = minOf(fetchStart + (bytesRead / 4), mixLimit)
                    } else {
                        mixStartFrame = -1L
                        mixEndFrame = -1L
                    }
                } else {
                    mixStartFrame = -1L
                    mixEndFrame = -1L
                }
            }
            if (frameIndex in mixStartFrame until mixEndFrame) {
                val mixRel = (frameIndex - mixStartFrame).toInt()
                val mixBytePos = mixRel * 4
                out4[2] = mixRawBuf.getShort(mixBytePos).toFloat() * INV_SHORT
                out4[3] = mixRawBuf.getShort(mixBytePos + 2).toFloat() * INV_SHORT
            } else {
                out4[2] = out4[0]
                out4[3] = out4[1]
            }
        } else {
            out4[2] = Float.NaN
            out4[3] = Float.NaN
        }
        return true
    }

    /**
     * Reads [instL, instR, mixL, mixR] at fractional [posFrames] using linear interpolation.
     */
    fun readInterpolated(posFrames: Double, out4: FloatArray, tmpNext: FloatArray): Boolean {
        val f0 = posFrames.toLong()
        if (!readExactFrame(f0, out4)) return false
        val frac = (posFrames - f0).toFloat()
        if (frac <= 0.0005f) return true
        if (!readExactFrame(f0 + 1L, tmpNext)) return true

        out4[0] += (tmpNext[0] - out4[0]) * frac
        out4[1] += (tmpNext[1] - out4[1]) * frac
        if (!out4[2].isNaN() && !tmpNext[2].isNaN()) {
            out4[2] += (tmpNext[2] - out4[2]) * frac
            out4[3] += (tmpNext[3] - out4[3]) * frac
        }
        return true
    }

    fun invalidatePageCache() {
        instStartFrame = -1L
        instEndFrame = -1L
        mixStartFrame = -1L
        mixEndFrame = -1L
    }

    companion object {
        private const val PAGE_FRAMES = 16_384
        private const val PAGE_BYTES = PAGE_FRAMES * 4
        private const val INV_SHORT = 1f / 32768f

        /**
         * Parses standard RIFF WAV header to locate the `data` chunk byte offset and frame count.
         * Returns `(dataOffsetBytes, totalFrames)` or `(44L, fallbackFrames)` on standard headers.
         */
        fun parseWavDataRange(file: File): Pair<Long, Long> {
            return runCatching {
                RandomAccessFile(file, "r").use { raf ->
                    val len = raf.length()
                    if (len < 44L) return 44L to 0L
                    val hdr = ByteArray(12)
                    raf.readFully(hdr)
                    if (String(hdr, 0, 4, Charsets.US_ASCII) != "RIFF" ||
                        String(hdr, 8, 4, Charsets.US_ASCII) != "WAVE"
                    ) {
                        return 44L to ((len - 44L).coerceAtLeast(0L) / 4L)
                    }
                    var pos = 12L
                    val chunkHdr = ByteArray(8)
                    val bb = ByteBuffer.wrap(chunkHdr).order(ByteOrder.LITTLE_ENDIAN)
                    while (pos + 8L <= len) {
                        raf.seek(pos)
                        raf.readFully(chunkHdr)
                        val id = String(chunkHdr, 0, 4, Charsets.US_ASCII)
                        val chunkSize = bb.getInt(4).toLong() and 0xFFFF_FFFFL
                        val dataStart = pos + 8L
                        if (id == "data") {
                            val avail = minOf(chunkSize, (len - dataStart).coerceAtLeast(0L))
                            return dataStart to (avail / 4L)
                        }
                        pos = dataStart + chunkSize + (chunkSize and 1L)
                    }
                    44L to ((len - 44L).coerceAtLeast(0L) / 4L)
                }
            }.getOrElse {
                44L to ((file.length() - 44L).coerceAtLeast(0L) / 4L)
            }
        }
    }
}
