package com.eva.feature_onboarding.state

internal enum class OnboardingPage(val index: Int, val pageName: String) {
    WELCOME(0, "welcome_page"),
    FEATURES(1, "features_page"),
    SMART_FEATURES(2, "smart_feature_page"),
    PERMISSIONS(3, "permissions_page"),
    CONSENT(4, "consent_page");

    companion object {
        val count: Int
            get() = entries.size

        fun fromIndex(index: Int): OnboardingPage = entries[index]
    }

    fun next(): OnboardingPage? = entries.getOrNull(index + 1)

    fun previous(): OnboardingPage? = entries.getOrNull(index - 1)
}
