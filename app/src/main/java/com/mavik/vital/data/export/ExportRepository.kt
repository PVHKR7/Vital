package com.mavik.vital.data.export

import com.mavik.vital.data.checklist.ChecklistRepository
import com.mavik.vital.data.days.DayRepository
import com.mavik.vital.data.profile.ProfileRepository
import com.mavik.vital.data.sleep.SleepRepository
import com.mavik.vital.data.workouts.WorkoutRepository
import com.mavik.vital.domain.export.buildExportJson
import com.mavik.vital.domain.export.flattenDaysToCsv
import java.time.Instant

class ExportRepository(
    private val profileRepository: ProfileRepository,
    private val dayRepository: DayRepository,
    private val sleepRepository: SleepRepository,
    private val workoutRepository: WorkoutRepository,
    private val habitRepository: ChecklistRepository,
    private val medicineRepository: ChecklistRepository,
) {
    suspend fun exportJson(uid: String): String {
        val profile = profileRepository.get(uid)
        val days = dayRepository.fetchAll(uid)
        val sleep = sleepRepository.fetchAll(uid)
        val workouts = workoutRepository.fetchAll(uid)
        val habits = habitRepository.fetchAll(uid)
        val medicines = medicineRepository.fetchAll(uid)
        return buildExportJson(
            exportedAt = Instant.now(),
            profile = profile,
            days = days,
            sleep = sleep,
            workouts = workouts,
            habits = habits,
            medicines = medicines,
        )
    }

    suspend fun exportCsv(uid: String): String {
        val days = dayRepository.fetchAll(uid)
        val sleep = sleepRepository.fetchAll(uid)
            .filter { it.wakeDate != null }
            .groupBy { it.wakeDate!! }
        val workouts = workoutRepository.fetchAll(uid).groupBy { it.date }
        return flattenDaysToCsv(days, sleep, workouts)
    }
}
