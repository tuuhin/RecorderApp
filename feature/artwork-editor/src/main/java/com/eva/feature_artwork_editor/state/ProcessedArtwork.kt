package com.eva.feature_artwork_editor.state

import com.eva.audio_tagger.domain.models.AudioArtworkData

data class ProcessedArtwork(
    val artwork: AudioArtworkData,
    val thumbnail: ArtworkThumbnail,
)
