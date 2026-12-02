package com.eva.feature_player.speech_enhancer.composables

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.feature_player.speech_enhancer.state.SpeechEnhancerEvents
import com.eva.feature_player.speech_enhancer.state.SpeechEnhancerUIState
import com.eva.recordings.domain.models.AudioFileModel
import com.eva.speech_enhancements.model_manager.data.SpeechModelInstalledState
import com.eva.ui.R
import com.eva.ui.theme.RecorderAppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SpeechEnhancementSheet(
    fileModel: AudioFileModel,
    state: SpeechEnhancerUIState,
    showBottomSheet: Boolean,
    onSheetDismiss: () -> Unit,
    onEvent: (SpeechEnhancerEvents) -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    ),
) {
    if (!showBottomSheet) return

    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = onSheetDismiss,
        modifier = modifier,
    ) {
        SpeechEnhancementSheetContent(
            state = state,
            onEvent = onEvent,
            audioSampleRate = fileModel.metaData?.sampleRate?.takeIf { it > 0 },
            audioChannelCount = fileModel.metaData?.channelCount?.takeIf { it > 0 },
            contentPadding = PaddingValues(horizontal = dimensionResource(id = R.dimen.bottom_sheet_padding_lg)),
        )
    }
}

@Composable
internal fun SpeechEnhancementSheetContent(
    state: SpeechEnhancerUIState,
    onEvent: (SpeechEnhancerEvents) -> Unit,
    modifier: Modifier = Modifier,
    audioSampleRate: Int? = null,
    audioChannelCount: Int? = null,
    contentPadding: PaddingValues = PaddingValues(),
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SpeechEnhancementSheetHeader(state = state, onEvent = onEvent)

        Text(
            text = stringResource(id = R.string.speech_enhancement_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )


        AnimatedVisibility(
            visible = state.isModelReady,
            enter = slideInVertically(),
            exit = slideOutVertically(),
        ) {
            ListItem(
                onClick = { onEvent(SpeechEnhancerEvents.OnToggleEnhancement) },
                trailingContent = {
                    Switch(checked = state.settings.isEnabled, onCheckedChange = null)
                },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shapes = ListItemDefaults.shapes(shape = MaterialTheme.shapes.large),
            ) {
                Text(text = stringResource(R.string.option_enable))
            }
        }

        SpeechEnhancementFormatHint(
            audioSampleRate = audioSampleRate,
            audioChannelCount = audioChannelCount,
        )

        when {
            state.isDownloadInProgress -> SpeechModelDownloadingSection(state = state, onEvent = onEvent)
            !state.isModelReady -> SpeechModelDownloadSection(state = state, onEvent = onEvent)
            else -> SpeechEnhancementPresetSection(state = state, onEvent = onEvent)
        }

        Spacer(modifier = Modifier.padding(bottom = 12.dp))
    }
}

@Composable
private fun SpeechEnhancementSheetHeader(
    state: SpeechEnhancerUIState,
    onEvent: (SpeechEnhancerEvents) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showModelInfo by remember { mutableStateOf(false) }

    SpeechEnhancerModelInfoDialog(
        modelInfo = state.modelInfo,
        showDialog = showModelInfo,
        onDismiss = { showModelInfo = false },
        onDelete = {
            showModelInfo = false
            onEvent(SpeechEnhancerEvents.OnDeleteModel)
        },
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f),
        ) {
            ExperimentalBadge()
            Text(
                text = stringResource(id = R.string.speech_enhancement_sheet_title),
                style = MaterialTheme.typography.titleLarge,
            )
        }
        if (state.isModelReady) {
            IconButton(onClick = { showModelInfo = true }) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = stringResource(id = R.string.speech_enhancement_model_info_desc),
                )
            }
        }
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
            text = stringResource(id = R.string.speech_enhancement_experimental_label),
            style = MaterialTheme.typography.labelMediumEmphasized,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@PreviewLightDark
@Composable
private fun SpeechEnhancementSheetContentPreview() = RecorderAppTheme {
    Surface(color = MaterialTheme.colorScheme.background) {
        SpeechEnhancementSheetContent(
            state = SpeechEnhancerUIState(modelStatus = SpeechModelInstalledState.VALID),
            onEvent = {},
            contentPadding = PaddingValues(horizontal = 20.dp),
        )
    }
}
