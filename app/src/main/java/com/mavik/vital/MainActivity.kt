package com.mavik.vital

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.google.firebase.auth.FirebaseAuth
import com.mavik.vital.ui.AppRoot
import com.mavik.vital.ui.theme.VitalTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        // Auth state is known synchronously; do not wait for Firestore data (§9).
        val authKnown = booleanArrayOf(false)
        FirebaseAuth.getInstance().addAuthStateListener {
            authKnown[0] = true
        }
        // Also mark known if Firebase already has a cached user / null.
        authKnown[0] = true
        splash.setKeepOnScreenCondition { !authKnown[0] }

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as VitalApplication).container
        setContent {
            VitalTheme {
                AppRoot(container = container)
            }
        }
    }
}
