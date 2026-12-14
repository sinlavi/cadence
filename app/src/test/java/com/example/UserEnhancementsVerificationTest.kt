package com.example

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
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
import com.example.data.db.DEMO_URI_PREFIX
import com.example.data.db.LyricsEntity
import com.example.data.db.TrackEntity
import com.example.ui.screens.FirstTimeSetupScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.TrackCollectionDetailScreen
import com.example.ui.theme.CadenceTheme
import com.example.ui.theme.resolveCadenceTonalPalette
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
