package com.mavik.vital.ui.sleep

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.mavik.vital.data.sleep.OpenSessionRef
import com.mavik.vital.data.sleep.SleepSession
import com.mavik.vital.domain.sleep.mainSessionFor
import com.mavik.vital.domain.sleep.totalMinutesFor
import com.mavik.vital.ui.today.components.SleepCard
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

private sealed interface SleepSheet {
    data object Sessions : SleepSheet
    data class Edit(val session: SleepSession?) : SleepSheet
}

/** Sleep card on Today plus its sheets: sessions list, edit/add, and the wake-up quality prompt. */
@Composable
fun SleepSection(
    date: LocalDate,
    openSession: OpenSessionRef?,
    sessions: List<SleepSession>,
    pendingQuality: SleepSession?,
    onSetSleeping: (Boolean) -> Unit,
    onRate: (id: String, quality: Int) -> Unit,
    onSkipQuality: () -> Unit,
    onEdit: (id: String, start: Instant, end: Instant, quality: Int?) -> Unit,
    onAdd: (start: Instant, end: Instant, quality: Int?) -> Unit,
) {
    val context = LocalContext.current
    val zone = ZoneId.systemDefault()
    var sheet by remember { mutableStateOf<SleepSheet?>(null) }

    val spans = sessions.map { it.toSpan() }
    val total = spans.totalMinutesFor(date, zone)
    val main = spans.mainSessionFor(date, zone)
    val finishedCount = sessions.count { !it.isOpen }

    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        onSetSleeping(true)
    }
    val goToSleep = {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) else onSetSleeping(true)
    }

    SleepCard(
        sleepingSince = openSession?.start,
        totalMinutes = total,
        sessionCount = finishedCount,
        quality = main?.quality,
        isToday = date == LocalDate.now(),
        onToggle = { on -> if (on) goToSleep() else onSetSleeping(false) },
        onClick = { sheet = SleepSheet.Sessions },
    )

    when (val current = sheet) {
        SleepSheet.Sessions -> SleepSessionsSheet(
            date = date,
            sessions = sessions.filterNot { it.isOpen },
            totalMinutes = total,
            onEdit = { sheet = SleepSheet.Edit(it) },
            onAdd = { sheet = SleepSheet.Edit(null) },
            onDismiss = { sheet = null },
        )
        is SleepSheet.Edit -> {
            val session = current.session
            val end = session?.end ?: defaultEnd(date, zone)
            SleepEditSheet(
                title = if (session == null) "Add sleep" else "Edit sleep",
                initialStart = session?.start ?: end.minus(Duration.ofHours(8)),
                initialEnd = end,
                initialQuality = session?.quality,
                onSave = { start, newEnd, quality ->
                    if (session == null) onAdd(start, newEnd, quality) else onEdit(session.id, start, newEnd, quality)
                    sheet = null
                },
                onDismiss = { sheet = null },
            )
        }
        null -> if (pendingQuality != null && pendingQuality.end != null) {
            SleepQualitySheet(
                session = pendingQuality,
                onRate = { onRate(pendingQuality.id, it) },
                onSkip = onSkipQuality,
                onEditTimes = { sheet = SleepSheet.Edit(pendingQuality) },
            )
        }
    }
}

/** 07:00 on the selected day, but never in the future. */
private fun defaultEnd(date: LocalDate, zone: ZoneId): Instant {
    val sevenAm = date.atTime(LocalTime.of(7, 0)).atZone(zone).toInstant()
    return minOf(sevenAm, Instant.now())
}
