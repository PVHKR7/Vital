package com.mavik.vital.ui.components

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.VitalTypography
import com.mavik.vital.ui.util.formatClock
import com.mavik.vital.ui.util.formatShortDate
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

/** Label plus two sunken pills (date, time); each opens its picker. Local time zone. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateTimeField(
    label: String,
    value: Instant,
    onValueChange: (Instant) -> Unit,
    modifier: Modifier = Modifier,
) {
    val zone = ZoneId.systemDefault()
    val local = value.atZone(zone)
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }

    Column(modifier) {
        Text(label, style = VitalTypography.label, color = LocalVitalColors.current.ink2)
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(formatShortDate(local.toLocalDate()), Modifier.weight(1.4f)) { pickDate = true }
            Pill(formatClock(value), Modifier.weight(1f)) { pickTime = true }
        }
    }

    if (pickDate) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = local.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        onValueChange(date.atTime(local.toLocalTime()).atZone(zone).toInstant())
                    }
                    pickDate = false
                }) { Text("OK", style = VitalTypography.label) }
            },
            dismissButton = { TextButton(onClick = { pickDate = false }) { Text("Cancel", style = VitalTypography.label) } },
        ) { DatePicker(state = state) }
    }

    if (pickTime) {
        val state = rememberTimePickerState(
            initialHour = local.hour,
            initialMinute = local.minute,
            is24Hour = DateFormat.is24HourFormat(LocalContext.current),
        )
        AlertDialog(
            onDismissRequest = { pickTime = false },
            containerColor = LocalVitalColors.current.surface,
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    val date: LocalDate = local.toLocalDate()
                    onValueChange(date.atTime(LocalTime.of(state.hour, state.minute)).atZone(zone).toInstant())
                    pickTime = false
                }) { Text("OK", style = VitalTypography.label) }
            },
            dismissButton = { TextButton(onClick = { pickTime = false }) { Text("Cancel", style = VitalTypography.label) } },
        )
    }
}

@Composable
private fun Pill(text: String, modifier: Modifier, onClick: () -> Unit) {
    val colors = LocalVitalColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceSunken,
        modifier = modifier.height(52.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(text, style = VitalTypography.numberS, color = colors.ink)
        }
    }
}
