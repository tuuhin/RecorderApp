package com.eva.feature_appearance.composables.picker

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.materialkolor.hct.Hct

private const val HUE_SAMPLES = 60
private const val TRACK_TONE = 65.0
private const val FULL_TURN = 360.0


@Composable
internal fun HueTrack(
    state: HctPickerState,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
) {
    val ring = MaterialTheme.colorScheme.surfaceContainerLowest
    val colors = remember { hueGradient() }

    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .clip(shape)
            .pointerInput(state) {
                fun updateHue(x: Float) {
                    val fraction = (x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    state.set(HctChannel.HUE, fraction * FULL_TURN)
                }

                detectHorizontalDragGestures(
                    onDragStart = { offset -> updateHue(offset.x) },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        updateHue(change.position.x)
                    },
                )
            }
            .drawWithCache {
                val brushGradient = Brush.horizontalGradient(colors)
                onDrawBehind {
                    drawRect(brush = brushGradient)
                    val fraction = (state.hue / FULL_TURN).toFloat().coerceIn(0f, 1f)
                    drawThumb(
                        center = Offset(x = size.width * fraction, y = size.height / 2f),
                        color = state.color,
                        ring = ring,
                    )
                }
            },
    )
}

private fun hueGradient(): List<Color> = (0..HUE_SAMPLES).map { index ->
    val hue = FULL_TURN * index / HUE_SAMPLES
    val chroma = GamutLimit.maxChroma(hue, TRACK_TONE)
    Color(Hct.from(hue, chroma, TRACK_TONE).toInt())
}

private fun DrawScope.drawThumb(center: Offset, color: Color, ring: Color) {
    val radius = size.height / 2f - 2.dp.toPx()
    drawCircle(color = Color.Black.copy(alpha = 0.3f), radius = radius + 2.dp.toPx(), center = center)
    drawCircle(color = color, radius = radius, center = center)
    drawCircle(color = ring, radius = radius, center = center, style = Stroke(width = 2.dp.toPx()))
}
