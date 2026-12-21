package com.eva.feature_editor.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.eva.designsystem.composables.DurationText
import com.eva.designsystem.composables.ThreeSplitButtonDefaults
import com.eva.designsystem.composables.ThreeSplitButtonLayout
import com.eva.designsystem.theme.DownloadableFonts
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.editor.domain.model.AudioClipConfig
import com.eva.feature_editor.R
import com.eva.feature_editor.event.EditorScreenEvent
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@Composable
private fun AudioClipChip(
    duration: Duration,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onMinus: (Duration) -> Unit = {},
    onPlus: (Duration) -> Unit = {},
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    numberFontFamily: FontFamily? = DownloadableFonts.SPLINE_SANS_MONO_FONT_FAMILY,
) {
    val buttonColors = ButtonDefaults.buttonColors(
        containerColor = containerColor,
        contentColor = contentColor,
        disabledContainerColor = containerColor,
        disabledContentColor = contentColor,
    )

    ThreeSplitButtonLayout(
        modifier = modifier.alpha(if (enabled) 1f else 0.38f),
        leadingButton = {
            SplitButtonDefaults.LeadingButton(
                onClick = { onMinus(duration - 1.seconds) },
                enabled = enabled,
                colors = buttonColors,
                elevation = null,
                contentPadding = ThreeSplitButtonDefaults.MiddleButtonContentPadding,
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = stringResource(R.string.editor_subtract_second_description),
                    modifier = Modifier.size(SplitButtonDefaults.LeadingIconSize),
                )
            }
        },
        middleButton = {
            ThreeSplitButtonDefaults.MiddleSurface(
                shapes = ThreeSplitButtonDefaults.middleButtonShapesFor(
                    SplitButtonDefaults.SmallContainerHeight,
                ),
                color = containerColor,
                contentColor = contentColor,
            ) {
                DurationText(
                    duration = duration,
                    fontFamily = numberFontFamily,
                    color = contentColor,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        trailingButton = {
            SplitButtonDefaults.TrailingButton(
                onClick = { onPlus(duration + 1.seconds) },
                enabled = enabled,
                colors = buttonColors,
                elevation = null,
                contentPadding = ThreeSplitButtonDefaults.MiddleButtonContentPadding,
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.editor_add_second_description),
                    modifier = Modifier.size(SplitButtonDefaults.LeadingIconSize),
                )
            }
        },
    )
}

@Composable
internal fun AudioClipChipRow(
    trackDuration: Duration,
    onEvent: (EditorScreenEvent) -> Unit,
    modifier: Modifier = Modifier,
    minClipLength: Duration = AudioClipConfig.MIN_CLIP_DURATION,
    clipConfig: AudioClipConfig? = null,
    enabled: Boolean = true,
) {
    val localClipConfig by remember(trackDuration, clipConfig) {
        val supposeToBe = AudioClipConfig(0.milliseconds, trackDuration)
        mutableStateOf(clipConfig ?: supposeToBe)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // start clipper
        AudioClipChip(
            duration = localClipConfig.start,
            enabled = enabled,
            onPlus = { duration ->
                if (duration <= trackDuration && localClipConfig.end - duration >= minClipLength)
                    onEvent(EditorScreenEvent.OnClipConfigChange(localClipConfig.copy(start = duration)))
            },
            onMinus = { duration ->
                val newStart = if (duration >= 0.seconds) duration else Duration.ZERO
                onEvent(EditorScreenEvent.OnClipConfigChange(localClipConfig.copy(start = newStart)))
            },
        )
        // end clipper
        AudioClipChip(
            duration = localClipConfig.end,
            enabled = enabled,
            onPlus = { duration ->
                val newEnd = if (duration <= trackDuration) duration else trackDuration
                onEvent(EditorScreenEvent.OnClipConfigChange(localClipConfig.copy(end = newEnd)))
            },
            onMinus = { duration ->
                if (duration >= 0.seconds && duration - localClipConfig.start >= minClipLength)
                    onEvent(EditorScreenEvent.OnClipConfigChange(localClipConfig.copy(end = duration)))
            },
        )
    }
}

@PreviewLightDark
@Composable
private fun AudioClipChipRowPreview() = RecorderAppTheme {
    Surface { AudioClipChipRow(trackDuration = 10.minutes, onEvent = {}) }
}
