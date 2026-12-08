package com.mavik.vital.ui.today.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mavik.vital.data.checklist.TrackedItem
import com.mavik.vital.ui.components.ChecklistRow
import com.mavik.vital.ui.components.MetricCard
import com.mavik.vital.ui.components.NumberField
import com.mavik.vital.ui.components.PrimaryButton
import com.mavik.vital.ui.components.SecondaryButton
import com.mavik.vital.ui.components.VitalSheet
import com.mavik.vital.ui.components.VitalTextButton
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.theme.VitalTypography

@Composable
fun HabitsCard(
    items: List<TrackedItem>,
    checked: Map<String, Boolean>,
    streaks: Map<String, Int>,
    onToggle: (id: String, checked: Boolean) -> Unit,
    onAdd: (name: String) -> Unit,
    onArchive: (id: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    ChecklistCard(
        title = "Habits",
        emptyHint = "Add a habit to track",
        icon = Icons.Outlined.CheckCircle,
        items = items,
        checked = checked,
        streaks = streaks,
        onToggle = onToggle,
        onAdd = onAdd,
        onArchive = onArchive,
        modifier = modifier,
    )
}

@Composable
fun MedicinesCard(
    items: List<TrackedItem>,
    checked: Map<String, Boolean>,
    streaks: Map<String, Int>,
    onToggle: (id: String, checked: Boolean) -> Unit,
    onAdd: (name: String) -> Unit,
    onArchive: (id: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    ChecklistCard(
        title = "Medicines",
        emptyHint = "Add a medicine or supplement",
        icon = Icons.Outlined.Medication,
        items = items,
        checked = checked,
        streaks = streaks,
        onToggle = onToggle,
        onAdd = onAdd,
        onArchive = onArchive,
        modifier = modifier,
    )
}

@Composable
private fun ChecklistCard(
    title: String,
    emptyHint: String,
    icon: ImageVector,
    items: List<TrackedItem>,
    checked: Map<String, Boolean>,
    streaks: Map<String, Int>,
    onToggle: (id: String, checked: Boolean) -> Unit,
    onAdd: (name: String) -> Unit,
    onArchive: (id: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSheet by remember { mutableStateOf(false) }
    val done = items.count { checked[it.id] == true }
    val label = if (items.isEmpty()) title else "$title · $done of ${items.size}"

    MetricCard(
        metric = Metric.HABIT,
        label = label,
        modifier = modifier,
        icon = icon,
        onClick = { showSheet = true },
    ) {
        Spacer(Modifier.height(6.dp))
        if (items.isEmpty()) {
            Text(
                emptyHint,
                style = VitalTypography.label.copy(fontWeight = FontWeight.SemiBold),
                color = LocalVitalColors.current.ink3,
                modifier = Modifier.padding(top = 8.dp),
            )
        } else {
            items.take(5).forEach { item ->
                val isOn = checked[item.id] == true
                val streak = streaks[item.id] ?: 0
                ChecklistRow(
                    name = item.name,
                    checked = isOn,
                    streakLabel = if (isOn && streak > 0) "$streak days" else "—",
                    onToggle = { onToggle(item.id, !isOn) },
                )
            }
            if (items.size > 5) {
                Text(
                    "+${items.size - 5} more",
                    style = VitalTypography.caption,
                    color = LocalVitalColors.current.ink3,
                )
            }
        }
    }

    if (showSheet) {
        ChecklistSheet(
            title = title,
            items = items,
            checked = checked,
            streaks = streaks,
            onToggle = onToggle,
            onAdd = onAdd,
            onArchive = onArchive,
            onDismiss = { showSheet = false },
        )
    }
}

@Composable
private fun ChecklistSheet(
    title: String,
    items: List<TrackedItem>,
    checked: Map<String, Boolean>,
    streaks: Map<String, Int>,
    onToggle: (id: String, checked: Boolean) -> Unit,
    onAdd: (name: String) -> Unit,
    onArchive: (id: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var adding by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var archiveTarget by remember { mutableStateOf<TrackedItem?>(null) }
    val colors = LocalVitalColors.current

    VitalSheet(title = title, onDismiss = onDismiss) {
        if (items.isEmpty()) {
            Text("Nothing here yet.", style = VitalTypography.body, color = colors.ink2)
        } else {
            items.forEach { item ->
                val isOn = checked[item.id] == true
                val streak = streaks[item.id] ?: 0
                ChecklistRow(
                    name = item.name,
                    checked = isOn,
                    streakLabel = if (isOn && streak > 0) "$streak days" else "—",
                    onToggle = { onToggle(item.id, !isOn) },
                    onLongClick = { archiveTarget = item },
                )
            }
            Text("Long-press a row to archive it.", style = VitalTypography.caption, color = colors.ink3)
        }
        Spacer(Modifier.height(12.dp))
        if (adding) {
            NumberField(
                value = newName,
                onValueChange = { newName = it },
                label = "Name",
                modifier = Modifier.fillMaxWidth(),
                keyboardType = KeyboardType.Text,
            )
            Spacer(Modifier.height(12.dp))
            PrimaryButton(
                text = "Add",
                enabled = newName.trim().isNotEmpty(),
                onClick = {
                    onAdd(newName.trim())
                    newName = ""
                    adding = false
                },
            )
            VitalTextButton("Cancel", onClick = { adding = false; newName = "" }, color = colors.ink2)
        } else {
            SecondaryButton("Add ${title.trimEnd('s').lowercase()}", onClick = { adding = true })
        }
    }

    archiveTarget?.let { item ->
        AlertDialog(
            onDismissRequest = { archiveTarget = null },
            containerColor = colors.surface,
            title = { Text("Archive ${item.name}?", style = VitalTypography.heading, color = colors.ink) },
            text = {
                Text(
                    "It won't show on Today anymore, but past checkmarks stay in your history.",
                    style = VitalTypography.body,
                    color = colors.ink2,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onArchive(item.id)
                    archiveTarget = null
                }) { Text("Archive", style = VitalTypography.label, color = colors.primary) }
            },
            dismissButton = {
                TextButton(onClick = { archiveTarget = null }) {
                    Text("Cancel", style = VitalTypography.label, color = colors.ink2)
                }
            },
        )
    }
}
