package com.eva.billing.play

import com.eva.billing.domain.models.BillingError
import com.revenuecat.purchases.PurchasesErrorCode

internal fun PurchasesErrorCode.toBillingError(): BillingError = when (this) {
    PurchasesErrorCode.NetworkError -> BillingError.NETWORK
    PurchasesErrorCode.StoreProblemError -> BillingError.STORE_PROBLEM
    PurchasesErrorCode.PurchaseNotAllowedError -> BillingError.PURCHASE_NOT_ALLOWED
    PurchasesErrorCode.ProductNotAvailableForPurchaseError -> BillingError.PRODUCT_NOT_AVAILABLE
    PurchasesErrorCode.ProductAlreadyPurchasedError, PurchasesErrorCode.ReceiptAlreadyInUseError -> BillingError.ALREADY_OWNED
    PurchasesErrorCode.ConfigurationError, PurchasesErrorCode.InvalidCredentialsError, PurchasesErrorCode.UnsupportedError -> BillingError.NOT_AVAILABLE
    else -> BillingError.UNKNOWN
}
