package com.mavik.vital.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------------
// Base neutrals — light
// ---------------------------------------------------------------------------
val BgLight = Color(0xFFF6F1E7)
val SurfaceLight = Color(0xFFFFFCF5)
val SurfaceSunkenLight = Color(0xFFEEE7DA)
val HairlineLight = Color(0xFFE3DACA)
val InkLight = Color(0xFF2A251F)
val Ink2Light = Color(0xFF6A6155)
val Ink3Light = Color(0xFF7F7566)

// Brand — light
val PrimaryLight = Color(0xFF2F5D45)
val OnPrimaryLight = Color(0xFFFFFCF5)
val PrimaryTintLight = Color(0xFFE1EADB)

// ---------------------------------------------------------------------------
// Base neutrals — dark
// ---------------------------------------------------------------------------
val BgDark = Color(0xFF1A1815)
val SurfaceDark = Color(0xFF24211D)
val SurfaceSunkenDark = Color(0xFF14120F)
val HairlineDark = Color(0xFF36322C)
val InkDark = Color(0xFFEEE7DA)
val Ink2Dark = Color(0xFFB3A999)
val Ink3Dark = Color(0xFF8C8273)

// Brand — dark
val PrimaryDark = Color(0xFF8DBF9C)
val OnPrimaryDark = Color(0xFF1A1815)
val PrimaryTintDark = Color(0xFF23332A)

// Sleep toggle ON fill
val SleepActiveLight = Color(0xFF53568A)
val SleepActiveDark = Color(0xFF3D3F66)

// ---------------------------------------------------------------------------
// Blood-pressure status
// ---------------------------------------------------------------------------
val BpNormalLight = Color(0xFF457040)
val BpNormalDark = Color(0xFF9CC58F)
val BpElevatedLight = Color(0xFF87631A)
val BpElevatedDark = Color(0xFFDDB869)
val BpStage1Light = Color(0xFF9C5233)
val BpStage1Dark = Color(0xFFE0A080)
val BpStage2Light = Color(0xFFA23E4C)
val BpStage2Dark = Color(0xFFE38C97)
val BpCrisisFill = Color(0xFF8C2A2A)
val BpCrisisText = Color(0xFFFFFCF5)

// ---------------------------------------------------------------------------
// Metric colours (light / light tint / dark / dark tint)
// ---------------------------------------------------------------------------
val Clay = Color(0xFF9C5233)
val ClayTint = Color(0xFFF3E2D6)
val ClayDark = Color(0xFFE0A080)
val ClayTintDark = Color(0xFF3A2A21)

val BrickRose = Color(0xFFA23E4C)
val BrickRoseTint = Color(0xFFF4DEDF)
val BrickRoseDark = Color(0xFFE38C97)
val BrickRoseTintDark = Color(0xFF3A2427)

val Leaf = Color(0xFF457040)
val LeafTint = Color(0xFFE2EBD9)
val LeafDark = Color(0xFF9CC58F)
val LeafTintDark = Color(0xFF263322)

val Lake = Color(0xFF2F6F82)
val LakeTint = Color(0xFFDCEAEC)
val LakeDark = Color(0xFF86C0CF)
val LakeTintDark = Color(0xFF1F3237)

val Dusk = Color(0xFF53568A)
val DuskTint = Color(0xFFE3E3F0)
val DuskDark = Color(0xFFA9ACDD)
val DuskTintDark = Color(0xFF2A2A3D)

val Ochre = Color(0xFF87631A)
val OchreTint = Color(0xFFF2E7CC)
val OchreDark = Color(0xFFDDB869)
val OchreTintDark = Color(0xFF3A311C)

val Plum = Color(0xFF83507A)
val PlumTint = Color(0xFFEFE0EA)
val PlumDark = Color(0xFFD29CC6)
val PlumTintDark = Color(0xFF352533)

val Moss = Color(0xFF5E6E2E)
val MossTint = Color(0xFFE8EBD3)
val MossDark = Color(0xFFB9C77F)
val MossTintDark = Color(0xFF2E3220)

// Habits / medicines / journal = forest (= primary)
val Forest = Color(0xFF2F5D45)
val ForestTint = Color(0xFFE1EADB)
val ForestDark = Color(0xFF8DBF9C)
val ForestTintDark = Color(0xFF23332A)

/**
 * The full base + brand palette for one theme mode.
 */
data class VitalColors(
    val bg: Color,
    val surface: Color,
    val surfaceSunken: Color,
    val hairline: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryTint: Color,
    val sleepActive: Color,
    val onSleepActive: Color,
)

val VitalLightColors = VitalColors(
    bg = BgLight,
    surface = SurfaceLight,
    surfaceSunken = SurfaceSunkenLight,
    hairline = HairlineLight,
    ink = InkLight,
    ink2 = Ink2Light,
    ink3 = Ink3Light,
    primary = PrimaryLight,
    onPrimary = OnPrimaryLight,
    primaryTint = PrimaryTintLight,
    sleepActive = SleepActiveLight,
    onSleepActive = SurfaceLight,
)

val VitalDarkColors = VitalColors(
    bg = BgDark,
    surface = SurfaceDark,
    surfaceSunken = SurfaceSunkenDark,
    hairline = HairlineDark,
    ink = InkDark,
    ink2 = Ink2Dark,
    ink3 = Ink3Dark,
    primary = PrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryTint = PrimaryTintDark,
    sleepActive = SleepActiveDark,
    onSleepActive = InkDark,
)
