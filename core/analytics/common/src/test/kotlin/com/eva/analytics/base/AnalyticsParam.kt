package com.eva.analytics.base

data class AnalyticsParam(
    val event: AnalyticsEvent,
    val properties: Map<String, Any>,
)
