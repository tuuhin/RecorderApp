package com.eva.analytics.play.di

import android.content.Context
import com.eva.analytics.base.domain.AnalyticsInitManager
import com.eva.analytics.base.domain.AnalyticsProvider
import com.eva.analytics.play.PostHogAnalyticsInitManager
import com.eva.analytics.play.PostHogAnalyticsProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object PlayAnalyticsProvider {

    @IntoSet
    @Provides
    @Singleton
    fun providesPostHogAnalytics(): AnalyticsProvider = PostHogAnalyticsProvider()

    @IntoSet
    @Provides
    @Singleton
    fun providesInitManager(@ApplicationContext context: Context): AnalyticsInitManager =
        PostHogAnalyticsInitManager(context)
}
