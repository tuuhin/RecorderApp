package com.eva.monitoring.data

import android.util.Log
import com.eva.monitoring.domain.MonitoringClient
import com.eva.monitoring.domain.MonitoringManager
import java.util.concurrent.locks.ReentrantLock
import javax.inject.Inject
import kotlin.concurrent.withLock

internal class DefaultMonitoringManager @Inject constructor(
    private val client: MonitoringClient,
) : MonitoringManager {

    private val lock = ReentrantLock()
    private var started = false

    @Volatile
    override var isCollectionEnabled: Boolean = false
        private set

    override fun setCollectionEnabled(enabled: Boolean) = lock.withLock {
        if (!enabled) {
            if (!started && !isCollectionEnabled) return@withLock
            isCollectionEnabled = false
            try {
                client.stop()
                started = false
            } catch (e: Exception) {
                Log.e(TAG, "FAILED TO STOP MONITORING", e)
            }
            return@withLock
        }

        if (isCollectionEnabled) return@withLock
        try {
            if (!client.start()) {
                Log.w(TAG, "FAILED TO START MONITORING")
                return@withLock
            }
            started = true
            isCollectionEnabled = true
        } catch (e: Exception) {
            Log.e(TAG, "FAILED TO START MONITORING", e)
        }
    }


    companion object {
        private const val TAG = "DefaultMonitoringManager"
    }
}
