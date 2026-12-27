package com.majkeylab.seliacycles

enum class TrackerFilter(private val symptom: Symptom? = null) {
    CRAMPS(Symptom.CRAMPS),
    HEADACHE(Symptom.HEADACHE),
    BLOATING(Symptom.BLOATING),
    TENDER_BREASTS(Symptom.TENDER_BREASTS),
    FATIGUE(Symptom.FATIGUE),
    ACNE(Symptom.ACNE),
    CRAVINGS(Symptom.CRAVINGS),
    BACKACHE(Symptom.BACKACHE),
    NAUSEA(Symptom.NAUSEA),
    DIGESTION(Symptom.DIGESTION),
    DIZZINESS(Symptom.DIZZINESS),
    INSOMNIA(Symptom.INSOMNIA),
    IRRITABILITY(Symptom.IRRITABILITY),
    ANXIETY(Symptom.ANXIETY),
    BRAIN_FOG(Symptom.BRAIN_FOG),
    JOINT_PAIN(Symptom.JOINT_PAIN),
    HOT_FLASHES(Symptom.HOT_FLASHES),
    NIGHT_SWEATS(Symptom.NIGHT_SWEATS),
    TAGS,
    SPOTTING,
    MOOD,
    PAIN,
    ENERGY,
    STRESS,
    INTIMACY,
    TESTS,
    CONTRACEPTION,
    NOTES,
    SLEEP,
    TEMPERATURE,
    WEIGHT,
    CERVICAL_MUCUS,
    ACTIVITY,
    MEDICATION;

    fun matches(log: DayLog): Boolean = symptom?.let { it in log.symptoms } ?: when (this) {
        SPOTTING -> log.spotting
        MOOD -> log.mood != null
        PAIN -> log.painLevel != null
        ENERGY -> log.energy != null
        STRESS -> log.stress != null
        INTIMACY -> log.intimacy != null
        TESTS -> log.ovulationTest != null || log.pregnancyTest != null
        CONTRACEPTION -> log.contraception != null
        TAGS -> log.tags.isNotEmpty()
        NOTES -> log.note.isNotBlank() || log.importedDetails.isNotBlank()
        SLEEP -> log.sleepHours != null
        TEMPERATURE -> log.temperatureC != null
        WEIGHT -> log.weightKg != null
        CERVICAL_MUCUS -> log.cervicalMucus != null
        ACTIVITY -> log.activity != null
        MEDICATION -> log.medication != null
        else -> false
    }

    companion object {
        const val MAX_SELECTED = 3

        /** Keep the shape and column of every remaining mark when a filter is removed. */
        internal fun assignSlots(previous: Map<TrackerFilter, Int>, selected: Set<TrackerFilter>): Map<TrackerFilter, Int> {
            require(selected.size <= MAX_SELECTED)
            val slots = previous.filterKeys { it in selected }.toMutableMap()
            for (filter in selected) {
                slots.getOrPut(filter) { (0 until MAX_SELECTED).first { it !in slots.values } }
            }
            return slots
        }

        fun availableFilters(logs: List<DayLog>): List<TrackerFilter> = entries.filter { filter ->
            logs.any(filter::matches)
        }

        fun toggleSelection(selected: Set<TrackerFilter>, filter: TrackerFilter): Set<TrackerFilter> = when {
            filter in selected -> selected - filter
            selected.size == MAX_SELECTED -> selected
            else -> selected + filter
        }

        fun matchesAny(filters: Set<TrackerFilter>, log: DayLog): Boolean = filters.any { it.matches(log) }
    }
}
