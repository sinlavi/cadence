package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.ThemeConfig
import com.example.core.util.StorageAccessHelper
import com.example.data.db.DEMO_URI_PREFIX
import com.example.data.db.LyricsEntity
import com.example.data.db.TrackEntity
import com.example.player.AudioEffectsController
import com.example.ui.components.DragReorderHandle
import com.example.ui.components.dragReorderItem
import com.example.ui.components.rememberDragReorderListState
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.QueueScreen
import com.example.ui.screens.TrackCollectionDetailScreen
import com.example.ui.theme.CadenceTheme
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class UserFixesVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun portraitInlineLyricViewerSpansFullWidth() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)
        val trackId = runBlocking {
            val id = app.container.database.trackDao().insertNewTracks(
                listOf(
                    TrackEntity(
                        contentUri = "${DEMO_URI_PREFIX}full_width_lyrics",
                        title = "Wide Horizon",
                        artist = "Composer",
                        album = "Canvas",
                        durationMs = 180_000L
                    )
                )
            ).first()
            app.container.database.lyricsDao().upsertLyrics(
                LyricsEntity(
                    trackId = id,
                    fallbackKey = "wide horizon|composer",
                    plainLyrics = "Line 1\nLine 2\nLine 3",
                    syncedLrc = "[00:02.00]Line 1\n[00:06.00]Line 2\n[00:10.00]Line 3",
                    isSynced = true
                )
            )
            id
        }
        val track = runBlocking { app.container.database.trackDao().getTrackById(trackId)!! }
        vm.container.playerConnection.playTracks(listOf(track), 0)

        composeRule.setContent {
            Box(modifier = Modifier.size(width = 400.dp, height = 800.dp)) {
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
                        onAddToPlaylist = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        val coverBounds = composeRule.onNodeWithTag("np_cover_art").getUnclippedBoundsInRoot()
        val coverWidth = coverBounds.right - coverBounds.left

        composeRule.onNodeWithTag("np_cover_art").performTouchInput { click() }
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()

        val lyricsBounds = composeRule.onNodeWithTag("np_inline_lyrics_overlay").getUnclippedBoundsInRoot()
        val lyricsWidth = lyricsBounds.right - lyricsBounds.left
        assertTrue(
            "Expected inline lyrics width ($lyricsWidth) to exceed square cover width ($coverWidth) and fill screen (~400.dp)",
            lyricsWidth > coverWidth && lyricsWidth >= 395.dp
        )
    }

    @Test
    fun queueScreenDragToReorderMovesTrackAndPersists() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)
        val insertedIds = runBlocking {
            val ids = app.container.database.trackDao().insertNewTracks(
                listOf(
                    TrackEntity(contentUri = "${DEMO_URI_PREFIX}q_1", title = "Queue Alpha", artist = "A", album = "Q", durationMs = 150_000L),
                    TrackEntity(contentUri = "${DEMO_URI_PREFIX}q_2", title = "Queue Beta", artist = "B", album = "Q", durationMs = 160_000L),
                    TrackEntity(contentUri = "${DEMO_URI_PREFIX}q_3", title = "Queue Gamma", artist = "C", album = "Q", durationMs = 170_000L)
                )
            )
            app.container.database.queueDao().replaceQueue(ids)
            ids
        }

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig(useDynamicSystemColors = false)) {
                QueueScreen(
                    viewModel = vm,
                    onBack = {},
                    onAddTracksToPlaylist = {},
                    onOpenTagEditor = {},
                    onTrackMore = {}
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithContentDescription("Queue item actions").fetchSemanticsNodes().size >= 3
        }

        val firstBounds = composeRule.onNodeWithTag("queue_drag_handle_0").getUnclippedBoundsInRoot()
        val secondBounds = composeRule.onNodeWithTag("queue_drag_handle_1").getUnclippedBoundsInRoot()
        val stepPx = with(composeRule.density) {
            ((secondBounds.top - firstBounds.top).toPx() * 1.35f).coerceAtLeast(100f)
        }

        composeRule.onNodeWithTag("queue_drag_handle_0").performTouchInput {
            down(center)
            repeat(6) {
                moveBy(Offset(0f, stepPx / 6f))
            }
            up()
        }
        composeRule.waitForIdle()

        composeRule.waitUntil(timeoutMillis = 3_000L) {
            val persisted = runBlocking { app.container.database.queueDao().getQueueTrackIdsOnce() }
            persisted.isNotEmpty() && persisted.first() != insertedIds.first()
        }
        val persistedOrder = runBlocking { app.container.database.queueDao().getQueueTrackIdsOnce() }
        assertTrue(
            "Expected first track (${insertedIds.first()}) to move down in persisted queue $persistedOrder",
            persistedOrder.indexOf(insertedIds.first()) >= 1
        )
    }

    @Test
    fun collectionDetailSortRecoversIntoDragReorderAndMovesTracks() {
        var tracks by mutableStateOf(
            listOf(
                TrackEntity(id = 301L, contentUri = "${DEMO_URI_PREFIX}cd_1", title = "Zulu Track", artist = "Art 1", album = "Mix", durationMs = 180_000L),
                TrackEntity(id = 302L, contentUri = "${DEMO_URI_PREFIX}cd_2", title = "Alpha Track", artist = "Art 2", album = "Mix", durationMs = 190_000L),
                TrackEntity(id = 303L, contentUri = "${DEMO_URI_PREFIX}cd_3", title = "Middle Track", artist = "Art 3", album = "Mix", durationMs = 200_000L)
            )
        )
        var committedIds: List<Long>? = null

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig(useDynamicSystemColors = false)) {
                TrackCollectionDetailScreen(
                    title = "Album Style Playlist",
                    subtitle = "3 tracks",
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
                    onReorderTracks = { newOrder ->
                        committedIds = newOrder
                        val byId = tracks.associateBy { it.id }
                        tracks = newOrder.mapNotNull { byId[it] }
                    }
                )
            }
        }

        composeRule.waitForIdle()
        // Sort by Title (away from Custom Order)
        composeRule.onNodeWithContentDescription("Sort Tracks").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Title").performClick()
        composeRule.waitForIdle()

        // Reorder toggle must remain available even when sorted, and restore Custom Order + drag handles
        composeRule.onNodeWithTag("playlist_reorder_toggle").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("track_row_301").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("playlist_drag_handle_0").assertIsDisplayed()
        val h0 = composeRule.onNodeWithTag("playlist_drag_handle_0").getUnclippedBoundsInRoot()
        val h1 = composeRule.onNodeWithTag("playlist_drag_handle_1").getUnclippedBoundsInRoot()
        val dragStep = with(composeRule.density) {
            ((h1.top - h0.top).toPx() * 1.4f).coerceAtLeast(100f)
        }

        composeRule.onNodeWithTag("playlist_drag_handle_0").performTouchInput {
            down(center)
            repeat(6) {
                moveBy(Offset(0f, dragStep / 6f))
            }
            up()
        }
        composeRule.waitForIdle()

        val result = committedIds
        assertNotNull("Expected drag release to invoke onReorderTracks", result)
        assertTrue(
            "Expected track 301 to move down from index 0 in $result",
            result!!.indexOf(301L) >= 1
        )
    }

    @Test
    fun dragReorderAutoScrollScrollsDownNearBottomEdge() {
        var items by mutableStateOf((1L..20L).toList())
        val listState = androidx.compose.foundation.lazy.LazyListState()

        composeRule.setContent {
            Box(modifier = Modifier.size(width = 360.dp, height = 360.dp)) {
                CadenceTheme(themeConfig = ThemeConfig(useDynamicSystemColors = false)) {
                    val state = remember { listState }
                    val reorderState = rememberDragReorderListState(
                        listState = state,
                        itemKeys = { items },
                        onMove = { from, to ->
                            val mutable = items.toMutableList()
                            val moved = mutable.removeAt(from)
                            mutable.add(to, moved)
                            items = mutable
                        }
                    )
                    LazyColumn(
                        state = state,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(items, key = { _, id -> id }) { _, id ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(60.dp)
                                    .dragReorderItem(reorderState, id),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                DragReorderHandle(
                                    reorderState = reorderState,
                                    itemKey = id,
                                    contentDescription = "Drag $id",
                                    modifier = Modifier.testTag("auto_drag_$id")
                                )
                                Text("Row $id")
                            }
                        }
                    }
                }
            }
        }

        composeRule.waitForIdle()
        val downDragPx = with(composeRule.density) { 300.dp.toPx() }
        composeRule.mainClock.autoAdvance = false
        try {
            composeRule.onNodeWithTag("auto_drag_1").performTouchInput {
                down(center)
            }
            composeRule.waitForIdle()
            repeat(10) {
                composeRule.onNodeWithTag("auto_drag_1").performTouchInput {
                    moveBy(Offset(0f, downDragPx / 10f))
                }
                composeRule.mainClock.advanceTimeByFrame()
                composeRule.waitForIdle()
            }
            repeat(15) {
                composeRule.mainClock.advanceTimeByFrame()
                composeRule.waitForIdle()
            }
            composeRule.onNodeWithTag("auto_drag_1").performTouchInput {
                up()
            }
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
        composeRule.waitForIdle()

        assertTrue(
            "Expected LazyColumn to scroll forward (downward) when dragging near bottom edge, got firstVisible=${listState.firstVisibleItemIndex}, offset=${listState.firstVisibleItemScrollOffset}",
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        )
    }

    @Test
    fun storagePermissionsAndAudioEffectsControllerHandleDeviceQueriesSafely() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val status = StorageAccessHelper.detect(app)
        assertTrue(status.requiredReadPermissions.isNotEmpty())

        val fx = AudioEffectsController()
        fx.attachToSession(
            audioSessionId = 42,
            enabled = false,
            savedBandsCsv = "",
            bassStrength = 0,
            virtStrength = 0,
            loudnessMb = 0,
            presetName = "Flat"
        )
        fx.release()
        assertEquals(0, fx.state.value.audioSessionId)
    }
}
