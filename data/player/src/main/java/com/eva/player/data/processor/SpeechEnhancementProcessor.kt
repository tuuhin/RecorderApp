@file:androidx.media3.common.util.UnstableApi

package com.eva.player.data.processor

import android.util.Log
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import com.eva.datastore.domain.enums.EnhancementPreset
import com.eva.datastore.domain.models.SpeechEnhancementSettings
import com.eva.datastore.domain.repository.SpeechEnhancementSettingsRepo
import com.eva.speech_enhancements.ClearSpeechEnhancer
import com.eva.speech_enhancements.models.EnhanceOptions
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.plusAssign
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.runBlocking

@OptIn(ExperimentalAtomicApi::class)
internal class SpeechEnhancementProcessor(
    private val speechEnhancer: ClearSpeechEnhancer,
    private val enhancementSettings: SpeechEnhancementSettingsRepo,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : BaseAudioProcessor() {

    @Volatile
    private var preparedSampleRate = 0

    private val isPrepared = AtomicBoolean(false)
    private val prepareAttempts = AtomicInt(0)
    private val wasEnabledOnLastChunk = AtomicBoolean(false)

    private val _scope = CoroutineScope(ioDispatcher + SupervisorJob())

    val currentSettings by lazy {
        enhancementSettings.settingsFlow.stateIn(
            scope = _scope,
            started = SharingStarted.Eagerly,
            initialValue = SpeechEnhancementSettings(),
        )
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {

        val supported = inputAudioFormat.sampleRate in MIN_STREAM_RATE..MAX_STREAM_RATE &&
            inputAudioFormat.channelCount == 1 &&
            (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT || inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT)

        if (!supported) {
            Log.w(TAG, "SPEECH ENHANCEMENT INACTIVE FOR FORMAT $inputAudioFormat")
            return AudioProcessor.AudioFormat.NOT_SET
        }

        // the processor stays active even when disabled, so the runtime toggle can kick in
        // check if settings is turned on or not
        if (currentSettings.value.isEnabled) ensurePrepared(inputAudioFormat.sampleRate)

        val resampled = inputAudioFormat.sampleRate != MODEL_SAMPLE_RATE
        Log.i(
            TAG,
            if (resampled) "SPEECH ENHANCEMENT ACTIVE FOR FORMAT $inputAudioFormat " +
                "(RESAMPLING ${inputAudioFormat.sampleRate} -> $MODEL_SAMPLE_RATE)"
            else "SPEECH ENHANCEMENT ACTIVE FOR FORMAT $inputAudioFormat",
        )
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!isActive) {
            Log.w(TAG, "INPUT PROCESSOR IS NOT READY")
            // the input buffer is not active
            inputBuffer.position(inputBuffer.limit())
            return
        }

        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return

        val runtime = currentSettings.value

        // a toggle re-allows a new set of prepare attempts, e.g. after the model was downloaded
        if (runtime.isEnabled != wasEnabledOnLastChunk.load()) {
            wasEnabledOnLastChunk.store(runtime.isEnabled)
            prepareAttempts.store(0)
        }

        if (!runtime.isEnabled || !ensurePrepared(inputAudioFormat.sampleRate)) {
            writePassthrough(inputBuffer)
            return
        }

        // Decode straight from the processor buffer: this avoids an intermediate bytearray for
        // every clip of incoming buffer
        val mono = inputBuffer.decodeToMono(inputAudioFormat.encoding, inputAudioFormat.channelCount)
        // The processor owns the input buffer; mark it fully consumed.
        inputBuffer.position(inputBuffer.limit())

        if (mono.isEmpty()) return

        val preset = EnhancementPreset.fromId(runtime.presetId)
            .toEnhanceOptions(runtime.customStrength, runtime.customAdaptive)
        val enhancedResults = try {
            runBlocking {
                speechEnhancer.process(mono, preset)
            }
        } catch (e: Exception) {
            // on failure keep the (downmixed) input so playback carries on without gaps
            Log.e(TAG, "SPEECH ENHANCEMENT PROCESS FAILED, PASSTHROUGH THIS CHUNK FALLBACK ORIGINAL", e)
            mono
        }

        writeOutput(enhancedResults)
    }


    override fun onQueueEndOfStream() {
        if (!isActive) {
            Log.w(TAG, "BUFFER IS NOT TO WORK WITH")
            return
        }
        // nothing to finish when enhancement never touched this stream
        val runtime = currentSettings.value
        if (!runtime.isEnabled || !speechEnhancer.isReady) return
        val preset = EnhancementPreset.fromId(runtime.presetId)
            .toEnhanceOptions(runtime.customStrength, runtime.customAdaptive)
        try {
            val results = runBlocking { speechEnhancer.finish(preset) }
            writeOutput(results)
        } catch (e: Exception) {
            Log.e(TAG, "SPEECH ENHANCEMENT FINISH FAILED", e)
        }
    }

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        prepareAttempts.store(0)
        if (!speechEnhancer.isReady) return

        try {
            // a flush restarts the stream (seek or reconfigure): drop all enhancer state
            runBlocking { speechEnhancer.reset() }
        } catch (e: Exception) {
            Log.e(TAG, "SPEECH ENHANCEMENT RESET ON FLUSH FAILED", e)
        }
    }

    override fun onReset() {
        prepareAttempts.store(0)
        preparedSampleRate = 0
        if (!speechEnhancer.isReady) return
        try {
            runBlocking { speechEnhancer.reset() }
            // close the stream
            speechEnhancer.close()
        } catch (e: Exception) {
            Log.e(TAG, "SPEECH ENHANCEMENT RESET ON FLUSH FAILED", e)
        } finally {
            isPrepared.compareAndSet(expectedValue = true, newValue = false)
        }
    }

    /**
     * Prepares the enhancer lazily so that toggling it mid-stream does not require the player
     * to be re-configured.
     */
    private fun ensurePrepared(sampleRate: Int): Boolean {
        if (isPrepared.load() && preparedSampleRate == sampleRate) return true
        if (prepareAttempts.load() >= MAX_PREPARE_ATTEMPTS) return false
        prepareAttempts.plusAssign(1)

        return try {
            runBlocking { speechEnhancer.prepare(sampleRate) }
            Log.i(TAG, "SPEECH ENHANCER PREPARED FOR $sampleRate Hz")
            preparedSampleRate = sampleRate
            isPrepared.store(true)
            true
        } catch (e: Exception) {
            Log.e(TAG, "FAILED TO PREPARE THE SPEECH ENHANCER, FALLING BACK TO PASSTHROUGH", e)
            false
        }
    }

    private fun writePassthrough(inputBuffer: ByteBuffer) {
        val outputBuffer = replaceOutputBuffer(inputBuffer.remaining())
            .order(ByteOrder.nativeOrder())

        outputBuffer.put(inputBuffer)
        outputBuffer.flip()
    }

    private fun writeOutput(samples: FloatArray) {
        if (samples.isEmpty()) return

        val channels = inputAudioFormat.channelCount
        val bytesPerSample = when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT -> 2
            C.ENCODING_PCM_FLOAT -> 4
            else -> return
        }
        if (channels <= 0) return

        // replace the audio buffer with the new size
        val outputBuffer = replaceOutputBuffer(samples.size * channels * bytesPerSample)
            .order(ByteOrder.nativeOrder())

        // update the output buffer based on the pcm encoding
        when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT -> samples.forEach { sample ->
                val pcm = (sample.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                repeat(channels) { outputBuffer.putShort(pcm) }
            }

            C.ENCODING_PCM_FLOAT -> samples.forEach { sample ->
                repeat(channels) { outputBuffer.putFloat(sample) }
            }

            else -> Log.w(TAG, "INVALID AUDIO ENCODING TO WORK WITH")
        }
        outputBuffer.flip()
    }

    private fun ByteBuffer.decodeToMono(encoding: Int, channels: Int): FloatArray {
        if (channels <= 0) return FloatArray(0)

        val buffer = duplicate().order(ByteOrder.nativeOrder())

        return when (encoding) {
            C.ENCODING_PCM_16BIT -> {
                val samples = buffer.asShortBuffer()
                val frames = samples.remaining() / channels
                FloatArray(frames) { frame ->
                    var sum = 0f
                    for (channel in 0 until channels) {
                        sum += samples.get(frame * channels + channel) / 32768f
                    }
                    sum / channels
                }
            }

            C.ENCODING_PCM_FLOAT -> {
                val samples = buffer.asFloatBuffer()
                val frames = samples.remaining() / channels
                FloatArray(frames) { frame ->
                    var sum = 0f
                    for (channel in 0 until channels) {
                        sum += samples.get(frame * channels + channel)
                    }
                    sum / channels
                }
            }

            else -> FloatArray(0)
        }
    }

    private fun EnhancementPreset.toEnhanceOptions(
        customStrength: Float,
        customAdaptive: Boolean,
    ): EnhanceOptions = when (this) {
        EnhancementPreset.QUIET_ROOM -> EnhanceOptions.QuietRoom
        EnhancementPreset.OPEN_OFFICE -> EnhanceOptions.OpenOffice
        EnhancementPreset.STREET -> EnhanceOptions.Street
        EnhancementPreset.PODCAST -> EnhanceOptions.Podcast
        EnhancementPreset.CAFE -> EnhanceOptions.Cafe
        EnhancementPreset.VOICE_CALL -> EnhanceOptions.VoiceCall
        EnhancementPreset.CUSTOM -> EnhanceOptions.Custom(
            blending = EnhanceOptions.Blending(
                strength = customStrength.coerceIn(0f, 1f),
                adaptive = customAdaptive,
            ),
        )
    }

    private companion object {
        const val MODEL_SAMPLE_RATE = 48_000
        const val MIN_STREAM_RATE = 8_000
        const val MAX_STREAM_RATE = 96_000
        const val MAX_PREPARE_ATTEMPTS = 3

        private const val TAG = "SPEECH_ENHANCEMENT_PROCESSOR"
    }
}
