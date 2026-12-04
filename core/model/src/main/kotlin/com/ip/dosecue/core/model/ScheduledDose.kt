package com.ip.dosecue.core.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.Objects

/**
 * One concrete dose: medication [medicationId] due at local [dateTime].
 *
 * The time-of-day ([slot]) is what a medication's schedule is made of; the date makes it a
 * specific occurrence that can be logged, reminded about and acted on.
 */
data class ScheduledDose(val medicationId: Long, val dateTime: LocalDateTime) {
    val date: LocalDate get() = dateTime.toLocalDate()
    val slot: LocalTime get() = dateTime.toLocalTime()

    /**
     * Stable per dose, so every reminder for the same dose updates one notification instead of
     * stacking several, and taking/skipping can dismiss it.
     */
    val notificationId: Int get() = Objects.hash(medicationId, dateTime)
}
