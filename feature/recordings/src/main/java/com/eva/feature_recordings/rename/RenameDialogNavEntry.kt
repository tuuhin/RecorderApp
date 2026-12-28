package com.eva.feature_recordings.rename

import androidx.compose.runtime.getValue
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.DialogSceneStrategy
import com.eva.designsystem.utils.UiEventsHandler
import com.eva.feature_recordings.handlers.RenameItemRequestHandler
import com.eva.feature_recordings.rename.viewmodels.RenameDialogViewModel
import com.eva.feature_recordings.rename.viewmodels.RenameViewmodelFactory
import com.eva.navigation.NavDialogs
import com.eva.navigation.builder.NavDestinationBuilder
import javax.inject.Inject

internal class RenameDialogNavEntry @Inject constructor() : NavDestinationBuilder {

    override fun EntryProviderScope<NavKey>.navEntry(backStack: NavBackStack<NavKey>) =
        entry<NavDialogs.RenameRecordingDialog>(
            metadata = DialogSceneStrategy.dialog(
                DialogProperties(
                    dismissOnClickOutside = false,
                    dismissOnBackPress = false,
                ),
            ),
        ) { route ->

            val viewModel = hiltViewModel<RenameDialogViewModel, RenameViewmodelFactory>(
                creationCallback = { factory -> factory.create(route.recordingId) },
            )
            val renameState by viewModel.renameState.collectAsStateWithLifecycle()

            RenameItemRequestHandler(
                onWriteAccessChange = viewModel::onEvent,
                permissionEventDeferred = viewModel::permissionEvent,
            )

            UiEventsHandler(
                eventsFlow = viewModel::uiEvent,
                onNavigateBack = dropUnlessResumed { backStack.removeLastOrNull() },
            )

            RenameRecordingsDialogContent(
                state = renameState,
                onEvent = viewModel::onEvent,
                onDismissRequest = dropUnlessResumed { backStack.removeLastOrNull() },
            )
        }
}
