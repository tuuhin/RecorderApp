package com.eva.transcribe_core.data.transcription.respository

import com.eva.transcribe_core.domain.models.TranscriptionEngineOutput
import com.eva.transcribe_core.domain.transcription.TranscriptionEngine
import okio.Path

internal class FakeTranscriptionEngine : TranscriptionEngine {

    private val outputs = ArrayDeque<TranscriptionEngineOutput>()
    val processedSamples = mutableListOf<ShortArray>()
    var resetCount = 0
    var warmUpCount = 0
    var closeCount = 0

    fun enqueue(output: TranscriptionEngineOutput) {
        outputs.addLast(output)
    }

    override suspend fun warmUp(modelDirectory: Path): Result<Unit> {
        warmUpCount++
        return Result.success(Unit)
    }

    override suspend fun processSegment(samples: ShortArray): TranscriptionEngineOutput {
        processedSamples += samples
        return outputs.removeFirstOrNull()
            ?: TranscriptionEngineOutput.Segment(segmentId = 1L, text = "")
    }

    override fun reset() {
        resetCount++
    }

    override fun close() {
        closeCount++
    }
}
