package com.eva.billing.plain

import android.app.Activity
import app.cash.turbine.test
import com.eva.billing.domain.PurchaseOutcome
import com.eva.billing.domain.RestoreOutcome
import com.eva.billing.domain.models.BillingError
import com.eva.billing.domain.models.ProProduct
import com.eva.billing.domain.models.ProStatus
import io.mockk.mockk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class PlainBillingManagerTest {

    private val manager = PlainBillingManager()

    @Test
    fun `must pass this that billing is not available`() {
        assertFalse(manager.isBillingAvailable)
    }

    @Test
    fun pro_status_is_always_unlocked() = runTest {
        manager.proStatus.test {
            // first state should be unlocked
            assertEquals(ProStatus.UNLOCKED, awaitItem())

            // running operations
            manager.initialize()
            manager.refreshStatus()
            advanceUntilIdle()

            // being a plain variant nothing should happen
            assertEquals(ProStatus.UNLOCKED, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `there are no products`() = runTest {
        val result = manager.loadProducts()
        advanceUntilIdle()
        assertTrue(result.isEmpty())
    }

    @Test
    fun `purchase is not available`() = runTest {
        val outcome = manager.purchase(
            activity = mockk<Activity>(),
            product = ProProduct(id = "pro_unlock", title = "Pro", priceText = "₹499"),
        )
        advanceUntilIdle()
        assertEquals(PurchaseOutcome.Failed(BillingError.NOT_AVAILABLE), outcome)
    }

    @Test
    fun `restore is not available`() = runTest {
        val outcome = manager.restore()
        advanceUntilIdle()
        assertEquals(RestoreOutcome.Failed(BillingError.NOT_AVAILABLE), outcome)
    }
}
