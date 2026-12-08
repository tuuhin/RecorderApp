package com.eva.transcribe_core.data.transcription

import android.util.Log
import com.eva.transcribe_core.domain.transcription.TextPunctuator
import com.eva.transcribe_models.domain.exceptions.ModelNotFoundException
import com.eva.transcribe_native.NativePunctuationWriter
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath

@OptIn(ExperimentalAtomicApi::class)
internal class TextPunctuatorImpl(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : TextPunctuator {

    private val punctuator by lazy { NativePunctuationWriter() }
    private val fs = FileSystem.SYSTEM
    private val isSetupSuccess = AtomicBoolean(false)

    override suspend fun initialize(modelPath: String, vocabPath: String?): Boolean =
        withContext(ioDispatcher) {
            runCatching {
                val modelFile = modelPath.toPath()
                if (!fs.exists(modelFile)) throw ModelNotFoundException("Punctuation")

                initializeNative(modelFile, vocabPath?.toPath())
            }.getOrElse { error ->
                if (error is CancellationException) throw error
                Log.e(TAG, "FAILED TO SETUP THE PUNCTUATION PROVIDER", error)
                false
            }
        }

    override suspend fun initializeFromDirectory(directory: String): Boolean =
        withContext(ioDispatcher) {
            runCatching {
                val directoryPath = directory.toPath()
                if (!fs.exists(directoryPath)) throw ModelNotFoundException("Punctuation")

                val files = fs.listRecursively(directoryPath)
                    .filter { fs.metadataOrNull(it)?.isRegularFile == true }
                    .toList()

                // prefer the quantized model when more than one is present
                val modelFile = files
                    .filter { it.name.endsWith(".onnx", ignoreCase = true) }
                    .minByOrNull { if (it.name.contains("int8", ignoreCase = true)) 0 else 1 }
                    ?: throw ModelNotFoundException("Punctuation")

                val vocabFile = files
                    .firstOrNull { it.name.endsWith(".vocab", ignoreCase = true) }
                    ?: throw ModelNotFoundException("Punctuation Vocab")

                initializeNative(modelFile, vocabFile)
            }.getOrElse { error ->
                if (error is CancellationException) throw error
                Log.e(TAG, "FAILED TO SETUP THE PUNCTUATION PROVIDER", error)
                false
            }
        }

    override suspend fun punctuate(text: String): String? {
        return try {
            withContext(ioDispatcher) { punctuator.processText(text) }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.w(TAG, "FAILED TO ADD PUNCTUATIONS TO THE TEXT", e)
            null
        }
    }

    override fun close() {
        if (isSetupSuccess.load()) {
            punctuator.close()
            Log.d(TAG, "PUNCTUATION MODEL CLOSED")
            isSetupSuccess.compareAndSet(expectedValue = true, false)
        }
    }

    private fun initializeNative(modelFile: Path, vocabFile: Path?): Boolean {
        val isSetupDone = punctuator.initialize(modelFile.toString(), vocabFile?.toString())
        isSetupSuccess.compareAndSet(false, isSetupDone)
        return isSetupDone
    }

    companion object {
        private const val TAG = "TextPunctuator"
    }
}
