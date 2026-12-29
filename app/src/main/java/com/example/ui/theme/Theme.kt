package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.ThemeMode

private val PulsoDarkColorScheme = darkColorScheme(
    primary = PulsoDarkPrimary,
    onPrimary = PulsoDarkOnPrimary,
    primaryContainer = PulsoDarkPrimaryContainer,
    onPrimaryContainer = PulsoDarkOnPrimaryContainer,
    secondary = PulsoDarkSecondary,
    onSecondary = PulsoDarkOnSecondary,
    secondaryContainer = PulsoDarkSecondaryContainer,
    onSecondaryContainer = PulsoDarkOnSecondaryContainer,
    tertiary = PulsoDarkTertiary,
    onTertiary = PulsoDarkOnTertiary,
    tertiaryContainer = PulsoDarkTertiaryContainer,
    onTertiaryContainer = PulsoDarkOnTertiaryContainer,
    background = PulsoDarkBackground,
    onBackground = PulsoDarkOnBackground,
    surface = PulsoDarkSurface,
    onSurface = PulsoDarkOnSurface,
    surfaceVariant = PulsoDarkSurfaceVariant,
    onSurfaceVariant = PulsoDarkOnSurfaceVariant,
    outline = PulsoDarkOutline,
    outlineVariant = PulsoDarkOutlineVariant,
    surfaceContainerLowest = PulsoDarkSurfaceContainerLowest,
    surfaceContainerLow = PulsoDarkSurfaceContainerLow,
    surfaceContainer = PulsoDarkSurfaceContainer,
    surfaceContainerHigh = PulsoDarkSurfaceContainerHigh,
    surfaceContainerHighest = PulsoDarkSurfaceContainerHighest,
)

private val PulsoLightColorScheme = lightColorScheme(
    primary = PulsoLightPrimary,
    onPrimary = PulsoLightOnPrimary,
    primaryContainer = PulsoLightPrimaryContainer,
    onPrimaryContainer = PulsoLightOnPrimaryContainer,
    secondary = PulsoLightSecondary,
    onSecondary = PulsoLightOnSecondary,
    secondaryContainer = PulsoLightSecondaryContainer,
    onSecondaryContainer = PulsoLightOnSecondaryContainer,
    tertiary = PulsoLightTertiary,
    onTertiary = PulsoLightOnTertiary,
    tertiaryContainer = PulsoLightTertiaryContainer,
    onTertiaryContainer = PulsoLightOnTertiaryContainer,
    background = PulsoLightBackground,
    onBackground = PulsoLightOnBackground,
    surface = PulsoLightSurface,
    onSurface = PulsoLightOnSurface,
    surfaceVariant = PulsoLightSurfaceVariant,
    onSurfaceVariant = PulsoLightOnSurfaceVariant,
    outline = PulsoLightOutline,
    outlineVariant = PulsoLightOutlineVariant,
    surfaceContainerLowest = PulsoLightSurfaceContainerLowest,
    surfaceContainerLow = PulsoLightSurfaceContainerLow,
    surfaceContainer = PulsoLightSurfaceContainer,
    surfaceContainerHigh = PulsoLightSurfaceContainerHigh,
    surfaceContainerHighest = PulsoLightSurfaceContainerHighest,
)

val PulsoShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

@Composable
fun PulsoTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (useDarkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        useDarkTheme -> PulsoDarkColorScheme
        else -> PulsoLightColorScheme
    }

    val extendedColors = if (useDarkTheme) DarkPulsoExtendedColors else LightPulsoExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDarkTheme
                controller.isAppearanceLightNavigationBars = !useDarkTheme
            }
        }
    }

    CompositionLocalProvider(LocalPulsoColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = PulsoShapes,
            content = content,
        )
    }
}
