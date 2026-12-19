package com.eva.feature_transcriptions

import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.eva.feature_transcriptions.viewmodel.TranscriptionsViewModel
import com.eva.feature_transcriptions.viewmodel.TranscriptionsViewmodelFactory
import com.eva.navigation.BackArrow
import com.eva.navigation.NavDestinationBuilder
import com.eva.navigation.NavRoutes
import com.eva.navigation.PlayerSubGraph
import com.eva.designsystem.utils.UiEventsHandler
import javax.inject.Inject

internal class TranscriptionsNavEntry @Inject constructor() : NavDestinationBuilder {

    override fun EntryProviderScope<NavKey>.navEntry(backStack: NavBackStack<NavKey>) =
        entry<PlayerSubGraph.TranscriptionsRoute> { route ->

            val viewModel = hiltViewModel<TranscriptionsViewModel, TranscriptionsViewmodelFactory>(
                creationCallback = { factory -> factory.create(route.audioId) },
            )

            val contentState by viewModel.contentState.collectAsStateWithLifecycle()
            val generationState by viewModel.generationState.collectAsStateWithLifecycle()
            val installedModels by viewModel.installedModels.collectAsStateWithLifecycle()
            val selectedModelId by viewModel.selectedModel.collectAsStateWithLifecycle()

            UiEventsHandler(eventsFlow = { viewModel.uiEvent })

            TranscriptionsScreen(
                contentState = contentState,
                generationState = generationState,
                installedModels = installedModels,
                selectedModelId = selectedModelId?.modelId,
                onEvent = viewModel::onEvent,
                navigation = { BackArrow(backStack) },
                onOpenSettings = dropUnlessResumed {
                    backStack.add(NavRoutes.TranscriptionSettings)
                },
            )
        }
}
