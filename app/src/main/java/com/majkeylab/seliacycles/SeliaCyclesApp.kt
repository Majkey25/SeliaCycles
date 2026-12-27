package com.majkeylab.seliacycles

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.launch

internal enum class Screen(
    @param:StringRes val label: Int,
    val selectedIcon: ImageVector,
    val icon: ImageVector,
) {
    TODAY(R.string.nav_today, Icons.Filled.Home, Icons.Outlined.Home),
    CALENDAR(R.string.nav_calendar, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    HISTORY(R.string.nav_history, Icons.Filled.History, Icons.Outlined.History),
    SETTINGS(R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
}

private enum class DaySheetMode { OVERVIEW, PERIOD, DETAILS, NOTE }

private enum class BackupDialog { EXPORT, AUTOMATIC }

/** From this width the navigation moves to the side and Today uses two columns. */
internal val WIDE_LAYOUT = 600.dp

@Composable
fun SeliaCyclesApp(
    state: AppState,
    viewModel: MainViewModel,
) {
    key(state.activeProfile.id, state.activeProfile.mode) {
        ProfileApp(state, viewModel)
    }
}

internal val AppState.showFertility: Boolean
    get() = activeProfile.mode != UiMode.SIMPLE && backup.settings.canEstimateFertility

@Composable
private fun ProfileApp(state: AppState, viewModel: MainViewModel) {
    val profileScope = rememberCoroutineScope()
    var screen by rememberSaveable { mutableStateOf(Screen.TODAY) }
    val screenStates = rememberSaveableStateHolder()
    var showProfiles by rememberSaveable { mutableStateOf(false) }
    var startCreatingProfile by rememberSaveable { mutableStateOf(false) }
    var documentProfileId by rememberSaveable { mutableStateOf<String?>(null) }
    var reminderProfileId by rememberSaveable { mutableStateOf<String?>(null) }
    var contraceptionPermissionPending by rememberSaveable { mutableStateOf(false) }
    var selectedDay by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var daySheetMode by rememberSaveable { mutableStateOf(DaySheetMode.OVERVIEW) }
    var returnToOverview by rememberSaveable { mutableStateOf(false) }
    var infoDialog by remember { mutableStateOf<InfoDialog?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var selfCareDay by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var calendarTargetDay by remember { mutableStateOf<LocalDate?>(null) }
    var calendarDay by remember { mutableStateOf<LocalDate?>(null) }
    var chosenDay by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var chosenOn by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    // A choice made yesterday must not collect today's entries.
    val shownDay = chosenDay?.takeIf { chosenOn == state.referenceDate } ?: state.referenceDate
    var phaseDay by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var settingsPage by rememberSaveable { mutableStateOf<SettingsPage?>(null) }
    var backupDialog by rememberSaveable { mutableStateOf<BackupDialog?>(null) }
    var protectExport by rememberSaveable { mutableStateOf(false) }
    val tracks = remember(state.content, state.showFertility) { CalendarTracks(state.content, state.showFertility) }
    val autoBackup by viewModel.autoBackup.collectAsStateWithLifecycle()
    val undo by viewModel.undo.collectAsStateWithLifecycle()
    val wide = LocalWindowInfo.current.containerDpSize.width >= WIDE_LAYOUT
    BackHandler(enabled = screen != Screen.TODAY || shownDay != state.referenceDate) {
        if (screen == Screen.TODAY) chosenDay = null else screen = Screen.TODAY
    }
    val widgetDestination by viewModel.calendarDestination.collectAsStateWithLifecycle()
    LaunchedEffect(widgetDestination, state.activeProfile.id, state.loading) {
        widgetDestination?.takeIf { it.first == state.activeProfile.id && !state.loading && !state.loadFailed }?.let {
            screen = Screen.CALENDAR
            calendarTargetDay = it.second
            selectedDay = it.second
            daySheetMode = DaySheetMode.OVERVIEW
            viewModel.consumeCalendarDestination()
        }
    }
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }

    val openMyCalendar = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.inspectMyCalendar(uri, documentProfileId)
        documentProfileId = null
    }
    val createMyCalendar = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        if (uri != null) viewModel.exportMyCalendar(uri, documentProfileId, protectExport)
        else viewModel.prepareExport(null)
        documentProfileId = null
    }
    val chooseBackupFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) viewModel.enableAutoBackup(uri) else viewModel.prepareExport(null)
    }

    val createReport = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        // The activity context carries the language chosen in the app.
        if (uri != null) viewModel.exportReport(uri, context, documentProfileId)
        documentProfileId = null
    }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted && reminderProfileId == state.activeProfile.id) {
            viewModel.saveSettings(if (contraceptionPermissionPending) state.backup.settings.copy(contraceptionReminderEnabled = true)
                else state.backup.settings.copy(reminderEnabled = true), reminderProfileId)
        }
        else viewModel.permissionDenied()
        reminderProfileId = null
        contraceptionPermissionPending = false
    }
    val calendarPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        if (CalendarMirror.REQUIRED_PERMISSIONS.all { result[it] == true }) viewModel.calendarPermissionChanged()
        else viewModel.permissionDenied()
    }

    val periodSaved = stringResource(R.string.period_saved)
    val undoLabel = stringResource(R.string.undo)
    state.visibleMessage?.let { message ->
        val text = stringResource(message)
        LaunchedEffect(message) {
            snackbar.showSnackbar(text)
            viewModel.consumeMessage(message)
        }
    }

    LaunchedEffect(undo) {
        val change = undo?.takeIf { it.profileId == state.activeProfile.id } ?: return@LaunchedEffect
        val result = snackbar.showSnackbar(periodSaved, actionLabel = undoLabel, duration = SnackbarDuration.Long)
        if (result == SnackbarResult.ActionPerformed) viewModel.undoPeriod(change) else viewModel.consumeUndo(change)
    }

    val importBackup = {
        documentProfileId = state.activeProfile.id
        openMyCalendar.launch(arrayOf("application/octet-stream", "*/*"))
    }
    val screens = Screen.entries.filter { state.activeProfile.mode != UiMode.SIMPLE || it != Screen.HISTORY }
    // Choosing the open tab again returns to its starting point.
    val openScreen = { item: Screen ->
        if (screen == item) when (item) {
            Screen.TODAY -> chosenDay = null
            Screen.CALENDAR -> calendarTargetDay = state.referenceDate
            Screen.SETTINGS -> settingsPage = null
            Screen.HISTORY -> Unit
        }
        screen = item
    }
    Row(Modifier.fillMaxSize()) {
        if (wide) NavigationRail {
            Spacer(Modifier.weight(1f))
            screens.forEach { item ->
                NavigationRailItem(selected = screen == item, onClick = { openScreen(item) },
                    icon = { ScreenIcon(item, screen == item) }, label = { Text(stringResource(item.label)) })
            }
            Spacer(Modifier.weight(1f))
        }
        Scaffold(
            modifier = Modifier.weight(1f).imePadding(),
            topBar = {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 4.dp).heightIn(min = 56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(screen.label), Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    ProfileSwitcher(state, viewModel::selectProfile,
                        onManage = { startCreatingProfile = false; showProfiles = true },
                        onCreate = { startCreatingProfile = true; showProfiles = true })
                }
            },
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                if (!wide) {
                    val day = when (screen) {
                        Screen.TODAY -> shownDay
                        Screen.CALENDAR -> calendarTargetDay ?: calendarDay ?: state.referenceDate
                        else -> state.referenceDate
                    }
                    FloatingDock(
                        screens = screens,
                        selected = screen,
                        onSelect = openScreen,
                        day = day,
                        canLog = !state.loading && !state.loadFailed && selectedDay == null,
                        busy = state.busy,
                        canEditPeriod = PeriodActions.canEdit(day, state.backup.logs, state.referenceDate),
                        onLog = { action ->
                            selectedDay = day
                            returnToOverview = false
                            daySheetMode = when (action) {
                                DockAction.PERIOD -> DaySheetMode.PERIOD
                                DockAction.SYMPTOMS -> DaySheetMode.DETAILS
                                DockAction.NOTE -> DaySheetMode.NOTE
                            }
                        },
                    )
                }
            },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                if (state.loadFailed) {
                    Column(Modifier.align(Alignment.Center).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.operation_failed))
                        Button(onClick = viewModel::retryLoad) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.profile_retry_load))
                        }
                    }
                } else if (state.loading) {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                } else AnimatedContent(
                    targetState = screen,
                    transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(70)) },
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize(),
                    label = "screen",
                ) { shown ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.widthIn(max = if (wide && shown == Screen.TODAY) 1000.dp else 600.dp).fillMaxSize()) {
                    screenStates.SaveableStateProvider(shown.name) {
                    when (shown) {
                        Screen.TODAY -> TodayScreen(state, tracks, shownDay, autoBackup?.failed == true, wide, TodayActions(
                            selectDay = {
                                chosenDay = it.takeIf { day -> day != state.referenceDate }
                                chosenOn = state.referenceDate
                            },
                            openDay = {
                                selectedDay = it
                                daySheetMode = DaySheetMode.OVERVIEW
                            },
                            openCalendar = {
                                calendarTargetDay = it
                                screen = Screen.CALENDAR
                            },
                            editPeriod = {
                                selectedDay = it
                                daySheetMode = DaySheetMode.PERIOD
                                returnToOverview = false
                            },
                            startPeriod = { viewModel.startPeriod(LocalDate.now()) },
                            endPeriod = { viewModel.endPeriod(LocalDate.now(), suggestedPeriodStart(state, LocalDate.now())) },
                            quickLog = { day, change -> viewModel.quickLog(day, change) },
                            editDetails = {
                                selectedDay = it
                                daySheetMode = DaySheetMode.DETAILS
                                returnToOverview = false
                            },
                            openPhase = { phaseDay = it },
                            openSelfCare = { selfCareDay = it },
                            openHistory = { screen = Screen.HISTORY },
                            setUpCycle = { start, periodLength, cycleLength -> viewModel.setUpCycle(start, periodLength, cycleLength) },
                            importBackup = importBackup,
                            openBackup = {
                                settingsPage = SettingsPage.DATA
                                screen = Screen.SETTINGS
                            },
                            pauseForPregnancy = {
                                val settings = state.backup.settings
                                viewModel.saveSettings(settings.copy(profile = settings.profile.copy(lifeSituation = LifeSituation.PREGNANT)))
                            },
                        ))
                        Screen.CALENDAR -> CalendarScreen(
                            state = state,
                            tracks = tracks,
                            targetDay = calendarTargetDay,
                            onTargetConsumed = { calendarTargetDay = null },
                            onDayFocused = { calendarDay = it },
                            onEdit = {
                                selectedDay = it
                                daySheetMode = DaySheetMode.OVERVIEW
                            },
                            onEditPeriod = {
                                selectedDay = it
                                daySheetMode = DaySheetMode.PERIOD
                                returnToOverview = false
                            },
                        )
                        Screen.HISTORY -> HistoryScreen(state, onOpenCycle = {
                            calendarTargetDay = it
                            screen = Screen.CALENDAR
                        }, onOpenDay = {
                            selectedDay = it
                            daySheetMode = DaySheetMode.OVERVIEW
                        }, onExportReport = {
                            documentProfileId = state.activeProfile.id
                            createReport.launch("TideDiary-${LocalDate.now()}.pdf")
                        })
                        Screen.SETTINGS -> SettingsScreen(
                            state = state,
                            page = settingsPage,
                            onPageChange = { settingsPage = it },
                            onSave = { viewModel.saveSettings(it) },
                            onReminderChange = { enabled ->
                                contraceptionPermissionPending = false
                                if (enabled && Build.VERSION.SDK_INT >= 33 &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                                    PackageManager.PERMISSION_GRANTED
                                ) {
                                    reminderProfileId = state.activeProfile.id
                                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.saveSettings(state.backup.settings.copy(reminderEnabled = enabled))
                                }
                            },
                            onContraceptionReminderChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= 33 &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                                    reminderProfileId = state.activeProfile.id
                                    contraceptionPermissionPending = true
                                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else viewModel.saveSettings(state.backup.settings.copy(contraceptionReminderEnabled = enabled))
                            },
                            onInfo = { infoDialog = it },
                            onDeleteAll = { showDeleteConfirm = true },
                            onMyCalendarImport = importBackup,
                            onMyCalendarExport = { backupDialog = BackupDialog.EXPORT },
                            autoBackup = autoBackup,
                            onAutoBackupChange = { enabled ->
                                if (enabled) backupDialog = BackupDialog.AUTOMATIC else viewModel.disableAutoBackup()
                            },
                            onBackUpNow = { viewModel.backUpNow() },
                            onRequestCalendarPermission = {
                                calendarPermission.launch(CalendarMirror.REQUIRED_PERMISSIONS)
                            },
                            onCalendarSelect = viewModel::connectCalendar,
                            onCalendarDisconnect = viewModel::disconnectCalendar,
                            onCalendarCleanup = viewModel::previewCalendarCleanup,
                        )
                    }
                    }
                    }
                    }
                }
                if (rememberLongBusy(state.busy)) {
                    LinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.TopCenter))
                }
            }
        }
    }

    selectedDay?.let { day ->
        var targetField by rememberSaveable(day) { mutableStateOf<DayField?>(null) }
        key(day.toEpochDay(), daySheetMode.name) {
            var saving by rememberSaveable { mutableStateOf(false) }
            var saveFailed by rememberSaveable { mutableStateOf(false) }
            val isBusy = { saving || state.busy || state.loading }
            LaunchedEffect(saving) {
                if (saving) {
                    val succeeded = viewModel.editorSaveResult?.await() == true
                    saving = false
                    if (succeeded) {
                        selectedDay = null
                        daySheetMode = DaySheetMode.OVERVIEW
                    } else saveFailed = true
                }
            }
            fun saveEditor(action: () -> Deferred<Boolean>) {
                val current = viewModel.state.value
                if (saving || current.busy || current.loading || current.loadFailed || current.activeProfile.id != state.activeProfile.id) return
                saving = true
                saveFailed = false
                action()
            }
            val closeEditor = { if (returnToOverview) daySheetMode = DaySheetMode.OVERVIEW else selectedDay = null }
            when (daySheetMode) {
                DaySheetMode.OVERVIEW -> DayOverviewSheet(
                    day = day,
                    state = state,
                    onDismiss = { selectedDay = null },
                    onEditPeriod = { returnToOverview = true; daySheetMode = DaySheetMode.PERIOD },
                    onEditDetails = { targetField = it; returnToOverview = true; daySheetMode = DaySheetMode.DETAILS },
                    onStartPeriod = {
                        viewModel.startPeriod(day)
                        selectedDay = null
                    },
                    onEndPeriod = {
                        viewModel.endPeriod(day, suggestedPeriodStart(state, day))
                        selectedDay = null
                    },
                    onSelfCare = { selfCareDay = day },
                )
                DaySheetMode.PERIOD -> PeriodEditorSheet(
                    day = day,
                    logs = state.backup.logs,
                    periodLength = state.prediction.averagePeriodLength,
                    firstDayOfWeek = state.backup.settings.firstDayOfWeek,
                    periodColor = calendarPeriodColor(
                        LocalAppPalette.current,
                        state.backup.settings.customPalette,
                        MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    isBusy = isBusy,
                    saveFailed = saveFailed,
                    onRetryLoad = if (state.loadFailed) viewModel::retryLoad else null,
                    onDismiss = closeEditor,
                    onSave = { saveEditor { viewModel.savePeriodDays(day, it) } },
                )
                DaySheetMode.DETAILS, DaySheetMode.NOTE -> DayLogSheet(
                    day = day,
                    initialField = when {
                        daySheetMode == DaySheetMode.NOTE -> DayField.NOTE
                        returnToOverview -> targetField
                        else -> null
                    },
                    initial = state.logsByDay[day],
                    showFertility = state.showFertility,
                    mode = state.activeProfile.mode,
                    usesContraception = state.backup.settings.profile.lifeSituation == LifeSituation.HORMONAL_CONTRACEPTION,
                    suggestedSymptoms = state.content.suggestedSymptoms,
                    knownTags = state.content.suggestedTags,
                    isBusy = isBusy,
                    saveFailed = saveFailed,
                    onRetryLoad = if (state.loadFailed) viewModel::retryLoad else null,
                    onDismiss = closeEditor,
                    onSave = { opened, edited -> saveEditor { viewModel.saveLog(opened, edited) } },
                )
            }
        }
    }
    infoDialog?.let { dialog ->
        InfoDialogContent(dialog = dialog, onDismiss = { infoDialog = null })
    }
    state.calendarCleanupPreview?.let { preview ->
        CalendarCleanupDialog(preview, state.busy, viewModel::cancelCalendarCleanup, viewModel::deleteCalendarCopies)
    }
    state.myCalendarPreview?.let { preview ->
        MyCalendarPreviewDialog(
            preview = preview,
            onDismiss = viewModel::cancelMyCalendarImport,
            onConfirm = viewModel::confirmMyCalendarImport,
        )
    }
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.profile_clear_data)) },
            text = { Text(stringResource(R.string.profile_clear_data_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    viewModel.clearAll()
                }) { Text(stringResource(R.string.confirm_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    selfCareDay?.let { day ->
        val insight = remember(state.content, day) {
            state.content.model.forDate(day)
        }
        SelfCareSheet(insight = insight, day = day, log = state.logsByDay[day],
            history = state.backup.logs,
            situation = state.backup.settings.profile.lifeSituation,
            onEditDay = { selectedDay = day; daySheetMode = DaySheetMode.DETAILS; returnToOverview = false; selfCareDay = null },
            onDismiss = { selfCareDay = null })
    }
    phaseDay?.let { day ->
        PhaseDetailsSheet(
            insight = remember(state.content, day) { state.content.model.forDate(day) },
            onSelfCare = {
                phaseDay = null
                selfCareDay = day
            },
            onDismiss = { phaseDay = null },
        )
    }
    backupDialog?.let { dialog ->
        NewBackupDialog(
            passwordRequired = dialog == BackupDialog.AUTOMATIC,
            onDismiss = { backupDialog = null },
            onConfirm = { password ->
                backupDialog = null
                viewModel.prepareExport(password)
                if (dialog == BackupDialog.AUTOMATIC) chooseBackupFolder.launch(null) else {
                    protectExport = password != null
                    documentProfileId = state.activeProfile.id
                    createMyCalendar.launch("TideDiary-${LocalDate.now()}." + if (password != null) BackupCrypto.EXTENSION else "pc")
                }
            },
        )
    }
    state.passwordRequest?.let { request ->
        OpenBackupDialog(request.wrong, state.busy, onDismiss = viewModel::cancelPasswordRequest) { password ->
            viewModel.inspectMyCalendar(request.uri, request.profileId, password)
        }
    }
    if (showProfiles) ProfilesSheet(
        state = state,
        onDismiss = { showProfiles = false },
        onCreate = { name, mode, icon -> viewModel.createProfile(name, mode, icon) },
        onUpdate = { name, mode, icon -> profileScope.launch {
            if (viewModel.updateProfile(name, mode, icon).await()) showProfiles = false
        } },
        onDelete = { viewModel.deleteProfile(); showProfiles = false },
        startCreating = startCreatingProfile,
    )
}

@Composable
private fun ScreenIcon(screen: Screen, selected: Boolean) {
    Icon(if (selected) screen.selectedIcon else screen.icon, contentDescription = stringResource(screen.label))
}
