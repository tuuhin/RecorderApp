package com.eva.feature_settings.composables.files

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.datastore.domain.models.RecorderFileSettings
import com.eva.feature_settings.composables.SettingsItemTitle
import com.eva.feature_settings.composables.SettingsItemWithSwitch
import com.eva.feature_settings.utils.FileSettingsChangeEvent
import com.eva.recordings.domain.models.DeviceTotalStorageModel
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_settings.R

@Composable
internal fun FileSettingsTabContent(
    settings: RecorderFileSettings,
    onEvent: (FileSettingsChangeEvent) -> Unit,
    modifier: Modifier = Modifier,
    model: DeviceTotalStorageModel = DeviceTotalStorageModel(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        // storage statistics
        item {
            Spacer(modifier = Modifier.height(20.dp))
            StorageStatistics(
                model = model,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Spacer(modifier = Modifier.height(12.dp))
            SettingsItemTitle(
                title = stringResource(R.string.app_settings_files_subtitle_recordings),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        // file name selector
        item {
            FileNamingFormat(
                prefix = settings.name,
                format = settings.format,
                onFormatChange = { onEvent(FileSettingsChangeEvent.OnFormatChange(it)) },
                modifier = Modifier.padding(vertical = 6.dp),
            )
        }
        item {
            Text(
                text = stringResource(R.string.app_settings_others),
                style = MaterialTheme.typography.bodyMediumEmphasized,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(vertical = 6.dp),
            )
        }
        // other file related settings
        val totalNumber = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 3 else 2

        item {
            FilePrefixSelector(
                prefix = settings.name,
                onPrefixChange = { onEvent(FileSettingsChangeEvent.OnRecordingPrefixChange(it)) },
                shapes = ListItemDefaults.segmentedShapes(0, totalNumber),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(),
            )
        }
        item {
            ArtistNameSelector(
                artistName = settings.artistName ?: stringResource(R.string.option_none),
                onNameChanged = { onEvent(FileSettingsChangeEvent.OnSetArtistName(it)) },
                shapes = ListItemDefaults.segmentedShapes(1, totalNumber),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(),
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            item {
                SettingsItemWithSwitch(
                    isSelected = settings.allowExternalRead,
                    title = stringResource(id = R.string.recording_settings_file_allow_external_read),
                    text = stringResource(id = R.string.recording_settings_file_allow_external_read_text),
                    onSelect = { isEnabled ->
                        onEvent(FileSettingsChangeEvent.OnAllowExternalFiles(isEnabled))
                    },
                    shapes = ListItemDefaults.segmentedShapes(2, totalNumber),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                )
            }
        }
        item {
            Spacer(modifier = Modifier.height(12.dp))
            SettingsItemTitle(
                title = stringResource(R.string.app_settings_files_subtitle_export),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Spacer(modifier = Modifier.height(6.dp))
            ExportItemPrefixSelector(
                currentPrefix = settings.exportItemPrefix,
                onPrefixChange = { onEvent(FileSettingsChangeEvent.OnExportItemPrefixChange(it)) },
                shapes = ListItemDefaults.segmentedShapes(0, 1),
            )
        }
    }

}

@PreviewLightDark
@Composable
private fun AppFileSettingsTabContentPreview() = RecorderAppTheme {
    Surface {
        FileSettingsTabContent(
            settings = RecorderFileSettings(),
            onEvent = {},
            contentPadding = PaddingValues(12.dp),
        )
    }
}
