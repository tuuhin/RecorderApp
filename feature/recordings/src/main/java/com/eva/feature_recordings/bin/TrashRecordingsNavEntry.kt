package com.eva.feature_recordings.bin

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.eva.designsystem.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.designsystem.utils.UiEventsHandler
import com.eva.feature_recordings.handlers.DeleteItemRequestHandler
import com.eva.navigation.NavDestinations
import com.eva.navigation.PlayerNavDestinations
import com.eva.navigation.builder.NavDestinationBuilder
import com.eva.navigation.composables.BackArrow
import javax.inject.Inject

internal class TrashRecordingsNavEntry @Inject constructor() : NavDestinationBuilder {

    override fun EntryProviderScope<NavKey>.navEntry(backStack: NavBackStack<NavKey>) =
        entry<NavDestinations.TrashRecordings> {
            val viewModel = hiltViewModel<RecordingsBinViewmodel>()

            DeleteItemRequestHandler(
                eventsFlow = viewModel::deleteRequestEvent,
                onResult = viewModel::onScreenEvent,
            )

            UiEventsHandler(eventsFlow = viewModel::uiEvent)

            val recordings by viewModel.trashRecordings.collectAsStateWithLifecycle()
            val isLoaded by viewModel.isLoaded.collectAsStateWithLifecycle()

            CompositionLocalProvider(LocalSharedTransitionVisibilityScopeProvider provides LocalNavAnimatedContentScope.current) {
                RecordingsBinScreen(
                    isRecordingsLoaded = isLoaded,
                    recordings = recordings,
                    onEvent = viewModel::onScreenEvent,
                    onNavigateToPlayer = { recording -> backStack.add(PlayerNavDestinations.SimplePlayerRoute(mediaURI = recording.fileUri)) },
                    navigation = { BackArrow(backStack) },
                )
            }
        }
}
