package com.eva.billing.domain

import android.app.Activity
import com.eva.billing.domain.models.ProProduct
import com.eva.billing.domain.models.ProStatus
import kotlinx.coroutines.flow.StateFlow

interface BillingManager {

    val isBillingAvailable: Boolean

    val proStatus: StateFlow<ProStatus>

    fun initialize()

    suspend fun refreshStatus()

    suspend fun loadProducts(): List<ProProduct>

    suspend fun purchase(activity: Activity, product: ProProduct): PurchaseOutcome

    suspend fun restore(): RestoreOutcome
}
