package com.majkeylab.seliacycles

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.PregnantWoman
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit

/** What Today can start. Grouped, because every entry point below needs only one or two of them. */
internal class TodayActions(
    val selectDay: (LocalDate) -> Unit,
    val openDay: (LocalDate) -> Unit,
    val openCalendar: (LocalDate) -> Unit,
    val editPeriod: (LocalDate) -> Unit,
    val startPeriod: () -> Unit,
    val endPeriod: () -> Unit,
    val quickLog: (LocalDate, (DayLog) -> DayLog) -> Unit,
    val editDetails: (LocalDate) -> Unit,
    val openPhase: (LocalDate) -> Unit,
    val openSelfCare: (LocalDate) -> Unit,
    val openHistory: () -> Unit,
    val setUpCycle: (start: LocalDate, periodLength: Int, cycleLength: Int) -> Unit,
    val importBackup: () -> Unit,
    val openBackup: () -> Unit,
    val pauseForPregnancy: () -> Unit,
)

@Composable
internal fun TodayScreen(state: AppState, tracks: CalendarTracks, day: LocalDate, backupFailed: Boolean, wide: Boolean, actions: TodayActions) {
    val today = state.referenceDate
    val settings = state.backup.settings
    val locale = currentLocale()
    val shortDateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val dateLabel = remember(locale, day, today) {
        val skeleton = if (day.year == today.year) "EEEEdMMMM" else "EEEEdMMMMyyyy"
        day.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale))
            .replaceFirstChar { it.titlecase(locale) }
    }
    var choosingDay by rememberSaveable { mutableStateOf(false) }
    if (choosingDay) DayPickerDialog(
        initial = day,
        allowed = DayLog.MIN_DATE..DayLog.MAX_DATE,
        onDismiss = { choosingDay = false },
        onPick = { choosingDay = false; actions.selectDay(it) },
    )
    val style = CalendarDayStyle.remember(state)
    val insight = remember(state.content, day) { if (day == today) state.todayInsight else state.content.model.forDate(day) }
    val ring = remember(state.content, state.showFertility, day) { cycleRing(state.content, state.showFertility, day, tracks) }
    val fertility = remember(state.content, state.showFertility) {
        if (!state.showFertility) null else state.content.model.run {
            fertilityEstimates.firstOrNull { !it.fertileEnd.isBefore(today) && !hasElapsedCycle(it.ovulation) }
        }
    }
    val distance = state.todayInsight.nextPeriodStart?.takeIf { settings.canPredictPeriods }
        ?.let { ChronoUnit.DAYS.between(today, it).toInt() }
    val phase = insight.phase?.let { stringResource(phaseHeadingLabel(it)) }
    val timing = distance?.let { days ->
        val label = if (TodayDashboard.periodTiming(days) == PeriodTiming.UPCOMING) R.string.next_period else R.string.expected_period
        "${stringResource(label)}\n${periodTimingText(days).replaceFirstChar { it.lowercase(locale) }}"
    }
    val cycle: @Composable () -> Unit = {
        // Nobody opens Settings to look for a backup that stopped working.
        if (backupFailed) DashboardLinkRow(Icons.Outlined.CloudOff, R.string.auto_backup, R.string.auto_backup_failed_body, actions.openBackup)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            WeekStrip(state, tracks, style, day, actions.selectDay)
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                // Always one line: a wrapped date would move the ring away from the finger that drags along it.
                Row(Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                    .clickable(onClickLabel = stringResource(R.string.calendar_choose_date)) { choosingDay = true }
                    .heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(dateLabel, Modifier.weight(1f, fill = false), fontWeight = FontWeight.SemiBold, maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = MaterialTheme.typography.bodyLarge.fontSize))
                    Icon(Icons.Default.ArrowDropDown, stringResource(R.string.calendar_choose_date))
                }
                if (day != today) TextButton(onClick = { actions.selectDay(today) }) { Text(stringResource(R.string.back_to_today)) }
            }
        }
        if (state.prediction.periodStarts.isEmpty() && settings.canPredictPeriods) FirstCycleSetup(state, actions.setUpCycle, actions.importBackup)
        else {
            if (ring != null) CycleRingView(ring, style.period, phase, if (day == today) timing else day.format(shortDateFormat),
                onSelect = actions.selectDay) { actions.openDay(day) }
            else TodaySummary(state, day, phase, timing.takeIf { day == today })
            PeriodAction(state, day, distance, actions)
        }
    }
    val entries: @Composable () -> Unit = {
        if (remember(state.content) { Pregnancy.shouldOfferPause(state.content.model) }) PregnancyPrompt(actions.pauseForPregnancy)
        if (day <= today) DailyCheckIn(state, day, { actions.quickLog(day, it) }) { actions.editDetails(day) }
        if (settings.canPredictPeriods || !settings.predictionsEnabled) UpcomingCycleSection(
            insight = state.todayInsight,
            fertility = fertility,
            periodColor = style.period,
            predictionsEnabled = settings.canPredictPeriods,
            dateFormat = shortDateFormat,
            distance = distance,
            fertilityFirst = settings.profile.goal == TrackingGoal.TRYING_TO_CONCEIVE,
            onOpenDate = actions.openCalendar,
        )
        if (state.prediction.periodStarts.size in 1..2) {
            InfoBlock(R.string.first_cycles_title, R.string.first_cycles_body, Icons.Outlined.Autorenew)
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (settings.showPhaseGuidance) CompactPhaseCard(insight) { actions.openPhase(day) }
            if (settings.showSelfCare) DashboardLinkRow(
                icon = Icons.Outlined.Healing,
                title = R.string.self_care_title,
                body = R.string.self_care_dashboard_body,
                onClick = { actions.openSelfCare(day) },
            )
            if (settings.showCycleDetails && state.activeProfile.mode != UiMode.SIMPLE) DashboardLinkRow(
                icon = Icons.Outlined.Insights,
                title = R.string.cycle_analysis_title,
                body = R.string.cycle_analysis_dashboard_body,
                onClick = actions.openHistory,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
    if (wide) Row(Modifier.fillMaxSize()) {
        TodayColumn(Modifier.weight(1f)) { cycle() }
        TodayColumn(Modifier.weight(1f)) { entries() }
    } else TodayColumn(Modifier.fillMaxSize()) {
        cycle()
        entries()
    }
}

@Composable
private fun TodayColumn(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) = Column(
    modifier.fillMaxHeight().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    content = content,
)

/** The week around the selected day. Swiping looks around; only a tap changes the selection. */
@Composable
private fun WeekStrip(state: AppState, tracks: CalendarTracks, style: CalendarDayStyle, day: LocalDate, onSelect: (LocalDate) -> Unit) {
    val firstDayOfWeek = state.backup.settings.firstDayOfWeek
    val pager = rememberPagerState(CalendarPaging.weekPageFor(day, firstDayOfWeek)) { CalendarPaging.weekCount }
    LaunchedEffect(day, firstDayOfWeek) {
        val page = CalendarPaging.weekPageFor(day, firstDayOfWeek)
        if (pager.currentPage != page) pager.animateScrollToPage(page)
    }
    HorizontalPager(pager, key = { it }) { page ->
        val days = remember(page, firstDayOfWeek) { CalendarPaging.weekDays(page, firstDayOfWeek) }
        Column {
            WeekdayHeader(days)
            CalendarWeek(days, state, tracks, style, day, onSelect)
        }
    }
}

/** Without a recorded period nothing can be estimated, so the first screen asks for the one date that is needed. */
@Composable
private fun FirstCycleSetup(state: AppState, onSetUp: (LocalDate, Int, Int) -> Unit, onImport: () -> Unit) {
    val today = state.referenceDate
    val locale = currentLocale()
    val dates = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale) }
    var start by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var periodLength by rememberSaveable { mutableIntStateOf(state.backup.settings.periodLength) }
    var cycleLength by rememberSaveable { mutableIntStateOf(state.backup.settings.cycleLength) }
    var choosing by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(R.string.setup_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text(stringResource(R.string.setup_body), color = MaterialTheme.colorScheme.onSurfaceVariant)
        val chosen = start
        if (chosen == null) {
            Button(onClick = { choosing = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.setup_choose_date))
            }
        } else {
            OutlinedButton(onClick = { choosing = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(chosen.format(dates))
            }
            Stepper(R.string.setup_period_length, periodLength, 1..14, Icons.Outlined.WaterDrop) { periodLength = it }
            Stepper(R.string.setup_cycle_length, cycleLength, 15..90, Icons.Outlined.Autorenew) { cycleLength = it }
            Text(stringResource(R.string.setup_lengths_hint), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = { onSetUp(chosen, periodLength, cycleLength) }, enabled = !state.busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(stringResource(R.string.setup_confirm)) }
        }
        TextButton(onClick = onImport, enabled = !state.busy) { Text(stringResource(R.string.setup_import)) }
    }
    if (choosing) DayPickerDialog(
        initial = start ?: today,
        // An older start says nothing about the next period.
        allowed = today.minusDays(CycleAnalysis.PLAUSIBLE_CYCLE_DAYS.last.toLong())..today,
        onDismiss = { choosing = false },
        onPick = { choosing = false; start = it },
    )
}

/** Replaces the ring when there is no cycle to draw. */
@Composable
private fun TodaySummary(state: AppState, day: LocalDate, phase: String?, timing: String?) {
    val settings = state.backup.settings
    val pregnancy = remember(state.content, day) { Pregnancy.progress(state.content.model, day) }
    val locale = currentLocale()
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val paused = settings.predictionsEnabled && !settings.canPredictPeriods
        Text(stringResource(if (paused) R.string.life_situation else R.string.cycle_day),
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
        val cycleDay = state.prediction.periodStarts.lastOrNull { it <= day }?.let { ChronoUnit.DAYS.between(it, day).toInt() + 1 }
        Text(
            when {
                paused -> stringResource(lifeSituationLabel(settings.profile.lifeSituation))
                cycleDay != null -> stringResource(R.string.cycle_day_value, cycleDay)
                else -> stringResource(R.string.no_cycle_yet)
            },
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
        )
        phase?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
        timing?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        pregnancy?.let {
            Text(pluralStringResource(R.plurals.weeks_value, it.weeks, it.weeks) + " + " +
                pluralStringResource(R.plurals.days_value, it.days, it.days), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.pregnancy_due,
                it.dueDate.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale))))
            Text(stringResource(R.string.pregnancy_note), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PregnancyPrompt(onPause: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        InfoBlock(R.string.pregnancy_prompt_title, R.string.pregnancy_prompt_body, Icons.Outlined.PregnantWoman)
        Button(onClick = onPause) { Text(stringResource(R.string.pregnancy_prompt_action)) }
    }
}

/** Start and end belong to today. Earlier days open the exact editor, so one tap never rewrites history. */
@Composable
private fun PeriodAction(state: AppState, day: LocalDate, distance: Int?, actions: TodayActions) {
    val modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
    if (day != state.referenceDate) {
        if (day < state.referenceDate || state.logsByDay[day]?.automaticBleeding == true) {
            OutlinedButton(onClick = { actions.editPeriod(day) }, modifier = modifier, enabled = !state.busy) {
                Icon(Icons.Outlined.WaterDrop, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.edit_period))
            }
        }
        return
    }
    val action = PeriodActions.todayAction(state.backup.settings, day)
    val onClick = {
        // Ignore taps during a save: the action below may change from start to end when it finishes.
        if (!state.busy) when (action) {
            TodayPrimaryAction.START_PERIOD -> actions.startPeriod()
            TodayPrimaryAction.END_PERIOD -> actions.endPeriod()
            TodayPrimaryAction.OPEN_LOG -> actions.openDay(day)
        }
    }
    val content: @Composable RowScope.() -> Unit = {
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
    val enabled = !rememberLongBusy(state.busy)
    // In the middle of a cycle a new period is unlikely, so the button steps back behind the daily entries.
    val prominent = action == TodayPrimaryAction.END_PERIOD || distance == null || distance <= PROMINENT_DAYS
    if (prominent) Button(onClick, modifier, enabled, content = content) else FilledTonalButton(onClick, modifier, enabled, content = content)
}

private const val PROMINENT_DAYS = 5

@Composable
private fun UpcomingCycleSection(
    insight: DailyCycleInsight,
    fertility: FertilityEstimate?,
    periodColor: Color,
    predictionsEnabled: Boolean,
    dateFormat: DateTimeFormatter,
    distance: Int?,
    fertilityFirst: Boolean,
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
            val periodRow = @Composable {
                UpcomingCycleRow(Icons.Outlined.WaterDrop, periodColor, periodLabel, nextText) { targets.period?.let(onOpenDate) }
            }
            // The dates that matter for the chosen goal come first.
            val periodLast = fertilityFirst && fertility != null
            if (!periodLast) periodRow()
            fertility?.let { estimate ->
                if (!periodLast) HorizontalDivider()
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
            if (periodLast) {
                HorizontalDivider()
                periodRow()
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
