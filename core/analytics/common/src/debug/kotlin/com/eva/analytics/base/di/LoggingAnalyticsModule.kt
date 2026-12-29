package com.eva.analytics.base.di

import com.eva.analytics.base.data.DebugAnalyticsInitManager
import com.eva.analytics.base.data.LoggingAnalyticsProvider
import com.eva.analytics.base.domain.AnalyticsInitManager
import com.eva.analytics.base.domain.AnalyticsProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object LoggingAnalyticsModule {

    @IntoSet
    @Provides
    @Singleton
    fun providesLoggingAnalyticsProvider(): AnalyticsProvider = LoggingAnalyticsProvider()

    @IntoSet
    @Provides
    @Singleton
    fun providesDebugAnalyticsInitManager(): AnalyticsInitManager = DebugAnalyticsInitManager()
}
