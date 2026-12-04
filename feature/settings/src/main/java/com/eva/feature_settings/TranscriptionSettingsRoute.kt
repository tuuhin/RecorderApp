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
import com.eva.feature_settings.screen.STTModelsManagerViewModel
import com.eva.feature_settings.screen.TranscriptionSettingsScreen
import com.eva.ui.R
import com.eva.ui.navigation.NavRoutes
import com.eva.ui.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.ui.utils.UiEventsHandler

fun NavGraphBuilder.transcriptionSettingsRoute(controller: NavController) =
    composable<NavRoutes.TranscriptionSettings> {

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
