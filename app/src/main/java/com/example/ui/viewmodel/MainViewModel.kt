package com.example.ui.viewmodel

import android.app.Application
import android.app.PendingIntent
import android.content.ClipData
import android.content.ComponentName
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.CadenceApplication
import com.example.MainActivity
import com.example.R
import com.example.core.model.ArtistArtworkStyle
import com.example.core.model.CollectionSortOption
import com.example.core.model.EditableTrackTags
import com.example.core.model.GeneratedSmartMix
import com.example.core.model.HomeLayoutMode
import com.example.core.model.HomeSectionKey
import com.example.core.model.HomeShortcutItem
import com.example.core.model.HomeShortcutKind
import com.example.core.model.HomeShortcutSorter
import com.example.core.model.HomeCreateFabAction
import androidx.documentfile.provider.DocumentFile
import com.example.core.model.KaraokeAiModelSpec
import com.example.core.model.KaraokeAiModels
import com.example.core.model.KaraokePreset
import com.example.core.model.KaraokeUnloadedSegmentMode
import com.example.core.model.KaraokeVocalMethod
import com.example.core.util.StorageAccessHelper
import com.example.core.model.LibraryFilter
import com.example.core.model.LibraryTabKey
import com.example.core.model.LyricsStorageMode
import com.example.core.model.MetadataCandidate
import com.example.core.model.NavDestinationKey
import com.example.core.model.PlayShuffleFabAction
import com.example.core.model.PlayShuffleFabPage
import com.example.core.model.RatingSystemMode
import com.example.core.model.RepeatModeOption
import com.example.core.model.SearchFabAction
import com.example.core.model.ReviewGenreStat
import com.example.core.model.ReviewPeriodOption
import com.example.core.model.ReviewRankedAlbum
import com.example.core.model.ReviewRankedArtist
import com.example.core.model.ReviewRankedTrack
import com.example.core.model.ListeningReviewSummary
import com.example.core.model.SmartCombinator
import com.example.core.model.SmartCondition
import com.example.core.model.SmartField
import com.example.core.model.SmartFieldKind
import com.example.core.model.SmartOperator
import com.example.core.model.SmartPlaylistDefinition
import com.example.core.model.SmartRuleGroup
import com.example.core.model.SmartSortSpec
import com.example.core.model.SmartViewCategory
import com.example.core.model.SortDirection
import com.example.core.model.SortField
import com.example.core.model.ThemeBaseMode
import com.example.core.model.ThemeConfig
import com.example.data.metadata.MetadataLookupResult
import com.example.data.lyrics.LyricsLookupResult
import com.example.data.tagger.TagWriteOutcome
import com.example.player.AudioVibeAnalyzer
import com.example.player.DownloadedModelInfo
import com.example.player.LyricsOverlayService
import com.example.player.ModelDownloadStatus
import com.example.player.MusicalKeyInfo
import com.example.player.NeuralSeparationState
import com.example.player.QueueFlowOrganizer
import com.example.player.QuickVibePreset
import com.example.player.TrackVibeProfile
import com.example.player.VibeAnalyzer
import com.example.player.VibeCategory
import com.example.player.WhiteNoiseConfig
import com.example.player.WhiteNoiseEngine
import com.example.player.WhiteNoisePreset
import com.example.ui.components.ArtworkBitmapMemoryCache
import com.example.ui.components.ArtworkRevisionRegistry
import com.example.ui.components.FailedArtworkUriCache
import com.example.ui.components.NoEmbeddedArtUriCache
import com.example.ui.components.invalidateTrackArtworkCache
import com.example.ui.components.loadOriginalArtworkBytes
import com.example.ui.components.loadTrackArtworkBitmap
import com.example.ui.components.prepareArtworkBytesForEmbed
import com.example.ui.theme.AdaptivePerformanceMonitor
import com.example.ui.theme.ArtworkPaletteColors
import com.example.ui.theme.contrastOnColor
import com.example.ui.theme.extractArtworkPalette
import com.example.ui.theme.isVocalRemoverSupportedDevice as isDeviceVocalRemoverSupported
import com.example.ui.theme.resolveCadenceTonalPalette
import com.example.widget.CadenceWidgetUpdater
import com.example.core.util.TextNormalizer
import com.example.data.db.AlbumSummary
import com.example.data.db.ArtistSummary
import com.example.data.db.CustomThemeEntity
import com.example.data.db.DailyListeningSummary
import com.example.data.db.EqualizerPresetEntity
import com.example.data.db.FolderSummary
import com.example.data.db.GenreSummary
import com.example.data.db.LyricsSearchTuple
import com.example.data.db.PlaybackHistoryEntity
import com.example.data.db.PlaylistCoverTuple
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistWithCount
import com.example.data.db.SmartPlaylistEntity
import com.example.data.db.TrackEntity
import com.example.data.db.isDemoTrack
import com.example.data.tagger.AudioSnippetTrimmer
import com.example.data.db.YearSummary
import com.example.data.preferences.AppSettingsSnapshot
import com.example.data.preferences.ScreenSortPreference
import com.example.data.smart.SmartPlaylistEvaluator
import com.example.data.update.GitHubReleaseInfo
import com.example.data.update.GitHubUpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.math.abs

private val SLUG_REGEX = Regex("[^a-z0-9]")
private val LOSSLESS_FORMATS = setOf("FLAC", "ALAC", "WAV", "AIFF", "APE")
private val LOSSLESS_DUP_FORMATS = setOf("FLAC", "ALAC", "WAV", "AIFF")
private val AAC_OPUS_DUP_FORMATS = setOf("OPUS", "M4A", "AAC")
private val AAC_OPUS_FORMATS = setOf("M4A", "AAC", "MP4", "OGG", "OPUS")
private val TAG_FIX_NOISE_REGEX = Regex(
    "\\s*[\\[(](official\\s*(video|audio|lyric\\s*video|hd)|lyrics?|320\\s*kbps|flac|hq|mp3|explicit|remaster(ed)?)[])]\\s*",
    RegexOption.IGNORE_CASE
)
private val TAG_FIX_MULTI_SPACE_REGEX = Regex("\\s{2,}")
private val TAG_FIX_TRACK_PREFIX_REGEX = Regex("^(\\d{1,2})\\s*[._\\-)]\\s*(.+)$")
private val GENERIC_FOLDER_NAMES = setOf("music", "download", "downloads", "audio", "songs", "tracks", "internal storage", "0")

data class HomeShelvesState(
    val continueTracks: List<TrackEntity> = emptyList(),
    val recentPlayed: List<TrackEntity> = emptyList(),
    val recentAdded: List<TrackEntity> = emptyList(),
    val mostPlayed: List<TrackEntity> = emptyList(),
    val favorites: List<TrackEntity> = emptyList(),
    val forgottenGems: List<TrackEntity> = emptyList(),
    val localDiscoveryMix: List<TrackEntity> = emptyList(),
    val unfinishedAlbums: List<AlbumSummary> = emptyList()
)

data class SearchMatchesState(
    val artists: List<ArtistSummary> = emptyList(),
    val albums: List<AlbumSummary> = emptyList(),
    val playlists: List<PlaylistWithCount> = emptyList(),
    val folders: List<FolderSummary> = emptyList()
)

data class InsightArtistStat(
    val name: String,
    val listenMs: Long,
    val plays: Int,
    val trackCount: Int,
    val artworkUri: String?
)

data class InsightAlbumStat(
    val album: String,
    val albumArtist: String,
    val listenMs: Long,
    val plays: Int,
    val trackCount: Int,
    val artworkUri: String?,
    val fallbackUri: String?
)

data class InsightGenreStat(
    val genre: String,
    val trackCount: Int,
    val listenMs: Long
)

data class InsightFormatSegment(
    val label: String,
    val count: Int
)

data class InsightsSummaryUiState(
    val totalPlays: Int = 0,
    val totalSkips: Int = 0,
    val completionRate: Int = 100,
    val chartDays: List<DailyListeningSummary> = emptyList(),
    val weeklyListenMs: Long = 0L,
    val activeDayStreak: Int = 0,
    val topArtists: List<InsightArtistStat> = emptyList(),
    val topAlbums: List<InsightAlbumStat> = emptyList(),
    val topTracks: List<TrackEntity> = emptyList(),
    val topGenres: List<InsightGenreStat> = emptyList(),
    val losslessCount: Int = 0,
    val formatDist: List<InsightFormatSegment> = emptyList(),
    val totalTrackCount: Int = 0
)

data class DuplicateTrackGroup(
    val groupKey: String,
    val matchReason: String,
    val tracks: List<TrackEntity>,
    val recommendedKeepId: Long
)

data class DeduplicatorState(
    val isScanning: Boolean = false,
    val hasScanned: Boolean = false,
    val groups: List<DuplicateTrackGroup> = emptyList(),
    val potentialSavingsBytes: Long = 0L,
    val statusText: String = ""
)

data class TagFixProposal(
    val track: TrackEntity,
    val proposedTags: EditableTrackTags,
    val changesSummary: List<String>,
    val artworkUrl: String? = null,
    val confidence: Float = 1.0f,
    val sourceLabel: String = "Offline Cleanup",
    val selected: Boolean = true
)

data class AutoTagFixerState(
    val isRunning: Boolean = false,
    val processed: Int = 0,
    val total: Int = 0,
    val statusText: String = "",
    val proposals: List<TagFixProposal> = emptyList()
)

data class BatchLyricFetchState(
    val isRunning: Boolean = false,
    val processed: Int = 0,
    val total: Int = 0,
    val syncedFound: Int = 0,
    val plainFound: Int = 0,
    val skipped: Int = 0,
    val failed: Int = 0,
    val currentTrackTitle: String = "",
    val summaryText: String = ""
)

data class ArtistArtworkSearchState(
    val artistName: String = "",
    val isSearching: Boolean = false,
    val candidates: List<MetadataCandidate> = emptyList(),
    val statusText: String = ""
)

data class MergeJobState(
    val isMerging: Boolean = false,
    val isInBackground: Boolean = false,
    val doneCount: Int = 0,
    val totalCount: Int = 0,
    val outputLabel: String = "",
    val statusText: String = "",
    val isFinished: Boolean = false,
    val isSuccess: Boolean = false
)

data class PostCreatePlaylistTrackPickerState(
    val playlistId: Long,
    val playlistName: String,
    val preselectedTrackIds: List<Long> = emptyList(),
    val playlistDescription: String = ""
)

data class DemoModeUiState(
    val isLoading: Boolean = false,
    val statusText: String = "",
    val errorText: String? = null,
    val demoTrackCount: Int = 0
)

data class VibeBatchScanState(
    val isScanning: Boolean = false,
    val scannedCount: Int = 0,
    val totalCount: Int = 0,
    val updatedCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    val container = (application as CadenceApplication).container
    private val db by lazy(LazyThreadSafetyMode.NONE) { container.database }
    private val json by lazy(LazyThreadSafetyMode.NONE) { Json { ignoreUnknownKeys = true; encodeDefaults = true } }

    private val initialCachedSettings = container.settingsRepository.cachedSnapshot

    val settings: StateFlow<AppSettingsSnapshot> = container.settingsRepository.settingsFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            initialCachedSettings ?: container.settingsRepository.initialFallbackSnapshot()
        )

    val settingsLoaded: StateFlow<Boolean> = container.settingsRepository.settingsFlow
        .map { true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialCachedSettings != null)

    val statsLoaded: StateFlow<Boolean> = db.trackDao().observeLibraryStats()
        .map { true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val playbackState = container.playerConnection.uiState
    val playbackProgress = container.playerConnection.progressState
    private val _demoModeUiState = MutableStateFlow(DemoModeUiState())
    val demoModeUiState: StateFlow<DemoModeUiState> = _demoModeUiState.asStateFlow()
    val lyricsSyncState by lazy(LazyThreadSafetyMode.NONE) { container.lyricsSyncEngine.state }
    val scanState by lazy(LazyThreadSafetyMode.NONE) { container.libraryScanner.scanState }
    val isLibraryRefreshing: StateFlow<Boolean> by lazy(LazyThreadSafetyMode.NONE) {
        combine(container.libraryScanner.scanState, _demoModeUiState) { scan, demo ->
            scan.isScanning || demo.isLoading
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    }
    val eqState by lazy(LazyThreadSafetyMode.NONE) { container.audioEffectsController.state }
    val spectrumBands: StateFlow<FloatArray> by lazy(LazyThreadSafetyMode.NONE) {
        container.realtimeSpectrumAudioProcessor.spectrumBands
    }
    private val _vibeBatchScanState = MutableStateFlow(VibeBatchScanState())
    val vibeBatchScanState: StateFlow<VibeBatchScanState> = _vibeBatchScanState.asStateFlow()
    private val sessionAnalyzedVibeIds = java.util.Collections.synchronizedSet(HashSet<Long>())
    val currentTrackVibe: StateFlow<TrackVibeProfile?> by lazy(LazyThreadSafetyMode.NONE) {
        playbackState
            .map { it.currentTrack }
            .distinctUntilChanged { a, b ->
                a?.id == b?.id &&
                    a?.bpm == b?.bpm &&
                    a?.musicalKey == b?.musicalKey &&
                    a?.genre == b?.genre &&
                    a?.grouping == b?.grouping
            }
            .map { track -> track?.let { VibeAnalyzer.analyze(it) } }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    }
    val playbackErrors by lazy(LazyThreadSafetyMode.NONE) { container.playbackDiagnostics.errors }
    val lastPlaybackBanner by lazy(LazyThreadSafetyMode.NONE) { container.playbackDiagnostics.lastErrorMessage }
    val karaokeDownloadedModels: StateFlow<Map<String, DownloadedModelInfo>> by lazy(LazyThreadSafetyMode.NONE) {
        container.karaokeModelManager.downloadedModels
    }
    val karaokeModelDownloadStatus: StateFlow<ModelDownloadStatus> by lazy(LazyThreadSafetyMode.NONE) {
        container.karaokeModelManager.downloadStatus
    }
    val karaokeStemCacheBytes: StateFlow<Long> by lazy(LazyThreadSafetyMode.NONE) {
        container.karaokeModelManager.stemCacheBytes
    }
    val neuralSeparationState: StateFlow<NeuralSeparationState> by lazy(LazyThreadSafetyMode.NONE) {
        container.neuralVocalSeparator.state
    }
    val activeLiveNeuralSession: StateFlow<com.example.player.LiveNeuralStemSession?> by lazy(LazyThreadSafetyMode.NONE) {
        container.neuralVocalSeparator.activeLiveSession
    }
    val vocalStemPlaybackStatus: StateFlow<com.example.player.VocalStemPlaybackStatus> by lazy(LazyThreadSafetyMode.NONE) {
        container.neuralVocalSeparator.playbackStatus
    }
    private val _latestInstrumentalExport = MutableStateFlow<com.example.player.InstrumentalExportEvent?>(null)
    val latestInstrumentalExport: StateFlow<com.example.player.InstrumentalExportEvent?> = _latestInstrumentalExport.asStateFlow()

    private val _pendingPlaylistTrackPicker = MutableStateFlow<PostCreatePlaylistTrackPickerState?>(null)
    val pendingPlaylistTrackPicker: StateFlow<PostCreatePlaylistTrackPickerState?> = _pendingPlaylistTrackPicker.asStateFlow()

    val githubUpdateState: StateFlow<GitHubUpdateState> by lazy(LazyThreadSafetyMode.NONE) {
        container.githubUpdateManager.state
    }
    private val _showAppUpdateDialog = MutableStateFlow(false)
    val showAppUpdateDialog: StateFlow<Boolean> = _showAppUpdateDialog.asStateFlow()
    private val _dismissedUpdateTag = MutableStateFlow<String?>(null)
    val dismissedUpdateTag: StateFlow<String?> = _dismissedUpdateTag.asStateFlow()
    private var githubUpdateJob: Job? = null
    private var autoUpdateCheckStarted = false

    private fun <T> Flow<T>.debounceAfterFirst(waitMs: Long): Flow<T> = flow {
        var emittedFirst = false
        debounce {
            if (!emittedFirst) {
                emittedFirst = true
                0L
            } else {
                waitMs
            }
        }.collect { emit(it) }
    }

    private fun tracksSameAlbumStructure(a: List<TrackEntity>, b: List<TrackEntity>): Boolean {
        if (a === b) return true
        if (a.size != b.size) return false
        for (i in a.indices) {
            val x = a[i]
            val y = b[i]
            if (x.id != y.id ||
                x.album != y.album ||
                x.albumArtist != y.albumArtist ||
                x.artist != y.artist ||
                x.albumId != y.albumId ||
                x.artworkUri != y.artworkUri ||
                x.year != y.year ||
                x.durationMs != y.durationMs ||
                x.hasEmbeddedArtwork != y.hasEmbeddedArtwork ||
                x.contentUri != y.contentUri
            ) return false
        }
        return true
    }

    private fun tracksSameArtistStructure(a: List<TrackEntity>, b: List<TrackEntity>): Boolean {
        if (a === b) return true
        if (a.size != b.size) return false
        for (i in a.indices) {
            val x = a[i]
            val y = b[i]
            if (x.id != y.id ||
                x.artist != y.artist ||
                x.albumArtist != y.albumArtist ||
                x.composer != y.composer ||
                x.album != y.album ||
                x.artworkUri != y.artworkUri ||
                x.hasEmbeddedArtwork != y.hasEmbeddedArtwork ||
                x.contentUri != y.contentUri ||
                x.playCount != y.playCount
            ) return false
        }
        return true
    }

    private fun tracksSameMixAndStatsStructure(a: List<TrackEntity>, b: List<TrackEntity>): Boolean {
        if (a === b) return true
        if (a.size != b.size) return false
        for (i in a.indices) {
            val x = a[i]
            val y = b[i]
            if (x.id != y.id ||
                x.title != y.title ||
                x.artist != y.artist ||
                x.album != y.album ||
                x.albumArtist != y.albumArtist ||
                x.genre != y.genre ||
                x.grouping != y.grouping ||
                x.bpm != y.bpm ||
                x.musicalKey != y.musicalKey ||
                x.year != y.year ||
                x.format != y.format ||
                x.bitDepth != y.bitDepth ||
                x.durationMs != y.durationMs ||
                x.dateAddedSec != y.dateAddedSec ||
                x.playCount != y.playCount ||
                x.skipCount != y.skipCount ||
                x.totalListenMs != y.totalListenMs ||
                x.lastPlayedAt != y.lastPlayedAt ||
                (x.lastResumePosMs > 15_000L) != (y.lastResumePosMs > 15_000L) ||
                x.isFavorite != y.isFavorite ||
                x.rating != y.rating ||
                x.artworkUri != y.artworkUri ||
                x.hasEmbeddedArtwork != y.hasEmbeddedArtwork ||
                x.contentUri != y.contentUri
            ) return false
        }
        return true
    }

    private fun tracksSameSmartViewStructure(a: List<TrackEntity>, b: List<TrackEntity>): Boolean {
        if (a === b) return true
        if (a.size != b.size) return false
        for (i in a.indices) {
            val x = a[i]
            val y = b[i]
            if (x.id != y.id ||
                x.title != y.title ||
                x.artist != y.artist ||
                x.album != y.album ||
                x.albumArtist != y.albumArtist ||
                x.genre != y.genre ||
                x.year != y.year ||
                x.format != y.format ||
                x.bitDepth != y.bitDepth ||
                x.sampleRateHz != y.sampleRateHz ||
                x.channels != y.channels ||
                x.durationMs != y.durationMs ||
                x.fileSizeBytes != y.fileSizeBytes ||
                x.bitrateKbps != y.bitrateKbps ||
                x.dateAddedSec != y.dateAddedSec ||
                x.playCount != y.playCount ||
                x.skipCount != y.skipCount ||
                x.totalListenMs != y.totalListenMs ||
                x.lastPlayedAt != y.lastPlayedAt ||
                x.isFavorite != y.isFavorite ||
                x.rating != y.rating ||
                x.artworkUri != y.artworkUri ||
                x.hasEmbeddedArtwork != y.hasEmbeddedArtwork ||
                x.hasLyrics != y.hasLyrics ||
                x.contentUri != y.contentUri
            ) return false
        }
        return true
    }

    val allTracks: StateFlow<List<TrackEntity>> = db.trackDao().observeAllTracks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albums: StateFlow<List<AlbumSummary>> = combine(
        allTracks.distinctUntilChanged(::tracksSameAlbumStructure).debounceAfterFirst(120),
        settings.map { it.groupByAlbumArtist to it.mergeDuplicateAlbumsIgnoreCase }.distinctUntilChanged()
    ) { tracks, (groupByAlbumArtist, mergeIgnoreCase) ->
        groupTracksToAlbumSummaries(
            tracks = tracks,
            groupByAlbumArtist = groupByAlbumArtist,
            mergeIgnoreCase = mergeIgnoreCase
        ).sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.album })
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun aggregateArtists(
        tracks: List<TrackEntity>,
        skipIfBlank: Boolean = false,
        splitEnabled: Boolean = true,
        fieldSelector: (TrackEntity) -> String
    ): List<ArtistSummary> = aggregateArtistsCore(tracks, skipIfBlank, splitEnabled, fieldSelector)

    val artists: StateFlow<List<ArtistSummary>> = combine(
        allTracks.distinctUntilChanged(::tracksSameArtistStructure).debounceAfterFirst(120),
        settings.map { it.splitArtistNamesEnabled }.distinctUntilChanged()
    ) { tracks, splitEnabled ->
        aggregateArtists(tracks, splitEnabled = splitEnabled) { it.artist }
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albumArtists: StateFlow<List<ArtistSummary>> = combine(
        allTracks.distinctUntilChanged(::tracksSameArtistStructure).debounceAfterFirst(120),
        settings.map { it.splitArtistNamesEnabled }.distinctUntilChanged()
    ) { tracks, splitEnabled ->
        aggregateArtists(tracks, splitEnabled = splitEnabled) { it.albumArtist.ifBlank { it.artist } }
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val genres: StateFlow<List<GenreSummary>> = db.trackDao().observeGenres()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val composers: StateFlow<List<ArtistSummary>> = combine(
        allTracks.distinctUntilChanged(::tracksSameArtistStructure).debounceAfterFirst(120),
        settings.map { it.splitArtistNamesEnabled }.distinctUntilChanged()
    ) { tracks, splitEnabled ->
        aggregateArtists(tracks, skipIfBlank = true, splitEnabled = splitEnabled) { it.composer }
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val years: StateFlow<List<YearSummary>> = db.trackDao().observeYears()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders: StateFlow<List<FolderSummary>> = db.trackDao().observeFolders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<PlaylistWithCount>> = db.playlistDao().observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlistCoverMap: StateFlow<Map<Long, List<PlaylistCoverTuple>>> = db.playlistDao()
        .observeAllPlaylistCoverTracks()
        .map { rows ->
            rows.groupBy { it.playlistId }
                .mapValues { (_, items) -> items.take(4) }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val smartPlaylists: StateFlow<List<SmartPlaylistEntity>> = db.playlistDao().observeSmartPlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val queueItems = db.queueDao().observeQueue()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val queueHistory = db.queueDao().observeQueueHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val libraryStats = db.trackDao().observeLibraryStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val dailyStats = db.historyAndStatsDao().observeDailyStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playbackHistory: StateFlow<List<PlaybackHistoryEntity>> = db.historyAndStatsDao().observeAllPlaybackHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customThemes: StateFlow<List<CustomThemeEntity>> = db.customizationAndCacheDao().observeCustomThemes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customEqPresets: StateFlow<List<EqualizerPresetEntity>> = db.customizationAndCacheDao().observeEqPresets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val scanFolders = db.customizationAndCacheDao().observeScanFolders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchHistory = db.customizationAndCacheDao().observeSearchHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tagEditHistory = db.customizationAndCacheDao().observeTagHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Personalized Auto-Generated Smart Mixes based on listening habits, primary artists, genres, eras, audio fidelity, and user tags/moods
    val personalizedMixes: StateFlow<List<GeneratedSmartMix>> = combine(
        allTracks.distinctUntilChanged(::tracksSameMixAndStatsStructure).debounceAfterFirst(220),
        settings.map { it.ratingSystemMode }.distinctUntilChanged()
    ) { tracks, ratingMode ->
        computePersonalizedMixesCore(tracks, ratingMode)
    }
        .conflate()
        .flowOn(Dispatchers.Default)
        .onEach { liveMixes ->
            if (liveMixes.isNotEmpty()) {
                viewModelScope.launch(Dispatchers.IO) {
                    val curHistory = settings.value.generatedMixHistory
                    val merged = (liveMixes + curHistory).distinctBy { it.id }.take(40)
                    val changed = curHistory.size != merged.size ||
                        curHistory.indices.any { idx ->
                            val a = curHistory[idx]
                            val b = merged[idx]
                            a.id != b.id || a.title != b.title || a.trackIds != b.trackIds
                        }
                    if (changed) {
                        container.settingsRepository.updateSettings { it.copy(generatedMixHistory = merged) }
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allHistoricalMixes: StateFlow<List<GeneratedSmartMix>> = combine(
        personalizedMixes,
        settings.map { it.generatedMixHistory }.distinctUntilChanged()
    ) { live, history ->
        (live + history).distinctBy { it.id }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            container.neuralVocalSeparator.exportEvents.collect { event ->
                _latestInstrumentalExport.value = event
                showMessage(event.message)
            }
        }
        viewModelScope.launch {
            container.playerConnection.demoModeNotice.collect { notice ->
                if (!notice.isNullOrBlank()) {
                    showMessage(notice)
                    container.playerConnection.dismissDemoModeNotice()
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            val demoCount = db.trackDao().getAvailableDemoTrackCount()
            if (demoCount > 0) {
                _demoModeUiState.value = _demoModeUiState.value.copy(
                    demoTrackCount = demoCount,
                    statusText = "Loaded $demoCount random tracks from iTunes Search API."
                )
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            playbackState
                .map { it.currentTrack }
                .distinctUntilChanged { a, b -> a?.id == b?.id }
                .collect { track ->
                    if (track != null &&
                        track.id > 0L &&
                        !track.isDemoTrack() &&
                        !WhiteNoiseEngine.isWhiteNoiseTrack(track) &&
                        (track.bpm <= 0 || track.musicalKey.isBlank()) &&
                        sessionAnalyzedVibeIds.add(track.id)
                    ) {
                        val analyzed = AudioVibeAnalyzer.analyzeTrackAudio(getApplication(), track)
                        if (analyzed != null && (analyzed.bpm > 0 || analyzed.musicalKey.isNotBlank())) {
                            db.trackDao().updateInferredBpmAndKeyIfMissing(
                                trackId = track.id,
                                bpm = analyzed.bpm,
                                musicalKey = analyzed.musicalKey
                            )
                        }
                    }
                }
        }
        viewModelScope.launch(Dispatchers.IO) {
            combine(
                allTracks.map { tracks ->
                    tracks.count {
                        it.id > 0L &&
                            !it.isDemoTrack() &&
                            !WhiteNoiseEngine.isWhiteNoiseTrack(it) &&
                            (it.bpm <= 0 || it.musicalKey.isBlank()) &&
                            it.id !in sessionAnalyzedVibeIds
                    }
                }.distinctUntilChanged(),
                scanState.map { it.isScanning }.distinctUntilChanged()
            ) { pendingCount, scanning ->
                !scanning && pendingCount > 0
            }
                .debounce(900L)
                .distinctUntilChanged()
                .collect { shouldAutoScan ->
                    if (shouldAutoScan && !_vibeBatchScanState.value.isScanning) {
                        scheduleAutoScanBpmAndKey()
                    }
                }
        }
    }

    fun observeTrackById(trackId: Long): Flow<TrackEntity?> = db.trackDao().observeTrackById(trackId)

    val mixCoverMap: StateFlow<Map<String, List<PlaylistCoverTuple>>> = combine(
        allHistoricalMixes,
        allTracks.distinctUntilChanged(::tracksSameAlbumStructure).debounceAfterFirst(220)
    ) { mixes, tracks ->
        if (mixes.isEmpty() || tracks.isEmpty()) {
            emptyMap()
        } else {
            val byId = tracks.associateBy { it.id }
            mixes.associate { mix ->
                val mixTracks = mix.trackIds.mapNotNull { byId[it] }
                val distinctAlbums = mixTracks
                    .distinctBy { it.album.trim().lowercase().ifBlank { it.id.toString() } }
                    .take(4)
                val chosen = if (distinctAlbums.size >= 4) distinctAlbums else mixTracks.take(4)
                mix.id to chosen.map { tr ->
                    PlaylistCoverTuple(
                        playlistId = 0L,
                        artworkUri = tr.artworkUri,
                        contentUri = tr.contentUri,
                        title = tr.title
                    )
                }
            }
        }
    }
        .conflate()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Background-computed Home shelves (debounced so 4s playback position ticks never churn sorting/recomposition)
    val homeShelves: StateFlow<HomeShelvesState> = combine(
        allTracks.distinctUntilChanged(::tracksSameMixAndStatsStructure).debounceAfterFirst(220),
        albums.debounceAfterFirst(120),
        settings.map { it.ratingSystemMode }.distinctUntilChanged()
    ) { tracks, albumList, ratingMode ->
        computeHomeShelvesCore(tracks, albumList, ratingMode)
    }
        .conflate()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeShelvesState())

    val homeTopArtists: StateFlow<List<ArtistSummary>> = combine(
        allTracks.distinctUntilChanged(::tracksSameMixAndStatsStructure).debounceAfterFirst(220),
        artists.debounceAfterFirst(120)
    ) { tracks, artistList ->
        if (artistList.isEmpty()) {
            emptyList()
        } else {
            val scoreMap = hashMapOf<String, Pair<Long, Int>>()
            tracks.forEach { tr ->
                val primaryName = TextNormalizer.extractPrimaryArtist(tr.artist, splitEnabled = true)
                if (primaryName.isNotBlank() && !primaryName.equals("Unknown Artist", true)) {
                    val k = TextNormalizer.normalizeForSearch(primaryName).ifEmpty { primaryName.lowercase() }
                    val prev = scoreMap[k] ?: (0L to 0)
                    scoreMap[k] = (prev.first + tr.totalListenMs) to (prev.second + tr.playCount)
                }
            }
            artistList
                .mapNotNull { art ->
                    if (art.artist.isBlank() || art.artist.equals("Unknown Artist", true)) return@mapNotNull null
                    val k = TextNormalizer.normalizeForSearch(art.artist).ifEmpty { art.artist.lowercase() }
                    val score = scoreMap[k]
                    Triple(art, score?.first ?: 0L, score?.second ?: 0)
                }
                .sortedWith(
                    compareByDescending<Triple<ArtistSummary, Long, Int>> { it.second }
                        .thenByDescending { it.third }
                        .thenByDescending { it.first.trackCount }
                )
                .take(10)
                .map { it.first }
        }
    }
        .conflate()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val homeVibeTrackShelves: StateFlow<Map<QuickVibePreset, List<TrackEntity>>> = combine(
        allTracks.distinctUntilChanged(::tracksSameMixAndStatsStructure).debounceAfterFirst(220),
        settings.map { it.homeLayoutMode to it.lastPlayedTrackId }.distinctUntilChanged(),
        playbackState.map { it.currentTrack }.distinctUntilChanged { a, b -> a?.id == b?.id },
        playbackHistory.debounceAfterFirst(120)
    ) { tracks, (layoutMode, lastPlayedId), currentTrack, history ->
        if (!layoutMode.showsVibeTrackLists()) {
            return@combine emptyMap()
        }
        val playable = tracks.filter { !WhiteNoiseEngine.isWhiteNoiseTrack(it) }
        if (playable.size < 4) {
            return@combine emptyMap()
        }
        val recentIds = buildList {
            history.asSequence()
                .filter { !it.skipped }
                .map { it.trackId }
                .forEach { add(it) }
            history.asSequence()
                .filter { it.skipped }
                .map { it.trackId }
                .forEach { add(it) }
            if (lastPlayedId > 0L) add(lastPlayedId)
        }
        val recentSeeds = QueueFlowOrganizer.resolveRecentHeardSeeds(
            tracks = playable,
            currentTrack = currentTrack,
            recentTrackIds = recentIds,
            maxSeeds = 5
        )
        val primarySeed = recentSeeds.firstOrNull()
        QueueFlowOrganizer.scoreAllHomeVibeShelves(
            tracks = playable,
            seedTrack = primarySeed,
            recentSeeds = recentSeeds,
            limit = 15,
            minTracks = if (playable.size >= 24) 5 else 4
        )
    }
        .conflate()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val insightsSummary: StateFlow<InsightsSummaryUiState> = combine(
        allTracks.distinctUntilChanged(::tracksSameMixAndStatsStructure).debounceAfterFirst(220),
        artists.debounceAfterFirst(120),
        albums.debounceAfterFirst(120),
        dailyStats.debounceAfterFirst(120)
    ) { tracks, artistList, albumList, dailyList ->
        computeInsightsSummaryCore(tracks, artistList, albumList, dailyList)
    }
        .conflate()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), InsightsSummaryUiState())

    val lyricsSearchIndex: StateFlow<Map<Long, String>> = db.lyricsDao().observeAllLyricsForSearch()
        .map { entries -> buildLyricsSearchIndexCore(entries) }
        .conflate()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val allTracksById: StateFlow<Map<Long, TrackEntity>> = allTracks
        .map { list ->
            if (list.isEmpty()) emptyMap()
            else HashMap<Long, TrackEntity>((list.size * 4) / 3 + 1).apply {
                for (t in list) put(t.id, t)
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Search State
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    val searchResults: StateFlow<List<TrackEntity>> = _searchQuery
        .debounce(110)
        .map { it.trim() }
        .distinctUntilChanged()
        .flatMapLatest { trimmed ->
            if (trimmed.isEmpty()) {
                MutableStateFlow(emptyList())
            } else {
                val normFull = TextNormalizer.normalizeForSearch(trimmed)
                val tokens = TextNormalizer.splitSearchTokens(normFull)
                val anchorToken = tokens.maxByOrNull { it.length } ?: normFull
                val rawTokens = TextNormalizer.splitSearchTokens(trimmed)
                val rawAnchor = rawTokens.maxByOrNull { it.length } ?: trimmed
                combine(
                    db.trackDao().searchTracks(anchorToken, rawAnchor),
                    lyricsSearchIndex,
                    allTracksById
                ) { sqlCandidates, lyricsIdx, tracksMap ->
                    searchTracksWithLyricsCore(
                        sqlCandidates = sqlCandidates,
                        allTracks = emptyList(),
                        lyricsIndex = lyricsIdx,
                        normFull = normFull,
                        tokens = tokens,
                        tracksById = tracksMap
                    )
                }
            }
        }
        .conflate()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun rankTrackSearchMatches(
        tracks: List<TrackEntity>,
        normQuery: String,
        tokens: List<String>,
        lyricsIndex: Map<Long, String> = emptyMap()
    ): List<TrackEntity> = rankTrackSearchMatchesCore(tracks, normQuery, tokens, lyricsIndex)

    private val indexedArtistsForSearch = artists.map { list ->
        list.map { it to TextNormalizer.normalizeForSearch(it.artist) }
    }
    private val indexedAlbumsForSearch = albums.map { list ->
        list.map { it to TextNormalizer.normalizeForSearch("${it.album} ${it.albumArtist}") }
    }
    private val indexedPlaylistsForSearch = playlists.map { list ->
        list.map { it to TextNormalizer.normalizeForSearch(it.name) }
    }
    private val indexedFoldersForSearch = folders.map { list ->
        list.map { it to TextNormalizer.normalizeForSearch("${it.folderName} ${it.folderPath}") }
    }

    val searchCollectionMatches: StateFlow<SearchMatchesState> = combine(
        _searchQuery.debounce(110).map { TextNormalizer.normalizeForSearch(it.trim()) }.distinctUntilChanged(),
        indexedArtistsForSearch,
        indexedAlbumsForSearch,
        indexedPlaylistsForSearch,
        indexedFoldersForSearch
    ) { normQuery, artistList, albumList, playlistList, folderList ->
        if (normQuery.isBlank()) {
            SearchMatchesState()
        } else {
            val tokens = TextNormalizer.splitSearchTokens(normQuery)
            SearchMatchesState(
                artists = rankCollectionSearch(artistList, normQuery, tokens, 8),
                albums = rankCollectionSearch(albumList, normQuery, tokens, 8),
                playlists = rankCollectionSearch(playlistList, normQuery, tokens, 6),
                folders = rankCollectionSearch(folderList, normQuery, tokens, 6)
            )
        }
    }
        .conflate()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SearchMatchesState())

    private fun <T> rankCollectionSearch(
        items: List<Pair<T, String>>,
        normQuery: String,
        tokens: List<String>,
        limit: Int
    ): List<T> {
        if (items.isEmpty()) return emptyList()
        class ScoredItem(val item: T, val score: Int)
        val top = ArrayList<ScoredItem>(limit + 1)
        for (i in 0 until items.size) {
            val pair = items[i]
            val score = TextNormalizer.scoreSearchCandidate(pair.second, normQuery, tokens)
            if (score >= 0) {
                if (top.size == limit && score <= top[top.lastIndex].score) continue
                var pos = top.size
                while (pos > 0 && top[pos - 1].score < score) {
                    pos--
                }
                top.add(pos, ScoredItem(pair.first, score))
                if (top.size > limit) top.removeAt(top.lastIndex)
            }
        }
        return if (top.isEmpty()) emptyList() else List(top.size) { top[it].item }
    }

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage = _snackbarMessage.asStateFlow()

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    fun updateSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun commitSearchToHistory(q: String) {
        val clean = q.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            db.customizationAndCacheDao().upsertSearchHistory(
                com.example.data.db.SearchHistoryEntity(query = clean)
            )
        }
    }

    fun deleteSearchQuery(query: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.customizationAndCacheDao().deleteSearchQuery(query)
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            db.customizationAndCacheDao().clearSearchHistory()
        }
    }

    private var autoEnrichJob: Job? = null
    private var autoBpmKeyScanJob: Job? = null

    fun pullToScanLibrary() {
        if (settings.value.developerDemoModeEnabled) {
            refreshDemoLibraryFromItunes()
        } else {
            triggerLibraryScan(forceRefresh = false)
        }
    }

    fun triggerLibraryScan(forceRefresh: Boolean = false) {
        if (settings.value.developerDemoModeEnabled) {
            showMessage("Demo Mode is active. Disable Demo Mode in Developer Tools to scan local files.")
            return
        }
        viewModelScope.launch {
            val res = container.libraryScanner.scanAll(forceRefresh)
            res.onSuccess { count ->
                showMessage("Indexed $count audio files.")
                val newlyAddedUris = container.libraryScanner.lastNewlyAddedTrackUris
                if (newlyAddedUris.isNotEmpty()) {
                    scheduleAutoEnrichNewlyAddedTracks(newlyAddedUris)
                    scheduleAutoScanBpmAndKey(prioritizedUris = newlyAddedUris)
                } else {
                    scheduleAutoScanBpmAndKey()
                }
            }.onFailure { err ->
                showMessage("Scan error: ${err.localizedMessage}")
            }
        }
    }

    private fun scheduleAutoEnrichNewlyAddedTracks(newlyAddedUris: List<String>) {
        val currentSettings = settings.value
        val wantTags = currentSettings.autoFetchTagsForNewTracks
        val wantOnlineTags = wantTags && currentSettings.networkLookupsEnabled
        val wantLyrics = currentSettings.autoFetchLyricsForNewTracks && currentSettings.networkLookupsEnabled
        if (!wantTags && !wantLyrics) return
        autoEnrichJob?.cancel()
        autoEnrichJob = viewModelScope.launch(Dispatchers.IO) {
            val maxTargets = if (AdaptivePerformanceMonitor.shouldCapLowModePerformance(getApplication())) 20 else 60
            val targets = newlyAddedUris.take(maxTargets)
            val threshold = currentSettings.autoMatchConfidenceThreshold
            val activePlayingId = playbackState.value.currentTrack?.id
            var activeTrackUpdated = false
            for (uri in targets) {
                if (!isActive) return@launch
                var track = db.trackDao().getTrackByUri(uri) ?: continue

                if (wantTags) {
                    // 1. Always apply offline filename & cleanup fixes first when enabled
                    val offlineProposal = buildOfflineTagFixProposal(track)
                    if (offlineProposal != null) {
                        val p = offlineProposal.proposedTags
                        val nextTitle = p.title.ifBlank { track.title }
                        val nextArtist = p.artist.ifBlank { track.artist }
                        val nextAlbum = p.album.ifBlank { track.album }
                        val nextTrackNum = p.trackNumber.toIntOrNull() ?: track.trackNumber
                        val cleanedTrack = track.copy(
                            title = nextTitle,
                            artist = nextArtist,
                            album = nextAlbum,
                            trackNumber = nextTrackNum,
                            normalizedSearch = TextNormalizer.buildTrackSearchIndex(
                                title = nextTitle,
                                artist = nextArtist,
                                album = nextAlbum,
                                albumArtist = track.albumArtist,
                                genre = track.genre,
                                composer = track.composer,
                                folderName = track.folderName
                            )
                        )
                        if (cleanedTrack != track) {
                            db.trackDao().updateTrack(cleanedTrack)
                            track = cleanedTrack
                            if (activePlayingId == track.id) activeTrackUpdated = true
                        }
                    }

                    // 2. If online lookups are enabled, enrich missing tags/artwork from online providers
                    if (wantOnlineTags) {
                        val needsMetadata = track.artist.equals("Unknown Artist", true) ||
                            track.album.equals("Unknown Album", true) ||
                            track.genre.isBlank() ||
                            track.year == 0 ||
                            (!track.hasEmbeddedArtwork && track.artworkUri == null)
                        if (needsMetadata) {
                            val lookup = runCatching {
                                container.metadataRepository.searchMetadata(track, currentSettings)
                            }.getOrNull()
                            if (lookup is MetadataLookupResult.Success) {
                                val best = lookup.candidates.firstOrNull { it.confidenceScore >= threshold }
                                if (best != null) {
                                    val nextTitle = if (track.title.isBlank()) best.title.ifBlank { track.title } else track.title
                                    val nextArtist = if (track.artist.equals("Unknown Artist", true) || track.artist.isBlank()) {
                                        best.artist.ifBlank { track.artist }
                                    } else track.artist
                                    val nextAlbum = if (track.album.equals("Unknown Album", true) || track.album.isBlank()) {
                                        best.album?.takeIf { it.isNotBlank() } ?: track.album
                                    } else track.album
                                    val nextAlbumArtist = track.albumArtist.ifBlank { best.albumArtist.orEmpty() }
                                    val nextGenre = track.genre.ifBlank { best.genre.orEmpty() }
                                    val nextYear = if (track.year == 0) (best.year ?: 0) else track.year
                                    val nextTrackNum = if (track.trackNumber == 0) (best.trackNumber ?: 0) else track.trackNumber
                                    val nextArt = track.artworkUri ?: best.artworkUrl?.takeIf { it.isNotBlank() }
                                    val updatedTrack = track.copy(
                                        title = nextTitle,
                                        artist = nextArtist,
                                        album = nextAlbum,
                                        albumArtist = nextAlbumArtist,
                                        genre = nextGenre,
                                        year = nextYear,
                                        trackNumber = nextTrackNum,
                                        artworkUri = nextArt,
                                        normalizedSearch = TextNormalizer.buildTrackSearchIndex(
                                            title = nextTitle,
                                            artist = nextArtist,
                                            album = nextAlbum,
                                            albumArtist = nextAlbumArtist,
                                            genre = nextGenre,
                                            composer = track.composer,
                                            folderName = track.folderName
                                        )
                                    )
                                    if (updatedTrack != track) {
                                        db.trackDao().updateTrack(updatedTrack)
                                        track = updatedTrack
                                        if (activePlayingId == track.id) activeTrackUpdated = true
                                    }
                                }
                            }
                            delay(180L)
                        }
                    }
                }

                if (wantLyrics && !track.hasLyrics) {
                    val existingLyr = db.lyricsDao().getLyricsForTrack(track.id)
                    if (existingLyr == null || (existingLyr.plainLyrics.isBlank() && existingLyr.syncedLrc.isBlank())) {
                        val lyrRes = runCatching {
                            container.lyricsRepository.searchProviders(track, currentSettings)
                        }.getOrNull()
                        if (lyrRes is LyricsLookupResult.Success) {
                            val cand = lyrRes.candidates.firstOrNull { !it.syncedLyrics.isNullOrBlank() && it.confidenceScore >= 0.55f }
                                ?: lyrRes.candidates.firstOrNull { !it.plainLyrics.isNullOrBlank() && it.confidenceScore >= 0.65f }
                            if (cand != null) {
                                val plain = cand.plainLyrics.orEmpty()
                                val synced = cand.syncedLyrics.orEmpty()
                                var saved = container.lyricsRepository.saveLyrics(
                                    track = track,
                                    plainLyrics = plain,
                                    syncedLrc = synced,
                                    source = cand.provider.name,
                                    storageMode = currentSettings.lyricsStorageMode,
                                    userEdited = false,
                                    writeEmbeddedCallback = { trk, content ->
                                        val existing = container.tagEditorEngine.readTagsFromTrack(trk)?.tags
                                            ?: EditableTrackTags(title = trk.title, artist = trk.artist, album = trk.album)
                                        container.tagEditorEngine.writeSingleTrackTags(trk, existing.copy(lyrics = content)) is TagWriteOutcome.Success
                                    }
                                )
                                if (!saved && currentSettings.lyricsStorageMode != LyricsStorageMode.APP_DATABASE) {
                                    saved = container.lyricsRepository.saveLyrics(
                                        track = track,
                                        plainLyrics = plain,
                                        syncedLrc = synced,
                                        source = cand.provider.name,
                                        storageMode = LyricsStorageMode.APP_DATABASE,
                                        userEdited = false
                                    )
                                }
                                if (saved && activePlayingId == track.id) {
                                    container.lyricsSyncEngine.loadForTrack(track)
                                }
                            }
                        }
                        delay(200L)
                    }
                }
            }
            if (activeTrackUpdated) {
                container.playerConnection.refreshCurrentTrackFromDb(syncMediaMetadata = true)
            }
        }
    }

    fun observeTracksForScreen(screenKey: String, extraWhere: String = "", extraArgs: List<Any> = emptyList()): Flow<List<TrackEntity>> {
        return settings
            .map { it.screenSortPrefs[screenKey] ?: ScreenSortPreference() }
            .distinctUntilChanged()
            .flatMapLatest { pref ->
                db.trackDao().observeTracksRaw(
                    SmartPlaylistEvaluator.buildLibraryQuery(
                        sortField = pref.field,
                        sortDirection = pref.direction,
                        filter = pref.filter,
                        extraWhere = extraWhere,
                        extraArgs = extraArgs
                    )
                )
            }
    }

    suspend fun getTrackById(trackId: Long): TrackEntity? = withContext(Dispatchers.IO) {
        db.trackDao().getTrackById(trackId)
    }

    fun observeMixTracks(mixId: String): Flow<List<TrackEntity>> {
        return combine(allHistoricalMixes, allTracks) { mixes, tracks ->
            val mix = mixes.firstOrNull { it.id == mixId } ?: return@combine emptyList()
            val map = tracks.associateBy { it.id }
            mix.trackIds.mapNotNull { map[it] }
        }.flowOn(Dispatchers.Default)
    }

    // --- Smart Rule Search ---
    private val _smartSearchDef = MutableStateFlow(defaultSmartSearchDefinition())
    val smartSearchDef: StateFlow<SmartPlaylistDefinition> = _smartSearchDef.asStateFlow()

    val smartSearchResults: StateFlow<List<TrackEntity>> = _smartSearchDef
        .debounce(120)
        .distinctUntilChanged()
        .flatMapLatest { def ->
            if (SmartPlaylistEvaluator.requiresInMemoryEvaluation(def)) {
                allTracks
                    .map { tracks -> SmartPlaylistEvaluator.evaluateInMemory(tracks, def) }
                    .flowOn(Dispatchers.Default)
            } else {
                db.trackDao().observeTracksRaw(SmartPlaylistEvaluator.buildSmartPlaylistQuery(def))
            }
        }
        .conflate()
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun defaultSmartSearchDefinition(defaultField: SmartField = SmartField.TITLE): SmartPlaylistDefinition {
        val defaultOp = when (defaultField.kind) {
            SmartFieldKind.TEXT -> SmartOperator.CONTAINS
            SmartFieldKind.NUMBER -> SmartOperator.EQUALS
            SmartFieldKind.BOOL, SmartFieldKind.PRESENCE_BOOL -> SmartOperator.IS_TRUE
        }
        return SmartPlaylistDefinition(
            rootGroup = SmartRuleGroup(
                id = "smart_search_root",
                combinator = SmartCombinator.ALL,
                conditions = listOf(
                    SmartCondition(
                        id = "smart_search_default_${defaultField.name.lowercase()}",
                        field = defaultField,
                        operator = defaultOp,
                        value = ""
                    )
                )
            ),
            sorts = listOf(SmartSortSpec(SortField.PLAY_COUNT, SortDirection.DESC)),
            maxResults = 300
        )
    }

    fun initSmartSearchForField(field: SmartField) {
        val prev = _smartSearchDef.value
        val defaultOp = when (field.kind) {
            SmartFieldKind.TEXT -> SmartOperator.CONTAINS
            SmartFieldKind.NUMBER -> SmartOperator.EQUALS
            SmartFieldKind.BOOL, SmartFieldKind.PRESENCE_BOOL -> SmartOperator.IS_TRUE
        }
        _smartSearchDef.value = prev.copy(
            rootGroup = SmartRuleGroup(
                id = "smart_search_root",
                combinator = SmartCombinator.ALL,
                conditions = listOf(
                    SmartCondition(
                        id = java.util.UUID.randomUUID().toString(),
                        field = field,
                        operator = defaultOp,
                        value = ""
                    )
                )
            )
        )
    }

    fun initSmartSearchForHarmonyBuilder(seedTrackId: Long? = null) {
        val explicitSeed = seedTrackId?.takeIf { it > 0L }?.let { id ->
            playbackState.value.currentTrack?.takeIf { it.id == id }
                ?: allTracks.value.firstOrNull { it.id == id }
        }?.takeIf { !WhiteNoiseEngine.isWhiteNoiseTrack(it) }

        val seedTrack = explicitSeed
            ?: playbackState.value.currentTrack
                ?.takeIf { !WhiteNoiseEngine.isWhiteNoiseTrack(it) }
            ?: settings.value.lastPlayedTrackId.takeIf { it > 0L }?.let { lastId ->
                allTracks.value.firstOrNull { it.id == lastId && !WhiteNoiseEngine.isWhiteNoiseTrack(it) }
            }
        val baseConditions = listOf(
            SmartCondition(
                id = "harmony_seed",
                field = SmartField.HARMONIC_SEED,
                operator = SmartOperator.EQUALS,
                value = ""
            ),
            SmartCondition(
                id = "harmony_vibe",
                field = SmartField.PRIMARY_VIBE,
                operator = SmartOperator.IS_ANY_OF,
                value = ""
            ),
            SmartCondition(
                id = "harmony_key",
                field = SmartField.CAMELOT_KEY,
                operator = SmartOperator.IS_ANY_OF,
                value = ""
            ),
            SmartCondition(
                id = "harmony_bpm",
                field = SmartField.EFFECTIVE_BPM,
                operator = SmartOperator.BETWEEN,
                value = "0",
                secondValue = "220"
            ),
            SmartCondition(
                id = "harmony_energy",
                field = SmartField.VIBE_ENERGY,
                operator = SmartOperator.BETWEEN,
                value = "0",
                secondValue = "100"
            )
        )
        val resolvedConditions = QueueFlowOrganizer.applyHarmonicBuilderSeedToConditions(baseConditions, seedTrack)
        _smartSearchDef.value = SmartPlaylistDefinition(
            rootGroup = SmartRuleGroup(
                id = "smart_search_root",
                combinator = SmartCombinator.ALL,
                conditions = resolvedConditions
            ),
            sorts = listOf(SmartSortSpec(SortField.PLAY_COUNT, SortDirection.DESC)),
            maxResults = 400
        )
        prioritizeHarmonicScanForSeed(seedTrack)
    }

    private fun prioritizeHarmonicScanForSeed(seedTrack: TrackEntity?) {
        if (seedTrack == null || seedTrack.id <= 0L || WhiteNoiseEngine.isWhiteNoiseTrack(seedTrack)) return
        val seedAlbum = seedTrack.album.trim()
        val albumPendingUris = if (seedAlbum.isNotEmpty()) {
            allTracks.value
                .asSequence()
                .filter {
                    it.id > 0L &&
                        it.id != seedTrack.id &&
                        !WhiteNoiseEngine.isWhiteNoiseTrack(it) &&
                        it.album.trim().equals(seedAlbum, ignoreCase = true) &&
                        (it.bpm <= 0 || it.musicalKey.isBlank()) &&
                        it.id !in sessionAnalyzedVibeIds
                }
                .take(12)
                .map { it.contentUri }
                .toList()
        } else {
            emptyList()
        }
        val seedNeedsScan = (seedTrack.bpm <= 0 || seedTrack.musicalKey.isBlank()) &&
            seedTrack.id !in sessionAnalyzedVibeIds
        if (seedNeedsScan || (albumPendingUris.isNotEmpty() && !_vibeBatchScanState.value.isScanning)) {
            val uris = buildList {
                if (seedNeedsScan) add(seedTrack.contentUri)
                addAll(albumPendingUris)
            }
            if (uris.isNotEmpty()) {
                scheduleAutoScanBpmAndKey(prioritizedUris = uris)
            }
        }
    }

    @Volatile
    private var autocompleteCacheTracksRef: List<TrackEntity>? = null
    @Volatile
    private var autocompleteFieldCache: java.util.concurrent.ConcurrentHashMap<SmartField, List<String>> =
        java.util.concurrent.ConcurrentHashMap()
    @Volatile
    private var autocompleteIndexedFieldCache: java.util.concurrent.ConcurrentHashMap<SmartField, List<TextNormalizer.IndexedSuggestion>> =
        java.util.concurrent.ConcurrentHashMap()

    private fun ensureAutocompleteCacheSynced(): List<TrackEntity> {
        val currentTracks = allTracks.value
        if (autocompleteCacheTracksRef !== currentTracks) {
            autocompleteCacheTracksRef = currentTracks
            autocompleteFieldCache = java.util.concurrent.ConcurrentHashMap()
            autocompleteIndexedFieldCache = java.util.concurrent.ConcurrentHashMap()
        }
        return currentTracks
    }

    fun libraryAutocompleteSuggestions(field: SmartField): List<String> {
        val currentTracks = ensureAutocompleteCacheSynced()
        return autocompleteFieldCache.getOrPut(field) {
            libraryIndexedAutocompleteSuggestions(field).map { it.value }
        }
    }

    fun libraryIndexedAutocompleteSuggestions(field: SmartField): List<TextNormalizer.IndexedSuggestion> {
        val currentTracks = ensureAutocompleteCacheSynced()
        return autocompleteIndexedFieldCache.getOrPut(field) {
            computeAutocompleteSuggestionsIndexedCore(
                field = field,
                tracks = currentTracks,
                artists = artists.value,
                albums = albums.value,
                albumArtists = albumArtists.value,
                composers = composers.value,
                genres = genres.value,
                folders = folders.value,
                years = years.value
            )
        }
    }

    fun filterAutocompleteSuggestions(
        field: SmartField,
        query: String,
        limit: Int = 10,
        excludeExactMatch: Boolean = true
    ): List<TextNormalizer.ScoredAutocompleteMatch> {
        val indexed = libraryIndexedAutocompleteSuggestions(field)
        return TextNormalizer.rankIndexedSuggestions(
            entries = indexed,
            rawQuery = query,
            limit = limit,
            excludeExactMatch = excludeExactMatch
        )
    }

    private fun computeAutocompleteSuggestions(field: SmartField, tracks: List<TrackEntity>): List<String> =
        computeAutocompleteSuggestionsCore(
            field = field,
            tracks = tracks,
            artists = artists.value,
            albums = albums.value,
            albumArtists = albumArtists.value,
            composers = composers.value,
            genres = genres.value,
            folders = folders.value,
            years = years.value
        )

    fun updateSmartSearchDefinition(def: SmartPlaylistDefinition) {
        val prevSeedId = _smartSearchDef.value.rootGroup.conditions
            .firstOrNull { it.field == SmartField.HARMONIC_SEED }
            ?.value?.trim()?.toLongOrNull()
        _smartSearchDef.value = def
        val nextSeedId = def.rootGroup.conditions
            .firstOrNull { it.field == SmartField.HARMONIC_SEED }
            ?.value?.trim()?.toLongOrNull()
        if (nextSeedId != null && nextSeedId != prevSeedId) {
            val seedTrack = allTracks.value.firstOrNull { it.id == nextSeedId }
            prioritizeHarmonicScanForSeed(seedTrack)
        }
    }

    fun saveSmartSearchAsPlaylist(name: String, description: String = "Created from Smart Search") {
        val clean = name.trim()
        if (clean.isBlank()) return
        saveSmartPlaylist(
            SmartPlaylistEntity(
                name = clean,
                description = description,
                definitionJson = SmartPlaylistEvaluator.encodeDefinition(_smartSearchDef.value)
            )
        )
    }

    fun saveGeneratedMixAsPlaylist(mix: GeneratedSmartMix) {
        if (mix.trackIds.isEmpty()) return
        createPlaylist(name = mix.title, description = mix.subtitle, initialTrackIds = mix.trackIds)
    }

    private fun filterTracksForArtist(
        tracks: List<TrackEntity>,
        artistName: String,
        isAlbumArtist: Boolean,
        splitEnabled: Boolean = settings.value.splitArtistNamesEnabled
    ): List<TrackEntity> {
        val direct = tracks.filter {
            TextNormalizer.trackMatchesArtist(it.artist, it.albumArtist, artistName, isAlbumArtist, splitEnabled)
        }
        if (direct.isNotEmpty() || isAlbumArtist) return direct
        return tracks.filter { TextNormalizer.artistMatches(it.composer, artistName, splitEnabled) }
    }

    fun observeTracksForArtist(artistName: String, isAlbumArtist: Boolean): Flow<List<TrackEntity>> {
        return combine(
            allTracks,
            settings.map { it.splitArtistNamesEnabled }.distinctUntilChanged()
        ) { tracks, splitEnabled ->
            filterTracksForArtist(tracks, artistName, isAlbumArtist, splitEnabled)
        }.flowOn(Dispatchers.Default)
    }

    fun observeAlbumsForArtist(artistName: String, isAlbumArtist: Boolean): Flow<List<AlbumSummary>> {
        return combine(
            observeTracksForArtist(artistName, isAlbumArtist),
            settings.map { it.groupByAlbumArtist to it.mergeDuplicateAlbumsIgnoreCase }.distinctUntilChanged()
        ) { tracks, (groupByAlbumArtist, mergeIgnoreCase) ->
            groupTracksToAlbumSummaries(tracks, groupByAlbumArtist, mergeIgnoreCase)
        }.flowOn(Dispatchers.Default)
    }

    fun observeAlbumsForAnyArtist(rawArtist: String, isAlbumArtist: Boolean): Flow<List<AlbumSummary>> {
        return combine(
            allTracks,
            settings.map {
                Triple(it.splitArtistNamesEnabled, it.groupByAlbumArtist, it.mergeDuplicateAlbumsIgnoreCase)
            }.distinctUntilChanged()
        ) { tracks, (splitEnabled, groupByAlbumArtist, mergeIgnoreCase) ->
            val targets = TextNormalizer.splitArtistNamesIfEnabled(rawArtist, splitEnabled).ifEmpty { listOf(rawArtist) }
            val matched = tracks.filter { track ->
                targets.any { target ->
                    TextNormalizer.trackMatchesArtist(track.artist, track.albumArtist, target, isAlbumArtist, splitEnabled)
                }
            }
            groupTracksToAlbumSummaries(matched, groupByAlbumArtist, mergeIgnoreCase)
        }.flowOn(Dispatchers.Default)
    }

    private fun groupTracksToAlbumSummaries(
        tracks: List<TrackEntity>,
        groupByAlbumArtist: Boolean = true,
        mergeIgnoreCase: Boolean = true
    ): List<AlbumSummary> = groupTracksToAlbumSummariesCore(tracks, groupByAlbumArtist, mergeIgnoreCase)

    fun observeSmartPlaylistTracks(smartPlaylistId: Long): Flow<List<TrackEntity>> {
        return smartPlaylists.map { list ->
            list.firstOrNull { it.id == smartPlaylistId }
        }
            .distinctUntilChanged()
            .flatMapLatest { entity ->
                if (entity == null) {
                    MutableStateFlow(emptyList())
                } else {
                    val def = SmartPlaylistEvaluator.parseDefinition(entity.definitionJson)
                    if (SmartPlaylistEvaluator.requiresInMemoryEvaluation(def)) {
                        allTracks
                            .map { tracks -> SmartPlaylistEvaluator.evaluateInMemory(tracks, def) }
                            .flowOn(Dispatchers.Default)
                    } else {
                        db.trackDao().observeTracksRaw(SmartPlaylistEvaluator.buildSmartPlaylistQuery(def))
                    }
                }
            }
            .conflate()
            .flowOn(Dispatchers.IO)
    }

    fun observeSmartViewCategory(category: SmartViewCategory): Flow<List<TrackEntity>> {
        val nowSec = System.currentTimeMillis() / 1000L
        return when (category) {
            SmartViewCategory.RECENTLY_ADDED -> db.trackDao().observeTracksRaw(
                SmartPlaylistEvaluator.buildLibraryQuery(
                    SortField.DATE_ADDED, SortDirection.DESC, LibraryFilter(),
                    "dateAddedSec >= ?", listOf(nowSec - 30L * 86400L)
                )
            )
            SmartViewCategory.RECENTLY_PLAYED -> db.trackDao().observeTracksRaw(
                SmartPlaylistEvaluator.buildLibraryQuery(
                    SortField.LAST_PLAYED, SortDirection.DESC, LibraryFilter(),
                    "lastPlayedAt > 0"
                )
            )
            SmartViewCategory.MOST_PLAYED -> db.trackDao().observeTracksRaw(
                SmartPlaylistEvaluator.buildLibraryQuery(
                    SortField.PLAY_COUNT, SortDirection.DESC, LibraryFilter(),
                    "playCount > 0"
                )
            )
            SmartViewCategory.LEAST_PLAYED -> db.trackDao().observeTracksRaw(
                SmartPlaylistEvaluator.buildLibraryQuery(
                    SortField.PLAY_COUNT, SortDirection.ASC, LibraryFilter()
                )
            )
            SmartViewCategory.FREQUENTLY_SKIPPED -> db.trackDao().observeTracksRaw(
                SmartPlaylistEvaluator.buildLibraryQuery(
                    SortField.PLAY_COUNT, SortDirection.ASC, LibraryFilter(),
                    "skipCount > 0 AND skipCount >= playCount"
                )
            )
            SmartViewCategory.FAVORITES -> settings
                .map { it.ratingSystemMode }
                .distinctUntilChanged()
                .flatMapLatest { mode ->
                    if (mode == RatingSystemMode.STARS) {
                        db.trackDao().observeTracksRaw(
                            SmartPlaylistEvaluator.buildLibraryQuery(
                                SortField.RATING, SortDirection.DESC, LibraryFilter(),
                                "rating >= 4"
                            )
                        )
                    } else {
                        db.trackDao().observeTracksRaw(
                            SmartPlaylistEvaluator.buildLibraryQuery(
                                SortField.TITLE, SortDirection.ASC, LibraryFilter(),
                                "isFavorite = 1"
                            )
                        )
                    }
                }
            SmartViewCategory.UNRATED -> db.trackDao().observeTracksRaw(
                SmartPlaylistEvaluator.buildLibraryQuery(
                    SortField.TITLE, SortDirection.ASC, LibraryFilter(),
                    "rating = 0"
                )
            )
            SmartViewCategory.MISSING_ARTWORK -> db.trackDao().observeTracksRaw(
                SmartPlaylistEvaluator.buildLibraryQuery(
                    SortField.TITLE, SortDirection.ASC, LibraryFilter(),
                    "hasEmbeddedArtwork = 0 AND artworkUri IS NULL"
                )
            )
            SmartViewCategory.MISSING_LYRICS -> db.trackDao().observeTracksRaw(
                SmartPlaylistEvaluator.buildLibraryQuery(
                    SortField.TITLE, SortDirection.ASC, LibraryFilter(),
                    "hasLyrics = 0"
                )
            )
            SmartViewCategory.MISSING_METADATA -> db.trackDao().observeTracksRaw(
                SmartPlaylistEvaluator.buildLibraryQuery(
                    SortField.TITLE, SortDirection.ASC, LibraryFilter(),
                    "artist = 'Unknown Artist' OR album = 'Unknown Album' OR TRIM(genre) = '' OR year = 0"
                )
            )
            SmartViewCategory.DUPLICATES -> allTracks.map { tracks ->
                tracks.groupBy {
                    "${TextNormalizer.normalizeForSearch(it.title)}::${TextNormalizer.normalizeForSearch(it.artist)}::${it.durationMs / 2000L}"
                }.values.filter { it.size > 1 }.flatten()
            }.conflate().flowOn(Dispatchers.Default)
            SmartViewCategory.LONGEST -> db.trackDao().observeTracksRaw(
                SmartPlaylistEvaluator.buildLibraryQuery(
                    SortField.DURATION, SortDirection.DESC, LibraryFilter()
                )
            )
            SmartViewCategory.SHORTEST -> db.trackDao().observeTracksRaw(
                SmartPlaylistEvaluator.buildLibraryQuery(
                    SortField.DURATION, SortDirection.ASC, LibraryFilter()
                )
            )
            SmartViewCategory.HI_RES_LOSSLESS -> db.trackDao().observeTracksRaw(
                SmartPlaylistEvaluator.buildLibraryQuery(
                    SortField.SAMPLE_RATE, SortDirection.DESC, LibraryFilter(),
                    "UPPER(format) IN ('FLAC', 'ALAC', 'WAV', 'AIFF', 'APE') OR sampleRateHz >= 48000"
                )
            )
            SmartViewCategory.SUSPICIOUS_DURATION -> allTracks.map { tracks ->
                tracks.filter {
                    com.example.data.scanner.LibraryScanner.isDurationSuspicious(
                        it.durationMs, it.fileSizeBytes, it.format, it.bitrateKbps
                    )
                }
            }.conflate().flowOn(Dispatchers.Default)
        }
    }

    val smartViewResults: StateFlow<Map<SmartViewCategory, List<TrackEntity>>> = allTracks
        .distinctUntilChanged(::tracksSameSmartViewStructure)
        .debounceAfterFirst(180)
        .map { tracks -> computeAllSmartViewsCore(tracks) }
        .conflate()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun evaluateSmartView(category: SmartViewCategory, tracks: List<TrackEntity>): List<TrackEntity> =
        evaluateSmartViewCore(category, tracks)

    fun updateScreenSort(screenKey: String, pref: ScreenSortPreference) {
        viewModelScope.launch {
            container.settingsRepository.updateScreenSort(screenKey, pref)
        }
    }

    fun toggleFavorite(track: TrackEntity) {
        val next = !track.isFavorite
        viewModelScope.launch(Dispatchers.IO) {
            db.trackDao().setFavorite(track.id, next)
            container.playerConnection.refreshCurrentTrackFromDb()
            CadenceWidgetUpdater.updateFavoriteState(getApplication(), track.id, next)
        }
    }

    fun toggleFavoriteBatch(tracks: List<TrackEntity>, forceFavorite: Boolean? = null) {
        if (tracks.isEmpty()) return
        val targetFav = forceFavorite ?: tracks.any { !it.isFavorite }
        viewModelScope.launch(Dispatchers.IO) {
            tracks.forEach { tr ->
                if (tr.id > 0L) {
                    db.trackDao().setFavorite(tr.id, targetFav)
                }
            }
            container.playerConnection.refreshCurrentTrackFromDb()
            val curId = playbackState.value.currentTrack?.id
            if (curId != null && tracks.any { it.id == curId }) {
                CadenceWidgetUpdater.updateFavoriteState(getApplication(), curId, targetFav)
            }
            showMessage(
                if (targetFav) "Added ${tracks.size} track(s) to Favorites."
                else "Removed ${tracks.size} track(s) from Favorites."
            )
        }
    }

    fun exportTracksAsM3u8(tracks: List<TrackEntity>, targetUri: Uri) {
        if (tracks.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val sb = StringBuilder()
                sb.append("#EXTM3U\n")
                tracks.forEach { t ->
                    val sec = (t.durationMs / 1000L).coerceAtLeast(0L)
                    sb.append("#EXTINF:$sec,${t.artist} - ${t.title}\n")
                    sb.append(t.filePath.ifBlank { t.contentUri }).append('\n')
                }
                getApplication<Application>().contentResolver.openOutputStream(targetUri)?.use { out ->
                    out.write(sb.toString().toByteArray(Charsets.UTF_8))
                } ?: error("Cannot open destination URI")
            }.onSuccess {
                showMessage("Exported ${tracks.size} track(s) as M3U8 playlist.")
            }.onFailure { err ->
                showMessage("M3U8 export failed: ${err.localizedMessage}")
            }
        }
    }

    private val _whiteNoiseConfig = MutableStateFlow(WhiteNoiseEngine.BuiltInPresets.first().config)
    val whiteNoiseConfig = _whiteNoiseConfig.asStateFlow()

    private val _selectedWhiteNoisePresetId = MutableStateFlow<String?>(WhiteNoiseEngine.BuiltInPresets.first().id)
    val selectedWhiteNoisePresetId = _selectedWhiteNoisePresetId.asStateFlow()

    private val _isWhiteNoiseGenerating = MutableStateFlow(false)
    val isWhiteNoiseGenerating = _isWhiteNoiseGenerating.asStateFlow()

    private val _isWhiteNoiseDirty = MutableStateFlow(true)
    val isWhiteNoiseDirty = _isWhiteNoiseDirty.asStateFlow()

    private var whiteNoiseGenJob: Job? = null

    private fun buildWhiteNoisePresetSubtitle(config: WhiteNoiseConfig): String {
        val active = config.layers.entries
            .filter { it.value > 0.01f }
            .sortedByDescending { it.value }
        if (active.isEmpty()) return "Silent mix"
        val topNames = active.take(2).joinToString(" + ") { it.key.title.substringBefore(" Noise") }
        return if (active.size <= 2) {
            "$topNames • ${active.size} layer(s)"
        } else {
            "$topNames +${active.size - 2} • ${active.size} layers"
        }
    }

    fun updateWhiteNoiseConfig(transform: (WhiteNoiseConfig) -> WhiteNoiseConfig) {
        _whiteNoiseConfig.value = transform(_whiteNoiseConfig.value)
        _selectedWhiteNoisePresetId.value = null
        _isWhiteNoiseDirty.value = true
    }

    fun applyWhiteNoisePreset(preset: WhiteNoisePreset, autoPlayIfActive: Boolean = true) {
        _whiteNoiseConfig.value = preset.config.copy(presetName = preset.name)
        _selectedWhiteNoisePresetId.value = preset.id
        _isWhiteNoiseDirty.value = true
        val isWhiteNoiseLoaded = playbackState.value.currentTrack?.id == WhiteNoiseEngine.PREVIEW_TRACK_ID
        if (autoPlayIfActive && isWhiteNoiseLoaded && playbackState.value.isPlaying) {
            playOrToggleWhiteNoise(forceRender = true)
        }
    }

    fun saveCustomWhiteNoisePreset(
        name: String,
        sourceConfig: WhiteNoiseConfig = _whiteNoiseConfig.value
    ) {
        val clean = name.trim()
        if (clean.isBlank()) return
        val cfg = sourceConfig.copy(presetName = clean)
        val newPreset = WhiteNoisePreset(
            id = "wn_custom_${System.currentTimeMillis()}",
            name = clean,
            subtitle = buildWhiteNoisePresetSubtitle(cfg),
            config = cfg,
            isCustom = true
        )
        _whiteNoiseConfig.value = cfg
        _selectedWhiteNoisePresetId.value = newPreset.id
        updateSettings { snap ->
            snap.copy(savedWhiteNoisePresets = listOf(newPreset) + snap.savedWhiteNoisePresets)
        }
        showMessage("Saved preset \"$clean\".")
    }

    fun renameCustomWhiteNoisePreset(presetId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        updateSettings { snap ->
            snap.copy(
                savedWhiteNoisePresets = snap.savedWhiteNoisePresets.map { item ->
                    if (item.id == presetId) {
                        item.copy(
                            name = clean,
                            config = item.config.copy(presetName = clean)
                        )
                    } else item
                }
            )
        }
        if (_selectedWhiteNoisePresetId.value == presetId) {
            _whiteNoiseConfig.value = _whiteNoiseConfig.value.copy(presetName = clean)
        }
        showMessage("Renamed preset to \"$clean\".")
    }

    fun overwriteCustomWhiteNoisePreset(presetId: String) {
        val existing = settings.value.savedWhiteNoisePresets.firstOrNull { it.id == presetId } ?: return
        val updatedCfg = _whiteNoiseConfig.value.copy(presetName = existing.name)
        val updatedSubtitle = buildWhiteNoisePresetSubtitle(updatedCfg)
        updateSettings { snap ->
            snap.copy(
                savedWhiteNoisePresets = snap.savedWhiteNoisePresets.map { item ->
                    if (item.id == presetId) {
                        item.copy(subtitle = updatedSubtitle, config = updatedCfg)
                    } else item
                }
            )
        }
        _whiteNoiseConfig.value = updatedCfg
        _selectedWhiteNoisePresetId.value = presetId
        showMessage("Updated \"${existing.name}\" with current mix.")
    }

    fun deleteCustomWhiteNoisePreset(presetId: String) {
        val existing = settings.value.savedWhiteNoisePresets.firstOrNull { it.id == presetId }
        updateSettings { snap ->
            snap.copy(savedWhiteNoisePresets = snap.savedWhiteNoisePresets.filterNot { it.id == presetId })
        }
        if (_selectedWhiteNoisePresetId.value == presetId) {
            _selectedWhiteNoisePresetId.value = null
        }
        if (existing != null) {
            showMessage("Deleted preset \"${existing.name}\".")
        }
    }

    fun playOrToggleWhiteNoise(forceRender: Boolean = false) {
        val cfg = _whiteNoiseConfig.value
        if (!WhiteNoiseEngine.hasActiveSound(cfg)) {
            showMessage("Raise at least one noise layer above 0% first.")
            return
        }
        val curPlayback = playbackState.value
        val isWhiteNoiseLoaded = curPlayback.currentTrack?.id == WhiteNoiseEngine.PREVIEW_TRACK_ID
        if (isWhiteNoiseLoaded && !forceRender && !_isWhiteNoiseDirty.value) {
            container.playerConnection.togglePlayPause()
            return
        }
        if (isWhiteNoiseLoaded && curPlayback.isPlaying && !forceRender) {
            // Live mix changed while playing -> re-render and keep playing seamlessly
        } else if (isWhiteNoiseLoaded && curPlayback.isPlaying && forceRender) {
            // fall through to re-render
        }
        whiteNoiseGenJob?.cancel()
        whiteNoiseGenJob = viewModelScope.launch {
            _isWhiteNoiseGenerating.value = true
            try {
                val track = WhiteNoiseEngine.renderPreviewTrack(getApplication(), cfg)
                _isWhiteNoiseDirty.value = false
                container.playerConnection.playTracks(
                    tracks = listOf(track),
                    startIndex = 0,
                    shuffle = false,
                    repeatModeOverride = RepeatModeOption.ONE
                )
            } catch (_: kotlinx.coroutines.CancellationException) {
            } catch (e: Throwable) {
                showMessage("White noise render failed: ${e.localizedMessage ?: "Unknown error"}")
            } finally {
                _isWhiteNoiseGenerating.value = false
            }
        }
    }

    fun saveWhiteNoiseLoopTrack(customTitle: String, onSaved: (TrackEntity?) -> Unit = {}) {
        val cfg = _whiteNoiseConfig.value
        if (!WhiteNoiseEngine.hasActiveSound(cfg)) {
            showMessage("Raise at least one noise layer before saving.")
            onSaved(null)
            return
        }
        viewModelScope.launch {
            _isWhiteNoiseGenerating.value = true
            val result = WhiteNoiseEngine.saveLoopTrackToLibrary(getApplication(), cfg, customTitle)
            _isWhiteNoiseGenerating.value = false
            result.onSuccess { entity ->
                val rowId = withContext(Dispatchers.IO) {
                    db.trackDao().upsertTrack(entity)
                }
                val savedEntity = if (rowId > 0L) {
                    withContext(Dispatchers.IO) { db.trackDao().getTrackById(rowId) } ?: entity.copy(id = rowId)
                } else {
                    entity
                }
                showMessage("Saved \"${savedEntity.title}\" loop track to Library.")
                onSaved(savedEntity)
            }.onFailure { err ->
                showMessage("Save loop failed: ${err.localizedMessage ?: "Storage permission required"}")
                onSaved(null)
            }
        }
    }

    fun setTrackRating(trackId: Long, rating: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            db.trackDao().setRating(trackId, rating.coerceIn(0, 5))
            container.playerConnection.refreshCurrentTrackFromDb()
        }
    }

    // Playlist Management
    fun createPlaylist(
        name: String,
        description: String = "",
        initialTrackIds: List<Long> = emptyList(),
        openTrackPickerAfter: Boolean = false
    ) {
        val clean = name.trim()
        if (clean.isBlank()) return
        val distinctInitialIds = initialTrackIds.distinct()
        if (distinctInitialIds.isEmpty()) {
            if (openTrackPickerAfter) {
                _pendingPlaylistTrackPicker.value = PostCreatePlaylistTrackPickerState(
                    playlistId = 0L,
                    playlistName = clean,
                    preselectedTrackIds = emptyList(),
                    playlistDescription = description.trim()
                )
            } else {
                showMessage("Select at least 1 track to create a playlist.")
            }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val id = db.playlistDao().insertPlaylist(PlaylistEntity(name = clean, description = description))
            db.playlistDao().replacePlaylistTracks(id, distinctInitialIds)
            showMessage("Created playlist \"$clean\".")
            if (openTrackPickerAfter && id > 0L) {
                _pendingPlaylistTrackPicker.value = PostCreatePlaylistTrackPickerState(
                    playlistId = id,
                    playlistName = clean,
                    preselectedTrackIds = distinctInitialIds,
                    playlistDescription = description.trim()
                )
            }
        }
    }

    fun openPlaylistTrackPicker(
        playlistId: Long,
        playlistName: String,
        preselectedTrackIds: List<Long> = emptyList()
    ) {
        _pendingPlaylistTrackPicker.value = PostCreatePlaylistTrackPickerState(
            playlistId = playlistId,
            playlistName = playlistName,
            preselectedTrackIds = preselectedTrackIds
        )
    }

    fun dismissPlaylistTrackPicker() {
        _pendingPlaylistTrackPicker.value = null
    }

    fun applyPlaylistTrackPickerSelection(
        playlistId: Long,
        playlistName: String,
        selectedTrackIds: List<Long>
    ) {
        val draftDescription = _pendingPlaylistTrackPicker.value
            ?.takeIf { it.playlistId == playlistId }
            ?.playlistDescription
            .orEmpty()
        val distinctIds = selectedTrackIds.distinct()
        if (distinctIds.isEmpty()) {
            showMessage("Select at least 1 track for \"$playlistName\".")
            return
        }
        _pendingPlaylistTrackPicker.value = null
        viewModelScope.launch(Dispatchers.IO) {
            val targetPlaylistId = if (playlistId <= 0L) {
                val clean = playlistName.trim()
                if (clean.isBlank()) return@launch
                db.playlistDao().insertPlaylist(
                    PlaylistEntity(name = clean, description = draftDescription)
                )
            } else {
                playlistId
            }
            if (targetPlaylistId > 0L) {
                db.playlistDao().replacePlaylistTracks(targetPlaylistId, distinctIds)
                val msg = if (playlistId <= 0L) {
                    "Created \"$playlistName\" with ${distinctIds.size} track(s)."
                } else {
                    "Saved ${distinctIds.size} track(s) to \"$playlistName\"."
                }
                showMessage(msg)
            }
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.playlistDao().getAllPlaylistsOnce().firstOrNull { it.id == playlistId } ?: return@launch
            db.playlistDao().updatePlaylist(existing.copy(name = clean, updatedAt = System.currentTimeMillis()))
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            db.playlistDao().deletePlaylist(playlistId)
        }
    }

    fun addTracksToPlaylist(playlistId: Long, trackIds: List<Long>) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.playlistDao().getPlaylistTracksOnce(playlistId).map { it.id }
            val merged = existing + trackIds
            db.playlistDao().replacePlaylistTracks(playlistId, merged)
            showMessage("Added ${trackIds.size} track(s) to playlist.")
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, index: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.playlistDao().getPlaylistTracksOnce(playlistId).map { it.id }.toMutableList()
            if (index in existing.indices) {
                existing.removeAt(index)
                db.playlistDao().replacePlaylistTracks(playlistId, existing)
            }
        }
    }

    fun removeTracksFromPlaylist(playlistId: Long, trackIds: Set<Long>) {
        if (trackIds.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.playlistDao().getPlaylistTracksOnce(playlistId).map { it.id }
            val filtered = existing.filter { it !in trackIds }
            db.playlistDao().replacePlaylistTracks(playlistId, filtered)
            showMessage("Removed ${existing.size - filtered.size} track(s) from playlist.")
        }
    }

    fun deletePlaylists(playlistIds: Set<Long>) {
        if (playlistIds.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            playlistIds.forEach { db.playlistDao().deletePlaylist(it) }
            showMessage("Deleted ${playlistIds.size} playlist(s).")
        }
    }

    fun movePlaylistTrack(playlistId: Long, fromIndex: Int, toIndex: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val ids = db.playlistDao().getPlaylistTracksOnce(playlistId).map { it.id }.toMutableList()
            if (fromIndex in ids.indices && toIndex in ids.indices && fromIndex != toIndex) {
                val moved = ids.removeAt(fromIndex)
                ids.add(toIndex, moved)
                db.playlistDao().replacePlaylistTracks(playlistId, ids)
            }
        }
    }

    fun reorderPlaylistTracks(playlistId: Long, orderedTrackIds: List<Long>) {
        if (orderedTrackIds.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            db.playlistDao().replacePlaylistTracks(playlistId, orderedTrackIds)
        }
    }

    fun deduplicatePlaylist(playlistId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.playlistDao().getPlaylistTracksOnce(playlistId).map { it.id }
            val distinct = existing.distinct()
            val removed = existing.size - distinct.size
            if (removed > 0) {
                db.playlistDao().replacePlaylistTracks(playlistId, distinct)
                showMessage("Removed $removed duplicate entry(s).")
            } else {
                showMessage("Playlist has no duplicate tracks.")
            }
        }
    }

    fun playGeneratedMix(mix: GeneratedSmartMix) {
        val trackMap = allTracks.value.associateBy { it.id }
        val mixTracks = mix.trackIds.mapNotNull { trackMap[it] }
        if (mixTracks.isNotEmpty()) {
            container.playerConnection.playTracks(mixTracks, 0)
        }
    }

    fun playNextGeneratedMix(mix: GeneratedSmartMix) {
        val trackMap = allTracks.value.associateBy { it.id }
        val mixTracks = mix.trackIds.mapNotNull { trackMap[it] }
        if (mixTracks.isNotEmpty()) {
            container.playerConnection.addPlayNext(mixTracks)
            showMessage("Queued \"${mix.title}\" (${mixTracks.size} tracks) next.")
        }
    }

    fun queueGeneratedMix(mix: GeneratedSmartMix) {
        val trackMap = allTracks.value.associateBy { it.id }
        val mixTracks = mix.trackIds.mapNotNull { trackMap[it] }
        if (mixTracks.isNotEmpty()) {
            container.playerConnection.addToEnd(mixTracks)
            showMessage("Added \"${mix.title}\" (${mixTracks.size} tracks) to queue.")
        }
    }

    fun playSimilarRadioByTrackId(trackId: Long = -1L, addToQueueOnly: Boolean = false) {
        val playable = allTracks.value.filter { !WhiteNoiseEngine.isWhiteNoiseTrack(it) }
        if (playable.isEmpty()) {
            showMessage("No playable tracks found for Radio.")
            return
        }
        val seed = playable.firstOrNull { it.id == trackId }
            ?: playbackState.value.currentTrack?.takeIf { !WhiteNoiseEngine.isWhiteNoiseTrack(it) }
            ?: playable.maxByOrNull { it.playCount * 2L + it.rating * 3L + (if (it.isFavorite) 5L else 0L) }
            ?: playable.first()
        playSimilarRadio(seed = seed, addToQueueOnly = addToQueueOnly)
    }

    fun playSimilarRadio(seed: TrackEntity) = playSimilarRadio(seed = seed, addToQueueOnly = false)

    fun playSimilarRadio(seed: TrackEntity, addToQueueOnly: Boolean) {
        viewModelScope.launch(Dispatchers.Default) {
            val pool = allTracks.value.filter { !WhiteNoiseEngine.isWhiteNoiseTrack(it) }
            if (pool.isEmpty()) {
                showMessage("No tracks available for Radio.")
                return@launch
            }
            val cfg = settings.value.vibeRadioConfig
            val splitEnabled = settings.value.splitArtistNamesEnabled
            val seedProfile = VibeAnalyzer.analyze(seed)
            val scored = QueueFlowOrganizer.buildVibeRadioTracks(
                seed = seed,
                tracks = pool,
                config = cfg,
                splitArtistsEnabled = splitEnabled
            )
            val radioQueue = scored.map { it.track }.ifEmpty { listOf(seed) }
            withContext(Dispatchers.Main.immediate) {
                if (addToQueueOnly) {
                    container.playerConnection.addToEnd(radioQueue)
                } else {
                    container.playerConnection.playTracks(radioQueue, 0)
                }
            }
            val cue = buildString {
                append(seedProfile.primaryVibe.shortLabel)
                if (seedProfile.effectiveBpm > 0) append(" • ${seedProfile.effectiveBpm} BPM")
                seedProfile.keyInfo?.let { append(" • ${it.camelotCode}") }
            }
            val verb = if (addToQueueOnly) "Queued" else "Playing"
            showMessage("$verb ${radioQueue.size}-track radio ($cue) from \"${seed.title}\".")
        }
    }

    suspend fun getTracksForPlaylist(playlistId: Long): List<TrackEntity> =
        withContext(Dispatchers.IO) {
            db.playlistDao().getPlaylistTracksOnce(playlistId)
        }

    suspend fun getTracksForAlbum(albumName: String, albumArtist: String): List<TrackEntity> =
        kotlinx.coroutines.withContext(Dispatchers.IO) {
            val mergeIgnoreCase = settings.value.mergeDuplicateAlbumsIgnoreCase
            val groupByAlbumArtist = settings.value.groupByAlbumArtist
            val pool = allTracks.value.ifEmpty { db.trackDao().getAllAvailableTracks() }
            val matched = pool.filter { t ->
                val aMatch = if (mergeIgnoreCase) {
                    t.album.trim().equals(albumName.trim(), ignoreCase = true)
                } else {
                    t.album.trim() == albumName.trim()
                }
                val candArtist = if (groupByAlbumArtist) t.albumArtist.ifBlank { t.artist } else t.artist
                val artMatch = if (mergeIgnoreCase) {
                    candArtist.trim().equals(albumArtist.trim(), ignoreCase = true)
                } else {
                    candArtist.trim() == albumArtist.trim()
                }
                aMatch && artMatch
            }
            matched.sortedWith(
                compareBy<TrackEntity> { it.discNumber.coerceAtLeast(1) }
                    .thenBy { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
                    .thenBy { it.title.lowercase() }
            )
        }

    suspend fun getTracksForArtist(artistName: String, isAlbumArtist: Boolean): List<TrackEntity> =
        withContext(Dispatchers.Default) {
            val pool = allTracks.value.ifEmpty {
                withContext(Dispatchers.IO) { db.trackDao().getAllAvailableTracks() }
            }
            filterTracksForArtist(pool, artistName, isAlbumArtist).sortedWith(
                compareBy<TrackEntity> { it.album.lowercase() }
                    .thenBy { it.discNumber.coerceAtLeast(1) }
                    .thenBy { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
                    .thenBy { it.title.lowercase() }
            )
        }

    suspend fun getTracksForGenre(genreName: String): List<TrackEntity> =
        kotlinx.coroutines.withContext(Dispatchers.IO) {
            db.trackDao().queryTracksRaw(
                SmartPlaylistEvaluator.buildLibraryQuery(
                    SortField.TITLE, SortDirection.ASC, LibraryFilter(),
                    "COALESCE(NULLIF(genre, ''), 'Unknown Genre') = ?", listOf(genreName)
                )
            )
        }

    suspend fun getTracksForYear(year: Int): List<TrackEntity> =
        kotlinx.coroutines.withContext(Dispatchers.IO) {
            db.trackDao().queryTracksRaw(
                SmartPlaylistEvaluator.buildLibraryQuery(
                    SortField.ALBUM, SortDirection.ASC, LibraryFilter(),
                    "year = ?", listOf(year)
                )
            )
        }

    suspend fun getTracksForFolder(folderPath: String): List<TrackEntity> =
        kotlinx.coroutines.withContext(Dispatchers.IO) {
            db.trackDao().queryTracksRaw(
                SmartPlaylistEvaluator.buildLibraryQuery(
                    SortField.TITLE, SortDirection.ASC, LibraryFilter(),
                    "folderPath = ?", listOf(folderPath)
                )
            )
        }

    fun addUserSafFolder(treeUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val (readOk, writeOk) = com.example.core.util.StorageAccessHelper.takePersistableSafPermission(getApplication(), treeUri)
            if (!readOk) {
                showMessage("Could not acquire read access for selected folder.")
                return@launch
            }
            container.libraryScanner.addSafFolder(treeUri, isExcluded = false)
            val accessNote = if (writeOk) "Read + Write access" else "Read-only access"
            showMessage("Added music location ($accessNote).")
        }
    }

    fun addUserPathFolder(dirPath: String, displayName: String) {
        if (dirPath.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            container.libraryScanner.addPathFolder(dirPath, displayName)
            showMessage("Added folder \"$displayName\".")
        }
    }

    fun removeScanFolder(folderId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            db.customizationAndCacheDao().deleteScanFolder(folderId)
        }
    }

    fun completeFirstTimeSetup(
        scanOnlyUserFolders: Boolean,
        startScanNow: Boolean
    ) {
        viewModelScope.launch {
            val hasAnyIncludedFolder = withContext(Dispatchers.IO) {
                db.customizationAndCacheDao().getScanFoldersOnce().any { !it.isExcluded }
            }
            val effectiveScanOnlyUserFolders = scanOnlyUserFolders && hasAnyIncludedFolder
            container.settingsRepository.updateSettings {
                it.copy(
                    hasCompletedFirstSetup = true,
                    scanOnlyUserFolders = effectiveScanOnlyUserFolders
                )
            }
            if (startScanNow) {
                triggerLibraryScan(forceRefresh = false)
            }
        }
    }

    fun excludeFolder(folderPath: String, folderName: String) {
        if (folderPath.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            container.libraryScanner.excludeFolderPath(folderPath, folderName)
            showMessage("Excluded folder \"$folderName\".")
        }
    }

    fun includeFolder(folderPath: String, folderName: String) {
        if (folderPath.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            container.libraryScanner.includeFolderPath(folderPath)
            showMessage("Re-included \"$folderName\".")
        }
    }

    fun shuffleAllByAlbum() {
        val tracks = allTracks.value
        if (tracks.isEmpty()) {
            showMessage("No tracks in library yet.")
            return
        }
        container.playerConnection.shuffleByAlbum(tracks)
        showMessage("Shuffling library by album order.")
    }

    fun shufflePlayAll() {
        val tracks = allTracks.value
        if (tracks.isEmpty()) {
            showMessage("No tracks in library yet.")
            return
        }
        container.playerConnection.playTracks(tracks.shuffled(), 0, shuffle = true)
        showMessage("Shuffling ${tracks.size} track(s).")
    }

    fun applyMagicDjFlowToQueue() {
        val applied = container.playerConnection.applyMagicDjFlow()
        if (applied) {
            showMessage("Applied Magic DJ Flow: balanced artists & smooth transitions.")
        } else {
            showMessage("Queue needs at least 3 tracks to organize Magic DJ Flow.")
        }
    }

    fun resolveRecentHeardSeeds(
        tracks: List<TrackEntity> = allTracks.value,
        maxSeeds: Int = 5
    ): List<TrackEntity> = resolveRecentHeardSeedsWithHistory(
        tracks = tracks,
        history = playbackHistory.value,
        maxSeeds = maxSeeds
    )

    private fun resolveRecentHeardSeedsWithHistory(
        tracks: List<TrackEntity>,
        history: List<PlaybackHistoryEntity>,
        maxSeeds: Int = 5
    ): List<TrackEntity> {
        val recentIds = buildList {
            history.asSequence()
                .filter { !it.skipped }
                .map { it.trackId }
                .forEach { add(it) }
            history.asSequence()
                .filter { it.skipped }
                .map { it.trackId }
                .forEach { add(it) }
            val lastId = settings.value.lastPlayedTrackId
            if (lastId > 0L) add(lastId)
        }
        return QueueFlowOrganizer.resolveRecentHeardSeeds(
            tracks = tracks,
            currentTrack = playbackState.value.currentTrack,
            recentTrackIds = recentIds,
            maxSeeds = maxSeeds
        )
    }

    fun playQuickVibePreset(preset: QuickVibePreset) {
        viewModelScope.launch(Dispatchers.Default) {
            val playable = allTracks.value.filter { !WhiteNoiseEngine.isWhiteNoiseTrack(it) }
            if (playable.isEmpty()) {
                showMessage("No tracks in library yet.")
                return@launch
            }
            val history = playbackHistory.value.ifEmpty {
                withContext(Dispatchers.IO) { db.historyAndStatsDao().getRecentHistoryOnce() }
            }
            val recentSeeds = resolveRecentHeardSeedsWithHistory(playable, history)
            val seed = recentSeeds.firstOrNull()
            val curated = QueueFlowOrganizer.buildQuickVibeQueue(
                preset = preset,
                tracks = playable,
                seedTrack = seed,
                recentSeeds = recentSeeds
            )
            if (curated.isEmpty()) {
                showMessage("Could not build ${preset.label} queue.")
                return@launch
            }
            withContext(Dispatchers.Main) {
                container.playerConnection.playTracks(curated, 0, shuffle = false)
            }
            val anchorCue = if (preset == QuickVibePreset.HARMONIC_MATCH && seed != null) {
                val p = VibeAnalyzer.analyze(seed)
                buildString {
                    append("Playing Harmonic Mix (${curated.size})")
                    if (p.effectiveBpm > 0) append(" • ${p.effectiveBpm} BPM")
                    p.keyInfo?.let { append(" • ${it.displayBadge}") }
                }
            } else {
                "Playing ${preset.label} (${curated.size} tracks)"
            }
            showMessage(anchorCue)
        }
    }

    fun playVibeMixForTrack(track: TrackEntity) {
        viewModelScope.launch(Dispatchers.Default) {
            val playable = allTracks.value.filter { !WhiteNoiseEngine.isWhiteNoiseTrack(it) }
            if (playable.isEmpty()) return@launch
            val curated = QueueFlowOrganizer.buildQuickVibeQueue(
                preset = QuickVibePreset.HARMONIC_MATCH,
                tracks = playable,
                seedTrack = track
            )
            if (curated.isNotEmpty()) {
                withContext(Dispatchers.Main) {
                    container.playerConnection.playTracks(curated, 0, shuffle = false)
                }
                val profile = VibeAnalyzer.analyze(track)
                showMessage("Playing ${profile.primaryVibe.label} mix (${curated.size} tracks)")
            }
        }
    }

    fun playCustomTrackList(
        tracks: List<TrackEntity>,
        startIndex: Int = 0,
        shuffle: Boolean = false,
        statusMessage: String? = null
    ) {
        if (tracks.isEmpty()) {
            showMessage("No matching tracks to play.")
            return
        }
        val safeIdx = startIndex.coerceIn(0, tracks.lastIndex)
        container.playerConnection.playTracks(tracks, safeIdx, shuffle = shuffle)
        if (!statusMessage.isNullOrBlank()) {
            showMessage(statusMessage)
        }
    }

    fun queueNextCustomTracks(tracks: List<TrackEntity>, label: String = "tracks") {
        if (tracks.isEmpty()) {
            showMessage("No tracks to queue.")
            return
        }
        container.playerConnection.addPlayNext(tracks)
        showMessage("Queued ${tracks.size} $label to play next.")
    }

    fun appendCustomTracksToQueue(tracks: List<TrackEntity>, label: String = "tracks") {
        if (tracks.isEmpty()) {
            showMessage("No tracks to add.")
            return
        }
        container.playerConnection.addToEnd(tracks)
        showMessage("Added ${tracks.size} $label to queue.")
    }

    fun saveCustomTrackPlaylist(name: String, description: String, tracks: List<TrackEntity>) {
        if (tracks.isEmpty()) {
            showMessage("Add at least 1 matching track before saving.")
            return
        }
        val cleanName = name.trim().ifBlank { "Vibe Mix" }
        createPlaylist(
            name = cleanName,
            description = description.trim(),
            initialTrackIds = tracks.map { it.id }
        )
    }

    suspend fun detectTrackBpmAndKey(track: TrackEntity): Pair<Int, String>? {
        val analyzed = AudioVibeAnalyzer.analyzeTrackAudio(getApplication(), track) ?: return null
        if (track.id > 0L && (analyzed.bpm > 0 || analyzed.musicalKey.isNotBlank())) {
            withContext(Dispatchers.IO) {
                db.trackDao().updateInferredBpmAndKeyIfMissing(
                    trackId = track.id,
                    bpm = analyzed.bpm,
                    musicalKey = analyzed.musicalKey
                )
            }
        }
        return analyzed.bpm to analyzed.musicalKey
    }

    fun scheduleAutoScanBpmAndKey(prioritizedUris: List<String> = emptyList()) {
        if (_vibeBatchScanState.value.isScanning && prioritizedUris.isEmpty()) return
        autoBpmKeyScanJob?.cancel()
        autoBpmKeyScanJob = viewModelScope.launch(Dispatchers.IO) {
            runBpmAndKeyScan(prioritizedUris = prioritizedUris, userInitiated = false)
        }
    }

    fun analyzeLibraryVibesMissingTags() {
        if (_vibeBatchScanState.value.isScanning && autoBpmKeyScanJob?.isActive != true) return
        autoBpmKeyScanJob?.cancel()
        autoBpmKeyScanJob = viewModelScope.launch(Dispatchers.IO) {
            runBpmAndKeyScan(prioritizedUris = emptyList(), userInitiated = true)
        }
    }

    private suspend fun runBpmAndKeyScan(
        prioritizedUris: List<String>,
        userInitiated: Boolean
    ) {
        val prioritySet = if (prioritizedUris.isEmpty()) emptySet() else prioritizedUris.toHashSet()
        val pool = allTracks.value.ifEmpty { db.trackDao().getAllAvailableTracks() }
        val targets = pool
            .asSequence()
            .filter {
                it.id > 0L &&
                    !it.isDemoTrack() &&
                    !WhiteNoiseEngine.isWhiteNoiseTrack(it) &&
                    (it.bpm <= 0 || it.musicalKey.isBlank()) &&
                    (userInitiated || it.id !in sessionAnalyzedVibeIds)
            }
            .sortedWith(
                compareByDescending<TrackEntity> { it.contentUri in prioritySet }
                    .thenByDescending { it.dateAddedSec }
            )
            .toList()
        if (targets.isEmpty()) {
            if (userInitiated) {
                showMessage("All local tracks already have BPM & musical key metadata.")
            }
            return
        }
        _vibeBatchScanState.value = VibeBatchScanState(
            isScanning = true,
            scannedCount = 0,
            totalCount = targets.size,
            updatedCount = 0
        )
        var updated = 0
        var activeTrackUpdated = false
        val activePlayingId = playbackState.value.currentTrack?.id
        try {
            val scopeActive = kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]
            for (idx in targets.indices) {
                if (scopeActive?.isActive == false) break
                val track = targets[idx]
                sessionAnalyzedVibeIds.add(track.id)
                val analyzed = runCatching {
                    AudioVibeAnalyzer.analyzeTrackAudio(getApplication(), track)
                }.getOrNull()
                if (analyzed != null && (analyzed.bpm > 0 || analyzed.musicalKey.isNotBlank())) {
                    db.trackDao().updateInferredBpmAndKeyIfMissing(
                        trackId = track.id,
                        bpm = analyzed.bpm,
                        musicalKey = analyzed.musicalKey
                    )
                    updated++
                    if (activePlayingId == track.id) activeTrackUpdated = true
                }
                _vibeBatchScanState.value = VibeBatchScanState(
                    isScanning = true,
                    scannedCount = idx + 1,
                    totalCount = targets.size,
                    updatedCount = updated
                )
                if (!userInitiated) kotlinx.coroutines.delay(35L)
            }
        } finally {
            _vibeBatchScanState.value = VibeBatchScanState(
                isScanning = false,
                scannedCount = targets.size,
                totalCount = targets.size,
                updatedCount = updated
            )
            if (activeTrackUpdated) {
                container.playerConnection.refreshCurrentTrackFromDb(syncMediaMetadata = false)
            }
        }
        if (userInitiated) {
            showMessage("Detected BPM & key for $updated of ${targets.size} track(s).")
        }
    }

    fun playFilteredTracks(
        playNext: Boolean = false,
        addToEnd: Boolean = false,
        shuffle: Boolean = false,
        successMessage: String? = null,
        emptyMessage: String? = null,
        predicate: (TrackEntity) -> Boolean
    ) {
        viewModelScope.launch(Dispatchers.Default) {
            val matched = allTracks.value.filter(predicate)
            if (matched.isEmpty()) {
                emptyMessage?.let { showMessage(it) }
                return@launch
            }
            val prepared = if (shuffle) matched.shuffled() else matched
            withContext(Dispatchers.Main) {
                when {
                    playNext -> container.playerConnection.addPlayNext(prepared)
                    addToEnd -> container.playerConnection.addToEnd(prepared)
                    else -> container.playerConnection.playTracks(prepared, 0, shuffle = shuffle)
                }
            }
            successMessage?.let { showMessage(it) }
        }
    }

    fun playArtistTracks(
        artistName: String,
        isAlbumArtist: Boolean,
        splitEnabled: Boolean,
        playNext: Boolean,
        successMessage: String
    ) {
        playFilteredTracks(
            playNext = playNext,
            addToEnd = !playNext,
            successMessage = successMessage
        ) { tr ->
            val raw = if (isAlbumArtist) tr.albumArtist.ifBlank { tr.artist } else tr.artist
            raw.equals(artistName, ignoreCase = true) ||
                TextNormalizer.splitArtistNamesIfEnabled(raw, splitEnabled)
                    .any { it.equals(artistName, ignoreCase = true) }
        }
    }

    fun playLosslessShortcut() {
        playFilteredTracks(
            shuffle = true,
            emptyMessage = "No lossless tracks indexed yet."
        ) { it.format.uppercase() in LOSSLESS_FORMATS || it.bitDepth >= 24 }
    }

    fun playUnplayedShortcut() {
        playFilteredTracks(
            shuffle = true,
            emptyMessage = "You've played every track in your library!"
        ) { it.playCount == 0 }
    }

    fun duplicatePlaylist(playlistId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val pl = db.playlistDao().getAllPlaylistsOnce().firstOrNull { it.id == playlistId } ?: return@launch
            val tracks = db.playlistDao().getPlaylistTracksOnce(playlistId).map { it.id }
            if (tracks.isEmpty()) {
                showMessage("Cannot duplicate an empty playlist.")
                return@launch
            }
            val newId = db.playlistDao().insertPlaylist(PlaylistEntity(name = "${pl.name} (Copy)", description = pl.description))
            db.playlistDao().replacePlaylistTracks(newId, tracks)
            showMessage("Duplicated \"${pl.name}\".")
        }
    }

    fun mergePlaylists(sourceId: Long, targetId: Long) {
        if (sourceId == targetId) return
        viewModelScope.launch(Dispatchers.IO) {
            val targetTracks = db.playlistDao().getPlaylistTracksOnce(targetId).map { it.id }
            val sourceTracks = db.playlistDao().getPlaylistTracksOnce(sourceId).map { it.id }
            db.playlistDao().replacePlaylistTracks(targetId, (targetTracks + sourceTracks).distinct())
            showMessage("Merged playlists.")
        }
    }

    fun saveQueueAsPlaylist(name: String) {
        val clean = name.trim().ifBlank { "Saved Queue" }
        viewModelScope.launch(Dispatchers.IO) {
            val ids = db.queueDao().getQueueTrackIdsOnce()
            if (ids.isEmpty()) {
                showMessage("Queue is empty.")
                return@launch
            }
            val id = db.playlistDao().insertPlaylist(PlaylistEntity(name = clean))
            db.playlistDao().replacePlaylistTracks(id, ids)
            showMessage("Saved queue as \"$clean\".")
        }
    }

    fun saveSmartPlaylist(entity: SmartPlaylistEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.playlistDao().upsertSmartPlaylist(entity.copy(updatedAt = System.currentTimeMillis()))
            showMessage("Saved smart playlist \"${entity.name}\".")
        }
    }

    fun deleteSmartPlaylist(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            db.playlistDao().deleteSmartPlaylist(id)
        }
    }

    // Bookmarks
    fun observeBookmarks(trackId: Long) = db.historyAndStatsDao().observeBookmarks(trackId)

    fun observeAllBookmarks() = db.historyAndStatsDao().observeAllBookmarks()

    fun addBookmark(trackId: Long, label: String, positionMs: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            db.historyAndStatsDao().insertBookmark(
                com.example.data.db.BookmarkEntity(
                    trackId = trackId,
                    label = label.ifBlank { "Bookmark" },
                    positionMs = positionMs
                )
            )
            showMessage("Saved mark at ${TextNormalizer.formatDuration(positionMs)}")
        }
    }

    fun renameBookmark(id: Long, label: String) {
        val clean = label.trim()
        if (clean.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            db.historyAndStatsDao().renameBookmark(id, clean)
            showMessage("Updated mark label.")
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            db.historyAndStatsDao().deleteBookmark(id)
        }
    }

    fun playTrackAtPosition(track: TrackEntity, positionMs: Long) {
        container.playerConnection.playTracks(
            tracks = listOf(track),
            startIndex = 0,
            startPositionMs = positionMs.coerceAtLeast(0L)
        )
    }

    // Themes
    fun updateThemeConfig(transform: (ThemeConfig) -> ThemeConfig) {
        viewModelScope.launch {
            container.settingsRepository.updateThemeConfig(transform)
            CadenceWidgetUpdater.onThemeChanged(getApplication())
        }
    }

    fun saveCustomTheme(name: String, config: ThemeConfig) {
        val clean = name.trim()
        if (clean.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            db.customizationAndCacheDao().upsertCustomTheme(
                CustomThemeEntity(name = clean, configJson = json.encodeToString(config))
            )
            showMessage("Saved custom theme \"$clean\".")
        }
    }

    fun deleteCustomTheme(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            db.customizationAndCacheDao().deleteCustomTheme(id)
        }
    }

    fun renameCustomTheme(entity: CustomThemeEntity, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            db.customizationAndCacheDao().upsertCustomTheme(
                entity.copy(name = clean)
            )
            showMessage("Renamed theme to \"$clean\".")
        }
    }

    fun overwriteCustomTheme(entity: CustomThemeEntity, config: ThemeConfig) {
        viewModelScope.launch(Dispatchers.IO) {
            db.customizationAndCacheDao().upsertCustomTheme(
                entity.copy(configJson = json.encodeToString(config))
            )
            showMessage("Updated \"${entity.name}\" with current Studio colors.")
        }
    }

    fun pinArtworkPaletteAsCustomTheme(
        vibrantHex: Long,
        mutedHex: Long,
        name: String = "Cover Palette"
    ) {
        val current = settings.value.themeConfig
        val updated = current.copy(
            presetId = "custom_pinned",
            primaryHex = vibrantHex,
            secondaryHex = mutedHex,
            useArtworkColors = false,
            useDynamicSystemColors = false
        )
        viewModelScope.launch(Dispatchers.IO) {
            container.settingsRepository.updateThemeConfig { updated }
            CadenceWidgetUpdater.onThemeChanged(getApplication())
            db.customizationAndCacheDao().upsertCustomTheme(
                CustomThemeEntity(name = name.trim().ifBlank { "Cover Palette" }, configJson = json.encodeToString(updated))
            )
            showMessage("Pinned active cover colors as theme \"$name\".")
        }
    }

    fun applyCoverArtworkAsTheme(
        artworkUri: String?,
        contentUri: String?,
        label: String = "Cover Art"
    ) {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val palette = withContext(Dispatchers.IO) {
                loadTrackArtworkBitmap(ctx, artworkUri, contentUri, maxDimPx = 160)?.let { bmp ->
                    try {
                        extractArtworkPalette(bmp)
                    } finally {
                        bmp.recycle()
                    }
                }
            }
            if (palette == null) {
                showMessage("No artwork colors found for \"$label\".")
                return@launch
            }
            val primaryHex = palette.vibrant.toArgb().toLong() and 0xFFFFFFFFL
            val secondaryHex = palette.muted.toArgb().toLong() and 0xFFFFFFFFL
            val updated = settings.value.themeConfig.copy(
                presetId = "cover_theme",
                primaryHex = primaryHex,
                secondaryHex = secondaryHex,
                useArtworkColors = false,
                useDynamicSystemColors = false
            )
            container.settingsRepository.updateThemeConfig { updated }
            CadenceWidgetUpdater.onThemeChanged(ctx)
            showMessage("Applied cover colors from \"$label\" as theme.")
        }
    }

    fun shareTracklistAsText(listTitle: String, tracks: List<TrackEntity>) {
        if (tracks.isEmpty()) return
        val ctx = getApplication<Application>()
        val body = buildString {
            appendLine(listTitle)
            appendLine("=".repeat(listTitle.length.coerceAtMost(32)))
            tracks.take(150).forEachIndexed { idx, t ->
                appendLine("${idx + 1}. ${t.artist} — ${t.title} (${TextNormalizer.formatDuration(t.durationMs)})")
            }
            if (tracks.size > 150) {
                appendLine("...and ${tracks.size - 150} more track(s)")
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, listTitle)
            putExtra(Intent.EXTRA_TITLE, listTitle)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        val chooser = Intent.createChooser(intent, "Share Tracklist").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(chooser) }
            .onFailure { showMessage("No app available to share tracklist.") }
    }

    private fun resolveShareableTrackUri(ctx: Context, track: TrackEntity, authority: String): Uri? {
        if (track.isDemoTrack()) return null
        if (track.filePath.isNotBlank()) {
            val file = File(track.filePath)
            if (file.exists() && file.canRead()) {
                val provided = runCatching { FileProvider.getUriForFile(ctx, authority, file) }.getOrNull()
                if (provided != null) return provided
            }
        }
        val rawUriStr = track.contentUri.trim()
        if (rawUriStr.isBlank()) return null
        val parsed = runCatching { Uri.parse(rawUriStr) }.getOrNull() ?: return null
        return when (parsed.scheme?.lowercase()) {
            "file" -> {
                val path = parsed.path ?: return null
                val file = File(path)
                if (file.exists() && file.canRead()) {
                    runCatching { FileProvider.getUriForFile(ctx, authority, file) }.getOrNull()
                } else null
            }
            "content" -> {
                if (rawUriStr.startsWith("content://media/", ignoreCase = true)) {
                    parsed
                } else {
                    // Copy SAF / third-party content URIs into FileProvider-backed cache so share targets can read them.
                    runCatching {
                        val ext = track.format.trim().lowercase().takeIf { it.isNotBlank() && it.length <= 6 }
                            ?: track.fileName.substringAfterLast('.', "").lowercase().takeIf { it.isNotBlank() && it.length <= 6 }
                            ?: "mp3"
                        val safeBase = TextNormalizer.sanitizeFilename(
                            track.title.ifBlank { "shared_track_${track.id}" }
                        ).ifBlank { "shared_track" }
                        val dir = File(ctx.cacheDir, "shared_audio").apply { mkdirs() }
                        val outFile = File(dir, "${safeBase}_${track.id}.$ext")
                        ctx.contentResolver.openInputStream(parsed)?.use { input ->
                            outFile.outputStream().use { output -> input.copyTo(output) }
                        } ?: return@runCatching null
                        FileProvider.getUriForFile(ctx, authority, outFile)
                    }.getOrNull() ?: parsed
                }
            }
            else -> null
        }
    }

    // Share intents
    fun shareTracks(tracks: List<TrackEntity>) {
        if (tracks.isEmpty()) return
        if (tracks.all { it.isDemoTrack() }) {
            val header = if (tracks.size == 1) {
                "${tracks.first().title} — ${tracks.first().artist}"
            } else {
                "Cadence Demo Tracks"
            }
            shareTracklistAsText(header, tracks)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val authority = "${ctx.packageName}.fileprovider"
            val uris = tracks.mapNotNull { t -> resolveShareableTrackUri(ctx, t, authority) }
            if (uris.isEmpty()) {
                withContext(Dispatchers.Main.immediate) {
                    showMessage("Unable to access audio file(s) to share.")
                }
                return@launch
            }
            val shareLabel = if (tracks.size == 1) {
                val single = tracks.first()
                listOf(single.artist, single.title).filter { it.isNotBlank() }.joinToString(" — ")
                    .ifBlank { "Shared Audio" }
            } else {
                "${tracks.size} Audio Tracks"
            }
            val intent = if (uris.size == 1) {
                Intent(Intent.ACTION_SEND).apply {
                    type = "audio/*"
                    putExtra(Intent.EXTRA_STREAM, uris.first())
                    putExtra(Intent.EXTRA_SUBJECT, shareLabel)
                    putExtra(Intent.EXTRA_TITLE, shareLabel)
                }
            } else {
                Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "audio/*"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                    putExtra(Intent.EXTRA_SUBJECT, shareLabel)
                    putExtra(Intent.EXTRA_TITLE, shareLabel)
                }
            }.apply {
                clipData = ClipData.newUri(ctx.contentResolver, shareLabel, uris.first()).apply {
                    uris.drop(1).forEach { extraUri -> addItem(ClipData.Item(extraUri)) }
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Share Audio").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            withContext(Dispatchers.Main.immediate) {
                runCatching { ctx.startActivity(chooser) }
                    .onFailure { showMessage("No app available to share this audio.") }
            }
        }
    }

    fun deleteTrack(track: TrackEntity) {
        viewModelScope.launch {
            container.libraryScanner.deleteTrackFile(track)
                .onSuccess {
                    container.playerConnection.removeTracksByIds(setOf(track.id))
                    showMessage("Deleted \"${track.title}\".")
                }
                .onFailure { showMessage(it.localizedMessage ?: "Delete failed.") }
        }
    }

    fun deleteTrackWithPermission(
        track: TrackEntity,
        onNeedsPermission: (IntentSender, TrackEntity) -> Unit
    ) {
        viewModelScope.launch {
            when (val out = container.libraryScanner.deleteTrackSmart(track)) {
                is com.example.data.scanner.LibraryScanner.TrackDeleteOutcome.Deleted -> {
                    container.playerConnection.removeTracksByIds(setOf(track.id))
                    showMessage("Deleted \"${track.title}\".")
                }
                is com.example.data.scanner.LibraryScanner.TrackDeleteOutcome.NeedsPermission -> {
                    onNeedsPermission(out.intentSender, track)
                }
                is com.example.data.scanner.LibraryScanner.TrackDeleteOutcome.Failed -> {
                    showMessage(out.reason)
                }
            }
        }
    }

    fun finalizeDeletedTrack(track: TrackEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            container.playerConnection.removeTracksByIds(setOf(track.id))
            db.trackDao().deleteTrackById(track.id)
            showMessage("Deleted \"${track.title}\".")
        }
    }

    fun renameTrackFileInteractive(
        track: TrackEntity,
        newFileName: String,
        onNeedsRuntimePermission: (String) -> Unit = {
            showMessage("Storage permission needed to rename files.")
        },
        onNeedsFolderAccess: (String, String) -> Unit = { _, reason ->
            showMessage(reason)
        },
        onNeedsPermission: (PendingIntent) -> Unit
    ) {
        viewModelScope.launch {
            val (outcome, updated) = container.tagEditorEngine.renameTrackFileWithOutcome(track, newFileName)
            when (outcome) {
                is TagWriteOutcome.Success -> {
                    if (updated != null) {
                        container.playerConnection.refreshCurrentTrackFromDb(syncMediaMetadata = true)
                    }
                    showMessage(outcome.message)
                }
                is TagWriteOutcome.NeedsRuntimeStoragePermission -> onNeedsRuntimePermission(outcome.permission)
                is TagWriteOutcome.NeedsFolderWriteAccess -> onNeedsFolderAccess(outcome.folderHint, outcome.reason)
                is TagWriteOutcome.NeedsUserPermission -> onNeedsPermission(outcome.pendingIntent)
                is TagWriteOutcome.Failure -> showMessage(outcome.reason)
            }
        }
    }

    fun exportZipBackup(targetUri: Uri) {
        viewModelScope.launch {
            container.backupManager.exportZipBackup(targetUri)
                .onSuccess { showMessage(it) }
                .onFailure { showMessage("Backup failed: ${it.localizedMessage}") }
        }
    }

    fun importZipBackup(sourceUri: Uri) {
        viewModelScope.launch {
            container.backupManager.importZipBackup(sourceUri)
                .onSuccess { showMessage(it) }
                .onFailure { showMessage("Restore failed: ${it.localizedMessage}") }
        }
    }

    fun exportLibraryCsv(targetUri: Uri) {
        viewModelScope.launch {
            container.backupManager.exportLibraryCsv(targetUri)
                .onSuccess { count -> showMessage("Exported $count tracks to CSV.") }
                .onFailure { showMessage("CSV export failed: ${it.localizedMessage}") }
        }
    }

    fun deleteTracks(tracks: List<TrackEntity>) {
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            val deletedIds = HashSet<Long>()
            tracks.forEach { t ->
                if (container.libraryScanner.deleteTrackFile(t).isSuccess) deletedIds.add(t.id)
            }
            if (deletedIds.isNotEmpty()) {
                container.playerConnection.removeTracksByIds(deletedIds)
            }
            showMessage("Deleted ${deletedIds.size}/${tracks.size} track(s).")
        }
    }

    fun resetStatistics() {
        viewModelScope.launch(Dispatchers.IO) {
            db.trackDao().resetListeningStatistics()
            db.historyAndStatsDao().clearPlaybackHistory()
            showMessage("Listening statistics reset.")
        }
    }

    fun updateSettings(transform: (AppSettingsSnapshot) -> AppSettingsSnapshot) {
        viewModelScope.launch(Dispatchers.IO) {
            container.settingsRepository.updateSettings(transform)
        }
    }

    fun safeRemoveQueueItem(index: Int): Boolean {
        return container.playerConnection.removeQueueItem(index)
    }

    fun safeClearQueue(): Boolean {
        return container.playerConnection.clearQueue()
    }

    fun safeClearUpNext(): Boolean {
        return container.playerConnection.clearUpNext()
    }

    fun dismissHomeTagTip() {
        updateSettings { it.copy(hasDismissedHomeTagTip = true) }
    }

    fun moveLibraryTab(tab: LibraryTabKey, delta: Int, visibleOnly: Boolean = false) {
        updateSettings { cur ->
            val order = (cur.libraryTabOrder + LibraryTabKey.entries.filter { it !in cur.libraryTabOrder })
                .distinct()
                .toMutableList()
            if (visibleOnly) {
                val visible = order.filter { it !in cur.hiddenLibraryTabs }.toMutableList()
                val pos = visible.indexOf(tab)
                val targetPos = pos + delta
                if (pos in visible.indices && targetPos in visible.indices) {
                    val partner = visible[targetPos]
                    val idxA = order.indexOf(tab)
                    val idxB = order.indexOf(partner)
                    if (idxA >= 0 && idxB >= 0) {
                        order[idxA] = partner
                        order[idxB] = tab
                    }
                }
            } else {
                val idx = order.indexOf(tab)
                val target = idx + delta
                if (idx in order.indices && target in order.indices) {
                    order.removeAt(idx)
                    order.add(target, tab)
                }
            }
            cur.copy(libraryTabOrder = order)
        }
    }

    fun toggleLibraryTabVisibility(tab: LibraryTabKey, show: Boolean) {
        updateSettings { cur ->
            val nextHidden = if (show) {
                cur.hiddenLibraryTabs - tab
            } else {
                val remaining = cur.libraryTabOrder.filter { it !in cur.hiddenLibraryTabs && it != tab }
                if (remaining.isEmpty()) cur.hiddenLibraryTabs else cur.hiddenLibraryTabs + tab
            }
            cur.copy(hiddenLibraryTabs = nextHidden)
        }
    }

    fun resetDefaultLibraryTabs() {
        updateSettings {
            it.copy(
                libraryTabOrder = LibraryTabKey.entries,
                hiddenLibraryTabs = emptySet()
            )
        }
    }

    suspend fun saveCoverArtToGallery(
        artworkUri: String?,
        contentUri: String?,
        title: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val ctx = getApplication<Application>()
        val pair = loadOriginalArtworkBytes(ctx, artworkUri, contentUri)
            ?: return@withContext Result.failure(IllegalStateException("No cover art available to save."))
        val (bytes, mime) = pair
        val ext = if (mime == "image/png") "png" else "jpg"
        val cleanName = TextNormalizer.sanitizeFilename(title).ifBlank { "Cadence_Cover" }
        val fileName = "${cleanName}_${System.currentTimeMillis()}.$ext"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, mime)
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Cadence")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Unable to create image entry.")
                ctx.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                    out.flush()
                } ?: error("Unable to open output stream.")
                val doneValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                ctx.contentResolver.update(uri, doneValues, null, null)
                "Saved to Pictures/Cadence/$fileName"
            }
        } else {
            val canWrite = com.example.core.util.StorageAccessHelper.detectFast(ctx).hasDirectFileWrite
            if (!canWrite) {
                Result.failure(IllegalStateException("Grant storage write permission to save cover images."))
            } else {
                runCatching {
                    val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Cadence")
                        .apply { mkdirs() }
                    val outFile = File(dir, fileName)
                    outFile.writeBytes(bytes)
                    android.media.MediaScannerConnection.scanFile(ctx, arrayOf(outFile.absolutePath), arrayOf(mime), null)
                    "Saved to Pictures/Cadence/$fileName"
                }
            }
        }
    }

    suspend fun saveCoverArtToUri(
        artworkUri: String?,
        contentUri: String?,
        targetUri: Uri
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val ctx = getApplication<Application>()
            val pair = loadOriginalArtworkBytes(ctx, artworkUri, contentUri)
                ?: error("No cover art available to save.")
            ctx.contentResolver.openOutputStream(targetUri)?.use { out ->
                out.write(pair.first)
                out.flush()
            } ?: error("Unable to write selected file.")
        }
    }

    fun shareCoverArt(artworkUri: String?, contentUri: String?, title: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val pair = loadOriginalArtworkBytes(ctx, artworkUri, contentUri)
            if (pair == null) {
                withContext(Dispatchers.Main.immediate) {
                    showMessage("No cover art available to share.")
                }
                return@launch
            }
            val (bytes, mime) = pair
            val ext = if (mime == "image/png") "png" else "jpg"
            val dir = File(ctx.cacheDir, "shared_artwork").apply { mkdirs() }
            val outFile = File(dir, "cover_share.$ext")
            val uri = runCatching {
                outFile.writeBytes(bytes)
                FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", outFile)
            }.getOrNull()
            if (uri == null) {
                withContext(Dispatchers.Main.immediate) {
                    showMessage("Unable to prepare cover art for sharing.")
                }
                return@launch
            }
            val label = "$title cover art"
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, label)
                putExtra(Intent.EXTRA_TITLE, label)
                clipData = ClipData.newUri(ctx.contentResolver, label, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Share Cover Art").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            withContext(Dispatchers.Main.immediate) {
                runCatching { ctx.startActivity(chooser) }
                    .onFailure { showMessage("No app available to share cover art.") }
            }
        }
    }

    suspend fun prepareCoverBytes(imageUri: Uri): Pair<ByteArray, String>? =
        prepareArtworkBytesForEmbed(getApplication(), imageUri)

    suspend fun changeTrackCoverArtWithBytes(
        track: TrackEntity,
        bytes: ByteArray,
        mime: String
    ): TagWriteOutcome = withContext(Dispatchers.IO) {
        val currentTags = container.tagEditorEngine.readTagsFromTrack(track)?.tags
            ?: com.example.core.model.EditableTrackTags(
                title = track.title,
                artist = track.artist,
                album = track.album,
                albumArtist = track.albumArtist,
                genre = track.genre,
                year = track.year.takeIf { it > 0 }?.toString().orEmpty()
            )
        val outcome = container.tagEditorEngine.writeSingleTrackTags(
            track = track,
            newTags = currentTags,
            newArtworkBytes = bytes,
            newArtworkMime = mime
        )
        if (outcome is TagWriteOutcome.Success) {
            invalidateTrackArtworkCache(getApplication(), track.contentUri, track.artworkUri)
            container.playerConnection.refreshCurrentTrackFromDb(syncMediaMetadata = true)
        }
        outcome
    }

    suspend fun changeAlbumCoverArtWithBytes(
        tracks: List<TrackEntity>,
        bytes: ByteArray,
        mime: String
    ): TagWriteOutcome = withContext(Dispatchers.IO) {
        if (tracks.isEmpty()) return@withContext TagWriteOutcome.Failure(-1L, "Album has no tracks.")
        var updatedCount = 0
        for (track in tracks) {
            when (val res = changeTrackCoverArtWithBytes(track, bytes, mime)) {
                is TagWriteOutcome.Success -> updatedCount++
                is TagWriteOutcome.NeedsUserPermission,
                is TagWriteOutcome.NeedsRuntimeStoragePermission,
                is TagWriteOutcome.NeedsFolderWriteAccess -> return@withContext res
                is TagWriteOutcome.Failure -> {
                    if (updatedCount == 0 && tracks.size == 1) return@withContext res
                }
            }
        }
        if (updatedCount > 0) {
            TagWriteOutcome.Success(tracks.first().id, "Updated cover art on $updatedCount track(s).")
        } else {
            TagWriteOutcome.Failure(tracks.first().id, "Unable to embed cover art on album tracks.")
        }
    }

    // --- System-Wide Floating Lyrics Overlay ---

    fun syncLyricsOverlayService(forceEnabled: Boolean? = null) {
        val ctx = getApplication<Application>()
        val enabled = forceEnabled ?: settings.value.lyricsOverlayEnabled
        val intent = Intent(ctx, LyricsOverlayService::class.java)
        if (enabled && Settings.canDrawOverlays(ctx)) {
            runCatching { ctx.startService(intent) }
        } else {
            runCatching { ctx.stopService(intent) }
        }
    }

    fun setLyricsOverlayEnabled(enabled: Boolean): Boolean {
        val ctx = getApplication<Application>()
        if (enabled && !Settings.canDrawOverlays(ctx)) {
            updateSettings { it.copy(lyricsOverlayEnabled = false) }
            showMessage("Grant 'Display over other apps' permission to enable system lyrics overlay.")
            return false
        }
        updateSettings { it.copy(lyricsOverlayEnabled = enabled, lyricsOverlayLocked = if (!enabled) false else it.lyricsOverlayLocked) }
        syncLyricsOverlayService(enabled)
        return true
    }

    fun resetLyricsOverlayPosition() {
        updateSettings { it.copy(lyricsOverlayX = 36, lyricsOverlayY = 220, lyricsOverlayLocked = false) }
        showMessage("Floating lyrics position reset.")
    }

    // --- Library Tools: Deduplicator, Auto Tag Fixer & Fetcher, Auto Lyric Fetcher ---

    private val _deduplicatorState = MutableStateFlow(DeduplicatorState())
    val deduplicatorState: StateFlow<DeduplicatorState> = _deduplicatorState.asStateFlow()

    private val _autoTagFixerState = MutableStateFlow(AutoTagFixerState())
    val autoTagFixerState: StateFlow<AutoTagFixerState> = _autoTagFixerState.asStateFlow()

    private val _batchLyricFetchState = MutableStateFlow(BatchLyricFetchState())
    val batchLyricFetchState: StateFlow<BatchLyricFetchState> = _batchLyricFetchState.asStateFlow()

    private var tagFetchJob: Job? = null
    private var lyricFetchJob: Job? = null

    fun scanDuplicates(strictExactOnly: Boolean = false) {
        viewModelScope.launch(Dispatchers.Default) {
            _deduplicatorState.value = DeduplicatorState(
                isScanning = true,
                statusText = "Analyzing audio signatures and metadata..."
            )
            val tracks = db.trackDao().getAllAvailableTracks()
            val groups = detectDuplicateTrackGroups(tracks, strictExactOnly = strictExactOnly)

            val savings = groups.sumOf { grp ->
                grp.tracks.filter { it.id != grp.recommendedKeepId }.sumOf { it.fileSizeBytes }
            }

            _deduplicatorState.value = DeduplicatorState(
                isScanning = false,
                hasScanned = true,
                groups = groups,
                potentialSavingsBytes = savings,
                statusText = if (groups.isEmpty()) "No duplicate tracks found." else "Found ${groups.size} duplicate group(s)."
            )
        }
    }

    fun deleteDuplicateTracks(
        tracks: List<TrackEntity>,
        onNeedsPermission: (IntentSender, List<TrackEntity>) -> Unit
    ) {
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            val deletedIds = HashSet<Long>()
            val needsPermissionTracks = mutableListOf<TrackEntity>()
            for (t in tracks) {
                val res = container.libraryScanner.deleteTrackFile(t)
                if (res.isSuccess) {
                    deletedIds.add(t.id)
                } else {
                    needsPermissionTracks.add(t)
                }
            }
            if (deletedIds.isNotEmpty()) {
                container.playerConnection.removeTracksByIds(deletedIds)
            }
            if (needsPermissionTracks.isNotEmpty() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val uris = needsPermissionTracks.mapNotNull { runCatching { Uri.parse(it.contentUri) }.getOrNull() }
                if (uris.isNotEmpty()) {
                    val pi = runCatching {
                        MediaStore.createDeleteRequest(getApplication<Application>().contentResolver, uris)
                    }.getOrNull()
                    if (pi != null) {
                        onNeedsPermission(pi.intentSender, needsPermissionTracks)
                        if (deletedIds.isNotEmpty()) scanDuplicates()
                        return@launch
                    }
                }
            }
            showMessage("Removed ${deletedIds.size}/${tracks.size} duplicate file(s).")
            scanDuplicates()
        }
    }

    fun finalizeDeletedTracks(tracks: List<TrackEntity>) {
        if (tracks.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            container.playerConnection.removeTracksByIds(tracks.mapTo(HashSet(tracks.size)) { it.id })
            tracks.forEach { db.trackDao().deleteTrackById(it.id) }
            showMessage("Deleted ${tracks.size} duplicate file(s).")
            scanDuplicates()
        }
    }

    private fun cleanOfflineTagField(raw: String): String {
        var s = raw.replace('_', ' ')
        s = TAG_FIX_NOISE_REGEX.replace(s, " ")
        s = TAG_FIX_MULTI_SPACE_REGEX.replace(s, " ").trim().trim('-', ' ')
        if (s.isNotBlank() && (s == s.uppercase() || s == s.lowercase()) && s.length > 3) {
            s = TextNormalizer.toTitleCase(s)
        }
        return s
    }

    private fun buildOfflineTagFixProposal(track: TrackEntity): TagFixProposal? {
        val baseFile = track.fileName.substringBeforeLast('.')
        var newTitle = track.title
        var newArtist = track.artist
        var newAlbum = track.album
        var newTrackNum = if (track.trackNumber > 0) track.trackNumber.toString() else ""
        val changes = mutableListOf<String>()

        val fileNoTrack = TAG_FIX_TRACK_PREFIX_REGEX.matchEntire(baseFile.trim())
        val parsedTrackPrefix = fileNoTrack?.groupValues?.getOrNull(1)?.toIntOrNull()
        val remainderName = fileNoTrack?.groupValues?.getOrNull(2)?.trim() ?: baseFile.trim()

        if (newTrackNum.isBlank() && parsedTrackPrefix != null && parsedTrackPrefix in 1..99) {
            newTrackNum = parsedTrackPrefix.toString()
            changes.add("Track # -> $newTrackNum")
        }

        // Parse Artist - Title from filename if tags look missing/raw
        val needsArtist = track.artist.isBlank() || track.artist.equals("Unknown Artist", true)
        val titleLooksRaw = track.title.equals(baseFile, true) || track.title.contains("_") || TAG_FIX_NOISE_REGEX.containsMatchIn(track.title)
        if ((needsArtist || titleLooksRaw) && remainderName.contains(" - ")) {
            val parts = remainderName.split(" - ", limit = 2)
            val candArtist = cleanOfflineTagField(parts[0])
            val candTitle = cleanOfflineTagField(parts[1])
            if (needsArtist && candArtist.isNotBlank()) {
                newArtist = candArtist
                changes.add("Artist -> $candArtist")
            }
            if (candTitle.isNotBlank() && candTitle != track.title) {
                newTitle = candTitle
                changes.add("Title -> $candTitle")
            }
        } else {
            val cleanedTitle = cleanOfflineTagField(track.title)
            if (cleanedTitle.isNotBlank() && cleanedTitle != track.title) {
                newTitle = cleanedTitle
                changes.add("Cleaned title")
            }
            if (!needsArtist) {
                val cleanedArtist = cleanOfflineTagField(track.artist)
                if (cleanedArtist.isNotBlank() && cleanedArtist != track.artist) {
                    newArtist = cleanedArtist
                    changes.add("Cleaned artist")
                }
            }
        }

        val needsAlbum = track.album.isBlank() || track.album.equals("Unknown Album", true)
        if (needsAlbum && track.folderName.isNotBlank() && track.folderName.lowercase() !in GENERIC_FOLDER_NAMES) {
            val inferredAlbum = cleanOfflineTagField(track.folderName)
            if (inferredAlbum.isNotBlank()) {
                newAlbum = inferredAlbum
                changes.add("Album -> $inferredAlbum")
            }
        } else if (!needsAlbum) {
            val cleanedAlbum = cleanOfflineTagField(track.album)
            if (cleanedAlbum.isNotBlank() && cleanedAlbum != track.album) {
                newAlbum = cleanedAlbum
                changes.add("Cleaned album")
            }
        }

        if (changes.isEmpty()) return null
        return TagFixProposal(
            track = track,
            proposedTags = EditableTrackTags(
                title = newTitle,
                artist = newArtist,
                album = newAlbum,
                albumArtist = track.albumArtist,
                trackNumber = newTrackNum,
                totalTracks = track.totalTracks.takeIf { it > 0 }?.toString().orEmpty(),
                discNumber = track.discNumber.takeIf { it > 0 }?.toString().orEmpty(),
                totalDiscs = track.totalDiscs.takeIf { it > 0 }?.toString().orEmpty(),
                year = track.year.takeIf { it > 0 }?.toString().orEmpty(),
                releaseDate = track.releaseDate,
                genre = track.genre,
                composer = track.composer,
                conductor = track.conductor,
                comment = track.comment,
                isCompilation = track.isCompilation,
                rating = track.rating
            ),
            changesSummary = changes,
            confidence = 1.0f,
            sourceLabel = "Offline Filename & Cleanup",
            selected = true
        )
    }

    fun scanOfflineTagFixes(selectedTrackIds: Set<Long> = emptySet()) {
        tagFetchJob?.cancel()
        tagFetchJob = viewModelScope.launch(Dispatchers.Default) {
            _autoTagFixerState.value = AutoTagFixerState(
                isRunning = true,
                statusText = "Inspecting tags and filenames..."
            )
            val all = db.trackDao().getAllAvailableTracks()
            val targets = if (selectedTrackIds.isNotEmpty()) {
                all.filter { it.id in selectedTrackIds }
            } else {
                all
            }
            val proposals = mutableListOf<TagFixProposal>()

            targets.forEachIndexed { idx, track ->
                buildOfflineTagFixProposal(track)?.let { proposals.add(it) }

                if (idx % 25 == 0) {
                    _autoTagFixerState.value = _autoTagFixerState.value.copy(
                        processed = idx + 1,
                        total = targets.size
                    )
                }
            }

            _autoTagFixerState.value = AutoTagFixerState(
                isRunning = false,
                processed = targets.size,
                total = targets.size,
                statusText = when {
                    targets.isEmpty() -> "No matching tracks available to inspect."
                    proposals.isEmpty() -> "All scanned track tags look clean."
                    else -> "Found ${proposals.size} tag improvement(s) ready to review & apply."
                },
                proposals = proposals
            )
        }
    }

    fun runOnlineAutoTagFetcher(
        onlyMissingMetadata: Boolean = true,
        overwriteExisting: Boolean = false,
        selectedTrackIds: Set<Long> = emptySet(),
        maxTracks: Int = 40,
        onSingleTrackTarget: ((TrackEntity) -> Unit)? = null
    ) {
        val currentSettings = settings.value
        if (!currentSettings.networkLookupsEnabled) {
            showMessage("Enable Online Metadata Lookups in Settings -> Privacy first.")
            return
        }
        tagFetchJob?.cancel()
        tagFetchJob = viewModelScope.launch(Dispatchers.IO) {
            val all = db.trackDao().getAllAvailableTracks()
            val candidatesTracks = if (selectedTrackIds.isNotEmpty()) {
                all.filter { it.id in selectedTrackIds }
            } else {
                all.filter { t ->
                    if (onlyMissingMetadata) {
                        t.artist.equals("Unknown Artist", true) ||
                            t.album.equals("Unknown Album", true) ||
                            t.genre.isBlank() ||
                            t.year == 0 ||
                            (!t.hasEmbeddedArtwork && t.artworkUri == null)
                    } else true
                }.let { matched ->
                    if (maxTracks in 1 until Int.MAX_VALUE) matched.take(maxTracks) else matched
                }
            }

            if (candidatesTracks.isEmpty()) {
                _autoTagFixerState.value = AutoTagFixerState(
                    isRunning = false,
                    statusText = "No tracks matching filter need online tag fetching."
                )
                return@launch
            }

            if (candidatesTracks.size == 1 && onSingleTrackTarget != null) {
                val single = candidatesTracks.single()
                withContext(Dispatchers.Main.immediate) {
                    onSingleTrackTarget(single)
                }
                return@launch
            }

            val proposals = mutableListOf<TagFixProposal>()
            val threshold = currentSettings.autoMatchConfidenceThreshold

            candidatesTracks.forEachIndexed { idx, track ->
                if (!isActive) return@launch
                _autoTagFixerState.value = AutoTagFixerState(
                    isRunning = true,
                    processed = idx,
                    total = candidatesTracks.size,
                    statusText = "Matching ${track.title}...",
                    proposals = proposals.toList()
                )
                when (val res = container.metadataRepository.searchMetadata(track, currentSettings)) {
                    is MetadataLookupResult.Success -> {
                        val best = res.candidates.firstOrNull { it.confidenceScore >= threshold }
                        if (best != null) {
                            val changes = mutableListOf<String>()
                            val title = if ((overwriteExisting || track.title.isBlank()) && best.title.isNotBlank() && best.title != track.title) {
                                changes.add("Title: ${best.title}"); best.title
                            } else track.title
                            val artist = if ((overwriteExisting || track.artist.equals("Unknown Artist", true) || track.artist.isBlank()) && best.artist.isNotBlank() && best.artist != track.artist) {
                                changes.add("Artist: ${best.artist}"); best.artist
                            } else track.artist
                            val album = if ((overwriteExisting || track.album.equals("Unknown Album", true) || track.album.isBlank()) && !best.album.isNullOrBlank() && best.album != track.album) {
                                changes.add("Album: ${best.album}"); best.album
                            } else track.album
                            val genre = if ((overwriteExisting || track.genre.isBlank()) && !best.genre.isNullOrBlank()) {
                                changes.add("Genre: ${best.genre}"); best.genre
                            } else track.genre
                            val yearStr = if ((overwriteExisting || track.year == 0) && (best.year ?: 0) > 0) {
                                changes.add("Year: ${best.year}"); best.year.toString()
                            } else track.year.takeIf { it > 0 }?.toString().orEmpty()
                            val trkNum = if ((overwriteExisting || track.trackNumber == 0) && (best.trackNumber ?: 0) > 0) {
                                changes.add("Track #${best.trackNumber}"); best.trackNumber.toString()
                            } else track.trackNumber.takeIf { it > 0 }?.toString().orEmpty()
                            val needsArt = (overwriteExisting || !track.hasEmbeddedArtwork) && !best.artworkUrl.isNullOrBlank()
                            if (needsArt) changes.add("Cover Art")

                            if (changes.isNotEmpty()) {
                                proposals.add(
                                    TagFixProposal(
                                        track = track,
                                        proposedTags = EditableTrackTags(
                                            title = title,
                                            artist = artist,
                                            album = album,
                                            albumArtist = best.albumArtist ?: track.albumArtist,
                                            trackNumber = trkNum,
                                            totalTracks = (best.totalTracks ?: track.totalTracks).takeIf { it > 0 }?.toString().orEmpty(),
                                            discNumber = (best.discNumber ?: track.discNumber).takeIf { it > 0 }?.toString().orEmpty(),
                                            year = yearStr,
                                            releaseDate = best.releaseDate ?: track.releaseDate,
                                            genre = genre,
                                            isrc = best.isrc ?: track.isrc,
                                            recordLabel = best.recordLabel ?: track.recordLabel,
                                            rating = track.rating
                                        ),
                                        changesSummary = changes,
                                        artworkUrl = best.artworkUrl,
                                        confidence = best.confidenceScore,
                                        sourceLabel = best.provider.displayName,
                                        selected = true
                                    )
                                )
                            }
                        }
                    }
                    is MetadataLookupResult.OfflineOrDisabled -> {
                        _autoTagFixerState.value = _autoTagFixerState.value.copy(
                            isRunning = false,
                            statusText = res.message,
                            proposals = proposals.toList()
                        )
                        return@launch
                    }
                }
                delay(180L)
            }

            _autoTagFixerState.value = AutoTagFixerState(
                isRunning = false,
                processed = candidatesTracks.size,
                total = candidatesTracks.size,
                statusText = if (proposals.isEmpty()) {
                    "No confident online tag matches found above ${(threshold * 100).toInt()}%."
                } else {
                    "Matched ${proposals.size} track(s) from online databases."
                },
                proposals = proposals
            )
        }
    }

    fun cancelAutoTagFixer() {
        tagFetchJob?.cancel()
        _autoTagFixerState.value = _autoTagFixerState.value.copy(
            isRunning = false,
            statusText = "Cancelled."
        )
    }

    fun toggleTagFixProposalSelection(trackId: Long) {
        _autoTagFixerState.value = _autoTagFixerState.value.copy(
            proposals = _autoTagFixerState.value.proposals.map {
                if (it.track.id == trackId) it.copy(selected = !it.selected) else it
            }
        )
    }

    fun setAllTagFixProposalsSelected(selected: Boolean) {
        _autoTagFixerState.value = _autoTagFixerState.value.copy(
            proposals = _autoTagFixerState.value.proposals.map { it.copy(selected = selected) }
        )
    }

    fun markSingleTagFixApplied(trackId: Long, statusMessage: String) {
        val remaining = _autoTagFixerState.value.proposals.filterNot { it.track.id == trackId }
        _autoTagFixerState.value = _autoTagFixerState.value.copy(
            isRunning = false,
            proposals = remaining,
            statusText = statusMessage
        )
    }

    fun applySelectedTagFixes(
        embedCoverArt: Boolean = true,
        onNeedsRuntimePermission: (String) -> Unit = {
            showMessage("Storage write permission needed to write tags.")
        },
        onNeedsFolderAccess: (String, String) -> Unit = { _, reason ->
            showMessage(reason)
        },
        onNeedsPermission: (PendingIntent) -> Unit
    ) {
        val selected = _autoTagFixerState.value.proposals.filter { it.selected }
        if (selected.isEmpty()) return
        tagFetchJob?.cancel()
        tagFetchJob = viewModelScope.launch(Dispatchers.IO) {
            val remaining = _autoTagFixerState.value.proposals.toMutableList()
            var applied = 0
            selected.forEachIndexed { idx, proposal ->
                if (!isActive) return@launch
                _autoTagFixerState.value = _autoTagFixerState.value.copy(
                    isRunning = true,
                    processed = idx,
                    total = selected.size,
                    statusText = "Writing tags to ${proposal.track.title}..."
                )
                val preparedArt = if (embedCoverArt && !proposal.artworkUrl.isNullOrBlank()) {
                    container.metadataRepository.downloadFullResArtworkBytes(proposal.artworkUrl)
                        ?.let { com.example.ui.components.prepareArtworkBytesForEmbed(it) }
                } else null

                val currentFull = container.tagEditorEngine.readTagsFromTrack(proposal.track)?.tags
                val merged = (currentFull ?: EditableTrackTags()).copy(
                    title = proposal.proposedTags.title.ifBlank { currentFull?.title ?: proposal.track.title },
                    artist = proposal.proposedTags.artist.ifBlank { currentFull?.artist ?: proposal.track.artist },
                    album = proposal.proposedTags.album.ifBlank { currentFull?.album ?: proposal.track.album },
                    albumArtist = proposal.proposedTags.albumArtist.ifBlank { currentFull?.albumArtist.orEmpty() },
                    trackNumber = proposal.proposedTags.trackNumber.ifBlank { currentFull?.trackNumber.orEmpty() },
                    totalTracks = proposal.proposedTags.totalTracks.ifBlank { currentFull?.totalTracks.orEmpty() },
                    discNumber = proposal.proposedTags.discNumber.ifBlank { currentFull?.discNumber.orEmpty() },
                    year = proposal.proposedTags.year.ifBlank { currentFull?.year.orEmpty() },
                    releaseDate = proposal.proposedTags.releaseDate.ifBlank { currentFull?.releaseDate.orEmpty() },
                    genre = proposal.proposedTags.genre.ifBlank { currentFull?.genre.orEmpty() },
                    isrc = proposal.proposedTags.isrc.ifBlank { currentFull?.isrc.orEmpty() },
                    recordLabel = proposal.proposedTags.recordLabel.ifBlank { currentFull?.recordLabel.orEmpty() }
                )

                when (val outcome = container.tagEditorEngine.writeSingleTrackTags(
                    track = proposal.track,
                    newTags = merged,
                    newArtworkBytes = preparedArt?.first,
                    newArtworkMime = preparedArt?.second ?: "image/jpeg"
                )) {
                    is TagWriteOutcome.Success -> {
                        applied++
                        remaining.removeAll { it.track.id == proposal.track.id }
                    }
                    is TagWriteOutcome.NeedsRuntimeStoragePermission -> {
                        _autoTagFixerState.value = _autoTagFixerState.value.copy(
                            isRunning = false,
                            proposals = remaining,
                            statusText = "Storage write permission required to modify ${proposal.track.title}."
                        )
                        withContext(Dispatchers.Main.immediate) {
                            onNeedsRuntimePermission(outcome.permission)
                        }
                        return@launch
                    }
                    is TagWriteOutcome.NeedsFolderWriteAccess -> {
                        _autoTagFixerState.value = _autoTagFixerState.value.copy(
                            isRunning = false,
                            proposals = remaining,
                            statusText = outcome.reason
                        )
                        withContext(Dispatchers.Main.immediate) {
                            onNeedsFolderAccess(outcome.folderHint, outcome.reason)
                        }
                        return@launch
                    }
                    is TagWriteOutcome.NeedsUserPermission -> {
                        _autoTagFixerState.value = _autoTagFixerState.value.copy(
                            isRunning = false,
                            proposals = remaining,
                            statusText = "Storage permission required to write ${proposal.track.title}."
                        )
                        withContext(Dispatchers.Main.immediate) {
                            onNeedsPermission(outcome.pendingIntent)
                        }
                        return@launch
                    }
                    is TagWriteOutcome.Failure -> Unit
                }
            }
            container.playerConnection.refreshCurrentTrackFromDb(syncMediaMetadata = true)
            _autoTagFixerState.value = _autoTagFixerState.value.copy(
                isRunning = false,
                processed = selected.size,
                total = selected.size,
                proposals = remaining,
                statusText = "Applied metadata fixes to $applied track(s)."
            )
            showMessage("Applied $applied tag fix(es).")
        }
    }

    fun startBatchLyricFetch(
        onlyMissingLyrics: Boolean = true,
        preferSynced: Boolean = true,
        selectedTrackIds: Set<Long> = emptySet(),
        maxTracks: Int = 50,
        onSingleTrackTarget: ((TrackEntity) -> Unit)? = null
    ) {
        val currentSettings = settings.value
        if (!currentSettings.networkLookupsEnabled) {
            showMessage("Enable Online Lookups in Settings -> Privacy first.")
            return
        }
        lyricFetchJob?.cancel()
        lyricFetchJob = viewModelScope.launch(Dispatchers.IO) {
            val all = db.trackDao().getAllAvailableTracks()
            val targets = if (selectedTrackIds.isNotEmpty()) {
                all.filter { it.id in selectedTrackIds }
            } else {
                all.filter { t ->
                    if (onlyMissingLyrics) !t.hasLyrics else true
                }.let { matched ->
                    if (maxTracks in 1 until Int.MAX_VALUE) matched.take(maxTracks) else matched
                }
            }

            if (targets.isEmpty()) {
                _batchLyricFetchState.value = BatchLyricFetchState(
                    isRunning = false,
                    summaryText = if (selectedTrackIds.isNotEmpty()) {
                        "No selected tracks available to fetch lyrics for."
                    } else {
                        "All tracks already have lyrics."
                    }
                )
                return@launch
            }

            if (targets.size == 1 && onSingleTrackTarget != null) {
                val single = targets.single()
                withContext(Dispatchers.Main.immediate) {
                    onSingleTrackTarget(single)
                }
                return@launch
            }

            var syncedCount = 0
            var plainCount = 0
            var skippedCount = 0
            var failedCount = 0
            val activePlayingId = playbackState.value.currentTrack?.id

            targets.forEachIndexed { idx, track ->
                if (!isActive) return@launch
                _batchLyricFetchState.value = BatchLyricFetchState(
                    isRunning = true,
                    processed = idx,
                    total = targets.size,
                    syncedFound = syncedCount,
                    plainFound = plainCount,
                    skipped = skippedCount,
                    failed = failedCount,
                    currentTrackTitle = "${track.artist} — ${track.title}"
                )
                val existingLyr = db.lyricsDao().getLyricsForTrack(track.id)
                if (selectedTrackIds.isEmpty() && onlyMissingLyrics && existingLyr?.isSynced == true) {
                    skippedCount++
                    return@forEachIndexed
                }

                when (val res = container.lyricsRepository.searchProviders(track, currentSettings)) {
                    is LyricsLookupResult.Success -> {
                        val candidate = if (preferSynced) {
                            res.candidates.firstOrNull { !it.syncedLyrics.isNullOrBlank() && it.confidenceScore >= 0.55f }
                                ?: res.candidates.firstOrNull { !it.plainLyrics.isNullOrBlank() && it.confidenceScore >= 0.65f }
                        } else {
                            res.candidates.firstOrNull {
                                (!it.syncedLyrics.isNullOrBlank() || !it.plainLyrics.isNullOrBlank()) && it.confidenceScore >= 0.55f
                            }
                        }

                        if (candidate != null) {
                            val syncedLrc = candidate.syncedLyrics.orEmpty()
                            val plain = candidate.plainLyrics.orEmpty()
                            val saved = container.lyricsRepository.saveLyrics(
                                track = track,
                                plainLyrics = plain,
                                syncedLrc = syncedLrc,
                                source = candidate.provider.name,
                                storageMode = currentSettings.lyricsStorageMode,
                                userEdited = false,
                                writeEmbeddedCallback = { trk, content ->
                                    val existing = container.tagEditorEngine.readTagsFromTrack(trk)?.tags
                                        ?: EditableTrackTags(title = trk.title, artist = trk.artist, album = trk.album)
                                    container.tagEditorEngine.writeSingleTrackTags(trk, existing.copy(lyrics = content)) is TagWriteOutcome.Success
                                }
                            )
                            if (saved) {
                                if (syncedLrc.isNotBlank()) syncedCount++ else plainCount++
                                if (activePlayingId == track.id) {
                                    container.lyricsSyncEngine.loadForTrack(track)
                                }
                            } else {
                                failedCount++
                            }
                        } else {
                            skippedCount++
                        }
                    }
                    is LyricsLookupResult.OfflineOrDisabled -> {
                        _batchLyricFetchState.value = _batchLyricFetchState.value.copy(
                            isRunning = false,
                            summaryText = res.message
                        )
                        return@launch
                    }
                    is LyricsLookupResult.Error -> failedCount++
                }
                delay(220L)
            }

            val totalSaved = syncedCount + plainCount
            _batchLyricFetchState.value = BatchLyricFetchState(
                isRunning = false,
                processed = targets.size,
                total = targets.size,
                syncedFound = syncedCount,
                plainFound = plainCount,
                skipped = skippedCount,
                failed = failedCount,
                summaryText = "Fetched $totalSaved lyrics ($syncedCount synced, $plainCount plain)."
            )
            showMessage("Fetched $totalSaved lyrics for library.")
        }
    }

    fun cancelBatchLyricFetch() {
        lyricFetchJob?.cancel()
        _batchLyricFetchState.value = _batchLyricFetchState.value.copy(
            isRunning = false,
            summaryText = "Stopped by user."
        )
    }

    fun markSingleLyricApplied(trackTitle: String, isSynced: Boolean) {
        _batchLyricFetchState.value = BatchLyricFetchState(
            isRunning = false,
            processed = 1,
            total = 1,
            syncedFound = if (isSynced) 1 else 0,
            plainFound = if (isSynced) 0 else 1,
            skipped = 0,
            failed = 0,
            summaryText = "Saved ${if (isSynced) "synced" else "plain"} lyrics for \"$trackTitle\"."
        )
    }

    fun applyPerTrackSpeed(trackId: Long, speed: Float?) {
        container.playerConnection.applyPerTrackSpeed(trackId, speed)
        showMessage(
            if (speed == null) "Reset track speed to global setting."
            else "Set track speed to ${String.format("%.2fx", speed)}"
        )
    }

    fun trimTrackSnippet(
        track: TrackEntity,
        destUri: Uri,
        startMs: Long,
        endMs: Long,
        onComplete: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val result = AudioSnippetTrimmer.trimToUri(
                context = getApplication(),
                sourceUri = Uri.parse(track.contentUri),
                destUri = destUri,
                startMs = startMs,
                endMs = endMs
            )
            result.onSuccess { bytes ->
                val kb = (bytes / 1024L).coerceAtLeast(1L)
                val msg = "Exported ${TextNormalizer.formatDuration(endMs - startMs)} clip (${kb} KB)."
                showMessage(msg)
                onComplete(true, msg)
            }.onFailure { err ->
                val msg = "Trim failed: ${err.localizedMessage ?: "Unsupported format for lossless muxing"}"
                showMessage(msg)
                onComplete(false, msg)
            }
        }
    }

    private val _mergeState = MutableStateFlow(MergeJobState())
    val mergeState = _mergeState.asStateFlow()
    private var mergeJob: Job? = null

    fun startManagedMerge(
        tracks: List<TrackEntity>,
        destUri: Uri,
        outputLabel: String = "Merged Audio"
    ) {
        if (tracks.size < 2) {
            showMessage("Select at least 2 tracks to merge.")
            return
        }
        mergeJob?.cancel()
        _mergeState.value = MergeJobState(
            isMerging = true,
            isInBackground = false,
            doneCount = 0,
            totalCount = tracks.size,
            outputLabel = outputLabel,
            statusText = "Preparing ${tracks.size} track(s)...",
            isFinished = false,
            isSuccess = false
        )
        mergeJob = viewModelScope.launch {
            try {
                val result = AudioSnippetTrimmer.mergeTracksToUri(
                    context = getApplication(),
                    sourceUris = tracks.map { Uri.parse(it.contentUri) },
                    destUri = destUri,
                    onProgress = { done, total ->
                        _mergeState.value = _mergeState.value.copy(
                            doneCount = done,
                            totalCount = total,
                            statusText = "Encoding track $done of $total..."
                        )
                    }
                )
                result.onSuccess { bytes ->
                    val mb = bytes / (1024.0 * 1024.0)
                    val sizeStr = if (mb >= 1.0) String.format("%.1f MB", mb) else "${(bytes / 1024L).coerceAtLeast(1L)} KB"
                    val msg = "Merged ${tracks.size} tracks into $outputLabel ($sizeStr)."
                    _mergeState.value = _mergeState.value.copy(
                        isMerging = false,
                        doneCount = tracks.size,
                        totalCount = tracks.size,
                        statusText = msg,
                        isFinished = true,
                        isSuccess = true
                    )
                    showMessage(msg)
                }.onFailure { err ->
                    if (err is kotlinx.coroutines.CancellationException) throw err
                    val msg = "Merge failed: ${err.localizedMessage ?: "Unsupported audio format"}"
                    _mergeState.value = _mergeState.value.copy(
                        isMerging = false,
                        statusText = msg,
                        isFinished = true,
                        isSuccess = false
                    )
                    showMessage(msg)
                }
            } catch (_: kotlinx.coroutines.CancellationException) {
                AudioSnippetTrimmer.cleanupPartialDestUri(getApplication(), destUri)
                _mergeState.value = MergeJobState(
                    isMerging = false,
                    isInBackground = false,
                    statusText = "Merge cancelled.",
                    isFinished = false,
                    isSuccess = false
                )
                showMessage("Audio merge cancelled.")
            }
        }
    }

    fun sendMergeToBackground() {
        if (_mergeState.value.isMerging) {
            _mergeState.value = _mergeState.value.copy(isInBackground = true)
            showMessage("Merging continues in background.")
        }
    }

    fun openMergeProgressDialog() {
        _mergeState.value = _mergeState.value.copy(isInBackground = false)
    }

    fun cancelManagedMerge() {
        mergeJob?.cancel()
        mergeJob = null
    }

    fun dismissMergeState() {
        if (!_mergeState.value.isMerging) {
            _mergeState.value = MergeJobState()
        }
    }

    fun mergeTracksToUri(
        tracks: List<TrackEntity>,
        destUri: Uri,
        onProgress: (completed: Int, total: Int) -> Unit = { _, _ -> },
        onComplete: (Boolean, String) -> Unit
    ) {
        if (tracks.size < 2) {
            onComplete(false, "Select at least 2 tracks to merge.")
            return
        }
        viewModelScope.launch {
            val result = AudioSnippetTrimmer.mergeTracksToUri(
                context = getApplication(),
                sourceUris = tracks.map { Uri.parse(it.contentUri) },
                destUri = destUri,
                onProgress = { done, total ->
                    viewModelScope.launch { onProgress(done, total) }
                }
            )
            result.onSuccess { bytes ->
                val mb = bytes / (1024.0 * 1024.0)
                val sizeStr = if (mb >= 1.0) String.format("%.1f MB", mb) else "${(bytes / 1024L).coerceAtLeast(1L)} KB"
                val msg = "Merged ${tracks.size} tracks into 1 file ($sizeStr)."
                showMessage(msg)
                onComplete(true, msg)
            }.onFailure { err ->
                val msg = "Merge failed: ${err.localizedMessage ?: "Unsupported audio format"}"
                showMessage(msg)
                onComplete(false, msg)
            }
        }
    }

    suspend fun resolveExternalTracks(uris: List<Uri>): List<TrackEntity> = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext emptyList()
        val trackDao = container.database.trackDao()
        val playerConn = container.playerConnection
        uris.mapIndexed { idx, uri ->
            trackDao.getTrackByUri(uri.toString())
                ?: playerConn.extractExternalTrackMetadata(uri, "External Audio ${idx + 1}")
                    .copy(id = -(idx + 1L))
        }
    }

    fun repairSuspiciousDurations() {
        viewModelScope.launch {
            showMessage("Checking tracks for inaccurate durations...")
            val fixed = container.libraryScanner.repairSuspiciousDurations()
            showMessage(
                if (fixed > 0) "Repaired duration on $fixed track(s)."
                else "All track durations look accurate."
            )
        }
    }

    fun updatePerTrackVolumeGain(trackId: Long, gain: Float) {
        val clamped = gain.coerceIn(0.2f, 1.5f)
        viewModelScope.launch(Dispatchers.IO) {
            db.trackDao().updatePerTrackVolumeGain(trackId, clamped)
            container.playerConnection.refreshCurrentTrackFromDb(syncMediaMetadata = true)
        }
    }

    fun updateLastVisitedPage(key: String, label: String) {
        if (key.isBlank() || label.isBlank()) return
        val cur = settings.value
        if (cur.lastVisitedPageKey == key && cur.lastVisitedPageLabel == label) return
        viewModelScope.launch {
            container.settingsRepository.updateLastVisitedPage(key, label)
        }
    }

    fun updateCollectionSort(
        screenKey: String,
        option: CollectionSortOption,
        direction: SortDirection? = null
    ) {
        updateSettings { cur ->
            val canonicalOpt = option.canonical()
            val resolvedDir = direction ?: if (option == CollectionSortOption.NAME_DESC) SortDirection.DESC else option.defaultDirection()
            val updatedModes = cur.collectionSortModes.toMutableMap()
            val updatedDirs = cur.collectionSortDirections.toMutableMap()
            updatedModes[screenKey] = canonicalOpt
            updatedDirs[screenKey] = resolvedDir
            cur.copy(collectionSortModes = updatedModes, collectionSortDirections = updatedDirs)
        }
    }

    fun updateCollectionSortDirection(screenKey: String, direction: SortDirection) {
        updateSettings { cur ->
            val updatedDirs = cur.collectionSortDirections.toMutableMap()
            updatedDirs[screenKey] = direction
            cur.copy(collectionSortDirections = updatedDirs)
        }
    }

    fun updateHomeLayoutMode(mode: HomeLayoutMode) {
        updateSettings { it.copy(homeLayoutMode = mode) }
    }

    private val _artistArtworkSearchState = MutableStateFlow(ArtistArtworkSearchState())
    val artistArtworkSearchState = _artistArtworkSearchState.asStateFlow()

    fun searchArtistArtworkOnline(artistName: String, customQuery: String? = null) {
        val query = customQuery?.takeIf { it.isNotBlank() } ?: artistName
        if (query.isBlank()) return
        viewModelScope.launch {
            _artistArtworkSearchState.value = ArtistArtworkSearchState(
                artistName = artistName,
                isSearching = true,
                statusText = "Searching online artwork for $query..."
            )
            when (val res = container.metadataRepository.searchArtistArtworkCandidates(query, settings.value)) {
                is MetadataLookupResult.Success -> {
                    _artistArtworkSearchState.value = ArtistArtworkSearchState(
                        artistName = artistName,
                        isSearching = false,
                        candidates = res.candidates,
                        statusText = if (res.candidates.isEmpty()) "No online artist artwork found." else "Found ${res.candidates.size} cover option(s)."
                    )
                }
                is MetadataLookupResult.OfflineOrDisabled -> {
                    _artistArtworkSearchState.value = ArtistArtworkSearchState(
                        artistName = artistName,
                        isSearching = false,
                        statusText = res.message
                    )
                }
            }
        }
    }

    fun saveArtistArtworkFromUrl(artistName: String, imageUrl: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val bytes = container.metadataRepository.downloadFullResArtworkBytes(imageUrl)
            if (bytes == null || bytes.isEmpty()) {
                showMessage("Could not download selected artwork.")
                return@launch
            }
            persistArtistArtworkBytes(artistName, bytes)
        }
    }

    fun saveArtistArtworkFromUri(artistName: String, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val pair = prepareCoverBytes(uri)
            if (pair == null) {
                showMessage("Could not read selected image.")
                return@launch
            }
            persistArtistArtworkBytes(artistName, pair.first)
        }
    }

    private suspend fun persistArtistArtworkBytes(artistName: String, bytes: ByteArray) {
        val ctx = getApplication<Application>()
        val normKey = TextNormalizer.normalizeForSearch(artistName).ifBlank { artistName.lowercase() }
        val dir = File(ctx.filesDir, "artist_art").apply { mkdirs() }
        val file = File(dir, "artist_${normKey.hashCode()}_${System.currentTimeMillis()}.jpg")
        file.writeBytes(bytes)
        val oldPath = settings.value.artistArtworkOverrides[normKey]
        if (!oldPath.isNullOrBlank()) {
            runCatching { File(oldPath).delete() }
            invalidateTrackArtworkCache(ctx, null, oldPath)
        }
        val uriStr = Uri.fromFile(file).toString()
        container.settingsRepository.updateSettings { cur ->
            val updated = cur.artistArtworkOverrides.toMutableMap()
            updated[normKey] = uriStr
            cur.copy(artistArtworkOverrides = updated)
        }
        invalidateTrackArtworkCache(ctx, null, uriStr)
        showMessage("Updated artwork for \"$artistName\".")
    }

    fun clearArtistArtworkOverride(artistName: String) {
        val normKey = TextNormalizer.normalizeForSearch(artistName).ifBlank { artistName.lowercase() }
        val existing = settings.value.artistArtworkOverrides[normKey]
        viewModelScope.launch(Dispatchers.IO) {
            if (!existing.isNullOrBlank()) {
                val fPath = runCatching { Uri.parse(existing).path }.getOrNull() ?: existing
                runCatching { File(fPath).delete() }
                invalidateTrackArtworkCache(getApplication(), null, existing)
            }
            container.settingsRepository.updateSettings { cur ->
                val updated = cur.artistArtworkOverrides.toMutableMap()
                updated.remove(normKey)
                cur.copy(artistArtworkOverrides = updated)
            }
            showMessage("Reset artist artwork for \"$artistName\" to default.")
        }
    }

    // --- Chrome-Bookmarks-Style Home Shortcuts ---

    fun isPageBookmarked(shortcuts: List<HomeShortcutItem>, kind: HomeShortcutKind, targetKey: String): Boolean {
        val id = HomeShortcutSorter.shortcutId(kind, targetKey)
        return shortcuts.any { it.id == id && !it.isRemoved }
    }

    fun toggleBookmarkPage(
        kind: HomeShortcutKind,
        title: String,
        targetKey: String,
        extraMeta: String = ""
    ) {
        val id = HomeShortcutSorter.shortcutId(kind, targetKey)
        val existing = settings.value.homeShortcuts.firstOrNull { it.id == id }
        val isActive = existing != null && !existing.isRemoved
        updateSettings { cur ->
            val mutable = cur.homeShortcuts.toMutableList()
            val idx = mutable.indexOfFirst { it.id == id }
            if (isActive) {
                if (idx >= 0) {
                    if (mutable[idx].isUserAdded) {
                        mutable.removeAt(idx)
                    } else {
                        mutable[idx] = mutable[idx].copy(isRemoved = true, isPinned = false)
                    }
                }
            } else {
                val now = System.currentTimeMillis()
                val added = HomeShortcutItem(
                    id = id,
                    kind = kind,
                    title = title,
                    targetKey = targetKey,
                    extraMeta = extraMeta,
                    isPinned = false,
                    useCount = existing?.useCount ?: 0,
                    lastUsedAt = now,
                    isRemoved = false,
                    isUserAdded = true
                )
                if (idx >= 0) mutable[idx] = added else mutable.add(added)
            }
            cur.copy(homeShortcuts = mutable)
        }
        showMessage(
            if (isActive) "Removed \"$title\" from Home shortcuts."
            else "Added \"$title\" to Home shortcuts."
        )
    }

    fun recordHomeShortcutUse(item: HomeShortcutItem) {
        val now = System.currentTimeMillis()
        updateSettings { cur ->
            val mutable = cur.homeShortcuts.toMutableList()
            val idx = mutable.indexOfFirst { it.id == item.id }
            if (idx >= 0) {
                val old = mutable[idx]
                mutable[idx] = old.copy(
                    title = item.title.ifBlank { old.title },
                    extraMeta = item.extraMeta.ifBlank { old.extraMeta },
                    useCount = old.useCount + 1,
                    lastUsedAt = now,
                    isRemoved = false
                )
            } else {
                mutable.add(
                    item.copy(
                        useCount = item.useCount + 1,
                        lastUsedAt = now,
                        isRemoved = false
                    )
                )
            }
            cur.copy(homeShortcuts = mutable)
        }
    }

    fun togglePinHomeShortcut(item: HomeShortcutItem) {
        val nextPinned = !item.isPinned
        updateSettings { cur ->
            val mutable = cur.homeShortcuts.toMutableList()
            val idx = mutable.indexOfFirst { it.id == item.id }
            if (idx >= 0) {
                mutable[idx] = mutable[idx].copy(isPinned = nextPinned, isRemoved = false)
            } else {
                mutable.add(item.copy(isPinned = nextPinned, isRemoved = false))
            }
            cur.copy(homeShortcuts = mutable)
        }
        showMessage(
            if (nextPinned) "Pinned \"${item.title}\" to front."
            else "Unpinned \"${item.title}\"."
        )
    }

    fun removeHomeShortcut(item: HomeShortcutItem) {
        if (HomeShortcutSorter.isProtectedShortcut(item)) return
        updateSettings { cur ->
            val mutable = cur.homeShortcuts.toMutableList()
            val idx = mutable.indexOfFirst { it.id == item.id }
            if (idx >= 0) {
                if (mutable[idx].isUserAdded) {
                    mutable.removeAt(idx)
                } else {
                    mutable[idx] = mutable[idx].copy(isRemoved = true, isPinned = false)
                }
            } else {
                mutable.add(item.copy(isRemoved = true, isPinned = false))
            }
            cur.copy(homeShortcuts = mutable)
        }
        showMessage("Removed \"${item.title}\" from Home shortcuts.")
    }

    fun restoreDefaultHomeShortcuts() {
        updateSettings { cur ->
            val cleaned = cur.homeShortcuts.map { it.copy(isRemoved = false) }
            cur.copy(homeShortcuts = cleaned)
        }
        showMessage("Restored hidden Home shortcuts.")
    }

    fun addCustomHomeShortcut(
        kind: HomeShortcutKind,
        title: String,
        targetKey: String,
        extraMeta: String = ""
    ) {
        val id = HomeShortcutSorter.shortcutId(kind, targetKey)
        val now = System.currentTimeMillis()
        updateSettings { cur ->
            val mutable = cur.homeShortcuts.toMutableList()
            val idx = mutable.indexOfFirst { it.id == id }
            val added = HomeShortcutItem(
                id = id,
                kind = kind,
                title = title,
                targetKey = targetKey,
                extraMeta = extraMeta,
                isPinned = false,
                useCount = (if (idx >= 0) mutable[idx].useCount else 0) + 1,
                lastUsedAt = now,
                isRemoved = false,
                isUserAdded = true
            )
            if (idx >= 0) mutable[idx] = added else mutable.add(added)
            cur.copy(homeShortcuts = mutable)
        }
        showMessage("Added \"$title\" to Home shortcuts.")
    }

    fun addCustomHomeShortcuts(entries: List<HomeShortcutItem>) {
        if (entries.isEmpty()) return
        if (entries.size == 1) {
            val single = entries.first()
            addCustomHomeShortcut(single.kind, single.title, single.targetKey, single.extraMeta)
            return
        }
        val now = System.currentTimeMillis()
        updateSettings { cur ->
            val mutable = cur.homeShortcuts.toMutableList()
            entries.forEach { entry ->
                val id = HomeShortcutSorter.shortcutId(entry.kind, entry.targetKey)
                val idx = mutable.indexOfFirst { it.id == id }
                val added = HomeShortcutItem(
                    id = id,
                    kind = entry.kind,
                    title = entry.title,
                    targetKey = entry.targetKey,
                    extraMeta = entry.extraMeta,
                    isPinned = if (idx >= 0) mutable[idx].isPinned else false,
                    useCount = (if (idx >= 0) mutable[idx].useCount else 0) + 1,
                    lastUsedAt = now,
                    isRemoved = false,
                    isUserAdded = true
                )
                if (idx >= 0) mutable[idx] = added else mutable.add(added)
            }
            cur.copy(homeShortcuts = mutable)
        }
        showMessage("Added ${entries.size} shortcut(s) to Home.")
    }

    fun reorderNavTabs(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex) return
        updateSettings { cur ->
            val list = cur.navOrder.toMutableList()
            if (fromIndex !in list.indices || toIndex !in list.indices) return@updateSettings cur
            val item = list.removeAt(fromIndex)
            list.add(toIndex, item)
            cur.copy(navOrder = list)
        }
    }

    fun toggleNavTabVisibility(key: NavDestinationKey, show: Boolean) {
        updateSettings { cur ->
            val visibleCount = cur.navOrder.count { it !in cur.hiddenNavItems }
            if (!show && visibleCount <= 2) return@updateSettings cur
            val nextHidden = if (show) cur.hiddenNavItems - key else cur.hiddenNavItems + key
            cur.copy(hiddenNavItems = nextHidden)
        }
    }

    fun applyNavTabPreset(order: List<NavDestinationKey>, hidden: Set<NavDestinationKey>) {
        updateSettings { cur -> cur.copy(navOrder = order, hiddenNavItems = hidden) }
    }

    fun resetDefaultNavTabs() {
        applyNavTabPreset(
            AppSettingsSnapshot.defaultNavOrder(),
            AppSettingsSnapshot.defaultHiddenNavItems()
        )
        showMessage("Navigation tabs restored to default.")
    }

    fun reorderHomeSections(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex) return
        updateSettings { cur ->
            val list = cur.homeSectionOrder.toMutableList()
            if (fromIndex !in list.indices || toIndex !in list.indices) return@updateSettings cur
            val item = list.removeAt(fromIndex)
            list.add(toIndex, item)
            cur.copy(homeSectionOrder = list)
        }
    }

    fun toggleHomeSectionVisibility(section: HomeSectionKey, show: Boolean) {
        updateSettings { cur ->
            val nextHidden = if (show) cur.hiddenHomeSections - section else cur.hiddenHomeSections + section
            cur.copy(hiddenHomeSections = nextHidden)
        }
    }

    fun resetHomeLayoutDefaults() {
        updateSettings { cur ->
            cur.copy(
                homeLayoutMode = HomeLayoutMode.EDITORIAL,
                homeSectionOrder = HomeSectionKey.entries,
                hiddenHomeSections = emptySet(),
                homeShowGeneratedMixes = true
            )
        }
        showMessage("Home layout reset to defaults.")
    }

    fun syncDynamicLauncherShortcuts(
        themeConfig: ThemeConfig,
        artworkPalette: ArtworkPaletteColors? = null
    ) {
        val ctx = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val tonal = resolveCadenceTonalPalette(
                    context = ctx,
                    themeConfig = themeConfig,
                    artworkPalette = artworkPalette
                )
                val bgArgb = tonal.primary.toArgb()
                val fgArgb = contrastOnColor(tonal.primary).toArgb()

                fun themedIcon(drawableRes: Int): IconCompat {
                    val size = 144
                    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgArgb }
                    canvas.drawRoundRect(RectF(6f, 6f, size - 6f, size - 6f), 40f, 40f, paint)
                    ContextCompat.getDrawable(ctx, drawableRes)?.mutate()?.let { dr ->
                        DrawableCompat.setTint(dr, fgArgb)
                        val pad = (size * 0.27f).toInt()
                        dr.setBounds(pad, pad, size - pad, size - pad)
                        dr.draw(canvas)
                    }
                    return IconCompat.createWithBitmap(bmp)
                }

                val targetComp = ComponentName(ctx.packageName, MainActivity::class.java.name)
                fun buildShortcut(
                    id: String,
                    shortLabelRes: Int,
                    longLabelRes: Int,
                    iconRes: Int,
                    dest: String
                ): ShortcutInfoCompat {
                    val intent = Intent(ctx, MainActivity::class.java).apply {
                        action = Intent.ACTION_VIEW
                        putExtra(CadenceWidgetUpdater.EXTRA_WIDGET_DESTINATION, dest)
                    }
                    return ShortcutInfoCompat.Builder(ctx, id)
                        .setShortLabel(ctx.getString(shortLabelRes))
                        .setLongLabel(ctx.getString(longLabelRes))
                        .setIcon(themedIcon(iconRes))
                        .setActivity(targetComp)
                        .setIntent(intent)
                        .build()
                }

                val list = listOf(
                    buildShortcut("shuffle_all", R.string.shortcut_shuffle_short, R.string.shortcut_shuffle_long, R.drawable.ic_widget_shuffle, "shuffle_all"),
                    buildShortcut("favorites", R.string.shortcut_favorites_short, R.string.shortcut_favorites_long, R.drawable.ic_widget_favorite, "favorites"),
                    buildShortcut("tools_hub", R.string.shortcut_tools_short, R.string.shortcut_tools_long, R.drawable.ic_widget_queue, "tools"),
                    buildShortcut("search", R.string.shortcut_search_short, R.string.shortcut_search_long, R.drawable.ic_notif_music, "search")
                )
                ShortcutManagerCompat.setDynamicShortcuts(ctx, list)
            }
        }
    }

    // --- Month / Year in Music Review (Real Database Stats Only) ---

    fun computeAvailableReviewPeriods(
        tracks: List<TrackEntity>,
        history: List<PlaybackHistoryEntity>,
        isYearly: Boolean
    ): List<ReviewPeriodOption> {
        val cal = java.util.Calendar.getInstance()
        val nowYear = cal.get(java.util.Calendar.YEAR)
        val nowMonth = cal.get(java.util.Calendar.MONTH) + 1
        val currentKey = if (isYearly) {
            String.format(java.util.Locale.US, "%04d", nowYear)
        } else {
            String.format(java.util.Locale.US, "%04d-%02d", nowYear, nowMonth)
        }

        val counts = linkedMapOf<String, Int>()
        history.forEach { ev ->
            val key = if (isYearly) {
                ev.dayBucket.take(4)
            } else {
                ev.dayBucket.take(7)
            }
            if ((isYearly && key.length == 4) || (!isYearly && key.length == 7)) {
                counts[key] = (counts[key] ?: 0) + 1
            }
        }
        if (counts.isEmpty()) {
            tracks.filter { it.lastPlayedAt > 0L }.forEach { tr ->
                cal.timeInMillis = tr.lastPlayedAt
                val y = cal.get(java.util.Calendar.YEAR)
                val m = cal.get(java.util.Calendar.MONTH) + 1
                val key = if (isYearly) {
                    String.format(java.util.Locale.US, "%04d", y)
                } else {
                    String.format(java.util.Locale.US, "%04d-%02d", y, m)
                }
                counts[key] = (counts[key] ?: 0) + tr.playCount.coerceAtLeast(1)
            }
        }
        if (currentKey !in counts && tracks.any { it.playCount > 0 || it.totalListenMs > 0L }) {
            counts[currentKey] = tracks.sumOf { it.playCount }
        }
        if (counts.isEmpty()) {
            counts[currentKey] = 0
        }

        val monthInputFmt = java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.US)
        val monthOutFmt = java.text.SimpleDateFormat("MMMM yyyy", java.util.Locale.getDefault())
        return counts.entries
            .sortedByDescending { it.key }
            .map { (key, evCount) ->
                val label = if (isYearly) {
                    key
                } else {
                    runCatching { monthInputFmt.parse(key)?.let { monthOutFmt.format(it) } }.getOrNull() ?: key
                }
                ReviewPeriodOption(
                    key = key,
                    label = label,
                    isYearly = isYearly,
                    eventCount = evCount
                )
            }
    }

    fun computeListeningReview(
        tracks: List<TrackEntity>,
        history: List<PlaybackHistoryEntity>,
        isYearly: Boolean,
        requestedPeriodKey: String,
        splitArtistNames: Boolean
    ): ListeningReviewSummary {
        val periods = computeAvailableReviewPeriods(tracks, history, isYearly)
        val selectedPeriod = periods.firstOrNull { it.key == requestedPeriodKey }
            ?: periods.first()

        val tracksById = tracks.associateBy { it.id }
        val periodEvents = history.filter { ev ->
            if (isYearly) ev.dayBucket.startsWith(selectedPeriod.key)
            else ev.dayBucket.startsWith(selectedPeriod.key)
        }

        val cal = java.util.Calendar.getInstance()
        if (periodEvents.isNotEmpty()) {
            var totalListenMs = 0L
            var completionCount = 0
            var skipCount = 0
            val trackPlayMap = hashMapOf<Long, Pair<Int, Long>>()
            val dayBuckets = linkedMapOf<String, Long>()
            val hourBuckets = IntArray(24)

            periodEvents.forEach { ev ->
                val listen = ev.listenedMs.coerceAtLeast(0L)
                totalListenMs += listen
                if (ev.completed) completionCount++
                if (ev.skipped) skipCount++

                val prev = trackPlayMap[ev.trackId] ?: (0 to 0L)
                val addPlay = if (!ev.skipped || ev.completed || listen >= 20_000L) 1 else 0
                trackPlayMap[ev.trackId] = (prev.first + addPlay) to (prev.second + listen)

                dayBuckets[ev.dayBucket] = (dayBuckets[ev.dayBucket] ?: 0L) + listen
                if (ev.startedAt > 0L) {
                    cal.timeInMillis = ev.startedAt
                    val hr = cal.get(java.util.Calendar.HOUR_OF_DAY).coerceIn(0, 23)
                    hourBuckets[hr] += 1
                }
            }

            val trackStats = trackPlayMap.entries.mapNotNull { (tid, pair) ->
                val tr = tracksById[tid] ?: return@mapNotNull null
                Triple(tr, pair.first.coerceAtLeast(1), pair.second)
            }

            return assembleReviewSummary(
                periodKey = selectedPeriod.key,
                periodLabel = selectedPeriod.label,
                isYearly = isYearly,
                totalListenMs = totalListenMs,
                totalPlays = periodEvents.size,
                completionCount = completionCount,
                skipCount = skipCount,
                activeDaysCount = dayBuckets.size,
                peakDayBucket = dayBuckets.maxByOrNull { it.value }?.key,
                peakHour = hourBuckets.indices.maxByOrNull { hourBuckets[it] }
                    ?.takeIf { hourBuckets[it] > 0 },
                hourBuckets = hourBuckets,
                dayBucketKeys = dayBuckets.keys,
                trackStats = trackStats,
                splitArtistNames = splitArtistNames,
                isFallbackAllTime = false
            )
        }

        // Fallback to TrackEntity counters if playback_history has no rows for the selected window
        val playedTracks = tracks.filter { it.playCount > 0 || it.totalListenMs > 0L }
        val totalListen = playedTracks.sumOf { it.totalListenMs.coerceAtLeast(it.playCount * (it.durationMs / 2L)) }
        val totalPlays = playedTracks.sumOf { it.playCount }
        val totalSkips = playedTracks.sumOf { it.skipCount }
        val trackStats = playedTracks.map { tr ->
            Triple(tr, tr.playCount.coerceAtLeast(1), tr.totalListenMs.coerceAtLeast(tr.playCount * (tr.durationMs / 2L)))
        }
        return assembleReviewSummary(
            periodKey = selectedPeriod.key,
            periodLabel = selectedPeriod.label,
            isYearly = isYearly,
            totalListenMs = totalListen,
            totalPlays = totalPlays,
            completionCount = totalPlays,
            skipCount = totalSkips,
            activeDaysCount = if (playedTracks.isNotEmpty()) 1 else 0,
            peakDayBucket = null,
            peakHour = null,
            hourBuckets = IntArray(24),
            dayBucketKeys = emptySet(),
            trackStats = trackStats,
            splitArtistNames = splitArtistNames,
            isFallbackAllTime = true
        )
    }

    private fun computeLongestStreakDays(dayBucketKeys: Set<String>): Int {
        if (dayBucketKeys.isEmpty()) return 0
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
            isLenient = false
        }
        val epochDays = dayBucketKeys.mapNotNull { key ->
            runCatching { fmt.parse(key)?.time?.div(86_400_000L) }.getOrNull()
        }.distinct().sorted()
        if (epochDays.isEmpty()) return dayBucketKeys.size.coerceAtMost(1)
        var best = 1
        var current = 1
        for (i in 1 until epochDays.size) {
            if (epochDays[i] - epochDays[i - 1] <= 1L) {
                current++
                if (current > best) best = current
            } else {
                current = 1
            }
        }
        return best
    }

    private fun buildFunEquivalentLabel(totalListenMs: Long, totalPlays: Int): String {
        val hours = totalListenMs / 3_600_000.0
        val mins = totalListenMs / 60_000L
        return when {
            hours >= 240.0 -> "${hours.toInt() / 24} nonstop days of pure soundtrack"
            hours >= 48.0 -> "Enough audio for ${(hours / 7.5).toInt().coerceAtLeast(2)} cross-country flights"
            hours >= 12.0 -> "Equal to ${(hours / 2.0).toInt().coerceAtLeast(2)} feature films back-to-back"
            mins >= 90L -> "Like spinning ${(mins / 42L).coerceAtLeast(2)} classic vinyl LPs"
            totalPlays > 0 -> "$totalPlays memorable sessions spinning in Cadence"
            else -> "Queue up a track to start writing this chapter"
        }
    }

    private fun assembleReviewSummary(
        periodKey: String,
        periodLabel: String,
        isYearly: Boolean,
        totalListenMs: Long,
        totalPlays: Int,
        completionCount: Int,
        skipCount: Int,
        activeDaysCount: Int,
        peakDayBucket: String?,
        peakHour: Int?,
        hourBuckets: IntArray,
        dayBucketKeys: Set<String>,
        trackStats: List<Triple<TrackEntity, Int, Long>>,
        splitArtistNames: Boolean,
        isFallbackAllTime: Boolean
    ): ListeningReviewSummary {
        class ArtAgg(var name: String, var plays: Int = 0, var ms: Long = 0L, var art: String? = null, var fallback: String? = null)
        class AlbAgg(var album: String, var albumArtist: String, var plays: Int = 0, var ms: Long = 0L, var art: String? = null, var fallback: String? = null)
        class GenAgg(var genre: String, var plays: Int = 0, var ms: Long = 0L)

        val artistMap = linkedMapOf<String, ArtAgg>()
        val albumMap = linkedMapOf<String, AlbAgg>()
        val genreMap = linkedMapOf<String, GenAgg>()
        val decadeWeights = linkedMapOf<String, Long>()
        var losslessPlays = 0
        var weightedTrackPlays = 0
        var weightedDurationSumMs = 0L

        trackStats.forEach { (tr, plays, ms) ->
            weightedTrackPlays += plays
            weightedDurationSumMs += tr.durationMs.coerceAtLeast(0L) * plays.toLong()
            if (com.example.core.util.AudioFormatSupport.isLosslessFormat(tr.format, tr.codec, tr.bitDepth)) {
                losslessPlays += plays
            }
            if (tr.year in 1920..2099) {
                val decade = "${(tr.year / 10) * 10}s"
                decadeWeights[decade] = (decadeWeights[decade] ?: 0L) + ms.coerceAtLeast(plays.toLong())
            }

            val primaryName = TextNormalizer.extractPrimaryArtist(tr.artist, splitEnabled = true)
            val artistKey = TextNormalizer.normalizeForSearch(primaryName).ifEmpty { primaryName.lowercase() }
            val agg = artistMap.getOrPut(artistKey) { ArtAgg(name = primaryName, art = tr.artworkUri, fallback = tr.contentUri) }
            agg.plays += plays
            agg.ms += ms
            if (agg.art.isNullOrBlank() && !tr.artworkUri.isNullOrBlank()) agg.art = tr.artworkUri
            if (agg.fallback.isNullOrBlank() && tr.hasEmbeddedArtwork) agg.fallback = tr.contentUri

            if (tr.album.isNotBlank() && !tr.album.equals("Unknown Album", true)) {
                val albArtist = tr.albumArtist.ifBlank { tr.artist }
                val albKey = "${tr.album.trim().lowercase()}::${albArtist.trim().lowercase()}"
                val agg = albumMap.getOrPut(albKey) {
                    AlbAgg(album = tr.album, albumArtist = albArtist, art = tr.artworkUri, fallback = tr.contentUri)
                }
                agg.plays += plays
                agg.ms += ms
                if (agg.art.isNullOrBlank() && !tr.artworkUri.isNullOrBlank()) agg.art = tr.artworkUri
            }

            if (tr.genre.isNotBlank() && !tr.genre.equals("Unknown Genre", true)) {
                val gKey = tr.genre.trim().lowercase()
                val agg = genreMap.getOrPut(gKey) { GenAgg(tr.genre.trim()) }
                agg.plays += plays
                agg.ms += ms
            }
        }

        val topArtists = artistMap.values
            .sortedWith(compareByDescending<ArtAgg> { it.ms }.thenByDescending { it.plays })
            .take(10)
            .map { ReviewRankedArtist(it.name, it.plays, it.ms, it.art, it.fallback) }

        val topAlbums = albumMap.values
            .sortedWith(compareByDescending<AlbAgg> { it.ms }.thenByDescending { it.plays })
            .take(10)
            .map { ReviewRankedAlbum(it.album, it.albumArtist, it.plays, it.ms, it.art, it.fallback) }

        val topTracks = trackStats
            .sortedWith(compareByDescending<Triple<TrackEntity, Int, Long>> { it.third }.thenByDescending { it.second })
            .take(10)
            .map { (tr, plays, ms) ->
                ReviewRankedTrack(
                    trackId = tr.id,
                    title = tr.title,
                    artist = tr.artist,
                    album = tr.album,
                    playCount = plays,
                    listenMs = ms,
                    artworkUri = tr.artworkUri,
                    contentUri = tr.contentUri
                )
            }

        val genreWeightTotal = genreMap.values.sumOf { it.ms.coerceAtLeast(it.plays.toLong()) }.coerceAtLeast(1L).toFloat()
        val topGenres = genreMap.values
            .sortedWith(compareByDescending<GenAgg> { it.ms }.thenByDescending { it.plays })
            .take(5)
            .map {
                val weight = it.ms.coerceAtLeast(it.plays.toLong()).toFloat()
                ReviewGenreStat(
                    genre = it.genre,
                    playCount = it.plays,
                    listenMs = it.ms,
                    sharePercent = (weight / genreWeightTotal * 100f).coerceIn(0f, 100f)
                )
            }

        val peakDayLabel = peakDayBucket?.let { bucket ->
            runCatching {
                val inFmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                val outFmt = java.text.SimpleDateFormat("EEE, MMM d", java.util.Locale.getDefault())
                inFmt.parse(bucket)?.let { outFmt.format(it) }
            }.getOrNull() ?: bucket
        }.orEmpty()

        val peakHourLabel = peakHour?.let { hr ->
            when {
                hr == 0 -> "12 AM (Midnight)"
                hr < 12 -> "$hr AM"
                hr == 12 -> "12 PM (Noon)"
                else -> "${hr - 12} PM"
            }
        }.orEmpty()

        val morningPlays = (5..11).sumOf { hourBuckets[it] }
        val afternoonPlays = (12..16).sumOf { hourBuckets[it] }
        val eveningPlays = (17..20).sumOf { hourBuckets[it] }
        val nightPlays = (21..23).sumOf { hourBuckets[it] } + (0..4).sumOf { hourBuckets[it] }
        val longestStreak = computeLongestStreakDays(dayBucketKeys).let { computed ->
            if (computed > 0) computed else activeDaysCount.coerceAtMost(1)
        }
        val avgTrackMs = if (weightedTrackPlays > 0) weightedDurationSumMs / weightedTrackPlays.toLong() else 0L
        val dailyAvgMs = if (activeDaysCount > 0) totalListenMs / activeDaysCount.toLong() else totalListenMs
        val losslessShare = if (weightedTrackPlays > 0) {
            (losslessPlays.toFloat() / weightedTrackPlays.toFloat() * 100f).coerceIn(0f, 100f)
        } else 0f
        val topDecade = decadeWeights.maxByOrNull { it.value }?.key.orEmpty()
        val funEquivalent = buildFunEquivalentLabel(totalListenMs, totalPlays)

        val completionRate = if (totalPlays > 0) completionCount.toFloat() / totalPlays.toFloat() else 0f
        val (personaTitle, personaSub) = when {
            totalPlays == 0 -> "Ready to Spin" to "Play tracks in Cadence to unlock your personalized recap"
            completionRate >= 0.85f && albumMap.size <= artistMap.size + 1 ->
                "Deep-Dive Listener" to "You savor full tracks and stay immersed start to finish"
            artistMap.size >= 12 ->
                "Sonic Explorer" to "Wide taste across ${artistMap.size} different artists"
            peakHour != null && (peakHour >= 21 || peakHour <= 4) ->
                "Night Owl Audiophile" to "Your favorite sessions peak late into the night"
            topGenres.size >= 3 ->
                "Genre Hopper" to "Seamlessly blending ${topGenres.first().genre} and ${topGenres[1].genre}"
            else ->
                "Dedicated Collector" to "Loyal rotation led by ${topArtists.firstOrNull()?.artist ?: "your favorites"}"
        }

        return ListeningReviewSummary(
            periodKey = periodKey,
            periodLabel = periodLabel,
            isYearly = isYearly,
            totalListenMs = totalListenMs,
            totalPlays = totalPlays,
            completionCount = completionCount,
            skipCount = skipCount,
            uniqueTracksCount = trackStats.size,
            uniqueArtistsCount = artistMap.size,
            uniqueAlbumsCount = albumMap.size,
            activeDaysCount = activeDaysCount,
            peakDayLabel = peakDayLabel,
            peakHourLabel = peakHourLabel,
            personalityTitle = personaTitle,
            personalitySubtitle = personaSub,
            topArtists = topArtists,
            topAlbums = topAlbums,
            topTracks = topTracks,
            topGenres = topGenres,
            isFallbackAllTime = isFallbackAllTime,
            losslessPlaysCount = losslessPlays,
            losslessSharePercent = losslessShare,
            avgTrackDurationMs = avgTrackMs,
            dailyAvgListenMs = dailyAvgMs,
            morningPlays = morningPlays,
            afternoonPlays = afternoonPlays,
            eveningPlays = eveningPlays,
            nightPlays = nightPlays,
            topDecadeLabel = topDecade,
            funEquivalentLabel = funEquivalent,
            longestStreakDays = longestStreak
        )
    }

    private val _isFetchingKaraokeLyrics = kotlinx.coroutines.flow.MutableStateFlow(false)
    val isFetchingKaraokeLyrics: kotlinx.coroutines.flow.StateFlow<Boolean> = _isFetchingKaraokeLyrics

    fun isVocalRemoverSupportedDevice(): Boolean = isDeviceVocalRemoverSupported(getApplication())

    fun effectiveVocalRemoverCacheId(track: TrackEntity): Long {
        return if (track.id > 0L) track.id
        else 1_000_000_000_000L + (track.contentUri.hashCode().toLong() and 0x7FFFFFFFL)
    }

    fun hasCachedAiStemForTrack(
        trackId: Long?,
        modelId: String = settings.value.karaokeAiModelId,
        @Suppress("UNUSED_PARAMETER") vocalReduction: Float = settings.value.karaokeVocalReduction
    ): Boolean {
        val tid = trackId ?: return false
        if (tid <= 0L) return false
        return container.karaokeModelManager.findCachedStemFile(tid, modelId) != null ||
            container.neuralVocalSeparator.getLiveSessionForTrack(tid, modelId)?.isFullySeparated == true
    }

    fun hasCachedAiStemForTrack(
        track: TrackEntity?,
        modelId: String = settings.value.karaokeAiModelId
    ): Boolean {
        val tr = track ?: return false
        return hasCachedAiStemForTrack(effectiveVocalRemoverCacheId(tr), modelId)
    }

    fun hasPartialAiCacheForTrack(
        trackId: Long?,
        modelId: String = settings.value.karaokeAiModelId
    ): Boolean {
        val tid = trackId ?: return false
        if (tid <= 0L) return false
        return container.neuralVocalSeparator.hasPartialCache(tid, modelId)
    }

    fun hasPartialAiCacheForTrack(
        track: TrackEntity?,
        modelId: String = settings.value.karaokeAiModelId
    ): Boolean {
        val tr = track ?: return false
        return hasPartialAiCacheForTrack(effectiveVocalRemoverCacheId(tr), modelId)
    }

    private fun Float.kotlinRoundToInt(): Int = kotlin.math.round(this).toInt()

    fun toggleVocalRemoverPlayPause() {
        val status = vocalStemPlaybackStatus.value
        val curId = playbackState.value.currentTrack?.id ?: -1L
        if (playbackState.value.isBuffering || (status.isBufferingForSegment && status.trackId == curId)) {
            container.playerConnection.cancelAiBufferingAndPause()
        } else {
            container.playerConnection.togglePlayPause()
        }
    }

    private suspend fun enforceVocalRemoverDisabledOnWeakDevice(): Boolean {
        if (isVocalRemoverSupportedDevice()) return false
        if (settings.value.karaokeEnabled) {
            container.settingsRepository.updateSettings { it.copy(karaokeEnabled = false) }
            container.neuralVocalSeparator.cancelSeparation()
            withContext(Dispatchers.Main.immediate) {
                container.playerConnection.notifyServiceSettingsChanged()
            }
        }
        showMessage("Vocal Remover is disabled on low-end devices.")
        return true
    }

    fun setKaraokeEnabled(enabled: Boolean, autoFetchLyricsIfMissing: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            if (enabled && enforceVocalRemoverDisabledOnWeakDevice()) return@launch
            var resolvedModelId = settings.value.karaokeAiModelId
            if (enabled && !container.karaokeModelManager.isModelDownloaded(resolvedModelId)) {
                val anyDownloaded = container.karaokeModelManager.downloadedModels.value.keys.firstOrNull()
                if (anyDownloaded != null) {
                    resolvedModelId = anyDownloaded
                }
            }
            var snapshotAfter: AppSettingsSnapshot? = null
            container.settingsRepository.updateSettings { cur ->
                cur.copy(
                    karaokeEnabled = enabled,
                    karaokeMethod = KaraokeVocalMethod.AI_MODEL,
                    karaokeAiModelId = resolvedModelId
                ).also { snapshotAfter = it }
            }
            if (!enabled) {
                container.neuralVocalSeparator.cancelSeparation()
            }
            withContext(Dispatchers.Main.immediate) {
                container.playerConnection.notifyServiceSettingsChanged()
            }
            val cur = snapshotAfter ?: container.settingsRepository.currentSettings()
            if (enabled) {
                val downloaded = container.karaokeModelManager.isModelDownloaded(cur.karaokeAiModelId)
                if (!downloaded) {
                    showMessage("Download a free AI model in Tools → Vocal Remover to separate vocals.")
                } else {
                    val tr = playbackState.value.currentTrack
                    if (tr != null && tr.id > 0L && !hasCachedAiStemForTrack(tr.id, cur.karaokeAiModelId, cur.karaokeVocalReduction)) {
                        separateCurrentTrackWithAi()
                    }
                }
            }
            if (enabled && autoFetchLyricsIfMissing) {
                val track = playbackState.value.currentTrack
                if (track != null) {
                    val existing = db.lyricsDao().getLyricsForTrack(track.id)
                    if (existing == null || (existing.syncedLrc.isBlank() && existing.plainLyrics.isBlank())) {
                        fetchLyricsForTrackInternal(track, silentIfNoMatch = true)
                    }
                }
            }
        }
    }

    fun setKaraokeUnloadedSegmentMode(mode: KaraokeUnloadedSegmentMode) {
        viewModelScope.launch(Dispatchers.IO) {
            container.settingsRepository.updateSettings { cur ->
                cur.copy(karaokeUnloadedSegmentMode = mode)
            }
            withContext(Dispatchers.Main.immediate) {
                container.playerConnection.notifyServiceSettingsChanged()
            }
        }
    }

    fun clearLatestInstrumentalExport() {
        _latestInstrumentalExport.value = null
    }

    fun saveTrackInstrumentalToAppDirectory(track: TrackEntity?) {
        viewModelScope.launch(Dispatchers.IO) {
            if (!isVocalRemoverSupportedDevice()) {
                showMessage("Vocal Remover is disabled on low-end devices.")
                return@launch
            }
            if (track == null) {
                showMessage("Select a song or audio file first.")
                return@launch
            }
            val modelId = settings.value.karaokeAiModelId
            val cacheId = effectiveVocalRemoverCacheId(track)
            container.neuralVocalSeparator.exportCachedStemToAppDirectory(
                track = track,
                modelId = modelId,
                cacheTrackId = cacheId
            )
        }
    }

    fun saveCurrentInstrumentalToAppDirectory() {
        saveTrackInstrumentalToAppDirectory(playbackState.value.currentTrack)
    }

    fun exportCurrentInstrumentalToFolder() {
        saveCurrentInstrumentalToAppDirectory()
    }

    fun separateFileAndSaveInstrumental(track: TrackEntity) {
        if (!isVocalRemoverSupportedDevice()) {
            viewModelScope.launch(Dispatchers.IO) { enforceVocalRemoverDisabledOnWeakDevice() }
            return
        }
        val cur = settings.value
        val modelId = cur.karaokeAiModelId
        if (!container.karaokeModelManager.isModelDownloaded(modelId)) {
            showMessage("Download a free AI model first.")
            return
        }
        val cacheId = effectiveVocalRemoverCacheId(track)
        val uri = Uri.parse(track.contentUri)
        val spec = KaraokeAiModels.byId(modelId)
        val cachedStem = container.karaokeModelManager.findCachedStemFile(cacheId, modelId)
        if (cachedStem != null) {
            saveTrackInstrumentalToAppDirectory(track)
            return
        }
        showMessage("Removing vocals with ${spec.displayName}…")
        viewModelScope.launch(Dispatchers.IO) {
            if (playbackState.value.currentTrack?.id == track.id && track.id > 0L) {
                container.neuralVocalSeparator.notifySeekPosition(
                    track.id,
                    playbackProgress.value.positionMs.coerceAtLeast(0L)
                )
            }
            container.neuralVocalSeparator.startSeparation(
                trackId = cacheId,
                trackTitle = track.title,
                contentUri = uri,
                modelId = modelId,
                vocalReduction = cur.karaokeVocalReduction,
                estimatedDurationMs = track.durationMs,
                autoExportToAppDirectory = true,
                sourceTrack = track,
                onReady = { stemFile ->
                    viewModelScope.launch(Dispatchers.IO) {
                        if (playbackState.value.currentTrack?.id == track.id &&
                            track.id > 0L &&
                            settings.value.karaokeEnabled
                        ) {
                            withContext(Dispatchers.Main.immediate) {
                                container.playerConnection.notifyServiceSettingsChanged()
                                container.playerConnection.applyKaraokeAiStem(track.id, stemFile.absolutePath)
                            }
                        }
                    }
                },
                onError = { errMsg ->
                    showMessage(errMsg)
                }
            )
        }
    }

    fun playSavedInstrumental(contentUri: String) {
        if (contentUri.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val resolved = resolveExternalTracks(listOf(Uri.parse(contentUri)))
            val tr = resolved.firstOrNull()
            if (tr == null) {
                showMessage("Unable to open saved instrumental file.")
                return@launch
            }
            if (settings.value.karaokeEnabled) {
                container.settingsRepository.updateSettings { it.copy(karaokeEnabled = false) }
                withContext(Dispatchers.Main.immediate) {
                    container.playerConnection.notifyServiceSettingsChanged()
                }
            }
            withContext(Dispatchers.Main.immediate) {
                container.playerConnection.playTracks(listOf(tr), 0, shuffle = false)
            }
        }
    }

    fun setKaraokeMethod(@Suppress("UNUSED_PARAMETER") method: KaraokeVocalMethod) {
        selectKaraokeAiModel(settings.value.karaokeAiModelId)
    }

    fun selectKaraokeAiModel(modelId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            if (enforceVocalRemoverDisabledOnWeakDevice()) return@launch
            var after: AppSettingsSnapshot? = null
            container.settingsRepository.updateSettings { cur ->
                cur.copy(
                    karaokeAiModelId = modelId,
                    karaokeMethod = KaraokeVocalMethod.AI_MODEL
                ).also { after = it }
            }
            withContext(Dispatchers.Main.immediate) {
                container.playerConnection.notifyServiceSettingsChanged()
            }
            val cur = after ?: container.settingsRepository.currentSettings()
            if (cur.karaokeEnabled && container.karaokeModelManager.isModelDownloaded(modelId)) {
                val tr = playbackState.value.currentTrack
                if (tr != null && tr.id > 0L && !hasCachedAiStemForTrack(tr.id, modelId, cur.karaokeVocalReduction)) {
                    separateCurrentTrackWithAi()
                }
            }
        }
    }

    fun downloadKaraokeAiModel(spec: KaraokeAiModelSpec) {
        if (!isVocalRemoverSupportedDevice()) {
            showMessage("Vocal Remover is disabled on low-end devices.")
            return
        }
        container.karaokeModelManager.startDownload(spec) { result ->
            result.onSuccess {
                viewModelScope.launch(Dispatchers.IO) {
                    var after: AppSettingsSnapshot? = null
                    container.settingsRepository.updateSettings { cur ->
                        cur.copy(
                            karaokeAiModelId = spec.id,
                            karaokeMethod = KaraokeVocalMethod.AI_MODEL
                        ).also { after = it }
                    }
                    withContext(Dispatchers.Main.immediate) {
                        container.playerConnection.notifyServiceSettingsChanged()
                    }
                    showMessage("Downloaded ${spec.displayName}. AI vocal removal is ready.")
                    if (after?.karaokeEnabled == true) {
                        separateCurrentTrackWithAi()
                    }
                }
            }.onFailure { err ->
                if (err !is kotlinx.coroutines.CancellationException) {
                    showMessage(err.localizedMessage ?: "Model download failed.")
                }
            }
        }
    }

    fun cancelKaraokeModelDownload() {
        container.karaokeModelManager.cancelDownload()
        showMessage("Model download cancelled.")
    }

    fun deleteKaraokeAiModel(modelId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val activeStemModel = settings.value.karaokeAiModelId
            if (activeStemModel == modelId) {
                container.neuralVocalSeparator.cancelSeparation()
            }
            container.karaokeModelManager.deleteModel(modelId)
            val remaining = container.karaokeModelManager.downloadedModels.value.keys.firstOrNull()
            if (activeStemModel == modelId) {
                container.settingsRepository.updateSettings { cur ->
                    if (remaining != null) {
                        cur.copy(karaokeAiModelId = remaining, karaokeMethod = KaraokeVocalMethod.AI_MODEL)
                    } else {
                        cur.copy(
                            karaokeEnabled = false,
                            karaokeAiModelId = KaraokeAiModels.ALL.first().id,
                            karaokeMethod = KaraokeVocalMethod.AI_MODEL
                        )
                    }
                }
                withContext(Dispatchers.Main.immediate) {
                    container.playerConnection.notifyServiceSettingsChanged()
                }
            }
            showMessage("Removed AI model from device storage.")
        }
    }

    fun clearKaraokeStemCache() {
        viewModelScope.launch(Dispatchers.IO) {
            container.neuralVocalSeparator.cancelSeparation()
            container.karaokeModelManager.clearStemCache()
            withContext(Dispatchers.Main.immediate) {
                container.playerConnection.notifyServiceSettingsChanged()
            }
            showMessage("Cleared cached AI instrumental stems.")
        }
    }

    fun separateCurrentTrackWithAi(targetTrack: TrackEntity? = null) {
        if (!isVocalRemoverSupportedDevice()) {
            viewModelScope.launch(Dispatchers.IO) { enforceVocalRemoverDisabledOnWeakDevice() }
            return
        }
        val track = targetTrack ?: playbackState.value.currentTrack
        if (track == null || track.id <= 0L) {
            showMessage("Pick or play a library track to run AI vocal removal.")
            return
        }
        val cur = settings.value
        val modelId = cur.karaokeAiModelId
        if (!container.karaokeModelManager.isModelDownloaded(modelId)) {
            showMessage("Download the selected AI model first.")
            return
        }
        val spec = KaraokeAiModels.byId(modelId)
        val uri = Uri.parse(track.contentUri)
        val curPosMs = playbackProgress.value.positionMs.coerceAtLeast(0L)
        container.neuralVocalSeparator.notifySeekPosition(track.id, curPosMs)
        showMessage("Separating vocals with ${spec.displayName}…")
        viewModelScope.launch(Dispatchers.IO) {
            if (!cur.karaokeEnabled || cur.karaokeMethod != KaraokeVocalMethod.AI_MODEL) {
                container.settingsRepository.updateSettings { latest ->
                    latest.copy(
                        karaokeEnabled = true,
                        karaokeMethod = KaraokeVocalMethod.AI_MODEL
                    )
                }
                withContext(Dispatchers.Main.immediate) {
                    container.playerConnection.notifyServiceSettingsChanged()
                }
            }
            container.neuralVocalSeparator.startSeparation(
                trackId = track.id,
                trackTitle = track.title,
                contentUri = uri,
                modelId = modelId,
                vocalReduction = cur.karaokeVocalReduction,
                estimatedDurationMs = track.durationMs,
                onReady = { stemFile ->
                    viewModelScope.launch(Dispatchers.IO) {
                        withContext(Dispatchers.Main.immediate) {
                            container.playerConnection.notifyServiceSettingsChanged()
                            if (playbackState.value.currentTrack?.id == track.id) {
                                container.playerConnection.applyKaraokeAiStem(track.id, stemFile.absolutePath)
                            }
                        }
                        showMessage("AI instrumental cached for \"${track.title}\".")
                    }
                },
                onError = { errMsg ->
                    showMessage(errMsg)
                }
            )
        }
    }

    fun playTrackForVocalRemover(track: TrackEntity) {
        if (!isVocalRemoverSupportedDevice()) {
            showMessage("Vocal Remover is disabled on low-end devices.")
            return
        }
        val library = allTracks.value
        val idx = library.indexOfFirst { it.id == track.id }
        if (idx >= 0) {
            container.playerConnection.playTracks(library, idx, shuffle = false)
        } else {
            container.playerConnection.playTracks(listOf(track), 0, shuffle = false)
        }
        if (!settings.value.karaokeEnabled) {
            setKaraokeEnabled(true)
        }
    }

    fun cancelNeuralSeparation() {
        container.neuralVocalSeparator.cancelSeparation()
        showMessage("AI vocal separation paused & partial progress cached.")
    }

    fun applyKaraokePreset(preset: KaraokePreset) {
        viewModelScope.launch(Dispatchers.IO) {
            if (enforceVocalRemoverDisabledOnWeakDevice()) return@launch
            container.settingsRepository.updateSettings { cur ->
                cur.copy(
                    karaokeEnabled = true,
                    karaokePreset = preset,
                    karaokeVocalReduction = preset.vocalReduction,
                    karaokePreserveBass = preset.preserveBass
                )
            }
            withContext(Dispatchers.Main.immediate) {
                container.playerConnection.notifyServiceSettingsChanged()
            }
        }
    }

    fun setKaraokeVocalReduction(reduction: Float) {
        val clamped = reduction.coerceIn(0f, 1f)
        viewModelScope.launch(Dispatchers.IO) {
            if (!isVocalRemoverSupportedDevice()) {
                showMessage("Vocal Remover is disabled on low-end devices.")
                return@launch
            }
            container.settingsRepository.updateSettings { cur ->
                val matchedPreset = KaraokePreset.entries.firstOrNull {
                    it != KaraokePreset.CUSTOM &&
                        kotlin.math.abs(it.vocalReduction - clamped) < 0.025f &&
                        it.preserveBass == cur.karaokePreserveBass
                } ?: KaraokePreset.CUSTOM
                cur.copy(
                    karaokeVocalReduction = clamped,
                    karaokePreset = matchedPreset
                )
            }
            withContext(Dispatchers.Main.immediate) {
                container.playerConnection.notifyServiceSettingsChanged()
            }
        }
    }

    fun setKaraokePreserveBass(preserve: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (!isVocalRemoverSupportedDevice()) {
                showMessage("Vocal Remover is disabled on low-end devices.")
                return@launch
            }
            container.settingsRepository.updateSettings { cur ->
                cur.copy(
                    karaokePreserveBass = preserve,
                    karaokePreset = if (!preserve) KaraokePreset.CUSTOM else cur.karaokePreset
                )
            }
            withContext(Dispatchers.Main.immediate) {
                container.playerConnection.notifyServiceSettingsChanged()
            }
        }
    }

    fun setKaraokePitchSemitones(semitones: Int) {
        val clamped = semitones.coerceIn(-6, 6)
        viewModelScope.launch(Dispatchers.IO) {
            if (!isVocalRemoverSupportedDevice()) {
                showMessage("Vocal Remover is disabled on low-end devices.")
                return@launch
            }
            container.settingsRepository.updateSettings { cur ->
                cur.copy(karaokePitchSemitones = clamped)
            }
            withContext(Dispatchers.Main.immediate) {
                container.playerConnection.notifyServiceSettingsChanged()
            }
        }
    }

    fun setKaraokeAutoOpenLyrics(autoOpen: Boolean) {
        updateSettings { it.copy(karaokeAutoOpenLyrics = autoOpen) }
    }

    fun fetchLyricsForTrackSmart(track: TrackEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            fetchLyricsForTrackInternal(track, silentIfNoMatch = false)
        }
    }

    private suspend fun fetchLyricsForTrackInternal(track: TrackEntity, silentIfNoMatch: Boolean) {
        val curSettings = container.settingsRepository.currentSettings()
        if (!curSettings.networkLookupsEnabled) {
            if (!silentIfNoMatch) {
                showMessage("Online lyrics lookup is disabled in Privacy settings.")
            }
            return
        }
        if (_isFetchingKaraokeLyrics.value) return
        _isFetchingKaraokeLyrics.value = true
        try {
            when (val res = container.lyricsRepository.searchProviders(track, curSettings, null)) {
                is LyricsLookupResult.Success -> {
                    val best = res.candidates.firstOrNull { !it.syncedLyrics.isNullOrBlank() }
                        ?: res.candidates.firstOrNull { !it.plainLyrics.isNullOrBlank() }
                    if (best != null) {
                        container.lyricsSyncEngine.applyCandidateWithOutcome(
                            track = track,
                            candidate = best,
                            storageMode = curSettings.lyricsStorageMode,
                            settings = curSettings
                        )
                        val syncTag = if (!best.syncedLyrics.isNullOrBlank()) "synced lyrics" else "lyrics"
                        showMessage("Loaded $syncTag from ${best.provider.displayName}.")
                    } else if (!silentIfNoMatch) {
                        showMessage("No matching lyrics found online.")
                    }
                }
                is LyricsLookupResult.OfflineOrDisabled -> {
                    if (!silentIfNoMatch) showMessage(res.message)
                }
                is LyricsLookupResult.Error -> {
                    if (!silentIfNoMatch) showMessage(res.message)
                }
            }
        } finally {
            _isFetchingKaraokeLyrics.value = false
        }
    }

    fun updatePlayShuffleFabAction(page: PlayShuffleFabPage, action: PlayShuffleFabAction) {
        updateSettings { it.withPlayShuffleFabAction(page, action) }
    }

    fun updateHomeCreateFabAction(action: HomeCreateFabAction) {
        updateSettings { it.copy(homeCreateFabAction = action) }
    }

    fun updateSearchFabAction(action: SearchFabAction) {
        updateSettings { it.copy(searchSmartFabAction = action) }
    }

    fun resetFabActionsToDefault() {
        updateSettings { it.withDefaultFabActions() }
        showMessage("Reset all FAB actions to defaults.")
    }

    fun executePlayShuffleFabAction(
        action: PlayShuffleFabAction,
        tracks: List<TrackEntity>,
        emptyMessage: String = "No playable tracks available."
    ) {
        if (tracks.isEmpty()) {
            showMessage(emptyMessage)
            return
        }
        when (action) {
            PlayShuffleFabAction.PLAY -> {
                container.playerConnection.playTracks(tracks, 0, shuffle = false)
            }
            PlayShuffleFabAction.SHUFFLE -> {
                container.playerConnection.playTracks(tracks.shuffled(), 0, shuffle = true)
            }
            PlayShuffleFabAction.PLAY_NEXT -> {
                container.playerConnection.addPlayNext(tracks)
                showMessage("Queued ${tracks.size} track(s) next.")
            }
            PlayShuffleFabAction.ADD_TO_QUEUE -> {
                container.playerConnection.addToEnd(tracks)
                showMessage("Added ${tracks.size} track(s) to queue.")
            }
            PlayShuffleFabAction.HIDDEN -> Unit
        }
    }

    fun setDeveloperDemoMode(enabled: Boolean) {
        if (_demoModeUiState.value.isLoading) return
        if (enabled) {
            fetchAndApplyDemoLibrary(isRefresh = false)
        } else {
            clearDemoLibraryAndRestoreLocal()
        }
    }

    fun refreshDemoLibraryFromItunes() {
        if (_demoModeUiState.value.isLoading) return
        fetchAndApplyDemoLibrary(isRefresh = true)
    }

    private fun fetchAndApplyDemoLibrary(isRefresh: Boolean) {
        viewModelScope.launch {
            _demoModeUiState.value = _demoModeUiState.value.copy(
                isLoading = true,
                errorText = null,
                statusText = "Fetching random music catalog from iTunes Search API..."
            )
            val result = withContext(Dispatchers.IO) {
                container.metadataRepository.fetchRandomDemoLibraryFromItunes(
                    batchCount = 6,
                    perQueryLimit = 30
                )
            }
            result.onSuccess { fetchedTracks ->
                val curSettings = container.settingsRepository.currentSettings()
                val hadRealPlayback = playbackState.value.currentTrack != null &&
                    playbackState.value.currentTrack?.isDemoTrack() != true
                container.playerConnection.clearDemoPlaybackStateIfActive()
                if (hadRealPlayback || !isRefresh) {
                    container.playerConnection.clearQueue()
                }
                val savedUnavailableIds = withContext(Dispatchers.IO) {
                    val preservedUnavailable = if (curSettings.developerDemoModeEnabled) {
                        curSettings.developerDemoSavedUnavailableIds
                    } else {
                        db.trackDao().getUnavailableNonDemoTrackIds().toSet()
                    }
                    db.trackDao().activateDemoTracks(fetchedTracks)
                    preservedUnavailable
                }
                container.settingsRepository.updateSettings {
                    it.copy(
                        developerDemoModeEnabled = true,
                        developerDemoSavedUnavailableIds = savedUnavailableIds
                    )
                }
                container.playerConnection.notifyServiceSettingsChanged()
                _demoModeUiState.value = DemoModeUiState(
                    isLoading = false,
                    statusText = "Loaded ${fetchedTracks.size} random iTunes metadata tracks (metadata only).",
                    errorText = null,
                    demoTrackCount = fetchedTracks.size
                )
                showMessage("Demo Mode active: loaded ${fetchedTracks.size} iTunes tracks.")
            }.onFailure { err ->
                val msg = err.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Failed to fetch random catalog from iTunes API."
                _demoModeUiState.value = _demoModeUiState.value.copy(
                    isLoading = false,
                    statusText = "iTunes demo catalog fetch failed.",
                    errorText = msg
                )
                showMessage("Demo Mode error: $msg")
            }
        }
    }

    fun clearDemoLibraryAndRestoreLocal() {
        if (_demoModeUiState.value.isLoading) return
        viewModelScope.launch {
            _demoModeUiState.value = _demoModeUiState.value.copy(
                isLoading = true,
                errorText = null,
                statusText = "Clearing demo catalog and restoring local library..."
            )
            val isDemoActiveInPlayer = playbackState.value.currentTrack?.isDemoTrack() == true
            container.playerConnection.clearDemoPlaybackStateIfActive()
            if (isDemoActiveInPlayer) {
                container.playerConnection.clearQueue()
            }
            val curSettings = container.settingsRepository.currentSettings()
            withContext(Dispatchers.IO) {
                db.trackDao().deactivateDemoTracks(curSettings.developerDemoSavedUnavailableIds)
                if (isDemoActiveInPlayer) {
                    db.queueDao().clearQueue()
                }
            }
            container.settingsRepository.updateSettings {
                it.copy(
                    developerDemoModeEnabled = false,
                    developerDemoSavedUnavailableIds = emptySet()
                )
            }
            container.playerConnection.notifyServiceSettingsChanged()
            _demoModeUiState.value = DemoModeUiState(
                isLoading = false,
                statusText = "Demo Mode off — local library restored.",
                errorText = null,
                demoTrackCount = 0
            )
            showMessage("Demo Mode disabled and local library restored.")
        }
    }

    fun updateDeveloperOverrideSettings(transform: (AppSettingsSnapshot) -> AppSettingsSnapshot) {
        viewModelScope.launch {
            container.settingsRepository.updateSettings(transform)
            container.playerConnection.notifyServiceSettingsChanged()
        }
    }

    fun resetDeveloperRuntimeThrottle() {
        AdaptivePerformanceMonitor.resetRuntimeThrottle()
        showMessage("Reset runtime frame-drop throttle.")
    }

    fun clearDeveloperArtworkAndSearchCaches() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                container.database.customizationAndCacheDao().clearMetadataCache()
            }
            clearSearchHistory()
            TextNormalizer.clearCaches()
            (getApplication<Application>() as? com.example.CadenceApplication)?.clearImageMemoryCaches() ?: run {
                ArtworkBitmapMemoryCache.clear()
                NoEmbeddedArtUriCache.clearAll()
                FailedArtworkUriCache.clearAll()
                ArtworkRevisionRegistry.bump(null, null)
            }
            showMessage("Cleared artwork, metadata, and search caches.")
        }
    }

    fun clearPlaybackDiagnosticsLog() {
        container.playbackDiagnostics.clearAll()
        showMessage("Cleared playback diagnostic logs.")
    }

    fun resetDeveloperOverridesToDefault() {
        viewModelScope.launch {
            container.settingsRepository.updateSettings {
                it.copy(
                    developerUnlockAllLowModeFeatures = false,
                    developerForceEnableVocalRemover = false,
                    developerForceFullGraphics = false,
                    developerForceHighResArtwork = false,
                    developerRemoveLowModeLimits = false,
                    developerSimulateLowEndDevice = false
                )
            }
            AdaptivePerformanceMonitor.resetRuntimeThrottle()
            container.playerConnection.notifyServiceSettingsChanged()
            showMessage("Reset all developer overrides to defaults.")
        }
    }

    fun resetAllSettingsCleanly() {
        viewModelScope.launch {
            val curSettings = container.settingsRepository.currentSettings()
            if (curSettings.developerDemoModeEnabled || playbackState.value.currentTrack?.isDemoTrack() == true) {
                container.playerConnection.clearDemoPlaybackStateIfActive()
                container.playerConnection.clearQueue()
                withContext(Dispatchers.IO) {
                    db.trackDao().deactivateDemoTracks(curSettings.developerDemoSavedUnavailableIds)
                    db.queueDao().clearQueue()
                }
                _demoModeUiState.value = DemoModeUiState()
            }
            container.settingsRepository.resetAllSettings()
            container.playerConnection.notifyServiceSettingsChanged()
            showMessage("All settings reset to defaults.")
        }
    }

    fun openAppUpdateDialog(triggerCheckIfIdle: Boolean = true) {
        _showAppUpdateDialog.value = true
        if (triggerCheckIfIdle && githubUpdateState.value is GitHubUpdateState.Idle) {
            checkForGitHubUpdates(userInitiated = true)
        }
    }

    fun dismissAppUpdateDialog() {
        _showAppUpdateDialog.value = false
        val current = githubUpdateState.value
        if (current is GitHubUpdateState.UpdateAvailable) {
            _dismissedUpdateTag.value = current.release.tagName
        } else if (current is GitHubUpdateState.ReadyToInstall) {
            _dismissedUpdateTag.value = current.release.tagName
        } else if (current is GitHubUpdateState.PermissionRequired) {
            _dismissedUpdateTag.value = current.release.tagName
        }
    }

    fun checkForGitHubUpdates(userInitiated: Boolean = true) {
        if (!userInitiated) {
            if (autoUpdateCheckStarted) return
            autoUpdateCheckStarted = true
            val cur = settings.value
            if (!cur.autoCheckGitHubUpdates || !cur.networkLookupsEnabled || cur.developerDemoModeEnabled) {
                return
            }
        }
        val activeState = githubUpdateState.value
        if (activeState is GitHubUpdateState.Downloading || activeState is GitHubUpdateState.Checking) {
            return
        }
        githubUpdateJob?.cancel()
        githubUpdateJob = viewModelScope.launch {
            val next = container.githubUpdateManager.checkForUpdates()
            if (userInitiated) {
                when (next) {
                    is GitHubUpdateState.UpToDate -> showMessage("Cadence v${next.currentVersion} is up to date.")
                    is GitHubUpdateState.UpdateAvailable -> showMessage("Update available: ${next.release.tagName}")
                    is GitHubUpdateState.Error -> showMessage(next.message)
                    else -> Unit
                }
            } else if (next is GitHubUpdateState.UpdateAvailable && _dismissedUpdateTag.value != next.release.tagName) {
                _showAppUpdateDialog.value = true
            }
        }
    }

    fun downloadGitHubUpdate(release: GitHubReleaseInfo) {
        if (githubUpdateState.value is GitHubUpdateState.Downloading) return
        githubUpdateJob?.cancel()
        githubUpdateJob = viewModelScope.launch {
            val next = container.githubUpdateManager.downloadUpdate(release)
            when (next) {
                is GitHubUpdateState.ReadyToInstall -> {
                    showMessage("Update ${next.release.tagName} downloaded and ready to install.")
                }
                is GitHubUpdateState.PermissionRequired -> {
                    showMessage("Allow 'Install unknown apps' to finish updating.")
                }
                is GitHubUpdateState.Error -> {
                    showMessage(next.message)
                }
                else -> Unit
            }
        }
    }

    fun cancelGitHubUpdateDownload() {
        val current = githubUpdateState.value
        githubUpdateJob?.cancel()
        githubUpdateJob = null
        if (current is GitHubUpdateState.Downloading) {
            container.githubUpdateManager.cancelDownload(current.release)
            showMessage("Update download cancelled.")
        }
    }

    fun refreshGitHubInstallPermission() {
        container.githubUpdateManager.refreshInstallPermissionState()
    }
}

internal fun computePrimaryArtistStats(
    tracks: List<TrackEntity>,
    artistList: List<ArtistSummary>,
    splitArtistNames: Boolean
): List<InsightArtistStat> {
    val artistArtLookup = artistList.associate {
        (TextNormalizer.normalizeForSearch(it.artist).ifEmpty { it.artist.lowercase() }) to it.artworkUri
    }
    class MutableArtStat(val name: String, var listenMs: Long = 0L, var plays: Int = 0, var tracks: Int = 0)
    val byNorm = linkedMapOf<String, MutableArtStat>()
    tracks.forEach { tr ->
        val primaryName = TextNormalizer.extractPrimaryArtist(tr.artist, splitArtistNames)
        if (primaryName.isNotBlank() && !primaryName.equals("Unknown Artist", true)) {
            val key = TextNormalizer.normalizeForSearch(primaryName).ifEmpty { primaryName.lowercase() }
            val stat = byNorm.getOrPut(key) { MutableArtStat(primaryName) }
            stat.listenMs += tr.totalListenMs
            stat.plays += tr.playCount
            stat.tracks += 1
        }
    }
    val rankedArtists = byNorm.entries
        .map { (k, st) ->
            InsightArtistStat(
                name = st.name,
                listenMs = st.listenMs,
                plays = st.plays,
                trackCount = st.tracks,
                artworkUri = artistArtLookup[k]
            )
        }
        .sortedWith(
            compareByDescending<InsightArtistStat> { it.listenMs }
                .thenByDescending { it.plays }
                .thenByDescending { it.trackCount }
        )
    return if (rankedArtists.isNotEmpty()) {
        rankedArtists
    } else {
        artistList
            .sortedByDescending { it.trackCount }
            .map { InsightArtistStat(it.artist, 0L, 0, it.trackCount, it.artworkUri) }
    }
}

private data class TrackDupTupleKey(
    val title: String,
    val artist: String,
    val durationBucket: Long
)

internal fun detectDuplicateTrackGroups(
    tracks: List<TrackEntity>,
    strictExactOnly: Boolean = false
): List<DuplicateTrackGroup> {
    if (tracks.size < 2) return emptyList()
    val buckets = linkedMapOf<String, MutableList<TrackEntity>>()
    val reasons = hashMapOf<String, String>()

    fun qualityScore(t: TrackEntity): Long {
        val fmt = t.format.uppercase()
        val formatBonus = when {
            fmt in LOSSLESS_DUP_FORMATS -> 5000L
            fmt in AAC_OPUS_DUP_FORMATS -> 1200L
            else -> 800L
        }
        val artBonus = if (t.hasEmbeddedArtwork || t.artworkUri != null) 180L else 0L
        val lyrBonus = if (t.hasLyrics) 90L else 0L
        val playBonus = t.playCount.coerceAtMost(12) * 20L
        return formatBonus + t.bitrateKbps + (t.sampleRateHz / 100L) + artBonus + lyrBonus + playBonus
    }

    if (strictExactOnly) {
        val seenSize = HashMap<Long, TrackEntity>(tracks.size)
        val exactMulti = HashMap<String, MutableList<TrackEntity>>()
        for (i in 0 until tracks.size) {
            val t = tracks[i]
            if (t.fileSizeBytes > 0L && t.durationMs > 0L) {
                val prev = seenSize.putIfAbsent(t.fileSizeBytes, t)
                if (prev != null) {
                    val key = "exact:${t.fileSizeBytes}:${t.durationMs / 1000L}"
                    val list = exactMulti.getOrPut(key) {
                        ArrayList<TrackEntity>(2).also { arr ->
                            if (prev.durationMs / 1000L == t.durationMs / 1000L) arr.add(prev)
                        }
                    }
                    list.add(t)
                    if (key !in reasons) {
                        reasons[key] = "Identical file size (${TextNormalizer.formatFileSize(t.fileSizeBytes)}) & duration"
                    }
                }
            }
        }
        for ((k, list) in exactMulti) {
            if (list.size > 1) buckets[k] = list
        }
    } else {
        // Group by fileSizeBytes first without allocating ArrayList unless a collision occurs
        val firstBySize = HashMap<Long, TrackEntity>(tracks.size)
        val multiBySize = HashMap<Long, ArrayList<TrackEntity>>()
        for (i in 0 until tracks.size) {
            val t = tracks[i]
            if (t.fileSizeBytes > 0L && t.durationMs > 0L) {
                val first = firstBySize.putIfAbsent(t.fileSizeBytes, t)
                if (first != null) {
                    multiBySize.getOrPut(t.fileSizeBytes) {
                        ArrayList<TrackEntity>(2).apply { add(first) }
                    }.add(t)
                }
            }
        }
        val exactNeighborIds = HashSet<Long>()
        for (sameSize in multiBySize.values) {
            if (sameSize.size == 2) {
                if (abs(sameSize[0].durationMs - sameSize[1].durationMs) < 1200L) {
                    exactNeighborIds.add(sameSize[0].id)
                    exactNeighborIds.add(sameSize[1].id)
                }
            } else {
                sameSize.sortBy { it.durationMs }
                for (i in 0 until sameSize.size) {
                    val dur = sameSize[i].durationMs
                    val prevMatch = i > 0 && (dur - sameSize[i - 1].durationMs) < 1200L
                    val nextMatch = i + 1 < sameSize.size && (sameSize[i + 1].durationMs - dur) < 1200L
                    if (prevMatch || nextMatch) {
                        exactNeighborIds.add(sameSize[i].id)
                    }
                }
            }
        }

        val firstByTag = HashMap<TrackDupTupleKey, TrackEntity>(tracks.size)
        val multiByTag = linkedMapOf<TrackDupTupleKey, ArrayList<TrackEntity>>()
        var prevRawArtist: String? = null
        var prevNormArtist = ""
        for (i in 0 until tracks.size) {
            val t = tracks[i]
            if (t.id in exactNeighborIds) {
                val exactKey = "exact:${t.fileSizeBytes}:${t.durationMs / 1000L}"
                reasons.putIfAbsent(exactKey, "Exact size & duration match")
                buckets.getOrPut(exactKey) { ArrayList(2) }.add(t)
            } else {
                val normTitle = TextNormalizer.normalizeForSearch(t.title)
                if (normTitle.isNotEmpty()) {
                    val normArtist = if (t.artist == prevRawArtist) {
                        prevNormArtist
                    } else {
                        prevRawArtist = t.artist
                        TextNormalizer.normalizeForSearch(t.artist).also { prevNormArtist = it }
                    }
                    val durBucket = t.durationMs / 3000L
                    val tupleKey = TrackDupTupleKey(normTitle, normArtist, durBucket)
                    val first = firstByTag.putIfAbsent(tupleKey, t)
                    if (first != null) {
                        multiByTag.getOrPut(tupleKey) {
                            ArrayList<TrackEntity>(2).apply { add(first) }
                        }.add(t)
                    }
                }
            }
        }
        for ((tupleKey, list) in multiByTag) {
            val fuzzyKey = "tag:${tupleKey.title}::${tupleKey.artist}::${tupleKey.durationBucket}"
            reasons[fuzzyKey] = "Same title, artist & duration"
            buckets[fuzzyKey] = list
        }
    }

    val out = ArrayList<DuplicateTrackGroup>()
    for ((key, list) in buckets) {
        if (list.size > 1) {
            val sorted = list.sortedByDescending { qualityScore(it) }
            out.add(
                DuplicateTrackGroup(
                    groupKey = key,
                    matchReason = reasons[key] ?: "Duplicate candidate",
                    tracks = sorted,
                    recommendedKeepId = sorted.first().id
                )
            )
        }
    }
    out.sortByDescending { grp -> grp.tracks.sumOf { it.fileSizeBytes } }
    return out
}

private fun asciiTrimLowerKey(raw: String): String {
    val len = raw.length
    if (len == 0) return ""
    var s = 0
    while (s < len && raw[s] <= ' ') s++
    if (s == len) return ""
    var e = len - 1
    while (e > s && raw[e] <= ' ') e--
    var allAsciiLower = s == 0 && e == len - 1
    var allAscii = true
    for (i in s..e) {
        val ch = raw[i]
        if (ch.code >= 128) {
            allAscii = false
            break
        }
        if (ch in 'A'..'Z') allAsciiLower = false
    }
    if (allAscii) {
        if (allAsciiLower) return raw
        val buf = CharArray(e - s + 1)
        for (i in s..e) {
            val ch = raw[i]
            buf[i - s] = if (ch in 'A'..'Z') (ch.code + 32).toChar() else ch
        }
        return String(buf)
    }
    return raw.substring(s, e + 1).lowercase()
}

private inline fun <T> topKInsertDesc(
    items: ArrayList<T>,
    scores: DoubleArray,
    limit: Int,
    item: T,
    score: Double
) {
    val sz = items.size
    if (sz == limit && score <= scores[sz - 1]) return
    var pos = sz
    while (pos > 0 && scores[pos - 1] < score) {
        pos--
    }
    if (pos >= limit) return
    val moveEnd = if (sz < limit) sz else limit - 1
    for (j in moveEnd downTo pos + 1) {
        scores[j] = scores[j - 1]
    }
    scores[pos] = score
    items.add(pos, item)
    if (items.size > limit) items.removeAt(limit)
}

private inline fun <T> topKInsertLongDesc(
    items: ArrayList<T>,
    scores: LongArray,
    limit: Int,
    item: T,
    score: Long
) {
    val sz = items.size
    if (sz == limit && score <= scores[sz - 1]) return
    var pos = sz
    while (pos > 0 && scores[pos - 1] < score) {
        pos--
    }
    if (pos >= limit) return
    val moveEnd = if (sz < limit) sz else limit - 1
    for (j in moveEnd downTo pos + 1) {
        scores[j] = scores[j - 1]
    }
    scores[pos] = score
    items.add(pos, item)
    if (items.size > limit) items.removeAt(limit)
}

private fun topIndicesByScore(
    indices: IntArray,
    count: Int,
    scores: DoubleArray,
    limit: Int
): List<Int> {
    if (count == 0) return emptyList()
    val k = minOf(limit, count)
    val bestIdx = IntArray(k)
    val bestScores = DoubleArray(k)
    var filled = 0
    for (i in 0 until count) {
        val idx = indices[i]
        val s = scores[idx]
        if (filled == k && s <= bestScores[filled - 1]) continue
        var pos = filled
        while (pos > 0 && bestScores[pos - 1] < s) {
            pos--
        }
        if (pos >= k) continue
        val end = if (filled < k) filled else k - 1
        for (j in end downTo pos + 1) {
            bestScores[j] = bestScores[j - 1]
            bestIdx[j] = bestIdx[j - 1]
        }
        bestScores[pos] = s
        bestIdx[pos] = idx
        if (filled < k) filled++
    }
    return List(filled) { bestIdx[it] }
}

private fun isLosslessTrackFast(t: TrackEntity): Boolean {
    if (t.bitDepth >= 24) return true
    val fmt = t.format
    return when (fmt.length) {
        3 -> fmt.equals("WAV", ignoreCase = true) || fmt.equals("APE", ignoreCase = true)
        4 -> fmt.equals("FLAC", ignoreCase = true) || fmt.equals("ALAC", ignoreCase = true) || fmt.equals("AIFF", ignoreCase = true)
        else -> fmt.trim().uppercase() in LOSSLESS_FORMATS
    }
}

internal fun aggregateArtistsCore(
    tracks: List<TrackEntity>,
    skipIfBlank: Boolean = false,
    splitEnabled: Boolean = true,
    fieldSelector: (TrackEntity) -> String
): List<ArtistSummary> {
    if (tracks.isEmpty()) return emptyList()
    class AlbumPickAcc(
        var score: Int = 0,
        var hasArt: Boolean = false,
        var firstArtUri: String? = null,
        var embeddedContentUri: String? = null,
        var firstContentUri: String? = null
    )
    class Accum(
        var displayName: String,
        var trackCount: Int = 0,
        val albums: HashSet<String> = HashSet(4),
        val albumStats: HashMap<String, AlbumPickAcc> = HashMap(4),
        var fallbackArtUri: String? = null,
        var fallbackEmbeddedUri: String? = null,
        var fallbackContentUri: String? = null
    )
    val map = HashMap<String, Accum>(minOf(tracks.size, 512))
    var lastRawAlbum = ""
    var lastAlbumKey = ""
    for (i in 0 until tracks.size) {
        val track = tracks[i]
        val raw = fieldSelector(track)
        if (skipIfBlank && raw.isBlank()) continue
        val names = TextNormalizer.splitArtistNamesIfEnabled(raw, splitEnabled).ifEmpty {
            if (skipIfBlank) emptyList() else listOf("Unknown Artist")
        }
        val rawAlbum = track.album
        val albumKey = if (rawAlbum == lastRawAlbum) {
            lastAlbumKey
        } else {
            lastRawAlbum = rawAlbum
            asciiTrimLowerKey(rawAlbum).also { lastAlbumKey = it }
        }
        val rawArt = track.artworkUri
        val nonBlankArt = if (rawArt.isNullOrBlank()) null else rawArt
        val trackHasArt = nonBlankArt != null || track.hasEmbeddedArtwork
        val trackScore = track.playCount * 10 + 1
        for (nIdx in 0 until names.size) {
            val name = names[nIdx]
            val key = TextNormalizer.normalizeForSearch(name).ifEmpty { asciiTrimLowerKey(name) }
            var acc = map[key]
            if (acc == null) {
                acc = Accum(displayName = name)
                map[key] = acc
            } else if (acc.displayName.all { it.isLowerCase() } && name.any { it.isUpperCase() }) {
                acc.displayName = name
            }
            acc.trackCount++
            if (rawAlbum.isNotBlank()) acc.albums.add(rawAlbum)
            if (acc.fallbackArtUri == null && nonBlankArt != null) acc.fallbackArtUri = nonBlankArt
            if (acc.fallbackEmbeddedUri == null && track.hasEmbeddedArtwork) acc.fallbackEmbeddedUri = track.contentUri
            if (acc.fallbackContentUri == null) acc.fallbackContentUri = track.contentUri

            var alb = acc.albumStats[albumKey]
            if (alb == null) {
                alb = AlbumPickAcc()
                acc.albumStats[albumKey] = alb
            }
            alb.score += trackScore
            if (trackHasArt) alb.hasArt = true
            if (alb.firstArtUri == null && nonBlankArt != null) alb.firstArtUri = nonBlankArt
            if (alb.embeddedContentUri == null && track.hasEmbeddedArtwork) alb.embeddedContentUri = track.contentUri
            if (alb.firstContentUri == null) alb.firstContentUri = track.contentUri
        }
    }
    val out = ArrayList<ArtistSummary>(map.size)
    for (acc in map.values) {
        var bestAlbum: AlbumPickAcc? = null
        var bestRank = Int.MIN_VALUE
        for (alb in acc.albumStats.values) {
            val rank = (if (alb.hasArt) 10_000 else 0) + alb.score
            if (rank > bestRank) {
                bestRank = rank
                bestAlbum = alb
            }
        }
        val bestArtUri = bestAlbum?.firstArtUri ?: acc.fallbackArtUri
        val bestFallbackUri = bestAlbum?.embeddedContentUri
            ?: bestAlbum?.firstContentUri
            ?: acc.fallbackEmbeddedUri
            ?: acc.fallbackContentUri

        out.add(
            ArtistSummary(
                artist = acc.displayName,
                trackCount = acc.trackCount,
                albumCount = acc.albums.size.coerceAtLeast(1),
                artworkUri = bestArtUri,
                fallbackContentUri = bestFallbackUri
            )
        )
    }
    out.sortWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.artist })
    return out
}

internal fun groupTracksToAlbumSummariesCore(
    tracks: List<TrackEntity>,
    groupByAlbumArtist: Boolean = true,
    mergeIgnoreCase: Boolean = true
): List<AlbumSummary> {
    if (tracks.isEmpty()) return emptyList()
    class AlbumAcc(
        val album: String,
        val albumArtist: String,
        var albumId: Long,
        var artworkUri: String?,
        var trackCount: Int,
        var totalDurationMs: Long,
        var year: Int,
        var embeddedContentUri: String?,
        val firstContentUri: String
    )
    val map = HashMap<String, AlbumAcc>(minOf(tracks.size / 3 + 16, 1024))
    for (i in 0 until tracks.size) {
        val t = tracks[i]
        val rawArtist = if (groupByAlbumArtist) t.albumArtist.ifBlank { t.artist } else t.artist
        val albumKey = if (mergeIgnoreCase) asciiTrimLowerKey(t.album) else t.album.trim()
        val artistKey = if (mergeIgnoreCase) asciiTrimLowerKey(rawArtist) else rawArtist.trim()
        val combinedKey = "$albumKey\u0000$artistKey"
        val rawArt = t.artworkUri
        val nonBlankArt = if (rawArt.isNullOrBlank()) null else rawArt
        val acc = map[combinedKey]
        if (acc == null) {
            map[combinedKey] = AlbumAcc(
                album = t.album,
                albumArtist = rawArtist,
                albumId = t.albumId,
                artworkUri = nonBlankArt,
                trackCount = 1,
                totalDurationMs = t.durationMs,
                year = t.year,
                embeddedContentUri = if (t.hasEmbeddedArtwork) t.contentUri else null,
                firstContentUri = t.contentUri
            )
        } else {
            acc.trackCount++
            acc.totalDurationMs += t.durationMs
            if (t.albumId > acc.albumId) acc.albumId = t.albumId
            if (t.year > acc.year) acc.year = t.year
            if (acc.artworkUri == null && nonBlankArt != null) acc.artworkUri = nonBlankArt
            if (acc.embeddedContentUri == null && t.hasEmbeddedArtwork) acc.embeddedContentUri = t.contentUri
        }
    }
    val out = ArrayList<AlbumSummary>(map.size)
    for (acc in map.values) {
        out.add(
            AlbumSummary(
                album = acc.album,
                albumArtist = acc.albumArtist,
                albumId = acc.albumId,
                artworkUri = acc.artworkUri,
                trackCount = acc.trackCount,
                totalDurationMs = acc.totalDurationMs,
                year = acc.year,
                fallbackContentUri = acc.embeddedContentUri ?: acc.firstContentUri
            )
        )
    }
    out.sortWith(
        compareByDescending<AlbumSummary> { it.year }
            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.album }
    )
    return out
}

internal fun computePersonalizedMixesCore(
    tracks: List<TrackEntity>,
    ratingMode: RatingSystemMode
): List<GeneratedSmartMix> {
    val n = tracks.size
    if (n == 0) return emptyList()
    val isStars = ratingMode == RatingSystemMode.STARS
    val scores = DoubleArray(n)

    // Bounded Top-K buffers (eliminates sorting 4,000 tracks)
    val heavyIdx = ArrayList<Int>(26)
    val heavyScores = DoubleArray(25)
    val losslessIdx = ArrayList<Int>(26)
    val losslessScores = DoubleArray(25)
    val quickIdx = ArrayList<Int>(21)
    val quickScores = DoubleArray(20)
    val rediscoverIdx = ArrayList<Int>(21)
    val rediscoverScores = DoubleArray(20)
    val chillVibeIdx = ArrayList<Int>(26)
    val chillVibeScores = DoubleArray(25)
    val energyVibeIdx = ArrayList<Int>(26)
    val energyVibeScores = DoubleArray(25)
    val feelGoodVibeIdx = ArrayList<Int>(26)
    val feelGoodVibeScores = DoubleArray(25)

    class GroupIdxBucket(val name: String) {
        var weight: Long = 0L
        var ids = IntArray(8)
        var size = 0
        var seen: HashSet<Long>? = null
        fun addIdx(trackId: Long, idx: Int, w: Long, dedup: Boolean) {
            if (dedup) {
                val s = seen ?: HashSet<Long>(8).also { seen = it }
                if (!s.add(trackId)) return
            }
            if (size == ids.size) ids = ids.copyOf(ids.size * 2)
            ids[size++] = idx
            weight += w
        }
    }

    val artistBuckets = HashMap<String, GroupIdxBucket>(128)
    val genreBuckets = HashMap<String, GroupIdxBucket>(32)
    // Fixed decades 1950..2030 -> indices 0..8
    val decadeBuckets = Array<GroupIdxBucket?>(9) { null }

    for (i in 0 until n) {
        val tr = tracks[i]
        val dur = if (tr.durationMs > 1L) tr.durationMs.toDouble() else 1.0
        val approxPlays = (tr.playCount + tr.skipCount).coerceAtLeast(1)
        val rawCompletion = tr.totalListenMs.toDouble() / (dur * approxPlays)
        val completion = if (rawCompletion < 0.0) 0.0 else if (rawCompletion > 1.5) 1.5 else rawCompletion
        val favBonus = if (isStars) tr.rating * 2.5 else if (tr.isFavorite) 6.0 else 0.0
        val s = (tr.playCount * 4.0) + (completion * 4.0) + favBonus - (tr.skipCount * 2.0)
        scores[i] = s

        topKInsertDesc(heavyIdx, heavyScores, 25, i, s)

        val primaryArtist = TextNormalizer.extractPrimaryArtist(tr.artist, splitEnabled = true)
        if (primaryArtist.isNotBlank() && !primaryArtist.equals("Unknown Artist", ignoreCase = true)) {
            val normKey = TextNormalizer.normalizeForSearch(primaryArtist).ifEmpty { asciiTrimLowerKey(primaryArtist) }
            val b = artistBuckets.getOrPut(normKey) { GroupIdxBucket(primaryArtist) }
            val aw = tr.playCount * 5L + (tr.totalListenMs / 15_000L) + tr.rating * 2L + (if (tr.isFavorite) 3L else 0L) + 1L
            b.addIdx(tr.id, i, aw, dedup = true)
        }

        val genreTrim = tr.genre.trim()
        if (genreTrim.isNotEmpty() && !genreTrim.equals("Unknown Genre", ignoreCase = true)) {
            val gb = genreBuckets.getOrPut(genreTrim) { GroupIdxBucket(genreTrim) }
            gb.addIdx(tr.id, i, tr.playCount * 3L + 1L, dedup = false)
        }

        if (tr.year in 1950..2035) {
            val dSlot = (tr.year - 1950) / 10
            val decade = (tr.year / 10) * 10
            val db = decadeBuckets[dSlot] ?: GroupIdxBucket(decade.toString()).also { decadeBuckets[dSlot] = it }
            db.addIdx(tr.id, i, tr.playCount * 2L + 1L, dedup = false)
        }

        if (isLosslessTrackFast(tr)) {
            topKInsertDesc(losslessIdx, losslessScores, 25, i, s)
        }
        if (tr.durationMs in 20_000L..210_000L) {
            topKInsertDesc(quickIdx, quickScores, 20, i, s)
        }
        if (tr.playCount == 0 || (tr.skipCount == 0 && tr.lastPlayedAt > 0L)) {
            val rPri = if (isStars) tr.rating.toDouble() else if (tr.isFavorite) 5.0 else 0.0
            val compScore = (rPri * 1_000_000_000_000.0) - (tr.playCount * 1_000_000_000.0) + (tr.dateAddedSec / 1_000.0)
            topKInsertDesc(rediscoverIdx, rediscoverScores, 20, i, compScore)
        }

        val vibe = VibeAnalyzer.analyze(tr)
        val dChE = (vibe.energy - 0.28).toDouble()
        val chillFit = (vibe.nocturnal * 54.0) + (kotlin.math.exp(-(dChE * dChE) / 0.09) * 30.0) +
            (if (vibe.keyInfo?.isMinor == true) 14.0 else 0.0) + favBonus * 0.6
        if (vibe.nocturnal >= 0.54f && vibe.energy <= 0.68f || vibe.primaryVibe == VibeCategory.NOCTURNAL_CHILL) {
            topKInsertDesc(chillVibeIdx, chillVibeScores, 25, i, chillFit)
        }
        val energyFit = (vibe.energy * 60.0) + (vibe.groove * 24.0) +
            (if (vibe.effectiveBpm >= 118) 14.0 else 0.0) + favBonus * 0.6
        if ((vibe.energy >= 0.60f && vibe.nocturnal <= 0.62f) || vibe.primaryVibe == VibeCategory.HIGH_ENERGY) {
            topKInsertDesc(energyVibeIdx, energyVibeScores, 25, i, energyFit)
        }
        val dFgE = (vibe.energy - 0.68).toDouble()
        val feelGoodFit = (vibe.valence * 54.0) + (vibe.groove * 26.0) +
            (kotlin.math.exp(-(dFgE * dFgE) / 0.11) * 16.0) +
            (if (vibe.keyInfo != null && !vibe.keyInfo.isMinor) 16.0 else 0.0) + favBonus * 0.6
        if ((vibe.valence >= 0.58f && vibe.energy >= 0.42f) || vibe.primaryVibe == VibeCategory.FEEL_GOOD) {
            topKInsertDesc(feelGoodVibeIdx, feelGoodVibeScores, 25, i, feelGoodFit)
        }
    }

    fun buildMixFromIndices(
        id: String,
        title: String,
        subtitle: String,
        badge: String,
        selectedIndices: List<Int>
    ): GeneratedSmartMix {
        var firstArt: String? = null
        val ids = ArrayList<Long>(selectedIndices.size)
        for (k in 0 until selectedIndices.size) {
            val t = tracks[selectedIndices[k]]
            ids.add(t.id)
            if (firstArt == null && t.artworkUri != null) firstArt = t.artworkUri
        }
        return GeneratedSmartMix(
            id = id,
            title = title,
            subtitle = subtitle,
            badge = badge,
            artworkUri = firstArt,
            fallbackContentUri = tracks[selectedIndices[0]].contentUri,
            trackIds = ids
        )
    }

    val mixes = ArrayList<GeneratedSmartMix>(8)
    if (heavyIdx.isNotEmpty()) {
        mixes += buildMixFromIndices(
            id = "heavy_rotation",
            title = "Heavy Rotation",
            subtitle = "${heavyIdx.size} tracks • Top listens & high completion",
            badge = "FOR YOU",
            selectedIndices = heavyIdx
        )
    }

    // Top 3 artists by total weight
    val topArtists = ArrayList<GroupIdxBucket>(4)
    val topArtistW = LongArray(3)
    for (b in artistBuckets.values) {
        if (b.size >= 2) topKInsertLongDesc(topArtists, topArtistW, 3, b, b.weight)
    }
    for (k in 0 until topArtists.size) {
        val b = topArtists[k]
        val picked = topIndicesByScore(b.ids, b.size, scores, 25)
        val slug = b.name.lowercase().replace(SLUG_REGEX, "_").take(24)
        mixes += buildMixFromIndices(
            id = "artist_mix_$slug",
            title = "${b.name} Essentials",
            subtitle = "${picked.size} tracks • Artist focus",
            badge = "ARTIST MIX",
            selectedIndices = picked
        )
    }

    // Top 2 genres by weight
    val topGenres = ArrayList<GroupIdxBucket>(3)
    val topGenreW = LongArray(2)
    for (b in genreBuckets.values) {
        if (b.size >= 2) topKInsertLongDesc(topGenres, topGenreW, 2, b, b.weight)
    }
    for (k in 0 until topGenres.size) {
        val b = topGenres[k]
        val picked = topIndicesByScore(b.ids, b.size, scores, 25)
        val slug = b.name.lowercase().replace(SLUG_REGEX, "_").take(24)
        mixes += buildMixFromIndices(
            id = "genre_$slug",
            title = "${b.name} Station",
            subtitle = "${picked.size} tracks • Genre rotation",
            badge = "GENRE",
            selectedIndices = picked
        )
    }

    // Top 1 decade by weight
    var topDecade: GroupIdxBucket? = null
    for (dSlot in 0 until decadeBuckets.size) {
        val b = decadeBuckets[dSlot] ?: continue
        if (b.size >= 3 && (topDecade == null || b.weight > topDecade.weight)) {
            topDecade = b
        }
    }
    if (topDecade != null) {
        val picked = topIndicesByScore(topDecade.ids, topDecade.size, scores, 25)
        mixes += buildMixFromIndices(
            id = "decade_${topDecade.name}s",
            title = "${topDecade.name}s Throwback",
            subtitle = "${picked.size} tracks • Era favorites",
            badge = "${topDecade.name}s",
            selectedIndices = picked
        )
    }

    if (losslessIdx.size >= 2) {
        mixes += buildMixFromIndices(
            id = "audiophile_lossless",
            title = "Lossless Session",
            subtitle = "${losslessIdx.size} tracks • Hi-Res & Studio quality",
            badge = "HI-RES",
            selectedIndices = losslessIdx
        )
    }
    if (quickIdx.size >= 3) {
        mixes += buildMixFromIndices(
            id = "quick_gems",
            title = "Quick Hits",
            subtitle = "${quickIdx.size} tracks • Under 3.5 min",
            badge = "FAST MIX",
            selectedIndices = quickIdx
        )
    }
    if (rediscoverIdx.isNotEmpty()) {
        mixes += buildMixFromIndices(
            id = "rediscover_gems",
            title = "Rediscover Gems",
            subtitle = "${rediscoverIdx.size} tracks • Rarely played & top picks",
            badge = "REDISCOVER",
            selectedIndices = rediscoverIdx
        )
    }
    if (chillVibeIdx.size >= 3) {
        mixes += buildMixFromIndices(
            id = "vibe_night_drive",
            title = "Night Drive & Chill",
            subtitle = "${chillVibeIdx.size} tracks • Downtempo BPM, minor keys & chill genres",
            badge = "VIBE",
            selectedIndices = chillVibeIdx
        )
    }
    if (energyVibeIdx.size >= 3) {
        mixes += buildMixFromIndices(
            id = "vibe_high_energy",
            title = "High-Energy Pulse",
            subtitle = "${energyVibeIdx.size} tracks • Fast tempo & energetic genres",
            badge = "BPM MIX",
            selectedIndices = energyVibeIdx
        )
    }
    if (feelGoodVibeIdx.size >= 3) {
        mixes += buildMixFromIndices(
            id = "vibe_feel_good",
            title = "Major Groove & Glow",
            subtitle = "${feelGoodVibeIdx.size} tracks • Bright keys & upbeat rhythm",
            badge = "GROOVE",
            selectedIndices = feelGoodVibeIdx
        )
    }
    return mixes
}

internal fun computeHomeShelvesCore(
    tracks: List<TrackEntity>,
    albumList: List<AlbumSummary>,
    ratingMode: RatingSystemMode
): HomeShelvesState {
    if (tracks.isEmpty()) return HomeShelvesState()
    val isStars = ratingMode == RatingSystemMode.STARS
    val playedAlbumKeys = HashSet<String>(minOf(albumList.size + 16, 512))

    val continueTracks = ArrayList<TrackEntity>(11)
    val continueScores = LongArray(10)
    val recentPlayed = ArrayList<TrackEntity>(16)
    val recentPlayedScores = LongArray(15)
    val recentAdded = ArrayList<TrackEntity>(16)
    val recentAddedScores = LongArray(15)
    val mostPlayed = ArrayList<TrackEntity>(16)
    val mostPlayedScores = LongArray(15)
    val favorites = ArrayList<TrackEntity>(16)
    val favScores = LongArray(15)
    val forgottenGems = ArrayList<TrackEntity>(15)
    val discovery = ArrayList<TrackEntity>(21)
    val discoveryScores = LongArray(20)

    for (i in 0 until tracks.size) {
        val t = tracks[i]
        if (t.playCount > 0) {
            playedAlbumKeys.add(t.album)
            topKInsertLongDesc(mostPlayed, mostPlayedScores, 15, t, t.playCount.toLong())
        }
        if (t.lastPlayedAt > 0L) {
            topKInsertLongDesc(recentPlayed, recentPlayedScores, 15, t, t.lastPlayedAt)
            if (t.lastResumePosMs > 15_000L && t.durationMs > 120_000L) {
                topKInsertLongDesc(continueTracks, continueScores, 10, t, t.lastPlayedAt)
            }
        }
        topKInsertLongDesc(recentAdded, recentAddedScores, 15, t, t.dateAddedSec)

        if (isStars) {
            if (t.rating >= 4) {
                val fScore = (t.rating.toLong() shl 32) + t.playCount.toLong()
                topKInsertLongDesc(favorites, favScores, 15, t, fScore)
            }
        } else if (t.isFavorite && favorites.size < 15) {
            favorites.add(t)
        }

        if (forgottenGems.size < 15 && (t.playCount == 0 || (t.rating >= 4 && t.lastPlayedAt == 0L))) {
            forgottenGems.add(t)
        }

        val dScore = ((t.rating * 3) + (if (t.isFavorite) 4 else 0) + (t.playCount.coerceAtMost(10)) - (t.skipCount * 2)).toLong()
        topKInsertLongDesc(discovery, discoveryScores, 20, t, dScore)
    }

    val unfinished = ArrayList<AlbumSummary>(10)
    for (i in 0 until albumList.size) {
        val a = albumList[i]
        if (a.trackCount > 1 && a.album in playedAlbumKeys) {
            unfinished.add(a)
            if (unfinished.size == 10) break
        }
    }

    return HomeShelvesState(
        continueTracks = continueTracks,
        recentPlayed = recentPlayed,
        recentAdded = recentAdded,
        mostPlayed = mostPlayed,
        favorites = favorites,
        forgottenGems = forgottenGems,
        localDiscoveryMix = discovery,
        unfinishedAlbums = unfinished
    )
}

internal fun computeInsightsSummaryCore(
    tracks: List<TrackEntity>,
    artistList: List<ArtistSummary>,
    albumList: List<AlbumSummary>,
    dailyList: List<DailyListeningSummary>
): InsightsSummaryUiState {
    var totalPlays = 0
    var totalSkips = 0
    var losslessCount = 0
    var pureLosslessFormats = 0
    var mp3Count = 0
    var aacCount = 0
    var otherCount = 0

    class AlbumStatAcc(
        val album: String,
        val albumArtist: String,
        var listenMs: Long = 0L,
        var plays: Int = 0,
        var trackCount: Int = 0,
        var firstArt: String? = null,
        val fallbackUri: String
    )
    class GenreStatAcc(val genre: String, var trackCount: Int = 0, var listenMs: Long = 0L)

    val albumBuckets = HashMap<String, AlbumStatAcc>(minOf(albumList.size + 16, 512))
    val genreBuckets = HashMap<String, GenreStatAcc>(32)

    val topTracks = ArrayList<TrackEntity>(9)
    val topTracksCmp = compareByDescending<TrackEntity> { it.playCount }
        .thenByDescending { it.totalListenMs }
        .thenByDescending { it.rating }
        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }

    for (i in 0 until tracks.size) {
        val t = tracks[i]
        totalPlays += t.playCount
        totalSkips += t.skipCount

        val rawFmt = t.format
        val isMp3 = rawFmt.equals("MP3", ignoreCase = true)
        val isLossless = when (rawFmt.length) {
            3 -> rawFmt.equals("WAV", ignoreCase = true) || rawFmt.equals("APE", ignoreCase = true)
            4 -> rawFmt.equals("FLAC", ignoreCase = true) || rawFmt.equals("ALAC", ignoreCase = true) || rawFmt.equals("AIFF", ignoreCase = true)
            else -> rawFmt.uppercase() in LOSSLESS_FORMATS
        }
        val isAacOpus = !isLossless && !isMp3 && (
            rawFmt.equals("M4A", ignoreCase = true) ||
                rawFmt.equals("AAC", ignoreCase = true) ||
                rawFmt.equals("MP4", ignoreCase = true) ||
                rawFmt.equals("OPUS", ignoreCase = true) ||
                rawFmt.equals("OGG", ignoreCase = true) ||
                rawFmt.uppercase() in AAC_OPUS_FORMATS
            )
        if (isLossless) pureLosslessFormats++
        if (isLossless || t.bitDepth >= 24) losslessCount++
        when {
            isLossless -> Unit
            isMp3 -> mp3Count++
            isAacOpus -> aacCount++
            else -> otherCount++
        }

        if (t.album.isNotBlank() && !t.album.equals("Unknown Album", true)) {
            val aa = t.albumArtist.ifBlank { t.artist }
            val aKey = "${t.album}\u0000$aa"
            var acc = albumBuckets[aKey]
            if (acc == null) {
                acc = AlbumStatAcc(t.album, aa, firstArt = t.artworkUri, fallbackUri = t.contentUri)
                albumBuckets[aKey] = acc
            } else if (acc.firstArt == null && t.artworkUri != null) {
                acc.firstArt = t.artworkUri
            }
            acc.listenMs += t.totalListenMs
            acc.plays += t.playCount
            acc.trackCount++
        }

        val genreTrim = t.genre.trim()
        if (genreTrim.isNotEmpty() && !genreTrim.equals("Unknown Genre", true)) {
            var gAcc = genreBuckets[genreTrim]
            if (gAcc == null) {
                gAcc = GenreStatAcc(genreTrim)
                genreBuckets[genreTrim] = gAcc
            }
            gAcc.trackCount++
            gAcc.listenMs += t.totalListenMs
        }

        // Maintain Top-8 tracks without full O(N log N) sort
        if (topTracks.size < 8 || topTracksCmp.compare(t, topTracks[topTracks.lastIndex]) < 0) {
            var pos = topTracks.size
            while (pos > 0 && topTracksCmp.compare(t, topTracks[pos - 1]) < 0) {
                pos--
            }
            topTracks.add(pos, t)
            if (topTracks.size > 8) topTracks.removeAt(8)
        }
    }

    val totalAttempts = totalPlays + totalSkips
    val completionRate = if (totalAttempts <= 0) 100 else ((totalPlays * 100f) / totalAttempts).toInt().coerceIn(0, 100)

    val chartDays = dailyList.take(7).reversed()
    val weeklyListenMs = chartDays.sumOf { it.totalMs }
    val activeDayStreak = dailyList.count { it.totalMs >= 60_000L }

    val topArtists = computePrimaryArtistStats(tracks, artistList, splitArtistNames = true).take(8)

    val albumArtLookup = HashMap<String, String?>(albumList.size + 16)
    for (i in 0 until albumList.size) {
        val a = albumList[i]
        albumArtLookup["${a.album}\u0000${a.albumArtist}"] = a.artworkUri
    }
    val topAlbumCmp = compareByDescending<AlbumStatAcc> { it.listenMs }
        .thenByDescending { it.plays }
        .thenByDescending { it.trackCount }
    val topAlbumAccs = ArrayList<AlbumStatAcc>(9)
    for (acc in albumBuckets.values) {
        if (topAlbumAccs.size < 8 || topAlbumCmp.compare(acc, topAlbumAccs[topAlbumAccs.lastIndex]) < 0) {
            var pos = topAlbumAccs.size
            while (pos > 0 && topAlbumCmp.compare(acc, topAlbumAccs[pos - 1]) < 0) pos--
            topAlbumAccs.add(pos, acc)
            if (topAlbumAccs.size > 8) topAlbumAccs.removeAt(8)
        }
    }
    val topAlbums = List(topAlbumAccs.size) { idx ->
        val acc = topAlbumAccs[idx]
        InsightAlbumStat(
            album = acc.album,
            albumArtist = acc.albumArtist,
            listenMs = acc.listenMs,
            plays = acc.plays,
            trackCount = acc.trackCount,
            artworkUri = albumArtLookup["${acc.album}\u0000${acc.albumArtist}"] ?: acc.firstArt,
            fallbackUri = acc.fallbackUri
        )
    }

    val topGenreAccs = ArrayList<GenreStatAcc>(7)
    for (acc in genreBuckets.values) {
        if (topGenreAccs.size < 6 || acc.trackCount > topGenreAccs[topGenreAccs.lastIndex].trackCount) {
            var pos = topGenreAccs.size
            while (pos > 0 && acc.trackCount > topGenreAccs[pos - 1].trackCount) pos--
            topGenreAccs.add(pos, acc)
            if (topGenreAccs.size > 6) topGenreAccs.removeAt(6)
        }
    }
    val topGenres = List(topGenreAccs.size) { idx ->
        val acc = topGenreAccs[idx]
        InsightGenreStat(genre = acc.genre, trackCount = acc.trackCount, listenMs = acc.listenMs)
    }

    val formatDist = ArrayList<InsightFormatSegment>(4)
    if (pureLosslessFormats > 0) formatDist.add(InsightFormatSegment("Lossless", pureLosslessFormats))
    if (mp3Count > 0) formatDist.add(InsightFormatSegment("MP3", mp3Count))
    if (aacCount > 0) formatDist.add(InsightFormatSegment("AAC/Opus", aacCount))
    if (otherCount > 0) formatDist.add(InsightFormatSegment("Other", otherCount))

    return InsightsSummaryUiState(
        totalPlays = totalPlays,
        totalSkips = totalSkips,
        completionRate = completionRate,
        chartDays = chartDays,
        weeklyListenMs = weeklyListenMs,
        activeDayStreak = activeDayStreak,
        topArtists = topArtists,
        topAlbums = topAlbums,
        topTracks = topTracks,
        topGenres = topGenres,
        losslessCount = losslessCount,
        formatDist = formatDist,
        totalTrackCount = tracks.size
    )
}

internal fun computeAllSmartViewsCore(tracks: List<TrackEntity>): Map<SmartViewCategory, List<TrackEntity>> {
    if (tracks.isEmpty()) return emptyMap()
    val nowSec = System.currentTimeMillis() / 1000L
    val cutoffAdded = nowSec - 30L * 86400L

    // Check if tracks are already sorted ascending by title case-insensitively (Room default query order)
    var alreadyTitleSorted = true
    for (i in 1 until tracks.size) {
        if (String.CASE_INSENSITIVE_ORDER.compare(tracks[i - 1].title, tracks[i].title) > 0) {
            alreadyTitleSorted = false
            break
        }
    }
    val titleOrderedTracks = if (alreadyTitleSorted) {
        tracks
    } else {
        tracks.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    }

    val recentAdded = ArrayList<TrackEntity>(minOf(tracks.size, 256))
    val recentPlayed = ArrayList<TrackEntity>(minOf(tracks.size, 256))
    val mostPlayed = ArrayList<TrackEntity>(minOf(tracks.size, 256))
    val skipped = ArrayList<TrackEntity>(minOf(tracks.size, 128))
    val favorites = ArrayList<TrackEntity>(minOf(tracks.size, 256))
    val unrated = ArrayList<TrackEntity>(minOf(tracks.size, 512))
    val missingArt = ArrayList<TrackEntity>(minOf(tracks.size, 256))
    val missingLyrics = ArrayList<TrackEntity>(minOf(tracks.size, 256))
    val missingMeta = ArrayList<TrackEntity>(minOf(tracks.size, 256))
    val hiRes = ArrayList<TrackEntity>(minOf(tracks.size, 256))
    val suspicious = ArrayList<TrackEntity>(32)
    val firstByDupKey = HashMap<TrackDupTupleKey, TrackEntity>(titleOrderedTracks.size)
    val multiByDupKey = LinkedHashMap<TrackDupTupleKey, ArrayList<TrackEntity>>()

    // Single pass over titleOrderedTracks: preserves title sort order automatically!
    for (i in 0 until titleOrderedTracks.size) {
        val t = titleOrderedTracks[i]
        if (t.dateAddedSec >= cutoffAdded) recentAdded.add(t)
        if (t.lastPlayedAt > 0L) recentPlayed.add(t)
        if (t.playCount > 0) mostPlayed.add(t)
        if (t.skipCount > 0 && t.skipCount >= t.playCount) skipped.add(t)
        if (t.isFavorite) favorites.add(t)
        if (t.rating == 0) unrated.add(t)
        if (!t.hasEmbeddedArtwork && t.artworkUri == null) missingArt.add(t)
        if (!t.hasLyrics) missingLyrics.add(t)
        if (t.artist == "Unknown Artist" || t.album == "Unknown Album" || t.genre.isBlank() || t.year == 0) {
            missingMeta.add(t)
        }
        val fmt = t.format
        val isHiRes = t.sampleRateHz >= 48_000 || when (fmt.length) {
            3 -> fmt.equals("WAV", ignoreCase = true) || fmt.equals("APE", ignoreCase = true)
            4 -> fmt.equals("FLAC", ignoreCase = true) || fmt.equals("ALAC", ignoreCase = true) || fmt.equals("AIFF", ignoreCase = true)
            else -> fmt.uppercase() in LOSSLESS_FORMATS
        }
        if (isHiRes) hiRes.add(t)
        if (com.example.data.scanner.LibraryScanner.isDurationSuspicious(t.durationMs, t.fileSizeBytes, t.format, t.bitrateKbps)) {
            suspicious.add(t)
        }
        val dKey = TrackDupTupleKey(
            title = TextNormalizer.normalizeForSearch(t.title),
            artist = TextNormalizer.normalizeForSearch(t.artist),
            durationBucket = t.durationMs / 2000L
        )
        val first = firstByDupKey.putIfAbsent(dKey, t)
        if (first != null) {
            multiByDupKey.getOrPut(dKey) {
                ArrayList<TrackEntity>(2).apply { add(first) }
            }.add(t)
        }
    }

    recentAdded.sortByDescending { it.dateAddedSec }
    recentPlayed.sortByDescending { it.lastPlayedAt }
    mostPlayed.sortByDescending { it.playCount }
    val leastPlayed = tracks.sortedBy { it.playCount }
    skipped.sortByDescending { it.skipCount }
    val longest = tracks.sortedByDescending { it.durationMs }
    val shortest = longest.asReversed()
    hiRes.sortByDescending { it.sampleRateHz }

    val duplicates = if (multiByDupKey.isEmpty()) {
        emptyList()
    } else {
        ArrayList<TrackEntity>(multiByDupKey.size * 2).apply {
            for (bucket in multiByDupKey.values) addAll(bucket)
        }
    }

    val out = java.util.EnumMap<SmartViewCategory, List<TrackEntity>>(SmartViewCategory::class.java)
    out[SmartViewCategory.RECENTLY_ADDED] = recentAdded
    out[SmartViewCategory.RECENTLY_PLAYED] = recentPlayed
    out[SmartViewCategory.MOST_PLAYED] = mostPlayed
    out[SmartViewCategory.LEAST_PLAYED] = leastPlayed
    out[SmartViewCategory.FREQUENTLY_SKIPPED] = skipped
    out[SmartViewCategory.FAVORITES] = favorites
    out[SmartViewCategory.UNRATED] = unrated
    out[SmartViewCategory.MISSING_ARTWORK] = missingArt
    out[SmartViewCategory.MISSING_LYRICS] = missingLyrics
    out[SmartViewCategory.MISSING_METADATA] = missingMeta
    out[SmartViewCategory.DUPLICATES] = duplicates
    out[SmartViewCategory.LONGEST] = longest
    out[SmartViewCategory.SHORTEST] = shortest
    out[SmartViewCategory.HI_RES_LOSSLESS] = hiRes
    out[SmartViewCategory.SUSPICIOUS_DURATION] = suspicious
    return out
}

internal fun evaluateSmartViewCore(category: SmartViewCategory, tracks: List<TrackEntity>): List<TrackEntity> {
    val nowSec = System.currentTimeMillis() / 1000L
    val titleCmp = compareBy<TrackEntity, String>(String.CASE_INSENSITIVE_ORDER) { it.title }
    return when (category) {
        SmartViewCategory.RECENTLY_ADDED -> tracks.filter { it.dateAddedSec >= nowSec - 30L * 86400L }
            .sortedByDescending { it.dateAddedSec }
        SmartViewCategory.RECENTLY_PLAYED -> tracks.filter { it.lastPlayedAt > 0L }
            .sortedByDescending { it.lastPlayedAt }
        SmartViewCategory.MOST_PLAYED -> tracks.filter { it.playCount > 0 }
            .sortedByDescending { it.playCount }
        SmartViewCategory.LEAST_PLAYED -> tracks.sortedBy { it.playCount }
        SmartViewCategory.FREQUENTLY_SKIPPED -> tracks.filter { it.skipCount > 0 && it.skipCount >= it.playCount }
            .sortedByDescending { it.skipCount }
        SmartViewCategory.FAVORITES -> tracks.filter { it.isFavorite }.sortedWith(titleCmp)
        SmartViewCategory.UNRATED -> tracks.filter { it.rating == 0 }.sortedWith(titleCmp)
        SmartViewCategory.MISSING_ARTWORK -> tracks.filter { !it.hasEmbeddedArtwork && it.artworkUri == null }
            .sortedWith(titleCmp)
        SmartViewCategory.MISSING_LYRICS -> tracks.filter { !it.hasLyrics }.sortedWith(titleCmp)
        SmartViewCategory.MISSING_METADATA -> tracks.filter {
            it.artist == "Unknown Artist" || it.album == "Unknown Album" || it.genre.isBlank() || it.year == 0
        }.sortedWith(titleCmp)
        SmartViewCategory.DUPLICATES -> {
            val firstByKey = HashMap<TrackDupTupleKey, TrackEntity>(tracks.size)
            val multiByKey = LinkedHashMap<TrackDupTupleKey, ArrayList<TrackEntity>>()
            for (i in 0 until tracks.size) {
                val t = tracks[i]
                val k = TrackDupTupleKey(
                    title = TextNormalizer.normalizeForSearch(t.title),
                    artist = TextNormalizer.normalizeForSearch(t.artist),
                    durationBucket = t.durationMs / 2000L
                )
                val first = firstByKey.putIfAbsent(k, t)
                if (first != null) {
                    multiByKey.getOrPut(k) {
                        ArrayList<TrackEntity>(2).apply { add(first) }
                    }.add(t)
                }
            }
            if (multiByKey.isEmpty()) {
                emptyList()
            } else {
                ArrayList<TrackEntity>(multiByKey.size * 2).apply {
                    for (b in multiByKey.values) addAll(b)
                }
            }
        }
        SmartViewCategory.LONGEST -> tracks.sortedByDescending { it.durationMs }
        SmartViewCategory.SHORTEST -> tracks.sortedBy { it.durationMs }
        SmartViewCategory.HI_RES_LOSSLESS -> tracks.filter {
            it.sampleRateHz >= 48000 || it.format.uppercase() in LOSSLESS_FORMATS
        }.sortedByDescending { it.sampleRateHz }
        SmartViewCategory.SUSPICIOUS_DURATION -> tracks.filter {
            com.example.data.scanner.LibraryScanner.isDurationSuspicious(
                it.durationMs, it.fileSizeBytes, it.format, it.bitrateKbps
            )
        }
    }
}

internal fun computeAutocompleteSuggestionsIndexedCore(
    field: SmartField,
    tracks: List<TrackEntity>,
    artists: List<ArtistSummary>,
    albums: List<AlbumSummary>,
    albumArtists: List<ArtistSummary>,
    composers: List<ArtistSummary>,
    genres: List<GenreSummary>,
    folders: List<FolderSummary>,
    years: List<YearSummary>
): List<TextNormalizer.IndexedSuggestion> {
    class EntryAcc(val display: String, var freq: Int)
    val freqMap = HashMap<String, EntryAcc>(256)

    fun addCandidate(raw: String, weight: Int = 1, skipUnknown: String? = null) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        if (skipUnknown != null && trimmed.equals(skipUnknown, ignoreCase = true)) return
        val acc = freqMap[trimmed]
        if (acc == null) {
            freqMap[trimmed] = EntryAcc(trimmed, weight)
        } else {
            acc.freq += weight
        }
    }

    when (field) {
        SmartField.ARTIST -> {
            for (i in 0 until artists.size) addCandidate(artists[i].artist, artists[i].trackCount.coerceAtLeast(1), "Unknown Artist")
            for (i in 0 until tracks.size) addCandidate(tracks[i].artist, 1, "Unknown Artist")
        }
        SmartField.ALBUM -> {
            for (i in 0 until albums.size) addCandidate(albums[i].album, albums[i].trackCount.coerceAtLeast(1), "Unknown Album")
            for (i in 0 until tracks.size) addCandidate(tracks[i].album, 1, "Unknown Album")
        }
        SmartField.ALBUM_ARTIST -> {
            for (i in 0 until albumArtists.size) addCandidate(albumArtists[i].artist, albumArtists[i].trackCount.coerceAtLeast(1), "Unknown Artist")
            for (i in 0 until tracks.size) addCandidate(tracks[i].albumArtist, 1, "Unknown Artist")
        }
        SmartField.COMPOSER -> {
            for (i in 0 until composers.size) addCandidate(composers[i].artist, composers[i].trackCount.coerceAtLeast(1))
            for (i in 0 until tracks.size) addCandidate(tracks[i].composer, 1)
        }
        SmartField.GENRE -> {
            for (i in 0 until genres.size) addCandidate(genres[i].genre, genres[i].trackCount.coerceAtLeast(1), "Unknown Genre")
            for (i in 0 until tracks.size) addCandidate(tracks[i].genre, 1, "Unknown Genre")
        }
        SmartField.FOLDER_PATH -> {
            for (i in 0 until folders.size) addCandidate(folders[i].folderPath, folders[i].trackCount.coerceAtLeast(1))
        }
        SmartField.FOLDER_NAME -> {
            for (i in 0 until folders.size) addCandidate(folders[i].folderName, folders[i].trackCount.coerceAtLeast(1))
            for (i in 0 until tracks.size) addCandidate(tracks[i].folderName, 1)
        }
        SmartField.FILE_NAME -> for (i in 0 until tracks.size) addCandidate(tracks[i].fileName, 1)
        SmartField.FORMAT -> for (i in 0 until tracks.size) {
            val f = tracks[i].format.trim()
            if (f.isNotEmpty()) addCandidate(f.uppercase(), 1)
        }
        SmartField.CODEC -> for (i in 0 until tracks.size) addCandidate(tracks[i].codec, 1)
        SmartField.CONDUCTOR -> for (i in 0 until tracks.size) addCandidate(tracks[i].conductor, 1)
        SmartField.GROUPING -> for (i in 0 until tracks.size) addCandidate(tracks[i].grouping, 1)
        SmartField.SUBTITLE -> for (i in 0 until tracks.size) addCandidate(tracks[i].subtitle, 1)
        SmartField.LANGUAGE -> for (i in 0 until tracks.size) addCandidate(tracks[i].language, 1)
        SmartField.MUSICAL_KEY -> for (i in 0 until tracks.size) addCandidate(tracks[i].musicalKey, 1)
        SmartField.ISRC -> for (i in 0 until tracks.size) addCandidate(tracks[i].isrc, 1)
        SmartField.COPYRIGHT -> for (i in 0 until tracks.size) addCandidate(tracks[i].copyright, 1)
        SmartField.ENCODER -> for (i in 0 until tracks.size) addCandidate(tracks[i].encoder, 1)
        SmartField.CUSTOM_TAGS -> for (i in 0 until tracks.size) {
            val raw = tracks[i].customTags
            if (raw.isNotEmpty()) {
                raw.split(',', ';').forEach { part -> addCandidate(part, 1) }
            }
        }
        SmartField.RECORD_LABEL -> for (i in 0 until tracks.size) addCandidate(tracks[i].recordLabel, 1)
        SmartField.PUBLISHER -> for (i in 0 until tracks.size) addCandidate(tracks[i].publisher, 1)
        SmartField.YEAR -> {
            for (i in 0 until years.size) {
                val y = years[i].year
                if (y > 0) addCandidate(y.toString(), years[i].trackCount.coerceAtLeast(1))
            }
        }
        SmartField.TITLE -> for (i in 0 until tracks.size) {
            addCandidate(tracks[i].title, (tracks[i].playCount + 1).coerceAtLeast(1))
        }
        SmartField.PRIMARY_VIBE -> {
            VibeCategory.entries.forEach { cat ->
                addCandidate(cat.shortLabel, 1)
            }
            for (i in 0 until minOf(tracks.size, 600)) {
                addCandidate(VibeAnalyzer.analyze(tracks[i]).primaryVibe.shortLabel, 1)
            }
        }
        SmartField.CAMELOT_KEY -> {
            for (i in 0 until tracks.size) {
                val parsed = MusicalKeyInfo.parse(tracks[i].musicalKey)
                if (parsed != null) addCandidate(parsed.camelotCode, 1)
            }
            if (freqMap.isEmpty()) {
                for (num in 1..12) {
                    addCandidate("${num}A", 1)
                    addCandidate("${num}B", 1)
                }
            }
        }
        else -> return emptyList()
    }

    if (freqMap.isEmpty()) return emptyList()
    val result = ArrayList<TextNormalizer.IndexedSuggestion>(freqMap.size)
    for (acc in freqMap.values) {
        result.add(
            TextNormalizer.IndexedSuggestion(
                value = acc.display,
                normalized = TextNormalizer.normalizeForSearch(acc.display),
                frequency = acc.freq
            )
        )
    }
    if (field == SmartField.YEAR) {
        result.sortWith { a, b -> (b.value.toIntOrNull() ?: 0).compareTo(a.value.toIntOrNull() ?: 0) }
    } else {
        result.sortWith(
            compareByDescending<TextNormalizer.IndexedSuggestion> { it.frequency }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.value }
        )
    }
    return result
}

internal fun computeAutocompleteSuggestionsCore(
    field: SmartField,
    tracks: List<TrackEntity>,
    artists: List<ArtistSummary>,
    albums: List<AlbumSummary>,
    albumArtists: List<ArtistSummary>,
    composers: List<ArtistSummary>,
    genres: List<GenreSummary>,
    folders: List<FolderSummary>,
    years: List<YearSummary>
): List<String> =
    computeAutocompleteSuggestionsIndexedCore(
        field = field,
        tracks = tracks,
        artists = artists,
        albums = albums,
        albumArtists = albumArtists,
        composers = composers,
        genres = genres,
        folders = folders,
        years = years
    ).map { it.value }

internal fun buildLyricsSearchIndexCore(
    entries: List<LyricsSearchTuple>
): Map<Long, String> {
    if (entries.isEmpty()) return emptyMap()
    val index = HashMap<Long, String>(entries.size)
    for (entry in entries) {
        val normalized = TextNormalizer.stripLrcTagsAndNormalize(entry.plainLyrics, entry.syncedLrc)
        if (normalized.isNotEmpty()) {
            index[entry.trackId] = normalized
        }
    }
    return index
}

internal fun trackMatchesQueryWithLyrics(
    track: TrackEntity,
    lyricNorm: String?,
    normQuery: String,
    tokens: List<String>
): Boolean {
    val metaHay = track.normalizedSearch.ifBlank {
        TextNormalizer.normalizeForSearch("${track.title} ${track.artist} ${track.album} ${track.folderName}")
    }
    if (tokens.size <= 1) {
        return metaHay.contains(normQuery) || (!lyricNorm.isNullOrEmpty() && lyricNorm.contains(normQuery))
    }
    if (lyricNorm.isNullOrEmpty()) {
        for (i in 0 until tokens.size) {
            if (!metaHay.contains(tokens[i])) return false
        }
        return true
    }
    for (i in 0 until tokens.size) {
        val token = tokens[i]
        if (!lyricNorm.contains(token) && !metaHay.contains(token)) return false
    }
    return true
}

internal fun searchTracksWithLyricsCore(
    sqlCandidates: List<TrackEntity>,
    allTracks: List<TrackEntity>,
    lyricsIndex: Map<Long, String>,
    normFull: String,
    tokens: List<String>,
    limit: Int = 250,
    tracksById: Map<Long, TrackEntity>? = null
): List<TrackEntity> {
    if (normFull.isEmpty() || tokens.isEmpty()) return emptyList()
    val merged = ArrayList<TrackEntity>(minOf(limit, sqlCandidates.size + 32))
    val seenIds = HashSet<Long>(sqlCandidates.size + 32)

    for (track in sqlCandidates) {
        if (trackMatchesQueryWithLyrics(track, lyricsIndex[track.id], normFull, tokens)) {
            if (seenIds.add(track.id)) {
                merged.add(track)
            }
        }
    }

    if (lyricsIndex.isNotEmpty() && merged.size < limit) {
        val lookup = tracksById ?: if (allTracks.isEmpty()) emptyMap() else allTracks.associateBy { it.id }
        val singleToken = tokens.size == 1
        val tok0 = tokens[0]
        for ((trackId, lyricNorm) in lyricsIndex) {
            if (trackId in seenIds) continue
            if (singleToken && !lyricNorm.contains(normFull)) {
                val trFallback = lookup[trackId] ?: continue
                if (!trackMatchesQueryWithLyrics(trFallback, lyricNorm, normFull, tokens)) continue
                if (seenIds.add(trackId)) {
                    merged.add(trFallback)
                    if (merged.size >= limit) break
                }
                continue
            }
            val track = lookup[trackId] ?: continue
            val metaHay = track.normalizedSearch.ifBlank {
                TextNormalizer.normalizeForSearch("${track.title} ${track.artist} ${track.album} ${track.folderName}")
            }
            var allHit = true
            for (i in 0 until tokens.size) {
                val tk = tokens[i]
                if (!lyricNorm.contains(tk) && !metaHay.contains(tk)) {
                    allHit = false
                    break
                }
            }
            if (allHit && seenIds.add(trackId)) {
                merged.add(track)
                if (merged.size >= limit) break
            }
        }
    }

    if (merged.isEmpty()) return emptyList()
    return rankTrackSearchMatchesCore(merged, normFull, tokens, lyricsIndex)
}

internal fun rankTrackSearchMatchesCore(
    tracks: List<TrackEntity>,
    normQuery: String,
    tokens: List<String>,
    lyricsIndex: Map<Long, String> = emptyMap()
): List<TrackEntity> {
    if (tracks.size <= 1 || normQuery.isEmpty()) return tracks
    val multiToken = tokens.size > 1
    val scored = tracks.map { t ->
        val pre = t.normalizedSearch
        var anyMetaToken = true
        if (pre.isNotEmpty()) {
            anyMetaToken = if (multiToken) {
                var anyHit = false
                for (k in 0 until tokens.size) {
                    if (pre.contains(tokens[k])) { anyHit = true; break }
                }
                anyHit
            } else {
                pre.contains(normQuery)
            }
        }
        val score = if (!anyMetaToken) {
            val lyricNorm = lyricsIndex[t.id].orEmpty()
            if (lyricNorm.isNotEmpty()) {
                val lyricScore = TextNormalizer.scoreSearchCandidate(lyricNorm, normQuery, tokens)
                if (lyricScore >= 0) 200 + (lyricScore / 8) else 100
            } else {
                0
            }
        } else {
            val titleNorm = TextNormalizer.normalizeForSearch(t.title)
            val titleScore = TextNormalizer.scoreSearchCandidate(titleNorm, normQuery, tokens)
            if (titleScore >= 0) {
                titleScore + 5_000
            } else {
                val artistNorm = TextNormalizer.normalizeForSearch(t.artist)
                val artistScore = TextNormalizer.scoreSearchCandidate(artistNorm, normQuery, tokens)
                if (artistScore >= 0) {
                    artistScore + 2_500
                } else {
                    val hay = pre.ifBlank {
                        TextNormalizer.normalizeForSearch("${t.title} ${t.artist} ${t.album} ${t.folderName}")
                    }
                    val metaScore = TextNormalizer.scoreSearchCandidate(hay, normQuery, tokens)
                    if (metaScore >= 0) {
                        metaScore + 600
                    } else {
                        val lyricNorm = lyricsIndex[t.id].orEmpty()
                        if (lyricNorm.isNotEmpty()) {
                            val lyricScore = TextNormalizer.scoreSearchCandidate(lyricNorm, normQuery, tokens)
                            if (lyricScore >= 0) 200 + (lyricScore / 8) else 100
                        } else {
                            0
                        }
                    }
                }
            }
        }
        t to score
    }
    return scored
        .sortedWith(
            compareByDescending<Pair<TrackEntity, Int>> { it.second }
                .thenByDescending { it.first.playCount }
        )
        .map { it.first }
}


