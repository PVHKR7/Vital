package com.mavik.vital.ui.today.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mavik.vital.data.DefaultGoals
import com.mavik.vital.data.days.CountValue
import com.mavik.vital.data.health.HealthConnectStatus
import com.mavik.vital.ui.components.MetricCard
import com.mavik.vital.ui.components.NumberField
import com.mavik.vital.ui.components.PrimaryButton
import com.mavik.vital.ui.components.SecondaryButton
import com.mavik.vital.ui.components.VitalSheet
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.theme.VitalTypography
import com.mavik.vital.ui.today.StepsAccess
import com.mavik.vital.ui.util.formatInt

@Composable
fun StepsCard(
    steps: CountValue?,
    access: StepsAccess,
    onSave: (Int) -> Unit,
    onRequestHealthConnect: () -> Unit,
    onInstallHealthConnect: () -> Unit,
    onOpenHealthConnectData: () -> Unit = {},
    modifier: Modifier = Modifier,
    goalSteps: Int = DefaultGoals.STEPS,
) {
    var showSheet by remember { mutableStateOf(false) }

    MetricCard(
        metric = Metric.STEPS,
        label = "Steps",
        modifier = modifier,
        onClick = { showSheet = true },
        showChevron = false,
    ) {
        val count = steps?.count
        GoalCardBody(
            metric = Metric.STEPS,
            value = count?.let { formatInt(it) },
            goalCaption = "of ${formatInt(goalSteps)}",
            progress = (count ?: 0).toFloat() / goalSteps.coerceAtLeast(1),
            source = steps?.source,
            updatedAt = steps?.updatedAt,
        )
    }

    if (showSheet) {
        StepsSheet(
            current = steps?.count,
            access = access,
            onSave = onSave,
            onRequestHealthConnect = onRequestHealthConnect,
            onInstallHealthConnect = onInstallHealthConnect,
            onOpenHealthConnectData = onOpenHealthConnectData,
            onDismiss = { showSheet = false },
        )
    }
}

@Composable
private fun StepsSheet(
    current: Int?,
    access: StepsAccess,
    onSave: (Int) -> Unit,
    onRequestHealthConnect: () -> Unit,
    onInstallHealthConnect: () -> Unit,
    onOpenHealthConnectData: () -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(current?.toString() ?: "") }
    val colors = LocalVitalColors.current

    VitalSheet(title = "Steps", onDismiss = onDismiss) {
        NumberField(text, { text = it.filter(Char::isDigit) }, label = "Steps today", modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        when {
            access.status is HealthConnectStatus.Available && !access.hasPermission -> {
                Text(
                    "Or pull today's total from Health Connect.",
                    style = VitalTypography.label,
                    color = colors.ink2,
                )
                Spacer(Modifier.height(8.dp))
                SecondaryButton("Use Health Connect", onClick = {
                    onRequestHealthConnect()
                    onDismiss()
                })
            }
            access.status is HealthConnectStatus.NotInstalled ||
                access.status is HealthConnectStatus.NeedsUpdate -> {
                val label = if (access.status is HealthConnectStatus.NeedsUpdate) {
                    "Health Connect needs an update before steps can sync."
                } else {
                    "Health Connect isn't installed. Install it to sync steps automatically."
                }
                Text(label, style = VitalTypography.label, color = colors.ink2)
                Spacer(Modifier.height(8.dp))
                SecondaryButton(
                    if (access.status is HealthConnectStatus.NeedsUpdate) "Update Health Connect" else "Install Health Connect",
                    onClick = {
                        onInstallHealthConnect()
                        onDismiss()
                    },
                )
            }
            access.hasPermission -> {
                Text(
                    if ((current ?: 0) == 0) {
                        "Health Connect is connected but has 0 steps for today. The phone’s " +
                            "Health / Fit app must write steps into Health Connect — granting " +
                            "Vital read access alone is not enough. Or save a manual total below."
                    } else {
                        "Steps sync from Health Connect. Saving here switches this day to a manual total."
                    },
                    style = VitalTypography.label,
                    color = colors.ink2,
                )
                Spacer(Modifier.height(8.dp))
                SecondaryButton("Open Health Connect", onClick = {
                    onOpenHealthConnectData()
                    onDismiss()
                })
            }
        }
        Spacer(Modifier.height(20.dp))
        PrimaryButton(
            text = "Save",
            enabled = text.toIntOrNull() != null,
            onClick = {
                text.toIntOrNull()?.let(onSave)
                onDismiss()
            },
        )
    }
}
