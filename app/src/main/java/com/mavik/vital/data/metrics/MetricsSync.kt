package com.mavik.vital.data.metrics

import android.util.Log
import com.mavik.vital.data.days.DayRepository
import com.mavik.vital.data.health.HealthConnectStepsReader
import com.mavik.vital.data.usage.UsageStatsScreenTimeReader
import java.time.LocalDate
import java.time.ZoneId

/**
 * Pulls steps (Health Connect) and screen time (Usage Access) for a local day and
 * merges them into the day doc — never overwriting a manual value.
 */
class MetricsSync(
    private val dayRepository: DayRepository,
    private val stepsReader: HealthConnectStepsReader,
    private val screenTimeReader: UsageStatsScreenTimeReader,
) {
    suspend fun refresh(uid: String, dayKey: String, zone: ZoneId = ZoneId.systemDefault()) {
        val day = LocalDate.parse(dayKey)
        refreshSteps(uid, day, zone)
        refreshScreenTime(uid, day, zone)
    }

    private suspend fun refreshSteps(uid: String, day: LocalDate, zone: ZoneId) {
        val count = stepsReader.stepsFor(day, zone) ?: return
        try {
            val wrote = dayRepository.setStepsFromHealthConnect(uid, day.toString(), count.toInt().coerceAtLeast(0))
            if (wrote) Log.i(TAG, "Steps from Health Connect: $count ($day)")
        } catch (e: Exception) {
            Log.e(TAG, "Saving Health Connect steps failed", e)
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
    }
}
