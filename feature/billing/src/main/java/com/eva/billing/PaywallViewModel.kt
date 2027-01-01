package com.eva.billing

import android.app.Activity
import androidx.lifecycle.viewModelScope
import com.eva.billing.domain.BillingManager
import com.eva.billing.domain.PurchaseOutcome
import com.eva.billing.domain.RestoreOutcome
import com.eva.billing.domain.models.ProStatus
import com.eva.billing.state.ProPaywallMessage
import com.eva.billing.state.ProPaywallScreenState
import com.eva.designsystem.viewmodel.AppViewModel
import com.eva.designsystem.viewmodel.UIEvents
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
internal class PaywallViewModel @Inject constructor(
    private val billingManager: BillingManager,
) : AppViewModel() {

    private val _uiState = MutableStateFlow(
        ProPaywallScreenState(
            isBillingAvailable = billingManager.isBillingAvailable,
            proStatus = billingManager.proStatus.value,
        ),
    )

    val uiState = _uiState
        .onStart {
            onCheckProStatus()
            loadProducts()
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(10_000L),
            initialValue = ProPaywallScreenState(
                isBillingAvailable = billingManager.isBillingAvailable,
                proStatus = billingManager.proStatus.value,
            ),
        )

    override val uiEvent: SharedFlow<UIEvents>
        field = MutableSharedFlow<UIEvents>()

    val messages: SharedFlow<ProPaywallMessage>
        field = MutableSharedFlow<ProPaywallMessage>()

    private fun onCheckProStatus() = viewModelScope.launch {
        billingManager.proStatus
            .onEach { _uiState.update { state -> state.copy(proStatus = it) } }
            .catch { uiEvent.tryEmit(UIEvents.ShowSnackBar("Cannot read user credentials")) }
            .launchIn(this)
    }


    fun onProductSelected(productId: String) {
        val state = _uiState.value
        if (state.isBusy || state.products.none { it.id == productId }) return
        _uiState.update { it.copy(selectedProductId = productId) }
    }

    fun onPurchase(activity: Activity) = viewModelScope.launch {
        val state = _uiState.value
        val product = state.selectedProduct ?: return@launch
        if (!state.isBillingAvailable || state.isBusy || state.proStatus != ProStatus.LOCKED) return@launch

        _uiState.update { it.copy(isPurchasing = true) }

        val message = when (val outcome = billingManager.purchase(activity, product)) {
            PurchaseOutcome.Purchased -> ProPaywallMessage.Purchased
            PurchaseOutcome.Cancelled -> null
            PurchaseOutcome.Pending -> ProPaywallMessage.Pending
            is PurchaseOutcome.Failed -> ProPaywallMessage.Failed(outcome.error)
        }

        _uiState.update { it.copy(isPurchasing = false) }
        message?.let { messages.emit(it) }
    }

    fun onRestore() = viewModelScope.launch {
        val state = _uiState.value
        if (!state.isBillingAvailable || state.isBusy) return@launch

        _uiState.update { it.copy(isRestoring = true) }
        val message = when (val outcome = billingManager.restore()) {
            is RestoreOutcome.Restored -> when (outcome.proStatus) {
                ProStatus.UNLOCKED -> ProPaywallMessage.RestoreSuccess
                ProStatus.LOCKED, ProStatus.LOADING -> ProPaywallMessage.NoPreviousPurchases
            }

            is RestoreOutcome.Failed -> ProPaywallMessage.Failed(outcome.error)
        }
        _uiState.update { it.copy(isRestoring = false) }
        messages.emit(message)
    }

    fun onRetryLoadProducts() {
        if (_uiState.value.isLoadingProducts) return
        loadProducts()
    }

    private fun loadProducts() = viewModelScope.launch {

        if (!billingManager.isBillingAvailable) return@launch
        _uiState.update { it.copy(isLoadingProducts = true) }

        val products = billingManager.loadProducts()
        _uiState.update { state ->
            val selectedId = state.selectedProductId?.takeIf { id -> products.any { it.id == id } }
                ?: products.firstOrNull()?.id
            state.copy(
                products = products,
                selectedProductId = selectedId,
                isLoadingProducts = false,
                hasLoadedProducts = true,
            )
        }
    }
}
