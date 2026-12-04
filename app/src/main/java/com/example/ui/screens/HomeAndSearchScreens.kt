package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Divider
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import com.example.ui.icons.AppIcons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.model.GeneratedSmartMix
import com.example.core.model.HomeCreateFabAction
import com.example.core.model.HomeLayoutMode
import com.example.core.model.HomeSectionKey
import com.example.core.model.HomeShortcutItem
import com.example.core.model.HomeShortcutKind
import com.example.core.model.HomeShortcutSorter
import com.example.core.model.LibraryTabKey
import com.example.core.model.PlayShuffleFabAction
import com.example.core.model.PlayShuffleFabPage
import com.example.core.model.RatingSystemMode
import com.example.core.model.SearchFabAction
import com.example.core.model.SmartViewCategory
import com.example.core.util.TextNormalizer
import com.example.data.db.AlbumSummary
import com.example.data.db.ArtistSummary
import com.example.data.db.FolderSummary
import com.example.data.db.PlaylistCoverTuple
import com.example.data.db.PlaylistWithCount
import com.example.data.db.PodcastEntity
import com.example.data.db.PodcastEpisodeEntity
import com.example.data.db.RadioStationEntity
import com.example.data.db.StreamHistoryEntity
import com.example.data.db.TrackEntity
import com.example.data.stream.StreamRepository
import com.example.ui.components.ArtistAvatar
import com.example.ui.components.ArtistRowItem
import com.example.ui.components.ArtworkKind
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceAlbumCard
import com.example.ui.components.CadenceButtonDefaults
import com.example.ui.components.CadenceCollectionCard
import com.example.ui.components.CadenceInlineSearchBar
import com.example.ui.components.CadenceSectionHeader
import com.example.ui.components.CadenceStringTabStrip
import com.example.ui.components.CadenceTopTabStrip
import com.example.ui.components.ChromeBookmarkShortcutChip
import com.example.ui.components.CollectionListRow
import com.example.ui.components.CollectionSheetTarget
import com.example.ui.components.CreatePlaylistDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HomeCreateEditableFab
import com.example.ui.components.InlineArtistAlbumMeta
import com.example.ui.components.LibraryTabBarEditorDialog
import com.example.ui.components.LocalDisplayTextPrefs
import com.example.ui.components.LocalGesturePrefs
import com.example.ui.components.PlayShuffleEditableFab
import com.example.ui.components.PlaylistCollageArtwork
import com.example.ui.components.SearchFilterEditableFab
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackListItem
import com.example.ui.components.cadenceDoubleTapHeaderToTop
import com.example.ui.components.cadencePressScale
import com.example.ui.components.cleanUiTag
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.LocalRatingSystemMode
import com.example.ui.theme.isVocalRemoverSupportedDevice
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

private val HOME_LOSSLESS_FORMATS = setOf("FLAC", "ALAC", "WAV", "AIFF", "APE")

@OptIn(ExperimentalMaterialApi::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    hasAudioPermission: Boolean,
    onRequestAudioPermission: () -> Unit,
    onOpenAlbum: (AlbumSummary) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onOpenFolder: (FolderSummary) -> Unit,
    onOpenLibraryTab: (LibraryTabKey) -> Unit,
    onOpenGeneratedMix: (GeneratedSmartMix) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenTools: (Int) -> Unit = {},
    onOpenToolsHub: () -> Unit = { onOpenTools(0) },
    onOpenTrimmer: () -> Unit = { onOpenTools(3) },
    onOpenMerger: () -> Unit = { onOpenTools(4) },
    onOpenTagFixer: () -> Unit = { onOpenTools(1) },
    onOpenLyricFetcher: () -> Unit = { onOpenTools(2) },
    onOpenDeduplicator: () -> Unit = { onOpenTools(0) },
    onOpenVocalRemover: () -> Unit = { onOpenToolsHub() },
    onOpenGenre: (String) -> Unit = {},
    onOpenYear: (Int) -> Unit = {},
    onOpenSmartPlaylist: (Long) -> Unit = {},
    onOpenLastVisitedPage: (String) -> Unit = {},
    onOpenInsights: () -> Unit = {},
    onOpenAllMixes: () -> Unit = {},
    onOpenHomeLayoutEditor: () -> Unit = {},
    onOpenShortcutsSettings: () -> Unit = {},
    onOpenSmartSearch: () -> Unit = {},
    onOpenSmartView: (SmartViewCategory) -> Unit = {},
    onOpenListeningReview: (Boolean, String) -> Unit = { _, _ -> },
    onOpenScanSettings: () -> Unit = {},
    onOpenDeveloperTools: () -> Unit = {},
    onOpenNowPlaying: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenSearch: () -> Unit = {},
    onTrackMore: (TrackEntity) -> Unit,
    onAlbumMore: (AlbumSummary) -> Unit,
    onPlaylistMore: (PlaylistWithCount) -> Unit,
    onCollectionMore: (CollectionSheetTarget) -> Unit,
    onOpenPodcastDetail: (String) -> Unit = {},
    onOpenStream: () -> Unit = {}
) {
    val shelves by viewModel.homeShelves.collectAsStateWithLifecycle()
    val personalizedMixes by viewModel.personalizedMixes.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val playlistCoverMap by viewModel.playlistCoverMap.collectAsStateWithLifecycle()
    val mixCoverMap by viewModel.mixCoverMap.collectAsStateWithLifecycle()
    val stats by viewModel.libraryStats.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()

    val ext = LocalCadenceTheme.current
    val homeContext = LocalContext.current
    val gesturePrefs = LocalGesturePrefs.current
    val textPrefs = LocalDisplayTextPrefs.current
    val ratingMode = LocalRatingSystemMode.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val scope = rememberCoroutineScope()
    val homeListState = rememberLazyListState()

    val continueTracks = shelves.continueTracks
    val recentPlayed = shelves.recentPlayed
    val recentAdded = shelves.recentAdded
    val mostPlayed = shelves.mostPlayed
    val favorites = shelves.favorites
    val forgottenGems = shelves.forgottenGems
    val localDiscoveryMix = shelves.localDiscoveryMix
    val unfinishedAlbums = shelves.unfinishedAlbums
    val totalTrackCount = stats?.totalTracks ?: 0
    val topHomeArtists by viewModel.homeTopArtists.collectAsStateWithLifecycle()
    val homeFollowedPodcasts by viewModel.streamController.subscribedPodcasts.collectAsStateWithLifecycle()
    val homeRecentEpisodes by viewModel.streamController.recentEpisodes.collectAsStateWithLifecycle()
    val homeRadioStations by viewModel.streamController.savedRadioStations.collectAsStateWithLifecycle()
    val homeLikedEpisodes by viewModel.streamController.likedEpisodes.collectAsStateWithLifecycle()
    val homeDownloadedEpisodes by viewModel.streamController.downloadedEpisodes.collectAsStateWithLifecycle()
    val homeDownloadedStreams by viewModel.streamController.downloadedStreams.collectAsStateWithLifecycle()
    val homeDownloadProgress by viewModel.streamController.downloadProgress.collectAsStateWithLifecycle()
    val homePolicyStatus by viewModel.streamController.backgroundPolicyStatus.collectAsStateWithLifecycle()
    val homeClipboard = LocalClipboardManager.current
    val homePodcastTitleByFeed = remember(homeFollowedPodcasts) {
        homeFollowedPodcasts.associate { it.feedUrl to it.title }
    }
    val homeUnplayedByFeed = remember(homeRecentEpisodes) {
        homeRecentEpisodes.filter { !it.isPlayed }.groupingBy { it.feedUrl }.eachCount()
    }
    val homeFavoriteRadios = remember(homeRadioStations) {
        homeRadioStations.filter { it.isFavorite }
    }

    val visibleSections = remember(settings.homeSectionOrder, settings.hiddenHomeSections) {
        settings.homeSectionOrder.filter { it !in settings.hiddenHomeSections }
    }
    val visibleLibraryTabs = remember(settings.libraryTabOrder, settings.hiddenLibraryTabs) {
        settings.libraryTabOrder
            .filter { it !in settings.hiddenLibraryTabs }
            .ifEmpty { listOf(LibraryTabKey.SONGS) }
    }
    var showLibraryTabEditor by remember { mutableStateOf(false) }
    var showHomeCreatePlaylistDialog by remember { mutableStateOf(false) }
    var showHomeSmartPlaylistDialog by remember { mutableStateOf(false) }
    var homeContextPodcast by remember { mutableStateOf<PodcastEntity?>(null) }
    var homePodcastSettingsTarget by remember { mutableStateOf<PodcastEntity?>(null) }

    if (showHomeCreatePlaylistDialog) {
        val queue by viewModel.queueItems.collectAsStateWithLifecycle()
        val queueTracks = remember(queue, allTracks) {
            val byId = allTracks.associateBy { it.id }
            queue.mapNotNull { byId[it.trackId] }
        }
        CreatePlaylistDialog(
            allTracks = allTracks,
            queueTracks = queueTracks,
            existingPlaylistNames = playlists.map { it.name }.toSet(),
            nameInputTestTag = "home_new_playlist_name_input",
            confirmButtonTestTag = "home_confirm_create_playlist_btn",
            onCreate = { name, desc, initialTrackIds ->
                viewModel.createPlaylist(
                    name = name,
                    description = desc,
                    initialTrackIds = initialTrackIds,
                    openTrackPickerAfter = true
                )
                showHomeCreatePlaylistDialog = false
            },
            onDismiss = { showHomeCreatePlaylistDialog = false }
        )
    }

    if (showHomeSmartPlaylistDialog) {
        SmartRuleEditorScreen(
            initial = null,
            viewModel = viewModel,
            onSave = { entity ->
                viewModel.saveSmartPlaylist(entity)
                showHomeSmartPlaylistDialog = false
            },
            onDismiss = { showHomeSmartPlaylistDialog = false }
        )
    }

    val lastPlayedDbTrack by remember(settings.lastPlayedTrackId) {
        if (settings.lastPlayedTrackId > 0L) {
            viewModel.observeTrackById(settings.lastPlayedTrackId)
        } else {
            kotlinx.coroutines.flow.flowOf(null)
        }
    }.collectAsStateWithLifecycle(initialValue = null)

    val lastTrack = remember(playback.currentTrack, lastPlayedDbTrack, continueTracks, recentPlayed) {
        playback.currentTrack
            ?: lastPlayedDbTrack
            ?: continueTracks.firstOrNull()
            ?: recentPlayed.firstOrNull()
    }

    val sortedShortcuts = remember(
        settings.homeShortcuts,
        lastTrack?.id,
        lastTrack?.title,
        settings.lastVisitedPageKey,
        settings.lastVisitedPageLabel,
        topHomeArtists,
        personalizedMixes,
        favorites.size,
        textPrefs.stripUrlsFromTags
    ) {
        val lastTrackLabel = lastTrack?.title?.let {
            TextNormalizer.stripUrlsForDisplay(it, textPrefs.stripUrlsFromTags)
        }?.takeIf { it.isNotBlank() } ?: "Last Track"
        val lastPageLabel = settings.lastVisitedPageLabel.takeIf {
            settings.lastVisitedPageKey.isNotBlank() && it.isNotBlank()
        } ?: "Last Page"

        val dynamic = buildList {
            add(
                HomeShortcutItem(
                    id = HomeShortcutSorter.shortcutId(HomeShortcutKind.LAST_TRACK, "last_track"),
                    kind = HomeShortcutKind.LAST_TRACK,
                    title = lastTrackLabel,
                    targetKey = "last_track",
                    extraMeta = lastTrack?.id?.toString().orEmpty()
                )
            )
            add(
                HomeShortcutItem(
                    id = HomeShortcutSorter.shortcutId(HomeShortcutKind.LAST_PAGE, "last_page"),
                    kind = HomeShortcutKind.LAST_PAGE,
                    title = lastPageLabel,
                    targetKey = "last_page",
                    extraMeta = settings.lastVisitedPageKey
                )
            )
            topHomeArtists.take(3).forEach { art ->
                add(
                    HomeShortcutItem(
                        id = HomeShortcutSorter.shortcutId(HomeShortcutKind.ARTIST, art.artist),
                        kind = HomeShortcutKind.ARTIST,
                        title = art.artist,
                        targetKey = art.artist
                    )
                )
            }
            personalizedMixes.take(2).forEach { mix ->
                add(
                    HomeShortcutItem(
                        id = HomeShortcutSorter.shortcutId(HomeShortcutKind.MIX, mix.id),
                        kind = HomeShortcutKind.MIX,
                        title = mix.title,
                        targetKey = mix.id
                    )
                )
            }
        }
        val merged = HomeShortcutSorter.mergeWithDefaults(settings.homeShortcuts, dynamic).map { item ->
            if (item.kind == HomeShortcutKind.LAST_TRACK || item.kind == HomeShortcutKind.LAST_PAGE) {
                item.copy(isRemoved = false)
            } else {
                item
            }
        }
        HomeShortcutSorter.sortActiveShortcuts(merged).filter {
            !(it.kind == HomeShortcutKind.ACTION && it.targetKey == "shuffle_favorites" && favorites.isEmpty())
        }
    }

    fun executeShortcut(item: HomeShortcutItem) {
        viewModel.recordHomeShortcutUse(item)
        when (item.kind) {
            HomeShortcutKind.LAST_TRACK -> {
                val active = playback.currentTrack
                when {
                    active != null -> onOpenNowPlaying()
                    lastTrack != null -> {
                        viewModel.container.playerConnection.playTracks(listOf(lastTrack), 0)
                        onOpenNowPlaying()
                    }
                    else -> viewModel.showMessage("No track played yet.")
                }
            }
            HomeShortcutKind.LAST_PAGE -> {
                if (settings.lastVisitedPageKey.isNotBlank()) {
                    onOpenLastVisitedPage(settings.lastVisitedPageKey)
                } else {
                    onOpenLibraryTab(LibraryTabKey.SONGS)
                }
            }
            HomeShortcutKind.ACTION -> when (item.targetKey) {
                "shuffle_albums" -> viewModel.shuffleAllByAlbum()
                "lossless" -> viewModel.playLosslessShortcut()
                "unplayed" -> viewModel.playUnplayedShortcut()
                "shuffle_favorites" -> {
                    if (favorites.isNotEmpty()) {
                        viewModel.container.playerConnection.playTracks(favorites.shuffled(), 0, shuffle = true)
                    } else {
                        viewModel.showMessage("No favorites yet.")
                    }
                }
                "smart_lists" -> onOpenLibraryTab(LibraryTabKey.COLLECTIONS)
            }
            HomeShortcutKind.TOOL -> when (item.targetKey) {
                "trimmer" -> onOpenTrimmer()
                "merger" -> onOpenMerger()
                "eq" -> onOpenEqualizer()
                "insights" -> onOpenInsights()
                "tag_fixer" -> onOpenTagFixer()
                "lyric_fetcher" -> onOpenLyricFetcher()
                "dedup" -> onOpenDeduplicator()
                "vocal_remover" -> {
                    if (isVocalRemoverSupportedDevice(homeContext)) {
                        onOpenVocalRemover()
                    } else {
                        viewModel.showMessage("Vocal Remover is disabled on low-end devices.")
                    }
                }
                else -> onOpenToolsHub()
            }
            HomeShortcutKind.ARTIST -> onOpenArtist(item.targetKey)
            HomeShortcutKind.ALBUM -> {
                val matched = viewModel.albums.value.firstOrNull {
                    "${it.album}||${it.albumArtist}" == item.targetKey || it.album.equals(item.targetKey, true)
                }
                if (matched != null) {
                    onOpenAlbum(matched)
                } else {
                    val parts = item.targetKey.split("||")
                    onOpenAlbum(
                        AlbumSummary(
                            album = parts.getOrNull(0)?.ifBlank { item.title } ?: item.title,
                            albumArtist = parts.getOrNull(1) ?: item.extraMeta,
                            albumId = 0L,
                            artworkUri = null,
                            trackCount = 0,
                            totalDurationMs = 0L,
                            year = 0
                        )
                    )
                }
            }
            HomeShortcutKind.PLAYLIST -> item.targetKey.toLongOrNull()?.let(onOpenPlaylist)
            HomeShortcutKind.SMART_PLAYLIST -> item.targetKey.toLongOrNull()?.let(onOpenSmartPlaylist)
            HomeShortcutKind.FOLDER -> {
                val f = viewModel.folders.value.firstOrNull { it.folderPath == item.targetKey }
                    ?: FolderSummary(folderPath = item.targetKey, folderName = item.title, trackCount = 0, totalDurationMs = 0L)
                onOpenFolder(f)
            }
            HomeShortcutKind.GENRE -> onOpenGenre(item.targetKey)
            HomeShortcutKind.YEAR -> item.targetKey.toIntOrNull()?.let(onOpenYear)
            HomeShortcutKind.MIX -> personalizedMixes.firstOrNull { it.id == item.targetKey }?.let(onOpenGeneratedMix)
        }
    }

    if (showLibraryTabEditor) {
        LibraryTabBarEditorDialog(
            tabOrder = settings.libraryTabOrder,
            hiddenTabs = settings.hiddenLibraryTabs,
            onMoveUp = { tab -> viewModel.moveLibraryTab(tab, -1, visibleOnly = false) },
            onMoveDown = { tab -> viewModel.moveLibraryTab(tab, 1, visibleOnly = false) },
            onToggleVisibility = { tab, show -> viewModel.toggleLibraryTabVisibility(tab, show) },
            onResetDefaults = { viewModel.resetDefaultLibraryTabs() },
            onDismiss = { showLibraryTabEditor = false }
        )
    }

    val pullRefreshState = rememberPullRefreshState(
        refreshing = scanState.isScanning,
        onRefresh = {
            if (settings.developerDemoModeEnabled) {
                viewModel.refreshDemoLibraryFromItunes()
            } else if (hasAudioPermission) {
                viewModel.triggerLibraryScan(forceRefresh = false)
            } else {
                onRequestAudioPermission()
            }
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen")
    ) {
        CadenceInlineSearchBar(
            query = "",
            onQueryChange = {},
            placeholder = "Search songs, artists, albums, folders...",
            onFocusOpenSearch = onOpenSearch
        )

        val showHomePlayFab = settings.homePlayFabAction != PlayShuffleFabAction.HIDDEN && allTracks.isNotEmpty()
        val showHomeCreateFab = settings.homeCreateFabAction != HomeCreateFabAction.HIDDEN
        val homeBottomPad = when {
            showHomePlayFab && showHomeCreateFab -> 144.dp
            showHomePlayFab || showHomeCreateFab -> 96.dp
            else -> CadenceSpacing.xl
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pullRefresh(pullRefreshState)
        ) {
            LazyColumn(
                state = homeListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = homeBottomPad)
            ) {
            if (settings.developerDemoModeEnabled) {
                item(key = "home_demo_mode_banner") {
                    Surface(
                        color = ext.primaryContainer.copy(alpha = 0.35f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_demo_mode_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                AppIcons.CloudDownload,
                                contentDescription = null,
                                tint = MaterialTheme.colors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(CadenceSpacing.sm))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Demo Mode Active",
                                    style = MaterialTheme.typography.subtitle2,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Showing random iTunes metadata catalog (no local files).",
                                    style = MaterialTheme.typography.caption,
                                    color = ext.subtleText
                                )
                            }
                            TextButton(
                                onClick = onOpenDeveloperTools,
                                modifier = Modifier.testTag("home_demo_open_dev_tools_btn")
                            ) {
                                SingleLineButtonLabel("DEV TOOLS")
                            }
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }
            }
            if (!hasAudioPermission && !settings.developerDemoModeEnabled) {
                item(key = "home_permission") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colors.surface)
                            .padding(horizontal = hPad, vertical = CadenceSpacing.md)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                AppIcons.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(CadenceSpacing.sm))
                            Text("Offline Music Access", style = MaterialTheme.typography.subtitle1, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Allow local audio access so Cadence can automatically index your device songs, albums, folders, and embedded tags.",
                            style = MaterialTheme.typography.body2,
                            color = ext.subtleText
                        )
                        Spacer(Modifier.height(CadenceSpacing.md))
                        Button(
                            onClick = onRequestAudioPermission,
                            contentPadding = CadenceButtonDefaults.StandardContentPadding,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                .testTag("grant_permission_button")
                        ) {
                            Icon(AppIcons.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            SingleLineButtonLabel("GRANT AUDIO PERMISSION")
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }
            }

            if (scanState.isScanning) {
                item(key = "home_scanning") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colors.surface)
                            .padding(horizontal = hPad, vertical = CadenceSpacing.sm)
                    ) {
                        Text(
                            scanState.statusText.ifBlank { "Scanning library..." },
                            style = MaterialTheme.typography.caption,
                            color = ext.subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(CadenceSpacing.xs))
                        LinearProgressIndicator(
                            color = MaterialTheme.colors.primary,
                            backgroundColor = ext.tonalSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }
            }

            // Clean, comfortable borderless Home Header (non-card style; pull-down handles library refresh)
            item(key = "home_header", contentType = "home_header") {
                val durText = TextNormalizer.formatDuration(stats?.totalDurationMs ?: 0L)
                val sizeText = TextNormalizer.formatFileSize(stats?.totalSizeBytes ?: 0L)
                val albumCount = stats?.totalAlbums ?: 0
                val statsSummary = buildString {
                    append("$totalTrackCount songs")
                    append(" • $albumCount albums")
                    append(" • $durText")
                    if (!isCompact && (stats?.totalSizeBytes ?: 0L) > 0L) {
                        append(" • $sizeText")
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colors.surface)
                        .cadenceDoubleTapHeaderToTop(
                            enabled = gesturePrefs.doubleTapHeaderScrollTop,
                            hapticFeedback = gesturePrefs.hapticFeedback,
                            onDoubleTapToTop = {
                                scope.launch {
                                    if (ext.isLiteSpeed || ext.config.reducedMotion) homeListState.scrollToItem(0)
                                    else homeListState.animateScrollToItem(0)
                                }
                            }
                        )
                        .padding(horizontal = hPad, vertical = CadenceSpacing.lg)
                ) {
                    val isWideHeader = maxWidth >= 660.dp

                    val headerSummary: @Composable (Modifier) -> Unit = { colMod ->
                        Column(
                            modifier = colMod,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = when {
                                    totalTrackCount == 0 -> "Add your music"
                                    playback.isPlaying -> "Now listening"
                                    else -> "Your Library"
                                },
                                style = MaterialTheme.typography.h6.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = statsSummary,
                                style = MaterialTheme.typography.body2.tabular(),
                                color = ext.subtleText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    val headerActions: @Composable (Modifier) -> Unit = { rowMod ->
                        Row(
                            modifier = rowMod,
                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { viewModel.shufflePlayAll() },
                                enabled = totalTrackCount > 0,
                                shape = RoundedCornerShape(CadenceRadius.sm),
                                elevation = if (ext.isLiteSpeed) ButtonDefaults.elevation(0.dp, 0.dp) else ButtonDefaults.elevation(0.dp, 2.dp),
                                contentPadding = CadenceButtonDefaults.StandardContentPadding,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                    .testTag("home_shuffle_all")
                            ) {
                                Icon(AppIcons.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                SingleLineButtonLabel("SHUFFLE ALL")
                            }
                            OutlinedButton(
                                onClick = { onOpenLibraryTab(LibraryTabKey.SONGS) },
                                shape = RoundedCornerShape(CadenceRadius.sm),
                                border = BorderStroke(1.dp, ext.subtleBorder),
                                contentPadding = CadenceButtonDefaults.StandardContentPadding,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                    .testTag("home_browse_all_tracks")
                            ) {
                                Icon(AppIcons.LibraryMusic, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                SingleLineButtonLabel("ALL SONGS")
                            }
                        }
                    }

                    if (isWideHeader) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xl)
                        ) {
                            headerSummary(Modifier.weight(1.2f))
                            headerActions(Modifier.weight(1f))
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(CadenceSpacing.md)
                        ) {
                            headerSummary(Modifier.fillMaxWidth())
                            headerActions(Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            // Shared Library Top Tab Strip + Chrome-Bookmarks-Style Smart Shortcuts Bar
            item(key = "home_library_shortcuts") {
                Divider(color = ext.dividerColor)
                CadenceTopTabStrip(
                    tabs = visibleLibraryTabs,
                    selectedTab = null,
                    showSelectionIndicator = false,
                    tagPrefix = "home_shortcut_",
                    onSelectTab = onOpenLibraryTab,
                    onMoveLeft = { tab -> viewModel.moveLibraryTab(tab, -1, visibleOnly = true) },
                    onMoveRight = { tab -> viewModel.moveLibraryTab(tab, 1, visibleOnly = true) },
                    onHideTab = { tab -> viewModel.toggleLibraryTabVisibility(tab, false) },
                    onOpenTabEditor = { showLibraryTabEditor = true },
                    onResetTabs = { viewModel.resetDefaultLibraryTabs() }
                )
                CadenceSectionHeader(
                    title = "Shortcuts",
                    hPad = hPad,
                    actionText = "Manage",
                    onAction = onOpenShortcutsSettings
                )
                if (sortedShortcuts.isNotEmpty()) {
                    val hasRemoved = remember(settings.homeShortcuts) {
                        HomeShortcutSorter.hasRemovedDefaults(settings.homeShortcuts)
                    }
                    val needShortcutArtists = remember(sortedShortcuts) {
                        sortedShortcuts.any { it.kind == HomeShortcutKind.ARTIST }
                    }
                    val needShortcutAlbums = remember(sortedShortcuts) {
                        sortedShortcuts.any { it.kind == HomeShortcutKind.ALBUM }
                    }
                    val shortcutArtists by remember(needShortcutArtists) {
                        if (needShortcutArtists) viewModel.artists
                        else kotlinx.coroutines.flow.MutableStateFlow(emptyList())
                    }.collectAsStateWithLifecycle()
                    val shortcutAlbums by remember(needShortcutAlbums) {
                        if (needShortcutAlbums) viewModel.albums
                        else kotlinx.coroutines.flow.MutableStateFlow(emptyList())
                    }.collectAsStateWithLifecycle()
                    val artistByLower = remember(shortcutArtists) {
                        shortcutArtists.associateBy { it.artist.lowercase() }
                    }
                    val albumByKey = remember(shortcutAlbums) {
                        shortcutAlbums.associateBy { "${it.album}||${it.albumArtist}" }
                    }
                    val albumByLower = remember(shortcutAlbums) {
                        shortcutAlbums.associateBy { it.album.lowercase() }
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                        contentPadding = PaddingValues(horizontal = hPad, vertical = CadenceSpacing.xs),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_tab_bottom_shortcuts")
                    ) {
                        items(sortedShortcuts, key = { it.id }, contentType = { "home_shortcut" }) { shortcut ->
                            val artistEntry = if (shortcut.kind == HomeShortcutKind.ARTIST) {
                                artistByLower[shortcut.targetKey.lowercase()]
                            } else null
                            val albumEntry = if (shortcut.kind == HomeShortcutKind.ALBUM) {
                                albumByKey[shortcut.targetKey] ?: albumByLower[shortcut.targetKey.lowercase()]
                            } else null
                            ChromeBookmarkShortcutChip(
                                item = shortcut,
                                lastTrack = lastTrack,
                                artistSummary = artistEntry,
                                albumSummary = albumEntry,
                                playlistCoverMap = playlistCoverMap,
                                mixCoverMap = mixCoverMap,
                                canRemove = shortcut.kind != HomeShortcutKind.LAST_TRACK &&
                                    shortcut.kind != HomeShortcutKind.LAST_PAGE,
                                hasRemovedDefaults = hasRemoved,
                                onClick = { executeShortcut(shortcut) },
                                onTogglePin = { viewModel.togglePinHomeShortcut(shortcut) },
                                onRemove = { viewModel.removeHomeShortcut(shortcut) },
                                onRestoreDefaults = { viewModel.restoreDefaultHomeShortcuts() }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(CadenceSpacing.sm))
            }

            if (!settings.hasDismissedHomeTagTip && totalTrackCount > 0) {
                item(key = "home_tag_tip_box", contentType = "tip_banner") {
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Surface(
                        color = MaterialTheme.colors.surface,
                        elevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_tag_tip_box")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ext.primaryContainer.copy(alpha = 0.24f))
                                .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AppIcons.AutoFixHigh,
                                    contentDescription = null,
                                    tint = MaterialTheme.colors.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(CadenceSpacing.sm))
                                Text(
                                    text = "Clean Up & Fix Track Tags in 1 Click",
                                    style = MaterialTheme.typography.subtitle2,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colors.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text(
                                text = "Missing artists, messy filenames, or promotional links? Open Tag Fixer to clean and enrich your songs automatically.",
                                style = MaterialTheme.typography.body2,
                                color = ext.subtleText
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        viewModel.dismissHomeTagTip()
                                        onOpenTagFixer()
                                    },
                                    shape = RoundedCornerShape(CadenceRadius.sm),
                                    elevation = ButtonDefaults.elevation(0.dp, 0.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("home_tag_tip_cta")
                                ) {
                                    SingleLineButtonLabel("OPEN TAG FIXER")
                                }
                                TextButton(
                                    onClick = { viewModel.dismissHomeTagTip() },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("home_tag_tip_dismiss")
                                ) {
                                    SingleLineButtonLabel("DISMISS", color = ext.subtleText)
                                }
                            }
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }
            }

            if (totalTrackCount == 0 && !scanState.isScanning) {
                item(key = "home_empty", contentType = "empty") {
                    EmptyStateView(
                        title = "No Tracks Indexed Yet",
                        subtitle = "Open Library & Scanner settings to choose folders or scan all music on your device.",
                        actionLabel = "Scan Device Music",
                        onAction = onOpenScanSettings,
                        icon = AppIcons.LibraryMusic
                    )
                }
            } else {
                val layoutMode = settings.homeLayoutMode

                // Full-Width Frameless Spotlight Row (dot removed, 8dp cover radius, clean UI tags)
                val spotlightTrack = playback.currentTrack ?: continueTracks.firstOrNull() ?: recentPlayed.firstOrNull()
                if (spotlightTrack != null) {
                    val isCurrentPlayingTrack = playback.currentTrack?.id == spotlightTrack.id
                    item(key = "home_spotlight") {
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colors.surface)
                                .clickable {
                                    if (isCurrentPlayingTrack) {
                                        onOpenNowPlaying()
                                    } else {
                                        viewModel.container.playerConnection.playTracks(listOf(spotlightTrack), 0)
                                    }
                                }
                                .padding(start = hPad, end = CadenceSpacing.xs, top = 12.dp, bottom = 12.dp)
                                .testTag("home_spotlight_card"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrackArtwork(
                                artworkUri = spotlightTrack.artworkUri,
                                contentUri = spotlightTrack.contentUri,
                                contentDescription = cleanUiTag(spotlightTrack.title),
                                cornerRadius = 8.dp,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                val statusText = when {
                                    isCurrentPlayingTrack && playback.isPlaying -> "Now Playing"
                                    isCurrentPlayingTrack -> "Paused"
                                    else -> "Continue Listening"
                                }
                                Text(
                                    text = "$statusText • ${spotlightTrack.format}",
                                    style = MaterialTheme.typography.overline,
                                    color = MaterialTheme.colors.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = cleanUiTag(spotlightTrack.title),
                                    style = MaterialTheme.typography.subtitle1,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                InlineArtistAlbumMeta(
                                    artist = cleanUiTag(spotlightTrack.artist),
                                    album = cleanUiTag(spotlightTrack.album),
                                    albumArtist = cleanUiTag(spotlightTrack.albumArtist.ifBlank { spotlightTrack.artist }),
                                    clickableLinks = false
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colors.primary,
                                elevation = 0.dp,
                                modifier = Modifier.size(48.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        if (isCurrentPlayingTrack) {
                                            viewModel.container.playerConnection.togglePlayPause()
                                        } else {
                                            viewModel.container.playerConnection.playTracks(listOf(spotlightTrack), 0)
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Icon(
                                        imageVector = if (isCurrentPlayingTrack && playback.isPlaying) AppIcons.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Play or Pause",
                                        tint = MaterialTheme.colors.onPrimary
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onTrackMore(spotlightTrack) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Track actions", tint = ext.subtleText, modifier = Modifier.size(18.dp))
                            }
                        }
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    }
                }

                // Quick Action Tiles: Full List in EDITORIAL, 2-Column Grid in DASHBOARD, omitted in SHOWCASE/MINIMAL
                val scoredTitle = if (ratingMode == RatingSystemMode.STARS) "Top Rated" else "Favorites"
                val scoredIcon = if (ratingMode == RatingSystemMode.STARS) Icons.Default.Star else Icons.Default.Favorite
                if (layoutMode == HomeLayoutMode.EDITORIAL) {
                    item(key = "home_quick_grid") {
                        val queue by viewModel.queueItems.collectAsStateWithLifecycle()
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HomeQuickTile(
                                title = if (queue.isNotEmpty()) "Active Queue" else "Resume",
                                subtitle = if (queue.isNotEmpty()) "${queue.size} queued" else "${continueTracks.size} paused",
                                icon = AppIcons.QueueMusic,
                                enabled = queue.isNotEmpty() || continueTracks.isNotEmpty() || recentPlayed.isNotEmpty(),
                                onClick = {
                                    when {
                                        queue.isNotEmpty() -> onOpenQueue()
                                        continueTracks.isNotEmpty() -> viewModel.container.playerConnection.playTracks(continueTracks, 0)
                                        recentPlayed.isNotEmpty() -> viewModel.container.playerConnection.playTracks(recentPlayed, 0)
                                    }
                                },
                                hPad = hPad
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = hPad))
                            HomeQuickTile(
                                title = scoredTitle,
                                subtitle = "${favorites.size} tracks",
                                icon = scoredIcon,
                                enabled = true,
                                onClick = { onOpenSmartView(SmartViewCategory.FAVORITES) },
                                onLongClick = {
                                    if (favorites.isNotEmpty()) {
                                        viewModel.container.playerConnection.playTracks(favorites, 0)
                                    } else {
                                        viewModel.showMessage("No $scoredTitle tracks yet.")
                                    }
                                },
                                hPad = hPad
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = hPad))
                            HomeQuickTile(
                                title = "Recently Added",
                                subtitle = "${recentAdded.size} tracks",
                                icon = AppIcons.LibraryAddCheck,
                                enabled = true,
                                onClick = { onOpenSmartView(SmartViewCategory.RECENTLY_ADDED) },
                                onLongClick = {
                                    if (recentAdded.isNotEmpty()) {
                                        viewModel.container.playerConnection.playTracks(recentAdded, 0)
                                    } else {
                                        viewModel.showMessage("No recently added tracks yet.")
                                    }
                                },
                                hPad = hPad
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = hPad))
                            HomeQuickTile(
                                title = "Most Played",
                                subtitle = "${mostPlayed.size} tracks",
                                icon = AppIcons.TrendingUp,
                                enabled = true,
                                onClick = { onOpenSmartView(SmartViewCategory.MOST_PLAYED) },
                                onLongClick = {
                                    if (mostPlayed.isNotEmpty()) {
                                        viewModel.container.playerConnection.playTracks(mostPlayed, 0)
                                    } else {
                                        viewModel.showMessage("No most played tracks yet.")
                                    }
                                },
                                hPad = hPad
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        }
                        Spacer(Modifier.height(CadenceSpacing.sm))
                    }
                } else if (layoutMode == HomeLayoutMode.DASHBOARD) {
                    item(key = "home_dashboard_grid") {
                        val queue by viewModel.queueItems.collectAsStateWithLifecycle()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HomeDashboardCard(
                                    title = if (queue.isNotEmpty()) "Active Queue" else "Resume",
                                    subtitle = if (queue.isNotEmpty()) "${queue.size} queued" else "${continueTracks.size} paused",
                                    icon = AppIcons.QueueMusic,
                                    enabled = queue.isNotEmpty() || continueTracks.isNotEmpty() || recentPlayed.isNotEmpty(),
                                    onClick = {
                                        when {
                                            queue.isNotEmpty() -> onOpenQueue()
                                            continueTracks.isNotEmpty() -> viewModel.container.playerConnection.playTracks(continueTracks, 0)
                                            recentPlayed.isNotEmpty() -> viewModel.container.playerConnection.playTracks(recentPlayed, 0)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                HomeDashboardCard(
                                    title = scoredTitle,
                                    subtitle = "${favorites.size} tracks",
                                    icon = scoredIcon,
                                    enabled = true,
                                    onClick = { onOpenSmartView(SmartViewCategory.FAVORITES) },
                                    onLongClick = {
                                        if (favorites.isNotEmpty()) {
                                            viewModel.container.playerConnection.playTracks(favorites, 0)
                                        } else {
                                            viewModel.showMessage("No $scoredTitle tracks yet.")
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HomeDashboardCard(
                                    title = "Recently Added",
                                    subtitle = "${recentAdded.size} tracks",
                                    icon = AppIcons.LibraryAddCheck,
                                    enabled = true,
                                    onClick = { onOpenSmartView(SmartViewCategory.RECENTLY_ADDED) },
                                    onLongClick = {
                                        if (recentAdded.isNotEmpty()) {
                                            viewModel.container.playerConnection.playTracks(recentAdded, 0)
                                        } else {
                                            viewModel.showMessage("No recently added tracks yet.")
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                HomeDashboardCard(
                                    title = "Most Played",
                                    subtitle = "${mostPlayed.size} tracks",
                                    icon = AppIcons.TrendingUp,
                                    enabled = true,
                                    onClick = { onOpenSmartView(SmartViewCategory.MOST_PLAYED) },
                                    onLongClick = {
                                        if (mostPlayed.isNotEmpty()) {
                                            viewModel.container.playerConnection.playTracks(mostPlayed, 0)
                                        } else {
                                            viewModel.showMessage("No most played tracks yet.")
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // In DASHBOARD, surface Library Health & Insights card near top
                if (layoutMode == HomeLayoutMode.DASHBOARD) {
                    stats?.let { st ->
                        item(key = "home_dashboard_insights") {
                            HomeInsightsFooterBand(st = st, hPad = hPad, onOpenInsights = onOpenInsights)
                            Spacer(Modifier.height(CadenceSpacing.sm))
                        }
                    }
                }

                // User Playlists shelf placed above Made For You (always visible with Create Playlist entry)
                if (HomeSectionKey.RECENT_PLAYLISTS in visibleSections && layoutMode != HomeLayoutMode.MINIMAL) {
                    item(key = "sec_recent_playlists") {
                        Column(modifier = Modifier.fillMaxWidth().padding(bottom = CadenceSpacing.md)) {
                            CadenceSectionHeader(
                                title = HomeSectionKey.RECENT_PLAYLISTS.label,
                                hPad = hPad,
                                actionText = "All Playlists",
                                onAction = { onOpenLibraryTab(LibraryTabKey.PLAYLISTS) }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = hPad),
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                            ) {
                                item(key = "home_pl_new") {
                                    NewPlaylistQuickTile(onClick = { showHomeCreatePlaylistDialog = true })
                                }
                                items(playlists, key = { "home_pl_${it.id}" }, contentType = { "home_playlist" }) { pl ->
                                    PlaylistQuickTile(
                                        pl = pl,
                                        coverItems = playlistCoverMap[pl.id].orEmpty(),
                                        onClick = { onOpenPlaylist(pl.id) },
                                        onMoreClick = { onPlaylistMore(pl) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Personalized Auto-Generated Smart Mixes (4-cover collage + Add Playlist button)
                if (settings.homeShowGeneratedMixes && personalizedMixes.isNotEmpty() && layoutMode != HomeLayoutMode.MINIMAL) {
                    item(key = "home_made_for_you") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = CadenceSpacing.md)
                                .testTag("home_made_for_you")
                        ) {
                            CadenceSectionHeader(
                                title = "Made For You",
                                hPad = hPad,
                                actionText = "All Mixes",
                                onAction = onOpenAllMixes
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = hPad),
                                horizontalArrangement = Arrangement.spacedBy(if (isCompact) CadenceSpacing.sm else CadenceSpacing.md)
                            ) {
                                items(personalizedMixes, key = { "mix_${it.id}" }, contentType = { "home_mix" }) { mix ->
                                    GeneratedMixShelfCard(
                                        mix = mix,
                                        coverItems = mixCoverMap[mix.id].orEmpty(),
                                        onOpenMix = { onOpenGeneratedMix(mix) },
                                        onPlayMix = { viewModel.playGeneratedMix(mix) },
                                        onPlayNextMix = { viewModel.playNextGeneratedMix(mix) },
                                        onQueueMix = { viewModel.queueGeneratedMix(mix) },
                                        onSaveMix = { viewModel.saveGeneratedMixAsPlaylist(mix) }
                                    )
                                }
                            }
                        }
                    }
                }

                val baseSections = visibleSections.filter { it != HomeSectionKey.RECENT_PLAYLISTS }
                val sectionsToRender = when (layoutMode) {
                    HomeLayoutMode.SHOWCASE -> {
                        val artworkFirst = listOf(
                            HomeSectionKey.TOP_ARTISTS,
                            HomeSectionKey.UNFINISHED_ALBUMS
                        )
                        (artworkFirst.filter { it in baseSections } +
                            baseSections.filter { it !in artworkFirst }).distinct()
                    }
                    HomeLayoutMode.MINIMAL -> baseSections.filter {
                        it == HomeSectionKey.CONTINUE_LISTENING ||
                            it == HomeSectionKey.RECENTLY_PLAYED ||
                            it == HomeSectionKey.FAVORITES
                    }
                    HomeLayoutMode.CURATED_STACK -> {
                        val curatedFirst = listOf(
                            HomeSectionKey.TOP_ARTISTS,
                            HomeSectionKey.FAVORITES,
                            HomeSectionKey.SUGGESTED_MIX
                        )
                        (curatedFirst.filter { it in baseSections } +
                            baseSections.filter { it !in curatedFirst }).distinct()
                    }
                    HomeLayoutMode.COMPACT_FEED -> baseSections
                    else -> baseSections
                }

                sectionsToRender.forEach { section ->
                    val displayLabel = if (section == HomeSectionKey.FAVORITES && ratingMode == RatingSystemMode.STARS) {
                        "Top Rated"
                    } else {
                        section.label
                    }
                    when (section) {
                        HomeSectionKey.CONTINUE_LISTENING -> if (continueTracks.isNotEmpty()) {
                            item(key = "sec_continue") {
                                HorizontalTrackShelf(
                                    title = displayLabel,
                                    tracks = continueTracks,
                                    currentTrackId = playback.currentTrack?.id,
                                    onTrackClick = { idx -> viewModel.container.playerConnection.playTracks(continueTracks, idx) },
                                    onArtistClick = onOpenArtist,
                                    onTrackMore = onTrackMore
                                )
                            }
                        }
                        HomeSectionKey.TOP_ARTISTS -> if (topHomeArtists.isNotEmpty()) {
                            item(key = "sec_top_artists") {
                                TopArtistsHomeShelf(
                                    title = displayLabel,
                                    artists = topHomeArtists,
                                    hPad = hPad,
                                    isCompact = isCompact,
                                    onOpenArtist = onOpenArtist,
                                    onAllArtists = { onOpenLibraryTab(LibraryTabKey.ARTISTS) },
                                    onArtistMore = { art -> onCollectionMore(CollectionSheetTarget.Artist(art)) }
                                )
                            }
                        }
                        HomeSectionKey.RECENTLY_PLAYED -> if (recentPlayed.isNotEmpty()) {
                            item(key = "sec_recent_played") {
                                if (layoutMode == HomeLayoutMode.COMPACT_FEED) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(bottom = CadenceSpacing.md)) {
                                        CadenceSectionHeader(title = displayLabel, hPad = hPad, actionText = "Play all", onAction = { viewModel.container.playerConnection.playTracks(recentPlayed, 0) })
                                        val feedSlice = recentPlayed.take(4)
                                        feedSlice.forEachIndexed { idx, track ->
                                            TrackListItem(
                                                track = track,
                                                isPlayingCurrent = playback.currentTrack?.id == track.id,
                                                onClick = { viewModel.container.playerConnection.playTracks(recentPlayed, idx) },
                                                onLongClick = { onTrackMore(track) },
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
                                                showDivider = idx < feedSlice.lastIndex
                                            )
                                        }
                                    }
                                } else {
                                    HorizontalTrackShelf(
                                        title = displayLabel,
                                        tracks = recentPlayed,
                                        currentTrackId = playback.currentTrack?.id,
                                        onTrackClick = { idx -> viewModel.container.playerConnection.playTracks(recentPlayed, idx) },
                                        onArtistClick = onOpenArtist,
                                        onTrackMore = onTrackMore
                                    )
                                }
                            }
                        }
                        HomeSectionKey.RECENTLY_ADDED -> if (recentAdded.isNotEmpty()) {
                            item(key = "sec_recent_added") {
                                if (layoutMode == HomeLayoutMode.COMPACT_FEED) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(bottom = CadenceSpacing.md)) {
                                        CadenceSectionHeader(title = displayLabel, hPad = hPad, actionText = "Play all", onAction = { viewModel.container.playerConnection.playTracks(recentAdded, 0) })
                                        val feedSlice = recentAdded.take(4)
                                        feedSlice.forEachIndexed { idx, track ->
                                            TrackListItem(
                                                track = track,
                                                isPlayingCurrent = playback.currentTrack?.id == track.id,
                                                onClick = { viewModel.container.playerConnection.playTracks(recentAdded, idx) },
                                                onLongClick = { onTrackMore(track) },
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
                                                showDivider = idx < feedSlice.lastIndex
                                            )
                                        }
                                    }
                                } else {
                                    HorizontalTrackShelf(
                                        title = displayLabel,
                                        tracks = recentAdded,
                                        currentTrackId = playback.currentTrack?.id,
                                        onTrackClick = { idx -> viewModel.container.playerConnection.playTracks(recentAdded, idx) },
                                        onArtistClick = onOpenArtist,
                                        onTrackMore = onTrackMore
                                    )
                                }
                            }
                        }
                        HomeSectionKey.MOST_PLAYED -> if (mostPlayed.isNotEmpty()) {
                            item(key = "sec_most_played") {
                                HorizontalTrackShelf(
                                    title = displayLabel,
                                    tracks = mostPlayed,
                                    currentTrackId = playback.currentTrack?.id,
                                    onTrackClick = { idx -> viewModel.container.playerConnection.playTracks(mostPlayed, idx) },
                                    onArtistClick = onOpenArtist,
                                    onTrackMore = onTrackMore
                                )
                            }
                        }
                        HomeSectionKey.FAVORITES -> if (favorites.isNotEmpty()) {
                            item(key = "sec_favorites") {
                                HorizontalTrackShelf(
                                    title = displayLabel,
                                    tracks = favorites,
                                    currentTrackId = playback.currentTrack?.id,
                                    onTrackClick = { idx -> viewModel.container.playerConnection.playTracks(favorites, idx) },
                                    onArtistClick = onOpenArtist,
                                    onTrackMore = onTrackMore
                                )
                            }
                        }
                        HomeSectionKey.SUGGESTED_MIX -> if (localDiscoveryMix.isNotEmpty()) {
                            val mixPreview = localDiscoveryMix.take(5)
                            item(key = "sec_discovery_mix") {
                                Column(modifier = Modifier.fillMaxWidth().padding(bottom = CadenceSpacing.md)) {
                                    CadenceSectionHeader(
                                        title = displayLabel,
                                        hPad = hPad,
                                        actionText = "Play Mix",
                                        onAction = { viewModel.container.playerConnection.playTracks(localDiscoveryMix, 0) }
                                    )
                                    mixPreview.forEachIndexed { idx, track ->
                                        TrackListItem(
                                            track = track,
                                            isPlayingCurrent = playback.currentTrack?.id == track.id,
                                            onClick = { viewModel.container.playerConnection.playTracks(localDiscoveryMix, idx) },
                                            onLongClick = { onTrackMore(track) },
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
                                            showDivider = idx < mixPreview.lastIndex
                                        )
                                    }
                                }
                            }
                        }
                        HomeSectionKey.UNFINISHED_ALBUMS -> if (unfinishedAlbums.isNotEmpty()) {
                            item(key = "sec_unfinished_albums") {
                                Column(modifier = Modifier.fillMaxWidth().padding(bottom = CadenceSpacing.md)) {
                                    CadenceSectionHeader(title = displayLabel, hPad = hPad)
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = hPad),
                                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                    ) {
                                        items(unfinishedAlbums, key = { "${it.album}_${it.albumArtist}" }, contentType = { "home_album" }) { album ->
                                            val cardWidth = if (isCompact) 124.dp else 140.dp
                                            CadenceAlbumCard(
                                                album = album,
                                                showYearInSubtitle = false,
                                                onClick = { onOpenAlbum(album) },
                                                onLongClick = { onAlbumMore(album) },
                                                onMoreClick = { onAlbumMore(album) },
                                                modifier = Modifier.width(cardWidth)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        HomeSectionKey.FORGOTTEN_GEMS -> if (forgottenGems.isNotEmpty()) {
                            item(key = "sec_forgotten_gems") {
                                HorizontalTrackShelf(
                                    title = displayLabel,
                                    tracks = forgottenGems,
                                    currentTrackId = playback.currentTrack?.id,
                                    onTrackClick = { idx -> viewModel.container.playerConnection.playTracks(forgottenGems, idx) },
                                    onArtistClick = onOpenArtist,
                                    onTrackMore = onTrackMore
                                )
                            }
                        }
                        HomeSectionKey.RECENT_PLAYLISTS -> {
                            item(key = "sec_recent_playlists_fallback") {
                                Column(modifier = Modifier.fillMaxWidth().padding(bottom = CadenceSpacing.md)) {
                                    CadenceSectionHeader(
                                        title = displayLabel,
                                        hPad = hPad,
                                        actionText = "All Playlists",
                                        onAction = { onOpenLibraryTab(LibraryTabKey.PLAYLISTS) }
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = hPad),
                                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                    ) {
                                        item(key = "home_pl_new_fallback") {
                                            NewPlaylistQuickTile(onClick = { showHomeCreatePlaylistDialog = true })
                                        }
                                        items(playlists, key = { "home_pl_fb_${it.id}" }, contentType = { "home_playlist" }) { pl ->
                                            PlaylistQuickTile(
                                                pl = pl,
                                                coverItems = playlistCoverMap[pl.id].orEmpty(),
                                                onClick = { onOpenPlaylist(pl.id) },
                                                onMoreClick = { onPlaylistMore(pl) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (settings.homeShowStreamShelves && layoutMode != HomeLayoutMode.MINIMAL) {
                    if (homeFollowedPodcasts.isNotEmpty()) {
                        item(key = "home_followed_podcasts") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = CadenceSpacing.md)
                                    .testTag("home_followed_podcasts_shelf")
                            ) {
                                CadenceSectionHeader(
                                    title = "Followed Podcasts (${homeFollowedPodcasts.size})",
                                    hPad = hPad,
                                    actionText = "Stream Hub",
                                    onAction = onOpenStream
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = hPad),
                                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                ) {
                                    items(homeFollowedPodcasts, key = { "hf_pod_${it.feedUrl}" }) { pod ->
                                        val unread = homeUnplayedByFeed[pod.feedUrl] ?: 0
                                        val cardWidth = if (isCompact) 128.dp else 142.dp
                                        CadenceCollectionCard(
                                            title = pod.title,
                                            subtitle = pod.author.ifBlank { pod.category.ifBlank { "Podcast" } },
                                            artworkUri = pod.artworkUrl,
                                            placeholderKind = ArtworkKind.ALBUM,
                                            badgeText = if (unread > 0) "$unread new" else "Following",
                                            isHighlighted = pod.isSubscribed,
                                            onClick = { onOpenPodcastDetail(pod.feedUrl) },
                                            onLongClick = { homeContextPodcast = pod },
                                            onMoreClick = { homeContextPodcast = pod },
                                            modifier = Modifier.width(cardWidth)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (homeFavoriteRadios.isNotEmpty()) {
                        item(key = "home_favorite_radios") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = CadenceSpacing.md)
                                    .testTag("home_favorite_radios_shelf")
                            ) {
                                CadenceSectionHeader(
                                    title = "Favorite Radio Stations (${homeFavoriteRadios.size})",
                                    hPad = hPad,
                                    actionText = "Radio",
                                    onAction = onOpenStream
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = hPad),
                                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                ) {
                                    items(homeFavoriteRadios, key = { "hf_rad_${it.stationKey}" }) { station ->
                                        val tid = StreamRepository.transientTrackIdForKey(station.stationKey)
                                        val cardWidth = if (isCompact) 128.dp else 142.dp
                                        RadioStationRow(
                                            station = station,
                                            isPlayingCurrent = playback.currentTrack?.id == tid,
                                            isFavorite = station.isFavorite,
                                            onPlay = { viewModel.streamController.playRadioStation(station) },
                                            onToggleFavorite = { viewModel.streamController.toggleRadioFavorite(station) },
                                            cardMode = true,
                                            onMoreClick = { onTrackMore(StreamRepository.radioToTransientTrack(station)) },
                                            modifier = Modifier.width(cardWidth)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (homeLikedEpisodes.isNotEmpty()) {
                        item(key = "home_liked_episodes") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = CadenceSpacing.md)
                                    .testTag("home_liked_episodes_shelf")
                            ) {
                                CadenceSectionHeader(
                                    title = "Liked Podcast Episodes (${homeLikedEpisodes.size})",
                                    hPad = hPad,
                                    actionText = "Stream Hub",
                                    onAction = onOpenStream
                                )
                                homeLikedEpisodes.take(6).forEach { ep ->
                                    val showTitle = homePodcastTitleByFeed[ep.feedUrl].orEmpty()
                                    val tid = StreamRepository.transientTrackIdForKey(ep.episodeKey)
                                    PodcastEpisodeRow(
                                        episode = ep,
                                        podcastTitle = showTitle,
                                        isPlayingCurrent = playback.currentTrack?.id == tid,
                                        downloadProgress = homeDownloadProgress[ep.episodeKey],
                                        onPlay = { viewModel.streamController.playEpisode(ep, null, homeLikedEpisodes) },
                                        onQueueNext = { viewModel.streamController.queueEpisodeNext(ep) },
                                        onDownload = { viewModel.streamController.downloadEpisode(ep, showTitle) },
                                        onCancelDownload = { viewModel.streamController.cancelDownload(ep.episodeKey) },
                                        onDeleteDownload = { viewModel.streamController.deleteEpisodeDownload(ep) },
                                        onTogglePlayed = { viewModel.streamController.toggleEpisodePlayed(ep) },
                                        onToggleFavorite = { viewModel.streamController.toggleEpisodeLiked(ep) },
                                        onShowNotes = { onOpenPodcastDetail(ep.feedUrl) },
                                        onMoreClick = {
                                            onTrackMore(StreamRepository.episodeToTransientTrack(ep, podcastTitleFallback = showTitle))
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (homeDownloadedEpisodes.isNotEmpty() || homeDownloadedStreams.isNotEmpty()) {
                        item(key = "home_offline_streams") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = CadenceSpacing.md)
                                    .testTag("home_offline_streams_shelf")
                            ) {
                                CadenceSectionHeader(
                                    title = "Offline Podcasts & Streams (${homeDownloadedEpisodes.size + homeDownloadedStreams.size})",
                                    hPad = hPad,
                                    actionText = "Offline",
                                    onAction = onOpenStream
                                )
                                homeDownloadedEpisodes.take(5).forEach { ep ->
                                    val showTitle = homePodcastTitleByFeed[ep.feedUrl].orEmpty()
                                    val tid = StreamRepository.transientTrackIdForKey(ep.episodeKey)
                                    PodcastEpisodeRow(
                                        episode = ep,
                                        podcastTitle = showTitle,
                                        isPlayingCurrent = playback.currentTrack?.id == tid,
                                        downloadProgress = homeDownloadProgress[ep.episodeKey],
                                        onPlay = { viewModel.streamController.playEpisode(ep, null, homeDownloadedEpisodes) },
                                        onQueueNext = { viewModel.streamController.queueEpisodeNext(ep) },
                                        onDownload = { viewModel.streamController.downloadEpisode(ep, showTitle) },
                                        onCancelDownload = { viewModel.streamController.cancelDownload(ep.episodeKey) },
                                        onDeleteDownload = { viewModel.streamController.deleteEpisodeDownload(ep) },
                                        onTogglePlayed = { viewModel.streamController.toggleEpisodePlayed(ep) },
                                        onToggleFavorite = { viewModel.streamController.toggleEpisodeLiked(ep) },
                                        onShowNotes = { onOpenPodcastDetail(ep.feedUrl) },
                                        onMoreClick = {
                                            onTrackMore(StreamRepository.episodeToTransientTrack(ep, podcastTitleFallback = showTitle))
                                        }
                                    )
                                }
                                homeDownloadedStreams.take(4).forEach { item ->
                                    val tid = StreamRepository.transientTrackIdForKey(item.streamUrl)
                                    StreamHistoryRow(
                                        item = item,
                                        isPlayingCurrent = playback.currentTrack?.id == tid,
                                        downloadProgress = homeDownloadProgress[item.streamUrl],
                                        onPlay = { viewModel.streamController.playStreamHistoryItem(item) },
                                        onDownload = { viewModel.streamController.downloadStreamUrl(item.streamUrl, item.title) },
                                        onCancelDownload = { viewModel.streamController.cancelDownload(item.streamUrl) },
                                        onDeleteDownload = { viewModel.streamController.deleteStreamDownload(item) },
                                        onTogglePin = { viewModel.streamController.toggleStreamPinned(item) },
                                        onDelete = { viewModel.streamController.deleteStreamHistoryItem(item) },
                                        onMoreClick = {
                                            onTrackMore(StreamRepository.streamHistoryToTransientTrack(item))
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Full-Width Library Insights Row (Clickable -> InsightsScreen)
                if (layoutMode != HomeLayoutMode.DASHBOARD) {
                    stats?.let { st ->
                        item(key = "home_insights_footer") {
                            HomeInsightsFooterBand(st = st, hPad = hPad, onOpenInsights = onOpenInsights)
                        }
                    }
                }
            }
        }
            PullRefreshIndicator(
                refreshing = scanState.isScanning,
                state = pullRefreshState,
                backgroundColor = ext.elevatedSurface,
                contentColor = MaterialTheme.colors.primary,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .testTag("home_pull_refresh_indicator")
            )
            if (showHomePlayFab || showHomeCreateFab) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                ) {
                    if (showHomePlayFab) {
                        PlayShuffleEditableFab(
                            page = PlayShuffleFabPage.HOME,
                            action = settings.homePlayFabAction,
                            size = if (showHomeCreateFab) 48.dp else 56.dp,
                            useSecondaryStyle = showHomeCreateFab,
                            onExecuteAction = { act ->
                                viewModel.executePlayShuffleFabAction(
                                    action = act,
                                    tracks = allTracks,
                                    emptyMessage = "Scan your library first to play tracks."
                                )
                            },
                            onChangeDefaultAction = { act ->
                                viewModel.updatePlayShuffleFabAction(PlayShuffleFabPage.HOME, act)
                            }
                        )
                    }
                    if (showHomeCreateFab) {
                        HomeCreateEditableFab(
                            action = settings.homeCreateFabAction,
                            onCreatePlaylist = { showHomeCreatePlaylistDialog = true },
                            onCreateSmartPlaylist = { showHomeSmartPlaylistDialog = true },
                            onChangeDefaultAction = { act ->
                                viewModel.updateHomeCreateFabAction(act)
                            }
                        )
                    }
                }
            }
        }
    }

    homeContextPodcast?.let { pod ->
        val unread = homeUnplayedByFeed[pod.feedUrl] ?: 0
        PodcastShowContextMenuDialog(
            title = pod.title,
            subtitle = pod.author.ifBlank { pod.category.ifBlank { "Podcast" } },
            artworkUrl = pod.artworkUrl,
            feedUrl = pod.feedUrl,
            isSubscribed = pod.isSubscribed,
            unreadCount = unread,
            onOpenShow = { onOpenPodcastDetail(pod.feedUrl) },
            onPlayLatest = { viewModel.streamController.playShowLatest(pod.feedUrl, shuffle = false, fallbackArtworkUrl = pod.artworkUrl) },
            onShuffleUnplayed = { viewModel.streamController.playShowLatest(pod.feedUrl, shuffle = true, fallbackArtworkUrl = pod.artworkUrl) },
            onToggleSubscribe = { viewModel.streamController.togglePodcastSubscription(pod.feedUrl, pod.isSubscribed, pod.title) },
            onSyncFeed = { viewModel.streamController.refreshPodcast(pod.feedUrl) },
            onOpenShowSettings = { homePodcastSettingsTarget = pod },
            onDownloadUnplayed = { viewModel.streamController.downloadUnplayedEpisodes(pod.feedUrl, limit = 3) },
            onQueueUnplayedSchedule = { viewModel.streamController.queueUnplayedForAutoDownload(pod.feedUrl) },
            onMarkAllPlayed = { viewModel.streamController.setAllEpisodesPlayed(pod.feedUrl, played = true) },
            onMarkAllUnplayed = { viewModel.streamController.setAllEpisodesPlayed(pod.feedUrl, played = false) },
            onCopyFeedUrl = {
                homeClipboard.setText(AnnotatedString(pod.feedUrl))
                viewModel.showMessage("Copied RSS feed URL.")
            },
            onDeleteShowDownloads = { viewModel.streamController.deleteDownloadsForPodcast(pod.feedUrl, pod.title) },
            onRemovePodcast = { viewModel.streamController.removePodcastAndDownloads(pod.feedUrl, pod.title) },
            onDismiss = { homeContextPodcast = null }
        )
    }

    homePodcastSettingsTarget?.let { pod ->
        val eps = homeRecentEpisodes.filter { it.feedUrl == pod.feedUrl }
        val dlCount = eps.count { it.downloadStatus == com.example.data.db.StreamDownloadStatus.DOWNLOADED.name }
        val unread = eps.count { !it.isPlayed }
        val policyText = buildString {
            append(if (settings.podcastDownloadWifiOnly) "Wi-Fi only" else "Wi-Fi or Mobile")
            append(" • ${settings.podcastAutoDownloadScheduleMode.label}")
            if (homePolicyStatus.isBatterySaverPaused) append(" • Battery Saver active")
        }
        PodcastSettingsDialog(
            podcast = pod,
            totalEpisodesCount = eps.size,
            unplayedEpisodesCount = unread,
            downloadedEpisodesCount = dlCount,
            policySummary = policyText,
            onSave = { autoDl, spd, introSec, outroSec ->
                viewModel.streamController.updatePodcastSettings(pod.feedUrl, autoDl, spd, introSec, outroSec)
            },
            onMarkOlderPlayed = {
                val latest = eps.firstOrNull()?.publishedAtMs ?: System.currentTimeMillis()
                viewModel.streamController.markOlderEpisodesPlayed(pod.feedUrl, latest)
            },
            onMarkAllPlayed = { viewModel.streamController.setAllEpisodesPlayed(pod.feedUrl, played = true) },
            onMarkAllUnplayed = { viewModel.streamController.setAllEpisodesPlayed(pod.feedUrl, played = false) },
            onSyncFeed = { viewModel.streamController.refreshPodcast(pod.feedUrl) },
            onDownloadUnplayed = { viewModel.streamController.downloadUnplayedEpisodes(pod.feedUrl, limit = 3) },
            onQueueUnplayedSchedule = { viewModel.streamController.queueUnplayedForAutoDownload(pod.feedUrl) },
            onDeleteShowDownloads = { viewModel.streamController.deleteDownloadsForPodcast(pod.feedUrl, pod.title) },
            onRemovePodcast = { viewModel.streamController.removePodcastAndDownloads(pod.feedUrl, pod.title) },
            onCopyFeedUrl = { viewModel.showMessage("Copied RSS feed URL.") },
            onDismiss = { homePodcastSettingsTarget = null }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeDashboardCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val haptic = LocalHapticFeedback.current
    Surface(
        shape = RoundedCornerShape(CadenceRadius.sm),
        color = MaterialTheme.colors.surface,
        border = BorderStroke(0.6.dp, ext.subtleBorder),
        elevation = 0.dp,
        modifier = modifier
            .cadencePressScale(enabled = enabled && !(ext.isLiteSpeed || ext.config.reducedMotion))
            .minimumInteractiveComponentSize()
            .combinedClickable(
                enabled = enabled,
                onClick = onClick,
                onLongClick = if (onLongClick != null) {
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                } else null
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) MaterialTheme.colors.primary else ext.subtleText,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.subtitle2,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) MaterialTheme.colors.onSurface else ext.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.caption.tabular(),
                    color = ext.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HomeInsightsFooterBand(
    st: com.example.data.db.LibraryStatsSummary,
    hPad: Dp,
    onOpenInsights: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    Divider(color = ext.dividerColor, thickness = 0.6.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colors.surface)
            .clickable(onClick = onOpenInsights)
            .padding(horizontal = hPad, vertical = 14.dp)
            .testTag("home_insights_footer"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            AppIcons.BarChart,
            contentDescription = null,
            tint = MaterialTheme.colors.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(CadenceSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "Library Insights",
                style = MaterialTheme.typography.subtitle1,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${TextNormalizer.formatDuration(st.totalListenMs)} listened • ${st.tracksWithLyrics}/${st.totalTracks} lyrics • ${st.tracksWithArtwork}/${st.totalTracks} art",
                style = MaterialTheme.typography.caption.tabular(),
                color = ext.subtleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Open Insights",
            tint = ext.subtleText,
            modifier = Modifier.size(20.dp)
        )
    }
    Divider(color = ext.dividerColor, thickness = 0.6.dp)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeQuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    hPad: Dp,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .background(MaterialTheme.colors.surface)
            .combinedClickable(
                enabled = enabled,
                onClick = onClick,
                onLongClick = if (onLongClick != null) {
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                } else null
            )
            .padding(horizontal = hPad, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) MaterialTheme.colors.primary else ext.subtleText,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(CadenceSpacing.md))
        Text(
            text = title,
            style = MaterialTheme.typography.subtitle1,
            fontWeight = FontWeight.Medium,
            color = if (enabled) MaterialTheme.colors.onSurface else ext.subtleText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(CadenceSpacing.sm))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.caption.tabular(),
            color = ext.subtleText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = ext.subtleText,
            modifier = Modifier.size(18.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TopArtistsHomeShelf(
    title: String,
    artists: List<ArtistSummary>,
    hPad: Dp,
    isCompact: Boolean,
    onOpenArtist: (String) -> Unit,
    onAllArtists: () -> Unit,
    onArtistMore: (ArtistSummary) -> Unit
) {
    val ext = LocalCadenceTheme.current
    val haptic = LocalHapticFeedback.current
    val cardWidth = if (isCompact) 124.dp else 138.dp
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = CadenceSpacing.md)) {
        CadenceSectionHeader(
            title = title,
            hPad = hPad,
            actionText = "All Artists",
            onAction = onAllArtists
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = hPad),
            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
            modifier = Modifier.testTag("home_top_artists_shelf")
        ) {
            items(artists, key = { "top_artist_${it.artist}" }, contentType = { "home_artist" }) { art ->
                Surface(
                    shape = RoundedCornerShape(CadenceRadius.sm),
                    color = MaterialTheme.colors.surface,
                    border = BorderStroke(0.6.dp, ext.subtleBorder),
                    elevation = 0.dp,
                    modifier = Modifier
                        .width(cardWidth)
                        .cadencePressScale(enabled = !(ext.isLiteSpeed || ext.config.reducedMotion))
                        .testTag("home_top_artist_${art.artist}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(CadenceRadius.sm))
                            .combinedClickable(
                                onClick = { onOpenArtist(art.artist) },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onArtistMore(art)
                                }
                            )
                    ) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ArtistAvatar(
                                artistName = art.artist,
                                artworkUri = art.artworkUri,
                                fallbackContentUri = art.fallbackContentUri,
                                size = maxWidth.coerceAtLeast(48.dp)
                            )
                        }
                        Divider(color = ext.subtleBorder, thickness = 0.7.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cleanUiTag(art.artist),
                                    style = MaterialTheme.typography.subtitle2,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val statsSubtitle = remember(art.trackCount, art.albumCount) {
                                    "${art.trackCount} tracks • ${art.albumCount} alb"
                                }
                                Text(
                                    text = statsSubtitle,
                                    style = MaterialTheme.typography.caption.tabular(),
                                    color = ext.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onArtistMore(art) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    Icons.Default.MoreVert,
                                    contentDescription = "Artist options",
                                    tint = ext.subtleText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GeneratedMixShelfCard(
    mix: GeneratedSmartMix,
    coverItems: List<PlaylistCoverTuple> = emptyList(),
    onOpenMix: () -> Unit,
    onPlayMix: () -> Unit,
    onPlayNextMix: () -> Unit,
    onQueueMix: () -> Unit,
    onSaveMix: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val cardWidth = if (isCompact) 124.dp else 138.dp
    val haptic = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(CadenceRadius.sm),
        color = MaterialTheme.colors.surface,
        border = BorderStroke(0.6.dp, ext.subtleBorder),
        elevation = 0.dp,
        modifier = Modifier
            .width(cardWidth)
            .cadencePressScale(enabled = !(ext.isLiteSpeed || ext.config.reducedMotion))
            .testTag("generated_mix_${mix.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(CadenceRadius.sm))
                .combinedClickable(
                    onClick = onOpenMix,
                    onLongClickLabel = "Mix options",
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuOpen = true
                    }
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                if (coverItems.isNotEmpty()) {
                    PlaylistCollageArtwork(
                        items = coverItems,
                        playlistName = mix.title,
                        cornerRadius = 0.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    TrackArtwork(
                        artworkUri = mix.artworkUri,
                        contentUri = mix.fallbackContentUri,
                        contentDescription = mix.title,
                        cornerRadius = 0.dp,
                        placeholderKind = ArtworkKind.MIX,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Surface(
                    shape = RoundedCornerShape(CadenceRadius.xs),
                    color = Color.Black.copy(alpha = 0.68f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Text(
                        text = mix.badge,
                        style = MaterialTheme.typography.overline,
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colors.primary,
                    elevation = if (ext.isLiteSpeed) 0.dp else 2.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .size(34.dp)
                        .clickable(onClick = onPlayMix)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play ${mix.title}",
                            tint = MaterialTheme.colors.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false }
                ) {
                    DropdownMenuItem(onClick = { menuOpen = false; onPlayMix() }) {
                        Text("Play Mix")
                    }
                    DropdownMenuItem(onClick = { menuOpen = false; onOpenMix() }) {
                        Text("Open Mix")
                    }
                    DropdownMenuItem(onClick = { menuOpen = false; onPlayNextMix() }) {
                        Text("Play Next")
                    }
                    DropdownMenuItem(onClick = { menuOpen = false; onQueueMix() }) {
                        Text("Add to Queue")
                    }
                    DropdownMenuItem(onClick = { menuOpen = false; onSaveMix() }) {
                        Text("Save as Playlist")
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mix.title,
                        style = MaterialTheme.typography.subtitle2,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = mix.subtitle,
                        style = MaterialTheme.typography.caption,
                        color = ext.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onSaveMix,
                    modifier = Modifier
                        .size(30.dp)
                        .testTag("generated_mix_save_${mix.id}")
                ) {
                    Icon(
                        imageVector = AppIcons.PlaylistAdd,
                        contentDescription = "Save ${mix.title} as playlist",
                        tint = MaterialTheme.colors.primary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HorizontalTrackShelf(
    title: String,
    tracks: List<TrackEntity>,
    currentTrackId: Long? = null,
    onTrackClick: (Int) -> Unit,
    onArtistClick: (String) -> Unit,
    onTrackMore: (TrackEntity) -> Unit
) {
    val ext = LocalCadenceTheme.current
    val haptic = LocalHapticFeedback.current
    val isCompact = LocalIsCompactWidth.current
    val cardWidth = if (isCompact) 124.dp else 138.dp
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = CadenceSpacing.md)) {
        CadenceSectionHeader(title = title, hPad = hPad, actionText = "Play all", onAction = { onTrackClick(0) })
        LazyRow(
            contentPadding = PaddingValues(horizontal = hPad),
            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
        ) {
            itemsIndexed(tracks, key = { _, t -> "${title}_${t.id}" }, contentType = { _, _ -> "track_shelf_card" }) { idx, track ->
                val isCurrent = currentTrackId == track.id
                Surface(
                    shape = RoundedCornerShape(CadenceRadius.sm),
                    color = if (isCurrent) ext.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colors.surface,
                    border = BorderStroke(
                        width = if (isCurrent) 1.dp else 0.6.dp,
                        color = if (isCurrent) MaterialTheme.colors.primary else ext.subtleBorder
                    ),
                    elevation = 0.dp,
                    modifier = Modifier
                        .width(cardWidth)
                        .cadencePressScale(enabled = !(ext.isLiteSpeed || ext.config.reducedMotion))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(CadenceRadius.sm))
                            .combinedClickable(
                                onClick = { onTrackClick(idx) },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onTrackMore(track)
                                }
                            )
                    ) {
                        TrackArtwork(
                            artworkUri = track.artworkUri,
                            contentUri = track.contentUri,
                            contentDescription = cleanUiTag(track.title),
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f),
                            cornerRadius = 0.dp
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cleanUiTag(track.title),
                                    style = MaterialTheme.typography.subtitle2,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isCurrent) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = cleanUiTag(track.artist),
                                    style = MaterialTheme.typography.caption,
                                    color = ext.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onTrackMore(track) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Track actions", tint = ext.subtleText, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewPlaylistQuickTile(
    onClick: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    Surface(
        shape = RoundedCornerShape(CadenceRadius.sm),
        color = ext.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(0.8.dp, MaterialTheme.colors.primary.copy(alpha = 0.55f)),
        elevation = 0.dp,
        modifier = Modifier
            .height(56.dp)
            .cadencePressScale(enabled = !(ext.isLiteSpeed || ext.config.reducedMotion))
            .clickable(onClick = onClick)
            .testTag("home_new_playlist_tile")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colors.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "New Playlist",
                    tint = MaterialTheme.colors.onPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = "New Playlist",
                    style = MaterialTheme.typography.subtitle2,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colors.primary,
                    maxLines = 1
                )
                Text(
                    text = "Create list",
                    style = MaterialTheme.typography.caption,
                    color = ext.subtleText,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlaylistQuickTile(
    pl: PlaylistWithCount,
    coverItems: List<PlaylistCoverTuple> = emptyList(),
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val haptic = LocalHapticFeedback.current
    val cardWidth = if (LocalIsCompactWidth.current) 192.dp else 216.dp
    Surface(
        shape = RoundedCornerShape(CadenceRadius.sm),
        color = MaterialTheme.colors.surface,
        border = BorderStroke(0.6.dp, ext.subtleBorder),
        elevation = 0.dp,
        modifier = Modifier
            .width(cardWidth)
            .height(56.dp)
            .cadencePressScale(enabled = !(ext.isLiteSpeed || ext.config.reducedMotion))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(CadenceRadius.sm))
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onMoreClick()
                    }
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlaylistCollageArtwork(
                items = coverItems,
                playlistName = pl.name,
                modifier = Modifier.size(56.dp),
                cornerRadius = 0.dp
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pl.name,
                    style = MaterialTheme.typography.subtitle2,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${pl.trackCount} tracks",
                    style = MaterialTheme.typography.caption.tabular(),
                    color = ext.subtleText,
                    maxLines = 1
                )
            }
            IconButton(onClick = onMoreClick, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.MoreVert, contentDescription = "Playlist actions", tint = ext.subtleText, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    viewModel: MainViewModel,
    onOpenAlbum: (AlbumSummary) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onOpenFolder: (FolderSummary) -> Unit,
    onTrackMore: (TrackEntity) -> Unit,
    onCollectionMore: (CollectionSheetTarget) -> Unit,
    onOpenPodcastDetail: (String) -> Unit = {},
    onOpenSmartSearch: () -> Unit = {},
    onCloseToHome: () -> Unit = {}
) {
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val results by viewModel.searchResults.collectAsStateWithLifecycle()
    val matches by viewModel.searchCollectionMatches.collectAsStateWithLifecycle()
    val playlistCoverMap by viewModel.playlistCoverMap.collectAsStateWithLifecycle()
    val history by viewModel.searchHistory.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val subscribedPodcasts by viewModel.streamController.subscribedPodcasts.collectAsStateWithLifecycle()
    val recentEpisodes by viewModel.streamController.recentEpisodes.collectAsStateWithLifecycle()
    val downloadedEpisodes by viewModel.streamController.downloadedEpisodes.collectAsStateWithLifecycle()
    val likedEpisodes by viewModel.streamController.likedEpisodes.collectAsStateWithLifecycle()
    val savedRadioStations by viewModel.streamController.savedRadioStations.collectAsStateWithLifecycle()
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val scope = rememberCoroutineScope()
    val historyListState = rememberLazyListState()
    val resultsListState = rememberLazyListState()

    var selectedScope by rememberSaveable { mutableIntStateOf(0) }
    val scopeLabels = listOf("All", "Songs", "Albums", "Artists", "Playlists", "Folders", "Stream")

    val matchedArtists = if (selectedScope == 0 || selectedScope == 3) matches.artists else emptyList()
    val matchedAlbums = if (selectedScope == 0 || selectedScope == 2) matches.albums else emptyList()
    val matchedPlaylists = if (selectedScope == 0 || selectedScope == 4) matches.playlists else emptyList()
    val matchedFolders = if (selectedScope == 0 || selectedScope == 5) matches.folders else emptyList()
    val matchedSongs = if (selectedScope == 0 || selectedScope == 1) results else emptyList()

    val includeStreamScope = selectedScope == 0 || selectedScope == 6
    val podcastTitleByFeed = remember(subscribedPodcasts) {
        subscribedPodcasts.associate { it.feedUrl to it.title }
    }
    val podcastByFeed = remember(subscribedPodcasts) {
        subscribedPodcasts.associateBy { it.feedUrl }
    }
    val matchedPodcasts = remember(query, includeStreamScope, subscribedPodcasts) {
        val q = query.trim()
        if (!includeStreamScope || q.isBlank()) emptyList()
        else subscribedPodcasts.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.author.contains(q, ignoreCase = true) ||
                it.category.contains(q, ignoreCase = true)
        }
    }
    val matchedPodcastEpisodes = remember(query, includeStreamScope, recentEpisodes, downloadedEpisodes, likedEpisodes, podcastTitleByFeed) {
        val q = query.trim()
        if (!includeStreamScope || q.isBlank()) emptyList()
        else (recentEpisodes + downloadedEpisodes + likedEpisodes)
            .distinctBy { it.episodeKey }
            .filter {
                it.title.contains(q, ignoreCase = true) ||
                    podcastTitleByFeed[it.feedUrl].orEmpty().contains(q, ignoreCase = true)
            }
            .take(15)
    }
    val matchedRadios = remember(query, includeStreamScope, savedRadioStations) {
        val q = query.trim()
        if (!includeStreamScope || q.isBlank()) emptyList()
        else savedRadioStations.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.genre.contains(q, ignoreCase = true) ||
                it.country.contains(q, ignoreCase = true)
        }
    }

    val totalMatchCount = remember(
        query,
        matchedArtists,
        matchedAlbums,
        matchedPlaylists,
        matchedFolders,
        matchedSongs,
        matchedPodcasts,
        matchedPodcastEpisodes,
        matchedRadios
    ) {
        if (query.isBlank()) null
        else matchedArtists.size + matchedAlbums.size + matchedPlaylists.size + matchedFolders.size +
            matchedSongs.size + matchedPodcasts.size + matchedPodcastEpisodes.size + matchedRadios.size
    }
    val showSearchFab = settings.searchSmartFabAction != SearchFabAction.HIDDEN
    val searchBottomPad = if (showSearchFab) 96.dp else CadenceSpacing.xl

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("search_screen")
    ) {
        CadenceInlineSearchBar(
            query = query,
            onQueryChange = { viewModel.updateSearchQuery(it) },
            placeholder = "Search songs, artists, albums, folders...",
            resultCount = totalMatchCount,
            onClose = onCloseToHome,
            autoFocus = true,
            onSubmit = { viewModel.commitSearchToHistory(query) },
            modifier = Modifier.testTag("search_input")
        )

        CadenceStringTabStrip(
            tabs = scopeLabels,
            selectedIndex = selectedScope,
            onSelectTab = { selectedScope = it },
            tagPrefix = "search_tab_"
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        if (query.isBlank()) {
            if (history.isNotEmpty()) {
                LazyColumn(
                    state = historyListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = searchBottomPad)
                ) {
                    item(key = "recent_header", contentType = "history_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = hPad, end = CadenceSpacing.xs, top = CadenceSpacing.sm, bottom = CadenceSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(AppIcons.History, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colors.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Recent Searches",
                                style = MaterialTheme.typography.subtitle2,
                                color = MaterialTheme.colors.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { viewModel.clearSearchHistory() },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                SingleLineButtonLabel("CLEAR")
                            }
                        }
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    }
                    items(history, key = { "hist_${it.query}" }, contentType = { "search_history" }) { h ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { viewModel.updateSearchQuery(h.query) }
                                .padding(start = hPad, end = CadenceSpacing.xs, top = 4.dp, bottom = 4.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.History,
                                contentDescription = null,
                                tint = ext.subtleText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(CadenceSpacing.md))
                            Text(
                                text = h.query,
                                style = MaterialTheme.typography.subtitle1,
                                color = MaterialTheme.colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.deleteSearchQuery(h.query) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove ${h.query}",
                                    tint = ext.subtleText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = hPad))
                    }
                }
            } else {
                EmptyStateView(
                    title = "Instant Local Search",
                    subtitle = "Search titles, artists, albums, playlists, folders, and normalized Persian/Arabic/Latin text.",
                    icon = Icons.Default.Search
                )
            }
        } else {
            LazyColumn(
                state = resultsListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = searchBottomPad)
            ) {
                searchResultsItems(
                    query = query,
                    selectedScope = selectedScope,
                    matchedArtists = matchedArtists,
                    matchedAlbums = matchedAlbums,
                    matchedPlaylists = matchedPlaylists,
                    matchedFolders = matchedFolders,
                    matchedSongs = matchedSongs,
                    matchedPodcasts = matchedPodcasts,
                    matchedPodcastEpisodes = matchedPodcastEpisodes,
                    matchedRadios = matchedRadios,
                    podcastTitleByFeed = podcastTitleByFeed,
                    playlistCoverMap = playlistCoverMap,
                    currentTrackId = playback.currentTrack?.id,
                    hPad = hPad,
                    onCommitSearch = { viewModel.commitSearchToHistory(query) },
                    onClearSearch = { viewModel.updateSearchQuery("") },
                    onPlaySongs = { list, idx ->
                        viewModel.container.playerConnection.playTracks(list, idx)
                    },
                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                    onSwipePlayNext = { tr ->
                        viewModel.container.playerConnection.addPlayNext(listOf(tr))
                        viewModel.showMessage("Playing next: ${TextNormalizer.stripUrlsForDisplay(tr.title, true)}")
                    },
                    onSwipeAddToQueue = { tr ->
                        viewModel.container.playerConnection.addToEnd(listOf(tr))
                        viewModel.showMessage("Added to queue: ${TextNormalizer.stripUrlsForDisplay(tr.title, true)}")
                    },
                    onScrollToTop = {
                        scope.launch {
                            if (ext.isLiteSpeed || ext.config.reducedMotion) resultsListState.scrollToItem(0)
                            else resultsListState.animateScrollToItem(0)
                        }
                    },
                    onOpenArtist = onOpenArtist,
                    onOpenAlbum = onOpenAlbum,
                    onOpenPlaylist = onOpenPlaylist,
                    onOpenFolder = onOpenFolder,
                    onOpenPodcastDetail = onOpenPodcastDetail,
                    onPlayPodcastEpisode = { ep ->
                        viewModel.streamController.playEpisode(ep, podcastByFeed[ep.feedUrl], matchedPodcastEpisodes)
                    },
                    onPlayRadioStation = { st ->
                        viewModel.streamController.playRadioStation(st)
                    },
                    onToggleEpisodeLiked = { ep ->
                        viewModel.streamController.toggleEpisodeLiked(ep)
                    },
                    onToggleRadioFavorite = { st ->
                        viewModel.streamController.toggleRadioFavorite(st)
                    },
                    onTrackMore = onTrackMore,
                    onCollectionMore = onCollectionMore
                )
            }
        }
        if (showSearchFab) {
            SearchFilterEditableFab(
                action = settings.searchSmartFabAction,
                hasQuery = query.isNotBlank(),
                onOpenSmartSearch = onOpenSmartSearch,
                onShuffleAction = {
                    val pool = if (query.isNotBlank() && matchedSongs.isNotEmpty()) matchedSongs else allTracks
                    viewModel.executePlayShuffleFabAction(
                        action = PlayShuffleFabAction.SHUFFLE,
                        tracks = pool,
                        emptyMessage = "No tracks available to shuffle."
                    )
                },
                onClearQuery = {
                    if (query.isNotBlank()) viewModel.updateSearchQuery("") else onOpenSmartSearch()
                },
                onChangeDefaultAction = { act ->
                    viewModel.updateSearchFabAction(act)
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            )
        }
        }
    }
}

private fun LazyListScope.searchResultsItems(
    query: String,
    selectedScope: Int,
    matchedArtists: List<com.example.data.db.ArtistSummary>,
    matchedAlbums: List<AlbumSummary>,
    matchedPlaylists: List<PlaylistWithCount>,
    matchedFolders: List<FolderSummary>,
    matchedSongs: List<TrackEntity>,
    matchedPodcasts: List<com.example.data.db.PodcastEntity> = emptyList(),
    matchedPodcastEpisodes: List<com.example.data.db.PodcastEpisodeEntity> = emptyList(),
    matchedRadios: List<com.example.data.db.RadioStationEntity> = emptyList(),
    podcastTitleByFeed: Map<String, String> = emptyMap(),
    playlistCoverMap: Map<Long, List<PlaylistCoverTuple>> = emptyMap(),
    currentTrackId: Long?,
    hPad: Dp,
    onCommitSearch: () -> Unit,
    onClearSearch: () -> Unit,
    onPlaySongs: (List<TrackEntity>, Int) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onSwipePlayNext: (TrackEntity) -> Unit,
    onSwipeAddToQueue: (TrackEntity) -> Unit,
    onScrollToTop: () -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (AlbumSummary) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onOpenFolder: (FolderSummary) -> Unit,
    onOpenPodcastDetail: (String) -> Unit = {},
    onPlayPodcastEpisode: (com.example.data.db.PodcastEpisodeEntity) -> Unit = {},
    onPlayRadioStation: (com.example.data.db.RadioStationEntity) -> Unit = {},
    onToggleEpisodeLiked: (com.example.data.db.PodcastEpisodeEntity) -> Unit = {},
    onToggleRadioFavorite: (com.example.data.db.RadioStationEntity) -> Unit = {},
    onTrackMore: (TrackEntity) -> Unit,
    onCollectionMore: (CollectionSheetTarget) -> Unit
) {
    if (matchedArtists.isNotEmpty()) {
        item(contentType = "header") {
            SearchSectionLabel("Artists (${matchedArtists.size})", hPad, onScrollToTop)
        }
        items(matchedArtists, key = { "sa_${it.artist}" }, contentType = { "collection" }) { a ->
            ArtistRowItem(
                artist = a,
                onClick = {
                    onCommitSearch()
                    onOpenArtist(a.artist)
                },
                onLongClick = { onCollectionMore(CollectionSheetTarget.Artist(a, false)) },
                onMoreClick = { onCollectionMore(CollectionSheetTarget.Artist(a, false)) }
            )
        }
    }

    if (matchedAlbums.isNotEmpty()) {
        item(contentType = "header") {
            SearchSectionLabel("Albums (${matchedAlbums.size})", hPad, onScrollToTop)
        }
        items(matchedAlbums, key = { "sal_${it.album}_${it.albumArtist}" }, contentType = { "collection" }) { al ->
            CollectionListRow(
                title = cleanUiTag(al.album),
                subtitle = "${cleanUiTag(al.albumArtist)} • ${al.trackCount} tracks",
                artworkUri = al.artworkUri,
                fallbackContentUri = al.fallbackContentUri,
                placeholderKind = ArtworkKind.ALBUM,
                leadingIcon = null,
                onClick = {
                    onCommitSearch()
                    onOpenAlbum(al)
                },
                onLongClick = { onCollectionMore(CollectionSheetTarget.Album(al)) },
                onMoreClick = { onCollectionMore(CollectionSheetTarget.Album(al)) }
            )
        }
    }

    if (matchedPlaylists.isNotEmpty()) {
        item(contentType = "header") {
            SearchSectionLabel("Playlists (${matchedPlaylists.size})", hPad, onScrollToTop)
        }
        items(matchedPlaylists, key = { "spl_${it.id}" }, contentType = { "collection" }) { pl ->
            CollectionListRow(
                title = pl.name,
                subtitle = "${pl.trackCount} tracks • ${TextNormalizer.formatDuration(pl.totalDurationMs)}",
                customLeading = {
                    PlaylistCollageArtwork(
                        items = playlistCoverMap[pl.id].orEmpty(),
                        playlistName = pl.name,
                        modifier = Modifier.size(44.dp),
                        cornerRadius = 8.dp
                    )
                },
                onClick = {
                    onCommitSearch()
                    onOpenPlaylist(pl.id)
                },
                onLongClick = { onCollectionMore(CollectionSheetTarget.Playlist(pl)) },
                onMoreClick = { onCollectionMore(CollectionSheetTarget.Playlist(pl)) }
            )
        }
    }

    if (matchedFolders.isNotEmpty()) {
        item(contentType = "header") {
            SearchSectionLabel("Folders (${matchedFolders.size})", hPad, onScrollToTop)
        }
        items(matchedFolders, key = { "sfld_${it.folderPath}" }, contentType = { "collection" }) { f ->
            CollectionListRow(
                title = f.folderName,
                subtitle = "${f.trackCount} tracks • ${f.folderPath}",
                leadingIcon = AppIcons.Folder,
                onClick = {
                    onCommitSearch()
                    onOpenFolder(f)
                },
                onLongClick = { onCollectionMore(CollectionSheetTarget.Folder(f)) },
                onMoreClick = { onCollectionMore(CollectionSheetTarget.Folder(f)) }
            )
        }
    }

    if (selectedScope == 0 || selectedScope == 1) {
        item(contentType = "header") {
            val gesturePrefs = LocalGesturePrefs.current
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .cadenceDoubleTapHeaderToTop(
                        enabled = gesturePrefs.doubleTapHeaderScrollTop,
                        hapticFeedback = gesturePrefs.hapticFeedback,
                        onDoubleTapToTop = onScrollToTop
                    )
                    .padding(start = hPad, end = CadenceSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Songs (${matchedSongs.size})",
                    style = MaterialTheme.typography.subtitle2.tabular(),
                    color = MaterialTheme.colors.primary,
                    modifier = Modifier.weight(1f).padding(vertical = CadenceSpacing.sm)
                )
                if (matchedSongs.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            onCommitSearch()
                            onPlaySongs(matchedSongs.shuffled(), 0)
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        SingleLineButtonLabel("SHUFFLE")
                    }
                    TextButton(
                        onClick = {
                            onCommitSearch()
                            onPlaySongs(matchedSongs, 0)
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        SingleLineButtonLabel("PLAY ALL")
                    }
                }
            }
        }
    }

    if (matchedPodcasts.isNotEmpty()) {
        item(contentType = "header") {
            SearchSectionLabel("Podcasts (${matchedPodcasts.size})", hPad, onScrollToTop)
        }
        items(matchedPodcasts, key = { "spod_${it.feedUrl}" }, contentType = { "collection" }) { pod ->
            CollectionListRow(
                title = pod.title,
                subtitle = pod.author.ifBlank { pod.category.ifBlank { "Subscribed Podcast" } },
                artworkUri = pod.artworkUrl,
                placeholderKind = ArtworkKind.ALBUM,
                onClick = {
                    onCommitSearch()
                    onOpenPodcastDetail(pod.feedUrl)
                },
                onMoreClick = { onOpenPodcastDetail(pod.feedUrl) }
            )
        }
    }

    if (matchedPodcastEpisodes.isNotEmpty()) {
        item(contentType = "header") {
            SearchSectionLabel("Podcast Episodes (${matchedPodcastEpisodes.size})", hPad, onScrollToTop)
        }
        items(matchedPodcastEpisodes, key = { "sep_${it.episodeKey}" }, contentType = { "track" }) { ep ->
            val track = com.example.data.stream.StreamRepository.episodeToTransientTrack(
                ep,
                podcastTitleFallback = podcastTitleByFeed[ep.feedUrl].orEmpty()
            )
            TrackListItem(
                track = track,
                isPlayingCurrent = currentTrackId == track.id,
                onClick = {
                    onCommitSearch()
                    onPlayPodcastEpisode(ep)
                },
                onLongClick = { onTrackMore(track) },
                onMoreClick = { onTrackMore(track) },
                onToggleFavorite = { onToggleEpisodeLiked(ep) }
            )
        }
    }

    if (matchedRadios.isNotEmpty()) {
        item(contentType = "header") {
            SearchSectionLabel("Saved Radio Stations (${matchedRadios.size})", hPad, onScrollToTop)
        }
        items(matchedRadios, key = { "srad_${it.stationKey}" }, contentType = { "track" }) { st ->
            val track = com.example.data.stream.StreamRepository.radioToTransientTrack(st)
            TrackListItem(
                track = track,
                isPlayingCurrent = currentTrackId == track.id,
                onClick = {
                    onCommitSearch()
                    onPlayRadioStation(st)
                },
                onLongClick = { onTrackMore(track) },
                onMoreClick = { onTrackMore(track) },
                onToggleFavorite = { onToggleRadioFavorite(st) }
            )
        }
    }

    if (matchedSongs.isEmpty() && matchedArtists.isEmpty() && matchedAlbums.isEmpty() &&
        matchedPlaylists.isEmpty() && matchedFolders.isEmpty() &&
        matchedPodcasts.isEmpty() && matchedPodcastEpisodes.isEmpty() && matchedRadios.isEmpty()
    ) {
        item(contentType = "empty") {
            EmptyStateView(
                title = "No Matches for \"$query\"",
                subtitle = "Try partial keywords or switch the filter scope.",
                actionLabel = "Clear Query",
                onAction = onClearSearch,
                icon = Icons.Default.Search
            )
        }
    } else if (selectedScope == 0 || selectedScope == 1) {
        itemsIndexed(matchedSongs, key = { _, t -> "sr_${t.id}" }, contentType = { _, _ -> "track" }) { idx, track ->
            TrackListItem(
                track = track,
                isPlayingCurrent = currentTrackId == track.id,
                onClick = {
                    onCommitSearch()
                    onPlaySongs(matchedSongs, idx)
                },
                onLongClick = { onTrackMore(track) },
                onMoreClick = { onTrackMore(track) },
                onToggleFavorite = { onToggleFavorite(track) },
                onSwipePlayNext = { onSwipePlayNext(track) },
                onSwipeAddToQueue = { onSwipeAddToQueue(track) }
            )
        }
    }
}

@Composable
private fun SearchSectionLabel(text: String, hPad: Dp, onScrollToTop: () -> Unit = {}) {
    val gesturePrefs = LocalGesturePrefs.current
    Text(
        text = text,
        style = MaterialTheme.typography.subtitle2.tabular(),
        color = MaterialTheme.colors.primary,
        modifier = Modifier
            .fillMaxWidth()
            .cadenceDoubleTapHeaderToTop(
                enabled = gesturePrefs.doubleTapHeaderScrollTop,
                hapticFeedback = gesturePrefs.hapticFeedback,
                onDoubleTapToTop = onScrollToTop
            )
            .padding(horizontal = hPad, vertical = CadenceSpacing.sm)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InsightsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (String, String) -> Unit = { _, _ -> },
    onOpenSmartPlaylist: (Long) -> Unit = {},
    onOpenSmartView: (SmartViewCategory) -> Unit = {},
    onOpenSmartViews: () -> Unit = {},
    onOpenListeningReview: (Boolean, String) -> Unit = { _, _ -> },
    onTrackMore: (TrackEntity) -> Unit = {},
    onCollectionMore: (CollectionSheetTarget) -> Unit = {}
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val scope = rememberCoroutineScope()
    val insightsListState = rememberLazyListState()
    val animationsEnabled = !(ext.isLiteSpeed || ext.config.reducedMotion)

    val stats by viewModel.libraryStats.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val smartPlaylists by viewModel.smartPlaylists.collectAsStateWithLifecycle()
    val summary by viewModel.insightsSummary.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()

    val totalPlays = summary.totalPlays
    val completionRate = summary.completionRate
    val chartDays = summary.chartDays
    val weeklyListenMs = summary.weeklyListenMs
    val activeDayStreak = summary.activeDayStreak
    val topArtists = summary.topArtists
    val topAlbums = summary.topAlbums
    val topTracks = summary.topTracks
    val topGenres = summary.topGenres
    val losslessCount = summary.losslessCount
    val formatDist = summary.formatDist
    val totalTrackCount = summary.totalTrackCount.coerceAtLeast(stats?.totalTracks ?: 0)

    val featuredSmartViews = remember {
        listOf(
            SmartViewCategory.MOST_PLAYED,
            SmartViewCategory.RECENTLY_ADDED,
            SmartViewCategory.RECENTLY_PLAYED,
            SmartViewCategory.FAVORITES,
            SmartViewCategory.LEAST_PLAYED,
            SmartViewCategory.LONGEST
        )
    }
    var selectedChartDayIdx by remember(chartDays) {
        mutableIntStateOf(chartDays.lastIndex.coerceAtLeast(0))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .testTag("insights_screen")
    ) {
        CadenceAdaptiveTopBar(
            title = {
                Text(
                    "Listening Insights",
                    style = MaterialTheme.typography.h6,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.cadenceDoubleTapHeaderToTop(
                        enabled = gesturePrefs.doubleTapHeaderScrollTop,
                        hapticFeedback = gesturePrefs.hapticFeedback,
                        onDoubleTapToTop = {
                            scope.launch {
                                if (ext.isLiteSpeed || ext.config.reducedMotion) insightsListState.scrollToItem(0)
                                else insightsListState.animateScrollToItem(0)
                            }
                        }
                    )
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )
        Divider(color = ext.dividerColor, thickness = 0.6.dp)

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideTablet = maxWidth >= 700.dp

            LazyColumn(
                state = insightsListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = CadenceSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                item(key = "insights_review_launcher", contentType = "insights_review") {
                    Surface(
                        color = MaterialTheme.colors.surface,
                        elevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ext.primaryContainer.copy(alpha = 0.25f))
                                .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colors.primary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        AppIcons.Celebration,
                                        contentDescription = null,
                                        tint = MaterialTheme.colors.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(CadenceSpacing.sm))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Music in Review",
                                        style = MaterialTheme.typography.subtitle1,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colors.onSurface
                                    )
                                    Text(
                                        text = "Replay your Month & Year listening stories anytime.",
                                        style = MaterialTheme.typography.caption,
                                        color = ext.subtleText
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                            ) {
                                OutlinedButton(
                                    onClick = { onOpenListeningReview(false, "") },
                                    shape = RoundedCornerShape(CadenceRadius.sm),
                                    border = BorderStroke(0.8.dp, MaterialTheme.colors.primary.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .cadencePressScale(enabled = animationsEnabled)
                                        .minimumInteractiveComponentSize()
                                        .testTag("insights_month_review_btn")
                                ) {
                                    Icon(AppIcons.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    SingleLineButtonLabel("Month in Music")
                                }
                                Button(
                                    onClick = { onOpenListeningReview(true, "") },
                                    shape = RoundedCornerShape(CadenceRadius.sm),
                                    elevation = ButtonDefaults.elevation(0.dp, 0.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .cadencePressScale(enabled = animationsEnabled)
                                        .minimumInteractiveComponentSize()
                                        .testTag("insights_year_review_btn")
                                ) {
                                    Icon(AppIcons.Celebration, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    SingleLineButtonLabel("Year in Music")
                                }
                            }
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Spacer(Modifier.height(CadenceSpacing.sm))
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }

                item(key = "insights_summary", contentType = "insights_summary") {
                    Surface(
                        color = MaterialTheme.colors.surface,
                        elevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                        ) {
                            Text("LISTENING OVERVIEW", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.primary)
                            if (isWideTablet) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                ) {
                                    InsightMetricBox(
                                        label = "Listen Time",
                                        value = TextNormalizer.formatDuration(stats?.totalListenMs ?: 0L),
                                        icon = AppIcons.Schedule,
                                        modifier = Modifier.weight(1f)
                                    )
                                    InsightMetricBox(
                                        label = "Completed Plays",
                                        value = totalPlays.toString(),
                                        icon = Icons.Default.PlayArrow,
                                        modifier = Modifier.weight(1f)
                                    )
                                    InsightMetricBox(
                                        label = "Completion Rate",
                                        value = "$completionRate%",
                                        icon = Icons.Default.Check,
                                        modifier = Modifier.weight(1f)
                                    )
                                    InsightMetricBox(
                                        label = "Active Days (30d)",
                                        value = "${activeDayStreak}d • ${TextNormalizer.formatDuration(weeklyListenMs)}",
                                        icon = AppIcons.TrendingUp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                ) {
                                    InsightMetricBox(
                                        label = "Listen Time",
                                        value = TextNormalizer.formatDuration(stats?.totalListenMs ?: 0L),
                                        icon = AppIcons.Schedule,
                                        modifier = Modifier.weight(1f)
                                    )
                                    InsightMetricBox(
                                        label = "Completed Plays",
                                        value = totalPlays.toString(),
                                        icon = Icons.Default.PlayArrow,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                ) {
                                    InsightMetricBox(
                                        label = "Completion Rate",
                                        value = "$completionRate%",
                                        icon = Icons.Default.Check,
                                        modifier = Modifier.weight(1f)
                                    )
                                    InsightMetricBox(
                                        label = "Active Days",
                                        value = "${activeDayStreak}d • ${TextNormalizer.formatDuration(weeklyListenMs)}/wk",
                                        icon = AppIcons.TrendingUp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }

                item(key = "insights_7day_chart", contentType = "insights_chart") {
                    Surface(
                        color = MaterialTheme.colors.surface,
                        elevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "RECENT LISTENING (7 DAYS)",
                                    style = MaterialTheme.typography.overline,
                                    color = MaterialTheme.colors.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                val selectedDay = chartDays.getOrNull(selectedChartDayIdx)
                                if (selectedDay != null) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = ext.primaryContainer,
                                        elevation = 0.dp
                                    ) {
                                        Text(
                                            text = "${selectedDay.dayBucket}: ${TextNormalizer.formatDuration(selectedDay.totalMs)} • ${selectedDay.playEvents} plays",
                                            style = MaterialTheme.typography.overline.tabular(),
                                            color = ext.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            if (chartDays.isEmpty()) {
                                Text(
                                    "Play some music to populate your daily listening chart.",
                                    style = MaterialTheme.typography.body2,
                                    color = ext.subtleText
                                )
                            } else {
                                val maxMs = chartDays.maxOf { it.totalMs }.coerceAtLeast(1L)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(168.dp)
                                        .testTag("insights_chart"),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    chartDays.forEachIndexed { idx, day ->
                                        val isSelected = idx == selectedChartDayIdx
                                        val rawTargetFrac = (day.totalMs.toFloat() / maxMs.toFloat()).coerceIn(0.06f, 1f)
                                        val animFrac by animateFloatAsState(
                                            targetValue = rawTargetFrac,
                                            animationSpec = if (animationsEnabled) {
                                                tween(durationMillis = 360 + idx * 35, easing = FastOutSlowInEasing)
                                            } else {
                                                snap()
                                            },
                                            label = "insight_bar_$idx"
                                        )
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { selectedChartDayIdx = idx }
                                                .padding(vertical = 2.dp)
                                                .testTag("insights_day_bar_$idx"),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Bottom
                                        ) {
                                            Text(
                                                text = TextNormalizer.formatDuration(day.totalMs),
                                                style = MaterialTheme.typography.overline.tabular(),
                                                color = if (isSelected) MaterialTheme.colors.primary else ext.subtleText,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 1
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth(0.58f)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(ext.tonalSurface),
                                                contentAlignment = Alignment.BottomCenter
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .fillMaxSize(animFrac)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(
                                                            if (isSelected) MaterialTheme.colors.primary
                                                            else MaterialTheme.colors.primary.copy(alpha = 0.56f)
                                                        )
                                                )
                                            }
                                            Spacer(Modifier.height(5.dp))
                                            Text(
                                                text = day.dayBucket.takeLast(5),
                                                style = MaterialTheme.typography.overline.tabular(),
                                                color = if (isSelected) MaterialTheme.colors.onSurface else ext.subtleText,
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }

                if (formatDist.isNotEmpty() || stats != null) {
                    item(key = "insights_formats_and_health", contentType = "insights_health") {
                        @Composable
                        fun FormatsSection(mod: Modifier) {
                            if (formatDist.isNotEmpty()) {
                                Column(
                                    modifier = mod.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                ) {
                                    Text("AUDIO FORMAT BREAKDOWN", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.primary)
                                    val totalCount = totalTrackCount.coerceAtLeast(1).toFloat()
                                    val segmentColors = listOf(
                                        MaterialTheme.colors.primary,
                                        MaterialTheme.colors.secondary,
                                        ext.subtleText,
                                        ext.dividerColor
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                    ) {
                                        formatDist.forEachIndexed { idx, seg ->
                                            Box(
                                                modifier = Modifier
                                                    .weight((seg.count / totalCount).coerceAtLeast(0.03f))
                                                    .fillMaxSize()
                                                    .background(segmentColors[idx % segmentColors.size])
                                            )
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        formatDist.forEachIndexed { idx, seg ->
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(segmentColors[idx % segmentColors.size])
                                                )
                                                Spacer(Modifier.width(5.dp))
                                                Text(
                                                    "${seg.label} (${seg.count})",
                                                    style = MaterialTheme.typography.caption.tabular(),
                                                    color = ext.subtleText
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        @Composable
                        fun HealthSection(mod: Modifier) {
                            stats?.let { st ->
                                Column(
                                    modifier = mod.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("LIBRARY HEALTH & HI-RES", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.primary)
                                    val artistCountDisplay = if (artists.isNotEmpty()) artists.size else st.totalArtists
                                    Text(
                                        text = "${st.totalTracks} tracks • ${st.totalAlbums} albums • $artistCountDisplay artists",
                                        style = MaterialTheme.typography.body2.tabular(),
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Artwork: ${st.tracksWithArtwork}/${st.totalTracks} • Lyrics: ${st.tracksWithLyrics}/${st.totalTracks}",
                                        style = MaterialTheme.typography.caption.tabular(),
                                        color = ext.subtleText
                                    )
                                    Text(
                                        text = "Lossless / Hi-Res: $losslessCount • Storage: ${TextNormalizer.formatFileSize(st.totalSizeBytes)}",
                                        style = MaterialTheme.typography.caption.tabular(),
                                        color = ext.subtleText
                                    )
                                }
                            }
                        }

                        Surface(
                            color = MaterialTheme.colors.surface,
                            elevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isWideTablet && formatDist.isNotEmpty() && stats != null) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    FormatsSection(Modifier.weight(1f))
                                    HealthSection(Modifier.weight(1f))
                                }
                            } else {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    FormatsSection(Modifier.fillMaxWidth())
                                    if (formatDist.isNotEmpty() && stats != null) {
                                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    }
                                    HealthSection(Modifier.fillMaxWidth())
                                }
                            }
                        }
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        Spacer(Modifier.height(CadenceSpacing.sm))
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    }
                }

                if (topArtists.isNotEmpty()) {
                    item(key = "insights_top_artists_band", contentType = "insights_artists") {
                        Surface(
                            color = MaterialTheme.colors.surface,
                            elevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "TOP ARTISTS",
                                    style = MaterialTheme.typography.overline,
                                    color = MaterialTheme.colors.primary,
                                    modifier = Modifier.padding(start = hPad, end = hPad, top = CadenceSpacing.md, bottom = CadenceSpacing.xs)
                                )
                                topArtists.forEachIndexed { idx, item ->
                                    val artistSummary = remember(item, artists) {
                                        artists.firstOrNull { it.artist.equals(item.name, ignoreCase = true) }
                                            ?: ArtistSummary(
                                                artist = item.name,
                                                trackCount = item.trackCount,
                                                albumCount = 1,
                                                artworkUri = item.artworkUri,
                                                fallbackContentUri = null
                                            )
                                    }
                                    val sub = if (item.listenMs > 0L || item.plays > 0) {
                                        "${item.plays} play(s) • ${TextNormalizer.formatDuration(item.listenMs)} • ${item.trackCount} track(s)"
                                    } else {
                                        "${item.trackCount} track(s)"
                                    }
                                    CollectionListRow(
                                        title = cleanUiTag(item.name),
                                        subtitle = sub,
                                        trailingMeta = "#${idx + 1}",
                                        artworkUri = artistSummary.artworkUri ?: item.artworkUri,
                                        fallbackContentUri = artistSummary.fallbackContentUri,
                                        placeholderKind = ArtworkKind.ARTIST,
                                        onClick = { onOpenArtist(item.name) },
                                        onMoreClick = { onCollectionMore(CollectionSheetTarget.Artist(artistSummary, false)) },
                                        showDivider = idx < topArtists.lastIndex,
                                        modifier = Modifier.testTag("insights_top_artist_$idx")
                                    )
                                }
                            }
                        }
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        Spacer(Modifier.height(CadenceSpacing.sm))
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    }
                }

                if (topAlbums.isNotEmpty()) {
                    item(key = "insights_top_albums_band", contentType = "insights_albums") {
                        Surface(
                            color = MaterialTheme.colors.surface,
                            elevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "TOP ALBUMS",
                                    style = MaterialTheme.typography.overline,
                                    color = MaterialTheme.colors.primary,
                                    modifier = Modifier.padding(start = hPad, end = hPad, top = CadenceSpacing.md, bottom = CadenceSpacing.xs)
                                )
                                topAlbums.forEachIndexed { idx, item ->
                                    val albumSummary = remember(item) {
                                        AlbumSummary(
                                            album = item.album,
                                            albumArtist = item.albumArtist,
                                            albumId = 0L,
                                            artworkUri = item.artworkUri,
                                            trackCount = item.trackCount,
                                            totalDurationMs = item.listenMs,
                                            year = 0,
                                            fallbackContentUri = item.fallbackUri
                                        )
                                    }
                                    val sub = if (item.listenMs > 0L || item.plays > 0) {
                                        "${cleanUiTag(item.albumArtist)} • ${TextNormalizer.formatDuration(item.listenMs)} • ${item.plays} play(s)"
                                    } else {
                                        "${cleanUiTag(item.albumArtist)} • ${item.trackCount} track(s)"
                                    }
                                    CollectionListRow(
                                        title = cleanUiTag(item.album),
                                        subtitle = sub,
                                        trailingMeta = "#${idx + 1}",
                                        artworkUri = item.artworkUri,
                                        fallbackContentUri = item.fallbackUri,
                                        placeholderKind = ArtworkKind.ALBUM,
                                        onClick = { onOpenAlbum(item.album, item.albumArtist) },
                                        onMoreClick = { onCollectionMore(CollectionSheetTarget.Album(albumSummary)) },
                                        showDivider = idx < topAlbums.lastIndex,
                                        modifier = Modifier.testTag("insights_top_album_$idx")
                                    )
                                }
                            }
                        }
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        Spacer(Modifier.height(CadenceSpacing.sm))
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    }
                }

                if (topTracks.isNotEmpty()) {
                    item(key = "insights_top_tracks_band", contentType = "insights_tracks") {
                        Surface(
                            color = MaterialTheme.colors.surface,
                            elevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = hPad, end = CadenceSpacing.xs, top = CadenceSpacing.xs),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "TOP TRACKS",
                                        style = MaterialTheme.typography.overline,
                                        color = MaterialTheme.colors.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = { viewModel.container.playerConnection.playTracks(topTracks, 0) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        SingleLineButtonLabel("PLAY ALL")
                                    }
                                }
                                topTracks.forEachIndexed { idx, track ->
                                    TrackListItem(
                                        track = track,
                                        isPlayingCurrent = playback.currentTrack?.id == track.id,
                                        onClick = { viewModel.container.playerConnection.playTracks(topTracks, idx) },
                                        onMoreClick = { onTrackMore(track) },
                                        onToggleFavorite = { viewModel.toggleFavorite(track) },
                                        onArtistClick = onOpenArtist,
                                        onAlbumClick = onOpenAlbum,
                                        showDivider = idx < topTracks.lastIndex,
                                        modifier = Modifier.testTag("insights_top_track_$idx")
                                    )
                                }
                            }
                        }
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        Spacer(Modifier.height(CadenceSpacing.sm))
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    }
                }

                if (topGenres.isNotEmpty()) {
                    item(key = "insights_top_genres", contentType = "insights_genres") {
                        Surface(
                            color = MaterialTheme.colors.surface,
                            elevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                            ) {
                                Text("TOP GENRES", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.primary)
                                val totalTagged = totalTrackCount.coerceAtLeast(1)
                                topGenres.forEach { g ->
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth()) {
                                            Text(g.genre, style = MaterialTheme.typography.body2, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                text = "${g.trackCount} tracks • ${TextNormalizer.formatDuration(g.listenMs)}",
                                                style = MaterialTheme.typography.caption.tabular(),
                                                color = ext.subtleText
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = (g.trackCount.toFloat() / totalTagged.toFloat()).coerceIn(0.03f, 1f),
                                            color = MaterialTheme.colors.primary,
                                            backgroundColor = ext.tonalSurface,
                                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                                        )
                                    }
                                }
                            }
                        }
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        Spacer(Modifier.height(CadenceSpacing.sm))
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    }
                }

                item(key = "insights_smart_lists_band", contentType = "insights_smart") {
                    Surface(
                        color = MaterialTheme.colors.surface,
                        elevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = hPad, end = CadenceSpacing.xs, top = CadenceSpacing.xs),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "SMART LISTS",
                                    style = MaterialTheme.typography.overline,
                                    color = MaterialTheme.colors.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = onOpenSmartViews,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.testTag("insights_smart_lists_browse")
                                ) {
                                    SingleLineButtonLabel("BROWSE ALL")
                                }
                            }
                            smartPlaylists.forEach { sp ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenSmartPlaylist(sp.id) }
                                        .padding(horizontal = hPad, vertical = 10.dp)
                                        .testTag("insights_smart_playlist_${sp.id}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        AppIcons.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colors.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(CadenceSpacing.sm))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sp.name, style = MaterialTheme.typography.subtitle2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (sp.description.isNotBlank()) {
                                            Text(sp.description, style = MaterialTheme.typography.caption, color = ext.subtleText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = ext.subtleText)
                                }
                                Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = hPad))
                            }
                            featuredSmartViews.forEachIndexed { idx, cat ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .cadencePressScale(enabled = animationsEnabled)
                                        .clickable { onOpenSmartView(cat) }
                                        .padding(horizontal = hPad, vertical = 10.dp)
                                        .testTag("insights_smart_view_${cat.name}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        AppIcons.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colors.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(CadenceSpacing.sm))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cat.label, style = MaterialTheme.typography.subtitle2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(cat.description, style = MaterialTheme.typography.caption, color = ext.subtleText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = ext.subtleText)
                                }
                                if (idx < featuredSmartViews.lastIndex) {
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = hPad))
                                }
                            }
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }

                item(key = "insights_bottom_spacer", contentType = "spacer") {
                    Spacer(Modifier.height(CadenceSpacing.lg))
                }
            }
        }
    }
}

@Composable
private fun InsightMetricBox(
    label: String,
    value: String,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    Column(
        modifier = modifier
            .cadencePressScale()
            .clip(RoundedCornerShape(10.dp))
            .background(ext.tonalSurface)
            .padding(horizontal = CadenceSpacing.md, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colors.primary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(label, style = MaterialTheme.typography.caption, color = ext.subtleText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.subtitle1.tabular(), fontWeight = FontWeight.Bold, color = MaterialTheme.colors.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
