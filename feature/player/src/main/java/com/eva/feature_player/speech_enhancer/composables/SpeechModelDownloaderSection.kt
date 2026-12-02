package com.eva.feature_player.speech_enhancer.composables

import android.text.format.Formatter
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.CollectionPreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.eva.feature_player.speech_enhancer.SpeechModelPreviewFakes
import com.eva.feature_player.speech_enhancer.state.SpeechEnhancerEvents
import com.eva.feature_player.speech_enhancer.state.SpeechEnhancerUIState
import com.eva.feature_player.speech_enhancer.state.SpeechModelDownloadState
import com.eva.speech_enhancements.model_manager.data.SpeechModelInstalledState
import com.eva.ui.R
import com.eva.ui.theme.RecorderAppTheme

@Composable
internal fun SpeechModelDownloadSection(
    state: SpeechEnhancerUIState,
    onEvent: (SpeechEnhancerEvents) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    val sizeText by remember(state.modelInfo) {
        val size = state.modelInfo?.totalSizeBytes ?: 0
        derivedStateOf { Formatter.formatShortFileSize(context, size) }
    }


    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.modelStatus == SpeechModelInstalledState.CORRUPTED) {
            Text(
                text = stringResource(id = R.string.speech_enhancement_corrupted),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        if (state.downloadState is SpeechModelDownloadState.FailedOrCancelled) {
            Text(
                text = stringResource(id = R.string.speech_enhancement_download_failed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(all = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_download_rounded),
                    contentDescription = null,
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = state.modelInfo?.displayName
                            ?: stringResource(id = R.string.speech_enhancement_model_fallback_name),
                        style = MaterialTheme.typography.titleMediumEmphasized,
                    )
                    Text(
                        text = sizeText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Button(
            onClick = { onEvent(SpeechEnhancerEvents.OnDownloadModel) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
        ) {
            Crossfade(targetState = state.downloadState is SpeechModelDownloadState.FailedOrCancelled || state.modelStatus == SpeechModelInstalledState.CORRUPTED) { showRetry ->
                if (showRetry) Text(
                    text = stringResource(R.string.speech_enhancement_retry_download),
                    style = MaterialTheme.typography.bodyMediumEmphasized,
                )
                else Text(
                    text = stringResource(R.string.speech_enhancement_download_model),
                    style = MaterialTheme.typography.bodyMediumEmphasized,
                )
            }

        }
    }
}

@Composable
internal fun SpeechModelDownloadingSection(
    state: SpeechEnhancerUIState,
    onEvent: (SpeechEnhancerEvents) -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress by remember(state.downloadState) {
        derivedStateOf {
            when (state.downloadState) {
                is SpeechModelDownloadState.Running -> state.downloadState.progress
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
        if (state.downloadState is SpeechModelDownloadState.Running) {
            // the lambda overload reads progress in the draw phase, so a tick only invalidates the draw
            LinearProgressIndicator(
                progress = { progress() / 100f },
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {

            Crossfade(
                targetState = state.downloadState is SpeechModelDownloadState.Preparing,
            ) { isPreparing ->
                if (isPreparing) Text(
                    text = stringResource(R.string.speech_enhancement_queued),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else SpeechModelDownloadingLabel(progress = progress)
            }
            TextButton(onClick = { onEvent(SpeechEnhancerEvents.OnCancelDownload) }) {
                Text(text = stringResource(id = R.string.speech_enhancement_cancel_download))
            }
        }
    }
}

@Composable
private fun SpeechModelDownloadingLabel(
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

private class SpeechEnhancerUIStatePreviewParams : CollectionPreviewParameterProvider<SpeechEnhancerUIState>(
    listOf(
        SpeechEnhancerUIState(
            modelStatus = SpeechModelInstalledState.MISSING,
            modelInfo = SpeechModelPreviewFakes.PREVIEW_MODEL_INFO,
        ),
        SpeechEnhancerUIState(
            modelStatus = SpeechModelInstalledState.CORRUPTED,
            modelInfo = SpeechModelPreviewFakes.PREVIEW_MODEL_INFO,
            downloadState = SpeechModelDownloadState.FailedOrCancelled(reason = "Network error"),
        ),
        SpeechEnhancerUIState(
            downloadState = SpeechModelDownloadState.Running(progress = { 42 }),
        ),
        SpeechEnhancerUIState(
            downloadState = SpeechModelDownloadState.Preparing,
        ),
    ),
)

@PreviewLightDark
@Composable
private fun SpeechModelDownloaderSectionPreview(
    @PreviewParameter(SpeechEnhancerUIStatePreviewParams::class)
    state: SpeechEnhancerUIState,
) = RecorderAppTheme {
    SpeechModelDownloadSection(
        state = state,
        onEvent = {},
        modifier = Modifier.padding(20.dp),
    )
}


@PreviewLightDark
@Composable
private fun SpeechModelDownloadingSectionPreview(
    @PreviewParameter(SpeechEnhancerUIStatePreviewParams::class)
    state: SpeechEnhancerUIState,
) = RecorderAppTheme {
    SpeechModelDownloadingSection(
        state = state,
        onEvent = {},
        modifier = Modifier.padding(20.dp),
    )
}
