package com.eva.feature_settings.composables.audio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.eva.datastore.domain.enums.RecordingEncoders
import com.eva.designsystem.theme.RecorderAppTheme

@Composable
internal fun AudioEncoderSelector(
    encoder: RecordingEncoders,
    onEncoderChange: (RecordingEncoders) -> Unit,
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues.Zero,
) {
    Column(
        modifier = modifier.padding(padding),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        RecordingEncoders.entries.forEachIndexed { idx, entry ->
            ListItem(
                checked = entry == encoder,
                onCheckedChange = { onEncoderChange(entry) },
                leadingContent = {
                    RadioButton(
                        selected = entry == encoder,
                        onClick = null,
                        colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.secondary),
                    )
                },
                supportingContent = {
                    Text(
                        text = entry.descriptionStrRes,
                        style = MaterialTheme.typography.labelLargeEmphasized,
                    )
                },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shapes = ListItemDefaults.segmentedShapes(idx, RecordingEncoders.entries.size),
            ) {
                Text(text = entry.titleStrRes, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun AudioEncoderSelectorPreview() = RecorderAppTheme {
    Surface {
        AudioEncoderSelector(
            encoder = RecordingEncoders.ACC,
            onEncoderChange = {},
        )
    }
}
