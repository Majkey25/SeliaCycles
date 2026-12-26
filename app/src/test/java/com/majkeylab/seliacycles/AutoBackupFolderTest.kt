package com.majkeylab.seliacycles

import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.util.Properties
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class AutoBackupFolderTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val old = Uri.parse("content://documents/tree/old")
    private val next = Uri.parse("content://documents/tree/next")
    private val access = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    private val grants get() = context.contentResolver.persistedUriPermissions.map { it.uri }.toSet()
    private val file get() = File(context.noBackupFilesDir, "auto-backup.properties")
    private val settings = "folder=$old\nfolder_name=Old\ninstallation=12345678\nlast_success=100\n"
    private val newKey = BackupKey(ByteArray(16), 600_000, ByteArray(32))

    private fun existingBackup() {
        context.contentResolver.takePersistableUriPermission(old, access)
        file.writeText(settings)
        AutoBackup.load(context)
        CycleStore(context).use { it.saveLog(DayLog(LocalDate.of(2026, 1, 1), note = "First")) }
    }

    private fun twoCalendars(): String {
        existingBackup()
        val second = LocalProfiles(context).create("Second").id
        CycleStore(context, second).use { it.saveLog(DayLog(LocalDate.of(2026, 1, 2), note = "Second")) }
        return second
    }

    private fun assertOriginalSetup() {
        assertEquals(setOf(old), grants)
        assertEquals(settings, file.readText())
        assertEquals(AutoBackupStatus("Old", 100L, false), AutoBackup.status.value)
    }

    @Test
    fun `a switch releases the old folder only after configuration succeeds`() {
        context.contentResolver.takePersistableUriPermission(old, access)
        val result = AutoBackup.changeFolder(context, old, next) {
            assertEquals(setOf(old, next), grants)
            AutoBackupResult.SAVED
        }
        assertEquals(AutoBackupResult.SAVED, result)
        assertEquals(setOf(next), grants)
    }

    @Test
    fun `failed configuration rolls back only a newly acquired grant`() {
        context.contentResolver.takePersistableUriPermission(old, access)
        for (folder in listOf(next, old)) {
            assertFailsWith<IOException> {
                AutoBackup.changeFolder(context, old, folder) { throw IOException("Settings write failed") }
            }
            assertEquals(setOf(old), grants)
        }
        context.contentResolver.takePersistableUriPermission(next, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        assertFailsWith<IOException> {
            AutoBackup.changeFolder(context, old, next) { throw IOException("Settings write failed") }
        }
        assertEquals(setOf(old, next), grants)
        val existing = context.contentResolver.persistedUriPermissions.single { it.uri == next }
        assertTrue(existing.isReadPermission)
        assertFalse(existing.isWritePermission)
    }

    @Test
    fun `a grant without a working document provider leaves the previous configuration active`() {
        existingBackup()
        assertFailsWith<IllegalStateException> { AutoBackup.enable(context, next, newKey) }
        assertOriginalSetup()
    }

    @Test
    fun `repeated password changes that fail on the second calendar never evict a working copy`() {
        val second = twoCalendars()
        val folder = TestFolder()
        val original = folder.files()
        folder.failProfile = second.take(8)
        repeat(4) { attempt ->
            assertFailsWith<IllegalStateException> {
                AutoBackup.enable(context, old, newKey, folder) { throw AssertionError("Scheduled a failed change") }
            }
            assertEquals((attempt + 1) * 2, folder.created.size)
            assertEquals(folder.created.sorted(), folder.deleted.sorted())
            assertEquals(original, folder.files())
            assertOriginalSetup()
        }
    }

    @Test
    fun `a settings write failure rolls back both verified copies and keeps the original grant`() {
        twoCalendars()
        val folder = TestFolder()
        val original = folder.files()
        val failing = object : ContextWrapper(context) {
            var blockSettings = false
            override fun getNoBackupFilesDir(): File = if (blockSettings) file else super.getNoBackupFilesDir()
        }
        assertFailsWith<IOException> {
            AutoBackup.enable(failing, old, newKey, folder) {
                assertEquals(2, folder.created.size)
                assertTrue(folder.deleted.isEmpty())
                // A regular file cannot hold the staged settings.
                failing.blockSettings = true
            }
        }
        assertEquals(folder.created.sorted(), folder.deleted.sorted())
        assertEquals(original, folder.files())
        assertOriginalSetup()
    }

    @Test
    fun `a provider returning an existing document cannot overwrite or delete it`() {
        existingBackup()
        val folder = TestFolder()
        folder.reuse = folder.files().keys.first()
        assertFailsWith<IllegalStateException> {
            AutoBackup.enable(context, old, newKey, folder) { throw AssertionError("Unexpected scheduling") }
        }
        assertTrue(folder.contents.isEmpty())
        assertTrue(folder.deleted.isEmpty())
        assertOriginalSetup()
    }

    @Test
    fun `a successful change starts its own history and retains previous passwords' copies`() {
        twoCalendars()
        val folder = TestFolder()
        val originals = folder.files()
        assertEquals(AutoBackupResult.SAVED, AutoBackup.enable(context, old, newKey, folder) {
            assertTrue(folder.deleted.isEmpty())
        })
        assertTrue(folder.deleted.isEmpty())
        assertTrue(folder.files().keys.containsAll(originals.keys))
        val saved = Properties().apply { file.inputStream().use(::load) }
        assertTrue(saved.getProperty("copy_default").startsWith("Selia-Cycles-auto-${saved.getProperty("installation")}-main-"))
        assertEquals(2, folder.created.size)
        assertTrue(folder.files().keys.containsAll(folder.created))
    }

    @Test
    fun `a provider refusing cleanup cannot let rejected passwords evict working history`() {
        val second = twoCalendars()
        val folder = TestFolder()
        val originals = folder.files().values.toList()
        folder.failProfile = second.take(8)
        folder.onDelete = { throw IOException("Deletion unavailable") }
        repeat(4) {
            assertFailsWith<IllegalStateException> {
                AutoBackup.enable(context, old, newKey, folder) { throw AssertionError("Unexpected scheduling") }
            }
            assertOriginalSetup()
        }
        val prefix = "Selia-Cycles-auto-12345678-main-"
        val next = prefix + "2026-01-04-010203.selia"
        assertEquals(listOf(originals.first()), expiredBackups(folder.files().values.toList() + next, prefix))
    }

    @Test
    fun `an unreadable calendar leaves a visible failure but does not reject a working folder`() {
        val second = twoCalendars()
        CycleStore(context).use { it.writableDatabase.execSQL("DROP TABLE day_logs") }
        val folder = TestFolder()
        assertEquals(AutoBackupResult.PARTIAL_SETUP, AutoBackup.enable(context, next, newKey, folder) {})
        assertEquals(setOf(next), grants)
        val saved = Properties().apply { file.inputStream().use(::load) }
        assertEquals(next.toString(), saved.getProperty("folder"))
        assertEquals(folder.files().getValue(folder.created.single()), saved.getProperty("copy_$second"))
        assertFalse(saved.containsKey("copy_default"))
        AutoBackup.load(context)
        assertEquals(AutoBackupStatus("next", null, true), AutoBackup.status.value)
    }

    @Test
    fun `when no calendar can be read an untested folder cannot replace the original`() {
        existingBackup()
        CycleStore(context).use { it.writableDatabase.execSQL("DROP TABLE day_logs") }
        val folder = TestFolder()
        assertFailsWith<IllegalStateException> {
            AutoBackup.enable(context, next, newKey, folder) { throw AssertionError("Unexpected scheduling") }
        }
        assertTrue(folder.created.isEmpty())
        assertTrue(folder.deleted.isEmpty())
        assertOriginalSetup()
    }

    private class TestFolder : BackupFolder {
        private val names = (1..3).associateTo(linkedMapOf()) {
            Uri.parse("content://documents/old/$it") to "Selia-Cycles-auto-12345678-main-2026-01-0${it}-010203.selia"
        }
        val contents = mutableMapOf<Uri, ByteArray>()
        val created = mutableListOf<Uri>()
        val deleted = mutableListOf<Uri>()
        var failProfile: String? = null
        var reuse: Uri? = null
        var onDelete: () -> Unit = {}

        override fun files() = names.toMap()

        override fun create(name: String): Uri {
            reuse?.let { return it }
            val document = Uri.parse("content://documents/new/${created.size}")
            names[document] = name
            created += document
            return document
        }

        override fun write(document: Uri, bytes: ByteArray) {
            if (failProfile?.let { "-$it-" in names.getValue(document) } == true) throw IOException("Write failed")
            contents[document] = bytes
        }

        override fun open(document: Uri) = contents.getValue(document).inputStream()

        override fun delete(document: Uri) {
            onDelete()
            deleted += document
            contents.remove(document)
            names.remove(document)
        }
    }
}
