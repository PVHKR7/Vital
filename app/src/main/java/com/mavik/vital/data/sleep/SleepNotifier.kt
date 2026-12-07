package com.mavik.vital.data.sleep

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.mavik.vital.MainActivity
import com.mavik.vital.R
import com.mavik.vital.ui.theme.Dusk
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Ongoing "Sleeping" notification with an "I'm awake" action, plus the morning quality prompt. */
class SleepNotifier(context: Context) {
    private val appContext = context.applicationContext
    private val manager = NotificationManagerCompat.from(appContext)

    init {
        val system = appContext.getSystemService(NotificationManager::class.java)
        system.createNotificationChannel(
            NotificationChannel(CHANNEL_SESSION, "Sleep in progress", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Shown while the sleep toggle is on"
                setShowBadge(false)
            },
        )
        system.createNotificationChannel(
            NotificationChannel(CHANNEL_QUALITY, "Sleep quality", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Asks how you slept after you wake up"
            },
        )
    }

    fun showSleeping(start: Instant) {
        val since = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
            .withZone(ZoneId.systemDefault())
            .format(start)
        val notification = NotificationCompat.Builder(appContext, CHANNEL_SESSION)
            .setSmallIcon(R.drawable.ic_stat_sleep)
            .setColor(Dusk.toArgb())
            .setContentTitle("Sleeping")
            .setContentText("Since $since")
            .setWhen(start.toEpochMilli())
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(openAppIntent())
            .addAction(0, "I'm awake", wakeIntent())
            .build()
        notify(ID_SESSION, notification)
    }

    fun cancelSleeping() = manager.cancel(ID_SESSION)

    fun showQualityPrompt(sleptMinutes: Long) {
        val h = sleptMinutes / 60
        val m = sleptMinutes % 60
        val notification = NotificationCompat.Builder(appContext, CHANNEL_QUALITY)
            .setSmallIcon(R.drawable.ic_stat_sleep)
            .setColor(Dusk.toArgb())
            .setContentTitle("You slept $h h $m m")
            .setContentText("How did you sleep? Tap to rate.")
            .setAutoCancel(true)
            .setContentIntent(openAppIntent())
            .build()
        notify(ID_QUALITY, notification)
    }

    fun cancelQualityPrompt() = manager.cancel(ID_QUALITY)

    private fun notify(id: Int, notification: Notification) {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) manager.notify(id, notification)
    }

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        appContext,
        0,
        Intent(appContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun wakeIntent(): PendingIntent = PendingIntent.getBroadcast(
        appContext,
        1,
        Intent(appContext, SleepActionReceiver::class.java).setAction(SleepActionReceiver.ACTION_WAKE),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val CHANNEL_SESSION = "sleep_session"
        const val CHANNEL_QUALITY = "sleep_quality"
        const val ID_SESSION = 1001
        const val ID_QUALITY = 1002
    }
}
