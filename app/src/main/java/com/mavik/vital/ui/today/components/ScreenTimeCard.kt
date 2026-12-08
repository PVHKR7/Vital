package com.mavik.vital.ui.today.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mavik.vital.data.DefaultGoals
import com.mavik.vital.data.days.MinutesValue
import com.mavik.vital.ui.components.MetricCard
import com.mavik.vital.ui.components.NumberField
import com.mavik.vital.ui.components.PrimaryButton
import com.mavik.vital.ui.components.SecondaryButton
import com.mavik.vital.ui.components.VitalSheet
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.theme.VitalTypography
import com.mavik.vital.ui.today.ScreenTimeAccess
import com.mavik.vital.ui.util.formatDuration

@Composable
fun ScreenTimeCard(
    screenTime: MinutesValue?,
    access: ScreenTimeAccess,
    onSave: (Int) -> Unit,
    onRequestUsageAccess: () -> Unit,
    modifier: Modifier = Modifier,
    goalMinutes: Int = DefaultGoals.SCREEN_TIME_MINUTES,
) {
    var showSheet by remember { mutableStateOf(false) }

    MetricCard(
        metric = Metric.SCREEN,
        label = "Screen time",
        modifier = modifier,
        onClick = { showSheet = true },
        showChevron = false,
    ) {
        val minutes = screenTime?.minutes
        GoalCardBody(
            metric = Metric.SCREEN,
            value = minutes?.let { formatDuration(it) },
            goalCaption = "limit ${formatDuration(goalMinutes)}",
            progress = (minutes ?: 0).toFloat() / goalMinutes.coerceAtLeast(1),
            source = screenTime?.source,
            updatedAt = screenTime?.updatedAt,
        )
    }

    if (showSheet) {
        ScreenTimeSheet(
            current = screenTime?.minutes,
            access = access,
            onSave = onSave,
            onRequestUsageAccess = onRequestUsageAccess,
            onDismiss = { showSheet = false },
        )
    }
}

@Composable
private fun ScreenTimeSheet(
    current: Int?,
    access: ScreenTimeAccess,
    onSave: (Int) -> Unit,
    onRequestUsageAccess: () -> Unit,
    onDismiss: () -> Unit,
) {
    var hours by remember { mutableStateOf(current?.let { (it / 60).toString() } ?: "") }
    var mins by remember { mutableStateOf(current?.let { (it % 60).toString() } ?: "") }
    val total = if (hours.isBlank() && mins.isBlank()) null
    else (hours.toIntOrNull() ?: 0) * 60 + (mins.toIntOrNull() ?: 0)
    val colors = LocalVitalColors.current

    VitalSheet(title = "Screen time", onDismiss = onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField(hours, { hours = it.filter(Char::isDigit) }, label = "Hours", suffix = "h", modifier = Modifier.weight(1f))
            NumberField(mins, { mins = it.filter(Char::isDigit) }, label = "Minutes", suffix = "m", modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        if (!access.hasPermission) {
            Text(
                "Or read today's phone screen time. Vital needs Usage Access — find Vital in the list and turn it on.",
                style = VitalTypography.label,
                color = colors.ink2,
            )
            Spacer(Modifier.height(8.dp))
            SecondaryButton("Grant usage access", onClick = {
                onRequestUsageAccess()
                onDismiss()
            })
        } else {
            Text(
                "Syncing from Usage Access when available. Saving here switches to a manual value.",
                style = VitalTypography.label,
                color = colors.ink2,
            )
        }
        Spacer(Modifier.height(20.dp))
        PrimaryButton(
            text = "Save",
            enabled = total != null,
            onClick = {
                total?.let(onSave)
                onDismiss()
            },
        )
    }
}
