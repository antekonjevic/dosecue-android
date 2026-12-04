package com.ip.dosecue.core.notifications.alarm

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ip.dosecue.core.common.coroutines.ApplicationScope
import com.ip.dosecue.core.domain.reminder.AlarmScheduler
import com.ip.dosecue.core.notifications.launchAsync
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope

/**
 * Rebuilds all reminder alarms whenever the existing ones are gone or wrong:
 * - reboot (AlarmManager forgets everything),
 * - app update,
 * - wall-clock time or timezone change (trigger instants move),
 * - exact-alarm access granted (upgrade inexact alarms to exact ones).
 *
 * All of these are protected system broadcasts, so exporting the receiver doesn't let other apps
 * trigger it.
 */
@AndroidEntryPoint
class RescheduleAlarmsReceiver : BroadcastReceiver() {

    @Inject lateinit var alarmScheduler: AlarmScheduler

    @Inject @ApplicationScope
    lateinit var appScope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in HANDLED_ACTIONS) return
        launchAsync(appScope, TAG) { alarmScheduler.rescheduleAll() }
    }

    private companion object {
        const val TAG = "RescheduleAlarms"

        // The exact-alarm action is API 31+. It is a compile-time string constant, so referencing it
        // on older devices is harmless; that broadcast simply never arrives there.
        @SuppressLint("InlinedApi")
        val HANDLED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
        )
    }
}
