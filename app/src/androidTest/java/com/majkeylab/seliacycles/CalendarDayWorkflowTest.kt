package com.majkeylab.seliacycles

import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class CalendarDayWorkflowTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private val date = LocalDate.of(2026, 9, 15)
    private val entry = DayLog(date, symptoms = setOf(Symptom.CRAMPS, Symptom.HEADACHE),
        mood = Mood.GOOD, sleepHours = 7.5, note = "Morning walk")
    private val logs = listOf(
        DayLog(date.minusDays(15), symptoms = setOf(Symptom.CRAMPS)),
        DayLog(date.minusDays(13), bleeding = true, flow = Flow.LIGHT, symptoms = setOf(Symptom.CRAMPS)),
        DayLog(date.minusDays(12), bleeding = true, flow = Flow.MEDIUM),
        DayLog(date.minusDays(11), bleeding = true, flow = Flow.LIGHT),
        DayLog(date.minusDays(5), symptoms = setOf(Symptom.HEADACHE)),
        entry,
        DayLog(date.plusDays(3), note = "Swimming"),
        DayLog(date.plusDays(6), symptoms = setOf(Symptom.HEADACHE), note = "Rest"),
    )

    @Before fun seedOnlyQa() {
        check(context.packageName.endsWith(".qa"))
        LocalProfiles(context).apply {
            select(LocalProfiles.DEFAULT_ID)
            update(LocalProfiles.DEFAULT_ID, "", UiMode.STANDARD)
        }
        CycleStore(context).use {
            it.clearAll()
            it.replace(CycleBackup(logs, AppSettings(theme = AppTheme.LIGHT)))
        }
    }

    private fun openFilteredMonth(scenario: ActivityScenario<MainActivity>) {
        lateinit var model: MainViewModel
        scenario.onActivity { model = ViewModelProvider(it)[MainViewModel::class.java] }
        compose.waitUntil(15_000) { !model.state.value.loading && !model.state.value.busy }
        scenario.onActivity { model.openCalendar(LocalProfiles.DEFAULT_ID, date) }
        compose.waitUntil(10_000) { compose.onAllNodesWithText(entry.note).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(text(R.string.close)).performClick()
        compose.onNodeWithContentDescription(text(R.string.calendar_filter)).performClick()
        listOf(R.string.symptom_cramps, R.string.symptom_headache, R.string.note).forEach {
            compose.onNodeWithText(text(it)).performScrollTo().performClick().assertIsSelected()
        }
        compose.onNodeWithText(text(R.string.close)).performScrollTo().performClick()
        compose.onNodeWithText(context.getString(R.string.journal_month, 5)).assertExists()
    }

    @Test fun filteredMonthAndRecordedDay() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            openFilteredMonth(scenario)
            capture("calendar")
            compose.onNode(day(date)).performScrollTo().performClick()
            compose.onNodeWithText(entry.note).assertExists()
            capture("day")
            compose.onNodeWithText(text(R.string.edit_information)).performScrollTo().performClick()
            compose.onNodeWithText(text(R.string.note)).assertExists()
            capture("editor")
        }
    }

    @Test fun eachMatchHasItsOwnLabelAndCountAndCanBeRemoved() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            openFilteredMonth(scenario)
            fun label(id: Int) = hasContentDescription(text(id), substring = true)
            val cramps = label(R.string.symptom_cramps)
            val headache = label(R.string.symptom_headache)
            val note = label(R.string.note)
            compose.onNode(day(date.minusDays(15)) and !cramps).assertExists()
            compose.onNode(day(date) and cramps and headache and note).assertExists()
            compose.onNode(day(date.minusDays(5)) and headache and !cramps and !note).assertExists()
            compose.onNode(day(date) and hasContentDescription(entry.note, substring = true)).assertDoesNotExist()
            fun chip(id: Int, count: Int) = compose.onNodeWithText(
                text(id) + " · " + context.resources.getQuantityString(R.plurals.days_value, count, count))
            chip(R.string.symptom_headache, 3).assertExists()
            chip(R.string.note, 3).assertExists()
            chip(R.string.symptom_cramps, 2).performScrollTo().performClick()
            compose.onNode(day(date) and !cramps and headache and note).assertExists()
            compose.onNodeWithText(context.getString(R.string.journal_month, 4)).assertExists()
        }
    }

    @Test fun tappingSavedSleepOpensItsFieldAndPreservesOtherEntries() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            openFilteredMonth(scenario)
            compose.onNode(day(date)).performScrollTo().performClick()
            compose.onNodeWithText(context.getString(R.string.sleep_summary, requireNotNull(entry.sleepHours)))
                .performScrollTo().performClick()
            compose.onNodeWithText(text(R.string.sleep_hours)).assertIsDisplayed().performTextReplacement("8,5")
            compose.onNodeWithText(text(R.string.save)).performClick()
            compose.waitUntil(10_000) { compose.onAllNodesWithText(text(R.string.save)).fetchSemanticsNodes().isEmpty() }
            assertEquals(logs.map { if (it.day == date) it.copy(sleepHours = 8.5) else it }, CycleStore(context).use { it.load().logs })
        }
    }

    private fun day(value: LocalDate) = hasContentDescription(value.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)
        .withLocale(context.resources.configuration.locales[0])), substring = true)

    private fun text(id: Int) = context.getString(id)

    private fun capture(name: String) {
        if (InstrumentationRegistry.getArguments().getString("dayScreenshots") != "true") return
        compose.waitForIdle()
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        try {
            File(context.getExternalFilesDir(null), "filtered-$name.png").outputStream().use {
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        } finally { bitmap.recycle() }
    }
}
