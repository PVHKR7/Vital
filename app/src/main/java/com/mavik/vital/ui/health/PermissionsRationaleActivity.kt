package com.mavik.vital.ui.health

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.VitalTheme
import com.mavik.vital.ui.theme.VitalTypography

/**
 * Shown by Health Connect when the user taps "privacy policy" / permission usage.
 * Required by the Health Connect permissions-rationale contract (AGENTS.md §5.1).
 */
class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VitalTheme {
                val colors = LocalVitalColors.current
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp)
                        .padding(top = 48.dp),
                ) {
                    Text("Vital & your health data", style = VitalTypography.title, color = colors.ink)
                    Text(
                        "Vital is a personal tracker for one person — you. It can read your daily " +
                            "step count from Health Connect so you don't have to type it in.\n\n" +
                            "Steps stay on this phone and in your private Firebase account. " +
                            "Vital never sells health data and never shares it with other apps.\n\n" +
                            "You can revoke Health Connect access any time in system settings. " +
                            "You can also enter steps manually instead.",
                        style = VitalTypography.body,
                        color = colors.ink2,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                }
            }
        }
    }
}
