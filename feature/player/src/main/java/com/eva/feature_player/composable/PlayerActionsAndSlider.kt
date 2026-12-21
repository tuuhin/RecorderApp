package com.eva.feature_player.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.feature_player.state.PlayerEvents
import com.eva.player.domain.model.PlayerMetaData
import com.eva.player.domain.model.PlayerTrackData
import com.eva.player_shared.composables.PlayerTrackSlider2
import com.eva.designsystem.theme.RecorderAppTheme
import kotlin.time.Duration.Companion.minutes

@Composable
internal fun PlayerActionsAndSlider(
	metaData: PlayerMetaData,
	trackData: () -> PlayerTrackData,
	onPlayerAction: (PlayerEvents) -> Unit,
	modifier: Modifier = Modifier,
	isControllerSet: Boolean = true,
	isPlayerPlaying: Boolean = true,
    containerShape: Shape = MaterialTheme.shapes.extraLargeIncreased,
	containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
	contentColor: Color = contentColorFor(backgroundColor = containerColor),
) {
	Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
		PlayerTrackSlider2(
			trackData = trackData,
			onSeek = { amount -> onPlayerAction(PlayerEvents.OnSeekingPlayer(amount)) },
			onSeekEnd = { onPlayerAction(PlayerEvents.OnSeekEndPlayer) },
			enabled = isControllerSet
		)
		AudioPlayerActions(
			playerMetaData = metaData,
			isControllerReady = isControllerSet,
			isPlayerPlaying = isPlayerPlaying,
			onPlay = { onPlayerAction(PlayerEvents.OnStartPlayer) },
			onPause = { onPlayerAction(PlayerEvents.OnPausePlayer) },
			onMuteStream = { onPlayerAction(PlayerEvents.OnMutePlayer) },
			onRepeatModeChange = { onPlayerAction(PlayerEvents.OnRepeatModeChange(it)) },
			onRewind = { onPlayerAction(PlayerEvents.OnRewindByNDuration()) },
			onForward = { onPlayerAction(PlayerEvents.OnForwardByNDuration()) },
			onSpeedSelected = { onPlayerAction(PlayerEvents.OnPlayerSpeedChange(it)) },
			color = containerColor,
			shape = containerShape,
			contentColor = contentColor,
		)
        Spacer(modifier = Modifier.height(4.dp))
	}
}

@PreviewLightDark
@Composable
private fun PlayerActionsAndSliderPreview() = RecorderAppTheme {
	Surface {
		PlayerActionsAndSlider(
			metaData = PlayerMetaData(),
			trackData = { PlayerTrackData(total = 2.minutes) },
			isPlayerPlaying = true,
			onPlayerAction = {},
			modifier = Modifier.padding(12.dp)
		)
	}
}
