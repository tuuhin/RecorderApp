package com.eva.feature_recordings.search

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.viewModelScope
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.categories.domain.models.RecordingCategoryModel
import com.eva.categories.domain.provider.RecordingCategoryProvider
import com.eva.designsystem.viewmodel.AppViewModel
import com.eva.designsystem.viewmodel.UIEvents
import com.eva.feature_recordings.search.state.SearchFilterTimeOption
import com.eva.feature_recordings.search.state.SearchRecordingScreenEvent
import com.eva.feature_recordings.search.state.SearchRecordingScreenState
import com.eva.foundation.result.Resource
import com.eva.recordings.domain.models.RecordedVoiceModel
import com.eva.use_case.usecases.RecordingsFromCategoriesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.ExperimentalTime
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn

@HiltViewModel
internal class SearchRecordingsViewmodel @Inject constructor(
    private val categoriesProvider: RecordingCategoryProvider,
    private val recordingsUseCase: RecordingsFromCategoriesUseCase,
    private val timeZoneContext: TimeZoneContext,
    private val analyticsManager: AnalyticsManager,
) : AppViewModel() {

    private val _categories = MutableStateFlow(emptyList<RecordingCategoryModel>())
    private val _recordings = MutableStateFlow(emptyList<RecordedVoiceModel>())

    private val _categoryFilter = MutableStateFlow<RecordingCategoryModel?>(RecordingCategoryModel.ALL_CATEGORY)
    private val _timeFilter = MutableStateFlow<SearchFilterTimeOption?>(null)
    private val _searchQuery = TextFieldState()

    @OptIn(FlowPreview::class)
    private val query: Flow<String>
        get() = snapshotFlow { _searchQuery.text.toString() }
            .debounce(200.milliseconds)

    val searchState = combine(
        _categoryFilter, _timeFilter,
    ) { category, time ->
        SearchRecordingScreenState(selectedCategory = category, timeFilter = time, searchQuery = _searchQuery)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SearchRecordingScreenState(),
    )

    val recordings = combine(_recordings, query, _timeFilter, transform = ::filterSearch)
        .map { it.toImmutableList() }
        .onStart { populateRecordings() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = persistentListOf(),
        )

    val categories = _categories
        .map { categories -> categories.toImmutableList() }
        .onStart { populateRecordingCategories() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = persistentListOf(),
        )


    override val uiEvent: SharedFlow<UIEvents>
        field = MutableSharedFlow<UIEvents>()

    init {
        analyticsManager.track(AnalyticsEvent.RecordingsSearchUsed)
    }

    fun onEvent(event: SearchRecordingScreenEvent) {
        when (event) {
            is SearchRecordingScreenEvent.OnCategorySelected -> {
                val category = if (event.category != _categoryFilter.value) event.category else null
                _categoryFilter.update { category }
                analyticsManager.track(
                    event = AnalyticsEvent.RecordingsFilterApplied,
                    properties = mapOf(
                        AnalyticsProperty.Filter to "category",
                        AnalyticsProperty.Value to if (category != null) "selected" else "all",
                    ),
                )
            }

            is SearchRecordingScreenEvent.OnSelectTimeFilter -> {
                val timeRange = if (event.filter != _timeFilter.value) event.filter else null
                _timeFilter.update { timeRange }
                analyticsManager.track(
                    event = AnalyticsEvent.RecordingsFilterApplied,
                    properties = mapOf(
                        AnalyticsProperty.Filter to "time",
                        AnalyticsProperty.Value to (timeRange?.name?.lowercase() ?: "none"),
                    ),
                )
            }

            is SearchRecordingScreenEvent.OnVoiceSearchResults -> {
                if (event.results.isEmpty()) return
                val result = event.results.firstOrNull() ?: ""
                _searchQuery.edit {
                    replace(0, result.length, result)
                }
            }
        }
    }


    private fun populateRecordingCategories() {
        categoriesProvider.recordingCategoryAsResourceFlow.onEach { res ->
            when (res) {
                is Resource.Error -> {
                    val message = res.message ?: res.error.message ?: "SOME ERROR"
                    uiEvent.emit(UIEvents.ShowSnackBar(message = message))
                }

                is Resource.Success -> _categories.update { res.data }
                else -> {}
            }
        }.launchIn(viewModelScope)
    }


    @OptIn(ExperimentalCoroutinesApi::class)
    private fun populateRecordings() {
        val recordingsFlow = _categoryFilter.flatMapLatest { model ->
            val category = model ?: RecordingCategoryModel.ALL_CATEGORY
            recordingsUseCase.invoke(category)
        }
        recordingsFlow.onEach { resource ->
            when (resource) {
                is Resource.Success -> _recordings.update { resource.data }
                else -> {}
            }
        }.launchIn(viewModelScope)
    }

    @OptIn(ExperimentalTime::class)
    private fun filterSearch(
        recordings: List<RecordedVoiceModel>,
        query: String,
        timeFilter: SearchFilterTimeOption? = null,
    ): List<RecordedVoiceModel> {
        // if all is none then it's empty list
        if (query.isEmpty() && timeFilter == null) return emptyList()

        val today = Clock.System.todayIn(timeZoneContext.currentTimeZone())
        val yesterday = today.minus(DatePeriod(days = 1))
        val lastMonth = today.minus(DatePeriod(months = 1))

        return recordings.filter { model ->
            val recordedAt = model.recordedAt.date

            val filter = when (timeFilter) {
                SearchFilterTimeOption.TODAY -> recordedAt == today
                SearchFilterTimeOption.YESTERDAY -> recordedAt == yesterday
                SearchFilterTimeOption.WEEK -> with(recordedAt) {
                    val startOfWeek = today.minus(DatePeriod(days = dayOfWeek.isoDayNumber))
                    val endOfWeek = today.plus(DatePeriod(days = 7 - dayOfWeek.isoDayNumber))
                    recordedAt in startOfWeek..endOfWeek
                }

                SearchFilterTimeOption.THIS_MONTH -> recordedAt.month == today.month
                SearchFilterTimeOption.LAST_MONTH -> recordedAt.month == lastMonth.month
                SearchFilterTimeOption.THIS_YEAR -> recordedAt.year == today.year
                null -> true
            }

            val searchText = model.displayName.lowercase()
            val queryLowerCase = query.lowercase()
            val isMatching =
                searchText.split("\\s+".toRegex()).any { word -> queryLowerCase in word }

            filter && isMatching
        }
    }
}
