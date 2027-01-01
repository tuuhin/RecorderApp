package com.eva.billing.ext

import androidx.annotation.StringRes
import com.eva.billing.domain.models.BillingError
import com.eva.billing.state.ProPaywallMessage
import com.eva.features.billing.R

@StringRes
internal fun ProPaywallMessage.messageRes(): Int = when (this) {
    ProPaywallMessage.Purchased -> R.string.pro_message_purchase_success
    ProPaywallMessage.RestoreSuccess -> R.string.pro_message_restore_success
    ProPaywallMessage.NoPreviousPurchases -> R.string.pro_message_restore_none
    ProPaywallMessage.Pending -> R.string.pro_message_pending
    is ProPaywallMessage.Failed if (error == BillingError.NETWORK) -> R.string.pro_error_network
    is ProPaywallMessage.Failed if (error == BillingError.STORE_PROBLEM) -> R.string.pro_error_store
    is ProPaywallMessage.Failed if (error == BillingError.PURCHASE_NOT_ALLOWED) -> R.string.pro_error_purchase_not_allowed
    is ProPaywallMessage.Failed if (error == BillingError.PRODUCT_NOT_AVAILABLE) -> R.string.pro_error_product_unavailable
    is ProPaywallMessage.Failed if (error == BillingError.ALREADY_OWNED) -> R.string.pro_error_already_owned
    is ProPaywallMessage.Failed if (error == BillingError.NOT_AVAILABLE) -> R.string.pro_error_not_available
    else -> R.string.pro_error_unknown
}
