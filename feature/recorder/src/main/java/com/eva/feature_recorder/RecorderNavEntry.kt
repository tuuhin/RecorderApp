package com.eva.feature_recorder

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.eva.feature_recorder.screen.RecorderViewModel
import com.eva.feature_recorder.screen.VoiceRecorderScreen
import com.eva.navigation.NavDestinationBuilder
import com.eva.navigation.NavRoutes
import com.eva.designsystem.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.designsystem.utils.UiEventsHandler
import javax.inject.Inject

internal class RecorderNavEntry @Inject constructor() : NavDestinationBuilder {

	override fun EntryProviderScope<NavKey>.navEntry(backStack: NavBackStack<NavKey>) =
		entry<NavRoutes.VoiceRecorder> {

			val viewModel = hiltViewModel<RecorderViewModel>()

			val isRecorderReady by viewModel.isServiceReady.collectAsStateWithLifecycle()
			val recorderState by viewModel.recorderState.collectAsStateWithLifecycle()
			val recorderTimer by viewModel.recorderTime.collectAsStateWithLifecycle()
			val bookMarksSet by viewModel.bookMarksSet.collectAsStateWithLifecycle()
			val recordingPoints by viewModel.recordingPoints.collectAsStateWithLifecycle()
			val transcriptionsResult by viewModel.transcriptionsResult.collectAsStateWithLifecycle()
			val transcriptionSettings by viewModel.transcribeSettings.collectAsStateWithLifecycle()
			val selectedModel by viewModel.selectedTranscriptionModel.collectAsStateWithLifecycle()

			UiEventsHandler(eventsFlow = viewModel::uiEvent)

			CompositionLocalProvider(
				LocalSharedTransitionVisibilityScopeProvider provides LocalNavAnimatedContentScope.current,
			) {
				VoiceRecorderScreen(
					isRecorderReady = isRecorderReady,
					recorderState = recorderState,
					transcriptions = transcriptionsResult,
					transcriptionSettings = transcriptionSettings,
					selectedModel = selectedModel,
					recorderTimer = { recorderTimer },
					bookMarksSetDeferred = { bookMarksSet },
					deferredRecordingPoints = { recordingPoints },
					onRecorderAction = viewModel::onAction,
					onScreenEvent = viewModel::onEvent,
					onShowRecordings = dropUnlessResumed { backStack.add(NavRoutes.VoiceRecordings) },
					onNavigateToBin = dropUnlessResumed { backStack.add(NavRoutes.TrashRecordings) },
					onNavigateToSettings = dropUnlessResumed { backStack.add(NavRoutes.AudioSettings) },
					onNavigateToTranscriptionSettings = dropUnlessResumed { backStack.add(NavRoutes.TranscriptionSettings) },
				)
			}
		}
}
