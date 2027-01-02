package com.eva.billing.explainer

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.eva.billing.domain.BillingManager
import com.eva.billing.domain.models.ProStatus
import com.eva.navigation.NavDestinations
import com.eva.navigation.builder.NavDestinationBuilder
import com.eva.navigation.scene.BottomSheetSceneStrategy
import javax.inject.Inject

@OptIn(ExperimentalMaterial3Api::class)
internal class ProFeatureExplainerNavEntry @Inject constructor(
    private val billingManager: BillingManager,
) : NavDestinationBuilder {

    override fun EntryProviderScope<NavKey>.navEntry(backStack: NavBackStack<NavKey>) =
        entry<NavDestinations.ProFeatureExplainerRoute>(
            metadata = BottomSheetSceneStrategy.bottomSheet(isSkipPartiallyExpanded = true),
        ) { route ->

            val proStatus by billingManager.proStatus.collectAsStateWithLifecycle()
            val currentRoute = backStack.lastOrNull()

            LaunchedEffect(proStatus, currentRoute) {
                if (!billingManager.isBillingAvailable) return@LaunchedEffect
                // pro status is unlocked so dismiss the sheet
                if (proStatus == ProStatus.UNLOCKED && currentRoute == route) backStack.removeLastOrNull()
            }

            ProFeatureExplainerSheet(
                feature = route.feature,
                proStatus = proStatus,
                isBillingAvailable = billingManager.isBillingAvailable,
                onDismissSheet = { backStack.removeLastOrNull() },
                onNavigateToPaywall = { backStack.add(NavDestinations.ProPaywall) },
            )
        }
}
