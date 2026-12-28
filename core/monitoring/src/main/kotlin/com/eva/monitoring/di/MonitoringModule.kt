package com.eva.monitoring.di

import android.content.Context
import com.eva.monitoring.data.DefaultMonitoringManager
import com.eva.monitoring.data.MeasureMonitoringClient
import com.eva.monitoring.domain.MonitoringClient
import com.eva.monitoring.domain.MonitoringManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object MonitoringModule {

    @Provides
    @Singleton
    internal fun providesMonitoringClient(@ApplicationContext context: Context): MonitoringClient =
        MeasureMonitoringClient(context)

    @Provides
    @Singleton
    internal fun providesMonitoringManager(client: MonitoringClient): MonitoringManager =
        DefaultMonitoringManager(client)

}
