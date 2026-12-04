package com.ip.dosecue.feature.settings

import com.ip.dosecue.core.model.UserPreferences

data class SettingsUiState(
    val isLoading: Boolean = true,
    val preferences: UserPreferences = UserPreferences(),
    val showClearHistoryDialog: Boolean = false,
    val isExporting: Boolean = false,
    /** The device's zone. Reminders follow it automatically; changing it is a system setting. */
    val timezoneId: String = "",
    val appVersion: String = "",
    /** One-off feedback for a snackbar; cleared via [SettingsViewModel.onMessageShown]. */
    val message: SettingsMessage? = null,
)

enum class SettingsMessage { HISTORY_CLEARED, EXPORT_FAILED }

/** Snooze lengths offered in settings. */
val SNOOZE_OPTIONS_MINUTES = listOf(15, 30, 60)
