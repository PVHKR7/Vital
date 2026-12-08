package com.mavik.vital.data.measurements

import android.content.Context
import android.util.Log
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.mavik.vital.data.reminders.ReminderScheduler
import com.mavik.vital.domain.body.checkInDueStatus
import com.mavik.vital.domain.body.CheckInDueStatus
import com.mavik.vital.domain.body.dueDateAfter
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

/** Schedules a one-shot morning notification on the day a body check-in is due. */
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
            // First check-in: nudge tomorrow morning if never done (gentle).
            scheduleAt(wm, today.plusDays(1), morningTimeHHmm)
            return
        }
        val status = checkInDueStatus(lastCheckInDate, intervalDays, today)
        when (status) {
            is CheckInDueStatus.DueToday,
            is CheckInDueStatus.Overdue,
            -> scheduleAt(wm, today, morningTimeHHmm)
            is CheckInDueStatus.InDays -> {
                val due = dueDateAfter(lastCheckInDate, intervalDays)
                scheduleAt(wm, due, morningTimeHHmm)
            }
            CheckInDueStatus.FirstDue -> scheduleAt(wm, today.plusDays(1), morningTimeHHmm)
        }
        Log.i(TAG, "Body check-in reminder synced ($status)")
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(WORK_NAME)
    }

    private fun scheduleAt(
        wm: WorkManager,
        day: LocalDate,
        timeHHmm: String,
    ) {
        val time = ReminderScheduler.parseHHmm(timeHHmm)
            ?: ReminderScheduler.parseHHmm(DEFAULT_TIME)!!
        var fireAt = LocalDateTime.of(day, time)
        val now = LocalDateTime.now()
        if (!fireAt.isAfter(now)) {
            // Already past today's slot — fire in 1 minute so overdue still notifies once,
            // then the worker re-arms for the next due cycle.
            fireAt = now.plusMinutes(1)
        }
        val delayMs = ChronoUnit.MILLIS.between(now, fireAt).coerceAtLeast(1_000L)
        val request = OneTimeWorkRequestBuilder<CheckInReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(CheckInReminderWorker.KEY_TIME to timeHHmm))
            .build()
        wm.enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }
}
