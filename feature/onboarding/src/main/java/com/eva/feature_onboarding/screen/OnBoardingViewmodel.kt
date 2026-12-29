package com.eva.feature_onboarding.screen

import androidx.lifecycle.viewModelScope
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.datastore.domain.repository.PreferencesSettingsRepo
import com.eva.designsystem.viewmodel.AppViewModel
import com.eva.designsystem.viewmodel.UIEvents
import com.eva.feature_onboarding.state.OnboardingConsentUiState
import com.eva.feature_onboarding.state.OnboardingEvent
import com.eva.feature_onboarding.state.OnboardingPermission
import com.eva.feature_onboarding.state.OnboardingUiState
import com.eva.telemetry.TelemetryConsent
import com.eva.telemetry.domain.TelemetryConsentManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
internal class OnBoardingViewmodel @Inject constructor(
    private val repository: PreferencesSettingsRepo,
    private val analyticsManager: AnalyticsManager,
    private val telemetryConsentManager: TelemetryConsentManager,
) : AppViewModel() {

    private var hasTrackedOnboardingStarted = false

    private val _uiState = MutableStateFlow<OnboardingUiState>(OnboardingUiState.UNKNOWN)
    val uiState = _uiState
        .onStart { observeOnboardingState() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(10_000L),
            initialValue = OnboardingUiState.UNKNOWN,
        )

    val telemetryState = telemetryConsentManager.consentFlow
        .map { consent ->
            OnboardingConsentUiState(
                isTelemetryAvailable = telemetryConsentManager.isTelemetryAvailable,
                isConsentEnabled = consent == TelemetryConsent.ENABLED,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = OnboardingConsentUiState(
                isTelemetryAvailable = telemetryConsentManager.isTelemetryAvailable,
                isConsentEnabled = false,
            ),
        )

    override val uiEvent: SharedFlow<UIEvents>
        field = MutableSharedFlow<UIEvents>()

    private fun observeOnboardingState() = repository.canShowOnBoardingScreenFlow
        .catch { uiEvent.tryEmit(UIEvents.ShowToast("Unable to load state")) }
        .onEach { canShow ->
            _uiState.update {
                if (canShow) OnboardingUiState.SHOW_ONBOARDING
                else OnboardingUiState.SHOW_CONTENT
            }
            if (canShow && !hasTrackedOnboardingStarted) {
                hasTrackedOnboardingStarted = true
                analyticsManager.track(AnalyticsEvent.OnboardingStarted)
            }
        }
        .launchIn(viewModelScope)

    fun onEvent(event: OnboardingEvent) = when (event) {
        is OnboardingEvent.OnStepViewed -> analyticsManager.track(
            event = AnalyticsEvent.OnboardingStepViewed,
            properties = mapOf(
                AnalyticsProperty.Index to event.page.index,
                AnalyticsProperty.Step to event.page.pageName,
            ),
        )

        OnboardingEvent.OnCompleted -> {
            analyticsManager.track(AnalyticsEvent.OnboardingCompleted)
            finishOnboarding()
        }

        OnboardingEvent.OnSkipped -> {
            analyticsManager.track(AnalyticsEvent.OnboardingSkipped)
            finishOnboarding()
        }

        is OnboardingEvent.OnPermissionRequested -> {
            event.permissions.forEach { permission ->
                val analyticsEvent = when (permission) {
                    OnboardingPermission.MICROPHONE -> AnalyticsEvent.MicrophonePermissionRequested
                    OnboardingPermission.NOTIFICATION -> AnalyticsEvent.NotificationPermissionRequested
                    OnboardingPermission.MEDIA_READ -> AnalyticsEvent.MediaReadPermissionRequested
                }
                analyticsManager.track(analyticsEvent)
            }
        }

        is OnboardingEvent.OnPermissionResult -> {
            val analyticsEvent = when (event.permission) {
                OnboardingPermission.MICROPHONE ->
                    if (event.isGranted) AnalyticsEvent.MicrophonePermissionGranted
                    else AnalyticsEvent.MicrophonePermissionDenied

                OnboardingPermission.NOTIFICATION ->
                    if (event.isGranted) AnalyticsEvent.NotificationPermissionGranted
                    else AnalyticsEvent.NotificationPermissionDenied

                OnboardingPermission.MEDIA_READ ->
                    if (event.isGranted) AnalyticsEvent.MediaReadPermissionGranted
                    else AnalyticsEvent.MediaReadPermissionDenied
            }
            analyticsManager.track(analyticsEvent)
        }

        is OnboardingEvent.OnConsentChanged -> viewModelScope.launch {
            if (!telemetryConsentManager.isTelemetryAvailable) return@launch
            val consent = if (event.accepted) TelemetryConsent.ENABLED else TelemetryConsent.DISABLED
            telemetryConsentManager.setConsent(consent)
        }
    }

    private fun finishOnboarding() = viewModelScope.launch {
        repository.updateCanShowOnBoarding(false)
    }
}
