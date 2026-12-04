package com.eva.transcribe_native.vad

import kotlin.time.Duration

class AndroidVadSegment(
    val startSample: Duration,
    val endSample: Duration,
    val samples: FloatArray,
)
