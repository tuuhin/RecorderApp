package com.eva.feature_recordings.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.categories.domain.models.RecordingCategoryModel
import com.eva.feature_recordings.search.composables.SearchBarTextField
import com.eva.feature_recordings.search.composables.SearchFilterTimeOptionsSheet
import com.eva.feature_recordings.search.composables.SearchRecordingsTopAppbar
import com.eva.feature_recordings.search.composables.SearchResultsContent
import com.eva.feature_recordings.search.state.SearchRecordingScreenEvent
import com.eva.feature_recordings.search.state.SearchRecordingScreenState
import com.eva.feature_recordings.util.RecordingsPreviewFakes
import com.eva.recordings.domain.models.RecordedVoiceModel
import com.eva.ui.R
import com.eva.ui.theme.RecorderAppTheme
import com.eva.ui.utils.LocalSnackBarProvider
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SearchRecordingsScreen(
    state: SearchRecordingScreenState,
    categories: ImmutableList<RecordingCategoryModel>,
    searchResults: ImmutableList<RecordedVoiceModel>,
    onSelectRecording: (RecordedVoiceModel) -> Unit,
    onEvent: (SearchRecordingScreenEvent) -> Unit,
    modifier: Modifier = Modifier,
    navigation: @Composable () -> Unit = {},
) {
    val layoutDirection = LocalLayoutDirection.current
    val snackBarProvider = LocalSnackBarProvider.current
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    val scope = rememberCoroutineScope()

    var showSheet by rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )

    SearchFilterTimeOptionsSheet(
        isShown = sheetState.isVisible || showSheet,
        sheetState = sheetState,
        onDismiss = { showSheet = false },
        categories = categories,
        timeFilterOption = state.timeFilter,
        selectedCategory = state.selectedCategory,
        onCategorySelect = { onEvent(SearchRecordingScreenEvent.OnCategorySelected(it)) },
        onSelectTimeFilter = { onEvent(SearchRecordingScreenEvent.OnSelectTimeFilter(it)) },
        contentPadding = PaddingValues(
            start = dimensionResource(R.dimen.sc_padding),
            end = dimensionResource(R.dimen.sc_padding),
            bottom = dimensionResource(R.dimen.sc_padding_secondary),
        ),
    )

    Scaffold(
        topBar = {
            SearchRecordingsTopAppbar(
                onShowFilterSheet = {
                    scope.launch { sheetState.show() }
                        .invokeOnCompletion { showSheet = true }
                },
                navigation = navigation,
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(snackBarProvider) },
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    ) { scPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = scPadding.calculateStartPadding(layoutDirection) + dimensionResource(R.dimen.sc_padding),
                    end = scPadding.calculateEndPadding(layoutDirection) + dimensionResource(R.dimen.sc_padding),
                    top = scPadding.calculateTopPadding() + dimensionResource(R.dimen.sc_padding_secondary),
                    bottom = scPadding.calculateBottomPadding() + dimensionResource(R.dimen.sc_padding_secondary),
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SearchBarTextField(
                state = state.searchQuery,
                onVoiceInput = { onEvent(SearchRecordingScreenEvent.OnVoiceSearchResults(it)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.CenterHorizontally),
            )
            SearchResultsContent(
                searchResults = searchResults,
                onItemSelect = onSelectRecording,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}


@PreviewLightDark
@Composable
private fun SearchRecordingsScreenPreview() = RecorderAppTheme {
    SearchRecordingsScreen(
        state = SearchRecordingScreenState(),
        categories = RecordingsPreviewFakes.FAKE_CATEGORIES_WITH_ALL_OPTION,
        searchResults = RecordingsPreviewFakes.FAKE_VOICE_RECORDINGS_SELECTED.map { it.recording }
            .toImmutableList(),
        onEvent = {},
        onSelectRecording = {},
        navigation = {
            Icon(
                imageVector = Icons.AutoMirrored.Default.ArrowBack,
                contentDescription = "",
            )
        },
    )
}
