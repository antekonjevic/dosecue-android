package com.ip.dosecue.core.data.di

import com.ip.dosecue.core.data.repository.DataStoreUserPreferencesRepository
import com.ip.dosecue.core.data.repository.DoseLogRepository
import com.ip.dosecue.core.data.repository.MedicationRepository
import com.ip.dosecue.core.data.repository.RoomDoseLogRepository
import com.ip.dosecue.core.data.repository.RoomMedicationRepository
import com.ip.dosecue.core.data.repository.UserPreferencesRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Binds the repository interfaces other modules see to their implementations here. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class DataModule {

    @Binds
    abstract fun bindMedicationRepository(impl: RoomMedicationRepository): MedicationRepository

    @Binds
    abstract fun bindDoseLogRepository(impl: RoomDoseLogRepository): DoseLogRepository

    @Binds
    abstract fun bindUserPreferencesRepository(impl: DataStoreUserPreferencesRepository): UserPreferencesRepository
}
