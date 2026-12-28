package com.eva.analytics.play

import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.domain.AnalyticsProvider
import com.posthog.PostHog

internal class PostHogAnalyticsProvider : AnalyticsProvider {

    override fun trackEvent(event: AnalyticsEvent, properties: Map<String, Any>) =
        PostHog.capture(event = event.eventName, properties = properties)
}
