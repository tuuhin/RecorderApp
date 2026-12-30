package com.eva.feature_player.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlexBox
import androidx.compose.foundation.layout.FlexDirection
import androidx.compose.foundation.layout.FlexWrap
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eva.designsystem.composables.AppSheetDefaults
import com.eva.designsystem.composables.SheetTitleBar
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_player.R
import com.eva.fontsprovider.common.LocalAppExternalFonts
import com.eva.player.domain.model.PlayerPlayBackSpeed
import kotlinx.coroutines.launch
import com.eva.designsystem.R as UiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerPlayBackSpeedSelectorSheet(
    isShown: Boolean,
    onDismiss: () -> Unit,
    selectedSpeed: PlayerPlayBackSpeed,
    onSpeedSelected: (PlayerPlayBackSpeed) -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    ),
    contentPadding: PaddingValues = AppSheetDefaults.ContentPadding,
) {
    val scope = rememberCoroutineScope()

    if (!isShown) return

    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = onDismiss,
        modifier = modifier,
    ) {
        PlayBackSpeedSelector(
            onDismiss = {
                scope.launch { sheetState.hide() }
                    .invokeOnCompletion { if (!sheetState.isVisible) onDismiss() }
            },
            selectedSpeed = selectedSpeed,
            onSpeedSelected = onSpeedSelected,
            contentPadding = contentPadding,
        )
    }
}

@Composable
private fun PlayBackSpeedSelector(
    onDismiss: () -> Unit,
    selectedSpeed: PlayerPlayBackSpeed,
    onSpeedSelected: (PlayerPlayBackSpeed) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(
        start = dimensionResource(UiR.dimen.sheet_padding_horizontal),
        end = dimensionResource(UiR.dimen.sheet_padding_horizontal),
        bottom = dimensionResource(UiR.dimen.sheet_padding_bottom),
    ),
) {
    val sliderState = remember {
        SliderState(value = selectedSpeed.speed.coerceIn(.0f..2f), trackRange = .0f..2f)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        SheetTitleBar(
            title = stringResource(R.string.player_playback_speed_title),
            subtitle = stringResource(R.string.player_playback_speed_subtitle),
            onDismiss = onDismiss,
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = stringResource(id = R.string.player_playback_speed, sliderState.value),
            modifier = Modifier.align(Alignment.CenterHorizontally),
            style = MaterialTheme.typography.headlineSmallEmphasized,
            color = MaterialTheme.colorScheme.primary,
            fontFamily = LocalAppExternalFonts.current.splineSansMono,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(20.dp))
        AudioPlaybackSpeedSelectorUnconfined(
            sliderState = sliderState,
            selectedSpeed = selectedSpeed,
            onSpeedSelected = onSpeedSelected,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = ListItemDefaults.segmentedShapes(0, 2).shape,
        )
        AudioPlayBackSpeedSelectorConfined(
            selectedSpeed = selectedSpeed,
            onSpeedSelected = onSpeedSelected,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = ListItemDefaults.segmentedShapes(1, 2).shape,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}


@Composable
fun AudioPlaybackSpeedSelectorUnconfined(
    sliderState: SliderState,
    selectedSpeed: PlayerPlayBackSpeed,
    onSpeedSelected: (PlayerPlayBackSpeed) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    shape: Shape = MaterialTheme.shapes.extraLarge,
) {
    val haptics = LocalHapticFeedback.current

    // follow externally selected speeds while the user is not dragging
    LaunchedEffect(selectedSpeed, sliderState) {
        if (!sliderState.isDragging) sliderState.value = selectedSpeed.speed.coerceIn(.0f..2f)
    }

    Surface(
        modifier = modifier,
        color = containerColor,
        contentColor = contentColorFor(containerColor),
        shape = shape,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(dimensionResource(UiR.dimen.sc_padding)),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    val newAmount = sliderState.value - .1f
                    if (newAmount > 0f) {
                        sliderState.value = newAmount
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onSpeedSelected(PlayerPlayBackSpeed.CustomSpeed(newAmount))
                    }
                },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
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
                    painter = painterResource(R.drawable.ic_minus),
                    contentDescription = stringResource(R.string.player_action_reduce_speed),
                    modifier = Modifier.size(24.dp),
                )
            }
            Slider(
                state = sliderState,
                onValueChange = { sliderState.value = it },
                onValueChangeFinished = {
                    haptics.performHapticFeedback(HapticFeedbackType.GestureEnd)
                    onSpeedSelected(PlayerPlayBackSpeed.CustomSpeed(sliderState.value))
                },
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = {
                    val newAmount = sliderState.value + .1f
                    if (newAmount <= 2f) {
                        sliderState.value = newAmount
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onSpeedSelected(PlayerPlayBackSpeed.CustomSpeed(newAmount))
                    }
                },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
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
                    painter = painterResource(R.drawable.ic_plus),
                    contentDescription = stringResource(R.string.player_action_increase_speed),
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun AudioPlayBackSpeedSelectorConfined(
    selectedSpeed: PlayerPlayBackSpeed,
    onSpeedSelected: (PlayerPlayBackSpeed) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    shape: Shape = MaterialTheme.shapes.extraLarge,
) {
    val haptics = LocalHapticFeedback.current
    val entries = remember {
        listOf(
            PlayerPlayBackSpeed.VerySlow,
            PlayerPlayBackSpeed.Slow,
            PlayerPlayBackSpeed.Normal,
            PlayerPlayBackSpeed.Fast,
            PlayerPlayBackSpeed.VeryFast,
            PlayerPlayBackSpeed.VeryVeryFast,
        )
    }
    Surface(
        modifier = modifier,
        color = containerColor,
        contentColor = contentColorFor(containerColor),
        shape = shape,
    ) {
        FlexBox(
            modifier = Modifier.padding(dimensionResource(UiR.dimen.card_padding)),
            config = {
                direction(FlexDirection.Row)
                wrap(FlexWrap.Wrap)
                columnGap(ButtonGroupDefaults.ConnectedSpaceBetween)
                rowGap(ButtonGroupDefaults.ConnectedSpaceBetween)
            },
        ) {
            for ((idx, speed) in entries.withIndex()) {
                ToggleButton(
                    checked = speed == selectedSpeed,
                    onCheckedChange = {
                        if (speed != selectedSpeed) {
                            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onSpeedSelected(speed)
                        }
                    },
                    colors = ToggleButtonDefaults.colors(
                        checkedContainerColor = MaterialTheme.colorScheme.primary,
                        checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    shapes = when (idx) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    },
                    contentPadding = ButtonDefaults.SmallContentPadding,
                ) {
                    Text(
                        text = stringResource(id = R.string.player_playback_speed, speed.speed),
                        style = MaterialTheme.typography.titleMedium,
                        letterSpacing = .1.sp,
                        softWrap = false,
                        maxLines = 1,
                        overflow = TextOverflow.Visible,
                    )
                }
            }
        }
    }
}


@PreviewLightDark
@Composable
private fun PlayBackSpeedSelectorPreview() = RecorderAppTheme {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        PlayBackSpeedSelector(
            selectedSpeed = PlayerPlayBackSpeed.Fast,
            onSpeedSelected = {},
            onDismiss = {},
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(
                start = dimensionResource(UiR.dimen.sheet_padding_horizontal),
                end = dimensionResource(UiR.dimen.sheet_padding_horizontal),
                bottom = dimensionResource(UiR.dimen.sheet_padding_bottom),
            ),
        )
    }
}
