package com.eva.transcribe_offline.data

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.eva.transcribe_offline.data.exports.TranscriptionExportFormatter
import com.eva.transcribe_offline.domain.models.TranscriptionBlockModel
import com.eva.transcribe_offline.domain.models.TranscriptionExportFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class TranscriptionExportFormatterTest {

    @Test
    fun `formats srt with numbered cues and comma milliseconds`() = runTest {
        val result = TranscriptionExportFormatter.format(blocks, TranscriptionExportFormat.SRT)
        advanceUntilIdle()

        assertThat(result).isEqualTo(
            """
            |1
            |00:00:02,000 --> 00:00:05,000
            |Hello
            |
            |2
            |00:01:02,345 --> 00:01:04,500
            |World
            |
            |
            """.trimMargin(),
        )
    }

    @Test
    fun `formats vtt with header and dot milliseconds`() = runTest {
        val result = TranscriptionExportFormatter.format(blocks, TranscriptionExportFormat.VTT)
        advanceUntilIdle()

        assertThat(result).isEqualTo(
            """
            |WEBVTT
            |
            |00:00:02.000 --> 00:00:05.000
            |Hello
            |
            |00:01:02.345 --> 00:01:04.500
            |World
            |
            |
            """.trimMargin(),
        )
    }

    @Test
    fun `formats enhanced lrc with start and end tags`() = runTest {
        val result = TranscriptionExportFormatter.format(blocks, TranscriptionExportFormat.LRC)
        advanceUntilIdle()

        assertThat(result).isEqualTo(
            """
            |[00:02.00]<00:05.00>Hello
            |[01:02.34]<01:04.50>World
            |""".trimMargin(),
        )
    }

    @Test
    fun `skips blank blocks`() = runTest {
        val result = TranscriptionExportFormatter.format(
            blocks + TranscriptionBlockModel(text = "   ", start = 6.seconds, end = 7.500.seconds),
            TranscriptionExportFormat.LRC,
        )
        advanceUntilIdle()

        assertThat(result).isEqualTo(
            """
            |[00:02.00]<00:05.00>Hello
            |[01:02.34]<01:04.50>World
            |""".trimMargin(),
        )
    }

    @Test
    fun `parallel srt formatting keeps numbering and order`() = runTest {
        val manyBlocks = List(LARGER_BLOCKS) { idx ->
            TranscriptionBlockModel(
                id = idx.toLong(),
                text = "Line $idx",
                start = (idx * 2).seconds,
                end = (idx * 2 + 1).seconds,
            )
        }

        val result = TranscriptionExportFormatter.format(manyBlocks, TranscriptionExportFormat.SRT)
        advanceUntilIdle()

        val lastIndex = manyBlocks.lastIndex
        assertEquals(manyBlocks.size, Regex(" --> ").findAll(result).count())
        assertTrue(result.startsWith("1\n00:00:00,000 --> 00:00:01,000\nLine 0\n\n2\n"))
        assertTrue(
            result.endsWith(
                "${lastIndex + 1}\n" +
                    "${srtTimeCode(lastIndex * 2)} --> ${srtTimeCode(lastIndex * 2 + 1)}\n" +
                    "Line $lastIndex\n\n",
            ),
        )
    }

    @Test
    fun `parallel vtt formatting emits header once`() = runTest {
        val manyBlocks = List(LARGER_BLOCKS) { index ->
            TranscriptionBlockModel(
                id = index.toLong(),
                text = "Line $index",
                start = (index * 2).seconds,
                end = (index * 2 + 1).seconds,
            )
        }

        val result = TranscriptionExportFormatter.format(manyBlocks, TranscriptionExportFormat.VTT)
        advanceUntilIdle()

        val lastIndex = manyBlocks.lastIndex
        assertEquals(1, Regex("WEBVTT").findAll(result).count())
        assertTrue(result.startsWith("WEBVTT\n\n00:00:00.000 --> 00:00:01.000\nLine 0\n\n"))
        assertTrue(
            result.endsWith(
                "${vttTimeCode(lastIndex * 2)} --> ${vttTimeCode(lastIndex * 2 + 1)}\n" +
                    "Line $lastIndex\n\n",
            ),
        )
    }

    private fun srtTimeCode(totalSeconds: Int): String = timeCode(totalSeconds, separator = ",")

    private fun vttTimeCode(totalSeconds: Int): String = timeCode(totalSeconds, separator = ".")

    private fun timeCode(totalSeconds: Int, separator: String): String {
        val hours = totalSeconds / 3_600
        val minutes = (totalSeconds / 60) % 60
        val seconds = totalSeconds % 60
        return "${hours.twoDigits()}:${minutes.twoDigits()}:${seconds.twoDigits()}${separator}000"
    }

    private fun Int.twoDigits(): String = toString().padStart(2, '0')

    companion object {

        private const val LARGER_BLOCKS = 10_000

        private val blocks = listOf(
            TranscriptionBlockModel(id = 1L, text = "Hello", start = 2.seconds, end = 5.seconds),
            TranscriptionBlockModel(
                id = 2L,
                text = "World",
                start = 1.minutes + 2.seconds + 345.milliseconds,
                end = 1.minutes + 4.seconds + 500.milliseconds,
            ),
        )
    }
}
