package com.eva.telemetry.play.fakes

import com.eva.telemetry.TelemetryConsent
import com.eva.telemetry.domain.TelemetryConsentRepo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeTelemetryRepoImpl : TelemetryConsentRepo {

    val consent = MutableStateFlow(TelemetryConsent.UNSET)

    override val consentFlow: Flow<TelemetryConsent> = consent

    override suspend fun readConsent(): TelemetryConsent = consent.value

    override suspend fun setConsent(consent: TelemetryConsent) {
        this.consent.value = consent
    }
}
