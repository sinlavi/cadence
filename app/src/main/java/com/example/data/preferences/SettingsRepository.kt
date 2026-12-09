package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.ArtistArtworkStyle
import com.example.core.model.CollectionSortOption
import com.example.core.model.DoubleTapCoverAction
import com.example.core.model.GeneratedSmartMix
import com.example.core.model.HomeLayoutMode
import com.example.core.model.HomeSectionKey
import com.example.core.model.HomeShortcutItem
import com.example.core.model.HomeCreateFabAction
import com.example.core.model.KaraokePreset
import com.example.core.model.KaraokeUnloadedSegmentMode
import com.example.core.model.KaraokeVocalMethod
import com.example.core.model.LibraryFilter
import com.example.core.model.LibraryTabKey
import com.example.core.model.LyricsBackgroundMode
import com.example.core.model.LyricsStorageMode
import com.example.core.model.NavBarLayoutPresets
import com.example.core.model.NavDestinationKey
import com.example.core.model.PerformanceMode
import com.example.core.model.PlayShuffleFabAction
import com.example.core.model.PlayShuffleFabPage
import com.example.core.model.ProviderId
import com.example.core.model.RatingSystemMode
import com.example.core.model.RepeatModeOption
import com.example.core.model.SearchFabAction
import com.example.core.model.SortDirection
import com.example.core.model.SortField
import com.example.core.model.ThemeConfig
import com.example.player.VibeRadioConfig
import com.example.player.WhiteNoisePreset
import com.example.ui.theme.AdaptivePerformanceMonitor
import com.example.ui.theme.generateRandomStartupThemeConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "cadence_settings")
private val Context.playbackStateDataStore: DataStore<Preferences> by preferencesDataStore(name = "cadence_playback_state")

@Serializable
data class ScreenSortPreference(
    val field: SortField = SortField.TITLE,
    val direction: SortDirection = SortDirection.ASC,
    val filter: LibraryFilter = LibraryFilter()
)

@Serializable
data class AppSettingsSnapshot(
    val themeConfig: ThemeConfig = ThemeConfig(),
    val ratingSystemMode: RatingSystemMode = RatingSystemMode.HEARTS,
    val navOrder: List<NavDestinationKey> = defaultNavOrder(),
    val hiddenNavItems: Set<NavDestinationKey> = defaultHiddenNavItems(),
    val libraryTabOrder: List<LibraryTabKey> = LibraryTabKey.entries,
    val hiddenLibraryTabs: Set<LibraryTabKey> = emptySet(),
    val songsGridMode: Boolean = false,
    val albumsGridMode: Boolean = true,
    val artistsGridMode: Boolean = false,
    val albumArtistsGridMode: Boolean = false,
    val composersGridMode: Boolean = false,
    val playlistsGridMode: Boolean = false,
    val playlistsSortOption: CollectionSortOption = CollectionSortOption.NAME_ASC,
    val playlistsSortDirection: SortDirection? = null,
    val artistDetailAlbumsAsList: Boolean = true,
    val artistDetailTrackSortMode: Int = 0,
    val artistDetailTrackSortDirection: SortDirection? = null,
    val swipeMiniPlayerToOpenNowPlaying: Boolean = true,
    val miniPlayerSwipeHorizontalToSkip: Boolean = true,
    val swipeNowPlayingToClose: Boolean = true,
    val swipeArtworkToSkip: Boolean = true,
    val keepScreenOnPlayer: Boolean = false,
    val showLiveLyricsInPlayer: Boolean = true,
    val showTrackNumbersInAlbums: Boolean = true,
    val lockScreenPlayerEnabled: Boolean = true,
    val openExternalAudioInPopup: Boolean = true,
    val lyricsOverlayEnabled: Boolean = false,
    val lyricsOverlayOnlyWhenPlaying: Boolean = true,
    val lyricsOverlayShowControls: Boolean = true,
    val lyricsOverlayShowNextLine: Boolean = true,
    val lyricsOverlayFontSizeSp: Float = 16f,
    val lyricsOverlayOpacity: Float = 0.86f,
    val lyricsOverlayLocked: Boolean = false,
    val lyricsOverlayX: Int = 36,
    val lyricsOverlayY: Int = 220,
    val homeSectionOrder: List<HomeSectionKey> = HomeSectionKey.entries,
    val hiddenHomeSections: Set<HomeSectionKey> = emptySet(),
    val homeShowGeneratedMixes: Boolean = true,
    val miniPlayerShowArtwork: Boolean = true,
    val miniPlayerShowPrevious: Boolean = false,
    val miniPlayerShowPlayPause: Boolean = true,
    val miniPlayerShowNext: Boolean = true,
    val miniPlayerShowFavorite: Boolean = true,
    val miniPlayerShowQueue: Boolean = false,
    val notificationShowPrevious: Boolean = true,
    val notificationShowNext: Boolean = true,
    val notificationShowFavorite: Boolean = true,
    val notificationShowSeekBack: Boolean = false,
    val notificationShowSeekForward: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val crossfadeSeconds: Float = 0f,
    val fadeOnPauseResume: Boolean = true,
    val gaplessPlayback: Boolean = true,
    val skipSilence: Boolean = false,
    val replayGainEnabled: Boolean = true,
    val replayGainPreampDb: Float = 0f,
    val playbackSpeed: Float = 1.0f,
    val playbackPitch: Float = 1.0f,
    val seekIntervalSec: Int = 10,
    val resumeTrackPosition: Boolean = true,
    val autoRemovePlayedFromQueue: Boolean = false,
    val preventQueueDuplicates: Boolean = false,
    val pauseOnHeadsetDisconnect: Boolean = true,
    val duckOnAudioFocusLoss: Boolean = true,
    val autoScanOnLaunch: Boolean = true,
    val hasCompletedFirstSetup: Boolean = false,
    val scanOnlyUserFolders: Boolean = true,
    val includeHiddenFolders: Boolean = false,
    val respectNomedia: Boolean = true,
    val minTrackDurationSec: Int = 3,
    val enabledFormats: Set<String> = setOf("MP3", "FLAC", "M4A", "AAC", "OGG", "OPUS", "WAV", "ALAC", "AIFF", "WMA", "APE"),
    val lyricsAutoLookup: Boolean = true,
    val lyricsAutoSave: Boolean = true,
    val lyricsStorageMode: LyricsStorageMode = LyricsStorageMode.EMBEDDED_TAG,
    val lyricsFontSizeSp: Float = 18f,
    val lyricsLineSpacingMultiplier: Float = 1.45f,
    val lyricsAutoScroll: Boolean = true,
    val lyricsShowMiniPlayer: Boolean = true,
    val lyricsBackgroundMode: LyricsBackgroundMode? = null,
    val metadataProviderPriority: List<ProviderId> = listOf(
        ProviderId.ITUNES,
        ProviderId.DEEZER,
        ProviderId.MUSICBRAINZ,
        ProviderId.DISCOGS,
        ProviderId.ACOUSTID
    ),
    val lyricsProviderPriority: List<ProviderId> = listOf(
        ProviderId.LRCLIB,
        ProviderId.MUSIXMATCH
    ),
    val autoMatchConfidenceThreshold: Float = 0.72f,
    val networkLookupsEnabled: Boolean = true,
    val listeningStatsEnabled: Boolean = true,
    val equalizerEnabled: Boolean = false,
    val equalizerSelectedPreset: String = "Flat",
    val equalizerBandsCsv: String = "",
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0,
    val loudnessGainMb: Int = 0,
    val lastPlayedTrackId: Long = -1L,
    val lastPlayedPositionMs: Long = 0L,
    val screenSortPrefs: Map<String, ScreenSortPreference> = emptyMap(),
    val appleMusicTokenOverride: String = "",
    val discogsTokenOverride: String = "",
    val acoustIdKeyOverride: String = "",
    val musixmatchKeyOverride: String = "",
    val performanceMode: PerformanceMode = PerformanceMode.AUTO,
    val stereoBalance: Float = 0f,
    val monoAudioEnabled: Boolean = false,
    val karaokeEnabled: Boolean = false,
    val karaokePreset: KaraokePreset = KaraokePreset.INSTRUMENTAL,
    val karaokeVocalReduction: Float = 0.92f,
    val karaokePreserveBass: Boolean = true,
    val karaokePitchSemitones: Int = 0,
    val karaokeAutoOpenLyrics: Boolean = true,
    val karaokeMethod: KaraokeVocalMethod = KaraokeVocalMethod.AI_MODEL,
    val karaokeAiModelId: String = "UVR_MDXNET_1_9703",
    val karaokeUnloadedSegmentMode: KaraokeUnloadedSegmentMode = KaraokeUnloadedSegmentMode.WAIT_LOADING,
    val karaokeExportFolderUri: String = "",
    val karaokeExportFolderLabel: String = "",
    val doubleTapCoverAction: DoubleTapCoverAction = DoubleTapCoverAction.PLAY_PAUSE,
    val shakeToSkipEnabled: Boolean = false,
    val shakeToSkipThreshold: Float = 14.5f,
    val longTrackAutoResumeMin: Int = 10,
    val splitArtistNamesEnabled: Boolean = true,
    val stripUrlsFromTagsInUi: Boolean = true,
    val groupByAlbumArtist: Boolean = true,
    val mergeDuplicateAlbumsIgnoreCase: Boolean = true,
    val cleanFilenamesAsFallbackTitle: Boolean = true,
    val preferEmbeddedTagsOverMediaStore: Boolean = true,
    val scanSidecarLrcFiles: Boolean = true,
    val scanExternalFolderArt: Boolean = true,
    val ignoreWhatsAppAndVoiceNotes: Boolean = true,
    val minTrackSizeKb: Int = 32,
    val gridColumnCount: Int = 0,
    val collectionSortModes: Map<String, CollectionSortOption> = emptyMap(),
    val collectionSortDirections: Map<String, SortDirection> = emptyMap(),
    val lastVisitedPageKey: String = "",
    val lastVisitedPageLabel: String = "",
    val artistArtworkStyle: ArtistArtworkStyle = ArtistArtworkStyle.TOP_ALBUM,
    val artistArtworkOverrides: Map<String, String> = emptyMap(),
    val homeShortcuts: List<HomeShortcutItem> = emptyList(),
    val homeLayoutMode: HomeLayoutMode = HomeLayoutMode.EDITORIAL,
    val generatedMixHistory: List<GeneratedSmartMix> = emptyList(),
    val swipeTrackRowActionsEnabled: Boolean = true,
    val swipeCollectionRowActionsEnabled: Boolean = true,
    val swipeLibraryTabsEnabled: Boolean = true,
    val doubleTapHeaderScrollTopEnabled: Boolean = true,
    val doubleTapSliderResetEnabled: Boolean = true,
    val pinchLyricsToZoomEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val storyEdgeTapNavEnabled: Boolean = true,
    val autoFetchTagsForNewTracks: Boolean = false,
    val autoFetchLyricsForNewTracks: Boolean = false,
    val hasDismissedHomeTagTip: Boolean = false,
    val hasDismissedDuplicatesHint: Boolean = false,
    val hasDismissedLowStorageDedupHint: Boolean = false,
    val hasDismissedMissingTagsHint: Boolean = false,
    val hasDismissedMissingLyricsHint: Boolean = false,
    val hasDismissedUnsyncedLyricsHint: Boolean = false,
    val hasDismissedTagEditorOnlineHint: Boolean = false,
    val hasDismissedPlaylistDedupHint: Boolean = false,
    val hasDismissedQueueDupHint: Boolean = false,
    // Expanded Gestures
    val miniPlayerDoubleTapPlayPauseEnabled: Boolean = true,
    val miniPlayerSwipeDownQueueEnabled: Boolean = true,
    val playerCoverEdgeDoubleTapSeekEnabled: Boolean = true,
    val playerMetadataGesturesEnabled: Boolean = true,
    val quickSwipeQueueActionsEnabled: Boolean = true,
    val pinchGridColumnsEnabled: Boolean = true,
    val pinchCoverFocusZoomEnabled: Boolean = true,
    val cardQuickGesturesEnabled: Boolean = true,
    val miniBarAdvancedGesturesEnabled: Boolean = true,
    // Editable Floating Action Buttons (FABs)
    val homeCreateFabAction: HomeCreateFabAction = HomeCreateFabAction.CREATE_PLAYLIST,
    val searchSmartFabAction: SearchFabAction = SearchFabAction.SMART_SEARCH,
    val homePlayFabAction: PlayShuffleFabAction = PlayShuffleFabAction.SHUFFLE,
    val artistPlayFabAction: PlayShuffleFabAction = PlayShuffleFabAction.SHUFFLE,
    val albumPlayFabAction: PlayShuffleFabAction = PlayShuffleFabAction.SHUFFLE,
    val playlistPlayFabAction: PlayShuffleFabAction = PlayShuffleFabAction.PLAY,
    val mixesPlayFabAction: PlayShuffleFabAction = PlayShuffleFabAction.PLAY,
    // Developer Tools / Demo Mode
    val developerDemoModeEnabled: Boolean = false,
    val developerDemoSavedUnavailableIds: Set<Long> = emptySet(),
    val developerUnlockAllLowModeFeatures: Boolean = false,
    val developerForceEnableVocalRemover: Boolean = false,
    val developerForceFullGraphics: Boolean = false,
    val developerForceHighResArtwork: Boolean = false,
    val developerRemoveLowModeLimits: Boolean = false,
    val developerSimulateLowEndDevice: Boolean = false,
    // App Updates
    val autoCheckGitHubUpdates: Boolean = true,
    // Saved White Noise Custom Presets
    val savedWhiteNoisePresets: List<WhiteNoisePreset> = emptyList(),
    // Vibe & Similarity Radio Configuration
    val vibeRadioConfig: VibeRadioConfig = VibeRadioConfig()
) {
    fun playShuffleFabActionFor(page: PlayShuffleFabPage): PlayShuffleFabAction = when (page) {
        PlayShuffleFabPage.HOME -> homePlayFabAction
        PlayShuffleFabPage.ARTIST -> artistPlayFabAction
        PlayShuffleFabPage.ALBUM -> albumPlayFabAction
        PlayShuffleFabPage.PLAYLIST -> playlistPlayFabAction
        PlayShuffleFabPage.MIXES -> mixesPlayFabAction
    }

    fun effectiveCollectionSort(
        screenKey: String,
        defaultOption: CollectionSortOption = CollectionSortOption.NAME_ASC
    ): Pair<CollectionSortOption, SortDirection> {
        val raw = collectionSortModes[screenKey] ?: defaultOption
        val dir = collectionSortDirections[screenKey] ?: raw.defaultDirection()
        return raw.canonical() to dir
    }

    fun effectivePlaylistsSort(): Pair<CollectionSortOption, SortDirection> {
        val dir = playlistsSortDirection ?: playlistsSortOption.defaultDirection()
        return playlistsSortOption.canonical() to dir
    }

    fun effectiveArtistTrackSortDirection(): SortDirection =
        artistDetailTrackSortDirection ?: if (artistDetailTrackSortMode == 2) SortDirection.DESC else SortDirection.ASC

    fun withPlayShuffleFabAction(page: PlayShuffleFabPage, action: PlayShuffleFabAction): AppSettingsSnapshot = when (page) {
        PlayShuffleFabPage.HOME -> copy(homePlayFabAction = action)
        PlayShuffleFabPage.ARTIST -> copy(artistPlayFabAction = action)
        PlayShuffleFabPage.ALBUM -> copy(albumPlayFabAction = action)
        PlayShuffleFabPage.PLAYLIST -> copy(playlistPlayFabAction = action)
        PlayShuffleFabPage.MIXES -> copy(mixesPlayFabAction = action)
    }

    fun withDefaultFabActions(): AppSettingsSnapshot = copy(
        homeCreateFabAction = HomeCreateFabAction.CREATE_PLAYLIST,
        searchSmartFabAction = SearchFabAction.SMART_SEARCH,
        homePlayFabAction = PlayShuffleFabPage.HOME.defaultAction,
        artistPlayFabAction = PlayShuffleFabPage.ARTIST.defaultAction,
        albumPlayFabAction = PlayShuffleFabPage.ALBUM.defaultAction,
        playlistPlayFabAction = PlayShuffleFabPage.PLAYLIST.defaultAction,
        mixesPlayFabAction = PlayShuffleFabPage.MIXES.defaultAction
    )

    companion object {
        fun defaultNavOrder(): List<NavDestinationKey> = NavBarLayoutPresets.MAIN.fullOrder

        fun defaultHiddenNavItems(): Set<NavDestinationKey> = NavBarLayoutPresets.MAIN.hidden
    }
}

class SettingsRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val THEME_JSON = stringPreferencesKey("theme_config_json")
        val SETTINGS_JSON = stringPreferencesKey("app_settings_json")
        val LAST_TRACK_ID = longPreferencesKey("last_track_id")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
        val SHUFFLE = booleanPreferencesKey("shuffle_enabled")
        val REPEAT = stringPreferencesKey("repeat_mode")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_bands")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val VIRTUALIZER = intPreferencesKey("virtualizer")
        val LOUDNESS = intPreferencesKey("loudness_mb")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val PLAYBACK_PITCH = floatPreferencesKey("playback_pitch")
        val LAST_VISITED_KEY = stringPreferencesKey("last_visited_page_key")
        val LAST_VISITED_LABEL = stringPreferencesKey("last_visited_page_label")
    }

    @Volatile
    var cachedSnapshot: AppSettingsSnapshot? = null
        private set

    @Volatile
    private var startupThemeConfig: ThemeConfig = generateRandomStartupThemeConfig()

    @Volatile
    private var lastRawSettingsJson: String? = null
    @Volatile
    private var lastParsedSettingsBase: AppSettingsSnapshot = AppSettingsSnapshot()
    @Volatile
    private var lastRawThemeJson: String? = null
    @Volatile
    private var lastParsedTheme: ThemeConfig? = null
    @Volatile
    private var lastSavedPosTrackId: Long = -1L
    @Volatile
    private var lastSavedPosMs: Long = Long.MIN_VALUE

    fun initialFallbackSnapshot(): AppSettingsSnapshot =
        cachedSnapshot ?: AppSettingsSnapshot(themeConfig = startupThemeConfig)

    private fun sanitizeLegacyJson(raw: String): String {
        if (!raw.contains("\"STREAM\"")) return raw
        return raw
            .replace(Regex(""",\s*"STREAM""""), "")
            .replace(Regex(""""STREAM"\s*,\s*"""), "")
            .replace("\"STREAM\"", "")
    }

    private fun decodeSettingsCached(raw: String?): AppSettingsSnapshot {
        if (raw.isNullOrBlank()) return AppSettingsSnapshot()
        if (raw == lastRawSettingsJson) return lastParsedSettingsBase
        val sanitized = sanitizeLegacyJson(raw)
        val parsed = runCatching { json.decodeFromString<AppSettingsSnapshot>(sanitized) }
            .getOrDefault(AppSettingsSnapshot())
        lastRawSettingsJson = raw
        lastParsedSettingsBase = parsed
        return parsed
    }

    private fun decodeThemeCached(raw: String?): ThemeConfig? {
        if (raw.isNullOrBlank()) return null
        if (raw == lastRawThemeJson) return lastParsedTheme
        val parsed = runCatching { json.decodeFromString<ThemeConfig>(raw) }.getOrNull()
        lastRawThemeJson = raw
        lastParsedTheme = parsed
        return parsed
    }

    private fun snapshotFromPreferences(prefs: Preferences): AppSettingsSnapshot {
        val raw = prefs[Keys.SETTINGS_JSON]
        val hasSavedSettings = !raw.isNullOrBlank()
        val base = decodeSettingsCached(raw)
        val theme = decodeThemeCached(prefs[Keys.THEME_JSON])
            ?: if (hasSavedSettings) base.themeConfig else startupThemeConfig

        val hasNewNavKeys = NavDestinationKey.ARTISTS in base.navOrder &&
            NavDestinationKey.ALBUMS in base.navOrder &&
            NavDestinationKey.FILES in base.navOrder

        val normalizedNavOrder = if (hasNewNavKeys) {
            (base.navOrder + NavDestinationKey.entries.filter { it !in base.navOrder }).distinct()
        } else {
            AppSettingsSnapshot.defaultNavOrder()
        }
        val normalizedHiddenNav = if (hasNewNavKeys) {
            val remaining = normalizedNavOrder.filter { it !in base.hiddenNavItems }
            if (remaining.size < 2) AppSettingsSnapshot.defaultHiddenNavItems() else base.hiddenNavItems
        } else {
            AppSettingsSnapshot.defaultHiddenNavItems()
        }

        val missingLibraryTabs = LibraryTabKey.entries.filter { it !in base.libraryTabOrder }
        val normalizedLibraryOrder = if (missingLibraryTabs.isEmpty()) {
            base.libraryTabOrder.distinct()
        } else {
            val anchorSet = setOf(
                LibraryTabKey.SONGS,
                LibraryTabKey.ALBUMS,
                LibraryTabKey.ARTISTS,
                LibraryTabKey.PLAYLISTS
            )
            val existingFiltered = base.libraryTabOrder.distinct()
            val newQuickTabs = missingLibraryTabs.filter {
                it == LibraryTabKey.BOOKMARKS || it == LibraryTabKey.TOOLS
            }
            val otherMissing = missingLibraryTabs - newQuickTabs.toSet()
            val mutable = existingFiltered.toMutableList()
            if (newQuickTabs.isNotEmpty()) {
                val anchorIdx = mutable.indexOfLast { it in anchorSet }
                val insertIdx = if (anchorIdx >= 0) anchorIdx + 1 else 0
                mutable.addAll(insertIdx, newQuickTabs)
            }
            mutable.addAll(otherMissing)
            mutable.distinct()
        }
        val normalizedHiddenLibraryTabs = if ((normalizedLibraryOrder - base.hiddenLibraryTabs).isEmpty()) {
            emptySet()
        } else {
            base.hiddenLibraryTabs
        }
        val normalizedHomeSectionOrder = if (HomeSectionKey.TOP_ARTISTS in base.homeSectionOrder) {
            (base.homeSectionOrder + HomeSectionKey.entries.filter { it !in base.homeSectionOrder }).distinct()
        } else {
            val idxAfterContinue = base.homeSectionOrder.indexOf(HomeSectionKey.CONTINUE_LISTENING)
            val mutable = base.homeSectionOrder.toMutableList()
            if (idxAfterContinue >= 0) mutable.add(idxAfterContinue + 1, HomeSectionKey.TOP_ARTISTS)
            else mutable.add(0, HomeSectionKey.TOP_ARTISTS)
            (mutable + HomeSectionKey.entries.filter { it !in mutable }).distinct()
        }

        return base.copy(
            karaokeMethod = KaraokeVocalMethod.AI_MODEL,
            themeConfig = theme,
            navOrder = normalizedNavOrder,
            hiddenNavItems = normalizedHiddenNav,
            libraryTabOrder = normalizedLibraryOrder,
            hiddenLibraryTabs = normalizedHiddenLibraryTabs,
            homeSectionOrder = normalizedHomeSectionOrder,
            metadataProviderPriority = base.metadataProviderPriority
                .filter { it != ProviderId.APPLE_MUSIC }
                .ifEmpty { listOf(ProviderId.ITUNES, ProviderId.DEEZER, ProviderId.MUSICBRAINZ) },
            lyricsProviderPriority = base.lyricsProviderPriority
                .filter { it != ProviderId.APPLE_MUSIC }
                .ifEmpty { listOf(ProviderId.LRCLIB, ProviderId.MUSIXMATCH) },
            lastPlayedTrackId = prefs[Keys.LAST_TRACK_ID] ?: base.lastPlayedTrackId,
            lastPlayedPositionMs = prefs[Keys.LAST_POSITION_MS] ?: base.lastPlayedPositionMs,
            shuffleEnabled = prefs[Keys.SHUFFLE] ?: base.shuffleEnabled,
            repeatMode = prefs[Keys.REPEAT]?.let {
                runCatching { RepeatModeOption.valueOf(it) }.getOrNull()
            } ?: base.repeatMode,
            equalizerEnabled = prefs[Keys.EQ_ENABLED] ?: base.equalizerEnabled,
            equalizerSelectedPreset = prefs[Keys.EQ_PRESET] ?: base.equalizerSelectedPreset,
            equalizerBandsCsv = prefs[Keys.EQ_BANDS] ?: base.equalizerBandsCsv,
            bassBoostStrength = prefs[Keys.BASS_BOOST] ?: base.bassBoostStrength,
            virtualizerStrength = prefs[Keys.VIRTUALIZER] ?: base.virtualizerStrength,
            loudnessGainMb = prefs[Keys.LOUDNESS] ?: base.loudnessGainMb,
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: base.playbackSpeed,
            playbackPitch = prefs[Keys.PLAYBACK_PITCH] ?: base.playbackPitch,
            lastVisitedPageKey = prefs[Keys.LAST_VISITED_KEY] ?: base.lastVisitedPageKey,
            lastVisitedPageLabel = prefs[Keys.LAST_VISITED_LABEL] ?: base.lastVisitedPageLabel
        ).also { snapshot ->
            AdaptivePerformanceMonitor.syncDeveloperOverrides(
                unlockAll = snapshot.developerUnlockAllLowModeFeatures,
                forceVocalRemover = snapshot.developerForceEnableVocalRemover,
                forceFullGraphics = snapshot.developerForceFullGraphics,
                forceHighResArtwork = snapshot.developerForceHighResArtwork,
                removeLowModeLimits = snapshot.developerRemoveLowModeLimits,
                simulateLowEnd = snapshot.developerSimulateLowEndDevice
            )
        }
    }

    val settingsFlow: Flow<AppSettingsSnapshot> = context.dataStore.data.map { prefs ->
        snapshotFromPreferences(prefs).also { cachedSnapshot = it }
    }

    suspend fun currentSettings(): AppSettingsSnapshot {
        return cachedSnapshot ?: settingsFlow.first()
    }

    suspend fun warmUp(): AppSettingsSnapshot {
        ensureStartupThemePersisted()
        return settingsFlow.first().also { cachedSnapshot = it }
    }

    private suspend fun ensureStartupThemePersisted() {
        context.dataStore.edit { prefs ->
            if (!prefs.contains(Keys.THEME_JSON) && !prefs.contains(Keys.SETTINGS_JSON)) {
                val initialTheme = startupThemeConfig
                val encodedTheme = json.encodeToString(initialTheme)
                prefs[Keys.THEME_JSON] = encodedTheme
                lastRawThemeJson = encodedTheme
                lastParsedTheme = initialTheme
            }
        }
    }

    suspend fun updateSettings(transform: (AppSettingsSnapshot) -> AppSettingsSnapshot) {
        context.dataStore.edit { prefs ->
            val hasSettingsJson = prefs.contains(Keys.SETTINGS_JSON)
            val hasThemeJson = prefs.contains(Keys.THEME_JSON)
            val decodedBase = decodeSettingsCached(prefs[Keys.SETTINGS_JSON])
            val current = when {
                hasSettingsJson -> decodedBase.copy(
                    themeConfig = decodeThemeCached(prefs[Keys.THEME_JSON]) ?: decodedBase.themeConfig
                )
                hasThemeJson -> decodedBase.copy(
                    themeConfig = decodeThemeCached(prefs[Keys.THEME_JSON]) ?: startupThemeConfig
                )
                else -> decodedBase.copy(themeConfig = startupThemeConfig)
            }
            val updated = transform(current)
            if (updated == current && hasSettingsJson) return@edit
            val encodedSettings = json.encodeToString(updated)
            prefs[Keys.SETTINGS_JSON] = encodedSettings
            lastRawSettingsJson = encodedSettings
            lastParsedSettingsBase = updated
            if (updated.themeConfig != current.themeConfig || !prefs.contains(Keys.THEME_JSON)) {
                val encodedTheme = json.encodeToString(updated.themeConfig)
                prefs[Keys.THEME_JSON] = encodedTheme
                lastRawThemeJson = encodedTheme
                lastParsedTheme = updated.themeConfig
            }
            if (updated.shuffleEnabled != current.shuffleEnabled || !prefs.contains(Keys.SHUFFLE)) {
                prefs[Keys.SHUFFLE] = updated.shuffleEnabled
            }
            if (updated.repeatMode != current.repeatMode || !prefs.contains(Keys.REPEAT)) {
                prefs[Keys.REPEAT] = updated.repeatMode.name
            }
            if (updated.equalizerEnabled != current.equalizerEnabled || !prefs.contains(Keys.EQ_ENABLED)) {
                prefs[Keys.EQ_ENABLED] = updated.equalizerEnabled
            }
            if (updated.equalizerSelectedPreset != current.equalizerSelectedPreset || !prefs.contains(Keys.EQ_PRESET)) {
                prefs[Keys.EQ_PRESET] = updated.equalizerSelectedPreset
            }
            if (updated.equalizerBandsCsv != current.equalizerBandsCsv || !prefs.contains(Keys.EQ_BANDS)) {
                prefs[Keys.EQ_BANDS] = updated.equalizerBandsCsv
            }
            if (updated.bassBoostStrength != current.bassBoostStrength || !prefs.contains(Keys.BASS_BOOST)) {
                prefs[Keys.BASS_BOOST] = updated.bassBoostStrength
            }
            if (updated.virtualizerStrength != current.virtualizerStrength || !prefs.contains(Keys.VIRTUALIZER)) {
                prefs[Keys.VIRTUALIZER] = updated.virtualizerStrength
            }
            if (updated.loudnessGainMb != current.loudnessGainMb || !prefs.contains(Keys.LOUDNESS)) {
                prefs[Keys.LOUDNESS] = updated.loudnessGainMb
            }
            if (updated.playbackSpeed != current.playbackSpeed || !prefs.contains(Keys.PLAYBACK_SPEED)) {
                prefs[Keys.PLAYBACK_SPEED] = updated.playbackSpeed
            }
            if (updated.playbackPitch != current.playbackPitch || !prefs.contains(Keys.PLAYBACK_PITCH)) {
                prefs[Keys.PLAYBACK_PITCH] = updated.playbackPitch
            }
            if (updated.lastVisitedPageKey != current.lastVisitedPageKey) {
                prefs[Keys.LAST_VISITED_KEY] = updated.lastVisitedPageKey
            }
            if (updated.lastVisitedPageLabel != current.lastVisitedPageLabel) {
                prefs[Keys.LAST_VISITED_LABEL] = updated.lastVisitedPageLabel
            }
            cachedSnapshot = snapshotFromPreferences(prefs)
        }
    }

    suspend fun updateLastVisitedPage(key: String, label: String) {
        val snap = cachedSnapshot
        if (snap != null && snap.lastVisitedPageKey == key && snap.lastVisitedPageLabel == label) return
        if (snap != null) {
            cachedSnapshot = snap.copy(lastVisitedPageKey = key, lastVisitedPageLabel = label)
        }
        context.dataStore.edit { prefs ->
            if (prefs[Keys.LAST_VISITED_KEY] == key && prefs[Keys.LAST_VISITED_LABEL] == label) return@edit
            prefs[Keys.LAST_VISITED_KEY] = key
            prefs[Keys.LAST_VISITED_LABEL] = label
            cachedSnapshot = snapshotFromPreferences(prefs)
        }
    }

    suspend fun updateThemeConfig(transform: (ThemeConfig) -> ThemeConfig) {
        updateSettings { it.copy(themeConfig = transform(it.themeConfig)) }
    }

    suspend fun savePlaybackPosition(trackId: Long, positionMs: Long) {
        if (trackId == lastSavedPosTrackId && positionMs == lastSavedPosMs) return
        lastSavedPosTrackId = trackId
        lastSavedPosMs = positionMs
        context.playbackStateDataStore.edit { prefs ->
            prefs[Keys.LAST_TRACK_ID] = trackId
            prefs[Keys.LAST_POSITION_MS] = positionMs
        }
    }

    suspend fun getLastPlaybackPosition(): Pair<Long, Long> {
        val pb = context.playbackStateDataStore.data.first()
        val tid = pb[Keys.LAST_TRACK_ID]
        val pos = pb[Keys.LAST_POSITION_MS]
        if (tid != null) {
            return tid to (pos ?: 0L)
        }
        val legacy = context.dataStore.data.first()
        return (legacy[Keys.LAST_TRACK_ID] ?: -1L) to (legacy[Keys.LAST_POSITION_MS] ?: 0L)
    }

    suspend fun updateScreenSort(screenKey: String, pref: ScreenSortPreference) {
        updateSettings {
            val map = it.screenSortPrefs.toMutableMap()
            map[screenKey] = pref
            it.copy(screenSortPrefs = map)
        }
    }

    suspend fun resetAllSettings() {
        cachedSnapshot = null
        lastRawSettingsJson = null
        lastParsedSettingsBase = AppSettingsSnapshot()
        lastRawThemeJson = null
        lastParsedTheme = null
        lastSavedPosTrackId = -1L
        lastSavedPosMs = Long.MIN_VALUE
        val freshTheme = generateRandomStartupThemeConfig()
        startupThemeConfig = freshTheme
        context.dataStore.edit { prefs ->
            prefs.clear()
            val encodedTheme = json.encodeToString(freshTheme)
            prefs[Keys.THEME_JSON] = encodedTheme
            lastRawThemeJson = encodedTheme
            lastParsedTheme = freshTheme
        }
        context.playbackStateDataStore.edit { it.clear() }
        AdaptivePerformanceMonitor.syncDeveloperOverrides(
            unlockAll = false,
            forceVocalRemover = false,
            forceFullGraphics = false,
            forceHighResArtwork = false,
            removeLowModeLimits = false,
            simulateLowEnd = false
        )
    }

    fun resolveDiscogsToken(snapshot: AppSettingsSnapshot): String {
        return snapshot.discogsTokenOverride.trim()
    }

    fun resolveAcoustIdKey(snapshot: AppSettingsSnapshot): String {
        return snapshot.acoustIdKeyOverride.trim()
    }

    fun resolveMusixmatchKey(snapshot: AppSettingsSnapshot): String {
        return snapshot.musixmatchKeyOverride.trim()
    }
}
