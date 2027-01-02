package com.eva.feature_appearance.composables

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.billing.composables.ProFeatureMarker
import com.eva.colorpicker.BaseColorPreset
import com.eva.colorpicker.ColorPickerSheet
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_appearance.R
import com.eva.feature_appearance.composables.image.SeedColorImageSheet
import com.eva.feature_appearance.state.AppearanceSettingsEvent
import com.eva.designsystem.R as UiR
import com.eva.features.billing.R as BillingR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SeedColorCard(
    seedColor: Color,
    onEvent: (AppearanceSettingsEvent) -> Unit,
    modifier: Modifier = Modifier,
    isColorProLocked: Boolean = false,
) {
    var showPicker by rememberSaveable { mutableStateOf(false) }
    var showImageSheet by rememberSaveable { mutableStateOf(false) }

    ColorPickerSheet(
        showSheet = showPicker,
        initialColor = seedColor,
        title = stringResource(R.string.appearance_picker_title),
        subtitle = stringResource(R.string.appearance_picker_desc),
        onDismissRequest = { showPicker = false },
        onColorPicked = { color ->
            showPicker = false
            onEvent(AppearanceSettingsEvent.OnSeedColorChange(color))
        },
    )

    SeedColorImageSheet(
        showSheet = showImageSheet,
        selectedColor = seedColor,
        onDismissRequest = { showImageSheet = false },
        onColorPicked = { onEvent(AppearanceSettingsEvent.OnSeedColorChange(it)) },
        onImagePickError = { onEvent(AppearanceSettingsEvent.OnImageDecodeError) },
    )

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_color_palette),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = stringResource(R.string.appearance_seed_color_title),
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        modifier = Modifier.weight(1f),
                    )
                }
                ProFeatureMarker(isVisible = isColorProLocked)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.appearance_seed_color_desc),
                style = MaterialTheme.typography.bodyMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AnimatedVisibility(
                visible = isColorProLocked,
                enter = slideInVertically(),
                exit = slideOutVertically(),
            ) {
                Text(
                    text = stringResource(BillingR.string.pro_appearance_color_hint),
                    style = MaterialTheme.typography.bodySmallEmphasized,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            SeedColorSwatches(
                colors = BaseColorPreset.presets,
                selectedColor = seedColor,
                onColorSelected = { onEvent(AppearanceSettingsEvent.OnSeedColorChange(it)) },
            )

            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        onEvent(AppearanceSettingsEvent.OnRequestCustomColorAction { showPicker = true })
                    },
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, true),
                    shapes = ButtonDefaults.shapes(
                        pressedShape = ButtonDefaults.mediumPressedShape,
                        shape = ButtonDefaults.shape,
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_color_picker),
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.MediumIconSize),
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                    Text(
                        text = stringResource(R.string.appearance_seed_color_pick),
                        style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
                    )
                }
                OutlinedButton(
                    onClick = {
                        onEvent(AppearanceSettingsEvent.OnRequestCustomColorAction { showImageSheet = true })
                    },
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, true),
                    shapes = ButtonDefaults.shapes(
                        pressedShape = ButtonDefaults.mediumPressedShape,
                        shape = ButtonDefaults.shape,
                    ),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        painter = painterResource(UiR.drawable.ic_file_image),
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.MediumIconSize),
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                    Text(
                        text = stringResource(R.string.appearance_seed_color_from_image),
                        style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun SeedColorCardPreview() = RecorderAppTheme {
    Surface {
        SeedColorCard(
            seedColor = BaseColorPreset.teal,
            onEvent = {},
            isColorProLocked = true,
        )
    }
}
