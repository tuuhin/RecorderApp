package com.eva.analytics.base.data

import android.util.Log
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.domain.AnalyticsProvider

internal class LoggingAnalyticsProvider : AnalyticsProvider {

    override fun trackEvent(event: AnalyticsEvent, properties: Map<String, Any>) {
        Log.d(TAG, "LOGGING EVENT :${event.eventName} PROPERTIES: ${properties.map { (k, v) -> "$k : $v" }}")
    }

    companion object {
        private const val TAG = "LoggingAnalytics"
    }
}
