package com.eva.telemetry.plain

import com.eva.telemetry.TelemetryConsent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class PlainTelemetryConsentManagerTest {

    @Test
    fun telemetry_is_not_available() {
        val manager = PlainTelemetryConsentManager()
        assertFalse(manager.isTelemetryAvailable)
    }

    @Test
    fun consent_flow_always_emits_unset() = runTest {
        val manager = PlainTelemetryConsentManager()
        assertEquals(TelemetryConsent.UNSET, manager.consentFlow.first())
    }

    @Test
    fun set_consent_is_a_no_op() = runTest {
        val manager = PlainTelemetryConsentManager()
        manager.setConsent(TelemetryConsent.ENABLED)
        assertEquals(TelemetryConsent.UNSET, manager.consentFlow.first())
    }

    @Test
    fun apply_saved_consent_is_a_no_op() = runTest {
        val manager = PlainTelemetryConsentManager()
        manager.applySavedConsent()
        assertEquals(TelemetryConsent.UNSET, manager.consentFlow.first())
    }
}
