package com.eva.analytics.base.data

import android.util.Log
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsInitManager
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.analytics.base.domain.AnalyticsProvider
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

internal class DefaultAnalyticsManager(
    private val initManagers: Set<AnalyticsInitManager>,
    private val providers: Set<AnalyticsProvider>,
) : AnalyticsManager {

    private val _lock = ReentrantLock()
    private var initialized = false

    @Volatile
    override var isCollectionEnabled: Boolean = false
        private set

    override fun track(event: AnalyticsEvent, properties: Map<AnalyticsProperty, Any>) {
        if (!isCollectionEnabled) {
            Log.w(TAG, "COLLECTION IS DISABLED")
            return
        }
        val stringProperties = properties.mapKeys { (property, _) -> property.propertyName }
        for (provider in providers) {
            try {
                provider.trackEvent(event, stringProperties)
            } catch (e: Exception) {
                Log.e(TAG, "FAILED TO TRACK ANALYTICS EVENT", e)
            }
        }
    }

    override fun setCollectionEnabled(enabled: Boolean) {
        _lock.withLock {
            if (!enabled) {
                isCollectionEnabled = false
                if (initialized) {
                    Log.d(TAG, "COLLECTION IS DISABLED TURNING ALL COLLECTORS OFF")
                    initManagers.forEach(::turnOffSafely)
                }
                return
            }

            if (isCollectionEnabled) return

            if (!initialized) {
                if (initManagers.isEmpty() || initManagers.any { !setupSafely(it) }) return
                initialized = true
            }

            if (initManagers.any { !turnOnSafely(it) }) return
            isCollectionEnabled = true
        }
    }

    private fun setupSafely(manager: AnalyticsInitManager): Boolean = try {
        manager.setup()
    } catch (e: Exception) {
        Log.e(TAG, "FAILED TO SETUP ANALYTICS MANAGER", e)
        false
    }

    private fun turnOnSafely(manager: AnalyticsInitManager): Boolean = try {
        manager.turnOnDataCollection()
        true
    } catch (e: Exception) {
        Log.e(TAG, "FAILED TO TURN ON DATA COLLECTOR", e)
        false
    }

    private fun turnOffSafely(manager: AnalyticsInitManager) {
        try {
            manager.turnOffDataCollection()
        } catch (e: Exception) {
            Log.e(TAG, "FAILED TO TURN OFF DATA COLLECTOR", e)
        }
    }

    companion object {
        private const val TAG = "DefaultAnalyticsManager"
    }
}
