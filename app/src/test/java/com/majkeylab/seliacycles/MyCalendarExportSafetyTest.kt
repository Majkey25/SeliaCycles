package com.majkeylab.seliacycles

import android.content.ContextWrapper
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class MyCalendarExportSafetyTest {
    private val context get() = RuntimeEnvironment.getApplication()

    private fun history(days: Int): SeliaTransfer {
        val note = "\"x\"\n".repeat(100)
        return SeliaTransfer(CycleBackup(List(days) { index ->
            DayLog(DayLog.MIN_DATE.plusDays(index.toLong()), note = note)
        }), emptyList())
    }

    @Test
    fun `oversized payloads are rejected before creating a temporary database`() = runBlocking {
        val note = "界".repeat(DayLog.MAX_NOTE_LENGTH)
        val transfer = SeliaTransfer(CycleBackup(List(2_000) { index ->
            DayLog(DayLog.MIN_DATE.plusDays(index.toLong()), note = note)
        }), emptyList())
        val unavailable = File.createTempFile("occupied", ".tmp", context.cacheDir)
        try {
            val noCache = object : ContextWrapper(context) {
                override fun getApplicationContext() = this
                override fun getCacheDir(): File = unavailable
            }
            val error = assertFailsWith<MyCalendarExportLimit> {
                MyCalendarExporter(noCache).write(transfer) { fail("Destination opened") }
            }
            assertEquals("TideDiary backup is too large", error.message)
        } finally {
            unavailable.delete()
        }
    }

    @Test
    fun `oversized expanded notes fail before opening the destination`() = runBlocking {
        val transfer = history(CycleBackup.MAX_LOGS)
        val error = assertFailsWith<MyCalendarExportLimit> {
            MyCalendarExporter(context).write(transfer) { fail("Destination opened") }
        }
        assertEquals("Backup expands too large", error.message)
    }

    @Test
    fun `a large supported export restores all notes`() = runBlocking {
        val transfer = history(9_000)
        val output = ByteArrayOutputStream()
        MyCalendarExporter(context).write(transfer) { output }

        val restored = MyCalendarImporter(context).inspect(output.toByteArray().inputStream())
        assertEquals(transfer, restored.seliaTransfer)
    }

    @Test
    fun `cancelling while a provider opens closes it without sending the backup`() = runBlocking {
        val output = object : ByteArrayOutputStream() {
            var closed = false
            override fun close() { closed = true }
        }
        val export = launch {
            MyCalendarExporter(context).write(history(1)) {
                cancel()
                output
            }
        }
        export.join()
        assertTrue(export.isCancelled)
        assertTrue(output.closed)
        assertEquals(0, output.size())
    }

    @Test
    fun `a destination close failure fails the export`() = runBlocking<Unit> {
        val output = object : ByteArrayOutputStream() {
            override fun close() = throw IOException("Cannot finalize document")
        }
        assertFailsWith<IOException> {
            MyCalendarExporter(context).write(history(1)) { output }
        }
    }
}
