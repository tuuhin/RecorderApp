package com.eva.analytics.base.data

import com.eva.analytics.base.domain.AnalyticsInitManager

internal class DebugAnalyticsInitManager : AnalyticsInitManager {

    override fun setup(): Boolean = true

    override fun turnOffDataCollection() = Unit

    override fun turnOnDataCollection() = Unit
}
