@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.eva.editor.data.transformer

import android.util.Log
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import com.eva.recorder_native.encoders.WavFileEncoder
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.ExperimentalAtomicApi

/**
 * A passthrough [AudioProcessor] that taps the transformation pipeline's 16-bit PCM stream
 * and encodes it into a WAV file with the recorder module's native [WavFileEncoder].
 */
@OptIn(ExperimentalAtomicApi::class)
internal class WavEncodeAudioProcessor(
    private val outputFile: File,
    private val encoder: WavFileEncoder = WavFileEncoder(),
) : BaseAudioProcessor() {

    @Volatile
    private var configuredFormat: AudioFormat? = null

    private val _hasStreamEnded = AtomicBoolean(false)

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) throw UnhandledAudioFormatException(inputAudioFormat)

        val currentFormat = configuredFormat
        if (currentFormat != null) {
            if (currentFormat != inputAudioFormat) throw UnhandledAudioFormatException(inputAudioFormat)
            _hasStreamEnded.store(false)
            return inputAudioFormat
        }

        encoder.open(outputFile, inputAudioFormat.sampleRate, inputAudioFormat.channelCount)
        configuredFormat = inputAudioFormat

        Log.d(TAG, "CONFIGURED AUDIO-PROCESSOR WITH $inputAudioFormat")
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val frameBytes = inputAudioFormat.bytesPerFrame
        val usableBytes = (inputBuffer.remaining() / frameBytes) * frameBytes

        if (usableBytes > 0) {
            val shorts = ShortArray(usableBytes / 2)
            inputBuffer.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts, 0, shorts.size)
            encoder.write(shorts)

            val limit = inputBuffer.limit()
            inputBuffer.limit(inputBuffer.position() + usableBytes)
            replaceOutputBuffer(usableBytes).put(inputBuffer).flip()
            inputBuffer.limit(limit)
        }
        inputBuffer.position(inputBuffer.limit())
    }

    override fun onQueueEndOfStream() {
        if (!_hasStreamEnded.compareAndSet(expectedValue = false, newValue = true))
            Log.w(TAG, "FAILED TO MARK END OF STREAM")
    }

    override fun onReset() {
        if (configuredFormat == null) return
        if (_hasStreamEnded.load()) {
            encoder.finish()
            encoder.close()
        } else {
            encoder.close()
            outputFile.delete()
        }
        configuredFormat = null
        _hasStreamEnded.store(false)
    }

    companion object {
        private const val TAG = "WavEncodeAudioProcessor"
    }
}
