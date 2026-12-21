package com.eva.feature_recordings.recordings.composables

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.CollectionPreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.eva.designsystem.animation.SharedElementTransitionKeys
import com.eva.designsystem.animation.sharedBoundsWrapper
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.designsystem.R as UiR
import com.eva.feature_recordings.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecordingsScreenTopBar(
    isSelectedMode: Boolean,
    selectedCount: Int,
    onUnSelectAll: () -> Unit,
    onSelectAll: () -> Unit,
    modifier: Modifier = Modifier,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    navigation: @Composable () -> Unit = {},
    onNavigateToBin: () -> Unit = {},
    onSortItems: () -> Unit = {},
    onNavigateToSearch: () -> Unit = {},
    onManageCategories: () -> Unit = {},
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(),
) {

    var showDropDown by remember { mutableStateOf(false) }
    val motionScheme = MaterialTheme.motionScheme

    val menuBarIconRotate: Float by animateFloatAsState(
        targetValue = if (showDropDown) 180f else 0f,
        label = "Trailing Icon Rotation",
    )

    AnimatedContent(
        targetState = isSelectedMode,
        transitionSpec = { animateTopBar() },
        label = "Selectable Top bar animation",
        contentAlignment = Alignment.TopCenter,
        modifier = modifier,
    ) { isSelected ->
        if (isSelected) {
            MediumTopAppBar(
                title = {
                    Text(text = stringResource(R.string.selected_recording_count, selectedCount))
                },
                navigationIcon = {
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                            TooltipAnchorPosition.Below,
                        ),
                        tooltip = {
                            PlainTooltip {
                                Text(text = stringResource(id = R.string.cancel_selection))
                            }
                        },
                        state = rememberTooltipState(),
                    ) {
                        IconButton(
                            onClick = onUnSelectAll, enabled = isSelected,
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
                                contentDescription = stringResource(id = R.string.cancel_selection),
                            )
                        }
                    }
                },
                actions = {
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                            TooltipAnchorPosition.Below,
                        ),
                        tooltip = {
                            PlainTooltip {
                                Text(text = stringResource(id = R.string.select_all_action))
                            }
                        },
                        state = rememberTooltipState(),
                    ) {
                        IconButton(
                            onClick = onSelectAll, enabled = isSelected,
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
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
                                painter = painterResource(R.drawable.ic_done_all),
                                contentDescription = stringResource(id = R.string.select_all_action),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                },
                colors = colors.copy(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                scrollBehavior = scrollBehavior,
            )
        } else MediumTopAppBar(
            title = { Text(text = stringResource(id = UiR.string.recording_top_bar_title)) },
            actions = {
                SplitButtonLayout(
                    modifier = Modifier.sharedBoundsWrapper(
                        key = SharedElementTransitionKeys.RECORDING_BIN_SHARED_BOUNDS,
                        enter = fadeIn(
                            animationSpec = motionScheme.defaultEffectsSpec(),
                        ) + scaleIn(
                            animationSpec = motionScheme.defaultSpatialSpec(),
                            initialScale = .9f,
                        ),
                        exit = fadeOut(
                            animationSpec = motionScheme.defaultEffectsSpec(),
                        ) + scaleOut(
                            animationSpec = motionScheme.defaultSpatialSpec(),
                            targetScale = .9f,
                        ),
                        resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                            contentScale = ContentScale.FillWidth,
                            alignment = Alignment.TopEnd,
                        ),
                    ),
                    leadingButton = {
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                TooltipAnchorPosition.Below,
                            ),
                            tooltip = {
                                PlainTooltip {
                                    Text(text = stringResource(id = UiR.string.menu_option_recycle_bin))
                                }
                            },
                            state = rememberTooltipState(),
                        ) {
                            SplitButtonDefaults.LeadingButton(
                                onClick = onNavigateToBin,
                            ) {
                                Text(text = stringResource(R.string.recording_bin_top_bar_title))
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
                                shape = MaterialTheme.shapes.extraLarge,
                            ) {
                                DropdownMenuItem(
                                    text = { Text(text = stringResource(R.string.menu_option_categories)) },
                                    onClick = onManageCategories,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Category,
                                            contentDescription = stringResource(R.string.menu_option_categories),
                                            modifier = Modifier.size(24.dp),
                                        )
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(text = stringResource(id = R.string.menu_option_sort_order)) },
                                    onClick = onSortItems,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Sort,
                                            contentDescription = stringResource(id = R.string.menu_option_sort_order),
                                        )
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(text = stringResource(R.string.menu_option_search)) },
                                    onClick = onNavigateToSearch,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = stringResource(R.string.menu_option_search),
                                        )
                                    },
                                )
                            }
                        }
                    },
                )
                Spacer(modifier = Modifier.width(6.dp))
            },
            scrollBehavior = scrollBehavior,
            navigationIcon = navigation,
            colors = colors,
        )
    }
}

fun animateTopBar(): ContentTransform {
    val enterIn = expandIn(
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        expandFrom = Alignment.TopCenter,
    ) + slideInVertically(
        animationSpec = tween(durationMillis = 400),
        initialOffsetY = { height -> height },
    )

    val exitOut = shrinkOut(
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        shrinkTowards = Alignment.TopCenter,
    ) + slideOutVertically(
        animationSpec = tween(durationMillis = 400),
        targetOffsetY = { height -> -height },
    )
    return enterIn togetherWith exitOut
}

class BooleanPreviewParams :
    CollectionPreviewParameterProvider<Boolean>(listOf(true, false))


@PreviewLightDark
@Composable
private fun RecordingsTopBarSelectedPreview(
    @PreviewParameter(BooleanPreviewParams::class) isSelectedMode: Boolean,
) = RecorderAppTheme {
    RecordingsScreenTopBar(
        isSelectedMode = isSelectedMode,
        selectedCount = 10,
        onUnSelectAll = {},
        onSelectAll = { },
        navigation = {
            Icon(
                imageVector = Icons.AutoMirrored.Default.ArrowBack,
                contentDescription = stringResource(UiR.string.back_arrow),
            )
        },
    )
}
