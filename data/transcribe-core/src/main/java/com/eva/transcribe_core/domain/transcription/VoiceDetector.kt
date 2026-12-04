package com.eva.transcribe_core.domain.transcription

import com.eva.transcribe_native.vad.AndroidVadSegment
import kotlinx.coroutines.flow.Flow
import okio.Path

internal interface VoiceDetector : AutoCloseable {

    val vadSegments: Flow<AndroidVadSegment>

    suspend fun setup(modelFile: Path, sampleRate: Int = 16_000): Boolean
    suspend fun processFrame(samples: ShortArray): Boolean
    suspend fun flush()
    suspend fun reset()
}
