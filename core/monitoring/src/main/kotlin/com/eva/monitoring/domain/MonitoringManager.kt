package com.eva.monitoring.domain

interface MonitoringManager {

    val isCollectionEnabled: Boolean

    fun setCollectionEnabled(enabled: Boolean)
}
