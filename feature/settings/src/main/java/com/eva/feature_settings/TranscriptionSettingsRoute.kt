package com.eva.feature_settings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import com.eva.feature_settings.screen.STTModelsManagerViewModel
import com.eva.feature_settings.screen.TranscriptionSettingsScreen
import com.eva.navigation.BackArrow
import com.eva.navigation.NavRoutes
import com.eva.navigation.animatedComposable
import com.eva.designsystem.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.designsystem.utils.UiEventsHandler

fun NavGraphBuilder.transcriptionSettingsRoute(controller: NavController) =
    animatedComposable<NavRoutes.TranscriptionSettings> {

        val sttModelsViewmodel = hiltViewModel<STTModelsManagerViewModel>()

        val modelsInfo by sttModelsViewmodel.modelsInfo.collectAsStateWithLifecycle()
        val legacyModelsInfo by sttModelsViewmodel.legacyModelsInfo.collectAsStateWithLifecycle()
        val addonsInfo by sttModelsViewmodel.addonsInfo.collectAsStateWithLifecycle()
        val transcriptionSettings by sttModelsViewmodel.transcriptionSettings.collectAsStateWithLifecycle()

        UiEventsHandler(eventsFlow = { sttModelsViewmodel.uiEvent })

        CompositionLocalProvider(LocalSharedTransitionVisibilityScopeProvider provides this) {
            TranscriptionSettingsScreen(
                sttModels = modelsInfo,
                legacyModels = legacyModelsInfo,
                addons = addonsInfo,
                transcriptionSettings = transcriptionSettings,
                onEvent = sttModelsViewmodel::onEvent,
                navigation = { controller.BackArrow() },
            )
        }
    }
