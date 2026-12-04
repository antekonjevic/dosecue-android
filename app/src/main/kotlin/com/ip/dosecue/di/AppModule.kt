package com.ip.dosecue.di

import com.ip.dosecue.BuildConfig
import com.ip.dosecue.core.common.AppInfo
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Bindings only the app module can provide, because they come from its build configuration. */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    fun provideAppInfo(): AppInfo = AppInfo(versionName = BuildConfig.VERSION_NAME)
}
