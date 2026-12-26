package com.majkeylab.seliacycles

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.AirlineSeatReclineNormal
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Cyclone
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.PsychologyAlt
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Cookie
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.SentimentDissatisfied
import androidx.compose.material.icons.outlined.SentimentNeutral
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.SentimentVeryDissatisfied
import androidx.compose.material.icons.outlined.SentimentVerySatisfied
import androidx.compose.material.icons.outlined.Sick
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny

@StringRes
internal fun dailyFertilityLabel(level: DailyFertilityLevel): Int = when (level) {
    DailyFertilityLevel.UNAVAILABLE -> R.string.fertility_unavailable
    DailyFertilityLevel.OUTSIDE_ESTIMATE -> R.string.fertility_outside_estimate
    DailyFertilityLevel.POSSIBLE -> R.string.fertility_possible
    DailyFertilityLevel.FERTILE_WINDOW -> R.string.fertility_window
    DailyFertilityLevel.ESTIMATED_OVULATION -> R.string.fertility_estimated_ovulation
}

@StringRes
internal fun phaseHeadingLabel(phase: CyclePhase): Int = when (phase) {
    CyclePhase.MENSTRUAL -> R.string.phase_heading_menstrual
    CyclePhase.FOLLICULAR -> R.string.phase_heading_follicular
    CyclePhase.FERTILE -> R.string.phase_heading_fertile
    CyclePhase.LUTEAL -> R.string.phase_heading_luteal
}

@StringRes
internal fun flowLabel(flow: Flow): Int = when (flow) {
    Flow.NONE -> R.string.flow_none
    Flow.UNKNOWN -> R.string.flow_unknown
    Flow.LIGHT -> R.string.flow_light
    Flow.MEDIUM -> R.string.flow_medium
    Flow.HEAVY -> R.string.flow_heavy
}

@StringRes
internal fun moodLabel(mood: Mood): Int = when (mood) {
    Mood.GREAT -> R.string.mood_great
    Mood.GOOD -> R.string.mood_good
    Mood.OKAY -> R.string.mood_okay
    Mood.LOW -> R.string.mood_low
    Mood.BAD -> R.string.mood_bad
}

@StringRes
internal fun trackerFilterLabel(filter: TrackerFilter): Int = when (filter) {
    TrackerFilter.CRAMPS -> R.string.symptom_cramps
    TrackerFilter.HEADACHE -> R.string.symptom_headache
    TrackerFilter.BLOATING -> R.string.symptom_bloating
    TrackerFilter.TENDER_BREASTS -> R.string.symptom_tender_breasts
    TrackerFilter.FATIGUE -> R.string.symptom_fatigue
    TrackerFilter.ACNE -> R.string.symptom_acne
    TrackerFilter.CRAVINGS -> R.string.symptom_cravings
    TrackerFilter.BACKACHE -> R.string.symptom_backache
    TrackerFilter.NAUSEA -> R.string.symptom_nausea
    TrackerFilter.DIGESTION -> R.string.symptom_digestion
    TrackerFilter.DIZZINESS -> R.string.symptom_dizziness
    TrackerFilter.INSOMNIA -> R.string.symptom_insomnia
    TrackerFilter.IRRITABILITY -> R.string.symptom_irritability
    TrackerFilter.ANXIETY -> R.string.symptom_anxiety
    TrackerFilter.BRAIN_FOG -> R.string.symptom_brain_fog
    TrackerFilter.JOINT_PAIN -> R.string.symptom_joint_pain
    TrackerFilter.HOT_FLASHES -> R.string.symptom_hot_flashes
    TrackerFilter.NIGHT_SWEATS -> R.string.symptom_night_sweats
    TrackerFilter.TAGS -> R.string.own_symptoms
    TrackerFilter.SPOTTING -> R.string.spotting
    TrackerFilter.MOOD -> R.string.mood
    TrackerFilter.PAIN -> R.string.pain_level
    TrackerFilter.ENERGY -> R.string.energy
    TrackerFilter.STRESS -> R.string.stress
    TrackerFilter.INTIMACY -> R.string.intimacy
    TrackerFilter.TESTS -> R.string.calendar_filter_tests
    TrackerFilter.CONTRACEPTION -> R.string.contraception_tracker
    TrackerFilter.NOTES -> R.string.note
    TrackerFilter.SLEEP -> R.string.sleep_hours
    TrackerFilter.TEMPERATURE -> R.string.temperature_c
    TrackerFilter.WEIGHT -> R.string.weight_kg
    TrackerFilter.CERVICAL_MUCUS -> R.string.cervical_mucus
    TrackerFilter.ACTIVITY -> R.string.activity
    TrackerFilter.MEDICATION -> R.string.medication
}

@StringRes
internal fun lifeSituationLabel(situation: LifeSituation): Int = when (situation) {
    LifeSituation.REGULAR_CYCLES -> R.string.situation_regular
    LifeSituation.PREGNANT -> R.string.situation_pregnant
    LifeSituation.HORMONAL_CONTRACEPTION -> R.string.situation_hormonal_contraception
    LifeSituation.PERIMENOPAUSE -> R.string.situation_perimenopause
    LifeSituation.MENOPAUSE -> R.string.situation_menopause
}

internal val symptomLabels = listOf(
    ChoiceOption(Symptom.CRAMPS, R.string.symptom_cramps, Icons.Outlined.Healing),
    ChoiceOption(Symptom.HEADACHE, R.string.symptom_headache, Icons.Outlined.PsychologyAlt),
    ChoiceOption(Symptom.BLOATING, R.string.symptom_bloating, Icons.Outlined.Air),
    ChoiceOption(Symptom.TENDER_BREASTS, R.string.symptom_tender_breasts, Icons.Outlined.FavoriteBorder),
    ChoiceOption(Symptom.FATIGUE, R.string.symptom_fatigue, Icons.Outlined.BatteryAlert),
    ChoiceOption(Symptom.ACNE, R.string.symptom_acne, Icons.Outlined.Grain),
    ChoiceOption(Symptom.CRAVINGS, R.string.symptom_cravings, Icons.Outlined.Cookie),
    ChoiceOption(Symptom.BACKACHE, R.string.symptom_backache, Icons.Outlined.AirlineSeatReclineNormal),
    ChoiceOption(Symptom.NAUSEA, R.string.symptom_nausea, Icons.Outlined.Sick),
    ChoiceOption(Symptom.DIGESTION, R.string.symptom_digestion, Icons.Outlined.Restaurant),
    ChoiceOption(Symptom.DIZZINESS, R.string.symptom_dizziness, Icons.Outlined.Cyclone),
    ChoiceOption(Symptom.INSOMNIA, R.string.symptom_insomnia, Icons.Outlined.Bedtime),
    ChoiceOption(Symptom.IRRITABILITY, R.string.symptom_irritability, Icons.Outlined.Bolt),
    ChoiceOption(Symptom.ANXIETY, R.string.symptom_anxiety, Icons.Outlined.Psychology),
    ChoiceOption(Symptom.BRAIN_FOG, R.string.symptom_brain_fog, Icons.Outlined.Cloud),
    ChoiceOption(Symptom.JOINT_PAIN, R.string.symptom_joint_pain, Icons.Outlined.AccessibilityNew),
    ChoiceOption(Symptom.HOT_FLASHES, R.string.symptom_hot_flashes, Icons.Outlined.WbSunny),
    ChoiceOption(Symptom.NIGHT_SWEATS, R.string.symptom_night_sweats, Icons.Outlined.WaterDrop),
)

@StringRes
internal fun symptomLabel(symptom: Symptom): Int = symptomLabels.first { it.value == symptom }.label

internal val cervicalMucusLabels = listOf(
    ChoiceOption(CervicalMucus.DRY, R.string.cervical_dry, Icons.Outlined.Air),
    ChoiceOption(CervicalMucus.STICKY, R.string.cervical_sticky, Icons.Outlined.WaterDrop),
    ChoiceOption(CervicalMucus.CREAMY, R.string.cervical_creamy, Icons.Outlined.WaterDrop),
    ChoiceOption(CervicalMucus.WATERY, R.string.cervical_watery, Icons.Outlined.WaterDrop),
    ChoiceOption(CervicalMucus.EGG_WHITE, R.string.cervical_egg_white, Icons.Outlined.WaterDrop),
    ChoiceOption(CervicalMucus.UNUSUAL, R.string.cervical_unusual, Icons.AutoMirrored.Outlined.HelpOutline),
)

internal val testResultLabels = listOf(
    ChoiceOption(TestResult.NEGATIVE, R.string.test_negative, Icons.Outlined.RemoveCircleOutline),
    ChoiceOption(TestResult.POSITIVE, R.string.test_positive, Icons.Outlined.CheckCircle),
    ChoiceOption(TestResult.INVALID, R.string.test_invalid, Icons.AutoMirrored.Outlined.HelpOutline),
)

internal val wellbeingLevelLabels = listOf(
    ChoiceOption(WellbeingLevel.LOW, R.string.level_low, Icons.Outlined.ArrowDownward),
    ChoiceOption(WellbeingLevel.MEDIUM, R.string.level_medium, Icons.Outlined.Remove),
    ChoiceOption(WellbeingLevel.HIGH, R.string.level_high, Icons.Outlined.ArrowUpward),
)

internal val activityLevelLabels = listOf(
    ChoiceOption(ActivityLevel.LIGHT, R.string.activity_light, Icons.AutoMirrored.Outlined.DirectionsWalk),
    ChoiceOption(ActivityLevel.MODERATE, R.string.activity_moderate, Icons.AutoMirrored.Outlined.DirectionsRun),
    ChoiceOption(ActivityLevel.INTENSE, R.string.activity_intense, Icons.Outlined.FitnessCenter),
)

internal val medicationStatusLabels = listOf(
    ChoiceOption(MedicationStatus.TAKEN, R.string.medication_taken, Icons.Outlined.Medication),
    ChoiceOption(MedicationStatus.MISSED, R.string.medication_missed, Icons.Outlined.EventBusy),
)

internal val contraceptionStatusLabels = listOf(
    ChoiceOption(ContraceptionStatus.TAKEN, R.string.medication_taken, Icons.Outlined.CheckCircle),
    ChoiceOption(ContraceptionStatus.MISSED, R.string.medication_missed, Icons.Outlined.EventBusy),
    ChoiceOption(ContraceptionStatus.PAUSE, R.string.contraception_pause, Icons.Outlined.RemoveCircleOutline),
)

@StringRes
internal fun cervicalMucusLabel(value: CervicalMucus): Int = cervicalMucusLabels.first { it.value == value }.label

@StringRes
internal fun testResultLabel(value: TestResult): Int = testResultLabels.first { it.value == value }.label

@StringRes
internal fun wellbeingLevelLabel(value: WellbeingLevel): Int = wellbeingLevelLabels.first { it.value == value }.label

@StringRes
internal fun activityLevelLabel(value: ActivityLevel): Int = activityLevelLabels.first { it.value == value }.label

@StringRes
internal fun medicationStatusLabel(value: MedicationStatus): Int = medicationStatusLabels.first { it.value == value }.label

@StringRes
internal fun evidenceLabel(evidence: OvulationEvidence): Int = when (evidence) {
    OvulationEvidence.TEMPERATURE -> R.string.evidence_temperature
    OvulationEvidence.TEST -> R.string.evidence_test
}

internal val moodLabels = listOf(
    ChoiceOption(Mood.GREAT, R.string.mood_great, Icons.Outlined.SentimentVerySatisfied),
    ChoiceOption(Mood.GOOD, R.string.mood_good, Icons.Outlined.SentimentSatisfied),
    ChoiceOption(Mood.OKAY, R.string.mood_okay, Icons.Outlined.SentimentNeutral),
    ChoiceOption(Mood.LOW, R.string.mood_low, Icons.Outlined.SentimentDissatisfied),
    ChoiceOption(Mood.BAD, R.string.mood_bad, Icons.Outlined.SentimentVeryDissatisfied),
)

internal val flowLabels = listOf(
    ChoiceOption(Flow.LIGHT, R.string.flow_light, Icons.Outlined.Opacity),
    ChoiceOption(Flow.MEDIUM, R.string.flow_medium, Icons.Outlined.WaterDrop),
    ChoiceOption(Flow.HEAVY, R.string.flow_heavy, Icons.Outlined.Waves),
)
