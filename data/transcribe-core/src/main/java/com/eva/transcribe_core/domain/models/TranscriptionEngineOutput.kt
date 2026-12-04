package com.eva.transcribe_core.domain.models

import kotlin.time.Duration

internal sealed interface TranscriptionEngineOutput {

    data class Segment(
        val segmentId: Long,
        val text: String,
        val start: Duration = Duration.ZERO,
        val end: Duration = Duration.ZERO,
        val isPlaceholder: Boolean = false,
    ) : TranscriptionEngineOutput

    data class Failed(val message: String? = null) : TranscriptionEngineOutput
}
