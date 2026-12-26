package com.majkeylab.seliacycles

import java.time.LocalDate
import java.time.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class JournalTest {
    private val today = LocalDate.of(2026, 3, 10)
    private val month = YearMonth.from(today)
    private val labels = mapOf(Symptom.HEADACHE to "Bolest hlavy")

    @Test fun journalAndMonthAgreeOnWhatWasActuallyLogged() {
        val automatic = DayLog(today, bleeding = true, flow = Flow.UNKNOWN, automaticBleeding = true)
        val period = automatic.copy(day = today.minusDays(2), automaticBleeding = false)
        val marked = automatic.copy(day = today.minusDays(1), note = "Walk")
        val ownFlow = automatic.copy(day = today.minusDays(3), flow = Flow.LIGHT)
        val older = DayLog(today.minusMonths(1), painLevel = 0)
        val logs = listOf(older, period, automatic, marked, ownFlow, DayLog(today.plusDays(1)))
        assertEquals(listOf(marked, period, ownFlow), journalEntries(logs, month, emptySet(), "", labels))
        assertEquals(3, journalCount(logs.associateBy { it.day }, month, emptySet()))
        assertEquals(1, journalCount(logs.associateBy { it.day }, month, setOf(TrackerFilter.NOTES)))
        assertEquals(listOf(older), journalEntries(logs, null, setOf(TrackerFilter.PAIN), "", labels))
    }

    @Test fun searchUsesLocalLabelsAndKeepsTrackerMatchingOnTheSameDay() {
        val logs = listOf(
            DayLog(today, note = "Příliš", sleepHours = 0.0),
            DayLog(today.minusDays(1), symptoms = setOf(Symptom.HEADACHE)),
            DayLog(today.minusDays(2), tags = setOf("Łódź")),
            DayLog(today.minusDays(3), importedDetails = "Straße"),
        )
        listOf(" prilIS ", "hlavy", "lodz", "STRASSE").forEachIndexed { index, word ->
            assertEquals(listOf(logs[index]), journalEntries(logs, null, emptySet(), word, labels))
        }
        val filter = setOf(TrackerFilter.TEMPERATURE, TrackerFilter.SLEEP)
        assertTrue(journalEntries(logs, null, filter, "hlavy", labels).isEmpty())
        assertEquals(listOf(logs.first()), journalEntries(logs, null, filter, "", labels))
    }

    @Test fun calendarCanFindEachOfThePreviouslyUnfilterableEntries() {
        val entries = listOf(DayLog(today, sleepHours = 0.0), DayLog(today, weightKg = 60.0),
            DayLog(today, temperatureC = 36.2), DayLog(today, medication = MedicationStatus.MISSED),
            DayLog(today, cervicalMucus = CervicalMucus.DRY), DayLog(today, activity = ActivityLevel.LIGHT))
        assertEquals(setOf(TrackerFilter.SLEEP, TrackerFilter.WEIGHT, TrackerFilter.TEMPERATURE,
            TrackerFilter.MEDICATION, TrackerFilter.CERVICAL_MUCUS, TrackerFilter.ACTIVITY),
            TrackerFilter.availableFilters(entries).toSet())
    }

    @Test fun datePickerUsesTheVisibleMonthAfterASwipe() {
        val page = CalendarPaging.pageFor(month)
        assertEquals(today, CalendarPaging.pickerDate(page, today.minusMonths(1), today))
        assertEquals(today.minusDays(3), CalendarPaging.pickerDate(page, today.minusDays(3), today))
        assertEquals(month.minusMonths(1).atDay(1), CalendarPaging.pickerDate(page - 1, today, today))
    }

    @Test fun conflictingNewTagsMustNotDisappearInASuccessfulSave() {
        val opened = DayLog(today, tags = (1 until DayLog.MAX_TAGS).map { "Tag $it" }.toSet())
        val stored = opened.copy(tags = opened.tags + "Later")
        assertFailsWith<IllegalArgumentException> { stored.withEdits(opened, opened.copy(tags = opened.tags + "Draft")) }
    }
}
