package com.majkeylab.seliacycles

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class CycleContent(
    val backup: CycleBackup = CycleBackup(),
    val forecastSnapshots: Map<java.time.YearMonth, ForecastSnapshot> = emptyMap(),
    val referenceDate: java.time.LocalDate = java.time.LocalDate.now(),
) {
    internal val model = CycleModel(backup, forecastSnapshots, referenceDate)

    val logsByDay: Map<java.time.LocalDate, DayLog> get() = model.logsByDay

    val prediction: CyclePrediction get() = model.prediction

    // Computed with the content, so the first frame after loading never waits for it.
    val periodEstimates: List<PeriodEstimate> = model.calendarEstimates

    val todayInsight: DailyCycleInsight = model.forDate(referenceDate)

    /** Not needed on the first screen, so the view model computes it in the background after loading. */
    internal val history by lazy { HistoryAnalysis(this) }
    internal val trackerFilters by lazy { TrackerFilter.availableFilters(backup.logs) }

    // Only the last six months contribute to suggestions, even with a long imported history.
    private val recentLogs by lazy {
        (0L..180L).mapNotNull { logsByDay[referenceDate.minusDays(it)] }
    }
    internal val suggestedSymptoms by lazy { quickSymptoms(recentLogs, referenceDate, backup.settings.profile.lifeSituation) }
    internal val suggestedTags by lazy { knownTags(recentLogs, referenceDate, count = 8) }
}

/** Takes back one start or end of a period, as long as nothing else changed the same days. */
data class PeriodUndo(
    val profileId: String,
    val before: Map<java.time.LocalDate, BleedingState>,
    val after: Map<java.time.LocalDate, BleedingState>,
    val activeStartBefore: java.time.LocalDate?,
    val activeStartAfter: java.time.LocalDate?,
)

/** A protected backup that waits for its password. */
data class BackupPasswordRequest(val uri: Uri, val profileId: String, val wrong: Boolean)

data class AppState(
    val content: CycleContent = CycleContent(),
    val activeProfile: LocalProfile = LocalProfile(LocalProfiles.DEFAULT_ID, ""),
    val profiles: List<LocalProfile> = listOf(activeProfile),
    val calendarPermissionGranted: Boolean = false,
    val selectedCalendarId: Long? = null,
    val calendarSyncEnabled: Boolean = false,
    val calendarCleanupPreview: CalendarCleanupPreview? = null,
    val deviceCalendars: List<DeviceCalendar> = emptyList(),
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
    val busy: Boolean = false,
    val myCalendarPreview: MyCalendarPreview? = null,
    val passwordRequest: BackupPasswordRequest? = null,
    val pendingSettings: AppSettings? = null,
    @param:StringRes val message: Int? = null,
    @param:StringRes val exportMessage: Int? = null,
) {
    val visibleMessage get() = exportMessage ?: message
    val backup get() = pendingSettings?.let { content.backup.copy(settings = it) } ?: content.backup
    val forecastSnapshots get() = content.forecastSnapshots
    val referenceDate get() = content.referenceDate
    val logsByDay get() = content.logsByDay
    val prediction get() = content.prediction
    val periodEstimates get() = content.periodEstimates
    val todayInsight get() = content.todayInsight
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val localProfiles = LocalProfiles(application)
    private var session = openSession(localProfiles.selected())
    private val myCalendarImporter = MyCalendarImporter(application)
    private val myCalendarExporter = MyCalendarExporter(application)
    private val storeMutex = Mutex()
    private var storeRevision = 0L
    private val _state = MutableStateFlow(AppState(activeProfile = session.profile, profiles = localProfiles.profiles()))
    val state = _state.asStateFlow()
    private val _calendarDestination = MutableStateFlow<Pair<String, java.time.LocalDate>?>(null)
    val calendarDestination = _calendarDestination.asStateFlow()

    fun openCalendar(profileId: String, day: java.time.LocalDate) {
        if (day !in DayLog.MIN_DATE..DayLog.MAX_DATE || _state.value.profiles.none { it.id == profileId }) return
        _calendarDestination.value = profileId to day
        selectProfile(profileId)
    }

    fun consumeCalendarDestination() { _calendarDestination.value = null }

    private val _undo = MutableStateFlow<PeriodUndo?>(null)
    val undo = _undo.asStateFlow()
    internal val autoBackup = AutoBackup.status
    // Retain one editor operation across activity recreation.
    var editorSaveResult: Deferred<Boolean>? = null
        private set

    /** A newer request took over before this change reached the screen. Requests that end without a reload must check it. */
    private var unpublishedChange = false

    /** The password never leaves memory, so a restarted app asks again instead of writing an unprotected file. */
    private var exportPassword: String? = null

    /** Outlives this view model, so closing the app or switching the profile right after a change does not drop the last copy. */
    private val calendarScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val latestCalendarContent = mutableMapOf<String, CycleContent>()

    // Keep this below every property: a fast load can finish inside this block.
    init {
        reload()
        // A notification or a second window, opened from a widget, can change the same records.
        viewModelScope.launch { StoreChanges.latest.drop(1).collect { if (it.source !== this@MainViewModel && !_state.value.loadFailed) reload() } }
        viewModelScope.launch(Dispatchers.IO) { runCatching { AutoBackup.load(application) }
            .onFailure { Log.e("SeliaCycles", "Automatic backup settings are unreadable", it) } }
        viewModelScope.launch {
            runCatching { storeMutex.withLock {
                withContext(Dispatchers.IO) {
                    // The first load schedules the open profile itself.
                    localProfiles.profiles().filter { it.id != session.profile.id }.forEach { profile ->
                        CycleStore(application, profile.id).use {
                            val backup = it.load()
                            ReminderWorker.sync(application, backup.settings, profile.id)
                            ContraceptionReminder.sync(application, backup, profile.id)
                        }
                    }
                }
            } }.onFailure {
                Log.e("SeliaCycles", "Profile reminder initialization failed", it)
                _state.value = _state.value.copy(message = R.string.operation_failed)
            }
        }
    }

    private fun openSession(profile: LocalProfile): ProfileSession = ProfileSession(
        profile, CycleStore(getApplication(), profile.id), CalendarMirror(getApplication(), profile.id),
    )

    fun selectProfile(id: String) {
        val profile = _state.value.profiles.firstOrNull { it.id == id } ?: return
        if (_state.value.activeProfile.id == id && !_state.value.loading) return
        val revision = ++storeRevision
        _state.value = AppState(activeProfile = profile, profiles = _state.value.profiles, busy = true)
        viewModelScope.launch {
            val result = runCatching {
                storeMutex.withLock {
                    if (revision != storeRevision) return@withLock
                    withContext(NonCancellable) {
                        val next = withContext(Dispatchers.IO) {
                            val currentProfile = localProfiles.profiles().first { it.id == id }
                            val opened = openSession(currentProfile)
                            try {
                                localProfiles.select(id)
                                session.store.close()
                            } catch (error: Exception) {
                                opened.store.close()
                                throw error
                            }
                            opened
                        }
                        session = next
                    }
                }
            }
            if (revision == storeRevision) reload(if (result.isFailure) R.string.operation_failed else null, revision)
        }
    }

    fun createProfile(name: String, mode: UiMode, icon: ProfileIcon = ProfileIcon.PERSON) = viewModelScope.launch {
        if (!acceptsProfile()) return@launch
        val revision = ++storeRevision
        _state.value = _state.value.copy(busy = true, message = null)
        val result = runCatching {
            storeMutex.withLock { withContext(Dispatchers.IO) {
                localProfiles.create(name, mode, icon) to localProfiles.profiles()
            } }
        }
        if (revision != storeRevision) return@launch
        result.fold(onSuccess = { (profile, profiles) ->
            _state.value = _state.value.copy(profiles = profiles, busy = false)
            selectProfile(profile.id)
        }, onFailure = { reload(R.string.operation_failed, revision) })
    }

    fun updateProfile(name: String, mode: UiMode, icon: ProfileIcon? = null) = runStoreAction {
        localProfiles.update(profile.id, name, mode, icon)
    }

    fun deleteProfile() = viewModelScope.launch {
        if (!acceptsProfile()) return@launch
        val target = session
        if (target.profile.id == LocalProfiles.DEFAULT_ID) return@launch
        val revision = ++storeRevision
        _state.value = _state.value.copy(busy = true, message = null, myCalendarPreview = null)
        val result = runCatching {
            storeMutex.withLock {
                check(session === target)
                withContext(NonCancellable) {
                    val next = withContext(Dispatchers.IO) {
                        if (target.calendarMirror.selectedCalendarId() != null) target.calendarMirror.disconnect()
                        synchronized(LocalProfiles.lock) {
                            ReminderWorker.cancel(getApplication(), target.profile.id)
                            ContraceptionReminder.cancel(getApplication(), target.profile.id, clearHistory = true)
                            target.store.close()
                            check(getApplication<Application>().deleteDatabase(profileDatabaseName(target.profile.id)))
                            localProfiles.remove(target.profile.id)
                        }
                        openSession(localProfiles.selected())
                    }
                    session = next
                }
            }
        }
        if (result.isSuccess) StoreChanges.notifyChanged(this@MainViewModel)
        if (revision == storeRevision) reload(if (result.isFailure) R.string.operation_failed else null, revision)
    }

    fun saveLog(opened: DayLog, edited: DayLog) = runStoreAction {
        store.updateLog(edited.day) { stored -> stored.withEdits(opened, edited) }
    }.also { editorSaveResult = it }

    /** One-tap entries. The change applies to the stored day, so quick consecutive taps add up. */
    fun quickLog(day: java.time.LocalDate, change: (DayLog) -> DayLog) = runStoreAction { store.updateLog(day, change) }

    fun startPeriod(day: java.time.LocalDate) = changePeriod { backup ->
        PeriodActions.start(day, backup.logs, CycleInsights.prediction(backup, java.time.LocalDate.now()).averagePeriodLength) to day
    }

    fun endPeriod(day: java.time.LocalDate, suggestedStart: java.time.LocalDate?) = changePeriod { backup ->
        PeriodActions.end(day, backup.logs, backup.settings.activePeriodStart ?: suggestedStart) to null
    }

    /** One tap writes several days, so every such change can be taken back. */
    private fun changePeriod(change: (CycleBackup) -> Pair<List<DayLog>, java.time.LocalDate?>) = viewModelScope.async {
        var undo: PeriodUndo? = null
        _undo.value = null
        val saved = runStoreAction {
            val backup = store.load()
            val (logs, activeStart) = change(backup)
            store.savePeriodState(logs, backup.settings.copy(activePeriodStart = activeStart))
            val before = PeriodActions.bleedingBefore(backup.logs, logs)
            val after = logs.associateBy(DayLog::day)
            undo = PeriodUndo(profile.id, before, before.mapValues { (day, _) -> BleedingState.of(after[day]) },
                backup.settings.activePeriodStart, activeStart)
        }.await()
        // A quick next entry replaces the result of this one, but the period is stored and can still be taken back.
        _undo.value = undo?.takeIf { it.before.isNotEmpty() }
        saved
    }

    fun undoPeriod(undo: PeriodUndo) {
        consumeUndo(undo)
        if (undo.profileId != session.profile.id) return
        runStoreAction {
            val backup = store.load()
            val current = backup.logs.associateBy(DayLog::day)
            check(backup.settings.activePeriodStart == undo.activeStartAfter &&
                undo.after.all { (day, state) -> BleedingState.of(current[day]) == state }) { "The period changed again" }
            store.savePeriodState(PeriodActions.restoreBleeding(backup.logs, undo.before),
                backup.settings.copy(activePeriodStart = undo.activeStartBefore))
        }
    }

    fun consumeUndo(shown: PeriodUndo) { _undo.compareAndSet(shown, null) }

    /** Answers from the first start. The lengths stay defaults that recorded cycles replace. */
    fun setUpCycle(lastPeriodStart: java.time.LocalDate, periodLength: Int, cycleLength: Int) = runStoreAction {
        val backup = store.load()
        val today = java.time.LocalDate.now()
        val days = (0L until periodLength.toLong()).map(lastPeriodStart::plusDays).toSet()
        store.savePeriodState(
            PeriodActions.replace(lastPeriodStart, days, backup.logs, today),
            backup.settings.copy(cycleLength = cycleLength, periodLength = periodLength,
                activePeriodStart = lastPeriodStart.takeIf { days.max() >= today }),
        )
    }

    fun savePeriodDays(day: java.time.LocalDate, selectedDays: Set<java.time.LocalDate>) = runStoreAction {
        val backup = store.load()
        val today = java.time.LocalDate.now()
        _undo.value = null
        val originalDays = PeriodActions.periodDays(day, backup.logs)
        val logs = PeriodActions.replace(day, selectedDays, backup.logs, today)
        val active = PeriodActions.activeStartAfterEdit(backup.settings.activePeriodStart, originalDays, logs, today)
        store.savePeriodState(logs, backup.settings.copy(activePeriodStart = active))
    }.also { editorSaveResult = it }

    fun saveSettings(settings: AppSettings, expectedProfileId: String? = _state.value.activeProfile.id) {
        if (!acceptsProfile(expectedProfileId)) return
        val previous = _state.value.backup.settings
        _state.value = _state.value.copy(pendingSettings = settings)
        runStoreAction {
            // A queued edit must not overwrite fields changed by a period action or import.
            store.saveSettingsChanges(previous, settings)
        }
    }

    fun clearAll() = viewModelScope.launch {
        if (!acceptsProfile()) return@launch
        val target = session
        val revision = ++storeRevision
        _state.value = _state.value.copy(busy = true, message = null, myCalendarPreview = null)
        val result = runCatching {
            storeMutex.withLock {
                check(session === target)
                withContext(Dispatchers.IO) {
                    val calendarConnected = target.calendarMirror.selectedCalendarId() != null
                    target.store.clearAll()
                    ReminderWorker.cancel(getApplication(), target.profile.id)
                    ContraceptionReminder.cancel(getApplication(), target.profile.id, clearHistory = true)
                    calendarConnected && runCatching { target.calendarMirror.disconnect() }.isFailure
                }
            }
        }
        if (result.isSuccess) StoreChanges.notifyChanged(this@MainViewModel)
        if (revision != storeRevision) {
            unpublishedChange = true
            return@launch
        }
        reload(result.fold(
            onSuccess = { calendarFailed -> if (calendarFailed) R.string.calendar_cleanup_pending else null },
            onFailure = { R.string.operation_failed },
        ), revision)
    }

    fun calendarPermissionChanged() {
        if (!_state.value.busy && !_state.value.loadFailed) reload()
    }

    fun refreshForToday() {
        if (!_state.value.busy && !_state.value.loadFailed && _state.value.referenceDate != java.time.LocalDate.now()) reload()
    }

    fun retryLoad() {
        if (!_state.value.loadFailed || _state.value.loading || _state.value.busy) return
        val revision = ++storeRevision
        _state.value = _state.value.copy(loading = true, loadFailed = false, busy = true, message = null)
        reload(revision = revision)
    }

    fun connectCalendar(calendarId: Long) = runStoreAction {
        calendarMirror.connect(
            calendarId = calendarId,
            backup = store.load(),
            snapshots = store.loadForecastSnapshots().associateBy(ForecastSnapshot::month),
        )
    }

    fun disconnectCalendar() = runStoreAction {
        try {
            calendarMirror.disconnect()
        } finally {
            val settings = store.load().settings
            if (settings.partnerViewEnabled) store.saveSettings(settings.copy(partnerViewEnabled = false))
        }
    }

    fun previewCalendarCleanup(calendarId: Long) = viewModelScope.launch {
        if (!acceptsProfile() || _state.value.busy) return@launch
        val target = session
        val revision = ++storeRevision
        _state.value = _state.value.copy(busy = true, message = null, calendarCleanupPreview = null)
        val result = runCatching { storeMutex.withLock {
            check(session === target)
            withContext(Dispatchers.IO) {
                try { target.calendarMirror.previewCleanup(calendarId) } finally {
                    val settings = target.store.load().settings
                    if (settings.partnerViewEnabled) target.store.saveSettings(settings.copy(partnerViewEnabled = false))
                }
            }
        } }.onFailure { if (it is CancellationException) throw it }
        if (revision != storeRevision) return@launch
        _state.value = _state.value.copy(calendarCleanupPreview = result.getOrNull())
        reload(when (result.exceptionOrNull()) {
            null -> null
            is CalendarCleanupException -> R.string.calendar_cleanup_pending
            else -> R.string.operation_failed
        }, revision)
    }

    fun cancelCalendarCleanup() {
        _state.value = _state.value.copy(calendarCleanupPreview = null)
    }

    fun deleteCalendarCopies(selectedIds: Set<Long>) {
        val preview = _state.value.calendarCleanupPreview ?: return
        if (!acceptsProfile(preview.profileId) || _state.value.busy) return
        _state.value = _state.value.copy(calendarCleanupPreview = null)
        runStoreAction(R.string.calendar_cleanup_complete) {
            calendarMirror.deletePreviewedEvents(preview, selectedIds)
        }
    }

    fun inspectMyCalendar(uri: Uri, expectedProfileId: String? = _state.value.activeProfile.id, password: String? = null) = viewModelScope.launch {
        if (!acceptsProfile(expectedProfileId)) return@launch
        val target = session
        val revision = ++storeRevision
        _state.value = _state.value.copy(busy = true, message = null, myCalendarPreview = null)
        val result = runCatching {
            storeMutex.withLock {
                check(session === target)
                withContext(Dispatchers.IO) {
                    checkNotNull(getApplication<Application>().contentResolver.openInputStream(uri)) { "Cannot open My Calendar backup" }
                        .buffered().use { inspectBackup(it, password) }
                }
            }
        }
        if (revision != storeRevision) return@launch
        result.fold(
            onSuccess = { preview ->
                _state.value = _state.value.copy(myCalendarPreview = preview, passwordRequest = null)
                reload(revision = revision)
            },
            onFailure = { error ->
                ensureActive()
                if (error is BackupPasswordException) {
                    _state.value = _state.value.copy(passwordRequest = BackupPasswordRequest(uri, target.profile.id, error.wrong))
                    reload(revision = revision)
                    return@launch
                }
                _state.value = _state.value.copy(passwordRequest = null)
                Log.e("SeliaCycles", "My Calendar import failed (${error.javaClass.simpleName})")
                reload(
                    message = when ((error as? MyCalendarFormatException)?.failure) {
                        MyCalendarFailure.UNSUPPORTED -> R.string.my_calendar_import_unsupported
                        MyCalendarFailure.EMPTY -> R.string.my_calendar_import_empty
                        MyCalendarFailure.DAMAGED, null -> R.string.my_calendar_import_damaged
                    },
                    revision = revision,
                )
            },
        )
    }

    private fun inspectBackup(input: java.io.InputStream, password: String?): MyCalendarPreview {
        if (!BackupCrypto.isProtected(input)) return myCalendarImporter.inspect(input)
        if (password == null) throw BackupPasswordException(wrong = false)
        val bytes = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(16_384)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (bytes.size() + count > BackupCrypto.MAX_FILE_BYTES) throw MyCalendarFormatException("Backup file is too large")
            bytes.write(buffer, 0, count)
        }
        return myCalendarImporter.inspect(BackupCrypto.decrypt(bytes.toByteArray(), password).inputStream())
    }

    fun cancelPasswordRequest() {
        _state.value = _state.value.copy(passwordRequest = null)
    }

    fun confirmMyCalendarImport(restoreSettings: Boolean) {
        val preview = _state.value.myCalendarPreview ?: return
        _state.value = _state.value.copy(myCalendarPreview = null)
        runStoreAction(R.string.my_calendar_import_complete) {
            preview.seliaTransfer?.let { store.mergeTransfer(it, restoreSettings) } ?: store.mergeImported(preview.logs)
        }
    }

    fun prepareExport(password: String?) { exportPassword = password }

    fun exportMyCalendar(uri: Uri, expectedProfileId: String? = _state.value.activeProfile.id, protect: Boolean = false) = viewModelScope.launch {
        if (!acceptsProfile(expectedProfileId)) return@launch
        val target = session
        val revision = ++storeRevision
        _state.value = _state.value.copy(busy = true, message = null, exportMessage = null)
        val result = runCatching {
            storeMutex.withLock {
                check(session === target)
                withContext(Dispatchers.IO) {
                    val transfer = SeliaTransfer(target.store.load(), target.store.loadForecastSnapshots())
                    fun open() = getApplication<Application>().contentResolver.openReplacing(uri)
                    if (protect) {
                        val key = BackupCrypto.deriveKey(checkNotNull(exportPassword) { "The export password is gone" })
                        val archive = java.io.ByteArrayOutputStream()
                        myCalendarExporter.write(transfer) { archive }
                        val protected = BackupCrypto.encrypt(archive.toByteArray(), key)
                        ensureActive()
                        open().use { it.write(protected) }
                    } else myCalendarExporter.write(transfer, ::open)
                }
            }
        }
        exportPassword = null
        val error = result.exceptionOrNull()
        ensureActive()
        if (error != null) Log.e("SeliaCycles", "My Calendar export failed (${error.javaClass.simpleName})")
        val current = _state.value
        if (session !== target || current.activeProfile.id != target.profile.id) return@launch
        val message = when (error) {
            null -> R.string.my_calendar_export_complete
            is MyCalendarExportLimit -> R.string.my_calendar_export_too_large
            else -> R.string.my_calendar_export_failed
        }
        // A queued edit owns the busy flag, but its reload must keep the export result.
        _state.value = current.copy(busy = revision != storeRevision && current.busy, exportMessage = message)
        if (unpublishedChange && revision == storeRevision) reload(revision = revision) else refreshForToday()
    }

    /** Writes the already loaded records; [localized] is used only for its resources. */
    fun exportReport(uri: Uri, localized: Context, expectedProfileId: String? = _state.value.activeProfile.id) {
        if (!acceptsProfile(expectedProfileId)) return
        val profile = session.profile
        val model = _state.value.content.model
        val resources = localized.createConfigurationContext(localized.resources.configuration)
        viewModelScope.launch {
            val failure = withContext(Dispatchers.IO) {
                runCatching {
                    val report = requireNotNull(CycleReport.from(model)) { "No recorded cycles" }
                    getApplication<Application>().contentResolver.openReplacing(uri).use { CycleReportPdf(resources, profile.name).write(report, it) }
                }.exceptionOrNull()
            }
            ensureActive()
            if (failure != null) Log.e("SeliaCycles", "Report export failed (${failure.javaClass.simpleName})")
            if (_state.value.activeProfile.id != profile.id) return@launch
            _state.value = _state.value.copy(exportMessage = if (failure == null) R.string.report_saved else R.string.report_failed)
        }
    }

    /** Starts daily copies and makes the first one now, so a wrong folder shows at once. */
    fun enableAutoBackup(folder: Uri) = viewModelScope.launch {
        val password = exportPassword
        exportPassword = null
        runAutoBackup(changingSetup = AutoBackup.status.value != null) {
            AutoBackup.enable(getApplication(), folder, BackupCrypto.deriveKey(checkNotNull(password) { "The backup password is gone" }))
        }
    }

    fun backUpNow() = viewModelScope.launch { runAutoBackup { AutoBackup.run(getApplication()) } }

    fun disableAutoBackup() = viewModelScope.launch {
        runAutoBackup {
            AutoBackup.disable(getApplication())
            null
        }
    }

    private suspend fun runAutoBackup(changingSetup: Boolean = false, action: () -> AutoBackupResult?) {
        val result = withContext(Dispatchers.IO) { runCatching(action) }
        result.exceptionOrNull()?.let { Log.e("SeliaCycles", "Automatic backup change failed (${it.javaClass.simpleName})") }
        _state.value = _state.value.copy(exportMessage = when (result.getOrDefault(AutoBackupResult.FAILED)) {
            AutoBackupResult.SAVED -> R.string.auto_backup_saved
            AutoBackupResult.PARTIAL_SETUP -> R.string.auto_backup_partial_setup
            AutoBackupResult.NOTHING_TO_SAVE -> R.string.auto_backup_empty
            AutoBackupResult.FAILED -> if (changingSetup) R.string.auto_backup_unchanged else R.string.auto_backup_failed_body
            null -> null
        })
    }

    fun cancelMyCalendarImport() {
        _state.value = _state.value.copy(myCalendarPreview = null)
    }

    fun permissionDenied() {
        _state.value = _state.value.copy(message = R.string.permission_denied)
    }

    fun consumeMessage(@StringRes shown: Int) {
        val current = _state.value
        if (current.visibleMessage != shown) return
        _state.value = if (current.exportMessage != null) current.copy(exportMessage = null)
            else current.copy(message = null)
    }

    private fun runStoreAction(@StringRes successMessage: Int? = null, action: suspend ProfileSession.() -> Unit) = viewModelScope.async {
        if (!acceptsProfile()) return@async false
        val target = session
        val revision = ++storeRevision
        _state.value = _state.value.copy(busy = true, message = null)
        val result = runCatching { storeMutex.withLock {
            check(session === target)
            withContext(Dispatchers.IO) { action(target) }
        } }.onFailure { if (it is CancellationException) throw it }
        if (result.isSuccess) StoreChanges.notifyChanged(this@MainViewModel)
        if (revision != storeRevision) {
            unpublishedChange = true
            return@async false
        }
        reload(when (result.exceptionOrNull()) {
            null -> successMessage
            is CalendarCleanupException -> R.string.calendar_cleanup_pending
            else -> R.string.operation_failed
        }, revision).join()
        result.isSuccess && revision == storeRevision && session === target
    }

    private fun reload(@StringRes message: Int? = null, revision: Long = storeRevision) = viewModelScope.launch {
        val referenceDate = java.time.LocalDate.now()
        val loaded = runCatching {
            storeMutex.withLock {
                if (revision != storeRevision) return@launch
                val target = session
                withContext(Dispatchers.IO) {
                    if (localProfiles.profiles().none { it.id == target.profile.id }) throw ProfileRemovedException()
                    val backup = target.store.load()
                    val existingSnapshots = target.store.loadForecastSnapshots()
                    val missingSnapshots = ForecastSnapshotPlanner.missingSnapshots(
                        backup = backup,
                        existing = existingSnapshots.associateBy(ForecastSnapshot::month),
                        referenceDate = referenceDate,
                    )
                    target.store.saveForecastSnapshots(missingSnapshots)
                    val forecastSnapshots = (existingSnapshots + missingSnapshots).associateBy(ForecastSnapshot::month)
                    val calendar = runCatching { target.calendarMirror.status() }
                    LoadedState(
                        content = CycleContent(backup, forecastSnapshots, referenceDate),
                        profiles = localProfiles.profiles(),
                        calendar = calendar.getOrElse {
                            CalendarMirrorSnapshot(
                                permissionGranted = target.calendarMirror.hasPermissions(),
                                selectedCalendarId = target.calendarMirror.selectedCalendarId(),
                                calendarSyncEnabled = target.calendarMirror.calendarSyncEnabled(),
                                calendars = emptyList(),
                            )
                        },
                        calendarFailed = calendar.isFailure,
                    )
                }
            }
        }
        if (revision != storeRevision) return@launch
        if (loaded.exceptionOrNull() is ProfileRemovedException) {
            // Another window deleted the profile that is open here.
            _state.value = _state.value.copy(profiles = localProfiles.profiles())
            selectProfile(localProfiles.selected().id)
            return@launch
        }
        unpublishedChange = false
        _state.value = loaded.fold(
            onSuccess = {
                AppState(
                    content = it.content,
                    profiles = it.profiles,
                    activeProfile = it.profiles.first { profile -> profile.id == session.profile.id },
                    calendarPermissionGranted = it.calendar.permissionGranted,
                    selectedCalendarId = it.calendar.selectedCalendarId,
                    calendarSyncEnabled = it.calendar.calendarSyncEnabled,
                    calendarCleanupPreview = _state.value.calendarCleanupPreview?.takeIf { preview -> preview.profileId == session.profile.id },
                    deviceCalendars = it.calendar.calendars,
                    loading = false,
                    myCalendarPreview = _state.value.myCalendarPreview,
                    passwordRequest = _state.value.passwordRequest,
                    exportMessage = _state.value.exportMessage,
                    message = message ?: if (it.calendarFailed) R.string.calendar_sync_failed else null,
                )
            },
            onFailure = {
                Log.e("SeliaCycles", "Profile reload failed", it)
                _state.value.copy(
                    activeProfile = session.profile,
                    content = if (_state.value.activeProfile.id == session.profile.id) _state.value.content else CycleContent(),
                    loading = false, loadFailed = true, busy = false, myCalendarPreview = null, passwordRequest = null, pendingSettings = null,
                    message = R.string.operation_failed,
                )
            },
        )
        // System services can be slow. A saved editor closes with the visible update and does not wait for them.
        val target = session
        loaded.onSuccess { updateCalendar(it.content, target) }
        viewModelScope.launch {
            loaded.getOrNull()?.let {
                launch(Dispatchers.Default) { it.content.trackerFilters; it.content.history }
                syncReminders(it.content.backup, target.profile.id, revision)
            }
            // Widget updates reread committed local data and never trigger calendar synchronization.
            withContext(Dispatchers.IO) {
                runCatching { CalendarWidget.refresh(getApplication()) }
                    .onFailure { Log.e("SeliaWidget", "Could not refresh home-screen widgets", it) }
            }
        }
        if (loaded.isSuccess) refreshForToday()
    }

    private fun updateCalendar(content: CycleContent, target: ProfileSession) {
        latestCalendarContent[target.profile.id] = content
        calendarScope.launch {
            val failure = storeMutex.withLock {
                // Only the newest records matter. The mirror checks by itself whether synchronization is still on.
                if (latestCalendarContent[target.profile.id] !== content) return@launch
                withContext(Dispatchers.IO) {
                    runCatching { target.calendarMirror.update(content.backup, content.forecastSnapshots) }.exceptionOrNull()
                }
            } ?: return@launch
            Log.e("SeliaCycles", "Calendar synchronization failed (${failure.javaClass.simpleName})")
            if (session === target) _state.value = _state.value.copy(message = R.string.calendar_sync_failed)
        }
    }

    private suspend fun syncReminders(backup: CycleBackup, profileId: String, revision: Long) {
        runCatching {
            storeMutex.withLock {
                // A newer change brings its own schedule; an older one must not replace it.
                if (revision == storeRevision) withContext(Dispatchers.IO) {
                    ReminderWorker.sync(getApplication(), backup.settings, profileId)
                    ContraceptionReminder.sync(getApplication(), backup, profileId)
                }
            }
        }.onFailure {
            if (it is CancellationException) throw it
            Log.e("SeliaCycles", "Reminder scheduling failed", it)
            _state.value = _state.value.copy(message = R.string.operation_failed)
        }
    }

    private fun acceptsProfile(expectedProfileId: String? = _state.value.activeProfile.id): Boolean {
        val current = _state.value
        val accepted = !current.loading && !current.loadFailed && current.activeProfile.id == session.profile.id &&
            expectedProfileId == session.profile.id
        if (!accepted) _state.value = current.copy(message = R.string.operation_failed)
        return accepted
    }

    override fun onCleared() {
        editorSaveResult = null
        CoroutineScope(Dispatchers.IO).launch { storeMutex.withLock { session.store.close() } }
    }
}

private class ProfileRemovedException : Exception("The open profile no longer exists")

private data class LoadedState(
    val content: CycleContent,
    val profiles: List<LocalProfile>,
    val calendar: CalendarMirrorSnapshot,
    val calendarFailed: Boolean,
)

private data class ProfileSession(val profile: LocalProfile, val store: CycleStore, val calendarMirror: CalendarMirror)
