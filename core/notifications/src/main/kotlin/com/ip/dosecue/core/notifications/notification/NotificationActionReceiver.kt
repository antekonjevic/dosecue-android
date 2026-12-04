package com.ip.dosecue.core.notifications.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ip.dosecue.core.common.coroutines.ApplicationScope
import com.ip.dosecue.core.domain.DoseActions
import com.ip.dosecue.core.domain.reminder.ReminderStage
import com.ip.dosecue.core.notifications.alarm.ReminderIntents
import com.ip.dosecue.core.notifications.launchAsync
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope

/** Handles the Taken / Skip / Snooze buttons on a reminder notification. */
@AndroidEntryPoint
class NotificationActionReceiver : BroadcastReceiver() {

    @Inject lateinit var doseActions: DoseActions

    @Inject @ApplicationScope
    lateinit var appScope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        // Reuse the alarm parser; the stage is irrelevant for user actions.
        val (dose, _) = ReminderIntents.parseAlarm(
            medicationId = intent.getLongExtra(ReminderIntents.EXTRA_MEDICATION_ID, -1),
            doseDateTime = intent.getStringExtra(ReminderIntents.EXTRA_DOSE_DATE_TIME),
            stage = ReminderStage.INITIAL.name,
        ) ?: return

        val action: suspend () -> Unit = when (intent.action) {
            ReminderIntents.ACTION_DOSE_TAKEN -> {
                { doseActions.markTaken(dose) }
            }

            ReminderIntents.ACTION_DOSE_SKIPPED -> {
                { doseActions.skip(dose) }
            }

            ReminderIntents.ACTION_DOSE_SNOOZED -> {
                { doseActions.snooze(dose) }
            }

            else -> return
        }
        launchAsync(appScope, TAG, action)
    }

    private companion object {
        const val TAG = "NotificationAction"
    }
}
