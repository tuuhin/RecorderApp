package com.eva.transcribe_offline.data

import com.eva.database.dao.RecordingsTranscriptionDao
import com.eva.database.entity.RecordingTranscriptionEntity
import com.eva.database.entity.enums.TranscriptionSource
import com.eva.database.entity.enums.TranscriptionStatus
import com.eva.database.entity.relations.TranscriptionWithBlocks
import com.eva.foundation.result.Resource
import com.eva.recordings.domain.provider.RecordingsSecondaryDataProvider
import com.eva.transcribe_offline.data.mapper.toEntity
import com.eva.transcribe_offline.data.mapper.toModel
import com.eva.transcribe_offline.domain.exceptions.TranscriptionNotFoundException
import com.eva.transcribe_offline.domain.models.TranscriptionBlockModel
import com.eva.transcribe_offline.domain.models.TranscriptionModel
import com.eva.transcribe_offline.domain.provider.RecordingsTranscriptionProvider
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime

internal class RecordingsTranscriptionProviderImpl(
    private val transcriptionDao: RecordingsTranscriptionDao,
    private val recordingsProvider: RecordingsSecondaryDataProvider,
    private val timeZoneContext: TimeZoneContext,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : RecordingsTranscriptionProvider {

    override fun transcriptionForRecording(recordingId: Long): Flow<Resource<TranscriptionModel, Exception>> {
        return transcriptionDao.getTranscriptionWithBlocksAsFlow(recordingId)
            .map { entity -> entity.toResource(recordingId) }
            .onStart { emit(Resource.Loading) }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(Resource.Error(error as? Exception ?: Exception(error)))
            }
            .flowOn(ioDispatcher)
    }

    override suspend fun readTranscriptionForRecording(recordingId: Long): Result<TranscriptionModel> {
        return withContext(ioDispatcher) {
            try {
                val entity = transcriptionDao.getTranscriptionWithBlocks(recordingId)
                    ?: throw TranscriptionNotFoundException(recordingId)
                Result.success(entity.toModel())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    override suspend fun saveTranscription(
        recordingId: Long,
        modelId: String,
        modelLocale: String,
        isRealtime: Boolean,
        blocks: List<TranscriptionBlockModel>,
    ): Result<TranscriptionModel> {
        return withContext(ioDispatcher) {
            try {
                val isPresent = recordingsProvider.checkRecordingIdExists(recordingId) ?: false
                if (!isPresent) {
                    val result = recordingsProvider.insertRecordingMetaData(recordingId)
                    if (result is Resource.Error) return@withContext Result.failure(result.error)
                }

                val status = if (blocks.isEmpty())
                    TranscriptionStatus.EMPTY else TranscriptionStatus.COMPLETED

                val entity = RecordingTranscriptionEntity(
                    recordingId = recordingId,
                    modelId = modelId,
                    modelLocale = modelLocale,
                    source = if (isRealtime) TranscriptionSource.REALTIME else TranscriptionSource.GENERATED,
                    status = status,
                    createdAt = Clock.System.now().toLocalDateTime(timeZoneContext.currentTimeZone()),
                )

                transcriptionDao.replaceTranscription(entity, blocks.map { it.toEntity() })
                val saved = transcriptionDao.getTranscriptionWithBlocks(recordingId)
                    ?: return@withContext Result.failure(IllegalStateException("Unable to read the saved transcription"))

                Result.success(saved.toModel())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    override suspend fun deleteTranscription(recordingId: Long): Result<Unit> {
        return withContext(ioDispatcher) {
            try {
                transcriptionDao.deleteTranscriptionByRecordingId(recordingId)
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    private fun TranscriptionWithBlocks?.toResource(recordingId: Long): Resource<TranscriptionModel, Exception> {
        return if (this == null) Resource.Error(TranscriptionNotFoundException(recordingId))
        else Resource.Success(toModel())
    }
}
