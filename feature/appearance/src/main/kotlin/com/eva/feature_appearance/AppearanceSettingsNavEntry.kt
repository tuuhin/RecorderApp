package com.eva.feature_appearance

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.eva.billing.naivgation.NavigateToProEventsHandler
import com.eva.designsystem.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.navigation.NavDestinations
import com.eva.navigation.builder.NavDestinationBuilder
import com.eva.navigation.composables.BackArrow
import javax.inject.Inject

internal class AppearanceSettingsNavEntry @Inject constructor() : NavDestinationBuilder {

    override fun EntryProviderScope<NavKey>.navEntry(backStack: NavBackStack<NavKey>) =
        entry<NavDestinations.AppearanceSettings> {

            val appearanceViewModel = hiltViewModel<AppearanceSettingsViewModel>()
            val appearanceSettings by appearanceViewModel.settings.collectAsStateWithLifecycle()
            val isCustomColorLocked by appearanceViewModel.isStatusLocked.collectAsStateWithLifecycle()

            NavigateToProEventsHandler(
                eventsFlow = { appearanceViewModel.proNavEvent },
                onOpenProFeature = {},
                onOpenFeatureExplainer = { feature ->
                    backStack.add(NavDestinations.ProFeatureExplainerRoute(feature))
                },
            )

            CompositionLocalProvider(LocalSharedTransitionVisibilityScopeProvider provides LocalNavAnimatedContentScope.current) {
                AppearanceSettingsScreen(
                    settings = appearanceSettings,
                    onEvent = appearanceViewModel::onEvent,
                    isColorOptionsLocked = isCustomColorLocked,
                    navigation = { BackArrow(backStack) },
                )
            }
        }
}
