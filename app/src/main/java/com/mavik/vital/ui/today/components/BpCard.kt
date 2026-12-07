package com.mavik.vital.ui.today.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mavik.vital.data.days.BpReading
import com.mavik.vital.data.days.average
import com.mavik.vital.domain.bp.BpCategory
import com.mavik.vital.domain.bp.categorizeBp
import com.mavik.vital.ui.components.BpCategoryChip
import com.mavik.vital.ui.components.CardCaption
import com.mavik.vital.ui.components.EmptyValue
import com.mavik.vital.ui.components.MetricCard
import com.mavik.vital.ui.components.MetricValue
import com.mavik.vital.ui.components.NumberField
import com.mavik.vital.ui.components.PrimaryButton
import com.mavik.vital.ui.components.SegmentedControl
import com.mavik.vital.ui.components.VitalSheet
import com.mavik.vital.ui.theme.LocalMetricColors
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.theme.VitalTypography
import com.mavik.vital.ui.util.formatTime
import java.time.LocalTime

private const val MAX_READINGS = 3
private val SESSIONS = listOf("morning", "evening")

@Composable
fun BpCard(
    morning: List<BpReading>,
    evening: List<BpReading>,
    onAddReading: (session: String, sys: Int, dia: Int, pulse: Int) -> Unit,
) {
    var showSheet by remember { mutableStateOf(false) }
    val categories = listOf(morning, evening).mapNotNull { it.average()?.let { a -> categorizeBp(a.sys, a.dia) } }

    MetricCard(metric = Metric.BP, label = "Blood pressure", onClick = { showSheet = true }) {
        SplitRow(
            left = { BpSessionView("Morning", morning) },
            right = { BpSessionView("Evening", evening) },
        )
        if (BpCategory.CRISIS in categories) {
            Text(
                "Very high reading. If you feel unwell, seek medical help now.",
                style = VitalTypography.label,
                color = LocalMetricColors.current.color(Metric.BP),
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }

    if (showSheet) {
        BpEntrySheet(
            morningCount = morning.size,
            eveningCount = evening.size,
            onAddReading = onAddReading,
            onDismiss = { showSheet = false },
        )
    }
}

@Composable
private fun BpSessionView(label: String, readings: List<BpReading>) {
    Column {
        val time = formatTime(readings.lastOrNull()?.at)
        CardCaption(if (time.isNotEmpty()) "$label · $time" else label)
        Spacer(Modifier.height(2.dp))
        val avg = readings.average()
        if (avg == null) {
            EmptyValue(Metric.BP, style = SplitNumberStyle)
        } else {
            MetricValue("${avg.sys}/${avg.dia}", "mmHg", style = SplitNumberStyle)
            val avgNote = if (readings.size > 1) " · avg of ${readings.size}" else ""
            CardCaption("Pulse ${avg.pulse} bpm$avgNote", modifier = Modifier.padding(top = 2.dp))
            Spacer(Modifier.height(8.dp))
            BpCategoryChip(categorizeBp(avg.sys, avg.dia))
        }
    }
}

@Composable
private fun BpEntrySheet(
    morningCount: Int,
    eveningCount: Int,
    onAddReading: (session: String, sys: Int, dia: Int, pulse: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var sessionIndex by remember { mutableIntStateOf(if (LocalTime.now().hour < 15) 0 else 1) }
    var sys by remember { mutableStateOf("") }
    var dia by remember { mutableStateOf("") }
    var pulse by remember { mutableStateOf("") }

    val count = if (sessionIndex == 0) morningCount else eveningCount
    val full = count >= MAX_READINGS
    val valid = sys.toIntOrNull() != null && dia.toIntOrNull() != null && pulse.toIntOrNull() != null

    VitalSheet(title = "Blood pressure", onDismiss = onDismiss) {
        SegmentedControl(
            options = listOf("Morning", "Evening"),
            selectedIndex = sessionIndex,
            onSelect = { sessionIndex = it },
        )
        Spacer(Modifier.height(8.dp))
        CardCaption(
            if (full) "This session already has $MAX_READINGS readings."
            else "Reading ${count + 1} of up to $MAX_READINGS · time is stamped when you save",
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField(sys, { sys = it }, label = "SYS", suffix = "mmHg", modifier = Modifier.weight(1f))
            NumberField(dia, { dia = it }, label = "DIA", suffix = "mmHg", modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        NumberField(pulse, { pulse = it }, label = "Pulse", suffix = "bpm", modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(20.dp))
        PrimaryButton(
            text = "Save reading",
            enabled = valid && !full,
            onClick = {
                onAddReading(SESSIONS[sessionIndex], sys.toInt(), dia.toInt(), pulse.toInt())
                onDismiss()
            },
        )
    }
}
