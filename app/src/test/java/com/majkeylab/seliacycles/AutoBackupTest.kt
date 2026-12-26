package com.majkeylab.seliacycles

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.fail

class AutoBackupTest {
    private val profile = LocalProfiles.DEFAULT_ID
    private val name = "Selia-Cycles-auto-12345678-main-2026-12-23-010203.selia"
    private val bytes = ByteArray(20_001) { it.toByte() }
    private val state = Properties()

    @Test
    fun `abandoned writes never count as verified history`() {
        val prefix = "Selia-Cycles-auto-12345678-main-"
        val names = (1..6).map { prefix + "2026-12-23-01020$it.selia" }
        fun save(i: Int) = AutoBackup.recordCopy(state, profile, "v$i", names[i], bytes, bytes.inputStream())
        save(0)
        save(1)
        save(2)
        // The next two writes failed, and the folder refused both deletes.
        save(5)
        assertEquals(setOf(names[0]), AutoBackup.expiredVerifiedHistory(state, profile, names, prefix))
        assertEquals(emptySet(), AutoBackup.expiredVerifiedHistory(state, profile, names - names[1], prefix))
    }

    @Test
    fun `only the exact recorded document lets an unchanged calendar skip a copy`() {
        AutoBackup.recordCopy(state, profile, "same", name, bytes, bytes.inputStream())
        var opens = 0
        val action = AutoBackup.backupAction(state, profile, "same") {
            assertEquals(name, it)
            opens++
            bytes.inputStream()
        }
        assertEquals(BackupAction.KEEP, action)
        assertEquals(1, opens)
        assertEquals(BackupAction.REPAIR, AutoBackup.backupAction(state, profile, "same") { null })
        assertEquals(BackupAction.REPAIR, AutoBackup.backupAction(state, profile, "same") { bytes.copyOf(bytes.size - 1).inputStream() })
        val changed = bytes.copyOf().apply { this[lastIndex]++ }
        assertEquals(BackupAction.REPAIR, AutoBackup.backupAction(state, profile, "same") { changed.inputStream() })
        assertEquals(BackupAction.CREATE, AutoBackup.backupAction(state, profile, "changed") { fail("Read an obsolete copy") })
    }

    @Test
    fun `an older installation replaces its unverified copy once without rotating history`() {
        state.setProperty("fingerprint_$profile", "same")
        state.setProperty("copy_$profile", name)
        assertEquals(BackupAction.REPAIR, AutoBackup.backupAction(state, profile, "same") { fail("No trusted checksum") })
        val replacement = name.replace("010203", "010204")
        AutoBackup.recordCopy(state, profile, "same", replacement, bytes, bytes.inputStream())
        val saved = ByteArrayOutputStream().also { state.store(it, null) }.toByteArray()
        val restored = Properties().apply { saved.inputStream().use(::load) }
        assertEquals(BackupAction.KEEP, AutoBackup.backupAction(restored, profile, "same") {
            assertEquals(replacement, it)
            bytes.inputStream()
        })
    }

    @Test
    fun `a failed read or a silently truncated new write cannot replace the last verified state`() {
        AutoBackup.recordCopy(state, profile, "old", name, bytes, bytes.inputStream())
        val original = state.clone()
        assertFailsWith<IOException> {
            AutoBackup.backupAction(state, profile, "old") { throw IOException("Provider unavailable") }
        }
        assertFailsWith<IllegalStateException> {
            AutoBackup.recordCopy(state, profile, "new", "next.selia", bytes, bytes.copyOf(100).inputStream())
        }
        assertEquals(original, state)
    }

    @Test
    fun `a longer replacement reads at most one byte beyond the recorded length`() {
        AutoBackup.recordCopy(state, profile, "same", name, bytes, bytes.inputStream())
        val longer = ByteArrayInputStream(bytes + ByteArray(100))
        assertEquals(BackupAction.REPAIR, AutoBackup.backupAction(state, profile, "same") { longer })
        assertEquals(99, longer.available())
    }
}
