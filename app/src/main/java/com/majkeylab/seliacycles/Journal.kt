package com.majkeylab.seliacycles

import java.text.Normalizer
import java.time.YearMonth

private val accents = Regex("\\p{M}+")

private fun String.searchKey(): String =
    Normalizer.normalize(lowercase(), Normalizer.Form.NFD).replace(accents, "").replace('ł', 'l').replace("ß", "ss")

/** Automatic period fills are suggestions. Only a separate entry on that date belongs in the journal. */
internal val DayLog.hasRecordedFlow: Boolean get() = confirmedBleeding || (automaticBleeding && flow != Flow.UNKNOWN)
internal val DayLog.isJournalEntry: Boolean get() = hasRecordedFlow || hasCalendarMarker

internal fun journalEntries(
    logs: List<DayLog>,
    month: YearMonth?,
    filters: Set<TrackerFilter>,
    query: String,
    symptoms: Map<Symptom, String>,
    checkActive: () -> Unit = {},
): List<DayLog> {
    val term = query.trim().searchKey()
    val matchingSymptoms = symptoms.filterValues { term in it.searchKey() }.keys
    return logs.filter { log ->
        checkActive()
        log.isJournalEntry && (month == null || YearMonth.from(log.day) == month) &&
            (filters.isEmpty() || TrackerFilter.matchesAny(filters, log)) &&
            (term.isEmpty() || log.symptoms.any { it in matchingSymptoms } ||
                log.tags.any { term in it.searchKey() } ||
                term in log.note.searchKey() || term in log.importedDetails.searchKey())
    }.sortedByDescending(DayLog::day)
}

internal fun journalCount(
    logs: Map<java.time.LocalDate, DayLog>,
    month: YearMonth,
    filters: Set<TrackerFilter>,
): Int = (1..month.lengthOfMonth()).count { day ->
    logs[month.atDay(day)]?.let { it.isJournalEntry && (filters.isEmpty() || TrackerFilter.matchesAny(filters, it)) } == true
}
