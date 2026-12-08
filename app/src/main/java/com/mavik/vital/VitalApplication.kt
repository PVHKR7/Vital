package com.mavik.vital

import android.app.Application
import com.mavik.vital.data.AppContainer
import com.mavik.vital.data.metrics.MetricsRefreshWorker

class VitalApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        MetricsRefreshWorker.schedule(this)
    }
}
