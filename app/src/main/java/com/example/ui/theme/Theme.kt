package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class TelemetryColors(
    val healthy: Color,
    val healthyContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val critical: Color,
    val criticalContainer: Color,
    val cardElevated: Color,
    val dividerHairline: Color
)

private val DarkTelemetryColors = TelemetryColors(
    healthy = EmeraldAccent,
    healthyContainer = EmeraldContainer,
    warning = AmberAccent,
    warningContainer = AmberContainer,
    critical = CoralAccent,
    criticalContainer = CoralContainer,
    cardElevated = ObsidianSurfaceElevated,
    dividerHairline = ObsidianOutline
)

private val LightTelemetryColors = TelemetryColors(
    healthy = ForestEmerald,
    healthyContainer = ForestContainer,
    warning = OchreAmber,
    warningContainer = OchreContainer,
    critical = CrimsonCoral,
    criticalContainer = CrimsonContainer,
    cardElevated = MistSurfaceElevated,
    dividerHairline = MistOutline
)

val LocalTelemetryColors = staticCompositionLocalOf { DarkTelemetryColors }

private val DarkColorScheme = darkColorScheme(
    primary = CyanAccent,
    onPrimary = ObsidianBg,
    primaryContainer = CyanContainer,
    onPrimaryContainer = CyanAccent,
    secondary = EmeraldAccent,
    onSecondary = ObsidianBg,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldAccent,
    tertiary = AmberAccent,
    onTertiary = ObsidianBg,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberAccent,
    error = CoralAccent,
    onError = ObsidianBg,
    errorContainer = CoralContainer,
    onErrorContainer = CoralAccent,
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextMutedDark,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutline
)

private val LightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = TealContainer,
    onPrimaryContainer = TextPrimaryLight,
    secondary = ForestEmerald,
    onSecondary = Color.White,
    secondaryContainer = ForestContainer,
    onSecondaryContainer = TextPrimaryLight,
    tertiary = OchreAmber,
    onTertiary = Color.White,
    tertiaryContainer = OchreContainer,
    onTertiaryContainer = TextPrimaryLight,
    error = CrimsonCoral,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = TextPrimaryLight,
    background = MistBg,
    onBackground = TextPrimaryLight,
    surface = MistSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = MistSurfaceElevated,
    onSurfaceVariant = TextMutedLight,
    outline = MistOutline,
    outlineVariant = MistOutline
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RamUtilityTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val telemetryColors = if (darkTheme) DarkTelemetryColors else LightTelemetryColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalTelemetryColors provides telemetryColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
