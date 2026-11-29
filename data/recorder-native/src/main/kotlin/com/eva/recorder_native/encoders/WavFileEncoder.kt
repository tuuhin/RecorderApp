package com.eva.recorder_native.encoders

import android.os.ParcelFileDescriptor
import com.eva.recorder_native.exception.InvalidHandleResultException
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.fetchAndUpdate
import kotlin.concurrent.withLock

@OptIn(ExperimentalAtomicApi::class)
class WavFileEncoder : AutoCloseable {

    private val _nativeHandle = AtomicLong(0L)
    private val _isFinalized = AtomicBoolean(false)
    private val _lock = ReentrantLock()
    private var _outputFile: File? = null

    private var _pcmBuffer: ByteBuffer? = null

    fun open(file: File, sampleRate: Int, channels: Int) = _lock.withLock {
        if (_nativeHandle.load() != 0L)
            throw IllegalStateException("WAV encoder must be closed before it can be opened again")
        if (sampleRate <= 0) throw IllegalArgumentException("Sample rate must be positive")
        if (channels <= 0) throw IllegalArgumentException("Channel count must be positive")

        val fdMode = ParcelFileDescriptor.MODE_READ_WRITE or ParcelFileDescriptor.MODE_CREATE or
            ParcelFileDescriptor.MODE_TRUNCATE

        ParcelFileDescriptor.open(file, fdMode).use { descriptor ->
            val created = nativeOpen(descriptor.fd, sampleRate, channels)
            if (created == 0L) throw IllegalStateException("Unable to open native WAV encoder")

            if (!_nativeHandle.compareAndSet(expectedValue = 0L, newValue = created)) {
                nativeClose(created)
                throw IllegalStateException("WAV encoder must be closed before it can be opened again")
            }

            _outputFile = file
            _isFinalized.store(false)
        }
    }

    fun write(samples: ShortArray, offset: Int = 0, length: Int = samples.size - offset) =
        _lock.withLock {
            if (offset < 0 || length < 0 || offset > samples.size - length)
                throw IllegalArgumentException("PCM sample range is invalid")
            if (length == 0) return@withLock
            if (length > Int.MAX_VALUE / 2)
                throw IllegalArgumentException("PCM sample length is too large")

            withNativeHandle { handle ->
                val buffer = stagingBufferFor(length)
                val shorts = buffer.asShortBuffer()
                shorts.clear()
                shorts.put(samples, offset, length)
                nativeWrite(handle, buffer, length)
            }
        }

    fun finish() = _lock.withLock {
        withNativeHandle(::nativeFinish)
        _isFinalized.store(true)
    }

    fun abort() = _lock.withLock {
        withNativeHandle(::nativeAbort)

        val outputFile = _outputFile
        if (!_isFinalized.load() && outputFile != null) {
            if (!(outputFile.delete() || !outputFile.exists()))
                throw RuntimeException("Failed to delete aborted WAV output file")
        }
    }

    override fun close() = _lock.withLock {
        val handle = _nativeHandle.fetchAndUpdate { 0L }
        if (handle != 0L) {
            nativeClose(handle)
            if (!_isFinalized.load()) _outputFile?.delete()
        }
        _outputFile = null
    }

    /** Returns the staging buffer for [length] samples, growing the direct buffer if needed. */
    private fun stagingBufferFor(length: Int): ByteBuffer {
        val requiredBytes = length * 2
        var buffer = _pcmBuffer
        if (buffer == null || buffer.capacity() < requiredBytes) {
            buffer = ByteBuffer.allocateDirect(requiredBytes).order(ByteOrder.nativeOrder())
            _pcmBuffer = buffer
        }
        return buffer
    }

    private inline fun <T> withNativeHandle(block: (Long) -> T): T {
        val handle = _nativeHandle.load()
        if (handle == 0L) throw InvalidHandleResultException()
        return block(handle)
    }

    private external fun nativeOpen(fd: Int, sampleRate: Int, channels: Int): Long
    private external fun nativeWrite(handle: Long, samples: ByteBuffer, length: Int)
    private external fun nativeFinish(handle: Long)
    private external fun nativeAbort(handle: Long)
    private external fun nativeClose(handle: Long)

    companion object {

        init {
            System.loadLibrary("wav_recorder")
        }
    }
}
