package com.majkeylab.seliacycles

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

enum class CyclePhase { MENSTRUAL, FOLLICULAR, FERTILE, LUTEAL }

enum class FertilityStatus { UNAVAILABLE, OUTSIDE, FERTILE, OVULATION }

enum class EstimateOrigin { SAVED, RECONSTRUCTED, CURRENT, ONGOING }

// Reading groups for guidance, not measured hormonal subphases.
enum class MenstrualStage { EARLY, MIDDLE, LATER }

internal fun menstrualStage(day: Int, duration: Int): MenstrualStage {
    require(day in 1..14 && duration in 1..14)
    return when {
        day <= 2 -> MenstrualStage.EARLY
        day >= maxOf(3, duration - 1) -> MenstrualStage.LATER
        else -> MenstrualStage.MIDDLE
    }
}

data class PeriodEstimate(
    val start: LocalDate,
    val endExclusive: LocalDate,
    val earliestStart: LocalDate?,
    val latestStart: LocalDate?,
    val origin: EstimateOrigin,
)

data class FertilityEstimate(
    val periodStart: LocalDate,
    val ovulation: LocalDate,
    val fertileStart: LocalDate,
    val fertileEnd: LocalDate,
    /** Set when the user's temperatures or tests placed this ovulation instead of the calendar. */
    val evidence: OvulationEvidence? = null,
)

data class PersonalMoodTrend(
    val mood: Mood,
    val sampleCount: Int,
    val cycleCount: Int,
)

data class DailyCycleInsight(
    val nextPeriodStart: LocalDate?,
    val phase: CyclePhase?,
    val fertility: FertilityEstimate?,
    val fertilityStatus: FertilityStatus,
    val moodTrend: PersonalMoodTrend?,
    val menstrualDay: Int? = null,
    val menstrualStage: MenstrualStage? = null,
)

/**
 * Everything derived from one immutable set of records. Each value is computed at most once, so screens,
 * the widget and reminders can share it instead of repeating the prediction for every date.
 */
internal class CycleModel(
    val backup: CycleBackup,
    val snapshots: Map<YearMonth, ForecastSnapshot> = emptyMap(),
    val referenceDate: LocalDate = LocalDate.now(),
) {
    private val settings get() = backup.settings

    val logsByDay: Map<LocalDate, DayLog> = backup.logs.associateBy(DayLog::day)
    val bleedingDays: Set<LocalDate> = backup.logs.filter(DayLog::bleeding).mapTo(mutableSetOf(), DayLog::day)
    private val automaticDays = backup.logs.filter(DayLog::automaticBleeding).mapTo(mutableSetOf(), DayLog::day)

    /** Marked days grouped into periods, oldest first. */
    val periods: List<List<LocalDate>> = CyclePredictor.periods(bleedingDays)

    val signals: CycleSignals

    val prediction: CyclePrediction

    private val movedBySignal: Boolean

    init {
        val starts = CyclePredictor.periodStarts(periods, automaticDays)
        signals = CycleSignals.of(backup, starts)
        val observed = signals.expectedLength(starts.lastOrNull(), settings)
        movedBySignal = observed != null
        prediction = CyclePredictor.predict(
            bleedingDays = bleedingDays,
            defaultCycleLength = settings.cycleLength,
            defaultPeriodLength = settings.periodLength,
            referenceDate = referenceDate,
            cycleLengthOverride = settings.cycleLengthOverride,
            periodLengthOverride = settings.periodLengthOverride,
            activePeriodStart = settings.activePeriodStart,
            automaticBleedingDays = automaticDays,
            observedCycleLength = observed,
        )
    }

    val periodEstimates: List<PeriodEstimate> by lazy { periodEstimates(snapshots) }

    val calendarEstimates: List<PeriodEstimate> by lazy { calendarEstimates(periodEstimates) }

    /** The same without saved monthly forecasts, which the calendar shows only on request. */
    val unsavedCalendarEstimates: List<PeriodEstimate> by lazy { calendarEstimates(currentEstimates) }

    private fun calendarEstimates(estimates: List<PeriodEstimate>): List<PeriodEstimate> {
        val currentMonth = YearMonth.from(referenceDate)
        val history = estimates.filter { !settings.canPredictPeriods || YearMonth.from(it.start) < currentMonth }
            // A signal in the unfinished cycle is newer than any forecast saved for its next period.
            .filterNot { movedBySignal && it.start > prediction.periodStarts.last() }
        val ongoing = settings.activePeriodStart?.takeIf { start ->
            settings.canPredictPeriods && start <= referenceDate
        }?.let { start ->
            val marked = markedPeriod(start)
            val end = if (marked.any(automaticDays::contains)) marked.max().plusDays(1)
                else start.plusDays(prediction.averagePeriodLength.toLong())
            if (start == prediction.periodStarts.lastOrNull() && referenceDate < end) {
                PeriodEstimate(start, end, start, start, EstimateOrigin.ONGOING)
            } else null
        }
        return (listOfNotNull(ongoing) + history + currentEstimates).distinctBy(PeriodEstimate::start)
            .sortedBy(PeriodEstimate::start)
    }

    /** Estimates from the current records only, without saved monthly forecasts. */
    val currentEstimates: List<PeriodEstimate> by lazy { periodEstimates(emptyMap()) }

    val fertilityEstimates: List<FertilityEstimate> by lazy {
        if (!settings.canEstimateFertility) emptyList()
        else CycleInsights.fertilityEstimates(backup, prediction, calendarEstimates, signals)
    }

    /** Shared by daily details: the ongoing period is a record, not an estimate of the next one. */
    private val upcomingEstimates by lazy { calendarEstimates.filterNot { it.origin == EstimateOrigin.ONGOING } }

    fun hasElapsedCycle(date: LocalDate): Boolean = CycleInsights.hasElapsedCycle(backup, prediction, date, referenceDate)

    /** The whole marked period that contains [day], or an empty set. */
    fun markedPeriod(day: LocalDate): Set<LocalDate> =
        periods.firstOrNull { day in it.first()..it.last() }?.toSet().orEmpty()

    private fun periodEstimates(snapshots: Map<YearMonth, ForecastSnapshot>): List<PeriodEstimate> {
        val saved = snapshots.values.map { snapshot ->
            PeriodEstimate(
                start = snapshot.periodStart,
                endExclusive = snapshot.periodStart.plusDays(snapshot.periodLength.toLong()),
                earliestStart = snapshot.earliestStart,
                latestStart = snapshot.latestStart,
                origin = if (snapshot.reconstructed) EstimateOrigin.RECONSTRUCTED else EstimateOrigin.SAVED,
            )
        }
        if (!settings.canPredictPeriods) {
            return saved.filter { !it.start.isAfter(referenceDate) }.sortedBy(PeriodEstimate::start)
        }
        val dynamic = prediction.estimatedPeriodStarts.mapNotNull { start ->
            val month = YearMonth.from(start)
            val snapshot = snapshots[month]
            val include = snapshot == null || prediction.periodStarts.any { actual ->
                YearMonth.from(actual) == month && ChronoUnit.DAYS.between(actual, start) >= MIN_CYCLE_DAYS
            } && start != snapshot.periodStart
            if (!include) return@mapNotNull null
            val window = prediction.uncertaintyWindow(start)
            PeriodEstimate(
                start = start,
                endExclusive = start.plusDays(prediction.averagePeriodLength.toLong()),
                earliestStart = window.first,
                latestStart = window.second,
                origin = EstimateOrigin.CURRENT,
            )
        }
        return (saved + dynamic).sortedBy(PeriodEstimate::start)
    }

    fun forDate(date: LocalDate): DailyCycleInsight {
        val ongoing = calendarEstimates.any { it.origin == EstimateOrigin.ONGOING && date >= it.start && date < it.endExclusive }
        val coveringEstimates = upcomingEstimates.filter { date >= it.start && date < it.endExclusive }
        val estimatedPeriod = coveringEstimates.firstOrNull { it.origin == EstimateOrigin.CURRENT }
            ?: coveringEstimates.firstOrNull()
        val matchedSnapshot = estimatedPeriod?.takeIf { it.origin != EstimateOrigin.CURRENT }?.let { estimate ->
            snapshots.values.firstOrNull { it.periodStart == estimate.start }
        }?.takeIf { CycleAnalysis.closestRecordedStart(it, prediction.periodStarts) != null }
        val unresolvedEstimate = estimatedPeriod.takeIf { settings.canPredictPeriods && matchedSnapshot == null }
        val unconfirmedStart = prediction.periodStarts.lastOrNull()
            ?.takeIf { it <= date && date <= referenceDate && settings.canPredictPeriods }
            ?.plusDays(prediction.currentCycleLength.toLong())
            ?.takeIf { it <= date }
        val recordedBleeding = logsByDay[date]?.confirmedBleeding == true
        val elapsedCycle = hasElapsedCycle(date)
        val overduePrediction = upcomingEstimates.firstOrNull { estimate ->
            settings.canPredictPeriods && estimate.origin == EstimateOrigin.CURRENT && estimate.start < date &&
                date <= maxOf(estimate.endExclusive.minusDays(1), estimate.latestStart ?: estimate.start)
        }?.start
        val futurePeriod = if (!settings.canPredictPeriods) null else {
            prediction.periodStarts.firstOrNull { it.isAfter(date) }
                ?: upcomingEstimates.firstOrNull { it.start.isAfter(date) }?.start
        }
        val displayedPeriod = unconfirmedStart ?: overduePrediction ?: unresolvedEstimate?.start ?: futurePeriod
        val activeStart = prediction.periodStarts.lastOrNull { !it.isAfter(date) }
        val markedDays = activeStart?.let(::markedPeriod).orEmpty()
        val guidanceDuration = if (markedDays.isNotEmpty() &&
            (settings.activePeriodStart !in markedDays || markedDays.any(automaticDays::contains))) {
            (ChronoUnit.DAYS.between(markedDays.min(), markedDays.max()).toInt() + 1).coerceIn(1, 14)
        } else prediction.averagePeriodLength
        val fertility = fertilityEstimates.firstOrNull { it.ovulation == date }
            ?: fertilityEstimates.firstOrNull { date in it.fertileStart..it.fertileEnd }
            ?: fertilityEstimates.firstOrNull { it.periodStart == futurePeriod }
        val phase = when {
            !settings.canPredictPeriods -> null
            recordedBleeding || ongoing -> CyclePhase.MENSTRUAL
            elapsedCycle -> null
            overduePrediction != null && unresolvedEstimate?.origin != EstimateOrigin.CURRENT -> null
            unresolvedEstimate != null -> CyclePhase.MENSTRUAL
            activeStart == null || fertility == null -> null
            else -> phaseFor(date, activeStart, fertility, guidanceDuration)
        }
        val menstrualStart = if (recordedBleeding || ongoing) activeStart else unresolvedEstimate?.start
        val menstrualDay = menstrualStart?.takeIf { phase == CyclePhase.MENSTRUAL }
            ?.let { ChronoUnit.DAYS.between(it, date).toInt() + 1 }?.takeIf { it in 1..14 }
        return DailyCycleInsight(
            nextPeriodStart = displayedPeriod,
            phase = phase,
            fertility = fertility,
            fertilityStatus = when {
                elapsedCycle -> FertilityStatus.UNAVAILABLE
                fertility == null -> FertilityStatus.UNAVAILABLE
                date == fertility.ovulation -> FertilityStatus.OVULATION
                date in fertility.fertileStart..fertility.fertileEnd -> FertilityStatus.FERTILE
                else -> FertilityStatus.OUTSIDE
            },
            moodTrend = phase?.let { moodTrend(it, menstrualDay) },
            menstrualDay = menstrualDay,
            menstrualStage = menstrualDay?.let {
                menstrualStage(it, if (recordedBleeding || ongoing) guidanceDuration else prediction.averagePeriodLength)
            },
        )
    }

    private fun moodTrend(targetPhase: CyclePhase, menstrualDay: Int?): PersonalMoodTrend? {
        val moods = moodLogs
        val samples = prediction.periodStarts.zipWithNext().takeLast(MAX_MOOD_CYCLES).flatMap { (start, next) ->
            val fertility = CycleInsights.fertilityForCycle(start, next, signals)
            moods.filter { it.day >= start && it.day < next }.filter {
                menstrualDay == null || it.confirmedBleeding &&
                    kotlin.math.abs(ChronoUnit.DAYS.between(start, it.day) + 1 - menstrualDay) <= 1
            }.filter {
                if (targetPhase == CyclePhase.MENSTRUAL) it.confirmedBleeding
                else !it.bleeding && phaseFor(it.day, start, fertility, prediction.averagePeriodLength) == targetPhase
            }.map { MoodSample(requireNotNull(it.mood), start) }
        }
        val cycleCount = samples.map(MoodSample::cycleStart).distinct().size
        if (samples.size < MIN_MOOD_SAMPLES || cycleCount < MIN_MOOD_CYCLES) return null
        val sorted = samples.map(MoodSample::mood).sortedBy(Mood::ordinal)
        val mood = if (sorted.size % 2 == 1) {
            sorted[sorted.size / 2]
        } else {
            sorted[sorted.size / 2 - 1].takeIf { it == sorted[sorted.size / 2] }
        } ?: return null
        return PersonalMoodTrend(mood, samples.size, cycleCount)
    }

    private val moodLogs by lazy { backup.logs.filter { it.mood != null } }

    /** [fertility] is null when the cycle is too short to place ovulation in it. */
    private fun phaseFor(day: LocalDate, cycleStart: LocalDate, fertility: FertilityEstimate?, periodLength: Int): CyclePhase? = when {
        day < cycleStart || fertility != null && !day.isBefore(fertility.periodStart) -> null
        day < cycleStart.plusDays(periodLength.toLong()) -> CyclePhase.MENSTRUAL
        fertility == null || fertility.ovulation <= cycleStart -> null
        else -> CycleInsights.phaseAround(day, fertility)
    }

    private data class MoodSample(val mood: Mood, val cycleStart: LocalDate)

    private companion object {
        const val MIN_MOOD_SAMPLES = 3
        const val MIN_MOOD_CYCLES = 2
        const val MAX_MOOD_CYCLES = 8
        const val MIN_CYCLE_DAYS = 15L
    }
}

object CycleInsights {
    internal fun canEstimateFertility(backup: CycleBackup, prediction: CyclePrediction, signals: CycleSignals): Boolean =
        backup.settings.canEstimateFertility && prediction.averageCycleLength > signals.lutealPhaseLength

    internal fun hasElapsedCycle(
        backup: CycleBackup,
        prediction: CyclePrediction,
        date: LocalDate,
        referenceDate: LocalDate,
    ): Boolean {
        val lastStart = prediction.periodStarts.lastOrNull() ?: return false
        return backup.settings.canPredictPeriods && date <= referenceDate &&
            date > lastStart.plusDays((prediction.currentCycleLength +
                maxOf(prediction.averagePeriodLength - 1, prediction.uncertaintyDays)).toLong()) &&
            !backup.logs.any { it.day == date && it.confirmedBleeding }
    }

    fun fertilityForPeriod(periodStart: LocalDate, lutealPhaseDays: Int = DEFAULT_LUTEAL_PHASE_DAYS): FertilityEstimate {
        require(lutealPhaseDays in CycleSignals.LUTEAL_RANGE)
        return fertilityAround(periodStart, periodStart.minusDays(lutealPhaseDays.toLong()), evidence = null)
    }

    private fun fertilityAround(periodStart: LocalDate, ovulation: LocalDate, evidence: OvulationEvidence?) = FertilityEstimate(
        periodStart = periodStart,
        ovulation = ovulation,
        fertileStart = ovulation.minusDays(FERTILE_DAYS_BEFORE),
        fertileEnd = ovulation.plusDays(FERTILE_DAYS_AFTER),
        evidence = evidence,
    )

    /** Fertility inside one recorded cycle: the user's own signals first, the calendar estimate otherwise. */
    internal fun fertilityForCycle(cycleStart: LocalDate, nextStart: LocalDate, signals: CycleSignals): FertilityEstimate? {
        signals.ovulationBefore(cycleStart, nextStart)?.let { return fertilityAround(nextStart, it.day, it.evidence) }
        if (ChronoUnit.DAYS.between(cycleStart, nextStart) <= signals.lutealPhaseLength) return null
        return fertilityForPeriod(nextStart, signals.lutealPhaseLength)
    }

    internal fun phaseAround(day: LocalDate, fertility: FertilityEstimate): CyclePhase = when {
        day < fertility.fertileStart -> CyclePhase.FOLLICULAR
        !day.isAfter(fertility.fertileEnd) -> CyclePhase.FERTILE
        else -> CyclePhase.LUTEAL
    }

    fun periodEstimates(
        backup: CycleBackup,
        snapshots: Map<YearMonth, ForecastSnapshot>,
        referenceDate: LocalDate = LocalDate.now(),
    ): List<PeriodEstimate> = CycleModel(backup, snapshots, referenceDate).periodEstimates

    fun calendarPeriodEstimates(
        backup: CycleBackup,
        snapshots: Map<YearMonth, ForecastSnapshot>,
        referenceDate: LocalDate = LocalDate.now(),
    ): List<PeriodEstimate> = CycleModel(backup, snapshots, referenceDate).calendarEstimates

    fun fertilityEstimates(
        backup: CycleBackup,
        snapshots: Map<YearMonth, ForecastSnapshot>,
        referenceDate: LocalDate = LocalDate.now(),
    ): List<FertilityEstimate> = CycleModel(backup, snapshots, referenceDate).fertilityEstimates

    internal fun fertilityEstimates(
        backup: CycleBackup,
        prediction: CyclePrediction,
        estimates: List<PeriodEstimate>,
        signals: CycleSignals,
    ): List<FertilityEstimate> {
        if (!canEstimateFertility(backup, prediction, signals)) return emptyList()
        val recorded = prediction.periodStarts
        val recordedSet = recorded.toSet()
        val previousByStart = recorded.zipWithNext().associate { (previous, next) -> next to previous }
        val estimated = estimates.filterNot { it.origin == EstimateOrigin.ONGOING }.map(PeriodEstimate::start)
            .filterNot { start ->
                recorded.size > 1 && start > recorded.first() && start < recorded.last() ||
                    CycleAnalysis.closestRecordedStart(start, recorded) != null
            }
        // Only the unfinished cycle can carry a signal for a period that has not been recorded yet.
        val currentStart = recorded.lastOrNull()
        val expectedNext = currentStart?.plusDays(prediction.currentCycleLength.toLong())
        return (estimated + recorded).distinct().sorted().mapNotNull { start ->
            val cycleStart = if (start in recordedSet) previousByStart[start] else currentStart?.takeIf { start == expectedNext }
            if (cycleStart == null) fertilityForPeriod(start, signals.lutealPhaseLength)
            else fertilityForCycle(cycleStart, start, signals)
        }
    }

    fun forDate(
        backup: CycleBackup,
        snapshots: Map<YearMonth, ForecastSnapshot>,
        date: LocalDate = LocalDate.now(),
        referenceDate: LocalDate = date,
    ): DailyCycleInsight = CycleModel(backup, snapshots, referenceDate).forDate(date)

    internal fun prediction(backup: CycleBackup, referenceDate: LocalDate): CyclePrediction =
        CycleModel(backup, emptyMap(), referenceDate).prediction

    private const val DEFAULT_LUTEAL_PHASE_DAYS = 14
    private const val FERTILE_DAYS_BEFORE = 5L
    private const val FERTILE_DAYS_AFTER = 1L
}
