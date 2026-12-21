package com.eva.player.data.player

import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.eva.foundation.concurrency.tryWithLock
import com.eva.player.data.util.computeIsPlayerPlaying
import com.eva.player.data.util.computePlayerTrackData
import com.eva.player.data.util.toMediaItem
import com.eva.player.domain.AudioFilePlayer
import com.eva.player.domain.exceptions.SetPlayerCommandNotFound
import com.eva.player.domain.model.PlayerMetaData
import com.eva.player.domain.model.PlayerPlayBackSpeed
import com.eva.player.domain.model.PlayerTrackData
import com.eva.recordings.domain.models.AudioFileModel
import kotlin.time.Duration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex


internal class AudioFilePlayerImpl(private val player: Player) : AudioFilePlayer {

    private val _listener by lazy { AudioFilePlayerListener(player) }
    private val _lock = Mutex()

    override val playerMetaDataFlow: Flow<PlayerMetaData>
        get() = _listener.playerMetaDataFlow

    override val trackInfoAsFlow: Flow<PlayerTrackData>
        get() = player.computePlayerTrackData()

    override val isPlaying: Flow<Boolean>
        get() = player.computeIsPlayerPlaying()

    override val isControllerReady: Flow<Boolean>
        get() = flowOf(false)

    override fun setPlayBackSpeed(playBackSpeed: PlayerPlayBackSpeed) {
        val command = player.isCommandAvailable(Player.COMMAND_SET_SPEED_AND_PITCH)
        if (!command) {
            Log.w(LOGGER, "CANNOT CHANGE SPEED COMMAND NOT AVAILABLE")
            return
        }
        player.setPlaybackSpeed(playBackSpeed.speed)
    }

    override fun setPlayLooping(loop: Boolean) {
        val command = player.isCommandAvailable(Player.COMMAND_SET_REPEAT_MODE)
        if (!command) {
            Log.w(LOGGER, "CANNOT REPEAT MODE COMMAND NOT AVAILABLE")
            return
        }
        val repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        player.repeatMode = repeatMode
    }

    @OptIn(UnstableApi::class)
    override fun onMuteDevice() {
        val command = player.isCommandAvailable(Player.COMMAND_SET_VOLUME)
        if (!command) {
            Log.w(LOGGER, "PLAYER COMMAND NOT FOUND")
            return
        }
        if (player.volume == .0f) player.unmute() else player.mute()
    }

    override fun setMediaItemArtwork(artworkData: ByteArray?) {
        val command = player.isCommandAvailable(Player.COMMAND_CHANGE_MEDIA_ITEMS)
        if (!command) {
            Log.w(LOGGER, "CANNOT UPDATE MEDIA ITEM COMMAND NOT AVAILABLE")
            return
        }
        val currentItem = player.currentMediaItem ?: return

        val metadataBuilder = currentItem.mediaMetadata.buildUpon()

        // update the item artwork according to the given config
        if (artworkData == null) metadataBuilder.setArtworkData(null, null)
        else metadataBuilder.setArtworkData(artworkData, MediaMetadata.PICTURE_TYPE_FRONT_COVER)

        val updatedItem = currentItem.buildUpon()
            .setMediaMetadata(metadataBuilder.build())
            .build()
        // replaces the current media item with updated metadata
        player.replaceMediaItem(player.currentMediaItemIndex, updatedItem)
    }

    override suspend fun preparePlayer(audio: AudioFileModel): Result<Boolean> {
        val command = player.isCommandAvailable(Player.COMMAND_SET_MEDIA_ITEM)
        if (!command) return Result.failure(SetPlayerCommandNotFound())

        return _lock.tryWithLock(this) {
            try {
                player.addListener(_listener)
                Log.d(LOGGER, "PLAYER LISTENER ADDED")
                // current mediaId is same as the file audioId
                val areMediaIdSame = player.currentMediaItem?.mediaId == audio.id.toString()

                if (areMediaIdSame) {
                    Log.d(LOGGER, "UPDATING PLAYER PARAMETERS")
                    // player media item is set so need to update the parameters
                    _listener.updateStateFromCurrentPlayerConfig()
                } else {
                    Log.i(LOGGER, "MEDIA ITEM FOR AUDIO_ID: ${audio.id}")
                    // normally adding the audio file to the player
                    addAudioItemToPlayer(audio)
                }
                // prepare the player if the state is idle
                if (player.playbackState == Player.STATE_IDLE) {
                    player.prepare()
                    Log.d(LOGGER, "PLAYER PREPARED AND READY TO PLAY AUDIO")
                }
                player.playbackState == Player.STATE_READY
            } catch (e: Exception) {
                when (e) {
                    is CancellationException -> throw e
                    is IllegalStateException -> Log.e(LOGGER, "PLAYER IS NOT CONFIGURED PROPERLY", e)
                }
                e.printStackTrace()
                return Result.failure(e)
            }
        }
    }


    override suspend fun pausePlayer() {
        val command = player.isCommandAvailable(Player.COMMAND_PLAY_PAUSE)
        if (!command) {
            Log.w(LOGGER, "PLAYER PLAY PAUSE COMMAND NOT FOUND")
            return
        }
        _lock.tryWithLock(this) {
            try {
                player.pause()
                Log.d(LOGGER, "PLAYER PAUSED")
            } catch (e: IllegalStateException) {
                Log.e(LOGGER, "PLAYER IS NOT CONFIGURED", e)
            }
        }
    }

    override suspend fun startOrResumePlayer() {
        val command = player.isCommandAvailable(Player.COMMAND_PLAY_PAUSE)
        if (!command) {
            Log.w(LOGGER, "PLAYER PLAY PAUSE COMMAND NOT FOUND")
            return
        }
        _lock.tryWithLock(this) {
            try {
                player.play()
                Log.d(LOGGER, "PLAYER RESUMED")
            } catch (e: IllegalStateException) {
                Log.e(LOGGER, "PLAYER IS NOT CONFIGURED", e)
            }
        }
    }

    override suspend fun stopPlayer() {
        val command = player.isCommandAvailable(Player.COMMAND_STOP)
        if (!command) return
        //  locking this w.r.t to this class
        _lock.tryWithLock(this) {
            try {
                player.stop()
                Log.d(LOGGER, "PLAYER STOPPED AND RESET")
            } catch (e: Exception) {
                when (e) {
                    is CancellationException -> throw e
                    is IllegalStateException -> Log.e(LOGGER, "PLAYER MAY NOT BE CONFIGURED", e)
                }
                e.printStackTrace()
            }
        }
    }

    override fun onSeekDuration(duration: Duration) {
        val command = player.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
        if (!command) {
            Log.w(LOGGER, "PLAYER SEEK IN MEDIA COMMAND NOT FOUND")
            return
        }
        val changedDuration = duration.inWholeMilliseconds
        if (changedDuration in 0..player.duration) {
            Log.d(LOGGER, "SEEK POSITION $duration")
            player.seekTo(changedDuration)
        }
    }

    override fun seekPlayerByNDuration(duration: Duration, rewind: Boolean) {
        val command = player.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
        if (!command) {
            Log.w(LOGGER, "PLAYER SEEK IN MEDIA COMMAND NOT FOUND")
            return
        }
        val amount = duration.inWholeMilliseconds.run {
            if (rewind) unaryMinus() else this
        }
        // check to ensure we are in limits are in total duration or is unset time
        val position = player.currentPosition.takeIf { it != C.TIME_UNSET && it >= 0L } ?: 0L
        val durationMs = player.duration.takeIf { it != C.TIME_UNSET && it > 0 }
        //  next simple look and seek to
        val seekPosition = (position + amount).coerceAtLeast(0L)
        val finalSeekPos = durationMs?.let { seekPosition.coerceAtMost(durationMs) } ?: seekPosition
        Log.d(LOGGER, "PLAYER SEEK TO $finalSeekPos")
        player.seekTo(finalSeekPos)
    }

    override fun cleanUp() {
        player.removeListener(_listener)
        Log.d(LOGGER, "REMOVED LISTENER FOR PLAYER")
    }

    private fun addAudioItemToPlayer(audio: AudioFileModel) {
        val mediaItem = audio.toMediaItem()
        // set this current media item
        player.apply {
            // set repeat mode off
            repeatMode = Player.REPEAT_MODE_OFF
            // set speed to 1f
            setPlaybackSpeed(1f)
            // volume normal
            volume = 1f
            // clear and set item
            clearMediaItems()
            setMediaItem(mediaItem)
        }
        Log.d(LOGGER, "MEDIA ITEM ADDED MEDIA COUNT:${player.mediaItemCount}")
        if (player.playbackState != Player.STATE_IDLE) {
            Log.d(LOGGER, "STOPPING PLAYER ")
            // if the player is not in idle state stop the player
            player.stop()
        }
    }

    companion object {
        private const val LOGGER = "AUDIO_FILE_PLAYER"
    }
}
