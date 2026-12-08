package com.mavik.vital.ui.today.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mavik.vital.data.DefaultGoals
import com.mavik.vital.data.days.WaterEntry
import com.mavik.vital.ui.components.CardCaption
import com.mavik.vital.ui.components.MetricCard
import com.mavik.vital.ui.components.MetricValue
import com.mavik.vital.ui.components.NumberField
import com.mavik.vital.ui.components.PrimaryButton
import com.mavik.vital.ui.components.ProgressBar
import com.mavik.vital.ui.components.VitalSheet
import com.mavik.vital.ui.theme.LocalMetricColors
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.theme.VitalMotion
import com.mavik.vital.ui.theme.VitalTypography
import com.mavik.vital.ui.util.formatTime
import com.mavik.vital.ui.util.formatWater

@Composable
fun WaterCard(
    totalMl: Int,
    log: List<WaterEntry>,
    onQuickAdd: (Int) -> Unit,
    modifier: Modifier = Modifier,
    goalMl: Int = DefaultGoals.WATER_ML,
) {
    var showCustom by remember { mutableStateOf(false) }
    val color = LocalMetricColors.current.color(Metric.WATER)
    val (value, unit) = formatWater(totalMl)
    val (goal, goalUnit) = formatWater(goalMl)

    MetricCard(metric = Metric.WATER, label = "Water", modifier = modifier) {
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            MetricValue(value, unit)
            Spacer(Modifier.weight(1f))
            val last = log.lastOrNull()
            if (last != null) {
                CardCaption("Last +${last.ml} ml · ${formatTime(last.at)}", modifier = Modifier.padding(bottom = 4.dp))
            }
        }
        CardCaption("of $goal $goalUnit")
        Spacer(Modifier.height(12.dp))
        ProgressBar(progress = totalMl.toFloat() / goalMl.coerceAtLeast(1), color = color)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("+250 ml", Modifier.weight(1f)) { onQuickAdd(250) }
            Pill("+500 ml", Modifier.weight(1f)) { onQuickAdd(500) }
            Pill("Custom", Modifier.weight(1f)) { showCustom = true }
        }
    }

    if (showCustom) {
        CustomWaterSheet(
            onAdd = { ml -> onQuickAdd(ml); showCustom = false },
            onDismiss = { showCustom = false },
        )
    }
}

@Composable
private fun Pill(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = LocalMetricColors.current
    val haptics = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = VitalMotion.pressSpringDamping,
            stiffness = VitalMotion.pressSpringStiffness,
        ),
        label = "waterPress",
        finishedListener = { if (pressed) pressed = false },
    )
    Surface(
        onClick = {
            pressed = true
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = RoundedCornerShape(50),
        color = colors.tint(Metric.WATER),
        modifier = modifier
            .height(40.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                style = VitalTypography.label.copy(fontWeight = FontWeight.SemiBold),
                color = colors.color(Metric.WATER),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CustomWaterSheet(onAdd: (Int) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    val ml = text.toIntOrNull()?.takeIf { it > 0 }
    VitalSheet(title = "Add water", onDismiss = onDismiss) {
        NumberField(text, { text = it.filter(Char::isDigit) }, label = "Amount", suffix = "ml", modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(20.dp))
        PrimaryButton(text = "Add", enabled = ml != null, onClick = { ml?.let(onAdd) })
    }
}
