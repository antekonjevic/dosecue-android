package com.ip.dosecue.core.domain.schedule

import com.ip.dosecue.core.model.Frequency
import com.ip.dosecue.core.model.Medication
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

object DoseScheduleCalculator {

    /** How far ahead to search; covers every supported frequency (the sparsest is weekly). */
    private const val LOOKAHEAD_DAYS = 31L

    /**
     * Returns the first dose of [medication] at time-of-day [slot] that is strictly after [after],
     * or null if the medication ends before then.
     *
     * "Strictly after" matters: when a dose's reminder fires, the caller passes that dose's own
     * date-time to get the *following* occurrence. "At or after" would return the same dose again
     * and re-schedule it in a loop.
     *
     * Pure function: it takes the reference time as a parameter instead of reading the clock.
     */
    fun nextOccurrence(medication: Medication, slot: LocalTime, after: LocalDateTime): LocalDateTime? {
        for (dayOffset in 0L..LOOKAHEAD_DAYS) {
            val candidateDate = after.toLocalDate().plusDays(dayOffset)
            if (medication.endDate != null && candidateDate.isAfter(medication.endDate)) return null
            if (!isDateApplicable(medication, candidateDate)) continue

            val candidate = LocalDateTime.of(candidateDate, slot)
            if (candidate.isAfter(after)) return candidate
        }
        return null
    }

    /**
     * Returns true if the given date is a valid dose day for this medication.
     */
    fun isDateApplicable(medication: Medication, date: LocalDate): Boolean {
        if (date.isBefore(medication.startDate)) return false

        return when (medication.frequency) {
            Frequency.DAILY, Frequency.TWICE_DAILY -> true

            Frequency.EVERY_OTHER_DAY -> {
                val daysBetween = ChronoUnit.DAYS.between(medication.startDate, date)
                daysBetween % 2 == 0L
            }

            Frequency.WEEKLY -> {
                medication.daysOfWeek.contains(date.dayOfWeek)
            }

            Frequency.CUSTOM -> {
                medication.daysOfWeek.isEmpty() || medication.daysOfWeek.contains(date.dayOfWeek)
            }
        }
    }

    /**
     * Returns all dose times for a specific date.
     * Empty list if the date is not applicable.
     */
    fun getDoseTimesForDate(medication: Medication, date: LocalDate): List<LocalTime> {
        if (!isDateApplicable(medication, date)) return emptyList()
        if (medication.endDate != null && date.isAfter(medication.endDate)) return emptyList()
        return medication.times
    }
}
