package com.mavik.vital.data.usage

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.util.Log
import com.mavik.vital.domain.screentime.UsageForegroundEvent
import com.mavik.vital.domain.screentime.msToMinutes
import com.mavik.vital.domain.screentime.sumForegroundMs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

/**
 * Daily phone screen time from UsageStatsManager.queryEvents
 * (RESUMED → PAUSED/STOPPED), clipped to the local day. Excludes the system launcher.
 * All heavy work runs on [Dispatchers.IO].
 */
class UsageStatsScreenTimeReader(
    private val appContext: Context,
) {
    fun hasPermission(): Boolean {
        val appOps = appContext.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        @Suppress("DEPRECATION")
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                appContext.packageName,
            )
        } else {
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                appContext.packageName,
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun usageAccessSettingsIntent(): Intent =
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /**
     * Minutes of foreground time for the local [day]. Null when permission is missing
     * or the query fails. Includes a look-back before midnight so sessions that started
     * the previous day still contribute after midnight.
     */
    suspend fun minutesFor(
        day: LocalDate,
        zone: ZoneId = ZoneId.systemDefault(),
        nowMs: Long = System.currentTimeMillis(),
    ): Int? = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext null
        val usage = appContext.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return@withContext null

        val dayStart = day.atStartOfDay(zone).toInstant().toEpochMilli()
        val dayEnd = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val rangeEnd = minOf(nowMs, dayEnd)
        val queryStart = dayStart - LOOKBACK_MS

        try {
            val events = readEvents(usage, queryStart, rangeEnd)
            val ms = sumForegroundMs(
                events = events,
                rangeStartMs = dayStart,
                rangeEndMs = rangeEnd,
                excludePackages = launcherPackages(),
            )
            msToMinutes(ms)
        } catch (e: Exception) {
            Log.e(TAG, "Screen time query failed", e)
            null
        }
    }

    private fun readEvents(usage: UsageStatsManager, startMs: Long, endMs: Long): List<UsageForegroundEvent> {
        val raw = usage.queryEvents(startMs, endMs)
        val out = ArrayList<UsageForegroundEvent>()
        val event = UsageEvents.Event()
        while (raw.hasNextEvent()) {
            raw.getNextEvent(event)
            val type = event.eventType
            if (type != UsageEvents.Event.ACTIVITY_RESUMED &&
                type != UsageEvents.Event.ACTIVITY_PAUSED &&
                type != UsageEvents.Event.ACTIVITY_STOPPED
            ) {
                continue
            }
            val pkg = event.packageName ?: continue
            out.add(
                UsageForegroundEvent(
                    packageName = pkg,
                    type = when (type) {
                        UsageEvents.Event.ACTIVITY_RESUMED -> UsageForegroundEvent.ACTIVITY_RESUMED
                        UsageEvents.Event.ACTIVITY_PAUSED -> UsageForegroundEvent.ACTIVITY_PAUSED
                        else -> UsageForegroundEvent.ACTIVITY_STOPPED
                    },
                    timeStampMs = event.timeStamp,
                ),
            )
        }
        return out
    }

    fun launcherPackages(): Set<String> {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val matches = appContext.packageManager.queryIntentActivities(home, PackageManager.MATCH_DEFAULT_ONLY)
        return matches.mapNotNullTo(mutableSetOf()) { it.activityInfo?.packageName }
    }

    companion object {
        private const val TAG = "Vital"
        private const val LOOKBACK_MS = 6L * 60 * 60 * 1000
    }
}
