package com.eva.feature_settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.eva.feature_settings.screen.SpeechEnhancerSettingsScreen
import com.eva.feature_settings.viewmodel.SpeechEnhancerSettingsViewModel
import com.eva.ui.R
import com.eva.ui.navigation.NavRoutes
import com.eva.ui.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.ui.utils.UiEventsHandler

fun NavGraphBuilder.speechEnhancementSettingsRoute(controller: NavController) =
    composable<NavRoutes.SpeechEnhancementSettings> {

        val speechEnhancerViewModel = hiltViewModel<SpeechEnhancerSettingsViewModel>()
        val uiModel by speechEnhancerViewModel.uiState.collectAsStateWithLifecycle()

        UiEventsHandler(eventsFlow = { speechEnhancerViewModel.uiEvent })

        CompositionLocalProvider(LocalSharedTransitionVisibilityScopeProvider provides this) {
            SpeechEnhancerSettingsScreen(
                uiModel = uiModel,
                onEvent = speechEnhancerViewModel::onEvent,
                navigation = {
                    if (controller.previousBackStackEntry?.destination?.route != null) {
                        IconButton(
                            onClick = dropUnlessResumed(block = controller::popBackStack),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back_arrow),
                            )
                        }
                    }
                },
            )
        }
    }
