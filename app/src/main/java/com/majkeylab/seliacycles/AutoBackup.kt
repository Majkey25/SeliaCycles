package com.majkeylab.seliacycles

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.util.AtomicFile
import android.util.Log
import androidx.core.net.toUri
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.Properties
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

internal data class AutoBackupStatus(val folder: String, val lastSuccess: Long?, val failed: Boolean)

/** Own files beyond the newest [KEPT_BACKUPS] of one profile. Other files in the folder are never returned. */
internal fun expiredBackups(names: List<String>, prefix: String): List<String> = names
    .filter { it.startsWith(prefix) && BACKUP_SUFFIX.matches(it.removePrefix(prefix)) }
    .sortedDescending().drop(KEPT_BACKUPS)

private val BACKUP_SUFFIX = Regex("""\d{4}-\d{2}-\d{2}-\d{6}\.${BackupCrypto.EXTENSION}""")
private const val KEPT_BACKUPS = 3

/**
 * Daily encrypted copies of every local calendar in a folder the user picked.
 * The configuration stays on this phone: the folder permission would not survive a transfer.
 */
internal object AutoBackup {
    private val lock = Any()
    private val _status = MutableStateFlow<AutoBackupStatus?>(null)

    /** Null while automatic backup is off. */
    val status = _status.asStateFlow()

    fun load(context: Context) = synchronized(lock) { publish(read(context)) }

    fun enable(context: Context, folder: Uri, key: BackupKey) = synchronized(lock) {
        read(context)?.getProperty(FOLDER)?.takeIf { it != folder.toString() }?.let { release(context, it.toUri()) }
        context.contentResolver.takePersistableUriPermission(folder, FOLDER_ACCESS)
        write(context, Properties().apply {
            setProperty(FOLDER, folder.toString())
            // The records in this app's private storage are readable to the same reader, so the key adds no exposure.
            setProperty(SALT, key.salt.encoded())
            setProperty(ITERATIONS, key.iterations.toString())
            setProperty(SECRET, key.secret.encoded())
        })
        val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(1, TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build()).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun disable(context: Context) = synchronized(lock) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK)
        read(context)?.getProperty(FOLDER)?.let { release(context, it.toUri()) }
        file(context).delete()
        publish(null)
    }

    /** Writes each calendar that changed since its last copy. Returns whether every calendar is safely stored. */
    fun run(context: Context, force: Boolean = false): Boolean = synchronized(lock) {
        val state = read(context) ?: return@synchronized false
        val folder = state.getProperty(FOLDER).toUri()
        val key = BackupKey(state.getProperty(SALT).decoded(), state.getProperty(ITERATIONS).toInt(), state.getProperty(SECRET).decoded())
        val failure = runCatching {
            synchronized(LocalProfiles.lock) { LocalProfiles(context).profiles() }.forEach { profile ->
                val transfer = synchronized(LocalProfiles.lock) {
                    if (!context.getDatabasePath(profileDatabaseName(profile.id)).exists()) return@forEach
                    CycleStore(context, profile.id).use { SeliaTransfer(it.load(), it.loadForecastSnapshots()) }
                }
                if (transfer.backup.logs.isEmpty()) return@forEach
                val fingerprint = MessageDigest.getInstance("SHA-256").digest(SeliaBackupCodec.encode(transfer)).encoded()
                val prefix = filePrefix(profile.id)
                if (!force && state.getProperty(FINGERPRINT + profile.id) == fingerprint && names(context, folder).values.any { it.startsWith(prefix) }) {
                    return@forEach
                }
                val archive = ByteArrayOutputStream().also { MyCalendarExporter(context).write(transfer, it) }.toByteArray()
                store(context, folder, prefix + LocalDateTime.now().format(TIMESTAMP) + "." + BackupCrypto.EXTENSION,
                    BackupCrypto.encrypt(archive, key))
                // Remove an old copy only after the new one is complete.
                val files = names(context, folder)
                val expired = expiredBackups(files.values.toList(), prefix).toSet()
                files.filterValues(expired::contains).keys.forEach { DocumentsContract.deleteDocument(context.contentResolver, it) }
                state.setProperty(FINGERPRINT + profile.id, fingerprint)
            }
        }.exceptionOrNull()
        if (failure == null) {
            state.setProperty(LAST_SUCCESS, System.currentTimeMillis().toString())
            state.remove(FAILED)
        } else {
            Log.e("SeliaCycles", "Automatic backup failed (${failure.javaClass.simpleName})")
            state.setProperty(FAILED, "true")
        }
        write(context, state)
        failure == null
    }

    private fun filePrefix(profileId: String) =
        "Selia-Cycles-auto-${if (profileId == LocalProfiles.DEFAULT_ID) "main" else profileId.take(8)}-"

    private fun store(context: Context, folder: Uri, name: String, bytes: ByteArray) {
        val parent = DocumentsContract.buildDocumentUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
        val document = checkNotNull(DocumentsContract.createDocument(context.contentResolver, parent, "application/octet-stream", name))
        try {
            checkNotNull(context.contentResolver.openOutputStream(document, "w")).use { it.write(bytes) }
        } catch (error: Exception) {
            // A partial file would later count as the newest copy.
            runCatching { DocumentsContract.deleteDocument(context.contentResolver, document) }
            throw error
        }
    }

    private fun names(context: Context, folder: Uri): Map<Uri, String> {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
        val columns = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        return checkNotNull(context.contentResolver.query(children, columns, null, null, null)).use { cursor ->
            buildMap {
                while (cursor.moveToNext()) {
                    put(DocumentsContract.buildDocumentUriUsingTree(folder, cursor.getString(0)), cursor.getString(1).orEmpty())
                }
            }
        }
    }

    private fun release(context: Context, folder: Uri) {
        runCatching { context.contentResolver.releasePersistableUriPermission(folder, FOLDER_ACCESS) }
    }

    private fun file(context: Context) = AtomicFile(File(context.noBackupFilesDir, "auto-backup.properties"))

    private fun read(context: Context): Properties? = file(context).takeIf { it.baseFile.exists() }
        ?.let { file -> Properties().apply { file.openRead().use(::load) } }

    private fun write(context: Context, state: Properties) {
        val file = file(context)
        val output = file.startWrite()
        try {
            state.store(output, null)
            file.finishWrite(output)
        } catch (error: Exception) {
            file.failWrite(output)
            throw error
        }
        publish(state)
    }

    private fun publish(state: Properties?) {
        _status.value = state?.let {
            AutoBackupStatus(
                folder = DocumentsContract.getTreeDocumentId(it.getProperty(FOLDER).toUri()).substringAfter(':')
                    .removePrefix("/storage/emulated/0/").ifBlank { "/" },
                lastSuccess = it.getProperty(LAST_SUCCESS)?.toLongOrNull(),
                failed = it.getProperty(FAILED) != null,
            )
        }
    }

    private fun ByteArray.encoded() = Base64.getEncoder().encodeToString(this)
    private fun String.decoded() = Base64.getDecoder().decode(this)

    private const val WORK = "selia-cycles-auto-backup"
    private const val FOLDER = "folder"
    private const val SALT = "salt"
    private const val ITERATIONS = "iterations"
    private const val SECRET = "secret"
    private const val LAST_SUCCESS = "last_success"
    private const val FAILED = "failed"
    private const val FINGERPRINT = "fingerprint_"
    private const val FOLDER_ACCESS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    private val TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss")
}

class AutoBackupWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    // The next daily run repeats a failed copy; Settings shows the failure until then.
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        AutoBackup.run(applicationContext)
        Result.success()
    }
}
