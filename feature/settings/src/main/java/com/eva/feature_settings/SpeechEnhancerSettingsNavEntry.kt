package com.eva.feature_settings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.eva.designsystem.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.designsystem.utils.UiEventsHandler
import com.eva.feature_settings.screen.SpeechEnhancerSettingsScreen
import com.eva.feature_settings.viewmodel.SpeechEnhancerSettingsViewModel
import com.eva.navigation.NavDestinations
import com.eva.navigation.builder.NavDestinationBuilder
import com.eva.navigation.composables.BackArrow
import javax.inject.Inject

internal class SpeechEnhancerSettingsNavEntry @Inject constructor() : NavDestinationBuilder {

    override fun EntryProviderScope<NavKey>.navEntry(backStack: NavBackStack<NavKey>) =
        entry<NavDestinations.SpeechEnhancementSettings> {
            val speechEnhancerViewModel = hiltViewModel<SpeechEnhancerSettingsViewModel>()
            val uiModel by speechEnhancerViewModel.uiState.collectAsStateWithLifecycle()

            UiEventsHandler(eventsFlow = { speechEnhancerViewModel.uiEvent })

            CompositionLocalProvider(LocalSharedTransitionVisibilityScopeProvider provides LocalNavAnimatedContentScope.current) {
                SpeechEnhancerSettingsScreen(
                    uiModel = uiModel,
                    onEvent = speechEnhancerViewModel::onEvent,
                    navigation = { BackArrow(backStack) },
                )
            }
        }
}
