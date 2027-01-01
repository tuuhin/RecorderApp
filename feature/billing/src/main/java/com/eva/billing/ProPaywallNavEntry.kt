package com.eva.billing

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.eva.navigation.NavDestinations
import com.eva.navigation.builder.NavDestinationBuilder
import com.eva.navigation.composables.BackArrow
import javax.inject.Inject

internal class ProPaywallNavEntry @Inject constructor() : NavDestinationBuilder {

    override fun EntryProviderScope<NavKey>.navEntry(backStack: NavBackStack<NavKey>) =
        entry<NavDestinations.ProPaywall> {

            val viewModel = hiltViewModel<PaywallViewModel>()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val activity = LocalActivity.current

            ProPaywallScreen(
                uiState = uiState,
                onProductSelected = viewModel::onProductSelected,
                onPurchase = { activity?.let(viewModel::onPurchase) },
                onRestore = viewModel::onRestore,
                onRetryLoadProducts = viewModel::onRetryLoadProducts,
                navigation = { BackArrow(backStack) },
            )
        }
}
