package com.majkeylab.seliacycles

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class DayLogEditsTest {
    private val day = LocalDate.of(2026, 12, 23)
    private val opened = DayLog(day, bleeding = true, flow = Flow.LIGHT, note = "Old", mood = Mood.LOW,
        symptoms = setOf(Symptom.CRAMPS, Symptom.ACNE), tags = setOf("First"), weightKg = 60.0)

    @Test
    fun `only edited values replace the stored entry`() {
        val stored = opened.copy(contraception = ContraceptionStatus.TAKEN, mood = Mood.GREAT, symptoms = opened.symptoms + Symptom.HEADACHE,
            tags = setOf("First", "Second"))
        val edited = opened.copy(note = "New", weightKg = null, flow = Flow.HEAVY, symptoms = setOf(Symptom.CRAMPS, Symptom.NAUSEA), tags = emptySet())
        assertEquals(
            opened.copy(note = "New", weightKg = null, flow = Flow.HEAVY, contraception = ContraceptionStatus.TAKEN, mood = Mood.GREAT,
                symptoms = setOf(Symptom.CRAMPS, Symptom.HEADACHE, Symptom.NAUSEA), tags = setOf("Second")),
            stored.withEdits(opened, edited),
        )
        assertEquals(stored, stored.withEdits(opened, opened), "saving without a change changes nothing")
    }

    @Test
    fun `the editor never changes bleeding days`() {
        val ended = DayLog(day, note = "Old")
        assertEquals(ended.copy(mood = Mood.GOOD), ended.withEdits(opened, opened.copy(mood = Mood.GOOD, flow = Flow.HEAVY)))
        val empty = DayLog(day)
        val started = DayLog(day, bleeding = true, flow = Flow.UNKNOWN)
        assertEquals(started.copy(note = "New"), started.withEdits(empty, empty.copy(note = "New")))
    }

    @Test
    fun `every optional value can be edited and cleared`() {
        val full = opened.copy(spotting = true, temperatureC = 36.6, sleepHours = 7.0, intimacy = Intimacy.SEX, cervicalMucus = CervicalMucus.DRY,
            ovulationTest = TestResult.POSITIVE, pregnancyTest = TestResult.NEGATIVE, painLevel = 3, energy = WellbeingLevel.LOW,
            stress = WellbeingLevel.HIGH, activity = ActivityLevel.LIGHT, medication = MedicationStatus.TAKEN, importedDetails = "kept",
            contraception = ContraceptionStatus.PAUSE)
        val bleedingOnly = DayLog(day, bleeding = true, flow = Flow.LIGHT)
        assertEquals(bleedingOnly, full.withEdits(full, bleedingOnly))
        assertEquals(full, bleedingOnly.withEdits(bleedingOnly, full))
    }
}
