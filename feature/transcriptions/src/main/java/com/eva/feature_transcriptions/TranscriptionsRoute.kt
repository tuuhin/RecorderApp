package com.eva.feature_transcriptions

import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.toRoute
import com.eva.feature_transcriptions.viewmodel.TranscriptionsViewModel
import com.eva.feature_transcriptions.viewmodel.TranscriptionsViewmodelFactory
import com.eva.ui.navigation.BackArrow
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
            navigation = { controller.BackArrow() },
            onOpenSettings = dropUnlessResumed {
                controller.navigate(NavRoutes.TranscriptionSettings)
            },
        )
    }
