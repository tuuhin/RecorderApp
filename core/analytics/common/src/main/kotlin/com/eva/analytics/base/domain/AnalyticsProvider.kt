package com.eva.analytics.base.domain

import com.eva.analytics.base.AnalyticsEvent

interface AnalyticsProvider {

    fun trackEvent(event: AnalyticsEvent, properties: Map<String, Any> = emptyMap())
}
