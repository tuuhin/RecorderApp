package com.eva.transcribe_core.data.transcription.respository

import com.eva.transcribe_core.domain.transcription.VoiceDetector
import com.eva.transcribe_native.vad.AndroidVadSegment
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

class FakeVoiceDetector : VoiceDetector {

    private val segments = Channel<AndroidVadSegment>(Channel.UNLIMITED)
    private val segmentsOnFlush = ArrayDeque<AndroidVadSegment>()

    override val vadSegments: Flow<AndroidVadSegment> = segments.receiveAsFlow()

    var setupSucceeds = true
    var isSetup = false
    var closeCount = 0
    var flushCount = 0

    fun enqueue(segment: AndroidVadSegment) {
        segments.trySend(segment)
    }

    fun enqueueOnFlush(segment: AndroidVadSegment) {
        segmentsOnFlush.addLast(segment)
    }

    override suspend fun setup(sampleRate: Int): Boolean {
        isSetup = setupSucceeds
        return setupSucceeds
    }

    override suspend fun processFrame(samples: ShortArray): Boolean = true

    override suspend fun flush() {
        flushCount++
        while (segmentsOnFlush.isNotEmpty()) segments.trySend(segmentsOnFlush.removeFirst())
    }

    override suspend fun reset() = Unit

    override fun close() {
        closeCount++
        isSetup = false
        segments.close()
    }
}
