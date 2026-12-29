package com.eva.feature_simple_player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.player.domain.model.PlayerTrackData
import com.eva.player_shared.state.PlayerTrackUIState
import com.eva.simple_player.domain.SimpleAudioPlayer
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlin.time.Duration
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = SimplePlayerViewModelFactory::class)
internal class SimplePlayerViewModel @AssistedInject constructor(
    @Assisted private val uri: String,
    private val player: SimpleAudioPlayer,
    private val analyticsManager: AnalyticsManager,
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
        val track = trackData.value
        val event = if (track.current <= Duration.ZERO || track.current >= track.total) {
            AnalyticsEvent.PlaybackStarted
        } else {
            AnalyticsEvent.PlaybackResumed
        }
        player.startOrResumePlayer()
        analyticsManager.track(event = event, properties = mapOf(AnalyticsProperty.Source to "simple_player"))
    }

    private fun onPause() = viewModelScope.launch {
        if (!isPlaying.value) return@launch
        player.pausePlayer()
        analyticsManager.track(
            event = AnalyticsEvent.PlaybackPaused,
            properties = mapOf(AnalyticsProperty.Source to "simple_player"),
        )
    }

    override fun onCleared() {
        // is playing track analytics that we are not stoping it directly
        if (isPlaying.value) {
            analyticsManager.track(
                event = AnalyticsEvent.PlaybackStopped,
                properties = mapOf(AnalyticsProperty.Source to "simple_player"),
            )
        }
        player.cleanUp()
    }
}
