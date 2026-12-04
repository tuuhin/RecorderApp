package com.eva.transcribe_core.data.transcription

import android.util.Log
import com.eva.transcribe_core.domain.models.TranscriptionEngineOutput
import com.eva.transcribe_core.domain.transcription.TranscriptionEngine
import com.eva.transcribe_native.NativeZipFormer
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path

private const val TAG = "NATIVE_ZIP_FORMER_ENGINE"

@OptIn(ExperimentalAtomicApi::class)
internal class ZipFormerTranscriptionEngineImpl(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : TranscriptionEngine {

    private val _instance by lazy { NativeZipFormer() }
    private val _isSetupDone = AtomicBoolean(false)

    private val _segmentId = AtomicLong(1L)
    private val _activeSegmentBuilder = StringBuilder()

    private val fs = FileSystem.SYSTEM

    override suspend fun warmUp(modelDirectory: Path): Result<Unit> = runCatching {
        if (_isSetupDone.load()) {
            Log.w(TAG, "WARMUP IS ALREADY COMPLETED")
            throw IllegalStateException("Invalid state warmup was already completed")
        }
        val success = withContext(ioDispatcher) {
            // model file/folder itself is missing
            val fileMap = checkAndFetchFileMap(modelDirectory)
            _instance.initialize(
                encoderPath = fileMap.encoderPath.toFile().canonicalPath,
                decoderPath = fileMap.decoderPath.toFile().canonicalPath,
                joinerPath = fileMap.joinerPath.toFile().canonicalPath,
                tokensPath = fileMap.tokenPath.toFile().canonicalPath,
            )
        }
        _isSetupDone.compareAndSet(expectedValue = false, success)
        Log.d(TAG, "AUDIO TRANSCRIPTION SETUP COMPLETED :$success")
    }

    override suspend fun processSegment(samples: ShortArray): TranscriptionEngineOutput {
        if (!_isSetupDone.load()) {
            Log.w(TAG, "SETUP IS MISSING ")
            return TranscriptionEngineOutput.Failed("Model setup missing")
        }

        val zipFormerResult = _instance.processFrame(samples)
            ?: return TranscriptionEngineOutput.Segment(
                segmentId = _segmentId.load(),
                text = _activeSegmentBuilder.toString(),
                isPlaceholder = true,
            )

        val segmentId = zipFormerResult.segmentId
        val cumulativeHypothesis = zipFormerResult.segment.trim()

        if (cumulativeHypothesis.isNotEmpty()) {
            val currentOldId = _segmentId.load()
            if (currentOldId != segmentId) {
                resetActiveSegmentIfAny()
                Log.d(TAG, "SEGMENT ID UPDATED")
                _segmentId.store(segmentId)
            }
            _activeSegmentBuilder.setLength(0)
            _activeSegmentBuilder.append(cumulativeHypothesis)
        }

        return TranscriptionEngineOutput.Segment(
            segmentId = segmentId,
            text = _activeSegmentBuilder.toString(),
            start = zipFormerResult.start,
            end = zipFormerResult.end,
        )
    }

    override fun reset() {
        if (!_isSetupDone.load()) return

        _instance.reset()
        resetActiveSegmentIfAny()
        Log.d(TAG, "TRANSCRIPTION ENGINE RESET COMPLETED FOR SEGMENT")
    }

    override fun close() {
        if (_isSetupDone.compareAndSet(expectedValue = true, newValue = false)) {
            Log.d(TAG, "TRANSCRIPTION SETUP CLOSED")
            _instance.close()
        }
        _activeSegmentBuilder.setLength(0)
        _segmentId.store(1L)
    }

    private fun resetActiveSegmentIfAny() {
        if (_activeSegmentBuilder.isEmpty()) return
        _activeSegmentBuilder.setLength(0)
    }

    private fun checkAndFetchFileMap(path: Path): ZipFormerModelPath {

        val foundFiles = fs.listRecursively(path)
            .filter { fs.metadata(it).isRegularFile }
            .mapNotNull { path ->
                // matching based on the start name
                val fileName = path.name.lowercase()
                val matchedPrefix = MODEL_FILE_PREFIXES.firstOrNull { prefix ->
                    fileName.startsWith(prefix)
                }
                matchedPrefix?.let { it to path }
            }
            .toMap()

        val encoderPath = foundFiles[ENCODER] ?: throw IllegalArgumentException("Encoder file missing")
        val decoderPath = foundFiles[DECODER] ?: throw IllegalArgumentException("Decoder file missing")
        val joinerPath = foundFiles[JOINER] ?: throw IllegalArgumentException("Joiner filer missing")
        val tokensPath = foundFiles[TOKENS] ?: throw IllegalArgumentException("Tokens file missing")

        val missingFiles = MODEL_FILE_PREFIXES - foundFiles.keys
        if (missingFiles.isNotEmpty())
            throw IllegalStateException("Missing required model files: $missingFiles in $path")

        return ZipFormerModelPath(encoderPath, decoderPath, joinerPath, tokensPath)
    }

    private data class ZipFormerModelPath(
        val encoderPath: Path,
        val decoderPath: Path,
        val joinerPath: Path,
        val tokenPath: Path,
    )

    companion object {
        private const val ENCODER = "encoder"
        private const val DECODER = "decoder"
        private const val JOINER = "joiner"
        private const val TOKENS = "tokens"
        private val MODEL_FILE_PREFIXES = listOf(ENCODER, DECODER, JOINER, TOKENS)
    }
}
