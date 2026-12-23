package com.majkeylab.seliacycles

import java.time.temporal.ChronoUnit

internal enum class CycleHealthNote { SHORT_CYCLES, LONG_CYCLES, VARIABLE_CYCLES, LONG_PERIODS }

/**
 * Compares recorded cycles with the FIGO reference ranges for ages 18 to 45. Two matching cycles are required,
 * because one unusual value is often a missed entry. This is a prompt to ask, never a diagnosis.
 */
internal object CycleHealth {
    fun notes(model: CycleModel): List<CycleHealthNote> {
        val profile = model.backup.settings.profile
        if (profile.lifeSituation != LifeSituation.REGULAR_CYCLES || profile.age != null && profile.age !in 18..45) return emptyList()
        val starts = model.prediction.periodStarts.filter { it <= model.referenceDate }
        val cycles = starts.zipWithNext { start, next -> ChronoUnit.DAYS.between(start, next).toInt() }
            .filter { it in CycleAnalysis.PLAUSIBLE_CYCLE_DAYS }.takeLast(RECENT_CYCLES)
        if (cycles.size < MIN_CYCLES) return emptyList()
        val confirmed = model.periods.map { period -> period.filter { model.logsByDay[it]?.confirmedBleeding == true } }
            .filter { it.isNotEmpty() }.takeLast(RECENT_CYCLES)
            .map { ChronoUnit.DAYS.between(it.first(), it.last()).toInt() + 1 }
        return buildList {
            if (cycles.count { it < 24 } >= MIN_MATCHES) add(CycleHealthNote.SHORT_CYCLES)
            if (cycles.count { it > 38 } >= MIN_MATCHES) add(CycleHealthNote.LONG_CYCLES)
            val sorted = cycles.sorted()
            // The spread must remain without the single most extreme cycle.
            val spread = minOf(sorted[sorted.lastIndex - 1] - sorted.first(), sorted.last() - sorted[1])
            if (spread > MAX_VARIATION_DAYS) add(CycleHealthNote.VARIABLE_CYCLES)
            if (confirmed.count { it > 8 } >= MIN_MATCHES) add(CycleHealthNote.LONG_PERIODS)
        }
    }

    private const val RECENT_CYCLES = 6
    private const val MIN_CYCLES = 4
    private const val MIN_MATCHES = 2
    private const val MAX_VARIATION_DAYS = 9
}
