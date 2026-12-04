package com.eva.transcribe_native.models

import kotlin.time.Duration

data class TranscriptionSegments(
    val segmentId: Long,
    val segment: String,
    val start: Duration,
    val end: Duration,
)
