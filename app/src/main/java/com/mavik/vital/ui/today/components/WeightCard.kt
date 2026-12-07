package com.mavik.vital.ui.today.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mavik.vital.data.days.WeightValue
import com.mavik.vital.ui.components.CardCaption
import com.mavik.vital.ui.components.EmptyValue
import com.mavik.vital.ui.components.MetricCard
import com.mavik.vital.ui.components.MetricValue
import com.mavik.vital.ui.components.NumberField
import com.mavik.vital.ui.components.PrimaryButton
import com.mavik.vital.ui.components.VitalSheet
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.util.formatOneDecimal
import com.mavik.vital.ui.util.formatTime
import java.util.Locale

@Composable
fun WeightCard(
    morning: WeightValue?,
    night: WeightValue?,
    onSaveMorning: (Double) -> Unit,
    onSaveNight: (Double) -> Unit,
) {
    var showSheet by remember { mutableStateOf(false) }

    MetricCard(metric = Metric.WEIGHT, label = "Weight", onClick = { showSheet = true }) {
        SplitRow(
            left = { WeightValueView("Morning", morning) },
            right = { WeightValueView("Night", night) },
        )
        if (morning != null && night != null) {
            val diff = night.kg - morning.kg
            CardCaption(
                text = "Night ${String.format(Locale.getDefault(), "%+.1f", diff)} kg vs morning",
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }

    if (showSheet) {
        WeightSheet(
            morning = morning,
            night = night,
            onSaveMorning = onSaveMorning,
            onSaveNight = onSaveNight,
            onDismiss = { showSheet = false },
        )
    }
}

@Composable
private fun WeightValueView(label: String, value: WeightValue?) {
    Column {
        val time = formatTime(value?.at)
        CardCaption(if (time.isNotEmpty()) "$label · $time" else label)
        Spacer(Modifier.height(2.dp))
        if (value != null) {
            MetricValue(formatOneDecimal(value.kg), "kg", style = SplitNumberStyle)
        } else {
            EmptyValue(Metric.WEIGHT, style = SplitNumberStyle)
        }
    }
}

@Composable
private fun WeightSheet(
    morning: WeightValue?,
    night: WeightValue?,
    onSaveMorning: (Double) -> Unit,
    onSaveNight: (Double) -> Unit,
    onDismiss: () -> Unit,
) {
    var morningText by remember { mutableStateOf(morning?.kg?.let { formatOneDecimal(it) } ?: "") }
    var nightText by remember { mutableStateOf(night?.kg?.let { formatOneDecimal(it) } ?: "") }

    VitalSheet(title = "Weight", onDismiss = onDismiss) {
        NumberField(
            value = morningText,
            onValueChange = { morningText = it },
            label = "Morning",
            suffix = "kg",
            keyboardType = KeyboardType.Decimal,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        NumberField(
            value = nightText,
            onValueChange = { nightText = it },
            label = "Night",
            suffix = "kg",
            keyboardType = KeyboardType.Decimal,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(20.dp))
        PrimaryButton(
            text = "Save",
            enabled = morningText.toDecimalOrNull() != null || nightText.toDecimalOrNull() != null,
            onClick = {
                morningText.toDecimalOrNull()?.let(onSaveMorning)
                nightText.toDecimalOrNull()?.let(onSaveNight)
                onDismiss()
            },
        )
    }
}

/** Accepts both "72.4" and "72,4" (comma decimal keypads). */
private fun String.toDecimalOrNull(): Double? = replace(',', '.').toDoubleOrNull()
