package com.mavik.vital.ui.insights

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mavik.vital.data.AppContainer
import com.mavik.vital.data.checklist.ChecklistRepository
import com.mavik.vital.data.checklist.TrackedItem
import com.mavik.vital.data.days.DayData
import com.mavik.vital.data.days.DayRepository
import com.mavik.vital.data.days.average
import com.mavik.vital.data.profile.Goals
import com.mavik.vital.data.profile.Profile
import com.mavik.vital.data.profile.ProfileRepository
import com.mavik.vital.data.sleep.SleepRepository
import com.mavik.vital.data.sleep.SleepSession
import com.mavik.vital.data.workouts.Workout
import com.mavik.vital.data.workouts.WorkoutRepository
import com.mavik.vital.domain.insights.DatedValue
import com.mavik.vital.domain.insights.InsightRange
import com.mavik.vital.domain.insights.averageInt
import com.mavik.vital.domain.insights.averageOf
import com.mavik.vital.domain.insights.movingAverage
import com.mavik.vital.domain.insights.monthlyAverages
import com.mavik.vital.domain.insights.rangeStart
import com.mavik.vital.domain.insights.weeklyAverages
import com.mavik.vital.domain.insights.weeklySums
import com.mavik.vital.domain.sleep.mainSessionFor
import com.mavik.vital.domain.sleep.totalMinutesFor
import com.mavik.vital.domain.streak.bestStreak
import com.mavik.vital.domain.streak.checkedDatesFor
import com.mavik.vital.domain.streak.currentStreak
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.ZoneId

data class HabitStreakSummary(
    val id: String,
    val name: String,
    val current: Int,
    val best: Int,
)

data class InsightsUi(
    val range: InsightRange,
    val weight: List<DatedValue>,
    val weightMa: List<DatedValue>,
    val weightWeeklyAvg: Double?,
    val weightMonthlyAvg: Double?,
    val bpSys: List<DatedValue>,
    val bpDia: List<DatedValue>,
    val bpPulse: List<DatedValue>,
    val steps: List<DatedValue>,
    val stepsWeeklyAvg: Int?,
    val water: List<DatedValue>,
    val waterWeeklyAvg: Int?,
    val sleepMinutes: List<DatedValue>,
    val sleepQuality: List<DatedValue>,
    val sleepWeeklyAvgHours: Double?,
    val screen: List<DatedValue>,
    val mood: List<DatedValue>,
    val energy: List<DatedValue>,
    val stress: List<DatedValue>,
    val workoutsPerWeek: List<DatedValue>,
    val habitStreaks: List<HabitStreakSummary>,
    val stepsGoalStreak: Int,
    val stepsGoalBest: Int,
    val waterGoalStreak: Int,
    val waterGoalBest: Int,
    val stepsGoal: Int,
    val waterGoal: Int,
)

@OptIn(ExperimentalCoroutinesApi::class)
class InsightsViewModel(
    private val uid: String,
    private val dayRepository: DayRepository,
    private val sleepRepository: SleepRepository,
    private val workoutRepository: WorkoutRepository,
    private val habitRepository: ChecklistRepository,
    private val profileRepository: ProfileRepository,
) : ViewModel() {

    private val _range = MutableStateFlow(InsightRange.D30)
    val range: StateFlow<InsightRange> = _range.asStateFlow()

    private val allDays: StateFlow<List<DayData>> = dayRepository.observeAllDays(uid)
        .catch { Log.e(TAG, "Insights days failed", it); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val habits: StateFlow<List<TrackedItem>> = habitRepository.observeActive(uid)
        .catch { Log.e(TAG, "Insights habits failed", it); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val profile: StateFlow<Profile> = profileRepository.observe(uid)
        .catch { Log.e(TAG, "Insights profile failed", it); emit(Profile()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Profile())

    private val windowBounds = combine(_range, allDays) { range, days ->
        val end = LocalDate.now()
        val earliest = days.minOfOrNull { LocalDate.parse(it.date) }
        val start = rangeStart(range, end, earliest)
        start to end
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        LocalDate.now().minusDays(29) to LocalDate.now(),
    )

    private val sleepInRange: StateFlow<List<SleepSession>> = windowBounds
        .flatMapLatest { (start, end) ->
            sleepRepository.observeSessionsWakingBetween(uid, start.toString(), end.toString())
        }
        .catch { Log.e(TAG, "Insights sleep failed", it); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val workoutsInRange: StateFlow<List<Workout>> = windowBounds
        .flatMapLatest { (start, end) ->
            workoutRepository.observeBetween(uid, start.toString(), end.toString())
        }
        .catch { Log.e(TAG, "Insights workouts failed", it); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private data class InsightsInputs(
        val range: InsightRange,
        val days: List<DayData>,
        val sleep: List<SleepSession>,
        val workouts: List<Workout>,
        val habits: List<TrackedItem>,
    )

    val ui: StateFlow<InsightsUi> = combine(
        combine(_range, allDays, sleepInRange, workoutsInRange, habits) { range, days, sleep, workouts, habitItems ->
            InsightsInputs(range, days, sleep, workouts, habitItems)
        },
        profile,
    ) { inputs, profile ->
        buildUi(inputs.range, inputs.days, inputs.sleep, inputs.workouts, inputs.habits, profile.goals)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        buildUi(InsightRange.D30, emptyList(), emptyList(), emptyList(), emptyList(), Goals()),
    )

    fun setRange(range: InsightRange) {
        _range.value = range
    }

    private fun buildUi(
        range: InsightRange,
        allDays: List<DayData>,
        sleep: List<SleepSession>,
        workouts: List<Workout>,
        habitItems: List<TrackedItem>,
        goals: Goals,
    ): InsightsUi {
        val end = LocalDate.now()
        val earliest = allDays.minOfOrNull { LocalDate.parse(it.date) }
        val start = rangeStart(range, end, earliest)
        val days = allDays.filter {
            val d = LocalDate.parse(it.date)
            !d.isBefore(start) && !d.isAfter(end)
        }

        val weight = days.mapNotNull { day ->
            day.morningWeight?.kg?.let { DatedValue(LocalDate.parse(day.date), it) }
        }
        val steps = days.mapNotNull { day ->
            day.steps?.count?.let { DatedValue(LocalDate.parse(day.date), it.toDouble()) }
        }
        val water = days.mapNotNull { day ->
            day.waterTotalMl.takeIf { it > 0 }?.let { DatedValue(LocalDate.parse(day.date), it.toDouble()) }
        }
        val screen = days.mapNotNull { day ->
            day.screenTime?.minutes?.let { DatedValue(LocalDate.parse(day.date), it.toDouble()) }
        }
        val mood = days.mapNotNull { day -> day.mood?.let { DatedValue(LocalDate.parse(day.date), it.toDouble()) } }
        val energy = days.mapNotNull { day -> day.energy?.let { DatedValue(LocalDate.parse(day.date), it.toDouble()) } }
        val stress = days.mapNotNull { day -> day.stress?.let { DatedValue(LocalDate.parse(day.date), it.toDouble()) } }

        val bpSys = mutableListOf<DatedValue>()
        val bpDia = mutableListOf<DatedValue>()
        val bpPulse = mutableListOf<DatedValue>()
        for (day in days) {
            val avg = (day.morningBp + day.eveningBp).average() ?: continue
            val date = LocalDate.parse(day.date)
            bpSys += DatedValue(date, avg.sys.toDouble())
            bpDia += DatedValue(date, avg.dia.toDouble())
            bpPulse += DatedValue(date, avg.pulse.toDouble())
        }

        val zone = ZoneId.systemDefault()
        val spansByWake = sleep.map { it.toSpan() }
        val sleepMinutes = mutableListOf<DatedValue>()
        val sleepQuality = mutableListOf<DatedValue>()
        var cursor = start
        while (!cursor.isAfter(end)) {
            val total = spansByWake.totalMinutesFor(cursor, zone)
            if (total > 0) sleepMinutes += DatedValue(cursor, total.toDouble())
            spansByWake.mainSessionFor(cursor, zone)?.quality?.let {
                sleepQuality += DatedValue(cursor, it.toDouble())
            }
            cursor = cursor.plusDays(1)
        }

        val workoutByDay = workouts.groupBy { it.date }.map { (key, list) ->
            DatedValue(LocalDate.parse(key), list.sumOf { it.minutes }.toDouble())
        }.sortedBy { it.date }

        val habitMaps = allDays.associate { it.date to it.habits }
        val habitStreaks = habitItems.map { item ->
            val dates = checkedDatesFor(item.id, habitMaps)
            HabitStreakSummary(
                id = item.id,
                name = item.name,
                current = currentStreak(dates, end),
                best = bestStreak(dates),
            )
        }

        val stepGoalDates = allDays.mapNotNull { day ->
            val c = day.steps?.count ?: return@mapNotNull null
            if (c >= goals.steps) LocalDate.parse(day.date) else null
        }.toSet()
        val waterGoalDates = allDays.mapNotNull { day ->
            if (day.waterTotalMl >= goals.waterMl) LocalDate.parse(day.date) else null
        }.toSet()

        return InsightsUi(
            range = range,
            weight = weight,
            weightMa = movingAverage(weight, 7),
            weightWeeklyAvg = averageOf(weeklyAverages(weight).map { it.value }),
            weightMonthlyAvg = averageOf(monthlyAverages(weight).map { it.value }),
            bpSys = bpSys,
            bpDia = bpDia,
            bpPulse = bpPulse,
            steps = steps,
            stepsWeeklyAvg = averageInt(weeklyAverages(steps).map { kotlin.math.round(it.value).toInt() }),
            water = water,
            waterWeeklyAvg = averageInt(weeklyAverages(water).map { kotlin.math.round(it.value).toInt() }),
            sleepMinutes = sleepMinutes,
            sleepQuality = sleepQuality,
            sleepWeeklyAvgHours = averageOf(weeklyAverages(sleepMinutes).map { it.value / 60.0 }),
            screen = screen,
            mood = mood,
            energy = energy,
            stress = stress,
            workoutsPerWeek = weeklySums(workoutByDay),
            habitStreaks = habitStreaks,
            stepsGoalStreak = currentStreak(stepGoalDates, end),
            stepsGoalBest = bestStreak(stepGoalDates),
            waterGoalStreak = currentStreak(waterGoalDates, end),
            waterGoalBest = bestStreak(waterGoalDates),
            stepsGoal = goals.steps,
            waterGoal = goals.waterMl,
        )
    }

    companion object {
        private const val TAG = "Vital"

        fun factory(uid: String, container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                InsightsViewModel(
                    uid = uid,
                    dayRepository = container.dayRepository,
                    sleepRepository = container.sleepRepository,
                    workoutRepository = container.workoutRepository,
                    habitRepository = container.habitRepository,
                    profileRepository = container.profileRepository,
                )
            }
        }
    }
}
