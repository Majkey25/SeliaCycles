package com.majkeylab.seliacycles

import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import org.junit.After
import org.junit.Rule
import org.junit.Test

class StoreScreenshotsTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val originalLocales = AppCompatDelegate.getApplicationLocales()

    @After
    fun restoreAppLocale() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            AppCompatDelegate.setApplicationLocales(originalLocales)
        }
    }

    @Test
    fun captureRealScreensWithSyntheticRecords() {
        check(context.packageName.endsWith(".qa"))
        val locale = InstrumentationRegistry.getArguments().getString("storeLocale", "en")
        check(locale in listOf("en", "cs"))
        val today = LocalDate.now()
        LocalProfiles(context).apply {
            select(LocalProfiles.DEFAULT_ID)
            update(LocalProfiles.DEFAULT_ID, "", UiMode.STANDARD)
        }
        val lengths = listOf(28L, 29L, 27L, 28L, 30L, 28L)
        val starts = lengths.runningFold(today.minusDays(12 + lengths.sum())) { start, length -> start.plusDays(length) }
        val own = if (locale == "cs") "Studené ruce" else "Cold hands"
        val logs = starts.flatMapIndexed { cycle, start ->
            val end = starts.getOrNull(cycle + 1) ?: today.plusDays(1)
            generateSequence(start) { it.plusDays(1) }.takeWhile { it < end }.map { day ->
                val offset = ChronoUnit.DAYS.between(start, day).toInt()
                val left = if (cycle == starts.lastIndex) Int.MAX_VALUE else ChronoUnit.DAYS.between(day, end).toInt()
                val bleeding = offset < 5
                DayLog(day, bleeding = bleeding,
                    flow = if (!bleeding) Flow.NONE else if (offset in 1..2) Flow.HEAVY else Flow.LIGHT,
                    symptoms = buildSet {
                        if (offset < 2) add(Symptom.CRAMPS)
                        if (offset == 2 && cycle % 2 == 0) add(Symptom.BACKACHE)
                        if (left in 2..4) add(Symptom.BLOATING)
                        if (left == 3 || left == 5) add(Symptom.CRAVINGS)
                    },
                    tags = if (left in 1..2) setOf(own) else emptySet(),
                    painLevel = if (offset < 2) 5 - offset else null,
                    temperatureC = 36.4 + (offset * 7 % 5) / 100.0 + if (left <= 13) 0.32 else 0.0,
                    sleepHours = 7.0 + (offset * 5 % 4) / 2.0,
                    mood = listOf(Mood.GOOD, Mood.GREAT, Mood.OKAY)[offset % 3])
            }.toList()
        }
        val yesterday = today.minusDays(1)
        CycleStore(context).use { store ->
            store.clearAll()
            store.replace(CycleBackup(logs.map { log ->
                if (log.day != yesterday) log else log.copy(mood = Mood.GREAT, energy = WellbeingLevel.HIGH, symptoms = setOf(Symptom.HEADACHE),
                    note = if (locale == "cs") "Dlouhá procházka v lese." else "Long walk in the forest.")
            }, AppSettings(theme = AppTheme.LIGHT)))
        }
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            lateinit var viewModel: MainViewModel
            scenario.onActivity { viewModel = ViewModelProvider(it)[MainViewModel::class.java] }
            // Since Android 13 the system applies the language, and only an existing activity can ask for it.
            scenario.onActivity { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(locale)) }
            compose.waitUntil(15_000) { !viewModel.state.value.loading && !viewModel.state.value.busy }
            compose.waitUntil(15_000) {
                var language = ""
                scenario.onActivity { language = it.resources.configuration.locales[0].language }
                language == locale && compose.onAllNodesWithText(text(R.string.check_in_title)).fetchSemanticsNodes().isNotEmpty()
            }
            Thread.sleep(1_000)
            capture("01-today.png")
            navigate(R.string.nav_calendar)
            capture("02-calendar.png")
            val fullDate = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(Locale.forLanguageTag(locale))
            openDay(yesterday.format(fullDate))
            capture("03-day.png")
            compose.onNodeWithText(text(R.string.close)).performClick()
            navigate(R.string.nav_history)
            capture("04-history.png")
            compose.onNodeWithText(text(R.string.journal_search_action)).performScrollTo().performClick()
            compose.waitUntil(10_000) {
                compose.onAllNodesWithText(if (locale == "cs") "Dlouhá procházka" else "Long walk", substring = true)
                    .fetchSemanticsNodes().isNotEmpty()
            }
            capture("09-journal.png")
            compose.onNodeWithContentDescription(text(R.string.close)).performClick()
            compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex))
                .performScrollToNode(hasText(text(R.string.personal_patterns_notice)))
            capture("05-symptoms.png")
            navigate(R.string.nav_calendar)
            compose.onNodeWithText(text(R.string.calendar_add_period)).performScrollTo().performClick()
            capture("06-period-editor.png")
            compose.onNodeWithText(text(R.string.cancel)).performClick()
            compose.onAllNodesWithText(text(R.string.discard_changes)).fetchSemanticsNodes().takeIf { it.isNotEmpty() }
                ?.let { compose.onNodeWithText(text(R.string.discard_changes)).performClick() }
            navigate(R.string.nav_today)
            compose.onNodeWithText(text(R.string.self_care_dashboard_body)).performScrollTo().performClick()
            compose.onNodeWithText(text(R.string.care_for_you)).assertIsDisplayed()
            capture("07-self-care.png")
            compose.onNodeWithContentDescription(text(R.string.close)).performScrollTo().performClick()
            navigate(R.string.nav_settings)
            capture("08-settings.png")
        }
    }

    private fun openDay(date: String) {
        if (compose.onAllNodes(hasContentDescription(date, substring = true)).fetchSemanticsNodes().isEmpty()) {
            compose.onNodeWithContentDescription(text(R.string.previous_month)).performClick()
        }
        compose.onAllNodes(hasContentDescription(date, substring = true)).onFirst().performClick()
    }

    private fun navigate(label: Int) {
        compose.onAllNodesWithText(text(label)).onLast().performClick()
        compose.waitForIdle()
    }

    private fun text(id: Int): String {
        val locale = InstrumentationRegistry.getArguments().getString("storeLocale", "en")
        val configuration = Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(locale)) }
        return context.createConfigurationContext(configuration).getString(id)
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val bitmap = requireNotNull(InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot())
        try {
            val locale = InstrumentationRegistry.getArguments().getString("storeLocale", "en")
            val directory = File(context.getExternalFilesDir(null), "store-$locale").apply { check(isDirectory || mkdirs()) }
            File(directory, name).outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        } finally {
            bitmap.recycle()
        }
    }
}
