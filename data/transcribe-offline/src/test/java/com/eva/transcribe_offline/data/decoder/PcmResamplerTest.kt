package com.eva.transcribe_offline.data.decoder

import assertk.assertThat
import assertk.assertions.isBetween
import assertk.assertions.isEqualTo
import assertk.assertions.isTrue
import kotlin.test.Test

class PcmResamplerTest {

    @Test
    fun `passthrough returns input when rates are equal`() {
        val resampler = PCMResampler(sourceRate = 16_000, targetRate = 16_000)
        val input = shortArrayOf(1, 2, 3, 4, 5)

        val output = resampler.process(input)

        assertThat(input).isEqualTo(output)
        assertThat(resampler.flush().size).isEqualTo(0)
    }

    @Test
    fun `downsampling 48k to 16k has expected length and content`() {
        val resampler = PCMResampler(sourceRate = 48_000, targetRate = 16_000)
        // 100 ms of a constant signal at 48 kHz
        val input = ShortArray(4_800) { 1_000 }

        val output = resampler.process(input)

        assertThat(output.size).isBetween(1599, 1601)
        assertThat(output.all { it.toInt() in 999..1001 }).isTrue()
    }

    @Test
    fun `chunked input produces same output as one shot`() {
        val input = ShortArray(10_000) { index -> (index * 7 % 1_000).toShort() }

        val oneShotResampler = PCMResampler(sourceRate = 48_000, targetRate = 16_000)
        val oneShot = oneShotResampler.process(input) + oneShotResampler.flush()

        val chunkedResampler = PCMResampler(sourceRate = 48_000, targetRate = 16_000)
        val chunked = buildList {
            var offset = 0
            var chunkSize = 1
            while (offset < input.size) {
                val end = minOf(offset + chunkSize, input.size)
                addAll(chunkedResampler.process(input.copyOfRange(offset, end)).toList())
                offset = end
                chunkSize = chunkSize % 97 + 1
            }
            addAll(chunkedResampler.flush().toList())
        }.toShortArray()

        assertThat(oneShot).isEqualTo(chunked)
    }
}
