package com.eva.feature_transcriptions.state

import com.eva.transcribe_offline.domain.models.TranscriptionExportFormat

sealed interface TranscriptionsEvents {

    data object OnDeleteClicked : TranscriptionsEvents
    data class OnConfirmGeneration(val modelId: String) : TranscriptionsEvents
    data object OnCancelGeneration : TranscriptionsEvents
    data object OnRetryGeneration : TranscriptionsEvents

    // export transcriptions
    data class OnExportConfirmed(val format: TranscriptionExportFormat, val fileName: String) : TranscriptionsEvents
}
