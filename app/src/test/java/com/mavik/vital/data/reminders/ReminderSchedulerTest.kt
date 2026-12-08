package com.mavik.vital.data.reminders

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class ReminderSchedulerTest {

    @Test
    fun parseHHmmValid() {
        assertEquals(7, ReminderScheduler.parseHHmm("07:00")!!.hour)
        assertEquals(15, ReminderScheduler.parseHHmm("07:15")!!.minute)
        assertNull(ReminderScheduler.parseHHmm("25:00"))
        assertNull(ReminderScheduler.parseHHmm("bad"))
    }

    @Test
    fun millisUntilNextSameDay() {
        val now = LocalDateTime.of(2026, 12, 8, 6, 0)
        val ms = ReminderScheduler.millisUntilNext("07:00", now)
        assertEquals(60 * 60 * 1000L, ms)
    }

    @Test
    fun millisUntilNextRollsToTomorrow() {
        val now = LocalDateTime.of(2026, 12, 8, 8, 0)
        val ms = ReminderScheduler.millisUntilNext("07:00", now)
        assertEquals(23 * 60 * 60 * 1000L, ms)
    }

    @Test
    fun formatHHmmPads() {
        assertEquals("07:05", ReminderScheduler.formatHHmm(7, 5))
        assertTrue(ReminderKind.MORNING_WEIGHT.alreadyLogged(null).not())
    }
}
