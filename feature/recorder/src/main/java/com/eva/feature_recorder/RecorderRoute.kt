package com.eva.feature_recorder

import android.content.Intent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.navDeepLink
import com.eva.feature_recorder.screen.RecorderViewModel
import com.eva.feature_recorder.screen.VoiceRecorderScreen
import com.eva.foundation.navigation.NavDeepLinks
import com.eva.navigation.NavRoutes
import com.eva.navigation.animatedComposable
import com.eva.designsystem.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.designsystem.utils.UiEventsHandler

fun NavGraphBuilder.recorderRoute(navController: NavHostController) =
    animatedComposable<NavRoutes.VoiceRecorder>(
        deepLinks = listOf(
            navDeepLink {
                uriPattern = NavDeepLinks.RECORDER_DESTINATION_PATTERN
                action = Intent.ACTION_VIEW
            },
        ),
    ) {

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
            LocalSharedTransitionVisibilityScopeProvider provides this,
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
				onShowRecordings = dropUnlessResumed { navController.navigate(NavRoutes.VoiceRecordings) },
				onNavigateToBin = dropUnlessResumed { navController.navigate(NavRoutes.TrashRecordings) },
				onNavigateToSettings = dropUnlessResumed { navController.navigate(NavRoutes.AudioSettings) },
                onNavigateToTranscriptionSettings = dropUnlessResumed { navController.navigate(NavRoutes.TranscriptionSettings) },
			)
        }
    }
