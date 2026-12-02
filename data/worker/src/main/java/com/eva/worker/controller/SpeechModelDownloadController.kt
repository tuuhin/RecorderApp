package com.eva.worker.controller

import android.content.Context
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import com.eva.worker.SpeechModelDownloaderWorker
import com.eva.worker.WorkerParams
import com.eva.worker.domain.WorkResource
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.toJavaDuration
import kotlin.uuid.Uuid
import kotlin.uuid.toKotlinUuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SpeechModelDownloadController(context: Context) : OnDeviceAiModelDownloadController(
    context = context,
    modelIdKey = WorkerParams.WORK_DATA_SPEECH_MODEL_ID,
    successKey = WorkerParams.WORK_DATA_SPEECH_MODEL_WORK_SUCCESS,
    failedKey = WorkerParams.WORK_DATA_SPEECH_MODEL_WORK_FAILED,
) {

    private val constrains by lazy {
        Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresStorageNotLow(true)
            .setRequiresBatteryNotLow(true)
            .build()
    }

    fun startWorker(): Uuid {
        val workRequest = OneTimeWorkRequestBuilder<SpeechModelDownloaderWorker>()
            .setInitialDelay(20.milliseconds.toJavaDuration())
            .addTag(WorkerParams.WORKER_TAG_SPEECH_MODEL)
            .addTag(WorkerParams.ON_DEVICE_AI_MODEL_DOWNLOAD_TAG)
            .setConstraints(constrains)
            .build()

        workManager.enqueue(workRequest)
        return workRequest.id.toKotlinUuid()
    }

    fun observeDownloadWorkers(): Flow<List<WorkResource>> {
        return workManager.getWorkInfosByTagFlow(WorkerParams.WORKER_TAG_SPEECH_MODEL)
            .map { infos ->
                infos.filterNot { it.state.isFinished }
                    .map(::mapWorkInfo)
            }
    }

}
