package com.majkeylab.seliacycles

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.DatabaseUtils
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

internal fun hasLogCapacity(existingCount: Long, replacing: Boolean): Boolean =
    replacing || existingCount < CycleBackup.MAX_LOGS

internal fun mergedTransferSettings(current: AppSettings, incoming: AppSettings): AppSettings =
    incoming.copy(partnerViewEnabled = current.partnerViewEnabled,
        reminderEnabled = current.reminderEnabled,
        contraceptionReminderEnabled = current.contraceptionReminderEnabled)

class CycleStore(context: Context, profileId: String = LocalProfiles.DEFAULT_ID) :
    SQLiteOpenHelper(context, profileDatabaseName(profileId), null, DATABASE_VERSION) {
    override fun onCreate(database: SQLiteDatabase) {
        database.execSQL(
            """
            CREATE TABLE day_logs (
                day INTEGER PRIMARY KEY,
                bleeding INTEGER NOT NULL CHECK (bleeding IN (0, 1)),
                flow TEXT NOT NULL,
                mood TEXT,
                symptoms TEXT NOT NULL,
                note TEXT NOT NULL,
                weight_kg REAL,
                temperature_c REAL,
                sleep_hours REAL,
                intimacy TEXT,
                imported_details TEXT NOT NULL,
                spotting INTEGER NOT NULL CHECK (spotting IN (0, 1)),
                cervical_mucus TEXT,
                ovulation_test TEXT,
                pregnancy_test TEXT,
                pain_level INTEGER CHECK (pain_level BETWEEN 0 AND 10),
                energy TEXT,
                stress TEXT,
                activity TEXT,
                medication TEXT,
                contraception TEXT,
                automatic_bleeding INTEGER NOT NULL DEFAULT 0 CHECK (automatic_bleeding IN (0, 1)),
                tags TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent(),
        )
        database.execSQL(
            """
            CREATE TABLE settings (
                id INTEGER PRIMARY KEY CHECK (id = 1),
                cycle_length INTEGER NOT NULL,
                period_length INTEGER NOT NULL,
                first_day TEXT NOT NULL,
                predictions INTEGER NOT NULL CHECK (predictions IN (0, 1)),
                reminder INTEGER NOT NULL CHECK (reminder IN (0, 1)),
                reminder_days INTEGER NOT NULL,
                theme TEXT NOT NULL,
                partner_view INTEGER NOT NULL CHECK (partner_view IN (0, 1)),
                palette TEXT NOT NULL,
                luteal_phase INTEGER NOT NULL,
                custom_primary INTEGER NOT NULL,
                custom_secondary INTEGER NOT NULL,
                custom_tertiary INTEGER NOT NULL,
                custom_entry INTEGER NOT NULL,
                profile_age INTEGER,
                profile_height INTEGER,
                profile_weight REAL,
                profile_goal TEXT NOT NULL,
                life_situation TEXT NOT NULL,
                show_phase_guidance INTEGER NOT NULL CHECK (show_phase_guidance IN (0, 1)),
                show_self_care INTEGER NOT NULL CHECK (show_self_care IN (0, 1)),
                show_cycle_details INTEGER NOT NULL CHECK (show_cycle_details IN (0, 1)),
                simple_mode INTEGER NOT NULL CHECK (simple_mode IN (0, 1)),
                cycle_length_override INTEGER,
                period_length_override INTEGER,
                active_period_start INTEGER,
                contraception_reminder INTEGER NOT NULL DEFAULT 0 CHECK (contraception_reminder IN (0, 1)),
                contraception_minute INTEGER NOT NULL DEFAULT 1200 CHECK (contraception_minute BETWEEN 0 AND 1439),
                dark_palette TEXT,
                text_scale INTEGER NOT NULL DEFAULT 100 CHECK (text_scale BETWEEN 85 AND 140),
                custom_background INTEGER,
                custom_surface INTEGER,
                custom_text INTEGER,
                reminder_minute INTEGER NOT NULL DEFAULT 540 CHECK (reminder_minute BETWEEN 0 AND 1439),
                luteal_automatic INTEGER NOT NULL DEFAULT 1 CHECK (luteal_automatic IN (0, 1))
            )
            """.trimIndent(),
        )
        database.insertOrThrow("settings", null, settingsValues(AppSettings()))
        createForecastSnapshotsTable(database)
    }

    override fun onUpgrade(database: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Later steps read whole rows, so the newest columns must exist before any of them runs.
        if (oldVersion < 15) database.execSQL("ALTER TABLE day_logs ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
        if (oldVersion < 14) {
            database.execSQL("ALTER TABLE settings ADD COLUMN reminder_minute INTEGER NOT NULL DEFAULT 540 CHECK (reminder_minute BETWEEN 0 AND 1439)")
            database.execSQL("ALTER TABLE settings ADD COLUMN luteal_automatic INTEGER NOT NULL DEFAULT 1 CHECK (luteal_automatic IN (0, 1))")
        }
        if (oldVersion < 13) {
            database.execSQL("ALTER TABLE settings ADD COLUMN dark_palette TEXT")
            database.execSQL("ALTER TABLE settings ADD COLUMN text_scale INTEGER NOT NULL DEFAULT 100 CHECK (text_scale BETWEEN 85 AND 140)")
            database.execSQL("ALTER TABLE settings ADD COLUMN custom_background INTEGER")
            database.execSQL("ALTER TABLE settings ADD COLUMN custom_surface INTEGER")
            database.execSQL("ALTER TABLE settings ADD COLUMN custom_text INTEGER")
        }
        if (oldVersion < 12) {
            database.execSQL("ALTER TABLE day_logs ADD COLUMN contraception TEXT")
            database.execSQL("ALTER TABLE settings ADD COLUMN contraception_reminder INTEGER NOT NULL DEFAULT 0 CHECK (contraception_reminder IN (0, 1))")
            database.execSQL("ALTER TABLE settings ADD COLUMN contraception_minute INTEGER NOT NULL DEFAULT 1200 CHECK (contraception_minute BETWEEN 0 AND 1439)")
        }
        if (oldVersion < 11) {
            database.execSQL("ALTER TABLE day_logs ADD COLUMN automatic_bleeding INTEGER NOT NULL DEFAULT 0 CHECK (automatic_bleeding IN (0, 1))")
        }
        if (oldVersion < 2) {
            database.execSQL("ALTER TABLE day_logs ADD COLUMN weight_kg REAL")
            database.execSQL("ALTER TABLE day_logs ADD COLUMN temperature_c REAL")
            database.execSQL("ALTER TABLE day_logs ADD COLUMN sleep_hours REAL")
            database.execSQL("ALTER TABLE day_logs ADD COLUMN intimacy TEXT")
            database.execSQL("ALTER TABLE day_logs ADD COLUMN imported_details TEXT NOT NULL DEFAULT ''")
        }
        if (oldVersion < 3) {
            database.execSQL("ALTER TABLE settings ADD COLUMN partner_view INTEGER NOT NULL DEFAULT 0 CHECK (partner_view IN (0, 1))")
            createForecastSnapshotsTable(database)
        }
        if (oldVersion < 4) {
            database.execSQL("ALTER TABLE day_logs ADD COLUMN spotting INTEGER NOT NULL DEFAULT 0 CHECK (spotting IN (0, 1))")
            database.execSQL("ALTER TABLE day_logs ADD COLUMN cervical_mucus TEXT")
            database.execSQL("ALTER TABLE day_logs ADD COLUMN ovulation_test TEXT")
            database.execSQL("ALTER TABLE day_logs ADD COLUMN pregnancy_test TEXT")
            database.execSQL("ALTER TABLE day_logs ADD COLUMN pain_level INTEGER CHECK (pain_level BETWEEN 0 AND 10)")
            database.execSQL("ALTER TABLE day_logs ADD COLUMN energy TEXT")
            database.execSQL("ALTER TABLE day_logs ADD COLUMN stress TEXT")
            database.execSQL("ALTER TABLE day_logs ADD COLUMN activity TEXT")
            database.execSQL("ALTER TABLE day_logs ADD COLUMN medication TEXT")
            database.execSQL("ALTER TABLE settings ADD COLUMN palette TEXT NOT NULL DEFAULT 'SELIA'")
        }
        if (oldVersion < 5) {
            database.execSQL("ALTER TABLE settings ADD COLUMN luteal_phase INTEGER NOT NULL DEFAULT 14")
            database.execSQL("ALTER TABLE settings ADD COLUMN custom_primary INTEGER NOT NULL DEFAULT 16036864")
            database.execSQL("ALTER TABLE settings ADD COLUMN custom_secondary INTEGER NOT NULL DEFAULT 12986408")
            database.execSQL("ALTER TABLE settings ADD COLUMN custom_tertiary INTEGER NOT NULL DEFAULT 35195")
            database.execSQL("ALTER TABLE settings ADD COLUMN profile_age INTEGER")
            database.execSQL("ALTER TABLE settings ADD COLUMN profile_height INTEGER")
            database.execSQL("ALTER TABLE settings ADD COLUMN profile_weight REAL")
            database.execSQL("ALTER TABLE settings ADD COLUMN profile_goal TEXT NOT NULL DEFAULT 'TRACK_CYCLE'")
            database.execSQL("ALTER TABLE settings ADD COLUMN life_situation TEXT NOT NULL DEFAULT 'REGULAR_CYCLES'")
        }
        if (oldVersion < 6) {
            database.execSQL("ALTER TABLE settings ADD COLUMN show_phase_guidance INTEGER NOT NULL DEFAULT 1 CHECK (show_phase_guidance IN (0, 1))")
            database.execSQL("ALTER TABLE settings ADD COLUMN show_self_care INTEGER NOT NULL DEFAULT 1 CHECK (show_self_care IN (0, 1))")
            database.execSQL("ALTER TABLE settings ADD COLUMN show_cycle_details INTEGER NOT NULL DEFAULT 1 CHECK (show_cycle_details IN (0, 1))")
        }
        if (oldVersion < 7) {
            database.execSQL("ALTER TABLE settings ADD COLUMN custom_entry INTEGER NOT NULL DEFAULT 1402304")
        }
        if (oldVersion < 8) {
            database.execSQL("ALTER TABLE settings ADD COLUMN simple_mode INTEGER NOT NULL DEFAULT 0 CHECK (simple_mode IN (0, 1))")
        }
        if (oldVersion < 9) {
            database.execSQL("ALTER TABLE settings ADD COLUMN cycle_length_override INTEGER")
            database.execSQL("ALTER TABLE settings ADD COLUMN period_length_override INTEGER")
            database.execSQL("ALTER TABLE settings ADD COLUMN active_period_start INTEGER")
        }
        if (oldVersion < 10) {
            val today = LocalDate.now()
            database.replaceDayLogs(readLogs(database), today)
            database.execSQL("UPDATE settings SET simple_mode = 0")
            database.execSQL(
                "UPDATE settings SET active_period_start = NULL WHERE active_period_start > ?",
                arrayOf(today.toEpochDay()),
            )
        }
        if (oldVersion < 11) {
            val settings = readSettings(database)
            val today = LocalDate.now()
            settings.activePeriodStart?.takeIf { it <= today && it >= today.minusDays(13) }?.let { start ->
                val logs = readLogs(database)
                if (PeriodActions.periodDays(start, logs) == setOf(start)) {
                    val duration = CycleInsights.prediction(CycleBackup(logs, settings), today).averagePeriodLength
                    val filled = PeriodActions.start(start, logs, duration)
                    if (filled.size <= CycleBackup.MAX_LOGS) database.replaceDayLogs(filled, today)
                }
            }
        }
        // A luteal phase that someone already changed stays a manual choice.
        if (oldVersion < 14) database.execSQL("UPDATE settings SET luteal_automatic = (luteal_phase = 14)")
    }

    fun load(): CycleBackup = readableDatabase.runInTransaction {
        CycleBackup(logs = readLogs(this), settings = readSettings(this))
    }

    fun saveLog(log: DayLog) = writableDatabase.runInTransaction { writeLog(log) }

    /** Changes one day against its stored state, so quick consecutive edits cannot overwrite each other. */
    fun updateLog(day: LocalDate, change: (DayLog) -> DayLog) = writableDatabase.runInTransaction {
        val current = readLogs(this, "day = ?", arrayOf(day.toEpochDay().toString())).singleOrNull() ?: DayLog(day)
        writeLog(change(current).also { require(it.day == day) })
    }

    private fun SQLiteDatabase.writeLog(log: DayLog) {
        val normalized = PeriodActions.removeFutureBleeding(listOf(log), LocalDate.now()).singleOrNull()
        if (normalized == null || normalized.isEmpty) {
            delete("day_logs", "day = ?", arrayOf(log.day.toEpochDay().toString()))
        } else {
            val day = normalized.day.toEpochDay().toString()
            val replacing = DatabaseUtils.queryNumEntries(this, "day_logs", "day = ?", arrayOf(day)) > 0
            require(hasLogCapacity(DatabaseUtils.queryNumEntries(this, "day_logs"), replacing))
            check(insertWithOnConflict(
                "day_logs",
                null,
                logValues(normalized),
                SQLiteDatabase.CONFLICT_REPLACE,
            ) != -1L)
        }
    }

    fun replaceLogs(logs: List<DayLog>) = writableDatabase.runInTransaction {
        replaceDayLogs(logs)
    }

    fun savePeriodState(logs: List<DayLog>, settings: AppSettings) = writableDatabase.runInTransaction {
        replaceDayLogs(logs)
        check(update("settings", settingsValues(settings.normalized()), "id = 1", null) == 1)
    }

    fun mergeImported(incoming: List<DayLog>) = writableDatabase.runInTransaction {
        mergeImportedLogs(incoming)
    }

    fun mergeTransfer(transfer: SeliaTransfer, restoreSettings: Boolean) = writableDatabase.runInTransaction {
        val currentSettings = readSettings(this)
        mergeImportedLogs(transfer.backup.logs)
        val settings = if (restoreSettings) mergedTransferSettings(currentSettings, transfer.backup.settings).normalized()
            else currentSettings
        check(update("settings", settingsValues(settings), "id = 1", null) == 1)
        transfer.snapshots.forEach { snapshot ->
            val selectionArgs = arrayOf(snapshot.month.toEpochMonth().toString())
            if (!snapshot.reconstructed) delete("forecast_snapshots", "month = ? AND reconstructed = 1", selectionArgs)
            if (DatabaseUtils.queryNumEntries(this, "forecast_snapshots", "month = ?", selectionArgs) == 0L) {
                insertOrThrow("forecast_snapshots", null, forecastValues(snapshot))
            }
        }
    }

    fun saveSettings(settings: AppSettings) {
        check(writableDatabase.update("settings", settingsValues(settings.normalized()), "id = 1", null) == 1)
    }

    fun saveSettingsChanges(previous: AppSettings, settings: AppSettings) {
        val changes = settingsValues(settings.normalized())
        settingsValues(previous.normalized()).valueSet().forEach { (key, value) ->
            if (changes.get(key) == value) changes.remove(key)
        }
        if (changes.size() > 0) check(writableDatabase.update("settings", changes, "id = 1", null) == 1)
    }

    fun loadForecastSnapshots(): List<ForecastSnapshot> = readableDatabase.query(
        "forecast_snapshots",
        FORECAST_COLUMNS,
        null,
        null,
        null,
        null,
        "month ASC",
    ).use { cursor ->
        buildList(cursor.count) {
            while (cursor.moveToNext()) {
                add(
                    ForecastSnapshot(
                        month = cursor.getLong(0).toYearMonth(),
                        periodStart = LocalDate.ofEpochDay(cursor.getLong(1)),
                        earliestStart = LocalDate.ofEpochDay(cursor.getLong(2)),
                        latestStart = LocalDate.ofEpochDay(cursor.getLong(3)),
                        periodLength = cursor.getInt(4),
                        reconstructed = cursor.getInt(5) == 1,
                    ),
                )
            }
        }
    }.filter { it.month <= YearMonth.now() }

    fun saveForecastSnapshots(snapshots: List<ForecastSnapshot>) = writableDatabase.runInTransaction {
        snapshots.forEach { snapshot ->
            val month = arrayOf(snapshot.month.toEpochMonth().toString())
            if (DatabaseUtils.queryNumEntries(this, "forecast_snapshots", "month = ?", month) == 0L) {
                insertOrThrow("forecast_snapshots", null, forecastValues(snapshot))
            }
        }
    }

    fun replace(backup: CycleBackup) = writableDatabase.runInTransaction {
        replaceDayLogs(backup.logs)
        delete("forecast_snapshots", null, null)
        check(update("settings", settingsValues(backup.settings.normalized()), "id = 1", null) == 1)
    }

    fun clearAll() = replace(CycleBackup())

    private fun SQLiteDatabase.mergeImportedLogs(incoming: List<DayLog>) {
        val today = LocalDate.now()
        val merged = readLogs(this).associateByTo(mutableMapOf(), DayLog::day)
        // A future confirmation would clear the local automatic flag and make the day disappear on save.
        PeriodActions.removeFutureBleeding(incoming, today).forEach { log ->
            merged[log.day] = merged[log.day]?.let { mergeDayLogs(it, log) } ?: log
        }
        if (merged.size > CycleBackup.MAX_LOGS) throw IllegalArgumentException("Too many imported records")
        replaceDayLogs(merged.values.toList(), today)
    }

    private fun SQLiteDatabase.replaceDayLogs(logs: List<DayLog>, today: LocalDate = LocalDate.now()) {
        val normalized = PeriodActions.removeFutureBleeding(logs, today).sortedBy(DayLog::day)
        require(normalized.size <= CycleBackup.MAX_LOGS)
        // Most edits touch a few days, so write only the rows that differ.
        val remaining = readLogs(this).associateByTo(mutableMapOf(), DayLog::day)
        normalized.forEach { log ->
            if (remaining.remove(log.day) != log) {
                check(insertWithOnConflict("day_logs", null, logValues(log), SQLiteDatabase.CONFLICT_REPLACE) != -1L)
            }
        }
        remaining.keys.forEach { delete("day_logs", "day = ?", arrayOf(it.toEpochDay().toString())) }
    }

    private fun AppSettings.normalized(today: LocalDate = LocalDate.now()): AppSettings = copy(
        simpleMode = false,
        activePeriodStart = activePeriodStart?.takeUnless { it.isAfter(today) },
    )

    private fun readLogs(
        database: SQLiteDatabase,
        selection: String? = null,
        arguments: Array<String>? = null,
    ): List<DayLog> = database.query(
        "day_logs",
        LOG_COLUMNS,
        selection,
        arguments,
        null,
        null,
        "day ASC",
    ).use { cursor -> buildList(cursor.count) { while (cursor.moveToNext()) add(cursor.toDayLog()) } }

    private fun readSettings(database: SQLiteDatabase): AppSettings = database.query(
        "settings",
        SETTINGS_COLUMNS,
        "id = 1",
        null,
        null,
        null,
        null,
    ).use { cursor ->
        check(cursor.moveToFirst())
        AppSettings(
            cycleLength = cursor.getInt(0),
            periodLength = cursor.getInt(1),
            firstDayOfWeek = DayOfWeek.valueOf(cursor.getString(2)),
            predictionsEnabled = cursor.getInt(3) == 1,
            reminderEnabled = cursor.getInt(4) == 1,
            reminderDays = cursor.getInt(5),
            theme = AppTheme.valueOf(cursor.getString(6)),
            partnerViewEnabled = cursor.getInt(7) == 1,
            palette = AppPalette.valueOf(cursor.getString(8)),
            lutealPhaseLength = cursor.getInt(9),
            customPalette = CustomPalette(cursor.getInt(10), cursor.getInt(11), cursor.getInt(12), cursor.getInt(13),
                cursor.getNullableInt(30), cursor.getNullableInt(31), cursor.getNullableInt(32)),
            profile = UserProfile(
                age = cursor.getNullableInt(14),
                heightCm = cursor.getNullableInt(15),
                weightKg = cursor.getNullableDouble(16),
                goal = TrackingGoal.valueOf(cursor.getString(17)),
                lifeSituation = LifeSituation.valueOf(cursor.getString(18)),
            ),
            showPhaseGuidance = cursor.getInt(19) == 1,
            showSelfCare = cursor.getInt(20) == 1,
            showCycleDetails = cursor.getInt(21) == 1,
            simpleMode = cursor.getInt(22) == 1,
            cycleLengthOverride = cursor.getNullableInt(23),
            periodLengthOverride = cursor.getNullableInt(24),
            activePeriodStart = cursor.getNullableLong(25)?.let(LocalDate::ofEpochDay),
            contraceptionReminderEnabled = cursor.getInt(26) == 1,
            contraceptionReminderMinute = cursor.getInt(27),
            darkPalette = cursor.getString(28)?.let(AppPalette::valueOf),
            textScalePercent = cursor.getInt(29),
            reminderMinute = cursor.getInt(33),
            lutealPhaseAutomatic = cursor.getInt(34) == 1,
        )
    }

    private fun Cursor.toDayLog(): DayLog = DayLog(
        day = LocalDate.ofEpochDay(getLong(0)),
        bleeding = getInt(1) == 1,
        flow = Flow.valueOf(getString(2)),
        mood = getString(3)?.let(Mood::valueOf),
        symptoms = getString(4).takeIf(String::isNotEmpty)
            ?.split(',')
            ?.mapTo(mutableSetOf(), Symptom::valueOf)
            .orEmpty(),
        note = getString(5),
        weightKg = getNullableDouble(6),
        temperatureC = getNullableDouble(7),
        sleepHours = getNullableDouble(8),
        intimacy = getString(9)?.let(Intimacy::valueOf),
        importedDetails = getString(10),
        spotting = getInt(11) == 1,
        cervicalMucus = getString(12)?.let(CervicalMucus::valueOf),
        ovulationTest = getString(13)?.let(TestResult::valueOf),
        pregnancyTest = getString(14)?.let(TestResult::valueOf),
        painLevel = getNullableInt(15),
        energy = getString(16)?.let(WellbeingLevel::valueOf),
        stress = getString(17)?.let(WellbeingLevel::valueOf),
        activity = getString(18)?.let(ActivityLevel::valueOf),
        medication = getString(19)?.let(MedicationStatus::valueOf),
        automaticBleeding = getInt(20) == 1,
        contraception = getString(21)?.let(ContraceptionStatus::valueOf),
        tags = getString(22).takeIf(String::isNotEmpty)?.split('\n')?.toSet().orEmpty(),
    )

    private fun logValues(log: DayLog): ContentValues = ContentValues().apply {
        put("day", log.day.toEpochDay())
        put("bleeding", log.bleeding)
        put("flow", log.flow.name)
        put("mood", log.mood?.name)
        put("symptoms", log.symptoms.map(Symptom::name).sorted().joinToString(","))
        put("note", log.note)
        put("weight_kg", log.weightKg)
        put("temperature_c", log.temperatureC)
        put("sleep_hours", log.sleepHours)
        put("intimacy", log.intimacy?.name)
        put("imported_details", log.importedDetails)
        put("spotting", log.spotting)
        put("cervical_mucus", log.cervicalMucus?.name)
        put("ovulation_test", log.ovulationTest?.name)
        put("pregnancy_test", log.pregnancyTest?.name)
        put("pain_level", log.painLevel)
        put("energy", log.energy?.name)
        put("stress", log.stress?.name)
        put("activity", log.activity?.name)
        put("medication", log.medication?.name)
        put("automatic_bleeding", log.automaticBleeding)
        put("contraception", log.contraception?.name)
        put("tags", log.tags.sorted().joinToString("\n"))
    }

    private fun Cursor.getNullableDouble(index: Int): Double? = if (isNull(index)) null else getDouble(index)

    private fun Cursor.getNullableInt(index: Int): Int? = if (isNull(index)) null else getInt(index)

    private fun Cursor.getNullableLong(index: Int): Long? = if (isNull(index)) null else getLong(index)

    private fun settingsValues(settings: AppSettings): ContentValues = ContentValues().apply {
        put("id", 1)
        put("cycle_length", settings.cycleLength)
        put("period_length", settings.periodLength)
        put("first_day", settings.firstDayOfWeek.name)
        put("predictions", settings.predictionsEnabled)
        put("reminder", settings.reminderEnabled)
        put("reminder_days", settings.reminderDays)
        put("theme", settings.theme.name)
        put("partner_view", settings.partnerViewEnabled)
        put("palette", settings.palette.name)
        put("luteal_phase", settings.lutealPhaseLength)
        put("custom_primary", settings.customPalette.primaryRgb)
        put("custom_secondary", settings.customPalette.secondaryRgb)
        put("custom_tertiary", settings.customPalette.tertiaryRgb)
        put("custom_entry", settings.customPalette.entryRgb)
        put("profile_age", settings.profile.age)
        put("profile_height", settings.profile.heightCm)
        put("profile_weight", settings.profile.weightKg)
        put("profile_goal", settings.profile.goal.name)
        put("life_situation", settings.profile.lifeSituation.name)
        put("show_phase_guidance", settings.showPhaseGuidance)
        put("show_self_care", settings.showSelfCare)
        put("show_cycle_details", settings.showCycleDetails)
        put("simple_mode", settings.simpleMode)
        put("cycle_length_override", settings.cycleLengthOverride)
        put("period_length_override", settings.periodLengthOverride)
        put("active_period_start", settings.activePeriodStart?.toEpochDay())
        put("contraception_reminder", settings.contraceptionReminderEnabled)
        put("contraception_minute", settings.contraceptionReminderMinute)
        put("dark_palette", settings.darkPalette?.name)
        put("text_scale", settings.textScalePercent)
        put("custom_background", settings.customPalette.backgroundRgb)
        put("custom_surface", settings.customPalette.surfaceRgb)
        put("custom_text", settings.customPalette.textRgb)
        put("reminder_minute", settings.reminderMinute)
        put("luteal_automatic", settings.lutealPhaseAutomatic)
    }

    private fun forecastValues(snapshot: ForecastSnapshot): ContentValues = ContentValues().apply {
        put("month", snapshot.month.toEpochMonth())
        put("period_start", snapshot.periodStart.toEpochDay())
        put("earliest_start", snapshot.earliestStart.toEpochDay())
        put("latest_start", snapshot.latestStart.toEpochDay())
        put("period_length", snapshot.periodLength)
        put("reconstructed", snapshot.reconstructed)
    }

    private fun createForecastSnapshotsTable(database: SQLiteDatabase) {
        database.execSQL(
            """
            CREATE TABLE forecast_snapshots (
                month INTEGER PRIMARY KEY,
                period_start INTEGER NOT NULL,
                earliest_start INTEGER NOT NULL,
                latest_start INTEGER NOT NULL,
                period_length INTEGER NOT NULL CHECK (period_length BETWEEN 1 AND 14),
                reconstructed INTEGER NOT NULL CHECK (reconstructed IN (0, 1))
            )
            """.trimIndent(),
        )
    }

    private fun YearMonth.toEpochMonth(): Long = year.toLong() * 12 + monthValue - 1

    private fun Long.toYearMonth(): YearMonth = YearMonth.of(
        Math.floorDiv(this, 12L).toInt(),
        Math.floorMod(this, 12L).toInt() + 1,
    )

    private inline fun <T> SQLiteDatabase.runInTransaction(block: SQLiteDatabase.() -> T): T {
        beginTransaction()
        return try {
            block().also { setTransactionSuccessful() }
        } finally {
            endTransaction()
        }
    }

    companion object {
        private const val DATABASE_VERSION = 15
        private val LOG_COLUMNS = arrayOf(
            "day",
            "bleeding",
            "flow",
            "mood",
            "symptoms",
            "note",
            "weight_kg",
            "temperature_c",
            "sleep_hours",
            "intimacy",
            "imported_details",
            "spotting",
            "cervical_mucus",
            "ovulation_test",
            "pregnancy_test",
            "pain_level",
            "energy",
            "stress",
            "activity",
            "medication",
            "automatic_bleeding",
            "contraception",
            "tags",
        )
        private val SETTINGS_COLUMNS = arrayOf(
            "cycle_length",
            "period_length",
            "first_day",
            "predictions",
            "reminder",
            "reminder_days",
            "theme",
            "partner_view",
            "palette",
            "luteal_phase",
            "custom_primary",
            "custom_secondary",
            "custom_tertiary",
            "custom_entry",
            "profile_age",
            "profile_height",
            "profile_weight",
            "profile_goal",
            "life_situation",
            "show_phase_guidance",
            "show_self_care",
            "show_cycle_details",
            "simple_mode",
            "cycle_length_override",
            "period_length_override",
            "active_period_start",
            "contraception_reminder",
            "contraception_minute",
            "dark_palette",
            "text_scale",
            "custom_background",
            "custom_surface",
            "custom_text",
            "reminder_minute",
            "luteal_automatic",
        )
        private val FORECAST_COLUMNS = arrayOf(
            "month",
            "period_start",
            "earliest_start",
            "latest_start",
            "period_length",
            "reconstructed",
        )
    }
}
