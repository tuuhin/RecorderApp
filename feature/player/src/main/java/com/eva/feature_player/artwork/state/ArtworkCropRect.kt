package com.eva.feature_player.artwork

import androidx.compose.runtime.Immutable
import kotlin.math.roundToInt

/**
 * Crop bounds as normalized fractions of the source image, in the range `0f..1f`.
 */
@Immutable
internal data class ArtworkCropRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

internal data class ArtworkSourceBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
)

internal fun ArtworkCropRect.toSourceBounds(width: Int, height: Int): ArtworkSourceBounds {
    if (width <= 0 || height <= 0) return ArtworkSourceBounds(0, 0, 0, 0)

    val safeLeft = left.coerceIn(0f, 1f)
    val safeTop = top.coerceIn(0f, 1f)
    val safeRight = right.coerceIn(0f, 1f)
    val safeBottom = bottom.coerceIn(0f, 1f)

    val leftPx = (safeLeft * width).roundToInt().coerceIn(0, width - 1)
    val topPx = (safeTop * height).roundToInt().coerceIn(0, height - 1)
    val rightPx = (safeRight * width).roundToInt().coerceIn(leftPx + 1, width)
    val bottomPx = (safeBottom * height).roundToInt().coerceIn(topPx + 1, height)
    return ArtworkSourceBounds(leftPx, topPx, rightPx, bottomPx)
}
