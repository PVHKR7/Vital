package com.mavik.vital.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.VitalDarkColors
import com.mavik.vital.domain.bp.BpCategory
import com.mavik.vital.ui.theme.BpCrisisFill
import com.mavik.vital.ui.theme.BpCrisisText
import com.mavik.vital.ui.theme.BrickRose
import com.mavik.vital.ui.theme.BrickRoseDark
import com.mavik.vital.ui.theme.BrickRoseTint
import com.mavik.vital.ui.theme.BrickRoseTintDark
import com.mavik.vital.ui.theme.Clay
import com.mavik.vital.ui.theme.ClayDark
import com.mavik.vital.ui.theme.ClayTint
import com.mavik.vital.ui.theme.ClayTintDark
import com.mavik.vital.ui.theme.Leaf
import com.mavik.vital.ui.theme.LeafDark
import com.mavik.vital.ui.theme.LeafTint
import com.mavik.vital.ui.theme.LeafTintDark
import com.mavik.vital.ui.theme.Ochre
import com.mavik.vital.ui.theme.OchreDark
import com.mavik.vital.ui.theme.OchreTint
import com.mavik.vital.ui.theme.OchreTintDark
import com.mavik.vital.ui.theme.VitalTypography

/** Returns (container colour, content colour) for a category in the given theme mode. */
fun bpCategoryColors(category: BpCategory, dark: Boolean): Pair<Color, Color> = when (category) {
    BpCategory.CRISIS -> BpCrisisFill to BpCrisisText
    BpCategory.NORMAL -> if (dark) LeafTintDark to LeafDark else LeafTint to Leaf
    BpCategory.ELEVATED -> if (dark) OchreTintDark to OchreDark else OchreTint to Ochre
    BpCategory.STAGE_1 -> if (dark) ClayTintDark to ClayDark else ClayTint to Clay
    BpCategory.STAGE_2 -> if (dark) BrickRoseTintDark to BrickRoseDark else BrickRoseTint to BrickRose
}

@Composable
fun BpCategoryChip(category: BpCategory) {
    val (container, content) = bpCategoryColors(category, LocalVitalColors.current == VitalDarkColors)
    Text(
        text = category.label,
        style = VitalTypography.caption.copy(fontWeight = FontWeight.SemiBold, lineHeight = 24.sp),
        color = content,
        modifier = Modifier
            .background(container, RoundedCornerShape(50))
            .padding(horizontal = 10.dp),
    )
}
