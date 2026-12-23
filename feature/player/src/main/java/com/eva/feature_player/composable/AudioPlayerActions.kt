package com.eva.feature_player.composable

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_player.R
import com.eva.player.domain.model.PlayerMetaData
import com.eva.player.domain.model.PlayerPlayBackSpeed
import com.eva.player.domain.model.PlayerState
import com.eva.player_shared.composables.AnimatedPlayPauseButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AudioPlayerActions(
    playerMetaData: PlayerMetaData,
    onPause: () -> Unit,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
    onRepeatModeChange: (Boolean) -> Unit = {},
    onMuteStream: () -> Unit = {},
    onForward: () -> Unit = {},
    onRewind: () -> Unit = {},
    isControllerReady: Boolean = true,
    isPlayerPlaying: Boolean = true,
    onSpeedSelected: (PlayerPlayBackSpeed) -> Unit = {},
    shape: Shape = MaterialTheme.shapes.extraLarge,
    color: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    contentColor: Color = contentColorFor(backgroundColor = color),
) {
    var openPlayBackSpeedBottomSheet by remember { mutableStateOf(false) }

    PlayerPlayBackSpeedSelectorSheet(
        isShown = openPlayBackSpeedBottomSheet,
        onDismiss = { openPlayBackSpeedBottomSheet = false },
        selectedSpeed = playerMetaData.playBackSpeed,
        onSpeedSelected = onSpeedSelected,
    )


    Surface(
        modifier = modifier,
        shape = shape,
        color = color,
        contentColor = contentColor,
    ) {
        Column(
            modifier = Modifier.padding(all = dimensionResource(id = R.dimen.player_actions_padding)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PlayerSecondaryActionsRow(
                isRepeating = playerMetaData.isRepeating,
                isMuted = playerMetaData.isMuted,
                isActionEnabled = isControllerReady,
                playBackSpeed = playerMetaData.playBackSpeed,
                onMuteStream = onMuteStream,
                onRepeatModeChange = { onRepeatModeChange(!playerMetaData.isRepeating) },
                onShowSpeedSelector = { openPlayBackSpeedBottomSheet = true },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom,
            ) {
                PlayerSeekAction(
                    iconRes = R.drawable.ic_fast_rewind,
                    label = stringResource(id = R.string.player_fast_rewind),
                    contentDescription = stringResource(id = R.string.player_fast_rewind),
                    onClick = onRewind,
                    enabled = isControllerReady,
                )
                AnimatedPlayPauseButton(
                    isPlaying = isPlayerPlaying,
                    enabled = isControllerReady,
                    onPause = onPause,
                    onPlay = onPlay,
                    iconSize = IconButtonDefaults.largeIconSize,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(IconButtonDefaults.largeContainerSize(IconButtonDefaults.IconButtonWidthOption.Uniform)),
                )
                PlayerSeekAction(
                    iconRes = R.drawable.ic_fast_forward,
                    label = stringResource(id = R.string.player_fast_forward),
                    contentDescription = stringResource(id = R.string.player_fast_forward),
                    onClick = onForward,
                    enabled = isControllerReady,
                )
            }
        }
    }
}

@Composable
private fun PlayerSeekAction(
    @DrawableRes iconRes: Int,
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FilledTonalIconButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onClick()
            },
            enabled = enabled,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
            ),
            shapes = IconButtonDefaults.shapes(
                shape = IconButtonDefaults.standardShape,
                pressedShape = IconButtonDefaults.mediumPressedShape,
            ),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(IconButtonDefaults.mediumContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide)),
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = contentDescription,
                modifier = Modifier.size(IconButtonDefaults.mediumIconSize),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLargeEmphasized,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}


@PreviewLightDark
@Composable
private fun AudioPlayerActionsPreview() = RecorderAppTheme {
    AudioPlayerActions(
        playerMetaData = PlayerMetaData(playerState = PlayerState.PLAYER_READY),
        onPlay = {},
        onPause = {},
    )
}
