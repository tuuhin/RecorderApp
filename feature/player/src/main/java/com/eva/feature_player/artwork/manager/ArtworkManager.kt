package com.eva.feature_player.artwork.manager

import androidx.core.net.toUri
import com.eva.audio_tagger.domain.models.AudioFileTarget
import com.eva.audio_tagger.domain.provider.AudioArtworkProvider
import com.eva.feature_player.artwork.ArtworkCropRect
import com.eva.feature_player.artwork.state.ArtworkThumbnail
import com.eva.recordings.domain.models.AudioFileModel

internal class ArtworkManager(
    private val artworkProvider: AudioArtworkProvider,
    private val artworkImageProcessor: ArtworkImageProcessor,
) {

    suspend fun loadThumbnail(audio: AudioFileModel): Result<ArtworkThumbnail?> =
        artworkProvider.readArtworkThumbnail(audio.toTagTarget()).fold(
            onSuccess = { bytes ->
                if (bytes == null) Result.success(null)
                else artworkImageProcessor.decodeThumbnail(bytes)
            },
            onFailure = { error -> Result.failure(error) },
        )

    suspend fun applyArtwork(
        audio: AudioFileModel,
        sourceUri: String,
        cropRect: ArtworkCropRect,
    ): Result<ArtworkThumbnail> = artworkImageProcessor.process(sourceUri.toUri(), cropRect)
        .fold(
            onSuccess = { processed ->
                artworkProvider.writeArtwork(audio.toTagTarget(), processed.artwork)
                    .fold(
                        onSuccess = { Result.success(processed.thumbnail) },
                        onFailure = { error -> Result.failure(error) },
                    )
            },
            onFailure = { error -> Result.failure(error) },
        )

    suspend fun removeArtwork(audio: AudioFileModel): Result<Unit> =
        artworkProvider.removeArtwork(audio.toTagTarget())

    private fun AudioFileModel.toTagTarget() = AudioFileTarget(
        fileUri = fileUri,
        mimeType = mimeType,
    )
}
