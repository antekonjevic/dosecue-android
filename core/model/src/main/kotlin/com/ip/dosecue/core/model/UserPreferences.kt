package com.ip.dosecue.core.model

/**
 * In-app settings. Sound, vibration and tone are deliberately absent: since Android 8 the
 * notification *channel* owns them, so the app links to the system channel settings instead.
 */
data class UserPreferences(
    val snoozeDurationMinutes: Int = 15,
    val dndStartHour: Int = 22,
    val dndStartMinute: Int = 0,
    val dndEndHour: Int = 7,
    val dndEndMinute: Int = 0,
    val onboardingComplete: Boolean = false,
)
