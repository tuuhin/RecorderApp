package com.eva.recorder.domain.recorder

import com.eva.transcribe_core.domain.models.TranscriptionResult
import kotlinx.coroutines.flow.Flow

interface TranscriptionProvider {

    val transcription: Flow<TranscriptionResult>

	suspend fun initTranscriptions()

    suspend fun flushTranscriptions()

	fun transcriptCleanUp()
}
