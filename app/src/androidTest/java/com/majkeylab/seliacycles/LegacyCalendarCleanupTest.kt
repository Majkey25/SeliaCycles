package com.majkeylab.seliacycles

import android.content.ContentProvider
import android.content.ContentProviderOperation
import android.content.ContentProviderResult
import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.provider.CalendarContract.Events
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test

class LegacyCalendarCleanupTest {
    @Test fun legacyCopiesWithoutProviderMetadataAreDeletedAndStayOffAfterRestart() = withCalendar { context, provider ->
        val legacy = provider.seed("Selia · Recorded period")
        val unrelated = provider.seed("Selia · Dinner")
        val otherCalendar = provider.seed("Selia · Recorded period", calendarId = 2)
        val foreignApp = provider.seed("Selia · Recorded period", appPackage = "another.app")
        val recurring = provider.seed("Selia · Recorded period", rule = "FREQ=MONTHLY")
        val timed = provider.seed("Selia · Recorded period", allDay = 0)
        val mirror = CalendarMirror(context)
        val preview = mirror.previewCleanup(1)
        assertEquals(listOf(legacy), preview.events.map { it.id })
        assertTrue(preview.events.single().legacy)
        mirror.deletePreviewedEvents(preview, setOf(legacy))
        assertEquals(setOf(unrelated, otherCalendar, foreignApp, recurring, timed), provider.ids())
        val inserts = provider.inserts
        val restarted = CalendarMirror(context)
        restarted.update(CycleBackup(listOf(DayLog(LocalDate.now(), bleeding = true, flow = Flow.LIGHT))), emptyMap())
        assertFalse(restarted.calendarSyncEnabled())
        assertEquals(inserts, provider.inserts)
    }

    @Test fun cleanupReviewsBothBrandNamesWithoutClaimingUnmarkedEvents() = withCalendar { context, provider ->
        val old = provider.seed("Selia · Odhad menstruace")
        val current = provider.seed("TideDiary · Recorded period")
        val unrelated = provider.seed("TideDiary · Dinner")
        val mirror = CalendarMirror(context)
        val preview = mirror.previewCleanup(1)
        assertEquals(setOf(old, current), preview.events.map { it.id }.toSet())
        assertTrue(preview.events.all { it.legacy })
        mirror.deletePreviewedEvents(preview, setOf(old))
        assertEquals(setOf(current, unrelated), provider.ids())
    }

    @Test fun roundTripWithoutCustomFieldsKeepsProfileIdentityAndDoesNotDuplicate() = withCalendar { context, provider ->
        val backup = CycleBackup(listOf(DayLog(LocalDate.now(), bleeding = true, flow = Flow.LIGHT)))
        val mirror = CalendarMirror(context)
        mirror.connect(1, backup, emptyMap())
        val other = CalendarMirror(context, UUID.randomUUID().toString())
        other.connect(1, backup, emptyMap())
        val count = provider.ids().size
        provider.db.execSQL("UPDATE events SET customAppPackage=NULL,customAppUri=NULL,description='<p>' || description || '</p>'")
        mirror.update(backup, emptyMap())
        assertEquals(count, provider.ids().size)
        mirror.disconnect()
        assertTrue(provider.ids().isNotEmpty())
        other.disconnect()
        assertTrue(provider.ids().isEmpty())
    }

    @Test fun selectionAndChangedEventGuardsProtectUnapprovedRows() = withCalendar { context, provider ->
        val first = provider.seed("Selia · Odhad menstruace")
        val second = provider.seed("Selia · Recorded period")
        val mirror = CalendarMirror(context)
        val preview = mirror.previewCleanup(1)
        assertEquals(2, preview.events.size)
        mirror.deletePreviewedEvents(preview, setOf(first))
        assertEquals(setOf(second), provider.ids())
        val stale = mirror.previewCleanup(1)
        provider.db.execSQL("UPDATE events SET title='Unrelated appointment' WHERE _id=?", arrayOf(second))
        assertThrows(CalendarCleanupException::class.java) { mirror.deletePreviewedEvents(stale, setOf(second)) }
        assertEquals(setOf(second), provider.ids())
        assertFalse(CalendarMirror(context).calendarSyncEnabled())
    }

    @Test fun providerNormalizationCannotTransferOwnershipBetweenAppVariants() = withCalendar { context, provider ->
        val otherVariant = object : ContextWrapper(context) {
            override fun getPackageName() = "com.majkeylab.seliacycles"
        }
        val backup = CycleBackup(listOf(DayLog(LocalDate.now(), bleeding = true, flow = Flow.LIGHT)))
        val production = CalendarMirror(otherVariant)
        production.connect(1, backup, emptyMap())
        val productionIds = provider.ids()
        provider.db.execSQL("UPDATE events SET customAppPackage=NULL,customAppUri=NULL")

        val qa = CalendarMirror(context)
        qa.connect(1, backup, emptyMap())
        assertTrue(provider.ids().size > productionIds.size)
        qa.disconnect()
        assertEquals(productionIds, provider.ids())
        assertTrue(qa.previewCleanup(1).events.isEmpty())
        production.disconnect()
        assertTrue(provider.ids().isEmpty())
    }

    @Test fun ambiguousLegacyCopiesRequireExplicitReviewedDeletion() = withCalendar { context, provider ->
        val mirror = CalendarMirror(context)
        val backup = CycleBackup(listOf(DayLog(LocalDate.now(), bleeding = true, flow = Flow.LIGHT)))
        mirror.connect(1, backup, emptyMap())
        val ids = provider.ids()
        provider.db.execSQL("UPDATE events SET customAppPackage=NULL," +
            "customAppUri=replace(customAppUri, ?, ''),description=replace(description, ?, '')",
            arrayOf("${context.packageName}/", "${context.packageName}:"))

        mirror.disconnect()

        assertEquals(ids, provider.ids())
        val foreign = provider.seed("Selia · Recorded period", appPackage = "com.majkeylab.seliacycles")
        val preview = mirror.previewCleanup(1)
        assertEquals(ids, preview.events.mapTo(mutableSetOf()) { it.id })
        assertTrue(preview.events.all { it.legacy })
        mirror.deletePreviewedEvents(preview, ids)
        assertEquals(setOf(foreign), provider.ids())
    }

    @Test fun ownershipMarkerKeepsNotesAddedInTheCalendar() = withCalendar { context, provider ->
        val backup = CycleBackup(listOf(DayLog(LocalDate.now(), bleeding = true, flow = Flow.LIGHT)))
        val mirror = CalendarMirror(context)
        mirror.connect(1, backup, emptyMap())
        provider.db.execSQL("UPDATE events SET description='My own calendar note' WHERE customAppUri LIKE '%/recorded/%'")
        repeat(2) { mirror.update(backup, emptyMap()) }
        provider.db.rawQuery("SELECT description FROM events WHERE customAppUri LIKE '%/recorded/%'", null).use {
            assertTrue(it.moveToFirst())
            assertTrue(it.getString(0).contains("My own calendar note"))
            assertTrue(it.getString(0).contains("[SeliaCycles:"))
        }
    }

    @Test fun syncUpdatesLengthAndPrivacyWithoutReplacingTheEventOrRepeatingWrites() = withCalendar { context, provider ->
        val today = LocalDate.now()
        val backup = CycleBackup(listOf(DayLog(today.minusDays(1), bleeding = true, flow = Flow.LIGHT)),
            AppSettings(predictionsEnabled = false, partnerViewEnabled = true))
        val mirror = CalendarMirror(context)
        mirror.connect(1, backup, emptyMap())
        val id = provider.ids().single()
        provider.db.execSQL("UPDATE events SET description=description || ' My own calendar note' WHERE _id=?", arrayOf(id))
        val changed = backup.copy(logs = backup.logs + DayLog(today, bleeding = true, flow = Flow.LIGHT),
            settings = backup.settings.copy(partnerViewEnabled = false))
        mirror.update(changed, emptyMap())
        assertEquals(setOf(id), provider.ids())
        provider.db.rawQuery("SELECT dtend,accessLevel,description FROM events WHERE _id=?", arrayOf(id.toString())).use {
            assertTrue(it.moveToFirst())
            assertEquals(today.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(), it.getLong(0))
            assertEquals(Events.ACCESS_PRIVATE, it.getInt(1))
            assertTrue(it.getString(2).contains("My own calendar note"))
        }
        assertEquals(1, provider.updates)
        mirror.update(changed, emptyMap())
        assertEquals(1, provider.updates)
        assertEquals(1, provider.inserts)
    }

    @Test fun automaticDeletionRechecksOwnershipAndCalendarAtWriteAndStaysOff() {
        val day = LocalDate.now()
        val otherProfile = UUID.randomUUID().toString()
        listOf(
            Events.CALENDAR_ID to "2",
            Events.CUSTOM_APP_PACKAGE to "another.app",
            Events.CUSTOM_APP_URI to "selia://profile-calendar-mirror/$otherProfile/recorded/$day",
            Events.DESCRIPTION to "[SeliaCycles:$otherProfile:recorded/$day]",
        ).forEach { (column, replacement) -> withCalendar { context, provider ->
            val backup = CycleBackup(listOf(DayLog(day, bleeding = true, flow = Flow.LIGHT)),
                AppSettings(predictionsEnabled = false))
            val mirror = CalendarMirror(context)
            mirror.connect(1, backup, emptyMap())
            val id = provider.ids().single()
            provider.beforeBatch = {
                provider.db.execSQL("UPDATE events SET $column=? WHERE _id=?", arrayOf<Any>(replacement, id))
            }
            assertThrows(CalendarCleanupException::class.java) { mirror.disconnect() }
            assertEquals(setOf(id), provider.ids())
            provider.db.rawQuery("SELECT $column FROM events WHERE _id=?", arrayOf(id.toString())).use {
                assertTrue(it.moveToFirst())
                assertEquals(replacement, it.getString(0))
            }
            val restarted = CalendarMirror(context)
            assertFalse(restarted.calendarSyncEnabled())
            restarted.update(backup, emptyMap())
            assertEquals(setOf(id), provider.ids())
            assertEquals(1, provider.inserts)
        } }
    }

    @Test fun onlyPackageLossStillUsesTheExistingProfileUri() = withCalendar { context, provider ->
        val mirror = CalendarMirror(context)
        val backup = CycleBackup(listOf(DayLog(LocalDate.now(), bleeding = true, flow = Flow.LIGHT)))
        mirror.connect(1, backup, emptyMap())
        val before = provider.inserts
        provider.db.execSQL("UPDATE events SET customAppPackage=NULL,description=NULL")
        mirror.update(backup, emptyMap())
        assertEquals(before, provider.inserts)
        mirror.disconnect()
        assertTrue(provider.ids().isEmpty())
    }

    @Test fun failedLegacyDeletionDoesNotRestartPreviouslyEnabledSync() = withCalendar { context, provider ->
        val backup = CycleBackup(listOf(DayLog(LocalDate.now(), bleeding = true, flow = Flow.LIGHT)))
        val mirror = CalendarMirror(context)
        mirror.connect(1, backup, emptyMap())
        val legacy = provider.seed("Selia · Recorded period")
        val preview = mirror.previewCleanup(1)
        provider.failDelete = true
        assertThrows(CalendarCleanupException::class.java) { mirror.deletePreviewedEvents(preview, setOf(legacy)) }
        assertTrue(legacy in provider.ids())
        val inserts = provider.inserts
        val restarted = CalendarMirror(context)
        restarted.update(backup, emptyMap())
        assertFalse(restarted.calendarSyncEnabled())
        assertEquals(inserts, provider.inserts)
        provider.failDelete = false
        restarted.deletePreviewedEvents(restarted.previewCleanup(1), setOf(legacy))
        assertFalse(legacy in provider.ids())
    }

    @Test fun cleanupBatchesLegacyCopiesWithoutDeletingAnotherCalendar() = withCalendar { context, provider ->
        val ids = (1..227).mapTo(mutableSetOf()) { provider.seed("Selia · Recorded period") }
        val other = provider.seed("Selia · Recorded period", calendarId = 2)
        val mirror = CalendarMirror(context)
        val preview = mirror.previewCleanup(1)
        assertEquals(ids, preview.events.mapTo(mutableSetOf()) { it.id })
        mirror.deletePreviewedEvents(preview, ids)
        assertEquals(setOf(other), provider.ids())
        assertFalse(CalendarMirror(context).calendarSyncEnabled())
    }

    private fun withCalendar(test: (Context, Provider) -> Unit) {
        val target = InstrumentationRegistry.getInstrumentation().targetContext
        check(target.packageName.endsWith(".qa"))
        val directory = File(target.cacheDir, "legacy-calendar-${UUID.randomUUID()}").apply { mkdirs() }
        val provider = Provider()
        val context = object : ContextWrapper(target) {
            override fun getContentResolver(): ContentResolver = ContentResolver.wrap(provider)
            override fun getNoBackupFilesDir(): File = directory
            override fun checkPermission(permission: String, pid: Int, uid: Int) = PackageManager.PERMISSION_GRANTED
        }
        try { test(context, provider) } finally {
            provider.db.close()
            directory.listFiles()?.forEach { it.delete() }
            directory.delete()
        }
    }

    private class Provider : ContentProvider() {
        val db = SQLiteDatabase.create(null).apply {
            execSQL("""CREATE TABLE events (_id INTEGER PRIMARY KEY AUTOINCREMENT, calendar_id INTEGER,
                title TEXT, description TEXT, dtstart INTEGER, dtend INTEGER, eventTimezone TEXT,
                allDay INTEGER, availability INTEGER, accessLevel INTEGER, eventStatus INTEGER,
                customAppPackage TEXT, customAppUri TEXT, deleted INTEGER DEFAULT 0, rrule TEXT, rdate TEXT)""")
            execSQL("""CREATE TABLE calendars (_id INTEGER PRIMARY KEY,calendar_displayName TEXT,account_name TEXT,
                calendar_color INTEGER,calendar_access_level INTEGER DEFAULT 700,sync_events INTEGER DEFAULT 1,visible INTEGER DEFAULT 1)""")
            execSQL("INSERT INTO calendars (_id,calendar_displayName,account_name,calendar_color) VALUES (1,'QA','local',0),(2,'Other calendar','local',0)")
        }
        var inserts = 0
        var updates = 0
        var failDelete = false
        var beforeBatch: (() -> Unit)? = null
        override fun onCreate() = true
        override fun getType(uri: Uri) = "vnd.android.cursor.dir/event"
        private fun where(uri: Uri, selection: String?) = listOfNotNull(
            uri.lastPathSegment?.toLongOrNull()?.let { "_id=$it" }, selection?.takeIf { it.isNotBlank() }?.let { "($it)" },
        ).joinToString(" AND ").ifEmpty { null }
        override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor =
            db.query(uri.pathSegments.first(), projection, where(uri, selection), selectionArgs, null, null, sortOrder)
        override fun insert(uri: Uri, values: ContentValues?): Uri {
            inserts++
            return ContentUris.withAppendedId(uri, db.insertOrThrow("events", null, values))
        }
        private fun verifyMutation(uri: Uri, selection: String?) {
            require(uri.lastPathSegment?.toLongOrNull() == null || selection.isNullOrEmpty()) {
                "Selection not permitted for $uri"
            }
        }
        override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int {
            verifyMutation(uri, selection)
            return db.update("events", values, where(uri, selection), selectionArgs).also { updates += it }
        }
        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int {
            verifyMutation(uri, selection)
            check(!failDelete) { "Simulated provider failure" }
            return db.delete("events", where(uri, selection), selectionArgs)
        }
        override fun applyBatch(operations: ArrayList<ContentProviderOperation>): Array<ContentProviderResult> {
            val change = beforeBatch
            beforeBatch = null
            change?.invoke()
            db.beginTransaction()
            try { return super.applyBatch(operations).also { db.setTransactionSuccessful() } }
            finally { db.endTransaction() }
        }
        fun ids(): Set<Long> = db.rawQuery("SELECT _id FROM events", null).use { cursor ->
            buildSet { while (cursor.moveToNext()) add(cursor.getLong(0)) }
        }
        fun seed(title: String, calendarId: Long = 1, appPackage: String? = null, rule: String? = null, allDay: Int = 1): Long =
            ContentUris.parseId(insert(Events.CONTENT_URI, ContentValues().apply {
                put(Events.CALENDAR_ID, calendarId); put(Events.TITLE, title)
                put(Events.DTSTART, 1_700_000_000_000L); put(Events.DTEND, 1_700_086_400_000L)
                put(Events.ALL_DAY, allDay); put(Events.CUSTOM_APP_PACKAGE, appPackage); put(Events.RRULE, rule)
            }))
    }
}
