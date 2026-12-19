package com.eva.feature_recordings.recordings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.eva.feature_recordings.handlers.TrashItemRequestHandler
import com.eva.navigation.BackArrow
import com.eva.navigation.NavDestinationBuilder
import com.eva.navigation.NavDialogs
import com.eva.navigation.NavRoutes
import com.eva.navigation.PlayerSubGraph
import com.eva.designsystem.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.designsystem.utils.UiEventsHandler
import javax.inject.Inject

internal class RecordingsNavEntry @Inject constructor() : NavDestinationBuilder {

    override fun EntryProviderScope<NavKey>.navEntry(backStack: NavBackStack<NavKey>) =
        entry<NavRoutes.VoiceRecordings> {

            val lifecycleOwner = LocalLifecycleOwner.current

            val viewModel = hiltViewModel<RecordingsViewmodel>()

            TrashItemRequestHandler(
                eventsFlow = viewModel::trashRequestEvent,
                onResult = viewModel::onScreenEvent,
            )

            UiEventsHandler(eventsFlow = viewModel::uiEvent)

            val recordings by viewModel.recordings.collectAsStateWithLifecycle()
            val isRecordingsLoaded by viewModel.isLoaded.collectAsStateWithLifecycle()
            val sortInfo by viewModel.sortInfo.collectAsStateWithLifecycle()
            val categories by viewModel.categories.collectAsStateWithLifecycle()
            val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()

            // lifeCycleState
            val lifeCycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsStateWithLifecycle()

            CompositionLocalProvider(LocalSharedTransitionVisibilityScopeProvider provides LocalNavAnimatedContentScope.current) {
                RecordingsScreen(
                    isRecordingsLoaded = isRecordingsLoaded,
                    recordings = recordings,
                    categories = categories,
                    sortInfo = sortInfo,
                    selectedCategory = selectedCategory,
                    onScreenEvent = viewModel::onScreenEvent,
                    onNavigateToBin = dropUnlessResumed {
                        backStack.add(NavRoutes.TrashRecordings)
                    },
                    onNavigateToSearch = dropUnlessResumed {
                        backStack.add(NavRoutes.SearchRecordings)
                    },
                    onNavigationToCategories = dropUnlessResumed {
                        backStack.add(NavRoutes.ManageCategories)
                    },
                    onRecordingSelect = { record ->
                        if (lifeCycleState.isAtLeast(Lifecycle.State.RESUMED)) {
                            val audioRoute = PlayerSubGraph.AudioPlayerRoute(record.id, true)
                            backStack.add(audioRoute)
                        }
                    },
                    onShowRenameDialog = { record ->
                        if (lifeCycleState.isAtLeast(Lifecycle.State.RESUMED) && record != null) {
                            val dialog = NavDialogs.RenameRecordingDialog(record.id)
                            backStack.add(dialog)
                        }
                    },
                    onMoveToCategory = { collection ->
                        if (lifeCycleState.isAtLeast(Lifecycle.State.RESUMED) && collection.isNotEmpty()) {
                            val recordingIds = collection.map { it.id }
                            val route = NavRoutes.SelectRecordingCategoryRoute(recordingIds)
                            backStack.add(route)
                        }
                    },
                    navigation = { BackArrow(backStack) },
                )
            }
        }
}
