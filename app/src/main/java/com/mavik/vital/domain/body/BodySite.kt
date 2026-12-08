package com.mavik.vital.domain.body

/**
 * The 13 tape-measure sites from AGENTS.md §2.4.
 * Paired left/right sites share one check-in step (two fields).
 */
enum class BodySite(
    val key: String,
    val label: String,
    val howTo: String,
    val side: Side = Side.CENTER,
) {
    CHEST_UPPER(
        "chestUpper",
        "Upper chest",
        "Under the armpits, above the nipples, arms relaxed down",
    ),
    CHEST(
        "chest",
        "Chest",
        "Across the nipples, after a normal breath out",
    ),
    CHEST_LOWER(
        "chestLower",
        "Lower chest",
        "Just under the chest muscle, around the ribcage",
    ),
    BICEP_L(
        "bicepL",
        "Bicep, left",
        "Widest part of the upper arm, arm relaxed by your side",
        Side.LEFT,
    ),
    BICEP_R(
        "bicepR",
        "Bicep, right",
        "Widest part of the upper arm, arm relaxed by your side",
        Side.RIGHT,
    ),
    TUMMY(
        "tummy",
        "Tummy",
        "Around the belly button, relaxed, after a normal breath out",
    ),
    TUMMY_LOWER(
        "tummyLower",
        "Lower tummy",
        "About 3 fingers (≈5 cm) below the belly button",
    ),
    UPPER_THIGH_L(
        "upperThighL",
        "Upper thigh, left",
        "Just below the buttock crease, standing, weight on both feet",
        Side.LEFT,
    ),
    UPPER_THIGH_R(
        "upperThighR",
        "Upper thigh, right",
        "Just below the buttock crease, standing, weight on both feet",
        Side.RIGHT,
    ),
    THIGH_L(
        "thighL",
        "Thigh, left",
        "Halfway between the hip crease and the top of the kneecap",
        Side.LEFT,
    ),
    THIGH_R(
        "thighR",
        "Thigh, right",
        "Halfway between the hip crease and the top of the kneecap",
        Side.RIGHT,
    ),
    CALF_L(
        "calfL",
        "Calf, left",
        "Widest part of the calf",
        Side.LEFT,
    ),
    CALF_R(
        "calfR",
        "Calf, right",
        "Widest part of the calf",
        Side.RIGHT,
    ),
    ;

    enum class Side { LEFT, RIGHT, CENTER }

    companion object {
        val ALL: List<BodySite> = entries

        fun fromKey(key: String): BodySite? = entries.firstOrNull { it.key == key }

        /** Display name for a left/right pair row (e.g. "Bicep"). */
        fun pairLabel(left: BodySite, right: BodySite): String = when (left) {
            BICEP_L -> "Bicep"
            UPPER_THIGH_L -> "Upper thigh"
            THIGH_L -> "Thigh"
            CALF_L -> "Calf"
            else -> left.label
        }
    }
}

/** One guided-flow step: a single site, or a left/right pair. */
data class CheckInStep(
    val sites: List<BodySite>,
    val title: String,
    val howTo: String,
) {
    val isPaired: Boolean get() = sites.size == 2
    val siteKeys: List<String> get() = sites.map { it.key }
}

/** Ordered check-in steps (paired L/R on the same step). */
val CheckInSteps: List<CheckInStep> = listOf(
    CheckInStep(listOf(BodySite.CHEST_UPPER), BodySite.CHEST_UPPER.label, BodySite.CHEST_UPPER.howTo),
    CheckInStep(listOf(BodySite.CHEST), BodySite.CHEST.label, BodySite.CHEST.howTo),
    CheckInStep(listOf(BodySite.CHEST_LOWER), BodySite.CHEST_LOWER.label, BodySite.CHEST_LOWER.howTo),
    CheckInStep(
        listOf(BodySite.BICEP_L, BodySite.BICEP_R),
        "Bicep",
        BodySite.BICEP_L.howTo,
    ),
    CheckInStep(listOf(BodySite.TUMMY), BodySite.TUMMY.label, BodySite.TUMMY.howTo),
    CheckInStep(listOf(BodySite.TUMMY_LOWER), BodySite.TUMMY_LOWER.label, BodySite.TUMMY_LOWER.howTo),
    CheckInStep(
        listOf(BodySite.UPPER_THIGH_L, BodySite.UPPER_THIGH_R),
        "Upper thigh",
        BodySite.UPPER_THIGH_L.howTo,
    ),
    CheckInStep(
        listOf(BodySite.THIGH_L, BodySite.THIGH_R),
        "Thigh",
        BodySite.THIGH_L.howTo,
    ),
    CheckInStep(
        listOf(BodySite.CALF_L, BodySite.CALF_R),
        "Calf",
        BodySite.CALF_L.howTo,
    ),
)

/** Table rows: unpaired alone, pairs side by side. */
data class BodyTableRow(
    val label: String,
    val left: BodySite,
    val right: BodySite? = null,
)

val BodyTableRows: List<BodyTableRow> = listOf(
    BodyTableRow("Upper chest", BodySite.CHEST_UPPER),
    BodyTableRow("Chest", BodySite.CHEST),
    BodyTableRow("Lower chest", BodySite.CHEST_LOWER),
    BodyTableRow("Bicep", BodySite.BICEP_L, BodySite.BICEP_R),
    BodyTableRow("Tummy", BodySite.TUMMY),
    BodyTableRow("Lower tummy", BodySite.TUMMY_LOWER),
    BodyTableRow("Upper thigh", BodySite.UPPER_THIGH_L, BodySite.UPPER_THIGH_R),
    BodyTableRow("Thigh", BodySite.THIGH_L, BodySite.THIGH_R),
    BodyTableRow("Calf", BodySite.CALF_L, BodySite.CALF_R),
)

val CheckInProtocolLines = listOf(
    "Morning, after the toilet",
    "Before eating or training",
    "Same tape each time",
    "Tape snug but not pressing into the skin",
    "Never flexed",
)
