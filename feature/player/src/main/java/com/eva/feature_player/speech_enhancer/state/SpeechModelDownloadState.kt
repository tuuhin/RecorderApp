package com.eva.feature_player.speech_enhancer.state

internal sealed interface SpeechModelDownloadState {

    data object Idle : SpeechModelDownloadState
    data object Preparing : SpeechModelDownloadState
    data class Running(val progress: () -> Int = { 0 }) : SpeechModelDownloadState
    data class FailedOrCancelled(val reason: String? = null) : SpeechModelDownloadState
    data object Downloaded : SpeechModelDownloadState
}
