package com.majkeylab.seliacycles

import java.time.LocalDate
import java.time.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OvulationSignalsTest {
    private val first = LocalDate.of(2026, 6, 1)

    @Test
    fun `readings stay inside their cycle across empty cycles and unsorted imports`() {
        val starts = List(4) { first.plusDays(it * 28L) }
        val logs = listOf(101L, 84L, 56L, 28L, 15L, 0L, -5L).map {
            DayLog(first.plusDays(it), ovulationTest = TestResult.POSITIVE)
        }
        assertEquals(
            mapOf(
                starts[0] to ObservedOvulation(first.plusDays(16), OvulationEvidence.TEST),
                starts[3] to ObservedOvulation(first.plusDays(102), OvulationEvidence.TEST),
            ),
            CycleSignals.of(CycleBackup(logs), starts).observed,
        )
    }

    @Test
    fun `only the next six readings are used to verify a rise`() {
        val logs = (0L..30L).map { day ->
            DayLog(first.plusDays(day), temperatureC = if (day in 6L..14L) 36.9 else 36.4)
        }
        assertEquals(first.plusDays(6), OvulationDetector.temperatureShift(logs)?.firstHighDay)
    }

    @Test
    fun `three readings above the previous six place ovulation on the day before the rise`() {
        val rise = first.plusDays(16)
        val signal = OvulationDetector.find(temperatures(first.plusDays(8), rise, highDays = 5))
        assertEquals(ObservedOvulation(rise.minusDays(1), OvulationEvidence.TEMPERATURE), signal)
    }

    @Test
    fun `a rise of exactly two tenths counts despite binary rounding`() {
        val low = (0L..5L).map { DayLog(first.plusDays(it), temperatureC = 36.4) }
        val high = listOf(36.5, 36.5, 36.6).mapIndexed { index, value -> DayLog(first.plusDays(6L + index), temperatureC = value) }
        assertEquals(first.plusDays(6), OvulationDetector.temperatureShift(low + high)?.firstHighDay)
        val weaker = high.dropLast(1) + DayLog(first.plusDays(8), temperatureC = 36.59)
        assertNull(OvulationDetector.temperatureShift(low + weaker))
    }

    @Test
    fun `fever spikes sparse readings and long gaps do not create ovulation`() {
        val spike = (0L..12L).map { DayLog(first.plusDays(it), temperatureC = if (it == 7L) 38.2 else 36.4) }
        assertNull(OvulationDetector.find(spike))
        assertNull(OvulationDetector.find(temperatures(first, first.plusDays(8), highDays = 2)))
        val gap = temperatures(first, first.plusDays(8), highDays = 5).filterNot { it.day in first.plusDays(5)..first.plusDays(9) }
        assertNull(OvulationDetector.find(gap))
    }

    @Test
    fun `several days of fever are not a temperature rise`() {
        val normal = (0L..6L).map { DayLog(first.plusDays(it), temperatureC = 36.4) }
        val fever = (7L..10L).map { DayLog(first.plusDays(it), temperatureC = 38.4) }
        val recovered = (11L..14L).map { DayLog(first.plusDays(it), temperatureC = 36.4) }
        assertNull(OvulationDetector.find(normal + fever + recovered))
    }

    @Test
    fun `a positive test right after the period does not shorten the cycle`() {
        val backup = history(listOf(first, first.plusDays(28)), listOf(14))
        val early = DayLog(first.plusDays(30), ovulationTest = TestResult.POSITIVE)
        val merged = backup.copy(logs = backup.logs.map { if (it.day == early.day) it.copy(ovulationTest = TestResult.POSITIVE) else it })
        val model = CycleModel(merged, referenceDate = first.plusDays(33))
        assertEquals(first.plusDays(56), model.prediction.nextPeriodStart)
        assertTrue(first.plusDays(28) !in model.signals.observed)
    }

    @Test
    fun `the last run of positive tests counts and a temperature rise outranks it`() {
        val tests = listOf(9L, 10L, 15L, 16L).map { DayLog(first.plusDays(it), ovulationTest = TestResult.POSITIVE) }
        assertEquals(ObservedOvulation(first.plusDays(16), OvulationEvidence.TEST), OvulationDetector.find(tests))
        assertNull(OvulationDetector.find(listOf(DayLog(first, ovulationTest = TestResult.NEGATIVE))))
        val both = temperatures(first.plusDays(8), first.plusDays(17), highDays = 4) + tests.filter { it.day < first.plusDays(8) }
        assertEquals(OvulationEvidence.TEMPERATURE, OvulationDetector.find(both.sortedBy(DayLog::day))?.evidence)
    }

    @Test
    fun `luteal phase is learned from two cycles and used for the others`() {
        val starts = listOf(first, first.plusDays(28), first.plusDays(56), first.plusDays(84))
        val one = CycleModel(history(starts, ovulationDaysBeforeNext = listOf(null, 11, null)), referenceDate = starts.last())
        assertEquals(14, one.signals.lutealPhaseLength)
        assertEquals(0, one.signals.learnedCycles)

        val two = CycleModel(history(starts, ovulationDaysBeforeNext = listOf(null, 11, 11)), referenceDate = starts.last())
        assertEquals(11, two.signals.lutealPhaseLength)
        assertEquals(2, two.signals.learnedCycles)
        val unsignalled = two.fertilityEstimates.single { it.periodStart == starts[1] }
        assertEquals(starts[1].minusDays(11), unsignalled.ovulation)
        assertNull(unsignalled.evidence)
        assertEquals(OvulationEvidence.TEST, two.fertilityEstimates.single { it.periodStart == starts[2] }.evidence)
    }

    @Test
    fun `a manual luteal phase keeps observed cycles but learns nothing`() {
        val starts = listOf(first, first.plusDays(28), first.plusDays(56))
        val settings = AppSettings(lutealPhaseAutomatic = false, lutealPhaseLength = 13)
        val model = CycleModel(history(starts, listOf(11, 11), settings), referenceDate = starts.last())
        assertEquals(13, model.signals.lutealPhaseLength)
        assertEquals(starts[1].minusDays(11), model.fertilityEstimates.single { it.periodStart == starts[1] }.ovulation)
        assertEquals(starts[2].plusDays(28 - 13), model.fertilityEstimates.first { it.periodStart > starts[2] }.ovulation)
    }

    @Test
    fun `a late ovulation moves the next period and every later estimate together`() {
        val starts = listOf(first, first.plusDays(28), first.plusDays(56))
        val today = starts.last().plusDays(22)
        val calendarOnly = CycleModel(history(starts, listOf(14, 14)), referenceDate = today)
        assertEquals(starts.last().plusDays(28), calendarOnly.prediction.nextPeriodStart)

        val positive = DayLog(starts.last().plusDays(19), ovulationTest = TestResult.POSITIVE)
        val backup = calendarOnly.backup.let { it.copy(logs = it.logs + positive) }
        val model = CycleModel(backup, referenceDate = today)
        val ovulation = starts.last().plusDays(20)
        val next = ovulation.plusDays(14)
        assertEquals(next, model.prediction.nextPeriodStart)
        assertEquals(34, model.prediction.currentCycleLength)
        assertEquals(28, model.prediction.averageCycleLength)
        assertEquals(next.plusDays(28), model.prediction.estimatedPeriodStarts[1])
        val insight = model.forDate(today)
        assertEquals(ovulation, insight.fertility?.ovulation)
        assertEquals(OvulationEvidence.TEST, insight.fertility?.evidence)
        assertEquals(CyclePhase.LUTEAL, insight.phase)
        assertEquals(FertilityStatus.OVULATION, model.forDate(ovulation).fertilityStatus)

        val (nearEarliest, nearLatest) = model.prediction.uncertaintyWindow(next)
        val (farEarliest, farLatest) = model.prediction.uncertaintyWindow(next.plusDays(28))
        assertTrue(farLatest.toEpochDay() - farEarliest.toEpochDay() > nearLatest.toEpochDay() - nearEarliest.toEpochDay())
    }

    @Test
    fun `a signal also replaces the saved forecast after the month changes`() {
        val starts = listOf(LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 31), LocalDate.of(2027, 1, 28))
        val base = history(starts, listOf(14, 14))
        val backup = base.copy(logs = base.logs + DayLog(LocalDate.of(2027, 2, 17), ovulationTest = TestResult.POSITIVE))
        val saved = LocalDate.of(2027, 2, 25)
        val snapshots = mapOf(YearMonth.of(2027, 2) to
            ForecastSnapshot(YearMonth.of(2027, 2), saved, saved.minusDays(2), saved.plusDays(2), 5, reconstructed = false))
        listOf(LocalDate.of(2027, 2, 27), LocalDate.of(2027, 3, 1)).forEach { today ->
            val content = CycleContent(backup, snapshots, today)
            assertEquals(LocalDate.of(2027, 3, 4), content.todayInsight.nextPeriodStart, "next period on $today")
            assertEquals(CyclePhase.LUTEAL, content.todayInsight.phase, "phase on $today")
            assertEquals(listOf(LocalDate.of(2027, 2, 18)),
                content.model.fertilityEstimates.map { it.ovulation }.filter { it > starts.last() && it < LocalDate.of(2027, 3, 4) })
        }
        val march = CycleContent(backup, snapshots, LocalDate.of(2027, 3, 1))
        assertEquals(CalendarPeriodLayer.PREDICTED,
            CalendarTracks(march, showFertility = true, showOriginalForecasts = true).forDay(saved).period, "the original stays available")
    }

    @Test
    fun `a short false rise gives way to later evidence but a drop before the period does not`() {
        fun day(index: Long, value: Double, test: TestResult? = null) = DayLog(first.plusDays(index), temperatureC = value, ovulationTest = test)
        val noisy = (1L..7L).map { day(it, 36.4) } + (8L..10L).map { day(it, 36.65) } +
            (11L..17L).map { day(it, 36.4, TestResult.POSITIVE.takeIf { _ -> it == 16L }) }
        assertEquals(ObservedOvulation(first.plusDays(17), OvulationEvidence.TEST), OvulationDetector.find(noisy))
        val confirmed = noisy + (18L..22L).map { day(it, 36.75) }
        assertEquals(ObservedOvulation(first.plusDays(17), OvulationEvidence.TEMPERATURE), OvulationDetector.find(confirmed))
        val premenstrualDrop = (8L..14L).map { day(it, 36.4) } + (15L..25L).map { day(it, 36.75) } + (26L..27L).map { day(it, 36.35) }
        assertEquals(first.plusDays(14), OvulationDetector.find(premenstrualDrop)?.day)
        val oneLowReading = (8L..14L).map { day(it, 36.4) } + (15L..17L).map { day(it, 36.75) } + day(18, 36.35)
        assertEquals(first.plusDays(14), OvulationDetector.find(oneLowReading)?.day)
    }

    @Test
    fun `calendar day details and widget tracks agree when signals move ovulation`() {
        val starts = listOf(first, first.plusDays(28), first.plusDays(56))
        val today = starts.last().plusDays(22)
        val base = history(starts, listOf(12, 12))
        val backup = base.copy(logs = base.logs + DayLog(starts.last().plusDays(18), ovulationTest = TestResult.POSITIVE))
        val content = CycleContent(backup, emptyMap(), today)
        val tracks = CalendarTracks(content, showFertility = true)
        val dates = (0L..150L).map(first::plusDays)
        val levels = DailyFertility.forDates(dates, backup, content.prediction, content.periodEstimates, today)
        dates.forEach { date ->
            val day = tracks.forDay(date)
            assertEquals(day.ovulation, levels[date] == DailyFertilityLevel.ESTIMATED_OVULATION, "ovulation on $date")
            assertEquals(day.fertile && !day.ovulation, levels[date] == DailyFertilityLevel.FERTILE_WINDOW, "fertile on $date")
            if (day.ovulation) assertEquals(FertilityStatus.OVULATION, content.model.forDate(date).fertilityStatus, "details on $date")
        }
    }

    @Test
    fun `fixed cycle length and hormonal contraception ignore recorded signals`() {
        val starts = listOf(first, first.plusDays(28), first.plusDays(56))
        val today = starts.last().plusDays(22)
        val positive = DayLog(starts.last().plusDays(19), ovulationTest = TestResult.POSITIVE)
        listOf(
            AppSettings(cycleLengthOverride = 28),
            AppSettings(profile = UserProfile(lifeSituation = LifeSituation.HORMONAL_CONTRACEPTION)),
        ).forEach { settings ->
            val base = history(starts, listOf(14, 14), settings)
            val model = CycleModel(base.copy(logs = base.logs + positive), referenceDate = today)
            assertEquals(starts.last().plusDays(28), model.prediction.nextPeriodStart)
        }
    }

    private fun temperatures(from: LocalDate, rise: LocalDate, highDays: Int): List<DayLog> =
        generateSequence(from) { it.plusDays(1) }.takeWhile { it < rise.plusDays(highDays.toLong()) }.map {
            DayLog(it, temperatureC = if (it < rise) 36.4 + (it.dayOfMonth % 3) * 0.02 else 36.75)
        }.toList()

    /** Five bleeding days per start; a value places a positive test so that ovulation falls that many days before the next start. */
    private fun history(starts: List<LocalDate>, ovulationDaysBeforeNext: List<Int?>, settings: AppSettings = AppSettings()) = CycleBackup(
        logs = starts.flatMap { start -> (0L..4L).map { DayLog(start.plusDays(it), bleeding = true, flow = Flow.MEDIUM) } } +
            ovulationDaysBeforeNext.mapIndexedNotNull { index, days ->
                days?.let { DayLog(starts[index + 1].minusDays(it + 1L), ovulationTest = TestResult.POSITIVE) }
            },
        settings = settings,
    )
}
