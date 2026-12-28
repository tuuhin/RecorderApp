package com.eva.feature_settings.screen

import androidx.lifecycle.viewModelScope
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.datastore.domain.models.TranscriptionSettings
import com.eva.datastore.domain.repository.TranscriptionSettingsRepo
import com.eva.designsystem.viewmodel.AppViewModel
import com.eva.designsystem.viewmodel.UIEvents
import com.eva.feature_settings.utils.SpeechToTextUIModel
import com.eva.feature_settings.utils.TranscriptionSettingsEvents
import com.eva.foundation.result.Resource
import com.eva.transcribe_models.domain.models.STTModel
import com.eva.transcribe_models.domain.models.STTModelState
import com.eva.transcribe_models.domain.repository.STTModelsRepository
import com.eva.worker.controller.STTModelDeleteController
import com.eva.worker.controller.STTModelDownloadController
import com.eva.worker.domain.WorkResource
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.uuid.Uuid
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
@OptIn(ExperimentalAtomicApi::class)
internal class STTModelsManagerViewModel @Inject constructor(
    private val repository: STTModelsRepository,
    private val sttModelDownloader: STTModelDownloadController,
    private val sttModelDeleteController: STTModelDeleteController,
    private val settingsRepo: TranscriptionSettingsRepo,
    private val analyticsManager: AnalyticsManager,
) : AppViewModel() {

    private val isObservingModels = AtomicBoolean(false)

    private val _modelsInfo = MutableStateFlow<List<SpeechToTextUIModel>>(emptyList())
    private val _legacyModelsInfo = MutableStateFlow<List<SpeechToTextUIModel>>(emptyList())
    private val _addonsInfo = MutableStateFlow<List<SpeechToTextUIModel>>(emptyList())


    val modelsInfo = _modelsInfo
        .onStart { onLoadAndObserveModels() }
        .map { models -> models.toImmutableList() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(8_000L),
            initialValue = persistentListOf(),
        )

    val legacyModelsInfo = _legacyModelsInfo
        .onStart { onLoadAndObserveModels() }
        .map { models -> models.toImmutableList() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(8_000L),
            initialValue = persistentListOf(),
        )

    val addonsInfo = _addonsInfo
        .onStart { onLoadAndObserveModels() }
        .map { models -> models.toImmutableList() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(8_000L),
            initialValue = persistentListOf(),
        )

    val transcriptionSettings = settingsRepo.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = TranscriptionSettings(),
        )

    override val uiEvent: SharedFlow<UIEvents>
        field = MutableSharedFlow<UIEvents>()

    fun onEvent(event: TranscriptionSettingsEvents) {
        when (event) {
            is TranscriptionSettingsEvents.OnDeleteDownloadedModel -> onDeleteModel(event.model.modelId)
            is TranscriptionSettingsEvents.OnStartModelDownload -> startDownloadWorker(event.model.modelId)
            is TranscriptionSettingsEvents.OnSelectModel -> onSelectModel(event.model)
            TranscriptionSettingsEvents.OnToggleTranscriptions -> toggleEnable()
            is TranscriptionSettingsEvents.OnSelectInvalidModel -> onSelectInvalidModel(event.model)
            TranscriptionSettingsEvents.OnRemoveAllLegacyModels -> onRemoveAllLegacyModels()
            is TranscriptionSettingsEvents.OnDownloadAddon -> startDownloadWorker(event.model.modelId)
            is TranscriptionSettingsEvents.OnDeleteAddon -> onDeleteModels(listOf(event.model.modelId))
        }
    }

    private fun toggleEnable() = viewModelScope.launch {
        val isEnabled = transcriptionSettings.value.isEnabled
        settingsRepo.onEnableOrDisable(!isEnabled)
        analyticsManager.track(
            event = AnalyticsEvent.SettingsTranscriptionPreferencesChanged,
            properties = mapOf(
                AnalyticsProperty.Preference to "transcription_enabled",
                AnalyticsProperty.Enabled to !isEnabled,
            ),
        )
    }

    private fun onSelectModel(model: STTModel?) = viewModelScope.launch {
        if (model?.state == STTModelState.DOWNLOADED) {
            // update the selected model and set analytics events
            settingsRepo.onUpdateModelId(model.modelId)
            analyticsManager.track(
                event = AnalyticsEvent.TranscriptionModelSelected,
                properties = mapOf(
                    AnalyticsProperty.ModelId to model.modelId,
                    AnalyticsProperty.Engine to model.engine,
                    AnalyticsProperty.Locale to model.locale,
                ),
            )
            analyticsManager.track(
                event = AnalyticsEvent.TranscriptionLanguageSelected,
                properties = mapOf(AnalyticsProperty.Language to model.locale),
            )
        } else {
            settingsRepo.onUpdateModelId(null)
        }
    }

    private fun onSelectInvalidModel(model: STTModel) = viewModelScope.launch {
        val event = when (model.state) {
            STTModelState.UN_AVAILABLE -> UIEvents.ShowSnackBarWithActions(
                message = "Download required", action = { startDownloadWorker(model.modelId) },
                actionText = "Download",
            )

            STTModelState.DOWNLOADING -> UIEvents.ShowToast("Downloading model")
            else -> return@launch
        }
        uiEvent.emit(event)
    }

    private fun onDeleteModel(modelId: String) = onDeleteModels(listOf(modelId))

    private fun onRemoveAllLegacyModels() {
        val modelIds = _legacyModelsInfo.value.map { it.model.modelId }
        onDeleteModels(modelIds)
    }

    private fun onDeleteModels(modelIds: List<String>) = viewModelScope.launch {
        if (modelIds.isEmpty()) return@launch

        val workerId = sttModelDeleteController.startWorker(*modelIds.toTypedArray())
        sttModelDeleteController.observeWorker(workerId)
            .onEach { res ->
                val event = when (res) {
                    is WorkResource.Blocked -> UIEvents.ShowToast("Cannot delete the model now")
                    is WorkResource.Canceled if (res.reason.isNotBlank()) -> UIEvents.ShowSnackBar(res.reason)
                    is WorkResource.Enqueued -> UIEvents.ShowToast("Deleting model files")
                    is WorkResource.Failed if (res.reason.isNotBlank()) -> UIEvents.ShowSnackBar(res.reason)
                    is WorkResource.Running if (res.message.isNotBlank()) -> UIEvents.ShowSnackBar(res.message)
                    is WorkResource.Success if (!res.message.isNullOrBlank()) ->
                        UIEvents.ShowSnackBar(res.message ?: "Success")

                    else -> return@onEach
                }
                uiEvent.emit(event)
            }
            .launchIn(this)
    }

    private fun startDownloadWorker(modelId: String) {
        analyticsManager.track(
            event = AnalyticsEvent.TranscriptionModelDownloadStarted,
            properties = mapOf(AnalyticsProperty.ModelId to modelId),
        )
        observeDownloadWorker(sttModelDownloader.startWorker(modelId))
    }

    private fun observeDownloadWorker(workerId: Uuid) {
        sttModelDownloader.observeWorker(workerId)
            .onEach { res ->
                val event = when (res) {
                    is WorkResource.Blocked -> UIEvents.ShowToast("Cannot download the model now")
                    is WorkResource.Enqueued -> UIEvents.ShowSnackBar("Starting your download shortly")
                    is WorkResource.Canceled if (res.reason.isNotBlank()) -> UIEvents.ShowSnackBar(res.reason)
                    is WorkResource.Failed if (res.reason.isNotBlank()) -> UIEvents.ShowSnackBar(res.reason)
                    is WorkResource.Success if (res.message?.isNotBlank() == true) ->
                        UIEvents.ShowSnackBar(res.message ?: "")

                    else -> return@onEach
                }
                uiEvent.emit(event)
            }
            .launchIn(viewModelScope)
    }


    private fun onLoadAndObserveModels() {

        if (!isObservingModels.compareAndSet(expectedValue = false, true)) return

        val modelsRead = repository.readAllSSTModels()
        val legacyModelsRead = repository.readLegacySTTModels()

        val workRead = sttModelDownloader.observeDownloadWorkers()
            .onStart { emptyList<WorkResource>() }

        combine(
            modelsRead, legacyModelsRead,
            workRead, settingsRepo.settingsFlow,
            ::ModelsSnapshot,
        ).onEach { snapshot ->
            val models = snapshot.models
            val legacyModels = snapshot.legacyModels

            if (models is Resource.Error) {
                val message = models.message ?: models.error.message ?: "Unable to load transcription models"
                uiEvent.emit(UIEvents.ShowSnackBar(message))
            }
            if (legacyModels is Resource.Error) {
                val message =
                    legacyModels.message ?: legacyModels.error.message ?: "Unable to load transcription models"
                uiEvent.emit(UIEvents.ShowSnackBar(message))
            }

            if (models is Resource.Success) {
                val uiModels = models.data.toUiModels(snapshot.workers)
                _modelsInfo.update { uiModels.filter { it.model.engine == ZIP_FORMER_ENGINE } }
                _addonsInfo.update { uiModels.filter { it.model.engine != ZIP_FORMER_ENGINE } }
            }

            if (legacyModels is Resource.Success) {
                val uiModels = legacyModels.data.toUiModels(snapshot.workers)
                _legacyModelsInfo.update {
                    uiModels.filter { model -> model.model.state == STTModelState.DOWNLOADED }
                }
                clearLegacySelectionIfNeeded(
                    selectedModelId = snapshot.settings.modelId,
                    legacyModels = uiModels,
                )
            }
        }.launchIn(viewModelScope)
    }

    private fun List<STTModel>.toUiModels(
        workers: List<WorkResource>,
    ): List<SpeechToTextUIModel> = map { model ->
        val workerResource = workers.findLast { it.modelId == model.modelId }
        val progress = if (workerResource is WorkResource.Running)
            workerResource.progress?.div(100f) else 0f

        SpeechToTextUIModel(
            model = model,
            progress = { progress ?: 0f },
            isRunning = workerResource is WorkResource.Running,
            downloadId = workerResource?.workId,
        )
    }


    private suspend fun clearLegacySelectionIfNeeded(
        selectedModelId: String?,
        legacyModels: List<SpeechToTextUIModel>,
    ) {
        if (selectedModelId == null) return
        if (legacyModels.none { it.model.modelId == selectedModelId }) return

        settingsRepo.onUpdateModelId(null)
        uiEvent.emit(UIEvents.ShowSnackBar("Your transcription model is no longer supported. Please choose a new model."))
    }

    private data class ModelsSnapshot(
        val models: Resource<List<STTModel>, Exception>,
        val legacyModels: Resource<List<STTModel>, Exception>,
        val workers: List<WorkResource>,
        val settings: TranscriptionSettings,
    )

    companion object {
        // do-not remove
        private const val ZIP_FORMER_ENGINE = "zipformer"
    }
}
