package com.mavik.vital.ui.body

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mavik.vital.data.AppContainer
import com.mavik.vital.domain.body.BodySite
import com.mavik.vital.domain.body.CheckInProtocolLines
import com.mavik.vital.domain.body.checkInProgressLabel
import com.mavik.vital.domain.body.formatOneDecimal
import com.mavik.vital.ui.components.NumberField
import com.mavik.vital.ui.components.PrimaryButton
import com.mavik.vital.ui.components.VitalTextButton
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.VitalTypography

@Composable
fun CheckInScreen(
    uid: String,
    container: AppContainer,
    onDone: () -> Unit,
    onCancel: () -> Unit,
) {
    val viewModel: CheckInViewModel = viewModel(
        key = "checkin-$uid",
        factory = CheckInViewModel.factory(uid, container),
    )
    val ui by viewModel.ui.collectAsState()
    val colors = LocalVitalColors.current

    LaunchedEffect(ui.saved) {
        if (ui.saved) onDone()
    }

    if (ui.showProtocol) {
        ProtocolStep(
            onContinue = viewModel::dismissProtocol,
            onCancel = onCancel,
        )
        return
    }

    if (ui.showPhotos) {
        CheckInPhotosStep(
            dayKey = ui.dayKey,
            photoStore = container.photoStore,
            photoPresent = ui.photoPresent,
            saving = ui.saving,
            onSavedFromUri = viewModel::savePhotoFromUri,
            onSavedFromFile = viewModel::savePhotoFromFile,
            onFinish = viewModel::finishPhotosAndSave,
            onSkipAll = viewModel::skipPhotosAndSave,
        )
        ui.error?.let {
            Text(
                it,
                style = VitalTypography.body,
                color = colors.ink,
                modifier = Modifier.padding(20.dp),
            )
        }
        return
    }

    val step = ui.step ?: return

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Text(
            checkInProgressLabel(ui.stepIndex),
            style = VitalTypography.caption,
            color = colors.ink3,
        )
        Spacer(Modifier.height(8.dp))
        BodyFigure(highlight = step.sites, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(16.dp))
        Text(step.title, style = VitalTypography.heading, color = colors.ink)
        Spacer(Modifier.height(6.dp))
        Text(step.howTo, style = VitalTypography.body, color = colors.ink2)
        Spacer(Modifier.height(12.dp))

        if (step.isPaired) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                step.sites.forEach { site ->
                    SiteInput(
                        site = site,
                        draft = ui.draft[site.key].orEmpty(),
                        previous = ui.previous?.value(site),
                        onChange = { viewModel.setDraft(site.key, it) },
                        modifier = Modifier.weight(1f),
                        shortLabel = if (site.side == BodySite.Side.LEFT) "Left" else "Right",
                    )
                }
            }
        } else {
            val site = step.sites.first()
            SiteInput(
                site = site,
                draft = ui.draft[site.key].orEmpty(),
                previous = ui.previous?.value(site),
                onChange = { viewModel.setDraft(site.key, it) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        ui.morningWeightKg?.let {
            Spacer(Modifier.height(8.dp))
            Text(
                "Morning weight ${formatOneDecimal(it)} kg will be attached",
                style = VitalTypography.caption,
                color = colors.ink3,
            )
        }

        Spacer(Modifier.height(24.dp))
        PrimaryButton(
            text = if (ui.isLastStep) "Next" else "Next",
            enabled = !ui.saving,
            onClick = viewModel::nextFromStep,
        )
        Spacer(Modifier.height(8.dp))
        VitalTextButton(
            text = if (ui.isLastStep) "Skip remaining" else "Skip",
            onClick = viewModel::skipStep,
            color = colors.ink2,
        )
        ui.error?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, style = VitalTypography.body, color = colors.ink)
        }
    }

    ui.doubleCheck?.let { prompt ->
        AlertDialog(
            onDismissRequest = viewModel::confirmDoubleCheckEdit,
            title = {
                Text("Double-check this one?", style = VitalTypography.heading, color = colors.ink)
            },
            text = {
                Text(
                    "${prompt.site.label}: ${formatOneDecimal(prompt.newValue)} cm " +
                        "(last time ${formatOneDecimal(prompt.previous)} cm). " +
                        "That's more than 2 cm — keep it or edit?",
                    style = VitalTypography.body,
                    color = colors.ink2,
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDoubleCheckKeep) {
                    Text("Keep", color = colors.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::confirmDoubleCheckEdit) {
                    Text("Edit", color = colors.ink2)
                }
            },
            containerColor = colors.surface,
        )
    }
}

@Composable
private fun ProtocolStep(onContinue: () -> Unit, onCancel: () -> Unit) {
    val colors = LocalVitalColors.current
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Text("Body check-in", style = VitalTypography.title, color = colors.ink)
        Spacer(Modifier.height(8.dp))
        Text(
            "A few rules so measurements stay comparable over time.",
            style = VitalTypography.body,
            color = colors.ink2,
        )
        Spacer(Modifier.height(20.dp))
        CheckInProtocolLines.forEach { line ->
            Text("·  $line", style = VitalTypography.body, color = colors.ink)
            Spacer(Modifier.height(10.dp))
        }
        Spacer(Modifier.weight(1f))
        PrimaryButton(text = "Start", onClick = onContinue)
        Spacer(Modifier.height(8.dp))
        VitalTextButton(text = "Cancel", onClick = onCancel, color = colors.ink2)
    }
}

@Composable
private fun SiteInput(
    site: BodySite,
    draft: String,
    previous: Double?,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    shortLabel: String? = null,
) {
    val colors = LocalVitalColors.current
    Column(modifier) {
        if (shortLabel != null) {
            Text(shortLabel, style = VitalTypography.label, color = colors.ink2)
            Spacer(Modifier.height(4.dp))
        }
        Text(
            previous?.let { "Last time: ${formatOneDecimal(it)} cm" } ?: "No previous value",
            style = VitalTypography.caption,
            color = colors.ink3,
        )
        Spacer(Modifier.height(8.dp))
        NumberField(
            value = draft,
            onValueChange = onChange,
            label = shortLabel ?: site.label,
            suffix = "cm",
            keyboardType = KeyboardType.Decimal,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
