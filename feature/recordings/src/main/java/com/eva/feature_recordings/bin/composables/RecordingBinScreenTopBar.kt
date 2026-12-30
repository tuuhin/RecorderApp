package com.eva.feature_recordings.bin.composables

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.PlainTooltip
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.eva.feature_recordings.R
import com.eva.feature_recordings.recordings.composables.animateTopBar
import com.eva.designsystem.R as UiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecordingBinScreenTopBar(
    isSelectedMode: Boolean,
    selectedCount: Int,
    onUnSelectAll: () -> Unit,
    modifier: Modifier = Modifier,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    navigation: @Composable () -> Unit = {},
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(),
) {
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
                    Text(
                        text = pluralStringResource(
                            R.plurals.selected_recording_count,
                            selectedCount,
                            selectedCount,
                        ),
                    )
                },
                navigationIcon = {
                    TooltipBox(
                        positionProvider = TooltipDefaults
                            .rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
                        tooltip = {
                            PlainTooltip {
                                Text(text = stringResource(id = R.string.cancel_selection))
                            }
                        },
                        state = rememberTooltipState(),
                    ) {
                        IconButton(
                            onClick = onUnSelectAll,
                            enabled = isSelected,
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
                                painter = painterResource(UiR.drawable.ic_close),
                                contentDescription = stringResource(id = R.string.cancel_selection),
                            )
                        }
                    }
                },
                colors = colors.copy(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                scrollBehavior = scrollBehavior,
            )
        } else {
            MediumTopAppBar(
                title = { Text(text = stringResource(id = R.string.recording_bin_top_bar_title)) },
                scrollBehavior = scrollBehavior,
                navigationIcon = navigation,
                colors = colors,
            )
        }
    }
}
