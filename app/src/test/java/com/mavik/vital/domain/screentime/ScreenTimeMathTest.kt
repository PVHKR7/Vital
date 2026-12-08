package com.mavik.vital.domain.screentime

import org.junit.Assert.assertEquals
import org.junit.Test

class ScreenTimeMathTest {

    private val dayStart = 1_000_000L
    private val dayEnd = dayStart + 24 * 60 * 60 * 1000L
    private val launcher = "com.android.launcher"

    private fun event(pkg: String, type: Int, at: Long) =
        UsageForegroundEvent(pkg, type, at)

    @Test
    fun singleAppSessionFullyInsideDay() {
        val events = listOf(
            event("app.a", UsageForegroundEvent.ACTIVITY_RESUMED, dayStart + 60_000),
            event("app.a", UsageForegroundEvent.ACTIVITY_PAUSED, dayStart + 10 * 60_000),
        )
        // 9 minutes
        assertEquals(9 * 60_000L, sumForegroundMs(events, dayStart, dayEnd))
        assertEquals(9, msToMinutes(sumForegroundMs(events, dayStart, dayEnd)))
    }

    @Test
    fun clipsSessionThatCrossesMidnightIntoDay() {
        val events = listOf(
            event("app.a", UsageForegroundEvent.ACTIVITY_RESUMED, dayStart - 30 * 60_000),
            event("app.a", UsageForegroundEvent.ACTIVITY_PAUSED, dayStart + 15 * 60_000),
        )
        // Only the 15 minutes after midnight count
        assertEquals(15 * 60_000L, sumForegroundMs(events, dayStart, dayEnd))
    }

    @Test
    fun clipsSessionThatCrossesEndOfDay() {
        val events = listOf(
            event("app.a", UsageForegroundEvent.ACTIVITY_RESUMED, dayEnd - 20 * 60_000),
            event("app.a", UsageForegroundEvent.ACTIVITY_STOPPED, dayEnd + 40 * 60_000),
        )
        assertEquals(20 * 60_000L, sumForegroundMs(events, dayStart, dayEnd))
    }

    @Test
    fun openSessionClosedAtRangeEnd() {
        val events = listOf(
            event("app.a", UsageForegroundEvent.ACTIVITY_RESUMED, dayStart + 60_000),
        )
        val rangeEnd = dayStart + 5 * 60_000
        assertEquals(4 * 60_000L, sumForegroundMs(events, dayStart, rangeEnd))
    }

    @Test
    fun sumsMultipleAppsAndNaps() {
        val events = listOf(
            event("app.a", UsageForegroundEvent.ACTIVITY_RESUMED, dayStart),
            event("app.a", UsageForegroundEvent.ACTIVITY_PAUSED, dayStart + 3 * 60_000),
            event("app.b", UsageForegroundEvent.ACTIVITY_RESUMED, dayStart + 10 * 60_000),
            event("app.b", UsageForegroundEvent.ACTIVITY_STOPPED, dayStart + 12 * 60_000),
            event("app.a", UsageForegroundEvent.ACTIVITY_RESUMED, dayStart + 20 * 60_000),
            event("app.a", UsageForegroundEvent.ACTIVITY_PAUSED, dayStart + 21 * 60_000),
        )
        // 3 + 2 + 1 = 6 minutes
        assertEquals(6 * 60_000L, sumForegroundMs(events, dayStart, dayEnd))
    }

    @Test
    fun excludesLauncherPackages() {
        val events = listOf(
            event(launcher, UsageForegroundEvent.ACTIVITY_RESUMED, dayStart),
            event(launcher, UsageForegroundEvent.ACTIVITY_PAUSED, dayStart + 30 * 60_000),
            event("app.a", UsageForegroundEvent.ACTIVITY_RESUMED, dayStart + 40 * 60_000),
            event("app.a", UsageForegroundEvent.ACTIVITY_PAUSED, dayStart + 45 * 60_000),
        )
        assertEquals(
            5 * 60_000L,
            sumForegroundMs(events, dayStart, dayEnd, excludePackages = setOf(launcher)),
        )
    }

    @Test
    fun emptyEventsIsZero() {
        assertEquals(0L, sumForegroundMs(emptyList(), dayStart, dayEnd))
        assertEquals(0, msToMinutes(0))
    }

    @Test
    fun invalidRangeIsZero() {
        assertEquals(0L, sumForegroundMs(listOf(event("a", 1, dayStart)), dayEnd, dayStart))
    }

    @Test
    fun stoppedAlsoEndsSession() {
        val events = listOf(
            event("app.a", UsageForegroundEvent.ACTIVITY_RESUMED, dayStart),
            event("app.a", UsageForegroundEvent.ACTIVITY_STOPPED, dayStart + 2 * 60_000),
        )
        assertEquals(2 * 60_000L, sumForegroundMs(events, dayStart, dayEnd))
    }

    @Test
    fun unsortedEventsStillSumCorrectly() {
        val events = listOf(
            event("app.a", UsageForegroundEvent.ACTIVITY_PAUSED, dayStart + 5 * 60_000),
            event("app.a", UsageForegroundEvent.ACTIVITY_RESUMED, dayStart + 60_000),
        )
        assertEquals(4 * 60_000L, sumForegroundMs(events, dayStart, dayEnd))
    }
}
