package com.eva.transcribe_offline.data.exports

import com.eva.transcribe_offline.domain.models.TranscriptionBlockModel
import com.eva.transcribe_offline.domain.models.TranscriptionExportFormat
import kotlin.time.Duration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

internal object TranscriptionExportFormatter {

    suspend fun format(
        blocks: List<TranscriptionBlockModel>,
        format: TranscriptionExportFormat,
    ): String {
        val usableBlocks = blocks.filter { it.text.isNotBlank() }
        if (usableBlocks.isEmpty()) return ""

        return if (usableBlocks.size <= PARALLEL_BLOCK_THRESHOLD) formatSequential(usableBlocks, format)
        else formatParallel(usableBlocks, format)
    }

    private fun formatSequential(
        blocks: List<TranscriptionBlockModel>,
        format: TranscriptionExportFormat,
    ): String {
        val out = StringBuilder(estimateCapacity(blocks, format, blocks.indices))
        appendFormat(out, blocks, format, blocks.indices)
        return out.toString()
    }

    private suspend fun formatParallel(
        blocks: List<TranscriptionBlockModel>,
        format: TranscriptionExportFormat,
    ): String = coroutineScope {
        val chunkCount = (blocks.size + CHUNK_SIZE - 1) / CHUNK_SIZE
        val chunks = List(chunkCount) { chunkIndex ->
            val from = chunkIndex * CHUNK_SIZE
            val to = minOf(from + CHUNK_SIZE, blocks.size)
            async(Dispatchers.Default) {
                val out = StringBuilder(estimateCapacity(blocks, format, from until to))
                appendFormat(out, blocks, format, from until to)
                out.toString()
            }
        }
        val parts = chunks.awaitAll()
        parts.joinToString(separator = "")
    }

    private fun appendFormat(
        out: StringBuilder,
        blocks: List<TranscriptionBlockModel>,
        format: TranscriptionExportFormat,
        range: IntRange,
    ) {
        when (format) {
            TranscriptionExportFormat.SRT -> {
                for (index in range) {
                    val block = blocks[index]
                    out.append(index + 1)
                    out.append('\n')
                    out.appendTimeCode(block.start, separator = ',')
                    out.append(" --> ")
                    out.appendTimeCode(block.end, separator = ',')
                    out.append('\n')
                    out.append(block.text.trim())
                    out.append("\n\n")
                }
            }

            TranscriptionExportFormat.VTT -> {
                if (range.first == 0) out.append("WEBVTT\n\n")
                for (index in range) {
                    val block = blocks[index]
                    out.appendTimeCode(block.start, separator = '.')
                    out.append(" --> ")
                    out.appendTimeCode(block.end, separator = '.')
                    out.append('\n')
                    out.append(block.text.trim())
                    out.append("\n\n")
                }
            }

            TranscriptionExportFormat.LRC -> {
                for (index in range) {
                    val block = blocks[index]
                    out.append('[')
                    out.appendLrcTimestamp(block.start)
                    out.append("]<")
                    out.appendLrcTimestamp(block.end)
                    out.append('>')
                    out.append(block.text.trim())
                    out.append('\n')
                }
            }
        }
    }

    private fun StringBuilder.appendTimeCode(duration: Duration, separator: Char) {
        val totalMs = duration.inWholeMilliseconds.coerceAtLeast(0L)
        val hours = totalMs / 3_600_000L
        val minutes = (totalMs / 60_000L) % 60L
        val seconds = (totalMs / 1_000L) % 60L
        val millis = totalMs % 1_000L

        appendMinTwoDigits(hours)
        append(':')
        appendMinTwoDigits(minutes)
        append(':')
        appendMinTwoDigits(seconds)
        append(separator)
        appendMinThreeDigits(millis)
    }

    private fun StringBuilder.appendLrcTimestamp(duration: Duration) {
        val totalMs = duration.inWholeMilliseconds.coerceAtLeast(0L)
        val totalMinutes = totalMs / 60_000L
        val seconds = (totalMs / 1_000L) % 60L
        val centiseconds = (totalMs % 1_000L) / 10L

        appendMinTwoDigits(totalMinutes)
        append(':')
        appendMinTwoDigits(seconds)
        append('.')
        appendMinTwoDigits(centiseconds)
    }

    private fun StringBuilder.appendMinTwoDigits(value: Long) {
        if (value < 10L) append('0')
        append(value)
    }

    private fun StringBuilder.appendMinThreeDigits(value: Long) {
        if (value < 100L) append('0')
        if (value < 10L) append('0')
        append(value)
    }

    private fun estimateCapacity(
        blocks: List<TranscriptionBlockModel>,
        format: TranscriptionExportFormat,
        range: IntRange,
    ): Int {
        var capacity = when (format) {
            TranscriptionExportFormat.SRT -> 0
            TranscriptionExportFormat.VTT -> if (range.first == 0) 8 else 0
            TranscriptionExportFormat.LRC -> 0
        }
        val perBlockOverhead = when (format) {
            TranscriptionExportFormat.SRT -> 52
            TranscriptionExportFormat.VTT -> 38
            TranscriptionExportFormat.LRC -> 26
        }
        for (index in range)
            capacity += blocks[index].text.length + perBlockOverhead

        return capacity.coerceAtLeast(16)
    }

    private const val PARALLEL_BLOCK_THRESHOLD = 1_024
    private const val CHUNK_SIZE = 256
}
