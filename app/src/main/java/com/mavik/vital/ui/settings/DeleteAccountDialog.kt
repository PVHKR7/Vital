package com.mavik.vital.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mavik.vital.ui.theme.BpCrisisFill
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.VitalTypography

private const val CONFIRM_WORD = "DELETE"

/** Two-step confirmation for permanently deleting the account and all data. */
@Composable
fun DeleteAccountDialog(
    deleting: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalVitalColors.current
    var typed by remember { mutableStateOf("") }
    val ready = typed.trim() == CONFIRM_WORD

    AlertDialog(
        onDismissRequest = { if (!deleting) onDismiss() },
        containerColor = colors.surface,
        title = { Text("Delete account and data?", style = VitalTypography.heading, color = colors.ink) },
        text = {
            Column {
                Text(
                    "This permanently deletes everything Vital stores about you: all your daily entries, " +
                        "sleep, workouts, habits, body measurements and saved analyses from the server, " +
                        "plus the progress photos and settings on this phone, and your Vital account. " +
                        "It cannot be undone. Export your data first if you want a copy.",
                    style = VitalTypography.body,
                    color = colors.ink2,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "You'll be asked to choose your Google account again to confirm it's you.",
                    style = VitalTypography.caption,
                    color = colors.ink2,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = typed,
                    onValueChange = { typed = it },
                    enabled = !deleting,
                    singleLine = true,
                    label = { Text("Type $CONFIRM_WORD to confirm") },
                )
                if (deleting) {
                    Spacer(Modifier.height(16.dp))
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = ready && !deleting) {
                Text("Delete everything", color = if (ready && !deleting) BpCrisisFill else colors.ink3)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !deleting) { Text("Cancel", color = colors.ink) }
        },
    )
}
