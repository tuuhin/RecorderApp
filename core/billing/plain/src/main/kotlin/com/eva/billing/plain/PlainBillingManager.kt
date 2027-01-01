package com.eva.billing.plain

import android.app.Activity
import com.eva.billing.domain.BillingManager
import com.eva.billing.domain.PurchaseOutcome
import com.eva.billing.domain.RestoreOutcome
import com.eva.billing.domain.models.BillingError
import com.eva.billing.domain.models.ProProduct
import com.eva.billing.domain.models.ProStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

internal class PlainBillingManager : BillingManager {

    override val isBillingAvailable: Boolean = false

    override val proStatus: StateFlow<ProStatus>
        field = MutableStateFlow(ProStatus.UNLOCKED)

    override fun initialize() = Unit

    override suspend fun refreshStatus() = Unit

    override suspend fun loadProducts(): List<ProProduct> = emptyList()

    override suspend fun purchase(activity: Activity, product: ProProduct): PurchaseOutcome =
        PurchaseOutcome.Failed(BillingError.NOT_AVAILABLE)

    override suspend fun restore(): RestoreOutcome =
        RestoreOutcome.Failed(BillingError.NOT_AVAILABLE)
}
