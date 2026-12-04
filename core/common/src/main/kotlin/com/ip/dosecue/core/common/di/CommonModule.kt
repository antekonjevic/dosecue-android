package com.ip.dosecue.core.common.di

import com.ip.dosecue.core.common.coroutines.ApplicationScope
import com.ip.dosecue.core.common.coroutines.Dispatcher
import com.ip.dosecue.core.common.coroutines.DoseCueDispatchers.Default
import com.ip.dosecue.core.common.coroutines.DoseCueDispatchers.IO
import com.ip.dosecue.core.common.time.SystemTimeProvider
import com.ip.dosecue.core.common.time.TimeProvider
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@Module
@InstallIn(SingletonComponent::class)
abstract class CommonModule {

    @Binds
    abstract fun bindTimeProvider(impl: SystemTimeProvider): TimeProvider

    companion object {
        @Provides
        @Dispatcher(IO)
        fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

        @Provides
        @Dispatcher(Default)
        fun provideDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default

        @Provides
        @Singleton
        @ApplicationScope
        fun provideApplicationScope(@Dispatcher(Default) dispatcher: CoroutineDispatcher): CoroutineScope =
            // SupervisorJob: one failing child must not cancel unrelated app-wide work.
            CoroutineScope(SupervisorJob() + dispatcher)
    }
}
