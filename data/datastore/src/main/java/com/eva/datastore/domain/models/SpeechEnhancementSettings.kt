package com.eva.datastore.domain.models

import com.eva.datastore.domain.enums.EnhancementPreset

data class SpeechEnhancementSettings(
    val isEnabled: Boolean = false,
    private val presetId: String? = null,
    val customStrength: Float = 1.0f,
    val customAdaptive: Boolean = true,
) {
    val preset: EnhancementPreset
        get() = EnhancementPreset.fromId(presetId)
}
