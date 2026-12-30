package com.eva.worker.controller

import android.content.Context
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.await
import com.eva.worker.WorkerParams
import com.eva.worker.domain.WorkResource
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid
import kotlin.uuid.toKotlinUuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Shared work observer for on device AI model download model workers
 */
abstract class OnDeviceAiModelDownloadController(
    context: Context,
    private val modelIdKey: String,
    private val successKey: String = "$modelIdKey-success",
    private val failedKey: String = "$modelIdKey-failed",
) {

    protected val workManager by lazy { WorkManager.getInstance(context) }

    fun observeWorker(uuid: Uuid): Flow<WorkResource?> {
        val jUuid = uuid.toJavaUuid()
        return workManager.getWorkInfoByIdFlow(jUuid).map { info ->
            if (info == null) return@map null
            mapWorkInfo(info)
        }
    }

    protected fun mapWorkInfo(info: WorkInfo): WorkResource {
        val observedModelId = info.outputData.getString(modelIdKey)
            ?: info.progress.getString(modelIdKey)
        val workId = info.id.toKotlinUuid()

        return when (info.state) {
            WorkInfo.State.ENQUEUED -> WorkResource.Enqueued(workId, observedModelId)
            WorkInfo.State.SUCCEEDED -> {
                val message = info.outputData.getString(successKey)
                WorkResource.Success(workId, message, observedModelId)
            }

            WorkInfo.State.RUNNING -> {
                val progress = info.progress.getInt(WorkerParams.WORK_DATA_WORK_PROGRESS_PERCENTAGE, -1)
                val progressMessage = info.progress.getString(WorkerParams.WORK_DATA_WORK_PROGRESS_MESSAGE) ?: ""
                WorkResource.Running(
                    workId = workId,
                    message = progressMessage,
                    progress = if (progress == -1) null else progress,
                    modelId = observedModelId,
                )
            }

            WorkInfo.State.FAILED -> {
                val reason = info.outputData.getString(failedKey) ?: ""
                WorkResource.Failed(workId, modelId = observedModelId, reason)
            }

            WorkInfo.State.BLOCKED -> WorkResource.Blocked(workId, observedModelId)
            WorkInfo.State.CANCELLED -> {
                val reason = when (info.stopReason) {
                    WorkInfo.STOP_REASON_TIMEOUT -> "Timeout"
                    WorkInfo.STOP_REASON_CANCELLED_BY_APP -> "Download cancelled"
                    else -> "Worker cancelled for some reason"
                }
                WorkResource.Canceled(workId, reason = reason, modelId = observedModelId)
            }
        }
    }

    fun cancelWorkAsync(uuid: Uuid) {
        val jUid = uuid.toJavaUuid()
        workManager.cancelWorkById(jUid)
    }

    suspend fun cancelWork(uuid: Uuid) {
        val jUid = uuid.toJavaUuid()
        workManager.cancelWorkById(jUid).await()
    }
}
