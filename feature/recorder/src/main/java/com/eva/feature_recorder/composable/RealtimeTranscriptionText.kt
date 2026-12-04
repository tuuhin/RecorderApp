package com.eva.feature_recorder.composable

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eva.transcribe_core.domain.models.TranscriptionResult
import com.eva.ui.R

@Composable
internal fun RealtimeTranscriptionText(
    state: TranscriptionResult,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily = FontFamily.Default,
) {
    val uiState by remember(state) {
        derivedStateOf {
            when (state) {
                is TranscriptionResult.Failed -> UIRealtimeTranscriptionMode.Error
                TranscriptionResult.Idle -> UIRealtimeTranscriptionMode.Idle
                TranscriptionResult.Ready, TranscriptionResult.Listening -> UIRealtimeTranscriptionMode.Ready
                is TranscriptionResult.Success if state.segment.text.isBlank() -> UIRealtimeTranscriptionMode.Ready
                is TranscriptionResult.Success -> {
                    val id = state.segment.segmentId
                    UIRealtimeTranscriptionMode.Success(segmentId = id)
                }
            }
        }
    }

    Box(
        modifier = modifier.heightIn(min = 42.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedContent(
            targetState = uiState,
            transitionSpec = {
                if (targetState is UIRealtimeTranscriptionMode.Success) {
                    val enter = fadeIn() + slideInVertically { height -> height / 2 } + expandVertically()
                    val exit = fadeOut() + shrinkVertically()
                    enter togetherWith exit using SizeTransform(clip = false)
                } else {
                    fadeIn() togetherWith fadeOut()
                }
            },
            contentAlignment = Alignment.Center,
        ) { targetState ->
            when (targetState) {
                is UIRealtimeTranscriptionMode.Ready -> EngineReadyIndicator()

                is UIRealtimeTranscriptionMode.Success -> {
                    val transcription = state as? TranscriptionResult.Success
                    TranscriptionSegmentText(
                        segmentModel = transcription?.segment,
                        fontFamily = fontFamily,
                    )
                }

                is UIRealtimeTranscriptionMode.Error -> {
                    val failed = state as? TranscriptionResult.Failed
                    TranscriptionEngineFailed(
                        error = failed?.message ?: stringResource(R.string.recorder_transcription_failed),
                    )
                }

                UIRealtimeTranscriptionMode.Idle -> Unit
            }
        }
    }
}

private sealed interface UIRealtimeTranscriptionMode {
    data object Idle : UIRealtimeTranscriptionMode
    data object Ready : UIRealtimeTranscriptionMode

    // segment id differentiates a segment, not the message
    data class Success(val segmentId: Long) : UIRealtimeTranscriptionMode
    data object Error : UIRealtimeTranscriptionMode
}


@Composable
private fun TranscriptionEngineFailed(
    error: String,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_ai_failed),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = error,
            style = MaterialTheme.typography.titleMediumEmphasized,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onErrorContainer,
        )
    }
}

@Composable
private fun EngineReadyIndicator(modifier: Modifier = Modifier) {
    SuggestionChip(
        onClick = {},
        label = {
            Text(
                text = stringResource(R.string.recorder_transcription_listening),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
        },
        border = null,
        shape = MaterialTheme.shapes.extraLarge,
        icon = {
            Icon(
                painter = painterResource(R.drawable.ic_listener),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
        },
        modifier = modifier,
        colors = SuggestionChipDefaults.suggestionChipColors(
            iconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = .8f),
            labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    )
}
