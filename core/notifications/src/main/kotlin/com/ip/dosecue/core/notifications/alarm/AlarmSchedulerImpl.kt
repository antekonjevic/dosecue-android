package com.ip.dosecue.core.notifications.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.net.toUri
import com.ip.dosecue.core.common.time.TimeProvider
import com.ip.dosecue.core.common.time.nowLocal
import com.ip.dosecue.core.common.time.toInstant
import com.ip.dosecue.core.data.repository.MedicationRepository
import com.ip.dosecue.core.domain.reminder.AlarmScheduler
import com.ip.dosecue.core.domain.reminder.ReminderStage
import com.ip.dosecue.core.domain.schedule.DoseScheduleCalculator
import com.ip.dosecue.core.model.Medication
import com.ip.dosecue.core.model.ScheduledDose
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.first

class AlarmSchedulerImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val medicationRepository: MedicationRepository,
    private val time: TimeProvider,
) : AlarmScheduler {

    private val alarmManager: AlarmManager = context.getSystemService(AlarmManager::class.java)

    override fun scheduleUpcoming(medication: Medication) {
        val now = time.nowLocal()
        medication.times.forEach { slot -> scheduleUpcoming(medication, slot, after = now) }
    }

    override fun scheduleUpcoming(medication: Medication, slot: LocalTime, after: LocalDateTime) {
        val doseTime = DoseScheduleCalculator.nextOccurrence(medication, slot, after)
        if (doseTime == null) {
            // Medication has ended: make sure no stale reminder for this slot survives.
            cancel(medication.id, slot, ReminderStage.INITIAL)
            return
        }
        // The first reminder fires at the dose time itself (see ReminderStage.INITIAL).
        schedule(ScheduledDose(medication.id, doseTime), ReminderStage.INITIAL, at = time.toInstant(doseTime))
    }

    override fun schedule(dose: ScheduledDose, stage: ReminderStage, at: Instant) {
        // A trigger in the past fires immediately rather than being dropped, so a reminder that is
        // already due is never lost.
        val triggerAtMillis = maxOf(at, time.now()).toEpochMilli()
        setAlarm(triggerAtMillis, alarmPendingIntent(dose, stage))
    }

    override fun cancelAll(medicationId: Long, slots: Collection<LocalTime>) {
        for (slot in slots) {
            ReminderStage.entries.forEach { stage -> cancel(medicationId, slot, stage) }
        }
    }

    override fun cancelFollowUps(dose: ScheduledDose) {
        listOf(ReminderStage.RETRY, ReminderStage.FOLLOW_UP, ReminderStage.FINAL)
            .forEach { stage -> cancel(dose.medicationId, dose.slot, stage) }
    }

    override suspend fun rescheduleAll() {
        medicationRepository.observeActive().first().forEach(::scheduleUpcoming)
    }

    override suspend fun ensureAllScheduled() {
        val now = time.nowLocal()
        medicationRepository.observeActive().first().forEach { medication ->
            medication.times
                .filterNot { slot -> isPending(medication.id, slot, ReminderStage.INITIAL) }
                .forEach { slot -> scheduleUpcoming(medication, slot, after = now) }
        }
    }

    private fun setAlarm(triggerAtMillis: Long, operation: PendingIntent) {
        val canBeExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canBeExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
        } else {
            // Without exact-alarm access the OS may delay delivery. The dashboard explains this to
            // the user and links to the setting; RescheduleAlarmsReceiver upgrades alarms once granted.
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
        }
    }

    private fun cancel(medicationId: Long, slot: LocalTime, stage: ReminderStage) {
        val existing = PendingIntent.getBroadcast(
            context,
            0,
            alarmIntent(medicationId, slot, stage),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        alarmManager.cancel(existing)
        existing.cancel()
    }

    private fun isPending(medicationId: Long, slot: LocalTime, stage: ReminderStage): Boolean = PendingIntent.getBroadcast(
        context,
        0,
        alarmIntent(medicationId, slot, stage),
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
    ) != null

    private fun alarmPendingIntent(dose: ScheduledDose, stage: ReminderStage): PendingIntent {
        val intent = alarmIntent(dose.medicationId, dose.slot, stage).apply {
            putExtra(ReminderIntents.EXTRA_MEDICATION_ID, dose.medicationId)
            putExtra(ReminderIntents.EXTRA_DOSE_DATE_TIME, dose.dateTime.toString())
            putExtra(ReminderIntents.EXTRA_STAGE, stage.name)
        }
        return PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** Explicit intent whose data URI is the alarm's identity (see [ReminderIntents.alarmKey]). */
    private fun alarmIntent(medicationId: Long, slot: LocalTime, stage: ReminderStage) = Intent(context, DoseAlarmReceiver::class.java)
        .setData(ReminderIntents.alarmKey(medicationId, slot, stage).toUri())
}
