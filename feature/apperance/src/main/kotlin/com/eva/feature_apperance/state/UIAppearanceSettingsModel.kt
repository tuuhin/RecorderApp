package com.eva.feature_apperance.state

import androidx.compose.ui.graphics.Color
import com.eva.ui.theme.AppPalette
import com.eva.ui.theme.UIPaletteStyle
import com.eva.ui.theme.UIThemeMode

data class UIAppearanceSettingsModel(
    val seedColor: Color = AppPalette.SeedColor,
    val themeMode: UIThemeMode = UIThemeMode.SYSTEM,
    val useDynamicColor: Boolean = true,
    val useAmoledPalette: Boolean = false,
    val paletteStyle: UIPaletteStyle = UIPaletteStyle.EXPRESSIVE,
    val isSetupDone: Boolean = false,
)
