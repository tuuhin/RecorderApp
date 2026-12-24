package com.eva.feature_simple_player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eva.player.domain.model.PlayerTrackData
import com.eva.player_shared.state.PlayerTrackUIState
import com.eva.simple_player.domain.SimpleAudioPlayer
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = SimplePlayerViewModelFactory::class)
internal class SimplePlayerViewModel @AssistedInject constructor(
    @Assisted private val uri: String,
    private val player: SimpleAudioPlayer,
) : ViewModel() {

    private val trackUIState = PlayerTrackUIState()

    val isPlaying = player.isPlaying
        .onStart { player.prepareAudioFile(uri) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = false,
        )

    val trackData = trackUIState.controllablePlayerTrackData(player.trackInfoAsFlow)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = PlayerTrackData(),
        )


    fun onEvent(event: SimplePlayerSheetEvents) = viewModelScope.launch {
        when (event) {
            SimplePlayerSheetEvents.OnPlay -> onPlay()
            SimplePlayerSheetEvents.OnPause -> onPause()
            is SimplePlayerSheetEvents.OnSeek -> trackUIState.onSliderValueChange(event.duration)
            SimplePlayerSheetEvents.OnSeekEnd -> trackUIState.onInteractionFinished { duration ->
                player.onSeekDuration(duration)
            }
        }
    }

    private fun onPlay() = viewModelScope.launch {
        if (isPlaying.value) return@launch
        player.startOrResumePlayer()
    }

    private fun onPause() = viewModelScope.launch {
        if (!isPlaying.value) return@launch
        player.pausePlayer()
    }

    override fun onCleared() {
        player.cleanUp()
    }
}
