package com.ip.dosecue.core.data.repository

import com.ip.dosecue.core.datastore.UserPreferencesDataSource
import com.ip.dosecue.core.model.UserPreferences
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

internal class DataStoreUserPreferencesRepository @Inject constructor(private val dataSource: UserPreferencesDataSource) :
    UserPreferencesRepository {

    override val userPreferences: Flow<UserPreferences> = dataSource.userPreferences

    override suspend fun setSnoozeDuration(minutes: Int) = dataSource.setSnoozeDuration(minutes)

    override suspend fun setDndWindow(startHour: Int, startMinute: Int, endHour: Int, endMinute: Int) =
        dataSource.setDndWindow(startHour, startMinute, endHour, endMinute)

    override suspend fun setOnboardingComplete() = dataSource.setOnboardingComplete()
}
