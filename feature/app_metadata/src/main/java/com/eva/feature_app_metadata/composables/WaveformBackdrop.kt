package com.eva.feature_app_metadata.composables

import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal fun WaveformBackdrop(
    modifier: Modifier = Modifier,
    barWidth: Dp = 4.dp,
    barGap: Dp = 4.dp,
    color: Color = MaterialTheme.colorScheme.secondary,
) {


    Spacer(
        modifier = modifier.drawWithCache {

            val waveProfile = floatArrayOf(
                .25f, .40f, .65f, .35f, .85f, .55f, .30f, .70f, .95f, .50f,
                .35f, .75f, .45f, .90f, .60f, .30f, .55f, .80f, .40f, .25f,
            )

            val barWidthPx = barWidth.toPx()
            val barGapPx = barGap.toPx()
            val stepPx = barWidthPx + barGapPx

            val barCount = if (barWidthPx > 0f && size.width >= barWidthPx)
                ((size.width + barGapPx) / stepPx).toInt().coerceAtLeast(1)
            else 0

            val totalBarsWidth = if (barCount > 0)
                barCount * barWidthPx + (barCount - 1) * barGapPx
            else 0f

            val startX = (size.width - totalBarsWidth) / 2f
            val cornerRadius = CornerRadius(barWidthPx / 2f)

            val centerY = size.height / 2f
            val brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0f to Color.Transparent,
                    .22f to color.copy(alpha = .9f),
                    .50f to color,
                    .78f to color.copy(alpha = .9f),
                    1f to Color.Transparent,
                ),
                startY = 0f,
                endY = size.height,
            )

            val maxBarHeight = size.height * .6f
            val barRects = Array(barCount) { index ->
                val fraction = sampleWave(waveProfile, index, barCount)
                val barHeight = maxBarHeight * fraction
                val left = startX + index * stepPx
                val top = centerY - barHeight / 2f
                Rect(
                    offset = Offset(left, top),
                    size = Size(barWidthPx, barHeight),
                )
            }
            val barAlphas = FloatArray(barCount) { index ->
                val position = (index + .5f) / barCount
                val edgeFade = (minOf(position, 1f - position) * 2f).coerceIn(0f, 1f)
                .5f + .5f * edgeFade
            }

            onDrawBehind {
                for (index in barRects.indices) {
                    val rect = barRects[index]
                    drawRoundRect(
                        brush = brush,
                        topLeft = rect.topLeft,
                        size = rect.size,
                        cornerRadius = cornerRadius,
                        alpha = barAlphas[index],
                    )
                }
            }
        },
    )
}

private fun sampleWave(profile: FloatArray, index: Int, count: Int): Float {
    if (count <= 1 || profile.size == 1) return profile.first()
    val pos = index.toFloat() / (count - 1) * (profile.size - 1)
    val leftIndex = pos.toInt().coerceIn(0, profile.lastIndex)
    val rightIndex = (leftIndex + 1).coerceAtMost(profile.lastIndex)
    val t = pos - leftIndex
    return profile[leftIndex] + (profile[rightIndex] - profile[leftIndex]) * t
}
