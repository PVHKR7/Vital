package com.mavik.vital.domain.export

import com.mavik.vital.data.days.BpReading
import com.mavik.vital.data.days.CountValue
import com.mavik.vital.data.days.DayData
import com.mavik.vital.data.days.FoodValue
import com.mavik.vital.data.days.WeightValue
import com.mavik.vital.data.sleep.SleepSession
import com.mavik.vital.data.workouts.Workout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class CsvExportTest {

    @Test
    fun emptyExportIsHeaderOnly() {
        val csv = flattenDaysToCsv(emptyList())
        val lines = csv.trim().lines()
        assertEquals(1, lines.size)
        assertTrue(lines[0].startsWith("date,"))
    }

    @Test
    fun flattensDayFields() {
        val day = DayData(
            date = "2026-12-07",
            morningWeight = WeightValue(72.4, null),
            nightWeight = WeightValue(73.0, null),
            morningBp = listOf(BpReading(118, 76, 64, null)),
            steps = CountValue(9450, "health_connect", null),
            waterTotalMl = 2750,
            mood = 4,
            energy = 3,
            stress = 2,
            food = FoodValue(4, 110),
            outdoorMinutes = 45,
            habits = mapOf("a" to true, "b" to false),
            medicines = mapOf("m1" to true),
            journal = "Felt good",
        )
        val csv = flattenDaysToCsv(listOf(day))
        val row = csv.trim().lines()[1]
        assertTrue(row.startsWith("2026-12-07,"))
        assertTrue(row.contains(",72.4,"))
        assertTrue(row.contains(",73,"))
        assertTrue(row.contains(",118,76,64,"))
        assertTrue(row.contains(",9450,health_connect,"))
        assertTrue(row.contains(",2750,"))
        assertTrue(row.contains(",4,3,2,"))
        assertTrue(row.contains(",4,110,"))
        assertTrue(row.contains(",45,"))
        assertTrue(row.contains(",1,")) // habits checked
        assertTrue(row.endsWith(",Felt good") || row.endsWith(",\"Felt good\""))
    }

    @Test
    fun includesSleepAndWorkoutsWithoutDayDoc() {
        val sleep = listOf(
            SleepSession(
                id = "s1",
                start = Instant.parse("2026-12-06T22:00:00Z"),
                end = Instant.parse("2026-12-07T06:00:00Z"),
                wakeDate = "2026-12-07",
                quality = 4,
                edited = false,
            ),
        )
        val workouts = listOf(
            Workout("w1", "2026-12-07", "Run", 35, 7, "", null),
            Workout("w2", "2026-12-07", "Walk", 20, 3, "", null),
        )
        val csv = flattenDaysToCsv(
            days = emptyList(),
            sleepByWakeDate = mapOf("2026-12-07" to sleep),
            workoutsByDate = mapOf("2026-12-07" to workouts),
        )
        val row = csv.trim().lines()[1]
        assertTrue(row.startsWith("2026-12-07,"))
        assertTrue(row.contains(",480,")) // 8h sleep
        assertTrue(row.contains(",4,")) // quality
        assertTrue(row.contains(",2,55,")) // 2 workouts, 55 min
    }

    @Test
    fun csvEscapeQuotesAndCommas() {
        assertEquals("plain", csvEscape("plain"))
        assertEquals("\"a,b\"", csvEscape("a,b"))
        assertEquals("\"say \"\"hi\"\"\"", csvEscape("say \"hi\""))
    }

    @Test
    fun journalWithCommaIsQuoted() {
        val day = DayData(date = "2026-12-08", journal = "Ran, then rested")
        val row = flattenDaysToCsv(listOf(day)).trim().lines()[1]
        assertTrue(row.endsWith(",\"Ran, then rested\""))
    }
}
