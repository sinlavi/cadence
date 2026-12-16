package com.example.core.util

import android.Manifest
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.UriPermission
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import androidx.core.content.ContextCompat

enum class StoragePermissionMode(val label: String) {
    MEDIA_AUDIO_SCOPED("Android 13+ Scoped Audio"),
    READ_EXTERNAL_SCOPED("Android 11–12 Scoped Storage"),
    ANDROID_10_LEGACY("Android 10 Direct Storage"),
    ANDROID_10_SCOPED("Android 10 Scoped Storage"),
    LEGACY_DIRECT("Legacy Direct Storage")
}

data class StoragePermissionStatus(
    val mode: StoragePermissionMode,
    val requiredReadPermissions: Array<String>,
    val hasMediaReadPermission: Boolean,
    val hasDirectFileRead: Boolean,
    val hasDirectFileWrite: Boolean,
    val persistedSafPermissions: List<UriPermission>,
    val hasNotificationPermission: Boolean = true
) {
    val persistedSafReadUris: Set<String>
        get() = persistedSafPermissions.filter { it.isReadPermission }.map { it.uri.toString() }.toSet()

    val persistedSafWriteUris: Set<String>
        get() = persistedSafPermissions.filter { it.isWritePermission }.map { it.uri.toString() }.toSet()

    val canScanLibrary: Boolean
        get() = hasMediaReadPermission || persistedSafReadUris.isNotEmpty()

    val summaryLabel: String
        get() = mode.label
}

object StorageAccessHelper {

    fun detectFast(context: Context): StoragePermissionStatus = detectInternal(context, includePersistedBinder = false)

    fun detect(context: Context): StoragePermissionStatus = detectInternal(context, includePersistedBinder = true)

    private fun detectInternal(context: Context, includePersistedBinder: Boolean): StoragePermissionStatus {
        val sdk = Build.VERSION.SDK_INT
        val persisted = if (includePersistedBinder) {
            runCatching {
                context.contentResolver.persistedUriPermissions.filter { it.isReadPermission }
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val isLegacyQ = sdk == Build.VERSION_CODES.Q && runCatching {
            Environment.isExternalStorageLegacy()
        }.getOrDefault(false)

        val mode = when {
            sdk >= Build.VERSION_CODES.TIRAMISU -> StoragePermissionMode.MEDIA_AUDIO_SCOPED
            sdk >= Build.VERSION_CODES.R -> StoragePermissionMode.READ_EXTERNAL_SCOPED
            sdk == Build.VERSION_CODES.Q && isLegacyQ -> StoragePermissionMode.ANDROID_10_LEGACY
            sdk == Build.VERSION_CODES.Q -> StoragePermissionMode.ANDROID_10_SCOPED
            else -> StoragePermissionMode.LEGACY_DIRECT
        }

        val readPerm = if (sdk >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        val hasRead = ContextCompat.checkSelfPermission(context, readPerm) == PackageManager.PERMISSION_GRANTED
        val hasWritePerm = sdk < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        val hasQWritePerm = isLegacyQ &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED

        val canDirectRead = hasRead && (sdk < Build.VERSION_CODES.Q || isLegacyQ)
        val canDirectWrite = (sdk < Build.VERSION_CODES.Q && hasWritePerm) || (isLegacyQ && hasQWritePerm)

        val hasNotifPerm = sdk < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

        val requiredPerms = buildList {
            add(readPerm)
            if (sdk < Build.VERSION_CODES.Q || isLegacyQ) {
                add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
            if (sdk >= Build.VERSION_CODES.TIRAMISU && !hasNotifPerm) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.distinct().toTypedArray()

        return StoragePermissionStatus(
            mode = mode,
            requiredReadPermissions = requiredPerms,
            hasMediaReadPermission = hasRead,
            hasDirectFileRead = canDirectRead,
            hasDirectFileWrite = canDirectWrite,
            persistedSafPermissions = persisted,
            hasNotificationPermission = hasNotifPerm
        )
    }

    fun takePersistableSafPermission(context: Context, treeUri: Uri): Pair<Boolean, Boolean> {
        val resolver = context.contentResolver
        val rwFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        val readWriteOk = runCatching {
            resolver.takePersistableUriPermission(treeUri, rwFlags)
            true
        }.getOrDefault(false)
        if (readWriteOk) return true to true

        val readOnlyOk = runCatching {
            resolver.takePersistableUriPermission(treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            true
        }.getOrDefault(false)
        if (readOnlyOk) return true to false

        // Check if already persisted from an earlier grant
        val existing = resolver.persistedUriPermissions.firstOrNull { it.uri == treeUri }
        return (existing?.isReadPermission == true) to (existing?.isWritePermission == true)
    }

    fun hasPersistedSafReadAccess(context: Context, treeUri: Uri): Boolean {
        val target = treeUri.toString()
        val persisted = runCatching { context.contentResolver.persistedUriPermissions }.getOrDefault(emptyList())
        if (persisted.any { it.isReadPermission && it.uri.toString() == target }) return true
        // Also test direct query capability in case temporary/session URI permission exists
        return runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            context.contentResolver.query(
                docUri,
                arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID),
                null,
                null,
                null
            )?.use { true } ?: false
        }.getOrDefault(false)
    }

    fun getSafPermissionLabel(context: Context, uriStr: String): String {
        val perm = runCatching {
            context.contentResolver.persistedUriPermissions.firstOrNull { it.uri.toString() == uriStr }
        }.getOrNull()
        return when {
            perm == null -> "Permission Missing"
            perm.isReadPermission && perm.isWritePermission -> "Read + Write"
            perm.isReadPermission -> "Read Only"
            else -> "No Access"
        }
    }

    /**
     * Resolves an Android ExternalStorageProvider document URI (or docId like "primary:Music/song.mp3")
     * into a canonical filesystem path so SAF and MediaStore never double-index the same file.
     */
    fun resolveSafFilePath(docUri: Uri): String {
        if (docUri.scheme != ContentResolver.SCHEME_CONTENT) {
            return docUri.path.orEmpty()
        }
        val authority = docUri.authority.orEmpty()
        if (authority != "com.android.externalstorage.documents") {
            return ""
        }
        val docId = runCatching {
            if ("document" in docUri.pathSegments) {
                DocumentsContract.getDocumentId(docUri)
            } else {
                DocumentsContract.getTreeDocumentId(docUri)
            }
        }.getOrNull().orEmpty()
        return resolveExternalDocIdToPath(docId)
    }

    fun resolveExternalDocIdToPath(docId: String): String {
        if (docId.isBlank() || ':' !in docId) return ""
        val volume = docId.substringBefore(':')
        val rel = docId.substringAfter(':').trimStart('/')
        val primaryRoot = runCatching { Environment.getExternalStorageDirectory().absolutePath }
            .getOrDefault("/storage/emulated/0")
        return when {
            volume.equals("primary", ignoreCase = true) -> {
                if (rel.isEmpty()) primaryRoot else "$primaryRoot/$rel"
            }
            volume.equals("home", ignoreCase = true) -> {
                if (rel.isEmpty()) "$primaryRoot/Documents" else "$primaryRoot/Documents/$rel"
            }
            volume.isNotBlank() && !volume.equals("raw", ignoreCase = true) -> {
                if (rel.isEmpty()) "/storage/$volume" else "/storage/$volume/$rel"
            }
            else -> ""
        }
    }
}
