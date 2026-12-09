package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface CadenceRoute {
    @Serializable data object Home : CadenceRoute
    @Serializable data object Artists : CadenceRoute
    @Serializable data object Albums : CadenceRoute
    @Serializable data object Files : CadenceRoute
    @Serializable data object Songs : CadenceRoute
    @Serializable data object Genres : CadenceRoute
    @Serializable data object Years : CadenceRoute
    @Serializable data object Composers : CadenceRoute
    @Serializable data object SmartViews : CadenceRoute
    @Serializable data class Library(val initialTab: String = "SONGS", val initialSmartView: String = "") : CadenceRoute
    @Serializable data object Search : CadenceRoute
    @Serializable data object Bookmarks : CadenceRoute
    @Serializable data object Playlists : CadenceRoute
    @Serializable data class Settings(val initialCategory: String = "") : CadenceRoute
    @Serializable data object NowPlaying : CadenceRoute
    @Serializable data class Queue(val fromPlayerNav: Boolean = false) : CadenceRoute
    @Serializable data class Lyrics(val trackId: Long, val startInEditor: Boolean = false, val autoFetchOnline: Boolean = false, val fromPlayerNav: Boolean = false) : CadenceRoute
    @Serializable data class TagEditor(val trackIdsCsv: String, val startInDetails: Boolean = false, val autoFetchOnline: Boolean = false, val fromPlayerNav: Boolean = false) : CadenceRoute
    @Serializable data class Equalizer(val scrollToKaraoke: Boolean = false, val fromPlayerNav: Boolean = false) : CadenceRoute
    @Serializable data object ThemeGenerator : CadenceRoute
    @Serializable data class Tools(val initialTab: Int = 0, val mergeTrackIdsCsv: String = "") : CadenceRoute
    @Serializable data object ToolsHub : CadenceRoute
    @Serializable data object ToolDeduplicator : CadenceRoute
    @Serializable data object ToolTagFixer : CadenceRoute
    @Serializable data object ToolLyricFetcher : CadenceRoute
    @Serializable data class ToolVocalRemover(val liveMode: Boolean = false) : CadenceRoute
    @Serializable data class ToolTrimmer(val trackId: Long = -1L, val externalUri: String = "") : CadenceRoute
    @Serializable data class ToolMerger(val trackIdsCsv: String = "", val externalUrisCsv: String = "") : CadenceRoute
    @Serializable data object ToolWhiteNoise : CadenceRoute
    @Serializable data class AlbumDetail(val albumName: String, val albumArtist: String) : CadenceRoute
    @Serializable data class ArtistDetail(val artistName: String, val isAlbumArtist: Boolean = false) : CadenceRoute
    @Serializable data class PlaylistDetail(val playlistId: Long) : CadenceRoute
    @Serializable data class SmartPlaylistDetail(val smartPlaylistId: Long) : CadenceRoute
    @Serializable data class GeneratedMixDetail(val mixId: String) : CadenceRoute
    @Serializable data class FolderDetail(val folderPath: String, val folderName: String) : CadenceRoute
    @Serializable data class GenreDetail(val genreName: String) : CadenceRoute
    @Serializable data class YearDetail(val year: Int) : CadenceRoute
    @Serializable data class SmartViewDetail(val categoryName: String) : CadenceRoute
    @Serializable data class VibeDetail(val presetId: String) : CadenceRoute
    @Serializable data class ToolVibeRadio(val seedTrackId: Long = -1L) : CadenceRoute
    @Serializable data object ToolVibePlaylistBuilder : CadenceRoute
    @Serializable data object Insights : CadenceRoute
    @Serializable data class ListeningReview(val isYearly: Boolean = false, val periodKey: String = "") : CadenceRoute
    @Serializable data object OnboardingSetup : CadenceRoute
    @Serializable data object AllMixes : CadenceRoute
    @Serializable data object HomeLayoutEditor : CadenceRoute
    @Serializable data object ShortcutsSettings : CadenceRoute
    @Serializable data object TabBarEditor : CadenceRoute
    @Serializable data class SmartSearch(
        val initialFieldName: String = "",
        val autoFocusValue: Boolean = false
    ) : CadenceRoute
    @Serializable data object MiniPlayerSettings : CadenceRoute
    @Serializable data object GestureSettings : CadenceRoute
    @Serializable data object PlaybackSpeed : CadenceRoute
    @Serializable data object SleepTimer : CadenceRoute
}
