package com.eva.telemetry.domain

import com.eva.telemetry.TelemetryConsent
import kotlinx.coroutines.flow.Flow

interface TelemetryConsentManager {
    val isTelemetryAvailable: Boolean
    val consentFlow: Flow<TelemetryConsent>
    suspend fun setConsent(consent: TelemetryConsent)
    suspend fun applySavedConsent()
}
