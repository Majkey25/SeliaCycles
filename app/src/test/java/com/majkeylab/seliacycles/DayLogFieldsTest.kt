package com.majkeylab.seliacycles

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DayLogFieldsTest {
    @Test fun simpleModeCannotOpenHiddenTrackersThroughARecordedValue() {
        val basic = editableDayFields(UiMode.SIMPLE, showFertility = true, flow = false, contraception = false)
        assertEquals(listOf(DayField.MOOD, DayField.SYMPTOMS, DayField.TAGS, DayField.NOTE), basic)
        val period = editableDayFields(UiMode.SIMPLE, showFertility = false, flow = true, contraception = true)
        assertEquals(listOf(DayField.CONTRACEPTION, DayField.FLOW) + basic, period)
    }

    @Test fun standardAndDetailedShortcutsRespectFertilityAndNeverOfferImportedText() {
        for (mode in listOf(UiMode.STANDARD, UiMode.DETAILED)) {
            val fields = editableDayFields(mode, showFertility = false, flow = false, contraception = false)
            assertTrue(DayField.SLEEP in fields && DayField.PAIN in fields)
            assertFalse(DayField.CONTRACEPTION in fields || DayField.FLOW in fields || DayField.IMPORTED in fields)
            val fertility = setOf(DayField.MUCUS, DayField.OVULATION, DayField.PREGNANCY)
            assertTrue(fields.intersect(fertility).isEmpty())
            val enabled = editableDayFields(mode, showFertility = true, flow = false, contraception = false)
            assertEquals(fertility, enabled.toSet() - fields.toSet())
        }
    }
}
