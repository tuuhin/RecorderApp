package com.eva.datastore.domain.models

import com.eva.datastore.domain.enums.AppPaletteStyle
import com.eva.datastore.domain.enums.AppThemeMode

data class AppearanceSettings(
    val seedColor: Long? = null,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val useDynamicColor: Boolean = true,
    val useAmoledPalette: Boolean = false,
    val paletteStyle: AppPaletteStyle = AppPaletteStyle.EXPRESSIVE,
)
