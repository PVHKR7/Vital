package com.mavik.vital.ui.today.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mavik.vital.ui.theme.LocalMetricColors
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.theme.VitalTypography
import com.mavik.vital.ui.util.formatClock
import com.mavik.vital.ui.util.formatDuration
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant

/**
 * Sleep toggle card. Awake: surface card with the selected day's total. Sleeping:
 * sleep-active fill with a live elapsed time. The switch only shows for today.
 */
@Composable
fun SleepCard(
    sleepingSince: Instant?,
    totalMinutes: Long,
    sessionCount: Int,
    quality: Int?,
    isToday: Boolean,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalVitalColors.current
    val dusk = LocalMetricColors.current.color(Metric.SLEEP)
    val duskTint = LocalMetricColors.current.tint(Metric.SLEEP)
    val sleeping = sleepingSince != null
    val fg = if (sleeping) colors.onSleepActive else colors.ink

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = if (sleeping) colors.sleepActive else colors.surface,
        border = if (sleeping) null else BorderStroke(1.dp, colors.hairline),
    ) {
        Row(
            Modifier
                .heightIn(min = 72.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(32.dp)
                    .background(if (sleeping) fg.copy(alpha = 0.14f) else duskTint, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Bedtime, null, tint = if (sleeping) fg else dusk, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                when {
                    sleepingSince != null -> {
                        val elapsed by produceState(Duration.between(sleepingSince, Instant.now()), sleepingSince) {
                            while (true) {
                                value = Duration.between(sleepingSince, Instant.now())
                                delay(30_000)
                            }
                        }
                        Text("Sleeping since ${formatClock(sleepingSince)}", style = VitalTypography.label, color = fg.copy(alpha = 0.8f))
                        Text(formatDuration(elapsed.toMinutes().coerceAtLeast(0).toInt()), style = VitalTypography.numberS, color = fg)
                    }
                    totalMinutes > 0 -> {
                        val label = if (isToday) "Last night" else "Sleep"
                        val naps = if (sessionCount > 1) " · $sessionCount sessions" else ""
                        Text(label + naps, style = VitalTypography.label, color = colors.ink2)
                        Text(formatDuration(totalMinutes.toInt()), style = VitalTypography.numberS, color = fg)
                    }
                    else -> Text(
                        if (isToday) "Going to sleep?" else "No sleep logged",
                        style = VitalTypography.heading,
                        color = if (isToday) fg else colors.ink2,
                    )
                }
            }
            if (!sleeping && quality != null) {
                Text(
                    "Quality $quality/5",
                    style = VitalTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = dusk,
                    modifier = Modifier
                        .padding(end = 10.dp)
                        .background(duskTint, RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            if (isToday || sleeping) {
                Switch(
                    checked = sleeping,
                    onCheckedChange = onToggle,
                    modifier = Modifier.semantics { contentDescription = if (sleeping) "I'm awake" else "Going to sleep" },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = fg,
                        checkedTrackColor = fg.copy(alpha = 0.28f),
                        checkedBorderColor = Color.Transparent,
                        uncheckedThumbColor = colors.ink3,
                        uncheckedTrackColor = colors.surfaceSunken,
                        uncheckedBorderColor = colors.hairline,
                    ),
                )
            }
        }
    }
}
