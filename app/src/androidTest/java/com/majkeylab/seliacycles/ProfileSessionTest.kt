package com.majkeylab.seliacycles

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModelStore
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileSessionTest {
    @Test
    fun aSecondWindowDoesNotKeepClearedRecordsOrADeletedProfile() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        check(context.packageName.endsWith(".qa"))
        val today = LocalDate.now()
        val profiles = LocalProfiles(context)
        val extra = profiles.create("Second window")
        CycleStore(context, extra.id).use { it.saveLog(DayLog(today, note = "Private")) }
        profiles.select(extra.id)
        val stores = ViewModelStore()
        try {
            val (main, second) = withContext(Dispatchers.Main) {
                List(2) { index -> MainViewModel(context).also { stores.put("window-$index", it) } }
            }
            suspend fun settled(model: MainViewModel, condition: (AppState) -> Boolean) =
                withTimeout(10_000) { model.state.first { !it.busy && !it.loading && condition(it) } }
            listOf(main, second).forEach { model -> settled(model) { it.logsByDay[today]?.note == "Private" } }

            withContext(Dispatchers.Main) { second.clearAll() }
            settled(second) { it.backup.logs.isEmpty() }
            settled(main) { it.backup.logs.isEmpty() }

            withContext(Dispatchers.Main) { second.deleteProfile() }
            settled(second) { it.activeProfile.id == LocalProfiles.DEFAULT_ID }
            val state = settled(main) { it.activeProfile.id == LocalProfiles.DEFAULT_ID }
            assertFalse(state.profiles.any { it.id == extra.id })
            assertFalse(state.loadFailed)
            assertFalse(context.getDatabasePath(profileDatabaseName(extra.id)).exists())

            withContext(Dispatchers.Main) { second.quickLog(today) { it.copy(mood = Mood.GOOD) } }
            settled(main) { it.logsByDay[today]?.mood == Mood.GOOD }
            Unit
        } finally {
            withContext(Dispatchers.Main) { stores.clear() }
            if (profiles.profiles().any { it.id == extra.id }) {
                context.deleteDatabase(profileDatabaseName(extra.id))
                profiles.remove(extra.id)
            }
        }
    }

    @Test
    fun queuedThemeTogglesPreserveStartedPeriod() = runBlocking {
        val application = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        check(application.packageName.endsWith(".qa"))
        val profiles = LocalProfiles(application)
        val original = profiles.selected()
        val profile = profiles.create("Settings race")
        val today = LocalDate.now()
        CycleStore(application, profile.id).use { it.saveSettings(AppSettings(theme = AppTheme.LIGHT, periodLengthOverride = 6)) }
        val viewModels = ViewModelStore()
        val model = withContext(Dispatchers.Main) {
            MainViewModel(application).also { viewModels.put("settings-race", it) }
        }
        suspend fun awaitProfile(id: String) = withTimeout(15_000) {
            model.state.first { !it.loading && !it.busy && !it.loadFailed && it.activeProfile.id == id }
        }
        try {
            awaitProfile(original.id)
            withContext(Dispatchers.Main) { model.selectProfile(profile.id) }
            awaitProfile(profile.id)
            withContext(Dispatchers.Main) {
                model.startPeriod(today)
                model.saveSettings(model.state.value.backup.settings.copy(theme = AppTheme.DARK))
                model.saveSettings(model.state.value.backup.settings.copy(theme = AppTheme.LIGHT, textScalePercent = 125))
            }
            awaitProfile(profile.id)
            CycleStore(application, profile.id).use { store ->
                val saved = store.load()
                assertEquals(today, saved.settings.activePeriodStart)
                assertEquals(AppTheme.LIGHT, saved.settings.theme)
                assertEquals(125, saved.settings.textScalePercent)
                assertEquals(6, saved.logs.count(DayLog::bleeding))
                assertEquals(1, saved.logs.count(DayLog::confirmedBleeding))
            }
            assertEquals(null, model.state.value.pendingSettings)
        } finally {
            withContext(Dispatchers.Main) { model.selectProfile(original.id) }
            awaitProfile(original.id)
            withContext(Dispatchers.Main) { viewModels.clear() }
            ReminderWorker.cancel(application, profile.id)
            application.deleteDatabase(profileDatabaseName(profile.id))
            profiles.remove(profile.id)
        }
    }

    @Test
    fun failedProfileReadBlocksWritesUntilExplicitRetrySucceeds() = runBlocking {
        val application = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        check(application.packageName.endsWith(".qa")) { "Tests must use the isolated QA application" }
        val profiles = LocalProfiles(application)
        val original = profiles.selected()
        val damaged = profiles.create("Read failure test")
        val today = LocalDate.now()
        CycleStore(application, damaged.id).use {
            it.saveLog(DayLog(today, note = "Preserve existing data"))
            it.saveSettings(AppSettings(cycleLengthOverride = 43))
            it.writableDatabase.execSQL("UPDATE settings SET theme = 'INVALID_TEST_THEME' WHERE id = 1")
        }
        val viewModels = ViewModelStore()
        val viewModel = withContext(Dispatchers.Main) {
            MainViewModel(application).also { viewModels.put("read-failure-test", it) }
        }
        suspend fun awaitProfile(id: String, failed: Boolean = false) = withTimeout(15_000) {
            viewModel.state.first { !it.loading && !it.busy && it.activeProfile.id == id && it.loadFailed == failed }
        }
        try {
            awaitProfile(original.id)
            withContext(Dispatchers.Main) { viewModel.selectProfile(damaged.id) }
            awaitProfile(damaged.id, failed = true)
            withContext(Dispatchers.Main) {
                viewModel.saveSettings(AppSettings())
                viewModel.saveLog(DayLog(today), DayLog(today, note = "Must not overwrite")).join()
                viewModel.clearAll().join()
                assertTrue(viewModel.state.value.loadFailed)
                assertEquals(R.string.operation_failed, viewModel.state.value.message)
                viewModel.retryLoad()
                // A damaged profile can fail before this call returns, so the retry is either running or finished.
                assertTrue(viewModel.state.value.loading != viewModel.state.value.loadFailed)
            }
            awaitProfile(damaged.id, failed = true)
            CycleStore(application, damaged.id).use { store ->
                store.readableDatabase.rawQuery("SELECT theme, cycle_length_override FROM settings WHERE id = 1", null).use {
                    check(it.moveToFirst())
                    assertEquals("INVALID_TEST_THEME", it.getString(0))
                    assertEquals(43, it.getInt(1))
                }
                store.writableDatabase.execSQL("UPDATE settings SET theme = ? WHERE id = 1", arrayOf(AppTheme.SYSTEM.name))
            }
            withContext(Dispatchers.Main) { viewModel.retryLoad() }
            awaitProfile(damaged.id)
            assertEquals(43, viewModel.state.value.backup.settings.cycleLengthOverride)
            assertEquals("Preserve existing data", viewModel.state.value.backup.logs.single().note)
        } finally {
            withContext(Dispatchers.Main) { viewModel.selectProfile(original.id) }
            awaitProfile(original.id)
            withContext(Dispatchers.Main) { viewModels.clear() }
            ReminderWorker.cancel(application, damaged.id)
            application.deleteDatabase(profileDatabaseName(damaged.id))
            profiles.remove(damaged.id)
        }
    }

    @Test
    fun rapidSwitchesAndStaleCallbacksKeepProfileDataIsolated() = runBlocking {
        val application = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        check(application.packageName.endsWith(".qa")) { "Tests must use the isolated QA application" }
        val profiles = LocalProfiles(application)
        val original = profiles.selected()
        val first = profiles.create("Session A")
        val second = profiles.create("Session B")
        val today = LocalDate.now()
        val viewModels = ViewModelStore()
        val output = File.createTempFile("stale-profile-export", ".txt", application.cacheDir)
        output.writeText("untouched")
        val viewModel = withContext(Dispatchers.Main) {
            MainViewModel(application).also { viewModels.put("session-test", it) }
        }
        suspend fun awaitProfile(id: String) = withTimeout(15_000) {
            viewModel.state.first { !it.loading && !it.busy && it.activeProfile.id == id }
        }
        try {
            awaitProfile(original.id)
            withContext(Dispatchers.Main) { viewModel.selectProfile(first.id) }
            awaitProfile(first.id)
            withContext(Dispatchers.Main) { viewModel.saveLog(DayLog(today), DayLog(today, note = "A only")) }
            awaitProfile(first.id)
            withContext(Dispatchers.Main) {
                viewModel.selectProfile(second.id)
                viewModel.saveLog(DayLog(today), DayLog(today, note = "Rejected during switch"))
                viewModel.selectProfile(first.id)
                viewModel.selectProfile(second.id)
            }
            awaitProfile(second.id)
            assertEquals(emptyList<DayLog>(), viewModel.state.value.backup.logs)
            withContext(Dispatchers.Main) { viewModel.saveLog(DayLog(today), DayLog(today, note = "B only")) }
            awaitProfile(second.id)
            withContext(Dispatchers.Main) {
                viewModel.inspectMyCalendar(Uri.fromFile(output), first.id).join()
                assertEquals(R.string.operation_failed, viewModel.state.value.message)
                assertEquals(null, viewModel.state.value.myCalendarPreview)
                viewModel.exportMyCalendar(Uri.fromFile(output), first.id).join()
                assertEquals(R.string.operation_failed, viewModel.state.value.message)
                val settings = viewModel.state.value.backup.settings
                viewModel.saveSettings(settings.copy(reminderEnabled = true), first.id)
                assertEquals(settings, viewModel.state.value.backup.settings)
                viewModel.inspectMyCalendar(Uri.fromFile(output), null).join()
                assertEquals(R.string.operation_failed, viewModel.state.value.message)
                viewModel.selectProfile("not-a-profile")
                assertEquals(second.id, viewModel.state.value.activeProfile.id)
            }
            assertEquals("untouched", output.readText())
            // A valid request can still fail after selecting a destination.
            withContext(Dispatchers.Main) {
                val impossiblePath = File(output, "private-export-test.pc")
                viewModel.exportMyCalendar(Uri.fromFile(impossiblePath), second.id).join()
            }
            awaitProfile(second.id)
            assertEquals(R.string.my_calendar_export_failed, viewModel.state.value.visibleMessage)
            // An edit can queue behind a document provider while its export is still in progress.
            withContext(Dispatchers.Main) {
                viewModel.consumeMessage(R.string.my_calendar_export_failed)
                val export = viewModel.exportMyCalendar(Uri.fromFile(File(output, "blocked.pc")), second.id)
                viewModel.saveSettings(viewModel.state.value.backup.settings.copy(cycleLengthOverride = 36))
                export.join()
            }
            awaitProfile(second.id)
            assertEquals(36, viewModel.state.value.backup.settings.cycleLengthOverride)
            assertEquals(R.string.my_calendar_export_failed, viewModel.state.value.visibleMessage)
            withContext(Dispatchers.Main) {
                viewModel.consumeMessage(R.string.operation_failed)
                assertEquals(R.string.my_calendar_export_failed, viewModel.state.value.visibleMessage)
                viewModel.consumeMessage(R.string.my_calendar_export_failed)
            }
            assertEquals(null, viewModel.state.value.visibleMessage)
            withContext(Dispatchers.Main) {
                viewModel.exportMyCalendar(Uri.fromFile(output), second.id).join()
            }
            assertEquals(false, viewModel.state.value.busy)
            assertEquals(R.string.my_calendar_export_complete, viewModel.state.value.visibleMessage)
            val saved = output.inputStream().use { MyCalendarImporter(application).inspect(it).seliaTransfer }
            assertEquals("B only", saved?.backup?.logs?.single()?.note)
            assertEquals(36, saved?.backup?.settings?.cycleLengthOverride)
            CycleStore(application, first.id).use { assertEquals("A only", it.load().logs.single().note) }
            CycleStore(application, second.id).use { assertEquals("B only", it.load().logs.single().note) }
        } finally {
            withContext(Dispatchers.Main) { viewModel.selectProfile(original.id) }
            awaitProfile(original.id)
            withContext(Dispatchers.Main) { viewModels.clear() }
            listOf(first, second).forEach {
                ReminderWorker.cancel(application, it.id)
                application.deleteDatabase(profileDatabaseName(it.id))
                profiles.remove(it.id)
            }
            output.delete()
        }
    }
}
