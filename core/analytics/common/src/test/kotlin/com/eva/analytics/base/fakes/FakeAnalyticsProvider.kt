package com.eva.analytics.base.fakes

import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsParam
import com.eva.analytics.base.domain.AnalyticsProvider

class FakeAnalyticsProvider : AnalyticsProvider {
    val events = mutableListOf<AnalyticsParam>()

    override fun trackEvent(event: AnalyticsEvent, properties: Map<String, Any>) {
        events += AnalyticsParam(event, properties)
    }
}
