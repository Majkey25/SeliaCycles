package com.majkeylab.seliacycles

import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal enum class Measurement(val value: (DayLog) -> Double?) {
    TEMPERATURE(DayLog::temperatureC),
    WEIGHT(DayLog::weightKg),
    SLEEP(DayLog::sleepHours),
}

internal data class TrendPoint(val day: LocalDate, val value: Double)

/** One measurement over one window. Temperature follows a cycle; weight and sleep follow the last 90 days. */
internal data class MeasurementTrend(
    val measurement: Measurement,
    val start: LocalDate,
    val end: LocalDate,
    val points: List<TrendPoint>,
    val coverLine: Double? = null,
    val ovulation: LocalDate? = null,
) {
    val low = points.minOf(TrendPoint::value)
    val high = points.maxOf(TrendPoint::value)

    fun fraction(day: LocalDate): Float = ChronoUnit.DAYS.between(start, day).toFloat() /
        ChronoUnit.DAYS.between(start, end).coerceAtLeast(1)

    fun nearest(fraction: Float): TrendPoint = points.minBy { kotlin.math.abs(fraction(it.day) - fraction) }

    companion object {
        private const val WINDOW_DAYS = 90L
        private const val MIN_POINTS = 2

        fun available(model: CycleModel): List<MeasurementTrend> = Measurement.entries.mapNotNull { of(model, it) }

        fun of(model: CycleModel, measurement: Measurement): MeasurementTrend? {
            val points = model.backup.logs.filter { it.day <= model.referenceDate }.sortedBy(DayLog::day)
                .mapNotNull { log -> measurement.value(log)?.let { TrendPoint(log.day, it) } }
            if (measurement == Measurement.TEMPERATURE) cycleTemperature(model, points)?.let { return it }
            val start = model.referenceDate.minusDays(WINDOW_DAYS - 1)
            val recent = points.filter { it.day >= start }
            return if (recent.size < MIN_POINTS) null
            else MeasurementTrend(measurement, start, model.referenceDate, recent)
        }

        /** The latest cycle with enough readings to show a line. */
        private fun cycleTemperature(model: CycleModel, points: List<TrendPoint>): MeasurementTrend? {
            val starts = model.prediction.periodStarts.filter { it <= model.referenceDate }
            return starts.indices.reversed().firstNotNullOfOrNull { index ->
                val start = starts[index]
                val next = starts.getOrNull(index + 1)
                val readings = points.filter { it.day >= start && (next == null || it.day < next) }
                if (readings.size < 3) return@firstNotNullOfOrNull null
                val end = next?.minusDays(1) ?: maxOf(model.referenceDate,
                    start.plusDays(model.prediction.currentCycleLength - 1L))
                val shift = OvulationDetector.temperatureShift(readings.mapNotNull { model.logsByDay[it.day] }.filter { it.day > start })
                MeasurementTrend(Measurement.TEMPERATURE, start, end, readings, shift?.coverLine,
                    model.signals.observed[start]?.day?.takeIf { it <= end })
            }
        }
    }
}
