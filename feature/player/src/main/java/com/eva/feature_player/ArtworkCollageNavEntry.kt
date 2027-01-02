package com.eva.feature_player

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.eva.billing.ProFeatureLockedScreen
import com.eva.billing.domain.models.ProStatus
import com.eva.designsystem.utils.UiEventsHandler
import com.eva.feature_artwork_editor.ArtworkCollageEditorScreen
import com.eva.feature_player.artwork.ArtworkWritePermissionHandler
import com.eva.feature_player.artwork.PlayerArtworkViewModel
import com.eva.feature_player.artwork.events.ArtworkEvents
import com.eva.navigation.NavDestinations
import com.eva.navigation.PlayerNavDestinations
import com.eva.navigation.ProFeature
import com.eva.navigation.builder.NavDestinationBuilder
import com.eva.navigation.composables.BackArrow
import com.eva.player_shared.PlayerMetadataViewmodel
import com.eva.player_shared.factory.PlayerMetadataViewmodelFactory
import com.eva.player_shared.state.ContentLoadState
import com.eva.recordings.domain.models.AudioFileModel
import javax.inject.Inject
import kotlinx.coroutines.flow.merge
import com.eva.features.billing.R as ProR

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal class ArtworkCollageNavEntry @Inject constructor() : NavDestinationBuilder {

    override fun EntryProviderScope<NavKey>.navEntry(backStack: NavBackStack<NavKey>) =
        entry<PlayerNavDestinations.ArtworkCollageRoute> { route ->

            val viewModel = hiltViewModel<PlayerArtworkViewModel>()
            val metadataViewModel = hiltViewModel<PlayerMetadataViewmodel, PlayerMetadataViewmodelFactory>(
                creationCallback = { factory -> factory.create(route.audioId, route.mediaURI) },
            )

            val loadState by metadataViewModel.loadState.collectAsStateWithLifecycle()
            val artworkState by viewModel.artworkState.collectAsStateWithLifecycle()
            val proStatus by viewModel.proStatus.collectAsStateWithLifecycle()

            UiEventsHandler(
                eventsFlow = { merge(metadataViewModel.uiEvent, viewModel.uiEvent) },
                onNavigateBack = { backStack.removeLastOrNull() },
            )

            ArtworkWritePermissionHandler(
                permissionEvents = viewModel::permissionEvents,
                onPermissionResult = { isGranted -> viewModel.onEvent(ArtworkEvents.OnWritePermissionResult(isGranted)) },
            )

            val screenState by remember(loadState, viewModel.isBillingAvailable, proStatus) {
                computedStateOf {
                    resolveArtworkCollageScreenState(
                        loadState = loadState,
                        isBillingAvailable = viewModel.isBillingAvailable,
                        proStatus = proStatus,
                    )
                }
            }

            Crossfade(
                targetState = screenState,
                modifier = Modifier.fillMaxSize(),
                animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                label = "artwork_collage_screen_state",
            ) { state ->
                when (state) {
                    ArtworkCollageScreenState.Loading -> Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        ContainedLoadingIndicator(modifier = Modifier.size(80.dp))
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(text = stringResource(ProR.string.pro_paywall_checking))
                    }

                    ArtworkCollageScreenState.Locked -> ProFeatureLockedScreen(
                        feature = ProFeature.ARTWORK,
                        title = stringResource(R.string.audio_artwork_title),
                        onNavigateToPaywall = { backStack.add(NavDestinations.ProPaywall) },
                        navigation = { BackArrow(backStack) },
                    )

                    is ArtworkCollageScreenState.Editor -> ArtworkCollageEditorScreen(
                        isApplying = artworkState.isApplying,
                        navigation = { BackArrow(backStack, enabled = !artworkState.isApplying) },
                        onUpdate = { config -> viewModel.onEvent(ArtworkEvents.OnConfirmCollage(state.audio, config)) },
                    )
                }
            }
        }

    companion object {

        private sealed interface ArtworkCollageScreenState {
            data object Loading : ArtworkCollageScreenState
            data object Locked : ArtworkCollageScreenState
            data class Editor(val audio: AudioFileModel) : ArtworkCollageScreenState
        }

        private fun resolveArtworkCollageScreenState(
            loadState: ContentLoadState<AudioFileModel>,
            isBillingAvailable: Boolean,
            proStatus: ProStatus,
        ): ArtworkCollageScreenState = when {
            isBillingAvailable && proStatus == ProStatus.LOADING -> ArtworkCollageScreenState.Loading
            isBillingAvailable && proStatus == ProStatus.LOCKED -> ArtworkCollageScreenState.Locked
            loadState is ContentLoadState.Content -> ArtworkCollageScreenState.Editor(loadState.data)
            else -> ArtworkCollageScreenState.Loading
        }

    }
}
