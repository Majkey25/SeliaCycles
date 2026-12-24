package com.majkeylab.seliacycles

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CycleOverviewTest {
    private val start = LocalDate.of(2026, 1, 1)

    @Test
    fun `ring covers the expected cycle and grows with a late period`() {
        val backup = backup(28, 28)
        val last = start.plusDays(56)
        val ring = assertNotNull(cycleRing(CycleContent(backup, emptyMap(), last.plusDays(9)), showFertility = true))
        assertEquals(28, ring.days.size)
        assertEquals(9, ring.today)
        assertEquals(List(5) { RingDay.RECORDED }, ring.days.take(5))
        assertEquals(RingDay.OVULATION, ring.days[14])
        assertEquals(RingDay.FERTILE, ring.days[13])
        assertEquals(RingDay.PLAIN, ring.days.last())
        assertTrue(assertNotNull(cycleRing(CycleContent(backup, emptyMap(), last), showFertility = false)).days.none { it == RingDay.FERTILE })

        val late = assertNotNull(cycleRing(CycleContent(backup, emptyMap(), last.plusDays(32)), showFertility = true))
        assertEquals(33, late.days.size)
        assertEquals(32, late.today)
    }

    @Test
    fun `ring follows the selected day into past and expected cycles`() {
        val backup = backup(30, 28)
        val last = start.plusDays(58)
        val content = CycleContent(backup, emptyMap(), last.plusDays(9))
        fun ring(day: LocalDate) = assertNotNull(cycleRing(content, showFertility = true, day))

        val past = ring(start.plusDays(12))
        assertEquals(listOf(start, 30, 12, 30, null), listOf(past.start, past.days.size, past.selected, past.elapsed, past.today))
        assertEquals(start.plusDays(29), past.dayAt(past.days.lastIndex))

        val current = ring(last.plusDays(20))
        assertEquals(listOf(last, 20, 9), listOf(current.start, current.selected, current.today))

        val expected = ring(last.plusDays(content.prediction.currentCycleLength + 3L))
        assertEquals(content.prediction.nextPeriodStart, expected.start)
        assertEquals(listOf(3, 0, null), listOf(expected.selected, expected.elapsed, expected.today))
        assertNull(cycleRing(content, true, start.minusDays(1)))

        // An overdue period has not started, so tomorrow still belongs to the running cycle.
        val late = CycleContent(backup, emptyMap(), last.plusDays(31))
        assertEquals(last to 32, assertNotNull(cycleRing(late, true, last.plusDays(32))).let { it.start to it.selected })
    }

    @Test
    fun `a touch selects a day only on the ring itself`() {
        assertEquals(0, ringIndexAt(1f, -95f, 100f, 28))
        assertEquals(7, ringIndexAt(95f, 1f, 100f, 28))
        assertEquals(14, ringIndexAt(-1f, 95f, 100f, 28))
        assertEquals(27, ringIndexAt(-1f, -95f, 100f, 28))
        assertNull(ringIndexAt(10f, 10f, 100f, 28), "the middle opens the day")
        assertNull(ringIndexAt(90f, 90f, 100f, 28), "outside the ring")
    }

    @Test
    fun `ring is absent without a current cycle`() {
        assertNull(cycleRing(CycleContent(CycleBackup(), emptyMap(), start), true))
        assertNull(cycleRing(CycleContent(backup(28), emptyMap(), start.plusYears(1)), true))
        assertNull(cycleRing(CycleContent(backup(28).copy(settings = AppSettings(predictionsEnabled = false)), emptyMap(), start.plusDays(30)), true))
    }

    @Test
    fun `health notes need repeated evidence and respect context`() {
        assertEquals(emptyList(), notes(backup(28, 29, 27, 28)))
        assertEquals(emptyList(), notes(backup(22, 22, 22)), "three cycles are not enough")
        assertEquals(listOf(CycleHealthNote.SHORT_CYCLES), notes(backup(22, 23, 28, 28)))
        assertEquals(listOf(CycleHealthNote.LONG_CYCLES, CycleHealthNote.VARIABLE_CYCLES), notes(backup(40, 28, 41, 28)))
        assertEquals(emptyList(), notes(backup(45, 28, 28, 28)), "one long cycle may be a missed entry")
        assertEquals(emptyList(), notes(backup(28, 28, 300, 28, 28)), "a tracking gap is not a cycle")
        assertEquals(listOf(CycleHealthNote.VARIABLE_CYCLES), notes(backup(25, 37, 26, 38, 27)))
        assertEquals(listOf(CycleHealthNote.LONG_PERIODS), notes(backup(28, 28, 28, 28, periodDays = 9)))
        val teenager = AppSettings(profile = UserProfile(age = 15))
        assertEquals(emptyList(), notes(backup(22, 23, 28, 28).copy(settings = teenager)))
        val contraception = AppSettings(profile = UserProfile(lifeSituation = LifeSituation.HORMONAL_CONTRACEPTION))
        assertEquals(emptyList(), notes(backup(22, 23, 28, 28).copy(settings = contraception)))
    }

    @Test
    fun `report keeps twelve completed cycles and leaves private entries out`() {
        val base = backup(*IntArray(14) { 28 })
        val last = start.plusDays(14 * 28L)
        val backup = base.copy(logs = base.logs.map {
            if (it.day == last) it.copy(flow = Flow.HEAVY, painLevel = 6, symptoms = setOf(Symptom.CRAMPS), note = "private") else it
        } + DayLog(last.plusDays(8), symptoms = setOf(Symptom.CRAMPS, Symptom.ACNE), intimacy = Intimacy.SEX))
        val report = assertNotNull(CycleReport.from(CycleModel(backup, referenceDate = last.plusDays(10))))
        assertEquals(13, report.cycles.size)
        assertEquals(ReportCycle(last, null, 5, Flow.HEAVY, 6), report.cycles.first())
        assertEquals(28, report.averageCycle)
        assertEquals(5, report.averagePeriod)
        assertEquals(listOf(ReportSymptom(Symptom.CRAMPS, 2, 1), ReportSymptom(Symptom.ACNE, 1, 1)), report.symptoms)
        assertFalse("private" in report.toString())
        assertNull(CycleReport.from(CycleModel(CycleBackup(), referenceDate = start)))
    }

    @Test
    fun `report averages leave out tracking gaps and say so`() {
        val backup = backup(28, 28, 300, 28, 28)
        val report = assertNotNull(CycleReport.from(CycleModel(backup, referenceDate = backup.logs.maxOf(DayLog::day))))
        assertEquals(28, report.averageCycle)
        assertEquals(28, report.longestCycle)
        assertTrue(report.hasGaps)
        assertTrue(report.cycles.any { it.cycleDays == 300 }, "the table still shows the recorded dates")
    }

    @Test
    fun `trend follows the cycle for temperature and a window for sleep`() {
        val base = backup(28, 28)
        val last = start.plusDays(56)
        val readings = (6L..20L).map { DayLog(last.plusDays(it), temperatureC = if (it < 15) 36.4 else 36.7, sleepHours = 7.0 + it % 2) }
        val model = CycleModel(base.copy(logs = base.logs + readings), referenceDate = last.plusDays(20))
        val temperature = assertNotNull(MeasurementTrend.of(model, Measurement.TEMPERATURE))
        assertEquals(last, temperature.start)
        assertEquals(36.4, temperature.coverLine)
        assertEquals(last.plusDays(14), temperature.ovulation)
        assertEquals(15, temperature.points.size)
        assertEquals(last.plusDays(6), temperature.nearest(-3f).day)
        assertEquals(last.plusDays(20), temperature.nearest(9f).day)
        val sleep = assertNotNull(MeasurementTrend.of(model, Measurement.SLEEP))
        assertEquals(90L, sleep.end.toEpochDay() - sleep.start.toEpochDay() + 1)
        assertNull(MeasurementTrend.of(model, Measurement.WEIGHT))
        assertEquals(listOf(Measurement.TEMPERATURE, Measurement.SLEEP), MeasurementTrend.available(model).map { it.measurement })
    }

    @Test
    fun `quick symptoms put the recent personal ones first`() {
        val logs = listOf(3L, 5L).map { DayLog(start.plusDays(it), symptoms = setOf(Symptom.BACKACHE)) } +
            DayLog(start.plusDays(6), symptoms = setOf(Symptom.ACNE)) + DayLog(start.minusYears(2), symptoms = setOf(Symptom.CRAVINGS))
        assertEquals(listOf(Symptom.BACKACHE, Symptom.ACNE, Symptom.CRAMPS, Symptom.HEADACHE), quickSymptoms(logs, start.plusDays(10)))
        assertEquals(listOf(Symptom.BACKACHE, Symptom.ACNE, Symptom.HOT_FLASHES, Symptom.NIGHT_SWEATS),
            quickSymptoms(logs, start.plusDays(10), LifeSituation.PERIMENOPAUSE))
    }

    @Test
    fun `week strip covers every supported date for both week starts`() {
        listOf(java.time.DayOfWeek.MONDAY, java.time.DayOfWeek.SUNDAY).forEach { firstDay ->
            listOf(DayLog.MIN_DATE, start, start.plusDays(3), DayLog.MAX_DATE).forEach { day ->
                val page = CalendarPaging.weekPageFor(day, firstDay)
                assertTrue(page in 0 until CalendarPaging.weekCount)
                val week = CalendarPaging.weekDays(page, firstDay)
                assertTrue(day in week)
                assertEquals(firstDay, week.first().dayOfWeek)
            }
        }
    }

    @Test
    fun `reminder check runs at the chosen local time across a clock change`() {
        val zone = ZoneId.of("Europe/Prague")
        fun at(day: LocalDate, hour: Int, minute: Int = 0) = ZonedDateTime.of(day, LocalTime.of(hour, minute), zone)
        assertEquals(at(start, 9), nextReminderCheck(9 * 60, at(start, 8, 59)))
        assertEquals(at(start.plusDays(1), 9), nextReminderCheck(9 * 60, at(start, 9)))
        val beforeSummerTime = LocalDate.of(2026, 3, 28)
        val next = nextReminderCheck(9 * 60, at(beforeSummerTime, 9, 1))
        assertEquals(at(beforeSummerTime.plusDays(1), 9), next)
        assertEquals(22L * 60 + 59, java.time.Duration.between(at(beforeSummerTime, 9, 1), next).toMinutes())
    }

    @Test
    fun `lock returns after the grace period but not during rotation or another screen of the app`() {
        val session = LockSession(graceMillis = 60_000)
        assertTrue(session.onStart(enabled = true, now = 0), "a new process starts locked")
        session.unlock()
        session.onStop(10_000)
        assertFalse(session.onStart(true, 10_050), "rotation")
        session.onStart(true, 20_000) // A second activity starts before the first one stops.
        session.onStop(20_100)
        assertFalse(session.onStart(true, 500_000), "the app stayed visible")
        session.onStop(500_100)
        session.onStop(500_200)
        assertFalse(session.onStart(true, 560_000), "a short trip away")
        session.onStop(561_000)
        assertTrue(session.onStart(true, 621_001), "a longer trip away")
        assertTrue(session.onStart(true, 621_002), "still locked until the user unlocks")
        assertFalse(LockSession().onStart(enabled = false, now = 0))

        val slowPin = LockSession(graceMillis = 60_000)
        assertTrue(slowPin.onStart(true, 0))
        slowPin.onStop(1_000) // The system PIN screen covers the app.
        slowPin.unlock()
        assertFalse(slowPin.onStart(true, 90_000), "a slow but successful unlock")
        slowPin.onStop(100_000)
        assertTrue(slowPin.onStart(true, 200_000), "the next long absence still locks")
    }

    private fun notes(backup: CycleBackup) =
        CycleHealth.notes(CycleModel(backup, referenceDate = backup.logs.maxOf(DayLog::day).plusDays(3)))

    private fun backup(vararg cycles: Int, periodDays: Int = 5): CycleBackup {
        val starts = cycles.runningFold(start) { day, length -> day.plusDays(length.toLong()) }
        return CycleBackup(starts.flatMap { first ->
            (0L until periodDays).map { DayLog(first.plusDays(it), bleeding = true, flow = Flow.UNKNOWN) }
        })
    }
}
