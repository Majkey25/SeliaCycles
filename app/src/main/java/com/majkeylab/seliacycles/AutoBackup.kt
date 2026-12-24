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
import java.time.temporal.ChronoUnit
import java.util.Base64
import java.util.Properties
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

internal data class AutoBackupStatus(val folder: String, val lastSuccess: Long?, val failed: Boolean)

internal enum class AutoBackupResult { SAVED, NOTHING_TO_SAVE, FAILED }

/** Own files beyond the newest [KEPT_BACKUPS] of one profile. Other files in the folder are never returned. */
internal fun expiredBackups(names: List<String>, prefix: String): List<String> = names
    .filter { it.startsWith(prefix) && BACKUP_SUFFIX.matches(it.removePrefix(prefix)) }
    .sortedDescending().drop(KEPT_BACKUPS)

/** Later than every existing copy, even after the phone clock was wrong, so the newest file always sorts last. */
internal fun nextBackupName(names: Collection<String>, prefix: String, now: LocalDateTime): String {
    val newest = names.filter { it.startsWith(prefix) && BACKUP_SUFFIX.matches(it.removePrefix(prefix)) }.maxOrNull()
        ?.let { runCatching { LocalDateTime.parse(it.removePrefix(prefix).substringBefore('.'), TIMESTAMP) }.getOrNull() }
    val time = if (newest != null && newest >= now.truncatedTo(ChronoUnit.SECONDS)) newest.plusSeconds(1) else now
    return prefix + time.format(TIMESTAMP) + "." + BackupCrypto.EXTENSION
}

private val TIMESTAMP = DateTimeFormatter.ofPattern("uuuu-MM-dd-HHmmss")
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
        val previous = readFile(context)
        previous?.getProperty(FOLDER)?.takeIf { it != folder.toString() }?.let { release(context, it.toUri()) }
        context.contentResolver.takePersistableUriPermission(folder, FOLDER_ACCESS)
        write(context, Properties().apply {
            setProperty(FOLDER, folder.toString())
            setProperty(FOLDER_NAME, folderName(context, folder))
            // Another phone or an earlier installation can use the same folder. Its copies belong to it.
            setProperty(INSTALLATION, previous?.getProperty(INSTALLATION) ?: UUID.randomUUID().toString().take(8))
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
        val previous = read(context) ?: return@synchronized
        release(context, previous.getProperty(FOLDER).toUri())
        write(context, Properties().apply { setProperty(INSTALLATION, previous.getProperty(INSTALLATION)) })
    }

    /** Writes each calendar that changed since its last copy. One unreadable calendar does not stop the others. */
    fun run(context: Context, newKey: Boolean = false): AutoBackupResult = synchronized(lock) {
        val state = read(context) ?: return@synchronized AutoBackupResult.FAILED
        val results = runCatching { synchronized(LocalProfiles.lock) { LocalProfiles(context).profiles() } }.fold(
            onSuccess = { profiles -> profiles.map { profile -> runCatching { backUp(context, state, profile.id, newKey) } } },
            onFailure = { listOf(Result.failure(it)) },
        )
        val failures = results.mapNotNull { it.exceptionOrNull() }
        failures.forEach { Log.e("SeliaCycles", "Automatic backup failed (${it.javaClass.simpleName})") }
        val result = when {
            failures.isNotEmpty() -> AutoBackupResult.FAILED
            results.none { it.getOrThrow() } -> AutoBackupResult.NOTHING_TO_SAVE
            else -> AutoBackupResult.SAVED
        }
        if (result == AutoBackupResult.SAVED) state.setProperty(LAST_SUCCESS, System.currentTimeMillis().toString())
        if (result == AutoBackupResult.FAILED) state.setProperty(FAILED, "true") else state.remove(FAILED)
        write(context, state)
        result
    }

    /** Returns whether the folder now holds a current copy; false when the calendar has no records yet. */
    private fun backUp(context: Context, state: Properties, profileId: String, newKey: Boolean): Boolean {
        val folder = state.getProperty(FOLDER).toUri()
        val transfer = synchronized(LocalProfiles.lock) {
            if (!context.getDatabasePath(profileDatabaseName(profileId)).exists()) return false
            CycleStore(context, profileId).use { SeliaTransfer(it.load(), it.loadForecastSnapshots()) }
        }
        if (transfer.backup.logs.isEmpty()) return false
        val prefix = "Selia-Cycles-auto-${state.getProperty(INSTALLATION)}-" +
            "${if (profileId == LocalProfiles.DEFAULT_ID) "main" else profileId.take(8)}-"
        val fingerprint = MessageDigest.getInstance("SHA-256").digest(SeliaBackupCodec.encode(transfer)).encoded()
        val before = names(context, folder).values
        // Repeating the same content would push older versions out of the folder.
        if (!newKey && state.getProperty(FINGERPRINT + profileId) == fingerprint && state.getProperty(COPY + profileId) in before) return true
        val key = BackupKey(state.getProperty(SALT).decoded(), state.getProperty(ITERATIONS).toInt(), state.getProperty(SECRET).decoded())
        val archive = ByteArrayOutputStream().also { MyCalendarExporter(context).write(transfer, it) }.toByteArray()
        val name = nextBackupName(before, prefix, LocalDateTime.now())
        store(context, folder, name, BackupCrypto.encrypt(archive, key))
        state.setProperty(FINGERPRINT + profileId, fingerprint)
        state.setProperty(COPY + profileId, name)
        // Remove an old copy only after the new one is complete.
        val files = names(context, folder)
        val expired = expiredBackups(files.values.toList(), prefix).toSet()
        files.filterValues(expired::contains).keys.forEach { DocumentsContract.deleteDocument(context.contentResolver, it) }
        return true
    }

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

    /** Folder ids can be plain numbers, so ask for the name that the system picker showed. */
    private fun folderName(context: Context, folder: Uri): String {
        val id = DocumentsContract.getTreeDocumentId(folder)
        return runCatching {
            context.contentResolver.query(DocumentsContract.buildDocumentUriUsingTree(folder, id),
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
        }.getOrNull()?.takeIf(String::isNotBlank) ?: id.substringAfterLast('/')
    }

    private fun release(context: Context, folder: Uri) {
        runCatching { context.contentResolver.releasePersistableUriPermission(folder, FOLDER_ACCESS) }
    }

    private fun file(context: Context) = AtomicFile(File(context.noBackupFilesDir, "auto-backup.properties"))

    /** Null while automatic backup is off. */
    private fun read(context: Context): Properties? = readFile(context)?.takeIf { it.getProperty(FOLDER) != null }

    private fun readFile(context: Context): Properties? = file(context).takeIf { it.baseFile.exists() }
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
        _status.value = state?.takeIf { it.getProperty(FOLDER) != null }?.let {
            AutoBackupStatus(
                folder = it.getProperty(FOLDER_NAME),
                lastSuccess = it.getProperty(LAST_SUCCESS)?.toLongOrNull(),
                failed = it.getProperty(FAILED) != null,
            )
        }
    }

    private fun ByteArray.encoded() = Base64.getEncoder().encodeToString(this)
    private fun String.decoded() = Base64.getDecoder().decode(this)

    private const val WORK = "selia-cycles-auto-backup"
    private const val FOLDER = "folder"
    private const val FOLDER_NAME = "folder_name"
    private const val INSTALLATION = "installation"
    private const val SALT = "salt"
    private const val ITERATIONS = "iterations"
    private const val SECRET = "secret"
    private const val LAST_SUCCESS = "last_success"
    private const val FAILED = "failed"
    private const val FINGERPRINT = "fingerprint_"
    private const val COPY = "copy_"
    private const val FOLDER_ACCESS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
}

class AutoBackupWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    // The next daily run repeats a failed copy; Settings shows the failure until then.
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        AutoBackup.run(applicationContext)
        Result.success()
    }
}
