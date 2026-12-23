package com.majkeylab.seliacycles

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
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
    onSelfCare: () -> Unit,
    onOpenCalendar: (LocalDate) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenPhase: () -> Unit,
) {
    val today = state.referenceDate
    val prediction = state.prediction
    val predictionsEnabled = state.backup.settings.canPredictPeriods
    val insight = state.todayInsight
    val next = insight.nextPeriodStart.takeIf { predictionsEnabled }
    val distance = next?.let { ChronoUnit.DAYS.between(today, it).toInt() }
    val locale = currentLocale()
    val shortDateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val latestStart = prediction.periodStarts.lastOrNull { !it.isAfter(today) }
    val cycleDay = latestStart?.let { ChronoUnit.DAYS.between(it, today).toInt() + 1 }?.takeIf { it > 0 }
    val todayAction = PeriodActions.todayAction(state.backup.settings, today)
    val primaryOnClick: () -> Unit = when (todayAction) {
        TodayPrimaryAction.START_PERIOD -> onStartPeriod
        TodayPrimaryAction.END_PERIOD -> onEndPeriod
        TodayPrimaryAction.OPEN_LOG -> fun() { onOpenDay(today) }
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text(stringResource(R.string.today_heading), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Box(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).clickable { onOpenCalendar(today) }
                .background(Brush.linearGradient(paletteGradientColors(
                    LocalAppPalette.current,
                    state.backup.settings.customPalette,
                    MaterialTheme.colorScheme,
                )))
                .padding(24.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            stringResource(if (predictionsEnabled) R.string.cycle_day else R.string.life_situation),
                            color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Text(
                            if (predictionsEnabled) {
                                cycleDay?.let { stringResource(R.string.cycle_day_value, it) }
                                    ?: stringResource(R.string.no_cycle_yet)
                            } else {
                                stringResource(lifeSituationLabel(state.backup.settings.profile.lifeSituation))
                            },
                            color = Color.White,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    distance?.takeIf { predictionsEnabled }?.let { days ->
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                stringResource(if (TodayDashboard.periodTiming(days) == PeriodTiming.UPCOMING) {
                                    R.string.next_period
                                } else {
                                    R.string.expected_period
                                }),
                                color = Color.White.copy(alpha = 0.8f),
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Text(
                                periodTimingText(days),
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                insight.phase?.let {
                    Text(
                        stringResource(phaseHeadingLabel(it)),
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
        Button(
            onClick = primaryOnClick,
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth().height(60.dp),
        ) {
            Icon(
                when (todayAction) {
                    TodayPrimaryAction.START_PERIOD -> Icons.Outlined.Opacity
                    TodayPrimaryAction.END_PERIOD -> Icons.Outlined.CheckCircle
                    TodayPrimaryAction.OPEN_LOG -> Icons.Outlined.Tune
                },
                contentDescription = null,
            )
            Spacer(Modifier.width(8.dp))
            Text(stringResource(when (todayAction) {
                TodayPrimaryAction.START_PERIOD -> R.string.period_start_action
                TodayPrimaryAction.END_PERIOD -> R.string.period_end_action
                TodayPrimaryAction.OPEN_LOG -> R.string.add_entry
            }))
        }
        UpcomingCycleSection(
            insight = insight,
            fertility = CycleInsights.fertilityEstimates(state.backup, state.forecastSnapshots, today)
                .firstOrNull { !it.fertileEnd.isBefore(today) &&
                    !CycleInsights.hasElapsedCycle(state.backup, state.prediction, it.ovulation, state.referenceDate) }
                .takeIf { state.showFertility },
            predictionsEnabled = predictionsEnabled,
            dateFormat = shortDateFormat,
            distance = distance,
            onOpenDate = onOpenCalendar,
        )
        if (prediction.periodStarts.size in 1..2) {
            InfoBlock(R.string.first_cycles_title, R.string.first_cycles_body, Icons.Outlined.Autorenew)
        }
        if (state.backup.settings.showPhaseGuidance) {
            CompactPhaseCard(insight, onOpenPhase)
        }
        if (state.backup.settings.showSelfCare) DashboardLinkRow(
            icon = Icons.Outlined.Healing,
            title = R.string.self_care_title,
            body = R.string.self_care_dashboard_body,
            onClick = onSelfCare,
        )
        if (state.backup.settings.showCycleDetails && state.activeProfile.mode != UiMode.SIMPLE) DashboardLinkRow(
            icon = Icons.Outlined.Insights,
            title = R.string.cycle_analysis_title,
            body = R.string.cycle_analysis_dashboard_body,
            onClick = onOpenHistory,
        )
        OutlinedButton(onClick = { onOpenDay(today) }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.Tune, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.day_overview))
        }
    }
}

@Composable
private fun UpcomingCycleSection(
    insight: DailyCycleInsight,
    fertility: FertilityEstimate?,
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
            UpcomingCycleRow(Icons.Outlined.WaterDrop, periodLabel, nextText) {
                targets.period?.let(onOpenDate)
            }
            fertility?.let { estimate ->
                HorizontalDivider()
                UpcomingCycleRow(
                    Icons.Outlined.Spa,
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
                    R.string.ovulation_legend,
                    estimate.ovulation.format(dateFormat),
                ) { onOpenDate(targets.ovulation ?: estimate.ovulation) }
            }
        }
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
private fun UpcomingCycleRow(icon: ImageVector, @StringRes label: Int, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(label), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null)
    }
}
