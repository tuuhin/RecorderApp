package com.eva.billing.state

import androidx.compose.runtime.Stable
import com.eva.billing.domain.models.BillingError

@Stable
sealed interface ProPaywallMessage {
    data object Purchased : ProPaywallMessage
    data object RestoreSuccess : ProPaywallMessage
    data object NoPreviousPurchases : ProPaywallMessage
    data object Pending : ProPaywallMessage
    data class Failed(val error: BillingError) : ProPaywallMessage
}
