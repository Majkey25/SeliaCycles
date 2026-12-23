package com.majkeylab.seliacycles

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SymptomTimelineTest {
    private val start = LocalDate.of(2026, 1, 1)

    @Test
    fun `repeated symptoms keep their cycle days and own symptoms count too`() {
        val logs = cycles(3) { cycle, offset ->
            DayLog(cycle.plusDays(offset), bleeding = offset < 4, flow = if (offset < 4) Flow.LIGHT else Flow.NONE,
                symptoms = if (offset in 0L..1L) setOf(Symptom.CRAMPS) else emptySet(),
                tags = if (offset == 25L) setOf("Pálení očí") else emptySet())
        } + DayLog(start.plusDays(200), symptoms = setOf(Symptom.ACNE))
        val timeline = assertNotNull(SymptomTimeline.of(CycleModel(CycleBackup(logs), referenceDate = start.plusDays(83))))

        assertEquals(3, timeline.cycles)
        assertEquals(28, timeline.length)
        val (cramps, own) = timeline.rows
        assertEquals(SymptomKey.BuiltIn(Symptom.CRAMPS), cramps.key)
        assertEquals(listOf(3, 3, 0), cramps.cyclesPerDay.take(3))
        assertEquals(listOf(6, 3), listOf(cramps.records, cramps.cycles))
        assertEquals(1..2, cramps.peak)
        assertEquals(SymptomKey.Own("Pálení očí"), own.key)
        assertEquals(26..26, own.peak)
    }

    @Test
    fun `records spread over the cycle name no busiest days`() {
        val logs = cycles(6) { cycle, offset ->
            val index = (cycle.toEpochDay() - start.toEpochDay()) / 28
            DayLog(cycle.plusDays(offset), bleeding = offset < 4, flow = if (offset < 4) Flow.LIGHT else Flow.NONE,
                symptoms = if (offset == index * 5) setOf(Symptom.HEADACHE) else emptySet())
        }
        val row = assertNotNull(SymptomTimeline.of(CycleModel(CycleBackup(logs), referenceDate = start.plusDays(167)))).rows.single()
        assertEquals(6, row.records)
        assertNull(row.peak)
    }

    @Test
    fun `days filled by one cycle only are not named as a pattern`() {
        val logs = cycles(3) { cycle, offset ->
            DayLog(cycle.plusDays(offset), bleeding = offset < 4, flow = if (offset < 4) Flow.LIGHT else Flow.NONE,
                symptoms = if (cycle == start && offset < 3 || cycle == start.plusDays(28) && offset == 20L) setOf(Symptom.CRAMPS) else emptySet())
        }
        val row = assertNotNull(SymptomTimeline.of(CycleModel(CycleBackup(logs), referenceDate = start.plusDays(83)))).rows.single()
        assertEquals(listOf(4, 2), listOf(row.records, row.cycles))
        assertNull(row.peak)
    }

    @Test
    fun `a single cycle or a rare symptom shows nothing`() {
        fun timeline(count: Int, symptomCycles: Int) = SymptomTimeline.of(CycleModel(CycleBackup(cycles(count) { cycle, offset ->
            DayLog(cycle.plusDays(offset), bleeding = offset < 4, flow = if (offset < 4) Flow.LIGHT else Flow.NONE,
                symptoms = if (cycle < start.plusDays(28L * symptomCycles) && offset < 3) setOf(Symptom.HEADACHE) else emptySet())
        }), referenceDate = start.plusDays(28L * count - 1)))
        assertNull(timeline(1, 1))
        assertNull(timeline(4, 1), "three records in one cycle are not a pattern")
        assertNotNull(timeline(4, 2))
    }

    private fun cycles(count: Int, log: (LocalDate, Long) -> DayLog) =
        (0L until count).flatMap { cycle -> (0L..27L).map { log(start.plusDays(cycle * 28), it) } }.filterNot(DayLog::isEmpty)
}
