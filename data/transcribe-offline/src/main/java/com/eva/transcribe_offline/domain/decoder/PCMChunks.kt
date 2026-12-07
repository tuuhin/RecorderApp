package com.eva.transcribe_offline.domain.decoder

class PCMChunks(
    val samples: ShortArray,
    val positionMs: Long,
    val durationMs: Long,
)
