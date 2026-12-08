package com.eva.feature_app_metadata.composables

import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal fun WaveformBackdrop(
    modifier: Modifier = Modifier,
    barWidth: Dp = 6.dp,
    barGap: Dp = 4.dp,
    color: Color = MaterialTheme.colorScheme.secondary,
) {
    val heights = remember {
        listOf(
            .25f, .40f, .65f, .35f, .85f, .55f, .30f, .70f, .95f, .50f,
            .35f, .75f, .45f, .90f, .60f, .30f, .55f, .80f, .40f, .25f,
        )
    }

    Spacer(
        modifier = modifier.drawWithCache {
            val brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0f to Color.Transparent,
                    .45f to color,
                    .85f to color.copy(alpha = .35f),
                    1f to Color.Transparent,
                ),
                startY = 0f,
                endY = size.height,
            )
            val barWidthPx = barWidth.toPx()
            val barGapPx = barGap.toPx()
            val totalBarsWidth = barWidthPx * heights.size + barGapPx * (heights.size - 1)
            val startX = (size.width - totalBarsWidth) / 2f

            onDrawBehind {

                heights.forEachIndexed { index, baseFraction ->
                    val barHeight = size.height * baseFraction * .6f
                    drawRoundRect(
                        brush = brush,
                        topLeft = Offset(
                            x = startX + index * (barWidthPx + barGapPx),
                            y = (size.height - barHeight) / 2f,
                        ),
                        size = Size(barWidthPx, barHeight),
                        cornerRadius = CornerRadius(barWidthPx / 2f),
                    )
                }
            }
        },
    )
}
