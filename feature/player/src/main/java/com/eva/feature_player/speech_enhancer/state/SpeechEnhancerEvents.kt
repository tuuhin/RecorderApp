package com.eva.feature_player.speech_enhancer.state

import com.eva.datastore.domain.enums.EnhancementPreset

internal sealed interface SpeechEnhancerEvents {
    data object OnToggleEnhancement : SpeechEnhancerEvents
    data class OnSelectPreset(val preset: EnhancementPreset) : SpeechEnhancerEvents
    data class OnCustomStrengthChange(val strength: Float) : SpeechEnhancerEvents
    data class OnCustomAdaptiveChange(val adaptive: Boolean) : SpeechEnhancerEvents
    data object OnDownloadModel : SpeechEnhancerEvents
    data object OnCancelDownload : SpeechEnhancerEvents
    data object OnDeleteModel : SpeechEnhancerEvents
}
