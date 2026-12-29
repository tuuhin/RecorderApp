package com.eva.feature_appearance.state

import androidx.compose.ui.graphics.Color
import com.eva.designsystem.theme.AppPalette
import com.eva.designsystem.theme.UIPaletteStyle
import com.eva.designsystem.theme.UIThemeMode

data class UIAppearanceSettingsModel(
    val seedColor: Color = AppPalette.SeedColor,
    val themeMode: UIThemeMode = UIThemeMode.SYSTEM,
    val useDynamicColor: Boolean = true,
    val useAmoledPalette: Boolean = false,
    val paletteStyle: UIPaletteStyle = UIPaletteStyle.EXPRESSIVE,
    val isSetupDone: Boolean = false,
)
