package com.majkeylab.seliacycles

import android.net.Uri
import android.view.KeyEvent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import androidx.compose.ui.unit.width
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class EverydayFlowTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val today = LocalDate.now()
    private lateinit var model: MainViewModel

    @Before fun resetQaOnly() {
        check(context.packageName.endsWith(".qa")) { "Device tests must never use the personal app database" }
        LocalProfiles(context).apply { select(LocalProfiles.DEFAULT_ID); update(LocalProfiles.DEFAULT_ID, "", UiMode.STANDARD) }
        CycleStore(context).use { it.clearAll() }
    }

    @Test fun firstStartAsksForOneDateAndDrawsTheCycle() {
        launch().use { activity ->
            compose.onNodeWithText(text(R.string.setup_choose_date)).performClick()
            // The picker opens on today, so confirming it is the shortest way through.
            compose.onNodeWithText(text(R.string.choose_date_confirm)).performClick()
            activity.recreate()
            compose.onNodeWithText(text(R.string.setup_confirm)).performScrollTo().performClick()
            compose.waitUntil(10_000) { idle() && model.state.value.prediction.periodStarts == listOf(today) }
            val stored = CycleStore(context).use { it.load() }
            assertEquals((0L..4L).map(today::plusDays), stored.logs.map(DayLog::day))
            assertEquals(listOf(false) + List(4) { true }, stored.logs.map(DayLog::automaticBleeding))
            assertEquals(today, stored.settings.activePeriodStart)
            assertNull("The answer is a default, not a fixed length", stored.settings.cycleLengthOverride)
            compose.waitUntil(5_000) { ring(1, 28).isDisplayed() }
            compose.onNodeWithText(text(R.string.setup_title)).assertDoesNotExist()
        }
    }

    @Test fun startedPeriodCanBeTakenBackWithoutLosingOtherEntries() {
        val before = period(today.minusDays(27), 5) + DayLog(today, note = "Keep")
        CycleStore(context).use { it.replace(CycleBackup(before)) }
        launch().use {
            compose.onNodeWithText(text(R.string.period_start_action)).performScrollTo().performClick()
            compose.waitUntil(10_000) { idle() && model.state.value.backup.settings.activePeriodStart == today }
            compose.waitUntilAtLeastOneExists(hasText(text(R.string.undo)), 5_000)
            compose.onNodeWithText(text(R.string.undo)).performClick()
            compose.waitUntil(10_000) { idle() && model.state.value.backup.settings.activePeriodStart == null }
            assertEquals(before, CycleStore(context).use { it.load().logs })
        }
    }

    @Test fun undoRefusesAPeriodEditedMeanwhile() {
        val before = period(today.minusDays(27), 5)
        CycleStore(context).use { it.replace(CycleBackup(before)) }
        launch().use { activity ->
            activity.onActivity { model.startPeriod(today) }
            compose.waitUntil(10_000) { idle() && model.undo.value != null }
            val undo = checkNotNull(model.undo.value)
            val edited = (-1L..4L).map(today::plusDays).toSet()
            activity.onActivity { model.savePeriodDays(today, edited) }
            compose.waitUntil(10_000) { idle() && model.state.value.logsByDay[today.minusDays(1)]?.bleeding == true }
            assertNull("A later edit withdraws the offer", model.undo.value)
            activity.onActivity { model.undoPeriod(undo) }
            compose.waitUntil(10_000) { idle() && model.state.value.message == R.string.operation_failed }
            assertEquals(edited, CycleStore(context).use { it.load().logs.drop(before.size).map(DayLog::day).toSet() })
        }
    }

    @Test fun takenButtonKeepsAnUnfinishedEntry() {
        CycleStore(context).use {
            it.replace(CycleBackup(period(today.minusDays(9), 3),
                AppSettings(profile = UserProfile(lifeSituation = LifeSituation.HORMONAL_CONTRACEPTION))))
        }
        launch().use {
            compose.onNodeWithText(text(R.string.more_details)).performScrollTo().performClick()
            compose.onNodeWithText(text(R.string.note)).performScrollTo().performTextInput("Unfinished")
            context.sendBroadcast(ContraceptionReminder.takenIntent(context, LocalProfiles.DEFAULT_ID, today))
            compose.waitUntil(10_000) { idle() && model.state.value.logsByDay[today]?.contraception == ContraceptionStatus.TAKEN }
            compose.onNodeWithText("Unfinished").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText(text(R.string.save)).performClick()
            compose.waitUntil(10_000) { idle() && model.state.value.logsByDay[today]?.note == "Unfinished" }
            assertEquals(ContraceptionStatus.TAKEN, CycleStore(context).use { store -> store.load().logs.last().contraception })
        }
    }

    @Test fun aQuickEntryBehindTheOpeningEditorSurvivesItsSave() {
        CycleStore(context).use { it.replace(CycleBackup(period(today.minusDays(9), 3))) }
        launch().use { activity ->
            compose.onNodeWithText(text(R.string.more_details)).performScrollTo()
            // The editor opens from the state on screen while the quick entry is still being saved.
            activity.onActivity { model.quickLog(today) { log -> log.copy(mood = Mood.GREAT, symptoms = setOf(Symptom.CRAMPS)) } }
            compose.onNodeWithText(text(R.string.more_details)).performClick()
            compose.onNodeWithText(text(R.string.note)).performScrollTo().performTextInput("Added later")
            compose.waitUntil(10_000) { idle() && model.state.value.logsByDay[today]?.mood == Mood.GREAT }
            compose.onNodeWithText(text(R.string.save)).performClick()
            compose.waitUntil(10_000) { idle() && model.state.value.logsByDay[today]?.note == "Added later" }
            assertEquals(DayLog(today, mood = Mood.GREAT, symptoms = setOf(Symptom.CRAMPS), note = "Added later"),
                CycleStore(context).use { store -> store.load().logs.last() })
        }
    }

    @Test fun deletingADayAlsoRemovesWhatArrivedBehindTheEditor() {
        CycleStore(context).use { it.replace(CycleBackup(period(today.minusDays(9), 3))) }
        launch().use { activity ->
            compose.onNodeWithText(text(R.string.more_details)).performScrollTo().performClick()
            activity.onActivity { model.quickLog(today) { log -> log.copy(mood = Mood.LOW) } }
            compose.waitUntil(10_000) { idle() && model.state.value.logsByDay[today]?.mood == Mood.LOW }
            compose.onNodeWithText(text(R.string.delete_information)).performClick()
            compose.onNodeWithText(text(R.string.confirm_delete)).performClick()
            compose.waitUntil(10_000) { idle() && model.state.value.logsByDay[today] == null }
            assertEquals(3, CycleStore(context).use { store -> store.load().logs.size })
        }
    }

    @Test fun aProtectedExportReplacesALongerFile() {
        CycleStore(context).use { it.replace(CycleBackup(period(today, 1))) }
        val file = File(context.cacheDir, "longer.selia").apply { writeBytes(ByteArray(200_000) { 7 }) }
        try {
            launch().use { activity ->
                activity.onActivity {
                    model.prepareExport("long password")
                    model.exportMyCalendar(Uri.fromFile(file), protect = true)
                }
                compose.waitUntil(20_000) { model.state.value.exportMessage == R.string.my_calendar_export_complete }
                assertTrue(file.length() < 100_000)
                BackupCrypto.decrypt(file.readBytes(), "long password")
            }
        } finally { file.delete() }
    }

    @Test fun dockNoteEditsTheSelectedDayAndPreservesOtherData() {
        val day = today.minusDays(1)
        val entry = DayLog(day, mood = Mood.GOOD, note = "Before")
        CycleStore(context).use { it.replace(CycleBackup(period(today.minusDays(12), 5) + entry)) }
        launch().use {
            requirePhone()
            if (compose.onNode(date(day)).isDisplayed()) compose.onNode(date(day)).performClick()
            else ring(13, 28).performSemanticsAction(SemanticsActions.SetProgress) { select -> select(11f) }
            compose.waitUntil(5_000) { ring(12, 28).isDisplayed() }
            compose.onNodeWithContentDescription(text(R.string.dock_add)).performClick()
            val addNote = hasText(text(R.string.note)) and hasClickAction()
            compose.waitUntilAtLeastOneExists(addNote, 5_000)
            compose.onNode(addNote).performClick()
            val note = hasSetTextAction() and isFocused()
            compose.waitUntil(10_000) { compose.onNode(note).isDisplayed() }
            compose.onNode(note).assertIsDisplayed().performTextReplacement("After")
            compose.onNode(hasText(text(R.string.save)) and hasClickAction()).performClick()
            compose.waitUntil(10_000) { idle() && model.state.value.logsByDay[day]?.note == "After" }
            val saved = CycleStore(context).use { it.load().logs }
            assertEquals(entry.copy(note = "After"), saved.single { it.day == day })
            assertFalse(saved.any { it.day == today })
        }
    }

    @Test fun backClosesQuickActionsWithoutLeavingCalendarOrSavingInSimpleMode() {
        LocalProfiles(context).update(LocalProfiles.DEFAULT_ID, "", UiMode.SIMPLE)
        try {
            launch().use {
                requirePhone()
                compose.onNodeWithText(text(R.string.nav_history)).assertDoesNotExist()
                compose.onNodeWithText(text(R.string.nav_calendar)).performClick()
                compose.onNodeWithContentDescription(text(R.string.next_month)).performClick()
                val day = today.plusMonths(1).withDayOfMonth(12)
                compose.onNode(date(day)).performScrollTo().performClick()
                compose.onNodeWithText(text(R.string.close)).performClick()
                compose.onNodeWithContentDescription(text(R.string.dock_add)).performClick()
                val dateLabel = day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                    .withLocale(context.resources.configuration.locales[0]))
                compose.waitUntilAtLeastOneExists(hasText(dateLabel), 5_000)
                compose.onNodeWithText(text(R.string.flow_unknown)).assertIsNotEnabled()
                compose.onNodeWithText(text(R.string.note)).assertIsDisplayed()
                InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                compose.waitUntil(5_000) { compose.onAllNodesWithText(text(R.string.note)).fetchSemanticsNodes().isEmpty() }
                val selected = hasContentDescription(text(R.string.calendar_selected), substring = true)
                compose.onNode(date(day) and selected).assertIsDisplayed()
                assertTrue(CycleStore(context).use { it.load().logs.isEmpty() })
            }
        } finally {
            LocalProfiles(context).update(LocalProfiles.DEFAULT_ID, "", UiMode.STANDARD)
        }
    }

    @Test fun anEarlierDayIsLoggedFromTheWeekStrip() {
        CycleStore(context).use { it.replace(CycleBackup(period(today.minusDays(12), 5))) }
        val day = today.minusDays(1)
        launch().use {
            // On the first day of a week yesterday is one page back; the ring reaches it without paging.
            if (compose.onNode(date(day)).isDisplayed()) compose.onNode(date(day)).performClick()
            else ring(13, 28).performSemanticsAction(SemanticsActions.SetProgress) { select -> select(11f) }
            compose.waitUntil(5_000) { ring(12, 28).isDisplayed() }
            compose.onNodeWithText(text(R.string.check_in_past)).performScrollTo().assertIsDisplayed()
            compose.onNode(hasText(text(R.string.mood_good)) and hasClickAction()).performScrollTo().performClick()
            compose.waitUntil(10_000) { idle() && model.state.value.logsByDay[day]?.mood == Mood.GOOD }
            assertNull(CycleStore(context).use { store -> store.load().logs.firstOrNull { log -> log.day == today } })
            compose.onNodeWithText(text(R.string.back_to_today)).performScrollTo().performClick()
            compose.waitUntil(5_000) { ring(13, 28).isDisplayed() }
        }
    }

    @Test fun protectedBackupOpensOnlyWithItsPassword() {
        val original = CycleBackup(period(today.minusDays(5), 4) + DayLog(today, tags = setOf("Pálení očí"), symptoms = setOf(Symptom.NAUSEA)))
        val file = File(context.cacheDir, "protected.selia")
        CycleStore(context).use { it.replace(original) }
        try {
            launch().use { activity ->
                activity.onActivity {
                    model.prepareExport("long password")
                    model.exportMyCalendar(Uri.fromFile(file), protect = true)
                }
                compose.waitUntil(20_000) { idle() && file.length() > 1_000 }
                assertTrue(file.inputStream().buffered().use(BackupCrypto::isProtected))
                CycleStore(context).use { it.clearAll() }
                StoreChanges.notifyChanged()
                compose.waitUntil(10_000) { idle() && model.state.value.backup.logs.isEmpty() }

                activity.onActivity { model.inspectMyCalendar(Uri.fromFile(file)) }
                compose.waitUntil(10_000) { idle() && model.state.value.passwordRequest?.wrong == false }
                compose.onNodeWithText(text(R.string.backup_open_title)).assertIsDisplayed()
                activity.onActivity { model.inspectMyCalendar(Uri.fromFile(file), password = "wrong password") }
                compose.waitUntil(20_000) { idle() && model.state.value.passwordRequest?.wrong == true }
                assertNull(model.state.value.myCalendarPreview)
                activity.onActivity { model.inspectMyCalendar(Uri.fromFile(file), password = "long password") }
                compose.waitUntil(20_000) { idle() && model.state.value.myCalendarPreview != null }
                activity.onActivity { model.confirmMyCalendarImport(false) }
                compose.waitUntil(10_000) { idle() && model.state.value.backup.logs == original.logs }
            }
        } finally { file.delete() }
    }

    @Test fun aLostExportPasswordNeverWritesAnOpenFile() {
        CycleStore(context).use { it.replace(CycleBackup(period(today, 1))) }
        val file = File(context.cacheDir, "lost-password.selia").apply { writeText("") }
        try {
            launch().use { activity ->
                activity.onActivity { model.exportMyCalendar(Uri.fromFile(file), protect = true) }
                compose.waitUntil(10_000) { model.state.value.exportMessage == R.string.my_calendar_export_failed }
                assertEquals(0, file.length())
            }
        } finally { file.delete() }
    }

    @Test fun takenButtonRecordsTheRemindedDayAndRefreshesTheOpenApp() {
        CycleStore(context).use {
            it.replace(CycleBackup(listOf(DayLog(today, note = "Keep")),
                AppSettings(profile = UserProfile(lifeSituation = LifeSituation.HORMONAL_CONTRACEPTION))))
        }
        launch().use {
            context.sendBroadcast(ContraceptionReminder.takenIntent(context, LocalProfiles.DEFAULT_ID, today))
            compose.waitUntil(10_000) { model.state.value.logsByDay[today]?.contraception == ContraceptionStatus.TAKEN }
            assertEquals("Keep", CycleStore(context).use { store -> store.load().logs.single().note })
            // A later answer given in the app wins over an old notification.
            it.onActivity { model.quickLog(today) { log -> log.copy(contraception = ContraceptionStatus.PAUSE) } }
            compose.waitUntil(10_000) { idle() && model.state.value.logsByDay[today]?.contraception == ContraceptionStatus.PAUSE }
            val changes = StoreChanges.latest.value.number
            context.sendBroadcast(ContraceptionReminder.takenIntent(context, LocalProfiles.DEFAULT_ID, today))
            context.sendBroadcast(ContraceptionReminder.takenIntent(context, LocalProfiles.DEFAULT_ID, today.plusDays(1)))
            compose.waitUntil(10_000) { StoreChanges.latest.value.number == changes + 2 }
            assertEquals(listOf(ContraceptionStatus.PAUSE), CycleStore(context).use { store -> store.load().logs.map(DayLog::contraception) })
        }
    }

    @Test fun journalFindsAnOlderNoteAndOpensItsDayWithoutChangingIt() {
        val day = today.minusMonths(3)
        val entry = DayLog(day, note = "Čerstvý vzduch", sleepHours = 7.5)
        CycleStore(context).use { it.replace(CycleBackup(listOf(entry))) }
        launch().use {
            compose.onAllNodesWithText(text(R.string.nav_history)).onLast().performClick()
            compose.onNodeWithText(text(R.string.journal_search_action)).performScrollTo().performClick()
            compose.onNode(hasSetTextAction()).performTextInput("missing")
            compose.waitUntilAtLeastOneExists(hasText(text(R.string.journal_empty)), 5_000)
            compose.onNodeWithContentDescription(text(R.string.journal_clear)).performClick()
            compose.onNode(hasSetTextAction()).performTextInput("cerstvy")
            val result = hasText(entry.note, substring = true) and hasClickAction()
            compose.waitUntilAtLeastOneExists(result, 5_000)
            compose.onNode(result).performClick()
            compose.waitUntilAtLeastOneExists(hasText(entry.note), 5_000)
            compose.onNodeWithText(entry.note).performScrollTo().assertIsDisplayed()
            assertEquals(listOf(entry), CycleStore(context).use { it.load().logs })
        }
    }

    @Test fun extraSymptomCanBeToggledOnTodayWithoutOpeningAnEditor() {
        launch().use {
            compose.onNodeWithText(text(R.string.quick_show_all)).performScrollTo().performClick()
            compose.onNodeWithText(text(R.string.symptom_joint_pain)).performScrollTo().performClick()
            compose.waitUntil(10_000) { idle() && model.state.value.logsByDay[today]?.symptoms == setOf(Symptom.JOINT_PAIN) }
            compose.onNodeWithText(text(R.string.quick_show_less)).performScrollTo().performClick()
            compose.onNodeWithText(text(R.string.symptom_joint_pain)).performScrollTo().performClick()
            compose.waitUntil(10_000) { idle() && model.state.value.logsByDay[today] == null }
        }
    }

    private fun launch() = ActivityScenario.launch(MainActivity::class.java).also { activity ->
        activity.onActivity { model = ViewModelProvider(it)[MainViewModel::class.java] }
        compose.waitUntil(15_000) { idle() }
        assertFalse(model.state.value.loadFailed)
    }

    private fun requirePhone() = assumeTrue("The dock is only shown on phones", compose.onRoot().getUnclippedBoundsInRoot().width < WIDE_LAYOUT)
    private fun idle() = !model.state.value.loading && !model.state.value.busy
    private fun ring(day: Int, length: Int) = compose.onNodeWithContentDescription(context.getString(R.string.cycle_ring_description, day, length))
    private fun date(day: LocalDate) = hasContentDescription(day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)
        .withLocale(context.resources.configuration.locales[0])), substring = true)
    private fun period(start: LocalDate, length: Int) =
        (0L until length.toLong()).map { DayLog(start.plusDays(it), bleeding = true, flow = Flow.LIGHT) }
    private fun text(id: Int) = context.getString(id)
}
