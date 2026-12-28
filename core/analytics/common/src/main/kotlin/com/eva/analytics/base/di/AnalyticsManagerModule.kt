package com.eva.analytics.base.di

import com.eva.analytics.base.data.DefaultAnalyticsManager
import com.eva.analytics.base.domain.AnalyticsInitManager
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.analytics.base.domain.AnalyticsProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AnalyticsManagerModule {

    @Provides
    @Singleton
    fun providesAnalyticsManager(
        initManagers: Set<@JvmSuppressWildcards AnalyticsInitManager>,
        providers: Set<@JvmSuppressWildcards AnalyticsProvider>,
    ): AnalyticsManager = DefaultAnalyticsManager(initManagers, providers)
}
