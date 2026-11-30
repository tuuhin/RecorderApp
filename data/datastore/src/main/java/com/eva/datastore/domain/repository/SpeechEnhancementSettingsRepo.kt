package com.eva.datastore.domain.repository

import com.eva.datastore.domain.models.SpeechEnhancementSettings
import kotlinx.coroutines.flow.Flow

interface SpeechEnhancementSettingsRepo {

    val settingsFlow: Flow<SpeechEnhancementSettings>

    suspend fun setting(): SpeechEnhancementSettings

    suspend fun onEnableOrDisable(isEnabled: Boolean)

    suspend fun onUpdatePresetId(presetId: String)

    suspend fun onUpdateCustomStrength(strength: Float)

    suspend fun onUpdateCustomAdaptive(adaptive: Boolean)
}
