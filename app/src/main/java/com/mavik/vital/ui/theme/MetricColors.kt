package com.mavik.vital.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * One fixed colour per metric, used for its icon, progress bar and chart line.
 * Mirrors DESIGN.md §2.3.
 */
enum class Metric(
    val light: Color,
    val lightTint: Color,
    val dark: Color,
    val darkTint: Color,
) {
    WEIGHT(Clay, ClayTint, ClayDark, ClayTintDark),
    BP(BrickRose, BrickRoseTint, BrickRoseDark, BrickRoseTintDark),
    STEPS(Leaf, LeafTint, LeafDark, LeafTintDark),
    WATER(Lake, LakeTint, LakeDark, LakeTintDark),
    SLEEP(Dusk, DuskTint, DuskDark, DuskTintDark),
    SCREEN(Ochre, OchreTint, OchreDark, OchreTintDark),
    MOOD(Plum, PlumTint, PlumDark, PlumTintDark),
    WORKOUT(Moss, MossTint, MossDark, MossTintDark),
    HABIT(Forest, ForestTint, ForestDark, ForestTintDark),
}

/**
 * Resolves a [Metric] to its colour/tint for the current theme mode.
 */
class MetricColors(private val darkTheme: Boolean) {
    fun color(metric: Metric): Color = if (darkTheme) metric.dark else metric.light
    fun tint(metric: Metric): Color = if (darkTheme) metric.darkTint else metric.lightTint
}

val LocalMetricColors = staticCompositionLocalOf { MetricColors(darkTheme = false) }
