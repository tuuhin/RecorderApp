package com.eva.transcribe_offline.domain.models

import kotlin.time.Duration

data class TranscriptionBlockModel(
	val id: Long = 0L,
	val text: String,
	val start: Duration,
	val end: Duration,
)
