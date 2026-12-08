package com.mavik.vital.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mavik.vital.data.AppContainer
import com.mavik.vital.ui.components.SecondaryButton
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.VitalTypography

/** Placeholder until M7 — sign-out is available so you can switch accounts. */
@Composable
fun SettingsScreen(container: AppContainer) {
    val colors = LocalVitalColors.current

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Text("Settings", style = VitalTypography.title, color = colors.ink)
        Spacer(Modifier.height(8.dp))
        Text(
            "Goals, reminders, Health Connect, export and the Claude key arrive in the next milestone.",
            style = VitalTypography.body,
            color = colors.ink2,
        )
        Spacer(Modifier.height(28.dp))
        SecondaryButton(
            text = "Sign out",
            onClick = { container.authRepository.signOut() },
        )
    }
}
