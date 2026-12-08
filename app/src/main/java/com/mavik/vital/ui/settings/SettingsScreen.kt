package com.mavik.vital.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mavik.vital.data.AppContainer
import com.mavik.vital.data.checklist.TrackedItem
import com.mavik.vital.data.health.HealthConnectStatus
import com.mavik.vital.data.profile.BodyGoal
import com.mavik.vital.data.profile.Goals
import com.mavik.vital.data.profile.Profile
import com.mavik.vital.data.profile.Reminders
import com.mavik.vital.data.reminders.ReminderScheduler
import com.mavik.vital.ui.components.NumberField
import com.mavik.vital.ui.components.PrimaryButton
import com.mavik.vital.ui.components.SecondaryButton
import com.mavik.vital.ui.components.SegmentedControl
import com.mavik.vital.ui.components.VitalSheet
import com.mavik.vital.ui.components.VitalTextButton
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.VitalTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets

@Composable
fun SettingsScreen(uid: String, container: AppContainer) {
    val viewModel: SettingsViewModel = viewModel(
        key = "settings-$uid",
        factory = SettingsViewModel.factory(uid, container),
    )
    val profile by viewModel.profile.collectAsState()
    val habits by viewModel.habits.collectAsState()
    val medicines by viewModel.medicines.collectAsState()
    val permissions by viewModel.permissions.collectAsState()
    val exportMessage by viewModel.exportMessage.collectAsState()
    val exporting by viewModel.exporting.collectAsState()
    val deleting by viewModel.deleting.collectAsState()
    val deleteMessage by viewModel.deleteMessage.collectAsState()
    var showDelete by remember { mutableStateOf(false) }
    val aiSettings by viewModel.aiSettings.collectAsState()
    val aiTestStatus by viewModel.aiTestStatus.collectAsState()
    val aiTesting by viewModel.aiTesting.collectAsState()
    val colors = LocalVitalColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showGoals by remember { mutableStateOf(false) }
    var showBody by remember { mutableStateOf(false) }
    var showReminders by remember { mutableStateOf(false) }
    var showHabits by remember { mutableStateOf(false) }
    var showMedicines by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    val healthConnectLauncher = rememberLauncherForActivityResult(
        viewModel.healthConnectPermissionContract(),
    ) { viewModel.refreshPermissions() }

    var pendingExport by remember { mutableStateOf<PendingExport?>(null) }
    val createDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*"),
    ) { uri ->
        val pending = pendingExport
        pendingExport = null
        if (uri == null || pending == null) return@rememberLauncherForActivityResult
        scope.launch {
            viewModel.setExporting(true)
            try {
                val text = withContext(Dispatchers.IO) {
                    when (pending) {
                        PendingExport.Json -> viewModel.buildJsonExport()
                        PendingExport.Csv -> viewModel.buildCsvExport()
                    }
                }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(text.toByteArray(StandardCharsets.UTF_8))
                    } ?: error("Could not open file")
                }
                viewModel.setExportMessage(
                    when (pending) {
                        PendingExport.Json -> "JSON export saved"
                        PendingExport.Csv -> "CSV export saved"
                    },
                )
            } catch (_: Exception) {
                viewModel.setExportMessage("Export failed — try again")
            } finally {
                viewModel.setExporting(false)
            }
        }
    }

    LifecycleResumeEffect(Unit) {
        viewModel.refreshPermissions()
        onPauseOrDispose { }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text("Settings", style = VitalTypography.title, color = colors.ink) }

        item {
            SettingsCard(title = "Goals") {
                SummaryLine("Steps", "${profile.goals.steps}")
                SummaryLine("Water", "${profile.goals.waterMl} ml")
                SummaryLine("Sleep", "${profile.goals.sleepMinutes} min")
                SummaryLine("Screen limit", "${profile.goals.screenTimeMaxMinutes} min")
                profile.goals.targetWeightKg?.let { SummaryLine("Target weight", "$it kg") }
                Spacer(Modifier.height(8.dp))
                VitalTextButton("Edit goals", onClick = { showGoals = true })
            }
        }

        item {
            SettingsCard(title = "Body") {
                SummaryLine("Height", profile.heightCm?.let { "$it cm" } ?: "—")
                SummaryLine("Body goal", profile.bodyGoal.label)
                SummaryLine("Check-in every", "${profile.checkInIntervalDays} days")
                Spacer(Modifier.height(8.dp))
                VitalTextButton("Edit body settings", onClick = { showBody = true })
            }
        }

        item {
            SettingsCard(title = "Reminders") {
                SummaryLine("Status", if (profile.reminders.enabled) "On" else "Off")
                if (profile.reminders.enabled) {
                    SummaryLine("Morning weight", profile.reminders.morningWeight)
                    SummaryLine("Morning BP", profile.reminders.morningBp)
                    SummaryLine("Evening BP", profile.reminders.eveningBp)
                    SummaryLine("Night weight", profile.reminders.nightWeight)
                    SummaryLine("Journal", profile.reminders.journal)
                }
                Spacer(Modifier.height(8.dp))
                VitalTextButton("Edit reminders", onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                    showReminders = true
                })
            }
        }

        item {
            SettingsCard(title = "Habits & medicines") {
                SummaryLine("Habits", "${habits.size} active")
                SummaryLine("Medicines", "${medicines.size} active")
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    VitalTextButton("Manage habits", onClick = { showHabits = true })
                    VitalTextButton("Manage medicines", onClick = { showMedicines = true })
                }
            }
        }

        item {
            SettingsCard(title = "Permissions") {
                val healthLabel = when (permissions.healthStatus) {
                    HealthConnectStatus.NotInstalled -> "Not installed"
                    HealthConnectStatus.NeedsUpdate -> "Needs update"
                    HealthConnectStatus.Available ->
                        if (permissions.healthPermission) "Granted" else "Not granted"
                }
                SummaryLine("Health Connect (steps)", healthLabel)
                SummaryLine(
                    "Usage access (screen time)",
                    if (permissions.usageAccess) "Granted" else "Not granted",
                )
                Spacer(Modifier.height(8.dp))
                when (permissions.healthStatus) {
                    HealthConnectStatus.NotInstalled,
                    HealthConnectStatus.NeedsUpdate,
                    -> {
                        VitalTextButton(
                            if (permissions.healthStatus is HealthConnectStatus.NeedsUpdate) {
                                "Update Health Connect"
                            } else {
                                "Install Health Connect"
                            },
                            onClick = {
                                viewModel.healthConnectInstallIntent()?.let { context.startActivity(it) }
                            },
                        )
                    }
                    HealthConnectStatus.Available -> {
                        if (!permissions.healthPermission) {
                            VitalTextButton("Grant Health Connect", onClick = {
                                healthConnectLauncher.launch(viewModel.healthConnectPermissions)
                            })
                        }
                    }
                }
                if (!permissions.usageAccess) {
                    VitalTextButton("Open usage access settings", onClick = {
                        context.startActivity(viewModel.usageAccessSettingsIntent())
                    })
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.hairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                AiProviderCard(
                    settings = aiSettings,
                    testStatus = aiTestStatus,
                    testing = aiTesting,
                    onSave = viewModel::saveAiProvider,
                    onTest = viewModel::testAiProvider,
                    onRemove = viewModel::removeAiProvider,
                )
            }
        }

        item {
            SettingsCard(title = "Export") {
                Text(
                    "Backup your data as JSON (full) or CSV (one row per day). Photos and API keys are never included.",
                    style = VitalTypography.body,
                    color = colors.ink2,
                )
                Spacer(Modifier.height(12.dp))
                SecondaryButton(
                    text = if (exporting) "Exporting…" else "Export JSON",
                    onClick = {
                        if (exporting) return@SecondaryButton
                        pendingExport = PendingExport.Json
                        createDocumentLauncher.launch("vital-export.json")
                    },
                )
                Spacer(Modifier.height(8.dp))
                SecondaryButton(
                    text = if (exporting) "Exporting…" else "Export CSV",
                    onClick = {
                        if (exporting) return@SecondaryButton
                        pendingExport = PendingExport.Csv
                        createDocumentLauncher.launch("vital-export.csv")
                    },
                )
            }
        }

        item {
            val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
            SettingsCard(title = "Legal") {
                SecondaryButton(
                    text = "Privacy Policy",
                    onClick = { uriHandler.openUri(com.mavik.vital.ui.LegalLinks.PRIVACY_URL) },
                )
                Spacer(Modifier.height(8.dp))
                SecondaryButton(
                    text = "Terms of Use",
                    onClick = { uriHandler.openUri(com.mavik.vital.ui.LegalLinks.TERMS_URL) },
                )
            }
        }

        item {
            SettingsCard(title = "Account") {
                Text(
                    "Permanently delete your account and everything stored about you, on the server and on this phone.",
                    style = VitalTypography.body,
                    color = colors.ink2,
                )
                Spacer(Modifier.height(12.dp))
                SecondaryButton(text = "Delete account and data", onClick = { showDelete = true })
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            SecondaryButton(text = "Sign out", onClick = viewModel::signOut)
        }
    }

    if (showGoals) {
        GoalsSheet(
            initial = profile.goals,
            onSave = { viewModel.saveGoals(it); showGoals = false },
            onDismiss = { showGoals = false },
        )
    }
    if (showBody) {
        BodySheet(
            initial = profile,
            onSave = { h, g, interval ->
                viewModel.saveBody(h, g, interval)
                showBody = false
            },
            onDismiss = { showBody = false },
        )
    }
    if (showReminders) {
        RemindersSheet(
            initial = profile.reminders,
            onSave = { viewModel.saveReminders(it); showReminders = false },
            onDismiss = { showReminders = false },
        )
    }
    if (showHabits) {
        ManageListSheet(
            title = "Habits",
            items = habits,
            onAdd = viewModel::addHabit,
            onRename = viewModel::renameHabit,
            onArchive = viewModel::archiveHabit,
            onDismiss = { showHabits = false },
        )
    }
    if (showMedicines) {
        ManageListSheet(
            title = "Medicines",
            items = medicines,
            onAdd = viewModel::addMedicine,
            onRename = viewModel::renameMedicine,
            onArchive = viewModel::archiveMedicine,
            onDismiss = { showMedicines = false },
        )
    }
    if (showDelete) {
        DeleteAccountDialog(
            deleting = deleting,
            onConfirm = viewModel::deleteAccountAndData,
            onDismiss = { showDelete = false },
        )
    }
    deleteMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = viewModel::clearDeleteMessage,
            containerColor = colors.surface,
            title = { Text("Account deletion", style = VitalTypography.heading, color = colors.ink) },
            text = { Text(msg, style = VitalTypography.body, color = colors.ink2) },
            confirmButton = { TextButton(onClick = viewModel::clearDeleteMessage) { Text("OK") } },
        )
    }
    exportMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = viewModel::clearExportMessage,
            confirmButton = {
                TextButton(onClick = viewModel::clearExportMessage) {
                    Text("OK", color = colors.primary)
                }
            },
            title = { Text("Export", style = VitalTypography.heading, color = colors.ink) },
            text = { Text(msg, style = VitalTypography.body, color = colors.ink2) },
            containerColor = colors.surface,
        )
    }
}

private enum class PendingExport { Json, Csv }

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    val colors = LocalVitalColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.hairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = VitalTypography.heading, color = colors.ink)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    val colors = LocalVitalColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = VitalTypography.body, color = colors.ink2)
        Text(
            value,
            style = VitalTypography.body.copy(fontWeight = FontWeight.SemiBold),
            color = colors.ink,
        )
    }
}

@Composable
private fun GoalsSheet(initial: Goals, onSave: (Goals) -> Unit, onDismiss: () -> Unit) {
    var steps by remember { mutableStateOf(initial.steps.toString()) }
    var water by remember { mutableStateOf(initial.waterMl.toString()) }
    var sleep by remember { mutableStateOf(initial.sleepMinutes.toString()) }
    var screen by remember { mutableStateOf(initial.screenTimeMaxMinutes.toString()) }
    var target by remember { mutableStateOf(initial.targetWeightKg?.toString().orEmpty()) }

    val parsedSteps = steps.toIntOrNull()?.coerceAtLeast(1)
    val parsedWater = water.toIntOrNull()?.coerceAtLeast(1)
    val parsedSleep = sleep.toIntOrNull()?.coerceAtLeast(1)
    val parsedScreen = screen.toIntOrNull()?.coerceAtLeast(1)
    val parsedTarget = target.toDoubleOrNull()?.takeIf { it > 0 }
    val canSave = parsedSteps != null && parsedWater != null && parsedSleep != null && parsedScreen != null

    VitalSheet(title = "Goals", onDismiss = onDismiss) {
        NumberField(steps, { steps = it.filter(Char::isDigit) }, label = "Steps", modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        NumberField(water, { water = it.filter(Char::isDigit) }, label = "Water", suffix = "ml", modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        NumberField(sleep, { sleep = it.filter(Char::isDigit) }, label = "Sleep", suffix = "min", modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        NumberField(screen, { screen = it.filter(Char::isDigit) }, label = "Screen time limit", suffix = "min", modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        NumberField(
            target,
            { target = it.filter { ch -> ch.isDigit() || ch == '.' } },
            label = "Target weight (optional)",
            suffix = "kg",
            keyboardType = KeyboardType.Decimal,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(20.dp))
        PrimaryButton(
            text = "Save",
            enabled = canSave,
            onClick = {
                onSave(
                    Goals(
                        steps = parsedSteps!!,
                        waterMl = parsedWater!!,
                        sleepMinutes = parsedSleep!!,
                        screenTimeMaxMinutes = parsedScreen!!,
                        targetWeightKg = parsedTarget,
                    ),
                )
            },
        )
    }
}

@Composable
private fun BodySheet(
    initial: Profile,
    onSave: (heightCm: Int?, bodyGoal: BodyGoal, interval: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var height by remember { mutableStateOf(initial.heightCm?.toString().orEmpty()) }
    var goalIndex by remember { mutableStateOf(BodyGoal.entries.indexOf(initial.bodyGoal).coerceAtLeast(0)) }
    var intervalIndex by remember { mutableStateOf(if (initial.checkInIntervalDays == 30) 1 else 0) }
    val heightCm = height.toIntOrNull()?.takeIf { it in 100..250 }

    VitalSheet(title = "Body", onDismiss = onDismiss) {
        NumberField(
            height,
            { height = it.filter(Char::isDigit) },
            label = "Height",
            suffix = "cm",
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))
        Text("Body goal", style = VitalTypography.label, color = LocalVitalColors.current.ink2)
        Spacer(Modifier.height(8.dp))
        SegmentedControl(
            options = listOf("Lose fat", "Muscle", "Recomp", "Maintain"),
            selectedIndex = goalIndex,
            onSelect = { goalIndex = it },
        )
        Spacer(Modifier.height(16.dp))
        Text("Check-in interval", style = VitalTypography.label, color = LocalVitalColors.current.ink2)
        Spacer(Modifier.height(8.dp))
        SegmentedControl(
            options = listOf("15 days", "30 days"),
            selectedIndex = intervalIndex,
            onSelect = { intervalIndex = it },
        )
        Spacer(Modifier.height(20.dp))
        PrimaryButton(
            text = "Save",
            onClick = {
                onSave(
                    heightCm,
                    BodyGoal.entries[goalIndex],
                    if (intervalIndex == 1) 30 else 15,
                )
            },
        )
    }
}

@Composable
private fun RemindersSheet(
    initial: Reminders,
    onSave: (Reminders) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalVitalColors.current
    var enabled by remember { mutableStateOf(initial.enabled) }
    var morningWeight by remember { mutableStateOf(initial.morningWeight) }
    var morningBp by remember { mutableStateOf(initial.morningBp) }
    var eveningBp by remember { mutableStateOf(initial.eveningBp) }
    var nightWeight by remember { mutableStateOf(initial.nightWeight) }
    var journal by remember { mutableStateOf(initial.journal) }

    val timesOk = listOf(morningWeight, morningBp, eveningBp, nightWeight, journal)
        .all { ReminderScheduler.parseHHmm(it) != null }

    VitalSheet(title = "Reminders", onDismiss = onDismiss) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Enabled", style = VitalTypography.body, color = colors.ink)
            Switch(
                checked = enabled,
                onCheckedChange = { enabled = it },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.onPrimary,
                    checkedTrackColor = colors.primary,
                    uncheckedThumbColor = colors.ink3,
                    uncheckedTrackColor = colors.surfaceSunken,
                ),
            )
        }
        Spacer(Modifier.height(12.dp))
        Text("Times use 24-hour HH:mm (device local time).", style = VitalTypography.caption, color = colors.ink3)
        Spacer(Modifier.height(12.dp))
        TimeField("Morning weight", morningWeight) { morningWeight = it }
        TimeField("Morning BP", morningBp) { morningBp = it }
        TimeField("Evening BP", eveningBp) { eveningBp = it }
        TimeField("Night weight", nightWeight) { nightWeight = it }
        TimeField("Journal", journal) { journal = it }
        Spacer(Modifier.height(20.dp))
        PrimaryButton(
            text = "Save",
            enabled = timesOk,
            onClick = {
                onSave(
                    Reminders(
                        enabled = enabled,
                        morningWeight = morningWeight.trim(),
                        morningBp = morningBp.trim(),
                        eveningBp = eveningBp.trim(),
                        nightWeight = nightWeight.trim(),
                        journal = journal.trim(),
                    ),
                )
            },
        )
    }
}

@Composable
private fun TimeField(label: String, value: String, onChange: (String) -> Unit) {
    Spacer(Modifier.height(8.dp))
    NumberField(
        value = value,
        onValueChange = { raw ->
            onChange(raw.filter { it.isDigit() || it == ':' }.take(5))
        },
        label = label,
        keyboardType = KeyboardType.Text,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ManageListSheet(
    title: String,
    items: List<TrackedItem>,
    onAdd: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onArchive: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalVitalColors.current
    var newName by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<TrackedItem?>(null) }
    var archiveTarget by remember { mutableStateOf<TrackedItem?>(null) }
    var renameText by remember { mutableStateOf("") }

    VitalSheet(title = title, onDismiss = onDismiss) {
        if (items.isEmpty()) {
            Text("None yet.", style = VitalTypography.body, color = colors.ink3)
        } else {
            items.forEach { item ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(item.name, style = VitalTypography.body, color = colors.ink, modifier = Modifier.weight(1f))
                    VitalTextButton("Rename", onClick = {
                        renameTarget = item
                        renameText = item.name
                    })
                    VitalTextButton("Archive", onClick = { archiveTarget = item }, color = colors.ink2)
                }
                HorizontalDivider(color = colors.hairline)
            }
        }
        Spacer(Modifier.height(16.dp))
        NumberField(
            value = newName,
            onValueChange = { newName = it },
            label = "Add new",
            keyboardType = KeyboardType.Text,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        PrimaryButton(
            text = "Add",
            enabled = newName.trim().isNotEmpty(),
            onClick = {
                onAdd(newName.trim())
                newName = ""
            },
        )
    }

    renameTarget?.let { item ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (renameText.trim().isNotEmpty()) onRename(item.id, renameText.trim())
                        renameTarget = null
                    },
                ) { Text("Save", color = colors.primary) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancel", color = colors.ink2)
                }
            },
            title = { Text("Rename", style = VitalTypography.heading, color = colors.ink) },
            text = {
                NumberField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = "Name",
                    keyboardType = KeyboardType.Text,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            containerColor = colors.surface,
        )
    }

    archiveTarget?.let { item ->
        AlertDialog(
            onDismissRequest = { archiveTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        onArchive(item.id)
                        archiveTarget = null
                    },
                ) { Text("Archive", color = colors.primary) }
            },
            dismissButton = {
                TextButton(onClick = { archiveTarget = null }) {
                    Text("Cancel", color = colors.ink2)
                }
            },
            title = { Text("Archive ${item.name}?", style = VitalTypography.heading, color = colors.ink) },
            text = {
                Text(
                    "It stays in history but leaves the daily checklist.",
                    style = VitalTypography.body,
                    color = colors.ink2,
                )
            },
            containerColor = colors.surface,
        )
    }
}
