package com.eva.telemetry.play.di

import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.monitoring.domain.MonitoringManager
import com.eva.telemetry.domain.TelemetryConsentManager
import com.eva.telemetry.domain.TelemetryConsentRepo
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
        storage: TelemetryConsentRepo,
        analyticsManager: AnalyticsManager,
        monitoringManager: MonitoringManager,
    ): TelemetryConsentManager = PlayTelemetryConsentManager(
        repository = storage,
        analyticsManager = analyticsManager,
        monitoringManager = monitoringManager,
    )
}
