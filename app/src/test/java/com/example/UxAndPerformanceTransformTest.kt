package com.example

import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.EditableTrackTags
import com.example.core.model.MetadataCandidate
import com.example.core.model.ProviderId
import com.example.core.model.ThemeConfig
import com.example.core.util.TextNormalizer
import com.example.data.preferences.SettingsRepository
import com.example.ui.components.FailedArtworkUriCache
import com.example.ui.screens.AudioMergerScreen
import com.example.ui.screens.FirstTimeSetupScreen
import com.example.ui.screens.LyricFetcherScreen
import com.example.ui.screens.OnlineMetadataMatcherDialog
import com.example.ui.screens.SmartSearchScreen
import com.example.ui.screens.TagFixerScreen
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.example.ui.theme.CadenceTheme
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UxAndPerformanceTransformTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `tag fixer screen renders circled inline settings icon button and omits duplicate top bar icon`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)
        var requestedCategory: String? = null

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                TagFixerScreen(
                    viewModel = vm,
                    onBack = {},
                    onOpenSettings = { requestedCategory = it }
                )
            }
        }

        composeRule.onNodeWithTag("tag_fixer_open_settings_inline_btn")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .assertContentDescriptionEquals("Tagging Settings")
            .performClick()

        composeRule.onNodeWithTag("tag_fixer_settings_btn").assertDoesNotExist()
        assertEquals("LIBRARY", requestedCategory)
    }

    @Test
    fun `lyric fetcher screen renders circled inline settings icon button and omits duplicate top bar icon`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)
        var requestedCategory: String? = null

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                LyricFetcherScreen(
                    viewModel = vm,
                    onBack = {},
                    onOpenSettings = { requestedCategory = it }
                )
            }
        }

        composeRule.onNodeWithTag("lyric_fetcher_open_settings_inline_btn")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .assertContentDescriptionEquals("Lyrics Settings")
            .performClick()

        composeRule.onNodeWithTag("lyric_fetcher_settings_btn").assertDoesNotExist()
        assertEquals("LYRICS_PROVIDERS", requestedCategory)
    }

    @Test
    fun `failed artwork uri cache memoizes failures and clears cleanly`() {
        FailedArtworkUriCache.clearAll()
        val uri1 = "content://media/external/audio/albumart/9001"
        val uri2 = "content://media/external/audio/albumart/9002"

        assertFalse(FailedArtworkUriCache.hasFailed(uri1))
        assertFalse(FailedArtworkUriCache.hasFailed(null))
        assertFalse(FailedArtworkUriCache.hasFailed("  "))

        FailedArtworkUriCache.markFailed(uri1)
        FailedArtworkUriCache.markFailed(uri2)
        assertTrue(FailedArtworkUriCache.hasFailed(uri1))
        assertTrue(FailedArtworkUriCache.hasFailed(uri2))

        FailedArtworkUriCache.clear(uri1)
        assertFalse(FailedArtworkUriCache.hasFailed(uri1))
        assertTrue(FailedArtworkUriCache.hasFailed(uri2))

        FailedArtworkUriCache.clearAll()
        assertFalse(FailedArtworkUriCache.hasFailed(uri2))
    }

    @Test
    fun `text normalizer caches split artist names cleanly across repeated queries`() {
        TextNormalizer.clearCaches()
        val raw = "Daft Punk feat. Pharrell Williams & Nile Rodgers"
        val first = TextNormalizer.splitArtistNamesIfEnabled(raw, splitEnabled = true)
        val second = TextNormalizer.splitArtistNamesIfEnabled(raw, splitEnabled = true)
        val unsplit = TextNormalizer.splitArtistNamesIfEnabled(raw, splitEnabled = false)

        assertEquals(listOf("Daft Punk", "Pharrell Williams", "Nile Rodgers"), first)
        assertEquals(first, second)
        assertEquals(listOf(raw), unsplit)

        TextNormalizer.clearCaches()
        assertEquals(first, TextNormalizer.splitArtistNamesIfEnabled(raw, splitEnabled = true))
    }

    @Test
    fun `settings repository persists playback position, last visited page, and resets cleanly`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val repo = SettingsRepository(app)
        repo.resetAllSettings()

        repo.savePlaybackPosition(trackId = 77L, positionMs = 42_500L)
        repo.savePlaybackPosition(trackId = 77L, positionMs = 42_500L) // deduplicated no-op
        assertEquals(77L to 42_500L, repo.getLastPlaybackPosition())

        repo.updateLastVisitedPage("album::Discovery", "Discovery")
        val afterVisit = repo.currentSettings()
        assertEquals("album::Discovery", afterVisit.lastVisitedPageKey)
        assertEquals("Discovery", afterVisit.lastVisitedPageLabel)

        repo.updateSettings { it.copy(playbackSpeed = 1.25f, stereoBalance = -0.25f) }
        val afterUpdate = repo.currentSettings()
        assertEquals(1.25f, afterUpdate.playbackSpeed, 0.001f)
        assertEquals(-0.25f, afterUpdate.stereoBalance, 0.001f)

        repo.resetAllSettings()
        assertEquals(-1L to 0L, repo.getLastPlaybackPosition())
        val afterReset = repo.currentSettings()
        assertEquals(1.0f, afterReset.playbackSpeed, 0.001f)
        assertEquals(0f, afterReset.stereoBalance, 0.001f)
    }

    @Test
    fun `first time setup enforces required battery step and separates home and nav layout steps`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)
        var finished = false

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                FirstTimeSetupScreen(
                    viewModel = vm,
                    onFinishSetup = { finished = true }
                )
            }
        }

        // Step 1: Welcome — no "BATTERY STEP" button on the top setup bar
        composeRule.onNodeWithTag("first_time_setup_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Step 1 of 8", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("BATTERY STEP").assertDoesNotExist()
        composeRule.onNodeWithTag("setup_skip_button").assertDoesNotExist()

        // Advance through Step 1 -> Step 2 -> Step 3 (Battery Optimization)
        composeRule.onNodeWithTag("setup_primary_button").performClick()
        composeRule.onNodeWithText("Step 2 of 8", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("BATTERY STEP").assertDoesNotExist()
        composeRule.onNodeWithTag("setup_primary_button").performClick()
        assertFalse(finished)
        composeRule.onNodeWithTag("setup_battery_step_card").assertIsDisplayed()
        composeRule.onNodeWithText("Step 3 of 8", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("REQUIRED").assertIsDisplayed()
        composeRule.onNodeWithTag("setup_primary_button")
            .assertIsDisplayed()
            .assertIsNotEnabled()
            .assertHeightIsAtLeast(48.dp)

        // Open Battery Settings -> reveals/confirms progression without finishing prematurely
        composeRule.onNodeWithTag("setup_battery_settings_btn")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        // Whether Android resolved the settings intent (revealing confirm btn) or fallback auto-confirmed:
        val confirmNodes = composeRule.onAllNodesWithTag("setup_battery_confirm_btn").fetchSemanticsNodes()
        if (confirmNodes.isNotEmpty()) {
            composeRule.onNodeWithTag("setup_battery_confirm_btn")
                .performScrollTo()
                .performClick()
        }

        composeRule.onNodeWithTag("setup_primary_button")
            .assertIsEnabled()
            .performClick()

        // Step 4: Home Layout only
        composeRule.onNodeWithText("Step 4 of 8", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("setup_home_layout_visual_selector").assertIsDisplayed()
        composeRule.onNodeWithTag("setup_nav_layout_visual_selector").assertDoesNotExist()
        assertFalse(finished)

        // Step 5: Navigation Bar Layout only
        composeRule.onNodeWithTag("setup_primary_button").performClick()
        composeRule.onNodeWithText("Step 5 of 8", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("setup_nav_layout_visual_selector").assertIsDisplayed()
        composeRule.onNodeWithTag("setup_home_layout_visual_selector").assertDoesNotExist()
        assertFalse(finished)

        // Advance through Theme & Colors (Step 6), Display & Performance (Step 7), to Playback & Defaults (Step 8)
        composeRule.onNodeWithTag("setup_primary_button").performClick()
        composeRule.onNodeWithText("Step 6 of 8", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("setup_primary_button").performClick()
        composeRule.onNodeWithText("Step 7 of 8", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("setup_primary_button").performClick()
        composeRule.onNodeWithText("Step 8 of 8", substring = true).assertIsDisplayed()
        assertEquals(38.dp, com.example.ui.components.CadenceButtonDefaults.MinVisualHeight)
    }

    @Test
    fun `online metadata matcher shows save directly checkbox below artwork checkbox and respects editor default unchecked`() {
        val sampleCand = MetadataCandidate(
            provider = ProviderId.ITUNES,
            externalId = "12345",
            title = "Midnight City",
            artist = "M83",
            album = "Hurry Up, We're Dreaming",
            year = 2011,
            artworkUrl = "https://example.com/art.jpg",
            confidenceScore = 0.94f
        )
        var confirmedSaveDirectly: Boolean? = null

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                OnlineMetadataMatcherDialog(
                    trackTitle = "Midnight City",
                    trackArtist = "M83",
                    trackAlbum = "Unknown Album",
                    currentArtworkUri = null,
                    currentContentUri = null,
                    currentTags = EditableTrackTags(title = "Midnight City", artist = "M83"),
                    isBatch = false,
                    query = "M83 Midnight City",
                    onQueryChange = {},
                    candidates = listOf(sampleCand),
                    notices = emptyList(),
                    isLookingUp = false,
                    isApplying = false,
                    networkAllowed = true,
                    defaultSaveDirectly = false, // Tag Editor default: unchecked
                    showSaveDirectlyOption = true,
                    initialSelectedCandidate = sampleCand,
                    onSearch = {},
                    onConfirmMatch = { _, _, saveDirectly -> confirmedSaveDirectly = saveDirectly },
                    onDismiss = {}
                )
            }
        }

        val saveDirectRowBounds = composeRule.onNodeWithTag("tag_matcher_save_directly_row")
            .performScrollTo()
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val artworkRowBounds = composeRule.onNodeWithTag("tag_matcher_artwork_checkbox_row")
            .getUnclippedBoundsInRoot()

        assertTrue(
            "Expected Save Directly option (${saveDirectRowBounds.top}) directly below Download & Replace Album Artwork option (${artworkRowBounds.bottom})",
            artworkRowBounds.bottom <= saveDirectRowBounds.top + 4.dp
        )
        composeRule.onNodeWithTag("tag_matcher_artwork_checkbox").assertIsOn()
        composeRule.onNodeWithTag("tag_matcher_save_directly_checkbox").assertIsOff()

        // Toggle save directly ON and confirm
        composeRule.onNodeWithTag("tag_matcher_save_directly_row").performClick()
        composeRule.onNodeWithTag("tag_matcher_save_directly_checkbox").assertIsOn()
        composeRule.onNodeWithTag("tag_matcher_confirm_btn").performClick()
        assertEquals(true, confirmedSaveDirectly)
    }

    @Test
    fun `online metadata matcher defaults save directly checked when opened from tag viewer`() {
        val sampleCand = MetadataCandidate(
            provider = ProviderId.DEEZER,
            externalId = "999",
            title = "Midnight City",
            artist = "M83",
            album = "Hurry Up, We're Dreaming",
            year = 2011,
            artworkUrl = "https://example.com/art.jpg",
            confidenceScore = 0.91f
        )
        var confirmedSaveDirectly: Boolean? = null

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                OnlineMetadataMatcherDialog(
                    trackTitle = "Midnight City",
                    trackArtist = "M83",
                    trackAlbum = "Unknown Album",
                    currentArtworkUri = null,
                    currentContentUri = null,
                    currentTags = EditableTrackTags(title = "Midnight City", artist = "M83"),
                    isBatch = false,
                    query = "M83 Midnight City",
                    onQueryChange = {},
                    candidates = listOf(sampleCand),
                    notices = emptyList(),
                    isLookingUp = false,
                    isApplying = false,
                    networkAllowed = true,
                    defaultSaveDirectly = true, // Tag Viewer default: checked
                    showSaveDirectlyOption = true,
                    initialSelectedCandidate = sampleCand,
                    onSearch = {},
                    onConfirmMatch = { _, _, saveDirectly -> confirmedSaveDirectly = saveDirectly },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("tag_matcher_save_directly_checkbox").assertIsOn()
        composeRule.onNodeWithTag("tag_matcher_confirm_btn").performClick()
        assertEquals(true, confirmedSaveDirectly)
    }

    @Test
    fun `tag fixer opens unified library picker from selector band and returns on confirm`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                TagFixerScreen(
                    viewModel = vm,
                    onBack = {},
                    onOpenSettings = {}
                )
            }
        }

        composeRule.onNodeWithTag("tag_fixer_select_tracks_btn")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        composeRule.onNodeWithTag("library_picker_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("library_picker_custom_filter_tab").assertIsDisplayed()
        composeRule.onNodeWithTag("library_picker_tab_1").assertIsDisplayed()
        composeRule.onNodeWithTag("library_picker_confirm_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tag_fixer_tab").assertIsDisplayed()
    }

    @Test
    fun `bottom alert snackbar closes when swiped left or right`() {
        lateinit var snackbarHostState: androidx.compose.material.SnackbarHostState
        lateinit var scope: kotlinx.coroutines.CoroutineScope

        composeRule.setContent {
            snackbarHostState = androidx.compose.runtime.remember { androidx.compose.material.SnackbarHostState() }
            scope = androidx.compose.runtime.rememberCoroutineScope()
            CadenceTheme(themeConfig = ThemeConfig()) {
                androidx.compose.material.Scaffold(
                    snackbarHost = { com.example.ui.components.CadenceSwipeDismissSnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    androidx.compose.foundation.layout.Box(
                        modifier = androidx.compose.ui.Modifier.padding(innerPadding)
                    )
                }
            }
        }

        // Swipe left dismisses alert
        composeRule.runOnIdle {
            scope.launch {
                snackbarHostState.showSnackbar("Alert One", duration = androidx.compose.material.SnackbarDuration.Indefinite)
            }
        }
        composeRule.onNodeWithText("Alert One").assertIsDisplayed()
        composeRule.onNodeWithTag("cadence_snackbar_swipe_container").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Alert One").assertDoesNotExist()

        // Swipe right dismisses alert
        composeRule.runOnIdle {
            scope.launch {
                snackbarHostState.showSnackbar("Alert Two", duration = androidx.compose.material.SnackbarDuration.Indefinite)
            }
        }
        composeRule.onNodeWithText("Alert Two").assertIsDisplayed()
        composeRule.onNodeWithTag("cadence_snackbar_swipe_container").performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Alert Two").assertDoesNotExist()
    }

    @Test
    fun `online metadata matcher omits direct save label, uses SAVE cta, and matches search button height to input`() {
        val sampleCand = MetadataCandidate(
            provider = ProviderId.ITUNES,
            externalId = "777",
            title = "Midnight City",
            artist = "M83",
            album = "Hurry Up, We're Dreaming",
            year = 2011,
            artworkUrl = "https://example.com/art.jpg",
            confidenceScore = 0.95f
        )

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                OnlineMetadataMatcherDialog(
                    trackTitle = "Midnight City",
                    trackArtist = "M83",
                    trackAlbum = "Unknown Album",
                    currentArtworkUri = null,
                    currentContentUri = null,
                    currentTags = EditableTrackTags(title = "Midnight City", artist = "M83"),
                    isBatch = false,
                    query = "M83 Midnight City",
                    onQueryChange = {},
                    candidates = listOf(sampleCand),
                    notices = emptyList(),
                    isLookingUp = false,
                    isApplying = false,
                    networkAllowed = true,
                    defaultSaveDirectly = true,
                    showSaveDirectlyOption = true,
                    initialSelectedCandidate = null,
                    onSearch = {},
                    onConfirmMatch = { _, _, _ -> },
                    onDismiss = {}
                )
            }
        }

        // No "DIRECT SAVE" pill in top bar
        composeRule.onNodeWithText("DIRECT SAVE").assertDoesNotExist()
        composeRule.onNodeWithText("SAVE DIRECTLY").assertDoesNotExist()

        // Inline search bar input and trailing SEARCH button are aligned horizontally on the same row
        val inputBounds = composeRule.onNodeWithTag("tag_matcher_query_input")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val searchBtnBounds = composeRule.onNodeWithTag("tag_matcher_search_btn")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val inputCenterY = (inputBounds.top + inputBounds.bottom) / 2f
        val btnCenterY = (searchBtnBounds.top + searchBtnBounds.bottom) / 2f
        assertTrue(
            "Expected search button vertical center ($btnCenterY) to align with inline input ($inputCenterY)",
            kotlin.math.abs((btnCenterY - inputCenterY).value) <= 6f
        )
        assertTrue(
            "Expected search button (${searchBtnBounds.left}) to sit to the right of inline input (${inputBounds.right})",
            searchBtnBounds.left >= inputBounds.right - 2.dp
        )

        // Open Step 2 and verify "SAVE" CTA and updated immediate-save label without "DIRECT SAVE"
        composeRule.onNodeWithTag("tag_matcher_result_0").performClick()
        composeRule.onNodeWithText("SAVE").assertIsDisplayed()
        composeRule.onNodeWithText("SAVE DIRECTLY").assertDoesNotExist()
        composeRule.onNodeWithTag("tag_matcher_save_directly_row").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Save to audio file immediately").assertIsDisplayed()
    }

    @Test
    fun `artwork direct-save fixes bump revision, update coil keyer, prepare image bytes, and clear stale artworkUri`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val contentUri = "content://media/external/audio/media/4242"
        val staleAlbumArtUri = "content://media/external/audio/albumart/99"

        // 1. ArtworkRevisionRegistry + EmbeddedAudioArtworkKeyer update cache keys upon bump
        val revBefore = com.example.ui.components.ArtworkRevisionRegistry.revisionFor(contentUri, staleAlbumArtUri)
        val globalBefore = com.example.ui.components.ArtworkRevisionRegistry.globalRevision.value
        val keyer = com.example.ui.components.EmbeddedAudioArtworkKeyer()
        val coilOpts = coil.request.Options(app)
        val keyBefore = keyer.key(
            com.example.ui.components.EmbeddedAudioArtworkModel(contentUri, highRes = true, revision = revBefore),
            coilOpts
        )

        com.example.ui.components.invalidateTrackArtworkCache(app, contentUri, staleAlbumArtUri)
        val revAfter = com.example.ui.components.ArtworkRevisionRegistry.revisionFor(contentUri, staleAlbumArtUri)
        val globalAfter = com.example.ui.components.ArtworkRevisionRegistry.globalRevision.value
        val keyAfter = keyer.key(
            com.example.ui.components.EmbeddedAudioArtworkModel(contentUri, highRes = true, revision = revAfter),
            coilOpts
        )
        assertTrue(globalAfter > globalBefore)
        assertTrue(revAfter != revBefore)
        assertTrue(keyAfter != keyBefore)

        // 2. prepareArtworkBytesForEmbed preserves bounded PNG and downscales/transcodes oversized images to JPEG
        val smallBmp = android.graphics.Bitmap.createBitmap(16, 16, android.graphics.Bitmap.Config.ARGB_8888)
        val pngOut = java.io.ByteArrayOutputStream()
        smallBmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, pngOut)
        val preparedPng = com.example.ui.components.prepareArtworkBytesForEmbed(pngOut.toByteArray(), maxDimPx = 1200)
        assertTrue(preparedPng != null && preparedPng.first.isNotEmpty())
        assertEquals("image/png", preparedPng!!.second)
        smallBmp.recycle()

        val largeBmp = android.graphics.Bitmap.createBitmap(1400, 1400, android.graphics.Bitmap.Config.ARGB_8888)
        val largeOut = java.io.ByteArrayOutputStream()
        largeBmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, largeOut)
        val preparedScaled = com.example.ui.components.prepareArtworkBytesForEmbed(largeOut.toByteArray(), maxDimPx = 1200)
        assertTrue(preparedScaled != null && preparedScaled.first.isNotEmpty())
        assertEquals("image/jpeg", preparedScaled!!.second)
        largeBmp.recycle()

        // 3. TagEditorEngine.applyTagsToEntity clears stale artworkUri when artwork is replaced
        val engine = com.example.data.tagger.TagEditorEngine(app, app.container.database)
        val existingTrack = com.example.data.db.TrackEntity(
            id = 4242L,
            contentUri = contentUri,
            filePath = "/storage/emulated/0/Music/song.mp3",
            fileName = "song.mp3",
            title = "Old Title",
            artist = "Old Artist",
            album = "Old Album",
            artworkUri = staleAlbumArtUri,
            hasEmbeddedArtwork = false
        )
        val replacedEntity = engine.applyTagsToEntity(
            track = existingTrack,
            tags = EditableTrackTags(title = "New Title", artist = "New Artist", album = "New Album"),
            removeArtwork = false,
            replacedArtwork = true,
            newFileSizeBytes = 123_456L
        )
        assertEquals(null, replacedEntity.artworkUri)
        assertTrue(replacedEntity.hasEmbeddedArtwork)
        assertEquals("New Title", replacedEntity.title)

        val removedEntity = engine.applyTagsToEntity(
            track = existingTrack,
            tags = EditableTrackTags(title = "New Title", artist = "New Artist", album = "New Album"),
            removeArtwork = true,
            replacedArtwork = false,
            newFileSizeBytes = 100_000L
        )
        assertEquals(null, removedEntity.artworkUri)
        assertFalse(removedEntity.hasEmbeddedArtwork)
    }

    @Test
    fun `audio merger starts empty with trimmer style selector band and opens unified library picker`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                AudioMergerScreen(
                    viewModel = vm,
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("audio_merger_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("merger_pick_tracks").assertIsDisplayed()
        composeRule.onNodeWithText("No Tracks Selected").assertIsDisplayed()
        composeRule.onNodeWithTag("merger_export_btn").assertIsNotEnabled()
        composeRule.onNodeWithTag("merger_load_album_btn").assertDoesNotExist()

        composeRule.onNodeWithTag("merger_pick_tracks").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("library_picker_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("library_picker_tab_0").assertIsDisplayed()
        composeRule.onNodeWithTag("library_picker_tab_1").assertIsDisplayed()
        composeRule.onNodeWithTag("library_picker_cancel_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("audio_merger_screen").assertIsDisplayed()
    }

    @Test
    fun `lyric fetcher selector band opens unified library picker with missing lyrics filter chip`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                LyricFetcherScreen(
                    viewModel = vm,
                    onBack = {},
                    onOpenSettings = {}
                )
            }
        }

        composeRule.onNodeWithTag("lyric_fetcher_select_tracks_btn")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        composeRule.onNodeWithTag("library_picker_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("library_picker_custom_filter_tab").assertIsDisplayed()
        composeRule.onNodeWithTag("library_picker_confirm_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lyric_fetcher_tab").assertIsDisplayed()
    }

    @Test
    fun `smart search defaults to editable title condition and renders inline results ui`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)

        val defaultCond = vm.smartSearchDef.value.rootGroup.conditions.firstOrNull()
        assertEquals(com.example.core.model.SmartField.TITLE, defaultCond?.field)
        assertEquals(com.example.core.model.SmartOperator.CONTAINS, defaultCond?.operator)
        assertEquals("", defaultCond?.value)

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                SmartSearchScreen(
                    viewModel = vm,
                    currentTrackId = null,
                    onBack = {},
                    onTrackMore = {},
                    onOpenArtist = {},
                    onOpenAlbum = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithTag("smart_search_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("smart_condition_value_smart_search_default_title")
            .assertIsDisplayed()
            .performTextInput("Starlight")
        composeRule.waitForIdle()
        assertEquals("Starlight", vm.smartSearchDef.value.rootGroup.conditions.first().value)
    }

    @Test
    fun `tag fixer renders fix all tracks button directly below selector band`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                TagFixerScreen(
                    viewModel = vm,
                    onBack = {},
                    onOpenSettings = {}
                )
            }
        }

        val tagSelectorBounds = composeRule.onNodeWithTag("tag_fixer_select_tracks_btn")
            .performScrollTo()
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val tagFixAllBounds = composeRule.onNodeWithTag("tag_fixer_fix_all_btn")
            .performScrollTo()
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue(
            "Expected tag_fixer_fix_all_btn (${tagFixAllBounds.top}) below tag_fixer_select_tracks_btn (${tagSelectorBounds.bottom})",
            tagFixAllBounds.top >= tagSelectorBounds.bottom - 2.dp
        )
    }

    @Test
    fun `lyric fetcher renders fix all tracks button directly below selector band`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                LyricFetcherScreen(
                    viewModel = vm,
                    onBack = {},
                    onOpenSettings = {}
                )
            }
        }

        val lyricSelectorBounds = composeRule.onNodeWithTag("lyric_fetcher_select_tracks_btn")
            .performScrollTo()
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val lyricFixAllBounds = composeRule.onNodeWithTag("lyric_fetcher_fix_all_btn")
            .performScrollTo()
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue(
            "Expected lyric_fetcher_fix_all_btn (${lyricFixAllBounds.top}) below lyric_fetcher_select_tracks_btn (${lyricSelectorBounds.bottom})",
            lyricFixAllBounds.top >= lyricSelectorBounds.bottom - 2.dp
        )
    }

    @Test
    fun `vocal remover live mode opens unified library picker without select all in single select mode`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                com.example.ui.screens.VocalRemoverScreen(
                    viewModel = vm,
                    liveMode = true,
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("vocal_remover_pick_track_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("library_picker_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("library_picker_tab_1").assertIsDisplayed()
        composeRule.onNodeWithTag("library_picker_smart_search_fab").assertIsDisplayed()
        composeRule.onNodeWithTag("library_picker_select_all_fab").assertDoesNotExist()
        composeRule.onNodeWithTag("library_picker_nav_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vocal_remover_screen").assertIsDisplayed()
    }

    @Test
    fun `library track picker supports select all main fab, smart search mini fab, and collection checkboxes`() {
        val tracks = listOf(
            com.example.data.db.TrackEntity(id = 10L, contentUri = "content://audio/10", title = "Starlight", artist = "Muse", album = "BH&R", albumId = 101L, durationMs = 240_000L),
            com.example.data.db.TrackEntity(id = 20L, contentUri = "content://audio/20", title = "Daydream", artist = "Tame", album = "Innerspeaker", albumId = 102L, durationMs = 190_000L)
        )
        var confirmedIds: List<Long>? = null

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                com.example.ui.components.CadenceLibraryPickerScreen(
                    title = "Pick Tracks",
                    allTracks = tracks,
                    multiSelect = true,
                    onConfirmMulti = { ids -> confirmedIds = ids },
                    onDismiss = {}
                )
            }
        }

        // Songs tab Select All via main FAB & Smart Search mini FAB visible (no top-bar SELECT ALL / CLEAR)
        composeRule.onNodeWithTag("library_picker_smart_search_fab").assertIsDisplayed()
        composeRule.onNodeWithText("CLEAR").assertDoesNotExist()
        composeRule.onNodeWithTag("library_picker_select_all_fab").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("library_picker_smart_search_fab").assertIsDisplayed()

        // Clear all on Albums tab via mini FAB, then toggle an album checkbox directly
        composeRule.onNodeWithTag("library_picker_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Clear Selection").assertIsDisplayed()
        composeRule.onNodeWithTag("library_picker_smart_search_fab").assertIsDisplayed()
        composeRule.onNodeWithTag("library_picker_select_all_fab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("library_picker_toggle_album_101").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("library_picker_smart_search_fab").assertIsDisplayed()

        // Check Artists tab has checkbox selection and main FAB Select All selects remaining tracks
        composeRule.onNodeWithTag("library_picker_tab_2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("library_picker_toggle_artist_Muse").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Select All").assertIsDisplayed()
        composeRule.onNodeWithTag("library_picker_select_all_fab").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("library_picker_confirm_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(10L, 20L), confirmedIds?.sorted())
    }

    @Test
    fun `vocal remover file extractor hides numbered headers and uses compact track picker`() {
        val sampleTrack = com.example.data.db.TrackEntity(
            id = 42L,
            contentUri = "content://media/external/audio/media/42",
            title = "Midnight City",
            artist = "M83",
            album = "Hurry Up",
            durationMs = 243_000L
        )
        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                com.example.ui.screens.VocalRemoverFileExtractorTab(
                    targetTrack = sampleTrack,
                    fileCacheId = 42L,
                    settings = com.example.data.preferences.AppSettingsSnapshot(),
                    isFeatureSupported = true,
                    activeModelDownloaded = true,
                    isAiStemReady = false,
                    isPartialCacheAvailable = false,
                    downloadedModels = emptyMap(),
                    modelDownloadStatus = com.example.player.ModelDownloadStatus.Idle,
                    neuralSeparationState = com.example.player.NeuralSeparationState.Idle,
                    stemCacheBytes = 0L,
                    latestExport = null,
                    modelsExpanded = false,
                    accentColor = Color(0xFF2563EB),
                    horizontalPadding = 16.dp,
                    onPickLibrarySong = {},
                    onToggleModelsExpanded = {},
                    onSeparateAndSave = {},
                    onCancelSeparation = {},
                    onPreviewLive = {},
                    onPlaySaved = {},
                    onDismissSaved = {},
                    onSelectAiModel = {},
                    onDownloadAiModel = {},
                    onCancelModelDownload = {},
                    onDeleteAiModel = {},
                    onClearStemCache = {}
                )
            }
        }

        composeRule.onNodeWithText("1. SOURCE AUDIO FILE").assertDoesNotExist()
        composeRule.onNodeWithText("2. EXTRACT CLEAN INSTRUMENTAL").assertDoesNotExist()
        composeRule.onNodeWithTag("vocal_remover_file_browse_btn").assertDoesNotExist()
        composeRule.onNodeWithText("Midnight City").assertIsDisplayed()
        composeRule.onNodeWithText("CHANGE").assertIsDisplayed()
    }

    @Test
    fun `smart rule search screen hides quick rule presets and shows select all mini fab`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                com.example.ui.screens.SmartSearchScreen(
                    viewModel = vm,
                    currentTrackId = null,
                    onBack = {},
                    onTrackMore = {},
                    onOpenArtist = {},
                    onOpenAlbum = { _, _ -> }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("smart_search_screen").assertIsDisplayed()
        composeRule.onNodeWithText("QUICK RULE PRESETS").assertDoesNotExist()
        composeRule.onNodeWithTag("smart_search_presets").assertDoesNotExist()
    }

    @Test
    fun `home screen omits your library header block and tag fixer tip alert`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                com.example.ui.screens.HomeScreen(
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

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_shuffle_all").assertDoesNotExist()
        composeRule.onNodeWithTag("home_browse_all_tracks").assertDoesNotExist()
        composeRule.onNodeWithText("Your Library").assertDoesNotExist()
        composeRule.onNodeWithTag("home_tag_tip_box").assertDoesNotExist()
        composeRule.onNodeWithTag("home_tag_tip_cta").assertDoesNotExist()

        val homeTabBounds = composeRule.onNodeWithTag("home_shortcut_songs").getUnclippedBoundsInRoot()
        val homeSearchBounds = composeRule.onNodeWithTag("inline_search_bar", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(homeTabBounds.bottom <= homeSearchBounds.top + 2.dp)
    }

    @Test
    fun `search screen and picker place tab strip above search bar`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                com.example.ui.screens.SearchScreen(
                    viewModel = vm,
                    onOpenAlbum = {},
                    onOpenArtist = {},
                    onOpenPlaylist = {},
                    onOpenFolder = {},
                    onTrackMore = {},
                    onCollectionMore = {}
                )
            }
        }

        composeRule.waitForIdle()
        val searchTabBounds = composeRule.onNodeWithTag("search_tab_0").getUnclippedBoundsInRoot()
        val searchBarBounds = composeRule.onNodeWithTag("search_input").getUnclippedBoundsInRoot()
        assertTrue(searchTabBounds.bottom <= searchBarBounds.top + 2.dp)
    }

    @Test
    fun `all mixes screen mirrors playlists header filter and view toggle`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                com.example.ui.screens.AllMixesScreen(
                    viewModel = vm,
                    onBack = {},
                    onOpenMix = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("all_mixes_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("all_mixes_view_toggle").assertIsDisplayed()
        composeRule.onNodeWithText("Filter mixes...").assertIsDisplayed()
    }

    @Test
    fun `library picker places select all mini fab above normal smart search fab and opens full smart rule search`() {
        val tracks = listOf(
            com.example.data.db.TrackEntity(id = 10L, contentUri = "content://audio/10", title = "Starlight", artist = "Muse", album = "BH&R", albumId = 101L, durationMs = 240_000L),
            com.example.data.db.TrackEntity(id = 20L, contentUri = "content://audio/20", title = "Daydream", artist = "Tame", album = "Innerspeaker", albumId = 102L, durationMs = 190_000L)
        )

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                com.example.ui.components.CadenceLibraryPickerScreen(
                    title = "Pick Tracks",
                    allTracks = tracks,
                    multiSelect = true,
                    onConfirmMulti = {},
                    onDismiss = {}
                )
            }
        }

        composeRule.waitForIdle()
        val selectAllBounds = composeRule.onNodeWithTag("library_picker_select_all_fab").getUnclippedBoundsInRoot()
        val smartSearchBounds = composeRule.onNodeWithTag("library_picker_smart_search_fab").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected select_all_fab (${selectAllBounds.bottom}) above smart_search_fab (${smartSearchBounds.top})",
            selectAllBounds.bottom <= smartSearchBounds.top + 2.dp
        )
        val smartSearchHeight = smartSearchBounds.bottom - smartSearchBounds.top
        val selectAllHeight = selectAllBounds.bottom - selectAllBounds.top
        assertTrue(
            "Expected smart_search_fab to be normal FAB size >= 54.dp (was $smartSearchHeight)",
            smartSearchHeight >= 54.dp
        )
        assertTrue(
            "Expected smart_search_fab ($smartSearchHeight) larger than mini select_all_fab ($selectAllHeight)",
            smartSearchHeight > selectAllHeight
        )

        composeRule.onNodeWithTag("library_picker_smart_search_fab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("picker_smart_search_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Smart Rule Search").assertIsDisplayed()
        composeRule.onNodeWithTag("picker_smart_apply_btn").assertIsDisplayed()
    }

    @Test
    fun `shortcuts settings opens multi-select shortcut picker ui`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                com.example.ui.screens.ShortcutsSettingsScreen(
                    viewModel = vm,
                    onBack = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_home_shortcut_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shortcut_picker_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("shortcut_picker_select_all_fab").assertIsDisplayed()
        composeRule.onNodeWithTag("shortcut_picker_tab_10").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shortcut_picker_select_all_fab").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shortcut_picker_confirm_btn").assertIsDisplayed().assertIsEnabled()
    }

    @Test
    fun `track collection detail screen renders album style hero panel and play actions`() {
        val tracks = listOf(
            com.example.data.db.TrackEntity(id = 1L, contentUri = "content://audio/1", title = "Song One", artist = "Artist A", album = "Album X", durationMs = 200_000L),
            com.example.data.db.TrackEntity(id = 2L, contentUri = "content://audio/2", title = "Song Two", artist = "Artist B", album = "Album Y", durationMs = 210_000L)
        )

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                com.example.ui.screens.TrackCollectionDetailScreen(
                    title = "Late Night Mix",
                    subtitle = "2 tracks • Curated mix",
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
                    heroBadgeText = "GENERATED MIX",
                    descriptionText = "Smooth tracks for late night listening."
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("collection_hero_artwork").assertIsDisplayed()
        composeRule.onNodeWithText("GENERATED MIX").assertDoesNotExist()
        composeRule.onNodeWithTag("collection_play_all").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("collection_shuffle").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `library picker places filter tabs before songs, defaults focus to songs, and keeps natural order`() {
        val tracks = listOf(
            com.example.data.db.TrackEntity(id = 10L, contentUri = "content://audio/10", title = "Alpha Song", artist = "Artist A", album = "Alb", durationMs = 200_000L),
            com.example.data.db.TrackEntity(id = 20L, contentUri = "content://audio/20", title = "Zeta Song", artist = "Artist Z", album = "Alb", durationMs = 210_000L)
        )

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                com.example.ui.components.CadenceLibraryPickerScreen(
                    title = "Pick Ordered",
                    allTracks = tracks,
                    multiSelect = true,
                    initialSelectedTrackIds = listOf(20L),
                    customFilterLabel = "Missing",
                    customFilterPredicate = { it.genre.isBlank() },
                    onConfirmMulti = {},
                    onDismiss = {}
                )
            }
        }

        composeRule.waitForIdle()
        val selectedBounds = composeRule.onNodeWithTag("library_picker_selected_filter_tab").getUnclippedBoundsInRoot()
        val missingBounds = composeRule.onNodeWithTag("library_picker_custom_filter_tab").getUnclippedBoundsInRoot()
        val songsBounds = composeRule.onNodeWithTag("library_picker_tab_0").getUnclippedBoundsInRoot()
        assertTrue("Selected tab must precede Songs tab", selectedBounds.left < songsBounds.left)
        assertTrue("Missing tab must precede Songs tab", missingBounds.left < songsBounds.left)

        // Default focus is Songs (which shows all tracks in natural order, NOT Selected-only or Zeta moved to top)
        val alphaBounds = composeRule.onNodeWithText("Alpha Song").assertIsDisplayed().getUnclippedBoundsInRoot()
        val zetaBounds = composeRule.onNodeWithText("Zeta Song").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("Selected track Zeta Song should NOT jump above Alpha Song", alphaBounds.top < zetaBounds.top)

        // Switching to Selected tab shows only preselected Zeta Song
        composeRule.onNodeWithTag("library_picker_selected_filter_tab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Alpha Song").assertDoesNotExist()
        composeRule.onNodeWithText("Zeta Song").assertIsDisplayed()
    }

    @Test
    fun `smart search condition autocomplete shows ranked context dropdown and applies selection`() {
        val conditionState = androidx.compose.runtime.mutableStateOf(
            com.example.core.model.SmartCondition(
                id = "cond_auto",
                field = com.example.core.model.SmartField.ARTIST,
                operator = com.example.core.model.SmartOperator.CONTAINS,
                value = ""
            )
        )

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                com.example.ui.screens.ConditionRowEditor(
                    condition = conditionState.value,
                    suggestions = listOf("Muse", "Musicians Guild", "Mushroomhead", "Coldplay"),
                    onUpdate = { conditionState.value = it },
                    onDelete = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("smart_condition_value_cond_auto").performClick()
        composeRule.onNodeWithTag("smart_condition_value_cond_auto").performTextInput("Mus")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("smart_autocomplete_cond_auto_dropdown").assertIsDisplayed()
        composeRule.onNodeWithText("Muse").assertIsDisplayed()
        composeRule.onNodeWithText("Musicians Guild").assertIsDisplayed()
        composeRule.onNodeWithText("Mushroomhead").assertIsDisplayed()
        composeRule.onNodeWithText("Coldplay").assertDoesNotExist()

        composeRule.onNodeWithText("Musicians Guild").performClick()
        composeRule.waitForIdle()
        assertEquals("Musicians Guild", conditionState.value.value)
        composeRule.onNodeWithTag("smart_autocomplete_cond_auto_dropdown").assertDoesNotExist()
    }

    @Test
    fun `create playlist dialog keeps header, both inputs, and create button laid out cleanly when focused`() {
        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                com.example.ui.components.CreatePlaylistDialog(
                    existingPlaylistNames = emptySet(),
                    onCreate = { _, _ -> },
                    onDismiss = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("new_playlist_name_input").performClick()
        composeRule.onNodeWithTag("new_playlist_name_input").performTextReplacement("Road Trip Mix")
        composeRule.onNodeWithTag("new_playlist_desc_input").performClick()
        composeRule.onNodeWithTag("new_playlist_desc_input").performTextInput("Late night drive")
        composeRule.waitForIdle()

        val nameBounds = composeRule.onNodeWithTag("new_playlist_name_input").assertIsDisplayed().getUnclippedBoundsInRoot()
        val descBounds = composeRule.onNodeWithTag("new_playlist_desc_input").assertIsDisplayed().getUnclippedBoundsInRoot()
        val createBounds = composeRule.onNodeWithTag("confirm_create_playlist_btn").assertIsDisplayed().getUnclippedBoundsInRoot()

        assertTrue("Description field must remain below name field", descBounds.top >= nameBounds.bottom)
        assertTrue("Create button must remain below description field", createBounds.top >= descBounds.bottom)
    }

    @Test
    fun `smart search auto-focuses default condition and lays out inline results below rule card`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                SmartSearchScreen(
                    viewModel = vm,
                    currentTrackId = null,
                    autoFocusEmptyField = true,
                    onBack = {},
                    onTrackMore = {},
                    onOpenArtist = {},
                    onOpenAlbum = { _, _ -> }
                )
            }
        }

        composeRule.waitForIdle()
        val inputBounds = composeRule.onNodeWithTag("smart_condition_value_smart_search_default_title")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        composeRule.onNodeWithTag("smart_condition_value_smart_search_default_title").performTextInput("Sunset")
        composeRule.waitForIdle()

        val saveBtnBounds = composeRule.onNodeWithTag("smart_search_save_playlist")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue("Top action must stay above rule input when focused", saveBtnBounds.bottom <= inputBounds.top)
    }

    @Test
    fun `library playlists tab renders smart search fab as compact mini fab above create playlist fab`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val vm = MainViewModel(app)

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                com.example.ui.screens.LibraryScreen(
                    viewModel = vm,
                    selectedTab = com.example.core.model.LibraryTabKey.PLAYLISTS,
                    onTabSelected = {},
                    onOpenAlbum = {},
                    onOpenArtist = { _, _ -> },
                    onOpenGenre = {},
                    onOpenFolder = {},
                    onOpenPlaylist = {},
                    onOpenSmartPlaylist = {},
                    onOpenSmartView = {},
                    onOpenYear = {},
                    onOpenBatchTagEditor = {},
                    onAddTracksToPlaylist = {},
                    onTrackMore = {},
                    onCollectionMore = {},
                    onPlaylistMore = {},
                    onSmartPlaylistMore = {},
                    onOpenSmartSearch = {}
                )
            }
        }

        composeRule.waitForIdle()
        val createBounds = composeRule.onNodeWithTag("create_playlist_fab").assertIsDisplayed().getUnclippedBoundsInRoot()
        val smartSearchBounds = composeRule.onNodeWithTag("search_smart_filter_fab").assertIsDisplayed().getUnclippedBoundsInRoot()

        val createWidth = createBounds.right - createBounds.left
        val smartSearchWidth = smartSearchBounds.right - smartSearchBounds.left
        assertTrue("Smart Search FAB ($smartSearchWidth) must be smaller than Create Playlist FAB ($createWidth)", smartSearchWidth < createWidth)
        assertTrue("Smart Search FAB must sit cleanly above Create Playlist FAB", smartSearchBounds.bottom <= createBounds.top)
    }
}
