package com.majkeylab.seliacycles

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.test.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class CycleStoreImportTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val future = LocalDate.now().plusDays(2)

    @Test
    fun `compatible import preserves local automatic days and adds missing notes`() {
        val local = DayLog(future, bleeding = true, flow = Flow.LIGHT, automaticBleeding = true)
        val next = local.copy(day = future.plusDays(1), flow = Flow.UNKNOWN)
        val preview = MyCalendarTransformer.transform(
            generation = null,
            periods = listOf(MyCalendarPeriodRow(future.format(DateTimeFormatter.BASIC_ISO_DATE).toInt(), 3)),
            notes = listOf(MyCalendarNoteRow(next.day.format(DateTimeFormatter.BASIC_ISO_DATE).toInt(), note = "Imported")),
        )

        CycleStore(context).use { store ->
            store.replaceLogs(listOf(local, next))
            store.mergeImported(preview.logs)
        }

        assertEquals(listOf(local, next.copy(note = "Imported")), CycleStore(context).use { it.load().logs })
    }

    @Test
    fun `Selia restore confirms past automatic days but keeps future edits`() {
        val local = DayLog(future, bleeding = true, flow = Flow.MEDIUM, automaticBleeding = true, note = "Local")
        val past = local.copy(day = future.minusDays(7), flow = Flow.UNKNOWN)
        val automatic = DayLog(future.plusDays(1), bleeding = true, flow = Flow.UNKNOWN, automaticBleeding = true)
        val incoming = listOf(
            past.copy(automaticBleeding = false, flow = Flow.HEAVY, note = "Backup"),
            local.copy(automaticBleeding = false, flow = Flow.HEAVY, note = "Backup"),
            automatic,
        )

        CycleStore(context).use { store ->
            store.replaceLogs(listOf(past, local))
            store.mergeTransfer(SeliaTransfer(CycleBackup(incoming), emptyList()), restoreSettings = false)
        }

        val confirmed = past.copy(automaticBleeding = false, flow = Flow.HEAVY)
        assertEquals(listOf(confirmed, local, automatic), CycleStore(context).use { it.load().logs })
    }
}
