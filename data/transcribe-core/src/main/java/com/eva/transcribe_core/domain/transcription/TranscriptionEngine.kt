package com.eva.transcribe_core.domain.transcription

import com.eva.transcribe_core.domain.models.TranscriptionEngineOutput
import okio.Path

internal interface TranscriptionEngine : AutoCloseable {

    suspend fun warmUp(modelDirectory: Path): Result<Unit>
    suspend fun processSegment(samples: ShortArray): TranscriptionEngineOutput
    fun reset()
}
