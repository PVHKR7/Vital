package com.mavik.vital.ui.today.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mavik.vital.ui.components.EnergyWords
import com.mavik.vital.ui.components.MetricCard
import com.mavik.vital.ui.components.MoodWords
import com.mavik.vital.ui.components.PrimaryButton
import com.mavik.vital.ui.components.ScaleSelector
import com.mavik.vital.ui.components.StressWords
import com.mavik.vital.ui.components.VitalSheet
import com.mavik.vital.ui.theme.LocalMetricColors
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.theme.VitalTypography

@Composable
fun MoodCard(
    mood: Int?,
    energy: Int?,
    stress: Int?,
    onSave: (mood: Int?, energy: Int?, stress: Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSheet by remember { mutableStateOf(false) }
    val color = LocalMetricColors.current.color(Metric.MOOD)

    MetricCard(
        metric = Metric.MOOD,
        label = "How you feel",
        modifier = modifier,
        onClick = { showSheet = true },
    ) {
        Spacer(Modifier.height(10.dp))
        FeelRow("Mood", mood, MoodWords, color)
        FeelRow("Energy", energy, EnergyWords, color)
        FeelRow("Stress", stress, StressWords, color)
        if (mood == null && energy == null && stress == null) {
            Text(
                "Add",
                style = VitalTypography.label.copy(fontWeight = FontWeight.SemiBold),
                color = color,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }

    if (showSheet) {
        MoodSheet(mood, energy, stress, onSave) { showSheet = false }
    }
}

@Composable
private fun MoodSheet(
    mood: Int?,
    energy: Int?,
    stress: Int?,
    onSave: (mood: Int?, energy: Int?, stress: Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    var m by remember { mutableStateOf(mood) }
    var e by remember { mutableStateOf(energy) }
    var s by remember { mutableStateOf(stress) }
    val colors = LocalVitalColors.current

    VitalSheet(title = "How you feel", onDismiss = onDismiss) {
        Text("Mood", style = VitalTypography.label, color = colors.ink2)
        ScaleSelector(m, { m = it }, Metric.MOOD, MoodWords)
        Spacer(Modifier.height(16.dp))
        Text("Energy", style = VitalTypography.label, color = colors.ink2)
        ScaleSelector(e, { e = it }, Metric.MOOD, EnergyWords)
        Spacer(Modifier.height(16.dp))
        Text("Stress", style = VitalTypography.label, color = colors.ink2)
        ScaleSelector(s, { s = it }, Metric.MOOD, StressWords)
        Spacer(Modifier.height(24.dp))
        PrimaryButton(
            text = "Save",
            enabled = m != null || e != null || s != null,
            onClick = {
                onSave(m, e, s)
                onDismiss()
            },
        )
    }
}

@Composable
private fun FeelRow(name: String, value: Int?, words: List<String>, color: Color) {
    val colors = LocalVitalColors.current
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(name, style = VitalTypography.label, color = colors.ink2, modifier = Modifier.weight(0.28f))
        Row(Modifier.weight(0.45f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (step in 1..5) {
                val filled = value != null && step <= value
                Box(
                    Modifier
                        .weight(1f)
                        .height(10.dp)
                        .background(if (filled) color else colors.surfaceSunken, RoundedCornerShape(4.dp)),
                )
            }
        }
        Text(
            value?.let { words[it - 1] } ?: "—",
            style = VitalTypography.caption.copy(fontWeight = FontWeight.SemiBold),
            color = if (value != null) color else colors.ink3,
            modifier = Modifier.weight(0.27f),
        )
    }
}
