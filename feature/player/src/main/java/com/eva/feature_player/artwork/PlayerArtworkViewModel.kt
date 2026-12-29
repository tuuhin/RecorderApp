package com.eva.feature_player.artwork

import android.app.RecoverableSecurityException
import android.os.Build
import androidx.activity.result.IntentSenderRequest
import androidx.lifecycle.viewModelScope
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.designsystem.viewmodel.AppViewModel
import com.eva.designsystem.viewmodel.UIEvents
import com.eva.feature_player.artwork.events.ArtworkEvents
import com.eva.feature_player.artwork.events.ArtworkPermissionEvent
import com.eva.feature_player.artwork.manager.ArtworkManager
import com.eva.feature_player.artwork.state.ArtworkCropState
import com.eva.feature_player.artwork.state.ArtworkUIState
import com.eva.recordings.domain.models.AudioFileModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
internal class PlayerArtworkViewModel @Inject constructor(
    private val artworkManager: ArtworkManager,
    private val analyticsManager: AnalyticsManager,
) : AppViewModel() {

    val artworkState: StateFlow<ArtworkUIState>
        field = MutableStateFlow(ArtworkUIState())

    private val _writePermissionEvent = Channel<ArtworkPermissionEvent>(Channel.CONFLATED)
    val permissionEvents = _writePermissionEvent.receiveAsFlow()

    private var loadedForUri: String? = null

    override val uiEvent: SharedFlow<UIEvents>
        field = MutableSharedFlow<UIEvents>()

    fun onEvent(event: ArtworkEvents) {
        when (event) {
            is ArtworkEvents.OnLoadArtwork -> loadArtwork(event.audio)
            is ArtworkEvents.OnArtworkPicked -> onArtworkPicked(event.sourceUri)
            is ArtworkEvents.OnConfirmArtwork -> onCropConfirmed(event.audio, event.cropRect)
            ArtworkEvents.OnCancelArtworkUpdate -> onCancelArtworkUpdate()
            is ArtworkEvents.OnRemoveArtwork -> onRemoveArtwork(event.audio)
            is ArtworkEvents.OnWritePermissionResult -> onWritePermissionResult(event.isGranted)
        }
    }

    private fun loadArtwork(audio: AudioFileModel) = viewModelScope.launch {
        if (artworkState.value.isBusy || loadedForUri == audio.fileUri) return@launch

        artworkState.update { state -> state.copy(isLoading = true, errorMessage = null) }
        val result = artworkManager.loadThumbnail(audio)
        result.fold(
            onSuccess = { thumbnail ->
                loadedForUri = audio.fileUri
                artworkState.update {
                    it.copy(thumbnail = thumbnail, isLoading = false, errorMessage = null)
                }
            },
            onFailure = {
                artworkState.update { state -> state.copy(isLoading = false) }
            },
        )
    }

    private fun onArtworkPicked(sourceUri: String) {
        if (artworkState.value.isUpdatingOrBusy) return

        artworkState.update { state ->
            state.copy(
                cropState = ArtworkCropState.Cropping(sourceUri = sourceUri),
                errorMessage = null,
            )
        }
    }

    private fun onCropConfirmed(audio: AudioFileModel, cropRect: ArtworkCropRect) =
        viewModelScope.launch {
            val cropState = artworkState.value.cropState as? ArtworkCropState.Cropping
                ?: return@launch
            if (cropState.isProcessing || artworkState.value.isUpdating) return@launch

            artworkState.update { state ->
                val updatedCrop = (state.cropState as? ArtworkCropState.Cropping)
                    ?.copy(isProcessing = true) ?: state.cropState
                state.copy(cropState = updatedCrop, isUpdating = true, errorMessage = null)
            }

            val result = artworkManager.applyArtwork(audio, cropState.sourceUri, cropRect)
            result.fold(
                onSuccess = { thumbnail ->
                    loadedForUri = audio.fileUri
                    artworkState.update {
                        it.copy(
                            thumbnail = thumbnail,
                            cropState = ArtworkCropState.Idle,
                            isLoading = false,
                            isUpdating = false,
                            errorMessage = null,
                        )
                    }
                    analyticsManager.track(event = AnalyticsEvent.RecordingArtworkUpdated)
                    uiEvent.emit(UIEvents.ShowSnackBar("Artwork updated"))
                },
                onFailure = { error -> handleArtworkUpdateFailure(audio, error) },
            )
        }

    private fun onCancelArtworkUpdate() {
        if (artworkState.value.isBusy) return
        artworkState.update { state ->
            state.copy(cropState = ArtworkCropState.Idle, errorMessage = null)
        }
    }

    private fun onRemoveArtwork(audio: AudioFileModel) = viewModelScope.launch {
        if (artworkState.value.isUpdatingOrBusy) return@launch

        artworkState.update { it.copy(isUpdating = true, errorMessage = null) }
        val result = artworkManager.removeArtwork(audio)
        result.fold(
            onSuccess = {
                loadedForUri = audio.fileUri
                artworkState.update { ArtworkUIState() }
                analyticsManager.track(event = AnalyticsEvent.RecordingArtworkRemoved)
                uiEvent.emit(UIEvents.ShowToast("Artwork removed"))
            },
            onFailure = { error -> handleArtworkUpdateFailure(audio, error) },
        )
    }

    private fun onWritePermissionResult(isGranted: Boolean) {
        if (isGranted) return
        val message = "Don't have permission to modify this recording"
        artworkState.update { it.copy(isUpdating = false, errorMessage = message) }
        viewModelScope.launch { uiEvent.emit(UIEvents.ShowSnackBar(message)) }
    }

    private suspend fun handleArtworkUpdateFailure(audio: AudioFileModel, error: Throwable) {
        artworkState.update { state ->
            val cropState = if (state.cropState !is ArtworkCropState.Cropping) state.cropState
            else state.cropState.copy(isProcessing = false)
            state.copy(cropState = cropState, isUpdating = false)
        }
        if (error is SecurityException) {
            val event = createArtworkPermissionEvent(audio, error)
            if (event != null) {
                artworkState.update { it.copy(errorMessage = null) }
                _writePermissionEvent.send(event)
                return
            }
        }
        val message = error.message ?: "Failed to update artwork"
        artworkState.update { it.copy(errorMessage = message) }
        uiEvent.emit(UIEvents.ShowSnackBar(message))
    }

    private fun createArtworkPermissionEvent(
        audio: AudioFileModel,
        error: SecurityException,
    ): ArtworkPermissionEvent.RequestAccess? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && audio.isMediaStoreFile) {
            return ArtworkPermissionEvent.RequestAccess(audio = audio, null)
        }
        val recoverable = error as? RecoverableSecurityException ?: return null
        val pendingIntent = recoverable.userAction.actionIntent
        val request = IntentSenderRequest.Builder(pendingIntent).build()
        return ArtworkPermissionEvent.RequestAccess(audio = audio, intentSenderRequest = request)
    }
}
