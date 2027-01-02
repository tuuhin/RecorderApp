package com.eva.feature_appearance.state

import androidx.compose.ui.graphics.Color
import com.eva.designsystem.theme.UIPaletteStyle
import com.eva.designsystem.theme.UIThemeMode

internal typealias Action = () -> Unit

internal sealed interface AppearanceSettingsEvent {

    data class OnThemeModeChange(val themeMode: UIThemeMode) : AppearanceSettingsEvent

    data class OnDynamicColorChange(val isEnabled: Boolean) : AppearanceSettingsEvent

    data class OnAmoledPaletteChange(val isEnabled: Boolean) : AppearanceSettingsEvent

    data class OnSeedColorChange(val seedColor: Color) : AppearanceSettingsEvent

    data class OnPaletteStyleChange(val style: UIPaletteStyle) : AppearanceSettingsEvent
    data class OnRequestCustomColorAction(val onAllowed: Action) : AppearanceSettingsEvent
    data object OnImageDecodeError : AppearanceSettingsEvent
}
