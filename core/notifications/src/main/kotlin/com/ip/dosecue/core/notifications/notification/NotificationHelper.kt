package com.ip.dosecue.core.notifications.notification

import android.Manifest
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
import androidx.core.net.toUri
import com.ip.dosecue.core.common.DeepLinks
import com.ip.dosecue.core.common.NotificationChannels
import com.ip.dosecue.core.common.time.TimeProvider
import com.ip.dosecue.core.common.time.toInstant
import com.ip.dosecue.core.domain.reminder.ReminderNotifier
import com.ip.dosecue.core.model.Medication
import com.ip.dosecue.core.model.ScheduledDose
import com.ip.dosecue.core.notifications.R
import com.ip.dosecue.core.notifications.alarm.ReminderIntents
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(@ApplicationContext private val context: Context, private val time: TimeProvider) :
    ReminderNotifier {

    companion object {
        private val VIBRATION_PATTERN = longArrayOf(0, 500, 200, 500)
    }

    private val notificationManager = NotificationManagerCompat.from(context)

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            NotificationChannels.REMINDERS,
            context.getString(R.string.notification_channel_reminders_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notification_channel_reminders_description)
            enableVibration(true)
            vibrationPattern = VIBRATION_PATTERN
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun showReminder(dose: ScheduledDose, medication: Medication) {
        val builder = baseBuilder(dose, medication)
            .setContentText(context.getString(R.string.notification_reminder_text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(0, context.getString(R.string.notification_action_taken), actionIntent(ReminderIntents.ACTION_DOSE_TAKEN, dose))
            .addAction(0, context.getString(R.string.notification_action_skip), actionIntent(ReminderIntents.ACTION_DOSE_SKIPPED, dose))
            .addAction(0, context.getString(R.string.notification_action_snooze), actionIntent(ReminderIntents.ACTION_DOSE_SNOOZED, dose))

        // Sound and vibration come from the channel, which the user controls in system settings.

        post(dose, builder)
    }

    override fun showMissed(dose: ScheduledDose, medication: Medication) {
        val builder = baseBuilder(dose, medication)
            .setContentText(context.getString(R.string.notification_missed_text))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
        post(dose, builder)
    }

    override fun cancel(dose: ScheduledDose) {
        notificationManager.cancel(dose.notificationId)
    }

    private fun baseBuilder(dose: ScheduledDose, medication: Medication) =
        NotificationCompat.Builder(context, NotificationChannels.REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_dose)
            .setContentTitle(context.getString(R.string.notification_title, medication.name, medication.dosage))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(contentIntent(dose))
            .setAutoCancel(true)

    private fun post(dose: ScheduledDose, builder: NotificationCompat.Builder) {
        // On API 33+ the user can deny POST_NOTIFICATIONS; posting would then throw.
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) notificationManager.notify(dose.notificationId, builder.build())
    }

    /**
     * Opens the dose action screen via the deep link, which the app's nav graph matches.
     *
     * The intent targets this app's own launcher activity (a library can't reference the app's
     * MainActivity class). The previous implicit `ACTION_VIEW` intent resolved to nothing, because
     * no activity declares the `dosecue` scheme, so tapping did nothing. Not declaring that scheme
     * also keeps the screen unreachable from other apps.
     */
    private fun contentIntent(dose: ScheduledDose): PendingIntent? {
        val epochMillis = time.toInstant(dose.dateTime).toEpochMilli()
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            action = Intent.ACTION_VIEW
            data = DeepLinks.dose(dose.medicationId, epochMillis).toUri()
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        } ?: return null
        return PendingIntent.getActivity(
            context,
            dose.notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** Distinct actions make distinct PendingIntents, so one request code per dose is enough. */
    private fun actionIntent(action: String, dose: ScheduledDose): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            putExtra(ReminderIntents.EXTRA_MEDICATION_ID, dose.medicationId)
            putExtra(ReminderIntents.EXTRA_DOSE_DATE_TIME, dose.dateTime.toString())
        }
        return PendingIntent.getBroadcast(
            context,
            dose.notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
