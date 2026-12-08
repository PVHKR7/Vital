package com.mavik.vital.data.reminders

import android.content.Context
import android.util.Log
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.mavik.vital.data.profile.Reminders
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    private const val TAG = "Vital"

    fun sync(context: Context, reminders: Reminders) {
        val wm = WorkManager.getInstance(context.applicationContext)
        if (!reminders.enabled) {
            ReminderKind.entries.forEach { wm.cancelUniqueWork(it.workName) }
            Log.i(TAG, "Reminders disabled — cancelled scheduled work")
            return
        }
        ReminderKind.entries.forEach { kind ->
            schedule(wm, kind, kind.timeOfDay(reminders))
        }
    }

    fun scheduleNext(context: Context, kind: ReminderKind, timeHHmm: String) {
        schedule(WorkManager.getInstance(context.applicationContext), kind, timeHHmm)
    }

    private fun schedule(wm: WorkManager, kind: ReminderKind, timeHHmm: String) {
        val delayMs = millisUntilNext(timeHHmm)
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    ReminderWorker.KEY_KIND to kind.name,
                    ReminderWorker.KEY_TIME to timeHHmm,
                ),
            )
            .build()
        wm.enqueueUniqueWork(kind.workName, ExistingWorkPolicy.REPLACE, request)
        Log.i(TAG, "Scheduled ${kind.workName} in ${delayMs / 1000}s ($timeHHmm)")
    }

    /** Milliseconds from now until the next occurrence of HH:mm in local time. */
    fun millisUntilNext(timeHHmm: String, now: LocalDateTime = LocalDateTime.now()): Long {
        val time = parseHHmm(timeHHmm) ?: LocalTime.of(8, 0)
        var next = now.toLocalDate().atTime(time)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next).toMillis().coerceAtLeast(1_000L)
    }

    fun parseHHmm(value: String): LocalTime? {
        val parts = value.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return LocalTime.of(h, m)
    }

    fun formatHHmm(hour: Int, minute: Int): String =
        "%02d:%02d".format(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
}
