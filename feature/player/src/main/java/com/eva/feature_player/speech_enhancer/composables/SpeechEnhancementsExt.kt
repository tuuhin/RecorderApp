package com.eva.feature_player.speech_enhancer.composables

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.eva.datastore.domain.enums.EnhancementPreset
import com.eva.feature_player.R

internal val EnhancementPreset.titleResString: String
    @Composable
    get() = when (this) {
        EnhancementPreset.QUIET_ROOM -> stringResource(R.string.speech_enhancement_preset_quiet_room)
        EnhancementPreset.OPEN_OFFICE -> stringResource(R.string.speech_enhancement_preset_open_office)
        EnhancementPreset.STREET -> stringResource(R.string.speech_enhancement_preset_street)
        EnhancementPreset.PODCAST -> stringResource(R.string.speech_enhancement_preset_podcast)
        EnhancementPreset.CAFE -> stringResource(R.string.speech_enhancement_preset_cafe)
        EnhancementPreset.VOICE_CALL -> stringResource(R.string.speech_enhancement_preset_voice_call)
        EnhancementPreset.CUSTOM -> stringResource(R.string.speech_enhancement_preset_custom)
    }

internal val EnhancementPreset.descriptionRes: String
    @Composable
    get() = when (this) {
        EnhancementPreset.QUIET_ROOM -> stringResource(R.string.speech_enhancement_preset_quiet_room_desc)
        EnhancementPreset.OPEN_OFFICE -> stringResource(R.string.speech_enhancement_preset_open_office_desc)
        EnhancementPreset.STREET -> stringResource(R.string.speech_enhancement_preset_street_desc)
        EnhancementPreset.PODCAST -> stringResource(R.string.speech_enhancement_preset_podcast_desc)
        EnhancementPreset.CAFE -> stringResource(R.string.speech_enhancement_preset_cafe_desc)
        EnhancementPreset.VOICE_CALL -> stringResource(R.string.speech_enhancement_preset_voice_call_desc)
        EnhancementPreset.CUSTOM -> stringResource(R.string.speech_enhancement_preset_custom_desc)
    }
