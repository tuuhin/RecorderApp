package com.eva.feature_recordings.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.eva.designsystem.R
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.designsystem.utils.LocalSnackBarProvider
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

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
    var showSheet by rememberSaveable { mutableStateOf(false) }

    SearchFilterTimeOptionsSheet(
        isShown = showSheet,
        onDismiss = { showSheet = false },
        categories = categories,
        timeFilterOption = state.timeFilter,
        selectedCategory = state.selectedCategory,
        onCategorySelect = { onEvent(SearchRecordingScreenEvent.OnCategorySelected(it)) },
        onSelectTimeFilter = { onEvent(SearchRecordingScreenEvent.OnSelectTimeFilter(it)) },
    )

    Scaffold(
        topBar = {
            SearchRecordingsTopAppbar(
                onShowFilterSheet = { showSheet = true },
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
