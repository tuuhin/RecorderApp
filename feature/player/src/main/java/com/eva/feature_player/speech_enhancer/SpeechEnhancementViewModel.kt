package com.eva.feature_player.speech_enhancer

import androidx.lifecycle.viewModelScope
import com.eva.datastore.domain.models.SpeechEnhancementSettings
import com.eva.datastore.domain.repository.SpeechEnhancementSettingsRepo
import com.eva.feature_player.speech_enhancer.state.SpeechEnhancerEvents
import com.eva.feature_player.speech_enhancer.state.SpeechEnhancerUIState
import com.eva.feature_player.speech_enhancer.state.SpeechModelDownloadState
import com.eva.speech_enhancements.model_manager.SpeechModelManager
import com.eva.speech_enhancements.model_manager.data.SpeechEnhancerModelMetadata
import com.eva.speech_enhancements.model_manager.data.SpeechModelInstalledState
import com.eva.ui.viewmodel.AppViewModel
import com.eva.ui.viewmodel.UIEvents
import com.eva.worker.controller.SpeechModelDownloadController
import com.eva.worker.domain.WorkResource
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
internal class SpeechEnhancementViewModel @Inject constructor(
    private val modelManager: SpeechModelManager,
    private val enhancerSettingsRepo: SpeechEnhancementSettingsRepo,
    private val downloadController: SpeechModelDownloadController,
) : AppViewModel() {

    override val uiEvent: SharedFlow<UIEvents>
        field = MutableSharedFlow<UIEvents>()

    private val _modelStatus = MutableStateFlow(SpeechModelInstalledState.MISSING)
    private val _modelInfo = MutableStateFlow<SpeechEnhancerModelMetadata?>(null)
    private val _downloadState = MutableStateFlow<WorkResource?>(null)

    private val speechEnhancementSettings = enhancerSettingsRepo.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SpeechEnhancementSettings(),
        )

    val uiState = combine(
        speechEnhancementSettings,
        _modelStatus,
        _modelInfo,
        _downloadState.map { it.toDownloadState() },
    ) { settings, status, info, download ->
        SpeechEnhancerUIState(
            settings = settings,
            modelStatus = status,
            modelInfo = info,
            downloadState = download,
        )
    }.onStart {
        refreshModelState()
        informModelAbsentOrCorrupted()
        observeOngoingDownloads()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SpeechEnhancerUIState(),
    )

    private var _downloadJob: Job? = null

    fun onEvent(event: SpeechEnhancerEvents) {
        when (event) {
            SpeechEnhancerEvents.OnToggleEnhancement -> onToggleEnhancement()
            is SpeechEnhancerEvents.OnSelectPreset -> viewModelScope.launch {
                enhancerSettingsRepo.onUpdatePresetId(event.preset.presetId)
            }

            is SpeechEnhancerEvents.OnCustomStrengthChange -> viewModelScope.launch {
                enhancerSettingsRepo.onUpdateCustomStrength(event.strength)
            }

            is SpeechEnhancerEvents.OnCustomAdaptiveChange -> viewModelScope.launch {
                enhancerSettingsRepo.onUpdateCustomAdaptive(event.adaptive)
            }

            SpeechEnhancerEvents.OnDownloadModel -> onStartDownload()
            SpeechEnhancerEvents.OnCancelDownload -> onCancelDownload()
            SpeechEnhancerEvents.OnDeleteModel -> onDeleteModel()
        }
    }

    private fun onToggleEnhancement() = viewModelScope.launch {
        val nextEnabled = !speechEnhancementSettings.value.isEnabled
        if (nextEnabled && _modelStatus.value != SpeechModelInstalledState.VALID) {
            val event = UIEvents.ShowSnackBar("Speech enhancement model is not available, download it first")
            uiEvent.emit(event)
            return@launch
        }
        enhancerSettingsRepo.onEnableOrDisable(nextEnabled)
    }

    private fun onStartDownload() = viewModelScope.launch {
        if (_downloadState.value is WorkResource.Running || _downloadState.value is WorkResource.Enqueued) return@launch

        val workId = downloadController.startWorker()

        // cancel the previous observer and call to the new one
        _downloadJob?.cancel()
        _downloadJob = downloadController.observeWorker(workId)
            .buffer(2)
            .catch { uiEvent.emit(UIEvents.ShowSnackBar("Failed to read download state")) }
            .onEach { resource ->
                if (resource == null) return@onEach
                _downloadState.value = resource

                when (resource) {
                    is WorkResource.Success -> {
                        refreshModelState()
                        uiEvent.emit(UIEvents.ShowToast("Speech enhancement model downloaded"))
                    }

                    is WorkResource.Failed -> uiEvent.emit(UIEvents.ShowSnackBar(resource.reason.ifBlank { "Model download failed" }))
                    is WorkResource.Canceled -> uiEvent.emit(UIEvents.ShowSnackBar(resource.reason.ifBlank { "Model download cancelled" }))

                    else -> Unit
                }

                // terminal state, no more updates expected from this worker
                if (resource is WorkResource.Success || resource is WorkResource.Failed ||
                    resource is WorkResource.Canceled || resource is WorkResource.Blocked
                )
                    _downloadJob?.cancel()
            }
            .launchIn(this)
    }

    private fun onCancelDownload() {
        val resource = _downloadState.value ?: return
        downloadController.cancelWorkAsync(resource.workId)
    }

    private fun onDeleteModel() = viewModelScope.launch {

        val download = _downloadState.value
        if (download is WorkResource.Running || download is WorkResource.Enqueued) {
            uiEvent.emit(UIEvents.ShowSnackBar("Cannot delete the model while it is downloading"))
            return@launch
        }

        modelManager.delete().fold(
            onSuccess = {
                enhancerSettingsRepo.onEnableOrDisable(false)
                _downloadState.update { null }
                _modelInfo.update { modelManager.modelInfo().getOrNull() }
                _modelStatus.update { modelManager.status() }
                uiEvent.emit(UIEvents.ShowToast("Speech enhancement model deleted"))
            },
            onFailure = {
                uiEvent.emit(UIEvents.ShowSnackBar(it.message ?: "Failed to delete the model"))
            },
        )

    }

    private fun observeOngoingDownloads() = viewModelScope.launch {

        downloadController.observeDownloadWorkers()
            // find the first running worker
            .mapNotNull { resources -> resources.filterIsInstance<WorkResource.Running>().firstOrNull() }
            .onEach { ongoing ->
                _downloadJob?.cancel()
                _downloadJob = downloadController.observeWorker(ongoing.workId)
                    .onEach { resource ->
                        if (resource == null) return@onEach
                        _downloadState.update { resource }

                        if (resource is WorkResource.Success) {
                            refreshModelState()
                            uiEvent.emit(UIEvents.ShowToast("Speech enhancement model downloaded"))
                        }
                    }
                    .catch { uiEvent.emit(UIEvents.ShowSnackBar("Failed to read download state")) }
                    .launchIn(viewModelScope)

            }
            .catch { uiEvent.emit(UIEvents.ShowSnackBar("Failed to read downloading flows")) }
            .launchIn(this)
    }

    private fun refreshModelState() = viewModelScope.launch {
        _modelStatus.update { modelManager.status() }
        _modelInfo.update { modelManager.modelInfo().getOrNull() }
    }

    private fun informModelAbsentOrCorrupted() = viewModelScope.launch {
        val settings = speechEnhancementSettings.value
        if (!settings.isEnabled) return@launch
        if (modelManager.status() == SpeechModelInstalledState.VALID) return@launch

        uiEvent.emit(UIEvents.ShowSnackBar("Speech enhancer is active but model got corroded"))
    }

    override fun onCleared() {
        _downloadJob?.cancel()
        _downloadJob = null
    }
}

private fun WorkResource?.toDownloadState(): SpeechModelDownloadState = when (this) {
    null -> SpeechModelDownloadState.Idle
    is WorkResource.Enqueued -> SpeechModelDownloadState.Preparing
    is WorkResource.Running -> SpeechModelDownloadState.Running { progress ?: 0 }
    is WorkResource.Success -> SpeechModelDownloadState.Downloaded
    is WorkResource.Failed -> SpeechModelDownloadState.FailedOrCancelled(reason)
    is WorkResource.Canceled -> SpeechModelDownloadState.FailedOrCancelled(reason)
    is WorkResource.Blocked -> SpeechModelDownloadState.Preparing
}
