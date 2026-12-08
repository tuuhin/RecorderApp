package com.eva.transcribe_offline.data.decoder

import kotlin.math.roundToInt

internal class PCMResampler(
    private val sourceRate: Int,
    private val targetRate: Int,
) {

    private val step: Double = sourceRate.toDouble() / targetRate

    private var pending: ShortArray = ShortArray(0)
    private var position: Double = 0.0

    init {
        require(sourceRate > 0 && targetRate > 0) { "Sample rates must be positive" }
    }

    fun process(samples: ShortArray): ShortArray {
        if (samples.isEmpty()) return ShortArray(0)
        if (sourceRate == targetRate) return samples

        val combined = ShortArray(pending.size + samples.size)
        pending.copyInto(combined)
        samples.copyInto(combined, destinationOffset = pending.size)

        val output = ShortArray(maxOutputSize(combined.size))
        var count = 0
        var readPosition = position
        while (readPosition + 1.0 < combined.size) {
            output[count++] = combined.interpolateAt(readPosition)
            readPosition += step
        }

        val consumed = readPosition.toInt().coerceAtMost(combined.size)
        pending = combined.copyOfRange(consumed, combined.size)
        position = readPosition - consumed
        return output.copyOf(count)
    }

    fun flush(): ShortArray {
        if (sourceRate == targetRate || pending.isEmpty()) return ShortArray(0)

        val output = ShortArray(maxOutputSize(pending.size))
        var count = 0
        var readPosition = position
        val lastSample = pending.last()
        while (readPosition < pending.size) {
            val index = readPosition.toInt()
            val fraction = readPosition - index
            val from = pending[index].toDouble()
            val to = if (index + 1 < pending.size) pending[index + 1].toDouble()
            else lastSample.toDouble()
            output[count++] = (from + (to - from) * fraction).roundToInt().toShort()
            readPosition += step
        }

        pending = ShortArray(0)
        position = 0.0
        return output.copyOf(count)
    }

    private fun ShortArray.interpolateAt(position: Double): Short {
        val index = position.toInt()
        val fraction = position - index
        val from = this[index].toDouble()
        val to = this[index + 1].toDouble()
        return (from + (to - from) * fraction).roundToInt().toShort()
    }

    private fun maxOutputSize(inputSize: Int): Int {
        val available = inputSize - position
        if (step <= 0.0 || available <= 0.0) return 0
        return (available / step).toInt() + 1
    }
}
