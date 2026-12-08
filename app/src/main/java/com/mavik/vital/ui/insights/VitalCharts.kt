package com.mavik.vital.ui.insights

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mavik.vital.domain.insights.DatedValue
import com.mavik.vital.ui.theme.LocalVitalColors
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.columnSeries
import com.patrykandpatrick.vico.compose.cartesian.data.lineSeries
import com.patrykandpatrick.vico.compose.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal val ChartHeight = 200.dp

/**
 * Line chart per DESIGN.md §Charts: 2 dp metric line, tint area ~60 %, optional dashed
 * secondary series (moving average / goal), horizontal guides only.
 *
 * Scroll and zoom are off, and [animateIn] is false — otherwise Vico's default entrance /
 * pinch handling fights the parent vertical scroller (mid-page shake).
 */
@Composable
fun VitalLineChart(
    series: List<DatedValue>,
    lineColor: Color,
    areaColor: Color,
    modifier: Modifier = Modifier,
    secondary: List<DatedValue> = emptyList(),
    secondaryDashed: Boolean = true,
    secondaryColor: Color = LocalVitalColors.current.ink2,
) {
    val producer = remember { CartesianChartModelProducer() }
    val origin = series.firstOrNull()?.date ?: LocalDate.now()

    LaunchedEffect(series, secondary) {
        if (series.isEmpty()) {
            producer.runTransaction { }
            return@LaunchedEffect
        }
        val x = series.map { ChronoUnit.DAYS.between(origin, it.date).toDouble() }
        val y = series.map { it.value }
        producer.runTransaction {
            lineSeries {
                series(x, y)
                if (secondary.isNotEmpty()) {
                    val sx = secondary.map { ChronoUnit.DAYS.between(origin, it.date).toDouble() }
                    val sy = secondary.map { it.value }
                    series(sx, sy)
                }
            }
        }
    }

    val line = LineCartesianLayer.rememberLine(
        fill = LineCartesianLayer.LineFill.single(Fill(lineColor)),
        areaFill = LineCartesianLayer.AreaFill.single(Fill(areaColor.copy(alpha = 0.6f))),
        stroke = LineCartesianLayer.LineStroke.Continuous(thickness = 2.dp),
    )
    val dashed = LineCartesianLayer.rememberLine(
        fill = LineCartesianLayer.LineFill.single(Fill(secondaryColor)),
        areaFill = null,
        stroke = if (secondaryDashed) {
            LineCartesianLayer.LineStroke.Dashed(thickness = 1.5.dp)
        } else {
            LineCartesianLayer.LineStroke.Continuous(thickness = 1.5.dp)
        },
    )

    CartesianChartHost(
        chart = rememberCartesianChart(
            rememberLineCartesianLayer(
                lineProvider = LineCartesianLayer.LineProvider.series(
                    if (secondary.isEmpty()) listOf(line) else listOf(line, dashed),
                ),
            ),
            startAxis = VerticalAxis.rememberStart(),
            bottomAxis = HorizontalAxis.rememberBottom(),
        ),
        modelProducer = producer,
        modifier = modifier.fillMaxWidth().height(ChartHeight),
        scrollState = rememberVicoScrollState(scrollEnabled = false),
        zoomState = rememberVicoZoomState(zoomEnabled = false),
        animateIn = false,
    )
}

/** Multi-line chart (e.g. BP sys + dia + pulse). */
@Composable
fun VitalMultiLineChart(
    lines: List<Pair<Color, List<DatedValue>>>,
    modifier: Modifier = Modifier,
) {
    val producer = remember { CartesianChartModelProducer() }
    val origin = lines.firstOrNull()?.second?.firstOrNull()?.date ?: LocalDate.now()

    LaunchedEffect(lines) {
        val nonEmpty = lines.filter { it.second.isNotEmpty() }
        if (nonEmpty.isEmpty()) {
            producer.runTransaction { }
            return@LaunchedEffect
        }
        producer.runTransaction {
            lineSeries {
                nonEmpty.forEach { (_, series) ->
                    val x = series.map { ChronoUnit.DAYS.between(origin, it.date).toDouble() }
                    val y = series.map { it.value }
                    series(x, y)
                }
            }
        }
    }

    val rememberedLines = lines.map { (color, _) ->
        LineCartesianLayer.rememberLine(
            fill = LineCartesianLayer.LineFill.single(Fill(color)),
            areaFill = null,
            stroke = LineCartesianLayer.LineStroke.Continuous(thickness = 2.dp),
        )
    }

    CartesianChartHost(
        chart = rememberCartesianChart(
            rememberLineCartesianLayer(
                lineProvider = LineCartesianLayer.LineProvider.series(rememberedLines),
            ),
            startAxis = VerticalAxis.rememberStart(),
            bottomAxis = HorizontalAxis.rememberBottom(),
        ),
        modelProducer = producer,
        modifier = modifier.fillMaxWidth().height(ChartHeight),
        scrollState = rememberVicoScrollState(scrollEnabled = false),
        zoomState = rememberVicoZoomState(zoomEnabled = false),
        animateIn = false,
    )
}

/**
 * Bar chart: metric colour columns; days below [goal] use tint when a custom provider
 * is available. Single colour for M6 keeps the chart honest and readable.
 */
@Composable
fun VitalBarChart(
    series: List<DatedValue>,
    color: Color,
    tint: Color,
    goal: Double?,
    modifier: Modifier = Modifier,
) {
    val producer = remember { CartesianChartModelProducer() }
    val origin = series.firstOrNull()?.date ?: LocalDate.now()

    LaunchedEffect(series) {
        if (series.isEmpty()) {
            producer.runTransaction { }
            return@LaunchedEffect
        }
        val x = series.map { ChronoUnit.DAYS.between(origin, it.date).toDouble() }
        val y = series.map { it.value }
        producer.runTransaction {
            columnSeries { series(x, y) }
        }
    }

    CartesianChartHost(
        chart = rememberCartesianChart(
            rememberColumnCartesianLayer(
                columnProvider = ColumnCartesianLayer.ColumnProvider.series(
                    rememberLineComponent(
                        fill = Fill(color),
                        thickness = 8.dp,
                        shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp),
                    ),
                ),
            ),
            startAxis = VerticalAxis.rememberStart(),
            bottomAxis = HorizontalAxis.rememberBottom(),
        ),
        modelProducer = producer,
        modifier = modifier.fillMaxWidth().height(ChartHeight),
        scrollState = rememberVicoScrollState(scrollEnabled = false),
        zoomState = rememberVicoZoomState(zoomEnabled = false),
        animateIn = false,
    )
    // Per-bar tint for below-goal days needs a custom ColumnProvider; deferred past M6.
    @Suppress("UNUSED_VARIABLE")
    val unused = goal to tint
}
