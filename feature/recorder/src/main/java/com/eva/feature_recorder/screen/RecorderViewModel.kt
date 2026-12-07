package com.eva.feature_recorder.screen

import androidx.lifecycle.viewModelScope
import com.eva.datastore.domain.models.TranscriptionSettings
import com.eva.datastore.domain.repository.TranscriptionSettingsRepo
import com.eva.recorder.domain.RecorderActionHandler
import com.eva.recorder.domain.RecorderServiceBinder
import com.eva.recorder.domain.models.RecorderAction
import com.eva.recorder.domain.models.RecorderState
import com.eva.transcribe_core.domain.models.TranscriptionResult
import com.eva.transcribe_models.domain.models.STTModel
import com.eva.transcribe_models.domain.repository.STTModelsRepository
import com.eva.ui.viewmodel.AppViewModel
import com.eva.ui.viewmodel.UIEvents
import com.eva.utils.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime

@HiltViewModel
internal class RecorderViewModel @Inject constructor(
    private val handler: RecorderActionHandler,
    private val recorderService: RecorderServiceBinder,
    transcriptionSettings: TranscriptionSettingsRepo,
    sttModelsRepository: STTModelsRepository,
) : AppViewModel() {

    private val _uiEvents = MutableSharedFlow<UIEvents>()
    override val uiEvent: SharedFlow<UIEvents>
        get() = _uiEvents.onStart { observeRecordingWarnings() }
            .shareIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5_000L), replay = 1)

    val isServiceReady: StateFlow<Boolean> = recorderService.isConnectionReady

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


    @OptIn(ExperimentalCoroutinesApi::class)
    val transcriptionsResult = recorderService.recorderState
        .flatMapLatest { state ->
            if (!state.isRecording) flowOf(TranscriptionResult.Idle)
            else recorderService.transcriptions
                .filterNot { it is TranscriptionResult.Success && !it.isRealtime }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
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

    fun onAction(action: RecorderAction) {

        when (val resource = handler.onRecorderAction(action)) {
            is Resource.Error -> viewModelScope.launch {
                val message = resource.error.message ?: resource.message ?: ""
                _uiEvents.emit(UIEvents.ShowToast(message))
            }

            else -> {}
        }
    }


    fun onEvent(event: RecorderScreenEvent) {
        when (event) {
            RecorderScreenEvent.BindRecorderService -> recorderService.bindToService()
            RecorderScreenEvent.UnBindRecorderService -> recorderService.unBindService()
        }
    }

    private fun observeRecordingWarnings() {
        // observe the recording warnings and emit it on a toast
        recorderService.recorderWarnings()
            .onEach { _uiEvents.emit(UIEvents.ShowToast(it)) }
            .launchIn(viewModelScope)
    }

    override fun onCleared() {
        recorderService.unBindService()
        recorderService.cleanUp()
    }
}
