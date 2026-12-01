package com.example

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.ThemeTonalStyle
import com.example.ui.theme.COVER_THEME_DARK_MODE_L
import com.example.ui.theme.COVER_THEME_LIGHT_MODE_L
import com.example.ui.theme.COVER_THEME_SECONDARY_DARK_L
import com.example.ui.theme.COVER_THEME_SECONDARY_LIGHT_L
import com.example.ui.theme.buildMaterialYouPalette
import com.example.ui.theme.calibrateCoverThemeColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Cadence", appName)
  }

  @Test
  fun `application container initializes without blocking`() {
    val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
    org.junit.Assert.assertNotNull(app.container)
  }

  @Test
  fun `cover art theme calibrates static optimal HSL lightness for light and dark modes`() {
    val veryBrightYellow = Color(0xFFFEF08A)
    val veryDarkBlue = Color(0xFF0A1128)
    val hsl = FloatArray(3)

    // Light mode uses static darker L for crisp visibility on light surfaces
    val lightFromBright = calibrateCoverThemeColor(veryBrightYellow, effectiveDark = false)
    ColorUtils.colorToHSL(lightFromBright.toArgb(), hsl)
    assertEquals(COVER_THEME_LIGHT_MODE_L, hsl[2], 0.025f)

    val lightFromDark = calibrateCoverThemeColor(veryDarkBlue, effectiveDark = false)
    ColorUtils.colorToHSL(lightFromDark.toArgb(), hsl)
    assertEquals(COVER_THEME_LIGHT_MODE_L, hsl[2], 0.025f)

    // Dark mode uses static brighter L for crisp visibility on dark surfaces
    val darkFromDark = calibrateCoverThemeColor(veryDarkBlue, effectiveDark = true)
    ColorUtils.colorToHSL(darkFromDark.toArgb(), hsl)
    assertEquals(COVER_THEME_DARK_MODE_L, hsl[2], 0.025f)

    val darkPalette = buildMaterialYouPalette(
      seedPrimary = veryDarkBlue,
      seedSecondary = veryBrightYellow,
      tonalStyle = ThemeTonalStyle.TONAL_SPOT,
      effectiveDark = true,
      isAmoled = false,
      isCoverArtTheme = true
    )
    ColorUtils.colorToHSL(darkPalette.primary.toArgb(), hsl)
    assertEquals(COVER_THEME_DARK_MODE_L, hsl[2], 0.03f)
    ColorUtils.colorToHSL(darkPalette.secondary.toArgb(), hsl)
    assertEquals(COVER_THEME_SECONDARY_DARK_L, hsl[2], 0.03f)
    assertTrue(
      ColorUtils.calculateContrast(darkPalette.primary.toArgb(), darkPalette.surface.toArgb()) >= 4.5
    )

    val lightPalette = buildMaterialYouPalette(
      seedPrimary = veryBrightYellow,
      seedSecondary = veryDarkBlue,
      tonalStyle = ThemeTonalStyle.TONAL_SPOT,
      effectiveDark = false,
      isAmoled = false,
      isCoverArtTheme = true
    )
    ColorUtils.colorToHSL(lightPalette.primary.toArgb(), hsl)
    assertEquals(COVER_THEME_LIGHT_MODE_L, hsl[2], 0.03f)
    ColorUtils.colorToHSL(lightPalette.secondary.toArgb(), hsl)
    assertEquals(COVER_THEME_SECONDARY_LIGHT_L, hsl[2], 0.03f)
    assertTrue(
      ColorUtils.calculateContrast(lightPalette.primary.toArgb(), lightPalette.surface.toArgb()) >= 3.2
    )

    val lightBluePalette = buildMaterialYouPalette(
      seedPrimary = veryDarkBlue,
      seedSecondary = veryBrightYellow,
      tonalStyle = ThemeTonalStyle.TONAL_SPOT,
      effectiveDark = false,
      isAmoled = false,
      isCoverArtTheme = true
    )
    assertTrue(
      ColorUtils.calculateContrast(lightBluePalette.primary.toArgb(), lightBluePalette.surface.toArgb()) >= 4.5
    )
  }

  @Test
  fun `launcher shortcuts xml targets active application package`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("app.cadence.idkvarg.foesfy", context.packageName)
    val parser = context.resources.getXml(R.xml.shortcuts)
    var event = parser.eventType
    var intentCount = 0
    while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
      if (event == org.xmlpull.v1.XmlPullParser.START_TAG && parser.name == "intent") {
        val targetPkg = parser.getAttributeValue("http://schemas.android.com/apk/res/android", "targetPackage")
        assertEquals("app.cadence.idkvarg.foesfy", targetPkg)
        assertEquals(context.packageName, targetPkg)
        intentCount++
      }
      event = parser.next()
    }
    assertTrue("Expected launcher shortcut intents in shortcuts.xml", intentCount >= 4)
  }

  @Test
  fun `background reliability helper uses Play-compliant intents and omits restricted permission`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val status = com.example.core.util.BackgroundReliabilityHelper.inspect(context)
    assertTrue(status.oemGuidance.isNotBlank())

    val batteryIntent = com.example.core.util.BackgroundReliabilityHelper.buildBatteryOptimizationSettingsIntent()
    assertEquals(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS, batteryIntent.action)

    val appInfoIntent = com.example.core.util.BackgroundReliabilityHelper.buildAppDetailsSettingsIntent(context.packageName)
    assertEquals(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, appInfoIntent.action)
    assertEquals(context.packageName, appInfoIntent.data?.schemeSpecificPart)

    val pkgInfo = context.packageManager.getPackageInfo(
      context.packageName,
      android.content.pm.PackageManager.GET_PERMISSIONS
    )
    val requested = pkgInfo.requestedPermissions?.toSet().orEmpty()
    org.junit.Assert.assertFalse(requested.contains("android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS"))
  }

  @Test
  fun `adaptive performance monitor power save and motion tier respond dynamically`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    com.example.ui.theme.AdaptivePerformanceMonitor.resetForTest()

    assertEquals(
      com.example.ui.theme.MotionTier.FULL,
      com.example.ui.theme.AdaptivePerformanceMonitor.resolveMotionTier(isLiteSpeed = false, reducedMotion = false)
    )

    com.example.ui.theme.AdaptivePerformanceMonitor.setPowerSaveMode(true)
    assertTrue(
      com.example.ui.theme.AdaptivePerformanceMonitor.isEffectiveLiteSpeed(
        context,
        com.example.core.model.PerformanceMode.AUTO
      )
    )
    assertEquals(
      com.example.ui.theme.MotionTier.LITE,
      com.example.ui.theme.AdaptivePerformanceMonitor.resolveMotionTier(isLiteSpeed = false, reducedMotion = false)
    )

    assertEquals(
      com.example.ui.theme.MotionTier.REDUCED,
      com.example.ui.theme.AdaptivePerformanceMonitor.resolveMotionTier(isLiteSpeed = false, reducedMotion = true)
    )
    com.example.ui.theme.AdaptivePerformanceMonitor.resetForTest()
  }

  @Test
  fun `settings route carries optional initial category`() {
    val defaultRoute = com.example.ui.navigation.CadenceRoute.Settings()
    val libraryRoute = com.example.ui.navigation.CadenceRoute.Settings(initialCategory = "LIBRARY")
    assertEquals("", defaultRoute.initialCategory)
    assertEquals("LIBRARY", libraryRoute.initialCategory)
  }
}
