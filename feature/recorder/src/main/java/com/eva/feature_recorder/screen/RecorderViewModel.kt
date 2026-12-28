package com.eva.feature_recorder.screen

import android.os.Build
import androidx.lifecycle.viewModelScope
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.datastore.domain.models.TranscriptionSettings
import com.eva.datastore.domain.repository.TranscriptionSettingsRepo
import com.eva.designsystem.viewmodel.AppViewModel
import com.eva.designsystem.viewmodel.UIEvents
import com.eva.foundation.result.Resource
import com.eva.recorder.domain.RecorderActionHandler
import com.eva.recorder.domain.RecorderServiceBinder
import com.eva.recorder.domain.models.RecorderAction
import com.eva.recorder.domain.models.RecorderState
import com.eva.transcribe_core.domain.models.TranscriptionResult
import com.eva.transcribe_models.domain.models.STTModel
import com.eva.transcribe_models.domain.repository.STTModelsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime

@HiltViewModel
internal class RecorderViewModel @Inject constructor(
    private val handler: RecorderActionHandler,
    private val recorderService: RecorderServiceBinder,
    transcriptionSettings: TranscriptionSettingsRepo,
    sttModelsRepository: STTModelsRepository,
    private val analyticsManager: AnalyticsManager,
) : AppViewModel() {

    override val uiEvent: SharedFlow<UIEvents>
        field = MutableSharedFlow<UIEvents>()

    val isServiceReady: StateFlow<Boolean> = recorderService.isConnectionReady
        .onStart { observeRecordingWarnings() }
        .stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = false)

    val recorderState = recorderService.recorderState
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(10_000),
            initialValue = RecorderState.IDLE,
        )

    val recorderTime = recorderService.recorderTimer
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(10_000),
            initialValue = LocalTime(0, 0),
        )

    val bookMarksSet = recorderService.bookMarkTimes
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(10_000),
            initialValue = emptySet(),
        )

    val recordingPoints = recorderService.amplitudes
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(10_000),
            initialValue = emptyList(),
        )


    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    val transcriptionsResult = recorderService.recorderState
        .flatMapLatest { state ->
            if (!state.isRecording) flowOf(TranscriptionResult.Idle)
            else recorderService.transcriptions
                .filterNot { it is TranscriptionResult.Success && !it.isRealtime }
                .sample(TRANSCRIPTION_UI_SAMPLE_PERIOD_MS)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = TranscriptionResult.Idle,
        )

    val transcribeSettings = transcriptionSettings.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = TranscriptionSettings(),
        )

    private val sttModelsFlow = combine(
        sttModelsRepository.readAllSSTModels(),
        sttModelsRepository.readLegacySTTModels(),
    ) { new, legacy ->
        if (new is Resource.Success && legacy is Resource.Success) {
            new.data + legacy.data
        } else return@combine emptyList()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedTranscriptionModel: StateFlow<STTModel?> = transcribeSettings
        .map { it.modelId }
        .distinctUntilChanged()
        .flatMapLatest { modelId ->
            if (modelId == null) flowOf(null)
            else sttModelsFlow.map { allModels -> allModels.find { it.modelId == modelId } }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = null,
        )

    fun onEvent(event: RecorderScreenEvent) {
        when (event) {
            RecorderScreenEvent.BindRecorderService -> recorderService.bindToService()
            RecorderScreenEvent.UnBindRecorderService -> recorderService.unBindService()
            RecorderScreenEvent.OnPermissionRequested -> onPermissionsRequested()
            is RecorderScreenEvent.OnPermissionResults -> onPermissionResult(
                event.isMicGranted,
                event.isNotificationGranted,
            )
        }
    }

    fun onAction(action: RecorderAction) = when (val resource = handler.onRecorderAction(action)) {
        is Resource.Success -> trackActionSuccess(action)

        is Resource.Error -> {
            val message = resource.message ?: resource.error.message ?: ""
            trackFailedActionsAndShowMessage(message, action)
        }

        else -> {}
    }

    private fun trackFailedActionsAndShowMessage(message: String, action: RecorderAction) = viewModelScope.launch {
        analyticsManager.track(
            event = AnalyticsEvent.RecordingFailed,
            properties = mapOf(
                AnalyticsProperty.Action to action.action,
                AnalyticsProperty.Reason to "action_failed",
            ),
        )
        uiEvent.emit(UIEvents.ShowToast(message))
    }

    private fun trackActionSuccess(action: RecorderAction) {
        when (action) {
            RecorderAction.StartRecorderAction -> analyticsManager.track(AnalyticsEvent.RecordingStarted)
            RecorderAction.PauseRecorderAction -> analyticsManager.track(AnalyticsEvent.RecordingPaused)
            RecorderAction.ResumeRecorderAction -> analyticsManager.track(AnalyticsEvent.RecordingResumed)
            RecorderAction.StopRecorderAction -> analyticsManager.track(AnalyticsEvent.RecordingStopped)
            RecorderAction.CancelRecorderAction -> analyticsManager.track(AnalyticsEvent.RecordingCancelled)
            RecorderAction.AddBookMarkAction -> analyticsManager.track(
                AnalyticsEvent.BookmarkCreated,
                mapOf(AnalyticsProperty.Source to "recorder"),
            )
        }
    }


    private fun onPermissionResult(isMicGranted: Boolean, isNotificationGranted: Boolean?) {
        val micEvent = if (isMicGranted) AnalyticsEvent.MicrophonePermissionGranted
        else AnalyticsEvent.MicrophonePermissionDenied
        analyticsManager.track(micEvent)

        if (isNotificationGranted != null) {
            val notificationEvent = if (isNotificationGranted) AnalyticsEvent.NotificationPermissionGranted
            else AnalyticsEvent.NotificationPermissionDenied
            analyticsManager.track(notificationEvent)
        }
    }


    private fun onPermissionsRequested() {
        analyticsManager.track(AnalyticsEvent.MicrophonePermissionRequested)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            analyticsManager.track(AnalyticsEvent.NotificationPermissionRequested)
        }
    }

    private fun observeRecordingWarnings() {
        // observe the recording warnings and emit it on a toast
        recorderService.recorderWarnings()
            .catch { uiEvent.tryEmit(UIEvents.ShowToast("Cannot read wearings")) }
            .onEach { uiEvent.emit(UIEvents.ShowToast(it)) }
            .launchIn(viewModelScope)
    }

    override fun onCleared() {
        recorderService.unBindService()
        recorderService.cleanUp()
    }

    companion object {
        private val TRANSCRIPTION_UI_SAMPLE_PERIOD_MS = 200.milliseconds
    }
}
