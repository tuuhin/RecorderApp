package com.eva.feature_recordings.search

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.eva.designsystem.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.designsystem.utils.UiEventsHandler
import com.eva.navigation.NavDestinations
import com.eva.navigation.PlayerNavDestinations
import com.eva.navigation.builder.NavDestinationBuilder
import com.eva.navigation.composables.BackArrow
import javax.inject.Inject

internal class RecordingsSearchNavEntry @Inject constructor() : NavDestinationBuilder {

    override fun EntryProviderScope<NavKey>.navEntry(backStack: NavBackStack<NavKey>) =
        entry<NavDestinations.SearchRecordings> {
            val lifecycleOwner = LocalLifecycleOwner.current

            val viewModel = hiltViewModel<SearchRecordingsViewmodel>()

            val categories by viewModel.categories.collectAsStateWithLifecycle()
            val searchResults by viewModel.recordings.collectAsStateWithLifecycle()
            val screenState by viewModel.searchState.collectAsStateWithLifecycle()

            // lifeCycleState
            val lifeCycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsStateWithLifecycle()

            UiEventsHandler(eventsFlow = viewModel::uiEvent)

            CompositionLocalProvider(LocalSharedTransitionVisibilityScopeProvider provides LocalNavAnimatedContentScope.current) {
                SearchRecordingsScreen(
                    state = screenState,
                    categories = categories,
                    searchResults = searchResults,
                    onEvent = viewModel::onEvent,
                    onSelectRecording = { record ->
                        if (lifeCycleState.isAtLeast(Lifecycle.State.RESUMED)) {
                            val audioRoute = PlayerNavDestinations.AudioPlayerRoute(record.id, true)
                            backStack.add(audioRoute)
                        }
                    },
                    navigation = { BackArrow(backStack) },
                )
            }
        }
}
