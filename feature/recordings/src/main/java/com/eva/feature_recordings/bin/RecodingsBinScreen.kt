package com.eva.feature_recordings.bin

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.CollectionPreviewParameterProvider
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.eva.feature_recordings.bin.composables.RecordingBinScreenTopBar
import com.eva.feature_recordings.bin.composables.RecordingsBinScreenFloatingActionBar
import com.eva.feature_recordings.bin.composables.TrashRecordingsInteractiveList
import com.eva.feature_recordings.bin.state.SelectableTrashRecordings
import com.eva.feature_recordings.bin.state.TrashRecordingScreenEvent
import com.eva.feature_recordings.composable.MediaAccessPermissionWrapper
import com.eva.feature_recordings.util.RecordingsPreviewFakes
import com.eva.designsystem.R
import com.eva.designsystem.animation.SharedElementTransitionKeys
import com.eva.designsystem.animation.sharedBoundsWrapper
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.designsystem.utils.LocalSnackBarProvider
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

@Composable
internal fun RecordingsBinScreen(
    isRecordingsLoaded: Boolean,
    recordings: ImmutableList<SelectableTrashRecordings>,
    onScreenEvent: (TrashRecordingScreenEvent) -> Unit,
    modifier: Modifier = Modifier,
    navigation: @Composable () -> Unit = {},
) {
    val snackBarProvider = LocalSnackBarProvider.current
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val motionScheme = MaterialTheme.motionScheme

    val isAnySelected by remember(recordings) {
        derivedStateOf { recordings.any(SelectableTrashRecordings::isSelected) }
    }

    val selectedCount by remember(recordings) {
        derivedStateOf {
            recordings.count(SelectableTrashRecordings::isSelected)
        }
    }

    val unSelectBackState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(
        state = unSelectBackState,
        isBackEnabled = isAnySelected,
        onBackCompleted = { onScreenEvent(TrashRecordingScreenEvent.OnUnSelectTrashRecording) },
    )

    Scaffold(
        topBar = {
            RecordingBinScreenTopBar(
                isSelectedMode = isAnySelected,
                selectedCount = selectedCount,
                navigation = navigation,
                onUnSelectAll = { onScreenEvent(TrashRecordingScreenEvent.OnUnSelectTrashRecording) },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackBarProvider) },
        modifier = modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .sharedBoundsWrapper(
                key = SharedElementTransitionKeys.RECORDING_BIN_SHARED_BOUNDS,
                enter = fadeIn(animationSpec = motionScheme.defaultEffectsSpec()) + scaleIn(
                    animationSpec = motionScheme.defaultSpatialSpec(),
                    initialScale = .9f,
                ),
                exit = fadeOut(animationSpec = motionScheme.defaultEffectsSpec()) + scaleOut(
                    animationSpec = motionScheme.defaultSpatialSpec(),
                    targetScale = .9f,
                ),
                resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                    contentScale = ContentScale.FillWidth,
                    alignment = Alignment.TopEnd,
                ),
            ),
    ) { scPadding ->
        Box(modifier = Modifier.padding(scPadding)) {
            MediaAccessPermissionWrapper(
                onLoadRecordings = { onScreenEvent(TrashRecordingScreenEvent.PopulateTrashRecordings) },
                modifier = Modifier.fillMaxSize(),
            ) {
                TrashRecordingsInteractiveList(
                    isRecordingsLoaded = isRecordingsLoaded,
                    recordings = recordings,
                    onItemSelect = { record ->
                        onScreenEvent(TrashRecordingScreenEvent.OnRecordingSelectOrUnSelect(record))
                    },
                    contentPadding = PaddingValues(
                        horizontal = dimensionResource(id = R.dimen.sc_padding),
                        vertical = dimensionResource(id = R.dimen.sc_padding_secondary),
                    ),
                    modifier = Modifier.fillMaxSize(),
                )
            }
            RecordingsBinScreenFloatingActionBar(
                isVisible = isAnySelected,
                onSelectAll = {},
                onRestore = { onScreenEvent(TrashRecordingScreenEvent.OnSelectItemRestore) },
                onDelete = { onScreenEvent(TrashRecordingScreenEvent.OnSelectItemDeleteForeEver) },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

private class SelectableTrashRecordingPreviewParams :
    CollectionPreviewParameterProvider<ImmutableList<SelectableTrashRecordings>>(
        listOf(
            RecordingsPreviewFakes.FAKE_TRASH_RECORDINGS_EMPTY,
            RecordingsPreviewFakes.FAKE_TRASH_RECORDINGS_MODELS.map { it.copy(isSelected = true) }.toImmutableList(),
            RecordingsPreviewFakes.FAKE_TRASH_RECORDINGS_MODELS,
        ),
    )

@PreviewLightDark
@Composable
private fun RecordingsBinScreenPreview(
    @PreviewParameter(SelectableTrashRecordingPreviewParams::class)
    recordings: ImmutableList<SelectableTrashRecordings>,
) = RecorderAppTheme {
    RecordingsBinScreen(
        isRecordingsLoaded = true,
        recordings = recordings,
        onScreenEvent = {},
        navigation = {
            Icon(
                imageVector = Icons.AutoMirrored.Default.ArrowBack,
                contentDescription = "",
            )
        },
    )
}
