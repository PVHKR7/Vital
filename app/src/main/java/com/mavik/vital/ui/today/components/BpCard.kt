package com.mavik.vital.ui.today.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.unit.dp
import com.mavik.vital.data.days.BpReading
import com.mavik.vital.data.days.average
import com.mavik.vital.domain.bp.categorizeBp
import com.mavik.vital.ui.components.BpCategoryChip
import com.mavik.vital.ui.components.MetricCard
import com.mavik.vital.ui.components.NumberField
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.theme.VitalTypography
import com.mavik.vital.ui.util.formatTime

@Composable
fun BpCard(
    morning: List<BpReading>,
    evening: List<BpReading>,
    onAddReading: (session: String, sys: Int, dia: Int, pulse: Int) -> Unit,
) {
    var showSheet by remember { mutableStateOf(false) }

    MetricCard(metric = Metric.BP, label = "Blood pressure", onClick = { showSheet = true }) {
        Row(Modifier.fillMaxWidth().padding(top = 14.dp)) {
            BpSessionView("Morning", morning, Modifier.weight(1f))
            VerticalDivider(
                modifier = Modifier.padding(horizontal = 14.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            BpSessionView("Evening", evening, Modifier.weight(1f))
        }
    }

    if (showSheet) {
        BpEntrySheet(onAddReading = onAddReading, onDismiss = { showSheet = false })
    }
}

@Composable
private fun BpSessionView(label: String, readings: List<BpReading>, modifier: Modifier = Modifier) {
    Column(modifier) {
        val time = formatTime(readings.lastOrNull()?.at)
        Text(
            text = if (time.isNotEmpty()) "$label · $time" else label,
            style = VitalTypography.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(2.dp))
        val avg = readings.average()
        if (avg == null) {
            Text("—", style = VitalTypography.numberL, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Add", style = VitalTypography.label, color = MaterialTheme.colorScheme.primary)
        } else {
            Text("${avg.sys}/${avg.dia}", style = VitalTypography.numberL, color = MaterialTheme.colorScheme.onBackground)
            Text(
                text = "Pulse ${avg.pulse} bpm · avg of ${readings.size}",
                style = VitalTypography.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            BpCategoryChip(categorizeBp(avg.sys, avg.dia))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BpEntrySheet(
    onAddReading: (session: String, sys: Int, dia: Int, pulse: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var session by remember { mutableStateOf("morning") }
    var sys by remember { mutableStateOf("") }
    var dia by remember { mutableStateOf("") }
    var pulse by remember { mutableStateOf("") }

    val valid = sys.toIntOrNull() != null && dia.toIntOrNull() != null && pulse.toIntOrNull() != null

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 32.dp)) {
            Text("Blood pressure", style = VitalTypography.title, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = session == "morning",
                    onClick = { session = "morning" },
                    label = { Text("Morning") },
                )
                FilterChip(
                    selected = session == "evening",
                    onClick = { session = "evening" },
                    label = { Text("Evening") },
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberField(sys, { sys = it }, label = "SYS", modifier = Modifier.weight(1f))
                NumberField(dia, { dia = it }, label = "DIA", modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            NumberField(
                pulse,
                { pulse = it },
                label = "Pulse",
                suffix = "bpm",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(20.dp))
            Button(
                enabled = valid,
                onClick = {
                    onAddReading(session, sys.toInt(), dia.toInt(), pulse.toInt())
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("Save reading", style = VitalTypography.label)
            }
        }
    }
}
