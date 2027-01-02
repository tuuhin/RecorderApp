package com.eva.billing.play

import android.app.Activity
import android.content.Context
import com.eva.billing.domain.PurchaseOutcome
import com.eva.billing.domain.RestoreOutcome
import com.eva.billing.domain.models.BillingError
import com.eva.billing.domain.models.ProProduct
import io.mockk.mockk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class PlayBillingManagerTest {

    private val manager = PlayBillingManager(mockk<Context>(relaxed = true))

    @Test
    fun `billing should be available being a play variant`() {
        assertTrue(manager.isBillingAvailable)
    }

    @Test
    fun `there are no products before initialization`() = runTest {
        val products = manager.loadProducts()
        advanceUntilIdle()
        assertTrue(products.isEmpty())
    }

    @Test
    fun `purchase fails when not initialized`() = runTest {
        val outcome = manager.purchase(
            activity = mockk<Activity>(),
            product = ProProduct(id = "pro_unlock", title = "Pro", priceText = "₹499"),
        )
        advanceUntilIdle()
        assertEquals(PurchaseOutcome.Failed(BillingError.NOT_AVAILABLE), outcome)
    }

    @Test
    fun `restore fails when not initialized`() = runTest {
        val outcome = manager.restore()
        advanceUntilIdle()
        assertEquals(RestoreOutcome.Failed(BillingError.NOT_AVAILABLE), outcome)
    }
}
