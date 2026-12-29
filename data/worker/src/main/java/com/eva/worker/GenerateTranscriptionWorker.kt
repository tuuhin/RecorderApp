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
import com.eva.transcribe_offline.domain.manager.OfflineTranscriptionManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlin.random.Random
import kotlinx.coroutines.CancellationException

@HiltWorker
internal class GenerateTranscriptionWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted private val params: WorkerParameters,
    private val transcriptionManager: OfflineTranscriptionManager,
    private val analyticsManager: AnalyticsManager,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val recordingId = inputData.getLong(WorkerParams.WORK_DATA_TRANSCRIPTION_RECORDING_ID, -1L)
        val modelId = params.inputData.getString(WorkerParams.WORK_DATA_TRANSCRIPTION_MODEL_ID)

        if (recordingId < 0L || modelId.isNullOrBlank()) {
            analyticsManager.track(
                AnalyticsEvent.TranscriptionFailed,
                mapOf(AnalyticsProperty.Reason to "invalid_input"),
            )
            return Result.failure(
                workDataOf(
                    WorkerParams.WORK_DATA_TRANSCRIPTION_FAILED to
                        applicationContext.getString(R.string.transcription_worker_invalid_input_text),
                ),
            )
        }

        val notificationMarker = Random.nextInt(0, 1000)
        var lastProgress: Int? = null

        try {
            setForeground(createNotification(notificationMarker, progress = null))

            val result = transcriptionManager.generateTranscription(
                recordingId = recordingId,
                modelId = modelId,
            ) { progress ->
                // skip the last progress
                if (progress == lastProgress) return@generateTranscription
                lastProgress = progress
                setProgress(
                    workDataOf(WorkerParams.WORK_DATA_TRANSCRIPTION_PROGRESS to (progress ?: -1)),
                )
                setForeground(createNotification(notificationMarker, progress))
            }

            return result.fold(
                onSuccess = {
                    analyticsManager.track(
                        event = AnalyticsEvent.TranscriptionCompleted,
                        properties = mapOf(AnalyticsProperty.ModelId to modelId),
                    )
                    Result.success(
                        workDataOf(
                            WorkerParams.WORK_DATA_TRANSCRIPTION_RECORDING_ID to recordingId,
                            WorkerParams.WORK_DATA_TRANSCRIPTION_MODEL_ID to modelId,
                            WorkerParams.WORK_DATA_TRANSCRIPTION_PROGRESS to
                                (lastProgress ?: 0).coerceAtLeast(0),
                            WorkerParams.WORK_DATA_TRANSCRIPTION_SUCCESS to applicationContext.getString(R.string.transcription_worker_completed_text),
                        ),
                    )
                },
                onFailure = { error ->
                    Log.e(TAG, "TRANSCRIPTION FAILED: $recordingId", error)
                    analyticsManager.track(
                        event = AnalyticsEvent.TranscriptionFailed,
                        properties = mapOf(AnalyticsProperty.Reason to "generation_failed"),
                    )
                    Result.failure(
                        transcriptionFailure(
                            modelId = modelId,
                            reason = error.message
                                ?: applicationContext.getString(R.string.transcription_worker_failed_text),
                        ),
                    )
                },
            )
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "TRANSCRIPTION FAILED: $recordingId", e)
            analyticsManager.track(
                event = AnalyticsEvent.TranscriptionFailed,
                properties = mapOf(AnalyticsProperty.Reason to "generation_failed"),
            )
            return Result.failure(
                transcriptionFailure(
                    modelId = modelId,
                    reason = e.message ?: applicationContext.getString(R.string.transcription_worker_failed_text),
                ),
            )
        }
    }

    private fun transcriptionFailure(modelId: String, reason: String) = workDataOf(
        WorkerParams.WORK_DATA_TRANSCRIPTION_MODEL_ID to modelId,
        WorkerParams.WORK_DATA_TRANSCRIPTION_FAILED to reason,
    )

    private fun createNotification(notifyId: Int, progress: Int?): ForegroundInfo {
        val title = applicationContext.getString(R.string.transcription_worker_notification_title)
        val text = applicationContext.getString(R.string.transcription_worker_notification_text)
        val intent = WorkManager.getInstance(applicationContext).createCancelPendingIntent(id)

        val cancelAction = NotificationCompat.Action.Builder(
            IconCompat.createWithResource(applicationContext, R.drawable.ic_cancel),
            applicationContext.getString(R.string.transcription_worker_cancel_action),
            intent,
        ).build()

        val notification = NotificationCompat
            .Builder(applicationContext, NotificationConstants.WORKER_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_transcription)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(cancelAction)
            .apply {
                if (progress == null) setProgress(0, 0, true)
                else setProgress(100, progress.coerceIn(0, 100), false)
            }

        return ForegroundInfo(
            TRANSCRIPTION_WORKER_NOTIFICATION_ID + notifyId,
            notification.build(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
    }

    private companion object {
        private const val TAG = "GenerateTranscriptionWorker"
        private const val TRANSCRIPTION_WORKER_NOTIFICATION_ID = 8
    }
}
