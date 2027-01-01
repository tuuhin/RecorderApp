package com.eva.billing.composables

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.eva.billing.domain.models.BillingError
import com.eva.billing.state.ProPaywallMessage
import com.eva.features.billing.R

internal val ProPaywallMessage.messageStr: String
    @Composable
    get() = when (this) {
        ProPaywallMessage.Purchased -> stringResource(R.string.pro_message_purchase_success)
        ProPaywallMessage.RestoreSuccess -> stringResource(R.string.pro_message_restore_success)
        ProPaywallMessage.NoPreviousPurchases -> stringResource(R.string.pro_message_restore_none)
        ProPaywallMessage.Pending -> stringResource(R.string.pro_message_pending)
        is ProPaywallMessage.Failed if (error == BillingError.NETWORK) -> stringResource(R.string.pro_error_network)
        is ProPaywallMessage.Failed if (error == BillingError.STORE_PROBLEM) -> stringResource(R.string.pro_error_store)
        is ProPaywallMessage.Failed if (error == BillingError.PURCHASE_NOT_ALLOWED) -> stringResource(R.string.pro_error_purchase_not_allowed)
        is ProPaywallMessage.Failed if (error == BillingError.PRODUCT_NOT_AVAILABLE) -> stringResource(R.string.pro_error_product_unavailable)
        is ProPaywallMessage.Failed if (error == BillingError.ALREADY_OWNED) -> stringResource(R.string.pro_error_already_owned)
        is ProPaywallMessage.Failed if (error == BillingError.NOT_AVAILABLE) -> stringResource(R.string.pro_error_not_available)
        else -> stringResource(R.string.pro_error_unknown)
    }


