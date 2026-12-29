package com.eva.recorderapp.composable

import androidx.compose.runtime.Composable
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_appearance.state.UIAppearanceSettingsModel
import com.eva.fontsprovider.common.AppExternalFonts

@Composable
internal fun RecorderAppTheme(
    settings: UIAppearanceSettingsModel,
    fonts: AppExternalFonts,
    content: @Composable () -> Unit,
) {
    RecorderAppTheme(
        themeMode = settings.themeMode,
        dynamicColor = settings.useDynamicColor,
        amoledPalette = settings.useAmoledPalette,
        seedColor = settings.seedColor,
        paletteStyle = settings.paletteStyle,
        fontFamilies = fonts,
        content = content,
    )
}
