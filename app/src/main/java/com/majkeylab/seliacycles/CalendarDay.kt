package com.majkeylab.seliacycles

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle

private data class CalendarDayLook(val tracks: CalendarDayTracks, val possibleFertile: Boolean, val inMonth: Boolean)

internal data class CalendarFilterMark(val filter: TrackerFilter, val slot: Int, val label: String, val color: Color)

/** Shape and position identify each tracker even when a custom palette gives two trackers the same color. */
internal fun DrawScope.drawFilterMark(mark: CalendarFilterMark, at: Offset, diameter: Float) {
    val radius = diameter / 2
    when (mark.slot) {
        0 -> drawCircle(mark.color, radius, at)
        1 -> drawRoundRect(mark.color, at - Offset(radius * 1.3f, radius / 2), Size(diameter * 1.3f, radius), CornerRadius(radius / 2))
        else -> rotate(45f, at) {
            val side = diameter * 0.75f
            drawRect(mark.color, at - Offset(side / 2, side / 2), Size(side, side))
        }
    }
}

private class CalendarDayColors(val period: Color, val fertile: Color, val ovulation: Color, val number: Color, val entry: Color)

private class CalendarDayLabels(
    val today: String,
    val selected: String,
    val automatic: String,
    val recorded: String,
    val predicted: String,
    val fertile: String,
    val possible: String,
    val ovulation: String,
    val entry: String,
)

/** Colors and texts shared by all dates, so a month grid resolves each of them once. */
@Stable
internal class CalendarDayStyle private constructor(
    val period: Color,
    val entry: Color,
    val fertile: Color,
    val possible: Color,
    val ovulation: Color,
    private val background: Color,
    private val today: Color,
    private val selected: Color,
    private val text: Color,
    private val mutedText: Color,
    private val dates: DateTimeFormatter,
    private val labels: CalendarDayLabels,
) {
    private val colors = HashMap<CalendarDayLook, CalendarDayColors>()

    @Composable
    fun Day(
        day: LocalDate,
        state: AppState,
        look: CalendarDayTracks,
        possibleFertile: Boolean,
        inMonth: Boolean,
        isSelected: Boolean,
        filters: List<CalendarFilterMark>,
        connections: DayConnections,
        onClick: () -> Unit,
        modifier: Modifier,
    ) {
        val isToday = day == state.referenceDate
        val log = state.logsByDay[day]
        val hasEntry = filters.isEmpty() && log?.hasCalendarMarker == true
        val matches = if (!inMonth || log == null || filters.isEmpty()) emptyList() else filters.filter { it.filter.matches(log) }
        val fill = colorsFor(CalendarDayLook(look, possibleFertile, inMonth))
        val description = remember(day, look, possibleFertile, isToday, isSelected, hasEntry, log?.automaticBleeding, matches, this) {
            buildList {
                add(day.format(dates))
                if (isToday) add(labels.today)
                if (isSelected) add(labels.selected)
                when (look.period) {
                    CalendarPeriodLayer.RECORDED ->
                        add(if (log?.automaticBleeding == true) labels.automatic else labels.recorded)
                    CalendarPeriodLayer.PREDICTED -> add(labels.predicted)
                    CalendarPeriodLayer.NONE -> Unit
                }
                if (look.predictedOverlap) add(labels.predicted)
                if (look.fertile) add(labels.fertile)
                if (possibleFertile) add(labels.possible)
                if (look.ovulation) add(labels.ovulation)
                if (hasEntry) add(labels.entry)
                matches.forEach { add(it.label) }
            }.joinToString(", ")
        }
        val outline = when {
            isToday -> today
            isSelected -> selected
            else -> null
        }
        Box(
            modifier.height(DAY_HEIGHT).drawWithCache {
                val fertileBand = band(42.dp.toPx(), connections.fertilePrevious, connections.fertileNext)
                val periodBand = band(32.dp.toPx(), connections.periodPrevious, connections.periodNext)
                onDrawBehind {
                    if (fill.fertile != Color.Transparent) drawPath(fertileBand, fill.fertile)
                    if (fill.period != Color.Transparent) drawPath(periodBand, fill.period)
                    if (fill.ovulation != Color.Transparent) drawCircle(fill.ovulation, 18.dp.toPx())
                    outline?.let {
                        val width = (if (isToday) 3.dp else 2.dp).toPx()
                        drawCircle(it, 18.dp.toPx() - width / 2, style = Stroke(width))
                    }
                    if (hasEntry) {
                        val mark = Size(18.dp.toPx(), 3.dp.toPx())
                        drawRoundRect(fill.entry, Offset(center.x - mark.width / 2, size.height - 2.dp.toPx() - mark.height), mark,
                            CornerRadius(mark.height / 2))
                    }
                    matches.forEach { mark ->
                        val x = center.x + (mark.slot - (TrackerFilter.MAX_SELECTED - 1) / 2f) * 10.dp.toPx()
                        drawFilterMark(mark, Offset(x, size.height - 3.5.dp.toPx()), 6.dp.toPx())
                    }
                }
            },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.size(48.dp).clip(CircleShape)
                    .clickable(enabled = day in DayLog.MIN_DATE..DayLog.MAX_DATE, role = Role.Button, onClick = onClick)
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                Text(day.dayOfMonth.toString(), Modifier.clearAndSetSemantics { }, color = fill.number, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    private fun colorsFor(look: CalendarDayLook): CalendarDayColors = colors.getOrPut(look) {
        val fertileFill = when {
            look.tracks.fertile -> fertile
            look.possibleFertile -> possible
            else -> Color.Transparent
        }
        val periodFill = when (look.tracks.period) {
            CalendarPeriodLayer.RECORDED -> period
            CalendarPeriodLayer.PREDICTED -> calendarPredictedPeriodColor(period)
            CalendarPeriodLayer.NONE -> Color.Transparent
        }
        val ovulationFill = if (look.tracks.ovulation) ovulation else Color.Transparent
        val behindNumber = ovulationFill.compositeOver(periodFill).compositeOver(fertileFill).compositeOver(background)
        val number = when {
            look.tracks.period == CalendarPeriodLayer.RECORDED -> period.contrastColor()
            !look.inMonth && look.tracks.period == CalendarPeriodLayer.NONE -> mutedText
            else -> text
        }
        CalendarDayColors(periodFill, fertileFill, ovulationFill, number.readableOn(behindNumber),
            entry.readableOn(fertileFill.compositeOver(background)))
    }

    companion object {
        private val DAY_HEIGHT: Dp = 56.dp

        @Composable
        fun remember(state: AppState): CalendarDayStyle {
            val scheme = MaterialTheme.colorScheme
            val palette = LocalAppPalette.current
            val custom = state.backup.settings.customPalette
            val locale = currentLocale()
            val labels = CalendarDayLabels(
                today = stringResource(R.string.today_heading),
                selected = stringResource(R.string.calendar_selected),
                automatic = stringResource(R.string.automatic_period),
                recorded = stringResource(R.string.recorded_legend),
                predicted = stringResource(R.string.predicted_legend),
                fertile = stringResource(R.string.fertile_legend),
                possible = stringResource(R.string.fertility_possible),
                ovulation = stringResource(R.string.ovulation_legend),
                entry = stringResource(R.string.recorded_values),
            )
            return remember(scheme, palette, custom, locale) {
                CalendarDayStyle(
                    period = calendarPeriodColor(palette, custom, scheme.background),
                    entry = calendarEntryRgb(palette, custom).color().readableOn(scheme.surface),
                    fertile = scheme.tertiary.copy(alpha = 0.20f),
                    possible = scheme.tertiary.copy(alpha = 0.08f),
                    ovulation = scheme.primary.copy(alpha = 0.20f),
                    background = scheme.background,
                    today = scheme.primary,
                    selected = scheme.outline,
                    text = scheme.onSurface,
                    mutedText = scheme.onSurfaceVariant,
                    dates = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale),
                    labels = labels,
                )
            }
        }

        /** A band that touches the neighbouring day keeps a straight edge there; a free end is round. */
        private fun androidx.compose.ui.draw.CacheDrawScope.band(height: Float, joinsPrevious: Boolean, joinsNext: Boolean): Path {
            val margin = 3.dp.toPx()
            val round = CornerRadius(height / 2)
            val start = if (joinsPrevious) CornerRadius.Zero else round
            val end = if (joinsNext) CornerRadius.Zero else round
            val top = (size.height - height) / 2
            val area = Rect(if (joinsPrevious) 0f else margin, top, size.width - if (joinsNext) 0f else margin, top + height)
            return Path().apply { addRoundRect(RoundRect(area, topLeft = start, topRight = end, bottomRight = end, bottomLeft = start)) }
        }
    }
}

internal data class DayConnections(
    val periodPrevious: Boolean,
    val periodNext: Boolean,
    val fertilePrevious: Boolean,
    val fertileNext: Boolean,
)

@Composable
internal fun WeekdayHeader(days: List<LocalDate>) {
    val locale = currentLocale()
    Row(Modifier.fillMaxWidth()) {
        days.take(7).forEach { day ->
            Text(
                remember(day.dayOfWeek, locale) { day.dayOfWeek.getDisplayName(TextStyle.NARROW, locale) },
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

/** One row of dates, shared by the month grid and the strip on Today. Without [month] no date is muted. */
@Composable
internal fun CalendarWeek(
    days: List<LocalDate>,
    state: AppState,
    tracks: CalendarTracks,
    style: CalendarDayStyle,
    selected: LocalDate?,
    onDayClick: (LocalDate) -> Unit,
    month: YearMonth? = null,
    possibleFertile: Set<LocalDate> = emptySet(),
    filters: List<CalendarFilterMark> = emptyList(),
) {
    Row(Modifier.fillMaxWidth()) {
        days.forEachIndexed { column, day ->
            val look = tracks.forDay(day)
            fun isFertile(date: LocalDate) = tracks.forDay(date).fertile || date in possibleFertile
            fun joinsPeriod(date: LocalDate) = look.period != CalendarPeriodLayer.NONE && look.period == tracks.forDay(date).period
            style.Day(
                day = day,
                state = state,
                look = look,
                possibleFertile = day in possibleFertile,
                inMonth = month == null || YearMonth.from(day) == month,
                isSelected = selected == day,
                filters = filters,
                connections = DayConnections(
                    periodPrevious = column > 0 && joinsPeriod(day.minusDays(1)),
                    periodNext = column < days.lastIndex && joinsPeriod(day.plusDays(1)),
                    fertilePrevious = column > 0 && isFertile(day) && isFertile(day.minusDays(1)),
                    fertileNext = column < days.lastIndex && isFertile(day) && isFertile(day.plusDays(1)),
                ),
                onClick = { onDayClick(day) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}
