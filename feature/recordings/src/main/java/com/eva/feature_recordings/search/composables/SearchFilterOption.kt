package com.eva.feature_recordings.search.composables

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlexBox
import androidx.compose.foundation.layout.FlexDirection
import androidx.compose.foundation.layout.FlexWrap
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.categories.domain.models.RecordingCategoryModel
import com.eva.feature_recordings.search.state.SearchFilterTimeOption
import com.eva.feature_recordings.util.RecordingsPreviewFakes
import com.eva.ui.R
import com.eva.ui.theme.RecorderAppTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SearchFilterTimeOptionsSheet(
    onDismiss: () -> Unit,
    categories: ImmutableList<RecordingCategoryModel>,
    onCategorySelect: (RecordingCategoryModel?) -> Unit,
    onSelectTimeFilter: (SearchFilterTimeOption?) -> Unit,
    modifier: Modifier = Modifier,
    timeFilterOption: SearchFilterTimeOption? = null,
    selectedCategory: RecordingCategoryModel? = null,
    isShown: Boolean = false,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    ),
    contentPadding: PaddingValues = PaddingValues.Zero,
) {
    val scope = rememberCoroutineScope()

    if (!isShown) return

    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = onDismiss,
        tonalElevation = 2.dp,
        modifier = modifier,
    ) {
        SearchFilterOptions(
            categories = categories,
            onSelectTimeFilter = onSelectTimeFilter,
            onCategorySelect = onCategorySelect,
            selectedCategory = selectedCategory,
            timeFilterOption = timeFilterOption,
            contentPadding = contentPadding,
            onDismissSheet = {
                scope.launch { sheetState.hide() }
                    .invokeOnCompletion { onDismiss() }
            },
        )
    }
}


@Composable
private fun SearchFilterOptions(
    categories: ImmutableList<RecordingCategoryModel>,
    onCategorySelect: (RecordingCategoryModel?) -> Unit,
    onSelectTimeFilter: (SearchFilterTimeOption?) -> Unit,
    modifier: Modifier = Modifier,
    timeFilterOption: SearchFilterTimeOption? = null,
    selectedCategory: RecordingCategoryModel? = null,
    onDismissSheet: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(20.dp),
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
                    text = "Search Filters",
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                )
                Text(
                    text = "Apply search filters",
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
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SearchByDateFilters(
                onFilterChange = onSelectTimeFilter,
                selectedFilter = timeFilterOption,
                shape = ListItemDefaults.segmentedShapes(0, 2).shape,
            )
            SearchFilterByCategory(
                onSelectCategory = onCategorySelect,
                categories = categories,
                selectedCategory = selectedCategory,
                shape = ListItemDefaults.segmentedShapes(1, 2).shape,
            )
        }
    }
}

@Composable
private fun SearchFilterByCategory(
    onSelectCategory: (RecordingCategoryModel) -> Unit,
    modifier: Modifier = Modifier,
    categories: ImmutableList<RecordingCategoryModel> = persistentListOf(),
    selectedCategory: RecordingCategoryModel? = null,
    shape: Shape = MaterialTheme.shapes.large,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
) {
    val layoutDirection = LocalLayoutDirection.current
    val interactionsSources = remember { List(categories.size) { MutableInteractionSource() } }
    val contentPadding = ButtonDefaults.SmallContentPadding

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
                text = stringResource(R.string.search_filter_categories_title),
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
                for ((idx, category) in categories.withIndex()) {
                    customItem(
                        buttonGroupContent = {
                            ToggleButton(
                                checked = category == selectedCategory,
                                onCheckedChange = { onSelectCategory(category) },
                                colors = ToggleButtonDefaults.colors(
                                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                                    checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                shapes = when (idx) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    categories.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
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
                                    text = category.name,
                                    softWrap = false,
                                    maxLines = 1,
                                    overflow = TextOverflow.Visible,
                                )
                            }
                        },
                        menuContent = { state ->
                            DropdownMenuItem(
                                text = { Text(text = category.name) },
                                onClick = {
                                    state.dismiss()
                                    onSelectCategory(category)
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
private fun SearchByDateFilters(
    onFilterChange: (SearchFilterTimeOption) -> Unit,
    modifier: Modifier = Modifier,
    selectedFilter: SearchFilterTimeOption? = null,
    shape: Shape = MaterialTheme.shapes.large,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
) {
    val contentPadding = ButtonDefaults.SmallContentPadding
    val items = remember { SearchFilterTimeOption.entries.toList() }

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
                text = stringResource(R.string.search_filter_date_created_title),
                style = MaterialTheme.typography.titleMediumEmphasized,
            )
            FlexBox(
                modifier = Modifier.fillMaxWidth(),
                config = {
                    direction(FlexDirection.Row)
                    wrap(FlexWrap.Wrap)
                    columnGap(ButtonGroupDefaults.ConnectedSpaceBetween)
                    rowGap(ButtonGroupDefaults.ConnectedSpaceBetween)
                },
            ) {
                for ((idx, order) in items.withIndex()) {
                    ToggleButton(
                        checked = order == selectedFilter,
                        onCheckedChange = { onFilterChange(order) },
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
                    ) {
                        Text(
                            text = order.strRes,
                            softWrap = false,
                            maxLines = 1,
                            overflow = TextOverflow.Visible,
                        )
                    }
                }
            }
        }
    }
}


@PreviewLightDark
@Composable
private fun SearchFilterOptionsPreview() = RecorderAppTheme {
    Surface {
        SearchFilterOptions(
            onDismissSheet = {},
            categories = RecordingsPreviewFakes.FAKE_CATEGORIES_WITH_ALL_OPTION,
            onCategorySelect = {},
            onSelectTimeFilter = {},
        )
    }
}
