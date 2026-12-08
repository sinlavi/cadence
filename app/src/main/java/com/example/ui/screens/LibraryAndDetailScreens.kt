package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Card
import androidx.compose.material.Checkbox
import androidx.compose.material.Divider
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.minimumInteractiveComponentSize
import com.example.ui.icons.AppIcons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.model.CollectionSortOption
import com.example.core.model.HomeShortcutItem
import com.example.core.model.LibraryTabKey
import com.example.core.model.PlayShuffleFabAction
import com.example.core.model.PlayShuffleFabPage
import com.example.core.model.SearchFabAction
import com.example.core.model.SmartField
import com.example.core.model.SmartViewCategory
import com.example.core.model.SortDirection
import com.example.core.util.TextNormalizer
import com.example.data.db.AlbumSummary
import com.example.data.db.ArtistSummary
import com.example.data.db.FolderSummary
import com.example.data.db.GenreSummary
import com.example.data.db.PlaylistCoverTuple
import com.example.data.db.PlaylistWithCount
import com.example.data.db.SmartPlaylistEntity
import com.example.data.db.TrackEntity
import com.example.data.db.YearSummary
import com.example.data.preferences.ScreenSortPreference
import com.example.ui.components.ArtistCardGridItem
import com.example.ui.components.ArtistRowItem
import com.example.ui.components.ArtworkKind
import com.example.ui.components.BatchActionBarOverlayConfig
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceAlbumCard
import com.example.ui.components.CadenceContextualHintBanner
import com.example.ui.components.CadenceInlineSearchBar
import com.example.ui.components.CadencePullRefreshBox
import com.example.ui.components.CadenceTopTabStrip
import com.example.ui.components.CollectionBatchActionBar
import com.example.ui.components.CollectionListRow
import com.example.ui.components.CollectionSheetTarget
import com.example.ui.components.DragReorderHandle
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FastScrollLazyListOverlay
import com.example.ui.components.LibraryTabBarEditorDialog
import com.example.ui.components.LocalBatchActionTools
import com.example.ui.components.LocalDisplayTextPrefs
import com.example.ui.components.LocalGesturePrefs
import com.example.ui.components.PlayShuffleEditableFab
import com.example.ui.components.PlaylistCollageArtwork
import com.example.ui.components.RegisterBatchActionBarOverlay
import com.example.ui.components.ScreenFooterShortcutsSection
import com.example.ui.components.SearchFilterEditableFab
import com.example.ui.components.SelectAllMiniFab
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.SortAndFilterDialog
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackCardGridItem
import com.example.ui.components.TrackListItem
import com.example.ui.components.cadenceAnimateGridItem
import com.example.ui.components.cadenceAnimateItem
import com.example.ui.components.cadenceDoubleTapHeaderToTop
import com.example.ui.components.cadencePinchGridColumns
import com.example.ui.components.cadencePressScale
import com.example.ui.components.cadenceSpringBackFocusZoom
import com.example.ui.components.cleanUiTag
import com.example.ui.components.dragReorderItem
import com.example.ui.components.rememberAvailableStorageBytes
import com.example.ui.components.rememberDragReorderListState
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs

private fun LibraryTabKey.toSmartField(): SmartField = when (this) {
    LibraryTabKey.SONGS -> SmartField.TITLE
    LibraryTabKey.ALBUMS -> SmartField.ALBUM
    LibraryTabKey.ARTISTS -> SmartField.ARTIST
    LibraryTabKey.ALBUM_ARTISTS -> SmartField.ALBUM_ARTIST
    LibraryTabKey.COMPOSERS -> SmartField.COMPOSER
    LibraryTabKey.FOLDERS -> SmartField.FOLDER_PATH
    LibraryTabKey.GENRES -> SmartField.GENRE
    LibraryTabKey.YEARS -> SmartField.YEAR
    LibraryTabKey.PLAYLISTS, LibraryTabKey.BOOKMARKS, LibraryTabKey.TOOLS, LibraryTabKey.COLLECTIONS -> SmartField.TITLE
}

internal fun smartViewHeroIcon(category: SmartViewCategory): ImageVector = when (category) {
    SmartViewCategory.RECENTLY_ADDED -> AppIcons.LibraryAddCheck
    SmartViewCategory.RECENTLY_PLAYED -> AppIcons.History
    SmartViewCategory.MOST_PLAYED -> AppIcons.TrendingUp
    SmartViewCategory.LEAST_PLAYED,
    SmartViewCategory.FREQUENTLY_SKIPPED -> AppIcons.FilterList
    SmartViewCategory.FAVORITES -> AppIcons.MusicNote
    SmartViewCategory.UNRATED -> AppIcons.Label
    SmartViewCategory.MISSING_ARTWORK -> AppIcons.Image
    SmartViewCategory.MISSING_LYRICS -> AppIcons.Lyrics
    SmartViewCategory.MISSING_METADATA -> AppIcons.AutoFixHigh
    SmartViewCategory.DUPLICATES -> AppIcons.ContentCopy
    SmartViewCategory.LONGEST,
    SmartViewCategory.SHORTEST -> AppIcons.Timer
    SmartViewCategory.HI_RES_LOSSLESS -> AppIcons.HighQuality
    SmartViewCategory.SUSPICIOUS_DURATION -> AppIcons.Build
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(
    viewModel: MainViewModel,
    selectedTab: LibraryTabKey = LibraryTabKey.SONGS,
    initialSmartView: SmartViewCategory? = null,
    onTabSelected: (LibraryTabKey) -> Unit = {},
    onOpenAlbum: (AlbumSummary) -> Unit,
    onOpenArtist: (String, Boolean) -> Unit,
    onOpenGenre: (String) -> Unit,
    onOpenFolder: (FolderSummary) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onOpenSmartPlaylist: (Long) -> Unit,
    onOpenSmartView: (SmartViewCategory) -> Unit,
    onOpenYear: (Int) -> Unit,
    onOpenBatchTagEditor: (List<Long>) -> Unit,
    onAddTracksToPlaylist: (List<Long>) -> Unit,
    onTrackMore: (TrackEntity) -> Unit,
    onCollectionMore: (CollectionSheetTarget) -> Unit,
    onPlaylistMore: (PlaylistWithCount) -> Unit,
    onSmartPlaylistMore: (SmartPlaylistEntity) -> Unit,
    onOpenSmartSearch: (SmartField) -> Unit = {},
    onOpenShortcut: ((HomeShortcutItem) -> Unit)? = null,
    onOpenScanSettings: () -> Unit = {},
    onOpenDeduplicator: () -> Unit = {},
    onOpenTagFixer: () -> Unit = {},
    onOpenLyricFetcher: () -> Unit = {},
    onOpenVocalRemover: () -> Unit = {},
    onOpenTrimmer: () -> Unit = {},
    onOpenMerger: () -> Unit = {},
    onOpenWhiteNoise: () -> Unit = {},
    onOpenEqualizer: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenToolsSmartSearch: () -> Unit = { onOpenSmartSearch(SmartField.TITLE) }
) {
    val scope = rememberCoroutineScope()
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isLibraryRefreshing.collectAsStateWithLifecycle()
    val libraryStats by viewModel.libraryStats.collectAsStateWithLifecycle()
    val noTracksIndexed = (libraryStats?.totalTracks ?: 0) == 0

    val tabs = remember(settings.libraryTabOrder, settings.hiddenLibraryTabs) {
        settings.libraryTabOrder
            .filter { it !in settings.hiddenLibraryTabs }
            .ifEmpty { listOf(LibraryTabKey.SONGS) }
    }
    LaunchedEffect(tabs, selectedTab) {
        if (selectedTab !in tabs) {
            onTabSelected(tabs.first())
        }
    }
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0).coerceAtMost((tabs.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = selectedIndex) { tabs.size }

    var filterQuery by rememberSaveable(selectedTab) { mutableStateOf("") }
    var showSortDialog by remember { mutableStateOf(false) }
    var showTabEditor by remember { mutableStateOf(false) }
    val albumsGridMode = settings.albumsGridMode
    val artistsGridMode = settings.artistsGridMode
    val albumArtistsGridMode = settings.albumArtistsGridMode
    val composersGridMode = settings.composersGridMode
    var activeSmartView by remember { mutableStateOf(initialSmartView) }

    LaunchedEffect(initialSmartView) {
        if (initialSmartView != null) {
            activeSmartView = initialSmartView
        }
    }

    var selectedTrackIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var selectedCollectionKeys by remember { mutableStateOf<Set<String>>(emptySet()) }

    val tgTabEasing = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
    suspend fun switchPagerTabSmooth(targetIdx: Int) {
        if (targetIdx !in 0 until tabs.size) return
        if (ext.config.reducedMotion || ext.isLiteSpeed) {
            pagerState.scrollToPage(targetIdx)
        } else {
            val cur = pagerState.currentPage
            if (abs(cur - targetIdx) > 1) {
                val near = if (targetIdx > cur) targetIdx - 1 else targetIdx + 1
                pagerState.scrollToPage(near)
            }
            pagerState.animateScrollToPage(
                page = targetIdx,
                animationSpec = tween(durationMillis = 175, easing = tgTabEasing)
            )
        }
    }

    LaunchedEffect(selectedIndex, tabs.size) {
        if (selectedIndex in 0 until tabs.size && pagerState.currentPage != selectedIndex) {
            selectedTrackIds = emptySet()
            selectedCollectionKeys = emptySet()
            if (tabs[selectedIndex] != LibraryTabKey.COLLECTIONS) {
                activeSmartView = null
            }
            switchPagerTabSmooth(selectedIndex)
        }
    }

    LaunchedEffect(pagerState, tabs) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                val pageTab = tabs.getOrNull(page) ?: return@collect
                if (pageTab != selectedTab) {
                    selectedTrackIds = emptySet()
                    selectedCollectionKeys = emptySet()
                    activeSmartView = null
                    onTabSelected(pageTab)
                }
            }
    }

    val screenKey = "lib_${selectedTab.name}"
    val sortPref = settings.screenSortPrefs[screenKey] ?: ScreenSortPreference()

    fun isTabWarm(tab: LibraryTabKey): Boolean {
        if (selectedTab == tab) return true
        val idx = tabs.indexOf(tab)
        if (idx < 0) return false
        val range = if (ext.isLiteSpeed) 0 else 1
        return abs(pagerState.currentPage - idx) <= range
    }

    val warmSongs = isTabWarm(LibraryTabKey.SONGS) || selectedTrackIds.isNotEmpty()
    val warmAlbums = isTabWarm(LibraryTabKey.ALBUMS)
    val warmArtists = isTabWarm(LibraryTabKey.ARTISTS)
    val warmAlbumArtists = isTabWarm(LibraryTabKey.ALBUM_ARTISTS)
    val warmGenres = isTabWarm(LibraryTabKey.GENRES)
    val warmComposers = isTabWarm(LibraryTabKey.COMPOSERS)
    val warmYears = isTabWarm(LibraryTabKey.YEARS)
    val warmFolders = isTabWarm(LibraryTabKey.FOLDERS)
    val warmCollections = isTabWarm(LibraryTabKey.COLLECTIONS)

    val songs by remember(screenKey, warmSongs) {
        if (warmSongs) viewModel.observeTracksForScreen(screenKey)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val smartViewResultsMap by remember(warmCollections, warmSongs) {
        if (warmCollections || warmSongs) viewModel.smartViewResults
        else kotlinx.coroutines.flow.flowOf(emptyMap())
    }.collectAsStateWithLifecycle(initialValue = emptyMap())
    val freeStorageBytes = rememberAvailableStorageBytes()
    val isLowStorage = freeStorageBytes in 1L until (2L * 1024L * 1024L * 1024L)
    val dupTracksCount = smartViewResultsMap[SmartViewCategory.DUPLICATES].orEmpty().size
    val missingMetaCount = smartViewResultsMap[SmartViewCategory.MISSING_METADATA].orEmpty().size
    val missingLyricsCount = smartViewResultsMap[SmartViewCategory.MISSING_LYRICS].orEmpty().size
    val albums by remember(warmAlbums) {
        if (warmAlbums) viewModel.albums else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val artists by remember(warmArtists) {
        if (warmArtists) viewModel.artists else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val albumArtists by remember(warmAlbumArtists) {
        if (warmAlbumArtists) viewModel.albumArtists else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val genres by remember(warmGenres) {
        if (warmGenres) viewModel.genres else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val composers by remember(warmComposers) {
        if (warmComposers) viewModel.composers else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val years by remember(warmYears) {
        if (warmYears) viewModel.years else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val folders by remember(warmFolders) {
        if (warmFolders) viewModel.folders else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val smartViewTracks by remember(activeSmartView) {
        activeSmartView?.let { viewModel.observeSmartViewCategory(it) }
            ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val normFilter = remember(filterQuery) { TextNormalizer.normalizeForSearch(filterQuery.trim()) }
    val filterTokens = remember(normFilter) { TextNormalizer.splitSearchTokens(normFilter) }
    val (albumsSort, albumsSortDir) = settings.effectiveCollectionSort("lib_ALBUMS", CollectionSortOption.NAME_ASC)
    val (artistsSort, artistsSortDir) = settings.effectiveCollectionSort("lib_ARTISTS", CollectionSortOption.NAME_ASC)
    val (albumArtistsSort, albumArtistsSortDir) = settings.effectiveCollectionSort("lib_ALBUM_ARTISTS", CollectionSortOption.NAME_ASC)
    val (composersSort, composersSortDir) = settings.effectiveCollectionSort("lib_COMPOSERS", CollectionSortOption.NAME_ASC)
    val (foldersSort, foldersSortDir) = settings.effectiveCollectionSort("lib_FOLDERS", CollectionSortOption.NAME_ASC)
    val (genresSort, genresSortDir) = settings.effectiveCollectionSort("lib_GENRES", CollectionSortOption.NAME_ASC)
    val (yearsSort, yearsSortDir) = settings.effectiveCollectionSort("lib_YEARS", CollectionSortOption.YEAR_DESC)

    val filteredSongs = remember(songs, filterTokens) {
        if (filterTokens.isEmpty()) {
            songs
        } else {
            songs.filter {
                val hay = it.normalizedSearch.ifBlank {
                    TextNormalizer.normalizeForSearch("${it.title} ${it.artist} ${it.album}")
                }
                TextNormalizer.matchesAllSearchTokens(hay, filterTokens)
            }
        }
    }
    val indexedAlbums = remember(albums) {
        albums.map { it to TextNormalizer.normalizeForSearch("${it.album} ${it.albumArtist}") }
    }
    val indexedArtists = remember(artists) {
        artists.map { it to TextNormalizer.normalizeForSearch(it.artist) }
    }
    val indexedAlbumArtists = remember(albumArtists) {
        albumArtists.map { it to TextNormalizer.normalizeForSearch(it.artist) }
    }
    val indexedGenres = remember(genres) {
        genres.map { it to TextNormalizer.normalizeForSearch(it.genre) }
    }
    val indexedComposers = remember(composers) {
        composers.map { it to TextNormalizer.normalizeForSearch(it.artist) }
    }
    val indexedFolders = remember(folders) {
        folders.map { it to TextNormalizer.normalizeForSearch("${it.folderName} ${it.folderPath}") }
    }
    val indexedSmartViews = remember {
        SmartViewCategory.entries.map { it to TextNormalizer.normalizeForSearch("${it.label} ${it.description}") }
    }

    val filteredAlbums = remember(albums, indexedAlbums, filterTokens, albumsSort, albumsSortDir) {
        val base = if (filterTokens.isEmpty()) {
            albums
        } else {
            indexedAlbums.mapNotNull { (item, key) -> if (TextNormalizer.matchesAllSearchTokens(key, filterTokens)) item else null }
        }
        val cmp: Comparator<AlbumSummary> = when (albumsSort.canonical()) {
            CollectionSortOption.TRACK_COUNT_DESC -> compareBy<AlbumSummary> { it.trackCount }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.album }
            CollectionSortOption.DURATION_DESC -> compareBy<AlbumSummary> { it.totalDurationMs }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.album }
            CollectionSortOption.YEAR_DESC -> compareBy<AlbumSummary> { it.year }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.album }
            else -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.album }
        }
        if (albumsSortDir == SortDirection.DESC) base.sortedWith(cmp.reversed()) else base.sortedWith(cmp)
    }
    val filteredArtists = remember(artists, indexedArtists, filterTokens, artistsSort, artistsSortDir) {
        val base = if (filterTokens.isEmpty()) {
            artists
        } else {
            indexedArtists.mapNotNull { (item, key) -> if (TextNormalizer.matchesAllSearchTokens(key, filterTokens)) item else null }
        }
        sortArtists(base, artistsSort, artistsSortDir)
    }
    val filteredAlbumArtists = remember(albumArtists, indexedAlbumArtists, filterTokens, albumArtistsSort, albumArtistsSortDir) {
        val base = if (filterTokens.isEmpty()) {
            albumArtists
        } else {
            indexedAlbumArtists.mapNotNull { (item, key) -> if (TextNormalizer.matchesAllSearchTokens(key, filterTokens)) item else null }
        }
        sortArtists(base, albumArtistsSort, albumArtistsSortDir)
    }
    val filteredGenres = remember(genres, indexedGenres, filterTokens, genresSort, genresSortDir) {
        val base = if (filterTokens.isEmpty()) {
            genres
        } else {
            indexedGenres.mapNotNull { (item, key) -> if (TextNormalizer.matchesAllSearchTokens(key, filterTokens)) item else null }
        }
        val cmp: Comparator<GenreSummary> = when (genresSort.canonical()) {
            CollectionSortOption.TRACK_COUNT_DESC -> compareBy<GenreSummary> { it.trackCount }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.genre }
            CollectionSortOption.DURATION_DESC, CollectionSortOption.YEAR_DESC -> compareBy<GenreSummary> { it.totalDurationMs }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.genre }
            else -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.genre }
        }
        if (genresSortDir == SortDirection.DESC) base.sortedWith(cmp.reversed()) else base.sortedWith(cmp)
    }
    val filteredComposers = remember(composers, indexedComposers, filterTokens, composersSort, composersSortDir) {
        val base = if (filterTokens.isEmpty()) {
            composers
        } else {
            indexedComposers.mapNotNull { (item, key) -> if (TextNormalizer.matchesAllSearchTokens(key, filterTokens)) item else null }
        }
        sortArtists(base, composersSort, composersSortDir)
    }
    val filteredYears = remember(years, filterTokens, yearsSort, yearsSortDir) {
        val base = if (filterTokens.isEmpty()) years else years.filter {
            val y = it.year.toString()
            TextNormalizer.matchesAllSearchTokens(y, filterTokens)
        }
        val cmp: Comparator<YearSummary> = when (yearsSort.canonical()) {
            CollectionSortOption.TRACK_COUNT_DESC, CollectionSortOption.DURATION_DESC -> compareBy<YearSummary> { it.trackCount }.thenBy { it.year }
            else -> compareBy { it.year }
        }
        if (yearsSortDir == SortDirection.DESC) base.sortedWith(cmp.reversed()) else base.sortedWith(cmp)
    }
    val filteredFolders = remember(folders, indexedFolders, filterTokens, foldersSort, foldersSortDir) {
        val base = if (filterTokens.isEmpty()) {
            folders
        } else {
            indexedFolders.mapNotNull { (item, key) -> if (TextNormalizer.matchesAllSearchTokens(key, filterTokens)) item else null }
        }
        val cmp: Comparator<FolderSummary> = when (foldersSort.canonical()) {
            CollectionSortOption.TRACK_COUNT_DESC -> compareBy<FolderSummary> { it.trackCount }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.folderName }
            CollectionSortOption.DURATION_DESC, CollectionSortOption.YEAR_DESC -> compareBy<FolderSummary> { it.totalDurationMs }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.folderName }
            else -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.folderName }
        }
        if (foldersSortDir == SortDirection.DESC) base.sortedWith(cmp.reversed()) else base.sortedWith(cmp)
    }
    val filteredSmartViews = remember(indexedSmartViews, filterTokens) {
        if (filterTokens.isEmpty()) {
            SmartViewCategory.entries
        } else {
            indexedSmartViews.mapNotNull { (item, key) -> if (TextNormalizer.matchesAllSearchTokens(key, filterTokens)) item else null }
        }
    }
    val filteredSmartViewTracks = remember(smartViewTracks, filterTokens) {
        if (filterTokens.isEmpty()) smartViewTracks else smartViewTracks.filter {
            val hay = it.normalizedSearch.ifBlank {
                TextNormalizer.normalizeForSearch("${it.title} ${it.artist} ${it.album}")
            }
            TextNormalizer.matchesAllSearchTokens(hay, filterTokens)
        }
    }

    BackHandler(enabled = selectedTrackIds.isNotEmpty() || selectedCollectionKeys.isNotEmpty() || activeSmartView != null) {
        when {
            selectedTrackIds.isNotEmpty() -> selectedTrackIds = emptySet()
            selectedCollectionKeys.isNotEmpty() -> selectedCollectionKeys = emptySet()
            activeSmartView != null -> activeSmartView = null
        }
    }

    if (showSortDialog) {
        SortAndFilterDialog(
            current = sortPref,
            onApply = { viewModel.updateScreenSort(screenKey, it) },
            onDismiss = { showSortDialog = false }
        )
    }

    if (showTabEditor) {
        LibraryTabBarEditorDialog(
            tabOrder = settings.libraryTabOrder,
            hiddenTabs = settings.hiddenLibraryTabs,
            onMoveUp = { tab -> viewModel.moveLibraryTab(tab, -1, visibleOnly = false) },
            onMoveDown = { tab -> viewModel.moveLibraryTab(tab, 1, visibleOnly = false) },
            onToggleVisibility = { tab, show -> viewModel.toggleLibraryTabVisibility(tab, show) },
            onResetDefaults = { viewModel.resetDefaultLibraryTabs() },
            onDismiss = { showTabEditor = false }
        )
    }

    suspend fun resolveSelectedCollectionTracks(): List<TrackEntity> {
        val list = mutableListOf<TrackEntity>()
        when (selectedTab) {
            LibraryTabKey.ALBUMS -> filteredAlbums.filter { "${it.album}::${it.albumArtist}" in selectedCollectionKeys }
                .forEach { list.addAll(viewModel.getTracksForAlbum(it.album, it.albumArtist)) }
            LibraryTabKey.ARTISTS -> filteredArtists.filter { it.artist in selectedCollectionKeys }
                .forEach { list.addAll(viewModel.getTracksForArtist(it.artist, false)) }
            LibraryTabKey.ALBUM_ARTISTS -> filteredAlbumArtists.filter { it.artist in selectedCollectionKeys }
                .forEach { list.addAll(viewModel.getTracksForArtist(it.artist, true)) }
            LibraryTabKey.COMPOSERS -> filteredComposers.filter { it.artist in selectedCollectionKeys }
                .forEach { list.addAll(viewModel.getTracksForArtist(it.artist, false)) }
            LibraryTabKey.GENRES -> filteredGenres.filter { it.genre in selectedCollectionKeys }
                .forEach { list.addAll(viewModel.getTracksForGenre(it.genre)) }
            LibraryTabKey.YEARS -> filteredYears.filter { it.year.toString() in selectedCollectionKeys }
                .forEach { list.addAll(viewModel.getTracksForYear(it.year)) }
            LibraryTabKey.FOLDERS -> filteredFolders.filter { it.folderPath in selectedCollectionKeys }
                .forEach { list.addAll(viewModel.getTracksForFolder(it.folderPath)) }
            else -> Unit
        }
        return list.distinctBy { it.id }
    }

    val batchTools = LocalBatchActionTools.current
    val activeTrackList = if (selectedTab == LibraryTabKey.COLLECTIONS && activeSmartView != null) {
        filteredSmartViewTracks
    } else {
        filteredSongs
    }
    val allCollectionKeysForTab = remember(
        selectedTab,
        filteredAlbums,
        filteredArtists,
        filteredAlbumArtists,
        filteredComposers,
        filteredGenres,
        filteredYears,
        filteredFolders
    ) {
        when (selectedTab) {
            LibraryTabKey.ALBUMS -> filteredAlbums.map { "${it.album}::${it.albumArtist}" }
            LibraryTabKey.ARTISTS -> filteredArtists.map { it.artist }
            LibraryTabKey.ALBUM_ARTISTS -> filteredAlbumArtists.map { it.artist }
            LibraryTabKey.COMPOSERS -> filteredComposers.map { it.artist }
            LibraryTabKey.GENRES -> filteredGenres.map { it.genre }
            LibraryTabKey.YEARS -> filteredYears.map { it.year.toString() }
            LibraryTabKey.FOLDERS -> filteredFolders.map { it.folderPath }
            else -> emptyList()
        }
    }

    val libraryBatchConfig = when {
        selectedTrackIds.isNotEmpty() -> {
            val chosenTracks = activeTrackList.filter { it.id in selectedTrackIds }
            BatchActionBarOverlayConfig(
                key = "library_screen",
                selectedCount = selectedTrackIds.size,
                onCancel = { selectedTrackIds = emptySet() },
                onSelectAll = { selectedTrackIds = activeTrackList.map { it.id }.toSet() },
                onInvertSelection = {
                    selectedTrackIds = activeTrackList.filter { it.id !in selectedTrackIds }.map { it.id }.toSet()
                },
                onPlayNow = {
                    if (chosenTracks.isNotEmpty()) viewModel.container.playerConnection.playTracks(chosenTracks, 0)
                    selectedTrackIds = emptySet()
                },
                onPlayNext = {
                    viewModel.container.playerConnection.addPlayNext(chosenTracks)
                    viewModel.showMessage("Queued ${chosenTracks.size} track(s) next.")
                    selectedTrackIds = emptySet()
                },
                onAddToQueue = {
                    viewModel.container.playerConnection.addToEnd(chosenTracks)
                    viewModel.showMessage("Added ${chosenTracks.size} track(s) to queue.")
                    selectedTrackIds = emptySet()
                },
                onAddToPlaylist = {
                    onAddTracksToPlaylist(selectedTrackIds.toList())
                    selectedTrackIds = emptySet()
                },
                onToggleFavorite = batchTools?.let { tools ->
                    {
                        if (chosenTracks.isNotEmpty()) tools.onToggleFavoriteBatch(chosenTracks)
                        selectedTrackIds = emptySet()
                    }
                },
                onBatchTagEdit = {
                    onOpenBatchTagEditor(selectedTrackIds.toList())
                    selectedTrackIds = emptySet()
                },
                onTrimSelected = if (batchTools != null && selectedTrackIds.size == 1) {
                    {
                        val id = selectedTrackIds.first()
                        selectedTrackIds = emptySet()
                        batchTools.onOpenTrimmer(id)
                    }
                } else null,
                onMergeSelected = if (batchTools != null && chosenTracks.size >= 2) {
                    {
                        val ids = chosenTracks.map { it.id }
                        selectedTrackIds = emptySet()
                        batchTools.onOpenMerger(ids)
                    }
                } else null,
                onExportM3u = batchTools?.let { tools ->
                    {
                        if (chosenTracks.isNotEmpty()) tools.onExportM3u8("cadence_library_selection.m3u8", chosenTracks)
                        selectedTrackIds = emptySet()
                    }
                },
                onShareTracklistText = batchTools?.let { tools ->
                    {
                        if (chosenTracks.isNotEmpty()) tools.onShareTracklistText(chosenTracks)
                        selectedTrackIds = emptySet()
                    }
                },
                onShare = {
                    viewModel.shareTracks(chosenTracks)
                    selectedTrackIds = emptySet()
                },
                onDelete = if (batchTools != null && chosenTracks.isNotEmpty()) {
                    {
                        batchTools.onRequestDeleteTracks(chosenTracks) {
                            selectedTrackIds = emptySet()
                        }
                    }
                } else null,
                showSelectAll = true
            )
        }
        selectedCollectionKeys.isNotEmpty() -> {
            BatchActionBarOverlayConfig(
                key = "library_screen",
                selectedCount = selectedCollectionKeys.size,
                onCancel = { selectedCollectionKeys = emptySet() },
                onSelectAll = { selectedCollectionKeys = allCollectionKeysForTab.toSet() },
                onInvertSelection = {
                    selectedCollectionKeys = allCollectionKeysForTab.filter { it !in selectedCollectionKeys }.toSet()
                },
                onPlayNow = {
                    scope.launch {
                        val tracks = resolveSelectedCollectionTracks()
                        if (tracks.isNotEmpty()) viewModel.container.playerConnection.playTracks(tracks, 0)
                        selectedCollectionKeys = emptySet()
                    }
                },
                onPlayNext = {
                    scope.launch {
                        val tracks = resolveSelectedCollectionTracks()
                        if (tracks.isNotEmpty()) {
                            viewModel.container.playerConnection.addPlayNext(tracks)
                            viewModel.showMessage("Queued ${tracks.size} track(s) next.")
                        }
                        selectedCollectionKeys = emptySet()
                    }
                },
                onAddToQueue = {
                    scope.launch {
                        val tracks = resolveSelectedCollectionTracks()
                        if (tracks.isNotEmpty()) {
                            viewModel.container.playerConnection.addToEnd(tracks)
                            viewModel.showMessage("Added ${tracks.size} track(s) to queue.")
                        }
                        selectedCollectionKeys = emptySet()
                    }
                },
                onAddToPlaylist = {
                    scope.launch {
                        val tracks = resolveSelectedCollectionTracks()
                        if (tracks.isNotEmpty()) onAddTracksToPlaylist(tracks.map { it.id })
                        selectedCollectionKeys = emptySet()
                    }
                },
                onToggleFavorite = batchTools?.let { tools ->
                    {
                        scope.launch {
                            val tracks = resolveSelectedCollectionTracks()
                            if (tracks.isNotEmpty()) tools.onToggleFavoriteBatch(tracks)
                            selectedCollectionKeys = emptySet()
                        }
                    }
                },
                onBatchTagEdit = {
                    scope.launch {
                        val tracks = resolveSelectedCollectionTracks()
                        if (tracks.isNotEmpty()) onOpenBatchTagEditor(tracks.map { it.id })
                        selectedCollectionKeys = emptySet()
                    }
                },
                onMergeSelected = batchTools?.let { tools ->
                    {
                        scope.launch {
                            val tracks = resolveSelectedCollectionTracks()
                            selectedCollectionKeys = emptySet()
                            when {
                                tracks.size >= 2 -> tools.onOpenMerger(tracks.map { it.id })
                                tracks.size == 1 -> tools.onOpenTrimmer(tracks.first().id)
                                else -> viewModel.showMessage("Select at least 2 tracks to merge.")
                            }
                        }
                    }
                },
                onExportM3u = batchTools?.let { tools ->
                    {
                        scope.launch {
                            val tracks = resolveSelectedCollectionTracks()
                            if (tracks.isNotEmpty()) tools.onExportM3u8("cadence_${selectedTab.name.lowercase()}.m3u8", tracks)
                            selectedCollectionKeys = emptySet()
                        }
                    }
                },
                onShareTracklistText = batchTools?.let { tools ->
                    {
                        scope.launch {
                            val tracks = resolveSelectedCollectionTracks()
                            if (tracks.isNotEmpty()) tools.onShareTracklistText(tracks)
                            selectedCollectionKeys = emptySet()
                        }
                    }
                },
                onShare = {
                    scope.launch {
                        val tracks = resolveSelectedCollectionTracks()
                        if (tracks.isNotEmpty()) viewModel.shareTracks(tracks)
                        selectedCollectionKeys = emptySet()
                    }
                },
                onDelete = batchTools?.let { tools ->
                    {
                        scope.launch {
                            val tracks = resolveSelectedCollectionTracks()
                            if (tracks.isNotEmpty()) {
                                tools.onRequestDeleteTracks(tracks) {
                                    selectedCollectionKeys = emptySet()
                                }
                            }
                        }
                    }
                },
                showSelectAll = true
            )
        }
        else -> null
    }
    RegisterBatchActionBarOverlay(ownerKey = "library_screen", config = libraryBatchConfig)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("library_screen")
    ) {

        CadenceTopTabStrip(
            tabs = tabs,
            selectedTab = selectedTab,
            pagerState = pagerState,
            tagPrefix = "lib_tab_",
            onSelectTab = { tab ->
                val idx = tabs.indexOf(tab)
                selectedTrackIds = emptySet()
                selectedCollectionKeys = emptySet()
                activeSmartView = null
                onTabSelected(tab)
                if (idx >= 0) {
                    scope.launch {
                        switchPagerTabSmooth(idx)
                    }
                }
            },
            onMoveLeft = { tab -> viewModel.moveLibraryTab(tab, -1, visibleOnly = true) },
            onMoveRight = { tab -> viewModel.moveLibraryTab(tab, 1, visibleOnly = true) },
            onHideTab = { tab ->
                val wasSelected = tab == selectedTab
                viewModel.toggleLibraryTabVisibility(tab, false)
                if (wasSelected) {
                    tabs.firstOrNull { it != tab }?.let(onTabSelected)
                }
            },
            onOpenTabEditor = { showTabEditor = true },
            onResetTabs = { viewModel.resetDefaultLibraryTabs() }
        )

        if (selectedTab != LibraryTabKey.BOOKMARKS && selectedTab != LibraryTabKey.TOOLS) {
            val searchPlaceholder = when (selectedTab) {
                LibraryTabKey.SONGS -> "Filter songs, artists, albums..."
                LibraryTabKey.ALBUMS -> "Filter albums or album artists..."
                LibraryTabKey.ARTISTS -> "Filter artists..."
                LibraryTabKey.PLAYLISTS -> "Filter playlists or smart rules..."
                LibraryTabKey.BOOKMARKS -> "Search bookmarks..."
                LibraryTabKey.TOOLS -> "Filter tools..."
                LibraryTabKey.FOLDERS -> "Filter music folders..."
                LibraryTabKey.ALBUM_ARTISTS -> "Filter album artists..."
                LibraryTabKey.GENRES -> "Filter genres..."
                LibraryTabKey.COMPOSERS -> "Filter composers..."
                LibraryTabKey.YEARS -> "Filter release years..."
                LibraryTabKey.COLLECTIONS -> if (activeSmartView != null) "Filter ${activeSmartView!!.label}..." else "Filter smart views..."
            }
            CadenceInlineSearchBar(
                query = filterQuery,
                onQueryChange = { filterQuery = it },
                placeholder = searchPlaceholder
            )
        }

        val gesturePrefs = LocalGesturePrefs.current
        var playlistsTabFabVisible by remember { mutableStateOf(false) }
        var playlistsSelectionActive by remember { mutableStateOf(false) }
        val showLibrarySearchFab = settings.searchSmartFabAction != SearchFabAction.HIDDEN &&
            selectedTab != LibraryTabKey.BOOKMARKS &&
            selectedTab != LibraryTabKey.TOOLS

        val activeSelectableTrackIds = remember(selectedTab, activeSmartView, filteredSongs, filteredSmartViewTracks) {
            when {
                selectedTab == LibraryTabKey.SONGS -> filteredSongs.map { it.id }
                selectedTab == LibraryTabKey.COLLECTIONS && activeSmartView != null -> filteredSmartViewTracks.map { it.id }
                else -> emptyList()
            }
        }
        val activeSelectableCollectionKeys = allCollectionKeysForTab
        val isTrackSelectableTab = selectedTab == LibraryTabKey.SONGS ||
            (selectedTab == LibraryTabKey.COLLECTIONS && activeSmartView != null)
        val isCollectionSelectableTab = selectedTab in setOf(
            LibraryTabKey.ALBUMS,
            LibraryTabKey.ARTISTS,
            LibraryTabKey.ALBUM_ARTISTS,
            LibraryTabKey.COMPOSERS,
            LibraryTabKey.GENRES,
            LibraryTabKey.YEARS,
            LibraryTabKey.FOLDERS
        )
        val showLibrarySelectAllFab by remember(isTrackSelectableTab, isCollectionSelectableTab, activeSelectableTrackIds, activeSelectableCollectionKeys, selectedTrackIds, selectedCollectionKeys) {
            derivedStateOf {
                when {
                    isTrackSelectableTab -> activeSelectableTrackIds.isNotEmpty() || selectedTrackIds.isNotEmpty()
                    isCollectionSelectableTab -> activeSelectableCollectionKeys.isNotEmpty() || selectedCollectionKeys.isNotEmpty()
                    else -> false
                }
            }
        }
        val libraryAllSelected by remember(isTrackSelectableTab, isCollectionSelectableTab, activeSelectableTrackIds, activeSelectableCollectionKeys, selectedTrackIds, selectedCollectionKeys) {
            derivedStateOf {
                when {
                    isTrackSelectableTab -> activeSelectableTrackIds.isNotEmpty() &&
                        selectedTrackIds.size >= activeSelectableTrackIds.size &&
                        activeSelectableTrackIds.all { it in selectedTrackIds }
                    isCollectionSelectableTab -> activeSelectableCollectionKeys.isNotEmpty() &&
                        selectedCollectionKeys.size >= activeSelectableCollectionKeys.size &&
                        activeSelectableCollectionKeys.all { it in selectedCollectionKeys }
                    else -> false
                }
            }
        }
        val fabOverlayBottomPad = when {
            showLibrarySearchFab && showLibrarySelectAllFab -> 144.dp
            showLibrarySearchFab -> 96.dp
            showLibrarySelectAllFab -> 80.dp
            else -> 0.dp
        }
        val listFabBottomPad = if (fabOverlayBottomPad > 0.dp) fabOverlayBottomPad else CadenceSpacing.xl
        val gridFabBottomPad = if (fabOverlayBottomPad > 0.dp) fabOverlayBottomPad else hPad

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = if (ext.isLiteSpeed) 0 else 1,
            userScrollEnabled = gesturePrefs.swipeLibraryTabs,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            when (tabs[page]) {
                LibraryTabKey.SONGS -> {
                    val songsListState = rememberLazyListState()
                    val songsGridState = rememberLazyGridState()
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .cadenceDoubleTapHeaderToTop(
                                    enabled = gesturePrefs.doubleTapHeaderScrollTop,
                                    hapticFeedback = gesturePrefs.hapticFeedback,
                                    onDoubleTapToTop = {
                                        scope.launch {
                                            val snap = ext.isLiteSpeed || ext.config.reducedMotion
                                            if (settings.songsGridMode) {
                                                if (snap) songsGridState.scrollToItem(0) else songsGridState.animateScrollToItem(0)
                                            } else {
                                                if (snap) songsListState.scrollToItem(0) else songsListState.animateScrollToItem(0)
                                            }
                                        }
                                    }
                                )
                                .padding(start = hPad, end = CadenceSpacing.xs, top = CadenceSpacing.xs, bottom = CadenceSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${filteredSongs.size} tracks",
                                style = MaterialTheme.typography.caption.tabular(),
                                color = ext.subtleText,
                                modifier = Modifier.weight(1f)
                            )
                            if (sortPref.filter.isActive) {
                                Surface(color = ext.primaryContainer, shape = MaterialTheme.shapes.small) {
                                    Text(
                                        "Filtered",
                                        style = MaterialTheme.typography.overline,
                                        color = ext.onPrimaryContainer,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                            }
                            IconButton(
                                onClick = { showSortDialog = true },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("songs_sort_button")
                            ) {
                                Icon(AppIcons.Sort, contentDescription = "Sort and Filter")
                            }
                            IconButton(
                                onClick = { viewModel.updateSettings { it.copy(songsGridMode = !it.songsGridMode) } },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("songs_view_toggle")
                            ) {
                                Icon(
                                    imageVector = if (settings.songsGridMode) AppIcons.ViewList else AppIcons.GridView,
                                    contentDescription = if (settings.songsGridMode) "Switch to List View" else "Switch to Grid View"
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (filteredSongs.isNotEmpty()) {
                                        viewModel.container.playerConnection.playTracks(filteredSongs.shuffled(), 0, shuffle = true)
                                    }
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(AppIcons.Shuffle, contentDescription = "Shuffle Songs")
                            }
                        }
                        Divider(color = ext.dividerColor)
                        if (filteredSongs.isNotEmpty()) {
                            when {
                                isLowStorage && dupTracksCount >= 2 && !settings.hasDismissedLowStorageDedupHint -> {
                                    CadenceContextualHintBanner(
                                        title = "Low Storage • $dupTracksCount Duplicate Tracks",
                                        message = "Free up device space by keeping the highest-quality copy in Deduplicator.",
                                        icon = AppIcons.ContentCopy,
                                        actionLabel = "DEDUPLICATOR",
                                        onAction = onOpenDeduplicator,
                                        onDismiss = {
                                            viewModel.updateSettings { it.copy(hasDismissedLowStorageDedupHint = true) }
                                        },
                                        horizontalPadding = hPad,
                                        bannerTag = "library_low_storage_dedup_hint_banner",
                                        actionTag = "library_low_storage_dedup_hint_action_btn",
                                        dismissTag = "library_low_storage_dedup_hint_dismiss_btn"
                                    )
                                }
                                dupTracksCount >= 4 && !settings.hasDismissedDuplicatesHint -> {
                                    CadenceContextualHintBanner(
                                        title = "$dupTracksCount Duplicate Tracks Detected",
                                        message = "Compare audio quality and remove redundant copies safely in Deduplicator.",
                                        icon = AppIcons.ContentCopy,
                                        actionLabel = "DEDUPLICATOR",
                                        onAction = onOpenDeduplicator,
                                        onDismiss = {
                                            viewModel.updateSettings { it.copy(hasDismissedDuplicatesHint = true) }
                                        },
                                        horizontalPadding = hPad,
                                        bannerTag = "library_duplicates_hint_banner",
                                        actionTag = "library_duplicates_hint_action_btn",
                                        dismissTag = "library_duplicates_hint_dismiss_btn"
                                    )
                                }
                                missingMetaCount >= 5 && !settings.hasDismissedMissingTagsHint -> {
                                    CadenceContextualHintBanner(
                                        title = "$missingMetaCount Tracks Need Tag Cleanup",
                                        message = "Fix missing artists, album metadata, and covers in bulk with Auto Tag Fixer.",
                                        icon = AppIcons.AutoFixHigh,
                                        actionLabel = "TAG FIXER",
                                        onAction = onOpenTagFixer,
                                        onDismiss = {
                                            viewModel.updateSettings { it.copy(hasDismissedMissingTagsHint = true) }
                                        },
                                        horizontalPadding = hPad,
                                        bannerTag = "library_missing_tags_hint_banner",
                                        actionTag = "library_missing_tags_hint_action_btn",
                                        dismissTag = "library_missing_tags_hint_dismiss_btn"
                                    )
                                }
                                missingLyricsCount >= 8 && !settings.hasDismissedMissingLyricsHint -> {
                                    CadenceContextualHintBanner(
                                        title = "$missingLyricsCount Songs Missing Lyrics",
                                        message = "Batch-download synced LRC and plain lyrics using Auto Lyric Fetcher.",
                                        icon = AppIcons.Lyrics,
                                        actionLabel = "LYRIC FETCHER",
                                        onAction = onOpenLyricFetcher,
                                        onDismiss = {
                                            viewModel.updateSettings { it.copy(hasDismissedMissingLyricsHint = true) }
                                        },
                                        horizontalPadding = hPad,
                                        bannerTag = "library_missing_lyrics_hint_banner",
                                        actionTag = "library_missing_lyrics_hint_action_btn",
                                        dismissTag = "library_missing_lyrics_hint_dismiss_btn"
                                    )
                                }
                            }
                        }
                        CadencePullRefreshBox(
                            isRefreshing = isRefreshing,
                            onRefresh = { viewModel.pullToScanLibrary() },
                            indicatorTag = "songs_pull_refresh",
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        ) {
                        if (filteredSongs.isEmpty()) {
                            val showScanSettingsAction = filterQuery.isBlank() && noTracksIndexed
                            EmptyStateView(
                                title = if (showScanSettingsAction) "No Tracks Indexed Yet" else "No Songs Found",
                                subtitle = when {
                                    filterQuery.isNotBlank() -> "No tracks match \"$filterQuery\"."
                                    showScanSettingsAction -> "Open Library & Scanner settings to choose folders or scan all device music."
                                    else -> "Scan your audio folders or clear active filters."
                                },
                                actionLabel = when {
                                    filterQuery.isNotBlank() -> "Clear Filter"
                                    showScanSettingsAction -> "Scan Device Music"
                                    else -> "Rescan"
                                },
                                onAction = {
                                    when {
                                        filterQuery.isNotBlank() -> filterQuery = ""
                                        showScanSettingsAction -> onOpenScanSettings()
                                        else -> viewModel.triggerLibraryScan()
                                    }
                                },
                                icon = AppIcons.MusicNote,
                                scrollable = true,
                                minHeight = 220.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (settings.songsGridMode) {
                            val songGridCols = if (settings.gridColumnCount > 0) {
                                GridCells.Fixed(settings.gridColumnCount)
                            } else {
                                GridCells.Adaptive(minSize = if (isCompact) 136.dp else 156.dp)
                            }
                            LazyVerticalGrid(
                                state = songsGridState,
                                columns = songGridCols,
                                contentPadding = PaddingValues(start = hPad, top = hPad, end = hPad, bottom = gridFabBottomPad),
                                verticalArrangement = Arrangement.spacedBy(if (isCompact) CadenceSpacing.sm else CadenceSpacing.md),
                                horizontalArrangement = Arrangement.spacedBy(if (isCompact) CadenceSpacing.sm else CadenceSpacing.md),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .cadencePinchGridColumns(
                                        enabled = gesturePrefs.pinchGridColumns,
                                        hapticEnabled = gesturePrefs.hapticFeedback,
                                        onStepColumns = { delta ->
                                            viewModel.updateSettings { s ->
                                                val base = if (s.gridColumnCount == 0) 2 else s.gridColumnCount
                                                s.copy(gridColumnCount = (base + delta).coerceIn(2, 4))
                                            }
                                        }
                                    )
                            ) {
                                itemsIndexed(filteredSongs, key = { _, t -> "lib_songg_${t.id}" }, contentType = { _, _ -> "track_grid" }) { idx, track ->
                                    val isSelected = track.id in selectedTrackIds
                                    TrackCardGridItem(
                                        track = track,
                                        isPlayingCurrent = playback.currentTrack?.id == track.id,
                                        isSelected = isSelected,
                                        selectionMode = selectedTrackIds.isNotEmpty(),
                                        onClick = {
                                            if (selectedTrackIds.isNotEmpty()) {
                                                selectedTrackIds = if (isSelected) selectedTrackIds - track.id else selectedTrackIds + track.id
                                            } else {
                                                viewModel.container.playerConnection.playTracks(filteredSongs, idx)
                                            }
                                        },
                                        onLongClick = {
                                            selectedTrackIds = if (isSelected) selectedTrackIds - track.id else selectedTrackIds + track.id
                                        },
                                        onMoreClick = { onTrackMore(track) },
                                        modifier = cadenceAnimateGridItem(!(ext.isLiteSpeed || ext.config.reducedMotion))
                                    )
                                }
                                if (onOpenShortcut != null) {
                                    item(span = { GridItemSpan(maxLineSpan) }, key = "songs_grid_shortcuts", contentType = "footer_shortcuts") {
                                        ScreenFooterShortcutsSection(viewModel = viewModel, onOpenShortcut = onOpenShortcut, horizontalPadding = 0.dp)
                                    }
                                }
                            }
                        } else {
                            Box(modifier = Modifier.fillMaxSize()) {
                                LazyColumn(
                                    state = songsListState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = listFabBottomPad)
                                ) {
                                    itemsIndexed(filteredSongs, key = { _, t -> "lib_song_${t.id}" }, contentType = { _, _ -> "track" }) { idx, track ->
                                        val isSelected = track.id in selectedTrackIds
                                        TrackListItem(
                                            track = track,
                                            isPlayingCurrent = playback.currentTrack?.id == track.id,
                                            isSelected = isSelected,
                                            selectionMode = selectedTrackIds.isNotEmpty(),
                                            onClick = {
                                                if (selectedTrackIds.isNotEmpty()) {
                                                    selectedTrackIds = if (isSelected) selectedTrackIds - track.id else selectedTrackIds + track.id
                                                } else {
                                                    viewModel.container.playerConnection.playTracks(filteredSongs, idx)
                                                }
                                            },
                                            onLongClick = {
                                                selectedTrackIds = if (isSelected) selectedTrackIds - track.id else selectedTrackIds + track.id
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
                                        item(key = "songs_list_shortcuts", contentType = "footer_shortcuts") {
                                            ScreenFooterShortcutsSection(viewModel = viewModel, onOpenShortcut = onOpenShortcut, horizontalPadding = hPad)
                                        }
                                    }
                                }
                                FastScrollLazyListOverlay(
                                    listState = songsListState,
                                    itemCount = filteredSongs.size,
                                    labelForIndex = { idx ->
                                        filteredSongs.getOrNull(idx)?.title?.firstOrNull()?.uppercaseChar()?.toString() ?: "#"
                                    }
                                )
                            }
                        }
                        }
                    }
                }

                LibraryTabKey.ALBUMS -> {
                    val albumsListState = rememberLazyListState()
                    val albumsGridState = rememberLazyGridState()
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .cadenceDoubleTapHeaderToTop(
                                    enabled = gesturePrefs.doubleTapHeaderScrollTop,
                                    hapticFeedback = gesturePrefs.hapticFeedback,
                                    onDoubleTapToTop = {
                                        scope.launch {
                                            val snap = ext.isLiteSpeed || ext.config.reducedMotion
                                            if (albumsGridMode) {
                                                if (snap) albumsGridState.scrollToItem(0) else albumsGridState.animateScrollToItem(0)
                                            } else {
                                                if (snap) albumsListState.scrollToItem(0) else albumsListState.animateScrollToItem(0)
                                            }
                                        }
                                    }
                                )
                                .padding(start = hPad, end = CadenceSpacing.xs, top = CadenceSpacing.xs, bottom = CadenceSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${filteredAlbums.size} albums",
                                style = MaterialTheme.typography.caption.tabular(),
                                color = ext.subtleText,
                                modifier = Modifier.weight(1f)
                            )
                            CollectionSortButton(
                                selected = albumsSort,
                                direction = albumsSortDir,
                                options = listOf(CollectionSortOption.NAME_ASC, CollectionSortOption.TRACK_COUNT_DESC, CollectionSortOption.DURATION_DESC, CollectionSortOption.YEAR_DESC),
                                contentDescription = "Sort Albums",
                                onSelectOption = { viewModel.updateCollectionSort("lib_ALBUMS", it) },
                                onSelectDirection = { viewModel.updateCollectionSortDirection("lib_ALBUMS", it) }
                            )
                            IconButton(
                                onClick = { viewModel.updateSettings { it.copy(albumsGridMode = !it.albumsGridMode) } },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("albums_view_toggle")
                            ) {
                                Icon(
                                    imageVector = if (albumsGridMode) AppIcons.ViewList else AppIcons.GridView,
                                    contentDescription = if (albumsGridMode) "Switch to List View" else "Switch to Grid View"
                                )
                            }
                        }
                        Divider(color = ext.dividerColor)
                        CadencePullRefreshBox(
                            isRefreshing = isRefreshing,
                            onRefresh = { viewModel.pullToScanLibrary() },
                            indicatorTag = "albums_pull_refresh",
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        ) {
                        if (filteredAlbums.isEmpty()) {
                            val showScanSettingsAction = filterQuery.isBlank() && noTracksIndexed
                            EmptyStateView(
                                title = if (showScanSettingsAction) "No Tracks Indexed Yet" else "No Albums",
                                subtitle = if (showScanSettingsAction) {
                                    "Open Library & Scanner settings to choose folders or scan all device music."
                                } else {
                                    "No matching indexed albums found."
                                },
                                actionLabel = if (showScanSettingsAction) "Scan Device Music" else null,
                                onAction = if (showScanSettingsAction) onOpenScanSettings else null,
                                icon = AppIcons.Album,
                                scrollable = true,
                                minHeight = 220.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (albumsGridMode) {
                            val albumGridCols = if (settings.gridColumnCount > 0) {
                                GridCells.Fixed(settings.gridColumnCount)
                            } else {
                                GridCells.Adaptive(minSize = if (isCompact) 136.dp else 156.dp)
                            }
                            LazyVerticalGrid(
                                state = albumsGridState,
                                columns = albumGridCols,
                                contentPadding = PaddingValues(start = hPad, top = hPad, end = hPad, bottom = gridFabBottomPad),
                                verticalArrangement = Arrangement.spacedBy(if (isCompact) CadenceSpacing.sm else CadenceSpacing.md),
                                horizontalArrangement = Arrangement.spacedBy(if (isCompact) CadenceSpacing.sm else CadenceSpacing.md),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .cadencePinchGridColumns(
                                        enabled = gesturePrefs.pinchGridColumns,
                                        hapticEnabled = gesturePrefs.hapticFeedback,
                                        onStepColumns = { delta ->
                                            viewModel.updateSettings { s ->
                                                val base = if (s.gridColumnCount == 0) 2 else s.gridColumnCount
                                                s.copy(gridColumnCount = (base + delta).coerceIn(2, 4))
                                            }
                                        }
                                    )
                            ) {
                                items(filteredAlbums, key = { "alb_${it.album}_${it.albumArtist}" }, contentType = { "album_grid" }) { album ->
                                    val key = "${album.album}::${album.albumArtist}"
                                    val isSelected = key in selectedCollectionKeys
                                    val selectionActive = selectedCollectionKeys.isNotEmpty()
                                    CadenceAlbumCard(
                                        album = album,
                                        isSelected = isSelected,
                                        selectionActive = selectionActive,
                                        showArtistInSubtitle = true,
                                        showYearInSubtitle = true,
                                        onToggleCheck = {
                                            selectedCollectionKeys = if (isSelected) selectedCollectionKeys - key else selectedCollectionKeys + key
                                        },
                                        onClick = {
                                            if (selectionActive) {
                                                selectedCollectionKeys = if (isSelected) selectedCollectionKeys - key else selectedCollectionKeys + key
                                            } else {
                                                onOpenAlbum(album)
                                            }
                                        },
                                        onLongClick = {
                                            selectedCollectionKeys = if (isSelected) selectedCollectionKeys - key else selectedCollectionKeys + key
                                        },
                                        onMoreClick = { onCollectionMore(CollectionSheetTarget.Album(album)) },
                                        modifier = cadenceAnimateGridItem(!(ext.isLiteSpeed || ext.config.reducedMotion)).fillMaxWidth()
                                    )
                                }
                                if (onOpenShortcut != null) {
                                    item(span = { GridItemSpan(maxLineSpan) }, key = "albums_grid_shortcuts", contentType = "footer_shortcuts") {
                                        ScreenFooterShortcutsSection(viewModel = viewModel, onOpenShortcut = onOpenShortcut, horizontalPadding = 0.dp)
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                state = albumsListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = listFabBottomPad)
                            ) {
                                items(filteredAlbums, key = { "albl_${it.album}_${it.albumArtist}" }, contentType = { "collection_album" }) { album ->
                                    val key = "${album.album}::${album.albumArtist}"
                                    val isSelected = key in selectedCollectionKeys
                                    CollectionListRow(
                                        title = album.album,
                                        subtitle = "${album.albumArtist} • ${album.trackCount} tracks",
                                        trailingMeta = if (album.year > 0) album.year.toString() else null,
                                        artworkUri = album.artworkUri,
                                        fallbackContentUri = album.fallbackContentUri,
                                        placeholderKind = ArtworkKind.ALBUM,
                                        leadingIcon = null,
                                        isSelected = isSelected,
                                        selectionMode = selectedCollectionKeys.isNotEmpty(),
                                        onClick = {
                                            if (selectedCollectionKeys.isNotEmpty()) {
                                                selectedCollectionKeys = if (isSelected) selectedCollectionKeys - key else selectedCollectionKeys + key
                                            } else {
                                                onOpenAlbum(album)
                                            }
                                        },
                                        onLongClick = {
                                            selectedCollectionKeys = if (isSelected) selectedCollectionKeys - key else selectedCollectionKeys + key
                                        },
                                        onMoreClick = { onCollectionMore(CollectionSheetTarget.Album(album)) },
                                        onSwipePlayNext = {
                                            viewModel.playFilteredTracks(
                                                playNext = true,
                                                successMessage = "Playing next: ${TextNormalizer.stripUrlsForDisplay(album.album, true)}"
                                            ) {
                                                it.album == album.album && (it.albumArtist.ifBlank { it.artist }) == album.albumArtist
                                            }
                                        },
                                        onSwipeAddToQueue = {
                                            viewModel.playFilteredTracks(
                                                addToEnd = true,
                                                successMessage = "Added album to queue: ${TextNormalizer.stripUrlsForDisplay(album.album, true)}"
                                            ) {
                                                it.album == album.album && (it.albumArtist.ifBlank { it.artist }) == album.albumArtist
                                            }
                                        },
                                        modifier = cadenceAnimateItem(!(ext.isLiteSpeed || ext.config.reducedMotion))
                                    )
                                }
                                if (onOpenShortcut != null) {
                                    item(key = "albums_list_shortcuts", contentType = "footer_shortcuts") {
                                        ScreenFooterShortcutsSection(viewModel = viewModel, onOpenShortcut = onOpenShortcut, horizontalPadding = hPad)
                                    }
                                }
                            }
                        }
                        }
                    }
                }

                LibraryTabKey.ARTISTS -> ArtistListPane(
                    viewModel = viewModel,
                    items = filteredArtists,
                    isAlbumArtist = false,
                    gridMode = artistsGridMode,
                    gridColumnCount = settings.gridColumnCount,
                    sortOption = artistsSort,
                    sortDirection = artistsSortDir,
                    onSelectSort = { viewModel.updateCollectionSort("lib_ARTISTS", it) },
                    onSelectSortDirection = { viewModel.updateCollectionSortDirection("lib_ARTISTS", it) },
                    onToggleGridMode = { viewModel.updateSettings { it.copy(artistsGridMode = !it.artistsGridMode) } },
                    selectedKeys = selectedCollectionKeys,
                    onToggleSelect = { k -> selectedCollectionKeys = if (k in selectedCollectionKeys) selectedCollectionKeys - k else selectedCollectionKeys + k },
                    onOpen = { onOpenArtist(it.artist, false) },
                    onMore = { onCollectionMore(CollectionSheetTarget.Artist(it, false)) },
                    onOpenShortcut = onOpenShortcut,
                    onOpenScanSettings = if (noTracksIndexed && filterQuery.isBlank()) onOpenScanSettings else null,
                    extraBottomPad = fabOverlayBottomPad
                )

                LibraryTabKey.PLAYLISTS -> PlaylistsLibraryPane(
                    viewModel = viewModel,
                    externalQuery = filterQuery,
                    isActive = selectedTab == LibraryTabKey.PLAYLISTS,
                    hasOverlaySearchFab = showLibrarySearchFab,
                    onPlayFabVisibleChange = { playlistsTabFabVisible = it },
                    onSelectionActiveChange = { playlistsSelectionActive = it },
                    onOpenPlaylist = onOpenPlaylist,
                    onOpenSmartPlaylist = onOpenSmartPlaylist,
                    onPlaylistMore = onPlaylistMore,
                    onSmartPlaylistMore = onSmartPlaylistMore,
                    onOpenShortcut = onOpenShortcut
                )

                LibraryTabKey.FOLDERS -> {
                    val foldersListState = rememberLazyListState()
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .cadenceDoubleTapHeaderToTop(
                                    enabled = gesturePrefs.doubleTapHeaderScrollTop,
                                    hapticFeedback = gesturePrefs.hapticFeedback,
                                    onDoubleTapToTop = {
                                        scope.launch {
                                            if (ext.isLiteSpeed || ext.config.reducedMotion) foldersListState.scrollToItem(0)
                                            else foldersListState.animateScrollToItem(0)
                                        }
                                    }
                                )
                                .padding(start = hPad, end = CadenceSpacing.xs, top = CadenceSpacing.xs, bottom = CadenceSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${filteredFolders.size} folder(s) indexed",
                                style = MaterialTheme.typography.caption.tabular(),
                                color = ext.subtleText,
                                modifier = Modifier.weight(1f)
                            )
                            CollectionSortButton(
                                selected = foldersSort,
                                direction = foldersSortDir,
                                options = listOf(CollectionSortOption.NAME_ASC, CollectionSortOption.TRACK_COUNT_DESC, CollectionSortOption.DURATION_DESC),
                                contentDescription = "Sort Folders",
                                onSelectOption = { viewModel.updateCollectionSort("lib_FOLDERS", it) },
                                onSelectDirection = { viewModel.updateCollectionSortDirection("lib_FOLDERS", it) }
                            )
                            OutlinedButton(
                                onClick = {
                                    if (noTracksIndexed) onOpenScanSettings() else viewModel.triggerLibraryScan()
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.padding(end = hPad - CadenceSpacing.xs)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                SingleLineButtonLabel(if (noTracksIndexed) "SCAN SETTINGS" else "RESCAN")
                            }
                        }
                        Divider(color = ext.dividerColor)
                        CadencePullRefreshBox(
                            isRefreshing = isRefreshing,
                            onRefresh = { viewModel.pullToScanLibrary() },
                            indicatorTag = "folders_pull_refresh",
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        ) {
                        if (filteredFolders.isEmpty()) {
                            val showScanSettingsAction = filterQuery.isBlank() && noTracksIndexed
                            EmptyStateView(
                                title = "No Folders Indexed",
                                subtitle = if (showScanSettingsAction) {
                                    "Open Library & Scanner settings to choose folders or scan all device music."
                                } else {
                                    "Tap Rescan to automatically discover device audio folders."
                                },
                                actionLabel = if (showScanSettingsAction) "Scan Device Music" else null,
                                onAction = if (showScanSettingsAction) onOpenScanSettings else null,
                                icon = AppIcons.Folder,
                                scrollable = true,
                                minHeight = 220.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            LazyColumn(
                                state = foldersListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = listFabBottomPad)
                            ) {
                                items(filteredFolders, key = { "fld_${it.folderPath}" }, contentType = { "collection_folder" }) { folder ->
                                    val isSelected = folder.folderPath in selectedCollectionKeys
                                    CollectionListRow(
                                        title = folder.folderName,
                                        subtitle = folder.folderPath,
                                        trailingMeta = "${folder.trackCount} tracks",
                                        leadingIcon = AppIcons.Folder,
                                        isSelected = isSelected,
                                        selectionMode = selectedCollectionKeys.isNotEmpty(),
                                        onClick = {
                                            if (selectedCollectionKeys.isNotEmpty()) {
                                                selectedCollectionKeys = if (isSelected) selectedCollectionKeys - folder.folderPath else selectedCollectionKeys + folder.folderPath
                                            } else {
                                                onOpenFolder(folder)
                                            }
                                        },
                                        onLongClick = {
                                            selectedCollectionKeys = if (isSelected) selectedCollectionKeys - folder.folderPath else selectedCollectionKeys + folder.folderPath
                                        },
                                        onMoreClick = { onCollectionMore(CollectionSheetTarget.Folder(folder)) },
                                        onSwipePlayNext = {
                                            viewModel.playFilteredTracks(
                                                playNext = true,
                                                successMessage = "Playing next: ${folder.folderName}"
                                            ) { it.folderPath == folder.folderPath }
                                        },
                                        onSwipeAddToQueue = {
                                            viewModel.playFilteredTracks(
                                                addToEnd = true,
                                                successMessage = "Added folder to queue: ${folder.folderName}"
                                            ) { it.folderPath == folder.folderPath }
                                        },
                                        modifier = cadenceAnimateItem(!(ext.isLiteSpeed || ext.config.reducedMotion))
                                    )
                                }
                            }
                        }
                        }
                    }
                }

                LibraryTabKey.ALBUM_ARTISTS -> ArtistListPane(
                    viewModel = viewModel,
                    items = filteredAlbumArtists,
                    isAlbumArtist = true,
                    gridMode = albumArtistsGridMode,
                    gridColumnCount = settings.gridColumnCount,
                    sortOption = albumArtistsSort,
                    sortDirection = albumArtistsSortDir,
                    onSelectSort = { viewModel.updateCollectionSort("lib_ALBUM_ARTISTS", it) },
                    onSelectSortDirection = { viewModel.updateCollectionSortDirection("lib_ALBUM_ARTISTS", it) },
                    onToggleGridMode = { viewModel.updateSettings { it.copy(albumArtistsGridMode = !it.albumArtistsGridMode) } },
                    selectedKeys = selectedCollectionKeys,
                    onToggleSelect = { k -> selectedCollectionKeys = if (k in selectedCollectionKeys) selectedCollectionKeys - k else selectedCollectionKeys + k },
                    onOpen = { onOpenArtist(it.artist, true) },
                    onMore = { onCollectionMore(CollectionSheetTarget.Artist(it, true)) },
                    onOpenShortcut = onOpenShortcut,
                    onOpenScanSettings = if (noTracksIndexed && filterQuery.isBlank()) onOpenScanSettings else null,
                    extraBottomPad = fabOverlayBottomPad
                )

                LibraryTabKey.GENRES -> {
                    val genresListState = rememberLazyListState()
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .cadenceDoubleTapHeaderToTop(
                                    enabled = gesturePrefs.doubleTapHeaderScrollTop,
                                    hapticFeedback = gesturePrefs.hapticFeedback,
                                    onDoubleTapToTop = {
                                        scope.launch {
                                            if (ext.isLiteSpeed || ext.config.reducedMotion) genresListState.scrollToItem(0)
                                            else genresListState.animateScrollToItem(0)
                                        }
                                    }
                                )
                                .padding(start = hPad, end = CadenceSpacing.xs, top = CadenceSpacing.xs, bottom = CadenceSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${filteredGenres.size} genres",
                                style = MaterialTheme.typography.caption.tabular(),
                                color = ext.subtleText,
                                modifier = Modifier.weight(1f)
                            )
                            CollectionSortButton(
                                selected = genresSort,
                                direction = genresSortDir,
                                options = listOf(CollectionSortOption.NAME_ASC, CollectionSortOption.TRACK_COUNT_DESC, CollectionSortOption.DURATION_DESC),
                                contentDescription = "Sort Genres",
                                onSelectOption = { viewModel.updateCollectionSort("lib_GENRES", it) },
                                onSelectDirection = { viewModel.updateCollectionSortDirection("lib_GENRES", it) }
                            )
                        }
                        Divider(color = ext.dividerColor)
                        CadencePullRefreshBox(
                            isRefreshing = isRefreshing,
                            onRefresh = { viewModel.pullToScanLibrary() },
                            indicatorTag = "genres_pull_refresh",
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        ) {
                        if (filteredGenres.isEmpty()) {
                            val showScanSettingsAction = filterQuery.isBlank() && noTracksIndexed
                            EmptyStateView(
                                title = if (showScanSettingsAction) "No Tracks Indexed Yet" else "No Genres",
                                subtitle = if (showScanSettingsAction) {
                                    "Open Library & Scanner settings to choose folders or scan all device music."
                                } else {
                                    "No matching genres found."
                                },
                                actionLabel = if (showScanSettingsAction) "Scan Device Music" else null,
                                onAction = if (showScanSettingsAction) onOpenScanSettings else null,
                                icon = AppIcons.Category,
                                scrollable = true,
                                minHeight = 220.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            LazyColumn(
                                state = genresListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = listFabBottomPad)
                            ) {
                                items(filteredGenres, key = { "genre_${it.genre}" }, contentType = { "collection_genre" }) { g: GenreSummary ->
                                    val isSelected = g.genre in selectedCollectionKeys
                                    CollectionListRow(
                                        title = g.genre,
                                        subtitle = "${g.trackCount} tracks",
                                        trailingMeta = TextNormalizer.formatDuration(g.totalDurationMs),
                                        leadingIcon = AppIcons.Category,
                                        isSelected = isSelected,
                                        selectionMode = selectedCollectionKeys.isNotEmpty(),
                                        onClick = {
                                            if (selectedCollectionKeys.isNotEmpty()) {
                                                selectedCollectionKeys = if (isSelected) selectedCollectionKeys - g.genre else selectedCollectionKeys + g.genre
                                            } else {
                                                onOpenGenre(g.genre)
                                            }
                                        },
                                        onLongClick = {
                                            selectedCollectionKeys = if (isSelected) selectedCollectionKeys - g.genre else selectedCollectionKeys + g.genre
                                        },
                                        onMoreClick = { onCollectionMore(CollectionSheetTarget.Genre(g)) },
                                        onSwipePlayNext = {
                                            viewModel.playFilteredTracks(
                                                playNext = true,
                                                successMessage = "Playing next: ${g.genre}"
                                            ) { it.genre.equals(g.genre, ignoreCase = true) }
                                        },
                                        onSwipeAddToQueue = {
                                            viewModel.playFilteredTracks(
                                                addToEnd = true,
                                                successMessage = "Added genre to queue: ${g.genre}"
                                            ) { it.genre.equals(g.genre, ignoreCase = true) }
                                        },
                                        modifier = cadenceAnimateItem(!(ext.isLiteSpeed || ext.config.reducedMotion))
                                    )
                                }
                            }
                        }
                        }
                    }
                }

                LibraryTabKey.COMPOSERS -> ArtistListPane(
                    viewModel = viewModel,
                    items = filteredComposers,
                    isAlbumArtist = false,
                    gridMode = composersGridMode,
                    gridColumnCount = settings.gridColumnCount,
                    sortOption = composersSort,
                    sortDirection = composersSortDir,
                    onSelectSort = { viewModel.updateCollectionSort("lib_COMPOSERS", it) },
                    onSelectSortDirection = { viewModel.updateCollectionSortDirection("lib_COMPOSERS", it) },
                    onToggleGridMode = { viewModel.updateSettings { it.copy(composersGridMode = !it.composersGridMode) } },
                    selectedKeys = selectedCollectionKeys,
                    onToggleSelect = { k -> selectedCollectionKeys = if (k in selectedCollectionKeys) selectedCollectionKeys - k else selectedCollectionKeys + k },
                    onOpen = { onOpenArtist(it.artist, false) },
                    onMore = { onCollectionMore(CollectionSheetTarget.Artist(it, false)) },
                    onOpenShortcut = onOpenShortcut,
                    onOpenScanSettings = if (noTracksIndexed && filterQuery.isBlank()) onOpenScanSettings else null,
                    extraBottomPad = fabOverlayBottomPad
                )

                LibraryTabKey.YEARS -> {
                    val yearsListState = rememberLazyListState()
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .cadenceDoubleTapHeaderToTop(
                                    enabled = gesturePrefs.doubleTapHeaderScrollTop,
                                    hapticFeedback = gesturePrefs.hapticFeedback,
                                    onDoubleTapToTop = {
                                        scope.launch {
                                            if (ext.isLiteSpeed || ext.config.reducedMotion) yearsListState.scrollToItem(0)
                                            else yearsListState.animateScrollToItem(0)
                                        }
                                    }
                                )
                                .padding(start = hPad, end = CadenceSpacing.xs, top = CadenceSpacing.xs, bottom = CadenceSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${filteredYears.size} release years",
                                style = MaterialTheme.typography.caption.tabular(),
                                color = ext.subtleText,
                                modifier = Modifier.weight(1f)
                            )
                            CollectionSortButton(
                                selected = yearsSort,
                                direction = yearsSortDir,
                                options = listOf(CollectionSortOption.YEAR_DESC, CollectionSortOption.TRACK_COUNT_DESC),
                                contentDescription = "Sort Years",
                                onSelectOption = { viewModel.updateCollectionSort("lib_YEARS", it) },
                                onSelectDirection = { viewModel.updateCollectionSortDirection("lib_YEARS", it) }
                            )
                        }
                        Divider(color = ext.dividerColor)
                        CadencePullRefreshBox(
                            isRefreshing = isRefreshing,
                            onRefresh = { viewModel.pullToScanLibrary() },
                            indicatorTag = "years_pull_refresh",
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        ) {
                        if (filteredYears.isEmpty()) {
                            val showScanSettingsAction = filterQuery.isBlank() && noTracksIndexed
                            EmptyStateView(
                                title = if (showScanSettingsAction) "No Tracks Indexed Yet" else "No Release Years",
                                subtitle = if (showScanSettingsAction) {
                                    "Open Library & Scanner settings to choose folders or scan all device music."
                                } else {
                                    "No matching release years found."
                                },
                                actionLabel = if (showScanSettingsAction) "Scan Device Music" else null,
                                onAction = if (showScanSettingsAction) onOpenScanSettings else null,
                                icon = AppIcons.CalendarToday,
                                scrollable = true,
                                minHeight = 220.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            LazyColumn(
                                state = yearsListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = listFabBottomPad)
                            ) {
                                items(filteredYears, key = { "yr_${it.year}" }, contentType = { "collection_year" }) { y ->
                                    val k = y.year.toString()
                                    val isSelected = k in selectedCollectionKeys
                                    CollectionListRow(
                                        title = k,
                                        subtitle = "${y.trackCount} tracks",
                                        leadingIcon = AppIcons.CalendarToday,
                                        isSelected = isSelected,
                                        selectionMode = selectedCollectionKeys.isNotEmpty(),
                                        onClick = {
                                            if (selectedCollectionKeys.isNotEmpty()) {
                                                selectedCollectionKeys = if (isSelected) selectedCollectionKeys - k else selectedCollectionKeys + k
                                            } else {
                                                onOpenYear(y.year)
                                            }
                                        },
                                        onLongClick = {
                                            selectedCollectionKeys = if (isSelected) selectedCollectionKeys - k else selectedCollectionKeys + k
                                        },
                                        onMoreClick = { onCollectionMore(CollectionSheetTarget.Year(y)) },
                                        onSwipePlayNext = {
                                            viewModel.playFilteredTracks(
                                                playNext = true,
                                                successMessage = "Playing next: $k"
                                            ) { it.year == y.year }
                                        },
                                        onSwipeAddToQueue = {
                                            viewModel.playFilteredTracks(
                                                addToEnd = true,
                                                successMessage = "Added $k tracks to queue"
                                            ) { it.year == y.year }
                                        },
                                        modifier = cadenceAnimateItem(!(ext.isLiteSpeed || ext.config.reducedMotion))
                                    )
                                }
                            }
                        }
                        }
                    }
                }

                LibraryTabKey.COLLECTIONS -> {
                    if (activeSmartView == null) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ext.elevatedSurface)
                                    .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { onOpenSmartSearch(selectedTab.toSmartField()) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("smart_views_open_smart_search")
                                ) {
                                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    SingleLineButtonLabel("SMART RULE SEARCH")
                                }
                                OutlinedButton(
                                    onClick = { onTabSelected(LibraryTabKey.PLAYLISTS) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                    modifier = Modifier.testTag("smart_views_open_rules")
                                ) {
                                    Icon(AppIcons.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    SingleLineButtonLabel("SMART RULES")
                                }
                            }
                            Divider(color = ext.dividerColor)
                            CadencePullRefreshBox(
                                isRefreshing = isRefreshing,
                                onRefresh = { viewModel.pullToScanLibrary() },
                                indicatorTag = "smart_views_pull_refresh",
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            ) {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = listFabBottomPad)
                            ) {
                                items(filteredSmartViews, key = { it.name }, contentType = { "smart_view_row" }) { cat ->
                                    val haptic = LocalHapticFeedback.current
                                    val icon = smartViewHeroIcon(cat)
                                    val catTracks = smartViewResultsMap[cat].orEmpty()
                                    val countMeta = "${catTracks.size} tracks"
                                    var smartMenuOpen by remember(cat.name) { mutableStateOf(false) }

                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        CollectionListRow(
                                            title = cat.label,
                                            subtitle = cat.description,
                                            trailingMeta = countMeta,
                                            leadingIcon = icon,
                                            onClick = {
                                                filterQuery = ""
                                                onOpenSmartView(cat)
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                smartMenuOpen = true
                                            },
                                            onMoreClick = {
                                                smartMenuOpen = true
                                            },
                                            modifier = Modifier.testTag("smart_view_row_${cat.name.lowercase()}")
                                        )
                                        DropdownMenu(
                                            expanded = smartMenuOpen,
                                            onDismissRequest = { smartMenuOpen = false },
                                            modifier = Modifier.testTag("smart_view_menu_${cat.name.lowercase()}")
                                        ) {
                                            DropdownMenuItem(onClick = {
                                                smartMenuOpen = false
                                                filterQuery = ""
                                                onOpenSmartView(cat)
                                            }) {
                                                Icon(AppIcons.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(10.dp))
                                                Text("Open Smart View")
                                            }
                                            DropdownMenuItem(
                                                enabled = catTracks.isNotEmpty(),
                                                onClick = {
                                                    smartMenuOpen = false
                                                    viewModel.container.playerConnection.playTracks(catTracks, 0)
                                                }
                                            ) {
                                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(10.dp))
                                                Text("Play (${catTracks.size})")
                                            }
                                            DropdownMenuItem(
                                                enabled = catTracks.isNotEmpty(),
                                                onClick = {
                                                    smartMenuOpen = false
                                                    viewModel.container.playerConnection.playTracks(catTracks.shuffled(), 0, shuffle = true)
                                                }
                                            ) {
                                                Icon(AppIcons.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(10.dp))
                                                Text("Shuffle")
                                            }
                                            DropdownMenuItem(
                                                enabled = catTracks.isNotEmpty(),
                                                onClick = {
                                                    smartMenuOpen = false
                                                    viewModel.container.playerConnection.addPlayNext(catTracks)
                                                    viewModel.showMessage("Queued ${catTracks.size} track(s) next.")
                                                }
                                            ) {
                                                Icon(AppIcons.PlaylistPlay, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(10.dp))
                                                Text("Play Next")
                                            }
                                            DropdownMenuItem(
                                                enabled = catTracks.isNotEmpty(),
                                                onClick = {
                                                    smartMenuOpen = false
                                                    viewModel.container.playerConnection.addToEnd(catTracks)
                                                    viewModel.showMessage("Added ${catTracks.size} track(s) to queue.")
                                                }
                                            ) {
                                                Icon(AppIcons.QueueMusic, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(10.dp))
                                                Text("Add to Queue")
                                            }
                                            DropdownMenuItem(
                                                enabled = catTracks.isNotEmpty(),
                                                onClick = {
                                                    smartMenuOpen = false
                                                    onAddTracksToPlaylist(catTracks.map { it.id })
                                                }
                                            ) {
                                                Icon(AppIcons.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(10.dp))
                                                Text("Save Tracks to Playlist…")
                                            }
                                        }
                                    }
                                }
                            }
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = CadenceSpacing.sm, vertical = CadenceSpacing.xs),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { activeSmartView = null; selectedTrackIds = emptySet() }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Smart Views")
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(activeSmartView!!.label, style = MaterialTheme.typography.subtitle1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${filteredSmartViewTracks.size} tracks",
                                        style = MaterialTheme.typography.caption.tabular(),
                                        color = ext.subtleText
                                    )
                                }
                                if (filteredSmartViewTracks.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.container.playerConnection.playTracks(filteredSmartViewTracks, 0) }) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Play All", tint = MaterialTheme.colors.primary)
                                    }
                                    IconButton(onClick = { viewModel.container.playerConnection.playTracks(filteredSmartViewTracks.shuffled(), 0, shuffle = true) }) {
                                        Icon(AppIcons.Shuffle, contentDescription = "Shuffle")
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor)
                            if (filteredSmartViewTracks.isNotEmpty()) {
                                when (activeSmartView) {
                                    SmartViewCategory.DUPLICATES -> if (filteredSmartViewTracks.size >= 2 && !settings.hasDismissedDuplicatesHint) {
                                        CadenceContextualHintBanner(
                                            title = "Clean Up Duplicate Copies",
                                            message = "Compare formats & bitrates and keep only the best copy with Deduplicator.",
                                            icon = AppIcons.ContentCopy,
                                            actionLabel = "DEDUPLICATOR",
                                            onAction = onOpenDeduplicator,
                                            onDismiss = {
                                                viewModel.updateSettings { it.copy(hasDismissedDuplicatesHint = true) }
                                            },
                                            horizontalPadding = hPad,
                                            bannerTag = "smart_view_dedup_hint_banner",
                                            actionTag = "smart_view_dedup_hint_action_btn",
                                            dismissTag = "smart_view_dedup_hint_dismiss_btn"
                                        )
                                    }
                                    SmartViewCategory.MISSING_METADATA,
                                    SmartViewCategory.MISSING_ARTWORK -> if (!settings.hasDismissedMissingTagsHint) {
                                        CadenceContextualHintBanner(
                                            title = "Fix Missing Tags & Artwork",
                                            message = "Clean filenames and match verified metadata & covers with Auto Tag Fixer.",
                                            icon = AppIcons.AutoFixHigh,
                                            actionLabel = "TAG FIXER",
                                            onAction = onOpenTagFixer,
                                            onDismiss = {
                                                viewModel.updateSettings { it.copy(hasDismissedMissingTagsHint = true) }
                                            },
                                            horizontalPadding = hPad,
                                            bannerTag = "smart_view_tags_hint_banner",
                                            actionTag = "smart_view_tags_hint_action_btn",
                                            dismissTag = "smart_view_tags_hint_dismiss_btn"
                                        )
                                    }
                                    SmartViewCategory.MISSING_LYRICS -> if (!settings.hasDismissedMissingLyricsHint) {
                                        CadenceContextualHintBanner(
                                            title = "Fetch Lyrics in Bulk",
                                            message = "Download synchronized LRC and plain lyrics for these tracks automatically.",
                                            icon = AppIcons.Lyrics,
                                            actionLabel = "LYRIC FETCHER",
                                            onAction = onOpenLyricFetcher,
                                            onDismiss = {
                                                viewModel.updateSettings { it.copy(hasDismissedMissingLyricsHint = true) }
                                            },
                                            horizontalPadding = hPad,
                                            bannerTag = "smart_view_lyrics_hint_banner",
                                            actionTag = "smart_view_lyrics_hint_action_btn",
                                            dismissTag = "smart_view_lyrics_hint_dismiss_btn"
                                        )
                                    }
                                    else -> Unit
                                }
                            }
                            CadencePullRefreshBox(
                                isRefreshing = isRefreshing,
                                onRefresh = { viewModel.pullToScanLibrary() },
                                indicatorTag = "smart_view_tracks_pull_refresh",
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            ) {
                            if (filteredSmartViewTracks.isEmpty()) {
                                EmptyStateView(
                                    title = "No Tracks",
                                    subtitle = "No tracks currently belong to ${activeSmartView!!.label}.",
                                    scrollable = true,
                                    minHeight = 220.dp,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = listFabBottomPad)
                                ) {
                                    itemsIndexed(filteredSmartViewTracks, key = { _, t -> "sv_${t.id}" }, contentType = { _, _ -> "track" }) { idx, track ->
                                        val isSelected = track.id in selectedTrackIds
                                        TrackListItem(
                                            track = track,
                                            isPlayingCurrent = playback.currentTrack?.id == track.id,
                                            isSelected = isSelected,
                                            selectionMode = selectedTrackIds.isNotEmpty(),
                                            onClick = {
                                                if (selectedTrackIds.isNotEmpty()) {
                                                    selectedTrackIds = if (isSelected) selectedTrackIds - track.id else selectedTrackIds + track.id
                                                } else {
                                                    viewModel.container.playerConnection.playTracks(filteredSmartViewTracks, idx)
                                                }
                                            },
                                            onLongClick = {
                                                selectedTrackIds = if (isSelected) selectedTrackIds - track.id else selectedTrackIds + track.id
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
                            }
                            }
                        }
                    }
                }

                LibraryTabKey.BOOKMARKS -> BookmarksScreen(
                    viewModel = viewModel,
                    showBackButton = false
                )

                LibraryTabKey.TOOLS -> ToolsHubScreen(
                    viewModel = viewModel,
                    showBackButton = false,
                    onOpenDeduplicator = onOpenDeduplicator,
                    onOpenTagFixer = onOpenTagFixer,
                    onOpenLyricFetcher = onOpenLyricFetcher,
                    onOpenVocalRemover = onOpenVocalRemover,
                    onOpenTrimmer = onOpenTrimmer,
                    onOpenMerger = onOpenMerger,
                    onOpenWhiteNoise = onOpenWhiteNoise,
                    onOpenSmartSearch = onOpenToolsSmartSearch,
                    onOpenEqualizer = onOpenEqualizer,
                    onOpenSettings = onOpenSettings
                )
            }
        }
        if (showLibrarySearchFab || showLibrarySelectAllFab) {
            val isPlaylistsTab = selectedTab == LibraryTabKey.PLAYLISTS
            val stackAbovePlaylistsFab = isPlaylistsTab && (playlistsTabFabVisible || !playlistsSelectionActive)
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = 16.dp,
                        bottom = if (stackAbovePlaylistsFab) 84.dp else 16.dp
                    )
            ) {
                if (showLibrarySelectAllFab) {
                    SelectAllMiniFab(
                        allSelected = libraryAllSelected,
                        onToggleSelectAll = {
                            if (isTrackSelectableTab) {
                                selectedTrackIds = when {
                                    activeSelectableTrackIds.isEmpty() -> emptySet()
                                    libraryAllSelected -> selectedTrackIds - activeSelectableTrackIds.toSet()
                                    else -> selectedTrackIds + activeSelectableTrackIds
                                }
                            } else if (isCollectionSelectableTab) {
                                selectedCollectionKeys = when {
                                    activeSelectableCollectionKeys.isEmpty() -> emptySet()
                                    libraryAllSelected -> selectedCollectionKeys - activeSelectableCollectionKeys.toSet()
                                    else -> selectedCollectionKeys + activeSelectableCollectionKeys
                                }
                            }
                        },
                        testTag = "library_select_all_fab"
                    )
                }
                if (showLibrarySearchFab) {
                    val scopeField = selectedTab.toSmartField()
                    SearchFilterEditableFab(
                        action = settings.searchSmartFabAction,
                        hasQuery = filterQuery.isNotBlank(),
                        size = if (isPlaylistsTab) 44.dp else 56.dp,
                        useSecondaryStyle = isPlaylistsTab,
                        onOpenSmartSearch = { onOpenSmartSearch(scopeField) },
                        onShuffleAction = {
                            val pool = when {
                                selectedTab == LibraryTabKey.SONGS -> filteredSongs
                                selectedTab == LibraryTabKey.COLLECTIONS && activeSmartView != null -> filteredSmartViewTracks
                                filterTokens.isNotEmpty() -> viewModel.allTracks.value.filter {
                                    val hay = it.normalizedSearch.ifBlank {
                                        TextNormalizer.normalizeForSearch("${it.title} ${it.artist} ${it.album}")
                                    }
                                    TextNormalizer.matchesAllSearchTokens(hay, filterTokens)
                                }
                                else -> viewModel.allTracks.value
                            }
                            viewModel.executePlayShuffleFabAction(
                                action = PlayShuffleFabAction.SHUFFLE,
                                tracks = pool,
                                emptyMessage = "No tracks available to shuffle."
                            )
                        },
                        onClearQuery = {
                            if (filterQuery.isNotBlank()) filterQuery = "" else onOpenSmartSearch(scopeField)
                        },
                        onChangeDefaultAction = { act ->
                            viewModel.updateSearchFabAction(act)
                        }
                    )
                }
            }
        }
        }
    }
}

private fun sortArtists(
    items: List<ArtistSummary>,
    option: CollectionSortOption,
    direction: SortDirection
): List<ArtistSummary> {
    val comparator: Comparator<ArtistSummary> = when (option.canonical()) {
        CollectionSortOption.TRACK_COUNT_DESC, CollectionSortOption.DURATION_DESC, CollectionSortOption.YEAR_DESC ->
            compareBy<ArtistSummary> { it.trackCount }.thenBy { it.albumCount }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.artist }
        else -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.artist }
    }
    return if (direction == SortDirection.DESC) {
        items.sortedWith(comparator.reversed())
    } else {
        items.sortedWith(comparator)
    }
}

@Composable
internal fun CollectionSortButton(
    selected: CollectionSortOption,
    direction: SortDirection,
    options: List<CollectionSortOption>,
    contentDescription: String,
    labelOverride: (CollectionSortOption) -> String = { it.criterionLabel },
    onSelectOption: (CollectionSortOption) -> Unit,
    onSelectDirection: (SortDirection) -> Unit
) {
    val ext = LocalCadenceTheme.current
    val canonicalOptions = remember(options) { options.map { it.canonical() }.distinct() }
    val selectedCanon = selected.canonical()
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Icon(AppIcons.Sort, contentDescription = contentDescription)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            canonicalOptions.forEach { opt ->
                DropdownMenuItem(onClick = {
                    expanded = false
                    onSelectOption(opt)
                }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (selectedCanon == opt) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            text = labelOverride(opt),
                            fontWeight = if (selectedCanon == opt) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selectedCanon == opt) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface
                        )
                    }
                }
            }
            Divider(color = ext.dividerColor)
            DropdownMenuItem(onClick = {
                expanded = false
                onSelectDirection(SortDirection.ASC)
            }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AppIcons.ArrowUpward,
                        contentDescription = null,
                        tint = if (direction == SortDirection.ASC) MaterialTheme.colors.primary else ext.subtleText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Ascending",
                        fontWeight = if (direction == SortDirection.ASC) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (direction == SortDirection.ASC) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface
                    )
                    if (direction == SortDirection.ASC) {
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(16.dp))
                    }
                }
            }
            DropdownMenuItem(onClick = {
                expanded = false
                onSelectDirection(SortDirection.DESC)
            }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AppIcons.ArrowDownward,
                        contentDescription = null,
                        tint = if (direction == SortDirection.DESC) MaterialTheme.colors.primary else ext.subtleText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Descending",
                        fontWeight = if (direction == SortDirection.DESC) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (direction == SortDirection.DESC) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface
                    )
                    if (direction == SortDirection.DESC) {
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistListPane(
    viewModel: MainViewModel,
    items: List<ArtistSummary>,
    isAlbumArtist: Boolean,
    gridMode: Boolean,
    gridColumnCount: Int = 0,
    sortOption: CollectionSortOption = CollectionSortOption.NAME_ASC,
    sortDirection: SortDirection = SortDirection.ASC,
    onSelectSort: (CollectionSortOption) -> Unit = {},
    onSelectSortDirection: (SortDirection) -> Unit = {},
    onToggleGridMode: () -> Unit,
    selectedKeys: Set<String>,
    onToggleSelect: (String) -> Unit,
    onOpen: (ArtistSummary) -> Unit,
    onMore: (ArtistSummary) -> Unit,
    onOpenShortcut: ((HomeShortcutItem) -> Unit)? = null,
    onOpenScanSettings: (() -> Unit)? = null,
    extraBottomPad: Dp = 0.dp
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val textPrefs = LocalDisplayTextPrefs.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val scope = rememberCoroutineScope()
    val isRefreshing by viewModel.isLibraryRefreshing.collectAsStateWithLifecycle()
    val artistListState = rememberLazyListState()
    val artistGridState = rememberLazyGridState()
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .cadenceDoubleTapHeaderToTop(
                    enabled = gesturePrefs.doubleTapHeaderScrollTop,
                    hapticFeedback = gesturePrefs.hapticFeedback,
                    onDoubleTapToTop = {
                        scope.launch {
                            val snap = ext.isLiteSpeed || ext.config.reducedMotion
                            if (gridMode) {
                                if (snap) artistGridState.scrollToItem(0) else artistGridState.animateScrollToItem(0)
                            } else {
                                if (snap) artistListState.scrollToItem(0) else artistListState.animateScrollToItem(0)
                            }
                        }
                    }
                )
                .padding(start = hPad, end = CadenceSpacing.xs, top = CadenceSpacing.xs, bottom = CadenceSpacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${items.size} artists",
                style = MaterialTheme.typography.caption.tabular(),
                color = ext.subtleText,
                modifier = Modifier.weight(1f)
            )
            CollectionSortButton(
                selected = sortOption,
                direction = sortDirection,
                options = listOf(CollectionSortOption.NAME_ASC, CollectionSortOption.TRACK_COUNT_DESC),
                contentDescription = "Sort Artists",
                onSelectOption = onSelectSort,
                onSelectDirection = onSelectSortDirection
            )
            IconButton(
                onClick = onToggleGridMode,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("artists_view_toggle")
            ) {
                Icon(
                    imageVector = if (gridMode) AppIcons.ViewList else AppIcons.GridView,
                    contentDescription = if (gridMode) "Switch to List View" else "Switch to Grid View"
                )
            }
        }
        Divider(color = ext.dividerColor)
        CadencePullRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { viewModel.pullToScanLibrary() },
            indicatorTag = "artists_pull_refresh",
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
        if (items.isEmpty()) {
            EmptyStateView(
                title = if (onOpenScanSettings != null) "No Tracks Indexed Yet" else "No Artists Found",
                subtitle = if (onOpenScanSettings != null) {
                    "Open Library & Scanner settings to choose folders or scan all device music."
                } else {
                    "Scan audio files or clear search filter."
                },
                actionLabel = if (onOpenScanSettings != null) "Scan Device Music" else null,
                onAction = onOpenScanSettings,
                icon = AppIcons.Person,
                scrollable = true,
                minHeight = 220.dp,
                modifier = Modifier.fillMaxSize()
            )
        } else if (gridMode) {
            val selectionActive = selectedKeys.isNotEmpty()
            val gridCols = if (gridColumnCount > 0) {
                GridCells.Fixed(gridColumnCount)
            } else {
                GridCells.Adaptive(minSize = if (isCompact) 136.dp else 156.dp)
            }
            LazyVerticalGrid(
                state = artistGridState,
                columns = gridCols,
                contentPadding = PaddingValues(
                    start = hPad,
                    top = hPad,
                    end = hPad,
                    bottom = if (extraBottomPad > 0.dp) extraBottomPad else hPad
                ),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) CadenceSpacing.sm else CadenceSpacing.md),
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) CadenceSpacing.sm else CadenceSpacing.md),
                modifier = Modifier
                    .fillMaxSize()
                    .cadencePinchGridColumns(
                        enabled = gesturePrefs.pinchGridColumns,
                        hapticEnabled = gesturePrefs.hapticFeedback,
                        onStepColumns = { delta ->
                            viewModel.updateSettings { s ->
                                val base = if (s.gridColumnCount == 0) 2 else s.gridColumnCount
                                s.copy(gridColumnCount = (base + delta).coerceIn(2, 4))
                            }
                        }
                    )
            ) {
                items(items, key = { "artg_${isAlbumArtist}_${it.artist}" }, contentType = { "artist_grid" }) { artist ->
                    val isSelected = artist.artist in selectedKeys
                    ArtistCardGridItem(
                        artist = artist,
                        isSelected = isSelected,
                        selectionActive = selectionActive,
                        onClick = {
                            if (selectionActive) onToggleSelect(artist.artist) else onOpen(artist)
                        },
                        onLongClick = { onToggleSelect(artist.artist) },
                        onToggleCheck = { onToggleSelect(artist.artist) },
                        onMoreClick = { onMore(artist) },
                        modifier = cadenceAnimateGridItem(!(ext.isLiteSpeed || ext.config.reducedMotion))
                    )
                }
                if (onOpenShortcut != null) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "art_grid_shortcuts", contentType = "footer_shortcuts") {
                        ScreenFooterShortcutsSection(viewModel = viewModel, onOpenShortcut = onOpenShortcut, horizontalPadding = 0.dp)
                    }
                }
            }
        } else {
            LazyColumn(
                state = artistListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = if (extraBottomPad > 0.dp) extraBottomPad else CadenceSpacing.xl)
            ) {
                items(items, key = { "art_${isAlbumArtist}_${it.artist}" }, contentType = { "collection_artist" }) { artist ->
                    val isSelected = artist.artist in selectedKeys
                    ArtistRowItem(
                        artist = artist,
                        isSelected = isSelected,
                        selectionMode = selectedKeys.isNotEmpty(),
                        onClick = {
                            if (selectedKeys.isNotEmpty()) onToggleSelect(artist.artist) else onOpen(artist)
                        },
                        onLongClick = { onToggleSelect(artist.artist) },
                        onMoreClick = { onMore(artist) },
                        onSwipePlayNext = {
                            viewModel.playArtistTracks(
                                artistName = artist.artist,
                                isAlbumArtist = isAlbumArtist,
                                splitEnabled = textPrefs.splitArtistNames,
                                playNext = true,
                                successMessage = "Playing next: ${TextNormalizer.stripUrlsForDisplay(artist.artist, textPrefs.stripUrlsFromTags)}"
                            )
                        },
                        onSwipeAddToQueue = {
                            viewModel.playArtistTracks(
                                artistName = artist.artist,
                                isAlbumArtist = isAlbumArtist,
                                splitEnabled = textPrefs.splitArtistNames,
                                playNext = false,
                                successMessage = "Added artist to queue: ${TextNormalizer.stripUrlsForDisplay(artist.artist, textPrefs.stripUrlsFromTags)}"
                            )
                        },
                        modifier = cadenceAnimateItem(!(ext.isLiteSpeed || ext.config.reducedMotion))
                    )
                }
                if (onOpenShortcut != null) {
                    item(key = "art_list_shortcuts", contentType = "footer_shortcuts") {
                        ScreenFooterShortcutsSection(viewModel = viewModel, onOpenShortcut = onOpenShortcut, horizontalPadding = hPad)
                    }
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun TrackCollectionDetailScreen(
    title: String,
    subtitle: String,
    tracks: List<TrackEntity>,
    currentTrackId: Long?,
    onBack: () -> Unit,
    onPlayAll: (Int, Boolean) -> Unit,
    onPlayNext: (List<TrackEntity>) -> Unit,
    onQueueTracks: (List<TrackEntity>) -> Unit,
    onAddToPlaylist: (List<Long>) -> Unit,
    onBatchTagEdit: (List<Long>) -> Unit,
    onShareTracks: (List<TrackEntity>) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onTrackMore: (TrackEntity) -> Unit,
    onOpenArtist: ((String) -> Unit)? = null,
    onOpenAlbum: ((String, String) -> Unit)? = null,
    onRemoveSelectedFromCollection: ((Set<Long>) -> Unit)? = null,
    onEditSmartRules: (() -> Unit)? = null,
    onSaveAsPlaylist: (() -> Unit)? = null,
    playlistCoverItems: List<PlaylistCoverTuple>? = null,
    onReorderTracks: ((List<Long>) -> Unit)? = null,
    onDeduplicate: (() -> Unit)? = null,
    onAddTracksFromPicker: (() -> Unit)? = null,
    onShareTracklist: ((String, List<TrackEntity>) -> Unit)? = null,
    isBookmarked: Boolean = false,
    onToggleBookmark: (() -> Unit)? = null,
    viewModel: MainViewModel? = null,
    sortScreenKey: String? = null,
    fabPage: PlayShuffleFabPage? = null,
    onOpenShortcut: ((HomeShortcutItem) -> Unit)? = null,
    heroBadgeText: String? = null,
    descriptionText: String? = null,
    heroIcon: ImageVector? = null,
    useIconHeroCover: Boolean = false
) {
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val vmSettings by (viewModel?.settings ?: remember { kotlinx.coroutines.flow.MutableStateFlow(com.example.data.preferences.AppSettingsSnapshot()) }).collectAsStateWithLifecycle()
    val isRefreshing by (viewModel?.isLibraryRefreshing ?: remember { kotlinx.coroutines.flow.MutableStateFlow(false) }).collectAsStateWithLifecycle()
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var menuOpen by remember { mutableStateOf(false) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var reorderMode by remember { mutableStateOf(false) }
    var showFilterBar by remember { mutableStateOf(false) }
    var filterQuery by rememberSaveable(title) { mutableStateOf("") }
    // 0=Default/Custom Order, 1=Title, 2=Artist, 3=Most Played, 4=Duration, 5=Recently Added
    var trackSortIdx by rememberSaveable(title) { mutableStateOf(0) }
    var trackSortAsc by rememberSaveable(title) { mutableStateOf(true) }
    var localGridMode by rememberSaveable(title) { mutableStateOf(false) }
    val detailGridMode = if (viewModel != null) vmSettings.songsGridMode else localGridMode
    val supportsReorder = onReorderTracks != null && tracks.size > 1 && filterQuery.isBlank() && trackSortIdx == 0 && trackSortAsc && !detailGridMode

    data class IndexedDetailTrack(val uid: String, val track: TrackEntity)
    fun buildIndexedRows(source: List<TrackEntity>): List<IndexedDetailTrack> {
        val seen = HashMap<Long, Int>(source.size)
        return source.map { tr ->
            val occ = (seen[tr.id] ?: 0) + 1
            seen[tr.id] = occ
            IndexedDetailTrack(uid = "det_${tr.id}_$occ", track = tr)
        }
    }
    var orderedRows by remember { mutableStateOf(buildIndexedRows(tracks)) }
    val detailListState = rememberLazyListState()
    val reorderState = rememberDragReorderListState(
        listState = detailListState,
        itemKeys = { orderedRows.map { it.uid } },
        onMove = { from, to ->
            if (from in orderedRows.indices && to in orderedRows.indices && from != to) {
                val mutable = orderedRows.toMutableList()
                val item = mutable.removeAt(from)
                mutable.add(to, item)
                orderedRows = mutable
            }
        },
        onDragEnd = {
            onReorderTracks?.invoke(orderedRows.map { it.track.id })
        }
    )
    LaunchedEffect(tracks, reorderState.draggingKey) {
        if (reorderState.draggingKey == null) {
            orderedRows = buildIndexedRows(tracks)
        }
    }

    val detailFilterTokens = remember(filterQuery, showFilterBar) {
        if (showFilterBar) TextNormalizer.splitSearchTokens(TextNormalizer.normalizeForSearch(filterQuery)) else emptyList()
    }
    val originalTrackIndexById = remember(tracks) {
        HashMap<Long, Int>(tracks.size).apply {
            tracks.forEachIndexed { idx, tr ->
                if (!containsKey(tr.id)) put(tr.id, idx)
            }
        }
    }
    val displayedRows = remember(orderedRows, detailFilterTokens, trackSortIdx, trackSortAsc) {
        val filtered = if (detailFilterTokens.isEmpty()) orderedRows else orderedRows.filter { (_, t) ->
            val hay = t.normalizedSearch.ifBlank {
                TextNormalizer.normalizeForSearch("${t.title} ${t.artist} ${t.album}")
            }
            TextNormalizer.matchesAllSearchTokens(hay, detailFilterTokens)
        }
        when (trackSortIdx) {
            1 -> {
                val cmp = compareBy<IndexedDetailTrack, String>(String.CASE_INSENSITIVE_ORDER) { it.track.title }
                if (trackSortAsc) filtered.sortedWith(cmp) else filtered.sortedWith(cmp.reversed())
            }
            2 -> {
                val cmp = compareBy<IndexedDetailTrack, String>(String.CASE_INSENSITIVE_ORDER) { it.track.artist }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.track.title }
                if (trackSortAsc) filtered.sortedWith(cmp) else filtered.sortedWith(cmp.reversed())
            }
            3 -> {
                val cmp = compareBy<IndexedDetailTrack> { it.track.playCount }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.track.title }
                if (trackSortAsc) filtered.sortedWith(cmp) else filtered.sortedWith(cmp.reversed())
            }
            4 -> {
                val cmp = compareBy<IndexedDetailTrack> { it.track.durationMs }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.track.title }
                if (trackSortAsc) filtered.sortedWith(cmp) else filtered.sortedWith(cmp.reversed())
            }
            5 -> {
                val cmp = compareBy<IndexedDetailTrack> { it.track.dateAddedSec }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.track.title }
                if (trackSortAsc) filtered.sortedWith(cmp) else filtered.sortedWith(cmp.reversed())
            }
            else -> if (trackSortAsc) filtered else filtered.reversed()
        }
    }

    BackHandler(enabled = selectedIds.isNotEmpty() || reorderMode || showFilterBar) {
        when {
            selectedIds.isNotEmpty() -> selectedIds = emptySet()
            reorderMode -> reorderMode = false
            showFilterBar -> {
                showFilterBar = false
                filterQuery = ""
            }
        }
    }

    val detailBatchTools = LocalBatchActionTools.current
    val detailChosen = remember(tracks, selectedIds) { tracks.filter { it.id in selectedIds } }
    val detailBatchConfig = if (selectedIds.isEmpty()) null else BatchActionBarOverlayConfig(
            key = "collection_detail",
            selectedCount = selectedIds.size,
            onCancel = { selectedIds = emptySet() },
            onSelectAll = { selectedIds = tracks.map { it.id }.toSet() },
            onInvertSelection = {
                selectedIds = tracks.filter { it.id !in selectedIds }.map { it.id }.toSet()
            },
            onPlayNext = {
                onPlayNext(detailChosen)
                selectedIds = emptySet()
            },
            onAddToQueue = {
                onQueueTracks(detailChosen)
                selectedIds = emptySet()
            },
            onAddToPlaylist = {
                onAddToPlaylist(selectedIds.toList())
                selectedIds = emptySet()
            },
            onToggleFavorite = detailBatchTools?.let { tools ->
                {
                    if (detailChosen.isNotEmpty()) tools.onToggleFavoriteBatch(detailChosen)
                    selectedIds = emptySet()
                }
            },
            onBatchTagEdit = {
                onBatchTagEdit(selectedIds.toList())
                selectedIds = emptySet()
            },
            onTrimSelected = if (detailBatchTools != null && selectedIds.size == 1) {
                {
                    val id = selectedIds.first()
                    selectedIds = emptySet()
                    detailBatchTools.onOpenTrimmer(id)
                }
            } else null,
            onMergeSelected = if (detailBatchTools != null && detailChosen.size >= 2) {
                {
                    val ids = detailChosen.map { it.id }
                    selectedIds = emptySet()
                    detailBatchTools.onOpenMerger(ids)
                }
            } else null,
            onExportM3u = detailBatchTools?.let { tools ->
                {
                    if (detailChosen.isNotEmpty()) {
                        val slug = title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "playlist" }
                        tools.onExportM3u8("${slug}.m3u8", detailChosen)
                    }
                    selectedIds = emptySet()
                }
            },
            onShareTracklistText = detailBatchTools?.let { tools ->
                {
                    if (detailChosen.isNotEmpty()) tools.onShareTracklistText(detailChosen)
                    selectedIds = emptySet()
                }
            },
            onShare = {
                onShareTracks(detailChosen)
                selectedIds = emptySet()
            },
            onRemove = if (onRemoveSelectedFromCollection != null) {
                {
                    onRemoveSelectedFromCollection(selectedIds)
                    selectedIds = emptySet()
                }
            } else null,
            removeLabel = "Remove from Playlist",
            onDelete = if (detailBatchTools != null && detailChosen.isNotEmpty()) {
                {
                    detailBatchTools.onRequestDeleteTracks(detailChosen) {
                        selectedIds = emptySet()
                    }
                }
            } else null,
            showSelectAll = true
        )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
    ) {
        if (detailBatchConfig != null) {
            CollectionBatchActionBar(detailBatchConfig)
            Divider(color = ext.dividerColor)
        } else {
            val detailGesturePrefs = LocalGesturePrefs.current
            val detailScope = rememberCoroutineScope()
            CadenceAdaptiveTopBar(
                elevation = 0.dp,
                title = {
                    Text(
                        text = cleanUiTag(title),
                        style = MaterialTheme.typography.h6,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.cadenceDoubleTapHeaderToTop(
                            enabled = detailGesturePrefs.doubleTapHeaderScrollTop && !detailGridMode,
                            hapticFeedback = detailGesturePrefs.hapticFeedback,
                            onDoubleTapToTop = {
                                detailScope.launch {
                                    if (ext.isLiteSpeed || ext.config.reducedMotion) detailListState.scrollToItem(0)
                                    else detailListState.animateScrollToItem(0)
                                }
                            }
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (onToggleBookmark != null) {
                        IconButton(onClick = onToggleBookmark, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(
                                imageVector = if (isBookmarked) AppIcons.Bookmark else AppIcons.BookmarkAdd,
                                contentDescription = if (isBookmarked) "Remove from Home Shortcuts" else "Add to Home Shortcuts",
                                tint = if (isBookmarked) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface
                            )
                        }
                    }
                    if (tracks.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                showFilterBar = !showFilterBar
                                if (!showFilterBar) filterQuery = ""
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = "Filter Tracks",
                                tint = if (showFilterBar) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface
                            )
                        }
                    }
                    if (supportsReorder) {
                        IconButton(
                            onClick = { reorderMode = !reorderMode },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("playlist_reorder_toggle")
                        ) {
                            Icon(
                                imageVector = if (reorderMode) Icons.Default.Check else AppIcons.SwapVert,
                                contentDescription = if (reorderMode) "Done Reordering" else "Reorder Tracks",
                                tint = if (reorderMode) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface
                            )
                        }
                    }
                    if (onSaveAsPlaylist != null && tracks.isNotEmpty()) {
                        IconButton(onClick = onSaveAsPlaylist, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(AppIcons.PlaylistAdd, contentDescription = "Save Mix as Playlist")
                        }
                    }
                    if (tracks.isNotEmpty()) {
                        IconButton(onClick = { onQueueTracks(tracks) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(AppIcons.QueueMusic, contentDescription = "Add All to Queue")
                        }
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Collection actions")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            if (onToggleBookmark != null) {
                                DropdownMenuItem(onClick = { menuOpen = false; onToggleBookmark() }) {
                                    Text(if (isBookmarked) "Remove from Home Shortcuts" else "Add to Home Shortcuts")
                                }
                            }
                            if (onSaveAsPlaylist != null && tracks.isNotEmpty()) {
                                DropdownMenuItem(onClick = { menuOpen = false; onSaveAsPlaylist() }) {
                                    Text("Save Mix as Playlist")
                                }
                            }
                            if (onAddTracksFromPicker != null) {
                                DropdownMenuItem(onClick = {
                                    menuOpen = false
                                    onAddTracksFromPicker()
                                }) {
                                    Text("Add / Manage Tracks")
                                }
                            }
                            if (onEditSmartRules != null) {
                                DropdownMenuItem(onClick = { menuOpen = false; onEditSmartRules() }) {
                                    Text("Edit Smart Rules")
                                }
                            }
                            if (supportsReorder) {
                                DropdownMenuItem(onClick = {
                                    menuOpen = false
                                    reorderMode = !reorderMode
                                }) {
                                    Text(if (reorderMode) "Done Reordering" else "Reorder Tracks")
                                }
                            }
                            if (onDeduplicate != null && tracks.size > 1) {
                                DropdownMenuItem(onClick = {
                                    menuOpen = false
                                    onDeduplicate()
                                }) {
                                    Text("Remove Duplicates")
                                }
                            }
                            if (tracks.isNotEmpty()) {
                                DropdownMenuItem(onClick = {
                                    menuOpen = false
                                    reorderMode = false
                                    selectedIds = tracks.map { it.id }.toSet()
                                }) {
                                    Text("Select All Tracks")
                                }
                                DropdownMenuItem(onClick = {
                                    menuOpen = false
                                    onPlayNext(tracks)
                                }) {
                                    Text("Play All Next")
                                }
                                DropdownMenuItem(onClick = {
                                    menuOpen = false
                                    onAddToPlaylist(tracks.map { it.id })
                                }) {
                                    Text("Add All to Playlist")
                                }
                                DropdownMenuItem(onClick = {
                                    menuOpen = false
                                    onBatchTagEdit(tracks.map { it.id })
                                }) {
                                    Text("Batch Edit Tags")
                                }
                                DropdownMenuItem(onClick = {
                                    menuOpen = false
                                    onShareTracks(tracks)
                                }) {
                                    Text("Share Tracks")
                                }
                                if (onShareTracklist != null) {
                                    DropdownMenuItem(onClick = {
                                        menuOpen = false
                                        onShareTracklist(title, tracks)
                                    }) {
                                        Text("Share Tracklist as Text")
                                    }
                                }
                            }
                        }
                    }
                }
            )
            Divider(color = ext.dividerColor)
        }

        if (showFilterBar && tracks.isNotEmpty()) {
            CadenceInlineSearchBar(
                query = filterQuery,
                onQueryChange = { filterQuery = it },
                placeholder = "Filter inside $title...",
                resultCount = displayedRows.size
            )
        }

        if (onDeduplicate != null && tracks.size > 1 && !vmSettings.hasDismissedPlaylistDedupHint) {
            val playlistDupCount = remember(tracks) {
                (tracks.size - tracks.distinctBy { it.id }.size)
                    .coerceAtLeast(
                        tracks.size - tracks.distinctBy {
                            TextNormalizer.normalizeForSearch("${it.title}|${it.artist}")
                        }.size
                    )
            }
            if (playlistDupCount > 0) {
                CadenceContextualHintBanner(
                    title = "$playlistDupCount Duplicate Track(s) Here",
                    message = "Remove repeated entries from this playlist in one tap.",
                    icon = AppIcons.ContentCopy,
                    actionLabel = "DEDUPLICATE",
                    onAction = onDeduplicate,
                    onDismiss = {
                        viewModel?.updateSettings { it.copy(hasDismissedPlaylistDedupHint = true) }
                    },
                    horizontalPadding = hPad,
                    bannerTag = "playlist_dedup_hint_banner",
                    actionTag = "playlist_dedup_hint_action_btn",
                    dismissTag = "playlist_dedup_hint_dismiss_btn"
                )
            }
        }

        if (tracks.isEmpty()) {
            CadencePullRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { viewModel?.pullToScanLibrary() },
                enabled = viewModel != null,
                indicatorTag = "detail_pull_refresh",
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                EmptyStateView(
                    title = "No Tracks",
                    subtitle = if (onAddTracksFromPicker != null) {
                        "Browse your library to add songs, albums, or artists to this playlist."
                    } else {
                        "No matching audio files in this collection."
                    },
                    actionLabel = when {
                        onAddTracksFromPicker != null -> "Add Tracks"
                        onEditSmartRules != null -> "Edit Rules"
                        else -> null
                    },
                    onAction = onAddTracksFromPicker ?: onEditSmartRules,
                    scrollable = true,
                    minHeight = 220.dp,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            val gesturePrefs = LocalGesturePrefs.current
            val effectiveCoverItems = remember(playlistCoverItems, tracks) {
                if (!playlistCoverItems.isNullOrEmpty()) {
                    playlistCoverItems
                } else {
                    tracks.asSequence()
                        .filter { !it.artworkUri.isNullOrBlank() || it.hasEmbeddedArtwork }
                        .distinctBy { it.album.trim().lowercase().ifBlank { it.id.toString() } }
                        .take(4)
                        .map { tr ->
                            PlaylistCoverTuple(
                                playlistId = 0L,
                                title = tr.title,
                                artworkUri = tr.artworkUri,
                                contentUri = tr.contentUri
                            )
                        }
                        .toList()
                }
            }
            val totalDurationMs = remember(tracks) { tracks.sumOf { it.durationMs } }
            val formatLabel = remember(tracks) {
                tracks.map { it.format }.filter { it.isNotBlank() }.distinct().take(2).joinToString(" / ")
            }
            val distinctArtistsCount = remember(tracks) {
                tracks.map { it.artist.trim() }.filter { it.isNotBlank() }.distinct().size
            }
            val resolvedSubtitle = remember(descriptionText, subtitle, tracks.size) {
                descriptionText?.takeIf { it.isNotBlank() }
                    ?: subtitle.takeIf { it.isNotBlank() && !it.startsWith("${tracks.size} tracks") }
            }

            val detailFabAction = fabPage?.let { vmSettings.playShuffleFabActionFor(it) } ?: PlayShuffleFabAction.HIDDEN
            val showDetailFab = fabPage != null && viewModel != null &&
                detailFabAction != PlayShuffleFabAction.HIDDEN &&
                displayedRows.isNotEmpty() && selectedIds.isEmpty() && !reorderMode

            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val twoPane = maxWidth >= 760.dp
                val artDim = if (twoPane) 220.dp else if (isCompact) 180.dp else 210.dp

                val collectionHeroPanel: @Composable () -> Unit = {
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
                            if (useIconHeroCover && heroIcon != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ext.tonalSurface,
                                    border = BorderStroke(0.8.dp, ext.subtleBorder),
                                    elevation = 0.dp,
                                    modifier = Modifier
                                        .size(artDim)
                                        .cadenceSpringBackFocusZoom(
                                            enabled = gesturePrefs.pinchCoverFocusZoom,
                                            hapticEnabled = gesturePrefs.hapticFeedback
                                        )
                                        .testTag("collection_hero_icon_cover")
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            shape = androidx.compose.foundation.shape.CircleShape,
                                            color = ext.primaryContainer,
                                            elevation = 0.dp,
                                            modifier = Modifier.size(artDim * 0.56f)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = heroIcon,
                                                    contentDescription = cleanUiTag(title),
                                                    tint = ext.onPrimaryContainer,
                                                    modifier = Modifier.size(artDim * 0.30f)
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                PlaylistCollageArtwork(
                                    items = effectiveCoverItems,
                                    playlistName = title,
                                    highRes = true,
                                    cornerRadius = 10.dp,
                                    modifier = Modifier
                                        .size(artDim)
                                        .cadenceSpringBackFocusZoom(
                                            enabled = gesturePrefs.pinchCoverFocusZoom,
                                            hapticEnabled = gesturePrefs.hapticFeedback
                                        )
                                        .testTag("collection_hero_artwork")
                                )
                            }
                            Spacer(Modifier.height(CadenceSpacing.md))
                            if (!heroBadgeText.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = ext.primaryContainer,
                                    elevation = 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (heroIcon != null) {
                                            Icon(
                                                imageVector = heroIcon,
                                                contentDescription = null,
                                                tint = ext.onPrimaryContainer,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        Text(
                                            text = cleanUiTag(heroBadgeText),
                                            style = MaterialTheme.typography.overline,
                                            color = ext.onPrimaryContainer,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                            }
                            Text(
                                text = cleanUiTag(title),
                                style = MaterialTheme.typography.h6.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!resolvedSubtitle.isNullOrBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = cleanUiTag(resolvedSubtitle),
                                    style = MaterialTheme.typography.body2,
                                    color = ext.subtleText,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                MetadataIconText(AppIcons.MusicNote, "${tracks.size} tracks")
                                MetadataIconText(AppIcons.Schedule, TextNormalizer.formatDuration(totalDurationMs))
                                if (distinctArtistsCount > 1) {
                                    MetadataIconText(AppIcons.Person, "$distinctArtistsCount artists")
                                }
                                if (formatLabel.isNotBlank()) {
                                    MetadataIconText(AppIcons.GraphicEq, formatLabel)
                                }
                            }
                            Spacer(Modifier.height(CadenceSpacing.md))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                            ) {
                                Button(
                                    onClick = { onPlayAll(0, false) },
                                    elevation = if (ext.isLiteSpeed) ButtonDefaults.elevation(0.dp, 0.dp) else ButtonDefaults.elevation(0.dp, 2.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
                                        .testTag("collection_play_all")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    SingleLineButtonLabel("PLAY ALL")
                                }
                                OutlinedButton(
                                    onClick = { onPlayAll(0, true) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
                                        .testTag("collection_shuffle")
                                ) {
                                    Icon(AppIcons.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    SingleLineButtonLabel("SHUFFLE")
                                }
                                when {
                                    onAddTracksFromPicker != null -> {
                                        OutlinedButton(
                                            onClick = onAddTracksFromPicker,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                            modifier = Modifier.cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
                                        ) {
                                            Icon(AppIcons.PlaylistAdd, contentDescription = "Add / Manage Tracks", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    onSaveAsPlaylist != null -> {
                                        OutlinedButton(
                                            onClick = onSaveAsPlaylist,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                            modifier = Modifier.cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
                                        ) {
                                            Icon(AppIcons.PlaylistAdd, contentDescription = "Save Mix as Playlist", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    onEditSmartRules != null -> {
                                        OutlinedButton(
                                            onClick = onEditSmartRules,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                            modifier = Modifier.cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
                                        ) {
                                            Icon(AppIcons.Tune, contentDescription = "Edit Smart Rules", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    else -> {
                                        OutlinedButton(
                                            onClick = { onAddToPlaylist(tracks.map { it.id }) },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                            modifier = Modifier.cadencePressScale(enabled = gesturePrefs.cardQuickGestures)
                                        ) {
                                            Icon(AppIcons.PlaylistAdd, contentDescription = "Add All to Playlist", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val tracksToolbar: @Composable () -> Unit = {
                    val sortLabels = listOf(
                        0 to if (onReorderTracks != null) "Custom Order" else "Default Order",
                        1 to "Title",
                        2 to "Artist",
                        3 to "Most Played",
                        4 to "Duration",
                        5 to "Recently Added"
                    )
                    Surface(
                        color = MaterialTheme.colors.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = hPad, end = CadenceSpacing.xs, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when {
                                    reorderMode && supportsReorder -> "Drag handles to reorder tracks"
                                    filterQuery.isNotBlank() && showFilterBar -> "${displayedRows.size} of ${tracks.size} tracks"
                                    else -> {
                                        val sLabel = sortLabels.firstOrNull { it.first == trackSortIdx }?.second ?: "Default"
                                        val dirLabel = if (trackSortAsc) "Asc" else "Desc"
                                        "${displayedRows.size} tracks • $sLabel ($dirLabel)"
                                    }
                                },
                                style = MaterialTheme.typography.caption.tabular(),
                                color = if (reorderMode && supportsReorder) MaterialTheme.colors.primary else ext.subtleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Box {
                                IconButton(
                                    onClick = { sortMenuOpen = true },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(AppIcons.Sort, contentDescription = "Sort Tracks")
                                }
                                DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                                    sortLabels.forEach { (idx, label) ->
                                        DropdownMenuItem(onClick = {
                                            sortMenuOpen = false
                                            trackSortIdx = idx
                                            trackSortAsc = when (idx) {
                                                3, 4, 5 -> false
                                                else -> true
                                            }
                                            if (idx != 0) reorderMode = false
                                        }) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (trackSortIdx == idx) {
                                                    Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(8.dp))
                                                }
                                                Text(label)
                                            }
                                        }
                                    }
                                    Divider(color = ext.dividerColor)
                                    DropdownMenuItem(onClick = {
                                        sortMenuOpen = false
                                        trackSortAsc = true
                                    }) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = AppIcons.ArrowUpward,
                                                contentDescription = null,
                                                tint = if (trackSortAsc) MaterialTheme.colors.primary else ext.subtleText,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "Ascending",
                                                color = if (trackSortAsc) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface
                                            )
                                            if (trackSortAsc) {
                                                Spacer(Modifier.width(8.dp))
                                                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                    DropdownMenuItem(onClick = {
                                        sortMenuOpen = false
                                        trackSortAsc = false
                                        reorderMode = false
                                    }) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = AppIcons.ArrowDownward,
                                                contentDescription = null,
                                                tint = if (!trackSortAsc) MaterialTheme.colors.primary else ext.subtleText,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "Descending",
                                                color = if (!trackSortAsc) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface
                                            )
                                            if (!trackSortAsc) {
                                                Spacer(Modifier.width(8.dp))
                                                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                            IconButton(
                                onClick = {
                                    reorderMode = false
                                    if (viewModel != null) {
                                        viewModel.updateSettings { it.copy(songsGridMode = !it.songsGridMode) }
                                    } else {
                                        localGridMode = !localGridMode
                                    }
                                },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("detail_view_toggle")
                            ) {
                                Icon(
                                    imageVector = if (detailGridMode) AppIcons.ViewList else AppIcons.GridView,
                                    contentDescription = if (detailGridMode) "Switch to List View" else "Switch to Grid View"
                                )
                            }
                        }
                    }
                }

                val collectionTracksPane: @Composable (Modifier) -> Unit = { paneModifier ->
                    Column(modifier = paneModifier) {
                        if (twoPane) {
                            tracksToolbar()
                            Divider(color = ext.dividerColor)
                        }
                        CadencePullRefreshBox(
                            isRefreshing = isRefreshing,
                            onRefresh = { viewModel?.pullToScanLibrary() },
                            enabled = viewModel != null && !reorderMode,
                            indicatorTag = "detail_pull_refresh",
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        ) {
                            if (detailGridMode) {
                                val gridCols = if (vmSettings.gridColumnCount > 0) {
                                    GridCells.Fixed(vmSettings.gridColumnCount)
                                } else {
                                    GridCells.Adaptive(minSize = if (isCompact) 136.dp else 156.dp)
                                }
                                LazyVerticalGrid(
                                    columns = gridCols,
                                    contentPadding = PaddingValues(
                                        start = hPad,
                                        top = if (twoPane) hPad else 0.dp,
                                        end = hPad,
                                        bottom = if (showDetailFab) 96.dp else hPad
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(if (isCompact) CadenceSpacing.sm else CadenceSpacing.md),
                                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) CadenceSpacing.sm else CadenceSpacing.md),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    if (!twoPane) {
                                        item(span = { GridItemSpan(maxLineSpan) }, key = "collection_grid_hero") {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(bottom = CadenceSpacing.xs)
                                            ) {
                                                collectionHeroPanel()
                                                Divider(color = ext.dividerColor)
                                                tracksToolbar()
                                                Divider(color = ext.dividerColor)
                                            }
                                        }
                                    }
                                    if (displayedRows.isEmpty()) {
                                        item(span = { GridItemSpan(maxLineSpan) }, key = "collection_grid_empty") {
                                            EmptyStateView(
                                                title = "No Matching Tracks",
                                                subtitle = "Try clearing your filter query to view all tracks.",
                                                actionLabel = "Clear Filter",
                                                onAction = { filterQuery = "" },
                                                icon = Icons.Default.Search
                                            )
                                        }
                                    } else {
                                        itemsIndexed(displayedRows, key = { _, row -> "${row.uid}_g" }, contentType = { _, _ -> "track_grid" }) { idx, row ->
                                            val track = row.track
                                            val originalIdx = originalTrackIndexById[track.id] ?: idx
                                            val isSelected = track.id in selectedIds
                                            TrackCardGridItem(
                                                track = track,
                                                isPlayingCurrent = currentTrackId == track.id,
                                                isSelected = isSelected,
                                                selectionMode = selectedIds.isNotEmpty(),
                                                onClick = {
                                                    if (selectedIds.isNotEmpty()) {
                                                        selectedIds = if (isSelected) selectedIds - track.id else selectedIds + track.id
                                                    } else {
                                                        onPlayAll(originalIdx, false)
                                                    }
                                                },
                                                onLongClick = {
                                                    selectedIds = if (isSelected) selectedIds - track.id else selectedIds + track.id
                                                },
                                                onMoreClick = { onTrackMore(track) },
                                                modifier = cadenceAnimateGridItem(!(ext.isLiteSpeed || ext.config.reducedMotion))
                                            )
                                        }
                                    }
                                    if (viewModel != null && onOpenShortcut != null) {
                                        item(span = { GridItemSpan(maxLineSpan) }, key = "detail_grid_shortcuts") {
                                            ScreenFooterShortcutsSection(viewModel = viewModel, onOpenShortcut = onOpenShortcut, horizontalPadding = 0.dp)
                                        }
                                    }
                                }
                            } else {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    LazyColumn(
                                        state = detailListState,
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(bottom = if (showDetailFab) 96.dp else CadenceSpacing.xl)
                                    ) {
                                        if (!twoPane) {
                                            item(key = "collection_hero") {
                                                Column(modifier = Modifier.fillMaxWidth()) {
                                                    collectionHeroPanel()
                                                    Divider(color = ext.dividerColor)
                                                    tracksToolbar()
                                                    Divider(color = ext.dividerColor)
                                                }
                                            }
                                        }
                                        if (displayedRows.isEmpty()) {
                                            item(key = "collection_list_empty") {
                                                EmptyStateView(
                                                    title = "No Matching Tracks",
                                                    subtitle = "Try clearing your filter query to view all tracks.",
                                                    actionLabel = "Clear Filter",
                                                    onAction = { filterQuery = "" },
                                                    icon = Icons.Default.Search
                                                )
                                            }
                                        } else {
                                            itemsIndexed(displayedRows, key = { _, row -> row.uid }, contentType = { _, _ -> "track" }) { idx, row ->
                                                val track = row.track
                                                val originalIdx = originalTrackIndexById[track.id] ?: idx
                                                val isSelected = track.id in selectedIds
                                                if (reorderMode && supportsReorder) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .dragReorderItem(reorderState, row.uid),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        DragReorderHandle(
                                                            reorderState = reorderState,
                                                            itemKey = row.uid,
                                                            contentDescription = "Drag to reorder ${track.title}",
                                                            modifier = Modifier.padding(start = 4.dp).testTag("playlist_drag_handle_${idx}")
                                                        )
                                                        Box(modifier = Modifier.weight(1f)) {
                                                            TrackListItem(
                                                                track = track,
                                                                isPlayingCurrent = currentTrackId == track.id,
                                                                onClick = { onPlayAll(originalIdx, false) },
                                                                onLongClick = {},
                                                                onMoreClick = { onTrackMore(track) },
                                                                onToggleFavorite = { onToggleFavorite(track) },
                                                                onSwipePlayNext = { onPlayNext(listOf(track)) },
                                                                onSwipeAddToQueue = { onQueueTracks(listOf(track)) }
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    TrackListItem(
                                                        track = track,
                                                        isPlayingCurrent = currentTrackId == track.id,
                                                        isSelected = isSelected,
                                                        selectionMode = selectedIds.isNotEmpty(),
                                                        leadingNumber = if (onReorderTracks != null && trackSortIdx == 0 && filterQuery.isBlank()) {
                                                            "${idx + 1}"
                                                        } else null,
                                                        onClick = {
                                                            if (selectedIds.isNotEmpty()) {
                                                                selectedIds = if (isSelected) selectedIds - track.id else selectedIds + track.id
                                                            } else {
                                                                onPlayAll(originalIdx, false)
                                                            }
                                                        },
                                                        onLongClick = {
                                                            selectedIds = if (isSelected) selectedIds - track.id else selectedIds + track.id
                                                        },
                                                        onMoreClick = { onTrackMore(track) },
                                                        onToggleFavorite = { onToggleFavorite(track) },
                                                        onSwipePlayNext = { onPlayNext(listOf(track)) },
                                                        onSwipeAddToQueue = { onQueueTracks(listOf(track)) },
                                                        modifier = cadenceAnimateItem(!(ext.isLiteSpeed || ext.config.reducedMotion))
                                                    )
                                                }
                                            }
                                        }
                                        if (viewModel != null && onOpenShortcut != null) {
                                            item(key = "detail_list_shortcuts") {
                                                ScreenFooterShortcutsSection(viewModel = viewModel, onOpenShortcut = onOpenShortcut, horizontalPadding = hPad)
                                            }
                                        }
                                    }
                                    val trackIndexOffset = if (twoPane) 0 else 1
                                    FastScrollLazyListOverlay(
                                        listState = detailListState,
                                        itemCount = displayedRows.size + trackIndexOffset,
                                        labelForIndex = { idx ->
                                            val tIdx = (idx - trackIndexOffset).coerceIn(0, (displayedRows.size - 1).coerceAtLeast(0))
                                            "#${tIdx + 1}"
                                        }
                                    )
                                }
                            }
                        }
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
                                collectionHeroPanel()
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(0.8.dp)
                                .fillMaxHeight()
                                .background(ext.dividerColor)
                        )
                        collectionTracksPane(Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    collectionTracksPane(Modifier.fillMaxSize())
                }

                if (showDetailFab && fabPage != null && viewModel != null) {
                    PlayShuffleEditableFab(
                        page = fabPage,
                        action = detailFabAction,
                        onExecuteAction = { act ->
                            viewModel.executePlayShuffleFabAction(
                                action = act,
                                tracks = displayedRows.map { it.track },
                                emptyMessage = "No tracks in this collection."
                            )
                        },
                        onChangeDefaultAction = { act ->
                            viewModel.updatePlayShuffleFabAction(fabPage, act)
                        },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = if (!detailGridMode) 20.dp else 16.dp, bottom = 16.dp)
                    )
                }
            }
        }
    }
}
