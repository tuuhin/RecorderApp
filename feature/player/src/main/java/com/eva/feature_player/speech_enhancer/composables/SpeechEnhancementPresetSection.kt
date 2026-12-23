package com.eva.feature_player.speech_enhancer.composables

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.CollectionPreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastRoundToInt
import com.eva.datastore.domain.enums.EnhancementPreset
import com.eva.datastore.domain.models.SpeechEnhancementSettings
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_player.R
import com.eva.feature_player.speech_enhancer.state.SpeechEnhancerEvents
import com.eva.feature_player.speech_enhancer.state.SpeechEnhancerUIState
import com.eva.speech_enhancements.model_manager.data.SpeechModelInstalledState
import com.eva.designsystem.R as UiR

@Composable
internal fun SpeechEnhancementPresetSection(
    state: SpeechEnhancerUIState,
    onEvent: (SpeechEnhancerEvents) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        EnhancementPreset.entries.forEachIndexed { index, preset ->
            ListItem(
                onClick = {
                    if (preset != state.settings.preset) {
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    }
                    onEvent(SpeechEnhancerEvents.OnSelectPreset(preset))
                },
                leadingContent = {
                    RadioButton(
                        selected = state.settings.preset == preset,
                        onClick = null,
                    )
                },
                supportingContent = { Text(text = preset.descriptionRes) },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shapes = ListItemDefaults.segmentedShapes(index, EnhancementPreset.entries.size),
            ) {
                Text(text = preset.titleResString)
            }

            AnimatedVisibility(
                preset == EnhancementPreset.CUSTOM && state.settings.preset == EnhancementPreset.CUSTOM,
                enter = slideInVertically() + fadeIn(),
                exit = slideOutVertically() + fadeOut(),
                modifier = Modifier.padding(top = 20.dp),
            ) {
                CustomPresetControls(
                    state = state,
                    onEvent = onEvent,
                )
            }
        }
    }
}


@Composable
private fun CustomPresetControls(
    state: SpeechEnhancerUIState,
    onEvent: (SpeechEnhancerEvents) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val sliderState = rememberSliderState()

    val sliderRoundValue by remember(sliderState) {
        computedStateOf { (sliderState.value * 100).fastRoundToInt() }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(dimensionResource(UiR.dimen.graph_card_horizontal)),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(id = R.string.speech_enhancement_custom_strength),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                )
                Text(
                    text = "${sliderRoundValue}%",
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            Slider(
                state = sliderState,
                onValueChange = { sliderState.value = it },
                onValueChangeFinished = {
                    haptics.performHapticFeedback(HapticFeedbackType.GestureEnd)
                    onEvent(SpeechEnhancerEvents.OnCustomStrengthChange(sliderState.value))
                },
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(id = R.string.speech_enhancement_custom_adaptive),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                )
                Switch(
                    checked = state.settings.customAdaptive,
                    onCheckedChange = {
                        val feedback = if (it) HapticFeedbackType.ToggleOn
                        else HapticFeedbackType.ToggleOff
                        haptics.performHapticFeedback(feedback)
                        onEvent(SpeechEnhancerEvents.OnCustomAdaptiveChange(it))
                    },
                )
            }
        }
    }
}

private class SpeechEnhancementSettingsPreviewParams
    : CollectionPreviewParameterProvider<SpeechEnhancementSettings>(
    listOf(
        SpeechEnhancementSettings(
            isEnabled = true,
            presetId = EnhancementPreset.OPEN_OFFICE.presetId,
        ),
        SpeechEnhancementSettings(
            isEnabled = true,
            presetId = EnhancementPreset.CUSTOM.presetId,
            customStrength = 0.6f,
        ),
    ),
)

@PreviewLightDark
@Composable
private fun SpeechEnhancementPresetSectionPreview(
    @PreviewParameter(SpeechEnhancementSettingsPreviewParams::class)
    settings: SpeechEnhancementSettings,
) = RecorderAppTheme {
    SpeechEnhancementPresetSection(
        state = SpeechEnhancerUIState(
            settings = settings,
            modelStatus = SpeechModelInstalledState.VALID,
        ),
        onEvent = {},
        modifier = Modifier.padding(20.dp),
    )
}
