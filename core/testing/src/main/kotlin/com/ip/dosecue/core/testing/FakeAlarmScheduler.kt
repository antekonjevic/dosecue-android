package com.ip.dosecue.core.testing

import com.ip.dosecue.core.domain.reminder.AlarmScheduler
import com.ip.dosecue.core.domain.reminder.ReminderStage
import com.ip.dosecue.core.model.Medication
import com.ip.dosecue.core.model.ScheduledDose
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime

/** Records every scheduling call so tests can assert on *what* would be scheduled. */
class FakeAlarmScheduler : AlarmScheduler {

    data class Upcoming(val medicationId: Long, val slot: LocalTime, val after: LocalDateTime?)
    data class OneOff(val dose: ScheduledDose, val stage: ReminderStage, val at: Instant)

    val upcoming = mutableListOf<Upcoming>()
    val oneOffs = mutableListOf<OneOff>()
    val cancelledAll = mutableListOf<Pair<Long, Collection<LocalTime>>>()
    val cancelledFollowUps = mutableListOf<ScheduledDose>()
    var rescheduleAllCalls = 0
    var ensureAllScheduledCalls = 0

    override fun scheduleUpcoming(medication: Medication) {
        medication.times.forEach { upcoming += Upcoming(medication.id, it, after = null) }
    }

    override fun scheduleUpcoming(medication: Medication, slot: LocalTime, after: LocalDateTime) {
        upcoming += Upcoming(medication.id, slot, after)
    }

    override fun schedule(dose: ScheduledDose, stage: ReminderStage, at: Instant) {
        oneOffs += OneOff(dose, stage, at)
    }

    override fun cancelAll(medicationId: Long, slots: Collection<LocalTime>) {
        cancelledAll += medicationId to slots.toList()
    }

    override fun cancelFollowUps(dose: ScheduledDose) {
        cancelledFollowUps += dose
    }

    override suspend fun rescheduleAll() {
        rescheduleAllCalls++
    }

    override suspend fun ensureAllScheduled() {
        ensureAllScheduledCalls++
    }
}
