package com.mavik.vital.ui.insights

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mavik.vital.data.AppContainer
import com.mavik.vital.domain.insights.InsightRange
import com.mavik.vital.ui.components.SegmentedControl
import com.mavik.vital.ui.components.VitalTextButton
import com.mavik.vital.ui.theme.LocalMetricColors
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.theme.VitalTypography
import com.mavik.vital.ui.util.formatInt
import com.mavik.vital.ui.util.formatOneDecimal
import com.mavik.vital.ui.util.formatWater

@Composable
fun InsightsScreen(
    uid: String,
    container: AppContainer,
    onOpenBody: () -> Unit = {},
) {
    val viewModel: InsightsViewModel = viewModel(key = uid, factory = InsightsViewModel.factory(uid, container))
    val ui by viewModel.ui.collectAsState()
    val colors = LocalVitalColors.current
    val metrics = LocalMetricColors.current

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text("Insights", style = VitalTypography.title, color = colors.ink)
            Spacer(Modifier.height(12.dp))
            SegmentedControl(
                options = InsightRange.entries.map { it.label },
                selectedIndex = InsightRange.entries.indexOf(ui.range),
                onSelect = { viewModel.setRange(InsightRange.entries[it]) },
            )
        }

        item {
            ChartCard(
                title = "Morning weight",
                caption = avgCaption(
                    weekly = ui.weightWeeklyAvg?.let { "${formatOneDecimal(it)} kg / week" },
                    monthly = ui.weightMonthlyAvg?.let { "${formatOneDecimal(it)} kg / month" },
                ),
            ) {
                if (ui.weight.isEmpty()) EmptyChart()
                else VitalLineChart(
                    series = ui.weight,
                    lineColor = metrics.color(Metric.WEIGHT),
                    areaColor = metrics.tint(Metric.WEIGHT),
                    secondary = ui.weightMa,
                    secondaryColor = colors.ink2,
                )
            }
        }

        item {
            ChartCard(title = "Blood pressure", caption = "Sys · Dia · Pulse (session average)") {
                if (ui.bpSys.isEmpty()) EmptyChart()
                else VitalMultiLineChart(
                    lines = listOf(
                        metrics.color(Metric.BP) to ui.bpSys,
                        colors.ink2 to ui.bpDia,
                        metrics.tint(Metric.BP) to ui.bpPulse,
                    ),
                )
            }
        }

        item {
            ChartCard(
                title = "Steps",
                caption = ui.stepsWeeklyAvg?.let { "Weekly avg ${formatInt(it)}" },
            ) {
                if (ui.steps.isEmpty()) EmptyChart()
                else VitalBarChart(
                    series = ui.steps,
                    color = metrics.color(Metric.STEPS),
                    tint = metrics.tint(Metric.STEPS),
                    goal = ui.stepsGoal.toDouble(),
                )
            }
        }

        item {
            val (wAvg, wUnit) = ui.waterWeeklyAvg?.let { formatWater(it) } ?: (null to null)
            ChartCard(
                title = "Water",
                caption = wAvg?.let { "Weekly avg $it $wUnit" },
            ) {
                if (ui.water.isEmpty()) EmptyChart()
                else VitalBarChart(
                    series = ui.water,
                    color = metrics.color(Metric.WATER),
                    tint = metrics.tint(Metric.WATER),
                    goal = ui.waterGoal.toDouble(),
                )
            }
        }

        item {
            ChartCard(
                title = "Sleep",
                caption = ui.sleepWeeklyAvgHours?.let { "Weekly avg ${formatOneDecimal(it)} h" },
            ) {
                if (ui.sleepMinutes.isEmpty()) EmptyChart()
                else VitalLineChart(
                    series = ui.sleepMinutes.map { it.copy(value = it.value / 60.0) },
                    lineColor = metrics.color(Metric.SLEEP),
                    areaColor = metrics.tint(Metric.SLEEP),
                    secondary = ui.sleepQuality,
                    secondaryDashed = false,
                    secondaryColor = colors.ink2,
                )
            }
        }

        item {
            ChartCard(title = "Screen time") {
                if (ui.screen.isEmpty()) EmptyChart()
                else VitalLineChart(
                    series = ui.screen,
                    lineColor = metrics.color(Metric.SCREEN),
                    areaColor = metrics.tint(Metric.SCREEN),
                )
            }
        }

        item {
            ChartCard(title = "Mood · Energy · Stress") {
                if (ui.mood.isEmpty() && ui.energy.isEmpty() && ui.stress.isEmpty()) EmptyChart()
                else VitalMultiLineChart(
                    lines = listOf(
                        metrics.color(Metric.MOOD) to ui.mood,
                        colors.ink2 to ui.energy,
                        metrics.tint(Metric.MOOD) to ui.stress,
                    ),
                )
            }
        }

        item {
            ChartCard(title = "Workouts per week", caption = "Total minutes each week") {
                if (ui.workoutsPerWeek.isEmpty()) EmptyChart()
                else VitalBarChart(
                    series = ui.workoutsPerWeek,
                    color = metrics.color(Metric.WORKOUT),
                    tint = metrics.tint(Metric.WORKOUT),
                    goal = null,
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.hairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Streaks", style = VitalTypography.heading, color = colors.ink)
                    Spacer(Modifier.height(12.dp))
                    StreakLine("Steps goal", ui.stepsGoalStreak, ui.stepsGoalBest)
                    StreakLine("Water goal", ui.waterGoalStreak, ui.waterGoalBest)
                    if (ui.habitStreaks.isEmpty()) {
                        Text("Add habits on Today to track streaks.", style = VitalTypography.body, color = colors.ink2)
                    } else {
                        ui.habitStreaks.forEach { h ->
                            StreakLine(h.name, h.current, h.best)
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.hairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Body", style = VitalTypography.heading, color = colors.ink)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Check-in table, left/right balance and per-site trends.",
                        style = VitalTypography.body,
                        color = colors.ink2,
                    )
                    Spacer(Modifier.height(8.dp))
                    VitalTextButton("Open body", onClick = onOpenBody)
                }
            }
        }
    }
}

@Composable
private fun ChartCard(
    title: String,
    caption: String? = null,
    content: @Composable () -> Unit,
) {
    val colors = LocalVitalColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.hairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = VitalTypography.heading, color = colors.ink)
            if (!caption.isNullOrBlank()) {
                Text(caption, style = VitalTypography.caption, color = colors.ink3, modifier = Modifier.padding(top = 2.dp))
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun EmptyChart() {
    Text("No data in this range yet.", style = VitalTypography.body, color = LocalVitalColors.current.ink3)
}

@Composable
private fun StreakLine(name: String, current: Int, best: Int) {
    val colors = LocalVitalColors.current
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(name, style = VitalTypography.body, color = colors.ink)
        Text(
            if (current > 0) "$current days · best $best" else "best $best",
            style = VitalTypography.caption.copy(fontWeight = FontWeight.SemiBold),
            color = colors.ink2,
        )
    }
}

private fun avgCaption(weekly: String?, monthly: String?): String? {
    val parts = listOfNotNull(weekly, monthly)
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}
