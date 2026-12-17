package com.eva.feature_recordings.bin

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import com.eva.feature_recordings.handlers.DeleteItemRequestHandler
import com.eva.navigation.BackArrow
import com.eva.navigation.NavRoutes
import com.eva.navigation.animatedComposable
import com.eva.designsystem.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.designsystem.utils.UiEventsHandler

fun NavGraphBuilder.trashRecordingsRoute(controller: NavController) =
	animatedComposable<NavRoutes.TrashRecordings> {

		val viewModel = hiltViewModel<RecordingsBinViewmodel>()

		DeleteItemRequestHandler(
			eventsFlow = viewModel::deleteRequestEvent,
			onResult = viewModel::onScreenEvent
		)

		UiEventsHandler(eventsFlow = viewModel::uiEvent)

		val recordings by viewModel.trashRecordings.collectAsStateWithLifecycle()
		val isLoaded by viewModel.isLoaded.collectAsStateWithLifecycle()

		CompositionLocalProvider(LocalSharedTransitionVisibilityScopeProvider provides this) {
			RecordingsBinScreen(
				isRecordingsLoaded = isLoaded,
				recordings = recordings,
				onScreenEvent = viewModel::onScreenEvent,
                navigation = { controller.BackArrow() },
			)
		}
	}
