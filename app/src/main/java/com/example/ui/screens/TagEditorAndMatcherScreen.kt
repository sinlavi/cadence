package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Checkbox
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Divider
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.LocalMinimumInteractiveComponentEnforcement
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Surface
import androidx.compose.material.Switch
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.model.EditableTrackTags
import com.example.core.model.MetadataCandidate
import com.example.core.model.ProviderId
import com.example.core.model.SmartField
import com.example.core.util.TextNormalizer
import com.example.data.db.TrackEntity
import com.example.data.metadata.MetadataLookupResult
import com.example.data.tagger.BatchFieldSelection
import com.example.data.tagger.ReadTagResult
import com.example.data.tagger.TagWriteOutcome
import com.example.player.VibeAnalyzer
import com.example.player.TrackVibeProfile
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceAutocompleteDropdown
import com.example.ui.components.CadenceButtonDefaults
import com.example.ui.components.CadenceContextualHintBanner
import com.example.ui.components.CadenceInlineSearchBar
import com.example.ui.components.CadenceStringTabStrip
import com.example.ui.components.CadenceSwipeDismissSnackbarHost
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.TrackArtwork
import com.example.ui.components.cleanUiTag
import com.example.ui.components.prepareArtworkBytesForEmbed
import com.example.ui.components.rememberRankedAutocompleteMatches
import com.example.ui.components.rememberStorageWritePermissionHelper
import com.example.ui.icons.AppIcons
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.cadenceButtonElevation
import com.example.ui.theme.cadenceSurfaceElevation
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterialApi::class)
@Composable
fun TagEditorScreen(
    trackIds: List<Long>,
    viewModel: MainViewModel,
    startInDetails: Boolean = false,
    autoFetchOnline: Boolean = false,
    onOpenVibeRadio: ((Long) -> Unit)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val history by viewModel.tagEditHistory.collectAsStateWithLifecycle()
    val libraryArtists by viewModel.artists.collectAsStateWithLifecycle()
    val libraryAlbums by viewModel.albums.collectAsStateWithLifecycle()
    val libraryAlbumArtists by viewModel.albumArtists.collectAsStateWithLifecycle()
    val libraryGenres by viewModel.genres.collectAsStateWithLifecycle()
    val libraryComposers by viewModel.composers.collectAsStateWithLifecycle()
    val allTracksForSuggestions by viewModel.allTracks.collectAsStateWithLifecycle()
    val indexedTitleSuggestions = remember(allTracksForSuggestions) { viewModel.libraryIndexedAutocompleteSuggestions(SmartField.TITLE) }
    val indexedArtistSuggestions = remember(allTracksForSuggestions, libraryArtists) { viewModel.libraryIndexedAutocompleteSuggestions(SmartField.ARTIST) }
    val indexedAlbumSuggestions = remember(allTracksForSuggestions, libraryAlbums) { viewModel.libraryIndexedAutocompleteSuggestions(SmartField.ALBUM) }
    val indexedAlbumArtistSuggestions = remember(allTracksForSuggestions, libraryAlbumArtists) { viewModel.libraryIndexedAutocompleteSuggestions(SmartField.ALBUM_ARTIST) }
    val indexedGenreSuggestions = remember(allTracksForSuggestions, libraryGenres) { viewModel.libraryIndexedAutocompleteSuggestions(SmartField.GENRE) }
    val indexedYearSuggestions = remember(allTracksForSuggestions) { viewModel.libraryIndexedAutocompleteSuggestions(SmartField.YEAR) }
    val indexedComposerSuggestions = remember(allTracksForSuggestions, libraryComposers) { viewModel.libraryIndexedAutocompleteSuggestions(SmartField.COMPOSER) }
    val indexedConductorSuggestions = remember(allTracksForSuggestions) { viewModel.libraryIndexedAutocompleteSuggestions(SmartField.CONDUCTOR) }
    val indexedLanguageSuggestions = remember(allTracksForSuggestions) { viewModel.libraryIndexedAutocompleteSuggestions(SmartField.LANGUAGE) }
    val indexedGroupingSuggestions = remember(allTracksForSuggestions) { viewModel.libraryIndexedAutocompleteSuggestions(SmartField.GROUPING) }
    val indexedRecordLabelSuggestions = remember(allTracksForSuggestions) { viewModel.libraryIndexedAutocompleteSuggestions(SmartField.RECORD_LABEL) }
    val indexedPublisherSuggestions = remember(allTracksForSuggestions) { viewModel.libraryIndexedAutocompleteSuggestions(SmartField.PUBLISHER) }
    val indexedCopyrightSuggestions = remember(allTracksForSuggestions) { viewModel.libraryIndexedAutocompleteSuggestions(SmartField.COPYRIGHT) }
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg

    var tracks by remember(trackIds) { mutableStateOf<List<TrackEntity>>(emptyList()) }
    var readResult by remember(trackIds) { mutableStateOf<ReadTagResult?>(null) }
    val isBatch = tracks.size > 1
    var activeTab by remember(trackIds, startInDetails) {
        mutableIntStateOf(if (startInDetails && trackIds.size == 1) 0 else 1) // 0 = Details, 1 = Edit
    }
    var initialTags by remember(trackIds) { mutableStateOf(EditableTrackTags()) }
    var tags by remember(trackIds) { mutableStateOf(EditableTrackTags()) }
    var batchSel by remember(trackIds) { mutableStateOf(BatchFieldSelection()) }
    var undoStack by remember(trackIds) { mutableStateOf<List<EditableTrackTags>>(emptyList()) }

    var artworkBytes by remember(trackIds) { mutableStateOf<ByteArray?>(null) }
    var artworkMime by remember(trackIds) { mutableStateOf("image/jpeg") }
    var artworkInfo by remember(trackIds) { mutableStateOf("Embedded or album cover") }
    var artworkModified by remember(trackIds) { mutableStateOf(false) }
    var removeArtwork by remember(trackIds) { mutableStateOf(false) }

    var showCoreSection by remember { mutableStateOf(true) }
    var showReleaseSection by remember { mutableStateOf(false) }
    var showCreditsSection by remember { mutableStateOf(true) }
    var showLyricsSection by remember { mutableStateOf(false) }

    var isLookingUp by remember { mutableStateOf(false) }
    var isDetectingVibe by remember(trackIds) { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var lookupCandidates by remember { mutableStateOf<List<MetadataCandidate>>(emptyList()) }
    var lookupNotices by remember { mutableStateOf<List<String>>(emptyList()) }
    var showMatcherDialog by remember { mutableStateOf(false) }
    var matcherQuery by remember { mutableStateOf("") }
    var matcherAlertMessage by remember { mutableStateOf<String?>(null) }
    var showTemplateDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    LaunchedEffect(isBatch) {
        if (isBatch && activeTab == 0) activeTab = 1
    }

    val hasUnsavedChanges = tracks.isNotEmpty() && (tags != initialTags || artworkModified || removeArtwork)

    val editedFieldCount = remember(tags, initialTags, artworkModified, removeArtwork) {
        var count = 0
        if (tags.title != initialTags.title) count++
        if (tags.artist != initialTags.artist) count++
        if (tags.album != initialTags.album) count++
        if (tags.albumArtist != initialTags.albumArtist) count++
        if (tags.genre != initialTags.genre) count++
        if (tags.year != initialTags.year || tags.releaseDate != initialTags.releaseDate) count++
        if (tags.trackNumber != initialTags.trackNumber || tags.totalTracks != initialTags.totalTracks) count++
        if (tags.discNumber != initialTags.discNumber || tags.totalDiscs != initialTags.totalDiscs) count++
        if (tags.recordLabel != initialTags.recordLabel) count++
        if (tags.publisher != initialTags.publisher) count++
        if (tags.copyright != initialTags.copyright) count++
        if (tags.originalReleaseDate != initialTags.originalReleaseDate) count++
        if (tags.isCompilation != initialTags.isCompilation) count++
        if (tags.composer != initialTags.composer) count++
        if (tags.conductor != initialTags.conductor) count++
        if (tags.bpm != initialTags.bpm) count++
        if (tags.musicalKey != initialTags.musicalKey) count++
        if (tags.isrc != initialTags.isrc) count++
        if (tags.subtitle != initialTags.subtitle) count++
        if (tags.encoder != initialTags.encoder) count++
        if (tags.grouping != initialTags.grouping) count++
        if (tags.language != initialTags.language) count++
        if (tags.comment != initialTags.comment) count++
        if (tags.rating != initialTags.rating) count++
        if (tags.lyrics != initialTags.lyrics) count++
        if (artworkModified || removeArtwork) count++
        count
    }

    fun attemptExit() {
        if (hasUnsavedChanges && !isSaving) {
            showDiscardDialog = true
        } else {
            onBack()
        }
    }

    BackHandler(enabled = hasUnsavedChanges && !isSaving) {
        showDiscardDialog = true
    }

    val writePermissionHelper = rememberStorageWritePermissionHelper { msg ->
        isSaving = false
        viewModel.showMessage(msg)
    }

    // Zero-permission Android Photo Picker for album artwork
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val prepared = prepareArtworkBytesForEmbed(context, uri)
                if (prepared != null && prepared.first.isNotEmpty()) {
                    val (bytes, mime) = prepared
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                    artworkBytes = bytes
                    artworkMime = mime
                    removeArtwork = false
                    artworkModified = true
                    artworkInfo = "Selected local image • ${opts.outWidth}×${opts.outHeight}px (${TextNormalizer.formatFileSize(bytes.size.toLong())})"
                } else {
                    viewModel.showMessage("Could not decode selected image.")
                }
            }
        }
    }

    val exportArtworkLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/jpeg")
    ) { uri ->
        if (uri != null && artworkBytes != null) {
            scope.launch(Dispatchers.IO) {
                context.contentResolver.openOutputStream(uri)?.use { it.write(artworkBytes!!) }
                viewModel.showMessage("Exported full-resolution artwork.")
            }
        }
    }

    suspend fun reloadLoadedTrackState() {
        val loaded = viewModel.container.database.trackDao().getTracksByIds(trackIds)
        tracks = loaded
        if (loaded.size == 1) {
            val t = loaded.first()
            val read = viewModel.container.tagEditorEngine.readTagsFromTrack(t)
            readResult = read
            if (read != null) {
                val loadedTags = read.tags.copy(
                    rating = if (read.tags.rating > 0) read.tags.rating else t.rating
                )
                initialTags = loadedTags
                tags = loadedTags
                val front = read.pictures.firstOrNull { it.pictureType.equals("Front Cover", ignoreCase = true) }
                    ?: read.pictures.firstOrNull()
                if (front != null) {
                    artworkBytes = front.data
                    artworkMime = front.mimeType
                    artworkInfo = "${read.artworkWidth}×${read.artworkHeight}px • ${front.mimeType} • ${TextNormalizer.formatFileSize(read.artworkByteSize.toLong())}"
                } else {
                    artworkBytes = null
                    artworkInfo = "No embedded artwork"
                }
            } else {
                val fallback = EditableTrackTags(
                    title = t.title, artist = t.artist, album = t.album,
                    albumArtist = t.albumArtist, genre = t.genre,
                    year = t.year.takeIf { it > 0 }?.toString().orEmpty(),
                    releaseDate = t.releaseDate,
                    originalReleaseDate = t.originalReleaseDate,
                    trackNumber = t.trackNumber.takeIf { it > 0 }?.toString().orEmpty(),
                    totalTracks = t.totalTracks.takeIf { it > 0 }?.toString().orEmpty(),
                    discNumber = t.discNumber.takeIf { it > 0 }?.toString().orEmpty(),
                    totalDiscs = t.totalDiscs.takeIf { it > 0 }?.toString().orEmpty(),
                    composer = t.composer,
                    conductor = t.conductor,
                    comment = t.comment,
                    copyright = t.copyright,
                    publisher = t.publisher,
                    recordLabel = t.recordLabel,
                    encoder = t.encoder,
                    bpm = t.bpm.takeIf { it > 0 }?.toString().orEmpty(),
                    musicalKey = t.musicalKey,
                    isrc = t.isrc,
                    grouping = t.grouping,
                    subtitle = t.subtitle,
                    language = t.language,
                    isCompilation = t.isCompilation,
                    rating = t.rating
                )
                initialTags = fallback
                tags = fallback
            }
            artworkModified = false
            removeArtwork = false
        } else if (loaded.isNotEmpty()) {
            val first = loaded.first()
            val batchInitial = EditableTrackTags(
                artist = if (loaded.all { it.artist == first.artist }) first.artist else "",
                album = if (loaded.all { it.album == first.album }) first.album else "",
                albumArtist = if (loaded.all { it.albumArtist == first.albumArtist }) first.albumArtist else "",
                genre = if (loaded.all { it.genre == first.genre }) first.genre else "",
                year = if (loaded.all { it.year == first.year && it.year > 0 }) first.year.toString() else ""
            )
            initialTags = batchInitial
            tags = batchInitial
            artworkModified = false
            removeArtwork = false
            artworkInfo = "Batch mode (${loaded.size} tracks)"
        }
    }

    LaunchedEffect(trackIds) {
        reloadLoadedTrackState()
    }

    fun updateTags(next: EditableTrackTags) {
        undoStack = (undoStack + tags).takeLast(15)
        tags = next
    }

    fun mergeCandidateIntoTags(base: EditableTrackTags, chosen: MetadataCandidate, batch: Boolean): EditableTrackTags =
        mergeMetadataCandidateIntoTags(base = base, chosen = chosen, batch = batch)

    fun runOnlineLookup(overrideQuery: String? = null, forceNetworkEnabled: Boolean = false) {
        val target = tracks.firstOrNull() ?: return
        if (overrideQuery == null && matcherQuery.isBlank()) {
            matcherQuery = listOf(target.artist, target.title)
                .filter { it.isNotBlank() && it != "Unknown Artist" }
                .joinToString(" ")
                .ifBlank { target.fileName }
        }
        val effectiveSettings = if (forceNetworkEnabled) settings.copy(networkLookupsEnabled = true) else settings
        showMatcherDialog = true
        if (!effectiveSettings.networkLookupsEnabled) {
            lookupCandidates = emptyList()
            lookupNotices = listOf("Online metadata lookups are disabled in Privacy settings.")
            isLookingUp = false
            return
        }
        isLookingUp = true
        scope.launch {
            val res = viewModel.container.metadataRepository.searchMetadata(target, effectiveSettings, overrideQuery)
            isLookingUp = false
            when (res) {
                is MetadataLookupResult.Success -> {
                    lookupCandidates = res.candidates
                    lookupNotices = res.providerNotices
                    showMatcherDialog = true
                }
                is MetadataLookupResult.OfflineOrDisabled -> {
                    lookupCandidates = emptyList()
                    lookupNotices = listOf(res.message)
                    showMatcherDialog = true
                }
            }
        }
    }

    var didAutoFetchOnline by remember(trackIds, autoFetchOnline) { mutableStateOf(false) }
    LaunchedEffect(tracks, autoFetchOnline) {
        if (autoFetchOnline && !didAutoFetchOnline && tracks.isNotEmpty()) {
            didAutoFetchOnline = true
            runOnlineLookup()
        }
    }

    fun saveMatchedCandidateDirectly(
        chosen: MetadataCandidate,
        downloadArtwork: Boolean,
        switchToEditorOnFinish: Boolean = false
    ) {
        if (tracks.isEmpty() || isSaving) return
        isSaving = true
        matcherAlertMessage = null
        scope.launch {
            try {
                val mergedTags = mergeCandidateIntoTags(tags, chosen, isBatch)
                val preparedArt = if (downloadArtwork && chosen.artworkUrl != null) {
                    viewModel.container.metadataRepository.downloadFullResArtworkBytes(chosen.artworkUrl)
                        ?.let { prepareArtworkBytesForEmbed(it) }
                } else null
                val artDownloadFailed = downloadArtwork && chosen.artworkUrl != null && preparedArt == null
                val artBytes = preparedArt?.first
                val artMime = preparedArt?.second ?: artworkMime

                if (!isBatch) {
                    val t = tracks.first()
                    when (val outcome = viewModel.container.tagEditorEngine.writeSingleTrackTags(
                        track = t,
                        newTags = mergedTags,
                        newArtworkBytes = artBytes,
                        newArtworkMime = artMime,
                        removeArtwork = false
                    )) {
                        is TagWriteOutcome.Success -> {
                            viewModel.container.playerConnection.refreshCurrentTrackFromDb(syncMediaMetadata = true)
                            reloadLoadedTrackState()
                            if (artBytes != null) {
                                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                                BitmapFactory.decodeByteArray(artBytes, 0, artBytes.size, opts)
                                artworkBytes = artBytes
                                artworkMime = artMime
                                artworkInfo = "From ${chosen.provider.displayName} • ${opts.outWidth}×${opts.outHeight}px"
                            }
                            showMatcherDialog = false
                            if (switchToEditorOnFinish) activeTab = 1
                            val msg = if (artDownloadFailed) {
                                "Saved tags from ${chosen.provider.displayName}, but cover art could not be downloaded."
                            } else {
                                "Saved metadata from ${chosen.provider.displayName}."
                            }
                            viewModel.showMessage(msg)
                        }
                        is TagWriteOutcome.NeedsUserPermission -> {
                            writePermissionHelper.requestPendingIntent(outcome.pendingIntent) {
                                saveMatchedCandidateDirectly(chosen, downloadArtwork, switchToEditorOnFinish)
                            }
                        }
                        is TagWriteOutcome.NeedsRuntimeStoragePermission -> {
                            writePermissionHelper.requestRuntimeStoragePermission {
                                saveMatchedCandidateDirectly(chosen, downloadArtwork, switchToEditorOnFinish)
                            }
                        }
                        is TagWriteOutcome.NeedsFolderWriteAccess -> {
                            writePermissionHelper.requestFolderWriteAccess(outcome.folderHint, outcome.reason) {
                                saveMatchedCandidateDirectly(chosen, downloadArtwork, switchToEditorOnFinish)
                            }
                        }
                        is TagWriteOutcome.Failure -> {
                            matcherAlertMessage = outcome.reason
                        }
                    }
                } else {
                    val directBatchSel = batchSel.copy(
                        artist = true,
                        album = !chosen.album.isNullOrBlank(),
                        albumArtist = !chosen.albumArtist.isNullOrBlank(),
                        genre = !chosen.genre.isNullOrBlank(),
                        year = chosen.year != null,
                        recordLabel = !chosen.recordLabel.isNullOrBlank()
                    )
                    val outcomes = viewModel.container.tagEditorEngine.writeBatchTrackTags(
                        tracks = tracks,
                        templateTags = mergedTags,
                        selection = directBatchSel,
                        newArtworkBytes = artBytes,
                        newArtworkMime = artMime,
                        removeArtwork = false
                    )
                    val okCount = outcomes.count { it is TagWriteOutcome.Success }
                    val fail = outcomes.filterIsInstance<TagWriteOutcome.Failure>()
                    val perm = outcomes.filterIsInstance<TagWriteOutcome.NeedsUserPermission>().firstOrNull()
                    val runtimePerm = outcomes.filterIsInstance<TagWriteOutcome.NeedsRuntimeStoragePermission>().firstOrNull()
                    val folderPerm = outcomes.filterIsInstance<TagWriteOutcome.NeedsFolderWriteAccess>().firstOrNull()
                    when {
                        runtimePerm != null -> {
                            writePermissionHelper.requestRuntimeStoragePermission {
                                saveMatchedCandidateDirectly(chosen, downloadArtwork, switchToEditorOnFinish)
                            }
                        }
                        folderPerm != null -> {
                            writePermissionHelper.requestFolderWriteAccess(folderPerm.folderHint, folderPerm.reason) {
                                saveMatchedCandidateDirectly(chosen, downloadArtwork, switchToEditorOnFinish)
                            }
                        }
                        perm != null -> {
                            writePermissionHelper.requestPendingIntent(perm.pendingIntent) {
                                saveMatchedCandidateDirectly(chosen, downloadArtwork, switchToEditorOnFinish)
                            }
                        }
                        okCount == 0 && fail.isNotEmpty() -> {
                            matcherAlertMessage = fail.first().reason
                        }
                        else -> {
                            if (okCount > 0) {
                                viewModel.container.playerConnection.refreshCurrentTrackFromDb(syncMediaMetadata = true)
                                reloadLoadedTrackState()
                                showMatcherDialog = false
                            }
                            val artNote = if (artDownloadFailed) " Cover art download failed." else ""
                            viewModel.showMessage("Saved metadata for $okCount/${tracks.size} tracks.$artNote${if (fail.isNotEmpty()) " ${fail.first().reason}" else ""}")
                        }
                    }
                }
            } finally {
                isSaving = false
            }
        }
    }

    fun applyMatchedCandidateToDraft(chosen: MetadataCandidate, downloadArtwork: Boolean) {
        showMatcherDialog = false
        activeTab = 1
        scope.launch {
            updateTags(mergeCandidateIntoTags(tags, chosen, isBatch))
            if (isBatch) {
                batchSel = batchSel.copy(
                    artist = true,
                    album = !chosen.album.isNullOrBlank(),
                    albumArtist = !chosen.albumArtist.isNullOrBlank(),
                    genre = !chosen.genre.isNullOrBlank(),
                    year = chosen.year != null
                )
            }
            var artFailed = false
            if (downloadArtwork && chosen.artworkUrl != null) {
                val prepared = viewModel.container.metadataRepository.downloadFullResArtworkBytes(chosen.artworkUrl)
                    ?.let { prepareArtworkBytesForEmbed(it) }
                if (prepared != null) {
                    val (bytes, mime) = prepared
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                    artworkBytes = bytes
                    artworkMime = mime
                    removeArtwork = false
                    artworkModified = true
                    artworkInfo = "From ${chosen.provider.displayName} • ${opts.outWidth}×${opts.outHeight}px"
                } else {
                    artFailed = true
                }
            }
            val msg = if (artFailed) {
                "Loaded metadata into editor, but cover art download failed."
            } else {
                "Loaded metadata preview from ${chosen.provider.displayName} into editor."
            }
            viewModel.showMessage(msg)
        }
    }

    fun executeSave() {
        if (tracks.isEmpty() || isSaving) return
        isSaving = true
        val artPayload = if (!removeArtwork && artworkModified) artworkBytes else null
        scope.launch {
            try {
                if (!isBatch) {
                    val t = tracks.first()
                    when (val outcome = viewModel.container.tagEditorEngine.writeSingleTrackTags(
                        track = t,
                        newTags = tags,
                        newArtworkBytes = artPayload,
                        newArtworkMime = artworkMime,
                        removeArtwork = removeArtwork
                    )) {
                        is TagWriteOutcome.Success -> {
                            viewModel.container.playerConnection.refreshCurrentTrackFromDb(syncMediaMetadata = true)
                            viewModel.showMessage(outcome.message)
                            onBack()
                        }
                        is TagWriteOutcome.NeedsUserPermission -> {
                            writePermissionHelper.requestPendingIntent(outcome.pendingIntent) { executeSave() }
                        }
                        is TagWriteOutcome.NeedsRuntimeStoragePermission -> {
                            writePermissionHelper.requestRuntimeStoragePermission { executeSave() }
                        }
                        is TagWriteOutcome.NeedsFolderWriteAccess -> {
                            writePermissionHelper.requestFolderWriteAccess(outcome.folderHint, outcome.reason) { executeSave() }
                        }
                        is TagWriteOutcome.Failure -> viewModel.showMessage(outcome.reason)
                    }
                } else {
                    val outcomes = viewModel.container.tagEditorEngine.writeBatchTrackTags(
                        tracks = tracks,
                        templateTags = tags,
                        selection = batchSel,
                        newArtworkBytes = artPayload,
                        newArtworkMime = artworkMime,
                        removeArtwork = removeArtwork
                    )
                    val okCount = outcomes.count { it is TagWriteOutcome.Success }
                    val fail = outcomes.filterIsInstance<TagWriteOutcome.Failure>()
                    val perm = outcomes.filterIsInstance<TagWriteOutcome.NeedsUserPermission>().firstOrNull()
                    val runtimePerm = outcomes.filterIsInstance<TagWriteOutcome.NeedsRuntimeStoragePermission>().firstOrNull()
                    val folderPerm = outcomes.filterIsInstance<TagWriteOutcome.NeedsFolderWriteAccess>().firstOrNull()
                    when {
                        runtimePerm != null -> {
                            writePermissionHelper.requestRuntimeStoragePermission { executeSave() }
                        }
                        folderPerm != null -> {
                            writePermissionHelper.requestFolderWriteAccess(folderPerm.folderHint, folderPerm.reason) { executeSave() }
                        }
                        perm != null -> {
                            writePermissionHelper.requestPendingIntent(perm.pendingIntent) { executeSave() }
                        }
                        else -> {
                            if (okCount > 0) {
                                viewModel.container.playerConnection.refreshCurrentTrackFromDb(syncMediaMetadata = true)
                            }
                            viewModel.showMessage("Updated $okCount/${tracks.size} tracks.${if (fail.isNotEmpty()) " ${fail.first().reason}" else ""}")
                            if (okCount > 0) onBack()
                        }
                    }
                }
            } finally {
                isSaving = false
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard Unsaved Changes?", style = MaterialTheme.typography.h6) },
            text = { Text("You have $editedFieldCount unsaved tag or artwork edit(s). Leave without writing changes to file?") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    onBack()
                }) { SingleLineButtonLabel("DISCARD", color = MaterialTheme.colors.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { SingleLineButtonLabel("KEEP EDITING") }
            }
        )
    }

    if (showMatcherDialog) {
        val currentTrackRef = tracks.firstOrNull()
        val openedFromViewer = !isBatch && activeTab == 0
        OnlineMetadataMatcherDialog(
            trackTitle = tags.title.ifBlank { currentTrackRef?.title.orEmpty() },
            trackArtist = tags.artist.ifBlank { currentTrackRef?.artist.orEmpty() },
            trackAlbum = tags.album.ifBlank { currentTrackRef?.album.orEmpty() },
            currentArtworkUri = currentTrackRef?.artworkUri,
            currentContentUri = currentTrackRef?.contentUri,
            currentTags = tags,
            isBatch = isBatch,
            batchTrackCount = tracks.size,
            query = matcherQuery,
            onQueryChange = { matcherQuery = it },
            candidates = lookupCandidates,
            notices = lookupNotices,
            isLookingUp = isLookingUp,
            isApplying = isSaving,
            networkAllowed = settings.networkLookupsEnabled,
            defaultSaveDirectly = openedFromViewer,
            showSaveDirectlyOption = true,
            alertMessage = matcherAlertMessage,
            onClearAlertMessage = { matcherAlertMessage = null },
            onEnableOnlineLookups = {
                viewModel.updateSettings { it.copy(networkLookupsEnabled = true) }
                runOnlineLookup(matcherQuery.ifBlank { null }, forceNetworkEnabled = true)
            },
            onSearch = { q -> runOnlineLookup(q) },
            onConfirmMatch = { chosen, downloadArt, saveDirectly ->
                if (saveDirectly) {
                    saveMatchedCandidateDirectly(
                        chosen = chosen,
                        downloadArtwork = downloadArt,
                        switchToEditorOnFinish = false
                    )
                } else {
                    applyMatchedCandidateToDraft(chosen, downloadArt)
                }
            },
            onDismiss = {
                if (!isSaving) {
                    matcherAlertMessage = null
                    showMatcherDialog = false
                }
            }
        )
    }

    if (showTemplateDialog) {
        FilenameTemplateDialog(
            tracks = tracks,
            viewModel = viewModel,
            writePermissionHelper = writePermissionHelper,
            onApplyParsedToSingle = { parsedMap ->
                updateTags(
                    tags.copy(
                        artist = parsedMap["artist"] ?: tags.artist,
                        title = parsedMap["title"] ?: tags.title,
                        album = parsedMap["album"] ?: tags.album,
                        trackNumber = parsedMap["track"] ?: tags.trackNumber,
                        year = parsedMap["year"] ?: tags.year
                    )
                )
            },
            onDismiss = { showTemplateDialog = false }
        )
    }

    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { Text("Tag Edit History & Rollback", style = MaterialTheme.typography.h6) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (history.isEmpty()) {
                        Text("No tag modifications recorded yet.", style = MaterialTheme.typography.body2)
                    } else {
                        history.take(25).forEach { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = CadenceSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Track #${entry.trackId}", style = MaterialTheme.typography.subtitle2)
                                    Text(if (entry.rolledBack) "Rolled back" else "Editable rollback snapshot", style = MaterialTheme.typography.caption, color = ext.subtleText)
                                }
                                if (!entry.rolledBack) {
                                    TextButton(onClick = {
                                        fun performRollback() {
                                            scope.launch {
                                                when (val r = viewModel.container.tagEditorEngine.rollbackTagEdit(entry)) {
                                                    is TagWriteOutcome.Success -> {
                                                        viewModel.container.playerConnection.refreshCurrentTrackFromDb(syncMediaMetadata = true)
                                                        viewModel.showMessage("Rolled back tags.")
                                                    }
                                                    is TagWriteOutcome.NeedsRuntimeStoragePermission -> {
                                                        writePermissionHelper.requestRuntimeStoragePermission { performRollback() }
                                                    }
                                                    is TagWriteOutcome.NeedsFolderWriteAccess -> {
                                                        writePermissionHelper.requestFolderWriteAccess(r.folderHint, r.reason) { performRollback() }
                                                    }
                                                    is TagWriteOutcome.NeedsUserPermission -> {
                                                        writePermissionHelper.requestPendingIntent(r.pendingIntent) { performRollback() }
                                                    }
                                                    is TagWriteOutcome.Failure -> viewModel.showMessage(r.reason)
                                                }
                                            }
                                        }
                                        performRollback()
                                    }) { SingleLineButtonLabel("ROLLBACK") }
                                }
                            }
                            Divider(color = ext.dividerColor)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showHistoryDialog = false }) { SingleLineButtonLabel("CLOSE") } }
        )
    }

    val singleTrack = if (!isBatch) tracks.firstOrNull() else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .testTag("tag_editor_screen")
    ) {
        TopAppBar(
            backgroundColor = ext.elevatedSurface,
            contentColor = MaterialTheme.colors.onSurface,
            elevation = 0.dp,
            title = {
                Column {
                    Text(
                        text = when {
                            isBatch -> "Batch Tag Editor (${tracks.size})"
                            activeTab == 0 -> "Track Info & Tags"
                            else -> "Tag Editor"
                        },
                        style = MaterialTheme.typography.h6,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (singleTrack != null) {
                        Text(
                            text = "${cleanUiTag(tags.title.ifBlank { singleTrack.title })} • ${cleanUiTag(tags.artist.ifBlank { singleTrack.artist })}",
                            style = MaterialTheme.typography.caption,
                            color = ext.subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(onClick = { attemptExit() }, modifier = Modifier.testTag("tag_editor_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                if (activeTab == 1 || isBatch) {
                    IconButton(
                        onClick = {
                            if (undoStack.isNotEmpty()) {
                                tags = undoStack.last()
                                undoStack = undoStack.dropLast(1)
                            }
                        },
                        enabled = undoStack.isNotEmpty()
                    ) { Icon(AppIcons.Undo, contentDescription = "Undo Edit") }
                    IconButton(onClick = { showTemplateDialog = true }) {
                        Icon(AppIcons.DriveFileRenameOutline, contentDescription = "Filename Templates")
                    }
                }
                IconButton(onClick = { showHistoryDialog = true }) {
                    Icon(AppIcons.History, contentDescription = "Edit History")
                }
                if (isLookingUp) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp).padding(4.dp), strokeWidth = 2.dp)
                } else {
                    IconButton(onClick = { runOnlineLookup() }, modifier = Modifier.testTag("tag_auto_match_btn")) {
                        Icon(AppIcons.CloudDownload, contentDescription = "Auto-Match Online Metadata")
                    }
                }
            }
        )

        // Single-track mode switcher: Details | Edit Tags (top tab strip like Home/Library)
        if (!isBatch) {
            CadenceStringTabStrip(
                tabs = listOf("Details", "Edit Tags"),
                selectedIndex = activeTab,
                onSelectTab = { activeTab = it },
                tabTags = listOf("tag_tab_details", "tag_tab_edit"),
                fullWidth = true
            )
        } else {
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
        }

        AnimatedContent(
            targetState = if (isBatch) 1 else activeTab,
            transitionSpec = {
                if (settings.themeConfig.reducedMotion || ext.isLiteSpeed) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(210, easing = FastOutSlowInEasing)) { w -> dir * (w / 5) } +
                        fadeIn(tween(210))) togetherWith
                        (slideOutHorizontally(tween(210, easing = FastOutSlowInEasing)) { w -> -dir * (w / 6) } +
                            fadeOut(tween(210)))
                }
            },
            label = "tag_screen_tab_content",
            modifier = Modifier.weight(1f)
        ) { currentTab ->
            if (currentTab == 0 && singleTrack != null) {
                TrackDetailsTabContent(
                    track = singleTrack,
                    tags = tags,
                    readResult = readResult,
                    artworkBytes = artworkBytes,
                    artworkInfo = artworkInfo,
                    removeArtwork = removeArtwork,
                    isLookingUpOnline = isLookingUp,
                    isDetectingVibe = isDetectingVibe,
                    hPad = hPad,
                    onGoToEditTab = { activeTab = 1 },
                    onFetchOnline = { runOnlineLookup() },
                    onDetectVibe = {
                        isDetectingVibe = true
                        scope.launch {
                            try {
                                val result = viewModel.detectTrackBpmAndKey(singleTrack)
                                if (result != null && (result.first > 0 || result.second.isNotBlank())) {
                                    val (detectedBpm, detectedKey) = result
                                    tags = tags.copy(
                                        bpm = if (detectedBpm > 0) detectedBpm.toString() else tags.bpm,
                                        musicalKey = detectedKey.ifBlank { tags.musicalKey }
                                    )
                                    val summary = listOfNotNull(
                                        detectedBpm.takeIf { it > 0 }?.let { "$it BPM" },
                                        detectedKey.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ")
                                    viewModel.showMessage("Detected $summary from audio.")
                                } else {
                                    viewModel.showMessage("Could not estimate BPM/key from this audio file.")
                                }
                            } finally {
                                isDetectingVibe = false
                            }
                        }
                    },
                    onOpenVibeRadio = onOpenVibeRadio?.let { cb -> { cb(singleTrack.id) } },
                    onPlayHarmonicMix = {
                        viewModel.playVibeMixForTrack(singleTrack)
                    },
                    onCopyText = { label, text ->
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                        viewModel.showMessage("Copied $label to clipboard.")
                    }
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colors.background)
                        .verticalScroll(rememberScrollState())
                        .testTag("tag_editor_edit_content")
                ) {
                    val missingCoreTags = tracks.isNotEmpty() && (
                        (!isBatch && (
                            tags.title.isBlank() ||
                                tags.artist.isBlank() ||
                                tags.artist.contains("unknown", ignoreCase = true) ||
                                tags.album.isBlank() ||
                                tags.album.contains("unknown", ignoreCase = true) ||
                                (artworkBytes == null && !removeArtwork)
                            )) ||
                            (isBatch && (
                                tracks.any {
                                    it.artist.isBlank() ||
                                        it.artist.contains("unknown", ignoreCase = true) ||
                                        it.album.isBlank() ||
                                        it.album.contains("unknown", ignoreCase = true) ||
                                        (!it.hasEmbeddedArtwork && it.artworkUri == null)
                                }
                            ))
                        )
                    if (missingCoreTags && !settings.hasDismissedTagEditorOnlineHint) {
                        CadenceContextualHintBanner(
                            title = if (isBatch) "Incomplete Tags in ${tracks.size} Tracks" else "Missing Tags or Cover Art",
                            message = "Auto-Match searches iTunes, Deezer & MusicBrainz to fill verified metadata and artwork.",
                            icon = AppIcons.AutoFixHigh,
                            actionLabel = "AUTO-MATCH",
                            onAction = { runOnlineLookup() },
                            onDismiss = {
                                viewModel.updateSettings { it.copy(hasDismissedTagEditorOnlineHint = true) }
                            },
                            horizontalPadding = hPad,
                            bannerTag = "tag_editor_online_hint_banner",
                            actionTag = "tag_editor_online_hint_action_btn",
                            dismissTag = "tag_editor_online_hint_dismiss_btn"
                        )
                    }

                    // Section 1: Full-width Artwork Studio Band
                    Surface(
                        color = MaterialTheme.colors.surface,
                        elevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "ARTWORK STUDIO",
                                    style = MaterialTheme.typography.overline,
                                    color = MaterialTheme.colors.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                if (artworkModified || removeArtwork) {
                                    Surface(
                                        color = MaterialTheme.colors.primary.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = if (removeArtwork) "WILL REMOVE" else "UPDATED",
                                            style = MaterialTheme.typography.overline,
                                            color = MaterialTheme.colors.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(CadenceSpacing.sm))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val bmp = remember(artworkBytes) {
                                    artworkBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                                }
                                Surface(
                                    shape = RoundedCornerShape(CadenceRadius.sm),
                                    border = BorderStroke(1.dp, ext.dividerColor),
                                    color = ext.elevatedSurface,
                                    modifier = Modifier.size(92.dp)
                                ) {
                                    if (bmp != null && !removeArtwork) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "Embedded Cover",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        val firstTrack = tracks.firstOrNull()
                                        TrackArtwork(
                                            if (removeArtwork) null else firstTrack?.artworkUri,
                                            if (removeArtwork) null else firstTrack?.contentUri,
                                            "Cover",
                                            Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                Spacer(Modifier.width(CadenceSpacing.md))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (removeArtwork) "Artwork Cleared" else "Album Cover",
                                        style = MaterialTheme.typography.subtitle1,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = artworkInfo,
                                        style = MaterialTheme.typography.caption,
                                        color = ext.subtleText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    CompositionLocalProvider(LocalMinimumInteractiveComponentEnforcement provides false) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(top = CadenceSpacing.sm)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    photoPickerLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                                shape = RoundedCornerShape(999.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Icon(AppIcons.Image, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(4.dp))
                                                SingleLineButtonLabel("Pick Cover", style = MaterialTheme.typography.caption)
                                            }
                                            if (artworkBytes != null && !removeArtwork) {
                                                OutlinedButton(
                                                    onClick = {
                                                        val name = TextNormalizer.sanitizeFilename("${tags.album.ifBlank { "cover" }}.jpg")
                                                        exportArtworkLauncher.launch(name)
                                                    },
                                                    shape = RoundedCornerShape(999.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    SingleLineButtonLabel("Export", style = MaterialTheme.typography.caption)
                                                }
                                            }
                                            if (artworkBytes != null || !isBatch) {
                                                IconButton(
                                                    onClick = {
                                                        removeArtwork = true
                                                        artworkModified = true
                                                        artworkBytes = null
                                                        artworkInfo = "Artwork will be removed on save"
                                                    },
                                                    modifier = Modifier.size(34.dp)
                                                ) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Remove Artwork", tint = ext.subtleText, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Spacer(Modifier.height(CadenceSpacing.sm))

                    // Quick Utilities Full-Width Band
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Surface(
                        color = MaterialTheme.colors.surface,
                        elevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                        ) {
                            OutlinedButton(
                                onClick = { runOnlineLookup() },
                                enabled = !isLookingUp,
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Icon(AppIcons.CloudDownload, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colors.primary)
                                Spacer(Modifier.width(5.dp))
                                SingleLineButtonLabel("Auto-Match", style = MaterialTheme.typography.caption, color = MaterialTheme.colors.primary)
                            }
                            OutlinedButton(
                                onClick = {
                                    updateTags(
                                        tags.copy(
                                            title = TextNormalizer.toTitleCase(tags.title),
                                            artist = TextNormalizer.toTitleCase(tags.artist),
                                            album = TextNormalizer.toTitleCase(tags.album),
                                            albumArtist = TextNormalizer.toTitleCase(tags.albumArtist),
                                            genre = TextNormalizer.toTitleCase(tags.genre)
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Icon(AppIcons.AutoFixHigh, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                SingleLineButtonLabel("Title Case", style = MaterialTheme.typography.caption)
                            }
                            OutlinedButton(
                                onClick = {
                                    updateTags(tags.copy(albumArtist = tags.artist))
                                    if (isBatch) batchSel = batchSel.copy(albumArtist = true)
                                },
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                SingleLineButtonLabel("Artist → Album Artist", style = MaterialTheme.typography.caption)
                            }
                            OutlinedButton(
                                onClick = { showTemplateDialog = true },
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Icon(AppIcons.DriveFileRenameOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                SingleLineButtonLabel("From Filename", style = MaterialTheme.typography.caption)
                            }
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Spacer(Modifier.height(CadenceSpacing.sm))

                    if (isBatch) {
                            TagSectionCard(
                                title = "Batch Rules (${tracks.size} Tracks)",
                                badge = "ACTIVE",
                                expanded = true,
                                onToggle = {},
                                horizontalPadding = hPad
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = batchSel.autoIncrementTrackNumber,
                                        onCheckedChange = { batchSel = batchSel.copy(autoIncrementTrackNumber = it) }
                                    )
                                    Text("Auto-increment track numbers (1..${tracks.size})", style = MaterialTheme.typography.body2)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = batchSel.setTotalTracksToBatchSize,
                                        onCheckedChange = { batchSel = batchSel.copy(setTotalTracksToBatchSize = it) }
                                    )
                                    Text("Set total tracks to ${tracks.size}", style = MaterialTheme.typography.body2)
                                }
                            }
                        }

                        // Section 2: Core Metadata
                        val corePopulatedCount = listOf(
                            tags.title, tags.artist, tags.album, tags.albumArtist,
                            tags.genre, tags.year, tags.trackNumber, tags.discNumber
                        ).count { it.isNotBlank() }

                        TagSectionCard(
                            title = "Core Track Metadata",
                            badge = "$corePopulatedCount/8",
                            expanded = showCoreSection,
                            onToggle = { showCoreSection = !showCoreSection },
                            horizontalPadding = hPad
                        ) {
                            if (!isBatch) {
                                TagFieldRow("Title", tags.title, false, false, onCheck = {}, indexedSuggestions = indexedTitleSuggestions) {
                                    updateTags(tags.copy(title = it))
                                }
                            }
                            TagFieldRow("Artist", tags.artist, isBatch, batchSel.artist, { batchSel = batchSel.copy(artist = it) }, indexedSuggestions = indexedArtistSuggestions) {
                                updateTags(tags.copy(artist = it))
                                if (isBatch) batchSel = batchSel.copy(artist = true)
                            }
                            TagFieldRow("Album", tags.album, isBatch, batchSel.album, { batchSel = batchSel.copy(album = it) }, indexedSuggestions = indexedAlbumSuggestions) {
                                updateTags(tags.copy(album = it))
                                if (isBatch) batchSel = batchSel.copy(album = true)
                            }
                            TagFieldRow("Album Artist", tags.albumArtist, isBatch, batchSel.albumArtist, { batchSel = batchSel.copy(albumArtist = it) }, indexedSuggestions = indexedAlbumArtistSuggestions) {
                                updateTags(tags.copy(albumArtist = it))
                                if (isBatch) batchSel = batchSel.copy(albumArtist = true)
                            }
                            TagFieldRow("Genre", tags.genre, isBatch, batchSel.genre, { batchSel = batchSel.copy(genre = it) }, indexedSuggestions = indexedGenreSuggestions) {
                                updateTags(tags.copy(genre = it))
                                if (isBatch) batchSel = batchSel.copy(genre = true)
                            }
                            TagFieldRow(
                                label = "Year / Release Date",
                                value = tags.releaseDate.ifBlank { tags.year },
                                showCheckbox = isBatch,
                                checked = batchSel.year,
                                onCheck = { batchSel = batchSel.copy(year = it) },
                                keyboardType = KeyboardType.Number,
                                indexedSuggestions = indexedYearSuggestions
                            ) {
                                updateTags(tags.copy(year = it.take(4), releaseDate = it))
                                if (isBatch) batchSel = batchSel.copy(year = true)
                            }

                            if (!isBatch) {
                                Row(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                                    OutlinedTextField(
                                        value = tags.trackNumber,
                                        onValueChange = { updateTags(tags.copy(trackNumber = it)) },
                                        label = { Text("Track #") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = tags.totalTracks,
                                        onValueChange = { updateTags(tags.copy(totalTracks = it)) },
                                        label = { Text("Of Total") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                                    OutlinedTextField(
                                        value = tags.discNumber,
                                        onValueChange = { updateTags(tags.copy(discNumber = it)) },
                                        label = { Text("Disc #") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = tags.totalDiscs,
                                        onValueChange = { updateTags(tags.copy(totalDiscs = it)) },
                                        label = { Text("Of Total") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                }
                            }
                        }

                        // Section 3: Credits & Musical Tags
                        val creditsPopulatedCount = listOf(
                            tags.composer, tags.conductor, tags.bpm, tags.musicalKey,
                            tags.isrc, tags.grouping, tags.language, tags.comment
                        ).count { it.isNotBlank() }

                        TagSectionCard(
                            title = "Credits & Musical Tags",
                            badge = "$creditsPopulatedCount set",
                            expanded = showCreditsSection,
                            onToggle = { showCreditsSection = !showCreditsSection },
                            horizontalPadding = hPad
                        ) {
                            TagFieldRow("Composer", tags.composer, isBatch, batchSel.composer, { batchSel = batchSel.copy(composer = it) }, indexedSuggestions = indexedComposerSuggestions) {
                                updateTags(tags.copy(composer = it))
                                if (isBatch) batchSel = batchSel.copy(composer = true)
                            }
                            TagFieldRow("Conductor", tags.conductor, isBatch, batchSel.conductor, { batchSel = batchSel.copy(conductor = it) }, indexedSuggestions = indexedConductorSuggestions) {
                                updateTags(tags.copy(conductor = it))
                                if (isBatch) batchSel = batchSel.copy(conductor = true)
                            }
                            if (!isBatch) {
                                Row(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                                    OutlinedTextField(
                                        value = tags.bpm,
                                        onValueChange = { updateTags(tags.copy(bpm = it)) },
                                        label = { Text("BPM") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = tags.musicalKey,
                                        onValueChange = { updateTags(tags.copy(musicalKey = it)) },
                                        label = { Text("Musical Key") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                }
                                val singleTrackForVibe = tracks.singleOrNull()
                                OutlinedButton(
                                    onClick = {
                                        val target = singleTrackForVibe ?: return@OutlinedButton
                                        isDetectingVibe = true
                                        scope.launch {
                                            try {
                                                val result = viewModel.detectTrackBpmAndKey(target)
                                                if (result != null && (result.first > 0 || result.second.isNotBlank())) {
                                                    val (detectedBpm, detectedKey) = result
                                                    updateTags(
                                                        tags.copy(
                                                            bpm = if (detectedBpm > 0) detectedBpm.toString() else tags.bpm,
                                                            musicalKey = detectedKey.ifBlank { tags.musicalKey }
                                                        )
                                                    )
                                                    val summary = listOfNotNull(
                                                        detectedBpm.takeIf { it > 0 }?.let { "$it BPM" },
                                                        detectedKey.takeIf { it.isNotBlank() }
                                                    ).joinToString(" • ")
                                                    viewModel.showMessage("Detected $summary from audio.")
                                                } else {
                                                    viewModel.showMessage("Could not estimate BPM/key from this audio file.")
                                                }
                                            } finally {
                                                isDetectingVibe = false
                                            }
                                        }
                                    },
                                    enabled = !isDetectingVibe && singleTrackForVibe != null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("tag_editor_detect_vibe_btn")
                                ) {
                                    Icon(
                                        imageVector = AppIcons.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isDetectingVibe) "Analyzing audio BPM & key..." else "Auto-Detect BPM & Key from Audio")
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                                    OutlinedTextField(
                                        value = tags.isrc,
                                        onValueChange = { updateTags(tags.copy(isrc = it)) },
                                        label = { Text("ISRC") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = tags.language,
                                        onValueChange = { updateTags(tags.copy(language = it)) },
                                        label = { Text("Language") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                                    OutlinedTextField(
                                        value = tags.subtitle,
                                        onValueChange = { updateTags(tags.copy(subtitle = it)) },
                                        label = { Text("Subtitle") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = tags.encoder,
                                        onValueChange = { updateTags(tags.copy(encoder = it)) },
                                        label = { Text("Encoder") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                }
                                // Embedded Rating Selector (0-5 stars)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Rating Tag", style = MaterialTheme.typography.body2, modifier = Modifier.weight(1f))
                                    (1..5).forEach { star ->
                                        IconButton(
                                            onClick = {
                                                val nextRating = if (tags.rating == star) 0 else star
                                                updateTags(tags.copy(rating = nextRating))
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = "Rate $star stars",
                                                tint = if (star <= tags.rating) MaterialTheme.colors.primary else ext.subtleText.copy(alpha = 0.35f),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                TagFieldRow(
                                    label = "BPM",
                                    value = tags.bpm,
                                    showCheckbox = true,
                                    checked = batchSel.bpm,
                                    onCheck = { batchSel = batchSel.copy(bpm = it) },
                                    keyboardType = KeyboardType.Number
                                ) {
                                    updateTags(tags.copy(bpm = it))
                                    batchSel = batchSel.copy(bpm = true)
                                }
                                TagFieldRow("Language", tags.language, true, batchSel.language, { batchSel = batchSel.copy(language = it) }, indexedSuggestions = indexedLanguageSuggestions) {
                                    updateTags(tags.copy(language = it))
                                    batchSel = batchSel.copy(language = true)
                                }
                            }

                            TagFieldRow("Grouping", tags.grouping, isBatch, batchSel.grouping, { batchSel = batchSel.copy(grouping = it) }, indexedSuggestions = indexedGroupingSuggestions) {
                                updateTags(tags.copy(grouping = it))
                                if (isBatch) batchSel = batchSel.copy(grouping = true)
                            }
                            Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
                                if (isBatch) {
                                    Checkbox(checked = batchSel.comment, onCheckedChange = { batchSel = batchSel.copy(comment = it) })
                                }
                                OutlinedTextField(
                                    value = tags.comment,
                                    onValueChange = {
                                        updateTags(tags.copy(comment = it))
                                        if (isBatch) batchSel = batchSel.copy(comment = true)
                                    },
                                    label = { Text("Comment") },
                                    minLines = 2,
                                    maxLines = 4,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Section 4: Release & Publishing
                        val releasePopulatedCount = listOf(
                            tags.recordLabel, tags.publisher, tags.copyright, tags.originalReleaseDate
                        ).count { it.isNotBlank() } + if (tags.isCompilation) 1 else 0

                        TagSectionCard(
                            title = "Release & Publishing",
                            badge = if (releasePopulatedCount > 0) "$releasePopulatedCount set" else "Optional",
                            expanded = showReleaseSection,
                            onToggle = { showReleaseSection = !showReleaseSection },
                            horizontalPadding = hPad
                        ) {
                            TagFieldRow("Record Label", tags.recordLabel, isBatch, batchSel.recordLabel, { batchSel = batchSel.copy(recordLabel = it) }, indexedSuggestions = indexedRecordLabelSuggestions) {
                                updateTags(tags.copy(recordLabel = it))
                                if (isBatch) batchSel = batchSel.copy(recordLabel = true)
                            }
                            TagFieldRow("Publisher", tags.publisher, isBatch, batchSel.publisher, { batchSel = batchSel.copy(publisher = it) }, indexedSuggestions = indexedPublisherSuggestions) {
                                updateTags(tags.copy(publisher = it))
                                if (isBatch) batchSel = batchSel.copy(publisher = true)
                            }
                            TagFieldRow("Copyright", tags.copyright, isBatch, batchSel.copyright, { batchSel = batchSel.copy(copyright = it) }, indexedSuggestions = indexedCopyrightSuggestions) {
                                updateTags(tags.copy(copyright = it))
                                if (isBatch) batchSel = batchSel.copy(copyright = true)
                            }
                            if (!isBatch) {
                                OutlinedTextField(
                                    value = tags.originalReleaseDate,
                                    onValueChange = { updateTags(tags.copy(originalReleaseDate = it)) },
                                    label = { Text("Original Release Date") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(CadenceRadius.sm))
                                    .clickable {
                                        val next = !tags.isCompilation
                                        updateTags(tags.copy(isCompilation = next))
                                        if (isBatch) batchSel = batchSel.copy(isCompilation = true)
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                Switch(
                                    checked = tags.isCompilation,
                                    onCheckedChange = {
                                        updateTags(tags.copy(isCompilation = it))
                                        if (isBatch) batchSel = batchSel.copy(isCompilation = true)
                                    }
                                )
                                Spacer(Modifier.width(CadenceSpacing.sm))
                                Text("Part of Compilation Album", style = MaterialTheme.typography.body2)
                            }
                        }

                        // Section 5: Embedded Lyrics
                        val lyricsBadge = when {
                            tags.lyrics.isBlank() -> "Empty"
                            Regex("\\[\\d{1,3}:\\d{2}").containsMatchIn(tags.lyrics) -> "Synced LRC"
                            else -> "Plain"
                        }
                        TagSectionCard(
                            title = "Embedded Lyrics Tag",
                            badge = lyricsBadge,
                            expanded = showLyricsSection,
                            onToggle = { showLyricsSection = !showLyricsSection },
                            horizontalPadding = hPad
                        ) {
                            OutlinedTextField(
                                value = tags.lyrics,
                                onValueChange = { updateTags(tags.copy(lyrics = it)) },
                                label = { Text("Embedded Lyrics (Plain or LRC)") },
                                minLines = 4,
                                maxLines = 10,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (tags.lyrics.isNotBlank()) {
                                Row(
                                    horizontalArrangement = Arrangement.End,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    TextButton(onClick = { updateTags(tags.copy(lyrics = "")) }) {
                                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        SingleLineButtonLabel("CLEAR LYRICS", style = MaterialTheme.typography.caption)
                                    }
                                }
                            }
                        }
                    Spacer(Modifier.height(CadenceSpacing.md))
                }
            }
        }

        // Bottom Sticky Save Bar shown in Edit tab (or Batch mode)
        if (activeTab == 1 || isBatch) {
            Divider(color = ext.dividerColor)
            Surface(
                color = ext.elevatedSurface,
                elevation = if (ext.isLiteSpeed) 0.dp else 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { attemptExit() },
                        shape = RoundedCornerShape(CadenceRadius.sm),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) { SingleLineButtonLabel("CANCEL") }
                    Button(
                        onClick = { executeSave() },
                        enabled = !isSaving && tracks.isNotEmpty(),
                        shape = RoundedCornerShape(CadenceRadius.sm),
                        elevation = cadenceButtonElevation(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1.4f).testTag("tag_save_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colors.onPrimary, strokeWidth = 2.dp)
                        } else {
                            Icon(AppIcons.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel(
                                if (hasUnsavedChanges) "SAVE ($editedFieldCount)" else "SAVE TO FILE"
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrackDetailsTabContent(
    track: TrackEntity,
    tags: EditableTrackTags,
    readResult: ReadTagResult?,
    artworkBytes: ByteArray?,
    artworkInfo: String,
    removeArtwork: Boolean,
    isLookingUpOnline: Boolean,
    isDetectingVibe: Boolean,
    hPad: androidx.compose.ui.unit.Dp,
    onGoToEditTab: () -> Unit,
    onFetchOnline: () -> Unit,
    onDetectVibe: () -> Unit,
    onOpenVibeRadio: (() -> Unit)?,
    onPlayHarmonicMix: () -> Unit,
    onCopyText: (String, String) -> Unit
) {
    val ext = LocalCadenceTheme.current
    var showEmptyTags by remember { mutableStateOf(false) }
    var showRawContainerTags by remember { mutableStateOf(false) }
    var expandLyricsPreview by remember { mutableStateOf(false) }

    val vibeProfile: TrackVibeProfile = remember(
        track.id,
        track.bpm,
        track.musicalKey,
        track.genre,
        track.grouping,
        tags.bpm,
        tags.musicalKey,
        tags.genre,
        tags.grouping
    ) {
        val mergedTrack = track.copy(
            bpm = tags.bpm.toIntOrNull()?.takeIf { it > 0 } ?: track.bpm,
            musicalKey = tags.musicalKey.ifBlank { track.musicalKey },
            genre = tags.genre.ifBlank { track.genre },
            grouping = tags.grouping.ifBlank { track.grouping }
        )
        VibeAnalyzer.analyze(mergedTrack)
    }

    val displayBitrate = readResult?.bitrateKbps?.takeIf { it > 0 } ?: track.bitrateKbps
    val displaySampleRate = readResult?.sampleRateHz?.takeIf { it > 0 } ?: track.sampleRateHz
    val displayChannels = readResult?.channels?.takeIf { it > 0 } ?: track.channels
    val replayGainTrack = readResult?.replayGainTrackDb ?: track.replayGainTrackDb
    val replayGainAlbum = readResult?.replayGainAlbumDb ?: track.replayGainAlbumDb

    val bmp = remember(artworkBytes) {
        artworkBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
    }

    val dateFmt = remember { SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.getDefault()) }
    fun formatDateSec(sec: Long): String = if (sec > 0L) dateFmt.format(Date(sec * 1000L)) else "Unknown"
    fun formatDateMs(ms: Long): String = if (ms > 0L) dateFmt.format(Date(ms)) else "Never"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .verticalScroll(rememberScrollState())
            .testTag("track_details_tab_content")
    ) {
        // Full-Width Hero Summary Band
        Surface(
            color = MaterialTheme.colors.surface,
            elevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(CadenceRadius.sm),
                        border = BorderStroke(1.dp, ext.dividerColor),
                        modifier = Modifier.size(96.dp)
                    ) {
                        if (bmp != null && !removeArtwork) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Track Artwork",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            TrackArtwork(
                                artworkUri = track.artworkUri,
                                contentUri = track.contentUri,
                                contentDescription = "${track.title} cover",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Spacer(Modifier.width(CadenceSpacing.md))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = cleanUiTag(tags.title.ifBlank { track.title }),
                            style = MaterialTheme.typography.subtitle1,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = cleanUiTag(tags.artist.ifBlank { track.artist }),
                            style = MaterialTheme.typography.body2,
                            color = MaterialTheme.colors.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = cleanUiTag(tags.album.ifBlank { track.album }),
                            style = MaterialTheme.typography.caption,
                            color = ext.subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (track.format.isNotBlank()) {
                                DetailSpecPill(track.format.uppercase(), highlighted = true)
                            }
                            if (track.bitDepth > 0) {
                                DetailSpecPill("${track.bitDepth}-bit")
                            }
                            if (displaySampleRate > 0) {
                                DetailSpecPill("${String.format(Locale.US, "%.1f", displaySampleRate / 1000f)} kHz")
                            }
                            if (displayBitrate > 0) {
                                DetailSpecPill("$displayBitrate kbps")
                            }
                            DetailSpecPill(TextNormalizer.formatDuration(track.durationMs))
                        }
                    }
                }
                Spacer(Modifier.height(CadenceSpacing.md))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onGoToEditTab,
                        shape = RoundedCornerShape(CadenceRadius.sm),
                        elevation = cadenceButtonElevation(),
                        contentPadding = CadenceButtonDefaults.CompactContentPadding,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                            .testTag("details_go_to_edit_btn")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        SingleLineButtonLabel("EDIT TAGS")
                    }
                    OutlinedButton(
                        onClick = onFetchOnline,
                        enabled = !isLookingUpOnline,
                        shape = RoundedCornerShape(CadenceRadius.sm),
                        contentPadding = CadenceButtonDefaults.CompactContentPadding,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                            .testTag("details_fetch_online_btn")
                    ) {
                        Icon(AppIcons.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        SingleLineButtonLabel("FETCH ONLINE")
                    }
                    OutlinedButton(
                        onClick = {
                            val summary = buildString {
                                appendLine("Title: ${tags.title.ifBlank { track.title }}")
                                appendLine("Artist: ${tags.artist.ifBlank { track.artist }}")
                                appendLine("Album: ${tags.album.ifBlank { track.album }}")
                                if (tags.genre.isNotBlank()) appendLine("Genre: ${tags.genre}")
                                if (tags.year.isNotBlank()) appendLine("Year: ${tags.year}")
                                appendLine("Format: ${track.format} (${track.codec}) • $displayBitrate kbps • $displaySampleRate Hz")
                                appendLine("Duration: ${TextNormalizer.formatDuration(track.durationMs)} • Size: ${TextNormalizer.formatFileSize(track.fileSizeBytes)}")
                                appendLine("File: ${track.filePath.ifBlank { track.contentUri }}")
                            }
                            onCopyText("Track Details", summary)
                        },
                        shape = RoundedCornerShape(CadenceRadius.sm),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                        modifier = Modifier.heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                    ) {
                        Icon(AppIcons.ContentCopy, contentDescription = "Copy Track Details", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        Divider(color = ext.dividerColor, thickness = 0.6.dp)
        Spacer(Modifier.height(CadenceSpacing.sm))

        // Full-Width Vibe & Musical Harmony Band
        DetailGroupCard(
            title = "Vibe & Musical Harmony",
            icon = AppIcons.AutoAwesome,
            horizontalPadding = hPad,
            trailingAction = {
                val effectiveTaggedBpm = tags.bpm.toIntOrNull()?.takeIf { it > 0 } ?: track.bpm
                val effectiveTaggedKey = tags.musicalKey.ifBlank { track.musicalKey }
                if (effectiveTaggedBpm <= 0 || effectiveTaggedKey.isBlank()) {
                    TextButton(
                        onClick = onDetectVibe,
                        enabled = !isDetectingVibe,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("details_detect_vibe_btn")
                    ) {
                        SingleLineButtonLabel(
                            text = if (isDetectingVibe) "DETECTING…" else "SCAN BPM/KEY",
                            style = MaterialTheme.typography.overline
                        )
                    }
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .testTag("details_vibe_section"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = MaterialTheme.colors.primary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = vibeProfile.primaryVibe.label,
                            style = MaterialTheme.typography.caption,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colors.primary,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (vibeProfile.genreFamily.isNotBlank() && vibeProfile.genreFamily != "general") {
                        DetailSpecPill(
                            text = vibeProfile.genreFamily.replace('_', ' ').replaceFirstChar { it.uppercase() }
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "${(vibeProfile.confidence * 100f).toInt()}% fit",
                        style = MaterialTheme.typography.caption.tabular(),
                        color = ext.subtleText
                    )
                }
                Text(
                    text = vibeProfile.primaryVibe.description,
                    style = MaterialTheme.typography.caption,
                    color = ext.subtleText
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val bpmDisplay = when {
                        vibeProfile.hasTaggedBpm -> "${vibeProfile.effectiveBpm} BPM (Tagged)"
                        vibeProfile.effectiveBpm > 0 -> "~${vibeProfile.effectiveBpm} BPM (Est.)"
                        else -> "BPM Unknown"
                    }
                    DetailSpecPill(bpmDisplay, highlighted = vibeProfile.hasTaggedBpm)
                    DetailSpecPill(
                        text = vibeProfile.keyInfo?.displayBadge ?: "Key Unknown",
                        highlighted = vibeProfile.keyInfo != null
                    )
                }

                val dimensions = listOf(
                    "Energy" to vibeProfile.energy,
                    "Mood (Valence)" to vibeProfile.valence,
                    "Groove" to vibeProfile.groove,
                    "Acousticness" to vibeProfile.acousticness,
                    "Late Night" to vibeProfile.nocturnal
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    dimensions.forEach { (dimLabel, dimVal) ->
                        val clamped = dimVal.coerceIn(0f, 1f)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = dimLabel,
                                style = MaterialTheme.typography.caption,
                                color = ext.subtleText,
                                modifier = Modifier.width(104.dp)
                            )
                            LinearProgressIndicator(
                                progress = clamped,
                                color = MaterialTheme.colors.primary,
                                backgroundColor = ext.dividerColor.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            Text(
                                text = "${(clamped * 100f).toInt()}%",
                                style = MaterialTheme.typography.overline.tabular(),
                                color = MaterialTheme.colors.onSurface,
                                modifier = Modifier.width(34.dp)
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onPlayHarmonicMix,
                        shape = RoundedCornerShape(CadenceRadius.sm),
                        contentPadding = CadenceButtonDefaults.CompactContentPadding,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                            .testTag("details_harmonic_mix_btn")
                    ) {
                        Icon(AppIcons.QueueMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        SingleLineButtonLabel("HARMONIC MIX")
                    }
                    if (onOpenVibeRadio != null) {
                        OutlinedButton(
                            onClick = onOpenVibeRadio,
                            shape = RoundedCornerShape(CadenceRadius.sm),
                            contentPadding = CadenceButtonDefaults.CompactContentPadding,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                .testTag("details_vibe_radio_btn")
                        ) {
                            Icon(AppIcons.Radio, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel("VIBE RADIO")
                        }
                    }
                }
            }
        }

        // Full-Width Tags & Metadata Band
        DetailGroupCard(
            title = "Tags & Metadata",
            icon = AppIcons.Label,
            horizontalPadding = hPad,
            trailingAction = {
                TextButton(
                    onClick = { showEmptyTags = !showEmptyTags },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    SingleLineButtonLabel(
                        text = if (showEmptyTags) "HIDE EMPTY" else "SHOW ALL",
                        style = MaterialTheme.typography.overline
                    )
                }
            }
        ) {
            val tagEntries = listOf(
                "Title" to cleanUiTag(tags.title.ifBlank { track.title }),
                "Artist" to cleanUiTag(tags.artist.ifBlank { track.artist }),
                "Album" to cleanUiTag(tags.album.ifBlank { track.album }),
                "Album Artist" to cleanUiTag(tags.albumArtist),
                "Track Number" to formatFractionTag(tags.trackNumber, tags.totalTracks),
                "Disc Number" to formatFractionTag(tags.discNumber, tags.totalDiscs),
                "Genre" to tags.genre,
                "Release Date / Year" to tags.releaseDate.ifBlank { tags.year },
                "Original Release Date" to tags.originalReleaseDate,
                "Composer" to tags.composer,
                "Conductor" to tags.conductor,
                "BPM" to tags.bpm.takeIf { it.isNotBlank() }?.let { "$it BPM" }.orEmpty(),
                "Musical Key" to tags.musicalKey,
                "Grouping" to tags.grouping,
                "Subtitle" to tags.subtitle,
                "Language" to tags.language,
                "Record Label" to tags.recordLabel,
                "Publisher" to tags.publisher,
                "Copyright" to tags.copyright,
                "ISRC" to tags.isrc,
                "Encoder" to tags.encoder,
                "Compilation" to if (tags.isCompilation) "Yes" else "",
                "Rating" to when {
                    tags.rating > 0 -> "${tags.rating}/5 ★"
                    track.isFavorite -> "Favorited ♥"
                    else -> ""
                },
                "Comment" to tags.comment
            )
            val visibleEntries = if (showEmptyTags) tagEntries else tagEntries.filter { it.second.isNotBlank() }
            visibleEntries.forEachIndexed { idx, (label, value) ->
                if (idx > 0) Divider(color = ext.dividerColor.copy(alpha = 0.6f))
                DetailKeyValueRow(
                    label = label,
                    value = value.ifBlank { "—" },
                    muted = value.isBlank()
                )
            }

            if (tags.lyrics.isNotBlank() || track.hasLyrics) {
                Divider(color = ext.dividerColor.copy(alpha = 0.6f))
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val isSynced = Regex("\\[\\d{1,3}:\\d{2}").containsMatchIn(tags.lyrics)
                        Text(
                            text = if (tags.lyrics.isBlank()) "LYRICS" else if (isSynced) "EMBEDDED SYNCED LYRICS" else "EMBEDDED LYRICS",
                            style = MaterialTheme.typography.overline,
                            color = ext.subtleText
                        )
                        if (tags.lyrics.isNotBlank()) {
                            TextButton(
                                onClick = { expandLyricsPreview = !expandLyricsPreview },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                SingleLineButtonLabel(
                                    text = if (expandLyricsPreview) "COLLAPSE" else "VIEW ALL",
                                    style = MaterialTheme.typography.overline
                                )
                            }
                        }
                    }
                    Text(
                        text = tags.lyrics.ifBlank { "Lyrics available in library database" },
                        style = MaterialTheme.typography.body2,
                        color = if (tags.lyrics.isBlank()) ext.subtleText else MaterialTheme.colors.onSurface,
                        maxLines = if (expandLyricsPreview) Int.MAX_VALUE else 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Full-Width Audio & File Details Band
        DetailGroupCard(
            title = "File & Audio Details",
            icon = AppIcons.HighQuality,
            horizontalPadding = hPad,
            trailingAction = {
                TextButton(
                    onClick = { onCopyText("File Path", track.filePath.ifBlank { track.contentUri }) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    SingleLineButtonLabel("COPY PATH", style = MaterialTheme.typography.overline)
                }
            }
        ) {
            val channelLabel = when (displayChannels) {
                1 -> "Mono (1 ch)"
                2 -> "Stereo (2 ch)"
                else -> "$displayChannels channels"
            }
            val fileRows = listOf(
                "Format / Codec" to listOf(track.format, track.codec).filter { it.isNotBlank() }.distinct().joinToString(" • ").ifBlank { "Unknown" },
                "Bitrate" to if (displayBitrate > 0) "$displayBitrate kbps" else "Variable / Unknown",
                "Sample Rate" to if (displaySampleRate > 0) "$displaySampleRate Hz" else "Unknown",
                "Bit Depth" to if (track.bitDepth > 0) "${track.bitDepth}-bit" else "Standard / Lossy",
                "Channels" to channelLabel,
                "Duration" to TextNormalizer.formatDuration(track.durationMs),
                "File Size" to TextNormalizer.formatFileSize(track.fileSizeBytes),
                "ReplayGain (Track)" to (replayGainTrack?.let { String.format(Locale.US, "%+.2f dB", it) } ?: "Not present"),
                "ReplayGain (Album)" to (replayGainAlbum?.let { String.format(Locale.US, "%+.2f dB", it) } ?: "Not present"),
                "Embedded Artwork" to artworkInfo,
                "File Name" to track.fileName.ifBlank { "Unknown" },
                "Folder" to track.folderName.ifBlank { track.folderPath.ifBlank { "Unknown" } },
                "Full Path / URI" to track.filePath.ifBlank { track.contentUri }
            )
            fileRows.forEachIndexed { idx, (label, value) ->
                if (idx > 0) Divider(color = ext.dividerColor.copy(alpha = 0.6f))
                DetailKeyValueRow(
                    label = label,
                    value = value,
                    monospace = label in setOf("Bitrate", "Sample Rate", "Duration", "File Size", "Full Path / URI")
                )
            }
        }

        // Full-Width Playback & Library Telemetry Band
        DetailGroupCard(
            title = "Library & Playback Stats",
            icon = AppIcons.BarChart,
            horizontalPadding = hPad
        ) {
            val statsRows = listOf(
                "Plays / Skips" to "${track.playCount} plays • ${track.skipCount} skips",
                "Total Listen Time" to TextNormalizer.formatDuration(track.totalListenMs),
                "Last Played" to formatDateMs(track.lastPlayedAt),
                "Date Added" to formatDateSec(track.dateAddedSec),
                "Date Modified" to formatDateSec(track.dateModifiedSec),
                "Per-Track Speed" to (track.perTrackSpeed?.let { String.format(Locale.US, "%.2fx", it) } ?: "Global default"),
                "Per-Track Volume Gain" to "${(track.perTrackVolumeGain * 100f).toInt()}%"
            )
            statsRows.forEachIndexed { idx, (label, value) ->
                if (idx > 0) Divider(color = ext.dividerColor.copy(alpha = 0.6f))
                DetailKeyValueRow(label = label, value = value)
            }
        }

        // Full-Width Raw Container TagLib Properties Band (Collapsible)
        val rawMap = readResult?.rawPropertyMap
        if (!rawMap.isNullOrEmpty()) {
            val sortedRaw = remember(rawMap) { rawMap.entries.sortedBy { it.key } }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
            Surface(
                color = MaterialTheme.colors.surface,
                elevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showRawContainerTags = !showRawContainerTags }
                    ) {
                        Icon(AppIcons.FolderOpen, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "RAW CONTAINER FRAMES (${sortedRaw.size})",
                            style = MaterialTheme.typography.overline,
                            color = MaterialTheme.colors.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (showRawContainerTags) AppIcons.ExpandLess else AppIcons.ExpandMore,
                            contentDescription = if (showRawContainerTags) "Collapse Raw Frames" else "Expand Raw Frames",
                            tint = MaterialTheme.colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (showRawContainerTags) {
                        Spacer(Modifier.height(CadenceSpacing.sm))
                        sortedRaw.forEachIndexed { idx, (key, arr) ->
                            if (idx > 0) Divider(color = ext.dividerColor.copy(alpha = 0.5f))
                            val joined = arr.joinToString(" • ").let {
                                if (it.length > 260) it.take(260) + "…" else it
                            }
                            DetailKeyValueRow(label = key, value = joined.ifBlank { "(empty)" }, monospace = true)
                        }
                    }
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
        }
        Spacer(Modifier.height(CadenceSpacing.md))
    }
}

private fun formatFractionTag(num: String, total: String): String {
    val n = num.trim()
    val t = total.trim()
    return when {
        n.isNotBlank() && t.isNotBlank() -> "$n / $t"
        n.isNotBlank() -> n
        else -> ""
    }
}

@Composable
private fun DetailSpecPill(text: String, highlighted: Boolean = false) {
    val ext = LocalCadenceTheme.current
    Surface(
        color = if (highlighted) MaterialTheme.colors.primary.copy(alpha = 0.14f) else MaterialTheme.colors.surface,
        shape = RoundedCornerShape(999.dp),
        border = if (highlighted) null else BorderStroke(1.dp, ext.dividerColor)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.overline.tabular(),
            color = if (highlighted) MaterialTheme.colors.primary else ext.subtleText,
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun DetailGroupCard(
    title: String,
    icon: ImageVector,
    horizontalPadding: Dp = CadenceSpacing.md,
    trailingAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val ext = LocalCadenceTheme.current
    Divider(color = ext.dividerColor, thickness = 0.6.dp)
    Surface(
        color = MaterialTheme.colors.surface,
        elevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = horizontalPadding, vertical = CadenceSpacing.md)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.overline,
                    color = MaterialTheme.colors.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (trailingAction != null) trailingAction()
            }
            Spacer(Modifier.height(CadenceSpacing.xs))
            content()
        }
    }
    Divider(color = ext.dividerColor, thickness = 0.6.dp)
    Spacer(Modifier.height(CadenceSpacing.sm))
}

@Composable
private fun DetailKeyValueRow(
    label: String,
    value: String,
    muted: Boolean = false,
    monospace: Boolean = false
) {
    val ext = LocalCadenceTheme.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.overline,
            color = ext.subtleText
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = if (monospace) {
                MaterialTheme.typography.body2.copy(fontFamily = JetBrainsMonoFamily)
            } else {
                MaterialTheme.typography.body2
            },
            color = if (muted) ext.subtleText else MaterialTheme.colors.onSurface
        )
    }
}

@Composable
private fun TagSectionCard(
    title: String,
    badge: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    horizontalPadding: Dp = CadenceSpacing.md,
    content: @Composable ColumnScope.() -> Unit
) {
    val ext = LocalCadenceTheme.current
    Divider(color = ext.dividerColor, thickness = 0.6.dp)
    Surface(
        color = MaterialTheme.colors.surface,
        elevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = horizontalPadding, vertical = CadenceSpacing.md)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(vertical = 2.dp)
            ) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.overline,
                    color = MaterialTheme.colors.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = ext.tonalSurface,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, ext.dividerColor)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.overline.tabular(),
                        color = ext.subtleText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = if (expanded) AppIcons.ExpandLess else AppIcons.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = MaterialTheme.colors.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (expanded) {
                Spacer(Modifier.height(CadenceSpacing.sm))
                Column(verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                    content()
                }
            }
        }
    }
    Divider(color = ext.dividerColor, thickness = 0.6.dp)
    Spacer(Modifier.height(CadenceSpacing.sm))
}

@Composable
private fun TagDiffRow(field: String, current: String, proposed: String) {
    val ext = LocalCadenceTheme.current
    if (proposed.isBlank() && current.isBlank()) return
    val isChanged = proposed.isNotBlank() && proposed != current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = field.uppercase(),
                    style = MaterialTheme.typography.overline,
                    color = if (isChanged) MaterialTheme.colors.primary else ext.subtleText,
                    fontWeight = if (isChanged) FontWeight.Bold else FontWeight.Medium
                )
                if (isChanged) {
                    Text(
                        text = "• UPDATED",
                        style = MaterialTheme.typography.overline,
                        color = MaterialTheme.colors.primary
                    )
                }
            }
            Text(
                text = current.ifBlank { "(empty)" },
                style = MaterialTheme.typography.caption,
                color = ext.subtleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "→ ${proposed.ifBlank { "(unchanged)" }}",
                style = MaterialTheme.typography.body2,
                fontWeight = if (isChanged) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isChanged) MaterialTheme.colors.onSurface else ext.subtleText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TagFieldRow(
    label: String,
    value: String,
    showCheckbox: Boolean,
    checked: Boolean,
    onCheck: (Boolean) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    suggestions: List<String> = emptyList(),
    indexedSuggestions: List<TextNormalizer.IndexedSuggestion> = emptyList(),
    onValueChange: (String) -> Unit
) {
    val density = LocalDensity.current
    var focused by remember { mutableStateOf(false) }
    var dismissedForValue by remember { mutableStateOf<String?>(null) }
    var anchorWidthPx by remember { mutableIntStateOf(0) }
    val rankedMatches = rememberRankedAutocompleteMatches(
        rawQuery = value,
        indexedSuggestions = indexedSuggestions,
        plainSuggestions = suggestions,
        limit = 3
    )
    val showMenu = focused && rankedMatches.isNotEmpty() && dismissedForValue != value
    val anchorWidthDp = with(density) { anchorWidthPx.toDp() }
    val tagKey = remember(label) {
        label.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_").trim('_')
    }

    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        if (showCheckbox) {
            Checkbox(checked = checked, onCheckedChange = onCheck)
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .onGloballyPositioned { coords ->
                    if (coords.size.width > 0 && coords.size.width != anchorWidthPx) {
                        anchorWidthPx = coords.size.width
                    }
                }
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = {
                    dismissedForValue = null
                    onValueChange(it)
                },
                label = { Text(label) },
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { fs ->
                        focused = fs.isFocused
                        if (!fs.isFocused) dismissedForValue = null
                    }
            )
            CadenceAutocompleteDropdown(
                expanded = showMenu,
                matches = rankedMatches,
                anchorWidthDp = anchorWidthDp,
                onSelect = { suggestion ->
                    dismissedForValue = suggestion
                    onValueChange(suggestion)
                },
                onDismiss = { dismissedForValue = value },
                testTagPrefix = "tag_autocomplete_$tagKey"
            )
        }
    }
}

@Composable
private fun FilenameTemplateDialog(
    tracks: List<TrackEntity>,
    viewModel: MainViewModel,
    writePermissionHelper: com.example.ui.components.StorageWritePermissionHelper,
    onApplyParsedToSingle: (Map<String, String>) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var template by remember { mutableStateOf("%artist% - %title%") }
    val first = tracks.firstOrNull()
    val renamePreview = first?.let { viewModel.container.tagEditorEngine.formatFilenameFromTemplate(it, template) }.orEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Filename <-> Tag Templates", style = MaterialTheme.typography.h6) },
        text = {
            Column {
                OutlinedTextField(
                    value = template,
                    onValueChange = { template = it },
                    label = { Text("Pattern (%artist%, %title%, %album%, %track%)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(CadenceSpacing.sm))
                Text("Presets:", style = MaterialTheme.typography.caption)
                Row(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)) {
                    TextButton(onClick = { template = "%artist% - %title%" }) { SingleLineButtonLabel("Artist - Title") }
                    TextButton(onClick = { template = "%track% - %title%" }) { SingleLineButtonLabel("Track - Title") }
                }
                if (first != null) {
                    Spacer(Modifier.height(CadenceSpacing.xs))
                    Text("Source: ${first.fileName}", style = MaterialTheme.typography.caption, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Preview: $renamePreview", style = MaterialTheme.typography.caption, color = MaterialTheme.colors.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)) {
                if (tracks.size == 1 && first != null) {
                    TextButton(onClick = {
                        val parsed = viewModel.container.tagEditorEngine.parseTagsFromFilename(first.fileName, template)
                        if (parsed.isNotEmpty()) {
                            onApplyParsedToSingle(parsed)
                            viewModel.showMessage("Parsed tags from filename.")
                            onDismiss()
                        } else {
                            viewModel.showMessage("Filename did not match template.")
                        }
                    }) { SingleLineButtonLabel("TO TAGS") }
                }
                Button(
                    elevation = cadenceButtonElevation(),
                    onClick = {
                        fun runTemplateRename() {
                            scope.launch {
                                var renamed = 0
                                for (t in tracks) {
                                    val newName = viewModel.container.tagEditorEngine.formatFilenameFromTemplate(t, template)
                                    when (val out = viewModel.container.tagEditorEngine.renameTrackFileWithOutcome(t, newName).first) {
                                        is TagWriteOutcome.Success -> renamed++
                                        is TagWriteOutcome.NeedsRuntimeStoragePermission -> {
                                            writePermissionHelper.requestRuntimeStoragePermission { runTemplateRename() }
                                            return@launch
                                        }
                                        is TagWriteOutcome.NeedsFolderWriteAccess -> {
                                            writePermissionHelper.requestFolderWriteAccess(out.folderHint, out.reason) { runTemplateRename() }
                                            return@launch
                                        }
                                        is TagWriteOutcome.NeedsUserPermission -> {
                                            writePermissionHelper.requestPendingIntent(out.pendingIntent) { runTemplateRename() }
                                            return@launch
                                        }
                                        is TagWriteOutcome.Failure -> Unit
                                    }
                                }
                                viewModel.showMessage("Renamed $renamed/${tracks.size} file(s).")
                                onDismiss()
                            }
                        }
                        runTemplateRename()
                    }
                ) { SingleLineButtonLabel("RENAME") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { SingleLineButtonLabel("CLOSE") } }
    )
}

internal fun mergeMetadataCandidateIntoTags(
    base: EditableTrackTags,
    chosen: MetadataCandidate,
    batch: Boolean
): EditableTrackTags {
    return base.copy(
        title = if (!batch && chosen.title.isNotBlank()) chosen.title else base.title,
        artist = chosen.artist.ifBlank { base.artist },
        album = chosen.album ?: base.album,
        albumArtist = chosen.albumArtist ?: base.albumArtist,
        genre = chosen.genre ?: base.genre,
        year = chosen.year?.toString() ?: base.year,
        releaseDate = chosen.releaseDate ?: base.releaseDate,
        trackNumber = if (!batch) chosen.trackNumber?.toString() ?: base.trackNumber else base.trackNumber,
        totalTracks = chosen.totalTracks?.toString() ?: base.totalTracks,
        discNumber = if (!batch) chosen.discNumber?.toString() ?: base.discNumber else base.discNumber,
        recordLabel = chosen.recordLabel ?: base.recordLabel,
        isrc = chosen.isrc ?: base.isrc
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OnlineMetadataMatcherDialog(
    trackTitle: String,
    trackArtist: String,
    trackAlbum: String,
    currentArtworkUri: String?,
    currentContentUri: String?,
    currentTags: EditableTrackTags,
    isBatch: Boolean,
    batchTrackCount: Int = 1,
    query: String,
    onQueryChange: (String) -> Unit,
    candidates: List<MetadataCandidate>,
    notices: List<String>,
    isLookingUp: Boolean,
    isApplying: Boolean,
    networkAllowed: Boolean,
    defaultSaveDirectly: Boolean,
    showSaveDirectlyOption: Boolean = true,
    initialSelectedCandidate: MetadataCandidate? = null,
    alertMessage: String? = null,
    onClearAlertMessage: () -> Unit = {},
    onEnableOnlineLookups: (() -> Unit)? = null,
    onSearch: (String) -> Unit,
    onConfirmMatch: (MetadataCandidate, Boolean, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val focusManager = LocalFocusManager.current

    var selectedCandidate by remember(candidates, initialSelectedCandidate) {
        mutableStateOf(initialSelectedCandidate)
    }
    var selectedProviderFilter by remember(candidates) {
        mutableStateOf<ProviderId?>(null)
    }
    var applyMatchedArtwork by remember(selectedCandidate) {
        mutableStateOf(selectedCandidate?.artworkUrl != null)
    }
    var saveDirectlyChecked by remember(defaultSaveDirectly) {
        mutableStateOf(defaultSaveDirectly)
    }
    val providerCounts = remember(candidates) {
        candidates.groupingBy { it.provider }.eachCount()
    }
    val tabProviders = remember(providerCounts) {
        val baseProviders = listOf(ProviderId.ITUNES, ProviderId.DEEZER, ProviderId.MUSICBRAINZ)
        val extraProviders = providerCounts.keys.filterNot { it in baseProviders }
        val orderedProviders = baseProviders + extraProviders
        buildList<Pair<ProviderId?, String>> {
            add(null to if (candidates.isNotEmpty()) "All (${candidates.size})" else "All")
            orderedProviders.forEach { provider ->
                val count = providerCounts[provider] ?: 0
                val label = if (count > 0) "${provider.displayName} ($count)" else provider.displayName
                add(provider to label)
            }
        }
    }
    val selectedTabIdx = remember(tabProviders, selectedProviderFilter) {
        tabProviders.indexOfFirst { it.first == selectedProviderFilter }.coerceAtLeast(0)
    }
    val filteredCandidates = remember(candidates, selectedProviderFilter) {
        val filter = selectedProviderFilter
        if (filter == null) candidates else candidates.filter { it.provider == filter }
    }
    val dialogSnackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(alertMessage) {
        val msg = alertMessage ?: return@LaunchedEffect
        dialogSnackbarHostState.showSnackbar(msg)
        onClearAlertMessage()
    }

    Dialog(
        onDismissRequest = {
            if (!isApplying) {
                if (selectedCandidate != null) selectedCandidate = null else onDismiss()
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !isApplying,
            dismissOnClickOutside = false
        )
    ) {
        BackHandler(enabled = !isApplying) {
            if (selectedCandidate != null) {
                selectedCandidate = null
            } else {
                onDismiss()
            }
        }
        Surface(
            color = MaterialTheme.colors.background,
            elevation = 0.dp,
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .testTag("online_metadata_matcher_dialog")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val activeCand = selectedCandidate
                if (activeCand == null) {
                    // Step 1: Track Picker-style Header + Tab Strip + Inline Search Bar + Track List Results
                    val vPad = ext.config.density.rowVerticalPaddingDp.dp
                    val hStartPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
                    val hEndPad = CadenceSpacing.md
                    val artSize = if (isCompact) 44.dp else 48.dp
                    val artGap = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
                    val dividerColor = ext.dividerColor
                    val indentDp = hStartPad + artSize + artGap

                    Column(modifier = Modifier.fillMaxSize()) {
                        Surface(
                            color = ext.elevatedSurface,
                            elevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                                CadenceAdaptiveTopBar(
                                    backgroundColor = Color.Transparent,
                                    elevation = 0.dp,
                                    title = {
                                        Column {
                                            Text(
                                                text = "Online Metadata Search",
                                                style = MaterialTheme.typography.h6,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (isBatch) {
                                                    "$batchTrackCount tracks • ${cleanUiTag(trackTitle)}"
                                                } else {
                                                    "${cleanUiTag(trackTitle)} • ${cleanUiTag(trackArtist)}"
                                                },
                                                style = MaterialTheme.typography.caption.tabular(),
                                                color = ext.subtleText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    },
                                    navigationIcon = {
                                        IconButton(
                                            onClick = onDismiss,
                                            enabled = !isApplying,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("tag_matcher_close_btn")
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Close Online Search")
                                        }
                                    },
                                    actions = {
                                        if (isLookingUp) {
                                            CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                modifier = Modifier
                                                    .padding(end = CadenceSpacing.md)
                                                    .size(18.dp)
                                            )
                                        }
                                    }
                                )

                                CadenceStringTabStrip(
                                    tabs = tabProviders.map { it.second },
                                    selectedIndex = selectedTabIdx,
                                    onSelectTab = { idx ->
                                        selectedProviderFilter = tabProviders.getOrNull(idx)?.first
                                        focusManager.clearFocus()
                                    },
                                    tabTags = tabProviders.map { (provider, _) ->
                                        "tag_matcher_tab_${provider?.name?.lowercase() ?: "all"}"
                                    },
                                    backgroundColor = Color.Transparent
                                )
                            }
                        }

                        if (!networkAllowed) {
                            Surface(
                                color = ext.errorContainer,
                                elevation = 0.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Online metadata lookups are disabled in Privacy settings.",
                                        style = MaterialTheme.typography.caption,
                                        color = ext.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (onEnableOnlineLookups != null) {
                                        TextButton(
                                            onClick = {
                                                focusManager.clearFocus(force = true)
                                                onEnableOnlineLookups()
                                            },
                                            modifier = Modifier.testTag("tag_matcher_enable_online_btn")
                                        ) {
                                            SingleLineButtonLabel("ENABLE", color = ext.onErrorContainer)
                                        }
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        }

                        CadenceInlineSearchBar(
                            query = query,
                            onQueryChange = onQueryChange,
                            placeholder = "Search artist, title, or album...",
                            onSubmit = {
                                if (query.isNotBlank() && !isLookingUp && networkAllowed) {
                                    onSearch(query)
                                }
                            },
                            inputTestTag = "tag_matcher_query_input",
                            trailingContent = {
                                TextButton(
                                    onClick = {
                                        focusManager.clearFocus(force = true)
                                        onSearch(query)
                                    },
                                    enabled = !isLookingUp && query.isNotBlank() && networkAllowed,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("tag_matcher_search_btn")
                                ) {
                                    SingleLineButtonLabel(
                                        text = if (isLookingUp) "..." else "SEARCH",
                                        color = if (!isLookingUp && query.isNotBlank() && networkAllowed) {
                                            MaterialTheme.colors.primary
                                        } else {
                                            ext.subtleText.copy(alpha = 0.5f)
                                        }
                                    )
                                }
                            }
                        )

                        // Full-width summary strip matching Track Picker's track count band
                        Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.xs),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isBatch) {
                                        "Matching $batchTrackCount tracks • ${cleanUiTag(trackTitle)}"
                                    } else {
                                        "Target: ${cleanUiTag(trackTitle)} • ${cleanUiTag(trackArtist)}"
                                    },
                                    style = MaterialTheme.typography.caption.tabular(),
                                    color = ext.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (!isLookingUp) {
                                    Spacer(Modifier.width(CadenceSpacing.sm))
                                    Text(
                                        text = "${filteredCandidates.size} ${if (filteredCandidates.size == 1) "match" else "matches"}",
                                        style = MaterialTheme.typography.caption.tabular(),
                                        color = MaterialTheme.colors.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        if (notices.isNotEmpty() && networkAllowed) {
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Surface(
                                color = ext.tonalSurface,
                                elevation = 0.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.xs)) {
                                    notices.forEach { notice ->
                                        Text(
                                            text = notice,
                                            style = MaterialTheme.typography.caption,
                                            color = ext.subtleText
                                        )
                                    }
                                }
                            }
                        }

                        if (isLookingUp) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        } else {
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            when {
                                isLookingUp && candidates.isEmpty() -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(CadenceSpacing.xl),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        CircularProgressIndicator(strokeWidth = 2.5.dp, modifier = Modifier.size(34.dp))
                                        Spacer(Modifier.height(CadenceSpacing.md))
                                        Text(
                                            text = "Searching iTunes, Deezer & MusicBrainz…",
                                            style = MaterialTheme.typography.body2,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colors.onBackground
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Matching tags, release details & high-res cover art",
                                            style = MaterialTheme.typography.caption,
                                            color = ext.subtleText
                                        )
                                    }
                                }
                                filteredCandidates.isEmpty() -> {
                                    EmptyStateView(
                                        title = "No Metadata Matches",
                                        subtitle = if (networkAllowed) {
                                            "Try simplifying the search query above to Artist + Title without brackets or remaster labels."
                                        } else {
                                            "Enable online lookups above to search metadata & cover art."
                                        },
                                        icon = AppIcons.CloudDownload
                                    )
                                }
                                else -> {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize().testTag("tag_matcher_results_list"),
                                        contentPadding = PaddingValues(bottom = CadenceSpacing.xl)
                                    ) {
                                        itemsIndexed(
                                            items = filteredCandidates,
                                            key = { index, c -> "${c.provider.name}_${c.externalId}_${c.title}_${c.artist}_$index" },
                                            contentType = { _, _ -> "metadata_candidate" }
                                        ) { index, cand ->
                                            val scorePct = (cand.confidenceScore * 100).toInt().coerceIn(0, 100)
                                            val isTopHit = index == 0 && scorePct >= 82
                                            val rowBackground = if (isTopHit) {
                                                ext.primaryContainer.copy(alpha = 0.25f)
                                            } else {
                                                MaterialTheme.colors.surface
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clipToBounds()
                                                    .background(rowBackground)
                                                    .clickable(enabled = !isLookingUp) {
                                                        focusManager.clearFocus(force = true)
                                                        applyMatchedArtwork = cand.artworkUrl != null
                                                        selectedCandidate = cand
                                                    }
                                                    .drawBehind {
                                                        val strokePx = 0.6.dp.toPx()
                                                        val y = size.height - strokePx / 2f
                                                        drawLine(
                                                            color = dividerColor,
                                                            start = Offset(indentDp.toPx(), y),
                                                            end = Offset(size.width, y),
                                                            strokeWidth = strokePx
                                                        )
                                                    }
                                                    .padding(start = hStartPad, end = hEndPad, top = vPad, bottom = vPad)
                                                    .testTag("tag_matcher_result_$index"),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    color = ext.tonalSurface,
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier.size(artSize)
                                                ) {
                                                    if (!cand.artworkUrl.isNullOrBlank()) {
                                                        AsyncImage(
                                                            model = cand.artworkUrl,
                                                            contentDescription = cand.album ?: cand.title,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    } else {
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier.fillMaxSize()
                                                        ) {
                                                            Icon(
                                                                imageVector = AppIcons.Album,
                                                                contentDescription = null,
                                                                tint = ext.subtleText,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Spacer(Modifier.width(artGap))
                                                Column(modifier = Modifier.weight(1f).widthIn(min = 0.dp)) {
                                                    Text(
                                                        text = cand.title,
                                                        style = MaterialTheme.typography.subtitle1,
                                                        fontWeight = if (isTopHit) FontWeight.SemiBold else FontWeight.Medium,
                                                        color = if (isTopHit) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(Modifier.height(3.dp))
                                                    val subLine = listOfNotNull(
                                                        cand.artist.takeIf { it.isNotBlank() },
                                                        cand.album?.takeIf { it.isNotBlank() },
                                                        cand.year?.takeIf { it > 0 }?.toString()
                                                    ).joinToString(" • ")
                                                    if (subLine.isNotBlank()) {
                                                        Text(
                                                            text = subLine,
                                                            style = MaterialTheme.typography.body2,
                                                            color = ext.subtleText,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.width(CadenceSpacing.sm))
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = if (isTopHit) ext.primaryContainer else ext.tonalSurface,
                                                    border = if (isTopHit) null else BorderStroke(0.5.dp, ext.subtleBorder)
                                                ) {
                                                    Text(
                                                        text = cand.provider.displayName,
                                                        style = MaterialTheme.typography.overline,
                                                        fontWeight = if (isTopHit) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isTopHit) ext.onPrimaryContainer else MaterialTheme.colors.primary,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                                Spacer(Modifier.width(4.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = ext.tonalSurface,
                                                    border = BorderStroke(0.5.dp, ext.subtleBorder)
                                                ) {
                                                    Text(
                                                        text = "$scorePct%",
                                                        style = MaterialTheme.typography.overline.tabular(),
                                                        color = if (scorePct >= 80) MaterialTheme.colors.primary else ext.subtleText,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                                cand.durationMs?.takeIf { it > 0L }?.let { durMs ->
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = TextNormalizer.formatDuration(durMs),
                                                        style = MaterialTheme.typography.caption.tabular(),
                                                        color = ext.subtleText,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Step 2: Full-screen Selected Match Review with Full-Width List Rows
                    val cand = activeCand
                    val changedFieldCount = remember(cand, currentTags, isBatch) {
                        var count = 0
                        if (!isBatch && cand.title.isNotBlank() && cand.title != currentTags.title) count++
                        if (cand.artist.isNotBlank() && cand.artist != currentTags.artist) count++
                        if (!cand.album.isNullOrBlank() && cand.album != currentTags.album) count++
                        if (!cand.albumArtist.isNullOrBlank() && cand.albumArtist != currentTags.albumArtist) count++
                        if (!cand.genre.isNullOrBlank() && cand.genre != currentTags.genre) count++
                        val newDate = cand.releaseDate ?: cand.year?.toString().orEmpty()
                        val oldDate = currentTags.releaseDate.ifBlank { currentTags.year }
                        if (newDate.isNotBlank() && newDate != oldDate) count++
                        if (!isBatch && cand.trackNumber != null && cand.trackNumber.toString() != currentTags.trackNumber) count++
                        if (!isBatch && cand.discNumber != null && cand.discNumber.toString() != currentTags.discNumber) count++
                        if (!cand.recordLabel.isNullOrBlank() && cand.recordLabel != currentTags.recordLabel) count++
                        if (!cand.isrc.isNullOrBlank() && cand.isrc != currentTags.isrc) count++
                        count
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .testTag("tag_matcher_preview_pane")
                    ) {
                        CadenceAdaptiveTopBar(
                            elevation = 0.dp,
                            title = {
                                Column {
                                    Text(
                                        text = "Review Metadata Match",
                                        style = MaterialTheme.typography.h6,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${cand.provider.displayName} • ${(cand.confidenceScore * 100).toInt()}% match",
                                        style = MaterialTheme.typography.caption,
                                        color = MaterialTheme.colors.primary,
                                        maxLines = 1
                                    )
                                }
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = { if (!isApplying) selectedCandidate = null },
                                    enabled = !isApplying,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("tag_matcher_preview_back_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Results")
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { if (!isApplying) onDismiss() },
                                    enabled = !isApplying,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Close")
                                }
                            }
                        )
                        Divider(color = ext.dividerColor)

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .background(MaterialTheme.colors.background)
                                .verticalScroll(rememberScrollState())
                        ) {
                            // Full-width Candidate Summary Row
                            Surface(
                                color = ext.tonalSurface,
                                elevation = 0.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = MaterialTheme.colors.surface,
                                        shape = RoundedCornerShape(CadenceRadius.sm),
                                        border = BorderStroke(0.6.dp, ext.subtleBorder),
                                        modifier = Modifier.size(80.dp)
                                    ) {
                                        if (!cand.artworkUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = cand.artworkUrl,
                                                contentDescription = cand.album ?: cand.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                                Icon(AppIcons.Album, contentDescription = null, tint = ext.subtleText, modifier = Modifier.size(34.dp))
                                            }
                                        }
                                    }
                                    Spacer(Modifier.width(CadenceSpacing.md))
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = cand.title,
                                            style = MaterialTheme.typography.subtitle1,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = cand.artist,
                                            style = MaterialTheme.typography.body2,
                                            color = MaterialTheme.colors.primary,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val sub = listOfNotNull(
                                            cand.album?.takeIf { it.isNotBlank() },
                                            cand.year?.takeIf { it > 0 }?.toString(),
                                            cand.durationMs?.takeIf { it > 0L }?.let { TextNormalizer.formatDuration(it) }
                                        ).joinToString(" • ")
                                        if (sub.isNotBlank()) {
                                            Text(
                                                text = sub,
                                                style = MaterialTheme.typography.caption,
                                                color = ext.subtleText,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            DetailSpecPill(cand.provider.displayName, highlighted = true)
                                            DetailSpecPill("${(cand.confidenceScore * 100).toInt()}% match")
                                            if (cand.artworkUrl != null) {
                                                DetailSpecPill("Cover Art")
                                            }
                                        }
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Spacer(Modifier.height(CadenceSpacing.sm))

                            // Full-width Metadata Comparison Band
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Surface(
                                color = MaterialTheme.colors.surface,
                                elevation = 0.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(bottom = CadenceSpacing.xs),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "METADATA COMPARISON",
                                            style = MaterialTheme.typography.overline,
                                            color = MaterialTheme.colors.primary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = if (changedFieldCount == 0) "No changes" else "$changedFieldCount field(s) updating",
                                            style = MaterialTheme.typography.overline.tabular(),
                                            color = if (changedFieldCount > 0) MaterialTheme.colors.primary else ext.subtleText
                                        )
                                    }
                                    Divider(color = ext.dividerColor)
                                    if (!isBatch) {
                                        TagDiffRow("Title", currentTags.title, cand.title)
                                        Divider(color = ext.dividerColor.copy(alpha = 0.5f))
                                    }
                                    TagDiffRow("Artist", currentTags.artist, cand.artist)
                                    Divider(color = ext.dividerColor.copy(alpha = 0.5f))
                                    TagDiffRow("Album", currentTags.album, cand.album.orEmpty())
                                    Divider(color = ext.dividerColor.copy(alpha = 0.5f))
                                    TagDiffRow("Album Artist", currentTags.albumArtist, cand.albumArtist.orEmpty())
                                    Divider(color = ext.dividerColor.copy(alpha = 0.5f))
                                    TagDiffRow("Genre", currentTags.genre, cand.genre.orEmpty())
                                    Divider(color = ext.dividerColor.copy(alpha = 0.5f))
                                    TagDiffRow("Year / Release Date", currentTags.releaseDate.ifBlank { currentTags.year }, cand.releaseDate ?: cand.year?.toString().orEmpty())
                                    if (!isBatch) {
                                        Divider(color = ext.dividerColor.copy(alpha = 0.5f))
                                        TagDiffRow(
                                            "Track #",
                                            formatFractionTag(currentTags.trackNumber, currentTags.totalTracks),
                                            formatFractionTag(cand.trackNumber?.toString().orEmpty(), cand.totalTracks?.toString().orEmpty())
                                        )
                                        Divider(color = ext.dividerColor.copy(alpha = 0.5f))
                                        TagDiffRow(
                                            "Disc #",
                                            currentTags.discNumber,
                                            cand.discNumber?.toString().orEmpty()
                                        )
                                    }
                                    Divider(color = ext.dividerColor.copy(alpha = 0.5f))
                                    TagDiffRow("Record Label", currentTags.recordLabel, cand.recordLabel.orEmpty())
                                    if (!cand.isrc.isNullOrBlank()) {
                                        Divider(color = ext.dividerColor.copy(alpha = 0.5f))
                                        TagDiffRow("ISRC", currentTags.isrc, cand.isrc)
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)

                            // Full-width Apply & Save Options List
                            if (cand.artworkUrl != null || showSaveDirectlyOption) {
                                Spacer(Modifier.height(CadenceSpacing.sm))
                                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                Surface(
                                    color = MaterialTheme.colors.surface,
                                    elevation = 0.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        if (cand.artworkUrl != null) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .minimumInteractiveComponentSize()
                                                    .clickable(enabled = !isApplying) {
                                                        applyMatchedArtwork = !applyMatchedArtwork
                                                    }
                                                    .padding(horizontal = hPad, vertical = CadenceSpacing.xs)
                                                    .testTag("tag_matcher_artwork_checkbox_row")
                                            ) {
                                                Checkbox(
                                                    checked = applyMatchedArtwork,
                                                    onCheckedChange = { if (!isApplying) applyMatchedArtwork = it },
                                                    modifier = Modifier.testTag("tag_matcher_artwork_checkbox")
                                                )
                                                Spacer(Modifier.width(CadenceSpacing.xs))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Download & replace album artwork",
                                                        style = MaterialTheme.typography.body2,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                    Text(
                                                        text = "Embeds full-resolution cover art from ${cand.provider.displayName}",
                                                        style = MaterialTheme.typography.caption,
                                                        color = ext.subtleText
                                                    )
                                                }
                                            }
                                        }

                                        if (cand.artworkUrl != null && showSaveDirectlyOption) {
                                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                        }

                                        if (showSaveDirectlyOption) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .minimumInteractiveComponentSize()
                                                    .clickable(enabled = !isApplying) {
                                                        saveDirectlyChecked = !saveDirectlyChecked
                                                    }
                                                    .padding(horizontal = hPad, vertical = CadenceSpacing.xs)
                                                    .testTag("tag_matcher_save_directly_row")
                                            ) {
                                                Checkbox(
                                                    checked = saveDirectlyChecked,
                                                    onCheckedChange = { if (!isApplying) saveDirectlyChecked = it },
                                                    modifier = Modifier.testTag("tag_matcher_save_directly_checkbox")
                                                )
                                                Spacer(Modifier.width(CadenceSpacing.xs))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Save to audio file immediately",
                                                        style = MaterialTheme.typography.body2,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                    Text(
                                                        text = if (saveDirectlyChecked) {
                                                            "Writes tags & artwork now without opening Edit Tags"
                                                        } else {
                                                            "Loads match into Tag Editor draft so you can review before saving"
                                                        },
                                                        style = MaterialTheme.typography.caption,
                                                        color = ext.subtleText
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            }
                            Spacer(Modifier.height(CadenceSpacing.md))
                        }

                        Divider(color = ext.dividerColor)
                        Surface(
                            color = ext.elevatedSurface,
                            elevation = cadenceSurfaceElevation(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { selectedCandidate = null },
                                    enabled = !isApplying,
                                    shape = RoundedCornerShape(CadenceRadius.sm),
                                    contentPadding = CadenceButtonDefaults.StandardContentPadding,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                        .testTag("tag_matcher_back_to_results_btn")
                                ) {
                                    SingleLineButtonLabel("BACK TO RESULTS")
                                }
                                Button(
                                    onClick = {
                                        val shouldSaveDirect = if (showSaveDirectlyOption) saveDirectlyChecked else true
                                        onConfirmMatch(cand, applyMatchedArtwork, shouldSaveDirect)
                                    },
                                    enabled = !isApplying,
                                    shape = RoundedCornerShape(CadenceRadius.sm),
                                    contentPadding = CadenceButtonDefaults.StandardContentPadding,
                                    elevation = cadenceButtonElevation(),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                        .testTag("tag_matcher_confirm_btn")
                                ) {
                                    if (isApplying) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = MaterialTheme.colors.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        SingleLineButtonLabel("SAVING...")
                                    } else {
                                        val ctaText = when {
                                            !showSaveDirectlyOption || saveDirectlyChecked -> "SAVE"
                                            else -> "APPLY TO EDITOR"
                                        }
                                        SingleLineButtonLabel(ctaText)
                                    }
                                }
                            }
                        }
                    }
                }

                CadenceSwipeDismissSnackbarHost(
                    hostState = dialogSnackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = CadenceSpacing.sm)
                )
            }
        }
    }
}
