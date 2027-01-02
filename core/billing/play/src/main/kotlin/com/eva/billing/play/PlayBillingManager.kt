package com.eva.billing.play

import android.app.Activity
import android.content.Context
import android.content.pm.ApplicationInfo
import android.util.Log
import com.eva.billing.domain.BillingManager
import com.eva.billing.domain.PurchaseOutcome
import com.eva.billing.domain.RestoreOutcome
import com.eva.billing.domain.models.BillingError
import com.eva.billing.domain.models.ProProduct
import com.eva.billing.domain.models.ProStatus
import com.revenuecat.purchases.LogLevel
import com.revenuecat.purchases.Package
import com.revenuecat.purchases.PurchaseParams
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.PurchasesConfiguration
import com.revenuecat.purchases.PurchasesErrorCode
import com.revenuecat.purchases.PurchasesException
import com.revenuecat.purchases.PurchasesTransactionException
import com.revenuecat.purchases.awaitCustomerInfo
import com.revenuecat.purchases.awaitOfferings
import com.revenuecat.purchases.awaitPurchase
import com.revenuecat.purchases.awaitRestore
import com.revenuecat.purchases.interfaces.UpdatedCustomerInfoListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import com.eva.secrets.BuildConfig as SecretsBuildConfig

internal class PlayBillingManager(
    private val context: Context,
    private val purchasesProvider: () -> Purchases = { Purchases.sharedInstance },
) : BillingManager {

    private val purchases: Purchases
        get() = purchasesProvider()

    @Volatile
    private var isConfigured = false

    override val isBillingAvailable: Boolean = true

    override val proStatus: StateFlow<ProStatus>
        field = MutableStateFlow(ProStatus.LOADING)

    override fun initialize() {
        if (isConfigured) return

        val apiKey = SecretsBuildConfig.REVENUECAT_API_KEY
        if (apiKey.isBlank()) {
            Log.w(TAG, "MISSING RV CAT KEY")
            proStatus.value = ProStatus.LOCKED
            return
        }

        if (context.isDebuggable()) Purchases.logLevel = LogLevel.DEBUG

        try {

            val config = PurchasesConfiguration.Builder(context, apiKey)
                .build()

            val configuredPurchases = Purchases.configure(config)
            configuredPurchases.updatedCustomerInfoListener = UpdatedCustomerInfoListener { info ->
                val isActive = info.entitlements.active.containsKey(ENTITLEMENT_ID)
                proStatus.update { if (isActive) ProStatus.UNLOCKED else ProStatus.LOCKED }
            }
            isConfigured = true
        } catch (e: Exception) {
            Log.w(TAG, "FAILED TO CONFIGURE PURCHASES", e)
        }
    }

    override suspend fun refreshStatus() {
        if (!isConfigured) {
            Log.w(TAG, "RV CAT SDK IS NOT READY")
            return
        }
        try {
            val info = purchases.awaitCustomerInfo()
            val isActive = info.entitlements.active.containsKey(ENTITLEMENT_ID)
            proStatus.update { if (isActive) ProStatus.UNLOCKED else ProStatus.LOCKED }
        } catch (e: PurchasesException) {
            Log.w(TAG, "Could not refresh customer info: ${e.code}")
            proStatus.update { old -> if (old == ProStatus.LOADING) ProStatus.LOCKED else old }
        }
    }

    override suspend fun loadProducts(): List<ProProduct> {
        if (!isConfigured) {
            Log.w(TAG, "RV CAT SDK IS NOT READY")
            return emptyList()
        }
        return try {
            purchases.awaitOfferings().current?.availablePackages
                .orEmpty()
                .map { it.toProProduct() }
        } catch (e: PurchasesException) {
            Log.w(TAG, "Could not load offerings: ${e.code}")
            emptyList()
        }
    }

    override suspend fun purchase(activity: Activity, product: ProProduct): PurchaseOutcome {
        if (!isConfigured) {
            Log.w(TAG, "RV CAT SDK NOT CONFIGURED")
            return PurchaseOutcome.Failed(BillingError.NOT_AVAILABLE)
        }
        return try {
            // find the product on the list of offerings
            val packages = purchases.awaitOfferings().current?.availablePackages.orEmpty()
            val pkg = packages.firstOrNull { it.product.id == product.id }
                ?: return PurchaseOutcome.Failed(BillingError.PRODUCT_NOT_AVAILABLE)

            // await purchase
            val params = PurchaseParams.Builder(activity, pkg).build()
            val result = purchases.awaitPurchase(params)

            val isActive = result.customerInfo.entitlements.active.containsKey(ENTITLEMENT_ID)
            proStatus.update { if (isActive) ProStatus.UNLOCKED else ProStatus.LOCKED }

            // purchase success
            PurchaseOutcome.Purchased
        } catch (e: PurchasesTransactionException) {
            Log.d(TAG, "FAILED PURCHASES", e)
            when {
                e.userCancelled || e.code == PurchasesErrorCode.PurchaseCancelledError -> PurchaseOutcome.Cancelled
                e.code == PurchasesErrorCode.PaymentPendingError -> PurchaseOutcome.Pending
                else -> PurchaseOutcome.Failed(e.code.toBillingError())
            }
        } catch (e: PurchasesException) {
            Log.w(TAG, "Purchase failed: ${e.code}")
            PurchaseOutcome.Failed(e.code.toBillingError())
        }
    }

    override suspend fun restore(): RestoreOutcome {
        if (!isConfigured) {
            Log.w(TAG, "RV CAT SDK NOT CONFIGURED")
            return RestoreOutcome.Failed(BillingError.NOT_AVAILABLE)
        }
        return try {
            val info = purchases.awaitRestore()
            val isActive = info.entitlements.active.containsKey(ENTITLEMENT_ID)
            val result = proStatus.updateAndGet { if (isActive) ProStatus.UNLOCKED else ProStatus.LOCKED }
            RestoreOutcome.Restored(result)
        } catch (e: PurchasesException) {
            Log.w(TAG, "Could not restore purchases: ${e.code}")
            RestoreOutcome.Failed(e.code.toBillingError())
        }
    }

    private fun Package.toProProduct(): ProProduct = ProProduct(
        id = product.id,
        title = product.title,
        priceText = product.price.formatted,
    )

    private fun Context.isDebuggable(): Boolean =
        applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    private companion object {
        const val TAG = "RV_CAT_BILLING"
        const val ENTITLEMENT_ID = "recorderapp_pro"
    }
}
