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
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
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

internal enum class AutoBackupResult { SAVED, NOTHING_TO_SAVE, PARTIAL_SETUP, FAILED }

internal enum class BackupAction { KEEP, REPAIR, CREATE }

internal interface BackupFolder {
    fun files(): Map<Uri, String>
    fun create(name: String): Uri
    fun write(document: Uri, bytes: ByteArray)
    fun open(document: Uri): InputStream
    fun delete(document: Uri)
}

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

    fun enable(
        context: Context,
        folder: Uri,
        key: BackupKey,
        destination: BackupFolder = DocumentsFolder(context, folder),
        schedule: () -> Unit = { scheduleWork(context) },
    ): AutoBackupResult = synchronized(lock) {
        val previous = readFile(context)
        val oldFolder = previous?.getProperty(FOLDER)?.toUri()
        changeFolder(context, oldFolder, folder) {
            val state = Properties().apply {
                setProperty(FOLDER, folder.toString())
                setProperty(FOLDER_NAME, folderName(context, folder))
                // A provider can refuse rollback deletion. Files from an uncommitted password
                // must never count towards the working setup's three recoverable copies.
                setProperty(INSTALLATION, UUID.randomUUID().toString())
                // The records in this app's private storage are readable to the same reader, so the key adds no exposure.
                setProperty(SALT, key.salt.encoded())
                setProperty(ITERATIONS, key.iterations.toString())
                setProperty(SECRET, key.secret.encoded())
            }
            backUpProfiles(context, state, destination, configuring = true) {
                schedule()
                try {
                    write(context, state)
                } catch (error: Exception) {
                    if (oldFolder == null) WorkManager.getInstance(context).cancelUniqueWork(WORK)
                    throw error
                }
            }
        }
    }

    private fun scheduleWork(context: Context) {
        val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(1, TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build()).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, request).result.get()
    }

    internal fun changeFolder(context: Context, previous: Uri?, folder: Uri, configure: () -> AutoBackupResult): AutoBackupResult {
        val resolver = context.contentResolver
        val existing = resolver.persistedUriPermissions.firstOrNull { it.uri == folder }
        resolver.takePersistableUriPermission(folder, FOLDER_ACCESS)
        val result = try {
            configure()
        } catch (error: Exception) {
            if (previous != folder) {
                val read = if (existing?.isReadPermission == true) 0 else Intent.FLAG_GRANT_READ_URI_PERMISSION
                val write = if (existing?.isWritePermission == true) 0 else Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                val added = read or write
                if (added != 0) release(context, folder, added)
            }
            throw error
        }
        if (previous != null && previous != folder) release(context, previous)
        return result
    }

    fun disable(context: Context) = synchronized(lock) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK)
        val previous = read(context) ?: return@synchronized
        release(context, previous.getProperty(FOLDER).toUri())
        write(context, Properties().apply { setProperty(INSTALLATION, previous.getProperty(INSTALLATION)) })
    }

    /** Writes each calendar that changed since its last copy. One unreadable calendar does not stop the others. */
    fun run(context: Context): AutoBackupResult = synchronized(lock) {
        val state = read(context) ?: return@synchronized AutoBackupResult.FAILED
        backUpProfiles(context, state, DocumentsFolder(context, state.getProperty(FOLDER).toUri()), configuring = false) {
            write(context, state)
        }
    }

    private fun backUpProfiles(
        context: Context,
        state: Properties,
        folder: BackupFolder,
        configuring: Boolean,
        persist: () -> Unit,
    ): AutoBackupResult {
        val batch = BackupBatch(folder)
        val result: AutoBackupResult
        try {
            val results = runCatching { LocalProfiles(context).profiles() }.fold(
                onSuccess = { profiles -> profiles.map { profile -> runCatching { backUp(context, state, profile.id, batch) } } },
                onFailure = { listOf(Result.failure(it)) },
            )
            val failures = results.mapNotNull { it.exceptionOrNull() }
            failures.forEach { Log.e("SeliaCycles", "Automatic backup failed (${it.javaClass.simpleName})") }
            // An unreadable calendar does not invalidate a folder that accepted the other calendars.
            if (configuring) {
                check(!batch.folderFailed) { "Could not write to the backup folder" }
                check(failures.isEmpty() || batch.created.isNotEmpty()) { "No calendar could be backed up" }
                if (batch.created.isEmpty()) folder.files()
            }
            result = when {
                failures.isNotEmpty() && configuring -> AutoBackupResult.PARTIAL_SETUP
                failures.isNotEmpty() -> AutoBackupResult.FAILED
                results.none { it.getOrThrow() } -> AutoBackupResult.NOTHING_TO_SAVE
                else -> AutoBackupResult.SAVED
            }
            if (result == AutoBackupResult.SAVED) state.setProperty(LAST_SUCCESS, System.currentTimeMillis().toString())
            if (failures.isNotEmpty()) state.setProperty(FAILED, "true") else state.remove(FAILED)
            persist()
        } catch (error: Exception) {
            batch.created.forEach(batch::delete)
            throw error
        }
        // Never rotate history until the new key and all recorded copies are durable.
        batch.expired.forEach(batch::delete)
        return result
    }

    private class BackupBatch(private val folder: BackupFolder) {
        val created = mutableSetOf<Uri>()
        val expired = mutableSetOf<Uri>()
        var folderFailed = false

        fun <T> access(block: BackupFolder.() -> T): T = try {
            folder.block()
        } catch (error: Exception) {
            folderFailed = true
            throw error
        }

        fun delete(document: Uri) {
            runCatching { folder.delete(document) }.onFailure {
                Log.w("SeliaCycles", "Backup cleanup failed (${it.javaClass.simpleName})")
            }
        }
    }

    /** Returns whether the folder now holds a current copy; false when the calendar has no records yet. */
    private fun backUp(context: Context, state: Properties, profileId: String, batch: BackupBatch): Boolean {
        val transfer = synchronized(LocalProfiles.lock) {
            if (!context.getDatabasePath(profileDatabaseName(profileId)).exists()) return false
            CycleStore(context, profileId).use { SeliaTransfer(it.load(), it.loadForecastSnapshots()) }
        }
        if (transfer.backup.logs.isEmpty()) return false
        // Retention must still find copies written before the app was renamed.
        val prefix = "Selia-Cycles-auto-${state.getProperty(INSTALLATION)}-" +
            "${if (profileId == LocalProfiles.DEFAULT_ID) "main" else profileId.take(8)}-"
        val fingerprint = MessageDigest.getInstance("SHA-256").digest(SeliaBackupCodec.encode(transfer)).encoded()
        val before = batch.access { files() }
        val action = batch.access {
            backupAction(state, profileId, fingerprint) { name ->
                before.entries.firstOrNull { it.value == name }?.let { open(it.key) }
            }
        }
        if (action == BackupAction.KEEP) return true
        val key = BackupKey(state.getProperty(SALT).decoded(), state.getProperty(ITERATIONS).toInt(), state.getProperty(SECRET).decoded())
        val archive = ByteArrayOutputStream().also { MyCalendarExporter(context).write(transfer, it) }.toByteArray()
        val name = nextBackupName(before.values, prefix, LocalDateTime.now())
        val bytes = BackupCrypto.encrypt(archive, key)
        val created = batch.access {
            val document = create(name)
            check(document !in before && document !in batch.created) { "Provider reused a document" }
            try {
                write(document, bytes)
                recordCopy(state, profileId, fingerprint, name, bytes, open(document))
            } catch (error: Exception) {
                batch.delete(document)
                throw error
            }
            batch.created += document
            document
        }
        // Repairing the same version (including upgrades without a checksum) must not evict an older one.
        if (action == BackupAction.CREATE) {
            val files = batch.access { files() }
            if (files[created] == name) {
                val expired = expiredVerifiedHistory(state, profileId, files.values.toList(), prefix)
                batch.expired += before.filter { (uri, oldName) -> oldName in expired && files[uri] == oldName }.keys
            }
        }
        return true
    }

    // Failed writes can leave files behind when the provider also rejects deletion.
    // Never use those filenames as proof that three successful backups exist.
    internal fun expiredVerifiedHistory(state: Properties, profileId: String, names: List<String>, prefix: String): Set<String> {
        val verified = state.getProperty(HISTORY + profileId).orEmpty().split(',')
            .filter { it.startsWith(prefix) && it in names }.distinct()
        if (verified.size < KEPT_BACKUPS) return emptySet()
        return expiredBackups(names, prefix).filterTo(mutableSetOf()) { it < verified.min() }
    }

    internal fun backupAction(state: Properties, profileId: String, fingerprint: String, open: (String) -> InputStream?): BackupAction {
        if (state.getProperty(FINGERPRINT + profileId) != fingerprint) return BackupAction.CREATE
        val name = state.getProperty(COPY + profileId) ?: return BackupAction.REPAIR
        val digest = state.getProperty(DIGEST + profileId) ?: return BackupAction.REPAIR
        val size = state.getProperty(SIZE + profileId)?.toIntOrNull() ?: return BackupAction.REPAIR
        if (size !in 1..BackupCrypto.MAX_FILE_BYTES) return BackupAction.REPAIR
        val matches = open(name)?.use { matchesCopy(it, size, digest) } ?: false
        return if (matches) BackupAction.KEEP else BackupAction.REPAIR
    }

    internal fun recordCopy(state: Properties, profileId: String, fingerprint: String, name: String, bytes: ByteArray, input: InputStream) {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes).encoded()
        check(input.use { matchesCopy(it, bytes.size, digest) }) { "Incomplete backup" }
        val previous = state.getProperty(HISTORY + profileId).orEmpty().split(',').filter(String::isNotEmpty)
        val retained = if (state.getProperty(FINGERPRINT + profileId) == fingerprint) previous.drop(1) else previous
        state.setProperty(HISTORY + profileId, (listOf(name) + retained).take(KEPT_BACKUPS).joinToString(","))
        state.setProperty(FINGERPRINT + profileId, fingerprint)
        state.setProperty(COPY + profileId, name)
        state.setProperty(DIGEST + profileId, digest)
        state.setProperty(SIZE + profileId, bytes.size.toString())
    }

    private fun matchesCopy(input: InputStream, size: Int, expectedDigest: String): Boolean {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var remaining = size
        while (remaining > 0) {
            val count = input.read(buffer, 0, minOf(remaining, buffer.size))
            if (count <= 0) return false
            digest.update(buffer, 0, count)
            remaining -= count
        }
        return input.read() == -1 && digest.digest().encoded() == expectedDigest
    }

    private class DocumentsFolder(context: Context, private val folder: Uri) : BackupFolder {
        private val resolver = context.contentResolver

        override fun create(name: String): Uri {
            val parent = DocumentsContract.buildDocumentUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
            val document = checkNotNull(DocumentsContract.createDocument(resolver, parent, "application/octet-stream", name))
            val id = DocumentsContract.getDocumentId(document)
            check(document != parent && document == DocumentsContract.buildDocumentUriUsingTree(folder, id))
            return document
        }

        override fun write(document: Uri, bytes: ByteArray) {
            checkNotNull(resolver.openOutputStream(document, "w")).use { it.write(bytes) }
        }

        override fun open(document: Uri): InputStream = checkNotNull(resolver.openInputStream(document))

        override fun delete(document: Uri) {
            check(DocumentsContract.deleteDocument(resolver, document))
        }

        override fun files(): Map<Uri, String> {
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
            val columns = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            return checkNotNull(resolver.query(children, columns, null, null, null)).use { cursor ->
                buildMap {
                    while (cursor.moveToNext()) {
                        put(DocumentsContract.buildDocumentUriUsingTree(folder, cursor.getString(0)), cursor.getString(1).orEmpty())
                    }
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

    private fun release(context: Context, folder: Uri, flags: Int = FOLDER_ACCESS) {
        runCatching { context.contentResolver.releasePersistableUriPermission(folder, flags) }
    }

    private fun file(context: Context) = AtomicFile(File(context.noBackupFilesDir, "auto-backup.properties"))

    /** Null while automatic backup is off. */
    private fun read(context: Context): Properties? = readFile(context)?.takeIf { it.getProperty(FOLDER) != null }

    private fun readFile(context: Context): Properties? = file(context).takeIf { it.baseFile.exists() }
        ?.let { file -> Properties().apply { file.openRead().use(::load) } }

    private fun write(context: Context, state: Properties) {
        val target = file(context).baseFile
        val staged = File.createTempFile("auto-backup-", ".tmp", target.parentFile)
        try {
            staged.outputStream().use { output ->
                state.store(output, null)
                output.fd.sync()
            }
            // Verify before committing. A failed read after replacement cannot safely trigger rollback.
            check(staged.inputStream().use { Properties().apply { load(it) } } == state)
            Files.move(staged.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            staged.delete()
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
    private const val HISTORY = "history_"
    private const val DIGEST = "digest_"
    private const val SIZE = "size_"
    private const val FOLDER_ACCESS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
}

class AutoBackupWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    // The next daily run repeats a failed copy; Settings shows the failure until then.
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        AutoBackup.run(applicationContext)
        Result.success()
    }
}
