package com.eva.feature_settings.composables.files

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.datastore.domain.enums.AudioFileNamingFormat
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_settings.R

@Composable
internal fun FileNamingFormat(
    prefix: String,
    format: AudioFileNamingFormat,
    onFormatChange: (AudioFileNamingFormat) -> Unit,
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues.Zero,
) {
    Column(
        modifier = modifier
            .wrapContentHeight()
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(id = R.string.recording_settings_file_format_title),
            style = MaterialTheme.typography.bodyMediumEmphasized,
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.Medium,
        )
        Text(
            text = stringResource(id = R.string.recording_settings_file_format_text),
            style = MaterialTheme.typography.bodySmallEmphasized,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Column(
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            AudioFileNamingFormat.entries.forEachIndexed { idx, displayFormat ->
                ListItem(
                    checked = displayFormat == format,
                    onCheckedChange = { onFormatChange(displayFormat) },
                    leadingContent = {
                        RadioButton(
                            selected = displayFormat == format,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.secondary),
                        )
                    },
                    colors = ListItemDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        selectedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                    shapes = ListItemDefaults.segmentedShapes(idx, AudioFileNamingFormat.entries.size),
                ) {
                    Text(
                        text = displayFormat.stringRes(prefix),
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun FileNamingFormatSelectorPickerPreview() = RecorderAppTheme {
    Surface {
        FileNamingFormat(
            prefix = "Voice_",
            format = AudioFileNamingFormat.COUNT,
            onFormatChange = {},
            padding = PaddingValues(10.dp),
        )
    }
}
