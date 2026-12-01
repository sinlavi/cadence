package com.example.data.tagger

import android.Manifest
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import com.example.core.model.EditableTrackTags
import com.example.core.util.AudioFormatSupport
import com.example.core.util.TextNormalizer
import com.example.data.db.CadenceDatabase
import com.example.data.db.TagEditHistoryEntity
import com.example.data.db.TrackEntity
import com.kyant.taglib.AudioPropertiesReadStyle
import com.kyant.taglib.Picture
import com.kyant.taglib.TagLib
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream

data class ReadTagResult(
    val tags: EditableTrackTags,
    val rawPropertyMap: HashMap<String, Array<String>>,
    val pictures: Array<Picture>,
    val artworkWidth: Int = 0,
    val artworkHeight: Int = 0,
    val artworkMime: String = "",
    val artworkByteSize: Int = 0,
    val bitrateKbps: Int = 0,
    val sampleRateHz: Int = 0,
    val channels: Int = 2,
    val lengthSec: Int = 0,
    val replayGainTrackDb: Float? = null,
    val replayGainAlbumDb: Float? = null
)

sealed class TagWriteOutcome {
    data class Success(val trackId: Long, val message: String) : TagWriteOutcome()
    data class NeedsUserPermission(val pendingIntent: PendingIntent, val trackId: Long) : TagWriteOutcome()
    data class NeedsRuntimeStoragePermission(val permission: String, val trackId: Long) : TagWriteOutcome()
    data class NeedsFolderWriteAccess(val trackId: Long, val folderHint: String, val reason: String) : TagWriteOutcome()
    data class Failure(val trackId: Long, val reason: String) : TagWriteOutcome()
}

data class BatchFieldSelection(
    val title: Boolean = false,
    val artist: Boolean = false,
    val album: Boolean = false,
    val albumArtist: Boolean = false,
    val genre: Boolean = false,
    val year: Boolean = false,
    val composer: Boolean = false,
    val conductor: Boolean = false,
    val comment: Boolean = false,
    val publisher: Boolean = false,
    val recordLabel: Boolean = false,
    val copyright: Boolean = false,
    val bpm: Boolean = false,
    val grouping: Boolean = false,
    val language: Boolean = false,
    val customTags: Boolean = false,
    val isCompilation: Boolean = false,
    val autoIncrementTrackNumber: Boolean = false,
    val startTrackNumber: Int = 1,
    val setTotalTracksToBatchSize: Boolean = false
)

class TagEditorEngine(
    private val context: Context,
    private val db: CadenceDatabase
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun readTagsFromTrack(track: TrackEntity): ReadTagResult? = withContext(Dispatchers.IO) {
        readTagsFromUri(Uri.parse(track.contentUri))
    }

    suspend fun readTagsFromUri(uri: Uri): ReadTagResult? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            var meta: com.kyant.taglib.Metadata? = null
            var props: com.kyant.taglib.AudioProperties? = null
            val pfd = resolver.openFileDescriptor(uri, "r") ?: run {
                val path = uri.path
                if ((uri.scheme == ContentResolver.SCHEME_FILE || uri.scheme == null) && !path.isNullOrBlank()) {
                    File(path).takeIf { it.exists() }?.let {
                        ParcelFileDescriptor.open(it, ParcelFileDescriptor.MODE_READ_ONLY)
                    }
                } else null
            }
            pfd?.use { fd ->
                meta = TagLib.getMetadata(fd.dup().detachFd(), true)
                props = TagLib.getAudioProperties(fd.dup().detachFd(), AudioPropertiesReadStyle.Average)
            }
            val map = meta?.propertyMap ?: HashMap()
            val pics = meta?.pictures ?: emptyArray()
            val front = pics.firstOrNull { it.pictureType.equals("Front Cover", ignoreCase = true) }
                ?: pics.firstOrNull()

            var artW = 0
            var artH = 0
            if (front != null && front.data.isNotEmpty()) {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(front.data, 0, front.data.size, opts)
                artW = opts.outWidth
                artH = opts.outHeight
            }

            val trackPair = firstVal(map, "TRACKNUMBER")
            val (trkNum, trkTot) = splitSlashPair(trackPair, firstVal(map, "TOTALTRACKS"))
            val discPair = firstVal(map, "DISCNUMBER")
            val (dscNum, dscTot) = splitSlashPair(discPair, firstVal(map, "TOTALDISCS"))
            val rawDate = firstVal(map, "DATE", "YEAR")

            val tags = EditableTrackTags(
                title = firstVal(map, "TITLE"),
                artist = firstVal(map, "ARTIST"),
                album = firstVal(map, "ALBUM"),
                albumArtist = firstVal(map, "ALBUMARTIST"),
                trackNumber = trkNum,
                totalTracks = trkTot,
                discNumber = dscNum,
                totalDiscs = dscTot,
                year = rawDate.take(4).filter { it.isDigit() },
                releaseDate = rawDate,
                originalReleaseDate = firstVal(map, "ORIGINALDATE"),
                genre = firstVal(map, "GENRE"),
                composer = firstVal(map, "COMPOSER"),
                conductor = firstVal(map, "CONDUCTOR"),
                comment = firstVal(map, "COMMENT"),
                lyrics = extractLyricsValue(map),
                copyright = firstVal(map, "COPYRIGHT"),
                publisher = firstVal(map, "PUBLISHER"),
                recordLabel = firstVal(map, "LABEL"),
                encoder = firstVal(map, "ENCODEDBY", "ENCODER"),
                bpm = firstVal(map, "BPM"),
                musicalKey = firstVal(map, "INITIALKEY", "KEY"),
                isrc = firstVal(map, "ISRC"),
                grouping = firstVal(map, "GROUPING"),
                subtitle = firstVal(map, "SUBTITLE"),
                language = firstVal(map, "LANGUAGE"),
                customTags = firstVal(map, "CADENCE_TAGS", "KEYWORDS"),
                isCompilation = firstVal(map, "COMPILATION") == "1" || firstVal(map, "COMPILATION").equals("true", true),
                rating = firstVal(map, "RATING").toIntOrNull()?.coerceIn(0, 5) ?: 0
            )

            ReadTagResult(
                tags = tags,
                rawPropertyMap = map,
                pictures = pics,
                artworkWidth = artW,
                artworkHeight = artH,
                artworkMime = front?.mimeType.orEmpty(),
                artworkByteSize = front?.data?.size ?: 0,
                bitrateKbps = props?.bitrate ?: 0,
                sampleRateHz = props?.sampleRate ?: 0,
                channels = props?.channels ?: 2,
                lengthSec = props?.length ?: 0,
                replayGainTrackDb = parseReplayGainDb(firstVal(map, "REPLAYGAIN_TRACK_GAIN")),
                replayGainAlbumDb = parseReplayGainDb(firstVal(map, "REPLAYGAIN_ALBUM_GAIN"))
            )
        }.getOrNull()
    }

    suspend fun writeSingleTrackTags(
        track: TrackEntity,
        newTags: EditableTrackTags,
        newArtworkBytes: ByteArray? = null,
        newArtworkMime: String = "image/jpeg",
        removeArtwork: Boolean = false
    ): TagWriteOutcome = withContext(Dispatchers.IO) {
        val uri = Uri.parse(track.contentUri)
        val currentRead = readTagsFromUri(uri)
        val beforeTags = currentRead?.tags ?: EditableTrackTags(
            title = track.title, artist = track.artist, album = track.album,
            albumArtist = track.albumArtist, genre = track.genre,
            year = track.year.takeIf { it > 0 }?.toString().orEmpty()
        )
        val mergedMap = HashMap<String, Array<String>>()
        currentRead?.rawPropertyMap?.forEach { (k, v) -> mergedMap[k] = v }

        applyTagsToPropertyMap(mergedMap, newTags)

        val targetPictures: Array<Picture>? = when {
            removeArtwork -> emptyArray()
            newArtworkBytes != null && newArtworkBytes.isNotEmpty() -> {
                arrayOf(Picture(newArtworkBytes, "Cover", "Front Cover", newArtworkMime))
            }
            else -> null // preserve existing artwork untouched
        }

        val (outcome, writtenSizeBytes) = performAtomicStageAndWrite(track, uri, mergedMap, targetPictures)
        if (outcome is TagWriteOutcome.Success) {
            db.customizationAndCacheDao().insertTagHistory(
                TagEditHistoryEntity(
                    trackId = track.id,
                    contentUri = track.contentUri,
                    beforeTagsJson = json.encodeToString(beforeTags),
                    afterTagsJson = json.encodeToString(newTags)
                )
            )
            val updated = applyTagsToEntity(
                track = track,
                tags = newTags,
                removeArtwork = removeArtwork,
                replacedArtwork = newArtworkBytes != null,
                newFileSizeBytes = writtenSizeBytes
            )
            db.trackDao().updateTrack(updated)
            com.example.ui.components.invalidateTrackArtworkCache(context, track.contentUri, track.artworkUri)
            if (track.filePath.isNotBlank()) {
                MediaScannerConnection.scanFile(context, arrayOf(track.filePath), null, null)
            }
        }
        outcome
    }

    data class ExportedInstrumentalResult(
        val fileName: String,
        val displayLocation: String,
        val contentUri: String
    )

    private data class StagedInstrumental(
        val file: File,
        val safeBase: String,
        val ext: String,
        val mimeType: String
    )

    private suspend fun stageTaggedInstrumentalFile(
        track: TrackEntity,
        stemFile: File
    ): StagedInstrumental {
        require(stemFile.exists() && stemFile.length() > 4_096L) {
            "Separated instrumental file is missing or incomplete."
        }

        val sourceUri = Uri.parse(track.contentUri)
        val sourceRead = readTagsFromUri(sourceUri)
        val baseTags = sourceRead?.tags ?: EditableTrackTags(
            title = track.title,
            artist = track.artist,
            album = track.album,
            albumArtist = track.albumArtist,
            trackNumber = track.trackNumber.takeIf { it > 0 }?.toString().orEmpty(),
            totalTracks = track.totalTracks.takeIf { it > 0 }?.toString().orEmpty(),
            discNumber = track.discNumber.takeIf { it > 0 }?.toString().orEmpty(),
            totalDiscs = track.totalDiscs.takeIf { it > 0 }?.toString().orEmpty(),
            year = track.year.takeIf { it > 0 }?.toString().orEmpty(),
            releaseDate = track.releaseDate,
            originalReleaseDate = track.originalReleaseDate,
            genre = track.genre,
            composer = track.composer,
            conductor = track.conductor,
            comment = track.comment,
            copyright = track.copyright,
            publisher = track.publisher,
            recordLabel = track.recordLabel,
            encoder = track.encoder,
            bpm = track.bpm.takeIf { it > 0 }?.toString().orEmpty(),
            musicalKey = track.musicalKey,
            isrc = track.isrc,
            grouping = track.grouping,
            subtitle = track.subtitle,
            language = track.language,
            customTags = track.customTags,
            isCompilation = track.isCompilation,
            rating = track.rating
        )

        val rawTitle = baseTags.title.ifBlank { track.title }.trim().ifBlank { "Track" }
        val instrumentalTitle = if (rawTitle.endsWith("(Instrumental)", ignoreCase = true)) {
            rawTitle
        } else {
            "$rawTitle (Instrumental)"
        }
        val instrumentalTags = baseTags.copy(title = instrumentalTitle)

        val mergedMap = HashMap<String, Array<String>>()
        sourceRead?.rawPropertyMap?.forEach { (k, v) -> mergedMap[k] = v.copyOf() }
        applyTagsToPropertyMap(mergedMap, instrumentalTags)

        var targetPictures = sourceRead?.pictures?.takeIf { it.isNotEmpty() }
        if (targetPictures == null && !track.artworkUri.isNullOrBlank()) {
            val artBytes = runCatching {
                val artUri = Uri.parse(track.artworkUri)
                context.contentResolver.openInputStream(artUri)?.use { it.readBytes() }
            }.getOrNull()
            if (artBytes != null && artBytes.isNotEmpty()) {
                targetPictures = arrayOf(Picture(artBytes, "Cover", "Front Cover", "image/jpeg"))
            }
        }

        val ext = stemFile.extension.ifBlank { "m4a" }.lowercase()
        val stageDir = File(context.cacheDir, "tag_stage").apply { mkdirs() }
        val stagedFile = File(stageDir, "inst_export_${track.id}_${System.currentTimeMillis()}.$ext")
        stemFile.copyTo(stagedFile, overwrite = true)

        val savedRaw = runCatching {
            ParcelFileDescriptor.open(stagedFile, ParcelFileDescriptor.MODE_READ_WRITE).use { pfd ->
                TagLib.savePropertyMap(pfd.dup().detachFd(), mergedMap)
            }
        }.getOrDefault(false)
        if (!savedRaw) {
            val cleanMap = HashMap<String, Array<String>>()
            applyTagsToPropertyMap(cleanMap, instrumentalTags)
            runCatching {
                ParcelFileDescriptor.open(stagedFile, ParcelFileDescriptor.MODE_READ_WRITE).use { pfd ->
                    TagLib.savePropertyMap(pfd.dup().detachFd(), cleanMap)
                }
            }
        }
        if (targetPictures != null && targetPictures.isNotEmpty()) {
            runCatching {
                ParcelFileDescriptor.open(stagedFile, ParcelFileDescriptor.MODE_READ_WRITE).use { pfd ->
                    TagLib.savePictures(pfd.dup().detachFd(), targetPictures)
                }
            }
        }

        val safeBase = TextNormalizer.sanitizeFilename(instrumentalTitle).ifBlank { "Track (Instrumental)" }
        val mimeType = if (ext == "wav") "audio/wav" else "audio/mp4"
        return StagedInstrumental(
            file = stagedFile,
            safeBase = safeBase,
            ext = ext,
            mimeType = mimeType
        )
    }

    /**
     * Saves a completed separated instrumental [stemFile] directly into Cadence's app music directory
     * (`Music/Cadence`), preserving all original metadata tags and embedded artwork while appending
     * " (Instrumental)" to the title and filename.
     */
    suspend fun exportInstrumentalToAppDirectory(
        track: TrackEntity,
        stemFile: File
    ): Result<ExportedInstrumentalResult> = withContext(Dispatchers.IO) {
        runCatching {
            val staged = stageTaggedInstrumentalFile(track, stemFile)
            try {
                val desiredFileName = "${staged.safeBase}.${staged.ext}"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Audio.Media.DISPLAY_NAME, desiredFileName)
                        put(MediaStore.Audio.Media.MIME_TYPE, staged.mimeType)
                        put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/Cadence")
                        put(MediaStore.Audio.Media.IS_MUSIC, 1)
                        put(MediaStore.Audio.Media.IS_PENDING, 1)
                    }
                    val destUri = context.contentResolver.insert(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        values
                    ) ?: error("Unable to create instrumental file in Music/Cadence.")

                    val wrote = runCatching {
                        context.contentResolver.openOutputStream(destUri)?.use { out ->
                            staged.file.inputStream().use { input ->
                                input.copyTo(out)
                            }
                            out.flush()
                            true
                        } ?: false
                    }.getOrDefault(false)

                    if (!wrote) {
                        runCatching { context.contentResolver.delete(destUri, null, null) }
                        error("Failed to write audio data to Music/Cadence.")
                    }

                    val doneValues = ContentValues().apply {
                        put(MediaStore.Audio.Media.IS_PENDING, 0)
                    }
                    context.contentResolver.update(destUri, doneValues, null, null)

                    val actualName = runCatching {
                        context.contentResolver.query(
                            destUri,
                            arrayOf(MediaStore.Audio.Media.DISPLAY_NAME),
                            null,
                            null,
                            null
                        )?.use { cursor ->
                            if (cursor.moveToFirst()) cursor.getString(0) else null
                        }
                    }.getOrNull()?.takeIf { it.isNotBlank() } ?: desiredFileName

                    ExportedInstrumentalResult(
                        fileName = actualName,
                        displayLocation = "Music/Cadence/$actualName",
                        contentUri = destUri.toString()
                    )
                } else {
                    val canDirectWrite = com.example.core.util.StorageAccessHelper.detectFast(context).hasDirectFileWrite
                    val targetDir = if (canDirectWrite) {
                        File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "Cadence")
                    } else {
                        File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir, "Cadence")
                    }.apply { mkdirs() }

                    var outFile = File(targetDir, desiredFileName)
                    var suffix = 1
                    while (outFile.exists()) {
                        outFile = File(targetDir, "${staged.safeBase} ($suffix).${staged.ext}")
                        suffix++
                    }
                    staged.file.copyTo(outFile, overwrite = true)

                    if (canDirectWrite) {
                        MediaScannerConnection.scanFile(
                            context,
                            arrayOf(outFile.absolutePath),
                            arrayOf(staged.mimeType),
                            null
                        )
                    }
                    val locationPrefix = if (canDirectWrite) "Music/Cadence" else "Cadence/Music"
                    ExportedInstrumentalResult(
                        fileName = outFile.name,
                        displayLocation = "$locationPrefix/${outFile.name}",
                        contentUri = Uri.fromFile(outFile).toString()
                    )
                }
            } finally {
                runCatching { staged.file.delete() }
            }
        }
    }

    /**
     * Saves a completed separated instrumental [stemFile] into the user-chosen SAF folder [treeUriStr],
     * copying all original metadata tags and embedded artwork while appending " (Instrumental)"
     * to the title and filename.
     */
    suspend fun exportInstrumentalWithPreservedTags(
        track: TrackEntity,
        stemFile: File,
        treeUriStr: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(treeUriStr.isNotBlank()) { "Choose a save folder first." }
            val treeUri = Uri.parse(treeUriStr)
            val rootDir = DocumentFile.fromTreeUri(context, treeUri)
                ?: error("Cannot access selected save folder.")
            require(rootDir.exists() && rootDir.isDirectory && rootDir.canWrite()) {
                "Write permission missing for selected save folder. Please re-select the folder."
            }

            val staged = stageTaggedInstrumentalFile(track, stemFile)
            try {
                val desiredFileName = "${staged.safeBase}.${staged.ext}"
                val existingDoc = rootDir.findFile(desiredFileName)?.takeIf { it.isFile }
                val destDoc = existingDoc
                    ?: rootDir.createFile(staged.mimeType, staged.safeBase)
                    ?: error("Failed to create \"$desiredFileName\" in selected folder.")

                val wrote = writeTempToDocumentUri(staged.file, destDoc.uri)
                if (!wrote) {
                    if (existingDoc == null) runCatching { destDoc.delete() }
                    error("Failed to write audio data into selected save folder.")
                }

                val resolvedPath = com.example.core.util.StorageAccessHelper.resolveSafFilePath(destDoc.uri)
                if (resolvedPath.isNotBlank()) {
                    MediaScannerConnection.scanFile(context, arrayOf(resolvedPath), arrayOf(staged.mimeType), null)
                }

                destDoc.name ?: desiredFileName
            } finally {
                runCatching { staged.file.delete() }
            }
        }
    }

    suspend fun writeBatchTrackTags(
        tracks: List<TrackEntity>,
        templateTags: EditableTrackTags,
        selection: BatchFieldSelection,
        newArtworkBytes: ByteArray? = null,
        newArtworkMime: String = "image/jpeg",
        removeArtwork: Boolean = false
    ): List<TagWriteOutcome> = withContext(Dispatchers.IO) {
        val results = mutableListOf<TagWriteOutcome>()
        tracks.forEachIndexed { idx, track ->
            val current = readTagsFromTrack(track)?.tags ?: EditableTrackTags(
                title = track.title, artist = track.artist, album = track.album,
                albumArtist = track.albumArtist, genre = track.genre,
                year = track.year.takeIf { it > 0 }?.toString().orEmpty()
            )
            val merged = current.copy(
                title = if (selection.title) templateTags.title else current.title,
                artist = if (selection.artist) templateTags.artist else current.artist,
                album = if (selection.album) templateTags.album else current.album,
                albumArtist = if (selection.albumArtist) templateTags.albumArtist else current.albumArtist,
                genre = if (selection.genre) templateTags.genre else current.genre,
                year = if (selection.year) templateTags.year else current.year,
                releaseDate = if (selection.year && current.releaseDate.length <= 4) templateTags.year else current.releaseDate,
                composer = if (selection.composer) templateTags.composer else current.composer,
                conductor = if (selection.conductor) templateTags.conductor else current.conductor,
                comment = if (selection.comment) templateTags.comment else current.comment,
                publisher = if (selection.publisher) templateTags.publisher else current.publisher,
                recordLabel = if (selection.recordLabel) templateTags.recordLabel else current.recordLabel,
                copyright = if (selection.copyright) templateTags.copyright else current.copyright,
                bpm = if (selection.bpm) templateTags.bpm else current.bpm,
                grouping = if (selection.grouping) templateTags.grouping else current.grouping,
                language = if (selection.language) templateTags.language else current.language,
                customTags = if (selection.customTags) templateTags.customTags else current.customTags.ifBlank { track.customTags },
                isCompilation = if (selection.isCompilation) templateTags.isCompilation else current.isCompilation,
                trackNumber = if (selection.autoIncrementTrackNumber) (selection.startTrackNumber + idx).toString() else current.trackNumber,
                totalTracks = if (selection.setTotalTracksToBatchSize) tracks.size.toString() else current.totalTracks
            )
            results.add(
                writeSingleTrackTags(
                    track = track,
                    newTags = merged,
                    newArtworkBytes = if (removeArtwork) null else newArtworkBytes,
                    newArtworkMime = newArtworkMime,
                    removeArtwork = removeArtwork
                )
            )
        }
        results
    }

    suspend fun rollbackTagEdit(history: TagEditHistoryEntity): TagWriteOutcome = withContext(Dispatchers.IO) {
        val track = db.trackDao().getTrackById(history.trackId)
            ?: return@withContext TagWriteOutcome.Failure(history.trackId, "Track is no longer in library.")
        val before = runCatching { json.decodeFromString<EditableTrackTags>(history.beforeTagsJson) }.getOrNull()
            ?: return@withContext TagWriteOutcome.Failure(history.trackId, "Rollback snapshot invalid.")
        val res = writeSingleTrackTags(track, before)
        if (res is TagWriteOutcome.Success) {
            db.customizationAndCacheDao().markTagHistoryRolledBack(history.id)
        }
        res
    }

    fun parseTagsFromFilename(fileNameWithExt: String, template: String): Map<String, String> {
        val base = fileNameWithExt.substringBeforeLast('.')
        // Convert template like "%artist% - %title%" into named regex
        val tokens = mutableListOf<String>()
        val regexSb = StringBuilder("^")
        var i = 0
        while (i < template.length) {
            if (template[i] == '%') {
                val end = template.indexOf('%', i + 1)
                if (end > i + 1) {
                    val token = template.substring(i + 1, end).lowercase()
                    tokens.add(token)
                    regexSb.append(if (token == "track" || token == "year" || token == "disc") "(\\d+)" else "(.+?)")
                    i = end + 1
                    continue
                }
            }
            regexSb.append(Regex.escape(template[i].toString()))
            i++
        }
        regexSb.append("$")
        val match = Regex(regexSb.toString()).matchEntire(base) ?: return emptyMap()
        val out = mutableMapOf<String, String>()
        tokens.forEachIndexed { idx, key ->
            out[key] = match.groupValues.getOrNull(idx + 1)?.trim().orEmpty()
        }
        return out
    }

    fun formatFilenameFromTemplate(track: TrackEntity, template: String): String {
        val ext = track.fileName.substringAfterLast('.', track.format.lowercase())
        val trackPad = if (track.trackNumber > 0) track.trackNumber.toString().padStart(2, '0') else ""
        val discPad = if (track.discNumber > 0) track.discNumber.toString() else ""
        val replaced = template
            .replace("%artist%", TextNormalizer.sanitizeFilename(track.artist))
            .replace("%albumartist%", TextNormalizer.sanitizeFilename(track.albumArtist.ifBlank { track.artist }))
            .replace("%album%", TextNormalizer.sanitizeFilename(track.album))
            .replace("%title%", TextNormalizer.sanitizeFilename(track.title))
            .replace("%track%", trackPad)
            .replace("%disc%", discPad)
            .replace("%year%", track.year.takeIf { it > 0 }?.toString().orEmpty())
            .replace("%genre%", TextNormalizer.sanitizeFilename(track.genre))
        val leaf = TextNormalizer.sanitizeFilename(replaced.substringAfterLast('/'))
        return if (ext.isNotBlank()) "$leaf.$ext" else leaf
    }

    fun findPersistedSafDocument(track: TrackEntity): DocumentFile? {
        val resolver = context.contentResolver
        val persisted = resolver.persistedUriPermissions.filter { it.isWritePermission }
        if (persisted.isEmpty()) return null

        val trackUri = runCatching { Uri.parse(track.contentUri) }.getOrNull()
        if (trackUri != null && trackUri.scheme == ContentResolver.SCHEME_CONTENT &&
            persisted.any { track.contentUri.startsWith(it.uri.toString().substringBefore("/document/")) }
        ) {
            DocumentFile.fromSingleUri(context, trackUri)?.takeIf { it.exists() }?.let { return it }
        }

        val path = track.filePath
        if (path.isBlank()) return null

        // Derive storage-relative segments (handles both /storage/emulated/0/... and /storage/XXXX-XXXX/...)
        val relativeParts: List<String> = when {
            path.startsWith("/storage/emulated/0/") -> path.removePrefix("/storage/emulated/0/").split('/').filter { it.isNotEmpty() }
            path.startsWith("/storage/") -> {
                val afterStorage = path.removePrefix("/storage/")
                afterStorage.substringAfter('/', "").split('/').filter { it.isNotEmpty() }
            }
            else -> emptyList()
        }

        for (perm in persisted) {
            val root = DocumentFile.fromTreeUri(context, perm.uri) ?: continue
            val rootName = root.name
            // Walk full relative path from volume root OR starting right under tree root folder name
            val startIdx = if (!rootName.isNullOrBlank()) {
                val idx = relativeParts.indexOfFirst { it.equals(rootName, ignoreCase = true) }
                if (idx >= 0) idx + 1 else 0
            } else 0

            if (relativeParts.isNotEmpty()) {
                var cur: DocumentFile? = root
                for (i in startIdx until relativeParts.size) {
                    cur = cur?.findFile(relativeParts[i])
                    if (cur == null) break
                }
                if (cur != null && cur.isFile) return cur
            }
            // Also check direct child by filename if user granted the immediate album/folder tree
            val directChild = root.findFile(track.fileName)
            if (directChild != null && directChild.isFile &&
                (track.fileSizeBytes <= 0L || directChild.length() == track.fileSizeBytes)
            ) {
                return directChild
            }
        }
        return null
    }

    suspend fun renameTrackFileWithOutcome(track: TrackEntity, newFileName: String): Pair<TagWriteOutcome, TrackEntity?> =
        withContext(Dispatchers.IO) {
            val ext = track.fileName.substringAfterLast('.', track.format.lowercase())
            val safeBase = TextNormalizer.sanitizeFilename(newFileName.substringBeforeLast('.')).ifBlank { "Track" }
            val safeName = if (ext.isNotBlank()) "$safeBase.$ext" else safeBase

            val needsLegacyPerm = requiresLegacyWritePermission()
            val trackUri = runCatching { Uri.parse(track.contentUri) }.getOrElse { Uri.EMPTY }
            val resolvedPath = resolveWritableFilePath(track, trackUri)

            // 1. Direct File rename (Android 7/8/9/10 internal & writable volumes)
            if (resolvedPath.isNotBlank()) {
                val f = File(resolvedPath)
                if (f.exists() && f.parentFile != null) {
                    val target = File(f.parentFile, safeName)
                    if (target.exists() && target.absolutePath != f.absolutePath) {
                        return@withContext TagWriteOutcome.Failure(track.id, "A file named '$safeName' already exists.") to null
                    }
                    if (!needsLegacyPerm && runCatching { f.renameTo(target) }.getOrDefault(false)) {
                        MediaScannerConnection.scanFile(context, arrayOf(f.absolutePath, target.absolutePath), null, null)
                        val updated = track.copy(
                            filePath = target.absolutePath,
                            fileName = target.name,
                            contentUri = if (track.contentUri.startsWith("file://")) Uri.fromFile(target).toString() else track.contentUri
                        )
                        db.trackDao().updateTrack(updated)
                        return@withContext TagWriteOutcome.Success(track.id, "Renamed file to $safeName.") to updated
                    }
                }
            }

            // 2. Persisted SAF DocumentFile rename (works on SD cards / external trees on Android 7/8/9/10+)
            val safDoc = findPersistedSafDocument(track)
            if (safDoc != null) {
                if (runCatching { safDoc.renameTo(safeName) }.getOrDefault(false)) {
                    val newPath = if (resolvedPath.isNotBlank()) {
                        File(File(resolvedPath).parentFile ?: File(""), safeName).absolutePath
                    } else ""
                    val updated = track.copy(
                        filePath = newPath,
                        fileName = safDoc.name ?: safeName,
                        contentUri = if (track.contentUri.startsWith("content://com.android.externalstorage")) safDoc.uri.toString() else track.contentUri
                    )
                    db.trackDao().updateTrack(updated)
                    return@withContext TagWriteOutcome.Success(track.id, "Renamed file to $safeName.") to updated
                }
            }

            if (needsLegacyPerm) {
                return@withContext TagWriteOutcome.NeedsRuntimeStoragePermission(
                    permission = Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    trackId = track.id
                ) to null
            }

            // 3. MediaStore DISPLAY_NAME update (Android 10+ scoped storage)
            val mediaUri = resolveMediaStoreUriForTrack(track, resolvedPath) ?: trackUri
            if (mediaUri.scheme == ContentResolver.SCHEME_CONTENT && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                try {
                    val values = ContentValues().apply {
                        put(MediaStore.Audio.Media.DISPLAY_NAME, safeName)
                    }
                    val count = context.contentResolver.update(mediaUri, values, null, null)
                    if (count > 0) {
                        val newPath = if (resolvedPath.isNotBlank()) {
                            File(File(resolvedPath).parentFile ?: File(""), safeName).absolutePath
                        } else ""
                        val updated = track.copy(filePath = newPath, fileName = safeName)
                        db.trackDao().updateTrack(updated)
                        return@withContext TagWriteOutcome.Success(track.id, "Renamed file to $safeName.") to updated
                    }
                } catch (sec: SecurityException) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && mediaUri.toString().startsWith("content://media/")) {
                        val pi = MediaStore.createWriteRequest(context.contentResolver, listOf(mediaUri))
                        return@withContext TagWriteOutcome.NeedsUserPermission(pi, track.id) to null
                    } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q && sec is android.app.RecoverableSecurityException) {
                        return@withContext TagWriteOutcome.NeedsUserPermission(sec.userAction.actionIntent, track.id) to null
                    }
                } catch (_: Exception) {
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && mediaUri.toString().startsWith("content://media/")) {
                val pi = runCatching { MediaStore.createWriteRequest(context.contentResolver, listOf(mediaUri)) }.getOrNull()
                if (pi != null) {
                    return@withContext TagWriteOutcome.NeedsUserPermission(pi, track.id) to null
                }
            }

            val folderHint = resolvedPath.substringBeforeLast('/', "").ifBlank { track.folderName }
            TagWriteOutcome.NeedsFolderWriteAccess(
                trackId = track.id,
                folderHint = folderHint,
                reason = "Select the music folder containing \"${track.fileName}\" so Android allows Cadence to rename this file."
            ) to null
        }

    suspend fun renameTrackFile(track: TrackEntity, newFileName: String): Result<TrackEntity> = withContext(Dispatchers.IO) {
        val (outcome, updated) = renameTrackFileWithOutcome(track, newFileName)
        when (outcome) {
            is TagWriteOutcome.Success -> Result.success(updated ?: track)
            is TagWriteOutcome.NeedsRuntimeStoragePermission -> Result.failure(IllegalStateException("Storage write permission required for ${track.fileName}."))
            is TagWriteOutcome.NeedsUserPermission -> Result.failure(IllegalStateException("System storage permission required for ${track.fileName}."))
            is TagWriteOutcome.NeedsFolderWriteAccess -> Result.failure(IllegalStateException(outcome.reason))
            is TagWriteOutcome.Failure -> Result.failure(IllegalStateException(outcome.reason))
        }
    }

    private fun performAtomicStageAndWrite(
        track: TrackEntity,
        uri: Uri,
        propertyMap: HashMap<String, Array<String>>,
        pictures: Array<Picture>?
    ): Pair<TagWriteOutcome, Long> {
        val stageDir = File(context.cacheDir, "tag_stage").apply { mkdirs() }
        val ext = track.fileName.substringAfterLast('.', "mp3").ifBlank { "mp3" }
        val tempFile = File(stageDir, "stage_${track.id}_${System.currentTimeMillis()}.$ext")

        return try {
            // 1. Copy source bytes to temp staging file
            val copied = context.contentResolver.openInputStream(uri)?.use { inp ->
                FileOutputStream(tempFile).use { out ->
                    inp.copyTo(out)
                    out.flush()
                }
                true
            } ?: run {
                val direct = track.filePath.takeIf { it.isNotBlank() }?.let { File(it) }
                if (direct != null && direct.exists() && direct.canRead()) {
                    direct.copyTo(tempFile, overwrite = true)
                    true
                } else {
                    false
                }
            }

            if (!copied || !tempFile.exists() || tempFile.length() == 0L) {
                return TagWriteOutcome.Failure(track.id, "Cannot read source audio file for staging.") to track.fileSizeBytes
            }

            // 2. Write tags on staged file via TagLib
            ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_WRITE).use { pfd ->
                val okTags = TagLib.savePropertyMap(pfd.dup().detachFd(), propertyMap)
                if (!okTags) {
                    return TagWriteOutcome.Failure(track.id, "TagLib rejected metadata format for ${track.format}.") to track.fileSizeBytes
                }
            }
            if (pictures != null) {
                ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_WRITE).use { pfd ->
                    val okPic = TagLib.savePictures(pfd.dup().detachFd(), pictures)
                    if (!okPic) {
                        return TagWriteOutcome.Failure(track.id, "Could not embed artwork into ${track.format}.") to track.fileSizeBytes
                    }
                }
            }

            // 3. Verify integrity of staged file before touching original
            val verifiedProps = ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                TagLib.getAudioProperties(pfd.dup().detachFd(), AudioPropertiesReadStyle.Fast)
            }
            if (verifiedProps == null || (track.durationMs > 2000L && verifiedProps.length <= 0)) {
                return TagWriteOutcome.Failure(track.id, "Integrity check failed on staged output; original file preserved.") to track.fileSizeBytes
            }
            val finalSize = tempFile.length().coerceAtLeast(1L)

            // Pre-flight check on Android 7/8/9 & Android 10 Legacy: if WRITE_EXTERNAL_STORAGE is missing and no SAF grant exists, request runtime permission
            val safDoc = findPersistedSafDocument(track)
            val resolvedPath = resolveWritableFilePath(track, uri)
            val needsLegacyPerm = requiresLegacyWritePermission()
            if (needsLegacyPerm && safDoc == null) {
                return TagWriteOutcome.NeedsRuntimeStoragePermission(
                    permission = Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    trackId = track.id
                ) to track.fileSizeBytes
            }

            // 4. Write staged bytes back to original file directly (Android 7–9 + Android 10 Legacy)
            val directFile = resolvedPath.takeIf { it.isNotBlank() }?.let { File(it) }
            val hasWritePermNow = ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
            val canTryDirect = directFile != null && directFile.exists() &&
                (directFile.canWrite() || (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q && hasWritePermNow))
            if (canTryDirect) {
                if (!directFile.canWrite()) {
                    runCatching { directFile.setWritable(true) }
                }
                val backupFile = File(stageDir, "bak_${track.id}.$ext")
                val directSucceeded = try {
                    directFile.copyTo(backupFile, overwrite = true)
                    FileOutputStream(directFile, false).use { out ->
                        tempFile.inputStream().use { inp -> inp.copyTo(out) }
                        runCatching { out.fd.sync() }
                    }
                    backupFile.delete()
                    true
                } catch (_: Exception) {
                    runCatching {
                        if (backupFile.exists()) backupFile.copyTo(directFile, overwrite = true)
                    }
                    runCatching { backupFile.delete() }
                    tryAtomicSiblingReplace(tempFile, directFile)
                }
                if (directSucceeded) {
                    return TagWriteOutcome.Success(track.id, "Tags written to file.") to finalSize
                }
                // Fall through to SAF / ContentResolver / MediaStore write
            }

            // 5. Try persisted SAF DocumentUri fallback (covers Android 7/8/9/10+ external SD cards & granted trees)
            if (safDoc != null) {
                val wroteSaf = writeTempToDocumentUri(tempFile, safDoc.uri)
                if (wroteSaf) {
                    return TagWriteOutcome.Success(track.id, "Tags written to folder storage.") to finalSize
                }
            }

            // 6. Try ContentResolver write (granted MediaStore Uri or DocumentUri)
            val mediaUri = resolveMediaStoreUriForTrack(track, resolvedPath)
            val targetWriteUri = when {
                uri.scheme == ContentResolver.SCHEME_CONTENT -> uri
                mediaUri != null -> mediaUri
                else -> uri
            }
            val folderHint = resolvedPath.substringBeforeLast('/', "").ifBlank { track.folderName }
            var capturedSecurity: SecurityException? = null

            if (targetWriteUri.scheme == ContentResolver.SCHEME_CONTENT) {
                var wroteViaResolver = false
                for (mode in listOf("rwt", "wt", "rw", "w")) {
                    if (wroteViaResolver) break
                    try {
                        context.contentResolver.openFileDescriptor(targetWriteUri, mode)?.use { pfd ->
                            FileOutputStream(pfd.fileDescriptor).use { fos ->
                                if (mode == "rw") {
                                    runCatching {
                                        fos.channel.position(0L)
                                        fos.channel.truncate(0L)
                                    }
                                }
                                tempFile.inputStream().use { inp -> inp.copyTo(fos) }
                                fos.flush()
                            }
                            runCatching { pfd.fileDescriptor.sync() }
                            wroteViaResolver = true
                        }
                    } catch (sec: SecurityException) {
                        capturedSecurity = sec
                        break
                    } catch (_: Exception) {
                    }
                }

                if (!wroteViaResolver && capturedSecurity == null) {
                    for (mode in listOf("wt", "w")) {
                        if (wroteViaResolver) break
                        try {
                            context.contentResolver.openOutputStream(targetWriteUri, mode)?.use { out ->
                                tempFile.inputStream().use { inp -> inp.copyTo(out) }
                                out.flush()
                                wroteViaResolver = true
                            }
                        } catch (sec: SecurityException) {
                            capturedSecurity = sec
                            break
                        } catch (_: Exception) {
                        }
                    }
                }

                if (wroteViaResolver) {
                    return TagWriteOutcome.Success(track.id, "Tags written to audio file.") to finalSize
                }
            }

            // 7. OS-appropriate permission recovery (MediaStore write request, runtime WRITE_EXTERNAL_STORAGE, or SAF folder write grant)
            val sec = capturedSecurity
            val resolvedMediaStoreUri = mediaUri?.takeIf { it.toString().startsWith("content://media/") }
            return when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && resolvedMediaStoreUri != null -> {
                    val pi = MediaStore.createWriteRequest(context.contentResolver, listOf(resolvedMediaStoreUri))
                    TagWriteOutcome.NeedsUserPermission(pi, track.id) to track.fileSizeBytes
                }
                Build.VERSION.SDK_INT == Build.VERSION_CODES.Q && sec is android.app.RecoverableSecurityException -> {
                    TagWriteOutcome.NeedsUserPermission(sec.userAction.actionIntent, track.id) to track.fileSizeBytes
                }
                Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q && !hasWritePermNow -> {
                    TagWriteOutcome.NeedsRuntimeStoragePermission(Manifest.permission.WRITE_EXTERNAL_STORAGE, track.id) to track.fileSizeBytes
                }
                else -> {
                    TagWriteOutcome.NeedsFolderWriteAccess(
                        trackId = track.id,
                        folderHint = folderHint,
                        reason = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                            "Android cannot write directly to this location (such as an SD card or protected folder). Select the folder containing \"${track.fileName}\" once to save changes."
                        } else {
                            "Select the folder containing \"${track.fileName}\" so Android grants Cadence write access."
                        }
                    ) to track.fileSizeBytes
                }
            }
        } catch (e: Exception) {
            TagWriteOutcome.Failure(track.id, e.localizedMessage ?: "Unexpected write error.") to track.fileSizeBytes
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    private fun applyTagsToPropertyMap(map: HashMap<String, Array<String>>, tags: EditableTrackTags) {
        fun putOrRemove(key: String, value: String) {
            val v = value.trim()
            if (v.isEmpty()) map.remove(key) else map[key] = arrayOf(v)
        }
        putOrRemove("TITLE", tags.title)
        putOrRemove("ARTIST", tags.artist)
        putOrRemove("ALBUM", tags.album)
        putOrRemove("ALBUMARTIST", tags.albumArtist)
        val trackVal = if (tags.totalTracks.isNotBlank() && tags.trackNumber.isNotBlank()) {
            "${tags.trackNumber.trim()}/${tags.totalTracks.trim()}"
        } else tags.trackNumber
        putOrRemove("TRACKNUMBER", trackVal)
        putOrRemove("TOTALTRACKS", tags.totalTracks)
        val discVal = if (tags.totalDiscs.isNotBlank() && tags.discNumber.isNotBlank()) {
            "${tags.discNumber.trim()}/${tags.totalDiscs.trim()}"
        } else tags.discNumber
        putOrRemove("DISCNUMBER", discVal)
        putOrRemove("TOTALDISCS", tags.totalDiscs)
        val dateVal = tags.releaseDate.ifBlank { tags.year }
        putOrRemove("DATE", dateVal)
        if (map.containsKey("YEAR")) putOrRemove("YEAR", tags.year)
        putOrRemove("ORIGINALDATE", tags.originalReleaseDate)
        putOrRemove("GENRE", tags.genre)
        putOrRemove("COMPOSER", tags.composer)
        putOrRemove("CONDUCTOR", tags.conductor)
        putOrRemove("COMMENT", tags.comment)
        putOrRemove("LYRICS", tags.lyrics)
        putOrRemove("COPYRIGHT", tags.copyright)
        putOrRemove("PUBLISHER", tags.publisher)
        putOrRemove("LABEL", tags.recordLabel)
        putOrRemove("ENCODEDBY", tags.encoder)
        putOrRemove("BPM", tags.bpm)
        putOrRemove("INITIALKEY", tags.musicalKey)
        putOrRemove("ISRC", tags.isrc)
        putOrRemove("GROUPING", tags.grouping)
        putOrRemove("SUBTITLE", tags.subtitle)
        putOrRemove("LANGUAGE", tags.language)
        putOrRemove("CADENCE_TAGS", tags.customTags)
        if (tags.isCompilation) map["COMPILATION"] = arrayOf("1") else map.remove("COMPILATION")
        if (tags.rating > 0) map["RATING"] = arrayOf(tags.rating.coerceIn(1, 5).toString()) else map.remove("RATING")
    }

    internal fun applyTagsToEntity(
        track: TrackEntity,
        tags: EditableTrackTags,
        removeArtwork: Boolean,
        replacedArtwork: Boolean,
        newFileSizeBytes: Long
    ): TrackEntity {
        val title = tags.title.ifBlank { track.title }
        val artist = tags.artist.ifBlank { "Unknown Artist" }
        val album = tags.album.ifBlank { "Unknown Album" }
        val year = (tags.year.toIntOrNull() ?: tags.releaseDate.take(4).toIntOrNull() ?: 0)
        return track.copy(
            title = title,
            artist = artist,
            album = album,
            albumArtist = tags.albumArtist,
            genre = tags.genre,
            composer = tags.composer,
            conductor = tags.conductor,
            comment = tags.comment,
            copyright = tags.copyright,
            publisher = tags.publisher,
            recordLabel = tags.recordLabel,
            encoder = tags.encoder,
            grouping = tags.grouping,
            subtitle = tags.subtitle,
            language = tags.language,
            customTags = tags.customTags.trim(),
            isrc = tags.isrc,
            musicalKey = tags.musicalKey,
            releaseDate = tags.releaseDate,
            originalReleaseDate = tags.originalReleaseDate,
            year = year,
            trackNumber = tags.trackNumber.toIntOrNull() ?: 0,
            totalTracks = tags.totalTracks.toIntOrNull() ?: 0,
            discNumber = tags.discNumber.toIntOrNull() ?: 0,
            totalDiscs = tags.totalDiscs.toIntOrNull() ?: 0,
            bpm = tags.bpm.toIntOrNull() ?: 0,
            isCompilation = tags.isCompilation,
            rating = tags.rating,
            fileSizeBytes = newFileSizeBytes,
            dateModifiedSec = System.currentTimeMillis() / 1000L,
            hasLyrics = tags.lyrics.isNotBlank() || track.hasLyrics,
            hasEmbeddedArtwork = when {
                removeArtwork -> false
                replacedArtwork -> true
                else -> track.hasEmbeddedArtwork
            },
            artworkUri = if (removeArtwork || replacedArtwork) null else track.artworkUri,
            normalizedSearch = TextNormalizer.buildTrackSearchIndex(
                title, artist, album, tags.albumArtist, tags.genre, tags.composer, track.folderName
            )
        )
    }

    private fun requiresLegacyWritePermission(): Boolean {
        val sdk = Build.VERSION.SDK_INT
        val isLegacy = sdk < Build.VERSION_CODES.Q ||
            (sdk == Build.VERSION_CODES.Q && runCatching { Environment.isExternalStorageLegacy() }.getOrDefault(false))
        if (!isLegacy) return false
        return ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
    }

    private fun tryAtomicSiblingReplace(tempFile: File, targetFile: File): Boolean {
        if (Build.VERSION.SDK_INT > Build.VERSION_CODES.Q) return false
        val parent = targetFile.parentFile ?: return false
        if (!parent.canWrite()) return false
        val siblingTmp = File(parent, ".${targetFile.name}.cadence_tmp")
        return try {
            tempFile.copyTo(siblingTmp, overwrite = true)
            if (siblingTmp.renameTo(targetFile)) {
                true
            } else {
                siblingTmp.delete()
                false
            }
        } catch (_: Exception) {
            runCatching { siblingTmp.delete() }
            false
        }
    }

    private fun writeTempToDocumentUri(tempFile: File, docUri: Uri): Boolean {
        for (mode in listOf("wt", "w", "rwt", "rw")) {
            val wrote = runCatching {
                context.contentResolver.openOutputStream(docUri, mode)?.use { out ->
                    tempFile.inputStream().use { inp -> inp.copyTo(out) }
                    out.flush()
                    true
                } ?: false
            }.getOrDefault(false)
            if (wrote) return true
        }
        for (mode in listOf("rw", "rwt", "w")) {
            val wrote = runCatching {
                context.contentResolver.openFileDescriptor(docUri, mode)?.use { pfd ->
                    FileOutputStream(pfd.fileDescriptor).use { fos ->
                        if (mode == "rw") runCatching { fos.channel.truncate(0L) }
                        tempFile.inputStream().use { inp -> inp.copyTo(fos) }
                        fos.flush()
                    }
                    true
                } ?: false
            }.getOrDefault(false)
            if (wrote) return true
        }
        return false
    }

    @Suppress("DEPRECATION")
    private fun resolveMediaStoreUriForTrack(track: TrackEntity, resolvedPath: String): Uri? {
        val rawUri = runCatching { Uri.parse(track.contentUri) }.getOrNull()
        if (rawUri != null && rawUri.scheme == ContentResolver.SCHEME_CONTENT &&
            rawUri.authority == MediaStore.AUTHORITY
        ) {
            return rawUri
        }
        val msId = track.mediaStoreId
        if (msId != null && msId > 0L) {
            return android.content.ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, msId)
        }
        if (resolvedPath.isNotBlank()) {
            val id = runCatching {
                context.contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    arrayOf(MediaStore.Audio.Media._ID),
                    "${MediaStore.Audio.Media.DATA} = ?",
                    arrayOf(resolvedPath),
                    null
                )?.use { c -> if (c.moveToFirst()) c.getLong(0) else null }
            }.getOrNull()
            if (id != null && id > 0L) {
                return android.content.ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
            }
        }
        return null
    }

    @Suppress("DEPRECATION")
    private fun resolveWritableFilePath(track: TrackEntity, uri: Uri): String {
        if (track.filePath.isNotBlank()) return track.filePath
        if (uri.scheme == ContentResolver.SCHEME_FILE) return uri.path.orEmpty()
        if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
            if (uri.authority == "com.android.externalstorage.documents") {
                val p = com.example.core.util.StorageAccessHelper.resolveSafFilePath(uri)
                if (p.isNotBlank()) return p
            }
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
                val queried = runCatching {
                    context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.DATA), null, null, null)?.use { c ->
                        if (c.moveToFirst()) c.getString(0) else null
                    }
                }.getOrNull()
                if (!queried.isNullOrBlank()) return queried
            }
        }
        return ""
    }

    companion object {
        internal fun extractLyricsValue(map: Map<String, Array<String>>): String {
            val priorityKeys = listOf(
                "SYNCEDLYRICS",
                "SYNCHRONIZEDLYRICS",
                "SYNCHRONIZED LYRICS",
                "SYLT",
                "WM/LYRICS_SYNCHRONISED",
                "LYRICS",
                "UNSYNCEDLYRICS",
                "UNSYNCED LYRICS",
                "USLT",
                "©LYR",
                "WM/LYRICS"
            )
            val candidates = LinkedHashSet<String>()
            for (targetKey in priorityKeys) {
                val arr = map[targetKey] ?: map.entries.firstOrNull { it.key.equals(targetKey, ignoreCase = true) }?.value
                val joined = arr?.mapNotNull { it.trim().takeIf(String::isNotEmpty) }?.joinToString("\n")
                if (!joined.isNullOrBlank()) candidates.add(joined.removePrefix("\uFEFF"))
            }
            val prefixes = listOf("LYRICS:", "UNSYNCEDLYRICS:", "SYNCEDLYRICS:", "USLT:", "SYLT:")
            for ((k, arr) in map) {
                val upper = k.uppercase()
                if (prefixes.any { upper.startsWith(it) } ||
                    upper.contains("LYRIC") ||
                    upper.contains("USLT") ||
                    upper.contains("SYLT") ||
                    upper.contains("©LYR")
                ) {
                    val joined = arr.mapNotNull { it.trim().takeIf(String::isNotEmpty) }.joinToString("\n")
                    if (joined.isNotBlank()) candidates.add(joined.removePrefix("\uFEFF"))
                }
            }
            if (candidates.isEmpty()) return ""
            val syncedRegex = Regex("\\[\\d{1,3}:\\d{2}(?:[.:]\\d{1,3})?]")
            return candidates.firstOrNull { syncedRegex.containsMatchIn(it) } ?: candidates.first()
        }

        internal fun firstVal(map: Map<String, Array<String>>, vararg keys: String): String {
            for (k in keys) {
                val v = map[k]?.firstOrNull()?.trim()
                if (!v.isNullOrEmpty()) return v
                val ci = map.entries.firstOrNull { it.key.equals(k, ignoreCase = true) }?.value
                    ?.firstOrNull()?.trim()
                if (!ci.isNullOrEmpty()) return ci
            }
            return ""
        }
    }

    private fun splitSlashPair(pairValue: String, fallbackTotal: String): Pair<String, String> {
        if (pairValue.contains("/")) {
            val parts = pairValue.split("/", limit = 2)
            return parts[0].trim() to parts[1].trim().ifBlank { fallbackTotal }
        }
        return pairValue.trim() to fallbackTotal.trim()
    }

    private fun parseReplayGainDb(raw: String): Float? {
        if (raw.isBlank()) return null
        return raw.lowercase().replace("db", "").trim().toFloatOrNull()
    }
}
