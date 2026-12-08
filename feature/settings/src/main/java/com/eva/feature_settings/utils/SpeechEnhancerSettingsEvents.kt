package com.eva.feature_settings.utils

sealed interface SpeechEnhancerSettingsEvents {
    data object OnToggleEnhancement : SpeechEnhancerSettingsEvents
    data object OnDownloadModel : SpeechEnhancerSettingsEvents
    data object OnCancelDownload : SpeechEnhancerSettingsEvents
    data object OnDeleteModel : SpeechEnhancerSettingsEvents
}
