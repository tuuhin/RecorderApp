package com.eva.transcribe_offline.domain.models

import kotlinx.datetime.LocalDateTime

data class TranscriptionModel(
    val id: Long,
    val recordingId: Long,
    val modelId: String,
    val modelLocale: String,
    val createdAt: LocalDateTime,
    val isGenerated: Boolean = false,
    val isEmpty: Boolean = true,
    val blocks: List<TranscriptionBlockModel> = emptyList(),
)
