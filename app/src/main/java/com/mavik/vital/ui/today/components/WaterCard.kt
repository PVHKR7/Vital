package com.mavik.vital.ui.today.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mavik.vital.data.DefaultGoals
import com.mavik.vital.ui.components.MetricCard
import com.mavik.vital.ui.components.NumberField
import com.mavik.vital.ui.components.ProgressBar
import com.mavik.vital.ui.theme.LocalMetricColors
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.theme.VitalTypography
import com.mavik.vital.ui.util.formatWater

@Composable
fun WaterCard(
    totalMl: Int,
    onQuickAdd: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCustom by remember { mutableStateOf(false) }
    val color = LocalMetricColors.current.color(Metric.WATER)
    val tint = LocalMetricColors.current.tint(Metric.WATER)
    val (value, unit) = formatWater(totalMl)

    MetricCard(metric = Metric.WATER, label = "Water", modifier = modifier) {
        Column(Modifier.padding(top = 14.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, style = VitalTypography.numberL, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.width(4.dp))
                Text(unit, style = VitalTypography.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = "of ${formatWater(DefaultGoals.WATER_ML).first} L",
                style = VitalTypography.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            ProgressBar(progress = totalMl.toFloat() / DefaultGoals.WATER_ML, color = color)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Pill("+250", tint, color) { onQuickAdd(250) }
                Pill("+500", tint, color) { onQuickAdd(500) }
                Pill("Custom", tint, color) { showCustom = true }
            }
        }
    }

    if (showCustom) {
        CustomWaterDialog(
            onAdd = { ml -> onQuickAdd(ml); showCustom = false },
            onDismiss = { showCustom = false },
        )
    }
}

@Composable
private fun Pill(label: String, tint: Color, color: Color, onClick: () -> Unit) {
    Text(
        text = label,
        style = VitalTypography.caption,
        color = color,
        modifier = Modifier
            .background(tint, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

@Composable
private fun CustomWaterDialog(onAdd: (Int) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add water") },
        text = {
            NumberField(text, { text = it }, label = "Amount", suffix = "ml", modifier = Modifier.fillMaxWidth())
        },
        confirmButton = {
            TextButton(
                enabled = (text.toIntOrNull() ?: 0) > 0,
                onClick = { text.toIntOrNull()?.let(onAdd) },
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
