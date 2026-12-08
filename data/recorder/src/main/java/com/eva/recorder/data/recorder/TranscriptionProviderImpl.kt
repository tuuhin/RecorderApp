package com.eva.recorder.data.recorder

import android.util.Log
import com.eva.datastore.domain.repository.TranscriptionSettingsRepo
import com.eva.recorder.domain.recorder.AudioByteDataProvider
import com.eva.recorder.domain.recorder.TranscriptionProvider
import com.eva.transcribe_core.domain.AudioTranscriptor
import com.eva.transcribe_core.domain.models.TranscriptionResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

private const val TAG = "TRANSCRIPTION_PROVIDER"

internal class TranscriptionProviderImpl(
	private val source: AudioByteDataProvider,
	private val transcriptor: AudioTranscriptor,
	private val settingsRepo: TranscriptionSettingsRepo,
) : TranscriptionProvider {

	@OptIn(ExperimentalCoroutinesApi::class)
    override val transcription: Flow<TranscriptionResult>
		get() = settingsRepo.settingsFlow.flatMapLatest { settings ->
			if (settings.isEnabled && settings.modelId != null) readTranscriptionFlow()
			else emptyFlow()
		}

    private fun readTranscriptionFlow() = transcriptor.transcribe(
        audioFrames = source.stream
            .buffer(capacity = 64, onBufferOverflow = BufferOverflow.DROP_OLDEST)
            .filter { (_, size) -> size > 0 }
            .map { (pcmBuffer, readSize) -> pcmBuffer.copyOf(readSize) },
    ).catch { e ->
        // Log the error here so the app doesn't die
        Log.e(TAG, "SOME ERROR: ${e.message}")
    }

	override suspend fun initTranscriptions() {
		val settings = settingsRepo.setting()
		val currentModel = settings.modelId
		if (!settings.isEnabled || currentModel == null) {
			Log.d(TAG, "TRANSLATIONS NOT ENABLED OR NO MODEL IS SELECTED")
			return
		}
		transcriptor.setUp(currentModel)
	}

    override suspend fun flushTranscriptions() = transcriptor.finish()

    override fun transcriptCleanUp() = transcriptor.close()
}
