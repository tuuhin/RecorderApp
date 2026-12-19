package com.eva.feature_recordings.rename

import androidx.compose.runtime.getValue
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.dialog
import androidx.navigation.toRoute
import com.eva.feature_recordings.handlers.RenameItemRequestHandler
import com.eva.navigation.NavDialogs
import com.eva.designsystem.utils.UiEventsHandler

fun NavGraphBuilder.renameRecordingDialog(controller: NavController) =
	dialog<NavDialogs.RenameRecordingDialog>(
		dialogProperties = DialogProperties(
			dismissOnClickOutside = false,
			dismissOnBackPress = false
		),
	) { entry ->

		val route = entry.toRoute<NavDialogs.RenameRecordingDialog>()
		val viewModel = hiltViewModel<RenameDialogViewModel, RenameDialogViewModel.Factory>(
			creationCallback = { factory -> factory.create(route) },
		)
		val renameState by viewModel.renameState.collectAsStateWithLifecycle()

		RenameItemRequestHandler(
			onWriteAccessChange = viewModel::onEvent,
			permissionEventDeferred = viewModel::permissionEvent
		)

		UiEventsHandler(
			eventsFlow = viewModel::uiEvent,
			onNavigateBack = dropUnlessResumed(block = controller::popBackStack)
		)

		RenameRecordingsDialogContent(
			state = renameState,
			onEvent = viewModel::onEvent,
			onDismissRequest = dropUnlessResumed(block = controller::popBackStack),
		)
	}