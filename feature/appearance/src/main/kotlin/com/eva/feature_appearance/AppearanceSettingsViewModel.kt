package com.eva.feature_appearance

import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.viewModelScope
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
            }

            is AppearanceSettingsEvent.OnThemeModeChange -> repository.onThemeModeChange(event.themeMode.toDomainTheme)
            is AppearanceSettingsEvent.OnPaletteStyleChange -> repository.onPaletteStyleChange(event.style.toDomainStyle)
            is AppearanceSettingsEvent.OnDynamicColorChange -> repository.onDynamicColorChange(event.isEnabled)
            is AppearanceSettingsEvent.OnAmoledPaletteChange -> repository.onAmoledPaletteChange(event.isEnabled)
            AppearanceSettingsEvent.OnImageDecodeError -> uiEvent.emit(UIEvents.ShowToast("Failed to read image"))
        }
    }
}
