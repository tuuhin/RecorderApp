package com.eva.telemetry.play

import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.monitoring.domain.MonitoringManager
import com.eva.telemetry.TelemetryConsent
import com.eva.telemetry.domain.TelemetryConsentManager
import com.eva.telemetry.domain.TelemetryConsentRepo
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

internal class PlayTelemetryConsentManager @Inject constructor(
    private val repository: TelemetryConsentRepo,
    private val analyticsManager: AnalyticsManager,
    private val monitoringManager: MonitoringManager,
) : TelemetryConsentManager {

    override val isTelemetryAvailable: Boolean = true

    override val consentFlow: Flow<TelemetryConsent> = repository.consentFlow

    override suspend fun setConsent(consent: TelemetryConsent) {
        repository.setConsent(consent)
        applyConsent(consent)
    }

    override suspend fun applySavedConsent() {
        val consent = repository.readConsent()
        applyConsent(consent)
    }

    private fun applyConsent(consent: TelemetryConsent) {
        val enabled = consent == TelemetryConsent.ENABLED
        analyticsManager.setCollectionEnabled(enabled)
        monitoringManager.setCollectionEnabled(enabled)
    }
}
