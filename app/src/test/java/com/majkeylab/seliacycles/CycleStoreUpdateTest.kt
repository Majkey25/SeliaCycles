package com.majkeylab.seliacycles

import android.database.sqlite.SQLiteDatabase
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class CycleStoreUpdateTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val today = LocalDate.now()

    @Test
    fun `quick entries build on the stored day and an emptied day disappears`() {
        CycleStore(context).use { store ->
            store.saveLog(DayLog(today, note = "Keep", temperatureC = 36.5))
            store.updateLog(today) { it.copy(mood = Mood.GOOD) }
            store.updateLog(today) { it.copy(symptoms = it.symptoms + Symptom.CRAMPS) }
            assertEquals(DayLog(today, note = "Keep", temperatureC = 36.5, mood = Mood.GOOD, symptoms = setOf(Symptom.CRAMPS)),
                store.load().logs.single())
            store.updateLog(today.minusDays(1)) { it.copy(mood = Mood.LOW) }
            store.updateLog(today.minusDays(1)) { it.copy(mood = null) }
            assertEquals(listOf(today), store.load().logs.map(DayLog::day))
            assertFailsWith<IllegalArgumentException> { store.updateLog(today) { it.copy(day = today.minusDays(3)) } }
            assertEquals(1, store.load().logs.size)
        }
    }

    @Test
    fun `replacing records changes only the rows that differ`() {
        val logs = (0L..20L).map { DayLog(today.minusDays(it), note = "Day $it") }.sortedBy(DayLog::day)
        CycleStore(context).use { store ->
            store.replaceLogs(logs)
            store.writableDatabase.execSQL("CREATE TEMP TABLE writes (day INTEGER)")
            store.writableDatabase.execSQL("CREATE TEMP TRIGGER inserted AFTER INSERT ON day_logs BEGIN INSERT INTO writes VALUES (NEW.day); END")
            val edited = logs.drop(2).map { if (it.day == today) it.copy(note = "Changed") else it } +
                DayLog(today.plusDays(1), note = "New")
            store.replaceLogs(edited)
            assertEquals(edited, store.load().logs)
            val written = store.readableDatabase.rawQuery("SELECT day FROM writes ORDER BY day", null).use { cursor ->
                buildList { while (cursor.moveToNext()) add(LocalDate.ofEpochDay(cursor.getLong(0))) }
            }
            assertEquals(listOf(today, today.plusDays(1)), written)
        }
    }

    @Test
    fun `version thirteen upgrade keeps a changed luteal phase manual`() {
        listOf(14 to true, 12 to false).forEach { (length, automatic) ->
            val id = java.util.UUID.randomUUID().toString()
            val original = CycleBackup(listOf(DayLog(today, note = "Preserve")), AppSettings(lutealPhaseLength = length, reminderEnabled = true))
            CycleStore(context, id).use { it.replace(original) }
            SQLiteDatabase.openDatabase(context.getDatabasePath(profileDatabaseName(id)).path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
                val columns = db.rawQuery("SELECT * FROM settings", null).use { it.columnNames.toList() } - setOf("reminder_minute", "luteal_automatic")
                db.execSQL("CREATE TABLE old_settings AS SELECT ${columns.joinToString()} FROM settings")
                db.execSQL("DROP TABLE settings")
                db.execSQL("ALTER TABLE old_settings RENAME TO settings")
                val logColumns = db.rawQuery("SELECT * FROM day_logs", null).use { it.columnNames.toList() } - "tags"
                db.execSQL("CREATE TABLE old_logs AS SELECT ${logColumns.joinToString()} FROM day_logs")
                db.execSQL("DROP TABLE day_logs")
                db.execSQL("ALTER TABLE old_logs RENAME TO day_logs")
                db.version = 13
            }
            CycleStore(context, id).use {
                assertEquals(original.copy(settings = original.settings.copy(lutealPhaseAutomatic = automatic)), it.load())
                assertEquals(9 * 60, it.load().settings.reminderMinute)
            }
        }
    }

    @Test
    fun `version fourteen upgrade keeps every record and accepts own symptoms`() {
        val id = java.util.UUID.randomUUID().toString()
        val original = CycleBackup(listOf(DayLog(today.minusDays(1), bleeding = true, flow = Flow.HEAVY, note = "Line\nbreak"),
            DayLog(today, symptoms = setOf(Symptom.CRAMPS), contraception = ContraceptionStatus.TAKEN)), AppSettings(reminderMinute = 600))
        CycleStore(context, id).use { it.replace(original) }
        SQLiteDatabase.openDatabase(context.getDatabasePath(profileDatabaseName(id)).path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            val logColumns = db.rawQuery("SELECT * FROM day_logs", null).use { it.columnNames.toList() } - "tags"
            db.execSQL("CREATE TABLE old_logs AS SELECT ${logColumns.joinToString()} FROM day_logs")
            db.execSQL("DROP TABLE day_logs")
            db.execSQL("ALTER TABLE old_logs RENAME TO day_logs")
            db.version = 14
        }
        CycleStore(context, id).use { store ->
            assertEquals(original, store.load())
            store.saveLog(DayLog(today.minusDays(9), tags = setOf("Pálení očí", "Studené ruce")))
        }
        CycleStore(context, id).use { assertEquals(setOf("Pálení očí", "Studené ruce"), it.load().logs.first().tags) }
    }

    @Test
    fun `backup keeps new settings and reads older versions with their meaning`() {
        listOf(
            AppSettings(),
            AppSettings(reminderMinute = 7 * 60 + 5),
            AppSettings(lutealPhaseLength = 12),
            AppSettings(lutealPhaseLength = 12, lutealPhaseAutomatic = false),
            AppSettings(lutealPhaseAutomatic = false, textScalePercent = 120),
        ).forEach { settings ->
            val transfer = SeliaTransfer(CycleBackup(listOf(DayLog(today, note = "Selia")), settings), emptyList())
            assertEquals(transfer, SeliaBackupCodec.decode(SeliaBackupCodec.encode(transfer)))
        }
        // A manual luteal phase needs no new field, so older app versions can still read that backup.
        val manual = SeliaBackupCodec.encode(SeliaTransfer(CycleBackup(settings = AppSettings(lutealPhaseLength = 12, lutealPhaseAutomatic = false)), emptyList()))
        assertEquals(1, java.nio.ByteBuffer.wrap(manual).getInt(4))
    }
}
