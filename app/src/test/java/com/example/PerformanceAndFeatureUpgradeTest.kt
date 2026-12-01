package com.example

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.ListeningReviewSummary
import com.example.core.model.ReviewGenreStat
import com.example.core.model.ReviewRankedAlbum
import com.example.core.model.ReviewRankedArtist
import com.example.core.model.ReviewRankedTrack
import com.example.core.model.SmartCombinator
import com.example.core.model.SmartCondition
import com.example.core.model.SmartField
import com.example.core.model.SmartOperator
import com.example.core.model.SmartRuleGroup
import com.example.core.model.ThemeBaseMode
import com.example.core.model.ThemeConfig
import com.example.core.util.DefaultPlayerHelper
import com.example.core.util.DefaultPlayerPlan
import com.example.data.db.ArtistSummary
import com.example.data.db.TrackEntity
import com.example.data.preferences.AppSettingsSnapshot
import com.example.ui.components.ArtworkBitmapMemoryCache
import com.example.ui.components.GesturePrefsState
import com.example.ui.theme.ArtworkPaletteColors
import com.example.ui.screens.LyricCardStyle
import com.example.ui.screens.RecapPosterDataMode
import com.example.ui.screens.RecapPosterLayout
import com.example.ui.screens.RecapPosterTheme
import com.example.ui.screens.renderRecapPosterBitmap
import com.example.ui.screens.resolveLyricCardPalette
import com.example.ui.screens.resolveRecapPosterPalette
import com.example.ui.screens.summarizeRuleGroup
import com.example.ui.theme.COVER_THEME_DARK_MODE_L
import com.example.ui.theme.COVER_THEME_LIGHT_MODE_L
import com.example.ui.theme.resolveCadenceTonalPalette
import com.example.ui.viewmodel.computePrimaryArtistStats
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PerformanceAndFeatureUpgradeTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun `default player plan detects own package and role held as already default`() {
        val own = "com.aistudio.applet.hnmsqv"
        assertEquals(
            DefaultPlayerPlan.AlreadyDefault,
            DefaultPlayerHelper.resolveDefaultPlayerPlan(
                sdkInt = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
                ownPackage = own,
                roleHeld = true,
                roleAvailableAndUnheld = false,
                resolvedDefaultPackage = null,
                resolvedDefaultLabel = null,
                sampleAudioUri = null
            )
        )
        assertEquals(
            DefaultPlayerPlan.AlreadyDefault,
            DefaultPlayerHelper.resolveDefaultPlayerPlan(
                sdkInt = Build.VERSION_CODES.O,
                ownPackage = own,
                roleHeld = false,
                roleAvailableAndUnheld = false,
                resolvedDefaultPackage = own,
                resolvedDefaultLabel = "Cadence",
                sampleAudioUri = Uri.parse("content://media/external/audio/media/9")
            )
        )
    }

    @Test
    fun `default player plan requests role clears other app defaults or prompts direct audio intent`() {
        val own = "com.aistudio.applet.hnmsqv"
        val sampleUri = Uri.parse("content://media/external/audio/media/42")

        assertEquals(
            DefaultPlayerPlan.RequestMusicRole,
            DefaultPlayerHelper.resolveDefaultPlayerPlan(
                sdkInt = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
                ownPackage = own,
                roleHeld = false,
                roleAvailableAndUnheld = true,
                resolvedDefaultPackage = "android",
                resolvedDefaultLabel = null,
                sampleAudioUri = sampleUri
            )
        )

        val competing = DefaultPlayerHelper.resolveDefaultPlayerPlan(
            sdkInt = Build.VERSION_CODES.O,
            ownPackage = own,
            roleHeld = false,
            roleAvailableAndUnheld = false,
            resolvedDefaultPackage = "com.other.music",
            resolvedDefaultLabel = "Other Player",
            sampleAudioUri = sampleUri
        )
        assertEquals(
            DefaultPlayerPlan.ClearOtherAppDefaults("com.other.music", "Other Player"),
            competing
        )

        val prompt = DefaultPlayerHelper.resolveDefaultPlayerPlan(
            sdkInt = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            ownPackage = own,
            roleHeld = false,
            roleAvailableAndUnheld = false,
            resolvedDefaultPackage = "com.android.intentresolver",
            resolvedDefaultLabel = "Resolver",
            sampleAudioUri = sampleUri
        )
        assertEquals(DefaultPlayerPlan.PromptAudioChooser(sampleUri), prompt)

        assertEquals(
            DefaultPlayerPlan.OpenDefaultAppsSettings,
            DefaultPlayerHelper.resolveDefaultPlayerPlan(
                sdkInt = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
                ownPackage = own,
                roleHeld = false,
                roleAvailableAndUnheld = false,
                resolvedDefaultPackage = "android",
                resolvedDefaultLabel = null,
                sampleAudioUri = null
            )
        )
    }

    @Test
    fun `audio view intent targets audio wildcard without chooser wrapper so always option shows`() {
        val uri = Uri.parse("content://media/external/audio/media/7")
        val intent = DefaultPlayerHelper.buildAudioViewIntent(uri)
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(uri, intent.data)
        assertEquals("audio/*", intent.type)
        assertTrue((intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)
    }

    @Test
    fun `new auto enrichment and home tag tip flags default false and round trip via json`() {
        val defaults = AppSettingsSnapshot()
        assertFalse(defaults.autoFetchTagsForNewTracks)
        assertFalse(defaults.autoFetchLyricsForNewTracks)
        assertFalse(defaults.hasDismissedHomeTagTip)

        val customized = AppSettingsSnapshot(
            autoFetchTagsForNewTracks = true,
            autoFetchLyricsForNewTracks = true,
            hasDismissedHomeTagTip = true
        )
        val decoded = json.decodeFromString<AppSettingsSnapshot>(json.encodeToString(customized))
        assertTrue(decoded.autoFetchTagsForNewTracks)
        assertTrue(decoded.autoFetchLyricsForNewTracks)
        assertTrue(decoded.hasDismissedHomeTagTip)
    }

    @Test
    fun `lyric card and recap poster palettes support APP_THEME by default`() {
        assertEquals(LyricCardStyle.APP_THEME, LyricCardStyle.entries.first())
        assertEquals(RecapPosterTheme.APP_THEME, RecapPosterTheme.entries.first())
        assertTrue(RecapPosterLayout.entries.size >= 4)
        assertTrue(RecapPosterDataMode.entries.size >= 4)

        val primary = Color(0xFF4EA4F6)
        val lightBg = Color(0xFFFDFEFE)
        val lightElevated = Color(0xFFF2F5FA)
        val lightTonal = Color(0xFFE7ECF5)
        val lightOnBg = Color(0xFF101828)
        val subtle = Color(0xFF475467)

        val lyricPalette = resolveLyricCardPalette(
            style = LyricCardStyle.APP_THEME,
            themePrimary = primary,
            artworkPalette = null,
            themeBackground = lightBg,
            themeElevatedSurface = lightElevated,
            themeOnBackground = lightOnBg,
            themeIsDark = false
        )
        assertEquals(lightBg, lyricPalette.topBg)
        assertEquals(lightElevated, lyricPalette.bottomBg)
        assertTrue(ColorUtils.calculateContrast(lyricPalette.accent.toArgb(), lightBg.toArgb()) >= 4.5)
        assertEquals(lightOnBg, lyricPalette.ink)

        val posterPalette = resolveRecapPosterPalette(
            theme = RecapPosterTheme.APP_THEME,
            themePrimary = primary,
            themeBackground = lightBg,
            themeElevatedSurface = lightElevated,
            themeTonalSurface = lightTonal,
            themeOnBackground = lightOnBg,
            themeSubtleText = subtle,
            themeIsDark = false
        )
        assertEquals(lightBg, posterPalette.bgStart)
        assertEquals(lightElevated, posterPalette.bgEnd)
        assertEquals(primary, posterPalette.accent)
        assertEquals(lightOnBg, posterPalette.onBg)
        assertEquals(lightTonal, posterPalette.panelColor)
    }

    @Test
    fun `artwork bitmap memory cache stores trims and clears cleanly`() {
        ArtworkBitmapMemoryCache.clear()
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        ArtworkBitmapMemoryCache.put("track_1_small", bmp)
        assertNotNull(ArtworkBitmapMemoryCache.get("track_1_small"))
        ArtworkBitmapMemoryCache.trimToHalf()
        ArtworkBitmapMemoryCache.clear()
        assertNull(ArtworkBitmapMemoryCache.get("track_1_small"))
        bmp.recycle()
    }

    @Test
    fun `computePrimaryArtistStats credits separated artist track stats only to primary artist`() {
        val tracks = listOf(
            TrackEntity(
                id = 1L,
                contentUri = "content://audio/1",
                title = "Collab Track",
                artist = "Darius & Faramaz",
                playCount = 7,
                totalListenMs = 420_000L
            ),
            TrackEntity(
                id = 2L,
                contentUri = "content://audio/2",
                title = "Solo Track",
                artist = "Darius",
                playCount = 3,
                totalListenMs = 180_000L
            ),
            TrackEntity(
                id = 3L,
                contentUri = "content://audio/3",
                title = "Featured Track",
                artist = "Sara feat. Faramaz",
                playCount = 2,
                totalListenMs = 90_000L
            )
        )
        val artistSummaries = listOf(
            ArtistSummary(artist = "Darius", trackCount = 2, albumCount = 1, artworkUri = "art://darius", fallbackContentUri = null),
            ArtistSummary(artist = "Faramaz", trackCount = 2, albumCount = 1, artworkUri = "art://faramaz", fallbackContentUri = null),
            ArtistSummary(artist = "Sara", trackCount = 1, albumCount = 1, artworkUri = "art://sara", fallbackContentUri = null)
        )

        val stats = computePrimaryArtistStats(
            tracks = tracks,
            artistList = artistSummaries,
            splitArtistNames = true
        )

        val darius = stats.firstOrNull { it.name == "Darius" }
        val sara = stats.firstOrNull { it.name == "Sara" }
        val faramaz = stats.firstOrNull { it.name == "Faramaz" }

        assertNotNull(darius)
        assertEquals(10, darius!!.plays)
        assertEquals(600_000L, darius.listenMs)
        assertEquals(2, darius.trackCount)
        assertEquals("art://darius", darius.artworkUri)

        assertNotNull(sara)
        assertEquals(2, sara!!.plays)
        assertEquals(90_000L, sara.listenMs)
        assertEquals(1, sara.trackCount)

        assertNull("Secondary collaborator Faramaz should not receive stats", faramaz)
    }

    @Test
    fun `new gesture settings default enabled and round trip via json`() {
        val defaults = AppSettingsSnapshot()
        assertTrue(defaults.miniPlayerDoubleTapPlayPauseEnabled)
        assertTrue(defaults.miniPlayerSwipeDownQueueEnabled)
        assertTrue(defaults.playerCoverEdgeDoubleTapSeekEnabled)
        assertTrue(defaults.playerMetadataGesturesEnabled)
        assertTrue(defaults.quickSwipeQueueActionsEnabled)
        assertTrue(defaults.pinchGridColumnsEnabled)
        assertTrue(defaults.pinchCoverFocusZoomEnabled)
        assertTrue(defaults.cardQuickGesturesEnabled)
        assertTrue(defaults.miniBarAdvancedGesturesEnabled)

        val defaultGestureState = GesturePrefsState()
        assertTrue(defaultGestureState.pinchCoverFocusZoom)
        assertTrue(defaultGestureState.cardQuickGestures)
        assertTrue(defaultGestureState.miniBarAdvancedGestures)

        val customized = AppSettingsSnapshot(
            crossfadeSeconds = 1.5f,
            miniPlayerDoubleTapPlayPauseEnabled = false,
            miniPlayerSwipeDownQueueEnabled = false,
            playerCoverEdgeDoubleTapSeekEnabled = false,
            playerMetadataGesturesEnabled = false,
            quickSwipeQueueActionsEnabled = false,
            pinchGridColumnsEnabled = false,
            pinchCoverFocusZoomEnabled = false,
            cardQuickGesturesEnabled = false,
            miniBarAdvancedGesturesEnabled = false
        )

        val decoded = json.decodeFromString<AppSettingsSnapshot>(json.encodeToString(customized))
        assertEquals(1.5f, decoded.crossfadeSeconds, 0.001f)
        assertFalse(decoded.miniPlayerDoubleTapPlayPauseEnabled)
        assertFalse(decoded.miniPlayerSwipeDownQueueEnabled)
        assertFalse(decoded.playerCoverEdgeDoubleTapSeekEnabled)
        assertFalse(decoded.playerMetadataGesturesEnabled)
        assertFalse(decoded.quickSwipeQueueActionsEnabled)
        assertFalse(decoded.pinchGridColumnsEnabled)
        assertFalse(decoded.pinchCoverFocusZoomEnabled)
        assertFalse(decoded.cardQuickGesturesEnabled)
        assertFalse(decoded.miniBarAdvancedGesturesEnabled)
    }

    @Test
    fun `summarizeRuleGroup formats boolean nested groups cleanly for smart search`() {
        val group = SmartRuleGroup(
            id = "root",
            combinator = SmartCombinator.ALL,
            conditions = listOf(
                SmartCondition(id = "c1", field = SmartField.ARTIST, operator = SmartOperator.CONTAINS, value = "Darius"),
                SmartCondition(id = "c2", field = SmartField.FAVORITE, operator = SmartOperator.IS_TRUE)
            ),
            childGroups = listOf(
                SmartRuleGroup(
                    id = "g1",
                    combinator = SmartCombinator.ANY,
                    conditions = listOf(
                        SmartCondition(id = "c3", field = SmartField.YEAR, operator = SmartOperator.BETWEEN, value = "2018", secondValue = "2024")
                    )
                )
            )
        )
        val text = summarizeRuleGroup(group)
        assertTrue(text.contains("Artist contains \"Darius\""))
        assertTrue(text.contains("AND"))
        assertTrue(text.contains("Favorite is yes"))
        assertTrue(text.contains("(Year is between 2018–2024)"))
    }

    @Test
    fun `recap poster renders progress bars and funner layouts with and without cover arts`() {
        assertTrue(RecapPosterLayout.entries.contains(RecapPosterLayout.PROGRESS_BARS))
        assertTrue(RecapPosterLayout.entries.contains(RecapPosterLayout.TOP_10_TRACKS))
        assertTrue(RecapPosterLayout.entries.contains(RecapPosterLayout.TOP_10_ARTISTS))
        assertTrue(RecapPosterLayout.entries.contains(RecapPosterLayout.TOP_10_ALBUMS))
        assertTrue(RecapPosterLayout.entries.contains(RecapPosterLayout.VINYL_STAGE))
        assertTrue(RecapPosterLayout.entries.contains(RecapPosterLayout.RECEIPT_TAPE))
        assertTrue(RecapPosterLayout.entries.contains(RecapPosterLayout.EQ_FESTIVAL))

        val artists = (1..10).map { i ->
            ReviewRankedArtist("Artist $i", 26 - i * 2, (26 - i * 2) * 200_000L)
        }
        val albums = (1..10).map { i ->
            ReviewRankedAlbum("Album $i", "Artist $i", 22 - i, (22 - i) * 200_000L)
        }
        val tracks = (1..10).map { i ->
            ReviewRankedTrack(100L + i, "Track $i", "Artist $i", "Album $i", 20 - i, (20 - i) * 180_000L)
        }

        val summary = ListeningReviewSummary(
            periodKey = "2026-11",
            periodLabel = "November 2026",
            isYearly = false,
            totalListenMs = 24_600_000L,
            totalPlays = 160,
            completionCount = 148,
            skipCount = 12,
            uniqueTracksCount = 32,
            uniqueArtistsCount = 14,
            uniqueAlbumsCount = 19,
            activeDaysCount = 18,
            personalityTitle = "Night Owl Audiophile",
            personalitySubtitle = "Deep album sessions after midnight",
            topArtists = artists,
            topAlbums = albums,
            topTracks = tracks,
            topGenres = listOf(ReviewGenreStat("Electronic", 30, 6_000_000L, 48f)),
            losslessPlaysCount = 40,
            losslessSharePercent = 62.5f,
            topDecadeLabel = "2020s",
            peakHourLabel = "11 PM",
            funEquivalentLabel = "Enough music for 3 flights",
            longestStreakDays = 9
        )
        val palette = resolveRecapPosterPalette(
            theme = RecapPosterTheme.MIDNIGHT_NEON,
            themePrimary = Color(0xFF69F0AE),
            themeBackground = Color(0xFF0E1324),
            themeElevatedSurface = Color(0xFF1F1638),
            themeTonalSurface = Color(0xFF282046),
            themeOnBackground = Color(0xFFF6F8FF),
            themeSubtleText = Color(0xFFB4BED8),
            themeIsDark = true
        )
        val sampleCover = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val covers = buildMap {
            put("hero", sampleCover)
            artists.forEach { put("artist:${it.artist}", sampleCover) }
            albums.forEach { put("album:${it.album}", sampleCover) }
            tracks.forEach { put("track:${it.trackId}", sampleCover) }
        }

        RecapPosterLayout.entries.forEach { layout ->
            val withCovers = renderRecapPosterBitmap(
                summary = summary,
                palette = palette,
                layout = layout,
                dataMode = RecapPosterDataMode.FULL_RECAP,
                stripUrls = true,
                showCoverArts = true,
                coverBitmaps = covers
            )
            assertEquals(1080, withCovers.width)
            assertEquals(1350, withCovers.height)
            withCovers.recycle()

            val noCovers = renderRecapPosterBitmap(
                summary = summary,
                palette = palette,
                layout = layout,
                dataMode = RecapPosterDataMode.TOP_FIVE_LIST,
                stripUrls = true,
                showCoverArts = false,
                coverBitmaps = covers
            )
            assertEquals(1080, noCovers.width)
            assertEquals(1350, noCovers.height)
            noCovers.recycle()
        }
        sampleCover.recycle()
    }

    @Test
    fun `resolveCadenceTonalPalette calibrates cover art theme lightness for widgets and overlay`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val artPalette = ArtworkPaletteColors(
            dominant = Color(0xFF0E1117),
            vibrant = Color(0xFFFEF08A),
            muted = Color(0xFF1E3A8A),
            onAccent = Color.White
        )
        val darkCfg = ThemeConfig(
            baseMode = ThemeBaseMode.DARK,
            useArtworkColors = true,
            artworkThemeAppWide = true
        )
        val lightCfg = ThemeConfig(
            baseMode = ThemeBaseMode.LIGHT,
            useArtworkColors = true,
            artworkThemeAppWide = true
        )

        val hsl = FloatArray(3)
        val darkTonal = resolveCadenceTonalPalette(context, darkCfg, artPalette, systemDarkOverride = true)
        ColorUtils.colorToHSL(darkTonal.primary.toArgb(), hsl)
        assertEquals(COVER_THEME_DARK_MODE_L, hsl[2], 0.03f)

        val lightTonal = resolveCadenceTonalPalette(context, lightCfg, artPalette, systemDarkOverride = false)
        ColorUtils.colorToHSL(lightTonal.primary.toArgb(), hsl)
        assertEquals(COVER_THEME_LIGHT_MODE_L, hsl[2], 0.03f)
    }
}
