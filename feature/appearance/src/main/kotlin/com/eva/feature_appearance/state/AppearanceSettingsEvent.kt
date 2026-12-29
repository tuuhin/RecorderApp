package com.eva.feature_appearance.state

import androidx.compose.ui.graphics.Color
import com.eva.designsystem.theme.UIPaletteStyle
import com.eva.designsystem.theme.UIThemeMode

sealed interface AppearanceSettingsEvent {

    data class OnThemeModeChange(val themeMode: UIThemeMode) : AppearanceSettingsEvent

    data class OnDynamicColorChange(val isEnabled: Boolean) : AppearanceSettingsEvent

    data class OnAmoledPaletteChange(val isEnabled: Boolean) : AppearanceSettingsEvent

    data class OnSeedColorChange(val seedColor: Color) : AppearanceSettingsEvent

    data class OnPaletteStyleChange(val style: UIPaletteStyle) : AppearanceSettingsEvent
    data object OnImageDecodeError : AppearanceSettingsEvent
}
