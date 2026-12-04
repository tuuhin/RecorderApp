package com.eva.transcribe_native

import android.util.Log
import com.eva.transcribe_native.exception.TranscriptionHandleException
import com.eva.transcribe_native.punctuation.JniTextPunctuationResult
import java.util.Locale
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.withLock

@OptIn(ExperimentalAtomicApi::class)
class NativePunctuationWriter : AutoCloseable {

    private val _nativeHandle = AtomicLong(0L)
    private val _isInitialized = AtomicBoolean(false)
    private val _locks = ReentrantLock()

    val isInitialized: Boolean
        get() = _isInitialized.load()

    fun initialize(modelPath: String, vocabPath: String? = null, isOnline: Boolean = true): Boolean = _locks.withLock {
        if (modelPath.isBlank()) throw IllegalArgumentException("Model path cannot be blank")

        if (_isInitialized.load()) {
            Log.w(TAG, "A NativePunctuationWriter instance is already initialized.")
            return@withLock false
        }

        val handle = initializeNative(modelPath = modelPath, isOnline = isOnline, vocabPath = vocabPath)
        if (handle <= 0L) {
            Log.e(TAG, "Failed to initialize NativePunctuationWriter in the native layer.")
            return@withLock false
        }

        if (!_isInitialized.compareAndSet(expectedValue = false, newValue = true)) {
            destroyNative(handle)
            throw IllegalStateException("NativePunctuationWriter was initialized concurrently on another thread.")
        }

        _nativeHandle.store(handle)
        Log.i(TAG, "NativePunctuationWriter initialized successfully.")
        true
    }

    /**
     * Adds punctuation to [inputText]. The text is lowercased first because the
     * punctuation model expects lowercase input.
     */
    fun processText(inputText: String): String? {
        if (inputText.isEmpty()) return null
        return withNativeHandle { handle ->
            processTextNative(handle, inputText.lowercase(Locale.ENGLISH))?.text
        }
    }

    override fun close(): Unit = _locks.withLock {
        if (!_isInitialized.compareAndSet(expectedValue = true, newValue = false)) return@withLock
        val handle = _nativeHandle.exchange(0L)
        if (handle > 0L) destroyNative(handle)
        Log.i(TAG, "NativePunctuationWriter closed.")
    }

    private fun <T> withNativeHandle(lambda: (Long) -> T): T = _locks.withLock {
        val handle = _nativeHandle.load().takeIf { it != 0L }
        if (handle == null || !_isInitialized.load()) {
            Log.w(TAG, "PUNCTUATION INSTANCE WAS NOT CREATED OR WAS ALREADY RELEASED")
            throw TranscriptionHandleException()
        }
        try {
            lambda(handle)
        } catch (e: Exception) {
            Log.e(TAG, "FAILED TO CALL THE NATIVE LAYER", e)
            throw e
        }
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
