package com.majkeylab.seliacycles

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private fun measurementLabel(measurement: Measurement): Int = when (measurement) {
    Measurement.TEMPERATURE -> R.string.trend_temperature
    Measurement.WEIGHT -> R.string.trend_weight
    Measurement.SLEEP -> R.string.trend_sleep
}

private fun measurementText(measurement: Measurement, value: Double, locale: Locale): String = when (measurement) {
    Measurement.TEMPERATURE -> String.format(locale, "%.2f °C", value)
    Measurement.WEIGHT -> String.format(locale, "%.1f kg", value)
    Measurement.SLEEP -> String.format(locale, "%.1f h", value)
}

@Composable
internal fun MeasurementTrends(trends: List<MeasurementTrend>, locale: Locale) {
    if (trends.isEmpty()) return
    var selected by rememberSaveable { mutableStateOf(trends.first().measurement) }
    val trend = trends.firstOrNull { it.measurement == selected } ?: trends.first()
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionLabel(Icons.Outlined.MonitorHeart, R.string.trends_title)
        if (trends.size > 1) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            trends.forEach { item ->
                FilterChip(selected = item == trend, onClick = { selected = item.measurement },
                    label = { Text(stringResource(measurementLabel(item.measurement))) })
            }
        }
        TrendChart(trend, locale)
    }
}

@Composable
private fun TrendChart(trend: MeasurementTrend, locale: Locale) {
    val dateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    var active by remember(trend) { mutableStateOf(trend.points.last()) }
    val colors = MaterialTheme.colorScheme
    fun text(value: Double) = measurementText(trend.measurement, value, locale)
    val description = stringResource(R.string.trend_description, stringResource(measurementLabel(trend.measurement)),
        trend.points.size, text(trend.low), text(trend.high), text(trend.points.last().value))
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column {
            Text(text(active.value), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text(active.day.format(dateFormat), color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        Canvas(
            Modifier.fillMaxWidth().height(152.dp).semantics { contentDescription = description }
                .pointerInput(trend) {
                    val inset = CHART_INSET.toPx()
                    fun select(x: Float) { active = trend.nearest((x - inset) / (size.width - 2 * inset)) }
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        select(down.position.x)
                        horizontalDrag(down.id) { change -> select(change.position.x); change.consume() }
                    }
                },
        ) {
            val inset = CHART_INSET.toPx()
            val width = size.width - 2 * inset
            val height = size.height - 2 * inset
            val low = minOf(trend.low, trend.coverLine ?: trend.low)
            // Equal readings sit in the middle rather than stretching rounding noise across the chart.
            val span = maxOf(trend.high - low, MIN_SPAN)
            val base = low - (span - (trend.high - low)) / 2
            fun y(value: Double) = inset + height * (1 - ((value - base) / span)).toFloat()
            fun position(point: TrendPoint) = Offset(inset + width * trend.fraction(point.day), y(point.value))
            listOf(inset, size.height - inset).forEach {
                drawLine(colors.outlineVariant, Offset(0f, it), Offset(size.width, it), 1.dp.toPx())
            }
            trend.coverLine?.let {
                drawLine(colors.onSurfaceVariant, Offset(0f, y(it)), Offset(size.width, y(it)), 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())))
            }
            trend.ovulation?.let {
                val x = inset + width * trend.fraction(it)
                drawLine(colors.tertiary, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx())
            }
            val positions = trend.points.map(::position)
            positions.zipWithNext { from, to -> drawLine(colors.primary, from, to, 2.dp.toPx(), StrokeCap.Round) }
            // With many readings the line alone is clearer than a row of touching dots.
            if (positions.size <= MAX_MARKERS) positions.forEach { drawCircle(colors.primary, 3.dp.toPx(), it) }
            val marker = position(active)
            drawLine(colors.outline, Offset(marker.x, 0f), Offset(marker.x, size.height), 1.dp.toPx())
            drawCircle(colors.surfaceVariant, 7.dp.toPx(), marker)
            drawCircle(colors.primary, 5.dp.toPx(), marker)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(trend.start.format(dateFormat), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            Text(trend.end.format(dateFormat), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        }
        Text(stringResource(R.string.trend_range, text(trend.low), text(trend.high)), style = MaterialTheme.typography.bodySmall)
        trend.coverLine?.let {
            Text(stringResource(R.string.trend_cover_line, text(it)), style = MaterialTheme.typography.bodySmall)
        }
        trend.ovulation?.let {
            Text(stringResource(R.string.estimated_ovulation, it.format(dateFormat)), style = MaterialTheme.typography.bodySmall)
        }
    }
}

private val CHART_INSET = 10.dp
private const val MIN_SPAN = 0.4
private const val MAX_MARKERS = 45
