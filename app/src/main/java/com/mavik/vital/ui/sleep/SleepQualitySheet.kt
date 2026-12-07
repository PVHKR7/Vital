package com.mavik.vital.ui.sleep

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mavik.vital.data.sleep.SleepSession
import com.mavik.vital.domain.sleep.MAX_NORMAL_SLEEP_MINUTES
import com.mavik.vital.domain.sleep.durationMinutes
import com.mavik.vital.ui.components.PrimaryButton
import com.mavik.vital.ui.components.ScaleSelector
import com.mavik.vital.ui.components.SleepQualityWords
import com.mavik.vital.ui.components.VitalSheet
import com.mavik.vital.ui.components.VitalTextButton
import com.mavik.vital.ui.theme.LocalMetricColors
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.theme.VitalTypography
import com.mavik.vital.ui.util.formatClock
import com.mavik.vital.ui.util.formatDuration

/** Asked when the sleep toggle goes off. Dismissing counts as skip; quality stays editable later. */
@Composable
fun SleepQualitySheet(
    session: SleepSession,
    onRate: (Int) -> Unit,
    onSkip: () -> Unit,
    onEditTimes: () -> Unit,
) {
    val colors = LocalVitalColors.current
    var quality by rememberSaveable(session.id) { mutableStateOf(session.quality) }
    val minutes = session.toSpan().durationMinutes()
    val range = "${formatClock(session.start)} – ${session.end?.let(::formatClock) ?: "now"}"

    VitalSheet(title = "How did you sleep?", onDismiss = onSkip) {
        Text("${formatDuration(minutes.toInt())} · $range", style = VitalTypography.body, color = colors.ink2)
        if (minutes > MAX_NORMAL_SLEEP_MINUTES) {
            Spacer(Modifier.height(8.dp))
            Text(
                "That's longer than 16 h. Forgot to switch it off? You can fix the times.",
                style = VitalTypography.label,
                color = LocalMetricColors.current.color(Metric.BP),
            )
        }
        Spacer(Modifier.height(20.dp))
        ScaleSelector(
            value = quality,
            onValueChange = { quality = it },
            metric = Metric.SLEEP,
            words = SleepQualityWords,
        )
        Spacer(Modifier.height(24.dp))
        PrimaryButton("Save", onClick = { quality?.let(onRate) }, enabled = quality != null)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            VitalTextButton("Edit times", onClick = onEditTimes)
            VitalTextButton("Skip", onClick = onSkip, color = colors.ink2)
        }
    }
}
