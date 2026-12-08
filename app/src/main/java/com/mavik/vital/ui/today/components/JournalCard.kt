package com.mavik.vital.ui.today.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mavik.vital.ui.components.MetricCard
import com.mavik.vital.ui.components.PrimaryButton
import com.mavik.vital.ui.components.VitalSheet
import com.mavik.vital.ui.theme.LocalMetricColors
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.theme.VitalTypography

@Composable
fun JournalCard(
    journal: String?,
    onSave: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSheet by remember { mutableStateOf(false) }
    val color = LocalMetricColors.current.color(Metric.HABIT)
    val colors = LocalVitalColors.current
    val preview = journal?.trim().orEmpty()

    MetricCard(
        metric = Metric.HABIT,
        label = "Journal",
        modifier = modifier,
        icon = Icons.Outlined.EditNote,
        onClick = { showSheet = true },
    ) {
        Spacer(Modifier.height(10.dp))
        if (preview.isEmpty()) {
            Text(
                "Add a note",
                style = VitalTypography.label.copy(fontWeight = FontWeight.SemiBold),
                color = color,
                modifier = Modifier.padding(top = 4.dp),
            )
        } else {
            Text(
                preview,
                style = VitalTypography.journal,
                color = colors.ink,
                maxLines = 4,
            )
        }
    }

    if (showSheet) {
        var text by remember { mutableStateOf(journal.orEmpty()) }
        VitalSheet(title = "Journal", onDismiss = { showSheet = false }) {
            TextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth().height(180.dp),
                textStyle = VitalTypography.journal,
                placeholder = {
                    Text("How was the day?", style = VitalTypography.journal, color = colors.ink3)
                },
                shape = RoundedCornerShape(14.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = colors.surfaceSunken,
                    unfocusedContainerColor = colors.surfaceSunken,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = colors.primary,
                    focusedTextColor = colors.ink,
                    unfocusedTextColor = colors.ink,
                ),
            )
            Spacer(Modifier.height(20.dp))
            PrimaryButton("Save", onClick = {
                onSave(text.trim())
                showSheet = false
            })
        }
    }
}
