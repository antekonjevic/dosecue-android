package com.ip.dosecue.core.notifications.di

import com.ip.dosecue.core.domain.reminder.AlarmScheduler
import com.ip.dosecue.core.domain.reminder.ReminderNotifier
import com.ip.dosecue.core.notifications.alarm.AlarmSchedulerImpl
import com.ip.dosecue.core.notifications.notification.NotificationHelper
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class NotificationsModule {

    @Binds
    @Singleton
    abstract fun bindAlarmScheduler(impl: AlarmSchedulerImpl): AlarmScheduler

    @Binds
    abstract fun bindReminderNotifier(impl: NotificationHelper): ReminderNotifier
}
