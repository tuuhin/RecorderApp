package com.eva.feature_recordings.rename.viewmodels

import android.app.RecoverableSecurityException
import android.os.Build
import androidx.activity.result.IntentSenderRequest
import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.viewModelScope
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.designsystem.viewmodel.AppViewModel
import com.eva.designsystem.viewmodel.UIEvents
import com.eva.feature_recordings.rename.state.RenamePermissionEvent
import com.eva.feature_recordings.rename.state.RenameRecordingEvent
import com.eva.feature_recordings.rename.state.RenameRecordingState
import com.eva.foundation.result.Resource
import com.eva.recordings.domain.models.RecordedVoiceModel
import com.eva.recordings.domain.provider.VoiceRecordingsProvider
import com.eva.use_case.usecases.RenameRecordingUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = RenameViewmodelFactory::class)
internal class RenameDialogViewModel @AssistedInject constructor(
    private val renameUseCase: RenameRecordingUseCase,
    private val recordingsProvider: VoiceRecordingsProvider,
    private val analyticsManager: AnalyticsManager,
    @Assisted private val recordingId: Long,
) : AppViewModel() {

    // a flag to indicate rename is successfully and analytics only being sent one time
    private var hasTrackedRenameSuccess: Boolean = false

    private val _state = MutableStateFlow(RenameRecordingState())
    val renameState = _state.onStart { loadEntry() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = RenameRecordingState(),
        )

    override val uiEvent: SharedFlow<UIEvents>
        field = MutableSharedFlow<UIEvents>()

    val permissionEvent: SharedFlow<RenamePermissionEvent>
        field = MutableSharedFlow<RenamePermissionEvent>()

    fun onEvent(event: RenameRecordingEvent) {
        when (event) {
            RenameRecordingEvent.OnRenameRecording -> renameRecording()
            is RenameRecordingEvent.OnWriteAccessChanged ->
                handleWriteActionResult(event.isAllowed, event.message)
        }
    }

    init {
        viewModelScope.launch { }
    }

    private fun loadEntry() = viewModelScope.launch {
        when (val result = recordingsProvider.getVoiceRecordingAsResourceFromId(recordingId)) {
            is Resource.Error -> {
                val message = result.error.message ?: result.message ?: "Recording not found"
                _state.update { state ->
                    state.copy(errorString = message, isRenameAllowed = false)
                }
                uiEvent.emit(UIEvents.ShowToast(message))
            }

            is Resource.Success -> _state.update { state ->
                state.copy(
                    recording = result.data,
                    textFieldState = TextFieldState(initialText = result.data.displayName),
                    isRenameAllowed = true,
                )
            }

            else -> {}
        }
    }

    private fun renameRecording() {
        val newName = _state.value.textFieldState.text.toString().trim()

        if (newName.isEmpty() || newName.isBlank()) {
            _state.update { state -> state.copy(errorString = "Cannot have blank values") }
            return
        }

        renameUseCase.invoke(recordingId = recordingId, newName = newName)
            .onEach { result ->
                when (result) {
                    Resource.Loading -> _state.update { it.copy(isRenameAllowed = true) }
                    is Resource.Error -> {
                        val error = result.error
                        if (error is SecurityException) {
                            // show the toast
                            val message = result.message ?: "Access not allowed"
                            uiEvent.emit(UIEvents.ShowToast(message))

                            // then handle security exception
                            val recordingState = _state.updateAndGet { state ->
                                state.copy(isRenameAllowed = false)
                            }
                            handleSecurityException(error, recordingState.recording, true)
                            return@onEach
                        }
                        val message = result.message ?: result.error.message ?: ""
                        _state.update { it.copy(errorString = message) }
                    }

                    is Resource.Success -> {
                        if (!hasTrackedRenameSuccess) {
                            hasTrackedRenameSuccess = true
                            analyticsManager.track(AnalyticsEvent.RecordingRenamed)
                        }
                        val message = result.message ?: "Renamed recording successfully"
                        uiEvent.emit(UIEvents.ShowToast(message))
                        uiEvent.emit(UIEvents.PopScreen)
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun handleWriteActionResult(isAccepted: Boolean, message: String) {
        _state.update { state -> state.copy(isRenameAllowed = isAccepted) }
        viewModelScope.launch { uiEvent.emit(UIEvents.ShowToast(message)) }
    }

    private fun handleSecurityException(
        error: SecurityException,
        recording: RecordedVoiceModel? = null,
        isEnabled: Boolean = false,
    ) {

        if (recording == null || !isEnabled) return
        if (error !is RecoverableSecurityException) return

        val request = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // event with recording
            RenamePermissionEvent.OnAskAccessRequest(recording)
        } else {
            val pendingIntent = error.userAction.actionIntent
            val request = IntentSenderRequest.Builder(pendingIntent).build()
            // event with the intent sender
            RenamePermissionEvent.OnAskAccessRequest(
                recordings = recording,
                intentSenderRequest = request,
            )
        }
        viewModelScope.launch { permissionEvent.emit(request) }
    }
}
