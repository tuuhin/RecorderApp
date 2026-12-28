package com.eva.analytics.base

import assertk.assertThat
import assertk.assertions.isEqualTo
import kotlin.test.Test

class AnalyticsEventTest {

    @Test
    fun `event names are unique snake case`() {
        val names = AnalyticsEvent.entries.map(AnalyticsEvent::eventName)

        assertThat(names.size).isEqualTo(names.toSet().size)
        names.forEach { name ->
            assertThat(name).isEqualTo(name.lowercase())
            assertThat(name).isEqualTo(name.replace(' ', '_'))
        }
    }
}
