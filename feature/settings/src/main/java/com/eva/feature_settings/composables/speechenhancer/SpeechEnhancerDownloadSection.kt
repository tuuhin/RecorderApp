package com.eva.feature_settings.composables.speechenhancer

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eva.feature_settings.utils.SpeechEnhancerDownloadState
import com.eva.feature_settings.utils.SpeechEnhancerSettingsUIModel
import com.eva.speech_enhancements.model_manager.data.SpeechModelInstalledState
import com.eva.designsystem.R as UiR
import com.eva.feature_settings.R

@Composable
internal fun SpeechEnhancerDownloadSection(
    uiModel: SpeechEnhancerSettingsUIModel,
    onDownload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (uiModel.modelStatus == SpeechModelInstalledState.CORRUPTED) {
            SpeechEnhancerErrorHint(text = stringResource(id = UiR.string.speech_enhancement_corrupted))
        }
        if (uiModel.downloadState is SpeechEnhancerDownloadState.FailedOrCancelled) {
            SpeechEnhancerErrorHint(text = stringResource(id = R.string.speech_enhancement_download_failed))
        }

        Button(
            onClick = onDownload,
            contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, true),
            shapes = ButtonDefaults.shapes(
                pressedShape = ButtonDefaults.pressedShape,
                shape = ButtonDefaults.shape,
            ),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Crossfade(
                targetState = uiModel.downloadState is SpeechEnhancerDownloadState.FailedOrCancelled ||
                    uiModel.modelStatus == SpeechModelInstalledState.CORRUPTED,
                label = "SpeechEnhancerDownloadLabel",
            ) { showRetry ->
                if (showRetry) Text(
                    text = stringResource(R.string.speech_enhancement_retry_download),
                    style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
                )
                else Text(
                    text = stringResource(R.string.speech_enhancement_download_model),
                    style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
                )
            }
        }
    }
}

@Composable
internal fun SpeechEnhancerDownloadingSection(
    uiModel: SpeechEnhancerSettingsUIModel,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress by remember(uiModel.downloadState) {
        derivedStateOf {
            when (uiModel.downloadState) {
                is SpeechEnhancerDownloadState.Running -> uiModel.downloadState.progress
                else -> {
                    { 0 }
                }
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (uiModel.downloadState is SpeechEnhancerDownloadState.Running) {
            LinearWavyProgressIndicator(
                progress = { progress() / 100f },
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Crossfade(
                targetState = uiModel.downloadState is SpeechEnhancerDownloadState.Preparing,
                label = "SpeechEnhancerDownloadingLabel",
            ) { isPreparing ->
                if (isPreparing) Text(
                    text = stringResource(R.string.speech_enhancement_queued),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else SpeechEnhancerDownloadingLabel(progress = progress)
            }
            TextButton(
                onClick = onCancel,
                contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight),
            ) {
                Text(
                    text = stringResource(id = R.string.speech_enhancement_cancel_download),
                    style = ButtonDefaults.textStyleFor(ButtonDefaults.ExtraSmallContainerHeight),
                )
            }
        }
    }
}

@Composable
private fun SpeechEnhancerDownloadingLabel(
    progress: (() -> Int)?,
    modifier: Modifier = Modifier,
) {
    val percent = progress?.invoke()
    Text(
        text = stringResource(R.string.speech_enhancement_downloading) + (percent?.let { " $it%" } ?: ""),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
private fun SpeechEnhancerErrorHint(
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(UiR.drawable.ic_ai_failed),
                contentDescription = null,
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmallEmphasized,
            )
        }
    }
}
