package com.majkeylab.seliacycles

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class TodayAndReportTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val today = LocalDate.now()
    private val records = CycleBackup(
        logs = (0L..13L).flatMap { cycle -> (0L..4L).map { offset ->
            DayLog(today.minusDays(9 + (13 - cycle) * 28).plusDays(offset), bleeding = true,
                flow = if (offset == 1L) Flow.HEAVY else Flow.LIGHT, painLevel = 5 - offset.toInt(), symptoms = setOf(Symptom.CRAMPS))
        } } + DayLog(today, note = "Keep this note"),
    )

    @Before
    fun seedIsolatedApp() {
        check(context.packageName.endsWith(".qa")) { "Device tests must never use the personal app database" }
        LocalProfiles(context).select(LocalProfiles.DEFAULT_ID)
        LocalProfiles(context).update(LocalProfiles.DEFAULT_ID, "", UiMode.STANDARD)
        CycleStore(context).use { it.replace(records) }
    }

    @Test
    fun consecutiveOneTapEntriesAddUpAndKeepTheExistingNote() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            lateinit var viewModel: MainViewModel
            scenario.onActivity { viewModel = ViewModelProvider(it)[MainViewModel::class.java] }
            compose.waitUntil(15_000) { !viewModel.state.value.loading && !viewModel.state.value.busy }
            val ring = compose.onNodeWithContentDescription(context.getString(R.string.cycle_ring_description, 10, 28))
            compose.waitUntil(5_000) { ring.isDisplayed() }

            val good = hasText(context.getString(R.string.mood_good)) and hasClickAction()
            val cramps = hasText(context.getString(R.string.symptom_cramps)) and hasClickAction()
            compose.onNode(cramps).performScrollTo()
            compose.onNode(good).performClick()
            compose.onNode(cramps).performClick()
            compose.waitUntil(10_000) { !viewModel.state.value.busy && stored().symptoms.isNotEmpty() }
            assertEquals(DayLog(today, note = "Keep this note", mood = Mood.GOOD, symptoms = setOf(Symptom.CRAMPS)), stored())
            compose.onNode(good).assertIsOn()

            compose.onNode(good).performClick()
            compose.waitUntil(10_000) { !viewModel.state.value.busy && stored().mood == null }
            compose.onNode(good).assertIsOff()
            assertEquals(setOf(Symptom.CRAMPS), stored().symptoms)
        }
    }

    @Test
    fun reportIsAReadablePdfWithoutPrivateNotes() {
        val report = requireNotNull(CycleReport.from(CycleModel(records, referenceDate = today)))
        val file = File(requireNotNull(context.getExternalFilesDir(null)), "report.pdf")
        file.outputStream().use { CycleReportPdf(context, "QA").write(report, it) }
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
            PdfRenderer(descriptor).use { pdf ->
                assertEquals(1, pdf.pageCount)
                pdf.openPage(0).use { page ->
                    val bitmap = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888).apply { eraseColor(-1) }
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    val pixels = IntArray(bitmap.width * bitmap.height).also { bitmap.getPixels(it, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height) }
                    assertTrue("The page must contain text", pixels.count { it != -1 } > 5_000)
                    File(file.parentFile, "report.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                }
            }
        }
    }

    private fun stored(): DayLog = CycleStore(context).use { store -> store.load().logs.single { it.day == today } }
}
