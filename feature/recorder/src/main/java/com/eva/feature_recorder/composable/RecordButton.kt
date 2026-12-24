package com.eva.feature_recorder.composable

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerRounding
import androidx.compose.foundation.shape.MorphPolygonShape
import androidx.compose.foundation.shape.PolygonShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_recorder.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecordButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    elevation: Dp = 4.dp,
    enabled: Boolean = true,
    size: DpSize = DpSize(
        dimensionResource(R.dimen.recorder_button_size),
        dimensionResource(R.dimen.recorder_button_size),
    ),
) {
    val recorderRed = colorResource(id = R.color.recorder_button_color)
    val rimColor = colorResource(id = R.color.recorder_button_rim_color)
    val contentDescription = stringResource(id = R.string.recorder_action_start)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current

    val animation by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "RecordButtonMorph",
    )

    val shape = remember {
        MorphPolygonShape(
            start = PolygonShape.star(
                numPoints = 9,
                innerRadiusRatio = .8f,
                innerRounding = CornerRounding.dp(2.dp),
                outerRounding = CornerRounding.dp(8.dp, smoothing = .4f),
            ),
            end = PolygonShape.circle(4),
            progress = { animation },
        )
    }

    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            PlainTooltip {
                Text(text = contentDescription)
            }
        },
        state = rememberTooltipState(),
    ) {
        Spacer(
            modifier = modifier
                .size(width = size.width, height = size.height)
                .semantics {
                    this.contentDescription = contentDescription
                }
                .graphicsLayer {
                    shadowElevation = elevation.toPx()
                    this.shape = shape
                    clip = true
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        onClick()
                    },
                )
                .drawBehind {
                    val outline = shape.createOutline(this.size, layoutDirection, this)
                    drawOutline(outline = outline, color = recorderRed)
                    drawOutline(
                        outline = outline,
                        color = rimColor,
                        style = Stroke(width = 5.dp.toPx()),
                    )
                },
        )
    }
}


@PreviewLightDark
@Composable
private fun RecordButtonPreview() = RecorderAppTheme {
    Surface {
        RecordButton(onClick = {}, modifier = Modifier.padding(24.dp))
    }
}
