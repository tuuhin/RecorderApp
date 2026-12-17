package com.eva.designsystem.composables

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.RecorderAppTheme
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun TrackSlider(
    state: SliderState,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors = SliderDefaults.colors(),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    amplitude: (progress: Float) -> Float = WavyProgressIndicatorDefaults.indicatorAmplitude,
    wavelength: Dp = 32.dp,
    waveSpeed: Dp = wavelength,
    gapSize: Dp = 16.dp,
    stopSize: Dp = WavyProgressIndicatorDefaults.LinearTrackStopIndicatorSize,
    thumbSize: DpSize = DpSize(width = 8.dp, height = 40.dp),
    thumbCornerRadius: Dp = 4.dp,
) {
    val activeTrackColor = if (enabled) colors.activeTrackColor else colors.disabledActiveTrackColor
    val inactiveTrackColor =
        if (enabled) colors.inactiveTrackColor else colors.disabledInactiveTrackColor

    val density = LocalDensity.current

    val stroke = remember(density) {
        with(density) { Stroke(width = 8.dp.toPx(), cap = StrokeCap.Butt) }
    }

    val trackStoke = remember(density) {
        with(density) { Stroke(width = 10.dp.toPx(), cap = StrokeCap.Butt) }
    }

    Slider(
        state = state,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        onValueChangeFinished = onValueChangeFinished,
        colors = colors,
        interactionSource = interactionSource,
        thumb = {
            TrackThumb(
                interactionSource = interactionSource,
                colors = colors,
                enabled = enabled,
                thumbSize = thumbSize,
                cornerRadius = thumbCornerRadius,
            )
        },
        track = { sliderState ->
            WavyTrack(
                sliderState = sliderState,
                activeColor = activeTrackColor,
                inactiveColor = inactiveTrackColor,
                amplitude = amplitude,
                wavelength = wavelength,
                waveSpeed = waveSpeed,
                gapSize = gapSize,
                stopSize = stopSize,
                stroke = stroke,
                trackStroke = trackStoke,
            )
        },
    )
}

@Composable
private fun TrackThumb(
    interactionSource: MutableInteractionSource,
    colors: SliderColors,
    enabled: Boolean,
    thumbSize: DpSize,
    cornerRadius: Dp,
) {
    val interactions = remember { mutableStateListOf<Interaction>() }
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is FocusInteraction.Focus -> interactions.add(interaction)
                is FocusInteraction.Unfocus -> interactions.remove(interaction.focus)
                is PressInteraction.Press -> interactions.add(interaction)
                is PressInteraction.Release -> interactions.remove(interaction.press)
                is PressInteraction.Cancel -> interactions.remove(interaction.press)
                is DragInteraction.Start -> interactions.add(interaction)
                is DragInteraction.Stop -> interactions.remove(interaction.start)
                is DragInteraction.Cancel -> interactions.remove(interaction.start)
            }
        }
    }

    val isActive = interactions.isNotEmpty()
    val currentSize = if (isActive) {
        thumbSize.copy(width = thumbSize.width / 2)
    } else {
        thumbSize
    }
    val thumbColor = if (enabled) colors.thumbColor else colors.disabledThumbColor

    Box(
        modifier = Modifier.size(thumbSize),
        contentAlignment = Alignment.Center,
    ) {
        Spacer(
            modifier = Modifier
                .size(currentSize)
                .background(color = thumbColor, shape = RoundedCornerShape(cornerRadius)),
        )
    }
}

@Composable
private fun WavyTrack(
    sliderState: SliderState,
    activeColor: Color,
    inactiveColor: Color,
    amplitude: (progress: Float) -> Float,
    wavelength: Dp,
    waveSpeed: Dp,
    gapSize: Dp,
    stopSize: Dp,
    stroke: Stroke = WavyProgressIndicatorDefaults.linearIndicatorStroke,
    trackStroke: Stroke = WavyProgressIndicatorDefaults.linearTrackStroke,
) {
    val wavePhase = rememberWavePhase(wavelength = wavelength, waveSpeed = waveSpeed)
    val strokeWidth = stroke.width
    val trackStrokeWidth = trackStroke.width

    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .height(16.dp)
            .clipToBounds()
            .drawWithCache {
                val width = size.width
                val centerY = size.height / 2f
                val capWidth = strokeWidth / 2f
                val inactiveCapWidth =
                    if (trackStroke.cap == StrokeCap.Butt) 0f else trackStroke.width / 2f
                val gapPx = gapSize.toPx()
                val wavelengthPx = wavelength.toPx().coerceAtLeast(1f)
                val angularFrequency = 2f * PI.toFloat() / wavelengthPx
                val step = wavelengthPx / 32f
                val maxAmplitude = ((size.height - strokeWidth) / 2f).coerceAtLeast(0f)
                val waveStroke = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )
                val activePath = Path()
                val inactivePath = Path()
                val baseStopSize = min(trackStrokeWidth, stopSize.toPx())
                val stopOffset =
                    if (baseStopSize == trackStrokeWidth) 0f else trackStrokeWidth / 4f
                val baseStopX = width - baseStopSize - stopOffset

                onDrawBehind {
                    val fraction = sliderState.coercedValueAsFraction
                    val phaseRadians = wavePhase.value * 2f * PI.toFloat()
                    val thumbCenterX = fraction * width
                    val activeEndX = (thumbCenterX - gapPx / 2f).coerceIn(0f, width)
                    val inactiveStartX = (thumbCenterX + gapPx / 2f).coerceIn(0f, width)
                    val amplitudePx =
                        maxAmplitude * amplitude(fraction).coerceIn(0f, 1f)

                    val activePathEnd = activeEndX - capWidth
                    if (activePathEnd > capWidth) {
                        fillWavePath(
                            path = activePath,
                            startX = capWidth,
                            endX = activePathEnd,
                            centerY = centerY,
                            amplitude = amplitudePx,
                            angularFrequency = angularFrequency,
                            phaseRadians = phaseRadians,
                            step = step,
                        )
                        drawPath(path = activePath, color = activeColor, style = waveStroke)
                    }

                    val inactivePathStart = inactiveStartX + inactiveCapWidth
                    val inactivePathEnd = width - inactiveCapWidth
                    if (inactivePathEnd > inactivePathStart) {
                        inactivePath.rewind()
                        inactivePath.moveTo(inactivePathStart, centerY)
                        inactivePath.lineTo(inactivePathEnd, centerY)
                        drawPath(path = inactivePath, color = inactiveColor, style = trackStroke)
                    }

                    var stopIndicatorSize = baseStopSize
                    var indicatorX = baseStopX
                    val progressX = width * fraction + capWidth
                    if (indicatorX <= progressX) {
                        stopIndicatorSize = maxOf(0f, stopIndicatorSize - (progressX - indicatorX))
                        indicatorX = progressX
                    }
                    if (stopIndicatorSize > 0f) {
                        drawCircle(
                            color = activeColor,
                            radius = stopIndicatorSize / 2f,
                            center = Offset(
                                x = indicatorX + stopIndicatorSize / 2f,
                                y = centerY,
                            ),
                        )
                    }
                }
            },
    )
}

private fun fillWavePath(
    path: Path,
    startX: Float,
    endX: Float,
    centerY: Float,
    amplitude: Float,
    angularFrequency: Float,
    phaseRadians: Float,
    step: Float,
) {
    path.rewind()
    path.moveTo(startX, centerY + amplitude * sin(angularFrequency * startX + phaseRadians))
    var x = startX + step
    while (x < endX) {
        path.lineTo(x, centerY + amplitude * sin(angularFrequency * x + phaseRadians))
        x += step
    }
    path.lineTo(endX, centerY + amplitude * sin(angularFrequency * endX + phaseRadians))
}

@Composable
private fun rememberWavePhase(wavelength: Dp, waveSpeed: Dp): State<Float> {
    if (wavelength <= 0.dp || waveSpeed <= 0.dp) {
        return remember { mutableFloatStateOf(0f) }
    }
    val durationMillis = ((wavelength / waveSpeed) * 1000).roundToInt().coerceAtLeast(50)
    val transition = rememberInfiniteTransition(label = "TrackSliderWave")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
        ),
        label = "TrackSliderWavePhase",
    )
}

@PreviewLightDark
@Composable
private fun TrackSliderPreview() = RecorderAppTheme {
    Surface {
        val state = rememberSliderState(value = 0.6f)
        TrackSlider(
            state = state,
            onValueChange = { state.value = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        )
    }
}
