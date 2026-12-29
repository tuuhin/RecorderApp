package com.eva.telemetry.play.di

import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.datastore.domain.repository.PreferencesSettingsRepo
import com.eva.monitoring.domain.MonitoringManager
import com.eva.telemetry.domain.TelemetryConsentManager
import com.eva.telemetry.play.PlayTelemetryConsentManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object TelemetryModule {

    @Provides
    @Singleton
    fun providesTelemetryConsentManager(
        preferences: PreferencesSettingsRepo,
        analyticsManager: AnalyticsManager,
        monitoringManager: MonitoringManager,
    ): TelemetryConsentManager = PlayTelemetryConsentManager(
        preferences = preferences,
        analyticsManager = analyticsManager,
        monitoringManager = monitoringManager,
    )
}
