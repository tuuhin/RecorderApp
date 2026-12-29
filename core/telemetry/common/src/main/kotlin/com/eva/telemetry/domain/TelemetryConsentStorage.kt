package com.eva.telemetry.domain

import com.eva.telemetry.TelemetryConsent
import kotlinx.coroutines.flow.Flow

interface TelemetryConsentStorage {

    val consentFlow: Flow<TelemetryConsent>

    suspend fun getConsent(): TelemetryConsent

    suspend fun setConsent(consent: TelemetryConsent)
}
