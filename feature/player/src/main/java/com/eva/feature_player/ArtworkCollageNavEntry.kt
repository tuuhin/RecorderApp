package com.eva.feature_player

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.eva.designsystem.utils.UiEventsHandler
import com.eva.feature_artwork_editor.ArtworkCollageEditorScreen
import com.eva.feature_player.artwork.ArtworkWritePermissionHandler
import com.eva.feature_player.artwork.PlayerArtworkViewModel
import com.eva.feature_player.artwork.events.ArtworkEvents
import com.eva.navigation.PlayerNavDestinations
import com.eva.navigation.builder.NavDestinationBuilder
import com.eva.navigation.composables.BackArrow
import com.eva.player_shared.PlayerMetadataViewmodel
import com.eva.player_shared.factory.PlayerMetadataViewmodelFactory
import com.eva.player_shared.state.ContentLoadState
import javax.inject.Inject
import kotlinx.coroutines.flow.merge

internal class ArtworkCollageNavEntry @Inject constructor() : NavDestinationBuilder {

    override fun EntryProviderScope<NavKey>.navEntry(backStack: NavBackStack<NavKey>) =
        entry<PlayerNavDestinations.ArtworkCollageRoute> { route ->

            val artworkViewModel = hiltViewModel<PlayerArtworkViewModel>()
            val metadataViewModel = hiltViewModel<PlayerMetadataViewmodel, PlayerMetadataViewmodelFactory>(
                creationCallback = { factory -> factory.create(route.audioId, route.mediaURI) },
            )

            val loadState by metadataViewModel.loadState.collectAsStateWithLifecycle()
            val artworkState by artworkViewModel.artworkState.collectAsStateWithLifecycle()

            UiEventsHandler(
                eventsFlow = { merge(metadataViewModel.uiEvent, artworkViewModel.uiEvent) },
                onNavigateBack = { backStack.removeLastOrNull() },
            )

            ArtworkWritePermissionHandler(
                permissionEvents = artworkViewModel::permissionEvents,
                onPermissionResult = { isGranted ->
                    artworkViewModel.onEvent(ArtworkEvents.OnWritePermissionResult(isGranted))
                },
            )

            Crossfade(
                targetState = loadState,
                modifier = Modifier.fillMaxSize(),
                animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                label = "artwork_collage_load_state",
            ) { state ->
                when (state) {
                    is ContentLoadState.Content -> ArtworkCollageEditorScreen(
                        isApplying = artworkState.isApplying,
                        navigation = { BackArrow(backStack, enabled = !artworkState.isApplying) },
                        onUpdate = { config ->
                            artworkViewModel.onEvent(ArtworkEvents.OnConfirmCollage(state.data, config))
                        },
                    )

                    else -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularWavyProgressIndicator()
                    }
                }
            }
        }
}
