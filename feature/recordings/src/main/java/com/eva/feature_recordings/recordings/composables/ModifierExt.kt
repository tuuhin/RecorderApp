package com.eva.feature_recordings.recordings.composables

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateMeasurement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt

internal fun Modifier.animatedWidth(progress: () -> Float, fullWidth: Dp): Modifier =
    this then AnimatedWidthElement(progress, fullWidth)

private class AnimatedWidthElement(
    private val progress: () -> Float,
    private val fullWidth: Dp,
) : ModifierNodeElement<AnimatedWidthNode>() {

    override fun create(): AnimatedWidthNode = AnimatedWidthNode(progress, fullWidth)

    override fun update(node: AnimatedWidthNode) {
        node.progress = progress
        node.fullWidth = fullWidth
        node.invalidateMeasurement()
    }

    override fun equals(other: Any?): Boolean = other is AnimatedWidthElement &&
        progress === other.progress &&
        fullWidth == other.fullWidth

    override fun hashCode(): Int = 31 * progress.hashCode() + fullWidth.hashCode()

    override fun InspectorInfo.inspectableProperties() {
        name = "animatedWidth"
        properties["progress"] = progress
        properties["fullWidth"] = fullWidth
    }
}

private class AnimatedWidthNode(
    var progress: () -> Float,
    var fullWidth: Dp,
) : LayoutModifierNode, Modifier.Node() {

    private fun IntrinsicMeasureScope.intrinsicWidth(): Int =
        (fullWidth.toPx() * progress()).roundToInt().coerceAtLeast(0)

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val width = (fullWidth.toPx() * progress()).roundToInt().coerceIn(constraints.minWidth, constraints.maxWidth)
        val placeable = measurable.measure(constraints)
        return layout(width, placeable.height) {
            placeable.placeRelative((width - placeable.width) / 2, 0)
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int =
        intrinsicWidth()

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int =
        intrinsicWidth()
}
