package com.eva.feature_recordings.recordings.state

import com.eva.categories.domain.models.RecordingCategoryModel
import com.eva.recordings.domain.models.RecordedVoiceModel

internal sealed interface RecordingScreenEvent {

    data object PopulateRecordings : RecordingScreenEvent

    data class OnRecordingSelectOrUnSelect(val recording: RecordedVoiceModel) : RecordingScreenEvent

    data object OnSelectAllRecordings : RecordingScreenEvent

    data object OnUnSelectAllRecordings : RecordingScreenEvent

    data object OnSelectedItemTrashRequest : RecordingScreenEvent

    data object OnMediaPermissionRequested : RecordingScreenEvent

    data class OnMediaPermissionResult(val isGranted: Boolean) : RecordingScreenEvent

    data object OnToggleFavourites : RecordingScreenEvent

    data class OnSortOptionChange(val sort: UISortIdentifier) : RecordingScreenEvent

    data class OnSortOrderChange(val order: UISortOrder) : RecordingScreenEvent

    data object ShareSelectedRecordings : RecordingScreenEvent

    data class SaveSelectedRecordingsToFolder(val folderUri: String) : RecordingScreenEvent

    data class OnPostTrashRequest(val message: String = "", val isSuccess: Boolean = false) : RecordingScreenEvent

    data class OnCategoryChanged(val categoryModel: RecordingCategoryModel) : RecordingScreenEvent
}
