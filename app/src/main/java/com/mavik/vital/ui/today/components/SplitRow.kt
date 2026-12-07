package com.mavik.vital.ui.today.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.VitalTypography

/** Value size inside two-column cards (weight, BP), per design/preview.html. */
val SplitNumberStyle = VitalTypography.numberL.copy(fontSize = 24.sp, lineHeight = 30.sp)

/** Two equal columns separated by a hairline rule. */
@Composable
fun SplitRow(
    left: @Composable () -> Unit,
    right: @Composable () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(top = 14.dp),
    ) {
        Box(Modifier.weight(1f)) { left() }
        VerticalDivider(
            modifier = Modifier.padding(horizontal = 14.dp),
            color = LocalVitalColors.current.hairline,
        )
        Box(Modifier.weight(1f)) { right() }
    }
}
