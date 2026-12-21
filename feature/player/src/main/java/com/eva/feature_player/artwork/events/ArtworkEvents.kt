package com.eva.feature_player.artwork.events

import com.eva.feature_player.artwork.ArtworkCropRect
import com.eva.recordings.domain.models.AudioFileModel

internal sealed interface ArtworkEvents {
    data class OnLoadArtwork(val audio: AudioFileModel) : ArtworkEvents
    data class OnArtworkPicked(val sourceUri: String) : ArtworkEvents
    data class OnConfirmArtwork(
        val audio: AudioFileModel,
        val cropRect: ArtworkCropRect,
    ) : ArtworkEvents

    data object OnCancelArtworkUpdate : ArtworkEvents
    data class OnRemoveArtwork(val audio: AudioFileModel) : ArtworkEvents
    data class OnWritePermissionResult(val isGranted: Boolean) : ArtworkEvents
}
