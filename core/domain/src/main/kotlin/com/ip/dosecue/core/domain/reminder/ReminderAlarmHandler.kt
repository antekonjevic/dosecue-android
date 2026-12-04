package com.ip.dosecue.core.domain.reminder

import com.ip.dosecue.core.common.time.TimeProvider
import com.ip.dosecue.core.common.time.nowLocal
import com.ip.dosecue.core.common.time.toInstant
import com.ip.dosecue.core.data.repository.DoseLogRepository
import com.ip.dosecue.core.data.repository.MedicationRepository
import com.ip.dosecue.core.data.repository.UserPreferencesRepository
import com.ip.dosecue.core.domain.reminder.AlarmScheduler
import com.ip.dosecue.core.domain.reminder.ReminderNotifier
import com.ip.dosecue.core.domain.reminder.ReminderStage
import com.ip.dosecue.core.domain.reminder.ReminderTiming
import com.ip.dosecue.core.domain.schedule.DndHelper
import com.ip.dosecue.core.model.DoseStatus
import com.ip.dosecue.core.model.ScheduledDose
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/**
 * What happens when a reminder alarm fires. Kept free of Android types so the whole escalation
 * ladder (see [ReminderStage]) is covered by plain JVM unit tests; `DoseAlarmReceiver` only
 * parses the intent and delegates here.
 */
class ReminderAlarmHandler @Inject constructor(
    private val medicationRepository: MedicationRepository,
    private val doseLogRepository: DoseLogRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val alarmScheduler: AlarmScheduler,
    private val notifier: ReminderNotifier,
    private val time: TimeProvider,
) {

    suspend fun onAlarm(dose: ScheduledDose, stage: ReminderStage) {
        val medication = medicationRepository.getById(dose.medicationId)
        if (medication == null || !medication.isActive) return

        // Keep the chain alive *first*: each INITIAL alarm schedules the next occurrence, so
        // nothing below (quiet hours, an already-taken dose, a failure) can stop future reminders.
        if (stage == ReminderStage.INITIAL) {
            alarmScheduler.scheduleUpcoming(medication, dose.slot, after = dose.dateTime)
        }

        val log = doseLogRepository.getOrCreatePending(dose)
        if (log.status.isResolved) return

        val now = time.nowLocal()
        val preferences = userPreferencesRepository.userPreferences.first()

        if (stage == ReminderStage.FINAL) {
            doseLogRepository.updateStatus(log.id, DoseStatus.MISSED)
            notifier.showMissed(dose, medication)
            return
        }

        if (DndHelper.isInDndWindow(now.toLocalTime(), preferences)) {
            // Quiet hours: defer rather than drop, so the user still hears about the dose.
            val windowEnd = DndHelper.windowEnd(now, preferences)
            alarmScheduler.schedule(dose, ReminderStage.RETRY, at = time.toInstant(windowEnd))
            return
        }

        notifier.showReminder(dose, medication)

        val (nextStage, delay) = when (stage) {
            ReminderStage.INITIAL, ReminderStage.RETRY -> ReminderStage.FOLLOW_UP to ReminderTiming.FOLLOW_UP_DELAY
            ReminderStage.FOLLOW_UP -> ReminderStage.FINAL to ReminderTiming.FINAL_DELAY
            ReminderStage.FINAL -> error("handled above")
        }
        alarmScheduler.schedule(dose, nextStage, at = time.now().plus(delay))
    }
}
