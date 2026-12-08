package com.mavik.vital.ui.today.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mavik.vital.domain.body.CheckInDueStatus
import com.mavik.vital.ui.components.MetricCard
import com.mavik.vital.ui.theme.LocalMetricColors
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.theme.VitalTypography

@Composable
fun CheckInCard(
    status: CheckInDueStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = LocalMetricColors.current.color(Metric.WEIGHT)
    val colors = LocalVitalColors.current
    val (title, detail) = when (status) {
        CheckInDueStatus.FirstDue -> "Body check-in due today" to "Start your first tape-measure check-in"
        CheckInDueStatus.DueToday -> "Body check-in due today" to "Take your measurements this morning"
        is CheckInDueStatus.Overdue ->
            "Body check-in due" to "Overdue by ${status.days} day${if (status.days == 1) "" else "s"}"
        is CheckInDueStatus.InDays ->
            "Next check-in in ${status.days} day${if (status.days == 1) "" else "s"}" to
                "Tap to check in early if you like"
    }

    MetricCard(
        metric = Metric.WEIGHT,
        label = "Body check-in",
        modifier = modifier,
        icon = Icons.Outlined.Straighten,
        onClick = onClick,
    ) {
        Spacer(Modifier.height(10.dp))
        Text(title, style = VitalTypography.heading, color = colors.ink)
        Spacer(Modifier.height(4.dp))
        Text(detail, style = VitalTypography.body, color = colors.ink2)
        Spacer(Modifier.height(8.dp))
        Text(
            if (status is CheckInDueStatus.InDays) "Check in" else "Start check-in",
            style = VitalTypography.label.copy(fontWeight = FontWeight.SemiBold),
            color = color,
        )
    }
}
