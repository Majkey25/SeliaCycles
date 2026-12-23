package com.majkeylab.seliacycles

import java.time.LocalDate

data class SymptomPattern(
    val symptom: Symptom,
    val phase: CyclePhase,
    val sampleCount: Int,
    val cycleCount: Int,
)

object PersonalPatterns {
    fun symptomPatterns(backup: CycleBackup): List<SymptomPattern> = symptomPatterns(CycleModel(backup))

    internal fun symptomPatterns(model: CycleModel): List<SymptomPattern> {
        val backup = model.backup
        val logs = backup.logs.filter { it.symptoms.isNotEmpty() }
        val cycles = model.prediction.periodStarts.zipWithNext().takeLast(MAX_CYCLES)
        val observations = cycles.flatMap { (start, next) ->
            val fertility = CycleInsights.fertilityForCycle(start, next, model.signals)
            logs.asSequence().filter { it.day >= start && it.day < next }
                .flatMap { log ->
                    if (!backup.settings.canEstimateFertility && !log.confirmedBleeding) return@flatMap emptySequence()
                    val phase = when {
                        log.confirmedBleeding -> CyclePhase.MENSTRUAL
                        fertility == null -> return@flatMap emptySequence()
                        else -> CycleInsights.phaseAround(log.day, fertility)
                    }
                    log.symptoms.asSequence().map { symptom -> Observation(symptom, phase, start) }
                }.toList()
        }
        return observations.groupBy(Observation::symptom).mapNotNull { (symptom, samples) ->
            val strongest = samples.groupBy(Observation::phase).filterValues { phaseSamples ->
                phaseSamples.size >= MIN_SAMPLES && phaseSamples.map(Observation::cycleStart).distinct().size >= MIN_CYCLES
            }.maxWithOrNull(
                compareBy<Map.Entry<CyclePhase, List<Observation>>> { it.value.size }
                    .thenByDescending { it.key.ordinal },
            ) ?: return@mapNotNull null
            val cycleCount = strongest.value.map(Observation::cycleStart).distinct().size
            SymptomPattern(symptom, strongest.key, strongest.value.size, cycleCount)
        }.sortedWith(compareByDescending<SymptomPattern> { it.sampleCount }.thenBy { it.symptom.ordinal })
            .take(MAX_PATTERNS)
    }

    private data class Observation(
        val symptom: Symptom,
        val phase: CyclePhase,
        val cycleStart: LocalDate,
    )

    private const val MIN_SAMPLES = 3
    private const val MIN_CYCLES = 2
    private const val MAX_CYCLES = 8
    private const val MAX_PATTERNS = 3
}
