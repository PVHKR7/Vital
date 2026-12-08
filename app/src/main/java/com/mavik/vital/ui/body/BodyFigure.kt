package com.mavik.vital.ui.body

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.mavik.vital.domain.body.BodySite
import com.mavik.vital.ui.theme.LocalMetricColors
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.Metric

/**
 * Simple front-view line figure (DESIGN.md): 1.5 dp ink3 strokes; current site(s)
 * highlighted as 2 dp clay bands.
 */
@Composable
fun BodyFigure(
    highlight: List<BodySite>,
    modifier: Modifier = Modifier,
) {
    val ink3 = LocalVitalColors.current.ink3
    val clay = LocalMetricColors.current.color(Metric.WEIGHT)

    Canvas(
        modifier
            .fillMaxWidth()
            .aspectRatio(0.55f),
    ) {
        val w = size.width
        val h = size.height
        val strokeFaint = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val strokeStrong = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        fun y(frac: Float) = h * frac
        fun x(frac: Float) = w * frac

        // Head
        drawCircle(
            color = ink3,
            radius = w * 0.08f,
            center = Offset(x(0.5f), y(0.08f)),
            style = strokeFaint,
        )
        // Neck
        drawLine(ink3, Offset(x(0.5f), y(0.14f)), Offset(x(0.5f), y(0.18f)), strokeFaint.width)

        // Torso outline
        val torso = Path().apply {
            moveTo(x(0.32f), y(0.20f))
            lineTo(x(0.68f), y(0.20f))
            lineTo(x(0.62f), y(0.48f))
            lineTo(x(0.38f), y(0.48f))
            close()
        }
        drawPath(torso, ink3, style = strokeFaint)

        // Arms
        drawLine(ink3, Offset(x(0.32f), y(0.22f)), Offset(x(0.12f), y(0.42f)), strokeFaint.width)
        drawLine(ink3, Offset(x(0.68f), y(0.22f)), Offset(x(0.88f), y(0.42f)), strokeFaint.width)

        // Legs
        drawLine(ink3, Offset(x(0.42f), y(0.48f)), Offset(x(0.38f), y(0.92f)), strokeFaint.width)
        drawLine(ink3, Offset(x(0.58f), y(0.48f)), Offset(x(0.62f), y(0.92f)), strokeFaint.width)

        fun band(yFrac: Float, leftFrac: Float, rightFrac: Float, active: Boolean) {
            val color = if (active) clay else ink3.copy(alpha = 0.35f)
            val stroke = if (active) strokeStrong else strokeFaint
            drawLine(
                color = color,
                start = Offset(x(leftFrac), y(yFrac)),
                end = Offset(x(rightFrac), y(yFrac)),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round,
            )
        }

        val active = highlight.toSet()
        band(0.24f, 0.34f, 0.66f, BodySite.CHEST_UPPER in active)
        band(0.30f, 0.34f, 0.66f, BodySite.CHEST in active)
        band(0.36f, 0.36f, 0.64f, BodySite.CHEST_LOWER in active)
        band(0.34f, 0.12f, 0.26f, BodySite.BICEP_L in active)
        band(0.34f, 0.74f, 0.88f, BodySite.BICEP_R in active)
        band(0.44f, 0.38f, 0.62f, BodySite.TUMMY in active)
        band(0.48f, 0.38f, 0.62f, BodySite.TUMMY_LOWER in active)
        band(0.55f, 0.34f, 0.46f, BodySite.UPPER_THIGH_L in active)
        band(0.55f, 0.54f, 0.66f, BodySite.UPPER_THIGH_R in active)
        band(0.68f, 0.34f, 0.44f, BodySite.THIGH_L in active)
        band(0.68f, 0.56f, 0.66f, BodySite.THIGH_R in active)
        band(0.82f, 0.34f, 0.42f, BodySite.CALF_L in active)
        band(0.82f, 0.58f, 0.66f, BodySite.CALF_R in active)
    }
}
