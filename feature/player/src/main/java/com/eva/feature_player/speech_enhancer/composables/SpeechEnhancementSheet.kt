package com.eva.feature_player.speech_enhancer.composables

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.CollectionPreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.eva.designsystem.composables.AppSheetDefaults
import com.eva.designsystem.composables.SheetTitleBar
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_player.R
import com.eva.feature_player.speech_enhancer.state.SpeechEnhancerEvents
import com.eva.feature_player.speech_enhancer.state.SpeechEnhancerUIState
import com.eva.recordings.domain.models.AudioFileModel
import com.eva.speech_enhancements.model_manager.data.SpeechModelInstalledState
import kotlinx.coroutines.launch
import com.eva.designsystem.R as UiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SpeechEnhancementSheet(
    fileModel: AudioFileModel,
    state: SpeechEnhancerUIState,
    showBottomSheet: Boolean,
    onSheetDismiss: () -> Unit,
    onEvent: (SpeechEnhancerEvents) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    ),
    contentPadding: PaddingValues = AppSheetDefaults.ContentPadding,
) {
    val scope = rememberCoroutineScope()
    if (!showBottomSheet) return

    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = onSheetDismiss,
        modifier = modifier,
    ) {
        SpeechEnhancementSheetContent(
            state = state,
            onEvent = onEvent,
            onOpenSettings = onOpenSettings,
            onDismiss = {
                scope.launch { sheetState.hide() }
                    .invokeOnCompletion { if (!sheetState.isVisible) onSheetDismiss() }
            },
            audioSampleRate = fileModel.metaData?.sampleRate?.takeIf { it > 0 },
            audioChannelCount = fileModel.metaData?.channelCount?.takeIf { it > 0 },
            contentPadding = contentPadding,
        )
    }
}

@Composable
internal fun SpeechEnhancementSheetContent(
    state: SpeechEnhancerUIState,
    onEvent: (SpeechEnhancerEvents) -> Unit,
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
    onDismiss: () -> Unit = {},
    audioSampleRate: Int? = null,
    audioChannelCount: Int? = null,
    contentPadding: PaddingValues = PaddingValues(
        start = dimensionResource(UiR.dimen.sheet_padding_horizontal),
        end = dimensionResource(UiR.dimen.sheet_padding_horizontal),
        bottom = dimensionResource(UiR.dimen.sheet_padding_bottom),
    ),
) {
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SheetTitleBar(
            title = stringResource(id = R.string.speech_enhancement_sheet_title),
            subtitle = stringResource(id = R.string.speech_enhancement_desc),
            onDismiss = onDismiss,
            overlineContent = { ExperimentalBadge() },
            modifier = Modifier.fillMaxWidth(),
        )

        AnimatedVisibility(
            visible = state.isModelReady,
            enter = slideInVertically(),
            exit = slideOutVertically(),
        ) {
            ListItem(
                onClick = {
                    val feedback = if (state.settings.isEnabled) HapticFeedbackType.ToggleOff
                    else HapticFeedbackType.ToggleOn
                    haptics.performHapticFeedback(feedback)
                    onEvent(SpeechEnhancerEvents.OnToggleEnhancement)
                },
                trailingContent = {
                    Switch(checked = state.settings.isEnabled, onCheckedChange = null)
                },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shapes = ListItemDefaults.shapes(shape = MaterialTheme.shapes.large),
            ) {
                Text(text = stringResource(UiR.string.option_enable))
            }
        }

        if (state.isModelReady) {
            SpeechEnhancementFormatHint(
                audioSampleRate = audioSampleRate,
                audioChannelCount = audioChannelCount,
            )
            SpeechEnhancementPresetSection(state = state, onEvent = onEvent)
        } else {
            SpeechModelOpenSettingsSection(
                isModelCorrupted = state.modelStatus == SpeechModelInstalledState.CORRUPTED,
                onOpenSettings = onOpenSettings,
            )
        }

        Spacer(modifier = Modifier.padding(bottom = 12.dp))
    }
}

@Composable
private fun SpeechEnhancementFormatHint(
    audioSampleRate: Int?,
    audioChannelCount: Int?,
    modifier: Modifier = Modifier,
) {
    if (audioChannelCount != null && audioChannelCount > 1) {
        Text(
            text = stringResource(id = R.string.speech_enhancement_stereo_unsupported),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = modifier,
        )
    } else if (audioSampleRate != null && audioSampleRate != SpeechEnhancerUIState.APPLICABLE_SAMPLE_RATE) {
        Text(
            text = stringResource(
                id = R.string.speech_enhancement_resampler_hint,
                audioSampleRate / 1000f,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.tertiary,
            modifier = modifier,
        )
    }
}

@Composable
private fun ExperimentalBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    ) {
        Text(
            text = stringResource(id = UiR.string.speech_enhancement_experimental_label),
            style = MaterialTheme.typography.labelMediumEmphasized,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

private class SpeechEnhancerSheetPreviewParams : CollectionPreviewParameterProvider<SpeechEnhancerUIState>(
    listOf(
        SpeechEnhancerUIState(modelStatus = SpeechModelInstalledState.VALID),
        SpeechEnhancerUIState(modelStatus = SpeechModelInstalledState.MISSING),
    ),
)

@PreviewLightDark
@Composable
private fun SpeechEnhancementSheetContentPreview(
    @PreviewParameter(SpeechEnhancerSheetPreviewParams::class)
    state: SpeechEnhancerUIState,
) = RecorderAppTheme {
    Surface(color = MaterialTheme.colorScheme.background) {
        SpeechEnhancementSheetContent(
            state = state,
            onEvent = {},
        )
    }
}
