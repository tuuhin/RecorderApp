package com.eva.feature_recordings.recordings.composables

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerRounding
import androidx.compose.foundation.shape.PolygonShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalRippleThemeConfiguration
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.RippleThemeConfiguration
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.ripple
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.designsystem.animation.SharedElementTransitionKeys
import com.eva.designsystem.animation.sharedBoundsWrapper
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_recordings.R
import com.eva.feature_recordings.util.RecordingsPreviewFakes
import com.eva.fontsprovider.common.LocalAppExternalFonts
import com.eva.foundation.time.LocalTimeFormats
import com.eva.foundation.time.LocalizedDateTimeFormats
import com.eva.recordings.domain.models.RecordedVoiceModel
import kotlinx.datetime.format
import com.eva.designsystem.R as UiR

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RecordingCard(
    music: RecordedVoiceModel,
    onItemClick: () -> Unit,
    onItemSelect: () -> Unit,
    modifier: Modifier = Modifier,
    isSelectable: Boolean = false,
    isSelected: Boolean = false,
    shape: Shape = MaterialTheme.shapes.large,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {

    val motionScheme = MaterialTheme.motionScheme
    val resources = LocalResources.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val isInspectionMode = LocalInspectionMode.current

    val locale = LocalConfiguration.current.locales[0]
    val recordedAtText = remember(music.recordedAt, locale) {
        LocalizedDateTimeFormats.formatCompactDateTime(music.recordedAt, locale)
    }

    val fromShape = remember { PolygonShape.rectangle(CornerRounding.dp(16.dp)) }
    val toShape = remember { PolygonShape.rectangle() }

    val otherAppText = remember(music.owner, context) {
        if (isInspectionMode || music.owner == context.packageName) return@remember null
        music.owner ?: resources.getString(R.string.other_app_subtitle)
    }

    val cardColor by animateColorAsState(
        targetValue = if (!isSelected) MaterialTheme.colorScheme.surfaceContainerLow
        else MaterialTheme.colorScheme.surfaceContainerHighest,
        animationSpec = if (isSelected) motionScheme.defaultEffectsSpec()
        else motionScheme.fastEffectsSpec(),
        label = "Recording card color",
    )

    Surface(
        color = cardColor,
        contentColor = contentColorFor(cardColor),
        shape = shape,
        modifier = modifier
            .sharedBoundsWrapper(
                key = SharedElementTransitionKeys.recordSharedEntryContainer(music.id),
                enter = fadeIn(animationSpec = motionScheme.defaultEffectsSpec()),
                exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                placeHolderSize = SharedTransitionScope.PlaceholderSize.AnimatedSize,
                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                fromShape = fromShape,
                toShape = toShape,
            )
            .recordingCardCombinedClick(
                isSelectable = isSelectable,
                onItemClick = onItemClick,
                onItemSelect = {
                    val feedback = if (isSelected) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn
                    haptics.performHapticFeedback(feedback)
                    onItemSelect()
                },
                clipShape = shape,
                interactionSource = interactionSource,
            ),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = dimensionResource(id = UiR.dimen.card_padding)),
        ) {
            AnimatedContent(
                targetState = isSelectable,
                label = "Radio Button Selection",
                contentAlignment = Alignment.Center,
                transitionSpec = {
                    scaleIn(animationSpec = motionScheme.defaultSpatialSpec(), initialScale = 0.8f) +
                        fadeIn(animationSpec = motionScheme.defaultEffectsSpec()) togetherWith
                        fadeOut(animationSpec = motionScheme.fastEffectsSpec())
                },
                modifier = Modifier.size(40.dp),
            ) { showSelectOption ->
                if (showSelectOption) RadioButton(
                    selected = isSelected,
                    onClick = null,
                    colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.size(40.dp),
                )
                else Surface(
                    shape = MaterialShapes.Square.toShape(),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        painter = painterResource(id = UiR.drawable.ic_microphone),
                        contentDescription = null,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = music.displayName,
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.sharedBoundsWrapper(
                                key = SharedElementTransitionKeys.recordSharedEntryTitle(music.id),
                            ),
                        )
                        AnimatedVisibility(
                            visible = isSelectable && otherAppText != null,
                            enter = fadeIn(animationSpec = motionScheme.defaultEffectsSpec()) +
                                expandVertically(
                                    animationSpec = motionScheme.defaultSpatialSpec(),
                                    expandFrom = Alignment.Top,
                                ),
                            exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()) +
                                shrinkVertically(
                                    animationSpec = motionScheme.fastSpatialSpec(),
                                    shrinkTowards = Alignment.Top,
                                ),
                        ) {
                            otherAppText?.let { text ->
                                Text(
                                    text = text,
                                    style = MaterialTheme.typography.labelMediumEmphasized,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    AnimatedVisibility(
                        visible = music.isFavorite,
                        enter = scaleIn(
                            animationSpec = motionScheme.defaultSpatialSpec(),
                            initialScale = 0.6f,
                        ) + fadeIn(animationSpec = motionScheme.defaultEffectsSpec()),
                        exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                    ) {
                        Icon(
                            painter = painterResource(UiR.drawable.ic_star_filled),
                            contentDescription = stringResource(UiR.string.menu_option_favourite),
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = music.durationAsLocaltime.format(LocalTimeFormats.NOTIFICATION_TIMER_TIME_FORMAT),
                        style = MaterialTheme.typography.bodyMediumEmphasized,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = LocalAppExternalFonts.current.splineSansMono,
                        maxLines = 1,
                    )
                    Text(
                        text = recordedAtText,
                        style = MaterialTheme.typography.bodySmallEmphasized,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun Modifier.recordingCardCombinedClick(
    isSelectable: Boolean,
    onItemClick: () -> Unit,
    onItemSelect: () -> Unit,
    clipShape: Shape = MaterialTheme.shapes.medium,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource,
) = composed {

    val onItemClickUpdatedState by rememberUpdatedState(onItemClick)
    val onItemSelectUpdatedState by rememberUpdatedState(onItemSelect)

    val focusConfig = LocalRippleThemeConfiguration.current.focus
    val useInsetRing = focusConfig is RippleThemeConfiguration.Focus.InsetRing

    val focusIndicationModifier = if (useInsetRing) {
        Modifier.indication(
            interactionSource = interactionSource,
            indication = ripple(
                focusRingShape = clipShape,
                enablePressIndication = false,
                enableFocusIndication = true,
                enableDragIndication = false,
                enableHoverIndication = false,
            ),
        )
    } else {
        Modifier
    }

    val clickModifier = if (isSelectable) {
        Modifier.clickable(
            enabled = enabled,
            onClick = onItemSelectUpdatedState,
            onClickLabel = "Item Selected",
            interactionSource = interactionSource,
            indication = ripple(
                focusRingShape = clipShape,
                enableFocusIndication = !useInsetRing,
            ),
        )
    } else {
        Modifier.combinedClickable(
            enabled = enabled,
            onClick = onItemClickUpdatedState,
            onLongClick = onItemSelectUpdatedState,
            onClickLabel = "Item Clicked",
            onLongClickLabel = "Item Selected",
            hapticFeedbackEnabled = false,
            interactionSource = interactionSource,
            indication = ripple(
                focusRingShape = clipShape,
                enableFocusIndication = !useInsetRing,
            ),
        )
    }

    then(
        Modifier
            .clip(clipShape)
            .then(focusIndicationModifier)
            .then(clickModifier),
    )
}

@PreviewLightDark
@Composable
private fun RecordingCardNormalPreview() = RecorderAppTheme {
    RecordingCard(
        music = RecordingsPreviewFakes.FAKE_VOICE_RECORDING_MODEL,
        onItemClick = {},
        onItemSelect = {},
        modifier = Modifier.fillMaxWidth(),
    )
}

@PreviewLightDark
@Composable
private fun RecordingCardSelectModePreview() = RecorderAppTheme {
    RecordingCard(
        music = RecordingsPreviewFakes.FAKE_VOICE_RECORDING_MODEL,
        onItemClick = {},
        onItemSelect = {},
        isSelectable = true,
        modifier = Modifier.fillMaxWidth(),
    )
}


@PreviewLightDark
@Composable
private fun RecordingCardSelectedPreview() = RecorderAppTheme {
    RecordingCard(
        music = RecordingsPreviewFakes.FAKE_VOICE_RECORDING_MODEL.copy(isFavorite = true),
        isSelectable = true,
        isSelected = true,
        onItemClick = {},
        onItemSelect = {},
        modifier = Modifier.fillMaxWidth(),
    )
}


