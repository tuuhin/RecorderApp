package com.eva.feature_player.artwork.state

import com.eva.audio_tagger.domain.models.AudioArtworkData

internal data class ProcessedArtwork(
    val artwork: AudioArtworkData,
    val thumbnail: ArtworkThumbnail,
)
