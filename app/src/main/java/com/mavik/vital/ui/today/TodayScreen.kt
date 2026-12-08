package com.mavik.vital.ui.today

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mavik.vital.data.AppContainer
import com.mavik.vital.ui.sleep.SleepSection
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.VitalMotion
import com.mavik.vital.ui.theme.VitalTypography
import com.mavik.vital.ui.theme.rememberAnimatorScale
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
    tabActive: Boolean = true,
    onStartCheckIn: () -> Unit = {},
) {
    val viewModel: TodayViewModel = viewModel(key = "today-$uid", factory = TodayViewModel.factory(uid, container))
    LaunchedEffect(initialDayKey) {
        initialDayKey?.let { runCatching { LocalDate.parse(it) }.getOrNull()?.let(viewModel::goToDate) }
    }
    val dayKey by viewModel.dayKey.collectAsStateWithLifecycle()
    val day by viewModel.dayData.collectAsStateWithLifecycle()
    val daysByKey by viewModel.daysByKey.collectAsStateWithLifecycle()
    val sleepByKey by viewModel.sleepByKey.collectAsStateWithLifecycle()
    val workoutsByKey by viewModel.workoutsByKey.collectAsStateWithLifecycle()
    val openSleep by viewModel.openSleep.collectAsStateWithLifecycle()
    val pendingQuality by viewModel.pendingQuality.collectAsStateWithLifecycle()
    val stepsAccess by viewModel.stepsAccess.collectAsStateWithLifecycle()
    val screenTimeAccess by viewModel.screenTimeAccess.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val medicines by viewModel.medicines.collectAsStateWithLifecycle()
    val habitStreaks by viewModel.habitStreaks.collectAsStateWithLifecycle()
    val medicineStreaks by viewModel.medicineStreaks.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val checkInDue by viewModel.checkInDue.collectAsStateWithLifecycle()
    val goals = profile.goals
    val colors = LocalVitalColors.current
    val context = LocalContext.current
    val animScale = rememberAnimatorScale()
    val dayAnimMs = if (animScale == 0f) 0 else VitalMotion.EmphasizedMs

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showDatePicker by remember { mutableStateOf(false) }
    var previousDayKey by remember { mutableStateOf(dayKey) }
    val goingBackInTime = dayKey < previousDayKey
    LaunchedEffect(dayKey) { previousDayKey = dayKey }

    val healthConnectPermissionLauncher = rememberLauncherForActivityResult(
        contract = viewModel.healthConnectPermissionContract(),
    ) { granted ->
        viewModel.onHealthConnectPermissionResult(granted)
    }

    val activityRecognitionLauncher = rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { viewModel.refreshAutoMetrics() }
    LaunchedEffect(Unit) {
        viewModel.onScreenVisible()
        if (viewModel.needsActivityRecognition()) {
            activityRecognitionLauncher.launch(android.Manifest.permission.ACTIVITY_RECOGNITION)
        }
    }
    LifecycleResumeEffect(uid) {
        viewModel.onScreenVisible()
        onPauseOrDispose { viewModel.onScreenHidden() }
    }
    LaunchedEffect(tabActive) {
        if (tabActive) viewModel.onScreenVisible() else viewModel.onScreenHidden()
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

    // MainShell already applies system-bar + bottom-nav insets. Don't pad the status
    // bar again here — that left a blank band above the date.
    Scaffold(
        containerColor = colors.bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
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
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp),
        ) {
            DateHeader(
                dayKey = dayKey,
                onPrevious = viewModel::previousDay,
                onNext = viewModel::nextDay,
                onPickDate = { showDatePicker = true },
            )
            // Date switch: slide ⅛ width + fade (emphasized). Back in time from left.
            AnimatedContent(
                targetState = dayKey,
                transitionSpec = {
                    val spec = tween<Float>(dayAnimMs, easing = VitalMotion.standardEasing)
                    val slide = { full: Int -> full / 8 }
                    if (goingBackInTime) {
                        (
                            fadeIn(spec) +
                                slideInHorizontally(animationSpec = tween(dayAnimMs, easing = VitalMotion.standardEasing)) { -slide(it) }
                            ) togetherWith (
                            fadeOut(spec) +
                                slideOutHorizontally(animationSpec = tween(dayAnimMs, easing = VitalMotion.standardEasing)) { slide(it) }
                            )
                    } else {
                        (
                            fadeIn(spec) +
                                slideInHorizontally(animationSpec = tween(dayAnimMs, easing = VitalMotion.standardEasing)) { slide(it) }
                            ) togetherWith (
                            fadeOut(spec) +
                                slideOutHorizontally(animationSpec = tween(dayAnimMs, easing = VitalMotion.standardEasing)) { -slide(it) }
                            )
                    }
                },
                label = "daySwitch",
                modifier = Modifier.fillMaxSize(),
            ) { animatedDayKey ->
                // Prefer cache for this key so date switches never blank while Firestore catches up.
                val contentDay = daysByKey[animatedDayKey]
                    ?: day?.takeIf { it.date == animatedDayKey }
                val contentSleep = sleepByKey[animatedDayKey].orEmpty()
                val contentWorkouts = workoutsByKey[animatedDayKey].orEmpty()
                key(animatedDayKey) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                    item(key = "$animatedDayKey-sleep", contentType = "sleep") {
                        SleepSection(
                            date = LocalDate.parse(animatedDayKey),
                            openSession = openSleep,
                            sessions = contentSleep,
                            pendingQuality = pendingQuality,
                            onSetSleeping = viewModel::setSleeping,
                            onRate = viewModel::rateSleep,
                            onSkipQuality = viewModel::skipSleepQuality,
                            onEdit = viewModel::editSleep,
                            onAdd = viewModel::addSleep,
                        )
                    }
                    item(key = "$animatedDayKey-weight", contentType = "card") {
                        WeightCard(
                            morning = contentDay?.morningWeight,
                            night = contentDay?.nightWeight,
                            onSaveMorning = { viewModel.setWeight("morning", it) },
                            onSaveNight = { viewModel.setWeight("night", it) },
                        )
                    }
                    item(key = "$animatedDayKey-bp", contentType = "card") {
                        BpCard(
                            morning = contentDay?.morningBp.orEmpty(),
                            evening = contentDay?.eveningBp.orEmpty(),
                            onAddReading = { session, sys, dia, pulse ->
                                viewModel.addBpReading(session, sys, dia, pulse)
                            },
                        )
                    }
                    item(key = "$animatedDayKey-steps-screen", contentType = "pair") {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            StepsCard(
                                steps = contentDay?.steps,
                                access = stepsAccess,
                                onSave = { viewModel.setSteps(it) },
                                onRequestHealthConnect = {
                                    healthConnectPermissionLauncher.launch(viewModel.healthConnectPermissions)
                                },
                                onInstallHealthConnect = {
                                    viewModel.healthConnectInstallIntent()?.let { context.startActivity(it) }
                                },
                                onOpenHealthConnectData = {
                                    viewModel.healthConnectManageDataIntent()?.let { context.startActivity(it) }
                                },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                goalSteps = goals.steps,
                            )
                            ScreenTimeCard(
                                screenTime = contentDay?.screenTime,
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
                    item(key = "$animatedDayKey-water", contentType = "card") {
                        WaterCard(
                            totalMl = contentDay?.waterTotalMl ?: 0,
                            log = contentDay?.waterLog.orEmpty(),
                            onQuickAdd = onQuickAddWater,
                            goalMl = goals.waterMl,
                        )
                    }
                    item(key = "$animatedDayKey-outdoor", contentType = "card") {
                        OutdoorCard(
                            minutes = contentDay?.outdoorMinutes,
                            onSave = viewModel::setOutdoorMinutes,
                        )
                    }
                    item(key = "$animatedDayKey-workouts", contentType = "list") {
                        WorkoutsCard(
                            workouts = contentWorkouts,
                            onAdd = viewModel::addWorkout,
                            onUpdate = viewModel::updateWorkout,
                        )
                    }
                    item(key = "$animatedDayKey-mood", contentType = "card") {
                        MoodCard(
                            mood = contentDay?.mood,
                            energy = contentDay?.energy,
                            stress = contentDay?.stress,
                            onSave = viewModel::setMoodEnergyStress,
                        )
                    }
                    item(key = "$animatedDayKey-habits", contentType = "list") {
                        HabitsCard(
                            items = habits,
                            checked = contentDay?.habits.orEmpty(),
                            streaks = habitStreaks,
                            onToggle = viewModel::setHabitChecked,
                            onAdd = viewModel::addHabit,
                            onArchive = viewModel::archiveHabit,
                        )
                    }
                    item(key = "$animatedDayKey-medicines", contentType = "list") {
                        MedicinesCard(
                            items = medicines,
                            checked = contentDay?.medicines.orEmpty(),
                            streaks = medicineStreaks,
                            onToggle = viewModel::setMedicineChecked,
                            onAdd = viewModel::addMedicine,
                            onArchive = viewModel::archiveMedicine,
                        )
                    }
                    item(key = "$animatedDayKey-food", contentType = "card") {
                        FoodCard(
                            food = contentDay?.food,
                            onSave = viewModel::setFood,
                        )
                    }
                    item(key = "$animatedDayKey-journal", contentType = "card") {
                        JournalCard(
                            journal = contentDay?.journal,
                            onSave = viewModel::setJournal,
                        )
                    }
                    item(key = "$animatedDayKey-checkin", contentType = "card") {
                        CheckInCard(
                            status = checkInDue,
                            intervalDays = profile.checkInIntervalDays,
                            onClick = onStartCheckIn,
                        )
                    }
                    }
                }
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
