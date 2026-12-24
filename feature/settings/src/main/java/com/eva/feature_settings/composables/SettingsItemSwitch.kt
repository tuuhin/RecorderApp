package com.eva.feature_settings.composables

import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.eva.designsystem.theme.RecorderAppTheme

@Composable
internal fun SettingsItemWithSwitch(
    isSelected: Boolean,
    title: String,
    text: String,
    onSelect: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    colors: ListItemColors = ListItemDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ),
    shapes: ListItemShapes = ListItemDefaults.shapes(),
) {
    val haptics = LocalHapticFeedback.current

    ListItem(
        supportingContent = { Text(text = text) },
        trailingContent = {
            Switch(
                checked = isSelected,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = MaterialTheme.colorScheme.secondary,
                    checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                ),
            )
        },
        leadingContent = leading,
        checked = isSelected,
        enabled = enabled,
        onCheckedChange = { isChecked ->
            val feedback = if (isChecked) HapticFeedbackType.ToggleOn
            else HapticFeedbackType.ToggleOff
            haptics.performHapticFeedback(feedback)
            onSelect(isChecked)
        },
        shapes = shapes,
        colors = colors,
        modifier = modifier,
    ) {
        Text(text = title)
    }
}

@PreviewLightDark
@Composable
private fun SettingsItemSwitchPreview() = RecorderAppTheme {
    SettingsItemWithSwitch(
        isSelected = false,
        title = "Title",
        text = "Supporting Text",
        onSelect = { },
    )
}
