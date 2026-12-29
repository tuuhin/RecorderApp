package com.eva.telemetry.plain.di

import com.eva.telemetry.domain.TelemetryConsentManager
import com.eva.telemetry.plain.PlainTelemetryConsentManager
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
    fun providesTelemetryConsentManager(): TelemetryConsentManager =
        PlainTelemetryConsentManager()
}
