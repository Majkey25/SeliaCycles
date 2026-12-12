package com.majkeylab.seliacycles

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.AirlineSeatReclineNormal
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChangeCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Cookie
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FaceRetouchingNatural
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Height
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ImportExport
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PregnantWoman
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.PsychologyAlt
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.SentimentDissatisfied
import androidx.compose.material.icons.outlined.SentimentNeutral
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.SentimentVeryDissatisfied
import androidx.compose.material.icons.outlined.SentimentVerySatisfied
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.Timelapse
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.os.LocaleListCompat
import com.github.skydoves.colorpicker.compose.BrightnessSlider
import com.github.skydoves.colorpicker.compose.HsvColorPicker
import com.github.skydoves.colorpicker.compose.rememberColorPickerController
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlinx.coroutines.launch
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.delay

private val PRIVACY_POLICY_URL = "https://majkey25.github.io/SeliaCycles/" +
    if (BuildConfig.EXTERNAL_DONATIONS_ENABLED) "" else "play/"
private val SUPPORT_URL = if (BuildConfig.EXTERNAL_DONATIONS_ENABLED) "https://www.buymeacoffee.com/majkey" else ""
private val SOURCE_CODE_URL = "https://github.com/Majkey25/SeliaCycles" +
    if (BuildConfig.EXTERNAL_DONATIONS_ENABLED) "" else "/tree/main/app/src"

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

private enum class InfoDialog { PRIVACY, CYCLE }

private enum class DaySheetMode { OVERVIEW, PERIOD, DETAILS }

private data class ChoiceOption<T>(
    val value: T,
    @param:StringRes val label: Int,
    val icon: ImageVector? = null,
)

private enum class CustomColorTarget(@param:StringRes val label: Int) {
    PRIMARY(R.string.custom_primary_color),
    SECONDARY(R.string.custom_secondary_color),
    TERTIARY(R.string.custom_tertiary_color),
    ENTRY(R.string.custom_entry_color),
    BACKGROUND(R.string.appearance_background),
    SURFACE(R.string.appearance_surface),
    TEXT(R.string.appearance_text),
}

internal enum class SelfCareActivity(
    @param:StringRes val title: Int,
    @param:StringRes val instructions: Int,
    val minutes: Int,
    val icon: ImageVector,
) {
    BREATHING(R.string.self_care_breathing, R.string.self_care_breathing_steps, 3, Icons.Outlined.Air),
    MOVEMENT(R.string.self_care_movement, R.string.self_care_movement_steps, 5, Icons.Outlined.AccessibilityNew),
    WALK(R.string.self_care_walk, R.string.self_care_walk_steps, 10, Icons.AutoMirrored.Outlined.DirectionsWalk),
    HEAT(R.string.self_care_heat, R.string.self_care_heat_steps, 15, Icons.Outlined.Thermostat),
    MASSAGE(R.string.self_care_massage, R.string.self_care_massage_steps, 3, Icons.Outlined.Healing),
    HYDRATION(R.string.self_care_hydration, R.string.self_care_hydration_steps, 2, Icons.Outlined.WaterDrop),
    REST(R.string.self_care_rest, R.string.self_care_rest_steps, 10, Icons.Outlined.Bedtime),
    FOOT_MASSAGE(
        R.string.self_care_foot_massage,
        R.string.self_care_foot_massage_steps,
        4,
        Icons.Outlined.AirlineSeatReclineNormal,
    ),
    BACK_STRETCH(R.string.self_care_back_stretch, R.string.self_care_back_stretch_steps, 4, Icons.Outlined.FitnessCenter),
    KNEES_TO_CHEST(
        R.string.self_care_knees_to_chest,
        R.string.self_care_knees_to_chest_steps,
        5,
        Icons.Outlined.AirlineSeatReclineNormal,
    ),
    PELVIC_ROCKING(
        R.string.self_care_pelvic_rocking,
        R.string.self_care_pelvic_rocking_steps,
        4,
        Icons.Outlined.AccessibilityNew,
    ),
    MUSCLE_RELAXATION(
        R.string.self_care_muscle_relaxation,
        R.string.self_care_muscle_relaxation_steps,
        6,
        Icons.Outlined.Psychology,
    ),
    BANANA_OATS(R.string.care_banana_oats, R.string.care_banana_oats_steps, 0, Icons.Outlined.Restaurant),
    IRON_MEAL(R.string.care_iron_meal, R.string.care_iron_meal_steps, 0, Icons.Outlined.Restaurant),
    CALCIUM_SNACK(R.string.care_calcium_snack, R.string.care_calcium_snack_steps, 0, Icons.Outlined.Restaurant),
    SMALL_MEAL(R.string.care_small_meal, R.string.care_small_meal_steps, 0, Icons.Outlined.Restaurant),
    SCREEN_BREAK(R.string.care_screen_break, R.string.care_screen_break_steps, 5, Icons.Outlined.Bedtime),
    SLEEP_ROUTINE(R.string.care_sleep_routine, R.string.care_sleep_routine_steps, 0, Icons.Outlined.Bedtime),
    SKIN_CARE(R.string.care_skin, R.string.care_skin_steps, 0, Icons.Outlined.FaceRetouchingNatural),
    BREAST_COMFORT(R.string.care_breast, R.string.care_breast_steps, 0, Icons.Outlined.FavoriteBorder),
}

internal fun recommendedSelfCareActivities(phase: CyclePhase?, stage: MenstrualStage? = null): List<SelfCareActivity> {
    val activities = when (phase) {
    CyclePhase.MENSTRUAL -> listOf(
        SelfCareActivity.HEAT,
        SelfCareActivity.MOVEMENT,
        SelfCareActivity.MASSAGE,
        SelfCareActivity.HYDRATION,
        SelfCareActivity.REST,
        SelfCareActivity.BREATHING,
    )
    CyclePhase.FOLLICULAR -> listOf(
        SelfCareActivity.WALK,
        SelfCareActivity.MOVEMENT,
        SelfCareActivity.HYDRATION,
        SelfCareActivity.BREATHING,
    )
    CyclePhase.FERTILE -> listOf(
        SelfCareActivity.MOVEMENT,
        SelfCareActivity.WALK,
        SelfCareActivity.HYDRATION,
        SelfCareActivity.BREATHING,
        SelfCareActivity.REST,
    )
    CyclePhase.LUTEAL -> listOf(
        SelfCareActivity.REST,
        SelfCareActivity.WALK,
        SelfCareActivity.BREATHING,
        SelfCareActivity.MUSCLE_RELAXATION,
        SelfCareActivity.HYDRATION,
        SelfCareActivity.MASSAGE,
    )
    null -> SelfCareActivity.entries.toList()
    }
    return if (phase == CyclePhase.MENSTRUAL && stage == MenstrualStage.LATER) {
        listOf(SelfCareActivity.WALK) + activities
    } else activities
}

private enum class SettingsPage(
    @param:StringRes val title: Int,
    @param:StringRes val summary: Int,
    val icon: ImageVector,
) {
    CYCLE(R.string.settings_cycle, R.string.settings_cycle_summary, Icons.Outlined.Autorenew),
    HOME(R.string.settings_home, R.string.settings_home_summary, Icons.Outlined.Home),
    APPEARANCE(R.string.settings_appearance, R.string.settings_appearance_summary, Icons.Outlined.Palette),
    REMINDERS(R.string.section_reminders, R.string.settings_reminders_summary, Icons.Outlined.NotificationsNone),
    CALENDAR(R.string.settings_calendar, R.string.settings_calendar_summary, Icons.Outlined.EventRepeat),
    DATA(R.string.settings_data, R.string.settings_data_summary, Icons.Outlined.Devices),
    PRIVACY(R.string.section_about, R.string.settings_privacy_summary, Icons.Outlined.VerifiedUser),
}

@Composable
fun SeliaCyclesApp(
    state: AppState,
    viewModel: MainViewModel,
) {
    key(state.activeProfile.id, state.activeProfile.mode) {
        ProfileApp(state, viewModel)
    }
}

private val AppState.showFertility: Boolean
    get() = activeProfile.mode != UiMode.SIMPLE && backup.settings.canEstimateFertility

@StringRes
private fun dailyFertilityLabel(level: DailyFertilityLevel): Int = when (level) {
    DailyFertilityLevel.UNAVAILABLE -> R.string.fertility_unavailable
    DailyFertilityLevel.OUTSIDE_ESTIMATE -> R.string.fertility_outside_estimate
    DailyFertilityLevel.POSSIBLE -> R.string.fertility_possible
    DailyFertilityLevel.FERTILE_WINDOW -> R.string.fertility_window
    DailyFertilityLevel.ESTIMATED_OVULATION -> R.string.fertility_estimated_ovulation
}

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
                        Screen.HISTORY -> HistoryScreen(state)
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
            if (state.busy) {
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
        val insight = remember(state.backup, state.forecastSnapshots, day, state.referenceDate) {
            CycleInsights.forDate(state.backup, state.forecastSnapshots, day, referenceDate = state.referenceDate)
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

@Composable
private fun TodayScreen(
    state: AppState,
    onOpenDay: (LocalDate) -> Unit,
    onStartPeriod: () -> Unit,
    onEndPeriod: () -> Unit,
    onSelfCare: () -> Unit,
    onOpenCalendar: (LocalDate) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenPhase: () -> Unit,
) {
    val today = state.referenceDate
    val prediction = state.prediction
    val predictionsEnabled = state.backup.settings.canPredictPeriods
    val insight = state.todayInsight
    val next = insight.nextPeriodStart.takeIf { predictionsEnabled }
    val distance = next?.let { ChronoUnit.DAYS.between(today, it).toInt() }
    val locale = currentLocale()
    val shortDateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val latestStart = prediction.periodStarts.lastOrNull { !it.isAfter(today) }
    val cycleDay = latestStart?.let { ChronoUnit.DAYS.between(it, today).toInt() + 1 }?.takeIf { it > 0 }
    val todayAction = PeriodActions.todayAction(state.backup.settings, today)
    val primaryOnClick: () -> Unit = when (todayAction) {
        TodayPrimaryAction.START_PERIOD -> onStartPeriod
        TodayPrimaryAction.END_PERIOD -> onEndPeriod
        TodayPrimaryAction.OPEN_LOG -> fun() { onOpenDay(today) }
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text(stringResource(R.string.today_heading), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Box(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).clickable { onOpenCalendar(today) }
                .background(Brush.linearGradient(paletteGradientColors(
                    LocalAppPalette.current,
                    state.backup.settings.customPalette,
                    MaterialTheme.colorScheme,
                )))
                .padding(24.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            stringResource(if (predictionsEnabled) R.string.cycle_day else R.string.life_situation),
                            color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Text(
                            if (predictionsEnabled) {
                                cycleDay?.let { stringResource(R.string.cycle_day_value, it) }
                                    ?: stringResource(R.string.no_cycle_yet)
                            } else {
                                stringResource(lifeSituationLabel(state.backup.settings.profile.lifeSituation))
                            },
                            color = Color.White,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    distance?.takeIf { predictionsEnabled }?.let { days ->
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                stringResource(if (TodayDashboard.periodTiming(days) == PeriodTiming.UPCOMING) {
                                    R.string.next_period
                                } else {
                                    R.string.expected_period
                                }),
                                color = Color.White.copy(alpha = 0.8f),
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Text(
                                periodTimingText(days),
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                insight.phase?.let {
                    Text(
                        stringResource(phaseHeadingLabel(it)),
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
        Button(
            onClick = primaryOnClick,
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth().height(60.dp),
        ) {
            Icon(
                when (todayAction) {
                    TodayPrimaryAction.START_PERIOD -> Icons.Outlined.Opacity
                    TodayPrimaryAction.END_PERIOD -> Icons.Outlined.CheckCircle
                    TodayPrimaryAction.OPEN_LOG -> Icons.Outlined.Tune
                },
                contentDescription = null,
            )
            Spacer(Modifier.width(8.dp))
            Text(stringResource(when (todayAction) {
                TodayPrimaryAction.START_PERIOD -> R.string.period_start_action
                TodayPrimaryAction.END_PERIOD -> R.string.period_end_action
                TodayPrimaryAction.OPEN_LOG -> R.string.add_entry
            }))
        }
        UpcomingCycleSection(
            insight = insight,
            fertility = CycleInsights.fertilityEstimates(state.backup, state.forecastSnapshots, today)
                .firstOrNull { !it.fertileEnd.isBefore(today) &&
                    !CycleInsights.hasElapsedCycle(state.backup, state.prediction, it.ovulation, state.referenceDate) }
                .takeIf { state.showFertility },
            predictionsEnabled = predictionsEnabled,
            dateFormat = shortDateFormat,
            distance = distance,
            onOpenDate = onOpenCalendar,
        )
        if (prediction.periodStarts.size in 1..2) {
            InfoBlock(R.string.first_cycles_title, R.string.first_cycles_body, Icons.Outlined.Autorenew)
        }
        if (state.backup.settings.showPhaseGuidance) {
            CompactPhaseCard(insight, onOpenPhase)
        }
        if (state.backup.settings.showSelfCare) DashboardLinkRow(
            icon = Icons.Outlined.Healing,
            title = R.string.self_care_title,
            body = R.string.self_care_dashboard_body,
            onClick = onSelfCare,
        )
        if (state.backup.settings.showCycleDetails && state.activeProfile.mode != UiMode.SIMPLE) DashboardLinkRow(
            icon = Icons.Outlined.Insights,
            title = R.string.cycle_analysis_title,
            body = R.string.cycle_analysis_dashboard_body,
            onClick = onOpenHistory,
        )
        OutlinedButton(onClick = { onOpenDay(today) }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.Tune, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.day_overview))
        }
    }
}

@Composable
private fun PhaseGuidanceCard(insight: DailyCycleInsight, onSelfCare: (() -> Unit)? = null) {
    val phase = insight.phase ?: return
    val ovulation = insight.fertilityStatus == FertilityStatus.OVULATION && phase != CyclePhase.MENSTRUAL
    val icon = when {
        ovulation -> Icons.Outlined.WbSunny
        phase == CyclePhase.MENSTRUAL -> Icons.Outlined.WaterDrop
        phase == CyclePhase.FOLLICULAR -> Icons.Outlined.Autorenew
        phase == CyclePhase.FERTILE -> Icons.Outlined.Spa
        else -> Icons.Outlined.Timelapse
    }
    val body = when {
        insight.menstrualStage == MenstrualStage.EARLY -> R.string.menstrual_early_body
        insight.menstrualStage == MenstrualStage.MIDDLE -> R.string.menstrual_middle_body
        insight.menstrualStage == MenstrualStage.LATER -> R.string.menstrual_later_body
        ovulation -> R.string.phase_guidance_ovulation
        phase == CyclePhase.MENSTRUAL -> R.string.phase_guidance_menstrual
        phase == CyclePhase.FOLLICULAR -> R.string.phase_guidance_follicular
        phase == CyclePhase.FERTILE -> R.string.phase_guidance_fertile
        else -> R.string.phase_guidance_luteal
    }
    val feelings = when {
        insight.menstrualStage == MenstrualStage.EARLY -> R.string.menstrual_early_feelings
        insight.menstrualStage == MenstrualStage.MIDDLE -> R.string.menstrual_middle_feelings
        insight.menstrualStage == MenstrualStage.LATER -> R.string.menstrual_later_feelings
        ovulation -> R.string.phase_feelings_ovulation
        phase == CyclePhase.MENSTRUAL -> R.string.phase_feelings_menstrual
        phase == CyclePhase.FOLLICULAR -> R.string.phase_feelings_follicular
        phase == CyclePhase.FERTILE -> R.string.phase_feelings_fertile
        else -> R.string.phase_feelings_luteal
    }
    val phaseName = if (ovulation) R.string.phase_ovulation else phaseHeadingLabel(phase)
    val phaseColor = when {
        phase == CyclePhase.MENSTRUAL -> MaterialTheme.colorScheme.secondary
        ovulation -> MaterialTheme.colorScheme.primary
        phase == CyclePhase.FERTILE -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
    var expanded by remember(phase, ovulation, insight.menstrualStage) { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(phaseColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = phaseColor)
            }
            Text(
                stringResource(phaseName),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        insight.menstrualDay?.let { day ->
            Text(stringResource(R.string.menstrual_day_context, day, stringResource(when (insight.menstrualStage) {
                MenstrualStage.EARLY -> R.string.menstrual_stage_early
                MenstrualStage.MIDDLE -> R.string.menstrual_stage_middle
                else -> R.string.menstrual_stage_later
            })), style = MaterialTheme.typography.labelLarge)
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionLabel(Icons.Outlined.MonitorHeart, R.string.phase_guidance_title, phaseColor)
            Text(stringResource(body), color = MaterialTheme.colorScheme.onSurfaceVariant)
            SectionLabel(Icons.Outlined.SentimentSatisfied, R.string.phase_feelings_title, phaseColor)
            Text(stringResource(feelings), color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (phase == CyclePhase.MENSTRUAL || phase == CyclePhase.LUTEAL) {
                Text(
                    stringResource(R.string.phase_guidance_seek_help),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        TextButton(onClick = { expanded = !expanded }, modifier = Modifier.align(Alignment.Start)) {
            Text(stringResource(if (expanded) R.string.phase_read_less else R.string.phase_read_more))
            Spacer(Modifier.width(4.dp))
            Icon(if (expanded) Icons.Outlined.Remove else Icons.Default.Add, contentDescription = null)
        }
        if (expanded) {
            HorizontalDivider()
            SectionLabel(Icons.Outlined.FavoriteBorder, R.string.phase_social_title, phaseColor)
            Text(
                stringResource(phaseSocialDetailLabel(phase, ovulation)),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SectionLabel(Icons.Outlined.Restaurant, R.string.phase_care_title, phaseColor)
            Text(
                stringResource(phaseCareDetailLabel(insight)),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SectionLabel(Icons.Outlined.Insights, R.string.phase_personal_pattern_title, phaseColor)
            Text(
                stringResource(R.string.phase_personal_pattern_body),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SourceLink(R.string.medical_sources, "https://womenshealth.gov/menstrual-cycle/your-menstrual-cycle-and-your-health")
            SourceLink(R.string.source_period_pain, "https://www.nhs.uk/symptoms/period-pain/")
            SourceLink(R.string.source_mood_evidence, "https://www.nature.com/articles/s44294-026-00140-z")
        }
        if (onSelfCare != null) {
            OutlinedButton(onClick = onSelfCare, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.Healing, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.self_care_title))
            }
        }
    }
}

@StringRes
private fun phaseSocialDetailLabel(phase: CyclePhase, ovulation: Boolean): Int = when {
    ovulation -> R.string.phase_social_ovulation
    phase == CyclePhase.MENSTRUAL -> R.string.phase_social_menstrual
    phase == CyclePhase.FOLLICULAR -> R.string.phase_social_follicular
    phase == CyclePhase.FERTILE -> R.string.phase_social_fertile
    else -> R.string.phase_social_luteal
}

@StringRes
private fun phaseCareDetailLabel(phase: CyclePhase, ovulation: Boolean): Int = when {
    ovulation -> R.string.phase_care_ovulation
    phase == CyclePhase.MENSTRUAL -> R.string.phase_care_menstrual
    phase == CyclePhase.FOLLICULAR -> R.string.phase_care_follicular
    phase == CyclePhase.FERTILE -> R.string.phase_care_fertile
    else -> R.string.phase_care_luteal
}

@StringRes
private fun phaseCareDetailLabel(insight: DailyCycleInsight): Int = when (insight.menstrualStage) {
    MenstrualStage.EARLY -> R.string.menstrual_early_care
    MenstrualStage.MIDDLE -> R.string.menstrual_middle_care
    MenstrualStage.LATER -> R.string.menstrual_later_care
    null -> phaseCareDetailLabel(requireNotNull(insight.phase), insight.fertilityStatus == FertilityStatus.OVULATION)
}

@Composable
private fun CompactPhaseCard(insight: DailyCycleInsight, onClick: () -> Unit) {
    val phase = insight.phase ?: return
    DashboardLinkRow(
        icon = when (phase) {
            CyclePhase.MENSTRUAL -> Icons.Outlined.WaterDrop
            CyclePhase.FOLLICULAR -> Icons.Outlined.Autorenew
            CyclePhase.FERTILE -> Icons.Outlined.Spa
            CyclePhase.LUTEAL -> Icons.Outlined.Timelapse
        },
        title = phaseHeadingLabel(phase),
        body = R.string.phase_dashboard_body,
        onClick = onClick,
    )
}

@Composable
private fun DashboardLinkRow(
    icon: ImageVector,
    @StringRes title: Int,
    @StringRes body: Int,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant).clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(stringResource(body), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null)
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun PhaseDetailsSheet(insight: DailyCycleInsight, onSelfCare: () -> Unit, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        sheetGesturesEnabled = false,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SheetHeader(R.string.phase_details_title, onDismiss)
            PhaseGuidanceCard(insight, onSelfCare)
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun SelfCareSheet(insight: DailyCycleInsight, day: LocalDate, log: DayLog?, history: List<DayLog>, situation: LifeSituation,
    onEditDay: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val locale = currentLocale()
    val plan = remember(insight, log, day, situation, history) { selfCarePlan(insight, log, day, situation, history) }
    var selected by rememberSaveable(day) { mutableStateOf<SelfCareActivity?>(null) }
    var showAll by rememberSaveable(day) { mutableStateOf(false) }
    var remainingSeconds by rememberSaveable(day) { mutableIntStateOf(0) }
    var targetMillis by rememberSaveable(day) { mutableStateOf<Long?>(null) }
    val running = targetMillis != null && remainingSeconds > 0
    LaunchedEffect(plan) {
        if (selected != null && selected !in plan.activities) {
            selected = null
            targetMillis = null
            remainingSeconds = 0
        }
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    LaunchedEffect(targetMillis) {
        val target = targetMillis ?: return@LaunchedEffect
        while (true) {
            val remaining = SelfCareTimer.remainingSeconds(target, SystemClock.elapsedRealtime())
            remainingSeconds = remaining
            if (remaining == 0) {
                targetMillis = null
                break
            }
            delay(250)
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        sheetGesturesEnabled = false,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SheetHeader(R.string.self_care_title, onDismiss)
            plan.alert?.let { SelfCareAlertText(it) }
            if (selected == null) {
                Text(day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)))
                if (plan.showPhase) {
                    insight.phase?.let { phase ->
                        Text(stringResource(phaseHeadingLabel(phase)), style = MaterialTheme.typography.titleMedium)
                    }
                    insight.menstrualDay?.let {
                        Text(stringResource(if (log?.confirmedBleeding == true) R.string.care_bleeding_day else R.string.care_estimated_day, it))
                    }
                }
                Text(stringResource(when {
                    plan.fromEntries -> R.string.care_from_entries
                    plan.showPhase -> R.string.care_from_day
                    else -> R.string.care_from_general
                }),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = onEditDay) {
                    Icon(Icons.Outlined.Edit, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(if (log?.hasCalendarMarker == true) R.string.edit_information else R.string.add_information))
                }
                SectionLabel(Icons.Outlined.FavoriteBorder, R.string.care_for_you)
                val visibleActivities = if (showAll) plan.activities else plan.activities.take(4)
                visibleActivities.forEach { activity ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable(role = Role.Button) {
                                selected = activity
                                remainingSeconds = activity.minutes * 60
                                targetMillis = if (activity.minutes > 0) SystemClock.elapsedRealtime() + remainingSeconds * 1_000L else null
                            }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(activity.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(activity.title), fontWeight = FontWeight.SemiBold)
                            Text(
                                if (activity.minutes > 0) stringResource(R.string.self_care_minutes, activity.minutes)
                                else stringResource(R.string.care_everyday_tip),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(stringResource(if (activity.minutes > 0) R.string.self_care_start else R.string.care_read),
                            color = MaterialTheme.colorScheme.primary)
                    }
                }
                if (plan.activities.size > 4) TextButton(onClick = { showAll = !showAll }) {
                    Icon(if (showAll) Icons.Outlined.Remove else Icons.Default.Add, contentDescription = null)
                    Text(stringResource(if (showAll) R.string.care_fewer else R.string.care_more))
                }
            } else {
                val activity = requireNotNull(selected)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(activity.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(stringResource(activity.title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                }
                Text(stringResource(activity.instructions), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (activity.minutes > 0) {
                    Text(
                        String.format(Locale.ROOT, "%d:%02d", remainingSeconds / 60, remainingSeconds % 60),
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                if (running) {
                                    remainingSeconds = SelfCareTimer.remainingSeconds(
                                        requireNotNull(targetMillis),
                                        SystemClock.elapsedRealtime(),
                                    )
                                    targetMillis = null
                                } else {
                                    if (remainingSeconds == 0) remainingSeconds = activity.minutes * 60
                                    targetMillis = SystemClock.elapsedRealtime() + remainingSeconds * 1_000L
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(if (running) R.string.self_care_pause else R.string.self_care_resume))
                        }
                        OutlinedButton(
                            onClick = {
                                targetMillis = null
                                selected = null
                                remainingSeconds = 0
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text(stringResource(R.string.self_care_stop)) }
                    }
                } else TextButton(onClick = { selected = null }) { Text(stringResource(R.string.care_back)) }
            }
            if (selected?.minutes?.let { it > 0 } == true) Text(
                stringResource(R.string.self_care_safety),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
            TextButton(onClick = {
                val legalPage = if (locale.language in setOf("cs", "sk")) "legal-cs.html" else "legal.html"
                context.startActivity(Intent(Intent.ACTION_VIEW, "$PRIVACY_POLICY_URL$legalPage#self-care".toUri()))
            }) { Text(stringResource(R.string.care_about)) }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun UpcomingCycleSection(
    insight: DailyCycleInsight,
    fertility: FertilityEstimate?,
    predictionsEnabled: Boolean,
    dateFormat: DateTimeFormatter,
    distance: Int?,
    onOpenDate: (LocalDate) -> Unit,
) {
    val targets = TodayDashboard.targets(insight, fertility)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel(Icons.Outlined.EventAvailable, R.string.upcoming_cycle)
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 16.dp),
        ) {
            val nextText = when {
                !predictionsEnabled -> stringResource(R.string.predictions_disabled)
                insight.nextPeriodStart == null -> stringResource(R.string.no_period_data)
                distance == null -> insight.nextPeriodStart.format(dateFormat)
                TodayDashboard.periodTiming(distance) == PeriodTiming.TODAY -> periodTimingText(distance)
                else -> stringResource(
                    R.string.date_with_relative,
                    insight.nextPeriodStart.format(dateFormat),
                    periodTimingText(distance),
                )
            }
            val periodLabel = if (distance != null && TodayDashboard.periodTiming(distance) != PeriodTiming.UPCOMING) {
                R.string.expected_period
            } else {
                R.string.next_period
            }
            UpcomingCycleRow(Icons.Outlined.WaterDrop, periodLabel, nextText) {
                targets.period?.let(onOpenDate)
            }
            fertility?.let { estimate ->
                HorizontalDivider()
                UpcomingCycleRow(
                    Icons.Outlined.Spa,
                    R.string.fertile_legend,
                    stringResource(
                        R.string.estimated_window,
                        estimate.fertileStart.format(dateFormat),
                        estimate.fertileEnd.format(dateFormat),
                    ),
                ) { onOpenDate(targets.fertile ?: estimate.fertileStart) }
                HorizontalDivider()
                UpcomingCycleRow(
                    Icons.Outlined.WbSunny,
                    R.string.ovulation_legend,
                    estimate.ovulation.format(dateFormat),
                ) { onOpenDate(targets.ovulation ?: estimate.ovulation) }
            }
        }
        if (fertility != null) Text(
            stringResource(R.string.fertility_estimate_notice),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun periodTimingText(distanceDays: Int): String = when (TodayDashboard.periodTiming(distanceDays)) {
    PeriodTiming.UPCOMING -> pluralStringResource(R.plurals.days_until_period, distanceDays, distanceDays)
    PeriodTiming.TODAY -> stringResource(R.string.predicted_today)
    PeriodTiming.LATE -> pluralStringResource(R.plurals.days_period_late, -distanceDays, -distanceDays)
}

@Composable
private fun UpcomingCycleRow(icon: ImageVector, @StringRes label: Int, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(label), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null)
    }
}

@StringRes
private fun phaseHeadingLabel(phase: CyclePhase): Int = when (phase) {
    CyclePhase.MENSTRUAL -> R.string.phase_heading_menstrual
    CyclePhase.FOLLICULAR -> R.string.phase_heading_follicular
    CyclePhase.FERTILE -> R.string.phase_heading_fertile
    CyclePhase.LUTEAL -> R.string.phase_heading_luteal
}

@StringRes
private fun flowLabel(flow: Flow): Int = when (flow) {
    Flow.NONE -> R.string.flow_none
    Flow.UNKNOWN -> R.string.flow_unknown
    Flow.LIGHT -> R.string.flow_light
    Flow.MEDIUM -> R.string.flow_medium
    Flow.HEAVY -> R.string.flow_heavy
}

@StringRes
internal fun moodLabel(mood: Mood): Int = when (mood) {
    Mood.GREAT -> R.string.mood_great
    Mood.GOOD -> R.string.mood_good
    Mood.OKAY -> R.string.mood_okay
    Mood.LOW -> R.string.mood_low
    Mood.BAD -> R.string.mood_bad
}

@StringRes
private fun trackerFilterLabel(filter: TrackerFilter): Int = when (filter) {
    TrackerFilter.CRAMPS -> R.string.symptom_cramps
    TrackerFilter.HEADACHE -> R.string.symptom_headache
    TrackerFilter.BLOATING -> R.string.symptom_bloating
    TrackerFilter.TENDER_BREASTS -> R.string.symptom_tender_breasts
    TrackerFilter.FATIGUE -> R.string.symptom_fatigue
    TrackerFilter.ACNE -> R.string.symptom_acne
    TrackerFilter.CRAVINGS -> R.string.symptom_cravings
    TrackerFilter.BACKACHE -> R.string.symptom_backache
    TrackerFilter.SPOTTING -> R.string.spotting
    TrackerFilter.MOOD -> R.string.mood
    TrackerFilter.PAIN -> R.string.pain_level
    TrackerFilter.ENERGY -> R.string.energy
    TrackerFilter.STRESS -> R.string.stress
    TrackerFilter.INTIMACY -> R.string.intimacy
    TrackerFilter.TESTS -> R.string.calendar_filter_tests
    TrackerFilter.CONTRACEPTION -> R.string.contraception_tracker
    TrackerFilter.NOTES -> R.string.note
}

@Composable
private fun CalendarScreen(
    state: AppState,
    targetDay: LocalDate?,
    onTargetConsumed: () -> Unit,
    onEdit: (LocalDate) -> Unit,
    onEditPeriod: (LocalDate) -> Unit,
) {
    val pagerState = rememberPagerState(
        initialPage = CalendarPaging.pageFor(YearMonth.now()),
        pageCount = { CalendarPaging.pageCount },
    )
    val scope = rememberCoroutineScope()
    var overviewPage by rememberSaveable { mutableStateOf<Int?>(null) }
    var focusedDay by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var showFilters by remember { mutableStateOf(false) }
    var selectedFilters by rememberSaveable { mutableStateOf(emptySet<TrackerFilter>()) }
    var showOriginalForecasts by rememberSaveable { mutableStateOf(false) }
    val availableFilters = remember(state.backup.logs) { TrackerFilter.availableFilters(state.backup.logs) }
    val tracks = remember(state.content, state.showFertility, showOriginalForecasts) {
        CalendarTracks(state.content, state.showFertility, showOriginalForecasts)
    }
    val tracksFor: (LocalDate) -> CalendarDayTracks = tracks::forDay
    val periodColor = calendarPeriodColor(LocalAppPalette.current, state.backup.settings.customPalette,
        MaterialTheme.colorScheme.background)
    val onPeriodColor = periodColor.contrastColor()
    val entryColor = calendarEntryRgb(LocalAppPalette.current, state.backup.settings.customPalette).color()
        .readableOn(MaterialTheme.colorScheme.surface)
    LaunchedEffect(availableFilters) {
        selectedFilters = selectedFilters.intersect(availableFilters.toSet())
    }
    LaunchedEffect(targetDay) {
        targetDay?.takeIf { it in DayLog.MIN_DATE..DayLog.MAX_DATE }?.let { day ->
            pagerState.scrollToPage(CalendarPaging.pageFor(YearMonth.from(day)))
            focusedDay = day
            overviewPage = null
            onTargetConsumed()
        }
    }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.calendar_heading),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Box {
                IconButton(onClick = { showFilters = true }, enabled = availableFilters.isNotEmpty()) {
                    Icon(Icons.Outlined.FilterAlt, contentDescription = stringResource(R.string.calendar_filter))
                }
                if (selectedFilters.isNotEmpty()) {
                    Box(
                        Modifier.align(Alignment.TopEnd).size(18.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            selectedFilters.size.toString(),
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
        HorizontalPager(
            state = pagerState,
            key = { it },
            modifier = Modifier.weight(1f),
        ) { page ->
            CalendarMonthPage(
                state = state,
                shownMonth = CalendarPaging.monthFor(page),
                focusedDay = focusedDay,
                overviewExpanded = overviewPage == page,
                onToggleOverview = { overviewPage = if (overviewPage == page) null else page },
                onPrevious = { scope.launch { pagerState.animateScrollToPage(page - 1) } },
                onNext = { scope.launch { pagerState.animateScrollToPage(page + 1) } },
                previousEnabled = page > 0,
                nextEnabled = page < CalendarPaging.pageCount - 1,
                tracksFor = tracksFor,
                selectedFilters = selectedFilters,
                periodColor = periodColor,
                onPeriodColor = onPeriodColor,
                entryColor = entryColor,
                showOriginalForecasts = showOriginalForecasts,
                onOriginalForecastsChange = { showOriginalForecasts = it },
                onEditPeriod = onEditPeriod,
                onDayClick = { day ->
                    focusedDay = day
                    val targetPage = CalendarPaging.pageFor(YearMonth.from(day))
                    if (targetPage == page) {
                        onEdit(day)
                    } else {
                        scope.launch {
                            pagerState.scrollToPage(targetPage)
                            onEdit(day)
                        }
                    }
                },
            )
        }
    }
    if (showFilters) TrackerFilterSheet(
        available = availableFilters,
        selected = selectedFilters,
        onSelectedChange = { selectedFilters = it },
        onDismiss = { showFilters = false },
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun TrackerFilterSheet(
    available: List<TrackerFilter>,
    selected: Set<TrackerFilter>,
    onSelectedChange: (Set<TrackerFilter>) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = null,
        sheetGesturesEnabled = false,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetHeader(R.string.calendar_filter, onDismiss)
            Text(stringResource(R.string.calendar_filter_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                stringResource(R.string.calendar_filter_count, selected.size, TrackerFilter.MAX_SELECTED),
                style = MaterialTheme.typography.labelLarge,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                available.forEach { filter ->
                    FilterChip(
                        selected = filter in selected,
                        enabled = filter in selected || selected.size < TrackerFilter.MAX_SELECTED,
                        onClick = { onSelectedChange(TrackerFilter.toggleSelection(selected, filter)) },
                        label = { Text(stringResource(trackerFilterLabel(filter))) },
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                TextButton(onClick = { onSelectedChange(emptySet()) }, enabled = selected.isNotEmpty()) {
                    Text(stringResource(R.string.calendar_filter_clear))
                }
                Button(onClick = onDismiss) { Text(stringResource(R.string.close)) }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun CalendarMonthPage(
    state: AppState,
    shownMonth: YearMonth,
    focusedDay: LocalDate?,
    overviewExpanded: Boolean,
    onToggleOverview: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    previousEnabled: Boolean,
    nextEnabled: Boolean,
    tracksFor: (LocalDate) -> CalendarDayTracks,
    selectedFilters: Set<TrackerFilter>,
    periodColor: Color,
    onPeriodColor: Color,
    entryColor: Color,
    showOriginalForecasts: Boolean,
    onOriginalForecastsChange: (Boolean) -> Unit,
    onDayClick: (LocalDate) -> Unit,
    onEditPeriod: (LocalDate) -> Unit,
) {
    val locale = currentLocale()
    val longDateFormat = remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)
    }
    val today = LocalDate.now()
    val firstDay = state.backup.settings.firstDayOfWeek
    val weekdays = if (firstDay == DayOfWeek.MONDAY) {
        DayOfWeek.entries
    } else {
        listOf(DayOfWeek.SUNDAY) + DayOfWeek.entries.dropLast(1)
    }
    val days = CalendarPaging.gridDays(shownMonth, firstDay)
    val dailyFertility = remember(shownMonth, firstDay, state.content, state.activeProfile.mode) {
        if (state.activeProfile.mode == UiMode.DETAILED && state.showFertility) days.associateWith {
            DailyFertility.forDate(it, state.backup, state.prediction, state.periodEstimates, state.referenceDate)
        } else emptyMap()
    }
    var legendExpanded by remember { mutableStateOf(false) }
    val previousMonthLabel = stringResource(R.string.previous_month)
    val nextMonthLabel = stringResource(R.string.next_month)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevious, enabled = previousEnabled) {
                Icon(Icons.Outlined.ChevronLeft, contentDescription = previousMonthLabel)
            }
            Text(
                shownMonth.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
                    .replaceFirstChar { it.titlecase(locale) },
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleLarge,
            )
            IconButton(onClick = onNext, enabled = nextEnabled) {
                Icon(Icons.Outlined.ChevronRight, contentDescription = nextMonthLabel)
            }
        }
        Row(Modifier.fillMaxWidth()) {
            weekdays.forEach { weekday ->
                Text(
                    weekday.getDisplayName(TextStyle.NARROW, locale),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        days.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEachIndexed { column, day ->
                    val tracks = tracksFor(day)
                    CalendarDay(
                        day = day,
                        dateDescription = day.format(longDateFormat),
                        isToday = day == today,
                        tracks = tracks,
                        automaticPeriod = state.logsByDay[day]?.automaticBleeding == true,
                        possibleFertile = dailyFertility[day] == DailyFertilityLevel.POSSIBLE,
                        selected = focusedDay == day,
                        hasDetails = state.logsByDay[day]?.let { log ->
                            if (selectedFilters.isEmpty()) log.hasCalendarMarker else {
                                TrackerFilter.matchesAny(selectedFilters, log)
                            }
                        } == true,
                        inShownMonth = YearMonth.from(day) == shownMonth,
                        periodConnectPrevious = column > 0 && tracks.period != CalendarPeriodLayer.NONE &&
                            tracks.period == tracksFor(day.minusDays(1)).period,
                        periodConnectNext = column < 6 && tracks.period != CalendarPeriodLayer.NONE &&
                            tracks.period == tracksFor(day.plusDays(1)).period,
                        fertileConnectPrevious = column > 0 &&
                            (tracks.fertile || dailyFertility[day] == DailyFertilityLevel.POSSIBLE) &&
                            (tracksFor(day.minusDays(1)).fertile || dailyFertility[day.minusDays(1)] == DailyFertilityLevel.POSSIBLE),
                        fertileConnectNext = column < 6 &&
                            (tracks.fertile || dailyFertility[day] == DailyFertilityLevel.POSSIBLE) &&
                            (tracksFor(day.plusDays(1)).fertile || dailyFertility[day.plusDays(1)] == DailyFertilityLevel.POSSIBLE),
                        periodColor = periodColor,
                        onPeriodColor = onPeriodColor,
                        entryColor = entryColor,
                        onClick = { onDayClick(day) },
                        enabled = day in DayLog.MIN_DATE..DayLog.MAX_DATE,
                        modifier = Modifier.weight(1f).height(56.dp),
                    )
                }
            }
        }
        Button(
            onClick = {
                onEditPeriod(focusedDay?.takeIf { YearMonth.from(it) == shownMonth && !it.isAfter(today) }
                    ?: if (shownMonth == YearMonth.from(today)) today else shownMonth.atDay(1))
            },
            enabled = !state.busy && shownMonth <= YearMonth.from(today),
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).heightIn(min = 56.dp),
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.calendar_add_period))
        }
        TextButton(
            onClick = { legendExpanded = !legendExpanded },
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp),
        ) {
            Text(stringResource(if (legendExpanded) R.string.legend_less else R.string.legend_more))
            Spacer(Modifier.width(4.dp))
            Icon(if (legendExpanded) Icons.Outlined.Remove else Icons.Default.Add, contentDescription = null)
        }
        if (legendExpanded) {
            Column(Modifier.padding(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SwitchRow(R.string.month_saved_prediction, showOriginalForecasts, Icons.Outlined.History,
                    onChange = onOriginalForecastsChange)
                LegendItem(
                    periodColor,
                    stringResource(R.string.recorded_legend),
                    stringResource(R.string.recorded_legend_detail),
                )
                if (state.backup.logs.any(DayLog::automaticBleeding)) LegendItem(
                    periodColor,
                    stringResource(R.string.automatic_period),
                    stringResource(R.string.automatic_period_body),
                )
                LegendItem(
                    calendarPredictedPeriodColor(periodColor),
                    stringResource(R.string.predicted_legend),
                    stringResource(R.string.predicted_legend_detail),
                )
                if (state.showFertility) {
                    LegendItem(
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.20f),
                        stringResource(R.string.fertile_legend),
                        stringResource(R.string.fertile_legend_detail),
                    )
                    LegendItem(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
                        stringResource(R.string.ovulation_legend),
                        stringResource(R.string.ovulation_legend_detail),
                    )
                    if (state.activeProfile.mode == UiMode.DETAILED) LegendItem(
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.08f),
                        stringResource(R.string.fertility_possible),
                        stringResource(R.string.fertility_uncertainty_warning),
                    )
                }
                LegendItem(
                    entryColor,
                    stringResource(R.string.calendar_note_marker),
                    stringResource(R.string.calendar_note_marker_detail),
                    underlineMarker = true,
                )
            }
        }
        TextButton(onClick = onToggleOverview, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Icon(Icons.Outlined.Insights, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.month_overview))
            Spacer(Modifier.width(4.dp))
            Icon(
                if (overviewExpanded) Icons.Outlined.Remove else Icons.Default.Add,
                contentDescription = null,
            )
        }
        if (overviewExpanded) MonthOverview(state, shownMonth, locale, onDayClick)
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun CalendarDay(
    day: LocalDate,
    dateDescription: String,
    isToday: Boolean,
    tracks: CalendarDayTracks,
    automaticPeriod: Boolean,
    possibleFertile: Boolean,
    selected: Boolean,
    hasDetails: Boolean,
    inShownMonth: Boolean,
    periodConnectPrevious: Boolean,
    periodConnectNext: Boolean,
    fertileConnectPrevious: Boolean,
    fertileConnectNext: Boolean,
    periodColor: Color,
    onPeriodColor: Color,
    entryColor: Color,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier,
) {
    val predictedPeriodColor = calendarPredictedPeriodColor(periodColor)
    val surface = MaterialTheme.colorScheme.background
    val fertileBackground = when {
        tracks.fertile -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.20f)
        possibleFertile -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.08f)
        else -> Color.Transparent
    }
    val ovulationColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
    val periodBackground = when (tracks.period) {
        CalendarPeriodLayer.RECORDED -> periodColor
        CalendarPeriodLayer.PREDICTED -> predictedPeriodColor
        CalendarPeriodLayer.NONE -> Color.Transparent
    }
    val dayBackground = (if (tracks.ovulation) ovulationColor else Color.Transparent)
        .compositeOver(periodBackground).compositeOver(fertileBackground).compositeOver(surface)
    val foreground = when (tracks.period) {
        CalendarPeriodLayer.RECORDED -> onPeriodColor
        CalendarPeriodLayer.PREDICTED, CalendarPeriodLayer.NONE -> MaterialTheme.colorScheme.onSurface
    }.let {
        if (!inShownMonth && tracks.period == CalendarPeriodLayer.NONE) MaterialTheme.colorScheme.onSurfaceVariant else it
    }.readableOn(dayBackground)
    val periodShape = RoundedCornerShape(
        topStartPercent = if (periodConnectPrevious) 0 else 50,
        bottomStartPercent = if (periodConnectPrevious) 0 else 50,
        topEndPercent = if (periodConnectNext) 0 else 50,
        bottomEndPercent = if (periodConnectNext) 0 else 50,
    )
    val fertileShape = RoundedCornerShape(
        topStartPercent = if (fertileConnectPrevious) 0 else 50,
        bottomStartPercent = if (fertileConnectPrevious) 0 else 50,
        topEndPercent = if (fertileConnectNext) 0 else 50,
        bottomEndPercent = if (fertileConnectNext) 0 else 50,
    )
    val labels = buildList {
        if (isToday) add(stringResource(R.string.today_heading))
        if (selected) add(stringResource(R.string.calendar_selected))
        when (tracks.period) {
            CalendarPeriodLayer.RECORDED -> add(stringResource(if (automaticPeriod) R.string.automatic_period else R.string.recorded_legend))
            CalendarPeriodLayer.PREDICTED -> add(stringResource(R.string.predicted_legend))
            CalendarPeriodLayer.NONE -> Unit
        }
        if (tracks.predictedOverlap) add(stringResource(R.string.predicted_legend))
        if (tracks.fertile) add(stringResource(R.string.fertile_legend))
        if (possibleFertile) add(stringResource(R.string.fertility_possible))
        if (tracks.ovulation) add(stringResource(R.string.ovulation_legend))
        if (hasDetails) add(stringResource(R.string.recorded_values))
    }
    val description = (listOf(dateDescription) + labels).joinToString(", ")
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        if (tracks.fertile || possibleFertile) Box(
            Modifier.fillMaxWidth().height(42.dp).padding(
                start = if (fertileConnectPrevious) 0.dp else 3.dp,
                end = if (fertileConnectNext) 0.dp else 3.dp,
            ).clip(fertileShape).background(fertileBackground),
        )
        if (tracks.period != CalendarPeriodLayer.NONE) Box(
            Modifier.fillMaxWidth().height(32.dp).padding(
                start = if (periodConnectPrevious) 0.dp else 3.dp,
                end = if (periodConnectNext) 0.dp else 3.dp,
            ).clip(periodShape).background(periodBackground),
        )
        Box(
            Modifier.size(36.dp).clip(CircleShape)
                .then(if (tracks.ovulation) Modifier.background(ovulationColor) else Modifier)
                .then(if (isToday) {
                    Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                } else if (selected) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                } else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                day.dayOfMonth.toString(),
                modifier = Modifier.clearAndSetSemantics { },
                color = foreground,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (hasDetails) Box(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp).width(18.dp).height(3.dp).clip(CircleShape)
                .background(entryColor.readableOn(fertileBackground.compositeOver(surface))),
        )
        Box(
            Modifier.size(48.dp).clip(CircleShape).clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = description },
        )
    }
}


@Composable
private fun LegendItem(
    background: Color,
    label: String,
    description: String?,
    modifier: Modifier = Modifier,
    underlineMarker: Boolean = false,
) {
    Row(modifier, verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val markerModifier = if (underlineMarker) {
            Modifier.padding(top = 9.dp).width(18.dp).height(3.dp)
        } else {
            Modifier.padding(top = 3.dp).size(18.dp)
        }
        Box(
            markerModifier.clip(CircleShape).background(background),
        )
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            description?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun HistoryScreen(state: AppState) {
    val locale = currentLocale()
    val dateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val prediction = state.prediction
    val today = state.referenceDate
    val pastStarts = prediction.periodStarts.filter { !it.isAfter(today) }
    val futureStarts = prediction.periodStarts.filter { it.isAfter(today) }
    val averageCycle = remember(pastStarts) {
        CycleAnalysis.recentLengths(pastStarts).takeIf { it.isNotEmpty() }
            ?.map(CycleLengthSample::days)?.average()?.let { kotlin.math.round(it).toInt() }
    }
    val averagePeriod = remember(pastStarts, state.backup.logs, state.backup.settings.activePeriodStart) {
        CycleAnalysis.averageRecordedPeriodDays(pastStarts,
            state.backup.logs.filter(DayLog::bleeding).mapTo(mutableSetOf(), DayLog::day),
            state.backup.settings.activePeriodStart,
            state.backup.logs.filter(DayLog::automaticBleeding).mapTo(mutableSetOf(), DayLog::day))
    }
    val cycleHistory = CycleAnalysis.recentHistory(
        periodStarts = pastStarts,
        bleedingDays = state.backup.logs.filter(DayLog::confirmedBleeding).mapTo(mutableSetOf(), DayLog::day),
        lutealPhaseDays = state.backup.settings.lutealPhaseLength,
    )
    val predictionAccuracy = CycleAnalysis.predictionAccuracy(pastStarts, state.forecastSnapshots)
    val symptomPatterns = remember(state.backup) { PersonalPatterns.symptomPatterns(state.backup) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Text(stringResource(R.string.history_heading), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.SemiBold)
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Metric(Icons.Outlined.Autorenew, R.string.average_cycle, averageCycle?.let { pluralStringResource(R.plurals.days_value, it, it) } ?: "—", Modifier.weight(1f))
                Metric(Icons.Outlined.WaterDrop, R.string.average_period, averagePeriod?.let { pluralStringResource(R.plurals.days_value, it, it) } ?: "—", Modifier.weight(1f))
                Metric(Icons.Outlined.History, R.string.recorded_cycles, pastStarts.size.toString(), Modifier.weight(1f))
            }
        }
        predictionAccuracy?.let { summary -> item { PredictionAccuracyCard(summary) } }
        if (symptomPatterns.isNotEmpty()) item { PersonalPatternsCard(symptomPatterns) }
        item { CycleLengthChart(pastStarts, locale) }
        if (state.backup.settings.canEstimateFertility && cycleHistory.isNotEmpty()) {
            item { CycleHistoryDetails(cycleHistory, locale) }
        }
        if (futureStarts.isNotEmpty()) {
            item { SectionLabel(Icons.Outlined.EventRepeat, R.string.upcoming_entries) }
            items(futureStarts, key = { it.toEpochDay() }) { start ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(start.format(dateFormat), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.period_recorded), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item { HorizontalDivider() }
        if (pastStarts.isEmpty()) {
            item { Text(stringResource(R.string.no_history), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(pastStarts.asReversed(), key = { it.toEpochDay() }) { start ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(start.format(dateFormat), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.period_started), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonalPatternsCard(patterns: List<SymptomPattern>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel(Icons.Outlined.Insights, R.string.personal_patterns_title)
        Text(stringResource(R.string.personal_patterns_body), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            patterns.forEachIndexed { index, pattern ->
                val option = symptomLabels.first { it.value == pattern.symptom }
                if (index > 0) HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(
                        option.icon ?: Icons.Outlined.MonitorHeart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(option.label), fontWeight = FontWeight.SemiBold)
                        Text(
                            stringResource(
                                R.string.personal_pattern_value,
                                stringResource(phaseHeadingLabel(pattern.phase)),
                                pluralStringResource(
                                    R.plurals.personal_pattern_samples,
                                    pattern.sampleCount,
                                    pattern.sampleCount,
                                ),
                                pluralStringResource(
                                    R.plurals.personal_pattern_cycles,
                                    pattern.cycleCount,
                                    pattern.cycleCount,
                                ),
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
        Text(
            stringResource(R.string.personal_patterns_notice),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun PredictionAccuracyCard(summary: PredictionAccuracySummary) {
    var showMatchingInfo by rememberSaveable { mutableStateOf(false) }
    if (showMatchingInfo) {
        AlertDialog(
            onDismissRequest = { showMatchingInfo = false },
            title = { Text(stringResource(R.string.prediction_accuracy_summary)) },
            text = { Text(stringResource(R.string.accuracy_matching_info)) },
            confirmButton = {
                TextButton(onClick = { showMatchingInfo = false }) { Text(stringResource(R.string.close)) }
            },
        )
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(role = Role.Button, onClick = { showMatchingInfo = true }).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.EventAvailable, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(stringResource(R.string.prediction_accuracy_summary), fontWeight = FontWeight.SemiBold)
            Text(
                pluralStringResource(
                    R.plurals.average_prediction_error,
                    summary.averageErrorDays,
                    summary.averageErrorDays,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(
                    R.string.within_saved_window,
                    summary.withinWindowCount,
                    summary.sampleCount,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun CycleHistoryDetails(samples: List<CycleHistorySample>, locale: Locale) {
    if (samples.isEmpty()) return
    val dateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SectionLabel(Icons.Outlined.Timelapse, R.string.recent_cycle_details)
        samples.asReversed().forEachIndexed { index, sample ->
            val periodText = pluralStringResource(
                R.plurals.period_length_value,
                sample.periodDays,
                sample.periodDays,
            )
            val ovulationText = stringResource(R.string.estimated_ovulation, sample.ovulation.format(dateFormat))
            val fertileText = stringResource(
                R.string.fertile_window_value,
                sample.fertileStart.format(dateFormat),
                sample.fertileEnd.format(dateFormat),
            )
            val description = listOf(
                sample.start.format(dateFormat),
                pluralStringResource(R.plurals.days_value, sample.cycleDays, sample.cycleDays),
                periodText,
                ovulationText,
                fertileText,
            ).joinToString(", ")
            Column(
                Modifier.fillMaxWidth().semantics { contentDescription = description },
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(sample.start.format(dateFormat), fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text(
                        pluralStringResource(R.plurals.days_value, sample.cycleDays, sample.cycleDays),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val baseColor = MaterialTheme.colorScheme.outlineVariant
                val periodColor = MaterialTheme.colorScheme.secondary
                val fertileColor = MaterialTheme.colorScheme.tertiaryContainer
                val ovulationColor = MaterialTheme.colorScheme.primary
                Canvas(Modifier.fillMaxWidth().height(14.dp)) {
                    val centerY = size.height / 2f
                    val periodEnd = size.width * sample.periodDays.coerceIn(0, sample.cycleDays) / sample.cycleDays
                    val fertileStart = size.width * ChronoUnit.DAYS.between(sample.start, sample.fertileStart)
                        .toFloat().div(sample.cycleDays).coerceIn(0f, 1f)
                    val fertileEnd = size.width * ChronoUnit.DAYS.between(sample.start, sample.fertileEnd.plusDays(1))
                        .toFloat().div(sample.cycleDays).coerceIn(0f, 1f)
                    val ovulation = size.width * ChronoUnit.DAYS.between(sample.start, sample.ovulation)
                        .toFloat().div(sample.cycleDays).coerceIn(0f, 1f)
                    drawLine(baseColor, Offset(0f, centerY), Offset(size.width, centerY), size.height, StrokeCap.Round)
                    if (periodEnd > 0f) {
                        drawLine(periodColor, Offset(0f, centerY), Offset(periodEnd, centerY), size.height, StrokeCap.Round)
                    }
                    drawLine(
                        fertileColor,
                        Offset(fertileStart, centerY),
                        Offset(fertileEnd, centerY),
                        size.height * 0.72f,
                        StrokeCap.Round,
                    )
                    drawCircle(ovulationColor, radius = size.height / 2f, center = Offset(ovulation, centerY))
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.WaterDrop, contentDescription = null, modifier = Modifier.size(17.dp))
                        Text(periodText, style = MaterialTheme.typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.WbSunny, contentDescription = null, modifier = Modifier.size(17.dp))
                        Text(ovulationText, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text(fertileText, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            if (index < samples.lastIndex) HorizontalDivider()
        }
    }
}

@Composable
private fun CycleLengthChart(periodStarts: List<LocalDate>, locale: Locale) {
    val cycles = CycleAnalysis.recentLengths(periodStarts)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionLabel(Icons.Outlined.Insights, R.string.cycle_analysis)
        if (cycles.size < 2) {
            Text(stringResource(R.string.more_history_needed), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            val monthFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT).withLocale(locale) }
            val lineColor = MaterialTheme.colorScheme.primary
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Canvas(Modifier.fillMaxWidth().height(96.dp).padding(horizontal = 12.dp, vertical = 8.dp)) {
                    val min = cycles.minOf(CycleLengthSample::days) - 1
                    val max = cycles.maxOf(CycleLengthSample::days) + 1
                    val points = cycles.mapIndexed { index, sample ->
                        val x = size.width * (index + 0.5f) / cycles.size
                        val ratio = (sample.days - min).toFloat() / (max - min)
                        Offset(x, size.height - ratio * size.height)
                    }
                    points.zipWithNext().forEach { (first, second) ->
                        drawLine(lineColor, first, second, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                    }
                    points.forEach { drawCircle(lineColor, radius = 5.dp.toPx(), center = it) }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    cycles.forEach { sample ->
                        val month = sample.start.format(monthFormat)
                        val description = stringResource(R.string.cycle_length_description, month, sample.days)
                        Column(
                            modifier = Modifier.weight(1f).semantics {
                                contentDescription = description
                            },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                sample.days.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = lineColor,
                            )
                            Text(month, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Metric(icon: ImageVector, @StringRes label: Int, value: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text(stringResource(label), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
    }
}

@Composable
private fun SettingsScreen(
    state: AppState,
    onSave: (AppSettings) -> Unit,
    onReminderChange: (Boolean) -> Unit,
    onContraceptionReminderChange: (Boolean) -> Unit,
    onInfo: (InfoDialog) -> Unit,
    onDeleteAll: () -> Unit,
    onMyCalendarImport: () -> Unit,
    onMyCalendarExport: () -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onCalendarSelect: (Long) -> Unit,
    onCalendarDisconnect: () -> Unit,
    onCalendarCleanup: (Long) -> Unit,
) {
    val settings = state.backup.settings
    val context = LocalContext.current
    var pageName by rememberSaveable { mutableStateOf<String?>(null) }
    val page = pageName?.let(SettingsPage::valueOf)
    val scrollState = rememberSaveable(pageName, saver = ScrollState.Saver) { ScrollState(0) }
    BackHandler(enabled = page != null) { pageName = null }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(scrollState).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (page == null) {
            Text(stringResource(R.string.settings_heading), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.settings_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            SettingsPage.entries.forEach { item ->
                SettingsCategoryRow(item.icon, item.title, item.summary) { pageName = item.name }
            }
        } else {
            TextButton(onClick = { pageName = null }) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.settings_back))
            }
            Text(stringResource(page.title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            when (page) {
                SettingsPage.CYCLE -> {
                    SwitchRow(R.string.predictions, settings.predictionsEnabled, Icons.Outlined.Insights) {
                        onSave(settings.copy(predictionsEnabled = it))
                    }
                    PredictionSettingsPreview(state)
                    SwitchRow(R.string.prediction_auto_cycle, settings.cycleLengthOverride == null, Icons.Outlined.Autorenew) { automatic ->
                        onSave(settings.copy(cycleLengthOverride = if (automatic) null else state.prediction.averageCycleLength))
                    }
                    Stepper(
                        R.string.default_cycle_length,
                        settings.cycleLengthOverride ?: state.prediction.averageCycleLength,
                        15..90,
                        Icons.Outlined.Autorenew,
                    ) {
                        onSave(settings.copy(cycleLength = it, cycleLengthOverride = it))
                    }
                    SwitchRow(R.string.prediction_auto_period, settings.periodLengthOverride == null, Icons.Outlined.WaterDrop) { automatic ->
                        onSave(settings.copy(periodLengthOverride = if (automatic) null else state.prediction.averagePeriodLength))
                    }
                    Stepper(
                        R.string.default_period_length,
                        settings.periodLengthOverride ?: state.prediction.averagePeriodLength,
                        1..14,
                        Icons.Outlined.WaterDrop,
                    ) {
                        onSave(settings.copy(periodLength = it, periodLengthOverride = it))
                    }
                    Text(stringResource(R.string.prediction_auto_hint), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (settings.cycleLengthOverride != null || settings.periodLengthOverride != null) {
                        TextButton(onClick = {
                            onSave(settings.copy(cycleLengthOverride = null, periodLengthOverride = null))
                        }) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.use_automatic_estimate))
                        }
                    }
                    ChoiceRow(
                        label = R.string.first_day_of_week,
                        choices = listOf(
                            ChoiceOption(DayOfWeek.MONDAY, R.string.monday),
                            ChoiceOption(DayOfWeek.SUNDAY, R.string.sunday),
                        ),
                        selected = settings.firstDayOfWeek,
                        icon = Icons.Outlined.CalendarMonth,
                    ) { onSave(settings.copy(firstDayOfWeek = it)) }
                    InfoBlock(R.string.daily_measurements, R.string.daily_measurements_body, Icons.Outlined.MonitorHeart)
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    SectionLabel(Icons.Outlined.PersonOutline, R.string.settings_profile)
                    ProfileSettings(settings, onSave)
                    ContraceptionSettings(settings, onSave, onContraceptionReminderChange)
                }
                SettingsPage.HOME -> {
                    SwitchRow(
                        R.string.home_show_phase_guidance,
                        settings.showPhaseGuidance,
                        Icons.Outlined.Autorenew,
                    ) { onSave(settings.copy(showPhaseGuidance = it)) }
                    SwitchRow(
                        R.string.home_show_self_care,
                        settings.showSelfCare,
                        Icons.Outlined.Healing,
                    ) { onSave(settings.copy(showSelfCare = it)) }
                    SwitchRow(
                        R.string.home_show_cycle_details,
                        settings.showCycleDetails,
                        Icons.Outlined.Insights,
                    ) { onSave(settings.copy(showCycleDetails = it)) }
                }
                SettingsPage.APPEARANCE -> {
                    AppAppearanceSettings(settings, onSave)
                    if (settings.palette == AppPalette.CUSTOM || settings.darkPalette == AppPalette.CUSTOM) {
                        CustomPaletteSettings(settings, onSave)
                    }
                    LanguageRow()
                    OutlinedButton(onClick = {
                        val manager = android.appwidget.AppWidgetManager.getInstance(context)
                        val requested = runCatching {
                            manager.isRequestPinAppWidgetSupported && manager.requestPinAppWidget(
                                android.content.ComponentName(context, CalendarWidget::class.java), null, null,
                            )
                        }.getOrDefault(false)
                        if (!requested) android.widget.Toast.makeText(context, R.string.widget_add_help, android.widget.Toast.LENGTH_LONG).show()
                    }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.widget_add))
                    }
                }
                SettingsPage.REMINDERS -> {
                    ContraceptionSettings(settings, onSave, onContraceptionReminderChange)
                    SwitchRow(
                        R.string.period_reminder,
                        settings.reminderEnabled,
                        Icons.Outlined.NotificationsNone,
                        onChange = onReminderChange,
                    )
                    if (settings.reminderEnabled) {
                        Stepper(R.string.remind_before, settings.reminderDays, 0..14, Icons.Outlined.NotificationsNone) {
                            onSave(settings.copy(reminderDays = it))
                        }
                    }
                }
                SettingsPage.CALENDAR -> CalendarSyncSettings(
                    state = state,
                    onSave = onSave,
                    onRequestPermission = onRequestCalendarPermission,
                    onSelect = onCalendarSelect,
                    onDisconnect = onCalendarDisconnect,
                    onCleanup = onCalendarCleanup,
                )
                SettingsPage.DATA -> {
                    Text(stringResource(R.string.profile_transfer_scope), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    InfoBlock(R.string.device_transfer, R.string.device_transfer_body, Icons.Outlined.Devices)
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    InfoBlock(R.string.my_calendar_import, R.string.my_calendar_import_body, Icons.Outlined.CalendarMonth)
                    Text(
                        stringResource(R.string.my_calendar_export_body),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedButton(
                        onClick = onMyCalendarExport,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.busy && state.backup.logs.isNotEmpty(),
                    ) {
                        Icon(Icons.Outlined.ImportExport, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.my_calendar_export_action))
                    }
                    OutlinedButton(onClick = onMyCalendarImport, modifier = Modifier.fillMaxWidth(), enabled = !state.busy) {
                        Icon(Icons.Outlined.ImportExport, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.my_calendar_import_action))
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    OutlinedButton(onClick = onDeleteAll, modifier = Modifier.fillMaxWidth(), enabled = !state.busy) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.profile_clear_data), color = MaterialTheme.colorScheme.error)
                    }
                }
                SettingsPage.PRIVACY -> {
                    val legalPage = if (currentLocale().language in listOf("cs", "sk")) "legal-cs.html" else "legal.html"
                    SettingsLink(Icons.Outlined.VerifiedUser, R.string.privacy_policy) {
                        context.startActivity(Intent(Intent.ACTION_VIEW, PRIVACY_POLICY_URL.toUri()))
                    }
                    SettingsLink(Icons.Outlined.Description, R.string.terms_of_use) {
                        context.startActivity(Intent(Intent.ACTION_VIEW, "$PRIVACY_POLICY_URL$legalPage#terms".toUri()))
                    }
                    SettingsLink(Icons.AutoMirrored.Outlined.ReceiptLong, R.string.refund_policy) {
                        context.startActivity(Intent(Intent.ACTION_VIEW, "$PRIVACY_POLICY_URL$legalPage#refunds".toUri()))
                    }
                    SettingsLink(Icons.Outlined.Cookie, R.string.cookies_policy) {
                        context.startActivity(Intent(Intent.ACTION_VIEW, "$PRIVACY_POLICY_URL$legalPage#cookies".toUri()))
                    }
                    SettingsLink(Icons.Outlined.Code, R.string.source_code) {
                        context.startActivity(Intent(Intent.ACTION_VIEW, SOURCE_CODE_URL.toUri()))
                    }
                    SettingsLink(Icons.Outlined.Security, R.string.privacy) { onInfo(InfoDialog.PRIVACY) }
                    SettingsLink(Icons.Outlined.MonitorHeart, R.string.about_cycle) { onInfo(InfoDialog.CYCLE) }
                    if (BuildConfig.EXTERNAL_DONATIONS_ENABLED) {
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        SupportButton()
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun PredictionSettingsPreview(state: AppState) {
    val locale = currentLocale()
    val format = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val prediction = state.prediction
    val settings = state.backup.settings
    val next = state.todayInsight.nextPeriodStart
    val samples = prediction.periodStarts.zipWithNext().filter { (start, end) ->
        ChronoUnit.DAYS.between(start, end) in 15L..90L
    }.takeLast(8).size
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SectionLabel(Icons.Outlined.EventRepeat, R.string.prediction_settings_preview)
        when {
            !settings.canPredictPeriods -> Text(stringResource(R.string.prediction_settings_disabled))
            next == null -> Text(stringResource(R.string.prediction_settings_unavailable))
            else -> {
                Text(next.format(format), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                next.takeIf { it in prediction.estimatedPeriodStarts }?.let(prediction::uncertaintyWindow)?.let { (earliest, latest) ->
                    Text(stringResource(R.string.month_start_window, "${earliest.format(format)} – ${latest.format(format)}"),
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Text(stringResource(R.string.prediction_settings_lengths, prediction.averageCycleLength, prediction.averagePeriodLength))
        if (settings.canEstimateFertility && prediction.averageCycleLength <= settings.lutealPhaseLength) {
            Text(stringResource(R.string.prediction_fertility_unavailable), color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall)
        }
        Text(if (settings.cycleLengthOverride != null || settings.periodLengthOverride != null) {
            stringResource(R.string.prediction_settings_manual)
        } else stringResource(R.string.prediction_settings_basis, samples), style = MaterialTheme.typography.bodySmall)
        Text(stringResource(R.string.prediction_settings_live), color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun MyCalendarPreviewDialog(
    preview: MyCalendarPreview,
    onDismiss: () -> Unit,
    onConfirm: (Boolean) -> Unit,
) {
    var restoreSettings by remember(preview) { mutableStateOf(false) }
    val locale = currentLocale()
    val formatter = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.my_calendar_preview_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(pluralStringResource(
                    R.plurals.my_calendar_preview_body,
                    preview.logs.size,
                    preview.logs.size,
                    preview.firstDay.format(formatter),
                    preview.lastDay.format(formatter),
                ))
                if (preview.unsupportedDetails > 0) {
                    Text(pluralStringResource(
                        R.plurals.my_calendar_unsupported_details,
                        preview.unsupportedDetails,
                        preview.unsupportedDetails,
                    ))
                }
                Text(stringResource(R.string.my_calendar_merge_notice), style = MaterialTheme.typography.bodySmall)
                if (preview.seliaTransfer != null) {
                    SwitchRow(R.string.my_calendar_restore_settings, restoreSettings) { restoreSettings = it }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(restoreSettings) }) { Text(stringResource(R.string.merge_import)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun ProfileSettings(settings: AppSettings, onSave: (AppSettings) -> Unit) {
    val profile = settings.profile
    var age by remember(profile.age) { mutableStateOf(profile.age?.toString().orEmpty()) }
    var height by remember(profile.heightCm) { mutableStateOf(profile.heightCm?.toString().orEmpty()) }
    var weight by rememberSaveable { mutableStateOf(profile.weightKg?.toString().orEmpty()) }
    var lastProfileWeight by remember { mutableStateOf(profile.weightKg) }
    val ageValue = age.toIntOrNull()
    val heightValue = height.toIntOrNull()
    val weightValue = parseDecimal(weight)
    val ageValid = age.isBlank() || ageValue != null && ageValue in UserProfile.MIN_AGE..UserProfile.MAX_AGE
    val heightValid = height.isBlank() || heightValue != null && heightValue in UserProfile.MIN_HEIGHT_CM..UserProfile.MAX_HEIGHT_CM
    val weightValid = weight.isBlank() || weightValue != null && weightValue in DayLog.MIN_WEIGHT_KG..DayLog.MAX_WEIGHT_KG
    LaunchedEffect(profile.weightKg) {
        if (profile.weightKg != lastProfileWeight) weight = profile.weightKg?.toString().orEmpty()
        lastProfileWeight = profile.weightKg
    }

    ChoiceRow(
        label = R.string.profile_goal,
        choices = listOf(
            ChoiceOption(TrackingGoal.TRACK_CYCLE, R.string.goal_track_cycle, Icons.Outlined.Autorenew),
            ChoiceOption(TrackingGoal.TRYING_TO_CONCEIVE, R.string.goal_trying_to_conceive, Icons.Outlined.FavoriteBorder),
            ChoiceOption(TrackingGoal.AVOID_PREGNANCY, R.string.goal_avoid_pregnancy, Icons.Outlined.Shield),
        ),
        selected = profile.goal,
        icon = Icons.Outlined.FavoriteBorder,
    ) { onSave(settings.copy(profile = profile.copy(goal = it))) }
    ChoiceRow(
        label = R.string.life_situation,
        choices = listOf(
            ChoiceOption(LifeSituation.REGULAR_CYCLES, R.string.situation_regular, Icons.Outlined.Autorenew),
            ChoiceOption(LifeSituation.PREGNANT, R.string.situation_pregnant, Icons.Outlined.PregnantWoman),
            ChoiceOption(
                LifeSituation.HORMONAL_CONTRACEPTION,
                R.string.situation_hormonal_contraception,
                Icons.Outlined.Medication,
            ),
            ChoiceOption(LifeSituation.PERIMENOPAUSE, R.string.situation_perimenopause, Icons.Outlined.ChangeCircle),
            ChoiceOption(LifeSituation.MENOPAUSE, R.string.situation_menopause, Icons.Outlined.WbSunny),
        ),
        selected = profile.lifeSituation,
        icon = Icons.Outlined.HealthAndSafety,
    ) { onSave(settings.copy(profile = profile.copy(lifeSituation = it))) }
    ProfileNumberField(age, {
        age = it
        if (it.isBlank() || it.toIntOrNull()?.let { value -> value in UserProfile.MIN_AGE..UserProfile.MAX_AGE } == true) {
            onSave(settings.copy(profile = profile.copy(age = it.toIntOrNull())))
        }
    }, R.string.profile_age, R.string.profile_age_example, ageValid, decimal = false, icon = Icons.Outlined.Cake)
    ProfileNumberField(height, {
        height = it
        if (it.isBlank() || it.toIntOrNull()?.let { value -> value in UserProfile.MIN_HEIGHT_CM..UserProfile.MAX_HEIGHT_CM } == true) {
            onSave(settings.copy(profile = profile.copy(heightCm = it.toIntOrNull())))
        }
    }, R.string.profile_height, R.string.profile_height_example, heightValid, decimal = false, icon = Icons.Outlined.Height)
    ProfileNumberField(weight, {
        weight = it
        val parsed = parseDecimal(it)
        if (it.isBlank() || parsed != null && parsed in DayLog.MIN_WEIGHT_KG..DayLog.MAX_WEIGHT_KG) {
            lastProfileWeight = parsed
            onSave(settings.copy(profile = profile.copy(weightKg = parsed)))
        }
    }, R.string.profile_weight, R.string.profile_weight_example, weightValid, decimal = true, icon = Icons.Outlined.MonitorWeight)
    Stepper(
        R.string.luteal_phase_length,
        settings.lutealPhaseLength,
        7..19,
        Icons.Outlined.Timelapse,
    ) { onSave(settings.copy(lutealPhaseLength = it)) }
    Text(stringResource(R.string.luteal_phase_help), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    InfoBlock(R.string.settings_profile, R.string.profile_context_notice, Icons.Outlined.VerifiedUser)
    Text(
        stringResource(profileNotice(profile.lifeSituation)),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (profile.goal == TrackingGoal.AVOID_PREGNANCY) {
        Text(stringResource(R.string.profile_avoid_warning), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ContraceptionSettings(settings: AppSettings, onSave: (AppSettings) -> Unit, onReminderChange: (Boolean) -> Unit) {
    if (settings.profile.lifeSituation != LifeSituation.HORMONAL_CONTRACEPTION) return
    val context = LocalContext.current
    SectionLabel(Icons.Outlined.Medication, R.string.contraception_tracker)
    SwitchRow(R.string.contraception_reminder, settings.contraceptionReminderEnabled,
        Icons.Outlined.NotificationsNone, onChange = onReminderChange)
    if (settings.contraceptionReminderEnabled) {
        OutlinedButton(onClick = {
            android.app.TimePickerDialog(context, { _, hour, minute ->
                onSave(settings.copy(contraceptionReminderMinute = hour * 60 + minute))
            }, settings.contraceptionReminderMinute / 60, settings.contraceptionReminderMinute % 60,
                android.text.format.DateFormat.is24HourFormat(context)).show()
        }) {
            Icon(Icons.Outlined.Timelapse, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.contraception_time, contraceptionTime(settings)))
        }
        if (Build.VERSION.SDK_INT >= 31) {
            TextButton(onClick = {
                context.startActivity(Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    "package:${context.packageName}".toUri()))
            }) { Text(stringResource(R.string.contraception_exact)) }
        }
        Text(stringResource(R.string.contraception_delay_notice), style = MaterialTheme.typography.bodySmall)
    }
    Text(stringResource(R.string.contraception_schedule_hint), style = MaterialTheme.typography.bodySmall)
}

private fun contraceptionTime(settings: AppSettings): String =
    String.format(Locale.ROOT, "%02d:%02d", settings.contraceptionReminderMinute / 60, settings.contraceptionReminderMinute % 60)

@Composable
private fun ProfileNumberField(
    value: String,
    onValueChange: (String) -> Unit,
    @StringRes label: Int,
    @StringRes placeholder: Int,
    valid: Boolean,
    decimal: Boolean,
    icon: ImageVector,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            if (input.length <= 8) onValueChange(input.filter { it.isDigit() || decimal && (it == '.' || it == ',') })
        },
        label = { Text(stringResource(label)) },
        placeholder = { Text(stringResource(placeholder)) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        supportingText = if (valid) null else {{ Text(stringResource(R.string.invalid_measurement)) }},
        isError = !valid,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
}

@StringRes
private fun profileNotice(situation: LifeSituation): Int = when (situation) {
    LifeSituation.REGULAR_CYCLES -> R.string.profile_notice_regular
    LifeSituation.PREGNANT -> R.string.profile_notice_pregnant
    LifeSituation.HORMONAL_CONTRACEPTION -> R.string.profile_notice_contraception
    LifeSituation.PERIMENOPAUSE -> R.string.profile_notice_perimenopause
    LifeSituation.MENOPAUSE -> R.string.profile_notice_menopause
}

@StringRes
private fun lifeSituationLabel(situation: LifeSituation): Int = when (situation) {
    LifeSituation.REGULAR_CYCLES -> R.string.situation_regular
    LifeSituation.PREGNANT -> R.string.situation_pregnant
    LifeSituation.HORMONAL_CONTRACEPTION -> R.string.situation_hormonal_contraception
    LifeSituation.PERIMENOPAUSE -> R.string.situation_perimenopause
    LifeSituation.MENOPAUSE -> R.string.situation_menopause
}

@Composable
private fun CalendarSyncSettings(
    state: AppState,
    onSave: (AppSettings) -> Unit,
    onRequestPermission: () -> Unit,
    onSelect: (Long) -> Unit,
    onDisconnect: () -> Unit,
    onCleanup: (Long) -> Unit,
) {
    val selected = state.deviceCalendars.firstOrNull { it.id == state.selectedCalendarId }
    var choosingCalendar by remember { mutableStateOf(false) }
    var choosingCleanupCalendar by remember { mutableStateOf(false) }
    val syncEnabled = state.calendarSyncEnabled
    InfoBlock(R.string.calendar_sync, R.string.calendar_sync_body, Icons.Outlined.EventRepeat)
    SwitchRow(
        R.string.calendar_sync_enabled,
        syncEnabled,
        Icons.Outlined.EventRepeat,
        enabled = !state.busy,
    ) { enabled ->
        if (enabled) {
            choosingCalendar = true
            if (!state.calendarPermissionGranted) onRequestPermission()
        } else {
            choosingCalendar = false
            onDisconnect()
        }
    }
    SwitchRow(
        R.string.partner_view,
        state.backup.settings.partnerViewEnabled,
        Icons.Outlined.FavoriteBorder,
        enabled = state.calendarSyncEnabled && !state.busy,
    ) { onSave(state.backup.settings.copy(partnerViewEnabled = it)) }
    Text(
        stringResource(R.string.partner_view_body),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall,
    )
    HorizontalDivider(Modifier.padding(vertical = 8.dp))
    when {
        !state.calendarPermissionGranted -> Button(
            onClick = { choosingCalendar = true; onRequestPermission() },
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.busy,
        ) {
            Icon(Icons.Outlined.CalendarMonth, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.calendar_choose))
        }
        state.deviceCalendars.isEmpty() -> Text(
            stringResource(R.string.calendar_none),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        else -> {
            if (state.calendarSyncEnabled) {
                Text(
                    selected?.let { stringResource(R.string.calendar_active, it.displayName) }
                        ?: stringResource(R.string.calendar_unavailable),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if (choosingCalendar || state.calendarSyncEnabled) state.deviceCalendars.forEach { calendar ->
                DeviceCalendarRow(
                    calendar = calendar,
                    selected = state.calendarSyncEnabled && calendar.id == state.selectedCalendarId,
                    enabled = !state.busy,
                    onClick = { choosingCalendar = false; onSelect(calendar.id) },
                )
            }
        }
    }
    OutlinedButton(onClick = { choosingCalendar = false; choosingCleanupCalendar = true },
        modifier = Modifier.fillMaxWidth(), enabled = !state.busy && state.calendarPermissionGranted) {
        Icon(Icons.Outlined.DeleteForever, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(if (state.calendarSyncEnabled) R.string.calendar_disconnect else R.string.calendar_delete_copies))
    }
    if (choosingCleanupCalendar) CalendarCleanupCalendarDialog(state.deviceCalendars,
        onDismiss = { choosingCleanupCalendar = false },
        onSelect = { choosingCleanupCalendar = false; onCleanup(it) })
    Text(stringResource(R.string.calendar_mirror_limits), style = MaterialTheme.typography.bodySmall)
    Text(
        stringResource(R.string.calendar_sync_notice),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
private fun DeviceCalendarRow(
    calendar: DeviceCalendar,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(14.dp).clip(CircleShape).background(Color(calendar.color)))
        Column(Modifier.weight(1f)) {
            Text(calendar.displayName, fontWeight = FontWeight.SemiBold)
            if (calendar.accountName.isNotBlank() && calendar.accountName != calendar.displayName) {
                Text(calendar.accountName, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
        if (selected) Icon(Icons.Outlined.CheckCircle, contentDescription = stringResource(R.string.calendar_selected))
    }
}

@Composable
private fun SettingsCategoryRow(icon: ImageVector, @StringRes title: Int, @StringRes summary: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(13.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(stringResource(summary), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun SectionLabel(icon: ImageVector, @StringRes text: Int, tint: Color = MaterialTheme.colorScheme.primary) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, contentDescription = null, tint = tint)
        Text(stringResource(text), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SheetHeader(@StringRes title: Int, onDismiss: () -> Unit, enabled: Boolean = true) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(title),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )
        IconButton(onClick = onDismiss, enabled = enabled) {
            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close))
        }
    }
}

@Composable
private fun SwitchRow(
    @StringRes label: Int,
    checked: Boolean,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = onChange,
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let {
            Icon(it, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
        }
        Text(
            stringResource(label),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) Color.Unspecified else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        )
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun Stepper(
    @StringRes label: Int,
    value: Int,
    range: IntRange,
    icon: ImageVector? = null,
    onChange: (Int) -> Unit,
) {
    val labelText = stringResource(label)
    val decrease = stringResource(R.string.decrease_value, labelText)
    val increase = stringResource(R.string.increase_value, labelText)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        icon?.let {
            Icon(it, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
        }
        Text(labelText, modifier = Modifier.weight(1f))
        IconButton(onClick = { onChange(value - 1) }, enabled = value > range.first) {
            Icon(Icons.Outlined.Remove, contentDescription = decrease)
        }
        Text(value.toString(), modifier = Modifier.width(36.dp), textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold)
        IconButton(onClick = { onChange(value + 1) }, enabled = value < range.last) {
            Icon(Icons.Default.Add, contentDescription = increase)
        }
    }
}

@Composable
private fun <T> ChoiceRow(
    @StringRes label: Int,
    choices: List<ChoiceOption<T>>,
    selected: T?,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (icon == null) Text(stringResource(label)) else SectionLabel(icon, label)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            choices.forEach { choice ->
                val description = stringResource(label) + ": " + stringResource(choice.label)
                FilterChip(
                    selected = choice.value == selected,
                    onClick = { onSelect(choice.value) },
                    enabled = enabled,
                    modifier = Modifier.semantics { contentDescription = description },
                    label = { Text(stringResource(choice.label)) },
                    leadingIcon = choice.icon?.let { choiceIcon ->
                        { Icon(choiceIcon, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    },
                )
            }
        }
    }
}

@Composable
internal fun ThemeModeSelector(selected: AppTheme, onSelect: (AppTheme) -> Unit) {
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppTheme.entries.forEach { theme ->
            val isSelected = selected == theme
            val shape = RoundedCornerShape(16.dp)
            Column(
                modifier = Modifier.weight(1f).heightIn(min = 64.dp).clip(shape)
                    .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .border(
                        1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        shape,
                    )
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onSelect(theme) },
                    ).padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(themeIcon(theme), contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(themeLabel(theme)),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun CustomPaletteSettings(settings: AppSettings, onSave: (AppSettings) -> Unit) {
    val custom = settings.customPalette
    var target by remember { mutableStateOf<CustomColorTarget?>(null) }
    var showHex by remember { mutableStateOf(false) }
    var primary by remember(custom.primaryRgb) { mutableStateOf(custom.primaryRgb.rgbHex()) }
    var secondary by remember(custom.secondaryRgb) { mutableStateOf(custom.secondaryRgb.rgbHex()) }
    var tertiary by remember(custom.tertiaryRgb) { mutableStateOf(custom.tertiaryRgb.rgbHex()) }
    var entry by remember(custom.entryRgb) { mutableStateOf(custom.entryRgb.rgbHex()) }
    val dark = LocalAppDarkTheme.current
    val scheme = paletteColorScheme(AppPalette.CUSTOM, custom,
        if (settings.paletteFor(dark) == AppPalette.CUSTOM) dark else !dark)
    SectionLabel(Icons.Outlined.Palette, R.string.custom_colors)
    CustomColorRow(CustomColorTarget.PRIMARY, custom.primaryRgb) { target = CustomColorTarget.PRIMARY }
    CustomColorRow(CustomColorTarget.SECONDARY, custom.secondaryRgb) { target = CustomColorTarget.SECONDARY }
    CustomColorRow(CustomColorTarget.TERTIARY, custom.tertiaryRgb) { target = CustomColorTarget.TERTIARY }
    CustomColorRow(CustomColorTarget.ENTRY, custom.entryRgb) { target = CustomColorTarget.ENTRY }
    CustomColorRow(CustomColorTarget.BACKGROUND, custom.backgroundRgb ?: (scheme.background.toArgb() and 0xFFFFFF)) { target = CustomColorTarget.BACKGROUND }
    CustomColorRow(CustomColorTarget.SURFACE, custom.surfaceRgb ?: (scheme.surface.toArgb() and 0xFFFFFF)) { target = CustomColorTarget.SURFACE }
    CustomColorRow(CustomColorTarget.TEXT, custom.textRgb ?: (scheme.onSurface.toArgb() and 0xFFFFFF)) { target = CustomColorTarget.TEXT }
    Text(stringResource(R.string.appearance_contrast_hint), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    TextButton(onClick = { showHex = !showHex }) {
        Icon(Icons.Outlined.Palette, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.exact_colors))
        Spacer(Modifier.width(4.dp))
        Icon(if (showHex) Icons.Outlined.Remove else Icons.Default.Add, contentDescription = null)
    }
    if (showHex) {
        HexColorField(primary, {
            primary = it
            parseRgbHex(it)?.let { rgb -> onSave(settings.copy(customPalette = custom.copy(primaryRgb = rgb))) }
        }, R.string.custom_primary_color)
        HexColorField(secondary, {
            secondary = it
            parseRgbHex(it)?.let { rgb -> onSave(settings.copy(customPalette = custom.copy(secondaryRgb = rgb))) }
        }, R.string.custom_secondary_color)
        HexColorField(tertiary, {
            tertiary = it
            parseRgbHex(it)?.let { rgb -> onSave(settings.copy(customPalette = custom.copy(tertiaryRgb = rgb))) }
        }, R.string.custom_tertiary_color)
        HexColorField(entry, {
            entry = it
            parseRgbHex(it)?.let { rgb -> onSave(settings.copy(customPalette = custom.copy(entryRgb = rgb))) }
        }, R.string.custom_entry_color)
        listOf(CustomColorTarget.BACKGROUND, CustomColorTarget.SURFACE, CustomColorTarget.TEXT).forEach { field ->
            val value = when (field) {
                CustomColorTarget.BACKGROUND -> custom.backgroundRgb ?: (scheme.background.toArgb() and 0xFFFFFF)
                CustomColorTarget.SURFACE -> custom.surfaceRgb ?: (scheme.surface.toArgb() and 0xFFFFFF)
                else -> custom.textRgb ?: (scheme.onSurface.toArgb() and 0xFFFFFF)
            }
            var hex by remember(value) { mutableStateOf(value.rgbHex()) }
            HexColorField(hex, { input ->
                hex = input
                parseRgbHex(input)?.let { rgb ->
                    onSave(settings.copy(customPalette = when (field) {
                        CustomColorTarget.BACKGROUND -> custom.copy(backgroundRgb = rgb)
                        CustomColorTarget.SURFACE -> custom.copy(surfaceRgb = rgb)
                        else -> custom.copy(textRgb = rgb)
                    }))
                }
            }, field.label)
        }
    }
    OutlinedButton(
        onClick = { onSave(settings.copy(customPalette = CustomPalette())) },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(Icons.Outlined.Refresh, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.reset_colors))
    }
    target?.let { selectedTarget ->
        val initial = when (selectedTarget) {
            CustomColorTarget.PRIMARY -> custom.primaryRgb
            CustomColorTarget.SECONDARY -> custom.secondaryRgb
            CustomColorTarget.TERTIARY -> custom.tertiaryRgb
            CustomColorTarget.ENTRY -> custom.entryRgb
            CustomColorTarget.BACKGROUND -> custom.backgroundRgb ?: (scheme.background.toArgb() and 0xFFFFFF)
            CustomColorTarget.SURFACE -> custom.surfaceRgb ?: (scheme.surface.toArgb() and 0xFFFFFF)
            CustomColorTarget.TEXT -> custom.textRgb ?: (scheme.onSurface.toArgb() and 0xFFFFFF)
        }
        ColorPickerDialog(
            title = selectedTarget.label,
            initialRgb = initial,
            onDismiss = { target = null },
            onSave = { rgb ->
                val updated = when (selectedTarget) {
                    CustomColorTarget.PRIMARY -> custom.copy(primaryRgb = rgb)
                    CustomColorTarget.SECONDARY -> custom.copy(secondaryRgb = rgb)
                    CustomColorTarget.TERTIARY -> custom.copy(tertiaryRgb = rgb)
                    CustomColorTarget.ENTRY -> custom.copy(entryRgb = rgb)
                    CustomColorTarget.BACKGROUND -> custom.copy(backgroundRgb = rgb)
                    CustomColorTarget.SURFACE -> custom.copy(surfaceRgb = rgb)
                    CustomColorTarget.TEXT -> custom.copy(textRgb = rgb)
                }
                onSave(settings.copy(customPalette = updated))
                target = null
            },
        )
    }
}

@Composable
private fun CustomColorRow(target: CustomColorTarget, rgb: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF000000L or rgb.toLong())))
        Column(Modifier.weight(1f)) {
            Text(stringResource(target.label), fontWeight = FontWeight.SemiBold)
            Text("#${rgb.rgbHex()}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null)
    }
}

@Composable
internal fun ColorPickerDialog(
    @StringRes title: Int,
    initialRgb: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    val controller = rememberColorPickerController()
    var selectedRgb by remember(title, initialRgb) { mutableIntStateOf(initialRgb) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HsvColorPicker(
                    modifier = Modifier.fillMaxWidth().height(240.dp),
                    controller = controller,
                    initialColor = Color(0xFF000000L or initialRgb.toLong()),
                    onColorChanged = { envelope ->
                        if (envelope.fromUser) selectedRgb = envelope.color.toArgb() and 0xFFFFFF
                    },
                )
                BrightnessSlider(
                    modifier = Modifier.fillMaxWidth().height(28.dp),
                    controller = controller,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier.size(32.dp).clip(CircleShape)
                            .background(Color(0xFF000000L or selectedRgb.toLong())),
                    )
                    Text("#${selectedRgb.rgbHex()}", fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(selectedRgb) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun HexColorField(value: String, onValueChange: (String) -> Unit, @StringRes label: Int) {
    val valid = parseRgbHex(value) != null
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            val cleaned = input.removePrefix("#").filter { it.digitToIntOrNull(16) != null }.take(6).uppercase()
            onValueChange(cleaned)
        },
        label = { Text(stringResource(label)) },
        prefix = { Text("#") },
        leadingIcon = { Icon(Icons.Outlined.Palette, contentDescription = null) },
        supportingText = if (valid) null else {{ Text(stringResource(R.string.hex_color_hint)) }},
        isError = !valid,
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

private fun Int.rgbHex(): String = toString(16).padStart(6, '0').uppercase()

private fun themeIcon(theme: AppTheme): ImageVector = when (theme) {
    AppTheme.SYSTEM -> Icons.Outlined.Devices
    AppTheme.LIGHT -> Icons.Outlined.WbSunny
    AppTheme.DARK -> Icons.Outlined.Bedtime
}

@StringRes
private fun themeLabel(theme: AppTheme): Int = when (theme) {
    AppTheme.SYSTEM -> R.string.theme_system
    AppTheme.LIGHT -> R.string.theme_light
    AppTheme.DARK -> R.string.theme_dark
}

@StringRes
internal fun paletteLabel(palette: AppPalette): Int = when (palette) {
    AppPalette.SELIA -> R.string.palette_selia
    AppPalette.ROSE -> R.string.palette_rose
    AppPalette.OCEAN -> R.string.palette_ocean
    AppPalette.FOREST -> R.string.palette_forest
    AppPalette.SUNSET -> R.string.palette_sunset
    AppPalette.LILAC -> R.string.palette_lilac
    AppPalette.CUSTOM -> R.string.palette_custom
    AppPalette.MATERIAL -> R.string.palette_material
    AppPalette.AMOLED -> R.string.palette_amoled
    AppPalette.GRAPHITE -> R.string.palette_graphite
    AppPalette.SAND -> R.string.palette_sand
    AppPalette.MINT -> R.string.palette_mint
}

@Composable
private fun LanguageRow() {
    val current = AppCompatDelegate.getApplicationLocales().get(0)?.language.orEmpty()
    ChoiceRow(
        label = R.string.language,
        choices = listOf(
            ChoiceOption("", R.string.language_system),
            ChoiceOption("en", R.string.language_english),
            ChoiceOption("cs", R.string.language_czech),
            ChoiceOption("sk", R.string.language_slovak),
            ChoiceOption("de", R.string.language_german),
            ChoiceOption("pl", R.string.language_polish),
            ChoiceOption("es", R.string.language_spanish),
        ),
        selected = current,
        icon = Icons.Outlined.Language,
    ) { language -> AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language)) }
}

@Composable
private fun InfoBlock(@StringRes title: Int, @StringRes body: Int, icon: ImageVector? = null) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        icon?.let { Icon(it, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingsLink(icon: ImageVector, @StringRes label: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Text(stringResource(label), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.weight(1f))
        Icon(Icons.Outlined.ChevronRight, contentDescription = null)
    }
}

@Composable
private fun SelfCareAlertText(alert: SelfCareAlert) {
    Text(stringResource(when (alert) {
        SelfCareAlert.SEVERE_PAIN -> R.string.care_alert_pain
        SelfCareAlert.PREGNANCY -> R.string.care_alert_pregnancy
        SelfCareAlert.MENOPAUSE -> R.string.care_alert_menopause
    }), color = MaterialTheme.colorScheme.error)
}

@Composable
private fun SupportButton() {
    if (!BuildConfig.EXTERNAL_DONATIONS_ENABLED) return
    val context = LocalContext.current
    val notice = stringResource(R.string.support_notice)
    Button(
        onClick = {
            Toast.makeText(context, notice, Toast.LENGTH_SHORT).show()
            context.startActivity(Intent(Intent.ACTION_VIEW, SUPPORT_URL.toUri()))
        },
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        border = BorderStroke(1.dp, Color(0xFF111111)),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFFFFDD00),
            contentColor = Color(0xFF111111),
        ),
    ) {
        Icon(painterResource(R.drawable.ic_coffee), contentDescription = null, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(10.dp))
        Text(stringResource(R.string.support_app))
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun DayOverviewSheet(
    day: LocalDate,
    state: AppState,
    onDismiss: () -> Unit,
    onEditPeriod: () -> Unit,
    onEditDetails: () -> Unit,
    onStartPeriod: () -> Unit,
    onEndPeriod: () -> Unit,
    onSelfCare: () -> Unit,
) {
    val locale = currentLocale()
    val dateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale) }
    val shortDateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val log = state.logsByDay[day]
    val insight = CycleInsights.forDate(state.backup, state.forecastSnapshots, day, referenceDate = state.referenceDate)
    val care = remember(day, log, state.content) {
        selfCarePlan(insight, log, day, state.backup.settings.profile.lifeSituation, state.backup.logs)
    }
    val comparison = DayOverview.compare(day, state.backup, state.forecastSnapshots)
    val today = LocalDate.now()
    val canChangePeriod = !day.isAfter(today) || log?.automaticBleeding == true
    val showQuickPeriodEntry = DayOverview.showQuickPeriodEntry(day, today)
    val periodEstimate = state.periodEstimates.firstOrNull { day >= it.start && day < it.endExclusive }
    val statusLabels = buildList {
        if (log?.bleeding == true) add(if (log.automaticBleeding) R.string.automatic_period else R.string.selected_day_recorded)
        if (periodEstimate != null) add(R.string.selected_day_estimated)
        when (insight.fertilityStatus.takeIf { state.showFertility }) {
            FertilityStatus.OVULATION -> add(R.string.selected_day_ovulation)
            FertilityStatus.FERTILE -> add(R.string.selected_day_fertile)
            else -> Unit
        }
        if (isEmpty() && insight.phase == null) add(R.string.selected_day_regular)
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        sheetGesturesEnabled = false,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SheetHeader(R.string.day_overview, onDismiss)
                Text(day.format(dateFormat), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (log?.contraception != null || state.backup.settings.profile.lifeSituation == LifeSituation.HORMONAL_CONTRACEPTION) {
                    SectionLabel(Icons.Outlined.Medication, R.string.contraception_tracker)
                    log?.contraception?.let {
                        Text(stringResource(R.string.contraception_summary, stringResource(contraceptionStatusLabels.first { choice -> choice.value == it }.label)))
                    }
                    if (state.backup.settings.contraceptionReminderEnabled && log?.contraception == null && day >= today &&
                        state.backup.settings.profile.lifeSituation == LifeSituation.HORMONAL_CONTRACEPTION) {
                        Text(stringResource(R.string.contraception_time, contraceptionTime(state.backup.settings)))
                    }
                }
                if (log?.automaticBleeding == true) Text(
                    stringResource(R.string.automatic_period_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (showQuickPeriodEntry) {
                    SectionLabel(Icons.Outlined.WaterDrop, R.string.quick_period)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (log?.bleeding == true) {
                            Button(onClick = onEndPeriod, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.period_end_action))
                            }
                        } else {
                            Button(onClick = onStartPeriod, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Outlined.Opacity, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.period_start_action))
                            }
                        }
                        if (log?.bleeding != true && suggestedPeriodStart(state, day) != null) {
                            OutlinedButton(onClick = onEndPeriod, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.period_end_action))
                            }
                        }
                    }
                }
                if (canChangePeriod) {
                    OutlinedButton(
                        onClick = onEditPeriod,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.edit_period))
                    }
                }
                OutlinedButton(onClick = onEditDetails, modifier = Modifier.fillMaxWidth()) {
                    Icon(
                        if (log?.hasCalendarMarker == true) Icons.Outlined.Edit else Icons.Default.Add,
                        contentDescription = null,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(if (log?.hasCalendarMarker == true) {
                        R.string.edit_information
                    } else {
                        R.string.add_information
                    }))
                }
                if (statusLabels.isNotEmpty()) {
                    SectionLabel(Icons.Outlined.CalendarMonth, R.string.day_status)
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        statusLabels.forEach { Text(stringResource(it), fontWeight = FontWeight.SemiBold) }
                    }
                }
                care.alert?.let { SelfCareAlertText(it) }
                if (care.showPhase) PhaseGuidanceCard(insight, onSelfCare)
                else DashboardLinkRow(
                    Icons.Outlined.Healing, R.string.self_care_title, R.string.self_care_dashboard_body, onSelfCare,
                )
                if (state.showFertility) {
                    val fertilityLevel = remember(day, state.content) {
                        if (day <= state.referenceDate && insight.fertilityStatus == FertilityStatus.UNAVAILABLE) {
                            DailyFertilityLevel.UNAVAILABLE
                        } else DailyFertility.forDate(day, state.backup, state.prediction, state.periodEstimates, state.referenceDate)
                    }
                    SectionLabel(Icons.Outlined.Spa, R.string.fertility_daily_title)
                    Text(stringResource(dailyFertilityLabel(fertilityLevel)), fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.fertility_uncertainty_warning),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                comparison?.let {
                    SectionLabel(Icons.Outlined.EventAvailable, R.string.prediction_accuracy)
                    Text(stringResource(if (it.snapshot.reconstructed) R.string.forecast_reconstructed else R.string.forecast_saved,
                        it.snapshot.earliestStart.format(shortDateFormat), it.snapshot.latestStart.format(shortDateFormat)))
                    Text(if (it.snapshot.reconstructed) stringResource(R.string.month_reconstruction_notice) else when (it.accuracy) {
                        EstimateAccuracy.NO_REALITY -> stringResource(R.string.estimate_no_reality)
                        EstimateAccuracy.EXACT -> stringResource(R.string.estimate_exact)
                        EstimateAccuracy.EARLY -> kotlin.math.abs(requireNotNull(it.differenceDays)).let { days ->
                            pluralStringResource(R.plurals.estimate_early, days, days)
                        }
                        EstimateAccuracy.LATE -> requireNotNull(it.differenceDays).let { days ->
                            pluralStringResource(R.plurals.estimate_late, days, days)
                        }
                    })
                }
                SectionLabel(Icons.Outlined.CheckCircle, R.string.recorded_values)
                if (log == null) {
                    Text(stringResource(R.string.no_recorded_values), color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    if (log.bleeding) Text(stringResource(R.string.flow_summary, stringResource(flowLabel(log.flow))))
                    if (log.spotting) Text(stringResource(R.string.spotting_summary))
                    log.mood?.let { Text(stringResource(R.string.mood_summary, stringResource(moodLabel(it)))) }
                    if (log.symptoms.isNotEmpty()) Text(pluralStringResource(R.plurals.symptom_count, log.symptoms.size, log.symptoms.size))
                    log.cervicalMucus?.let { Text(stringResource(R.string.cervical_summary, stringResource(cervicalMucusLabel(it)))) }
                    log.ovulationTest?.let { Text(stringResource(R.string.ovulation_test_summary, stringResource(testResultLabel(it)))) }
                    log.pregnancyTest?.let { Text(stringResource(R.string.pregnancy_test_summary, stringResource(testResultLabel(it)))) }
                    log.painLevel?.let { Text(stringResource(R.string.pain_summary, it)) }
                    log.energy?.let { Text(stringResource(R.string.energy_summary, stringResource(wellbeingLevelLabel(it)))) }
                    log.stress?.let { Text(stringResource(R.string.stress_summary, stringResource(wellbeingLevelLabel(it)))) }
                    log.activity?.let { Text(stringResource(R.string.activity_summary, stringResource(activityLevelLabel(it)))) }
                    log.medication?.let { Text(stringResource(R.string.medication_summary, stringResource(medicationStatusLabel(it)))) }
                    log.weightKg?.let { Text(stringResource(R.string.weight_summary, it)) }
                    log.temperatureC?.let { Text(stringResource(R.string.temperature_summary, it)) }
                    log.sleepHours?.let { Text(stringResource(R.string.sleep_summary, it)) }
                    log.intimacy?.let {
                        Text(stringResource(
                            R.string.intimacy_summary,
                            stringResource(if (it == Intimacy.SEX) R.string.intimacy_sex else R.string.intimacy_protected),
                        ))
                    }
                    log.note.takeIf(String::isNotBlank)?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                Spacer(Modifier.height(8.dp))
            }
            HorizontalDivider()
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End).padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(stringResource(R.string.close))
            }
        }
    }
}

private fun suggestedPeriodStart(state: AppState, day: LocalDate): LocalDate? =
    PeriodActions.suggestedStart(day, state.backup.settings, state.backup.logs, state.periodEstimates)

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun PeriodEditorSheet(
    day: LocalDate,
    logs: List<DayLog>,
    periodLength: Int,
    firstDayOfWeek: DayOfWeek,
    periodColor: Color,
    isBusy: () -> Boolean,
    saveFailed: Boolean,
    onRetryLoad: (() -> Unit)?,
    onDismiss: () -> Unit,
    onSave: (Set<LocalDate>) -> Unit,
) {
    val busy = isBusy()
    val editable = !busy && onRetryLoad == null
    val today = LocalDate.now()
    val locale = currentLocale()
    val initialDays = remember(day, logs) { PeriodActions.periodDays(day, logs) }
    var selectedDays by rememberSaveable(day, initialDays) {
        mutableStateOf(PeriodActions.suggestedDays(day, logs, periodLength, today))
    }
    val suggestedEnd = selectedDays.maxOrNull()
    var confirmDiscard by rememberSaveable(day) { mutableStateOf(false) }
    val requestDismiss: () -> Unit = {
        if (!isBusy()) {
            if (selectedDays != initialDays) confirmDiscard = true else onDismiss()
        }
    }
    var selectionError by rememberSaveable(day) { mutableStateOf(false) }
    val base = initialDays.minOrNull() ?: day
    val days = remember(base, firstDayOfWeek) { CalendarPaging.periodEditorDays(base, firstDayOfWeek) }
    val weekdays = remember(firstDayOfWeek) { (0L..6L).map(firstDayOfWeek::plus) }
    val dateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val selectedDescription = stringResource(R.string.period_day_selected)
    val notSelectedDescription = stringResource(R.string.period_day_not_selected)
    val onPeriodColor = periodColor.contrastColor()
    val sheetState = rememberEditorSheetState({ selectedDays != initialDays }, isBusy) { confirmDiscard = true }
    ModalBottomSheet(
        onDismissRequest = requestDismiss,
        sheetState = sheetState,
        dragHandle = null,
        sheetGesturesEnabled = false,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SheetHeader(R.string.edit_period, requestDismiss, enabled = !busy)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        stringResource(
                            R.string.period_editor_range,
                            days.first().format(dateFormat),
                            days.last().format(dateFormat),
                        ),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Row(Modifier.fillMaxWidth()) {
                    weekdays.forEach { weekday ->
                        Text(
                            weekday.getDisplayName(TextStyle.NARROW, locale),
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
                days.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        week.forEach { date ->
                            val selected = date in selectedDays
                            val enabled = editable && date in DayLog.MIN_DATE..minOf(today.plusDays(13), DayLog.MAX_DATE)
                            val description = "${date.format(dateFormat)}, ${if (selected) {
                                selectedDescription
                            } else {
                                notSelectedDescription
                            }}"
                            Box(
                                modifier = Modifier.weight(1f).height(48.dp).alpha(if (enabled) 1f else 0.30f),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    Modifier.size(40.dp).clip(CircleShape)
                                        .then(if (selected) {
                                            Modifier.background(periodColor)
                                        } else {
                                            Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                        })
                                        .clickable(enabled = enabled) {
                                            if (isBusy()) return@clickable
                                            val candidate = if (selected) selectedDays - date else selectedDays + date
                                            if (PeriodActions.isValidSelection(candidate, today)) {
                                                selectedDays = candidate
                                                selectionError = false
                                            } else {
                                                selectionError = true
                                            }
                                        }
                                        .semantics { contentDescription = description },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        date.dayOfMonth.toString(),
                                        color = if (selected) onPeriodColor else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        stringResource(R.string.period_editor_body),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (initialDays.isEmpty() || suggestedEnd?.isAfter(today) == true) {
                    Text(
                        stringResource(R.string.period_prefill_hint, pluralStringResource(R.plurals.days_value, periodLength, periodLength)),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    suggestedEnd?.takeIf { it.isAfter(today) }?.let { end ->
                        Text(stringResource(R.string.period_prefill_end, end.format(dateFormat)),
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.WaterDrop, contentDescription = null, tint = periodColor)
                    Text(
                        pluralStringResource(
                            R.plurals.period_editor_selected,
                            selectedDays.size,
                            selectedDays.size,
                        ),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                if (selectionError || !PeriodActions.isValidSelection(selectedDays, today)) {
                    Text(
                        stringResource(R.string.period_editor_limit),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Spacer(Modifier.height(4.dp))
            }
            EditorSaveFeedback(saveFailed, busy, onRetryLoad)
            HorizontalDivider()
            FlowRow(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (selectedDays.isNotEmpty()) {
                    TextButton(onClick = {
                        if (!isBusy()) {
                            selectedDays = emptySet()
                            selectionError = false
                        }
                    }, enabled = editable) {
                        Text(stringResource(R.string.clear_period), color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = requestDismiss, enabled = !busy) { Text(stringResource(R.string.cancel)) }
                Button(
                    onClick = { onSave(selectedDays) },
                    enabled = editable && PeriodActions.isValidSelection(selectedDays, today),
                ) { Text(stringResource(R.string.save)) }
            }
        }
    }
    if (confirmDiscard) DiscardChangesDialog(
        onKeepEditing = { confirmDiscard = false },
        onDiscard = { confirmDiscard = false; onDismiss() },
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun DayLogSheet(
    day: LocalDate,
    initial: DayLog?,
    showFertility: Boolean,
    mode: UiMode,
    usesContraception: Boolean,
    isBusy: () -> Boolean,
    saveFailed: Boolean,
    onRetryLoad: (() -> Unit)?,
    onDismiss: () -> Unit,
    onSave: (DayLog) -> Unit,
) {
    val busy = isBusy()
    val editable = !busy && onRetryLoad == null
    fun edit(change: () -> Unit) { if (!isBusy() && onRetryLoad == null) change() }
    var flow by rememberSaveable(day, initial) { mutableStateOf(initial?.flow?.takeIf { initial.bleeding } ?: Flow.UNKNOWN) }
    var spotting by rememberSaveable(day, initial) { mutableStateOf(initial?.spotting == true) }
    var mood by rememberSaveable(day, initial) { mutableStateOf(initial?.mood) }
    var symptoms by rememberSaveable(day, initial) { mutableStateOf(initial?.symptoms.orEmpty()) }
    var note by rememberSaveable(day, initial) { mutableStateOf(initial?.note.orEmpty()) }
    var showMore by rememberSaveable(day) { mutableStateOf(mode == UiMode.DETAILED) }
    var weight by rememberSaveable(day, initial) { mutableStateOf(initial?.weightKg?.toString().orEmpty()) }
    var temperature by rememberSaveable(day, initial) { mutableStateOf(initial?.temperatureC?.toString().orEmpty()) }
    var sleep by rememberSaveable(day, initial) { mutableStateOf(initial?.sleepHours?.toString().orEmpty()) }
    var intimacy by rememberSaveable(day, initial) { mutableStateOf(initial?.intimacy) }
    var cervicalMucus by rememberSaveable(day, initial) { mutableStateOf(initial?.cervicalMucus) }
    var ovulationTest by rememberSaveable(day, initial) { mutableStateOf(initial?.ovulationTest) }
    var pregnancyTest by rememberSaveable(day, initial) { mutableStateOf(initial?.pregnancyTest) }
    var painLevel by rememberSaveable(day, initial) { mutableStateOf(initial?.painLevel) }
    var energy by rememberSaveable(day, initial) { mutableStateOf(initial?.energy) }
    var stress by rememberSaveable(day, initial) { mutableStateOf(initial?.stress) }
    var activity by rememberSaveable(day, initial) { mutableStateOf(initial?.activity) }
    var medication by rememberSaveable(day, initial) { mutableStateOf(initial?.medication) }
    var contraception by rememberSaveable(day, initial) { mutableStateOf(initial?.contraception) }
    var confirmDelete by rememberSaveable(day) { mutableStateOf(false) }
    var confirmDiscard by rememberSaveable(day) { mutableStateOf(false) }
    val weightValue = parseDecimal(weight)
    val temperatureValue = parseDecimal(temperature)
    val sleepValue = parseDecimal(sleep)
    val weightValid = weight.isBlank() || weightValue != null && weightValue in DayLog.MIN_WEIGHT_KG..DayLog.MAX_WEIGHT_KG
    val temperatureValid = temperature.isBlank() || temperatureValue != null &&
        temperatureValue in DayLog.MIN_TEMPERATURE_C..DayLog.MAX_TEMPERATURE_C
    val sleepValid = sleep.isBlank() || sleepValue != null && sleepValue in 0.0..24.0
    val canSave = weightValid && temperatureValid && sleepValid
    fun draftLog(): DayLog? {
        val currentWeight = parseDecimal(weight)
        val currentTemperature = parseDecimal(temperature)
        val currentSleep = parseDecimal(sleep)
        if (weight.isNotBlank() && (currentWeight == null || currentWeight !in DayLog.MIN_WEIGHT_KG..DayLog.MAX_WEIGHT_KG) ||
            temperature.isNotBlank() && (currentTemperature == null || currentTemperature !in DayLog.MIN_TEMPERATURE_C..DayLog.MAX_TEMPERATURE_C) ||
            sleep.isNotBlank() && (currentSleep == null || currentSleep !in 0.0..24.0)) return null
        return DayLog(
            day = day,
            spotting = spotting,
            mood = mood,
            symptoms = symptoms,
            note = note.trim(),
            weightKg = currentWeight,
            temperatureC = currentTemperature,
            sleepHours = currentSleep,
            intimacy = intimacy,
            cervicalMucus = cervicalMucus,
            ovulationTest = ovulationTest,
            pregnancyTest = pregnancyTest,
            painLevel = painLevel,
            energy = energy,
            stress = stress,
            activity = activity,
            medication = medication,
            contraception = contraception,
            importedDetails = initial?.importedDetails.orEmpty(),
        ).preservePeriodFrom(initial, flow)
    }
    val saved = (initial ?: DayLog(day)).let { it.copy(note = it.note.trim()).preservePeriodFrom(initial) }
    val requestDismiss: () -> Unit = {
        if (!isBusy()) {
            if (draftLog() != saved) confirmDiscard = true else onDismiss()
        }
    }
    val locale = currentLocale()
    val dateLabel = day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale))
    val sheetState = rememberEditorSheetState({ draftLog() != saved }, isBusy) { confirmDiscard = true }
    ModalBottomSheet(
        onDismissRequest = requestDismiss,
        sheetState = sheetState,
        dragHandle = null,
        sheetGesturesEnabled = false,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().imePadding(),
        ) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
                SheetHeader(
                    if (initial?.hasCalendarMarker == true) R.string.edit_information else R.string.add_information,
                    requestDismiss,
                    enabled = !busy,
                )
            }
            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Text(
                    dateLabel,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (usesContraception || contraception != null) {
                    ChoiceRow(R.string.contraception_tracker, contraceptionStatusLabels, contraception,
                        icon = Icons.Outlined.Medication, enabled = editable && day <= LocalDate.now()) {
                        edit { contraception = it.takeUnless { contraception == it } }
                    }
                }
                if (initial?.bleeding == true) {
                    ChoiceRow(
                        label = R.string.flow,
                        choices = listOf(
                            ChoiceOption(Flow.UNKNOWN, R.string.flow_unknown, Icons.Outlined.WaterDrop),
                            ChoiceOption(Flow.LIGHT, R.string.flow_light, Icons.Outlined.WaterDrop),
                            ChoiceOption(Flow.MEDIUM, R.string.flow_medium, Icons.Outlined.WaterDrop),
                            ChoiceOption(Flow.HEAVY, R.string.flow_heavy, Icons.Outlined.WaterDrop),
                        ),
                        selected = flow,
                        icon = Icons.Outlined.WaterDrop,
                        enabled = editable,
                    ) { edit { flow = it } }
                }
                ChoiceRow(
                    label = R.string.mood,
                    choices = listOf(
                        ChoiceOption(Mood.GREAT, R.string.mood_great, Icons.Outlined.SentimentVerySatisfied),
                        ChoiceOption(Mood.GOOD, R.string.mood_good, Icons.Outlined.SentimentSatisfied),
                        ChoiceOption(Mood.OKAY, R.string.mood_okay, Icons.Outlined.SentimentNeutral),
                        ChoiceOption(Mood.LOW, R.string.mood_low, Icons.Outlined.SentimentDissatisfied),
                        ChoiceOption(Mood.BAD, R.string.mood_bad, Icons.Outlined.SentimentVeryDissatisfied),
                    ),
                    selected = mood,
                    icon = Icons.Outlined.SentimentSatisfied,
                    enabled = editable,
                ) { edit { mood = if (mood == it) null else it } }
                SectionLabel(Icons.Outlined.MonitorHeart, R.string.symptoms)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    symptomLabels.forEach { choice ->
                        FilterChip(
                            selected = choice.value in symptoms,
                            enabled = editable,
                            onClick = {
                                edit {
                                    symptoms = if (choice.value in symptoms) {
                                        symptoms - choice.value
                                    } else {
                                        symptoms + choice.value
                                    }
                                }
                            },
                            label = { Text(stringResource(choice.label)) },
                            leadingIcon = choice.icon?.let { symptomIcon ->
                                { Icon(symptomIcon, contentDescription = null, modifier = Modifier.size(18.dp)) }
                            },
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { edit { if (it.length <= DayLog.MAX_NOTE_LENGTH) note = it } },
                    enabled = editable,
                    label = { Text(stringResource(R.string.note)) },
                    placeholder = { Text(stringResource(R.string.note_hint)) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Notes, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
                if (mode != UiMode.SIMPLE) TextButton(onClick = { showMore = !showMore }) {
                    Icon(Icons.Outlined.Tune, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(if (showMore) R.string.fewer_details else R.string.more_details))
                }
                if (showMore && mode != UiMode.SIMPLE) {
                    SwitchRow(R.string.spotting, spotting, Icons.Outlined.WaterDrop, enabled = editable) { edit { spotting = it } }
                    if (showFertility) {
                        SectionLabel(Icons.Outlined.Spa, R.string.fertility_signs)
                        ChoiceRow(
                            label = R.string.cervical_mucus,
                            choices = cervicalMucusLabels,
                            selected = cervicalMucus,
                            icon = Icons.Outlined.WaterDrop,
                            enabled = editable,
                        ) { edit { cervicalMucus = it.takeUnless { cervicalMucus == it } } }
                        ChoiceRow(
                            label = R.string.ovulation_test,
                            choices = testResultLabels,
                            selected = ovulationTest,
                            icon = Icons.Outlined.WbSunny,
                            enabled = editable,
                        ) { edit { ovulationTest = it.takeUnless { ovulationTest == it } } }
                        ChoiceRow(
                            label = R.string.pregnancy_test,
                            choices = testResultLabels,
                            selected = pregnancyTest,
                            icon = Icons.Outlined.PregnantWoman,
                            enabled = editable,
                        ) { edit { pregnancyTest = it.takeUnless { pregnancyTest == it } } }
                    }
                    SectionLabel(Icons.Outlined.MonitorHeart, R.string.wellbeing_trackers)
                    PainRow(painLevel, enabled = editable) { edit { painLevel = it } }
                    ChoiceRow(
                        label = R.string.energy,
                        choices = wellbeingLevelLabels,
                        selected = energy,
                        icon = Icons.Outlined.Bolt,
                        enabled = editable,
                    ) { edit { energy = it.takeUnless { energy == it } } }
                    ChoiceRow(
                        label = R.string.stress,
                        choices = wellbeingLevelLabels,
                        selected = stress,
                        icon = Icons.Outlined.Psychology,
                        enabled = editable,
                    ) { edit { stress = it.takeUnless { stress == it } } }
                    ChoiceRow(
                        label = R.string.activity,
                        choices = activityLevelLabels,
                        selected = activity,
                        icon = Icons.AutoMirrored.Outlined.DirectionsWalk,
                        enabled = editable,
                    ) { edit { activity = it.takeUnless { activity == it } } }
                    ChoiceRow(
                        label = R.string.medication,
                        choices = medicationStatusLabels,
                        selected = medication,
                        icon = Icons.Outlined.Medication,
                        enabled = editable,
                    ) { edit { medication = it.takeUnless { medication == it } } }
                    MeasurementField(weight, { edit { weight = it } }, R.string.weight_kg, weightValid, Icons.Outlined.MonitorWeight, editable)
                    MeasurementField(temperature, { edit { temperature = it } }, R.string.temperature_c, temperatureValid, Icons.Outlined.Thermostat, editable)
                    MeasurementField(sleep, { edit { sleep = it } }, R.string.sleep_hours, sleepValid, Icons.Outlined.Bedtime, editable)
                    SectionLabel(Icons.Outlined.Favorite, R.string.intimacy)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ChoiceOption(Intimacy.SEX, R.string.intimacy_sex, Icons.Outlined.Favorite),
                            ChoiceOption(Intimacy.PROTECTED, R.string.intimacy_protected, Icons.Outlined.Shield),
                        ).forEach { choice ->
                            FilterChip(
                                selected = intimacy == choice.value,
                                enabled = editable,
                                onClick = { edit { intimacy = choice.value.takeUnless { intimacy == choice.value } } },
                                label = { Text(stringResource(choice.label)) },
                                leadingIcon = {
                                    Icon(requireNotNull(choice.icon), contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                            )
                        }
                    }
                    initial?.importedDetails?.takeIf(String::isNotBlank)?.let { imported ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SectionLabel(Icons.Outlined.ImportExport, R.string.imported_details)
                            Text(imported, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            EditorSaveFeedback(saveFailed, busy, onRetryLoad)
            HorizontalDivider()
            FlowRow(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (initial?.hasCalendarMarker == true) {
                    TextButton(onClick = { if (!isBusy()) confirmDelete = true }, enabled = editable) {
                        Text(stringResource(R.string.delete_information))
                    }
                }
                TextButton(onClick = requestDismiss, enabled = !busy) { Text(stringResource(R.string.cancel)) }
                Button(onClick = { draftLog()?.let(onSave) }, enabled = canSave && editable) { Text(stringResource(R.string.save)) }
            }
        }
    }
    if (confirmDelete) DeleteInformationDialog(
        dateLabel = dateLabel,
        onCancel = { confirmDelete = false },
        onConfirm = { confirmDelete = false; onSave(DayLog(day).preservePeriodFrom(initial)) },
    )
    if (confirmDiscard) DiscardChangesDialog(
        onKeepEditing = { confirmDiscard = false },
        onDiscard = { confirmDiscard = false; onDismiss() },
    )
}

@Composable
private fun PainRow(value: Int?, enabled: Boolean = true, onChange: (Int?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(Icons.Outlined.Healing, R.string.pain_level)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            (0..10).forEach { level ->
                FilterChip(
                    selected = value == level,
                    enabled = enabled,
                    onClick = { onChange(level.takeUnless { value == level }) },
                    label = { Text(level.toString()) },
                )
            }
        }
    }
}

@Composable
private fun MeasurementField(
    value: String,
    onValueChange: (String) -> Unit,
    @StringRes label: Int,
    valid: Boolean,
    icon: ImageVector,
    enabled: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        enabled = enabled,
        onValueChange = { input -> if (input.length <= 8) onValueChange(input.filter { it.isDigit() || it == '.' || it == ',' }) },
        label = { Text(stringResource(label)) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        supportingText = if (valid) null else {{ Text(stringResource(R.string.invalid_measurement)) }},
        isError = !valid,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
    )
}

private fun parseDecimal(value: String): Double? = value.trim().replace(',', '.').takeIf(String::isNotEmpty)?.toDoubleOrNull()

private val symptomLabels = listOf(
    ChoiceOption(Symptom.CRAMPS, R.string.symptom_cramps, Icons.Outlined.Healing),
    ChoiceOption(Symptom.HEADACHE, R.string.symptom_headache, Icons.Outlined.PsychologyAlt),
    ChoiceOption(Symptom.BLOATING, R.string.symptom_bloating, Icons.Outlined.Air),
    ChoiceOption(Symptom.TENDER_BREASTS, R.string.symptom_tender_breasts, Icons.Outlined.FavoriteBorder),
    ChoiceOption(Symptom.FATIGUE, R.string.symptom_fatigue, Icons.Outlined.Bedtime),
    ChoiceOption(Symptom.ACNE, R.string.symptom_acne, Icons.Outlined.FaceRetouchingNatural),
    ChoiceOption(Symptom.CRAVINGS, R.string.symptom_cravings, Icons.Outlined.Restaurant),
    ChoiceOption(Symptom.BACKACHE, R.string.symptom_backache, Icons.Outlined.AirlineSeatReclineNormal),
)

private val cervicalMucusLabels = listOf(
    ChoiceOption(CervicalMucus.DRY, R.string.cervical_dry, Icons.Outlined.Air),
    ChoiceOption(CervicalMucus.STICKY, R.string.cervical_sticky, Icons.Outlined.WaterDrop),
    ChoiceOption(CervicalMucus.CREAMY, R.string.cervical_creamy, Icons.Outlined.WaterDrop),
    ChoiceOption(CervicalMucus.WATERY, R.string.cervical_watery, Icons.Outlined.WaterDrop),
    ChoiceOption(CervicalMucus.EGG_WHITE, R.string.cervical_egg_white, Icons.Outlined.WaterDrop),
    ChoiceOption(CervicalMucus.UNUSUAL, R.string.cervical_unusual, Icons.AutoMirrored.Outlined.HelpOutline),
)

private val testResultLabels = listOf(
    ChoiceOption(TestResult.NEGATIVE, R.string.test_negative, Icons.Outlined.RemoveCircleOutline),
    ChoiceOption(TestResult.POSITIVE, R.string.test_positive, Icons.Outlined.CheckCircle),
    ChoiceOption(TestResult.INVALID, R.string.test_invalid, Icons.AutoMirrored.Outlined.HelpOutline),
)

private val wellbeingLevelLabels = listOf(
    ChoiceOption(WellbeingLevel.LOW, R.string.level_low, Icons.Outlined.ArrowDownward),
    ChoiceOption(WellbeingLevel.MEDIUM, R.string.level_medium, Icons.Outlined.Remove),
    ChoiceOption(WellbeingLevel.HIGH, R.string.level_high, Icons.Outlined.ArrowUpward),
)

private val activityLevelLabels = listOf(
    ChoiceOption(ActivityLevel.LIGHT, R.string.activity_light, Icons.AutoMirrored.Outlined.DirectionsWalk),
    ChoiceOption(ActivityLevel.MODERATE, R.string.activity_moderate, Icons.AutoMirrored.Outlined.DirectionsRun),
    ChoiceOption(ActivityLevel.INTENSE, R.string.activity_intense, Icons.Outlined.FitnessCenter),
)

private val medicationStatusLabels = listOf(
    ChoiceOption(MedicationStatus.TAKEN, R.string.medication_taken, Icons.Outlined.Medication),
    ChoiceOption(MedicationStatus.MISSED, R.string.medication_missed, Icons.Outlined.EventBusy),
)

private val contraceptionStatusLabels = listOf(
    ChoiceOption(ContraceptionStatus.TAKEN, R.string.medication_taken, Icons.Outlined.CheckCircle),
    ChoiceOption(ContraceptionStatus.MISSED, R.string.medication_missed, Icons.Outlined.EventBusy),
    ChoiceOption(ContraceptionStatus.PAUSE, R.string.contraception_pause, Icons.Outlined.RemoveCircleOutline),
)

@StringRes
private fun cervicalMucusLabel(value: CervicalMucus): Int = cervicalMucusLabels.first { it.value == value }.label

@StringRes
private fun testResultLabel(value: TestResult): Int = testResultLabels.first { it.value == value }.label

@StringRes
internal fun wellbeingLevelLabel(value: WellbeingLevel): Int = wellbeingLevelLabels.first { it.value == value }.label

@StringRes
private fun activityLevelLabel(value: ActivityLevel): Int = activityLevelLabels.first { it.value == value }.label

@StringRes
private fun medicationStatusLabel(value: MedicationStatus): Int = medicationStatusLabels.first { it.value == value }.label

@Composable
private fun InfoDialogContent(dialog: InfoDialog, onDismiss: () -> Unit) {
    val title = if (dialog == InfoDialog.PRIVACY) R.string.privacy else R.string.about_cycle
    val body = if (dialog == InfoDialog.PRIVACY) R.string.privacy_body else R.string.cycle_info_body
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(body))
                if (dialog == InfoDialog.CYCLE) {
                    Text(stringResource(R.string.medical_sources), fontWeight = FontWeight.SemiBold)
                    FlowRow {
                        SourceLink(R.string.source_who, "https://www.who.int/news-room/fact-sheets/detail/menstrual-health")
                        SourceLink(R.string.source_owh, "https://womenshealth.gov/menstrual-cycle/your-menstrual-cycle")
                        SourceLink(R.string.source_nhs, "https://www.nhs.uk/conditions/periods/fertility-in-the-menstrual-cycle/")
                        SourceLink(R.string.source_acog, "https://www.acog.org/womens-health/faqs/Premenstrual-Syndrome")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

@Composable
private fun currentLocale(): Locale = LocalConfiguration.current.locales[0]

@Composable
private fun SourceLink(@StringRes label: Int, url: String) {
    val context = LocalContext.current
    TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }) {
        Text(stringResource(label))
    }
}
