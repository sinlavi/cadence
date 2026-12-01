package com.example

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.ThemeBaseMode
import com.example.core.model.ThemeConfig
import com.example.core.model.ThemeTonalStyle
import com.example.data.db.CustomThemeEntity
import com.example.ui.components.ArtworkRevisionRegistry
import com.example.ui.screens.suggestThemeName
import com.example.ui.theme.buildMaterialYouPalette
import com.example.ui.theme.computeIsLiteSpeedDevice
import com.example.ui.theme.isVocalRemoverSupportedDevice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class LiteSpeedDeviceTest {

    @Test
    @Config(sdk = [24])
    fun `computeIsLiteSpeedDevice enables litespeed automatically on Android 7`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(computeIsLiteSpeedDevice(context))
    }

    @Test
    @Config(sdk = [26])
    fun `computeIsLiteSpeedDevice enables litespeed automatically on Android 8`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(computeIsLiteSpeedDevice(context))
    }

    @Test
    @Config(sdk = [28])
    fun `computeIsLiteSpeedDevice enables litespeed automatically on Android 9`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(computeIsLiteSpeedDevice(context))
    }

    @Test
    @Config(sdk = [34])
    fun `computeIsLiteSpeedDevice uses standard mode by default on normal Android 14`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertFalse(computeIsLiteSpeedDevice(context))
    }

    @Test
    @Config(sdk = [26])
    fun `isVocalRemoverSupportedDevice disables vocal remover on Android 8 weak devices`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertFalse(isVocalRemoverSupportedDevice(context))
    }

    @Test
    @Config(sdk = [34])
    fun `isVocalRemoverSupportedDevice enables vocal remover on normal Android 14 devices`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(isVocalRemoverSupportedDevice(context))
    }

    @Test
    @Config(sdk = [34])
    fun `suggestThemeName produces smart unique non-untitled names`() {
        val cfg = ThemeConfig(
            baseMode = ThemeBaseMode.DARK,
            primaryHex = 0xFF4EA4F6,
            tonalStyle = ThemeTonalStyle.VIBRANT
        )
        val first = suggestThemeName(cfg, emptyList())
        assertFalse(first.contains("Untitled", ignoreCase = true))
        assertTrue(first.isNotBlank())

        val second = suggestThemeName(cfg, listOf(CustomThemeEntity(name = first, configJson = "{}")))
        assertNotEquals(first, second)
        assertTrue(second.startsWith(first))
    }

    @Test
    @Config(sdk = [34])
    fun `material you tonal styles generate distinct palettes`() {
        val seedP = Color(0xFF4EA4F6)
        val seedS = Color(0xFF38B2AC)
        val spot = buildMaterialYouPalette(seedP, seedS, ThemeTonalStyle.TONAL_SPOT, effectiveDark = true, isAmoled = false)
        val expr = buildMaterialYouPalette(seedP, seedS, ThemeTonalStyle.EXPRESSIVE, effectiveDark = true, isAmoled = false)
        val mono = buildMaterialYouPalette(seedP, seedS, ThemeTonalStyle.MONOCHROME, effectiveDark = true, isAmoled = false)

        assertNotEquals(spot.tertiary, expr.tertiary)
        assertNotEquals(spot.primary, mono.primary)
        assertNotEquals(spot.primaryContainer, expr.primaryContainer)
    }

    @Test
    @Config(sdk = [26])
    fun `ArtworkRevisionRegistry revisionFor isolates per-URI artwork invalidation`() {
        val uriA = "content://media/external/audio/media/90001"
        val uriB = "content://media/external/audio/media/90002"
        val beforeA = ArtworkRevisionRegistry.revisionFor(uriA, null)
        val beforeB = ArtworkRevisionRegistry.revisionFor(uriB, null)

        ArtworkRevisionRegistry.bump(uriA, null)

        val afterA = ArtworkRevisionRegistry.revisionFor(uriA, null)
        val afterB = ArtworkRevisionRegistry.revisionFor(uriB, null)
        assertTrue(afterA > beforeA)
        assertEquals(beforeB, afterB)
    }
}
