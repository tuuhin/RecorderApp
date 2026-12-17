package com.eva.notifications.di

import android.content.Context
import com.eva.notifications.data.NotificationChannelFactoryImpl
import com.eva.notifications.domain.NotificationChannelFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
class NotificationsModule {

    @Provides
    @Singleton
    fun providesNotificationManager(@ApplicationContext context: Context): NotificationChannelFactory =
        NotificationChannelFactoryImpl(context)
}
