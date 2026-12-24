package com.majkeylab.seliacycles

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PregnancyTest {
    private val start = LocalDate.of(2026, 1, 1)
    private val period = (0L..3L).map { DayLog(start.plusDays(it), bleeding = true, flow = Flow.UNKNOWN) }

    @Test
    fun `weeks count from the last period only while pregnant`() {
        fun progress(day: LocalDate, situation: LifeSituation = LifeSituation.PREGNANT, logs: List<DayLog> = period) =
            Pregnancy.progress(CycleModel(CycleBackup(logs, AppSettings(profile = UserProfile(lifeSituation = situation))), referenceDate = day))
        assertEquals(PregnancyProgress(8, 3, LocalDate.of(2026, 10, 8)), progress(start.plusDays(59)))
        assertNull(progress(start.plusDays(59), LifeSituation.REGULAR_CYCLES))
        assertNull(progress(start.plusDays(59), logs = emptyList()))
        assertNull(progress(start.plusDays(302)), "an old period is not a starting point")
        val pregnant = CycleModel(CycleBackup(period, AppSettings(profile = UserProfile(lifeSituation = LifeSituation.PREGNANT))), referenceDate = start.plusDays(59))
        assertEquals(7 to 0, Pregnancy.progress(pregnant, start.plusDays(49))?.let { it.weeks to it.days }, "a selected earlier day")
        assertNull(Pregnancy.progress(pregnant, start.minusDays(1)))
    }

    @Test
    fun `pausing is offered for the latest positive test until a new period or a negative result`() {
        fun offered(vararg entries: DayLog, situation: LifeSituation = LifeSituation.REGULAR_CYCLES, day: LocalDate = start.plusDays(40)) =
            Pregnancy.shouldOfferPause(CycleModel(CycleBackup(period + entries, AppSettings(profile = UserProfile(lifeSituation = situation))), referenceDate = day))
        val positive = DayLog(start.plusDays(32), pregnancyTest = TestResult.POSITIVE)
        assertTrue(offered(positive))
        assertTrue(offered(positive, DayLog(start.plusDays(33), pregnancyTest = TestResult.INVALID)))
        assertFalse(offered(positive, DayLog(start.plusDays(34), pregnancyTest = TestResult.NEGATIVE)))
        assertFalse(offered(positive, DayLog(start.plusDays(36), bleeding = true, flow = Flow.LIGHT)))
        assertFalse(offered(positive, situation = LifeSituation.PREGNANT))
        assertFalse(offered(positive, day = start.plusDays(100)))
        assertFalse(offered())
    }
}
