package com.eva.feature_onboarding.state

internal sealed interface OnboardingEvent {
    data class OnStepViewed(val page: OnboardingPage) : OnboardingEvent
    data object OnCompleted : OnboardingEvent
    data object OnSkipped : OnboardingEvent
    data class OnPermissionRequested(val permissions: Set<OnboardingPermission>) : OnboardingEvent
    data class OnPermissionResult(val permission: OnboardingPermission, val isGranted: Boolean) : OnboardingEvent
    data class OnConsentChanged(val accepted: Boolean) : OnboardingEvent
}
