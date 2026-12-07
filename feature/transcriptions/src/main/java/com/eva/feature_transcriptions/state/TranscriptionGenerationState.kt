package com.eva.feature_transcriptions.state

import androidx.compose.runtime.Stable

@Stable
sealed interface TranscriptionGenerationState {

    data object Idle : TranscriptionGenerationState
    data object Enqueued : TranscriptionGenerationState
    data object Blocked : TranscriptionGenerationState
    data class Running(val progress: () -> Int?) : TranscriptionGenerationState
    data class Failed(val reason: String?) : TranscriptionGenerationState
    data object Canceled : TranscriptionGenerationState
}
