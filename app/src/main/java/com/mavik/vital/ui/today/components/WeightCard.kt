package com.mavik.vital.ui.today.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mavik.vital.data.days.WeightValue
import com.mavik.vital.ui.components.MetricCard
import com.mavik.vital.ui.components.NumberField
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.theme.VitalTypography
import com.mavik.vital.ui.util.formatOneDecimal
import com.mavik.vital.ui.util.formatTime

@Composable
fun WeightCard(
    morning: WeightValue?,
    night: WeightValue?,
    onSaveMorning: (Double) -> Unit,
    onSaveNight: (Double) -> Unit,
) {
    var showSheet by remember { mutableStateOf(false) }

    MetricCard(metric = Metric.WEIGHT, label = "Weight", onClick = { showSheet = true }) {
        Row(Modifier.fillMaxWidth().padding(top = 14.dp)) {
            WeightValueView("Morning", morning, Modifier.weight(1f))
            VerticalDivider(
                modifier = Modifier.padding(horizontal = 14.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            WeightValueView("Night", night, Modifier.weight(1f))
        }
    }

    if (showSheet) {
        WeightSheet(
            morning = morning,
            night = night,
            onSaveMorning = onSaveMorning,
            onSaveNight = onSaveNight,
            onDismiss = { showSheet = false },
        )
    }
}

@Composable
private fun WeightValueView(label: String, value: WeightValue?, modifier: Modifier = Modifier) {
    Column(modifier) {
        val time = formatTime(value?.at)
        Text(
            text = if (time.isNotEmpty()) "$label · $time" else label,
            style = VitalTypography.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(2.dp))
        if (value != null) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(formatOneDecimal(value.kg), style = VitalTypography.numberL, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.width(4.dp))
                Text("kg", style = VitalTypography.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            Text("—", style = VitalTypography.numberL, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Add", style = VitalTypography.label, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeightSheet(
    morning: WeightValue?,
    night: WeightValue?,
    onSaveMorning: (Double) -> Unit,
    onSaveNight: (Double) -> Unit,
    onDismiss: () -> Unit,
) {
    var morningText by remember { mutableStateOf(morning?.kg?.let { formatOneDecimal(it) } ?: "") }
    var nightText by remember { mutableStateOf(night?.kg?.let { formatOneDecimal(it) } ?: "") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 32.dp)) {
            Text("Weight", style = VitalTypography.title, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(16.dp))
            NumberField(
                value = morningText,
                onValueChange = { morningText = it },
                label = "Morning",
                suffix = "kg",
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            NumberField(
                value = nightText,
                onValueChange = { nightText = it },
                label = "Night",
                suffix = "kg",
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    morningText.toDoubleOrNull()?.let(onSaveMorning)
                    nightText.toDoubleOrNull()?.let(onSaveNight)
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
