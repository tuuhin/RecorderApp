package com.eva.transcribe_offline.domain.exports

import com.eva.transcribe_offline.domain.models.TranscriptionExportFormat
import com.eva.transcribe_offline.domain.models.TranscriptionModel

interface TranscriptionExportRepository {

    suspend fun invoke(
        transcription: TranscriptionModel,
        format: TranscriptionExportFormat,
        fileName: String,
    ): String?
}
