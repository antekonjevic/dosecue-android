package com.ip.dosecue.core.notifications.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ip.dosecue.core.common.coroutines.ApplicationScope
import com.ip.dosecue.core.domain.reminder.ReminderAlarmHandler
import com.ip.dosecue.core.notifications.launchAsync
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope

/** Receives reminder alarms from AlarmManager and hands them to [ReminderAlarmHandler]. */
@AndroidEntryPoint
class DoseAlarmReceiver : BroadcastReceiver() {

    @Inject lateinit var handler: ReminderAlarmHandler

    @Inject @ApplicationScope
    lateinit var appScope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        val (dose, stage) = ReminderIntents.parseAlarm(
            medicationId = intent.getLongExtra(ReminderIntents.EXTRA_MEDICATION_ID, -1),
            doseDateTime = intent.getStringExtra(ReminderIntents.EXTRA_DOSE_DATE_TIME),
            stage = intent.getStringExtra(ReminderIntents.EXTRA_STAGE),
        ) ?: return

        launchAsync(appScope, TAG) { handler.onAlarm(dose, stage) }
    }

    private companion object {
        const val TAG = "DoseAlarmReceiver"
    }
}
