package com.mavik.vital.ui.body

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mavik.vital.data.photos.PhotoPose
import com.mavik.vital.data.photos.PhotoStore
import com.mavik.vital.ui.components.SegmentedControl
import com.mavik.vital.ui.components.VitalTextButton
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.VitalTypography

@Composable
fun ComparePhotosCard(
    photoStore: PhotoStore,
    dates: List<String>,
    onDelete: (date: String, pose: PhotoPose) -> Unit,
) {
    val colors = LocalVitalColors.current
    if (dates.size < 2) {
        Column(Modifier.padding(16.dp)) {
            Text("Compare photos", style = VitalTypography.heading, color = colors.ink)
            Spacer(Modifier.height(6.dp))
            Text(
                "Add progress photos on two check-ins to compare.",
                style = VitalTypography.body,
                color = colors.ink2,
            )
        }
        return
    }

    var leftDate by remember(dates) { mutableStateOf(dates[dates.lastIndex - 1]) }
    var rightDate by remember(dates) { mutableStateOf(dates.last()) }
    var deleteTarget by remember { mutableStateOf<Pair<String, PhotoPose>?>(null) }

    Column(Modifier.padding(16.dp)) {
        Text("Compare photos", style = VitalTypography.heading, color = colors.ink)
        Spacer(Modifier.height(8.dp))
        Text("Earlier", style = VitalTypography.caption, color = colors.ink3)
        DatePickerRow(dates = dates, selected = leftDate, onSelect = { leftDate = it })
        Spacer(Modifier.height(8.dp))
        Text("Later", style = VitalTypography.caption, color = colors.ink3)
        DatePickerRow(dates = dates, selected = rightDate, onSelect = { rightDate = it })
        Spacer(Modifier.height(16.dp))

        PhotoPose.entries.forEach { pose ->
            Text(pose.label, style = VitalTypography.caption, color = colors.ink2)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    ProgressPhotoFrame(
                        file = photoStore.file(leftDate, pose).takeIf { it.isFile },
                        contentDescription = "${pose.label} $leftDate",
                        modifier = Modifier.fillMaxWidth().height(160.dp),
                    )
                    Text(leftDate, style = VitalTypography.caption, color = colors.ink3)
                    if (photoStore.exists(leftDate, pose)) {
                        VitalTextButton("Delete", onClick = { deleteTarget = leftDate to pose }, color = colors.ink2)
                    }
                }
                Column(Modifier.weight(1f)) {
                    ProgressPhotoFrame(
                        file = photoStore.file(rightDate, pose).takeIf { it.isFile },
                        contentDescription = "${pose.label} $rightDate",
                        modifier = Modifier.fillMaxWidth().height(160.dp),
                    )
                    Text(rightDate, style = VitalTypography.caption, color = colors.ink3)
                    if (photoStore.exists(rightDate, pose)) {
                        VitalTextButton("Delete", onClick = { deleteTarget = rightDate to pose }, color = colors.ink2)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }

    deleteTarget?.let { (date, pose) ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete photo?", style = VitalTypography.heading, color = colors.ink) },
            text = {
                Text(
                    "Delete ${pose.label.lowercase()} photo from $date? It cannot be recovered.",
                    style = VitalTypography.body,
                    color = colors.ink2,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(date, pose)
                    deleteTarget = null
                }) { Text("Delete", color = colors.primary) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel", color = colors.ink2) }
            },
            containerColor = colors.surface,
        )
    }
}

@Composable
private fun DatePickerRow(
    dates: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    // Compact: show up to 4 recent as segmented when few; otherwise text buttons.
    val shown = if (dates.size <= 4) dates else dates.takeLast(4)
    val index = shown.indexOf(selected).coerceAtLeast(0)
    SegmentedControl(
        options = shown,
        selectedIndex = index,
        onSelect = { onSelect(shown[it]) },
    )
}
