package com.eva.billing.state

import androidx.compose.runtime.Stable
import com.eva.billing.domain.models.ProProduct
import com.eva.billing.domain.models.ProStatus

@Stable
internal data class ProPaywallScreenState(
    val isBillingAvailable: Boolean = false,
    val proStatus: ProStatus = ProStatus.LOADING,
    val products: List<ProProduct> = emptyList(),
    val selectedProductId: String? = null,
    val isLoadingProducts: Boolean = false,
    val hasLoadedProducts: Boolean = false,
    val isPurchasing: Boolean = false,
    val isRestoring: Boolean = false,
    val message: ProPaywallMessage? = null,
) {
    val selectedProduct: ProProduct?
        get() = products.firstOrNull { it.id == selectedProductId } ?: products.firstOrNull()

    val isBusy: Boolean
        get() = isPurchasing || isRestoring
}
