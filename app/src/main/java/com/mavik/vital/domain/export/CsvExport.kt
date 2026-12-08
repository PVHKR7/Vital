package com.mavik.vital.domain.export

import com.mavik.vital.data.days.DayData
import com.mavik.vital.data.days.average
import com.mavik.vital.data.sleep.SleepSession
import com.mavik.vital.data.workouts.Workout
import com.mavik.vital.domain.sleep.durationMinutes

/**
 * Flattens day docs (+ sleep totals and workout aggregates for that date) into CSV.
 * Pure — unit-tested. One row per calendar day that has any data.
 */
fun flattenDaysToCsv(
    days: List<DayData>,
    sleepByWakeDate: Map<String, List<SleepSession>> = emptyMap(),
    workoutsByDate: Map<String, List<Workout>> = emptyMap(),
): String {
    val header = listOf(
        "date",
        "morning_weight_kg",
        "night_weight_kg",
        "morning_bp_sys",
        "morning_bp_dia",
        "morning_bp_pulse",
        "evening_bp_sys",
        "evening_bp_dia",
        "evening_bp_pulse",
        "steps",
        "steps_source",
        "water_ml",
        "screen_minutes",
        "screen_source",
        "mood",
        "energy",
        "stress",
        "food_clean_score",
        "food_protein_g",
        "outdoor_minutes",
        "sleep_minutes",
        "sleep_quality",
        "workout_count",
        "workout_minutes",
        "habits_checked",
        "medicines_checked",
        "journal",
    )
    val dayKeys = buildSet {
        addAll(days.map { it.date })
        addAll(sleepByWakeDate.keys)
        addAll(workoutsByDate.keys)
    }.sorted()

    val byDate = days.associateBy { it.date }
    val rows = dayKeys.map { key ->
        val day = byDate[key]
        val sleep = sleepByWakeDate[key].orEmpty()
        val workouts = workoutsByDate[key].orEmpty()
        val morningBp = day?.morningBp?.average()
        val eveningBp = day?.eveningBp?.average()
        val sleepMinutes = sleep
            .filter { it.end != null }
            .sumOf { it.toSpan().durationMinutes() }
        val mainQuality = sleep
            .filter { it.end != null }
            .maxByOrNull { it.toSpan().durationMinutes() }
            ?.quality
        listOf(
            key,
            day?.morningWeight?.kg?.toCsv().orEmpty(),
            day?.nightWeight?.kg?.toCsv().orEmpty(),
            morningBp?.sys?.toString().orEmpty(),
            morningBp?.dia?.toString().orEmpty(),
            morningBp?.pulse?.toString().orEmpty(),
            eveningBp?.sys?.toString().orEmpty(),
            eveningBp?.dia?.toString().orEmpty(),
            eveningBp?.pulse?.toString().orEmpty(),
            day?.steps?.count?.toString().orEmpty(),
            day?.steps?.source.orEmpty(),
            day?.waterTotalMl?.takeIf { it > 0 }?.toString().orEmpty(),
            day?.screenTime?.minutes?.toString().orEmpty(),
            day?.screenTime?.source.orEmpty(),
            day?.mood?.toString().orEmpty(),
            day?.energy?.toString().orEmpty(),
            day?.stress?.toString().orEmpty(),
            day?.food?.cleanScore?.toString().orEmpty(),
            day?.food?.proteinG?.toString().orEmpty(),
            day?.outdoorMinutes?.toString().orEmpty(),
            sleepMinutes.takeIf { it > 0 }?.toString().orEmpty(),
            mainQuality?.toString().orEmpty(),
            workouts.size.takeIf { it > 0 }?.toString().orEmpty(),
            workouts.sumOf { it.minutes }.takeIf { it > 0 }?.toString().orEmpty(),
            day?.habits?.count { it.value }?.takeIf { it > 0 }?.toString().orEmpty(),
            day?.medicines?.count { it.value }?.takeIf { it > 0 }?.toString().orEmpty(),
            day?.journal.orEmpty(),
        ).joinToString(",") { csvEscape(it) }
    }

    return buildString {
        appendLine(header.joinToString(","))
        rows.forEach { appendLine(it) }
    }
}

private fun Double.toCsv(): String =
    if (this == toLong().toDouble()) toLong().toString() else toString()

/** RFC-style CSV escape: quote when needed; double internal quotes. */
fun csvEscape(value: String): String {
    val needsQuote = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
    if (!needsQuote) return value
    return "\"" + value.replace("\"", "\"\"") + "\""
}
