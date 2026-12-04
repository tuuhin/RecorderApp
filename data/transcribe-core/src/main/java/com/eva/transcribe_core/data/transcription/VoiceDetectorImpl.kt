package com.eva.transcribe_core.data.transcription

import android.util.Log
import com.eva.transcribe_core.domain.transcription.VoiceDetector
import com.eva.transcribe_native.NativeVAD
import com.eva.transcribe_native.vad.AndroidVadSegment
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.withContext
import okio.Path

internal class VoiceDetectorImpl(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : VoiceDetector {

    private val _isInstanceReady = MutableStateFlow(false)
    private val _instance by lazy { NativeVAD() }

    @OptIn(ExperimentalCoroutinesApi::class)
    override val vadSegments: Flow<AndroidVadSegment> = _isInstanceReady.flatMapLatest { isReady ->
        // keep the flow running but without any values
        if (!isReady) flow { awaitCancellation() }
        // segments out
        else _instance.segments
    }

    override suspend fun setup(modelFile: Path, sampleRate: Int): Boolean {
        Log.d(TAG, "SETTING UP VOICE RECORDER SAMPLE RATE:$sampleRate")
        return withContext(ioDispatcher) {
            val success = _instance.initialize(
                modelPath = modelFile.toFile().canonicalPath,
                sampleRate = sampleRate,
            )
            _isInstanceReady.updateAndGet { success }
        }
    }

    override suspend fun processFrame(samples: ShortArray): Boolean {
        return withContext(ioDispatcher) {
            val result = _instance.processFrame(samples)
            result.isSpeech
        }
    }

    override suspend fun reset() = withContext(ioDispatcher) {
        Log.d(TAG, "RESET ON VAD")
        _instance.resetState()
    }

    override suspend fun flush() = withContext(ioDispatcher) {
        Log.d(TAG, "FLUSHING OUT THE SEGMENTS")
        _instance.flushSpeechSegments()
    }

    override fun close() {
        Log.d(TAG, "CLOSING VOICE DETECTOR")
        _isInstanceReady.value = false
        _instance.close()
    }

    companion object {
        private const val TAG = "VOICE_ACTIVITY_DETECTOR"
    }
}
