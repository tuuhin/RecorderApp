package com.eva.feature_categories.category_picker

import androidx.lifecycle.viewModelScope
import com.eva.categories.domain.models.RecordingCategoryModel
import com.eva.categories.domain.provider.RecordingCategoryProvider
import com.eva.foundation.result.Resource
import com.eva.recordings.domain.provider.RecordingsSecondaryDataProvider
import com.eva.navigation.NavRoutes
import com.eva.designsystem.viewmodel.AppViewModel
import com.eva.designsystem.viewmodel.UIEvents
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = CategoryPickerViewModel.Factory::class)
internal class CategoryPickerViewModel @AssistedInject constructor(
	private val categoryProvider: RecordingCategoryProvider,
	private val dataProvider: RecordingsSecondaryDataProvider,
	@Assisted private val route: NavRoutes.SelectRecordingCategoryRoute,
) : AppViewModel() {

	private val recordingIds: Collection<Long>
		get() = route.recordingIds

	private val _selected = MutableStateFlow<RecordingCategoryModel?>(null)
	val selectedCategory = _selected.asStateFlow()

	private val _categories = MutableStateFlow(emptyList<RecordingCategoryModel>())
	val categories = _categories
		.map { it.toImmutableList() }
		.onStart { populateCategories() }
		.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(3000),
			initialValue = persistentListOf()
		)

	private val _isLoaded = MutableStateFlow(false)
	val isLoaded = _isLoaded.asStateFlow()

	private val _uiEvents = MutableSharedFlow<UIEvents>()
	override val uiEvent: SharedFlow<UIEvents>
		get() = _uiEvents.asSharedFlow()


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
			_uiEvents.emit(UIEvents.ShowToast(message = "Select recordings"))
			_uiEvents.emit(UIEvents.PopScreen)
			return@launch
		}

		val result = dataProvider.updateRecordingCategoryBulk(
			recordingIds = recordingIds.toList(),
			category = selectedCategory
		)

		when (result) {
			is Resource.Error -> {
				val message = result.message ?: result.error.message ?: "SOME ERROR"
				_uiEvents.emit(UIEvents.ShowToast(message = message))
			}

			is Resource.Success -> {
				val message = result.message ?: "Category set"
				_uiEvents.emit(UIEvents.ShowToast(message = message))
				_uiEvents.emit(UIEvents.PopScreen)
			}

			else -> {}
		}
	}

	private fun populateCategories() = categoryProvider.recordingCategoryAsResourceFlow
		.onEach { res ->
			when (res) {
				Resource.Loading -> _isLoaded.update { false }
				is Resource.Error -> {
					val message = res.message ?: res.error.message ?: "SOME ERROR"
					_uiEvents.emit(UIEvents.ShowToast(message = message))
					_uiEvents.emit(UIEvents.PopScreen)
				}

				is Resource.Success -> _categories.update { res.data }
			}
			_isLoaded.update { true }
		}.launchIn(viewModelScope)

	@AssistedFactory
	interface Factory {

		fun create(route: NavRoutes.SelectRecordingCategoryRoute): CategoryPickerViewModel
	}
}
