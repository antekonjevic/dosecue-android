package com.ip.dosecue.core.testing.repository

import com.ip.dosecue.core.data.repository.UserPreferencesRepository
import com.ip.dosecue.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeUserPreferencesRepository(initial: UserPreferences = UserPreferences()) : UserPreferencesRepository {
    private val state = MutableStateFlow(initial)

    /** Current value, for assertions; also settable to simulate external changes. */
    var current: UserPreferences
        get() = state.value
        set(value) {
            state.value = value
        }

    override val userPreferences: Flow<UserPreferences> = state

    override suspend fun setSnoozeDuration(minutes: Int) = state.update { it.copy(snoozeDurationMinutes = minutes) }

    override suspend fun setDndWindow(startHour: Int, startMinute: Int, endHour: Int, endMinute: Int) = state.update {
        it.copy(dndStartHour = startHour, dndStartMinute = startMinute, dndEndHour = endHour, dndEndMinute = endMinute)
    }

    override suspend fun setOnboardingComplete() = state.update { it.copy(onboardingComplete = true) }
}
