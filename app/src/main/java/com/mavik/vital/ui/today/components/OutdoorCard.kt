package com.mavik.vital.ui.today.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mavik.vital.ui.components.CardCaption
import com.mavik.vital.ui.components.MetricCard
import com.mavik.vital.ui.components.MetricValue
import com.mavik.vital.ui.components.NumberField
import com.mavik.vital.ui.components.PrimaryButton
import com.mavik.vital.ui.components.ProgressBar
import com.mavik.vital.ui.components.VitalSheet
import com.mavik.vital.ui.theme.LocalMetricColors
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.theme.VitalTypography
import com.mavik.vital.ui.util.formatDuration

@Composable
fun OutdoorCard(
    minutes: Int?,
    onSave: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSheet by remember { mutableStateOf(false) }
    val color = LocalMetricColors.current.color(Metric.WORKOUT)

    MetricCard(
        metric = Metric.WORKOUT,
        label = "Outdoor",
        modifier = modifier,
        icon = Icons.Outlined.WbSunny,
        onClick = { showSheet = true },
        showChevron = false,
    ) {
        Spacer(Modifier.height(14.dp))
        if (minutes == null) {
            Text("—", style = VitalTypography.numberL, color = LocalVitalColors.current.ink3)
        } else {
            MetricValue(formatDuration(minutes), null)
        }
        CardCaption("sunlight / outside")
        Spacer(Modifier.height(12.dp))
        ProgressBar(progress = ((minutes ?: 0).toFloat() / 60f).coerceAtMost(1f), color = color)
        if (minutes == null) {
            Text(
                "Add",
                style = VitalTypography.label.copy(fontWeight = FontWeight.SemiBold),
                color = color,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }

    if (showSheet) {
        var text by remember { mutableStateOf(minutes?.toString().orEmpty()) }
        VitalSheet(title = "Outdoor time", onDismiss = { showSheet = false }) {
            NumberField(
                value = text,
                onValueChange = { text = it.filter(Char::isDigit) },
                label = "Minutes outside",
                suffix = "min",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(20.dp))
            PrimaryButton(
                text = "Save",
                enabled = text.toIntOrNull() != null,
                onClick = {
                    text.toIntOrNull()?.let(onSave)
                    showSheet = false
                },
            )
        }
    }
}
