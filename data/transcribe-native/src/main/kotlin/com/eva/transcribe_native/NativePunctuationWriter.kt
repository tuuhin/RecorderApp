package com.eva.transcribe_native

import android.util.Log
import com.eva.transcribe_native.punctuation.JniTextPunctuationResult
import java.util.Locale
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.ExperimentalAtomicApi

@OptIn(ExperimentalAtomicApi::class)
class NativePunctuationWriter : AutoCloseable {

    private val _nativeHandle = AtomicLong(0L)
    private val _isInitialized = AtomicBoolean(false)
    private val lock = Any()

    val isInitialized: Boolean
        get() = _isInitialized.load()

    @Throws(IllegalArgumentException::class)
    fun initialize(
        modelPath: String,
        vocabPath: String? = null,
        isOnline: Boolean = true,
    ): Boolean = synchronized(lock) {
        require(modelPath.isNotBlank()) { "Model path cannot be blank." }

        if (_isInitialized.load()) {
            Log.w(TAG, "A NativePunctuationWriter instance is already initialized.")
            return@synchronized false
        }

        val handle = initializeNative(modelPath = modelPath, isOnline = isOnline, vocabPath = vocabPath)
        if (handle <= 0L) {
            Log.e(TAG, "Failed to initialize NativePunctuationWriter in the native layer.")
            return@synchronized false
        }

        if (!_isInitialized.compareAndSet(expectedValue = false, newValue = true)) {
            destroyNative(handle)
            throw IllegalStateException(
                "NativePunctuationWriter was initialized concurrently on another thread.",
            )
        }

        _nativeHandle.store(handle)
        Log.i(TAG, "NativePunctuationWriter initialized successfully.")
        true
    }

    /**
     * Adds punctuation to [inputText]. The text is lowercased first because the
     * punctuation model expects lowercase input.
     */
    fun processText(inputText: String): String? = synchronized(lock) {
        if (inputText.isEmpty()) return@synchronized null
        if (!_isInitialized.load()) {
            throw IllegalStateException("NativePunctuationWriter is not initialized")
        }

        val handle = _nativeHandle.load()
        check(handle > 0L) { "NATIVE HANDLE IS NOT SET" }

        val result = processTextNative(handle, inputText.lowercase(Locale.ENGLISH))
            ?: return@synchronized null
        result.text
    }

    override fun close(): Unit = synchronized(lock) {
        if (!_isInitialized.compareAndSet(expectedValue = true, newValue = false)) return@synchronized

        val handle = _nativeHandle.exchange(0L)
        if (handle > 0L) destroyNative(handle)
        Log.i(TAG, "NativePunctuationWriter closed.")
    }

    @Throws(IllegalArgumentException::class)
    private external fun initializeNative(modelPath: String, isOnline: Boolean, vocabPath: String?): Long

    private external fun processTextNative(handle: Long, input: String): JniTextPunctuationResult?

    private external fun destroyNative(handle: Long)

    private companion object {
        private const val TAG = "NativePunctuationWriter"

        init {
            System.loadLibrary("native_punctuations")
        }
    }
}
