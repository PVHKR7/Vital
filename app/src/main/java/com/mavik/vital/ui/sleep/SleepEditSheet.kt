package com.mavik.vital.ui.sleep

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mavik.vital.domain.sleep.SleepCheck
import com.mavik.vital.domain.sleep.checkSleep
import com.mavik.vital.domain.sleep.wakeDateFor
import com.mavik.vital.ui.components.DateTimeField
import com.mavik.vital.ui.components.PrimaryButton
import com.mavik.vital.ui.components.ScaleSelector
import com.mavik.vital.ui.components.SleepQualityWords
import com.mavik.vital.ui.components.VitalSheet
import com.mavik.vital.ui.theme.LocalMetricColors
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.theme.VitalTypography
import com.mavik.vital.ui.util.formatDuration
import com.mavik.vital.ui.util.formatShortDate
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/**
 * Manual start/end for a finished session (edit or add). End must be after start and
 * not in the future; more than 16 h shows a warning and needs "Save anyway".
 */
@Composable
fun SleepEditSheet(
    title: String,
    initialStart: Instant,
    initialEnd: Instant,
    initialQuality: Int?,
    onSave: (start: Instant, end: Instant, quality: Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalVitalColors.current
    val warn = LocalMetricColors.current.color(Metric.BP)
    var start by rememberSaveable { mutableStateOf(initialStart) }
    var end by rememberSaveable { mutableStateOf(initialEnd) }
    var quality by rememberSaveable { mutableStateOf(initialQuality) }
    val check = checkSleep(start, end)

    VitalSheet(title = title, onDismiss = onDismiss) {
        DateTimeField("Fell asleep", start, onValueChange = { start = it })
        Spacer(Modifier.height(16.dp))
        DateTimeField("Woke up", end, onValueChange = { end = it })
        Spacer(Modifier.height(10.dp))

        val (message, color) = when (check) {
            SleepCheck.Ok -> summary(start, end) to colors.ink2
            is SleepCheck.LongerThanUsual ->
                "That's ${formatDuration(check.minutes.toInt())}, longer than 16 h. Save anyway if it's right." to warn
            SleepCheck.EndNotAfterStart -> "Wake-up time must be after falling asleep." to warn
            SleepCheck.EndInFuture -> "Wake-up time can't be in the future." to warn
        }
        Text(message, style = VitalTypography.label, color = color)

        Spacer(Modifier.height(20.dp))
        Text("Quality", style = VitalTypography.label, color = colors.ink2)
        Spacer(Modifier.height(6.dp))
        ScaleSelector(quality, onValueChange = { quality = it }, metric = Metric.SLEEP, words = SleepQualityWords)

        Spacer(Modifier.height(24.dp))
        PrimaryButton(
            text = if (check is SleepCheck.LongerThanUsual) "Save anyway" else "Save",
            onClick = { onSave(start, end, quality) },
            enabled = check is SleepCheck.Ok || check is SleepCheck.LongerThanUsual,
        )
    }
}

private fun summary(start: Instant, end: Instant): String {
    val minutes = Duration.between(start, end).toMinutes().toInt()
    val day = formatShortDate(wakeDateFor(end, ZoneId.systemDefault()))
    return "${formatDuration(minutes)} · counts toward $day"
}
