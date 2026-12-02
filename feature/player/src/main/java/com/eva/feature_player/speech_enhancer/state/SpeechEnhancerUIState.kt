package com.eva.feature_player.speech_enhancer.state

import androidx.compose.runtime.Stable
import com.eva.datastore.domain.models.SpeechEnhancementSettings
import com.eva.speech_enhancements.model_manager.data.SpeechEnhancerModelMetadata
import com.eva.speech_enhancements.model_manager.data.SpeechModelInstalledState

@Stable
internal data class SpeechEnhancerUIState(
    val settings: SpeechEnhancementSettings = SpeechEnhancementSettings(),
    val modelStatus: SpeechModelInstalledState = SpeechModelInstalledState.MISSING,
    val modelInfo: SpeechEnhancerModelMetadata? = null,
    val downloadState: SpeechModelDownloadState = SpeechModelDownloadState.Idle,
) {
    val isModelReady: Boolean
        get() = modelStatus == SpeechModelInstalledState.VALID ||
            downloadState == SpeechModelDownloadState.Downloaded

    val isDownloadInProgress: Boolean
        get() = downloadState is SpeechModelDownloadState.Preparing ||
            downloadState is SpeechModelDownloadState.Running

    companion object {
        const val APPLICABLE_SAMPLE_RATE = 48_000
    }
}

