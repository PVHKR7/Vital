package com.mavik.vital.data.measurements

import android.content.Context
import android.util.Log
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.mavik.vital.data.reminders.ReminderScheduler
import com.mavik.vital.domain.body.CheckInDueStatus
import com.mavik.vital.domain.body.checkInDueStatus
import com.mavik.vital.domain.body.dueDateAfter
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

/**
 * One morning notification on the due day (and while overdue, once each morning).
 * Never re-arms as “in 1 minute” on every app open — that felt like a daily nag.
 */
object CheckInReminderScheduler {
    private const val TAG = "Vital"
    const val WORK_NAME = "body_check_in_reminder"
    private const val DEFAULT_TIME = "07:00"

    fun sync(
        context: Context,
        lastCheckInDate: LocalDate?,
        intervalDays: Int,
        morningTimeHHmm: String = DEFAULT_TIME,
        today: LocalDate = LocalDate.now(),
    ) {
        val wm = WorkManager.getInstance(context.applicationContext)
        if (lastCheckInDate == null) {
            // First ever: remind tomorrow morning once (not every day forever via +1 min).
            scheduleAt(wm, today.plusDays(1), morningTimeHHmm)
            Log.i(TAG, "Body check-in reminder synced (first → tomorrow)")
            return
        }

        val status = checkInDueStatus(lastCheckInDate, intervalDays, today)
        when (status) {
            is CheckInDueStatus.InDays -> {
                val due = dueDateAfter(lastCheckInDate, intervalDays)
                scheduleAt(wm, due, morningTimeHHmm)
            }
            CheckInDueStatus.DueToday -> {
                // If the morning slot is still ahead, fire today; if already past, wait for
                // tomorrow (overdue nudge) instead of firing every time the app opens.
                scheduleAtOrNextMorning(wm, today, morningTimeHHmm)
            }
            is CheckInDueStatus.Overdue -> {
                scheduleAtOrNextMorning(wm, today, morningTimeHHmm)
            }
            CheckInDueStatus.FirstDue -> {
                scheduleAt(wm, today.plusDays(1), morningTimeHHmm)
            }
        }
        Log.i(TAG, "Body check-in reminder synced ($status)")
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(WORK_NAME)
    }

    private fun scheduleAtOrNextMorning(
        wm: WorkManager,
        day: LocalDate,
        timeHHmm: String,
    ) {
        val time = ReminderScheduler.parseHHmm(timeHHmm)
            ?: ReminderScheduler.parseHHmm(DEFAULT_TIME)!!
        val todaySlot = LocalDateTime.of(day, time)
        val now = LocalDateTime.now()
        val targetDay = if (todaySlot.isAfter(now)) day else day.plusDays(1)
        scheduleAt(wm, targetDay, timeHHmm)
    }

    private fun scheduleAt(
        wm: WorkManager,
        day: LocalDate,
        timeHHmm: String,
    ) {
        val time = ReminderScheduler.parseHHmm(timeHHmm)
            ?: ReminderScheduler.parseHHmm(DEFAULT_TIME)!!
        val fireAt = LocalDateTime.of(day, time)
        val now = LocalDateTime.now()
        if (!fireAt.isAfter(now)) {
            // Guard: never enqueue a near-immediate retry from sync.
            Log.i(TAG, "Body check-in reminder skip — slot already passed ($day $timeHHmm)")
            return
        }
        val delayMs = ChronoUnit.MILLIS.between(now, fireAt).coerceAtLeast(1_000L)
        val request = OneTimeWorkRequestBuilder<CheckInReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(CheckInReminderWorker.KEY_TIME to timeHHmm))
            .build()
        wm.enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }
}
