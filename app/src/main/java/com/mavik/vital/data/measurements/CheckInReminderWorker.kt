package com.mavik.vital.data.measurements

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.firebase.auth.FirebaseAuth
import com.mavik.vital.MainActivity
import com.mavik.vital.R
import com.mavik.vital.VitalApplication
import com.mavik.vital.domain.body.CheckInDueStatus
import com.mavik.vital.domain.body.checkInDueStatus
import com.mavik.vital.ui.theme.Clay
import java.time.LocalDate

class CheckInReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            Log.i(TAG, "Body check-in reminder skipped — signed out")
            return Result.success()
        }
        return try {
            val container = (applicationContext as VitalApplication).container
            val profile = container.profileRepository.get(uid)
            val measurements = container.measurementRepository.fetchAll(uid)
            val last = measurements.maxByOrNull { it.date }?.date?.let { LocalDate.parse(it) }
            val today = LocalDate.now()
            val status = checkInDueStatus(last, profile.checkInIntervalDays, today)
            val due = status is CheckInDueStatus.DueToday ||
                status is CheckInDueStatus.Overdue ||
                status is CheckInDueStatus.FirstDue
            if (due) {
                // Skip if already checked in today.
                val doneToday = measurements.any { it.date == today.toString() }
                if (!doneToday) showNotification()
            }
            CheckInReminderScheduler.sync(
                applicationContext,
                lastCheckInDate = last,
                intervalDays = profile.checkInIntervalDays,
                morningTimeHHmm = profile.reminders.morningWeight,
                today = today,
            )
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Body check-in reminder failed", e)
            Result.retry()
        }
    }

    private fun showNotification() {
        val ctx = applicationContext
        ensureChannel(ctx)
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) return
        val notification = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_sleep)
            .setColor(Clay.toArgb())
            .setContentTitle("Body check-in due")
            .setContentText("Take your tape measurements this morning.")
            .setAutoCancel(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    ctx,
                    40,
                    Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
            .build()
        NotificationManagerCompat.from(ctx).notify(ID, notification)
    }

    private fun ensureChannel(ctx: Context) {
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Body check-in", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Reminds you on the morning a body check-in is due"
            },
        )
    }

    companion object {
        const val KEY_TIME = "time"
        private const val TAG = "Vital"
        private const val CHANNEL = "body_check_in"
        private const val ID = 2100
    }
}
