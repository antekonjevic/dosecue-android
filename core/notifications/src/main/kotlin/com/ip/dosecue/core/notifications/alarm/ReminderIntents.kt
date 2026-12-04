package com.ip.dosecue.core.notifications.alarm

import com.ip.dosecue.core.domain.reminder.ReminderStage
import com.ip.dosecue.core.model.ScheduledDose
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeParseException

/**
 * The contract between the code that schedules alarms / builds notifications and the receivers
 * that handle them: intent actions, extras, and how an alarm is identified.
 */
object ReminderIntents {
    const val EXTRA_MEDICATION_ID = "com.ip.dosecue.extra.MEDICATION_ID"
    const val EXTRA_DOSE_DATE_TIME = "com.ip.dosecue.extra.DOSE_DATE_TIME"
    const val EXTRA_STAGE = "com.ip.dosecue.extra.STAGE"

    const val ACTION_DOSE_TAKEN = "com.ip.dosecue.action.DOSE_TAKEN"
    const val ACTION_DOSE_SKIPPED = "com.ip.dosecue.action.DOSE_SKIPPED"
    const val ACTION_DOSE_SNOOZED = "com.ip.dosecue.action.DOSE_SNOOZED"

    /**
     * Identity of a pending alarm, used as the alarm Intent's data URI.
     *
     * Android considers two PendingIntents the same when their Intents match on action, data,
     * component, etc. (`Intent.filterEquals`), *plus* the request code. Encoding the identity in the
     * data URI gives every (medication, time slot, stage) its own alarm without hand-rolled integer
     * request codes, which previously collided (e.g. a snooze overwrote the next day's reminder).
     *
     * There is at most one alarm per stage per slot: INITIAL always points at the *next*
     * occurrence, while RETRY/FOLLOW_UP/FINAL belong to the dose currently being reminded about.
     */
    fun alarmKey(medicationId: Long, slot: LocalTime, stage: ReminderStage): String = "dosecue://alarm/$medicationId/$slot/${stage.name}"

    /** Parses alarm extras, returning null for malformed input instead of crashing a receiver. */
    fun parseAlarm(medicationId: Long, doseDateTime: String?, stage: String?): Pair<ScheduledDose, ReminderStage>? {
        if (medicationId <= 0 || doseDateTime == null || stage == null) return null
        val dateTime = try {
            LocalDateTime.parse(doseDateTime)
        } catch (_: DateTimeParseException) {
            return null
        }
        val parsedStage = ReminderStage.entries.firstOrNull { it.name == stage } ?: return null
        return ScheduledDose(medicationId, dateTime) to parsedStage
    }
}
