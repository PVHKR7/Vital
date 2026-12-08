package com.mavik.vital.domain.body

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Values under this (cm) are treated as measurement noise for display ("–"). */
const val STABLE_CHANGE_CM = 0.5

/** Prompt "Double-check this one?" when |new − previous| exceeds this. */
const val DOUBLE_CHECK_THRESHOLD_CM = 2.0

/** Change in cm: current − baseline. Null when either value is missing. */
fun siteChangeCm(current: Double?, baseline: Double?): Double? {
    if (current == null || baseline == null) return null
    return current - baseline
}

/**
 * DESIGN.md Body table: "↓ 1.5 cm", "↑ 0.4 cm", "– 0.2 cm" (under 0.5 cm = "–").
 * Returns null when there is no comparable value.
 */
fun formatChangeCm(delta: Double?): String? {
    if (delta == null) return null
    if (abs(delta) < STABLE_CHANGE_CM) return "– ${formatOneDecimal(abs(delta))} cm"
    val arrow = if (delta < 0) "↓" else "↑"
    return "$arrow ${formatOneDecimal(abs(delta))} cm"
}

/** Right − left (positive means right is larger). */
fun leftRightDiffCm(left: Double?, right: Double?): Double? {
    if (left == null || right == null) return null
    return right - left
}

fun formatLeftRightDiff(diff: Double?): String? {
    if (diff == null) return null
    if (abs(diff) < STABLE_CHANGE_CM) return "L/R even"
    return if (diff > 0) {
        "R +${formatOneDecimal(diff)} cm"
    } else {
        "L +${formatOneDecimal(abs(diff))} cm"
    }
}

fun needsDoubleCheck(newValue: Double, previous: Double?): Boolean =
    previous != null && abs(newValue - previous) > DOUBLE_CHECK_THRESHOLD_CM

/** Sum of all recorded sites ("total inches"-style number, in cm). */
fun totalSitesCm(sites: Map<String, Double>): Double =
    BodySite.ALL.mapNotNull { sites[it.key] }.sum()

fun tummyToHeightRatio(tummyCm: Double?, heightCm: Int?): Double? {
    if (tummyCm == null || heightCm == null || heightCm <= 0) return null
    return tummyCm / heightCm.toDouble()
}

/**
 * Mean of morning weights whose dates fall in [checkInDate − 3, checkInDate + 3] (7-day window).
 */
fun morningWeight7DayAverage(
    checkInDate: LocalDate,
    morningWeightsByDate: Map<LocalDate, Double>,
): Double? {
    val window = (-3L..3L).mapNotNull { offset ->
        morningWeightsByDate[checkInDate.plusDays(offset)]
    }
    return window.takeIf { it.isNotEmpty() }?.average()
}

data class DatedSites(
    val date: LocalDate,
    val sites: Map<String, Double>,
)

/**
 * Among check-ins strictly before [current], pick the one closest to
 * current.date − [daysAgo] (≈90-day comparison).
 */
fun nearestCheckInDaysAgo(
    earlier: List<DatedSites>,
    currentDate: LocalDate,
    daysAgo: Int = 90,
): DatedSites? {
    if (earlier.isEmpty()) return null
    val target = currentDate.minusDays(daysAgo.toLong())
    return earlier.minByOrNull { abs(ChronoUnit.DAYS.between(it.date, target)) }
}

sealed interface CheckInDueStatus {
    data object FirstDue : CheckInDueStatus
    data object DueToday : CheckInDueStatus
    data class InDays(val days: Int) : CheckInDueStatus
    data class Overdue(val days: Int) : CheckInDueStatus

    /** True only when a new check-in should be started (not during the waiting period). */
    val isDue: Boolean
        get() = this is FirstDue || this is DueToday || this is Overdue
}

/**
 * Next check-in status from the latest completed date and interval (15 or 30).
 * [today] is the device's local calendar day.
 */
fun checkInDueStatus(
    lastCheckIn: LocalDate?,
    intervalDays: Int,
    today: LocalDate = LocalDate.now(),
): CheckInDueStatus {
    if (lastCheckIn == null) return CheckInDueStatus.FirstDue
    val interval = if (intervalDays == 30) 30 else 15
    val due = lastCheckIn.plusDays(interval.toLong())
    return when {
        today.isEqual(due) -> CheckInDueStatus.DueToday
        today.isAfter(due) -> CheckInDueStatus.Overdue(
            ChronoUnit.DAYS.between(due, today).toInt().coerceAtLeast(1),
        )
        else -> CheckInDueStatus.InDays(
            ChronoUnit.DAYS.between(today, due).toInt().coerceAtLeast(1),
        )
    }
}

fun dueDateAfter(lastCheckIn: LocalDate, intervalDays: Int): LocalDate {
    val interval = if (intervalDays == 30) 30 else 15
    return lastCheckIn.plusDays(interval.toLong())
}

fun formatOneDecimal(value: Double): String {
    val rounded = (value * 10.0).roundToInt() / 10.0
    return if (rounded == rounded.toLong().toDouble()) {
        rounded.toLong().toString()
    } else {
        String.format(Locale.US, "%.1f", rounded)
    }
}

/** Progress caption for the guided flow among 13 sites (e.g. "4 of 13", "4–5 of 13"). */
fun checkInProgressLabel(stepIndex: Int): String {
    val step = CheckInSteps.getOrNull(stepIndex) ?: return "1 of 13"
    val before = CheckInSteps.take(stepIndex).sumOf { it.sites.size }
    val start = before + 1
    val end = before + step.sites.size
    return if (step.isPaired) "$start–$end of 13" else "$start of 13"
}
