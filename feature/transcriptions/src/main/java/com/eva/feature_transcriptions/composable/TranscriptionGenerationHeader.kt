package com.eva.feature_transcriptions.composable

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.CollectionPreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_transcriptions.R
import com.eva.feature_transcriptions.state.TranscriptionGenerationState
import com.eva.fontsprovider.common.LocalAppExternalFonts

@Composable
internal fun TranscriptionGenerationHeader(
    state: TranscriptionGenerationState,
    onCancelGeneration: () -> Unit,
    onRetryGeneration: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = state !is TranscriptionGenerationState.Idle,
        enter = expandVertically(
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        ) + fadeIn(),
        exit = shrinkVertically(
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        ) + fadeOut(),
    ) {
        val isError = state is TranscriptionGenerationState.Failed ||
            state is TranscriptionGenerationState.Canceled

        val containerColor by animateColorAsState(
            targetValue = if (isError) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.secondaryContainer,
            label = "generation_header_container",
        )
        val contentColor by animateColorAsState(
            targetValue = if (isError) MaterialTheme.colorScheme.onErrorContainer
            else MaterialTheme.colorScheme.onSecondaryContainer,
            label = "generation_header_content",
        )

        Surface(
            shape = MaterialTheme.shapes.large,
            color = containerColor,
            contentColor = contentColor,
            modifier = modifier
                .fillMaxWidth()
                .animateContentSize(),
        ) {
            Crossfade(
                targetState = state,
                label = "generation_header_state",
                modifier = Modifier.fillMaxWidth(),
            ) { currentState ->
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    when (currentState) {
                        is TranscriptionGenerationState.Running -> GenerationProgressContent(
                            message = stringResource(R.string.transcriptions_generation_running),
                            progress = currentState.progress,
                            onCancel = onCancelGeneration,
                        )

                        TranscriptionGenerationState.Enqueued -> GenerationProgressContent(
                            message = stringResource(R.string.transcriptions_generation_enqueued),
                            progress = null,
                            onCancel = onCancelGeneration,
                        )

                        TranscriptionGenerationState.Blocked -> GenerationProgressContent(
                            message = stringResource(R.string.transcriptions_generation_blocked),
                            progress = null,
                            onCancel = null,
                        )

                        is TranscriptionGenerationState.Failed -> GenerationErrorContent(
                            message = currentState.reason?.takeIf(String::isNotBlank)
                                ?: stringResource(R.string.transcriptions_generation_failed),
                            onRetry = onRetryGeneration,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        TranscriptionGenerationState.Canceled -> GenerationErrorContent(
                            message = stringResource(R.string.transcriptions_generation_canceled),
                            onRetry = onRetryGeneration,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        TranscriptionGenerationState.Idle -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.GenerationProgressContent(
    message: String,
    progress: (() -> Int?)? = null,
    onCancel: (() -> Unit)?,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLargeEmphasized,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        if (progress != null) {
            Text(
                text = "${progress.invoke() ?: 0}%",
                style = MaterialTheme.typography.titleMediumEmphasized,
                fontFamily = LocalAppExternalFonts.current.splineSansMono,
            )
        }
    }
    if (progress != null)
        LinearWavyProgressIndicator(
            progress = { ((progress() ?: 0) / 100f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
        )
    else LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())

    AnimatedVisibility(
        onCancel != null,
        modifier = Modifier.align(Alignment.End),
    ) {
        TextButton(
            onClick = { onCancel?.invoke() },
            shapes = ButtonDefaults.shapes(pressedShape = ButtonDefaults.pressedShape, shape = ButtonDefaults.shape),
            colors = ButtonDefaults.textButtonColors(
                contentColor = MaterialTheme.colorScheme.onSecondary,
                containerColor = MaterialTheme.colorScheme.secondary,
            ),
            contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight),
            modifier = Modifier.align(Alignment.End),
        ) {
            Text(
                text = stringResource(R.string.transcriptions_cancel_generation),
                style = ButtonDefaults.textStyleFor(ButtonDefaults.ExtraSmallContainerHeight),
            )
        }
    }
}

@Composable
private fun GenerationErrorContent(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(text = message, style = MaterialTheme.typography.bodyMedium)
        TextButton(
            onClick = onRetry,
            shapes = ButtonDefaults.shapes(pressedShape = ButtonDefaults.pressedShape, shape = ButtonDefaults.shape),
            colors = ButtonDefaults.textButtonColors(
                contentColor = MaterialTheme.colorScheme.onError,
                containerColor = MaterialTheme.colorScheme.error,
            ),
            contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight),
            modifier = Modifier.align(Alignment.End),
        ) {
            Text(
                text = stringResource(R.string.transcriptions_retry_generation),
                style = ButtonDefaults.textStyleFor(ButtonDefaults.ExtraSmallContainerHeight),
            )
        }
    }
}

class TranscriptionGenerationStatePreviewParams :
    CollectionPreviewParameterProvider<TranscriptionGenerationState>(
        listOf(
            TranscriptionGenerationState.Enqueued,
            TranscriptionGenerationState.Running(progress = { null }),
            TranscriptionGenerationState.Running(progress = { 42 }),
            TranscriptionGenerationState.Blocked,
            TranscriptionGenerationState.Failed(reason = "Not enough memory to load the model"),
            TranscriptionGenerationState.Canceled,
        ),
    )

@PreviewLightDark
@Composable
private fun TranscriptionGenerationHeaderPreview(
    @PreviewParameter(TranscriptionGenerationStatePreviewParams::class)
    state: TranscriptionGenerationState,
) = RecorderAppTheme {
    Surface {
        TranscriptionGenerationHeader(
            state = state,
            onCancelGeneration = {},
            onRetryGeneration = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
