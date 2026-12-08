package com.mavik.vital.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mavik.vital.ui.theme.LocalMetricColors
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.theme.VitalTypography

/**
 * 1–5 scale: five equal rounded segments, filled up to the selection in the metric
 * colour, with the word for the current value underneath. No faces, no stars.
 */
@Composable
fun ScaleSelector(
    value: Int?,
    onValueChange: (Int) -> Unit,
    metric: Metric,
    words: List<String>,
    modifier: Modifier = Modifier,
) {
    val color = LocalMetricColors.current.color(metric)
    val colors = LocalVitalColors.current
    Column(modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (step in 1..5) {
                val filled = value != null && step <= value
                Box(
                    Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clickable { onValueChange(step) }
                        .semantics { contentDescription = "$step of 5, ${words[step - 1]}" }
                        .padding(vertical = 14.dp)
                        .background(if (filled) color else colors.surfaceSunken, RoundedCornerShape(8.dp))
                        .fillMaxWidth(),
                )
            }
        }
        Text(
            text = value?.let { "${words[it - 1]} · $it/5" } ?: "Tap to rate",
            style = VitalTypography.label.copy(fontWeight = FontWeight.SemiBold),
            color = if (value != null) color else colors.ink3,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

val SleepQualityWords = listOf("Poor", "Restless", "Okay", "Good", "Great")
val MoodWords = listOf("Low", "Meh", "Okay", "Good", "Great")
val EnergyWords = listOf("Drained", "Low", "Okay", "Good", "Full")
val StressWords = listOf("Calm", "Mild", "Some", "High", "Very high")
val FoodCleanWords = listOf("Junk", "Off", "Okay", "Clean", "Great")
