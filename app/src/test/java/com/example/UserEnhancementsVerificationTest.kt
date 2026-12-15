package com.example

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.ResolveInfo
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.ThemeConfig
import com.example.core.model.ThemeTonalStyle
import com.example.core.util.BackgroundReliabilityHelper
import com.example.data.db.AlbumSummary
import com.example.data.db.ArtistSummary
import com.example.data.db.DEMO_URI_PREFIX
import com.example.data.db.LyricsEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.TrackEntity
import com.example.ui.components.ArtistCardGridItem
import com.example.ui.components.CadenceAlbumCard
import com.example.ui.components.PlaylistCardGridItem
import com.example.ui.components.TrackCardGridItem
import com.example.ui.screens.CadenceStartupLandingScreen
import com.example.ui.screens.FirstTimeSetupScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.TrackCollectionDetailScreen
import com.example.ui.theme.CadenceTheme
import com.example.ui.theme.resolveCadenceTonalPalette
import com.example.ui.viewmodel.MainViewModel
import com.example.widget.CadenceWidgetUpdater
import com.example.widget.WidgetQueueRow
import com.example.widget.WidgetSnapshot
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class UserEnhancementsVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun defaultThemeEnablesSystemMaterialYouOnAndroid12Plus() {
        val defaults = ThemeConfig()
        assertTrue(defaults.useDynamicSystemColors)
        assertEquals("monochrome_ink", defaults.presetId)
        assertEquals(ThemeTonalStyle.MONOCHROME, defaults.tonalStyle)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val dynamicPalette = resolveCadenceTonalPalette(context, defaults, systemDarkOverride = true)
        val staticMonochrome = resolveCadenceTonalPalette(
            context,
            defaults.copy(useDynamicSystemColors = false),
            systemDarkOverride = true
        )
        // On API 34, system seeds drive primary color rather than static monochrome fallback
        assertNotEquals(staticMonochrome.primary, dynamicPalette.primary)
    }

    @Test
    fun nowPlayingMiniLyricViewerShowsSyncedOnlyAndFullscreenButtonNearOverflow() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)
        val trackId = runBlocking {
            val id = app.container.database.trackDao().insertNewTracks(
                listOf(
                    TrackEntity(
                        contentUri = "${DEMO_URI_PREFIX}mini_lyrics_test",
                        title = "Solaris",
                        artist = "Vektor",
                        album = "Horizon",
                        durationMs = 200_000L
                    )
                )
            ).first()
            app.container.database.lyricsDao().upsertLyrics(
                LyricsEntity(
                    trackId = id,
                    fallbackKey = "solaris|vektor",
                    plainLyrics = "Plain-only chorus line should stay hidden",
                    syncedLrc = "[00:02.00]Synced opening verse\n[00:10.00]Synced bright refrain",
                    isSynced = true
                )
            )
            id
        }
        val track = runBlocking { app.container.database.trackDao().getTrackById(trackId)!! }
        vm.container.playerConnection.playTracks(listOf(track), 0)

        var openedLyricsForTrackId: Long? = null

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig(useDynamicSystemColors = false)) {
                NowPlayingScreen(
                    viewModel = vm,
                    artworkPalette = null,
                    onBack = {},
                    onOpenQueue = {},
                    onOpenLyrics = { openedLyricsForTrackId = it },
                    onOpenEqualizer = {},
                    onOpenTagEditor = {},
                    onOpenAlbum = { _, _ -> },
                    onOpenArtist = {},
                    onAddToPlaylist = {},
                    onRenameTrack = {},
                    onDeleteTrack = {}
                )
            }
        }

        // Tap artwork to flip into mini lyric viewer (waits past double-tap timeout)
        composeRule.onNodeWithContentDescription("Solaris artwork").performTouchInput { click() }
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()

        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithText("Synced opening verse").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Synced opening verse").assertIsDisplayed()
        composeRule.onNodeWithText("Plain-only chorus line should stay hidden").assertDoesNotExist()

        val editBtn = composeRule.onNodeWithTag("np_inline_lyrics_edit").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Edit lyrics").assertIsDisplayed()
        composeRule.onNodeWithText("EDIT").assertDoesNotExist()
        val fullscreenBtn = composeRule.onNodeWithTag("np_inline_lyrics_fullscreen").assertIsDisplayed()
        val moreBtn = composeRule.onNodeWithTag("np_inline_lyrics_more").assertIsDisplayed()
        assertTrue(editBtn.getUnclippedBoundsInRoot().right <= fullscreenBtn.getUnclippedBoundsInRoot().left + 8.dp)
        assertTrue(fullscreenBtn.getUnclippedBoundsInRoot().right <= moreBtn.getUnclippedBoundsInRoot().left + 8.dp)

        fullscreenBtn.performClick()
        assertEquals(trackId, openedLyricsForTrackId)
    }

    @Test
    fun nowPlayingHoldingNextContinuouslyScrubsProgressWithSpeedBadge() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)
        val track = TrackEntity(
            id = 707L,
            contentUri = "${DEMO_URI_PREFIX}scrub_707",
            title = "Long Odyssey",
            artist = "Tempo",
            album = "Test",
            durationMs = 240_000L
        )
        vm.container.playerConnection.playTracks(listOf(track), 0)
        vm.container.playerConnection.seekTo(10_000L)

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig(useDynamicSystemColors = false)) {
                NowPlayingScreen(
                    viewModel = vm,
                    artworkPalette = null,
                    onBack = {},
                    onOpenQueue = {},
                    onOpenLyrics = {},
                    onOpenEqualizer = {},
                    onOpenTagEditor = {},
                    onOpenAlbum = { _, _ -> },
                    onOpenArtist = {},
                    onAddToPlaylist = {},
                    onRenameTrack = {},
                    onDeleteTrack = {}
                )
            }
        }

        composeRule.waitForIdle()
        val startPos = vm.playbackProgress.value.positionMs
        val idleTimeRowSize = composeRule.onNodeWithTag("np_seek_time_row").fetchSemanticsNode().size
        val idleSeekbarSize = composeRule.onNodeWithTag("np_seekbar").fetchSemanticsNode().size

        composeRule.onNodeWithTag("np_next").performTouchInput {
            down(center)
        }
        composeRule.mainClock.advanceTimeBy(1_200L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("np_scrub_speed_badge").assertIsDisplayed()
        val scrubTimeRowSize = composeRule.onNodeWithTag("np_seek_time_row").fetchSemanticsNode().size
        val scrubSeekbarSize = composeRule.onNodeWithTag("np_seekbar").fetchSemanticsNode().size
        assertEquals(idleTimeRowSize, scrubTimeRowSize)
        assertEquals(idleSeekbarSize, scrubSeekbarSize)

        composeRule.onNodeWithTag("np_next").performTouchInput {
            up()
        }
        composeRule.waitForIdle()

        val forwardPos = vm.playbackProgress.value.positionMs
        assertTrue(
            "Expected continuous scrub to advance position significantly beyond $startPos, got $forwardPos",
            forwardPos >= startPos + 4_000L
        )
        composeRule.onNodeWithTag("np_scrub_speed_badge").assertDoesNotExist()

        // Holding np_prev continuously rewinds playback backward
        composeRule.onNodeWithTag("np_prev").performTouchInput {
            down(center)
        }
        composeRule.mainClock.advanceTimeBy(900L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("np_scrub_speed_badge").assertIsDisplayed()

        composeRule.onNodeWithTag("np_prev").performTouchInput {
            up()
        }
        composeRule.waitForIdle()

        val rewindPos = vm.playbackProgress.value.positionMs
        assertTrue(
            "Expected continuous rewind to move position significantly before $forwardPos, got $rewindPos",
            rewindPos <= forwardPos - 2_000L
        )
        composeRule.onNodeWithTag("np_scrub_speed_badge").assertDoesNotExist()
    }

    @Test
    fun firstTimeSetupScreenRendersRecapStoryProgressAndAdvancesSteps() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig(useDynamicSystemColors = false)) {
                FirstTimeSetupScreen(
                    viewModel = vm,
                    onFinishSetup = {}
                )
            }
        }

        composeRule.onNodeWithTag("first_time_setup_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("setup_story_progress_0").assertIsDisplayed()
        composeRule.onNodeWithTag("setup_story_progress_7").assertIsDisplayed()
        composeRule.onNodeWithText("Your Sound Stage, Zero Clutter").assertIsDisplayed()

        composeRule.onNodeWithTag("setup_primary_button").performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Point to Your Soundtracks").assertIsDisplayed()
    }

    @Test
    fun collectionDetailShowsCoverArtKeepsHeightAndAllowsMultiselectInReorderMode() {
        val tracks = listOf(
            TrackEntity(id = 101L, contentUri = "content://audio/101", title = "First Mix Track", artist = "Artist One", album = "Alb 1", durationMs = 190_000L),
            TrackEntity(id = 102L, contentUri = "content://audio/102", title = "Second Mix Track", artist = "Artist Two", album = "Alb 2", durationMs = 210_000L)
        )

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig(useDynamicSystemColors = false)) {
                TrackCollectionDetailScreen(
                    title = "Evening Vibes",
                    subtitle = "2 tracks",
                    tracks = tracks,
                    currentTrackId = null,
                    onBack = {},
                    onPlayAll = { _, _ -> },
                    onPlayNext = {},
                    onQueueTracks = {},
                    onAddToPlaylist = {},
                    onBatchTagEdit = {},
                    onShareTracks = {},
                    onToggleFavorite = {},
                    onTrackMore = {},
                    onReorderTracks = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("track_row_101").performScrollTo().assertIsDisplayed()
        // Cover art renders in place of leading track index numbers
        composeRule.onNodeWithContentDescription("First Mix Track").assertIsDisplayed()
        composeRule.onNodeWithText("1").assertDoesNotExist()
        val normalHeightPx = composeRule.onNodeWithTag("track_row_101").fetchSemanticsNode().size.height

        // Long-pressing starts multi-select and also reveals grab icons in sortable lists
        composeRule.onNodeWithTag("track_row_101").performTouchInput { longClick() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1 selected").assertIsDisplayed()
        composeRule.onNodeWithTag("playlist_drag_handle_0").assertIsDisplayed()
        composeRule.onNodeWithTag("playlist_drag_handle_1").assertIsDisplayed()

        composeRule.onNodeWithTag("track_row_102").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2 selected").assertIsDisplayed()
        composeRule.onNodeWithTag("playlist_drag_handle_0").assertIsDisplayed()
        composeRule.onNodeWithTag("playlist_drag_handle_1").assertIsDisplayed()

        // Deselecting returns to non-reorder state; toggling reorder mode still keeps exact row height
        composeRule.onNodeWithTag("track_row_102").performClick()
        composeRule.onNodeWithTag("track_row_101").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("playlist_reorder_toggle").performClick()
        composeRule.waitForIdle()
        val handleNode = composeRule.onNodeWithTag("playlist_drag_handle_0").fetchSemanticsNode()
        val rowNode = composeRule.onNodeWithTag("track_row_101").fetchSemanticsNode()
        assertTrue(
            "Expected playlist_drag_handle_0 to have non-zero size and visible bounds, got handle=${handleNode.boundsInRoot}, row=${rowNode.boundsInRoot}",
            handleNode.size.width > 0 && handleNode.size.height > 0
        )
        composeRule.onNodeWithTag("playlist_drag_handle_0").performScrollTo().assertIsDisplayed()
        val reorderHeightPx = composeRule.onNodeWithTag("track_row_101").fetchSemanticsNode().size.height
        assertEquals(
            "Expected reorder row height ($reorderHeightPx) to equal normal row height ($normalHeightPx)",
            normalHeightPx,
            reorderHeightPx
        )
    }

    @Test
    fun nowPlayingSwipingCoverArtSkipsBetweenTracks() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)
        val tracks = listOf(
            TrackEntity(id = 801L, contentUri = "${DEMO_URI_PREFIX}swipe_801", title = "First Horizon", artist = "Sky", album = "Arc", durationMs = 180_000L),
            TrackEntity(id = 802L, contentUri = "${DEMO_URI_PREFIX}swipe_802", title = "Second Horizon", artist = "Sky", album = "Arc", durationMs = 180_000L)
        )
        vm.container.playerConnection.playTracks(tracks, 0)

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig(useDynamicSystemColors = false)) {
                NowPlayingScreen(
                    viewModel = vm,
                    artworkPalette = null,
                    onBack = {},
                    onOpenQueue = {},
                    onOpenLyrics = {},
                    onOpenEqualizer = {},
                    onOpenTagEditor = {},
                    onOpenAlbum = { _, _ -> },
                    onOpenArtist = {},
                    onAddToPlaylist = {},
                    onRenameTrack = {},
                    onDeleteTrack = {}
                )
            }
        }

        composeRule.waitForIdle()
        assertEquals(801L, vm.playbackState.value.currentTrack?.id)

        composeRule.onNodeWithTag("np_cover_art").performTouchInput { swipeLeft() }
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        assertEquals(802L, vm.playbackState.value.currentTrack?.id)

        composeRule.onNodeWithTag("np_cover_art").performTouchInput { swipeRight() }
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        assertEquals(801L, vm.playbackState.value.currentTrack?.id)
    }

    @Test
    fun multiSelectGridCardsKeepThreeDotMenusVisibleAndClickable() {
        var trackMoreClicks = 0
        var albumMoreClicks = 0
        var artistMoreClicks = 0
        var playlistMoreClicks = 0

        val sampleTrack = TrackEntity(
            id = 501L,
            contentUri = "content://audio/501",
            title = "Neon Skyline",
            artist = "Drive",
            album = "Nightfall",
            durationMs = 180_000L
        )
        val sampleAlbum = AlbumSummary(
            album = "Nightfall",
            albumArtist = "Drive",
            albumId = 10L,
            year = 2024,
            trackCount = 8,
            totalDurationMs = 1_440_000L,
            artworkUri = null,
            fallbackContentUri = null
        )
        val sampleArtist = ArtistSummary(
            artist = "Drive",
            albumCount = 2,
            trackCount = 12,
            artworkUri = null,
            fallbackContentUri = null
        )

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig(useDynamicSystemColors = false)) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    TrackCardGridItem(
                        track = sampleTrack,
                        isPlayingCurrent = false,
                        isSelected = true,
                        selectionMode = true,
                        onClick = {},
                        onMoreClick = { trackMoreClicks++ }
                    )
                    CadenceAlbumCard(
                        album = sampleAlbum,
                        isSelected = true,
                        selectionActive = true,
                        onToggleCheck = {},
                        onClick = {},
                        onMoreClick = { albumMoreClicks++ }
                    )
                    ArtistCardGridItem(
                        artist = sampleArtist,
                        isSelected = true,
                        selectionActive = true,
                        onClick = {},
                        onLongClick = {},
                        onToggleCheck = {},
                        onMoreClick = { artistMoreClicks++ }
                    )
                    PlaylistCardGridItem(
                        title = "Roadtrip",
                        subtitle = "5 tracks",
                        isSelected = true,
                        selectionMode = true,
                        onClick = {},
                        onMoreClick = { playlistMoreClicks++ }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("track_card_more_501").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("album_card_more_Nightfall").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("artist_card_more_Drive").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("playlist_card_more_Roadtrip").performScrollTo().assertIsDisplayed().performClick()

        assertEquals(1, trackMoreClicks)
        assertEquals(1, albumMoreClicks)
        assertEquals(1, artistMoreClicks)
        assertEquals(1, playlistMoreClicks)
    }

    @Test
    fun deduplicatePlaylistRemovesNormalizedTitleArtistDuplicates() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)

        val playlistId = runBlocking {
            val db = app.container.database
            val insertedIds = db.trackDao().insertNewTracks(
                listOf(
                    TrackEntity(contentUri = "${DEMO_URI_PREFIX}dup_1", title = "Starlight", artist = "Muse", album = "Black Holes", durationMs = 240_000L),
                    TrackEntity(contentUri = "${DEMO_URI_PREFIX}dup_2", title = "Starlight", artist = "Muse", album = "Live Remaster", durationMs = 242_000L),
                    TrackEntity(contentUri = "${DEMO_URI_PREFIX}uniq_3", title = "Hysteria", artist = "Muse", album = "Absolution", durationMs = 227_000L)
                )
            )
            val pid = db.playlistDao().insertPlaylist(PlaylistEntity(name = "Dup Test List"))
            db.playlistDao().replacePlaylistTracks(pid, insertedIds)
            pid
        }

        vm.deduplicatePlaylist(playlistId)

        val deadline = System.currentTimeMillis() + 5_000L
        var remaining = runBlocking { app.container.database.playlistDao().getPlaylistTracksOnce(playlistId) }
        while (remaining.size != 2 && System.currentTimeMillis() < deadline) {
            Thread.sleep(50L)
            remaining = runBlocking { app.container.database.playlistDao().getPlaylistTracksOnce(playlistId) }
        }
        assertEquals(2, remaining.size)
        assertEquals(listOf("Starlight", "Hysteria"), remaining.map { it.title })
    }

    @Test
    fun warmingLoadingScreenIsMinimalWithLogoAndBottomOctaveLabel() {
        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig(useDynamicSystemColors = false)) {
                CadenceStartupLandingScreen(statusText = "Preparing audio engine & library...", isLiteSpeed = true)
            }
        }

        composeRule.onNodeWithTag("startup_landing_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("startup_landing_logo").assertIsDisplayed()
        composeRule.onNodeWithTag("startup_landing_app_name").assertIsDisplayed()
        composeRule.onNodeWithText("OCTAVE").assertIsDisplayed()
        composeRule.onNodeWithText("Preparing audio engine & library...").assertDoesNotExist()
        composeRule.onNodeWithText("HI-RES OFFLINE AUDIO STUDIO").assertDoesNotExist()
    }

    @Test
    fun reliabilitySetupShowsDefaultPlayerOptionAndDirectBatteryCandidates() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)

        val candidates = BackgroundReliabilityHelper.buildDirectAppBatterySettingsCandidates(app)
        assertTrue(candidates.any { it.action == "android.settings.APP_BATTERY_USAGE" })
        assertTrue(
            candidates.any {
                it.action == Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS &&
                    it.getStringExtra(android.content.Intent.EXTRA_PACKAGE_NAME) == app.packageName
            }
        )

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig(useDynamicSystemColors = false)) {
                FirstTimeSetupScreen(
                    viewModel = vm,
                    onFinishSetup = {}
                )
            }
        }

        // Advance to Step 3 (Reliability)
        composeRule.onNodeWithTag("setup_primary_button").performClick()
        composeRule.onNodeWithTag("setup_primary_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("setup_default_player_btn")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun homeScreenShowsDefaultPlayerTipBannerAndDismissesCleanly() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)
        runBlocking {
            app.container.database.trackDao().insertNewTracks(
                listOf(
                    TrackEntity(
                        contentUri = "${DEMO_URI_PREFIX}home_tip_track",
                        title = "Midnight",
                        artist = "M83",
                        album = "Hurry Up",
                        durationMs = 240_000L
                    )
                )
            )
            app.container.settingsRepository.updateSettings {
                it.copy(developerDemoModeEnabled = false, hasDismissedDefaultPlayerTip = false)
            }
        }

        val otherComponent = ComponentName("com.other.music", "com.other.music.PlayerActivity")
        val audioFilter = android.content.IntentFilter(Intent.ACTION_VIEW).apply {
            addCategory(Intent.CATEGORY_DEFAULT)
            addDataScheme("content")
            addDataType("audio/*")
        }
        val shadowPm = org.robolectric.Shadows.shadowOf(app.packageManager)
        shadowPm.addActivityIfNotPresent(otherComponent)
        shadowPm.addIntentFilterForActivity(otherComponent, audioFilter)
        @Suppress("DEPRECATION")
        app.packageManager.addPreferredActivity(
            audioFilter,
            android.content.IntentFilter.MATCH_CATEGORY_TYPE,
            arrayOf(otherComponent),
            otherComponent
        )
        assertFalse(
            com.example.core.util.DefaultPlayerHelper.inspectDefaultMusicPlayer(app, null).plan
                is com.example.core.util.DefaultPlayerPlan.AlreadyDefault
        )

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig(useDynamicSystemColors = false)) {
                HomeScreen(
                    viewModel = vm,
                    hasAudioPermission = true,
                    onRequestAudioPermission = {},
                    onOpenAlbum = {},
                    onOpenArtist = {},
                    onOpenPlaylist = {},
                    onOpenFolder = {},
                    onOpenLibraryTab = {},
                    onOpenGeneratedMix = {},
                    onOpenEqualizer = {},
                    onOpenNowPlaying = {},
                    onOpenQueue = {},
                    onTrackMore = {},
                    onAlbumMore = {},
                    onPlaylistMore = {},
                    onCollectionMore = {}
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithTag("home_default_player_hint_banner")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("home_default_player_hint_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("home_default_player_hint_action_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("home_default_player_hint_dismiss_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.settings.value.hasDismissedDefaultPlayerTip &&
                composeRule.onAllNodesWithTag("home_default_player_hint_banner")
                    .fetchSemanticsNodes().isEmpty()
        }
        assertTrue(vm.settings.value.hasDismissedDefaultPlayerTip)
    }

    @Test
    fun widgetSnapshotPreservesFullQueueRowsAndQueueAction() {
        val rows = listOf(
            WidgetQueueRow(index = 0, trackId = 1L, title = "Track A", artist = "Artist A", durationText = "3:10", isCurrent = true),
            WidgetQueueRow(index = 1, trackId = 2L, title = "Track B", artist = "Artist B", durationText = "4:05", isCurrent = false)
        )
        val snap = WidgetSnapshot(
            trackId = 1L,
            title = "Track A",
            artist = "Artist A",
            queueItems = rows
        )
        assertEquals(2, snap.queueItems.size)
        assertEquals(0, snap.queueItems[0].index)
        assertTrue(snap.queueItems[0].isCurrent)
        assertFalse(snap.queueItems[1].isCurrent)
        assertEquals("com.example.widget.ACTION_PLAY_QUEUE_INDEX", CadenceWidgetUpdater.ACTION_PLAY_QUEUE_INDEX)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class LegacyAndroidMonochromeFallbackTest {

    @Test
    fun olderAndroidWithoutMaterialYouAutomaticallyUsesMonochromeFallback() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val defaults = ThemeConfig()
        val resolved = resolveCadenceTonalPalette(context, defaults, systemDarkOverride = true)
        val explicitMonochrome = resolveCadenceTonalPalette(
            context,
            defaults.copy(useDynamicSystemColors = false),
            systemDarkOverride = true
        )
        assertEquals(explicitMonochrome.primary, resolved.primary)
        assertEquals(explicitMonochrome.secondary, resolved.secondary)
        assertEquals(explicitMonochrome.tonalSurface, resolved.tonalSurface)
    }
}
