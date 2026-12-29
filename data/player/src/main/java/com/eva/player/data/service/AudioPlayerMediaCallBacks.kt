package com.eva.player.data.service

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.player.data.MediaPlayerConstants
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

private const val TAG = "PLAYER_MEDIA_CALLBACK"

@OptIn(UnstableApi::class)
internal class AudioPlayerMediaCallBacks(
    private val context: Context,
    private val analyticsManager: AnalyticsManager,
) : MediaSession.Callback {

    override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo)
        : MediaSession.ConnectionResult {

        val commands = PlayerSessionCommands.buttonsAsList
            .mapNotNull(CommandButton::sessionCommand)

        val playerCommands = MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS
            .buildUpon()
            .remove(Player.COMMAND_SEEK_TO_NEXT)
            .remove(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
            .remove(Player.COMMAND_SEEK_TO_PREVIOUS)
            .remove(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
            .build()

        val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
            .buildUpon()
            .addSessionCommands(commands)
            .build()

        val result = MediaSession.ConnectionResult
            .AcceptedResultBuilder(session, controller)
            .setAvailablePlayerCommands(playerCommands)
            .setAvailableSessionCommands(sessionCommands)
            .build()

        val audioId = controller.connectionHints
            .getLong(MediaPlayerConstants.PLAYER_AUDIO_FILE_ID_KEY, -1)

        Log.d(TAG, "MEDIA CALLBACK CONNECTED")
        // set activity
        if (audioId != -1L) {
            val pendingIntent = context.createPlayerIntent(audioId)
            session.setSessionActivity(pendingIntent)
            Log.d(TAG, "PLAYER SESSION ACTIVITY SET")
        }
        return result
    }

    override fun onDisconnected(session: MediaSession, controller: MediaSession.ControllerInfo) {
        Log.d(TAG, "MEDIA CALLBACK DISCONNECT")
    }

    override fun onPostConnect(session: MediaSession, controller: MediaSession.ControllerInfo) {
        val layout = ImmutableList.of(
            PlayerSessionCommands.rewindButton,
            PlayerSessionCommands.forwardButton,
        )

        if (controller.controllerVersion != 0) {
            session.setCustomLayout(layout)
        }
    }

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onPlayerCommandRequest(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        playerCommand: Int,
    ): Int {
        if (playerCommand == Player.COMMAND_PLAY_PAUSE && controller == session.mediaNotificationControllerInfo) {
            analyticsManager.track(
                event = AnalyticsEvent.PlaybackNotificationAction,
                properties = mapOf(AnalyticsProperty.Action to "play_pause"),
            )
        }
        return super.onPlayerCommandRequest(session, controller, playerCommand)
    }

    override fun onCustomCommand(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        customCommand: SessionCommand,
        args: Bundle,
    ): ListenableFuture<SessionResult> {
        when (customCommand.customAction) {
            PlayerSessionCommands.FORWARD_BY_1SEC -> {
                analyticsManager.track(
                    event = AnalyticsEvent.PlaybackNotificationAction,
                    properties = mapOf(AnalyticsProperty.Action to "forward"),
                )
                val player = session.player
                // ensuring we are in limits
                val durationMs = player.duration.takeIf { it != C.TIME_UNSET && it > 0 }
                val newPos = player.currentPosition + 1000
                val finalSeekPos = durationMs?.let { newPos.coerceAtMost(it) } ?: newPos.coerceAtLeast(0)
                player.seekTo(finalSeekPos)
            }

            PlayerSessionCommands.REWIND_BY_1SEC -> {
                analyticsManager.track(
                    event = AnalyticsEvent.PlaybackNotificationAction,
                    properties = mapOf(AnalyticsProperty.Action to "rewind"),
                )
                val newPos = session.player.currentPosition - 1000
                val finalSeekPos = if (newPos >= 0L) newPos else 0L
                session.player.seekTo(finalSeekPos)
            }
        }
        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
    }

}
