package com.majkeylab.seliacycles

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

@Composable
internal fun CalendarScreen(
    state: AppState,
    tracks: CalendarTracks,
    targetDay: LocalDate?,
    onTargetConsumed: () -> Unit,
    onDayFocused: (LocalDate) -> Unit,
    onEdit: (LocalDate) -> Unit,
    onEditPeriod: (LocalDate) -> Unit,
) {
    val currentPage = CalendarPaging.pageFor(YearMonth.from(state.referenceDate))
    val pagerState = rememberPagerState(initialPage = currentPage, pageCount = { CalendarPaging.pageCount })
    val scope = rememberCoroutineScope()
    var overviewPage by rememberSaveable { mutableStateOf<Int?>(null) }
    var focusedDay by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var showFilters by remember { mutableStateOf(false) }
    var choosingDate by rememberSaveable { mutableStateOf(false) }
    var filterSlots by rememberSaveable { mutableStateOf(emptyMap<TrackerFilter, Int>()) }
    var showOriginalForecasts by rememberSaveable { mutableStateOf(false) }
    val availableFilters = state.content.trackerFilters
    val shownTracks = if (!showOriginalForecasts) tracks else remember(state.content, state.showFertility) {
        CalendarTracks(state.content, state.showFertility, showOriginalForecasts = true)
    }
    val style = CalendarDayStyle.remember(state)
    LaunchedEffect(availableFilters) {
        filterSlots = filterSlots.filterKeys { it in availableFilters }
    }
    LaunchedEffect(pagerState.currentPage, focusedDay, state.referenceDate) {
        onDayFocused(CalendarPaging.pickerDate(pagerState.currentPage, focusedDay, state.referenceDate))
    }
    LaunchedEffect(targetDay) {
        targetDay?.takeIf { it in DayLog.MIN_DATE..DayLog.MAX_DATE }?.let { day ->
            pagerState.scrollToPage(CalendarPaging.pageFor(YearMonth.from(day)))
            focusedDay = day
            overviewPage = null
            onTargetConsumed()
        }
    }
    Column(Modifier.fillMaxSize()) {
        MonthHeader(
            page = pagerState.currentPage,
            isCurrentMonth = pagerState.currentPage == currentPage,
            filterCount = filterSlots.size,
            filtersEnabled = availableFilters.isNotEmpty(),
            onStep = { step -> scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + step) } },
            onToday = {
                focusedDay = state.referenceDate
                scope.launch { pagerState.scrollToPage(currentPage) }
            },
            onChooseDate = { choosingDate = true },
            onFilter = { showFilters = true },
        )
        HorizontalPager(
            state = pagerState,
            key = { it },
            modifier = Modifier.weight(1f),
        ) { page ->
            CalendarMonthPage(
                state = state,
                shownMonth = CalendarPaging.monthFor(page),
                focusedDay = CalendarPaging.pickerDate(page, focusedDay, state.referenceDate),
                overviewExpanded = overviewPage == page,
                onToggleOverview = { overviewPage = if (overviewPage == page) null else page },
                tracks = shownTracks,
                style = style,
                filterSlots = filterSlots,
                onRemoveFilter = { filterSlots = filterSlots - it },
                showOriginalForecasts = showOriginalForecasts,
                onOriginalForecastsChange = { showOriginalForecasts = it },
                onEditPeriod = onEditPeriod,
                onDayClick = { day ->
                    focusedDay = day
                    val targetPage = CalendarPaging.pageFor(YearMonth.from(day))
                    if (targetPage == page) {
                        onEdit(day)
                    } else {
                        scope.launch {
                            pagerState.scrollToPage(targetPage)
                            onEdit(day)
                        }
                    }
                },
            )
        }
    }
    if (choosingDate) DayPickerDialog(
        initial = CalendarPaging.pickerDate(pagerState.currentPage, focusedDay, state.referenceDate),
        allowed = DayLog.MIN_DATE..DayLog.MAX_DATE,
        onDismiss = { choosingDate = false },
        onPick = { day ->
            choosingDate = false
            focusedDay = day
            scope.launch { pagerState.scrollToPage(CalendarPaging.pageFor(YearMonth.from(day))) }
        },
    )
    if (showFilters) TrackerFilterSheet(
        available = availableFilters,
        selected = filterSlots.keys,
        onSelectedChange = { filterSlots = TrackerFilter.assignSlots(filterSlots, it) },
        onDismiss = { showFilters = false },
    )
}

@Composable
private fun MonthHeader(
    page: Int,
    isCurrentMonth: Boolean,
    filterCount: Int,
    filtersEnabled: Boolean,
    onStep: (Int) -> Unit,
    onToday: () -> Unit,
    onChooseDate: () -> Unit,
    onFilter: () -> Unit,
) {
    val locale = currentLocale()
    val month = remember(page, locale) {
        CalendarPaging.monthFor(page).format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)).replaceFirstChar { it.titlecase(locale) }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onStep(-1) }, enabled = page > 0) {
            Icon(Icons.Outlined.ChevronLeft, contentDescription = stringResource(R.string.previous_month))
        }
        TextButton(onClick = onChooseDate, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) {
            // Long month names shrink instead of moving the grid below.
            Text(month, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = MaterialTheme.typography.titleLarge.fontSize),
                modifier = Modifier.weight(1f, fill = false))
            Icon(Icons.Default.ArrowDropDown, contentDescription = stringResource(R.string.calendar_choose_date), Modifier.size(20.dp))
        }
        IconButton(onClick = { onStep(1) }, enabled = page < CalendarPaging.pageCount - 1) {
            Icon(Icons.Outlined.ChevronRight, contentDescription = stringResource(R.string.next_month))
        }
        IconButton(onClick = onToday, enabled = !isCurrentMonth) {
            Icon(Icons.Outlined.Today, contentDescription = stringResource(R.string.back_to_today))
        }
        BadgedBox(badge = { if (filterCount > 0) Badge { Text(filterCount.toString()) } }) {
            IconButton(onClick = onFilter, enabled = filtersEnabled) {
                Icon(Icons.Outlined.FilterAlt, contentDescription = stringResource(R.string.calendar_filter))
            }
        }
    }
}

/** The system-style date picker, limited to [allowed]. */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun DayPickerDialog(initial: LocalDate, allowed: ClosedRange<LocalDate>, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = initial.toEpochDay() * MILLIS_PER_DAY,
        yearRange = allowed.start.year..allowed.endInclusive.year,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = LocalDate.ofEpochDay(Math.floorDiv(utcTimeMillis, MILLIS_PER_DAY)) in allowed
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { picker.selectedDateMillis?.let { onPick(LocalDate.ofEpochDay(Math.floorDiv(it, MILLIS_PER_DAY))) } },
                enabled = picker.selectedDateMillis != null,
            ) { Text(stringResource(R.string.choose_date_confirm)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    ) { DatePicker(picker) }
}

private const val MILLIS_PER_DAY = 86_400_000L

@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun TrackerFilterSheet(
    available: List<TrackerFilter>,
    selected: Set<TrackerFilter>,
    onSelectedChange: (Set<TrackerFilter>) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = null,
        sheetGesturesEnabled = false,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetHeader(R.string.calendar_filter, onDismiss)
            Text(stringResource(R.string.calendar_filter_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                stringResource(R.string.calendar_filter_count, selected.size, TrackerFilter.MAX_SELECTED),
                style = MaterialTheme.typography.labelLarge,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                available.forEach { filter ->
                    FilterChip(
                        selected = filter in selected,
                        enabled = filter in selected || selected.size < TrackerFilter.MAX_SELECTED,
                        onClick = { onSelectedChange(TrackerFilter.toggleSelection(selected, filter)) },
                        label = { Text(stringResource(trackerFilterLabel(filter))) },
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                TextButton(onClick = { onSelectedChange(emptySet()) }, enabled = selected.isNotEmpty()) {
                    Text(stringResource(R.string.calendar_filter_clear))
                }
                Button(onClick = onDismiss) { Text(stringResource(R.string.close)) }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun CalendarMonthPage(
    state: AppState,
    shownMonth: YearMonth,
    focusedDay: LocalDate,
    overviewExpanded: Boolean,
    onToggleOverview: () -> Unit,
    tracks: CalendarTracks,
    style: CalendarDayStyle,
    filterSlots: Map<TrackerFilter, Int>,
    onRemoveFilter: (TrackerFilter) -> Unit,
    showOriginalForecasts: Boolean,
    onOriginalForecastsChange: (Boolean) -> Unit,
    onDayClick: (LocalDate) -> Unit,
    onEditPeriod: (LocalDate) -> Unit,
) {
    val today = state.referenceDate
    val firstDay = state.backup.settings.firstDayOfWeek
    val days = remember(shownMonth, firstDay) { CalendarPaging.gridDays(shownMonth, firstDay) }
    val possibleFertile = remember(days, state.content, state.activeProfile.mode) {
        if (state.activeProfile.mode != UiMode.DETAILED || !state.showFertility) emptySet()
        else DailyFertility.forDates(days, state.content.model).filterValues { it == DailyFertilityLevel.POSSIBLE }.keys
    }
    var legendExpanded by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val marks = filterSlots.map { (filter, slot) ->
        val color = when (slot) {
            0 -> style.entry
            1 -> scheme.tertiary
            else -> scheme.onSurface
        }
        CalendarFilterMark(filter, slot, stringResource(trackerFilterLabel(filter)), color.readableOn(scheme.background))
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
    ) {
        WeekdayHeader(days)
        days.chunked(7).forEach { week ->
            CalendarWeek(week, state, tracks, style, focusedDay, onDayClick, shownMonth, possibleFertile, marks)
        }
        if (marks.isNotEmpty()) {
            val removeFilter = stringResource(R.string.remove_filter)
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                marks.forEach { mark ->
                    val count = remember(state.content, shownMonth, mark.filter) {
                        journalCount(state.logsByDay, shownMonth, setOf(mark.filter))
                    }
                    val daysLabel = pluralStringResource(R.plurals.days_value, count, count)
                    OutlinedButton(
                        onClick = { onRemoveFilter(mark.filter) },
                        modifier = Modifier.semantics { onClick(label = removeFilter, action = null) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Canvas(Modifier.size(14.dp)) { drawFilterMark(mark, center, 10.dp.toPx()) }
                        Text("${mark.label} · $daysLabel", Modifier.weight(1f, fill = false).padding(horizontal = 4.dp),
                            style = MaterialTheme.typography.labelMedium, color = scheme.onSurface)
                        Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        Button(
            onClick = {
                onEditPeriod(minOf(focusedDay, today))
            },
            enabled = !state.busy && shownMonth <= YearMonth.from(today),
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).heightIn(min = 56.dp),
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.calendar_add_period))
        }
        JournalButton(state, onDayClick, shownMonth, filterSlots.keys.toSet())
        TextButton(
            onClick = { legendExpanded = !legendExpanded },
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            Text(stringResource(if (legendExpanded) R.string.legend_less else R.string.legend_more))
            Spacer(Modifier.width(4.dp))
            Icon(if (legendExpanded) Icons.Outlined.Remove else Icons.Default.Add, contentDescription = null)
        }
        if (legendExpanded) {
            Column(Modifier.padding(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SwitchRow(R.string.month_saved_prediction, showOriginalForecasts, Icons.Outlined.History,
                    onChange = onOriginalForecastsChange)
                LegendItem(
                    style.period,
                    stringResource(R.string.recorded_legend),
                    stringResource(R.string.recorded_legend_detail),
                )
                if (state.backup.logs.any(DayLog::automaticBleeding)) LegendItem(
                    style.period,
                    stringResource(R.string.automatic_period),
                    stringResource(R.string.automatic_period_body),
                )
                LegendItem(
                    calendarPredictedPeriodColor(style.period),
                    stringResource(R.string.predicted_legend),
                    stringResource(R.string.predicted_legend_detail),
                )
                if (state.showFertility) {
                    LegendItem(
                        style.fertile,
                        stringResource(R.string.fertile_legend),
                        stringResource(R.string.fertile_legend_detail),
                    )
                    LegendItem(
                        style.ovulation,
                        stringResource(R.string.ovulation_legend),
                        stringResource(R.string.ovulation_legend_detail),
                    )
                    if (state.activeProfile.mode == UiMode.DETAILED) LegendItem(
                        style.possible,
                        stringResource(R.string.fertility_possible),
                        stringResource(R.string.fertility_uncertainty_warning),
                    )
                }
                if (marks.isEmpty()) LegendItem(
                    style.entry,
                    stringResource(R.string.calendar_note_marker),
                    stringResource(R.string.calendar_note_marker_detail),
                    underlineMarker = true,
                )
            }
        }
        TextButton(onClick = onToggleOverview, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Icon(Icons.Outlined.Insights, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.month_overview))
            Spacer(Modifier.width(4.dp))
            Icon(
                if (overviewExpanded) Icons.Outlined.Remove else Icons.Default.Add,
                contentDescription = null,
            )
        }
        if (overviewExpanded) MonthOverview(state, shownMonth, currentLocale(), onDayClick)
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun LegendItem(
    background: Color,
    label: String,
    description: String?,
    modifier: Modifier = Modifier,
    underlineMarker: Boolean = false,
) {
    Row(modifier, verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val markerModifier = if (underlineMarker) {
            Modifier.padding(top = 9.dp).width(18.dp).height(3.dp)
        } else {
            Modifier.padding(top = 3.dp).size(18.dp)
        }
        Box(
            markerModifier.clip(CircleShape).background(background),
        )
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            description?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
