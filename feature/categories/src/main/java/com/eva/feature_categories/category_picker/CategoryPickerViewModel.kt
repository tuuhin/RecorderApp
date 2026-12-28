package com.eva.feature_categories.category_picker

import androidx.lifecycle.viewModelScope
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.categories.domain.models.RecordingCategoryModel
import com.eva.categories.domain.provider.RecordingCategoryProvider
import com.eva.designsystem.viewmodel.AppViewModel
import com.eva.designsystem.viewmodel.UIEvents
import com.eva.foundation.result.Resource
import com.eva.recordings.domain.provider.RecordingsSecondaryDataProvider
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = CategoryPickerViewmodelFactory::class)
internal class CategoryPickerViewModel
@AssistedInject constructor(
    @Assisted private val recordingIds: Set<Long>,
    private val categoryProvider: RecordingCategoryProvider,
    private val dataProvider: RecordingsSecondaryDataProvider,
    private val analyticsManager: AnalyticsManager,
) : AppViewModel() {

    private val _selected = MutableStateFlow<RecordingCategoryModel?>(null)
    val selectedCategory = _selected.asStateFlow()

    private val _categories = MutableStateFlow(emptyList<RecordingCategoryModel>())
    val categories = _categories.map { it.toImmutableList() }.onStart { populateCategories() }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(3000),
        initialValue = persistentListOf(),
    )

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded = _isLoaded.asStateFlow()

    override val uiEvent: SharedFlow<UIEvents>
        field = MutableSharedFlow<UIEvents>()

    fun onEvent(event: CategoryPickerEvent) {
        when (event) {
            is CategoryPickerEvent.SelectCategory -> _selected.update { prev ->
                val new = event.category
                if (prev == new) null else new
            }

            CategoryPickerEvent.OnSetRecordingCategory -> onSetRecordingCategory()
        }
    }

    private fun onSetRecordingCategory() = viewModelScope.launch {
        val selectedCategory = _selected.value ?: return@launch

        if (recordingIds.isEmpty()) {
            uiEvent.emit(UIEvents.ShowToast(message = "Select recordings"))
            uiEvent.emit(UIEvents.PopScreen)
            return@launch
        }

        val result = dataProvider.updateRecordingCategoryBulk(
            recordingIds = recordingIds.toList(),
            category = selectedCategory,
        )

        when (result) {
            is Resource.Error -> {
                val message = result.message ?: result.error.message ?: "SOME ERROR"
                uiEvent.emit(UIEvents.ShowToast(message = message))
            }

            is Resource.Success -> {
                analyticsManager.track(
                    event = if (selectedCategory == RecordingCategoryModel.ALL_CATEGORY) AnalyticsEvent.CategoryUnassigned
                    else AnalyticsEvent.CategoryAssigned,
                    properties = mapOf(AnalyticsProperty.Count to recordingIds.size),
                )
                val message = result.message ?: "Category set"
                uiEvent.emit(UIEvents.ShowToast(message = message))
                uiEvent.emit(UIEvents.PopScreen)
            }

            else -> {}
        }
    }

    private fun populateCategories() = categoryProvider.recordingCategoryAsResourceFlow
        .catch { uiEvent.tryEmit(UIEvents.ShowSnackBar("Failed to read categories")) }
        .onEach { res ->
            when (res) {
                Resource.Loading -> _isLoaded.update { false }
                is Resource.Error -> {
                    val message = res.message ?: res.error.message ?: "SOME ERROR"
                    uiEvent.emit(UIEvents.ShowToast(message = message))
                    uiEvent.emit(UIEvents.PopScreen)
                }

                is Resource.Success -> _categories.update { res.data }
            }
            _isLoaded.update { true }
        }.launchIn(viewModelScope)


}
