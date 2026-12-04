package com.ip.dosecue.core.domain.reminder

import com.ip.dosecue.core.model.Medication
import com.ip.dosecue.core.model.ScheduledDose
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Schedules reminder alarms. The Android implementation wraps [android.app.AlarmManager];
 * tests use a recording fake, so the reminder *logic* never needs a device.
 */
interface AlarmScheduler {

    /** Schedules (replacing any existing) INITIAL reminder for the next dose of every slot. */
    fun scheduleUpcoming(medication: Medication)

    /** Schedules the INITIAL reminder for the first dose at [slot] strictly after [after]. */
    fun scheduleUpcoming(medication: Medication, slot: LocalTime, after: LocalDateTime)

    /** Schedules a one-off [stage] alarm for an already-known [dose] at [at]. */
    fun schedule(dose: ScheduledDose, stage: ReminderStage, at: Instant)

    /** Cancels every alarm, at every stage, for the given slots (medication deleted or edited). */
    fun cancelAll(medicationId: Long, slots: Collection<LocalTime>)

    /** Cancels the outstanding RETRY / FOLLOW_UP / FINAL alarms once a dose is dealt with. */
    fun cancelFollowUps(dose: ScheduledDose)

    /**
     * Re-schedules every active medication from scratch. Use when existing alarms are gone or
     * wrong: after a reboot, a time or timezone change, or when exact-alarm access changes.
     */
    suspend fun rescheduleAll()

    /**
     * Schedules only the slots that have no pending INITIAL alarm. Cheap and safe to run on every
     * app start: it repairs alarms lost to a force-stop or a backup restore without re-firing
     * reminders that are already scheduled.
     */
    suspend fun ensureAllScheduled()
}
