package com.eva.feature_recordings.bin

import android.app.RecoverableSecurityException
import android.os.Build
import androidx.activity.result.IntentSenderRequest
import androidx.lifecycle.viewModelScope
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.designsystem.viewmodel.AppViewModel
import com.eva.designsystem.viewmodel.UIEvents
import com.eva.feature_recordings.bin.state.SelectableTrashRecordings
import com.eva.feature_recordings.bin.state.TrashRecordingScreenEvent
import com.eva.feature_recordings.bin.state.toSelectableRecordings
import com.eva.feature_recordings.bin.state.toggleAllSelection
import com.eva.feature_recordings.bin.state.toggleSelection
import com.eva.feature_recordings.util.DeleteOrTrashRequestEvent
import com.eva.foundation.result.Resource
import com.eva.recordings.domain.models.TrashRecordingModel
import com.eva.recordings.domain.provider.TrashRecordingsProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
internal class RecordingsBinViewmodel @Inject constructor(
    private val provider: TrashRecordingsProvider,
    private val analyticsManager: AnalyticsManager,
) : AppViewModel() {

    private var pendingDeleteCount: Int = 0
    private var isDeleteSuccess: Boolean = false

    init {
        analyticsManager.track(AnalyticsEvent.TrashOpened)
    }

    private val _trashedRecordings = MutableStateFlow(emptyList<SelectableTrashRecordings>())
    val trashRecordings = _trashedRecordings
        .map { it.toImmutableList() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(10_000),
            initialValue = persistentListOf(),
        )

    private val selectedRecordings: List<TrashRecordingModel>
        get() = _trashedRecordings.value
            .filter(SelectableTrashRecordings::isSelected)
            .map(SelectableTrashRecordings::trashRecording)


    private val _isRecordingsLoaded = MutableStateFlow(false)
    val isLoaded = _isRecordingsLoaded.asStateFlow()

    override val uiEvent: SharedFlow<UIEvents>
        field = MutableSharedFlow<UIEvents>()

    val deleteRequestEvent: SharedFlow<DeleteOrTrashRequestEvent>
        field = MutableSharedFlow<DeleteOrTrashRequestEvent>()


    private fun populateRecordings() {
        // recordings are already loaded no need to again add a collector
        if (_isRecordingsLoaded.value) return

        // recordings flow collector
        provider.trashedRecordingsFlow
            .catch { _ -> uiEvent.emit(UIEvents.ShowToast("Cannot read recordings")) }
            .onEach { res ->
                when (res) {
                    Resource.Loading -> _isRecordingsLoaded.update { false }
                    is Resource.Error -> {
                        val message = res.message ?: res.error.message ?: "SOME ERROR"
                        uiEvent.emit(UIEvents.ShowSnackBar(message = message))
                    }

                    is Resource.Success -> {
                        val new = res.data.toSelectableRecordings()
                        _trashedRecordings.update { new }
                    }
                }
                _isRecordingsLoaded.update { true }
            }.launchIn(viewModelScope)
    }

    fun onScreenEvent(event: TrashRecordingScreenEvent) {
        when (event) {
            TrashRecordingScreenEvent.PopulateTrashRecordings -> populateRecordings()
            TrashRecordingScreenEvent.OnSelectTrashRecording -> onSelectOrUnSelectAll(true)
            TrashRecordingScreenEvent.OnUnSelectTrashRecording -> onSelectOrUnSelectAll(false)
            TrashRecordingScreenEvent.OnToggleSelectAll -> _trashedRecordings.update { recordings -> recordings.toggleAllSelection() }
            TrashRecordingScreenEvent.OnSelectItemDeleteForeEver -> onPermanentDelete()
            TrashRecordingScreenEvent.OnSelectItemRestore -> onRecordingsRestore()
            TrashRecordingScreenEvent.OnMediaPermissionRequested -> analyticsManager.track(AnalyticsEvent.MediaReadPermissionRequested)
            is TrashRecordingScreenEvent.OnMediaPermissionResult -> analyticsManager.track(
                event = if (event.isGranted) AnalyticsEvent.MediaReadPermissionGranted
                else AnalyticsEvent.MediaReadPermissionDenied,
            )

            is TrashRecordingScreenEvent.OnRecordingSelectOrUnSelect -> onToggleSelection(event.recording)
            is TrashRecordingScreenEvent.OnPostDeleteRequest -> viewModelScope.launch {
                if (event.isSuccess) sendPermanentlyDeleteAnalytics(pendingDeleteCount)
                uiEvent.emit(UIEvents.ShowToast(event.message))
            }
        }
    }

    private fun onSelectOrUnSelectAll(select: Boolean = false) {
        _trashedRecordings.update { recordings ->
            recordings.map { record -> record.copy(isSelected = select) }
        }
    }

    private fun onRecordingsRestore() = viewModelScope.launch {
        val selected = selectedRecordings
        val selectedCount = selected.size
        when (val result = provider.restoreRecordingsFromTrash(selected)) {
            is Resource.Error -> {
                val message = result.message ?: "Cannot restore items"
                uiEvent.emit(UIEvents.ShowSnackBar(message))
            }

            is Resource.Success -> {
                analyticsManager.track(
                    event = AnalyticsEvent.RecordingRestored,
                    properties = mapOf(AnalyticsProperty.Count to selectedCount),
                )
                val message = result.message ?: "Items restored"
                uiEvent.emit(UIEvents.ShowToast(message))
            }

            else -> {}
        }
    }

    private fun onPermanentDelete() {
        val selected = selectedRecordings
        val selectedCount = selected.size
        pendingDeleteCount = selectedCount
        isDeleteSuccess = false
        provider.permanentlyDeleteRecordingsInTrash(selected)
            .catch { _ -> uiEvent.emit(UIEvents.ShowToast("Failed to delete recordings")) }
            .onEach { result ->
                when (result) {
                    is Resource.Error -> {
                        val error = result.error
                        val pendingDelete = result.data ?: emptyList()
                        if (error is SecurityException && pendingDelete.isNotEmpty()) {
                            // on security exception ask for the permission to delete them
                            requestDeletePermission(error, pendingDelete)
                            return@onEach
                        }
                        val message =
                            result.error.message ?: result.message ?: "Cannot delete items"
                        uiEvent.emit(UIEvents.ShowSnackBar(message))
                    }

                    is Resource.Success -> {
                        sendPermanentlyDeleteAnalytics(selectedCount)
                        val message = result.message ?: "Items deleted successfully"
                        uiEvent.emit(UIEvents.ShowToast(message))
                    }

                    else -> {}
                }
            }.launchIn(viewModelScope)

    }

    private fun sendPermanentlyDeleteAnalytics(count: Int) {
        if (isDeleteSuccess) return
        isDeleteSuccess = true
        analyticsManager.track(
            event = AnalyticsEvent.RecordingPermanentlyDeleted,
            properties = mapOf(AnalyticsProperty.Count to count),
        )
    }

    private fun requestDeletePermission(error: SecurityException, recordings: List<TrashRecordingModel>) {
        if (recordings.isEmpty()) return

        viewModelScope.launch {
            val request = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                DeleteOrTrashRequestEvent.OnDeleteRequest(recordings)
            } else {
                // below R the request can only be raised from the recoverable exception
                val exception = error as? RecoverableSecurityException ?: return@launch
                val pendingIntent = exception.userAction.actionIntent
                val senderRequest = IntentSenderRequest.Builder(pendingIntent).build()

                DeleteOrTrashRequestEvent.OnDeleteRequest(recordings, intentSenderRequest = senderRequest)
            }
            deleteRequestEvent.emit(request)
        }
    }


    private fun onToggleSelection(recording: TrashRecordingModel) {
        _trashedRecordings.update { recordings -> recordings.toggleSelection(recording) }
    }
}
