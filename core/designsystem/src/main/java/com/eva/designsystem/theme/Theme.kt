package com.eva.designsystem.theme

import android.os.Build
import androidx.compose.animation.core.EaseInCirc
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.eva.fontsprovider.common.AppExternalFonts
import com.eva.fontsprovider.common.LocalAppExternalFonts
import com.materialkolor.material3.DynamicMaterialExpressiveTheme

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RecorderAppTheme(
    themeMode: UIThemeMode = UIThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    amoledPalette: Boolean = false,
    seedColor: Color = AppPalette.SeedColor,
    paletteStyle: UIPaletteStyle = UIPaletteStyle.EXPRESSIVE,
    fontFamilies: AppExternalFonts = AppExternalFonts.Default,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current

    val darkTheme = when (themeMode) {
        UIThemeMode.SYSTEM -> isSystemInDarkTheme()
        UIThemeMode.LIGHT -> false
        UIThemeMode.DARK -> true
    }

    val systemColorScheme = remember(darkTheme) {
        when {
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S -> null
            darkTheme -> dynamicDarkColorScheme(context)
            else -> dynamicLightColorScheme(context)
        }
    }

    val colorScheme = remember(systemColorScheme, dynamicColor) { systemColorScheme?.takeIf { dynamicColor } }
    val typography = remember(fontFamilies) { appTypography(fontFamilies) }

    CompositionLocalProvider(LocalAppExternalFonts provides fontFamilies) {
        DynamicMaterialExpressiveTheme(
            seedColor = colorScheme?.primary ?: seedColor,
            primary = colorScheme?.primary,
            secondary = colorScheme?.secondary,
            tertiary = colorScheme?.tertiary,
            error = colorScheme?.error,
            isDark = darkTheme,
            isAmoled = amoledPalette && darkTheme,
            motionScheme = MotionScheme.expressive(),
            style = paletteStyle.asLibraryStyle,
            animate = true,
            animationSpec = tween(durationMillis = 300, easing = EaseInCirc),
            typography = typography,
            content = content,
        )
    }
}
