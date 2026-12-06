package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.LrcLine
import com.example.core.model.ThemeBaseMode
import com.example.core.model.ThemeConfig
import com.example.core.model.ThemeTonalStyle
import com.example.data.preferences.SettingsRepository
import com.example.player.PlaybackProgressState
import com.example.ui.components.CuratedThemePresetCard
import com.example.ui.screens.TimelineSyncEditorContent
import com.example.ui.theme.CadenceTheme
import com.example.ui.theme.CuratedThemePresets
import com.example.ui.theme.generateRandomStartupThemeConfig
import com.example.ui.theme.resolveCadenceTonalPalette
import com.example.ui.theme.resolvePresetPreviewPalette
import com.example.ui.theme.resolveThemeModeForDevice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StartupThemeAndSyncedLyricsUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `random startup theme uses system mode and varies across calls`() {
        val generated = (1..8).map { generateRandomStartupThemeConfig() }
        generated.forEach { cfg ->
            assertEquals("adaptive", cfg.presetId)
            assertEquals(ThemeBaseMode.SYSTEM, cfg.baseMode)
            assertEquals(ThemeTonalStyle.TONAL_SPOT, cfg.tonalStyle)
        }
        assertTrue(generated.map { it.primaryHex }.toSet().size > 1)
    }

    @Test
    fun `settings repository persists startup random theme and refreshes on reset`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)
        repo.resetAllSettings()

        val initialFallback = repo.initialFallbackSnapshot().themeConfig
        val warmed = repo.warmUp().themeConfig
        assertEquals(ThemeBaseMode.SYSTEM, warmed.baseMode)
        assertEquals(initialFallback.primaryHex, warmed.primaryHex)

        repo.updateSettings { it.copy(crossfadeSeconds = 3f) }
        val afterOtherEdit = repo.currentSettings().themeConfig
        assertEquals(warmed.primaryHex, afterOtherEdit.primaryHex)

        repo.resetAllSettings()
        val afterReset = repo.warmUp().themeConfig
        assertEquals(ThemeBaseMode.SYSTEM, afterReset.baseMode)
    }

    @Test
    fun `system theme mode resolves light dark and amoled based on device display`() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()

        val standardCfg = Configuration(baseContext.resources.configuration).apply {
            colorMode = Configuration.COLOR_MODE_HDR_NO or Configuration.COLOR_MODE_WIDE_COLOR_GAMUT_NO
        }
        val standardContext = baseContext.createConfigurationContext(standardCfg)

        val lightMode = resolveThemeModeForDevice(
            context = standardContext,
            baseMode = ThemeBaseMode.SYSTEM,
            systemDarkOverride = false
        )
        assertFalse(lightMode.effectiveDark)
        assertFalse(lightMode.isAmoled)

        val standardDarkMode = resolveThemeModeForDevice(
            context = standardContext,
            baseMode = ThemeBaseMode.SYSTEM,
            systemDarkOverride = true
        )
        assertTrue(standardDarkMode.effectiveDark)
        assertFalse(standardDarkMode.isAmoled)

        val oledCfg = Configuration(baseContext.resources.configuration).apply {
            colorMode = Configuration.COLOR_MODE_HDR_YES or Configuration.COLOR_MODE_WIDE_COLOR_GAMUT_YES
        }
        val oledContext = baseContext.createConfigurationContext(oledCfg)

        val oledDarkMode = resolveThemeModeForDevice(
            context = oledContext,
            baseMode = ThemeBaseMode.SYSTEM,
            systemDarkOverride = true
        )
        assertTrue(oledDarkMode.effectiveDark)
        assertTrue(oledDarkMode.isAmoled)

        val amoledPalette = resolveCadenceTonalPalette(
            context = oledContext,
            themeConfig = generateRandomStartupThemeConfig(),
            systemDarkOverride = true
        )
        assertEquals(Color(0xFF000000), amoledPalette.background)

        val oledLightMode = resolveThemeModeForDevice(
            context = oledContext,
            baseMode = ThemeBaseMode.SYSTEM,
            systemDarkOverride = false
        )
        assertFalse(oledLightMode.effectiveDark)
        assertFalse(oledLightMode.isAmoled)
    }

    @Test
    fun `synced lyric editor uses long-press multi-select material checkbox timestamp below input and selection fabs`() {
        val progressFlow = MutableStateFlow(PlaybackProgressState(positionMs = 15_000L, durationMs = 180_000L))
        val initialLines = listOf(
            LrcLine("line_1", 10_000L, "First lyric line"),
            LrcLine("line_2", null, "Second lyric line")
        )

        composeRule.setContent {
            var lines by remember { mutableStateOf(initialLines) }
            var selectedIdx by remember { mutableIntStateOf(0) }
            val listState = rememberLazyListState()

            CadenceTheme(themeConfig = ThemeConfig()) {
                TimelineSyncEditorContent(
                    trackId = 42L,
                    track = null,
                    lines = lines,
                    selectedLineIdx = selectedIdx,
                    onSelectedLineIdxChange = { selectedIdx = it },
                    activeLineIdx = 0,
                    isCurrentPlayingTrack = true,
                    isPlaying = false,
                    isBufferingForActiveTrack = false,
                    syncListState = listState,
                    progressFlow = progressFlow,
                    onTogglePlayPause = {},
                    onSeekBy = {},
                    onSeekToLine = {},
                    onUpdateLines = { lines = it },
                    onStampFocusedLine = { idx, posMs ->
                        val mutable = lines.toMutableList()
                        mutable[idx] = mutable[idx].copy(timeMs = posMs)
                        lines = mutable
                        (idx + 1).coerceAtMost(mutable.lastIndex)
                    },
                    onShiftAll = {},
                    onSaveLyrics = {},
                    onShowMessage = {}
                )
            }
        }

        // Trimmer-style transport button, drag handle, and focused tools strip render in timeline mode
        composeRule.onNodeWithTag("sync_play_pause_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("sync_line_drag_handle_0").assertExists()
        println("SYNC_ROW_0 bounds=" + composeRule.onNodeWithTag("sync_line_row_0").getUnclippedBoundsInRoot())
        println("DRAG_HANDLE_0 bounds=" + composeRule.onNodeWithTag("sync_line_drag_handle_0").getUnclippedBoundsInRoot())
        composeRule.onNodeWithTag("sync_line_drag_handle_0").assertIsDisplayed()
        composeRule.onNodeWithTag("sync_focused_tools_0").assertIsDisplayed()

        // Dedicated top-bar multi-select toggle button is removed; multi-select uses long press
        composeRule.onNodeWithTag("sync_multi_select_toggle_btn").assertDoesNotExist()
        composeRule.onNodeWithTag("sync_selection_done_fab").assertDoesNotExist()
        composeRule.onNodeWithTag("sync_select_all_fab").assertDoesNotExist()

        // Timestamp pill appears below the lyric input field (not next to it)
        val inputBounds = composeRule.onNodeWithTag("sync_line_input_0").getUnclippedBoundsInRoot()
        val timestampBounds = composeRule.onNodeWithTag("sync_line_timestamp_0").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected timestamp pill top (${timestampBounds.top}) >= input bottom (${inputBounds.bottom})",
            timestampBounds.top >= inputBounds.bottom
        )

        // Long-pressing a line activates multi-select mode with Material Checkboxes and selection FABs
        composeRule.onNodeWithTag("sync_line_row_0").performTouchInput { longClick() }

        composeRule.onNodeWithTag("sync_line_checkbox_0")
            .assertIsDisplayed()
            .assertIsOn()
        composeRule.onNodeWithTag("sync_line_checkbox_1")
            .assertIsDisplayed()
            .assertIsOff()

        composeRule.onNodeWithTag("sync_select_all_fab").assertIsDisplayed()
        composeRule.onNodeWithTag("sync_selection_done_fab").assertIsDisplayed()
        composeRule.onNodeWithText("1 selected • Done").assertIsDisplayed()

        // Select All FAB selects remaining lines and updates count
        composeRule.onNodeWithTag("sync_select_all_fab").performClick()
        composeRule.onNodeWithTag("sync_line_checkbox_1").assertIsOn()
        composeRule.onNodeWithText("2 selected • Done").assertIsDisplayed()

        // Done FAB exits multi-select mode
        composeRule.onNodeWithTag("sync_selection_done_fab").performClick()
        composeRule.onNodeWithTag("sync_selection_done_fab").assertDoesNotExist()
        composeRule.onNodeWithTag("sync_line_checkbox_0").assertDoesNotExist()
    }

    @Test
    fun `all curated preset themes use Material You tonal styles and contrast calibration`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(CuratedThemePresets.isNotEmpty())

        CuratedThemePresets.forEach { preset ->
            assertNotEquals(
                "Preset ${preset.id} must use a Material You tonal style",
                ThemeTonalStyle.CLASSIC_SLATE,
                preset.tonalStyle
            )
            assertNull(preset.backgroundHex)
            assertNull(preset.surfaceHex)

            val cfg = ThemeConfig(
                presetId = preset.id,
                baseMode = preset.baseMode,
                primaryHex = preset.primaryHex,
                secondaryHex = preset.secondaryHex,
                tonalStyle = preset.tonalStyle
            )
            val palette = resolveCadenceTonalPalette(context, cfg, systemDarkOverride = true)
            val preview = resolvePresetPreviewPalette(context, preset, systemDarkOverride = true)
            assertEquals(palette.primary, preview.primary)
            assertEquals(palette.tonalSurface, preview.tonalSurface)
            assertTrue(
                "Primary contrast for ${preset.id} should meet >= 3.5",
                ColorUtils.calculateContrast(palette.primary.toArgb(), palette.surface.toArgb()) >= 3.5
            )
        }
    }

    @Test
    fun `curated preset card previews Material You tonal style and handles click`() {
        val slateNight = CuratedThemePresets.first { it.id == "slate_night" }
        var clicked = false

        composeRule.setContent {
            CadenceTheme(themeConfig = ThemeConfig()) {
                CuratedThemePresetCard(
                    preset = slateNight,
                    selected = true,
                    onClick = { clicked = true }
                )
            }
        }

        composeRule.onNodeWithTag("curated_theme_card_slate_night")
            .assertIsDisplayed()
            .performClick()
        composeRule.onNodeWithText("Tonal Spot • Dark").assertIsDisplayed()
        assertTrue(clicked)
    }
}
