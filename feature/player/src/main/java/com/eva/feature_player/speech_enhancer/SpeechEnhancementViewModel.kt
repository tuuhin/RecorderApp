package com.eva.feature_player.speech_enhancer

import androidx.lifecycle.viewModelScope
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.datastore.domain.models.SpeechEnhancementSettings
import com.eva.datastore.domain.repository.SpeechEnhancementSettingsRepo
import com.eva.designsystem.viewmodel.AppViewModel
import com.eva.designsystem.viewmodel.UIEvents
import com.eva.feature_player.speech_enhancer.state.SpeechEnhancerEvents
import com.eva.feature_player.speech_enhancer.state.SpeechEnhancerUIState
import com.eva.speech_enhancements.model_manager.SpeechModelManager
import com.eva.speech_enhancements.model_manager.data.SpeechEnhancerModelMetadata
import com.eva.speech_enhancements.model_manager.data.SpeechModelInstalledState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
internal class SpeechEnhancementViewModel @Inject constructor(
    private val modelManager: SpeechModelManager,
    private val enhancerSettingsRepo: SpeechEnhancementSettingsRepo,
    private val analyticsManager: AnalyticsManager,
) : AppViewModel() {

    override val uiEvent: SharedFlow<UIEvents>
        field = MutableSharedFlow<UIEvents>()

    private val _modelStatus = MutableStateFlow(SpeechModelInstalledState.MISSING)
    private val _modelInfo = MutableStateFlow<SpeechEnhancerModelMetadata?>(null)

    private val speechEnhancementSettings = enhancerSettingsRepo.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SpeechEnhancementSettings(),
        )

    val uiState = combine(speechEnhancementSettings, _modelStatus, _modelInfo) { settings, status, info ->
        SpeechEnhancerUIState(
            settings = settings,
            modelStatus = status,
            modelInfo = info,
        )
    }.onStart {
        refreshModelState()
        informModelAbsentOrCorrupted()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SpeechEnhancerUIState(),
    )

    fun onEvent(event: SpeechEnhancerEvents) {
        when (event) {
            SpeechEnhancerEvents.OnToggleEnhancement -> onToggleEnhancement()
            is SpeechEnhancerEvents.OnSelectPreset -> viewModelScope.launch {
                enhancerSettingsRepo.onUpdatePresetId(event.preset.presetId)
                analyticsManager.track(
                    event = AnalyticsEvent.SpeechEnhancementSettingsChanged,
                    properties = mapOf(
                        AnalyticsProperty.Preference to "preset",
                        AnalyticsProperty.Value to event.preset.presetId,
                    ),
                )
            }

            is SpeechEnhancerEvents.OnCustomStrengthChange -> viewModelScope.launch {
                enhancerSettingsRepo.onUpdateCustomStrength(event.strength)
                analyticsManager.track(
                    event = AnalyticsEvent.SpeechEnhancementSettingsChanged,
                    properties = mapOf(
                        AnalyticsProperty.Preference to "custom_strength",
                        AnalyticsProperty.Value to event.strength,
                    ),
                )
            }

            is SpeechEnhancerEvents.OnCustomAdaptiveChange -> viewModelScope.launch {
                enhancerSettingsRepo.onUpdateCustomAdaptive(event.adaptive)
                analyticsManager.track(
                    event = AnalyticsEvent.SpeechEnhancementSettingsChanged,
                    properties = mapOf(
                        AnalyticsProperty.Preference to "custom_adaptive",
                        AnalyticsProperty.Value to event.adaptive,
                    ),
                )
            }
        }
    }

    private fun onToggleEnhancement() = viewModelScope.launch {
        val nextEnabled = !speechEnhancementSettings.value.isEnabled
        if (nextEnabled && _modelStatus.value != SpeechModelInstalledState.VALID) {
            val event = UIEvents.ShowSnackBar("Speech enhancement model is not available, download it first")
            uiEvent.emit(event)
            return@launch
        }
        enhancerSettingsRepo.onEnableOrDisable(nextEnabled)
        analyticsManager.track(
            event = if (nextEnabled) AnalyticsEvent.SpeechEnhancementStarted
            else AnalyticsEvent.SpeechEnhancementDisabled,
            properties = mapOf(AnalyticsProperty.Source to "player"),
        )
    }

    private fun refreshModelState() = viewModelScope.launch {
        _modelStatus.update { modelManager.status() }
        _modelInfo.update { modelManager.modelInfo().getOrNull() }
    }

    private fun informModelAbsentOrCorrupted() = viewModelScope.launch {
        val settings = speechEnhancementSettings.value
        if (!settings.isEnabled) return@launch
        if (modelManager.status() == SpeechModelInstalledState.VALID) return@launch

        uiEvent.emit(UIEvents.ShowSnackBar("Speech enhancer is active but model got corroded"))
    }
}
