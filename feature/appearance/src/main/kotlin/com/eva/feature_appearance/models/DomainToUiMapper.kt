package com.eva.feature_appearance.models

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.eva.datastore.domain.enums.AppPaletteStyle
import com.eva.datastore.domain.enums.AppThemeMode
import com.eva.datastore.domain.models.AppearanceSettings
import com.eva.designsystem.theme.AppPalette
import com.eva.designsystem.theme.UIPaletteStyle
import com.eva.designsystem.theme.UIThemeMode
import com.eva.feature_appearance.state.UIAppearanceSettingsModel

internal fun AppearanceSettings.toUIModel() = UIAppearanceSettingsModel(
    seedColor = seedColor?.let(::Color) ?: AppPalette.SeedColor,
    paletteStyle = when (paletteStyle) {
        AppPaletteStyle.TONAL_SPOT -> UIPaletteStyle.TONAL_SPOT
        AppPaletteStyle.VIBRANT -> UIPaletteStyle.VIBRANT
        AppPaletteStyle.EXPRESSIVE -> UIPaletteStyle.EXPRESSIVE
        AppPaletteStyle.FIDELITY -> UIPaletteStyle.FIDELITY
        AppPaletteStyle.CONTENT -> UIPaletteStyle.CONTENT
        AppPaletteStyle.RAINBOW -> UIPaletteStyle.RAINBOW
        AppPaletteStyle.FRUIT_SALAD -> UIPaletteStyle.FRUIT_SALAD
        AppPaletteStyle.MONOCHROME -> UIPaletteStyle.MONOCHROME
    },
    themeMode = when (themeMode) {
        AppThemeMode.SYSTEM -> UIThemeMode.SYSTEM
        AppThemeMode.LIGHT -> UIThemeMode.LIGHT
        AppThemeMode.DARK -> UIThemeMode.DARK
    },
    useAmoledPalette = useAmoledPalette,
    useDynamicColor = useDynamicColor,
)

internal val UIPaletteStyle.toDomainStyle: AppPaletteStyle
    get() = when (this) {
        UIPaletteStyle.TONAL_SPOT -> AppPaletteStyle.TONAL_SPOT
        UIPaletteStyle.VIBRANT -> AppPaletteStyle.VIBRANT
        UIPaletteStyle.EXPRESSIVE -> AppPaletteStyle.EXPRESSIVE
        UIPaletteStyle.FIDELITY -> AppPaletteStyle.FIDELITY
        UIPaletteStyle.CONTENT -> AppPaletteStyle.CONTENT
        UIPaletteStyle.RAINBOW -> AppPaletteStyle.RAINBOW
        UIPaletteStyle.FRUIT_SALAD -> AppPaletteStyle.FRUIT_SALAD
        UIPaletteStyle.MONOCHROME -> AppPaletteStyle.MONOCHROME
    }

internal val UIThemeMode.toDomainTheme: AppThemeMode
    get() = when (this) {
        UIThemeMode.SYSTEM -> AppThemeMode.SYSTEM
        UIThemeMode.LIGHT -> AppThemeMode.LIGHT
        UIThemeMode.DARK -> AppThemeMode.DARK
    }

val UIThemeMode.isDark: Boolean
    @Composable
    get() = when (this) {
        UIThemeMode.SYSTEM -> isSystemInDarkTheme()
        UIThemeMode.LIGHT -> false
        UIThemeMode.DARK -> true
    }
