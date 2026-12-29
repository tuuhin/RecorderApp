package com.eva.feature_appearance

import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.viewModelScope
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.datastore.domain.repository.AppearanceSettingsRepository
import com.eva.designsystem.viewmodel.AppViewModel
import com.eva.designsystem.viewmodel.UIEvents
import com.eva.feature_appearance.models.toDomainStyle
import com.eva.feature_appearance.models.toDomainTheme
import com.eva.feature_appearance.models.toUIModel
import com.eva.feature_appearance.state.AppearanceSettingsEvent
import com.eva.feature_appearance.state.UIAppearanceSettingsModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class AppearanceSettingsViewModel @Inject constructor(
    private val repository: AppearanceSettingsRepository,
    private val analyticsManager: AnalyticsManager,
) : AppViewModel() {

    val settings = repository.settingsFlow
        .map { it.toUIModel().copy(isSetupDone = true) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = UIAppearanceSettingsModel(),
        )

    override val uiEvent: SharedFlow<UIEvents>
        field = MutableSharedFlow<UIEvents>()

    fun onEvent(event: AppearanceSettingsEvent) = viewModelScope.launch {
        when (event) {
            is AppearanceSettingsEvent.OnSeedColorChange -> {
                repository.onSeedColorChange(event.seedColor.toArgb().toLong() and 0xFFFFFFFFL)
                analyticsManager.track(event = AnalyticsEvent.SettingsSeedColorChanged)
            }

            is AppearanceSettingsEvent.OnThemeModeChange -> {
                repository.onThemeModeChange(event.themeMode.toDomainTheme)
                analyticsManager.track(
                    event = AnalyticsEvent.SettingsThemeModeChanged,
                    properties = mapOf(AnalyticsProperty.ThemeMode to event.themeMode.name.lowercase()),
                )
            }

            is AppearanceSettingsEvent.OnPaletteStyleChange -> {
                repository.onPaletteStyleChange(event.style.toDomainStyle)
                analyticsManager.track(
                    event = AnalyticsEvent.SettingsPaletteStyleChanged,
                    properties = mapOf(AnalyticsProperty.PaletteStyle to event.style.name.lowercase()),
                )
            }

            is AppearanceSettingsEvent.OnDynamicColorChange -> {
                repository.onDynamicColorChange(event.isEnabled)
                analyticsManager.track(
                    event = AnalyticsEvent.SettingsDynamicColorToggled,
                    properties = mapOf(AnalyticsProperty.Enabled to event.isEnabled),
                )
            }

            is AppearanceSettingsEvent.OnAmoledPaletteChange -> {
                repository.onAmoledPaletteChange(event.isEnabled)
                analyticsManager.track(
                    event = AnalyticsEvent.SettingsAmoledPaletteToggled,
                    properties = mapOf(AnalyticsProperty.Enabled to event.isEnabled),
                )
            }

            AppearanceSettingsEvent.OnImageDecodeError -> uiEvent.emit(UIEvents.ShowToast("Failed to read image"))
        }
    }
}
