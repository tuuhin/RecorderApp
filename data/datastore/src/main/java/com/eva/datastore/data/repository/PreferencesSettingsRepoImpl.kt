package com.eva.datastore.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.eva.datastore.data.DataStoreConstants
import com.eva.datastore.domain.repository.PreferencesSettingsRepo
import com.eva.telemetry.TelemetryConsent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal class PreferencesSettingsRepoImpl(
	private val preferences: DataStore<Preferences>
) : PreferencesSettingsRepo {

	private val _preferences = booleanPreferencesKey(DataStoreConstants.SHOW_ON_BOARDING_SCREEN)

	private val _telemetryConsent = stringPreferencesKey(DataStoreConstants.TELEMETRY_CONSENT)

	override suspend fun canShowOnBoarding(): Boolean {
		return withContext(Dispatchers.IO) { canShowOnBoardingScreenFlow.first() }
	}

	override val canShowOnBoardingScreenFlow: Flow<Boolean>
		get() = preferences.data.map { prefs -> prefs[_preferences] ?: true }

	override suspend fun updateCanShowOnBoarding(canShow: Boolean) {
		preferences.edit { prefs -> prefs[_preferences] = canShow }
	}

	override suspend fun telemetryConsent(): TelemetryConsent {
		return withContext(Dispatchers.IO) { telemetryConsentFlow.first() }
	}

	override val telemetryConsentFlow: Flow<TelemetryConsent>
		get() = preferences.data.map { prefs ->
			val value = prefs[_telemetryConsent]
			TelemetryConsent.entries.firstOrNull { it.name == value } ?: TelemetryConsent.UNSET
		}

	override suspend fun updateTelemetryConsent(consent: TelemetryConsent) {
		preferences.edit { prefs -> prefs[_telemetryConsent] = consent.name }
	}
}
