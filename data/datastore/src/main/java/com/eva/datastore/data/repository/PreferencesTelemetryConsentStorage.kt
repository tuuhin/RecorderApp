package com.eva.datastore.data.repository

import com.eva.datastore.domain.repository.PreferencesSettingsRepo
import com.eva.telemetry.TelemetryConsent
import com.eva.telemetry.domain.TelemetryConsentStorage
import kotlinx.coroutines.flow.Flow

internal class PreferencesTelemetryConsentStorage(
	private val preferences: PreferencesSettingsRepo,
) : TelemetryConsentStorage {

	override val consentFlow: Flow<TelemetryConsent>
		get() = preferences.telemetryConsentFlow

	override suspend fun getConsent(): TelemetryConsent = preferences.telemetryConsent()

	override suspend fun setConsent(consent: TelemetryConsent) {
		preferences.updateTelemetryConsent(consent)
	}
}
