package com.mavik.vital.data.metrics

import android.util.Log
import com.mavik.vital.data.days.DayRepository
import com.mavik.vital.data.health.HealthConnectStepsReader
import com.mavik.vital.data.health.StepSensorReader
import com.mavik.vital.data.usage.UsageStatsScreenTimeReader
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap

/**
 * Pulls steps (Health Connect) and screen time (Usage Access) for a local day and
 * merges them into the day doc — never overwriting a manual value.
 *
 * §9: at most once per 5 min per day key; past days only when they have no stored value.
 */
class MetricsSync(
    private val dayRepository: DayRepository,
    private val stepsReader: HealthConnectStepsReader,
    private val screenTimeReader: UsageStatsScreenTimeReader,
    private val stepSensor: StepSensorReader,
) {
    private val lastRefreshMs = ConcurrentHashMap<String, Long>()

    suspend fun refresh(
        uid: String,
        dayKey: String,
        zone: ZoneId = ZoneId.systemDefault(),
        force: Boolean = false,
    ) {
        val cacheKey = "$uid|$dayKey"
        val now = System.currentTimeMillis()
        if (!force) {
            val last = lastRefreshMs[cacheKey]
            if (last != null && now - last < CACHE_TTL_MS) return
        }

        val day = LocalDate.parse(dayKey)
        val today = LocalDate.now(zone)
        val existing = dayRepository.getDay(uid, dayKey)

        // Past days: only fill when missing a stored auto value.
        if (day.isBefore(today)) {
            val needSteps = existing?.steps == null
            val needScreen = existing?.screenTime == null
            if (!needSteps && !needScreen) {
                lastRefreshMs[cacheKey] = now
                return
            }
            if (needSteps) refreshSteps(uid, day, zone)
            if (needScreen) refreshScreenTime(uid, day, zone)
        } else {
            refreshSteps(uid, day, zone)
            refreshScreenTime(uid, day, zone)
        }
        lastRefreshMs[cacheKey] = now
    }

    private suspend fun refreshSteps(uid: String, day: LocalDate, zone: ZoneId) {
        val hc = stepsReader.stepsFor(day, zone)
        // The phone's step sensor only knows about today.
        val sensor = if (day == LocalDate.now(zone)) stepSensor.todaySteps(zone) else null
        if (hc == null && sensor == null) {
            Log.i(TAG, "Steps skipped for $day (no Health Connect permission and no step sensor)")
            return
        }
        val useSensor = sensor != null && sensor >= (hc ?: 0L)
        val count = if (useSensor) sensor!! else hc!!
        val source = if (useSensor) "step_sensor" else "health_connect"
        try {
            val wrote = dayRepository.setAutoSteps(uid, day.toString(), count.toInt().coerceAtLeast(0), source)
            if (wrote) Log.i(TAG, "Steps from $source: $count ($day)")
        } catch (e: Exception) {
            Log.e(TAG, "Saving steps failed", e)
        }
    }

    private suspend fun refreshScreenTime(uid: String, day: LocalDate, zone: ZoneId) {
        val minutes = screenTimeReader.minutesFor(day, zone) ?: return
        try {
            val wrote = dayRepository.setScreenTimeFromUsageStats(uid, day.toString(), minutes)
            if (wrote) Log.i(TAG, "Screen time from Usage Access: ${minutes}m ($day)")
        } catch (e: Exception) {
            Log.e(TAG, "Saving screen time failed", e)
        }
    }

    companion object {
        private const val TAG = "Vital"
        private const val CACHE_TTL_MS = 5L * 60 * 1000
    }
}
