package com.mavik.vital.ui.today

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.Timestamp
import com.mavik.vital.data.AppContainer
import com.mavik.vital.data.days.DayData
import com.mavik.vital.data.days.DayRepository
import com.mavik.vital.data.health.HealthConnectStatus
import com.mavik.vital.data.health.HealthConnectStepsReader
import com.mavik.vital.data.metrics.MetricsSync
import com.mavik.vital.data.sleep.OpenSessionRef
import com.mavik.vital.data.sleep.SleepController
import com.mavik.vital.data.sleep.SleepPrefs
import com.mavik.vital.data.sleep.SleepRepository
import com.mavik.vital.data.sleep.SleepSession
import com.mavik.vital.data.usage.UsageStatsScreenTimeReader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate

data class StepsAccess(
    val status: HealthConnectStatus,
    val hasPermission: Boolean,
)

data class ScreenTimeAccess(
    val hasPermission: Boolean,
)

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(
    private val uid: String,
    private val dayRepository: DayRepository,
    private val sleepRepository: SleepRepository,
    private val sleepPrefs: SleepPrefs,
    private val sleepController: SleepController,
    private val metricsSync: MetricsSync,
    private val stepsReader: HealthConnectStepsReader,
    private val screenTimeReader: UsageStatsScreenTimeReader,
) : ViewModel() {

    private val _dayKey = MutableStateFlow(LocalDate.now().toString())
    val dayKey: StateFlow<String> = _dayKey.asStateFlow()

    val dayData: StateFlow<DayData?> = _dayKey
        .flatMapLatest { key -> dayRepository.observeDay(uid, key) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Local open session (DataStore): instant, works offline and after reboot. */
    val openSleep: StateFlow<OpenSessionRef?> = sleepPrefs.openSession
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Sessions that woke up on the selected day (night + naps). */
    val sleepSessions: StateFlow<List<SleepSession>> = _dayKey
        .flatMapLatest { key -> sleepRepository.observeSessionsWakingOn(uid, key) }
        .catch { Log.e(TAG, "Sleep sessions failed", it); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** The session that just ended and still needs a quality rating. */
    val pendingQuality: StateFlow<SleepSession?> = sleepPrefs.pendingQualityId
        .flatMapLatest { id -> if (id == null) flowOf(null) else sleepRepository.observeSession(uid, id) }
        .catch { Log.e(TAG, "Pending quality failed", it); emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _stepsAccess = MutableStateFlow(
        StepsAccess(stepsReader.status(), hasPermission = false),
    )
    val stepsAccess: StateFlow<StepsAccess> = _stepsAccess.asStateFlow()

    private val _screenTimeAccess = MutableStateFlow(ScreenTimeAccess(screenTimeReader.hasPermission()))
    val screenTimeAccess: StateFlow<ScreenTimeAccess> = _screenTimeAccess.asStateFlow()

    val healthConnectPermissions: Set<String> = stepsReader.permissions
    fun healthConnectPermissionContract() = stepsReader.permissionContract()
    fun healthConnectInstallIntent() = stepsReader.installOrUpdateIntent()
    fun usageAccessSettingsIntent() = screenTimeReader.usageAccessSettingsIntent()

    private var pendingWaterMl: Int = 0
    private var pendingWaterAt: Timestamp? = null

    init {
        viewModelScope.launch {
            sleepRepository.observeOpenSession(uid)
                .catch { Log.e(TAG, "Open session sync failed", it) }
                .collect { sleepController.syncWith(it) }
        }
        refreshPermissionStatus()
    }

    fun previousDay() = shift(-1)
    fun nextDay() = shift(1)

    fun goToDate(date: LocalDate) {
        _dayKey.value = date.toString()
        refreshAutoMetrics()
    }

    private fun shift(days: Long) {
        _dayKey.value = LocalDate.parse(_dayKey.value).plusDays(days).toString()
        refreshAutoMetrics()
    }

    /** Re-check Health Connect / Usage Access and pull auto metrics for the selected day. */
    fun onScreenVisible() {
        refreshPermissionStatus()
        refreshAutoMetrics()
    }

    fun refreshPermissionStatus() {
        viewModelScope.launch {
            _stepsAccess.value = StepsAccess(
                status = stepsReader.status(),
                hasPermission = stepsReader.hasPermission(),
            )
            _screenTimeAccess.value = ScreenTimeAccess(screenTimeReader.hasPermission())
        }
    }

    fun refreshAutoMetrics() {
        val key = _dayKey.value
        write { metricsSync.refresh(uid, key) }
    }

    fun onHealthConnectPermissionResult(granted: Set<String>) {
        refreshPermissionStatus()
        if (granted.containsAll(healthConnectPermissions)) refreshAutoMetrics()
    }

    fun setWeight(session: String, kg: Double) {
        write { dayRepository.setWeight(uid, _dayKey.value, session, kg) }
    }

    fun addBpReading(session: String, sys: Int, dia: Int, pulse: Int) {
        write { dayRepository.addBpReading(uid, _dayKey.value, session, sys, dia, pulse) }
    }

    fun setSteps(count: Int) {
        write { dayRepository.setSteps(uid, _dayKey.value, count) }
    }

    fun setScreenTime(minutes: Int) {
        write { dayRepository.setScreenTime(uid, _dayKey.value, minutes) }
    }

    fun addWater(ml: Int) {
        val at = Timestamp.now()
        pendingWaterMl = ml
        pendingWaterAt = at
        write { dayRepository.addWater(uid, _dayKey.value, ml, at) }
    }

    fun undoLastWater() {
        val at = pendingWaterAt ?: return
        write { dayRepository.removeWater(uid, _dayKey.value, pendingWaterMl, at) }
        pendingWaterAt = null
    }

    fun setSleeping(sleeping: Boolean) {
        write {
            if (sleeping) sleepController.goToSleep(uid) else sleepController.wakeUp(uid, fromNotification = false)
        }
    }

    fun rateSleep(sessionId: String, quality: Int) {
        write { sleepController.rateQuality(uid, sessionId, quality) }
    }

    fun skipSleepQuality() {
        write { sleepController.skipQuality() }
    }

    fun editSleep(sessionId: String, start: Instant, end: Instant, quality: Int?) {
        write {
            sleepRepository.edit(uid, sessionId, start, end, quality)
            if (sessionId == pendingQuality.value?.id) sleepController.skipQuality()
        }
    }

    fun addSleep(start: Instant, end: Instant, quality: Int?) {
        write { sleepRepository.addFinished(uid, start, end, quality) }
    }

    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Write failed", e)
            }
        }
    }

    companion object {
        private const val TAG = "Vital"

        fun factory(uid: String, container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                TodayViewModel(
                    uid = uid,
                    dayRepository = container.dayRepository,
                    sleepRepository = container.sleepRepository,
                    sleepPrefs = container.sleepPrefs,
                    sleepController = container.sleepController,
                    metricsSync = container.metricsSync,
                    stepsReader = container.healthConnectStepsReader,
                    screenTimeReader = container.usageStatsScreenTimeReader,
                )
            }
        }
    }
}
