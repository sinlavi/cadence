package com.example

import com.example.core.model.AppFontFamily
import com.example.core.model.ArtistArtworkStyle
import com.example.core.model.CollectionSortOption
import com.example.core.model.DoubleTapCoverAction
import com.example.core.model.HomeLayoutMode
import com.example.core.model.HomeCreateFabAction
import com.example.core.model.HomeShortcutItem
import com.example.core.model.HomeShortcutKind
import com.example.core.model.HomeShortcutSorter
import com.example.core.model.LibraryTabKey
import com.example.core.model.LyricsBackgroundMode
import com.example.core.model.LyricsStorageMode
import com.example.core.model.NavBarLayoutPresets
import com.example.core.model.NavDestinationKey
import com.example.core.model.PerformanceMode
import com.example.core.model.PlayShuffleFabAction
import com.example.core.model.PlayShuffleFabPage
import com.example.core.model.SearchFabAction
import com.example.core.model.SortDirection
import com.example.core.model.SortField
import com.example.core.model.ThemeBaseMode
import com.example.core.model.ThemeConfig
import com.example.core.model.ThemeTonalStyle
import com.example.data.preferences.AppSettingsSnapshot
import com.example.data.preferences.ScreenSortPreference
import com.example.player.BalanceMonoAudioProcessor
import com.example.widget.CadenceWidgetUpdater
import com.example.widget.WidgetSnapshot
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSettingsAndViewPrefsTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun `new view gesture lyrics lockscreen and tab settings round trip via json`() {
        val initial = AppSettingsSnapshot(
            libraryTabOrder = listOf(
                LibraryTabKey.ALBUMS,
                LibraryTabKey.ARTISTS,
                LibraryTabKey.SONGS,
                LibraryTabKey.PLAYLISTS,
                LibraryTabKey.FOLDERS,
                LibraryTabKey.GENRES,
                LibraryTabKey.YEARS,
                LibraryTabKey.COMPOSERS,
                LibraryTabKey.ALBUM_ARTISTS,
                LibraryTabKey.COLLECTIONS
            ),
            hiddenLibraryTabs = setOf(LibraryTabKey.COMPOSERS, LibraryTabKey.YEARS),
            albumsGridMode = false,
            artistsGridMode = true,
            albumArtistsGridMode = true,
            composersGridMode = true,
            artistDetailAlbumsAsList = false,
            artistDetailTrackSortMode = 2,
            swipeMiniPlayerToOpenNowPlaying = false,
            swipeNowPlayingToClose = false,
            lockScreenPlayerEnabled = false,
            lyricsShowMiniPlayer = false,
            lyricsBackgroundMode = LyricsBackgroundMode.ARTWORK,
            lyricsFontSizeSp = 22f,
            lyricsAutoScroll = false,
            screenSortPrefs = mapOf(
                "songs" to ScreenSortPreference(SortField.DATE_ADDED, SortDirection.DESC),
                "albums" to ScreenSortPreference(SortField.YEAR, SortDirection.DESC)
            )
        )

        val encoded = json.encodeToString(initial)
        val decoded = json.decodeFromString<AppSettingsSnapshot>(encoded)

        assertEquals(initial.libraryTabOrder, decoded.libraryTabOrder)
        assertEquals(initial.hiddenLibraryTabs, decoded.hiddenLibraryTabs)
        assertFalse(decoded.albumsGridMode)
        assertTrue(decoded.artistsGridMode)
        assertTrue(decoded.albumArtistsGridMode)
        assertTrue(decoded.composersGridMode)
        assertFalse(decoded.artistDetailAlbumsAsList)
        assertEquals(2, decoded.artistDetailTrackSortMode)
        assertFalse(decoded.swipeMiniPlayerToOpenNowPlaying)
        assertFalse(decoded.swipeNowPlayingToClose)
        assertFalse(decoded.lockScreenPlayerEnabled)
        assertFalse(decoded.lyricsShowMiniPlayer)
        assertEquals(LyricsBackgroundMode.ARTWORK, decoded.lyricsBackgroundMode)
        assertEquals(22f, decoded.lyricsFontSizeSp, 0.001f)
        assertFalse(decoded.lyricsAutoScroll)
        assertEquals(SortField.DATE_ADDED, decoded.screenSortPrefs["songs"]?.field)
        assertEquals(SortDirection.DESC, decoded.screenSortPrefs["songs"]?.direction)
    }

    @Test
    fun `default settings enable gestures mini player in lyrics and lock screen player`() {
        val defaults = AppSettingsSnapshot()
        assertTrue(defaults.swipeMiniPlayerToOpenNowPlaying)
        assertTrue(defaults.swipeNowPlayingToClose)
        assertTrue(defaults.swipeArtworkToSkip)
        assertFalse(defaults.keepScreenOnPlayer)
        assertTrue(defaults.showLiveLyricsInPlayer)
        assertTrue(defaults.showTrackNumbersInAlbums)
        assertTrue(defaults.lockScreenPlayerEnabled)
        assertTrue(defaults.lyricsShowMiniPlayer)
        assertEquals(AppFontFamily.SYSTEM_DEFAULT, defaults.themeConfig.fontFamily)
        assertFalse(defaults.lyricsOverlayEnabled)
        assertTrue(defaults.lyricsOverlayOnlyWhenPlaying)
        assertTrue(defaults.lyricsOverlayShowControls)
        assertTrue(defaults.lyricsOverlayShowNextLine)
        assertEquals(0f, defaults.replayGainPreampDb, 0.001f)
        assertEquals(LibraryTabKey.entries, defaults.libraryTabOrder)
        assertTrue(defaults.hiddenLibraryTabs.isEmpty())
        assertEquals(PerformanceMode.AUTO, defaults.performanceMode)
        assertEquals(0f, defaults.stereoBalance, 0.001f)
        assertFalse(defaults.monoAudioEnabled)
        assertEquals(DoubleTapCoverAction.PLAY_PAUSE, defaults.doubleTapCoverAction)
        assertFalse(defaults.shakeToSkipEnabled)
        assertEquals(ThemeTonalStyle.MONOCHROME, defaults.themeConfig.tonalStyle)
        assertEquals(ThemeBaseMode.SYSTEM, defaults.themeConfig.baseMode)
        assertEquals("monochrome_ink", defaults.themeConfig.presetId)
        assertTrue(defaults.autoScanOnLaunch)
    }

    @Test
    fun `font family floating overlay preamp and unhidden settings tab round trip via json`() {
        val initial = AppSettingsSnapshot(
            themeConfig = ThemeConfig(fontFamily = AppFontFamily.EDITORIAL_SERIF),
            hiddenNavItems = AppSettingsSnapshot.defaultHiddenNavItems() - NavDestinationKey.SETTINGS,
            swipeArtworkToSkip = false,
            keepScreenOnPlayer = true,
            showLiveLyricsInPlayer = false,
            showTrackNumbersInAlbums = false,
            lyricsOverlayEnabled = true,
            lyricsOverlayOnlyWhenPlaying = false,
            lyricsOverlayShowControls = false,
            lyricsOverlayShowNextLine = false,
            lyricsOverlayFontSizeSp = 21f,
            lyricsOverlayOpacity = 0.65f,
            lyricsOverlayLocked = true,
            lyricsOverlayX = 120,
            lyricsOverlayY = 480,
            crossfadeSeconds = 5f,
            replayGainPreampDb = 3.5f
        )

        val decoded = json.decodeFromString<AppSettingsSnapshot>(json.encodeToString(initial))

        assertEquals(AppFontFamily.EDITORIAL_SERIF, decoded.themeConfig.fontFamily)
        assertFalse(NavDestinationKey.SETTINGS in decoded.hiddenNavItems)
        assertFalse(decoded.swipeArtworkToSkip)
        assertTrue(decoded.keepScreenOnPlayer)
        assertFalse(decoded.showLiveLyricsInPlayer)
        assertFalse(decoded.showTrackNumbersInAlbums)
        assertTrue(decoded.lyricsOverlayEnabled)
        assertFalse(decoded.lyricsOverlayOnlyWhenPlaying)
        assertFalse(decoded.lyricsOverlayShowControls)
        assertFalse(decoded.lyricsOverlayShowNextLine)
        assertEquals(21f, decoded.lyricsOverlayFontSizeSp, 0.001f)
        assertEquals(0.65f, decoded.lyricsOverlayOpacity, 0.001f)
        assertTrue(decoded.lyricsOverlayLocked)
        assertEquals(120, decoded.lyricsOverlayX)
        assertEquals(480, decoded.lyricsOverlayY)
        assertEquals(5f, decoded.crossfadeSeconds, 0.001f)
        assertEquals(3.5f, decoded.replayGainPreampDb, 0.001f)
    }

    @Test
    fun `litespeed stereo balance shake doubletap and material you settings round trip`() {
        val initial = AppSettingsSnapshot(
            performanceMode = PerformanceMode.LITESPEED,
            stereoBalance = -0.35f,
            monoAudioEnabled = true,
            doubleTapCoverAction = DoubleTapCoverAction.FAVORITE,
            shakeToSkipEnabled = true,
            shakeToSkipThreshold = 14.5f,
            longTrackAutoResumeMin = 15,
            themeConfig = ThemeConfig(
                baseMode = ThemeBaseMode.AMOLED_BLACK,
                tonalStyle = ThemeTonalStyle.EXPRESSIVE,
                useDynamicSystemColors = true
            )
        )

        val decoded = json.decodeFromString<AppSettingsSnapshot>(json.encodeToString(initial))

        assertEquals(PerformanceMode.LITESPEED, decoded.performanceMode)
        assertEquals(-0.35f, decoded.stereoBalance, 0.001f)
        assertTrue(decoded.monoAudioEnabled)
        assertEquals(DoubleTapCoverAction.FAVORITE, decoded.doubleTapCoverAction)
        assertTrue(decoded.shakeToSkipEnabled)
        assertEquals(14.5f, decoded.shakeToSkipThreshold, 0.001f)
        assertEquals(15, decoded.longTrackAutoResumeMin)
        assertEquals(ThemeTonalStyle.EXPRESSIVE, decoded.themeConfig.tonalStyle)
        assertTrue(decoded.themeConfig.useDynamicSystemColors)
    }

    @Test
    fun `stereo balance gains attenuate opposite channel smoothly`() {
        assertEquals(1f, BalanceMonoAudioProcessor.computeLeftGain(0f), 0.001f)
        assertEquals(1f, BalanceMonoAudioProcessor.computeRightGain(0f), 0.001f)

        assertEquals(1f, BalanceMonoAudioProcessor.computeLeftGain(-0.6f), 0.001f)
        assertEquals(0.4f, BalanceMonoAudioProcessor.computeRightGain(-0.6f), 0.001f)

        assertEquals(0.25f, BalanceMonoAudioProcessor.computeLeftGain(0.75f), 0.001f)
        assertEquals(1f, BalanceMonoAudioProcessor.computeRightGain(0.75f), 0.001f)
    }

    @Test
    fun `widget snapshot and actions support extended controls`() {
        val snap = WidgetSnapshot(
            trackId = 42L,
            title = "Midnight City",
            artist = "M83",
            album = "Hurry Up, We're Dreaming",
            formatBadge = "FLAC • 24-bit",
            queuePositionText = "3/12",
            positionMs = 64_000L,
            durationMs = 243_000L,
            isPlaying = true,
            isFavorite = true
        )
        assertEquals("FLAC • 24-bit", snap.formatBadge)
        assertEquals("3/12", snap.queuePositionText)
        assertEquals("com.example.widget.ACTION_SEEK_BACK", CadenceWidgetUpdater.ACTION_SEEK_BACK)
        assertEquals("com.example.widget.ACTION_SEEK_FORWARD", CadenceWidgetUpdater.ACTION_SEEK_FORWARD)
        assertEquals("widget_destination", CadenceWidgetUpdater.EXTRA_WIDGET_DESTINATION)
    }

    @Test
    fun `home layout artist artwork scanner tags and smart shortcuts defaults and json round trip`() {
        val defaults = AppSettingsSnapshot()
        assertEquals(HomeLayoutMode.EDITORIAL, defaults.homeLayoutMode)
        assertEquals(ArtistArtworkStyle.TOP_ALBUM, defaults.artistArtworkStyle)
        assertTrue(defaults.splitArtistNamesEnabled)
        assertTrue(defaults.stripUrlsFromTagsInUi)
        assertTrue(defaults.mergeDuplicateAlbumsIgnoreCase)
        assertTrue(defaults.preferEmbeddedTagsOverMediaStore)
        assertEquals(LyricsStorageMode.EMBEDDED_TAG, defaults.lyricsStorageMode)

        val shortcut = HomeShortcutItem(
            id = HomeShortcutSorter.shortcutId(HomeShortcutKind.ALBUM, "album::1"),
            kind = HomeShortcutKind.ALBUM,
            title = "Discovery",
            targetKey = "album::1",
            extraMeta = "content://media/external/audio/albumart/1",
            isPinned = true,
            useCount = 7,
            lastUsedAt = 1_700_000_000_000L,
            isRemoved = false,
            isUserAdded = true
        )
        val initial = AppSettingsSnapshot(
            homeLayoutMode = HomeLayoutMode.DASHBOARD,
            artistArtworkStyle = ArtistArtworkStyle.FIRST_LETTER,
            splitArtistNamesEnabled = false,
            stripUrlsFromTagsInUi = false,
            mergeDuplicateAlbumsIgnoreCase = false,
            preferEmbeddedTagsOverMediaStore = false,
            gridColumnCount = 3,
            collectionSortModes = mapOf(
                "albums" to CollectionSortOption.YEAR_DESC,
                "artists" to CollectionSortOption.TRACK_COUNT_DESC
            ),
            lastVisitedPageKey = "album::Discovery",
            lastVisitedPageLabel = "Discovery",
            artistArtworkOverrides = mapOf("daft punk" to "https://example.com/daft.jpg"),
            homeShortcuts = listOf(shortcut)
        )

        val decoded = json.decodeFromString<AppSettingsSnapshot>(json.encodeToString(initial))

        assertEquals(HomeLayoutMode.DASHBOARD, decoded.homeLayoutMode)
        assertEquals(ArtistArtworkStyle.FIRST_LETTER, decoded.artistArtworkStyle)
        assertFalse(decoded.splitArtistNamesEnabled)
        assertFalse(decoded.stripUrlsFromTagsInUi)
        assertFalse(decoded.mergeDuplicateAlbumsIgnoreCase)
        assertFalse(decoded.preferEmbeddedTagsOverMediaStore)
        assertEquals(3, decoded.gridColumnCount)
        assertEquals(CollectionSortOption.YEAR_DESC, decoded.collectionSortModes["albums"])
        assertEquals(CollectionSortOption.TRACK_COUNT_DESC, decoded.collectionSortModes["artists"])
        assertEquals("album::Discovery", decoded.lastVisitedPageKey)
        assertEquals("Discovery", decoded.lastVisitedPageLabel)
        assertEquals("https://example.com/daft.jpg", decoded.artistArtworkOverrides["daft punk"])
        assertEquals(listOf(shortcut), decoded.homeShortcuts)
    }

    @Test
    fun `home shortcut sorter merges defaults prioritizes pinned and usage and respects removals`() {
        val now = 1_750_000_000_000L
        val lastTrackId = HomeShortcutSorter.shortcutId(HomeShortcutKind.LAST_TRACK, "last_track")
        val eqId = HomeShortcutSorter.shortcutId(HomeShortcutKind.TOOL, "eq")
        val unplayedId = HomeShortcutSorter.shortcutId(HomeShortcutKind.ACTION, "unplayed")
        val trimmerId = HomeShortcutSorter.shortcutId(HomeShortcutKind.TOOL, "trimmer")

        val persisted = listOf(
            HomeShortcutItem(
                id = eqId,
                kind = HomeShortcutKind.TOOL,
                title = "Equalizer",
                targetKey = "eq",
                isPinned = false,
                useCount = 12,
                lastUsedAt = now - 60_000L
            ),
            HomeShortcutItem(
                id = trimmerId,
                kind = HomeShortcutKind.TOOL,
                title = "Audio Trimmer",
                targetKey = "trimmer",
                isPinned = true,
                useCount = 1,
                lastUsedAt = now - 3_600_000L
            ),
            HomeShortcutItem(
                id = unplayedId,
                kind = HomeShortcutKind.ACTION,
                title = "Unplayed",
                targetKey = "unplayed",
                isRemoved = true
            )
        )
        val dynamic = listOf(
            HomeShortcutItem(
                id = lastTrackId,
                kind = HomeShortcutKind.LAST_TRACK,
                title = "Time",
                targetKey = "last_track",
                extraMeta = "101"
            )
        )

        val merged = HomeShortcutSorter.mergeWithDefaults(persisted, dynamic)
        assertTrue(HomeShortcutSorter.hasRemovedDefaults(merged))
        assertEquals("Time", merged.first { it.id == lastTrackId }.title)
        assertEquals("101", merged.first { it.id == lastTrackId }.extraMeta)

        val sorted = HomeShortcutSorter.sortActiveShortcuts(merged, nowMs = now)
        assertFalse(sorted.any { it.id == unplayedId })
        assertEquals(trimmerId, sorted[0].id)
        val lastTrackIdx = sorted.indexOfFirst { it.id == lastTrackId }
        val eqIdx = sorted.indexOfFirst { it.id == eqId }
        val shuffleIdx = sorted.indexOfFirst { it.targetKey == "shuffle_albums" }
        assertTrue(lastTrackIdx in 1 until eqIdx)
        assertTrue(eqIdx in 2 until shuffleIdx)
    }

    @Test
    fun `expanded gesture preferences preserve defaults and round trip via json`() {
        val defaults = AppSettingsSnapshot()
        assertTrue(defaults.swipeTrackRowActionsEnabled)
        assertTrue(defaults.swipeCollectionRowActionsEnabled)
        assertTrue(defaults.swipeLibraryTabsEnabled)
        assertTrue(defaults.doubleTapHeaderScrollTopEnabled)
        assertTrue(defaults.doubleTapSliderResetEnabled)
        assertTrue(defaults.pinchLyricsToZoomEnabled)
        assertTrue(defaults.hapticFeedbackEnabled)
        assertTrue(defaults.storyEdgeTapNavEnabled)

        val customized = AppSettingsSnapshot(
            swipeTrackRowActionsEnabled = false,
            swipeCollectionRowActionsEnabled = false,
            swipeLibraryTabsEnabled = false,
            doubleTapHeaderScrollTopEnabled = false,
            doubleTapSliderResetEnabled = false,
            pinchLyricsToZoomEnabled = false,
            hapticFeedbackEnabled = false,
            storyEdgeTapNavEnabled = false
        )
        val decoded = json.decodeFromString<AppSettingsSnapshot>(json.encodeToString(customized))
        assertFalse(decoded.swipeTrackRowActionsEnabled)
        assertFalse(decoded.swipeCollectionRowActionsEnabled)
        assertFalse(decoded.swipeLibraryTabsEnabled)
        assertFalse(decoded.doubleTapHeaderScrollTopEnabled)
        assertFalse(decoded.doubleTapSliderResetEnabled)
        assertFalse(decoded.pinchLyricsToZoomEnabled)
        assertFalse(decoded.hapticFeedbackEnabled)
        assertFalse(decoded.storyEdgeTapNavEnabled)
    }

    @Test
    fun `navbar presets default to Main four-tab layout and include Essential three-tab layout`() {
        val defaults = AppSettingsSnapshot()
        val defaultVisible = defaults.navOrder.filter { it !in defaults.hiddenNavItems }
        assertEquals(
            listOf(
                NavDestinationKey.HOME,
                NavDestinationKey.LIBRARY,
                NavDestinationKey.SEARCH,
                NavDestinationKey.SETTINGS
            ),
            defaultVisible
        )
        assertEquals(NavBarLayoutPresets.MAIN, NavBarLayoutPresets.activeOrNull(defaults.navOrder, defaults.hiddenNavItems))

        val essential = NavBarLayoutPresets.ESSENTIAL_3
        val essentialVisible = essential.fullOrder.filter { it !in essential.hidden }
        assertEquals(
            listOf(
                NavDestinationKey.HOME,
                NavDestinationKey.SEARCH,
                NavDestinationKey.SETTINGS
            ),
            essentialVisible
        )
        assertEquals(essential, NavBarLayoutPresets.activeOrNull(essential.fullOrder, essential.hidden))
    }

    @Test
    fun `fab defaults use play for playlists and mixes and shuffle for home artist album`() {
        val defaults = AppSettingsSnapshot()
        assertEquals(HomeCreateFabAction.CREATE_PLAYLIST, defaults.homeCreateFabAction)
        assertEquals(SearchFabAction.SMART_SEARCH, defaults.searchSmartFabAction)
        assertEquals(PlayShuffleFabAction.SHUFFLE, defaults.playShuffleFabActionFor(PlayShuffleFabPage.HOME))
        assertEquals(PlayShuffleFabAction.SHUFFLE, defaults.playShuffleFabActionFor(PlayShuffleFabPage.ARTIST))
        assertEquals(PlayShuffleFabAction.SHUFFLE, defaults.playShuffleFabActionFor(PlayShuffleFabPage.ALBUM))
        assertEquals(PlayShuffleFabAction.PLAY, defaults.playShuffleFabActionFor(PlayShuffleFabPage.PLAYLIST))
        assertEquals(PlayShuffleFabAction.PLAY, defaults.playShuffleFabActionFor(PlayShuffleFabPage.MIXES))

        val customized = defaults
            .copy(
                homeCreateFabAction = HomeCreateFabAction.CREATE_SMART_PLAYLIST,
                searchSmartFabAction = SearchFabAction.SHUFFLE_MATCHES
            )
            .withPlayShuffleFabAction(PlayShuffleFabPage.HOME, PlayShuffleFabAction.PLAY)
            .withPlayShuffleFabAction(PlayShuffleFabPage.ARTIST, PlayShuffleFabAction.PLAY_NEXT)
            .withPlayShuffleFabAction(PlayShuffleFabPage.ALBUM, PlayShuffleFabAction.ADD_TO_QUEUE)
            .withPlayShuffleFabAction(PlayShuffleFabPage.PLAYLIST, PlayShuffleFabAction.SHUFFLE)
            .withPlayShuffleFabAction(PlayShuffleFabPage.MIXES, PlayShuffleFabAction.HIDDEN)

        val decoded = json.decodeFromString<AppSettingsSnapshot>(json.encodeToString(customized))
        assertEquals(HomeCreateFabAction.CREATE_SMART_PLAYLIST, decoded.homeCreateFabAction)
        assertEquals(SearchFabAction.SHUFFLE_MATCHES, decoded.searchSmartFabAction)
        assertEquals(PlayShuffleFabAction.PLAY, decoded.playShuffleFabActionFor(PlayShuffleFabPage.HOME))
        assertEquals(PlayShuffleFabAction.PLAY_NEXT, decoded.playShuffleFabActionFor(PlayShuffleFabPage.ARTIST))
        assertEquals(PlayShuffleFabAction.ADD_TO_QUEUE, decoded.playShuffleFabActionFor(PlayShuffleFabPage.ALBUM))
        assertEquals(PlayShuffleFabAction.SHUFFLE, decoded.playShuffleFabActionFor(PlayShuffleFabPage.PLAYLIST))
        assertEquals(PlayShuffleFabAction.HIDDEN, decoded.playShuffleFabActionFor(PlayShuffleFabPage.MIXES))

        val reset = decoded.withDefaultFabActions()
        assertEquals(defaults.homeCreateFabAction, reset.homeCreateFabAction)
        assertEquals(defaults.searchSmartFabAction, reset.searchSmartFabAction)
        assertEquals(PlayShuffleFabAction.SHUFFLE, reset.homePlayFabAction)
        assertEquals(PlayShuffleFabAction.SHUFFLE, reset.artistPlayFabAction)
        assertEquals(PlayShuffleFabAction.SHUFFLE, reset.albumPlayFabAction)
        assertEquals(PlayShuffleFabAction.PLAY, reset.playlistPlayFabAction)
        assertEquals(PlayShuffleFabAction.PLAY, reset.mixesPlayFabAction)
    }
}


