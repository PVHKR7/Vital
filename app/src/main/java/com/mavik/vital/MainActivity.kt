package com.mavik.vital

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.mavik.vital.ui.AppRoot
import com.mavik.vital.ui.theme.VitalTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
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
