package com.mavik.vital.data.sleep

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.mavik.vital.VitalApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Handles the notification's "I'm awake" action without opening the app. */
class SleepActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_WAKE) return
        val controller = (context.applicationContext as VitalApplication).container.sleepController
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                if (uid != null) controller.wakeUp(uid, fromNotification = true)
            } catch (e: Exception) {
                Log.e("Vital", "Ending sleep from notification failed", e)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_WAKE = "com.mavik.vital.action.WAKE_UP"
    }
}
