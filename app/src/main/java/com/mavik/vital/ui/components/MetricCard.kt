package com.mavik.vital.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import com.mavik.vital.ui.theme.VitalMotion
import com.mavik.vital.ui.theme.vitalTween
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mavik.vital.ui.theme.LocalMetricColors
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.theme.VitalTypography

fun Metric.icon(): ImageVector = when (this) {
    Metric.WEIGHT -> Icons.Outlined.MonitorWeight
    Metric.BP -> Icons.Outlined.FavoriteBorder
    Metric.STEPS -> Icons.AutoMirrored.Outlined.DirectionsWalk
    Metric.WATER -> Icons.Outlined.WaterDrop
    Metric.SLEEP -> Icons.Outlined.Bedtime
    Metric.SCREEN -> Icons.Outlined.Smartphone
    Metric.MOOD -> Icons.Outlined.Mood
    Metric.WORKOUT -> Icons.Outlined.FitnessCenter
    Metric.HABIT -> Icons.Outlined.CheckCircle
}

/**
 * A Today card: tinted icon square + label + chevron, with metric-specific content below.
 * Uses the metric's fixed colour/tint from the theme.
 */
@Composable
fun MetricCard(
    metric: Metric,
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    showChevron: Boolean = onClick != null,
    icon: ImageVector? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val metricColors = LocalMetricColors.current
    val color = metricColors.color(metric)
    val tint = metricColors.tint(metric)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            Modifier
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(32.dp).background(tint, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon ?: metric.icon(), contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(label, style = VitalTypography.label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (showChevron) {
                    Spacer(Modifier.weight(1f))
                    Icon(
                        Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = LocalVitalColors.current.ink3,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            content()
        }
    }
}

/** Main number with its unit on the baseline: **72.4** kg. */
@Composable
fun MetricValue(
    value: String,
    unit: String? = null,
    style: TextStyle = VitalTypography.numberL,
) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            value,
            style = style,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.alignByBaseline(),
        )
        if (unit != null) {
            Spacer(Modifier.width(4.dp))
            Text(
                unit,
                style = VitalTypography.caption,
                color = LocalVitalColors.current.ink3,
                modifier = Modifier.alignByBaseline(),
            )
        }
    }
}

/** Empty state: "—" in ink3 and an "Add" text in the metric colour. No nagging copy. */
@Composable
fun EmptyValue(
    metric: Metric,
    style: TextStyle = VitalTypography.numberL,
) {
    Text("—", style = style, color = LocalVitalColors.current.ink3)
    Text(
        "Add",
        style = VitalTypography.label.copy(fontWeight = FontWeight.SemiBold),
        color = LocalMetricColors.current.color(metric),
        modifier = Modifier.padding(top = 4.dp),
    )
}

/** Small secondary line under a value (units, goals, source, timestamps). */
@Composable
fun CardCaption(text: String, modifier: Modifier = Modifier) {
    Text(text, style = VitalTypography.caption, color = LocalVitalColors.current.ink3, modifier = modifier)
}

/** A thin 4 dp progress bar in the metric colour. Width animates with [VitalMotion.EmphasizedMs]. */
@Composable
fun ProgressBar(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = vitalTween(VitalMotion.EmphasizedMs),
        label = "progress",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(2.dp)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .fillMaxHeight()
                .background(color, RoundedCornerShape(2.dp)),
        )
    }
}
