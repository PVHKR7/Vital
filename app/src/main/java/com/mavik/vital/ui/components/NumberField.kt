package com.mavik.vital.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.VitalTypography

/**
 * A sunken-fill number input with a numeric keypad and optional suffix unit.
 * Mirrors DESIGN.md §6 "Inputs": no underline, 14 dp radius, label inside the field.
 */
@Composable
fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    suffix: String? = null,
    keyboardType: KeyboardType = KeyboardType.Number,
) {
    val colors = LocalVitalColors.current
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        textStyle = VitalTypography.numberS.copy(fontSize = 20.sp, lineHeight = 26.sp),
        label = label?.let { { Text(it, style = VitalTypography.label) } },
        suffix = suffix?.let { { Text(it, style = VitalTypography.caption) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Next),
        shape = RoundedCornerShape(14.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = colors.surfaceSunken,
            unfocusedContainerColor = colors.surfaceSunken,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            focusedTextColor = colors.ink,
            unfocusedTextColor = colors.ink,
            focusedLabelColor = colors.ink2,
            unfocusedLabelColor = colors.ink3,
            focusedSuffixColor = colors.ink3,
            unfocusedSuffixColor = colors.ink3,
            cursorColor = colors.primary,
        ),
    )
}
