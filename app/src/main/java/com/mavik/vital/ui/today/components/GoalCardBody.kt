package com.mavik.vital.ui.today.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mavik.vital.ui.components.CardCaption
import com.mavik.vital.ui.components.MetricValue
import com.mavik.vital.ui.components.ProgressBar
import com.mavik.vital.ui.theme.LocalMetricColors
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.theme.VitalTypography
import com.mavik.vital.ui.util.formatTime
import com.google.firebase.Timestamp

/**
 * Body of a half-width goal card: value, goal caption, 4 dp bar and a meta line.
 * Same structure filled or empty, so paired cards keep equal heights.
 */
@Composable
fun ColumnScope.GoalCardBody(
    metric: Metric,
    value: String?,
    unit: String? = null,
    goalCaption: String,
    progress: Float,
    source: String?,
    updatedAt: Timestamp?,
) {
    val color = LocalMetricColors.current.color(metric)
    Spacer(Modifier.height(14.dp))
    if (value != null) {
        MetricValue(value, unit)
    } else {
        Text("—", style = VitalTypography.numberL, color = LocalVitalColors.current.ink3)
    }
    CardCaption(goalCaption)
    Spacer(Modifier.height(12.dp))
    ProgressBar(progress = progress, color = color)
    if (value == null) {
        Text(
            "Add",
            style = VitalTypography.label.copy(fontWeight = FontWeight.SemiBold),
            color = color,
            modifier = Modifier.padding(top = 8.dp),
        )
    } else {
        val time = formatTime(updatedAt)
        val label = sourceLabel(source)
        CardCaption(
            if (time.isNotEmpty()) "$label · $time" else label,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

private fun sourceLabel(source: String?): String = when (source) {
    "health_connect" -> "Health Connect"
    "step_sensor" -> "Phone step sensor"
    "usage_stats" -> "Usage access"
    else -> "Manual"
}
