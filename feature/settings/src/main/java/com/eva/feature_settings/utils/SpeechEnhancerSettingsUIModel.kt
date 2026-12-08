package com.eva.feature_settings.utils

import androidx.compose.runtime.Immutable
import com.eva.datastore.domain.models.SpeechEnhancementSettings
import com.eva.speech_enhancements.model_manager.data.SpeechEnhancerModelMetadata
import com.eva.speech_enhancements.model_manager.data.SpeechModelInstalledState

sealed interface SpeechEnhancerDownloadState {

    data object Idle : SpeechEnhancerDownloadState
    data object Preparing : SpeechEnhancerDownloadState
    data class Running(val progress: () -> Int = { 0 }) : SpeechEnhancerDownloadState
    data class FailedOrCancelled(val reason: String? = null) : SpeechEnhancerDownloadState
    data object Downloaded : SpeechEnhancerDownloadState
}

@Immutable
internal data class SpeechEnhancerSettingsUIModel(
    val settings: SpeechEnhancementSettings = SpeechEnhancementSettings(),
    val modelStatus: SpeechModelInstalledState = SpeechModelInstalledState.MISSING,
    val modelInfo: SpeechEnhancerModelMetadata? = null,
    val downloadState: SpeechEnhancerDownloadState = SpeechEnhancerDownloadState.Idle,
) {
    val isModelReady: Boolean
        get() = modelStatus == SpeechModelInstalledState.VALID

    val isDownloadInProgress: Boolean
        get() = downloadState is SpeechEnhancerDownloadState.Preparing ||
            downloadState is SpeechEnhancerDownloadState.Running
}
