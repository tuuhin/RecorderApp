package com.eva.feature_recorder.screen

sealed interface RecorderScreenEvent {
    data object BindRecorderService : RecorderScreenEvent
    data object UnBindRecorderService : RecorderScreenEvent
    data object OnPermissionRequested : RecorderScreenEvent
    data class OnPermissionResults(
        val isMicGranted: Boolean = false,
        val isNotificationGranted: Boolean? = null,
    ) : RecorderScreenEvent
}
