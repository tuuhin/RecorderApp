package com.eva.feature_player

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.shape.CornerRounding
import androidx.compose.foundation.shape.PolygonShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.eva.billing.naivgation.NavigateToProEventsHandler
import com.eva.designsystem.animation.SharedElementTransitionKeys
import com.eva.designsystem.animation.sharedBoundsWrapper
import com.eva.designsystem.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.designsystem.utils.UiEventsHandler
import com.eva.feature_player.artwork.ArtworkWritePermissionHandler
import com.eva.feature_player.artwork.PlayerArtworkViewModel
import com.eva.feature_player.artwork.events.ArtworkEvents
import com.eva.feature_player.bookmarks.BookMarksViewModel
import com.eva.feature_player.bookmarks.BookmarksViewmodelFactory
import com.eva.feature_player.composable.ControllerLifeCycleObserver
import com.eva.feature_player.speech_enhancer.SpeechEnhancementViewModel
import com.eva.feature_player.viewmodel.AudioPlayerViewModel
import com.eva.feature_player.viewmodel.PlayerViewmodelFactory
import com.eva.navigation.NavDestinations
import com.eva.navigation.NavDialogs
import com.eva.navigation.PlayerNavDestinations
import com.eva.navigation.builder.NavDestinationBuilder
import com.eva.navigation.composables.BackArrow
import com.eva.navigation.decorators.parentKeyId
import com.eva.player_shared.PlayerMetadataViewmodel
import com.eva.player_shared.PlayerVisualizerViewmodel
import com.eva.player_shared.factory.PlayerMetadataViewmodelFactory
import com.eva.player_shared.factory.PlayerVisualizerViewmodelFactory
import com.eva.player_shared.state.ContentLoadState
import javax.inject.Inject
import kotlinx.coroutines.flow.merge

internal class AudioPlayerNavEntry @Inject constructor() : NavDestinationBuilder {

    override fun EntryProviderScope<NavKey>.navEntry(backStack: NavBackStack<NavKey>) =
        entry<PlayerNavDestinations.AudioPlayerRoute>(
            clazzContentKey = { route -> route.parentKeyId() },
        ) { route ->

            val fromShape = remember { PolygonShape.rectangle() }
            val toShape = remember { PolygonShape.rectangle(CornerRounding.dp(16.dp)) }

            // shared view models live in this entry's store and are reused by the editor
            val visualsViewModel = hiltViewModel<PlayerVisualizerViewmodel, PlayerVisualizerViewmodelFactory>(
                creationCallback = { factory -> factory.create(route.audioId, route.mediaURI) },
            )

            val metaDataViewmodel = hiltViewModel<PlayerMetadataViewmodel, PlayerMetadataViewmodelFactory>(
                creationCallback = { factory -> factory.create(route.audioId, route.mediaURI) },
            )

            // route based view models
            val bookmarkViewmodel = hiltViewModel<BookMarksViewModel, BookmarksViewmodelFactory>(
                creationCallback = { factory -> factory.create(route.audioId) },
            )
            val playerViewModel = hiltViewModel<AudioPlayerViewModel, PlayerViewmodelFactory>(
                creationCallback = { factory -> factory.create(route.audioId, route.mediaURI) },
            )

            val speechEnhancementViewModel = hiltViewModel<SpeechEnhancementViewModel>()
            val speechEnhancementState by speechEnhancementViewModel.uiState.collectAsStateWithLifecycle()

            val artworkViewModel = hiltViewModel<PlayerArtworkViewModel>()

            val visuals by visualsViewModel.fullVisualization.collectAsStateWithLifecycle()
            val contentState by metaDataViewmodel.loadState.collectAsStateWithLifecycle()
            val artworkState by artworkViewModel.artworkState.collectAsStateWithLifecycle()

            // player states
            val trackData = playerViewModel.trackData.collectAsStateWithLifecycle()
            val isPlaying by playerViewModel.isPlayerPlaying.collectAsStateWithLifecycle()
            val playerMetadata by playerViewModel.playerMetaData.collectAsStateWithLifecycle()
            val isControllerReady by playerViewModel.isControllerReady.collectAsStateWithLifecycle()
            val isArtworkLocked by playerViewModel.isArtworkLocked.collectAsStateWithLifecycle()

            // bookmarks state
            val bookMarkState by bookmarkViewmodel.bookmarkState.collectAsStateWithLifecycle()
            val bookMarks by bookmarkViewmodel.bookMarksFlow.collectAsStateWithLifecycle()

            ControllerLifeCycleObserver(
                audioId = route.audioId,
                onEvent = playerViewModel::onControllerEvents,
            )

            // Handle UI Events
            UiEventsHandler(
                eventsFlow = {
                    merge(
                        metaDataViewmodel.uiEvent,
                        artworkViewModel.uiEvent,
                        visualsViewModel.uiEvent,
                        playerViewModel.uiEvent,
                        bookmarkViewmodel.uiEvent,
                        speechEnhancementViewModel.uiEvent,
                    )
                },
                onNavigateBack = { backStack.removeLastOrNull() },
            )

            ArtworkWritePermissionHandler(
                permissionEvents = artworkViewModel::permissionEvents,
                onPermissionResult = { isGranted ->
                    artworkViewModel.onEvent(ArtworkEvents.OnWritePermissionResult(isGranted))
                },
            )

            LaunchedEffect(artworkState.thumbnail?.bytes) {
                playerViewModel.onUpdateArtwork(artworkState.thumbnail?.bytes)
            }

            // keep track of the last route
            val currentRoute = backStack.lastOrNull()


            LaunchedEffect(currentRoute, contentState) {
                when (val state = contentState) {
                    is ContentLoadState.Content -> {
                        val currentAudio = state.data
                        if (currentRoute !is PlayerNavDestinations.AudioPlayerRoute) return@LaunchedEffect
                        // if its player route then reload the thumbnail
                        artworkViewModel.onEvent(ArtworkEvents.OnLoadArtwork(currentAudio, force = true))
                    }

                    else -> return@LaunchedEffect
                }
            }

            NavigateToProEventsHandler(
                eventsFlow = { playerViewModel.proNavEvent },
                onOpenProFeature = {
                    if (backStack.lastOrNull() != route) return@NavigateToProEventsHandler
                    backStack.add(PlayerNavDestinations.ArtworkCollageRoute(route.audioId, route.mediaURI))
                },
                onOpenFeatureExplainer = { feature ->
                    if (backStack.lastOrNull() != route) return@NavigateToProEventsHandler
                    backStack.add(NavDestinations.ProFeatureExplainerRoute(feature))
                },
            )

            CompositionLocalProvider(
                LocalSharedTransitionVisibilityScopeProvider provides LocalNavAnimatedContentScope.current,
            ) {
                AudioPlayerScreen(
                    loadState = contentState,
                    bookmarks = bookMarks,
                    waveforms = { visuals },
                    trackData = { trackData.value },
                    playerMetaData = playerMetadata,
                    isControllerReady = isControllerReady,
                    isPlayerPlaying = isPlaying,
                    bookMarkState = bookMarkState,
                    isAppActionsEnabled = route.appActionsEnabled,
                    artworkState = artworkState,
                    isArtworkLocked = isArtworkLocked,
                    onArtworkEvent = artworkViewModel::onEvent,
                    onEditArtwork = playerViewModel::onEditArtwork,
                    onFileEvent = metaDataViewmodel::onFileEvent,
                    onPlayerEvents = playerViewModel::onPlayerEvents,
                    onBookmarkEvent = bookmarkViewmodel::onBookMarkEvent,
                    speechEnhancerState = speechEnhancementState,
                    onSpeechEnhancementEvent = speechEnhancementViewModel::onEvent,
                    onOpenSpeechEnhancerSettings = dropUnlessResumed {
                        backStack.add(NavDestinations.SpeechEnhancementSettings)
                    },
                    onNavigateToEdit = dropUnlessResumed {
                        backStack.add(PlayerNavDestinations.AudioEditorRoute(route.audioId, route.mediaURI))
                    },
                    onNavigateToTranscriptions = dropUnlessResumed {
                        backStack.add(PlayerNavDestinations.TranscriptionsRoute(route.audioId))
                    },
                    onRenameItem = { audioId ->
                        val dialog = NavDialogs.RenameRecordingDialog(audioId)
                        backStack.add(dialog)
                    },
                    onNavigateToRecordings = {
                        backStack.add(NavDestinations.VoiceRecordings)
                    },
                    navigation = { BackArrow(backStack) },
                    modifier = Modifier.sharedBoundsWrapper(
                        key = SharedElementTransitionKeys.recordSharedEntryContainer(route.audioId),
                        placeHolderSize = SharedTransitionScope.PlaceholderSize.AnimatedSize,
                        resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                        fromShape = fromShape,
                        toShape = toShape,
                    ),
                )
            }
        }
}
