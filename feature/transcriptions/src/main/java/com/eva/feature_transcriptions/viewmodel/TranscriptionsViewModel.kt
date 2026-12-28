package com.eva.feature_transcriptions.viewmodel

import androidx.lifecycle.viewModelScope
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.datastore.domain.repository.TranscriptionSettingsRepo
import com.eva.designsystem.viewmodel.AppViewModel
import com.eva.designsystem.viewmodel.UIEvents
import com.eva.feature_transcriptions.state.TranscriptionContentState
import com.eva.feature_transcriptions.state.TranscriptionGenerationState
import com.eva.feature_transcriptions.state.TranscriptionsEvents
import com.eva.foundation.result.Resource
import com.eva.interactions.domain.ShareRecordingsUtil
import com.eva.recordings.domain.models.AudioFileModel
import com.eva.recordings.domain.provider.PlayerFileProvider
import com.eva.transcribe_models.domain.models.STTModel
import com.eva.transcribe_models.domain.models.STTModelState
import com.eva.transcribe_models.domain.repository.STTModelsRepository
import com.eva.transcribe_offline.domain.exports.TranscriptionExportRepository
import com.eva.transcribe_offline.domain.models.TranscriptionExportFormat
import com.eva.transcribe_offline.domain.provider.RecordingsTranscriptionProvider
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
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterIsInstance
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
    private val transcriptionExportRepository: TranscriptionExportRepository,
    private val shareRecordingsUtil: ShareRecordingsUtil,
    private val playerFileProvider: PlayerFileProvider,
    private val analyticsManager: AnalyticsManager,
) : AppViewModel() {

    override val uiEvent: SharedFlow<UIEvents>
        field = MutableSharedFlow<UIEvents>()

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
            TranscriptionsEvents.OnDeleteClicked -> deleteTranscription()
            is TranscriptionsEvents.OnConfirmGeneration -> startGeneration(event.modelId, "confirm")
            TranscriptionsEvents.OnCancelGeneration -> {
                generationController.cancelWork(audioId)
                analyticsManager.track(event = AnalyticsEvent.TranscriptionCancelled)
            }

            TranscriptionsEvents.OnRetryGeneration -> startGeneration(_selectedModelId.value, "retry")
            is TranscriptionsEvents.OnExportConfirmed -> exportTranscription(event.format, event.fileName)
        }
    }

    private fun exportTranscription(format: TranscriptionExportFormat, fileName: String) = viewModelScope.launch {
        val contentState = _contentState.value as? TranscriptionContentState.Content

        val transcription = contentState
            ?.transcription
            ?.takeIf { model -> model.blocks.any { it.text.isNotBlank() } }
            ?: return@launch

        val fileName = fileName.trim().ifBlank { contentState.fileModel.title }
        if (fileName.isBlank()) return@launch

        val uri = transcriptionExportRepository.invoke(transcription, format, fileName)
        if (uri == null) {
            uiEvent.emit(UIEvents.ShowSnackBar("Unable to export transcription"))
            return@launch
        }
        val result = shareRecordingsUtil.shareFile(uri, format.mimeType)
        result.onSuccess {
            analyticsManager.track(
                event = AnalyticsEvent.TranscriptionExported,
                properties = mapOf(AnalyticsProperty.Format to format.name.lowercase()),
            )
        }
        result.onFailure { err ->
            val message = err.message ?: "Unable to share transcription"
            uiEvent.emit(UIEvents.ShowSnackBar(message))
        }
    }

    private fun onLoadTranscriptions() = viewModelScope.launch {

        val fileModelFlow = playerFileProvider.getAudioFileFromIdFlow(audioId)
            .filterIsInstance<Resource.Success<AudioFileModel, Exception>>()
            .map { it.data }
            .distinctUntilChangedBy { it.id }

        val transcriptionsFlow = transcriptionsProvider.transcriptionForRecording(audioId)

        combine(transcriptionsFlow, fileModelFlow) { transcriptions, file ->
            val state = when (transcriptions) {
                is Resource.Success -> TranscriptionContentState.Content(transcriptions.data, file)
                is Resource.Error -> TranscriptionContentState.NoTranscription
                Resource.Loading -> TranscriptionContentState.Loading
            }
            _contentState.update { state }
        }
            .catch { uiEvent.tryEmit(UIEvents.ShowToast("Cannot read any results")) }
            .launchIn(this)
    }

    private fun onLoadSttModels() = viewModelScope.launch {
        sttModelsRepository.readAllSSTModels()
            .catch { uiEvent.tryEmit(UIEvents.ShowToast("Cannot fetch models list")) }
            .onEach { resource ->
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
        transcriptionSettingsRepo.settingsFlow
            .catch { uiEvent.tryEmit(UIEvents.ShowToast("Failed to read model")) }
            .onEach { settings ->
                _selectedModelId.value = settings.modelId
            }.launchIn(this)
    }

    private fun startGeneration(modelId: String?, source: String) {
        if (modelId == null) return
        analyticsManager.track(
            event = AnalyticsEvent.TranscriptionStarted,
            properties = mapOf(
                AnalyticsProperty.ModelId to modelId,
                AnalyticsProperty.Source to source,
            ),
        )
        _selectedModelId.value = modelId
        generationController.startWorker(audioId, modelId)
    }

    private fun deleteTranscription() = viewModelScope.launch {
        transcriptionsProvider.deleteTranscription(audioId).fold(
            onSuccess = {
                analyticsManager.track(event = AnalyticsEvent.TranscriptionDeleted)
                uiEvent.emit(UIEvents.ShowSnackBar("Transcription deleted"))
            },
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
