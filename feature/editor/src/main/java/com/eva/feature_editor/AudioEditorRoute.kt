package com.eva.feature_editor

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.eva.feature_editor.viewmodel.AudioEditorViewModel
import com.eva.feature_editor.viewmodel.EditorViewmodelFactory
import com.eva.player_shared.PlayerMetadataViewmodel
import com.eva.player_shared.PlayerVisualizerViewmodel
import com.eva.player_shared.factory.PlayerMetadataViewmodelFactory
import com.eva.player_shared.factory.PlayerVisualizerViewmodelFactory
import com.eva.navigation.BackArrow
import com.eva.navigation.LocalSharedViewModelStoreOwner
import com.eva.navigation.NavRoutes
import com.eva.navigation.PlayerSubGraph
import com.eva.navigation.SharedViewModelStoreNavEntryDecorator
import com.eva.navigation.sharedStoreKey
import com.eva.designsystem.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.designsystem.utils.UiEventsHandler
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.merge

fun EntryProviderScope<NavKey>.audioEditorRoute(backStack: NavBackStack<NavKey>) =
    entry<PlayerSubGraph.AudioEditorRoute>(
        metadata = { route -> SharedViewModelStoreNavEntryDecorator.parent(route.sharedStoreKey()) },
    ) { route ->

        // shared view models come from the store of the player which opened this screen
        val sharedOwner = LocalSharedViewModelStoreOwner.current

        val visualsViewmodel = hiltViewModel<PlayerVisualizerViewmodel, PlayerVisualizerViewmodelFactory>(
            viewModelStoreOwner = sharedOwner,
            creationCallback = { factory -> factory.create(route.audioId, route.mediaURI) },
        )

        val sharedViewmodel = hiltViewModel<PlayerMetadataViewmodel, PlayerMetadataViewmodelFactory>(
            viewModelStoreOwner = sharedOwner,
            creationCallback = { factory -> factory.create(route.audioId, route.mediaURI) },
        )

        val editorViewModel = hiltViewModel<AudioEditorViewModel, EditorViewmodelFactory>(
            creationCallback = { factory -> factory.create(route.audioId) },
        )

        val loadState by sharedViewmodel.loadState.collectAsStateWithLifecycle()
        val compressedVisuals by visualsViewmodel.compressedVisuals.collectAsStateWithLifecycle()
        val isVisualsReady by visualsViewmodel.isVisualsReady.collectAsStateWithLifecycle()

        val isPlaying by editorViewModel.isPlayerPlaying.collectAsStateWithLifecycle()
        val trackData by editorViewModel.trackData.collectAsStateWithLifecycle()
        val clipConfig by editorViewModel.clipConfig.collectAsStateWithLifecycle()
        val transformationState by editorViewModel.transformationState.collectAsStateWithLifecycle()
        val undoRedoState by editorViewModel.undoRedoState.collectAsStateWithLifecycle()

        val totalConfigs by editorViewModel.clipConfigs.collectAsStateWithLifecycle()
        val isMediaEdited by remember(totalConfigs) {
            derivedStateOf { totalConfigs.isNotEmpty() }
        }

        val lifecycleOwner = LocalLifecycleOwner.current

        // ui events handler
        UiEventsHandler(
            eventsFlow = {
                merge(
                    sharedViewmodel.uiEvent,
                    visualsViewmodel.uiEvent,
                    editorViewModel.uiEvent,
                )
            },
        )

        LaunchedEffect(lifecycleOwner) {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                editorViewModel.exportBegun.collectLatest {
                    // handle nav event
                    val index = backStack.indexOfLast { key -> key is NavRoutes.VoiceRecordings }
                    if (index != -1) {
                        while (backStack.size > index) backStack.removeLast()
                    }
                    backStack.add(NavRoutes.VoiceRecordings)
                }
            }
        }

        LaunchedEffect(lifecycleOwner) {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                editorViewModel.clipConfigs.collectLatest {
                    // when clip configs are updated the compressed visuals also get updated
                    visualsViewmodel.updateClipConfigs(it)
                }
            }
        }

        CompositionLocalProvider(
            LocalSharedTransitionVisibilityScopeProvider provides LocalNavAnimatedContentScope.current,
        ) {
            AudioEditorScreen(
                loadState = loadState,
                trackData = { trackData },
                graphData = { compressedVisuals },
                onEvent = editorViewModel::onEvent,
                isVisualsReady = isVisualsReady,
                isPlaying = isPlaying,
                clipConfig = clipConfig,
                isMediaEdited = isMediaEdited,
                undoRedoState = undoRedoState,
                transformationState = transformationState,
                onDismissScreen = {
                    if (backStack.size > 1) backStack.removeLastOrNull()
                },
                navigation = { BackArrow(backStack) },
            )
        }
    }
