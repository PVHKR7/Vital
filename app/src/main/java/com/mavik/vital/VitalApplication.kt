package com.mavik.vital

import android.app.Application
import com.mavik.vital.data.AppContainer

class VitalApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
