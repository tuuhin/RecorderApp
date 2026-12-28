package com.eva.analytics.base.domain

import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty

interface AnalyticsManager {

    val isCollectionEnabled: Boolean

    fun setCollectionEnabled(enabled: Boolean)

    fun track(event: AnalyticsEvent, properties: Map<AnalyticsProperty, Any> = emptyMap())
}
