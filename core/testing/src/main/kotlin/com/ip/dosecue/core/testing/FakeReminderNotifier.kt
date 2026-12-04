package com.ip.dosecue.core.testing

import com.ip.dosecue.core.domain.reminder.ReminderNotifier
import com.ip.dosecue.core.model.Medication
import com.ip.dosecue.core.model.ScheduledDose

class FakeReminderNotifier : ReminderNotifier {
    val reminders = mutableListOf<ScheduledDose>()
    val missed = mutableListOf<ScheduledDose>()
    val cancelled = mutableListOf<ScheduledDose>()

    override fun showReminder(dose: ScheduledDose, medication: Medication) {
        reminders += dose
    }

    override fun showMissed(dose: ScheduledDose, medication: Medication) {
        missed += dose
    }

    override fun cancel(dose: ScheduledDose) {
        cancelled += dose
    }
}
