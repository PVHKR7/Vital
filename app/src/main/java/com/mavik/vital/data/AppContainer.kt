package com.mavik.vital.data

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.mavik.vital.BuildConfig
import com.mavik.vital.data.ai.AiPrefs
import com.mavik.vital.data.ai.BodyAnalysisRunner
import com.mavik.vital.data.analyses.AnalysisRepository
import com.mavik.vital.data.auth.AuthRepository
import com.mavik.vital.data.checklist.ChecklistRepository
import com.mavik.vital.data.days.DayRepository
import com.mavik.vital.data.export.ExportRepository
import com.mavik.vital.data.health.HealthConnectStepsReader
import com.mavik.vital.data.health.StepSensorReader
import com.mavik.vital.data.measurements.MeasurementRepository
import com.mavik.vital.data.metrics.MetricsSync
import com.mavik.vital.data.photos.PhotoStore
import com.mavik.vital.data.profile.ProfileRepository
import com.mavik.vital.data.sleep.SleepController
import com.mavik.vital.data.sleep.SleepNotifier
import com.mavik.vital.data.sleep.SleepPrefs
import com.mavik.vital.data.sleep.SleepRepository
import com.mavik.vital.data.usage.UsageStatsScreenTimeReader
import com.mavik.vital.data.workouts.WorkoutRepository
import com.mavik.vital.data.account.AccountDeleter
import com.mavik.vital.domain.ai.AiClientFactory
import com.mavik.vital.domain.ai.createSharedOkHttpClient

/**
 * Manual dependency container (no DI framework). Instantiated once in [com.mavik.vital.VitalApplication].
 */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    val authRepository: AuthRepository by lazy {
        AuthRepository(FirebaseAuth.getInstance(), appContext)
    }

    val dayRepository: DayRepository by lazy { DayRepository(firestore) }

    val profileRepository: ProfileRepository by lazy { ProfileRepository(firestore) }

    val measurementRepository: MeasurementRepository by lazy { MeasurementRepository(firestore) }

    val analysisRepository: AnalysisRepository by lazy { AnalysisRepository(firestore) }

    val sleepRepository: SleepRepository by lazy { SleepRepository(firestore) }

    val sleepPrefs: SleepPrefs by lazy { SleepPrefs(appContext) }

    val sleepController: SleepController by lazy {
        SleepController(sleepRepository, sleepPrefs, SleepNotifier(appContext))
    }

    val healthConnectStepsReader: HealthConnectStepsReader by lazy {
        HealthConnectStepsReader(appContext)
    }

    val stepSensorReader: StepSensorReader by lazy { StepSensorReader(appContext) }

    val usageStatsScreenTimeReader: UsageStatsScreenTimeReader by lazy {
        UsageStatsScreenTimeReader(appContext)
    }

    val metricsSync: MetricsSync by lazy {
        MetricsSync(dayRepository, healthConnectStepsReader, usageStatsScreenTimeReader, stepSensorReader)
    }

    val habitRepository: ChecklistRepository by lazy {
        ChecklistRepository(firestore, ChecklistRepository.HABITS)
    }

    val medicineRepository: ChecklistRepository by lazy {
        ChecklistRepository(firestore, ChecklistRepository.MEDICINES)
    }

    val workoutRepository: WorkoutRepository by lazy { WorkoutRepository(firestore) }

    val photoStore: PhotoStore by lazy { PhotoStore(appContext) }

    val accountDeleter: AccountDeleter by lazy {
        AccountDeleter(appContext, firestore, authRepository, photoStore, aiPrefs, sleepPrefs)
    }

    val aiPrefs: AiPrefs by lazy { AiPrefs(appContext) }

    val okHttpClient by lazy { createSharedOkHttpClient(debug = BuildConfig.DEBUG) }

    val aiClientFactory: AiClientFactory by lazy {
        AiClientFactory(aiPrefs, okHttpClient)
    }

    val bodyAnalysisRunner: BodyAnalysisRunner by lazy {
        BodyAnalysisRunner(
            aiPrefs = aiPrefs,
            aiClientFactory = aiClientFactory,
            analysisRepository = analysisRepository,
            measurementRepository = measurementRepository,
            dayRepository = dayRepository,
            workoutRepository = workoutRepository,
            sleepRepository = sleepRepository,
            profileRepository = profileRepository,
            photoStore = photoStore,
        )
    }

    val exportRepository: ExportRepository by lazy {
        ExportRepository(
            profileRepository = profileRepository,
            dayRepository = dayRepository,
            sleepRepository = sleepRepository,
            workoutRepository = workoutRepository,
            habitRepository = habitRepository,
            medicineRepository = medicineRepository,
        )
    }
}
