package com.eva.telemetry.play

import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.monitoring.domain.MonitoringManager
import com.eva.telemetry.TelemetryConsent
import com.eva.telemetry.domain.TelemetryConsentStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlayTelemetryConsentManagerTest {

    private val storage = FakeTelemetryConsentStorage()
    private val analytics = FakeAnalyticsManager()
    private val monitoring = FakeMonitoringManager()
    private val manager = PlayTelemetryConsentManager(storage, analytics, monitoring)

    @Test
    fun telemetry_is_available() {
        assertTrue(manager.isTelemetryAvailable)
    }

    @Test
    fun consent_flow_reflects_persisted_consent() = runTest {
        storage.setConsent(TelemetryConsent.ENABLED)
        assertEquals(TelemetryConsent.ENABLED, manager.consentFlow.first())
    }

    @Test
    fun enabling_consent_persists_and_enables_collection() = runTest {
        manager.setConsent(TelemetryConsent.ENABLED)

        assertEquals(TelemetryConsent.ENABLED, storage.consent.value)
        assertTrue(analytics.isCollectionEnabled)
        assertTrue(monitoring.isCollectionEnabled)
    }

    @Test
    fun disabling_consent_persists_and_disables_collection() = runTest {
        analytics.setCollectionEnabled(true)
        monitoring.setCollectionEnabled(true)

        manager.setConsent(TelemetryConsent.DISABLED)

        assertEquals(TelemetryConsent.DISABLED, storage.consent.value)
        assertFalse(analytics.isCollectionEnabled)
        assertFalse(monitoring.isCollectionEnabled)
    }

    @Test
    fun applying_saved_enabled_consent_enables_collection() = runTest {
        storage.setConsent(TelemetryConsent.ENABLED)

        manager.applySavedConsent()

        assertTrue(analytics.isCollectionEnabled)
        assertTrue(monitoring.isCollectionEnabled)
    }

    @Test
    fun applying_unset_or_disabled_consent_keeps_collection_disabled() = runTest {
        manager.applySavedConsent()

        assertFalse(analytics.isCollectionEnabled)
        assertFalse(monitoring.isCollectionEnabled)

        storage.setConsent(TelemetryConsent.DISABLED)
        analytics.setCollectionEnabled(true)
        monitoring.setCollectionEnabled(true)

        manager.applySavedConsent()

        assertFalse(analytics.isCollectionEnabled)
        assertFalse(monitoring.isCollectionEnabled)
    }
}

private class FakeTelemetryConsentStorage : TelemetryConsentStorage {

    val consent = MutableStateFlow(TelemetryConsent.UNSET)

    override val consentFlow: Flow<TelemetryConsent> = consent

    override suspend fun getConsent(): TelemetryConsent = consent.value

    override suspend fun setConsent(consent: TelemetryConsent) {
        this.consent.value = consent
    }
}

private class FakeAnalyticsManager : AnalyticsManager {

    override var isCollectionEnabled: Boolean = false
        private set

    override fun setCollectionEnabled(enabled: Boolean) {
        isCollectionEnabled = enabled
    }

    override fun track(event: AnalyticsEvent, properties: Map<AnalyticsProperty, Any>) = Unit
}

private class FakeMonitoringManager : MonitoringManager {

    override var isCollectionEnabled: Boolean = false
        private set

    override fun setCollectionEnabled(enabled: Boolean) {
        isCollectionEnabled = enabled
    }
}
