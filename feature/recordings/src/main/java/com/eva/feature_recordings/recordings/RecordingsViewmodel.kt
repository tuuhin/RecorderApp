package com.eva.feature_recordings.recordings

import android.app.RecoverableSecurityException
import android.os.Build
import androidx.activity.result.IntentSenderRequest
import androidx.lifecycle.viewModelScope
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.categories.domain.models.RecordingCategoryModel
import com.eva.categories.domain.provider.RecordingCategoryProvider
import com.eva.datastore.domain.repository.RecordingListPreferencesRepo
import com.eva.designsystem.viewmodel.AppViewModel
import com.eva.designsystem.viewmodel.UIEvents
import com.eva.feature_recordings.recordings.state.RecordingScreenEvent
import com.eva.feature_recordings.recordings.state.SelectableRecordings
import com.eva.feature_recordings.recordings.state.UIRecordingSortInfo
import com.eva.feature_recordings.recordings.state.UISortOrder
import com.eva.feature_recordings.recordings.state.sortedResults
import com.eva.feature_recordings.recordings.state.toSelectableRecordings
import com.eva.feature_recordings.recordings.state.toUIOrder
import com.eva.feature_recordings.util.DeleteOrTrashRequestEvent
import com.eva.foundation.result.Resource
import com.eva.interactions.domain.ShareRecordingsUtil
import com.eva.interactions.domain.file_saver.RecordingFolderSaver
import com.eva.recordings.domain.models.RecordedVoiceModel
import com.eva.recordings.domain.provider.RecordingsSecondaryDataProvider
import com.eva.recordings.domain.provider.TrashRecordingsProvider
import com.eva.use_case.usecases.RecordingsFromCategoriesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
internal class RecordingsViewmodel @Inject constructor(
    private val recordingsFromCategoriesUseCase: RecordingsFromCategoriesUseCase,
    private val trashProvider: TrashRecordingsProvider,
    private val categoriesProvider: RecordingCategoryProvider,
    private val secondaryDataProvider: RecordingsSecondaryDataProvider,
    private val shareUtils: ShareRecordingsUtil,
    private val folderSaver: RecordingFolderSaver,
    private val recordingListPreferences: RecordingListPreferencesRepo,
    private val analyticsManager: AnalyticsManager,
) : AppViewModel() {

    private var pendingTrashCount: Int = 0
    private var isTrashSuccess: Boolean = false

    init {
        analyticsManager.track(AnalyticsEvent.RecordingsScreenOpened)
    }

    val sortInfo = recordingListPreferences.listPreferencesOrder
        .map {
            UIRecordingSortInfo(
                identifier = it.sortOrder.toUIOrder(),
                sortDirection = if (it.isAsc) UISortOrder.ASC else UISortOrder.DESC,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(8_000L),
            initialValue = UIRecordingSortInfo(),
        )

    private val _selectedCategory = MutableStateFlow(RecordingCategoryModel.ALL_CATEGORY)
    val selectedCategory = _selectedCategory.asStateFlow()

    private val _recordings = MutableStateFlow(emptyList<SelectableRecordings>())
    val recordings = combine(_recordings, sortInfo, transform = ::sortedResults)
        .map { it.toImmutableList() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = persistentListOf(),
        )

    private val _categories = MutableStateFlow(emptyList<RecordingCategoryModel>())
    val categories = _categories
        .map { categories -> categories.toImmutableList() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = persistentListOf(),
        )

    private val _isRecordingsLoaded = MutableStateFlow(false)
    private val _isCategoriesLoaded = MutableStateFlow(false)

    val isLoaded = combine(_isRecordingsLoaded, _isCategoriesLoaded) { isRecordings, isCategories ->
        isRecordings && isCategories
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(10_000L),
        initialValue = false,
    )

    private val selectedRecordings: List<RecordedVoiceModel>
        get() = _recordings.value.filter(SelectableRecordings::isSelected)
            .map(SelectableRecordings::recording)

    val trashRequestEvent: SharedFlow<DeleteOrTrashRequestEvent>
        field = MutableSharedFlow<DeleteOrTrashRequestEvent>()

    override val uiEvent: SharedFlow<UIEvents>
        field = MutableSharedFlow()

    private fun populateRecordings() {
        if (isLoaded.value) return
        // prepare the categories on a different coroutine
        viewModelScope.launch { populateRecordingCategories() }
        // populate the records according to requirements
        viewModelScope.launch { readRecordingsFromCategory() }
    }

    // Load all the recordings categories
    private suspend fun populateRecordingCategories() {
        categoriesProvider.recordingCategoryAsResourceFlow.collect { res ->
            when (res) {
                Resource.Loading -> _isCategoriesLoaded.update { false }
                is Resource.Error -> {
                    val message = res.message ?: res.error.message ?: "SOME ERROR"
                    uiEvent.emit(UIEvents.ShowSnackBar(message = message))
                }

                is Resource.Success -> _categories.update { res.data }
            }
            _isCategoriesLoaded.update { true }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun readRecordingsFromCategory() = viewModelScope.launch {
        _selectedCategory.flatMapLatest(recordingsFromCategoriesUseCase::invoke)
            .catch { _ -> uiEvent.emit(UIEvents.ShowToast("Failed to read categories")) }
            .onEach { res ->
                when (res) {
                    Resource.Loading -> _isRecordingsLoaded.update { false }
                    is Resource.Error -> {
                        val message = res.message ?: res.error.message ?: "SOME ERROR"
                        uiEvent.emit(
                            UIEvents.ShowSnackBarWithActions(
                                message = message,
                                actionText = "Retry",
                                action = ::populateRecordings,
                            ),
                        )
                    }

                    is Resource.Success -> _recordings.update { res.data.toSelectableRecordings() }
                }
                _isRecordingsLoaded.update { true }
            }.launchIn(this)
    }


    fun onScreenEvent(event: RecordingScreenEvent) {
        when (event) {
            is RecordingScreenEvent.OnRecordingSelectOrUnSelect -> toggleRecordingSelection(event.recording)
            RecordingScreenEvent.OnSelectAllRecordings -> onSelectOrUnSelectAllRecordings(true)
            RecordingScreenEvent.OnUnSelectAllRecordings -> onSelectOrUnSelectAllRecordings(false)
            RecordingScreenEvent.OnSelectedItemTrashRequest -> onTrashSelectedRecordings()
            RecordingScreenEvent.OnMediaPermissionRequested -> analyticsManager.track(AnalyticsEvent.MediaReadPermissionRequested)
            is RecordingScreenEvent.OnMediaPermissionResult -> analyticsManager.track(
                if (event.isGranted) AnalyticsEvent.MediaReadPermissionGranted
                else AnalyticsEvent.MediaReadPermissionDenied,
            )

            RecordingScreenEvent.ShareSelectedRecordings -> shareSelectedRecordings()
            is RecordingScreenEvent.SaveSelectedRecordingsToFolder -> onSaveSelectedRecordingsToFolder(event.folderUri)
            RecordingScreenEvent.PopulateRecordings -> populateRecordings()
            is RecordingScreenEvent.OnCategoryChanged -> {
                _selectedCategory.update { event.categoryModel }
                val filter = if (event.categoryModel == RecordingCategoryModel.ALL_CATEGORY) "all" else "category"
                analyticsManager.track(
                    event = AnalyticsEvent.CategoryFilterApplied,
                    properties = mapOf(AnalyticsProperty.Filter to filter),
                )
            }

            RecordingScreenEvent.OnToggleFavourites -> onToggleFavourites()
            is RecordingScreenEvent.OnPostTrashRequest -> viewModelScope.launch {
                if (event.isSuccess) sendRecordingTrashSuccessEvent(pendingTrashCount)
                uiEvent.emit(UIEvents.ShowToast(event.message))
            }

            is RecordingScreenEvent.OnSortOptionChange -> viewModelScope.launch {
                recordingListPreferences.setSortOrder(event.sort.domainOrder)
                analyticsManager.track(
                    event = AnalyticsEvent.RecordingsSortChanged,
                    properties = mapOf(AnalyticsProperty.SortBy to event.sort.domainOrder.name.lowercase()),
                )
            }

            is RecordingScreenEvent.OnSortOrderChange -> viewModelScope.launch {
                recordingListPreferences.setIsAscending(event.order.isAsc)
                analyticsManager.track(
                    event = AnalyticsEvent.RecordingsSortChanged,
                    properties = mapOf(AnalyticsProperty.SortOrder to event.order.name.lowercase()),
                )
            }
        }
    }

    private fun onSelectOrUnSelectAllRecordings(select: Boolean = false) {
        _recordings.update { recordings ->
            recordings.map { record -> record.copy(isSelected = select) }
        }
    }

    private fun onTrashSelectedRecordings() {
        val selected = selectedRecordings
        val selectedCount = selected.size
        pendingTrashCount = selectedCount
        isTrashSuccess = false
        // request for trash item
        trashProvider.createTrashRecordings(selected)
            .catch { _ -> uiEvent.emit(UIEvents.ShowToast("Failed to trash recording")) }
            .onEach { result ->
                when (result) {
                    is Resource.Error -> {
                        val error = result.error
                        val pendingTrash = result.data?.toList() ?: emptyList()
                        if (error is SecurityException && pendingTrash.isNotEmpty()) {
                            // on security exception ask for the permission to trash them
                            requestTrashPermission(error, pendingTrash)
                            return@onEach
                        }
                        val message = result.error.message ?: result.message
                        ?: "Cannot move items to trash"

                        viewModelScope.launch {
                            uiEvent.emit(UIEvents.ShowSnackBar(message))
                        }
                    }

                    is Resource.Success -> {
                        sendRecordingTrashSuccessEvent(selectedCount)
                        val message = result.message ?: "Moved items to trash"
                        viewModelScope.launch {
                            uiEvent.emit(UIEvents.ShowToast(message))
                        }
                    }

                    else -> {}
                }
            }
            .onCompletion { onSelectOrUnSelectAllRecordings(false) }
            .launchIn(viewModelScope)
    }

    private fun sendRecordingTrashSuccessEvent(count: Int) {
        if (isTrashSuccess) return
        isTrashSuccess = true
        analyticsManager.track(
            AnalyticsEvent.RecordingDeleted,
            mapOf(AnalyticsProperty.Count to count),
        )
    }


    private fun onToggleFavourites() = viewModelScope.launch {
        val selected = selectedRecordings
        val selectedCount = selected.size
        val isAllSelectedFavourite = selected.all(RecordedVoiceModel::isFavorite)

        val result = if (isAllSelectedFavourite) {
            val selection = selected.map { record -> record.copy(isFavorite = false) }
            // unset favourite
            secondaryDataProvider.favouriteRecordingsBulk(selection, false)
        } else {
            val favouriteSelection = selected.filterNot(RecordedVoiceModel::isFavorite)
                .map { record -> record.copy(isFavorite = true) }
            // set favourite
            secondaryDataProvider.favouriteRecordingsBulk(favouriteSelection, true)
        }

        when (result) {
            is Resource.Error -> {
                val message = result.message ?: result.error.message ?: "Error"
                uiEvent.emit(UIEvents.ShowSnackBar(message))
            }

            is Resource.Success -> {
                analyticsManager.track(
                    event = AnalyticsEvent.RecordingFavouriteToggled,
                    properties = mapOf(
                        AnalyticsProperty.Enabled to !isAllSelectedFavourite,
                        AnalyticsProperty.Source to "recordings_list",
                        AnalyticsProperty.Count to selectedCount,
                    ),
                )
                val message = result.message ?: "Added to Favourites"
                uiEvent.emit(UIEvents.ShowSnackBar(message))
            }

            else -> {}
        }
    }


    private fun requestTrashPermission(
        error: SecurityException,
        recordingsToTrash: List<RecordedVoiceModel>,
    ) = viewModelScope.launch {
        if (recordingsToTrash.isEmpty()) return@launch

        val request = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            DeleteOrTrashRequestEvent.OnTrashRequest(recordingsToTrash)
        } else {
            // below R the request can only be raised from the recoverable exception
            val exception = error as? RecoverableSecurityException ?: return@launch
            val pendingIntent = exception.userAction.actionIntent
            val senderRequest = IntentSenderRequest.Builder(pendingIntent).build()
            DeleteOrTrashRequestEvent.OnTrashRequest(recordingsToTrash, intentSenderRequest = senderRequest)
        }
        trashRequestEvent.emit(request)
    }


    private fun toggleRecordingSelection(recording: RecordedVoiceModel) {
        val hadSelection = _recordings.value.any(SelectableRecordings::isSelected)
        _recordings.update { recordings ->
            recordings.map { record ->
                if (record.recording == recording) record.copy(isSelected = !record.isSelected)
                else record
            }
        }
        if (!hadSelection) {
            val selectionCount = _recordings.value.count(SelectableRecordings::isSelected)
            if (selectionCount > 0) {
                analyticsManager.track(AnalyticsEvent.RecordingsSelectionModeEntered)
            }
        }
    }

    private fun shareSelectedRecordings() = viewModelScope.launch {
        val selected = selectedRecordings
        if (selected.isEmpty()) return@launch
        when (val result = shareUtils.shareAudioFiles(selected)) {
            is Resource.Error -> {
                val message = result.message ?: "SOME ERROR SHARING RECORDING"
                uiEvent.emit(UIEvents.ShowToast(message))
            }

            is Resource.Success -> analyticsManager.track(
                event = AnalyticsEvent.RecordingShared,
                properties = mapOf(
                    AnalyticsProperty.Source to "recordings_list",
                    AnalyticsProperty.Count to selected.size,
                ),
            )

            else -> {}
        }
    }

    private fun onSaveSelectedRecordingsToFolder(folderUri: String) = viewModelScope.launch {
        val selected = selectedRecordings
        if (selected.isEmpty()) return@launch

        val result = folderSaver.saveAudioFilesToFolder(selected, folderUri)
        result.fold(
            onSuccess = {
                analyticsManager.track(
                    event = AnalyticsEvent.RecordingExported,
                    properties = mapOf(
                        AnalyticsProperty.Action to "save_to_folder",
                        AnalyticsProperty.Count to selected.size,
                    ),
                )
                val message = "Recordings saved"
                uiEvent.emit(UIEvents.ShowSnackBar(message))
                onSelectOrUnSelectAllRecordings(false)
            },
            onFailure = { error ->
                val message = error.message ?: "SOME ERROR SAVING RECORDINGS"
                uiEvent.emit(UIEvents.ShowSnackBar(message))
            },
        )
    }
}
