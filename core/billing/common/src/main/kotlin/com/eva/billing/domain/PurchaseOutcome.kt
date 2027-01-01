package com.eva.billing.domain

import com.eva.billing.domain.models.BillingError

sealed interface PurchaseOutcome {
    data object Purchased : PurchaseOutcome
    data object Cancelled : PurchaseOutcome
    data object Pending : PurchaseOutcome
    data class Failed(val error: BillingError) : PurchaseOutcome
}
