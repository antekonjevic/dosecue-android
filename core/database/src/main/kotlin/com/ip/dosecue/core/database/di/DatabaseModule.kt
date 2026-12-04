package com.ip.dosecue.core.database.di

import android.content.Context
import androidx.room.Room
import com.ip.dosecue.core.database.AppDatabase
import com.ip.dosecue.core.database.Migrations
import com.ip.dosecue.core.database.dao.DoseLogDao
import com.ip.dosecue.core.database.dao.MedicationDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    @Suppress("SpreadOperator") // runs once at startup; the array copy is irrelevant
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        // No fallbackToDestructiveMigration(): losing a user's medication history is never
        // acceptable. A missing migration should crash in development, not wipe data.
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME)
            .addMigrations(*Migrations.ALL)
            .build()

    @Provides
    fun provideMedicationDao(database: AppDatabase): MedicationDao = database.medicationDao()

    @Provides
    fun provideDoseLogDao(database: AppDatabase): DoseLogDao = database.doseLogDao()
}
