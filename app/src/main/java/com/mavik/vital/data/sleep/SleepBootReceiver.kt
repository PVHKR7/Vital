package com.mavik.vital.data.sleep

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mavik.vital.VitalApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Re-posts the ongoing sleep notification after reboot or app update. */
class SleepBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val controller = (context.applicationContext as VitalApplication).container.sleepController
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                controller.restoreNotification()
            } finally {
                pending.finish()
            }
        }
    }
}
