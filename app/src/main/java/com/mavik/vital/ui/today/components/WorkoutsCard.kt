package com.mavik.vital.ui.today.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mavik.vital.data.workouts.Workout
import com.mavik.vital.data.workouts.WorkoutTypes
import com.mavik.vital.ui.components.MetricCard
import com.mavik.vital.ui.components.MetricValue
import com.mavik.vital.ui.components.NumberField
import com.mavik.vital.ui.components.PrimaryButton
import com.mavik.vital.ui.components.SecondaryButton
import com.mavik.vital.ui.components.VitalSheet
import com.mavik.vital.ui.theme.LocalMetricColors
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.theme.VitalTypography
import com.mavik.vital.ui.util.formatDuration

@Composable
fun WorkoutsCard(
    workouts: List<Workout>,
    onAdd: (type: String, minutes: Int, effort: Int, note: String) -> Unit,
    onUpdate: (id: String, type: String, minutes: Int, effort: Int, note: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var sheet by remember { mutableStateOf<WorkoutSheetMode?>(null) }
    val totalMin = workouts.sumOf { it.minutes }
    val color = LocalMetricColors.current.color(Metric.WORKOUT)

    MetricCard(
        metric = Metric.WORKOUT,
        label = if (workouts.isEmpty()) "Workouts" else "Workouts · ${workouts.size}",
        modifier = modifier,
        onClick = { sheet = WorkoutSheetMode.List },
    ) {
        Spacer(Modifier.height(14.dp))
        if (workouts.isEmpty()) {
            Text("—", style = VitalTypography.numberL, color = LocalVitalColors.current.ink3)
            Text(
                "Add",
                style = VitalTypography.label.copy(fontWeight = FontWeight.SemiBold),
                color = color,
                modifier = Modifier.padding(top = 8.dp),
            )
        } else {
            MetricValue(formatDuration(totalMin), null)
            val first = workouts.first()
            Text(
                buildString {
                    append(first.type)
                    append(" · effort ")
                    append(first.effort)
                    if (workouts.size > 1) append(" · +${workouts.size - 1} more")
                },
                style = VitalTypography.caption,
                color = LocalVitalColors.current.ink3,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }

    when (val mode = sheet) {
        WorkoutSheetMode.List -> WorkoutListSheet(
            workouts = workouts,
            onAdd = { sheet = WorkoutSheetMode.Edit(null) },
            onEdit = { sheet = WorkoutSheetMode.Edit(it) },
            onDismiss = { sheet = null },
        )
        is WorkoutSheetMode.Edit -> WorkoutEditSheet(
            initial = mode.workout,
            onSave = { type, minutes, effort, note ->
                val existing = mode.workout
                if (existing == null) onAdd(type, minutes, effort, note)
                else onUpdate(existing.id, type, minutes, effort, note)
                sheet = null
            },
            onDismiss = { sheet = WorkoutSheetMode.List },
        )
        null -> Unit
    }
}

private sealed interface WorkoutSheetMode {
    data object List : WorkoutSheetMode
    data class Edit(val workout: Workout?) : WorkoutSheetMode
}

@Composable
private fun WorkoutListSheet(
    workouts: List<Workout>,
    onAdd: () -> Unit,
    onEdit: (Workout) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalVitalColors.current
    VitalSheet(title = "Workouts", onDismiss = onDismiss) {
        if (workouts.isEmpty()) {
            Text("No workouts logged.", style = VitalTypography.body, color = colors.ink2)
        } else {
            workouts.forEachIndexed { index, w ->
                if (index > 0) HorizontalDivider(color = colors.hairline)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onEdit(w) }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("${w.type} · ${formatDuration(w.minutes)}", style = VitalTypography.numberS, color = colors.ink)
                        Text("Effort ${w.effort}/10" + if (w.note.isNotBlank()) " · ${w.note}" else "", style = VitalTypography.caption, color = colors.ink3)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        SecondaryButton("Add workout", onClick = onAdd)
    }
}

@Composable
private fun WorkoutEditSheet(
    initial: Workout?,
    onSave: (type: String, minutes: Int, effort: Int, note: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalVitalColors.current
    var typeIndex by remember {
        mutableIntStateOf(
            WorkoutTypes.indexOf(initial?.type).takeIf { it >= 0 } ?: (WorkoutTypes.size - 1),
        )
    }
    var customType by remember {
        mutableStateOf(if (initial != null && initial.type !in WorkoutTypes) initial.type else "")
    }
    var minutes by remember { mutableStateOf(initial?.minutes?.toString().orEmpty()) }
    var effort by remember { mutableStateOf(initial?.effort?.toString() ?: "5") }
    var note by remember { mutableStateOf(initial?.note.orEmpty()) }
    val resolvedType = if (typeIndex == WorkoutTypes.lastIndex && customType.isNotBlank()) customType
    else WorkoutTypes[typeIndex]
    val minutesInt = minutes.toIntOrNull()
    val effortInt = effort.toIntOrNull()

    VitalSheet(title = if (initial == null) "Add workout" else "Edit workout", onDismiss = onDismiss) {
        Text("Type", style = VitalTypography.label, color = colors.ink2)
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(WorkoutTypes) { index, label ->
                val selected = index == typeIndex
                Surface(
                    onClick = { typeIndex = index },
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) colors.primary else colors.surfaceSunken,
                ) {
                    Text(
                        label,
                        style = VitalTypography.label.copy(fontWeight = FontWeight.SemiBold),
                        color = if (selected) colors.onPrimary else colors.ink2,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }
        if (typeIndex == WorkoutTypes.lastIndex) {
            Spacer(Modifier.height(12.dp))
            NumberField(customType, { customType = it }, label = "Custom type", modifier = Modifier.fillMaxWidth(), keyboardType = KeyboardType.Text)
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField(minutes, { minutes = it.filter(Char::isDigit) }, label = "Duration", suffix = "min", modifier = Modifier.weight(1f))
            NumberField(effort, { effort = it.filter(Char::isDigit).take(2) }, label = "Effort", suffix = "/10", modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        NumberField(note, { note = it }, label = "Note (optional)", modifier = Modifier.fillMaxWidth(), keyboardType = KeyboardType.Text)
        Spacer(Modifier.height(24.dp))
        PrimaryButton(
            text = "Save",
            enabled = minutesInt != null && minutesInt > 0 && effortInt != null && effortInt in 1..10,
            onClick = {
                onSave(resolvedType, minutesInt!!, effortInt!!, note)
            },
        )
    }
}
