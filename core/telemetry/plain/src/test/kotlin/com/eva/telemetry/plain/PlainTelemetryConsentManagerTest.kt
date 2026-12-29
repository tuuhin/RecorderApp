package com.eva.telemetry.plain

import com.eva.telemetry.TelemetryConsent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class PlainTelemetryConsentManagerTest {

    @Test
    fun telemetry_is_not_available() {
        val manager = PlainTelemetryConsentManager()
        assertFalse(manager.isTelemetryAvailable)
    }

    @Test
    fun consent_flow_always_emits_unset() = runTest {
        val manager = PlainTelemetryConsentManager()
        advanceUntilIdle()
        assertEquals(TelemetryConsent.UNSET, manager.consentFlow.first())
    }

    @Test
    fun set_consent_is_a_no_op() = runTest {
        val manager = PlainTelemetryConsentManager()
        manager.setConsent(TelemetryConsent.ENABLED)
        advanceUntilIdle()
        assertEquals(TelemetryConsent.UNSET, manager.consentFlow.first())
    }

    @Test
    fun apply_saved_consent_is_a_no_op() = runTest {
        val manager = PlainTelemetryConsentManager()
        manager.applySavedConsent()
        advanceUntilIdle()
        assertEquals(TelemetryConsent.UNSET, manager.consentFlow.first())
    }
}
