package com.eva.feature_recordings.recordings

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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.CollectionPreviewParameterProvider
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.eva.categories.domain.models.RecordingCategoryModel
import com.eva.feature_recordings.composable.MediaAccessPermissionWrapper
import com.eva.feature_recordings.recordings.composables.RecordingScreenFloatingActionBar
import com.eva.feature_recordings.recordings.composables.RecordingsInteractiveList
import com.eva.feature_recordings.recordings.composables.RecordingsScreenTopBar
import com.eva.feature_recordings.recordings.composables.SortOptionsSheet
import com.eva.feature_recordings.recordings.state.RecordingScreenEvent
import com.eva.feature_recordings.recordings.state.SelectableRecordings
import com.eva.feature_recordings.recordings.state.UIRecordingSortInfo
import com.eva.feature_recordings.util.RecordingsPreviewFakes
import com.eva.recordings.domain.models.RecordedVoiceModel
import com.eva.designsystem.R
import com.eva.designsystem.animation.SharedElementTransitionKeys
import com.eva.designsystem.animation.sharedBoundsWrapper
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.designsystem.utils.LocalSnackBarProvider
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecordingsScreen(
    isRecordingsLoaded: Boolean,
    selectedCategory: RecordingCategoryModel,
    sortInfo: UIRecordingSortInfo,
    recordings: ImmutableList<SelectableRecordings>,
    categories: ImmutableList<RecordingCategoryModel>,
    onScreenEvent: (RecordingScreenEvent) -> Unit,
    onRecordingSelect: (RecordedVoiceModel) -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToBin: () -> Unit = {},
    onShowRenameDialog: (RecordedVoiceModel?) -> Unit = {},
    onMoveToCategory: (Collection<RecordedVoiceModel>) -> Unit = {},
    onNavigationToCategories: () -> Unit = {},
    onNavigateToSearch: () -> Unit = {},
    navigation: @Composable () -> Unit = {},
) {
    val snackBarProvider = LocalSnackBarProvider.current
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val motionScheme = MaterialTheme.motionScheme

    val isAnySelected by remember(recordings) {
        derivedStateOf { recordings.any(SelectableRecordings::isSelected) }
    }

    val selectedCount by remember(recordings) {
        computedStateOf { recordings.count(SelectableRecordings::isSelected) }
    }

    val isAllSelectedFavourite by remember(recordings) {
        computedStateOf {
            recordings.filter { it.isSelected }
                .all { it.recording.isFavorite }
        }
    }

    var showSheet by rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )

    SortOptionsSheet(
        isShown = sheetState.isVisible || showSheet,
        sortInfo = sortInfo,
        onSortTypeChange = { onScreenEvent(RecordingScreenEvent.OnSortOptionChange(it)) },
        onSortOrderChange = { onScreenEvent(RecordingScreenEvent.OnSortOrderChange(it)) },
        onDismiss = { showSheet = false },
        sheetState = sheetState,
    )

    val scope = rememberCoroutineScope()

    val unSelectBackState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(
        state = unSelectBackState,
        isBackEnabled = isAnySelected,
        onBackCompleted = { onScreenEvent(RecordingScreenEvent.OnUnSelectAllRecordings) },
    )

    Scaffold(
        topBar = {
            RecordingsScreenTopBar(
                isSelectedMode = isAnySelected,
                selectedCount = selectedCount,
                navigation = navigation,
                onManageCategories = onNavigationToCategories,
                onNavigateToSearch = onNavigateToSearch,
                onUnSelectAll = { onScreenEvent(RecordingScreenEvent.OnUnSelectAllRecordings) },
                onSelectAll = { onScreenEvent(RecordingScreenEvent.OnSelectAllRecordings) },
                onSortItems = {
                    scope.launch { sheetState.show() }
                        .invokeOnCompletion {
                            showSheet = true
                        }
                },
                onNavigateToBin = onNavigateToBin,
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackBarProvider) },
        modifier = modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .sharedBoundsWrapper(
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
    ) { scPadding ->
        Box(modifier = Modifier.padding(scPadding)) {
            MediaAccessPermissionWrapper(
                onLoadRecordings = { onScreenEvent(RecordingScreenEvent.PopulateRecordings) },
            ) {
                RecordingsInteractiveList(
                    isRecordingsLoaded = isRecordingsLoaded,
                    selectedCategory = selectedCategory,
                    recordings = recordings,
                    categories = categories,
                    onItemClick = onRecordingSelect,
                    onCategorySelect = { category ->
                        onScreenEvent(RecordingScreenEvent.OnCategoryChanged(category))
                    },
                    onItemSelect = { record ->
                        onScreenEvent(RecordingScreenEvent.OnRecordingSelectOrUnSelect(record))
                    },
                    contentPadding = PaddingValues(horizontal = dimensionResource(id = R.dimen.sc_padding)),
                    modifier = Modifier.fillMaxSize(),
                )
            }
            RecordingScreenFloatingActionBar(
                isVisible = isAnySelected,
                showRename = selectedCount == 1,
                isSelectedRecordingsIsFav = isAllSelectedFavourite,
                onShareSelected = { onScreenEvent(RecordingScreenEvent.ShareSelectedRecordings) },
                onItemDelete = { onScreenEvent(RecordingScreenEvent.OnSelectedItemTrashRequest) },
                onStarItem = { onScreenEvent(RecordingScreenEvent.OnToggleFavourites) },
                onRename = {
                    // no rename option if option is not available
                    if (selectedCount == 1) {
                        val firstSelected = recordings.filter { it.isSelected }
                            .map { it.recording }.firstOrNull()
                        // show the rename dialog
                        onShowRenameDialog(firstSelected)
                    }
                },
                onMoveToCategory = {
                    val selectedOnes = recordings.filter { it.isSelected }
                        .map { it.recording }
                    onMoveToCategory(selectedOnes)
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}


private class SelectedRecordingsPreviewParams :
    CollectionPreviewParameterProvider<ImmutableList<SelectableRecordings>>(
        listOf(
            RecordingsPreviewFakes.FAKE_VOICE_RECORDINGS_EMPTY,
            RecordingsPreviewFakes.FAKE_VOICE_RECORDING_MODELS,
            RecordingsPreviewFakes.FAKE_VOICE_RECORDINGS_SELECTED,
        ),
    )

@PreviewLightDark
@Composable
private fun RecordingScreenPreview(
    @PreviewParameter(SelectedRecordingsPreviewParams::class)
    recordings: ImmutableList<SelectableRecordings>,
) = RecorderAppTheme {
    RecordingsScreen(
        isRecordingsLoaded = true,
        recordings = recordings,
        selectedCategory = RecordingCategoryModel.ALL_CATEGORY,
        categories = RecordingsPreviewFakes.FAKE_CATEGORIES_WITH_ALL_OPTION,
        sortInfo = UIRecordingSortInfo(),
        onScreenEvent = {},
        onRecordingSelect = {},
        navigation = {
            Icon(
                imageVector = Icons.AutoMirrored.Default.ArrowBack,
                contentDescription = stringResource(R.string.back_arrow),
            )
        },
    )
}
