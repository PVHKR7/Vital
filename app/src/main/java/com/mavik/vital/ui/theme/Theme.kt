package com.mavik.vital.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

/**
 * Vital's Material 3 theme. No dynamic colour — always the Vital palette.
 */
@Composable
fun VitalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) VitalDarkColors else VitalLightColors
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = colors.primary,
            onPrimary = colors.onPrimary,
            primaryContainer = colors.primaryTint,
            onPrimaryContainer = colors.ink,
            background = colors.bg,
            onBackground = colors.ink,
            surface = colors.surface,
            onSurface = colors.ink,
            surfaceVariant = colors.surfaceSunken,
            onSurfaceVariant = colors.ink2,
            outline = colors.hairline,
            outlineVariant = colors.hairline,
        )
    } else {
        lightColorScheme(
            primary = colors.primary,
            onPrimary = colors.onPrimary,
            primaryContainer = colors.primaryTint,
            onPrimaryContainer = colors.ink,
            background = colors.bg,
            onBackground = colors.ink,
            surface = colors.surface,
            onSurface = colors.ink,
            surfaceVariant = colors.surfaceSunken,
            onSurfaceVariant = colors.ink2,
            outline = colors.hairline,
            outlineVariant = colors.hairline,
        )
    }
    CompositionLocalProvider(
        LocalMetricColors provides MetricColors(darkTheme = darkTheme),
    ) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}
