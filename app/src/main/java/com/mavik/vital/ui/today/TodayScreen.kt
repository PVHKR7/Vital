package com.mavik.vital.ui.today

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mavik.vital.data.AppContainer
import com.mavik.vital.ui.sleep.SleepSection
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.VitalTypography
import com.mavik.vital.ui.today.components.BpCard
import com.mavik.vital.ui.today.components.CheckInCard
import com.mavik.vital.ui.today.components.DateHeader
import com.mavik.vital.ui.today.components.FoodCard
import com.mavik.vital.ui.today.components.HabitsCard
import com.mavik.vital.ui.today.components.JournalCard
import com.mavik.vital.ui.today.components.MedicinesCard
import com.mavik.vital.ui.today.components.MoodCard
import com.mavik.vital.ui.today.components.OutdoorCard
import com.mavik.vital.ui.today.components.ScreenTimeCard
import com.mavik.vital.ui.today.components.StepsCard
import com.mavik.vital.ui.today.components.WaterCard
import com.mavik.vital.ui.today.components.WeightCard
import com.mavik.vital.ui.today.components.WorkoutsCard
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private const val UNDO_WINDOW_MS = 4_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    uid: String,
    container: AppContainer,
    initialDayKey: String? = null,
    onStartCheckIn: () -> Unit = {},
) {
    val viewModel: TodayViewModel = viewModel(key = uid, factory = TodayViewModel.factory(uid, container))
    LaunchedEffect(initialDayKey) {
        initialDayKey?.let { runCatching { LocalDate.parse(it) }.getOrNull()?.let(viewModel::goToDate) }
    }
    val dayKey by viewModel.dayKey.collectAsState()
    val day by viewModel.dayData.collectAsState()
    val openSleep by viewModel.openSleep.collectAsState()
    val sleepSessions by viewModel.sleepSessions.collectAsState()
    val pendingQuality by viewModel.pendingQuality.collectAsState()
    val stepsAccess by viewModel.stepsAccess.collectAsState()
    val screenTimeAccess by viewModel.screenTimeAccess.collectAsState()
    val workouts by viewModel.workouts.collectAsState()
    val habits by viewModel.habits.collectAsState()
    val medicines by viewModel.medicines.collectAsState()
    val habitStreaks by viewModel.habitStreaks.collectAsState()
    val medicineStreaks by viewModel.medicineStreaks.collectAsState()
    val profile by viewModel.profile.collectAsState()
    val checkInDue by viewModel.checkInDue.collectAsState()
    val goals = profile.goals
    val colors = LocalVitalColors.current
    val context = LocalContext.current

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showDatePicker by remember { mutableStateOf(false) }

    val healthConnectPermissionLauncher = rememberLauncherForActivityResult(
        contract = viewModel.healthConnectPermissionContract(),
    ) { granted ->
        viewModel.onHealthConnectPermissionResult(granted)
    }

    LifecycleResumeEffect(uid) {
        viewModel.onScreenVisible()
        onPauseOrDispose { }
    }

    val onQuickAddWater: (Int) -> Unit = { ml ->
        viewModel.addWater(ml)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = withTimeoutOrNull(UNDO_WINDOW_MS) {
                snackbarHostState.showSnackbar(
                    message = "Added $ml ml",
                    actionLabel = "Undo",
                    duration = SnackbarDuration.Indefinite,
                )
            }
            if (result == SnackbarResult.ActionPerformed) viewModel.undoLastWater()
        }
    }

    Scaffold(
        containerColor = colors.bg,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(14.dp),
                    containerColor = colors.ink,
                    contentColor = colors.surface,
                    actionColor = colors.surface,
                )
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                DateHeader(
                    dayKey = dayKey,
                    onPrevious = viewModel::previousDay,
                    onNext = viewModel::nextDay,
                    onPickDate = { showDatePicker = true },
                )
            }
            item {
                SleepSection(
                    date = LocalDate.parse(dayKey),
                    openSession = openSleep,
                    sessions = sleepSessions,
                    pendingQuality = pendingQuality,
                    onSetSleeping = viewModel::setSleeping,
                    onRate = viewModel::rateSleep,
                    onSkipQuality = viewModel::skipSleepQuality,
                    onEdit = viewModel::editSleep,
                    onAdd = viewModel::addSleep,
                )
            }
            item {
                WeightCard(
                    morning = day?.morningWeight,
                    night = day?.nightWeight,
                    onSaveMorning = { viewModel.setWeight("morning", it) },
                    onSaveNight = { viewModel.setWeight("night", it) },
                )
            }
            item {
                BpCard(
                    morning = day?.morningBp.orEmpty(),
                    evening = day?.eveningBp.orEmpty(),
                    onAddReading = { session, sys, dia, pulse -> viewModel.addBpReading(session, sys, dia, pulse) },
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StepsCard(
                        steps = day?.steps,
                        access = stepsAccess,
                        onSave = { viewModel.setSteps(it) },
                        onRequestHealthConnect = {
                            healthConnectPermissionLauncher.launch(viewModel.healthConnectPermissions)
                        },
                        onInstallHealthConnect = {
                            viewModel.healthConnectInstallIntent()?.let { context.startActivity(it) }
                        },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        goalSteps = goals.steps,
                    )
                    ScreenTimeCard(
                        screenTime = day?.screenTime,
                        access = screenTimeAccess,
                        onSave = { viewModel.setScreenTime(it) },
                        onRequestUsageAccess = {
                            context.startActivity(viewModel.usageAccessSettingsIntent())
                        },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        goalMinutes = goals.screenTimeMaxMinutes,
                    )
                }
            }
            item {
                WaterCard(
                    totalMl = day?.waterTotalMl ?: 0,
                    log = day?.waterLog.orEmpty(),
                    onQuickAdd = onQuickAddWater,
                    goalMl = goals.waterMl,
                )
            }
            item {
                OutdoorCard(
                    minutes = day?.outdoorMinutes,
                    onSave = viewModel::setOutdoorMinutes,
                )
            }
            item {
                WorkoutsCard(
                    workouts = workouts,
                    onAdd = viewModel::addWorkout,
                    onUpdate = viewModel::updateWorkout,
                )
            }
            item {
                MoodCard(
                    mood = day?.mood,
                    energy = day?.energy,
                    stress = day?.stress,
                    onSave = viewModel::setMoodEnergyStress,
                )
            }
            item {
                HabitsCard(
                    items = habits,
                    checked = day?.habits.orEmpty(),
                    streaks = habitStreaks,
                    onToggle = viewModel::setHabitChecked,
                    onAdd = viewModel::addHabit,
                    onArchive = viewModel::archiveHabit,
                )
            }
            item {
                MedicinesCard(
                    items = medicines,
                    checked = day?.medicines.orEmpty(),
                    streaks = medicineStreaks,
                    onToggle = viewModel::setMedicineChecked,
                    onAdd = viewModel::addMedicine,
                    onArchive = viewModel::archiveMedicine,
                )
            }
            item {
                FoodCard(
                    food = day?.food,
                    onSave = viewModel::setFood,
                )
            }
            item {
                JournalCard(
                    journal = day?.journal,
                    onSave = viewModel::setJournal,
                )
            }
            item {
                CheckInCard(
                    status = checkInDue,
                    onClick = onStartCheckIn,
                )
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = LocalDate.parse(dayKey)
            .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        viewModel.goToDate(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    showDatePicker = false
                }) { Text("OK", style = VitalTypography.label) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel", style = VitalTypography.label) }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
