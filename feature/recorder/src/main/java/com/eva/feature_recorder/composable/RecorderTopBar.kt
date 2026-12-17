package com.eva.feature_recorder.composable

import androidx.compose.animation.CapturedAnimatedVisibility
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.CollectionPreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.eva.designsystem.animation.SharedElementTransitionKeys
import com.eva.designsystem.animation.sharedBoundsWrapper
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.designsystem.R as UiR
import com.eva.feature_recorder.R

@Composable
internal fun RecorderTopBar(
    showActions: Boolean,
    modifier: Modifier = Modifier,
    onNavigateToBin: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToRecordings: () -> Unit = {},
    navigation: @Composable () -> Unit = {},
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(actionIconContentColor = MaterialTheme.colorScheme.primary),
) {
    TopAppBar(
        title = { Text(text = stringResource(id = R.string.recorder_top_bar_title)) },
        navigationIcon = navigation,
        actions = {
            RecorderTopBarActions(
                showActions = showActions,
                onNavigateToBin = onNavigateToBin,
                onNavigateToSettings = onNavigateToSettings,
                onNavigateToRecordings = onNavigateToRecordings,
            )
            Spacer(modifier = Modifier.width(8.dp))
        },
        colors = colors,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecorderTopBarActions(
    showActions: Boolean,
    modifier: Modifier = Modifier,
    onNavigateToBin: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToRecordings: () -> Unit = {},
) {
    val motionScheme = MaterialTheme.motionScheme

    var showDropDown by remember { mutableStateOf(false) }
    val menuBarIconRotate: Float by animateFloatAsState(
        targetValue = if (showDropDown) 180f else 0f,
        label = "Trailing Icon Rotation",
    )

    CapturedAnimatedVisibility(
        visible = showActions,
        label = "Is normal action visible",
        enter = slideInHorizontally(motionScheme.defaultEffectsSpec()) { width -> width / 2 } +
            scaleIn(animationSpec = motionScheme.defaultSpatialSpec(), initialScale = .4f),
        exit = slideOutHorizontally(motionScheme.defaultEffectsSpec()) { width -> width / 2 } +
            fadeOut(targetAlpha = .2f),
        modifier = modifier,
    ) {
        SplitButtonLayout(
            modifier = Modifier.sharedBoundsWrapper(
                key = SharedElementTransitionKeys.RECORDINGS_LIST_SHARED_BOUNDS,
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
                            Text(text = stringResource(id = R.string.show_recordings_list))
                        }
                    },
                    state = rememberTooltipState(),
                ) {
                    SplitButtonDefaults.LeadingButton(
                        onClick = onNavigateToRecordings,
                    ) {
                        Text(
                            text = stringResource(id = R.string.show_recordings_list),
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
                            text = { Text(text = stringResource(id = UiR.string.menu_option_recycle_bin)) },
                            onClick = {
                                onNavigateToBin()
                                showDropDown = false
                            },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(id = UiR.drawable.ic_delete),
                                    contentDescription = stringResource(id = UiR.string.menu_option_recycle_bin),
                                )
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = R.string.menu_option_settings)) },
                            onClick = {
                                onNavigateToSettings()
                                showDropDown = false
                            },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(id = UiR.drawable.ic_settings),
                                    contentDescription = stringResource(id = R.string.menu_option_settings),
                                )
                            },
                        )
                    }
                }
            },
        )

    }
}


private class BooleanPreviewParams :
    CollectionPreviewParameterProvider<Boolean>(listOf(true, false))

@PreviewLightDark
@Composable
private fun RecorderTopBarPreview(
    @PreviewParameter(BooleanPreviewParams::class)
    showActions: Boolean,
) = RecorderAppTheme {
    RecorderTopBar(
        showActions = showActions,
        navigation = {
            Icon(
                imageVector = Icons.AutoMirrored.Default.ArrowBack,
                contentDescription = "",
            )
        },
    )
}
