package com.eva.analytics.base.domain

interface AnalyticsInitManager {

    fun setup(): Boolean

    fun turnOffDataCollection()

    fun turnOnDataCollection()
}
