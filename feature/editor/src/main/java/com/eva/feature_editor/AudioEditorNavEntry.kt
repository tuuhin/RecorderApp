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
import com.eva.designsystem.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.designsystem.utils.UiEventsHandler
import com.eva.feature_editor.viewmodel.AudioEditorViewModel
import com.eva.feature_editor.viewmodel.EditorViewmodelFactory
import com.eva.navigation.NavDestinations
import com.eva.navigation.PlayerNavDestinations
import com.eva.navigation.builder.NavDestinationBuilder
import com.eva.navigation.composables.BackArrow
import com.eva.navigation.decorators.LocalSharedViewModelStoreOwner
import com.eva.navigation.decorators.SharedVMStoreNavEntryDecorator
import com.eva.navigation.decorators.parentKeyId
import com.eva.player_shared.PlayerMetadataViewmodel
import com.eva.player_shared.PlayerVisualizerViewmodel
import com.eva.player_shared.factory.PlayerMetadataViewmodelFactory
import com.eva.player_shared.factory.PlayerVisualizerViewmodelFactory
import javax.inject.Inject
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.merge

internal class AudioEditorNavEntry @Inject constructor() : NavDestinationBuilder {

    override fun EntryProviderScope<NavKey>.navEntry(backStack: NavBackStack<NavKey>) =
        entry<PlayerNavDestinations.AudioEditorRoute>(
            metadata = { route ->
                val parent = route.parentKeyId()
                SharedVMStoreNavEntryDecorator.parentToCurrentChild(parent)
            },
        ) { route ->
            // shared view models come from the store of the player which opened this screen
            val sharedOwner = LocalSharedViewModelStoreOwner.current

            val visualsViewmodel =
                hiltViewModel<PlayerVisualizerViewmodel, PlayerVisualizerViewmodelFactory>(
                    viewModelStoreOwner = sharedOwner,
                    creationCallback = { factory -> factory.create(route.audioId, route.mediaURI) },
                )

            val sharedViewmodel =
                hiltViewModel<PlayerMetadataViewmodel, PlayerMetadataViewmodelFactory>(
                    viewModelStoreOwner = sharedOwner,
                    creationCallback = { factory -> factory.create(route.audioId, route.mediaURI) },
                )

            val editorViewModel =
                hiltViewModel<AudioEditorViewModel, EditorViewmodelFactory>(
                    creationCallback = { factory -> factory.create(route.audioId) },
                )

            val loadState by sharedViewmodel.loadState.collectAsStateWithLifecycle()
            val compressedVisuals by visualsViewmodel.compressedVisuals.collectAsStateWithLifecycle()
            val isVisualsReady by visualsViewmodel.isVisualsReady.collectAsStateWithLifecycle()

            val isPlaying by editorViewModel.isPlayerPlaying.collectAsStateWithLifecycle()
            val trackData = editorViewModel.trackData.collectAsStateWithLifecycle()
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
                        val index = backStack.indexOfLast { key -> key is NavDestinations.VoiceRecordings }
                        if (index != -1) {
                            while (backStack.size > index) backStack.removeAt(backStack.lastIndex)
                        }
                        backStack.add(NavDestinations.VoiceRecordings)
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
                    trackData = { trackData.value },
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
}
