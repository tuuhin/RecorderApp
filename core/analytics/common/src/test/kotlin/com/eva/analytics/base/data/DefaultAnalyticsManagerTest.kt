package com.eva.analytics.base.data

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsParam
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsProvider
import com.eva.analytics.base.fakes.FakeAnalyticsInitManager
import com.eva.analytics.base.fakes.FakeAnalyticsProvider
import kotlin.test.Test

class DefaultAnalyticsManagerTest {

    @Test
    fun `collection is disabled by default`() {
        val initManager = FakeAnalyticsInitManager()
        val provider = FakeAnalyticsProvider()

        val manager = DefaultAnalyticsManager(setOf(initManager), setOf(provider))
        manager.track(AnalyticsEvent.RecordingStarted)

        assertThat(manager.isCollectionEnabled).isFalse()
        assertThat(initManager.setupCalls).isEqualTo(0)
        assertThat(provider.events).isEmpty()
    }

    @Test
    fun `enabling initializes once and forwards events`() {
        val initManager = FakeAnalyticsInitManager()
        val provider = FakeAnalyticsProvider()
        val manager = DefaultAnalyticsManager(setOf(initManager), setOf(provider))

        manager.setCollectionEnabled(true)
        manager.setCollectionEnabled(true)
        manager.track(AnalyticsEvent.RecordingStarted, mapOf(AnalyticsProperty.Codec to "aac"))

        assertThat(manager.isCollectionEnabled).isTrue()
        assertThat(initManager.setupCalls).isEqualTo(1)
        assertThat(initManager.turnOnCalls).isEqualTo(1)
        assertThat(initManager.turnOffCalls).isEqualTo(0)
        assertThat(provider.events).containsExactly(
            AnalyticsParam(AnalyticsEvent.RecordingStarted, mapOf("codec" to "aac")),
        )
    }

    @Test
    fun `disabling opts out and drops later events`() {
        val initManager = FakeAnalyticsInitManager()
        val provider = FakeAnalyticsProvider()
        val manager = DefaultAnalyticsManager(setOf(initManager), setOf(provider))

        manager.setCollectionEnabled(true)
        manager.setCollectionEnabled(false)
        manager.track(AnalyticsEvent.RecordingStopped)

        assertThat(manager.isCollectionEnabled).isFalse()
        assertThat(initManager.turnOffCalls).isEqualTo(1)
        assertThat(provider.events).isEmpty()
    }

    @Test
    fun `collection stays disabled when provider setup fails`() {
        val initManager = FakeAnalyticsInitManager(setupResult = false)
        val provider = FakeAnalyticsProvider()
        val manager = DefaultAnalyticsManager(setOf(initManager), setOf(provider))

        manager.setCollectionEnabled(true)
        manager.track(AnalyticsEvent.RecordingStarted)

        assertThat(manager.isCollectionEnabled).isFalse()
        assertThat(initManager.turnOnCalls).isEqualTo(0)
        assertThat(provider.events).isEmpty()
    }

    @Test
    fun `collection stays disabled without an init manager`() {
        val provider = FakeAnalyticsProvider()
        val manager = DefaultAnalyticsManager(emptySet(), setOf(provider))

        manager.setCollectionEnabled(true)
        manager.track(AnalyticsEvent.RecordingStarted)

        assertThat(manager.isCollectionEnabled).isFalse()
        assertThat(provider.events).isEmpty()
    }

    @Test
    fun `provider failures do not escape`() {
        val initManager = FakeAnalyticsInitManager()
        val manager = DefaultAnalyticsManager(
            setOf(initManager),
            setOf(
                object : AnalyticsProvider {
                    override fun trackEvent(event: AnalyticsEvent, properties: Map<String, Any>) {
                        error("provider failed")
                    }
                },
            ),
        )

        manager.setCollectionEnabled(true)
        manager.track(AnalyticsEvent.RecordingStarted)

        assertThat(manager.isCollectionEnabled).isTrue()
    }
}
