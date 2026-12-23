package com.majkeylab.seliacycles

import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChangeCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Cookie
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Height
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ImportExport
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PregnantWoman
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timelapse
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.core.os.LocaleListCompat
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

internal enum class InfoDialog { PRIVACY, CYCLE }

private enum class SettingsPage(@param:StringRes val title: Int, val icon: ImageVector) {
    CYCLE(R.string.settings_cycle, Icons.Outlined.Autorenew),
    REMINDERS(R.string.section_reminders, Icons.Outlined.NotificationsNone),
    DATA(R.string.settings_data, Icons.Outlined.Backup),
    PRIVACY(R.string.section_about, Icons.Outlined.VerifiedUser),
    APPEARANCE(R.string.settings_appearance, Icons.Outlined.Palette),
    HOME(R.string.settings_home, Icons.Outlined.Home),
    CALENDAR(R.string.settings_calendar, Icons.Outlined.EventRepeat),
}

/** Tells the current choice, so most questions are answered without opening the page. */
@Composable
private fun SettingsPage.summary(state: AppState, autoBackup: AutoBackupStatus?): String {
    val settings = state.backup.settings
    val off = stringResource(R.string.summary_off)
    return when (this) {
        SettingsPage.CYCLE -> stringResource(lifeSituationLabel(settings.profile.lifeSituation)) + if (!settings.canPredictPeriods) "" else
            " · " + stringResource(R.string.prediction_settings_lengths, state.prediction.averageCycleLength, state.prediction.averagePeriodLength)
        SettingsPage.REMINDERS -> listOfNotNull(
            (stringResource(R.string.period_reminder) + " " + clockTime(settings.reminderMinute)).takeIf { settings.reminderEnabled && settings.canPredictPeriods },
            (stringResource(R.string.contraception_tracker) + " " + clockTime(settings.contraceptionReminderMinute)).takeIf {
                settings.contraceptionReminderEnabled && settings.profile.lifeSituation == LifeSituation.HORMONAL_CONTRACEPTION
            },
        ).joinToString(" · ").ifEmpty { off }
        SettingsPage.DATA -> stringResource(R.string.auto_backup) + ": " + if (autoBackup == null) off else autoBackupText(autoBackup)
        SettingsPage.PRIVACY -> {
            val context = LocalContext.current
            stringResource(R.string.app_lock) + ": " + if (AppLock.isEnabled(context) && AppLock.isAvailable(context)) stringResource(R.string.summary_on) else off
        }
        SettingsPage.APPEARANCE -> stringResource(when (settings.theme) {
            AppTheme.SYSTEM -> R.string.theme_system
            AppTheme.LIGHT -> R.string.theme_light
            AppTheme.DARK -> R.string.theme_dark
        }) + " · " + stringResource(paletteLabel(LocalAppPalette.current))
        SettingsPage.HOME -> stringResource(R.string.settings_home_summary)
        SettingsPage.CALENDAR -> state.deviceCalendars.firstOrNull { state.calendarSyncEnabled && it.id == state.selectedCalendarId }
            ?.let { stringResource(R.string.calendar_active, it.displayName) } ?: off
    }
}

@Composable
private fun autoBackupText(status: AutoBackupStatus): String {
    val locale = currentLocale()
    return when {
        status.failed -> stringResource(R.string.auto_backup_failed)
        status.lastSuccess == null -> stringResource(R.string.auto_backup_pending)
        else -> remember(status.lastSuccess, locale) {
            DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale)
                .format(java.time.Instant.ofEpochMilli(status.lastSuccess).atZone(java.time.ZoneId.systemDefault()))
        }
    }
}

@Composable
internal fun SettingsScreen(
    state: AppState,
    onSave: (AppSettings) -> Unit,
    onReminderChange: (Boolean) -> Unit,
    onContraceptionReminderChange: (Boolean) -> Unit,
    onInfo: (InfoDialog) -> Unit,
    onDeleteAll: () -> Unit,
    onMyCalendarImport: () -> Unit,
    onMyCalendarExport: () -> Unit,
    autoBackup: AutoBackupStatus?,
    onAutoBackupChange: (Boolean) -> Unit,
    onBackUpNow: () -> Unit,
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
        modifier = Modifier.fillMaxSize().verticalScroll(scrollState).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (page == null) {
            SettingsPage.entries.forEach { item ->
                SettingsCategoryRow(item.icon, item.title, item.summary(state, autoBackup),
                    warning = item == SettingsPage.DATA && autoBackup?.failed == true) { pageName = item.name }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { pageName = null }, modifier = Modifier.offset(x = (-12).dp)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.settings_back))
                }
                Text(stringResource(page.title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            }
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
                    ProfileSettings(settings, state.shownSignals, onSave)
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
                        TimeButton(settings.reminderMinute) { onSave(settings.copy(reminderMinute = it)) }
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
                    SwitchRow(R.string.auto_backup, autoBackup != null, Icons.Outlined.Backup, onChange = onAutoBackupChange)
                    Text(stringResource(R.string.auto_backup_body), color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall)
                    autoBackup?.let { status ->
                        Text(stringResource(R.string.auto_backup_folder, status.folder))
                        if (status.failed) Text(stringResource(R.string.auto_backup_failed_body), color = MaterialTheme.colorScheme.error)
                        else Text(stringResource(R.string.auto_backup_last, autoBackupText(status)))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onBackUpNow) { Text(stringResource(R.string.auto_backup_now)) }
                            TextButton(onClick = { onAutoBackupChange(true) }) { Text(stringResource(R.string.auto_backup_change)) }
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    InfoBlock(R.string.my_calendar_import, R.string.my_calendar_import_body, Icons.Outlined.ImportExport)
                    OutlinedButton(
                        onClick = onMyCalendarExport,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.busy && state.backup.logs.isNotEmpty(),
                    ) {
                        Icon(Icons.Outlined.FileUpload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.my_calendar_export_action))
                    }
                    OutlinedButton(onClick = onMyCalendarImport, modifier = Modifier.fillMaxWidth(), enabled = !state.busy) {
                        Icon(Icons.Outlined.FileDownload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.my_calendar_import_action))
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    InfoBlock(R.string.device_transfer, R.string.device_transfer_body, Icons.Outlined.Devices)
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    OutlinedButton(onClick = onDeleteAll, modifier = Modifier.fillMaxWidth(), enabled = !state.busy) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.profile_clear_data), color = MaterialTheme.colorScheme.error)
                    }
                }
                SettingsPage.PRIVACY -> {
                    AppLockSettings()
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
        if (settings.canEstimateFertility && prediction.averageCycleLength <= state.content.model.signals.lutealPhaseLength) {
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
internal fun MyCalendarPreviewDialog(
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
private fun ProfileSettings(settings: AppSettings, signals: CycleSignals, onSave: (AppSettings) -> Unit) {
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
    SwitchRow(R.string.luteal_automatic, settings.lutealPhaseAutomatic, Icons.Outlined.Timelapse) {
        onSave(settings.copy(lutealPhaseAutomatic = it, lutealPhaseLength = signals.lutealPhaseLength))
    }
    Text(
        if (signals.learnedCycles > 0) pluralStringResource(R.plurals.luteal_learned, signals.learnedCycles, signals.learnedCycles)
        else stringResource(R.string.luteal_automatic_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Stepper(
        R.string.luteal_phase_length,
        signals.lutealPhaseLength,
        CycleSignals.LUTEAL_RANGE,
        Icons.Outlined.Timelapse,
    ) { onSave(settings.copy(lutealPhaseLength = it, lutealPhaseAutomatic = false)) }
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
        TimeButton(settings.contraceptionReminderMinute) { onSave(settings.copy(contraceptionReminderMinute = it)) }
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

internal fun contraceptionTime(settings: AppSettings): String = clockTime(settings.contraceptionReminderMinute)

private fun clockTime(minute: Int): String = String.format(Locale.ROOT, "%02d:%02d", minute / 60, minute % 60)

/** Shows pending settings immediately; the learned value follows after the reload. */
private val AppState.shownSignals: CycleSignals
    get() = if (backup.settings.lutealPhaseAutomatic) content.model.signals
    else CycleSignals(backup.settings.lutealPhaseLength)

@Composable
private fun TimeButton(minute: Int, onChange: (Int) -> Unit) {
    val context = LocalContext.current
    var choosing by remember { mutableStateOf(false) }
    if (choosing) DisposableEffect(Unit) {
        val dialog = android.app.TimePickerDialog(context, { _, hour, chosen -> onChange(hour * 60 + chosen) },
            minute / 60, minute % 60, android.text.format.DateFormat.is24HourFormat(context))
        dialog.setOnDismissListener { choosing = false }
        dialog.show()
        // The platform dialog is not part of the composition, so close it when the app locks.
        onDispose { dialog.dismiss() }
    }
    OutlinedButton(onClick = { choosing = true }) {
        Icon(Icons.Outlined.Timelapse, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.contraception_time, clockTime(minute)))
    }
}

@Composable
private fun AppLockSettings() {
    val activity = LocalActivity.current ?: return
    var enabled by remember { mutableStateOf(AppLock.isEnabled(activity)) }
    val available = AppLock.isAvailable(activity)
    val prompt = stringResource(R.string.app_lock)
    SwitchRow(R.string.app_lock, enabled && available, Icons.Outlined.Lock, enabled = available) { wanted ->
        // Confirm both directions: turning it on proves that unlocking works, turning it off is a privacy change.
        AppLock.authenticate(activity, prompt) { confirmed ->
            if (confirmed) {
                AppLock.setEnabled(activity, wanted)
                enabled = wanted
            }
        }
    }
    Text(stringResource(if (available) R.string.app_lock_body else R.string.app_lock_unavailable),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    HorizontalDivider(Modifier.padding(vertical = 8.dp))
}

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
private fun SettingsCategoryRow(icon: ImageVector, @StringRes title: Int, summary: String, warning: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick)
            .padding(vertical = 10.dp),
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
            Text(summary, color = if (warning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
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
internal fun InfoDialogContent(dialog: InfoDialog, onDismiss: () -> Unit) {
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
