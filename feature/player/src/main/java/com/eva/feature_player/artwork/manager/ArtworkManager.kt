package com.eva.feature_player.artwork.manager

import com.eva.audio_tagger.domain.models.AudioFileTarget
import com.eva.audio_tagger.domain.provider.AudioArtworkProvider
import com.eva.feature_artwork_editor.state.ArtworkCollageConfig
import com.eva.feature_artwork_editor.state.ArtworkThumbnail
import com.eva.feature_artwork_editor.processing.ArtworkImageProcessor
import com.eva.recordings.domain.models.AudioFileModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class ArtworkManager(
    private val artworkProvider: AudioArtworkProvider,
    private val artworkImageProcessor: ArtworkImageProcessor,
) {

    suspend fun loadThumbnail(audio: AudioFileModel): Result<ArtworkThumbnail?> {
        val bytes = artworkProvider.readArtworkThumbnail(audio.toTagTarget())
            .getOrElse { return Result.failure(it) }
            ?: return Result.success(null)

        return artworkImageProcessor.decodeThumbnail(bytes)
    }

    suspend fun applyCollageArtwork(audio: AudioFileModel, config: ArtworkCollageConfig): Result<ArtworkThumbnail> {
        val processed = artworkImageProcessor.processCollage(config)
            .getOrElse { return Result.failure(it) }

        return artworkProvider.writeArtwork(audio.toTagTarget(), processed.artwork)
            .map { processed.thumbnail }
    }

    suspend fun removeArtwork(audio: AudioFileModel): Result<Unit> =
        artworkProvider.removeArtwork(audio.toTagTarget())

    private fun AudioFileModel.toTagTarget() = AudioFileTarget(
        fileUri = fileUri,
        mimeType = mimeType,
    )
}
