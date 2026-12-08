package com.mavik.vital.ui.theme

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import android.provider.Settings

/**
 * Motion tokens from DESIGN.md §7. Use only these — nowhere else invent durations.
 * When the user has turned animations off (ANIMATOR_DURATION_SCALE == 0), duration is 0.
 */
object VitalMotion {
    const val FastMs = 150
    const val StandardMs = 220
    const val EmphasizedMs = 320
    /** Sleep toggle dusk colour — DESIGN.md allows 400 ms max. */
    const val SleepDuskMs = 400

    val standardEasing = FastOutSlowInEasing
    val enterEasing = LinearOutSlowInEasing
    val exitEasing = FastOutLinearInEasing

    val pressSpringDamping = 1f
    val pressSpringStiffness = Spring.StiffnessMediumLow
}

@Composable
fun rememberAnimatorScale(): Float {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
        }.getOrDefault(1f)
    }
}

@Composable
fun scaledDurationMs(baseMs: Int): Int {
    val scale = rememberAnimatorScale()
    if (scale == 0f) return 0
    return (baseMs * scale).toInt().coerceAtLeast(0)
}

@Composable
fun <T> vitalTween(durationMs: Int = VitalMotion.StandardMs) =
    tween<T>(
        durationMillis = scaledDurationMs(durationMs),
        easing = VitalMotion.standardEasing,
    )

@Composable
fun <T> vitalEnterTween(durationMs: Int = VitalMotion.EmphasizedMs) =
    tween<T>(
        durationMillis = scaledDurationMs(durationMs),
        easing = VitalMotion.enterEasing,
    )

@Composable
fun <T> vitalExitTween(durationMs: Int = VitalMotion.EmphasizedMs) =
    tween<T>(
        durationMillis = scaledDurationMs(durationMs),
        easing = VitalMotion.exitEasing,
    )
