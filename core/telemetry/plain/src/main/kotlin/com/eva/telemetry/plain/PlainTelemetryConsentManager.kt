package com.eva.telemetry.plain

import com.eva.telemetry.TelemetryConsent
import com.eva.telemetry.domain.TelemetryConsentManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

internal class PlainTelemetryConsentManager : TelemetryConsentManager {

    override val isTelemetryAvailable: Boolean = false

    override val consentFlow: Flow<TelemetryConsent> = flowOf(TelemetryConsent.UNSET)

    override suspend fun setConsent(consent: TelemetryConsent) = Unit

    override suspend fun applySavedConsent() = Unit
}
