package com.eva.feature_settings.utils

import androidx.compose.runtime.Immutable
import com.eva.transcribe_models.domain.models.STTModel
import com.eva.transcribe_models.domain.models.STTModelState
import kotlin.uuid.Uuid

@Immutable
internal data class SpeechToTextUIModel(
    val model: STTModel,
    val progress: () -> Float = { 0f },
    val isRunning: Boolean = false,
    val downloadId: Uuid? = null,
) {
    val isDownloading: Boolean
        get() = model.state == STTModelState.DOWNLOADING || isRunning
}
