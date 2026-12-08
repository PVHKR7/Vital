package com.mavik.vital.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mavik.vital.data.AppContainer
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.VitalTypography
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun HistoryScreen(
    uid: String,
    container: AppContainer,
    onOpenDay: (String) -> Unit,
) {
    val viewModel: HistoryViewModel = viewModel(key = "history-$uid", factory = HistoryViewModel.factory(uid, container))
    val month by viewModel.month.collectAsState()
    val daysWithData by viewModel.daysWithData.collectAsState()
    val colors = LocalVitalColors.current
    val today = LocalDate.now()
    val canGoNext = month.isBefore(YearMonth.now())

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Text("History", style = VitalTypography.title, color = colors.ink)
        Spacer(Modifier.height(4.dp))
        Text("Tap a day to edit it.", style = VitalTypography.body, color = colors.ink2)
        Spacer(Modifier.height(20.dp))

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = viewModel::previousMonth) {
                Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous month", tint = colors.ink)
            }
            Text(
                month.month.getDisplayName(TextStyle.FULL, Locale.getDefault()) + " " + month.year,
                style = VitalTypography.heading,
                color = colors.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = viewModel::nextMonth, enabled = canGoNext) {
                Icon(
                    Icons.Outlined.ChevronRight,
                    contentDescription = "Next month",
                    tint = if (canGoNext) colors.ink else colors.ink3,
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        Row(Modifier.fillMaxWidth()) {
            DayOfWeek.entries.forEach { dow ->
                // Monday-first
                val day = DayOfWeek.MONDAY.plus(dow.ordinal.toLong())
                Text(
                    day.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    style = VitalTypography.caption,
                    color = colors.ink3,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        val first = month.atDay(1)
        val lead = (first.dayOfWeek.value + 6) % 7 // Mon=0 … Sun=6
        val daysInMonth = month.lengthOfMonth()
        val cells = lead + daysInMonth
        val rows = (cells + 6) / 7

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (row in 0 until rows) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (col in 0..6) {
                        val index = row * 7 + col
                        val dayNum = index - lead + 1
                        if (dayNum in 1..daysInMonth) {
                            val date = month.atDay(dayNum)
                            val key = date.toString()
                            val hasData = key in daysWithData
                            val isToday = date == today
                            val future = date.isAfter(today)
                            Box(
                                Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isToday) colors.primaryTint else colors.surface)
                                    .then(
                                        if (isToday) Modifier.border(1.dp, colors.primary, RoundedCornerShape(12.dp))
                                        else Modifier.border(1.dp, colors.hairline, RoundedCornerShape(12.dp)),
                                    )
                                    .clickable(enabled = !future) { onOpenDay(key) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        dayNum.toString(),
                                        style = VitalTypography.numberS,
                                        color = when {
                                            future -> colors.ink3
                                            isToday -> colors.primary
                                            else -> colors.ink
                                        },
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.SemiBold,
                                    )
                                    if (hasData) {
                                        Spacer(Modifier.height(2.dp))
                                        Box(
                                            Modifier
                                                .size(5.dp)
                                                .background(colors.primary, CircleShape),
                                        )
                                    }
                                }
                            }
                        } else {
                            Spacer(Modifier.weight(1f).aspectRatio(1f))
                        }
                    }
                }
            }
        }
    }
}
