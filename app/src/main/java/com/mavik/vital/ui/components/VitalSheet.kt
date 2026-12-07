package com.mavik.vital.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.SurfaceSunkenDark
import com.mavik.vital.ui.theme.VitalTypography

/** Bottom sheet in Vital colours: surface fill, 28 dp top corners, Newsreader title. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VitalSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalVitalColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = colors.surface,
        contentColor = colors.ink,
        scrimColor = SurfaceSunkenDark.copy(alpha = 0.6f),
        tonalElevation = 0.dp,
    ) {
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
        ) {
            Text(title, style = VitalTypography.title, color = colors.ink)
            Spacer(Modifier.height(20.dp))
            content()
        }
    }
}

/** Primary action: forest fill, cream text, 56 dp tall, 14 dp radius. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = LocalVitalColors.current
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
            disabledContainerColor = colors.surfaceSunken,
            disabledContentColor = colors.ink3,
        ),
    ) {
        Text(text, style = VitalTypography.heading)
    }
}

/** Secondary action: surface fill, hairline border, ink text. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalVitalColors.current
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, colors.hairline),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = colors.surface, contentColor = colors.ink),
    ) {
        Text(text, style = VitalTypography.heading)
    }
}

/** Text button: coloured text, no fill. */
@Composable
fun VitalTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = LocalVitalColors.current.primary,
) {
    TextButton(onClick = onClick, modifier = modifier) {
        Text(text, style = VitalTypography.label.copy(fontWeight = FontWeight.SemiBold), color = color)
    }
}

/** Segmented control: sunken track, selected segment on surface. */
@Composable
fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalVitalColors.current
    Row(
        modifier
            .fillMaxWidth()
            .background(colors.surfaceSunken, RoundedCornerShape(12.dp))
            .padding(3.dp),
    ) {
        options.forEachIndexed { index, option ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .background(
                        if (selected) colors.surface else MaterialTheme.colorScheme.surfaceVariant,
                        RoundedCornerShape(9.dp),
                    )
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    option,
                    style = VitalTypography.label.copy(fontWeight = FontWeight.SemiBold),
                    color = if (selected) colors.ink else colors.ink2,
                )
            }
        }
    }
}
