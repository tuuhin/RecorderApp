package com.eva.feature_recorder.composable

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.eva.feature_recorder.R
import com.eva.designsystem.R as UiR


@Composable
internal fun RecorderPausePlayAction(
    showPausedAction: Boolean,
    onResume: () -> Unit,
    onPause: () -> Unit,
    onCancel: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {

    val motionScheme = MaterialTheme.motionScheme
    val haptics = LocalHapticFeedback.current

    var showCancelDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }


    CancelRecordingDialog(
        showDialog = showCancelDialog,
        onDismiss = { showCancelDialog = false },
        onDiscard = onCancel,
    )

    SaveRecordingDialog(
        showDialog = showSaveDialog,
        onDismiss = { showSaveDialog = false },
        onSave = onStop,
    )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        IconButton(
            onClick = {
                val feedback = if (showPausedAction) HapticFeedbackType.Confirm
                else HapticFeedbackType.ToggleOff
                haptics.performHapticFeedback(feedback)
                if (showPausedAction) onResume() else onPause()
            },
            enabled = enabled,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.tertiary,
                contentColor = MaterialTheme.colorScheme.onTertiary,
            ),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .minimumInteractiveComponentSize()
                .size(IconButtonDefaults.mediumContainerSize(IconButtonDefaults.IconButtonWidthOption.Uniform)),
            shapes = IconButtonDefaults.shapes(
                shape = IconButtonDefaults.standardShape,
                pressedShape = IconButtonDefaults.mediumPressedShape,
            ),
        ) {
            AnimatedContent(
                targetState = showPausedAction,
                transitionSpec = {
                    fadeIn(animationSpec = motionScheme.slowEffectsSpec()) + scaleIn(
                        animationSpec = motionScheme.defaultSpatialSpec(),
                    ) togetherWith fadeOut(animationSpec = motionScheme.fastEffectsSpec()) + scaleOut(
                        animationSpec = motionScheme.fastEffectsSpec(),
                    ) using SizeTransform(clip = false)
                },
                modifier = Modifier.align(Alignment.Center),
                label = "Pause Play Action Animation",
            ) { isPaused ->
                if (isPaused) {
                    Icon(
                        painter = painterResource(id = UiR.drawable.ic_play),
                        contentDescription = stringResource(id = R.string.action_play),
                        modifier = Modifier.size(IconButtonDefaults.mediumIconSize),
                    )
                } else {

                    Icon(
                        painter = painterResource(id = UiR.drawable.ic_pause),
                        contentDescription = stringResource(id = R.string.action_paused),
                        modifier = Modifier.size(IconButtonDefaults.mediumIconSize),
                    )
                }
            }
        }


        IconButton(
            onClick = {
                onPause()
                showCancelDialog = true
            },
            enabled = enabled,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
            ),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .minimumInteractiveComponentSize()
                .size(IconButtonDefaults.mediumContainerSize(IconButtonDefaults.IconButtonWidthOption.Uniform)),
            shapes = IconButtonDefaults.shapes(
                shape = IconButtonDefaults.standardShape,
                pressedShape = IconButtonDefaults.mediumPressedShape,
            ),
        ) {
            Icon(
                painter = painterResource(id = UiR.drawable.ic_close),
                contentDescription = stringResource(id = UiR.string.recorder_action_cancel),
                modifier = Modifier.size(IconButtonDefaults.mediumIconSize),
            )
        }

        IconButton(
            onClick = {
                onPause()
                showSaveDialog = true
            },
            enabled = enabled,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .minimumInteractiveComponentSize()
                .size(IconButtonDefaults.mediumContainerSize(IconButtonDefaults.IconButtonWidthOption.Uniform)),
            shapes = IconButtonDefaults.shapes(
                shape = IconButtonDefaults.standardShape,
                pressedShape = IconButtonDefaults.mediumPressedShape,
            ),
        ) {
            Icon(
                painter = painterResource(id = UiR.drawable.ic_stop),
                contentDescription = stringResource(id = UiR.string.recorder_action_stop),
                modifier = Modifier.size(IconButtonDefaults.mediumIconSize),
            )
        }
    }
}
