package com.eva.telemetry.play

import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.monitoring.domain.MonitoringManager
import com.eva.telemetry.TelemetryConsent
import com.eva.telemetry.domain.TelemetryConsentManager
import com.eva.telemetry.domain.TelemetryConsentStorage
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

internal class PlayTelemetryConsentManager @Inject constructor(
    private val storage: TelemetryConsentStorage,
    private val analyticsManager: AnalyticsManager,
    private val monitoringManager: MonitoringManager,
) : TelemetryConsentManager {

    override val isTelemetryAvailable: Boolean = true

    override val consentFlow: Flow<TelemetryConsent> = storage.consentFlow

    override suspend fun setConsent(consent: TelemetryConsent) {
        storage.setConsent(consent)
        applyConsent(consent)
    }

    override suspend fun applySavedConsent() {
        applyConsent(storage.getConsent())
    }

    private fun applyConsent(consent: TelemetryConsent) {
        val enabled = consent == TelemetryConsent.ENABLED
        analyticsManager.setCollectionEnabled(enabled)
        monitoringManager.setCollectionEnabled(enabled)
    }
}
