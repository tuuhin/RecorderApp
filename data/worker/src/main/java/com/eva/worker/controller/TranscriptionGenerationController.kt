package com.eva.worker.controller

import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.eva.worker.GenerateTranscriptionWorker
import com.eva.worker.WorkerParams
import com.eva.worker.domain.WorkResource
import kotlin.uuid.toKotlinUuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TranscriptionGenerationController(private val workManager: WorkManager) {

    fun startWorker(recordingId: Long, modelId: String) {
        val workRequest = OneTimeWorkRequestBuilder<GenerateTranscriptionWorker>()
            .addTag(WorkerParams.WORKER_TAG_TRANSCRIPTION)
            .setInputData(
                workDataOf(
                    WorkerParams.WORK_DATA_TRANSCRIPTION_RECORDING_ID to recordingId,
                    WorkerParams.WORK_DATA_TRANSCRIPTION_MODEL_ID to modelId,
                ),
            )
            .build()

        workManager.enqueueUniqueWork(
            uniqueWorkName(recordingId),
            ExistingWorkPolicy.REPLACE,
            workRequest,
        )
    }

    fun observeWorker(recordingId: Long): Flow<WorkResource?> {
        return workManager.getWorkInfosForUniqueWorkFlow(uniqueWorkName(recordingId))
            .map { infos ->
                val info = infos.lastOrNull { !it.state.isFinished } ?: infos.lastOrNull()
                info?.let(::mapWorkInfo)
            }
    }

    fun cancelWork(recordingId: Long) {
        workManager.cancelUniqueWork(uniqueWorkName(recordingId))
    }

    private fun mapWorkInfo(info: WorkInfo): WorkResource {
        val workId = info.id.toKotlinUuid()
        val modelId = info.outputData.getString(WorkerParams.WORK_DATA_TRANSCRIPTION_MODEL_ID)
            ?: info.progress.getString(WorkerParams.WORK_DATA_TRANSCRIPTION_MODEL_ID)

        return when (info.state) {
            WorkInfo.State.ENQUEUED -> WorkResource.Enqueued(workId = workId, modelId = modelId)

            WorkInfo.State.RUNNING -> {
                val progress =
                    info.progress.getInt(WorkerParams.WORK_DATA_TRANSCRIPTION_PROGRESS, -1)
                WorkResource.Running(
                    modelId = modelId,
                    workId = workId,
                    message = info.progress.getString(WorkerParams.WORK_DATA_WORK_PROGRESS_MESSAGE)
                        ?: "",
                    progress = progress.takeIf { it >= 0 },
                )
            }

            WorkInfo.State.SUCCEEDED -> WorkResource.Success(
                workId = workId,
                modelId = modelId,
                message = info.outputData.getString(WorkerParams.WORK_DATA_TRANSCRIPTION_SUCCESS),
            )

            WorkInfo.State.FAILED -> WorkResource.Failed(
                workId = workId,
                modelId = modelId,
                reason = info.outputData.getString(WorkerParams.WORK_DATA_TRANSCRIPTION_FAILED)
                    ?: "",
            )

            WorkInfo.State.BLOCKED -> WorkResource.Blocked(workId = workId, modelId = modelId)

            WorkInfo.State.CANCELLED -> WorkResource.Canceled(
                workId = workId,
                modelId = modelId,
                reason = when (info.stopReason) {
                    WorkInfo.STOP_REASON_TIMEOUT -> "Timeout"
                    else -> "Worker cancelled for some reason"
                },
            )
        }
    }

    companion object {
        fun uniqueWorkName(recordingId: Long) = "GENERATE_TRANSCRIPTION_WORK_$recordingId"
    }
}
