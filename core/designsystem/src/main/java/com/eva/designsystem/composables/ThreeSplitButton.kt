package com.eva.designsystem.composables

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.SplitButtonShapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.RecorderAppTheme

/**
 * A [SplitButtonLayout] variant with three slots: leading, middle and trailing.
 *
 * The leading and trailing buttons should use [SplitButtonDefaults.LeadingButton] and
 * [SplitButtonDefaults.TrailingButton]. Use [ThreeSplitButtonDefaults.MiddleButton] for the middle
 * slot so its inner corners match the adjacent buttons.
 */
@Composable
fun ThreeSplitButtonLayout(
    leadingButton: @Composable () -> Unit,
    middleButton: @Composable () -> Unit,
    trailingButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    spacing: Dp = SplitButtonDefaults.Spacing,
) {
    Layout(
        {
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                Box(
                    modifier = Modifier.layoutId(LeadingButtonLayoutId),
                    contentAlignment = Alignment.Center,
                    propagateMinConstraints = true,
                ) {
                    leadingButton()
                }
                Box(
                    modifier = Modifier.layoutId(MiddleButtonLayoutId),
                    contentAlignment = Alignment.Center,
                    propagateMinConstraints = true,
                ) {
                    middleButton()
                }
                Box(
                    modifier = Modifier.layoutId(TrailingButtonLayoutId),
                    contentAlignment = Alignment.Center,
                    propagateMinConstraints = true,
                ) {
                    trailingButton()
                }
            }
        },
        modifier.minimumInteractiveComponentSize(),
        measurePolicy = { measurables, constraints ->
            val leadingMeasurable = measurables.first { it.layoutId == LeadingButtonLayoutId }
            val middleMeasurable = measurables.first { it.layoutId == MiddleButtonLayoutId }
            val trailingMeasurable = measurables.first { it.layoutId == TrailingButtonLayoutId }
            val spacingPx = spacing.roundToPx()

            val trailingWidth = trailingMeasurable
                .maxIntrinsicWidth(constraints.maxHeight)
                .coerceIn(0, constraints.maxWidth)
            val remainingWidth = (constraints.maxWidth - trailingWidth - spacingPx * 2).coerceAtLeast(0)

            val middleIntrinsicWidth = middleMeasurable.maxIntrinsicWidth(constraints.maxHeight)
            val middleWidth = middleIntrinsicWidth.coerceIn(0, remainingWidth)
            val leadingAvailableWidth = (remainingWidth - middleWidth).coerceAtLeast(0)
            val leadingWidth = leadingMeasurable
                .maxIntrinsicWidth(constraints.maxHeight)
                .coerceIn(0, leadingAvailableWidth)

            val maxHeight = constraints.constrainHeight(
                maxOf(
                    leadingMeasurable.maxIntrinsicHeight(leadingWidth),
                    middleMeasurable.maxIntrinsicHeight(middleWidth),
                    trailingMeasurable.maxIntrinsicHeight(trailingWidth),
                ),
            )

            val leadingPlaceable = leadingMeasurable.measure(
                constraints.copy(minWidth = 0, maxWidth = leadingWidth, minHeight = maxHeight, maxHeight = maxHeight),
            )
            val middlePlaceable = middleMeasurable.measure(
                constraints.copy(minWidth = 0, maxWidth = middleWidth, minHeight = maxHeight, maxHeight = maxHeight),
            )
            val trailingPlaceable = trailingMeasurable.measure(
                constraints.copy(minWidth = 0, maxWidth = trailingWidth, minHeight = maxHeight, maxHeight = maxHeight),
            )

            val width = constraints.constrainWidth(
                leadingPlaceable.width + middlePlaceable.width + trailingPlaceable.width + spacingPx * 2,
            )
            val height = constraints.constrainHeight(
                maxOf(leadingPlaceable.height, middlePlaceable.height, trailingPlaceable.height),
            )

            layout(width, height) {
                val leadingX = 0
                val middleX = leadingPlaceable.width + spacingPx
                val trailingX = middleX + middlePlaceable.width + spacingPx
                leadingPlaceable.placeRelative(x = leadingX, y = (height - leadingPlaceable.height) / 2)
                middlePlaceable.placeRelative(x = middleX, y = (height - middlePlaceable.height) / 2)
                trailingPlaceable.placeRelative(x = trailingX, y = (height - trailingPlaceable.height) / 2)
            }
        },
    )
}

object ThreeSplitButtonDefaults {

    /** Default content padding of the middle button. */
    val MiddleButtonContentPadding: PaddingValues = PaddingValues(horizontal = 12.dp)

    /**
     * Recommended middle button [SplitButtonShapes] for a provided button height.
     *
     * @param buttonHeight The height of the button
     */
    @Composable
    fun middleButtonShapesFor(buttonHeight: Dp): SplitButtonShapes {
        val xSmallHeight = ButtonDefaults.ExtraSmallContainerHeight
        val smallHeight = ButtonDefaults.MinHeight
        val mediumHeight = ButtonDefaults.MediumContainerHeight
        val largeHeight = ButtonDefaults.LargeContainerHeight
        val xLargeHeight = ButtonDefaults.ExtraLargeContainerHeight
        return when {
            buttonHeight <= (xSmallHeight + smallHeight) / 2 ->
                middleButtonShapes(
                    cornerSize = SplitButtonDefaults.ExtraSmallInnerCornerSize,
                    pressedCornerSize = SplitButtonDefaults.ExtraSmallInnerCornerSizePressed,
                )

            buttonHeight <= (smallHeight + mediumHeight) / 2 ->
                middleButtonShapes(
                    cornerSize = SplitButtonDefaults.SmallInnerCornerSize,
                    pressedCornerSize = SplitButtonDefaults.SmallInnerCornerSizePressed,
                )

            buttonHeight <= (mediumHeight + largeHeight) / 2 ->
                middleButtonShapes(
                    cornerSize = SplitButtonDefaults.MediumInnerCornerSize,
                    pressedCornerSize = SplitButtonDefaults.MediumInnerCornerSizePressed,
                )

            buttonHeight <= (largeHeight + xLargeHeight) / 2 ->
                middleButtonShapes(
                    cornerSize = SplitButtonDefaults.LargeInnerCornerSize,
                    pressedCornerSize = SplitButtonDefaults.LargeInnerCornerSizePressed,
                )

            else ->
                middleButtonShapes(
                    cornerSize = SplitButtonDefaults.ExtraLargeInnerCornerSize,
                    pressedCornerSize = SplitButtonDefaults.ExtraLargeInnerCornerSizePressed,
                )
        }
    }

    /**
     * Creates a middle button that visually joins the leading and trailing split buttons.
     *
     * @param onClick called when this button is clicked
     * @param modifier the [Modifier] to be applied to this button
     * @param enabled controls the enabled state of this button
     * @param shapes the [SplitButtonShapes] morphed based on interaction
     * @param colors [ButtonColors] used to resolve colors for this button
     * @param elevation [ButtonElevation] used to resolve elevation for this button
     * @param border the border to draw around the container of this button
     * @param contentPadding spacing values applied between container and content
     * @param interactionSource optional hoisted [MutableInteractionSource]
     * @param content the content to be placed in this button
     */
    @Composable
    fun MiddleButton(
        onClick: () -> Unit,
        modifier: Modifier = Modifier,
        enabled: Boolean = true,
        shapes: SplitButtonShapes = middleButtonShapesFor(SplitButtonDefaults.SmallContainerHeight),
        colors: ButtonColors = ButtonDefaults.buttonColors(),
        elevation: ButtonElevation? = ButtonDefaults.buttonElevation(),
        border: BorderStroke? = null,
        contentPadding: PaddingValues = MiddleButtonContentPadding,
        interactionSource: MutableInteractionSource? = null,
        content: @Composable RowScope.() -> Unit,
    ) {
        SplitButtonDefaults.LeadingButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shapes = shapes,
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = interactionSource,
            content = content,
        )
    }

    /**
     * Creates a non-interactive middle surface that visually joins the leading and trailing split
     * buttons. The surface keeps the resting shape of the middle button.
     *
     * @param modifier the [Modifier] to be applied to this surface
     * @param shapes the [SplitButtonShapes] whose resting shape is used for this surface
     * @param color the container color of this surface
     * @param contentColor the preferred content color provided by this surface
     * @param contentPadding spacing values applied between the container and content
     * @param content the content to be placed in this surface
     */
    @Composable
    fun MiddleSurface(
        modifier: Modifier = Modifier,
        shapes: SplitButtonShapes = middleButtonShapesFor(SplitButtonDefaults.SmallContainerHeight),
        color: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor: Color = contentColorFor(color),
        contentPadding: PaddingValues = MiddleButtonContentPadding,
        content: @Composable () -> Unit,
    ) {
        Surface(
            modifier = modifier.defaultMinSize(
                minWidth = 48.dp,
                minHeight = SplitButtonDefaults.SmallContainerHeight,
            ),
            shape = shapes.shape,
            color = color,
            contentColor = contentColor,
        ) {
            Box(
                modifier = Modifier.padding(contentPadding),
                contentAlignment = Alignment.Center,
            ) {
                content()
            }
        }
    }

    private fun middleButtonShapes(
        cornerSize: CornerSize,
        pressedCornerSize: CornerSize,
    ): SplitButtonShapes = SplitButtonShapes(
        shape = middleButtonShape(cornerSize),
        pressedShape = middleButtonShape(pressedCornerSize),
        checkedShape = null,
    )

    private fun middleButtonShape(cornerSize: CornerSize): Shape = RoundedCornerShape(
        topStart = cornerSize,
        topEnd = cornerSize,
        bottomEnd = cornerSize,
        bottomStart = cornerSize,
    )
}

private const val LeadingButtonLayoutId = "ThreeSplitButtonLeading"
private const val MiddleButtonLayoutId = "ThreeSplitButtonMiddle"
private const val TrailingButtonLayoutId = "ThreeSplitButtonTrailing"

@Preview
@Composable
private fun ThreeSplitButtonLayoutPreview() = RecorderAppTheme {
    ThreeSplitButtonLayout(
        leadingButton = {
            SplitButtonDefaults.LeadingButton(onClick = {}) {
                Text(text = "A")
            }
        },
        middleButton = {
            ThreeSplitButtonDefaults.MiddleButton(onClick = {}) {
                Text(text = "B")
            }
        },
        trailingButton = {
            SplitButtonDefaults.TrailingButton(onClick = {}) {
                Text(text = "C")
            }
        },
    )
}
