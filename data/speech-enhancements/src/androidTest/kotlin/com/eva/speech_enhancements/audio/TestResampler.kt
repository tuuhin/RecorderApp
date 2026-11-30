package com.eva.speech_enhancements.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.round
import kotlin.math.sin

internal object TestResampler {

    private const val HALF_TAPS = 24
    private const val ROLLOFF = 0.95
    private const val PHASES = 512

    fun resample(input: FloatArray, inputRate: Int, outputRate: Int): FloatArray {
        if (inputRate < 0 || outputRate < 0) throw IllegalArgumentException("sample rates must be positive")

        if (inputRate == outputRate) return input.copyOf()

        val ratio = inputRate.toDouble() / outputRate.toDouble()
        val length = ((input.size.toLong() * outputRate) / inputRate).toInt()
        val cutoff = 0.5 * min(1.0, outputRate.toDouble() / inputRate.toDouble()) * ROLLOFF
        val rowLength = 2 * HALF_TAPS + 1

        // One coefficient row per sub-sample phase, normalized to unity DC gain.
        val kernel = Array(PHASES) { phase ->
            val d = phase.toDouble() / PHASES
            val row = DoubleArray(rowLength)
            var sum = 0.0
            for (j in -HALF_TAPS..HALF_TAPS) {
                val x = d - j
                val u = x / HALF_TAPS
                val weight = if (u > -1.0 && u < 1.0) {
                    val window = 0.5 * (1.0 + cos(PI * u))
                    2.0 * cutoff * sinc(2.0 * cutoff * x) * window
                } else 0.0

                row[j + HALF_TAPS] = weight
                sum += weight
            }
            if (abs(sum) > 1e-12)
                for (index in row.indices) row[index] /= sum
            row
        }

        val output = FloatArray(length)
        for (n in 0 until length) {
            val position = n * ratio
            val center = floor(position).toInt()
            val phase = minOf(PHASES - 1, round((position - center) * PHASES).toInt())
            val row = kernel[phase]
            var acc = 0.0
            for (j in -HALF_TAPS..HALF_TAPS) {
                val index = center + j
                if (index < 0 || index >= input.size) continue
                acc += row[j + HALF_TAPS] * input[index]
            }
            output[n] = acc.toFloat()
        }
        return output
    }

    private fun sinc(x: Double): Double {
        if (abs(x) < 1e-9) return 1.0
        val arg = PI * x
        return sin(arg) / arg
    }
}
