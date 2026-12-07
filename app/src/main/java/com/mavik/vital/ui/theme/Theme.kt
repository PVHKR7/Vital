package com.mavik.vital.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

val LocalVitalColors = staticCompositionLocalOf { VitalLightColors }

/**
 * Vital's Material 3 theme. No dynamic colour — always the Vital palette.
 * Every Material slot is mapped, so no baseline (purple) colour can leak into
 * sheets, chips, dialogs, date pickers or snackbars.
 */
@Composable
fun VitalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) VitalDarkColors else VitalLightColors
    val colorScheme = vitalColorScheme(colors, darkTheme)
    CompositionLocalProvider(
        LocalMetricColors provides MetricColors(darkTheme = darkTheme),
        LocalVitalColors provides colors,
    ) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}

private fun vitalColorScheme(c: VitalColors, dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = c.primary,
        onPrimary = c.onPrimary,
        primaryContainer = c.primaryTint,
        onPrimaryContainer = c.ink,
        inversePrimary = if (dark) PrimaryLight else PrimaryDark,
        secondary = c.primary,
        onSecondary = c.onPrimary,
        secondaryContainer = c.primaryTint,
        onSecondaryContainer = c.ink,
        tertiary = c.primary,
        onTertiary = c.onPrimary,
        tertiaryContainer = c.primaryTint,
        onTertiaryContainer = c.ink,
        background = c.bg,
        onBackground = c.ink,
        surface = c.surface,
        onSurface = c.ink,
        surfaceVariant = c.surfaceSunken,
        onSurfaceVariant = c.ink2,
        surfaceTint = c.surface,
        inverseSurface = c.ink,
        inverseOnSurface = c.surface,
        outline = c.ink3,
        outlineVariant = c.hairline,
        scrim = SurfaceSunkenDark,
        surfaceBright = c.surface,
        surfaceDim = c.bg,
        surfaceContainerLowest = c.surface,
        surfaceContainerLow = c.surface,
        surfaceContainer = c.surface,
        surfaceContainerHigh = c.surface,
        surfaceContainerHighest = c.surfaceSunken,
    )
}
