package com.eva.analytics.play

import android.content.Context
import android.util.Log
import com.eva.analytics.base.domain.AnalyticsInitManager
import com.eva.secrets.BuildConfig
import com.posthog.PersonProfiles
import com.posthog.PostHog
import com.posthog.android.PostHogAndroid
import com.posthog.android.PostHogAndroidConfig

internal class PostHogAnalyticsInitManager(
    private val context: Context,
) : AnalyticsInitManager {

    private var initialized = false

    override fun setup(): Boolean {
        if (BuildConfig.POST_HOG_API_KEY.isBlank()) {
            Log.w(TAG, "FAILED TO READ POST HOG API KEY")
            return false
        }
        if (initialized) {
            Log.d(TAG, "SETUP IS ALREADY READY")
            return true
        }

        PostHogAndroid.setup(context = context, config = createPostHogConfig())
        initialized = true
        return true
    }

    override fun turnOffDataCollection() {
        if (initialized) PostHog.optOut()
    }

    override fun turnOnDataCollection() {
        if (initialized) PostHog.optIn()
    }

    internal fun createPostHogConfig(): PostHogAndroidConfig = PostHogAndroidConfig(
        projectToken = BuildConfig.POST_HOG_API_KEY,
        host = BuildConfig.POST_HOG_API_HOST,
        captureApplicationLifecycleEvents = false,
        captureDeepLinks = false,
        captureScreenViews = false,
        capturePushNotificationSubscriptions = false,
        capturePushNotificationOpened = false,
    ).apply {
        optOut = true
        sessionReplay = false
        surveys = false
        preloadFeatureFlags = false
        sendFeatureFlagEvent = false
        setDefaultPersonProperties = false
        personProfiles = PersonProfiles.NEVER
        captureElementInteractions = false
        captureRageClicks = false
        captureDeadClicks = false
        errorTrackingConfig.autoCapture = false
        errorTrackingConfig.captureNativeCrashes = false
        errorTrackingConfig.captureLowMemoryKills = false
    }

    companion object {
        private const val TAG = "PostHogAnalyticsProvider"
    }
}

