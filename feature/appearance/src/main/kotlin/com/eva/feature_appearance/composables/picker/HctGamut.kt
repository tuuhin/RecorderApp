package com.eva.feature_appearance.composables.picker

import com.materialkolor.hct.Hct
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Past the most chroma sRGB reaches at any hue and tone, which is a little over 113 for red.
 */
internal const val CHROMA_CEILING: Double = 120.0

internal const val TONE_TOP: Int = 100

private const val HUE_SLOTS: Int = 360
private const val TONE_SLOTS: Int = 101

/**
 * Halvings of [CHROMA_CEILING], enough to land within a few hundredths.
 */
private const val SEARCH_STEPS: Int = 12

/**
 * How far below the ask [Hct.from] may land and still count as reaching it.
 */
private const val SEARCH_SLACK: Double = 2.0

/**
 * The most chroma sRGB can show at a hue and tone.
 *
 * [edge] answers at the exact hue and tone and is what limits the chroma the picker sets.
 * [maxChroma] keeps one answer per whole hue and whole tone for shading the plane, which is as fine
 * as the plane can show and small enough to keep every one of them.
 */
internal object GamutLimit {

    private val cache = DoubleArray(HUE_SLOTS * TONE_SLOTS) { Double.NaN }

    fun edge(hue: Double, tone: Double): Double {
        var reached = 0.0
        var beyond = CHROMA_CEILING
        repeat(SEARCH_STEPS) {
            val ask = (reached + beyond) / 2
            if (Hct.from(hue, ask, tone).chroma >= ask - SEARCH_SLACK) reached = ask
            else beyond = ask
        }
        return min(reached, Hct.from(hue, reached, tone).chroma)
    }

    fun maxChroma(hue: Double, tone: Double): Double {
        val wholeHue = hue.roundToInt().mod(HUE_SLOTS)
        val wholeTone = tone.roundToInt().coerceIn(0, TONE_SLOTS - 1)
        val slot = wholeHue * TONE_SLOTS + wholeTone
        val cached = cache[slot]
        if (!cached.isNaN()) return cached
        return edge(wholeHue.toDouble(), wholeTone.toDouble()).also { cache[slot] = it }
    }
}

/**
 * One of the three HCT channels the picker edits.
 */
internal enum class HctChannel(
    val range: ClosedFloatingPointRange<Double>,
) {
    HUE(0.0..360.0),
    CHROMA(0.0..CHROMA_CEILING),
    TONE(0.0..TONE_TOP.toDouble());

    fun fractionOf(value: Double): Float =
        ((value - range.start) / (range.endInclusive - range.start)).toFloat().coerceIn(0f, 1f)

    fun valueAt(fraction: Float): Double =
        range.start + fraction.coerceIn(0f, 1f) * (range.endInclusive - range.start)
}

/**
 * The edge as drawn, with the search's slack taken out near white and black, so it never doubles
 * back on itself under the plane's corners.
 */
internal fun smoothEdge(edges: DoubleArray): DoubleArray {
    val drawn = edges.copyOf()
    val widest = edges.indices.maxBy { tone -> edges[tone] }
    for (tone in widest + 1..edges.lastIndex) drawn[tone] = min(drawn[tone], drawn[tone - 1])
    for (tone in widest - 1 downTo 0) drawn[tone] = min(drawn[tone], drawn[tone + 1])
    drawn[0] = 0.0
    drawn[drawn.lastIndex] = 0.0
    return drawn
}
