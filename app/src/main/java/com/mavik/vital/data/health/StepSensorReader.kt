package com.mavik.vital.data.health

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.time.ZoneId
import kotlin.coroutines.resume

/** Pure maths: turns raw TYPE_STEP_COUNTER readings (steps since reboot) into steps for the local day. */
data class StepCounterState(
    val day: String,
    val baseline: Float,
    val accumulated: Long,
    val lastCounter: Float,
) {
    fun steps(): Long = accumulated + (lastCounter - baseline).toLong().coerceAtLeast(0)

    companion object {
        fun next(prev: StepCounterState?, day: String, counter: Float): StepCounterState = when {
            prev == null -> StepCounterState(day, counter, 0, counter)
            prev.day != day -> {
                // New day: steps taken since the last snapshot count towards the new day.
                // After a reboot the counter restarted at 0, so everything counts.
                val base = if (counter >= prev.lastCounter) prev.lastCounter else 0f
                StepCounterState(day, base, 0, counter)
            }
            counter < prev.lastCounter -> // reboot during the day
                StepCounterState(day, 0f, prev.steps(), counter)
            else -> prev.copy(lastCounter = counter)
        }
    }
}

/**
 * Real-time steps from the phone's own step counter sensor (no Health Connect needed).
 * Needs ACTIVITY_RECOGNITION. State lives in SharedPreferences; a periodic worker keeps it fresh.
 */
class StepSensorReader(private val appContext: Context) {
    private val prefs = appContext.getSharedPreferences("step_sensor", Context.MODE_PRIVATE)
    private val mutex = Mutex()

    fun isSupported(): Boolean {
        val sm = appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        return sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null
    }

    fun hasPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACTIVITY_RECOGNITION) ==
            PackageManager.PERMISSION_GRANTED

    /** Today's steps, or null when unsupported / no permission / no reading. */
    suspend fun todaySteps(zone: ZoneId = ZoneId.systemDefault()): Long? = withContext(Dispatchers.IO) {
        if (!isSupported() || !hasPermission()) return@withContext null
        val counter = readCounter() ?: return@withContext loadState()
            ?.takeIf { it.day == LocalDate.now(zone).toString() }?.steps()
        mutex.withLock {
            val day = LocalDate.now(zone).toString()
            val state = StepCounterState.next(loadState(), day, counter)
            saveState(state)
            Log.i(TAG, "Step sensor: counter=$counter steps today=${state.steps()}")
            state.steps()
        }
    }

    /**
     * Live stream of today's steps while collected. Registers with zero report latency so the
     * sensor delivers every step batch immediately instead of buffering it for minutes.
     */
    fun liveSteps(zone: ZoneId = ZoneId.systemDefault()): Flow<Long> = callbackFlow {
        if (!isSupported() || !hasPermission()) {
            close()
            return@callbackFlow
        }
        val sm = appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val day = LocalDate.now(zone).toString()
                val steps = synchronized(this@StepSensorReader) {
                    val state = StepCounterState.next(loadState(), day, e.values[0])
                    saveState(state)
                    state.steps()
                }
                trySend(steps)
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) = Unit
        }
        sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI, 0)
        // Ask the hardware to deliver anything it has buffered right now.
        sm.flush(listener)
        awaitClose { sm.unregisterListener(listener) }
    }.flowOn(Dispatchers.Default)

    private suspend fun readCounter(): Float? = withTimeoutOrNull(3_000) {
        suspendCancellableCoroutine { cont ->
            val sm = appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val sensor = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(e: SensorEvent) {
                    sm.unregisterListener(this)
                    if (cont.isActive) cont.resume(e.values[0])
                }
                override fun onAccuracyChanged(s: Sensor?, a: Int) = Unit
            }
            if (!sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)) {
                if (cont.isActive) cont.resume(null)
            }
            cont.invokeOnCancellation { sm.unregisterListener(listener) }
        }
    }

    private fun loadState(): StepCounterState? {
        val day = prefs.getString("day", null) ?: return null
        return StepCounterState(
            day,
            prefs.getFloat("baseline", 0f),
            prefs.getLong("acc", 0),
            prefs.getFloat("last", 0f),
        )
    }

    private fun saveState(s: StepCounterState) {
        prefs.edit()
            .putString("day", s.day).putFloat("baseline", s.baseline)
            .putLong("acc", s.accumulated).putFloat("last", s.lastCounter)
            .apply()
    }

    companion object {
        private const val TAG = "Vital"
    }
}
