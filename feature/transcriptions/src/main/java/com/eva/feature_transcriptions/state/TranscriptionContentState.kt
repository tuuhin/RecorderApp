package com.eva.feature_transcriptions.state

import androidx.compose.runtime.Stable
import com.eva.recordings.domain.models.AudioFileModel
import com.eva.transcribe_offline.domain.models.TranscriptionModel

@Stable
sealed interface TranscriptionContentState {

    data object Loading : TranscriptionContentState

    data object NoTranscription : TranscriptionContentState

    data class Content(
        val transcription: TranscriptionModel,
        val fileModel: AudioFileModel,
    ) : TranscriptionContentState
}
