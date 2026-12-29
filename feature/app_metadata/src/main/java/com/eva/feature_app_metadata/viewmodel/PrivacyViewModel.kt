package com.eva.feature_app_metadata.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eva.telemetry.TelemetryConsent
import com.eva.telemetry.domain.TelemetryConsentManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal data class PrivacyUiState(
    val isTelemetryAvailable: Boolean = false,
    val isTelemetryEnabled: Boolean = false,
)

@HiltViewModel
internal class PrivacyViewModel @Inject constructor(
    private val telemetryConsentManager: TelemetryConsentManager,
) : ViewModel() {
    val uiState: StateFlow<PrivacyUiState> = telemetryConsentManager.consentFlow
        .map { consent ->
            PrivacyUiState(
                isTelemetryAvailable = telemetryConsentManager.isTelemetryAvailable,
                isTelemetryEnabled = consent == TelemetryConsent.ENABLED,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PrivacyUiState(
                isTelemetryAvailable = telemetryConsentManager.isTelemetryAvailable,
                isTelemetryEnabled = false,
            ),
        )

    fun onTelemetryConsentChanged(enabled: Boolean) {
        viewModelScope.launch {
            if (!telemetryConsentManager.isTelemetryAvailable) return@launch
            telemetryConsentManager.setConsent(
                if (enabled) TelemetryConsent.ENABLED else TelemetryConsent.DISABLED,
            )
        }
    }
}
