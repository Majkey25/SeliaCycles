package com.majkeylab.seliacycles

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

internal enum class RingDay { PLAIN, RECORDED, PREDICTED, FERTILE, OVULATION }

/** One cycle from its first day to the next period. The unfinished cycle grows to today once the period is late. */
internal data class CycleRing(
    val start: LocalDate,
    val days: List<RingDay>,
    val selected: Int,
    /** How many of the days are already behind us. */
    val elapsed: Int,
    val today: Int?,
) {
    fun dayAt(index: Int): LocalDate = start.plusDays(index.toLong())
}

/** The cycle that contains [day]: a recorded one, the current one, or an expected one after it. */
internal fun cycleRing(
    content: CycleContent,
    showFertility: Boolean,
    day: LocalDate = content.referenceDate,
    tracks: CalendarTracks = CalendarTracks(content, showFertility),
): CycleRing? {
    val prediction = content.prediction
    if (!content.backup.settings.canPredictPeriods) return null
    fun days(from: LocalDate, to: LocalDate) = ChronoUnit.DAYS.between(from, to).toInt()
    val recorded = prediction.periodStarts.lastOrNull { it <= day } ?: return null
    val next = prediction.periodStarts.firstOrNull { it > day }
    val currentLength = maxOf(prediction.currentCycleLength, days(recorded, content.referenceDate) + 1)
    // An overdue period has not started a new cycle yet, so only later estimates open the next ring.
    val expected = if (next != null || days(recorded, day) < currentLength) null
        else prediction.estimatedPeriodStarts.lastOrNull { it <= day && it > content.referenceDate }
    val start = expected ?: recorded
    val length = when {
        next != null -> days(recorded, next)
        expected != null -> maxOf(prediction.averageCycleLength, days(expected, day) + 1)
        else -> maxOf(currentLength, days(recorded, day) + 1)
    }
    if (length > MAX_RING_DAYS) return null
    val today = days(start, content.referenceDate)
    return CycleRing(
        start = start,
        days = List(length) { offset ->
            val track = tracks.forDay(start.plusDays(offset.toLong()))
            when {
                track.period == CalendarPeriodLayer.RECORDED -> RingDay.RECORDED
                track.ovulation -> RingDay.OVULATION
                track.period == CalendarPeriodLayer.PREDICTED -> RingDay.PREDICTED
                track.fertile -> RingDay.FERTILE
                else -> RingDay.PLAIN
            }
        },
        selected = days(start, day),
        elapsed = today.coerceIn(0, length),
        today = today.takeIf { it in 0 until length },
    )
}

/** The day under a touch, or null in the middle of the ring and outside it. Offsets start at the center. */
internal fun ringIndexAt(dx: Float, dy: Float, radius: Float, count: Int): Int? =
    if (hypot(dx, dy) in radius * RING_TOUCH_INNER..radius * RING_TOUCH_OUTER) ringIndex(dx, dy, count) else null

private fun ringIndex(dx: Float, dy: Float, count: Int): Int {
    val turn = (Math.toDegrees(atan2(dx, -dy).toDouble()) + 360) % 360
    return (turn / 360 * count).toInt().coerceIn(0, count - 1)
}

private const val MAX_RING_DAYS = 90
private const val RING_TOUCH_INNER = 0.72f
private const val RING_TOUCH_OUTER = 1.12f

/**
 * Uses the calendar's own colors; the dated rows below name each color, so it never carries meaning alone.
 * Dragging along the ring selects day after day. A tap in the middle opens the selected day.
 */
@Composable
internal fun CycleRingView(
    ring: CycleRing,
    periodColor: Color,
    phase: String?,
    timing: String?,
    onSelect: (LocalDate) -> Unit,
    onOpen: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val surface = colors.background
    val haptics = LocalHapticFeedback.current
    val description = stringResource(R.string.cycle_ring_description, ring.selected + 1, ring.days.size)
    // Large text moves below the ring instead of being cut by it.
    val textInside = LocalDensity.current.fontScale <= 1.3f
    val shown by rememberUpdatedState(ring)
    val select by rememberUpdatedState { index: Int ->
        if (index != ring.selected) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSelect(ring.dayAt(index))
        }
    }
    val marker by animateFloatAsState(ring.selected.toFloat(), spring(stiffness = Spring.StiffnessMediumLow), label = "ring day")
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier.widthIn(max = 280.dp).fillMaxWidth().aspectRatio(1f).pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val radius = size.width / 2f
                    val count = shown.days.size
                    val first = ringIndexAt(down.position.x - radius, down.position.y - radius, radius, count)
                        ?: return@awaitEachGesture
                    // The ring owns this touch, so the page does not scroll away under the finger.
                    down.consume()
                    select(first)
                    drag(down.id) { change ->
                        change.consume()
                        select(ringIndex(change.position.x - radius, change.position.y - radius, count))
                    }
                }
            }.semantics {
                contentDescription = description
                progressBarRangeInfo = ProgressBarRangeInfo(ring.selected.toFloat(), 0f..(ring.days.size - 1).toFloat(),
                    (ring.days.size - 2).coerceAtLeast(0))
                setProgress { value ->
                    value.roundToInt().takeIf { it in ring.days.indices }?.let { onSelect(ring.dayAt(it)); true } ?: false
                }
            },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.matchParentSize().padding(14.dp)) {
                val count = ring.days.size
                val step = 360f / count
                val radius = size.minDimension / 2f
                val dayLength = (2 * PI * radius / count).toFloat()
                val stroke = minOf(14.dp.toPx(), dayLength * 0.55f)
                val track = radius - stroke / 2f
                fun degrees(length: Float) = (length / track * 180 / PI).toFloat()
                // Round caps extend past the arc, so shorten it by one stroke plus the gap between days.
                val sweep = (step - degrees(stroke + minOf(3.dp.toPx(), dayLength * 0.2f))).coerceAtLeast(0.1f)
                fun color(index: Int): Color = when (ring.days[index]) {
                    RingDay.RECORDED -> periodColor
                    RingDay.PREDICTED -> calendarPredictedPeriodColor(periodColor)
                    RingDay.OVULATION -> colors.primary
                    RingDay.FERTILE -> colors.tertiary.copy(alpha = 0.55f)
                    RingDay.PLAIN -> colors.onSurfaceVariant.copy(alpha = if (index < ring.elapsed) 0.38f else 0.16f)
                }.compositeOver(surface)
                ring.days.indices.forEach { index ->
                    drawArc(
                        color = color(index),
                        startAngle = -90f + step * index + (step - sweep) / 2f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(center.x - track, center.y - track),
                        size = Size(track * 2, track * 2),
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
                fun position(index: Float): Offset {
                    val angle = Math.toRadians(-90.0 + step * (index + 0.5))
                    return Offset(center.x + (track * cos(angle)).toFloat(), center.y + (track * sin(angle)).toFloat())
                }
                // Today stays marked while another day is selected.
                ring.today?.takeIf { it != ring.selected }?.let {
                    drawCircle(surface, radius = 5.dp.toPx(), center = position(it.toFloat()))
                    drawCircle(colors.primary, radius = 3.dp.toPx(), center = position(it.toFloat()))
                }
                val at = position(marker)
                drawCircle(surface, radius = 13.dp.toPx(), center = at)
                drawCircle(colors.primary, radius = 11.dp.toPx(), center = at)
                drawCircle(surface, radius = 7.dp.toPx(), center = at)
                drawCircle(color(ring.selected), radius = 5.dp.toPx(), center = at)
            }
            Column(
                Modifier.fillMaxSize(0.68f).clip(CircleShape).clickable(role = Role.Button, onClick = onOpen)
                    .padding(horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            ) {
                Text(stringResource(R.string.cycle_day_value, ring.selected + 1), style = MaterialTheme.typography.displaySmall,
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
