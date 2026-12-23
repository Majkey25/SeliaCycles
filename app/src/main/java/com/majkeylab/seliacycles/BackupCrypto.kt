package com.majkeylab.seliacycles

import android.content.ContentResolver
import android.net.Uri
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Plain "w" can keep the end of a longer file since Android 10, and some providers refuse "wt". */
internal fun ContentResolver.openReplacing(uri: Uri): OutputStream =
    runCatching { openOutputStream(uri, "wt") }.getOrNull() ?: checkNotNull(openOutputStream(uri, "w")) { "Cannot open the file" }.also {
        // Cloud providers hand out a pipe, which has nothing to shorten.
        runCatching { (it as? FileOutputStream)?.channel?.truncate(0) }
    }

/** The file needs a password, or the given one does not open it. */
internal class BackupPasswordException(val wrong: Boolean) : Exception("Backup password required")

/** A key derived once from a password. It can encrypt later backups without keeping the password itself. */
internal class BackupKey(val salt: ByteArray, val iterations: Int, val secret: ByteArray)

/**
 * Password protection around a complete .pc backup: PBKDF2-HMAC-SHA256 and AES-256-GCM.
 * Layout: magic, version, iterations, salt, nonce, ciphertext with tag. Everything before the ciphertext is authenticated.
 */
internal object BackupCrypto {
    const val MIN_PASSWORD_LENGTH = 8
    const val EXTENSION = "selia"
    private val magic = "SELIABAK".encodeToByteArray()
    private const val VERSION: Byte = 1
    private const val ITERATIONS = 600_000
    private val acceptedIterations = 100_000..2_000_000
    private const val SALT_BYTES = 16
    private const val NONCE_BYTES = 12
    private const val TAG_BITS = 128
    private const val HEADER_BYTES = 8 + 1 + 4 + SALT_BYTES + NONCE_BYTES
    const val MAX_FILE_BYTES = MyCalendarContainerReader.MAX_FILE_BYTES + HEADER_BYTES + TAG_BITS / 8

    fun deriveKey(password: String): BackupKey {
        require(password.length >= MIN_PASSWORD_LENGTH)
        val salt = ByteArray(SALT_BYTES).also(SecureRandom()::nextBytes)
        return BackupKey(salt, ITERATIONS, derive(password, salt, ITERATIONS))
    }

    fun encrypt(plain: ByteArray, key: BackupKey): ByteArray {
        val nonce = ByteArray(NONCE_BYTES).also(SecureRandom()::nextBytes)
        val header = ByteBuffer.allocate(HEADER_BYTES).put(magic).put(VERSION).putInt(key.iterations).put(key.salt).put(nonce).array()
        return header + cipher(Cipher.ENCRYPT_MODE, key.secret, nonce, header).doFinal(plain)
    }

    /** Leaves [input] at its beginning; it must support mark. */
    fun isProtected(input: InputStream): Boolean {
        input.mark(magic.size)
        val start = ByteArray(magic.size)
        var count = 0
        while (count < start.size) {
            val read = input.read(start, count, start.size - count)
            if (read < 0) break
            count += read
        }
        input.reset()
        return start.contentEquals(magic)
    }

    fun decrypt(bytes: ByteArray, password: String): ByteArray {
        if (bytes.size < HEADER_BYTES + TAG_BITS / 8) throw MyCalendarFormatException("Damaged protected backup")
        val header = bytes.copyOf(HEADER_BYTES)
        val fields = ByteBuffer.wrap(header, magic.size, HEADER_BYTES - magic.size)
        if (fields.get() != VERSION) throw MyCalendarFormatException("Unsupported protected backup", failure = MyCalendarFailure.UNSUPPORTED)
        val iterations = fields.getInt()
        // The value comes from the file, so an absurd one must not block the phone.
        if (iterations !in acceptedIterations) throw MyCalendarFormatException("Damaged protected backup")
        val salt = ByteArray(SALT_BYTES).also { fields.get(it) }
        val nonce = ByteArray(NONCE_BYTES).also { fields.get(it) }
        return try {
            cipher(Cipher.DECRYPT_MODE, derive(password, salt, iterations), nonce, header).doFinal(bytes, HEADER_BYTES, bytes.size - HEADER_BYTES)
        } catch (_: AEADBadTagException) {
            throw BackupPasswordException(wrong = true)
        }
    }

    private fun derive(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun cipher(mode: Int, secret: ByteArray, nonce: ByteArray, header: ByteArray): Cipher =
        Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, SecretKeySpec(secret, "AES"), GCMParameterSpec(TAG_BITS, nonce))
            updateAAD(header)
        }
}
