package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.Divider
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.minimumInteractiveComponentSize
import com.example.ui.icons.AppIcons
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.CollectionSortOption
import com.example.core.model.HomeShortcutItem
import com.example.core.model.HomeShortcutKind
import com.example.core.model.PlayShuffleFabAction
import com.example.core.model.PlayShuffleFabPage
import com.example.core.util.StorageAccessHelper
import com.example.core.util.TextNormalizer
import com.example.data.db.TrackEntity
import com.example.data.tagger.TagWriteOutcome
import com.example.ui.components.ArtistArtworkSearchDialog
import com.example.ui.components.ArtistAvatar
import com.example.ui.components.ArtworkKind
import com.example.ui.components.BatchActionBarOverlayConfig
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceAlbumCard
import com.example.ui.components.CadenceFilterChip
import com.example.ui.components.CadencePullRefreshBox
import com.example.ui.components.CollectionBatchActionBar
import com.example.ui.components.CollectionListRow
import com.example.ui.components.CollectionSheetTarget
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FastScrollLazyListOverlay
import com.example.ui.components.LocalBatchActionTools
import com.example.ui.components.LocalGesturePrefs
import com.example.ui.components.PlayShuffleEditableFab
import com.example.ui.components.ScreenFooterShortcutsSection
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackListItem
import com.example.ui.components.cadenceAnimateItem
import com.example.ui.components.cadenceDoubleTapHeaderToTop
import com.example.ui.components.cadencePressScale
import com.example.ui.components.cadenceSpringBackFocusZoom
import com.example.ui.components.cleanUiTag
import com.example.ui.components.rememberCoverArtController
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun AlbumDetailScreen(
    albumName: String,
    albumArtist: String,
    viewModel: MainViewModel,
    currentTrackId: Long?,
    onBack: () -> Unit,
    onOpenAlbum: (String, String) -> Unit,
    onOpenArtist: (String, Boolean) -> Unit,
    onAddToPlaylist: (List<Long>) -> Unit,
    onBatchTagEdit: (List<Long>) -> Unit,
    onTrackMore: (TrackEntity) -> Unit,
    onAlbumMore: (CollectionSheetTarget.Album) -> Unit,
    onOpenTrimAndMerge: (List<Long>) -> Unit = {},
    onOpenShortcut: ((HomeShortcutItem) -> Unit)? = null
) {
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isLibraryRefreshing.collectAsStateWithLifecycle()
    val tracks by remember(albumName, albumArtist) {
        viewModel.observeTracksForScreen(
            "album_$albumName",
            extraWhere = "album = ? AND COALESCE(NULLIF(albumArtist, ''), artist) = ?",
            extraArgs = listOf(albumName, albumArtist)
        )
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val sortedTracks = remember(tracks) {
        tracks.sortedWith(
            compareBy<TrackEntity> { it.discNumber.coerceAtLeast(1) }
                .thenBy { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
        )
    }

    val artistAlbums by remember(albumArtist) {
        viewModel.observeAlbumsForAnyArtist(albumArtist, isAlbumArtist = true)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val moreByArtist = remember(artistAlbums, albumName) {
        artistAlbums.filterNot { it.album.equals(albumName, ignoreCase = true) }
    }

    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var selectedMoreAlbumKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    val hasAnySelection = selectedIds.isNotEmpty() || selectedMoreAlbumKeys.isNotEmpty()
    fun clearAllSelection() {
        selectedIds = emptySet()
        selectedMoreAlbumKeys = emptySet()
    }
    var menuOpen by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val gesturePrefs = LocalGesturePrefs.current
    val albumListState = rememberLazyListState()

    val albumShortcutKey = remember(albumName, albumArtist) { "${albumName}::${albumArtist}" }
    val isAlbumBookmarked = viewModel.isPageBookmarked(settings.homeShortcuts, HomeShortcutKind.ALBUM, albumShortcutKey)

    val allAlbumMp3 = remember(sortedTracks) {
        sortedTracks.isNotEmpty() && sortedTracks.all { it.format.equals("MP3", ignoreCase = true) }
    }
    val mergeExtension = if (allAlbumMp3) "mp3" else "m4a"
    val mergeMimeType = if (allAlbumMp3) "audio/mpeg" else "audio/mp4"
    val albumMergeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(mergeMimeType)
    ) { destUri ->
        if (destUri == null || sortedTracks.size < 2) return@rememberLauncherForActivityResult
        viewModel.startManagedMerge(
            tracks = sortedTracks,
            destUri = destUri,
            outputLabel = albumName
        )
    }

    BackHandler(enabled = hasAnySelection) {
        clearAllSelection()
    }

    val coverArtwork = remember(sortedTracks) { sortedTracks.firstNotNullOfOrNull { it.artworkUri } }
    val fallbackUri = remember(sortedTracks) { sortedTracks.firstOrNull()?.contentUri }
    val hasArtwork = !coverArtwork.isNullOrBlank() || sortedTracks.any { it.hasEmbeddedArtwork }
    val year = remember(sortedTracks) { sortedTracks.maxOfOrNull { it.year } ?: 0 }
    val totalDurationMs = remember(sortedTracks) { sortedTracks.sumOf { it.durationMs } }
    val formatLabel = remember(sortedTracks) {
        sortedTracks.map { it.format }.filter { it.isNotBlank() }.distinct().take(2).joinToString(" / ")
    }
    val hasMultiDisc = remember(sortedTracks) {
        sortedTracks.map { it.discNumber.coerceAtLeast(1) }.distinct().size > 1
    }

    val (coverCtrl, coverMenuSlot) = rememberCoverArtController(
        title = albumName,
        subtitle = albumArtist,
        artworkUri = coverArtwork,
        contentUri = fallbackUri,
        hasArtwork = hasArtwork,
        onSaveCover = { onNeedRuntimePerm ->
            fun doSave() {
                scope.launch {
                    viewModel.saveCoverArtToGallery(coverArtwork, fallbackUri, albumName)
                        .onSuccess { viewModel.showMessage(it) }
                        .onFailure { err ->
                            viewModel.showMessage(err.localizedMessage ?: "No cover art to save.")
                        }
                }
            }
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                !StorageAccessHelper.detectFast(context).hasDirectFileWrite
            ) {
                onNeedRuntimePerm { doSave() }
            } else {
                doSave()
            }
        },
        onShareCover = { viewModel.shareCoverArt(coverArtwork, fallbackUri, albumName) },
        onApplyCoverBytes = { bytes, mime, onNeedPendingIntent, onNeedRuntimePerm, onNeedFolderAccess ->
            fun applyNow() {
                if (sortedTracks.isEmpty()) return
                scope.launch {
                    when (val outcome = viewModel.changeAlbumCoverArtWithBytes(sortedTracks, bytes, mime)) {
                        is TagWriteOutcome.Success -> viewModel.showMessage(outcome.message)
                        is TagWriteOutcome.NeedsRuntimeStoragePermission -> onNeedRuntimePerm { applyNow() }
                        is TagWriteOutcome.NeedsFolderWriteAccess -> onNeedFolderAccess(outcome.folderHint, outcome.reason) { applyNow() }
                        is TagWriteOutcome.NeedsUserPermission -> onNeedPendingIntent(outcome.pendingIntent) { applyNow() }
                        is TagWriteOutcome.Failure -> viewModel.showMessage(outcome.reason)
                    }
                }
            }
            applyNow()
        },
        onPrepareCoverBytes = { uri -> viewModel.prepareCoverBytes(uri) },
        onUseCoverColorsAsTheme = if (hasArtwork) {
            {
                viewModel.applyCoverArtworkAsTheme(coverArtwork, fallbackUri, albumName)
            }
        } else null,
        onMessage = { viewModel.showMessage(it) }
    )

    val albumBatchTools = LocalBatchActionTools.current
    val albumChosen = remember(sortedTracks, selectedIds, selectedMoreAlbumKeys, moreByArtist) {
        val baseTracks = if (selectedIds.isEmpty()) emptyList() else sortedTracks.filter { it.id in selectedIds }
        if (selectedMoreAlbumKeys.isEmpty()) {
            baseTracks
        } else {
            val selectedAlbumPairs = moreByArtist
                .filter { "${it.album}||${it.albumArtist}" in selectedMoreAlbumKeys }
                .map { it.album to it.albumArtist }
                .toSet()
            val selectedAlbumNames = selectedAlbumPairs.map { it.first }.toSet()
            val extraTracks = viewModel.allTracks.value.filter { tr ->
                val aa = tr.albumArtist.ifBlank { tr.artist }
                (tr.album to aa) in selectedAlbumPairs ||
                    (tr.album in selectedAlbumNames && (tr.artist.contains(albumArtist, ignoreCase = true) || tr.albumArtist.contains(albumArtist, ignoreCase = true)))
            }
            (baseTracks + extraTracks).distinctBy { it.id }
        }
    }
    val albumSelectionCount = if (selectedMoreAlbumKeys.isNotEmpty() && selectedIds.isEmpty()) {
        selectedMoreAlbumKeys.size
    } else if (selectedMoreAlbumKeys.isNotEmpty()) {
        albumChosen.size
    } else {
        selectedIds.size
    }
    val albumBatchConfig = if (!hasAnySelection) null else BatchActionBarOverlayConfig(
            key = "album_detail",
            selectedCount = albumSelectionCount,
            onCancel = { clearAllSelection() },
            onSelectAll = {
                if (selectedMoreAlbumKeys.isNotEmpty() && selectedIds.isEmpty()) {
                    selectedMoreAlbumKeys = moreByArtist.map { "${it.album}||${it.albumArtist}" }.toSet()
                } else {
                    selectedIds = sortedTracks.map { it.id }.toSet()
                }
            },
            onInvertSelection = {
                if (selectedMoreAlbumKeys.isNotEmpty() && selectedIds.isEmpty()) {
                    val allKeys = moreByArtist.map { "${it.album}||${it.albumArtist}" }.toSet()
                    selectedMoreAlbumKeys = allKeys - selectedMoreAlbumKeys
                } else {
                    selectedIds = sortedTracks.filter { it.id !in selectedIds }.map { it.id }.toSet()
                }
            },
            onPlayNow = {
                if (albumChosen.isNotEmpty()) viewModel.container.playerConnection.playTracks(albumChosen, 0)
                clearAllSelection()
            },
            onPlayNext = {
                if (albumChosen.isNotEmpty()) {
                    viewModel.container.playerConnection.addPlayNext(albumChosen)
                    viewModel.showMessage("Queued ${albumChosen.size} track(s) next.")
                }
                clearAllSelection()
            },
            onAddToQueue = {
                if (albumChosen.isNotEmpty()) {
                    viewModel.container.playerConnection.addToEnd(albumChosen)
                    viewModel.showMessage("Queued ${albumChosen.size} track(s).")
                }
                clearAllSelection()
            },
            onAddToPlaylist = {
                val ids = albumChosen.map { it.id }
                if (ids.isNotEmpty()) onAddToPlaylist(ids)
                clearAllSelection()
            },
            onToggleFavorite = albumBatchTools?.let { tools ->
                {
                    if (albumChosen.isNotEmpty()) tools.onToggleFavoriteBatch(albumChosen)
                    clearAllSelection()
                }
            },
            onBatchTagEdit = {
                val ids = albumChosen.map { it.id }
                if (ids.isNotEmpty()) onBatchTagEdit(ids)
                clearAllSelection()
            },
            onTrimSelected = if (albumBatchTools != null && albumChosen.size == 1) {
                {
                    val id = albumChosen.first().id
                    clearAllSelection()
                    albumBatchTools.onOpenTrimmer(id)
                }
            } else null,
            onMergeSelected = if (albumBatchTools != null && albumChosen.size >= 2) {
                {
                    val ids = albumChosen.map { it.id }
                    clearAllSelection()
                    albumBatchTools.onOpenMerger(ids)
                }
            } else null,
            onExportM3u = albumBatchTools?.let { tools ->
                {
                    if (albumChosen.isNotEmpty()) tools.onExportM3u8("${albumName}.m3u8", albumChosen)
                    clearAllSelection()
                }
            },
            onShareTracklistText = albumBatchTools?.let { tools ->
                {
                    if (albumChosen.isNotEmpty()) tools.onShareTracklistText(albumChosen)
                    clearAllSelection()
                }
            },
            onShare = {
                if (albumChosen.isNotEmpty()) viewModel.shareTracks(albumChosen)
                clearAllSelection()
            },
            onDelete = if (albumBatchTools != null && albumChosen.isNotEmpty()) {
                {
                    albumBatchTools.onRequestDeleteTracks(albumChosen) {
                        clearAllSelection()
                    }
                }
            } else null,
            showSelectAll = true
        )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("album_detail_screen")
    ) {
        if (albumBatchConfig != null) {
            CollectionBatchActionBar(albumBatchConfig)
            Divider(color = ext.dividerColor)
        } else {
            CadenceAdaptiveTopBar(
                title = {
                    Text(
                        cleanUiTag(albumName),
                        style = MaterialTheme.typography.h6,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.cadenceDoubleTapHeaderToTop(
                            enabled = gesturePrefs.doubleTapHeaderScrollTop,
                            hapticFeedback = gesturePrefs.hapticFeedback,
                            onDoubleTapToTop = { scope.launch { albumListState.animateScrollToItem(0) } }
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            viewModel.toggleBookmarkPage(
                                kind = HomeShortcutKind.ALBUM,
                                title = albumName,
                                targetKey = albumShortcutKey,
                                extraMeta = albumArtist
                            )
                        },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("album_bookmark_btn")
                    ) {
                        Icon(
                            imageVector = if (isAlbumBookmarked) AppIcons.Bookmark else AppIcons.BookmarkAdd,
                            contentDescription = if (isAlbumBookmarked) "Remove from Home Shortcuts" else "Add to Home Shortcuts",
                            tint = if (isAlbumBookmarked) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface
                        )
                    }
                    if (sortedTracks.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                viewModel.container.playerConnection.addToEnd(sortedTracks)
                                viewModel.showMessage("Added ${sortedTracks.size} track(s) to queue.")
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(AppIcons.QueueMusic, contentDescription = "Add Album to Queue")
                        }
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Album options")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(onClick = {
                                menuOpen = false
                                onOpenArtist(albumArtist, true)
                            }) { Text("Go to Artist") }
                            DropdownMenuItem(onClick = {
                                menuOpen = false
                                viewModel.toggleBookmarkPage(
                                    kind = HomeShortcutKind.ALBUM,
                                    title = albumName,
                                    targetKey = albumShortcutKey,
                                    extraMeta = albumArtist
                                )
                            }) {
                                Text(if (isAlbumBookmarked) "Remove from Home Shortcuts" else "Add to Home Shortcuts")
                            }
                            if (sortedTracks.isNotEmpty()) {
                                DropdownMenuItem(onClick = {
                                    menuOpen = false
                                    selectedIds = sortedTracks.map { it.id }.toSet()
                                }) { Text("Select All Tracks") }
                                DropdownMenuItem(onClick = {
                                    menuOpen = false
                                    viewModel.container.playerConnection.addPlayNext(sortedTracks)
                                    viewModel.showMessage("Queued album next.")
                                }) { Text("Play Album Next") }
                                DropdownMenuItem(onClick = {
                                    menuOpen = false
                                    onAddToPlaylist(sortedTracks.map { it.id })
                                }) { Text("Add Album to Playlist") }
                                DropdownMenuItem(onClick = {
                                    menuOpen = false
                                    onBatchTagEdit(sortedTracks.map { it.id })
                                }) { Text("Batch Edit Tags") }
                                DropdownMenuItem(onClick = {
                                    menuOpen = false
                                    viewModel.shareTracks(sortedTracks)
                                }) { Text("Share Album Tracks") }
                                DropdownMenuItem(onClick = {
                                    menuOpen = false
                                    viewModel.shareTracklistAsText("$albumName — $albumArtist", sortedTracks)
                                }) { Text("Share Tracklist as Text") }
                                if (sortedTracks.size >= 2) {
                                    DropdownMenuItem(onClick = {
                                        menuOpen = false
                                        val clean = TextNormalizer.sanitizeFilename(albumName).ifBlank { "album" }
                                        albumMergeLauncher.launch("${clean}_merged.$mergeExtension")
                                    }) { Text("Merge Album into One Track") }
                                    DropdownMenuItem(onClick = {
                                        menuOpen = false
                                        onOpenTrimAndMerge(sortedTracks.map { it.id })
                                    }) { Text("Open in Audio Merger") }
                                }
                            }
                        }
                    }
                }
            )
            Divider(color = ext.dividerColor)
        }

        if (sortedTracks.isEmpty()) {
            CadencePullRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { viewModel.pullToScanLibrary() },
                indicatorTag = "album_detail_pull_refresh",
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                EmptyStateView(
                    title = "No Tracks Found",
                    subtitle = "No audio tracks currently match this album.",
                    icon = AppIcons.Album,
                    scrollable = true,
                    minHeight = 220.dp,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
            val albumFabVisible = settings.albumPlayFabAction != PlayShuffleFabAction.HIDDEN &&
                sortedTracks.isNotEmpty() && !hasAnySelection

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val twoPane = maxWidth >= 760.dp
                val artDim = if (twoPane) 220.dp else if (isCompact) 180.dp else 210.dp

                val albumHeroPanel: @Composable () -> Unit = {
                    Surface(
                        color = ext.elevatedSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad, vertical = CadenceSpacing.lg),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val heroMaxPanPx = with(LocalDensity.current) { 280.dp.toPx() }
                            Box(contentAlignment = Alignment.Center) {
                                TrackArtwork(
                                    artworkUri = coverArtwork,
                                    contentUri = fallbackUri,
                                    contentDescription = albumName,
                                    highRes = true,
                                    cornerRadius = 8.dp,
                                    placeholderKind = ArtworkKind.ALBUM,
                                    modifier = Modifier
                                        .size(artDim)
                                        .cadenceSpringBackFocusZoom(
                                            enabled = gesturePrefs.pinchCoverFocusZoom,
                                            hapticEnabled = gesturePrefs.hapticFeedback,
                                            maxScale = 3.6f,
                                            maxPanPx = heroMaxPanPx,
                                            allowInLiteSpeed = true
                                        )
                                        .combinedClickable(
                                            onClick = { coverCtrl.openLightbox() },
                                            onLongClickLabel = "Cover art options",
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                coverCtrl.openContextMenu()
                                            }
                                        )
                                        .testTag("album_hero_artwork")
                                )
                                coverMenuSlot()
                            }
                            Spacer(Modifier.height(CadenceSpacing.md))
                            Text(
                                text = cleanUiTag(albumName),
                                style = MaterialTheme.typography.h6.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            val parsedAlbumArtists = remember(albumArtist, settings.splitArtistNamesEnabled) {
                                if (settings.splitArtistNamesEnabled) {
                                    TextNormalizer.splitArtistNames(albumArtist).ifEmpty { listOf(albumArtist) }
                                } else {
                                    listOf(albumArtist)
                                }
                            }
                            FlowRow(
                                verticalArrangement = Arrangement.Center,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp, horizontal = 8.dp)
                                    .testTag("album_hero_artist_link")
                            ) {
                                Icon(
                                    AppIcons.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colors.primary,
                                    modifier = Modifier.size(15.dp).align(Alignment.CenterVertically)
                                )
                                Spacer(Modifier.width(4.dp))
                                parsedAlbumArtists.forEachIndexed { idx, singleArtist ->
                                    Text(
                                        text = cleanUiTag(singleArtist),
                                        style = MaterialTheme.typography.subtitle2,
                                        color = MaterialTheme.colors.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.clickable { onOpenArtist(singleArtist, true) }
                                    )
                                    if (idx < parsedAlbumArtists.lastIndex) {
                                        Text(
                                            text = ", ",
                                            style = MaterialTheme.typography.subtitle2,
                                            color = ext.subtleText
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (year > 0) MetadataIconText(AppIcons.CalendarToday, year.toString())
                                MetadataIconText(AppIcons.MusicNote, "${sortedTracks.size} tracks")
                                MetadataIconText(AppIcons.Schedule, TextNormalizer.formatDuration(totalDurationMs))
                                if (formatLabel.isNotBlank()) MetadataIconText(AppIcons.GraphicEq, formatLabel)
                            }
                            Spacer(Modifier.height(CadenceSpacing.md))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                            ) {
                                Button(
                                    onClick = { viewModel.container.playerConnection.playTracks(sortedTracks, 0, false) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
                                        .testTag("album_play_all")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    SingleLineButtonLabel("PLAY ALL")
                                }
                                OutlinedButton(
                                    onClick = { viewModel.container.playerConnection.playTracks(sortedTracks.shuffled(), 0, true) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
                                        .testTag("album_shuffle")
                                ) {
                                    Icon(AppIcons.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    SingleLineButtonLabel("SHUFFLE")
                                }
                                OutlinedButton(
                                    onClick = { onAddToPlaylist(sortedTracks.map { it.id }) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                    modifier = Modifier.cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
                                ) {
                                    Icon(AppIcons.PlaylistAdd, contentDescription = "Add Album to Playlist", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                val albumTracksPane: @Composable (Modifier) -> Unit = { paneModifier ->
                    CadencePullRefreshBox(
                        isRefreshing = isRefreshing,
                        onRefresh = { viewModel.pullToScanLibrary() },
                        indicatorTag = "album_detail_pull_refresh",
                        modifier = paneModifier
                    ) {
                        LazyColumn(
                            state = albumListState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = if (albumFabVisible) 96.dp else CadenceSpacing.xl)
                        ) {
                            if (!twoPane) {
                                item(key = "album_hero") {
                                    albumHeroPanel()
                                    Divider(color = ext.dividerColor)
                                }
                            }

                            var lastDisc = -1
                            sortedTracks.forEachIndexed { idx, track ->
                                val disc = track.discNumber.coerceAtLeast(1)
                                if (hasMultiDisc && disc != lastDisc) {
                                    lastDisc = disc
                                    item(key = "disc_hdr_$disc") {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                AppIcons.DiscFull,
                                                contentDescription = null,
                                                tint = MaterialTheme.colors.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "Disc $disc",
                                                style = MaterialTheme.typography.subtitle2,
                                                color = MaterialTheme.colors.primary
                                            )
                                        }
                                        Divider(color = ext.dividerColor)
                                    }
                                }
                                item(key = "alb_tr_${track.id}", contentType = "track") {
                                    val isSelected = track.id in selectedIds
                                    TrackListItem(
                                        track = track,
                                        isPlayingCurrent = currentTrackId == track.id,
                                        isSelected = isSelected,
                                        selectionMode = hasAnySelection,
                                        leadingNumber = if (settings.showTrackNumbersInAlbums) {
                                            if (track.trackNumber > 0) "${track.trackNumber}" else "${idx + 1}"
                                        } else null,
                                        hideAlbumInSubtitle = true,
                                        onClick = {
                                            if (hasAnySelection) {
                                                selectedIds = if (isSelected) selectedIds - track.id else selectedIds + track.id
                                            } else {
                                                viewModel.container.playerConnection.playTracks(sortedTracks, idx, false)
                                            }
                                        },
                                        onLongClick = {
                                            selectedIds = if (isSelected) selectedIds - track.id else selectedIds + track.id
                                        },
                                        onMoreClick = { onTrackMore(track) },
                                        onToggleFavorite = { viewModel.toggleFavorite(track) },
                                        onSwipePlayNext = {
                                            viewModel.container.playerConnection.addPlayNext(listOf(track))
                                            viewModel.showMessage("Playing next: ${TextNormalizer.stripUrlsForDisplay(track.title, true)}")
                                        },
                                        onSwipeAddToQueue = {
                                            viewModel.container.playerConnection.addToEnd(listOf(track))
                                            viewModel.showMessage("Added to queue: ${TextNormalizer.stripUrlsForDisplay(track.title, true)}")
                                        },
                                        modifier = cadenceAnimateItem(!(ext.isLiteSpeed || ext.config.reducedMotion))
                                    )
                                }
                            }

                            if (moreByArtist.isNotEmpty()) {
                                item(key = "more_by_artist") {
                                    Column(modifier = Modifier.padding(top = CadenceSpacing.lg)) {
                                        Text(
                                            text = "More by ${cleanUiTag(albumArtist)}",
                                            style = MaterialTheme.typography.h6,
                                            modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                                        )
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = hPad),
                                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                        ) {
                                            items(moreByArtist, key = { "more_alb_${it.album}_${it.albumArtist}" }, contentType = { "album_card" }) { other ->
                                                val cardWidth = if (isCompact) 124.dp else 140.dp
                                                val key = "${other.album}||${other.albumArtist}"
                                                val isOtherSelected = key in selectedMoreAlbumKeys
                                                CadenceAlbumCard(
                                                    album = other,
                                                    isSelected = isOtherSelected,
                                                    selectionActive = hasAnySelection,
                                                    showYearInSubtitle = true,
                                                    onToggleCheck = {
                                                        selectedMoreAlbumKeys = if (isOtherSelected) selectedMoreAlbumKeys - key else selectedMoreAlbumKeys + key
                                                    },
                                                    onClick = {
                                                        if (hasAnySelection) {
                                                            selectedMoreAlbumKeys = if (isOtherSelected) selectedMoreAlbumKeys - key else selectedMoreAlbumKeys + key
                                                        } else {
                                                            onOpenAlbum(other.album, other.albumArtist)
                                                        }
                                                    },
                                                    onLongClick = {
                                                        selectedMoreAlbumKeys = if (isOtherSelected) selectedMoreAlbumKeys - key else selectedMoreAlbumKeys + key
                                                    },
                                                    onMoreClick = { onAlbumMore(CollectionSheetTarget.Album(other)) },
                                                    modifier = Modifier.width(cardWidth).testTag("album_more_card_${other.album}")
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (onOpenShortcut != null) {
                                item(key = "album_footer_shortcuts") {
                                    ScreenFooterShortcutsSection(viewModel = viewModel, onOpenShortcut = onOpenShortcut, horizontalPadding = hPad)
                                }
                            }
                        }
                        val trackIndexOffset = if (twoPane) 0 else 1
                        FastScrollLazyListOverlay(
                            listState = albumListState,
                            itemCount = sortedTracks.size + trackIndexOffset,
                            labelForIndex = { idx ->
                                val tIdx = (idx - trackIndexOffset).coerceIn(0, sortedTracks.lastIndex)
                                "#${tIdx + 1}"
                            }
                        )
                    }
                }

                if (twoPane) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Surface(
                            color = ext.elevatedSurface,
                            modifier = Modifier
                                .width(340.dp)
                                .fillMaxHeight()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                albumHeroPanel()
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(0.8.dp)
                                .fillMaxHeight()
                                .background(ext.dividerColor)
                        )
                        albumTracksPane(Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    albumTracksPane(Modifier.fillMaxSize())
                }
                if (albumFabVisible) {
                    PlayShuffleEditableFab(
                        page = PlayShuffleFabPage.ALBUM,
                        action = settings.albumPlayFabAction,
                        onExecuteAction = { act ->
                            viewModel.executePlayShuffleFabAction(act, sortedTracks, "No tracks in this album.")
                        },
                        onChangeDefaultAction = { act ->
                            viewModel.updatePlayShuffleFabAction(PlayShuffleFabPage.ALBUM, act)
                        },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 20.dp, bottom = 16.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ArtistDetailScreen(
    artistName: String,
    isAlbumArtist: Boolean,
    viewModel: MainViewModel,
    currentTrackId: Long?,
    onBack: () -> Unit,
    onOpenAlbum: (String, String) -> Unit,
    onAddToPlaylist: (List<Long>) -> Unit,
    onBatchTagEdit: (List<Long>) -> Unit,
    onTrackMore: (TrackEntity) -> Unit,
    onAlbumMore: (CollectionSheetTarget.Album) -> Unit,
    onOpenShortcut: ((HomeShortcutItem) -> Unit)? = null
) {
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val tracks by remember(artistName, isAlbumArtist) {
        viewModel.observeTracksForArtist(artistName, isAlbumArtist)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val albums by remember(artistName, isAlbumArtist) {
        viewModel.observeAlbumsForArtist(artistName, isAlbumArtist)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isLibraryRefreshing.collectAsStateWithLifecycle()
    val artistArtworkSearchState by viewModel.artistArtworkSearchState.collectAsStateWithLifecycle()
    val albumsAsList = settings.artistDetailAlbumsAsList
    val (albumSortOption, albumSortDirection) = settings.effectiveCollectionSort("artist_albums", CollectionSortOption.YEAR_DESC)
    val sortedAlbums = remember(albums, albumSortOption, albumSortDirection) {
        val cmp: Comparator<com.example.data.db.AlbumSummary> = when (albumSortOption.canonical()) {
            CollectionSortOption.TRACK_COUNT_DESC -> compareBy<com.example.data.db.AlbumSummary> { it.trackCount }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.album }
            CollectionSortOption.DURATION_DESC -> compareBy<com.example.data.db.AlbumSummary> { it.totalDurationMs }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.album }
            CollectionSortOption.YEAR_DESC -> compareBy<com.example.data.db.AlbumSummary> { it.year }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.album }
            else -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.album }
        }
        if (albumSortDirection == com.example.core.model.SortDirection.DESC) {
            albums.sortedWith(cmp.reversed())
        } else {
            albums.sortedWith(cmp)
        }
    }
    val trackSortMode = settings.artistDetailTrackSortMode // 0=Album, 1=Title, 2=Most Played
    val trackSortDirection = settings.effectiveArtistTrackSortDirection()
    val displayedTracks = remember(tracks, trackSortMode, trackSortDirection) {
        val cmp: Comparator<TrackEntity> = when (trackSortMode) {
            1 -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            2 -> compareBy<TrackEntity> { it.playCount }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            else -> compareBy<TrackEntity, String>(String.CASE_INSENSITIVE_ORDER) { it.album }
                .thenBy { it.discNumber.coerceAtLeast(1) }
                .thenBy { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
        }
        if (trackSortDirection == com.example.core.model.SortDirection.DESC) {
            tracks.sortedWith(cmp.reversed())
        } else {
            tracks.sortedWith(cmp)
        }
    }

    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var selectedAlbumKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    val hasAnySelection = selectedIds.isNotEmpty() || selectedAlbumKeys.isNotEmpty()
    fun clearArtistSelection() {
        selectedIds = emptySet()
        selectedAlbumKeys = emptySet()
    }
    var menuOpen by remember { mutableStateOf(false) }
    var albumSortMenuOpen by remember { mutableStateOf(false) }
    var showArtistArtworkDialog by remember { mutableStateOf(false) }

    val normArtistKey = remember(artistName) { TextNormalizer.normalizeForSearch(artistName).ifBlank { artistName.lowercase() } }
    val hasCustomArtistArt = !settings.artistArtworkOverrides[normArtistKey].isNullOrBlank()
    val isArtistBookmarked = viewModel.isPageBookmarked(settings.homeShortcuts, HomeShortcutKind.ARTIST, artistName)

    BackHandler(enabled = hasAnySelection) {
        clearArtistSelection()
    }

    if (showArtistArtworkDialog) {
        ArtistArtworkSearchDialog(
            artistName = artistName,
            searchState = artistArtworkSearchState,
            hasCustomOverride = hasCustomArtistArt,
            onSearch = { q -> viewModel.searchArtistArtworkOnline(artistName, q) },
            onSelectUrl = { url -> viewModel.saveArtistArtworkFromUrl(artistName, url) },
            onPickLocalImage = { uri -> viewModel.saveArtistArtworkFromUri(artistName, uri) },
            onResetDefault = { viewModel.clearArtistArtworkOverride(artistName) },
            onDismiss = { showArtistArtworkDialog = false }
        )
    }

    val heroArtwork = remember(albums, tracks, settings.artistArtworkOverrides, normArtistKey) {
        settings.artistArtworkOverrides[normArtistKey]?.takeIf { it.isNotBlank() }
            ?: albums.firstNotNullOfOrNull { it.artworkUri }
            ?: tracks.firstNotNullOfOrNull { it.artworkUri }
    }
    val heroFallbackUri = remember(albums, tracks) {
        albums.firstNotNullOfOrNull { it.fallbackContentUri } ?: tracks.firstOrNull()?.contentUri
    }
    val hasArtwork = !heroArtwork.isNullOrBlank() || tracks.any { it.hasEmbeddedArtwork }
    val totalDurationMs = remember(tracks) { tracks.sumOf { it.durationMs } }
    val topGenres = remember(tracks) {
        tracks.map { it.genre.trim() }.filter { it.isNotBlank() }.distinct().take(2)
    }

    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    val (artistCoverCtrl, artistCoverMenuSlot) = rememberCoverArtController(
        title = artistName,
        subtitle = "${albums.size} albums • ${tracks.size} tracks",
        artworkUri = heroArtwork,
        contentUri = heroFallbackUri,
        hasArtwork = hasArtwork,
        onSaveCover = { onNeedRuntimePerm ->
            fun doSave() {
                scope.launch {
                    viewModel.saveCoverArtToGallery(heroArtwork, heroFallbackUri, artistName)
                        .onSuccess { viewModel.showMessage(it) }
                        .onFailure { err ->
                            viewModel.showMessage(err.localizedMessage ?: "No cover art to save.")
                        }
                }
            }
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                !StorageAccessHelper.detectFast(context).hasDirectFileWrite
            ) {
                onNeedRuntimePerm { doSave() }
            } else {
                doSave()
            }
        },
        onShareCover = { viewModel.shareCoverArt(heroArtwork, heroFallbackUri, artistName) },
        onApplyCoverBytes = { bytes, mime, onNeedPendingIntent, onNeedRuntimePerm, onNeedFolderAccess ->
            fun applyNow() {
                if (displayedTracks.isEmpty()) return
                scope.launch {
                    when (val outcome = viewModel.changeAlbumCoverArtWithBytes(displayedTracks, bytes, mime)) {
                        is TagWriteOutcome.Success -> viewModel.showMessage(outcome.message)
                        is TagWriteOutcome.NeedsRuntimeStoragePermission -> onNeedRuntimePerm { applyNow() }
                        is TagWriteOutcome.NeedsFolderWriteAccess -> onNeedFolderAccess(outcome.folderHint, outcome.reason) { applyNow() }
                        is TagWriteOutcome.NeedsUserPermission -> onNeedPendingIntent(outcome.pendingIntent) { applyNow() }
                        is TagWriteOutcome.Failure -> viewModel.showMessage(outcome.reason)
                    }
                }
            }
            applyNow()
        },
        onPrepareCoverBytes = { uri -> viewModel.prepareCoverBytes(uri) },
        onUseCoverColorsAsTheme = if (hasArtwork) {
            {
                viewModel.applyCoverArtworkAsTheme(heroArtwork, heroFallbackUri, artistName)
            }
        } else null,
        onMessage = { viewModel.showMessage(it) }
    )

    val gesturePrefs = LocalGesturePrefs.current
    val artistScope = rememberCoroutineScope()
    val artistListState = rememberLazyListState()

    val artistBatchTools = LocalBatchActionTools.current
    val artistChosen = remember(displayedTracks, selectedIds, selectedAlbumKeys, sortedAlbums) {
        val base = if (selectedIds.isEmpty()) emptyList() else displayedTracks.filter { it.id in selectedIds }
        if (selectedAlbumKeys.isEmpty()) {
            base
        } else {
            val pickedAlbums = sortedAlbums.filter { "${it.album}||${it.albumArtist}" in selectedAlbumKeys }
            val pickedPairs = pickedAlbums.map { it.album to it.albumArtist }.toSet()
            val pickedNames = pickedAlbums.map { it.album }.toSet()
            val albumTracks = displayedTracks.filter { tr ->
                val aa = tr.albumArtist.ifBlank { tr.artist }
                (tr.album to aa) in pickedPairs || tr.album in pickedNames
            }
            (base + albumTracks).distinctBy { it.id }
        }
    }
    val artistSelectionCount = if (selectedAlbumKeys.isNotEmpty() && selectedIds.isEmpty()) {
        selectedAlbumKeys.size
    } else if (selectedAlbumKeys.isNotEmpty()) {
        artistChosen.size
    } else {
        selectedIds.size
    }
    val artistBatchConfig = if (!hasAnySelection) null else BatchActionBarOverlayConfig(
            key = "artist_detail",
            selectedCount = artistSelectionCount,
            onCancel = { clearArtistSelection() },
            onSelectAll = {
                if (selectedAlbumKeys.isNotEmpty() && selectedIds.isEmpty()) {
                    selectedAlbumKeys = sortedAlbums.map { "${it.album}||${it.albumArtist}" }.toSet()
                } else {
                    selectedIds = displayedTracks.map { it.id }.toSet()
                }
            },
            onInvertSelection = {
                if (selectedAlbumKeys.isNotEmpty() && selectedIds.isEmpty()) {
                    val allKeys = sortedAlbums.map { "${it.album}||${it.albumArtist}" }.toSet()
                    selectedAlbumKeys = allKeys - selectedAlbumKeys
                } else {
                    selectedIds = displayedTracks.filter { it.id !in selectedIds }.map { it.id }.toSet()
                }
            },
            onPlayNow = {
                if (artistChosen.isNotEmpty()) viewModel.container.playerConnection.playTracks(artistChosen, 0)
                clearArtistSelection()
            },
            onPlayNext = {
                if (artistChosen.isNotEmpty()) {
                    viewModel.container.playerConnection.addPlayNext(artistChosen)
                    viewModel.showMessage("Queued ${artistChosen.size} track(s) next.")
                }
                clearArtistSelection()
            },
            onAddToQueue = {
                if (artistChosen.isNotEmpty()) {
                    viewModel.container.playerConnection.addToEnd(artistChosen)
                    viewModel.showMessage("Queued ${artistChosen.size} track(s).")
                }
                clearArtistSelection()
            },
            onAddToPlaylist = {
                val ids = artistChosen.map { it.id }
                if (ids.isNotEmpty()) onAddToPlaylist(ids)
                clearArtistSelection()
            },
            onToggleFavorite = artistBatchTools?.let { tools ->
                {
                    if (artistChosen.isNotEmpty()) tools.onToggleFavoriteBatch(artistChosen)
                    clearArtistSelection()
                }
            },
            onBatchTagEdit = {
                val ids = artistChosen.map { it.id }
                if (ids.isNotEmpty()) onBatchTagEdit(ids)
                clearArtistSelection()
            },
            onTrimSelected = if (artistBatchTools != null && artistChosen.size == 1) {
                {
                    val id = artistChosen.first().id
                    clearArtistSelection()
                    artistBatchTools.onOpenTrimmer(id)
                }
            } else null,
            onMergeSelected = if (artistBatchTools != null && artistChosen.size >= 2) {
                {
                    val ids = artistChosen.map { it.id }
                    clearArtistSelection()
                    artistBatchTools.onOpenMerger(ids)
                }
            } else null,
            onExportM3u = artistBatchTools?.let { tools ->
                {
                    if (artistChosen.isNotEmpty()) tools.onExportM3u8("${artistName}.m3u8", artistChosen)
                    clearArtistSelection()
                }
            },
            onShareTracklistText = artistBatchTools?.let { tools ->
                {
                    if (artistChosen.isNotEmpty()) tools.onShareTracklistText(artistChosen)
                    clearArtistSelection()
                }
            },
            onShare = {
                if (artistChosen.isNotEmpty()) viewModel.shareTracks(artistChosen)
                clearArtistSelection()
            },
            onDelete = if (artistBatchTools != null && artistChosen.isNotEmpty()) {
                {
                    artistBatchTools.onRequestDeleteTracks(artistChosen) {
                        clearArtistSelection()
                    }
                }
            } else null,
            showSelectAll = true
        )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("artist_detail_screen")
    ) {
        if (artistBatchConfig != null) {
            CollectionBatchActionBar(artistBatchConfig)
            Divider(color = ext.dividerColor)
        } else {
            CadenceAdaptiveTopBar(
                title = {
                    Text(
                        cleanUiTag(artistName),
                        style = MaterialTheme.typography.h6,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.cadenceDoubleTapHeaderToTop(
                            enabled = gesturePrefs.doubleTapHeaderScrollTop,
                            hapticFeedback = gesturePrefs.hapticFeedback,
                            onDoubleTapToTop = { artistScope.launch { artistListState.animateScrollToItem(0) } }
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            viewModel.toggleBookmarkPage(
                                kind = HomeShortcutKind.ARTIST,
                                title = artistName,
                                targetKey = artistName,
                                extraMeta = isAlbumArtist.toString()
                            )
                        },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("artist_bookmark_btn")
                    ) {
                        Icon(
                            imageVector = if (isArtistBookmarked) AppIcons.Bookmark else AppIcons.BookmarkAdd,
                            contentDescription = if (isArtistBookmarked) "Remove from Home Shortcuts" else "Add to Home Shortcuts",
                            tint = if (isArtistBookmarked) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface
                        )
                    }
                    if (displayedTracks.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                viewModel.container.playerConnection.addToEnd(displayedTracks)
                                viewModel.showMessage("Added ${displayedTracks.size} track(s) to queue.")
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(AppIcons.QueueMusic, contentDescription = "Add Artist Tracks to Queue")
                        }
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Artist options")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(onClick = {
                                menuOpen = false
                                showArtistArtworkDialog = true
                            }) { Text("Set Artist Artwork") }
                            DropdownMenuItem(onClick = {
                                menuOpen = false
                                viewModel.toggleBookmarkPage(
                                    kind = HomeShortcutKind.ARTIST,
                                    title = artistName,
                                    targetKey = artistName,
                                    extraMeta = isAlbumArtist.toString()
                                )
                            }) {
                                Text(if (isArtistBookmarked) "Remove from Home Shortcuts" else "Add to Home Shortcuts")
                            }
                            if (displayedTracks.isNotEmpty()) {
                                DropdownMenuItem(onClick = {
                                    menuOpen = false
                                    selectedIds = displayedTracks.map { it.id }.toSet()
                                }) { Text("Select All Tracks") }
                                DropdownMenuItem(onClick = {
                                    menuOpen = false
                                    viewModel.container.playerConnection.addPlayNext(displayedTracks)
                                    viewModel.showMessage("Queued artist tracks next.")
                                }) { Text("Play All Next") }
                                DropdownMenuItem(onClick = {
                                    menuOpen = false
                                    onAddToPlaylist(displayedTracks.map { it.id })
                                }) { Text("Add All to Playlist") }
                                DropdownMenuItem(onClick = {
                                    menuOpen = false
                                    onBatchTagEdit(displayedTracks.map { it.id })
                                }) { Text("Batch Edit Tags") }
                                DropdownMenuItem(onClick = {
                                    menuOpen = false
                                    viewModel.shareTracks(displayedTracks)
                                }) { Text("Share Tracks") }
                                DropdownMenuItem(onClick = {
                                    menuOpen = false
                                    viewModel.shareTracklistAsText("$artistName — Discography", displayedTracks)
                                }) { Text("Share Tracklist as Text") }
                            }
                        }
                    }
                }
            )
            Divider(color = ext.dividerColor)
        }

        if (tracks.isEmpty()) {
            CadencePullRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { viewModel.pullToScanLibrary() },
                indicatorTag = "artist_detail_pull_refresh",
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                EmptyStateView(
                    title = "No Tracks Found",
                    subtitle = "No audio tracks currently match this artist.",
                    icon = AppIcons.Person,
                    scrollable = true,
                    minHeight = 220.dp,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
            val albumsHeaderCount = if (albums.isNotEmpty()) {
                if (albumsAsList) albums.size + 1 else 1
            } else 0
            val artistFabVisible = settings.artistPlayFabAction != PlayShuffleFabAction.HIDDEN &&
                displayedTracks.isNotEmpty() && !hasAnySelection

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val twoPane = maxWidth >= 760.dp
                val avatarSize = if (twoPane) 192.dp else if (isCompact) 156.dp else 184.dp

                val artistHeroPanel: @Composable () -> Unit = {
                    Surface(
                        color = ext.elevatedSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad, vertical = CadenceSpacing.lg),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val heroMaxPanPx = with(LocalDensity.current) { 280.dp.toPx() }
                            Box(contentAlignment = Alignment.Center) {
                                ArtistAvatar(
                                    artistName = artistName,
                                    artworkUri = heroArtwork,
                                    fallbackContentUri = heroFallbackUri,
                                    size = avatarSize,
                                    modifier = Modifier
                                        .cadenceSpringBackFocusZoom(
                                            enabled = gesturePrefs.pinchCoverFocusZoom,
                                            hapticEnabled = gesturePrefs.hapticFeedback,
                                            maxScale = 3.6f,
                                            maxPanPx = heroMaxPanPx,
                                            allowInLiteSpeed = true
                                        )
                                        .combinedClickable(
                                            onClick = { artistCoverCtrl.openLightbox() },
                                            onLongClickLabel = "Cover art options",
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                artistCoverCtrl.openContextMenu()
                                            }
                                        )
                                        .testTag("artist_hero_artwork")
                                )
                                artistCoverMenuSlot()
                            }
                            Spacer(Modifier.height(CadenceSpacing.md))
                            Text(
                                text = cleanUiTag(artistName),
                                style = MaterialTheme.typography.h6.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                MetadataIconText(AppIcons.Album, "${albums.size} albums")
                                MetadataIconText(AppIcons.MusicNote, "${tracks.size} tracks")
                                MetadataIconText(AppIcons.Schedule, TextNormalizer.formatDuration(totalDurationMs))
                                topGenres.forEach { g -> MetadataIconText(AppIcons.Category, g) }
                            }
                            Spacer(Modifier.height(CadenceSpacing.md))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                            ) {
                                Button(
                                    onClick = { viewModel.container.playerConnection.playTracks(displayedTracks, 0, false) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
                                        .testTag("artist_play_all")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    SingleLineButtonLabel("PLAY ALL")
                                }
                                OutlinedButton(
                                    onClick = { viewModel.container.playerConnection.playTracks(displayedTracks.shuffled(), 0, true) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
                                        .testTag("artist_shuffle")
                                ) {
                                    Icon(AppIcons.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    SingleLineButtonLabel("SHUFFLE")
                                }
                                OutlinedButton(
                                    onClick = { onAddToPlaylist(displayedTracks.map { it.id }) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                    modifier = Modifier.cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
                                ) {
                                    Icon(AppIcons.PlaylistAdd, contentDescription = "Add All to Playlist", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                val artistDetailPane: @Composable (Modifier) -> Unit = { paneModifier ->
                    CadencePullRefreshBox(
                        isRefreshing = isRefreshing,
                        onRefresh = { viewModel.pullToScanLibrary() },
                        indicatorTag = "artist_detail_pull_refresh",
                        modifier = paneModifier
                    ) {
                        LazyColumn(
                            state = artistListState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = if (artistFabVisible) 96.dp else CadenceSpacing.xl)
                        ) {
                            if (!twoPane) {
                                item(key = "artist_hero") {
                                    artistHeroPanel()
                                    Divider(color = ext.dividerColor)
                                }
                            }

                            if (sortedAlbums.isNotEmpty()) {
                                item(key = "artist_albums_hdr") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = hPad, end = CadenceSpacing.xs, top = CadenceSpacing.sm, bottom = CadenceSpacing.xs),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Albums (${sortedAlbums.size})",
                                            style = MaterialTheme.typography.h6.tabular(),
                                            modifier = Modifier.weight(1f)
                                        )
                                        CollectionSortButton(
                                            selected = albumSortOption,
                                            direction = albumSortDirection,
                                            options = listOf(
                                                CollectionSortOption.NAME_ASC,
                                                CollectionSortOption.YEAR_DESC,
                                                CollectionSortOption.TRACK_COUNT_DESC,
                                                CollectionSortOption.DURATION_DESC
                                            ),
                                            contentDescription = "Sort Albums",
                                            onSelectOption = { viewModel.updateCollectionSort("artist_albums", it) },
                                            onSelectDirection = { viewModel.updateCollectionSortDirection("artist_albums", it) }
                                        )
                                        IconButton(
                                            onClick = { viewModel.updateSettings { it.copy(artistDetailAlbumsAsList = !albumsAsList) } },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = if (albumsAsList) AppIcons.GridView else AppIcons.ViewList,
                                                contentDescription = if (albumsAsList) "Switch Albums to Grid" else "Switch Albums to List"
                                            )
                                        }
                                    }
                                }

                                if (albumsAsList) {
                                    items(sortedAlbums, key = { "art_albl_${it.album}_${it.albumArtist}" }, contentType = { "collection_album" }) { album ->
                                        val yr = if (album.year > 0) "${album.year} • " else ""
                                        val albKey = "${album.album}||${album.albumArtist}"
                                        val isAlbSelected = albKey in selectedAlbumKeys
                                        CollectionListRow(
                                            title = album.album,
                                            subtitle = "$yr${album.trackCount} tracks",
                                            artworkUri = album.artworkUri,
                                            fallbackContentUri = album.fallbackContentUri,
                                            placeholderKind = ArtworkKind.ALBUM,
                                            leadingIcon = null,
                                            isSelected = isAlbSelected,
                                            selectionMode = hasAnySelection,
                                            onClick = {
                                                if (hasAnySelection) {
                                                    selectedAlbumKeys = if (isAlbSelected) selectedAlbumKeys - albKey else selectedAlbumKeys + albKey
                                                } else {
                                                    onOpenAlbum(album.album, album.albumArtist)
                                                }
                                            },
                                            onLongClick = {
                                                selectedAlbumKeys = if (isAlbSelected) selectedAlbumKeys - albKey else selectedAlbumKeys + albKey
                                            },
                                            onMoreClick = { onAlbumMore(CollectionSheetTarget.Album(album)) },
                                            onSwipePlayNext = {
                                                val aTracks = tracks.filter { it.album == album.album }
                                                if (aTracks.isNotEmpty()) {
                                                    viewModel.container.playerConnection.addPlayNext(aTracks)
                                                    viewModel.showMessage("Playing next: ${TextNormalizer.stripUrlsForDisplay(album.album, true)}")
                                                }
                                            },
                                            onSwipeAddToQueue = {
                                                val aTracks = tracks.filter { it.album == album.album }
                                                if (aTracks.isNotEmpty()) {
                                                    viewModel.container.playerConnection.addToEnd(aTracks)
                                                    viewModel.showMessage("Added album to queue: ${TextNormalizer.stripUrlsForDisplay(album.album, true)}")
                                                }
                                            },
                                            modifier = cadenceAnimateItem(!(ext.isLiteSpeed || ext.config.reducedMotion))
                                        )
                                    }
                                } else {
                                    item(key = "artist_albums_shelf") {
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = hPad, vertical = CadenceSpacing.xs),
                                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                        ) {
                                            items(sortedAlbums, key = { "art_alb_${it.album}_${it.albumArtist}" }, contentType = { "album_card" }) { album ->
                                                val cardWidth = if (isCompact) 124.dp else 140.dp
                                                val albKey = "${album.album}||${album.albumArtist}"
                                                val isAlbSelected = albKey in selectedAlbumKeys
                                                CadenceAlbumCard(
                                                    album = album,
                                                    isSelected = isAlbSelected,
                                                    selectionActive = hasAnySelection,
                                                    showYearInSubtitle = true,
                                                    onToggleCheck = {
                                                        selectedAlbumKeys = if (isAlbSelected) selectedAlbumKeys - albKey else selectedAlbumKeys + albKey
                                                    },
                                                    onClick = {
                                                        if (hasAnySelection) {
                                                            selectedAlbumKeys = if (isAlbSelected) selectedAlbumKeys - albKey else selectedAlbumKeys + albKey
                                                        } else {
                                                            onOpenAlbum(album.album, album.albumArtist)
                                                        }
                                                    },
                                                    onLongClick = {
                                                        selectedAlbumKeys = if (isAlbSelected) selectedAlbumKeys - albKey else selectedAlbumKeys + albKey
                                                    },
                                                    onMoreClick = { onAlbumMore(CollectionSheetTarget.Album(album)) },
                                                    modifier = Modifier.width(cardWidth).testTag("artist_album_card_${album.album}")
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "artist_tracks_header") {
                                Column(modifier = Modifier.padding(top = CadenceSpacing.sm)) {
                                    Text(
                                        text = "Tracks (${displayedTracks.size})",
                                        style = MaterialTheme.typography.h6.tabular(),
                                        modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.xs)
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = hPad, vertical = 2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                                    ) {
                                        itemsIndexed(listOf("By Album", "Title", "Most Played"), key = { idx, _ -> "sort_chip_$idx" }, contentType = { _, _ -> "sort_chip" }) { idx, label ->
                                            CadenceFilterChip(
                                                selected = trackSortMode == idx,
                                                onClick = {
                                                    val defaultDir = if (idx == 2) com.example.core.model.SortDirection.DESC else com.example.core.model.SortDirection.ASC
                                                    viewModel.updateSettings {
                                                        it.copy(
                                                            artistDetailTrackSortMode = idx,
                                                            artistDetailTrackSortDirection = defaultDir
                                                        )
                                                    }
                                                },
                                                label = label
                                            )
                                        }
                                        item(key = "sort_chip_dir", contentType = "sort_chip") {
                                            val isAsc = trackSortDirection == com.example.core.model.SortDirection.ASC
                                            CadenceFilterChip(
                                                selected = !isAsc,
                                                leadingIcon = if (isAsc) AppIcons.ArrowUpward else AppIcons.ArrowDownward,
                                                onClick = {
                                                    val nextDir = if (isAsc) com.example.core.model.SortDirection.DESC else com.example.core.model.SortDirection.ASC
                                                    viewModel.updateSettings { it.copy(artistDetailTrackSortDirection = nextDir) }
                                                },
                                                label = if (isAsc) "Ascending" else "Descending"
                                            )
                                        }
                                    }
                                    Divider(color = ext.dividerColor, modifier = Modifier.padding(top = CadenceSpacing.xs))
                                }
                            }

                            itemsIndexed(displayedTracks, key = { _, t -> "art_tr_${t.id}" }, contentType = { _, _ -> "track" }) { idx, track ->
                                val isSelected = track.id in selectedIds
                                TrackListItem(
                                    track = track,
                                    isPlayingCurrent = currentTrackId == track.id,
                                    isSelected = isSelected,
                                    selectionMode = hasAnySelection,
                                    hideArtistInSubtitle = true,
                                    onClick = {
                                        if (hasAnySelection) {
                                            selectedIds = if (isSelected) selectedIds - track.id else selectedIds + track.id
                                        } else {
                                            viewModel.container.playerConnection.playTracks(displayedTracks, idx, false)
                                        }
                                    },
                                    onLongClick = {
                                        selectedIds = if (isSelected) selectedIds - track.id else selectedIds + track.id
                                    },
                                    onMoreClick = { onTrackMore(track) },
                                    onToggleFavorite = { viewModel.toggleFavorite(track) },
                                    onSwipePlayNext = {
                                        viewModel.container.playerConnection.addPlayNext(listOf(track))
                                        viewModel.showMessage("Playing next: ${TextNormalizer.stripUrlsForDisplay(track.title, true)}")
                                    },
                                    onSwipeAddToQueue = {
                                        viewModel.container.playerConnection.addToEnd(listOf(track))
                                        viewModel.showMessage("Added to queue: ${TextNormalizer.stripUrlsForDisplay(track.title, true)}")
                                    },
                                    modifier = cadenceAnimateItem(!(ext.isLiteSpeed || ext.config.reducedMotion))
                                )
                            }

                            if (onOpenShortcut != null) {
                                item(key = "artist_footer_shortcuts") {
                                    ScreenFooterShortcutsSection(viewModel = viewModel, onOpenShortcut = onOpenShortcut, horizontalPadding = hPad)
                                }
                            }
                        }
                        val headerItems = (if (twoPane) 0 else 1) + albumsHeaderCount + 1
                        FastScrollLazyListOverlay(
                            listState = artistListState,
                            itemCount = displayedTracks.size + headerItems,
                            labelForIndex = { idx ->
                                val tIdx = (idx - headerItems).coerceIn(0, displayedTracks.lastIndex)
                                displayedTracks.getOrNull(tIdx)?.title?.firstOrNull()?.uppercaseChar()?.toString() ?: "#"
                            }
                        )
                    }
                }

                if (twoPane) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Surface(
                            color = ext.elevatedSurface,
                            modifier = Modifier
                                .width(340.dp)
                                .fillMaxHeight()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                artistHeroPanel()
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(0.8.dp)
                                .fillMaxHeight()
                                .background(ext.dividerColor)
                        )
                        artistDetailPane(Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    artistDetailPane(Modifier.fillMaxSize())
                }
                if (artistFabVisible) {
                    PlayShuffleEditableFab(
                        page = PlayShuffleFabPage.ARTIST,
                        action = settings.artistPlayFabAction,
                        onExecuteAction = { act ->
                            viewModel.executePlayShuffleFabAction(act, displayedTracks, "No tracks by this artist.")
                        },
                        onChangeDefaultAction = { act ->
                            viewModel.updatePlayShuffleFabAction(PlayShuffleFabPage.ARTIST, act)
                        },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 20.dp, bottom = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun MetadataIconText(icon: ImageVector, text: String) {
    val ext = LocalCadenceTheme.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ext.subtleText,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.caption.tabular(),
            color = ext.subtleText,
            maxLines = 1,
            softWrap = false
        )
    }
}
