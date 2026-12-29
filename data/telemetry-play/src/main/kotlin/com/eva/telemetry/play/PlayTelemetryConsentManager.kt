package com.eva.telemetry.play

import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.datastore.domain.repository.PreferencesSettingsRepo
import com.eva.monitoring.domain.MonitoringManager
import com.eva.telemetry.TelemetryConsent
import com.eva.telemetry.domain.TelemetryConsentManager
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

internal class PlayTelemetryConsentManager @Inject constructor(
    private val preferences: PreferencesSettingsRepo,
    private val analyticsManager: AnalyticsManager,
    private val monitoringManager: MonitoringManager,
) : TelemetryConsentManager {

    override val isTelemetryAvailable: Boolean = true

    override val consentFlow: Flow<TelemetryConsent> = preferences.telemetryConsentFlow

    override suspend fun setConsent(consent: TelemetryConsent) {
        preferences.updateTelemetryConsent(consent)
        applyConsent(consent)
    }

    override suspend fun applySavedConsent() {
        applyConsent(preferences.telemetryConsent())
    }

    private fun applyConsent(consent: TelemetryConsent) {
        val enabled = consent == TelemetryConsent.ENABLED
        analyticsManager.setCollectionEnabled(enabled)
        monitoringManager.setCollectionEnabled(enabled)
    }
}
