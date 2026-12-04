package com.eva.transcribe_native.vad

internal class JniVadSegment(
    val startSample: Double = -1.0,
    val endSample: Double = -1.0,
    val samples: FloatArray = floatArrayOf(),
)
