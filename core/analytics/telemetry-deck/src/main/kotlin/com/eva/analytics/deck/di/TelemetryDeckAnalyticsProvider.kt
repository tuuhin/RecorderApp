package com.eva.analytics.deck.di

import android.content.Context
import com.eva.analytics.base.domain.AnalyticsInitManager
import com.eva.analytics.base.domain.AnalyticsProvider
import com.eva.analytics.deck.TelemetryDeckAnalyticsInitManager
import com.eva.analytics.deck.TelemetryDeckAnalyticsProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object TelemetryDeckAnalyticsProvider {

    @IntoSet
    @Provides
    @Singleton
    fun providesTelemetryDeckAnalytics(): AnalyticsProvider = TelemetryDeckAnalyticsProvider()

    @IntoSet
    @Provides
    @Singleton
    fun providesInitManager(@ApplicationContext context: Context): AnalyticsInitManager =
        TelemetryDeckAnalyticsInitManager(context)
}
