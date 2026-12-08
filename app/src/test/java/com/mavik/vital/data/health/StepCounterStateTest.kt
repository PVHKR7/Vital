package com.mavik.vital.data.health

import org.junit.Assert.assertEquals
import org.junit.Test

class StepCounterStateTest {
    @Test fun sameDayCountsDifference() {
        val a = StepCounterState.next(null, "2026-12-08", 1000f)
        val b = StepCounterState.next(a, "2026-12-08", 4000f)
        assertEquals(3000, b.steps())
    }

    @Test fun newDayStartsFromLastSnapshot() {
        val a = StepCounterState.next(null, "2026-12-08", 1000f)
        val b = StepCounterState.next(a, "2026-12-09", 1500f)
        assertEquals(500, b.steps())
    }

    @Test fun rebootKeepsEarlierSteps() {
        val a = StepCounterState.next(null, "2026-12-08", 1000f)
        val b = StepCounterState.next(a, "2026-12-08", 3000f)
        val c = StepCounterState.next(b, "2026-12-08", 200f) // counter reset
        assertEquals(2200, c.steps())
    }

    @Test fun rebootOnNewDayCountsAll() {
        val a = StepCounterState.next(null, "2026-12-08", 5000f)
        val b = StepCounterState.next(a, "2026-12-09", 300f)
        assertEquals(300, b.steps())
    }
}
