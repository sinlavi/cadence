package com.example

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.PerformanceMode
import com.example.data.db.CadenceDatabase
import com.example.data.db.DEMO_URI_PREFIX
import com.example.data.db.TrackEntity
import com.example.data.db.isDemoTrack
import com.example.data.metadata.ItunesTrackItem
import com.example.data.metadata.MetadataRepository
import com.example.data.preferences.AppSettingsSnapshot
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AdaptivePerformanceMonitor
import com.example.ui.theme.CadenceTheme
import com.example.ui.theme.MotionTier
import com.example.ui.theme.isVocalRemoverSupportedDevice
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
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
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DeveloperDemoModeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun `itunes item maps to metadata only demo track with high res artwork`() {
        val item = ItunesTrackItem(
            trackId = 1440857781L,
            trackName = "Midnight Horizon",
            artistName = "Daft Nova",
            collectionName = "Analog Dreams",
            collectionArtistName = null,
            primaryGenreName = "Electronic",
            releaseDate = "2022-05-14T07:00:00Z",
            trackNumber = 3,
            trackCount = 12,
            discNumber = 1,
            trackTimeMillis = 214_000L,
            artworkUrl100 = "http://is1-ssl.mzstatic.com/image/thumb/Music124/v4/art/100x100bb.jpg"
        )

        val mapped = MetadataRepository.mapItunesItemToDemoTrack(
            item = item,
            index = 0,
            nowMs = 1_700_000_000_000L,
            random = Random(42)
        )

        assertNotNull(mapped)
        val track = mapped!!
        assertTrue(track.isDemoTrack())
        assertEquals("${DEMO_URI_PREFIX}itunes/1440857781", track.contentUri)
        assertEquals("", track.filePath)
        assertEquals(0L, track.fileSizeBytes)
        assertEquals("Midnight Horizon", track.title)
        assertEquals("Daft Nova", track.artist)
        assertEquals("Analog Dreams", track.album)
        assertEquals("Daft Nova", track.albumArtist)
        assertEquals("Electronic", track.genre)
        assertEquals(2022, track.year)
        assertEquals("2022-05-14", track.releaseDate)
        assertEquals(214_000L, track.durationMs)
        assertEquals(
            "https://is1-ssl.mzstatic.com/image/thumb/Music124/v4/art/600x600bb.jpg",
            track.artworkUri
        )
        assertFalse(track.hasEmbeddedArtwork)
        assertTrue(track.isAvailable)
    }

    @Test
    fun `demo builder deduplicates tracks by trackId and normalized title artist`() {
        val blankTitle = ItunesTrackItem(trackId = 1L, trackName = "   ", artistName = "A")
        val a1 = ItunesTrackItem(trackId = 100L, trackName = "Echoes", artistName = "Klang", trackTimeMillis = 180_000L)
        val a1DupId = ItunesTrackItem(trackId = 100L, trackName = "Echoes (Alt)", artistName = "Klang", trackTimeMillis = 180_000L)
        val a1DupPair = ItunesTrackItem(trackId = 101L, trackName = "echoes", artistName = "klang", trackTimeMillis = 180_000L)
        val b = ItunesTrackItem(trackId = 200L, trackName = "Solaris", artistName = "Vega", trackTimeMillis = 240_000L)

        assertNull(MetadataRepository.mapItunesItemToDemoTrack(blankTitle, 0))
        val built = MetadataRepository.buildDemoLibraryFromItunesItems(
            items = listOf(blankTitle, a1, a1DupId, a1DupPair, b),
            nowMs = 1_700_000_000_000L,
            random = Random(7)
        )

        assertEquals(2, built.size)
        assertEquals(setOf("Echoes", "Solaris"), built.map { it.title }.toSet())
        assertTrue(built.all { it.isDemoTrack() })
    }

    @Test
    fun `developer demo settings and low-mode overrides serialize and round trip cleanly`() {
        val snapshot = AppSettingsSnapshot(
            developerDemoModeEnabled = true,
            developerDemoSavedUnavailableIds = setOf(11L, 42L, 99L),
            developerUnlockAllLowModeFeatures = true,
            developerForceEnableVocalRemover = true,
            developerForceFullGraphics = true,
            developerForceHighResArtwork = true,
            developerRemoveLowModeLimits = true,
            developerSimulateLowEndDevice = true
        )
        val decoded = json.decodeFromString<AppSettingsSnapshot>(json.encodeToString(snapshot))
        assertTrue(decoded.developerDemoModeEnabled)
        assertEquals(setOf(11L, 42L, 99L), decoded.developerDemoSavedUnavailableIds)
        assertTrue(decoded.developerUnlockAllLowModeFeatures)
        assertTrue(decoded.developerForceEnableVocalRemover)
        assertTrue(decoded.developerForceFullGraphics)
        assertTrue(decoded.developerForceHighResArtwork)
        assertTrue(decoded.developerRemoveLowModeLimits)
        assertTrue(decoded.developerSimulateLowEndDevice)
    }

    @Test
    fun `developer low-mode overrides unlock disabled features under simulated low-end and battery saver`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        AdaptivePerformanceMonitor.resetForTest()
        try {
            AdaptivePerformanceMonitor.syncDeveloperOverrides(simulateLowEnd = true)
            AdaptivePerformanceMonitor.setPowerSaveMode(true)

            assertFalse(isVocalRemoverSupportedDevice(context))
            assertTrue(AdaptivePerformanceMonitor.isEffectiveLiteSpeed(context, PerformanceMode.AUTO))
            assertTrue(AdaptivePerformanceMonitor.shouldUseLowMemoryArtwork(context))
            assertTrue(AdaptivePerformanceMonitor.shouldCapLowModePerformance(context))
            assertEquals(
                MotionTier.LITE,
                AdaptivePerformanceMonitor.resolveMotionTier(isLiteSpeed = true, reducedMotion = false)
            )

            AdaptivePerformanceMonitor.syncDeveloperOverrides(
                unlockAll = false,
                forceVocalRemover = true,
                forceFullGraphics = true,
                forceHighResArtwork = true,
                removeLowModeLimits = true,
                simulateLowEnd = true
            )

            assertTrue(isVocalRemoverSupportedDevice(context))
            assertFalse(AdaptivePerformanceMonitor.isEffectiveLiteSpeed(context, PerformanceMode.AUTO))
            assertFalse(AdaptivePerformanceMonitor.shouldUseLowMemoryArtwork(context))
            assertFalse(AdaptivePerformanceMonitor.shouldCapLowModePerformance(context))
            assertEquals(
                MotionTier.FULL,
                AdaptivePerformanceMonitor.resolveMotionTier(isLiteSpeed = true, reducedMotion = false)
            )

            AdaptivePerformanceMonitor.syncDeveloperOverrides(
                unlockAll = true,
                forceVocalRemover = false,
                forceFullGraphics = false,
                forceHighResArtwork = false,
                removeLowModeLimits = false,
                simulateLowEnd = true
            )
            assertTrue(isVocalRemoverSupportedDevice(context))
            assertFalse(AdaptivePerformanceMonitor.isEffectiveLiteSpeed(context, PerformanceMode.AUTO))
            assertFalse(AdaptivePerformanceMonitor.shouldUseLowMemoryArtwork(context))
            assertFalse(AdaptivePerformanceMonitor.shouldCapLowModePerformance(context))
            assertEquals(
                MotionTier.FULL,
                AdaptivePerformanceMonitor.resolveMotionTier(isLiteSpeed = true, reducedMotion = false)
            )
        } finally {
            AdaptivePerformanceMonitor.resetForTest()
        }
    }

    @Test
    fun `trackDao demo transactions isolate local tracks and restore unavailable state cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(context, CadenceDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.trackDao()
            val localAvailableId = dao.upsertTrack(
                TrackEntity(
                    contentUri = "content://media/external/audio/media/10",
                    filePath = "/storage/emulated/0/Music/song1.flac",
                    title = "Local One",
                    isAvailable = true
                )
            )
            val localHiddenId = dao.upsertTrack(
                TrackEntity(
                    contentUri = "content://media/external/audio/media/11",
                    filePath = "/storage/emulated/0/Music/song2.mp3",
                    title = "Local Hidden",
                    isAvailable = false
                )
            )

            val savedUnavailable = dao.getUnavailableNonDemoTrackIds().toSet()
            assertEquals(setOf(localHiddenId), savedUnavailable)

            val demoTracks = listOf(
                TrackEntity(
                    contentUri = "${DEMO_URI_PREFIX}itunes/555",
                    title = "Demo Track 1",
                    artist = "iTunes Artist",
                    album = "iTunes Album",
                    isAvailable = true
                ),
                TrackEntity(
                    contentUri = "${DEMO_URI_PREFIX}itunes/556",
                    title = "Demo Track 2",
                    artist = "iTunes Artist 2",
                    album = "iTunes Album 2",
                    isAvailable = true
                )
            )
            dao.activateDemoTracks(demoTracks)

            val visibleDuringDemo = dao.getAllAvailableTracks()
            assertEquals(2, visibleDuringDemo.size)
            assertTrue(visibleDuringDemo.all { it.isDemoTrack() })
            assertEquals(2, dao.getAvailableDemoTrackCount())

            dao.deactivateDemoTracks(savedUnavailable)

            val restoredVisible = dao.getAllAvailableTracks()
            assertEquals(listOf(localAvailableId), restoredVisible.map { it.id })
            assertEquals(0, dao.getAvailableDemoTrackCount())
            assertFalse(dao.getTrackById(localHiddenId)!!.isAvailable)
            assertTrue(dao.getTrackById(localAvailableId)!!.isAvailable)
        } finally {
            db.close()
        }
    }

    @Test
    fun `settings screen shows developer tools category and demo mode controls`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)

        composeRule.setContent {
            CadenceTheme(themeConfig = com.example.core.model.ThemeConfig()) {
                SettingsScreen(
                    viewModel = vm,
                    initialCategory = "DEVELOPER_TOOLS",
                    onBack = {},
                    onOpenThemeGenerator = {},
                    onOpenEqualizer = {}
                )
            }
        }

        composeRule.onNodeWithText("Developer Demo Mode", ignoreCase = true).assertIsDisplayed()
        composeRule.onNodeWithTag("dev_demo_mode_switch").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_refresh_demo_library_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_clear_demo_library_btn").assertIsDisplayed()

        listOf(
            "dev_unlock_all_low_mode_switch",
            "dev_force_vocal_remover_switch",
            "dev_force_full_graphics_switch",
            "dev_simulate_low_end_switch",
            "dev_runtime_snapshot_row",
            "dev_reset_overrides_btn"
        ).forEach { tag ->
            composeRule.onNodeWithTag("settings_detail_list")
                .performScrollToNode(hasTestTag(tag))
            composeRule.onNodeWithTag(tag)
                .performScrollTo()
                .assertIsDisplayed()
        }
    }
}
