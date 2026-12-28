package com.majkeylab.seliacycles

import java.time.LocalDate
import java.time.YearMonth

data class ForecastSnapshot(
    val month: YearMonth,
    val periodStart: LocalDate,
    val earliestStart: LocalDate,
    val latestStart: LocalDate,
    val periodLength: Int,
    val reconstructed: Boolean,
) {
    init {
        require(periodStart in DayLog.MIN_DATE..DayLog.MAX_DATE)
        require(earliestStart in DayLog.MIN_DATE..DayLog.MAX_DATE)
        require(latestStart in DayLog.MIN_DATE..DayLog.MAX_DATE)
        require(YearMonth.from(periodStart) == month)
        require(!earliestStart.isAfter(periodStart))
        require(!latestStart.isBefore(periodStart))
        require(periodLength in 1..14)
    }
}

object ForecastSnapshotPlanner {
    fun missingSnapshots(
        backup: CycleBackup,
        existing: Map<YearMonth, ForecastSnapshot>,
        referenceDate: LocalDate = LocalDate.now(),
    ): List<ForecastSnapshot> {
        if (!backup.settings.canPredictPeriods) return emptyList()
        val currentMonth = YearMonth.from(referenceDate)
        // Only bleeding days matter here; most records of a long history are ordinary daily entries.
        val bleeding = backup.logs.filter(DayLog::bleeding).sortedBy(DayLog::day)
        val firstMonth = bleeding.firstOrNull()?.let { YearMonth.from(it.day) } ?: return emptyList()
        return generateSequence(firstMonth) { it.plusMonths(1) }
            .takeWhile { !it.isAfter(currentMonth) }.mapNotNull { month ->
            if (month in existing) return@mapNotNull null
            val signalLength = if (month == currentMonth) observedCycleLength(backup, month.atDay(1)) else null
            snapshotForMonth(backup.settings, bleeding, month, currentMonth, signalLength)
        }.toList()
    }

    /** Save what the app really showed at the start of the month, including a signal in the unfinished cycle. */
    private fun observedCycleLength(backup: CycleBackup, firstDay: LocalDate): Int? {
        val known = CycleModel(backup.copy(logs = backup.logs.filter { it.day < firstDay }), referenceDate = firstDay)
        return known.signals.expectedLength(known.prediction.periodStarts.lastOrNull(), backup.settings)
    }

    private fun snapshotForMonth(
        settings: AppSettings,
        bleeding: List<DayLog>,
        month: YearMonth,
        currentMonth: YearMonth,
        observedCycleLength: Int?,
    ): ForecastSnapshot? {
        val firstDay = month.atDay(1)
        val firstInMonth = bleeding.binarySearchBy(firstDay, selector = DayLog::day).let { if (it < 0) -it - 1 else it }
        val earlier = bleeding.subList(0, firstInMonth)
        if (earlier.isEmpty()) return null
        val forecast = CyclePredictor.predict(
            bleedingDays = earlier.mapTo(linkedSetOf(), DayLog::day),
            defaultCycleLength = settings.cycleLength,
            defaultPeriodLength = settings.periodLength,
            referenceDate = firstDay,
            cycleLengthOverride = settings.cycleLengthOverride,
            periodLengthOverride = settings.periodLengthOverride,
            activePeriodStart = settings.activePeriodStart,
            automaticBleedingDays = earlier.filter(DayLog::automaticBleeding).mapTo(mutableSetOf(), DayLog::day),
            observedCycleLength = observedCycleLength,
        ).monthlyForecasts.first { it.month == month }
        if (forecast.status != ForecastStatus.ESTIMATED) return null
        return ForecastSnapshot(
            month = month,
            periodStart = requireNotNull(forecast.start),
            earliestStart = requireNotNull(forecast.earliestStart),
            latestStart = requireNotNull(forecast.latestStart),
            periodLength = requireNotNull(forecast.end).toEpochDay().minus(forecast.start.toEpochDay()).toInt() + 1,
            reconstructed = month < currentMonth ||
                bleeding.getOrNull(firstInMonth)?.let { YearMonth.from(it.day) == month } == true,
        )
    }

}
