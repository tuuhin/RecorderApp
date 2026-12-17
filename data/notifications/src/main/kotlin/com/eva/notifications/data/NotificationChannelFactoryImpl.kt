package com.eva.notifications.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.content.getSystemService
import com.eva.notifications.domain.NotificationChannelFactory
import com.eva.notifications.domain.NotificationConstants

internal class NotificationChannelFactoryImpl(
    private val context: Context,
) : NotificationChannelFactory {

    private val _notificationManager by lazy { context.getSystemService<NotificationManager>() }

    override fun prepareNotificationChannels() {
        val channel1 = NotificationChannel(
            NotificationConstants.RECORDER_CHANNEL_ID,
            NotificationConstants.RECORDER_CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = NotificationConstants.RECORDER_CHANNEL_DESC
            setShowBadge(false)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
        }

        val channel2 = NotificationChannel(
            NotificationConstants.RECORDING_CHANNEL_ID,
            NotificationConstants.RECORDING_CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = NotificationConstants.RECORDING_CHANNEL_DESC
            setShowBadge(false)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
        }

        val channel3 = NotificationChannel(
            NotificationConstants.PLAYER_CHANNEL_ID,
            NotificationConstants.PLAYER_CHANNEL_NAME,
            NotificationManager.IMPORTANCE_MIN,
        ).apply {
            description = NotificationConstants.PLAYER_CHANNEL_DESC
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
        }

        val channel4 = NotificationChannel(
            NotificationConstants.WORKER_CHANNEL_ID,
            NotificationConstants.WORKER_CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = NotificationConstants.WORKER_CHANNEL_DESC
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
        }

        val channels = listOf(channel1, channel2, channel3, channel4)
        _notificationManager?.createNotificationChannels(channels)
    }
}
