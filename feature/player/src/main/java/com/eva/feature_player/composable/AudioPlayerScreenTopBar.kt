package com.eva.feature_player.composable

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerRounding
import androidx.compose.foundation.shape.PolygonShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.SplitButtonDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eva.designsystem.animation.SharedElementTransitionKeys
import com.eva.designsystem.animation.sharedBoundsWrapper
import com.eva.designsystem.composables.ThreeSplitButtonDefaults
import com.eva.designsystem.composables.ThreeSplitButtonLayout
import com.eva.feature_player.R
import com.eva.player_shared.state.ContentLoadState
import com.eva.recordings.domain.models.AudioFileModel
import com.eva.designsystem.R as UiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AudioPlayerScreenTopBar(
    loadState: ContentLoadState<AudioFileModel>,
    modifier: Modifier = Modifier,
    onEdit: () -> Unit,
    navigation: @Composable () -> Unit = {},
    onRenameOption: (AudioFileModel) -> Unit = {},
    onShareOption: () -> Unit = {},
    onDetailsOptions: () -> Unit = {},
    onTranscriptionsOption: () -> Unit = {},
    onSpeechEnhancementOption: () -> Unit = {},
    onToggleFavourite: (AudioFileModel) -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
    isActionsEnabled: Boolean = true,
    colors: TopAppBarColors = TopAppBarDefaults
        .topAppBarColors(actionIconContentColor = MaterialTheme.colorScheme.primary),
) {
    var showDropDown by remember { mutableStateOf(false) }
    val menuBarIconRotate: Float by animateFloatAsState(
        targetValue = if (showDropDown) 180f else 0f,
        label = "Player More Icon Rotation",
    )

    val editButtonFromShape = remember { PolygonShape.rectangle(CornerRounding.dp(4.dp)) }
    val editButtonToShape = remember { PolygonShape.rectangle() }

    when (loadState) {
        is ContentLoadState.Content -> {
            val model = loadState.data
            TopAppBar(
                title = {
                    Text(
                        text = model.displayName,
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 1,
                        modifier = Modifier.sharedBoundsWrapper(
                            key = SharedElementTransitionKeys.recordSharedEntryTitle(model.id),
                        ),
                    )
                },
                actions = {
                    ThreeSplitButtonLayout(
                        leadingButton = {
                            TooltipBox(
                                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                    TooltipAnchorPosition.Below,
                                ),
                                tooltip = {
                                    PlainTooltip {
                                        Text(
                                            text = if (model.isFavourite)
                                                stringResource(UiR.string.menu_option_favourite)
                                            else stringResource(R.string.menu_option_no_favourite),
                                        )
                                    }
                                },
                                state = rememberTooltipState(),
                            ) {
                                SplitButtonDefaults.LeadingButton(
                                    onClick = { onToggleFavourite(model) },
                                    enabled = isActionsEnabled,
                                ) {
                                    AnimatedContent(
                                        targetState = model.isFavourite,
                                        label = "Is Audio Favourite",
                                        transitionSpec = { favouriteAudioAnimation() },
                                    ) { isFavourite ->
                                        if (isFavourite)
                                            Icon(
                                                painter = painterResource(UiR.drawable.ic_star_filled),
                                                contentDescription = stringResource(UiR.string.menu_option_favourite),
                                                modifier = Modifier.size(SplitButtonDefaults.LeadingIconSize),
                                            )
                                        else Icon(
                                            painter = painterResource(UiR.drawable.ic_star_outlined),
                                            contentDescription = stringResource(R.string.menu_option_no_favourite),
                                            modifier = Modifier.size(SplitButtonDefaults.LeadingIconSize),
                                        )
                                    }
                                }
                            }
                        },
                        middleButton = {
                            TooltipBox(
                                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                    TooltipAnchorPosition.Below,
                                ),
                                tooltip = {
                                    PlainTooltip {
                                        Text(text = stringResource(id = UiR.string.player_action_edit))
                                    }
                                },
                                state = rememberTooltipState(),
                            ) {
                                ThreeSplitButtonDefaults.MiddleButton(
                                    onClick = onEdit,
                                    enabled = isActionsEnabled,
                                    modifier = Modifier.sharedBoundsWrapper(
                                        key = SharedElementTransitionKeys.RECORDING_EDITOR_SHARED_BOUNDS,
                                        resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                                            contentScale = ContentScale.FillWidth,
                                            Alignment.TopEnd,
                                        ),
                                        fromShape = editButtonFromShape,
                                        toShape = editButtonToShape,
                                    ),
                                ) {
                                    Icon(
                                        painter = painterResource(id = UiR.drawable.ic_edit),
                                        contentDescription = stringResource(id = UiR.string.player_action_edit),
                                        modifier = Modifier.size(SplitButtonDefaults.LeadingIconSize),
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
                                            modifier = Modifier
                                                .size(SplitButtonDefaults.TrailingIconSize)
                                                .graphicsLayer { rotationZ = menuBarIconRotate },
                                            contentDescription = null,
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showDropDown,
                                    onDismissRequest = { showDropDown = false },
                                    shape = MaterialTheme.shapes.large,
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(text = stringResource(id = R.string.menu_more_rename)) },
                                        leadingIcon = {
                                            Icon(
                                                painter = painterResource(UiR.drawable.ic_rename),
                                                contentDescription = null,
                                            )
                                        },
                                        onClick = {
                                            showDropDown = false
                                            onRenameOption(model)
                                        },
                                        enabled = isActionsEnabled,
                                    )
                                    DropdownMenuItem(
                                        text = { Text(text = stringResource(id = R.string.menu_option_share)) },
                                        leadingIcon = {
                                            Icon(
                                                painter = painterResource(UiR.drawable.ic_share),
                                                contentDescription = null,
                                            )
                                        },
                                        onClick = {
                                            showDropDown = false
                                            onShareOption()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(text = stringResource(id = R.string.menu_option_details)) },
                                        leadingIcon = {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_audio_info),
                                                contentDescription = null,
                                            )
                                        },
                                        onClick = {
                                            showDropDown = false
                                            onDetailsOptions()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(text = stringResource(id = R.string.menu_option_transcriptions)) },
                                        leadingIcon = {
                                            Icon(
                                                painter = painterResource(UiR.drawable.ic_speech_to_text),
                                                contentDescription = null,
                                            )
                                        },
                                        onClick = {
                                            showDropDown = false
                                            onTranscriptionsOption()
                                        },
                                        enabled = isActionsEnabled,
                                    )
                                    DropdownMenuItem(
                                        text = { Text(text = stringResource(id = UiR.string.menu_option_speech_enhancement)) },
                                        leadingIcon = {
                                            Icon(
                                                painter = painterResource(UiR.drawable.ic_speech_enhancer),
                                                contentDescription = null,
                                            )
                                        },
                                        onClick = {
                                            showDropDown = false
                                            onSpeechEnhancementOption()
                                        },
                                    )
                                }
                            }
                        },
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                },
                colors = colors,
                scrollBehavior = scrollBehavior,
                navigationIcon = navigation,
                modifier = modifier,
            )
        }

        ContentLoadState.Unknown -> {
            TopAppBar(
                title = {},
                colors = colors,
                scrollBehavior = scrollBehavior,
                navigationIcon = navigation,
                modifier = modifier,
            )
        }

        else -> {}
    }
}

private fun favouriteAudioAnimation(): ContentTransform {
    val enter = fadeIn(animationSpec = tween(220)) +
        slideInVertically(animationSpec = tween(220))
    val exit = fadeOut(animationSpec = tween(90)) +
        slideOutVertically(animationSpec = tween(90))

    return enter togetherWith exit
}
