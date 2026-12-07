package com.mavik.vital.data

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.mavik.vital.data.auth.AuthRepository
import com.mavik.vital.data.days.DayRepository
import com.mavik.vital.data.sleep.SleepController
import com.mavik.vital.data.sleep.SleepNotifier
import com.mavik.vital.data.sleep.SleepPrefs
import com.mavik.vital.data.sleep.SleepRepository

/**
 * Manual dependency container (no DI framework). Instantiated once in [com.mavik.vital.VitalApplication].
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val authRepository: AuthRepository by lazy {
        AuthRepository(FirebaseAuth.getInstance(), appContext)
    }

    val dayRepository: DayRepository by lazy {
        DayRepository(FirebaseFirestore.getInstance())
    }

    val sleepRepository: SleepRepository by lazy {
        SleepRepository(FirebaseFirestore.getInstance())
    }

    val sleepPrefs: SleepPrefs by lazy { SleepPrefs(appContext) }

    val sleepController: SleepController by lazy {
        SleepController(sleepRepository, sleepPrefs, SleepNotifier(appContext))
    }
}
