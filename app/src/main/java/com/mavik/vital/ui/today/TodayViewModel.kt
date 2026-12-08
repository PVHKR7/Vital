package com.mavik.vital.ui.today

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.Timestamp
import com.mavik.vital.data.AppContainer
import com.mavik.vital.data.checklist.ChecklistRepository
import com.mavik.vital.data.checklist.TrackedItem
import com.mavik.vital.data.days.DayData
import com.mavik.vital.data.days.DayRepository
import com.mavik.vital.data.health.HealthConnectStatus
import com.mavik.vital.data.health.HealthConnectStepsReader
import com.mavik.vital.data.metrics.MetricsSync
import com.mavik.vital.data.measurements.CheckInReminderScheduler
import com.mavik.vital.data.measurements.MeasurementRepository
import com.mavik.vital.data.profile.Profile
import com.mavik.vital.data.profile.ProfileRepository
import com.mavik.vital.data.sleep.OpenSessionRef
import com.mavik.vital.domain.body.CheckInDueStatus
import com.mavik.vital.domain.body.checkInDueStatus
import com.mavik.vital.data.sleep.SleepController
import com.mavik.vital.data.sleep.SleepPrefs
import com.mavik.vital.data.sleep.SleepRepository
import com.mavik.vital.data.sleep.SleepSession
import com.mavik.vital.data.usage.UsageStatsScreenTimeReader
import com.mavik.vital.data.workouts.Workout
import com.mavik.vital.data.workouts.WorkoutRepository
import com.mavik.vital.domain.streak.checkedDatesFor
import com.mavik.vital.domain.streak.currentStreak
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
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

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class TodayViewModel(
    private val uid: String,
    private val dayRepository: DayRepository,
    private val sleepRepository: SleepRepository,
    private val sleepPrefs: SleepPrefs,
    private val sleepController: SleepController,
    private val metricsSync: MetricsSync,
    private val stepsReader: HealthConnectStepsReader,
    private val stepSensor: com.mavik.vital.data.health.StepSensorReader,
    private val screenTimeReader: UsageStatsScreenTimeReader,
    private val habitRepository: ChecklistRepository,
    private val medicineRepository: ChecklistRepository,
    private val workoutRepository: WorkoutRepository,
    private val profileRepository: ProfileRepository,
    private val measurementRepository: MeasurementRepository,
    private val appContext: android.content.Context,
) : ViewModel() {

    private val _dayKey = MutableStateFlow(LocalDate.now().toString())
    val dayKey: StateFlow<String> = _dayKey.asStateFlow()

    val profile: StateFlow<Profile> = profileRepository.observe(uid)
        .catch { Log.e(TAG, "Profile failed", it); emit(Profile()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Profile())

    private val measurements = measurementRepository.observeAll(uid)
        .catch { Log.e(TAG, "Measurements failed", it); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val checkInDue: StateFlow<CheckInDueStatus> = combine(profile, measurements) { profile, list ->
        val last = list.maxByOrNull { it.date }?.date?.let { LocalDate.parse(it) }
        checkInDueStatus(last, profile.checkInIntervalDays)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CheckInDueStatus.FirstDue)

    /**
     * Cached day docs by key so date-arrow / AnimatedContent never flash empty while
     * Firestore re-subscribes, and so yesterday/tomorrow are warm after a cold start.
     */
    private val _daysByKey = MutableStateFlow<Map<String, DayData>>(emptyMap())
    val daysByKey: StateFlow<Map<String, DayData>> = _daysByKey.asStateFlow()

    val dayData: StateFlow<DayData?> = combine(_dayKey, _daysByKey) { key, map -> map[key] }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Local open session (DataStore): instant, works offline and after reboot. */
    val openSleep: StateFlow<OpenSessionRef?> = sleepPrefs.openSession
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _sleepByKey = MutableStateFlow<Map<String, List<SleepSession>>>(emptyMap())
    val sleepByKey: StateFlow<Map<String, List<SleepSession>>> = _sleepByKey.asStateFlow()
    val sleepSessions: StateFlow<List<SleepSession>> = combine(_dayKey, _sleepByKey) { key, map ->
        map[key].orEmpty()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** The session that just ended and still needs a quality rating. */
    val pendingQuality: StateFlow<SleepSession?> = sleepPrefs.pendingQualityId
        .flatMapLatest { id -> if (id == null) flowOf(null) else sleepRepository.observeSession(uid, id) }
        .catch { Log.e(TAG, "Pending quality failed", it); emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _workoutsByKey = MutableStateFlow<Map<String, List<Workout>>>(emptyMap())
    val workoutsByKey: StateFlow<Map<String, List<Workout>>> = _workoutsByKey.asStateFlow()
    val workouts: StateFlow<List<Workout>> = combine(_dayKey, _workoutsByKey) { key, map ->
        map[key].orEmpty()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val habits: StateFlow<List<TrackedItem>> = habitRepository.observeActive(uid)
        .catch { Log.e(TAG, "Habits failed", it); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val medicines: StateFlow<List<TrackedItem>> = medicineRepository.observeActive(uid)
        .catch { Log.e(TAG, "Medicines failed", it); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Day docs used for streak maths (last [STREAK_LOOKBACK_DAYS] through selected day). */
    private val streakDays: StateFlow<List<DayData>> = _dayKey
        .flatMapLatest { key ->
            val end = LocalDate.parse(key)
            val start = end.minusDays(STREAK_LOOKBACK_DAYS)
            dayRepository.observeDaysInRange(uid, start, end)
        }
        .catch { Log.e(TAG, "Streak days failed", it); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val habitStreaks: StateFlow<Map<String, Int>> = combine(habits, streakDays, _dayKey) { items, days, key ->
        streaksFor(items, days.associate { it.date to it.habits }, LocalDate.parse(key))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val medicineStreaks: StateFlow<Map<String, Int>> = combine(medicines, streakDays, _dayKey) { items, days, key ->
        streaksFor(items, days.associate { it.date to it.medicines }, LocalDate.parse(key))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private val _stepsAccess = MutableStateFlow(
        StepsAccess(stepsReader.status(), hasPermission = false),
    )
    val stepsAccess: StateFlow<StepsAccess> = _stepsAccess.asStateFlow()

    private val _screenTimeAccess = MutableStateFlow(ScreenTimeAccess(screenTimeReader.hasPermission()))
    val screenTimeAccess: StateFlow<ScreenTimeAccess> = _screenTimeAccess.asStateFlow()

    val healthConnectPermissions: Set<String> = stepsReader.permissions
    fun healthConnectPermissionContract() = stepsReader.permissionContract()
    fun healthConnectInstallIntent() = stepsReader.installOrUpdateIntent()
    fun healthConnectManageDataIntent() = stepsReader.manageDataIntent()
    fun usageAccessSettingsIntent() = screenTimeReader.usageAccessSettingsIntent()

    private var pendingWaterMl: Int = 0
    private var pendingWaterAt: Timestamp? = null
    private val metricsRefreshRequests = MutableSharedFlow<String>(extraBufferCapacity = 1)
    private var stepsPollJob: Job? = null

    init {
        viewModelScope.launch {
            _dayKey.flatMapLatest { key ->
                dayRepository.observeDay(uid, key).map { key to it }
            }.collect { (key, data) ->
                if (data != null) {
                    _daysByKey.update { it + (key to data) }
                }
            }
        }
        viewModelScope.launch {
            _dayKey.flatMapLatest { key ->
                sleepRepository.observeSessionsWakingOn(uid, key)
                    .catch { Log.e(TAG, "Sleep sessions failed", it); emit(emptyList()) }
                    .map { key to it }
            }.collect { (key, sessions) ->
                _sleepByKey.update { it + (key to sessions) }
            }
        }
        viewModelScope.launch {
            _dayKey.flatMapLatest { key ->
                workoutRepository.observeForDay(uid, key)
                    .catch { Log.e(TAG, "Workouts failed", it); emit(emptyList()) }
                    .map { key to it }
            }.collect { (key, list) ->
                _workoutsByKey.update { it + (key to list) }
            }
        }
        // Prefetch neighbours so left/right arrows show data immediately.
        viewModelScope.launch {
            _dayKey.collectLatest { key ->
                val center = LocalDate.parse(key)
                prefetchDay(center.minusDays(1))
                prefetchDay(center.plusDays(1))
            }
        }
        viewModelScope.launch {
            sleepRepository.observeOpenSession(uid)
                .catch { Log.e(TAG, "Open session sync failed", it) }
                .collect { sleepController.syncWith(it) }
        }
        viewModelScope.launch {
            combine(profile, measurements) { p, list -> p to list }.collect { (p, list) ->
                val last = list.maxByOrNull { it.date }?.date?.let { LocalDate.parse(it) }
                CheckInReminderScheduler.sync(
                    appContext,
                    lastCheckInDate = last,
                    intervalDays = p.checkInIntervalDays,
                    morningTimeHHmm = p.reminders.morningWeight,
                )
            }
        }
        viewModelScope.launch {
            metricsRefreshRequests
                .debounce(300)
                .collect { key ->
                    try {
                        metricsSync.refresh(uid, key)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e(TAG, "Metrics refresh failed", e)
                    }
                }
        }
        refreshPermissionStatus()
        viewModelScope.launch {
            try {
                metricsSync.refresh(uid, _dayKey.value, force = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Initial metrics refresh failed", e)
            }
        }
    }

    private suspend fun prefetchDay(date: LocalDate) {
        val key = date.toString()
        if (_daysByKey.value.containsKey(key)) return
        try {
            dayRepository.getDay(uid, key)?.let { data ->
                _daysByKey.update { it + (key to data) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Prefetch day $key failed", e)
        }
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
        val key = _dayKey.value
        viewModelScope.launch {
            try {
                // Always force when Today becomes visible — 5‑min cache made walks look "stuck".
                metricsSync.refresh(uid, key, force = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Metrics refresh on visible failed", e)
            }
        }
        startStepsPolling()
    }

    fun onScreenHidden() {
        stepsPollJob?.cancel()
        stepsPollJob = null
    }

    /**
     * While Today is open: follow the phone's step sensor live (writes at most every 3 s), and
     * re-pull Health Connect every minute as the fallback source.
     */
    private fun startStepsPolling() {
        if (stepsPollJob?.isActive == true) return
        stepsPollJob = viewModelScope.launch {
            launch {
                var lastWriteMs = 0L
                var lastWritten = -1L
                try {
                    stepSensor.liveSteps().collect { steps ->
                        val key = LocalDate.now().toString()
                        val now = System.currentTimeMillis()
                        if (steps != lastWritten && now - lastWriteMs >= LIVE_WRITE_MS) {
                            lastWriteMs = now
                            lastWritten = steps
                            runCatching {
                                dayRepository.setAutoSteps(uid, key, steps.toInt(), "step_sensor")
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Live steps failed", e)
                }
            }
            while (isActive) {
                delay(STEPS_POLL_MS)
                val key = _dayKey.value
                if (key != LocalDate.now().toString()) continue
                try {
                    metricsSync.refresh(uid, key, force = true)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Steps poll failed", e)
                }
            }
        }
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

    fun needsActivityRecognition(): Boolean =
        stepSensor.isSupported() && !stepSensor.hasPermission()

    fun refreshAutoMetrics() {
        metricsRefreshRequests.tryEmit(_dayKey.value)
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

    fun setMoodEnergyStress(mood: Int?, energy: Int?, stress: Int?) {
        write { dayRepository.setMoodEnergyStress(uid, _dayKey.value, mood, energy, stress) }
    }

    fun setFood(cleanScore: Int, proteinG: Int?) {
        write { dayRepository.setFood(uid, _dayKey.value, cleanScore, proteinG) }
    }

    fun setOutdoorMinutes(minutes: Int) {
        write { dayRepository.setOutdoorMinutes(uid, _dayKey.value, minutes) }
    }

    fun setJournal(text: String) {
        write { dayRepository.setJournal(uid, _dayKey.value, text) }
    }

    fun setHabitChecked(id: String, checked: Boolean) {
        write { dayRepository.setChecklistChecked(uid, _dayKey.value, "habits", id, checked) }
    }

    fun setMedicineChecked(id: String, checked: Boolean) {
        write { dayRepository.setChecklistChecked(uid, _dayKey.value, "medicines", id, checked) }
    }

    fun addHabit(name: String) {
        write { habitRepository.add(uid, name, order = habits.value.size) }
    }

    fun archiveHabit(id: String) {
        write { habitRepository.archive(uid, id) }
    }

    fun addMedicine(name: String) {
        write { medicineRepository.add(uid, name, order = medicines.value.size) }
    }

    fun archiveMedicine(id: String) {
        write { medicineRepository.archive(uid, id) }
    }

    fun addWorkout(type: String, minutes: Int, effort: Int, note: String) {
        write { workoutRepository.add(uid, _dayKey.value, type, minutes, effort, note) }
    }

    fun updateWorkout(id: String, type: String, minutes: Int, effort: Int, note: String) {
        write { workoutRepository.update(uid, id, type, minutes, effort, note) }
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
        private const val LIVE_WRITE_MS = 3_000L
        private const val TAG = "Vital"
        private const val STREAK_LOOKBACK_DAYS = 180L
        private const val STEPS_POLL_MS = 60_000L

        private fun streaksFor(
            items: List<TrackedItem>,
            checksByDay: Map<String, Map<String, Boolean>>,
            asOf: LocalDate,
        ): Map<String, Int> = items.associate { item ->
            item.id to currentStreak(checkedDatesFor(item.id, checksByDay), asOf)
        }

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
                    stepSensor = container.stepSensorReader,
                    screenTimeReader = container.usageStatsScreenTimeReader,
                    habitRepository = container.habitRepository,
                    medicineRepository = container.medicineRepository,
                    workoutRepository = container.workoutRepository,
                    profileRepository = container.profileRepository,
                    measurementRepository = container.measurementRepository,
                    appContext = container.appContext,
                )
            }
        }
    }
}
