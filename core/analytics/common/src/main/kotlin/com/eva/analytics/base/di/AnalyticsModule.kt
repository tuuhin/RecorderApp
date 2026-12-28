package com.eva.analytics.base.di

import com.eva.analytics.base.domain.AnalyticsInitManager
import com.eva.analytics.base.domain.AnalyticsProvider
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds

@Module
@InstallIn(SingletonComponent::class)
abstract class AnalyticsModule {

    @Multibinds
    abstract fun analyticsProviders(): Set<AnalyticsProvider>

    @Multibinds
    abstract fun analyticsInitManagers(): Set<AnalyticsInitManager>
}
