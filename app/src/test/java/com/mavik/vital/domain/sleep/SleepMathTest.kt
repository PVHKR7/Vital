package com.mavik.vital.domain.sleep

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class SleepMathTest {

    private val kolkata = ZoneId.of("Asia/Kolkata")
    private val london = ZoneId.of("Europe/London")

    private fun at(text: String, zone: ZoneId = kolkata): Instant =
        LocalDateTime.parse(text).atZone(zone).toInstant()

    private fun day(text: String) = LocalDate.parse(text)

    @Test
    fun sessionCrossingMidnightCountsForWakeDay() {
        val night = SleepSpan(at("2026-12-07T23:10"), at("2026-12-08T06:40"))

        assertEquals(day("2026-12-08"), wakeDateFor(night.end!!, kolkata))
        assertEquals(450L, listOf(night).totalMinutesFor(day("2026-12-08"), kolkata))
        assertEquals(0L, listOf(night).totalMinutesFor(day("2026-12-07"), kolkata))
    }

    @Test
    fun sessionStartingAfterMidnightStaysOnSameDay() {
        val late = SleepSpan(at("2026-12-08T00:30"), at("2026-12-08T07:00"))
        assertEquals(390L, listOf(late).totalMinutesFor(day("2026-12-08"), kolkata))
    }

    @Test
    fun wakingExactlyAtMidnightBelongsToTheNewDay() {
        val nap = SleepSpan(at("2026-12-07T23:00"), at("2026-12-08T00:00"))
        assertEquals(day("2026-12-08"), wakeDateFor(nap.end!!, kolkata))
    }

    @Test
    fun napsAddToTheDayTheyWakeOn() {
        val night = SleepSpan(at("2026-12-07T23:00"), at("2026-12-08T06:30"))
        val afternoonNap = SleepSpan(at("2026-12-08T14:00"), at("2026-12-08T14:40"))
        val eveningNap = SleepSpan(at("2026-12-08T18:00"), at("2026-12-08T18:20"))
        val sessions = listOf(night, afternoonNap, eveningNap)

        assertEquals(450L + 40 + 20, sessions.totalMinutesFor(day("2026-12-08"), kolkata))
        assertEquals(3, sessions.forWakeDate(day("2026-12-08"), kolkata).size)
    }

    @Test
    fun napBeforeANightCrossingMidnightGoesToEarlierDay() {
        val nap = SleepSpan(at("2026-12-07T15:00"), at("2026-12-07T15:30"))
        val night = SleepSpan(at("2026-12-07T22:45"), at("2026-12-08T06:45"))
        val sessions = listOf(nap, night)

        assertEquals(30L, sessions.totalMinutesFor(day("2026-12-07"), kolkata))
        assertEquals(480L, sessions.totalMinutesFor(day("2026-12-08"), kolkata))
    }

    @Test
    fun mainSessionIsTheLongestAndCarriesQuality() {
        val night = SleepSpan(at("2026-12-07T23:00"), at("2026-12-08T06:00"), quality = 4)
        val nap = SleepSpan(at("2026-12-08T13:00"), at("2026-12-08T14:00"), quality = 2)

        assertEquals(night, listOf(nap, night).mainSessionFor(day("2026-12-08"), kolkata))
        assertNull(listOf(nap, night).mainSessionFor(day("2026-12-09"), kolkata))
    }

    @Test
    fun openSessionNeverCountsTowardAnyDay() {
        val open = SleepSpan(at("2026-12-08T22:50"), end = null)
        assertEquals(0L, listOf(open).totalMinutesFor(day("2026-12-08"), kolkata))
        assertEquals(0L, listOf(open).totalMinutesFor(day("2026-12-09"), kolkata))
    }

    @Test
    fun durationIsRealElapsedTimeAcrossDstChange() {
        // UK clocks go back at 02:00 BST on 2026-10-25: the night is one hour longer than the wall clock says.
        val night = SleepSpan(at("2026-10-24T23:00", london), at("2026-10-25T07:00", london))
        assertEquals(9 * 60L, night.durationMinutes())
        assertEquals(day("2026-10-25"), wakeDateFor(night.end!!, london))
    }

    @Test
    fun wakeDateUsesTheGivenZone() {
        val end = Instant.parse("2026-12-07T20:00:00Z") // 01:30 on the 8th in Kolkata
        assertEquals(day("2026-12-08"), wakeDateFor(end, kolkata))
        assertEquals(day("2026-12-07"), wakeDateFor(end, london))
    }

    @Test
    fun checkRejectsEndNotAfterStart() {
        val t = at("2026-12-08T06:00")
        assertEquals(SleepCheck.EndNotAfterStart, checkSleep(t, t, now = t.plusSeconds(3600)))
        assertEquals(SleepCheck.EndNotAfterStart, checkSleep(t, t.minusSeconds(60), now = t.plusSeconds(3600)))
    }

    @Test
    fun checkRejectsEndInFuture() {
        val now = at("2026-12-08T06:00")
        assertEquals(SleepCheck.EndInFuture, checkSleep(now.minusSeconds(3600), now.plusSeconds(3600), now))
    }

    @Test
    fun checkWarnsAbove16Hours() {
        val start = at("2026-12-07T20:00")
        val end = at("2026-12-08T13:00")
        val result = checkSleep(start, end, now = end)
        assertTrue(result is SleepCheck.LongerThanUsual)
        assertEquals(17 * 60L, (result as SleepCheck.LongerThanUsual).minutes)
    }

    @Test
    fun checkAcceptsExactly16Hours() {
        val start = at("2026-12-07T20:00")
        val end = at("2026-12-08T12:00")
        assertEquals(SleepCheck.Ok, checkSleep(start, end, now = end))
    }
}
