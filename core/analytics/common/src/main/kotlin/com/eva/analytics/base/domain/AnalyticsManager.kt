package com.eva.analytics.base.domain

import com.eva.analytics.base.AnalyticsEvent

interface AnalyticsManager {

    val isCollectionEnabled: Boolean

    fun setCollectionEnabled(enabled: Boolean)

    fun track(event: AnalyticsEvent, properties: Map<String, Any> = emptyMap())
}
