package com.eva.feature_settings.composables.audio

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.eva.datastore.domain.enums.RecordQuality
import com.eva.datastore.domain.enums.RecordingEncoders
import com.eva.feature_settings.R

internal val RecordQuality.strRes: String
    @Composable
    get() = when (this) {
        RecordQuality.HIGH -> stringResource(id = R.string.recording_settings_quality_high)
        RecordQuality.NORMAL -> stringResource(id = R.string.recording_settings_quality_normal)
        RecordQuality.LOW -> stringResource(id = R.string.recording_settings_quality_low)
    }

internal val RecordingEncoders.titleStrRes: String
    @Composable
    get() = when (this) {
        RecordingEncoders.ACC -> stringResource(id = R.string.recording_settings_encoder_acc)
        RecordingEncoders.AMR_WB -> stringResource(id = R.string.recording_settings_encoder_amr_wb)
        RecordingEncoders.AMR_NB -> stringResource(id = R.string.recording_settings_encoder_three_gpp)
        RecordingEncoders.OPTUS -> stringResource(id = R.string.recording_settings_encoder_optus)
        RecordingEncoders.WAV -> stringResource(R.string.recording_settings_encoder_wav)
        RecordingEncoders.FLAC -> stringResource(R.string.recording_settings_encoder_flac)
    }

internal val RecordingEncoders.descriptionStrRes: String
    @Composable
    get() = when (this) {
        RecordingEncoders.AMR_NB -> stringResource(id = R.string.recording_settings_encoder_amr_nb_text)
        RecordingEncoders.AMR_WB -> stringResource(id = R.string.recording_settings_encoder_amr_wb_text)
        RecordingEncoders.ACC -> stringResource(id = R.string.recording_settings_encoder_mpeg_text)
        RecordingEncoders.OPTUS -> stringResource(id = R.string.recording_settings_encoder_optus_text)
        RecordingEncoders.WAV -> stringResource(R.string.recording_settings_encoder_wav_text)
        RecordingEncoders.FLAC -> stringResource(R.string.recording_settings_encoder_flac_text)
    }
