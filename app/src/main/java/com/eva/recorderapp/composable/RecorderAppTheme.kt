package com.eva.recorderapp.composable

import androidx.compose.runtime.Composable
import com.eva.feature_apperance.state.UIAppearanceSettingsModel
import com.eva.designsystem.theme.RecorderAppTheme

@Composable
internal fun RecorderAppTheme(
    settings: UIAppearanceSettingsModel,
    content: @Composable () -> Unit,
) {
    RecorderAppTheme(
        themeMode = settings.themeMode,
        dynamicColor = settings.useDynamicColor,
        amoledPalette = settings.useAmoledPalette,
        seedColor = settings.seedColor,
        paletteStyle = settings.paletteStyle,
        content = content,
    )
}
