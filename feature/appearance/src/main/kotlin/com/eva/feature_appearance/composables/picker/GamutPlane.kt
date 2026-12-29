package com.eva.feature_appearance.composables.picker

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.eva.feature_appearance.R
import com.materialkolor.hct.Hct
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.Canvas as GraphicCanvas

private const val SAMPLES_ACROSS = 64
private const val SAMPLES_UP = 44
private const val SPAN_ROOM = 1.06
private const val KEPT_PICTURES = 8
private const val HATCH_ALPHA = 0.38f

@Composable
internal fun GamutPlane(
    state: HctPickerState,
    modifier: Modifier = Modifier,
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val pictures = remember { PlanePictures() }
    val hueSlot = state.hue.roundToInt().mod(360)

    LaunchedEffect(pictures, hueSlot) {
        pictures.follow(hueSlot)
    }

    val picture = pictures.shown
    val span = picture?.span ?: 1.0
    val chroma = state.reachedChroma
    val tone = state.tone

    val accent = MaterialTheme.colorScheme.outline
    val surface = MaterialTheme.colorScheme.surfaceContainerLow
    val hatched = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = HATCH_ALPHA)

    Box(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(PlaneCornerRadius))
                .pointerInput(state, span, isRtl) {
                    fun moveTo(position: Offset) {
                        val across = (position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val up = 1f - (position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val newChroma = (if (isRtl) 1f - across else across) * span
                        state.setChromaAndTone(newChroma, HctChannel.TONE.valueAt(up))
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        moveTo(down.position)
                        drag(down.id) { change ->
                            change.consume()
                            moveTo(change.position)
                        }
                    }
                },
        ) {
            val outline = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = 0f,
                        top = 0f,
                        right = size.width,
                        bottom = size.height,
                        cornerRadius = CornerRadius(PlaneCornerRadius.toPx()),
                    ),
                )
            }
            clipPath(outline) {
                drawRect(surface)
                if (picture != null) {
                    drawImage(
                        image = picture.image,
                        srcSize = IntSize(picture.image.width, picture.image.height),
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                        filterQuality = FilterQuality.Low,
                    )
                }
                val edgePath = picture?.let { buildEdgePath(it, size.width, size.height, isRtl) }
                if (edgePath != null) {
                    drawPath(edgePath.second, surface)
                    clipPath(edgePath.second) {
                        var x = -size.height
                        while (x < size.width) {
                            drawLine(
                                color = hatched,
                                start = Offset(x, size.height),
                                end = Offset(x + size.height, 0f),
                                strokeWidth = 1.dp.toPx(),
                            )
                            x += 8.dp.toPx()
                        }
                    }
                    drawPath(
                        path = edgePath.first,
                        color = hatched,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }

                val guideY = size.height * (1f - HctChannel.TONE.fractionOf(tone))
                drawLine(
                    color = accent.copy(alpha = 0.6f),
                    start = Offset(0f, guideY),
                    end = Offset(size.width, guideY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(6.dp.toPx(), 6.dp.toPx()),
                    ),
                )

                val along = (chroma / span).toFloat().coerceIn(0f, 1f)
                val center = Offset(
                    size.width * (if (isRtl) 1f - along else along),
                    guideY,
                )
                drawPuck(center, state.color, surface)
            }
        }

        PlaneLabel(
            text = stringResource(R.string.appearance_picker_tone_top, TONE_TOP),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
        )
        PlaneLabel(
            text = stringResource(R.string.appearance_picker_tone_top, 0),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp),
        )
        PlaneLabel(
            text = stringResource(R.string.appearance_picker_chroma_span, picture?.span?.roundToInt() ?: 0),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp),
        )
    }
}

@Composable
private fun PlaneLabel(text: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.75f),
        shape = RoundedCornerShape(6.dp),
        modifier = modifier,
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

private fun DrawScope.drawPuck(center: Offset, color: Color, ring: Color) {
    val radius = 9.dp.toPx()
    drawCircle(color = Color.Black.copy(alpha = 0.35f), radius = radius + 2.dp.toPx(), center = center)
    drawCircle(color = color, radius = radius, center = center)
    drawCircle(color = ring, radius = radius, center = center, style = Stroke(width = 2.dp.toPx()))
}

/**
 * The sRGB edge and the stretch past it, both from tone 100 down to tone 0.
 */
private fun buildEdgePath(
    picture: PlanePicture,
    width: Float,
    height: Float,
    isRtl: Boolean,
): Pair<Path, Path> {
    fun xOf(chroma: Double): Float {
        val along = (chroma / picture.span).toFloat().coerceIn(0f, 1f)
        return width * (if (isRtl) 1f - along else along)
    }

    val farX = if (isRtl) 0f else width
    val drawn = smoothEdge(picture.edges)
    val edge = Path()
    val past = Path().apply { moveTo(farX, 0f) }

    for (tone in TONE_TOP downTo 0) {
        val point = Offset(xOf(drawn[tone]), height * (1f - tone / TONE_TOP.toFloat()))
        if (tone == TONE_TOP) edge.moveTo(point.x, point.y) else edge.lineTo(point.x, point.y)
        past.lineTo(point.x, point.y)
    }
    past.lineTo(farX, height)
    past.close()
    return edge to past
}

/**
 * The plane's sampled picture at one whole hue.
 *
 * @property[span] The chroma the plane reaches, the widest chroma of the hue with some room.
 * @property[edges] The most chroma sRGB shows at each whole tone, 0 to 100.
 * @property[image] [SAMPLES_ACROSS] by [SAMPLES_UP] colors, tone 100 at the top.
 */
private class PlanePicture(
    val hue: Int,
    val span: Double,
    val edges: DoubleArray,
    val image: ImageBitmap,
)

/**
 * Samples the plane at [hue]. Takes a few milliseconds, so it runs away from the main thread.
 */
private fun buildPlanePicture(hue: Int): PlanePicture {
    val edges = DoubleArray(TONE_TOP + 1) { tone ->
        GamutLimit.maxChroma(hue.toDouble(), tone.toDouble())
    }
    val span = edges.max() * SPAN_ROOM
    val image = ImageBitmap(SAMPLES_ACROSS, SAMPLES_UP)
    val canvas = GraphicCanvas(image)
    val paint = Paint()

    for (row in 0 until SAMPLES_UP) {
        val tone = TONE_TOP * (1.0 - (row + 0.5) / SAMPLES_UP)
        val edge = GamutLimit.maxChroma(hue.toDouble(), tone)
        for (column in 0 until SAMPLES_ACROSS) {
            val chroma = min(span * (column + 0.5) / SAMPLES_ACROSS, edge)
            paint.color = Color(Hct.from(hue.toDouble(), chroma, tone).toInt())
            canvas.drawRect(column.toFloat(), row.toFloat(), column + 1f, row + 1f, paint)
        }
    }
    return PlanePicture(hue, span, edges, image)
}

/**
 * The pictures the plane shows, one per whole hue, kept so scrubbing back is instant.
 */
private class PlanePictures {

    private val kept = LinkedHashMap<Int, PlanePicture>()

    var shown: PlanePicture? by mutableStateOf(null)
        private set

    suspend fun follow(hue: Int) {
        val cached = kept[hue]
        if (cached != null) {
            shown = cached
            return
        }
        val built = withContext(Dispatchers.Default) { buildPlanePicture(hue) }
        kept[hue] = built
        while (kept.size > KEPT_PICTURES) {
            kept.remove(kept.keys.first())
        }
        shown = built
    }
}

internal val PlaneCornerRadius: Dp = 16.dp
