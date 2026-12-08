package com.eva.feature_transcriptions

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.toRoute
import com.eva.feature_transcriptions.viewmodel.TranscriptionsViewModel
import com.eva.feature_transcriptions.viewmodel.TranscriptionsViewmodelFactory
import com.eva.ui.R
import com.eva.ui.navigation.NavRoutes
import com.eva.ui.navigation.PlayerSubGraph
import com.eva.ui.navigation.animatedComposable
import com.eva.ui.utils.UiEventsHandler

fun NavGraphBuilder.transcriptionsRoute(controller: NavHostController) =
    animatedComposable<PlayerSubGraph.TranscriptionsRoute> { backStackEntry ->
        val route = backStackEntry.toRoute<PlayerSubGraph.TranscriptionsRoute>()

        val viewModel = hiltViewModel<TranscriptionsViewModel, TranscriptionsViewmodelFactory>(
            creationCallback = { factory -> factory.create(route.audioId) },
        )

        val contentState by viewModel.contentState.collectAsStateWithLifecycle()
        val generationState by viewModel.generationState.collectAsStateWithLifecycle()
        val installedModels by viewModel.installedModels.collectAsStateWithLifecycle()
        val selectedModelId by viewModel.selectedModel.collectAsStateWithLifecycle()
        val isModelSheetVisible by viewModel.isModelSheetVisible.collectAsStateWithLifecycle()

        UiEventsHandler(eventsFlow = { viewModel.uiEvent })

        TranscriptionsScreen(
            contentState = contentState,
            generationState = generationState,
            installedModels = installedModels,
            selectedModelId = selectedModelId?.modelId,
            isModelSheetVisible = isModelSheetVisible,
            onEvent = viewModel::onEvent,
            navigation = {
                if (controller.previousBackStackEntry?.destination?.route != null) {
                    IconButton(
                        onClick = dropUnlessResumed(block = controller::popBackStack),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Default.ArrowBack,
                            contentDescription = stringResource(R.string.back_arrow),
                        )
                    }
                }
            },
            onOpenSettings = dropUnlessResumed {
                controller.navigate(NavRoutes.TranscriptionSettings)
            },
        )
    }
