package com.eva.billing

import androidx.activity.compose.LocalActivity
import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalResources
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.eva.billing.ext.messageRes
import com.eva.billing.state.ProPaywallMessage
import com.eva.designsystem.utils.LocalSnackBarProvider
import com.eva.navigation.NavDestinations
import com.eva.navigation.builder.NavDestinationBuilder
import com.eva.navigation.composables.BackArrow
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

internal class ProPaywallNavEntry @Inject constructor() : NavDestinationBuilder {

    override fun EntryProviderScope<NavKey>.navEntry(backStack: NavBackStack<NavKey>) =
        entry<NavDestinations.ProPaywall> {

            val viewModel = hiltViewModel<PaywallViewModel>()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val activity = LocalActivity.current

            ReadPaywallMessages(messageFlow = viewModel::messages)

            ProPaywallScreen(
                uiState = uiState,
                onProductSelected = viewModel::onProductSelected,
                onPurchase = { activity?.let(viewModel::onPurchase) },
                onRestore = viewModel::onRestore,
                onRetryLoadProducts = viewModel::onRetryLoadProducts,
                navigation = { BackArrow(backStack) },
            )
        }


    @Composable
    private fun ReadPaywallMessages(messageFlow: () -> Flow<ProPaywallMessage>) {

        val context = LocalResources.current
        val snackBarProvider = LocalSnackBarProvider.current
        val lifecycleOwner = LocalLifecycleOwner.current

        LaunchedEffect(lifecycleOwner) {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                messageFlow().collect { message ->
                    val text = context.getString(message.messageRes())
                    snackBarProvider.showSnackbar(text, duration = SnackbarDuration.Short)
                }
            }
        }
    }
}
