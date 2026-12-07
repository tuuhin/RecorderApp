package com.eva.feature_transcriptions.state

import com.eva.transcribe_models.domain.models.STTModel

sealed interface TranscriptionsEvents {

    data object OnGenerateClicked : TranscriptionsEvents
    data object OnRegenerateClicked : TranscriptionsEvents
    data object OnDeleteClicked : TranscriptionsEvents
    data class OnModelSelected(val model: STTModel) : TranscriptionsEvents
    data object OnSheetDismissed : TranscriptionsEvents
    data object OnConfirmGeneration : TranscriptionsEvents
    data object OnCancelGeneration : TranscriptionsEvents
    data object OnRetryGeneration : TranscriptionsEvents
    data object OnOpenSettings : TranscriptionsEvents
}
