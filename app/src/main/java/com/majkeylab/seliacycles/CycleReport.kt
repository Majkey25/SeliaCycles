package com.majkeylab.seliacycles

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.io.OutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit

internal data class ReportCycle(
    val start: LocalDate,
    /** Null for the unfinished cycle. */
    val cycleDays: Int?,
    val periodDays: Int,
    val heaviestFlow: Flow?,
    val worstPain: Int?,
)

internal data class ReportSymptom(val symptom: Symptom, val days: Int, val cycles: Int)

/** Facts a doctor usually asks for. Notes, intimacy and test results are deliberately left out. */
internal data class CycleReport(
    val cycles: List<ReportCycle>,
    val averageCycle: Int?,
    val shortestCycle: Int?,
    val longestCycle: Int?,
    val averagePeriod: Int?,
    /** A distance outside the plausible range is usually missing entries, so averages leave it out. */
    val hasGaps: Boolean,
    val symptoms: List<ReportSymptom>,
    val notes: List<CycleHealthNote>,
) {
    companion object {
        const val MAX_CYCLES = 12

        fun from(model: CycleModel): CycleReport? {
            val starts = model.prediction.periodStarts.filter { it <= model.referenceDate }.takeLast(MAX_CYCLES + 1)
            if (starts.isEmpty()) return null
            val logs = model.backup.logs.filter { it.day >= starts.first() && it.day <= model.referenceDate }
            val byCycle = logs.groupBy { log -> starts.last { it <= log.day } }
            val cycles = starts.mapIndexed { index, start ->
                val entries = byCycle[start].orEmpty()
                val bleeding = entries.filter(DayLog::confirmedBleeding)
                ReportCycle(
                    start = start,
                    cycleDays = starts.getOrNull(index + 1)?.let { ChronoUnit.DAYS.between(start, it).toInt() },
                    periodDays = bleeding.maxOfOrNull { ChronoUnit.DAYS.between(start, it.day).toInt() + 1 } ?: 0,
                    heaviestFlow = bleeding.map(DayLog::flow).filter { it > Flow.UNKNOWN }.maxOrNull(),
                    worstPain = entries.mapNotNull(DayLog::painLevel).maxOrNull(),
                )
            }
            val recorded = cycles.mapNotNull(ReportCycle::cycleDays)
            val lengths = recorded.filter { it in CycleAnalysis.PLAUSIBLE_CYCLE_DAYS }
            val periods = cycles.filter { it.cycleDays != null }.map(ReportCycle::periodDays).filter { it > 0 }
            val symptoms = Symptom.entries.mapNotNull { symptom ->
                val days = logs.filter { symptom in it.symptoms }
                if (days.isEmpty()) null
                else ReportSymptom(symptom, days.size, days.map { log -> starts.last { it <= log.day } }.distinct().size)
            }.sortedByDescending(ReportSymptom::days)
            return CycleReport(
                cycles = cycles.asReversed(),
                averageCycle = lengths.takeIf { it.isNotEmpty() }?.average()?.let(Math::round)?.toInt(),
                shortestCycle = lengths.minOrNull(),
                longestCycle = lengths.maxOrNull(),
                averagePeriod = periods.takeIf { it.isNotEmpty() }?.average()?.let(Math::round)?.toInt(),
                hasGaps = lengths.size < recorded.size,
                symptoms = symptoms,
                notes = CycleHealth.notes(model),
            )
        }
    }
}

/** Draws the report as an A4 document with the platform PDF writer. [context] supplies the app language. */
internal class CycleReportPdf(private val context: Context, private val profileName: String) {
    private val document = PdfDocument()
    private var page: PdfDocument.Page? = null
    private var pageNumber = 0
    private var y = 0f
    private val locale = context.resources.configuration.locales[0]
    private val dates = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    private val body = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 10f; color = INK }
    private val muted = TextPaint(body).apply { color = MUTED; textSize = 9f }
    private val heading = TextPaint(body).apply { textSize = 13f; typeface = Typeface.DEFAULT_BOLD }
    private val title = TextPaint(heading).apply { textSize = 20f }
    private val rule = Paint().apply { color = RULE; strokeWidth = 0.7f }

    fun write(report: CycleReport, output: OutputStream, today: LocalDate = LocalDate.now()) {
        try {
            nextPage()
            text(string(R.string.report_title), title)
            if (profileName.isNotBlank()) text(profileName, body)
            text(string(R.string.report_created, today.format(dates)), muted)
            section(R.string.report_summary)
            val days = { value: Int? -> value?.let { context.resources.getQuantityString(R.plurals.days_value, it, it) } ?: "—" }
            fact(R.string.average_cycle, days(report.averageCycle))
            if (report.shortestCycle != null && report.longestCycle != null && report.shortestCycle != report.longestCycle) {
                fact(R.string.cycle_range, string(R.string.cycle_range_value, report.shortestCycle, report.longestCycle))
            }
            fact(R.string.average_period, days(report.averagePeriod))
            if (report.hasGaps) text(string(R.string.report_gaps), muted)
            report.notes.forEach { text("• " + string(cycleHealthLabel(it)), body) }

            section(R.string.report_cycles)
            val columns = listOf(R.string.report_first_day, R.string.report_cycle_days, R.string.report_period_days,
                R.string.report_flow, R.string.report_pain).map(::string)
            row(columns, muted)
            line()
            report.cycles.forEach { cycle ->
                row(listOf(
                    cycle.start.format(dates),
                    cycle.cycleDays?.toString() ?: string(R.string.report_ongoing),
                    cycle.periodDays.takeIf { it > 0 }?.toString() ?: "—",
                    cycle.heaviestFlow?.let { string(flowLabel(it)) } ?: "—",
                    cycle.worstPain?.let { "$it/10" } ?: "—",
                ), body)
            }
            if (report.symptoms.isNotEmpty()) {
                section(R.string.symptoms)
                report.symptoms.forEach { item ->
                    fact(symptomLabels.first { it.value == item.symptom }.label, string(R.string.report_symptom_value, item.days, item.cycles))
                }
            }
            y += 12f
            text(string(R.string.report_footer), muted)
            finishPage()
            document.writeTo(output)
        } finally {
            document.close()
        }
    }

    private fun string(id: Int, vararg values: Any): String = context.getString(id, *values)

    private fun nextPage() {
        finishPage()
        pageNumber++
        page = document.startPage(PdfDocument.PageInfo.Builder(WIDTH, HEIGHT, pageNumber).create())
        y = MARGIN
    }

    private fun finishPage() {
        val current = page ?: return
        current.canvas.drawText(pageNumber.toString(), WIDTH - MARGIN - 8f, HEIGHT - MARGIN / 2, muted)
        document.finishPage(current)
        page = null
    }

    private fun layout(value: String, paint: TextPaint, width: Float): StaticLayout =
        StaticLayout.Builder.obtain(value, 0, value.length, paint, width.toInt()).setAlignment(Layout.Alignment.ALIGN_NORMAL).build()

    private fun reserve(height: Float) { if (y + height > HEIGHT - MARGIN) nextPage() }

    private fun draw(layout: StaticLayout, x: Float) {
        val canvas = requireNotNull(page).canvas
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun text(value: String, paint: TextPaint) {
        val block = layout(value, paint, CONTENT)
        reserve(block.height.toFloat())
        draw(block, MARGIN)
        y += block.height + 3f
    }

    private fun section(label: Int) {
        y += 16f
        reserve(60f)
        text(string(label), heading)
        line()
    }

    private fun line() {
        requireNotNull(page).canvas.drawLine(MARGIN, y, WIDTH - MARGIN, y, rule)
        y += 5f
    }

    private fun fact(label: Int, value: String) = row(listOf(string(label), value), body, listOf(0.5f, 0.5f))

    private fun row(cells: List<String>, paint: TextPaint, widths: List<Float> = CYCLE_COLUMNS) {
        val blocks = cells.mapIndexed { index, cell -> layout(cell, paint, CONTENT * widths[index] - 6f) }
        val height = blocks.maxOf(StaticLayout::getHeight).toFloat()
        reserve(height)
        var x = MARGIN
        blocks.forEachIndexed { index, block ->
            draw(block, x)
            x += CONTENT * widths[index]
        }
        y += height + 4f
    }

    private companion object {
        const val WIDTH = 595
        const val HEIGHT = 842
        const val MARGIN = 44f
        const val CONTENT = WIDTH - 2 * MARGIN
        val CYCLE_COLUMNS = listOf(0.28f, 0.18f, 0.18f, 0.2f, 0.16f)
        const val INK = 0xFF1B1B1F.toInt()
        const val MUTED = 0xFF5B5B63.toInt()
        const val RULE = 0xFFC9C9D0.toInt()
    }
}

internal fun cycleHealthLabel(note: CycleHealthNote): Int = when (note) {
    CycleHealthNote.SHORT_CYCLES -> R.string.health_short_cycles
    CycleHealthNote.LONG_CYCLES -> R.string.health_long_cycles
    CycleHealthNote.VARIABLE_CYCLES -> R.string.health_variable_cycles
    CycleHealthNote.LONG_PERIODS -> R.string.health_long_periods
}
