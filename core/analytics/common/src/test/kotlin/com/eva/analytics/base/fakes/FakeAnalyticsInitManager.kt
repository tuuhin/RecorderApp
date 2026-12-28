package com.eva.analytics.base.fakes

import com.eva.analytics.base.domain.AnalyticsInitManager

class FakeAnalyticsInitManager(private val setupResult: Boolean = true) : AnalyticsInitManager {

    var setupCalls = 0
    var turnOnCalls = 0
    var turnOffCalls = 0

    override fun setup(): Boolean {
        setupCalls++
        return setupResult
    }

    override fun turnOffDataCollection() {
        turnOffCalls++
    }

    override fun turnOnDataCollection() {
        turnOnCalls++
    }
}
