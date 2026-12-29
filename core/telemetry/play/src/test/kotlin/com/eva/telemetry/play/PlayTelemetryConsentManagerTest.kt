package com.eva.telemetry.play

import app.cash.turbine.test
import com.eva.telemetry.TelemetryConsent
import com.eva.telemetry.play.fakes.FakeAnalyticsManager
import com.eva.telemetry.play.fakes.FakeMonitoringManager
import com.eva.telemetry.play.fakes.FakeTelemetryRepoImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class PlayTelemetryConsentManagerTest {

    private val storage = FakeTelemetryRepoImpl()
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
        advanceUntilIdle()

        manager.consentFlow.test {
            assertEquals(TelemetryConsent.ENABLED, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun enabling_consent_persists_and_enables_collection() = runTest {
        manager.consentFlow.test {
            assertEquals(TelemetryConsent.UNSET, awaitItem())

            manager.setConsent(TelemetryConsent.ENABLED)
            advanceUntilIdle()

            assertEquals(TelemetryConsent.ENABLED, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        advanceUntilIdle()
        assertEquals(TelemetryConsent.ENABLED, storage.consent.value)
        assertTrue(analytics.isCollectionEnabled)
        assertTrue(monitoring.isCollectionEnabled)
    }

    @Test
    fun disabling_consent_persists_and_disables_collection() = runTest {
        storage.setConsent(TelemetryConsent.ENABLED)
        analytics.setCollectionEnabled(true)
        monitoring.setCollectionEnabled(true)

        manager.consentFlow.test {
            assertEquals(TelemetryConsent.ENABLED, awaitItem())

            manager.setConsent(TelemetryConsent.DISABLED)
            advanceUntilIdle()

            assertEquals(TelemetryConsent.DISABLED, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        assertEquals(TelemetryConsent.DISABLED, storage.consent.value)
        assertFalse(analytics.isCollectionEnabled)
        assertFalse(monitoring.isCollectionEnabled)
    }

    @Test
    fun applying_saved_enabled_consent_enables_collection() = runTest {
        storage.setConsent(TelemetryConsent.ENABLED)

        manager.applySavedConsent()
        advanceUntilIdle()

        assertTrue(analytics.isCollectionEnabled)
        assertTrue(monitoring.isCollectionEnabled)
    }

    @Test
    fun applying_unset_or_disabled_consent_keeps_collection_disabled() = runTest {
        manager.applySavedConsent()
        advanceUntilIdle()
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
