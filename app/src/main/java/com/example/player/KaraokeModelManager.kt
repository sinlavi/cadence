package com.example.player

import android.content.Context
import com.example.core.model.KaraokeAiModelSpec
import com.example.core.model.KaraokeAiModels
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

@Serializable
data class ResolvedMdxModelConfig(
    val modelId: String,
    val nFft: Int,
    val hopLength: Int,
    val dimF: Int,
    val dimT: Int,
    val compensate: Float,
    val primaryStemIsVocals: Boolean,
    val uvrHash: String = ""
)

sealed interface ModelDownloadStatus {
    data object Idle : ModelDownloadStatus
    data class Downloading(
        val modelId: String,
        val modelName: String,
        val bytesRead: Long,
        val totalBytes: Long,
        val statusLabel: String = "Downloading…"
    ) : ModelDownloadStatus {
        val progress: Float
            get() = if (totalBytes > 0L) (bytesRead.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    }
    data class Error(val modelId: String, val message: String) : ModelDownloadStatus
}

data class DownloadedModelInfo(
    val modelId: String,
    val fileSizeBytes: Long,
    val config: ResolvedMdxModelConfig
)

class KaraokeModelManager(
    private val context: Context,
    private val okHttpClientProvider: () -> OkHttpClient
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val modelsDir: File by lazy {
        File(context.filesDir, "karaoke_models").apply { mkdirs() }
    }

    val stemsDir: File by lazy {
        File(context.cacheDir, "karaoke_stems").apply { mkdirs() }
    }

    private val _downloadedModels = MutableStateFlow<Map<String, DownloadedModelInfo>>(emptyMap())
    val downloadedModels: StateFlow<Map<String, DownloadedModelInfo>> = _downloadedModels.asStateFlow()

    private val _downloadStatus = MutableStateFlow<ModelDownloadStatus>(ModelDownloadStatus.Idle)
    val downloadStatus: StateFlow<ModelDownloadStatus> = _downloadStatus.asStateFlow()

    private val _stemCacheBytes = MutableStateFlow(0L)
    val stemCacheBytes: StateFlow<Long> = _stemCacheBytes.asStateFlow()

    @Volatile
    private var activeDownloadJob: Job? = null

    init {
        scope.launch { refreshInventory() }
    }

    fun modelFileFor(spec: KaraokeAiModelSpec): File = File(modelsDir, spec.fileName)

    private fun metaFileFor(modelId: String): File = File(modelsDir, "$modelId.meta.json")

    fun isModelDownloaded(modelId: String): Boolean = _downloadedModels.value.containsKey(modelId)

    fun getDownloadedModelFile(modelId: String): File? {
        val spec = KaraokeAiModels.byId(modelId)
        val file = modelFileFor(spec)
        return if (file.exists() && file.length() > MIN_VALID_ONNX_BYTES) file else null
    }

    fun getResolvedConfig(spec: KaraokeAiModelSpec): ResolvedMdxModelConfig {
        _downloadedModels.value[spec.id]?.config?.let { return it }
        return readMetaConfig(spec) ?: defaultConfigFor(spec)
    }

    private fun defaultConfigFor(spec: KaraokeAiModelSpec): ResolvedMdxModelConfig =
        ResolvedMdxModelConfig(
            modelId = spec.id,
            nFft = spec.defaultNFft,
            hopLength = spec.defaultHop,
            dimF = spec.defaultDimF,
            dimT = spec.defaultDimT,
            compensate = spec.defaultCompensate,
            primaryStemIsVocals = spec.defaultPrimaryStemIsVocals
        )

    private fun readMetaConfig(spec: KaraokeAiModelSpec): ResolvedMdxModelConfig? {
        val meta = metaFileFor(spec.id)
        if (!meta.exists()) return null
        return runCatching {
            json.decodeFromString<ResolvedMdxModelConfig>(meta.readText())
        }.getOrNull()
    }

    suspend fun refreshInventory() = withContext(Dispatchers.IO) {
        val found = linkedMapOf<String, DownloadedModelInfo>()
        KaraokeAiModels.ALL.forEach { spec ->
            val file = modelFileFor(spec)
            if (file.exists() && file.length() > MIN_VALID_ONNX_BYTES) {
                val cfg = readMetaConfig(spec) ?: defaultConfigFor(spec)
                found[spec.id] = DownloadedModelInfo(
                    modelId = spec.id,
                    fileSizeBytes = file.length(),
                    config = cfg
                )
            }
        }
        _downloadedModels.value = found
        _stemCacheBytes.value = computeStemCacheSizeBytes()
    }

    private fun computeStemCacheSizeBytes(): Long {
        return stemsDir.walkTopDown()
            .filter { it.isFile && !it.name.startsWith("tmp_") && !it.name.endsWith(".tmp") }
            .sumOf { it.length() }
    }

    fun startDownload(
        spec: KaraokeAiModelSpec,
        onComplete: ((Result<DownloadedModelInfo>) -> Unit)? = null
    ) {
        activeDownloadJob?.cancel()
        activeDownloadJob = scope.launch {
            val result = downloadModelBlocking(spec)
            onComplete?.invoke(result)
        }
    }

    fun cancelDownload() {
        activeDownloadJob?.cancel()
        activeDownloadJob = null
        _downloadStatus.value = ModelDownloadStatus.Idle
        // Clean partial temp files
        modelsDir.listFiles()?.filter { it.name.endsWith(".tmp") }?.forEach { it.delete() }
    }

    suspend fun deleteModel(modelId: String) = withContext(Dispatchers.IO) {
        if ((_downloadStatus.value as? ModelDownloadStatus.Downloading)?.modelId == modelId) {
            cancelDownload()
        }
        val spec = KaraokeAiModels.byId(modelId)
        modelFileFor(spec).delete()
        metaFileFor(spec.id).delete()
        // Delete cached stems (completed and partial) produced by this model
        stemsDir.listFiles()?.filter { it.name.contains("_${modelId}") }?.forEach { f ->
            if (f.isDirectory) f.deleteRecursively() else f.delete()
        }
        refreshInventory()
    }

    suspend fun clearStemCache() = withContext(Dispatchers.IO) {
        stemsDir.listFiles()?.forEach { f ->
            if (f.isDirectory) f.deleteRecursively() else f.delete()
        }
        _stemCacheBytes.value = 0L
    }

    fun partialStemDir(trackId: Long, modelId: String): File =
        File(stemsDir, "partial_${trackId}_${modelId}")

    fun deletePartialStemDir(trackId: Long, modelId: String) {
        runCatching { partialStemDir(trackId, modelId).deleteRecursively() }
    }

    fun refreshStemCacheBytes() {
        _stemCacheBytes.value = computeStemCacheSizeBytes()
    }

    fun findCachedStemFile(trackId: Long, modelId: String, reductionBucket: Int = PURE_STEM_BUCKET): File? {
        val candidates = listOf(
            File(stemsDir, "stem_${trackId}_${modelId}_${PURE_STEM_BUCKET}.m4a"),
            File(stemsDir, "stem_${trackId}_${modelId}_${PURE_STEM_BUCKET}.wav"),
            File(stemsDir, "stem_${trackId}_${modelId}_${reductionBucket}.m4a"),
            File(stemsDir, "stem_${trackId}_${modelId}_${reductionBucket}.wav")
        ).distinct()
        return candidates.firstOrNull { it.exists() && it.length() > 8_192L }
    }

    fun targetPureStemFile(trackId: Long, modelId: String, ext: String): File =
        targetStemFile(trackId, modelId, PURE_STEM_BUCKET, ext)

    fun targetStemFile(trackId: Long, modelId: String, reductionBucket: Int, ext: String): File =
        File(stemsDir, "stem_${trackId}_${modelId}_${reductionBucket}.$ext")

    fun cleanupStaleTempFiles(activeFiles: Set<File> = emptySet()) {
        val activePaths = activeFiles.mapTo(HashSet()) { it.absolutePath }
        stemsDir.listFiles()?.forEach { f ->
            if ((f.name.startsWith("tmp_") || f.name.endsWith(".tmp")) && f.absolutePath !in activePaths) {
                if (f.isDirectory) f.deleteRecursively() else f.delete()
            }
        }
    }

    suspend fun pruneStemCacheIfNeeded(
        maxBytes: Long = MAX_STEM_CACHE_BYTES,
        protectedDir: File? = null
    ) = withContext(Dispatchers.IO) {
        val entries = stemsDir.listFiles()
            ?.filter { entry ->
                !entry.name.startsWith("tmp_") &&
                    !entry.name.endsWith(".tmp") &&
                    (protectedDir == null || entry.absolutePath != protectedDir.absolutePath)
            }
            .orEmpty()
        fun entrySize(f: File): Long =
            if (f.isDirectory) f.walkTopDown().filter { it.isFile }.sumOf { it.length() } else f.length()

        var total = computeStemCacheSizeBytes()
        if (total > maxBytes) {
            val sorted = entries.sortedBy { it.lastModified() }
            for (entry in sorted) {
                if (total <= (maxBytes * 3L) / 4L) break
                val len = entrySize(entry)
                val deleted = if (entry.isDirectory) entry.deleteRecursively() else entry.delete()
                if (deleted) {
                    total -= len
                }
            }
        }
        _stemCacheBytes.value = computeStemCacheSizeBytes()
    }

    private suspend fun downloadModelBlocking(spec: KaraokeAiModelSpec): Result<DownloadedModelInfo> {
        val destFile = modelFileFor(spec)
        val tmpFile = File(modelsDir, "${spec.fileName}.tmp")
        val client = okHttpClientProvider().newBuilder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        val urls = listOf(spec.primaryUrl, spec.fallbackUrl).distinct()
        var lastError: Throwable? = null

        for (url in urls) {
            try {
                coroutineContext.ensureActive()
                _downloadStatus.value = ModelDownloadStatus.Downloading(
                    modelId = spec.id,
                    modelName = spec.displayName,
                    bytesRead = 0L,
                    totalBytes = spec.approxSizeMb.toLong() * 1024L * 1024L,
                    statusLabel = "Connecting…"
                )

                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "CadenceMusicPlayer/1.0")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code} downloading model")
                    }
                    val body = response.body ?: throw IllegalStateException("Empty download response")
                    val contentLength = body.contentLength().takeIf { it > 0L }
                        ?: (spec.approxSizeMb.toLong() * 1024L * 1024L)
                    val contentType = response.header("Content-Type").orEmpty().lowercase()
                    if (contentType.contains("text/html")) {
                        throw IllegalStateException("Server returned HTML instead of ONNX model")
                    }

                    tmpFile.delete()
                    var downloaded = 0L
                    var lastEmitAt = 0L
                    val buf = ByteArray(64 * 1024)
                    body.byteStream().use { inp ->
                        FileOutputStream(tmpFile).use { out ->
                            while (true) {
                                coroutineContext.ensureActive()
                                val read = inp.read(buf)
                                if (read < 0) break
                                if (downloaded == 0L && read >= 16) {
                                    val head = String(buf, 0, minOf(read, 16), Charsets.US_ASCII)
                                    if (head.trimStart().startsWith("<html", ignoreCase = true) ||
                                        head.trimStart().startsWith("<!DOCTYPE", ignoreCase = true)
                                    ) {
                                        throw IllegalStateException("Downloaded payload is HTML, not ONNX binary")
                                    }
                                }
                                out.write(buf, 0, read)
                                downloaded += read
                                val now = System.currentTimeMillis()
                                if (now - lastEmitAt >= 180L) {
                                    lastEmitAt = now
                                    _downloadStatus.value = ModelDownloadStatus.Downloading(
                                        modelId = spec.id,
                                        modelName = spec.displayName,
                                        bytesRead = downloaded,
                                        totalBytes = contentLength,
                                        statusLabel = "Downloading…"
                                    )
                                }
                            }
                            out.flush()
                        }
                    }

                    if (tmpFile.length() < MIN_VALID_ONNX_BYTES) {
                        throw IllegalStateException("Downloaded model is incomplete (${tmpFile.length()} bytes)")
                    }

                    _downloadStatus.value = ModelDownloadStatus.Downloading(
                        modelId = spec.id,
                        modelName = spec.displayName,
                        bytesRead = tmpFile.length(),
                        totalBytes = tmpFile.length(),
                        statusLabel = "Verifying ONNX architecture…"
                    )

                    val resolvedConfig = resolveModelMetadataFromUvr(client, spec, tmpFile)
                    if (destFile.exists()) destFile.delete()
                    if (!tmpFile.renameTo(destFile)) {
                        tmpFile.copyTo(destFile, overwrite = true)
                        tmpFile.delete()
                    }
                    metaFileFor(spec.id).writeText(json.encodeToString(resolvedConfig))
                    refreshInventory()
                    _downloadStatus.value = ModelDownloadStatus.Idle
                    val info = DownloadedModelInfo(
                        modelId = spec.id,
                        fileSizeBytes = destFile.length(),
                        config = resolvedConfig
                    )
                    return Result.success(info)
                }
            } catch (ce: CancellationException) {
                tmpFile.delete()
                _downloadStatus.value = ModelDownloadStatus.Idle
                throw ce
            } catch (t: Throwable) {
                tmpFile.delete()
                lastError = t
            }
        }

        val errMsg = lastError?.localizedMessage ?: "Failed to download model."
        _downloadStatus.value = ModelDownloadStatus.Error(spec.id, errMsg)
        return Result.failure(lastError ?: IllegalStateException(errMsg))
    }

    private fun resolveModelMetadataFromUvr(
        client: OkHttpClient,
        spec: KaraokeAiModelSpec,
        onnxFile: File
    ): ResolvedMdxModelConfig {
        val base = defaultConfigFor(spec)
        val uvrHash = computeUvrLast10MbMd5(onnxFile)
        if (uvrHash.isBlank()) return base

        val metadataUrls = listOf(
            "https://raw.githubusercontent.com/TRvlvr/application_data/main/mdx_model_data/model_data_new.json",
            "https://raw.githubusercontent.com/TRvlvr/application_data/main/mdx_model_data/model_data.json"
        )
        for (metaUrl in metadataUrls) {
            val parsed = runCatching {
                val req = Request.Builder().url(metaUrl).build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val raw = resp.body?.string() ?: return@use null
                    val root = json.parseToJsonElement(raw).jsonObject
                    val entry = root[uvrHash]?.jsonObject ?: return@use null
                    parseUvrEntry(spec, entry, uvrHash, base)
                }
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return base.copy(uvrHash = uvrHash)
    }

    internal fun parseUvrEntry(
        spec: KaraokeAiModelSpec,
        entry: JsonObject,
        uvrHash: String,
        fallback: ResolvedMdxModelConfig
    ): ResolvedMdxModelConfig {
        val nFft = entry["mdx_n_fft_scale_set"]?.jsonPrimitive?.intOrNull ?: fallback.nFft
        val dimF = entry["mdx_dim_f_set"]?.jsonPrimitive?.intOrNull ?: fallback.dimF
        val dimTExp = entry["mdx_dim_t_set"]?.jsonPrimitive?.intOrNull
        val dimT = if (dimTExp != null && dimTExp in 6..11) (1 shl dimTExp) else fallback.dimT
        val compensate = entry["compensate"]?.jsonPrimitive?.floatOrNull ?: fallback.compensate
        val stem = entry["primary_stem"]?.jsonPrimitive?.content.orEmpty()
        val isVocals = when {
            stem.equals("Vocals", ignoreCase = true) -> true
            stem.equals("Instrumental", ignoreCase = true) -> false
            else -> fallback.primaryStemIsVocals
        }
        return ResolvedMdxModelConfig(
            modelId = spec.id,
            nFft = nFft,
            hopLength = 1024,
            dimF = dimF,
            dimT = dimT,
            compensate = compensate,
            primaryStemIsVocals = isVocals,
            uvrHash = uvrHash
        )
    }

    companion object {
        const val PURE_STEM_BUCKET = 100
        private const val MIN_VALID_ONNX_BYTES = 1_000_000L
        private const val MAX_STEM_CACHE_BYTES = 250L * 1024L * 1024L
        private const val UVR_HASH_TAIL_BYTES = 10_000L * 1024L

        /**
         * Computes the standard Ultimate Vocal Remover MD5 hash of the final 10,000 KiB
         * of an ONNX model file for parameter lookup against `model_data_new.json`.
         */
        fun computeUvrLast10MbMd5(file: File): String {
            return runCatching {
                val md = MessageDigest.getInstance("MD5")
                val len = file.length()
                val startOffset = (len - UVR_HASH_TAIL_BYTES).coerceAtLeast(0L)
                RandomAccessFile(file, "r").use { raf ->
                    raf.seek(startOffset)
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val read = raf.read(buf)
                        if (read < 0) break
                        md.update(buf, 0, read)
                    }
                }
                md.digest().joinToString("") { "%02x".format(it) }
            }.getOrDefault("")
        }
    }
}
