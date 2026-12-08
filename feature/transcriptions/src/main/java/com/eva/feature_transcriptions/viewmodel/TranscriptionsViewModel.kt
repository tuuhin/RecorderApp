package com.eva.feature_transcriptions.viewmodel

import androidx.lifecycle.viewModelScope
import com.eva.datastore.domain.repository.TranscriptionSettingsRepo
import com.eva.feature_transcriptions.state.TranscriptionContentState
import com.eva.feature_transcriptions.state.TranscriptionGenerationState
import com.eva.feature_transcriptions.state.TranscriptionsEvents
import com.eva.transcribe_models.domain.models.STTModel
import com.eva.transcribe_models.domain.models.STTModelState
import com.eva.transcribe_models.domain.repository.STTModelsRepository
import com.eva.transcribe_offline.domain.provider.RecordingsTranscriptionProvider
import com.eva.ui.viewmodel.AppViewModel
import com.eva.ui.viewmodel.UIEvents
import com.eva.utils.Resource
import com.eva.worker.controller.TranscriptionGenerationController
import com.eva.worker.domain.WorkResource
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = TranscriptionsViewmodelFactory::class)
internal class TranscriptionsViewModel @AssistedInject constructor(
    @Assisted private val audioId: Long,
    private val sttModelsRepository: STTModelsRepository,
    private val transcriptionsProvider: RecordingsTranscriptionProvider,
    private val transcriptionSettingsRepo: TranscriptionSettingsRepo,
    private val generationController: TranscriptionGenerationController,
) : AppViewModel() {

    override val uiEvent: SharedFlow<UIEvents>
        field = MutableSharedFlow<UIEvents>()

    val isModelSheetVisible: StateFlow<Boolean>
        field = MutableStateFlow(false)

    private val _selectedModelId = MutableStateFlow<String?>(null)

    private val _installedModels = MutableStateFlow<List<STTModel>>(emptyList())
    val installedModels = _installedModels
        .onStart {
            onLoadSttModels()
            onSetSelectedModelId()
        }
        .map { it.toImmutableList() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = persistentListOf(),
        )

    private val _contentState = MutableStateFlow<TranscriptionContentState>(TranscriptionContentState.Loading)
    val contentState = _contentState.onStart { onLoadTranscriptions() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(8_000L),
            initialValue = TranscriptionContentState.Loading,
        )

    val selectedModel: StateFlow<STTModel?> = combine(_selectedModelId, installedModels) { modelId, models ->
        if (modelId == null) return@combine null
        models.find { it.modelId == modelId }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(10_000L),
        initialValue = null,
    )

    val generationState: StateFlow<TranscriptionGenerationState> = generationController
        .observeWorker(audioId)
        .map { resource -> resource.toGenerationState() }
        .onEach { state ->
            if (state is TranscriptionGenerationState.Failed) {
                val message = state.reason ?: "Transcription failed"
                uiEvent.tryEmit(UIEvents.ShowSnackBar(message))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = TranscriptionGenerationState.Idle,
        )


    fun onEvent(event: TranscriptionsEvents) {
        when (event) {
            TranscriptionsEvents.OnGenerateClicked, TranscriptionsEvents.OnRegenerateClicked -> showModelSheet()
            TranscriptionsEvents.OnDeleteClicked -> deleteTranscription()

            is TranscriptionsEvents.OnModelSelected -> _selectedModelId.value = event.model.modelId
            TranscriptionsEvents.OnSheetDismissed -> isModelSheetVisible.value = false
            TranscriptionsEvents.OnConfirmGeneration -> startGeneration(_selectedModelId.value)
            TranscriptionsEvents.OnCancelGeneration -> generationController.cancelWork(audioId)
            TranscriptionsEvents.OnRetryGeneration -> {
                val modelId = _selectedModelId.value
                startGeneration(modelId)
            }

            TranscriptionsEvents.OnOpenSettings -> isModelSheetVisible.value = false
        }
    }

    private fun onLoadTranscriptions() = viewModelScope.launch {
        transcriptionsProvider.transcriptionForRecording(audioId)
            .onEach { res ->
                val state = when (res) {
                    is Resource.Success -> TranscriptionContentState.Content(res.data)
                    is Resource.Error -> TranscriptionContentState.NoTranscription
                    Resource.Loading -> TranscriptionContentState.Loading
                }
                _contentState.update { state }
            }
            .launchIn(this)

    }

    private fun onLoadSttModels() = viewModelScope.launch {
        sttModelsRepository.readAllSSTModels().onEach { resource ->
            when (resource) {
                is Resource.Success -> {
                    val models = resource.data.filter { model ->
                        !model.isLegacyModel && model.state in setOf(
                            STTModelState.DOWNLOADED,
                            STTModelState.UPDATE_AVAILABLE,
                        )
                    }
                    _installedModels.update { models }
                }

                is Resource.Error -> {
                    val message = resource.message ?: resource.error.message
                    ?: "Unable to load transcription models"
                    uiEvent.emit(UIEvents.ShowSnackBar(message))
                }

                Resource.Loading -> {}
            }
        }.launchIn(this)
    }

    private fun onSetSelectedModelId() = viewModelScope.launch {
        transcriptionSettingsRepo.settingsFlow.onEach { settings ->
            _selectedModelId.value = settings.modelId
        }.launchIn(this)
    }

    private fun showModelSheet() {
        isModelSheetVisible.value = true
    }

    private fun startGeneration(modelId: String?) {
        if (modelId == null) {
            showModelSheet()
            return
        }
        generationController.startWorker(audioId, modelId)
        isModelSheetVisible.value = false
    }

    private fun deleteTranscription() = viewModelScope.launch {
        transcriptionsProvider.deleteTranscription(audioId).fold(
            onSuccess = { uiEvent.emit(UIEvents.ShowSnackBar("Transcription deleted")) },
            onFailure = { error ->
                uiEvent.emit(UIEvents.ShowSnackBar(error.message ?: "Unable to delete transcription"))
            },
        )
    }

}

private fun WorkResource?.toGenerationState(): TranscriptionGenerationState = when (this) {
    null, is WorkResource.Success -> TranscriptionGenerationState.Idle
    is WorkResource.Enqueued -> TranscriptionGenerationState.Enqueued
    is WorkResource.Blocked -> TranscriptionGenerationState.Blocked
    is WorkResource.Running -> TranscriptionGenerationState.Running(progress = { progress })
    is WorkResource.Failed -> TranscriptionGenerationState.Failed(
        reason = reason.takeIf(String::isNotBlank) ?: error?.message,
    )

    is WorkResource.Canceled -> TranscriptionGenerationState.Canceled
}
