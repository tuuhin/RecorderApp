package com.eva.feature_settings.composables.audio

import android.os.PowerManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.content.getSystemService
import com.eva.datastore.domain.enums.RecordingEncoders
import com.eva.datastore.domain.models.RecorderAudioSettings
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_settings.R
import com.eva.feature_settings.composables.SettingsItemTitle
import com.eva.feature_settings.composables.SettingsItemWithSwitch
import com.eva.feature_settings.utils.AudioSettingsEvent

@Composable
internal fun AudioSettingsTabContent(
    settings: RecorderAudioSettings,
    onEvent: (AudioSettingsEvent) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(12.dp),
) {

    val isInspectionMode = LocalInspectionMode.current
    val context = LocalContext.current

    var isIgnoreOptimization by remember {
        if (isInspectionMode) return@remember mutableStateOf(false)
        val powerManager = context.getSystemService<PowerManager>()
        mutableStateOf(powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true)
    }

    val qualityOptionsEnabled by remember(settings) {
        derivedStateOf { settings.encoders !in RecordingEncoders.entries.filter { it.isCustom } }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        if (!isIgnoreOptimization) {
            item(key = "battery_optimization") {
                IgnoreBatteryOptimizationCard(
                    onGranted = { isIgnoreOptimization = it },
                    modifier = Modifier
                        .fillParentMaxWidth()
                        .animateItem(),
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
        item {
            SettingsItemTitle(
                title = stringResource(id = R.string.recording_settings_encoder_title),
                text = stringResource(id = R.string.recording_settings_encoder_text),
            )
        }
        item {
            AudioEncoderSelector(
                encoder = settings.encoders,
                onEncoderChange = { onEvent(AudioSettingsEvent.OnEncoderChange(it)) },
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        item {
            Spacer(modifier = Modifier.height(12.dp))
            SettingsItemTitle(
                title = stringResource(id = R.string.recording_settings_quality_title),
                text = stringResource(id = R.string.recording_settings_quality_text),
            )
        }
        if (!qualityOptionsEnabled) item(key = "lossless_audio_warning") {
            Text(
                text = stringResource(id = R.string.recording_settings_lossless_quality_message),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.tertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillParentMaxWidth()
                    .animateItem(),
            )
        }
        item {
            AudioQualitySelector(
                quality = settings.quality,
                enabled = qualityOptionsEnabled,
                onQualityChanged = { onEvent(AudioSettingsEvent.OnQualityChange(it)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            SettingsItemTitle(
                title = stringResource(id = R.string.recording_settings_features_title),
                text = stringResource(id = R.string.recording_settings_features_text),
                modifier = Modifier.padding(top = 12.dp, bottom = 6.dp),
            )
        }
        item {
            SettingsItemWithSwitch(
                isSelected = settings.enableStereo,
                title = stringResource(id = R.string.recording_settings_enable_stereo),
                text = stringResource(id = R.string.recording_settings_enable_stereo_text),
                leading = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_stereo),
                        contentDescription = stringResource(id = R.string.recording_settings_skip_silences_title),
                    )
                },
                onSelect = { onEvent(AudioSettingsEvent.OnStereoModeChange(it)) },
                shapes = ListItemDefaults.segmentedShapes(0, 5),
            )
        }
        item {
            SettingsItemWithSwitch(
                isSelected = settings.skipSilences,
                title = stringResource(id = R.string.recording_settings_skip_silences_title),
                text = stringResource(id = R.string.recording_settings_skip_silences_text),
                leading = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_silence),
                        contentDescription = stringResource(id = R.string.recording_settings_skip_silences_title),
                    )
                },
                onSelect = { onEvent(AudioSettingsEvent.OnSkipSilencesChange(it)) },
                shapes = ListItemDefaults.segmentedShapes(1, 5),
            )
        }
        item {
            PauseRecorderOnCallTile(
                isPauseRecordingOnIncomingCall = settings.pauseRecordingOnCall,
                onActionEnabledChanged = { onEvent(AudioSettingsEvent.OnPauseRecorderOnCalls(it)) },
                shapes = ListItemDefaults.segmentedShapes(2, 5),
                onPermissionRequested = { onEvent(AudioSettingsEvent.OnPhoneStatePermissionRequested) },
                onPermissionResult = { onEvent(AudioSettingsEvent.OnPhoneStatePermissionResult(it)) },
            )
        }
        item {
            LocationInfoCollectionCard(
                isAddLocationInfoAllowed = settings.addLocationInfoInRecording,
                onActionEnabledChanged = { onEvent(AudioSettingsEvent.OnAddLocationEnabled(it)) },
                shapes = ListItemDefaults.segmentedShapes(3, 5),
                onPermissionRequested = { onEvent(AudioSettingsEvent.OnLocationPermissionRequested) },
                onPermissionResult = { onEvent(AudioSettingsEvent.OnLocationPermissionResult(it)) },
            )
        }
        item {
            SettingsItemWithSwitch(
                isSelected = settings.useBluetoothMic,
                title = stringResource(id = R.string.recording_settings_use_bt_mic),
                text = stringResource(id = R.string.recording_settings_use_bt_mic_text),
                leading = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_bluetooth),
                        contentDescription = stringResource(id = R.string.recording_settings_use_bt_mic),
                    )
                },
                onSelect = { onEvent(AudioSettingsEvent.OnUseBluetoothMicChanged(it)) },
                shapes = ListItemDefaults.segmentedShapes(4, 5),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun AudioSettingsTabContentPreview() = RecorderAppTheme {
    Surface {
        AudioSettingsTabContent(
            settings = RecorderAudioSettings(),
            onEvent = {},
        )
    }
}
