package com.example.data.scanner

import android.app.RecoverableSecurityException
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.IntentSender
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import java.io.BufferedInputStream
import java.io.InputStream
import com.example.core.util.AudioFormatSupport
import com.example.core.util.StorageAccessHelper
import com.example.core.util.TextNormalizer
import com.example.data.db.CadenceDatabase
import com.example.data.db.LyricsEntity
import com.example.data.db.ScanFolderEntity
import com.example.data.db.TrackEntity
import com.example.data.lyrics.LrcParser
import com.example.data.preferences.AppSettingsSnapshot
import com.example.data.preferences.SettingsRepository
import com.example.data.tagger.TagEditorEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import java.io.File
import kotlin.math.abs

data class ScanProgressState(
    val isScanning: Boolean = false,
    val scannedCount: Int = 0,
    val updatedCount: Int = 0,
    val statusText: String = "",
    val permissionModeLabel: String = ""
)

class LibraryScanner(
    private val context: Context,
    private val db: CadenceDatabase,
    private val settingsRepository: SettingsRepository,
    private val tagEditorEngine: TagEditorEngine
) {
    private val _scanState = MutableStateFlow(ScanProgressState())
    val scanState: StateFlow<ScanProgressState> = _scanState.asStateFlow()

    @Volatile
    var lastNewlyAddedTrackUris: List<String> = emptyList()
        private set

    suspend fun scanAll(forceMetadataRefresh: Boolean = false): Result<Int> = withContext(Dispatchers.IO) {
        if (_scanState.value.isScanning) return@withContext Result.success(0)
        lastNewlyAddedTrackUris = emptyList()
        val permStatus = StorageAccessHelper.detect(context)
        _scanState.value = ScanProgressState(
            isScanning = true,
            statusText = "Preparing audio scan...",
            permissionModeLabel = permStatus.summaryLabel
        )
        runCatching {
            val settings = settingsRepository.settingsFlow.first()
            if (settings.developerDemoModeEnabled) {
                _scanState.value = ScanProgressState(
                    isScanning = false,
                    scannedCount = 0,
                    updatedCount = 0,
                    statusText = "Demo Mode is active — local library scan paused.",
                    permissionModeLabel = permStatus.summaryLabel
                )
                return@runCatching 0
            }
            val dirCache = ScanDirectoryCache()
            val scanFolders = db.customizationAndCacheDao().getScanFoldersOnce()
            val excludedPaths = scanFolders.filter { it.isExcluded }.map { normalizeFolderRule(it.uriOrPath) }
            val includedSafFolders = scanFolders.filter { it.isTreeUri && !it.isExcluded }
            val includedPathFolders = scanFolders.filter { !it.isTreeUri && !it.isExcluded }
            val includedPathPrefixes = buildList {
                includedPathFolders.forEach { sf ->
                    val n = normalizeFolderRule(sf.uriOrPath)
                    if (n.isNotEmpty()) add(n)
                }
                includedSafFolders.forEach { sf ->
                    val resolved = runCatching {
                        StorageAccessHelper.resolveSafFilePath(Uri.parse(sf.uriOrPath))
                    }.getOrDefault("")
                    val n = normalizeFolderRule(resolved)
                    if (n.isNotEmpty()) add(n)
                }
            }.distinct()

            if (settings.scanOnlyUserFolders && includedSafFolders.isEmpty() && includedPathFolders.isEmpty()) {
                _scanState.value = ScanProgressState(
                    isScanning = false,
                    scannedCount = 0,
                    updatedCount = 0,
                    statusText = "No scan locations selected. Add a music folder in Setup or Library Settings.",
                    permissionModeLabel = permStatus.summaryLabel
                )
                return@runCatching 0
            }

            if (!permStatus.canScanLibrary && includedSafFolders.isEmpty()) {
                _scanState.value = ScanProgressState(
                    isScanning = false,
                    scannedCount = 0,
                    updatedCount = 0,
                    statusText = "Grant audio permission or add a music folder to scan your library.",
                    permissionModeLabel = permStatus.summaryLabel
                )
                return@runCatching 0
            }

            // Load ALL existing tracks (including unavailable) and clean up any prior duplicate rows first
            val allExistingRaw = db.trackDao().getAllTracksOnce()
            val allExisting = deduplicateDatabaseTracks(allExistingRaw)

            val existingByUri = HashMap<String, TrackEntity>(allExisting.size)
            val existingByPath = HashMap<String, TrackEntity>(allExisting.size)
            val existingBySig = HashMap<String, TrackEntity>(allExisting.size)
            for (t in allExisting) {
                existingByUri[t.contentUri] = t
                if (t.filePath.isNotBlank()) {
                    existingByPath.putIfAbsent(t.filePath.lowercase(), t)
                }
                if (t.fileSizeBytes > 0L && t.fileName.isNotBlank()) {
                    val sig = "${t.folderName.lowercase()}::${t.fileName.lowercase()}::${t.fileSizeBytes}"
                    existingBySig.putIfAbsent(sig, t)
                }
            }

            val seenUris = HashSet<String>(allExisting.size + 64)
            val seenPaths = HashSet<String>(allExisting.size + 64)
            val seenSignatures = HashSet<String>(allExisting.size + 64)
            val pendingUnmatchedTracks = mutableListOf<TrackEntity>()
            val newTracksBatch = mutableListOf<TrackEntity>()
            val updateTracksBatch = mutableListOf<TrackEntity>()
            val newlyAddedUrisInScan = LinkedHashSet<String>()
            val pendingLyricsByUri = LinkedHashMap<String, Pair<String, String>>() // contentUri -> (source, text)
            var scanned = 0
            var updated = 0

            suspend fun flushBatches(includeNewAndLyrics: Boolean = false) {
                val flushedByUri = HashMap<String, TrackEntity>(newTracksBatch.size + updateTracksBatch.size)
                if (updateTracksBatch.isNotEmpty()) {
                    val toUpdate = updateTracksBatch.toList()
                    db.trackDao().updateTracks(toUpdate)
                    toUpdate.forEach { flushedByUri[it.contentUri] = it }
                    updateTracksBatch.clear()
                }
                if (!includeNewAndLyrics) return

                if (newTracksBatch.isNotEmpty()) {
                    val toInsert = newTracksBatch.toList()
                    val rowIds = db.trackDao().insertNewTracks(toInsert)
                    rowIds.forEachIndexed { idx, rowId ->
                        val item = toInsert.getOrNull(idx)
                        if (rowId > 0L && item != null) {
                            newlyAddedUrisInScan.add(item.contentUri)
                            flushedByUri[item.contentUri] = item.copy(id = rowId)
                        }
                    }
                    newTracksBatch.clear()
                }
                if (pendingLyricsByUri.isNotEmpty()) {
                    val entries = pendingLyricsByUri.toMap()
                    pendingLyricsByUri.clear()

                    val unresolvedUris = entries.keys.filter { uriKey ->
                        flushedByUri[uriKey] == null && existingByUri[uriKey]?.takeIf { it.id > 0L } == null
                    }
                    val fetchedByUri = if (unresolvedUris.isNotEmpty()) {
                        val map = HashMap<String, TrackEntity>(unresolvedUris.size)
                        unresolvedUris.chunked(500).forEach { chunk ->
                            db.trackDao().getTracksByUris(chunk).forEach { t ->
                                map[t.contentUri] = t
                            }
                        }
                        map
                    } else {
                        emptyMap()
                    }

                    val resolvedPairs = ArrayList<Pair<TrackEntity, Pair<String, String>>>(entries.size)
                    for ((uriKey, payload) in entries) {
                        val trk = flushedByUri[uriKey]
                            ?: existingByUri[uriKey]?.takeIf { it.id > 0L }
                            ?: fetchedByUri[uriKey]
                            ?: continue
                        resolvedPairs.add(trk to payload)
                    }

                    if (resolvedPairs.isNotEmpty()) {
                        val existingLyricsByTrackId = HashMap<Long, LyricsEntity>(resolvedPairs.size)
                        resolvedPairs.map { it.first.id }.distinct().chunked(500).forEach { idChunk ->
                            db.lyricsDao().getLyricsForTrackIds(idChunk).forEach { lyr ->
                                existingLyricsByTrackId[lyr.trackId] = lyr
                            }
                        }
                        val lyricsToUpsert = ArrayList<LyricsEntity>(resolvedPairs.size)
                        val trackIdsToFlagHasLyrics = ArrayList<Long>(resolvedPairs.size)
                        val nowTs = System.currentTimeMillis()
                        for ((trk, payload) in resolvedPairs) {
                            val existingLyr = existingLyricsByTrackId[trk.id]
                            if (existingLyr?.userEdited == true) continue
                            val (src, rawText) = payload
                            val parsed = LrcParser.parse(rawText)
                            val plain = if (parsed.isSynced) parsed.lines.joinToString("\n") { it.text } else rawText
                            val synced = if (parsed.isSynced) rawText else ""
                            if (plain.isBlank() && synced.isBlank()) continue
                            lyricsToUpsert.add(
                                LyricsEntity(
                                    id = existingLyr?.id ?: 0L,
                                    trackId = trk.id,
                                    fallbackKey = TextNormalizer.fallbackLyricsKey(trk.title, trk.artist),
                                    plainLyrics = plain,
                                    syncedLrc = synced,
                                    isSynced = parsed.isSynced,
                                    source = src,
                                    storageMode = if (src == "external_lrc") "EXTERNAL_LRC" else "EMBEDDED_TAG",
                                    userEdited = false,
                                    updatedAt = nowTs
                                )
                            )
                            if (!trk.hasLyrics) {
                                trackIdsToFlagHasLyrics.add(trk.id)
                            }
                        }
                        if (lyricsToUpsert.isNotEmpty()) {
                            lyricsToUpsert.chunked(200).forEach { chunk ->
                                db.lyricsDao().upsertLyricsList(chunk)
                            }
                        }
                        if (trackIdsToFlagHasLyrics.isNotEmpty()) {
                            trackIdsToFlagHasLyrics.distinct().chunked(500).forEach { chunk ->
                                db.trackDao().setHasLyricsForIds(chunk, true)
                            }
                        }
                    }
                }
            }

            // 1. Scan MediaStore audio when read permission is granted (filtered to user locations if enabled)
            val shouldScanMediaStore = permStatus.hasMediaReadPermission &&
                (!settings.scanOnlyUserFolders || includedPathPrefixes.isNotEmpty())
            if (shouldScanMediaStore) {
                runCatching {
                    val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
                    } else {
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                    }

                    val projection = arrayOf(
                        MediaStore.Audio.Media._ID,
                        MediaStore.Audio.Media.TITLE,
                        MediaStore.Audio.Media.ARTIST,
                        MediaStore.Audio.Media.ALBUM,
                        MediaStore.Audio.Media.ALBUM_ID,
                        MediaStore.Audio.Media.DURATION,
                        MediaStore.Audio.Media.SIZE,
                        MediaStore.Audio.Media.DATE_ADDED,
                        MediaStore.Audio.Media.DATE_MODIFIED,
                        MediaStore.Audio.Media.DATA,
                        MediaStore.Audio.Media.TRACK,
                        MediaStore.Audio.Media.YEAR,
                        MediaStore.Audio.Media.DISPLAY_NAME
                    )

                    val minMs = settings.minTrackDurationSec * 1000L
                    val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.DURATION} >= ?"
                    val selectionArgs = arrayOf(minMs.toString())

                    context.contentResolver.query(
                        collection,
                        projection,
                        selection,
                        selectionArgs,
                        "${MediaStore.Audio.Media.DATE_ADDED} DESC"
                    )?.use { cursor ->
                        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                        val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                        val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                        val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                        val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                        val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                        val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                        val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                        val modCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
                        val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                        val trackCol = cursor.getColumnIndex(MediaStore.Audio.Media.TRACK)
                        val yearCol = cursor.getColumnIndex(MediaStore.Audio.Media.YEAR)
                        val nameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)

                        while (cursor.moveToNext()) {
                            val msId = cursor.getLong(idCol)
                            val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, msId)
                            val uriStr = contentUri.toString()
                            val filePath = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                            val fileName = (if (nameCol >= 0) cursor.getString(nameCol) else null)
                                ?: filePath.substringAfterLast('/').ifBlank { "audio_$msId" }
                            val folderPath = filePath.substringBeforeLast('/', "")
                            val folderName = folderPath.substringAfterLast('/', "Music")
                            val ext = fileName.substringAfterLast('.', "").uppercase()
                            val format = AudioFormatSupport.extensionToFormat(ext)

                            if (shouldSkipPath(folderPath, fileName, format, excludedPaths, settings, dirCache)) continue
                            if (settings.scanOnlyUserFolders && !matchesIncludedPrefixes(folderPath, includedPathPrefixes)) continue

                            val durationMs = cursor.getLong(durCol).coerceAtLeast(0L)
                            if (minMs > 0L && durationMs in 1 until minMs) continue

                            val fileSize = cursor.getLong(sizeCol).coerceAtLeast(0L)
                            val minSizeBytes = settings.minTrackSizeKb.coerceAtLeast(0) * 1024L
                            if (minSizeBytes > 0L && fileSize in 1L until minSizeBytes) continue
                            val normPath = filePath.lowercase()
                            val sigKey = "${folderName.lowercase()}::${fileName.lowercase()}::$fileSize"

                            if (uriStr in seenUris) continue
                            if (normPath.isNotEmpty() && normPath in seenPaths) continue

                            seenUris.add(uriStr)
                            if (normPath.isNotEmpty()) seenPaths.add(normPath)
                            if (fileSize > 0L) seenSignatures.add(sigKey)
                            scanned++

                            val dateAdded = cursor.getLong(addedCol)
                            val dateMod = cursor.getLong(modCol)
                            val existing = existingByUri[uriStr]
                                ?: normPath.takeIf { it.isNotEmpty() }?.let { existingByPath[it] }

                            val suspiciousDur = existing != null && isDurationSuspicious(
                                existing.durationMs, fileSize, existing.format, existing.bitrateKbps
                            )
                            val unchanged = !forceMetadataRefresh &&
                                existing != null &&
                                !suspiciousDur &&
                                existing.fileSizeBytes == fileSize &&
                                (abs(existing.dateModifiedSec - dateMod) <= 2L || dateMod <= 0L)

                            if (unchanged && existing != null) {
                                if (!existing.hasLyrics && settings.scanSidecarLrcFiles && existing.filePath.isNotBlank()) {
                                    readSidecarLrcFromPath(existing.filePath, dirCache)?.let { sidecar ->
                                        pendingLyricsByUri[uriStr] = "external_lrc" to sidecar
                                    }
                                }
                                if (!existing.isAvailable || existing.contentUri != uriStr || existing.mediaStoreId != msId) {
                                    updateTracksBatch.add(
                                        existing.copy(
                                            contentUri = uriStr,
                                            mediaStoreId = msId,
                                            isAvailable = true,
                                            lastScannedAt = System.currentTimeMillis()
                                        )
                                    )
                                    updated++
                                }
                                if (scanned % 80 == 0) {
                                    _scanState.value = ScanProgressState(true, scanned, updated, "Checking $fileName", permStatus.summaryLabel)
                                    yield()
                                }
                                continue
                            }

                            val albumId = cursor.getLong(albumIdCol)
                            val artUri = if (albumId > 0L) {
                                ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId).toString()
                            } else null

                            val fallbackTitle = cursor.getString(titleCol)?.takeIf { it.isNotBlank() }
                                ?: fileName.substringBeforeLast('.')
                            val fallbackArtist = cursor.getString(artistCol)?.takeIf { it.isNotBlank() && it != "<unknown>" }
                                ?: "Unknown Artist"
                            val fallbackAlbum = cursor.getString(albumCol)?.takeIf { it.isNotBlank() && it != "<unknown>" }
                                ?: "Unknown Album"
                            val fallbackYear = if (yearCol >= 0) cursor.getInt(yearCol) else 0
                            val rawTrack = if (trackCol >= 0) cursor.getInt(trackCol) else 0

                            val base = TrackEntity(
                                id = existing?.id ?: 0L,
                                mediaStoreId = msId,
                                contentUri = uriStr,
                                filePath = filePath,
                                fileName = fileName,
                                folderPath = folderPath,
                                folderName = folderName,
                                title = fallbackTitle,
                                artist = fallbackArtist,
                                album = fallbackAlbum,
                                year = fallbackYear,
                                trackNumber = rawTrack % 1000,
                                discNumber = rawTrack / 1000,
                                durationMs = durationMs,
                                fileSizeBytes = fileSize,
                                dateAddedSec = dateAdded,
                                dateModifiedSec = dateMod,
                                format = format,
                                codec = format,
                                albumId = albumId,
                                artworkUri = artUri,
                                isFavorite = existing?.isFavorite ?: false,
                                rating = existing?.rating ?: 0,
                                playCount = existing?.playCount ?: 0,
                                skipCount = existing?.skipCount ?: 0,
                                totalListenMs = existing?.totalListenMs ?: 0L,
                                lastPlayedAt = existing?.lastPlayedAt ?: 0L,
                                lastResumePosMs = existing?.lastResumePosMs ?: 0L,
                                perTrackSpeed = existing?.perTrackSpeed,
                                perTrackVolumeGain = existing?.perTrackVolumeGain ?: 1.0f,
                                colorLabel = existing?.colorLabel,
                                customTags = existing?.customTags.orEmpty(),
                                isAvailable = true,
                                lastScannedAt = System.currentTimeMillis()
                            )
                            val entity = enrichWithTagLib(
                                base = base,
                                uri = contentUri,
                                settings = settings,
                                preferEmbeddedArtwork = existing?.hasEmbeddedArtwork == true && existing.artworkUri == null,
                                dirCache = dirCache,
                                onDiscoveredLyrics = { src, text -> pendingLyricsByUri[uriStr] = src to text }
                            )
                            if (existing != null && existing.id > 0L) {
                                updateTracksBatch.add(entity)
                            } else {
                                pendingUnmatchedTracks.add(entity)
                            }
                            updated++

                            if (updateTracksBatch.size >= 80) {
                                flushBatches(includeNewAndLyrics = false)
                                _scanState.value = ScanProgressState(true, scanned, updated, "Indexed $scanned tracks...", permStatus.summaryLabel)
                                yield()
                            } else if (scanned % 80 == 0) {
                                _scanState.value = ScanProgressState(true, scanned, updated, "Indexed $scanned tracks...", permStatus.summaryLabel)
                                yield()
                            }
                        }
                    }
                }
            }

            // 2. Legacy Direct Filesystem scan (Android 7–9 or Android 10 legacy mode) for formats MediaStore skipped
            if (permStatus.hasDirectFileRead) {
                val roots = if (settings.scanOnlyUserFolders) {
                    includedPathPrefixes.map { File(it) }
                } else {
                    (listOfNotNull(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                    ) + includedPathFolders.map { File(it.uriOrPath) })
                }.distinctBy { runCatching { it.canonicalPath.lowercase() }.getOrDefault(it.absolutePath.lowercase()) }
                    .filter { it.exists() && it.isDirectory }
                for (root in roots) {
                    scanLegacyDirectDirectory(
                        rootDir = root,
                        excludedPaths = excludedPaths,
                        settings = settings,
                        forceMetadataRefresh = forceMetadataRefresh,
                        existingByUri = existingByUri,
                        existingByPath = existingByPath,
                        seenUris = seenUris,
                        seenPaths = seenPaths,
                        seenSignatures = seenSignatures,
                        newBatch = pendingUnmatchedTracks,
                        updateBatch = updateTracksBatch,
                        dirCache = dirCache,
                        onDiscoveredLyrics = { uriKey, src, text -> pendingLyricsByUri[uriKey] = src to text },
                        onProgress = { s, u, name ->
                            scanned += s
                            updated += u
                            if (scanned % 60 == 0 || u > 0) {
                                _scanState.value = ScanProgressState(true, scanned, updated, "Storage: $name", permStatus.summaryLabel)
                            }
                            if (updateTracksBatch.size >= 80) {
                                flushBatches(includeNewAndLyrics = false)
                                yield()
                            }
                        }
                    )
                }
            }

            // 3. Fast SAF Document Tree scan (strictly user-selected SAF locations)
            val activeSafFolders = includedSafFolders

            for (folder in activeSafFolders) {
                val treeUri = runCatching { Uri.parse(folder.uriOrPath) }.getOrNull() ?: continue
                if (!StorageAccessHelper.hasPersistedSafReadAccess(context, treeUri)) {
                    _scanState.value = ScanProgressState(
                        isScanning = true,
                        scannedCount = scanned,
                        updatedCount = updated,
                        statusText = "Folder access expired for ${folder.displayName}.",
                        permissionModeLabel = permStatus.summaryLabel
                    )
                    continue
                }
                scanSafTreeFast(
                    treeUri = treeUri,
                    rootDisplayName = folder.displayName,
                    excludedPaths = excludedPaths,
                    settings = settings,
                    forceMetadataRefresh = forceMetadataRefresh,
                    existingByUri = existingByUri,
                    existingByPath = existingByPath,
                    existingBySig = existingBySig,
                    seenUris = seenUris,
                    seenPaths = seenPaths,
                    seenSignatures = seenSignatures,
                    newBatch = pendingUnmatchedTracks,
                    updateBatch = updateTracksBatch,
                    dirCache = dirCache,
                    onDiscoveredLyrics = { uriKey, src, text -> pendingLyricsByUri[uriKey] = src to text },
                    onProgress = { s, u, name ->
                        scanned += s
                        updated += u
                        if (scanned % 25 == 0 || u > 0) {
                            _scanState.value = ScanProgressState(true, scanned, updated, "Folder: $name", permStatus.summaryLabel)
                        }
                        if (updateTracksBatch.size >= 80) {
                            flushBatches(includeNewAndLyrics = false)
                            yield()
                        }
                    }
                )
            }

            // Match moved/renamed files against unseen existing tracks BEFORE inserting as new rows
            val relinkedOldIds = HashSet<Long>()
            if (pendingUnmatchedTracks.isNotEmpty()) {
                val missingExisting = allExisting.filter { it.contentUri !in seenUris }
                val playlistRefIds = if (missingExisting.isNotEmpty()) {
                    db.trackDao().getPlaylistReferencedTrackIds().toHashSet()
                } else {
                    emptySet()
                }
                val relinkOutcome = relinkMovedOrRenamedTracks(
                    discovered = pendingUnmatchedTracks,
                    missingExisting = missingExisting,
                    prioritizedTrackIds = playlistRefIds
                )
                for (pair in relinkOutcome.relinked) {
                    val updatedExisting = pair.merged
                    relinkedOldIds.add(updatedExisting.id)
                    existingByUri[updatedExisting.contentUri] = updatedExisting
                    updateTracksBatch.add(updatedExisting)
                }
                if (relinkOutcome.unmatchedNew.isNotEmpty()) {
                    newTracksBatch.addAll(relinkOutcome.unmatchedNew)
                }
                pendingUnmatchedTracks.clear()
            }

            flushBatches(includeNewAndLyrics = true)

            // Chunk-safe missing marking (never crashes past 999 SQLite parameters)
            if (seenUris.isNotEmpty() || allExisting.isNotEmpty()) {
                val missingIds = allExisting
                    .filter { it.isAvailable && it.contentUri !in seenUris && it.id !in relinkedOldIds }
                    .map { it.id }
                missingIds.chunked(400).forEach { chunk ->
                    db.trackDao().markUnavailableByIds(chunk)
                }
            }

            lastNewlyAddedTrackUris = newlyAddedUrisInScan.toList()
            _scanState.value = ScanProgressState(
                isScanning = false,
                scannedCount = scanned,
                updatedCount = updated,
                statusText = if (updated == 0) {
                    "Up to date: $scanned tracks verified"
                } else {
                    "Completed: $scanned tracks indexed ($updated updated)"
                },
                permissionModeLabel = permStatus.summaryLabel
            )
            scanned
        }.also {
            if (it.isFailure) {
                _scanState.value = ScanProgressState(
                    isScanning = false,
                    scannedCount = 0,
                    updatedCount = 0,
                    statusText = "Scan failed: ${it.exceptionOrNull()?.localizedMessage}",
                    permissionModeLabel = permStatus.summaryLabel
                )
            }
        }
    }

    private suspend fun deduplicateDatabaseTracks(tracks: List<TrackEntity>): List<TrackEntity> {
        if (tracks.size <= 1) return tracks
        val keepList = ArrayList<TrackEntity>(tracks.size)
        val tracksToUpdate = mutableListOf<TrackEntity>()
        val deleteIds = mutableListOf<Long>()
        val refMigrations = mutableListOf<Pair<Long, Long>>()
        val byPath = HashMap<String, Int>(tracks.size)
        val bySig = HashMap<String, Int>(tracks.size)

        fun priority(t: TrackEntity): Int {
            var score = 0
            if (t.contentUri.startsWith("content://media/")) score += 100
            else if (t.contentUri.startsWith("file://")) score += 50
            if (t.isAvailable) score += 20
            if (t.playCount > 0) score += 10
            if (t.isFavorite || t.rating > 0) score += 10
            return score
        }

        for (t in tracks) {
            val normPath = t.filePath.trim().lowercase()
            val sig = if (t.fileSizeBytes > 0L && t.fileName.isNotBlank()) {
                "${t.folderName.lowercase()}::${t.fileName.lowercase()}::${t.fileSizeBytes}"
            } else ""

            val existingIdx = when {
                normPath.isNotEmpty() && normPath in byPath -> byPath[normPath]
                sig.isNotEmpty() && sig in bySig -> bySig[sig]
                else -> null
            }

            if (existingIdx == null) {
                val idx = keepList.size
                keepList.add(t)
                if (normPath.isNotEmpty()) byPath[normPath] = idx
                if (sig.isNotEmpty()) bySig[sig] = idx
            } else {
                val cur = keepList[existingIdx]
                val winner = if (priority(t) > priority(cur)) t else cur
                val loser = if (winner === t) cur else t
                val merged = winner.copy(
                    isFavorite = winner.isFavorite || loser.isFavorite,
                    rating = maxOf(winner.rating, loser.rating),
                    playCount = maxOf(winner.playCount, loser.playCount),
                    skipCount = maxOf(winner.skipCount, loser.skipCount),
                    totalListenMs = maxOf(winner.totalListenMs, loser.totalListenMs),
                    lastPlayedAt = maxOf(winner.lastPlayedAt, loser.lastPlayedAt),
                    lastResumePosMs = maxOf(winner.lastResumePosMs, loser.lastResumePosMs),
                    customTags = winner.customTags.ifBlank { loser.customTags },
                    artworkUri = winner.artworkUri ?: loser.artworkUri,
                    hasLyrics = winner.hasLyrics || loser.hasLyrics
                )
                keepList[existingIdx] = merged
                if (merged != winner) {
                    tracksToUpdate.add(merged)
                }
                if (loser.id > 0L && merged.id > 0L && loser.id != merged.id) {
                    refMigrations.add(loser.id to merged.id)
                }
                deleteIds.add(loser.id)
            }
        }

        if (tracksToUpdate.isNotEmpty()) {
            tracksToUpdate.chunked(200).forEach { chunk ->
                db.trackDao().updateTracks(chunk)
            }
        }
        if (refMigrations.isNotEmpty()) {
            for ((fromId, toId) in refMigrations) {
                db.trackDao().migrateTrackReferences(fromId, toId)
            }
        }
        if (deleteIds.isNotEmpty()) {
            deleteIds.chunked(400).forEach { chunk ->
                db.trackDao().deleteTracksByIds(chunk)
            }
        }
        return keepList
    }

    private class ScanDirectoryCache {
        val nomediaCache = HashMap<String, Boolean>(256)
        val lrcByDir = HashMap<String, Map<String, File>>(256)
        val folderCoverCache = HashMap<String, String?>(256)
    }

    private suspend fun scanLegacyDirectDirectory(
        rootDir: File,
        excludedPaths: List<String>,
        settings: AppSettingsSnapshot,
        forceMetadataRefresh: Boolean,
        existingByUri: Map<String, TrackEntity>,
        existingByPath: Map<String, TrackEntity>,
        seenUris: HashSet<String>,
        seenPaths: HashSet<String>,
        seenSignatures: HashSet<String>,
        newBatch: MutableList<TrackEntity>,
        updateBatch: MutableList<TrackEntity>,
        dirCache: ScanDirectoryCache,
        onDiscoveredLyrics: (String, String, String) -> Unit,
        onProgress: suspend (Int, Int, String) -> Unit
    ) {
        val stack = ArrayDeque<File>()
        val visited = HashSet<String>()
        stack.addLast(rootDir)
        val minMs = settings.minTrackDurationSec * 1000L
        val minSizeBytes = settings.minTrackSizeKb.coerceAtLeast(0) * 1024L

        while (stack.isNotEmpty()) {
            val dir = stack.removeFirst()
            val canonical = runCatching { dir.canonicalPath }.getOrDefault(dir.absolutePath)
            if (!visited.add(canonical)) continue
            val lowerDir = canonical.lowercase()
            if (lowerDir.contains("/android/data") || lowerDir.contains("/android/obb")) continue
            if (excludedPaths.any { lowerDir.startsWith(it) }) continue
            if (!settings.includeHiddenFolders && dir.name.startsWith(".")) continue

            val children = dir.listFiles() ?: continue
            if (settings.respectNomedia && children.any { it.name == ".nomedia" }) continue

            for (child in children) {
                val name = child.name
                if (!settings.includeHiddenFolders && name.startsWith(".")) continue
                if (child.isDirectory) {
                    stack.addLast(child)
                } else if (child.isFile) {
                    val filePath = child.absolutePath
                    val normPath = filePath.lowercase()
                    if (normPath in seenPaths) continue

                    val ext = name.substringAfterLast('.', "").uppercase()
                    val format = AudioFormatSupport.extensionToFormat(ext)
                    if (shouldSkipPath(canonical, name, format, excludedPaths, settings, dirCache)) continue

                    val fileSize = child.length().coerceAtLeast(0L)
                    if (minSizeBytes > 0L && fileSize in 1L until minSizeBytes) continue

                    val fileUri = Uri.fromFile(child)
                    val uriStr = fileUri.toString()
                    if (uriStr in seenUris) continue

                    val modSec = (child.lastModified() / 1000L).coerceAtLeast(0L)
                    val folderName = dir.name.ifBlank { "Music" }
                    val sigKey = "${folderName.lowercase()}::${name.lowercase()}::$fileSize"

                    seenPaths.add(normPath)
                    seenUris.add(uriStr)
                    if (fileSize > 0L) seenSignatures.add(sigKey)

                    val existing = existingByUri[uriStr] ?: existingByPath[normPath]
                    val suspiciousDur = existing != null && isDurationSuspicious(
                        existing.durationMs, fileSize, existing.format, existing.bitrateKbps
                    )
                    val unchanged = !forceMetadataRefresh &&
                        existing != null &&
                        !suspiciousDur &&
                        existing.fileSizeBytes == fileSize &&
                        (abs(existing.dateModifiedSec - modSec) <= 2L || modSec <= 0L)

                    if (unchanged && existing != null) {
                        if (!existing.hasLyrics && settings.scanSidecarLrcFiles && existing.filePath.isNotBlank()) {
                            readSidecarLrcFromPath(existing.filePath, dirCache)?.let { sidecar ->
                                onDiscoveredLyrics(uriStr, "external_lrc", sidecar)
                            }
                        }
                        if (!existing.isAvailable) {
                            updateBatch.add(existing.copy(isAvailable = true, lastScannedAt = System.currentTimeMillis()))
                            onProgress(1, 1, name)
                        } else {
                            onProgress(1, 0, name)
                        }
                        continue
                    }

                    val base = TrackEntity(
                        id = existing?.id ?: 0L,
                        contentUri = uriStr,
                        filePath = filePath,
                        fileName = name,
                        folderPath = canonical,
                        folderName = folderName,
                        title = name.substringBeforeLast('.'),
                        format = format,
                        codec = format,
                        fileSizeBytes = fileSize,
                        dateAddedSec = existing?.dateAddedSec?.takeIf { it > 0L } ?: modSec,
                        dateModifiedSec = modSec,
                        isFavorite = existing?.isFavorite ?: false,
                        rating = existing?.rating ?: 0,
                        playCount = existing?.playCount ?: 0,
                        skipCount = existing?.skipCount ?: 0,
                        totalListenMs = existing?.totalListenMs ?: 0L,
                        lastPlayedAt = existing?.lastPlayedAt ?: 0L,
                        lastResumePosMs = existing?.lastResumePosMs ?: 0L,
                        perTrackSpeed = existing?.perTrackSpeed,
                        perTrackVolumeGain = existing?.perTrackVolumeGain ?: 1.0f,
                        colorLabel = existing?.colorLabel,
                        customTags = existing?.customTags.orEmpty(),
                        isAvailable = true,
                        lastScannedAt = System.currentTimeMillis()
                    )
                    val enriched = enrichWithTagLib(
                        base = base,
                        uri = fileUri,
                        settings = settings,
                        dirCache = dirCache,
                        onDiscoveredLyrics = { src, text -> onDiscoveredLyrics(uriStr, src, text) }
                    )
                    if (minMs > 0L && enriched.durationMs in 1 until minMs) continue
                    if (enriched.durationMs == 0L && fileSize < 16_384L && minMs > 0L) continue

                    if (existing != null && existing.id > 0L) {
                        updateBatch.add(enriched)
                    } else {
                        newBatch.add(enriched)
                    }
                    onProgress(1, 1, name)
                }
            }
        }
    }

    private suspend fun scanSafTreeFast(
        treeUri: Uri,
        rootDisplayName: String,
        excludedPaths: List<String>,
        settings: AppSettingsSnapshot,
        forceMetadataRefresh: Boolean,
        existingByUri: Map<String, TrackEntity>,
        existingByPath: Map<String, TrackEntity>,
        existingBySig: Map<String, TrackEntity>,
        seenUris: HashSet<String>,
        seenPaths: HashSet<String>,
        seenSignatures: HashSet<String>,
        newBatch: MutableList<TrackEntity>,
        updateBatch: MutableList<TrackEntity>,
        dirCache: ScanDirectoryCache,
        onDiscoveredLyrics: (String, String, String) -> Unit,
        onProgress: suspend (Int, Int, String) -> Unit
    ) {
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return
        val resolver = context.contentResolver
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            DocumentsContract.Document.COLUMN_SIZE
        )

        data class DirNode(val docId: String, val folderName: String)
        val queue = ArrayDeque<DirNode>()
        val visitedDirs = HashSet<String>()
        queue.addLast(DirNode(rootDocId, rootDisplayName))
        val minMs = settings.minTrackDurationSec * 1000L

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (!visitedDirs.add(current.docId)) continue

            val dirPath = StorageAccessHelper.resolveExternalDocIdToPath(current.docId)
            val lowerDirPath = dirPath.lowercase()
            if (lowerDirPath.isNotEmpty() && excludedPaths.any { lowerDirPath.startsWith(it) }) continue

            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, current.docId)
            val subDirs = mutableListOf<DirNode>()
            data class SafFileEntry(
                val docId: String,
                val name: String,
                val mime: String,
                val modSec: Long,
                val sizeBytes: Long
            )
            val files = mutableListOf<SafFileEntry>()
            var hasNomedia = false

            runCatching {
                resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val modCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                    val sizeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)

                    while (cursor.moveToNext()) {
                        val docId = if (idCol >= 0) cursor.getString(idCol).orEmpty() else continue
                        val name = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else docId.substringAfterLast('/')
                        if (name.isBlank()) continue
                        if (name == ".nomedia") {
                            hasNomedia = true
                            if (settings.respectNomedia) break
                            continue
                        }
                        if (!settings.includeHiddenFolders && name.startsWith(".")) continue
                        val mime = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else ""

                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            subDirs.add(DirNode(docId, name))
                        } else {
                            val modMs = if (modCol >= 0 && !cursor.isNull(modCol)) cursor.getLong(modCol) else 0L
                            val size = if (sizeCol >= 0 && !cursor.isNull(sizeCol)) cursor.getLong(sizeCol) else 0L
                            files.add(
                                SafFileEntry(
                                    docId = docId,
                                    name = name,
                                    mime = mime,
                                    modSec = (modMs / 1000L).coerceAtLeast(0L),
                                    sizeBytes = size.coerceAtLeast(0L)
                                )
                            )
                        }
                    }
                }
            }

            if (settings.respectNomedia && hasNomedia) continue
            subDirs.forEach { queue.addLast(it) }

            val sidecarLrcByStem = HashMap<String, Uri>()
            if (settings.scanSidecarLrcFiles) {
                for (entry in files) {
                    if (entry.name.endsWith(".lrc", ignoreCase = true)) {
                        val stem = entry.name.substringBeforeLast('.').lowercase()
                        sidecarLrcByStem.putIfAbsent(
                            stem,
                            DocumentsContract.buildDocumentUriUsingTree(treeUri, entry.docId)
                        )
                    }
                }
            }
            val safFolderCoverUri: String? = if (settings.scanExternalFolderArt) {
                val imageEntry = folderCoverNames.firstNotNullOfOrNull { target ->
                    files.firstOrNull { f ->
                        f.sizeBytes > 512L &&
                            f.name.substringBeforeLast('.').equals(target, ignoreCase = true) &&
                            f.name.substringAfterLast('.', "").lowercase() in folderCoverExts
                    }
                }
                imageEntry?.let { DocumentsContract.buildDocumentUriUsingTree(treeUri, it.docId).toString() }
            } else null

            val minSizeBytes = settings.minTrackSizeKb.coerceAtLeast(0) * 1024L
            for (entry in files) {
                val ext = entry.name.substringAfterLast('.', "").uppercase()
                val format = AudioFormatSupport.extensionToFormat(ext)
                val isSupportedAudio = format in settings.enabledFormats ||
                    ext in settings.enabledFormats ||
                    (entry.mime.startsWith("audio/") && format in settings.enabledFormats)
                if (!isSupportedAudio) continue
                if (minSizeBytes > 0L && entry.sizeBytes in 1L until minSizeBytes) continue

                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, entry.docId)
                val uriStr = docUri.toString()
                val resolvedPath = StorageAccessHelper.resolveExternalDocIdToPath(entry.docId)
                val normPath = resolvedPath.lowercase()
                val resolvedFolderPath = resolvedPath.substringBeforeLast('/', "").ifBlank {
                    DocumentsContract.buildDocumentUriUsingTree(treeUri, current.docId).toString()
                }
                if (settings.ignoreWhatsAppAndVoiceNotes && isVoiceNoteOrWhatsAppPath(resolvedFolderPath, entry.name)) continue

                val sigKey = "${current.folderName.lowercase()}::${entry.name.lowercase()}::${entry.sizeBytes}"

                // Deduplicate against MediaStore / Direct filesystem / overlapping SAF trees
                if (uriStr in seenUris) continue
                if (normPath.isNotEmpty() && normPath in seenPaths) continue
                if (entry.sizeBytes > 0L && sigKey in seenSignatures) continue

                seenUris.add(uriStr)
                if (normPath.isNotEmpty()) seenPaths.add(normPath)
                if (entry.sizeBytes > 0L) seenSignatures.add(sigKey)

                val existing = existingByUri[uriStr]
                    ?: normPath.takeIf { it.isNotEmpty() }?.let { existingByPath[it] }
                    ?: entry.sizeBytes.takeIf { it > 0L }?.let { existingBySig[sigKey] }

                val siblingLrcUri = sidecarLrcByStem[entry.name.substringBeforeLast('.').lowercase()]

                val suspiciousDur = existing != null && isDurationSuspicious(
                    existing.durationMs, entry.sizeBytes, existing.format, existing.bitrateKbps
                )
                val unchanged = !forceMetadataRefresh &&
                    existing != null &&
                    !suspiciousDur &&
                    (existing.fileSizeBytes == entry.sizeBytes || entry.sizeBytes <= 0L) &&
                    (abs(existing.dateModifiedSec - entry.modSec) <= 2L || entry.modSec <= 0L)

                if (unchanged && existing != null) {
                    val activeKey = existing.contentUri
                    if (!existing.hasLyrics && settings.scanSidecarLrcFiles) {
                        val sidecar = readSidecarLrcFromPath(existing.filePath, dirCache) ?: readTextFromUri(siblingLrcUri)
                        if (!sidecar.isNullOrBlank()) {
                            onDiscoveredLyrics(activeKey, "external_lrc", sidecar)
                        }
                    }
                    if (!existing.isAvailable) {
                        updateBatch.add(existing.copy(isAvailable = true, lastScannedAt = System.currentTimeMillis()))
                        onProgress(1, 1, entry.name)
                    } else {
                        onProgress(1, 0, entry.name)
                    }
                    continue
                }

                val activeUriStr = existing?.contentUri?.takeIf { it.startsWith("content://media/") } ?: uriStr
                val base = TrackEntity(
                    id = existing?.id ?: 0L,
                    contentUri = activeUriStr,
                    filePath = resolvedPath.ifBlank { existing?.filePath.orEmpty() },
                    fileName = entry.name,
                    folderPath = resolvedFolderPath,
                    folderName = current.folderName,
                    title = entry.name.substringBeforeLast('.'),
                    format = format,
                    codec = format,
                    fileSizeBytes = entry.sizeBytes,
                    dateAddedSec = existing?.dateAddedSec?.takeIf { it > 0L } ?: entry.modSec,
                    dateModifiedSec = entry.modSec,
                    isFavorite = existing?.isFavorite ?: false,
                    rating = existing?.rating ?: 0,
                    playCount = existing?.playCount ?: 0,
                    skipCount = existing?.skipCount ?: 0,
                    totalListenMs = existing?.totalListenMs ?: 0L,
                    lastPlayedAt = existing?.lastPlayedAt ?: 0L,
                    lastResumePosMs = existing?.lastResumePosMs ?: 0L,
                    perTrackSpeed = existing?.perTrackSpeed,
                    perTrackVolumeGain = existing?.perTrackVolumeGain ?: 1.0f,
                    colorLabel = existing?.colorLabel,
                    customTags = existing?.customTags.orEmpty(),
                    isAvailable = true,
                    lastScannedAt = System.currentTimeMillis()
                )
                val enriched = enrichWithTagLib(
                    base = base,
                    uri = docUri,
                    settings = settings,
                    sidecarLrcUri = siblingLrcUri,
                    folderArtUriOverride = safFolderCoverUri,
                    dirCache = dirCache,
                    onDiscoveredLyrics = { src, text -> onDiscoveredLyrics(activeUriStr, src, text) }
                )
                if (minMs > 0L && enriched.durationMs in 1 until minMs) continue
                if (enriched.durationMs == 0L && entry.sizeBytes in 1L until 16_384L && minMs > 0L) continue

                if (existing != null && existing.id > 0L) {
                    updateBatch.add(enriched)
                } else {
                    newBatch.add(enriched)
                }
                onProgress(1, 1, entry.name)
            }
        }
    }

    private data class MmrSnapshot(
        val durationMs: Long = 0L,
        val hasEmbeddedArtwork: Boolean = false,
        val title: String = "",
        val artist: String = "",
        val album: String = "",
        val albumArtist: String = "",
        val genre: String = "",
        val year: Int = 0
    )

    private fun probeMmrSnapshot(uri: Uri, filePath: String = ""): MmrSnapshot {
        val mmr = MediaMetadataRetriever()
        return runCatching {
            if (filePath.isNotBlank() && File(filePath).exists()) {
                mmr.setDataSource(filePath)
            } else if (uri.scheme == ContentResolver.SCHEME_FILE) {
                mmr.setDataSource(uri.path)
            } else {
                mmr.setDataSource(context, uri)
            }
            val dur = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
            val art = mmr.embeddedPicture
            MmrSnapshot(
                durationMs = dur,
                hasEmbeddedArtwork = art != null && art.isNotEmpty(),
                title = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE).orEmpty().trim(),
                artist = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty().trim(),
                album = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM).orEmpty().trim(),
                albumArtist = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST).orEmpty().trim(),
                genre = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE).orEmpty().trim(),
                year = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)?.take(4)?.toIntOrNull() ?: 0
            )
        }.getOrDefault(MmrSnapshot()).also {
            runCatching { mmr.release() }
        }
    }

    private fun openAudioInputStream(uri: Uri, filePath: String = ""): InputStream? {
        if (filePath.isNotBlank()) {
            val f = File(filePath)
            if (f.exists() && f.canRead()) {
                return runCatching { f.inputStream() }.getOrNull()
            }
        }
        return runCatching { context.contentResolver.openInputStream(uri) }.getOrNull()
    }

    private fun probeExactAudioDurationFallback(
        uri: Uri,
        filePath: String,
        fileSizeBytes: Long,
        format: String,
        reportedBitrateKbps: Int
    ): Pair<Long, Int> {
        if (format.equals("MP3", ignoreCase = true)) {
            val mp3Exact = openAudioInputStream(uri, filePath)?.use { raw ->
                parseMp3ExactDurationFromStream(BufferedInputStream(raw, 64 * 1024))
            }
            if (mp3Exact != null && mp3Exact.first > 0L) {
                return mp3Exact
            }
        }
        // Generic MediaExtractor bitrate / track format fallback
        val extractor = MediaExtractor()
        var extDurMs = 0L
        var extBitrateKbps = reportedBitrateKbps
        runCatching {
            if (filePath.isNotBlank() && File(filePath).exists()) {
                extractor.setDataSource(filePath)
            } else {
                extractor.setDataSource(context, uri, null)
            }
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    if (fmt.containsKey(MediaFormat.KEY_DURATION)) {
                        extDurMs = (fmt.getLong(MediaFormat.KEY_DURATION) / 1000L).coerceAtLeast(0L)
                    }
                    if (fmt.containsKey(MediaFormat.KEY_BIT_RATE)) {
                        val bps = fmt.getInteger(MediaFormat.KEY_BIT_RATE)
                        if (bps > 8000) extBitrateKbps = bps / 1000
                    }
                    break
                }
            }
        }
        runCatching { extractor.release() }
        if (extDurMs > 0L && !isDurationSuspicious(extDurMs, fileSizeBytes, format, extBitrateKbps)) {
            return extDurMs to extBitrateKbps
        }
        if (fileSizeBytes > 0L && extBitrateKbps >= 32) {
            val estMs = (fileSizeBytes * 8L) / extBitrateKbps.toLong()
            if (estMs in 1000L..86_400_000L) {
                return estMs to extBitrateKbps
            }
        }
        return extDurMs to extBitrateKbps
    }

    private fun readSidecarLrcFromPath(
        filePath: String,
        dirCache: ScanDirectoryCache? = null
    ): String? {
        if (filePath.isBlank()) return null
        val audioFile = File(filePath)
        val parent = audioFile.parentFile ?: return null
        val stemLower = audioFile.nameWithoutExtension.lowercase()
        val target = if (dirCache != null) {
            val lrcMap = dirCache.lrcByDir.getOrPut(parent.absolutePath) {
                val listed = parent.listFiles() ?: return@getOrPut emptyMap()
                val map = HashMap<String, File>()
                for (f in listed) {
                    if (f.isFile && f.canRead() && f.extension.equals("lrc", ignoreCase = true)) {
                        map.putIfAbsent(f.nameWithoutExtension.lowercase(), f)
                    }
                }
                map
            }
            lrcMap[stemLower]
        } else {
            val exact = File(parent, "${audioFile.nameWithoutExtension}.lrc")
            if (exact.exists() && exact.canRead()) exact else {
                parent.listFiles()?.firstOrNull {
                    it.isFile && it.canRead() &&
                        it.extension.equals("lrc", ignoreCase = true) &&
                        it.nameWithoutExtension.equals(audioFile.nameWithoutExtension, ignoreCase = true)
                }
            }
        }
        return target?.let { f ->
            runCatching { f.readText(Charsets.UTF_8).removePrefix("\uFEFF") }.getOrNull()?.takeIf { it.isNotBlank() }
        }
    }

    private fun readTextFromUri(uri: Uri?): String? {
        if (uri == null) return null
        return runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText().removePrefix("\uFEFF")
            }
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    private suspend fun enrichWithTagLib(
        base: TrackEntity,
        uri: Uri,
        settings: AppSettingsSnapshot,
        sidecarLrcUri: Uri? = null,
        folderArtUriOverride: String? = null,
        preferEmbeddedArtwork: Boolean = false,
        dirCache: ScanDirectoryCache? = null,
        onDiscoveredLyrics: ((source: String, text: String) -> Unit)? = null
    ): TrackEntity {
        val read = tagEditorEngine.readTagsFromUri(uri)
        val t = read?.tags
        val tagLibArtPresent = read?.pictures?.isNotEmpty() == true
        val tagsMissing = t == null || (t.title.isBlank() && t.artist.isBlank() && base.title == base.fileName.substringBeforeLast('.'))
        val needMmr = read == null ||
            tagsMissing ||
            base.durationMs <= 0L ||
            isDurationSuspicious(base.durationMs, base.fileSizeBytes, base.format, read.bitrateKbps) ||
            (read.lengthSec > 0 && abs(base.durationMs - read.lengthSec * 1000L) > maxOf(10_000L, base.durationMs / 4L))
        val mmrSnap = if (needMmr) probeMmrSnapshot(uri, base.filePath) else MmrSnapshot()

        val rawBaseName = base.fileName.substringBeforeLast('.')
        val cleanFallbackTitle = if (settings.cleanFilenamesAsFallbackTitle && base.title == rawBaseName) {
            TextNormalizer.cleanFilenameFallbackTitle(rawBaseName)
        } else {
            base.title
        }

        val tagTitle = t?.title?.ifBlank { mmrSnap.title } ?: mmrSnap.title
        val tagArtist = t?.artist?.ifBlank { mmrSnap.artist } ?: mmrSnap.artist
        val tagAlbum = t?.album?.ifBlank { mmrSnap.album } ?: mmrSnap.album
        val tagAlbumArtist = t?.albumArtist?.ifBlank { mmrSnap.albumArtist } ?: mmrSnap.albumArtist
        val tagGenre = t?.genre?.ifBlank { mmrSnap.genre } ?: mmrSnap.genre

        val title = if (settings.preferEmbeddedTagsOverMediaStore) {
            tagTitle.ifBlank { cleanFallbackTitle }
        } else {
            base.title.takeIf { it.isNotBlank() && it != rawBaseName } ?: tagTitle.ifBlank { cleanFallbackTitle }
        }

        val artist = if (settings.preferEmbeddedTagsOverMediaStore) {
            tagArtist.ifBlank { base.artist }
        } else {
            base.artist.takeIf { it.isNotBlank() && !it.equals("Unknown Artist", true) } ?: tagArtist.ifBlank { base.artist }
        }

        val album = if (settings.preferEmbeddedTagsOverMediaStore) {
            tagAlbum.ifBlank { base.album }
        } else {
            base.album.takeIf { it.isNotBlank() && !it.equals("Unknown Album", true) } ?: tagAlbum.ifBlank { base.album }
        }

        val tagLenSec = read?.lengthSec ?: 0
        var resolvedBitrate = read?.bitrateKbps?.takeIf { it > 0 } ?: base.bitrateKbps
        var resolvedDurationMs = resolveAccurateDurationMs(
            mediaStoreDurationMs = base.durationMs,
            tagLibLengthSec = tagLenSec,
            mmrDurationMs = mmrSnap.durationMs,
            fileSizeBytes = base.fileSizeBytes,
            format = base.format,
            bitrateKbps = resolvedBitrate
        )
        if (resolvedDurationMs <= 0L || isDurationSuspicious(resolvedDurationMs, base.fileSizeBytes, base.format, resolvedBitrate)) {
            val (exactMs, exactBitrate) = probeExactAudioDurationFallback(
                uri = uri,
                filePath = base.filePath,
                fileSizeBytes = base.fileSizeBytes,
                format = base.format,
                reportedBitrateKbps = resolvedBitrate
            )
            if (exactBitrate > 0 && resolvedBitrate <= 0) resolvedBitrate = exactBitrate
            if (exactMs > 0L) resolvedDurationMs = exactMs
        }

        val hasEmbeddedArt = tagLibArtPresent || mmrSnap.hasEmbeddedArtwork || base.hasEmbeddedArtwork
        val folderArtUri = if (base.artworkUri.isNullOrBlank() && !hasEmbeddedArt && settings.scanExternalFolderArt) {
            val localFolderArt = if (dirCache != null && base.folderPath.isNotBlank() && !base.folderPath.startsWith("content://")) {
                dirCache.folderCoverCache.getOrPut(base.folderPath) { findFolderCoverArtUri(base.folderPath) }
            } else {
                findFolderCoverArtUri(base.folderPath)
            }
            localFolderArt ?: folderArtUriOverride
        } else null
        val useEmbeddedOverMediaStore = hasEmbeddedArt &&
            (preferEmbeddedArtwork || (tagLibArtPresent && settings.preferEmbeddedTagsOverMediaStore && base.artworkUri?.startsWith("content://media/") == true))
        val effectiveArtworkUri = if (useEmbeddedOverMediaStore) null else (base.artworkUri ?: folderArtUri)

        var discoveredLyrics = t?.lyrics?.takeIf { it.isNotBlank() }
        var lyricsSource = "embedded"
        if (settings.scanSidecarLrcFiles) {
            val sidecarText = readSidecarLrcFromPath(base.filePath, dirCache) ?: readTextFromUri(sidecarLrcUri)
            if (!sidecarText.isNullOrBlank() && (discoveredLyrics == null || !LrcParser.parse(discoveredLyrics).isSynced)) {
                discoveredLyrics = sidecarText
                lyricsSource = "external_lrc"
            }
        }
        if (!discoveredLyrics.isNullOrBlank()) {
            onDiscoveredLyrics?.invoke(lyricsSource, discoveredLyrics)
        }

        val year = t?.let { it.year.toIntOrNull() ?: it.releaseDate.take(4).toIntOrNull() }
            ?: mmrSnap.year.takeIf { it > 0 }
            ?: base.year
        return base.copy(
            title = title,
            artist = artist,
            album = album,
            albumArtist = tagAlbumArtist.ifBlank { base.albumArtist },
            genre = tagGenre.ifBlank { base.genre },
            composer = t?.composer ?: base.composer,
            conductor = t?.conductor ?: base.conductor,
            comment = t?.comment ?: base.comment,
            copyright = t?.copyright ?: base.copyright,
            publisher = t?.publisher ?: base.publisher,
            recordLabel = t?.recordLabel ?: base.recordLabel,
            encoder = t?.encoder ?: base.encoder,
            grouping = t?.grouping ?: base.grouping,
            subtitle = t?.subtitle ?: base.subtitle,
            language = t?.language ?: base.language,
            isrc = t?.isrc ?: base.isrc,
            musicalKey = t?.musicalKey ?: base.musicalKey,
            releaseDate = t?.releaseDate ?: base.releaseDate,
            originalReleaseDate = t?.originalReleaseDate ?: base.originalReleaseDate,
            year = year,
            trackNumber = t?.trackNumber?.toIntOrNull() ?: base.trackNumber,
            totalTracks = t?.totalTracks?.toIntOrNull() ?: base.totalTracks,
            discNumber = t?.discNumber?.toIntOrNull() ?: base.discNumber,
            totalDiscs = t?.totalDiscs?.toIntOrNull() ?: base.totalDiscs,
            bpm = t?.bpm?.let { com.example.player.VibeAnalyzer.parseBpmValue(it).takeIf { v -> v > 0 } } ?: base.bpm,
            isCompilation = t?.isCompilation ?: base.isCompilation,
            durationMs = resolvedDurationMs,
            bitrateKbps = resolvedBitrate,
            sampleRateHz = read?.sampleRateHz ?: base.sampleRateHz,
            channels = read?.channels ?: base.channels,
            replayGainTrackDb = read?.replayGainTrackDb ?: base.replayGainTrackDb,
            replayGainAlbumDb = read?.replayGainAlbumDb ?: base.replayGainAlbumDb,
            artworkUri = effectiveArtworkUri,
            hasEmbeddedArtwork = hasEmbeddedArt,
            hasLyrics = !discoveredLyrics.isNullOrBlank() || base.hasLyrics,
            rating = if (base.rating > 0) base.rating else (t?.rating ?: 0),
            normalizedSearch = TextNormalizer.buildTrackSearchIndex(
                title, artist, album, tagAlbumArtist.ifBlank { base.albumArtist },
                tagGenre.ifBlank { base.genre }, t?.composer ?: base.composer, base.folderName
            )
        )
    }

    suspend fun repairSuspiciousDurations(): Int = withContext(Dispatchers.IO) {
        val tracks = db.trackDao().getAllAvailableTracks()
        var fixedCount = 0
        for (t in tracks) {
            if (!isDurationSuspicious(t.durationMs, t.fileSizeBytes, t.format, t.bitrateKbps)) continue
            val uri = runCatching { Uri.parse(t.contentUri) }.getOrNull() ?: continue
            val read = tagEditorEngine.readTagsFromUri(uri)
            val mmrSnap = probeMmrSnapshot(uri, t.filePath)
            val bitrate = read?.bitrateKbps?.takeIf { it > 0 } ?: t.bitrateKbps
            var fixed = resolveAccurateDurationMs(
                mediaStoreDurationMs = t.durationMs,
                tagLibLengthSec = read?.lengthSec ?: 0,
                mmrDurationMs = mmrSnap.durationMs,
                fileSizeBytes = t.fileSizeBytes,
                format = t.format,
                bitrateKbps = bitrate
            )
            if (fixed <= 0L || isDurationSuspicious(fixed, t.fileSizeBytes, t.format, bitrate)) {
                val (exactMs, _) = probeExactAudioDurationFallback(
                    uri = uri,
                    filePath = t.filePath,
                    fileSizeBytes = t.fileSizeBytes,
                    format = t.format,
                    reportedBitrateKbps = bitrate
                )
                if (exactMs > 0L) fixed = exactMs
            }
            if (fixed > 0L && abs(fixed - t.durationMs) > 2000L) {
                db.trackDao().updateTrackDuration(t.id, fixed)
                fixedCount++
            }
        }
        fixedCount
    }

    private fun shouldSkipPath(
        folderPath: String,
        fileName: String,
        format: String,
        excludedPaths: List<String>,
        settings: AppSettingsSnapshot,
        dirCache: ScanDirectoryCache? = null
    ): Boolean {
        if (format !in settings.enabledFormats && fileName.substringAfterLast('.', "").uppercase() !in settings.enabledFormats) {
            return true
        }
        val lowerFolder = folderPath.lowercase()
        if (excludedPaths.any { lowerFolder.startsWith(it) }) return true
        if (settings.ignoreWhatsAppAndVoiceNotes && isVoiceNoteOrWhatsAppPath(folderPath, fileName)) {
            return true
        }
        if (!settings.includeHiddenFolders) {
            if (fileName.startsWith(".") || folderPath.split('/').any { it.startsWith(".") }) return true
        }
        if (settings.respectNomedia && folderPath.isNotBlank()) {
            val hasNomedia = dirCache?.nomediaCache?.getOrPut(folderPath) {
                File(folderPath, ".nomedia").exists()
            } ?: File(folderPath, ".nomedia").exists()
            if (hasNomedia) return true
        }
        return false
    }

    companion object {
        private val folderCoverNames = listOf("cover", "folder", "front", "album", "artwork", "albumart", "thumb")
        private val folderCoverExts = setOf("jpg", "jpeg", "png", "webp")

        internal fun findFolderCoverArtUri(folderPath: String): String? {
            if (folderPath.isBlank() || folderPath.startsWith("content://")) return null
            val dir = File(folderPath)
            if (!dir.exists() || !dir.isDirectory) return null
            val files = dir.listFiles()?.filter { it.isFile && it.length() > 512L } ?: return null
            for (target in folderCoverNames) {
                val match = files.firstOrNull { f ->
                    f.nameWithoutExtension.equals(target, ignoreCase = true) &&
                        f.extension.lowercase() in folderCoverExts
                }
                if (match != null) return Uri.fromFile(match).toString()
            }
            return null
        }

        internal fun isVoiceNoteOrWhatsAppPath(folderPath: String, fileName: String): Boolean {
            val lf = folderPath.lowercase()
            val ln = fileName.lowercase()
            return lf.contains("whatsapp voice notes") ||
                lf.contains("whatsapp audio/sent") ||
                lf.contains("/call recordings") ||
                lf.contains("/call_recordings") ||
                lf.contains("/voicenotes") ||
                lf.contains("/voice notes") ||
                lf.contains("telegram audio/voice") ||
                ln.startsWith("ptt-") ||
                ln.contains("-wa0")
        }

        internal fun isDurationSuspicious(
            durationMs: Long,
            fileSizeBytes: Long,
            format: String,
            bitrateKbps: Int
        ): Boolean {
            if (durationMs <= 0L) return true
            if (fileSizeBytes <= 0L) return false
            val upperFmt = format.uppercase()
            val isLossyCompressed = upperFmt in setOf("MP3", "M4A", "AAC", "OGG", "OPUS", "WMA")
            if (isLossyCompressed && fileSizeBytes < 40_000_000L && durationMs > 40L * 60_000L) {
                return true
            }
            val avgKbps = (fileSizeBytes * 8.0) / durationMs.toDouble()
            if (isLossyCompressed && durationMs > 90_000L && fileSizeBytes > 300_000L && avgKbps < 28.0) {
                return true
            }
            if (bitrateKbps >= 64 && durationMs > 90_000L && (avgKbps < (bitrateKbps * 0.25) || avgKbps > (bitrateKbps * 4.5))) {
                return true
            }
            return false
        }

        /**
         * Walks MPEG Audio frame headers directly from an InputStream so MP3s with corrupt Xing/VBRI
         * headers (e.g. a 3-min file claiming 90 minutes) resolve to their true duration and bitrate.
         */
        internal fun parseMp3ExactDurationFromStream(input: InputStream): Pair<Long, Int> {
            val header = ByteArray(10)
            var hRead = 0
            while (hRead < 10) {
                val r = input.read(header, hRead, 10 - hRead)
                if (r < 0) break
                hRead += r
            }
            val pushBack = ByteArray(10)
            var pushBackLen = 0
            if (hRead == 10 && header[0] == 'I'.code.toByte() && header[1] == 'D'.code.toByte() && header[2] == '3'.code.toByte()) {
                val tagSize = ((header[6].toInt() and 0x7F) shl 21) or
                    ((header[7].toInt() and 0x7F) shl 14) or
                    ((header[8].toInt() and 0x7F) shl 7) or
                    (header[9].toInt() and 0x7F)
                var toSkip = tagSize.toLong()
                while (toSkip > 0L) {
                    val skipped = input.skip(toSkip)
                    if (skipped > 0L) toSkip -= skipped
                    else if (input.read() < 0) break
                    else toSkip--
                }
            } else if (hRead > 0) {
                System.arraycopy(header, 0, pushBack, 0, hRead)
                pushBackLen = hRead
            }

            val chunk = ByteArray(64 * 1024)
            var carry = if (pushBackLen > 0) pushBack.copyOf(pushBackLen) else ByteArray(0)
            var totalMs = 0.0
            var totalBitrateSum = 0L
            var frameCount = 0

            val srMpeg1 = intArrayOf(44100, 48000, 32000, 0)
            val brV1L3 = intArrayOf(0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320, 0)
            val brV2L3 = intArrayOf(0, 8, 16, 24, 32, 40, 48, 56, 64, 80, 96, 112, 128, 144, 160, 0)
            val brV1L2 = intArrayOf(0, 32, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320, 384, 0)
            val brV1L1 = intArrayOf(0, 32, 64, 96, 128, 160, 192, 224, 256, 288, 320, 352, 384, 416, 448, 0)
            val brV2L1 = intArrayOf(0, 32, 48, 56, 64, 80, 96, 112, 128, 144, 160, 176, 192, 224, 256, 0)

            while (true) {
                val n = input.read(chunk)
                val buf = if (n > 0) {
                    ByteArray(carry.size + n).also {
                        System.arraycopy(carry, 0, it, 0, carry.size)
                        System.arraycopy(chunk, 0, it, carry.size, n)
                    }
                } else {
                    carry
                }
                if (buf.size < 4) break

                var pos = 0
                val limit = if (n > 0) buf.size - 4 else buf.size
                while (pos + 4 <= limit) {
                    val b0 = buf[pos].toInt() and 0xFF
                    val b1 = buf[pos + 1].toInt() and 0xFF
                    if (b0 == 0xFF && (b1 and 0xE0) == 0xE0) {
                        val b2 = buf[pos + 2].toInt() and 0xFF
                        val versionBits = (b1 ushr 3) and 0x03
                        val layerBits = (b1 ushr 1) and 0x03
                        val brIdx = (b2 ushr 4) and 0x0F
                        val srIdx = (b2 ushr 2) and 0x03
                        val padding = (b2 ushr 1) and 0x01
                        if (versionBits != 1 && layerBits != 0 && brIdx in 1..14 && srIdx in 0..2) {
                            val baseSr = srMpeg1[srIdx]
                            val sampleRate = when (versionBits) {
                                3 -> baseSr
                                2 -> baseSr / 2
                                0 -> baseSr / 4
                                else -> 0
                            }
                            val bitrateKbps = when {
                                versionBits == 3 && layerBits == 1 -> brV1L3[brIdx]
                                versionBits != 3 && layerBits == 1 -> brV2L3[brIdx]
                                versionBits == 3 && layerBits == 2 -> brV1L2[brIdx]
                                versionBits != 3 && layerBits == 2 -> brV2L3[brIdx]
                                versionBits == 3 && layerBits == 3 -> brV1L1[brIdx]
                                versionBits != 3 && layerBits == 3 -> brV2L1[brIdx]
                                else -> 0
                            }
                            if (sampleRate > 0 && bitrateKbps > 0) {
                                val samplesPerFrame = when {
                                    layerBits == 3 -> 384
                                    layerBits == 2 -> 1152
                                    versionBits == 3 -> 1152
                                    else -> 576
                                }
                                val frameBytes = when {
                                    layerBits == 3 -> ((12 * bitrateKbps * 1000) / sampleRate + padding) * 4
                                    layerBits == 1 && versionBits != 3 -> (72 * bitrateKbps * 1000) / sampleRate + padding
                                    else -> (144 * bitrateKbps * 1000) / sampleRate + padding
                                }
                                if (frameBytes >= 16) {
                                    totalMs += (samplesPerFrame.toDouble() * 1000.0) / sampleRate.toDouble()
                                    totalBitrateSum += bitrateKbps
                                    frameCount++
                                    pos += frameBytes
                                    continue
                                }
                            }
                        }
                    }
                    pos++
                }

                if (n <= 0) break
                val rem = (buf.size - pos).coerceAtLeast(0)
                carry = if (rem > 0) buf.copyOfRange(pos, buf.size) else ByteArray(0)
            }

            if (frameCount < 4) return 0L to 0
            val avgBr = (totalBitrateSum / frameCount).toInt()
            return totalMs.toLong() to avgBr
        }

        internal fun resolveAccurateDurationMs(
            mediaStoreDurationMs: Long,
            tagLibLengthSec: Int,
            mmrDurationMs: Long,
            fileSizeBytes: Long,
            format: String,
            bitrateKbps: Int
        ): Long {
            val tagMs = tagLibLengthSec * 1000L
            val candidates = listOf(mmrDurationMs, tagMs, mediaStoreDurationMs).filter { it > 0L }
            if (candidates.isEmpty()) return 0L
            val plausible = candidates.filterNot { isDurationSuspicious(it, fileSizeBytes, format, bitrateKbps) }
            if (plausible.isNotEmpty()) {
                // Prefer MMR if plausible, then TagLib, then MediaStore
                if (mmrDurationMs > 0L && mmrDurationMs in plausible) return mmrDurationMs
                if (tagMs > 0L && tagMs in plausible) return tagMs
                return plausible.first()
            }
            return mmrDurationMs.takeIf { it > 0L }
                ?: tagMs.takeIf { it > 0L }
                ?: mediaStoreDurationMs.coerceAtLeast(0L)
        }

        internal fun normalizeFolderRule(path: String): String =
            path.trim().trimEnd('/').lowercase()

        internal fun matchesIncludedPrefixes(folderPath: String, includedPrefixes: List<String>): Boolean {
            if (includedPrefixes.isEmpty()) return false
            val normFolder = normalizeFolderRule(folderPath)
            if (normFolder.isEmpty()) return false
            return includedPrefixes.any { rawPrefix ->
                val prefix = normalizeFolderRule(rawPrefix)
                prefix.isNotEmpty() && (normFolder == prefix || normFolder.startsWith("$prefix/"))
            }
        }

        internal data class RelinkedTrackPair(
            val oldTrack: TrackEntity,
            val discovered: TrackEntity,
            val merged: TrackEntity
        )

        internal data class RelinkOutcome(
            val relinked: List<RelinkedTrackPair>,
            val unmatchedNew: List<TrackEntity>
        )

        internal fun mergePreservedTrackFields(oldTrack: TrackEntity, discovered: TrackEntity): TrackEntity {
            return discovered.copy(
                id = oldTrack.id,
                dateAddedSec = oldTrack.dateAddedSec.takeIf { it > 0L } ?: discovered.dateAddedSec,
                isFavorite = oldTrack.isFavorite || discovered.isFavorite,
                rating = maxOf(oldTrack.rating, discovered.rating),
                playCount = maxOf(oldTrack.playCount, discovered.playCount),
                skipCount = maxOf(oldTrack.skipCount, discovered.skipCount),
                totalListenMs = maxOf(oldTrack.totalListenMs, discovered.totalListenMs),
                lastPlayedAt = maxOf(oldTrack.lastPlayedAt, discovered.lastPlayedAt),
                lastResumePosMs = maxOf(oldTrack.lastResumePosMs, discovered.lastResumePosMs),
                perTrackSpeed = oldTrack.perTrackSpeed ?: discovered.perTrackSpeed,
                perTrackVolumeGain = if (oldTrack.perTrackVolumeGain != 1.0f) oldTrack.perTrackVolumeGain else discovered.perTrackVolumeGain,
                colorLabel = oldTrack.colorLabel ?: discovered.colorLabel,
                customTags = oldTrack.customTags.ifBlank { discovered.customTags },
                hasLyrics = oldTrack.hasLyrics || discovered.hasLyrics,
                artworkUri = discovered.artworkUri ?: oldTrack.artworkUri,
                hasEmbeddedArtwork = discovered.hasEmbeddedArtwork || oldTrack.hasEmbeddedArtwork,
                isAvailable = true,
                lastScannedAt = System.currentTimeMillis()
            )
        }

        internal fun relinkMovedOrRenamedTracks(
            discovered: List<TrackEntity>,
            missingExisting: List<TrackEntity>,
            prioritizedTrackIds: Set<Long> = emptySet()
        ): RelinkOutcome {
            if (discovered.isEmpty() || missingExisting.isEmpty()) {
                return RelinkOutcome(relinked = emptyList(), unmatchedNew = discovered)
            }

            fun oldPriority(t: TrackEntity): Int {
                var score = 0
                if (t.id in prioritizedTrackIds) score += 1_000
                if (t.isAvailable) score += 100
                if (t.playCount > 0 || t.isFavorite || t.rating > 0) score += 50
                if (t.hasLyrics) score += 10
                return score
            }

            val orderedOld = missingExisting.sortedByDescending { oldPriority(it) }
            val claimedOldIndices = BooleanArray(orderedOld.size)
            val matchedDiscovered = BooleanArray(discovered.size)
            val relinked = ArrayList<RelinkedTrackPair>(minOf(discovered.size, orderedOld.size))

            val normOldTitle = Array(orderedOld.size) { TextNormalizer.normalizeForSearch(orderedOld[it].title) }
            val normOldArtist = Array(orderedOld.size) { TextNormalizer.normalizeForSearch(orderedOld[it].artist) }
            val oldFileNamesLower = Array(orderedOld.size) { orderedOld[it].fileName.trim().lowercase() }

            val normNewTitle = Array(discovered.size) { TextNormalizer.normalizeForSearch(discovered[it].title) }
            val normNewArtist = Array(discovered.size) { TextNormalizer.normalizeForSearch(discovered[it].artist) }
            val newFileNamesLower = Array(discovered.size) { discovered[it].fileName.trim().lowercase() }

            fun claim(dIdx: Int, oIdx: Int) {
                claimedOldIndices[oIdx] = true
                matchedDiscovered[dIdx] = true
                val oldT = orderedOld[oIdx]
                val newT = discovered[dIdx]
                relinked.add(
                    RelinkedTrackPair(
                        oldTrack = oldT,
                        discovered = newT,
                        merged = mergePreservedTrackFields(oldT, newT)
                    )
                )
            }

            // Pass 1: Exact durationMs + fileSizeBytes index (handles moves + pure renames)
            val oldByDurSize = HashMap<Pair<Long, Long>, MutableList<Int>>(orderedOld.size)
            for (oIdx in orderedOld.indices) {
                val o = orderedOld[oIdx]
                if (o.durationMs > 0L && o.fileSizeBytes > 0L) {
                    oldByDurSize.getOrPut(o.durationMs to o.fileSizeBytes) { ArrayList(2) }.add(oIdx)
                }
            }
            for (dIdx in discovered.indices) {
                val d = discovered[dIdx]
                if (d.durationMs <= 0L || d.fileSizeBytes <= 0L) continue
                val cands = oldByDurSize[d.durationMs to d.fileSizeBytes] ?: continue
                var bestO = -1
                var bestTie = Int.MIN_VALUE
                for (oIdx in cands) {
                    if (claimedOldIndices[oIdx]) continue
                    var tie = 0
                    if (normNewTitle[dIdx].isNotEmpty() && normNewTitle[dIdx] == normOldTitle[oIdx]) tie += 4
                    if (normNewArtist[dIdx].isNotEmpty() && normNewArtist[dIdx] == normOldArtist[oIdx]) tie += 2
                    if (newFileNamesLower[dIdx].isNotEmpty() && newFileNamesLower[dIdx] == oldFileNamesLower[oIdx]) tie += 2
                    if (tie > bestTie) {
                        bestTie = tie
                        bestO = oIdx
                    }
                }
                if (bestO >= 0) {
                    claim(dIdx, bestO)
                }
            }

            // Pass 2: Same normalized title + artist + close duration + similar size (handles ID3 edits + move/rename)
            val oldByTitleArtist = HashMap<Pair<String, String>, MutableList<Int>>(orderedOld.size)
            for (oIdx in orderedOld.indices) {
                if (claimedOldIndices[oIdx]) continue
                val tKey = normOldTitle[oIdx]
                if (tKey.isNotEmpty()) {
                    oldByTitleArtist.getOrPut(tKey to normOldArtist[oIdx]) { ArrayList(2) }.add(oIdx)
                }
            }
            for (dIdx in discovered.indices) {
                if (matchedDiscovered[dIdx]) continue
                val tKey = normNewTitle[dIdx]
                if (tKey.isEmpty()) continue
                val cands = oldByTitleArtist[tKey to normNewArtist[dIdx]] ?: continue
                val d = discovered[dIdx]
                var bestO = -1
                var bestScore = Long.MAX_VALUE
                for (oIdx in cands) {
                    if (claimedOldIndices[oIdx]) continue
                    val o = orderedOld[oIdx]
                    val durOk = o.durationMs <= 0L || d.durationMs <= 0L || abs(o.durationMs - d.durationMs) <= 2_500L
                    val sizeDiff = abs(o.fileSizeBytes - d.fileSizeBytes)
                    val maxSizeTol = maxOf(65_536L, o.fileSizeBytes / 40L)
                    val sizeOk = o.fileSizeBytes <= 0L || d.fileSizeBytes <= 0L || sizeDiff <= maxSizeTol
                    if (durOk && sizeOk) {
                        val score = abs(o.durationMs - d.durationMs) + (sizeDiff / 1024L)
                        if (score < bestScore) {
                            bestScore = score
                            bestO = oIdx
                        }
                    }
                }
                if (bestO >= 0) {
                    claim(dIdx, bestO)
                }
            }

            // Pass 3: Same filename across folder change + matching fileSizeBytes or close duration
            val oldByFileName = HashMap<String, MutableList<Int>>(orderedOld.size)
            for (oIdx in orderedOld.indices) {
                if (claimedOldIndices[oIdx]) continue
                val fn = oldFileNamesLower[oIdx]
                if (fn.isNotEmpty()) {
                    oldByFileName.getOrPut(fn) { ArrayList(2) }.add(oIdx)
                }
            }
            for (dIdx in discovered.indices) {
                if (matchedDiscovered[dIdx]) continue
                val fn = newFileNamesLower[dIdx]
                if (fn.isEmpty()) continue
                val cands = oldByFileName[fn] ?: continue
                val d = discovered[dIdx]
                var bestO = -1
                var bestScore = Long.MAX_VALUE
                for (oIdx in cands) {
                    if (claimedOldIndices[oIdx]) continue
                    val o = orderedOld[oIdx]
                    val exactSize = o.fileSizeBytes > 0L && d.fileSizeBytes > 0L && o.fileSizeBytes == d.fileSizeBytes
                    val closeDur = o.durationMs > 0L && d.durationMs > 0L && abs(o.durationMs - d.durationMs) <= 1_500L
                    if (exactSize || closeDur) {
                        val score = abs(o.durationMs - d.durationMs) + abs(o.fileSizeBytes - d.fileSizeBytes)
                        if (score < bestScore) {
                            bestScore = score
                            bestO = oIdx
                        }
                    }
                }
                if (bestO >= 0) {
                    claim(dIdx, bestO)
                }
            }

            // Pass 4: Exact fileSizeBytes unique or title/stem match when duration shifted slightly across scanners
            val oldBySize = HashMap<Long, MutableList<Int>>(orderedOld.size)
            for (oIdx in orderedOld.indices) {
                if (claimedOldIndices[oIdx]) continue
                val sz = orderedOld[oIdx].fileSizeBytes
                if (sz > 16_384L) {
                    oldBySize.getOrPut(sz) { ArrayList(2) }.add(oIdx)
                }
            }
            for (dIdx in discovered.indices) {
                if (matchedDiscovered[dIdx]) continue
                val d = discovered[dIdx]
                if (d.fileSizeBytes <= 16_384L) continue
                val cands = oldBySize[d.fileSizeBytes]?.filter { !claimedOldIndices[it] }.orEmpty()
                if (cands.isEmpty()) continue
                val exactTag = cands.firstOrNull { oIdx ->
                    normNewTitle[dIdx].isNotEmpty() &&
                        normNewTitle[dIdx] == normOldTitle[oIdx] &&
                        normNewArtist[dIdx] == normOldArtist[oIdx]
                }
                val chosen = exactTag ?: if (cands.size == 1 && (d.durationMs <= 0L || orderedOld[cands[0]].durationMs <= 0L || abs(d.durationMs - orderedOld[cands[0]].durationMs) <= 5_000L)) {
                    cands[0]
                } else {
                    -1
                }
                if (chosen >= 0) {
                    claim(dIdx, chosen)
                }
            }

            val unmatched = ArrayList<TrackEntity>()
            for (dIdx in discovered.indices) {
                if (!matchedDiscovered[dIdx]) {
                    unmatched.add(discovered[dIdx])
                }
            }
            return RelinkOutcome(relinked = relinked, unmatchedNew = unmatched)
        }
    }

    sealed class TrackDeleteOutcome {
        data object Deleted : TrackDeleteOutcome()
        data class NeedsPermission(val intentSender: IntentSender) : TrackDeleteOutcome()
        data class Failed(val reason: String) : TrackDeleteOutcome()
    }

    suspend fun deleteTrackSmart(track: TrackEntity): TrackDeleteOutcome = withContext(Dispatchers.IO) {
        val uri = Uri.parse(track.contentUri)
        val file = track.filePath.takeIf { it.isNotBlank() }?.let { File(it) }
        val permStatus = StorageAccessHelper.detect(context)

        // 1. Direct filesystem delete when legacy direct write is supported
        if (permStatus.hasDirectFileWrite && file != null && file.exists() && runCatching { file.delete() }.getOrDefault(false)) {
            db.trackDao().deleteTrackById(track.id)
            MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), null, null)
            return@withContext TrackDeleteOutcome.Deleted
        }

        // 2. Persisted SAF DocumentFile delete
        val safDoc = tagEditorEngine.findPersistedSafDocument(track)
        if (safDoc != null && runCatching { safDoc.delete() }.getOrDefault(false)) {
            db.trackDao().deleteTrackById(track.id)
            if (track.filePath.isNotBlank()) {
                MediaScannerConnection.scanFile(context, arrayOf(track.filePath), null, null)
            }
            return@withContext TrackDeleteOutcome.Deleted
        }

        // 3. ContentResolver delete with scoped storage consent fallback
        if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
            try {
                if (context.contentResolver.delete(uri, null, null) > 0) {
                    db.trackDao().deleteTrackById(track.id)
                    return@withContext TrackDeleteOutcome.Deleted
                }
            } catch (sec: SecurityException) {
                when {
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                        val pi = MediaStore.createDeleteRequest(context.contentResolver, listOf(uri))
                        return@withContext TrackDeleteOutcome.NeedsPermission(pi.intentSender)
                    }
                    Build.VERSION.SDK_INT == Build.VERSION_CODES.Q && sec is RecoverableSecurityException -> {
                        return@withContext TrackDeleteOutcome.NeedsPermission(sec.userAction.actionIntent.intentSender)
                    }
                }
            } catch (_: Exception) {
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val pi = runCatching {
                    MediaStore.createDeleteRequest(context.contentResolver, listOf(uri))
                }.getOrNull()
                if (pi != null) {
                    return@withContext TrackDeleteOutcome.NeedsPermission(pi.intentSender)
                }
            }
        }

        TrackDeleteOutcome.Failed(
            "Storage write permission needed. Please confirm the system permission dialog when prompted."
        )
    }

    suspend fun deleteTrackFile(track: TrackEntity): Result<Unit> = withContext(Dispatchers.IO) {
        when (val out = deleteTrackSmart(track)) {
            is TrackDeleteOutcome.Deleted -> Result.success(Unit)
            is TrackDeleteOutcome.NeedsPermission -> Result.failure(IllegalStateException("System confirmation required to delete file."))
            is TrackDeleteOutcome.Failed -> Result.failure(IllegalStateException(out.reason))
        }
    }

    suspend fun addSafFolder(treeUri: Uri, isExcluded: Boolean) = withContext(Dispatchers.IO) {
        val doc = DocumentFile.fromTreeUri(context, treeUri)
        val resolvedName = StorageAccessHelper.resolveSafFilePath(treeUri)
            .substringAfterLast('/', "")
            .ifBlank { doc?.name ?: treeUri.lastPathSegment ?: "Folder" }
        db.customizationAndCacheDao().upsertScanFolder(
            ScanFolderEntity(
                uriOrPath = treeUri.toString(),
                displayName = resolvedName,
                isTreeUri = true,
                isExcluded = isExcluded
            )
        )
    }

    suspend fun addPathFolder(folderPath: String, displayName: String) = withContext(Dispatchers.IO) {
        val cleanPath = folderPath.trimEnd('/')
        if (cleanPath.isBlank()) return@withContext
        db.customizationAndCacheDao().upsertScanFolder(
            ScanFolderEntity(
                uriOrPath = cleanPath,
                displayName = displayName.ifBlank { cleanPath.substringAfterLast('/', "Folder") },
                isTreeUri = false,
                isExcluded = false
            )
        )
    }

    suspend fun excludeFolderPath(folderPath: String, folderName: String) = withContext(Dispatchers.IO) {
        db.customizationAndCacheDao().upsertScanFolder(
            ScanFolderEntity(
                uriOrPath = folderPath,
                displayName = folderName,
                isTreeUri = false,
                isExcluded = true
            )
        )
        scanAll()
    }

    suspend fun includeFolderPath(folderPath: String) = withContext(Dispatchers.IO) {
        val existing = db.customizationAndCacheDao().getScanFoldersOnce()
        existing.filter { it.uriOrPath.equals(folderPath, ignoreCase = true) && it.isExcluded }
            .forEach { db.customizationAndCacheDao().deleteScanFolder(it.id) }
        scanAll()
    }
}
