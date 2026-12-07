package com.mavik.vital.domain.sleep

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** A sleep session reduced to what the day maths needs. `end == null` means in progress. */
data class SleepSpan(
    val start: Instant,
    val end: Instant?,
    val quality: Int? = null,
)

const val MAX_NORMAL_SLEEP_MINUTES = 16 * 60L

/** Sleep counts toward the local calendar day you wake up on. */
fun wakeDateFor(end: Instant, zone: ZoneId): LocalDate = end.atZone(zone).toLocalDate()

fun SleepSpan.durationMinutes(now: Instant = Instant.now()): Long =
    Duration.between(start, end ?: now).toMinutes().coerceAtLeast(0)

/** Finished sessions that woke up on [date]. Open sessions never count. */
fun List<SleepSpan>.forWakeDate(date: LocalDate, zone: ZoneId): List<SleepSpan> =
    filter { it.end != null && wakeDateFor(it.end, zone) == date }

/** Day total = sum of all finished sessions (night + naps) that woke up on [date]. */
fun List<SleepSpan>.totalMinutesFor(date: LocalDate, zone: ZoneId): Long =
    forWakeDate(date, zone).sumOf { it.durationMinutes() }

/** The day's main sleep is its longest session; sleep quality belongs to it. */
fun List<SleepSpan>.mainSessionFor(date: LocalDate, zone: ZoneId): SleepSpan? =
    forWakeDate(date, zone).maxByOrNull { it.durationMinutes() }

sealed interface SleepCheck {
    data object Ok : SleepCheck
    data object EndNotAfterStart : SleepCheck
    data object EndInFuture : SleepCheck
    /** Allowed with an explicit override (e.g. a forgotten toggle the user wants to keep). */
    data class LongerThanUsual(val minutes: Long) : SleepCheck
}

fun checkSleep(start: Instant, end: Instant, now: Instant = Instant.now()): SleepCheck {
    if (!end.isAfter(start)) return SleepCheck.EndNotAfterStart
    if (end.isAfter(now.plusSeconds(60))) return SleepCheck.EndInFuture
    val minutes = Duration.between(start, end).toMinutes()
    return if (minutes > MAX_NORMAL_SLEEP_MINUTES) SleepCheck.LongerThanUsual(minutes) else SleepCheck.Ok
}
