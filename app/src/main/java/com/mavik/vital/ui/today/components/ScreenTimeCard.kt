package com.mavik.vital.ui.today.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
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
import com.mavik.vital.ui.components.VitalSheet
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.util.formatDuration

@Composable
fun ScreenTimeCard(
    screenTime: MinutesValue?,
    onSave: (Int) -> Unit,
    modifier: Modifier = Modifier,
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
            goalCaption = "limit ${formatDuration(DefaultGoals.SCREEN_TIME_MINUTES)}",
            progress = (minutes ?: 0).toFloat() / DefaultGoals.SCREEN_TIME_MINUTES,
            source = screenTime?.source,
            updatedAt = screenTime?.updatedAt,
        )
    }

    if (showSheet) {
        ScreenTimeSheet(screenTime?.minutes, onSave) { showSheet = false }
    }
}

@Composable
private fun ScreenTimeSheet(current: Int?, onSave: (Int) -> Unit, onDismiss: () -> Unit) {
    var hours by remember { mutableStateOf(current?.let { (it / 60).toString() } ?: "") }
    var mins by remember { mutableStateOf(current?.let { (it % 60).toString() } ?: "") }
    val total = if (hours.isBlank() && mins.isBlank()) null
    else (hours.toIntOrNull() ?: 0) * 60 + (mins.toIntOrNull() ?: 0)

    VitalSheet(title = "Screen time", onDismiss = onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField(hours, { hours = it.filter(Char::isDigit) }, label = "Hours", suffix = "h", modifier = Modifier.weight(1f))
            NumberField(mins, { mins = it.filter(Char::isDigit) }, label = "Minutes", suffix = "m", modifier = Modifier.weight(1f))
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
