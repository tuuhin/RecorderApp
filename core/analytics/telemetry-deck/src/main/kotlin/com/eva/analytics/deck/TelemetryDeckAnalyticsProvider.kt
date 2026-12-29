package com.eva.analytics.deck

import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.domain.AnalyticsProvider
import com.telemetrydeck.sdk.TelemetryDeck

internal class TelemetryDeckAnalyticsProvider : AnalyticsProvider {

    override fun trackEvent(event: AnalyticsEvent, properties: Map<String, Any>) =
        TelemetryDeck.signal(signalName = event.eventName, params = properties)
}
