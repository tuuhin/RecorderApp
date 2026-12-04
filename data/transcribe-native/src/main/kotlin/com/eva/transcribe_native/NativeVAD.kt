package com.eva.transcribe_native

import android.content.Context
import android.util.Log
import com.eva.transcribe_native.exception.TranscriptionHandleException
import com.eva.transcribe_native.vad.AndroidVADResult
import com.eva.transcribe_native.vad.AndroidVadSegment
import com.eva.transcribe_native.vad.JniVadSegment
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.withLock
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
    private val _locks = ReentrantLock()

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
    ): Boolean = _locks.withLock {

        if (sampleRate !in arrayOf(8_000, 16_000))
            throw IllegalArgumentException("VAD requires 8kHz or 16kHz sample rate.")

        if (modelPath.isBlank()) throw IllegalArgumentException("Model path is absent")

        if (_isInitialized.load()) {
            Log.w(TAG, "A NativeVAD instance is already initialized.")
            return@withLock false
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
            return@withLock false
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

    fun initialize(
        context: Context,
        sampleRate: Int = DEFAULT_SAMPLE_RATE,
        threshold: Float = 0.5f,
        minSilenceSeconds: Float = 0.5f,
        minSpeechSeconds: Float = 0.25f,
        maxSpeechSeconds: Float = 20.0f,
        numThreads: Int = 1,
        bufferSeconds: Float = 30.0f,
    ): Boolean {
        val modelFile = resolveBundledModel(context) ?: return false
        return initialize(
            modelPath = modelFile.absolutePath,
            sampleRate = sampleRate,
            threshold = threshold,
            minSilenceSeconds = minSilenceSeconds,
            minSpeechSeconds = minSpeechSeconds,
            maxSpeechSeconds = maxSpeechSeconds,
            numThreads = numThreads,
            bufferSeconds = bufferSeconds,
        )
    }

    private fun resolveBundledModel(context: Context): File? {
        val cachedFile = File(context.cacheDir, VAD_MODEL_FILE)
        if (cachedFile.exists() && cachedFile.length() > 0L) return cachedFile

        return try {
            context.assets.open(VAD_MODEL_FILE).use { input ->
                cachedFile.outputStream().use { output -> input.copyTo(output) }
            }
            cachedFile.takeIf { it.exists() && it.length() > 0L }
        } catch (e: Exception) {
            Log.e(TAG, "FAILED TO RESOLVE THE BUNDLED VAD MODEL", e)
            null
        }
    }

    fun processFrame(audioFrame: ShortArray): AndroidVADResult = withNativeHandle { handle ->
        if (audioFrame.isEmpty()) return@withNativeHandle AndroidVADResult(isSpeech = false)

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

    fun flushSpeechSegments(): Unit = withNativeHandle { handle ->
        flushNative(handle)
        drainSegments(handle)
    }

    fun resetState(): Unit = withNativeHandle { handle ->
        resetNative(handle)
        while (true) {
            if (!_segmentChannel.tryReceive().isSuccess) break
        }
    }

    override fun close(): Unit = _locks.withLock {
        if (!_isInitialized.compareAndSet(expectedValue = true, newValue = false)) return@withLock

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

    private fun <T> withNativeHandle(lambda: (Long) -> T): T = _locks.withLock {
        val handle = _nativeHandle.load().takeIf { it != 0L }
        if (handle == null || !_isInitialized.load()) {
            Log.w(TAG, "VAD INSTANCE WAS NOT CREATED OR WAS ALREADY RELEASED")
            throw TranscriptionHandleException()
        }
        try {
            lambda(handle)
        } catch (e: Exception) {
            Log.e(TAG, "FAILED TO CALL THE NATIVE LAYER", e)
            throw e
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
        private const val VAD_MODEL_FILE = "silero_vad.onnx"

        init {
            System.loadLibrary("native_vad")
        }
    }
}
