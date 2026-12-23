package com.majkeylab.seliacycles

import java.time.LocalDate
import java.time.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals

class CycleAnalysisTest {
    @Test
    fun `recorded average excludes an unfinished period and has no default for empty history`() {
        val first = LocalDate.of(2026, 8, 1)
        val second = first.plusDays(28)
        val bleeding = (0L..4L).map(first::plusDays).toSet() + second
        assertEquals(5, CycleAnalysis.averageRecordedPeriodDays(listOf(first, second), bleeding, second))
        assertEquals(null, CycleAnalysis.averageRecordedPeriodDays(emptyList(), emptySet(), null))
    }

    @Test
    fun `impossible luteal estimates are omitted without removing observed cycle lengths`() {
        val first = LocalDate.of(2026, 9, 1)
        val starts = listOf(first, first.plusDays(15), first.plusDays(43))
        val history = history(starts, periodDays = 1, lutealPhaseDays = 19)

        assertEquals(listOf(15, 28), CycleAnalysis.recentLengths(starts).map(CycleLengthSample::days))
        assertEquals(listOf(15, 28, null), history.map(CycleHistorySample::cycleDays))
        assertEquals(listOf(false, true, false), history.map { it.fertility != null })
    }

    @Test
    fun `reconstructed history is not measured as a prediction made in advance`() {
        val start = LocalDate.of(2026, 9, 1)
        val snapshot = ForecastSnapshot(YearMonth.from(start), start, start.minusDays(2), start.plusDays(2), 5, true)
        assertEquals(null, CycleAnalysis.predictionAccuracy(listOf(start), mapOf(snapshot.month to snapshot)))
    }

    @Test
    fun `chart preserves long observed cycles without assuming missed tracking`() {
        val first = LocalDate.of(2026, 1, 1)
        val starts = listOf(first, first.plusDays(28), first.plusDays(90), first.plusDays(121))

        assertEquals(
            listOf(28, 62, 31),
            CycleAnalysis.recentLengths(starts).map(CycleLengthSample::days),
        )
    }

    @Test
    fun `history combines cycle period and fertility dates`() {
        val first = LocalDate.of(2026, 1, 1)
        val second = LocalDate.of(2026, 1, 29)
        val third = LocalDate.of(2026, 2, 26)
        val bleeding = (0L..4L).map(first::plusDays) + (0L..2L).map(second::plusDays) + third
        fun fertility(period: LocalDate, ovulation: LocalDate) =
            FertilityEstimate(period, ovulation, ovulation.minusDays(5), ovulation.plusDays(1))

        assertEquals(
            listOf(
                CycleHistorySample(first, cycleDays = 28, periodDays = 5, fertility(second, LocalDate.of(2026, 1, 15))),
                CycleHistorySample(second, cycleDays = 28, periodDays = 3, fertility(third, LocalDate.of(2026, 2, 12))),
                CycleHistorySample(third, cycleDays = null, periodDays = 1, fertility = null),
            ),
            CycleAnalysis.history(CycleModel(backup(bleeding), referenceDate = third.plusDays(3))),
        )
    }

    @Test
    fun `history keeps every cycle and gives no estimates for a tracking gap`() {
        val first = LocalDate.of(2025, 1, 1)
        val validStarts = (0L..8L).map { first.plusDays(it * 28) }
        val starts = validStarts + listOf(validStarts.last().plusDays(15), validStarts.last().plusDays(106))

        val history = history(starts, periodDays = 3, lutealPhaseDays = 19)

        assertEquals(starts, history.map(CycleHistorySample::start))
        assertEquals(List(8) { 28 } + listOf(15, 91, null), history.map(CycleHistorySample::cycleDays))
        assertEquals(List(11) { 3 }, history.map(CycleHistorySample::periodDays))
        assertEquals(validStarts.take(8), history.filter { it.fertility != null }.map(CycleHistorySample::start))
    }

    private fun history(starts: List<LocalDate>, periodDays: Int, lutealPhaseDays: Int) = CycleAnalysis.history(CycleModel(
        backup(starts.flatMap { start -> (0L until periodDays).map(start::plusDays) })
            .copy(settings = AppSettings(lutealPhaseLength = lutealPhaseDays, lutealPhaseAutomatic = false)),
        referenceDate = starts.last().plusDays(5),
    ))

    private fun backup(bleeding: List<LocalDate>) = CycleBackup(bleeding.map { DayLog(it, bleeding = true, flow = Flow.UNKNOWN) })

    @Test
    fun `accuracy summarizes saved windows against recorded starts`() {
        val january = ForecastSnapshot(
            month = YearMonth.of(2026, 1),
            periodStart = LocalDate.of(2026, 1, 10),
            earliestStart = LocalDate.of(2026, 1, 8),
            latestStart = LocalDate.of(2026, 1, 12),
            periodLength = 5,
            reconstructed = false,
        )
        val february = ForecastSnapshot(
            month = YearMonth.of(2026, 2),
            periodStart = LocalDate.of(2026, 2, 5),
            earliestStart = LocalDate.of(2026, 2, 4),
            latestStart = LocalDate.of(2026, 2, 6),
            periodLength = 5,
            reconstructed = false,
        )

        assertEquals(
            PredictionAccuracySummary(sampleCount = 2, averageErrorDays = 3, withinWindowCount = 1),
            CycleAnalysis.predictionAccuracy(
                periodStarts = listOf(LocalDate.of(2026, 1, 12), LocalDate.of(2026, 2, 9)),
                snapshots = mapOf(january.month to january, february.month to february),
            ),
        )
    }

    @Test
    fun `accuracy matches reality across a month boundary`() {
        val snapshot = ForecastSnapshot(
            month = YearMonth.of(2026, 1),
            periodStart = LocalDate.of(2026, 1, 31),
            earliestStart = LocalDate.of(2026, 1, 29),
            latestStart = LocalDate.of(2026, 2, 2),
            periodLength = 5,
            reconstructed = false,
        )

        assertEquals(
            PredictionAccuracySummary(sampleCount = 1, averageErrorDays = 1, withinWindowCount = 1),
            CycleAnalysis.predictionAccuracy(
                periodStarts = listOf(LocalDate.of(2026, 2, 1)),
                snapshots = mapOf(snapshot.month to snapshot),
            ),
        )
    }

    @Test
    fun `accuracy counts a recorded start once using the earliest matching estimate`() {
        val january = ForecastSnapshot(
            month = YearMonth.of(2026, 1),
            periodStart = LocalDate.of(2026, 1, 31),
            earliestStart = LocalDate.of(2026, 1, 29),
            latestStart = LocalDate.of(2026, 2, 2),
            periodLength = 5,
            reconstructed = false,
        )
        val february = ForecastSnapshot(
            month = YearMonth.of(2026, 2),
            periodStart = LocalDate.of(2026, 2, 15),
            earliestStart = LocalDate.of(2026, 2, 1),
            latestStart = LocalDate.of(2026, 3, 1),
            periodLength = 5,
            reconstructed = false,
        )

        assertEquals(
            PredictionAccuracySummary(sampleCount = 1, averageErrorDays = 8, withinWindowCount = 0),
            CycleAnalysis.predictionAccuracy(
                periodStarts = listOf(LocalDate.of(2026, 2, 8)),
                snapshots = mapOf(february.month to february, january.month to january),
            ),
        )
    }

    @Test
    fun `accuracy selects six distinct starts before limiting recent samples`() {
        val exact = (1..6).map { month ->
            val start = LocalDate.of(2026, month, 1)
            ForecastSnapshot(YearMonth.from(start), start, start, start, 5, false)
        }
        val july = LocalDate.of(2026, 7, 31)
        val august = LocalDate.of(2026, 8, 2)
        val snapshots = exact + listOf(
            ForecastSnapshot(YearMonth.from(july), july, july, july, 5, false),
            ForecastSnapshot(YearMonth.from(august), august, august, august, 5, false),
        )

        assertEquals(
            PredictionAccuracySummary(sampleCount = 6, averageErrorDays = 0, withinWindowCount = 5),
            CycleAnalysis.predictionAccuracy(
                periodStarts = exact.map(ForecastSnapshot::periodStart) + LocalDate.of(2026, 8, 1),
                snapshots = snapshots.associateBy(ForecastSnapshot::month),
            ),
        )
    }
}
