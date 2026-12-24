package com.eva.feature_recordings.bin.composables

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eva.feature_recordings.R
import com.eva.designsystem.R as UiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecordingsBinScreenFloatingActionBar(
    onSelectAll: () -> Unit,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
    isVisible: Boolean,
    modifier: Modifier = Modifier,
    isAllSelected: Boolean = false,
) {
    val haptics = LocalHapticFeedback.current

    val motionScheme = MaterialTheme.motionScheme
    val vibrantColors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(
        toolbarContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        toolbarContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        fabContainerColor = MaterialTheme.colorScheme.primary,
        fabContentColor = MaterialTheme.colorScheme.onPrimary,
    )

    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(animationSpec = motionScheme.defaultEffectsSpec()) { height -> height } + scaleIn(
            transformOrigin = TransformOrigin(.5f, 1f),
            animationSpec = motionScheme.defaultEffectsSpec(),
        ),
        exit = slideOutVertically(motionScheme.slowEffectsSpec()) { height -> height } +
            scaleOut(transformOrigin = TransformOrigin(.5f, 1f)),
        modifier = modifier.offset(y = -FloatingToolbarDefaults.ScreenOffset),
    ) {
        HorizontalFloatingToolbar(
            expanded = true,
            colors = vibrantColors,
            floatingActionButton = {
                DeleteTrashFloatingActionBar(
                    onDelete = onDelete,
                    containerColor = vibrantColors.fabContainerColor,
                    contentColor = vibrantColors.fabContentColor,
                )
            },
        ) {
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                tooltip = {
                    PlainTooltip {
                        Text(text = stringResource(if (isAllSelected) R.string.deselect_recordings_action else R.string.select_all_action))
                    }
                },
                state = rememberTooltipState(),
            ) {
                IconButton(
                    onClick = {
                        val feedback = if (isAllSelected) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn
                        haptics.performHapticFeedback(feedback)
                        onSelectAll()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide)),
                    shapes = IconButtonDefaults.shapes(
                        shape = IconButtonDefaults.extraSmallRoundShape,
                        pressedShape = IconButtonDefaults.extraSmallPressedShape,
                    ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_done_all),
                        contentDescription = stringResource(if (isAllSelected) R.string.deselect_recordings_action else R.string.select_all_action),
                    )
                }
            }
            RestoreTrashButton(onRestore = onRestore)
        }
    }
}


@Composable
private fun DeleteTrashFloatingActionBar(
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
) {
    var showDialog by rememberSaveable { mutableStateOf(false) }

    if (showDialog)
        AlertDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete()
                        showDialog = false
                    },
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight, false),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    shapes = ButtonDefaults.shapes(
                        shape = ButtonDefaults.shape,
                        pressedShape = ButtonDefaults.pressedShape,
                    ),
                ) {
                    Text(
                        text = stringResource(id = UiR.string.recording_action_delete),
                        style = ButtonDefaults.textStyleFor(ButtonDefaults.ExtraSmallContainerHeight),
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDialog = false },
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight, false),
                    shapes = ButtonDefaults.shapes(
                        shape = ButtonDefaults.shape,
                        pressedShape = ButtonDefaults.pressedShape,
                    ),
                ) {
                    Text(
                        text = stringResource(id = UiR.string.action_cancel),
                        style = ButtonDefaults.textStyleFor(ButtonDefaults.ExtraSmallContainerHeight),
                    )
                }
            },
            title = { Text(text = stringResource(id = R.string.recording_permanent_delete_dialog_title)) },
            text = { Text(text = stringResource(id = R.string.recording_permanent_delete_dialog_text)) },
            icon = {
                Icon(
                    painter = painterResource(id = UiR.drawable.ic_delete),
                    contentDescription = stringResource(UiR.string.recording_action_delete),
                )
            },
        )

    FloatingToolbarDefaults.VibrantFloatingActionButton(
        onClick = { showDialog = true },
        containerColor = containerColor,
        contentColor = contentColor,
        modifier = modifier,
    ) {
        Icon(
            painter = painterResource(id = UiR.drawable.ic_delete),
            contentDescription = stringResource(id = UiR.string.recording_action_delete),
            modifier = Modifier.size(28.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RestoreTrashButton(
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
) {

    var showRestoreItemDialog by rememberSaveable { mutableStateOf(false) }

    if (showRestoreItemDialog)
        AlertDialog(
            onDismissRequest = { showRestoreItemDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRestore()
                        showRestoreItemDialog = false
                    },
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight, false),
                    shapes = ButtonDefaults.shapes(
                        shape = ButtonDefaults.shape,
                        pressedShape = ButtonDefaults.pressedShape,
                    ),
                ) {
                    Text(
                        text = stringResource(id = R.string.recording_action_restore),
                        style = ButtonDefaults.textStyleFor(ButtonDefaults.ExtraSmallContainerHeight),
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRestoreItemDialog = false },
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight, false),
                    shapes = ButtonDefaults.shapes(
                        shape = ButtonDefaults.shape,
                        pressedShape = ButtonDefaults.pressedShape,
                    ),
                ) {
                    Text(
                        text = stringResource(id = UiR.string.action_cancel),
                        style = ButtonDefaults.textStyleFor(ButtonDefaults.ExtraSmallContainerHeight),
                    )
                }
            },
            title = { Text(text = stringResource(id = R.string.recording_restore_dialog_title)) },
            text = { Text(text = stringResource(id = R.string.recording_restore_dialog_text)) },
            icon = {
                Icon(
                    painter = painterResource(id = R.drawable.ic_restore),
                    stringResource(id = R.string.recordings_restore_action),
                )
            },
        )


    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            PlainTooltip {
                Text(text = stringResource(id = R.string.recordings_restore_action))
            }
        },
        state = rememberTooltipState(),
    ) {
        IconButton(
            onClick = { showRestoreItemDialog = true },
            modifier = modifier
                .minimumInteractiveComponentSize()
                .size(IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide)),
            shapes = IconButtonDefaults.shapes(
                shape = IconButtonDefaults.extraSmallRoundShape,
                pressedShape = IconButtonDefaults.mediumRoundShape,
            ),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_restore_simple),
                contentDescription = stringResource(id = R.string.recordings_restore_action),
            )
        }
    }
}
