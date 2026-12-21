package com.eva.audio_tagger.domain.provider

import com.eva.audio_tagger.domain.models.AudioArtworkData
import com.eva.audio_tagger.domain.models.AudioFileTarget

interface AudioArtworkProvider {

    suspend fun writeArtwork(target: AudioFileTarget, artwork: AudioArtworkData): Result<Unit>

    suspend fun removeArtwork(target: AudioFileTarget): Result<Unit>

    suspend fun readArtworkThumbnail(target: AudioFileTarget): Result<ByteArray?>
}
