package com.eva.simple_player.domain

import com.eva.player.domain.model.PlayerTrackData
import kotlin.time.Duration
import kotlinx.coroutines.flow.Flow

interface SimpleAudioPlayer {

    val isPlaying: Flow<Boolean>

    val trackInfoAsFlow: Flow<PlayerTrackData>

    fun onSeekDuration(duration: Duration)

    suspend fun prepareAudioFile(uri: String)

    suspend fun pausePlayer()

    suspend fun startOrResumePlayer()

    suspend fun stopPlayer()

    fun cleanUp()
}
