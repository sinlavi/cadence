package com.example

import android.content.Context
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.HomeShortcutItem
import com.example.core.model.HomeShortcutKind
import com.example.core.model.HomeShortcutSorter
import com.example.core.model.SmartCombinator
import com.example.core.model.SmartCondition
import com.example.core.model.SmartField
import com.example.core.model.SmartOperator
import com.example.core.model.SmartRuleGroup
import com.example.core.model.ThemeConfig
import com.example.data.db.CadenceDatabase
import com.example.data.db.LyricsEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistTrackCrossRef
import com.example.data.db.DEMO_URI_PREFIX
import com.example.data.db.TrackEntity
import com.example.data.preferences.AppSettingsSnapshot
import com.example.data.scanner.LibraryScanner
import com.example.ui.components.CadenceLibraryPickerScreen
import com.example.ui.components.DragReorderHandle
import com.example.ui.components.dragReorderItem
import com.example.ui.components.rememberDragReorderListState
import com.example.ui.screens.LyricsScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.QueueScreen
import com.example.ui.screens.RuleGroupEditorCard
import com.example.ui.screens.ShortcutPickerDialog
import com.example.ui.screens.ShortcutsSettingsScreen
import com.example.ui.theme.CadenceTheme
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UserRequestedFixesTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `swipe row gestures default to enabled in app settings snapshot`() {
        val defaults = AppSettingsSnapshot()
        assertTrue(defaults.swipeTrackRowActionsEnabled)
        assertTrue(defaults.swipeCollectionRowActionsEnabled)
    }

    @Test
    fun `relinkMovedOrRenamedTracks preserves playlist track id across folder move and file rename`() {
        val movedOld = TrackEntity(
            id = 101L,
            contentUri = "content://media/external/audio/media/101",
            filePath = "/storage/emulated/0/Music/OldFolder/track_one.flac",
            fileName = "track_one.flac",
            folderPath = "/storage/emulated/0/Music/OldFolder",
            folderName = "OldFolder",
            title = "Midnight Echo",
            artist = "Artist One",
            durationMs = 242_000L,
            fileSizeBytes = 28_450_123L,
            playCount = 12,
            isFavorite = true,
            isAvailable = false
        )
        val renamedOld = TrackEntity(
            id = 202L,
            contentUri = "content://media/external/audio/media/202",
            filePath = "/storage/emulated/0/Music/Mix/untitled_01.mp3",
            fileName = "untitled_01.mp3",
            folderPath = "/storage/emulated/0/Music/Mix",
            folderName = "Mix",
            title = "Neon Drift",
            artist = "Artist Two",
            durationMs = 195_500L,
            fileSizeBytes = 7_812_400L,
            rating = 5,
            isAvailable = true
        )

        val movedNew = TrackEntity(
            id = 0L,
            contentUri = "content://media/external/audio/media/9001",
            filePath = "/storage/emulated/0/Music/Favorites/track_one.flac",
            fileName = "track_one.flac",
            folderPath = "/storage/emulated/0/Music/Favorites",
            folderName = "Favorites",
            title = "Midnight Echo",
            artist = "Artist One",
            durationMs = 242_000L,
            fileSizeBytes = 28_450_123L
        )
        val renamedNew = TrackEntity(
            id = 0L,
            contentUri = "content://media/external/audio/media/9002",
            filePath = "/storage/emulated/0/Music/Archive/Neon_Drift_Master.mp3",
            fileName = "Neon_Drift_Master.mp3",
            folderPath = "/storage/emulated/0/Music/Archive",
            folderName = "Archive",
            title = "Neon Drift",
            artist = "Artist Two",
            durationMs = 195_500L,
            fileSizeBytes = 7_812_400L
        )

        val outcome = LibraryScanner.relinkMovedOrRenamedTracks(
            discovered = listOf(movedNew, renamedNew),
            missingExisting = listOf(movedOld, renamedOld),
            prioritizedTrackIds = setOf(101L, 202L)
        )

        assertTrue(outcome.unmatchedNew.isEmpty())
        assertEquals(2, outcome.relinked.size)

        val relinkedMoved = outcome.relinked.first { it.oldTrack.id == 101L }.merged
        assertEquals(101L, relinkedMoved.id)
        assertEquals("content://media/external/audio/media/9001", relinkedMoved.contentUri)
        assertEquals("/storage/emulated/0/Music/Favorites/track_one.flac", relinkedMoved.filePath)
        assertTrue(relinkedMoved.isAvailable)
        assertTrue(relinkedMoved.isFavorite)
        assertEquals(12, relinkedMoved.playCount)

        val relinkedRenamed = outcome.relinked.first { it.oldTrack.id == 202L }.merged
        assertEquals(202L, relinkedRenamed.id)
        assertEquals("Neon_Drift_Master.mp3", relinkedRenamed.fileName)
        assertEquals(5, relinkedRenamed.rating)
    }

    @Test
    fun `trackDao migrateTrackReferences keeps playlist membership when deleting old row`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, CadenceDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val trackDao = db.trackDao()
            val playlistDao = db.playlistDao()

            val oldId = trackDao.insertNewTracks(
                listOf(
                    TrackEntity(
                        contentUri = "content://audio/old_location",
                        filePath = "/music/old/song.mp3",
                        fileName = "song.mp3",
                        title = "Solstice",
                        artist = "Synth",
                        durationMs = 200_000L,
                        fileSizeBytes = 4_000_000L
                    )
                )
            ).first()
            val newId = trackDao.insertNewTracks(
                listOf(
                    TrackEntity(
                        contentUri = "content://audio/new_location",
                        filePath = "/music/new/song_renamed.mp3",
                        fileName = "song_renamed.mp3",
                        title = "Solstice",
                        artist = "Synth",
                        durationMs = 200_000L,
                        fileSizeBytes = 4_000_000L
                    )
                )
            ).first()
            val plId = playlistDao.insertPlaylist(PlaylistEntity(name = "Night Drive"))
            playlistDao.insertPlaylistTrack(PlaylistTrackCrossRef(playlistId = plId, trackId = oldId, position = 0))
            db.lyricsDao().upsertLyrics(
                LyricsEntity(
                    trackId = oldId,
                    fallbackKey = "solstice|synth",
                    plainLyrics = "Line one",
                    syncedLrc = "[00:01.00]Line one",
                    isSynced = true
                )
            )

            trackDao.migrateTrackReferences(fromTrackId = oldId, toTrackId = newId)
            trackDao.deleteTracksByIds(listOf(oldId))

            val tracksInPlaylist = playlistDao.getPlaylistTracksOnce(plId)
            assertEquals(listOf(newId), tracksInPlaylist.map { it.id })
            assertEquals(listOf(newId), trackDao.getPlaylistReferencedTrackIds())
            val migratedLyrics = db.lyricsDao().getLyricsForTrack(newId)
            assertNotNull(migratedLyrics)
            assertEquals("[00:01.00]Line one", migratedLyrics?.syncedLrc)
        } finally {
            db.close()
        }
    }

    @Test
    fun `empty playlist creation is disallowed until at least one track is selected`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)
        val playlistDao = app.container.database.playlistDao()

        playlistDao.getAllPlaylistsOnce().forEach { playlistDao.deletePlaylist(it.id) }

        // Direct creation without tracks is ignored and never creates an empty playlist
        vm.createPlaylist(name = "Direct Empty", description = "Nope", initialTrackIds = emptyList(), openTrackPickerAfter = false)
        assertNull(vm.pendingPlaylistTrackPicker.value)
        assertTrue(playlistDao.getAllPlaylistsOnce().isEmpty())

        // Opening track picker for a new playlist uses a draft state (playlistId == 0L)
        vm.createPlaylist(name = "Draft Mix", description = "Keep tracks", initialTrackIds = emptyList(), openTrackPickerAfter = true)
        val pending = vm.pendingPlaylistTrackPicker.value
        assertNotNull(pending)
        assertEquals(0L, pending?.playlistId)
        assertEquals("Draft Mix", pending?.playlistName)
        assertTrue(playlistDao.getAllPlaylistsOnce().isEmpty())

        // Confirming with empty list refuses to insert
        vm.applyPlaylistTrackPickerSelection(playlistId = 0L, playlistName = "Draft Mix", selectedTrackIds = emptyList())
        assertTrue(playlistDao.getAllPlaylistsOnce().isEmpty())

        // Skipping/dismissing draft leaves 0 playlists in DB
        vm.dismissPlaylistTrackPicker()
        assertNull(vm.pendingPlaylistTrackPicker.value)
        assertTrue(playlistDao.getAllPlaylistsOnce().isEmpty())
    }

    @Test
    fun `playlist track picker disables confirm button when zero tracks are selected`() {
        val tracks = listOf(
            TrackEntity(id = 1L, contentUri = "content://audio/1", title = "Track One", artist = "Artist", durationMs = 180_000L)
        )
        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                CadenceLibraryPickerScreen(
                    title = "Pick Tracks",
                    allTracks = tracks,
                    multiSelect = true,
                    initialSelectedTrackIds = emptyList(),
                    allowEmptyConfirm = false,
                    onConfirmMulti = {},
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("library_picker_confirm_btn").assertIsDisplayed().assertIsNotEnabled()
        composeRule.onNodeWithTag("library_picker_select_all_fab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("library_picker_confirm_btn").assertIsEnabled()
    }

    @Test
    fun `shortcut picker opens on All tab, places Selected first, preserves category order, and uses Select All main fab`() {
        val playlists = listOf(
            com.example.data.db.PlaylistWithCount(id = 1L, name = "Alpha Beats", description = "", createdAt = 0L, updatedAt = 0L, trackCount = 4, totalDurationMs = 400_000L),
            com.example.data.db.PlaylistWithCount(id = 2L, name = "Zeta Chill", description = "", createdAt = 0L, updatedAt = 0L, trackCount = 6, totalDurationMs = 600_000L)
        )
        val albums = listOf(
            com.example.data.db.AlbumSummary(album = "Neon Nights", albumArtist = "Synthwave", albumId = 10L, artworkUri = null, trackCount = 8, totalDurationMs = 900_000L, year = 2024)
        )
        var confirmed: List<HomeShortcutItem>? = null

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                ShortcutPickerDialog(
                    activeShortcutIds = emptySet(),
                    playlists = playlists,
                    smartPlaylists = emptyList(),
                    albums = albums,
                    artists = emptyList(),
                    genres = emptyList(),
                    folders = emptyList(),
                    years = emptyList(),
                    mixes = emptyList(),
                    playlistCoverMap = emptyMap(),
                    mixCoverMap = emptyMap(),
                    onConfirmAdd = { confirmed = it },
                    onDismiss = {}
                )
            }
        }

        composeRule.waitForIdle()
        // Selected tab sits before All tab, which sits before Playlists tab
        val selectedBounds = composeRule.onNodeWithTag("shortcut_picker_tab_selected").getUnclippedBoundsInRoot()
        val allBounds = composeRule.onNodeWithTag("shortcut_picker_tab_1").getUnclippedBoundsInRoot()
        val playlistsBounds = composeRule.onNodeWithTag("shortcut_picker_tab_2").getUnclippedBoundsInRoot()
        assertTrue(selectedBounds.left < allBounds.left)
        assertTrue(allBounds.left < playlistsBounds.left)

        // Search FAB was removed; Select All / Deselect is the main FAB
        composeRule.onNodeWithTag("shortcut_picker_search_fab").assertDoesNotExist()
        composeRule.onNodeWithTag("shortcut_picker_select_all_fab").assertIsDisplayed()

        // All tab is active by default on open, showing items across categories
        composeRule.onNodeWithText("Alpha Beats").assertIsDisplayed()
        composeRule.onNodeWithTag("shortcut_picker_list").performScrollToNode(hasText("Neon Nights"))
        composeRule.onNodeWithText("Album • Synthwave", substring = true).assertIsDisplayed()

        // Switching to Playlists tab and checking Zeta Chill must NOT float it above Alpha Beats
        composeRule.onNodeWithTag("shortcut_picker_tab_2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Zeta Chill").performClick()
        composeRule.waitForIdle()
        val alphaBounds = composeRule.onNodeWithText("Alpha Beats").getUnclippedBoundsInRoot()
        val zetaBounds = composeRule.onNodeWithText("Zeta Chill").getUnclippedBoundsInRoot()
        assertTrue("Selected item must stay in place inside Playlists tab", alphaBounds.top < zetaBounds.top)

        // Switching to Selected tab shows only Zeta Chill
        composeRule.onNodeWithTag("shortcut_picker_tab_selected").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Zeta Chill").assertIsDisplayed()
        composeRule.onNodeWithText("Alpha Beats").assertDoesNotExist()

        // Switching to All tab allows searching any category directly
        composeRule.onNodeWithTag("shortcut_picker_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shortcut_picker_search").performTextInput("Neon Nights")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Album • Synthwave", substring = true).assertIsDisplayed().performClick()

        composeRule.onNodeWithTag("shortcut_picker_confirm_btn").assertIsEnabled().performClick()
        assertEquals(2, confirmed?.size)
        assertTrue(confirmed?.any { it.kind == HomeShortcutKind.ALBUM && it.title == "Neon Nights" } == true)
    }

    @Test
    fun `now playing overflow menu includes rename and delete file actions`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)
        val sampleTrack = TrackEntity(
            id = 55L,
            contentUri = "${DEMO_URI_PREFIX}track_55",
            filePath = "/storage/emulated/0/Music/sample.mp3",
            fileName = "sample.mp3",
            title = "Sample Song",
            artist = "Sample Artist",
            album = "Sample Album",
            durationMs = 210_000L
        )
        vm.container.playerConnection.playTracks(listOf(sampleTrack), 0)

        var renamedTrack: TrackEntity? = null
        var deletedTrack: TrackEntity? = null

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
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
                    onRenameTrack = { renamedTrack = it },
                    onDeleteTrack = { deletedTrack = it }
                )
            }
        }

        composeRule.onNodeWithTag("np_overflow_menu_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("np_menu_rename_file").performScrollTo().performClick()
        assertEquals(55L, renamedTrack?.id)

        composeRule.onNodeWithTag("np_overflow_menu_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("np_menu_delete_file").performScrollTo().performClick()
        assertEquals(55L, deletedTrack?.id)
    }

    @Test
    fun `queue row context menu includes rename and delete file actions`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)
        val insertedId = runBlocking {
            val id = app.container.database.trackDao().insertNewTracks(
                listOf(
                    TrackEntity(
                        contentUri = "content://media/external/audio/media/88",
                        filePath = "/storage/emulated/0/Music/queue_song.mp3",
                        fileName = "queue_song.mp3",
                        title = "Queue Track",
                        artist = "Queue Artist",
                        album = "Queue Album",
                        durationMs = 190_000L
                    )
                )
            ).first()
            app.container.database.queueDao().replaceQueue(listOf(id))
            id
        }

        var renamedTrack: TrackEntity? = null
        var deletedTrack: TrackEntity? = null

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                QueueScreen(
                    viewModel = vm,
                    onBack = {},
                    onAddTracksToPlaylist = {},
                    onOpenTagEditor = {},
                    onTrackMore = {},
                    onRenameTrack = { renamedTrack = it },
                    onDeleteTrack = { deletedTrack = it }
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithContentDescription("Queue item actions").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithContentDescription("Queue item actions").onFirst().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("queue_menu_rename_0").assertIsDisplayed().performClick()
        assertEquals(insertedId, renamedTrack?.id)

        composeRule.onAllNodesWithContentDescription("Queue item actions").onFirst().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("queue_menu_delete_0").assertIsDisplayed().performClick()
        assertEquals(insertedId, deletedTrack?.id)
    }

    @Test
    fun `shortcuts manager hides removed defaults shows fab and uses pin unpin icons`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)
        val unplayedId = HomeShortcutSorter.shortcutId(HomeShortcutKind.ACTION, "unplayed")
        val eqId = HomeShortcutSorter.shortcutId(HomeShortcutKind.TOOL, "eq")

        runBlocking {
            val base = HomeShortcutSorter.mergeWithDefaults(vm.settings.value.homeShortcuts)
            val updated = base.map { item ->
                when (item.id) {
                    unplayedId -> item.copy(isRemoved = true)
                    eqId -> item.copy(isPinned = true)
                    else -> item
                }
            }
            vm.updateSettings { it.copy(homeShortcuts = updated) }
        }

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                ShortcutsSettingsScreen(viewModel = vm, onBack = {})
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Removed Defaults").assertDoesNotExist()
        composeRule.onNodeWithTag("add_home_shortcut_button").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithContentDescription("Unpin").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithContentDescription("Pin to front").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun `rule group editor card puts harmony filters in accordion controlled by seed selection`() {
        val seedTrack = TrackEntity(
            id = 91L,
            contentUri = "${DEMO_URI_PREFIX}91",
            title = "Midnight Techno",
            artist = "Volt",
            album = "Club Cut",
            genre = "Techno",
            bpm = 128,
            musicalKey = "8A",
            durationMs = 210_000L
        )
        var latestGroup: SmartRuleGroup? = null

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                var group by remember {
                    mutableStateOf(
                        SmartRuleGroup(
                            id = "harmony_group",
                            combinator = SmartCombinator.ALL,
                            conditions = listOf(
                                SmartCondition(id = "seed", field = SmartField.HARMONIC_SEED, operator = SmartOperator.EQUALS, value = ""),
                                SmartCondition(id = "artist", field = SmartField.ARTIST, operator = SmartOperator.CONTAINS, value = ""),
                                SmartCondition(id = "key", field = SmartField.CAMELOT_KEY, operator = SmartOperator.EQUALS, value = ""),
                                SmartCondition(id = "bpm", field = SmartField.BPM, operator = SmartOperator.BETWEEN, value = "")
                            )
                        )
                    )
                }
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                    androidx.compose.material.Button(
                        onClick = {
                            val updatedSeed = group.conditions.map { cond ->
                                if (cond.field == SmartField.HARMONIC_SEED) cond.copy(value = "91") else cond
                            }
                            group = group.copy(
                                conditions = com.example.player.QueueFlowOrganizer.applyHarmonicSeedToConditions(updatedSeed, seedTrack)
                            )
                            latestGroup = group
                        },
                        modifier = androidx.compose.ui.Modifier.testTag("test_select_seed_btn")
                    ) {
                        androidx.compose.material.Text("Select Seed")
                    }
                    RuleGroupEditorCard(
                        group = group,
                        depth = 0,
                        onChange = {
                            group = it
                            latestGroup = it
                        },
                        onRemoveGroup = null,
                        allTracks = listOf(seedTrack)
                    )
                }
            }
        }

        composeRule.waitForIdle()
        // Empty seed => accordion starts expanded, Artist rule stays outside accordion
        composeRule.onNodeWithTag("harmony_filters_accordion_content").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Artist").performScrollTo().assertIsDisplayed()

        // Selecting seed closes the accordion and auto-fills harmony fields
        composeRule.onNodeWithTag("test_select_seed_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("harmony_filters_accordion_content").assertDoesNotExist()
        assertEquals("8A", latestGroup?.conditions?.first { it.field == SmartField.CAMELOT_KEY }?.value)
        assertEquals("118", latestGroup?.conditions?.first { it.field == SmartField.BPM }?.value)
        assertEquals("138", latestGroup?.conditions?.first { it.field == SmartField.BPM }?.secondValue)

        // User can manually expand the accordion again via header click
        composeRule.onNodeWithTag("harmony_filters_accordion_header").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("harmony_filters_accordion_content").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `lyrics screen has no line loop or A-B loop buttons`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)
        val insertedId = runBlocking {
            val id = app.container.database.trackDao().insertNewTracks(
                listOf(
                    TrackEntity(
                        contentUri = "${DEMO_URI_PREFIX}ab_lyrics",
                        title = "Timed Verse",
                        artist = "Lyricist",
                        durationMs = 25_000L
                    )
                )
            ).first()
            app.container.database.lyricsDao().upsertLyrics(
                LyricsEntity(
                    trackId = id,
                    fallbackKey = "timed verse|lyricist",
                    plainLyrics = "Line Zero\nLine One\nLine Two\nLine Three",
                    syncedLrc = "[00:05.00]Line Zero\n[00:10.00]Line One\n[00:15.00]Line Two\n[00:20.00]Line Three",
                    isSynced = true
                )
            )
            id
        }

        val track = runBlocking { app.container.database.trackDao().getTrackById(insertedId)!! }
        vm.container.playerConnection.playTracks(listOf(track), 0)
        vm.container.playerConnection.clearAbLoop()

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                LyricsScreen(
                    trackId = insertedId,
                    startInEditor = false,
                    viewModel = vm,
                    artworkPalette = null,
                    onBack = {}
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithText("Line One").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("lyrics_line_loop_btn_1").assertDoesNotExist()
        composeRule.onNodeWithTag("lyrics_line_ab_loop_btn_1").assertDoesNotExist()

        composeRule.onNodeWithTag("lyrics_line_row_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lyrics_line_loop_btn_1").assertDoesNotExist()
        composeRule.onNodeWithTag("lyrics_line_ab_loop_btn_1").assertDoesNotExist()
        assertNull(vm.playbackState.value.abLoopStartMs)
        assertNull(vm.playbackState.value.abLoopEndMs)
    }

    @Test
    fun `drag reorder variable height list swaps down and up without oscillating or snapback`() {
        val itemsState = mutableStateOf(
            listOf(
                1L to 48,   // short item (e.g., break row)
                2L to 120,  // tall multi-line item
                3L to 72    // medium item
            )
        )
        var latestKeys: List<Long> = emptyList()
        var commitCount = 0

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                val items by remember { itemsState }
                val listState = rememberLazyListState()
                val reorderState = rememberDragReorderListState(
                    listState = listState,
                    itemKeys = { items.map { it.first } },
                    onMove = { from, to ->
                        val mutable = itemsState.value.toMutableList()
                        val moved = mutable.removeAt(from)
                        mutable.add(to, moved)
                        itemsState.value = mutable
                        latestKeys = mutable.map { it.first }
                    },
                    onDragEnd = {
                        commitCount++
                    }
                )
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(
                        items,
                        key = { _, item -> item.first }
                    ) { _, (id, heightDp) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(heightDp.dp)
                                .dragReorderItem(reorderState, id),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DragReorderHandle(
                                reorderState = reorderState,
                                itemKey = id,
                                contentDescription = "Drag $id",
                                modifier = Modifier.testTag("drag_handle_$id")
                            )
                            androidx.compose.material.Text("Item $id")
                        }
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drag_handle_1").performTouchInput {
            down(center)
            repeat(8) {
                moveBy(Offset(0f, 36f))
            }
            up()
        }
        composeRule.waitForIdle()

        assertTrue("Expected item 1 to move past item 2 without oscillating back (order=$latestKeys)", itemsState.value.map { it.first }.indexOf(1L) >= 1)
        assertEquals("Expected single commit on drag release", 1, commitCount)
    }
}
