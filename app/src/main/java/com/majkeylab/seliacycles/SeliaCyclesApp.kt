package com.majkeylab.seliacycles

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.launch

private enum class Screen(
    @param:StringRes val label: Int,
    val selectedIcon: ImageVector,
    val icon: ImageVector,
) {
    TODAY(R.string.nav_today, Icons.Filled.Home, Icons.Outlined.Home),
    CALENDAR(R.string.nav_calendar, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    HISTORY(R.string.nav_history, Icons.Filled.History, Icons.Outlined.History),
    SETTINGS(R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
}

private enum class DaySheetMode { OVERVIEW, PERIOD, DETAILS }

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
    var periodFromCalendar by rememberSaveable { mutableStateOf(false) }
    var infoDialog by remember { mutableStateOf<InfoDialog?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var selfCareDay by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var showPhaseDetails by rememberSaveable { mutableStateOf(false) }
    var calendarTargetDay by remember { mutableStateOf<LocalDate?>(null) }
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
        if (uri != null) viewModel.exportMyCalendar(uri, documentProfileId)
        documentProfileId = null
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

    state.visibleMessage?.let { message ->
        val text = stringResource(message)
        LaunchedEffect(message) {
            snackbar.showSnackbar(text)
            viewModel.consumeMessage(message)
        }
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            Box(Modifier.fillMaxWidth().statusBarsPadding(), contentAlignment = Alignment.Center) {
                Box(Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                    ProfileSwitcher(state, viewModel::selectProfile,
                        onManage = { startCreatingProfile = false; showProfiles = true },
                        onCreate = { startCreatingProfile = true; showProfiles = true })
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                NavigationBar(Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                    Screen.entries.filter { state.activeProfile.mode != UiMode.SIMPLE || it != Screen.HISTORY }.forEach { item ->
                        NavigationBarItem(
                            selected = screen == item,
                            onClick = { screen = item },
                            icon = {
                                Icon(
                                    if (screen == item) item.selectedIcon else item.icon,
                                    contentDescription = stringResource(item.label),
                                )
                            },
                            label = { Text(stringResource(item.label)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            Box(
                modifier = Modifier.fillMaxHeight().widthIn(max = 600.dp).fillMaxWidth()
                    .align(Alignment.TopCenter),
            ) {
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
                } else {
                    screenStates.SaveableStateProvider(screen.name) {
                    when (screen) {
                        Screen.TODAY -> TodayScreen(
                            state,
                            onOpenDay = {
                                selectedDay = it
                                daySheetMode = DaySheetMode.OVERVIEW
                            },
                            onStartPeriod = { viewModel.startPeriod(LocalDate.now()) },
                            onEndPeriod = {
                                viewModel.endPeriod(LocalDate.now(), suggestedPeriodStart(state, LocalDate.now()))
                            },
                            onQuickLog = { viewModel.quickLog(state.referenceDate, it) },
                            onEditDetails = {
                                selectedDay = state.referenceDate
                                daySheetMode = DaySheetMode.DETAILS
                            },
                            onSelfCare = { selfCareDay = state.referenceDate },
                            onOpenCalendar = { day ->
                                calendarTargetDay = day
                                screen = Screen.CALENDAR
                            },
                            onOpenHistory = { screen = Screen.HISTORY },
                            onOpenPhase = { showPhaseDetails = true },
                        )
                        Screen.CALENDAR -> CalendarScreen(
                            state = state,
                            targetDay = calendarTargetDay,
                            onTargetConsumed = { calendarTargetDay = null },
                            onEdit = {
                                selectedDay = it
                                daySheetMode = DaySheetMode.OVERVIEW
                            },
                            onEditPeriod = {
                                selectedDay = it
                                daySheetMode = DaySheetMode.PERIOD
                                periodFromCalendar = true
                            },
                        )
                        Screen.HISTORY -> HistoryScreen(state, onExportReport = {
                            documentProfileId = state.activeProfile.id
                            createReport.launch("Selia-Cycles-${LocalDate.now()}.pdf")
                        })
                        Screen.SETTINGS -> SettingsScreen(
                            state = state,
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
                            onMyCalendarImport = {
                                documentProfileId = state.activeProfile.id
                                openMyCalendar.launch(arrayOf("application/octet-stream", "*/*"))
                            },
                            onMyCalendarExport = {
                                documentProfileId = state.activeProfile.id
                                createMyCalendar.launch("Selia-Cycles-${LocalDate.now()}.pc")
                            },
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
            if (rememberLongBusy(state.busy)) {
                LinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.TopCenter))
            }
        }
    }

    selectedDay?.let { day ->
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
            when (daySheetMode) {
                DaySheetMode.OVERVIEW -> DayOverviewSheet(
                    day = day,
                    state = state,
                    onDismiss = { selectedDay = null },
                    onEditPeriod = { periodFromCalendar = false; daySheetMode = DaySheetMode.PERIOD },
                    onEditDetails = { daySheetMode = DaySheetMode.DETAILS },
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
                    onDismiss = { if (periodFromCalendar) selectedDay = null else daySheetMode = DaySheetMode.OVERVIEW },
                    onSave = { saveEditor { viewModel.savePeriodDays(day, it) } },
                )
                DaySheetMode.DETAILS -> DayLogSheet(
                    day = day,
                    initial = state.logsByDay[day],
                    showFertility = state.showFertility,
                    mode = state.activeProfile.mode,
                    usesContraception = state.backup.settings.profile.lifeSituation == LifeSituation.HORMONAL_CONTRACEPTION,
                    isBusy = isBusy,
                    saveFailed = saveFailed,
                    onRetryLoad = if (state.loadFailed) viewModel::retryLoad else null,
                    onDismiss = { daySheetMode = DaySheetMode.OVERVIEW },
                    onSave = { saveEditor { viewModel.saveLog(it) } },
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
            onEditDay = { selectedDay = day; daySheetMode = DaySheetMode.DETAILS; selfCareDay = null },
            onDismiss = { selfCareDay = null })
    }
    if (showPhaseDetails) PhaseDetailsSheet(
        insight = state.todayInsight,
        onSelfCare = {
            showPhaseDetails = false
            selfCareDay = state.referenceDate
        },
        onDismiss = { showPhaseDetails = false },
    )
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
