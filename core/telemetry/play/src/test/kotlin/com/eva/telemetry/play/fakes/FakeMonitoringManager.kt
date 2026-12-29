package com.eva.telemetry.play.fakes

import com.eva.monitoring.domain.MonitoringManager

class FakeMonitoringManager : MonitoringManager {

    override var isCollectionEnabled: Boolean = false
        private set

    override fun setCollectionEnabled(enabled: Boolean) {
        isCollectionEnabled = enabled
    }
}
