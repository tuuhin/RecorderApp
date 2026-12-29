package com.eva.feature_recorder.composable

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_recorder.R
import com.eva.fontsprovider.common.LocalAppExternalFonts
import com.eva.transcribe_core.domain.models.TranscriptionError
import com.eva.transcribe_core.domain.models.TranscriptionResult
import com.eva.transcribe_core.domain.models.TranscriptionSegmentModel
import com.eva.designsystem.R as UiR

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
        modifier = modifier
            .heightIn(min = 60.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedContent(
            targetState = uiState,
            transitionSpec = {
                fadeIn(animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)) togetherWith fadeOut(
                    animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                )
            },
            modifier = Modifier.matchParentSize(),
            label = "Realtime Transcription Text",
        ) { targetState ->
            when (targetState) {
                is UIRealtimeTranscriptionMode.Ready -> EngineReadyIndicator()

                is UIRealtimeTranscriptionMode.Success -> {
                    val transcription = state as? TranscriptionResult.Success
                    TranscriptionSegmentText(segmentModel = transcription?.segment, fontFamily = fontFamily)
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
    onClick: () -> Unit = {},
) {
    Surface(
        onClick = onClick,
        modifier = modifier.wrapContentSize(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Icon(
                painter = painterResource(UiR.drawable.ic_ai_failed),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = error,
                style = MaterialTheme.typography.bodyMediumEmphasized,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

@Composable
private fun EngineReadyIndicator(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.wrapContentSize(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_listener),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = stringResource(R.string.recorder_transcription_listening),
                style = MaterialTheme.typography.bodyMediumEmphasized,
                fontWeight = FontWeight.SemiBold,
            )

        }
    }
}

private class TranscriptionResultsPreviewParams : PreviewParameterProvider<TranscriptionResult> {
    override val values: Sequence<TranscriptionResult>
        get() = sequenceOf(
            TranscriptionResult.Listening,
            TranscriptionResult.Success(
                segment = TranscriptionSegmentModel(
                    segmentId = 2L,
                    text = "This is rather a smaller text",
                ),
            ),
            TranscriptionResult.Success(
                segment = TranscriptionSegmentModel(
                    segmentId = 2L,
                    text = "This is a longer realtime transcription segment that keeps growing as the user speaks so we can check the soft fade on the top edge",
                ),
            ),
            TranscriptionResult.Failed(
                error = TranscriptionError.TranscriptionFailed,
                message = "Transcription engine failed to start",
            ),
        )
}


@PreviewLightDark
@Composable
private fun RealtimeTranscriptionTextLongSuccessPreview(
    @PreviewParameter(TranscriptionResultsPreviewParams::class)
    state: TranscriptionResult,
) = RecorderAppTheme {
    Surface {
        RealtimeTranscriptionText(
            state = state,
            fontFamily = LocalAppExternalFonts.current.lilex,
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .width(360.dp),
        )
    }
}

