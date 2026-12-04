package com.ip.dosecue.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.ip.dosecue.core.model.UserPreferences
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Reads and writes [UserPreferences] in a Preferences DataStore. */
class UserPreferencesDataSource @Inject constructor(private val dataStore: DataStore<Preferences>) {
    private val defaults = UserPreferences()

    val userPreferences: Flow<UserPreferences> = dataStore.data.map { prefs ->
        UserPreferences(
            snoozeDurationMinutes = prefs[PreferenceKeys.SNOOZE_DURATION_MINUTES] ?: defaults.snoozeDurationMinutes,
            dndStartHour = prefs[PreferenceKeys.DND_START_HOUR] ?: defaults.dndStartHour,
            dndStartMinute = prefs[PreferenceKeys.DND_START_MINUTE] ?: defaults.dndStartMinute,
            dndEndHour = prefs[PreferenceKeys.DND_END_HOUR] ?: defaults.dndEndHour,
            dndEndMinute = prefs[PreferenceKeys.DND_END_MINUTE] ?: defaults.dndEndMinute,
            onboardingComplete = prefs[PreferenceKeys.ONBOARDING_COMPLETE] ?: defaults.onboardingComplete,
        )
    }

    suspend fun setSnoozeDuration(minutes: Int) = edit { it[PreferenceKeys.SNOOZE_DURATION_MINUTES] = minutes }

    suspend fun setDndWindow(startHour: Int, startMinute: Int, endHour: Int, endMinute: Int) = edit {
        it[PreferenceKeys.DND_START_HOUR] = startHour
        it[PreferenceKeys.DND_START_MINUTE] = startMinute
        it[PreferenceKeys.DND_END_HOUR] = endHour
        it[PreferenceKeys.DND_END_MINUTE] = endMinute
    }

    suspend fun setOnboardingComplete() = edit { it[PreferenceKeys.ONBOARDING_COMPLETE] = true }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        dataStore.edit(block)
    }
}
