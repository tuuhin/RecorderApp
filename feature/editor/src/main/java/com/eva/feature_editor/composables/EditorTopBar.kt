package com.eva.feature_editor.composables

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.eva.feature_editor.undoredo.UndoRedoState
import com.eva.designsystem.R as UiR
import com.eva.feature_editor.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditorTopBar(
    onExport: () -> Unit,
    modifier: Modifier = Modifier,
    navigation: @Composable () -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
    isActionsEnabled: Boolean = true,
    isEditingEnabled: Boolean = true,
    state: UndoRedoState = UndoRedoState(),
    onUndoAction: () -> Unit = {},
    onRedoAction: () -> Unit = {},
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(),
) {
    var showDropDown by remember { mutableStateOf(false) }
    val menuBarIconRotate: Float by animateFloatAsState(
        targetValue = if (showDropDown) 180f else 0f,
        label = "Trailing Icon Rotation",
    )
    TopAppBar(
        title = { Text(text = stringResource(R.string.media_editor_title)) },
        navigationIcon = navigation,
        actions = {
            SplitButtonLayout(
                leadingButton = {
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                            TooltipAnchorPosition.Below,
                        ),
                        tooltip = {
                            PlainTooltip { Text(text = stringResource(id = R.string.action_save)) }
                        },
                        state = rememberTooltipState(),
                    ) {
                        SplitButtonDefaults.LeadingButton(
                            onClick = onExport,
                            enabled = isActionsEnabled,
                        ) {
                            Text(
                                text = stringResource(id = R.string.action_save),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                },
                trailingButton = {
                    Box {
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                TooltipAnchorPosition.Below,
                            ),
                            tooltip = {
                                PlainTooltip {
                                    Text(text = stringResource(id = UiR.string.menu_more_option))
                                }
                            },
                            state = rememberTooltipState(),
                        ) {
                            SplitButtonDefaults.TrailingButton(
                                checked = showDropDown,
                                onCheckedChange = { showDropDown = it },
                            ) {
                                Icon(
                                    painter = painterResource(UiR.drawable.ic_keyboard_arrow_down),
                                    modifier =
                                        Modifier
                                            .size(SplitButtonDefaults.TrailingIconSize)
                                            .graphicsLayer() { this.rotationZ = menuBarIconRotate },
                                    contentDescription = null,
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showDropDown,
                            onDismissRequest = { showDropDown = false },
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            DropdownMenuItem(
                                text = { Text(text = stringResource(R.string.action_undo)) },
                                enabled = isEditingEnabled && state.canUndo,
                                leadingIcon = {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Undo,
                                        contentDescription = stringResource(R.string.editor_undo_description),
                                    )
                                },
                                onClick = onUndoAction,
                            )
                            DropdownMenuItem(
                                text = { Text(text = stringResource(R.string.action_redo)) },
                                enabled = isEditingEnabled && state.canRedo,
                                leadingIcon = {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Redo,
                                        contentDescription = stringResource(R.string.editor_redo_description),
                                    )
                                },
                                onClick = onRedoAction,
                            )
                        }
                    }
                },
            )
        },
        modifier = modifier,
        scrollBehavior = scrollBehavior,
        colors = colors,
    )
}
