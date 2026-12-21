package com.eva.feature_recordings.recordings.composables

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eva.feature_recordings.R
import com.eva.designsystem.R as UiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecordingScreenFloatingActionBar(
    onItemDelete: () -> Unit,
    isVisible: Boolean,
    modifier: Modifier = Modifier,
    showRename: Boolean = false,
    isSelectedRecordingsIsFav: Boolean = false,
    onRename: () -> Unit = {},
    onMoveToCategory: () -> Unit = {},
    onShareSelected: () -> Unit = {},
    onSaveSelected: () -> Unit = {},
    onStarItem: () -> Unit = {},
) {
    val motionScheme = MaterialTheme.motionScheme

    val vibrantColors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(
        toolbarContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        toolbarContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        fabContainerColor = MaterialTheme.colorScheme.primary,
        fabContentColor = MaterialTheme.colorScheme.onPrimary,
    )

    val buttonSize = IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide)

    val renameTransition = updateTransition(targetState = showRename, label = "Rename action visibility")
    val renameButtonProgress = renameTransition.animateFloat(
        transitionSpec = {
            if (targetState) motionScheme.defaultSpatialSpec()
            else motionScheme.fastSpatialSpec()
        },
        label = "Rename action width",
    ) { visible -> if (visible) 1f else 0f }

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
            animationSpec = motionScheme.defaultSpatialSpec(),
            floatingActionButton = {
                DeleteTrashFloatingActionBar(
                    onDelete = onItemDelete,
                    containerColor = vibrantColors.fabContainerColor,
                    contentColor = vibrantColors.fabContentColor,
                )
            },
            modifier = Modifier,
        ) {
            ExtendedToolbarActions(onMoveToCategory = onMoveToCategory, onSaveSelected = onSaveSelected)
            Box(
                modifier = Modifier
                    .clipToBounds()
                    .animatedWidth(
                        progress = { renameButtonProgress.value },
                        fullWidth = buttonSize.width,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                this@HorizontalFloatingToolbar.AnimatedVisibility(
                    visible = showRename,
                    enter = scaleIn(motionScheme.defaultSpatialSpec(), initialScale = .8f) +
                        fadeIn(motionScheme.defaultEffectsSpec()),
                    exit = scaleOut(motionScheme.fastSpatialSpec(), targetScale = .8f) +
                        fadeOut(motionScheme.fastEffectsSpec()),
                ) {
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                            TooltipAnchorPosition.Above,
                        ),
                        tooltip = {
                            PlainTooltip {
                                Text(text = stringResource(id = R.string.rename_recording_action))
                            }
                        },
                        state = rememberTooltipState(),
                    ) {
                        IconButton(
                            onClick = onRename,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(buttonSize),
                            shapes = IconButtonDefaults.shapes(
                                shape = IconButtonDefaults.extraSmallRoundShape,
                                pressedShape = IconButtonDefaults.extraSmallPressedShape,
                            ),
                        ) {
                            Icon(
                                painter = painterResource(UiR.drawable.ic_rename),
                                contentDescription = stringResource(id = R.string.rename_recording_action),
                            )
                        }
                    }
                }
            }
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                    TooltipAnchorPosition.Above,
                ),
                tooltip = {
                    PlainTooltip {
                        Text(text = stringResource(id = R.string.action_share))
                    }
                },
                state = rememberTooltipState(),
            ) {
                IconButton(
                    onClick = onShareSelected,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide)),
                    shapes = IconButtonDefaults.shapes(
                        shape = IconButtonDefaults.extraSmallRoundShape,
                        pressedShape = IconButtonDefaults.extraSmallPressedShape,
                    ),
                ) {
                    Icon(
                        painter = painterResource(UiR.drawable.ic_share),
                        contentDescription = stringResource(id = R.string.action_share),
                    )
                }
            }
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                    TooltipAnchorPosition.Above,
                ),
                tooltip = {
                    PlainTooltip {
                        Text(text = stringResource(id = UiR.string.menu_option_favourite))
                    }
                },
                state = rememberTooltipState(),
            ) {
                IconButton(
                    onClick = onStarItem,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide)),
                    shapes = IconButtonDefaults.shapes(
                        shape = IconButtonDefaults.extraSmallRoundShape,
                        pressedShape = IconButtonDefaults.extraSmallPressedShape,
                    ),
                ) {

                    Icon(
                        painter = if (isSelectedRecordingsIsFav)
                            painterResource(UiR.drawable.ic_star_filled)
                        else painterResource(UiR.drawable.ic_star_outlined),
                        contentDescription = stringResource(id = UiR.string.menu_option_favourite),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExtendedToolbarActions(
    onMoveToCategory: () -> Unit,
    onSaveSelected: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showOverflowMenu by rememberSaveable() { mutableStateOf(false) }

    Box(modifier = modifier) {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                TooltipAnchorPosition.Above,
            ),
            tooltip = {
                PlainTooltip {
                    Text(text = stringResource(id = UiR.string.menu_more_option))
                }
            },
            state = rememberTooltipState(),
        ) {
            IconButton(
                onClick = { showOverflowMenu = true },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide)),
                shapes = IconButtonDefaults.shapes(
                    shape = IconButtonDefaults.extraSmallRoundShape,
                    pressedShape = IconButtonDefaults.extraSmallPressedShape,
                ),
                colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = stringResource(id = UiR.string.menu_more_option),
                )
            }
        }
        DropdownMenu(
            expanded = showOverflowMenu,
            onDismissRequest = { showOverflowMenu = false },
            shape = MaterialTheme.shapes.extraLarge,
        ) {
            DropdownMenuItem(
                text = { Text(text = stringResource(id = R.string.menu_option_categories)) },
                onClick = {
                    showOverflowMenu = false
                    onMoveToCategory()
                },
                leadingIcon = {
                    Icon(
                        painter = painterResource(UiR.drawable.ic_folder),
                        contentDescription = stringResource(id = R.string.menu_option_categories),
                    )
                },
            )
            DropdownMenuItem(
                text = { Text(text = stringResource(id = R.string.action_export_to_folder)) },
                onClick = {
                    showOverflowMenu = false
                    onSaveSelected()
                },
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_save_as),
                        contentDescription = stringResource(id = R.string.action_export_to_folder),
                    )
                },
            )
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
    var showDialog by remember { mutableStateOf(false) }

    if (showDialog)
        AlertDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete()
                        showDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        containerColor = MaterialTheme.colorScheme.primary,
                    ),
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight),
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
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight),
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
            title = { Text(text = stringResource(id = R.string.recording_trash_dialog_title)) },
            text = { Text(text = stringResource(id = R.string.recording_trash_dialog_text)) },
            icon = {
                Icon(
                    painter = painterResource(id = R.drawable.ic_eraser),
                    contentDescription = stringResource(id = UiR.string.recording_action_trash),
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
