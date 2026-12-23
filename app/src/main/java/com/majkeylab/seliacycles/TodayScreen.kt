package com.majkeylab.seliacycles

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit

@Composable
internal fun TodayScreen(
    state: AppState,
    onOpenDay: (LocalDate) -> Unit,
    onStartPeriod: () -> Unit,
    onEndPeriod: () -> Unit,
    onQuickLog: ((DayLog) -> DayLog) -> Unit,
    onEditDetails: () -> Unit,
    onSelfCare: () -> Unit,
    onOpenCalendar: (LocalDate) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenPhase: () -> Unit,
) {
    val today = state.referenceDate
    val settings = state.backup.settings
    val insight = state.todayInsight
    val distance = insight.nextPeriodStart?.takeIf { settings.canPredictPeriods }
        ?.let { ChronoUnit.DAYS.between(today, it).toInt() }
    val locale = currentLocale()
    val shortDateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val longDateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale) }
    val periodColor = calendarPeriodColor(LocalAppPalette.current, settings.customPalette, MaterialTheme.colorScheme.background)
    val ring = remember(state.content, state.showFertility) { cycleRing(state.content, state.showFertility) }
    val fertility = remember(state.content, state.showFertility) {
        if (!state.showFertility) null else state.content.model.run {
            fertilityEstimates.firstOrNull { !it.fertileEnd.isBefore(today) && !hasElapsedCycle(it.ovulation) }
        }
    }
    val phase = insight.phase?.let { stringResource(phaseHeadingLabel(it)) }
    val timing = distance?.let { days ->
        val label = if (TodayDashboard.periodTiming(days) == PeriodTiming.UPCOMING) R.string.next_period else R.string.expected_period
        "${stringResource(label)}: ${periodTimingText(days).replaceFirstChar { it.lowercase(locale) }}"
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.today_heading), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Text(today.format(longDateFormat), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (ring != null) CycleRingView(ring, periodColor, phase, timing) { onOpenCalendar(today) }
        else TodaySummary(state, phase, timing)
        PeriodActionButton(state, onStartPeriod, onEndPeriod) { onOpenDay(today) }
        DailyCheckIn(state, onQuickLog, onEditDetails)
        UpcomingCycleSection(
            insight = insight,
            fertility = fertility,
            periodColor = periodColor,
            predictionsEnabled = settings.canPredictPeriods,
            dateFormat = shortDateFormat,
            distance = distance,
            onOpenDate = onOpenCalendar,
        )
        if (state.prediction.periodStarts.size in 1..2) {
            InfoBlock(R.string.first_cycles_title, R.string.first_cycles_body, Icons.Outlined.Autorenew)
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (settings.showPhaseGuidance) CompactPhaseCard(insight, onOpenPhase)
            if (settings.showSelfCare) DashboardLinkRow(
                icon = Icons.Outlined.Healing,
                title = R.string.self_care_title,
                body = R.string.self_care_dashboard_body,
                onClick = onSelfCare,
            )
            if (settings.showCycleDetails && state.activeProfile.mode != UiMode.SIMPLE) DashboardLinkRow(
                icon = Icons.Outlined.Insights,
                title = R.string.cycle_analysis_title,
                body = R.string.cycle_analysis_dashboard_body,
                onClick = onOpenHistory,
            )
        }
    }
}

/** Replaces the ring when there is no current cycle to draw. */
@Composable
private fun TodaySummary(state: AppState, phase: String?, timing: String?) {
    val settings = state.backup.settings
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            when {
                !settings.predictionsEnabled -> stringResource(R.string.cycle_day)
                !settings.canPredictPeriods -> stringResource(R.string.life_situation)
                else -> stringResource(R.string.cycle_day)
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge,
        )
        val cycleDay = state.prediction.periodStarts.lastOrNull { !it.isAfter(state.referenceDate) }
            ?.let { ChronoUnit.DAYS.between(it, state.referenceDate).toInt() + 1 }
        Text(
            when {
                settings.predictionsEnabled && !settings.canPredictPeriods ->
                    stringResource(lifeSituationLabel(settings.profile.lifeSituation))
                cycleDay != null -> stringResource(R.string.cycle_day_value, cycleDay)
                else -> stringResource(R.string.no_cycle_yet)
            },
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
        )
        phase?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
        timing?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
private fun PeriodActionButton(state: AppState, onStartPeriod: () -> Unit, onEndPeriod: () -> Unit, onOpenDay: () -> Unit) {
    val action = PeriodActions.todayAction(state.backup.settings, state.referenceDate)
    Button(
        onClick = {
            // Ignore taps during a save: the action below may change from start to end when it finishes.
            if (!state.busy) when (action) {
                TodayPrimaryAction.START_PERIOD -> onStartPeriod()
                TodayPrimaryAction.END_PERIOD -> onEndPeriod()
                TodayPrimaryAction.OPEN_LOG -> onOpenDay()
            }
        },
        enabled = !rememberLongBusy(state.busy),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) {
        Icon(
            when (action) {
                TodayPrimaryAction.START_PERIOD -> Icons.Outlined.Opacity
                TodayPrimaryAction.END_PERIOD -> Icons.Outlined.CheckCircle
                TodayPrimaryAction.OPEN_LOG -> Icons.Outlined.Tune
            },
            contentDescription = null,
        )
        Spacer(Modifier.width(8.dp))
        Text(stringResource(when (action) {
            TodayPrimaryAction.START_PERIOD -> R.string.period_start_action
            TodayPrimaryAction.END_PERIOD -> R.string.period_end_action
            TodayPrimaryAction.OPEN_LOG -> R.string.add_entry
        }))
    }
}

@Composable
private fun UpcomingCycleSection(
    insight: DailyCycleInsight,
    fertility: FertilityEstimate?,
    periodColor: Color,
    predictionsEnabled: Boolean,
    dateFormat: DateTimeFormatter,
    distance: Int?,
    onOpenDate: (LocalDate) -> Unit,
) {
    val targets = TodayDashboard.targets(insight, fertility)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel(Icons.Outlined.EventAvailable, R.string.upcoming_cycle)
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 16.dp),
        ) {
            val nextText = when {
                !predictionsEnabled -> stringResource(R.string.predictions_disabled)
                insight.nextPeriodStart == null -> stringResource(R.string.no_period_data)
                distance == null -> insight.nextPeriodStart.format(dateFormat)
                TodayDashboard.periodTiming(distance) == PeriodTiming.TODAY -> periodTimingText(distance)
                else -> stringResource(
                    R.string.date_with_relative,
                    insight.nextPeriodStart.format(dateFormat),
                    periodTimingText(distance),
                )
            }
            val periodLabel = if (distance != null && TodayDashboard.periodTiming(distance) != PeriodTiming.UPCOMING) {
                R.string.expected_period
            } else {
                R.string.next_period
            }
            UpcomingCycleRow(Icons.Outlined.WaterDrop, periodColor, periodLabel, nextText) {
                targets.period?.let(onOpenDate)
            }
            fertility?.let { estimate ->
                HorizontalDivider()
                UpcomingCycleRow(
                    Icons.Outlined.Spa,
                    MaterialTheme.colorScheme.tertiary,
                    R.string.fertile_legend,
                    stringResource(
                        R.string.estimated_window,
                        estimate.fertileStart.format(dateFormat),
                        estimate.fertileEnd.format(dateFormat),
                    ),
                ) { onOpenDate(targets.fertile ?: estimate.fertileStart) }
                HorizontalDivider()
                UpcomingCycleRow(
                    Icons.Outlined.WbSunny,
                    MaterialTheme.colorScheme.primary,
                    R.string.ovulation_legend,
                    estimate.ovulation.format(dateFormat),
                ) { onOpenDate(targets.ovulation ?: estimate.ovulation) }
            }
        }
        fertility?.evidence?.let { Text(stringResource(evidenceLabel(it)), style = MaterialTheme.typography.bodyMedium) }
        if (fertility != null) Text(
            stringResource(R.string.fertility_estimate_notice),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun periodTimingText(distanceDays: Int): String = when (TodayDashboard.periodTiming(distanceDays)) {
    PeriodTiming.UPCOMING -> pluralStringResource(R.plurals.days_until_period, distanceDays, distanceDays)
    PeriodTiming.TODAY -> stringResource(R.string.predicted_today)
    PeriodTiming.LATE -> pluralStringResource(R.plurals.days_period_late, -distanceDays, -distanceDays)
}

@Composable
private fun UpcomingCycleRow(icon: ImageVector, color: Color, @StringRes label: Int, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = color.readableOn(MaterialTheme.colorScheme.surfaceVariant))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(label), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null)
    }
}
