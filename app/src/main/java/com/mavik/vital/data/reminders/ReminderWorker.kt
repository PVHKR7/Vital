package com.mavik.vital.data.reminders

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.firebase.auth.FirebaseAuth
import com.mavik.vital.VitalApplication
import java.time.LocalDate

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val kindName = inputData.getString(KEY_KIND) ?: return Result.success()
        val timeHHmm = inputData.getString(KEY_TIME) ?: "08:00"
        val kind = runCatching { ReminderKind.valueOf(kindName) }.getOrNull()
            ?: return Result.success()

        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            Log.i(TAG, "Reminder ${kind.workName} skipped — signed out")
            return Result.success()
        }

        return try {
            val container = (applicationContext as VitalApplication).container
            val profile = container.profileRepository.get(uid)
            if (!profile.reminders.enabled) {
                Log.i(TAG, "Reminder ${kind.workName} skipped — disabled")
                return Result.success()
            }

            val today = LocalDate.now().toString()
            val day = container.dayRepository.getDay(uid, today)
            if (kind.alreadyLogged(day)) {
                Log.i(TAG, "Reminder ${kind.workName} skipped — already logged")
            } else {
                ReminderNotifier(applicationContext).show(kind)
            }

            // Always re-arm for the next day using the latest configured time.
            ReminderScheduler.scheduleNext(
                applicationContext,
                kind,
                kind.timeOfDay(profile.reminders),
            )
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Reminder ${kind.workName} failed", e)
            // Still try to re-arm so a transient failure does not kill the series.
            ReminderScheduler.scheduleNext(applicationContext, kind, timeHHmm)
            Result.retry()
        }
    }

    companion object {
        const val KEY_KIND = "kind"
        const val KEY_TIME = "time"
        private const val TAG = "Vital"
    }
}
