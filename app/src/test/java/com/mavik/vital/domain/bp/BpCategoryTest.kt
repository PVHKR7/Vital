package com.mavik.vital.domain.bp

import org.junit.Assert.assertEquals
import org.junit.Test

class BpCategoryTest {

    @Test
    fun normalWhenBothBelowThresholds() {
        assertEquals(BpCategory.NORMAL, categorizeBp(119, 79))
        assertEquals(BpCategory.NORMAL, categorizeBp(110, 70))
        assertEquals(BpCategory.NORMAL, categorizeBp(90, 60))
    }

    @Test
    fun elevatedWhenSystolic120To129AndDiastolicBelow80() {
        assertEquals(BpCategory.ELEVATED, categorizeBp(120, 79))
        assertEquals(BpCategory.ELEVATED, categorizeBp(129, 79))
        assertEquals(BpCategory.ELEVATED, categorizeBp(125, 75))
    }

    @Test
    fun stage1WhenSystolic130To139OrDiastolic80To89() {
        assertEquals(BpCategory.STAGE_1, categorizeBp(130, 79))
        assertEquals(BpCategory.STAGE_1, categorizeBp(139, 79))
        assertEquals(BpCategory.STAGE_1, categorizeBp(120, 80))
        assertEquals(BpCategory.STAGE_1, categorizeBp(129, 89))
        assertEquals(BpCategory.STAGE_1, categorizeBp(130, 89))
    }

    @Test
    fun stage2WhenSystolicAtLeast140OrDiastolicAtLeast90() {
        assertEquals(BpCategory.STAGE_2, categorizeBp(140, 70))
        assertEquals(BpCategory.STAGE_2, categorizeBp(140, 90))
        assertEquals(BpCategory.STAGE_2, categorizeBp(130, 90))
        assertEquals(BpCategory.STAGE_2, categorizeBp(180, 120))
    }

    @Test
    fun crisisWhenSystolicAbove180OrDiastolicAbove120() {
        assertEquals(BpCategory.CRISIS, categorizeBp(181, 70))
        assertEquals(BpCategory.CRISIS, categorizeBp(150, 121))
        assertEquals(BpCategory.CRISIS, categorizeBp(200, 150))
    }

    @Test
    fun higherCategoryWinsWhenSystolicAndDiastolicDisagree() {
        assertEquals(BpCategory.STAGE_2, categorizeBp(120, 90)) // sys=Elevated, dia=Stage 2
        assertEquals(BpCategory.STAGE_1, categorizeBp(119, 85)) // sys=Normal, dia=Stage 1
        assertEquals(BpCategory.STAGE_2, categorizeBp(135, 95)) // sys=Stage 1, dia=Stage 2
        assertEquals(BpCategory.CRISIS, categorizeBp(120, 130)) // sys=Elevated, dia=Crisis
    }

    @Test
    fun exactBoundaries() {
        assertEquals(BpCategory.STAGE_2, categorizeBp(180, 120)) // not crisis: 180 !> 180, 120 !> 120
        assertEquals(BpCategory.STAGE_1, categorizeBp(120, 80))  // dia 80 -> Stage 1
        assertEquals(BpCategory.ELEVATED, categorizeBp(120, 79)) // sys 120, dia < 80 -> Elevated
    }
}
