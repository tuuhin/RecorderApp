package com.eva.transcribe_offline.data.decoder

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import com.eva.transcribe_offline.domain.decoder.AudioPcmDecoder
import com.eva.transcribe_offline.domain.decoder.PCMChunks
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn

internal class MediaCodecPcmDecoder(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AudioPcmDecoder {

    private val codecList by lazy { MediaCodecList(MediaCodecList.ALL_CODECS) }

    override fun decode(uri: Uri, sampleRate: Int): Flow<PCMChunks> = channelFlow {
        val descriptor = context.contentResolver.openFileDescriptor(uri, "r")
            ?: throw IllegalStateException("Unable to open fd for the given uri")

        descriptor.use { fileDescriptor ->
            val extractor = MediaExtractor()
            var codec: MediaCodec? = null
            try {
                extractor.setDataSource(fileDescriptor.fileDescriptor)
                var trackIndex = -1
                for (i in 0..<extractor.trackCount) {
                    currentCoroutineContext().ensureActive()
                    val track = extractor.getTrackFormat(i)
                    val isAudio = track.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
                    if (!isAudio) continue
                    trackIndex = i
                }
                if (trackIndex == -1) throw IllegalStateException("No audio track found in the given file")

                extractor.selectTrack(trackIndex)
                val trackFormat = extractor.getTrackFormat(trackIndex)
                val durationMs = if (trackFormat.containsKey(MediaFormat.KEY_DURATION))
                    trackFormat.getLong(MediaFormat.KEY_DURATION) / MICROS_PER_MILLI
                else 0L

                val mimeType = trackFormat.getString(MediaFormat.KEY_MIME)
                    ?: throw IllegalStateException("Mime type for the extracted audio cannot be determined")

                val decoder = codecList.findDecoderForFormat(trackFormat)
                    ?.let { name -> MediaCodec.createByCodecName(name) }
                    ?: MediaCodec.createDecoderByType(mimeType)

                codec = decoder

                decoder.configure(trackFormat, null, null, 0)
                decoder.start()

                decodeStream(
                    extractor = extractor,
                    codec = decoder,
                    trackFormat = trackFormat,
                    durationMs = durationMs,
                    targetSampleRate = sampleRate,
                    chunkResult = { chunk -> send(chunk) },
                )
            } finally {
                codec?.stop()
                codec?.release()
                extractor.release()
            }
        }
    }.flowOn(ioDispatcher)

    private suspend fun decodeStream(
        extractor: MediaExtractor,
        codec: MediaCodec,
        trackFormat: MediaFormat,
        durationMs: Long,
        targetSampleRate: Int,
        chunkResult: suspend (PCMChunks) -> Unit,
    ) {
        val bufferInfo = MediaCodec.BufferInfo()
        val chunkSize = (targetSampleRate / 10).coerceAtLeast(1)
        val chunk = ShortArray(chunkSize)
        var chunkCount = 0
        var lastPositionMs = 0L

        var sampleRate = trackFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        var channelCount = if (trackFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT))
            trackFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else 1
        var pcmEncoding = AudioFormat.ENCODING_PCM_16BIT
        var resampler = PCMResampler(sourceRate = sampleRate, targetRate = targetSampleRate)

        var inputDone = false
        var outputDone = false

        suspend fun append(samples: ShortArray) {
            var offset = 0
            while (offset < samples.size) {
                val count = minOf(chunkSize - chunkCount, samples.size - offset)
                samples.copyInto(chunk, destinationOffset = chunkCount, startIndex = offset, endIndex = offset + count)
                chunkCount += count
                offset += count
                if (chunkCount == chunkSize) {
                    val chunk = PCMChunks(samples = chunk.copyOf(), lastPositionMs, durationMs)
                    chunkResult(chunk)
                    chunkCount = 0
                }
            }
        }

        while (!outputDone) {
            if (!inputDone) {
                val inputIndex = codec.dequeueInputBuffer(TIMEOUT_US)
                if (inputIndex >= 0) {
                    val inputBuffer = codec.getInputBuffer(inputIndex) ?: break
                    val sampleSize = extractor.readSampleData(inputBuffer, 0)
                    if (sampleSize < 0) {
                        codec.queueInputBuffer(inputIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        inputDone = true
                    } else {
                        codec.queueInputBuffer(inputIndex, 0, sampleSize, extractor.sampleTime, 0)
                        extractor.advance()
                    }
                }
            }

            when (val outputIndex = codec.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)) {
                MediaCodec.INFO_TRY_AGAIN_LATER, MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED -> Unit

                MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    val outputFormat = codec.outputFormat
                    sampleRate = outputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    channelCount = if (outputFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT))
                        outputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else 1
                    pcmEncoding = if (outputFormat.containsKey(MediaFormat.KEY_PCM_ENCODING))
                        outputFormat.getInteger(MediaFormat.KEY_PCM_ENCODING)
                    else AudioFormat.ENCODING_PCM_16BIT
                    resampler = PCMResampler(sourceRate = sampleRate, targetRate = targetSampleRate)
                }

                else -> if (outputIndex >= 0) {
                    val outputBuffer = codec.getOutputBuffer(outputIndex)
                    if (bufferInfo.size > 0 && outputBuffer != null) {
                        outputBuffer.position(bufferInfo.offset)
                        outputBuffer.limit(bufferInfo.offset + bufferInfo.size)
                        lastPositionMs = bufferInfo.presentationTimeUs / MICROS_PER_MILLI
                        val mono = outputBuffer.toMonoSamples(channelCount, pcmEncoding)
                        append(resampler.process(mono))
                    }

                    val endOfStream = bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                    codec.releaseOutputBuffer(outputIndex, false)
                    if (endOfStream) outputDone = true
                }
            }
        }

        append(resampler.flush())
        if (chunkCount <= 0) return
        val chunks = PCMChunks(
            samples = chunk.copyOf(chunkCount),
            positionMs = lastPositionMs,
            durationMs = durationMs,
        )
        chunkResult(chunks)
    }

    private fun ByteBuffer.toMonoSamples(channelCount: Int, pcmEncoding: Int): ShortArray {
        val channels = channelCount.coerceAtLeast(1)
        order(ByteOrder.LITTLE_ENDIAN)

        return when (pcmEncoding) {
            AudioFormat.ENCODING_PCM_FLOAT -> {
                val floats = asFloatBuffer()
                val frames = floats.remaining() / channels
                ShortArray(frames) {
                    var sum = 0f
                    repeat(channels) { sum += floats.get() }
                    (sum / channels * Short.MAX_VALUE)
                        .roundToInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }
            }

            AudioFormat.ENCODING_DEFAULT, AudioFormat.ENCODING_PCM_16BIT -> {
                val shorts = asShortBuffer()
                val frames = shorts.remaining() / channels
                ShortArray(frames) {
                    var sum = 0
                    repeat(channels) { sum += shorts.get() }
                    (sum / channels).toShort()
                }
            }

            else -> error("Unsupported PCM encoding: $pcmEncoding")
        }
    }

    companion object {
        private const val TIMEOUT_US = 10_000L
        private const val MICROS_PER_MILLI = 1_000L
    }
}
