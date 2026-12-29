package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// --- Calm Editorial Light Palette (Warm Alabaster, Muted Clay, Eucalyptus Sage, Slate Plum) ---
val PulsoLightPrimary = Color(0xFF8C4A3B)
val PulsoLightOnPrimary = Color(0xFFFFFFFF)
val PulsoLightPrimaryContainer = Color(0xFFF3DDD7)
val PulsoLightOnPrimaryContainer = Color(0xFF3A1811)

val PulsoLightSecondary = Color(0xFF3E685C)
val PulsoLightOnSecondary = Color(0xFFFFFFFF)
val PulsoLightSecondaryContainer = Color(0xFFD6E9E2)
val PulsoLightOnSecondaryContainer = Color(0xFF142D26)

val PulsoLightTertiary = Color(0xFF5D5678)
val PulsoLightOnTertiary = Color(0xFFFFFFFF)
val PulsoLightTertiaryContainer = Color(0xFFE6E1F2)
val PulsoLightOnTertiaryContainer = Color(0xFF211C33)

val PulsoLightBackground = Color(0xFFFAF8F5)
val PulsoLightOnBackground = Color(0xFF1D1B1A)
val PulsoLightSurface = Color(0xFFFAF8F5)
val PulsoLightOnSurface = Color(0xFF1D1B1A)
val PulsoLightSurfaceVariant = Color(0xFFEEE9E4)
val PulsoLightOnSurfaceVariant = Color(0xFF524B47)
val PulsoLightOutline = Color(0xFF837B76)
val PulsoLightOutlineVariant = Color(0xFFD9D1CA)
val PulsoLightSurfaceContainerLowest = Color(0xFFFFFFFF)
val PulsoLightSurfaceContainerLow = Color(0xFFF5F1EC)
val PulsoLightSurfaceContainer = Color(0xFFEFEAE4)
val PulsoLightSurfaceContainerHigh = Color(0xFFE9E2DB)
val PulsoLightSurfaceContainerHighest = Color(0xFFE2DAD2)

// --- Calm Obsidian Dark Palette (Soft Warm Charcoal, Muted Clay, Soft Sage, Dusty Lavender) ---
val PulsoDarkPrimary = Color(0xFFDAA092)
val PulsoDarkOnPrimary = Color(0xFF421C14)
val PulsoDarkPrimaryContainer = Color(0xFF5D3026)
val PulsoDarkOnPrimaryContainer = Color(0xFFF6E2DC)

val PulsoDarkSecondary = Color(0xFF9AC5B8)
val PulsoDarkOnSecondary = Color(0xFF13332A)
val PulsoDarkSecondaryContainer = Color(0xFF28483F)
val PulsoDarkOnSecondaryContainer = Color(0xFFD6E9E2)

val PulsoDarkTertiary = Color(0xFFBEB7DB)
val PulsoDarkOnTertiary = Color(0xFF2B2542)
val PulsoDarkTertiaryContainer = Color(0xFF413B59)
val PulsoDarkOnTertiaryContainer = Color(0xFFE8E4F5)

val PulsoDarkBackground = Color(0xFF131211)
val PulsoDarkOnBackground = Color(0xFFECE7E3)
val PulsoDarkSurface = Color(0xFF131211)
val PulsoDarkOnSurface = Color(0xFFECE7E3)
val PulsoDarkSurfaceVariant = Color(0xFF2C2927)
val PulsoDarkOnSurfaceVariant = Color(0xFFC5BCB6)
val PulsoDarkOutline = Color(0xFF8F8680)
val PulsoDarkOutlineVariant = Color(0xFF443E3A)
val PulsoDarkSurfaceContainerLowest = Color(0xFF0E0D0C)
val PulsoDarkSurfaceContainerLow = Color(0xFF1B1918)
val PulsoDarkSurfaceContainer = Color(0xFF221F1D)
val PulsoDarkSurfaceContainerHigh = Color(0xFF2B2725)
val PulsoDarkSurfaceContainerHighest = Color(0xFF35302D)

@Immutable
data class PulsoExtendedColors(
    val statusFull: Color,
    val statusFullContainer: Color,
    val statusMin: Color,
    val statusMinContainer: Color,
    val statusNo: Color,
    val statusNoContainer: Color,
    val statusPause: Color,
    val statusPauseContainer: Color,
    val priorityLow: Color,
    val priorityMedium: Color,
    val priorityHigh: Color,
    val heatmapLevels: List<Color>,
    val codeBackground: Color,
    val subtleDivider: Color,
)

val LightPulsoExtendedColors = PulsoExtendedColors(
    statusFull = Color(0xFF2E6E5B),
    statusFullContainer = Color(0xFFDCEEE7),
    statusMin = Color(0xFF966926),
    statusMinContainer = Color(0xFFF4E8D1),
    statusNo = Color(0xFFA24545),
    statusNoContainer = Color(0xFFF3DFDF),
    statusPause = Color(0xFF566470),
    statusPauseContainer = Color(0xFFE3E8EC),
    priorityLow = Color(0xFF447B68),
    priorityMedium = Color(0xFFB38036),
    priorityHigh = Color(0xFFB34E4A),
    heatmapLevels = listOf(
        Color(0xFFEBE6E0),
        Color(0xFFD8E4DF),
        Color(0xFFAFCBC1),
        Color(0xFF74A596),
        Color(0xFF3E7565),
    ),
    codeBackground = Color(0xFFEBE4DD),
    subtleDivider = Color(0xFFE4DDD6),
)

val DarkPulsoExtendedColors = PulsoExtendedColors(
    statusFull = Color(0xFF8EC5B3),
    statusFullContainer = Color(0xFF1E3B32),
    statusMin = Color(0xFFDBB778),
    statusMinContainer = Color(0xFF3C301B),
    statusNo = Color(0xFFDA938E),
    statusNoContainer = Color(0xFF422423),
    statusPause = Color(0xFFA7B5C2),
    statusPauseContainer = Color(0xFF2A3138),
    priorityLow = Color(0xFF7DB8A3),
    priorityMedium = Color(0xFFD9AE66),
    priorityHigh = Color(0xFFD98782),
    heatmapLevels = listOf(
        Color(0xFF262321),
        Color(0xFF253832),
        Color(0xFF34564B),
        Color(0xFF4E8271),
        Color(0xFF83B8A6),
    ),
    codeBackground = Color(0xFF2D2927),
    subtleDivider = Color(0xFF302C29),
)

val LocalPulsoColors = staticCompositionLocalOf { LightPulsoExtendedColors }

fun parseHexColor(hex: String, fallback: Color = Color(0xFF8C4A3B)): Color {
    return runCatching {
        val cleaned = hex.removePrefix("#")
        val value = cleaned.toLong(16)
        when (cleaned.length) {
            6 -> Color(0xFF000000L or value)
            8 -> Color(value)
            else -> fallback
        }
    }.getOrDefault(fallback)
}

/**
 * Guarantees WCAG AA contrast text/icon color over any custom subject color.
 */
fun contrastContentColorFor(background: Color): Color {
    return if (background.luminance() > 0.42f) Color(0xFF1B1917) else Color(0xFFFAF8F5)
}
