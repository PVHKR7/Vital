package com.mavik.vital.domain.insights

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class InsightMathTest {

    private val end = LocalDate.of(2026, 12, 8)

    @Test
    fun rangeStartCountsInclusiveDays() {
        assertEquals(LocalDate.of(2026, 12, 2), rangeStart(InsightRange.D7, end))
        assertEquals(end.minusDays(29), rangeStart(InsightRange.D30, end))
    }

    @Test
    fun rangeStartAllUsesEarliest() {
        val earliest = LocalDate.of(2026, 1, 1)
        assertEquals(earliest, rangeStart(InsightRange.ALL, end, earliest))
    }

    @Test
    fun movingAverageWindow() {
        val series = (0L until 5).map { DatedValue(end.minusDays(4 - it), (it + 1).toDouble()) }
        // dates: d-4=1, d-3=2, d-2=3, d-1=4, d=5; window 3 at end = (3+4+5)/3 = 4
        val ma = movingAverage(series, 3)
        assertEquals(4.0, ma.last().value, 1e-9)
        // at index 1 (value 2): dates end-3 and before within window: 1 and 2 → avg 1.5
        assertEquals(1.5, ma[1].value, 1e-9)
    }

    @Test
    fun averageOfEmptyIsNull() {
        assertNull(averageOf(emptyList()))
        assertEquals(3.0, averageOf(listOf(2.0, 4.0))!!, 1e-9)
    }

    @Test
    fun weeklySumsGroupByMonday() {
        // Wed Dec 2 + Thu Dec 3 2026 → week starting Mon Nov 30
        val series = listOf(
            DatedValue(LocalDate.of(2026, 12, 2), 10.0),
            DatedValue(LocalDate.of(2026, 12, 3), 5.0),
            DatedValue(LocalDate.of(2026, 12, 7), 20.0), // Mon
        )
        val weeks = weeklySums(series)
        assertEquals(2, weeks.size)
        assertEquals(LocalDate.of(2026, 11, 30), weeks[0].date)
        assertEquals(15.0, weeks[0].value, 1e-9)
        assertEquals(LocalDate.of(2026, 12, 7), weeks[1].date)
        assertEquals(20.0, weeks[1].value, 1e-9)
    }

    @Test
    fun monthlyAverages() {
        val series = listOf(
            DatedValue(LocalDate.of(2026, 11, 10), 70.0),
            DatedValue(LocalDate.of(2026, 11, 20), 72.0),
            DatedValue(LocalDate.of(2026, 12, 1), 74.0),
        )
        val months = monthlyAverages(series)
        assertEquals(2, months.size)
        assertEquals(71.0, months[0].value, 1e-9)
        assertEquals(74.0, months[1].value, 1e-9)
    }
}
