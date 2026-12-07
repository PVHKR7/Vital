package com.mavik.vital.domain.bp

/** ACC/AHA blood-pressure categories. */
enum class BpCategory(val label: String) {
    NORMAL("Normal"),
    ELEVATED("Elevated"),
    STAGE_1("Stage 1"),
    STAGE_2("Stage 2"),
    CRISIS("Crisis"),
}

/**
 * Categorise a blood-pressure reading (systolic, diastolic). Uses the higher category when the
 * systolic and diastolic values disagree, per the ACC/AHA table:
 *
 * - Normal:   sys < 120 and dia < 80
 * - Elevated: sys 120–129 and dia < 80
 * - Stage 1:  sys 130–139 or dia 80–89
 * - Stage 2:  sys ≥ 140 or dia ≥ 90
 * - Crisis:   sys > 180 or dia > 120
 */
fun categorizeBp(sys: Int, dia: Int): BpCategory = when {
    sys > 180 || dia > 120 -> BpCategory.CRISIS
    sys >= 140 || dia >= 90 -> BpCategory.STAGE_2
    sys >= 130 || dia >= 80 -> BpCategory.STAGE_1
    sys >= 120 && dia < 80 -> BpCategory.ELEVATED
    else -> BpCategory.NORMAL
}
