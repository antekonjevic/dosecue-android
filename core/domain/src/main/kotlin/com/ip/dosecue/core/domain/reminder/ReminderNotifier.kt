package com.ip.dosecue.core.domain.reminder

import com.ip.dosecue.core.model.Medication
import com.ip.dosecue.core.model.ScheduledDose

/** Shows and dismisses dose notifications. Implemented by [NotificationHelper]; faked in tests. */
interface ReminderNotifier {

    /** Reminder with Taken / Skip / Snooze actions. How it sounds is up to the channel settings. */
    fun showReminder(dose: ScheduledDose, medication: Medication)

    /** Silent notice that the dose was recorded as missed. */
    fun showMissed(dose: ScheduledDose, medication: Medication)

    fun cancel(dose: ScheduledDose)
}
