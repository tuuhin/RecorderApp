package com.eva.feature_player.composable

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ButtonGroupScope
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonColors
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.eva.feature_player.R
import com.eva.player.domain.model.PlayerPlayBackSpeed

@Composable
internal fun PlayerSecondaryActionsRow(
    isRepeating: Boolean,
    isMuted: Boolean,
    onMuteStream: () -> Unit,
    onRepeatModeChange: () -> Unit,
    onShowSpeedSelector: () -> Unit,
    modifier: Modifier = Modifier,
    playBackSpeed: PlayerPlayBackSpeed = PlayerPlayBackSpeed.VeryFast,
    isActionEnabled: Boolean = true,
) {
    val interactionSources = remember { List(3) { MutableInteractionSource() } }
    val haptics = LocalHapticFeedback.current

    val toggleColors = ToggleButtonDefaults.colors(
        checkedContainerColor = MaterialTheme.colorScheme.primary,
        checkedContentColor = MaterialTheme.colorScheme.onPrimary,
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    )

    val layoutDirection = LocalLayoutDirection.current
    val compressionLimit = ButtonDefaults.ContentPadding.calculateStartPadding(layoutDirection)

    val leadingButton = ButtonGroupDefaults.connectedLeadingButtonShapes()
    val middleButton = ButtonGroupDefaults.connectedMiddleButtonShapes()
    val lastButton = ButtonGroupDefaults.connectedTrailingButtonShapes()

    ButtonGroup(
        overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(it) },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
    ) {
        playerActionButton(
            checked = isMuted,
            onClick = {
                val feedback = if (isMuted) HapticFeedbackType.ToggleOff
                else HapticFeedbackType.ToggleOn
                haptics.performHapticFeedback(feedback)
                onMuteStream()
            },
            enabled = isActionEnabled,
            colors = toggleColors,
            shapes = leadingButton,
            interactionSource = interactionSources[0],
            compressionLimit = compressionLimit,
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_mute_stream),
                contentDescription = null,
                modifier = Modifier.size(ToggleButtonDefaults.IconSize),
            )
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text(
                text = stringResource(id = R.string.player_action_mute),
                maxLines = 1,
                softWrap = false,
                style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
            )
        }

        playerActionButton(
            checked = isRepeating,
            onClick = {
                val feedback = if (isRepeating) HapticFeedbackType.ToggleOff
                else HapticFeedbackType.ToggleOn
                haptics.performHapticFeedback(feedback)
                onRepeatModeChange()
            },
            enabled = isActionEnabled,
            colors = toggleColors,
            shapes = middleButton,
            interactionSource = interactionSources[1],
            compressionLimit = compressionLimit,
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_repeat),
                contentDescription = null,
                modifier = Modifier.size(ToggleButtonDefaults.IconSize),
            )
            Spacer(modifier = Modifier.width(ToggleButtonDefaults.IconSpacing))
            Text(
                text = stringResource(id = R.string.player_action_repeat),
                maxLines = 1,
                softWrap = false,
                style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
            )
        }


        playerActionButton(
            checked = false,
            onClick = onShowSpeedSelector,
            enabled = isActionEnabled,
            colors = toggleColors,
            shapes = lastButton,
            interactionSource = interactionSources[2],
            compressionLimit = compressionLimit,

            ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(
                        R.string.player_playback_speed,
                        playBackSpeed.speed,
                    ),
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    text = stringResource(id = R.string.player_action_speed),
                    style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}


private fun ButtonGroupScope.playerActionButton(
    checked: Boolean,
    onClick: () -> Unit,
    enabled: Boolean,
    colors: ToggleButtonColors,
    shapes: ToggleButtonShapes,
    compressionLimit: Dp,
    interactionSource: MutableInteractionSource,
    content: @Composable RowScope.() -> Unit,
) {
    customItem(
        buttonGroupContent = {
            ToggleButton(
                checked = checked,
                onCheckedChange = { onClick() },
                enabled = enabled,
                colors = colors,
                shapes = shapes,
                interactionSource = interactionSource,
                modifier = Modifier
                    .animateWidth(
                        interactionSource = interactionSource,
                        compressionLimit = compressionLimit,
                    )
                    .weight(1f)
                    .fillMaxHeight(),
                content = content,
            )
        },
        menuContent = {},
    )
}
