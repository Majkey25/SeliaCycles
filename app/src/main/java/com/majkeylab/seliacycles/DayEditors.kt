package com.majkeylab.seliacycles

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.ImportExport
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.PregnantWoman
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun DayOverviewSheet(
    day: LocalDate,
    state: AppState,
    onDismiss: () -> Unit,
    onEditPeriod: () -> Unit,
    onEditDetails: (DayField?) -> Unit,
    onStartPeriod: () -> Unit,
    onEndPeriod: () -> Unit,
    onSelfCare: () -> Unit,
) {
    val locale = currentLocale()
    val dateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale) }
    val shortDateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val log = state.logsByDay[day]
    val insight = remember(day, state.content) { state.content.model.forDate(day) }
    val care = remember(day, log, state.content) {
        selfCarePlan(insight, log, day, state.backup.settings.profile.lifeSituation, state.backup.logs)
    }
    val comparison = remember(day, state.content) { DayOverview.compare(day, state.content.model) }
    val today = LocalDate.now()
    val canChangePeriod = PeriodActions.canEdit(day, state.backup.logs, today)
    val showQuickPeriodEntry = DayOverview.showQuickPeriodEntry(day, today)
    val periodEstimate = state.periodEstimates.firstOrNull { day >= it.start && day < it.endExclusive }
    val statusLabels = buildList {
        if (log?.bleeding == true) add(if (log.automaticBleeding) R.string.automatic_period else R.string.selected_day_recorded)
        if (periodEstimate != null) add(R.string.selected_day_estimated)
        when (insight.fertilityStatus.takeIf { state.showFertility }) {
            FertilityStatus.OVULATION -> add(R.string.selected_day_ovulation)
            FertilityStatus.FERTILE -> add(R.string.selected_day_fertile)
            else -> Unit
        }
        if (isEmpty() && insight.phase == null) add(R.string.selected_day_regular)
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        sheetGesturesEnabled = false,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SheetHeader(day.format(dateFormat), onDismiss)
                DaySummary(state, day, insight, statusLabels)
                DayRecords(log, state, onEditDetails)
                care.alert?.let { SelfCareAlertText(it) }
                Button(onClick = { onEditDetails(null) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(
                        if (log?.hasCalendarMarker == true) Icons.Outlined.Edit else Icons.Default.Add,
                        contentDescription = null,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(if (log?.hasCalendarMarker == true) {
                        R.string.edit_information
                    } else {
                        R.string.add_information
                    }))
                }
                if (showQuickPeriodEntry || canChangePeriod) FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (showQuickPeriodEntry && log?.bleeding != true) OutlinedButton(onClick = onStartPeriod) {
                        Icon(Icons.Outlined.Opacity, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.period_start_action))
                    }
                    if (showQuickPeriodEntry && (log?.bleeding == true || suggestedPeriodStart(state, day) != null)) {
                        OutlinedButton(onClick = onEndPeriod) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.period_end_action))
                        }
                    }
                    if (canChangePeriod) OutlinedButton(onClick = onEditPeriod) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.edit_period))
                    }
                }
                if (log?.automaticBleeding == true) Text(
                    stringResource(R.string.automatic_period_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (care.showPhase) PhaseGuidanceCard(insight, onSelfCare)
                else DashboardLinkRow(
                    Icons.Outlined.Healing, R.string.self_care_title, R.string.self_care_dashboard_body, onSelfCare,
                )
                if (state.showFertility) {
                    val fertilityLevel = remember(day, state.content) {
                        if (day <= state.referenceDate && insight.fertilityStatus == FertilityStatus.UNAVAILABLE) {
                            DailyFertilityLevel.UNAVAILABLE
                        } else DailyFertility.forDates(listOf(day), state.content.model).getValue(day)
                    }
                    SectionLabel(Icons.Outlined.Spa, R.string.fertility_daily_title)
                    Text(stringResource(dailyFertilityLabel(fertilityLevel)), fontWeight = FontWeight.SemiBold)
                    insight.fertility?.takeIf { day in it.fertileStart..it.fertileEnd }?.evidence?.let {
                        Text(stringResource(evidenceLabel(it)))
                    }
                    Text(stringResource(R.string.fertility_uncertainty_warning),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                comparison?.let {
                    SectionLabel(Icons.Outlined.EventAvailable, R.string.prediction_accuracy)
                    Text(stringResource(if (it.snapshot.reconstructed) R.string.forecast_reconstructed else R.string.forecast_saved,
                        it.snapshot.earliestStart.format(shortDateFormat), it.snapshot.latestStart.format(shortDateFormat)))
                    Text(if (it.snapshot.reconstructed) stringResource(R.string.month_reconstruction_notice) else when (it.accuracy) {
                        EstimateAccuracy.NO_REALITY -> stringResource(R.string.estimate_no_reality)
                        EstimateAccuracy.EXACT -> stringResource(R.string.estimate_exact)
                        EstimateAccuracy.EARLY -> kotlin.math.abs(requireNotNull(it.differenceDays)).let { days ->
                            pluralStringResource(R.plurals.estimate_early, days, days)
                        }
                        EstimateAccuracy.LATE -> requireNotNull(it.differenceDays).let { days ->
                            pluralStringResource(R.plurals.estimate_late, days, days)
                        }
                    })
                }
                Spacer(Modifier.height(8.dp))
            }
            HorizontalDivider()
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End).padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(stringResource(R.string.close))
            }
        }
    }
}

@Composable
private fun DaySummary(state: AppState, day: LocalDate, insight: DailyCycleInsight, statusLabels: List<Int>) {
    val cycleDay = state.prediction.periodStarts.lastOrNull { it <= day }
        ?.let { ChronoUnit.DAYS.between(it, day).toInt() + 1 }?.takeIf { it in CycleAnalysis.PLAUSIBLE_CYCLE_DAYS.last downTo 1 }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        cycleDay?.let {
            val phase = insight.phase?.let { phase -> " · " + stringResource(phaseHeadingLabel(phase)) }.orEmpty()
            Text(stringResource(R.string.day_of_cycle, it) + phase, style = MaterialTheme.typography.titleMedium)
        }
        statusLabels.forEach { Text(stringResource(it), color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
internal fun dayRecordLabels(log: DayLog): List<DayRecord> {
    val symptoms = symptomLabels.filter { it.value in log.symptoms }.map { stringResource(it.label) }
    return buildList {
        fun record(field: DayField, text: String) { add(DayRecord(field, text)) }

        if (log.hasRecordedFlow) record(DayField.FLOW, stringResource(R.string.flow_summary, stringResource(flowLabel(log.flow))))
        if (log.spotting) record(DayField.SPOTTING, stringResource(R.string.spotting_summary))
        log.contraception?.let { status ->
            record(DayField.CONTRACEPTION, stringResource(R.string.contraception_summary,
                stringResource(contraceptionStatusLabels.first { it.value == status }.label)))
        }
        log.mood?.let { record(DayField.MOOD, stringResource(R.string.mood_summary, stringResource(moodLabel(it)))) }
        if (symptoms.isNotEmpty()) record(DayField.SYMPTOMS, stringResource(R.string.symptoms_summary, symptoms.joinToString(", ")))
        if (log.tags.isNotEmpty()) record(DayField.TAGS, stringResource(R.string.own_symptoms) + " · " + log.tags.sorted().joinToString(", "))
        log.painLevel?.let { record(DayField.PAIN, stringResource(R.string.pain_summary, it)) }
        log.energy?.let { record(DayField.ENERGY, stringResource(R.string.energy_summary, stringResource(wellbeingLevelLabel(it)))) }
        log.stress?.let { record(DayField.STRESS, stringResource(R.string.stress_summary, stringResource(wellbeingLevelLabel(it)))) }
        log.sleepHours?.let { record(DayField.SLEEP, stringResource(R.string.sleep_summary, it)) }
        log.temperatureC?.let { record(DayField.TEMPERATURE, stringResource(R.string.temperature_summary, it)) }
        log.weightKg?.let { record(DayField.WEIGHT, stringResource(R.string.weight_summary, it)) }
        log.activity?.let { record(DayField.ACTIVITY, stringResource(R.string.activity_summary, stringResource(activityLevelLabel(it)))) }
        log.cervicalMucus?.let { record(DayField.MUCUS, stringResource(R.string.cervical_summary, stringResource(cervicalMucusLabel(it)))) }
        log.ovulationTest?.let { record(DayField.OVULATION, stringResource(R.string.ovulation_test_summary, stringResource(testResultLabel(it)))) }
        log.pregnancyTest?.let { record(DayField.PREGNANCY, stringResource(R.string.pregnancy_test_summary, stringResource(testResultLabel(it)))) }
        log.medication?.let { record(DayField.MEDICATION, stringResource(R.string.medication_summary, stringResource(medicationStatusLabel(it)))) }
        log.intimacy?.let {
            record(DayField.INTIMACY, stringResource(R.string.intimacy_summary,
                stringResource(if (it == Intimacy.SEX) R.string.intimacy_sex else R.string.intimacy_protected)))
        }
        log.note.takeIf(String::isNotBlank)?.let { record(DayField.NOTE, it) }
        log.importedDetails.takeIf(String::isNotBlank)?.let { record(DayField.IMPORTED, it) }
    }
}

/** What the user wrote down comes before any general text. */
@Composable
private fun DayRecords(log: DayLog?, state: AppState, onEdit: (DayField) -> Unit) {
    val settings = state.backup.settings
    val usesContraception = settings.profile.lifeSituation == LifeSituation.HORMONAL_CONTRACEPTION
    val records = log?.let { dayRecordLabels(it) }.orEmpty()
    val editable = editableDayFields(state.activeProfile.mode, state.showFertility, log?.bleeding == true,
        log != null && log.day <= LocalDate.now())
    val editLabel = stringResource(R.string.edit_information)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        if (records.isEmpty()) Text(stringResource(R.string.no_recorded_values), Modifier.padding(16.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        records.forEachIndexed { index, (field, text) ->
            val canEdit = field in editable
            val action = if (canEdit) Modifier.clickable(role = Role.Button, onClickLabel = editLabel) {
                onEdit(field)
            } else Modifier
            if (index > 0) HorizontalDivider(Modifier.padding(start = 48.dp), color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                action.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(field.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Text(text, Modifier.weight(1f))
                if (canEdit) Icon(Icons.Outlined.ChevronRight, null, Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (state.activeProfile.mode == UiMode.SIMPLE) {
            val standard = editableDayFields(UiMode.STANDARD, state.showFertility, flow = false, contraception = false)
            if (records.any { it.field.extended && it.field in standard }) {
                Text(
                    stringResource(R.string.edit_details_mode, stringResource(R.string.ui_mode_standard)),
                    Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (usesContraception && settings.contraceptionReminderEnabled && log?.contraception == null) {
            Text(stringResource(R.string.contraception_time, contraceptionTime(settings)), Modifier.padding(16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

internal fun suggestedPeriodStart(state: AppState, day: LocalDate): LocalDate? =
    PeriodActions.suggestedStart(day, state.backup.settings, state.backup.logs, state.periodEstimates)

@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun PeriodEditorSheet(
    day: LocalDate,
    logs: List<DayLog>,
    periodLength: Int,
    firstDayOfWeek: DayOfWeek,
    periodColor: Color,
    isBusy: () -> Boolean,
    saveFailed: Boolean,
    onRetryLoad: (() -> Unit)?,
    onDismiss: () -> Unit,
    onSave: (Set<LocalDate>) -> Unit,
) {
    val busy = isBusy()
    val editable = !busy && onRetryLoad == null
    val today = LocalDate.now()
    val locale = currentLocale()
    // Another window can end the period while an automatically filled future day is open.
    if (!PeriodActions.canEdit(day, logs, today)) {
        if (editable) LaunchedEffect(day) { onDismiss() }
        return
    }
    val initialDays = remember(day, logs) { PeriodActions.periodDays(day, logs) }
    var selectedDays by rememberSaveable(day, initialDays) {
        mutableStateOf(PeriodActions.suggestedDays(day, logs, periodLength, today))
    }
    val suggestedEnd = selectedDays.maxOrNull()
    var confirmDiscard by rememberSaveable(day) { mutableStateOf(false) }
    val requestDismiss: () -> Unit = {
        if (!isBusy()) {
            if (selectedDays != initialDays) confirmDiscard = true else onDismiss()
        }
    }
    var selectionError by rememberSaveable(day) { mutableStateOf(false) }
    val base = initialDays.minOrNull() ?: day
    val days = remember(base, firstDayOfWeek) { CalendarPaging.periodEditorDays(base, firstDayOfWeek) }
    val weekdays = remember(firstDayOfWeek) { (0L..6L).map(firstDayOfWeek::plus) }
    val dateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val selectedDescription = stringResource(R.string.period_day_selected)
    val notSelectedDescription = stringResource(R.string.period_day_not_selected)
    val onPeriodColor = periodColor.contrastColor()
    val sheetState = rememberEditorSheetState({ selectedDays != initialDays }, isBusy) { confirmDiscard = true }
    ModalBottomSheet(
        onDismissRequest = requestDismiss,
        sheetState = sheetState,
        dragHandle = null,
        sheetGesturesEnabled = false,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SheetHeader(R.string.edit_period, requestDismiss, enabled = !busy)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        stringResource(
                            R.string.period_editor_range,
                            days.first().format(dateFormat),
                            days.last().format(dateFormat),
                        ),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Row(Modifier.fillMaxWidth()) {
                    weekdays.forEach { weekday ->
                        Text(
                            weekday.getDisplayName(TextStyle.NARROW, locale),
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
                days.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        week.forEach { date ->
                            val selected = date in selectedDays
                            val enabled = editable && date in DayLog.MIN_DATE..minOf(today.plusDays(13), DayLog.MAX_DATE)
                            val description = "${date.format(dateFormat)}, ${if (selected) {
                                selectedDescription
                            } else {
                                notSelectedDescription
                            }}"
                            Box(
                                modifier = Modifier.weight(1f).height(48.dp).alpha(if (enabled) 1f else 0.30f),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    Modifier.size(40.dp).clip(CircleShape)
                                        .then(if (selected) {
                                            Modifier.background(periodColor)
                                        } else {
                                            Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                        })
                                        .clickable(enabled = enabled) {
                                            if (isBusy()) return@clickable
                                            val candidate = if (selected) selectedDays - date else selectedDays + date
                                            if (PeriodActions.isValidSelection(candidate, today)) {
                                                selectedDays = candidate
                                                selectionError = false
                                            } else {
                                                selectionError = true
                                            }
                                        }
                                        .semantics { contentDescription = description },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        date.dayOfMonth.toString(),
                                        color = if (selected) onPeriodColor else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        stringResource(R.string.period_editor_body),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (initialDays.isEmpty() || suggestedEnd?.isAfter(today) == true) {
                    Text(
                        stringResource(R.string.period_prefill_hint, pluralStringResource(R.plurals.days_value, periodLength, periodLength)),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    suggestedEnd?.takeIf { it.isAfter(today) }?.let { end ->
                        Text(stringResource(R.string.period_prefill_end, end.format(dateFormat)),
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.WaterDrop, contentDescription = null, tint = periodColor)
                    Text(
                        pluralStringResource(
                            R.plurals.period_editor_selected,
                            selectedDays.size,
                            selectedDays.size,
                        ),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                if (selectionError || !PeriodActions.isValidSelection(selectedDays, today)) {
                    Text(
                        stringResource(R.string.period_editor_limit),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Spacer(Modifier.height(4.dp))
            }
            EditorSaveFeedback(saveFailed, busy, onRetryLoad)
            HorizontalDivider()
            FlowRow(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (selectedDays.isNotEmpty()) {
                    TextButton(onClick = {
                        if (!isBusy()) {
                            selectedDays = emptySet()
                            selectionError = false
                        }
                    }, enabled = editable) {
                        Text(stringResource(R.string.clear_period), color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = requestDismiss, enabled = !busy) { Text(stringResource(R.string.cancel)) }
                Button(
                    onClick = { onSave(selectedDays) },
                    enabled = editable && PeriodActions.isValidSelection(selectedDays, today),
                ) { Text(stringResource(R.string.save)) }
            }
        }
    }
    if (confirmDiscard) DiscardChangesDialog(
        onKeepEditing = { confirmDiscard = false },
        onDiscard = { confirmDiscard = false; onDismiss() },
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun DayLogSheet(
    day: LocalDate,
    initialField: DayField?,
    initial: DayLog?,
    showFertility: Boolean,
    mode: UiMode,
    usesContraception: Boolean,
    suggestedSymptoms: List<Symptom>,
    knownTags: List<String>,
    isBusy: () -> Boolean,
    saveFailed: Boolean,
    onRetryLoad: (() -> Unit)?,
    onDismiss: () -> Unit,
    onSave: (opened: DayLog, edited: DayLog) -> Unit,
) {
    val busy = isBusy()
    val editable = !busy && onRetryLoad == null
    fun edit(change: () -> Unit) { if (!isBusy() && onRetryLoad == null) change() }
    // The entry can change behind this sheet, for example from a notification. The draft keeps comparing with this start.
    val opened by rememberSaveable(day) { mutableStateOf(initial ?: DayLog(day)) }
    var flow by rememberSaveable(day) { mutableStateOf(initial?.flow?.takeIf { initial.bleeding } ?: Flow.UNKNOWN) }
    var spotting by rememberSaveable(day) { mutableStateOf(initial?.spotting == true) }
    var mood by rememberSaveable(day) { mutableStateOf(initial?.mood) }
    var symptoms by rememberSaveable(day) { mutableStateOf(initial?.symptoms.orEmpty()) }
    var note by rememberSaveable(day) { mutableStateOf(initial?.note.orEmpty()) }
    var showMore by rememberSaveable(day) { mutableStateOf(mode == UiMode.DETAILED || initialField?.extended == true) }
    var weight by rememberSaveable(day) { mutableStateOf(initial?.weightKg?.toString().orEmpty()) }
    var temperature by rememberSaveable(day) { mutableStateOf(initial?.temperatureC?.toString().orEmpty()) }
    var sleep by rememberSaveable(day) { mutableStateOf(initial?.sleepHours?.toString().orEmpty()) }
    var intimacy by rememberSaveable(day) { mutableStateOf(initial?.intimacy) }
    var cervicalMucus by rememberSaveable(day) { mutableStateOf(initial?.cervicalMucus) }
    var ovulationTest by rememberSaveable(day) { mutableStateOf(initial?.ovulationTest) }
    var pregnancyTest by rememberSaveable(day) { mutableStateOf(initial?.pregnancyTest) }
    var painLevel by rememberSaveable(day) { mutableStateOf(initial?.painLevel) }
    var energy by rememberSaveable(day) { mutableStateOf(initial?.energy) }
    var stress by rememberSaveable(day) { mutableStateOf(initial?.stress) }
    var activity by rememberSaveable(day) { mutableStateOf(initial?.activity) }
    var medication by rememberSaveable(day) { mutableStateOf(initial?.medication) }
    var contraception by rememberSaveable(day) { mutableStateOf(initial?.contraception) }
    var tags by rememberSaveable(day) { mutableStateOf(initial?.tags.orEmpty().toList()) }
    var newTag by rememberSaveable(day) { mutableStateOf("") }
    var confirmDelete by rememberSaveable(day) { mutableStateOf(false) }
    var confirmDiscard by rememberSaveable(day) { mutableStateOf(false) }
    val weightValue = parseDecimal(weight)
    val temperatureValue = parseDecimal(temperature)
    val sleepValue = parseDecimal(sleep)
    val weightValid = weight.isBlank() || weightValue != null && weightValue in DayLog.MIN_WEIGHT_KG..DayLog.MAX_WEIGHT_KG
    val temperatureValid = temperature.isBlank() || temperatureValue != null &&
        temperatureValue in DayLog.MIN_TEMPERATURE_C..DayLog.MAX_TEMPERATURE_C
    val sleepValid = sleep.isBlank() || sleepValue != null && sleepValue in 0.0..24.0
    val unconfirmedTag = DayLog.normalizedTag(newTag)
    val tagOverflow = tags.size >= DayLog.MAX_TAGS && unconfirmedTag != null && unconfirmedTag !in tags
    val measurementsValid = weightValid && temperatureValid && sleepValid
    val canSave = measurementsValid && !tagOverflow
    fun draftLog(): DayLog? {
        if (tagOverflow) return null
        val currentWeight = parseDecimal(weight)
        val currentTemperature = parseDecimal(temperature)
        val currentSleep = parseDecimal(sleep)
        if (weight.isNotBlank() && (currentWeight == null || currentWeight !in DayLog.MIN_WEIGHT_KG..DayLog.MAX_WEIGHT_KG) ||
            temperature.isNotBlank() && (currentTemperature == null || currentTemperature !in DayLog.MIN_TEMPERATURE_C..DayLog.MAX_TEMPERATURE_C) ||
            sleep.isNotBlank() && (currentSleep == null || currentSleep !in 0.0..24.0)) return null
        return DayLog(
            day = day,
            spotting = spotting,
            mood = mood,
            symptoms = symptoms,
            note = note.trim(),
            weightKg = currentWeight,
            temperatureC = currentTemperature,
            sleepHours = currentSleep,
            intimacy = intimacy,
            cervicalMucus = cervicalMucus,
            ovulationTest = ovulationTest,
            pregnancyTest = pregnancyTest,
            painLevel = painLevel,
            energy = energy,
            stress = stress,
            activity = activity,
            medication = medication,
            contraception = contraception,
            // A typed symptom counts even without tapping its Add button.
            tags = (tags + listOfNotNull(DayLog.normalizedTag(newTag))).take(DayLog.MAX_TAGS).toSet(),
            importedDetails = opened.importedDetails,
        ).preservePeriodFrom(opened, flow)
    }
    val saved = opened.copy(note = opened.note.trim())
    val requestDismiss: () -> Unit = {
        if (!isBusy()) {
            if (draftLog() != saved) confirmDiscard = true else onDismiss()
        }
    }
    val locale = currentLocale()
    val dateLabel = day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale))
    val showContraception = usesContraception || contraception != null
    val canEditContraception = showContraception && day <= LocalDate.now()
    val showFlow = opened.bleeding && initial?.bleeding == true
    val fields = editableDayFields(mode, showFertility, showFlow, canEditContraception)
    val scroll = rememberScrollState()
    var jumpTo by rememberSaveable(day) { mutableStateOf(initialField?.takeIf { it in fields }) }
    var targetOffset by remember(jumpTo) { mutableStateOf<Int?>(null) }
    // Measure only the requested field, after expanding any hidden rows. A restored draft keeps its scroll position.
    fun anchor(field: DayField): Modifier = if (jumpTo != field) Modifier else Modifier.onGloballyPositioned {
        targetOffset = it.positionInParent().y.roundToInt()
    }
    LaunchedEffect(targetOffset) {
        val offset = targetOffset ?: return@LaunchedEffect
        scroll.scrollTo(offset)
        jumpTo = null
    }
    val sheetState = rememberEditorSheetState({ draftLog() != saved }, isBusy) { confirmDiscard = true }
    val noteFocus = remember { FocusRequester() }
    var requestNoteFocus by rememberSaveable(day) { mutableStateOf(initialField == DayField.NOTE) }
    ModalBottomSheet(
        onDismissRequest = requestDismiss,
        sheetState = sheetState,
        dragHandle = null,
        sheetGesturesEnabled = false,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().imePadding(),
        ) {
            val focus = LocalFocusManager.current
            DayLogHeader(
                date = day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)),
                title = stringResource(if (initial?.hasCalendarMarker == true) R.string.edit_information else R.string.add_information),
                fields = fields,
                enabled = !busy,
                onJump = {
                    focus.clearFocus()
                    requestNoteFocus = it == DayField.NOTE
                    if (it.extended) showMore = true
                    jumpTo = it
                },
                onDismiss = requestDismiss,
            )
            HorizontalDivider()
            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(scroll)
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                if (showContraception) {
                    ChoiceRow(R.string.contraception_tracker, contraceptionStatusLabels, contraception,
                        icon = Icons.Outlined.Medication, enabled = editable && canEditContraception, modifier = anchor(DayField.CONTRACEPTION)) {
                        edit { contraception = it.takeUnless { contraception == it } }
                    }
                }
                if (showFlow) {
                    ChoiceRow(
                        modifier = anchor(DayField.FLOW),
                        label = R.string.flow,
                        choices = listOf(ChoiceOption(Flow.UNKNOWN, R.string.flow_unknown, Icons.Outlined.WaterDrop)) + flowLabels,
                        selected = flow,
                        icon = Icons.Outlined.WaterDrop,
                        enabled = editable,
                    ) { edit { flow = it } }
                }
                ChoiceRow(
                    modifier = anchor(DayField.MOOD),
                    label = R.string.mood,
                    choices = moodLabels,
                    selected = mood,
                    icon = Icons.Outlined.SentimentSatisfied,
                    enabled = editable,
                ) { edit { mood = if (mood == it) null else it } }
                SymptomChoices(
                    suggested = suggestedSymptoms,
                    original = opened.symptoms,
                    selected = symptoms,
                    expandedByDefault = mode == UiMode.DETAILED,
                    enabled = editable,
                    modifier = anchor(DayField.SYMPTOMS),
                ) { value ->
                    edit { symptoms = if (value in symptoms) symptoms - value else symptoms + value }
                }
                OwnSymptoms((knownTags + tags).distinct(), tags, newTag, editable,
                    modifier = anchor(DayField.TAGS),
                    onTextChange = { edit { if (it.length <= DayLog.MAX_TAG_LENGTH) newTag = it } },
                    onToggle = { tag -> edit { tags = if (tag in tags) tags - tag else (tags + tag).take(DayLog.MAX_TAGS) } },
                    onAdd = { edit {
                        if (!tagOverflow) unconfirmedTag?.let { tags = (tags + it).distinct(); newTag = "" }
                    } })
                if (requestNoteFocus && sheetState.currentValue == SheetValue.Expanded && editable) {
                    LaunchedEffect(noteFocus) {
                        noteFocus.requestFocus()
                        requestNoteFocus = false
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { edit { if (it.length <= DayLog.MAX_NOTE_LENGTH) note = it } },
                    enabled = editable,
                    label = { Text(stringResource(R.string.note)) },
                    placeholder = { Text(stringResource(R.string.note_hint)) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Notes, contentDescription = null) },
                    modifier = anchor(DayField.NOTE).fillMaxWidth().focusRequester(noteFocus),
                    minLines = 2,
                )
                if (mode != UiMode.SIMPLE) TextButton(
                    onClick = { showMore = !showMore },
                    enabled = !showMore || measurementsValid,
                ) {
                    Icon(Icons.Outlined.Tune, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(if (showMore) R.string.fewer_details else R.string.more_details))
                }
                if (showMore && mode != UiMode.SIMPLE) {
                    SwitchRow(R.string.spotting, spotting, Icons.Outlined.WaterDrop, enabled = editable,
                        modifier = anchor(DayField.SPOTTING)) { edit { spotting = it } }
                    if (showFertility) {
                        SectionLabel(Icons.Outlined.Spa, R.string.fertility_signs)
                        ChoiceRow(
                            modifier = anchor(DayField.MUCUS),
                            label = R.string.cervical_mucus,
                            choices = cervicalMucusLabels,
                            selected = cervicalMucus,
                            icon = Icons.Outlined.WaterDrop,
                            enabled = editable,
                        ) { edit { cervicalMucus = it.takeUnless { cervicalMucus == it } } }
                        ChoiceRow(
                            modifier = anchor(DayField.OVULATION),
                            label = R.string.ovulation_test,
                            choices = testResultLabels,
                            selected = ovulationTest,
                            icon = Icons.Outlined.WbSunny,
                            enabled = editable,
                        ) { edit { ovulationTest = it.takeUnless { ovulationTest == it } } }
                        ChoiceRow(
                            modifier = anchor(DayField.PREGNANCY),
                            label = R.string.pregnancy_test,
                            choices = testResultLabels,
                            selected = pregnancyTest,
                            icon = Icons.Outlined.PregnantWoman,
                            enabled = editable,
                        ) { edit { pregnancyTest = it.takeUnless { pregnancyTest == it } } }
                    }
                    SectionLabel(Icons.Outlined.MonitorHeart, R.string.wellbeing_trackers)
                    PainRow(painLevel, enabled = editable, modifier = anchor(DayField.PAIN)) { edit { painLevel = it } }
                    ChoiceRow(
                        modifier = anchor(DayField.ENERGY),
                        label = R.string.energy,
                        choices = wellbeingLevelLabels,
                        selected = energy,
                        icon = Icons.Outlined.Bolt,
                        enabled = editable,
                    ) { edit { energy = it.takeUnless { energy == it } } }
                    ChoiceRow(
                        modifier = anchor(DayField.STRESS),
                        label = R.string.stress,
                        choices = wellbeingLevelLabels,
                        selected = stress,
                        icon = Icons.Outlined.Psychology,
                        enabled = editable,
                    ) { edit { stress = it.takeUnless { stress == it } } }
                    ChoiceRow(
                        modifier = anchor(DayField.ACTIVITY),
                        label = R.string.activity,
                        choices = activityLevelLabels,
                        selected = activity,
                        icon = Icons.AutoMirrored.Outlined.DirectionsWalk,
                        enabled = editable,
                    ) { edit { activity = it.takeUnless { activity == it } } }
                    ChoiceRow(
                        modifier = anchor(DayField.MEDICATION),
                        label = R.string.medication,
                        choices = medicationStatusLabels,
                        selected = medication,
                        icon = Icons.Outlined.Medication,
                        enabled = editable,
                    ) { edit { medication = it.takeUnless { medication == it } } }
                    MeasurementField(weight, { edit { weight = it } }, DayField.WEIGHT, weightValid, editable, anchor(DayField.WEIGHT))
                    MeasurementField(temperature, { edit { temperature = it } }, DayField.TEMPERATURE, temperatureValid, editable, anchor(DayField.TEMPERATURE))
                    MeasurementField(sleep, { edit { sleep = it } }, DayField.SLEEP, sleepValid, editable, anchor(DayField.SLEEP))
                    SectionLabel(Icons.Outlined.Favorite, R.string.intimacy, modifier = anchor(DayField.INTIMACY))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ChoiceOption(Intimacy.SEX, R.string.intimacy_sex, Icons.Outlined.Favorite),
                            ChoiceOption(Intimacy.PROTECTED, R.string.intimacy_protected, Icons.Outlined.Shield),
                        ).forEach { choice ->
                            FilterChip(
                                selected = intimacy == choice.value,
                                enabled = editable,
                                onClick = { edit { intimacy = choice.value.takeUnless { intimacy == choice.value } } },
                                label = { Text(stringResource(choice.label)) },
                                leadingIcon = {
                                    Icon(requireNotNull(choice.icon), contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                            )
                        }
                    }
                    initial?.importedDetails?.takeIf(String::isNotBlank)?.let { imported ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SectionLabel(Icons.Outlined.ImportExport, R.string.imported_details)
                            Text(imported, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            EditorSaveFeedback(saveFailed, busy, onRetryLoad)
            HorizontalDivider()
            FlowRow(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (initial?.hasCalendarMarker == true) {
                    TextButton(onClick = { if (!isBusy()) confirmDelete = true }, enabled = editable) {
                        Text(stringResource(R.string.delete_information))
                    }
                }
                TextButton(onClick = requestDismiss, enabled = !busy) { Text(stringResource(R.string.cancel)) }
                Button(onClick = { draftLog()?.let { onSave(opened, it) } }, enabled = canSave && editable) { Text(stringResource(R.string.save)) }
            }
        }
    }
    if (confirmDelete) DeleteInformationDialog(
        dateLabel = dateLabel,
        onCancel = { confirmDelete = false },
        onConfirm = { confirmDelete = false; 
            // Delete what is stored now, including values that arrived after this sheet opened.
            (initial ?: opened).let { onSave(it, DayLog(day).preservePeriodFrom(it)) }
        },
    )
    if (confirmDiscard) DiscardChangesDialog(
        onKeepEditing = { confirmDiscard = false },
        onDiscard = { confirmDiscard = false; onDismiss() },
    )
}

@Composable
private fun SymptomChoices(
    suggested: List<Symptom>,
    original: Set<Symptom>,
    selected: Set<Symptom>,
    expandedByDefault: Boolean,
    enabled: Boolean,
    modifier: Modifier,
    onToggle: (Symptom) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(expandedByDefault) }
    // Keep an original choice in place after deselection so the same tap can undo it.
    val compact = symptomLabels.filter { it.value in suggested || it.value in selected || it.value in original }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            SectionLabel(Icons.Outlined.MonitorHeart, R.string.symptoms)
            if (compact.size < symptomLabels.size) TextButton(onClick = { expanded = !expanded }) {
                Text(stringResource(if (expanded) R.string.quick_show_less else R.string.quick_show_all))
                Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null)
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            (if (expanded) symptomLabels else compact).forEach { choice ->
                FilterChip(
                    selected = choice.value in selected,
                    enabled = enabled,
                    onClick = { onToggle(choice.value) },
                    label = { Text(stringResource(choice.label)) },
                    leadingIcon = choice.icon?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(18.dp)) } },
                )
            }
        }
    }
}

@Composable
private fun OwnSymptoms(
    offered: List<String>,
    selected: List<String>,
    text: String,
    enabled: Boolean,
    modifier: Modifier,
    onTextChange: (String) -> Unit,
    onToggle: (String) -> Unit,
    onAdd: () -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (offered.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            offered.forEach { tag ->
                FilterChip(selected = tag in selected, enabled = enabled && (tag in selected || selected.size < DayLog.MAX_TAGS), onClick = { onToggle(tag) }, label = { Text(tag) })
            }
        }
        if (selected.size == DayLog.MAX_TAGS) Text(stringResource(R.string.quick_symptom_limit),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            enabled = enabled && (selected.size < DayLog.MAX_TAGS || text.isNotEmpty()),
            label = { Text(stringResource(R.string.own_symptom_add)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onAdd() }),
            trailingIcon = {
                IconButton(onClick = onAdd, enabled = enabled && selected.size < DayLog.MAX_TAGS && DayLog.normalizedTag(text) != null) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.own_symptom_confirm))
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PainRow(value: Int?, enabled: Boolean, modifier: Modifier, onChange: (Int?) -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(Icons.Outlined.Healing, R.string.pain_level)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            (0..10).forEach { level ->
                FilterChip(
                    selected = value == level,
                    enabled = enabled,
                    onClick = { onChange(level.takeUnless { value == level }) },
                    label = { Text(level.toString()) },
                )
            }
        }
    }
}

@Composable
private fun MeasurementField(
    value: String,
    onValueChange: (String) -> Unit,
    field: DayField,
    valid: Boolean,
    enabled: Boolean,
    modifier: Modifier,
) {
    OutlinedTextField(
        value = value,
        enabled = enabled,
        onValueChange = { input -> if (input.length <= 8) onValueChange(input.filter { it.isDigit() || it == '.' || it == ',' }) },
        label = { Text(stringResource(field.label)) },
        leadingIcon = { Icon(field.icon, contentDescription = null) },
        supportingText = if (valid) null else {{ Text(stringResource(R.string.invalid_measurement)) }},
        isError = !valid,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier.fillMaxWidth(),
    )
}
