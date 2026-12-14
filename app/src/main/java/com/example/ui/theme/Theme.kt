package com.example.ui.theme

import android.app.ActivityManager
import android.content.ComponentCallbacks2
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.ButtonElevation
import androidx.compose.material.Colors
import androidx.compose.material.FloatingActionButtonDefaults
import androidx.compose.material.FloatingActionButtonElevation
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Shapes
import androidx.compose.material.darkColors
import androidx.compose.material.lightColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.palette.graphics.Palette
import com.example.core.model.ArtworkThemeIntensity
import com.example.core.model.PerformanceMode
import com.example.core.model.RatingSystemMode
import com.example.core.model.ThemeBaseMode
import com.example.core.model.ThemeConfig
import com.example.core.model.ThemeTonalStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object CadenceSpacing {
    val xxs: Dp = 2.dp
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val mdLg: Dp = 20.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
}

object CadenceRadius {
    val xs: Dp = 6.dp
    val sm: Dp = 10.dp
    val md: Dp = 14.dp
    val lg: Dp = 18.dp
    val xl: Dp = 24.dp
    val pill: Dp = 999.dp
}

data class ArtworkPaletteColors(
    val dominant: Color,
    val vibrant: Color,
    val muted: Color,
    val onAccent: Color
)

data class CadenceExtendedTheme(
    val config: ThemeConfig = ThemeConfig(),
    val isDark: Boolean = true,
    val isAmoled: Boolean = false,
    val isLiteSpeed: Boolean = false,
    val dividerColor: Color = Color(0x18FFFFFF),
    val subtleBorder: Color = Color(0x28FFFFFF),
    val elevatedSurface: Color = Color(0xFF171C28),
    val tonalSurface: Color = Color(0xFF1E2434),
    val surfaceHigh: Color = Color(0xFF252D40),
    val surfaceHighest: Color = Color(0xFF2D364D),
    val subtleText: Color = Color(0xFF9EA7BA),
    val primaryContainer: Color = Color(0xFF243356),
    val onPrimaryContainer: Color = Color(0xFFEEF2FF),
    val secondaryContainer: Color = Color(0xFF183635),
    val onSecondaryContainer: Color = Color(0xFFE6FFFA),
    val tertiary: Color = Color(0xFFEAB308),
    val tertiaryContainer: Color = Color(0xFF3A2C16),
    val onTertiaryContainer: Color = Color(0xFFFEF3C7),
    val errorContainer: Color = Color(0xFF451618),
    val onErrorContainer: Color = Color(0xFFFEE2E2),
    val artworkPalette: ArtworkPaletteColors? = null
)

val LocalCadenceTheme = staticCompositionLocalOf { CadenceExtendedTheme() }
val LocalIsCompactWidth = staticCompositionLocalOf { false }
val LocalRatingSystemMode = staticCompositionLocalOf { RatingSystemMode.HEARTS }

@Composable
fun cadenceSurfaceElevation(standard: Dp): Dp =
    if (LocalCadenceTheme.current.isLiteSpeed) 0.dp else standard

@Composable
fun cadenceButtonElevation(
    defaultElevation: Dp = 0.dp,
    pressedElevation: Dp = 2.dp
): ButtonElevation = if (LocalCadenceTheme.current.isLiteSpeed) {
    ButtonDefaults.elevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        disabledElevation = 0.dp,
        hoveredElevation = 0.dp,
        focusedElevation = 0.dp
    )
} else {
    ButtonDefaults.elevation(
        defaultElevation = defaultElevation,
        pressedElevation = pressedElevation
    )
}

@Composable
fun cadenceFabElevation(
    defaultElevation: Dp = 4.dp,
    pressedElevation: Dp = 6.dp
): FloatingActionButtonElevation = if (LocalCadenceTheme.current.isLiteSpeed) {
    FloatingActionButtonDefaults.elevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        hoveredElevation = 0.dp,
        focusedElevation = 0.dp
    )
} else {
    FloatingActionButtonDefaults.elevation(
        defaultElevation = defaultElevation,
        pressedElevation = pressedElevation
    )
}

fun contrastOnColor(bg: Color): Color {
    val bgLum = bg.luminance()
    val darkInk = Color(0xFF0E1118)
    val darkLum = darkInk.luminance()
    val whiteContrast = (1.0f + 0.05f) / (bgLum + 0.05f)
    val darkContrast = (maxOf(bgLum, darkLum) + 0.05f) / (minOf(bgLum, darkLum) + 0.05f)
    return if (darkContrast > whiteContrast) darkInk else Color(0xFFFFFFFF)
}

fun extractArtworkPalette(bitmap: Bitmap): ArtworkPaletteColors {
    val sampleBitmap = if (bitmap.width > 96 || bitmap.height > 96) {
        Bitmap.createScaledBitmap(bitmap, 64, 64, true)
    } else {
        bitmap
    }
    val palette = Palette.from(sampleBitmap).maximumColorCount(16).generate()
    if (sampleBitmap !== bitmap && !sampleBitmap.isRecycled) {
        sampleBitmap.recycle()
    }
    val dominantSwatch = palette.dominantSwatch
    val vibrantSwatch = listOfNotNull(
        palette.vibrantSwatch,
        palette.lightVibrantSwatch,
        palette.darkVibrantSwatch
    ).maxByOrNull { sw ->
        sw.hsl[1] * 1.4f + (sw.population.coerceAtLeast(1).toFloat() / 800f)
    } ?: palette.swatches.maxByOrNull { sw ->
        sw.hsl[1] * 2f + (if (sw.hsl[2] in 0.2f..0.8f) 0.5f else 0f)
    }

    val dominantInt = dominantSwatch?.rgb ?: palette.getDominantColor(0xFF161A24.toInt())
    val vibrantInt = vibrantSwatch?.rgb ?: dominantInt
    val mutedInt = palette.mutedSwatch?.rgb
        ?: palette.darkMutedSwatch?.rgb
        ?: palette.lightMutedSwatch?.rgb
        ?: dominantInt

    val vibrant = Color(vibrantInt)
    return ArtworkPaletteColors(
        dominant = Color(dominantInt),
        vibrant = vibrant,
        muted = Color(mutedInt),
        onAccent = contrastOnColor(vibrant)
    )
}

const val COVER_THEME_LIGHT_MODE_L = 0.30f
const val COVER_THEME_DARK_MODE_L = 0.72f
const val COVER_THEME_SECONDARY_LIGHT_L = 0.34f
const val COVER_THEME_SECONDARY_DARK_L = 0.68f

fun calibrateCoverThemeColor(
    color: Color,
    effectiveDark: Boolean,
    satMultiplier: Float = 1f,
    targetLightness: Float = if (effectiveDark) COVER_THEME_DARK_MODE_L else COVER_THEME_LIGHT_MODE_L
): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(color.toArgb(), hsl)
    hsl[1] = (hsl[1] * satMultiplier).coerceIn(0.22f, 0.92f)
    hsl[2] = targetLightness.coerceIn(0.05f, 0.95f)
    return Color(ColorUtils.HSLToColor(hsl))
}

fun calibrateAccentColor(
    color: Color,
    againstBg: Color,
    effectiveDark: Boolean,
    minContrast: Double = 4.5,
    satMultiplier: Float = 1f
): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(color.toArgb(), hsl)
    hsl[1] = (hsl[1] * satMultiplier).coerceIn(0.18f, 0.96f)
    hsl[2] = if (effectiveDark) {
        hsl[2].coerceIn(0.62f, 0.80f)
    } else {
        hsl[2].coerceIn(0.28f, 0.45f)
    }

    val bgArgb = againstBg.toArgb()
    var step = 0
    while (step < 14) {
        val candidate = ColorUtils.HSLToColor(hsl)
        if (ColorUtils.calculateContrast(candidate, bgArgb) >= minContrast) {
            return Color(candidate)
        }
        hsl[2] = if (effectiveDark) {
            (hsl[2] + 0.03f).coerceAtMost(0.92f)
        } else {
            (hsl[2] - 0.03f).coerceAtLeast(0.14f)
        }
        step++
    }
    return Color(ColorUtils.HSLToColor(hsl))
}

@Volatile
private var cachedIsLiteSpeedDevice: Boolean? = null

fun computeIsLiteSpeedDevice(context: Context): Boolean {
    cachedIsLiteSpeedDevice?.let { return it }
    val computed = if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
        true
    } else {
        val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        if (am?.isLowRamDevice == true) {
            true
        } else if (am != null) {
            val memInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memInfo)
            memInfo.totalMem in 1L..(3_500L * 1024L * 1024L)
        } else {
            false
        }
    }
    cachedIsLiteSpeedDevice = computed
    return computed
}

fun isVocalRemoverSupportedDevice(context: Context): Boolean =
    AdaptivePerformanceMonitor.isVocalRemoverUnlocked() ||
        !AdaptivePerformanceMonitor.isSimulatedOrHardwareLiteDevice(context)

object AdaptivePerformanceMonitor {
    private val _isRuntimeThrottled = MutableStateFlow(false)
    val isRuntimeThrottled: StateFlow<Boolean> = _isRuntimeThrottled.asStateFlow()

    private val _isPowerSaveMode = MutableStateFlow(false)
    val isPowerSaveMode: StateFlow<Boolean> = _isPowerSaveMode.asStateFlow()

    private val _developerUnlockAllLowModeFeatures = MutableStateFlow(false)
    val developerUnlockAllLowModeFeatures: StateFlow<Boolean> = _developerUnlockAllLowModeFeatures.asStateFlow()

    private val _developerForceEnableVocalRemover = MutableStateFlow(false)
    val developerForceEnableVocalRemover: StateFlow<Boolean> = _developerForceEnableVocalRemover.asStateFlow()

    private val _developerForceFullGraphics = MutableStateFlow(false)
    val developerForceFullGraphics: StateFlow<Boolean> = _developerForceFullGraphics.asStateFlow()

    private val _developerForceHighResArtwork = MutableStateFlow(false)
    val developerForceHighResArtwork: StateFlow<Boolean> = _developerForceHighResArtwork.asStateFlow()

    private val _developerRemoveLowModeLimits = MutableStateFlow(false)
    val developerRemoveLowModeLimits: StateFlow<Boolean> = _developerRemoveLowModeLimits.asStateFlow()

    private val _developerSimulateLowEndDevice = MutableStateFlow(false)
    val developerSimulateLowEndDevice: StateFlow<Boolean> = _developerSimulateLowEndDevice.asStateFlow()

    private val _developerOverridesVersion = MutableStateFlow(0)
    val developerOverridesVersion: StateFlow<Int> = _developerOverridesVersion.asStateFlow()

    @Volatile
    private var slowFrameStreak = 0

    @Volatile
    private var fastFrameStreak = 0

    fun syncDeveloperOverrides(
        unlockAll: Boolean = _developerUnlockAllLowModeFeatures.value,
        forceVocalRemover: Boolean = _developerForceEnableVocalRemover.value,
        forceFullGraphics: Boolean = _developerForceFullGraphics.value,
        forceHighResArtwork: Boolean = _developerForceHighResArtwork.value,
        removeLowModeLimits: Boolean = _developerRemoveLowModeLimits.value,
        simulateLowEnd: Boolean = _developerSimulateLowEndDevice.value
    ) {
        var changed = false
        if (_developerUnlockAllLowModeFeatures.value != unlockAll) {
            _developerUnlockAllLowModeFeatures.value = unlockAll
            changed = true
        }
        if (_developerForceEnableVocalRemover.value != forceVocalRemover) {
            _developerForceEnableVocalRemover.value = forceVocalRemover
            changed = true
        }
        if (_developerForceFullGraphics.value != forceFullGraphics) {
            _developerForceFullGraphics.value = forceFullGraphics
            changed = true
        }
        if (_developerForceHighResArtwork.value != forceHighResArtwork) {
            _developerForceHighResArtwork.value = forceHighResArtwork
            changed = true
        }
        if (_developerRemoveLowModeLimits.value != removeLowModeLimits) {
            _developerRemoveLowModeLimits.value = removeLowModeLimits
            changed = true
        }
        if (_developerSimulateLowEndDevice.value != simulateLowEnd) {
            _developerSimulateLowEndDevice.value = simulateLowEnd
            changed = true
        }
        if (changed) {
            _developerOverridesVersion.value += 1
        }
    }

    fun isSimulatedOrHardwareLiteDevice(context: Context): Boolean =
        computeIsLiteSpeedDevice(context) || _developerSimulateLowEndDevice.value

    fun isVocalRemoverUnlocked(): Boolean =
        _developerUnlockAllLowModeFeatures.value || _developerForceEnableVocalRemover.value

    fun isFullGraphicsForced(): Boolean =
        _developerUnlockAllLowModeFeatures.value || _developerForceFullGraphics.value

    fun isHighResArtworkForced(): Boolean =
        _developerUnlockAllLowModeFeatures.value || _developerForceHighResArtwork.value

    fun isLowModeLimitsRemoved(): Boolean =
        _developerUnlockAllLowModeFeatures.value || _developerRemoveLowModeLimits.value

    fun shouldUseLowMemoryArtwork(context: Context): Boolean =
        if (isHighResArtworkForced()) {
            false
        } else {
            isSimulatedOrHardwareLiteDevice(context) || _isRuntimeThrottled.value
        }

    fun shouldCapLowModePerformance(context: Context): Boolean =
        if (isLowModeLimitsRemoved()) {
            false
        } else {
            isSimulatedOrHardwareLiteDevice(context) || _isRuntimeThrottled.value || _isPowerSaveMode.value
        }

    fun setPowerSaveMode(active: Boolean) {
        if (_isPowerSaveMode.value != active) {
            _isPowerSaveMode.value = active
        }
    }

    fun resetRuntimeThrottle() {
        slowFrameStreak = 0
        fastFrameStreak = 0
        _isRuntimeThrottled.value = false
    }

    fun reportFrameDurationNs(durationNs: Long) {
        if (durationNs <= 0L) return
        if (durationNs > 32_000_000L) {
            fastFrameStreak = 0
            val count = slowFrameStreak + 1
            slowFrameStreak = count
            if (count >= 8 && !_isRuntimeThrottled.value) {
                _isRuntimeThrottled.value = true
            }
        } else {
            slowFrameStreak = 0
            if (_isRuntimeThrottled.value && durationNs < 18_000_000L) {
                val fast = fastFrameStreak + 1
                fastFrameStreak = fast
                if (fast >= 180) {
                    _isRuntimeThrottled.value = false
                    fastFrameStreak = 0
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    fun onTrimMemory(level: Int) {
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            _isRuntimeThrottled.value = true
        }
    }

    fun isEffectiveLiteSpeed(context: Context, mode: PerformanceMode): Boolean = when {
        isFullGraphicsForced() -> false
        mode == PerformanceMode.LITESPEED -> true
        mode == PerformanceMode.STANDARD -> false
        else -> isSimulatedOrHardwareLiteDevice(context) || _isRuntimeThrottled.value || _isPowerSaveMode.value
    }

    fun resolveMotionTier(
        isLiteSpeed: Boolean,
        reducedMotion: Boolean,
        powerSaveMode: Boolean = _isPowerSaveMode.value
    ): MotionTier = when {
        reducedMotion -> MotionTier.REDUCED
        isFullGraphicsForced() -> MotionTier.FULL
        isLiteSpeed || powerSaveMode -> MotionTier.LITE
        else -> MotionTier.FULL
    }

    fun resetForTest() {
        cachedIsLiteSpeedDevice = null
        slowFrameStreak = 0
        fastFrameStreak = 0
        _isRuntimeThrottled.value = false
        _isPowerSaveMode.value = false
        _developerUnlockAllLowModeFeatures.value = false
        _developerForceEnableVocalRemover.value = false
        _developerForceFullGraphics.value = false
        _developerForceHighResArtwork.value = false
        _developerRemoveLowModeLimits.value = false
        _developerSimulateLowEndDevice.value = false
        _developerOverridesVersion.value = 0
    }
}

private fun shiftColorHsl(
    color: Color,
    hueShiftDeg: Float = 0f,
    satMultiplier: Float = 1f,
    targetLightness: Float? = null
): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(color.toArgb(), hsl)
    hsl[0] = ((hsl[0] + hueShiftDeg) % 360f + 360f) % 360f
    hsl[1] = (hsl[1] * satMultiplier).coerceIn(0f, 1f)
    if (targetLightness != null) {
        hsl[2] = targetLightness.coerceIn(0.02f, 0.98f)
    }
    return Color(ColorUtils.HSLToColor(hsl))
}

data class MaterialYouTonalPalette(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val background: Color,
    val surface: Color,
    val elevatedSurface: Color,
    val tonalSurface: Color,
    val surfaceHigh: Color,
    val surfaceHighest: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val dividerColor: Color,
    val subtleText: Color
)

fun buildMaterialYouPalette(
    seedPrimary: Color,
    seedSecondary: Color,
    tonalStyle: ThemeTonalStyle,
    effectiveDark: Boolean,
    isAmoled: Boolean,
    customBackgroundHex: Long? = null,
    customSurfaceHex: Long? = null,
    artworkIntensity: ArtworkThemeIntensity = ArtworkThemeIntensity.BALANCED,
    calibrateContrast: Boolean = false,
    isCoverArtTheme: Boolean = false
): MaterialYouTonalPalette {
    val intensitySatMult = when (artworkIntensity) {
        ArtworkThemeIntensity.SUBTLE -> 0.78f
        ArtworkThemeIntensity.BALANCED -> 1.0f
        ArtworkThemeIntensity.VIVID -> 1.24f
    }
    val intensityTintMult = when (artworkIntensity) {
        ArtworkThemeIntensity.SUBTLE -> 0.55f
        ArtworkThemeIntensity.BALANCED -> 1.0f
        ArtworkThemeIntensity.VIVID -> 1.38f
    }

    val rawStyledPrimary = when (tonalStyle) {
        ThemeTonalStyle.MONOCHROME -> shiftColorHsl(seedPrimary, satMultiplier = 0.04f, targetLightness = if (effectiveDark) 0.84f else 0.24f)
        ThemeTonalStyle.VIBRANT -> shiftColorHsl(seedPrimary, satMultiplier = 1.25f * intensitySatMult)
        ThemeTonalStyle.EXPRESSIVE -> shiftColorHsl(seedPrimary, hueShiftDeg = 6f, satMultiplier = 1.12f * intensitySatMult)
        else -> shiftColorHsl(seedPrimary, satMultiplier = intensitySatMult)
    }
    val rawStyledSecondary = when (tonalStyle) {
        ThemeTonalStyle.MONOCHROME -> shiftColorHsl(rawStyledPrimary, satMultiplier = 0.05f, targetLightness = if (effectiveDark) 0.68f else 0.36f)
        ThemeTonalStyle.EXPRESSIVE -> shiftColorHsl(seedSecondary, hueShiftDeg = 28f, satMultiplier = 1.08f * intensitySatMult)
        ThemeTonalStyle.VIBRANT -> shiftColorHsl(seedSecondary, satMultiplier = 1.22f * intensitySatMult)
        else -> shiftColorHsl(seedSecondary, satMultiplier = intensitySatMult)
    }

    val surfaceTintStrength = when (tonalStyle) {
        ThemeTonalStyle.TONAL_SPOT -> 0.08f * intensityTintMult
        ThemeTonalStyle.EXPRESSIVE -> 0.13f * intensityTintMult
        ThemeTonalStyle.VIBRANT -> 0.10f * intensityTintMult
        ThemeTonalStyle.MONOCHROME -> 0.02f
        ThemeTonalStyle.CLASSIC_SLATE -> 0.0f
    }.coerceIn(0f, 0.20f)

    val neutralBaseBg = when {
        isAmoled -> Color(0xFF000000)
        effectiveDark -> Color(0xFF111318)
        else -> Color(0xFFF9FAFC)
    }
    val neutralBaseSurface = when {
        isAmoled -> Color(0xFF0A0A0C)
        effectiveDark -> Color(0xFF1A1D24)
        else -> Color(0xFFFFFFFF)
    }
    val neutralTonal = when {
        isAmoled -> Color(0xFF141418)
        effectiveDark -> Color(0xFF222630)
        else -> Color(0xFFF1F3F7)
    }
    val neutralHigh = when {
        isAmoled -> Color(0xFF1C1C21)
        effectiveDark -> Color(0xFF2B303C)
        else -> Color(0xFFE7EAF0)
    }
    val neutralHighest = when {
        isAmoled -> Color(0xFF242429)
        effectiveDark -> Color(0xFF333947)
        else -> Color(0xFFDDE1EA)
    }

    val previewSurface = when {
        customSurfaceHex != null -> Color(customSurfaceHex)
        isAmoled && surfaceTintStrength > 0f -> lerp(neutralBaseSurface, rawStyledPrimary, surfaceTintStrength * 0.25f)
        surfaceTintStrength > 0f -> lerp(neutralBaseSurface, rawStyledPrimary, surfaceTintStrength * 0.42f)
        else -> neutralBaseSurface
    }

    val primary = when {
        isCoverArtTheme && tonalStyle != ThemeTonalStyle.MONOCHROME -> calibrateCoverThemeColor(
            color = rawStyledPrimary,
            effectiveDark = effectiveDark,
            targetLightness = if (effectiveDark) COVER_THEME_DARK_MODE_L else COVER_THEME_LIGHT_MODE_L
        )
        calibrateContrast && tonalStyle != ThemeTonalStyle.MONOCHROME -> calibrateAccentColor(
            rawStyledPrimary, previewSurface, effectiveDark, minContrast = 4.5, satMultiplier = 1f
        )
        else -> rawStyledPrimary
    }

    val secondary = when {
        isCoverArtTheme && tonalStyle != ThemeTonalStyle.MONOCHROME -> calibrateCoverThemeColor(
            color = rawStyledSecondary,
            effectiveDark = effectiveDark,
            targetLightness = if (effectiveDark) COVER_THEME_SECONDARY_DARK_L else COVER_THEME_SECONDARY_LIGHT_L
        )
        calibrateContrast && tonalStyle != ThemeTonalStyle.MONOCHROME -> calibrateAccentColor(
            rawStyledSecondary, previewSurface, effectiveDark, minContrast = 4.0, satMultiplier = 1f
        )
        else -> rawStyledSecondary
    }

    val tertiary = when (tonalStyle) {
        ThemeTonalStyle.MONOCHROME -> shiftColorHsl(primary, satMultiplier = 0.06f, targetLightness = if (effectiveDark) 0.56f else 0.48f)
        ThemeTonalStyle.EXPRESSIVE -> shiftColorHsl(primary, hueShiftDeg = 135f, satMultiplier = 0.92f, targetLightness = if (effectiveDark) 0.72f else 0.40f)
        ThemeTonalStyle.VIBRANT -> shiftColorHsl(primary, hueShiftDeg = 60f, satMultiplier = 1.15f, targetLightness = if (effectiveDark) 0.70f else 0.40f)
        ThemeTonalStyle.TONAL_SPOT -> shiftColorHsl(primary, hueShiftDeg = 54f, satMultiplier = 0.78f, targetLightness = if (effectiveDark) 0.72f else 0.42f)
        ThemeTonalStyle.CLASSIC_SLATE -> shiftColorHsl(secondary, hueShiftDeg = 42f, satMultiplier = 0.85f)
    }

    val background = when {
        customBackgroundHex != null -> Color(customBackgroundHex)
        isAmoled -> Color(0xFF000000)
        surfaceTintStrength > 0f -> lerp(neutralBaseBg, primary, surfaceTintStrength * 0.36f)
        else -> neutralBaseBg
    }
    val surface = when {
        customSurfaceHex != null -> Color(customSurfaceHex)
        isAmoled && surfaceTintStrength > 0f -> lerp(neutralBaseSurface, primary, surfaceTintStrength * 0.28f)
        surfaceTintStrength > 0f -> lerp(neutralBaseSurface, primary, surfaceTintStrength * 0.45f)
        else -> neutralBaseSurface
    }
    val elevatedSurface = if (surfaceTintStrength > 0f && !isAmoled) {
        lerp(surface, primary, 0.02f)
    } else {
        surface
    }
    val tonalSurface = lerp(neutralTonal, primary, surfaceTintStrength * 0.7f)
    val surfaceHigh = lerp(neutralHigh, primary, surfaceTintStrength * 0.85f)
    val surfaceHighest = lerp(neutralHighest, primary, surfaceTintStrength * 1.0f)

    val containerAlpha = when (tonalStyle) {
        ThemeTonalStyle.VIBRANT -> if (effectiveDark) 0.32f else 0.20f
        ThemeTonalStyle.EXPRESSIVE -> if (effectiveDark) 0.28f else 0.18f
        ThemeTonalStyle.MONOCHROME -> if (effectiveDark) 0.16f else 0.12f
        else -> if (effectiveDark) 0.24f else 0.15f
    }

    val primaryContainer = lerp(tonalSurface, primary, containerAlpha)
    val onPrimaryContainer = contrastOnColor(primaryContainer)
    val secondaryContainer = lerp(tonalSurface, secondary, containerAlpha)
    val onSecondaryContainer = contrastOnColor(secondaryContainer)
    val tertiaryContainer = lerp(tonalSurface, tertiary, containerAlpha)
    val onTertiaryContainer = contrastOnColor(tertiaryContainer)

    val dividerBase = when {
        isAmoled -> Color(0xFF1A1A1E)
        effectiveDark -> Color(0xFF262A34)
        else -> Color(0xFFE5E8EF)
    }
    val dividerColor = if (surfaceTintStrength > 0f) lerp(dividerBase, primary, surfaceTintStrength * 0.25f) else dividerBase
    val onSurfaceDark = surface.luminance() < 0.42f
    val neutralSubtle = if (onSurfaceDark) Color(0xFF9EA7BA) else Color(0xFF5F687A)
    val subtleText = if (surfaceTintStrength > 0f) lerp(neutralSubtle, primary, 0.08f) else neutralSubtle

    return MaterialYouTonalPalette(
        primary = primary,
        secondary = secondary,
        tertiary = tertiary,
        background = background,
        surface = surface,
        elevatedSurface = elevatedSurface,
        tonalSurface = tonalSurface,
        surfaceHigh = surfaceHigh,
        surfaceHighest = surfaceHighest,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        dividerColor = dividerColor,
        subtleText = subtleText
    )
}

private fun readSystemDynamicSeeds(context: Context, effectiveDark: Boolean): Pair<Color, Color>? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    return runCatching {
        val primaryRes = if (effectiveDark) android.R.color.system_accent1_200 else android.R.color.system_accent1_600
        val secondaryRes = if (effectiveDark) android.R.color.system_accent2_200 else android.R.color.system_accent2_600
        val p = Color(context.resources.getColor(primaryRes, context.theme))
        val s = Color(context.resources.getColor(secondaryRes, context.theme))
        p to s
    }.getOrNull()
}

data class ResolvedThemeMode(
    val effectiveDark: Boolean,
    val isAmoled: Boolean
)

fun isLikelyAmoledDevice(context: Context): Boolean {
    val resConfig = context.resources.configuration
    val wideColor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        resConfig.isScreenWideColorGamut
    } else false
    val configHdr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        resConfig.isScreenHdr
    } else false
    val displayHdr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        runCatching {
            val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? android.hardware.display.DisplayManager
            val display = dm?.getDisplay(android.view.Display.DEFAULT_DISPLAY)
            @Suppress("DEPRECATION")
            val hdrTypes = display?.hdrCapabilities?.supportedHdrTypes
            (hdrTypes != null && hdrTypes.isNotEmpty()) ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && display?.isHdr == true)
        }.getOrDefault(false)
    } else false
    return configHdr || displayHdr || wideColor
}

fun resolveThemeModeForDevice(
    context: Context,
    baseMode: ThemeBaseMode,
    systemDarkOverride: Boolean? = null
): ResolvedThemeMode {
    val systemDark = systemDarkOverride ?: run {
        val nightMask = context.resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK
        nightMask == android.content.res.Configuration.UI_MODE_NIGHT_YES
    }
    return when (baseMode) {
        ThemeBaseMode.SYSTEM -> ResolvedThemeMode(
            effectiveDark = systemDark,
            isAmoled = systemDark && isLikelyAmoledDevice(context)
        )
        ThemeBaseMode.LIGHT -> ResolvedThemeMode(effectiveDark = false, isAmoled = false)
        ThemeBaseMode.DARK -> ResolvedThemeMode(effectiveDark = true, isAmoled = false)
        ThemeBaseMode.AMOLED_BLACK -> ResolvedThemeMode(effectiveDark = true, isAmoled = true)
    }
}

fun generateRandomStartupThemeConfig(
    random: kotlin.random.Random = kotlin.random.Random.Default
): ThemeConfig {
    val hue = random.nextFloat() * 360f
    val sat = 0.70f + random.nextFloat() * 0.22f
    val lightness = 0.46f + random.nextFloat() * 0.10f
    val primaryInt = ColorUtils.HSLToColor(floatArrayOf(hue, sat, lightness))
    val secHue = (hue + 40f + random.nextFloat() * 90f) % 360f
    val secSat = (sat * 0.90f).coerceIn(0.55f, 0.88f)
    val secLight = 0.46f + random.nextFloat() * 0.10f
    val secondaryInt = ColorUtils.HSLToColor(floatArrayOf(secHue, secSat, secLight))
    return ThemeConfig(
        presetId = "adaptive",
        baseMode = ThemeBaseMode.SYSTEM,
        primaryHex = primaryInt.toLong() and 0xFFFFFFFFL,
        secondaryHex = secondaryInt.toLong() and 0xFFFFFFFFL,
        tonalStyle = ThemeTonalStyle.TONAL_SPOT,
        useDynamicSystemColors = false
    )
}

fun resolveCadenceTonalPalette(
    context: Context,
    themeConfig: ThemeConfig,
    artworkPalette: ArtworkPaletteColors? = null,
    systemDarkOverride: Boolean? = null
): MaterialYouTonalPalette {
    val resolvedMode = resolveThemeModeForDevice(
        context = context,
        baseMode = themeConfig.baseMode,
        systemDarkOverride = systemDarkOverride
    )
    val effectiveDark = resolvedMode.effectiveDark
    val isAmoled = resolvedMode.isAmoled
    val useArt = themeConfig.useArtworkColors && themeConfig.artworkThemeAppWide && artworkPalette != null
    val isCoverTheme = useArt || themeConfig.presetId == "cover_theme"
    val systemSeeds = if (themeConfig.useDynamicSystemColors) {
        readSystemDynamicSeeds(context, effectiveDark)
    } else null

    val rawPrimary = when {
        useArt -> artworkPalette.vibrant
        systemSeeds != null -> systemSeeds.first
        else -> Color(themeConfig.primaryHex)
    }
    val rawSecondary = when {
        useArt -> artworkPalette.muted
        systemSeeds != null -> systemSeeds.second
        else -> Color(themeConfig.secondaryHex)
    }

    val isCuratedPreset = themeConfig.presetId in CuratedThemePresetIds

    val effectiveTonalStyle = if ((useArt || systemSeeds != null) && themeConfig.tonalStyle == ThemeTonalStyle.MONOCHROME) {
        ThemeTonalStyle.TONAL_SPOT
    } else {
        themeConfig.tonalStyle
    }

    return buildMaterialYouPalette(
        seedPrimary = rawPrimary,
        seedSecondary = rawSecondary,
        tonalStyle = effectiveTonalStyle,
        effectiveDark = effectiveDark,
        isAmoled = isAmoled,
        customBackgroundHex = themeConfig.customBackgroundHex,
        customSurfaceHex = themeConfig.customSurfaceHex,
        artworkIntensity = if (isCoverTheme) themeConfig.artworkThemeIntensity else ArtworkThemeIntensity.BALANCED,
        calibrateContrast = isCoverTheme || systemSeeds != null || themeConfig.presetId == "adaptive" || isCuratedPreset,
        isCoverArtTheme = isCoverTheme
    )
}

fun resolvePresetPreviewPalette(
    context: Context,
    preset: CuratedThemePreset,
    systemDarkOverride: Boolean? = null
): MaterialYouTonalPalette {
    val resolvedMode = resolveThemeModeForDevice(
        context = context,
        baseMode = preset.baseMode,
        systemDarkOverride = systemDarkOverride
    )
    return buildMaterialYouPalette(
        seedPrimary = Color(preset.primaryHex),
        seedSecondary = Color(preset.secondaryHex),
        tonalStyle = preset.tonalStyle,
        effectiveDark = resolvedMode.effectiveDark,
        isAmoled = resolvedMode.isAmoled,
        customBackgroundHex = preset.backgroundHex,
        customSurfaceHex = preset.surfaceHex,
        calibrateContrast = true,
        isCoverArtTheme = false
    )
}

private val DefaultCadenceShapes = Shapes(
    small = RoundedCornerShape(CadenceRadius.sm),
    medium = RoundedCornerShape(CadenceRadius.sm),
    large = RoundedCornerShape(CadenceRadius.md)
)

@Composable
fun CadenceTheme(
    themeConfig: ThemeConfig,
    artworkPalette: ArtworkPaletteColors? = null,
    ratingSystemMode: RatingSystemMode = RatingSystemMode.HEARTS,
    performanceMode: PerformanceMode = PerformanceMode.AUTO,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val resolvedMode = resolveThemeModeForDevice(
        context = context,
        baseMode = themeConfig.baseMode,
        systemDarkOverride = systemDark
    )
    val effectiveDark = resolvedMode.effectiveDark
    val isAmoled = resolvedMode.isAmoled
    val isRuntimeThrottled by AdaptivePerformanceMonitor.isRuntimeThrottled.collectAsStateWithLifecycle()
    val isPowerSave by AdaptivePerformanceMonitor.isPowerSaveMode.collectAsStateWithLifecycle()
    val overridesVersion by AdaptivePerformanceMonitor.developerOverridesVersion.collectAsStateWithLifecycle()
    val isLiteSpeed = remember(performanceMode, isRuntimeThrottled, isPowerSave, overridesVersion) {
        AdaptivePerformanceMonitor.isEffectiveLiteSpeed(context, performanceMode)
    }

    val tonal = remember(
        themeConfig,
        artworkPalette,
        systemDark
    ) {
        resolveCadenceTonalPalette(
            context = context,
            themeConfig = themeConfig,
            artworkPalette = artworkPalette,
            systemDarkOverride = systemDark
        )
    }

    val animPrimary = tonal.primary
    val animSecondary = tonal.secondary
    val animBackground = tonal.background
    val animSurface = tonal.surface

    val subtleBorder = if (effectiveDark) Color(0x1EFFFFFF) else Color(0x1A000000)
    val errorContainer = if (effectiveDark) Color(0xFF451618) else Color(0xFFFEE2E2)
    val onErrorContainer = if (effectiveDark) Color(0xFFFEE2E2) else Color(0xFF7F1D1D)

    val colors: Colors = remember(effectiveDark, animPrimary, animSecondary, animBackground, animSurface) {
        val primaryVariant = lerp(animPrimary, if (effectiveDark) Color.White else Color.Black, 0.18f)
        val secondaryVariant = lerp(animSecondary, if (effectiveDark) Color.White else Color.Black, 0.18f)
        val onBackground = if (animBackground.luminance() < 0.42f) Color(0xFFF5F7FA) else Color(0xFF1A1F26)
        val onSurface = if (animSurface.luminance() < 0.42f) Color(0xFFF5F7FA) else Color(0xFF1A1F26)
        val errorColor = if (effectiveDark) Color(0xFFF87171) else Color(0xFFDC2626)
        val onErrorColor = if (effectiveDark) Color(0xFF1E0909) else Color.White

        if (effectiveDark) {
            darkColors(
                primary = animPrimary,
                primaryVariant = primaryVariant,
                secondary = animSecondary,
                secondaryVariant = secondaryVariant,
                background = animBackground,
                surface = animSurface,
                error = errorColor,
                onPrimary = contrastOnColor(animPrimary),
                onSecondary = contrastOnColor(animSecondary),
                onBackground = onBackground,
                onSurface = onSurface,
                onError = onErrorColor
            )
        } else {
            lightColors(
                primary = animPrimary,
                primaryVariant = primaryVariant,
                secondary = animSecondary,
                secondaryVariant = secondaryVariant,
                background = animBackground,
                surface = animSurface,
                error = errorColor,
                onPrimary = contrastOnColor(animPrimary),
                onSecondary = contrastOnColor(animSecondary),
                onBackground = onBackground,
                onSurface = onSurface,
                onError = onErrorColor
            )
        }
    }

    val extended = remember(
        themeConfig,
        effectiveDark,
        isAmoled,
        isLiteSpeed,
        tonal,
        artworkPalette,
        errorContainer,
        onErrorContainer
    ) {
        CadenceExtendedTheme(
            config = themeConfig,
            isDark = effectiveDark,
            isAmoled = isAmoled,
            isLiteSpeed = isLiteSpeed,
            dividerColor = tonal.dividerColor,
            subtleBorder = subtleBorder,
            elevatedSurface = tonal.elevatedSurface,
            tonalSurface = tonal.tonalSurface,
            surfaceHigh = tonal.surfaceHigh,
            surfaceHighest = tonal.surfaceHighest,
            subtleText = tonal.subtleText,
            primaryContainer = tonal.primaryContainer,
            onPrimaryContainer = tonal.onPrimaryContainer,
            secondaryContainer = tonal.secondaryContainer,
            onSecondaryContainer = tonal.onSecondaryContainer,
            tertiary = tonal.tertiary,
            tertiaryContainer = tonal.tertiaryContainer,
            onTertiaryContainer = tonal.onTertiaryContainer,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
            artworkPalette = artworkPalette
        )
    }

    val typography = remember(themeConfig.fontScale, themeConfig.fontFamily) {
        buildCadenceTypography(themeConfig.fontScale, themeConfig.fontFamily)
    }

    CompositionLocalProvider(
        LocalCadenceTheme provides extended,
        LocalRatingSystemMode provides ratingSystemMode
    ) {
        MaterialTheme(
            colors = colors,
            typography = typography,
            shapes = DefaultCadenceShapes,
            content = content
        )
    }
}
