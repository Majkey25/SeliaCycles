package com.majkeylab.seliacycles

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Completed weeks and days from the first day of the last recorded period, the usual starting point before an ultrasound. */
internal data class PregnancyProgress(val weeks: Int, val days: Int, val dueDate: LocalDate)

internal object Pregnancy {
    private const val DURATION_DAYS = 280L
    private const val MAX_DAYS = 301
    private const val TEST_VALID_DAYS = 60L

    fun progress(model: CycleModel, day: LocalDate = model.referenceDate): PregnancyProgress? {
        if (model.backup.settings.profile.lifeSituation != LifeSituation.PREGNANT) return null
        val start = model.prediction.periodStarts.lastOrNull { it <= model.referenceDate } ?: return null
        val elapsed = ChronoUnit.DAYS.between(start, day).toInt()
        return if (elapsed !in 0..MAX_DAYS) null else PregnancyProgress(elapsed / 7, elapsed % 7, start.plusDays(DURATION_DAYS))
    }

    /** A positive test makes the running period estimates misleading, so Today offers to pause them. */
    fun shouldOfferPause(model: CycleModel): Boolean {
        if (!model.backup.settings.canPredictPeriods) return false
        val latest = model.backup.logs.filter {
            it.day <= model.referenceDate && it.pregnancyTest != null && it.pregnancyTest != TestResult.INVALID
        }.maxByOrNull(DayLog::day) ?: return false
        val bledSince = model.prediction.periodStarts.any { it > latest.day && it <= model.referenceDate }
        return latest.pregnancyTest == TestResult.POSITIVE && !bledSince &&
            ChronoUnit.DAYS.between(latest.day, model.referenceDate) <= TEST_VALID_DAYS
    }
}
