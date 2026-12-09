package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.core.model.ThemeBaseMode
import com.example.core.model.ThemeTonalStyle

data class CuratedThemePreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val baseMode: ThemeBaseMode,
    val primaryHex: Long,
    val secondaryHex: Long,
    val tonalStyle: ThemeTonalStyle = ThemeTonalStyle.TONAL_SPOT,
    val backgroundHex: Long? = null,
    val surfaceHex: Long? = null
)

val CuratedThemePresets = listOf(
    CuratedThemePreset(
        id = "monochrome_ink",
        name = "Monochrome Editorial",
        subtitle = "Material You monochrome & crisp ink (auto light/dark)",
        baseMode = ThemeBaseMode.SYSTEM,
        primaryHex = 0xFFE2E8F0,
        secondaryHex = 0xFF94A3B8,
        tonalStyle = ThemeTonalStyle.MONOCHROME
    ),
    CuratedThemePreset(
        id = "slate_night",
        name = "Slate Night",
        subtitle = "Material You slate & sky-blue tones",
        baseMode = ThemeBaseMode.DARK,
        primaryHex = 0xFF4EA4F6,
        secondaryHex = 0xFF38B2AC,
        tonalStyle = ThemeTonalStyle.TONAL_SPOT
    ),
    CuratedThemePreset(
        id = "slate_day",
        name = "Slate Day",
        subtitle = "Material You daylight mist & teal tones",
        baseMode = ThemeBaseMode.LIGHT,
        primaryHex = 0xFF3390EC,
        secondaryHex = 0xFF00A884,
        tonalStyle = ThemeTonalStyle.TONAL_SPOT
    ),
    CuratedThemePreset(
        id = "material_you_lavender",
        name = "Material You Lavender",
        subtitle = "Harmonized lavender plum & sage surfaces",
        baseMode = ThemeBaseMode.DARK,
        primaryHex = 0xFFD0BCFF,
        secondaryHex = 0xFFCCC2DC,
        tonalStyle = ThemeTonalStyle.TONAL_SPOT
    ),
    CuratedThemePreset(
        id = "material_you_moss",
        name = "Forest Moss",
        subtitle = "Botanical sage green & warm olive tint",
        baseMode = ThemeBaseMode.SYSTEM,
        primaryHex = 0xFF81C784,
        secondaryHex = 0xFFA5D6A7,
        tonalStyle = ThemeTonalStyle.TONAL_SPOT
    ),
    CuratedThemePreset(
        id = "material_you_coral",
        name = "Coral Clay",
        subtitle = "Sunlit terracotta seed & pastel peach",
        baseMode = ThemeBaseMode.LIGHT,
        primaryHex = 0xFFC85A32,
        secondaryHex = 0xFF7D5260,
        tonalStyle = ThemeTonalStyle.EXPRESSIVE
    ),
    CuratedThemePreset(
        id = "material_you_ocean",
        name = "Oceanic Monet",
        subtitle = "Vibrant aqua seed & sea-glass containers",
        baseMode = ThemeBaseMode.DARK,
        primaryHex = 0xFF4DD0E1,
        secondaryHex = 0xFF80CBC4,
        tonalStyle = ThemeTonalStyle.VIBRANT
    ),
    CuratedThemePreset(
        id = "material_indigo",
        name = "Studio Sapphire",
        subtitle = "Material You obsidian & sapphire tones",
        baseMode = ThemeBaseMode.SYSTEM,
        primaryHex = 0xFF4F7CFF,
        secondaryHex = 0xFF14B8A6,
        tonalStyle = ThemeTonalStyle.TONAL_SPOT
    ),
    CuratedThemePreset(
        id = "amber_vinyl",
        name = "Amber Vinyl",
        subtitle = "Expressive warm amber & cyan tones",
        baseMode = ThemeBaseMode.DARK,
        primaryHex = 0xFFF59E0B,
        secondaryHex = 0xFF38BDF8,
        tonalStyle = ThemeTonalStyle.EXPRESSIVE
    ),
    CuratedThemePreset(
        id = "amoled_neon",
        name = "AMOLED Cyan",
        subtitle = "Vibrant #000000 OLED Material You",
        baseMode = ThemeBaseMode.AMOLED_BLACK,
        primaryHex = 0xFF00E5FF,
        secondaryHex = 0xFFFF4081,
        tonalStyle = ThemeTonalStyle.VIBRANT
    ),
    CuratedThemePreset(
        id = "studio_indigo",
        name = "Nocturne Violet",
        subtitle = "Expressive violet & rose coral tones",
        baseMode = ThemeBaseMode.DARK,
        primaryHex = 0xFF818CF8,
        secondaryHex = 0xFFF43F5E,
        tonalStyle = ThemeTonalStyle.EXPRESSIVE
    ),
    CuratedThemePreset(
        id = "jade_hi_fi",
        name = "Jade Hi-Fi",
        subtitle = "Material You emerald & champagne tones",
        baseMode = ThemeBaseMode.DARK,
        primaryHex = 0xFF10B981,
        secondaryHex = 0xFFFBBF24,
        tonalStyle = ThemeTonalStyle.TONAL_SPOT
    ),
    CuratedThemePreset(
        id = "paper_light",
        name = "Porcelain Editorial",
        subtitle = "Material You daylight amber & sky tones",
        baseMode = ThemeBaseMode.LIGHT,
        primaryHex = 0xFFD97706,
        secondaryHex = 0xFF0284C7,
        tonalStyle = ThemeTonalStyle.TONAL_SPOT
    ),
    CuratedThemePreset(
        id = "crimson_tape",
        name = "Crimson Tape",
        subtitle = "Vibrant analog red & warm gold tones",
        baseMode = ThemeBaseMode.DARK,
        primaryHex = 0xFFEF4444,
        secondaryHex = 0xFFF59E0B,
        tonalStyle = ThemeTonalStyle.VIBRANT
    )
)

val CuratedThemePresetIds: Set<String> = CuratedThemePresets.mapTo(HashSet()) { it.id }

val ThemeSwatchColors = listOf(
    Color(0xFF4EA4F6), // Slate Sky Blue
    Color(0xFFD0BCFF), // Material You Lavender
    Color(0xFF81C784), // Botanical Moss
    Color(0xFFC85A32), // Terracotta Clay
    Color(0xFF4DD0E1), // Oceanic Monet
    Color(0xFF4F7CFF), // Sapphire
    Color(0xFFF59E0B), // Amber
    Color(0xFFEF4444), // Crimson
    Color(0xFFEC4899), // Rose
    Color(0xFF8B5CF6), // Violet
    Color(0xFF6366F1), // Indigo
    Color(0xFF06B6D4), // Cyan
    Color(0xFF10B981), // Emerald
    Color(0xFF84CC16), // Lime
    Color(0xFFF97316), // Tangerine
    Color(0xFF14B8A6), // Teal
    Color(0xFFE11D48), // Ruby
    Color(0xFFCBD5E1)  // Monochrome Silver
)
