package com.eva.feature_apperance

import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eva.datastore.domain.repository.AppearanceSettingsRepository
import com.eva.feature_apperance.models.toDomainStyle
import com.eva.feature_apperance.models.toDomainTheme
import com.eva.feature_apperance.models.toUIModel
import com.eva.feature_apperance.state.AppearanceSettingsEvent
import com.eva.feature_apperance.state.UIAppearanceSettingsModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class AppearanceSettingsViewModel @Inject constructor(
    private val repository: AppearanceSettingsRepository,
) : ViewModel() {

    val settings = repository.settingsFlow
        .map { it.toUIModel().copy(isSetupDone = true) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = UIAppearanceSettingsModel(),
        )

    fun onEvent(event: AppearanceSettingsEvent) = viewModelScope.launch {
        when (event) {
            is AppearanceSettingsEvent.OnSeedColorChange -> {
                repository.onSeedColorChange(event.seedColor.toArgb().toLong() and 0xFFFFFFFFL)
            }

            is AppearanceSettingsEvent.OnThemeModeChange -> repository.onThemeModeChange(event.themeMode.toDomainTheme)
            is AppearanceSettingsEvent.OnPaletteStyleChange -> repository.onPaletteStyleChange(event.style.toDomainStyle)
            is AppearanceSettingsEvent.OnDynamicColorChange -> repository.onDynamicColorChange(event.isEnabled)
            is AppearanceSettingsEvent.OnAmoledPaletteChange -> repository.onAmoledPaletteChange(event.isEnabled)
        }
    }
}
