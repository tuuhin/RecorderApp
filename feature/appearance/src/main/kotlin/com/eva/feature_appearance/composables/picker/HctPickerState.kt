package com.eva.feature_appearance.composables.picker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.materialkolor.hct.Hct
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The hue, chroma and tone the picker is at, and the color they make.
 *
 * [chroma] is the chroma asked for, which can be more than the current hue and tone reach.
 * [reachedChroma] gives the chroma the color actually has, which is what the tiles show.
 */
@Stable
internal class HctPickerState(initial: Color) {

    var hue: Double by mutableDoubleStateOf(0.0)
        private set

    var chroma: Double by mutableDoubleStateOf(0.0)
        private set

    var tone: Double by mutableDoubleStateOf(0.0)
        private set

    var reachedChroma: Double by mutableDoubleStateOf(0.0)
        private set

    var color: Color by mutableStateOf(initial)
        private set

    init {
        adopt(initial)
    }

    fun shownOf(channel: HctChannel): Int = valueOf(channel).roundToInt()

    fun valueOf(channel: HctChannel): Double = when (channel) {
        HctChannel.HUE -> hue
        HctChannel.CHROMA -> reachedChroma
        HctChannel.TONE -> tone
    }

    /**
     * Moves [channel] to [target], clamped into its range. Chroma also stops at the most the exact
     * current hue and tone reach, so a color on the edge of sRGB keeps its chroma.
     */
    fun set(channel: HctChannel, target: Double) {
        val next = target.coerceIn(channel.range)
        when (channel) {
            HctChannel.HUE -> hue = next
            HctChannel.CHROMA -> chroma = min(next, GamutLimit.edge(hue, tone))
            HctChannel.TONE -> tone = next
        }
        make()
    }

    /**
     * Moves chroma and tone together, the way the plane does.
     */
    fun setChromaAndTone(chroma: Double, tone: Double) {
        this.tone = tone.coerceIn(HctChannel.TONE.range)
        this.chroma = min(
            chroma.coerceIn(HctChannel.CHROMA.range),
            GamutLimit.edge(hue, this.tone),
        )
        make()
    }

    /**
     * Takes a color typed in another format, starting the channels over from it.
     */
    fun type(value: Color) {
        if (value == color) return
        adopt(value)
    }

    private fun make() {
        val made = Hct.from(hue, chroma, tone)
        reachedChroma = made.chroma
        color = Color(made.toInt())
    }

    private fun adopt(value: Color) {
        val hct = Hct.fromInt(value.toArgb())
        hue = hct.hue
        chroma = hct.chroma
        tone = hct.tone
        reachedChroma = hct.chroma
        color = value
    }
}

@Composable
internal fun rememberHctPickerState(initial: Color): HctPickerState =
    remember(initial) { HctPickerState(initial) }
