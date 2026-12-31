package com.eva.feature_player.artwork.events

import com.eva.feature_artwork_editor.state.ArtworkCollageConfig
import com.eva.recordings.domain.models.AudioFileModel

internal sealed interface ArtworkEvents {
    data class OnLoadArtwork(val audio: AudioFileModel, val force: Boolean = false) : ArtworkEvents
    data class OnConfirmCollage(val audio: AudioFileModel, val config: ArtworkCollageConfig) : ArtworkEvents

    data class OnRemoveArtwork(val audio: AudioFileModel) : ArtworkEvents
    data class OnWritePermissionResult(val isGranted: Boolean) : ArtworkEvents
}
