package com.eva.monitoring.domain

internal interface MonitoringClient {

    fun start(): Boolean

    fun stop()
}
