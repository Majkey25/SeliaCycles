package com.majkeylab.seliacycles

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BackupCryptoTest {
    private val plain = ByteArray(50_000) { (it * 31).toByte() }
    private val key = BackupCrypto.deriveKey("correct horse")

    @Test
    fun `password opens the backup and every changed byte is noticed`() {
        val protected = BackupCrypto.encrypt(plain, key)
        assertTrue(BackupCrypto.isProtected(protected.inputStream()))
        assertContentEquals(plain, BackupCrypto.decrypt(protected, "correct horse"))
        assertTrue(assertFailsWith<BackupPasswordException> { BackupCrypto.decrypt(protected, "wrong horse!") }.wrong)
        // The nonce in the header and the content are both authenticated.
        listOf(30, protected.lastIndex).forEach { index ->
            val damaged = protected.copyOf().also { it[index] = (it[index].toInt() xor 1).toByte() }
            assertFailsWith<BackupPasswordException> { BackupCrypto.decrypt(damaged, "correct horse") }
        }
        assertFailsWith<IllegalArgumentException> { BackupCrypto.deriveKey("short") }
    }

    @Test
    fun `copies made with one stored key never repeat`() {
        val first = BackupCrypto.encrypt(plain, key)
        val second = BackupCrypto.encrypt(plain, key)
        assertFalse(first.contentEquals(second))
        assertContentEquals(plain, BackupCrypto.decrypt(second, "correct horse"))
    }

    @Test
    fun `other files are not taken for protected ones and hostile headers are refused`() {
        assertFalse(BackupCrypto.isProtected("SELIA".byteInputStream()))
        assertFalse(BackupCrypto.isProtected(ByteArray(0).inputStream()))
        val slow = BackupCrypto.encrypt(plain, key).also { it.fill(0x7F, 9, 13) }
        assertFailsWith<MyCalendarFormatException> { BackupCrypto.decrypt(slow, "correct horse") }
        assertFailsWith<MyCalendarFormatException> { BackupCrypto.decrypt(slow.copyOf(20), "correct horse") }
    }

    @Test
    fun `cleanup removes only older automatic copies of the same calendar`() {
        val prefix = "Selia-Cycles-auto-main-"
        val own = (1..5).map { "${prefix}2026-12-0$it-030000.selia" }
        val others = listOf("Selia-Cycles-auto-1234abcd-2020-01-01-030000.selia", "Selia-Cycles-2020-01-01.selia", "${prefix}notes.txt",
            "${prefix}2020-01-01-030000.selia.txt")
        assertEquals(setOf(own[0], own[1]), expiredBackups(own.shuffled() + others, prefix).toSet())
        assertTrue(expiredBackups(own.take(3) + others, prefix).isEmpty())
    }
}
