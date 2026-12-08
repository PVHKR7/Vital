package com.mavik.vital.ui.body

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mavik.vital.data.analyses.BodyAnalysis
import com.mavik.vital.domain.ai.AnalysisSiteNote
import com.mavik.vital.domain.body.BodySite
import com.mavik.vital.ui.components.PrimaryButton
import com.mavik.vital.ui.components.VitalTextButton
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.VitalTypography
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun AiAnalysisCard(
    analysis: BodyAnalysis?,
    past: List<BodyAnalysis>,
    canAnalyse: Boolean,
    providerConfigured: Boolean,
    includePhotos: Boolean,
    supportsImages: Boolean?,
    analysing: Boolean,
    error: String?,
    showPrivacyDialog: Boolean,
    privacyHost: String?,
    onIncludePhotosChange: (Boolean) -> Unit,
    onAnalyse: () -> Unit,
    onConfirmPrivacy: () -> Unit,
    onCancelPrivacy: () -> Unit,
    onConfirmReanalyse: () -> Unit,
    showReanalyseConfirm: Boolean,
    onDismissReanalyse: () -> Unit,
    onSelectPast: (BodyAnalysis) -> Unit,
    selectedPastDate: String?,
) {
    val colors = LocalVitalColors.current
    val displayed = past.firstOrNull { it.checkInDate == selectedPastDate } ?: analysis

    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(
                Icons.Outlined.Insights,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier
                    .size(36.dp)
                    .background(colors.primaryTint, RoundedCornerShape(10.dp))
                    .padding(7.dp),
            )
            Column {
                Text("Analysis", style = VitalTypography.heading, color = colors.ink)
                displayed?.let {
                    Text(
                        analysisCaption(it),
                        style = VitalTypography.caption,
                        color = colors.ink3,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        if (displayed != null) {
            AnalysisBody(displayed)
            Spacer(Modifier.height(12.dp))
        }

        if (!providerConfigured) {
            Text(
                "Set up an AI provider in Settings (format, base URL, model, key) to analyse check-ins.",
                style = VitalTypography.body,
                color = colors.ink2,
            )
        } else if (canAnalyse) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Include progress photos", style = VitalTypography.body, color = colors.ink)
                    if (supportsImages == false) {
                        Text(
                            "This model can't read images",
                            style = VitalTypography.caption,
                            color = colors.ink3,
                        )
                    }
                }
                Switch(
                    checked = includePhotos && supportsImages != false,
                    onCheckedChange = onIncludePhotosChange,
                    enabled = supportsImages != false && !analysing,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = colors.primary,
                        uncheckedTrackColor = colors.surfaceSunken,
                    ),
                )
            }
            Spacer(Modifier.height(12.dp))
            if (analysing) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.primary,
                    trackColor = colors.hairline,
                )
                Spacer(Modifier.height(8.dp))
                Text("Analysing your check-in…", style = VitalTypography.body, color = colors.ink2)
            } else {
                PrimaryButton(
                    text = if (analysis == null) "Analyse" else "Re-analyse",
                    onClick = {
                        if (analysis != null) onConfirmReanalyse() else onAnalyse()
                    },
                )
            }
        } else {
            Text(
                "Need at least two check-ins to analyse.",
                style = VitalTypography.body,
                color = colors.ink2,
            )
        }

        error?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, style = VitalTypography.body, color = colors.ink)
            VitalTextButton("Try again", onClick = onAnalyse)
        }

        if (past.size > 1) {
            Spacer(Modifier.height(16.dp))
            Text("Past analyses", style = VitalTypography.label, color = colors.ink2)
            Spacer(Modifier.height(6.dp))
            past.forEach { item ->
                VitalTextButton(
                    text = item.checkInDate,
                    onClick = { onSelectPast(item) },
                    color = if (item.checkInDate == (selectedPastDate ?: analysis?.checkInDate)) {
                        colors.primary
                    } else {
                        colors.ink2
                    },
                )
            }
        }
    }

    if (showPrivacyDialog && privacyHost != null) {
        AlertDialog(
            onDismissRequest = onCancelPrivacy,
            title = { Text("Send data to $privacyHost?", style = VitalTypography.heading, color = colors.ink) },
            text = {
                Text(
                    "Your measurements (and photos, if included) will be sent to $privacyHost. Their privacy terms apply.",
                    style = VitalTypography.body,
                    color = colors.ink2,
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmPrivacy) { Text("Continue", color = colors.primary) }
            },
            dismissButton = {
                TextButton(onClick = onCancelPrivacy) { Text("Cancel", color = colors.ink2) }
            },
            containerColor = colors.surface,
        )
    }

    if (showReanalyseConfirm) {
        AlertDialog(
            onDismissRequest = onDismissReanalyse,
            title = { Text("Re-analyse?", style = VitalTypography.heading, color = colors.ink) },
            text = {
                Text(
                    "This replaces the saved analysis for this check-in.",
                    style = VitalTypography.body,
                    color = colors.ink2,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDismissReanalyse()
                    onAnalyse()
                }) { Text("Re-analyse", color = colors.primary) }
            },
            dismissButton = {
                TextButton(onClick = onDismissReanalyse) { Text("Cancel", color = colors.ink2) }
            },
            containerColor = colors.surface,
        )
    }
}

@Composable
private fun AnalysisBody(analysis: BodyAnalysis) {
    val colors = LocalVitalColors.current
    val r = analysis.result
    if (r.headline.isNotBlank()) {
        Text(r.headline, style = VitalTypography.heading, color = colors.ink)
        Spacer(Modifier.height(10.dp))
    }
    NoteSection("Losing", r.losing)
    NoteSection("Gaining", r.gaining)
    NoteSection("Steady", r.stable)
    NoteSection("Left vs right", r.balance)
    if (analysis.photosSent && r.photoNotes.isNotBlank()) {
        Text("Photos", style = VitalTypography.label, color = colors.ink2)
        Text(r.photoNotes, style = VitalTypography.body, color = colors.ink)
        Spacer(Modifier.height(8.dp))
    }
    if (r.weightContext.isNotBlank()) {
        Text("Weight", style = VitalTypography.label, color = colors.ink2)
        Text(r.weightContext, style = VitalTypography.body, color = colors.ink)
        Spacer(Modifier.height(8.dp))
    }
    StringSection("What's working", r.whatsWorking)
    StringSection("Focus next", r.focusNext)
    if (r.encouragement.isNotBlank()) {
        Text(r.encouragement, style = VitalTypography.body, color = colors.ink2)
    }
}

@Composable
private fun NoteSection(title: String, notes: List<AnalysisSiteNote>) {
    if (notes.isEmpty()) return
    val colors = LocalVitalColors.current
    Text(title, style = VitalTypography.label, color = colors.ink2)
    notes.forEach { n ->
        val siteLabel = BodySite.fromKey(n.site)?.label ?: n.site
        Text(
            "$siteLabel ${n.changeCm}: ${n.comment}",
            style = VitalTypography.body,
            color = colors.ink,
        )
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun StringSection(title: String, lines: List<String>) {
    if (lines.isEmpty()) return
    val colors = LocalVitalColors.current
    Text(title, style = VitalTypography.label, color = colors.ink2)
    lines.take(3).forEach {
        Text(it, style = VitalTypography.body, color = colors.ink)
    }
    Spacer(Modifier.height(8.dp))
}

private val shortDate: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM", Locale.UK)

private fun analysisCaption(a: BodyAnalysis): String {
    val checkIn = runCatching { LocalDate.parse(a.checkInDate).format(shortDate) }.getOrDefault(a.checkInDate)
    val compared = runCatching { LocalDate.parse(a.comparedTo).format(shortDate) }.getOrDefault(a.comparedTo)
    val photos = if (a.photosSent) " · with photos" else ""
    return "${a.model} · $checkIn, compared with $compared$photos"
}
