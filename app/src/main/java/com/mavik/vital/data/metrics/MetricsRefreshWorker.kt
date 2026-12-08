package com.mavik.vital.data.metrics

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.firebase.auth.FirebaseAuth
import com.mavik.vital.VitalApplication
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/** Periodic refresh of today's Health Connect steps + Usage Access screen time. */
class MetricsRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            Log.i(TAG, "Metrics refresh skipped — signed out")
            return Result.success()
        }
        return try {
            val sync = (applicationContext as VitalApplication).container.metricsSync
            sync.refresh(uid, LocalDate.now().toString(), force = true)
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Metrics refresh failed", e)
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "Vital"
        private const val UNIQUE_NAME = "vital_metrics_refresh"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<MetricsRefreshWorker>(15, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
