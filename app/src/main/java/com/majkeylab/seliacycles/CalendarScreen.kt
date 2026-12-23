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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import kotlinx.coroutines.launch

@Composable
internal fun CalendarScreen(
    state: AppState,
    targetDay: LocalDate?,
    onTargetConsumed: () -> Unit,
    onEdit: (LocalDate) -> Unit,
    onEditPeriod: (LocalDate) -> Unit,
) {
    val pagerState = rememberPagerState(
        initialPage = CalendarPaging.pageFor(YearMonth.now()),
        pageCount = { CalendarPaging.pageCount },
    )
    val scope = rememberCoroutineScope()
    var overviewPage by rememberSaveable { mutableStateOf<Int?>(null) }
    var focusedDay by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var showFilters by remember { mutableStateOf(false) }
    var selectedFilters by rememberSaveable { mutableStateOf(emptySet<TrackerFilter>()) }
    var showOriginalForecasts by rememberSaveable { mutableStateOf(false) }
    val availableFilters = remember(state.backup.logs) { TrackerFilter.availableFilters(state.backup.logs) }
    val tracks = remember(state.content, state.showFertility, showOriginalForecasts) {
        CalendarTracks(state.content, state.showFertility, showOriginalForecasts)
    }
    val tracksFor: (LocalDate) -> CalendarDayTracks = tracks::forDay
    val periodColor = calendarPeriodColor(LocalAppPalette.current, state.backup.settings.customPalette,
        MaterialTheme.colorScheme.background)
    val onPeriodColor = periodColor.contrastColor()
    val entryColor = calendarEntryRgb(LocalAppPalette.current, state.backup.settings.customPalette).color()
        .readableOn(MaterialTheme.colorScheme.surface)
    LaunchedEffect(availableFilters) {
        selectedFilters = selectedFilters.intersect(availableFilters.toSet())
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
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.calendar_heading),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Box {
                IconButton(onClick = { showFilters = true }, enabled = availableFilters.isNotEmpty()) {
                    Icon(Icons.Outlined.FilterAlt, contentDescription = stringResource(R.string.calendar_filter))
                }
                if (selectedFilters.isNotEmpty()) {
                    Box(
                        Modifier.align(Alignment.TopEnd).size(18.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            selectedFilters.size.toString(),
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
        HorizontalPager(
            state = pagerState,
            key = { it },
            modifier = Modifier.weight(1f),
        ) { page ->
            CalendarMonthPage(
                state = state,
                shownMonth = CalendarPaging.monthFor(page),
                focusedDay = focusedDay,
                overviewExpanded = overviewPage == page,
                onToggleOverview = { overviewPage = if (overviewPage == page) null else page },
                onPrevious = { scope.launch { pagerState.animateScrollToPage(page - 1) } },
                onNext = { scope.launch { pagerState.animateScrollToPage(page + 1) } },
                previousEnabled = page > 0,
                nextEnabled = page < CalendarPaging.pageCount - 1,
                tracksFor = tracksFor,
                selectedFilters = selectedFilters,
                periodColor = periodColor,
                onPeriodColor = onPeriodColor,
                entryColor = entryColor,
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
    if (showFilters) TrackerFilterSheet(
        available = availableFilters,
        selected = selectedFilters,
        onSelectedChange = { selectedFilters = it },
        onDismiss = { showFilters = false },
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun TrackerFilterSheet(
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
    focusedDay: LocalDate?,
    overviewExpanded: Boolean,
    onToggleOverview: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    previousEnabled: Boolean,
    nextEnabled: Boolean,
    tracksFor: (LocalDate) -> CalendarDayTracks,
    selectedFilters: Set<TrackerFilter>,
    periodColor: Color,
    onPeriodColor: Color,
    entryColor: Color,
    showOriginalForecasts: Boolean,
    onOriginalForecastsChange: (Boolean) -> Unit,
    onDayClick: (LocalDate) -> Unit,
    onEditPeriod: (LocalDate) -> Unit,
) {
    val locale = currentLocale()
    val longDateFormat = remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)
    }
    val today = LocalDate.now()
    val firstDay = state.backup.settings.firstDayOfWeek
    val weekdays = if (firstDay == DayOfWeek.MONDAY) {
        DayOfWeek.entries
    } else {
        listOf(DayOfWeek.SUNDAY) + DayOfWeek.entries.dropLast(1)
    }
    val days = remember(shownMonth, firstDay) { CalendarPaging.gridDays(shownMonth, firstDay) }
    val descriptions = remember(days, longDateFormat) { days.associateWith { it.format(longDateFormat) } }
    val dailyFertility = remember(shownMonth, firstDay, state.content, state.activeProfile.mode) {
        if (state.activeProfile.mode == UiMode.DETAILED && state.showFertility) {
            DailyFertility.forDates(days, state.backup, state.prediction, state.periodEstimates, state.referenceDate)
        } else emptyMap()
    }
    var legendExpanded by remember { mutableStateOf(false) }
    val previousMonthLabel = stringResource(R.string.previous_month)
    val nextMonthLabel = stringResource(R.string.next_month)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevious, enabled = previousEnabled) {
                Icon(Icons.Outlined.ChevronLeft, contentDescription = previousMonthLabel)
            }
            Text(
                shownMonth.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
                    .replaceFirstChar { it.titlecase(locale) },
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleLarge,
            )
            IconButton(onClick = onNext, enabled = nextEnabled) {
                Icon(Icons.Outlined.ChevronRight, contentDescription = nextMonthLabel)
            }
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
                week.forEachIndexed { column, day ->
                    val tracks = tracksFor(day)
                    CalendarDay(
                        day = day,
                        dateDescription = descriptions.getValue(day),
                        isToday = day == today,
                        tracks = tracks,
                        automaticPeriod = state.logsByDay[day]?.automaticBleeding == true,
                        possibleFertile = dailyFertility[day] == DailyFertilityLevel.POSSIBLE,
                        selected = focusedDay == day,
                        hasDetails = state.logsByDay[day]?.let { log ->
                            if (selectedFilters.isEmpty()) log.hasCalendarMarker else {
                                TrackerFilter.matchesAny(selectedFilters, log)
                            }
                        } == true,
                        inShownMonth = YearMonth.from(day) == shownMonth,
                        periodConnectPrevious = column > 0 && tracks.period != CalendarPeriodLayer.NONE &&
                            tracks.period == tracksFor(day.minusDays(1)).period,
                        periodConnectNext = column < 6 && tracks.period != CalendarPeriodLayer.NONE &&
                            tracks.period == tracksFor(day.plusDays(1)).period,
                        fertileConnectPrevious = column > 0 &&
                            (tracks.fertile || dailyFertility[day] == DailyFertilityLevel.POSSIBLE) &&
                            (tracksFor(day.minusDays(1)).fertile || dailyFertility[day.minusDays(1)] == DailyFertilityLevel.POSSIBLE),
                        fertileConnectNext = column < 6 &&
                            (tracks.fertile || dailyFertility[day] == DailyFertilityLevel.POSSIBLE) &&
                            (tracksFor(day.plusDays(1)).fertile || dailyFertility[day.plusDays(1)] == DailyFertilityLevel.POSSIBLE),
                        periodColor = periodColor,
                        onPeriodColor = onPeriodColor,
                        entryColor = entryColor,
                        onClick = { onDayClick(day) },
                        enabled = day in DayLog.MIN_DATE..DayLog.MAX_DATE,
                        modifier = Modifier.weight(1f).height(56.dp),
                    )
                }
            }
        }
        Button(
            onClick = {
                onEditPeriod(focusedDay?.takeIf { YearMonth.from(it) == shownMonth && !it.isAfter(today) }
                    ?: if (shownMonth == YearMonth.from(today)) today else shownMonth.atDay(1))
            },
            enabled = !state.busy && shownMonth <= YearMonth.from(today),
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).heightIn(min = 56.dp),
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.calendar_add_period))
        }
        TextButton(
            onClick = { legendExpanded = !legendExpanded },
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp),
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
                    periodColor,
                    stringResource(R.string.recorded_legend),
                    stringResource(R.string.recorded_legend_detail),
                )
                if (state.backup.logs.any(DayLog::automaticBleeding)) LegendItem(
                    periodColor,
                    stringResource(R.string.automatic_period),
                    stringResource(R.string.automatic_period_body),
                )
                LegendItem(
                    calendarPredictedPeriodColor(periodColor),
                    stringResource(R.string.predicted_legend),
                    stringResource(R.string.predicted_legend_detail),
                )
                if (state.showFertility) {
                    LegendItem(
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.20f),
                        stringResource(R.string.fertile_legend),
                        stringResource(R.string.fertile_legend_detail),
                    )
                    LegendItem(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
                        stringResource(R.string.ovulation_legend),
                        stringResource(R.string.ovulation_legend_detail),
                    )
                    if (state.activeProfile.mode == UiMode.DETAILED) LegendItem(
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.08f),
                        stringResource(R.string.fertility_possible),
                        stringResource(R.string.fertility_uncertainty_warning),
                    )
                }
                LegendItem(
                    entryColor,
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
        if (overviewExpanded) MonthOverview(state, shownMonth, locale, onDayClick)
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun CalendarDay(
    day: LocalDate,
    dateDescription: String,
    isToday: Boolean,
    tracks: CalendarDayTracks,
    automaticPeriod: Boolean,
    possibleFertile: Boolean,
    selected: Boolean,
    hasDetails: Boolean,
    inShownMonth: Boolean,
    periodConnectPrevious: Boolean,
    periodConnectNext: Boolean,
    fertileConnectPrevious: Boolean,
    fertileConnectNext: Boolean,
    periodColor: Color,
    onPeriodColor: Color,
    entryColor: Color,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier,
) {
    val predictedPeriodColor = calendarPredictedPeriodColor(periodColor)
    val surface = MaterialTheme.colorScheme.background
    val fertileBackground = when {
        tracks.fertile -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.20f)
        possibleFertile -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.08f)
        else -> Color.Transparent
    }
    val ovulationColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
    val periodBackground = when (tracks.period) {
        CalendarPeriodLayer.RECORDED -> periodColor
        CalendarPeriodLayer.PREDICTED -> predictedPeriodColor
        CalendarPeriodLayer.NONE -> Color.Transparent
    }
    val dayBackground = (if (tracks.ovulation) ovulationColor else Color.Transparent)
        .compositeOver(periodBackground).compositeOver(fertileBackground).compositeOver(surface)
    val foreground = when (tracks.period) {
        CalendarPeriodLayer.RECORDED -> onPeriodColor
        CalendarPeriodLayer.PREDICTED, CalendarPeriodLayer.NONE -> MaterialTheme.colorScheme.onSurface
    }.let {
        if (!inShownMonth && tracks.period == CalendarPeriodLayer.NONE) MaterialTheme.colorScheme.onSurfaceVariant else it
    }.readableOn(dayBackground)
    val periodShape = RoundedCornerShape(
        topStartPercent = if (periodConnectPrevious) 0 else 50,
        bottomStartPercent = if (periodConnectPrevious) 0 else 50,
        topEndPercent = if (periodConnectNext) 0 else 50,
        bottomEndPercent = if (periodConnectNext) 0 else 50,
    )
    val fertileShape = RoundedCornerShape(
        topStartPercent = if (fertileConnectPrevious) 0 else 50,
        bottomStartPercent = if (fertileConnectPrevious) 0 else 50,
        topEndPercent = if (fertileConnectNext) 0 else 50,
        bottomEndPercent = if (fertileConnectNext) 0 else 50,
    )
    val labels = buildList {
        if (isToday) add(stringResource(R.string.today_heading))
        if (selected) add(stringResource(R.string.calendar_selected))
        when (tracks.period) {
            CalendarPeriodLayer.RECORDED -> add(stringResource(if (automaticPeriod) R.string.automatic_period else R.string.recorded_legend))
            CalendarPeriodLayer.PREDICTED -> add(stringResource(R.string.predicted_legend))
            CalendarPeriodLayer.NONE -> Unit
        }
        if (tracks.predictedOverlap) add(stringResource(R.string.predicted_legend))
        if (tracks.fertile) add(stringResource(R.string.fertile_legend))
        if (possibleFertile) add(stringResource(R.string.fertility_possible))
        if (tracks.ovulation) add(stringResource(R.string.ovulation_legend))
        if (hasDetails) add(stringResource(R.string.recorded_values))
    }
    val description = (listOf(dateDescription) + labels).joinToString(", ")
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        if (tracks.fertile || possibleFertile) Box(
            Modifier.fillMaxWidth().height(42.dp).padding(
                start = if (fertileConnectPrevious) 0.dp else 3.dp,
                end = if (fertileConnectNext) 0.dp else 3.dp,
            ).clip(fertileShape).background(fertileBackground),
        )
        if (tracks.period != CalendarPeriodLayer.NONE) Box(
            Modifier.fillMaxWidth().height(32.dp).padding(
                start = if (periodConnectPrevious) 0.dp else 3.dp,
                end = if (periodConnectNext) 0.dp else 3.dp,
            ).clip(periodShape).background(periodBackground),
        )
        Box(
            Modifier.size(36.dp).clip(CircleShape)
                .then(if (tracks.ovulation) Modifier.background(ovulationColor) else Modifier)
                .then(if (isToday) {
                    Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                } else if (selected) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                } else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                day.dayOfMonth.toString(),
                modifier = Modifier.clearAndSetSemantics { },
                color = foreground,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (hasDetails) Box(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp).width(18.dp).height(3.dp).clip(CircleShape)
                .background(entryColor.readableOn(fertileBackground.compositeOver(surface))),
        )
        Box(
            Modifier.size(48.dp).clip(CircleShape).clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = description },
        )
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
