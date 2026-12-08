package com.mavik.vital.domain.body

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BodyMathTest {

    @Test
    fun siteChangeCmSubtractsBaseline() {
        assertEquals(-1.5, siteChangeCm(88.5, 90.0)!!, 1e-9)
        assertNull(siteChangeCm(88.5, null))
        assertNull(siteChangeCm(null, 90.0))
    }

    @Test
    fun formatChangeUsesArrowsAndStableDash() {
        assertEquals("↓ 1.5 cm", formatChangeCm(-1.5))
        assertEquals("↑ 0.8 cm", formatChangeCm(0.8))
        assertEquals("– 0.2 cm", formatChangeCm(-0.2))
        assertEquals("– 0.4 cm", formatChangeCm(0.4))
        assertNull(formatChangeCm(null))
    }

    @Test
    fun leftRightDiffIsRightMinusLeft() {
        assertEquals(0.6, leftRightDiffCm(33.0, 33.6)!!, 1e-9)
        assertEquals(-0.4, leftRightDiffCm(34.0, 33.6)!!, 1e-9)
        assertNull(leftRightDiffCm(33.0, null))
    }

    @Test
    fun formatLeftRightDiff() {
        assertEquals("R +0.6 cm", formatLeftRightDiff(0.6))
        assertEquals("L +0.7 cm", formatLeftRightDiff(-0.7))
        assertEquals("L/R even", formatLeftRightDiff(0.2))
    }

    @Test
    fun needsDoubleCheckOverTwoCm() {
        assertTrue(needsDoubleCheck(90.1, 88.0))
        assertFalse(needsDoubleCheck(90.0, 88.0))
        assertFalse(needsDoubleCheck(90.0, null))
        assertTrue(needsDoubleCheck(85.0, 88.0))
    }

    @Test
    fun totalSitesSumsKnownKeysOnly() {
        val sites = mapOf(
            "tummy" to 88.5,
            "chest" to 101.5,
            "unknown" to 999.0,
        )
        // unknown ignored via BodySite.ALL filter inside totalSitesCm
        assertEquals(190.0, totalSitesCm(sites), 1e-9)
    }

    @Test
    fun tummyToHeightRatio() {
        assertEquals(88.5 / 175.0, tummyToHeightRatio(88.5, 175)!!, 1e-9)
        assertNull(tummyToHeightRatio(88.5, null))
        assertNull(tummyToHeightRatio(null, 175))
    }

    @Test
    fun morningWeight7DayAverageUsesWindow() {
        val date = LocalDate.of(2026, 12, 8)
        val weights = mapOf(
            date.minusDays(4) to 70.0, // outside
            date.minusDays(3) to 71.0,
            date to 72.0,
            date.plusDays(2) to 73.0,
            date.plusDays(4) to 74.0, // outside
        )
        assertEquals((71.0 + 72.0 + 73.0) / 3.0, morningWeight7DayAverage(date, weights)!!, 1e-9)
        assertNull(morningWeight7DayAverage(date, emptyMap()))
    }

    @Test
    fun nearestCheckInDaysAgoPicksClosestToTarget() {
        val current = LocalDate.of(2026, 12, 8)
        val earlier = listOf(
            DatedSites(LocalDate.of(2026, 11, 20), mapOf("tummy" to 90.0)), // 18d ago
            DatedSites(LocalDate.of(2026, 9, 10), mapOf("tummy" to 92.0)), // ~89d ago
            DatedSites(LocalDate.of(2026, 6, 1), mapOf("tummy" to 95.0)),
        )
        val near = nearestCheckInDaysAgo(earlier, current, daysAgo = 90)!!
        assertEquals(LocalDate.of(2026, 9, 10), near.date)
    }

    @Test
    fun checkInDueStatus() {
        val today = LocalDate.of(2026, 12, 8)
        assertEquals(CheckInDueStatus.FirstDue, checkInDueStatus(null, 15, today))
        assertEquals(
            CheckInDueStatus.DueToday,
            checkInDueStatus(LocalDate.of(2026, 11, 23), 15, today),
        )
        assertEquals(
            CheckInDueStatus.InDays(5),
            checkInDueStatus(LocalDate.of(2026, 11, 28), 15, today),
        )
        assertTrue(checkInDueStatus(LocalDate.of(2026, 11, 1), 15, today) is CheckInDueStatus.Overdue)
        // Waiting period is not "due" — check-in is every 15/30 days, not daily.
        assertFalse(checkInDueStatus(LocalDate.of(2026, 11, 28), 15, today).isDue)
        assertTrue(checkInDueStatus(LocalDate.of(2026, 11, 23), 15, today).isDue)
    }

    @Test
    fun checkInProgressLabel() {
        assertEquals("1 of 13", checkInProgressLabel(0))
        assertEquals("4–5 of 13", checkInProgressLabel(3)) // biceps
        assertEquals("12–13 of 13", checkInProgressLabel(8)) // calves
    }
}
