package com.mavik.vital.ui.today.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.VitalTypography
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun DateHeader(
    dayKey: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onPickDate: () -> Unit,
) {
    val colors = LocalVitalColors.current
    val date = LocalDate.parse(dayKey)
    val today = LocalDate.now()
    val kicker = when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        today.plusDays(1) -> "Tomorrow"
        else -> if (date.isBefore(today)) "${ChronoUnit.DAYS.between(date, today)} days ago" else "Upcoming"
    }
    val title = date.format(DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.getDefault()))

    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(Modifier.weight(1f)) {
            Text(kicker, style = VitalTypography.label, color = colors.ink3)
            Text(
                title,
                style = VitalTypography.display.copy(letterSpacing = (-0.2).sp),
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            RoundIconButton(Icons.Outlined.ChevronLeft, "Previous day", onPrevious)
            if (date.isBefore(today)) RoundIconButton(Icons.Outlined.ChevronRight, "Next day", onNext)
            RoundIconButton(Icons.Outlined.CalendarToday, "Pick date", onPickDate)
        }
    }
}

@Composable
private fun RoundIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    val colors = LocalVitalColors.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.hairline),
        modifier = Modifier.size(40.dp),
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = colors.ink2,
            modifier = Modifier.padding(10.dp),
        )
    }
}
