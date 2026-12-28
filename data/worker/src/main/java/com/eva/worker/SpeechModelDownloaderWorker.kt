package com.eva.worker

import android.content.Context
import android.content.pm.ServiceInfo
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
import com.eva.speech_enhancements.model_manager.SpeechModelManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlin.random.Random

@HiltWorker
internal class SpeechModelDownloaderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val modelManager: SpeechModelManager,
    private val analyticsManager: AnalyticsManager,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {

        val model = modelManager.modelInfo().getOrNull()
        if (model == null) {
            analyticsManager.track(
                event = AnalyticsEvent.SpeechEnhancementModelDownloadFailed,
                properties = mapOf(AnalyticsProperty.Reason to "manifest_missing"),
            )
            return Result.failure(
                workDataOf(WorkerParams.WORK_DATA_SPEECH_MODEL_WORK_FAILED to "Speech model manifest is missing cannot download"),
            )
        }

        val notificationMarker = Random.nextInt()

        val taskResult = modelManager.download(
            onProgress = { progress ->
                setProgress(
                    workDataOf(
                        WorkerParams.WORK_DATA_SPEECH_MODEL_ID to model.id,
                        WorkerParams.WORK_DATA_WORK_PROGRESS_MESSAGE to applicationContext.getString(R.string.speech_model_downloading_text),
                        WorkerParams.WORK_DATA_WORK_PROGRESS_PERCENTAGE to progress,
                    ),
                )
                setForeground(createNotification(progress, notificationMarker))
            },
        )

        if (taskResult.isFailure) {
            val exception = taskResult.exceptionOrNull()
            val reason = exception?.message ?: "Some unwanted issue happened"
            analyticsManager.track(
                event = AnalyticsEvent.SpeechEnhancementModelDownloadFailed,
                properties = mapOf(AnalyticsProperty.Reason to "download_failed"),
            )
            return Result.failure(
                workDataOf(
                    WorkerParams.WORK_DATA_SPEECH_MODEL_ID to model.id,
                    WorkerParams.WORK_DATA_SPEECH_MODEL_WORK_FAILED to reason,
                ),
            )
        }

        analyticsManager.track(AnalyticsEvent.SpeechEnhancementModelDownloadCompleted)
        return Result.success(
            workDataOf(
                WorkerParams.WORK_DATA_SPEECH_MODEL_ID to model.id,
                WorkerParams.WORK_DATA_SPEECH_MODEL_WORK_SUCCESS to true,
            ),
        )
    }

    private fun createNotification(progress: Int, notifyId: Int): ForegroundInfo {
        val title = applicationContext.getString(R.string.speech_model_download_notification_text)
        val intent = WorkManager.getInstance(applicationContext).createCancelPendingIntent(id)
        val text = applicationContext.getString(R.string.speech_model_downloading_text)

        val cancelAction = NotificationCompat.Action.Builder(
            IconCompat.createWithResource(applicationContext, R.drawable.ic_cancel),
            applicationContext.getString(R.string.speech_model_download_cancel_action),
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

        notification.setProgress(100, progress.coerceIn(0, 100), false)

        return ForegroundInfo(
            NotificationConstants.DOWNLOAD_SPEECH_MODEL_WORKER_NOTIFICATION_ID + notifyId,
            notification.build(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
    }

}
