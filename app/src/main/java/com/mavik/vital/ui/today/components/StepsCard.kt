package com.mavik.vital.ui.today.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mavik.vital.data.DefaultGoals
import com.mavik.vital.data.days.CountValue
import com.mavik.vital.ui.components.MetricCard
import com.mavik.vital.ui.components.NumberField
import com.mavik.vital.ui.components.ProgressBar
import com.mavik.vital.ui.theme.LocalMetricColors
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.theme.VitalTypography
import com.mavik.vital.ui.util.formatInt

@Composable
fun StepsCard(
    steps: CountValue?,
    onSave: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSheet by remember { mutableStateOf(false) }
    val color = LocalMetricColors.current.color(Metric.STEPS)

    MetricCard(metric = Metric.STEPS, label = "Steps", modifier = modifier, onClick = { showSheet = true }) {
        val count = steps?.count
        Column(Modifier.padding(top = 14.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = count?.let { formatInt(it) } ?: "—",
                    style = VitalTypography.numberL,
                    color = if (count == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                text = "of ${formatInt(DefaultGoals.STEPS)}",
                style = VitalTypography.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            ProgressBar(progress = (count ?: 0).toFloat() / DefaultGoals.STEPS, color = color)
            Spacer(Modifier.height(8.dp))
            Text("Manual", style = VitalTypography.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    if (showSheet) {
        StepsSheet(steps?.count, onSave, { showSheet = false })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StepsSheet(current: Int?, onSave: (Int) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(current?.toString() ?: "") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 32.dp)) {
            Text("Steps", style = VitalTypography.title, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(16.dp))
            NumberField(text, { text = it }, label = "Steps today", modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(20.dp))
            Button(
                enabled = text.toIntOrNull() != null,
                onClick = {
                    text.toIntOrNull()?.let(onSave)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("Save", style = VitalTypography.label)
            }
        }
    }
}
