package com.example.data.tagger

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileDescriptor
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext

object AudioSnippetTrimmer {

    private inline fun withSeekableOutputFd(
        context: Context,
        destUri: Uri,
        block: (FileDescriptor) -> Long
    ): Long {
        val directPfd = runCatching { context.contentResolver.openFileDescriptor(destUri, "rw") }.getOrNull()
        if (directPfd != null) {
            return directPfd.use { descriptor -> block(descriptor.fileDescriptor) }
        }
        val tempFile = File.createTempFile("cadence_mux_", ".tmp", context.cacheDir)
        try {
            val result = ParcelFileDescriptor.open(
                tempFile,
                ParcelFileDescriptor.MODE_CREATE or
                    ParcelFileDescriptor.MODE_TRUNCATE or
                    ParcelFileDescriptor.MODE_READ_WRITE
            ).use { tempPfd ->
                block(tempPfd.fileDescriptor)
            }
            val outStream = runCatching { context.contentResolver.openOutputStream(destUri, "wt") }.getOrNull()
                ?: context.contentResolver.openOutputStream(destUri, "w")
                ?: error("Unable to open destination output stream")
            outStream.use { out ->
                FileInputStream(tempFile).use { input ->
                    input.copyTo(out, bufferSize = 64 * 1024)
                }
                out.flush()
            }
            return result
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    /**
     * Parses ID3v2 header size at the start of an MP3 stream (10 bytes: "ID3", ver(2), flags(1), synchsafe size(4)).
     * Returns total bytes to skip (10 + tagSize + optional 10-byte footer), or 0 if no ID3v2 header.
     */
    internal fun computeId3v2HeaderBytes(header10: ByteArray): Int {
        if (header10.size < 10) return 0
        if (header10[0] != 'I'.code.toByte() || header10[1] != 'D'.code.toByte() || header10[2] != '3'.code.toByte()) {
            return 0
        }
        val flags = header10[5].toInt() and 0xFF
        val footerSize = if ((flags and 0x10) != 0) 10 else 0
        val b0 = header10[6].toInt() and 0x7F
        val b1 = header10[7].toInt() and 0x7F
        val b2 = header10[8].toInt() and 0x7F
        val b3 = header10[9].toInt() and 0x7F
        val tagSize = (b0 shl 21) or (b1 shl 14) or (b2 shl 7) or b3
        return 10 + tagSize + footerSize
    }

    /**
     * Strips trailing 128-byte ID3v1 tag ("TAG...") from an in-memory MP3 byte array if present.
     */
    internal fun trimTrailingId3v1Length(bytes: ByteArray, length: Int = bytes.size): Int {
        if (length >= 128 &&
            bytes[length - 128] == 'T'.code.toByte() &&
            bytes[length - 127] == 'A'.code.toByte() &&
            bytes[length - 126] == 'G'.code.toByte()
        ) {
            return length - 128
        }
        return length
    }

    suspend fun trimToUri(
        context: Context,
        sourceUri: Uri,
        destUri: Uri,
        startMs: Long,
        endMs: Long
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            require(endMs > startMs) { "End time must be after start time" }
            val extractor = MediaExtractor()
            try {
                extractor.setDataSource(context, sourceUri, null)
                var audioTrackIndex = -1
                var audioFormat: MediaFormat? = null
                for (i in 0 until extractor.trackCount) {
                    val fmt = extractor.getTrackFormat(i)
                    val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                    if (mime.startsWith("audio/")) {
                        audioTrackIndex = i
                        audioFormat = fmt
                        break
                    }
                }
                require(audioTrackIndex >= 0 && audioFormat != null) { "No audio stream found in source file" }
                extractor.selectTrack(audioTrackIndex)

                val mime = audioFormat.getString(MediaFormat.KEY_MIME).orEmpty()
                val startUs = startMs.coerceAtLeast(0L) * 1000L
                val endUs = endMs * 1000L
                extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

                withSeekableOutputFd(context, destUri) { fd ->
                    if (mime == MediaFormat.MIMETYPE_AUDIO_MPEG) {
                        // Direct MPEG audio frame copy works reliably across Android 7-16 without MediaMuxer MP3 restrictions.
                        FileOutputStream(fd).use { fos ->
                            val buf = ByteBuffer.allocate(256 * 1024)
                            val chunk = ByteArray(256 * 1024)
                            var totalBytes = 0L
                            while (true) {
                                buf.clear()
                                val sampleSize = extractor.readSampleData(buf, 0)
                                if (sampleSize < 0) break
                                val pts = extractor.sampleTime
                                if (pts > endUs) break
                                if (pts >= startUs - 30_000L) {
                                    buf.position(0)
                                    buf.get(chunk, 0, sampleSize)
                                    fos.write(chunk, 0, sampleSize)
                                    totalBytes += sampleSize
                                }
                                extractor.advance()
                            }
                            fos.flush()
                            require(totalBytes > 0L) { "No audio frames found in selected range" }
                            totalBytes
                        }
                    } else {
                        val muxer = MediaMuxer(fd, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                        var started = false
                        var totalBytes = 0L
                        try {
                            val dstTrack = muxer.addTrack(audioFormat)
                            muxer.start()
                            started = true
                            val buf = ByteBuffer.allocate(256 * 1024)
                            val info = MediaCodec.BufferInfo()
                            var firstPtsUs: Long? = null
                            while (true) {
                                buf.clear()
                                val sampleSize = extractor.readSampleData(buf, 0)
                                if (sampleSize < 0) break
                                val pts = extractor.sampleTime
                                if (pts > endUs) break
                                if (pts >= startUs - 30_000L) {
                                    if (firstPtsUs == null) firstPtsUs = pts
                                    info.offset = 0
                                    info.size = sampleSize
                                    info.presentationTimeUs = (pts - (firstPtsUs ?: pts)).coerceAtLeast(0L)
                                    info.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                                        MediaCodec.BUFFER_FLAG_KEY_FRAME
                                    } else {
                                        0
                                    }
                                    muxer.writeSampleData(dstTrack, buf, info)
                                    totalBytes += sampleSize
                                }
                                extractor.advance()
                            }
                            require(totalBytes > 0L) { "No audio samples found in selected range" }
                            totalBytes
                        } finally {
                            if (started) {
                                runCatching { muxer.stop() }
                            }
                            runCatching { muxer.release() }
                        }
                    }
                }
            } finally {
                runCatching { extractor.release() }
            }
        }
    }

    private data class TrackStreamMeta(
        val uri: Uri,
        val trackIndex: Int,
        val format: MediaFormat,
        val mime: String,
        val sampleRate: Int,
        val channelCount: Int
    )

    private fun inspectTrackAudioStream(context: Context, uri: Uri): TrackStreamMeta {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, uri, null)
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    val sr = if (fmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE) else 44100
                    val ch = if (fmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else 2
                    return TrackStreamMeta(uri, i, fmt, mime, sr, ch)
                }
            }
            error("No audio stream found in $uri")
        } finally {
            runCatching { extractor.release() }
        }
    }

    suspend fun mergeTracksToUri(
        context: Context,
        sourceUris: List<Uri>,
        destUri: Uri,
        onProgress: (completedTracks: Int, totalTracks: Int) -> Unit = { _, _ -> }
    ): Result<Long> = withContext(Dispatchers.IO) {
        val checkActive: () -> Unit = { coroutineContext.ensureActive() }
        try {
            require(sourceUris.size >= 2) { "Select at least 2 tracks to merge." }
            checkActive()
            val metas = sourceUris.map {
                checkActive()
                inspectTrackAudioStream(context, it)
            }

            val allMp3 = metas.all { it.mime == MediaFormat.MIMETYPE_AUDIO_MPEG }
            val resultBytes = if (allMp3) {
                mergeMp3StreamsLossless(context, sourceUris, destUri, onProgress, checkActive)
            } else {
                val first = metas.first()
                val allUniformAac = metas.all {
                    it.mime == MediaFormat.MIMETYPE_AUDIO_AAC &&
                        it.sampleRate == first.sampleRate &&
                        it.channelCount == first.channelCount
                }
                if (allUniformAac) {
                    val muxAttempt = runCatching {
                        mergeUniformAacMuxer(context, metas, destUri, onProgress, checkActive)
                    }
                    if (muxAttempt.exceptionOrNull() is CancellationException) {
                        throw muxAttempt.exceptionOrNull()!!
                    }
                    if (muxAttempt.isSuccess) {
                        muxAttempt.getOrThrow()
                    } else {
                        mergeViaTranscodeToM4a(context, metas, destUri, onProgress, checkActive)
                    }
                } else {
                    mergeViaTranscodeToM4a(context, metas, destUri, onProgress, checkActive)
                }
            }
            Result.success(resultBytes)
        } catch (ce: CancellationException) {
            cleanupPartialDestUri(context, destUri)
            throw ce
        } catch (t: Throwable) {
            cleanupPartialDestUri(context, destUri)
            Result.failure(t)
        }
    }

    fun cleanupPartialDestUri(context: Context, destUri: Uri) {
        runCatching {
            androidx.documentfile.provider.DocumentFile.fromSingleUri(context, destUri)?.delete()
        }
        runCatching {
            context.contentResolver.delete(destUri, null, null)
        }
    }

    private fun mergeMp3StreamsLossless(
        context: Context,
        sourceUris: List<Uri>,
        destUri: Uri,
        onProgress: (Int, Int) -> Unit,
        checkActive: () -> Unit
    ): Long {
        val pfd = context.contentResolver.openFileDescriptor(destUri, "w")
            ?: error("Unable to open destination file")
        var totalWritten = 0L
        pfd.use { descriptor ->
            FileOutputStream(descriptor.fileDescriptor).use { fos ->
                sourceUris.forEachIndexed { idx, uri ->
                    checkActive()
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        totalWritten += writeMp3AudioPayload(input, fos, checkActive)
                    } ?: error("Unable to read track ${idx + 1}")
                    onProgress(idx + 1, sourceUris.size)
                }
                fos.flush()
            }
        }
        require(totalWritten > 0L) { "Merged MP3 output was empty" }
        return totalWritten
    }

    private fun writeMp3AudioPayload(
        input: InputStream,
        fos: FileOutputStream,
        checkActive: () -> Unit
    ): Long {
        val header = ByteArray(10)
        val headerRead = readFullyUpTo(input, header, 10)
        if (headerRead <= 0) return 0L

        val id3v2Bytes = if (headerRead == 10) computeId3v2HeaderBytes(header) else 0
        val tailHold = ByteArray(128)
        var tailHoldLen = 0
        var written = 0L

        fun emitBytesWithTrailerHold(data: ByteArray, len: Int) {
            if (len <= 0) return
            if (tailHoldLen + len <= 128) {
                System.arraycopy(data, 0, tailHold, tailHoldLen, len)
                tailHoldLen += len
            } else {
                val totalAvail = tailHoldLen + len
                val flushCount = totalAvail - 128
                if (flushCount <= tailHoldLen) {
                    fos.write(tailHold, 0, flushCount)
                    written += flushCount
                    val remainHold = tailHoldLen - flushCount
                    if (remainHold > 0) System.arraycopy(tailHold, flushCount, tailHold, 0, remainHold)
                    System.arraycopy(data, 0, tailHold, remainHold, len)
                    tailHoldLen = 128
                } else {
                    if (tailHoldLen > 0) {
                        fos.write(tailHold, 0, tailHoldLen)
                        written += tailHoldLen
                    }
                    val fromData = flushCount - tailHoldLen
                    fos.write(data, 0, fromData)
                    written += fromData
                    val keepFromData = len - fromData
                    System.arraycopy(data, fromData, tailHold, 0, keepFromData)
                    tailHoldLen = keepFromData
                }
            }
        }

        if (id3v2Bytes == 0) {
            emitBytesWithTrailerHold(header, headerRead)
        } else {
            var toSkip = (id3v2Bytes - 10).toLong()
            while (toSkip > 0L) {
                checkActive()
                val skipped = input.skip(toSkip)
                if (skipped > 0L) {
                    toSkip -= skipped
                } else {
                    if (input.read() < 0) break
                    toSkip--
                }
            }
        }

        val buf = ByteArray(64 * 1024)
        while (true) {
            checkActive()
            val n = input.read(buf)
            if (n <= 0) break
            emitBytesWithTrailerHold(buf, n)
        }

        val finalTail = trimTrailingId3v1Length(tailHold, tailHoldLen)
        if (finalTail > 0) {
            fos.write(tailHold, 0, finalTail)
            written += finalTail
        }
        return written
    }

    private fun readFullyUpTo(input: InputStream, dest: ByteArray, count: Int): Int {
        var offset = 0
        while (offset < count) {
            val r = input.read(dest, offset, count - offset)
            if (r < 0) break
            offset += r
        }
        return offset
    }

    private fun mergeUniformAacMuxer(
        context: Context,
        metas: List<TrackStreamMeta>,
        destUri: Uri,
        onProgress: (Int, Int) -> Unit,
        checkActive: () -> Unit
    ): Long {
        return withSeekableOutputFd(context, destUri) { fd ->
            val muxer = MediaMuxer(fd, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var started = false
            var totalBytes = 0L
            try {
                val dstTrack = muxer.addTrack(metas.first().format)
                muxer.start()
                started = true

                val buf = ByteBuffer.allocate(256 * 1024)
                val info = MediaCodec.BufferInfo()
                var timelineOffsetUs = 0L
                val frameDurationFallbackUs = ((1024.0 / metas.first().sampleRate.coerceAtLeast(8000)) * 1_000_000.0).toLong()

                metas.forEachIndexed { idx, meta ->
                    checkActive()
                    val extractor = MediaExtractor()
                    try {
                        extractor.setDataSource(context, meta.uri, null)
                        extractor.selectTrack(meta.trackIndex)
                        var firstPtsUs: Long? = null
                        var lastWrittenPtsUs = timelineOffsetUs
                        var prevRawPtsUs: Long? = null
                        var lastStepUs = frameDurationFallbackUs

                        while (true) {
                            checkActive()
                            buf.clear()
                            val sampleSize = extractor.readSampleData(buf, 0)
                            if (sampleSize < 0) break
                            val rawPts = extractor.sampleTime.coerceAtLeast(0L)
                            if (firstPtsUs == null) firstPtsUs = rawPts
                            if (prevRawPtsUs != null && rawPts > prevRawPtsUs) {
                                lastStepUs = (rawPts - prevRawPtsUs).coerceIn(2_000L, 200_000L)
                            }
                            prevRawPtsUs = rawPts

                            val relPts = (rawPts - (firstPtsUs ?: rawPts)).coerceAtLeast(0L)
                            val outPts = (timelineOffsetUs + relPts).coerceAtLeast(
                                if (totalBytes == 0L) 0L else lastWrittenPtsUs + 1L
                            )
                            lastWrittenPtsUs = outPts

                            info.offset = 0
                            info.size = sampleSize
                            info.presentationTimeUs = outPts
                            info.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                                MediaCodec.BUFFER_FLAG_KEY_FRAME
                            } else {
                                0
                            }
                            muxer.writeSampleData(dstTrack, buf, info)
                            totalBytes += sampleSize
                            extractor.advance()
                        }
                        timelineOffsetUs = lastWrittenPtsUs + lastStepUs
                    } finally {
                        runCatching { extractor.release() }
                    }
                    onProgress(idx + 1, metas.size)
                }
                require(totalBytes > 0L) { "No audio frames written" }
                totalBytes
            } finally {
                if (started) runCatching { muxer.stop() }
                runCatching { muxer.release() }
            }
        }
    }

    private fun mergeViaTranscodeToM4a(
        context: Context,
        metas: List<TrackStreamMeta>,
        destUri: Uri,
        onProgress: (Int, Int) -> Unit,
        checkActive: () -> Unit
    ): Long {
        val targetSampleRate = 44100
        val targetChannels = 2
        val targetBitrate = 192_000

        val encFormat = MediaFormat.createAudioFormat(
            MediaFormat.MIMETYPE_AUDIO_AAC,
            targetSampleRate,
            targetChannels
        ).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, targetBitrate)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 64 * 1024)
        }

        return withSeekableOutputFd(context, destUri) { fd ->
            val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            val muxer = MediaMuxer(fd, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var encoderStarted = false
            var muxerStarted = false
            var muxerTrack = -1
            var totalBytes = 0L
            var totalSamplesEncoded = 0L
            val encInfo = MediaCodec.BufferInfo()

            fun drainEncoder(endOfStream: Boolean) {
                while (true) {
                    val outIdx = encoder.dequeueOutputBuffer(encInfo, if (endOfStream) 10_000L else 0L)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!endOfStream) break
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                muxerTrack = muxer.addTrack(encoder.outputFormat)
                                muxer.start()
                                muxerStarted = true
                            }
                        }
                        outIdx >= 0 -> {
                            val outBuf = encoder.getOutputBuffer(outIdx)
                            if (outBuf != null && (encInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && encInfo.size > 0 && muxerStarted) {
                                outBuf.position(encInfo.offset)
                                outBuf.limit(encInfo.offset + encInfo.size)
                                muxer.writeSampleData(muxerTrack, outBuf, encInfo)
                                totalBytes += encInfo.size
                            }
                            val eos = (encInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                            encoder.releaseOutputBuffer(outIdx, false)
                            if (eos) break
                        }
                    }
                }
            }

            fun feedPcmToEncoder(pcmBytes: ByteArray) {
                var offset = 0
                while (offset < pcmBytes.size) {
                    val inIdx = encoder.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = encoder.getInputBuffer(inIdx) ?: break
                        inBuf.clear()
                        val chunkSize = minOf(inBuf.remaining(), pcmBytes.size - offset)
                        inBuf.put(pcmBytes, offset, chunkSize)
                        val ptsUs = (totalSamplesEncoded * 1_000_000L) / targetSampleRate
                        val framesInChunk = chunkSize / (targetChannels * 2)
                        totalSamplesEncoded += framesInChunk
                        encoder.queueInputBuffer(inIdx, 0, chunkSize, ptsUs, 0)
                        offset += chunkSize
                    }
                    drainEncoder(false)
                }
            }

            try {
                encoder.configure(encFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                encoder.start()
                encoderStarted = true

                metas.forEachIndexed { idx, meta ->
                    checkActive()
                    decodeTrackToStereo44kPcm(context, meta, checkActive) { pcmChunk ->
                        checkActive()
                        feedPcmToEncoder(pcmChunk)
                    }
                    onProgress(idx + 1, metas.size)
                }

                // Signal end of stream to encoder
                var eosQueued = false
                while (!eosQueued) {
                    checkActive()
                    val inIdx = encoder.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val ptsUs = (totalSamplesEncoded * 1_000_000L) / targetSampleRate
                        encoder.queueInputBuffer(inIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        eosQueued = true
                    } else {
                        drainEncoder(false)
                    }
                }
                drainEncoder(true)
                require(totalBytes > 0L) { "Encoded merged audio was empty" }
                totalBytes
            } finally {
                if (encoderStarted) runCatching { encoder.stop() }
                runCatching { encoder.release() }
                if (muxerStarted) runCatching { muxer.stop() }
                runCatching { muxer.release() }
            }
        }
    }

    private fun decodeTrackToStereo44kPcm(
        context: Context,
        meta: TrackStreamMeta,
        checkActive: () -> Unit,
        onPcmChunk: (ByteArray) -> Unit
    ) {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        var decoderStarted = false
        try {
            extractor.setDataSource(context, meta.uri, null)
            extractor.selectTrack(meta.trackIndex)
            val dec = MediaCodec.createDecoderByType(meta.mime)
            decoder = dec
            dec.configure(meta.format, null, null, 0)
            dec.start()
            decoderStarted = true

            var srcSampleRate = meta.sampleRate
            var srcChannels = meta.channelCount
            var inputDone = false
            var outputDone = false
            val decInfo = MediaCodec.BufferInfo()

            while (!outputDone) {
                checkActive()
                if (!inputDone) {
                    val inIdx = dec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = dec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                dec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                dec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = dec.dequeueOutputBuffer(decInfo, 10_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = dec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            srcSampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            srcChannels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = dec.getOutputBuffer(outIdx)
                        if (outBuf != null && decInfo.size > 0) {
                            outBuf.position(decInfo.offset)
                            outBuf.limit(decInfo.offset + decInfo.size)
                            val raw = ByteArray(decInfo.size)
                            outBuf.get(raw)
                            val normalized = normalizePcm16ToStereo44k(raw, srcSampleRate, srcChannels)
                            if (normalized.isNotEmpty()) {
                                onPcmChunk(normalized)
                            }
                        }
                        if ((decInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                        dec.releaseOutputBuffer(outIdx, false)
                    }
                }
            }
        } finally {
            if (decoderStarted) runCatching { decoder?.stop() }
            runCatching { decoder?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun normalizePcm16ToStereo44k(
        rawBytes: ByteArray,
        srcSampleRate: Int,
        srcChannels: Int
    ): ByteArray {
        val ch = srcChannels.coerceAtLeast(1)
        val sr = srcSampleRate.coerceAtLeast(8000)
        val totalSrcFrames = rawBytes.size / (ch * 2)
        if (totalSrcFrames <= 0) return ByteArray(0)

        val shortBuf = ByteBuffer.wrap(rawBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        if (sr == 44100 && ch == 2) {
            return rawBytes
        }

        val dstFrames = if (sr == 44100) {
            totalSrcFrames
        } else {
            ((totalSrcFrames.toLong() * 44100L) / sr).toInt().coerceAtLeast(1)
        }
        val out = ByteArrayOutputStream(dstFrames * 4)
        val outFrame = ByteArray(4)

        for (i in 0 until dstFrames) {
            val srcPos = if (sr == 44100) i.toDouble() else (i.toDouble() * sr) / 44100.0
            val f0 = srcPos.toInt().coerceIn(0, totalSrcFrames - 1)
            val f1 = (f0 + 1).coerceIn(0, totalSrcFrames - 1)
            val frac = srcPos - f0

            val l0 = shortBuf.get(f0 * ch).toDouble()
            val r0 = if (ch >= 2) shortBuf.get(f0 * ch + 1).toDouble() else l0
            val l1 = shortBuf.get(f1 * ch).toDouble()
            val r1 = if (ch >= 2) shortBuf.get(f1 * ch + 1).toDouble() else l1

            val left = (l0 + (l1 - l0) * frac).toInt().coerceIn(-32768, 32767)
            val right = (r0 + (r1 - r0) * frac).toInt().coerceIn(-32768, 32767)

            outFrame[0] = (left and 0xFF).toByte()
            outFrame[1] = ((left ushr 8) and 0xFF).toByte()
            outFrame[2] = (right and 0xFF).toByte()
            outFrame[3] = ((right ushr 8) and 0xFF).toByte()
            out.write(outFrame)
        }
        return out.toByteArray()
    }
}
