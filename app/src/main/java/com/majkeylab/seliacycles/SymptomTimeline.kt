package com.majkeylab.seliacycles

import java.time.temporal.ChronoUnit

/** A built-in symptom or the user's own one. */
internal sealed interface SymptomKey {
    data class BuiltIn(val symptom: Symptom) : SymptomKey
    data class Own(val tag: String) : SymptomKey
}

internal data class SymptomRow(
    val key: SymptomKey,
    /** In how many of the shown cycles the symptom was recorded on each cycle day; index 0 is day 1. */
    val cyclesPerDay: List<Int>,
    val records: Int,
    val cycles: Int,
    /** Up to three neighbouring cycle days, one-based, or null when most records lie elsewhere. */
    val peak: IntRange?,
)

/** When symptoms repeat within the cycle. It counts records and does not explain or predict them. */
internal data class SymptomTimeline(val cycles: Int, val rows: List<SymptomRow>) {
    val length = rows.maxOf { it.cyclesPerDay.size }

    companion object {
        private const val MAX_CYCLES = 12
        private const val MAX_DAYS = 45
        private const val MAX_ROWS = 6
        private const val MIN_RECORDS = 3
        private const val MIN_CYCLES = 2
        private const val PEAK_DAYS = 3
        private const val PEAK_SHARE = 0.5

        /** Null until something repeats in at least two cycles. */
        fun of(model: CycleModel): SymptomTimeline? {
            val starts = model.prediction.periodStarts.filter { it <= model.referenceDate }
            // Long gaps are missing entries, not cycles; their late days would only stretch the axis.
            val cycles = starts.mapIndexed { index, start -> start to (starts.getOrNull(index + 1) ?: model.referenceDate.plusDays(1)) }
                .filter { (start, end) -> ChronoUnit.DAYS.between(start, end) <= CycleAnalysis.PLAUSIBLE_CYCLE_DAYS.last }
                .takeLast(MAX_CYCLES)
            if (cycles.size < MIN_CYCLES) return null
            val length = cycles.maxOf { (start, end) -> ChronoUnit.DAYS.between(start, end).toInt() }.coerceAtMost(MAX_DAYS)
            val occurrences = mutableMapOf<SymptomKey, MutableList<Pair<Int, Int>>>()
            cycles.forEachIndexed { cycle, (start, end) ->
                repeat(length) { offset ->
                    val day = start.plusDays(offset.toLong())
                    val log = model.logsByDay[day]?.takeIf { day < end } ?: return@repeat
                    (log.symptoms.map(SymptomKey::BuiltIn) + log.tags.map(SymptomKey::Own))
                        .forEach { occurrences.getOrPut(it, ::mutableListOf) += cycle to offset }
                }
            }
            val rows = occurrences.mapNotNull { (key, found) ->
                val inCycles = found.map { it.first }.distinct().size
                if (found.size < MIN_RECORDS || inCycles < MIN_CYCLES) return@mapNotNull null
                val perDay = IntArray(length).also { days -> found.forEach { (_, offset) -> days[offset]++ } }
                val window = (0..(length - PEAK_DAYS).coerceAtLeast(0)).maxBy { first ->
                    (first until minOf(first + PEAK_DAYS, length)).sumOf(perDay::get)
                }
                val busy = (window until minOf(window + PEAK_DAYS, length)).filter { perDay[it] > 0 }
                // Even random records have a busiest spot. It is named only when it holds most of them and more than one cycle.
                val inWindow = found.filter { (_, offset) -> offset in busy }
                val concentrated = inWindow.size > found.size * PEAK_SHARE && inWindow.distinctBy { it.first }.size >= MIN_CYCLES
                SymptomRow(key, perDay.toList(), found.size, inCycles, if (concentrated) busy.first() + 1..busy.last() + 1 else null)
            }.sortedByDescending(SymptomRow::records).take(MAX_ROWS)
            return if (rows.isEmpty()) null else SymptomTimeline(cycles.size, rows)
        }
    }
}
