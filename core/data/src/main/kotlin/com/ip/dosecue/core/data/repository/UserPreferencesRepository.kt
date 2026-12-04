package com.ip.dosecue.core.data.repository

import com.ip.dosecue.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface UserPreferencesRepository {
    val userPreferences: Flow<UserPreferences>

    suspend fun setSnoozeDuration(minutes: Int)

    suspend fun setDndWindow(startHour: Int, startMinute: Int, endHour: Int, endMinute: Int)

    suspend fun setOnboardingComplete()
}
