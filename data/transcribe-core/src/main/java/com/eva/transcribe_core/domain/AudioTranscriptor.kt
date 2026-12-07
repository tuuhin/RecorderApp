package com.eva.transcribe_core.domain

import com.eva.transcribe_core.domain.models.TranscriptionResult
import kotlinx.coroutines.flow.Flow

interface AudioTranscriptor : AutoCloseable {

	suspend fun setUp(modelId: String, sampleRate: Float = 16_000f): Result<Unit>

    fun transcribe(audioFrames: Flow<ShortArray>): Flow<TranscriptionResult>

    suspend fun finish()
}
