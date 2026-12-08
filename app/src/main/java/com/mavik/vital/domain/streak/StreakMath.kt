package com.mavik.vital.domain.streak

import java.time.LocalDate

/**
 * Habit / medicine / goal streaks from a set of checked local dates.
 * Pure — unit-tested. No hard deletes: archived items keep their history valid.
 */

/**
 * Consecutive days ending on [asOf] that are in [checkedDates].
 * If [asOf] itself is not checked, the current streak is 0.
 */
fun currentStreak(checkedDates: Set<LocalDate>, asOf: LocalDate): Int {
    if (asOf !in checkedDates) return 0
    var streak = 0
    var day = asOf
    while (day in checkedDates) {
        streak++
        day = day.minusDays(1)
    }
    return streak
}

/** Longest consecutive run anywhere in [checkedDates]. Empty → 0. */
fun bestStreak(checkedDates: Set<LocalDate>): Int {
    if (checkedDates.isEmpty()) return 0
    val sorted = checkedDates.sorted()
    var best = 1
    var run = 1
    for (i in 1 until sorted.size) {
        if (sorted[i] == sorted[i - 1].plusDays(1)) {
            run++
            if (run > best) best = run
        } else {
            run = 1
        }
    }
    return best
}

/** Dates on which [itemId] was checked, from day docs keyed by yyyy-MM-dd. */
fun checkedDatesFor(
    itemId: String,
    days: Map<String, Map<String, Boolean>>,
): Set<LocalDate> = buildSet {
    for ((dayKey, checks) in days) {
        if (checks[itemId] == true) add(LocalDate.parse(dayKey))
    }
}
