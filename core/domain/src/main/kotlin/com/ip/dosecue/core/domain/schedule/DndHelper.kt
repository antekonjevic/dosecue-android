package com.ip.dosecue.core.domain.schedule

import com.ip.dosecue.core.model.UserPreferences
import java.time.LocalDateTime
import java.time.LocalTime

object DndHelper {

    /**
     * Returns true if the given time falls within the DND window.
     * Handles overnight windows (e.g., 22:00 - 07:00).
     */
    fun isInDndWindow(currentTime: LocalTime, preferences: UserPreferences): Boolean {
        val dndStart = LocalTime.of(preferences.dndStartHour, preferences.dndStartMinute)
        val dndEnd = LocalTime.of(preferences.dndEndHour, preferences.dndEndMinute)

        return if (dndStart.isBefore(dndEnd)) {
            // Same-day window (e.g., 13:00 - 15:00)
            !currentTime.isBefore(dndStart) && currentTime.isBefore(dndEnd)
        } else {
            // Overnight window (e.g., 22:00 - 07:00)
            !currentTime.isBefore(dndStart) || currentTime.isBefore(dndEnd)
        }
    }

    /**
     * The first moment after [now] at which the quiet-hours window ends. Reminders that fall
     * inside quiet hours are deferred to this time instead of being dropped.
     */
    fun windowEnd(now: LocalDateTime, preferences: UserPreferences): LocalDateTime {
        val dndEnd = LocalTime.of(preferences.dndEndHour, preferences.dndEndMinute)
        val endToday = now.toLocalDate().atTime(dndEnd)
        return if (endToday.isAfter(now)) endToday else endToday.plusDays(1)
    }
}
