package com.eva.feature_player.viewmodel

import androidx.lifecycle.viewModelScope
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.billing.domain.BillingManager
import com.eva.billing.domain.awaitResolvedStatus
import com.eva.billing.domain.models.ProStatus
import com.eva.billing.naivgation.NavigateToProEvent
import com.eva.designsystem.viewmodel.AppViewModel
import com.eva.designsystem.viewmodel.UIEvents
import com.eva.feature_player.state.ControllerEvents
import com.eva.feature_player.state.PlayerEvents
import com.eva.navigation.ProFeature
import com.eva.player.domain.AudioFilePlayer
import com.eva.player.domain.model.PlayerMetaData
import com.eva.player.domain.model.PlayerPlayBackSpeed
import com.eva.player.domain.model.PlayerTrackData
import com.eva.player_shared.state.PlayerTrackUIState
import com.eva.recordings.domain.models.AudioFileModel
import com.eva.recordings.domain.provider.PlayerFileProvider
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlin.time.Duration
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = PlayerViewmodelFactory::class)
internal class AudioPlayerViewModel @AssistedInject constructor(
    @Assisted private val audioId: Long,
    @Assisted private val mediaURI: String?,
    private val fileProvider: PlayerFileProvider,
    private val player: AudioFilePlayer,
    private val analyticsManager: AnalyticsManager,
    private val billingManager: BillingManager,
) : AppViewModel() {

    private val _trackController = PlayerTrackUIState()

    private val _currentFile = MutableStateFlow<AudioFileModel?>(null)
    private val _currentFileDistinctById = _currentFile
        .filterNotNull()
        .distinctUntilChangedBy { it.id }

    private var artworkData: ByteArray? = null

    val playerMetaData = player.playerMetaDataFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = PlayerMetaData(),
        )

    val isPlayerPlaying = player.isPlaying
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = false,
        )

    val trackData = _trackController.controllablePlayerTrackData(player.trackInfoAsFlow)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PlayerTrackData(),
        )

    val isControllerReady = player.isControllerReady
        .onStart {
            setAudioModel()
            setControllerIfReady()
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = false,
        )

    val isArtworkLocked: StateFlow<Boolean> = billingManager.proStatus
        .map { status -> billingManager.isBillingAvailable && status == ProStatus.LOCKED }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = billingManager.isBillingAvailable && billingManager.proStatus.value == ProStatus.LOCKED,
        )

    val proNavEvent: SharedFlow<NavigateToProEvent<Unit>>
        field = MutableSharedFlow<NavigateToProEvent<Unit>>(extraBufferCapacity = 1)

    override val uiEvent: SharedFlow<UIEvents>
        field = MutableSharedFlow<UIEvents>()

    private var _controllerSetUp: Job? = null
    private var _isArtworkGatePending = false

    fun onControllerEvents(event: ControllerEvents) {
        when (event) {
            is ControllerEvents.OnAddController -> {
                _controllerSetUp = viewModelScope.launch { player.prepareController(event.audioId) }
            }

            ControllerEvents.OnRemoveController -> {
                val track = trackData.value
                val isActiveOrProgressed = isPlayerPlaying.value ||
                    (track.current > Duration.ZERO && track.current < track.total)
                if (isActiveOrProgressed) {
                    analyticsManager.track(
                        event = AnalyticsEvent.PlaybackStopped,
                        properties = mapOf(AnalyticsProperty.Source to "player"),
                    )
                }
                _controllerSetUp?.cancel()
                player.cleanUp()
            }
        }
    }

    fun onPlayerEvents(event: PlayerEvents) {
        when (event) {
            PlayerEvents.OnPausePlayer -> viewModelScope.launch {
                player.pausePlayer()
                analyticsManager.track(
                    event = AnalyticsEvent.PlaybackPaused,
                    properties = mapOf(AnalyticsProperty.Source to "player"),
                )
            }

            PlayerEvents.OnStartPlayer -> viewModelScope.launch {
                val track = trackData.value
                val isStarted = track.current <= Duration.ZERO || track.current >= track.total
                player.startOrResumePlayer()
                analyticsManager.track(
                    event = if (isStarted) AnalyticsEvent.PlaybackStarted
                    else AnalyticsEvent.PlaybackResumed,
                    properties = mapOf(AnalyticsProperty.Source to "player"),
                )
            }

            is PlayerEvents.OnForwardByNDuration -> {
                player.seekPlayerByNDuration(duration = event.duration)
                analyticsManager.track(
                    event = AnalyticsEvent.PlaybackSeeked,
                    properties = mapOf(AnalyticsProperty.Action to "forward"),
                )
            }

            is PlayerEvents.OnRewindByNDuration -> {
                player.seekPlayerByNDuration(duration = event.duration, rewind = true)
                analyticsManager.track(
                    event = AnalyticsEvent.PlaybackSeeked,
                    properties = mapOf(AnalyticsProperty.Action to "rewind"),
                )
            }

            is PlayerEvents.OnPlayerSpeedChange -> {
                player.setPlayBackSpeed(event.speed)
                analyticsManager.track(
                    event = AnalyticsEvent.PlaybackSpeedChanged,
                    properties = mapOf(AnalyticsProperty.Speed to event.speed.analyticsName()),
                )
            }

            is PlayerEvents.OnRepeatModeChange -> {
                player.setPlayLooping(event.canRepeat)
                analyticsManager.track(
                    event = AnalyticsEvent.PlaybackRepeatModeToggled,
                    properties = mapOf(AnalyticsProperty.Enabled to event.canRepeat),
                )
            }

            PlayerEvents.OnMutePlayer -> {
                val isEnabled = !playerMetaData.value.isMuted
                player.onMuteDevice()
                analyticsManager.track(
                    event = AnalyticsEvent.PlaybackMuteToggled,
                    properties = mapOf(AnalyticsProperty.Enabled to isEnabled),
                )
            }

            //seeking the player
            is PlayerEvents.OnSeekingPlayer -> viewModelScope.launch {
                _trackController.onSliderValueChange(event.amount)
            }

            PlayerEvents.OnSeekEndPlayer -> viewModelScope.launch {
                _trackController.onInteractionFinished(
                    onSeekComplete = {
                        player.onSeekDuration(it)
                        analyticsManager.track(
                            event = AnalyticsEvent.PlaybackSeeked,
                            properties = mapOf(AnalyticsProperty.Action to "slider"),
                        )
                    },
                )
            }
        }
    }

    fun onUpdateArtwork(artworkData: ByteArray?) {
        this.artworkData = artworkData
        player.setMediaItemArtwork(artworkData)
    }

    fun onEditArtwork() = viewModelScope.launch {
        if (_isArtworkGatePending) return@launch
        try {
            val status = if (!billingManager.isBillingAvailable) ProStatus.UNLOCKED
            else billingManager.awaitResolvedStatus()

            val event = if (billingManager.isBillingAvailable && status == ProStatus.LOCKED)
                NavigateToProEvent.OpenFeatureExplainer(ProFeature.ARTWORK)
            else NavigateToProEvent.OpenProFeature(Unit)
            proNavEvent.emit(event)
        } finally {
            _isArtworkGatePending = false
        }
    }

    private fun setControllerIfReady() {
        combine(player.isControllerReady, _currentFileDistinctById) { connected, fileModel ->
            if (!connected) return@combine

            val result = player.preparePlayer(fileModel)
            result.onFailure { error ->
                analyticsManager.track(
                    event = AnalyticsEvent.PlaybackFailed,
                    properties = mapOf(AnalyticsProperty.Reason to "prepare_failed"),
                )
                val message = error.message ?: ""
                uiEvent.emit(UIEvents.ShowSnackBar(message))
            }
            if (result.isSuccess) player.setMediaItemArtwork(artworkData)
        }.catch { _ -> uiEvent.tryEmit(UIEvents.ShowSnackBar("Failed to setup player")) }
            .launchIn(viewModelScope)
    }


    private fun setAudioModel() = viewModelScope.launch {
        val result = if (mediaURI != null) fileProvider.getAudioFileFromUri(mediaURI)
        else fileProvider.getAudioFileFromId(audioId)

        val file = result.getOrNull() ?: return@launch
        // error is not captured here
        _currentFile.update { file }
    }


    private fun PlayerPlayBackSpeed.analyticsName(): String = when (this) {
        PlayerPlayBackSpeed.VerySlow -> "very_slow"
        PlayerPlayBackSpeed.Slow -> "slow"
        PlayerPlayBackSpeed.Normal -> "normal"
        PlayerPlayBackSpeed.Fast -> "fast"
        PlayerPlayBackSpeed.VeryFast -> "very_fast"
        PlayerPlayBackSpeed.VeryVeryFast -> "very_very_fast"
        is PlayerPlayBackSpeed.CustomSpeed -> "custom"
    }

    override fun onCleared() {
        // cleanup for controller
        _controllerSetUp?.cancel()
        player.cleanUp()
    }
}
