package com.majkeylab.seliacycles

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal enum class RingDay { PLAIN, RECORDED, PREDICTED, FERTILE, OVULATION }

/** The current cycle from its first day to the expected end, or to today once the period is late. */
internal data class CycleRing(val days: List<RingDay>, val today: Int)

internal fun cycleRing(content: CycleContent, showFertility: Boolean): CycleRing? {
    val prediction = content.prediction
    if (!content.backup.settings.canPredictPeriods) return null
    val start = prediction.periodStarts.lastOrNull { it <= content.referenceDate } ?: return null
    val today = ChronoUnit.DAYS.between(start, content.referenceDate).toInt()
    val length = maxOf(prediction.currentCycleLength, today + 1)
    if (length > MAX_RING_DAYS) return null
    val tracks = CalendarTracks(content, showFertility)
    return CycleRing(List(length) { offset ->
        val day = tracks.forDay(start.plusDays(offset.toLong()))
        when {
            day.period == CalendarPeriodLayer.RECORDED -> RingDay.RECORDED
            day.ovulation -> RingDay.OVULATION
            day.period == CalendarPeriodLayer.PREDICTED -> RingDay.PREDICTED
            day.fertile -> RingDay.FERTILE
            else -> RingDay.PLAIN
        }
    }, today)
}

private const val MAX_RING_DAYS = 90

/** Uses the calendar's own colors; the dated rows below name each color, so it never carries meaning alone. */
@Composable
internal fun CycleRingView(ring: CycleRing, periodColor: Color, phase: String?, timing: String?, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val surface = colors.background
    val description = stringResource(R.string.cycle_ring_description, ring.today + 1, ring.days.size)
    // Large text moves below the ring instead of being cut by it.
    val textInside = LocalDensity.current.fontScale <= 1.3f
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier.widthIn(max = 288.dp).fillMaxWidth().aspectRatio(1f).clip(CircleShape)
                .clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.matchParentSize().padding(14.dp).semantics { contentDescription = description }) {
                val count = ring.days.size
                val step = 360f / count
                val radius = size.minDimension / 2f
                val dayLength = (2 * PI * radius / count).toFloat()
                val stroke = minOf(14.dp.toPx(), dayLength * 0.55f)
                val track = radius - stroke / 2f
                fun degrees(length: Float) = (length / track * 180 / PI).toFloat()
                // Round caps extend past the arc, so shorten it by one stroke plus the gap between days.
                val sweep = (step - degrees(stroke + minOf(3.dp.toPx(), dayLength * 0.2f))).coerceAtLeast(0.1f)
                fun color(day: RingDay, past: Boolean): Color = when (day) {
                    RingDay.RECORDED -> periodColor
                    RingDay.PREDICTED -> calendarPredictedPeriodColor(periodColor)
                    RingDay.OVULATION -> colors.primary
                    RingDay.FERTILE -> colors.tertiary.copy(alpha = 0.55f)
                    RingDay.PLAIN -> colors.onSurfaceVariant.copy(alpha = if (past) 0.38f else 0.16f)
                }.compositeOver(surface)
                ring.days.forEachIndexed { index, day ->
                    drawArc(
                        color = color(day, past = index < ring.today),
                        startAngle = -90f + step * index + (step - sweep) / 2f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(center.x - track, center.y - track),
                        size = Size(track * 2, track * 2),
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
                val angle = Math.toRadians(-90.0 + step * (ring.today + 0.5))
                val marker = Offset(center.x + (track * cos(angle)).toFloat(), center.y + (track * sin(angle)).toFloat())
                drawCircle(surface, radius = 13.dp.toPx(), center = marker)
                drawCircle(colors.primary, radius = 11.dp.toPx(), center = marker)
                drawCircle(surface, radius = 7.dp.toPx(), center = marker)
                drawCircle(color(ring.days[ring.today], past = true), radius = 5.dp.toPx(), center = marker)
            }
            Column(
                Modifier.widthIn(max = 200.dp).padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(stringResource(R.string.cycle_day_value, ring.today + 1), style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                if (textInside) RingText(phase, timing)
            }
        }
        if (!textInside) RingText(phase, timing)
    }
}

@Composable
private fun RingText(phase: String?, timing: String?) {
    phase?.let { Text(it, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center) }
    timing?.let {
        Text(it, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
