package com.eva.transcribe_offline.data

import android.util.Log
import androidx.core.net.toUri
import com.eva.recordings.domain.provider.PlayerFileProvider
import com.eva.transcribe_core.domain.AudioTranscriptor
import com.eva.transcribe_core.domain.models.TranscriptionResult
import com.eva.transcribe_models.domain.repository.STTModelsRepository
import com.eva.transcribe_offline.domain.decoder.AudioPcmDecoder
import com.eva.transcribe_offline.domain.exceptions.TranscriptionFailedException
import com.eva.transcribe_offline.domain.manager.OfflineTranscriptionManager
import com.eva.transcribe_offline.domain.models.TranscriptionBlockModel
import com.eva.transcribe_offline.domain.models.TranscriptionModel
import com.eva.transcribe_offline.domain.provider.RecordingsTranscriptionProvider
import kotlin.time.Duration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withContext

internal class OfflineTranscriptionManagerImpl(
    private val fileProvider: PlayerFileProvider,
    private val decoder: AudioPcmDecoder,
    private val transcriptor: AudioTranscriptor,
    private val transcriptionProvider: RecordingsTranscriptionProvider,
    private val modelsRepository: STTModelsRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : OfflineTranscriptionManager {

    override suspend fun generateTranscription(
        recordingId: Long,
        modelId: String,
        onProgress: suspend (progress: Int?) -> Unit,
    ): Result<TranscriptionModel> {
        return withContext(ioDispatcher) {
            try {
                var lastProgress: Int? = null
                var durationMs = 0L

                val uri = fileProvider.providesAudioFileUri(recordingId).getOrThrow().toUri()
                val model = modelsRepository.readModelByLanguage(modelId).getOrThrow()

                // setup
                transcriptor.setUp(modelId).getOrElse { err ->
                    Log.e(TAG, "SETUP FAILED ", err)
                    throw err
                }

                // nothing is measurable yet, the caller renders this as indeterminate progress
                onProgress(null)

                // the decoder streams the whole file, so it only tells the duration of the recording
                val audioFrames = decoder.decode(uri)
                    .onEach { chunk -> if (chunk.durationMs > 0L) durationMs = chunk.durationMs }
                    .map { chunk -> chunk.samples }

                // read in the frames and append the results
                val blocks = mutableListOf<TranscriptionBlockModel>()
                transcriptor.transcribe(audioFrames).collect { result ->
                    when (result) {
                        is TranscriptionResult.Success if (!result.isRealtime && result.segment.isNotBlank) -> {
                            val block = result.toBlock()
                            blocks.add(block)

                            // the engine exposes no progress, the transcribed audio is the closest signal
                            val progress = progressPercent(block.end, durationMs)
                            if (progress != lastProgress) {
                                lastProgress = progress
                                onProgress(progress)
                            }
                        }

                        is TranscriptionResult.Failed -> throw TranscriptionFailedException(result.message)
                        else -> Unit
                    }
                }

                if (lastProgress != 100) onProgress(100)

                // save the results finally
                transcriptionProvider.saveTranscription(
                    recordingId = recordingId,
                    modelId = modelId,
                    modelLocale = model.locale,
                    isRealtime = false,
                    blocks = blocks,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                transcriptor.close()
            }
        }
    }

    private fun TranscriptionResult.Success.toBlock(): TranscriptionBlockModel {
        return TranscriptionBlockModel(
            text = segment.text,
            start = segmentDuration?.start ?: Duration.ZERO,
            end = segmentDuration?.endInclusive ?: Duration.ZERO,
        )
    }

    private fun progressPercent(transcribed: Duration, durationMs: Long): Int {
        if (durationMs <= 0L) return 0
        val percent = transcribed.inWholeMilliseconds.toDouble() / durationMs * 100
        return percent.toInt().coerceIn(0, 100)
    }

    companion object {
        private const val TAG = "OfflineTranscriptionManger"
    }
}
