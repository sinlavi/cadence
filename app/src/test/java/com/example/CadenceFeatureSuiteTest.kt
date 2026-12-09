package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.example.core.model.HomeLayoutMode
import com.example.core.model.HomeSectionKey
import com.example.core.model.HomeShortcutItem
import com.example.core.model.HomeShortcutKind
import com.example.core.model.HomeShortcutSorter
import com.example.core.model.ListeningReviewSummary
import com.example.core.model.SmartCombinator
import com.example.core.model.SmartCondition
import com.example.core.model.SmartField
import com.example.core.model.SmartOperator
import com.example.core.model.SmartPlaylistDefinition
import com.example.core.model.SmartRuleGroup
import com.example.data.smart.SmartPlaylistEvaluator
import com.example.ui.navigation.CadenceRoute
import com.example.ui.screens.LyricCardStyle
import com.example.ui.screens.resolveLyricCardPalette
import com.example.ui.theme.ArtworkPaletteColors
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CadenceFeatureSuiteTest {

    @Test
    fun smartPlaylistEvaluator_compilesNewFieldsAndOperators() {
        val def = SmartPlaylistDefinition(
            rootGroup = SmartRuleGroup(
                id = "g1",
                combinator = SmartCombinator.ALL,
                conditions = listOf(
                    SmartCondition("c1", SmartField.COMMENT, SmartOperator.ENDS_WITH, "master"),
                    SmartCondition("c2", SmartField.RECORD_LABEL, SmartOperator.CONTAINS, "Blue Note"),
                    SmartCondition("c3", SmartField.FILE_SIZE_MB, SmartOperator.GREATER_EQUAL, "25"),
                    SmartCondition("c4", SmartField.SAMPLE_RATE, SmartOperator.GREATER_EQUAL, "48000"),
                    SmartCondition("c5", SmartField.BIT_DEPTH, SmartOperator.GREATER_EQUAL, "24"),
                    SmartCondition("c6", SmartField.DISC_NUMBER, SmartOperator.LESS_EQUAL, "2"),
                    SmartCondition("c7", SmartField.LYRICS, SmartOperator.IS_TRUE)
                )
            ),
            maxResults = 120
        )

        val query = SmartPlaylistEvaluator.buildSmartPlaylistQuery(def, nowMs = 1_750_000_000_000L)
        val sql = query.sql

        assertTrue(sql.contains("comment LIKE '%' || ? COLLATE NOCASE"))
        assertTrue(sql.contains("recordLabel LIKE '%' || ? || '%' COLLATE NOCASE"))
        assertTrue(sql.contains("(fileSizeBytes / 1048576.0) >= ?"))
        assertTrue(sql.contains("sampleRateHz >= ?"))
        assertTrue(sql.contains("bitDepth >= ?"))
        assertTrue(sql.contains("discNumber <= ?"))
        assertTrue(sql.contains("hasLyrics = 1"))
        assertTrue(sql.contains("LIMIT 120"))
        assertEquals(6, query.argCount)
    }

    @Test
    fun resolveLyricCardPalette_enforcesAccessibleContrastAcrossAllStylesAndSeeds() {
        val brightArtwork = ArtworkPaletteColors(
            dominant = Color(0xFFFDE047), // very bright yellow
            vibrant = Color(0xFFFEF08A),
            muted = Color(0xFFFACC15),
            onAccent = Color(0xFF0E1118)
        )
        val darkArtwork = ArtworkPaletteColors(
            dominant = Color(0xFF0A1024), // deep midnight navy
            vibrant = Color(0xFF1E3A8A),
            muted = Color(0xFF172554),
            onAccent = Color.White
        )

        val cases = listOf(
            resolveLyricCardPalette(LyricCardStyle.DARK, Color(0xFF1D4ED8), null),
            resolveLyricCardPalette(LyricCardStyle.LIGHT, Color(0xFF93C5FD), null),
            resolveLyricCardPalette(LyricCardStyle.ARTWORK, Color(0xFF2563EB), brightArtwork),
            resolveLyricCardPalette(LyricCardStyle.ARTWORK, Color(0xFF2563EB), darkArtwork)
        )

        cases.forEach { palette ->
            val inkContrast = ColorUtils.calculateContrast(palette.ink.toArgb(), palette.topBg.toArgb())
            val accentContrast = ColorUtils.calculateContrast(palette.accent.toArgb(), palette.topBg.toArgb())
            assertTrue("Expected ink WCAG AA contrast >= 4.5 but was $inkContrast", inkContrast >= 4.5)
            assertTrue("Expected accent contrast >= 4.5 but was $accentContrast", accentContrast >= 4.5)
        }
    }

    @Test
    fun homeLayoutEnumsAndShortcutSorter_workAsExpected() {
        assertEquals(6, HomeLayoutMode.entries.size)
        assertTrue(HomeLayoutMode.COMPACT_FEED in HomeLayoutMode.entries)
        assertTrue(HomeLayoutMode.CURATED_STACK in HomeLayoutMode.entries)
        assertEquals(10, HomeSectionKey.entries.size)

        val items = listOf(
            HomeShortcutItem(
                id = HomeShortcutSorter.shortcutId(HomeShortcutKind.ACTION, "unplayed"),
                kind = HomeShortcutKind.ACTION,
                title = "Unplayed",
                targetKey = "unplayed",
                useCount = 12
            ),
            HomeShortcutItem(
                id = HomeShortcutSorter.shortcutId(HomeShortcutKind.ALBUM, "Discovery"),
                kind = HomeShortcutKind.ALBUM,
                title = "Discovery",
                targetKey = "Discovery",
                isPinned = true,
                useCount = 1
            ),
            HomeShortcutItem(
                id = HomeShortcutSorter.shortcutId(HomeShortcutKind.LAST_PAGE, "last_page"),
                kind = HomeShortcutKind.LAST_PAGE,
                title = "Last Page",
                targetKey = "last_page"
            ),
            HomeShortcutItem(
                id = HomeShortcutSorter.shortcutId(HomeShortcutKind.LAST_TRACK, "last_track"),
                kind = HomeShortcutKind.LAST_TRACK,
                title = "Last Track",
                targetKey = "last_track"
            ),
            HomeShortcutItem(
                id = HomeShortcutSorter.shortcutId(HomeShortcutKind.ACTION, "removed_item"),
                kind = HomeShortcutKind.ACTION,
                title = "Removed",
                targetKey = "removed_item",
                isRemoved = true,
                useCount = 99
            )
        )

        val sorted = HomeShortcutSorter.sortActiveShortcuts(items)
        assertEquals(4, sorted.size)
        assertEquals("Discovery", sorted[0].title) // pinned always first
        assertEquals(HomeShortcutKind.LAST_PAGE, sorted[1].kind) // protected #1: Recent Page
        assertEquals(HomeShortcutKind.LAST_TRACK, sorted[2].kind) // protected #2: Current Track
        assertEquals("Unplayed", sorted[3].title)  // highest useCount after protected shortcuts
    }

    @Test
    fun listeningReviewSummaryAndFullScreenSettingsRoutes_serializeCleanly() {
        val summary = ListeningReviewSummary(
            periodKey = "2026",
            periodLabel = "2026 Year in Music",
            isYearly = true,
            totalListenMs = 14_400_000L,
            totalPlays = 80,
            completionCount = 72,
            skipCount = 8,
            uniqueTracksCount = 45,
            uniqueArtistsCount = 19,
            uniqueAlbumsCount = 24,
            activeDaysCount = 12,
            losslessPlaysCount = 40,
            losslessSharePercent = 50f,
            avgTrackDurationMs = 180_000L,
            dailyAvgListenMs = 1_200_000L,
            morningPlays = 10,
            afternoonPlays = 22,
            eveningPlays = 30,
            nightPlays = 18,
            topDecadeLabel = "2020s",
            funEquivalentLabel = "4 full-length albums",
            longestStreakDays = 5
        )
        val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
        val decodedSummary = json.decodeFromString<ListeningReviewSummary>(json.encodeToString(summary))
        assertEquals(50f, decodedSummary.losslessSharePercent, 0.001f)
        assertEquals(5, decodedSummary.longestStreakDays)
        assertEquals("2020s", decodedSummary.topDecadeLabel)
        assertEquals("4 full-length albums", decodedSummary.funEquivalentLabel)

        val miniRoute: CadenceRoute = CadenceRoute.MiniPlayerSettings
        val gestureRoute: CadenceRoute = CadenceRoute.GestureSettings
        assertEquals(miniRoute, json.decodeFromString<CadenceRoute>(json.encodeToString(miniRoute)))
        assertEquals(gestureRoute, json.decodeFromString<CadenceRoute>(json.encodeToString(gestureRoute)))
    }

    @Test
    fun trimmerAndMergerRoutesAndManifestAliases_resolveProperly() {
        val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
        val trimRoute: CadenceRoute = CadenceRoute.ToolTrimmer(
            trackId = -1L,
            externalUri = "content://media/external/audio/media/42"
        )
        val mergeRoute: CadenceRoute = CadenceRoute.ToolMerger(
            trackIdsCsv = "",
            externalUrisCsv = "content%3A%2F%2Fmedia%2F1,content%3A%2F%2Fmedia%2F2"
        )
        assertEquals(trimRoute, json.decodeFromString<CadenceRoute>(json.encodeToString(trimRoute)))
        assertEquals(mergeRoute, json.decodeFromString<CadenceRoute>(json.encodeToString(mergeRoute)))

        val app = org.robolectric.RuntimeEnvironment.getApplication()
        val pm = app.packageManager
        val viewIntent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
            setDataAndType(android.net.Uri.parse("content://media/external/audio/media/42"), "audio/mpeg")
        }
        val viewMatches = pm.queryIntentActivities(viewIntent, 0).map { it.activityInfo.name }
        assertTrue(viewMatches.any { it.endsWith("OpenWithTrimmerAlias") })
        assertTrue(viewMatches.any { it.endsWith("OpenWithMergerAlias") })

        val sendMultipleIntent = android.content.Intent(android.content.Intent.ACTION_SEND_MULTIPLE).apply {
            type = "audio/*"
        }
        val sendMatches = pm.queryIntentActivities(sendMultipleIntent, 0).map { it.activityInfo.name }
        assertTrue(sendMatches.any { it.endsWith("OpenWithMergerAlias") })
    }
}
