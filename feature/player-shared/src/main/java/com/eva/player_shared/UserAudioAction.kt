package com.eva.player_shared

import android.net.Uri
import com.eva.player_shared.artwork.ArtworkCropRect
import com.eva.recordings.domain.models.AudioFileModel

sealed interface UserAudioAction {
    data object ShareCurrentAudioFile : UserAudioAction
    data class ToggleIsFavourite(val file: AudioFileModel) : UserAudioAction

    // audio art work
    data class SelectArtWorkURI(val uri: Uri) : UserAudioAction
    data class OnConfirmArtwork(val rect: ArtworkCropRect) : UserAudioAction
    data object OnCancelArtworkUpdate : UserAudioAction
    data object OnRemoveArtwork : UserAudioAction
}
