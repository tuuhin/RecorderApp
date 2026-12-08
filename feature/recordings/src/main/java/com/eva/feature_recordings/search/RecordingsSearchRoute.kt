package com.eva.feature_recordings.search

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import com.eva.ui.navigation.BackArrow
import com.eva.ui.navigation.NavRoutes
import com.eva.ui.navigation.PlayerSubGraph
import com.eva.ui.navigation.animatedComposable
import com.eva.ui.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.ui.utils.UiEventsHandler

fun NavGraphBuilder.recordingsSearchRoute(controller: NavController) =
    animatedComposable<NavRoutes.SearchRecordings> {

        val lifecycleOwner = LocalLifecycleOwner.current

        val viewModel = hiltViewModel<SearchRecordingsViewmodel>()

        val categories by viewModel.categories.collectAsStateWithLifecycle()
        val searchResults by viewModel.recordings.collectAsStateWithLifecycle()
        val screenState by viewModel.searchState.collectAsStateWithLifecycle()

        // lifeCycleState
        val lifeCycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsStateWithLifecycle()

        UiEventsHandler(eventsFlow = viewModel::uiEvent)

        CompositionLocalProvider(LocalSharedTransitionVisibilityScopeProvider provides this) {
            SearchRecordingsScreen(
                state = screenState,
                categories = categories,
                searchResults = searchResults,
                onEvent = viewModel::onEvent,
                onSelectRecording = { record ->
                    if (lifeCycleState.isAtLeast(Lifecycle.State.RESUMED)) {
                        val audioRoute = PlayerSubGraph.AudioPlayerRoute(record.id, true)
                        controller.navigate(audioRoute)
                    }
                },
                navigation = { controller.BackArrow() },
            )
        }
    }
