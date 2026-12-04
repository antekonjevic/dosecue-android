package com.ip.dosecue.core.domain

import com.ip.dosecue.core.common.time.TimeProvider
import com.ip.dosecue.core.data.repository.DoseLogRepository
import com.ip.dosecue.core.data.repository.UserPreferencesRepository
import com.ip.dosecue.core.domain.reminder.AlarmScheduler
import com.ip.dosecue.core.domain.reminder.ReminderNotifier
import com.ip.dosecue.core.domain.reminder.ReminderStage
import com.ip.dosecue.core.model.DoseStatus
import com.ip.dosecue.core.model.ScheduledDose
import java.time.Duration
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/**
 * The user's responses to a dose: take, skip, snooze.
 *
 * The notification buttons, the dashboard and the dose screen all call this one class, so the
 * three entry points can't drift apart (they previously each updated status and cancelled alarms
 * slightly differently).
 */
class DoseActions @Inject constructor(
    private val doseLogRepository: DoseLogRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val alarmScheduler: AlarmScheduler,
    private val notifier: ReminderNotifier,
    private val time: TimeProvider,
) {

    suspend fun markTaken(dose: ScheduledDose) = resolve(dose, DoseStatus.TAKEN)

    suspend fun skip(dose: ScheduledDose) = resolve(dose, DoseStatus.SKIPPED)

    suspend fun snooze(dose: ScheduledDose) {
        val log = doseLogRepository.getOrCreatePending(dose)
        doseLogRepository.updateStatus(log.id, DoseStatus.SNOOZED)
        notifier.cancel(dose)
        // Without this, the pending FOLLOW_UP would still fire during the snooze.
        alarmScheduler.cancelFollowUps(dose)

        val snoozeMinutes = userPreferencesRepository.userPreferences.first().snoozeDurationMinutes
        val retryAt = time.now().plus(Duration.ofMinutes(snoozeMinutes.toLong()))
        alarmScheduler.schedule(dose, ReminderStage.RETRY, at = retryAt)
    }

    private suspend fun resolve(dose: ScheduledDose, status: DoseStatus) {
        val log = doseLogRepository.getOrCreatePending(dose)
        doseLogRepository.updateStatus(log.id, status)
        alarmScheduler.cancelFollowUps(dose)
        notifier.cancel(dose)
    }
}
