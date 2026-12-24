package com.eva.simple_player.data

import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.eva.foundation.concurrency.tryWithLock
import com.eva.player.data.util.computeIsPlayerPlaying
import com.eva.player.data.util.computePlayerTrackData
import com.eva.player.domain.model.PlayerTrackData
import com.eva.simple_player.domain.SimpleAudioPlayer
import kotlin.time.Duration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex

private const val TAG = "SIMPLE_AUDIO_PLAYER"

internal class SimpleAudioPlayerImpl(private val player: Player) : SimpleAudioPlayer {

    private val _lock = Mutex()

    override val isPlaying: Flow<Boolean>
        get() = player.computeIsPlayerPlaying()

    override val trackInfoAsFlow: Flow<PlayerTrackData>
        get() = player.computePlayerTrackData()

    override fun onSeekDuration(duration: Duration) {
        val command = player.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
        if (!command) {
            Log.w(TAG, "PLAYER SEEK IN MEDIA COMMAND NOT FOUND")
            return
        }
        val totalDuration = player.duration
        val changedDuration = duration.inWholeMilliseconds
        if (changedDuration in 0L..totalDuration) player.seekTo(changedDuration)

    }

    override suspend fun prepareAudioFile(uri: String) {
        val commands = player.isCommandAvailable(Player.COMMAND_SET_MEDIA_ITEM) &&
            player.isCommandAvailable(Player.COMMAND_PLAY_PAUSE)
        if (!commands) {
            Log.w(TAG, "MISSING PLAYER COMMANDS")
            return
        }
        _lock.tryWithLock(this) {
            // stop the previous player clear any items and prepare
            // the player with new items and mark play
            player.stop()
            player.clearMediaItems()
            player.setMediaItem(MediaItem.fromUri(uri))
            player.prepare()
            player.playWhenReady = true
        }
    }

    override suspend fun pausePlayer() {
        val command = player.isCommandAvailable(Player.COMMAND_PLAY_PAUSE)
        if (!command) {
            Log.w(TAG, "PLAYER PLAY PAUSE COMMAND NOT FOUND")
            return
        }
        _lock.tryWithLock(this) {
            player.pause()
        }
    }

    override suspend fun startOrResumePlayer() {
        val command = player.isCommandAvailable(Player.COMMAND_PLAY_PAUSE)
        if (!command) {
            Log.w(TAG, "PLAYER PLAY PAUSE COMMAND NOT FOUND")
            return
        }
        _lock.tryWithLock(this) {
            if (player.playbackState == Player.STATE_ENDED) player.seekTo(0L)
            player.play()
        }
    }

    override suspend fun stopPlayer() {
        _lock.tryWithLock(this) {
            player.stop()
        }
    }

    override fun cleanUp() {
        player.clearMediaItems()
        val command = player.isCommandAvailable(Player.COMMAND_RELEASE)
        if (!command) {
            Log.w(TAG, "PLAYER RELEASE COMMAND IS MISSING")
            return
        }
        player.release()
    }
}
