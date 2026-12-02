package com.eva.transcribe_native

import android.util.Log
import com.eva.transcribe_native.vad.AndroidVADResult
import com.eva.transcribe_native.vad.AndroidVadSegment
import com.eva.transcribe_native.vad.JniVadSegment
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.time.DurationUnit
import kotlin.time.toDuration
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

@OptIn(ExperimentalAtomicApi::class)
class NativeVAD : AutoCloseable {

    private val _nativeHandle = AtomicLong(0L)
    private val _isInitialized = AtomicBoolean(false)
    private val _sampleRate = AtomicInt(0)
    private val lock = Any()

    private val _segmentChannel = Channel<AndroidVadSegment>(capacity = 16)
    val segments: Flow<AndroidVadSegment> = _segmentChannel.receiveAsFlow()

    private val _audioByteBuffer: ByteBuffer = ByteBuffer
        .allocateDirect(MAX_CHUNK_SAMPLES * Float.SIZE_BYTES)
        .order(ByteOrder.nativeOrder())

    private val _floatBuffer = _audioByteBuffer.asFloatBuffer()

    val isInitialized: Boolean
        get() = _isInitialized.load()

    fun initialize(
        modelPath: String,
        sampleRate: Int = DEFAULT_SAMPLE_RATE,
        threshold: Float = 0.5f,
        minSilenceSeconds: Float = 0.5f,
        minSpeechSeconds: Float = 0.25f,
        maxSpeechSeconds: Float = 20.0f,
        numThreads: Int = 1,
        bufferSeconds: Float = 30.0f,
    ): Boolean = synchronized(lock) {
        require(sampleRate == 8_000 || sampleRate == 16_000) { "VAD requires 8kHz or 16kHz sample rate." }
        require(modelPath.isNotBlank()) { "Model path cannot be blank." }

        if (_isInitialized.load()) {
            Log.w(TAG, "A NativeVAD instance is already initialized.")
            return@synchronized false
        }

        val handle = createNative(
            modelPath = modelPath,
            sampleRate = sampleRate,
            threshold = threshold,
            minSilenceSeconds = minSilenceSeconds,
            minSpeechSeconds = minSpeechSeconds,
            maxSpeechSeconds = maxSpeechSeconds,
            numThreads = numThreads,
            bufferSeconds = bufferSeconds,
        )

        if (handle <= 0L) {
            Log.e(TAG, "Failed to initialize NativeVAD in the native layer.")
            return@synchronized false
        }

        if (!_isInitialized.compareAndSet(expectedValue = false, newValue = true)) {
            destroyNative(handle)
            throw IllegalStateException("NativeVAD was initialized concurrently on another thread.")
        }
        _sampleRate.store(sampleRate)
        _nativeHandle.store(handle)
        Log.i(TAG, "NativeVAD initialized successfully.")
        true
    }

    fun processFrame(audioFrame: ShortArray): AndroidVADResult = synchronized(lock) {
        if (!_isInitialized.load()) throw IllegalStateException("NativeVAD is not initialized")
        if (audioFrame.isEmpty()) return@synchronized AndroidVADResult(isSpeech = false)

        val handle = _nativeHandle.load()
        check(handle > 0L) { "NATIVE HANDLE IS NOT SET" }

        var isSpeech = false
        var offset = 0
        while (offset < audioFrame.size) {
            val chunkLen = minOf(audioFrame.size - offset, MAX_CHUNK_SAMPLES)
            _floatBuffer.clear()
            for (i in 0 until chunkLen) {
                _floatBuffer.put(audioFrame[offset + i] * FLOAT_MULTIPLIER)
            }
            _floatBuffer.position(0)
            _floatBuffer.limit(chunkLen)
            _audioByteBuffer.position(0)
            _audioByteBuffer.limit(chunkLen * Float.SIZE_BYTES)

            isSpeech = acceptPcmNative(handle, _audioByteBuffer, chunkLen)
            offset += chunkLen
        }

        drainSegments(handle)
        AndroidVADResult(isSpeech = isSpeech)
    }

    fun flushSpeechSegments(): Unit = synchronized(lock) {
        check(_isInitialized.load()) { "NativeVAD is not initialized." }
        val handle = _nativeHandle.load()
        check(handle > 0L) { "NATIVE HANDLE IS NOT SET" }

        flushNative(handle)
        drainSegments(handle)
    }

    fun resetState(): Unit = synchronized(lock) {
        if (!_isInitialized.load()) return@synchronized
        val handle = _nativeHandle.load()
        if (handle <= 0L) return@synchronized

        resetNative(handle)
        while (true) {
            if (!_segmentChannel.tryReceive().isSuccess) break
        }
    }

    override fun close(): Unit = synchronized(lock) {
        if (!_isInitialized.compareAndSet(expectedValue = true, newValue = false)) return@synchronized

        val handle = _nativeHandle.exchange(0L)
        if (handle > 0L) destroyNative(handle)
        _sampleRate.store(0)
        Log.i(TAG, "NativeVAD closed.")
    }

    private fun drainSegments(handle: Long) {
        while (true) {
            val segment = popSpeechSegmentNative(handle) ?: break
            if (segment.samples.isEmpty()) continue

            val sampleRate = _sampleRate.load()
            if (sampleRate <= 0) continue

            val start = (segment.startSample / sampleRate).toDuration(DurationUnit.SECONDS)
            val end = (segment.endSample / sampleRate).toDuration(DurationUnit.SECONDS)
            _segmentChannel.trySend(AndroidVadSegment(start, end, segment.samples))
        }
    }

    private external fun createNative(
        modelPath: String,
        sampleRate: Int,
        threshold: Float,
        minSilenceSeconds: Float,
        minSpeechSeconds: Float,
        maxSpeechSeconds: Float,
        numThreads: Int,
        bufferSeconds: Float,
    ): Long

    private external fun acceptPcmNative(handle: Long, pcm: ByteBuffer, sampleCount: Int): Boolean

    private external fun popSpeechSegmentNative(handle: Long): JniVadSegment?
    private external fun flushNative(handle: Long)
    private external fun resetNative(handle: Long)
    private external fun destroyNative(handle: Long)

    companion object {
        private const val TAG = "NativeVAD"
        private const val FLOAT_MULTIPLIER = 1.0f / 32768.0f
        private const val MAX_CHUNK_SAMPLES = 16_000
        private const val DEFAULT_SAMPLE_RATE = 16_000

        init {
            System.loadLibrary("native_vad")
        }
    }
}
