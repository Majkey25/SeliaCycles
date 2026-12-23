package com.majkeylab.seliacycles

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

internal fun shouldNotifyPeriod(
    daysUntil: Int,
    reminderDays: Int,
    periodKey: Long,
    lastNotifiedKey: Long?,
): Boolean = daysUntil in 0..reminderDays && periodKey != lastNotifiedKey

/** The next moment the daily check should run; today when the chosen time is still ahead. */
internal fun nextReminderCheck(minute: Int, now: ZonedDateTime): ZonedDateTime {
    require(minute in 0 until 24 * 60)
    fun on(day: LocalDate) = day.atTime(minute / 60, minute % 60).atZone(now.zone)
    return on(now.toLocalDate()).takeIf { it.isAfter(now) } ?: on(now.toLocalDate().plusDays(1))
}

internal fun reminderWorkName(profileId: String): String {
    requireValidProfileId(profileId)
    return if (profileId == LocalProfiles.DEFAULT_ID) "selia-cycles-period-reminder"
    else "selia-cycles-period-reminder-$profileId"
}

internal fun reminderStateName(profileId: String): String {
    requireValidProfileId(profileId)
    return if (profileId == LocalProfiles.DEFAULT_ID) "reminder-state" else "reminder-state-$profileId"
}

internal fun reminderNotificationTag(profileId: String): String? {
    requireValidProfileId(profileId)
    return profileId.takeUnless { it == LocalProfiles.DEFAULT_ID }
}

internal fun reminderNotificationsEnabled(context: Context, channelId: String): Boolean {
    val manager = NotificationManagerCompat.from(context)
    return manager.areNotificationsEnabled() &&
        manager.getNotificationChannel(channelId)?.importance != NotificationManager.IMPORTANCE_NONE
}

class ReminderWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = synchronized(LocalProfiles.lock) {
        val profileId = inputData.getString(PROFILE_ID_EXTRA) ?: LocalProfiles.DEFAULT_ID
        if (runCatching { requireValidProfileId(profileId) }.isFailure) return@synchronized Result.success()
        if (LocalProfiles(applicationContext).profiles().none { it.id == profileId }) {
            cancel(applicationContext, profileId)
            return@synchronized Result.success()
        }
        if (!applicationContext.getDatabasePath(profileDatabaseName(profileId)).exists()) return@synchronized Result.success()
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return@synchronized Result.success()
        val (backup, snapshots) = CycleStore(applicationContext, profileId).use { store ->
            store.load() to store.loadForecastSnapshots().associateBy(ForecastSnapshot::month)
        }
        if (!backup.settings.reminderEnabled || !backup.settings.canPredictPeriods) return@synchronized Result.success()
        // Place tomorrow's run explicitly; a plain 24-hour period drifts with Doze, travel and clock changes.
        schedule(applicationContext, backup.settings.reminderMinute, profileId)

        val next = CycleInsights.forDate(backup, snapshots).nextPeriodStart ?: return@synchronized Result.success()
        val daysUntil = ChronoUnit.DAYS.between(LocalDate.now(), next).toInt()
        val reminderState = applicationContext.getSharedPreferences(reminderStateName(profileId), Context.MODE_PRIVATE)
        val lastNotified = reminderState.getLong(LAST_NOTIFIED_PERIOD, Long.MIN_VALUE).takeUnless { it == Long.MIN_VALUE }
        if (!shouldNotifyPeriod(daysUntil, backup.settings.reminderDays, next.toEpochDay(), lastNotified)) return@synchronized Result.success()

        createChannel()
        if (!reminderNotificationsEnabled(applicationContext, CHANNEL_ID)) return@synchronized Result.success()
        val intent = Intent(applicationContext, ProfileActivity::class.java)
            .setData("selia://local-profile/$profileId".toUri())
            .putExtra(PROFILE_ID_EXTRA, profileId)
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(applicationContext.getString(R.string.reminder_title))
            .setContentText(if (daysUntil == 0) {
                applicationContext.getString(R.string.predicted_today)
            } else {
                applicationContext.resources.getQuantityString(R.plurals.reminder_text, daysUntil, daysUntil)
            })
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()
        NotificationManagerCompat.from(applicationContext).notify(reminderNotificationTag(profileId), NOTIFICATION_ID, notification)
        reminderState.edit { putLong(LAST_NOTIFIED_PERIOD, next.toEpochDay()) }
        Result.success()
    }

    private fun createChannel() {
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(
            CHANNEL_ID,
            applicationContext.getString(R.string.reminder_channel),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { lockscreenVisibility = Notification.VISIBILITY_PRIVATE })
    }

    companion object {
        const val PROFILE_ID_EXTRA = "local_profile_id"
        private const val CHANNEL_ID = "period-reminders"
        private const val NOTIFICATION_ID = 1_210
        private const val LAST_NOTIFIED_PERIOD = "last-notified-period"
        private val scheduledMinutes = mutableMapOf<String, Int>()

        fun cancel(context: Context, profileId: String = LocalProfiles.DEFAULT_ID): Unit = synchronized(LocalProfiles.lock) {
            scheduledMinutes.remove(profileId)
            WorkManager.getInstance(context).cancelUniqueWork(reminderWorkName(profileId))
            context.getSharedPreferences(reminderStateName(profileId), Context.MODE_PRIVATE).edit {
                remove(LAST_NOTIFIED_PERIOD)
            }
            NotificationManagerCompat.from(context).cancel(reminderNotificationTag(profileId), NOTIFICATION_ID)
        }

        fun sync(context: Context, settings: AppSettings, profileId: String = LocalProfiles.DEFAULT_ID): Unit = synchronized(LocalProfiles.lock) {
            if (LocalProfiles(context).profiles().none { it.id == profileId } ||
                !context.getDatabasePath(profileDatabaseName(profileId)).exists() ||
                !settings.reminderEnabled || !settings.canPredictPeriods) {
                cancel(context, profileId)
                return@synchronized
            }
            // Opening the app must not push a delayed check to the next day. The tag lives with the scheduled work,
            // so a restored phone, where Android copies settings but not work, schedules again.
            val minute = settings.reminderMinute
            if (scheduledMinutes[profileId] == minute) return@synchronized
            val alreadyScheduled = WorkManager.getInstance(context).getWorkInfosForUniqueWork(reminderWorkName(profileId))
                .get(10, TimeUnit.SECONDS).any { !it.state.isFinished && minuteTag(minute) in it.tags }
            if (alreadyScheduled) scheduledMinutes[profileId] = minute else schedule(context, minute, profileId)
        }

        private fun minuteTag(minute: Int) = "minute-$minute"

        private fun schedule(context: Context, minute: Int, profileId: String) {
            val request = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
                .setInputData(workDataOf(PROFILE_ID_EXTRA to profileId))
                .addTag(minuteTag(minute))
                .setNextScheduleTimeOverride(nextReminderCheck(minute, ZonedDateTime.now()).toInstant().toEpochMilli())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(reminderWorkName(profileId), ExistingPeriodicWorkPolicy.UPDATE, request)
            scheduledMinutes[profileId] = minute
        }
    }
}
