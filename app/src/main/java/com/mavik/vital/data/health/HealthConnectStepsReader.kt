package com.mavik.vital.data.health

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

sealed interface HealthConnectStatus {
    data object Available : HealthConnectStatus
    data object NotInstalled : HealthConnectStatus
    data object NeedsUpdate : HealthConnectStatus
}

/**
 * Reads the daily step total from Health Connect via aggregate COUNT_TOTAL
 * for the local calendar day (not by summing raw records).
 */
class HealthConnectStepsReader(
    private val appContext: Context,
) {
    val permissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
    )

    fun status(): HealthConnectStatus = when (HealthConnectClient.getSdkStatus(appContext)) {
        HealthConnectClient.SDK_AVAILABLE -> HealthConnectStatus.Available
        HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectStatus.NeedsUpdate
        else -> HealthConnectStatus.NotInstalled
    }

    fun clientOrNull(): HealthConnectClient? =
        if (status() is HealthConnectStatus.Available) HealthConnectClient.getOrCreate(appContext) else null

    suspend fun hasPermission(): Boolean {
        val client = clientOrNull() ?: return false
        return client.permissionController.getGrantedPermissions().containsAll(permissions)
    }

    fun permissionContract() = PermissionController.createRequestPermissionResultContract()

    /** Play Store / provider install-or-update page when Health Connect is missing. */
    fun installOrUpdateIntent(): Intent? = when (status()) {
        HealthConnectStatus.NotInstalled,
        HealthConnectStatus.NeedsUpdate,
        -> Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$HEALTH_CONNECT_PACKAGE"))
        HealthConnectStatus.Available -> null
    }

    /** Health Connect app → manage data / connected apps (steps must be written here by the phone). */
    fun manageDataIntent(): Intent? {
        if (status() !is HealthConnectStatus.Available) return null
        val settings = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)
        if (appContext.packageManager.resolveActivity(settings, 0) != null) return settings
        return appContext.packageManager.getLaunchIntentForPackage(HEALTH_CONNECT_PACKAGE)
    }

    /**
     * Local-day aggregate. Returns null when Health Connect is unavailable, permission
     * is missing, or the call fails — callers treat that as "skip, keep existing".
     */
    suspend fun stepsFor(day: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Long? =
        withContext(Dispatchers.IO) {
            val client = clientOrNull() ?: return@withContext null
            if (!hasPermission()) return@withContext null
            val start = day.atStartOfDay(zone).toInstant()
            val end = day.plusDays(1).atStartOfDay(zone).toInstant()
            try {
                val result = client.aggregate(
                    AggregateRequest(
                        metrics = setOf(StepsRecord.COUNT_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(start, end),
                    ),
                )
                val total = result[StepsRecord.COUNT_TOTAL] ?: 0L
                Log.i(TAG, "Health Connect steps for $day: $total")
                total
            } catch (e: SecurityException) {
                Log.w(TAG, "Steps permission revoked", e)
                null
            } catch (e: Exception) {
                Log.e(TAG, "Steps aggregate failed for $day", e)
                null
            }
        }

    companion object {
        private const val TAG = "Vital"
        const val HEALTH_CONNECT_PACKAGE = "com.google.android.apps.healthdata"
    }
}
