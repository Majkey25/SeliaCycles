package com.majkeylab.seliacycles

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.time.LocalDate
import java.time.YearMonth
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.test.fail

class MyCalendarExportTest {
    @Test
    fun `appearance version four round trips while older payloads keep their versions`() {
        val original = SeliaTransfer(CycleBackup(emptyList(), AppSettings()), emptyList())
        val appearance = original.copy(backup = original.backup.copy(settings = AppSettings(
            palette = AppPalette.MINT, darkPalette = AppPalette.AMOLED, textScalePercent = 130,
            customPalette = CustomPalette(backgroundRgb = 0xFAFAFA, surfaceRgb = 0xF0F0F0, textRgb = 0x222222),
        )))
        val day = LocalDate.of(2026, 10, 7)
        val versions = listOf(original,
            original.copy(backup = original.backup.copy(logs = listOf(DayLog(day, bleeding = true, flow = Flow.UNKNOWN, automaticBleeding = true)))),
            original.copy(backup = original.backup.copy(settings = AppSettings(contraceptionReminderEnabled = true))),
            appearance,
            original.copy(backup = original.backup.copy(settings = AppSettings(reminderMinute = 5))),
            original.copy(backup = original.backup.copy(logs = listOf(DayLog(day, symptoms = setOf(Symptom.HOT_FLASHES), tags = setOf("Vlastní", "Druhý"))))))
        versions.forEachIndexed { index, transfer ->
            val bytes = SeliaBackupCodec.encode(transfer)
            DataInputStream(ByteArrayInputStream(bytes)).use { input ->
                input.readInt()
                assertEquals(index + 1, input.readInt())
            }
            assertEquals(transfer, SeliaBackupCodec.decode(bytes))
        }
    }

    @Test
    fun `Selia payload accepts exactly five MiB and rejects an extra byte with or without snapshots`() {
        val day = DayLog.MIN_DATE
        val backup = CycleBackup(List(CycleBackup.MAX_LOGS) { DayLog(day.plusDays(it.toLong())) })
        val snapshot = ForecastSnapshot(YearMonth.from(day), day, day, day, 5, false)

        fun payload(size: Int, snapshots: List<ForecastSnapshot>): SeliaTransfer {
            val noteBytes = size - SeliaBackupCodec.encode(SeliaTransfer(backup, snapshots)).size
            val logs = backup.logs.mapIndexed { index, log ->
                val length = (noteBytes - index * DayLog.MAX_NOTE_LENGTH).coerceIn(0, DayLog.MAX_NOTE_LENGTH)
                log.copy(note = "x".repeat(length))
            }
            return SeliaTransfer(CycleBackup(logs), snapshots)
        }

        val limit = 5 * 1024 * 1024
        val exact = payload(limit, listOf(snapshot))
        val bytes = SeliaBackupCodec.encode(exact)
        assertEquals(limit, bytes.size)
        assertEquals(exact, SeliaBackupCodec.decode(bytes))
        for (snapshots in listOf(emptyList(), listOf(snapshot))) {
            val oversized = payload(limit + 1, snapshots)
            assertFailsWith<IllegalArgumentException> { SeliaBackupCodec.encode(oversized) }
        }
    }

    @Test
    fun `oversized multibyte notes stop encoding before snapshots are read`() {
        val note = "界".repeat(DayLog.MAX_NOTE_LENGTH)
        val logs = List(2_000) { DayLog(DayLog.MIN_DATE.plusDays(it.toLong()), note = note) }
        val snapshots = object : AbstractList<ForecastSnapshot>() {
            override val size = 1
            override fun get(index: Int): ForecastSnapshot = fail("Read past oversized notes")
        }

        assertFailsWith<IllegalArgumentException> {
            SeliaBackupCodec.encode(SeliaTransfer(CycleBackup(logs), snapshots))
        }
    }

    @Test
    fun `maximum supported history fits the backup entry limit`() {
        val logs = List(CycleBackup.MAX_LOGS) { index ->
            DayLog(DayLog.MIN_DATE.plusDays(index.toLong()), note = "note")
        }

        val chunks = MyCalendarExportMapper.noteChunks(logs)

        assertTrue(chunks.size <= MyCalendarExportMapper.MAX_NOTE_FILES)
        assertEquals(CycleBackup.MAX_LOGS, chunks.sumOf(List<MyCalendarNoteRow>::size))
    }

    @Test
    fun `container writer matches the generation 7 envelope`() {
        val database = "SQLite format 3\u0000test".encodeToByteArray()
        val output = ByteArrayOutputStream()

        MyCalendarContainerWriter.write(database, output)

        val container = MyCalendarContainerReader.read(ByteArrayInputStream(output.toByteArray()))
        assertContentEquals(database, container.database)
        assertEquals("7", container.generation)
    }

    @Test
    fun `container writer refuses an unreadable entry count`() {
        val database = "SQLite format 3\u0000test".encodeToByteArray()
        val sidecars = (1..29).associate { index -> "$index.extra" to byteArrayOf() }
        val output = ByteArrayOutputStream()

        assertFailsWith<IllegalArgumentException> {
            MyCalendarContainerWriter.write(database, output, sidecars)
        }
        assertEquals(0, output.size())
    }

    @Test
    fun `container writer counts metadata toward the expanded size before writing`() {
        val database = ByteArray(MyCalendarContainerReader.MAX_DATABASE_BYTES)
        "SQLite format 3\u0000".encodeToByteArray().copyInto(database)
        val output = ByteArrayOutputStream()

        assertFailsWith<IllegalArgumentException> {
            MyCalendarContainerWriter.write(database, output, mapOf("1.note" to database))
        }
        assertEquals(0, output.size())
    }

    @Test
    fun `My Calendar sidecar encoding is symmetric`() {
        val json = """[{"period":5,"date_str":"2026-08-31"}]"""
        val encoded = encryptedMyCalendarJson(json)

        assertEquals(json, encryptedMyCalendarJson(encoded.decodeToString()).decodeToString())
    }

    @Test
    fun `Selia payload preserves every local field`() {
        val day = LocalDate.of(2026, 8, 31)
        val transfer = SeliaTransfer(
            backup = CycleBackup(
                logs = listOf(DayLog(
                    day = day,
                    bleeding = true,
                    spotting = true,
                    flow = Flow.HEAVY,
                    mood = Mood.GOOD,
                    symptoms = setOf(Symptom.CRAMPS, Symptom.BACKACHE),
                    note = "private",
                    weightKg = 68.5,
                    temperatureC = 36.7,
                    sleepHours = 7.5,
                    intimacy = Intimacy.PROTECTED,
                    cervicalMucus = CervicalMucus.EGG_WHITE,
                    ovulationTest = TestResult.POSITIVE,
                    pregnancyTest = TestResult.NEGATIVE,
                    painLevel = 7,
                    energy = WellbeingLevel.LOW,
                    stress = WellbeingLevel.HIGH,
                    activity = ActivityLevel.MODERATE,
                    medication = MedicationStatus.TAKEN,
                    importedDetails = "source=kept",
                    tags = setOf("Own symptom"),
                )),
                settings = AppSettings(
                    cycleLength = 31,
                    periodLength = 6,
                    cycleLengthOverride = 32,
                    periodLengthOverride = 6,
                    activePeriodStart = day,
                    theme = AppTheme.DARK,
                    palette = AppPalette.CUSTOM,
                    customPalette = CustomPalette(1, 2, 3, 4),
                    profile = UserProfile(20, 172, 50.0, TrackingGoal.TRYING_TO_CONCEIVE),
                ),
            ),
            snapshots = listOf(ForecastSnapshot(
                month = YearMonth.of(2026, 8),
                periodStart = day,
                earliestStart = day.minusDays(2),
                latestStart = day.plusDays(2),
                periodLength = 6,
                reconstructed = false,
            )),
        )

        val decoded = SeliaBackupCodec.decode(SeliaBackupCodec.encode(transfer))

        assertEquals(transfer, decoded)
    }

    @Test
    fun `export mapper emits completed period runs and common notes`() {
        val start = LocalDate.of(2026, 8, 1)
        val logs = listOf(
            DayLog(start, bleeding = true, flow = Flow.MEDIUM),
            DayLog(start.plusDays(1), bleeding = true, flow = Flow.HEAVY, note = "kept", weightKg = 60.0),
            DayLog(start.plusDays(30), bleeding = true, flow = Flow.LIGHT),
        )

        assertEquals(
            listOf(MyCalendarPeriodRow(20260801, 2), MyCalendarPeriodRow(20260831, 1)),
            MyCalendarExportMapper.periodRows(logs),
        )
        assertEquals("kept", MyCalendarExportMapper.noteRows(logs).single().note)
    }
}
