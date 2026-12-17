package com.eva.use_case.usecases

import com.eva.foundation.result.Resource
import com.eva.recordings.domain.models.AudioFileModel
import com.eva.recordings.domain.provider.PlayerFileProvider
import com.eva.recordings.domain.provider.RecordingsSecondaryDataProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow

class PlayerFileProviderFromIdUseCase(
    private val playerFileProvider: PlayerFileProvider,
    private val metadataProvider: RecordingsSecondaryDataProvider,
) {

    operator fun invoke(audioId: Long, mediaURI: String? = null): Flow<Resource<AudioFileModel, Exception>> {
        if (mediaURI != null) return audioFileFromUri(mediaURI)

        val fileDataFlow = playerFileProvider.getAudioFileFromIdFlow(audioId)
        val metaDataflow = metadataProvider.getRecordingFromIdAsFlow(audioId)
            .catch { err -> err.printStackTrace() }

        return combine(
            flow = fileDataFlow,
            flow2 = metaDataflow,
        ) { fileData, metadata ->
            when (fileData) {
                is Resource.Success<AudioFileModel, Exception> -> {
                    val result = fileData.data.copy(
                        isFavourite = metadata?.isFavourite == true,
                    )
                    Resource.Success(result)
                }

                else -> fileData
            }
        }
    }

    private fun audioFileFromUri(uri: String): Flow<Resource<AudioFileModel, Exception>> = flow {
        emit(Resource.Loading)
        playerFileProvider.getAudioFileFromUri(uri).fold(
            onSuccess = { file -> emit(Resource.Success(file)) },
            onFailure = { err ->
                val error = err as? Exception ?: Exception(err)
                emit(Resource.Error(error))
            },
        )
    }
}
