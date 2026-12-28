package com.eva.feature_editor.viewmodel

import androidx.core.net.toUri
import androidx.lifecycle.viewModelScope
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.designsystem.viewmodel.AppViewModel
import com.eva.designsystem.viewmodel.UIEvents
import com.eva.editor.domain.AudioConfigToAction
import com.eva.editor.domain.AudioTransformer
import com.eva.editor.domain.EditedItemSaver
import com.eva.editor.domain.EditorAudioPlayer
import com.eva.editor.domain.model.AudioClipConfig
import com.eva.editor.domain.model.AudioEditAction
import com.eva.feature_editor.event.EditorScreenEvent
import com.eva.feature_editor.event.TransformationState
import com.eva.feature_editor.undoredo.UndoRedoManager
import com.eva.feature_editor.undoredo.UndoRedoState
import com.eva.player.domain.model.PlayerTrackData
import com.eva.player_shared.state.PlayerTrackUIState
import com.eva.recordings.domain.models.AudioFileModel
import com.eva.recordings.domain.provider.PlayerFileProvider
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlin.math.abs
import kotlin.time.Duration
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = EditorViewmodelFactory::class)
internal class AudioEditorViewModel @AssistedInject constructor(
    @Assisted private val audioId: Long,
    private val fileProvider: PlayerFileProvider,
    private val transformer: AudioTransformer,
    private val saver: EditedItemSaver,
    private val player: EditorAudioPlayer,
    private val analyticsManager: AnalyticsManager,
) : AppViewModel() {

    private val _trackUIState = PlayerTrackUIState()

    private val _currentFile = MutableStateFlow<AudioFileModel?>(null)
    private val _lastEditAction = MutableStateFlow(AudioEditAction.CROP)
    private val _exportFileUri = MutableStateFlow<String?>(null)

    private val _clipData = MutableStateFlow<AudioClipConfig?>(null)
    val clipConfig = _clipData.asStateFlow()

    private val _undoRedoManager = UndoRedoManager<AudioConfigToAction>(10)
    val clipConfigs = _undoRedoManager.allActions

    val undoRedoState = _undoRedoManager.undoRedoState.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = UndoRedoState(),
    )

    private val _exportBegin = Channel<Boolean>()
    val exportBegun = _exportBegin.consumeAsFlow()

    private var _exportJob: Job? = null

    val transformationState = combine(
        transformer.isTransformationRunning,
        transformer.transformationProgress,
        _exportFileUri,
    ) { isRunning, progress, exportUri ->
        TransformationState(
            isTransforming = isRunning,
            progress = { progress },
            exportFileUri = exportUri,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(2_000L),
        initialValue = TransformationState(),
    )


    val isPlayerPlaying = player.isPlaying
        .onStart {
            setPlayerItem()
            hasMediaItemChanged()
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(10_000L),
            initialValue = false,
        )

    val trackData = _trackUIState.controllablePlayerTrackData(player.trackInfoAsFlow)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(1_000L),
            initialValue = PlayerTrackData(),
        )

    override val uiEvent: SharedFlow<UIEvents>
        field = MutableSharedFlow<UIEvents>()

    init {
        analyticsManager.track(AnalyticsEvent.EditorOpened)
    }


    fun onEvent(event: EditorScreenEvent) = when (event) {
        EditorScreenEvent.PauseAudio -> viewModelScope.launch { player.pausePlayer() }
        EditorScreenEvent.PlayAudio -> viewModelScope.launch { player.startOrResumePlayer() }
        is EditorScreenEvent.OnClipConfigChange -> updateClipConfig(event.config)
        is EditorScreenEvent.OnEditAction -> validateAndApplyEditViaAction(event.action)
        EditorScreenEvent.BeginTransformation -> finalExport()
        EditorScreenEvent.OnDismissExportSheet -> onCancelExport()
        EditorScreenEvent.OnSaveExportFile -> onSaveExportFile()
        EditorScreenEvent.OnRedoEdit -> onUndoOrRedoConfigs(false)
        EditorScreenEvent.OnUndoEdit -> onUndoOrRedoConfigs(true)
        EditorScreenEvent.OnCancelTransformation -> cancelFinalExport()
        is EditorScreenEvent.OnSeekTrack -> viewModelScope.launch {
            _trackUIState.onSliderValueChange(event.duration)
        }

        EditorScreenEvent.OnSeekTrackEnd -> viewModelScope.launch {
            _trackUIState.onInteractionFinished { duration -> player.onSeekDuration(duration) }
        }
    }

    fun setPlayerItem() = viewModelScope.launch {
        val result = fileProvider.getAudioFileFromId(audioId, false)
        result.fold(
            onSuccess = { fileModel ->
                _currentFile.update { fileModel }
                player.prepareAudioFile(fileModel)
            },
            onFailure = { err ->
                uiEvent.emit(UIEvents.ShowSnackBar(err.message ?: ""))
            },
        )
    }

    fun hasMediaItemChanged() = player.isMediaItemChanged
        .catch { uiEvent.tryEmit(UIEvents.ShowToast("Cannot read media item")) }
        .onEach {
            val oldConfig = _clipData.getAndUpdate { null } ?: return@onEach

            // add the new pair to undo-redoManager
            val configActionPair = oldConfig to _lastEditAction.value
            _undoRedoManager.add(configActionPair)
        }
        .launchIn(viewModelScope)


    private fun validateAndApplyEditViaAction(action: AudioEditAction) = viewModelScope.launch {
        val clipData = _clipData.value ?: return@launch
        val fileModel = _currentFile.value ?: return@launch
        // use the fallback value from the file duration
        val trackData = trackData.value.let { if (it.allPositiveAndFinite) it else null }
            ?: PlayerTrackData(Duration.ZERO, fileModel.duration)

        if (clipData.start == Duration.ZERO && clipData.end == trackData.total) {
            val message = when (action) {
                AudioEditAction.CROP -> "Crop section is same as original"
                AudioEditAction.CUT -> "Cannot remove the whole media"
            }
            uiEvent.emit(UIEvents.ShowSnackBar(message))
            return@launch
        }

        if (!clipData.hasMinimumDuration) {
            val message = "Editor needs a ${AudioClipConfig.MIN_CLIP_DURATION} clip"
            uiEvent.emit(UIEvents.ShowSnackBar(message))
            return@launch
        }

        val lastAction = _lastEditAction.updateAndGet { action }
        // new clipping config
        val clippingData = _undoRedoManager.allActions.value + (clipData to lastAction)

        analyticsManager.track(
            when (action) {
                AudioEditAction.CROP -> AnalyticsEvent.EditorTrimStarted
                AudioEditAction.CUT -> AnalyticsEvent.EditorCutStarted
            },
        )

        val result = player.editMediaPortions(fileModel, clippingData)
        result.fold(
            onSuccess = {
                analyticsManager.track(
                    when (action) {
                        AudioEditAction.CROP -> AnalyticsEvent.EditorTrimApplied
                        AudioEditAction.CUT -> AnalyticsEvent.EditorCutApplied
                    },
                )
                val message = when (action) {
                    AudioEditAction.CROP -> "Crop Applied"
                    AudioEditAction.CUT -> "Cut Applied"
                }
                uiEvent.emit(UIEvents.ShowToast(message))
            },
            onFailure = {
                analyticsManager.track(
                    event = AnalyticsEvent.EditorFailed,
                    properties = mapOf(
                        AnalyticsProperty.Action to action.name.lowercase(),
                        AnalyticsProperty.Reason to "edit_failed",
                    ),
                )
                uiEvent.emit(UIEvents.ShowSnackBar(it.message ?: "Some error"))
            },
        )

    }

    fun onUndoOrRedoConfigs(isUndo: Boolean) = viewModelScope.launch {
        val fileModel = _currentFile.value ?: run {
            uiEvent.emit(UIEvents.ShowToast("No Audio model found"))
            return@launch
        }
        // new clipping config
        val clippingData = if (isUndo) _undoRedoManager.undo()
        else _undoRedoManager.redo()

        val filteredData = clippingData.filter { (config, _) -> config.hasMinimumDuration }

        val result = player.editMediaPortions(fileModel, filteredData)
        result.fold(
            onSuccess = {
                analyticsManager.track(
                    if (isUndo) AnalyticsEvent.EditorUndoUsed
                    else AnalyticsEvent.EditorRedoUsed,
                )
            },
            onFailure = { uiEvent.emit(UIEvents.ShowSnackBar(it.message ?: "Some error")) },
        )
    }


    private fun updateClipConfig(clipConfig: AudioClipConfig) {
        val fileModel = _currentFile.value ?: return
        val clipData = _clipData.updateAndGet { clipConfig } ?: return
        // again if track data is not
        val trackData = trackData.value.let { if (it.allPositiveAndFinite) it else null }
            ?: PlayerTrackData(Duration.ZERO, fileModel.duration)
        if (trackData.current in clipData.start..clipData.end) return

        if (!clipData.hasMinimumDuration) {
            val message = "Editor needs a ${AudioClipConfig.MIN_CLIP_DURATION} clip"
            viewModelScope.launch { uiEvent.emit(UIEvents.ShowSnackBar(message)) }
        }

        val seekDuration = with(trackData) {
            val distanceToStart =
                abs(current.inWholeMilliseconds - clipData.start.inWholeMilliseconds)
            val distanceToEnd = abs(current.inWholeMilliseconds - clipData.end.inWholeMilliseconds)
            if (distanceToEnd < distanceToStart) clipData.end else clipData.start
        }

        player.onSeekDuration(seekDuration)
    }


    private fun onSaveExportFile() {
        val fileModel = _currentFile.value ?: return
        val fileUri = _exportFileUri.value ?: return
        // will trigger a navigation event to recordings screen
        viewModelScope.launch {
            saver.saveItem(fileModel, fileUri)
            _exportBegin.send(true)
        }
    }

    private fun onCancelExport() = viewModelScope.launch {
        val fileUri = _exportFileUri.getAndUpdate { null } ?: return@launch
        transformer.removeTransformsFile(fileUri)
    }

    private fun cancelFinalExport() {
        _exportJob?.cancel()
        _exportJob = null
        analyticsManager.track(
            event = AnalyticsEvent.EditorDiscarded,
            properties = mapOf(AnalyticsProperty.Reason to "cancelled"),
        )
        viewModelScope.launch { uiEvent.emit(UIEvents.ShowToast("Cancelled")) }
    }

    private fun finalExport() {
        val fileModel = _currentFile.value ?: return
        _exportJob?.cancel()
        _exportJob = viewModelScope.launch {

            val filterValidConfigs = _undoRedoManager.allActions.value
                .filter { (config, _) -> config.hasMinimumDuration }

            val result = transformer.transformAudio(fileModel, filterValidConfigs)
            result.fold(
                onSuccess = { data ->
                    analyticsManager.track(AnalyticsEvent.EditorExported)
                    _exportFileUri.update { data.toUri().toString() }
                },
                onFailure = { exp ->
                    analyticsManager.track(
                        event = AnalyticsEvent.EditorFailed,
                        properties = mapOf(AnalyticsProperty.Reason to "transform_failed"),
                    )
                    val message = exp.message ?: "Some transformation error"
                    uiEvent.emit(UIEvents.ShowToast(message))
                },
            )
        }
    }


    override fun onCleared() {
        player.cleanUp()
        _undoRedoManager.clearHistory()
    }
}
