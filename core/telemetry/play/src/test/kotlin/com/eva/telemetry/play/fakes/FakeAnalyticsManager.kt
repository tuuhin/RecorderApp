package com.eva.telemetry.play.fakes

import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsManager

class FakeAnalyticsManager : AnalyticsManager {

    override var isCollectionEnabled: Boolean = false
        private set

    override fun setCollectionEnabled(enabled: Boolean) {
        isCollectionEnabled = enabled
    }

    override fun track(event: AnalyticsEvent, properties: Map<AnalyticsProperty, Any>) = Unit
}
