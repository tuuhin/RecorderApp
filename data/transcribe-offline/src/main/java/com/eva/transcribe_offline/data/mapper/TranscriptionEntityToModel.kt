package com.eva.transcribe_offline.data.mapper

import com.eva.database.entity.RecordingTranscriptionBlockEntity
import com.eva.database.entity.enums.TranscriptionSource
import com.eva.database.entity.enums.TranscriptionStatus
import com.eva.database.entity.relations.TranscriptionWithBlocks
import com.eva.transcribe_offline.domain.models.TranscriptionBlockModel
import com.eva.transcribe_offline.domain.models.TranscriptionModel
import kotlin.time.Duration.Companion.milliseconds

internal fun TranscriptionWithBlocks.toModel(): TranscriptionModel = TranscriptionModel(
    id = transcription.transcriptionId ?: 0L,
    recordingId = transcription.recordingId,
    modelId = transcription.modelId,
    modelLocale = transcription.modelLocale,
    isGenerated = transcription.source == TranscriptionSource.GENERATED,
    isEmpty = transcription.status == TranscriptionStatus.EMPTY,
    createdAt = transcription.createdAt,
    blocks = blocks.sortedBy { it.blockOrder }.map { it.toModel() },
)

internal fun RecordingTranscriptionBlockEntity.toModel(): TranscriptionBlockModel =
    TranscriptionBlockModel(
        id = blockId ?: 0L,
        text = text,
        start = startMs.milliseconds,
        end = endMs.milliseconds,
    )

internal fun TranscriptionBlockModel.toEntity(): RecordingTranscriptionBlockEntity =
    RecordingTranscriptionBlockEntity(
        transcriptionId = 0L,
        text = text,
        startMs = start.inWholeMilliseconds,
        endMs = end.inWholeMilliseconds,
        blockOrder = 0,
    )
