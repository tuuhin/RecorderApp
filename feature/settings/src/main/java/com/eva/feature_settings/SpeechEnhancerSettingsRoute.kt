package com.eva.feature_settings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import com.eva.feature_settings.screen.SpeechEnhancerSettingsScreen
import com.eva.feature_settings.viewmodel.SpeechEnhancerSettingsViewModel
import com.eva.navigation.BackArrow
import com.eva.navigation.NavRoutes
import com.eva.navigation.animatedComposable
import com.eva.designsystem.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.designsystem.utils.UiEventsHandler

fun NavGraphBuilder.speechEnhancementSettingsRoute(controller: NavController) =
    animatedComposable<NavRoutes.SpeechEnhancementSettings> {

        val speechEnhancerViewModel = hiltViewModel<SpeechEnhancerSettingsViewModel>()
        val uiModel by speechEnhancerViewModel.uiState.collectAsStateWithLifecycle()

        UiEventsHandler(eventsFlow = { speechEnhancerViewModel.uiEvent })

        CompositionLocalProvider(LocalSharedTransitionVisibilityScopeProvider provides this) {
            SpeechEnhancerSettingsScreen(
                uiModel = uiModel,
                onEvent = speechEnhancerViewModel::onEvent,
                navigation = { controller.BackArrow() },
            )
        }
    }
