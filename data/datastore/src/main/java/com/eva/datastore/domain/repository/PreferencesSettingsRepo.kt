package com.eva.datastore.domain.repository

import com.eva.telemetry.TelemetryConsent
import kotlinx.coroutines.flow.Flow

interface PreferencesSettingsRepo {

	suspend fun canShowOnBoarding(): Boolean

	val canShowOnBoardingScreenFlow: Flow<Boolean>

	suspend fun updateCanShowOnBoarding(canShow: Boolean)

	val telemetryConsentFlow: Flow<TelemetryConsent>

	suspend fun telemetryConsent(): TelemetryConsent

	suspend fun updateTelemetryConsent(consent: TelemetryConsent)
}