package com.eva.worker

import android.content.Context
import android.content.pm.ServiceInfo
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.notifications.domain.NotificationConstants
import com.eva.transcribe_models.domain.ModelDownloadManager
import com.eva.transcribe_models.domain.models.ModelDownloadState
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlin.random.Random

@HiltWorker
internal class STTModelDownloaderWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted private val params: WorkerParameters,
    private val task: ModelDownloadManager,
    private val analyticsManager: AnalyticsManager,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val modelId = params.inputData.getString(WorkerParams.WORK_DATA_STT_MODEL_ID)
        if (modelId == null) {
            analyticsManager.track(
                event = AnalyticsEvent.TranscriptionModelDownloadFailed,
                properties = mapOf(AnalyticsProperty.Reason to "missing_model_id"),
            )
            return Result.failure(
                workDataOf(WorkerParams.WORK_DATA_SST_MODEL_WORK_FAILED to WorkerParams.WORK_DATA_SST_MODEL_ID_MISSING),
            )
        }

        val notificationMarker = Random.nextInt()
        var lastProgress = 0

        val taskResult = task.downloadAndSaveModel(
            modelId = modelId,
            onDownloadState = { state ->
                val message = state.toProgressMessage()
                if (state is ModelDownloadState.DownloadProgress) lastProgress = state.progress
                setProgress(
                    workDataOf(
                        WorkerParams.WORK_DATA_STT_MODEL_ID to modelId,
                        WorkerParams.WORK_DATA_WORK_PROGRESS_MESSAGE to message,
                        WorkerParams.WORK_DATA_WORK_PROGRESS_PERCENTAGE to lastProgress,
                    ),
                )
                setForeground(createNotification(state, notificationMarker, lastProgress))
            },
        )
        if (taskResult.isFailure) {
            val exception = taskResult.exceptionOrNull()
            Log.e(TAG, "MODEL DOWNLOAD FAILED: $modelId", exception)
            analyticsManager.track(
                event = AnalyticsEvent.TranscriptionModelDownloadFailed,
                properties = mapOf(
                    AnalyticsProperty.ModelId to modelId,
                    AnalyticsProperty.Reason to "download_failed",
                ),
            )
            return Result.failure(
                workDataOf(
                    WorkerParams.WORK_DATA_STT_MODEL_ID to modelId,
                    WorkerParams.WORK_DATA_SST_MODEL_WORK_FAILED to applicationContext.getString(R.string.stt_model_download_failed_text),
                ),
            )
        }

        analyticsManager.track(
            event = AnalyticsEvent.TranscriptionModelDownloadCompleted,
            properties = mapOf(AnalyticsProperty.ModelId to modelId),
        )
        return Result.success(
            workDataOf(
                WorkerParams.WORK_DATA_STT_MODEL_ID to modelId,
                WorkerParams.WORK_DATA_SST_MODEL_WORK_SUCCESS to applicationContext.getString(R.string.stt_model_downloaded_text),
            ),
        )
    }


    private fun createNotification(state: ModelDownloadState, notifyId: Int, progress: Int): ForegroundInfo {

        val title = applicationContext.getString(R.string.stt_model_download_notification_text)
        val intent = WorkManager.getInstance(applicationContext).createCancelPendingIntent(id)

        val text = state.toProgressMessage()

        val cancelAction = NotificationCompat.Action.Builder(
            IconCompat.createWithResource(applicationContext, R.drawable.ic_cancel),
            "Cancel",
            intent,
        ).build()

        val notification = NotificationCompat
            .Builder(applicationContext, NotificationConstants.WORKER_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_model_download)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(cancelAction)

        when (state) {
            is ModelDownloadState.DownloadProgress -> {
                val progress = state.progress.coerceAtMost(100)
                notification.setProgress(100, progress, false)
            }

            // keep the bar where the download left it instead of sweeping 0-100 again
            ModelDownloadState.FileVerification -> notification.setProgress(100, progress.coerceAtMost(100), false)
            else -> notification.setProgress(0, 0, false)
        }

        return ForegroundInfo(
            NotificationConstants.DOWNLOAD_STT_MODEL_WORKER_NOTIFICATION_ID + notifyId,
            notification.build(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
    }

    private fun ModelDownloadState.toProgressMessage(): String = when (this) {
        is ModelDownloadState.DownloadProgress -> applicationContext.getString(R.string.stt_model_downloading_text)
        ModelDownloadState.DownloadInitiated -> applicationContext.getString(R.string.stt_model_download_requested_text)
        ModelDownloadState.FileVerification -> applicationContext.getString(R.string.stt_model_verifying_text)
        ModelDownloadState.ModelReadyToSave -> applicationContext.getString(R.string.stt_model_ready_text)
        ModelDownloadState.ModelSaved -> applicationContext.getString(R.string.stt_model_saved_text)
        ModelDownloadState.DownloadCleanUpDone -> applicationContext.getString(R.string.stt_model_cleanup_text)
    }

    private companion object {
        private const val TAG = "STTModelDownloaderWorker"
    }
}
