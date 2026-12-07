package com.eva.transcribe_offline.domain.provider

import com.eva.transcribe_offline.domain.models.TranscriptionBlockModel
import com.eva.transcribe_offline.domain.models.TranscriptionModel
import com.eva.utils.Resource
import kotlinx.coroutines.flow.Flow

interface RecordingsTranscriptionProvider {

    fun transcriptionForRecording(recordingId: Long): Flow<Resource<TranscriptionModel, Exception>>

    suspend fun readTranscriptionForRecording(recordingId: Long): Result<TranscriptionModel>

    suspend fun saveTranscription(
        recordingId: Long,
        modelId: String,
        modelLocale: String,
        isRealtime: Boolean = false,
        blocks: List<TranscriptionBlockModel> = emptyList(),
    ): Result<TranscriptionModel>

    suspend fun deleteTranscription(recordingId: Long): Result<Unit>
}
