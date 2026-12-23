package com.majkeylab.seliacycles

import android.content.Intent
import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.AirlineSeatReclineNormal
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FaceRetouchingNatural
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.Timelapse
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.delay

internal enum class SelfCareActivity(
    @param:StringRes val title: Int,
    @param:StringRes val instructions: Int,
    val minutes: Int,
    val icon: ImageVector,
) {
    BREATHING(R.string.self_care_breathing, R.string.self_care_breathing_steps, 3, Icons.Outlined.Air),
    MOVEMENT(R.string.self_care_movement, R.string.self_care_movement_steps, 5, Icons.Outlined.AccessibilityNew),
    WALK(R.string.self_care_walk, R.string.self_care_walk_steps, 10, Icons.AutoMirrored.Outlined.DirectionsWalk),
    HEAT(R.string.self_care_heat, R.string.self_care_heat_steps, 15, Icons.Outlined.Thermostat),
    MASSAGE(R.string.self_care_massage, R.string.self_care_massage_steps, 3, Icons.Outlined.Healing),
    HYDRATION(R.string.self_care_hydration, R.string.self_care_hydration_steps, 2, Icons.Outlined.WaterDrop),
    REST(R.string.self_care_rest, R.string.self_care_rest_steps, 10, Icons.Outlined.Bedtime),
    FOOT_MASSAGE(
        R.string.self_care_foot_massage,
        R.string.self_care_foot_massage_steps,
        4,
        Icons.Outlined.AirlineSeatReclineNormal,
    ),
    BACK_STRETCH(R.string.self_care_back_stretch, R.string.self_care_back_stretch_steps, 4, Icons.Outlined.FitnessCenter),
    KNEES_TO_CHEST(
        R.string.self_care_knees_to_chest,
        R.string.self_care_knees_to_chest_steps,
        5,
        Icons.Outlined.AirlineSeatReclineNormal,
    ),
    PELVIC_ROCKING(
        R.string.self_care_pelvic_rocking,
        R.string.self_care_pelvic_rocking_steps,
        4,
        Icons.Outlined.AccessibilityNew,
    ),
    MUSCLE_RELAXATION(
        R.string.self_care_muscle_relaxation,
        R.string.self_care_muscle_relaxation_steps,
        6,
        Icons.Outlined.Psychology,
    ),
    BANANA_OATS(R.string.care_banana_oats, R.string.care_banana_oats_steps, 0, Icons.Outlined.Restaurant),
    IRON_MEAL(R.string.care_iron_meal, R.string.care_iron_meal_steps, 0, Icons.Outlined.Restaurant),
    CALCIUM_SNACK(R.string.care_calcium_snack, R.string.care_calcium_snack_steps, 0, Icons.Outlined.Restaurant),
    SMALL_MEAL(R.string.care_small_meal, R.string.care_small_meal_steps, 0, Icons.Outlined.Restaurant),
    SCREEN_BREAK(R.string.care_screen_break, R.string.care_screen_break_steps, 5, Icons.Outlined.Bedtime),
    SLEEP_ROUTINE(R.string.care_sleep_routine, R.string.care_sleep_routine_steps, 0, Icons.Outlined.Bedtime),
    SKIN_CARE(R.string.care_skin, R.string.care_skin_steps, 0, Icons.Outlined.FaceRetouchingNatural),
    BREAST_COMFORT(R.string.care_breast, R.string.care_breast_steps, 0, Icons.Outlined.FavoriteBorder),
}

internal fun recommendedSelfCareActivities(phase: CyclePhase?, stage: MenstrualStage? = null): List<SelfCareActivity> {
    val activities = when (phase) {
    CyclePhase.MENSTRUAL -> listOf(
        SelfCareActivity.HEAT,
        SelfCareActivity.MOVEMENT,
        SelfCareActivity.MASSAGE,
        SelfCareActivity.HYDRATION,
        SelfCareActivity.REST,
        SelfCareActivity.BREATHING,
    )
    CyclePhase.FOLLICULAR -> listOf(
        SelfCareActivity.WALK,
        SelfCareActivity.MOVEMENT,
        SelfCareActivity.HYDRATION,
        SelfCareActivity.BREATHING,
    )
    CyclePhase.FERTILE -> listOf(
        SelfCareActivity.MOVEMENT,
        SelfCareActivity.WALK,
        SelfCareActivity.HYDRATION,
        SelfCareActivity.BREATHING,
        SelfCareActivity.REST,
    )
    CyclePhase.LUTEAL -> listOf(
        SelfCareActivity.REST,
        SelfCareActivity.WALK,
        SelfCareActivity.BREATHING,
        SelfCareActivity.MUSCLE_RELAXATION,
        SelfCareActivity.HYDRATION,
        SelfCareActivity.MASSAGE,
    )
    null -> SelfCareActivity.entries.toList()
    }
    return if (phase == CyclePhase.MENSTRUAL && stage == MenstrualStage.LATER) {
        listOf(SelfCareActivity.WALK) + activities
    } else activities
}

@Composable
internal fun PhaseGuidanceCard(insight: DailyCycleInsight, onSelfCare: (() -> Unit)? = null) {
    val phase = insight.phase ?: return
    val ovulation = insight.fertilityStatus == FertilityStatus.OVULATION && phase != CyclePhase.MENSTRUAL
    val icon = when {
        ovulation -> Icons.Outlined.WbSunny
        phase == CyclePhase.MENSTRUAL -> Icons.Outlined.WaterDrop
        phase == CyclePhase.FOLLICULAR -> Icons.Outlined.Autorenew
        phase == CyclePhase.FERTILE -> Icons.Outlined.Spa
        else -> Icons.Outlined.Timelapse
    }
    val body = when {
        insight.menstrualStage == MenstrualStage.EARLY -> R.string.menstrual_early_body
        insight.menstrualStage == MenstrualStage.MIDDLE -> R.string.menstrual_middle_body
        insight.menstrualStage == MenstrualStage.LATER -> R.string.menstrual_later_body
        ovulation -> R.string.phase_guidance_ovulation
        phase == CyclePhase.MENSTRUAL -> R.string.phase_guidance_menstrual
        phase == CyclePhase.FOLLICULAR -> R.string.phase_guidance_follicular
        phase == CyclePhase.FERTILE -> R.string.phase_guidance_fertile
        else -> R.string.phase_guidance_luteal
    }
    val feelings = when {
        insight.menstrualStage == MenstrualStage.EARLY -> R.string.menstrual_early_feelings
        insight.menstrualStage == MenstrualStage.MIDDLE -> R.string.menstrual_middle_feelings
        insight.menstrualStage == MenstrualStage.LATER -> R.string.menstrual_later_feelings
        ovulation -> R.string.phase_feelings_ovulation
        phase == CyclePhase.MENSTRUAL -> R.string.phase_feelings_menstrual
        phase == CyclePhase.FOLLICULAR -> R.string.phase_feelings_follicular
        phase == CyclePhase.FERTILE -> R.string.phase_feelings_fertile
        else -> R.string.phase_feelings_luteal
    }
    val phaseName = if (ovulation) R.string.phase_ovulation else phaseHeadingLabel(phase)
    val phaseColor = when {
        phase == CyclePhase.MENSTRUAL -> MaterialTheme.colorScheme.secondary
        ovulation -> MaterialTheme.colorScheme.primary
        phase == CyclePhase.FERTILE -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
    var expanded by remember(phase, ovulation, insight.menstrualStage) { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(phaseColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = phaseColor)
            }
            Text(
                stringResource(phaseName),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        insight.menstrualDay?.let { day ->
            Text(stringResource(R.string.menstrual_day_context, day, stringResource(when (insight.menstrualStage) {
                MenstrualStage.EARLY -> R.string.menstrual_stage_early
                MenstrualStage.MIDDLE -> R.string.menstrual_stage_middle
                else -> R.string.menstrual_stage_later
            })), style = MaterialTheme.typography.labelLarge)
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionLabel(Icons.Outlined.MonitorHeart, R.string.phase_guidance_title, phaseColor)
            Text(stringResource(body), color = MaterialTheme.colorScheme.onSurfaceVariant)
            SectionLabel(Icons.Outlined.SentimentSatisfied, R.string.phase_feelings_title, phaseColor)
            Text(stringResource(feelings), color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (phase == CyclePhase.MENSTRUAL || phase == CyclePhase.LUTEAL) {
                Text(
                    stringResource(R.string.phase_guidance_seek_help),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        TextButton(onClick = { expanded = !expanded }, modifier = Modifier.align(Alignment.Start)) {
            Text(stringResource(if (expanded) R.string.phase_read_less else R.string.phase_read_more))
            Spacer(Modifier.width(4.dp))
            Icon(if (expanded) Icons.Outlined.Remove else Icons.Default.Add, contentDescription = null)
        }
        if (expanded) {
            HorizontalDivider()
            SectionLabel(Icons.Outlined.FavoriteBorder, R.string.phase_social_title, phaseColor)
            Text(
                stringResource(phaseSocialDetailLabel(phase, ovulation)),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SectionLabel(Icons.Outlined.Restaurant, R.string.phase_care_title, phaseColor)
            Text(
                stringResource(phaseCareDetailLabel(insight)),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SectionLabel(Icons.Outlined.Insights, R.string.phase_personal_pattern_title, phaseColor)
            Text(
                stringResource(R.string.phase_personal_pattern_body),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SourceLink(R.string.medical_sources, "https://womenshealth.gov/menstrual-cycle/your-menstrual-cycle-and-your-health")
            SourceLink(R.string.source_period_pain, "https://www.nhs.uk/symptoms/period-pain/")
            SourceLink(R.string.source_mood_evidence, "https://www.nature.com/articles/s44294-026-00140-z")
        }
        if (onSelfCare != null) {
            OutlinedButton(onClick = onSelfCare, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.Healing, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.self_care_title))
            }
        }
    }
}

@StringRes
private fun phaseSocialDetailLabel(phase: CyclePhase, ovulation: Boolean): Int = when {
    ovulation -> R.string.phase_social_ovulation
    phase == CyclePhase.MENSTRUAL -> R.string.phase_social_menstrual
    phase == CyclePhase.FOLLICULAR -> R.string.phase_social_follicular
    phase == CyclePhase.FERTILE -> R.string.phase_social_fertile
    else -> R.string.phase_social_luteal
}

@StringRes
private fun phaseCareDetailLabel(phase: CyclePhase, ovulation: Boolean): Int = when {
    ovulation -> R.string.phase_care_ovulation
    phase == CyclePhase.MENSTRUAL -> R.string.phase_care_menstrual
    phase == CyclePhase.FOLLICULAR -> R.string.phase_care_follicular
    phase == CyclePhase.FERTILE -> R.string.phase_care_fertile
    else -> R.string.phase_care_luteal
}

@StringRes
private fun phaseCareDetailLabel(insight: DailyCycleInsight): Int = when (insight.menstrualStage) {
    MenstrualStage.EARLY -> R.string.menstrual_early_care
    MenstrualStage.MIDDLE -> R.string.menstrual_middle_care
    MenstrualStage.LATER -> R.string.menstrual_later_care
    null -> phaseCareDetailLabel(requireNotNull(insight.phase), insight.fertilityStatus == FertilityStatus.OVULATION)
}

@Composable
internal fun CompactPhaseCard(insight: DailyCycleInsight, onClick: () -> Unit) {
    val phase = insight.phase ?: return
    DashboardLinkRow(
        icon = when (phase) {
            CyclePhase.MENSTRUAL -> Icons.Outlined.WaterDrop
            CyclePhase.FOLLICULAR -> Icons.Outlined.Autorenew
            CyclePhase.FERTILE -> Icons.Outlined.Spa
            CyclePhase.LUTEAL -> Icons.Outlined.Timelapse
        },
        title = phaseHeadingLabel(phase),
        body = R.string.phase_dashboard_body,
        onClick = onClick,
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun PhaseDetailsSheet(insight: DailyCycleInsight, onSelfCare: () -> Unit, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        sheetGesturesEnabled = false,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SheetHeader(R.string.phase_details_title, onDismiss)
            PhaseGuidanceCard(insight, onSelfCare)
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun SelfCareSheet(insight: DailyCycleInsight, day: LocalDate, log: DayLog?, history: List<DayLog>, situation: LifeSituation,
    onEditDay: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val locale = currentLocale()
    val plan = remember(insight, log, day, situation, history) { selfCarePlan(insight, log, day, situation, history) }
    var selected by rememberSaveable(day) { mutableStateOf<SelfCareActivity?>(null) }
    var showAll by rememberSaveable(day) { mutableStateOf(false) }
    var remainingSeconds by rememberSaveable(day) { mutableIntStateOf(0) }
    var targetMillis by rememberSaveable(day) { mutableStateOf<Long?>(null) }
    val running = targetMillis != null && remainingSeconds > 0
    LaunchedEffect(plan) {
        if (selected != null && selected !in plan.activities) {
            selected = null
            targetMillis = null
            remainingSeconds = 0
        }
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    LaunchedEffect(targetMillis) {
        val target = targetMillis ?: return@LaunchedEffect
        while (true) {
            val remaining = SelfCareTimer.remainingSeconds(target, SystemClock.elapsedRealtime())
            remainingSeconds = remaining
            if (remaining == 0) {
                targetMillis = null
                break
            }
            delay(250)
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        sheetGesturesEnabled = false,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SheetHeader(R.string.self_care_title, onDismiss)
            plan.alert?.let { SelfCareAlertText(it) }
            if (selected == null) {
                Text(day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)))
                if (plan.showPhase) {
                    insight.phase?.let { phase ->
                        Text(stringResource(phaseHeadingLabel(phase)), style = MaterialTheme.typography.titleMedium)
                    }
                    insight.menstrualDay?.let {
                        Text(stringResource(if (log?.confirmedBleeding == true) R.string.care_bleeding_day else R.string.care_estimated_day, it))
                    }
                }
                Text(stringResource(when {
                    plan.fromEntries -> R.string.care_from_entries
                    plan.showPhase -> R.string.care_from_day
                    else -> R.string.care_from_general
                }),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = onEditDay) {
                    Icon(Icons.Outlined.Edit, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(if (log?.hasCalendarMarker == true) R.string.edit_information else R.string.add_information))
                }
                SectionLabel(Icons.Outlined.FavoriteBorder, R.string.care_for_you)
                val visibleActivities = if (showAll) plan.activities else plan.activities.take(4)
                visibleActivities.forEach { activity ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable(role = Role.Button) {
                                selected = activity
                                remainingSeconds = activity.minutes * 60
                                targetMillis = if (activity.minutes > 0) SystemClock.elapsedRealtime() + remainingSeconds * 1_000L else null
                            }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(activity.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(activity.title), fontWeight = FontWeight.SemiBold)
                            Text(
                                if (activity.minutes > 0) stringResource(R.string.self_care_minutes, activity.minutes)
                                else stringResource(R.string.care_everyday_tip),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(stringResource(if (activity.minutes > 0) R.string.self_care_start else R.string.care_read),
                            color = MaterialTheme.colorScheme.primary)
                    }
                }
                if (plan.activities.size > 4) TextButton(onClick = { showAll = !showAll }) {
                    Icon(if (showAll) Icons.Outlined.Remove else Icons.Default.Add, contentDescription = null)
                    Text(stringResource(if (showAll) R.string.care_fewer else R.string.care_more))
                }
            } else {
                val activity = requireNotNull(selected)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(activity.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(stringResource(activity.title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                }
                Text(stringResource(activity.instructions), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (activity.minutes > 0) {
                    Text(
                        String.format(Locale.ROOT, "%d:%02d", remainingSeconds / 60, remainingSeconds % 60),
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                if (running) {
                                    remainingSeconds = SelfCareTimer.remainingSeconds(
                                        requireNotNull(targetMillis),
                                        SystemClock.elapsedRealtime(),
                                    )
                                    targetMillis = null
                                } else {
                                    if (remainingSeconds == 0) remainingSeconds = activity.minutes * 60
                                    targetMillis = SystemClock.elapsedRealtime() + remainingSeconds * 1_000L
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(if (running) R.string.self_care_pause else R.string.self_care_resume))
                        }
                        OutlinedButton(
                            onClick = {
                                targetMillis = null
                                selected = null
                                remainingSeconds = 0
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text(stringResource(R.string.self_care_stop)) }
                    }
                } else TextButton(onClick = { selected = null }) { Text(stringResource(R.string.care_back)) }
            }
            if (selected?.minutes?.let { it > 0 } == true) Text(
                stringResource(R.string.self_care_safety),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
            TextButton(onClick = {
                val legalPage = if (locale.language in setOf("cs", "sk")) "legal-cs.html" else "legal.html"
                context.startActivity(Intent(Intent.ACTION_VIEW, "$PRIVACY_POLICY_URL$legalPage#self-care".toUri()))
            }) { Text(stringResource(R.string.care_about)) }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
internal fun SelfCareAlertText(alert: SelfCareAlert) {
    Text(stringResource(when (alert) {
        SelfCareAlert.SEVERE_PAIN -> R.string.care_alert_pain
        SelfCareAlert.PREGNANCY -> R.string.care_alert_pregnancy
        SelfCareAlert.MENOPAUSE -> R.string.care_alert_menopause
    }), color = MaterialTheme.colorScheme.error)
}
