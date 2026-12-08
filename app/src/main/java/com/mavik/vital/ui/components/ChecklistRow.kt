package com.mavik.vital.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.VitalMotion
import com.mavik.vital.ui.theme.VitalTypography
import com.mavik.vital.ui.theme.vitalTween

/**
 * Habit / medicine row: 52 dp, circular 24 dp checkbox (forest + cream tick when on),
 * name in ink (no strike-through), streak caption on the right ("12 days" or "—").
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChecklistRow(
    name: String,
    checked: Boolean,
    streakLabel: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    val colors = LocalVitalColors.current
    val haptics = LocalHapticFeedback.current
    val labelColor by animateColorAsState(
        targetValue = if (checked) colors.ink2 else colors.ink,
        animationSpec = vitalTween(VitalMotion.FastMs),
        label = "checkLabel",
    )
    val boxColor by animateColorAsState(
        targetValue = if (checked) colors.primary else colors.surface,
        animationSpec = vitalTween(VitalMotion.FastMs),
        label = "checkBox",
    )
    Row(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .combinedClickable(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggle()
                },
                onLongClick = onLongClick,
            )
            .semantics { contentDescription = if (checked) "$name, checked, $streakLabel" else "$name, not checked" }
            .padding(horizontal = 0.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(boxColor)
                .then(
                    if (checked) Modifier
                    else Modifier.border(1.5.dp, colors.hairline, CircleShape),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(name, style = VitalTypography.body, color = labelColor, modifier = Modifier.weight(1f))
        Text(streakLabel, style = VitalTypography.caption, color = colors.ink3)
    }
}
