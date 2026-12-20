package com.eva.player_shared

import android.app.RecoverableSecurityException
import android.net.Uri
import android.os.Build
import androidx.activity.result.IntentSenderRequest
import androidx.lifecycle.viewModelScope
import com.eva.interactions.domain.AppShortcutFacade
import com.eva.interactions.domain.ShareRecordingsUtil
import com.eva.player_shared.artwork.ArtworkCropRect
import com.eva.player_shared.artwork.ArtworkManager
import com.eva.player_shared.factory.PlayerMetadataViewmodelFactory
import com.eva.player_shared.state.ArtworkCropState
import com.eva.player_shared.state.ArtworkPermissionEvent
import com.eva.player_shared.state.ArtworkUIState
import com.eva.player_shared.state.ContentLoadState
import com.eva.recordings.domain.models.AudioFileModel
import com.eva.recordings.domain.provider.RecordingsSecondaryDataProvider
import com.eva.ui.viewmodel.AppViewModel
import com.eva.ui.viewmodel.UIEvents
import com.eva.use_case.usecases.PlayerFileProviderFromIdUseCase
import com.eva.utils.Resource
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = PlayerMetadataViewmodelFactory::class)
class PlayerMetadataViewmodel @AssistedInject constructor(
    @Assisted private val audioId: Long,
    @Assisted private val mediaURI: String?,
    private val fileProviderUseCase: PlayerFileProviderFromIdUseCase,
    private val metadataProvider: RecordingsSecondaryDataProvider,
    private val artworkManager: ArtworkManager,
    private val shareRecording: ShareRecordingsUtil,
    private val shortcutFacade: AppShortcutFacade,
) : AppViewModel() {

    // audio file state
    private val _currentAudio = MutableStateFlow<AudioFileModel?>(null)
    private val _isAudioLoaded = MutableStateFlow(false)

    // audio file artwork state
    private val _artworkState = MutableStateFlow(ArtworkUIState())
    val artworkState = _artworkState.asStateFlow()

    private val _writePermissionEvent = Channel<ArtworkPermissionEvent>(Channel.CONFLATED)
    val permissionEvents = _writePermissionEvent.receiveAsFlow()

    val loadState = combine(_isAudioLoaded, _currentAudio, transform = ::prepareLoadState)
        .onStart {
            loadAudioFile()
            setShortCut()
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(8_000),
            initialValue = ContentLoadState.Loading,
        )


    override val uiEvent: SharedFlow<UIEvents>
        field = MutableSharedFlow<UIEvents>()

    private fun prepareLoadState(isLoaded: Boolean, audio: AudioFileModel?)
        : ContentLoadState<AudioFileModel> {
        return when {
            !isLoaded -> ContentLoadState.Loading
            audio != null -> ContentLoadState.Content(audio)
            else -> ContentLoadState.Unknown
        }
    }

    private fun setShortCut() {
        // medi-store files cannot have an audio id in negative
        if (audioId < 0) return
        // set shortcut only when resource is loaded distinct by id ensures not to call it again
        // for simple metadata change
        _currentAudio.filterNotNull()
            .catch { uiEvent.tryEmit(UIEvents.ShowToast("Failed to set shortcut")) }
            .distinctUntilChangedBy { it.id }
            .onEach { model -> shortcutFacade.addLastPlayedShortcut(model.id) }
            .launchIn(viewModelScope)
    }

    private fun loadAudioFile() = fileProviderUseCase.invoke(audioId, mediaURI)
        .catch { uiEvent.tryEmit(UIEvents.ShowToast("Failed to load file")) }
        .onEach { res ->
            when (res) {
                Resource.Loading -> _isAudioLoaded.update { false }
                is Resource.Error -> {
                    _isAudioLoaded.update { true }
                    val message = res.message ?: res.error.message ?: ""
                    uiEvent.emit(UIEvents.ShowSnackBar(message))
                }

                is Resource.Success -> {
                    _isAudioLoaded.update { true }
                    _currentAudio.update { res.data }
                    // load in the artwork thumbnail
                    loadArtworkThumbnail()
                }
            }
        }.launchIn(viewModelScope)


    fun onFileEvent(event: UserAudioAction) {
        when (event) {
            UserAudioAction.ShareCurrentAudioFile -> shareCurrentAudioFile()
            is UserAudioAction.ToggleIsFavourite -> toggleIsFavourite(event.file)
            is UserAudioAction.SelectArtWorkURI -> onArtworkPicked(event.uri)
            is UserAudioAction.OnConfirmArtwork -> onCropConfirmed(event.rect)
            UserAudioAction.OnRemoveArtwork -> onRemoveArtWork()
            UserAudioAction.OnCancelArtworkUpdate -> onCancelArtworkUpdate()
        }
    }

    fun loadArtworkThumbnail() = viewModelScope.launch {
        val audio = _currentAudio.value ?: return@launch
        if (_artworkState.value.isBusy) return@launch

        _artworkState.update { state -> state.copy(isLoading = true, errorMessage = null) }
        artworkManager.loadThumbnail(audio).fold(
            onSuccess = { thumbnail ->
                _artworkState.update {
                    it.copy(thumbnail = thumbnail, isLoading = false, errorMessage = null)
                }
            },
            onFailure = {
                _artworkState.update { state -> state.copy(isLoading = false) }
            },
        )
    }

    private fun onArtworkPicked(uri: Uri) {
        // if updating or busy then no case to update the picked artwork
        if (_artworkState.value.isUpdatingOrBusy) return

        _artworkState.update { state ->
            state.copy(
                cropState = ArtworkCropState.Cropping(sourceUri = uri.toString()),
                errorMessage = null,
            )
        }
    }

    private fun onCropConfirmed(cropRect: ArtworkCropRect) = viewModelScope.launch {
        val cropState = _artworkState.value.cropState as? ArtworkCropState.Cropping ?: return@launch
        if (cropState.isProcessing || _artworkState.value.isUpdating) return@launch

        val audio = _currentAudio.value ?: return@launch
        _artworkState.update { state ->
            val updatedCrop = (state.cropState as? ArtworkCropState.Cropping)
                ?.copy(isProcessing = true) ?: state.cropState
            state.copy(cropState = updatedCrop, isUpdating = true, errorMessage = null)
        }

        artworkManager.applyArtwork(audio, cropState.sourceUri, cropRect).fold(
            onSuccess = { thumbnail ->
                _artworkState.update {
                    it.copy(
                        thumbnail = thumbnail,
                        cropState = ArtworkCropState.Idle,
                        isLoading = false,
                        isUpdating = false,
                        errorMessage = null,
                    )
                }
                uiEvent.emit(UIEvents.ShowSnackBar("Artwork updated"))
            },
            onFailure = { error -> handleArtworkUpdateFailure(audio, error) },
        )
    }

    private fun onCancelArtworkUpdate() {
        if (_artworkState.value.isBusy) return
        _artworkState.update { state -> state.copy(cropState = ArtworkCropState.Idle, errorMessage = null) }
    }

    private fun onRemoveArtWork() = viewModelScope.launch {
        val audio = _currentAudio.value ?: return@launch
        if (_artworkState.value.isUpdatingOrBusy) return@launch

        _artworkState.update { it.copy(isUpdating = true, errorMessage = null) }
        artworkManager.removeArtwork(audio).fold(
            onSuccess = {
                _artworkState.update { ArtworkUIState() }
                uiEvent.emit(UIEvents.ShowToast("Artwork removed"))
            },
            onFailure = { error -> handleArtworkUpdateFailure(audio, error) },
        )
    }

    fun onArtworkWritePermissionResult(isGranted: Boolean) {
        if (isGranted) return
        val message = "Don't have permission to modify this recording"
        _artworkState.update { it.copy(isUpdating = false, errorMessage = message) }
        viewModelScope.launch { uiEvent.emit(UIEvents.ShowSnackBar(message)) }
    }

    private suspend fun handleArtworkUpdateFailure(audio: AudioFileModel, error: Throwable) {
        _artworkState.update { state ->
            val cropState = if (state.cropState !is ArtworkCropState.Cropping) state.cropState
            else state.cropState.copy(isProcessing = false)
            state.copy(cropState = cropState, isUpdating = false)
        }
        if (error is SecurityException) {
            val event = createArtworkPermissionEvent(audio, error)
            if (event != null) {
                _artworkState.update { it.copy(errorMessage = null) }
                _writePermissionEvent.send(event)
                return
            }
        }
        val message = error.message ?: "Failed to update artwork"
        _artworkState.update { it.copy(errorMessage = message) }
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

    private fun shareCurrentAudioFile() = viewModelScope.launch {
        _currentAudio.value?.let(shareRecording::shareAudioFile) ?: run {
            uiEvent.emit(UIEvents.ShowToast("Cannot share audio file"))
        }
    }

    private fun toggleIsFavourite(fileModel: AudioFileModel) {
        val contentState = (loadState.value as? ContentLoadState.Content) ?: return
        val isAlreadyFav = contentState.data.isFavourite

        viewModelScope.launch {
            when (val result = metadataProvider.favouriteAudioFile(fileModel, !isAlreadyFav)) {
                is Resource.Error -> {
                    val message = result.message ?: result.error.message ?: "fav cannot"
                    uiEvent.emit(UIEvents.ShowSnackBar(message))
                }

                is Resource.Success -> {
                    val message = result.message ?: "fav marked"
                    uiEvent.emit(UIEvents.ShowSnackBar(message))
                }

                else -> {}
            }
        }
    }
}
