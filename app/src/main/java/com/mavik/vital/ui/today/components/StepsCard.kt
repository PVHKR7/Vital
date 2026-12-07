package com.mavik.vital.ui.today.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mavik.vital.data.DefaultGoals
import com.mavik.vital.data.days.CountValue
import com.mavik.vital.ui.components.MetricCard
import com.mavik.vital.ui.components.NumberField
import com.mavik.vital.ui.components.PrimaryButton
import com.mavik.vital.ui.components.VitalSheet
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.util.formatInt

@Composable
fun StepsCard(
    steps: CountValue?,
    onSave: (Int) -> Unit,
    modifier: Modifier = Modifier,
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
            goalCaption = "of ${formatInt(DefaultGoals.STEPS)}",
            progress = (count ?: 0).toFloat() / DefaultGoals.STEPS,
            source = steps?.source,
            updatedAt = steps?.updatedAt,
        )
    }

    if (showSheet) {
        StepsSheet(steps?.count, onSave) { showSheet = false }
    }
}

@Composable
private fun StepsSheet(current: Int?, onSave: (Int) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(current?.toString() ?: "") }

    VitalSheet(title = "Steps", onDismiss = onDismiss) {
        NumberField(text, { text = it.filter(Char::isDigit) }, label = "Steps today", modifier = Modifier.fillMaxWidth())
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
