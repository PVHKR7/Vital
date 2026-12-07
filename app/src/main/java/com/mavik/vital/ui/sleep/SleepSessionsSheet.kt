package com.mavik.vital.ui.sleep

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mavik.vital.data.sleep.SleepSession
import com.mavik.vital.domain.sleep.durationMinutes
import com.mavik.vital.ui.components.SecondaryButton
import com.mavik.vital.ui.components.VitalSheet
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.VitalTypography
import com.mavik.vital.ui.util.formatClock
import com.mavik.vital.ui.util.formatDuration
import com.mavik.vital.ui.util.formatShortDate
import java.time.LocalDate

/** Sessions that woke up on [date] (night + naps). Tap one to edit, or add a forgotten one. */
@Composable
fun SleepSessionsSheet(
    date: LocalDate,
    sessions: List<SleepSession>,
    totalMinutes: Long,
    onEdit: (SleepSession) -> Unit,
    onAdd: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalVitalColors.current
    VitalSheet(title = "Sleep · ${formatShortDate(date)}", onDismiss = onDismiss) {
        if (sessions.isEmpty()) {
            Text("Nothing logged for this day.", style = VitalTypography.body, color = colors.ink2)
        } else {
            Text("Total ${formatDuration(totalMinutes.toInt())}", style = VitalTypography.body, color = colors.ink2)
            Spacer(Modifier.height(8.dp))
            sessions.sortedBy { it.start }.forEachIndexed { index, session ->
                if (index > 0) HorizontalDivider(color = colors.hairline)
                SessionRow(session, onClick = { onEdit(session) })
            }
        }
        Spacer(Modifier.height(20.dp))
        SecondaryButton("Add a session", onClick = onAdd)
    }
}

@Composable
private fun SessionRow(session: SleepSession, onClick: () -> Unit) {
    val colors = LocalVitalColors.current
    val end = session.end ?: return
    val details = buildList {
        add(formatDuration(session.toSpan().durationMinutes().toInt()))
        session.quality?.let { add("Quality $it/5") }
        if (session.edited) add("edited")
    }.joinToString(" · ")

    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("${formatClock(session.start)} – ${formatClock(end)}", style = VitalTypography.numberS, color = colors.ink)
            Text(details, style = VitalTypography.caption, color = colors.ink3)
        }
        Icon(Icons.Outlined.Edit, contentDescription = "Edit", tint = colors.ink3, modifier = Modifier.size(18.dp))
    }
}
