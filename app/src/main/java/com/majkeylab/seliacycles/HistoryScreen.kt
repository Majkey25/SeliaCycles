package com.majkeylab.seliacycles

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Timelapse
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Everything the History screen shows, computed once per loaded set of records. */
internal class HistoryAnalysis(content: CycleContent) {
    private val model = content.model
    val cycles = CycleAnalysis.history(model).asReversed()
    val starts = cycles.map(CycleHistorySample::start).asReversed()
    val averageCycle = CycleAnalysis.recentLengths(starts).takeIf { it.isNotEmpty() }
        ?.map(CycleLengthSample::days)?.average()?.let { kotlin.math.round(it).toInt() }
    val averagePeriod = CycleAnalysis.averageRecordedPeriodDays(starts, model.bleedingDays, content.backup.settings.activePeriodStart,
        content.backup.logs.filter(DayLog::automaticBleeding).mapTo(mutableSetOf(), DayLog::day))
    /** Bars share one scale, so a longer cycle also looks longer. */
    val longestCycle = cycles.mapNotNull(CycleHistorySample::cycleDays).filter { it in CycleAnalysis.PLAUSIBLE_CYCLE_DAYS }.maxOrNull() ?: 28
    val accuracy = CycleAnalysis.predictionAccuracy(starts, content.forecastSnapshots)
    val symptoms = SymptomTimeline.of(model)
    val trends = MeasurementTrend.available(model)
    val notes = CycleHealth.notes(model)
}

@Composable
internal fun HistoryScreen(state: AppState, onOpenCycle: (LocalDate) -> Unit, onOpenDay: (LocalDate) -> Unit, onExportReport: () -> Unit) {
    val locale = currentLocale()
    val analysis = state.content.history
    // The same period color as the calendar and the ring.
    val periodColor = calendarPeriodColor(LocalAppPalette.current, state.backup.settings.customPalette,
        MaterialTheme.colorScheme.background).readableOn(MaterialTheme.colorScheme.surfaceVariant)
    var showAllCycles by rememberSaveable { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        if (analysis.cycles.isEmpty()) {
            item { InfoBlock(R.string.history_empty_title, R.string.history_empty_body, Icons.Outlined.Autorenew) }
        } else item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Metric(Icons.Outlined.Autorenew, R.string.average_cycle, analysis.averageCycle?.let { pluralStringResource(R.plurals.days_value, it, it) } ?: "—", Modifier.weight(1f))
                Metric(Icons.Outlined.WaterDrop, R.string.average_period, analysis.averagePeriod?.let { pluralStringResource(R.plurals.days_value, it, it) } ?: "—", Modifier.weight(1f))
                Metric(Icons.Outlined.History, R.string.recorded_cycles, analysis.cycles.size.toString(), Modifier.weight(1f))
            }
        }
        item { JournalButton(state, onOpenDay) }
        if (analysis.notes.isNotEmpty()) item { CycleHealthCard(analysis.notes) }
        if (analysis.cycles.isNotEmpty()) {
            item { CycleLengthChart(analysis.starts, locale) }
            item(key = "cycles") { SectionLabel(Icons.Outlined.Timelapse, R.string.cycles_title) }
            items(if (showAllCycles) analysis.cycles else analysis.cycles.take(COLLAPSED_CYCLES), key = { it.start.toEpochDay() }) { cycle ->
                CycleRow(cycle, analysis.longestCycle, locale, periodColor) { onOpenCycle(cycle.start) }
            }
            if (analysis.cycles.size > COLLAPSED_CYCLES) item {
                TextButton(onClick = { showAllCycles = !showAllCycles }) {
                    Text(if (showAllCycles) stringResource(R.string.cycles_show_fewer)
                        else stringResource(R.string.cycles_show_all, analysis.cycles.size))
                }
            }
        }
        analysis.symptoms?.let { item { SymptomTimelineCard(it) } }
        if (analysis.trends.isNotEmpty()) item { MeasurementTrends(analysis.trends, locale) }
        analysis.accuracy?.let { summary -> item { PredictionAccuracyCard(summary) } }
        if (analysis.cycles.isNotEmpty()) item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onExportReport, modifier = Modifier.fillMaxWidth(), enabled = !state.busy) {
                    Icon(Icons.Outlined.Description, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.report_action))
                }
                Text(stringResource(R.string.report_body), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private const val COLLAPSED_CYCLES = 6

@Composable
private fun CycleHealthCard(notes: List<CycleHealthNote>) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SectionLabel(Icons.Outlined.HealthAndSafety, R.string.health_title)
        notes.forEach { Text(stringResource(cycleHealthLabel(it))) }
        Text(stringResource(R.string.health_notice), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        SourceLink(R.string.health_source, "https://obgyn.onlinelibrary.wiley.com/doi/full/10.1002/ijgo.12666")
    }
}

@Composable
private fun PredictionAccuracyCard(summary: PredictionAccuracySummary) {
    var showMatchingInfo by rememberSaveable { mutableStateOf(false) }
    if (showMatchingInfo) {
        AlertDialog(
            onDismissRequest = { showMatchingInfo = false },
            title = { Text(stringResource(R.string.prediction_accuracy_summary)) },
            text = { Text(stringResource(R.string.accuracy_matching_info)) },
            confirmButton = {
                TextButton(onClick = { showMatchingInfo = false }) { Text(stringResource(R.string.close)) }
            },
        )
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(role = Role.Button, onClick = { showMatchingInfo = true }).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.EventAvailable, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(stringResource(R.string.prediction_accuracy_summary), fontWeight = FontWeight.SemiBold)
            Text(
                pluralStringResource(
                    R.plurals.average_prediction_error,
                    summary.averageErrorDays,
                    summary.averageErrorDays,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(
                    R.string.within_saved_window,
                    summary.withinWindowCount,
                    summary.sampleCount,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun CycleRow(cycle: CycleHistorySample, longestCycle: Int, locale: Locale, periodColor: Color, onClick: () -> Unit) {
    val dateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val days = cycle.cycleDays
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(cycle.start.format(dateFormat), Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
            Text(days?.let { pluralStringResource(R.plurals.days_value, it, it) } ?: stringResource(R.string.cycle_ongoing),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (days != null && days in CycleAnalysis.PLAUSIBLE_CYCLE_DAYS) CycleBar(cycle, days, longestCycle, periodColor)
        val details = buildList {
            if (cycle.periodDays > 0) add(pluralStringResource(R.plurals.period_length_value, cycle.periodDays, cycle.periodDays))
            cycle.fertility?.let { add(stringResource(R.string.estimated_ovulation, it.ovulation.format(dateFormat))) }
        }
        if (details.isNotEmpty()) Text(details.joinToString(" · "), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        cycle.fertility?.evidence?.let { Text(stringResource(evidenceLabel(it)), style = MaterialTheme.typography.bodySmall) }
    }
}

/** The text of the row says the same, so the bar stays silent for screen readers. */
@Composable
private fun CycleBar(cycle: CycleHistorySample, days: Int, longestCycle: Int, periodColor: Color) {
    val base = MaterialTheme.colorScheme.surfaceVariant
    val fertile = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
    val ovulation = MaterialTheme.colorScheme.primary
    Canvas(Modifier.fillMaxWidth(days.toFloat() / longestCycle.coerceAtLeast(days)).height(12.dp)) {
        val radius = CornerRadius(size.height / 2)
        fun x(day: LocalDate) = size.width * (ChronoUnit.DAYS.between(cycle.start, day).toFloat() / days).coerceIn(0f, 1f)
        fun band(color: Color, from: Float, to: Float) = drawRoundRect(color, Offset(from, 0f), Size(to - from, size.height), radius)
        band(base, 0f, size.width)
        cycle.fertility?.let { band(fertile, x(it.fertileStart), x(it.fertileEnd.plusDays(1))) }
        if (cycle.periodDays > 0) band(periodColor, 0f, x(cycle.start.plusDays(cycle.periodDays.toLong())))
        cycle.fertility?.let { drawCircle(ovulation, size.height / 2, Offset(x(it.ovulation) + size.width / days / 2, center.y)) }
    }
}

@Composable
private fun SymptomTimelineCard(timeline: SymptomTimeline) {
    val color = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.10f)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SectionLabel(Icons.Outlined.MonitorHeart, R.string.personal_patterns_title)
        Text(pluralStringResource(R.plurals.symptom_timeline_body, timeline.cycles, timeline.cycles),
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        timeline.rows.forEach { row ->
            val peak = when {
                row.peak == null -> stringResource(R.string.symptom_no_peak)
                row.peak.first == row.peak.last -> stringResource(R.string.symptom_peak_day, row.peak.first)
                else -> stringResource(R.string.symptom_peak_days, row.peak.first, row.peak.last)
            }
            Column(Modifier.semantics(mergeDescendants = true) { }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(when (val key = row.key) {
                        is SymptomKey.BuiltIn -> stringResource(symptomLabel(key.symptom))
                        is SymptomKey.Own -> key.tag
                    }, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    Text(peak, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Canvas(Modifier.fillMaxWidth().height(16.dp)) {
                    val cell = size.width / row.cyclesPerDay.size
                    val gap = minOf(2.dp.toPx(), cell * 0.2f)
                    row.cyclesPerDay.forEachIndexed { index, count ->
                        // A single record stays visible next to a day that repeats in every cycle.
                        val strength = if (count == 0) 0f else 0.25f + 0.75f * count / timeline.cycles
                        drawRoundRect(if (count == 0) empty else color.copy(alpha = strength.coerceAtMost(1f)),
                            Offset(index * cell, 0f), Size(cell - gap, size.height), CornerRadius(3.dp.toPx()))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().clearAndSetSemantics { }, horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(1, timeline.length).forEach {
                Text(stringResource(R.string.cycle_day_value, it), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(stringResource(R.string.personal_patterns_notice), color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun CycleLengthChart(periodStarts: List<LocalDate>, locale: Locale) {
    val cycles = CycleAnalysis.recentLengths(periodStarts)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionLabel(Icons.Outlined.Insights, R.string.cycle_analysis)
        if (cycles.size < 2) {
            Text(stringResource(R.string.more_history_needed), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            // Day and month only: six full dates do not fit under the points.
            val monthFormat = remember(locale) {
                DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(locale, "dM"), locale)
            }
            val lineColor = MaterialTheme.colorScheme.primary
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Canvas(Modifier.fillMaxWidth().height(96.dp).padding(horizontal = 12.dp, vertical = 8.dp)) {
                    val min = cycles.minOf(CycleLengthSample::days) - 1
                    val max = cycles.maxOf(CycleLengthSample::days) + 1
                    val points = cycles.mapIndexed { index, sample ->
                        val x = size.width * (index + 0.5f) / cycles.size
                        val ratio = (sample.days - min).toFloat() / (max - min)
                        Offset(x, size.height - ratio * size.height)
                    }
                    points.zipWithNext().forEach { (first, second) ->
                        drawLine(lineColor, first, second, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                    }
                    points.forEach { drawCircle(lineColor, radius = 5.dp.toPx(), center = it) }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    cycles.forEach { sample ->
                        val month = sample.start.format(monthFormat)
                        val description = stringResource(R.string.cycle_length_description, month, sample.days)
                        Column(
                            modifier = Modifier.weight(1f).semantics {
                                contentDescription = description
                            },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                sample.days.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = lineColor,
                            )
                            Text(month, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
