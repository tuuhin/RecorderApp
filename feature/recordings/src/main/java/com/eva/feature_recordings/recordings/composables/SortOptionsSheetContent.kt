package com.eva.feature_recordings.recordings.composables

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.feature_recordings.recordings.state.UIRecordingSortInfo
import com.eva.feature_recordings.recordings.state.UISortIdentifier
import com.eva.feature_recordings.recordings.state.UISortOrder
import com.eva.ui.R
import com.eva.ui.theme.RecorderAppTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SortOptionsSheet(
    sortInfo: UIRecordingSortInfo,
    onDismiss: () -> Unit,
    onSortTypeChange: (UISortIdentifier) -> Unit,
    onSortOrderChange: (UISortOrder) -> Unit,
    modifier: Modifier = Modifier,
    isShown: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    ),
) {
    val scope = rememberCoroutineScope()

    if (!isShown) return

    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = onDismiss,
        tonalElevation = 2.dp,
        modifier = modifier,
    ) {
        SortOptionsSheetContent(
            sortInfo = sortInfo,
            onDismissSheet = {
                scope.launch { sheetState.hide() }
                    .invokeOnCompletion { onDismiss() }
            },
            onSortTypeChange = onSortTypeChange,
            onSortOrderChange = onSortOrderChange,
            contentPadding = contentPadding,
        )
    }
}

@Composable
private fun SortOptionsSheetContent(
    sortInfo: UIRecordingSortInfo,
    onSortTypeChange: (UISortIdentifier) -> Unit,
    onSortOrderChange: (UISortOrder) -> Unit,
    modifier: Modifier = Modifier,
    onDismissSheet: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(12.dp),
) {
    Column(
        modifier = modifier.padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Sort Recordings",
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                )
                Text(
                    text = "Sort your recording via given order",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onDismissSheet,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide)),
                shapes = IconButtonDefaults.shapes(
                    shape = IconButtonDefaults.extraSmallRoundShape,
                    pressedShape = IconButtonDefaults.extraSmallPressedShape,
                ),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "sheet_close_icon",
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            SortIdentifierToggleButtonGroup(
                identifier = sortInfo.identifier,
                onSortIdentifierChanged = onSortTypeChange,
                shape = ListItemDefaults.segmentedShapes(0, 2).shape,
            )
            SortOrderToggleButtonGroup(
                selectedOrder = sortInfo.sortDirection,
                onSortOrderChange = onSortOrderChange,
                shape = ListItemDefaults.segmentedShapes(1, 2).shape,
            )
        }
    }
}

@Composable
private fun SortIdentifierToggleButtonGroup(
    identifier: UISortIdentifier,
    onSortIdentifierChanged: (UISortIdentifier) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
) {
    val layoutDirection = LocalLayoutDirection.current
    val contentPadding = ButtonDefaults.SmallContentPadding
    val items = remember { UISortIdentifier.entries.toList() }
    val interactionsSources = remember { List(items.size) { MutableInteractionSource() } }

    Surface(
        shape = shape,
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
        contentColor = contentColorFor(containerColor),
    ) {
        Column(
            modifier = Modifier.padding(dimensionResource(R.dimen.card_padding)),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(id = R.string.sort_options_title),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMediumEmphasized,
            )
            ButtonGroup(
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                verticalAlignment = Alignment.CenterVertically,
                overflowIndicator = { menuState ->
                    ButtonGroupDefaults.OverflowIndicator(
                        menuState = menuState,
                        shape = MaterialTheme.shapes.large,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                    )
                },
            ) {
                for ((idx, order) in items.withIndex()) {
                    customItem(
                        buttonGroupContent = {
                            ToggleButton(
                                checked = order == identifier,
                                onCheckedChange = { onSortIdentifierChanged(order) },
                                colors = ToggleButtonDefaults.colors(
                                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                                    checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                shapes = when (idx) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    items.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                },
                                contentPadding = contentPadding,
                                interactionSource = interactionsSources[idx],
                                modifier = Modifier.animateWidth(
                                    interactionSource = interactionsSources[idx],
                                    compressionLimit = contentPadding.calculateEndPadding(layoutDirection),
                                ),
                            ) {
                                Text(
                                    text = order.strRes,
                                    softWrap = false,
                                    maxLines = 1,
                                    overflow = TextOverflow.Visible,
                                )
                            }
                        },
                        menuContent = { state ->
                            DropdownMenuItem(
                                text = { Text(text = order.strRes) },
                                onClick = {
                                    state.dismiss()
                                    onSortIdentifierChanged(order)
                                },
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SortOrderToggleButtonGroup(
    selectedOrder: UISortOrder,
    onSortOrderChange: (UISortOrder) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
) {
    val layoutDirection = LocalLayoutDirection.current
    val contentPadding = ButtonDefaults.SmallContentPadding
    val items = remember { UISortOrder.entries.toList() }
    val interactionsSources = remember { List(items.size) { MutableInteractionSource() } }

    Surface(
        shape = shape,
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
        contentColor = contentColorFor(containerColor),
    ) {
        Column(
            modifier = Modifier.padding(dimensionResource(R.dimen.card_padding)),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(id = R.string.sort_order_title),
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            ButtonGroup(
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                overflowIndicator = { menuState ->
                    ButtonGroupDefaults.OverflowIndicator(
                        menuState = menuState,
                        shape = MaterialTheme.shapes.large,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                    )
                },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for ((idx, order) in items.withIndex()) {
                    customItem(
                        buttonGroupContent = {
                            ToggleButton(
                                checked = order == selectedOrder,
                                onCheckedChange = { onSortOrderChange(order) },
                                colors = ToggleButtonDefaults.colors(
                                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                                    checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                shapes = when (idx) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    items.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                },
                                contentPadding = contentPadding,
                                interactionSource = interactionsSources[idx],
                                modifier = Modifier.animateWidth(
                                    interactionSource = interactionsSources[idx],
                                    compressionLimit = contentPadding.calculateEndPadding(layoutDirection),
                                ),
                            ) {
                                Text(
                                    text = order.strResource,
                                    softWrap = false,
                                    maxLines = 1,
                                    overflow = TextOverflow.Visible,
                                )
                            }
                        },
                        menuContent = {
                            DropdownMenuItem(
                                text = { Text(text = order.strResource) },
                                onClick = { onSortOrderChange(order) },
                            )
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@PreviewLightDark
@Composable
private fun SortOptionsSheetContentPreview() = RecorderAppTheme {
    Surface(shape = BottomSheetDefaults.ExpandedShape) {
        SortOptionsSheetContent(
            sortInfo = UIRecordingSortInfo(),
            onSortTypeChange = {},
            onSortOrderChange = {},
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = dimensionResource(R.dimen.bottom_sheet_padding_lg)),
        )
    }
}
