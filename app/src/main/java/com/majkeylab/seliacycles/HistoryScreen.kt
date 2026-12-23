package com.majkeylab.seliacycles

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Timelapse
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
internal fun HistoryScreen(state: AppState, onExportReport: () -> Unit) {
    val locale = currentLocale()
    val dateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val analysis = remember(state.content) { HistoryAnalysis(state.content) }
    // The same period color as the calendar and the ring.
    val periodColor = calendarPeriodColor(LocalAppPalette.current, state.backup.settings.customPalette,
        MaterialTheme.colorScheme.background).readableOn(MaterialTheme.colorScheme.surfaceVariant)
    val pastStarts = analysis.pastStarts
    val futureStarts = analysis.futureStarts
    val cycleHistory = analysis.cycleHistory
    val predictionAccuracy = analysis.accuracy
    val symptomPatterns = analysis.patterns
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Text(stringResource(R.string.history_heading), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Metric(Icons.Outlined.Autorenew, R.string.average_cycle, analysis.averageCycle?.let { pluralStringResource(R.plurals.days_value, it, it) } ?: "—", Modifier.weight(1f))
                Metric(Icons.Outlined.WaterDrop, R.string.average_period, analysis.averagePeriod?.let { pluralStringResource(R.plurals.days_value, it, it) } ?: "—", Modifier.weight(1f))
                Metric(Icons.Outlined.History, R.string.recorded_cycles, pastStarts.size.toString(), Modifier.weight(1f))
            }
        }
        if (analysis.notes.isNotEmpty()) item { CycleHealthCard(analysis.notes) }
        if (analysis.trends.isNotEmpty()) item { MeasurementTrends(analysis.trends, locale) }
        predictionAccuracy?.let { summary -> item { PredictionAccuracyCard(summary) } }
        if (symptomPatterns.isNotEmpty()) item { PersonalPatternsCard(symptomPatterns) }
        item { CycleLengthChart(pastStarts, locale) }
        if (state.backup.settings.canEstimateFertility && cycleHistory.isNotEmpty()) {
            item { CycleHistoryDetails(cycleHistory, locale, periodColor) }
        }
        if (futureStarts.isNotEmpty()) {
            item { SectionLabel(Icons.Outlined.EventRepeat, R.string.upcoming_entries) }
            items(futureStarts, key = { it.toEpochDay() }) { start ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(calendarPredictedPeriodColor(periodColor)))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(start.format(dateFormat), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.period_recorded), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if (pastStarts.isNotEmpty()) item {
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
        item { HorizontalDivider() }
        if (pastStarts.isEmpty()) {
            item { Text(stringResource(R.string.no_history), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(pastStarts.asReversed(), key = { it.toEpochDay() }) { start ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(periodColor))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(start.format(dateFormat), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.period_started), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** Everything the History screen shows, computed once per loaded set of records. */
private class HistoryAnalysis(content: CycleContent) {
    private val model = content.model
    private val settings = content.backup.settings
    val pastStarts = model.prediction.periodStarts.filter { !it.isAfter(content.referenceDate) }
    val futureStarts = model.prediction.periodStarts.filter { it.isAfter(content.referenceDate) }
    val averageCycle = CycleAnalysis.recentLengths(pastStarts).takeIf { it.isNotEmpty() }
        ?.map(CycleLengthSample::days)?.average()?.let { kotlin.math.round(it).toInt() }
    val averagePeriod = CycleAnalysis.averageRecordedPeriodDays(pastStarts, model.bleedingDays, settings.activePeriodStart,
        content.backup.logs.filter(DayLog::automaticBleeding).mapTo(mutableSetOf(), DayLog::day))
    val cycleHistory = CycleAnalysis.recentHistory(
        periodStarts = pastStarts,
        bleedingDays = content.backup.logs.filter(DayLog::confirmedBleeding).mapTo(mutableSetOf(), DayLog::day),
        lutealPhaseDays = model.signals.lutealPhaseLength,
        signals = model.signals,
    )
    val accuracy = CycleAnalysis.predictionAccuracy(pastStarts, content.forecastSnapshots)
    val patterns = PersonalPatterns.symptomPatterns(model)
    val trends = MeasurementTrend.available(model)
    val notes = CycleHealth.notes(model)
}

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
private fun PersonalPatternsCard(patterns: List<SymptomPattern>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel(Icons.Outlined.Insights, R.string.personal_patterns_title)
        Text(stringResource(R.string.personal_patterns_body), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            patterns.forEachIndexed { index, pattern ->
                val option = symptomLabels.first { it.value == pattern.symptom }
                if (index > 0) HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(
                        option.icon ?: Icons.Outlined.MonitorHeart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(option.label), fontWeight = FontWeight.SemiBold)
                        Text(
                            stringResource(
                                R.string.personal_pattern_value,
                                stringResource(phaseHeadingLabel(pattern.phase)),
                                pluralStringResource(
                                    R.plurals.personal_pattern_samples,
                                    pattern.sampleCount,
                                    pattern.sampleCount,
                                ),
                                pluralStringResource(
                                    R.plurals.personal_pattern_cycles,
                                    pattern.cycleCount,
                                    pattern.cycleCount,
                                ),
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
        Text(
            stringResource(R.string.personal_patterns_notice),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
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
private fun CycleHistoryDetails(samples: List<CycleHistorySample>, locale: Locale, periodColor: Color) {
    if (samples.isEmpty()) return
    val dateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SectionLabel(Icons.Outlined.Timelapse, R.string.recent_cycle_details)
        samples.asReversed().forEachIndexed { index, sample ->
            val periodText = pluralStringResource(
                R.plurals.period_length_value,
                sample.periodDays,
                sample.periodDays,
            )
            val ovulationText = stringResource(R.string.estimated_ovulation, sample.ovulation.format(dateFormat))
            val fertileText = stringResource(
                R.string.fertile_window_value,
                sample.fertileStart.format(dateFormat),
                sample.fertileEnd.format(dateFormat),
            )
            val description = listOf(
                sample.start.format(dateFormat),
                pluralStringResource(R.plurals.days_value, sample.cycleDays, sample.cycleDays),
                periodText,
                ovulationText,
                fertileText,
            ).joinToString(", ")
            Column(
                Modifier.fillMaxWidth().semantics { contentDescription = description },
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(sample.start.format(dateFormat), fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text(
                        pluralStringResource(R.plurals.days_value, sample.cycleDays, sample.cycleDays),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val baseColor = MaterialTheme.colorScheme.outlineVariant
                val fertileColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
                val ovulationColor = MaterialTheme.colorScheme.primary
                Canvas(Modifier.fillMaxWidth().height(14.dp)) {
                    val centerY = size.height / 2f
                    val periodEnd = size.width * sample.periodDays.coerceIn(0, sample.cycleDays) / sample.cycleDays
                    val fertileStart = size.width * ChronoUnit.DAYS.between(sample.start, sample.fertileStart)
                        .toFloat().div(sample.cycleDays).coerceIn(0f, 1f)
                    val fertileEnd = size.width * ChronoUnit.DAYS.between(sample.start, sample.fertileEnd.plusDays(1))
                        .toFloat().div(sample.cycleDays).coerceIn(0f, 1f)
                    val ovulation = size.width * ChronoUnit.DAYS.between(sample.start, sample.ovulation)
                        .toFloat().div(sample.cycleDays).coerceIn(0f, 1f)
                    drawLine(baseColor, Offset(0f, centerY), Offset(size.width, centerY), size.height, StrokeCap.Round)
                    if (periodEnd > 0f) {
                        drawLine(periodColor, Offset(0f, centerY), Offset(periodEnd, centerY), size.height, StrokeCap.Round)
                    }
                    drawLine(
                        fertileColor,
                        Offset(fertileStart, centerY),
                        Offset(fertileEnd, centerY),
                        size.height * 0.72f,
                        StrokeCap.Round,
                    )
                    drawCircle(ovulationColor, radius = size.height / 2f, center = Offset(ovulation, centerY))
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.WaterDrop, contentDescription = null, modifier = Modifier.size(17.dp))
                        Text(periodText, style = MaterialTheme.typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.WbSunny, contentDescription = null, modifier = Modifier.size(17.dp))
                        Text(ovulationText, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text(fertileText, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                sample.evidence?.let { Text(stringResource(evidenceLabel(it)), style = MaterialTheme.typography.bodySmall) }
            }
            if (index < samples.lastIndex) HorizontalDivider()
        }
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
