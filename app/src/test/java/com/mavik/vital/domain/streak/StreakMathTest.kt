package com.mavik.vital.domain.streak

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StreakMathTest {

    private val d = LocalDate.of(2026, 12, 8)

    @Test
    fun currentStreakZeroWhenTodayUnchecked() {
        val checked = setOf(d.minusDays(1), d.minusDays(2))
        assertEquals(0, currentStreak(checked, d))
    }

    @Test
    fun currentStreakCountsBackFromToday() {
        val checked = setOf(d, d.minusDays(1), d.minusDays(2), d.minusDays(5))
        assertEquals(3, currentStreak(checked, d))
    }

    @Test
    fun currentStreakSingleDay() {
        assertEquals(1, currentStreak(setOf(d), d))
    }

    @Test
    fun currentStreakEmpty() {
        assertEquals(0, currentStreak(emptySet(), d))
    }

    @Test
    fun bestStreakFindsLongestRun() {
        val checked = setOf(
            d.minusDays(10), d.minusDays(9), d.minusDays(8), // 3
            d.minusDays(5), // 1
            d.minusDays(2), d.minusDays(1), d, d.plusDays(1), d.plusDays(2), // 5
        )
        assertEquals(5, bestStreak(checked))
    }

    @Test
    fun bestStreakEmptyIsZero() {
        assertEquals(0, bestStreak(emptySet()))
    }

    @Test
    fun bestStreakSingleIsOne() {
        assertEquals(1, bestStreak(setOf(d)))
    }

    @Test
    fun checkedDatesForReadsTrueOnly() {
        val days = mapOf(
            "2026-12-06" to mapOf("h1" to true, "h2" to false),
            "2026-12-07" to mapOf("h1" to true),
            "2026-12-08" to mapOf("h2" to true),
        )
        assertEquals(
            setOf(LocalDate.parse("2026-12-06"), LocalDate.parse("2026-12-07")),
            checkedDatesFor("h1", days),
        )
        assertEquals(setOf(LocalDate.parse("2026-12-08")), checkedDatesFor("h2", days))
        assertEquals(emptySet<LocalDate>(), checkedDatesFor("missing", days))
    }

    @Test
    fun gapBreaksCurrentButNotBestElsewhere() {
        val checked = (0L..4L).map { d.minusDays(it + 10) }.toSet() + setOf(d)
        assertEquals(1, currentStreak(checked, d))
        assertEquals(5, bestStreak(checked))
    }
}
