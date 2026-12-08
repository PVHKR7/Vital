package com.mavik.vital.domain.insights

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

enum class InsightRange(val label: String, val dayCount: Long?) {
    D7("7D", 7),
    D30("30D", 30),
    D90("90D", 90),
    Y1("1Y", 365),
    ALL("All", null),
}

/** Inclusive start date for [range] ending on [end] (usually today). */
fun rangeStart(range: InsightRange, end: LocalDate, earliest: LocalDate? = null): LocalDate {
    val counted = range.dayCount?.let { end.minusDays(it - 1) }
    return when {
        counted == null && earliest != null -> earliest
        counted == null -> end.minusYears(5)
        earliest != null && counted.isBefore(earliest) -> earliest
        else -> counted
    }
}

data class DatedValue(val date: LocalDate, val value: Double)

/** Simple moving average over [window] points that have values, aligned to each date in [series]. */
fun movingAverage(series: List<DatedValue>, window: Int): List<DatedValue> {
    if (window <= 1 || series.isEmpty()) return series
    val byDate = series.associate { it.date to it.value }
    val dates = series.map { it.date }
    return dates.map { date ->
        val slice = (0 until window).mapNotNull { offset ->
            byDate[date.minusDays(offset.toLong())]
        }
        DatedValue(date, slice.average())
    }
}

fun averageOf(values: List<Double>): Double? =
    values.takeIf { it.isNotEmpty() }?.average()

fun averageInt(values: List<Int>): Int? =
    values.takeIf { it.isNotEmpty() }?.average()?.roundToInt()

/** Groups daily values into calendar weeks (Mon–Sun) and averages each week. */
fun weeklyAverages(series: List<DatedValue>): List<DatedValue> {
    if (series.isEmpty()) return emptyList()
    return series
        .groupBy { it.date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
        .map { (weekStart, points) -> DatedValue(weekStart, points.map { it.value }.average()) }
        .sortedBy { it.date }
}

/** Groups daily values into calendar months and averages each month (date = 1st). */
fun monthlyAverages(series: List<DatedValue>): List<DatedValue> {
    if (series.isEmpty()) return emptyList()
    return series
        .groupBy { it.date.withDayOfMonth(1) }
        .map { (monthStart, points) -> DatedValue(monthStart, points.map { it.value }.average()) }
        .sortedBy { it.date }
}

/** Sums values per calendar week (Mon start) — for workout minutes. */
fun weeklySums(series: List<DatedValue>): List<DatedValue> {
    if (series.isEmpty()) return emptyList()
    return series
        .groupBy { it.date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
        .map { (weekStart, points) -> DatedValue(weekStart, points.sumOf { it.value }) }
        .sortedBy { it.date }
}
