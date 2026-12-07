package com.mavik.vital.ui.today.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mavik.vital.ui.theme.VitalTypography
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DateHeader(
    dayKey: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onPickDate: () -> Unit,
) {
    val date = LocalDate.parse(dayKey)
    val today = LocalDate.now()
    val kicker = when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        today.plusDays(1) -> "Tomorrow"
        else -> date.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault()))
    }
    val title = date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()))

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(Modifier.weight(1f)) {
            Text(kicker, style = VitalTypography.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(title, style = VitalTypography.display, color = MaterialTheme.colorScheme.onBackground)
        }
        IconButton(onClick = onPrevious) { Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous day") }
        IconButton(onClick = onNext) { Icon(Icons.Outlined.ChevronRight, contentDescription = "Next day") }
        IconButton(onClick = onPickDate) { Icon(Icons.Outlined.DateRange, contentDescription = "Pick date") }
    }
}
