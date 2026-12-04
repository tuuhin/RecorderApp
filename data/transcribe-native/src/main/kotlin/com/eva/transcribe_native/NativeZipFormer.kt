package com.eva.transcribe_native

import android.util.Log
import com.eva.transcribe_native.exception.TranscriptionHandleException
import com.eva.transcribe_native.models.JniZipFormerSegment
import com.eva.transcribe_native.models.TranscriptionSegments
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.withLock
import kotlin.time.DurationUnit
import kotlin.time.toDuration

@OptIn(ExperimentalAtomicApi::class)
class NativeZipFormer : AutoCloseable {

    private val _nativeHandle = AtomicLong(0L)
    private val _isInitialized = AtomicBoolean(false)
    private val _locks = ReentrantLock()

    private val audioBuffer: ByteBuffer = ByteBuffer
        .allocateDirect(MAX_CHUNK_SAMPLES * Float.SIZE_BYTES)
        .order(ByteOrder.nativeOrder())

    private val _floatBuffer = audioBuffer.asFloatBuffer()

    val isInitialized: Boolean
        get() = _isInitialized.load()

    fun initialize(encoderPath: String, decoderPath: String, joinerPath: String, tokensPath: String): Boolean =
        _locks.withLock {
            if (_isInitialized.load()) {
                Log.w(TAG, "An instance of NativeZipFormer is already running.")
                return@withLock false
            }

            val encoderFile = File(encoderPath)
            val decoderFile = File(decoderPath)
            val joinerFile = File(joinerPath)
            val tokensFile = File(tokensPath)

            require(encoderFile.exists()) { "Encoder file does not exist: $encoderPath" }
            require(decoderFile.exists()) { "Decoder file does not exist: $decoderPath" }
            require(joinerFile.exists()) { "Joiner file does not exist: $joinerPath" }
            require(tokensFile.exists()) { "Tokens file does not exist: $tokensPath" }

            val nativeHandle = initializeNative(encoderPath, decoderPath, joinerPath, tokensPath)

            if (nativeHandle <= 0L) {
                Log.e(TAG, "Failed to initialize NativeZipFormer in native layer.")
                return@withLock false
            }

            if (!_isInitialized.compareAndSet(expectedValue = false, newValue = true)) {
                destroyNative(nativeHandle)
                throw IllegalStateException("NativeZipFormer was initialized concurrently on another thread.")
            }
            _nativeHandle.store(nativeHandle)
            Log.i(TAG, "NativeZipFormer initialized successfully.")
            true
        }

    fun processFrame(audioFrame: ShortArray): TranscriptionSegments? = withNativeHandle { handle ->
        if (audioFrame.isEmpty()) return@withNativeHandle null

        var latestResult: JniZipFormerSegment? = null
        var offset = 0

        while (offset < audioFrame.size) {
            val chunkLen = minOf(audioFrame.size - offset, MAX_CHUNK_SAMPLES)
            _floatBuffer.clear()

            for (i in 0..<chunkLen)
                _floatBuffer.put(audioFrame[offset + i] * FLOAT_MULTIPLIER)

            audioBuffer.position(0)
            audioBuffer.limit(chunkLen * Float.SIZE_BYTES)

            val result = processNativeDirectBuffer(handle, audioBuffer, chunkLen)
            if (result != null) latestResult = result
            offset += chunkLen
        }

        val latest = latestResult ?: return@withNativeHandle null

        TranscriptionSegments(
            segmentId = latest.segmentId,
            segment = latest.segment,
            start = latest.startMs.toDuration(DurationUnit.MILLISECONDS),
            end = latest.endMs.toDuration(DurationUnit.MILLISECONDS),
        )
    }

    fun reset(): TranscriptionSegments? = withNativeHandle { handle ->
        val latestResult = resetNative(handle) ?: return@withNativeHandle null
        TranscriptionSegments(
            segmentId = latestResult.segmentId,
            segment = latestResult.segment,
            start = latestResult.startMs.toDuration(DurationUnit.MILLISECONDS),
            end = latestResult.endMs.toDuration(DurationUnit.MILLISECONDS),
        )
    }

    override fun close(): Unit = _locks.withLock {
        if (_isInitialized.compareAndSet(expectedValue = true, newValue = false)) {
            val handle = _nativeHandle.exchange(0L)
            if (handle > 0L) destroyNative(handle)
            Log.i(TAG, "NATIVE ZIP FORMER CLOSED SUCCESSFULLY")
        } else {
            Log.w(TAG, "UNABLE TO CLOSE ZIP FORMER MAKE SURE IT WAS INITIALIZED")
        }
    }

    private fun <T> withNativeHandle(lambda: (Long) -> T): T = _locks.withLock {
        val handle = _nativeHandle.load().takeIf { it != 0L }
        if (handle == null || !_isInitialized.load()) {
            Log.w(TAG, "ZIP FORMER INSTANCE WAS NOT CREATED OR WAS ALREADY RELEASED")
            throw TranscriptionHandleException()
        }
        try {
            lambda(handle)
        } catch (e: Exception) {
            Log.e(TAG, "FAILED TO CALL THE NATIVE LAYER", e)
            throw e
        }
    }

    private external fun initializeNative(encoder: String, decoder: String, joiner: String, tokenPath: String)
        : Long

    private external fun processNativeDirectBuffer(handle: Long, buffer: ByteBuffer, length: Int)
        : JniZipFormerSegment?

    private external fun destroyNative(handle: Long)
    private external fun resetNative(handle: Long): JniZipFormerSegment?

    companion object {
        private const val TAG = "NATIVE_ZIP_FORMER"

        private const val FLOAT_MULTIPLIER = 1.0f / 32768.0f

        // 10 seconds of 16kHz audio per direct buffer chunk
        private const val MAX_CHUNK_SAMPLES = 16000 * 10

        init {
            System.loadLibrary("native_zipformer")
        }
    }
}
