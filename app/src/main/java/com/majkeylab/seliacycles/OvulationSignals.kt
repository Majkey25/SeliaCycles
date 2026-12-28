package com.majkeylab.seliacycles

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class OvulationEvidence { TEMPERATURE, TEST }

/** An ovulation day inferred from the user's own entries. It is still an estimate, not a confirmation. */
data class ObservedOvulation(val day: LocalDate, val evidence: OvulationEvidence)

/** What the recorded temperatures and ovulation tests say about each cycle, keyed by its first day. */
internal data class CycleSignals(
    val lutealPhaseLength: Int,
    val observed: Map<LocalDate, ObservedOvulation> = emptyMap(),
    val learnedCycles: Int = 0,
) {
    fun ovulationBefore(cycleStart: LocalDate, nextStart: LocalDate): ObservedOvulation? =
        observed[cycleStart]?.takeIf { ChronoUnit.DAYS.between(it.day, nextStart).toInt() in LUTEAL_RANGE }

    /** Length of the unfinished cycle when its own signal places ovulation. A fixed length is an explicit choice and wins. */
    fun expectedLength(cycleStart: LocalDate?, settings: AppSettings): Int? = observed[cycleStart]
        ?.takeIf { settings.cycleLengthOverride == null }
        ?.let { ChronoUnit.DAYS.between(cycleStart, it.day).toInt() + lutealPhaseLength }

    companion object {
        val LUTEAL_RANGE = 7..19
        // An earlier signal is far more likely a faulty test or a disturbed reading than an ovulation.
        private const val MIN_FOLLICULAR_DAYS = 6
        private const val MIN_LEARNED_CYCLES = 2
        private const val MAX_LEARNED_CYCLES = 6

        fun of(backup: CycleBackup, periodStarts: List<LocalDate>): CycleSignals {
            val manual = CycleSignals(backup.settings.lutealPhaseLength)
            if (!backup.settings.canEstimateFertility || periodStarts.isEmpty()) return manual
            val entries = backup.logs.filter { it.temperatureC != null || it.ovulationTest == TestResult.POSITIVE }
                .sortedBy(DayLog::day)
            if (entries.isEmpty()) return manual
            // Both lists are chronological. Visit each reading once and exclude the start days.
            var cursor = 0
            val observed = periodStarts.mapIndexedNotNull { index, start ->
                val next = periodStarts.getOrNull(index + 1)
                while (cursor < entries.size && entries[cursor].day <= start) cursor++
                val first = cursor
                while (cursor < entries.size && (next == null || entries[cursor].day < next)) cursor++
                OvulationDetector.find(entries.subList(first, cursor))
                    ?.takeIf { ChronoUnit.DAYS.between(start, it.day) >= MIN_FOLLICULAR_DAYS }?.let { start to it }
            }.toMap()
            if (!backup.settings.lutealPhaseAutomatic) return manual.copy(observed = observed)
            val lengths = periodStarts.zipWithNext().mapNotNull { (start, next) ->
                manual.copy(observed = observed).ovulationBefore(start, next)
                    ?.let { ChronoUnit.DAYS.between(it.day, next).toInt() }
            }.takeLast(MAX_LEARNED_CYCLES)
            if (lengths.size < MIN_LEARNED_CYCLES) return manual.copy(observed = observed)
            // The lower middle value keeps an even sample on a length that was really observed.
            return CycleSignals(lengths.sorted()[(lengths.size - 1) / 2], observed, lengths.size)
        }
    }
}

internal object OvulationDetector {
    /** A sustained temperature rise follows ovulation, so it outranks a test that only precedes it. */
    fun find(entries: List<DayLog>): ObservedOvulation? =
        temperatureShift(entries)?.let { ObservedOvulation(it.firstHighDay.minusDays(1), OvulationEvidence.TEMPERATURE) }
            ?: lastSurge(entries)?.let { ObservedOvulation(it.plusDays(1), OvulationEvidence.TEST) }

    data class TemperatureShift(val firstHighDay: LocalDate, val coverLine: Double)

    /**
     * Three-over-six: three readings above the previous six, with the third at least 0.2 °C higher.
     * Most of the next readings must stay high too; a single drop is normal shortly before a period.
     */
    fun temperatureShift(entries: List<DayLog>): TemperatureShift? {
        val readings = entries.mapNotNull { log -> log.temperatureC?.takeIf { it < FEVER_C }?.let { log.day to it } }
        for (first in BASELINE_READINGS..readings.size - HIGH_READINGS) {
            val baseline = readings.subList(first - BASELINE_READINGS, first)
            val high = readings.subList(first, first + HIGH_READINGS)
            if (ChronoUnit.DAYS.between(baseline.first().first, high.first().first) > MAX_BASELINE_DAYS ||
                ChronoUnit.DAYS.between(baseline.last().first, high.first().first) > MAX_READING_GAP_DAYS ||
                ChronoUnit.DAYS.between(high.first().first, high.last().first) > MAX_HIGH_SPAN_DAYS) continue
            val coverLine = baseline.maxOf { it.second }
            val afterHigh = first + HIGH_READINGS
            val later = readings.subList(afterHigh, minOf(afterHigh + BASELINE_READINGS, readings.size))
            val low = later.count { it.second <= coverLine }
            if (low > 1 && low * 2 > later.size) continue
            // Compare hundredths: 36.6 - 36.4 is slightly below 0.2 in binary floating point.
            if (high.all { it.second > coverLine } &&
                Math.round((high.last().second - coverLine) * 100) >= MIN_RISE_HUNDREDTHS) {
                return TemperatureShift(high.first().first, coverLine)
            }
        }
        return null
    }

    private fun lastSurge(entries: List<DayLog>): LocalDate? {
        val positives = entries.filter { it.ovulationTest == TestResult.POSITIVE }.map(DayLog::day)
        return positives.lastOrNull { day -> positives.none { it < day && ChronoUnit.DAYS.between(it, day) <= MAX_READING_GAP_DAYS } }
    }

    private const val FEVER_C = 37.8
    private const val BASELINE_READINGS = 6
    private const val HIGH_READINGS = 3
    private const val MAX_BASELINE_DAYS = 10
    private const val MAX_READING_GAP_DAYS = 2
    private const val MAX_HIGH_SPAN_DAYS = 4
    private const val MIN_RISE_HUNDREDTHS = 20
}
