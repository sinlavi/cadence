package com.example.ui.theme

import androidx.compose.material.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.model.AppFontFamily

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val InterFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

fun resolveFontPair(appFont: AppFontFamily): Pair<FontFamily, FontFamily> = when (appFont) {
    AppFontFamily.SYSTEM_DEFAULT -> FontFamily.Default to FontFamily.Default
    AppFontFamily.PLUS_JAKARTA_INTER -> PlusJakartaSansFamily to InterFamily
    AppFontFamily.INTER_CLEAN -> InterFamily to InterFamily
    AppFontFamily.CLASSIC_SANS -> FontFamily.SansSerif to FontFamily.SansSerif
    AppFontFamily.EDITORIAL_SERIF -> FontFamily.Serif to FontFamily.Serif
    AppFontFamily.JETBRAINS_MONO -> JetBrainsMonoFamily to JetBrainsMonoFamily
}

fun buildCadenceTypography(
    scale: Float = 1.0f,
    appFont: AppFontFamily = AppFontFamily.SYSTEM_DEFAULT
): Typography {
    val s = scale.coerceIn(0.85f, 1.25f)
    val (headingFont, bodyFont) = resolveFontPair(appFont)
    return Typography(
        defaultFontFamily = bodyFont,
        h4 = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = (28 * s).sp,
            lineHeight = (34 * s).sp,
            letterSpacing = (-0.3).sp
        ),
        h5 = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = (22 * s).sp,
            lineHeight = (28 * s).sp,
            letterSpacing = (-0.2).sp
        ),
        h6 = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = (18.5f * s).sp,
            lineHeight = (24 * s).sp,
            letterSpacing = (-0.1).sp
        ),
        subtitle1 = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = (15.5f * s).sp,
            lineHeight = (21 * s).sp,
            letterSpacing = 0.sp
        ),
        subtitle2 = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = (13.5f * s).sp,
            lineHeight = (19 * s).sp,
            letterSpacing = 0.05.sp
        ),
        body1 = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = (15 * s).sp,
            lineHeight = (22 * s).sp,
            letterSpacing = 0.1.sp
        ),
        body2 = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = (13.5f * s).sp,
            lineHeight = (19 * s).sp,
            letterSpacing = 0.1.sp
        ),
        button = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = (13 * s).sp,
            lineHeight = (16 * s).sp,
            letterSpacing = 0.25.sp
        ),
        caption = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Medium,
            fontSize = (11.5f * s).sp,
            lineHeight = (15.5f * s).sp,
            letterSpacing = 0.2.sp
        ),
        overline = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = (10.5f * s).sp,
            lineHeight = (14 * s).sp,
            letterSpacing = 0.85.sp
        )
    )
}

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")
