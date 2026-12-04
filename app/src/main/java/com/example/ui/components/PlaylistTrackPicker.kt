package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.model.SearchFabAction
import com.example.core.model.SmartCombinator
import com.example.core.model.SmartCondition
import com.example.core.model.SmartField
import com.example.core.model.SmartOperator
import com.example.core.model.SmartPlaylistDefinition
import com.example.core.model.SmartRuleGroup
import com.example.core.model.SmartSortSpec
import com.example.core.model.SortDirection
import com.example.core.model.SortField
import com.example.core.util.TextNormalizer
import com.example.data.db.AlbumSummary
import com.example.data.db.ArtistSummary
import com.example.data.db.FolderSummary
import com.example.data.db.GenreSummary
import com.example.data.db.PlaylistCoverTuple
import com.example.data.db.PlaylistWithCount
import com.example.data.db.TrackEntity
import com.example.data.smart.SmartPlaylistEvaluator
import com.example.ui.icons.AppIcons
import com.example.ui.screens.RuleGroupEditorCard
import com.example.ui.screens.searchTracksResultItems
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.cadenceButtonElevation
import com.example.ui.theme.tabular
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class LibraryPickerTab(val label: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists"),
    FOLDERS("Folders"),
    GENRES("Genres")
}

private fun LibraryPickerTab.toSmartField(): SmartField = when (this) {
    LibraryPickerTab.SONGS -> SmartField.TITLE
    LibraryPickerTab.ALBUMS -> SmartField.ALBUM
    LibraryPickerTab.ARTISTS -> SmartField.ARTIST
    LibraryPickerTab.PLAYLISTS -> SmartField.TITLE
    LibraryPickerTab.FOLDERS -> SmartField.FOLDER_PATH
    LibraryPickerTab.GENRES -> SmartField.GENRE
}

private sealed interface LibraryPickerDrill {
    val label: String
    val tracks: List<TrackEntity>

    data class Album(val summary: AlbumSummary, override val tracks: List<TrackEntity>) : LibraryPickerDrill {
        override val label: String get() = summary.album
    }

    data class Artist(val summary: ArtistSummary, override val tracks: List<TrackEntity>) : LibraryPickerDrill {
        override val label: String get() = summary.artist
    }

    data class Playlist(val summary: PlaylistWithCount, override val tracks: List<TrackEntity>) : LibraryPickerDrill {
        override val label: String get() = summary.name
    }

    data class Folder(val summary: FolderSummary, override val tracks: List<TrackEntity>) : LibraryPickerDrill {
        override val label: String get() = summary.folderName
    }

    data class Genre(val summary: GenreSummary, override val tracks: List<TrackEntity>) : LibraryPickerDrill {
        override val label: String get() = summary.genre
    }
}

/**
 * Full-screen Library-style picker reusing the exact Search + Library tab UI
 * (`CadenceInlineSearchBar` + `CadenceStringTabStrip` + `TrackListItem` / `CollectionListRow` / `ArtistRowItem`)
 * with drill-down browsing into Albums, Artists, Playlists, Folders, and Genres.
 */
@Composable
fun CadenceLibraryPickerScreen(
    title: String,
    subtitle: String? = null,
    allTracks: List<TrackEntity> = emptyList(),
    playlists: List<PlaylistWithCount> = emptyList(),
    playlistCoverMap: Map<Long, List<PlaylistCoverTuple>> = emptyMap(),
    playlistTracksById: Map<Long, List<TrackEntity>> = emptyMap(),
    onLoadPlaylistTracks: (suspend (Long) -> List<TrackEntity>)? = null,
    multiSelect: Boolean = true,
    initialSelectedTrackIds: List<Long> = emptyList(),
    allowEmptyConfirm: Boolean = false,
    confirmButtonLabel: String? = null,
    cancelButtonLabel: String = "CANCEL",
    topActionLabel: String? = null,
    customFilterLabel: String? = null,
    customFilterPredicate: ((TrackEntity) -> Boolean)? = null,
    defaultCustomFilterActive: Boolean = false,
    screenTestTag: String = "library_picker_screen",
    searchInputTestTag: String = "library_picker_search",
    confirmButtonTestTag: String = "library_picker_confirm_btn",
    cancelButtonTestTag: String = "library_picker_cancel_btn",
    onConfirmMulti: (List<Long>) -> Unit = {},
    onSelectSingle: (TrackEntity) -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    val tabs = LibraryPickerTab.entries
    var selectedTabIdx by rememberSaveable(title) { mutableIntStateOf(0) }
    val activeTab = tabs[selectedTabIdx.coerceIn(0, tabs.lastIndex)]

    var mainQuery by rememberSaveable(title) { mutableStateOf("") }
    var drillQuery by remember(title) { mutableStateOf("") }
    var songFilterMode by rememberSaveable(title, defaultCustomFilterActive) {
        mutableIntStateOf(if (defaultCustomFilterActive && customFilterPredicate != null) 1 else 0) // 0=All, 1=Custom, 2=Selected
    }
    var activeDrill by remember(title) { mutableStateOf<LibraryPickerDrill?>(null) }
    var showSmartSearchDialog by remember { mutableStateOf(false) }
    var smartFilterDef by remember { mutableStateOf<SmartPlaylistDefinition?>(null) }
    var smartFilterLabel by remember { mutableStateOf<String?>(null) }

    val loadedPlaylistTracks = remember(playlistTracksById) {
        mutableStateMapOf<Long, List<TrackEntity>>().apply {
            putAll(playlistTracksById)
        }
    }

    LaunchedEffect(playlists, onLoadPlaylistTracks) {
        if (onLoadPlaylistTracks != null && playlists.isNotEmpty()) {
            playlists.forEach { pl ->
                if (!loadedPlaylistTracks.containsKey(pl.id)) {
                    val tracks = withContext(Dispatchers.IO) { onLoadPlaylistTracks(pl.id) }
                    loadedPlaylistTracks[pl.id] = tracks
                }
            }
        }
    }

    var selectedTrackIds by rememberSaveable(
        title,
        initialSelectedTrackIds,
        stateSaver = listSaver(
            save = { ArrayList(it) },
            restore = { it.toList() }
        )
    ) { mutableStateOf(initialSelectedTrackIds.distinct()) }

    val selectedIdSet = remember(selectedTrackIds) { selectedTrackIds.toSet() }
    val tracksById = remember(allTracks) { allTracks.associateBy { it.id } }
    val activeQuery = if (activeDrill != null) drillQuery else mainQuery
    val normalizedQuery = remember(activeQuery) { TextNormalizer.normalizeForSearch(activeQuery.trim()) }

    fun matchesTrackQuery(tr: TrackEntity, q: String): Boolean {
        if (q.isBlank()) return true
        val hay = tr.normalizedSearch.ifBlank {
            TextNormalizer.normalizeForSearch("${tr.title} ${tr.artist} ${tr.album} ${tr.genre} ${tr.fileName}")
        }
        return hay.contains(q)
    }

    val scopedTracks = remember(allTracks, smartFilterDef) {
        val def = smartFilterDef ?: return@remember allTracks
        SmartPlaylistEvaluator.evaluateInMemory(allTracks, def)
    }
    val scopedTrackIdSet = remember(scopedTracks) { scopedTracks.map { it.id }.toSet() }

    // Derived collections matching Library structure
    val allAlbums = remember(scopedTracks) {
        scopedTracks
            .groupBy { tr ->
                tr.album.trim().lowercase() to tr.albumArtist.ifBlank { tr.artist }.trim().lowercase()
            }
            .map { (_, list) ->
                val rep = list.first()
                AlbumSummary(
                    album = rep.album,
                    albumArtist = rep.albumArtist.ifBlank { rep.artist },
                    albumId = list.maxOfOrNull { it.albumId } ?: 0L,
                    artworkUri = list.firstNotNullOfOrNull { it.artworkUri?.takeIf(String::isNotBlank) },
                    trackCount = list.size,
                    totalDurationMs = list.sumOf { it.durationMs },
                    year = list.maxOfOrNull { it.year } ?: 0,
                    fallbackContentUri = list.firstOrNull { it.hasEmbeddedArtwork }?.contentUri
                        ?: list.firstOrNull()?.contentUri
                ) to list.sortedWith(compareBy<TrackEntity> { it.discNumber }.thenBy { it.trackNumber }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.first.album })
    }

    val allArtists = remember(scopedTracks) {
        scopedTracks
            .groupBy { it.artist.trim().ifBlank { "Unknown Artist" } }
            .map { (artistName, list) ->
                ArtistSummary(
                    artist = artistName,
                    trackCount = list.size,
                    albumCount = list.map { it.album.trim().lowercase() }.distinct().size,
                    artworkUri = list.firstNotNullOfOrNull { it.artworkUri?.takeIf(String::isNotBlank) },
                    fallbackContentUri = list.firstOrNull { it.hasEmbeddedArtwork }?.contentUri
                        ?: list.firstOrNull()?.contentUri
                ) to list.sortedWith(compareBy<TrackEntity, String>(String.CASE_INSENSITIVE_ORDER) { it.album }.thenBy { it.discNumber }.thenBy { it.trackNumber }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.first.artist })
    }

    val allFolders = remember(scopedTracks) {
        scopedTracks
            .groupBy { it.folderPath.ifBlank { "/" } }
            .map { (path, list) ->
                val repName = list.first().folderName.ifBlank { path.substringAfterLast('/').ifBlank { "Root" } }
                FolderSummary(
                    folderPath = path,
                    folderName = repName,
                    trackCount = list.size,
                    totalDurationMs = list.sumOf { it.durationMs }
                ) to list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.first.folderName })
    }

    val allGenres = remember(scopedTracks) {
        scopedTracks
            .groupBy { it.genre.trim().ifBlank { "Unknown Genre" } }
            .map { (genreName, list) ->
                GenreSummary(
                    genre = genreName,
                    trackCount = list.size,
                    totalDurationMs = list.sumOf { it.durationMs }
                ) to list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.first.genre })
    }

    val customMatchedSongs = remember(scopedTracks, customFilterPredicate) {
        if (customFilterPredicate == null) emptyList() else scopedTracks.filter(customFilterPredicate)
    }

    val selectedTracks = remember(tracksById, selectedTrackIds) {
        selectedTrackIds.mapNotNull { tracksById[it] }
    }

    val filteredSongs = remember(scopedTracks, customMatchedSongs, selectedTracks, selectedIdSet, songFilterMode, normalizedQuery, customFilterPredicate) {
        val base = when {
            songFilterMode == 1 && customFilterPredicate != null -> customMatchedSongs
            songFilterMode == 2 && multiSelect -> selectedTracks
            else -> scopedTracks
        }
        val searched = if (normalizedQuery.isBlank()) base else base.filter { matchesTrackQuery(it, normalizedQuery) }
        if (multiSelect && songFilterMode != 2 && selectedIdSet.isNotEmpty()) {
            searched.sortedByDescending { it.id in selectedIdSet }
        } else searched
    }

    val filteredAlbums = remember(allAlbums, normalizedQuery, selectedIdSet, multiSelect) {
        val searched = if (normalizedQuery.isBlank()) allAlbums else allAlbums.filter { (alb, _) ->
            TextNormalizer.normalizeForSearch("${alb.album} ${alb.albumArtist}").contains(normalizedQuery)
        }
        if (multiSelect && selectedIdSet.isNotEmpty()) {
            searched.sortedByDescending { (_, trs) -> trs.any { it.id in selectedIdSet } }
        } else searched
    }

    val filteredArtists = remember(allArtists, normalizedQuery, selectedIdSet, multiSelect) {
        val searched = if (normalizedQuery.isBlank()) allArtists else allArtists.filter { (art, _) ->
            TextNormalizer.normalizeForSearch(art.artist).contains(normalizedQuery)
        }
        if (multiSelect && selectedIdSet.isNotEmpty()) {
            searched.sortedByDescending { (_, trs) -> trs.any { it.id in selectedIdSet } }
        } else searched
    }

    val filteredPlaylists = remember(playlists, normalizedQuery, smartFilterDef, loadedPlaylistTracks, scopedTrackIdSet, selectedIdSet, multiSelect) {
        val base = if (smartFilterDef == null) {
            playlists
        } else {
            playlists.filter { pl ->
                val cached = loadedPlaylistTracks[pl.id]
                cached == null || cached.any { it.id in scopedTrackIdSet }
            }
        }
        val searched = if (normalizedQuery.isBlank()) base else base.filter { pl ->
            TextNormalizer.normalizeForSearch("${pl.name} ${pl.description}").contains(normalizedQuery)
        }
        if (multiSelect && selectedIdSet.isNotEmpty()) {
            searched.sortedByDescending { pl ->
                loadedPlaylistTracks[pl.id]?.any { it.id in selectedIdSet } == true
            }
        } else searched
    }

    val filteredFolders = remember(allFolders, normalizedQuery, selectedIdSet, multiSelect) {
        val searched = if (normalizedQuery.isBlank()) allFolders else allFolders.filter { (fld, _) ->
            TextNormalizer.normalizeForSearch("${fld.folderName} ${fld.folderPath}").contains(normalizedQuery)
        }
        if (multiSelect && selectedIdSet.isNotEmpty()) {
            searched.sortedByDescending { (_, trs) -> trs.any { it.id in selectedIdSet } }
        } else searched
    }

    val filteredGenres = remember(allGenres, normalizedQuery, selectedIdSet, multiSelect) {
        val searched = if (normalizedQuery.isBlank()) allGenres else allGenres.filter { (g, _) ->
            TextNormalizer.normalizeForSearch(g.genre).contains(normalizedQuery)
        }
        if (multiSelect && selectedIdSet.isNotEmpty()) {
            searched.sortedByDescending { (_, trs) -> trs.any { it.id in selectedIdSet } }
        } else searched
    }

    val drillFilteredTracks = remember(activeDrill, normalizedQuery, smartFilterDef, scopedTrackIdSet, selectedIdSet, multiSelect) {
        val raw = activeDrill?.tracks.orEmpty()
        val scoped = if (smartFilterDef == null) raw else raw.filter { it.id in scopedTrackIdSet }
        val searched = if (normalizedQuery.isBlank()) scoped else scoped.filter { matchesTrackQuery(it, normalizedQuery) }
        if (multiSelect && selectedIdSet.isNotEmpty()) {
            searched.sortedByDescending { it.id in selectedIdSet }
        } else searched
    }

    val tabCandidateIds by remember(
        activeTab,
        filteredSongs,
        filteredAlbums,
        filteredArtists,
        filteredPlaylists,
        filteredFolders,
        filteredGenres,
        smartFilterDef,
        scopedTrackIdSet
    ) {
        derivedStateOf {
            when (activeTab) {
                LibraryPickerTab.SONGS -> filteredSongs.map { it.id }
                LibraryPickerTab.ALBUMS -> filteredAlbums.flatMap { pair -> pair.second.map { it.id } }
                LibraryPickerTab.ARTISTS -> filteredArtists.flatMap { pair -> pair.second.map { it.id } }
                LibraryPickerTab.PLAYLISTS -> filteredPlaylists.flatMap { pl ->
                    val plTracks = loadedPlaylistTracks[pl.id].orEmpty()
                    val matching = if (smartFilterDef == null) plTracks else plTracks.filter { it.id in scopedTrackIdSet }
                    matching.map { it.id }
                }
                LibraryPickerTab.FOLDERS -> filteredFolders.flatMap { pair -> pair.second.map { it.id } }
                LibraryPickerTab.GENRES -> filteredGenres.flatMap { pair -> pair.second.map { it.id } }
            }.distinct()
        }
    }

    fun toggleTrackSelection(trackId: Long) {
        selectedTrackIds = if (trackId in selectedIdSet) {
            selectedTrackIds - trackId
        } else {
            selectedTrackIds + trackId
        }
    }

    fun toggleCollectionSelection(tracks: List<TrackEntity>) {
        if (tracks.isEmpty()) return
        val ids = tracks.map { it.id }
        val allIn = ids.all { it in selectedIdSet }
        selectedTrackIds = if (allIn) {
            val dropSet = ids.toSet()
            selectedTrackIds.filterNot { it in dropSet }
        } else {
            (selectedTrackIds + ids).distinct()
        }
    }

    BackHandler {
        if (activeDrill != null) {
            drillQuery = ""
            activeDrill = null
        } else {
            focusManager.clearFocus()
            onDismiss()
        }
    }

    val hasPreselected = initialSelectedTrackIds.isNotEmpty()
    val canConfirm = allowEmptyConfirm ||
        selectedTrackIds.isNotEmpty() ||
        (hasPreselected && selectedTrackIds != initialSelectedTrackIds.distinct())
    val resolvedConfirmLabel = confirmButtonLabel ?: when {
        selectedTrackIds.isEmpty() && hasPreselected -> "CLEAR TRACKS"
        selectedTrackIds.isEmpty() -> "ADD TRACKS"
        hasPreselected -> "SAVE (${selectedTrackIds.size})"
        else -> "ADD (${selectedTrackIds.size})"
    }

    val songsListState = rememberLazyListState()
    val drillListState = rememberLazyListState()

    if (showSmartSearchDialog) {
        PickerSmartSearchDialog(
            allTracks = allTracks,
            multiSelect = multiSelect,
            initialSelectedIds = selectedIdSet,
            initialField = activeTab.toSmartField(),
            initialDef = smartFilterDef,
            initialLabel = smartFilterLabel,
            onApply = { def, label, updatedSelectedIds ->
                smartFilterDef = def
                smartFilterLabel = label
                if (multiSelect && updatedSelectedIds != null) {
                    val orderedAdded = updatedSelectedIds.filterNot { it in selectedIdSet }
                    selectedTrackIds = (selectedTrackIds.filter { it in updatedSelectedIds } + orderedAdded).distinct()
                }
                showSmartSearchDialog = false
            },
            onSelectSingleTrack = { track ->
                showSmartSearchDialog = false
                focusManager.clearFocus()
                onSelectSingle(track)
            },
            onClear = {
                smartFilterDef = null
                smartFilterLabel = null
                showSmartSearchDialog = false
            },
            onDismiss = { showSmartSearchDialog = false }
        )
    }

    Surface(
        color = MaterialTheme.colors.background,
        elevation = 0.dp,
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag(screenTestTag)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CadenceAdaptiveTopBar(
                elevation = 0.dp,
                title = {
                    Column {
                        Text(
                            text = activeDrill?.label ?: title,
                            style = MaterialTheme.typography.h6,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sub = when {
                            activeDrill != null && multiSelect ->
                                "${activeDrill!!.tracks.size} tracks • ${selectedTrackIds.size} selected"
                            activeDrill != null ->
                                "${activeDrill!!.tracks.size} tracks • Tap a song to select"
                            !subtitle.isNullOrBlank() && multiSelect ->
                                "$subtitle • ${selectedTrackIds.size} selected"
                            !subtitle.isNullOrBlank() -> subtitle
                            multiSelect -> "${selectedTrackIds.size} track(s) selected"
                            else -> "Tap a song to select"
                        }
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.caption.tabular(),
                            color = ext.subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (activeDrill != null) {
                                drillQuery = ""
                                activeDrill = null
                            } else {
                                focusManager.clearFocus()
                                onDismiss()
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("library_picker_nav_btn")
                    ) {
                        Icon(
                            imageVector = if (activeDrill != null) Icons.AutoMirrored.Filled.ArrowBack else Icons.Default.Close,
                            contentDescription = if (activeDrill != null) "Back to ${activeTab.label}" else "Close Picker"
                        )
                    }
                },
                actions = {
                    if (!topActionLabel.isNullOrBlank() && activeDrill == null) {
                        TextButton(
                            onClick = {
                                focusManager.clearFocus()
                                onDismiss()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("library_picker_top_skip_btn")
                        ) {
                            SingleLineButtonLabel(topActionLabel, color = ext.subtleText)
                        }
                    }
                }
            )

            if (activeDrill == null) {
                // Same Library tab strip adapted for picking
                CadenceStringTabStrip(
                    tabs = tabs.map { it.label },
                    selectedIndex = selectedTabIdx,
                    onSelectTab = { idx ->
                        selectedTabIdx = idx
                        focusManager.clearFocus()
                    },
                    tagPrefix = "library_picker_tab_"
                )
            } else {
                // Drill-down collection header bar
                Surface(color = ext.elevatedSurface, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CadenceSpacing.md, vertical = CadenceSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${activeTab.label} / ${cleanUiTag(activeDrill!!.label)}",
                            style = MaterialTheme.typography.caption,
                            color = MaterialTheme.colors.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
            }

            // Same inline search bar used in Search & Library
            val activeCount = when {
                activeDrill != null -> drillFilteredTracks.size
                activeQuery.isBlank() -> null
                else -> when (activeTab) {
                    LibraryPickerTab.SONGS -> filteredSongs.size
                    LibraryPickerTab.ALBUMS -> filteredAlbums.size
                    LibraryPickerTab.ARTISTS -> filteredArtists.size
                    LibraryPickerTab.PLAYLISTS -> filteredPlaylists.size
                    LibraryPickerTab.FOLDERS -> filteredFolders.size
                    LibraryPickerTab.GENRES -> filteredGenres.size
                }
            }
            val searchPlaceholder = when {
                activeDrill != null -> "Search inside ${activeDrill!!.label}..."
                activeTab == LibraryPickerTab.SONGS -> "Search songs, artists, albums..."
                activeTab == LibraryPickerTab.ALBUMS -> "Search albums or album artists..."
                activeTab == LibraryPickerTab.ARTISTS -> "Search artists..."
                activeTab == LibraryPickerTab.PLAYLISTS -> "Search playlists..."
                activeTab == LibraryPickerTab.FOLDERS -> "Search folders..."
                LibraryPickerTab.GENRES == activeTab -> "Search genres..."
                else -> "Search library..."
            }
            CadenceInlineSearchBar(
                query = activeQuery,
                onQueryChange = { q ->
                    if (activeDrill != null) drillQuery = q else mainQuery = q
                },
                placeholder = searchPlaceholder,
                resultCount = activeCount,
                inputTestTag = searchInputTestTag
            )

            if (smartFilterDef != null) {
                Surface(color = ext.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CadenceSpacing.lg, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AppIcons.AutoAwesome,
                            contentDescription = null,
                            tint = ext.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Smart Search: ${smartFilterLabel ?: "Custom Rules"} (${scopedTracks.size} tracks)",
                            style = MaterialTheme.typography.caption.tabular(),
                            color = ext.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                smartFilterDef = null
                                smartFilterLabel = null
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("library_picker_clear_smart_filter_btn")
                        ) {
                            SingleLineButtonLabel("CLEAR FILTER", color = ext.onPrimaryContainer)
                        }
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
            }

            val songFilterTabs = remember(customFilterLabel, customFilterPredicate, multiSelect) {
                buildList {
                    add(0 to "All")
                    if (customFilterLabel != null && customFilterPredicate != null) {
                        add(1 to customFilterLabel)
                    }
                    if (multiSelect) {
                        add(2 to "Selected")
                    }
                }
            }
            if (activeDrill == null && activeTab == LibraryPickerTab.SONGS && songFilterTabs.size > 1) {
                val filterTabTitles = songFilterTabs.map { (mode, baseLabel) ->
                    when (mode) {
                        1 -> if (customMatchedSongs.isNotEmpty()) "$baseLabel (${customMatchedSongs.size})" else baseLabel
                        2 -> if (selectedTrackIds.isNotEmpty()) "$baseLabel (${selectedTrackIds.size})" else baseLabel
                        else -> if (scopedTracks.isNotEmpty()) "$baseLabel (${scopedTracks.size})" else baseLabel
                    }
                }
                val filterTabTags = songFilterTabs.map { (mode, _) ->
                    when (mode) {
                        1 -> "library_picker_custom_filter_tab"
                        2 -> "library_picker_selected_filter_tab"
                        else -> "library_picker_all_filter_tab"
                    }
                }
                val selectedFilterPos = songFilterTabs.indexOfFirst { it.first == songFilterMode }.coerceAtLeast(0)
                CadenceStringTabStrip(
                    tabs = filterTabTitles,
                    selectedIndex = selectedFilterPos,
                    onSelectTab = { idx ->
                        songFilterMode = songFilterTabs.getOrNull(idx)?.first ?: 0
                    },
                    tabTags = filterTabTags,
                    fullWidth = true
                )
            } else if (activeDrill == null && multiSelect && tabCandidateIds.isNotEmpty()) {
                val selectedInTabCount = tabCandidateIds.count { it in selectedIdSet }
                Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (selectedInTabCount > 0) {
                                "$selectedInTabCount of ${tabCandidateIds.size} tracks selected"
                            } else {
                                "${tabCandidateIds.size} tracks in ${activeTab.label.lowercase()}"
                            },
                            style = MaterialTheme.typography.caption.tabular(),
                            color = ext.subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
            }

            val activeCandidateIds = if (activeDrill != null) {
                drillFilteredTracks.map { it.id }
            } else {
                tabCandidateIds
            }
            val showPickerSelectAllFab = multiSelect &&
                (activeCandidateIds.isNotEmpty() || selectedTrackIds.isNotEmpty())
            val showPickerSmartSearchFab = !multiSelect || selectedTrackIds.isEmpty()
            val allActiveSelected = activeCandidateIds.isNotEmpty() &&
                activeCandidateIds.all { it in selectedIdSet }
            val isMainFabClearMode = allActiveSelected || (activeCandidateIds.isEmpty() && selectedTrackIds.isNotEmpty())
            val bottomListPad = when {
                showPickerSelectAllFab && showPickerSmartSearchFab -> 136.dp
                showPickerSelectAllFab || showPickerSmartSearchFab -> 88.dp
                else -> CadenceSpacing.xl
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (activeDrill != null) {
                    if (drillFilteredTracks.isEmpty()) {
                        EmptyStateView(
                            title = if (normalizedQuery.isNotBlank()) "No Matching Songs" else "Collection Is Empty",
                            subtitle = if (normalizedQuery.isNotBlank()) "No songs match \"$activeQuery\"." else "No tracks available in this collection.",
                            icon = Icons.Default.Search
                        )
                    } else {
                        LazyColumn(
                            state = drillListState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = bottomListPad)
                        ) {
                            items(drillFilteredTracks, key = { "lp_drill_${it.id}" }, contentType = { "track" }) { track ->
                                val isChecked = track.id in selectedIdSet
                                TrackListItem(
                                    track = track,
                                    isPlayingCurrent = !multiSelect && isChecked,
                                    isSelected = multiSelect && isChecked,
                                    selectionMode = multiSelect,
                                    showMoreButton = false,
                                    onClick = {
                                        if (multiSelect) {
                                            toggleTrackSelection(track.id)
                                        } else {
                                            focusManager.clearFocus()
                                            onSelectSingle(track)
                                        }
                                    },
                                    onMoreClick = {}
                                )
                            }
                        }
                        FastScrollLazyListOverlay(
                            listState = drillListState,
                            itemCount = drillFilteredTracks.size,
                            labelForIndex = { idx ->
                                drillFilteredTracks.getOrNull(idx)?.title?.firstOrNull()?.uppercaseChar()?.toString() ?: "#"
                            }
                        )
                    }
                } else {
                    when (activeTab) {
                        LibraryPickerTab.SONGS -> {
                            if (filteredSongs.isEmpty()) {
                                EmptyStateView(
                                    title = when {
                                        normalizedQuery.isNotBlank() -> "No Songs Found"
                                        songFilterMode == 2 -> "No Tracks Selected"
                                        songFilterMode == 1 -> "No Matching Tracks"
                                        else -> "Library Is Empty"
                                    },
                                    subtitle = when {
                                        normalizedQuery.isNotBlank() -> "No songs match \"$activeQuery\"."
                                        songFilterMode == 2 -> "Tap songs or browse Albums, Artists, or Playlists to add tracks."
                                        songFilterMode == 1 -> "No tracks matched this filter."
                                        else -> "Scan your audio library first."
                                    },
                                    icon = Icons.Default.Search
                                )
                            } else {
                                LazyColumn(
                                    state = songsListState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = bottomListPad)
                                ) {
                                    items(filteredSongs, key = { "lp_song_${it.id}" }, contentType = { "track" }) { track ->
                                        val isChecked = track.id in selectedIdSet
                                        TrackListItem(
                                            track = track,
                                            isPlayingCurrent = !multiSelect && isChecked,
                                            isSelected = multiSelect && isChecked,
                                            selectionMode = multiSelect,
                                            showMoreButton = false,
                                            onClick = {
                                                if (multiSelect) {
                                                    toggleTrackSelection(track.id)
                                                } else {
                                                    focusManager.clearFocus()
                                                    onSelectSingle(track)
                                                }
                                            },
                                            onMoreClick = {}
                                        )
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

                        LibraryPickerTab.ALBUMS -> {
                            if (filteredAlbums.isEmpty()) {
                                EmptyStateView(
                                    title = "No Albums Found",
                                    subtitle = if (normalizedQuery.isNotBlank()) "No albums match \"$activeQuery\"." else "No indexed albums in library.",
                                    icon = AppIcons.Album
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = bottomListPad)
                                ) {
                                    items(filteredAlbums, key = { (a, _) -> "lp_alb_${a.album}_${a.albumArtist}" }) { (album, tracks) ->
                                        val selectedInAlbum = if (multiSelect) tracks.count { it.id in selectedIdSet } else 0
                                        val allIn = multiSelect && tracks.isNotEmpty() && selectedInAlbum == tracks.size
                                        val albumMeta = when {
                                            selectedInAlbum in 1 until tracks.size -> "$selectedInAlbum/${tracks.size} sel"
                                            album.year > 0 -> album.year.toString()
                                            else -> null
                                        }
                                        CollectionListRow(
                                            title = album.album,
                                            subtitle = "${cleanUiTag(album.albumArtist)} • ${album.trackCount} tracks",
                                            trailingMeta = albumMeta,
                                            artworkUri = album.artworkUri,
                                            fallbackContentUri = album.fallbackContentUri,
                                            placeholderKind = ArtworkKind.ALBUM,
                                            isSelected = allIn,
                                            selectionMode = multiSelect,
                                            showMoreButton = false,
                                            onToggleSelection = { toggleCollectionSelection(tracks) },
                                            checkboxTestTag = "library_picker_toggle_album_${album.albumId}",
                                            onClick = {
                                                drillQuery = ""
                                                activeDrill = LibraryPickerDrill.Album(album, tracks)
                                            },
                                            onLongClick = {
                                                if (multiSelect) toggleCollectionSelection(tracks)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        LibraryPickerTab.ARTISTS -> {
                            if (filteredArtists.isEmpty()) {
                                EmptyStateView(
                                    title = "No Artists Found",
                                    subtitle = if (normalizedQuery.isNotBlank()) "No artists match \"$activeQuery\"." else "No indexed artists in library.",
                                    icon = AppIcons.Person
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = bottomListPad)
                                ) {
                                    items(filteredArtists, key = { (a, _) -> "lp_art_${a.artist}" }) { (artist, tracks) ->
                                        val allIn = multiSelect && tracks.isNotEmpty() && tracks.all { it.id in selectedIdSet }
                                        ArtistRowItem(
                                            artist = artist,
                                            isSelected = allIn,
                                            selectionMode = multiSelect,
                                            showMoreButton = false,
                                            onToggleSelection = { toggleCollectionSelection(tracks) },
                                            checkboxTestTag = "library_picker_toggle_artist_${artist.artist}",
                                            onClick = {
                                                drillQuery = ""
                                                activeDrill = LibraryPickerDrill.Artist(artist, tracks)
                                            },
                                            onLongClick = {
                                                if (multiSelect) toggleCollectionSelection(tracks)
                                            },
                                            onMoreClick = {}
                                        )
                                    }
                                }
                            }
                        }

                        LibraryPickerTab.PLAYLISTS -> {
                            if (filteredPlaylists.isEmpty()) {
                                EmptyStateView(
                                    title = "No Playlists Found",
                                    subtitle = if (normalizedQuery.isNotBlank()) "No playlists match \"$activeQuery\"." else "Create a playlist first to browse its tracks here.",
                                    icon = AppIcons.PlaylistPlay
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = bottomListPad)
                                ) {
                                    items(filteredPlaylists, key = { "lp_pl_${it.id}" }) { pl ->
                                        val cachedRaw = loadedPlaylistTracks[pl.id].orEmpty()
                                        val cachedTracks = if (smartFilterDef == null) cachedRaw else cachedRaw.filter { it.id in scopedTrackIdSet }
                                        val selectedInPl = if (multiSelect) cachedTracks.count { it.id in selectedIdSet } else 0
                                        val allIn = multiSelect && cachedTracks.isNotEmpty() && selectedInPl == cachedTracks.size
                                        fun togglePlaylistRowSelection() {
                                            scope.launch {
                                                val raw = loadedPlaylistTracks[pl.id]
                                                    ?: onLoadPlaylistTracks?.let { loader ->
                                                        withContext(Dispatchers.IO) { loader(pl.id) }.also { loadedPlaylistTracks[pl.id] = it }
                                                    }
                                                    ?: emptyList()
                                                val scoped = if (smartFilterDef == null) raw else raw.filter { it.id in scopedTrackIdSet }
                                                toggleCollectionSelection(scoped)
                                            }
                                        }
                                        CollectionListRow(
                                            title = pl.name,
                                            subtitle = "${pl.trackCount} tracks • ${TextNormalizer.formatDuration(pl.totalDurationMs)}",
                                            trailingMeta = if (selectedInPl in 1 until cachedTracks.size) "$selectedInPl/${cachedTracks.size} sel" else null,
                                            customLeading = {
                                                PlaylistCollageArtwork(
                                                    items = playlistCoverMap[pl.id].orEmpty(),
                                                    playlistName = pl.name,
                                                    modifier = Modifier.size(44.dp),
                                                    cornerRadius = 8.dp
                                                )
                                            },
                                            isSelected = allIn,
                                            selectionMode = multiSelect,
                                            showMoreButton = false,
                                            onToggleSelection = { togglePlaylistRowSelection() },
                                            checkboxTestTag = "library_picker_toggle_playlist_${pl.id}",
                                            onClick = {
                                                scope.launch {
                                                    val tracks = loadedPlaylistTracks[pl.id]
                                                        ?: onLoadPlaylistTracks?.let { loader ->
                                                            withContext(Dispatchers.IO) { loader(pl.id) }.also { loadedPlaylistTracks[pl.id] = it }
                                                        }
                                                        ?: emptyList()
                                                    drillQuery = ""
                                                    activeDrill = LibraryPickerDrill.Playlist(pl, tracks)
                                                }
                                            },
                                            onLongClick = {
                                                if (multiSelect) togglePlaylistRowSelection()
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        LibraryPickerTab.FOLDERS -> {
                            if (filteredFolders.isEmpty()) {
                                EmptyStateView(
                                    title = "No Folders Found",
                                    subtitle = if (normalizedQuery.isNotBlank()) "No folders match \"$activeQuery\"." else "No audio folders indexed.",
                                    icon = AppIcons.Folder
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = bottomListPad)
                                ) {
                                    items(filteredFolders, key = { (f, _) -> "lp_fld_${f.folderPath}" }) { (folder, tracks) ->
                                        val selectedInFolder = if (multiSelect) tracks.count { it.id in selectedIdSet } else 0
                                        val allIn = multiSelect && tracks.isNotEmpty() && selectedInFolder == tracks.size
                                        CollectionListRow(
                                            title = folder.folderName,
                                            subtitle = folder.folderPath,
                                            trailingMeta = if (selectedInFolder in 1 until tracks.size) "$selectedInFolder/${tracks.size} sel" else "${folder.trackCount} tracks",
                                            leadingIcon = AppIcons.Folder,
                                            isSelected = allIn,
                                            selectionMode = multiSelect,
                                            showMoreButton = false,
                                            onToggleSelection = { toggleCollectionSelection(tracks) },
                                            checkboxTestTag = "library_picker_toggle_folder_${folder.folderName}",
                                            onClick = {
                                                drillQuery = ""
                                                activeDrill = LibraryPickerDrill.Folder(folder, tracks)
                                            },
                                            onLongClick = {
                                                if (multiSelect) toggleCollectionSelection(tracks)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        LibraryPickerTab.GENRES -> {
                            if (filteredGenres.isEmpty()) {
                                EmptyStateView(
                                    title = "No Genres Found",
                                    subtitle = if (normalizedQuery.isNotBlank()) "No genres match \"$activeQuery\"." else "No genres indexed.",
                                    icon = AppIcons.Category
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = bottomListPad)
                                ) {
                                    items(filteredGenres, key = { (g, _) -> "lp_gen_${g.genre}" }) { (genre, tracks) ->
                                        val selectedInGenre = if (multiSelect) tracks.count { it.id in selectedIdSet } else 0
                                        val allIn = multiSelect && tracks.isNotEmpty() && selectedInGenre == tracks.size
                                        CollectionListRow(
                                            title = genre.genre,
                                            subtitle = "${genre.trackCount} tracks",
                                            trailingMeta = if (selectedInGenre in 1 until tracks.size) "$selectedInGenre/${tracks.size} sel" else TextNormalizer.formatDuration(genre.totalDurationMs),
                                            leadingIcon = AppIcons.Category,
                                            isSelected = allIn,
                                            selectionMode = multiSelect,
                                            showMoreButton = false,
                                            onToggleSelection = { toggleCollectionSelection(tracks) },
                                            checkboxTestTag = "library_picker_toggle_genre_${genre.genre}",
                                            onClick = {
                                                drillQuery = ""
                                                activeDrill = LibraryPickerDrill.Genre(genre, tracks)
                                            },
                                            onLongClick = {
                                                if (multiSelect) toggleCollectionSelection(tracks)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                ) {
                    val toggleSelectAllOrClear: () -> Unit = {
                        selectedTrackIds = when {
                            activeCandidateIds.isEmpty() -> emptyList()
                            allActiveSelected -> {
                                val drop = activeCandidateIds.toSet()
                                selectedTrackIds.filterNot { it in drop }
                            }
                            else -> (selectedTrackIds + activeCandidateIds).distinct()
                        }
                    }
                    if (showPickerSelectAllFab && !showPickerSmartSearchFab) {
                        SelectAllMainFab(
                            isClearMode = isMainFabClearMode,
                            onToggleSelectAllOrClear = toggleSelectAllOrClear,
                            testTag = "library_picker_select_all_fab"
                        )
                    } else if (showPickerSelectAllFab) {
                        SelectAllMiniFab(
                            allSelected = allActiveSelected,
                            contentDescription = if (isMainFabClearMode) "Clear Selection" else "Select All",
                            onToggleSelectAll = toggleSelectAllOrClear,
                            testTag = "library_picker_select_all_fab"
                        )
                    }
                    if (showPickerSmartSearchFab) {
                        SmartSearchMainFab(
                            isActive = smartFilterDef != null,
                            onClick = { showSmartSearchDialog = true },
                            testTag = "library_picker_smart_search_fab"
                        )
                    }
                }
            }

            if (multiSelect) {
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                Surface(color = ext.elevatedSurface, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.md),
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                    ) {
                        OutlinedButton(
                            onClick = {
                                focusManager.clearFocus()
                                onDismiss()
                            },
                            shape = RoundedCornerShape(CadenceRadius.sm),
                            border = BorderStroke(1.dp, ext.subtleBorder),
                            contentPadding = CadenceButtonDefaults.StandardContentPadding,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                .testTag(cancelButtonTestTag)
                        ) {
                            SingleLineButtonLabel(cancelButtonLabel)
                        }
                        Button(
                            onClick = {
                                if (canConfirm) {
                                    focusManager.clearFocus()
                                    onConfirmMulti(selectedTrackIds)
                                }
                            },
                            enabled = canConfirm,
                            shape = RoundedCornerShape(CadenceRadius.sm),
                            elevation = cadenceButtonElevation(),
                            contentPadding = CadenceButtonDefaults.StandardContentPadding,
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                .testTag(confirmButtonTestTag)
                        ) {
                            Icon(
                                imageVector = if (hasPreselected || allowEmptyConfirm) Icons.Default.Check else Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel(resolvedConfirmLabel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlaylistTrackPickerScreen(
    playlistName: String,
    allTracks: List<TrackEntity> = emptyList(),
    playlists: List<PlaylistWithCount> = emptyList(),
    playlistCoverMap: Map<Long, List<PlaylistCoverTuple>> = emptyMap(),
    playlistTracksById: Map<Long, List<TrackEntity>> = emptyMap(),
    onLoadPlaylistTracks: (suspend (Long) -> List<TrackEntity>)? = null,
    initialSelectedTrackIds: List<Long> = emptyList(),
    @Suppress("UNUSED_PARAMETER") queueTracks: List<TrackEntity> = emptyList(),
    @Suppress("UNUSED_PARAMETER") searchFabAction: SearchFabAction = SearchFabAction.SMART_SEARCH,
    @Suppress("UNUSED_PARAMETER") onChangeSearchFabAction: (SearchFabAction) -> Unit = {},
    onConfirm: (List<Long>) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    CadenceLibraryPickerScreen(
        title = "Pick Tracks",
        subtitle = "To \"$playlistName\"",
        allTracks = allTracks,
        playlists = playlists,
        playlistCoverMap = playlistCoverMap,
        playlistTracksById = playlistTracksById,
        onLoadPlaylistTracks = onLoadPlaylistTracks,
        multiSelect = true,
        initialSelectedTrackIds = initialSelectedTrackIds,
        cancelButtonLabel = "SKIP",
        topActionLabel = "SKIP",
        screenTestTag = "playlist_track_picker_screen",
        searchInputTestTag = "playlist_track_picker_search",
        confirmButtonTestTag = "playlist_track_picker_add_btn",
        cancelButtonTestTag = "playlist_track_picker_skip_btn",
        onConfirmMulti = onConfirm,
        onDismiss = onSkip,
        modifier = modifier
    )
}

@Composable
private fun PickerSmartSearchDialog(
    allTracks: List<TrackEntity>,
    multiSelect: Boolean,
    initialSelectedIds: Set<Long>,
    initialField: SmartField = SmartField.TITLE,
    initialDef: SmartPlaylistDefinition?,
    initialLabel: String?,
    onApply: (SmartPlaylistDefinition, String?, Set<Long>?) -> Unit,
    onSelectSingleTrack: (TrackEntity) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val scope = rememberCoroutineScope()
    val resultsListState = rememberLazyListState()

    val defaultDef = remember(initialField) {
        val defaultOp = when (initialField) {
            SmartField.FAVORITE, SmartField.LYRICS, SmartField.ARTWORK -> SmartOperator.IS_TRUE
            else -> SmartOperator.CONTAINS
        }
        SmartPlaylistDefinition(
            rootGroup = SmartRuleGroup(
                id = UUID.randomUUID().toString(),
                combinator = SmartCombinator.ALL,
                conditions = listOf(
                    SmartCondition(
                        id = UUID.randomUUID().toString(),
                        field = initialField,
                        operator = defaultOp,
                        value = ""
                    )
                )
            ),
            sorts = listOf(SmartSortSpec(SortField.TITLE, SortDirection.ASC)),
            maxResults = 1000
        )
    }
    var draftDef by remember(initialDef) { mutableStateOf(initialDef ?: defaultDef) }
    var draftLabel by remember(initialLabel) { mutableStateOf(initialLabel) }
    var showSortOptions by remember { mutableStateOf(false) }
    var draftSelectedIds by remember(initialSelectedIds) { mutableStateOf(initialSelectedIds) }

    val autocompleteCache = remember(allTracks) {
        val artists = allTracks.mapNotNull { it.artist.trim().takeIf(String::isNotEmpty) }.distinct().sorted()
        val albumArtists = allTracks.mapNotNull { it.albumArtist.trim().takeIf(String::isNotEmpty) }.distinct().sorted()
        val albums = allTracks.mapNotNull { it.album.trim().takeIf(String::isNotEmpty) }.distinct().sorted()
        val composers = allTracks.mapNotNull { it.composer.trim().takeIf(String::isNotEmpty) }.distinct().sorted()
        val genres = allTracks.mapNotNull { it.genre.trim().takeIf(String::isNotEmpty) }.distinct().sorted()
        val folders = allTracks.mapNotNull { it.folderPath.trim().takeIf(String::isNotEmpty) }.distinct().sorted()
        val titles = allTracks.mapNotNull { it.title.trim().takeIf(String::isNotEmpty) }.distinct().sorted()
        mapOf(
            SmartField.ARTIST to artists,
            SmartField.ALBUM_ARTIST to albumArtists.ifEmpty { artists },
            SmartField.ALBUM to albums,
            SmartField.COMPOSER to composers,
            SmartField.GENRE to genres,
            SmartField.FOLDER_PATH to folders,
            SmartField.TITLE to titles
        )
    }

    val results = remember(draftDef, allTracks) {
        SmartPlaylistEvaluator.evaluateInMemory(allTracks, draftDef)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        ConfigureFullScreenEdgeToEdgeDialogWindow(isDarkTheme = ext.isDark)
        val (systemTop, systemBottom) = rememberFullScreenDialogSystemInsets()

        BackHandler(onBack = onDismiss)

        Surface(
            color = MaterialTheme.colors.background,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = systemTop)
                .testTag("picker_smart_search_screen")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
            ) {
                CadenceAdaptiveTopBar(
                    elevation = 0.dp,
                    modifier = Modifier.cadenceDoubleTapHeaderToTop(
                        enabled = gesturePrefs.doubleTapHeaderScrollTop && results.isNotEmpty(),
                        hapticEnabled = gesturePrefs.hapticFeedback
                    ) {
                        scope.launch { resultsListState.scrollToItem(0) }
                    },
                    title = {
                        Text(
                            text = "Smart Rule Search",
                            style = MaterialTheme.typography.h6,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                draftLabel = null
                                draftDef = defaultDef
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset Rules")
                        }
                    }
                )
                Divider(color = ext.dividerColor, thickness = 0.6.dp)

                val showMiniSelectAll = multiSelect && (results.isNotEmpty() || draftSelectedIds.isNotEmpty())
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        state = resultsListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = if (showMiniSelectAll) 80.dp else CadenceSpacing.xxl)
                    ) {
                        item(key = "picker_smart_rules", contentType = "rules") {
                            RuleGroupEditorCard(
                                group = draftDef.rootGroup,
                                depth = 0,
                                onChange = { updatedGroup ->
                                    draftLabel = null
                                    draftDef = draftDef.copy(rootGroup = updatedGroup)
                                },
                                onRemoveGroup = null,
                                suggestionsProvider = { field -> autocompleteCache[field].orEmpty() },
                                autoFocusEmptyField = true
                            )
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        }

                        item(key = "picker_smart_sort_row", contentType = "sort_row") {
                            val primarySort = draftDef.sorts.firstOrNull() ?: SmartSortSpec()
                            var sortMenuOpen by remember { mutableStateOf(false) }
                            Surface(color = ext.elevatedSurface, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { showSortOptions = !showSortOptions }
                                            .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Sort: ${primarySort.field.label} (${if (primarySort.direction == SortDirection.DESC) "Desc" else "Asc"}) • Max ${draftDef.maxResults}",
                                            style = MaterialTheme.typography.caption.tabular(),
                                            color = ext.subtleText,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = if (showSortOptions) AppIcons.ExpandLess else AppIcons.ExpandMore,
                                            contentDescription = "Toggle Sort & Limit",
                                            tint = MaterialTheme.colors.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    if (showSortOptions) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = hPad, end = hPad, bottom = CadenceSpacing.sm)
                                        ) {
                                            Box(modifier = Modifier.weight(1f)) {
                                                OutlinedButton(
                                                    onClick = { sortMenuOpen = true },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    SingleLineButtonLabel(
                                                        text = "Sort: ${primarySort.field.label}",
                                                        style = MaterialTheme.typography.caption,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                                DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                                                    SortField.entries.forEach { sf ->
                                                        DropdownMenuItem(
                                                            onClick = {
                                                                draftDef = draftDef.copy(sorts = listOf(primarySort.copy(field = sf)))
                                                                sortMenuOpen = false
                                                            }
                                                        ) {
                                                            Text(sf.label)
                                                        }
                                                    }
                                                }
                                            }
                                            CadenceFilterChip(
                                                selected = primarySort.direction == SortDirection.DESC,
                                                onClick = {
                                                    val nextDir = if (primarySort.direction == SortDirection.DESC) SortDirection.ASC else SortDirection.DESC
                                                    draftDef = draftDef.copy(sorts = listOf(primarySort.copy(direction = nextDir)))
                                                },
                                                label = if (primarySort.direction == SortDirection.DESC) "Desc" else "Asc"
                                            )
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState())
                                                .padding(start = hPad, end = hPad, bottom = CadenceSpacing.sm)
                                        ) {
                                            listOf(50, 100, 250, 500, 1000).forEach { limitVal ->
                                                CadenceFilterChip(
                                                    selected = draftDef.maxResults == limitVal,
                                                    onClick = { draftDef = draftDef.copy(maxResults = limitVal) },
                                                    label = "Max $limitVal"
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        }

                        searchTracksResultItems(
                            tracks = results,
                            currentTrackId = null,
                            hPad = hPad,
                            keyPrefix = "picker_smart",
                            selectedIds = if (multiSelect) draftSelectedIds else emptySet(),
                            forceSelectionMode = multiSelect,
                            showHeaderPlayActions = false,
                            showMoreButton = false,
                            emptyTitle = "No Matching Tracks",
                            emptySubtitle = "Adjust your rules above to match songs in your library.",
                            emptyActionLabel = "Reset Rules",
                            onEmptyAction = {
                                draftLabel = null
                                draftDef = defaultDef
                            },
                            onScrollToTop = {
                                scope.launch {
                                    if (ext.isLiteSpeed || ext.config.reducedMotion) resultsListState.scrollToItem(0)
                                    else resultsListState.animateScrollToItem(0)
                                }
                            },
                            onPlaySongs = { _, _ -> },
                            onTrackClickOverride = { tr, _ ->
                                if (multiSelect) {
                                    draftSelectedIds = if (tr.id in draftSelectedIds) {
                                        draftSelectedIds - tr.id
                                    } else {
                                        draftSelectedIds + tr.id
                                    }
                                } else {
                                    onSelectSingleTrack(tr)
                                }
                            },
                            onTrackLongClick = if (multiSelect) {
                                { tr ->
                                    draftSelectedIds = if (tr.id in draftSelectedIds) {
                                        draftSelectedIds - tr.id
                                    } else {
                                        draftSelectedIds + tr.id
                                    }
                                }
                            } else null,
                            onToggleFavorite = {},
                            onSwipePlayNext = {},
                            onSwipeAddToQueue = {},
                            onTrackMore = {}
                        )
                    }

                    FastScrollLazyListOverlay(
                        listState = resultsListState,
                        itemCount = results.size,
                        labelForIndex = { idx ->
                            results.getOrNull(idx)?.title?.firstOrNull()?.uppercaseChar()?.toString() ?: "#"
                        }
                    )

                    if (showMiniSelectAll) {
                        val resultIds = results.map { it.id }
                        val allMatchedSelected = resultIds.isNotEmpty() && resultIds.all { it in draftSelectedIds }
                        SelectAllMiniFab(
                            allSelected = allMatchedSelected,
                            contentDescription = if (allMatchedSelected) "Deselect All Matches" else "Select All Matches",
                            onToggleSelectAll = {
                                draftSelectedIds = when {
                                    resultIds.isEmpty() -> emptySet()
                                    allMatchedSelected -> draftSelectedIds - resultIds.toSet()
                                    else -> draftSelectedIds + resultIds
                                }
                            },
                            testTag = "picker_smart_search_select_all_fab",
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(16.dp)
                        )
                    }
                }

                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                Surface(color = ext.elevatedSurface, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = CadenceSpacing.lg,
                                end = CadenceSpacing.lg,
                                top = CadenceSpacing.md,
                                bottom = if (systemBottom > 0.dp) systemBottom + CadenceSpacing.sm else CadenceSpacing.md
                            ),
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                    ) {
                        if (initialDef != null) {
                            OutlinedButton(
                                onClick = onClear,
                                shape = RoundedCornerShape(CadenceRadius.sm),
                                border = BorderStroke(1.dp, ext.subtleBorder),
                                contentPadding = CadenceButtonDefaults.StandardContentPadding,
                                modifier = Modifier
                                    .weight(0.9f)
                                    .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                    .testTag("picker_smart_clear_btn")
                            ) {
                                SingleLineButtonLabel("CLEAR")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(CadenceRadius.sm),
                                border = BorderStroke(1.dp, ext.subtleBorder),
                                contentPadding = CadenceButtonDefaults.StandardContentPadding,
                                modifier = Modifier
                                    .weight(0.9f)
                                    .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                            ) {
                                SingleLineButtonLabel("CANCEL")
                            }
                        }
                        Button(
                            onClick = {
                                onApply(
                                    draftDef,
                                    draftLabel ?: "Custom Rules",
                                    if (multiSelect) draftSelectedIds else null
                                )
                            },
                            shape = RoundedCornerShape(CadenceRadius.sm),
                            elevation = cadenceButtonElevation(),
                            contentPadding = CadenceButtonDefaults.StandardContentPadding,
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                .testTag("picker_smart_apply_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel("APPLY (${results.size})")
                        }
                    }
                }
            }
        }
    }
}

