package com.eva.feature_recorder.composable

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.EaseInBounce
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.eva.transcribe_core.domain.models.TranscriptionResult
import com.eva.ui.R

@Composable
internal fun RecorderLiveTranscriptionText(
    result: TranscriptionResult,
	modifier: Modifier = Modifier,
	labelTextStyle: TextStyle = MaterialTheme.typography.labelMedium,
	fontFamily: FontFamily = FontFamily.Default,
	containerColor: Color = MaterialTheme.colorScheme.inverseSurface,
    contentColor: Color = contentColorFor(containerColor),
) {
    val uiState = when (result) {
        is TranscriptionResult.Failed -> UIRealtimeTranscriptionMode.Error(result.message)
        TranscriptionResult.Idle -> UIRealtimeTranscriptionMode.Idle
        TranscriptionResult.Ready,
        TranscriptionResult.Listening,
            -> UIRealtimeTranscriptionMode.Ready

        is TranscriptionResult.Success if result.segment.text.isBlank() ->
            UIRealtimeTranscriptionMode.Ready

        is TranscriptionResult.Success -> UIRealtimeTranscriptionMode.Success(
            segmentId = result.segment.segmentId,
            text = result.segment.text,
        )
    }

	AnimatedContent(
        targetState = uiState,
        transitionSpec = {
            val from = initialState
            val to = targetState
            val segmentChanged = from is UIRealtimeTranscriptionMode.Success &&
                to is UIRealtimeTranscriptionMode.Success &&
                from.segmentId != to.segmentId

            when {
                segmentChanged -> {
                    val enter = scaleIn(
                        initialScale = .4f,
                        animationSpec = tween(durationMillis = 100, easing = EaseInBounce),
                    ) + fadeIn()
                    val exit = scaleOut(
                        targetScale = .1f,
                        animationSpec = tween(durationMillis = 80, easing = EaseOut),
                    ) + fadeOut()
                    enter togetherWith exit
                }

                to is UIRealtimeTranscriptionMode.Success -> {
                    val enter = fadeIn() + slideInVertically { height -> height / 2 } + expandVertically()
                    val exit = fadeOut() + shrinkVertically()
                    enter togetherWith exit using SizeTransform(clip = false)
                }

                else -> fadeIn() togetherWith fadeOut()
            }
        },
        contentAlignment = Alignment.Center,
        modifier = modifier,
    ) { target ->
        when (target) {
            is UIRealtimeTranscriptionMode.Ready -> TranscriptionListeningIndicator()
            is UIRealtimeTranscriptionMode.Success -> Surface(
                color = containerColor,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.wrapContentSize(),
            ) {
				Text(
                    text = target.text,
					color = contentColor,
					fontFamily = fontFamily,
					modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
					style = labelTextStyle,
					maxLines = 2,
					textAlign = TextAlign.Center,
				)
			}

            is UIRealtimeTranscriptionMode.Error -> TranscriptionFailedText(
                message = target.message,
            )

            is UIRealtimeTranscriptionMode.Idle -> Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

private sealed interface UIRealtimeTranscriptionMode {
    data object Idle : UIRealtimeTranscriptionMode
    data object Ready : UIRealtimeTranscriptionMode
    data class Success(val segmentId: Long, val text: String) : UIRealtimeTranscriptionMode
    data class Error(val message: String? = null) : UIRealtimeTranscriptionMode
}

@Composable
private fun TranscriptionListeningIndicator(modifier: Modifier = Modifier) {
    SuggestionChip(
        onClick = {},
        label = {
            Text(
                text = stringResource(R.string.recorder_transcription_listening),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
        },
        icon = {
            Icon(
                painter = painterResource(R.drawable.ic_listener),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
        },
        border = null,
        shape = MaterialTheme.shapes.extraLarge,
        colors = SuggestionChipDefaults.suggestionChipColors(
            iconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = .8f),
            labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
        modifier = modifier,
    )
}

@Composable
private fun TranscriptionFailedText(
    message: String?,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_error_simple),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = message ?: stringResource(R.string.recorder_transcription_failed),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
