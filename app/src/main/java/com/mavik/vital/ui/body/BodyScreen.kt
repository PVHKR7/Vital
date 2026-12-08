package com.mavik.vital.ui.body

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mavik.vital.data.AppContainer
import com.mavik.vital.domain.body.CheckInDueStatus
import com.mavik.vital.domain.body.formatOneDecimal
import com.mavik.vital.ui.components.VitalTextButton
import com.mavik.vital.ui.insights.VitalLineChart
import com.mavik.vital.ui.theme.LocalMetricColors
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.theme.VitalTypography

@Composable
fun BodyScreen(
    uid: String,
    container: AppContainer,
    onBack: () -> Unit,
    onStartCheckIn: () -> Unit,
) {
    val viewModel: BodyViewModel = viewModel(
        key = "body-$uid",
        factory = BodyViewModel.factory(uid, container),
    )
    val ui by viewModel.ui.collectAsState()
    val colors = LocalVitalColors.current
    val metrics = LocalMetricColors.current

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VitalTextButton("Back", onClick = onBack, color = colors.ink2)
                Text("Body", style = VitalTypography.title, color = colors.ink)
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.hairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        ui.latestDate?.let { "Latest check-in $it" } ?: "No check-ins yet",
                        style = VitalTypography.heading,
                        color = colors.ink,
                    )
                    Spacer(Modifier.height(8.dp))
                    ui.totalCm?.let {
                        MetaLine("Total (all sites)", "${formatOneDecimal(it)} cm")
                    }
                    ui.tummyRatio?.let {
                        MetaLine("Tummy / height", String.format("%.3f", it))
                    }
                    ui.weight7dAvg?.let {
                        MetaLine("Morning weight 7-day avg", "${formatOneDecimal(it)} kg")
                    }
                    Spacer(Modifier.height(8.dp))
                    if (ui.due.isDue) {
                        VitalTextButton("New check-in", onClick = onStartCheckIn)
                    } else {
                        val days = (ui.due as? CheckInDueStatus.InDays)?.days
                        Text(
                            if (days != null) {
                                "Next check-in in $days day${if (days == 1) "" else "s"} (every ${ui.intervalDays} days)"
                            } else {
                                "Check-ins are every ${ui.intervalDays} days"
                            },
                            style = VitalTypography.caption,
                            color = colors.ink3,
                        )
                    }
                }
            }
        }

        if (ui.rows.isEmpty()) {
            item {
                Text(
                    "Complete a check-in to see changes vs previous, ~90 days and first.",
                    style = VitalTypography.body,
                    color = colors.ink2,
                )
            }
        } else {
            item {
                Text("Sites", style = VitalTypography.heading, color = colors.ink)
                Text(
                    "Change vs previous · ~90 days · first. Under 0.5 cm shows as –.",
                    style = VitalTypography.caption,
                    color = colors.ink3,
                )
            }
            items(ui.rows, key = { it.row.label }) { rowUi ->
                BodyTableRowCard(
                    rowUi = rowUi,
                    onOpenLeft = { viewModel.selectSite(rowUi.row.left) },
                    onOpenRight = { rowUi.row.right?.let { viewModel.selectSite(it) } },
                )
            }
        }

        ui.selectedSite?.let { site ->
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.hairline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(site.label, style = VitalTypography.heading, color = colors.ink)
                            VitalTextButton("Close", onClick = { viewModel.selectSite(null) }, color = colors.ink2)
                        }
                        Spacer(Modifier.height(8.dp))
                        if (ui.siteTrend.size < 2) {
                            Text(
                                "Need at least two check-ins for a trend.",
                                style = VitalTypography.body,
                                color = colors.ink3,
                            )
                        } else {
                            VitalLineChart(
                                series = ui.siteTrend,
                                lineColor = metrics.color(Metric.WEIGHT),
                                areaColor = metrics.tint(Metric.WEIGHT),
                            )
                        }
                    }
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
                // photoTick forces recomposition after delete/save
                @Suppress("UNUSED_EXPRESSION")
                ui.photoTick
                ComparePhotosCard(
                    photoStore = container.photoStore,
                    dates = ui.photoDates,
                    onDelete = viewModel::deletePhoto,
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.hairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                AiAnalysisCard(
                    analysis = ui.latestAnalysis,
                    past = ui.analyses,
                    canAnalyse = ui.measurements.size >= 2,
                    providerConfigured = ui.aiSettings.isConfigured,
                    includePhotos = ui.includePhotos,
                    supportsImages = ui.aiSettings.supportsImages,
                    analysing = ui.analysing,
                    error = ui.analyseError,
                    showPrivacyDialog = ui.showPrivacyDialog,
                    privacyHost = ui.aiSettings.host,
                    onIncludePhotosChange = viewModel::setIncludePhotos,
                    onAnalyse = viewModel::requestAnalyse,
                    onConfirmPrivacy = viewModel::confirmPrivacy,
                    onCancelPrivacy = viewModel::cancelPrivacy,
                    onConfirmReanalyse = viewModel::askReanalyse,
                    showReanalyseConfirm = ui.showReanalyseConfirm,
                    onDismissReanalyse = viewModel::dismissReanalyse,
                    onSelectPast = { viewModel.selectAnalysis(it.checkInDate) },
                    selectedPastDate = ui.selectedAnalysisDate,
                )
            }
        }
    }
}

@Composable
private fun MetaLine(label: String, value: String) {
    val colors = LocalVitalColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = VitalTypography.body, color = colors.ink2)
        Text(value, style = VitalTypography.body.copy(fontWeight = FontWeight.SemiBold), color = colors.ink)
    }
}

@Composable
private fun BodyTableRowCard(
    rowUi: BodyRowUi,
    onOpenLeft: () -> Unit,
    onOpenRight: () -> Unit,
) {
    val colors = LocalVitalColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.hairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(rowUi.row.label, style = VitalTypography.heading, color = colors.ink)
            Spacer(Modifier.height(8.dp))
            if (rowUi.right == null) {
                SiteBlock(cell = rowUi.left, onClick = onOpenLeft)
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SiteBlock(cell = rowUi.left, onClick = onOpenLeft, caption = "Left", modifier = Modifier.weight(1f))
                    SiteBlock(cell = rowUi.right, onClick = onOpenRight, caption = "Right", modifier = Modifier.weight(1f))
                }
                rowUi.leftRightLabel?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, style = VitalTypography.caption, color = colors.ink2)
                }
            }
        }
    }
}

@Composable
private fun SiteBlock(
    cell: SiteChangeCell,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    caption: String? = null,
) {
    val colors = LocalVitalColors.current
    Column(modifier.clickable(onClick = onClick)) {
        caption?.let {
            Text(it, style = VitalTypography.caption, color = colors.ink3)
        }
        Text(
            cell.latest?.let { "${formatOneDecimal(it)} cm" } ?: "—",
            style = VitalTypography.numberS,
            color = if (cell.latest == null) colors.ink3 else colors.ink,
        )
        ChangeLine("Prev", cell.vsPrevious)
        ChangeLine("~90d", cell.vs90d)
        ChangeLine("First", cell.vsFirst)
    }
}

@Composable
private fun ChangeLine(label: String, value: String?) {
    val colors = LocalVitalColors.current
    Text(
        "$label ${value ?: "—"}",
        style = VitalTypography.caption,
        color = colors.ink,
    )
}
