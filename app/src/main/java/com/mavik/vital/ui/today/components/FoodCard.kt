package com.mavik.vital.ui.today.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mavik.vital.data.days.FoodValue
import com.mavik.vital.ui.components.CardCaption
import com.mavik.vital.ui.components.FoodCleanWords
import com.mavik.vital.ui.components.MetricCard
import com.mavik.vital.ui.components.NumberField
import com.mavik.vital.ui.components.PrimaryButton
import com.mavik.vital.ui.components.ScaleSelector
import com.mavik.vital.ui.components.VitalSheet
import com.mavik.vital.ui.theme.LocalMetricColors
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.Metric
import com.mavik.vital.ui.theme.VitalTypography

@Composable
fun FoodCard(
    food: FoodValue?,
    onSave: (cleanScore: Int, proteinG: Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSheet by remember { mutableStateOf(false) }
    val color = LocalMetricColors.current.color(Metric.HABIT)

    MetricCard(
        metric = Metric.HABIT,
        label = "Food",
        modifier = modifier,
        icon = Icons.Outlined.Restaurant,
        onClick = { showSheet = true },
    ) {
        Spacer(Modifier.height(14.dp))
        if (food == null) {
            Text("—", style = VitalTypography.numberL, color = LocalVitalColors.current.ink3)
            Text(
                "Add",
                style = VitalTypography.label.copy(fontWeight = FontWeight.SemiBold),
                color = color,
                modifier = Modifier.padding(top = 8.dp),
            )
        } else {
            Text(
                FoodCleanWords[food.cleanScore.coerceIn(1, 5) - 1],
                style = VitalTypography.numberS,
                color = LocalVitalColors.current.ink,
            )
            CardCaption("${food.cleanScore}/5 clean" + (food.proteinG?.let { " · ${it}g protein" } ?: ""))
        }
    }

    if (showSheet) {
        var score by remember { mutableStateOf(food?.cleanScore) }
        var protein by remember { mutableStateOf(food?.proteinG?.toString().orEmpty()) }
        VitalSheet(title = "Food", onDismiss = { showSheet = false }) {
            Text("How clean did I eat?", style = VitalTypography.label, color = LocalVitalColors.current.ink2)
            Spacer(Modifier.height(6.dp))
            ScaleSelector(score, { score = it }, Metric.HABIT, FoodCleanWords)
            Spacer(Modifier.height(16.dp))
            NumberField(
                value = protein,
                onValueChange = { protein = it.filter(Char::isDigit) },
                label = "Protein (optional)",
                suffix = "g",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))
            PrimaryButton(
                text = "Save",
                enabled = score != null,
                onClick = {
                    score?.let { onSave(it, protein.toIntOrNull()) }
                    showSheet = false
                },
            )
        }
    }
}
