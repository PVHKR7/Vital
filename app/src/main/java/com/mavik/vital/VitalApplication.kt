package com.mavik.vital

import android.app.Application
import android.os.StrictMode
import com.mavik.vital.data.AppContainer
import com.mavik.vital.data.metrics.MetricsRefreshWorker

class VitalApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .detectNetwork()
                    .penaltyLog()
                    .build(),
            )
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder()
                    .detectLeakedClosableObjects()
                    .penaltyLog()
                    .build(),
            )
        }
        super.onCreate()
        // AppContainer is lazy for heavy deps; constructing it here only sets Context.
        container = AppContainer(this)
        MetricsRefreshWorker.schedule(this)
    }
}
