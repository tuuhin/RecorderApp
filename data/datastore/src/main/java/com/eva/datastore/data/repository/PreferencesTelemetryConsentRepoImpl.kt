package com.eva.datastore.data.repository

import com.eva.datastore.domain.repository.PreferencesSettingsRepo
import com.eva.telemetry.TelemetryConsent
import com.eva.telemetry.domain.TelemetryConsentRepo
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

internal class PreferencesTelemetryConsentRepoImpl(
    private val preferences: PreferencesSettingsRepo,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : TelemetryConsentRepo {

    override val consentFlow: Flow<TelemetryConsent>
        get() = preferences.telemetryConsentFlow

    override suspend fun readConsent(): TelemetryConsent = withContext(dispatcher) {
        preferences.telemetryConsent()
    }

    override suspend fun setConsent(consent: TelemetryConsent) {
        preferences.updateTelemetryConsent(consent)
    }
}
