package com.example.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

data class GitHubReleaseAsset(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long
)

data class GitHubReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseName: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val publishedAt: String,
    val apkAssets: List<GitHubReleaseAsset>
)

sealed interface GitHubUpdateState {
    data object Idle : GitHubUpdateState
    data object Checking : GitHubUpdateState
    data class UpToDate(
        val currentVersion: String,
        val latestVersion: String,
        val checkedAtMs: Long
    ) : GitHubUpdateState

    data class UpdateAvailable(
        val currentVersion: String,
        val release: GitHubReleaseInfo,
        val selectedAsset: GitHubReleaseAsset?
    ) : GitHubUpdateState

    data class Downloading(
        val release: GitHubReleaseInfo,
        val asset: GitHubReleaseAsset,
        val progressFraction: Float,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : GitHubUpdateState

    data class ReadyToInstall(
        val release: GitHubReleaseInfo,
        val apkFile: File
    ) : GitHubUpdateState

    data class PermissionRequired(
        val release: GitHubReleaseInfo,
        val apkFile: File
    ) : GitHubUpdateState

    data class Error(
        val message: String,
        val release: GitHubReleaseInfo? = null
    ) : GitHubUpdateState
}

class GitHubUpdateManager(
    private val context: Context,
    private val okHttpClientProvider: () -> OkHttpClient
) {
    private val _state = MutableStateFlow<GitHubUpdateState>(GitHubUpdateState.Idle)
    val state: StateFlow<GitHubUpdateState> = _state.asStateFlow()

    suspend fun checkForUpdates(): GitHubUpdateState = withContext(Dispatchers.IO) {
        _state.value = GitHubUpdateState.Checking
        val currentVersion = BuildConfig.VERSION_NAME
        val result = runCatching {
            val request = Request.Builder()
                .url(GITHUB_LATEST_RELEASE_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "Cadence-Android-Updater/${BuildConfig.VERSION_NAME}")
                .build()
            okHttpClientProvider().newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val hint = runCatching {
                        Json.parseToJsonElement(body).jsonObject["message"]?.jsonPrimitive?.contentOrNull
                    }.getOrNull().orEmpty()
                    val msg = if (response.code == 404) {
                        "No published GitHub release found yet on $GITHUB_REPO_SLUG."
                    } else {
                        "GitHub check failed (HTTP ${response.code})${if (hint.isNotBlank()) ": $hint" else ""}."
                    }
                    throw IllegalStateException(msg)
                }
                parseLatestReleaseJson(body) ?: throw IllegalStateException("GitHub returned an invalid release payload.")
            }
        }
        val next = result.fold(
            onSuccess = { release ->
                val remoteVersion = release.versionName.ifBlank { release.tagName }
                if (isRemoteVersionNewer(remoteVersion, currentVersion)) {
                    val asset = selectBestApkAsset(
                        assets = release.apkAssets,
                        supportedAbis = Build.SUPPORTED_ABIS?.toList().orEmpty()
                    )
                    GitHubUpdateState.UpdateAvailable(
                        currentVersion = currentVersion,
                        release = release,
                        selectedAsset = asset
                    )
                } else {
                    GitHubUpdateState.UpToDate(
                        currentVersion = currentVersion,
                        latestVersion = remoteVersion.ifBlank { currentVersion },
                        checkedAtMs = System.currentTimeMillis()
                    )
                }
            },
            onFailure = { err ->
                GitHubUpdateState.Error(err.localizedMessage ?: "Unable to check GitHub for updates.")
            }
        )
        _state.value = next
        next
    }

    suspend fun downloadUpdate(release: GitHubReleaseInfo): GitHubUpdateState = withContext(Dispatchers.IO) {
        val asset = selectBestApkAsset(
            assets = release.apkAssets,
            supportedAbis = Build.SUPPORTED_ABIS?.toList().orEmpty()
        )
        if (asset == null || asset.downloadUrl.isBlank()) {
            val err = GitHubUpdateState.Error(
                message = "No installable APK asset found on release ${release.tagName}. Open GitHub releases instead.",
                release = release
            )
            _state.value = err
            return@withContext err
        }

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        updatesDir.listFiles()?.forEach { stale ->
            if (stale.isFile && (stale.name.endsWith(".apk") || stale.name.endsWith(".part"))) {
                runCatching { stale.delete() }
            }
        }
        val safeName = asset.name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val tempFile = File(updatesDir, "$safeName.part")
        val targetFile = File(updatesDir, safeName)

        val result = runCatching {
            val request = Request.Builder()
                .url(asset.downloadUrl)
                .header("Accept", "application/octet-stream")
                .header("User-Agent", "Cadence-Android-Updater/${BuildConfig.VERSION_NAME}")
                .build()
            okHttpClientProvider()
                .newBuilder()
                .readTimeout(90, TimeUnit.SECONDS)
                .build()
                .newCall(request)
                .execute()
                .use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("APK download failed (HTTP ${response.code}).")
                }
                val body = response.body ?: throw IllegalStateException("Empty APK response.")
                val expectedBytes = body.contentLength().takeIf { it > 0L } ?: asset.sizeBytes
                _state.value = GitHubUpdateState.Downloading(
                    release = release,
                    asset = asset,
                    progressFraction = 0f,
                    downloadedBytes = 0L,
                    totalBytes = expectedBytes
                )
                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        var downloaded = 0L
                        var lastEmit = 0L
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmit >= 120L) {
                                lastEmit = now
                                val frac = if (expectedBytes > 0L) {
                                    (downloaded.toFloat() / expectedBytes.toFloat()).coerceIn(0f, 1f)
                                } else 0f
                                _state.value = GitHubUpdateState.Downloading(
                                    release = release,
                                    asset = asset,
                                    progressFraction = frac,
                                    downloadedBytes = downloaded,
                                    totalBytes = expectedBytes
                                )
                            }
                        }
                        output.flush()
                    }
                }
            }
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            targetFile
        }

        val next = result.fold(
            onSuccess = { apk ->
                if (canInstallPackages()) {
                    GitHubUpdateState.ReadyToInstall(release = release, apkFile = apk)
                } else {
                    GitHubUpdateState.PermissionRequired(release = release, apkFile = apk)
                }
            },
            onFailure = { err ->
                runCatching { tempFile.delete() }
                if (err is CancellationException) throw err
                GitHubUpdateState.Error(
                    message = err.localizedMessage ?: "Failed to download APK update.",
                    release = release
                )
            }
        )
        _state.value = next
        next
    }

    fun cancelDownload(release: GitHubReleaseInfo) {
        val asset = selectBestApkAsset(
            assets = release.apkAssets,
            supportedAbis = Build.SUPPORTED_ABIS?.toList().orEmpty()
        )
        _state.value = GitHubUpdateState.UpdateAvailable(
            currentVersion = BuildConfig.VERSION_NAME,
            release = release,
            selectedAsset = asset
        )
    }

    fun refreshInstallPermissionState() {
        when (val cur = _state.value) {
            is GitHubUpdateState.PermissionRequired -> {
                if (!cur.apkFile.exists()) {
                    cancelDownload(cur.release)
                } else if (canInstallPackages()) {
                    _state.value = GitHubUpdateState.ReadyToInstall(
                        release = cur.release,
                        apkFile = cur.apkFile
                    )
                }
            }
            is GitHubUpdateState.ReadyToInstall -> {
                if (!cur.apkFile.exists()) {
                    cancelDownload(cur.release)
                } else if (!canInstallPackages()) {
                    _state.value = GitHubUpdateState.PermissionRequired(
                        release = cur.release,
                        apkFile = cur.apkFile
                    )
                }
            }
            else -> Unit
        }
    }

    fun canInstallPackages(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else {
            true
        }
    }

    fun buildInstallIntent(apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildUnknownSourcesSettingsIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(
                Settings.ACTION_SECURITY_SETTINGS
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun reset() {
        _state.value = GitHubUpdateState.Idle
    }

    companion object {
        const val GITHUB_REPO_SLUG = "sinlavi/cadence"
        const val GITHUB_LATEST_RELEASE_API = "https://api.github.com/repos/$GITHUB_REPO_SLUG/releases/latest"
        const val GITHUB_RELEASES_PAGE_URL = "https://github.com/$GITHUB_REPO_SLUG/releases/latest"

        fun parseLatestReleaseJson(jsonBody: String): GitHubReleaseInfo? {
            return runCatching {
                val obj = Json.parseToJsonElement(jsonBody).jsonObject
                if (obj["draft"]?.jsonPrimitive?.booleanOrNull == true) return@runCatching null
                val tag = obj["tag_name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (tag.isBlank()) return@runCatching null
                val version = normalizeVersionString(tag)
                val name = obj["name"]?.jsonPrimitive?.contentOrNull?.trim()?.ifBlank { tag } ?: tag
                val body = obj["body"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val htmlUrl = obj["html_url"]?.jsonPrimitive?.contentOrNull?.trim()
                    ?.ifBlank { GITHUB_RELEASES_PAGE_URL } ?: GITHUB_RELEASES_PAGE_URL
                val publishedAt = obj["published_at"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val assetsArray = obj["assets"]?.jsonArray
                val apkAssets = buildList {
                    assetsArray?.forEach { element ->
                        val asset = runCatching { element.jsonObject }.getOrNull() ?: return@forEach
                        val assetName = asset["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                        val url = asset["browser_download_url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                        val size = (asset["size"]?.jsonPrimitive?.longOrNull ?: 0L).coerceAtLeast(0L)
                        if (assetName.endsWith(".apk", ignoreCase = true) && url.isNotBlank()) {
                            add(GitHubReleaseAsset(name = assetName, downloadUrl = url, sizeBytes = size))
                        }
                    }
                }
                GitHubReleaseInfo(
                    tagName = tag,
                    versionName = version,
                    releaseName = name,
                    releaseNotes = body,
                    htmlUrl = htmlUrl,
                    publishedAt = publishedAt,
                    apkAssets = apkAssets
                )
            }.getOrNull()
        }

        fun normalizeVersionString(raw: String): String {
            return raw.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore('+')
                .trim()
        }

        fun isRemoteVersionNewer(remoteRaw: String, currentRaw: String): Boolean {
            val remote = normalizeVersionString(remoteRaw)
            val current = normalizeVersionString(currentRaw)
            if (remote.isBlank() || current.isBlank()) return false

            val remoteCore = remote.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
            val currentCore = current.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
            val maxLen = maxOf(remoteCore.size, currentCore.size)
            for (i in 0 until maxLen) {
                val r = remoteCore.getOrElse(i) { 0 }
                val c = currentCore.getOrElse(i) { 0 }
                if (r != c) return r > c
            }
            // Same core version: stable release > pre-release (e.g. 1.2.0 > 1.2.0-rc1)
            val remoteIsPre = remote.contains('-')
            val currentIsPre = current.contains('-')
            if (currentIsPre && !remoteIsPre) return true
            if (remoteIsPre && !currentIsPre) return false
            if (remoteIsPre && currentIsPre) {
                return remote.substringAfter('-') > current.substringAfter('-')
            }
            return false
        }

        fun selectBestApkAsset(
            assets: List<GitHubReleaseAsset>,
            supportedAbis: List<String>
        ): GitHubReleaseAsset? {
            if (assets.isEmpty()) return null
            val apks = assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
            if (apks.isEmpty()) return null
            for (abi in supportedAbis) {
                val lowerAbi = abi.lowercase()
                val match = apks.firstOrNull { lowerAbi in it.name.lowercase() }
                if (match != null) return match
            }
            return apks.firstOrNull { "universal" in it.name.lowercase() }
                ?: apks.firstOrNull {
                    val lower = it.name.lowercase()
                    "arm64" !in lower && "armeabi" !in lower && "x86" !in lower
                }
                ?: apks.first()
        }

        fun formatByteSize(bytes: Long): String {
            if (bytes <= 0L) return ""
            val mb = bytes / (1024.0 * 1024.0)
            return if (mb >= 1.0) {
                String.format(Locale.US, "%.1f MB", mb)
            } else {
                val kb = (bytes / 1024.0).coerceAtLeast(1.0)
                String.format(Locale.US, "%.0f KB", kb)
            }
        }
    }
}
