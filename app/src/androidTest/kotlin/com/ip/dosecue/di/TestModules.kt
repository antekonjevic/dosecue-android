package com.ip.dosecue.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import com.ip.dosecue.core.common.coroutines.ApplicationScope
import com.ip.dosecue.core.common.coroutines.Dispatcher
import com.ip.dosecue.core.common.coroutines.DoseCueDispatchers
import com.ip.dosecue.core.common.di.CommonModule
import com.ip.dosecue.core.common.time.TimeProvider
import com.ip.dosecue.core.database.AppDatabase
import com.ip.dosecue.core.database.dao.DoseLogDao
import com.ip.dosecue.core.database.dao.MedicationDao
import com.ip.dosecue.core.database.di.DatabaseModule
import com.ip.dosecue.core.datastore.di.DataStoreModule
import com.ip.dosecue.core.domain.reminder.AlarmScheduler
import com.ip.dosecue.core.domain.reminder.ReminderNotifier
import com.ip.dosecue.core.notifications.di.NotificationsModule
import com.ip.dosecue.core.testing.FakeAlarmScheduler
import com.ip.dosecue.core.testing.FakeReminderNotifier
import com.ip.dosecue.core.testing.FakeTimeProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import java.io.File
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/*
 * Hilt replaces these production modules in every instrumented test of :app. Each test gets a
 * fresh Hilt component, so these give every test a clean, deterministic world.
 */

/** A fixed clock (12:00), so which doses are "due" doesn't depend on when the test runs. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [CommonModule::class])
object TestCommonModule {
    @Provides
    @Singleton
    fun provideTimeProvider(): TimeProvider = FakeTimeProvider(start = LocalDateTime.of(2026, 3, 10, 12, 0))

    @Provides
    @Dispatcher(DoseCueDispatchers.IO)
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @Dispatcher(DoseCueDispatchers.Default)
    fun provideDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}

/** In-memory database: nothing written to disk, nothing left over between tests. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DatabaseModule::class])
object TestDatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()

    @Provides
    fun provideMedicationDao(database: AppDatabase): MedicationDao = database.medicationDao()

    @Provides
    fun provideDoseLogDao(database: AppDatabase): DoseLogDao = database.doseLogDao()
}

/** A brand-new preferences file per test, so every test starts at onboarding. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DataStoreModule::class])
object TestDataStoreModule {
    @Provides
    @Singleton
    fun providePreferencesDataStore(@ApplicationContext context: Context): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        produceFile = { File(context.cacheDir, "test-${UUID.randomUUID()}.preferences_pb") },
    )
}

/** No real alarms or notifications on the test device. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [NotificationsModule::class])
object TestNotificationsModule {
    @Provides
    @Singleton
    fun provideAlarmScheduler(): AlarmScheduler = FakeAlarmScheduler()

    @Provides
    @Singleton
    fun provideReminderNotifier(): ReminderNotifier = FakeReminderNotifier()
}
