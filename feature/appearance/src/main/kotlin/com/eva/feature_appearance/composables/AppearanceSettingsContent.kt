@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.eva.feature_appearance.composables

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.designsystem.theme.UIPaletteStyle
import com.eva.designsystem.theme.UIThemeMode
import com.eva.feature_appearance.R
import com.eva.feature_appearance.models.isDark
import com.eva.feature_appearance.state.AppearanceSettingsEvent
import com.eva.feature_appearance.state.UIAppearanceSettingsModel
import com.eva.designsystem.R as UiR

@Composable
internal fun AppearanceSettingsContent(
    settings: UIAppearanceSettingsModel,
    onEvent: (AppearanceSettingsEvent) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    isCustomColorLocked: Boolean = false,
) {
    val context = LocalContext.current
    val isDarkMode = settings.themeMode.isDark
    val isDynamicColorSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val isDynamicColorActive = isDynamicColorSupported && settings.useDynamicColor

    val previewSeedColor = remember(settings.seedColor, isDynamicColorActive, isDarkMode) {
        if (isDynamicColorActive) {
            val scheme = if (isDarkMode) dynamicDarkColorScheme(context)
            else dynamicLightColorScheme(context)
            scheme.primary
        } else settings.seedColor
    }

    var showPaletteSheet by remember { mutableStateOf(false) }

    PaletteStyleSheet(
        isVisible = showPaletteSheet,
        selectedStyle = settings.paletteStyle,
        seedColor = previewSeedColor,
        isDark = isDarkMode,
        onStyleSelected = { style -> onEvent(AppearanceSettingsEvent.OnPaletteStyleChange(style)) },
        onDismissRequest = { showPaletteSheet = false },
    )


    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        stickyHeader { AppearanceSectionHeader(stringResource(R.string.appearance_section_theme)) }

        item {
            ThemeModeCard(
                themeMode = settings.themeMode,
                onThemeModeChange = {
                    onEvent(AppearanceSettingsEvent.OnThemeModeChange(it))
                },
            )
        }

        if (isDynamicColorSupported || settings.useDynamicColor) {
            item {
                SwitchListItem(
                    title = stringResource(R.string.appearance_dynamic_color_title),
                    description = stringResource(R.string.appearance_dynamic_color_desc),
                    isChecked = settings.useDynamicColor,
                    onCheckedChange = { onEvent(AppearanceSettingsEvent.OnDynamicColorChange(it)) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shapes = ListItemDefaults.shapes(),
                )
            }
        }

        stickyHeader { AppearanceSectionHeader(stringResource(R.string.appearance_section_palette)) }


        item {
            PaletteStyleListItem(
                style = settings.paletteStyle,
                seedColor = previewSeedColor,
                isDark = isDarkMode,
                onClick = { showPaletteSheet = true },
                colors = ListItemDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                shapes = ListItemDefaults.segmentedShapes(0, 2),
            )
        }

        item {
            SwitchListItem(
                title = stringResource(R.string.appearance_amoled_title),
                description = stringResource(R.string.appearance_amoled_desc),
                isChecked = settings.useAmoledPalette,
                enabled = isDarkMode,
                onCheckedChange = {
                    onEvent(AppearanceSettingsEvent.OnAmoledPaletteChange(it))
                },
                shapes = ListItemDefaults.segmentedShapes(1, 2),
            )
        }

        if (!isDynamicColorActive) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                SeedColorCard(
                    seedColor = settings.seedColor,
                    onEvent = onEvent,
                    isColorProLocked = isCustomColorLocked,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(
                            fadeInSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
                            fadeOutSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        ),
                )
            }
        }
    }
}

@Composable
private fun SwitchListItem(
    title: String,
    description: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ListItemColors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    shapes: ListItemShapes = ListItemDefaults.shapes(),
) {
    val haptics = LocalHapticFeedback.current

    ListItem(
        leadingContent = {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialShapes.Square.toShape(),
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    painter = painterResource(UiR.drawable.ic_paint),
                    contentDescription = null,
                    modifier = Modifier.padding(8.dp),
                )
            }
        },
        trailingContent = { Switch(checked = isChecked, onCheckedChange = null) },
        supportingContent = { Text(text = description) },
        checked = isChecked,
        onCheckedChange = { checked ->
            val feedback = if (checked) HapticFeedbackType.ToggleOn
            else HapticFeedbackType.ToggleOff
            haptics.performHapticFeedback(feedback)
            onCheckedChange(checked)
        },
        enabled = enabled,
        colors = colors,
        shapes = shapes,
        modifier = modifier,
    ) {
        Text(text = title)
    }
}

@Composable
private fun AppearanceSectionHeader(title: String) {
    Column {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleMediumEmphasized,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@PreviewLightDark
@Composable
private fun AppearanceSettingsContentPreview() = RecorderAppTheme {
    Surface {
        AppearanceSettingsContent(
            settings = UIAppearanceSettingsModel(
                themeMode = UIThemeMode.DARK,
                useDynamicColor = false,
                seedColor = Color(0xFF9B8FE0),
                paletteStyle = UIPaletteStyle.EXPRESSIVE,
            ),
            onEvent = {},
            contentPadding = PaddingValues(12.dp),
        )
    }
}
